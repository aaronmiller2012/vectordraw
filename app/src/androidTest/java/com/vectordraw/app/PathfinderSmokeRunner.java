package com.vectordraw.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Build;
import android.os.Bundle;
import java.util.*;
import com.vectordraw.core.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;

/** Direct adb smoke check of real native PathOps, not a JVM mock. */
public class PathfinderSmokeRunner extends Instrumentation {
    private int checks;
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    private void check(boolean ok){checks++;if(!ok)throw new AssertionError("Check "+checks);}
    private static Shape rect(double x,double y,double w,double h){return Shape.poly(Arrays.asList(new V(x,y),new V(x+w,y),new V(x+w,y+h),new V(x,y+h)),true,0,0xff123456,.5);}
    private static boolean inside(List<Shape> paths,double x,double y){for(Shape s:paths)if(ManualEdit.contains(s,new V(x,y)))return true;return false;}
    private void workspaceSmoke() throws Exception{
        java.io.File root=java.nio.file.Files.createTempDirectory(getTargetContext().getCacheDir().toPath(),"vd-workspace-smoke-").toFile();
        try{WorkspaceStore store=new WorkspaceStore(root);check(store.current().equals(root));Document original=Document.fresh(false).paper(40,60).shape(0,-1,rect(0,0,5,5));ProjectMedia.writeProject(new java.io.File(root,WorkspaceBackup.CURRENT),original);check(WorkspaceStore.readCurrent(root).width()==40);ProjectMedia.writeAutosave(new java.io.File(root,WorkspaceBackup.CURRENT),original.paper(45,60));check(WorkspaceStore.readCurrent(root).width()==45);try(java.io.InputStream in=new java.io.FileInputStream(new java.io.File(root,RecoveryCheckpoint.NAME))){check(Codec.read(in).width()==40);}ProjectMedia.writeAutosave(new java.io.File(root,WorkspaceBackup.CURRENT),original);
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();WorkspaceBackup.write(bytes,Document.fresh(false).paper(70,80),Collections.emptyMap(),new StencilLibrary());java.io.File stage=store.stage();Document restored=WorkspaceBackup.restore(new java.io.ByteArrayInputStream(bytes.toByteArray()),stage);check(restored.width()==70);check(store.current().equals(root));store.activate(stage);check(new WorkspaceStore(root).current().equals(stage));check(store.previous().equals(root));check(WorkspaceStore.readCurrent(store.current()).width()==70);store.activate(root);check(store.previous().equals(stage));check(WorkspaceStore.readCurrent(store.current()).width()==40);
            android.graphics.Bitmap thumb=ProjectMedia.thumbnail(original);try{check(thumb.getWidth()==240&&thumb.getHeight()==240);}finally{thumb.recycle();}
        }finally{WorkspaceBackup.discard(root);}
    }
    private android.widget.Button findButton(android.view.View view,String label){
        if(view instanceof android.widget.Button&&label.contentEquals(((android.widget.Button)view).getText()))return (android.widget.Button)view;
        if(view instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)view;for(int i=0;i<group.getChildCount();i++){android.widget.Button found=findButton(group.getChildAt(i),label);if(found!=null)return found;}}
        return null;
    }
    private void editorSmoke(){
        runOnMainSync(()->{
            android.content.Context context=new android.view.ContextThemeWrapper(getTargetContext(),android.R.style.Theme_Material_Light_NoActionBar);
            SliderRange bounds=new SliderRange(.001,100,.001,SliderRange.Mapping.LOG);NumericSlider slider=new NumericSlider(context,"Brush width",.654321,bounds);int[] changes={0};slider.onChange(()->changes[0]++);check(slider.value()==.654321);check(findButton(slider,"Finer range")!=null);findButton(slider,"Finer range").performClick();check(slider.value()==.654321&&changes[0]==0);findButton(slider,"Full range").performClick();check(slider.value()==.654321&&changes[0]==0);findButton(slider,"+").performClick();check(slider.value()>.654321&&changes[0]==1);slider.setEnabled(false);check(!findButton(slider,"+").isEnabled());slider.setEnabled(true);slider.setValue(100);check(slider.value()==100);findButton(slider,"+").performClick();check(slider.value()==100);
            int[] clicks={0,0};EditorChrome chrome=new EditorChrome(context,()->clicks[0]++,()->clicks[1]++,()->{});
            android.view.View tool=new android.view.View(context),layer=new android.view.View(context);chrome.bind(tool,layer);check(layer.getVisibility()==android.view.View.VISIBLE);chrome.adapt(320);check(layer.getVisibility()==android.view.View.VISIBLE);chrome.toggleLayers();chrome.adapt(800);check(layer.getVisibility()==android.view.View.GONE);chrome.showLayerDock();check(layer.getVisibility()==android.view.View.VISIBLE);chrome.showBoth();
            chrome.update("Edit contour nodes",true);
            android.widget.Button options=findButton(chrome.view(),"Options"),snap=findButton(chrome.view(),"Snap");
            check(options.getContentDescription().toString().contains("Edit contour nodes"));check(snap.isSelected());
            options.performClick();snap.performClick();check(clicks[0]==1&&clicks[1]==1);
            chrome.toggleTools();check(tool.getVisibility()==android.view.View.GONE&&layer.getVisibility()==android.view.View.VISIBLE);chrome.toggleBoth();chrome.showBoth();check(!chrome.anyHidden());
            int[] held={0};chrome.snapSettings(()->held[0]++);check(snap.performLongClick());check(held[0]==1&&clicks[1]==1);
            check(!findButton(chrome.view(),"Layers").isLongClickable());check(!findButton(chrome.view(),"View").isLongClickable());
            java.util.List<ContextTools.Command> invoked=new java.util.ArrayList<>();chrome.onContextAction(invoked::add);
            chrome.updateContext(ContextTools.actions("Select",0,true,false,false,false),0xff123456,.65,3);
            android.widget.Button transform=findButton(chrome.view(),"Transform"),duplicate=findButton(chrome.view(),"Duplicate"),deselect=findButton(chrome.view(),"Deselect");
            check(transform!=null&&duplicate!=null&&deselect!=null);transform.performClick();duplicate.performClick();deselect.performClick();check(invoked.equals(Arrays.asList(ContextTools.Command.MOVE_OBJECT,ContextTools.Command.DUPLICATE_OBJECT,ContextTools.Command.CLEAR_SELECTION)));
            chrome.updateContext(ContextTools.actions("Select",0,true,false,true,false),0xff123456,.65,3);check(!findButton(chrome.view(),"Transform").isEnabled()&&!findButton(chrome.view(),"Duplicate").isEnabled()&&findButton(chrome.view(),"Deselect").isEnabled());
            check(findButton(chrome.view(),"Transform")==transform&&findButton(chrome.view(),"Duplicate")==duplicate&&findButton(chrome.view(),"Deselect")==deselect);
            chrome.updateContext(ContextTools.actions("Select",0,true,false,false,false),0xff123456,.65,3);check(findButton(chrome.view(),"Transform")==transform&&transform.isEnabled()&&duplicate.isEnabled());
            ViewportCache cache=new ViewportCache();Shape shape=rect(2,2,20,20);V zero=new V(0,0);
            android.graphics.Path first=cache.path(shape,zero,0,0,2);check(first==cache.path(shape,new V(0,0),0,0,2));check(cache.bounds(shape)==cache.bounds(shape));
            android.graphics.Path moved=cache.path(shape,zero,3,1,2);check(moved!=first);check(moved==cache.path(shape,zero,3,1,2));
            android.graphics.Bitmap a=android.graphics.Bitmap.createBitmap(64,64,android.graphics.Bitmap.Config.ARGB_8888),b=android.graphics.Bitmap.createBitmap(64,64,android.graphics.Bitmap.Config.ARGB_8888);
            try{VectorRenderer.shape(new android.graphics.Canvas(a),shape,zero,3,1,2,new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG));VectorRenderer.paintPath(new android.graphics.Canvas(b),shape,zero,3,1,2,new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG),moved);check(a.sameAs(b));}finally{a.recycle();b.recycle();}
            cache.clear();check(cache.path(shape,zero,3,1,2)!=moved);
            android.graphics.Bitmap direct=android.graphics.Bitmap.createBitmap(96,96,android.graphics.Bitmap.Config.ARGB_8888),local=android.graphics.Bitmap.createBitmap(96,96,android.graphics.Bitmap.Config.ARGB_8888);
            try{android.graphics.Paint pa=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);for(int step=0;step<3;step++){direct.eraseColor(0);local.eraseColor(0);double tx=3+step*4,z=1+step*.5;VectorRenderer.shape(new android.graphics.Canvas(direct),shape,zero,tx,1,z,pa);check(cache.drawLocal(new android.graphics.Canvas(local),shape,zero,tx,1,z,pa));check(direct.sameAs(local));}check(!cache.drawLocal(new android.graphics.Canvas(local),shape,zero,1e7,1e7,100,pa));}finally{direct.recycle();local.recycle();}
        });
    }
    private void brushPresetSmoke(){
        String name="brush-preset-smoke-"+java.util.UUID.randomUUID();android.content.Context context=getTargetContext();android.content.SharedPreferences prefs=context.getSharedPreferences(name,android.content.Context.MODE_PRIVATE);
        try{EditorPreferences preferences=new EditorPreferences(prefs);BrushPreset legacy=new BrushPreset(.8,.6,.2,.03);preferences.initBrushes(legacy);for(Brush.Tip t:Brush.Tip.values())check(preferences.brush(t).same(legacy));BrushPreset ink=new BrushPreset(2.3,.95,.4,.1);preferences.writeBrush(Brush.Tip.INK,ink);EditorPreferences reopened=new EditorPreferences(prefs);reopened.initBrushes(BrushPreset.defaults());check(reopened.brush(Brush.Tip.INK).same(ink));check(reopened.brush(Brush.Tip.ROUND).same(legacy));
            runOnMainSync(()->{android.widget.LinearLayout rail=new android.widget.LinearLayout(context);android.widget.Button brush=new android.widget.Button(context),nodes=new android.widget.Button(context);brush.setText("Brushes");brush.setTag("brush-group");nodes.setText("Nodes");rail.addView(brush);rail.addView(nodes);EditorChrome.updateToolRail(rail,"Pencil",Brush.Tip.INK);check(brush.isSelected()&&!nodes.isSelected()&&brush.getText().toString().contains("Ink"));EditorChrome.updateToolRail(rail,"Node",Brush.Tip.TECHNICAL);check(!brush.isSelected()&&nodes.isSelected());});
            // 039 rail: flyout buttons and scrubbers mixed in one rail; updateToolRail styles buttons and refreshes scrubbers.
            runOnMainSync(()->{android.widget.LinearLayout rail=new android.widget.LinearLayout(context);int[] ran={0};
                FlyoutRailButton brush=new FlyoutRailButton(context,"Brushes","pen",java.util.Arrays.asList(new FlyoutRailButton.Option("Ink","ink",()->ran[0]++),new FlyoutRailButton.Option("Settings","settings",()->ran[0]+=10)),()->ran[0]+=100);brush.setTag("brush-group");
                FlyoutRailButton shapes=new FlyoutRailButton(context,"Bézier","ink",java.util.Arrays.asList(new FlyoutRailButton.Option("Bézier","ink",()->{}),new FlyoutRailButton.Option("Rect","rect",()->{})),()->{});
                double[] width={.65};int[] alpha={128};
                RailScrubPill size=RailScrubPill.forWidth(context,()->"SIZE",()->width[0],n->width[0]=n,()->{},mm->{}),opacity=RailScrubPill.forOpacity(context,()->alpha[0],n->alpha[0]=n,()->{});
                rail.addView(brush);rail.addView(size);rail.addView(shapes);rail.addView(opacity);
                EditorChrome.updateToolRail(rail,"Pencil",Brush.Tip.INK);check(brush.isSelected()&&!shapes.isSelected()&&brush.getText().toString().contains("Ink"));
                EditorChrome.updateToolRail(rail,"Rect",Brush.Tip.INK);check(!brush.isSelected()&&shapes.isSelected());
                check(size.getContentDescription().toString().startsWith("Size 0.650 mm"));check(opacity.getContentDescription().toString().startsWith("Opacity 50%"));
                width[0]=2;alpha[0]=255;EditorChrome.updateToolRail(rail,"Pencil",Brush.Tip.ROUND);check(size.getContentDescription().toString().startsWith("Size 2.000 mm")&&opacity.getContentDescription().toString().startsWith("Opacity 100%"));
                brush.performClick();check(ran[0]==100);check(brush.isLongClickable()&&brush.options().size()==2);});
        }finally{prefs.edit().clear().commit();context.deleteSharedPreferences(name);}
        // EditorPreferences saves with apply(); without the synchronous commit above, a queued write recreated the deleted file in the app's data.
        check(!new java.io.File(context.getDataDir(),"shared_prefs/"+name+".xml").exists());
    }
    private static int alpha(android.graphics.Bitmap b,double mmX,double mmY,double pxPerMm,double left,double top){return b.getPixel((int)Math.floor(left+mmX*pxPerMm),(int)Math.floor(top+mmY*pxPerMm))>>>24;}
    /** Representative artwork: a filled compound path with a hole plus a stroked open path; transparency, hole and size checked in PNG and PDF. */
    private void exportSmoke() throws Exception{
        Shape ring=AndroidPathfinder.apply(rect(5,5,20,20),rect(10,10,10,10),PathEditing.Operation.SUBTRACT,0xff123456).get(0);check(ring.contours.size()==2);
        Shape line=Shape.poly(Arrays.asList(new V(30,15),new V(45,15)),false,0xff000000,0,1);
        Document art=Document.fresh(false).paper(50,30).shape(0,-1,ring).shape(0,-1,line);
        ExportSizing.RasterPlan plan=ExportSizing.rasterPlan(50,30,254);check(plan.width==500&&plan.height==300);
        android.graphics.Bitmap clear=ArtworkExport.raster(art,254,false),white=ArtworkExport.raster(art,254,true);
        try{double z=plan.scale(),l=(plan.width-50*z)/2,t=(plan.height-30*z)/2;
            check(alpha(clear,7.5,7.5,z,l,t)==255);check(alpha(clear,15,15,z,l,t)==0);check(alpha(clear,27,15,z,l,t)==0);check(alpha(clear,37.5,15,z,l,t)==255);check(alpha(clear,37.5,17,z,l,t)==0);
            check(white.getPixel((int)(l+15*z),(int)(t+15*z))==0xffffffff);check(white.getPixel((int)(l+7.5*z),(int)(t+7.5*z))==0xff123456);
        }finally{clear.recycle();white.recycle();}
        java.io.ByteArrayOutputStream png=new java.io.ByteArrayOutputStream();ArtworkExport.png(art,png,254,false);byte[] bytes=png.toByteArray();
        android.graphics.Bitmap decoded=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);try{check(decoded.getWidth()==500&&decoded.getHeight()==300&&decoded.hasAlpha());check((decoded.getPixel(150,150)>>>24)==0&&(decoded.getPixel(75,75)>>>24)==255);}finally{decoded.recycle();}
        java.io.File pdf=java.io.File.createTempFile("vd-export-",".pdf",getTargetContext().getCacheDir());
        try{try(java.io.OutputStream stream=new java.io.FileOutputStream(pdf)){ArtworkExport.pdf(art,stream);}
            try(android.graphics.pdf.PdfRenderer renderer=new android.graphics.pdf.PdfRenderer(android.os.ParcelFileDescriptor.open(pdf,android.os.ParcelFileDescriptor.MODE_READ_ONLY))){check(renderer.getPageCount()==1);
                try(android.graphics.pdf.PdfRenderer.Page page=renderer.openPage(0)){check(page.getWidth()==ExportSizing.points(50)&&page.getHeight()==ExportSizing.points(30));
                    int k=4;android.graphics.Bitmap r=android.graphics.Bitmap.createBitmap(page.getWidth()*k,page.getHeight()*k,android.graphics.Bitmap.Config.ARGB_8888);
                    try{r.eraseColor(0xffffffff);android.graphics.Matrix m=new android.graphics.Matrix();m.setScale(k,k);page.render(r,null,m,android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_PRINT);double pz=k*72/25.4;
                        int ink=r.getPixel((int)(7.5*pz),(int)(7.5*pz)),hole=r.getPixel((int)(15*pz),(int)(15*pz)),stroke=r.getPixel((int)(37.5*pz),(int)(15*pz));
                        check(Math.abs(((ink>>16)&255)-0x12)<8&&Math.abs((ink&255)-0x56)<8);check(hole==0xffffffff);check((stroke&0xffffff)<0x202020);
                    }finally{r.recycle();}
                }
            }
        }finally{pdf.delete();}
    }
    /** Linked tessellation export: one canonical motif appears in every cell of the repeat and nowhere else. */
    private void repeatExportSmoke(){
        Document rep=Document.fresh(true);Tile tile=rep.tile;double cw=tile.width()/tile.cols,ch=tile.height()/tile.rows;
        rep=rep.shape(0,-1,rect(cw*.25,ch*.25,cw*.25,ch*.25));
        ExportSizing.RasterPlan plan=ExportSizing.rasterPlan(rep.width(),rep.height(),150);android.graphics.Bitmap b=ArtworkExport.raster(rep,150,false);
        try{double z=plan.scale(),l=(plan.width-rep.width()*z)/2,t=(plan.height-rep.height()*z)/2;int painted=0;
            for(int i=0;i<tile.cols;i++)for(int j=0;j<tile.rows;j++){double mx=i*cw+cw*.375,my=j*ch+ch*.375;check(alpha(b,mx,my,z,l,t)>200);painted++;check(alpha(b,i*cw+cw*.75,j*ch+ch*.75,z,l,t)==0);}
            check(painted==tile.cols*tile.rows&&painted>=9);
        }finally{b.recycle();}
    }
    @Override public void onStart(){Bundle out=new Bundle();try{
        workspaceSmoke();editorSmoke();brushPresetSmoke();
        // Android 14+ reads Path.op results exactly; Android 10-13 reads them through Path.approximate (0.005 mm).
        String engine=Build.VERSION.SDK_INT>=34?"PathIterator (exact cubics)":"Path.approximate fallback ("+AndroidPathfinder.LEGACY_TOLERANCE_MM+" mm)";
        Shape a=rect(0,0,20,10),b=rect(10,0,20,10);
        for(PathEditing.Operation op:PathEditing.Operation.values()){
            List<Shape> result=AndroidPathfinder.apply(a,b,op,0xff123456);
            check(inside(result,5,5)==(op!=PathEditing.Operation.INTERSECT));
            check(inside(result,15,5)==(op!=PathEditing.Operation.SUBTRACT&&op!=PathEditing.Operation.EXCLUDE));
            check(inside(result,25,5)==(op==PathEditing.Operation.UNITE||op==PathEditing.Operation.EXCLUDE||op==PathEditing.Operation.DIVIDE));
            check(!inside(result,35,5));for(Shape s:result)check(s.closed&&s.fill==0xff123456);
        }
        List<Cubic> withDegenerate=new ArrayList<>(a.curves);withDegenerate.add(0,Cubic.line(a.curves.get(0).a,a.curves.get(0).a));Shape noisy=new Shape(withDegenerate,true,a.stroke,a.fill,a.width);List<Shape> cleanResult=AndroidPathfinder.apply(noisy,b,PathEditing.Operation.UNITE,a.fill);check(inside(cleanResult,5,5)&&inside(cleanResult,25,5)&&!inside(cleanResult,35,5));check(noisy.curves.size()==a.curves.size()+1);
        check(AndroidPathfinder.apply(a,rect(40,40,3,3),PathEditing.Operation.INTERSECT,0xff123456).isEmpty());
        List<Shape> donut=AndroidPathfinder.apply(a,rect(2,2,2,2),PathEditing.Operation.SUBTRACT,0xff123456);check(donut.size()==1&&donut.get(0).contours.size()==2);check(inside(donut,1,1));check(!inside(donut,3,3));check(inside(donut,5,5));
        Shape circle=new Outline(Outline.Kind.CIRCLE,new V(20,5),10,10,0,5).filled(0xff123456,.5);
        List<Shape> curved=AndroidPathfinder.apply(a,circle,PathEditing.Operation.UNITE,0xff123456);check(inside(curved,23,5));check(!inside(curved,27,5));
        // Boundary precision: points 0.02 mm either side of the circle's arc (4x the fallback tolerance) classify correctly.
        Bounds cb=circle.bounds();double cx=(cb.minX+cb.maxX)/2,cy=(cb.minY+cb.maxY)/2,cr=(cb.maxX-cb.minX)/2;
        for(int deg=-80;deg<=80;deg+=20){double t=Math.toRadians(deg);check(inside(curved,cx+(cr-.02)*Math.cos(t),cy+(cr-.02)*Math.sin(t)));check(!inside(curved,cx+(cr+.02)*Math.cos(t),cy+(cr+.02)*Math.sin(t)));}
        // Filled edits use the actual Android native path iterator and Boolean engine.
        Shape solid=rect(0,0,20,20);Document base=Document.fresh(false).shape(0,-1,solid);
        Document erased=NativeEditing.erase(base,0,Arrays.asList(new V(5,10),new V(15,10)),2);
        check(inside(erased.layers.get(0).shapes,2,2));check(!inside(erased.layers.get(0).shapes,10,10));check(inside(erased.layers.get(0).shapes,10,13));check(base.layers.get(0).shapes.get(0)==solid);
        Document tapErase=NativeEditing.erase(base,0,Collections.singletonList(new V(10,10)),2);check(!inside(tapErase.layers.get(0).shapes,10,10));check(inside(tapErase.layers.get(0).shapes,13,10));
        List<Shape> sliced=NativeEditing.split(solid,new V(-1,10),new V(21,10));check(sliced.size()==2);check(inside(sliced,5,5)&&inside(sliced,5,15));check(inside(Collections.singletonList(sliced.get(0)),5,5)!=inside(Collections.singletonList(sliced.get(1)),5,5));
        List<Shape> outside=NativeEditing.offset(solid,2),inside=NativeEditing.offset(solid,-2);check(inside(outside,-1,10));check(!inside(outside,-3,10));check(inside(inside,10,10));check(!inside(inside,1,10));check(inside(inside,3,10));
        Shape withHole=AndroidPathfinder.apply(solid,rect(7,7,6,6),PathEditing.Operation.SUBTRACT,solid.fill).get(0);List<Shape> expanded=NativeEditing.offset(withHole,1);check(!inside(expanded,10,10));check(inside(expanded,7.5,10));
        try{NativeEditing.split(solid,new V(-2,-2),new V(-1,-2));throw new AssertionError("Expected nondividing knife rejection");}catch(IllegalArgumentException ok){checks++;}
        // Rich document smoke: real system font outlines and renderer, not simulated JVM metadata.
        V anchor=new V(10,20);RichStyle.Text label=new RichStyle.Text("O8",RichStyle.Font.SANS,10,0,anchor,anchor.add(new V(1,0)),anchor.add(new V(0,1)),Collections.emptyList());
        Shape text=VectorText.generate(label,0xff101010,null);check(text.closed&&text.text==label&&text.contours.size()>=4);
        RichStyle.Text curvedLabel=new RichStyle.Text("AB",RichStyle.Font.SANS,5,0,anchor,anchor.add(new V(1,0)),anchor.add(new V(0,1)),Collections.singletonList(new Cubic(new V(0,0),new V(15,-8),new V(30,8),new V(50,0))));check(VectorText.generate(curvedLabel,0xff000000,null).contours.size()>=2);
        RichStyle.Gradient gradient=new RichStyle.Gradient(false,new V(0,0),new V(20,0),new int[]{0xffff0000,0xff0000ff},new double[]{0,1});
        Document image=Document.fresh(false).paper(25.4,25.4).shape(0,-1,rect(0,0,20,20).withGradient(gradient));image=LayerOps.add(image,0,"Mask").shape(1,-1,rect(3,3,14,14));image=RichLayers.clip(image,0,1,0);Layer ml=image.layers.get(1);image=image.layer(1,ml.metadata(ml.name,false,false));
        android.graphics.Bitmap raster=ArtworkExport.raster(image,100,false);try{check(raster.getWidth()==100&&raster.getHeight()==100);check((raster.getPixel(1,1)>>>24)==0);int red=raster.getPixel(20,40),blue=raster.getPixel(60,40);check((red>>>24)==255&&(blue>>>24)==255);check(((red>>16)&255)>((blue>>16)&255));}finally{raster.recycle();}
        java.io.ByteArrayOutputStream png=new java.io.ByteArrayOutputStream();ArtworkExport.png(image,png,100,false);byte[] bytes=png.toByteArray();check(new String(bytes,37,4,java.nio.charset.StandardCharsets.US_ASCII).equals("pHYs"));android.graphics.Bitmap decoded=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);check(decoded!=null&&decoded.getWidth()==100&&decoded.getHeight()==100);decoded.recycle();
        Document small=Document.fresh(false).paper(1,1.2).shape(0,-1,rect(0,0,1,1.2));ExportSizing.RasterPlan plan=ExportSizing.rasterPlan(1,1.2,72);java.io.ByteArrayOutputStream smallPng=new java.io.ByteArrayOutputStream();ArtworkExport.png(small,smallPng,72,false);byte[] smallBytes=smallPng.toByteArray();java.io.DataInputStream phys=new java.io.DataInputStream(new java.io.ByteArrayInputStream(smallBytes,33,21));check(phys.readInt()==9&&phys.readInt()==0x70485973&&phys.readInt()==plan.ppm&&phys.readInt()==plan.ppm);android.graphics.Bitmap smallBitmap=android.graphics.BitmapFactory.decodeByteArray(smallBytes,0,smallBytes.length);try{check(smallBitmap!=null&&smallBitmap.getWidth()==3&&smallBitmap.getHeight()==4);}finally{if(smallBitmap!=null)smallBitmap.recycle();}
        Shape backtrack=Brush.stroke(Brush.Tip.ROUND,Arrays.asList(new Brush.Sample(new V(2,3),1),new Brush.Sample(new V(12,3),1),new Brush.Sample(new V(2,3),1)),2,0xff000000,.005);Document backDoc=Document.fresh(false).paper(16,8).shape(0,-1,backtrack);android.graphics.Bitmap backBitmap=ArtworkExport.raster(backDoc,254,false);try{check((backBitmap.getPixel(110,35)>>>24)>200);}finally{backBitmap.recycle();}
        java.io.File pdf=java.io.File.createTempFile("vd-smoke-", ".pdf",getTargetContext().getCacheDir());try{try(java.io.OutputStream stream=new java.io.FileOutputStream(pdf)){ArtworkExport.pdf(image,stream);}try(android.graphics.pdf.PdfRenderer renderer=new android.graphics.pdf.PdfRenderer(android.os.ParcelFileDescriptor.open(pdf,android.os.ParcelFileDescriptor.MODE_READ_ONLY))){check(renderer.getPageCount()==1);try(android.graphics.pdf.PdfRenderer.Page page=renderer.openPage(0)){check(page.getWidth()==72&&page.getHeight()==72);}}}finally{pdf.delete();}
        exportSmoke();repeatExportSmoke();
        out.putString("stream","\nPATHFINDER_SMOKE_PASS: "+checks+" checks\nNATIVE_GEOMETRY: "+engine+" on API "+Build.VERSION.SDK_INT+"\n");finish(Activity.RESULT_OK,out);
    }catch(Throwable t){out.putString("stream","\nPATHFINDER_SMOKE_FAIL: "+t+"\n");finish(Activity.RESULT_CANCELED,out);}}
}
