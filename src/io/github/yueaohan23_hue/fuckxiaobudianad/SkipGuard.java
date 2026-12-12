package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;

import java.util.HashSet;
import java.util.Set;

/**
 * 自动点击开屏 / 广告页上的「跳过」「关闭」按钮。
 * 只在开屏页和广告页里找，不动正常业务页面。
 */
public final class SkipGuard {
    /** 小步点 2.6.8 资源表里实测的跳过 / 关闭控件 id */
    private static final int[] KNOWN_IDS = {
            0x7f0a0154, // btnJump
            0x7f0a01b4, // closeAdvertLayout
            0x7f0a060f, 0x7f0a0610, // ksad_splash_skip_left/right_view
            0x7f0a05f7, 0x7f0a05f8, // ksad_splash_circle_skip_left/right_view
            0x7f0a0399  // iv_ad_skip_countdown
    };
    private static final String[] NAME_KEYWORDS = {
            "skip", "jump", "closeadvert", "ad_close", "close_ad", "btnclose", "tvskip"
    };
    private static final Set<String> CLICKED = new HashSet<>();
    private static final android.os.Handler MAIN =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private static final long[] DELAYS = {0L, 300L, 1000L, 2500L};

    /** 广告按钮是延迟出现的，恢复后多次尝试 */
    public static void schedule(final Activity activity) {
        if (!RemoteSettings.skip() || activity == null) return;
        final java.lang.ref.WeakReference<Activity> ref =
                new java.lang.ref.WeakReference<>(activity);
        for (int i = 0; i < DELAYS.length; i++) {
            MAIN.postDelayed(new Runnable() {
                @Override
                public void run() {
                    Activity target = ref.get();
                    if (target == null || target.isFinishing() || target.isDestroyed()) return;
                    click(target);
                }
            }, DELAYS[i]);
        }
    }

    public static void click(Activity activity) {
        if (!RemoteSettings.skip()) return;
        if (activity == null) return;
        String name = activity.getClass().getName();
        if (!AdPolicy.isSplash(name) && !AdPolicy.adActivity(name)) return;
        try {
            if (clickIn(activity.getWindow().getDecorView())) {
                HookLog.i("auto clicked skip on " + name);
            }
        } catch (Throwable error) {
            HookLog.w("auto skip failed", error);
        }
    }

    private static boolean clickIn(View view) {
        if (view == null) return false;
        if (isSkipButton(view)) {
            String key = view.getClass().getName() + "#" + view.getId();
            synchronized (CLICKED) {
                if (!CLICKED.add(key)) return false;
            }
            try {
                return view.performClick();
            } catch (Throwable error) {
                HookLog.w("performClick failed", error);
                return false;
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (clickIn(group.getChildAt(i))) return true;
            }
        }
        return false;
    }

    private static boolean isSkipButton(View view) {
        if (!view.isShown() || !view.isEnabled()) return false;
        int id = view.getId();
        if (id == View.NO_ID) return false;
        for (int i = 0; i < KNOWN_IDS.length; i++) {
            if (KNOWN_IDS[i] == id) return true;
        }
        try {
            String entry = view.getResources().getResourceEntryName(id).toLowerCase();
            for (int i = 0; i < NAME_KEYWORDS.length; i++) {
                if (entry.contains(NAME_KEYWORDS[i])) return true;
            }
        } catch (Throwable ignored) {
            // 资源名取不到就跳过
        }
        return false;
    }

    private SkipGuard() {
    }
}
