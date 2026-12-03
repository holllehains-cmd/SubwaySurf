package com.substretch;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.WeakHashMap;

public class StretchMenu {

    static final String TAG   = "SubStretch";
    static final String PREFS = "substretch";
    static final String K_SX  = "scale_x";
    static final String K_SY  = "scale_y";

    private Activity     mActivity;
    private View         mUnityView;
    private LinearLayout mPanel;
    private boolean      mVisible = false;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private int mScaleX = 100; // *0.01 = real scale
    private int mScaleY = 100;

    // ── Installer ────────────────────────────────────────────────────
    public static class Installer implements Application.ActivityLifecycleCallbacks {
        private final WeakHashMap<Activity, StretchMenu> map = new WeakHashMap<>();
        @Override public void onActivityCreated(Activity a, Bundle b) {
            if (map.containsKey(a)) return;
            StretchMenu m = new StretchMenu();
            m.attach(a);
            map.put(a, m);
        }
        @Override public void onActivityStarted(Activity a) {}
        @Override public void onActivityResumed(Activity a) {}
        @Override public void onActivityPaused(Activity a) {}
        @Override public void onActivityStopped(Activity a) {}
        @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
        @Override public void onActivityDestroyed(Activity a) { map.remove(a); }
    }

    void attach(Activity a) {
        mActivity = a;
        mHandler.postDelayed(() -> {
            loadPrefs(a);
            buildOverlay(a);
        }, 1500);
    }

    View findUnityView(Activity a) {
        ViewGroup dec = (ViewGroup) a.getWindow().getDecorView();
        return scan(dec);
    }

    View scan(ViewGroup vg) {
        for (int i = 0; i < vg.getChildCount(); i++) {
            View v = vg.getChildAt(i);
            String n = v.getClass().getSimpleName();
            if (n.contains("Unity") || n.contains("GL") || n.contains("Surface")) return v;
            if (v instanceof ViewGroup) {
                View r = scan((ViewGroup) v);
                if (r != null) return r;
            }
        }
        return null;
    }

