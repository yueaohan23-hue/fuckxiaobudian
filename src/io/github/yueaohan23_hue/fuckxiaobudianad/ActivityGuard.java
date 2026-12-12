package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/**
 * 所有 Activity 的生命周期入口统一走 Instrumentation，
 * 不受子类是否重写 onCreate 影响。
 */
public final class ActivityGuard {
    private static volatile boolean splashRedirected;

    public static void install() {
        XposedBridge.hookAllMethods(Instrumentation.class, "callActivityOnCreate", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                Object first = param.args.length > 0 ? param.args[0] : null;
                if (!(first instanceof Activity)) return;
                Activity activity = (Activity) first;
                String name = activity.getClass().getName();
                RemoteSettings.offer(activity);

                if (RemoteSettings.adActivity() && AdPolicy.adActivity(name)) {
                    kill(activity, name);
                    return;
                }
                if (RemoteSettings.splash() && AdPolicy.isSplash(name)) {
                    redirectSplash(activity, name);
                    return;
                }
                if (RemoteSettings.adView()) ViewGuard.scheduleScrub(activity);
            }
        });

        XposedBridge.hookAllMethods(Instrumentation.class, "callActivityOnResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                Object first = param.args.length > 0 ? param.args[0] : null;
                if (!(first instanceof Activity)) return;
                Activity activity = (Activity) first;
                String name = activity.getClass().getName();
                RemoteSettings.offer(activity);
                if (AdPolicy.isSplash(name) || AdPolicy.adActivity(name)) {
                    SkipGuard.schedule(activity);
                    return;
                }
                if (RemoteSettings.adView()) ViewGuard.scheduleScrub(activity);
            }
        });
        HookLog.i("ActivityGuard installed");
    }

    /** 广告 Activity：立刻结束，界面不留 */
    private static void kill(Activity activity, String name) {
        try {
            activity.setResult(Activity.RESULT_CANCELED);
            activity.finish();
            RemoteSettings.hit("activity");
            HookLog.i("blocked ad Activity: " + name);
        } catch (Throwable error) {
            HookLog.w("cannot finish ad Activity: " + name, error);
        }
    }

    /** 开屏页：onCreate 走完后直接去主界面 */
    private static void redirectSplash(Activity activity, String name) {
        if (splashRedirected) {
            ViewGuard.scheduleScrub(activity);
            return;
        }
        splashRedirected = true;
        try {
            Intent home = new Intent();
            home.setClassName(Config.PKG, Config.MAIN);
            home.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            activity.startActivity(home);
            activity.finish();
            RemoteSettings.hit("splash");
            HookLog.i("splash redirected to MainActivity from " + name);
        } catch (Throwable error) {
            HookLog.w("splash redirect failed: " + name, error);
            try {
                Intent launch = activity.getPackageManager().getLaunchIntentForPackage(Config.PKG);
                if (launch != null && launch.getComponent() != null
                        && !AdPolicy.isSplash(launch.getComponent().getClassName())) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    activity.startActivity(launch);
                    activity.finish();
                    RemoteSettings.hit("splash");
                    HookLog.i("splash redirected via launch intent");
                }
            } catch (Throwable fallbackError) {
                HookLog.w("splash fallback failed", fallbackError);
            }
        }
    }

    private ActivityGuard() {
    }
}
