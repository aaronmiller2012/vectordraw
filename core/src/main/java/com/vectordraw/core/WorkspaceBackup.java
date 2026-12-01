package com.vectordraw.core;

import java.io.*;
import java.security.*;
import java.util.*;

/** Versioned, bounded portable workspace. Restore only into an unused staging directory. */
public final class WorkspaceBackup {
    private WorkspaceBackup() {}
    private static final int MAGIC=0x5644424b, VERSION=1;
    public static final int MAX_ENTRY=24*1024*1024, MAX_GALLERY=32;
    public static final long MAX_TOTAL=320L*1024*1024;
    public static final String CURRENT="current.vdraw", STENCILS="shared-stencils.vdraw";
    public static boolean validName(String name) {
        return name!=null&&name.matches("[\\p{L}\\p{N} _-]{1,60}")&&!name.trim().isEmpty();
    }
    private static boolean validEntry(String name){
        return CURRENT.equals(name)||STENCILS.equals(name)||name.startsWith("gallery/")&&name.endsWith(".vdraw")&&validName(name.substring(8,name.length()-6));
    }
    private static byte[] digest(String name,byte[] b){try{MessageDigest d=MessageDigest.getInstance("SHA-256");d.update(name.getBytes(java.nio.charset.StandardCharsets.UTF_8));d.update((byte)0);return d.digest(b);}catch(NoSuchAlgorithmException e){throw new AssertionError(e);}}
    private static byte[] bounded(InputStream in)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[16384];int n;
        while((n=in.read(buf))!=-1){if(n==0)continue;if(out.size()>MAX_ENTRY-n)throw new IOException("Workspace entry exceeds limit");out.write(buf,0,n);}return out.toByteArray();
    }
    private static void validate(String name,byte[] bytes)throws IOException{
        if(STENCILS.equals(name))StencilLibrary.read(new ByteArrayInputStream(bytes));else Codec.read(new ByteArrayInputStream(bytes));
    }
    private static long entry(DataOutputStream out,String name,byte[] bytes,long total)throws IOException{
        if(!validEntry(name)||bytes.length<1||bytes.length>MAX_ENTRY||total>MAX_TOTAL-bytes.length)throw new IOException("Invalid workspace entry or size limit");
        validate(name,bytes);out.writeUTF(name);out.writeInt(bytes.length);out.write(digest(name,bytes));out.write(bytes);return total+bytes.length;
    }
    /** Sources must remain stable for the duration of this call. Caller owns the output stream. */
    public static void write(OutputStream stream,Document current,Map<String,File> gallery,StencilLibrary stencils)throws IOException{
        if(gallery.size()>MAX_GALLERY)throw new IOException("Gallery limit exceeded");
        for(String name:gallery.keySet())if(!validName(name))throw new IOException("Invalid project name: "+name);
        DataOutputStream out=new DataOutputStream(new BufferedOutputStream(stream));out.writeInt(MAGIC);out.writeInt(VERSION);out.writeInt(2+gallery.size());
        ByteArrayOutputStream data=new ByteArrayOutputStream();Codec.write(current,data);long total=entry(out,CURRENT,data.toByteArray(),0);
        data.reset();stencils.write(data);total=entry(out,STENCILS,data.toByteArray(),total);
        for(Map.Entry<String,File> p:new TreeMap<>(gallery).entrySet())try(InputStream in=new FileInputStream(p.getValue())){total=entry(out,"gallery/"+p.getKey()+".vdraw",bounded(in),total);}
        out.flush();
    }
    /** No existing data is replaced. The caller must publish only a successfully validated stage. */
    public static Document restore(InputStream stream,File stage)throws IOException{
        if(!stage.mkdir())throw new IOException("Restore requires a new staging directory");
        boolean success=false;
        try{
            File gallery=new File(stage,"gallery");if(!gallery.mkdir())throw new IOException("Cannot stage gallery");
            DataInputStream in=new DataInputStream(new BufferedInputStream(stream));
            if(in.readInt()!=MAGIC||in.readInt()!=VERSION)throw new IOException("Unsupported workspace backup");
            int count=in.readInt();if(count<2||count>MAX_GALLERY+2)throw new IOException("Invalid workspace entry count");
            Set<String> seen=new HashSet<>();long total=0;Document current=null;
            for(int i=0;i<count;i++){
                String name=in.readUTF();if(!validEntry(name)||!seen.add(name))throw new IOException("Unexpected or duplicate workspace entry");
                int size=in.readInt();if(size<1||size>MAX_ENTRY||total>MAX_TOTAL-size)throw new IOException("Workspace size limit exceeded");total+=size;
                byte[] hash=new byte[32],data=new byte[size];in.readFully(hash);in.readFully(data);
                if(!MessageDigest.isEqual(hash,digest(name,data)))throw new IOException("Workspace checksum mismatch: "+name);
                if(CURRENT.equals(name))current=Codec.read(new ByteArrayInputStream(data));else validate(name,data);
                File file=new File(stage,name);try(FileOutputStream out=new FileOutputStream(file)){out.write(data);out.getFD().sync();}
            }
            if(current==null||!seen.contains(STENCILS)||in.read()!=-1)throw new IOException("Incomplete workspace or trailing data");
            success=true;return current;
        }finally{if(!success)discard(stage);}
    }
    /** Only used for a staging tree created by this application; never follows a symlink. */
    public static void discard(File f){if(java.nio.file.Files.isSymbolicLink(f.toPath())){f.delete();return;}File[] children=f.listFiles();if(children!=null)for(File child:children)discard(child);f.delete();}
}
