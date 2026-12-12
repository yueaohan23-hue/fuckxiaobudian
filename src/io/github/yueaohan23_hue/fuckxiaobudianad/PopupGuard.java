package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.app.Dialog;
import android.view.View;
import android.view.WindowManager;
import android.widget.PopupWindow;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/** 弹窗广告：Dialog / PopupWindow / 直接 addView 的悬浮层。 */
public final class PopupGuard {

    public static void install() {
        XposedBridge.hookAllMethods(Dialog.class, "show", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.popup()) return;
                Dialog dialog = (Dialog) param.thisObject;
                String name = dialog.getClass().getName();
                if (AdPolicy.adViewClass(name) || AdPolicy.sdkCaller()) {
                    RemoteSettings.hit("popup");
                    HookLog.i("blocked ad Dialog: " + name);
                    param.setResult(null);
                }
            }

            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.popup()) return;
                Dialog dialog = (Dialog) param.thisObject;
                if (dialog == null || !dialog.isShowing()) return;
                try {
                    View decor = dialog.getWindow() == null ? null : dialog.getWindow().getDecorView();
                    if (decor != null && ViewGuard.containsAdView(decor)) {
                        dialog.dismiss();
                        RemoteSettings.hit("popup");
                        HookLog.i("dismissed Dialog with ad content: " + dialog.getClass().getName());
                    }
                } catch (Throwable error) {
                    HookLog.w("dialog inspect failed", error);
                }
            }
        });

        XposedBridge.hookAllMethods(PopupWindow.class, "showAtLocation", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.popup()) return;
                if (blockedPopup(param.thisObject)) param.setResult(null);
            }
        });
        XposedBridge.hookAllMethods(PopupWindow.class, "showAsDropDown", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.popup()) return;
                if (blockedPopup(param.thisObject)) param.setResult(null);
            }
        });

        // SDK 直接往 WindowManager 塞的悬浮层
        XposedBridge.hookAllMethods(WindowManager.class, "addView", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (!RemoteSettings.popup()) return;
                if (param.args == null || param.args.length == 0) return;
                Object first = param.args[0];
                if (!(first instanceof View)) return;
                View view = (View) first;
                if (AdPolicy.adViewClass(view.getClass().getName()) || AdPolicy.sdkCaller()) {
                    RemoteSettings.hit("popup");
                    HookLog.i("blocked overlay view: " + view.getClass().getName());
                    param.setResult(null);
                }
            }
        });
        HookLog.i("PopupGuard installed");
    }

    private static boolean blockedPopup(Object popup) {
        if (popup == null) return false;
        String name = popup.getClass().getName();
        if (AdPolicy.adViewClass(name) || AdPolicy.sdkCaller()) {
            RemoteSettings.hit("popup");
            HookLog.i("blocked ad PopupWindow: " + name);
            return true;
        }
        try {
            View content = ((PopupWindow) popup).getContentView();
            if (content != null && ViewGuard.containsAdView(content)) {
                RemoteSettings.hit("popup");
                HookLog.i("blocked PopupWindow with ad content: " + name);
                return true;
            }
        } catch (Throwable ignored) {
            // 拿不到内容视图就放行，交给 ViewGuard 清理
        }
        return false;
    }

    private PopupGuard() {
    }
}
