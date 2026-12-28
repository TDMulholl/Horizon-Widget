package ca.horizon.widget;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.SpannableString;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.widget.CompoundButton;

/** A whole row that switches: words on the left, the switch on the right. */
final class Toggle extends CompoundButton {
    private Ui ui; // null while the parent's constructor runs
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float at; // 0 off, 1 on

    Toggle(Ui ui, String name, String more, boolean on) {
        super(ui.context);
        this.ui = ui;
        SpannableString s = new SpannableString(more == null ? name : name + "\n" + more);
        if (more != null) {
            s.setSpan(new AbsoluteSizeSpan(13, true), name.length(), s.length(), 0);
            s.setSpan(new ForegroundColorSpan(ui.dim), name.length(), s.length(), 0);
        }
        setText(s);
        setTextSize(14);
        setTextColor(ui.text);
        setLineSpacing(0, 1.1f);
        setButtonDrawable(null);
        setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        setMinHeight(ui.px(56));
        setPadding(ui.px(8), ui.px(8), ui.px(72), ui.px(8));
        setBackground(ui.touchable(ui.card, ui.text, ui.px(14), 0));
        setClickable(true); // a CompoundButton without a style of its own does not answer to touch
        setFocusable(true);
        setChecked(on);
        at = on ? 1 : 0;
    }

    @Override public void setChecked(boolean on) {
        boolean was = isChecked();
        super.setChecked(on);
        if (ui == null || was == on) return;
        if (!isLaidOut()) {
            at = on ? 1 : 0;
            return;
        }
        ValueAnimator move = ValueAnimator.ofFloat(at, on ? 1 : 0).setDuration(160);
        move.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                at = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        move.start();
    }

    @Override public CharSequence getAccessibilityClassName() { return "android.widget.Switch"; }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float wide = ui.px(48), tall = ui.px(28), right = getWidth() - ui.px(8), left = right - wide, mid = getHeight() / 2f, r = tall / 2;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Scene.mix(ui.track, ui.primary, at));
        c.drawRoundRect(left, mid - r, right, mid + r, r, r, paint);
        if (at < 1) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(ui.px(1.5f));
            paint.setColor(Scene.alpha(ui.outline, 1 - at));
            float in = ui.px(0.75f);
            c.drawRoundRect(left + in, mid - r + in, right - in, mid + r - in, r, r, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        paint.setColor(Scene.mix(ui.outline, ui.onPrimary, at));
        c.drawCircle(left + r + (wide - tall) * at, mid, ui.px(8) + ui.px(2.5f) * at, paint);
    }
}
