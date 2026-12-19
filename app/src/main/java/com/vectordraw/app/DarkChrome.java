package com.vectordraw.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.widget.Button;

/** Shared dark UI tokens. The document/artboard colors are not changed. */
final class DarkChrome {
    static final int BG=0xff13171b, PANEL=0xff20262c, TILE=0xff2a333b, LINE=0xff414c55, TEXT=0xffedf2f5, MUTED=0xffb4c0ca, ACCENT=0xff84d9df, SELECTED=0xff264d53, WARN=0xffffbb94;
    private DarkChrome(){}
    static int dp(Context c,float value){return Math.round(c.getResources().getDisplayMetrics().density*value);}
    static GradientDrawable rounded(Context c,int color,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,10));if(stroke!=0)d.setStroke(dp(c,1),stroke);return d;}
    static void style(Button b,boolean selected){Context c=b.getContext();b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x38ffffff),rounded(c,selected?SELECTED:TILE,selected?ACCENT:LINE),null));b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{0xff77838d,selected?ACCENT:TEXT}));b.setSelected(selected);b.setAllCaps(false);}
    static void icon(Button b,String name,boolean selected){Icon d=new Icon(name,selected?ACCENT:TEXT);int sz=dp(b.getContext(),18);d.setBounds(0,0,sz,sz);b.setCompoundDrawables(null,d,null,null);b.setCompoundDrawablePadding(dp(b.getContext(),3));}
    static final class Icon extends Drawable {
        final String kind; final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); int alpha=255;
        Icon(String kind,int color){this.kind=kind;p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);}
        void lines(Canvas c,float... xy){Path q=new Path();q.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)q.lineTo(xy[i],xy[i+1]);c.drawPath(q,p);}
        @Override public void draw(Canvas c){Rect r=getBounds();int s=c.save();c.translate(r.left,r.top);c.scale(r.width()/24f,r.height()/24f);switch(kind){
            case "folder":lines(c,3,7,3,20,21,20,21,7,11,7,9,4,3,4,3,7);break;
            case "export":lines(c,12,15,12,3,7,8);lines(c,12,3,17,8);lines(c,4,13,4,21,20,21,20,13);break;
            case "pen":lines(c,4,20,7,13,17,3,21,7,11,17,4,20);lines(c,7,13,11,17);break;
            case "round":lines(c,3,18,18,3);c.drawCircle(18,4,2.5f,p);break;
            case "ink":lines(c,12,2,4,12,12,22,20,12,12,2,12,13);c.drawCircle(12,14,1.6f,p);break;
            case "chisel":lines(c,3,18,16,3,22,9,9,22,3,18);lines(c,13,6,19,12);break;
            case "taper":{Path q=new Path();q.moveTo(3,21);q.cubicTo(11,4,18,5,21,3);q.cubicTo(19,13,10,17,3,21);c.drawPath(q,p);break;}
            case "select":lines(c,5,3,5,21,10,15,14,22,17,20,13,13,21,12,5,3);break;
            case "nodes":lines(c,4,18,12,6,20,18);for(float[] q:new float[][]{{4,18},{12,6},{20,18}})c.drawRect(q[0]-2,q[1]-2,q[0]+2,q[1]+2,p);break;
            case "shapes":c.drawRect(3,3,12,12,p);c.drawCircle(16,16,5,p);break;
            case "circle":c.drawCircle(12,12,9,p);break;
            case "rect":c.drawRect(3,5,21,19,p);break;
            case "line":lines(c,4,20,20,4);c.drawCircle(4,20,2,p);c.drawCircle(20,4,2,p);break;
            case "layers":lines(c,2,9,12,3,22,9,12,15,2,9);lines(c,2,13,12,19,22,13);lines(c,2,17,12,23,22,17);break;
            case "snap":lines(c,5,3,5,13,8,18,12,20,16,18,19,13,19,3,14,3,14,12,12,14,10,12,10,3,5,3);break;
            case "ruler":lines(c,2,15,15,2,22,9,9,22,2,15);lines(c,7,10,10,13);lines(c,11,6,14,9);break;
            case "grid":for(int i=4;i<=20;i+=8){lines(c,i,4,i,20);lines(c,4,i,20,i);}break;
            case "photo":c.drawRect(3,4,21,20,p);c.drawCircle(8,9,2,p);lines(c,3,18,10,12,14,16,18,10,21,14);break;
            case "erase":lines(c,3,14,14,3,21,10,10,21,3,14);lines(c,8,9,15,16);lines(c,10,21,22,21);break;
            case "fill":lines(c,4,10,11,3,20,12,12,20,4,12,4,10);lines(c,9,2,15,8);lines(c,4,11,20,11);break;
            case "scissors":c.drawCircle(6,18,3,p);c.drawCircle(18,18,3,p);lines(c,8,16,20,3);lines(c,16,16,4,3);break;
            case "move":lines(c,12,2,12,22);lines(c,2,12,22,12);lines(c,9,5,12,2,15,5);lines(c,9,19,12,22,15,19);lines(c,5,9,2,12,5,15);lines(c,19,9,22,12,19,15);break;
            case "text":lines(c,4,4,20,4);lines(c,12,4,12,20);lines(c,8,20,16,20);break;
            case "view":{Path q=new Path();q.moveTo(2,12);q.quadTo(12,-1,22,12);q.quadTo(12,25,2,12);c.drawPath(q,p);c.drawCircle(12,12,3,p);break;}
            case "lock":c.drawRect(5,10,19,21,p);c.drawArc(7,2,17,14,180,180,false,p);break;case "unlock":c.drawRect(5,10,19,21,p);c.drawArc(7,2,17,14,180,150,false,p);break;case "hidden":{Path q=new Path();q.moveTo(2,12);q.quadTo(12,-1,22,12);q.quadTo(12,25,2,12);c.drawPath(q,p);lines(c,4,21,20,3);break;}
            case "minus":lines(c,4,12,20,12);break;
            case "plus":lines(c,12,4,12,20);lines(c,4,12,20,12);break;
            case "undo":case "redo":if(kind.equals("redo")){c.translate(24,0);c.scale(-1,1);}lines(c,9,5,3,11,9,17);c.drawArc(3,9,21,23,-90,130,false,p);break;
            case "trash":lines(c,5,6,19,6,18,21,6,21,5,6);lines(c,3,6,21,6);lines(c,9,6,9,3,15,3,15,6);break;
            case "check":lines(c,3,12,9,18,21,5);break;
            case "symmetry":for(int j=0;j<6;j++){int a=c.save();c.rotate(j*60,12,12);lines(c,12,12,12,2);c.restoreToCount(a);}c.drawCircle(12,12,3,p);break;
            case "nudge":c.drawRect(9,9,15,15,p);lines(c,12,1,9,4,15,4,12,1);lines(c,12,23,9,20,15,20,12,23);lines(c,1,12,4,9,4,15,1,12);lines(c,23,12,20,9,20,15,23,12);break;
            case "array":c.drawRect(2,14,8,20,p);c.drawRect(9,9,15,15,p);c.drawRect(16,4,22,10,p);break;
            case "dropper":lines(c,4,20,13,11);lines(c,11,9,15,13);lines(c,13,11,18,6);c.drawCircle(19,5,2.5f,p);lines(c,4,20,3,21);break;
            case "knife":lines(c,3,21,14,10,21,3,19,11,14,16,10,14);lines(c,3,21,10,14);break;
            case "region":c.drawRect(3,3,21,21,p);lines(c,12,3,12,21);lines(c,3,12,12,12);break;
            case "settings":c.drawCircle(12,12,3,p);for(int j=0;j<8;j++){int a=c.save();c.rotate(j*45,12,12);lines(c,12,2,12,6);c.restoreToCount(a);}c.drawCircle(12,12,8,p);break;
            default:lines(c,4,6,20,6);lines(c,4,12,20,12);lines(c,4,18,20,18);break;
        }c.restoreToCount(s);}
        @Override public void setAlpha(int a){alpha=a;p.setAlpha(a);invalidateSelf();}
        @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}
