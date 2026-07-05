package com.gazlaws.codeboard;

import android.content.Context;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * App-wide diagnostic log for troubleshooting ANY feature, not just AI reword. Any part of the app
 * can call DebugLog.log(tag, message). Lines are appended to a private file (kept out of the
 * settings Backup export, unlike SharedPreferences) and shown by the "Debug log" item in the
 * Diagnostics settings section. The file is trimmed back to the most recent MAX_LINES whenever it
 * grows past a byte cap, so it can never grow without bound. Every line is also mirrored to logcat.
 */
public final class DebugLog {

    private static final String FILE_NAME = "debug_log.txt";
    private static final int MAX_LINES = 1000;
    private static final long TRIM_AT_BYTES = 250000L; // ~1.5k typical lines, then trim to MAX_LINES
    private static final Object LOCK = new Object();
    private static Context appContext;

    private DebugLog() {
        // static-only
    }

    /** Remembers the application context so later static log() calls can reach private storage. */
    public static void init(Context context) {
        if (appContext == null && context != null) {
            appContext = context.getApplicationContext();
        }
    }

    /** Appends one timestamped line (also mirrored to logcat). Safe to call from any thread. */
    public static void log(String tag, String message) {
        String stamp = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(new Date());
        String line = stamp + "  " + (tag == null || tag.isEmpty() ? "" : "[" + tag + "] ")
                + (message == null ? "" : message);
        Log.d("CodeBoardLog", line);
        Context c = appContext;
        if (c == null) {
            return;
        }
        synchronized (LOCK) {
            try {
                FileOutputStream fos = c.openFileOutput(FILE_NAME, Context.MODE_APPEND);
                fos.write((line + "\n").getBytes(StandardCharsets.UTF_8));
                fos.close();
                if (new File(c.getFilesDir(), FILE_NAME).length() > TRIM_AT_BYTES) {
                    trim(c);
                }
            } catch (Exception ignored) {
            }
        }
    }

    /** All stored log lines, oldest first (empty if nothing logged yet). */
    public static List<String> getLines(Context context) {
        init(context);
        ArrayList<String> lines = new ArrayList<>();
        Context c = appContext;
        if (c == null) {
            return lines;
        }
        synchronized (LOCK) {
            File f = new File(c.getFilesDir(), FILE_NAME);
            if (!f.exists()) {
                return lines;
            }
            try {
                BufferedReader r = new BufferedReader(new FileReader(f));
                String l;
                while ((l = r.readLine()) != null) {
                    lines.add(l);
                }
                r.close();
            } catch (Exception ignored) {
            }
        }
        return lines;
    }

    /** Wipes the log (the Clear button in the Debug log dialog). */
    public static void clear(Context context) {
        init(context);
        Context c = appContext;
        if (c != null) {
            synchronized (LOCK) {
                try {
                    c.deleteFile(FILE_NAME);
                } catch (Exception ignored) {
                }
            }
        }
    }

    /** Reads the file and rewrites it keeping only the most recent MAX_LINES lines. */
    private static void trim(Context c) {
        List<String> all = new ArrayList<>();
        File f = new File(c.getFilesDir(), FILE_NAME);
        try {
            BufferedReader r = new BufferedReader(new FileReader(f));
            String l;
            while ((l = r.readLine()) != null) {
                all.add(l);
            }
            r.close();
        } catch (Exception e) {
            return;
        }
        if (all.size() <= MAX_LINES) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = all.size() - MAX_LINES; i < all.size(); i++) {
            sb.append(all.get(i)).append('\n');
        }
        try {
            FileOutputStream fos = c.openFileOutput(FILE_NAME, Context.MODE_PRIVATE); // overwrite
            fos.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            fos.close();
        } catch (Exception ignored) {
        }
    }
}
