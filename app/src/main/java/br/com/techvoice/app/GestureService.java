package br.com.techvoice.app;

import android.accessibilityservice.*;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;

public class GestureService extends AccessibilityService {
    static GestureService active;

    @Override protected void onServiceConnected() {
        active = this;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    @Override public void onDestroy() {
        active = null;
        super.onDestroy();
    }

    public void swipe(boolean up) {
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        Path p = new Path();
        p.moveTo(w*0.5f,h*(up?0.78f:0.28f));
        p.lineTo(w*0.5f,h*(up?0.28f:0.78f));
        dispatchGesture(new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(p,0,350))
            .build(),null,null);
    }

    public void tap() {
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        Path p = new Path();
        p.moveTo(w*0.5f,h*0.5f);
        dispatchGesture(new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(p,0,80))
            .build(),null,null);
    }
}
