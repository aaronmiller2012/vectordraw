package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.EditorCommands.*;
public final class EditorCommandsGate {
    private static int checks;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("Command check "+checks);}
    public static void main(String[] args){
        Set<Id> mapped=EnumSet.noneOf(Id.class);
        for(ContextTools.Command c:ContextTools.Command.values())check(mapped.add(contextual(c)));
        for(Id id:Id.values())check(!id.label.isEmpty()&&!id.icon.isEmpty()&&!id.home.isEmpty());
        String[] modes={"Pencil","Pen","Select","Node","Edge","Pan"};
        for(String mode:modes)for(int n=0;n<=5;n++)for(int bits=0;bits<128;bits++){
            boolean selected=(bits&1)!=0,handle=(bits&2)!=0,repeat=(bits&4)!=0,locked=(bits&8)!=0,clip=(bits&16)!=0,history=(bits&32)!=0,objects=(bits&64)!=0;
            String block=locked?"Locked":null,unclipped=locked?"Locked":clip?"Clipped":null;
            State s=new State(mode,n,selected,handle,repeat,block,unclipped,block,unclipped,history,history,objects);
            check((unavailable(Id.OPEN,s)==null)==(mode.equals("Pen")&&n>=2&&!locked));
            check((unavailable(Id.CLOSED,s)==null)==(mode.equals("Pen")&&n>=3&&!locked));
            check((unavailable(Id.PICK,s)==null)==(!repeat&&!locked&&!clip&&objects));
            check((unavailable(Id.COORDINATES,s)==null)==(selected&&handle&&!locked));
            check((unavailable(Id.CONTOUR,s)==null)==(selected&&!locked));
            for(Id id:new Id[]{Id.MOVE_OBJECT,Id.DUPLICATE_OBJECT,Id.DELETE_OBJECT,Id.OBJECT})check((unavailable(id,s)==null)==(selected&&!locked&&!clip));
            check((unavailable(Id.CLEAR_SELECTION,s)==null)==selected);
            check((unavailable(Id.DISCARD,s)==null)==(n>0));
            check((unavailable(Id.TILE,s)==null)==repeat);
            check((unavailable(Id.UNDO,s)==null)==history);
            check((unavailable(Id.REDO,s)==null)==history);
            check(unavailable(Id.SELECT_NODES,s)==null&&unavailable(Id.SAMPLE,s)==null);
            List<ContextTools.Action> a=ContextTools.actions(mode,n,selected,handle,locked,repeat), b=new ArrayList<>();
            for(ContextTools.Action action:a)b.add(new ContextTools.Action(action.command,!action.enabled));
            check(sameSlots(a,b));check(!sameSlots(a,null));
            b.remove(0);check(!sameSlots(a,b));
        }
        check(!sameSlots(ContextTools.actions("Pen",0,false,false,false,false),ContextTools.actions("Pencil",0,false,false,false,false)));
        System.out.println("EditorCommandsGate PASS: "+checks+" checks");
    }
}
