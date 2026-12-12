package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.content.Context;
import android.content.SharedPreferences;

/** 模块 App 自己的配置与计数存储（只由本进程写，其它进程通过 Provider 访问）。 */
public final class Prefs {
    public static final String NAME = "adkiller";
    public static final String KEY_TOTAL = "total";
    public static final String KEY_LAST_SEEN = "last_seen";
    public static final String PREFIX_CATEGORY = "cat_";
    public static final String AUTHORITY = "io.github.yueaohan23_hue.fuckxiaobudianad.provider";

    /** 统计类别：前 11 项各对应一个开关，最后一项「跳转拦截」没有开关 */
    public static final String[] CATEGORIES = {
            "splash", "activity", "popup", "shake", "view", "request",
            "web", "net", "service", "sensor", "skip", "launch"
    };
    public static final String[] CATEGORY_NAMES = {
            "开屏广告", "广告页面", "弹窗广告", "摇一摇跳转", "广告控件", "广告请求",
            "广告网页", "广告域名", "广告服务与通知", "运动传感器", "自动跳过", "跳转拦截"
    };
    public static final String[] TOGGLE_KEYS = {
            "t_splash", "t_activity", "t_popup", "t_shake", "t_view", "t_request",
            "t_web", "t_net", "t_service", "t_sensor", "t_skip"
    };
    public static final String[] TOGGLE_NAMES = {
            "拦截开屏广告", "拦截广告页面（插屏/激励/全屏）", "拦截弹窗广告",
            "拦截摇一摇跳转", "隐藏广告控件", "拦截广告请求",
            "拦截广告网页", "拦截广告域名（网络层）", "拦截广告服务与通知",
            "拦截全部运动传感器", "自动点击跳过按钮"
    };

    public static SharedPreferences sp(Context context) {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static boolean toggle(Context context, String key, boolean fallback) {
        return sp(context).getBoolean(key, fallback);
    }

    public static void setToggle(Context context, String key, boolean value) {
        sp(context).edit().putBoolean(key, value).apply();
    }

    public static long total(Context context) {
        return sp(context).getLong(KEY_TOTAL, 0L);
    }

    public static long category(Context context, String category) {
        return sp(context).getLong(PREFIX_CATEGORY + category, 0L);
    }

    public static void add(Context context, String category, long count) {
        if (count <= 0) return;
        SharedPreferences preferences = sp(context);
        preferences.edit()
                .putLong(KEY_TOTAL, preferences.getLong(KEY_TOTAL, 0L) + count)
                .putLong(PREFIX_CATEGORY + category, category(context, category) + count)
                .apply();
    }

    public static void reset(Context context) {
        SharedPreferences.Editor editor = sp(context).edit();
        editor.remove(KEY_TOTAL);
        for (int i = 0; i < CATEGORIES.length; i++) {
            editor.remove(PREFIX_CATEGORY + CATEGORIES[i]);
        }
        editor.apply();
    }

    private Prefs() {
    }
}
