package com.vectordraw.app;

import android.annotation.SuppressLint;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewTreeObserver;
import android.view.accessibility.AccessibilityNodeInfo;
import com.vectordraw.core.PressPolicy;

/** Native click/long-click recognition, with stricter motion cancellation for toolbar controls.
 * Never attached to the drawing surface. Native View supplies timing, accessibility and haptic.
 */
final class ControlPress {
    private ControlPress(){}
    interface Scrub { void start(); void preview(double upDp); void finish(boolean commit); }
    static void hold(View view,String label,Runnable action){
        view.setOnLongClickListener(v->{action.run();return true;});
        view.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);
                if(host.isEnabled()){info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_LONG_CLICK);info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_LONG_CLICK,label));}
            }
        });
        bind(view,null);
    }
    static void scrub(View view,Scrub scrub){bind(view,scrub);}
    // Stationary taps go unchanged to native View. Only cancelled or scrub gestures are consumed.
    @SuppressLint("ClickableViewAccessibility")
    private static void bind(View view,Scrub scrub){
        class Listener implements View.OnTouchListener,View.OnAttachStateChangeListener,ViewTreeObserver.OnWindowFocusChangeListener {
            PressPolicy policy; int pointer=-1; float x,y; boolean nativeCancelled,scrubbing;
            private void cancelNative(View v,MotionEvent event){
                if(nativeCancelled)return;
                nativeCancelled=true;
                MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);
                v.onTouchEvent(cancel);cancel.recycle();v.cancelLongPress();v.setPressed(false);
            }
            private ViewTreeObserver observer;
            private void end(View v,boolean commit){
                boolean hadScrub=scrubbing; scrubbing=false;policy=null;pointer=-1;
                if(v.getParent()!=null&&scrub!=null)v.getParent().requestDisallowInterceptTouchEvent(false);
                if(hadScrub)scrub.finish(commit);
            }
            private void abort(){
                if(policy==null)return;
                nativeCancelled=true;view.cancelPendingInputEvents();view.cancelLongPress();view.setPressed(false);end(view,false);
            }
            @Override public void onWindowFocusChanged(boolean focus){if(!focus)abort();}
            @Override public void onViewAttachedToWindow(View v){observer=v.getViewTreeObserver();observer.addOnWindowFocusChangeListener(this);}
            @Override public void onViewDetachedFromWindow(View v){abort();if(observer!=null&&observer.isAlive())observer.removeOnWindowFocusChangeListener(this);observer=null;}

            @Override public boolean onTouch(View v,MotionEvent e){
                int a=e.getActionMasked();
                if(a==MotionEvent.ACTION_DOWN){
                    end(v,false);nativeCancelled=false;pointer=e.getPointerId(0);x=e.getX();y=e.getY();
                    policy=new PressPolicy(ViewConfiguration.get(v.getContext()).getScaledTouchSlop(),scrub!=null);
                    if(scrub!=null&&v.getParent()!=null)v.getParent().requestDisallowInterceptTouchEvent(true);
                    return false;
                }
                if(policy==null)return nativeCancelled;
                int index=e.findPointerIndex(pointer);
                boolean cancelled=a==MotionEvent.ACTION_CANCEL||a==MotionEvent.ACTION_POINTER_DOWN||a==MotionEvent.ACTION_POINTER_UP||e.getPointerCount()!=1||index<0||(Build.VERSION.SDK_INT>=33&&(e.getFlags()&MotionEvent.FLAG_CANCELED)!=0);
                if(cancelled){cancelNative(v,e);end(v,false);return true;}
                if(a==MotionEvent.ACTION_MOVE||a==MotionEvent.ACTION_UP){
                    for(int k=0;k<e.getHistorySize();k++)policy.move(e.getHistoricalX(index,k)-x,e.getHistoricalY(index,k)-y);
                    double dx=e.getX(index)-x,dy=e.getY(index)-y;
                    PressPolicy.Result result=policy.move(dx,dy);
                    if(result!=PressPolicy.Result.PENDING){
                        cancelNative(v,e);
                        if(result==PressPolicy.Result.SCRUB){
                            if(!scrubbing){scrub.start();scrubbing=true;}
                            scrub.preview(-dy/v.getResources().getDisplayMetrics().density);
                        }
                    }
                    if(a==MotionEvent.ACTION_UP){boolean consumed=nativeCancelled;end(v,scrubbing);return consumed;}
                    return nativeCancelled;
                }
                return nativeCancelled;
            }
        }
        Listener listener=new Listener();view.setOnTouchListener(listener);view.addOnAttachStateChangeListener(listener);
        if(view.isAttachedToWindow())listener.onViewAttachedToWindow(view);
    }
}
