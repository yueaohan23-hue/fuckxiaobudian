package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** 模块自带的后台页，和小步点设置页里的面板是同一套玻璃 UI。 */
public class SettingsActivity extends Activity {
    private static final int NOTIFICATION_PERMISSION = 1001;
    private BackendPanel panel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#F5F5F5"));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Glass.dp(this, 12), Glass.dp(this, 16), Glass.dp(this, 12), Glass.dp(this, 24));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        panel = new BackendPanel(this, false);
        root.addView(panel.view(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(scroll);
        askNotificationPermission();
        try {
            startService(new Intent(this, CounterService.class));
        } catch (Throwable ignored) {
            // 起不来也不影响统计
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (panel != null) panel.start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (panel != null) panel.stop();
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, NOTIFICATION_PERMISSION);
            } catch (Throwable ignored) {
                // 没有通知权限也不影响统计
            }
        }
    }
}
