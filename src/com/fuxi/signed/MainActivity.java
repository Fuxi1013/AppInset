package com.fuxi.signed;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** App list; tap an app to set its top/bottom/left/right black-bar insets (px). */
public class MainActivity extends Activity {

    private static final class Entry {
        String label;
        String pkg;
        Drawable icon;
    }

    private final List<Entry> all = new ArrayList<Entry>();
    private final List<Entry> shown = new ArrayList<Entry>();
    private SharedPreferences sp;
    private EntryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sp = getSharedPreferences("insets", MODE_PRIVATE);
        final SharedPreferences spf = sp;
        new Thread(new Runnable() {
            @Override
            public void run() {
                ConfigSync.sync(MainActivity.this, spf);
            }
        }, "cfg-sync").start();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(10, 10, 10, 10);

        EditText search = new EditText(this);
        search.setHint("搜索应用");
        search.setHintTextColor(Color.GRAY);
        search.setTextColor(Color.WHITE);
        search.setSingleLine(true);
        root.addView(search, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        ListView list = new ListView(this);
        list.setBackgroundColor(Color.BLACK);
        list.setDivider(null);
        root.addView(list, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        loadApps();
        shown.addAll(all);
        adapter = new EntryAdapter();
        list.setAdapter(adapter);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                filter(s.toString());
            }
        });

        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                if (pos >= 0 && pos < shown.size()) {
                    Entry e = shown.get(pos);
                    android.content.Intent i = new android.content.Intent(
                            MainActivity.this, EditActivity.class);
                    i.putExtra("pkg", e.pkg);
                    i.putExtra("label", e.label);
                    startActivity(i);
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        List<PackageInfo> pis = pm.getInstalledPackages(0);
        for (PackageInfo pi : pis) {
            if (pi.packageName.equals(getPackageName())) {
                continue;
            }
            if (pi.applicationInfo == null) {
                continue;
            }
            Entry e = new Entry();
            e.pkg = pi.packageName;
            try {
                e.label = pi.applicationInfo.loadLabel(pm).toString();
            } catch (Throwable t) {
                e.label = pi.packageName;
            }
            try {
                e.icon = pi.applicationInfo.loadIcon(pm);
            } catch (Throwable t) {
                e.icon = null;
            }
            all.add(e);
        }
        Collections.sort(all, new Comparator<Entry>() {
            @Override
            public int compare(Entry a, Entry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
    }

    private void filter(String q) {
        shown.clear();
        String s = q == null ? "" : q.trim().toLowerCase();
        for (Entry e : all) {
            if (s.length() == 0 || e.label.toLowerCase().contains(s) || e.pkg.contains(s)) {
                shown.add(e);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private String summary(String pkg) {
        String v = sp.getString(pkg, null);
        if (v == null) {
            return "无黑边";
        }
        try {
            String[] p = v.split(",");
            return "上" + p[1] + " 下" + p[3] + " 左" + p[0] + " 右" + p[2];
        } catch (Throwable t) {
            return "无黑边";
        }
    }

    private void showDialog(final Entry e) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(12, 4, 12, 4);

        String[] labels = {"上", "下", "左", "右"};
        int[] def = new int[]{0, 0, 0, 0};
        String v = sp.getString(e.pkg, null);
        if (v != null) {
            try {
                String[] p = v.split(",");
                def = new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[3]),
                        Integer.parseInt(p[0]), Integer.parseInt(p[2])};
            } catch (Throwable ignored) {
            }
        }

        final EditText[] f = new EditText[4];
        for (int row = 0; row < 2; row++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 2; col++) {
                final int idx = row * 2 + col;
                TextView t = new TextView(this);
                t.setText(labels[idx]);
                t.setTextColor(Color.WHITE);
                t.setTextSize(12);
                line.addView(t);
                EditText et = new EditText(this);
                et.setInputType(InputType.TYPE_CLASS_NUMBER);
                et.setText(String.valueOf(def[idx]));
                et.setTextColor(Color.WHITE);
                et.setTextSize(12);
                et.setSingleLine(true);
                line.addView(et, new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                f[idx] = et;
            }
            box.addView(line);
        }
        TextView note = new TextView(this);
        note.setText("单位：像素(px)，保存后重启目标应用生效");
        note.setTextColor(Color.GRAY);
        note.setTextSize(10);
        box.addView(note);

        new AlertDialog.Builder(this)
                .setTitle(e.label)
                .setView(box)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        int top = parseInt(f[0].getText().toString());
                        int bottom = parseInt(f[1].getText().toString());
                        int left = parseInt(f[2].getText().toString());
                        int right = parseInt(f[3].getText().toString());
                        sp.edit().putString(e.pkg, left + "," + top + "," + right + "," + bottom).apply();
                        adapter.notifyDataSetChanged();
                    }
                })
                .setNeutralButton("清除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        sp.edit().remove(e.pkg).apply();
                        adapter.notifyDataSetChanged();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private static int parseInt(String s) {
        try {
            return Math.max(0, Integer.parseInt(s.trim()));
        } catch (Throwable t) {
            return 0;
        }
    }

    private final class EntryAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return shown.size();
        }

        @Override
        public Object getItem(int i) {
            return shown.get(i);
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(int i, View convert, ViewGroup parent) {
            Entry e = shown.get(i);
            LinearLayout row = new LinearLayout(MainActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(8, 12, 8, 12);
            ImageView iv = new ImageView(MainActivity.this);
            iv.setImageDrawable(e.icon);
            row.addView(iv, new LinearLayout.LayoutParams(56, 56));
            LinearLayout col = new LinearLayout(MainActivity.this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(12, 0, 0, 0);
            TextView l = new TextView(MainActivity.this);
            l.setText(e.label);
            l.setTextColor(Color.WHITE);
            l.setTextSize(16);
            col.addView(l);
            TextView s = new TextView(MainActivity.this);
            s.setText(summary(e.pkg));
            s.setTextColor(Color.GRAY);
            s.setTextSize(12);
            col.addView(s);
            row.addView(col, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            return row;
        }
    }
}
