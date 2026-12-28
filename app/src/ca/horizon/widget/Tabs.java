package ca.horizon.widget;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The names of the pages. A pill slides from one to the next along with the page. */
final class Tabs extends HorizontalScrollView {
    private final Ui ui;
    private final LinearLayout row;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float at;

    Tabs(final Ui ui, String[] names, final Ui.Pick pick) {
        super(ui.context);
        this.ui = ui;
        setHorizontalScrollBarEnabled(false);
        setFillViewport(true);
        row = new LinearLayout(ui.context) {
            @Override protected void onDraw(Canvas c) {
                if (getChildCount() == 0) return;
                View a = getChildAt((int) at), b = getChildAt(Math.min(getChildCount() - 1, (int) at + 1));
                float t = at - (int) at, left = a.getLeft() + (b.getLeft() - a.getLeft()) * t, right = a.getRight() + (b.getRight() - a.getRight()) * t, r = a.getHeight() / 2f;
                paint.setColor(ui.container);
                c.drawRoundRect(left, a.getTop(), right, a.getBottom(), r, r, paint);
            }
        };
        row.setWillNotDraw(false);
        row.setPadding(ui.px(12), ui.px(4), ui.px(12), ui.px(10));
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            TextView t = ui.words(names[i], 14, ui.dim, true);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setMinHeight(ui.px(40)); // after the line above, which would undo it
            t.setPadding(ui.px(14), 0, ui.px(14), 0);
            t.setBackground(ui.touchable(0, ui.text, ui.px(22), 0));
            t.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { pick.picked(index); }
            });
            t.setAccessibilityDelegate(new AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setSelected(Math.round(at) == index);
                    info.setCollectionItemInfo(AccessibilityNodeInfo.CollectionItemInfo.obtain(0, 1, index, 1, false, Math.round(at) == index));
                }
            });
            row.addView(t, new LinearLayout.LayoutParams(-2, -2, 1));
        }
        addView(row, new LayoutParams(-2, -2));
    }

    void show(float page) {
        at = Math.max(0, Math.min(row.getChildCount() - 1, page));
        for (int i = 0; i < row.getChildCount(); i++) ((TextView) row.getChildAt(i)).setTextColor(Scene.mix(ui.dim, ui.onContainer, Math.max(0, 1 - Math.abs(i - at))));
        row.invalidate();
        View a = row.getChildAt((int) at), b = row.getChildAt(Math.min(row.getChildCount() - 1, (int) at + 1));
        float mid = (a.getLeft() + a.getRight()) / 2f, next = (b.getLeft() + b.getRight()) / 2f;
        scrollTo(Math.round(mid + (next - mid) * (at - (int) at) - getWidth() / 2f), 0);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (changed) show(at);
    }
}
