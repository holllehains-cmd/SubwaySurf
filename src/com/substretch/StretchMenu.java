package com.substretch;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.DisplayMetrics;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.PixelCopy;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.ArrayList;

public class StretchMenu {

    static final String TAG   = "SubStretch";
    static final String PREFS = "substretch";

    static final String K_SX         = "scale_x";
    static final String K_SY         = "scale_y";
    static final String K_ZOOM       = "zoom_pct";
    static final String K_MIRROR     = "mirror_x";
    static final String K_FLIP180    = "flip_180";
    static final String K_MB_ON      = "mb_enabled";
    static final String K_MB_STR     = "mb_strength";
    static final String K_FPS_CAP    = "fps_cap";
    static final String K_RES_SCALE  = "res_scale_mode";
    static final String K_TINT_MODE  = "tint_mode";
    static final String K_TINT_STR   = "tint_str";
    static final String K_FPS_HUD    = "fps_hud";
    static final String K_KEEP_ON    = "keep_screen_on";
    static final String K_GUIDES     = "lane_guides";
    static final String K_HAPTIC     = "haptic_on";
    static final String K_STEALTH    = "stealth_btn";
    static final String K_TRIPLE_TAP = "triple_tap_open";
    static final String K_MENU_ALPHA = "menu_alpha";
    static final String K_FPS_SIZE   = "fps_size";
    static final String K_KEYS_SCALE = "keys_scale";
    static final String K_GUIDES_A   = "guides_alpha";
    static final String K_GUIDES_C   = "guides_color";
    static final String K_GUIDES_T   = "guides_thick";
    static final String K_CROSS      = "crosshair";
    static final String K_CROSS_S    = "crosshair_size";
    static final String K_PRESET1    = "preset_1";
    static final String K_PRESET2    = "preset_2";
    static final String K_PRESET3    = "preset_3";
    static final String K_GARLAND_ON = "garland_on";
    static final String K_GAR_MODE   = "garland_mode";
    static final String K_GAR_SPD    = "garland_spd";
    static final String K_GAR_SIZE   = "garland_size";
    static final String K_PANEL_W    = "panel_w_dp";
    static final String K_PANEL_H    = "panel_h_dp";
    static final String K_THEME      = "menu_theme";
    static final String K_KEYS_ON    = "keystrokes_on";
    static final String K_KEYS_STYLE = "keystrokes_style";
    static final String K_POS_LOCK   = "positions_locked";
    static final String K_KEYS_X     = "keys_x";
    static final String K_KEYS_Y     = "keys_y";
    static final String K_HUD_X      = "hud_x";
    static final String K_HUD_Y      = "hud_y";

    private static final int[] FPS_CAPS = {0, 30, 45, 60, 90, 120};
    private static final String[] FPS_LABELS = {
        "Без лимита (как в игре)", "Лимит 30", "Лимит 45", "Лимит 60", "Лимит 90", "Лимит 120"
    };

    private static final int[][] THEMES = {
        {0xF00A1628, 0xFF13243D, 0xFF00B4D8, 0xFF00B4D8, 0xFF8FA6C0},
        {0xF0140B24, 0xFF23143D, 0xFFC77DFF, 0xFF9D4EDD, 0xFFB5A3D1},
        {0xF01C160A, 0xFF2E2412, 0xFFFFB703, 0xFFFB8500, 0xFFD4C29A}
    };

    private static final int[] TINT_COLORS = {
        Color.TRANSPARENT,
        0xFFFF9E00,
        0xFF00BBF9,
        0xFF090D16
    };

    private interface GestureSink {
        void onGestureDown(float x, float y);
        void onGestureUp(float x, float y);
    }

    private static class OverlayFrameLayout extends FrameLayout {
        private GestureSink sink;
        private float downX, downY;
        private boolean tracking;

        OverlayFrameLayout(Context context, GestureSink sink) {
            super(context);
            this.sink = sink;
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent ev) {
            handleGesture(ev);
            return false;
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            handleGesture(ev);
            return false;
        }

