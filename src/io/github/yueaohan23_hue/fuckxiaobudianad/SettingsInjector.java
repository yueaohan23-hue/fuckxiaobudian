package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.pm.ActivityInfo;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/** 把去广告面板注入小步点自己的「设置」页。 */
public final class SettingsInjector {

    public static void install() {
        XposedBridge.hookAllMethods(Instrumentation.class, "callActivityOnResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                Object first = param.args.length > 0 ? param.args[0] : null;
                if (!(first instanceof Activity)) return;
                Activity activity = (Activity) first;
                if (isSettingsPage(activity)) SettingsPanel.attach(activity);
            }
        });
        XposedBridge.hookAllMethods(Instrumentation.class, "callActivityOnPause", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                Object first = param.args.length > 0 ? param.args[0] : null;
                if (first instanceof Activity) SettingsPanel.detach((Activity) first);
            }
        });
        HookLog.i("SettingsInjector installed");
    }

    private static boolean isSettingsPage(Activity activity) {
        String name = activity.getClass().getName();
        if (!name.startsWith(Config.PKG)) return false;
        String lower = name.toLowerCase();
        if (lower.contains("setting") || lower.contains("config")) return true;
        try {
            CharSequence title = activity.getTitle();
            if (title != null && title.toString().contains("设置")) return true;
            ActivityInfo info = activity.getPackageManager()
                    .getActivityInfo(activity.getComponentName(), 0);
            if (info.loadLabel(activity.getPackageManager()).toString().contains("设置")) return true;
        } catch (Throwable ignored) {
            // 拿不到标题就按类名判断
        }
        return false;
    }

    private SettingsInjector() {
    }
}
