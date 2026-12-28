package ca.horizon.widget;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Colours and building blocks of the app. The colours are Android's own tones of the phone's wallpaper, light or dark. */
final class Ui {
    interface Pick { void picked(int value); }

    final Context context;
    final boolean dark;
    final int back, card, primary, onPrimary, container, onContainer, text, dim, track, outline;

    Ui(Context c) {
        context = c;
        dark = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        back = c.getColor(dark ? android.R.color.system_neutral1_900 : android.R.color.system_neutral1_50);
        card = Scene.mix(back, c.getColor(dark ? android.R.color.system_neutral2_700 : android.R.color.system_neutral1_0), dark ? 0.35f : 0.85f);
        primary = c.getColor(dark ? android.R.color.system_accent1_200 : android.R.color.system_accent1_600);
        onPrimary = c.getColor(dark ? android.R.color.system_accent1_800 : android.R.color.system_accent1_0);
        container = c.getColor(dark ? android.R.color.system_accent1_700 : android.R.color.system_accent1_100);
        onContainer = c.getColor(dark ? android.R.color.system_accent1_100 : android.R.color.system_accent1_900);
        text = c.getColor(dark ? android.R.color.system_neutral1_100 : android.R.color.system_neutral1_900);
        dim = c.getColor(dark ? android.R.color.system_neutral2_200 : android.R.color.system_neutral2_700);
        track = c.getColor(dark ? android.R.color.system_neutral2_700 : android.R.color.system_neutral2_100);
        outline = c.getColor(dark ? android.R.color.system_neutral2_400 : android.R.color.system_neutral2_500);
    }

    int px(float dp) { return Math.round(dp * context.getResources().getDisplayMetrics().density); }

    static GradientDrawable round(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    /** A rounded surface that ripples when touched. */
    Drawable touchable(int color, int ink, float radius, int line) {
        GradientDrawable g = round(color, radius);
        if (line != 0) g.setStroke(px(1), line);
        return new RippleDrawable(ColorStateList.valueOf(Scene.alpha(ink, 0.14f)), g, round(0xFFFFFFFF, radius));
    }

    TextView words(CharSequence words, float size, int color, boolean strong) {
        TextView t = new TextView(context);
        t.setText(words);
        t.setTextSize(size);
        t.setTextColor(color);
        if (strong) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(context);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams wide() { return new LinearLayout.LayoutParams(-1, -2); }

    /** A card with a heading, added to the column. */
    LinearLayout card(ViewGroup to, String title) {
        LinearLayout l = column();
        l.setBackground(round(card, px(24)));
        l.setPadding(px(20), px(16), px(20), px(16));
        if (title != null) {
            TextView t = words(title, 17, text, true);
            t.setAccessibilityHeading(true);
            t.setPadding(0, 0, 0, px(6));
            l.addView(t);
        }
        LinearLayout.LayoutParams p = wide();
        p.bottomMargin = px(12);
        to.addView(l, p);
        return l;
    }

    TextView note(ViewGroup to, CharSequence words) {
        TextView t = words(words, 13, dim, false);
        t.setLineSpacing(0, 1.12f);
        t.setPadding(0, px(4), 0, px(6));
        to.addView(t, wide());
        return t;
    }

    void label(ViewGroup to, String words) {
        TextView t = words(words, 14, text, false);
        t.setPadding(0, px(12), 0, px(8));
        to.addView(t, wide());
    }

    TextView button(ViewGroup to, String words, boolean filled, View.OnClickListener tap) {
        TextView t = words(words, 14, filled ? onPrimary : onContainer, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(px(48));
        t.setPadding(px(20), 0, px(20), 0);
        t.setBackground(touchable(filled ? primary : container, filled ? onPrimary : onContainer, px(24), 0));
        t.setOnClickListener(tap);
        role(t, "android.widget.Button");
        LinearLayout.LayoutParams p = wide();
        p.topMargin = px(8);
        to.addView(t, p);
        return t;
    }

    void plain(ViewGroup to, String words, View.OnClickListener tap) {
        TextView t = words(words, 14, primary, true);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(px(48));
        t.setPadding(px(12), 0, px(12), 0);
        t.setBackground(touchable(card, primary, px(24), 0));
        t.setOnClickListener(tap);
        role(t, "android.widget.Button");
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = -px(12);
        p.topMargin = px(4);
        to.addView(t, p);
    }

    /** One choice out of a few, as chips that wrap onto further lines. */
    void choice(ViewGroup to, String name, final String[] names, final int[] values, int now, final Pick pick) {
        if (name != null) label(to, name);
        final Flow flow = new Flow(context, px(8));
        for (int i = 0; i < names.length; i++) {
            final int value = values[i];
            final TextView chip = words(names[i], 14, text, true);
            chip.setGravity(Gravity.CENTER);
            chip.setMinHeight(px(40));
            chip.setPadding(px(16), 0, px(16), 0);
            role(chip, "android.widget.RadioButton");
            if (name != null) chip.setContentDescription(name + ", " + names[i]);
            chip.setTag(value);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    mark(flow, value);
                    pick.picked(value);
                }
            });
            flow.addView(chip);
        }
        mark(flow, now);
        LinearLayout.LayoutParams p = wide();
        p.bottomMargin = px(6);
        to.addView(flow, p);
    }

    private void mark(Flow flow, int value) {
        for (int i = 0; i < flow.getChildCount(); i++) {
            TextView chip = (TextView) flow.getChildAt(i);
            boolean on = chip.getTag().equals(value);
            chip.setSelected(on);
            chip.setTextColor(on ? onPrimary : dim);
            chip.setBackground(touchable(on ? primary : card, on ? onPrimary : text, px(on ? 20 : 12), on ? 0 : Scene.alpha(outline, 0.6f)));
        }
    }

    interface Words { String of(int value); }

    /** A name, the value in words, and a slider under them. */
    Slider slide(ViewGroup to, String name, int from, int upTo, int step, int now, final Words words, final Pick pick) {
        LinearLayout row = new LinearLayout(context);
        row.setPadding(0, px(12), 0, 0);
        row.addView(words(name, 14, text, false), new LinearLayout.LayoutParams(0, -2, 1));
        final TextView shown = words(words.of(now), 14, primary, true);
        row.addView(shown);
        row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS); // the slider says both
        to.addView(row, wide());
        Slider s = new Slider(this, name, from, upTo, step, now, words, new Pick() {
            @Override public void picked(int value) {
                shown.setText(words.of(value));
                pick.picked(value);
            }
        });
        to.addView(s, new LinearLayout.LayoutParams(-1, px(48)));
        return s;
    }

    static void role(View v, final String name) {
        v.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(name);
                if (name.endsWith("RadioButton")) {
                    info.setCheckable(true);
                    info.setChecked(host.isSelected());
                }
            }
        });
    }
}
