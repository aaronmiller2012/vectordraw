package com.vectordraw.core;

import java.io.*;
import java.util.*;
import static com.vectordraw.core.Geometry.*;
import static com.vectordraw.core.Document.*;

/** Adversarial cases from the build 020 audit plus independent analytic invariants. */
public final class MathematicalCorrectnessGate {
    private static int checks;
    private static void check(boolean ok,String name){checks++;if(!ok)throw new AssertionError(name+" (check "+checks+")");}
    private static void near(double a,double b,double eps,String name){check(Math.abs(a-b)<=eps,name+": "+a+" vs "+b);}
    private static V v(double x,double y){return new V(x,y);}
    /** Coordinate as Android 14+ returns it from a native result: rounded through float relative to the op origin. */
    private static V floatRead(V p,V o){return new V((float)(p.x-o.x)+o.x,(float)(p.y-o.y)+o.y);}
    private static Shape open(Cubic c){return new Shape(Collections.singletonList(c),false,0xff000000,0,1);}
    private static void reject(Runnable r,String name){try{r.run();throw new AssertionError("Accepted "+name);}catch(IllegalArgumentException expected){checks++;}}
    private static Cubic parabola(double center,double delta){double k=center*center+delta;return new Cubic(v(0,k),v(1./3,k-2*center/3),v(2./3,k-4*center/3+1./3),v(1,k-2*center+1));}
    public static void main(String[] args)throws Exception{
        int ink=0xff000000;
        Shape retrace=Brush.stroke(Brush.Tip.ROUND,Arrays.asList(new Brush.Sample(v(0,0),1),new Brush.Sample(v(10,0),1),new Brush.Sample(v(0,0),1)),2,ink,.005);
        for(int i=1;i<=9;i++){check(ManualEdit.contains(retrace,v(i,.5)),"retraced brush interior");check(!ManualEdit.contains(retrace,v(i,1.1)),"retraced brush exterior");}
        check(retrace.fillRule==FillRule.NON_ZERO,"nonzero sweep");reject(()->PolygonSafety.requireCutBoundary(retrace),"overlapping stroke cut");
        List<Brush.Sample> longStroke=new ArrayList<>();for(int i=0;i<1800;i++)longStroke.add(new Brush.Sample(v(i%2==0?0:10,0),1));Shape longBrush=Brush.stroke(Brush.Tip.ROUND,longStroke,2,ink,.005);check(longBrush.segmentCount<=MAX_SEGMENTS&&longBrush.contours.size()<=128,"long fallback budget");check(ManualEdit.contains(longBrush,v(9,.5)),"long fallback coverage");
        Outline circle=new Outline(Outline.Kind.CIRCLE,v(0,0),100,20,0,3);check(circle.h==100,"circle invariant");Shape filled=circle.filled(ink,1);V probe=filled.curves.get(0).at(1./96).mul(.99999);check(ManualEdit.contains(filled,probe)&&circle.contains(probe),"circle thin interior");check(!circle.contains(filled.curves.get(0).at(1./96).mul(1.00001)),"circle thin exterior");
        Outline tri=new Outline(Outline.Kind.EQUILATERAL_TRIANGLE,v(0,0),100,20,0,3);near(tri.h,100*Math.sqrt(3)/2,1e-12,"derived triangle height");near(tri.filled(ink,1).bounds().maxY-tri.filled(ink,1).bounds().minY,tri.h,1e-12,"triangle physical bounds");
        Shape axis=open(Cubic.line(v(0,0),v(1,0)));
        for(double a:new double[]{.00075,.001,.0015,.002,.00001}){Intersections.Result r=Intersections.find(axis,open(parabola(.5,-a*a)),.001);check(!r.incomplete&&r.points.size()==2,"two distinct line roots");List<V> q=new ArrayList<>(r.points);q.sort(Comparator.comparingDouble(p->p.x));near(q.get(0).x,.5-a,1e-9,"first root");near(q.get(1).x,.5+a,1e-9,"second root");}
        for(double c:new double[]{.501,.5001,.50003}){Intersections.Result r=Intersections.find(axis,open(parabola(c,1e-10)),.001);check(r.points.isEmpty()&&!r.incomplete,"strict positive near miss");}
        Intersections.Result overlap=Intersections.find(axis,axis,.001);check(overlap.incomplete&&overlap.points.isEmpty(),"coincident curves ambiguous");
        Cubic aCurve=new Cubic(v(0,0),v(3,0),v(7,10),v(10,10)),bCurve=new Cubic(v(0,10),v(3,10),v(7,0),v(10,0));Intersections.Result transverse=Intersections.find(open(aCurve),open(bCurve),.001);check(!transverse.incomplete&&transverse.points.size()==1,"screened nonlinear intersection");check(transverse.points.get(0).distance(v(5,5))<1e-9,"nonlinear intersection point");
        Intersections.Result tangent=Intersections.find(axis,open(parabola(.5,0)),.001);check(tangent.points.size()<=1,"tangent not duplicated");
        for(Brush.Tip tip:new Brush.Tip[]{Brush.Tip.ROUND,Brush.Tip.INK,Brush.Tip.CHISEL,Brush.Tip.TAPER}){Shape s=Brush.stroke(tip,Arrays.asList(new Brush.Sample(v(2,2),1),new Brush.Sample(v(12,2),.8),new Brush.Sample(v(2,2),.4)),2,ink,.005);for(int i=3;i<12;i++)check(ManualEdit.contains(s,v(i,2)),"reversal centerline "+tip);}
        Cubic arch=new Cubic(v(0,0),v(0,100),v(100,100),v(100,0));Bounds b=CurveMath.tightBounds(open(arch));near(b.maxY,75,1e-12,"analytic extrema");near(CurveMath.nearest(arch,v(50,90)),.5,1e-10,"analytic nearest");
        RichStyle.Arc arc=new RichStyle.Arc(Collections.singletonList(arch));near(arc.length(),200,.0005,"analytic arc length");check(arc.upperLength()>=200&&arc.upperLength()-arc.length()<=.0005001,"global length bracket");check(arc.frame(arc.length()/2)[0].distance(v(50,75))<.001,"arc midpoint inversion");
        Cubic nonlinearLine=new Cubic(v(0,0),v(0,0),v(0,0),v(8,0));RichStyle.Arc nonlinearArc=new RichStyle.Arc(Collections.singletonList(nonlinearLine));near(nonlinearArc.frame(4)[0].x,4,1e-10,"nonuniform line parameter inversion");
        ExportSizing.RasterPlan small=ExportSizing.rasterPlan(1,1.2,72);check(small.width==3&&small.height==4,"pixel rounding up");near(small.scale()*1000/small.ppm,1,0,"same pitch for render and metadata");near(ExportSizing.pdfActualMm(100),100.18888888888889,1e-12,"disclosed PDF rounding");
        byte[] header={(byte)137,80,78,71,13,10,26,10,0,0,0,13,73,72,68,82,0,0,0,3,0,0,0,4,8,6,0,0,0,0,0,0,0};ByteArrayOutputStream bytes=new ByteArrayOutputStream();OutputStream png=ExportSizing.pngResolution(bytes,small.ppm);png.write(header);png.flush();DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes.toByteArray(),33,21));check(in.readInt()==9&&in.readInt()==0x70485973,"pHYs chunk");check(in.readInt()==small.ppm&&in.readInt()==small.ppm,"square pixel metadata");
        Shape big=Shape.poly(Arrays.asList(v(0,0),v(4000,0),v(4000,10),v(0,10)),true,0,ink,1);Shape tiny=Shape.poly(Arrays.asList(v(4000,0),v(4000.00001,0),v(4000.00001,1),v(4000,1)),true,0,ink,1);reject(()->TopologySafety.requireDistinctFloatPoints(big,tiny,v(0,0)),"float collapse");reject(()->TopologySafety.requireDistinctFloatPoints(tiny,big,v(0,0)),"float collapse in first operand");TopologySafety.requireDistinctFloatPoints(big,big,v(0,0));checks++;
        // Chained native edits (offset, multi-mask erase): a result read back through float meets the next operand's exactly computed corner arc.
        for(double r:new double[]{.5,1,2,7.3})for(int turn=0;turn<4;turn++){V p0=v(0,0),p1=v(20,0),p2=turn%2==0?v(20,20):v(37.5,13.25);Shape c1=PrecisionEdit.capsule(p0,p1,r),c2=PrecisionEdit.capsule(p1,p2,r);V o=v(c1.bounds().minX,c1.bounds().minY);Shape read=c1.map(c->new Cubic(floatRead(c.a,o),floatRead(c.b,o),floatRead(c.c,o),floatRead(c.d,o)),c1.width);V o2=v(Math.min(read.bounds().minX,c2.bounds().minX),Math.min(read.bounds().minY,c2.bounds().minY));TopologySafety.requireDistinctFloatPoints(read,c2,o2);TopologySafety.requireDistinctFloatPoints(c2,read,o2);checks+=2;}
        check(PolygonSafety.orientation(v(0,0),v(1,1),v(2,2))==0,"exact collinear orientation");check(PolygonSafety.orientation(v(0,0),v(1,1),v(2,Math.nextUp(2.)))>0,"near collinear orientation");
        Random random=new Random(21021);
        for(int i=0;i<600;i++){
            double w=1+random.nextDouble()*100,h=1+random.nextDouble()*100;int dpi=72+random.nextInt(529);ExportSizing.RasterPlan p=ExportSizing.rasterPlan(w,h,dpi);check(p.width>=w*p.scale()&&p.height>=h*p.scale(),"no raster clipping");check(p.width-w*p.scale()<1.000001&&p.height-h*p.scale()<1.000001,"subpixel padding");check(p.ppm*.0254<=dpi&&dpi-p.ppm*.0254<.0254001,"DPI quantization");
            Cubic c=new Cubic(v(random.nextDouble()*50,random.nextDouble()*50),v(random.nextDouble()*50,random.nextDouble()*50),v(random.nextDouble()*50,random.nextDouble()*50),v(random.nextDouble()*50,random.nextDouble()*50));V q=v(random.nextDouble()*50,random.nextDouble()*50);double t=CurveMath.nearest(c,q),dist=c.at(t).distance(q);Bounds tight=CurveMath.tightBounds(open(c));for(int j=0;j<=128;j++){V point=c.at(j/128.0);check(dist<=point.distance(q)+1e-8,"closest beats independent grid");check(point.x>=tight.minX-1e-9&&point.x<=tight.maxX+1e-9&&point.y>=tight.minY-1e-9&&point.y<=tight.maxY+1e-9,"tight bounds contain grid");}
        }
        System.out.println("PASS mathematical correctness: "+checks+" checks (audit reproductions, sweep, exact-ray containment, isolated line roots, extrema, nearest, arc-length bracket, export pitch, float collapse and randomized invariants)");
    }
}
