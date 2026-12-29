package ua.svitlo.widget;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;

/** Екран застосунку: сторінка з assets, дані їй дає клас Bridge. */
public class MainActivity extends Activity {
    private WebView web;
    private boolean shown = false;

    @SuppressLint("SetJavaScriptEnabled") // лише власна сторінка з assets
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.page));
        web.getSettings().setJavaScriptEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, request.getUrl()));
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(MainActivity.this, request.getUrl().toString(), Toast.LENGTH_LONG).show();
                }
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Svitlo");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        if (shown) call("opened()"); // перше завантаження сторінка робить сама
        shown = true;
    }

    @Override
    protected void onPause() {
        web.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    private void call(String js) {
        web.evaluateJavascript("if(window.opened)window." + js, null);
    }

    private final class Bridge {
        @JavascriptInterface
        public String state() throws JSONException {
            SharedPreferences p = Store.prefs(MainActivity.this);
            String q = Store.queue(MainActivity.this);
            return new JSONObject()
                    .put("queue", q)
                    .put("queues", new JSONArray(Arrays.asList(Store.QUEUES)))
                    .put("days", p.getString("d" + q, ""))
                    .put("notice", p.getString("notice", ""))
                    .put("update", p.getString("update", ""))
                    .put("at", p.getLong("at", 0))
                    .put("night", (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)
                    .toString();
        }

        @JavascriptInterface
        public void pick(String queue) {
            if (!Arrays.asList(Store.QUEUES).contains(queue)) return;
            Store.prefs(MainActivity.this).edit().putString("queue", queue).apply();
            SvitloWidget.paint(getApplicationContext());
        }

        @JavascriptInterface
        public void load() {
            new Thread(() -> {
                boolean ok = true;
                try {
                    Store.load(getApplicationContext());
                } catch (Exception e) {
                    ok = false;
                }
                boolean done = ok;
                SvitloWidget.paint(getApplicationContext());
                runOnUiThread(() -> {
                    if (!isDestroyed()) call("loaded(" + done + ")");
                });
            }).start();
        }

        @JavascriptInterface
        public void add() {
            runOnUiThread(() -> {
                AppWidgetManager m = getSystemService(AppWidgetManager.class);
                if (!m.isRequestPinAppWidgetSupported() || !m.requestPinAppWidget(new ComponentName(MainActivity.this, SvitloWidget.class), null, null))
                    Toast.makeText(MainActivity.this, R.string.add_by_hand, Toast.LENGTH_LONG).show();
            });
        }
    }
}
