package com.dongdong.daoshuri;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;

public class MainActivity extends Activity {
    interface Act { void run(); }

    static class Event {
        long id; String name = ""; String date = ""; String note = "";
        int color = 0; boolean pinned = false; boolean repeatYearly = false;
        boolean memorial = false; String category = "生活";
        boolean archived = false; boolean hidden = false;
    }

    private static final int[] COLORS = {
            Color.rgb(66, 133, 244), Color.rgb(255, 140, 0), Color.rgb(255, 107, 107),
            Color.rgb(46, 204, 113), Color.rgb(155, 89, 182), Color.rgb(255, 45, 120),
            Color.rgb(2, 132, 199), Color.rgb(234, 88, 12)};
    private static final String[] COLOR_NAMES = {"蓝色", "橙色", "红色", "绿色", "紫色", "粉色", "天蓝", "深橙"};
    private static final String[] WEEK = {"星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"};

    static final int VERSION_CODE = 6;
    static final String VERSION_NAME = "2.1";
    static final String UPDATE_URL = "https://raw.githubusercontent.com/jiangyuan23/-/main/version.json";
    static final String CHANGELOG = "v2.1：卡片/按钮改透明玻璃，相册皮肤高清原图显示、遮罩更淡。\nv2.0 大更新：底部导航（倒数日/倒数本/我的）、首页双列卡片、倒数本分类（可新增）、日历视图、日期计算器、里程碑、归档与隐藏、事件库、农历显示、搜索；皮肤支持从相册选图作背景，可调遮罩浓度。\nv1.3：修复检查更新地址。\nv1.2：皮肤系统，7套内置+自定义。\nv1.1：苹果通透UI、检查更新。\nv1.0：首版。";

    private final ArrayList<Event> events = new ArrayList<Event>();
    private final ArrayList<String> categories = new ArrayList<String>();
    private LinearLayout root;          // scrollable content
    private LinearLayout navBar;
    private FrameLayout frame;
    private ImageView bgImage;
    private View bgOverlay;
    private int tab = 0;                // 0 home 1 books 2 mine
    private String filterCategory = null;
    private String searchQuery = "";
    private boolean showCalendar = false;
    private boolean showArchive = false;
    private int calYear, calMonth;
    private static final int REQ_PICK_IMAGE = 42;

    // ---- Skin ----
    static class Skin {
        String name; int bg1, bg2, bg3, accent, cardRgb, text, sub, alpha, radius;
        Skin(String n, int b1, int b2, int b3, int ac, int card, int tx, int sb, int al, int r) {
            name = n; bg1 = b1; bg2 = b2; bg3 = b3; accent = ac; cardRgb = card; text = tx; sub = sb; alpha = al; radius = r;
        }
    }
    private static int rgb(int r, int g, int b) { return Color.rgb(r, g, b); }
    private static final Skin[] SKINS = {
            new Skin("苹果通透", rgb(219,234,254), rgb(237,233,254), rgb(252,231,243), rgb(0,122,255), rgb(255,255,255), rgb(28,28,30), rgb(99,99,102), 68, 24),
            new Skin("深邃黑玻璃", rgb(8,10,24), rgb(28,28,48), rgb(10,40,60), rgb(10,132,255), rgb(40,42,58), rgb(245,245,247), rgb(174,174,178), 68, 24),
            new Skin("樱花粉", rgb(255,228,238), rgb(255,205,226), rgb(255,240,245), rgb(255,45,120), rgb(255,255,255), rgb(60,20,40), rgb(160,90,120), 68, 26),
            new Skin("海洋蓝", rgb(186,230,253), rgb(125,211,252), rgb(224,242,254), rgb(2,132,199), rgb(255,255,255), rgb(8,47,73), rgb(70,110,140), 68, 22),
            new Skin("落日橙", rgb(255,237,213), rgb(254,215,170), rgb(254,226,226), rgb(234,88,12), rgb(255,255,255), rgb(67,20,7), rgb(160,100,70), 68, 22),
            new Skin("薄荷绿", rgb(209,250,229), rgb(167,243,208), rgb(236,253,245), rgb(5,68,105), rgb(255,255,255), rgb(6,50,38), rgb(80,130,110), 150, 22),
            new Skin("紫梦幻", rgb(237,233,254), rgb(221,214,254), rgb(250,232,255), rgb(124,58,237), rgb(255,255,255), rgb(46,16,101), rgb(120,100,160), 68, 26),
    };
    private static final int[] PALETTE = {
            rgb(219,234,254), rgb(186,230,253), rgb(209,250,229), rgb(254,249,195),
            rgb(255,228,238), rgb(237,233,254), rgb(255,237,213), rgb(224,242,254),
            rgb(8,10,24), rgb(30,41,59), rgb(88,28,135), rgb(127,29,29),
            rgb(0,122,255), rgb(255,45,120), rgb(5,150,105), rgb(234,88,12),
            rgb(124,58,237), rgb(2,132,199), rgb(220,38,38), rgb(0,0,0)};
    private Skin curSkin = SKINS[0];
    private int skinIndex = 0;
    private boolean photoSkin = false;
    private int overlayAlpha = 25;

    private String skinName() {
        if (photoSkin) return "相册图片";
        return skinIndex == 7 ? "我的皮肤" : SKINS[skinIndex].name;
    }
    private boolean isDark(int c) { return (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) < 110; }

    private void loadSkin() {
        SharedPreferences sp = getSharedPreferences("daoshuri", MODE_PRIVATE);
        skinIndex = sp.getInt("skin_index", 0);
        photoSkin = sp.getBoolean("photo_skin", false);
        overlayAlpha = sp.getInt("overlay_alpha", 25);
        if (!sp.getBoolean("overlay_v21", false)) { if (overlayAlpha >= 90) overlayAlpha = 25; sp.edit().putInt("overlay_alpha", overlayAlpha).putBoolean("overlay_v21", true).apply(); }
        if (skinIndex == 7) {
            int b1 = sp.getInt("custom_bg1", SKINS[0].bg1);
            int b2 = sp.getInt("custom_bg2", SKINS[0].bg2);
            int ac = sp.getInt("custom_accent", SKINS[0].accent);
            int al = Math.min(sp.getInt("custom_alpha", 68), 110);
            int r = sp.getInt("custom_radius", 24);
            boolean dark = isDark(b1) && isDark(b2);
            curSkin = new Skin("我的皮肤", b1, b2, b2, ac, dark ? rgb(40,42,58) : rgb(255,255,255),
                    dark ? rgb(245,245,247) : rgb(28,28,30), dark ? rgb(174,174,178) : rgb(99,99,102), al, r);
        } else {
            if (skinIndex < 0 || skinIndex >= SKINS.length) skinIndex = 0;
            curSkin = SKINS[skinIndex];
        }
    }

