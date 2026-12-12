package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 注入到小步点「设置」页的入口：
 * 只有一行名字「小步点去广告」，点开后在同一页面内展开玻璃质感的后台面板。
 *
 * 优先挂到页面已有的滚动容器里（跟着页面一起滚）；
 * 找不到时用限高滚动区兜底，保证原来的设置项还能正常滑动。
 */
public final class SettingsPanel {
    static final String TAG = "xbud_adkiller_entry";
    private static final float MAX_HEIGHT_RATIO = 0.55f;
    private static final Map<Activity, BackendPanel> PANELS = new WeakHashMap<>();
    private static volatile boolean expanded;

    public static void attach(final Activity activity) {
        try {
            View decor = activity.getWindow().getDecorView();
            if (decor == null || decor.findViewWithTag(TAG) != null) return;
            ViewGroup content = (ViewGroup) decor.findViewById(android.R.id.content);
            if (content == null) return;
            RemoteSettings.offer(activity);

            final TextView arrow = new TextView(activity);
            arrow.setText("›");
            arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            arrow.setTextColor(Color.parseColor("#BDBDBD"));
            arrow.setRotation(expanded ? 90f : 0f);

            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundColor(Color.WHITE);
            row.setPadding(dp(activity, 16), dp(activity, 15), dp(activity, 16), dp(activity, 15));
            row.setClickable(true);

            TextView title = new TextView(activity);
            title.setText("小步点去广告");
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextColor(Color.parseColor("#212121"));
            title.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(title);
            row.addView(arrow);

            final LinearLayout holder = new LinearLayout(activity);
            holder.setOrientation(LinearLayout.VERTICAL);
            holder.setVisibility(expanded ? View.VISIBLE : View.GONE);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    expanded = !expanded;
                    holder.setVisibility(expanded ? View.VISIBLE : View.GONE);
                    arrow.setRotation(expanded ? 90f : 0f);
                    BackendPanel panel = PANELS.get(activity);
                    if (panel == null) {
                        panel = new BackendPanel(activity, true);
                        PANELS.put(activity, panel);
                        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        params.leftMargin = dp(activity, 12);
                        params.rightMargin = dp(activity, 12);
                        params.topMargin = dp(activity, 12);
                        params.bottomMargin = dp(activity, 12);
                        holder.addView(panel.view(), params);
                    }
                    if (expanded) panel.start();
                    else panel.stop();
                }
            });

            LinearLayout wrapper = new LinearLayout(activity);
            wrapper.setOrientation(LinearLayout.VERTICAL);
            wrapper.setBackgroundColor(Color.parseColor("#F5F5F5"));
            wrapper.setPadding(0, dp(activity, 12), 0, 0);
            wrapper.setTag(TAG);
            wrapper.addView(row);
            wrapper.addView(holder);

            View divider = new View(activity);
            divider.setBackgroundColor(Color.parseColor("#EEEEEE"));
            divider.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(activity, 1))));
            wrapper.addView(divider);

            View gap = new View(activity);
            gap.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 12)));
            wrapper.addView(gap);

            insert(activity, content, wrapper);
            HookLog.i("settings entry injected: " + activity.getClass().getName());
        } catch (Throwable error) {
            HookLog.w("entry inject failed", error);
        }
    }

    /** 找一个能跟着页面一起滚的位置；找不到就限高包一层滚动区 */
    private static void insert(Activity activity, ViewGroup content, View wrapper) {
        ViewGroup scrollContent = findScrollContent(content);
        if (scrollContent != null) {
            scrollContent.addView(wrapper, 0, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            HookLog.i("entry added inside page scroll container");
            return;
        }

        ScrollView bound = new ScrollView(activity);
        bound.setBackgroundColor(Color.parseColor("#F5F5F5"));
        bound.setVerticalScrollBarEnabled(false);
        bound.addView(wrapper, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int maxHeight = (int) (activity.getResources().getDisplayMetrics().heightPixels * MAX_HEIGHT_RATIO);
        ViewGroup target = content;
        if (content.getChildCount() > 0 && content.getChildAt(0) instanceof ViewGroup
                && !content.getChildAt(0).getClass().getName().toLowerCase().contains("flutter")) {
            target = (ViewGroup) content.getChildAt(0);
        }
        ViewGroup.LayoutParams params = new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, maxHeight);
        if (target == content) {
            content.addView(bound, params);
        } else {
            target.addView(bound, 0, params);
        }
        HookLog.i("entry added as bounded scroll area");
    }

    /** 找页面里的 ScrollView / NestedScrollView，返回它的内容容器 */
    private static ViewGroup findScrollContent(View view) {
        if (view == null) return null;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            String name = group.getClass().getName().toLowerCase();
            if (name.contains("scrollview") && group.getChildCount() > 0
                    && group.getChildAt(0) instanceof ViewGroup) {
                return (ViewGroup) group.getChildAt(0);
            }
            for (int i = 0; i < group.getChildCount(); i++) {
                ViewGroup found = findScrollContent(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    public static void detach(Activity activity) {
        BackendPanel panel = PANELS.remove(activity);
        if (panel != null) panel.stop();
    }

    private static int dp(Activity activity, int value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }

    private SettingsPanel() {
    }
}
