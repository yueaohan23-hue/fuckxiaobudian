package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.Method;

/** 玻璃质感 UI 组件：圆角渐变容器、半透明卡片、柔光色块背景、渐变文字。 */
public final class Glass {

    public static int dp(Context context, int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    /** 半透明白色玻璃卡片 */
    public static GradientDrawable card(Context context, int radiusDp, int fillAlpha, int strokeAlpha) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.argb(fillAlpha, 255, 255, 255));
        drawable.setCornerRadius(dp(context, radiusDp));
        drawable.setStroke(Math.max(1, dp(context, 1)), Color.argb(strokeAlpha, 255, 255, 255));
        return drawable;
    }

    /** 全圆角胶囊 */
    public static GradientDrawable pill(Context context, int fillColor, int strokeAlpha) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fillColor);
        drawable.setCornerRadius(dp(context, 100));
        drawable.setStroke(Math.max(1, dp(context, 1)), Color.argb(strokeAlpha, 255, 255, 255));
        return drawable;
    }

    /** 整个面板的圆角渐变底，带一圈玻璃描边 */
    public static GradientDrawable container(Context context) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF4A74FF, 0xFF7E5BFF, 0xFFB45CFF});
        drawable.setCornerRadius(dp(context, 28));
        drawable.setStroke(Math.max(1, dp(context, 1)), Color.argb(70, 255, 255, 255));
        return drawable;
    }

    /** 暖色渐变徽标底 */
    public static GradientDrawable badge(Context context) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFFFF9A8B, 0xFFFF6A88, 0xFFFF8E53});
        drawable.setCornerRadius(dp(context, 15));
        drawable.setStroke(Math.max(1, dp(context, 1)), Color.argb(120, 255, 255, 255));
        return drawable;
    }

    /** 两头透明的高光分割线 */
    public static View highlightLine(Context context) {
        View line = new View(context);
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0x00FFFFFF, 0x80FFFFFF, 0x00FFFFFF});
        line.setBackground(drawable);
        line.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(context, 1))));
        return line;
    }

    public static TextView text(Context context, String value, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        return view;
    }

    /** 渐变文字 */
    public static void gradientText(TextView view, int[] colors) {
        view.post(new Runnable() {
            @Override
            public void run() {
                try {
                    float width = view.getWidth();
                    if (width <= 0) return;
                    view.getPaint().setShader(new LinearGradient(0, 0, width, 0,
                            colors, null, Shader.TileMode.CLAMP));
                    view.invalidate();
                } catch (Throwable ignored) {
                    // 拿不到宽度就保持纯白
                }
            }
        });
    }

    /** 状态胶囊文案：● 文案，圆点单独着色 */
    public static CharSequence statusText(String label, int dotColor) {
        SpannableString text = new SpannableString("● " + label);
        text.setSpan(new ForegroundColorSpan(dotColor), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }

    /** 状态胶囊：● 文案，圆点单独着色 */
    public static TextView status(Context context, String label, int dotColor, int fillColor) {
        TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        view.setTextColor(0xFFFFFFFF);
        view.setBackground(pill(context, fillColor, 70));
        view.setPadding(dp(context, 10), dp(context, 3), dp(context, 10), dp(context, 3));
        view.setText(statusText(label, dotColor));
        return view;
    }

    public static View divider(Context context) {
        View view = new View(context);
        view.setBackgroundColor(Color.argb(28, 255, 255, 255));
        view.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(context, 1))));
        return view;
    }

    /** 背景柔光色块，API 31+ 再叠一层真实模糊 */
    public static final class Blobs extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public Blobs(Context context) {
            super(context);
            setLayerType(LAYER_TYPE_HARDWARE, null);
            applyBlur();
        }

        private void applyBlur() {
            if (Build.VERSION.SDK_INT < 31) return;
            try {
                Class<?> effect = Class.forName("android.graphics.RenderEffect");
                Method create = effect.getMethod("createBlurEffect", float.class, float.class, effect);
                Object blur = create.invoke(null, 70f, 70f, null);
                Method setter = View.class.getMethod("setRenderEffect", effect);
                setter.invoke(this, blur);
            } catch (Throwable ignored) {
                // 老系统没有 RenderEffect，径向渐变本身已经很柔和
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float width = getWidth();
            float height = getHeight();
            blob(canvas, width * 0.10f, height * 0.14f, width * 0.60f, Color.argb(125, 255, 126, 182));
            blob(canvas, width * 0.90f, height * 0.10f, width * 0.52f, Color.argb(105, 51, 214, 255));
            blob(canvas, width * 0.74f, height * 0.94f, width * 0.62f, Color.argb(95, 255, 216, 107));
            blob(canvas, width * 0.06f, height * 0.90f, width * 0.48f, Color.argb(85, 120, 255, 214));
        }

        private void blob(Canvas canvas, float cx, float cy, float radius, int color) {
            paint.setShader(new RadialGradient(cx, cy, radius, color,
                    color & 0x00FFFFFF, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, radius, paint);
        }
    }

    private Glass() {
    }
}