    private File photoFile() { return new File(getFilesDir(), "skin_bg.jpg"); }

    private void applyBackground() {
        if (frame == null) return;
        if (photoSkin && photoFile().exists()) {
            Bitmap bmp = decodeHighRes(photoFile());
            if (bmp != null) {
                bgImage.setImageBitmap(bmp);
                bgImage.setVisibility(View.VISIBLE);
                bgOverlay.setVisibility(View.VISIBLE);
                bgOverlay.setBackgroundColor(Color.argb(overlayAlpha, 255, 255, 255));
                frame.setBackgroundColor(Color.WHITE);
                return;
            }
        }
        bgImage.setVisibility(View.GONE);
        bgOverlay.setVisibility(View.GONE);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{curSkin.bg1, curSkin.bg2, curSkin.bg3});
        frame.setBackground(bg);
    }

    /** Decode at full screen resolution (no blur): sample only down to display size, keep quality. */
    private Bitmap decodeHighRes(File f) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            int tw = getResources().getDisplayMetrics().widthPixels;
            int th = getResources().getDisplayMetrics().heightPixels;
            int sample = 1;
            while (o.outWidth / (sample * 2) >= tw && o.outHeight / (sample * 2) >= th) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            o2.inPreferredConfig = Bitmap.Config.ARGB_8888;
            o2.inDither = false;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
        } catch (Exception e) { return null; }
    }

    private void applySkin(int idx) {
        skinIndex = idx; photoSkin = false;
        getSharedPreferences("daoshuri", MODE_PRIVATE).edit()
                .putInt("skin_index", idx).putBoolean("photo_skin", false).apply();
        loadSkin(); applyBackground(); render();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        load(); loadSkin();
        Calendar t = today(); calYear = t.get(Calendar.YEAR); calMonth = t.get(Calendar.MONTH);

        frame = new FrameLayout(this);
        bgImage = new ImageView(this);
        bgImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frame.addView(bgImage, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        bgOverlay = new View(this);
        frame.addView(bgOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(24)); // 8pt grid (mobile-app-design)
        scroll.addView(root);
        main.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        main.addView(navBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(64)));
        frame.addView(main, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(frame);
        applyBackground();
        render();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try {
                InputStream in = getContentResolver().openInputStream(data.getData());
                OutputStream out = new FileOutputStream(photoFile());
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close(); out.close();
                photoSkin = true;
                getSharedPreferences("daoshuri", MODE_PRIVATE).edit().putBoolean("photo_skin", true).apply();
                applyBackground(); render();
                Toast.makeText(this, "已用相册图片作皮肤背景", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "图片导入失败，换一张试试", Toast.LENGTH_LONG).show();
            }
        }
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radiusDp));
        return d;
    }
    private GradientDrawable glass(int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        int a = photoSkin ? 48 : Math.min(curSkin.alpha, 95);
        d.setColor(Color.argb(a, Color.red(curSkin.cardRgb), Color.green(curSkin.cardRgb), Color.blue(curSkin.cardRgb)));
        d.setCornerRadius(dp(Math.max(4, curSkin.radius * radiusDp / 24)));
        d.setStroke(Math.max(1, dp(1)), Color.argb(200, 255, 255, 255));
        return d;
    }
    private void styleButton(Button b, boolean primary) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(primary ? Color.argb(215, Color.red(curSkin.accent), Color.green(curSkin.accent), Color.blue(curSkin.accent))
                : Color.argb(photoSkin ? 48 : Math.min(curSkin.alpha, 95), Color.red(curSkin.cardRgb), Color.green(curSkin.cardRgb), Color.blue(curSkin.cardRgb)));
        d.setCornerRadius(dp(Math.max(6, curSkin.radius / 2)));
        d.setStroke(Math.max(1, dp(1)), Color.argb(170, 255, 255, 255));
        b.setBackground(d);
        b.setTextColor(primary ? Color.WHITE : curSkin.accent);
        b.setShadowLayer(dp(2), 0, dp(1), Color.argb(photoSkin ? 150 : 60, 255, 255, 255));
        b.setAllCaps(false); b.setElevation(dp(2)); b.setMinHeight(dp(48)); // 48dp touch target
    }
    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        t.setShadowLayer(dp(2), 0, dp(1), Color.argb(photoSkin ? 160 : 70, 255, 255, 255));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    private Button btn(String s, boolean primary, final Act act) {
        Button b = new Button(this);
        b.setText(s); styleButton(b, primary);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { act.run(); }
        });
        return b;
    }
    private LinearLayout.LayoutParams lpMatch(int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(bottomDp);
        return lp;
    }
    private LinearLayout.LayoutParams lpWeight() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), 0, dp(3), 0);
        return lp;
    }

    // ---- dates ----
    private Calendar parseDate(String s) {
        try {
            String[] p = s.split("-");
            Calendar c = Calendar.getInstance(); c.clear();
            c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
            return c;
        } catch (Exception e) { return today(); }
    }
    private Calendar today() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c;
    }
    private int maxDay(int year, int month) {
        Calendar c = Calendar.getInstance(); c.clear(); c.set(year, month, 1);
        return c.getActualMaximum(Calendar.DAY_OF_MONTH);
    }
    private Calendar effectiveDate(Event e) {
        Calendar c = parseDate(e.date);
        if (e.repeatYearly && !e.memorial) {
            Calendar t = today();
            int month = c.get(Calendar.MONTH), day = c.get(Calendar.DAY_OF_MONTH);
            int year = t.get(Calendar.YEAR);
            c.clear(); c.set(year, month, Math.min(day, maxDay(year, month)));
            if (c.before(t)) { year++; c.clear(); c.set(year, month, Math.min(day, maxDay(year, month))); }
        }
        return c;
    }
    private long daysDiff(Event e) {
        return Math.round((effectiveDate(e).getTimeInMillis() - today().getTimeInMillis()) / 86400000.0);
    }
    private String fmt(Calendar c) {
        return new SimpleDateFormat("yyyy年M月d日", Locale.CHINA).format(c.getTime());
    }
    private String fmtShort(Calendar c) {
        return c.get(Calendar.YEAR) + "-" + (c.get(Calendar.MONTH) + 1) + "-" + c.get(Calendar.DAY_OF_MONTH)
                + " " + WEEK[c.get(Calendar.DAY_OF_WEEK) - 1];
    }

    // ---- lunar (system ICU Chinese calendar, accurate) ----
    private static final String[] LUNAR_MONTHS = {"正月","二月","三月","四月","五月","六月","七月","八月","九月","十月","冬月","腊月"};
    private static final String[] LUNAR_DAYS = {"初一","初二","初三","初四","初五","初六","初七","初八","初九","初十",
            "十一","十二","十三","十四","十五","十六","十七","十八","十九","二十",
            "廿一","廿二","廿三","廿四","廿五","廿六","廿七","廿八","廿九","三十"};
    private static final String[] STEMS = {"甲","乙","丙","丁","戊","己","庚","辛","壬","癸"};
    private static final String[] BRANCHES = {"子","丑","寅","卯","辰","巳","午","未","申","酉","戌","亥"};
    private String lunarStr(Calendar c) {
        try {
            android.icu.util.ChineseCalendar cc = new android.icu.util.ChineseCalendar();
            cc.setTimeInMillis(c.getTimeInMillis());
            int lunarYear = cc.get(android.icu.util.Calendar.EXTENDED_YEAR) - 2637;
            int month = cc.get(android.icu.util.Calendar.MONTH); // 0-based
            int day = cc.get(android.icu.util.Calendar.DAY_OF_MONTH);
            int leap = cc.get(android.icu.util.Calendar.IS_LEAP_MONTH);
            int idx = ((lunarYear - 4) % 60 + 60) % 60;
            String gz = STEMS[idx % 10] + BRANCHES[idx % 12];
            return gz + "年 " + (leap == 1 ? "闰" : "") + LUNAR_MONTHS[Math.max(0, Math.min(11, month))]
                    + " " + LUNAR_DAYS[Math.max(0, Math.min(29, day - 1))];
        } catch (Exception e) { return ""; }
    }

    private long sortKey(Event e) {
        long d = daysDiff(e);
        if (e.pinned) return -1000000L + (d >= 0 ? d : 100000L - d);
        return d >= 0 ? d : 100000L + (-d);
    }
    private ArrayList<Event> visibleEvents() {
        ArrayList<Event> list = new ArrayList<Event>();
        for (Event e : events) {
            if (e.archived || e.hidden) continue;
            if (filterCategory != null && !filterCategory.equals(e.category)) continue;
            if (!searchQuery.isEmpty() && !e.name.contains(searchQuery) && !e.note.contains(searchQuery)) continue;
            list.add(e);
        }
        Collections.sort(list, new Comparator<Event>() {
            public int compare(Event a, Event b) {
                long ka = sortKey(a), kb = sortKey(b);
                if (ka != kb) return ka < kb ? -1 : 1;
                return a.name.compareTo(b.name);
            }
        });
        return list;
    }

    // ---- render ----
    private void render() {
        root.removeAllViews();
        renderNav();
        if (showArchive) { renderArchive(); return; }
        if (tab == 0) renderHome();
        else if (tab == 1) renderBooks();
        else renderMine();
    }

    private void renderNav() {
        navBar.removeAllViews();
        navBar.setBackground(glass(0));
        navBar.setPadding(dp(8), dp(6), dp(8), dp(6));
        String[] labels = {"📅 倒数日", "📚 倒数本", "👤 我的"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setText(labels[i]); b.setAllCaps(false); b.setTextSize(15);
            if (tab == i && !showArchive) {
                b.setBackground(rounded(curSkin.accent, 16)); b.setTextColor(Color.WHITE);
            } else {
                b.setBackgroundColor(Color.TRANSPARENT); b.setTextColor(curSkin.sub);
            }
            b.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { tab = idx; showArchive = false; render(); }
            });
            navBar.addView(b);
        }
    }

    private LinearLayout header(String title, boolean showAdd) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = text(title, 32, curSkin.text, true); t.setLetterSpacing(-0.01f);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);
        if (showAdd) {
            Button add = btn("＋", true, new Act() { public void run() { showEditor(null); } });
            add.setTextSize(20);
            add.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
            row.addView(add);
        }
        row.setLayoutParams(lpMatch(6));
        return row;
    }

    private void renderHome() {
        root.addView(header(filterCategory == null ? "倒数日" : filterCategory, true));
        TextView sub = text(fmt(today()) + " · " + lunarStr(today()) + " · 重要的日子，一个都别忘", 13, curSkin.sub, false);
        sub.setLayoutParams(lpMatch(10));
        root.addView(sub);

        // search row
        LinearLayout srow = new LinearLayout(this);
        srow.setOrientation(LinearLayout.HORIZONTAL);
        final EditText search = new EditText(this);
        search.setHint("搜索日子…");
        search.setText(searchQuery);
        search.setTextColor(curSkin.text);
        search.setBackground(glass(16));
        search.setPadding(dp(12), dp(8), dp(12), dp(8));
        search.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        srow.addView(search);
        Button go = btn("搜索", true, new Act() {
            public void run() { searchQuery = search.getText().toString().trim(); render(); }
        });
        go.setLayoutParams(new LinearLayout.LayoutParams(dp(76), LinearLayout.LayoutParams.WRAP_CONTENT));
        srow.addView(go);
        if (!searchQuery.isEmpty() || filterCategory != null) {
            Button clear = btn("清除", false, new Act() {
                public void run() { searchQuery = ""; filterCategory = null; render(); }
            });
            clear.setLayoutParams(new LinearLayout.LayoutParams(dp(70), LinearLayout.LayoutParams.WRAP_CONTENT));
            srow.addView(clear);
        }
        srow.setLayoutParams(lpMatch(10));
        root.addView(srow);

        LinearLayout trow = new LinearLayout(this);
        trow.setOrientation(LinearLayout.HORIZONTAL);
        Button calBtn = btn(showCalendar ? "📅 收起日历" : "📅 日历", showCalendar, new Act() {
            public void run() { showCalendar = !showCalendar; render(); }
        });
        calBtn.setLayoutParams(lpWeight()); trow.addView(calBtn);
        Button skinBtn = btn("🎨 换皮肤", false, new Act() { public void run() { showSkinPicker(); } });
        skinBtn.setLayoutParams(lpWeight()); trow.addView(skinBtn);
        Button libBtn = btn("🧰 事件库", false, new Act() { public void run() { showEventLibrary(); } });
        libBtn.setLayoutParams(lpWeight()); trow.addView(libBtn);
        trow.setLayoutParams(lpMatch(12));
        root.addView(trow);

        if (showCalendar) renderCalendar();

        ArrayList<Event> list = visibleEvents();
        if (list.isEmpty()) {
            TextView empty = text("🌱 还没有日子\n点右上角 ＋ 添加，或去事件库一键添加", 15, curSkin.sub, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(30), 0, dp(30));
            root.addView(empty);
            return;
        }
        // two-column grid
        for (int i = 0; i < list.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(eventCard(list.get(i)));
            if (i + 1 < list.size()) row.addView(eventCard(list.get(i + 1)));
            else {
                View spacer = new View(this);
                spacer.setLayoutParams(lpWeight());
                row.addView(spacer);
            }
            row.setLayoutParams(lpMatch(10));
            root.addView(row);
        }
    }

    private View eventCard(final Event e) {
        long d = daysDiff(e);
        int color = COLORS[Math.abs(e.color) % COLORS.length];
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(glass(18));
        card.setElevation(dp(3));
        card.setLayoutParams(lpWeight());

        String verb = d == 0 ? "就是今天" : (d > 0 ? "还有" : "已经");
        TextView top = text((e.pinned ? "📌 " : "") + e.name + (d == 0 ? "" : verb), 15, Color.WHITE, true);
        top.setGravity(Gravity.CENTER);
        top.setPadding(dp(6), dp(8), dp(6), dp(8));
        GradientDrawable td = new GradientDrawable();
        td.setColor(Color.argb(195, Color.red(color), Color.green(color), Color.blue(color)));
        float r = dp(18);
        td.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        top.setBackground(td);
        card.addView(top);

        TextView num = text(String.valueOf(Math.abs(d)), 52, curSkin.text, true); num.setLetterSpacing(-0.02f);
        num.setGravity(Gravity.CENTER);
        num.setPadding(0, dp(10), 0, 0);
        card.addView(num);
        TextView unit = text(d == 0 ? "🎉 就是今天" : "天", 13, curSkin.sub, false);
        unit.setGravity(Gravity.CENTER);
        card.addView(unit);

        Calendar eff = effectiveDate(e);
        TextView date = text(fmtShort(eff), 12, curSkin.sub, false);
        date.setGravity(Gravity.CENTER);
        date.setPadding(dp(4), dp(8), dp(4), 0);
        card.addView(date);
        TextView lunar = text(lunarStr(eff), 12, curSkin.sub, false);
        lunar.setGravity(Gravity.CENTER);
        lunar.setPadding(dp(4), 0, dp(4), dp(12));
        card.addView(lunar);

        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showEditor(e); }
        });
        return card;
    }

    private void renderCalendar() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(glass(18));
        box.setPadding(dp(12), dp(10), dp(12), dp(12));
        box.setLayoutParams(lpMatch(12));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        Button prev = btn("‹", false, new Act() {
            public void run() { calMonth--; if (calMonth < 0) { calMonth = 11; calYear--; } render(); }
        });
        prev.setLayoutParams(new LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT));
        head.addView(prev);
        TextView title = text(calYear + "年" + (calMonth + 1) + "月", 17, curSkin.text, true);
        title.setGravity(Gravity.CENTER);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(title);
        Button next = btn("›", false, new Act() {
            public void run() { calMonth++; if (calMonth > 11) { calMonth = 0; calYear++; } render(); }
        });
        next.setLayoutParams(new LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT));
        head.addView(next);
        box.addView(head);

        String[] heads = {"日", "一", "二", "三", "四", "五", "六"};
        LinearLayout hrow = new LinearLayout(this);
        hrow.setOrientation(LinearLayout.HORIZONTAL);
        for (String h : heads) {
            TextView tv = text(h, 13, curSkin.sub, true);
            tv.setGravity(Gravity.CENTER);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            hrow.addView(tv);
        }
        box.addView(hrow);

        Calendar first = Calendar.getInstance(); first.clear(); first.set(calYear, calMonth, 1);
        int startDow = first.get(Calendar.DAY_OF_WEEK) - 1;
        int daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        Calendar t = today();
        int cell = 0;
        LinearLayout row = null;
        for (int i = 0; i < startDow + daysInMonth; i++) {
            if (cell % 7 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                box.addView(row);
            }
            cell++;
            if (i < startDow) {
                View v = new View(this);
                v.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1f));
                row.addView(v);
                continue;
            }
            final int day = i - startDow + 1;
            final ArrayList<Event> dayEvents = new ArrayList<Event>();
            for (Event e : events) {
                if (e.archived || e.hidden) continue;
                Calendar eff = effectiveDate(e);
                if (eff.get(Calendar.YEAR) == calYear && eff.get(Calendar.MONTH) == calMonth
                        && eff.get(Calendar.DAY_OF_MONTH) == day) dayEvents.add(e);
            }
            boolean isToday = t.get(Calendar.YEAR) == calYear && t.get(Calendar.MONTH) == calMonth
                    && t.get(Calendar.DAY_OF_MONTH) == day;
            TextView tv = text(day + (dayEvents.isEmpty() ? "" : "\n●"), 14,
                    isToday ? Color.WHITE : (dayEvents.isEmpty() ? curSkin.text : curSkin.accent), isToday || !dayEvents.isEmpty());
            tv.setGravity(Gravity.CENTER);
            if (isToday) tv.setBackground(rounded(curSkin.accent, 12));
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1f));
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (dayEvents.isEmpty()) {
                        Toast.makeText(MainActivity.this, calYear + "年" + (calMonth + 1) + "月" + day + "日 没有日子", Toast.LENGTH_SHORT).show();
                    } else {
                        StringBuilder sb = new StringBuilder();
                        for (Event e : dayEvents) sb.append("• ").append(e.name).append("（").append(e.category).append("）\n");
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle((calMonth + 1) + "月" + day + "日")
                                .setMessage(sb.toString().trim())
                                .setPositiveButton("知道了", null).show();
                    }
                }
            });
            row.addView(tv);
        }
        root.addView(box);
    }

    private int countIn(String cat) {
        int n = 0;
        for (Event e : events) if (!e.archived && !e.hidden && (cat == null || cat.equals(e.category))) n++;
        return n;
    }
    private String nearestIn(String cat) {
        Event best = null; long bestD = Long.MAX_VALUE;
        for (Event e : events) {
            if (e.archived || e.hidden) continue;
            if (cat != null && !cat.equals(e.category)) continue;
            long d = daysDiff(e);
            if (d >= 0 && d < bestD) { bestD = d; best = e; }
        }
        if (best == null) return "";
        return best.name + (bestD == 0 ? " 就是今天" : " 还有" + bestD + "天");
    }

    private void renderBooks() {
        root.addView(header("倒数本", true));
        // book covers row
        LinearLayout covers = new LinearLayout(this);
        covers.setOrientation(LinearLayout.HORIZONTAL);
        covers.setLayoutParams(lpMatch(14));
        covers.addView(bookCover("＋\n新倒数本", Color.rgb(255,255,255), curSkin.accent, new Act() {
            public void run() { showAddCategory(); }
        }));
        int ci = 0;
        for (final String cat : categories) {
            if (ci >= 3) break;
            covers.addView(bookCover(cat + "\n" + countIn(cat), COLORS[ci % COLORS.length], Color.WHITE, new Act() {
                public void run() { filterCategory = cat; tab = 0; render(); }
            }));
            ci++;
        }
        root.addView(covers);

        root.addView(bookRow("🌍 全部", countIn(null), nearestIn(null), null));
        for (final String cat : categories) {
            root.addView(bookRow("📖 " + cat, countIn(cat), nearestIn(cat), cat));
        }

        TextView tools = text("工具", 17, curSkin.text, true);
        tools.setPadding(0, dp(14), 0, dp(8));
        root.addView(tools);
        LinearLayout r1 = new LinearLayout(this); r1.setOrientation(LinearLayout.HORIZONTAL);
        Button calc = btn("🧮 日期计算器", false, new Act() { public void run() { showCalculator(); } });
        calc.setLayoutParams(lpWeight()); r1.addView(calc);
        Button mile = btn("⭐ 里程碑", false, new Act() { public void run() { showMilestones(); } });
        mile.setLayoutParams(lpWeight()); r1.addView(mile);
        r1.setLayoutParams(lpMatch(10));
        root.addView(r1);
        LinearLayout r2 = new LinearLayout(this); r2.setOrientation(LinearLayout.HORIZONTAL);
        Button lib = btn("🧰 事件库", false, new Act() { public void run() { showEventLibrary(); } });
        lib.setLayoutParams(lpWeight()); r2.addView(lib);
        Button arch = btn("🗄 归档与隐藏", false, new Act() {
            public void run() { showArchive = true; render(); }
        });
        arch.setLayoutParams(lpWeight()); r2.addView(arch);
        r2.setLayoutParams(lpMatch(10));
        root.addView(r2);
        Button addCat = btn("＋ 新增分类", true, new Act() { public void run() { showAddCategory(); } });
        addCat.setLayoutParams(lpMatch(10));
        root.addView(addCat);
    }

    private View bookCover(String label, int bg, int fg, final Act act) {
        TextView tv = text(label, 16, fg, true);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(rounded(Color.argb(175, Color.red(bg), Color.green(bg), Color.blue(bg)), 14));
        tv.setElevation(dp(3));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(104), 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        tv.setLayoutParams(lp);
        tv.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { act.run(); }
        });
        return tv;
    }

    private View bookRow(String label, int count, String nearest, final String cat) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(glass(16));
        row.setPadding(dp(14), dp(14), dp(14), dp(14));
        row.setLayoutParams(lpMatch(8));
        TextView name = text(label + "  " + count, 16, curSkin.text, true);
        name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(name);
        TextView near = text(nearest, 13, curSkin.sub, false);
        row.addView(near);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { filterCategory = cat; tab = 0; render(); }
        });
        return row;
    }

    private void showAddCategory() {
        final EditText input = new EditText(this);
        input.setHint("分类名称，例如：学习");
        new AlertDialog.Builder(this).setTitle("新增倒数本分类").setView(input)
                .setPositiveButton("添加", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String name = input.getText().toString().trim();
                        if (name.isEmpty()) return;
                        if (categories.contains(name)) {
                            Toast.makeText(MainActivity.this, "已有这个分类", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        categories.add(name); saveCategories(); render();
                        Toast.makeText(MainActivity.this, "已添加分类：" + name, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    private void renderArchive() {
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        Button back = btn("‹ 返回", false, new Act() {
            public void run() { showArchive = false; render(); }
        });
        head.addView(back);
        TextView t = text("归档与隐藏", 22, curSkin.text, true);
        t.setPadding(dp(12), 0, 0, 0);
        head.addView(t);
        head.setLayoutParams(lpMatch(12));
        root.addView(head);

        boolean any = false;
        for (final Event e : events) {
            if (!e.archived && !e.hidden) continue;
            any = true;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(glass(16));
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            row.setLayoutParams(lpMatch(8));
            TextView name = text(e.name + "（" + (e.archived ? "已归档" : "已隐藏") + "）\n" + fmtShort(effectiveDate(e)), 15, curSkin.text, false);
            name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(name);
            Button restore = btn("恢复", true, new Act() {
                public void run() { e.archived = false; e.hidden = false; save(); render(); }
            });
            row.addView(restore);
            root.addView(row);
        }
        if (!any) {
            TextView empty = text("没有归档或隐藏的日子。编辑日子时可勾选归档/隐藏。", 15, curSkin.sub, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(30), 0, dp(30));
            root.addView(empty);
        }
    }

    private void renderMine() {
        root.addView(header("我的", false));
        LinearLayout profile = new LinearLayout(this);
        profile.setOrientation(LinearLayout.VERTICAL);
        profile.setGravity(Gravity.CENTER_HORIZONTAL);
        profile.setBackground(glass(20));
        profile.setPadding(dp(18), dp(20), dp(18), dp(20));
        profile.setLayoutParams(lpMatch(14));
        TextView avatar = text("东", 30, Color.WHITE, true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(rounded(curSkin.accent, 36));
        avatar.setLayoutParams(new LinearLayout.LayoutParams(dp(72), dp(72)));
        profile.addView(avatar);
        TextView name = text("东东", 20, curSkin.text, true);
        name.setPadding(0, dp(10), 0, 0);
        profile.addView(name);
        TextView info = text("共 " + countIn(null) + " 个日子 · " + categories.size() + " 个倒数本 · 皮肤：" + skinName(), 13, curSkin.sub, false);
        info.setPadding(0, dp(4), 0, 0);
        profile.addView(info);
        root.addView(profile);

        Button skin = btn("🎨 换皮肤（当前：" + skinName() + "）", false, new Act() { public void run() { showSkinPicker(); } });
        skin.setLayoutParams(lpMatch(10)); root.addView(skin);
        Button photo = btn("🖼 从相册选图作皮肤", false, new Act() { public void run() { pickPhoto(); } });
        photo.setLayoutParams(lpMatch(10)); root.addView(photo);
        Button lib = btn("🧰 事件库", false, new Act() { public void run() { showEventLibrary(); } });
        lib.setLayoutParams(lpMatch(10)); root.addView(lib);
        Button calc = btn("🧮 日期计算器", false, new Act() { public void run() { showCalculator(); } });
        calc.setLayoutParams(lpMatch(10)); root.addView(calc);
        Button mile = btn("⭐ 里程碑", false, new Act() { public void run() { showMilestones(); } });
        mile.setLayoutParams(lpMatch(10)); root.addView(mile);
        Button arch = btn("🗄 归档与隐藏", false, new Act() {
            public void run() { showArchive = true; render(); }
        });
        arch.setLayoutParams(lpMatch(10)); root.addView(arch);

        TextView ver = text("当前版本 v" + VERSION_NAME, 13, curSkin.sub, false);
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(0, dp(10), 0, dp(6));
        root.addView(ver);
        LinearLayout urow = new LinearLayout(this);
        urow.setOrientation(LinearLayout.HORIZONTAL);
        Button upd = btn("检查更新", true, new Act() { public void run() { checkUpdate(); } });
        upd.setLayoutParams(lpWeight()); urow.addView(upd);
        Button log = btn("更新日志", false, new Act() {
            public void run() {
                new AlertDialog.Builder(MainActivity.this).setTitle("更新日志")
                        .setMessage(CHANGELOG).setPositiveButton("知道了", null).show();
            }
        });
        log.setLayoutParams(lpWeight()); urow.addView(log);
        root.addView(urow);
    }

    private void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, "选择皮肤图片"), REQ_PICK_IMAGE);
        } catch (Exception e) {
            Toast.makeText(this, "打不开相册选择器", Toast.LENGTH_LONG).show();
        }
    }

    // ---- tools ----
    private void showCalculator() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(10), dp(20), dp(10));
        final Calendar[] a = {today()};
        final Calendar[] b = {today()};
        final TextView result = text("", 16, Color.rgb(28,28,30), true);
        result.setPadding(0, dp(12), 0, 0);
        final Button aBtn = new Button(this);
        final Button bBtn = new Button(this);
        final EditText nInput = new EditText(this);
        nInput.setHint("天数，例如 100");
        nInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        final Runnable refresh = new Runnable() {
            public void run() {
                aBtn.setText("日期 A：" + fmt(a[0]));
                bBtn.setText("日期 B：" + fmt(b[0]));
                long diff = Math.round((b[0].getTimeInMillis() - a[0].getTimeInMillis()) / 86400000.0);
                String s = "A 到 B 相差 " + diff + " 天";
                try {
                    int n = Integer.parseInt(nInput.getText().toString().trim());
                    Calendar plus = (Calendar) a[0].clone(); plus.add(Calendar.DAY_OF_MONTH, n);
                    Calendar minus = (Calendar) a[0].clone(); minus.add(Calendar.DAY_OF_MONTH, -n);
                    s += "\nA + " + n + " 天 = " + fmt(plus) + " " + WEEK[plus.get(Calendar.DAY_OF_WEEK) - 1];
                    s += "\nA - " + n + " 天 = " + fmt(minus) + " " + WEEK[minus.get(Calendar.DAY_OF_WEEK) - 1];
                } catch (Exception ignored) {}
                result.setText(s);
            }
        };
        styleButton(aBtn, false); styleButton(bBtn, false);
        aBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pickDate(a[0], new Act() { public void run() { refresh.run(); } }, a); }
        });
        bBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pickDate(b[0], new Act() { public void run() { refresh.run(); } }, b); }
        });
        form.addView(aBtn); form.addView(bBtn);
        form.addView(text("加减天数（填了自动算）", 13, Color.GRAY, false));
        form.addView(nInput);
        Button calc = btn("计算", true, new Act() { public void run() { refresh.run(); } });
        form.addView(calc);
        form.addView(result);
        refresh.run();
        new AlertDialog.Builder(this).setTitle("日期计算器").setView(form)
                .setPositiveButton("关闭", null).show();
    }

    private void pickDate(Calendar cur, final Act after, final Calendar[] holder) {
        new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            public void onDateSet(android.widget.DatePicker view, int y, int m, int d) {
                Calendar c = Calendar.getInstance(); c.clear(); c.set(y, m, d);
                holder[0] = c;
                after.run();
            }
        }, cur.get(Calendar.YEAR), cur.get(Calendar.MONTH), cur.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showMilestones() {
        long[] marks = {100, 200, 365, 500, 1000, 2000, 3000, 5000, 10000, 20000, 30000};
        StringBuilder sb = new StringBuilder();
        boolean any = false;
        for (Event e : events) {
            if (e.archived || e.hidden) continue;
            Calendar start = parseDate(e.date);
            long elapsed = Math.round((today().getTimeInMillis() - start.getTimeInMillis()) / 86400000.0);
            if (elapsed < 0) continue;
            any = true;
            sb.append("⭐ ").append(e.name).append("：已 ").append(elapsed).append(" 天\n");
            for (long m : marks) {
                if (m > elapsed) {
                    Calendar when = (Calendar) start.clone();
                    when.add(Calendar.DAY_OF_MONTH, (int) m);
                    sb.append("   下一个里程碑 ").append(m).append(" 天：")
                            .append(fmt(when)).append("（还有 ").append(m - elapsed).append(" 天）\n");
                    break;
                }
            }
        }
        if (!any) sb.append("还没有已开始的日子。添加纪念日（例如出生日）后，这里会算 100/1000/10000 天里程碑。");
        new AlertDialog.Builder(this).setTitle("里程碑")
                .setMessage(sb.toString().trim())
                .setPositiveButton("知道了", null).show();
    }

    private void showEventLibrary() {
        final String[][] presets = {
                {"元旦", "1", "1", "生活"}, {"情人节", "2", "14", "纪念日"},
                {"妇女节", "3", "8", "生活"}, {"植树节", "3", "12", "生活"},
                {"劳动节", "5", "1", "生活"}, {"儿童节", "6", "1", "生活"},
                {"建党节", "7", "1", "生活"}, {"建军节", "8", "1", "生活"},
                {"教师节", "9", "10", "工作"}, {"国庆节", "10", "1", "生活"},
                {"圣诞节", "12", "25", "生活"}, {"我的生日", "12", "25", "纪念日"},
        };
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(8), dp(18), dp(8));
        final AlertDialog[] holder = new AlertDialog[1];
        for (int i = 0; i < presets.length; i++) {
            final String[] p = presets[i];
            boolean exists = false;
            for (Event e : events) if (e.name.equals(p[0])) exists = true;
            Button b = new Button(this);
            b.setText((exists ? "✓ 已添加 " : "＋ ") + p[0] + "（" + p[1] + "月" + p[2] + "日 · " + p[3] + "）");
            styleButton(b, false);
            b.setEnabled(!exists);
            LinearLayout.LayoutParams lp = lpMatch(8);
            b.setLayoutParams(lp);
            final int colorIdx = i;
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Event e = new Event();
                    e.id = System.currentTimeMillis();
                    e.name = p[0];
                    e.date = today().get(Calendar.YEAR) + "-" + p[1] + "-" + p[2];
                    e.category = p[3];
                    e.color = colorIdx % COLORS.length;
                    e.repeatYearly = true;
                    events.add(e); save(); render();
                    Toast.makeText(MainActivity.this, "已添加：" + p[0], Toast.LENGTH_SHORT).show();
                    if (holder[0] != null) holder[0].dismiss();
                }
            });
            form.addView(b);
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(form);
        holder[0] = new AlertDialog.Builder(this).setTitle("事件库（一键添加）")
                .setView(sv).setNegativeButton("关闭", null).show();
    }

    // ---- editor ----
    private void showEditor(final Event existing) {
        final Event e = existing == null ? new Event() : existing;
        final boolean isNew = existing == null;
        if (isNew) {
            e.id = System.currentTimeMillis();
            Calendar c = today(); c.add(Calendar.DAY_OF_MONTH, 7);
            e.date = c.get(Calendar.YEAR) + "-" + (c.get(Calendar.MONTH) + 1) + "-" + c.get(Calendar.DAY_OF_MONTH);
            if (filterCategory != null) e.category = filterCategory;
        }
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);

        form.addView(text("名称", 14, Color.GRAY, false));
        final EditText nameInput = new EditText(this);
        nameInput.setText(e.name); nameInput.setHint("例如：毕业答辩");
        form.addView(nameInput);

        form.addView(text("目标日期", 14, Color.GRAY, false));
        final String[] dateHolder = {e.date};
        final Button dateBtn = new Button(this);
        dateBtn.setText(fmt(parseDate(e.date)) + " · " + lunarStr(parseDate(e.date)));
        styleButton(dateBtn, false);
        dateBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Calendar c = parseDate(dateHolder[0]);
                new DatePickerDialog(MainActivity.this, new DatePickerDialog.OnDateSetListener() {
                    public void onDateSet(android.widget.DatePicker view, int y, int m, int d) {
                        dateHolder[0] = y + "-" + (m + 1) + "-" + d;
                        dateBtn.setText(fmt(parseDate(dateHolder[0])) + " · " + lunarStr(parseDate(dateHolder[0])));
                    }
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
            }
        });
        form.addView(dateBtn);

        form.addView(text("倒数本分类", 14, Color.GRAY, false));
        final RadioGroup catGroup = new RadioGroup(this);
        catGroup.setOrientation(RadioGroup.HORIZONTAL);
        for (int i = 0; i < categories.size(); i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(categories.get(i)); rb.setId(i + 200);
            if (categories.get(i).equals(e.category)) rb.setChecked(true);
            catGroup.addView(rb);
        }
        form.addView(catGroup);

        form.addView(text("备注（可空）", 14, Color.GRAY, false));
        final EditText noteInput = new EditText(this);
        noteInput.setText(e.note); noteInput.setHint("备注");
        form.addView(noteInput);

        form.addView(text("卡片颜色", 14, Color.GRAY, false));
        final RadioGroup colorGroup = new RadioGroup(this);
        colorGroup.setOrientation(RadioGroup.HORIZONTAL);
        for (int i = 0; i < COLOR_NAMES.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(COLOR_NAMES[i]); rb.setId(i + 100);
            rb.setTextColor(COLORS[i]);
            if (i == Math.abs(e.color) % COLORS.length) rb.setChecked(true);
            colorGroup.addView(rb);
        }
        form.addView(colorGroup);

        final CheckBox pinnedBox = check("置顶", e.pinned); form.addView(pinnedBox);
        final CheckBox repeatBox = check("每年重复（生日/节日）", e.repeatYearly); form.addView(repeatBox);
        final CheckBox memorialBox = check("纪念日模式（数已过多少天）", e.memorial); form.addView(memorialBox);
        final CheckBox archivedBox = check("归档（不在首页显示）", e.archived); form.addView(archivedBox);
        final CheckBox hiddenBox = check("隐藏", e.hidden); form.addView(hiddenBox);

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
                e.name = name; e.date = dateHolder[0];
                e.note = noteInput.getText().toString().trim();
                int cc = colorGroup.getCheckedRadioButtonId();
                e.color = cc >= 100 ? cc - 100 : 0;
                int cat = catGroup.getCheckedRadioButtonId();
                if (cat >= 200 && cat - 200 < categories.size()) e.category = categories.get(cat - 200);
                e.pinned = pinnedBox.isChecked();
                e.repeatYearly = repeatBox.isChecked();
                e.memorial = memorialBox.isChecked();
                e.archived = archivedBox.isChecked();
                e.hidden = hiddenBox.isChecked();
                if (e.pinned) for (Event o : events) if (o != e) o.pinned = false;
                if (isNew) events.add(e);
                save(); render();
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
                                    events.remove(e); save(); render();
                                    Toast.makeText(MainActivity.this, "已删除", Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton("取消", null).show();
                }
            });
        }
        builder.show();
    }
    private CheckBox check(String label, boolean val) {
        CheckBox c = new CheckBox(this);
        c.setText(label); c.setChecked(val);
        return c;
    }

    // ---- skin picker ----
    private void showSkinPicker() {
        final SharedPreferences sp = getSharedPreferences("daoshuri", MODE_PRIVATE);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), dp(8));
        final AlertDialog[] holder = new AlertDialog[1];

        Button photo = btn("🖼 从相册选图作皮肤背景", true, new Act() {
            public void run() {
                if (holder[0] != null) holder[0].dismiss();
                pickPhoto();
            }
        });
        photo.setLayoutParams(lpMatch(8));
        form.addView(photo);
        if (photoSkin) {
            form.addView(text("遮罩浓度（左淡右浓，保证文字看得清）", 13, Color.GRAY, false));
            SeekBar overlay = new SeekBar(this);
            overlay.setMax(200);
            overlay.setProgress(Math.max(0, Math.min(200, overlayAlpha)));
            overlay.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                    overlayAlpha = p;
                    sp.edit().putInt("overlay_alpha", p).apply();
                    applyBackground();
                }
                public void onStartTrackingTouch(SeekBar sb) {}
                public void onStopTrackingTouch(SeekBar sb) { render(); }
            });
            form.addView(overlay);
            Button remove = btn("移除图片皮肤，恢复渐变", false, new Act() {
                public void run() {
                    photoSkin = false;
                    sp.edit().putBoolean("photo_skin", false).apply();
                    applyBackground(); render();
                    if (holder[0] != null) holder[0].dismiss();
                }
            });
            remove.setLayoutParams(lpMatch(8));
            form.addView(remove);
        }

        form.addView(text("内置皮肤（点一下立即切换）", 15, Color.rgb(28,28,30), true));
        for (int i = 0; i < SKINS.length; i++) {
            final int idx = i;
            Skin sk = SKINS[i];
            Button b = new Button(this);
            b.setText((!photoSkin && skinIndex == idx ? "✓ " : "") + sk.name);
            b.setTextColor(sk.text); b.setAllCaps(false);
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
                    if (holder[0] != null) holder[0].dismiss();
                }
            });
            form.addView(b);
        }

        // custom skin
        final int[] cBg1 = {sp.getInt("custom_bg1", curSkin.bg1)};
        final int[] cBg2 = {sp.getInt("custom_bg2", curSkin.bg2)};
        final int[] cAccent = {sp.getInt("custom_accent", curSkin.accent)};
        final int[] cAlpha = {Math.min(sp.getInt("custom_alpha", 68), 110)};
        final int[] cRadius = {sp.getInt("custom_radius", 24)};
        TextView cust = text("自定义我的皮肤", 15, Color.rgb(28,28,30), true);
        cust.setPadding(0, dp(16), 0, dp(4));
        form.addView(cust);
        final TextView preview = text("自定义预览", 15, Color.BLACK, true);
        preview.setGravity(Gravity.CENTER);
        preview.setPadding(0, dp(16), 0, dp(16));
        form.addView(preview);
        final LinearLayout[] palettes = new LinearLayout[3];
        String[] palLabels = {"背景色 1", "背景色 2", "强调色"};
        final int[][] holders = {cBg1, cBg2, cAccent};
        final Runnable[] refreshRef = new Runnable[1];
        refreshRef[0] = new Runnable() {
            public void run() {
                GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[]{cBg1[0], cBg2[0]});
                d.setCornerRadius(dp(Math.max(4, cRadius[0])));
                preview.setBackground(d);
                preview.setTextColor(isDark(cBg1[0]) && isDark(cBg2[0]) ? Color.WHITE : Color.BLACK);
                preview.setText("自定义预览 · 透明度 " + cAlpha[0] + " · 圆角 " + cRadius[0]);
                for (int i = 0; i < 3; i++) {
                    if (palettes[i] != null) {
                        palettes[i].removeAllViews();
                        palettes[i].addView(paletteRow(holders[i], refreshRef[0]));
                    }
                }
            }
        };
        for (int i = 0; i < 3; i++) {
            form.addView(text(palLabels[i], 13, Color.GRAY, false));
            palettes[i] = new LinearLayout(this);
            palettes[i].setOrientation(LinearLayout.VERTICAL);
            palettes[i].addView(paletteRow(holders[i], refreshRef[0]));
            form.addView(palettes[i]);
        }
        form.addView(text("卡片透明度", 13, Color.GRAY, false));
        SeekBar alphaBar = new SeekBar(this);
        alphaBar.setMax(200); alphaBar.setProgress(Math.max(0, Math.min(200, cAlpha[0] - 30)));
        alphaBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean u) { cAlpha[0] = p + 30; refreshRef[0].run(); }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        form.addView(alphaBar);
        form.addView(text("圆角大小", 13, Color.GRAY, false));
        SeekBar radiusBar = new SeekBar(this);
        radiusBar.setMax(40); radiusBar.setProgress(Math.max(0, Math.min(40, cRadius[0])));
        radiusBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean u) { cRadius[0] = p; refreshRef[0].run(); }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        form.addView(radiusBar);
        refreshRef[0].run();

        Button saveMine = btn("保存为我的皮肤并应用", true, new Act() {
            public void run() {
                sp.edit().putInt("custom_bg1", cBg1[0]).putInt("custom_bg2", cBg2[0])
                        .putInt("custom_accent", cAccent[0]).putInt("custom_alpha", cAlpha[0])
                        .putInt("custom_radius", cRadius[0]).apply();
                applySkin(7);
                Toast.makeText(MainActivity.this, "我的皮肤已保存并应用", Toast.LENGTH_SHORT).show();
                if (holder[0] != null) holder[0].dismiss();
            }
        });
        saveMine.setLayoutParams(lpMatch(8));
        form.addView(saveMine);

        ScrollView sv = new ScrollView(this);
        sv.addView(form);
        holder[0] = new AlertDialog.Builder(this).setTitle("换皮肤")
                .setView(sv).setNegativeButton("关闭", null).show();
    }

    private LinearLayout paletteRow(final int[] holder, final Runnable refresh) {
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

    // ---- persistence ----
    private void load() {
        events.clear(); categories.clear();
        SharedPreferences sp = getSharedPreferences("daoshuri", MODE_PRIVATE);
        try {
            JSONArray cats = new JSONArray(sp.getString("categories", "[]"));
            for (int i = 0; i < cats.length(); i++) categories.add(cats.getString(i));
        } catch (Exception ignored) {}
        if (categories.isEmpty()) {
            categories.add("生活"); categories.add("工作"); categories.add("纪念日");
        }
        try {
            JSONArray arr = new JSONArray(sp.getString("events", "[]"));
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
                e.category = o.optString("category", "生活");
                e.archived = o.optBoolean("archived", false);
                e.hidden = o.optBoolean("hidden", false);
                if (!categories.contains(e.category)) categories.add(e.category);
                events.add(e);
            }
        } catch (Exception ignored) {}
    }
    private void saveCategories() {
        try {
            JSONArray cats = new JSONArray();
            for (String c : categories) cats.put(c);
            getSharedPreferences("daoshuri", MODE_PRIVATE).edit()
                    .putString("categories", cats.toString()).apply();
        } catch (Exception ignored) {}
    }
    private void save() {
        try {
            JSONArray arr = new JSONArray();
            for (Event e : events) {
                JSONObject o = new JSONObject();
                o.put("id", e.id); o.put("name", e.name); o.put("date", e.date);
                o.put("note", e.note); o.put("color", e.color);
                o.put("pinned", e.pinned); o.put("repeatYearly", e.repeatYearly);
                o.put("memorial", e.memorial); o.put("category", e.category);
                o.put("archived", e.archived); o.put("hidden", e.hidden);
                arr.put(o);
            }
            getSharedPreferences("daoshuri", MODE_PRIVATE).edit()
                    .putString("events", arr.toString()).apply();
            saveCategories();
        } catch (Exception ex) {
            Toast.makeText(this, "保存失败", Toast.LENGTH_SHORT).show();
        }
    }

    // ---- update ----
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
                    if (!dl.endsWith(".b64")) throw new Exception("unsupported");
                    byte[] apk = Base64.decode(body, Base64.DEFAULT);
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
                            catch (Exception e) {
                                Toast.makeText(MainActivity.this, "打开安装失败，请允许安装未知应用", Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                } catch (Exception e) {
                    toast("下载新版失败，请检查网络后重试");
                }
            }
        }).start();
    }
}
