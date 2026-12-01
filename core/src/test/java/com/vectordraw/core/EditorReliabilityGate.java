package com.vectordraw.core;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

public final class EditorReliabilityGate {
    private static int checks;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("Editor reliability check "+checks);}
    private static void reject(Runnable r){try{r.run();throw new AssertionError("Expected rejection");}catch(IllegalArgumentException|IllegalStateException expected){checks++;}}
    private static byte[] encode(Document d)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();Codec.write(d,out);return out.toByteArray();}
    private static Shape rect(double x,double y,double w,double h){return Shape.poly(Arrays.asList(new V(x,y),new V(x+w,y),new V(x+w,y+h),new V(x,y+h)),true,0xff112233,0xff445566,.1);}
    private static void history(){
        Document d=Document.fresh(false);EditorHistory h=new EditorHistory(40,24L*1024*1024);
        check(!h.canUndo()&&!h.canRedo());check(h.step(d,true)==d);check(h.step(d,false)==d);h.record(d,d);check(!h.canUndo());
        List<Document> all=new ArrayList<>();all.add(d);for(int i=1;i<=50;i++){Document next=d.paper(120+i,120);h.record(d,next);d=next;all.add(d);}
        for(int i=49;i>=10;i--){d=h.step(d,true);check(d==all.get(i));}check(!h.canUndo()&&h.canRedo());check(h.step(d,true)==d);
        for(int i=11;i<=50;i++){d=h.step(d,false);check(d==all.get(i));}check(!h.canRedo());
        d=h.step(d,true);Document branch=d.paper(500,500);h.record(d,branch);check(!h.canRedo());check(h.step(branch,true)==d);h.clear();check(!h.canUndo()&&!h.canRedo());
    }
    private static void modes(){
        check(EditorModes.back(true,true,"Pen",true)==EditorModes.Back.CANCEL_GESTURE);check(EditorModes.back(false,true,"Pen",false)==EditorModes.Back.CONFIRM_DRAFT);
        check(EditorModes.back(false,false,"Node",true)==EditorModes.Back.LEAVE_TOOL);check(EditorModes.back(false,false,"Pencil",true)==EditorModes.Back.SHOW_DOCKS);check(EditorModes.back(false,false,"Pencil",false)==EditorModes.Back.EXIT);
        check(EditorModes.fingerPans("Pan",true));check(EditorModes.fingerPans("Pencil",false));check(!EditorModes.fingerPans("Pencil",true));check(!EditorModes.fingerPans("Measure angle",false));
        for(String tool:Arrays.asList("Scissors","Knife","Region fill","Erase","Object erase","Filled erase"))check(EditorModes.requiresUnclippedLayer(tool));check(!EditorModes.requiresUnclippedLayer("Node"));
        check(!EditorModes.label("Pen",Brush.Tip.TECHNICAL).equals(EditorModes.label("Pencil",Brush.Tip.TECHNICAL)));
    }
    private static void geometry(){
        V p=new V(5,5);Cubic point=Cubic.line(p,p);check(segmentDistance(new V(8,9),p,p)==5);check(point.at(.3).distance(p)==0);
        Shape zero=new Shape(Collections.singletonList(point),false,0xff000000,0,.1);
        Shape collinear=Shape.poly(Arrays.asList(new V(1,1),new V(10,1),new V(20,1)),false,0xff000000,0,.1);
        reject(()->RegionFill.at(Arrays.asList(zero,collinear),new V(5,10),0xff000000));
        reject(()->new Shape(Arrays.asList(zero.contours.get(0),rect(1,1,2,2).contours.get(0)),FillRule.EVEN_ODD,0xff000000,0,.1));
        Shape compound=new Shape(Arrays.asList(rect(1,1,20,20).contours.get(0),rect(5,5,5,5).contours.get(0)),FillRule.EVEN_ODD,0xff000000,0,.1);
        Document doc=Document.fresh(false).shape(0,-1,compound);
        check(ManualEdit.erase(doc,0,Collections.singletonList(new V(5,5)),1,.001,false)==doc);
        Shape bow=Shape.poly(Arrays.asList(new V(1,1),new V(11,11),new V(1,11),new V(11,1)),true,0xff000000,0,.1);
        Shape face=RegionFill.at(Collections.singletonList(bow),new V(6,2),0xff000000);check(ManualEdit.contains(face,new V(6,2)));check(!ManualEdit.contains(face,new V(6,10)));
        check(ContourEditing.pick(Document.fresh(false),p,1,null)==null);
        Layer base=doc.layers.get(0);for(Layer l:Arrays.asList(base.metadata("locked",true,true),base.metadata("hidden",false,false))){Document protectedDoc=doc.layer(0,l);check(ContourEditing.pick(protectedDoc,p,1,null)==null);reject(()->ManualEdit.erase(protectedDoc,0,Collections.singletonList(p),1,.001,true));reject(()->ManualEdit.fill(protectedDoc,0,p,0xff000000,0));reject(()->PathEditing.cut(protectedDoc,0,0,.5));}
        Document clipped=doc.layer(0,base.clipping(rect(0,0,4,4)));check(ContourEditing.pick(clipped,new V(21,21),1,null)==null);check(ContourEditing.pick(clipped,new V(1,1),1,null)!=null);check(ManualEdit.fill(clipped,0,new V(15,15),0xffabcdef,0)==clipped);
        Document transparent=doc.layer(0,base.appearance(0,Composition.NORMAL));check(ContourEditing.pick(transparent,p,1,null)==null);
        SelectionState selection=new SelectionState();check(!selection.valid(doc));selection.pick(doc,new V(1,1),.1);check(selection.valid(doc));check(selection.handle(doc).distance(new V(1,1))==0);
        Document moved=doc.shape(0,0,compound.editContour(selection.contour(),selection.segment(),selection.point(),new V(2,2)));selection.onCommit(doc,moved,true);check(selection.valid(moved));check(selection.handle(moved).distance(new V(2,2))==0);
        selection.onCommit(moved,doc,false);check(!selection.valid(doc));selection.pick(doc,new V(1,1),.1);selection.onCommit(doc,transparent,true);check(!selection.valid(transparent));
    }
    // Test-only reader for the M/C/Z grammar emitted by Svg, not an application SVG importer.
    private static List<Contour> readExportedContours(String path){
        Scanner in=new Scanner(path);in.useLocale(Locale.US);List<Contour> result=new ArrayList<>();List<Cubic> segments=null;V p=null;
        while(in.hasNext()){String verb=in.next();switch(verb){case "M":if(segments!=null)result.add(new Contour(segments,false));segments=new ArrayList<>();p=new V(in.nextDouble(),in.nextDouble());break;case "C":V b=new V(in.nextDouble(),in.nextDouble()),c=new V(in.nextDouble(),in.nextDouble()),d=new V(in.nextDouble(),in.nextDouble());segments.add(new Cubic(p,b,c,d));p=d;break;case "Z":result.add(new Contour(segments,true));segments=null;break;default:throw new AssertionError("Unexpected emitted SVG verb "+verb);}}if(segments!=null)result.add(new Contour(segments,false));in.close();return result;
    }
    private static void compare(List<Contour> a,List<Contour> b){check(a.size()==b.size());for(int i=0;i<a.size();i++){Contour x=a.get(i),y=b.get(i);check(x.closed==y.closed&&x.curves.size()==y.curves.size());for(int j=0;j<x.curves.size();j++){Cubic u=x.curves.get(j),v=y.curves.get(j);check(u.a.distance(v.a)==0);check(u.b.distance(v.b)==0);check(u.c.distance(v.c)==0);check(u.d.distance(v.d)==0);}}}
    private static void roundTrips()throws Exception{
        Random random=new Random(1700);DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance();factory.setNamespaceAware(true);factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        for(int i=0;i<120;i++){
            V a=new V(1+random.nextDouble()*10,1+random.nextDouble()*10),b=new V(15+random.nextDouble()*10,20+random.nextDouble()*10),c=new V(30+random.nextDouble()*10,20+random.nextDouble()*10),d=new V(45+random.nextDouble()*10,1+random.nextDouble()*10);
            Shape open=new Shape(Collections.singletonList(new Cubic(a,b,c,d)),false,0xff000000,0,.5);
            Shape compound=new Shape(Arrays.asList(rect(5,5,100,100).contours.get(0),rect(25,25,25,25).contours.get(0)),FillRule.EVEN_ODD,0xff000000,0xff123456,.1);
            Document doc=Document.fresh(false).shape(0,-1,open).shape(0,-1,compound);byte[] bytes=encode(doc);Document decoded=Codec.read(new ByteArrayInputStream(bytes));check(Arrays.equals(bytes,encode(decoded)));
            StringWriter svg=new StringWriter();Svg.writeCut(decoded,svg);org.w3c.dom.Document xml=factory.newDocumentBuilder().parse(new ByteArrayInputStream(svg.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));NodeList paths=xml.getElementsByTagNameNS("http://www.w3.org/2000/svg","path");check(paths.getLength()==2);check("120mm".equals(xml.getDocumentElement().getAttribute("width")));for(int j=0;j<2;j++){Element element=(Element)paths.item(j);compare(doc.layers.get(0).shapes.get(j).contours,readExportedContours(element.getAttribute("d")));}check("evenodd".equals(((Element)paths.item(1)).getAttribute("fill-rule")));
        }
        for(String name:Arrays.asList("build010-v5.vdraw","build014-v6.vdraw")){try(InputStream in=EditorReliabilityGate.class.getResourceAsStream("/"+name)){check(in!=null);Document doc=Codec.read(in);byte[] current=encode(doc);check(Arrays.equals(current,encode(Codec.read(new ByteArrayInputStream(current)))));}}
    }
    private static void saves()throws Exception{
        File root=Files.createTempDirectory("vd-save-gate-").toFile();File a=new File(root,"a.vdraw"),b=new File(root,"b.vdraw");
        BlockingQueue<Runnable> ui=new LinkedBlockingQueue<>();List<File> writes=Collections.synchronizedList(new ArrayList<>());List<Document> completed=new ArrayList<>();
        Document first=Document.fresh(false),latest=first.paper(80,90),bad=first.paper(99,99);
        SerialAutosave.Writer writer=(file,doc)->{writes.add(file);if(doc==bad)throw new IOException("injected failure");Files.write(file.toPath(),encode(doc));};
        try(SerialAutosave queue=new SerialAutosave(writer,ui::add)){
            check(queue.enqueue(a,first,r->{check(r.ok());completed.add(r.snapshot);}));check(queue.busy());check(!queue.enqueue(a,latest,r->{throw new AssertionError("Unbounded submission");}));
            Runnable old=ui.poll(5,TimeUnit.SECONDS);check(old!=null);queue.flush(a,latest);old.run();check(!queue.busy()&&completed.isEmpty());check(Arrays.equals(Files.readAllBytes(a.toPath()),encode(latest)));check(writes.size()==2);
            check(queue.enqueue(b,first,r->{check(r.ok());check(r.target.equals(b));completed.add(r.snapshot);}));Runnable current=ui.poll(5,TimeUnit.SECONDS);check(current!=null);current.run();check(!queue.busy()&&completed.size()==1&&completed.get(0)==first);check(Arrays.equals(Files.readAllBytes(b.toPath()),encode(first)));
            check(queue.enqueue(a,bad,r->{check(!r.ok());check(r.failure instanceof IOException);}));Runnable failure=ui.poll(5,TimeUnit.SECONDS);check(failure!=null);failure.run();check(!queue.busy());check(Arrays.equals(Files.readAllBytes(a.toPath()),encode(latest)));
            queue.flush(b,latest);check(Arrays.equals(Files.readAllBytes(b.toPath()),encode(latest)));
        }finally{WorkspaceBackup.discard(root);}
    }
    public static void main(String[] args)throws Exception{history();modes();geometry();roundTrips();saves();System.out.println("PASS editor reliability: "+checks+" assertions");}
}
