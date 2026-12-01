package com.vectordraw.core;
import static com.vectordraw.core.PressPolicy.Result.*;
public final class PressPolicyGate {
    private static int checks;
    private static void check(boolean b){checks++;if(!b)throw new AssertionError("Press policy "+checks);}
    public static void main(String[] args){
        for(int slop=1;slop<=32;slop++)for(int x=-40;x<=40;x++)for(int y=-40;y<=40;y++){
            boolean moved=Math.hypot(x,y)>slop;
            PressPolicy a=new PressPolicy(slop,false),b=new PressPolicy(slop,true);
            check(a.move(x,y)==(moved?CANCELLED:PENDING));
            check(b.move(x,y)==(!moved?PENDING:Math.abs(y)>Math.abs(x)?SCRUB:CANCELLED));
            PressPolicy.Result prior=b.result();check(b.move(0,0)==prior);check(b.cancel()==CANCELLED&&b.move(0,99)==CANCELLED);
        }
        for(int i=0;i<=255;i++){check(PressPolicy.opacity(i,0)==i);check(PressPolicy.opacity(i,10000)==255);check(PressPolicy.opacity(i,-10000)==0);}
        check(PressPolicy.width(.65,120)==1.3);check(PressPolicy.width(.65,-120)==.325);check(PressPolicy.width(100,120)==100);check(PressPolicy.width(.001,-120)==.001);
        check(new PressPolicy(8,true).move(Double.NaN,0)==CANCELLED);
        System.out.println("PressPolicyGate PASS: "+checks+" checks");
    }
}
