package com.vectordraw.core;
import java.util.*;
import java.io.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;
public final class InputPrecisionGate {
    private static int checks;
    private static void ok(boolean b){checks++;if(!b)throw new AssertionError("Input/precision check "+checks);}
    private static void near(double a,double b){ok(Math.abs(a-b)<1e-7);}
    private static void reject(Runnable f){try{f.run();throw new AssertionError("Accepted invalid value");}catch(IllegalArgumentException expected){checks++;}}
    public static void main(String[] args)throws Exception{
        near(StrokeDynamics.normalizePressure(2,0,4),.5);near(StrokeDynamics.normalizePressure(2,0,1),1);near(StrokeDynamics.normalizePressure(-1,0,1),0);near(StrokeDynamics.normalizePressure(.4,1,1),.4);
        reject(()->new StrokeDynamics.Settings(2,0,0));reject(()->new StrokeDynamics.Settings(1,0,Double.NaN));reject(()->PrecisionInstruments.angle(new V(1,1),new V(1,1),new V(0,0)));
        Random r=new Random(14013);StrokeDynamics.Settings filter=new StrokeDynamics.Settings(1,0,.02);
        for(int i=0;i<500;i++){
            List<Brush.Sample> raw=new ArrayList<>();for(int j=0;j<30;j++)raw.add(new Brush.Sample(new V(j*.25,r.nextDouble()*.05),r.nextDouble(),r.nextDouble(),r.nextDouble(),j));
            List<Brush.Sample> out=StrokeDynamics.condition(raw,filter);ok(out.size()==raw.size());near(out.get(0).p.distance(raw.get(0).p),0);near(out.get(29).p.distance(raw.get(29).p),0);
            for(int j=0;j<30;j++){ok(out.get(j).p.distance(raw.get(j).p)<=.020000001);near(out.get(j).pressure,raw.get(j).pressure);near(out.get(j).tilt,raw.get(j).tilt);ok(out.get(j).timeMs==j);}
            List<Brush.Sample> preview=StrokeDynamics.preview(raw,10);ok(preview.size()==10&&preview.get(0)==raw.get(0)&&preview.get(9)==raw.get(29));
            double angle=r.nextDouble()*360;V a=new V(50,40);V[] guide=PrecisionInstruments.guide(a,angle,0,0,100,80);ok(guide.length==2);near(segmentDistance(a,guide[0],guide[1]),0);for(V p:guide){ok(p.x>=-1e-8&&p.x<=100+1e-8&&p.y>=-1e-8&&p.y<=80+1e-8);ok(Math.min(Math.min(Math.abs(p.x),Math.abs(p.x-100)),Math.min(Math.abs(p.y),Math.abs(p.y-80)))<1e-7);}
            double scale=Math.pow(10,r.nextDouble()*6-3);double step=PrecisionInstruments.rulerStep(scale,50);ok(step*scale>=50-1e-7&&step*scale<=125+1e-7);
        }
        List<Brush.Sample> corner=Arrays.asList(new Brush.Sample(new V(0,0),.2),new Brush.Sample(new V(1,0),.4),new Brush.Sample(new V(1,1),.6));near(StrokeDynamics.condition(corner,filter).get(1).p.distance(corner.get(1).p),0);
        near(PrecisionInstruments.angle(new V(1,0),new V(0,0),new V(0,1)),90);near(PrecisionInstruments.angle(new V(-1,0),new V(0,0),new V(1,0)),180);ok(PrecisionInstruments.guide(new V(10,-1),0,0,0,100,100).length==0);
        for(Brush.Tip tip:Brush.Tip.values()){List<Brush.Sample> stroke=Arrays.asList(new Brush.Sample(new V(0,0),.3,1,Math.PI/2,1),new Brush.Sample(new V(10,0),.3,1,Math.PI/2,2));Shape a=Brush.stroke(tip,stroke,2,0xff334455,.005,new StrokeDynamics.Settings(1,0,0)),b=Brush.stroke(tip,stroke,2,0xff334455,.005,new StrokeDynamics.Settings(1,1,0));ok(a.segmentCount>0&&b.segmentCount>0);if(tip==Brush.Tip.TECHNICAL)near(a.bounds().maxY,b.bounds().maxY);else ok(Math.abs(a.bounds().maxY-b.bounds().maxY)>1e-5);}
        for(Outline.Kind k:Outline.Kind.values()){Outline o=new Outline(k,new V(10,10),30,30,35,5);for(int j=1;j<o.curves.size();j++)near(o.curves.get(j-1).d.distance(o.curves.get(j).a),0);if(o.closed)near(o.curves.get(0).a.distance(o.curves.get(o.curves.size()-1).d),0);}
        for(Brush.Tip tip:Arrays.asList(Brush.Tip.ROUND,Brush.Tip.INK,Brush.Tip.CHISEL,Brush.Tip.TAPER)){
            double last=-1;for(int j=0;j<=10;j++){double p=j/10.0;List<Brush.Sample> samples=Arrays.asList(new Brush.Sample(new V(0,0),p),new Brush.Sample(new V(5,0),p),new Brush.Sample(new V(10,0),p));Shape q=Brush.stroke(tip,samples,2,0xff000000,.005,new StrokeDynamics.Settings(1,0,0));double width=q.bounds().maxY-q.bounds().minY;ok(width>=last-1e-8);last=width;}
        }
        List<Brush.Sample> longStroke=Collections.nCopies(1801,new Brush.Sample(new V(0,0),1));reject(()->StrokeDynamics.condition(longStroke,filter));
        StencilLibrary lib=new StencilLibrary().add("A",new Outline(Outline.Kind.OGEE,new V(0,0),20,20,0,3).stamp(0xff000000,1));StencilLibrary renamed=lib.rename(0,"B").duplicate(0,"C");ok(lib.entries().get(0).name.equals("A"));ok(renamed.entries().size()==2);ok(renamed.entries().get(0).name.equals("B"));ByteArrayOutputStream bytes=new ByteArrayOutputStream();renamed.write(bytes);StencilLibrary restored=StencilLibrary.read(new ByteArrayInputStream(bytes.toByteArray()));ok(restored.entries().size()==2);ok(lib.merge(restored).entries().size()==3);ok(lib.entries().size()==1);
        System.out.println("PASS InputPrecisionGate: "+checks+" checks (bounded smoothing, pressure/tilt, preview limits, guides, rulers, stencil migration and library operations)");
    }
}
