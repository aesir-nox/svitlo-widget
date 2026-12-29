package ua.svitlo.widget;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.TreeSet;

/** Вибрана черга і збережений графік усіх черг. */
final class Store {
    static final String[] QUEUES = {"1.1", "1.2", "2.1", "2.2", "3.1", "3.2", "4.1", "4.2", "5.1", "5.2", "6.1", "6.2"};
    private static final String SOURCE = "https://raw.githubusercontent.com/uapowerguardkit/outage-data-ua/main/data/poltava.json";

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("svitlo", Context.MODE_PRIVATE);
    }

    static String queue(Context c) {
        return prefs(c).getString("queue", "4.2");
    }

    static Schedule schedule(Context c) {
        return new Schedule(prefs(c).getString("d" + queue(c), ""), System.currentTimeMillis());
    }

    /** Тягне графік з мережі. Викликати не з головного потоку. */
    static void load(Context c) throws Exception {
        HttpURLConnection http = (HttpURLConnection) new URL(SOURCE).openConnection();
        http.setConnectTimeout(15_000);
        http.setReadTimeout(15_000);
        String text;
        try {
            if (http.getResponseCode() != 200) throw new IOException("HTTP " + http.getResponseCode());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = http.getInputStream()) {
                byte[] part = new byte[8192];
                for (int n; (n = in.read(part)) > 0; ) out.write(part, 0, n);
            }
            text = new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            http.disconnect();
        }
        JSONObject all = new JSONObject(text), fact = all.getJSONObject("fact"), data = fact.getJSONObject("data"), attention = all.optJSONObject("attention");
        TreeSet<Long> days = new TreeSet<>();
        for (Iterator<String> it = data.keys(); it.hasNext(); ) days.add(Long.parseLong(it.next()));
        if (days.isEmpty()) throw new IOException("порожній графік");
        SharedPreferences.Editor save = prefs(c).edit();
        for (String q : QUEUES) {
            StringBuilder packed = new StringBuilder();
            for (long day : days) {
                JSONObject hours = data.getJSONObject(String.valueOf(day)).optJSONObject("GPV" + q);
                if (hours == null) continue;
                packed.append(day).append('=');
                for (int h = 1; h <= 24; h++) packed.append(Schedule.half(hours.optString(String.valueOf(h))));
                packed.append(';');
            }
            save.putString("d" + q, packed.toString());
        }
        save.putString("notice", attention == null || attention.isNull("text") ? "" : attention.optString("text"));
        save.putString("update", fact.optString("update"));
        save.putLong("at", System.currentTimeMillis()).apply();
    }
}
