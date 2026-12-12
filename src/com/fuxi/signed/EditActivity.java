package com.fuxi.signed;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Full-screen editor for one package's four insets. */
public class EditActivity extends Activity {

    private SharedPreferences sp;
    private String pkg;
    private final EditText[] f = new EditText[4];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sp = getSharedPreferences("insets", MODE_PRIVATE);
        pkg = getIntent().getStringExtra("pkg");
        String label = getIntent().getStringExtra("label");
        if (pkg == null) {
            finish();
            return;
        }

        int[] def = new int[]{0, 0, 0, 0};
        String v = sp.getString(pkg, null);
        if (v != null) {
            try {
                String[] p = v.split(",");
                def = new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[3]),
                        Integer.parseInt(p[0]), Integer.parseInt(p[2])};
            } catch (Throwable ignored) {
            }
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(14, 10, 14, 10);

        TextView title = new TextView(this);
        title.setText(label == null ? pkg : label);
        title.setTextColor(Color.WHITE);
        title.setTextSize(18);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText(pkg);
        sub.setTextColor(Color.GRAY);
        sub.setTextSize(9);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        String[] labels = {"上", "下", "左", "右"};
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 4; i++) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            TextView t = new TextView(this);
            t.setText(labels[i]);
            t.setTextColor(Color.WHITE);
            t.setTextSize(12);
            t.setGravity(Gravity.CENTER);
            cell.addView(t);
            EditText et = new EditText(this);
            et.setInputType(InputType.TYPE_CLASS_NUMBER);
            et.setText(String.valueOf(def[i]));
            et.setTextColor(Color.WHITE);
            et.setTextSize(14);
            et.setGravity(Gravity.CENTER);
            et.setSingleLine(true);
            et.setIncludeFontPadding(false);
            et.setPadding(4, 2, 4, 2);
            cell.addView(et, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 48));
            f[i] = et;
            row.addView(cell, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        root.addView(row);

        TextView note = new TextView(this);
        note.setText("单位：像素(px)，保存后重启目标应用生效");
        note.setTextColor(Color.GRAY);
        note.setTextSize(10);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, 6, 0, 6);
        root.addView(note);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        TextView save = btn("保存");
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
                Toast.makeText(EditActivity.this, "已保存", Toast.LENGTH_SHORT).show();
            }
        });
        row1.addView(save, btnParams());
        TextView start = btn("启动");
        start.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
                android.content.Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                if (i == null) {
                    Toast.makeText(EditActivity.this, "找不到启动入口", Toast.LENGTH_SHORT).show();
                } else {
                    i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                }
            }
        });
        row1.addView(start, btnParams());
        root.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        TextView clear = btn("清除");
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sp.edit().remove(pkg).apply();
                ConfigSync.sync(EditActivity.this, sp);
                Toast.makeText(EditActivity.this, "已清除", Toast.LENGTH_SHORT).show();
            }
        });
        row2.addView(clear, btnParams());
        TextView stop = btn("停止");
        stop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
                runSu("am force-stop " + pkg);
                Toast.makeText(EditActivity.this, "已停止，重新打开即生效", Toast.LENGTH_SHORT).show();
            }
        });
        row2.addView(stop, btnParams());
        root.addView(row2);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.BLACK);
        sv.addView(root);
        setContentView(sv);
    }

    private TextView btn(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(Color.WHITE);
        t.setTextSize(14);
        t.setGravity(Gravity.CENTER);
        t.setBackgroundColor(0xFF3A3A3A);
        t.setPadding(0, 12, 0, 12);
        return t;
    }

    private LinearLayout.LayoutParams btnParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(6, 6, 6, 6);
        return lp;
    }

    private void save() {
        int top = parseInt(f[0]);
        int bottom = parseInt(f[1]);
        int left = parseInt(f[2]);
        int right = parseInt(f[3]);
        sp.edit().putString(pkg, left + "," + top + "," + right + "," + bottom).apply();
        ConfigSync.sync(EditActivity.this, sp);
    }

    private void runSu(final String cmd) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
                    p.waitFor();
                } catch (Throwable ignored) {
                }
            }
        }, "su-stop").start();
    }

    private static int parseInt(EditText e) {
        try {
            return Math.max(0, Integer.parseInt(e.getText().toString().trim()));
        } catch (Throwable t) {
            return 0;
        }
    }
}
