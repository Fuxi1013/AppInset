package com.fuxi.signed;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Map;

/** Copies the prefs to /data/local/tmp so hooked apps can read them (root). */
public final class ConfigSync {

    private ConfigSync() {
    }

    public static void sync(Context ctx, SharedPreferences sp) {
        try {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
                sb.append(e.getKey()).append('=').append(String.valueOf(e.getValue())).append('\n');
            }
            File f = new File(ctx.getCacheDir(), "insets.txt");
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(sb.toString().getBytes("UTF-8"));
            fos.close();
            String cmd = "cp " + f.getAbsolutePath() + " /data/local/tmp/cfxtouch_insets.txt"
                    + "; chmod 644 /data/local/tmp/cfxtouch_insets.txt"
                    + "; chcon u:object_r:app_data_file:s0 /data/local/tmp/cfxtouch_insets.txt";
            Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
            p.waitFor();
        } catch (Throwable ignored) {
        }
    }
}
