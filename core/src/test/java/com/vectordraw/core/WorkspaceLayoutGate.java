package com.vectordraw.core;
public final class WorkspaceLayoutGate {
    static int checks;
    static void check(boolean ok){checks++;if(!ok)throw new AssertionError("workspace check "+checks);}
    public static void main(String[] args){
        for(int w=240;w<=1000;w+=4)for(float f:new float[]{.85f,1,1.15f,1.3f,1.5f,2f,3f}){
            int g=WorkspaceLayout.globalColumns(w,f),t=WorkspaceLayout.topColumns(w,f),d=WorkspaceLayout.drawerColumns(w,f);
            check(g==3||g==6);check(t==3||t==5);check(d==2||d==3);
            check(w/g>=48);check(w/t>=48);check(w/d>=48);
            check(WorkspaceLayout.railWidth(f)>=48&&WorkspaceLayout.railWidth(f)<=100);
            int dock=WorkspaceLayout.layerDockWidth(w,f);check(dock>=48&&dock<=114);check(w-dock-WorkspaceLayout.railWidth(f)>=92);
            for(int n=1;n<=6;n++){int c=WorkspaceLayout.contextColumns(w,f,n);check(c>=1&&c<=n&&c<=4);check(w/c>=48);}
        }
        // 039 rail: Brushes, Bézier, Select, Eraser, Fill (hold each for its flyout), Text, Touch. Pencil and Pan light none.
        String[] tools={"Pen","Node","Erase","Object erase","Filled erase","Fill","Region fill","Line","Rect","Ellipse","Trace","Select","Sample","Knife","Scissors","Pan","Pencil","Move layer"};
        String[] groups={"Bézier","Select","Eraser","Fill"};
        for(int i=0;i<tools.length;i++){int hits=0;for(String group:groups)if(WorkspaceLayout.activeRail(tools[i],group))hits++;check(hits==(i<15?1:0));}
        check(WorkspaceLayout.globalColumns(384,1)==6);check(WorkspaceLayout.globalColumns(384,2)==3);check(WorkspaceLayout.contextColumns(384,1,4)==4);check(WorkspaceLayout.contextColumns(384,2,4)==2);
        System.out.println("WorkspaceLayoutGate PASS: "+checks+" checks");
    }
}
