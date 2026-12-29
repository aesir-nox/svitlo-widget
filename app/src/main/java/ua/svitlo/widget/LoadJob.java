package ua.svitlo.widget;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.util.Log;

/** Оновлює графік у фоні, коли є інтернет. */
public class LoadJob extends JobService {
    private static final int NOW = 1, EVERY = 2;

    static void now(Context c) {
        c.getSystemService(JobScheduler.class).schedule(job(c, NOW).build());
    }

    static void every(Context c) {
        JobScheduler jobs = c.getSystemService(JobScheduler.class);
        if (jobs.getPendingJob(EVERY) == null) jobs.schedule(job(c, EVERY).setPeriodic(30 * 60_000L).setPersisted(true).build());
    }

    static void stop(Context c) {
        c.getSystemService(JobScheduler.class).cancelAll();
    }

    private static JobInfo.Builder job(Context c, int id) {
        return new JobInfo.Builder(id, new ComponentName(c, LoadJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            boolean again = false;
            try {
                Store.load(this);
            } catch (Exception e) {
                Log.w("Svitlo", "load", e);
                again = true;
            }
            SvitloWidget.paint(this);
            jobFinished(params, again);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
