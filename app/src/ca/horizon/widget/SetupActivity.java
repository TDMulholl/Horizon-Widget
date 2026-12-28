package ca.horizon.widget;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.format.DateUtils;
import android.text.style.BulletSpan;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** The app: a page for each screen, one for the Easter eggs, one for the rest and one for the patch notes. */
public class SetupActivity extends Activity {
    private static final String[] PAGES = {"Cover", "Inner", "Easter eggs", "General", "Patch notes"};
    static final int EGGS = 2, GENERAL = 3, NOTES = 4;

    private Ui ui;
    private SharedPreferences prefs;
    Pager pager;
    private Tabs tabs;
    private Header header;
    private final FrameLayout[] pages = new FrameLayout[PAGES.length];
    private final List<Preview>[] previews = lists(); // of each page
    private boolean eggsInner; // which screen the Easter egg page is about
    private TextView status;
    private PlaceSearch search;
    private final Handler later = new Handler(Looper.getMainLooper());
    private final Runnable redraw = new Runnable() {
        @Override public void run() {
            Preview.WORK.execute(new Runnable() {
                @Override public void run() { HorizonWidget.refresh(getApplicationContext()); }
            });
        }
    };

    @SuppressWarnings("unchecked") private static List<Preview>[] lists() {
        List<Preview>[] all = new List[PAGES.length];
        for (int i = 0; i < all.length; i++) all[i] = new ArrayList<Preview>();
        return all;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui = new Ui(this);
        prefs = Prefs.of(this);
        eggsInner = state != null ? state.getBoolean("eggsInner") : Prefs.isInner(getResources().getConfiguration().screenWidthDp);

        final LinearLayout root = ui.column();
        root.setBackgroundColor(ui.back);
        header = new Header(ui);
        root.addView(header, Ui.wide());
        tabs = new Tabs(ui, PAGES, new Ui.Pick() {
            @Override public void picked(int index) { pager.go(index, true); }
        });
        root.addView(tabs, Ui.wide());
        pager = new Pager(this, new Pager.Moved() {
            @Override public void moved(float page) {
                tabs.show(page);
                header.page(page);
                if (search != null && Math.abs(page - GENERAL) > 0.5f) search.leave();
            }
        });
        for (int i = 0; i < PAGES.length; i++) {
            pages[i] = new FrameLayout(this);
            pager.addView(pages[i]);
            fill(i);
        }
        root.addView(pager, new LinearLayout.LayoutParams(-1, 0, 1));
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(i.left, 0, i.right, 0);
                header.inset(i.top);
                for (FrameLayout page : pages) {
                    View scroll = page.findViewWithTag("scroll");
                    scroll.setPadding(0, 0, 0, Math.max(i.bottom, insets.getInsets(WindowInsets.Type.ime()).bottom));
                }
                return insets;
            }
        });
        setContentView(root);
        int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        root.getWindowInsetsController().setSystemBarsAppearance(ui.dark ? 0 : WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS, light); // the header is dark enough for white signs
        // Opened from the widget on the inner screen, start on the inner screen's page.
        pager.go(state != null ? state.getInt("page") : eggsInner ? 1 : 0, false);
        if (state == null) header.rise();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page", pager.page());
        out.putBoolean("eggsInner", eggsInner);
    }

    // ---- Pages

    /** Builds a page, or builds it again after a reset, at the place it was scrolled to. */
    private void fill(int page) {
        View old = pages[page].findViewWithTag("scroll");
        final int at = old == null ? 0 : old.getScrollY(), foot = old == null ? 0 : old.getPaddingBottom();
        pages[page].removeAllViews();
        previews[page].clear();
        LinearLayout all = ui.column(), left = ui.column(), right = left;
        final ScrollView scroll = new ScrollView(this);
        scroll.setTag("scroll");
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, foot);
        int screen = getResources().getConfiguration().screenWidthDp;
        LinearLayout body = new LinearLayout(this);
        body.setPadding(ui.px(16), ui.px(4), ui.px(16), ui.px(16));
        body.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        if (screen >= 680 && page != NOTES) { // the inner screen has room for two columns
            right = ui.column();
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            p.leftMargin = ui.px(12);
            body.addView(right, p);
        }
        LinearLayout.LayoutParams p = ui.wide();
        LinearLayout inside = ui.column();
        // On a very low window the preview scrolls away with the rest.
        LinearLayout pinned = getResources().getConfiguration().screenHeightDp < 480 ? inside : all;
        if (page <= EGGS) head(page, pinned);
        inside.addView(body, p);
        scroll.addView(inside);
        all.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        pages[page].addView(all);
        if (page < EGGS) screen(page == 1, left, right);
        else if (page == EGGS) eggs(left, right);
        else if (page == GENERAL) general(left, right);
        else notes(left);
        if (at > 0) scroll.post(new Runnable() {
            @Override public void run() { scroll.scrollTo(0, at); }
        });
    }

    /** Something was set: show it in the previews now and on the Home screen a moment later. */
    private void changed(int page) {
        for (Preview p : previews[page]) p.refresh();
        later.removeCallbacks(redraw);
        later.postDelayed(redraw, 350);
    }

    private void save(int page, String key, int value) {
        prefs.edit().putInt(key, value).apply();
        changed(page);
    }

    private void toggle(final int page, LinearLayout to, String name, String more, final String key, boolean on) {
        Toggle t = new Toggle(ui, name, more, on);
        t.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean now) {
                prefs.edit().putBoolean(key, now).apply();
                changed(page);
            }
        });
        outdent(to, t);
    }

    /** The rows' touch surface reaches a little into the card's margin. */
    private void outdent(LinearLayout to, View v) {
        LinearLayout.LayoutParams p = ui.wide();
        p.leftMargin = p.rightMargin = -ui.px(8);
        to.addView(v, p);
    }

    /** The preview with the time of day and the weather under it. */
    private void head(final int page, LinearLayout to) {
        final boolean inner = page == EGGS ? eggsInner : page == 1;
        LinearLayout head = ui.column();
        head.setPadding(ui.px(16), 0, ui.px(16), ui.px(10));
        if (page == EGGS) which(head);
        final Preview preview = new Preview(ui, inner, 240);
        previews[page].add(preview);
        head.addView(preview, Ui.wide());

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(ui.px(4), ui.px(6), 0, 0);
        final TextView time = ui.words("Now", 14, ui.text, true);
        final TextView live = pill("Back to now"), sky = pill(Preview.SAMPLES[0] + "  \u25BE");
        final Slider day = new Slider(ui, "Time of day in the preview", 0, 1435, 5, minuteNow(), new Ui.Words() {
            @Override public String of(int m) { return clock(m); }
        }, new Ui.Pick() {
            @Override public void picked(int m) {
                preview.minutes = m;
                preview.only = 0;
                time.setText(clock(m));
                live.setVisibility(View.VISIBLE);
                preview.refresh();
            }
        });
        live.setVisibility(View.GONE);
        live.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                preview.minutes = -1;
                preview.only = 0;
                day.show(minuteNow());
                time.setText("Now");
                live.setVisibility(View.GONE);
                preview.refresh();
            }
        });
        sky.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                PopupMenu menu = new PopupMenu(SetupActivity.this, sky);
                for (int i = 0; i < Preview.SAMPLES.length; i++) menu.getMenu().add(Menu.NONE, i, i, Preview.SAMPLES[i]);
                menu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                    @Override public boolean onMenuItemClick(MenuItem item) {
                        preview.sample = item.getItemId();
                        sky.setText(Preview.SAMPLES[item.getItemId()] + "  \u25BE");
                        preview.refresh();
                        return true;
                    }
                });
                menu.show();
            }
        });
        row.addView(time, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(live);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = ui.px(8);
        row.addView(sky, p);
        head.addView(row, Ui.wide());
        head.addView(day, new LinearLayout.LayoutParams(-1, ui.px(44)));
        if (page == EGGS) {
            final TextView shown = ui.words(" ", 13, ui.dim, false);
            shown.setPadding(ui.px(4), 0, ui.px(4), 0);
            head.addView(shown, Ui.wide());
            preview.drawn = new Preview.Drawn() {
                @Override public void drawn(Scene s) {
                    StringBuilder b = new StringBuilder();
                    for (int id : s.shown) for (Eggs.Kind k : Eggs.KINDS) if (k.id == id) b.append(b.length() == 0 ? "" : ", ").append(k.name);
                    shown.setText(!s.eggs && preview.only == 0 ? "Easter eggs are off on this screen" : b.length() == 0 ? "Plain sky at this time" : (preview.only != 0 ? "Trying out: " : "In view: ") + b);
                }
            };
        }
        to.addView(head, Ui.wide());
    }

    private TextView pill(String words) {
        TextView t = ui.words(words, 13, ui.onContainer, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(ui.px(40));
        t.setPadding(ui.px(14), 0, ui.px(14), 0);
        t.setBackground(ui.touchable(ui.container, ui.onContainer, ui.px(20), 0));
        Ui.role(t, "android.widget.Button");
        return t;
    }

    private int minuteNow() {
        java.util.Calendar c = java.util.Calendar.getInstance(Prefs.zone(prefs));
        return Math.min(1435, (c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE)) / 5 * 5);
    }

    private String clock(int minutes) {
        java.util.Calendar c = java.util.Calendar.getInstance(Prefs.zone(prefs));
        c.set(java.util.Calendar.HOUR_OF_DAY, minutes / 60);
        c.set(java.util.Calendar.MINUTE, minutes % 60);
        return Prefs.clock(this, c.getTimeInMillis());
    }

    // ---- Cover and Inner

    private void screen(final boolean inner, LinearLayout left, LinearLayout right) {
        final int page = inner ? 1 : 0;
        themes(ui.card(left, "Theme"), page, inner);

        LinearLayout paper = ui.card(left, "Wallpaper");
        ui.choice(paper, null, new String[] {"Light", "Dark"}, new int[] {1, 0}, Prefs.bright(this, inner) ? 1 : 0, new Ui.Pick() {
            @Override public void picked(int light) {
                prefs.edit().putBoolean(Prefs.key("bright", inner), light == 1).apply();
                changed(page);
            }
        });
        ui.note(paper, "Sets whether lines and text are dark or light. The preview only imitates your wallpaper\u2019s colours.");

        LinearLayout labels = ui.card(right, "Labels");
        toggle(page, labels, "Temperature", null, Prefs.key("temperature", inner), Prefs.temperature(prefs, inner));
        toggle(page, labels, "Sunrise and sunset times", "Moonrise and moonset at night", Prefs.key("times", inner), Prefs.times(prefs, inner));
        toggle(page, labels, "Stardate", null, Prefs.key("stardate", inner), Prefs.stardate(prefs, inner));

        LinearLayout ahead = ui.card(right, "Forecast marks");
        toggle(page, ahead, "Show on the arc", "Rain, snow and storms at the hour they are expected", Prefs.key("forecast", inner), Prefs.forecast(prefs, inner));
        ui.slide(ahead, "Least chance to show one", 10, 90, 10, Prefs.chance(prefs, inner), PERCENT, saver(page, Prefs.key("chance", inner)));

        LinearLayout look = ui.card(right, "Look");
        toggle(page, look, "Arc", "The path of the sun or moon", Prefs.key("arc", inner), Prefs.arc(prefs, inner));
        ui.slide(look, "Arc opacity", 5, 100, 5, Prefs.arcClear(prefs, inner), PERCENT, saver(page, Prefs.key("arcClear", inner)));
        ui.slide(look, "Clouds", 0, 160, 20, Prefs.clouds(prefs, inner), new Ui.Words() {
            @Override public String of(int v) { return v == 0 ? "None" : v < 100 ? "Fewer" : v == 100 ? "As in the sky" : "More"; }
        }, saver(page, Prefs.key("clouds", inner)));
        ui.slide(look, "Line thickness", 60, 200, 10, Prefs.lines(prefs, inner), PERCENT, saver(page, Prefs.key("lines", inner)));
        ui.plain(look, "Reset the look", new View.OnClickListener() {
            @Override public void onClick(View v) {
                SharedPreferences.Editor e = prefs.edit();
                for (String name : new String[] {"arc", "arcClear", "clouds", "lines"}) e.remove(Prefs.key(name, inner));
                e.apply();
                fill(page);
                changed(page);
            }
        });
    }

    private static final Ui.Words PERCENT = new Ui.Words() {
        @Override public String of(int v) { return v + "%"; }
    };

    private Ui.Pick saver(final int page, final String key) {
        return new Ui.Pick() {
            @Override public void picked(int value) { save(page, key, value); }
        };
    }

    private void themes(LinearLayout to, final int page, final boolean inner) {
        final View[] frames = new View[Scene.THEMES.length];
        LinearLayout row = null;
        for (int i = 0; i < frames.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                to.addView(row, Ui.wide());
            }
            final int index = i;
            LinearLayout card = ui.column();
            card.setPadding(ui.px(6), ui.px(6), ui.px(6), ui.px(8));
            Preview p = new Preview(ui, inner, 200);
            p.theme = i;
            p.sample = 2;
            p.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            previews[page].add(p);
            card.addView(p, Ui.wide());
            TextView name = ui.words(Scene.THEMES[i], 13, ui.text, true);
            name.setGravity(Gravity.CENTER);
            name.setPadding(0, ui.px(6), 0, 0);
            card.addView(name, Ui.wide());
            card.setContentDescription(Scene.THEMES[i]);
            Ui.role(card, "android.widget.RadioButton");
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    save(page, Prefs.key("theme", inner), index);
                    frame(frames, index);
                }
            });
            frames[i] = card;
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(0, -2, 1);
            at.topMargin = ui.px(6);
            if (i % 2 == 1) at.leftMargin = ui.px(6);
            row.addView(card, at);
        }
        frame(frames, Prefs.theme(prefs, inner));
    }

    private void frame(View[] frames, int chosen) {
        for (int i = 0; i < frames.length; i++) {
            GradientDrawable g = Ui.round(i == chosen ? ui.container : ui.card, ui.px(20));
            g.setStroke(ui.px(i == chosen ? 2 : 1), i == chosen ? ui.primary : Scene.alpha(ui.outline, 0.35f));
            frames[i].setBackground(g);
            frames[i].setSelected(i == chosen);
        }
    }

    // ---- Easter eggs

    /** Cover or inner, for the Easter egg page. */
    private void which(LinearLayout to) {
        LinearLayout bar = new LinearLayout(this);
        bar.setBackground(Ui.round(ui.track, ui.px(22)));
        bar.setPadding(ui.px(4), ui.px(4), ui.px(4), ui.px(4));
        String[] names = {"Cover: Middle-earth", "Inner: Starfleet"};
        for (int i = 0; i < 2; i++) {
            final boolean inner = i == 1, on = inner == eggsInner;
            TextView t = ui.words(names[i], 13, on ? ui.onPrimary : ui.dim, true);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(ui.px(40));
            t.setBackground(ui.touchable(on ? ui.primary : ui.track, ui.text, ui.px(20), 0));
            t.setSelected(on);
            Ui.role(t, "android.widget.RadioButton");
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (inner == eggsInner) return;
                    eggsInner = inner;
                    fill(EGGS);
                }
            });
            bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        LinearLayout.LayoutParams p = Ui.wide();
        p.bottomMargin = ui.px(10);
        to.addView(bar, p);
    }

    private void tryOut(int egg) {
        Preview p = previews[EGGS].get(0);
        p.only = egg;
        p.refresh();
    }

    private void eggs(LinearLayout left, LinearLayout right) {
        final boolean inner = eggsInner;
        LinearLayout turns = ui.card(left, null);
        toggle(EGGS, turns, "Show Easter eggs", null, Prefs.key("eggs", inner), Prefs.eggs(prefs, inner));
        ui.choice(turns, "At the same time", new String[] {"1", "2", "3"}, new int[] {1, 2, 3}, Prefs.eggCount(prefs, inner), saver(EGGS, Prefs.key("eggCount", inner)));
        ui.choice(turns, "Each stays for", new String[] {"15 min", "30 min", "1 hour", "3 hours", "6 hours", "1 day"}, Prefs.CYCLES, Prefs.eggCycle(prefs, inner), saver(EGGS, Prefs.key("eggCycle", inner)));
        ui.choice(turns, "How often there is one", new String[] {"Rarely", "Sometimes", "Often", "Always"}, Prefs.OFTEN, Prefs.eggOften(prefs, inner), saver(EGGS, Prefs.key("eggOften", inner)));
        ui.note(turns, "The rest of the time the sky stays plain.");
        ui.choice(turns, "Order", new String[] {"Fixed", "Shuffled"}, new int[] {0, 1}, Prefs.eggShuffle(prefs, inner) ? 1 : 0, new Ui.Pick() {
            @Override public void picked(int v) {
                prefs.edit().putBoolean(Prefs.key("eggShuffle", inner), v == 1).apply();
                changed(EGGS);
            }
        });

        LinearLayout look = ui.card(left, "Size and visibility");
        ui.slide(look, "Size", 60, 200, 10, Prefs.eggSize(prefs, inner), PERCENT, trying(Prefs.key("eggSize", inner)));
        if (Prefs.theme(prefs, inner) == 3) ui.note(look, "In Pixel art, some only grow in whole steps, from 150%.");
        ui.slide(look, "Visibility", 15, 100, 5, Prefs.eggClear(prefs, inner), new Ui.Words() {
            @Override public String of(int v) { return v < 40 ? "Barely there" : v < 70 ? "Faint" : v <= 80 ? "Subtle" : "Clear"; }
        }, trying(Prefs.key("eggClear", inner)));
        ui.plain(look, "Reset timing, size and visibility", new View.OnClickListener() {
            @Override public void onClick(View v) {
                SharedPreferences.Editor e = prefs.edit();
                for (String name : new String[] {"eggCount", "eggCycle", "eggOften", "eggShuffle", "eggSize", "eggClear"}) e.remove(Prefs.key(name, inner));
                e.apply();
                fill(EGGS);
                changed(EGGS);
            }
        });

        LinearLayout list = ui.card(right, "Taking turns"), moments = ui.card(right, "At their own moment");
        ui.note(list, "Tap the eye to try one out in the preview.");
        ui.note(moments, "These go first whenever their time comes, however the timing is set.");
        for (Eggs.Kind k : Eggs.KINDS) if (k.inner == inner) egg(k.moment ? moments : list, k);
    }

    /** Saves the value and makes sure there is an Easter egg in the preview to see it on. */
    private Ui.Pick trying(final String key) {
        return new Ui.Pick() {
            @Override public void picked(int value) {
                Preview p = previews[EGGS].get(0);
                if (p.only == 0) p.only = eggsInner ? Eggs.STATION : Eggs.MORDOR;
                save(EGGS, key, value);
            }
        };
    }

    private void egg(LinearLayout to, final Eggs.Kind k) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View eye = new Eye(ui);
        eye.setContentDescription("Try out " + k.name);
        Ui.role(eye, "android.widget.Button");
        eye.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { tryOut(k.id); }
        });
        row.addView(eye, new LinearLayout.LayoutParams(ui.px(44), ui.px(48)));
        Toggle t = new Toggle(ui, k.name, k.when, Prefs.egg(prefs, k.id));
        t.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                prefs.edit().putBoolean("egg" + k.id, on).apply();
                changed(EGGS);
            }
        });
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        outdent(to, row);
    }

    private static final class Eye extends View {
        private final Ui ui;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Eye(Ui ui) {
            super(ui.context);
            this.ui = ui;
            setBackground(ui.touchable(ui.card, ui.primary, ui.px(22), 0));
        }

        @Override protected void onDraw(Canvas c) {
            float u = ui.px(1), x = getWidth() / 2f, y = getHeight() / 2f;
            paint.setColor(ui.primary);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.7f * u);
            paint.setStrokeJoin(Paint.Join.ROUND);
            c.drawPath(Eggs.at("M-10 0 Q-5 -6.5 0 -6.5 Q5 -6.5 10 0 Q5 6.5 0 6.5 Q-5 6.5 -10 0 Z", x, y, u, u), paint);
            c.drawCircle(x, y, 2.8f * u, paint);
        }
    }

    // ---- General

    private void general(LinearLayout left, LinearLayout right) {
        LinearLayout place = ui.card(left, "Place and weather");
        status = ui.words(" ", 14, ui.text, false);
        status.setLineSpacing(0, 1.2f);
        place.addView(status, Ui.wide());
        search = new PlaceSearch(ui, this, new PlaceSearch.Chosen() {
            @Override public void chosen(Places.Place p) {
                Prefs.move(prefs, p.lat, p.lon, p.full(), p.zone);
                moved();
            }
        });
        place.addView(search, Ui.wide());
        ui.button(place, "Use my phone\u2019s location", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (allowed()) locate(true); else requestPermissions(new String[] {Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
            }
        });
        ui.button(place, "Refresh the weather", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                status.setText("Asking for new weather\u2026");
                loadWeather();
            }
        });

        LinearLayout units = ui.card(left, "Units");
        ui.choice(units, "Temperature", new String[] {"\u00B0C", "\u00B0F"}, new int[] {0, 1}, Prefs.fahrenheit(prefs) ? 1 : 0, new Ui.Pick() {
            @Override public void picked(int f) {
                prefs.edit().putBoolean("fahrenheit", f == 1).apply();
                everywhere();
            }
        });
        ui.choice(units, "Clock", new String[] {"Same as phone", "12 hour", "24 hour"}, new int[] {0, 12, 24}, prefs.getInt("hours", 0), new Ui.Pick() {
            @Override public void picked(int hours) {
                prefs.edit().putInt("hours", hours).apply();
                everywhere();
            }
        });

        final LinearLayout tap = ui.card(right, "When you tap the widget");
        String app = "An app\u2026", chosen = prefs.getString("tapPackage", null);
        if (chosen != null) try {
            app = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(chosen, 0)) + "\u2026";
        } catch (PackageManager.NameNotFoundException e) {
            app = "An app\u2026"; // it was removed from the phone
        }
        ui.choice(tap, null, new String[] {"Open Horizon", "Open the weather app", app, "Refresh the weather", "Nothing"},
                new int[] {Prefs.TAP_HORIZON, Prefs.TAP_WEATHER, Prefs.TAP_APP, Prefs.TAP_REFRESH, Prefs.TAP_NOTHING}, Prefs.tap(prefs), new Ui.Pick() {
            @Override public void picked(int what) {
                if (what == Prefs.TAP_APP || what == Prefs.TAP_WEATHER && HorizonWidget.weatherApp(SetupActivity.this) == null) chooseApp();
                else save(GENERAL, "tap", what);
            }
        });
        toggle(GENERAL, tap, "Double tap for the next Easter egg", "Shuffles through the ones that are on for that screen. A single tap waits a moment to see if a second one follows.", "twice", Prefs.twice(prefs));

        LinearLayout about = ui.card(right, "About");
        ui.note(about, "Horizon " + version() + "\nWeather data by Open-Meteo.com (CC BY 4.0). Your location is rounded to about 1 km before it is sent there. What you type in the place search is sent there too. Place names from GeoNames (CC BY 4.0).");
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(e); // this app is installed
        }
    }

    private void everywhere() {
        fillHeads();
        for (int i = 0; i <= EGGS; i++) changed(i);
    }

    /** The time beside the slider is written in the chosen clock. */
    private void fillHeads() { for (int i = 0; i <= EGGS; i++) fill(i); }

    /** Lists the phone's apps to pick one from. Leaving the list keeps what was set. */
    private void chooseApp() {
        final PackageManager apps = getPackageManager();
        Map<String, String> found = new LinkedHashMap<String, String>();
        for (ResolveInfo r : apps.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0))
            if (!r.activityInfo.packageName.equals(getPackageName())) found.put(r.activityInfo.packageName, r.loadLabel(apps).toString());
        final List<Map.Entry<String, String>> list = new ArrayList<Map.Entry<String, String>>(found.entrySet());
        Collections.sort(list, new Comparator<Map.Entry<String, String>>() {
            @Override public int compare(Map.Entry<String, String> a, Map.Entry<String, String> b) { return a.getValue().compareToIgnoreCase(b.getValue()); }
        });
        String[] names = new String[list.size()];
        for (int i = 0; i < names.length; i++) names[i] = list.get(i).getValue();
        new AlertDialog.Builder(this).setTitle("Open which app?").setItems(names, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int i) {
                prefs.edit().putString("tapPackage", list.get(i).getKey()).putInt("tap", Prefs.TAP_APP).apply();
                changed(GENERAL);
            }
        }).setNegativeButton("Cancel", null).setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) {
                fill(GENERAL);
                show();
            }
        }).show();
    }

    // ---- Patch notes

    private void notes(LinearLayout to) {
        String mine = version();
        for (String[] n : Notes.ALL) {
            LinearLayout card = ui.card(to, null);
            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView number = ui.words(n[0], 24, ui.primary, true);
            number.setContentDescription("Version " + n[0]);
            number.setAccessibilityHeading(true);
            top.addView(number, new LinearLayout.LayoutParams(0, -2, 1));
            if (n[0].equals(mine)) {
                TextView here = ui.words("Installed", 12, ui.onContainer, true);
                here.setPadding(ui.px(10), ui.px(4), ui.px(10), ui.px(4));
                here.setBackground(Ui.round(ui.container, ui.px(12)));
                top.addView(here);
            }
            card.addView(top, Ui.wide());
            card.addView(ui.words(n[2], 16, ui.text, true));
            ui.note(card, n[1]);
            for (int i = 3; i < n.length; i++) {
                SpannableString s = new SpannableString(n[i]);
                s.setSpan(new BulletSpan(ui.px(10), ui.primary, ui.px(2.5f)), 0, s.length(), 0);
                TextView t = ui.words(s, 14, ui.text, false);
                t.setLineSpacing(0, 1.12f);
                t.setPadding(0, ui.px(5), 0, ui.px(3));
                card.addView(t, Ui.wide());
            }
        }
    }

    // ---- Place and weather

    @Override protected void onResume() {
        super.onResume();
        show();
        if (Prefs.place(prefs) == null && allowed()) locate(false); else loadWeather();
    }

    @Override protected void onPause() {
        super.onPause();
        later.removeCallbacks(redraw);
        redraw.run(); // nothing set in the last moment is lost
    }

    private boolean allowed() { return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED; }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        if (allowed()) locate(true);
    }

    /** The app now is about another place: its clock, sky and weather. */
    private void moved() {
        fillHeads();
        show();
        loadWeather();
    }

    /** Asks the phone where it is. A place that was typed in only gives way when that was wished for. */
    private void locate(final boolean wished) {
        LocationManager manager = getSystemService(LocationManager.class);
        String provider = manager.isProviderEnabled(LocationManager.FUSED_PROVIDER) ? LocationManager.FUSED_PROVIDER : LocationManager.NETWORK_PROVIDER;
        if (!manager.isProviderEnabled(provider)) {
            if (wished) status.setText("Location is switched off on your phone.");
            else loadWeather();
            return;
        }
        manager.getCurrentLocation(provider, null, getMainExecutor(), new Consumer<Location>() {
            @Override public void accept(Location l) {
                if (isDestroyed()) return;
                if (l == null && wished) {
                    status.setText("Your phone couldn\u2019t tell where it is. Try again in a moment.");
                    return;
                }
                boolean typed = Prefs.place(prefs) != null;
                if (l != null && (wished || !typed)) Prefs.move(prefs, l.getLatitude(), l.getLongitude(), null, null);
                if (l != null && wished && typed) moved(); else loadWeather();
            }
        });
    }

    private void loadWeather() {
        new Thread() {
            @Override public void run() {
                try {
                    Weather.refresh(getApplicationContext());
                } catch (Exception e) {
                    android.util.Log.w("Horizon", "No new weather", e); // status keeps showing the age of the last one
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() { show(); }
                });
            }
        }.start();
    }

    private void show() {
        long now = System.currentTimeMillis();
        Weather live = Weather.saved(this, now);
        String named = Prefs.place(prefs), place = named != null ? named + (Prefs.zone(prefs).getOffset(now) == java.util.TimeZone.getDefault().getOffset(now) ? "" : "\nTimes are the local time there.") : prefs.getBoolean("located", false)
                ? String.format(Locale.US, "Your location (%.2f, %.2f)", Prefs.lat(prefs), Prefs.lon(prefs)) : "London (default)";
        String sky = live == null ? "No recent weather yet" : live.words() + ", " + Prefs.degrees(prefs, live.temp) + ", "
                + DateUtils.getRelativeTimeSpanString(prefs.getLong("weatherTime", 0), now, DateUtils.MINUTE_IN_MILLIS);
        status.setText(place + "\n" + sky);
        header.show(now, Prefs.lat(prefs), Prefs.lon(prefs), live);
        for (int i = 0; i <= EGGS; i++) for (Preview p : previews[i]) if (p.theme < 0) p.refresh();
        later.removeCallbacks(redraw);
        later.postDelayed(redraw, 350);
    }
}
