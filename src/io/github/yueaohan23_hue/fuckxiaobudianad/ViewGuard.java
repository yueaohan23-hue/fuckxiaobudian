package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/** 广告 View：直接置为 GONE，并在界面恢复后多次扫描视图树兜底。 */
public final class ViewGuard {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<Activity, Runnable> TASKS = new WeakHashMap<>();
    private static final long[] DELAYS = {0L, 300L, 800L, 1500L, 3000L, 6000L};

    public static void install() {
        XposedBridge.hookAllMethods(View.class, "setVisibility", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.adView()) return;
                View view = (View) param.thisObject;
                if (AdPolicy.adViewClass(view.getClass().getName()) && !isGone(param.args[0])) {
                    param.args[0] = Integer.valueOf(View.GONE);
                }
            }
        });

        XposedBridge.hookAllMethods(ViewGroup.class, "addView", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.adView()) return;
                if (param.args == null || param.args.length == 0) return;
                Object first = param.args[0];
                if (first instanceof View) hide((View) first);
            }
        });

        // XML 膨胀出来的广告控件不走 addView，这里补一刀
        XposedBridge.hookAllMethods(View.class, "onAttachedToWindow", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.adView()) return;
                View view = (View) param.thisObject;
                if (AdPolicy.adViewClass(view.getClass().getName())
                        && view.getVisibility() != View.GONE) {
                    view.setVisibility(View.GONE);
                    RemoteSettings.hit("view");
                    HookLog.i("hidden attached ad view: " + view.getClass().getName());
                }
            }
        });
        HookLog.i("ViewGuard installed");
    }

    private static boolean isGone(Object value) {
        return value instanceof Integer && ((Integer) value).intValue() == View.GONE;
    }

    /** 递归扫描视图树，把广告控件全部隐藏 */
    public static void hide(View view) {
        if (view == null) return;
        String name = view.getClass().getName();
        boolean ad = AdPolicy.adViewClass(name);
        if (!ad) {
            int id = view.getId();
            if (id != View.NO_ID) {
                try {
                    ad = AdPolicy.adResourceName(view.getResources().getResourceEntryName(id));
                } catch (Throwable ignored) {
                    // 资源名取不到就跳过
                }
            }
        }
        if (ad) {
            if (view.getVisibility() != View.GONE) {
                view.setVisibility(View.GONE);
                RemoteSettings.hit("view");
                HookLog.i("hidden ad view: " + name + " id=0x" + Integer.toHexString(view.getId()));
            }
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                hide(group.getChildAt(i));
            }
        }
    }

    /** 这棵子树里有没有广告控件 */
    public static boolean containsAdView(View view) {
        if (view == null) return false;
        if (AdPolicy.adViewClass(view.getClass().getName())) return true;
        int id = view.getId();
        if (id != View.NO_ID) {
            try {
                if (AdPolicy.adResourceName(view.getResources().getResourceEntryName(id))) return true;
            } catch (Throwable ignored) {
                // ignore
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (containsAdView(group.getChildAt(i))) return true;
            }
        }
        return false;
    }

    /** Activity 恢复后多次清理（广告是延迟加载的） */
    public static void scheduleScrub(final Activity activity) {
        if (activity == null) return;
        final WeakReference<Activity> ref = new WeakReference<>(activity);
        Runnable old = TASKS.remove(activity);
        if (old != null) MAIN.removeCallbacks(old);
        Runnable task = new Runnable() {
            private int index;

            @Override
            public void run() {
                Activity target = ref.get();
                if (target == null || target.isFinishing() || target.isDestroyed()) return;
                try {
                    hide(target.getWindow().getDecorView());
                } catch (Throwable error) {
                    HookLog.w("scrub failed", error);
                }
                if (++index < DELAYS.length) MAIN.postDelayed(this, DELAYS[index]);
            }
        };
        TASKS.put(activity, task);
        MAIN.post(task);
    }

    private ViewGuard() {
    }
}
