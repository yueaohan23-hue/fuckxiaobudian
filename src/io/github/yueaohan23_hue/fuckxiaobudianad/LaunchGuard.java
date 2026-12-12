package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.app.Instrumentation;
import android.content.ComponentName;
import android.content.Intent;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/**
 * 拦截广告 Activity 的启动，以及「摇一摇 / 点击广告」跳出去的落地页。
 * execStartActivity 的所有重载都 hook，覆盖 startActivity / startActivityForResult。
 */
public final class LaunchGuard {

    public static void install() {
        XposedBridge.hookAllMethods(Instrumentation.class, "execStartActivity", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!shouldBlock(param.args)) return;
                param.setResult(null);
            }
        });
        HookLog.i("LaunchGuard installed");
    }

    private static boolean shouldBlock(Object[] args) {
        if (args == null) return false;
        for (int i = 0; i < args.length; i++) {
            Object arg = args[i];
            if (arg instanceof Intent) {
                if (blocked((Intent) arg)) return true;
            } else if (arg instanceof Intent[]) {
                Intent[] intents = (Intent[]) arg;
                for (int j = 0; j < intents.length; j++) {
                    if (blocked(intents[j])) return true;
                }
            }
        }
        return false;
    }

    private static boolean blocked(Intent intent) {
        if (intent == null) return false;
        ComponentName component = intent.getComponent();
        if (component != null) {
            String name = component.getClassName();
            if (RemoteSettings.adActivity() && AdPolicy.adActivity(name)) {
                RemoteSettings.hit("launch");
                HookLog.i("blocked launch of ad Activity: " + name);
                return true;
            }
            // 广告 SDK 发起的、跳到本应用之外的 Intent（落地页 / 浏览器 / 商店）
            if (!Config.PKG.equals(component.getPackageName()) && AdPolicy.sdkCaller()) {
                RemoteSettings.hit("launch");
                HookLog.i("blocked ad jump to external app: " + component.flattenToShortString());
                return true;
            }
        }
        // 隐式跳转：广告 SDK 发起、带广告域名的 VIEW
        if (intent.getData() != null && AdPolicy.adUrl(intent.getData().toString())
                && AdPolicy.sdkCaller()) {
            RemoteSettings.hit("launch");
            HookLog.i("blocked ad jump to url: " + intent.getData());
            return true;
        }
        return false;
    }

    private LaunchGuard() {
    }
}
