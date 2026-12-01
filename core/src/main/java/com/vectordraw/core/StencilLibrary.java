package com.vectordraw.core;

import java.io.*;
import java.util.*;
import static com.vectordraw.core.Document.*;

/** A separate local library using the bounded versioned codec. No artwork or image payload is allowed. */
public final class StencilLibrary {
    private final Construction data;
    public StencilLibrary(){this(new Construction());}
    private StencilLibrary(Construction data){this.data=data;}
    public List<Construction.Folder> entries(){return data.folders;}
    public List<Integer> search(String query){String needle=Objects.requireNonNull(query).trim().toLowerCase(Locale.ROOT);List<Integer> out=new ArrayList<>();for(int i=0;i<entries().size();i++)if(entries().get(i).name.toLowerCase(Locale.ROOT).contains(needle))out.add(i);return Collections.unmodifiableList(out);}
    public StencilLibrary add(String name, Shape path){
        Outline o=Outline.custom(path);if(o.curves.size()>512)throw new IllegalArgumentException("Stencil exceeds 512 curves");
        return new StencilLibrary(data.add(name,Collections.singletonList(o.stamp(0xff000000,1))));
    }
    public StencilLibrary remove(int index){return new StencilLibrary(data.folder(index,true));}
    public StencilLibrary rename(int i,String name){return new StencilLibrary(data.rename(i,name));}
    public StencilLibrary duplicate(int i,String name){return add(name,data.folders.get(i).paths.get(0));}
    public StencilLibrary merge(StencilLibrary other){StencilLibrary next=this;for(Construction.Folder f:other.entries())next=next.add(f.name,f.paths.get(0));return next;}
    public Outline activate(int index){return Outline.custom(data.folders.get(index).paths.get(0));}
    public void write(OutputStream out)throws IOException{Codec.write(Document.fresh(false).construction(data),out);}
    public static StencilLibrary read(InputStream in)throws IOException{
        Document d=Codec.read(in);if(d.repeat||d.reference!=null||d.layers.size()!=1||!d.layers.get(0).shapes.isEmpty())throw new IOException("Invalid stencil library");
        for(Construction.Folder f:d.construction.folders)if(f.paths.size()!=1||Outline.custom(f.paths.get(0)).curves.size()>512)throw new IOException("Invalid stencil entry");
        return new StencilLibrary(d.construction);
    }
}
