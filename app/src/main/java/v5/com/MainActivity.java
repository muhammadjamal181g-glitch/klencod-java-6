package com.example.quran;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {
    static final String API = "https://api.alquran.cloud/v1/quran/quran-uthmani";
    static final int BG = 0xFF0B2B2C, CARD = 0xFF14494A, GOLD = 0xFFC9A24D, TXT = 0xFFF6F1E7, SUB = 0xFF9DB8B8;
    SharedPreferences sp;
    File file;
    JSONArray surahs;
    FrameLayout root;
    boolean reader;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("q", 0);
        file = new File(getFilesDir(), "quran.json");
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(BG);
            getWindow().setNavigationBarColor(BG);
        }
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        root.setFitsSystemWindows(true);
        if (Build.VERSION.SDK_INT >= 17) root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(root);
        if (sp.getBoolean("login", false)) start(); else showLogin();
    }

    // ---------- أدوات مساعدة ----------
    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    TextView t(String s, int size, int color) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        return v;
    }

    GradientDrawable box(int c, int r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(c);
        g.setCornerRadius(r);
        return g;
    }

    @SuppressWarnings("deprecation")
    void bg(View v, Drawable d) {
        if (Build.VERSION.SDK_INT >= 16) v.setBackground(d); else v.setBackgroundDrawable(d);
    }

    LinearLayout.LayoutParams lp(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(top);
        return p;
    }

    LinearLayout col() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    void setScreen(View v) {
        root.removeAllViews();
        root.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    TextView btn(String s, View.OnClickListener l) {
        TextView b = t(s, 17, BG);
        b.setTypeface(null, Typeface.BOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(20), dp(14), dp(20), dp(14));
        bg(b, box(GOLD, dp(14)));
        if (l != null) b.setOnClickListener(l);
        return b;
    }

    String toAr(int n) {
        StringBuilder sb = new StringBuilder();
        String s = String.valueOf(n);
        for (int i = 0; i < s.length(); i++) sb.append((char) (0x0660 + (s.charAt(i) - '0')));
        return sb.toString();
    }

    String bare(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c < 0x064B || c > 0x0652) && c != 0x0670) sb.append(c);
        }
        return sb.toString();
    }

    String read(File f) throws IOException {
        InputStream in = new FileInputStream(f);
        try {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            return o.toString("UTF-8");
        } finally {
            in.close();
        }
    }

    TextView credit() {
        TextView c = t("حقوق التصميم © عمار العلي", 14, GOLD);
        c.setGravity(Gravity.CENTER);
        c.setPadding(0, dp(12), 0, dp(4));
        return c;
    }

    // ---------- تسجيل الدخول ----------
    void showLogin() {
        reader = false;
        LinearLayout c = col();
        c.setPadding(dp(28), dp(28), dp(28), dp(16));
        LinearLayout mid = col();
        mid.setGravity(Gravity.CENTER);
        TextView bis = t("﷽", 44, GOLD);
        bis.setGravity(Gravity.CENTER);
        TextView title = t("القرآن الكريم", 32, TXT);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.SERIF, Typeface.BOLD);
        TextView sub = t("نورٌ وهدايةٌ في كل مكان", 15, SUB);
        sub.setGravity(Gravity.CENTER);
        final EditText name = new EditText(this);
        name.setHint("اسمك الكريم");
        name.setHintTextColor(0xFF7F9E9E);
        name.setTextColor(TXT);
        name.setSingleLine();
        name.setGravity(Gravity.CENTER);
        bg(name, box(CARD, dp(14)));
        name.setPadding(dp(18), dp(14), dp(18), dp(14));
        TextView go = btn("دخول", new View.OnClickListener() {
            public void onClick(View v) {
                String n = name.getText().toString().trim();
                if (n.length() == 0) n = "ضيف";
                sp.edit().putBoolean("login", true).putString("name", n).commit();
                start();
            }
        });
        mid.addView(bis);
        mid.addView(title, lp(6));
        mid.addView(sub, lp(4));
        mid.addView(name, lp(40));
        mid.addView(go, lp(16));
        c.addView(mid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        c.addView(credit());
        setScreen(c);
    }

    // ---------- التحميل ----------
    void start() {
        if (file.exists()) load(); else showDownload();
    }

    void showDownload() {
        reader = false;
        LinearLayout c = col();
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(28), dp(28), dp(28), dp(28));
        TextView ic = t("﷽", 52, GOLD);
        ic.setGravity(Gravity.CENTER);
        TextView msg = t("لتشغيل التطبيق بدون إنترنت، حمّل المصحف أولاً (مرة واحدة فقط)", 17, TXT);
        msg.setGravity(Gravity.CENTER);
        final ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setVisibility(View.GONE);
        final TextView st = t("", 14, GOLD);
        st.setGravity(Gravity.CENTER);
        final TextView go = btn("تحميل القرآن", null);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                go.setEnabled(false);
                go.setAlpha(0.5f);
                pb.setVisibility(View.VISIBLE);
                st.setText("جارٍ الاتصال...");
                new Thread(new Runnable() {
                    public void run() {
                        File tmp = new File(getFilesDir(), "q.tmp");
                        try {
                            HttpURLConnection h = (HttpURLConnection) new URL(API).openConnection();
                            h.setConnectTimeout(20000);
                            h.setReadTimeout(40000);
                            h.setRequestProperty("Accept-Encoding", "identity");
                            if (h.getResponseCode() != 200) throw new IOException("http");
                            final int len = h.getContentLength();
                            InputStream in = h.getInputStream();
                            OutputStream out = new FileOutputStream(tmp);
                            byte[] buf = new byte[8192];
                            int n;
                            long tot = 0;
                            while ((n = in.read(buf)) > 0) {
                                out.write(buf, 0, n);
                                tot += n;
                                final long T = tot;
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        if (len > 0) pb.setProgress((int) Math.min(100L, T * 100L / len));
                                        st.setText("تم تحميل " + (T / 1024) + " كيلوبايت");
                                    }
                                });
                            }
                            out.close();
                            in.close();
                            JSONObject chk = new JSONObject(read(tmp));
                            chk.getJSONObject("data").getJSONArray("surahs");
                            file.delete();
                            if (!tmp.renameTo(file)) throw new IOException("rename");
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    start();
                                }
                            });
                        } catch (Throwable e) {
                            tmp.delete();
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    Toast.makeText(MainActivity.this, "فشل التحميل، تأكد من الإنترنت ثم أعد المحاولة", Toast.LENGTH_LONG).show();
                                    go.setEnabled(true);
                                    go.setAlpha(1f);
                                    go.setText("إعادة المحاولة");
                                    pb.setVisibility(View.GONE);
                                    st.setText("");
                                }
                            });
                        }
                    }
                }).start();
            }
        });
        c.addView(ic);
        c.addView(msg, lp(16));
        c.addView(go, lp(32));
        c.addView(pb, lp(20));
        c.addView(st, lp(8));
        setScreen(c);
    }

    void load() {
        TextView l = t("جارٍ التحميل...", 18, GOLD);
        l.setGravity(Gravity.CENTER);
        setScreen(l);
        new Thread(new Runnable() {
            public void run() {
                try {
                    surahs = new JSONObject(read(file)).getJSONObject("data").getJSONArray("surahs");
                    runOnUiThread(new Runnable() {
                        public void run() {
                            showMain(0);
                        }
                    });
                } catch (Throwable e) {
                    file.delete();
                    runOnUiThread(new Runnable() {
                        public void run() {
                            showDownload();
                        }
                    });
                }
            }
        }).start();
    }

    // ---------- الشاشة الرئيسية ----------
    void showMain(int tab) {
        reader = false;
        LinearLayout c = col();
        c.addView(tab == 0 ? surahList() : settings(), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout bar = new LinearLayout(this);
        bar.setBackgroundColor(CARD);
        bar.setPadding(0, dp(6), 0, dp(6));
        bar.addView(nav("السور", tab == 0, 0), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(nav("الإعدادات", tab == 1, 1), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        c.addView(bar);
        setScreen(c);
    }

    TextView nav(String s, boolean on, final int target) {
        TextView v = t(s, 16, on ? GOLD : 0xFF8FAAAA);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, dp(12), 0, dp(12));
        v.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                showMain(target);
            }
        });
        return v;
    }

    View surahList() {
        LinearLayout w = col();
        TextView h = t("القرآن الكريم", 26, GOLD);
        h.setTypeface(Typeface.SERIF, Typeface.BOLD);
        h.setPadding(dp(22), dp(20), dp(22), dp(8));
        w.addView(h);
        ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setPadding(dp(14), 0, dp(14), dp(10));
        lv.setClipToPadding(false);
        lv.setAdapter(new BaseAdapter() {
            public int getCount() {
                return surahs.length();
            }

            public Object getItem(int i) {
                return null;
            }

            public long getItemId(int i) {
                return i;
            }

            public View getView(int i, View cv, ViewGroup p) {
                try {
                    JSONObject s = surahs.getJSONObject(i);
                    LinearLayout wrap = new LinearLayout(MainActivity.this);
                    wrap.setPadding(0, dp(5), 0, dp(5));
                    LinearLayout row = new LinearLayout(MainActivity.this);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(14), dp(14), dp(14), dp(14));
                    bg(row, box(CARD, dp(18)));
                    TextView num = t(toAr(i + 1), 15, GOLD);
                    num.setGravity(Gravity.CENTER);
                    GradientDrawable g = new GradientDrawable();
                    g.setShape(GradientDrawable.OVAL);
                    g.setColor(0x00000000);
                    g.setStroke(dp(1), GOLD);
                    bg(num, g);
                    LinearLayout info = col();
                    info.setPadding(dp(14), 0, dp(14), 0);
                    info.addView(t(s.getString("name"), 20, TXT));
                    String type = "Meccan".equals(s.getString("revelationType")) ? "مكية" : "مدنية";
                    info.addView(t(type + " • " + toAr(s.getJSONArray("ayahs").length()) + " آية", 13, SUB));
                    row.addView(num, new LinearLayout.LayoutParams(dp(42), dp(42)));
                    row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
                    wrap.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                    return wrap;
                } catch (Exception e) {
                    return new View(MainActivity.this);
                }
            }
        });
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int i, long id) {
                showReader(i);
            }
        });
        w.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        return w;
    }

    // ---------- القراءة ----------
    void showReader(int i) {
        reader = true;
        try {
            JSONObject s = surahs.getJSONObject(i);
            JSONArray ay = s.getJSONArray("ayahs");
            LinearLayout c = col();
            LinearLayout top = new LinearLayout(this);
            top.setBackgroundColor(CARD);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.setPadding(dp(18), dp(14), dp(18), dp(14));
            TextView back = t("→", 26, GOLD);
            back.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    showMain(0);
                }
            });
            TextView title = t(s.getString("name"), 22, TXT);
            title.setGravity(Gravity.CENTER);
            title.setTypeface(Typeface.SERIF, Typeface.BOLD);
            TextView pad = t("→", 26, CARD);
            top.addView(back);
            top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            top.addView(pad);
            c.addView(top);

            boolean bism = (i != 0 && i != 8);
            int fs = sp.getInt("fs", 26);
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < ay.length(); k++) {
                JSONObject a = ay.getJSONObject(k);
                String x = a.getString("text");
                if (k == 0 && bism) {
                    String[] w = x.split(" ", 5);
                    if (w.length == 5 && bare(w[0]).equals("بسم")) x = w[4];
                }
                sb.append(x).append(" ﴿").append(toAr(a.getInt("numberInSurah"))).append("﴾  ");
            }
            LinearLayout page = col();
            page.setPadding(dp(20), dp(20), dp(20), dp(30));
            if (bism) {
                TextView b = t("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", fs + 2, GOLD);
                b.setGravity(Gravity.CENTER);
                b.setTypeface(Typeface.SERIF, Typeface.BOLD);
                b.setPadding(0, 0, 0, dp(16));
                page.addView(b);
            }
            TextView tv = t(sb.toString(), fs, TXT);
            tv.setTypeface(Typeface.SERIF);
            tv.setLineSpacing(0, 1.9f);
            tv.setGravity(Gravity.CENTER_HORIZONTAL);
            page.addView(tv);
            ScrollView sv = new ScrollView(this);
            sv.addView(page);
            c.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
            setScreen(c);
        } catch (Exception e) {
            showMain(0);
        }
    }

    // ---------- الإعدادات ----------
    View settings() {
        ScrollView sv = new ScrollView(this);
        LinearLayout w = col();
        w.setPadding(dp(18), dp(20), dp(18), dp(20));
        sv.addView(w);
        TextView h = t("الإعدادات", 26, GOLD);
        h.setTypeface(Typeface.SERIF, Typeface.BOLD);
        w.addView(h);

        LinearLayout hi = col();
        bg(hi, box(CARD, dp(18)));
        hi.setPadding(dp(18), dp(16), dp(18), dp(16));
        hi.addView(t("مرحباً، " + sp.getString("name", ""), 19, TXT));
        hi.addView(t("بارك الله في وقتك وقراءتك", 14, SUB));
        w.addView(hi, lp(16));

        LinearLayout fc = col();
        bg(fc, box(CARD, dp(18)));
        fc.setPadding(dp(18), dp(16), dp(18), dp(16));
        fc.addView(t("حجم خط المصحف", 17, GOLD));
        SeekBar sb = new SeekBar(this);
        sb.setMax(22);
        sb.setProgress(sp.getInt("fs", 26) - 18);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                sp.edit().putInt("fs", 18 + p).commit();
            }

            public void onStartTrackingTouch(SeekBar s) {
            }

            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        fc.addView(sb, lp(10));
        w.addView(fc, lp(14));

        LinearLayout ac = col();
        bg(ac, box(CARD, dp(18)));
        ac.setPadding(dp(18), dp(16), dp(18), dp(18));
        ac.addView(t("حسابي", 18, GOLD));
        ac.addView(t("عمار العلي", 16, TXT));
        ac.addView(t("t.me/ammran", 14, SUB));
        ac.addView(btn("تواصل على تيليجرام", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/ammran")));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "t.me/ammran", Toast.LENGTH_LONG).show();
                }
            }
        }), lp(12));
        w.addView(ac, lp(14));

        TextView out = btn("تسجيل الخروج", new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putBoolean("login", false).commit();
                showLogin();
            }
        });
        bg(out, box(0xFF7A2E2E, dp(14)));
        out.setTextColor(TXT);
        w.addView(out, lp(14));
        w.addView(credit(), lp(20));
        return sv;
    }

    @Override
    public void onBackPressed() {
        if (reader) showMain(0); else super.onBackPressed();
    }
}