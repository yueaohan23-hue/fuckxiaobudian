package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.ContextWrapper;
import android.content.Intent;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * 后台拦截：
 *  1) 广告 SDK 自己的 Service 不让起、不让绑（下载器 / 预加载 / 保活）；
 *  2) 广告 SDK 发的通知栏推送直接吞掉。
 */
public final class ServiceGuard {

    public static void install(ClassLoader loader) {
        XC_MethodHook startHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.service()) return;
                if (!adIntent(param.args)) return;
                RemoteSettings.hit("service");
                param.setResult(null);
            }
        };
        XC_MethodHook bindHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.service()) return;
                if (!adIntent(param.args)) return;
                RemoteSettings.hit("service");
                param.setResult(Boolean.FALSE);
            }
        };

        hook(ContextWrapper.class, "startService", startHook);
        hook(ContextWrapper.class, "bindService", bindHook);
        try {
            Class<?> impl = XposedHelpers.findClassIfExists("android.app.ContextImpl", loader);
            if (impl != null) {
                hook(impl, "startService", startHook);
                hook(impl, "bindService", bindHook);
            }
        } catch (Throwable error) {
            HookLog.w("ContextImpl unavailable", error);
        }

        XposedBridge.hookAllMethods(NotificationManager.class, "notify", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.service()) return;
                if (!AdPolicy.sdkCaller()) return;
                RemoteSettings.hit("service");
                HookLog.i("blocked ad notification");
                param.setResult(null);
            }
        });
        HookLog.i("ServiceGuard installed");
    }

    private static void hook(Class<?> type, String method, XC_MethodHook callback) {
        try {
            XposedBridge.hookAllMethods(type, method, callback);
        } catch (Throwable error) {
            HookLog.w("hook " + type.getName() + "." + method + " failed", error);
        }
    }

    private static boolean adIntent(Object[] args) {
        if (args == null) return false;
        for (int i = 0; i < args.length; i++) {
            if (!(args[i] instanceof Intent)) continue;
            Intent intent = (Intent) args[i];
            ComponentName component = intent.getComponent();
            if (component != null && AdPolicy.sdkClass(component.getClassName())) {
                HookLog.i("blocked ad service: " + component.flattenToShortString());
                return true;
            }
        }
        return false;
    }

    private ServiceGuard() {
    }
}