        private void handleGesture(MotionEvent ev) {
            if (sink == null) return;
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getRawX();
                    downY = ev.getRawY();
                    tracking = true;
                    sink.onGestureDown(downX, downY);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (tracking) {
                        tracking = false;
                        sink.onGestureUp(ev.getRawX(), ev.getRawY());
                    }
                    break;
            }
        }
    }

    private Activity           mActivity;
    private View               mUnityView;
    private OverlayFrameLayout mOverlay;
    private ScrollView         mScroll;
    private LinearLayout       mPanel;
    private Button             mToggleBtn;
    private ImageView          mMotionBlurLayer;
    private View               mTintLayer;
    private View               mGuidesLayer;
    private ImageView          mGarlandLayer;
    private View               mCrosshairLayer;
    private TextView           mFpsHudView;
    private LinearLayout       mKeystrokesBox;
    private TextView           mKeyUp, mKeyLeft, mKeyDown, mKeyRight, mKeyTap;

    private Bitmap             mBlurBitmap;
    private Bitmap             mGarlandBitmap;
    private boolean            mVisible = false;
    private boolean            mBlurBusy = false;
    private boolean            mResizingPanel = false;
    private float              mResizeStartX, mResizeStartY;
    private int                mResizeStartW, mResizeStartH;
    private long               mLastBtnTapTime = 0L;
    private int                mTapCount = 0;
    private long               mLastTapTime = 0L;
    private float              mGestureStartX, mGestureStartY;
    private long               mGestureStartTime = 0L;
    private boolean            mTripleTapOpen = true;   // тройной тап открывает меню
    private int                mMenuAlpha     = 100;  // прозрачность меню %
    private int                mFpsSize       = 11;   // размер текста FPS
    private int                mKeysScale     = 100;  // масштаб клавиш %
    private int                mGuidesAlpha   = 70;   // прозрачность полос %
    private int                mGuidesColor   = 0;    // 0=белый 1=красный 2=зелёный 3=голубой
    private int                mGuidesThick   = 3;    // толщина полос
    private boolean            mCrosshair     = false;
    private int                mCrosshairSize = 20;
    private boolean            mHideAllUi     = false;

    private int                mFrameCount = 0;
    private long               mLastFpsTime = 0L;
    private int                mCurrentFps = 0;

    private final Handler      mHandler = new Handler(Looper.getMainLooper());

    private int                mScaleX        = 100;
    private int                mScaleY        = 100;
    private int                mZoomPct       = 100;
    private boolean            mMirrorX       = false;
    private boolean            mFlip180       = false;
    private boolean            mBlurEnabled   = false;
    private int                mBlurStrength  = 45;
    private int                mFpsCap        = 0;
    private int                mResScaleMode  = 0;
    private int                mTintMode      = 0;
    private int                mTintStr       = 20;
    private boolean            mFpsHud        = true;
    private boolean            mKeepScreenOn  = true;
    private boolean            mLaneGuides    = false;
    private boolean            mHapticOn      = false;
    private boolean            mStealthBtn    = false;
    private boolean            mGarlandOn     = false;
    private int                mGarlandMode   = 0;
    private int                mGarlandSpd    = 50;
    private int                mGarlandSize   = 100;
    private int                mPanelWDp      = 240;
    private int                mPanelHDp      = 410;
    private int                mTheme         = 0;
    private boolean            mKeystrokesOn  = false;
    private int                mKeyStyle      = 0;
    private boolean            mPositionsLocked = false;
    private float              mKeysX         = -1f;
    private float              mKeysY         = -1f;
    private float              mHudX          = -1f;
    private float              mHudY          = -1f;
    private float              mGarlandPhase  = 0f;

    private final Choreographer.FrameCallback mFpsCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            long nowMs = frameTimeNanos / 1_000_000L;
            if (mLastFpsTime == 0L) mLastFpsTime = nowMs;
            mFrameCount++;
            long elapsed = nowMs - mLastFpsTime;
            if (elapsed >= 500L) {
                mCurrentFps = Math.round((mFrameCount * 1000f) / elapsed);
                mFrameCount = 0;
                mLastFpsTime = nowMs;
                if (mFpsHudView != null && mFpsHud) {
                    mFpsHudView.setText("FPS: " + mCurrentFps);
                }
            }
            if (mActivity != null && !mActivity.isFinishing()) {
                Choreographer.getInstance().postFrameCallback(this);
            }
        }
    };

    private final Runnable mBlurLoop = new Runnable() {
        @Override
        public void run() {
            if (mBlurEnabled && mBlurStrength > 0 && mActivity != null && !mActivity.isFinishing()) {
                captureBlurFrame();
                // Чуть реже, чем каждый кадр — мягче шлейф, меньше нагрузка
                long interval = Math.max(32L, getFrameIntervalMs());
                mHandler.postDelayed(this, interval);
            } else if (mMotionBlurLayer != null) {
                mMotionBlurLayer.setVisibility(View.GONE);
            }
        }
    };

    private final Runnable mGarlandLoop = new Runnable() {
        @Override
        public void run() {
            if (mGarlandOn && mActivity != null && !mActivity.isFinishing()) {
                mGarlandPhase += 0.14f + (mGarlandSpd / 100f) * 0.45f;
                drawGarlandFrame();
                long delay = Math.max(16L, 70L - (mGarlandSpd / 2L));
                mHandler.postDelayed(this, delay);
            } else if (mGarlandLayer != null) {
                mGarlandLayer.setVisibility(View.GONE);
            }
        }
    };

    private final Runnable mPulseAnim = new Runnable() {
        @Override
        public void run() {
            if (mToggleBtn != null && mActivity != null && !mActivity.isFinishing()) {
                ValueAnimator pulse = ValueAnimator.ofFloat(1f, 1.07f, 1f);
                pulse.setDuration(1400);
                pulse.setInterpolator(new DecelerateInterpolator());
                pulse.addUpdateListener(anim -> {
                    float v = (Float) anim.getAnimatedValue();
                    if (!mVisible && !mStealthBtn) {
                        mToggleBtn.setScaleX(v);
                        mToggleBtn.setScaleY(v);
                    }
                });
                pulse.start();
                mHandler.postDelayed(this, 3200);
            }
        }
    };

    public static class Installer implements android.app.Application.ActivityLifecycleCallbacks {
        private final java.util.WeakHashMap<Activity, StretchMenu> map = new java.util.WeakHashMap<>();
        @Override public void onActivityCreated(Activity a, android.os.Bundle b) {
            if (map.containsKey(a)) return;
            StretchMenu m = new StretchMenu();
            m.attach(a);
            map.put(a, m);
        }
        @Override public void onActivityStarted(Activity a) {}
        @Override public void onActivityResumed(Activity a) {
            StretchMenu m = map.get(a);
            if (m != null) {
                m.applyFpsCap(a);
                m.applyKeepScreenOn(a);
            }
        }
        @Override public void onActivityPaused(Activity a) {}
        @Override public void onActivityStopped(Activity a) {}
        @Override public void onActivitySaveInstanceState(Activity a, android.os.Bundle b) {}
        @Override public void onActivityDestroyed(Activity a) {
            StretchMenu m = map.remove(a);
            if (m != null) m.cleanup();
        }
    }

    void attach(Activity a) {
        mActivity = a;
        mHandler.postDelayed(() -> {
            loadPrefs(a);
            buildOverlay(a);
            applyAll(a);
            Choreographer.getInstance().postFrameCallback(mFpsCallback);
        }, 1500);
    }

    void cleanup() {
        mHandler.removeCallbacksAndMessages(null);
        Choreographer.getInstance().removeFrameCallback(mFpsCallback);
        if (mBlurBitmap != null && !mBlurBitmap.isRecycled()) {
            mBlurBitmap.recycle();
            mBlurBitmap = null;
        }
        if (mGarlandBitmap != null && !mGarlandBitmap.isRecycled()) {
            mGarlandBitmap.recycle();
            mGarlandBitmap = null;
        }
    }

    void applyAll(Activity a) {
        applyTransform(a);
        applyResolutionScale(a);
        applyFpsCap(a);
        applyTintOverlay();
        applyLaneGuides(a);
        applyCrosshair(a);
        applyFpsHud();
        applyKeystrokesVisibility();
        applyKeystrokesLabels();
        applyKeystrokesScale(a.getResources().getDisplayMetrics().density);
        applyKeepScreenOn(a);
        applyStealthBtn();
        applyLockState();
        if (mBlurEnabled) startMotionBlur();
        else stopMotionBlur();
        if (mGarlandOn) startGarland();
        else stopGarland();
    }

    long getFrameIntervalMs() {
        if (mFpsCap <= 0) return 24L;
        return Math.max(8L, 1000L / mFpsCap);
    }

    View findUnityView(Activity a) {
        ViewGroup dec = (ViewGroup) a.getWindow().getDecorView();
        return scan(dec);
    }

    View scan(ViewGroup vg) {
        for (int i = 0; i < vg.getChildCount(); i++) {
            View v = vg.getChildAt(i);
            if (v == mOverlay) continue;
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
        int[] pal = THEMES[mTheme];

        mOverlay = new OverlayFrameLayout(a, new GestureSink() {
            @Override
            public void onGestureDown(float x, float y) {
                mGestureStartX = x;
                mGestureStartY = y;
                mGestureStartTime = System.currentTimeMillis();
                if (mHapticOn) triggerHaptic(a);

                // Тройной тап для открытия/закрытия меню
                if (mTripleTapOpen) {
                    long now = System.currentTimeMillis();
                    if (now - mLastTapTime < 400L) {
                        mTapCount++;
                    } else {
                        mTapCount = 1;
                    }
                    mLastTapTime = now;

                    if (mTapCount >= 3) {
                        mTapCount = 0;
                        togglePanelAnimated(mScroll, dp);
                        if (mHapticOn) triggerHaptic(a);
                    }
                }

                // Старая логика скрытой кнопки (двойной тап справа сверху)
                if (mStealthBtn && mOverlay != null && x > mOverlay.getWidth() * 0.75f && y < mOverlay.getHeight() * 0.25f) {
                    long now = System.currentTimeMillis();
                    if (now - mLastBtnTapTime < 350L) {
                        mStealthBtn = false;
                        savePrefs(a);
                        applyStealthBtn();
                        if (!mVisible) togglePanelAnimated(mScroll, dp);
                    }
                    mLastBtnTapTime = now;
                }
            }

            @Override
            public void onGestureUp(float x, float y) {
                if (!mKeystrokesOn) return;
                float dx = x - mGestureStartX;
                float dy = y - mGestureStartY;
                float dist = (float) Math.hypot(dx, dy);
                long dt = System.currentTimeMillis() - mGestureStartTime;
                float threshold = 42f * dp;

                if (dist >= threshold) {
                    if (Math.abs(dx) > Math.abs(dy)) {
                        highlightKey(dx > 0 ? mKeyRight : mKeyLeft, pal[2]);
                    } else {
                        highlightKey(dy > 0 ? mKeyDown : mKeyUp, pal[2]);
                    }
                } else if (dt < 260L) {
                    highlightKey(mKeyTap, pal[2]);
                }
            }
        });
        mOverlay.setTag("substretch_overlay");
        mOverlay.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));

        mMotionBlurLayer = new ImageView(a);
        mMotionBlurLayer.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        mMotionBlurLayer.setScaleType(ImageView.ScaleType.FIT_XY);
        mMotionBlurLayer.setVisibility(View.GONE);
        mOverlay.addView(mMotionBlurLayer);

        mTintLayer = new View(a);
        mTintLayer.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        mTintLayer.setVisibility(View.GONE);
        mOverlay.addView(mTintLayer);

        mGuidesLayer = new View(a);
        mGuidesLayer.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        mGuidesLayer.setVisibility(View.GONE);
        mOverlay.addView(mGuidesLayer);

        mCrosshairLayer = new View(a);
        mCrosshairLayer.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        mCrosshairLayer.setVisibility(View.GONE);
        mOverlay.addView(mCrosshairLayer);

        mGarlandLayer = new ImageView(a);
        FrameLayout.LayoutParams gLP = new FrameLayout.LayoutParams(-1, (int)(54 * dp));
        gLP.gravity = Gravity.TOP;
        mGarlandLayer.setLayoutParams(gLP);
        mGarlandLayer.setScaleType(ImageView.ScaleType.FIT_XY);
        mGarlandLayer.setVisibility(View.GONE);
        mOverlay.addView(mGarlandLayer);

        mFpsHudView = new TextView(a);
        mFpsHudView.setText("FPS: --");
        mFpsHudView.setTextColor(pal[2]);
        mFpsHudView.setTextSize(mFpsSize);
        mFpsHudView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        mFpsHudView.setPadding((int)(8 * dp), (int)(4 * dp), (int)(8 * dp), (int)(4 * dp));
        GradientDrawable hudBg = new GradientDrawable();
        hudBg.setColor(0xAA07101E);
        hudBg.setCornerRadius(8 * dp);
        hudBg.setStroke(1, pal[3]);
        mFpsHudView.setBackground(hudBg);
        FrameLayout.LayoutParams hudLP = new FrameLayout.LayoutParams(-2, -2);
        hudLP.gravity = Gravity.TOP | Gravity.LEFT;
        mFpsHudView.setLayoutParams(hudLP);
        mOverlay.addView(mFpsHudView);

        buildKeystrokesHud(a, pal, dp);
        mOverlay.addView(mKeystrokesBox);

        mToggleBtn = new Button(a);
        mToggleBtn.setText("⚡");
        mToggleBtn.setTextSize(18);
        mToggleBtn.setAllCaps(false);
        mToggleBtn.setTextColor(Color.WHITE);
        styleBtn(mToggleBtn, pal[1], pal[2], (int)(24 * dp));

        FrameLayout.LayoutParams tLP = new FrameLayout.LayoutParams((int)(48 * dp), (int)(48 * dp));
        tLP.gravity = Gravity.TOP | Gravity.LEFT;
        mToggleBtn.setLayoutParams(tLP);

        mScroll = new ScrollView(a);
        FrameLayout.LayoutParams sLP = new FrameLayout.LayoutParams(
                (int)(mPanelWDp * dp), (int)(mPanelHDp * dp));
        sLP.gravity = Gravity.TOP | Gravity.LEFT;
        mScroll.setLayoutParams(sLP);
        mScroll.setVerticalScrollBarEnabled(false);

        mPanel = new LinearLayout(a);
        mPanel.setOrientation(LinearLayout.VERTICAL);
        stylePanel(mPanel, pal[0], pal[3], 16 * dp, dp);
        mPanel.setPadding((int)(14 * dp), (int)(14 * dp), (int)(14 * dp), (int)(14 * dp));
        mPanel.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));

        TextView title = new TextView(a);
        title.setText("⚡ SubStretch Menu");
        title.setTextColor(pal[2]);
        title.setTextSize(14);
        title.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams titleLP = new LinearLayout.LayoutParams(-1, -2);
        titleLP.bottomMargin = (int)(8 * dp);
        title.setLayoutParams(titleLP);
        mPanel.addView(title);

        mPanel.addView(sectionLabel(a, "ВНЕШНИЙ ВИД И ПОЗИЦИИ", pal[4], dp));
        LinearLayout themeRow = new LinearLayout(a);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams trLP = new LinearLayout.LayoutParams(-1, -2);
        trLP.bottomMargin = (int)(6 * dp);
        themeRow.setLayoutParams(trLP);

        String[] themeNames = {"Кибер", "Неон", "Золото"};
        for (int i = 0; i < themeNames.length; i++) {
            final int idx = i;
            Button tb = new Button(a);
            tb.setText(themeNames[i]);
            tb.setTextSize(10);
            tb.setAllCaps(false);
            tb.setTextColor(Color.WHITE);
            LinearLayout.LayoutParams tbLP = new LinearLayout.LayoutParams(0, (int)(30 * dp), 1f);
            tbLP.setMargins(2, 0, 2, 0);
            tb.setLayoutParams(tbLP);
            styleBtn(tb, i == mTheme ? THEMES[i][2] : THEMES[i][1], THEMES[i][3], (int)(8 * dp));
            tb.setOnClickListener(v -> {
                mTheme = idx;
                savePrefs(a);
                rebuildMenu(a);
            });
            themeRow.addView(tb);
        }
        mPanel.addView(themeRow);

        Button lockBtn = new Button(a);
        lockBtn.setText(mPositionsLocked ? "🔒 Позиции заблокированы" : "🔓 Позиции разблокированы");
        lockBtn.setTextSize(10);
        lockBtn.setAllCaps(false);
        lockBtn.setTextColor(Color.WHITE);
        styleBtn(lockBtn, mPositionsLocked ? 0xFF3A1018 : pal[1], mPositionsLocked ? 0xFFE94560 : pal[3], (int)(8 * dp));
        LinearLayout.LayoutParams lkLP = new LinearLayout.LayoutParams(-1, (int)(32 * dp));
        lkLP.bottomMargin = (int)(4 * dp);
        lockBtn.setLayoutParams(lkLP);
        lockBtn.setOnClickListener(v -> {
            mPositionsLocked = !mPositionsLocked;
            savePrefs(a);
            applyLockState();
            rebuildMenu(a);
        });
        mPanel.addView(lockBtn);

        LinearLayout posResetRow = new LinearLayout(a);
        posResetRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prrLP = new LinearLayout.LayoutParams(-1, -2);
        prrLP.bottomMargin = (int)(6 * dp);
        posResetRow.setLayoutParams(prrLP);

        Button centerKeysBtn = new Button(a);
        centerKeysBtn.setText("Клавиши по центру");
        centerKeysBtn.setTextSize(10);
        centerKeysBtn.setAllCaps(false);
        centerKeysBtn.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams ckLP = new LinearLayout.LayoutParams(0, (int)(30 * dp), 1f);
        ckLP.setMargins(2, 0, 2, 0);
        centerKeysBtn.setLayoutParams(ckLP);
        styleBtn(centerKeysBtn, pal[1], pal[3], (int)(8 * dp));
        centerKeysBtn.setOnClickListener(v -> {
            if (mOverlay != null && mKeystrokesBox != null) {
                mKeysX = (mOverlay.getWidth() - mKeystrokesBox.getWidth()) * 0.5f;
                mKeysY = mOverlay.getHeight() * 0.68f;
                mKeystrokesBox.setX(mKeysX);
                mKeystrokesBox.setY(mKeysY);
                savePrefs(a);
            }
        });
        posResetRow.addView(centerKeysBtn);

        Button resetPosBtn = new Button(a);
        resetPosBtn.setText("Сбросить позиции");
        resetPosBtn.setTextSize(10);
        resetPosBtn.setAllCaps(false);
        resetPosBtn.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams rpLP = new LinearLayout.LayoutParams(0, (int)(30 * dp), 1f);
        rpLP.setMargins(2, 0, 2, 0);
        resetPosBtn.setLayoutParams(rpLP);
        styleBtn(resetPosBtn, pal[1], pal[3], (int)(8 * dp));
        resetPosBtn.setOnClickListener(v -> {
            mKeysX = -1f;
            mKeysY = -1f;
            mHudX = -1f;
            mHudY = -1f;
            savePrefs(a);
            rebuildMenu(a);
        });
        posResetRow.addView(resetPosBtn);
        mPanel.addView(posResetRow);

        CheckBox stealthCb = new CheckBox(a);
        stealthCb.setText("Скрыть кнопку (двойной тап справа сверху)");
        stealthCb.setTextColor(Color.WHITE);
        stealthCb.setTextSize(10);
        stealthCb.setChecked(mStealthBtn);
        stealthCb.setOnCheckedChangeListener((b, c) -> {
            mStealthBtn = c;
            savePrefs(a);
            applyStealthBtn();
        });
        mPanel.addView(stealthCb);

        CheckBox tripleTapCb = new CheckBox(a);
        tripleTapCb.setText("Тройной тап = открыть/закрыть меню");
        tripleTapCb.setTextColor(Color.WHITE);
        tripleTapCb.setTextSize(10);
        tripleTapCb.setChecked(mTripleTapOpen);
        tripleTapCb.setOnCheckedChangeListener((b, c) -> {
            mTripleTapOpen = c;
            savePrefs(a);
        });
        mPanel.addView(tripleTapCb);

        mPanel.addView(divider(a, pal[2], dp));
        mPanel.addView(sectionLabel(a, "КЛАВИШИ (СВАЙПЫ И ТАПЫ)", pal[4], dp));

        Button keysToggle = new Button(a);
        keysToggle.setText(mKeystrokesOn ? "Клавиши: ВКЛ" : "Клавиши: ВЫКЛ");
        keysToggle.setTextSize(11);
        keysToggle.setAllCaps(false);
        keysToggle.setTextColor(Color.WHITE);
        styleBtn(keysToggle, mKeystrokesOn ? pal[2] : pal[1], pal[3], (int)(8 * dp));
        LinearLayout.LayoutParams ktLP = new LinearLayout.LayoutParams(-1, (int)(32 * dp));
        ktLP.bottomMargin = (int)(6 * dp);
        keysToggle.setLayoutParams(ktLP);
        keysToggle.setOnClickListener(v -> {
            mKeystrokesOn = !mKeystrokesOn;
            savePrefs(a);
            keysToggle.setText(mKeystrokesOn ? "Клавиши: ВКЛ" : "Клавиши: ВЫКЛ");
            styleBtn(keysToggle, mKeystrokesOn ? pal[2] : pal[1], pal[3], (int)(8 * dp));
            applyKeystrokesVisibility();
        });
        mPanel.addView(keysToggle);

        Spinner keyStyleSpinner = new Spinner(a);
        String[] keyStyles = {"Раскладка WASD", "Раскладка стрелки"};
        ArrayAdapter<String> ksAdapter = new ArrayAdapter<>(a, android.R.layout.simple_spinner_item, keyStyles);
        ksAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        keyStyleSpinner.setAdapter(ksAdapter);
        keyStyleSpinner.setSelection(mKeyStyle);
        keyStyleSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                mKeyStyle = pos;
                savePrefs(a);
                applyKeystrokesLabels();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        LinearLayout.LayoutParams kspLP = new LinearLayout.LayoutParams(-1, (int)(36 * dp));
        kspLP.bottomMargin = (int)(4 * dp);
        keyStyleSpinner.setLayoutParams(kspLP);
        mPanel.addView(keyStyleSpinner);

        mPanel.addView(divider(a, pal[2], dp));
        mPanel.addView(sectionLabel(a, "ГИРЛЯНДА СВЕРХУ", pal[4], dp));

        Button garBtn = new Button(a);
        garBtn.setText(mGarlandOn ? "Гирлянда: ВКЛ" : "Гирлянда: ВЫКЛ");
        garBtn.setTextSize(11);
        garBtn.setAllCaps(false);
        garBtn.setTextColor(Color.WHITE);
        styleBtn(garBtn, mGarlandOn ? pal[2] : pal[1], pal[3], (int)(8 * dp));
        LinearLayout.LayoutParams gbLP = new LinearLayout.LayoutParams(-1, (int)(32 * dp));
        gbLP.bottomMargin = (int)(6 * dp);
        garBtn.setLayoutParams(gbLP);
        garBtn.setOnClickListener(v -> {
            mGarlandOn = !mGarlandOn;
            savePrefs(a);
            garBtn.setText(mGarlandOn ? "Гирлянда: ВКЛ" : "Гирлянда: ВЫКЛ");
            styleBtn(garBtn, mGarlandOn ? pal[2] : pal[1], pal[3], (int)(8 * dp));
            if (mGarlandOn) startGarland();
            else stopGarland();
        });
        mPanel.addView(garBtn);

        Spinner garSpinner = new Spinner(a);
        String[] garModes = {"RGB", "Кибер", "Неон", "Золото", "Мигание", "Пульс"};
        ArrayAdapter<String> garAdapter = new ArrayAdapter<>(a, android.R.layout.simple_spinner_item, garModes);
        garAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        garSpinner.setAdapter(garAdapter);
        garSpinner.setSelection(mGarlandMode);
        garSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                mGarlandMode = pos;
                savePrefs(a);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        LinearLayout.LayoutParams gsLP = new LinearLayout.LayoutParams(-1, (int)(36 * dp));
        gsLP.bottomMargin = (int)(4 * dp);
        garSpinner.setLayoutParams(gsLP);
        mPanel.addView(garSpinner);

        mPanel.addView(sliderRow(a, "Скорость гирлянды", 1, 100, mGarlandSpd, "%", pal[2], pal[4], dp, val -> {
            mGarlandSpd = val;
            savePrefs(a);
        }));
        mPanel.addView(sliderRow(a, "Размер лампочек", 50, 150, mGarlandSize, "%", pal[2], pal[4], dp, val -> {
            mGarlandSize = val;
            savePrefs(a);
        }));

        mPanel.addView(divider(a, pal[2], dp));
        mPanel.addView(sectionLabel(a, "РАСТЯЖЕНИЕ ЭКРАНА", pal[4], dp));
        mPanel.addView(sliderRow(a, "Ширина (X)", 50, 200, mScaleX, "%", pal[2], pal[4], dp, val -> {
            mScaleX = val;
            savePrefs(a);
            applyTransform(a);
        }));
        mPanel.addView(sliderRow(a, "Высота (Y)", 50, 200, mScaleY, "%", pal[2], pal[4], dp, val -> {
            mScaleY = val;
            savePrefs(a);
            applyTransform(a);
        }));
        mPanel.addView(sliderRow(a, "Зум экрана", 100, 160, mZoomPct, "%", pal[2], pal[4], dp, val -> {
            mZoomPct = val;
            savePrefs(a);
            applyTransform(a);
        }));

        LinearLayout camRow = new LinearLayout(a);
        camRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams camLP = new LinearLayout.LayoutParams(-1, -2);
        camLP.bottomMargin = (int)(6 * dp);
        camRow.setLayoutParams(camLP);

        Button mirrorBtn = new Button(a);
        mirrorBtn.setText(mMirrorX ? "Зеркало: ВКЛ" : "Зеркало: ВЫКЛ");
        mirrorBtn.setTextSize(10);
        mirrorBtn.setAllCaps(false);
        mirrorBtn.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams mLP = new LinearLayout.LayoutParams(0, (int)(30 * dp), 1f);
        mLP.setMargins(2, 0, 2, 0);
        mirrorBtn.setLayoutParams(mLP);
        styleBtn(mirrorBtn, mMirrorX ? pal[2] : pal[1], pal[3], (int)(8 * dp));
        mirrorBtn.setOnClickListener(v -> {
            mMirrorX = !mMirrorX;
            savePrefs(a);
            applyTransform(a);
            rebuildMenu(a);
        });
        camRow.addView(mirrorBtn);

        Button flipBtn = new Button(a);
        flipBtn.setText(mFlip180 ? "Переворот 180°: ВКЛ" : "Переворот 180°: ВЫКЛ");
        flipBtn.setTextSize(10);
        flipBtn.setAllCaps(false);
        flipBtn.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams flLP = new LinearLayout.LayoutParams(0, (int)(30 * dp), 1f);
        flLP.setMargins(2, 0, 2, 0);
        flipBtn.setLayoutParams(flLP);
        styleBtn(flipBtn, mFlip180 ? pal[2] : pal[1], pal[3], (int)(8 * dp));
        flipBtn.setOnClickListener(v -> {
            mFlip180 = !mFlip180;
            savePrefs(a);
            applyTransform(a);
            rebuildMenu(a);
        });
        camRow.addView(flipBtn);
        mPanel.addView(camRow);

        mPanel.addView(divider(a, pal[2], dp));
        mPanel.addView(sectionLabel(a, "ОГРАНИЧЕНИЕ FPS И РАЗРЕШЕНИЕ", pal[4], dp));

        Spinner fpsSpinner = new Spinner(a);
        ArrayAdapter<String> fpsAdapter = new ArrayAdapter<>(a, android.R.layout.simple_spinner_item, FPS_LABELS);
        fpsAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        fpsSpinner.setAdapter(fpsAdapter);
        fpsSpinner.setSelection(getFpsIndex(mFpsCap));
        fpsSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                mFpsCap = FPS_CAPS[pos];
                savePrefs(a);
                applyFpsCap(a);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        LinearLayout.LayoutParams fpsSpLP = new LinearLayout.LayoutParams(-1, (int)(36 * dp));
        fpsSpLP.bottomMargin = (int)(6 * dp);
        fpsSpinner.setLayoutParams(fpsSpLP);
        mPanel.addView(fpsSpinner);

        LinearLayout resRow = new LinearLayout(a);
        resRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams resLP = new LinearLayout.LayoutParams(-1, -2);
        resLP.bottomMargin = (int)(6 * dp);
        resRow.setLayoutParams(resLP);

        String[] resLabels = {"Резкость 100%", "Пиксели 75%", "Пиксели 50%"};
        for (int i = 0; i < resLabels.length; i++) {
            final int mode = i;
            Button rb = new Button(a);
            rb.setText(resLabels[i]);
            rb.setTextSize(10);
            rb.setAllCaps(false);
            rb.setTextColor(Color.WHITE);
            LinearLayout.LayoutParams rbLP = new LinearLayout.LayoutParams(0, (int)(30 * dp), 1f);
            rbLP.setMargins(2, 0, 2, 0);
            rb.setLayoutParams(rbLP);
            styleBtn(rb, mResScaleMode == mode ? pal[2] : pal[1], pal[3], (int)(8 * dp));
            rb.setOnClickListener(v -> {
                mResScaleMode = mode;
                savePrefs(a);
                applyResolutionScale(a);
                rebuildMenu(a);
            });
            resRow.addView(rb);
        }
        mPanel.addView(resRow);

        mPanel.addView(divider(a, pal[2], dp));
        mPanel.addView(sectionLabel(a, "РАЗМЫТИЕ И ФИЛЬТРЫ", pal[4], dp));

        Button blurToggle = new Button(a);
        blurToggle.setText(mBlurEnabled ? "Размытие движения: ВКЛ" : "Размытие движения: ВЫКЛ");
        blurToggle.setTextSize(11);
        blurToggle.setAllCaps(false);
        blurToggle.setTextColor(Color.WHITE);
        styleBtn(blurToggle, mBlurEnabled ? pal[2] : pal[1], pal[3], (int)(8 * dp));
        LinearLayout.LayoutParams btLP = new LinearLayout.LayoutParams(-1, (int)(32 * dp));
        btLP.bottomMargin = (int)(6 * dp);
        blurToggle.setLayoutParams(btLP);
        blurToggle.setOnClickListener(v -> {
            mBlurEnabled = !mBlurEnabled;
            savePrefs(a);
            blurToggle.setText(mBlurEnabled ? "Размытие движения: ВКЛ" : "Размытие движения: ВЫКЛ");
            styleBtn(blurToggle, mBlurEnabled ? pal[2] : pal[1], pal[3], (int)(8 * dp));
            if (mBlurEnabled) startMotionBlur();
            else stopMotionBlur();
        });
        mPanel.addView(blurToggle);

        mPanel.addView(sliderRow(a, "Сила размытия", 0, 100, mBlurStrength, "%", pal[2], pal[4], dp, val -> {
            mBlurStrength = val;
            savePrefs(a);
            if (mBlurEnabled && val == 0 && mMotionBlurLayer != null) {
                mMotionBlurLayer.setVisibility(View.GONE);
            }
        }));

        Spinner tintSpinner = new Spinner(a);
        String[] tintLabels = {"Фильтр: Выкл", "Фильтр: Тёплый", "Фильтр: Холодный", "Фильтр: Ночной"};
        ArrayAdapter<String> tintAdapter = new ArrayAdapter<>(a, android.R.layout.simple_spinner_item, tintLabels);
        tintAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        tintSpinner.setAdapter(tintAdapter);
        tintSpinner.setSelection(mTintMode);
        tintSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                mTintMode = pos;
                savePrefs(a);
                applyTintOverlay();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        LinearLayout.LayoutParams tsLP = new LinearLayout.LayoutParams(-1, (int)(36 * dp));
        tsLP.bottomMargin = (int)(4 * dp);
        tintSpinner.setLayoutParams(tsLP);
        mPanel.addView(tintSpinner);

        mPanel.addView(sliderRow(a, "Сила фильтра", 0, 100, mTintStr, "%", pal[2], pal[4], dp, val -> {
            mTintStr = val;
            savePrefs(a);
            applyTintOverlay();
        }));

        mPanel.addView(divider(a, pal[2], dp));
        mPanel.addView(sectionLabel(a, "НАСТРОЙКА UI", pal[4], dp));

        mPanel.addView(sliderRow(a, "Прозрачность меню", 30, 100, mMenuAlpha, "%", pal[2], pal[4], dp, val -> {
            mMenuAlpha = val;
            if (mScroll != null) mScroll.setAlpha(val / 100f);
            savePrefs(a);
        }));

        mPanel.addView(sliderRow(a, "Размер FPS", 8, 18, mFpsSize, "sp", pal[2], pal[4], dp, val -> {
            mFpsSize = val;
            if (mFpsHudView != null) mFpsHudView.setTextSize(val);
            savePrefs(a);
        }));

        mPanel.addView(sliderRow(a, "Масштаб клавиш", 50, 150, mKeysScale, "%", pal[2], pal[4], dp, val -> {
            mKeysScale = val;
            applyKeystrokesScale(dp);
            savePrefs(a);
        }));

        mPanel.addView(sliderRow(a, "Прозрачность полос", 10, 100, mGuidesAlpha, "%", pal[2], pal[4], dp, val -> {
            mGuidesAlpha = val;
            applyLaneGuides(a);
            savePrefs(a);
        }));

        mPanel.addView(sliderRow(a, "Толщина полос", 1, 8, mGuidesThick, "px", pal[2], pal[4], dp, val -> {
            mGuidesThick = val;
            applyLaneGuides(a);
            savePrefs(a);
        }));

        Spinner guidesColorSp = new Spinner(a);
        String[] gColors = {"Полосы: Белые", "Полосы: Красные", "Полосы: Зелёные", "Полосы: Голубые"};
        ArrayAdapter<String> gcAdapter = new ArrayAdapter<>(a, android.R.layout.simple_spinner_item, gColors);
        gcAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        guidesColorSp.setAdapter(gcAdapter);
        guidesColorSp.setSelection(mGuidesColor);
        guidesColorSp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                mGuidesColor = pos;
                savePrefs(a);
                applyLaneGuides(a);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        LinearLayout.LayoutParams gcLP = new LinearLayout.LayoutParams(-1, (int)(36 * dp));
        gcLP.bottomMargin = (int)(4 * dp);
        guidesColorSp.setLayoutParams(gcLP);
        mPanel.addView(guidesColorSp);

        CheckBox crossCb = new CheckBox(a);
        crossCb.setText("Крестик в центре");
        crossCb.setTextColor(Color.WHITE);
        crossCb.setTextSize(11);
        crossCb.setChecked(mCrosshair);
        crossCb.setOnCheckedChangeListener((b, c) -> {
            mCrosshair = c;
            savePrefs(a);
            applyCrosshair(a);
        });
        mPanel.addView(crossCb);

        mPanel.addView(sliderRow(a, "Размер крестика", 10, 40, mCrosshairSize, "px", pal[2], pal[4], dp, val -> {
            mCrosshairSize = val;
            applyCrosshair(a);
            savePrefs(a);
        }));

        Button hideAllBtn = new Button(a);
        hideAllBtn.setText(mHideAllUi ? "Показать весь UI" : "Скрыть весь UI");
        hideAllBtn.setTextSize(11);
        hideAllBtn.setAllCaps(false);
        hideAllBtn.setTextColor(Color.WHITE);
        styleBtn(hideAllBtn, mHideAllUi ? 0xFF3A1018 : pal[1], mHideAllUi ? 0xFFE94560 : pal[3], (int)(8 * dp));
        LinearLayout.LayoutParams haLP = new LinearLayout.LayoutParams(-1, (int)(34 * dp));
        haLP.topMargin = (int)(6 * dp);
        haLP.bottomMargin = (int)(4 * dp);
        hideAllBtn.setLayoutParams(haLP);
        hideAllBtn.setOnClickListener(v -> {
            mHideAllUi = !mHideAllUi;
            applyHideAllUi();
            hideAllBtn.setText(mHideAllUi ? "Показать весь UI" : "Скрыть весь UI");
            styleBtn(hideAllBtn, mHideAllUi ? 0xFF3A1018 : pal[1], mHideAllUi ? 0xFFE94560 : pal[3], (int)(8 * dp));
            savePrefs(a);
        });
        mPanel.addView(hideAllBtn);

        mPanel.addView(divider(a, pal[2], dp));
        mPanel.addView(sectionLabel(a, "ЗВУК И ДОПОЛНИТЕЛЬНО", pal[4], dp));

        AudioManager am = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
        int maxVol = am != null ? Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)) : 15;
        int curVol = am != null ? am.getStreamVolume(AudioManager.STREAM_MUSIC) : maxVol / 2;
        int initVolPct = Math.round((curVol * 100f) / maxVol);

        mPanel.addView(sliderRow(a, "Громкость игры", 0, 100, initVolPct, "%", pal[2], pal[4], dp, val -> {
            if (am != null) {
                int target = Math.round((val / 100f) * maxVol);
                am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0);
            }
        }));

        CheckBox hudCb = new CheckBox(a);
        hudCb.setText("Показывать FPS");
        hudCb.setTextColor(Color.WHITE);
        hudCb.setTextSize(11);
        hudCb.setChecked(mFpsHud);
        hudCb.setOnCheckedChangeListener((b, c) -> {
            mFpsHud = c;
            savePrefs(a);
            applyFpsHud();
        });
        mPanel.addView(hudCb);

        CheckBox guidesCb = new CheckBox(a);
        guidesCb.setText("Показывать 3 полосы");
        guidesCb.setTextColor(Color.WHITE);
        guidesCb.setTextSize(11);
        guidesCb.setChecked(mLaneGuides);
        guidesCb.setOnCheckedChangeListener((b, c) -> {
            mLaneGuides = c;
            savePrefs(a);
            applyLaneGuides(a);
        });
        mPanel.addView(guidesCb);

        CheckBox hapticCb = new CheckBox(a);
        hapticCb.setText("Вибрация при нажатиях");
        hapticCb.setTextColor(Color.WHITE);
        hapticCb.setTextSize(11);
        hapticCb.setChecked(mHapticOn);
        hapticCb.setOnCheckedChangeListener((b, c) -> {
            mHapticOn = c;
            savePrefs(a);
        });
        mPanel.addView(hapticCb);

        CheckBox keepOnCb = new CheckBox(a);
        keepOnCb.setText("Не гасить экран");
        keepOnCb.setTextColor(Color.WHITE);
        keepOnCb.setTextSize(11);
        keepOnCb.setChecked(mKeepScreenOn);
        keepOnCb.setOnCheckedChangeListener((b, c) -> {
            mKeepScreenOn = c;
            savePrefs(a);
            applyKeepScreenOn(a);
        });
        mPanel.addView(keepOnCb);

        mPanel.addView(divider(a, pal[2], dp));
        mPanel.addView(sectionLabel(a, "ГОТОВЫЕ ПРЕСЕТЫ", pal[4], dp));
        LinearLayout presets = new LinearLayout(a);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams presLP = new LinearLayout.LayoutParams(-1, -2);
        presLP.topMargin = (int)(4 * dp);
        presets.setLayoutParams(presLP);

        String[][] ps = {{"Обычный", "100", "100"}, {"Широкий", "140", "100"}, {"Высокий", "100", "140"}, {"4:3", "133", "100"}};
        for (String[] p : ps) {
            Button pb = new Button(a);
            pb.setText(p[0]);
            pb.setTextSize(10);
            pb.setAllCaps(false);
            pb.setTextColor(Color.WHITE);
            LinearLayout.LayoutParams pbLP = new LinearLayout.LayoutParams(0, (int)(30 * dp), 1f);
            pbLP.setMargins(2, 0, 2, 0);
            pb.setLayoutParams(pbLP);
            styleBtn(pb, pal[1], pal[3], (int)(8 * dp));
            final int px = Integer.parseInt(p[1]);
            final int py = Integer.parseInt(p[2]);
            pb.setOnClickListener(v -> {
                mScaleX = px;
                mScaleY = py;
                mZoomPct = 100;          // сбрасываем зум, чтобы пресет работал чисто
                mResScaleMode = 0;       // убираем пикселизацию
                savePrefs(a);
                applyResolutionScale(a);
                applyTransform(a);
                rebuildMenu(a);
            });
            presets.addView(pb);
        }
        mPanel.addView(presets);

        // Слоты пользователя
        TextView slotsLabel = new TextView(a);
        slotsLabel.setText("Свои слоты");
        slotsLabel.setTextColor(pal[4]);
        slotsLabel.setTextSize(9);
        slotsLabel.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams slLP = new LinearLayout.LayoutParams(-1, -2);
        slLP.topMargin = (int)(8 * dp);
        slLP.bottomMargin = (int)(4 * dp);
        slotsLabel.setLayoutParams(slLP);
        mPanel.addView(slotsLabel);

        LinearLayout slotsRow = new LinearLayout(a);
        slotsRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 1; i <= 3; i++) {
            final int slot = i;
            Button saveBtn = new Button(a);
            saveBtn.setText("Сохр." + slot);
            saveBtn.setTextSize(9);
            saveBtn.setAllCaps(false);
            saveBtn.setTextColor(Color.WHITE);
            LinearLayout.LayoutParams sbLP = new LinearLayout.LayoutParams(0, (int)(30 * dp), 1f);
            sbLP.setMargins(2, 0, 2, 0);
            saveBtn.setLayoutParams(sbLP);
            styleBtn(saveBtn, pal[1], pal[3], (int)(8 * dp));
            saveBtn.setOnClickListener(v -> {
                savePreset(a, slot);
                saveBtn.setText("✓ " + slot);
                mHandler.postDelayed(() -> saveBtn.setText("Сохр." + slot), 1000);
            });
            slotsRow.addView(saveBtn);
        }
        mPanel.addView(slotsRow);

        LinearLayout loadRow = new LinearLayout(a);
        loadRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lrLP = new LinearLayout.LayoutParams(-1, -2);
        lrLP.topMargin = (int)(4 * dp);
        loadRow.setLayoutParams(lrLP);
        for (int i = 1; i <= 3; i++) {
            final int slot = i;
            Button loadBtn = new Button(a);
            loadBtn.setText("Слот " + slot);
            loadBtn.setTextSize(9);
            loadBtn.setAllCaps(false);
            loadBtn.setTextColor(Color.WHITE);
            LinearLayout.LayoutParams lbLP = new LinearLayout.LayoutParams(0, (int)(30 * dp), 1f);
            lbLP.setMargins(2, 0, 2, 0);
            loadBtn.setLayoutParams(lbLP);
            styleBtn(loadBtn, pal[2], pal[3], (int)(8 * dp));
            loadBtn.setOnClickListener(v -> {
                loadPreset(a, slot);
                rebuildMenu(a);
            });
            loadRow.addView(loadBtn);
        }
        mPanel.addView(loadRow);

        Button reset = new Button(a);
        reset.setText("↺ Сбросить всё");
        reset.setTextSize(11);
        reset.setAllCaps(false);
        reset.setTextColor(Color.WHITE);
        styleBtn(reset, 0xFF3A1018, 0xFFE94560, (int)(8 * dp));
        LinearLayout.LayoutParams rLP = new LinearLayout.LayoutParams(-1, (int)(34 * dp));
        rLP.topMargin = (int)(8 * dp);
        reset.setLayoutParams(rLP);
        reset.setOnClickListener(v -> {
            mScaleX = 100;
            mScaleY = 100;
            mZoomPct = 100;
            mMirrorX = false;
            mFlip180 = false;
            mBlurEnabled = false;
            mBlurStrength = 45;
            mFpsCap = 0;
            mResScaleMode = 0;
            mTintMode = 0;
            mTintStr = 20;
            mFpsHud = true;
            mKeepScreenOn = true;
            mLaneGuides = false;
            mHapticOn = false;
            mStealthBtn = false;
            mTripleTapOpen = true;
            mMenuAlpha = 100;
            mFpsSize = 11;
            mKeysScale = 100;
            mGuidesAlpha = 70;
            mGuidesColor = 0;
            mGuidesThick = 3;
            mCrosshair = false;
            mCrosshairSize = 20;
            mHideAllUi = false;
            mGarlandOn = false;
            mGarlandMode = 0;
            mGarlandSpd = 50;
            mGarlandSize = 100;
            mPanelWDp = 240;
            mPanelHDp = 410;
            mKeystrokesOn = false;
            mKeyStyle = 0;
            mPositionsLocked = false;
            mKeysX = -1f;
            mKeysY = -1f;
            mHudX = -1f;
            mHudY = -1f;
            savePrefs(a);
            applyAll(a);
            rebuildMenu(a);
        });
        mPanel.addView(reset);

        TextView resizeHandle = new TextView(a);
        resizeHandle.setText("↘ Тяни за край, чтобы изменить размер меню");
        resizeHandle.setTextColor(pal[2]);
        resizeHandle.setTextSize(10);
        resizeHandle.setGravity(Gravity.END);
        LinearLayout.LayoutParams rhLP = new LinearLayout.LayoutParams(-1, -2);
        rhLP.topMargin = (int)(8 * dp);
        resizeHandle.setLayoutParams(rhLP);
        resizeHandle.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    mResizingPanel = true;
                    mResizeStartX = e.getRawX();
                    mResizeStartY = e.getRawY();
                    mResizeStartW = mScroll.getWidth();
                    mResizeStartH = mScroll.getHeight();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!mResizingPanel) return false;
                    int nw = Math.round(mResizeStartW + (e.getRawX() - mResizeStartX));
                    int nh = Math.round(mResizeStartH + (e.getRawY() - mResizeStartY));
                    int minW = Math.round(210 * dp);
                    int maxW = Math.round(380 * dp);
                    int minH = Math.round(220 * dp);
                    int maxH = Math.round(620 * dp);
                    nw = Math.max(minW, Math.min(maxW, nw));
                    nh = Math.max(minH, Math.min(maxH, nh));
                    ViewGroup.LayoutParams lp = mScroll.getLayoutParams();
                    lp.width = nw;
                    lp.height = nh;
                    mScroll.setLayoutParams(lp);
                    mPanelWDp = Math.max(210, Math.round(nw / dp));
                    mPanelHDp = Math.max(220, Math.round(nh / dp));
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    mResizingPanel = false;
                    savePrefs(a);
                    return true;
            }
            return false;
        });
        mPanel.addView(resizeHandle);

        mScroll.addView(mPanel);
        mScroll.setVisibility(View.GONE);
        mScroll.setAlpha(0f);

        mOverlay.addView(mToggleBtn);
        mOverlay.addView(mScroll);

        mToggleBtn.setOnClickListener(v -> togglePanelAnimated(mScroll, dp));

        mToggleBtn.post(() -> {
            ViewGroup par = (ViewGroup) mToggleBtn.getParent();
            if (par != null) {
                mToggleBtn.setX(par.getWidth() - mToggleBtn.getWidth() - (int)(8 * dp));
                mToggleBtn.setY((int)(80 * dp));
            }
        });
        mScroll.post(() -> positionMenuNextToButton(dp));
        mFpsHudView.post(() -> {
            if (mHudX >= 0f) mFpsHudView.setX(mHudX);
            else mFpsHudView.setY((int)(26 * dp));
            if (mHudY >= 0f) mFpsHudView.setY(mHudY);
        });
        mKeystrokesBox.post(() -> {
            ViewGroup par = (ViewGroup) mKeystrokesBox.getParent();
            if (par != null) {
                if (mKeysX >= 0f) mKeystrokesBox.setX(mKeysX);
                else mKeystrokesBox.setX((par.getWidth() - mKeystrokesBox.getWidth()) * 0.5f);
                if (mKeysY >= 0f) mKeystrokesBox.setY(mKeysY);
                else mKeystrokesBox.setY(par.getHeight() * 0.68f);
            }
        });

        ViewGroup dec = (ViewGroup) a.getWindow().getDecorView();
        dec.addView(mOverlay);

        mHandler.removeCallbacks(mPulseAnim);
        mHandler.postDelayed(mPulseAnim, 1800);
    }

    void buildKeystrokesHud(Activity a, int[] pal, float dp) {
        mKeystrokesBox = new LinearLayout(a);
        mKeystrokesBox.setOrientation(LinearLayout.VERTICAL);
        mKeystrokesBox.setGravity(Gravity.CENTER_HORIZONTAL);
        mKeystrokesBox.setPadding((int)(6 * dp), (int)(6 * dp), (int)(6 * dp), (int)(6 * dp));
        GradientDrawable boxBg = new GradientDrawable();
        boxBg.setColor(0x8807101E);
        boxBg.setCornerRadius(10 * dp);
        boxBg.setStroke(1, pal[3]);
        mKeystrokesBox.setBackground(boxBg);
        mKeystrokesBox.setLayoutParams(new FrameLayout.LayoutParams(-2, -2));

        int kSize = (int)(32 * dp);
        mKeyUp = makeKeyView(a, "W", kSize, kSize, pal, dp);
        mKeyLeft = makeKeyView(a, "A", kSize, kSize, pal, dp);
        mKeyDown = makeKeyView(a, "S", kSize, kSize, pal, dp);
        mKeyRight = makeKeyView(a, "D", kSize, kSize, pal, dp);
        mKeyTap = makeKeyView(a, "TAP", kSize * 3 + (int)(8 * dp), (int)(22 * dp), pal, dp);

        mKeystrokesBox.addView(mKeyUp);

        LinearLayout midRow = new LinearLayout(a);
        midRow.setOrientation(LinearLayout.HORIZONTAL);
        midRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mrLP = new LinearLayout.LayoutParams(-2, -2);
        mrLP.topMargin = (int)(4 * dp);
        mrLP.bottomMargin = (int)(4 * dp);
        midRow.setLayoutParams(mrLP);

        midRow.addView(mKeyLeft);
        View gap1 = new View(a);
        gap1.setLayoutParams(new LinearLayout.LayoutParams((int)(4 * dp), 1));
        midRow.addView(gap1);
        midRow.addView(mKeyDown);
        View gap2 = new View(a);
        gap2.setLayoutParams(new LinearLayout.LayoutParams((int)(4 * dp), 1));
        midRow.addView(gap2);
        midRow.addView(mKeyRight);
        mKeystrokesBox.addView(midRow);

        mKeystrokesBox.addView(mKeyTap);
        applyKeystrokesLabels();
        applyKeystrokesVisibility();
    }

    TextView makeKeyView(Activity a, String text, int w, int h, int[] pal, float dp) {
        TextView tv = new TextView(a);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(11);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setLayoutParams(new LinearLayout.LayoutParams(w, h));
        styleKey(tv, 0xCC13243D, pal[3], dp);
        return tv;
    }

    void styleKey(TextView tv, int fill, int stroke, float dp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setStroke(Math.max(1, (int)(1.5f * dp)), stroke);
        d.setCornerRadius(6 * dp);
        tv.setBackground(d);
    }

    void applyKeystrokesLabels() {
        if (mKeyUp == null) return;
        if (mKeyStyle == 1) {
            mKeyUp.setText("↑");
            mKeyLeft.setText("←");
            mKeyDown.setText("↓");
            mKeyRight.setText("→");
        } else {
            mKeyUp.setText("W");
            mKeyLeft.setText("A");
            mKeyDown.setText("S");
            mKeyRight.setText("D");
        }
    }

    void applyKeystrokesVisibility() {
        if (mKeystrokesBox != null) {
            mKeystrokesBox.setVisibility(mKeystrokesOn ? View.VISIBLE : View.GONE);
        }
    }

    void applyKeystrokesScale(float dp) {
        if (mKeystrokesBox == null) return;
        float s = mKeysScale / 100f;
        mKeystrokesBox.setScaleX(s);
        mKeystrokesBox.setScaleY(s);
    }

    void highlightKey(TextView key, int activeColor) {
        if (key == null || mActivity == null) return;
        float dp = mActivity.getResources().getDisplayMetrics().density;
        int[] pal = THEMES[mTheme];
        styleKey(key, activeColor, Color.WHITE, dp);
        key.setScaleX(1.12f);
        key.setScaleY(1.12f);
        mHandler.postDelayed(() -> {
            if (key != null && mActivity != null) {
                float d = mActivity.getResources().getDisplayMetrics().density;
                styleKey(key, 0xCC13243D, pal[3], d);
                key.setScaleX(1f);
                key.setScaleY(1f);
            }
        }, 140L);
    }

    void applyLockState() {
        if (mPositionsLocked) {
            if (mToggleBtn != null) mToggleBtn.setOnTouchListener(null);
            if (mPanel != null) mPanel.setOnTouchListener(null);
            if (mKeystrokesBox != null) mKeystrokesBox.setOnTouchListener(null);
            if (mFpsHudView != null) mFpsHudView.setOnTouchListener(null);
        } else {
            if (mToggleBtn != null) DragHelper.attach(mToggleBtn);
            if (mPanel != null) DragHelper.attach(mPanel);
            if (mKeystrokesBox != null) attachSavingDrag(mKeystrokesBox, true);
            if (mFpsHudView != null) attachSavingDrag(mFpsHudView, false);
        }
    }

    void attachSavingDrag(View target, boolean isKeystrokes) {
        target.setOnTouchListener(new View.OnTouchListener() {
            private float dX, dY;
            private boolean dragging;
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (mPositionsLocked) return false;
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
                            nx = Math.max(0, Math.min(nx, p.getWidth() - v.getWidth()));
                            ny = Math.max(0, Math.min(ny, p.getHeight() - v.getHeight()));
                        }
                        v.setX(nx);
                        v.setY(ny);
                        dragging = true;
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (dragging) {
                            if (isKeystrokes) {
                                mKeysX = v.getX();
                                mKeysY = v.getY();
                            } else {
                                mHudX = v.getX();
                                mHudY = v.getY();
                            }
                            if (mActivity != null) savePrefs(mActivity);
                        } else {
                            v.performClick();
                        }
                        return true;
                }
                return false;
            }
        });
    }

    int getFpsIndex(int cap) {
        for (int i = 0; i < FPS_CAPS.length; i++) {
            if (FPS_CAPS[i] == cap) return i;
        }
        return 0;
    }

    void rebuildMenu(Activity a) {
        boolean wasVisible = mVisible;
        float scrollX = mScroll != null ? mScroll.getX() : -1f;
        float scrollY = mScroll != null ? mScroll.getY() : -1f;
        float btnX = mToggleBtn != null ? mToggleBtn.getX() : -1f;
        float btnY = mToggleBtn != null ? mToggleBtn.getY() : -1f;

        ViewGroup dec = (ViewGroup) a.getWindow().getDecorView();
        if (mOverlay != null) dec.removeView(mOverlay);

        buildOverlay(a);
        applyAll(a);

        mToggleBtn.post(() -> {
            if (btnX >= 0) mToggleBtn.setX(btnX);
            if (btnY >= 0) mToggleBtn.setY(btnY);
        });
        if (mScroll != null) {
            mScroll.post(() -> {
                if (scrollX >= 0) mScroll.setX(scrollX);
                if (scrollY >= 0) mScroll.setY(scrollY);
                if (wasVisible) {
                    mVisible = true;
                    mScroll.setVisibility(View.VISIBLE);
                    mScroll.setAlpha(1f);
                    mScroll.setScaleX(1f);
                    mScroll.setScaleY(1f);
                }
            });
        }
    }

    void positionMenuNextToButton(float dp) {
        if (mScroll == null || mToggleBtn == null || mOverlay == null) return;

        float margin = 8 * dp;
        float btnX = mToggleBtn.getX();
        float btnY = mToggleBtn.getY();
        float btnW = mToggleBtn.getWidth();
        float btnH = mToggleBtn.getHeight();
        float menuW = mScroll.getWidth();
        float menuH = mScroll.getHeight();
        int parentW = mOverlay.getWidth();
        int parentH = mOverlay.getHeight();

        if (menuW <= 0 || parentW <= 0) return;

        // Предпочитаем ставить меню слева от кнопки
        float desiredX = btnX - menuW - margin;
        float desiredY = btnY; // на одном уровне с кнопкой

        // Если слева не влезает — ставим справа
        if (desiredX < margin) {
            desiredX = btnX + btnW + margin;
        }

        // Жёстко ограничиваем по экрану
        desiredX = Math.max(margin, Math.min(desiredX, parentW - menuW - margin));
        desiredY = Math.max(margin, Math.min(desiredY, parentH - menuH - margin));

        mScroll.setX(desiredX);
        mScroll.setY(desiredY);
    }

    void togglePanelAnimated(View target, float dp) {
        mVisible = !mVisible;
        if (mVisible) {
            // Каждый раз при открытии ставим меню рядом с кнопкой
            positionMenuNextToButton(dp);

            target.setVisibility(View.VISIBLE);
            target.setPivotX(target.getWidth());
            target.setPivotY(0f);
            target.setScaleX(0.82f);
            target.setScaleY(0.82f);
            target.setTranslationY(-12 * dp);
            float targetAlpha = mMenuAlpha / 100f;
            target.setAlpha(0f);

            AnimatorSet set = new AnimatorSet();
            set.playTogether(
                ObjectAnimator.ofFloat(target, View.ALPHA, 0f, targetAlpha),
                ObjectAnimator.ofFloat(target, View.SCALE_X, 0.82f, 1f),
                ObjectAnimator.ofFloat(target, View.SCALE_Y, 0.82f, 1f),
                ObjectAnimator.ofFloat(target, View.TRANSLATION_Y, -12 * dp, 0f)
            );
            set.setDuration(240);
            set.setInterpolator(new OvershootInterpolator(1.15f));
            set.start();
        } else {
            float fromAlpha = mMenuAlpha / 100f;
            AnimatorSet set = new AnimatorSet();
            set.playTogether(
                ObjectAnimator.ofFloat(target, View.ALPHA, fromAlpha, 0f),
                ObjectAnimator.ofFloat(target, View.SCALE_X, 1f, 0.88f),
                ObjectAnimator.ofFloat(target, View.SCALE_Y, 1f, 0.88f),
                ObjectAnimator.ofFloat(target, View.TRANSLATION_Y, 0f, -10 * dp)
            );
            set.setDuration(170);
            set.setInterpolator(new DecelerateInterpolator());
            set.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    if (!mVisible && target != null) {
                        target.setVisibility(View.GONE);
                        target.setTranslationY(0f);
                    }
                }
            });
            set.start();
        }
    }

    void startGarland() {
        mHandler.removeCallbacks(mGarlandLoop);
        if (mGarlandLayer != null) mGarlandLayer.setVisibility(View.VISIBLE);
        mHandler.post(mGarlandLoop);
    }

    void stopGarland() {
        mHandler.removeCallbacks(mGarlandLoop);
        if (mGarlandLayer != null) {
            mGarlandLayer.setVisibility(View.GONE);
            mGarlandLayer.setImageBitmap(null);
        }
    }

    void drawGarlandFrame() {
        if (mGarlandLayer == null || mOverlay == null) return;
        int w = Math.max(120, mOverlay.getWidth() / 2);
        int h = Math.max(24, mGarlandLayer.getHeight() / 2);
        if (w <= 0 || h <= 0) return;

        if (mGarlandBitmap == null || mGarlandBitmap.getWidth() != w || mGarlandBitmap.getHeight() != h) {
            if (mGarlandBitmap != null && !mGarlandBitmap.isRecycled()) mGarlandBitmap.recycle();
            mGarlandBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        }
        mGarlandBitmap.eraseColor(Color.TRANSPARENT);
        Canvas c = new Canvas(mGarlandBitmap);

        Paint wire = new Paint(Paint.ANTI_ALIAS_FLAG);
        wire.setColor(0x88CCCCCC);
        wire.setStrokeWidth(2f);
        wire.setStyle(Paint.Style.STROKE);
        c.drawLine(0, 3f, w, 3f, wire);

        int[] palette;
        if (mGarlandMode == 1) {
            palette = new int[]{0xFF00F5D4, 0xFF00BBF9, 0xFF0077B6};
        } else if (mGarlandMode == 2) {
            palette = new int[]{0xFFFF007F, 0xFFC77DFF, 0xFF7209B7};
        } else if (mGarlandMode == 3) {
            palette = new int[]{0xFFFFB703, 0xFFFB8500, 0xFFFFEA00};
        } else if (mGarlandMode == 4) { // мигание
            palette = new int[]{0xFFFFFFFF, 0xFFAAAAAA};
        } else if (mGarlandMode == 5) { // пульс
            palette = new int[]{0xFFFF3B30, 0xFFFF9500, 0xFFFFCC00};
        } else {
            palette = new int[]{0xFFFF3B30, 0xFFFFCC00, 0xFF34C759, 0xFF007AFF, 0xFFAF52DE};
        }

        float scale = mGarlandSize / 100f;
        float step = Math.max(14f, 22f * scale);
        float radius = Math.max(4f, 6.5f * scale);
        Paint bulb = new Paint(Paint.ANTI_ALIAS_FLAG);

        int idx = 0;
        for (float x = step * 0.5f; x < w; x += step) {
            float wave;
            if (mGarlandMode == 4) { // резкое мигание
                wave = (Math.sin(mGarlandPhase * 3f) > 0) ? 1f : -0.6f;
            } else if (mGarlandMode == 5) { // общий пульс
                wave = (float) Math.sin(mGarlandPhase * 1.5f);
            } else {
                wave = (float) Math.sin(mGarlandPhase + idx * 0.7f);
            }
            float alphaFactor = 0.45f + 0.55f * ((wave + 1f) * 0.5f);
            int baseColor = palette[idx % palette.length];
            int alpha = Math.min(255, Math.max(40, Math.round(alphaFactor * 255f)));
            bulb.setColor((alpha << 24) | (baseColor & 0x00FFFFFF));
            c.drawCircle(x, 3f + radius + 2f, radius, bulb);
            idx++;
        }

        mGarlandLayer.setImageBitmap(mGarlandBitmap);
        mGarlandLayer.setVisibility(View.VISIBLE);
    }

    void applyTransform(Activity a) {
        if (mUnityView == null) mUnityView = findUnityView(a);
        if (mUnityView == null) return;

        // Если размеры ещё 0 — ждём и применяем позже
        if (mUnityView.getWidth() <= 0 || mUnityView.getHeight() <= 0) {
            mUnityView.post(() -> applyTransform(a));
            return;
        }

        float zoom = mZoomPct / 100f;
        float sx = (mScaleX / 100f) * zoom * (mMirrorX ? -1f : 1f);
        float sy = (mScaleY / 100f) * zoom * (mFlip180 ? -1f : 1f);

        mUnityView.setPivotX(mUnityView.getWidth() / 2f);
        mUnityView.setPivotY(mUnityView.getHeight() / 2f);
        mUnityView.setScaleX(sx);
        mUnityView.setScaleY(sy);

        // Форсируем перерисовку
        mUnityView.invalidate();
        if (mUnityView.getParent() instanceof View) {
            ((View) mUnityView.getParent()).invalidate();
        }
    }

    void applyFpsCap(Activity a) {
        if (mUnityView == null) mUnityView = findUnityView(a);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && mUnityView instanceof SurfaceView) {
            try {
                Surface s = ((SurfaceView) mUnityView).getHolder().getSurface();
                if (s != null && s.isValid()) {
                    float rate = mFpsCap > 0 ? (float) mFpsCap : 0f;
                    int compat = mFpsCap > 0
                            ? Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE
                            : Surface.FRAME_RATE_COMPATIBILITY_DEFAULT;
                    s.setFrameRate(rate, compat);
                }
            } catch (Throwable ignored) {}
        }

        if (mBlurEnabled) startMotionBlur();
    }

    void applyResolutionScale(Activity a) {
        if (mUnityView == null) mUnityView = findUnityView(a);
        if (!(mUnityView instanceof SurfaceView)) return;

        SurfaceView sv = (SurfaceView) mUnityView;
        SurfaceHolder holder = sv.getHolder();
        if (holder == null) return;

        if (mResScaleMode == 0 || sv.getWidth() <= 0 || sv.getHeight() <= 0) {
            holder.setSizeFromLayout();
            return;
        }

        float factor = (mResScaleMode == 1) ? 0.75f : 0.5f;
        int w = Math.max(240, Math.round(sv.getWidth() * factor));
        int h = Math.max(160, Math.round(sv.getHeight() * factor));
        holder.setFixedSize(w, h);
    }

    void startMotionBlur() {
        mHandler.removeCallbacks(mBlurLoop);
        if (mMotionBlurLayer != null && mBlurStrength > 0) {
            mMotionBlurLayer.setVisibility(View.VISIBLE);
        }
        mHandler.post(mBlurLoop);
    }

    void stopMotionBlur() {
        mHandler.removeCallbacks(mBlurLoop);
        if (mMotionBlurLayer != null) {
            mMotionBlurLayer.setVisibility(View.GONE);
            mMotionBlurLayer.setImageBitmap(null);
        }
    }

    void captureBlurFrame() {
        if (mBlurBusy || mActivity == null || mMotionBlurLayer == null || mOverlay == null) return;
        int w = mOverlay.getWidth();
        int h = mOverlay.getHeight();
        if (w <= 0 || h <= 0) return;

        // Среднее разрешение — меньше шума и не слишком тяжёлое
        int bw = Math.max(120, w / 3);
        int bh = Math.max(120, h / 3);
        if (mBlurBitmap == null || mBlurBitmap.getWidth() != bw || mBlurBitmap.getHeight() != bh) {
            if (mBlurBitmap != null && !mBlurBitmap.isRecycled()) mBlurBitmap.recycle();
            mBlurBitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        }

        // Более мягкое размытие (не резкие шлейфы)
        float alpha = Math.min(0.55f, 0.12f + (mBlurStrength / 100f) * 0.43f);
        mMotionBlurLayer.setAlpha(alpha);

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        mBlurBusy = true;

        // Только Unity SurfaceView — меню и HUD не попадают в блюр
        View unity = mUnityView != null ? mUnityView : findUnityView(mActivity);
        if (unity instanceof SurfaceView) {
            SurfaceView sv = (SurfaceView) unity;
            try {
                PixelCopy.request(sv, mBlurBitmap, copyResult -> {
                    mBlurBusy = false;
                    if (copyResult == PixelCopy.SUCCESS && mBlurEnabled && mMotionBlurLayer != null) {
                        mMotionBlurLayer.setImageBitmap(mBlurBitmap);
                        mMotionBlurLayer.setVisibility(View.VISIBLE);
                    }
                }, mHandler);
                return;
            } catch (Throwable ignored) {}
        }

        // Если SurfaceView недоступен — временно прячем наш UI, копируем окно, возвращаем UI
        final ArrayList<View> hidden = new ArrayList<>();
        try {
            hideOverlayForCapture(hidden);
            PixelCopy.request(mActivity.getWindow(), mBlurBitmap, copyResult -> {
                restoreOverlayAfterCapture(hidden);
                mBlurBusy = false;
                if (copyResult == PixelCopy.SUCCESS && mBlurEnabled && mMotionBlurLayer != null) {
                    mMotionBlurLayer.setImageBitmap(mBlurBitmap);
                    mMotionBlurLayer.setVisibility(View.VISIBLE);
                }
            }, mHandler);
        } catch (Exception e) {
            restoreOverlayAfterCapture(hidden);
            mBlurBusy = false;
        }
    }

    void hideOverlayForCapture(ArrayList<View> hidden) {
        View[] views = {mScroll, mToggleBtn, mFpsHudView, mKeystrokesBox, mGuidesLayer, mGarlandLayer, mCrosshairLayer, mTintLayer};
        for (View v : views) {
            if (v != null && v.getVisibility() == View.VISIBLE) {
                v.setVisibility(View.INVISIBLE);
                hidden.add(v);
            }
        }
    }

    void restoreOverlayAfterCapture(ArrayList<View> hidden) {
        for (View v : hidden) {
            if (v != null) v.setVisibility(View.VISIBLE);
        }
        hidden.clear();
    }

    void applyTintOverlay() {
        if (mTintLayer == null) return;
        if (mTintMode <= 0 || mTintStr <= 0) {
            mTintLayer.setVisibility(View.GONE);
            return;
        }
        int base = TINT_COLORS[mTintMode];
        int alpha = Math.min(140, Math.round((mTintStr / 100f) * 110f));
        int color = (alpha << 24) | (base & 0x00FFFFFF);
        mTintLayer.setBackgroundColor(color);
        mTintLayer.setVisibility(View.VISIBLE);
    }

    void applyLaneGuides(Activity a) {
        if (mGuidesLayer == null || mOverlay == null) return;
        if (!mLaneGuides) {
            mGuidesLayer.setVisibility(View.GONE);
            return;
        }

        // Ждём, пока overlay получит реальные размеры
        if (mOverlay.getWidth() <= 0 || mOverlay.getHeight() <= 0) {
            mOverlay.post(() -> applyLaneGuides(a));
            return;
        }

        int w = mOverlay.getWidth();
        int h = mOverlay.getHeight();

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        int lineAlpha = Math.min(255, Math.max(20, Math.round(mGuidesAlpha / 100f * 220f)));
        int fillAlpha = Math.min(80, Math.max(5, Math.round(mGuidesAlpha / 100f * 40f)));

        int baseColor;
        switch (mGuidesColor) {
            case 1:  baseColor = 0x00FF3B30; break; // красный
            case 2:  baseColor = 0x0034C759; break; // зелёный
            case 3:  baseColor = 0x0000BBF9; break; // голубой
            default: baseColor = 0x00FFFFFF; break; // белый
        }

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor((lineAlpha << 24) | baseColor);
        p.setStrokeWidth(Math.max(1f, mGuidesThick) * a.getResources().getDisplayMetrics().density);
        p.setStyle(Paint.Style.STROKE);

        // Три полосы: левая / центр / правая
        float laneW = w / 3f;
        c.drawLine(laneW, 0, laneW, h, p);
        c.drawLine(laneW * 2, 0, laneW * 2, h, p);

        // Лёгкая полупрозрачная заливка центральной полосы
        Paint fill = new Paint();
        fill.setColor((fillAlpha << 24) | baseColor);
        c.drawRect(laneW, 0, laneW * 2, h, fill);

        android.graphics.drawable.BitmapDrawable bd = new android.graphics.drawable.BitmapDrawable(a.getResources(), bmp);
        bd.setFilterBitmap(true);
        mGuidesLayer.setBackground(bd);
        mGuidesLayer.setVisibility(View.VISIBLE);
    }

    void applyCrosshair(Activity a) {
        if (mCrosshairLayer == null || mOverlay == null) return;
        if (!mCrosshair || mHideAllUi) {
            mCrosshairLayer.setVisibility(View.GONE);
            return;
        }
        if (mOverlay.getWidth() <= 0 || mOverlay.getHeight() <= 0) {
            mOverlay.post(() -> applyCrosshair(a));
            return;
        }

        int w = mOverlay.getWidth();
        int h = mOverlay.getHeight();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xCCFFFFFF);
        p.setStrokeWidth(2f * a.getResources().getDisplayMetrics().density);
        p.setStyle(Paint.Style.STROKE);

        float cx = w / 2f;
        float cy = h / 2f;
        float s = mCrosshairSize * a.getResources().getDisplayMetrics().density;

        // Крестик
        c.drawLine(cx - s, cy, cx + s, cy, p);
        c.drawLine(cx, cy - s, cx, cy + s, p);
        // Точка в центре
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(cx, cy, 3f * a.getResources().getDisplayMetrics().density, p);

        mCrosshairLayer.setBackground(new android.graphics.drawable.BitmapDrawable(a.getResources(), bmp));
        mCrosshairLayer.setVisibility(View.VISIBLE);
    }

    void applyHideAllUi() {
        if (mHideAllUi) {
            if (mFpsHudView != null) mFpsHudView.setVisibility(View.GONE);
            if (mKeystrokesBox != null) mKeystrokesBox.setVisibility(View.GONE);
            if (mGuidesLayer != null) mGuidesLayer.setVisibility(View.GONE);
            if (mGarlandLayer != null) mGarlandLayer.setVisibility(View.GONE);
            if (mCrosshairLayer != null) mCrosshairLayer.setVisibility(View.GONE);
            if (mToggleBtn != null && !mVisible) mToggleBtn.setVisibility(View.GONE);
        } else {
            applyFpsHud();
            applyKeystrokesVisibility();
            if (mActivity != null) {
                applyLaneGuides(mActivity);
                applyCrosshair(mActivity);
            }
            if (mGarlandOn) startGarland();
            applyStealthBtn();
        }
    }

    void applyFpsHud() {
        if (mFpsHudView != null) {
            mFpsHudView.setVisibility(mFpsHud ? View.VISIBLE : View.GONE);
        }
    }

    void applyKeepScreenOn(Activity a) {
        if (a == null || a.getWindow() == null) return;
        if (mKeepScreenOn) {
            a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    void applyStealthBtn() {
        if (mToggleBtn != null) {
            mToggleBtn.setVisibility(mStealthBtn ? View.GONE : View.VISIBLE);
        }
    }

    void triggerHaptic(Activity a) {
        try {
            Vibrator vib = (Vibrator) a.getSystemService(Context.VIBRATOR_SERVICE);
            if (vib == null || !vib.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(18L, 40));
            } else {
                vib.vibrate(18L);
            }
        } catch (Throwable ignored) {}
    }

    void savePreset(Activity a, int slot) {
        String key = "preset_" + slot;
        a.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key, mScaleX + "," + mScaleY + "," + mZoomPct + "," + mBlurEnabled + "," + mBlurStrength + "," + mResScaleMode + "," + mTintMode + "," + mTintStr + "," + mFpsCap)
            .apply();
    }

    void loadPreset(Activity a, int slot) {
        String raw = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("preset_" + slot, null);
        if (raw == null) return;
        try {
            String[] p = raw.split(",");
            if (p.length >= 9) {
                mScaleX = Integer.parseInt(p[0]);
                mScaleY = Integer.parseInt(p[1]);
                mZoomPct = Integer.parseInt(p[2]);
                mBlurEnabled = Boolean.parseBoolean(p[3]);
                mBlurStrength = Integer.parseInt(p[4]);
                mResScaleMode = Integer.parseInt(p[5]);
                mTintMode = Integer.parseInt(p[6]);
                mTintStr = Integer.parseInt(p[7]);
                mFpsCap = Integer.parseInt(p[8]);
                savePrefs(a);
                applyAll(a);
            }
        } catch (Exception ignored) {}
    }

    void loadPrefs(Activity a) {
        SharedPreferences p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        mScaleX          = p.getInt(K_SX, 100);
        mScaleY          = p.getInt(K_SY, 100);
        mZoomPct         = p.getInt(K_ZOOM, 100);
        mMirrorX         = p.getBoolean(K_MIRROR, false);
        mFlip180         = p.getBoolean(K_FLIP180, false);
        mBlurEnabled     = p.getBoolean(K_MB_ON, false);
        mBlurStrength    = p.getInt(K_MB_STR, 45);
        mFpsCap          = p.getInt(K_FPS_CAP, 0);
        mResScaleMode    = p.getInt(K_RES_SCALE, 0);
        mTintMode        = p.getInt(K_TINT_MODE, 0);
        mTintStr         = p.getInt(K_TINT_STR, 20);
        mFpsHud          = p.getBoolean(K_FPS_HUD, true);
        mKeepScreenOn    = p.getBoolean(K_KEEP_ON, true);
        mLaneGuides      = p.getBoolean(K_GUIDES, false);
        mHapticOn        = p.getBoolean(K_HAPTIC, false);
        mStealthBtn      = p.getBoolean(K_STEALTH, false);
        mTripleTapOpen   = p.getBoolean(K_TRIPLE_TAP, true);
        mMenuAlpha       = p.getInt(K_MENU_ALPHA, 100);
        mFpsSize         = p.getInt(K_FPS_SIZE, 11);
        mKeysScale       = p.getInt(K_KEYS_SCALE, 100);
        mGuidesAlpha     = p.getInt(K_GUIDES_A, 70);
        mGuidesColor     = p.getInt(K_GUIDES_C, 0);
        mGuidesThick     = p.getInt(K_GUIDES_T, 3);
        mCrosshair       = p.getBoolean(K_CROSS, false);
        mCrosshairSize   = p.getInt(K_CROSS_S, 20);
        mGarlandOn       = p.getBoolean(K_GARLAND_ON, false);
        mGarlandMode     = p.getInt(K_GAR_MODE, 0);
        mGarlandSpd      = p.getInt(K_GAR_SPD, 50);
        mGarlandSize     = p.getInt(K_GAR_SIZE, 100);
        mPanelWDp        = p.getInt(K_PANEL_W, 240);
        mPanelHDp        = p.getInt(K_PANEL_H, 410);
        mTheme           = p.getInt(K_THEME, 0);
        mKeystrokesOn    = p.getBoolean(K_KEYS_ON, false);
        mKeyStyle        = p.getInt(K_KEYS_STYLE, 0);
        mPositionsLocked = p.getBoolean(K_POS_LOCK, false);
        mKeysX           = p.getFloat(K_KEYS_X, -1f);
        mKeysY           = p.getFloat(K_KEYS_Y, -1f);
        mHudX            = p.getFloat(K_HUD_X, -1f);
        mHudY            = p.getFloat(K_HUD_Y, -1f);
        if (mTheme < 0 || mTheme >= THEMES.length) mTheme = 0;
    }

    void savePrefs(Activity a) {
        a.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(K_SX, mScaleX)
            .putInt(K_SY, mScaleY)
            .putInt(K_ZOOM, mZoomPct)
            .putBoolean(K_MIRROR, mMirrorX)
            .putBoolean(K_FLIP180, mFlip180)
            .putBoolean(K_MB_ON, mBlurEnabled)
            .putInt(K_MB_STR, mBlurStrength)
            .putInt(K_FPS_CAP, mFpsCap)
            .putInt(K_RES_SCALE, mResScaleMode)
            .putInt(K_TINT_MODE, mTintMode)
            .putInt(K_TINT_STR, mTintStr)
            .putBoolean(K_FPS_HUD, mFpsHud)
            .putBoolean(K_KEEP_ON, mKeepScreenOn)
            .putBoolean(K_GUIDES, mLaneGuides)
            .putBoolean(K_HAPTIC, mHapticOn)
            .putBoolean(K_STEALTH, mStealthBtn)
            .putBoolean(K_TRIPLE_TAP, mTripleTapOpen)
            .putInt(K_MENU_ALPHA, mMenuAlpha)
            .putInt(K_FPS_SIZE, mFpsSize)
            .putInt(K_KEYS_SCALE, mKeysScale)
            .putInt(K_GUIDES_A, mGuidesAlpha)
            .putInt(K_GUIDES_C, mGuidesColor)
            .putInt(K_GUIDES_T, mGuidesThick)
            .putBoolean(K_CROSS, mCrosshair)
            .putInt(K_CROSS_S, mCrosshairSize)
            .putBoolean(K_GARLAND_ON, mGarlandOn)
            .putInt(K_GAR_MODE, mGarlandMode)
            .putInt(K_GAR_SPD, mGarlandSpd)
            .putInt(K_GAR_SIZE, mGarlandSize)
            .putInt(K_PANEL_W, mPanelWDp)
            .putInt(K_PANEL_H, mPanelHDp)
            .putInt(K_THEME, mTheme)
            .putBoolean(K_KEYS_ON, mKeystrokesOn)
            .putInt(K_KEYS_STYLE, mKeyStyle)
            .putBoolean(K_POS_LOCK, mPositionsLocked)
            .putFloat(K_KEYS_X, mKeysX)
            .putFloat(K_KEYS_Y, mKeysY)
            .putFloat(K_HUD_X, mHudX)
            .putFloat(K_HUD_Y, mHudY)
            .apply();
    }

    interface OnVal { void onChange(int v); }

    TextView sectionLabel(Activity a, String text, int color, float dp) {
        TextView tv = new TextView(a);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(9);
        tv.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = (int)(2 * dp);
        lp.bottomMargin = (int)(4 * dp);
        tv.setLayoutParams(lp);
        return tv;
    }

    View divider(Activity a, int accentColor, float dp) {
        View div = new View(a);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, (int) dp));
        lp.topMargin = (int)(7 * dp);
        lp.bottomMargin = (int)(7 * dp);
        div.setLayoutParams(lp);
        div.setBackgroundColor((accentColor & 0x00FFFFFF) | 0x38000000);
        return div;
    }

    LinearLayout sliderRow(Activity a, String label, int min, int max, int init, String suffix,
                           int valColor, int lblColor, float dp, OnVal cb) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = (int)(6 * dp);
        col.setLayoutParams(lp);

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);

        TextView lbl = new TextView(a);
        lbl.setText(label);
        lbl.setTextColor(lblColor);
        lbl.setTextSize(11);
        lbl.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

        TextView val = new TextView(a);
        val.setText(init + suffix);
        val.setTextColor(valColor);
        val.setTextSize(11);
        val.setGravity(Gravity.END);
        val.setLayoutParams(new LinearLayout.LayoutParams((int)(48 * dp), -2));

        row.addView(lbl);
        row.addView(val);
        col.addView(row);

        SeekBar sb = new SeekBar(a);
        sb.setMax(max - min);
        sb.setProgress(init - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                int v = p + min;
                val.setText(v + suffix);
                cb.onChange(v);
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        col.addView(sb);
        return col;
    }

    void stylePanel(View v, int fill, int stroke, float radiusPx, float dp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setStroke(Math.max(1, (int)(1.5f * dp)), stroke);
        d.setCornerRadius(radiusPx);
        v.setBackground(d);
    }

    void styleBtn(Button b, int fill, int stroke, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setStroke(2, stroke);
        d.setCornerRadius(radiusPx);
        b.setBackground(d);
    }
                                                              }
