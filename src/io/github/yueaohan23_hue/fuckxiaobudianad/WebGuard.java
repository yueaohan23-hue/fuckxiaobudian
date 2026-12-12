package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.webkit.WebView;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/** WebView 里的广告落地页直接不加载。 */
public final class WebGuard {

    public static void install() {
        XposedBridge.hookAllMethods(WebView.class, "loadUrl", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.web()) return;
                if (param.args == null || param.args.length == 0) return;
                Object first = param.args[0];
                if (!(first instanceof String)) return;
                String url = (String) first;
                if (AdPolicy.adUrl(url)) {
                    RemoteSettings.hit("web");
                    HookLog.i("blocked ad url: " + url);
                    param.setResult(null);
                }
            }
        });
        HookLog.i("WebGuard installed");
    }

    private WebGuard() {
    }
}
