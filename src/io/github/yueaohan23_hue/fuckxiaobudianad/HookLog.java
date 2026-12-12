package io.github.yueaohan23_hue.fuckxiaobudianad;

import de.robv.android.xposed.XposedBridge;

/** 统一日志，输出到 LSPosed 日志。 */
public final class HookLog {
    private static final String TAG = "XbudAdKiller";

    public static void i(String message) {
        XposedBridge.log(TAG + ": " + message);
    }

    public static void w(String message) {
        XposedBridge.log(TAG + ": [W] " + message);
    }

    public static void w(String message, Throwable error) {
        XposedBridge.log(TAG + ": [W] " + message + " -> " + error);
    }

    private HookLog() {
    }
}
