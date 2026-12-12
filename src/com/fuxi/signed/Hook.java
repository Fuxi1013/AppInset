package com.fuxi.signed;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.HashMap;
import java.util.Map;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** Applies the per-package insets configured in the module UI. */
public class Hook implements IXposedHookLoadPackage {

    private static final String CFG = "/data/local/tmp/cfxtouch_insets.txt";
    private static long cfgMod = -1;
    private static final Map<String, int[]> cfg = new HashMap<String, int[]>();
    private static final Map<String, int[]> cache = new HashMap<String, int[]>();

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        try {
            XposedHelpers.findAndHookMethod("android.app.Activity", lp.classLoader,
                    "onResume", new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            try {
                                apply((Activity) param.thisObject);
                            } catch (Throwable ignored) {
                            }
                        }
                    });
        } catch (Throwable ignored) {
        }
    }

    private static void apply(Activity a) {
        String pkg = a.getPackageName();
        if ("com.fuxi.signed".equals(pkg)) {
            return;
        }
        int[] ins = get(pkg);
        if (ins == null || (ins[0] | ins[1] | ins[2] | ins[3]) == 0) {
            return;
        }
        View content = a.findViewById(android.R.id.content);
        if (content == null) {
            return;
        }
        content.setPadding(ins[0], ins[1], ins[2], ins[3]);
        ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
        for (int i = 0; i < decor.getChildCount(); i++) {
            if (decor.getChildAt(i) instanceof BarView) {
                return;
            }
        }
        BarView v = new BarView(a, ins[0], ins[1], ins[2], ins[3]);
        v.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        decor.addView(v);
        XposedBridge.log("AppInset: bars " + ins[0] + "," + ins[1] + "," + ins[2] + "," + ins[3]
                + " on " + pkg);
    }

    private static int[] get(String pkg) {
        int[] c = cache.get(pkg);
        if (c != null) {
            return c;
        }
        load();
        int[] v = cfg.get(pkg);
        if (v != null) {
            cache.put(pkg, v);
            return v;
        }
        return null;
    }

    private static void load() {
        try {
            File f = new File(CFG);
            if (!f.exists()) {
                return;
            }
            long m = f.lastModified();
            if (m == cfgMod) {
                return;
            }
            BufferedReader r = new BufferedReader(new FileReader(f));
            String line;
            while ((line = r.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String k = line.substring(0, eq).trim();
                String val = line.substring(eq + 1).trim();
                String[] p = val.split(",");
                if (p.length == 4) {
                    try {
                        cfg.put(k, new int[]{Integer.parseInt(p[0].trim()),
                                Integer.parseInt(p[1].trim()),
                                Integer.parseInt(p[2].trim()),
                                Integer.parseInt(p[3].trim())});
                    } catch (Throwable ignored) {
                    }
                }
            }
            r.close();
            cfgMod = m;
            XposedBridge.log("AppInset: cfg loaded " + cfg.size());
        } catch (Throwable t) {
            XposedBridge.log("AppInset: cfg read failed " + t);
        }
    }

    static class BarView extends View {
        final int l, t, r, b;
        final Paint p = new Paint();

        BarView(Context c, int l, int t, int r, int b) {
            super(c);
            this.l = l;
            this.t = t;
            this.r = r;
            this.b = b;
            p.setColor(Color.BLACK);
            setClickable(false);
            setFocusable(false);
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (t > 0) c.drawRect(0, 0, w, t, p);
            if (b > 0) c.drawRect(0, h - b, w, h, p);
            if (l > 0) c.drawRect(0, t, l, h - b, p);
            if (r > 0) c.drawRect(w - r, t, w, h - b, p);
        }
    }
}

