package ca.horizon.widget;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.util.Log;

public class WeatherJob extends JobService {
    @Override public boolean onStartJob(final JobParameters params) {
        new Thread() {
            @Override public void run() {
                try {
                    Weather.refresh(WeatherJob.this);
                    HorizonWidget.refresh(WeatherJob.this);
                } catch (Exception e) {
                    Log.w("Horizon", "No new weather", e); // the next 15-minute redraw asks again
                }
                jobFinished(params, false);
            }
        }.start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) { return false; }
}
