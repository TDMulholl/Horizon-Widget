package ca.horizon.widget;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;

/** A slider that takes sideways drags and leaves up and down to the page it is on. */
final class Slider extends View {
    private final Ui ui;
    private final int from, upTo, step;
    private final Ui.Words words;
    private final Ui.Pick pick;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int value;
    private float downX;
    private boolean dragging;

    Slider(Ui ui, String name, int from, int upTo, int step, int now, Ui.Words words, Ui.Pick pick) {
        super(ui.context);
        this.ui = ui;
        this.from = from;
        this.upTo = upTo;
        this.step = step;
        this.words = words;
        this.pick = pick;
        value = now;
        setContentDescription(name);
        setStateDescription(words.of(now));
        setFocusable(true);
    }

    int value() { return value; }

    /** Moves the handle without telling anyone. */
    void show(int now) {
        value = now;
        setStateDescription(words.of(now));
        invalidate();
    }

    private void set(int now) {
        now = Math.max(from, Math.min(upTo, now));
        if (now == value) return;
        show(now);
        pick.picked(now);
    }

    private float margin() { return ui.px(6); }

    private void setAt(float x) {
        float part = (x - margin()) / (getWidth() - 2 * margin());
        set(from + Math.round(part * (upTo - from) / step) * step);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging && Math.abs(e.getX() - downX) > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
                    dragging = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging) setAt(e.getX());
                break;
            case MotionEvent.ACTION_UP:
                setAt(e.getX());
                performClick();
                dragging = false;
                break;
            case MotionEvent.ACTION_CANCEL: dragging = false; break;
            default:
        }
        invalidate();
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }

    private int jump() { return Math.max(step, Math.round((upTo - from) / 20f / step) * step); }

    @Override public boolean onKeyDown(int key, KeyEvent e) {
        if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) return super.onKeyDown(key, e);
        set(value + (key == KeyEvent.KEYCODE_DPAD_LEFT ? -jump() : jump()));
        return true;
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.SeekBar");
        info.setRangeInfo(new AccessibilityNodeInfo.RangeInfo(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, from, upTo, value));
        if (value < upTo) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        if (value > from) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }

    @Override public boolean performAccessibilityAction(int action, Bundle args) {
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) set(value + jump());
        else if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) set(value - jump());
        else return super.performAccessibilityAction(action, args);
        return true;
    }

    @Override protected void onDraw(Canvas c) {
        float left = margin(), right = getWidth() - margin(), mid = getHeight() / 2f, half = ui.px(7), gap = ui.px(5);
        float at = left + (right - left) * (value - from) / (upTo - from), small = ui.px(2);
        bar(c, 0, at - gap, mid, half, ui.primary, half, small);
        bar(c, at + gap, getWidth(), mid, half, ui.track, small, half);
        paint.setColor(ui.primary);
        float thumb = ui.px(dragging ? 1 : 2), tall = ui.px(18);
        c.drawRoundRect(at - thumb, mid - tall, at + thumb, mid + tall, thumb, thumb, paint);
        if (isFocused()) c.drawCircle(at, mid - tall - ui.px(3), ui.px(2), paint);
    }

    private void bar(Canvas c, float x0, float x1, float mid, float half, int color, float roundLeft, float roundRight) {
        if (x1 - x0 < 1) return;
        android.graphics.Path p = new android.graphics.Path();
        p.addRoundRect(x0, mid - half, x1, mid + half, new float[] {roundLeft, roundLeft, roundRight, roundRight, roundRight, roundRight, roundLeft, roundLeft}, android.graphics.Path.Direction.CW);
        paint.setColor(color);
        c.drawPath(p, paint);
    }
}
