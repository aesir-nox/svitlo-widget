package ua.svitlo.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Arrays;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        Spinner queue = findViewById(R.id.queue);
        ArrayAdapter<String> names = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, Store.QUEUES);
        names.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        queue.setAdapter(names);
        queue.setSelection(Arrays.asList(Store.QUEUES).indexOf(Store.queue(this)));
        queue.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int i, long id) {
                Store.prefs(MainActivity.this).edit().putString("queue", Store.QUEUES[i]).apply();
                show(null);
                SvitloWidget.paint(MainActivity.this);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        findViewById(R.id.refresh).setOnClickListener(v -> load());
        findViewById(R.id.add).setOnClickListener(v -> {
            AppWidgetManager m = getSystemService(AppWidgetManager.class);
            if (!m.isRequestPinAppWidgetSupported() || !m.requestPinAppWidget(new ComponentName(this, SvitloWidget.class), null, null))
                Toast.makeText(this, R.string.add_by_hand, Toast.LENGTH_LONG).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        show("Оновлюю…");
        new Thread(() -> {
            String error = null;
            try {
                Store.load(getApplicationContext());
            } catch (Exception e) {
                error = "Не вдалося оновити, перевір інтернет. Показую збережене.";
            }
            String said = error;
            SvitloWidget.paint(getApplicationContext());
            runOnUiThread(() -> {
                if (!isDestroyed()) show(said);
            });
        }).start();
    }

    private void show(String status) {
        Schedule s = Store.schedule(this);
        FrameLayout preview = findViewById(R.id.preview);
        preview.removeAllViews();
        View ring = SvitloWidget.views(this, s, false).apply(this, preview);
        ring.setOnClickListener(null);
        ring.setClickable(false);
        preview.addView(ring);
        ((TextView) findViewById(R.id.outages)).setText(s.outages(8));
        long at = Store.prefs(this).getLong("at", 0);
        ((TextView) findViewById(R.id.status)).setText(status != null ? status : at == 0 ? "" :
                "Оновлено о " + DateUtils.formatDateTime(this, at, DateUtils.FORMAT_SHOW_TIME));
    }
}
