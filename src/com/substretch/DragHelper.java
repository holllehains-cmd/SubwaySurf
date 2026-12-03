package com.substretch;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

public class DragHelper implements View.OnTouchListener {
    private float dX, dY;
    private boolean dragging;

    public static void attach(View v) {
        v.setOnTouchListener(new DragHelper());
    }

    @Override
    public boolean onTouch(View v, MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                dX = v.getX() - e.getRawX();
                dY = v.getY() - e.getRawY();
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                float nx = e.getRawX() + dX;
                float ny = e.getRawY() + dY;
                ViewGroup p = (ViewGroup) v.getParent();
                if (p != null) {
                    nx = Math.max(0, Math.min(nx, p.getWidth()  - v.getWidth()));
                    ny = Math.max(0, Math.min(ny, p.getHeight() - v.getHeight()));
                }
                v.setX(nx);
                v.setY(ny);
                dragging = true;
                return true;
            case MotionEvent.ACTION_UP:
                if (!dragging) v.performClick();
                return true;
        }
        return false;
    }
}
