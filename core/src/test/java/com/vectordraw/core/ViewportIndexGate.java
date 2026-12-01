package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;
public final class ViewportIndexGate {
    private static int checks;
    private static void ok(boolean value){checks++;if(!value)throw new AssertionError("viewport check "+checks);}
    private static Bounds slow(Shape s){Bounds b=new Bounds();for(Contour t:s.contours)for(Cubic c:t.curves){b.add(c.a);b.add(c.b);b.add(c.c);b.add(c.d);}return b;}
    private static boolean equal(Bounds a,Bounds b){return a.minX==b.minX&&a.minY==b.minY&&a.maxX==b.maxX&&a.maxY==b.maxY;}
    private static Shape shape(Random r,double x,double y){V a=new V(x,y),b=new V(x+r.nextDouble()*20-10,y+r.nextDouble()*20-10),c=new V(x+r.nextDouble()*20-10,y+r.nextDouble()*20-10),d=new V(x+r.nextDouble()*20-10,y+r.nextDouble()*20-10);return new Shape(Collections.singletonList(new Cubic(a,b,c,d)),false,0xff000000,0,.001+r.nextDouble()*9);}
    private static void verify(List<Shape> shapes,ViewportIndex ix,double l,double t,double r,double b){BitSet got=ix.query(l,t,r,b);for(int i=0;i<shapes.size();i++){Shape s=shapes.get(i);Bounds x=slow(s);double p=s.width/2;ok(got.get(i)==(x.maxX+p>=l&&x.minX-p<=r&&x.maxY+p>=t&&x.minY-p<=b));}ok(got.length()<=shapes.size());}
    public static void main(String[] args){Random r=new Random(3401);List<Shape> shapes=new ArrayList<>();for(int i=0;i<10000;i++)shapes.add(shape(r,(i%100)*50,(i/100)*50));
        ViewportIndex ix=new ViewportIndex(shapes);for(int i=0;i<100;i++){double x=r.nextDouble()*5200-100,y=r.nextDouble()*5200-100;verify(shapes,ix,x,y,x+r.nextDouble()*200,y+r.nextDouble()*200);}
        verify(shapes,ix,-100,-100,5100,5100);verify(shapes,ix,-1000,-1000,-900,-900);ok(ix.query(0,0,100,100).cardinality()<30);
        Collections.shuffle(shapes,r);ix=new ViewportIndex(shapes);for(int i=0;i<40;i++){double x=r.nextDouble()*5000,y=r.nextDouble()*5000;verify(shapes,ix,x,y,x+200,y+200);}
        for(int i=0;i<500;i++){Shape s=shapes.get(i);Bounds b=s.bounds();ok(equal(b,slow(s)));b.minX=-999999;ok(equal(s.bounds(),slow(s)));Shape shifted=s.shift(new V(30,-20));ok(equal(shifted.bounds(),slow(shifted)));}
        Shape compound=new Shape(Arrays.asList(new Contour(Collections.singletonList(Cubic.line(new V(-4,-3),new V(2,2))),true),new Contour(Collections.singletonList(Cubic.line(new V(10,10),new V(12,20))),true)),FillRule.EVEN_ODD,0xff000000,0xff123456,2);ok(equal(compound.bounds(),slow(compound)));verify(Collections.singletonList(compound),new ViewportIndex(Collections.singletonList(compound)),13,21,13,21);
        ok(new ViewportIndex(Collections.emptyList()).query(0,0,1,1).isEmpty());try{ix.query(1,0,0,1);throw new AssertionError("reversed viewport");}catch(IllegalArgumentException expected){checks++;}
        System.out.println("PASS viewport index: "+checks+" checks; 10,000-object candidate parity, cached bounds and edge intersections");
    }
}
