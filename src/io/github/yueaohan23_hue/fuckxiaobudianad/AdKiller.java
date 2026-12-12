package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 小步点（run.xbud.android）去广告模块入口。
 *
 * 覆盖：开屏广告、弹窗广告、插屏 / 激励视频 / 全屏视频 Activity、
 *      摇一摇跳转广告、广告 View、广告请求（穿山甲等）、WebView 广告落地页。
 * 拦截次数通过 Provider 回写到模块自己的 App，设置页和后台服务实时显示。
 */
public class AdKiller implements IXposedHookLoadPackage {

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam param) {
        if (!Config.PKG.equals(param.packageName)) return;
        if (param.processName != null && !Config.PKG.equals(param.processName)) return;

        HookLog.i("module loaded: process=" + param.processName + ", loader=" + param.classLoader);
        RemoteSettings.start(param.classLoader);
        installAll(param.classLoader);
        reportVersion();
    }

    private void installAll(final ClassLoader loader) {
        guard("ActivityGuard", new Runnable() {
            @Override
            public void run() {
                ActivityGuard.install();
            }
        });
        guard("LaunchGuard", new Runnable() {
            @Override
            public void run() {
                LaunchGuard.install();
            }
        });
        guard("ShakeGuard", new Runnable() {
            @Override
            public void run() {
                ShakeGuard.install();
            }
        });
        guard("PopupGuard", new Runnable() {
            @Override
            public void run() {
                PopupGuard.install();
            }
        });
        guard("ViewGuard", new Runnable() {
            @Override
            public void run() {
                ViewGuard.install();
            }
        });
        guard("AdRequestBlocker", new Runnable() {
            @Override
            public void run() {
                AdRequestBlocker.install(loader);
            }
        });
        guard("WebGuard", new Runnable() {
            @Override
            public void run() {
                WebGuard.install();
            }
        });
        guard("NetGuard", new Runnable() {
            @Override
            public void run() {
                NetGuard.install(loader);
            }
        });
        guard("ServiceGuard", new Runnable() {
            @Override
            public void run() {
                ServiceGuard.install(loader);
            }
        });
        guard("SettingsInjector", new Runnable() {
            @Override
            public void run() {
                SettingsInjector.install();
            }
        });
    }

    /** 每个守卫单独 try/catch，一个失败不影响其它规则 */
    private void guard(String name, Runnable action) {
        try {
            action.run();
        } catch (Throwable error) {
            HookLog.w(name + " failed", error);
        }
    }

    /** 打印目标版本，方便核对规则是否对得上 */
    private void reportVersion() {
        try {
            Context context = RemoteSettings.context();
            if (context == null) return;
            PackageInfo info = context.getPackageManager().getPackageInfo(Config.PKG, 0);
            long code = Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
            HookLog.i("target version: " + info.versionName + " (" + code + "), sdk=" + Build.VERSION.SDK_INT);
        } catch (Throwable error) {
            HookLog.w("target version unavailable", error);
        }
    }
}
