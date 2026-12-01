package com.vectordraw.core;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class WorkflowSafetyGate {
    private static int checks;
    private static void check(boolean value,String reason){checks++;if(!value)throw new AssertionError(reason);}
    private static byte[] encode(Document d)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();Codec.write(d,b);return b.toByteArray();}
    public static void main(String[] args)throws Exception{
        check(ToolSettings.tip("ROUND")==Brush.Tip.ROUND,"known tip");check(ToolSettings.tip("unknown")==Brush.Tip.TECHNICAL,"unknown tip");check(ToolSettings.tip(null)==Brush.Tip.TECHNICAL,"null tip");
        double[] invalid={Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY,-1,0,0.0001,1001};
        for(double n:invalid){ToolSettings p=new ToolSettings(Brush.Tip.CHISEL,0xff123456,0xff654321,n,n,n,true,true,false);check(p.width==.65,"width fallback");check(p.grid==5,"grid fallback");check(p.eraser==3,"eraser fallback");check(p.snap&&p.showGrid&&!p.intersections,"boolean preservation");}
        Random r=new Random(8127);for(int i=0;i<500;i++){double w=.001+r.nextDouble()*99,grid=.001+r.nextDouble()*999,e=.001+r.nextDouble()*99;int color=r.nextInt(),fill=r.nextInt();ToolSettings p=new ToolSettings(Brush.Tip.values()[i%5],color,fill,w,grid,e,i%2==0,i%3==0,i%7==0);check(p.width==w&&p.grid==grid&&p.eraser==e,"numeric precision");check(p.color==color&&p.fill==fill,"ARGB round trip");check(p.snap==(i%2==0)&&p.showGrid==(i%3==0)&&p.intersections==(i%7==0),"flags");}
        for(boolean visible:new boolean[]{false,true})for(boolean locked:new boolean[]{false,true})for(int opacity:new int[]{0,255}){Document.Layer l=new Document.Layer("Scope",visible,locked,Collections.emptyList(),opacity,Composition.NORMAL);check((ToolSettings.blocked(l,false)==null)==(visible&&!locked&&opacity>0),"layer eligibility");}
        Geometry.V a=new Geometry.V(0,0),b=new Geometry.V(10,0);Document.Shape line=new Document.Shape(Collections.singletonList(Geometry.Cubic.line(a,b)),false,0xff000000,0,.5);
        Document overlapping=Document.fresh(false).shape(0,-1,line).shape(0,-1,line);
        SelectionState selection=new SelectionState();selection.selectContour(overlapping,0,0,0);check(selection.valid(overlapping)&&selection.shape()==0,"select obscured first path");selection.selectContour(overlapping,0,1,0);check(selection.shape()==1,"select overlapping second path");
        try{selection.selectContour(overlapping,0,0,1);throw new AssertionError("invalid contour accepted");}catch(IllegalArgumentException expected){checks++;}check(selection.shape()==1,"failed selection retained");
        try{selection.selectContour(overlapping.layer(0,overlapping.layers.get(0).metadata("Locked",true,true)),0,0,0);throw new AssertionError("locked selection accepted");}catch(IllegalStateException expected){checks++;}
        Path dir=Files.createTempDirectory("vd-checkpoint-");try{
            File target=dir.resolve(RecoveryCheckpoint.NAME).toFile();byte[] old=encode(Document.fresh(false)),next=encode(Document.fresh(false).paper(210,297));
            RecoveryCheckpoint.preserve(new ByteArrayInputStream(old),target);check(Arrays.equals(old,Files.readAllBytes(target.toPath())),"exact previous bytes");
            for(int i=0;i<old.length;i++){try{RecoveryCheckpoint.preserve(new ByteArrayInputStream(Arrays.copyOf(old,i)),target);throw new AssertionError("accepted truncated project");}catch(RecoveryCheckpoint.InvalidProject expected){checks++;}check(Arrays.equals(old,Files.readAllBytes(target.toPath())),"checkpoint unchanged on truncation");}
            byte[] trailing=Arrays.copyOf(next,next.length+1);try{RecoveryCheckpoint.preserve(new ByteArrayInputStream(trailing),target);throw new AssertionError("accepted trailing bytes");}catch(RecoveryCheckpoint.InvalidProject expected){checks++;}
            check(Arrays.equals(old,Files.readAllBytes(target.toPath())),"checkpoint unchanged on trailing bytes");
            try{RecoveryCheckpoint.preserve(new InputStream(){@Override public int read()throws IOException{throw new IOException("injected read failure");}},target);throw new AssertionError("read failure swallowed");}catch(IOException expected){checks++;}
            check(Arrays.equals(old,Files.readAllBytes(target.toPath())),"checkpoint unchanged on I/O error");
            try{RecoveryCheckpoint.preserve(new InputStream(){long remaining=WorkspaceBackup.MAX_ENTRY+1L;@Override public int read(){if(remaining==0)return -1;remaining--;return 0;}@Override public int read(byte[] b,int off,int len){if(remaining==0)return -1;int n=(int)Math.min(remaining,len);Arrays.fill(b,off,off+n,(byte)0);remaining-=n;return n;}},target);throw new AssertionError("oversize checkpoint accepted");}catch(RecoveryCheckpoint.InvalidProject expected){checks++;}
            check(Arrays.equals(old,Files.readAllBytes(target.toPath())),"oversize leaves old checkpoint intact");
            RecoveryCheckpoint.preserve(new ByteArrayInputStream(next),target);check(Arrays.equals(next,Files.readAllBytes(target.toPath())),"rotation");try(InputStream in=Files.newInputStream(target.toPath())){Document d=Codec.read(in);check(d.width()==210&&d.height()==297,"restored dimensions");}
            try(java.util.stream.Stream<Path> paths=Files.list(dir)){check(paths.count()==1,"staged files removed");}
        }finally{try(java.util.stream.Stream<Path> paths=Files.list(dir)){for(Path p:(Iterable<Path>)paths::iterator)Files.deleteIfExists(p);}Files.deleteIfExists(dir);}
        java.util.concurrent.LinkedBlockingQueue<Runnable> ui=new java.util.concurrent.LinkedBlockingQueue<>();java.util.concurrent.atomic.AtomicInteger writes=new java.util.concurrent.atomic.AtomicInteger();Document snapshot=Document.fresh(false);File dummy=new File("no-write-needed");
        try(SerialAutosave queue=new SerialAutosave((file,doc)->{writes.incrementAndGet();},ui::add)){
            check(queue.enqueue(dummy,snapshot,result->{}),"enqueue same snapshot");Runnable callback=ui.poll(5,java.util.concurrent.TimeUnit.SECONDS);check(callback!=null,"callback queued");queue.flush(dummy,snapshot);callback.run();check(writes.get()==1&&!queue.busy(),"same snapshot flush does not replace checkpoint");
        }
        System.out.println("PASS workflow safety: "+checks+" assertions");
    }
}
