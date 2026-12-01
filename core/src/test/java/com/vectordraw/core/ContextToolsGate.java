package com.vectordraw.core;
import java.util.*;
import static com.vectordraw.core.ContextTools.*;
public final class ContextToolsGate {
    private static int checks;
    private static void check(boolean pass){checks++;if(!pass)throw new AssertionError("Context policy check "+checks);}
    private static boolean enabled(List<Action> actions,Command c){for(Action a:actions)if(a.command==c)return a.enabled;return false;}
    public static void main(String[] args){
        String[] tools={"Pencil","Pen","Node","Select","Erase","Object erase","Filled erase","Fill","Region fill","Line","Rect","Ellipse","Trace","Edge","Move layer","Align points","Measure distance","Measure angle","Pan","Sample","Knife","Scissors","unknown",null};
        for(String tool:tools)for(int anchors=-1;anchors<=6;anchors++)for(int flags=0;flags<16;flags++){
            boolean selected=(flags&1)!=0,handle=(flags&2)!=0,blocked=(flags&4)!=0,repeat=(flags&8)!=0;
            List<Action> actions=actions(tool,anchors,selected,handle,blocked,repeat);
            check(!actions.isEmpty()&&actions.size()<=4);
            check(actions.equals(actions(tool,anchors,selected,handle,blocked,repeat)));
            Set<Command> unique=EnumSet.noneOf(Command.class);for(Action a:actions)check(unique.add(a.command)&&!a.command.label.isEmpty());
            check(enabled(actions,Command.OPEN)==("Pen".equals(tool)&&anchors>=2&&!blocked));
            check(enabled(actions,Command.CLOSED)==("Pen".equals(tool)&&anchors>=3&&!blocked));
            check(enabled(actions,Command.DISCARD)==("Pen".equals(tool)&&anchors>0));
            check(enabled(actions,Command.COORDINATES)==("Node".equals(tool)&&selected&&handle));
            check(enabled(actions,Command.OBJECT)==(selected&&("Node".equals(tool)||"Select".equals(tool)&&!blocked)));
            check(enabled(actions,Command.BRUSH)=="Pencil".equals(tool));
            check(enabled(actions,Command.ERASER)==("Erase".equals(tool)||"Object erase".equals(tool)||"Filled erase".equals(tool)));
            check(enabled(actions,Command.TILE)==("Edge".equals(tool)&&repeat));
        }
        check(paintControls("Pen")&&!paintControls("Erase")&&!paintControls("Node")&&!paintControls(null));
        check(instruction("Pen",2,false,false).contains("finish open"));
        check(instruction("Node",0,false,false).contains("select"));
        System.out.println("ContextToolsGate PASS: "+checks+" checks");
    }
}