    void buildOverlay(Activity a) {
        DisplayMetrics dm = a.getResources().getDisplayMetrics();
        float dp = dm.density;

        // Toggle button
        Button toggle = new Button(a);
        toggle.setText("↔");
        toggle.setTextSize(18);
        toggle.setAllCaps(false);
        toggle.setTextColor(Color.WHITE);
        bg(toggle, 0xCC0D1B2A, 0xFF00B4D8);

        FrameLayout.LayoutParams tLP = new FrameLayout.LayoutParams((int)(48*dp),(int)(48*dp));
        tLP.gravity = Gravity.TOP | Gravity.LEFT;
        toggle.setLayoutParams(tLP);

        // Panel
        mPanel = new LinearLayout(a);
        mPanel.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setColor(0xEE0A1628);
        panelBg.setCornerRadius(14*dp);
        mPanel.setBackground(panelBg);
        mPanel.setPadding((int)(14*dp),(int)(14*dp),(int)(14*dp),(int)(14*dp));

        FrameLayout.LayoutParams pLP = new FrameLayout.LayoutParams((int)(240*dp), ViewGroup.LayoutParams.WRAP_CONTENT);
        pLP.gravity = Gravity.TOP | Gravity.LEFT;
        mPanel.setLayoutParams(pLP);

        // Title
        TextView title = new TextView(a);
        title.setText("↔ Subway Stretch");
        title.setTextColor(0xFF00B4D8);
        title.setTextSize(13);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams titleLP = new LinearLayout.LayoutParams(-1,-2);
        titleLP.bottomMargin = (int)(10*dp);
        title.setLayoutParams(titleLP);
        mPanel.addView(title);

        // Scale X slider
        mPanel.addView(sliderRow(a, "Ширина (X)", 50, 200, mScaleX, dp, val -> {
            mScaleX = val;
            savePrefs(a);
            applyScale(a);
        }));

        // Scale Y slider
        mPanel.addView(sliderRow(a, "Высота (Y)", 50, 200, mScaleY, dp, val -> {
            mScaleY = val;
            savePrefs(a);
            applyScale(a);
        }));

        // Divider
        View div = new View(a);
        LinearLayout.LayoutParams divLP = new LinearLayout.LayoutParams(-1,1);
        divLP.topMargin = divLP.bottomMargin = (int)(8*dp);
        div.setLayoutParams(divLP);
        div.setBackgroundColor(0x3300B4D8);
        mPanel.addView(div);

        // Presets row
        TextView presetsLabel = new TextView(a);
        presetsLabel.setText("ПРЕСЕТЫ");
        presetsLabel.setTextColor(0xFF6B7280);
        presetsLabel.setTextSize(9);
        mPanel.addView(presetsLabel);

        LinearLayout presets = new LinearLayout(a);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams presLP = new LinearLayout.LayoutParams(-1,-2);
        presLP.topMargin = (int)(4*dp);
        presets.setLayoutParams(presLP);

        String[][] ps = {{"Норм","100","100"},{"Шире","140","100"},{"Выше","100","140"},{"4:3","133","100"}};
        for (String[] p : ps) {
            Button pb = new Button(a);
            pb.setText(p[0]);
            pb.setTextSize(10);
            pb.setAllCaps(false);
            pb.setTextColor(Color.WHITE);
            LinearLayout.LayoutParams pbLP = new LinearLayout.LayoutParams(0,(int)(32*dp),1f);
            pbLP.setMargins(2,0,2,0);
            pb.setLayoutParams(pbLP);
            bg(pb, 0xFF16213E, 0xFF334455);
            final int px = Integer.parseInt(p[1]);
            final int py = Integer.parseInt(p[2]);
            pb.setOnClickListener(v -> {
                mScaleX = px; mScaleY = py;
                savePrefs(a);
                applyScale(a);
                // Rebuild to reflect new values - simple approach
                mHandler.postDelayed(() -> {
                    ViewGroup root = (ViewGroup)((ViewGroup) mPanel.getParent().getParent());
                    root.post(() -> {
                        // Can't easily update SeekBars without refs, user sees values update on reopen
                    });
                }, 50);
            });
            presets.addView(pb);
        }
        mPanel.addView(presets);

        // Reset button
        Button reset = new Button(a);
        reset.setText("↺ Сброс");
        reset.setTextSize(11);
        reset.setAllCaps(false);
        reset.setTextColor(Color.WHITE);
        bg(reset, 0xFF1A0A0A, 0xFFE94560);
        LinearLayout.LayoutParams rLP = new LinearLayout.LayoutParams(-1,(int)(36*dp));
        rLP.topMargin = (int)(8*dp);
        reset.setLayoutParams(rLP);
        reset.setOnClickListener(v -> {
            mScaleX = 100; mScaleY = 100;
            savePrefs(a);
            applyScale(a);
        });
        mPanel.addView(reset);

        mPanel.setVisibility(View.GONE);

        // Overlay
        FrameLayout overlay = new FrameLayout(a);
        overlay.setTag("substretch_overlay");
        overlay.setLayoutParams(new FrameLayout.LayoutParams(-1,-1));
        overlay.addView(toggle);
        overlay.addView(mPanel);

        toggle.setOnClickListener(v -> {
            mVisible = !mVisible;
            mPanel.setVisibility(mVisible ? View.VISIBLE : View.GONE);
        });

        DragHelper.attach(toggle);
        DragHelper.attach(mPanel);

        // Initial positions (top-right)
        toggle.post(() -> {
            ViewGroup par = (ViewGroup) toggle.getParent();
            if (par != null) {
                toggle.setX(par.getWidth() - toggle.getWidth() - (int)(8*dp));
                toggle.setY((int)(80*dp));
            }
        });
        mPanel.post(() -> {
            ViewGroup par = (ViewGroup) mPanel.getParent();
            if (par != null) {
                mPanel.setX(par.getWidth() - mPanel.getWidth() - (int)(8*dp));
                mPanel.setY((int)(133*dp));
            }
        });

        ViewGroup dec = (ViewGroup) a.getWindow().getDecorView();
        dec.addView(overlay);

        // Apply saved scale
        if (mScaleX != 100 || mScaleY != 100) applyScale(a);
    }

    void applyScale(Activity a) {
        if (mUnityView == null) mUnityView = findUnityView(a);
        if (mUnityView == null) return;
        mUnityView.setScaleX(mScaleX / 100f);
        mUnityView.setScaleY(mScaleY / 100f);
        mUnityView.setPivotX(mUnityView.getWidth() / 2f);
        mUnityView.setPivotY(mUnityView.getHeight() / 2f);
    }

    void loadPrefs(Activity a) {
        SharedPreferences p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        mScaleX = p.getInt(K_SX, 100);
        mScaleY = p.getInt(K_SY, 100);
    }

    void savePrefs(Activity a) {
        a.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(K_SX, mScaleX).putInt(K_SY, mScaleY).apply();
    }

    // ── UI helpers ────────────────────────────────────────────────────
    interface OnVal { void onChange(int v); }

    LinearLayout sliderRow(Activity a, String label, int min, int max, int init, float dp, OnVal cb) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin = (int)(8*dp);
        col.setLayoutParams(lp);

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);

        TextView lbl = new TextView(a);
        lbl.setText(label);
        lbl.setTextColor(0xFFAAAAAA);
        lbl.setTextSize(11);
        lbl.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));

        TextView val = new TextView(a);
        val.setText(init + "%");
        val.setTextColor(0xFF00B4D8);
        val.setTextSize(11);
        val.setGravity(Gravity.END);
        val.setLayoutParams(new LinearLayout.LayoutParams((int)(44*dp),-2));

        row.addView(lbl);
        row.addView(val);
        col.addView(row);

        SeekBar sb = new SeekBar(a);
        sb.setMax(max - min);
        sb.setProgress(init - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                int v = p + min;
                val.setText(v + "%");
                cb.onChange(v);
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        col.addView(sb);
        return col;
    }

    void bg(Button b, int fill, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setStroke(2, stroke);
        d.setCornerRadius(8);
        b.setBackground(d);
    }
}
