package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.Geometry.*;

/** Immutable snapshots; commands are atomic document replacement. */
public final class Document {
    /** Operation/guide limits remain separate from document storage limits. */
    public static final int MAX_OBJECTS=2000,MAX_SEGMENTS=20000;
    public static final int MAX_DOCUMENT_OBJECTS=10000,MAX_DOCUMENT_SEGMENTS=100000;
    public final int objectCount,geometrySegments;
    private static final List<V> ZERO_OFFSET=Collections.singletonList(new V(0,0));
    public enum FillRule { NON_ZERO, EVEN_ODD }
    public static final class Contour {
        public final List<Cubic> curves; public final boolean closed;
        private final Bounds extent;
        public Contour(List<Cubic> curves,boolean closed){
            if(curves.isEmpty()||curves.size()>MAX_SEGMENTS)throw new IllegalArgumentException("Invalid contour");
            for(int i=1;i<curves.size();i++)if(curves.get(i-1).d.distance(curves.get(i).a)>1e-8)throw new IllegalArgumentException("Disconnected path");
            this.curves=Collections.unmodifiableList(new ArrayList<>(curves));this.closed=closed;
            extent=new Bounds();for(Cubic c:this.curves){extent.add(c.a);extent.add(c.b);extent.add(c.c);extent.add(c.d);}
        }
    }
    public static final class Shape {
        public final List<Contour> contours; public final FillRule fillRule; public final RichStyle.Gradient gradient; public final RichStyle.Text text;
        /** Legacy single-contour alias; tools using it must reject compound objects. */
        public final List<Cubic> curves; public final boolean closed; public final int stroke,fill; public final double width; public final int segmentCount;
        private final Bounds extent;
        public Shape(List<Cubic> curves,boolean closed,int stroke,int fill,double width){this(Collections.singletonList(new Contour(curves,closed)),FillRule.NON_ZERO,stroke,fill,width);}
        public Shape(List<Contour> contours,FillRule rule,int stroke,int fill,double width){this(contours,rule,stroke,fill,width,null,null);}
        public Shape(List<Contour> contours,FillRule rule,int stroke,int fill,double width,RichStyle.Gradient gradient,RichStyle.Text text){
            if(contours.isEmpty()||contours.size()>128||!Double.isFinite(width)||width<=0||width>100)throw new IllegalArgumentException("Invalid path");
            int n=0;boolean allClosed=true;for(Contour c:contours){n+=c.curves.size();allClosed&=c.closed;if(n>MAX_SEGMENTS)throw new IllegalArgumentException("Too many curves");}
            if(contours.size()>1&&!allClosed)throw new IllegalArgumentException("Compound contours must be closed");
            if((gradient!=null||text!=null)&&!allClosed)throw new IllegalArgumentException("Rich objects must be closed");this.gradient=gradient;this.text=text;this.contours=Collections.unmodifiableList(new ArrayList<>(contours));this.fillRule=Objects.requireNonNull(rule);this.curves=this.contours.get(0).curves;this.closed=allClosed;this.stroke=stroke;this.fill=fill;this.width=width;this.segmentCount=n;
            extent=new Bounds();for(Contour t:this.contours){extent.minX=Math.min(extent.minX,t.extent.minX);extent.minY=Math.min(extent.minY,t.extent.minY);extent.maxX=Math.max(extent.maxX,t.extent.maxX);extent.maxY=Math.max(extent.maxY,t.extent.maxY);}
        }
        public boolean compound(){return contours.size()>1;}
        public List<Cubic> edges(){List<Cubic> q=new ArrayList<>();for(Contour c:contours){q.addAll(c.curves);V a=c.curves.get(0).a,b=c.curves.get(c.curves.size()-1).d;if(c.closed&&a.distance(b)>0)q.add(Cubic.line(b,a));}return q;}
        /** Return a defensive copy; immutable geometry computes the conservative control hull once. */
        public Bounds bounds(){Bounds b=new Bounds();b.minX=extent.minX;b.minY=extent.minY;b.maxX=extent.maxX;b.maxY=extent.maxY;return b;}
        public Shape map(java.util.function.Function<Cubic,Cubic> f,double w){List<Contour> q=new ArrayList<>();for(Contour t:contours){List<Cubic> cs=new ArrayList<>();for(Cubic c:t.curves)cs.add(f.apply(c));q.add(new Contour(cs,t.closed));}return new Shape(q,fillRule,stroke,fill,w,gradient==null?null:gradient.map(f),text==null?null:text.map(f));}
        public Shape shift(V p){return map(c->c.shift(p),width);}
        public Shape withFill(int color){return new Shape(contours,fillRule,stroke,color,width,null,text);}
        public Shape edit(int segment,int point,V p){if(compound())throw new IllegalArgumentException("Choose a single contour for node editing");return editContour(0,segment,point,p);}
        public Shape withGradient(RichStyle.Gradient g){return new Shape(contours,fillRule,stroke,fill,width,g,text);}
        public Shape plain(){return new Shape(contours,fillRule,stroke,fill,width);}
        public Shape editContour(int index,int segment,int point,V p){if(text!=null)throw new IllegalArgumentException("Convert text to outlines before editing nodes");Contour t=contours.get(index);List<Cubic> q=new ArrayList<>(t.curves);q.set(segment,q.get(segment).point(point,p));if(point==0&&segment>0)q.set(segment-1,q.get(segment-1).point(3,p));if(point==3&&segment+1<q.size())q.set(segment+1,q.get(segment+1).point(0,p));if(t.closed&&t.curves.get(0).a.distance(t.curves.get(t.curves.size()-1).d)<1e-8){if(point==0&&segment==0)q.set(q.size()-1,q.get(q.size()-1).point(3,p));if(point==3&&segment==q.size()-1)q.set(0,q.get(0).point(0,p));}List<Contour> all=new ArrayList<>(contours);all.set(index,new Contour(q,t.closed));return new Shape(all,fillRule,stroke,fill,width,gradient,text);}
        public static Shape poly(List<V> points,boolean closed,int color,int fill,double width){List<Cubic> c=new ArrayList<>();for(int i=1;i<points.size();i++)c.add(Cubic.line(points.get(i-1),points.get(i)));return new Shape(c,closed,color,fill,width);}
    }
    public static final class Layer {
        public final String name;public final boolean visible,locked;public final List<Shape> shapes;public final int opacity;public final Composition blend; public final List<String> groups; public final Shape clip;
        public Layer(String name,boolean visible,boolean locked,List<Shape> shapes){this(name,visible,locked,shapes,255);}
        public Layer(String name,boolean visible,boolean locked,List<Shape> shapes,int opacity){this(name,visible,locked,shapes,opacity,Composition.NORMAL);}
        public Layer(String name,boolean visible,boolean locked,List<Shape> shapes,int opacity,Composition blend){this(name,visible,locked,shapes,opacity,blend,Collections.emptyList(),null);}
        public Layer(String name,boolean visible,boolean locked,List<Shape> shapes,int opacity,Composition blend,List<String> groups,Shape clip){if(blend==null)throw new IllegalArgumentException("Missing blend mode");if(opacity<0||opacity>255||name==null||name.length()>100)throw new IllegalArgumentException("Invalid layer");if(shapes.size()>MAX_DOCUMENT_OBJECTS)throw new IllegalArgumentException("Layer object limit: "+shapes.size()+" / "+MAX_DOCUMENT_OBJECTS+". Save a copy before splitting the artwork.");if(groups.size()>4)throw new IllegalArgumentException("Group depth limit is four");for(String g:groups)if(g==null||g.trim().isEmpty()||g.length()>60||!g.matches("[\\p{L}\\p{N} _.-]+"))throw new IllegalArgumentException("Invalid group name");if(clip!=null){RichStyle.plain(clip);if(!clip.closed)throw new IllegalArgumentException("Clip must be closed");}this.groups=Collections.unmodifiableList(new ArrayList<>(groups));this.clip=clip;this.name=name;this.visible=visible;this.locked=locked;this.opacity=opacity;this.blend=blend;this.shapes=Collections.unmodifiableList(new ArrayList<>(shapes));}
        public Layer shapes(List<Shape> s){return new Layer(name,visible,locked,s,opacity,blend,groups,clip);}
        public Layer appearance(int opacity,Composition blend){return new Layer(name,visible,locked,shapes,opacity,blend,groups,clip);}
        public Layer grouping(List<String> g){return new Layer(name,visible,locked,shapes,opacity,blend,g,clip);}
        public Layer clipping(Shape c){return new Layer(name,visible,locked,shapes,opacity,blend,groups,c);}
        public Layer metadata(String name,boolean visible,boolean locked){return new Layer(name,visible,locked,shapes,opacity,blend,groups,clip);}
    }
    public boolean hasBlending(){for(Layer l:layers)if(l.visible&&l.opacity>0&&l.blend!=Composition.NORMAL)return true;return false;}
    public final Tile tile;public final boolean repeat;public final List<Layer> layers;public final double paperWidth,paperHeight;public final ReferenceImage reference;public final Construction construction;
    public Document(Tile tile,boolean repeat,List<Layer> layers){this(tile,repeat,layers,120,120,null);}
    public Document(Tile tile,boolean repeat,List<Layer> layers,double w,double h,ReferenceImage reference){this(tile,repeat,layers,w,h,reference,new Construction());}
    private Document(Tile tile,boolean repeat,List<Layer> layers,double w,double h,ReferenceImage reference,Construction construction){this.construction=Objects.requireNonNull(construction);if(!Double.isFinite(w)||!Double.isFinite(h)||w<1||h<1||w>5000||h>5000||repeat&&reference!=null)throw new IllegalArgumentException("Invalid artboard or reference");this.paperWidth=w;this.paperHeight=h;this.reference=reference;if(layers.isEmpty()||layers.size()>32)throw new IllegalArgumentException("Invalid layers");RichLayers.validate(layers);int objects=0,segments=0;long expanded=0;for(Layer l:layers)if(l.clip!=null){if(repeat)throw new IllegalArgumentException("Clipping is available in manual projects only");segments+=l.clip.segmentCount;}for(Layer l:layers)for(Shape s:l.shapes){objects++;segments+=s.segmentCount+(s.text==null?0:s.text.baseline.size()); if(repeat){Bounds b=s.bounds();if(s.width>Math.min(tile.w,tile.h))throw new IllegalArgumentException("Stroke wider than tile");if(b.maxX-b.minX>4*tile.w||b.maxY-b.minY>4*tile.h)throw new IllegalArgumentException("Motif exceeds four tile widths/heights");expanded+=(long)(tile.cols+6)*(tile.rows+6)*s.segmentCount;if(expanded>300000)throw new IllegalArgumentException("Repeat preview capacity reached");}}if(objects>MAX_DOCUMENT_OBJECTS)throw new IllegalArgumentException("Document object limit: "+objects+" / "+MAX_DOCUMENT_OBJECTS+". Save a copy before splitting the artwork.");if(segments>MAX_DOCUMENT_SEGMENTS)throw new IllegalArgumentException("Document curve limit: "+segments+" / "+MAX_DOCUMENT_SEGMENTS+". Save a copy before splitting the artwork.");this.objectCount=objects;this.geometrySegments=segments;this.tile=tile;this.repeat=repeat;this.layers=Collections.unmodifiableList(new ArrayList<>(layers));}
    public static Document fresh(boolean repeat){return new Document(Tile.sample(),repeat,Arrays.asList(new Layer("Artwork",true,false,Collections.emptyList())));}
    public double x(){return repeat?tile.x():0;}public double y(){return repeat?tile.y():0;}public double width(){return repeat?tile.width():paperWidth;}public double height(){return repeat?tile.height():paperHeight;}
    public Document tile(Tile t){return new Document(t,repeat,layers,paperWidth,paperHeight,reference,construction);} public Document layers(List<Layer> l){return new Document(tile,repeat,l,paperWidth,paperHeight,reference,construction);}
    public Document paper(double w,double h){if(repeat)throw new IllegalStateException("Use tile dimensions");return new Document(tile,false,layers,w,h,reference,construction);}
    public Document reference(ReferenceImage ref){return new Document(tile,repeat,layers,paperWidth,paperHeight,ref,construction);}
    public Document construction(Construction c){return new Document(tile,repeat,layers,paperWidth,paperHeight,reference,c);}
    public Document layer(int i,Layer l){List<Layer> q=new ArrayList<>(layers);q.set(i,l);return layers(q);}
    public Document shape(int l,int i,Shape s){Layer old=layers.get(l);if(old.locked||!old.visible)throw new IllegalStateException("Layer unavailable");List<Shape> q=new ArrayList<>(old.shapes);if(i<0)q.add(s);else if(s==null)q.remove(i);else q.set(i,s);return layer(l,old.shapes(q));}
    /** Enumerate all translated instances whose conservative bounds meet the artboard. */
    public List<V> offsets(Bounds b,double pad){if(!repeat)return ZERO_OFFSET;long i0=(long)Math.ceil((x()-b.maxX-pad)/tile.w),i1=(long)Math.floor((x()+width()-b.minX+pad)/tile.w),j0=(long)Math.ceil((y()-b.maxY-pad)/tile.h),j1=(long)Math.floor((y()+height()-b.minY+pad)/tile.h);if(i1<i0||j1<j0)return Collections.emptyList();if((i1-i0+1)*(double)(j1-j0+1)>4096)throw new IllegalArgumentException("Repeat extent too large");List<V> out=new ArrayList<>();for(long j=j0;j<=j1;j++)for(long i=i0;i<=i1;i++)out.add(tile.offset(i,j));return out;}
}
