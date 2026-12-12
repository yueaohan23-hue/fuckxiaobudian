package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

/**
 * 目标进程把拦截次数写到这里，本 App 的设置页和后台服务从这里读。
 * 所有写入都集中在 Provider 进程里，避免多进程同时改同一个 SharedPreferences。
 *
 * call 的三个重载全部实现，避免系统按不同签名分发时落到默认实现（返回 null）。
 */
public class CounterProvider extends ContentProvider {

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Bundle call(String authority, String method, String arg, Bundle extras) {
        return handle(method, arg, extras);
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        return handle(method, arg, extras);
    }

    private Bundle handle(String method, String arg, Bundle extras) {
        Bundle result = new Bundle();
        if (getContext() == null || method == null) return result;
        try {
            if ("inc".equals(method)) {
                touch();
                long count = extras == null ? 1L : extras.getLong("count", 1L);
                Prefs.add(getContext(), arg, count);
                result.putLong("total", Prefs.total(getContext()));
            } else if ("stats".equals(method)) {
                result.putLong("total", Prefs.total(getContext()));
                result.putLong("last_seen",
                        Prefs.sp(getContext()).getLong(Prefs.KEY_LAST_SEEN, 0L));
                for (int i = 0; i < Prefs.CATEGORIES.length; i++) {
                    result.putLong(Prefs.CATEGORIES[i], Prefs.category(getContext(), Prefs.CATEGORIES[i]));
                }
            } else if ("config".equals(method)) {
                for (int i = 0; i < Prefs.TOGGLE_KEYS.length; i++) {
                    String key = Prefs.TOGGLE_KEYS[i];
                    result.putBoolean(key, Prefs.toggle(getContext(), key, true));
                }
            } else if ("set".equals(method)) {
                if (arg != null && extras != null) {
                    Prefs.setToggle(getContext(), arg, extras.getBoolean("value", true));
                }
                result.putBoolean("ok", true);
            } else if ("reset".equals(method)) {
                Prefs.reset(getContext());
                result.putLong("total", 0L);
            } else if ("ping".equals(method)) {
                touch();
                result.putLong("last_seen",
                        Prefs.sp(getContext()).getLong(Prefs.KEY_LAST_SEEN, 0L));
            }
        } catch (Throwable error) {
            HookLog.w("provider call failed: " + method, error);
        }
        return result;
    }

    /** 计数 / 心跳调用时刷新时间戳，模块 App 的状态页靠它判断目标进程是否在跑 */
    private void touch() {
        try {
            Prefs.sp(getContext()).edit()
                    .putLong(Prefs.KEY_LAST_SEEN, System.currentTimeMillis())
                    .apply();
        } catch (Throwable ignored) {
            // 写不进去不影响计数
        }
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
