package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.content.Context;
import android.webkit.WebView;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Set;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * 广告请求层：
 *  1) 穿山甲（CSJ）TTAdNative 的 load* 全部直接失败，不回调；
 *  2) 其它常见 SDK 的 load / show / request 入口同样短路。
 */
public final class AdRequestBlocker {
    private static final String CSJ_API = "com.bytedance.sdk.openadsdk.";
    private static final String[] EXTRA_ENTRY_CLASSES = {
            "com.qq.e.ads.splash.SplashAD",
            "com.qq.e.ads.nativead.NativeAD",
            "com.qq.e.ads.banner.BannerAD",
            "com.qq.e.ads.interstitial.InterstitialAD",
            "com.qq.e.ads.rewardvideo.RewardVideoAD",
            "com.qq.e.ads.cfg.GDTAdSdk",
            "com.qq.e.ads.appdownload.APPDownloadAD",
            "com.sigmob.sdk.SigmobAdSdk",
            "com.kwad.sdk.api.KsAdSDK",
            "com.kwad.components.ad.sdk.KsAdSdk",
            "com.beizi.ad.sdk.BeiziAdSdk",
            "com.baidu.mobads.sdk.api.BaiduNativeManager",
            "com.baidu.mobads.sdk.api.SplashAd",
            "com.anythink.sdk.ATAdSDK",
            "com.qumeng.advlib.api.QuMengAdSdk",
            "com.octopus.ad.api.OctopusAdSdk",
            "xyz.adscope.amps.AdScopeSdk",
            "com.sy.adsdk.SyAdSdk",
            "com.gt.sdk.GtAdSdk",
            "com.mercury.sdk.MercuryAdSdk",
            "com.meishu.sdk.MeishuAdSdk",
            "com.fancy.mpsdk.MpAdSdk"
    };
    private static final Set<Method> HOOKED = new HashSet<>();
    private static final Set<String> LOGGED = new HashSet<>();

    public static void install(final ClassLoader loader) {
        {
            try {
                hookLoads(XposedHelpers.findClassIfExists("com.byazt.io.c$c", loader));
            } catch (Throwable error) {
                HookLog.w("CSJ direct impl unavailable", error);
            }
            try {
                Class<?> sdk = XposedHelpers.findClassIfExists(CSJ_API + "TTAdSdk", loader);
                if (sdk != null) {
                    Method getter = sdk.getMethod("getAdManager");
                    XposedBridge.hookMethod(getter, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Object manager = param.getResult();
                            if (manager != null) hookFactory(manager);
                        }
                    });
                }
            } catch (Throwable error) {
                HookLog.w("CSJ manager watch unavailable", error);
            }
        }

        for (int i = 0; i < EXTRA_ENTRY_CLASSES.length; i++) {
            try {
                Class<?> type = XposedHelpers.findClassIfExists(EXTRA_ENTRY_CLASSES[i], loader);
                if (type != null) hookLoadLike(type);
            } catch (Throwable error) {
                HookLog.w("entry unavailable: " + EXTRA_ENTRY_CLASSES[i], error);
            }
        }
        HookLog.i("AdRequestBlocker installed");
    }

    private static void hookFactory(Object manager) {
        try {
            for (Method method : manager.getClass().getMethods()) {
                if (!"createAdNative".equals(method.getName())) continue;
                if (method.getParameterTypes().length != 1
                        || method.getParameterTypes()[0] != Context.class) continue;
                XposedBridge.hookMethod(method, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        Object adLoader = param.getResult();
                        if (adLoader != null) hookLoads(adLoader.getClass());
                    }
                });
            }
        } catch (Throwable error) {
            HookLog.w("CSJ factory unavailable", error);
        }
    }

    /** 把 TTAdNative 实现类上所有 void load* 短路 */
    private static synchronized void hookLoads(Class<?> implementation) {
        if (implementation == null) return;
        try {
            Class<?> contract = Class.forName(CSJ_API + "TTAdNative", false, implementation.getClassLoader());
            if (!contract.isAssignableFrom(implementation)) return;
            Method[] operations = contract.getMethods();
            int count = 0;
            for (int i = 0; i < operations.length; i++) {
                Method operation = operations[i];
                if (!operation.getName().startsWith("load") || operation.getReturnType() != void.class) continue;
                Method target = implementation.getMethod(operation.getName(), operation.getParameterTypes());
                if (Modifier.isAbstract(target.getModifiers()) || Modifier.isStatic(target.getModifiers())) continue;
                if (!HOOKED.add(target)) continue;
                XposedBridge.hookMethod(target, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (!RemoteSettings.request()) return;
                        RemoteSettings.hit("request");
                        logOnce("CSJ request blocked: " + target.getName());
                        param.setResult(null);
                    }
                });
                count++;
            }
            HookLog.i("CSJ load hooks on " + implementation.getName() + ": " + count);
        } catch (Throwable error) {
            HookLog.w("CSJ load hooks failed: " + implementation.getName(), error);
        }
    }

    /** 其它 SDK：名字以 load / show / request 开头且返回 void 或 boolean 的方法直接短路 */
    private static synchronized void hookLoadLike(Class<?> type) {
        Method[] methods = type.getDeclaredMethods();
        int count = 0;
        for (int i = 0; i < methods.length; i++) {
            final Method method = methods[i];
            String name = method.getName();
            if (!(name.startsWith("load") || name.startsWith("show") || name.startsWith("request"))) continue;
            Class<?> ret = method.getReturnType();
            if (ret != void.class && ret != boolean.class) continue;
            if (Modifier.isAbstract(method.getModifiers()) || Modifier.isStatic(method.getModifiers())) continue;
            if (!HOOKED.add(method)) continue;
            XposedBridge.hookMethod(method, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (!RemoteSettings.request()) return;
                    RemoteSettings.hit("request");
                    logOnce("SDK call blocked: " + method.getDeclaringClass().getName() + "." + method.getName());
                    param.setResult(ret == boolean.class ? Boolean.FALSE : null);
                }
            });
            count++;
        }
        if (count > 0) HookLog.i("SDK hooks on " + type.getName() + ": " + count);
    }

    private static void logOnce(String message) {
        synchronized (LOGGED) {
            if (LOGGED.size() < 60 && LOGGED.add(message)) HookLog.i(message);
        }
    }

    private AdRequestBlocker() {
    }
}
