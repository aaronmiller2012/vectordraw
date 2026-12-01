package com.vectordraw.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Physical output helpers. Never modifies the editable source document. */
public final class ProductionTools {
    private ProductionTools() {}
    public enum Unit { MM(1), CM(10), IN(25.4); final double mm; Unit(double mm){this.mm=mm;} }
    public static double toMm(double n, Unit unit){
        double v=n*unit.mm;
        if(!Double.isFinite(v)||v<1||v>5000)throw new IllegalArgumentException("Canvas dimensions must be 1–5000 mm");
        return v;
    }
    public static double fromMm(double mm,Unit unit){return mm/unit.mm;}
    /** Isolated plate at original document coordinates; no renormalization or origin shift. */
    public static Document plate(Document doc,int index){
        Layer l=doc.layers.get(index);
        if(l.opacity==0||l.shapes.isEmpty())throw new IllegalArgumentException("Selected layer is empty or transparent");
        if(l.blend!=Composition.NORMAL)throw new IllegalArgumentException("A blend layer depends on artwork below it; use full artwork export");
        return doc.layers(Collections.singletonList(l.metadata(l.name,true,l.locked).grouping(Collections.emptyList()))).reference(null);
    }
    /** Explicit, identical, filled square marks for manual artboards. Coordinates measured from the page edge.
     * Marks are added to an export snapshot only. Conservative bounds reject any collision with artwork.
     */
    public static Document registered(Document plate,double inset,double size){
        if(plate.repeat||!Double.isFinite(inset)||!Double.isFinite(size)||inset<0||size<.1||size>25||2*(inset+size)>=Math.min(plate.width(),plate.height()))throw new IllegalArgumentException("Marks do not fit manual artboard");
        List<Shape> marks=new ArrayList<>();
        for(double x:new double[]{inset,plate.width()-inset-size})for(double y:new double[]{inset,plate.height()-inset-size}){
            for(Layer l:plate.layers)if(l.visible&&l.opacity>0)for(Shape s:l.shapes){Bounds b=s.bounds();double pad=(s.stroke>>>24)==0?0:s.width/2;
                if(b.maxX+pad>=x&&b.minX-pad<=x+size&&b.maxY+pad>=y&&b.minY-pad<=y+size)throw new IllegalArgumentException("Registration marks overlap artwork bounds");}
            marks.add(Shape.poly(java.util.Arrays.asList(new V(x,y),new V(x+size,y),new V(x+size,y+size),new V(x,y+size)),true,0,0xff000000,1));
        }
        List<Layer> ls=new ArrayList<>(plate.layers);ls.add(new Layer("Registration marks",true,true,marks));return plate.layers(ls);
    }
    /** Ensure marks fit every nontransparent source layer, including hidden plates selected later. */
    public static Document registeredPlate(Document base,int index,double inset,double size){
        Document plate=registered(plate(base,index),inset,size);Layer marks=plate.layers.get(plate.layers.size()-1);
        for(Layer l:base.layers)if(l.opacity>0)for(Shape s:l.shapes){Bounds b=s.bounds();double pad=(s.stroke>>>24)==0?0:s.width/2;
            for(Shape mark:marks.shapes){Bounds m=mark.bounds();if(b.maxX+pad>=m.minX&&b.minX-pad<=m.maxX&&b.maxY+pad>=m.minY&&b.minY-pad<=m.maxY)throw new IllegalArgumentException("Registration marks overlap a source layer's artwork bounds");}}
        return plate;
    }
    public static String swatches(Layer l){java.util.LinkedHashSet<Integer> colors=new java.util.LinkedHashSet<>();for(Shape s:l.shapes){if((s.stroke>>>24)!=0)colors.add(s.stroke);if(s.gradient!=null){for(int c:s.gradient.colors())if((c>>>24)!=0)colors.add(c);}else if(s.closed&&(s.fill>>>24)!=0)colors.add(s.fill);}
        StringBuilder out=new StringBuilder();int n=0;for(int c:colors){if(n++==12){out.append(" …");break;}if(out.length()>0)out.append(", ");out.append(String.format(java.util.Locale.ROOT,"#%06X",c&0xffffff));}return out.length()==0?"none":out.toString();}
    /** Appearance readout only; simple device RGB to CMYK approximation, not ICC-managed separations. */
    public static double[] cmyk(int argb){double r=((argb>>>16)&255)/255.0,g=((argb>>>8)&255)/255.0,b=(argb&255)/255.0,k=1-Math.max(r,Math.max(g,b));return k==1?new double[]{0,0,0,1}:new double[]{(1-r-k)/(1-k),(1-g-k)/(1-k),(1-b-k)/(1-k),k};}
    /** Aggregate diagnostics intentionally excludes names, paths, images, text and raw coordinates. */
    public static String metrics(Document d){int shapes=0,segments=0,contours=0,open=0,hidden=0,locked=0;for(Layer l:d.layers){if(!l.visible)hidden++;if(l.locked)locked++;for(Shape s:l.shapes){shapes++;segments+=s.segmentCount;for(Contour c:s.contours){contours++;if(!c.closed)open++;}}}return "documentObjects="+d.objectCount+" / "+Document.MAX_DOCUMENT_OBJECTS+"\ndocumentCurves="+d.geometrySegments+" / "+Document.MAX_DOCUMENT_SEGMENTS+"\n"+"layers="+d.layers.size()+"\nshapes="+shapes+"\nsegments="+segments+"\ncontours="+contours+"\nopenContours="+open+"\nhiddenLayers="+hidden+"\nlockedLayers="+locked+"\nrepeat="+d.repeat+"\nreferencePresent="+(d.reference!=null)+"\n";}
}
