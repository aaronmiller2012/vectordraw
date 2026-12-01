package com.vectordraw.core;
import java.io.*;import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;
public final class CompositionGate {
 static int checks;
 static void check(boolean ok){checks++;if(!ok)throw new AssertionError("Composition check "+checks);}
 static byte[] encode(Document d)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();Codec.write(d,b);return b.toByteArray();}
 static Document decode(byte[] b)throws IOException{return Codec.read(new ByteArrayInputStream(b));}
 static String svg(Document d)throws IOException{StringWriter w=new StringWriter();Svg.write(d,w,false);return w.toString();}
 public static void main(String[] args)throws Exception{
  Shape s=new Outline(Outline.Kind.SQUARE,new V(30,30),20,20,0,4).stamp(0xff224466,1);
  Document base=LayerOps.add(Document.fresh(false).shape(0,-1,s),0,"Top").shape(1,-1,s);
  Set<Integer> ids=new HashSet<>();Set<String> css=new HashSet<>();
  for(Composition m:Composition.values()){
   check(ids.add(m.id));check(css.add(m.css));check(Composition.fromId(m.id)==m);
   for(int alpha:new int[]{0,1,127,254,255}){
    Document d=base.layer(1,base.layers.get(1).appearance(alpha,m));Layer l=d.layers.get(1);
    check(d.hasBlending()==(alpha>0&&m!=Composition.NORMAL));
    Layer read=decode(encode(d)).layers.get(1);check(read.blend==m&&read.opacity==alpha);check(Arrays.equals(encode(d),encode(decode(encode(d)))));
    check(d.shape(1,-1,s).layers.get(1).blend==m);
    check(LayerOps.duplicate(d,1).layers.get(2).blend==m);
    check(LayerOps.transform(d,1,new V(30,30),60,new V(1,2),1,false,false).layers.get(1).blend==m);
    check(LayerOps.clear(d,1).layers.get(1).blend==m);
    check(l.metadata("Renamed",false,true).blend==m);check(l.appearance(255,m).shapes.equals(l.shapes));
    String out=svg(d);check(out.contains("mix-blend-mode:"+m.css)==(m!=Composition.NORMAL));check(out.contains("isolation:isolate")==d.hasBlending());
    check(!svg(d.layer(1,l.metadata(l.name,false,false))).contains("mix-blend-mode"));
    boolean merged=false;try{LayerOps.mergeDown(d,1);merged=true;}catch(IllegalStateException expected){}check(merged==(m==Composition.NORMAL&&alpha==255));
   }
  }
  // Legacy v2 with alpha and no blend byte.
  ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(b);o.writeInt(0x56445257);o.writeInt(2);o.writeBoolean(false);o.writeDouble(40);o.writeDouble(40);o.writeInt(3);o.writeInt(3);for(int k=0;k<4;k++)o.writeDouble(0);o.writeInt(1);o.writeUTF("Legacy");o.writeBoolean(true);o.writeBoolean(false);o.writeByte(100);o.writeInt(0);o.flush();Layer l=decode(b.toByteArray()).layers.get(0);check(l.opacity==100&&l.blend==Composition.NORMAL);
  // Unknown composition byte in a v3 stream must fail, not silently change artwork.
  byte[] bad=encode(Document.fresh(false));bad[bad.length-5]=(byte)255;boolean rejected=false;try{decode(bad);}catch(IOException expected){rejected=true;}check(rejected);
  System.out.println("PASS: "+checks+" composition checks; all 16 modes, opacity, layer edits, legacy v2, malformed mode rejection, SVG CSS, merge safety.");
 }
}
