package ua.nika.playstream;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Журнал роботи Ніки Плей Мьюзік (налаштування — «Журнал»). */
final class Journal {
    /** Обмеження розміру (КБ) вибирається в налаштуваннях; за замовчуванням 3 МБ. Обрізаємо до двох третин. */
    static int maxKb(Context c) {
        try {
            return c.getSharedPreferences(Cfg.PREFS, Context.MODE_PRIVATE).getInt("journal_max_kb", 3072);
        } catch (Exception e) {
            return 3072;
        }
    }

    static long size(Context c) {
        return file(c).length();
    }

    /** Версія 10: розмір журналу читабельно: байти, КБ або МБ (раніше в МБ з двома знаками завжди виходив 0). */
    static String sizeText(Context c) {
        long b = size(c);
        if (b < 1024) return b + " " + L.t("Б");
        if (b < 1024 * 1024) return (b / 1024) + " " + L.t("КБ");
        return String.format(java.util.Locale.US, "%.1f", b / 1048576.0) + " " + L.t("МБ");
    }

    /** Останні chars символів журналу (для копіювання в буфер: буфер не тримає великого тексту). */
    static String tail(Context c, int chars) {
        String all = read(c);
        return all.length() <= chars ? all : all.substring(all.length() - chars);
    }

    private Journal() { }

    private static File file(Context c) {
        return new File(c.getFilesDir(), "journal.txt");
    }

    static boolean isOn(Context c) {
        try {
            return c.getSharedPreferences(Cfg.PREFS, Context.MODE_PRIVATE).getBoolean("journal", true);
        } catch (Exception e) {
            return true;
        }
    }

    static synchronized void add(Context c, String line) {
        if (!isOn(c)) return;
        try {
            String stamp = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
            byte[] add = (stamp + " " + line + "\n").getBytes(StandardCharsets.UTF_8);
            File f = file(c);
            long max = maxKb(c) * 1024L;
            if (f.length() > max) {
                String all = read(c);
                int from = Math.max(0, all.length() - (int) (max / 3 * 2 / 2));
                try (FileOutputStream o = new FileOutputStream(f, false)) {
                    o.write(all.substring(from).getBytes(StandardCharsets.UTF_8));
                }
            }
            try (FileOutputStream o = new FileOutputStream(f, true)) {
                o.write(add);
            }
        } catch (Exception ignored) { }
    }

    static synchronized String read(Context c) {
        File f = file(c);
        if (!f.exists()) return "";
        try (FileInputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    static synchronized void clear(Context c) {
        file(c).delete();
    }
}
