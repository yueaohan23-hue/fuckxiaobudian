package io.github.yueaohan23_hue.fuckxiaobudianad;

import java.net.InetAddress;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

/**
 * 网络层拦截：
 *  1) DNS：广告域名直接解析到 127.0.0.1，覆盖 HttpURLConnection / Socket / 第三方网络库；
 *  2) OkHttp：请求构建时把广告域名改写成本机空地址。
 */
public final class NetGuard {

    public static void install(ClassLoader loader) {
        XposedBridge.hookAllMethods(InetAddress.class, "getAllByName", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.net()) return;
                if (param.args == null || param.args.length == 0) return;
                Object first = param.args[0];
                if (!(first instanceof String) || !AdPolicy.adUrl((String) first)) return;
                InetAddress[] loopback = loopback();
                if (loopback != null) {
                    param.setResult(loopback);
                    RemoteSettings.hit("net");
                    HookLog.i("dns blocked: " + first);
                }
            }
        });

        XposedBridge.hookAllMethods(InetAddress.class, "getByName", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.net()) return;
                if (param.args == null || param.args.length == 0) return;
                Object first = param.args[0];
                if (!(first instanceof String) || !AdPolicy.adUrl((String) first)) return;
                InetAddress[] loopback = loopback();
                if (loopback != null && loopback.length > 0) {
                    param.setResult(loopback[0]);
                    RemoteSettings.hit("net");
                    HookLog.i("dns blocked: " + first);
                }
            }
        });

        try {
            Class<?> builder = XposedHelpers.findClassIfExists("okhttp3.Request$Builder", loader);
            if (builder != null) {
                XposedBridge.hookAllMethods(builder, "build", new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (!RemoteSettings.net()) return;
                        Object request = param.getResult();
                        if (request == null) return;
                        try {
                            String url = String.valueOf(XposedHelpers.callMethod(request, "url"));
                            if (!AdPolicy.adUrl(url)) return;
                            Object rewritten = XposedHelpers.callMethod(request, "newBuilder");
                            XposedHelpers.callMethod(rewritten, "url", "http://127.0.0.1/");
                            param.setResult(XposedHelpers.callMethod(rewritten, "build"));
                            RemoteSettings.hit("net");
                            HookLog.i("okhttp ad request blocked: " + url);
                        } catch (Throwable error) {
                            HookLog.w("okhttp rewrite failed", error);
                        }
                    }
                });
            }
        } catch (Throwable error) {
            HookLog.w("okhttp unavailable", error);
        }
        HookLog.i("NetGuard installed");
    }

    private static InetAddress[] loopback() {
        try {
            return new InetAddress[]{InetAddress.getByAddress(new byte[]{127, 0, 0, 1})};
        } catch (Throwable error) {
            return null;
        }
    }

    private NetGuard() {
    }
}
