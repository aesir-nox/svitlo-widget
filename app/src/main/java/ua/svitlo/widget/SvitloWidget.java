package ua.svitlo.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;

public class SvitloWidget extends AppWidgetProvider {
    private static final String TICK = "ua.svitlo.widget.TICK";

    @Override
    public void onReceive(Context c, Intent intent) {
        if (TICK.equals(intent.getAction())) paint(c);
        else super.onReceive(c, intent);
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        paint(c);
        LoadJob.now(c);
        LoadJob.every(c);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle options) {
        paint(c);
    }

    @Override
    public void onDisabled(Context c) {
        c.getSystemService(AlarmManager.class).cancel(tick(c));
        LoadJob.stop(c);
    }

    /** Малює всі віджети і ставить наступне перемальовування. */
    static void paint(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, SvitloWidget.class));
        if (ids.length == 0) return;
        Schedule s = Store.schedule(c);
        for (int id : ids) {
            Bundle o = m.getAppWidgetOptions(id);
            int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            m.updateAppWidget(id, views(c, s, w >= 240 && w > h));
        }
        // Раз на 15 хвилин рухається риска, а в момент зміни міняється стан. Телефон для цього не будимо.
        long next = s.now + 15 * 60_000L;
        if (s.cur != null) next = Math.min(next, s.cur.b + 1000);
        c.getSystemService(AlarmManager.class).set(AlarmManager.RTC, next, tick(c));
    }

    static RemoteViews views(Context c, Schedule s, boolean wide) {
        RemoteViews v = new RemoteViews(c.getPackageName(), wide ? R.layout.widget_wide : R.layout.widget_small);
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        v.setImageViewBitmap(R.id.ring, Ring.draw(s, night));
        v.setContentDescription(R.id.ring, s.word() + " " + s.until());
        v.setTextViewText(R.id.word, s.word());
        v.setTextViewText(R.id.until, s.until());
        v.setViewVisibility(R.id.left, s.cur == null ? View.GONE : View.VISIBLE);
        if (s.cur != null) {
            v.setChronometer(R.id.left, SystemClock.elapsedRealtime() + s.cur.b - s.now, null, true);
            v.setChronometerCountDown(R.id.left, true);
        }
        if (wide) {
            v.setTextViewText(R.id.title, "Без світла, " + Store.queue(c));
            v.setTextViewText(R.id.list, s.outages(4));
        }
        v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return v;
    }

    private static PendingIntent tick(Context c) {
        return PendingIntent.getBroadcast(c, 0, new Intent(c, SvitloWidget.class).setAction(TICK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
