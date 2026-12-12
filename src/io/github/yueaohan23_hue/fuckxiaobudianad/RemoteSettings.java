package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicLong;

import de.robv.android.xposed.XposedHelpers;

/**
 * 在目标进程里读设置（通过 Provider），并把拦截次数批量回写。
 * 读失败时保持默认「全部开启」，并退回本地计数，不影响去广告功能。
 */
public final class RemoteSettings {
    public static final int I_SPLASH = 0;
    public static final int I_ACTIVITY = 1;
    public static final int I_POPUP = 2;
    public static final int I_SHAKE = 3;
    public static final int I_VIEW = 4;
    public static final int I_REQUEST = 5;
    public static final int I_WEB = 6;
    public static final int I_NET = 7;
    public static final int I_SERVICE = 8;
    public static final int I_SENSOR = 9;
    public static final int I_SKIP = 10;

    private static final Uri URI = Uri.parse("content://" + Prefs.AUTHORITY);
    private static final long REFRESH_MS = 3000L;
    private static final long FLUSH_MS = 1000L;

    private static final boolean[] FLAGS = new boolean[Prefs.TOGGLE_KEYS.length];
    /** 进程内真实计数，Provider 读不到时兜底显示 */
    private static final AtomicLong[] LOCAL = new AtomicLong[Prefs.CATEGORIES.length];
    private static final AtomicLong[] PENDING = new AtomicLong[Prefs.CATEGORIES.length];
    private static volatile long lastSeen;
    private static volatile boolean ipcOk;
    private static volatile Context appContext;
    private static volatile boolean started;

    static {
        Arrays.fill(FLAGS, true);
        for (int i = 0; i < LOCAL.length; i++) {
            LOCAL[i] = new AtomicLong();
            PENDING[i] = new AtomicLong();
        }
    }

    /** hook 到 Activity / Application 时把 Context 递进来 */
    public static void offer(Context context) {
        if (context == null) return;
        Context application = context.getApplicationContext();
        appContext = application != null ? application : context;
    }

    /** 当前可用的 Context：优先用 hook 拿到的，隐藏 API 拿不到时返回 null */
    public static Context context() {
        Context captured = appContext;
        if (captured != null) return captured;
        return currentContext();
    }

    public static boolean flag(int index) {
        return index >= 0 && index < FLAGS.length && FLAGS[index];
    }

    public static boolean splash() {
        return flag(I_SPLASH);
    }

    public static boolean adActivity() {
        return flag(I_ACTIVITY);
    }

    public static boolean popup() {
        return flag(I_POPUP);
    }

    public static boolean shake() {
        return flag(I_SHAKE);
    }

    public static boolean adView() {
        return flag(I_VIEW);
    }

    public static boolean request() {
        return flag(I_REQUEST);
    }

    public static boolean web() {
        return flag(I_WEB);
    }

    public static boolean net() {
        return flag(I_NET);
    }

    public static boolean service() {
        return flag(I_SERVICE);
    }

    public static boolean sensorAll() {
        return flag(I_SENSOR);
    }

    public static boolean skip() {
        return flag(I_SKIP);
    }

    /** 最近一次读后台数据是否成功 */
    public static boolean ipcOk() {
        return ipcOk;
    }

