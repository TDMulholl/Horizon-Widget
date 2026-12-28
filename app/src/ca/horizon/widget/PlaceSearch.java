package ca.horizon.widget;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A field to type a place in, with the matching places under it as you type. */
final class PlaceSearch extends LinearLayout {
    interface Chosen { void chosen(Places.Place place); }

    private static final int PAUSE = 300; // ms after the last letter

    private final Ui ui;
    private final Activity activity;
    private final Chosen chosen;
    private final EditText field;
    private final LinearLayout list;
    private final TextView note;
    private int asked; // only the answer to the newest question counts
    private final Runnable ask = new Runnable() {
        @Override public void run() { search(); }
    };

    PlaceSearch(Ui ui, Activity activity, Chosen chosen) {
        super(activity);
        this.ui = ui;
        this.activity = activity;
        this.chosen = chosen;
        setOrientation(VERTICAL);
        field = new EditText(activity);
        field.setHint("Type a city or town");
        field.setTextSize(16);
        field.setTextColor(ui.text);
        field.setHintTextColor(ui.dim);
        field.setHighlightColor(Scene.alpha(ui.primary, 0.3f));
        GradientDrawable cursor = Ui.round(ui.primary, ui.px(1));
        cursor.setSize(ui.px(2), ui.px(20));
        field.setTextCursorDrawable(cursor);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        field.setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO); // the phone would offer home addresses
        field.setMinHeight(ui.px(52));
        field.setPadding(ui.px(18), 0, ui.px(18), 0);
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setBackground(Ui.round(ui.track, ui.px(26)));
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                asked++;
                removeCallbacks(ask);
                if (typed().length() < 2) show(new ArrayList<Places.Place>(), null); else postDelayed(ask, PAUSE);
            }
        });
        field.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int action, KeyEvent e) {
                if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;
                removeCallbacks(ask);
                if (typed().length() >= 2) search();
                hideKeyboard();
                return true;
            }
        });
        LayoutParams p = Ui.wide();
        p.topMargin = ui.px(12);
        addView(field, p);
        note = ui.note(this, "");
        note.setVisibility(GONE);
        note.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        list = ui.column();
        addView(list, Ui.wide());
    }

    private String typed() { return field.getText().toString().trim(); }

    void leave() {
        if (!field.hasFocus()) return;
        hideKeyboard();
        field.clearFocus();
    }

    private void hideKeyboard() { activity.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(getWindowToken(), 0); }

    private void search() {
        final int mine = ++asked;
        final String typed = typed(), language = Locale.getDefault().getLanguage();
        new Thread() {
            @Override public void run() {
                List<Places.Place> found = new ArrayList<Places.Place>();
                String problem = null;
                try {
                    found = Places.find(typed, language);
                    if (found.isEmpty()) problem = "No place starts with \u201C" + typed + "\u201D.";
                } catch (Exception e) {
                    android.util.Log.w("Horizon", "No place search", e);
                    problem = "The place search can\u2019t be reached. Check your connection and try again.";
                }
                final List<Places.Place> all = found;
                final String say = problem;
                activity.runOnUiThread(new Runnable() {
                    @Override public void run() { if (mine == asked) show(all, say); }
                });
            }
        }.start();
    }

    private void show(List<Places.Place> places, String say) {
        note.setText(say);
        note.setVisibility(say == null ? GONE : VISIBLE);
        list.removeAllViews();
        for (final Places.Place place : places) {
            LinearLayout row = ui.column();
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(ui.px(54));
            row.setPadding(ui.px(18), ui.px(6), ui.px(18), ui.px(6));
            row.setBackground(ui.touchable(ui.card, ui.primary, ui.px(16), 0));
            row.addView(ui.words(place.name, 15, ui.text, true));
            if (!place.where().isEmpty()) row.addView(ui.words(place.where(), 13, ui.dim, false));
            row.setContentDescription(place.full());
            Ui.role(row, "android.widget.Button");
            row.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    leave();
                    field.setText("");
                    chosen.chosen(place);
                }
            });
            list.addView(row, Ui.wide());
        }
        if (!places.isEmpty() && field.hasFocus()) post(new Runnable() { // above the keyboard
            @Override public void run() { requestRectangleOnScreen(new android.graphics.Rect(0, 0, getWidth(), getHeight())); }
        });
    }
}
