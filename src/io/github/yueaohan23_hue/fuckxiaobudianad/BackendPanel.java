package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** 玻璃质感的后台面板：标题区、拦截总数、每项规则开关、清零、致敬行。 */
public final class BackendPanel {
    private static final int WHITE = 0xFFFFFFFF;
    private static final int WHITE_70 = 0xB3FFFFFF;
    private static final int WHITE_80 = 0xCCFFFFFF;
    private static final String CREDIT_URL = "https://github.com/yueaohan23-hue";

    private final Context context;
    private final boolean injected;
    private final FrameLayout root;
    private TextView totalView;
    private TextView statusView;
    private TextView syncView;
    private final TextView[] categoryViews = new TextView[Prefs.CATEGORIES.length];
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            refresh();
            handler.postDelayed(this, 1000L);
        }
    };

    public BackendPanel(Context context, boolean injected) {
        this.context = context;
        this.injected = injected;

        root = new FrameLayout(context);
        root.setBackground(Glass.container(context));
        root.setClipToOutline(true);
        root.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        root.setElevation(Glass.dp(context, 10));

        Glass.Blobs blobs = new Glass.Blobs(context);
        root.addView(blobs, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Glass.dp(context, 20), Glass.dp(context, 22),
                Glass.dp(context, 20), Glass.dp(context, 20));
        root.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        content.addView(header());

        View line = Glass.highlightLine(context);
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Glass.dp(context, 1)));
        lineParams.topMargin = Glass.dp(context, 16);
        lineParams.bottomMargin = Glass.dp(context, 16);
        content.addView(line, lineParams);

        content.addView(heroCard());

        LinearLayout list = listCard();
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        listParams.topMargin = Glass.dp(context, 14);
        content.addView(list, listParams);

        TextView reset = Glass.text(context, "清零统计", 15, WHITE, true);
        reset.setGravity(Gravity.CENTER);
        reset.setBackground(Glass.card(context, 18, 44, 95));
        reset.setPadding(0, Glass.dp(context, 13), 0, Glass.dp(context, 13));
        reset.setClickable(true);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                RemoteSettings.reset(BackendPanel.this.context);
                refresh();
            }
        });
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resetParams.topMargin = Glass.dp(context, 14);
        content.addView(reset, resetParams);

        content.addView(credit());

        refresh();
    }

    /** 标题区：渐变徽标 + 标题 + 状态胶囊 */
    private View header() {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView glyph = Glass.text(context, "去", 22, WHITE, true);
        glyph.setGravity(Gravity.CENTER);
        LinearLayout badge = new LinearLayout(context);
        badge.setBackground(Glass.badge(context));
        badge.setGravity(Gravity.CENTER);
        badge.setElevation(Glass.dp(context, 4));
        badge.addView(glyph, new LinearLayout.LayoutParams(
                Glass.dp(context, 48), Glass.dp(context, 48)));
        row.addView(badge);

        LinearLayout titles = new LinearLayout(context);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(Glass.dp(context, 14), 0, 0, 0);
        titles.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = Glass.text(context, "小步点去广告", 22, WHITE, true);
        title.setLetterSpacing(0.04f);
        title.setShadowLayer(Glass.dp(context, 6), 0, Glass.dp(context, 1), Color.argb(70, 20, 10, 60));
        titles.addView(title);

        TextView subtitle = Glass.text(context, "拦截统计 · 规则开关", 12, WHITE_70, false);
        subtitle.setPadding(0, Glass.dp(context, 3), 0, Glass.dp(context, 7));
        titles.addView(subtitle);

        statusView = Glass.status(context, "检测中", 0xFFB0BEC5, Color.argb(40, 255, 255, 255));
        LinearLayout statusRow = new LinearLayout(context);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.addView(statusView);
        titles.addView(statusRow);

        row.addView(titles);
        return row;
    }

    /** 总数卡片 */
    private View heroCard() {
        LinearLayout hero = new LinearLayout(context);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackground(Glass.card(context, 22, 46, 100));
        hero.setPadding(Glass.dp(context, 20), Glass.dp(context, 18),
                Glass.dp(context, 20), Glass.dp(context, 18));
        hero.addView(Glass.text(context, "后台已拦截", 12, WHITE_70, false));

        LinearLayout numberRow = new LinearLayout(context);
        numberRow.setOrientation(LinearLayout.HORIZONTAL);
        numberRow.setGravity(Gravity.BOTTOM);
        totalView = Glass.text(context, "0", 44, WHITE, true);
        totalView.setLetterSpacing(0.02f);
        totalView.setShadowLayer(Glass.dp(context, 8), 0, Glass.dp(context, 2), Color.argb(60, 20, 10, 60));
        Glass.gradientText(totalView, new int[]{0xFFFFFFFF, 0xFFE6ECFF});
        numberRow.addView(totalView);
        TextView unit = Glass.text(context, "次广告", 13, WHITE_70, false);
        unit.setPadding(Glass.dp(context, 8), 0, 0, Glass.dp(context, 8));
        numberRow.addView(unit);
        hero.addView(numberRow);
        return hero;
    }

    /** 规则列表卡片 */
    private LinearLayout listCard() {
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackground(Glass.card(context, 22, 36, 85));
        list.setPadding(Glass.dp(context, 6), Glass.dp(context, 12),
                Glass.dp(context, 6), Glass.dp(context, 6));

        TextView sectionTitle = Glass.text(context, "拦截项目", 11, WHITE_70, true);
        sectionTitle.setLetterSpacing(0.12f);
        sectionTitle.setPadding(Glass.dp(context, 14), 0, 0, Glass.dp(context, 6));
        list.addView(sectionTitle);

        boolean[] states = RemoteSettings.config(context);
        for (int i = 0; i < Prefs.CATEGORIES.length; i++) {
            if (i > 0) list.addView(Glass.divider(context));
            boolean hasToggle = i < Prefs.TOGGLE_KEYS.length;
            Switch toggle = null;
            if (hasToggle) {
                final String key = Prefs.TOGGLE_KEYS[i];
                toggle = glassSwitch(context);
                toggle.setChecked(states[i]);
                toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton button, boolean checked) {
                        RemoteSettings.setToggle(BackendPanel.this.context, key, checked);
                    }
                });
            }
            TextView count = Glass.text(context, "0 次", 12, WHITE, false);
            count.setBackground(Glass.pill(context, Color.argb(40, 255, 255, 255), 60));
            count.setPadding(Glass.dp(context, 10), Glass.dp(context, 3),
                    Glass.dp(context, 10), Glass.dp(context, 3));
            categoryViews[i] = count;
            list.addView(row(Prefs.CATEGORY_NAMES[i], count, toggle));
        }
        return list;
    }

    /** 底部致敬行，「清新」可点击跳转 */
    private View credit() {
        LinearLayout footer = new LinearLayout(context);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, Glass.dp(context, 18), 0, 0);

        footer.addView(Glass.text(context, "致敬 ", 12, WHITE_70, false));

        TextView link = Glass.text(context, "清新", 12, WHITE, true);
        link.setPaintFlags(link.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        link.setClickable(true);
        link.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(CREDIT_URL));
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    BackendPanel.this.context.startActivity(intent);
                } catch (Throwable error) {
                    HookLog.w("cannot open credit link", error);
                }
            }
        });
        footer.addView(link);

        footer.addView(Glass.text(context, " 与 minimax m4", 12, WHITE_70, false));
        return footer;
    }

    public View view() {
        return root;
    }

    public void start() {
        if (running) return;
        running = true;
        handler.post(tick);
    }

    public void stop() {
        running = false;
        handler.removeCallbacks(tick);
    }

    private View row(String title, View count, View toggle) {
        LinearLayout line = new LinearLayout(context);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(Glass.dp(context, 14), Glass.dp(context, 10),
                Glass.dp(context, 6), Glass.dp(context, 10));

        TextView name = Glass.text(context, title, 15, WHITE, false);
        name.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        line.addView(name);
        if (count != null) line.addView(count);
        if (toggle != null) line.addView(toggle);
        return line;
    }

    private static Switch glassSwitch(Context context) {
        Switch toggle = new Switch(context);
        int[][] states = {new int[]{android.R.attr.state_checked}, new int[]{}};
        toggle.setThumbTintList(new ColorStateList(states, new int[]{0xFFFFFFFF, 0xFFE6E6F0}));
        toggle.setTrackTintList(new ColorStateList(states,
                new int[]{Color.argb(160, 255, 255, 255), Color.argb(45, 255, 255, 255)}));
        return toggle;
    }

    public void refresh() {
        try {
            long[] stats = RemoteSettings.stats(context);
            totalView.setText(String.valueOf(stats[0]));
            for (int i = 0; i < Prefs.CATEGORIES.length; i++) {
                if (categoryViews[i] != null) {
                    categoryViews[i].setText(stats[i + 1] + " 次");
                }
            }
            updateStatus();
            syncView.setText(RemoteSettings.ipcOk()
                    ? "数据来源：后台统计 · 开关约 3 秒内生效"
                    : "数据来源：本机实时计数（后台同步异常，见 LSPosed 日志）");
        } catch (Throwable error) {
            HookLog.w("panel refresh failed", error);
        }
    }

    private void updateStatus() {
        String label;
        int dot;
        int fill;
        if (injected) {
            // 面板本身就在小步点进程里，能显示出来就说明模块已经注入成功
            label = "模块运行中 · 已注入小步点";
            dot = 0xFF69F0AE;
            fill = Color.argb(45, 105, 240, 174);
            statusView.setText(Glass.statusText(label, dot));
            statusView.setBackground(Glass.pill(context, fill, 70));
            return;
        }
        long lastSeen = RemoteSettings.lastSeen();
        if (lastSeen == 0L) {
            label = "未在 LSPosed 启用";
            dot = 0xFFFF8A80;
            fill = Color.argb(50, 255, 120, 120);
        } else if (System.currentTimeMillis() - lastSeen < 12000L) {
            label = "模块运行中";
            dot = 0xFF69F0AE;
            fill = Color.argb(45, 105, 240, 174);
        } else {
            label = "小步点未运行";
            dot = 0xFFFFD54F;
            fill = Color.argb(45, 255, 213, 79);
        }
        statusView.setText(Glass.statusText(label, dot));
        statusView.setBackground(Glass.pill(context, fill, 70));
    }
}
