package com.dongdong.daoshuri;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;

public class MainActivity extends Activity {
    static class Event {
        long id;
        String name = "";
        String date = ""; // yyyy-MM-dd
        String note = "";
        int color = 0;
        boolean pinned = false;
        boolean repeatYearly = false;
        boolean memorial = false;
    }

    private static final int[] COLORS = {
            Color.rgb(255, 107, 107),
            Color.rgb(255, 159, 67),
            Color.rgb(46, 204, 113),
            Color.rgb(52, 152, 219),
            Color.rgb(155, 89, 182)
    };
    private static final String[] COLOR_NAMES = {"红色", "橙色", "绿色", "蓝色", "紫色"};

    static final int VERSION_CODE = 4;
    static final String VERSION_NAME = "1.3";
    static final String UPDATE_URL = "https://raw.githubusercontent.com/jiangyuan23/-/main/version.json";
    static final String CHANGELOG = "v1.3：修复检查更新地址，改连实际更新仓库，点检查更新即可升级。\nv1.2：新增皮肤系统，7套内置皮肤一键切换，还能自定义背景双色、卡片透明度、圆角和强调色，保存为我的皮肤。\nv1.1：苹果通透玻璃 UI、新增检查更新（从 GitHub 下载新版）、版本显示与更新日志。\nv1.0：首版，添加/编辑/删除、置顶大数字、颜色备注、每年重复、纪念日模式。";
    private final ArrayList<Event> events = new ArrayList<Event>();
    private LinearLayout root;
    private ScrollView scrollView;
    // ---- Skin system ----
    static class Skin {
        String name; int bg1, bg2, bg3, accent, cardRgb, text, sub, alpha, radius;
        Skin(String n,int b1,int b2,int b3,int ac,int card,int tx,int sb,int al,int r){
            name=n;bg1=b1;bg2=b2;bg3=b3;accent=ac;cardRgb=card;text=tx;sub=sb;alpha=al;radius=r;}
    }
    private static int rgb(int r,int g,int b){ return Color.rgb(r,g,b); }
    private static final Skin[] SKINS = {
        new Skin("苹果通透", rgb(219,234,254), rgb(237,233,254), rgb(252,231,243), rgb(0,122,255), rgb(255,255,255), rgb(28,28,30), rgb(99,99,102), 140, 28),
        new Skin("深邃黑玻璃", rgb(8,10,24), rgb(28,28,48), rgb(10,40,60), rgb(10,132,255), rgb(40,42,58), rgb(245,245,247), rgb(174,174,178), 150, 28),
        new Skin("樱花粉", rgb(255,228,238), rgb(255,205,226), rgb(255,240,245), rgb(255,45,120), rgb(255,255,255), rgb(60,20,40), rgb(160,90,120), 145, 30),
        new Skin("海洋蓝", rgb(186,230,253), rgb(125,211,252), rgb(224,242,254), rgb(2,132,199), rgb(255,255,255), rgb(8,47,73), rgb(70,110,140), 140, 24),
        new Skin("落日橙", rgb(255,237,213), rgb(254,215,170), rgb(254,226,226), rgb(234,88,12), rgb(255,255,255), rgb(67,20,7), rgb(160,100,70), 145, 26),
        new Skin("薄荷绿", rgb(209,250,229), rgb(167,243,208), rgb(236,253,245), rgb(5,150,105), rgb(255,255,255), rgb(6,50,38), rgb(80,130,110), 140, 26),
        new Skin("紫梦幻", rgb(237,233,254), rgb(221,214,254), rgb(250,232,255), rgb(124,58,237), rgb(255,255,255), rgb(46,16,101), rgb(120,100,160), 140, 30),
    };
    private static final int[] PALETTE = {
        rgb(219,234,254),rgb(186,230,253),rgb(209,250,229),rgb(254,249,195),
        rgb(255,228,238),rgb(237,233,254),rgb(255,237,213),rgb(224,242,254),
        rgb(8,10,24),rgb(30,41,59),rgb(88,28,135),rgb(127,29,29),
        rgb(0,122,255),rgb(255,45,120),rgb(5,150,105),rgb(234,88,12),
        rgb(124,58,237),rgb(2,132,199),rgb(220,38,38),rgb(0,0,0)
    };
    private Skin curSkin = SKINS[0];
    private int skinIndex = 0; // 0..6 preset, 7 = custom
    private String skinName(){ return skinIndex==7 ? "我的皮肤" : SKINS[skinIndex].name; }
    private void loadSkin(){
        SharedPreferences sp=getSharedPreferences("daoshuri",MODE_PRIVATE);
        skinIndex=sp.getInt("skin_index",0);
        if(skinIndex==7){
            int b1=sp.getInt("custom_bg1",SKINS[0].bg1);
            int b2=sp.getInt("custom_bg2",SKINS[0].bg2);
            int ac=sp.getInt("custom_accent",SKINS[0].accent);
            int al=sp.getInt("custom_alpha",140);
            int r=sp.getInt("custom_radius",28);
            boolean dark=isDark(b1)&&isDark(b2);
            curSkin=new Skin("我的皮肤",b1,b2,b2,ac, dark?rgb(40,42,58):rgb(255,255,255),
                dark?rgb(245,245,247):rgb(28,28,30), dark?rgb(174,174,178):rgb(99,99,102), al, r);
        } else {
            if(skinIndex<0||skinIndex>=SKINS.length) skinIndex=0;
            curSkin=SKINS[skinIndex];
        }
    }
    private boolean isDark(int c){ return (0.299*Color.red(c)+0.587*Color.green(c)+0.114*Color.blue(c))<110; }
    private void applyBackground(){
        if(scrollView==null) return;
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{curSkin.bg1,curSkin.bg2,curSkin.bg3});
        scrollView.setBackground(bg);
    }
    private void applySkin(int idx){
        skinIndex=idx;
        getSharedPreferences("daoshuri",MODE_PRIVATE).edit().putInt("skin_index",idx).apply();
        loadSkin(); applyBackground(); render();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        load();
        loadSkin();
        ScrollView scroll = new ScrollView(this);
        scrollView = scroll;
        applyBackground();
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);
        setContentView(scroll);
        render();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private GradientDrawable glass(int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.argb(curSkin.alpha, Color.red(curSkin.cardRgb), Color.green(curSkin.cardRgb), Color.blue(curSkin.cardRgb)));
        d.setCornerRadius(dp(Math.max(4, curSkin.radius * radiusDp / 28)));
        d.setStroke(Math.max(1, dp(1)), Color.argb(180, 255, 255, 255));
        return d;
    }

    private void styleButton(Button b, boolean primary) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(primary ? Color.argb(225, Color.red(curSkin.accent), Color.green(curSkin.accent), Color.blue(curSkin.accent))
                : Color.argb(Math.min(230, curSkin.alpha + 30), Color.red(curSkin.cardRgb), Color.green(curSkin.cardRgb), Color.blue(curSkin.cardRgb)));
        d.setCornerRadius(dp(Math.max(6, curSkin.radius / 2)));
        d.setStroke(Math.max(1, dp(1)), Color.argb(180, 255, 255, 255));
        b.setBackground(d);
        b.setTextColor(primary ? Color.WHITE : curSkin.accent);
        b.setAllCaps(false);
        b.setElevation(dp(2));
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private Calendar parseDate(String s) {
        try {
            String[] p = s.split("-");
            Calendar c = Calendar.getInstance();
            c.clear();
            c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
            return c;
        } catch (Exception e) {
            Calendar c = Calendar.getInstance();
            c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0);
            c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
            return c;
        }
    }

    private Calendar today() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    private Calendar effectiveDate(Event e) {
        Calendar c = parseDate(e.date);
        if (e.repeatYearly && !e.memorial) {
            Calendar t = today();
            int month = c.get(Calendar.MONTH);
            int day = c.get(Calendar.DAY_OF_MONTH);
            int year = t.get(Calendar.YEAR);
            c.clear();
            // Feb 29 -> Feb 28 in non-leap years
            int maxDay = maxDay(year, month);
            c.set(year, month, Math.min(day, maxDay));
            if (c.before(t)) {
                year++;
                c.clear();
                c.set(year, month, Math.min(day, maxDay(year, month)));
            }
        }
        return c;
    }

    private int maxDay(int year, int month) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month, 1);
        return c.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    private long daysDiff(Event e) {
        long ms = effectiveDate(e).getTimeInMillis() - today().getTimeInMillis();
        return Math.round(ms / 86400000.0);
    }

    private String fmt(Calendar c) {
        return new SimpleDateFormat("yyyy年M月d日", Locale.CHINA).format(c.getTime());
    }

    private String daysLabel(Event e) {
        long d = daysDiff(e);
        if (e.memorial) {
            if (d == 0) return "就是今天";
            if (d < 0) return "已过 " + (-d) + " 天";
            return "还有 " + d + " 天";
        }
        if (d == 0) return "就是今天";
        if (d > 0) return "还有 " + d + " 天";
        return "已过 " + (-d) + " 天";
    }

    private long sortKey(Event e) {
        long d = daysDiff(e);
        // Upcoming first by proximity, then past/memorial by absolute proximity
        if (d >= 0) return d;
        return 100000L + (-d);
    }

    private void render() {
        root.removeAllViews();

        TextView title = text("倒数日", 34, curSkin.text, true);
        root.addView(title);
        TextView sub = text(fmt(today()) + " · 重要的日子，一个都别忘", 14, curSkin.sub, false);
        sub.setPadding(0, dp(4), 0, dp(10));
        root.addView(sub);
        Button skinBtn = new Button(this);
        skinBtn.setText("🎨 换皮肤（当前：" + skinName() + "）"); styleButton(skinBtn, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = dp(16);
        skinBtn.setLayoutParams(slp);
        skinBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showSkinPicker(); }
        });
        root.addView(skinBtn);

        ArrayList<Event> sorted = new ArrayList<Event>(events);
        Collections.sort(sorted, new Comparator<Event>() {
            public int compare(Event a, Event b) {
                long ka = sortKey(a), kb = sortKey(b);
                if (ka != kb) return ka < kb ? -1 : 1;
                return a.name.compareTo(b.name);
            }
        });

        Event hero = null;
        for (Event e : sorted) if (e.pinned) { hero = e; break; }
        if (hero == null && !sorted.isEmpty()) hero = sorted.get(0);

        if (hero != null) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setBackground(glass(28)); card.setElevation(dp(6));
            card.setPadding(dp(20), dp(24), dp(20), dp(24));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(16);
            card.setLayoutParams(lp);

            TextView hn = text((hero.pinned ? "📌 " : "") + hero.name, 20, curSkin.text, true);
            hn.setGravity(Gravity.CENTER);
            card.addView(hn);
            long d = daysDiff(hero);
            String big = hero.memorial && d < 0 ? String.valueOf(-d) : String.valueOf(Math.abs(d));
            TextView hd = text(big, 84, COLORS[hero.color % COLORS.length], true);
            hd.setGravity(Gravity.CENTER);
            card.addView(hd);
            String unit = d == 0 ? "就是今天！" :
                    (hero.memorial && d < 0 ? "天 · 已经过去" :
                    (d > 0 ? "天 · 还剩" : "天 · 已经过去"));
            TextView hu = text(unit, 16, curSkin.sub, false);
            hu.setGravity(Gravity.CENTER);
            card.addView(hu);
            TextView hdate = text(fmt(effectiveDate(hero)) +
                    (hero.repeatYearly ? " · 每年重复" : "") +
                    (hero.memorial ? " · 纪念日" : ""), 14, curSkin.sub, false);
            hdate.setGravity(Gravity.CENTER);
            hdate.setPadding(0, dp(8), 0, 0);
            card.addView(hdate);
            if (!hero.note.isEmpty()) {
                TextView hnote = text(hero.note, 14, curSkin.sub, false);
                hnote.setGravity(Gravity.CENTER);
                hnote.setPadding(0, dp(6), 0, 0);
                card.addView(hnote);
            }
            final Event heroRef = hero;
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { showEditor(heroRef); }
            });
            root.addView(card);
        } else {
            TextView empty = text("还没有倒数日，点下面添加一个吧。", 16, curSkin.sub, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(24), 0, dp(24));
            root.addView(empty);
        }

        Button add = new Button(this);
        add.setText("＋ 添加倒数日"); styleButton(add, true);
        add.setTextSize(17);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showEditor(null); }
        });
        root.addView(add);

        // One-tap presets (deletable like normal events)
        boolean hasNewYear = false, hasBirthday = false;
        for (Event e : events) {
            if ("元旦".equals(e.name)) hasNewYear = true;
            if ("我的生日".equals(e.name)) hasBirthday = true;
        }
        if (!hasNewYear || !hasBirthday) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, dp(10), 0, dp(6));
            if (!hasNewYear) {
                Button b = new Button(this);
                b.setText("一键添加：元旦"); styleButton(b, false);
                b.setLayoutParams(new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Event e = new Event();
                        e.id = System.currentTimeMillis();
                        e.name = "元旦";
                        int y = today().get(Calendar.YEAR);
                        e.date = y + "-01-01";
                        e.color = 0; e.repeatYearly = true;
                        events.add(e); save(); render();
                        Toast.makeText(MainActivity.this, "已添加元旦", Toast.LENGTH_SHORT).show();
                    }
                });
                row.addView(b);
            }
            if (!hasBirthday) {
                Button b = new Button(this);
                b.setText("一键添加：我的生日"); styleButton(b, false);
                b.setLayoutParams(new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Event e = new Event();
                        e.id = System.currentTimeMillis() + 1;
                        e.name = "我的生日";
                        int y = today().get(Calendar.YEAR);
                        e.date = y + "-12-25";
                        e.color = 4; e.repeatYearly = true;
                        events.add(e); save(); render();
                        Toast.makeText(MainActivity.this, "已添加生日（12月25日）", Toast.LENGTH_SHORT).show();
                    }
                });
                row.addView(b);
            }
            root.addView(row);
        }

        TextView listTitle = text("全部日子（按临近排序）", 16, curSkin.text, true);
        listTitle.setPadding(0, dp(16), 0, dp(8));
        root.addView(listTitle);

        for (final Event e : sorted) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(glass(20)); card.setElevation(dp(3));
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(10);
            card.setLayoutParams(lp);

            View dot = new View(this);
            dot.setBackground(rounded(COLORS[e.color % COLORS.length], 6));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(12), dp(44));
            dlp.rightMargin = dp(12);
            dot.setLayoutParams(dlp);
            card.addView(dot);

            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            mid.addView(text((e.pinned ? "📌 " : "") + e.name, 17, curSkin.text, true));
            String detail = fmt(effectiveDate(e));
            if (e.repeatYearly) detail += " · 每年重复";
            if (e.memorial) detail += " · 纪念日";
            if (!e.note.isEmpty()) detail += " · " + e.note;
            mid.addView(text(detail, 13, curSkin.sub, false));
            card.addView(mid);

            TextView days = text(daysLabel(e), 16, COLORS[e.color % COLORS.length], true);
            days.setGravity(Gravity.RIGHT);
            card.addView(days);

            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { showEditor(e); }
            });
            root.addView(card);
        }

        TextView foot = text("点任意卡片可编辑/删除 · 数据只存在本机", 12, curSkin.sub, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(12), 0, dp(4));
        root.addView(foot);
        TextView ver = text("当前版本 v" + VERSION_NAME + " · 皮肤：" + skinName(), 12, curSkin.sub, false);
        ver.setGravity(Gravity.CENTER);
        root.addView(ver);
        LinearLayout urow = new LinearLayout(this);
        urow.setOrientation(LinearLayout.HORIZONTAL);
        urow.setPadding(0, dp(8), 0, dp(12));
        Button upd = new Button(this);
        upd.setText("检查更新"); styleButton(upd, false);
        upd.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        upd.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { checkUpdate(); }
        });
        urow.addView(upd);
        Button log = new Button(this);
        log.setText("更新日志"); styleButton(log, false);
        log.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        log.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this).setTitle("更新日志")
                        .setMessage(CHANGELOG).setPositiveButton("知道了", null).show();
            }
        });
        urow.addView(log);
        root.addView(urow);
    }


    private LinearLayout paletteRow(final int[] holder, final TextView preview, final Runnable refresh) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        for (int i = 0; i < PALETTE.length; i++) {
            if (i % 10 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                wrap.addView(row);
            }
            final int c = PALETTE[i];
            Button b = new Button(this);
            b.setText(holder[0] == c ? "✓" : "");
            b.setTextColor(isDark(c) ? Color.WHITE : Color.BLACK);
            GradientDrawable d = new GradientDrawable();
            d.setColor(c); d.setCornerRadius(dp(10));
            d.setStroke(Math.max(1, dp(1)), Color.argb(160, 128, 128, 128));
            b.setBackground(d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { holder[0] = c; refresh.run(); }
            });
            row.addView(b);
        }
        return wrap;
    }

    private void showSkinPicker() {
        final SharedPreferences sp = getSharedPreferences("daoshuri", MODE_PRIVATE);
        final int[] cBg1 = {sp.getInt("custom_bg1", curSkin.bg1)};
        final int[] cBg2 = {sp.getInt("custom_bg2", curSkin.bg2)};
        final int[] cAccent = {sp.getInt("custom_accent", curSkin.accent)};
        final int[] cAlpha = {sp.getInt("custom_alpha", 140)};
        final int[] cRadius = {sp.getInt("custom_radius", 28)};

        final LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), dp(8));
        final AlertDialog[] dlgHolder = new AlertDialog[1];

        form.addView(text("内置皮肤（点一下立即切换）", 15, Color.rgb(28,28,30), true));
        for (int i = 0; i < SKINS.length; i++) {
            final int idx = i;
            Skin sk = SKINS[i];
            Button b = new Button(this);
            b.setText((skinIndex == idx ? "✓ " : "") + sk.name);
            b.setTextColor(sk.text);
            b.setAllCaps(false);
            GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{sk.bg1, sk.bg2, sk.bg3});
            d.setCornerRadius(dp(14));
            d.setStroke(Math.max(1, dp(1)), Color.argb(160, 128, 128, 128));
            b.setBackground(d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
            lp.topMargin = dp(8);
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    applySkin(idx);
                    Toast.makeText(MainActivity.this, "已切换皮肤：" + SKINS[idx].name, Toast.LENGTH_SHORT).show();
                    if (dlgHolder[0] != null) dlgHolder[0].dismiss();
                }
            });
            form.addView(b);
        }
        if (sp.contains("custom_bg1")) {
            Button mine = new Button(this);
            mine.setText((skinIndex == 7 ? "✓ " : "") + "我的皮肤（自定义）");
            styleButton(mine, skinIndex == 7);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
            lp.topMargin = dp(8);
            mine.setLayoutParams(lp);
            mine.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    applySkin(7);
                    Toast.makeText(MainActivity.this, "已切换皮肤：我的皮肤", Toast.LENGTH_SHORT).show();
                    if (dlgHolder[0] != null) dlgHolder[0].dismiss();
                }
            });
            form.addView(mine);
        }

        final TextView preview = text("自定义预览", 15, Color.BLACK, true);
        preview.setGravity(Gravity.CENTER);
        preview.setPadding(0, dp(18), 0, dp(18));
        final Runnable refresh = new Runnable() {
            public void run() {
                GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[]{cBg1[0], cBg2[0]});
                d.setCornerRadius(dp(Math.max(4, cRadius[0])));
                preview.setBackground(d);
                preview.setTextColor(isDark(cBg1[0]) && isDark(cBg2[0]) ? Color.WHITE : Color.BLACK);
                preview.setText("自定义预览 · 透明度 " + cAlpha[0] + " · 圆角 " + cRadius[0]);
                // rebuild check marks
                showSkinPickerRefresh(form, cBg1, cBg2, cAccent, preview, this);
            }
        };
        TextView custTitle = text("自定义我的皮肤", 15, Color.rgb(28,28,30), true);
        custTitle.setPadding(0, dp(18), 0, dp(4));
        form.addView(custTitle);
        form.addView(preview);
        form.addView(text("背景色 1", 13, Color.GRAY, false));
        final LinearLayout p1 = new LinearLayout(this); p1.setOrientation(LinearLayout.VERTICAL);
        form.addView(p1);
        form.addView(text("背景色 2", 13, Color.GRAY, false));
        final LinearLayout p2 = new LinearLayout(this); p2.setOrientation(LinearLayout.VERTICAL);
        form.addView(p2);
        form.addView(text("强调色（按钮颜色）", 13, Color.GRAY, false));
        final LinearLayout p3 = new LinearLayout(this); p3.setOrientation(LinearLayout.VERTICAL);
        form.addView(p3);
        // store containers for refresh via tags
        form.setTag(new LinearLayout[]{p1, p2, p3});

        form.addView(text("卡片透明度（左透右实）", 13, Color.GRAY, false));
        SeekBar alphaBar = new SeekBar(this);
        alphaBar.setMax(200); alphaBar.setProgress(Math.max(0, Math.min(200, cAlpha[0] - 30)));
        alphaBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) { cAlpha[0] = p + 30; refreshPreviewOnly(preview, cBg1, cBg2, cAlpha, cRadius); }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        form.addView(alphaBar);
        form.addView(text("圆角大小", 13, Color.GRAY, false));
        SeekBar radiusBar = new SeekBar(this);
        radiusBar.setMax(40); radiusBar.setProgress(Math.max(0, Math.min(40, cRadius[0])));
        radiusBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) { cRadius[0] = p; refreshPreviewOnly(preview, cBg1, cBg2, cAlpha, cRadius); }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        form.addView(radiusBar);

        Button saveMine = new Button(this);
        saveMine.setText("保存为我的皮肤并应用"); styleButton(saveMine, true);
        LinearLayout.LayoutParams slp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        slp2.topMargin = dp(12);
        saveMine.setLayoutParams(slp2);
        saveMine.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                sp.edit().putInt("custom_bg1", cBg1[0]).putInt("custom_bg2", cBg2[0])
                        .putInt("custom_accent", cAccent[0]).putInt("custom_alpha", cAlpha[0])
                        .putInt("custom_radius", cRadius[0]).apply();
                applySkin(7);
                Toast.makeText(MainActivity.this, "我的皮肤已保存并应用", Toast.LENGTH_SHORT).show();
                if (dlgHolder[0] != null) dlgHolder[0].dismiss();
            }
        });
        form.addView(saveMine);
        Button reset = new Button(this);
        reset.setText("恢复默认（苹果通透）"); styleButton(reset, false);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        rlp.topMargin = dp(8);
        reset.setLayoutParams(rlp);
        reset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                applySkin(0);
                Toast.makeText(MainActivity.this, "已恢复苹果通透", Toast.LENGTH_SHORT).show();
                if (dlgHolder[0] != null) dlgHolder[0].dismiss();
            }
        });
        form.addView(reset);

        refreshPreviewOnly(preview, cBg1, cBg2, cAlpha, cRadius);
        p1.addView(paletteRow(cBg1, preview, refresh));
        p2.addView(paletteRow(cBg2, preview, refresh));
        p3.addView(paletteRow(cAccent, preview, refresh));

        ScrollView sv = new ScrollView(this);
        sv.addView(form);
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("换皮肤")
                .setView(sv)
                .setNegativeButton("关闭", null)
                .show();
        dlgHolder[0] = dlg;
        if (dlg.getWindow() != null) {
            GradientDrawable gd = new GradientDrawable();
            gd.setColor(Color.argb(240, 255, 255, 255));
            gd.setCornerRadius(dp(24));
            dlg.getWindow().setBackgroundDrawable(gd);
        }
    }

    private void refreshPreviewOnly(TextView preview, int[] cBg1, int[] cBg2, int[] cAlpha, int[] cRadius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{cBg1[0], cBg2[0]});
        d.setCornerRadius(dp(Math.max(4, cRadius[0])));
        preview.setBackground(d);
        preview.setTextColor(isDark(cBg1[0]) && isDark(cBg2[0]) ? Color.WHITE : Color.BLACK);
        preview.setText("自定义预览 · 透明度 " + cAlpha[0] + " · 圆角 " + cRadius[0]);
    }

    private void showSkinPickerRefresh(LinearLayout form, int[] cBg1, int[] cBg2, int[] cAccent,
                                       TextView preview, Runnable refresh) {
        Object tag = form.getTag();
        if (tag instanceof LinearLayout[]) {
            LinearLayout[] ps = (LinearLayout[]) tag;
            ps[0].removeAllViews(); ps[0].addView(paletteRow(cBg1, preview, refresh));
            ps[1].removeAllViews(); ps[1].addView(paletteRow(cBg2, preview, refresh));
            ps[2].removeAllViews(); ps[2].addView(paletteRow(cAccent, preview, refresh));
        }
    }

    private void showEditor(final Event existing) {
        final Event e = existing == null ? new Event() : existing;
        final boolean isNew = existing == null;
        if (isNew) {
            e.id = System.currentTimeMillis();
            Calendar c = today();
            c.add(Calendar.DAY_OF_MONTH, 7);
            e.date = c.get(Calendar.YEAR) + "-" + (c.get(Calendar.MONTH) + 1) + "-" + c.get(Calendar.DAY_OF_MONTH);
        }

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        form.setPadding(pad, dp(8), pad, 0);

        form.addView(text("名称", 14, Color.GRAY, false));
        final EditText nameInput = new EditText(this);
        nameInput.setText(e.name);
        nameInput.setHint("例如：毕业答辩");
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT);
        form.addView(nameInput);

        form.addView(text("目标日期", 14, Color.GRAY, false));
        final Button dateBtn = new Button(this);
        final String[] dateHolder = {e.date};
        dateBtn.setText(fmt(parseDate(e.date))); styleButton(dateBtn, false);
        dateBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Calendar c = parseDate(dateHolder[0]);
                new DatePickerDialog(MainActivity.this,
                        new DatePickerDialog.OnDateSetListener() {
                            public void onDateSet(android.widget.DatePicker view, int y, int m, int d) {
                                dateHolder[0] = y + "-" + (m + 1) + "-" + d;
                                dateBtn.setText(fmt(parseDate(dateHolder[0])));
                            }
                        },
                        c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
            }
        });
        form.addView(dateBtn);

        form.addView(text("备注（可空）", 14, Color.GRAY, false));
        final EditText noteInput = new EditText(this);
        noteInput.setText(e.note);
        noteInput.setHint("备注");
        form.addView(noteInput);

        form.addView(text("颜色", 14, Color.GRAY, false));
        final RadioGroup colorGroup = new RadioGroup(this);
        colorGroup.setOrientation(RadioGroup.HORIZONTAL);
        for (int i = 0; i < COLOR_NAMES.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(COLOR_NAMES[i]);
            rb.setId(i + 100);
            rb.setTextColor(COLORS[i]);
            if (i == e.color) rb.setChecked(true);
            colorGroup.addView(rb);
        }
        form.addView(colorGroup);

        final CheckBox pinnedBox = new CheckBox(this);
        pinnedBox.setText("置顶（大数字显示）");
        pinnedBox.setChecked(e.pinned);
        form.addView(pinnedBox);

        final CheckBox repeatBox = new CheckBox(this);
        repeatBox.setText("每年重复（生日/节日）");
        repeatBox.setChecked(e.repeatYearly);
        form.addView(repeatBox);

        final CheckBox memorialBox = new CheckBox(this);
        memorialBox.setText("纪念日模式（数已过多少天）");
        memorialBox.setChecked(e.memorial);
        form.addView(memorialBox);

        ScrollView sv = new ScrollView(this);
        sv.addView(form);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(isNew ? "添加倒数日" : "编辑倒数日");
        builder.setView(sv);
        builder.setPositiveButton("保存", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                String name = nameInput.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(MainActivity.this, "名称不能为空", Toast.LENGTH_SHORT).show();
                    return;
                }
                e.name = name;
                e.date = dateHolder[0];
                e.note = noteInput.getText().toString().trim();
                int checked = colorGroup.getCheckedRadioButtonId();
                e.color = checked >= 100 ? checked - 100 : 0;
                e.pinned = pinnedBox.isChecked();
                e.repeatYearly = repeatBox.isChecked();
                e.memorial = memorialBox.isChecked();
                if (e.pinned) {
                    for (Event other : events) if (other != e) other.pinned = false;
                }
                if (isNew) events.add(e);
                save();
                render();
                Toast.makeText(MainActivity.this, "已保存", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        if (!isNew) {
            builder.setNeutralButton("删除", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("删除「" + e.name + "」？")
                            .setMessage("删了就没了，确认吗？")
                            .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d, int w) {
                                    events.remove(e);
                                    save();
                                    render();
                                    Toast.makeText(MainActivity.this, "已删除", Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton("取消", null)
                            .show();
                }
            });
        }
        AlertDialog dlg = builder.show();
        if (dlg.getWindow() != null) {
            GradientDrawable gd = new GradientDrawable();
            gd.setColor(Color.argb(235, 255, 255, 255));
            gd.setCornerRadius(dp(24));
            gd.setStroke(Math.max(1, dp(1)), Color.argb(200, 255, 255, 255));
            dlg.getWindow().setBackgroundDrawable(gd);
        }
    }

    private void load() {
        events.clear();
        SharedPreferences sp = getSharedPreferences("daoshuri", MODE_PRIVATE);
        String raw = sp.getString("events", "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Event e = new Event();
                e.id = o.optLong("id", i);
                e.name = o.optString("name", "");
                e.date = o.optString("date", "");
                e.note = o.optString("note", "");
                e.color = o.optInt("color", 0);
                e.pinned = o.optBoolean("pinned", false);
                e.repeatYearly = o.optBoolean("repeatYearly", false);
                e.memorial = o.optBoolean("memorial", false);
                events.add(e);
            }
        } catch (Exception ex) {
            // corrupted data -> start empty
        }
    }

    private void save() {
        try {
            JSONArray arr = new JSONArray();
            for (Event e : events) {
                JSONObject o = new JSONObject();
                o.put("id", e.id);
                o.put("name", e.name);
                o.put("date", e.date);
                o.put("note", e.note);
                o.put("color", e.color);
                o.put("pinned", e.pinned);
                o.put("repeatYearly", e.repeatYearly);
                o.put("memorial", e.memorial);
                arr.put(o);
            }
            getSharedPreferences("daoshuri", MODE_PRIVATE)
                    .edit().putString("events", arr.toString()).apply();
        } catch (Exception ex) {
            Toast.makeText(this, "保存失败", Toast.LENGTH_SHORT).show();
        }
    }

    private String httpGet(String urlStr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "dao-shu-ri-app");
        InputStream in = c.getInputStream();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        StringBuilder sb = new StringBuilder(); String line;
        while ((line = r.readLine()) != null) sb.append(line).append("\n");
        r.close();
        return sb.toString();
    }

    private void toast(final String msg) {
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            public void run() { Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show(); }
        });
    }

    private void checkUpdate() {
        Toast.makeText(this, "正在检查更新…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject o = new JSONObject(httpGet(UPDATE_URL));
                    final int code = o.optInt("versionCode", 0);
                    final String name = o.optString("versionName", "");
                    final String log = o.optString("changelog", "");
                    final String dl = o.optString("download_url", "");
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        public void run() {
                            if (code > VERSION_CODE) {
                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle("发现新版 v" + name)
                                        .setMessage(log)
                                        .setPositiveButton("下载安装", new DialogInterface.OnClickListener() {
                                            public void onClick(DialogInterface d, int w) { downloadAndInstall(dl); }
                                        })
                                        .setNegativeButton("以后再说", null).show();
                            } else {
                                Toast.makeText(MainActivity.this, "已是最新版 v" + VERSION_NAME, Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                } catch (Exception e) {
                    toast("检查更新失败，请检查网络后重试");
                }
            }
        }).start();
    }

    private void downloadAndInstall(final String dl) {
        Toast.makeText(this, "正在下载新版…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                try {
                    String body = httpGet(dl).trim();
                    byte[] apk;
                    if (dl.endsWith(".b64")) {
                        apk = Base64.decode(body, Base64.DEFAULT);
                    } else {
                        throw new Exception("unsupported");
                    }
                    File dir = new File(getCacheDir(), "update");
                    dir.mkdirs();
                    File f = new File(dir, "dao-shu-ri.apk");
                    FileOutputStream out = new FileOutputStream(f);
                    out.write(apk); out.close();
                    final Uri uri = Uri.parse("content://com.dongdong.daoshuri.fileprovider/update/dao-shu-ri.apk");
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        public void run() {
                            Intent i = new Intent(Intent.ACTION_VIEW);
                            i.setDataAndType(uri, "application/vnd.android.package-archive");
                            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                            try { startActivity(i); }
                            catch (Exception e) { Toast.makeText(MainActivity.this, "打开安装失败，请允许安装未知应用", Toast.LENGTH_LONG).show(); }
                        }
                    });
                } catch (Exception e) {
                    toast("下载新版失败，请检查网络后重试");
                }
            }
        }).start();
    }
}
