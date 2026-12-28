package ca.horizon.widget;

import android.content.Context;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.Scroller;

/** Pages side by side that follow the finger. */
final class Pager extends ViewGroup {
    interface Moved { void moved(float page); }

    private final Moved moved;
    private final Scroller scroller;
    private final int slop;
    private VelocityTracker speed;
    private float downX, downY, lastX;
    private boolean dragging, blocked;
    private int page;

    Pager(Context c, Moved moved) {
        super(c);
        this.moved = moved;
        scroller = new Scroller(c, new DecelerateInterpolator(1.6f));
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
    }

    int page() { return page; }

    void go(int to, boolean smooth) {
        page = Math.max(0, Math.min(getChildCount() - 1, to));
        // Only the page in view can be read out or reached by keys.
        for (int i = 0; i < getChildCount(); i++) {
            ViewGroup v = (ViewGroup) getChildAt(i);
            v.setImportantForAccessibility(i == page ? View.IMPORTANT_FOR_ACCESSIBILITY_AUTO : View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            v.setDescendantFocusability(i == page ? ViewGroup.FOCUS_BEFORE_DESCENDANTS : ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        }
        int target = page * getWidth();
        if (smooth && getWidth() > 0) {
            scroller.startScroll(getScrollX(), 0, target - getScrollX(), 0, 320);
            postInvalidateOnAnimation();
        } else {
            scroller.forceFinished(true);
            scrollTo(target, 0);
            moved.moved(page);
        }
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), MeasureSpec.getSize(heightSpec));
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(MeasureSpec.makeMeasureSpec(getMeasuredWidth(), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(getMeasuredHeight(), MeasureSpec.EXACTLY));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l;
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).layout(i * w, 0, (i + 1) * w, b - t);
        if (changed) {
            scroller.forceFinished(true);
            scrollTo(page * w, 0);
            moved.moved(page);
        }
    }

    @Override public void computeScroll() {
        if (!scroller.computeScrollOffset()) return;
        scrollTo(scroller.getCurrX(), 0);
        if (getWidth() > 0) moved.moved(getScrollX() / (float) getWidth());
        postInvalidateOnAnimation();
    }

    private static boolean onSlider(View v, int x, int y) {
        Rect r = new Rect();
        if (!v.isShown() || !v.getGlobalVisibleRect(r) || !r.contains(x, y)) return false;
        if (v instanceof Slider) return true;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (onSlider(((ViewGroup) v).getChildAt(i), x, y)) return true;
        return false;
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = lastX = e.getX();
            downY = e.getY();
            dragging = !scroller.isFinished(); // catch a page on the move
            if (dragging) scroller.forceFinished(true);
            Rect me = new Rect();
            getGlobalVisibleRect(me);
            blocked = !dragging && onSlider(getChildAt(page), me.left + (int) e.getX(), me.top + (int) e.getY());
        } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && !blocked && !dragging) startIfSideways(e);
        track(e);
        return dragging;
    }

    private void startIfSideways(MotionEvent e) {
        float dx = Math.abs(e.getX() - downX), dy = Math.abs(e.getY() - downY);
        if (dx <= slop || dx <= dy * 1.3f) return;
        dragging = true;
        lastX = e.getX();
        getParent().requestDisallowInterceptTouchEvent(true);
    }

    private void track(MotionEvent e) {
        if (speed == null) speed = VelocityTracker.obtain();
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) speed.clear();
        speed.addMovement(e);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        track(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (!dragging && !blocked) startIfSideways(e);
                if (!dragging) break;
                float dx = lastX - e.getX();
                int end = (getChildCount() - 1) * getWidth();
                if (getScrollX() + dx < 0 || getScrollX() + dx > end) dx /= 3; // past the first or last page it pulls
                scrollBy(Math.round(dx), 0);
                lastX = e.getX();
                moved.moved(getScrollX() / (float) getWidth());
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    speed.computeCurrentVelocity(1000);
                    float v = e.getActionMasked() == MotionEvent.ACTION_UP ? speed.getXVelocity() : 0, now = getScrollX() / (float) getWidth();
                    float fast = 400 * getResources().getDisplayMetrics().density;
                    int to = Math.abs(v) > fast ? (int) (v < 0 ? Math.floor(now) + 1 : Math.ceil(now) - 1) : Math.round(now);
                    go(Math.max(page - 1, Math.min(page + 1, to)), true);
                }
                dragging = false;
                break;
            default:
        }
        return true;
    }

    @Override public boolean shouldDelayChildPressedState() { return true; }
}
