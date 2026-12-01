package com.vectordraw.core;

import java.io.*;
import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

public final class FinalArchitectureGate {
    private static int checks;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("Final architecture check "+checks);}
    private static void reject(Runnable r){try{r.run();throw new AssertionError("Expected rejection");}catch(IllegalArgumentException expected){checks++;}}
    private static byte[] encode(Document d)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();Codec.write(d,b);return b.toByteArray();}
    private static Document decode(byte[] b)throws IOException{return Codec.read(new ByteArrayInputStream(b));}
    private static byte[] fixture(String name)throws IOException{try(InputStream in=FinalArchitectureGate.class.getResourceAsStream("/"+name)){if(in==null)throw new IOException("Missing fixture "+name);ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[1024];int n;while((n=in.read(buf))!=-1)b.write(buf,0,n);return b.toByteArray();}}
    private static Shape line(double x,double y,double end){return Shape.poly(Arrays.asList(new V(x,y),new V(end,y)),false,0xff203040,0,.5);}
    private static void snaps(){
        Document d=Document.fresh(false).shape(0,-1,line(10,10,30));V q=new V(11,10);List<V> crosses=Collections.singletonList(new V(11,10));
        check(SnapResolver.resolve(d,q,2,-1,-1,crosses,true,true,true,1).kind==SnapResolver.Kind.ANCHOR);
        check(SnapResolver.resolve(d,q,2,0,0,crosses,true,true,true,1).kind==SnapResolver.Kind.INTERSECTION);
        check(SnapResolver.resolve(d,new V(20.1,10),1,-1,-1,Collections.emptyList(),true,true,true,1).kind==SnapResolver.Kind.MIDPOINT);
        check(SnapResolver.resolve(d,q,2,0,0,Collections.emptyList(),true,true,true,1).kind==SnapResolver.Kind.GRID);
        check(SnapResolver.resolve(d.layer(0,d.layers.get(0).metadata("hidden",false,false)),q,2,-1,-1,Collections.emptyList(),true,true,false,1).kind==SnapResolver.Kind.NONE);
        Document guide=Document.fresh(false).construction(new Construction().add("guide",Collections.singletonList(line(10,10,30))));
        check(SnapResolver.resolve(guide,q,2,-1,-1,Collections.emptyList(),true,true,true,1).kind==SnapResolver.Kind.GUIDE);
        check(SnapResolver.resolve(guide,q,2,-1,-1,Collections.emptyList(),true,false,false,1).kind==SnapResolver.Kind.NONE);
        Random r=new Random(20014);for(int i=0;i<1000;i++){double x=r.nextDouble()*60-30,y=r.nextDouble()*60-30;V p=new V(x,y),o=new V(0,0);double len=1+r.nextDouble()*100;V a=SnapResolver.constrain(o,p,90,len);check(Math.abs(a.distance(o)-len)<1e-10);check(Math.min(Math.abs(a.x),Math.abs(a.y))<1e-10);V b=SnapResolver.constrain(o,p,45,0);check(Math.abs(b.distance(o)-p.distance(o))<1e-10);double angle=Math.atan2(b.y,b.x)/(Math.PI/4);check(Math.abs(angle-Math.rint(angle))<1e-10);}
        reject(()->SnapResolver.constrain(q,q,30,1));reject(()->SnapResolver.constrain(q,q,45,Double.NaN));
    }
    private static void topology(){V a=new V(1,1),b=new V(10,1),c=new V(10,10);Cubic flat=Cubic.line(a,a),loop=new Cubic(a,b,c,a);Shape original=new Shape(Arrays.asList(flat,loop),true,0,0xff111111,.5);Shape clean=TopologySafety.sanitize(original);check(clean.curves.size()==1&&clean.curves.get(0)==loop&&original.curves.size()==2);check(TopologySafety.sanitize(clean)==clean);reject(()->TopologySafety.sanitize(new Shape(Collections.singletonList(flat),true,0,0xff111111,.5)));reject(()->TopologySafety.sanitize(line(1,1,2)));}
    private static void interaction()throws IOException{GestureCoordinator g=new GestureCoordinator();g.begin(10,20);check(!g.update(12,20,4));check(g.update(14,20,4));check(g.update(10,20,4));g.begin(10,20);check(!g.update(10,20,4));check(GestureCoordinator.retainPen(true,true));check(!GestureCoordinator.retainPen(false,true));check(GestureCoordinator.takeOver(true,false));check(!GestureCoordinator.takeOver(true,true));
        Document d=Document.fresh(false);DocumentCoordinator.Ticket t=new DocumentCoordinator.Ticket(d,0,1);check(t.valid(d,0,1,false));check(!t.valid(d,0,2,false));check(!t.valid(d,0,1,true));check(!t.valid(d.paper(10,10),0,1,false));
        EditorHistory h=new EditorHistory(40,24L*1024*1024);byte[] initial=encode(d);List<byte[]> states=new ArrayList<>();for(int i=0;i<30;i++){Document next=d.shape(0,-1,line(i+1,i+1,i+2));h.record(d,next);d=next;states.add(encode(d));}for(int i=28;i>=-1;i--){d=h.step(d,true);check(Arrays.equals(encode(d),i<0?initial:states.get(i)));}check(!h.canUndo());for(int i=0;i<30;i++){d=h.step(d,false);check(Arrays.equals(encode(d),states.get(i)));}check(!h.canRedo());
        check(HardwareProfile.forHeap(64L*1024*1024)==HardwareProfile.LOW);check(HardwareProfile.forHeap(128L*1024*1024)==HardwareProfile.STANDARD);check(HardwareProfile.forHeap(256L*1024*1024)==HardwareProfile.FULL);FrameStats f=new FrameStats();for(int i=1;i<=240;i++)f.record(i*1000L);check(f.summary().equals("drawSamples=120\ndrawP50Micros=180\ndrawP95Micros=234\n"));
        StencilLibrary l=new StencilLibrary().add("Round Study",line(1,1,10)).add("Triangle",line(5,5,15));check(l.search("  STUDY ").equals(Collections.singletonList(0)));check(l.search("").size()==2);check(l.search("missing").isEmpty());
    }
    private static void fuzz()throws IOException{byte[] good=fixture("build018-v7.vdraw");Document d=decode(good);StringWriter w=new StringWriter();Svg.write(d,w,false);check(Arrays.equals(w.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8),fixture("build018-golden.svg")));check(Arrays.equals(good,encode(d)));Random r=new Random(20019);int valid=0,rejected=0;for(int i=0;i<1200;i++){byte[] bad;if(i%3==0){bad=new byte[r.nextInt(512)];r.nextBytes(bad);}else if(i%3==1){bad=Arrays.copyOf(good,r.nextInt(good.length));}else{bad=good.clone();for(int j=0;j<1+r.nextInt(4);j++)bad[r.nextInt(bad.length)]=(byte)r.nextInt(256);}try{Document decoded=decode(bad);byte[] normalized=encode(decoded);check(Arrays.equals(normalized,encode(decode(normalized))));valid++;}catch(IOException expected){rejected++;checks++;}}check(valid+rejected==1200);check(rejected>800);System.out.println("Codec fuzz: "+valid+" valid mutations; "+rejected+" safely rejected");}
    public static void main(String[] args)throws Exception{snaps();topology();interaction();fuzz();System.out.println("PASS final architecture: "+checks+" checks");}
}
