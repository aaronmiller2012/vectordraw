package com.vectordraw.core;

import java.io.*;
import java.nio.file.*;

/** Preserve one validated previous autosave before the caller replaces the current one.
 * The caller serializes access. Never replace a valid checkpoint with malformed input.
 */
public final class RecoveryCheckpoint {
    public static final String NAME="previous-autosave.vdraw";
    private RecoveryCheckpoint(){}
    public static final class InvalidProject extends IOException {
        private static final long serialVersionUID=1L;
        InvalidProject(String message,Throwable cause){super(message,cause);}
    }
    public static void preserve(InputStream source,File destination)throws IOException{
        Path target=destination.toPath().toAbsolutePath(), parent=target.getParent();
        Path temp=Files.createTempFile(parent,".checkpoint-",".tmp");
        try{
            long count=0;byte[] buf=new byte[16384];
            try(FileOutputStream out=new FileOutputStream(temp.toFile())){
                int n;while((n=source.read(buf))!=-1){count+=n;if(count>WorkspaceBackup.MAX_ENTRY)throw new InvalidProject("Previous autosave exceeds checkpoint limit",null);out.write(buf,0,n);}
                out.getFD().sync();
            }
            try(InputStream in=Files.newInputStream(temp)){Codec.read(in);}catch(IOException|IllegalArgumentException ex){throw new InvalidProject("Previous autosave is invalid",ex);}
            Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }finally{Files.deleteIfExists(temp);}
    }
}