    /** 在目标进程启动一次：读配置 + 开后台刷新与计数回写线程 */
    public static void start(ClassLoader loader) {
        if (started) return;
        started = true;

        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                long lastRefresh = 0L;
                while (true) {
                    try {
                        long now = System.currentTimeMillis();
                        Context context = context();
                        if (context != null) {
                            if (now - lastRefresh >= REFRESH_MS) {
                                lastRefresh = now;
                                pullConfig(context);
                                ping(context);
                            }
                            flush(context);
                        }
                    } catch (Throwable error) {
                        HookLog.w("settings worker error", error);
                    }
                    try {
                        Thread.sleep(FLUSH_MS);
                    } catch (InterruptedException interrupted) {
                        return;
                    }
                }
            }
        }, "xbud-adkiller");
        worker.setDaemon(true);
        worker.start();
        HookLog.i("settings worker started");
    }

    /** 记一次拦截：本地计数立即 +1，同时排队回写后台 */
    public static void hit(String category) {
        int index = indexOf(category);
        if (index < 0) return;
        LOCAL[index].incrementAndGet();
        PENDING[index].incrementAndGet();
    }

    /** 读后台累计次数：out[0] 是总数，后面依次是各类别 */
    public static long[] stats(Context context) {
        long[] out = new long[Prefs.CATEGORIES.length + 1];
        boolean ok = false;
        try {
            Bundle bundle = context.getContentResolver().call(URI, "stats", null, null);
            if (bundle != null && bundle.containsKey("total")) {
                out[0] = bundle.getLong("total", 0L);
                for (int i = 0; i < Prefs.CATEGORIES.length; i++) {
                    out[i + 1] = bundle.getLong(Prefs.CATEGORIES[i], 0L);
                }
                lastSeen = bundle.getLong("last_seen", 0L);
                ok = true;
            }
        } catch (Throwable error) {
            HookLog.w("stats failed", error);
        }
        ipcOk = ok;
        if (!ok) {
            // 后台读不到就显示本进程真实计数，至少不让面板一直空着
            long total = 0L;
            for (int i = 0; i < LOCAL.length; i++) {
                out[i + 1] = LOCAL[i].get();
                total += out[i + 1];
            }
            out[0] = total;
        }
        return out;
    }

    /** 目标进程最近一次心跳时间，0 表示模块没跑过 */
    public static long lastSeen() {
        return lastSeen;
    }

    /** 心跳：让后台页知道模块正在目标进程里运行 */
    public static void ping(Context context) {
        try {
            Bundle bundle = context.getContentResolver().call(URI, "ping", null, null);
            if (bundle != null && bundle.containsKey("last_seen")) {
                lastSeen = bundle.getLong("last_seen", 0L);
            }
        } catch (Throwable error) {
            HookLog.w("ping failed", error);
        }
    }

    /** 读当前开关状态 */
    public static boolean[] config(Context context) {
        boolean[] out = new boolean[Prefs.TOGGLE_KEYS.length];
        Arrays.fill(out, true);
        try {
            Bundle bundle = context.getContentResolver().call(URI, "config", null, null);
            if (bundle == null) return out;
            for (int i = 0; i < Prefs.TOGGLE_KEYS.length; i++) {
                out[i] = bundle.getBoolean(Prefs.TOGGLE_KEYS[i], true);
            }
        } catch (Throwable error) {
            HookLog.w("config read failed", error);
        }
        return out;
    }

    /** 写开关并立刻在本进程生效 */
    public static void setToggle(Context context, String key, boolean value) {
        Bundle extras = new Bundle();
        extras.putBoolean("value", value);
        try {
            context.getContentResolver().call(URI, "set", key, extras);
        } catch (Throwable error) {
            HookLog.w("set toggle failed: " + key, error);
        }
        applyLocal(key, value);
    }

    public static void reset(Context context) {
        try {
            context.getContentResolver().call(URI, "reset", null, null);
        } catch (Throwable error) {
            HookLog.w("reset failed", error);
        }
        for (int i = 0; i < LOCAL.length; i++) {
            LOCAL[i].set(0L);
            PENDING[i].set(0L);
        }
    }

    private static int indexOf(String category) {
        for (int i = 0; i < Prefs.CATEGORIES.length; i++) {
            if (Prefs.CATEGORIES[i].equals(category)) return i;
        }
        return -1;
    }

    private static int toggleIndex(String key) {
        for (int i = 0; i < Prefs.TOGGLE_KEYS.length; i++) {
            if (Prefs.TOGGLE_KEYS[i].equals(key)) return i;
        }
        return -1;
    }

    private static void applyLocal(String key, boolean value) {
        int index = toggleIndex(key);
        if (index >= 0) FLAGS[index] = value;
    }

    private static void flush(Context context) {
        for (int i = 0; i < PENDING.length; i++) {
            long count = PENDING[i].getAndSet(0L);
            if (count <= 0) continue;
            Bundle extras = new Bundle();
            extras.putLong("count", count);
            try {
                context.getContentResolver().call(URI, "inc", Prefs.CATEGORIES[i], extras);
            } catch (Throwable error) {
                // 回写失败就把次数放回去，下次再试
                PENDING[i].addAndGet(count);
                return;
            }
        }
    }

    private static void pullConfig(Context context) {
        try {
            Bundle bundle = context.getContentResolver().call(URI, "config", null, null);
            if (bundle == null) return;
            for (int i = 0; i < Prefs.TOGGLE_KEYS.length; i++) {
                FLAGS[i] = bundle.getBoolean(Prefs.TOGGLE_KEYS[i], true);
            }
        } catch (Throwable error) {
            HookLog.w("config pull failed; keeping defaults", error);
        }
    }

    private static Context currentContext() {
        try {
            Class<?> activityThread = Class.forName("android.app.ActivityThread");
            return (Context) XposedHelpers.callStaticMethod(activityThread, "currentApplication");
        } catch (Throwable error) {
            // 隐藏 API 被拦时返回 null，等 hook 递 Context 进来
            return null;
        }
    }

    private RemoteSettings() {
    }
}
