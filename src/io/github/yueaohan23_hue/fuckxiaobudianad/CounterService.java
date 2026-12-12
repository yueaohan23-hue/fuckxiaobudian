package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** 后台统计：常驻通知栏显示当前累计拦截次数。 */
public class CounterService extends Service {
    private static final String CHANNEL = "adkiller_counter";
    private static final int NOTIFICATION_ID = 20261111;
    private static final long REFRESH_MS = 2000L;

    private static volatile boolean running;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            pushNotification();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    public static boolean isRunning() {
        return running;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        running = true;
        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacks(tick);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL, "广告拦截统计", NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("显示小步点去广告模块的累计拦截次数");
        manager.createNotificationChannel(channel);
    }

    private void pushNotification() {
        try {
            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return;
            long total = Prefs.total(this);
            Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL)
                    : new Notification.Builder(this);
            builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("小步点去广告")
                    .setContentText("已拦截广告 " + total + " 次")
                    .setOngoing(true)
                    .setOnlyAlertOnce(true);
            manager.notify(NOTIFICATION_ID, builder.build());
        } catch (Throwable error) {
            HookLog.w("notification failed", error);
        }
    }
}
