package com.vectordraw.app;

import android.util.AtomicFile;
import java.io.*;
import java.util.*;
import com.vectordraw.core.*;

/** Workspace generations are immutable as a set until an atomic pointer activates one. */
final class WorkspaceStore {
    private final File root;private final AtomicFile pointer;
    WorkspaceStore(File root){this.root=root;pointer=new AtomicFile(new File(root,"workspace-selection"));}
    private File resolve(String id)throws IOException{
        if(id.isEmpty())return root;
        if(!id.matches("workspace-[0-9a-f-]{36}"))throw new IOException("Invalid workspace identifier");
        File dir=new File(root,id);if(!dir.isDirectory())throw new IOException("Workspace directory is missing");return dir;
    }
    private String[] selection()throws IOException{
        try(DataInputStream in=new DataInputStream(pointer.openRead())){String a=in.readUTF(),b=in.readUTF();if(in.read()!=-1)throw new IOException("Invalid workspace selection");return new String[]{a,b};}
        catch(FileNotFoundException e){if(pointer.getBaseFile().exists()||new File(pointer.getBaseFile()+".bak").exists())throw e;return new String[]{"",""};}
    }
    File current()throws IOException{return resolve(selection()[0]);}
    File previous()throws IOException{String[] s=selection();if(s[0].equals(s[1]))throw new IOException("No previous workspace");return resolve(s[1]);}
    File stage(){return new File(root,"workspace-"+UUID.randomUUID());}
    private String id(File dir)throws IOException{if(dir.equals(root))return "";if(!root.equals(dir.getParentFile()))throw new IOException("Invalid workspace directory");String id=dir.getName();resolve(id);return id;}
    void activate(File next)throws IOException{
        String before=selection()[0],after=id(next);if(before.equals(after))return;
        FileOutputStream out=pointer.startWrite();try{DataOutputStream d=new DataOutputStream(out);d.writeUTF(after);d.writeUTF(before);d.flush();out.getFD().sync();pointer.finishWrite(out);}catch(IOException|RuntimeException e){pointer.failWrite(out);throw e;}
        // Verify activation: AtomicFile.finishWrite has a void return value.
        if(!after.equals(selection()[0]))throw new IOException("Workspace activation failed");
    }
    static Document readCurrent(File dir)throws IOException{try(InputStream in=new AtomicFile(new File(dir,WorkspaceBackup.CURRENT)).openRead()){return Codec.read(in);}}
}
