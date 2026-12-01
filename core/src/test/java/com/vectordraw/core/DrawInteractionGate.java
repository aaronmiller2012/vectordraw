package com.vectordraw.core;
import java.io.*;import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;
public final class DrawInteractionGate {
 static int checks;static void check(boolean b){checks++;if(!b)throw new AssertionError("Interaction check "+checks);}
 static void near(V a,V b){check(a.distance(b)<1e-8);}
 public static void main(String[] args)throws Exception{
  Random r=new Random(3003);
  for(Outline.Kind k:Outline.Kind.values())for(int i=0;i<100;i++){
   Outline g=new Outline(k,new V(r.nextDouble()*30,r.nextDouble()*30),20,30,12,5);V a=new V(5,7),b=new V(25,7),m=a.lerp(b,.5),shift=new V(20,-10);double ang=r.nextDouble()*360,scale=.5+r.nextDouble()*3;
   V na=Outline.transform(m.add(a.sub(m).mul(scale)),m,ang,shift),nb=Outline.transform(m.add(b.sub(m).mul(scale)),m,ang,shift);Outline moved=g.gesture(a,b,na,nb);
   for(int j=0;j<g.curves.size();j++){Cubic c=g.curves.get(j),d=moved.curves.get(j);V[] before={c.a,c.b,c.c,c.d},after={d.a,d.b,d.c,d.d};for(int q=0;q<4;q++)near(Outline.transform(m.add(before[q].sub(m).mul(scale)),m,ang,shift),after[q]);}
   if(g.closed){Shape fill=g.filled(0x80112233,1);check(fill.stroke==0&&fill.fill==0x80112233&&fill.closed);check(!g.contains(new V(-100,-100)));}else{try{g.filled(0xff000000,1);throw new AssertionError("Open fill accepted");}catch(IllegalStateException ok){checks++;}}
  }
  Shape s=new Outline(Outline.Kind.SQUARE,new V(20,20),20,20,0,4).stamp(0xff111111,1);Document d=Document.fresh(false).shape(0,-1,s);d=LayerOps.add(d,0,"Top").shape(1,-1,s);
  Document a=LayerOps.transform(d,1,new V(20,20),0,new V(0,0),2,true,false);near(a.layers.get(1).shapes.get(0).curves.get(0).a,new V(40,0));check(a.layers.get(1).shapes.get(0).width==2);Document b=LayerOps.transform(a,1,new V(20,20),0,new V(0,0),.5,true,false);near(b.layers.get(1).shapes.get(0).curves.get(0).a,s.curves.get(0).a);
  Document alpha=d.layer(1,new Layer("Top",true,false,d.layers.get(1).shapes,128));check(LayerOps.duplicate(alpha,1).layers.get(2).opacity==128);check(alpha.shape(1,-1,s).layers.get(1).opacity==128);try{LayerOps.mergeDown(alpha,1);throw new AssertionError("Non-opaque merge accepted");}catch(IllegalStateException ok){checks++;}
  ByteArrayOutputStream out=new ByteArrayOutputStream();Codec.write(alpha,out);check(Codec.read(new ByteArrayInputStream(out.toByteArray())).layers.get(1).opacity==128);StringWriter svg=new StringWriter();Svg.write(alpha,svg,false);check(svg.toString().contains("<g opacity=\""+Svg.n(128/255.0)+"\">"));
  // Version 1 blank document written using the documented legacy encoding.
  out.reset();DataOutputStream old=new DataOutputStream(out);old.writeInt(0x56445257);old.writeInt(1);old.writeBoolean(false);old.writeDouble(40);old.writeDouble(40);old.writeInt(3);old.writeInt(3);for(int i=0;i<4;i++)old.writeDouble(0);old.writeInt(1);old.writeUTF("Legacy");old.writeBoolean(true);old.writeBoolean(false);old.writeInt(0);old.flush();Document legacy=Codec.read(new ByteArrayInputStream(out.toByteArray()));check(legacy.layers.get(0).opacity==255&&legacy.layers.get(0).name.equals("Legacy"));
  System.out.println("PASS: "+checks+" interaction geometry checks; 2,000 two-finger similarity transforms, stamp/fill, layer reflection/scale, opacity and v1 migration.");
 }
}
