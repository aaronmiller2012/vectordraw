package com.vectordraw.core;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;
public final class DocumentCapacityGate {
    private static int checks;
    private static void ok(boolean b){checks++;if(!b)throw new AssertionError("Capacity check "+checks);}
    private static void reject(Runnable r,String expected){try{r.run();throw new AssertionError("Accepted excess capacity");}catch(IllegalArgumentException e){ok(e.getMessage().contains(expected));}}
    private static Shape path(int n){V p=new V(1,1);Cubic c=Cubic.line(p,p);return new Shape(Collections.nCopies(n,c),false,0xff000000,0,.2);}
    private static Document doc(List<Shape> s){return Document.fresh(false).layers(Collections.singletonList(new Layer("Artwork",true,false,s)));}
    private static byte[] bytes(Document d)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();Codec.write(d,b);return b.toByteArray();}
    public static void main(String[] args)throws Exception{
        Shape one=path(1),ten=path(10),big=path(MAX_SEGMENTS);
        Document d=doc(Collections.nCopies(MAX_DOCUMENT_OBJECTS,ten));
        ok(d.objectCount==10000&&d.geometrySegments==100000);
        byte[] data=bytes(d);Document read=Codec.read(new ByteArrayInputStream(data));ok(read.objectCount==d.objectCount&&read.geometrySegments==d.geometrySegments);ok(Arrays.equals(data,bytes(read)));
        reject(()->d.shape(0,-1,one),"object");
        Document full=doc(Collections.nCopies(5,big));ok(full.geometrySegments==100000);reject(()->full.shape(0,-1,one),"curve");
        reject(()->path(MAX_SEGMENTS+1),"Invalid contour");
        List<Shape> excess=new ArrayList<>(Collections.nCopies(5000,ten));excess.addAll(Collections.nCopies(5000,ten));excess.add(one);
        List<Layer> two=Arrays.asList(new Layer("a",true,false,excess.subList(0,5000)),new Layer("b",true,false,excess.subList(5000,excess.size())));
        reject(()->Document.fresh(false).layers(two),"object");
        Shape clip=new Shape(Collections.nCopies(1,Cubic.line(new V(1,1),new V(1,1))),true,0,0xff000000,1);
        reject(()->full.layers(Collections.singletonList(full.layers.get(0).clipping(clip))),"curve");
        Document repeat=Document.fresh(true);reject(()->repeat.layers(Collections.singletonList(new Layer("a",true,false,Collections.nCopies(5,big)))),"Repeat preview");
        EditorHistory h=new EditorHistory(40,0,240000);Document d1=full.paper(121,120),d2=d1.paper(122,120);h.record(full,d1);h.record(d1,d2);ok(h.step(d2,true)==d1);ok(!h.canUndo());ok(h.step(d1,false)==d2);
        ok(ProductionTools.metrics(d).contains("documentCurves=100000 / 100000"));
        File root=Files.createTempDirectory("vd-capacity").toFile();try{File archive=new File(root,"backup");try(OutputStream out=new FileOutputStream(archive)){WorkspaceBackup.write(out,d,Collections.emptyMap(),new StencilLibrary());}try(InputStream in=new FileInputStream(archive)){Document restored=WorkspaceBackup.restore(in,new File(root,"restored"));ok(restored.geometrySegments==100000&&restored.objectCount==10000);}}finally{WorkspaceBackup.discard(root);}
        System.out.println("PASS document capacity: "+checks+" assertions");
    }
}
