package com.example.quran;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;

public class MainActivity extends Activity {
    static final String API = "https://api.alquran.cloud/v1/quran/quran-uthmani";
    static final int BG = 0xFF0B2B2C, CARD = 0xFF14494A, GOLD = 0xFFC9A24D, TXT = 0xFFF6F1E7, SUB = 0xFF9DB8B8;
    SharedPreferences sp; File file; JSONArray surahs; FrameLayout root; boolean reader;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("q", 0);
        file = new File(getFilesDir(), "quran.json");
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        root.setFitsSystemWindows(true);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(root);
        if (sp.getBoolean("login", false)) start(); else showLogin();
    }

    // ---------- أدوات مساعدة ----------
    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    TextView t(String s, int size, int color) { TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color); return v; }
    GradientDrawable box(int c, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(r); return g; }
    LinearLayout.LayoutParams lp(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }
    LinearLayout col() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    void setScreen(View v) { root.removeAllViews(); root.addView(v, new FrameLayout.LayoutParams(-1, -1)); }
    TextView btn(String s, View.OnClickListener l) {
        TextView b = t(s, 17, BG); b.setTypeface(null, Typeface.BOLD); b.setGravity(Gravity.CENTER);
        b.setPadding(dp(20), dp(14), dp(20), dp(14)); b.setBackground(box(GOLD, dp(14))); b.setOnClickListener(l); return b;
    }
    String toAr(int n) { StringBuilder sb = new StringBuilder(); for (char c : String.valueOf(n).toCharArray()) sb.append((char) ('٠' + (c - '0'))); return sb.toString(); }
    String read(File f) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream(); InputStream in = new FileInputStream(f);
        byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); in.close(); return o.toString("UTF-8");
    }
    TextView credit() {
        TextView c = t("حقوق التصميم © عمار العلي", 14, GOLD); c.setGravity(Gravity.CENTER); c.setPadding(0, dp(12), 0, dp(4)); return c;
    }

    // ---------- تسجيل الدخول ----------
    void showLogin() {
        reader = false;
        LinearLayout c = col(); c.setPadding(dp(28), dp(28), dp(28), dp(16));
        LinearLayout mid = col(); mid.setGravity(Gravity.CENTER);
        TextView bis = t("﷽", 44, GOLD); bis.setGravity(Gravity.CENTER);
        TextView title = t("القرآن الكريم", 32, TXT); title.setGravity(Gravity.CENTER); title.setTypeface(Typeface.SERIF, Typeface.BOLD);
        TextView sub = t("نورٌ وهدايةٌ في كل مكان", 15, SUB); sub.setGravity(Gravity.CENTER);
        EditText name = new EditText(this); name.setHint("اسمك الكريم"); name.setHintTextColor(0xFF7F9E9E);
        name.setTextColor(TXT); name.setSingleLine(); name.setBackground(box(CARD, dp(14))); name.setPadding(dp(18), dp(14), dp(18), dp(14));
        TextView go = btn("دخول", v -> {
            String n = name.getText().toString().trim(); if (n.isEmpty()) n = "ضيف";
            sp.edit().putBoolean("login", true).putString("name", n).apply(); start();
        });
        mid.addView(bis); mid.addView(title, lp(6)); mid.addView(sub, lp(4)); mid.addView(name, lp(40)); mid.addView(go, lp(16));
        c.addView(mid, new LinearLayout.LayoutParams(-1, 0, 1)); c.addView(credit());
        setScreen(c);
    }

    // ---------- التحميل ----------
    void start() { if (file.exists()) load(); else showDownload(); }

    void showDownload() {
        LinearLayout c = col(); c.setGravity(Gravity.CENTER); c.setPadding(dp(28), dp(28), dp(28), dp(28));
        TextView ic = t("📖", 60, TXT); ic.setGravity(Gravity.CENTER);
        TextView msg = t("لتشغيل التطبيق بدون إنترنت، حمّل المصحف أولاً (مرة واحدة فقط)", 17, TXT); msg.setGravity(Gravity.CENTER);
        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); pb.setMax(100); pb.setVisibility(View.GONE);
        TextView st = t("", 14, GOLD); st.setGravity(Gravity.CENTER);
        TextView go = btn("تحميل القرآن", null);
        go.setOnClickListener(v -> {
            go.setEnabled(false); go.setAlpha(0.5f); pb.setVisibility(View.VISIBLE); st.setText("جارٍ الاتصال...");
            new Thread(() -> {
                File tmp = new File(getFilesDir(), "q.tmp");
                try {
                    HttpURLConnection h = (HttpURLConnection) new URL(API).openConnection();
                    h.setConnectTimeout(15000); h.setReadTimeout(30000);
                    final int len = h.getContentLength();
                    InputStream in = h.getInputStream(); OutputStream out = new FileOutputStream(tmp);
                    byte[] buf = new byte[8192]; int n; long tot = 0;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n); tot += n; final long T = tot;
                        runOnUiThread(() -> {
                            if (len > 0) pb.setProgress((int) Math.min(100, T * 100 / len));
                            st.setText("تم تحميل " + (T / 1024) + " كيلوبايت");
                        });
                    }
                    out.close(); in.close();
                    new JSONObject(read(tmp)); // تحقق من سلامة الملف
                    tmp.renameTo(file);
                    runOnUiThread(this::start);
                } catch (Exception e) {
                    tmp.delete();
                    runOnUiThread(() -> {
                        Toast.makeText(this, "فشل التحميل، تأكد من الإنترنت", Toast.LENGTH_LONG).show();
                        go.setEnabled(true); go.setAlpha(1f); go.setText("إعادة المحاولة"); pb.setVisibility(View.GONE);
                    });
                }
            }).start();
        });
        c.addView(ic); c.addView(msg, lp(16)); c.addView(go, lp(32)); c.addView(pb, lp(20)); c.addView(st, lp(8));
        setScreen(c);
    }

    void load() {
        TextView l = t("جارٍ التحميل...", 18, GOLD); l.setGravity(Gravity.CENTER); setScreen(l);
        new Thread(() -> {
            try {
                surahs = new JSONObject(read(file)).getJSONObject("data").getJSONArray("surahs");
                runOnUiThread(() -> showMain(0));
            } catch (Exception e) { file.delete(); runOnUiThread(this::showDownload); }
        }).start();
    }

    // ---------- الشاشة الرئيسية ----------
    void showMain(int tab) {
        reader = false;
        LinearLayout c = col();
        c.addView(tab == 0 ? surahList() : settings(), new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout bar = new LinearLayout(this); bar.setBackgroundColor(CARD); bar.setPadding(0, dp(6), 0, dp(6));
        bar.addView(nav("📖  السور", tab == 0, () -> showMain(0)), new LinearLayout.LayoutParams(0, -2, 1));
        bar.addView(nav("⚙️  الإعدادات", tab == 1, () -> showMain(1)), new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(bar);
        setScreen(c);
    }

    TextView nav(String s, boolean on, Runnable r) {
        TextView v = t(s, 15, on ? GOLD : 0xFF8FAAAA); v.setGravity(Gravity.CENTER); v.setPadding(0, dp(12), 0, dp(12));
        v.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL); v.setOnClickListener(x -> r.run()); return v;
    }

    View surahList() {
        LinearLayout w = col();
        TextView h = t("القرآن الكريم", 26, GOLD); h.setTypeface(Typeface.SERIF, Typeface.BOLD); h.setPadding(dp(22), dp(20), dp(22), dp(8)); w.addView(h);
        ListView lv = new ListView(this); lv.setDivider(null); lv.setPadding(dp(14), 0, dp(14), dp(10)); lv.setClipToPadding(false);
        lv.setAdapter(new BaseAdapter() {
            public int getCount() { return surahs.length(); }
            public Object getItem(int i) { return null; }
            public long getItemId(int i) { return i; }
            public View getView(int i, View cv, ViewGroup p) {
                try {
                    JSONObject s = surahs.getJSONObject(i);
                    LinearLayout wrap = new LinearLayout(MainActivity.this); wrap.setPadding(0, dp(5), 0, dp(5));
                    LinearLayout row = new LinearLayout(MainActivity.this); row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(14), dp(14), dp(14), dp(14)); row.setBackground(box(CARD, dp(18)));
                    TextView num = t(toAr(i + 1), 15, GOLD); num.setGravity(Gravity.CENTER);
                    GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(0x00000000); g.setStroke(dp(1), GOLD); num.setBackground(g);
                    LinearLayout info = col(); info.setPadding(dp(14), 0, dp(14), 0);
                    info.addView(t(s.getString("name"), 20, TXT));
                    String type = s.getString("revelationType").equals("Meccan") ? "مكية" : "مدنية";
                    info.addView(t(type + " • " + toAr(s.getJSONArray("ayahs").length()) + " آية", 13, SUB));
                    row.addView(num, new LinearLayout.LayoutParams(dp(42), dp(42))); row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
                    wrap.addView(row, new LinearLayout.LayoutParams(-1, -2));
                    return wrap;
                } catch (Exception e) { return new View(MainActivity.this); }
            }
        });
        lv.setOnItemClickListener((p, v, i, id) -> showReader(i));
        w.addView(lv, new LinearLayout.LayoutParams(-1, 0, 1));
        return w;
    }

    // ---------- القراءة ----------
    void showReader(int i) {
        reader = true;
        try {
            JSONObject s = surahs.getJSONObject(i); JSONArray ay = s.getJSONArray("ayahs");
            LinearLayout c = col();
            LinearLayout top = new LinearLayout(this); top.setBackgroundColor(CARD); top.setGravity(Gravity.CENTER_VERTICAL); top.setPadding(dp(18), dp(14), dp(18), dp(14));
            TextView back = t("→", 26, GOLD); back.setOnClickListener(v -> showMain(0));
            TextView title = t(s.getString("name"), 22, TXT); title.setGravity(Gravity.CENTER); title.setTypeface(Typeface.SERIF, Typeface.BOLD);
            TextView sp2 = t("→", 26, CARD);
            top.addView(back); top.addView(title, new LinearLayout.LayoutParams(0, -2, 1)); top.addView(sp2);
            c.addView(top);

            boolean bism = (i != 0 && i != 8);
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < ay.length(); k++) {
                JSONObject a = ay.getJSONObject(k); String x = a.getString("text");
                if (k == 0 && bism) {
                    String[] w = x.split(" ", 5);
                    if (w.length == 5 && w[0].replaceAll("[\\u064B-\\u0652\\u0670]", "").equals("بسم")) x = w[4];
                }
                sb.append(x).append(" ﴿").append(toAr(a.getInt("numberInSurah"))).append("﴾  ");
            }
            LinearLayout page = col(); page.setPadding(dp(20), dp(20), dp(20), dp(30));
            if (bism) {
                TextView b = t("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", sp.getInt("fs", 26) + 2, GOLD);
                b.setGravity(Gravity.CENTER); b.setTypeface(Typeface.SERIF, Typeface.BOLD); b.setPadding(0, 0, 0, dp(16)); page.addView(b);
            }
            TextView tv = t(sb.toString(), sp.getInt("fs", 26), TXT);
            tv.setTypeface(Typeface.SERIF); tv.setLineSpacing(0, 1.9f); tv.setGravity(Gravity.CENTER_HORIZONTAL);
            page.addView(tv);
            ScrollView sv = new ScrollView(this); sv.addView(page);
            c.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
            setScreen(c);
        } catch (Exception e) { showMain(0); }
    }

    // ---------- الإعدادات ----------
    View settings() {
        ScrollView sv = new ScrollView(this);
        LinearLayout w = col(); w.setPadding(dp(18), dp(20), dp(18), dp(20)); sv.addView(w);
        TextView h = t("الإعدادات", 26, GOLD); h.setTypeface(Typeface.SERIF, Typeface.BOLD); w.addView(h);

        LinearLayout hi = col(); hi.setBackground(box(CARD, dp(18))); hi.setPadding(dp(18), dp(16), dp(18), dp(16));
        hi.addView(t("مرحباً، " + sp.getString("name", ""), 19, TXT));
        hi.addView(t("بارك الله في وقتك وقراءتك", 14, SUB));
        w.addView(hi, lp(16));

        LinearLayout fc = col(); fc.setBackground(box(CARD, dp(18))); fc.setPadding(dp(18), dp(16), dp(18), dp(16));
        fc.addView(t("حجم خط المصحف", 17, GOLD));
        SeekBar sb = new SeekBar(this); sb.setMax(22); sb.setProgress(sp.getInt("fs", 26) - 18);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { sp.edit().putInt("fs", 18 + p).apply(); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        fc.addView(sb, lp(10));
        w.addView(fc, lp(14));

        LinearLayout ac = col(); ac.setBackground(box(CARD, dp(18))); ac.setPadding(dp(18), dp(16), dp(18), dp(18));
        ac.addView(t("حسابي", 18, GOLD));
        ac.addView(t("عمار العلي", 16, TXT));
        ac.addView(t("t.me/ammran", 14, SUB));
        ac.addView(btn("تواصل على تيليجرام", v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/ammran")))), lp(12));
        w.addView(ac, lp(14));

        TextView out = btn("تسجيل الخروج", v -> { sp.edit().putBoolean("login", false).apply(); showLogin(); });
        out.setBackground(box(0xFF7A2E2E, dp(14))); out.setTextColor(TXT);
        w.addView(out, lp(14));
        w.addView(credit(), lp(20));
        return sv;
    }

    public void onBackPressed() { if (reader) showMain(0); else super.onBackPressed(); }
}