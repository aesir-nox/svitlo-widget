package ua.svitlo.widget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;

/** Коло на 24 години: північ угорі, далі за годинниковою стрілкою. */
final class Ring {
    static Bitmap draw(Schedule s, boolean night) {
        int size = 480;
        float w = 36, r = (size - w) / 2, c = size / 2f;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        RectF box = new RectF(w / 2, w / 2, size - w / 2, size - w / 2);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        if (s.today.isEmpty()) {
            p.setColor(night ? 0x33FFFFFF : 0x22000000);
            canvas.drawOval(box, p);
            return bitmap;
        }
        float gap = (float) Math.toDegrees(4 / r), cap = (float) Math.toDegrees(w / 2 / r) + gap;
        for (Schedule.Span x : s.today) {
            float a = angle(s, x.a), sweep = angle(s, x.b) - a;
            boolean flat = sweep < 2 * cap + 1; // пів години закороткі для круглих кінців
            float pad = flat ? gap : cap;
            p.setStrokeCap(flat ? Paint.Cap.BUTT : Paint.Cap.ROUND);
            p.setColor(x.c == '1' ? (night ? 0xFF78C298 : 0xFF63BA87) : x.c == '0' ? (night ? 0xFF6478AD : 0xFF5A6C9B) : 0xFF9C978A);
            p.setAlpha(x.b <= s.now ? 115 : 255);
            canvas.drawArc(box, a + pad, sweep - 2 * pad, false, p);
        }
        double at = Math.toRadians(angle(s, s.now));
        float dx = (float) Math.cos(at), dy = (float) Math.sin(at), in = r - w / 2, out = r + w / 2;
        p.setAlpha(255);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeWidth(26);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        canvas.drawLine(c + dx * (in - 2), c + dy * (in - 2), c + dx * (out + 2), c + dy * (out + 2), p);
        p.setXfermode(null);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(10);
        p.setColor(night ? 0xFFE3E7E5 : 0xFF313836);
        canvas.drawLine(c + dx * (in + 5), c + dy * (in + 5), c + dx * (out - 5), c + dy * (out - 5), p);
        return bitmap;
    }

    private static float angle(Schedule s, long ms) {
        return (ms - s.base) * 360f / Schedule.DAY - 90;
    }
}
