package ua.svitlo.widget;

import java.util.ArrayList;
import java.util.List;

/** Графік однієї черги. Рядок "секунди=48 знаків;..." : 1 є світло, 0 нема, m можливо вимкнуть. */
final class Schedule {
    static final long HALF = 1_800_000L, DAY = 86_400_000L;

    static final class Span {
        final long a;
        long b;
        final char c;

        Span(long a, long b, char c) {
            this.a = a;
            this.b = b;
            this.c = c;
        }
    }

    final long now;
    final List<Span> all = new ArrayList<>();
    final List<Span> today = new ArrayList<>();
    /** Північ сьогоднішнього дня за Києвом, 0 коли графіка нема. */
    long base = 0;
    Span cur = null;

    Schedule(String packed, long now) {
        this.now = now;
        for (String part : packed.split(";")) {
            int eq = part.indexOf('=');
            if (eq < 1 || part.length() != eq + 49) continue;
            long t = Long.parseLong(part.substring(0, eq)) * 1000;
            if (t <= now && now < t + DAY) base = t;
            for (int i = 0; i < 48; i++) {
                char c = part.charAt(eq + 1 + i);
                long a = t + i * HALF;
                Span last = all.isEmpty() ? null : all.get(all.size() - 1);
                if (last != null && last.c == c && last.b == a) last.b = a + HALF;
                else all.add(new Span(a, a + HALF, c));
            }
        }
        if (base == 0) return;
        for (Span s : all) {
            if (s.a <= now && now < s.b) cur = s;
            if (s.b > base && s.a < base + DAY) today.add(new Span(Math.max(s.a, base), Math.min(s.b, base + DAY), s.c));
        }
    }

    static String half(String v) {
        switch (v) {
            case "yes": return "11";
            case "no": return "00";
            case "first": return "01";
            case "second": return "10";
            case "mfirst": return "m1";
            case "msecond": return "1m";
            default: return "mm";
        }
    }

    /** Після поточного проміжку вже нічого не відомо. */
    boolean open() {
        return cur != null && cur.b == all.get(all.size() - 1).b;
    }

    String word() {
        return cur == null ? "Графіка нема" : cur.c == '1' ? "Світло є" : cur.c == '0' ? "Світла нема" : "Може не бути";
    }

    String until() {
        return cur == null ? "чекаю дані" : (open() ? "мінімум до " : "до ") + clock(cur.b);
    }

    String clock(long ms) {
        long m = (ms - base) / 60_000;
        if (m > 1440) m -= 1440;
        return two(m / 60) + ":" + two(m % 60);
    }

    /** Найближчі відключення, по одному в рядку. */
    String outages(int max) {
        if (cur == null) return "Графік ще не прийшов";
        StringBuilder out = new StringBuilder();
        int n = 0;
        for (Span s : all) {
            if (s.c == '1' || s.b <= now || n == max) continue;
            boolean later = s.a >= base + DAY;
            if (n++ > 0) out.append('\n');
            out.append(later ? "завтра " : "").append(later && s.a == base + DAY ? "00:00" : clock(s.a)).append('–').append(clock(s.b));
            if (s.c == 'm') out.append(" можливо");
            else if (s.a <= now) out.append(" зараз");
        }
        return n == 0 ? "Відключень нема" : out.toString();
    }

    private static String two(long n) {
        return (n < 10 ? "0" : "") + n;
    }
}
