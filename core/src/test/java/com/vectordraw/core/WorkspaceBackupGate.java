package com.vectordraw.core;
import java.io.*;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.*;
import static com.vectordraw.core.Document.*;
import static com.vectordraw.core.Geometry.*;
public final class WorkspaceBackupGate {
    private static int checks;
    private static void check(boolean b){checks++;if(!b)throw new AssertionError("Workspace check "+checks);}
    private static byte[] encode(Document d)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();Codec.write(d,out);return out.toByteArray();}
    private static byte[] archive(Document d,Map<String,File> files,StencilLibrary stencils)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();WorkspaceBackup.write(out,d,files,stencils);return out.toByteArray();}
    private static void reject(byte[] bytes,File stage)throws IOException{try{WorkspaceBackup.restore(new ByteArrayInputStream(bytes),stage);throw new AssertionError("Invalid backup accepted");}catch(IOException expected){checks++;check(!stage.exists());}}
    private static byte[] manual(String[] names,byte[][] payloads)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(b);d.writeInt(0x5644424b);d.writeInt(1);d.writeInt(names.length);for(int i=0;i<names.length;i++){d.writeUTF(names[i]);d.writeInt(payloads[i].length);MessageDigest h=MessageDigest.getInstance("SHA-256");h.update(names[i].getBytes(java.nio.charset.StandardCharsets.UTF_8));h.update((byte)0);d.write(h.digest(payloads[i]));d.write(payloads[i]);}d.flush();return b.toByteArray();}
    public static void main(String[] args)throws Exception{
        File root=Files.createTempDirectory("vd-backup-gate").toFile();try{
            Document current=Document.fresh(false).paper(53,97);Shape shape=Shape.poly(Arrays.asList(new V(1,1),new V(8,1),new V(8,8)),true,0xff000000,0xff334455,.1);current=current.shape(0,-1,shape);
            Document saved=Document.fresh(false).paper(33,44);File source=new File(root,"source.vdraw");Files.write(source.toPath(),encode(saved));Map<String,File> files=new LinkedHashMap<>();files.put("Saved 1",source);files.put("日本語",source);
            StencilLibrary stencils=new StencilLibrary().add("Triangle",shape);byte[] bytes=archive(current,files,stencils);File stage=new File(root,"stage");Document restored=WorkspaceBackup.restore(new ByteArrayInputStream(bytes),stage);check(Arrays.equals(encode(current),encode(restored)));check(Arrays.equals(Files.readAllBytes(source.toPath()),Files.readAllBytes(new File(stage,"gallery/Saved 1.vdraw").toPath())));check(new File(stage,"gallery/日本語.vdraw").isFile());try(InputStream in=new FileInputStream(new File(stage,WorkspaceBackup.STENCILS))){check(StencilLibrary.read(in).entries().size()==1);}
            try{WorkspaceBackup.restore(new ByteArrayInputStream(bytes),stage);throw new AssertionError("Existing directory accepted");}catch(IOException expected){checks++;check(new File(stage,WorkspaceBackup.CURRENT).isFile());}
            File bad=new File(root,"bad");for(int i=0;i<bytes.length;i++)reject(Arrays.copyOf(bytes,i),bad);Random random=new Random(1600);for(int i=0;i<500;i++){byte[] tail=bytes.clone();tail[tail.length-1-random.nextInt(Math.min(64,tail.length))]^=1;reject(tail,bad);}
            reject(Arrays.copyOf(bytes,bytes.length+1),bad);
            byte[] doc=encode(current);ByteArrayOutputStream sb=new ByteArrayOutputStream();stencils.write(sb);byte[] st=sb.toByteArray();
            for(String name:new String[]{"../outside.vdraw","gallery/../escape.vdraw","gallery/../../escape.vdraw","gallery/.vdraw","gallery/a/b.vdraw","/absolute.vdraw","current.vdraw","gallery/evil\\name.vdraw"})reject(manual(new String[]{WorkspaceBackup.CURRENT,WorkspaceBackup.STENCILS,name},new byte[][]{doc,st,doc}),bad);
            reject(manual(new String[]{WorkspaceBackup.CURRENT,"gallery/x.vdraw"},new byte[][]{doc,doc}),bad);reject(manual(new String[]{WorkspaceBackup.CURRENT,WorkspaceBackup.STENCILS},new byte[][]{doc,doc}),bad);reject(manual(new String[]{WorkspaceBackup.CURRENT,WorkspaceBackup.STENCILS,"gallery/x.vdraw"},new byte[][]{doc,st,new byte[]{1,2,3}}),bad);
            ByteArrayOutputStream hostile=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(hostile);d.writeInt(0x5644424b);d.writeInt(1);d.writeInt(2);d.writeUTF(WorkspaceBackup.CURRENT);d.writeInt(Integer.MAX_VALUE);reject(hostile.toByteArray(),bad);
            check(!new File(root,"outside.vdraw").exists());check(Arrays.equals(encode(saved),Files.readAllBytes(source.toPath())));
            Map<String,File> tooMany=new HashMap<>();for(int i=0;i<33;i++)tooMany.put("Project "+i,source);try{archive(current,tooMany,stencils);throw new AssertionError("Too many entries accepted");}catch(IOException expected){checks++;}
            check(WorkspaceBackup.validName("日本語"));check(!WorkspaceBackup.validName("../bad"));check(!WorkspaceBackup.validName(" "));
        }finally{WorkspaceBackup.discard(root);}System.out.println("PASS workspace backup: "+checks+" assertions");
    }
}
