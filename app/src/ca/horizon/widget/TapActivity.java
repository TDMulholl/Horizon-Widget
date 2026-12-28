package ca.horizon.widget;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;

/**
 * Invisible. A widget only learns of single taps, so this waits a moment after the first: a second one brings up the next Easter egg, else the chosen
 * app opens. An activity may open another app; something in the background may not.
 */
public class TapActivity extends Activity {
    static final int WAIT = 280; // ms

    private final Handler clock = new Handler(Looper.getMainLooper());
    private final Runnable once = new Runnable() {
        @Override public void run() {
            Intent open = HorizonWidget.opens(TapActivity.this);
            try {
                startActivity(open);
            } catch (android.content.ActivityNotFoundException | SecurityException e) {
                startActivity(new Intent(TapActivity.this, SetupActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
            leave();
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) leave(); else clock.postDelayed(once, WAIT);
    }

    /** The second tap, if it still reached the home screen. */
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        twice(intent);
    }

    /** The second tap, if this is already in front. */
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) twice(getIntent());
        return true;
    }

    private void twice(Intent tap) {
        if (isFinishing()) return;
        sendBroadcast(new Intent(this, HorizonWidget.class).setAction(HorizonWidget.NEXT).putExtra("inner", tap.getBooleanExtra("inner", false)).addFlags(Intent.FLAG_RECEIVER_FOREGROUND));
        leave();
    }

    private void leave() {
        clock.removeCallbacks(once);
        finish();
        overridePendingTransition(0, 0);
    }

    @Override protected void onStop() {
        super.onStop();
        if (!isFinishing()) leave(); // the screen went off, or something else came in front
    }
}
