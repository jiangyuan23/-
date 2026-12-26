package com.dongdong.daoshuri;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.widget.ProgressBar;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.MediaRecorder;
import android.content.ContentValues;
import android.provider.MediaStore;
import android.os.Build;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.WindowManager;
import android.content.res.Configuration;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.NumberPicker;
import android.widget.SeekBar;
import android.widget.Switch;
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
import java.security.MessageDigest;
import java.security.SecureRandom;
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
        int repeatMode = 0; //0无 1每周 2每月 3每年 4农历每年
        int monthEndRule = 0; //每月/每年无该日时：0提前到当月最后一天 1顺延到下月1日
        int remindDays = -1; // -1关 0当天 1提前1天
        String bgPath = ""; long createdAt = 0;
    }

    private static final int[] COLORS = {
            Color.rgb(66, 133, 244), Color.rgb(255, 140, 0), Color.rgb(255, 107, 107),
            Color.rgb(46, 204, 113), Color.rgb(155, 89, 182), Color.rgb(255, 45, 120),
            Color.rgb(2, 132, 199), Color.rgb(234, 88, 12)};
    private static final String[] COLOR_NAMES = {"蓝色", "橙色", "红色", "绿色", "紫色", "粉色", "天蓝", "深橙"};
    private static final String[] WEEK = {"星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"};

    static final int VERSION_CODE = 61;
    static final String VERSION_NAME = "8.4";
    // v6.7: all fetched in parallel, first newer wins immediately.
    // GitHub API source must be exactly .../contents/version.json?ref=main
    // (no extra &t= cache-buster appended: buildUpdateUrl leaves it untouched).
    // Stale CDNs (jsDelivr stuck at v5.4, githack at v4.7) removed.
    static final String[] UPDATE_URLS = {
        "https://api.github.com/repos/jiangyuan23/-/contents/version.json?ref=main",
        "https://gh-proxy.com/https://raw.githubusercontent.com/jiangyuan23/-/main/version.json",
        "https://gh-proxy.org/https://raw.githubusercontent.com/jiangyuan23/-/main/version.json",
        "https://raw.githubusercontent.com/jiangyuan23/-/main/version.json"};
    static String buildUpdateUrl(String base, long stamp) {
        if (base.contains("api.github.com")) return base; // already ?ref=main, append nothing
        return base + (base.contains("?") ? "&" : "?") + "t=" + stamp;
    }
    static final String CHANGELOG = "v8.4：换肤页优化：主题区可完整滚动、底部按钮不遮内容；「应用主题/保存为我的主题」跟随当前选中主题配色；选中主题加粗描边+大勾选标记、主题卡变矮；返回箭头移到左上角与标题一行。\nv8.3：主题全换：顶栏、我的页、设置、换肤、日历、弹窗、导航、启动页全部跟随当前主题/皮肤同一套配色，不再残留旧主题颜色；换肤底部「应用主题/保存为我的主题」改小按钮并排。\nv8.2：有新版必提醒：打开/回到APP必弹更新卡片；没更新前「我的」和「设置/检查更新」带红点高亮显示新版本号，点检查更新直接弹窗。\nv8.1：修复桌宠长按弹窗白底，改跟当前主题底色；排查全部弹窗，日期选择弹窗也跟主题，不再出现白底。\nv8.0：桌宠强互动：可拖动、点它说话、喂食/玩耍按钮、心情值（持久化，隔天会降，互动提升）。\nv7.9：今日桌宠卡从首页顶部挪到事件列表下方，改紧凑横条（左桌宠、中间今天日期农历、右侧最近事件），桌宠放大明显可点、长按换形象。\nv7.8：桌宠可长按从相册选图片做2D小人（圆形裁切、存本机持久化，重启还在），可恢复小猫；点它照样跳动说话。\nv7.7：今日卡加桌宠互动：点小猫会跳动并轮换说话（跟最近事件相关），今日卡底色/描边/问候/状态胶囊全部跟当前主题配色。\nv7.6：今日状态卡动态文案：按时段问候（早上好/下午好/晚上好/夜深了），按最近事件距离变文案（就是今天/明天就是/临近了/慢慢期待），今天多个事件显示个数，没有未来事件时提示添加。\nv7.5：日历农历改回简洁版：每格只显示农历日（如十九），初一显示农历月名（如冬月），选中日详情仍显示完整农历干支年月日；主页加今日提醒条（今日日期、农历与离最近事件还有几天，点进详情）。\nv7.4：日历加上农历：每格下方显示完整农历月日小字（如冬月十九，初一显示月份），选中日详情显示农历干支年月日。\nv7.3：更新弹窗再加速：启动页一打开就预查新版（不等进首页）、进首页立即用预查结果弹窗、最快源拿到新版立马弹、连接/读取超时和重试间隔再缩短。\nv7.2：首页日历改版8点：首页今日概览卡（公历/星期/农历干支/最近日子）、分类标签带数量、事件卡日期行不截断、卡片底部进度条、搜索无结果可清除筛选；日历标题带干支年与回到今天、今天描边与选中填充区分且周末弱化、左右滑动切月、选中日详情完整日期与事件倒数。修正干支年（2026年为丙午年）。\nv7.1：设置改分组列表行（外观/首页显示/日历与数据/通用，统一行高、当前值和箭头）；换肤改独立页面：当前主题预览、内置主题与主题配色双列小预览卡、自定义背景/卡片/强调色与透明度/圆角/玻璃透明度滑杆、底部固定「应用主题/保存为我的主题」。\nv7.0：颜色规范统一：全APP只用一个主题主色（按钮/大数字/选中态）、分类只用小圆点区分、背景改中性纯色、卡片白/深卡；换皮肤每套主题显示背景·卡片·主色组合预览；设置/换肤改版：分组卡片、统一行（名称左/值右/›）、换肤入口带当前主题三色点、玻璃通透度带预览与恢复、主题按浅色/深色分组。\nv6.9：布局收紧：分类标签横滑加右侧渐隐和›提示、首页改全宽事件列表不再单卡靠左、日历选中日显示当天事件卡片（没事件可点＋添加日子并预填日期）、我的页收紧间距统一图标行高并加版本检查更新行。\nv6.8：快速新增弹窗改版（一句话添加、浅底细边、右上×、识别并继续后确认页、遮罩调浅、字体跟主题）；更新提示加速：打开APP立即并行检查（不等启动页和延迟）、最快源拿到新版立马弹窗、连接/读取超时缩短、删掉慢的重定向源、重试间隔缩短。\nv6.7：修复打开APP不弹窗提醒更新：GitHub接口源地址改正确参数（?ref=main，不再乱拼时间戳）、删掉缓存严重滞后的更新源、多源并行任一源拿到新版立马弹窗、只拿到旧缓存时自动重试不再误判已是最新。\nv6.6：弹窗底色改为当前主题底色，不再是白底（含快速新增、更新弹窗和全部弹窗），和主题配色成一套。\nv6.5：修复打开APP不弹窗提醒更新：更新源改多源并行检查、国内加速源优先、短超时，谁先拿到新版谁立刻弹窗；点稍后下次打开还会提醒。\nv6.4：所有弹窗跟随主题配色（底色、卡片、主色、圆角），含快速新增和更新弹窗。\nv6.3：修复打开APP不弹窗提醒更新（更新源加GitHub官方接口防缓存、失败自动重试多次、打开和回到APP都检查，有新版必弹居中卡片）。\nv6.2：设置里删掉归档与隐藏、备份导出/导入、密码保护（应用锁）；新增17套主题（松烟青、酒红梅、靛灰蓝、焦糖棕、紫藤灰、孔雀蓝绿、樱花粉、天空蓝、抹茶绿、葡萄紫、石板灰、柠檬黄、珊瑚橙、湖水青、玫瑰红、靛青蓝、奶茶棕），低饱和深主色、白卡，在换皮肤色板预览选择。\nv6.1：更新提醒改为居中弹出小卡片，不再贴在页面顶部；点「稍后」关闭小卡片，点「立即更新」直接下载安装。\nv6.0：首页改轻快色块风（分类Chip横滑、双列柔和色块网格、图标，颜色控制在蓝/粉/绿/杏四组）；旅行事件显示为票根卡；设置可切换时间轴视图、详情页进度环可开关。\nv5.9：删除夜间模式主题（其余18套主题保留，午夜墨蓝、深海蓝深色主题不变；原来选了夜间模式的自动切回雾紫默认）。\nv5.8：再新增8套主题（梅子灰紫、陶土红、橄榄绿、雾霭蓝、柚子黄绿、墨灰极简、午夜墨蓝深色、深海蓝深色）。\nv5.7：新增6套主题（薄荷绿、莓果粉、蜂蜜金、鸢尾紫、云朵蓝、青瓷绿），白卡，在换皮肤色板预览选择。\nv5.6：设置新增苹果玻璃通透度滑杆，拖动实时改变卡片、导航、按钮毛玻璃透明度并保存。\nv5.5：删除工具箱入口及页面，我的页快捷入口只保留热点；修复自动更新提醒：打开/回到APP必查新版，有新版弹窗+顶部条提醒，不再被稍后记录挡住，更新源提速。\nv5.4：新增五套主题（雾紫默认、森林绿、暖杏橘、海盐蓝、夜间模式），在设置「换皮肤」里选择，全APP底色、主色、卡片和文字同步生效并保存。\nv5.3：打开APP自动检查新版，有新版在页面顶部显示提醒条，可点「立即更新」下载安装，或点「稍后」当天不再提醒（手动检查更新不受影响）。\nv5.2：周期算法明确（每周/每月/每年/农历每年）；每月固定日（如发薪日31号）遇到当月没有该日可选提前到月末或顺延下月1日，编辑页可选并说明，每年2月29日同理；首页排序默认按日期，可选置顶优先/最近优先/名称/新建优先。\nv5.1：单位切换加分钟、提醒30/7/1/当天/自定义、导入系统日历去重可撤销、自然日与精确时刻计算说明。\nv5.0：事件模板、农历标注、置顶最多3个+分类筛选、只读分享文本、提前一周/一天/当天提醒。\nv4.9：详情页大字完整日期提醒备注照片、快速新增一句话识别日期、今天/归档/重复下一次状态、分享卡片3套模板；检查更新多源防缓存。\nv4.8：检查更新换多源（国内加速源优先、原源备用），防缓存，确保能刷到新版。\nv4.7：日历每格下方显示农历小字，登记的纪念日标点和名称；日历下方显示选中日的农历与纪念日内容，点日期切换。\nv4.6：「我的」页重排（只留一个标题、横向个人信息卡与统计、账号管理两行、隐藏未开放的QQ/微信登录、工具箱/热点并排、设置改列表行；暖白底白卡、深灰正文、统一线性图标与16–20圆角，去掉大面积浅紫渐变和彩色表情）。\nv4.5：配色对比度修正（小字辅助色加深、蓝紫小字改深蓝紫，浅蓝紫只留大数字和装饰，日期提醒更清楚）。\nv4.4：添加/编辑界面简化（事件名、目标日公历农历切换、倒数本分类、置顶开关、重复点选、进阶设置折叠收纳颜色备注提醒等、大保存按钮，删掉单选框堆叠）。\nv4.3：温柔日记风试版（暖白底、蓝紫主色、淡杏辅助、白圆角卡、主视觉大卡、接下来的日子列表、圆形添加按钮；苹果式大圆角毛玻璃通透柔和阴影；底部改为倒数日/日历/我的，工具箱和热点移到我的页，功能不丢；设置删掉没用/重复项，只留真有用有反应的；v4.2已保留可回退）。\nv4.2：按新版预览重做首页（圆角卡片极淡底色边框、等宽大数字底衬、emoji角落、细进度条+进度环、分类Chip与双列封面网格）；详情页相框大数字、单位切换（天/周/月/小时）、进度环、生成分享海报；入场交错淡入、点击脉冲、按压回弹、添加按钮旋转展开、数字滚动计数；删掉桌面小部件；设置删掉震动反馈、屏幕常亮、意见反馈、隐私说明、提醒时间。\nv4.1：首页固定蓝顶栏双列白卡彩色顶条大数字底部米色日期农历条；国外新闻多源翻译重试，失败不显示英文；透明度滑杆在蓝白风下明显生效；删掉没用或点了没反应的设置项。\nv4.0：热点正文彻底清洗网页标签只留纯文本段落；国外新闻标题、摘要、正文自动翻译成中文，来源名和日期全中文，界面不出现英文；换皮肤和事件库移到设置里，首页顶部只留日历和排序；修复透明度滑杆在蓝白风下没用，现在卡片、导航、按钮实时生效。\nv3.9：热点重做（卡片带图、点开APP内详情看正文不跳浏览器，刷新真拉最新多源打散，国内中新网/科技之家+国外BBC/卫报/NPR/半岛电视台）；全APP UI精修（统一间距字阶配色圆角阴影，导航选中态、各页卡片一致）。\nv3.8：修复检查更新刷不出来（请求加时间戳防缓存+NoCache请求头+失败自动重试，提示更明确）。\nv3.7：去掉「更多」小软件下载区，底部导航改为倒数日/工具箱/热点/我的，界面更简洁。\nv3.5：界面按蓝白卡片风原创重排（蓝色顶栏、白色双列卡片彩色顶条大数字、底部图标导航，多个卡片统一装饰），换皮肤里可切回玻璃皮肤风、透明度照常可调；去掉倒数本页（分类并入首页筛选，数据不丢）、去掉拍照按钮；我的页只留账号+设置入口，全部设置项点进设置页才显示。\nv3.4：新增深色模式（跟随系统/浅色/深色）、字体大小（小/标准/大/特大）、震动反馈开关、屏幕常亮开关、启动页开关、清除缓存（显示占用）、关于页、意见反馈、隐私说明、分享APP给朋友。\nv3.3：参考主流倒数日APP加入设置页（Tab栏样式/倒数字体/首页卡片列表布局/排序/自动置顶/隐藏前后缀/快捷拍照/提醒时间/应用锁PIN/修改资料/账号与安全）、桌面小部件、提醒通知、每周/每月/每年/农历每年重复、置顶大卡、分享卡片图片、备份导出导入、进度条、单事件背景图、排序切换；UI精修（间距字阶圆角阴影层次）。\nv3.2：底部导航字体加大加粗、图标文字上下排布不挤压换行；透明/相册皮肤下导航加底衬、文字加描边阴影，全局文字对比度加强；新增皮肤透明度滑杆（卡片/框透明度实时预览并保存）；相册皮肤原图全分辨率中心裁剪显示，不压缩不拉伸。\nv3.1：新增本地账号注册登录（我的页：注册/登录/退出/切换账号，密码加盐哈希存本机不明文；游客数据保留，首个注册账号自动继承游客数据，之后各账号数据隔离）；QQ/微信登录按钮预留，待腾讯开放平台申请 AppID 后接入。\nv3.0 大更新：纪念日当天氛围横幅（过年红金、生日粉彩等按节日匹配）；新增热点页（中新网/科技之家实时RSS，带缓存）；新增工具箱分类（图像处理/生活服务/学习工作/影音小工具：图片压缩、格式转换、九宫格切图、水印、二维码、会员订阅、账本、礼金记账、单位/货币换算、字数统计、密码生成、番茄钟、补光灯等）。\nv2.1：卡片/按钮改透明玻璃，相册皮肤高清原图显示、遮罩更淡。\nv2.0 大更新：底部导航（倒数日/倒数本/我的）、首页双列卡片、倒数本分类（可新增）、日历视图、日期计算器、里程碑、归档与隐藏、事件库、农历显示、搜索；皮肤支持从相册选图作背景，可调遮罩浓度。\nv1.3：修复检查更新地址。\nv1.2：皮肤系统，7套内置+自定义。\nv1.1：苹果通透UI、检查更新。\nv1.0：首版。";

    private final ArrayList<Event> events = new ArrayList<Event>();
    private final ArrayList<String> categories = new ArrayList<String>();
    private LinearLayout root;          // scrollable content
    private LinearLayout navBar;
    private LinearLayout topBar;
    private AlertDialog updateDialog;
    private int pendingUpdateCode = 0;
    private String pendingUpdateUrl = "";
    private boolean autoUpdateChecked = false;
    // v8.2: known newer version persists across opens until installed,
    // so badge + popup work even if a later network check fails.
    private int knownUpdateCode() {
        return getSharedPreferences("daoshuri", MODE_PRIVATE).getInt("update_known_code", 0);
    }
    private boolean hasUpdateBadge() { return knownUpdateCode() > VERSION_CODE; }
    private String knownUpdateName() {
        return getSharedPreferences("daoshuri", MODE_PRIVATE).getString("update_known_name", "");
    }
    private void rememberUpdate(int code, String name, String log, String dl) {
        if (code <= VERSION_CODE) return;
        getSharedPreferences("daoshuri", MODE_PRIVATE).edit()
            .putInt("update_known_code", code)
            .putString("update_known_name", name == null ? "" : name)
            .putString("update_known_log", log == null ? "" : log)
            .putString("update_known_url", dl == null ? "" : dl).apply();
    }
    private void refreshUpdateBadge() {
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            public void run() {
                if (isFinishing() || isDestroyed()) return;
                renderNav();
                if (tab == 3) render(); // 我的/设置 rows pick up the red dot
            }
        });
    }
    private FrameLayout frame;
    private ImageView bgImage;
    private View bgOverlay;
    private int tab = 0;                // 0 home 1 tools 2 news 3 mine 4 calendar (v4.3 diary trial)
    private int toolReq = 0; private String toolArg = "";
    private MediaRecorder recorder; private File recordFile;
    private String filterCategory = null;
    private String presetEditorDate = null;
    private String searchQuery = "";
    private boolean showCalendar = false;
    private boolean showSearch = false;
    private boolean showArchive = false;
    private boolean showSettings = false;
    private boolean showSkinPage = false;
    private ScrollView scrollView;
    private View skinFooter;
    private int skinSelKind = -1; // 0 theme 1 builtin skin 2 custom
    private int skinSelIndex = 0;
    private boolean custInit = false;
    private int custBg1, custBg2, custCard, custAccent, custAlphaPct, custRadius;
    private boolean newsFetching = false;
    private JSONObject newsDetail = null;
    private int calYear, calMonth, calSelDay = 0;
    private Event detailEvent = null; private int detailUnit = 0; private boolean showCategories = false; private Button fab;
    private String currentAccount = ""; // empty = guest
    private static final int REQ_PICK_IMAGE = 42;
    private int sortMode = 0; private Event pendingBgEvent; private static final String[] SORT_NAMES={"按日期（默认）","置顶优先","最近优先","名称","新建优先"};

    // ---- Skin ----
    static class Skin {
        String name; int bg1, bg2, bg3, accent, cardRgb, text, sub, alpha, radius;
        Skin(String n, int b1, int b2, int b3, int ac, int card, int tx, int sb, int al, int r) {
            name = n; bg1 = b1; bg2 = b2; bg3 = b3; accent = ac; cardRgb = card; text = tx; sub = sb; alpha = al; radius = r;
        }
    }
    private static int rgb(int r, int g, int b) { return Color.rgb(r, g, b); }
    private static final Skin[] SKINS = {
            new Skin("苹果通透", rgb(219,234,254), rgb(237,233,254), rgb(252,231,243), rgb(0,122,255), rgb(255,255,255), rgb(28,28,30), rgb(72,72,78), 68, 24),
            new Skin("深邃黑玻璃", rgb(8,10,24), rgb(28,28,48), rgb(10,40,60), rgb(10,132,255), rgb(40,42,58), rgb(245,245,247), rgb(174,174,178), 68, 24),
            new Skin("樱花粉", rgb(255,228,238), rgb(255,205,226), rgb(255,240,245), rgb(255,45,120), rgb(255,255,255), rgb(60,20,40), rgb(128,62,92), 68, 26),
            new Skin("海洋蓝", rgb(186,230,253), rgb(125,211,252), rgb(224,242,254), rgb(2,132,199), rgb(255,255,255), rgb(8,47,73), rgb(45,85,115), 68, 22),
            new Skin("落日橙", rgb(255,237,213), rgb(254,215,170), rgb(254,226,226), rgb(234,88,12), rgb(255,255,255), rgb(67,20,7), rgb(128,72,42), 68, 22),
            new Skin("薄荷绿", rgb(209,250,229), rgb(167,243,208), rgb(236,253,245), rgb(5,68,105), rgb(255,255,255), rgb(6,50,38), rgb(52,102,82), 150, 22),
            new Skin("紫梦幻", rgb(237,233,254), rgb(221,214,254), rgb(250,232,255), rgb(124,58,237), rgb(255,255,255), rgb(46,16,101), rgb(92,72,138), 68, 26),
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
    private int cardAlpha = -1; // -1 auto, else 0-255 user slider
    private Bitmap cachedBg; private long cachedBgStamp = -1;
    private boolean effectiveDark = false;

    private String skinName() {
        if (blueWhite()) return THEME_NAMES[themeIndex()];
        if (photoSkin) return "相册图片";
        return skinIndex == 7 ? "我的皮肤" : SKINS[skinIndex].name;
    }
    private boolean isDark(int c) { return (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) < 110; }
    // v3.5 blue-white card style (original layout inspired by screenshot); 1=blue-white default, 0=glass skins
    private boolean blueWhite() { return getSharedPreferences("daoshuri", MODE_PRIVATE).getInt("ui_style", 1) == 1; }
    // v6.2 themes: 35 sets (夜间模式 removed; 午夜墨蓝/深海蓝 dark kept; +6 low-saturation)
    private static final String[] THEME_NAMES = {"雾紫（默认）", "森林绿", "暖杏橘", "海盐蓝", "薄荷绿", "莓果粉", "蜂蜜金", "鸢尾紫", "云朵蓝", "青瓷绿", "梅子灰紫", "陶土红", "橄榄绿", "雾霭蓝", "柚子黄绿", "墨灰极简", "午夜墨蓝", "深海蓝", "松烟青", "酒红梅", "靛灰蓝", "焦糖棕", "紫藤灰", "孔雀蓝绿", "樱花粉", "天空蓝", "抹茶绿", "葡萄紫", "石板灰", "柠檬黄", "珊瑚橙", "湖水青", "玫瑰红", "靛青蓝", "奶茶棕"};
    private static final int[] THEME_BG = {rgb(247,246,242), rgb(244,247,242), rgb(255,246,241), rgb(242,246,250), rgb(242,248,244), rgb(255,242,245), rgb(255,248,232), rgb(243,240,255), rgb(240,246,255), rgb(238,246,243), rgb(246,242,246), rgb(250,243,240), rgb(244,246,238), rgb(240,244,248), rgb(248,250,238), rgb(245,245,245), rgb(18,22,38), rgb(10,32,48), rgb(240,245,243), rgb(250,241,243), rgb(241,243,247), rgb(250,243,234), rgb(244,242,248), rgb(238,246,247), rgb(253,243,246), rgb(240,247,252), rgb(243,247,238), rgb(246,242,250), rgb(243,244,246), rgb(252,250,238), rgb(253,244,240), rgb(238,247,247), rgb(252,241,243), rgb(240,244,250), rgb(250,245,239)};
    private static final int[] THEME_BG2 = {rgb(238,240,250), rgb(232,240,232), rgb(255,238,228), rgb(230,238,246), rgb(226,242,232), rgb(255,228,236), rgb(255,240,200), rgb(232,226,255), rgb(224,238,255), rgb(220,240,232), rgb(238,230,240), rgb(246,230,224), rgb(232,238,220), rgb(226,234,244), rgb(238,246,214), rgb(235,235,235), rgb(18,22,38), rgb(10,32,48), rgb(226,238,233), rgb(243,226,231), rgb(228,233,242), rgb(242,230,214), rgb(232,228,242), rgb(222,238,240), rgb(248,228,236), rgb(224,238,248), rgb(230,240,220), rgb(234,226,244), rgb(230,232,236), rgb(246,240,205), rgb(248,228,218), rgb(220,240,240), rgb(246,224,230), rgb(224,233,246), rgb(242,232,218)};
    private static final int[] THEME_PRIMARY = {rgb(91,106,168), rgb(66,106,77), rgb(162,77,66), rgb(49,95,138), rgb(47,125,91), rgb(168,58,94), rgb(154,107,18), rgb(102,80,164), rgb(58,110,165), rgb(62,124,107), rgb(122,92,130), rgb(164,82,62), rgb(96,116,52), rgb(82,110,140), rgb(110,140,40), rgb(70,70,70), rgb(170,190,255), rgb(120,200,230), rgb(51,92,85), rgb(122,62,77), rgb(62,78,107), rgb(122,82,48), rgb(93,79,122), rgb(38,94,102), rgb(146,72,96), rgb(52,96,138), rgb(84,110,52), rgb(96,70,128), rgb(72,84,98), rgb(122,104,28), rgb(160,76,56), rgb(36,104,110), rgb(148,52,72), rgb(48,74,122), rgb(128,92,64)};
    private static final int[] THEME_LIGHT = {rgb(113,131,198), rgb(94,140,105), rgb(196,112,96), rgb(84,133,178), rgb(92,184,138), rgb(214,110,150), rgb(212,164,55), rgb(145,125,210), rgb(110,168,220), rgb(105,175,155), rgb(170,140,180), rgb(204,130,110), rgb(150,170,100), rgb(140,170,200), rgb(175,205,90), rgb(140,140,140), rgb(170,190,255), rgb(120,200,230), rgb(105,150,140), rgb(165,105,120), rgb(110,130,165), rgb(170,128,85), rgb(140,128,175), rgb(90,150,155), rgb(190,130,150), rgb(110,160,200), rgb(140,170,105), rgb(150,125,185), rgb(130,142,158), rgb(185,165,80), rgb(205,130,105), rgb(95,165,168), rgb(195,105,125), rgb(105,135,180), rgb(180,145,110)};
    private static final int[] THEME_CARD = {rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(32,38,58), rgb(20,48,68), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255), rgb(255,255,255)};
    private static final int[] THEME_TEXT = {rgb(51,51,51), rgb(43,54,46), rgb(61,43,40), rgb(38,50,63), rgb(38,54,46), rgb(61,38,48), rgb(61,50,30), rgb(48,42,70), rgb(36,50,68), rgb(38,56,52), rgb(56,44,62), rgb(62,42,36), rgb(48,56,38), rgb(40,52,66), rgb(50,58,36), rgb(40,40,40), rgb(240,242,250), rgb(235,245,250), rgb(38,54,51), rgb(61,40,46), rgb(40,48,63), rgb(61,48,36), rgb(50,44,66), rgb(34,54,58), rgb(61,42,50), rgb(36,52,68), rgb(44,56,38), rgb(50,42,68), rgb(42,48,56), rgb(61,56,32), rgb(64,44,38), rgb(34,56,58), rgb(62,38,44), rgb(36,46,66), rgb(61,50,40)};
    private static final int[] THEME_SUB = {rgb(108,111,121), rgb(96,112,100), rgb(122,96,90), rgb(92,108,124), rgb(92,112,100), rgb(122,92,104), rgb(120,104,72), rgb(104,96,128), rgb(90,110,130), rgb(90,112,106), rgb(116,100,124), rgb(124,98,90), rgb(104,114,88), rgb(96,112,128), rgb(106,118,84), rgb(110,110,110), rgb(180,190,215), rgb(170,200,215), rgb(92,112,106), rgb(120,94,102), rgb(94,106,124), rgb(118,98,80), rgb(104,98,124), rgb(88,112,114), rgb(122,96,106), rgb(90,112,130), rgb(100,116,88), rgb(108,96,128), rgb(100,108,120), rgb(118,108,76), rgb(124,98,90), rgb(86,112,114), rgb(122,90,98), rgb(90,104,128), rgb(118,102,88)};
    private static final int[] THEME_TINT = {rgb(238,240,250), rgb(231,240,233), rgb(255,236,228), rgb(229,238,247), rgb(226,242,232), rgb(255,228,236), rgb(255,240,200), rgb(232,226,255), rgb(224,238,255), rgb(220,240,232), rgb(238,230,240), rgb(246,230,224), rgb(232,238,220), rgb(226,234,244), rgb(238,246,214), rgb(235,235,235), rgb(42,50,78), rgb(28,62,86), rgb(226,238,233), rgb(243,226,231), rgb(228,233,242), rgb(242,230,214), rgb(232,228,242), rgb(222,238,240), rgb(248,228,236), rgb(224,238,248), rgb(230,240,220), rgb(234,226,244), rgb(230,232,236), rgb(246,240,205), rgb(248,228,218), rgb(220,240,240), rgb(246,224,230), rgb(224,233,246), rgb(242,232,218)};
    private int themeIndex() { int i=getSharedPreferences("daoshuri",MODE_PRIVATE).getInt("theme_index",0); return i<0||i>=THEME_NAMES.length?0:i; }
    // v8.3: ONE effective palette for the whole app. Theme mode reads THEME_*;
    // skin/custom/photo mode derives every role from the current skin, so top bar,
    // 我的/设置/日历/弹窗/导航 never keep the previous theme's colors.
    private static int mix(int a,int b,float fb){ return Color.rgb(
        (int)(Color.red(a)+(Color.red(b)-Color.red(a))*fb),
        (int)(Color.green(a)+(Color.green(b)-Color.green(a))*fb),
        (int)(Color.blue(a)+(Color.blue(b)-Color.blue(a))*fb)); }
    private static int shade(int c,float f){ return Color.rgb(
        Math.min(255,(int)(Color.red(c)*f)),Math.min(255,(int)(Color.green(c)*f)),Math.min(255,(int)(Color.blue(c)*f))); }
    private int themeBg(){ return blueWhite()?THEME_BG[themeIndex()]:mix(curSkin.bg1,curSkin.bg2,0.35f); }
    private int themeBg2(){ return blueWhite()?THEME_BG2[themeIndex()]:mix(curSkin.bg2,curSkin.bg3,0.5f); }
    private int themePrimary(){ return blueWhite()?THEME_PRIMARY[themeIndex()]:shade(curSkin.accent,0.85f); }
    private int themeLight(){ return blueWhite()?THEME_LIGHT[themeIndex()]:mix(curSkin.accent,curSkin.bg1,0.45f); }
    private int themeCard(){ return blueWhite()?THEME_CARD[themeIndex()]:curSkin.cardRgb; }
    private int themeText(){ return blueWhite()?THEME_TEXT[themeIndex()]:curSkin.text; }
    private int themeSub(){ return blueWhite()?THEME_SUB[themeIndex()]:curSkin.sub; }
    private int themeTint(){ return blueWhite()?THEME_TINT[themeIndex()]:mix(curSkin.bg2,curSkin.cardRgb,0.45f); }
    private boolean themeNight(){
        if(blueWhite()){int i=themeIndex(); return i==16||i==17;}
        int c=themePrimary(); // light primary needs dark text on it
        return (0.299*Color.red(c)+0.587*Color.green(c)+0.114*Color.blue(c))>170;
    }
    // Splash uses the same effective palette: {bg,bg2,bg3,text,sub}
    static int[] splashPalette(Context ctx){
        android.content.SharedPreferences sp=ctx.getSharedPreferences("daoshuri",MODE_PRIVATE);
        if(sp.getInt("ui_style",1)==1){
            int i=sp.getInt("theme_index",0); if(i<0||i>=THEME_NAMES.length)i=0;
            return new int[]{THEME_BG[i],THEME_BG2[i],THEME_TINT[i],THEME_TEXT[i],THEME_SUB[i]};
        }
        int si=sp.getInt("skin_index",0);
        if(si==7){
            int b1=sp.getInt("custom_bg1",SKINS[0].bg1), b2=sp.getInt("custom_bg2",SKINS[0].bg2);
            boolean dark=(0.299*Color.red(b1)+0.587*Color.green(b1)+0.114*Color.blue(b1))<110;
            return new int[]{b1,b2,b2,dark?rgb(245,245,247):rgb(28,28,30),dark?rgb(174,174,178):rgb(72,72,78)};
        }
        if(si<0||si>=SKINS.length)si=0;
        Skin k=SKINS[si];
        return new int[]{k.bg1,k.bg2,k.bg3,k.text,k.sub};
    }
    // v6.6: all dialogs use theme background color (not white card)
    class ThemedBuilder extends AlertDialog.Builder {
        ThemedBuilder(Context c){ super(c); }
        @Override public AlertDialog create(){ AlertDialog d=super.create(); d.setOnShowListener(new DialogInterface.OnShowListener(){ public void onShow(DialogInterface di){ styleDialog((AlertDialog)di); } }); return d; }
        @Override public AlertDialog show(){ AlertDialog d=create(); d.show(); return d; }
    }
    private void styleDialog(AlertDialog d){
        try{
            if(d.getWindow()!=null){
                GradientDrawable bg=new GradientDrawable(); bg.setColor(themeBg()); bg.setCornerRadius(dp(28));
                bg.setStroke(Math.max(1,dp(1)),themeTint());
                d.getWindow().setBackgroundDrawable(bg);
            }
            View decor=d.getWindow()==null?null:d.getWindow().getDecorView();
            if(decor!=null) styleDialogView(decor);
            Button pos=d.getButton(AlertDialog.BUTTON_POSITIVE);
            if(pos!=null){ GradientDrawable b=new GradientDrawable(); b.setColor(themePrimary()); b.setCornerRadius(dp(999)); pos.setBackground(b); pos.setTextColor(themeNight()?Color.rgb(25,27,34):Color.WHITE); pos.setPadding(dp(18),dp(8),dp(18),dp(8)); }
            Button neg=d.getButton(AlertDialog.BUTTON_NEGATIVE);
            if(neg!=null){ neg.setTextColor(themePrimary()); neg.setBackgroundColor(Color.TRANSPARENT); }
            Button neu=d.getButton(AlertDialog.BUTTON_NEUTRAL);
            if(neu!=null){ neu.setTextColor(themePrimary()); neu.setBackgroundColor(Color.TRANSPARENT); }
        }catch(Exception ignored){}
    }
    private void styleDialogView(View v){
        if(v instanceof EditText){
            EditText e=(EditText)v; e.setTextColor(themeText()); e.setHintTextColor(themeSub());
            GradientDrawable b=new GradientDrawable(); b.setColor(themeTint()); b.setCornerRadius(dp(16));
            b.setStroke(Math.max(1,dp(1)),themePrimary()); e.setBackground(b); e.setPadding(dp(14),dp(12),dp(14),dp(12));
        } else if(v instanceof Button){
            // handled for dialog buttons; custom buttons keep own bg, ensure readable
            Button btn=(Button)v; if(btn.getCurrentTextColor()==Color.BLACK) btn.setTextColor(themeText());
        } else if(v instanceof TextView){
            TextView t=(TextView)v;
            // only recolor default black/gray system text, preserve custom colored text
            int c=t.getCurrentTextColor(); int r=Color.red(c),g=Color.green(c),b=Color.blue(c);
            if(Math.abs(r-g)<18&&Math.abs(g-b)<18&&Math.abs(r-b)<18) t.setTextColor(themeText());
        }
        // v8.1: clear white / near-white system panel backgrounds on ANY view
        // (title panel, list, list items) so theme bg shows through everywhere
        if(!(v instanceof ScrollView) && !(v instanceof EditText) && !(v instanceof Button)
           && v.getBackground() instanceof android.graphics.drawable.ColorDrawable){
            int bc=((android.graphics.drawable.ColorDrawable)v.getBackground()).getColor();
            if(Color.alpha(bc)>200 && Color.red(bc)>242 && Color.green(bc)>242 && Color.blue(bc)>242)
                v.setBackgroundColor(Color.TRANSPARENT);
        }
        if(v instanceof android.widget.ListView){
            android.widget.ListView lv=(android.widget.ListView)v;
            lv.setBackgroundColor(Color.TRANSPARENT); lv.setCacheColorHint(Color.TRANSPARENT);
            lv.setDivider(new android.graphics.drawable.ColorDrawable(themeTint())); lv.setDividerHeight(Math.max(1,dp(1)));
        }
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++) styleDialogView(g.getChildAt(i));
        }
    }

    // v8.1: DatePickerDialog is a system dialog; theme it like ThemedBuilder
    private DatePickerDialog themedDatePicker(DatePickerDialog.OnDateSetListener l, int y, int m, int d){
        DatePickerDialog dlg=new DatePickerDialog(this,l,y,m,d);
        dlg.setOnShowListener(new DialogInterface.OnShowListener(){ public void onShow(DialogInterface di){ styleDialog((AlertDialog)di); } });
        return dlg;
    }
    private void setUiStyle(int style) {
        getSharedPreferences("daoshuri", MODE_PRIVATE).edit().putInt("ui_style", style).apply();
        loadSkin(); applyBackground(); render();
    }

    private void loadSkin() {
        SharedPreferences sp = getSharedPreferences("daoshuri", MODE_PRIVATE);
        if (!sp.getBoolean("v59_theme_migrated", false)) {
            int ti = sp.getInt("theme_index", 0);
            // v5.9 removed 夜间模式 (old index 4): fall back to 雾紫; later themes shift down one
            if (ti == 4) ti = 0; else if (ti > 4) ti = ti - 1;
            sp.edit().putInt("theme_index", ti).putBoolean("v59_theme_migrated", true).apply();
        }
        if (!sp.getBoolean("v41_home_migrated", false)) {
            sp.edit().putInt("ui_style", 1).putInt("home_layout", 0).putBoolean("v41_home_migrated", true).apply();
        }
        skinIndex = sp.getInt("skin_index", 0);
        photoSkin = sp.getBoolean("photo_skin", false);
        overlayAlpha = sp.getInt("overlay_alpha", 25);
        cardAlpha = sp.getInt("card_alpha", -1);
        if (!sp.getBoolean("overlay_v21", false)) { if (overlayAlpha >= 90) overlayAlpha = 25; sp.edit().putInt("overlay_alpha", overlayAlpha).putBoolean("overlay_v21", true).apply(); }
        if (skinIndex == 7) {
            int b1 = sp.getInt("custom_bg1", SKINS[0].bg1);
            int b2 = sp.getInt("custom_bg2", SKINS[0].bg2);
            int ac = sp.getInt("custom_accent", SKINS[0].accent);
            int al = Math.min(sp.getInt("custom_alpha", 68), 110);
            int r = sp.getInt("custom_radius", 24);
            boolean dark = isDark(b1) && isDark(b2);
            curSkin = new Skin("我的皮肤", b1, b2, b2, ac, sp.getInt("custom_card", dark ? rgb(40,42,58) : rgb(255,255,255)),
                    dark ? rgb(245,245,247) : rgb(28,28,30), dark ? rgb(174,174,178) : rgb(72,72,78), al, r);
        } else {
            if (skinIndex < 0 || skinIndex >= SKINS.length) skinIndex = 0;
            curSkin = SKINS[skinIndex];
        }
        int dm = sp.getInt("dark_mode", 0);
        boolean sysDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        effectiveDark = dm == 2 || (dm == 0 && sysDark);
        if (effectiveDark && !isDark(curSkin.bg1)) {
            curSkin = new Skin(curSkin.name, rgb(10,12,26), rgb(24,26,44), rgb(12,32,52),
                    curSkin.accent, rgb(38,40,56), rgb(245,245,247), rgb(178,178,190), curSkin.alpha, curSkin.radius);
        }
    }

    private File photoFile() { return new File(getFilesDir(), "skin_bg.jpg"); }

    private void applyBackground() {
        if (frame == null) return;
        if (blueWhite() || showSettings || showSkinPage || showArchive) {
            bgImage.setVisibility(View.GONE); bgOverlay.setVisibility(View.GONE);
            // v4.3 gentle diary style: warm white page with a whisper of blue/apricot,
            // so frosted translucent cards read like Apple glass
            frame.setBackgroundColor(themeBg()); // neutral background, single primary elsewhere
            return;
        }
        if (photoSkin && photoFile().exists()) {
            Bitmap bmp = decodeHighRes(photoFile());
            if (bmp != null) {
                bgImage.setImageBitmap(bmp);
                bgImage.setVisibility(View.VISIBLE);
                bgOverlay.setVisibility(View.VISIBLE);
                bgOverlay.setBackgroundColor(effectiveDark ? Color.argb(Math.max(overlayAlpha, 90), 0, 0, 0) : Color.argb(overlayAlpha, 255, 255, 255));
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

    /** Original-resolution decode: center-crop region at native pixels (no downscale/blur/stretch). */
    private Bitmap decodeHighRes(File f) {
        try {
            long stamp = f.lastModified() ^ f.length();
            if (cachedBg != null && cachedBgStamp == stamp) return cachedBg;
            android.graphics.BitmapRegionDecoder dec =
                    android.graphics.BitmapRegionDecoder.newInstance(f.getAbsolutePath(), false);
            int w = dec.getWidth(), h = dec.getHeight();
            int tw = Math.max(1, getResources().getDisplayMetrics().widthPixels);
            int th = Math.max(1, getResources().getDisplayMetrics().heightPixels);
            float target = (float) tw / th;
            int cw = w, ch = h;
            if ((float) w / h > target) cw = Math.max(1, (int) (h * target));
            else ch = Math.max(1, (int) (w / target));
            // Safety cap only for extreme panoramas to avoid OOM; normal photos stay native.
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.ARGB_8888;
            o.inDither = false;
            o.inSampleSize = 1;
            while ((long) (cw / o.inSampleSize) * (ch / o.inSampleSize) > 24000000L) o.inSampleSize *= 2;
            Bitmap bmp = dec.decodeRegion(new android.graphics.Rect((w - cw) / 2, (h - ch) / 2, (w + cw) / 2, (h + ch) / 2), o);
            dec.recycle();
            if (bmp != null) { cachedBg = bmp; cachedBgStamp = stamp; }
            return bmp;
        } catch (Exception e) {
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inPreferredConfig = Bitmap.Config.ARGB_8888; o.inSampleSize = 1;
                return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            } catch (Exception e2) { return null; }
        }
    }

    private void applySkin(int idx) {
        skinIndex = idx; photoSkin = false;
        getSharedPreferences("daoshuri", MODE_PRIVATE).edit()
                .putInt("skin_index", idx).putBoolean("photo_skin", false).putInt("ui_style", 0).apply();
        loadSkin(); applyBackground(); render();
    }

    @Override
    public void onBackPressed() {
        if (showSkinPage) { showSkinPage = false; showSettings = true; render(); return; }
        if (showSettings) { showSettings = false; render(); return; }
        super.onBackPressed();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        load(); loadSkin();
        autoCheckUpdate(); // v7.3: check immediately on launch, before building UI
        sortMode = getSharedPreferences("daoshuri", MODE_PRIVATE).getInt("sort_mode_v52", 0);
        if (sortMode < 0 || sortMode >= SORT_NAMES.length) sortMode = 0;
        scheduleReminders();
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
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        main.addView(topBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58)));
        ScrollView scroll = new ScrollView(this); scrollView = scroll;
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(28)); // 8pt grid (mobile-app-design)
        scroll.addView(root);
        main.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        main.addView(navBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(76)));
        frame.addView(main, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        fab = new Button(this); fab.setText("＋"); fab.setTextSize(30); fab.setTextColor(Color.WHITE);
        fab.setTypeface(Typeface.DEFAULT_BOLD); fab.setAllCaps(false);
        GradientDrawable fabBg = new GradientDrawable(); fabBg.setShape(GradientDrawable.OVAL);
        fabBg.setColor(themeLight()); fab.setBackground(fabBg); fab.setElevation(dp(6));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(dp(60), dp(60));
        flp.gravity = Gravity.BOTTOM | Gravity.END; flp.setMargins(0, 0, dp(20), dp(96));
        fab.setLayoutParams(flp);
        fab.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            v.animate().rotationBy(90f).setDuration(180).withEndAction(new Runnable() {
                public void run() { fab.setRotation(0); showQuickAdd(); } }).start();
        }});
        frame.addView(fab);
        setContentView(frame);
        applyBackground();
        render();
        prefs().edit().remove("app_lock_pin").apply(); // v6.2: app lock removed
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 93 && resultCode == RESULT_OK && data != null && data.getExtras() != null) {
            try {
                Bitmap bm = (Bitmap) data.getExtras().get("data");
                if (bm != null) {
                    OutputStream out = new FileOutputStream(photoFile());
                    bm.compress(Bitmap.CompressFormat.JPEG, 95, out); out.close();
                    photoSkin = true;
                    prefs().edit().putBoolean("photo_skin", true).putInt("ui_style", 0).apply();
                    applyBackground(); render();
                    Toast.makeText(this, "已用照片作皮肤背景", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception ex) { Toast.makeText(this, "拍照导入失败", Toast.LENGTH_LONG).show(); }
            return;
        }
        if (requestCode == 88 && resultCode == RESULT_OK && data != null && data.getData() != null && pendingBgEvent != null) {
            try {
                File f = new File(getFilesDir(), "event_bg_" + pendingBgEvent.id + ".jpg");
                InputStream in = getContentResolver().openInputStream(data.getData());
                OutputStream out = new FileOutputStream(f); byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n); in.close(); out.close();
                pendingBgEvent.bgPath = f.getAbsolutePath(); save(); render();
                Toast.makeText(this, "已设置背景图", Toast.LENGTH_SHORT).show();
            } catch (Exception ex) { Toast.makeText(this, "背景图导入失败", Toast.LENGTH_LONG).show(); }
            return;
        }
        if (requestCode == 91 && resultCode == RESULT_OK && data != null && data.getData() != null) { exportBackup(data.getData()); return; }
        if (requestCode == 92 && resultCode == RESULT_OK && data != null && data.getData() != null) { importBackup(data.getData()); return; }
        if (requestCode == 77 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            handleToolImage(data.getData()); return;
        }
        if (requestCode == 96 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try {
                InputStream in = getContentResolver().openInputStream(data.getData());
                OutputStream out = new FileOutputStream(new File(getFilesDir(), "pet_custom.jpg"));
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close(); out.close();
                prefs().edit().putBoolean("pet_custom", true).apply();
                tab = 0; render();
                Toast.makeText(this, "桌宠已换成你的2D小人", Toast.LENGTH_SHORT).show();
            } catch (Exception e) { Toast.makeText(this, "桌宠图片导入失败，换一张试试", Toast.LENGTH_LONG).show(); }
            return;
        }
        if (requestCode == REQ_PICK_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try {
                InputStream in = getContentResolver().openInputStream(data.getData());
                OutputStream out = new FileOutputStream(photoFile());
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close(); out.close();
                photoSkin = true;
                getSharedPreferences("daoshuri", MODE_PRIVATE).edit().putBoolean("photo_skin", true).putInt("ui_style", 0).apply();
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
    private int effectiveCardAlpha() {
        if (cardAlpha >= 0) return Math.max(0, Math.min(255, cardAlpha));
        if (blueWhite()) return 228; // frosted glass default; slider can override
        return photoSkin ? 88 : Math.min(Math.max(curSkin.alpha, 95), 125);
    }
    private int alphaColor(int color) {
        return Color.argb(effectiveCardAlpha(), Color.red(color), Color.green(color), Color.blue(color));
    }
    private GradientDrawable glass(int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        if (blueWhite()) {
            d.setColor(alphaColor(themeCard()));
            d.setCornerRadius(dp(28));
            d.setStroke(Math.max(1, dp(1)), themeNight()?Color.rgb(58,63,78):Color.argb(190,255,255,255));
            return d;
        }
        int a = effectiveCardAlpha();
        d.setColor(Color.argb(a, Color.red(curSkin.cardRgb), Color.green(curSkin.cardRgb), Color.blue(curSkin.cardRgb)));
        d.setCornerRadius(dp(Math.max(4, curSkin.radius * radiusDp / 24)));
        d.setStroke(Math.max(1, dp(1)), Color.argb(200, 255, 255, 255));
        return d;
    }
    private void styleButton(Button b, boolean primary) {
        if (blueWhite()) {
            GradientDrawable bd = new GradientDrawable();
            bd.setColor(alphaColor(primary ? themePrimary() : themeCard()));
            bd.setCornerRadius(dp(999));
            bd.setStroke(Math.max(1, dp(1)), primary ? themePrimary() : themeTint());
            b.setBackground(bd);
            b.setTextColor(primary ? (themeNight()?Color.rgb(25,27,34):Color.WHITE) : themePrimary());
            b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setShadowLayer(0, 0, 0, 0);
            b.setAllCaps(false); b.setElevation(dp(1)); b.setMinHeight(dp(48)); if (Build.VERSION.SDK_INT >= 23) b.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Color.argb(60,113,131,198)), null, null));
            return;
        }
        GradientDrawable d = new GradientDrawable();
        d.setColor(primary ? alphaColor(curSkin.accent)
                : Color.argb(effectiveCardAlpha(), Color.red(curSkin.cardRgb), Color.green(curSkin.cardRgb), Color.blue(curSkin.cardRgb)));
        d.setCornerRadius(dp(Math.max(6, curSkin.radius / 2)));
        d.setStroke(Math.max(1, dp(1)), Color.argb(170, 255, 255, 255));
        b.setBackground(d);
        b.setTextColor(primary ? Color.WHITE : curSkin.accent);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        if (b.getTextSize() < 15 * fontScale() * getResources().getDisplayMetrics().scaledDensity) b.setTextSize(15 * fontScale());
        b.setShadowLayer(dp(3), 0, dp(1), primary ? Color.argb(140, 0, 0, 0)
                : Color.argb(photoSkin ? 220 : 120, 255, 255, 255));
        b.setAllCaps(false); b.setElevation(dp(2)); b.setMinHeight(dp(48)); // 48dp touch target
    }
    private float fontScale() {
        int f = getSharedPreferences("daoshuri", MODE_PRIVATE).getInt("font_size", 1);
        return f == 0 ? 0.9f : f == 2 ? 1.15f : f == 3 ? 1.3f : 1.0f;
    }
    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        if (blueWhite() || showSettings || showSkinPage || showArchive) {
            if (color == curSkin.text) color = themeText();
            else if (color == curSkin.sub) color = themeSub();
            else if (color == curSkin.accent) color = themePrimary();
        }
        t.setLineSpacing(dp(2), 1.12f); t.setText(s); t.setTextSize((sp <= 13 ? sp + 1 : sp) * fontScale()); t.setTextColor(color);
        if (blueWhite() || showSettings || showSkinPage || showArchive) { if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
        boolean lightText = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) > 160;
        if (lightText) t.setShadowLayer(dp(3), 0, dp(1), Color.argb(photoSkin ? 200 : 130, 0, 0, 0));
        else t.setShadowLayer(dp(3), 0, dp(1), Color.argb(photoSkin ? 235 : 150, 255, 255, 255));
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
    // 每月/每年固定日遇到当月没有该日（如1月31日发薪、2月29日）：
    // rule=0 提前到当月最后一天；rule=1 顺延到下月1日。原始日期本身存在时不受影响。
    private Calendar occurrenceInMonth(int year, int month, int day, int rule) {
        int max = maxDay(year, month);
        Calendar c = Calendar.getInstance(); c.clear();
        if (day <= max) { c.set(year, month, day); return c; }
        if (rule == 1) { c.set(year, month, 1); c.add(Calendar.MONTH, 1); return c; }
        c.set(year, month, max); return c;
    }
    private Calendar effectiveDate(Event e) {
        Calendar c = parseDate(e.date);
        int mode = e.repeatMode;
        if (mode == 0 && e.repeatYearly) mode = 3;
        if (e.memorial || mode == 0) return c;
        Calendar t = today();
        if (mode == 1) { while (c.before(t)) c.add(Calendar.DAY_OF_MONTH, 7); return c; }
        if (mode == 2) {
            int day = c.get(Calendar.DAY_OF_MONTH);
            int y = c.get(Calendar.YEAR), m = c.get(Calendar.MONTH);
            for (int i = 0; i < 2400; i++) {
                Calendar cand = occurrenceInMonth(y, m, day, e.monthEndRule);
                if (!cand.before(t)) return cand;
                m++; if (m > 11) { m = 0; y++; }
            }
            return c;
        }
        if (mode == 4) {
            // lunar yearly: match lunar month/day of original date, scan forward
            try {
                android.icu.util.ChineseCalendar oc = new android.icu.util.ChineseCalendar();
                oc.setTimeInMillis(c.getTimeInMillis());
                int lm = oc.get(android.icu.util.Calendar.MONTH);
                int ld = oc.get(android.icu.util.Calendar.DAY_OF_MONTH);
                Calendar scan = (Calendar) t.clone();
                for (int i = 0; i < 800; i++) {
                    android.icu.util.ChineseCalendar cc = new android.icu.util.ChineseCalendar();
                    cc.setTimeInMillis(scan.getTimeInMillis());
                    if (cc.get(android.icu.util.Calendar.MONTH) == lm && cc.get(android.icu.util.Calendar.DAY_OF_MONTH) == ld
                            && cc.get(android.icu.util.Calendar.IS_LEAP_MONTH) == 0) return scan;
                    scan.add(Calendar.DAY_OF_MONTH, 1);
                }
            } catch (Exception ignored) {}
            return c;
        }
        int month = c.get(Calendar.MONTH), day = c.get(Calendar.DAY_OF_MONTH);
        Calendar cand = occurrenceInMonth(t.get(Calendar.YEAR), month, day, e.monthEndRule);
        if (cand.before(t)) cand = occurrenceInMonth(t.get(Calendar.YEAR) + 1, month, day, e.monthEndRule);
        return cand;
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
            int month = cc.get(android.icu.util.Calendar.MONTH); // 0-based
            // Ganzhi from the Gregorian year the lunar year belongs to.
            // (EXTENDED_YEAR offsets vary; 2026 must be 丙午, not 己酉.)
            int lunarYear = c.get(Calendar.YEAR);
            int solarMonth = c.get(Calendar.MONTH);
            if (solarMonth <= 1 && month >= 10) lunarYear--; // Jan/Feb before CNY: 冬月/腊月 of previous lunar year
            int day = cc.get(android.icu.util.Calendar.DAY_OF_MONTH);
            int leap = cc.get(android.icu.util.Calendar.IS_LEAP_MONTH);
            int idx = ((lunarYear - 4) % 60 + 60) % 60;
            String gz = STEMS[idx % 10] + BRANCHES[idx % 12];
            return gz + "年 " + (leap == 1 ? "闰" : "") + LUNAR_MONTHS[Math.max(0, Math.min(11, month))]
                    + " " + LUNAR_DAYS[Math.max(0, Math.min(29, day - 1))];
        } catch (Exception e) { return ""; }
    }
    private String lunarShort(Calendar c) {
        try {
            android.icu.util.ChineseCalendar cc = new android.icu.util.ChineseCalendar();
            cc.setTimeInMillis(c.getTimeInMillis());
            int month = cc.get(android.icu.util.Calendar.MONTH);
            int day = cc.get(android.icu.util.Calendar.DAY_OF_MONTH);
            int leap = cc.get(android.icu.util.Calendar.IS_LEAP_MONTH);
            if (day == 1) return (leap == 1 ? "闰" : "") + LUNAR_MONTHS[Math.max(0, Math.min(11, month))];
            return LUNAR_DAYS[Math.max(0, Math.min(29, day - 1))];
        } catch (Exception e) { return ""; }
    }
    private String lunarMonthDay(Calendar c) {
        try {
            android.icu.util.ChineseCalendar cc = new android.icu.util.ChineseCalendar();
            cc.setTimeInMillis(c.getTimeInMillis());
            int month = cc.get(android.icu.util.Calendar.MONTH);
            int day = cc.get(android.icu.util.Calendar.DAY_OF_MONTH);
            int leap = cc.get(android.icu.util.Calendar.IS_LEAP_MONTH);
            return (leap == 1 ? "闰" : "") + LUNAR_MONTHS[Math.max(0, Math.min(11, month))]
                    + LUNAR_DAYS[Math.max(0, Math.min(29, day - 1))];
        } catch (Exception e) { return ""; }
    }
    private boolean eventOnDay(Event e, int y, int m, int d) {
        Calendar orig = parseDate(e.date);
        Calendar cur = Calendar.getInstance(); cur.clear(); cur.set(y, m, d);
        if (e.repeatMode == 1) return !cur.before(orig) && cur.get(Calendar.DAY_OF_WEEK) == orig.get(Calendar.DAY_OF_WEEK);
        if (e.repeatMode == 2) {
            if (cur.before(orig)) return false;
            int od = orig.get(Calendar.DAY_OF_MONTH);
            if (occurrenceInMonth(y, m, od, e.monthEndRule).equals(cur)) return true;
            int py = m == 0 ? y - 1 : y, pm = m == 0 ? 11 : m - 1;
            return occurrenceInMonth(py, pm, od, e.monthEndRule).equals(cur);
        }
        if (e.repeatMode == 3 || (e.repeatMode == 0 && e.repeatYearly))
            return occurrenceInMonth(y, orig.get(Calendar.MONTH), orig.get(Calendar.DAY_OF_MONTH), e.monthEndRule).equals(cur);
        if (e.repeatMode == 4) {
            try {
                android.icu.util.ChineseCalendar oc = new android.icu.util.ChineseCalendar();
                oc.setTimeInMillis(orig.getTimeInMillis());
                android.icu.util.ChineseCalendar cc = new android.icu.util.ChineseCalendar();
                cc.setTimeInMillis(cur.getTimeInMillis());
                return cc.get(android.icu.util.Calendar.MONTH) == oc.get(android.icu.util.Calendar.MONTH)
                        && cc.get(android.icu.util.Calendar.DAY_OF_MONTH) == oc.get(android.icu.util.Calendar.DAY_OF_MONTH)
                        && cc.get(android.icu.util.Calendar.IS_LEAP_MONTH) == 0;
            } catch (Exception ex) { return false; }
        }
        return orig.get(Calendar.YEAR) == y && orig.get(Calendar.MONTH) == m && orig.get(Calendar.DAY_OF_MONTH) == d;
    }
    private ArrayList<Event> eventsOnDay(int y, int m, int d) {
        ArrayList<Event> list = new ArrayList<Event>();
        for (Event e : events) if (!e.archived && !e.hidden && eventOnDay(e, y, m, d)) list.add(e);
        return list;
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
                // 0按日期（默认，置顶不插队） 1置顶优先 2最近优先 3名称 4新建优先
                if (sortMode == 1 && a.pinned != b.pinned) return a.pinned ? -1 : 1;
                if (sortMode == 3) return a.name.compareTo(b.name);
                if (sortMode == 4) return a.id > b.id ? -1 : (a.id < b.id ? 1 : 0);
                if (sortMode == 2) {
                    long ka = sortKey(a), kb = sortKey(b);
                    if (ka != kb) return ka < kb ? -1 : 1;
                    return a.name.compareTo(b.name);
                }
                int byDate = effectiveDate(a).compareTo(effectiveDate(b));
                return byDate != 0 ? byDate : a.name.compareTo(b.name);
            }
        });
        return list;
    }

    // ---- render ----
    private void render() {
        if (skinFooter != null && frame != null) { frame.removeView(skinFooter); skinFooter = null; }
        root.removeAllViews();
        root.setPadding(dp(16), dp(16), dp(16), dp(32));
        try{ getWindow().setStatusBarColor(themeBg()); getWindow().setNavigationBarColor(themeCard());
            int bgc=themeBg(); boolean lightBg=(0.299*Color.red(bgc)+0.587*Color.green(bgc)+0.114*Color.blue(bgc))>150;
            getWindow().getDecorView().setSystemUiVisibility(lightBg?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0);
        }catch(Exception ignored){}
        applyBackground();
        renderTopBar();
        renderNav();
        if (fab != null) { GradientDrawable fb=new GradientDrawable(); fb.setShape(GradientDrawable.OVAL); fb.setColor(themePrimary()); fab.setBackground(fb); fab.setTextColor(themeNight()?Color.rgb(25,27,34):Color.WHITE); } if (fab != null) fab.setVisibility(tab == 0 && detailEvent == null && !showArchive && !showCategories && !showSettings && !showSkinPage ? View.VISIBLE : View.GONE);
        if (showSkinPage) { renderSkinPage(); return; }
        if (detailEvent != null) { renderDetail(); return; }
        if (showArchive) { renderArchive(); return; }
        if (showCategories) { renderCategories(); return; }
        if (tab == 0) renderHome();
        else if (tab == 2) renderNews();
        else if (tab == 4) renderCalendarPage();
        else renderMine();
    }


    private TextView topIcon(String s, final Act act) {
        TextView t = new TextView(this);
        t.setLineSpacing(dp(2), 1.12f); t.setText(s); t.setTextSize(22);
        t.setTextColor(themeText());
        t.setTypeface(Typeface.DEFAULT_BOLD); t.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable(); bg.setShape(GradientDrawable.OVAL);
        bg.setColor(alphaColor(themeCard())); bg.setStroke(Math.max(1, dp(1)), themeTint());
        t.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(44), dp(44));
        lp.setMargins(dp(4), dp(6), dp(4), dp(6)); t.setLayoutParams(lp);
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { act.run(); } });
        return t;
    }
    private void renderTopBar() {
        if (topBar == null) return;
        topBar.removeAllViews();
        topBar.setVisibility(View.VISIBLE);
        topBar.setBackgroundColor(themeBg()); // v8.3 top bar always current theme/skin
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(16), dp(4), dp(12), 0);
        String[] titles = {"倒数日", "我的", "热点新闻", "我的", "日历"};
        TextView title = new TextView(this);
        title.setText(showArchive ? "归档与隐藏" : showSkinPage ? "换肤" : showSettings ? "设置" : titles[Math.max(0, Math.min(4, tab))]);
        title.setTextSize(30); title.setTextColor(themeText());
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        title.setGravity(Gravity.CENTER_VERTICAL);
        if (showSkinPage || showSettings) {
            // v8.4 back arrow top-left, same row as title
            TextView back = new TextView(this);
            back.setText("‹"); back.setTextSize(32); back.setTextColor(themeText());
            back.setTypeface(Typeface.DEFAULT_BOLD);
            back.setGravity(Gravity.CENTER); back.setContentDescription("返回");
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(40), LinearLayout.LayoutParams.MATCH_PARENT);
            blp.rightMargin = dp(2); back.setLayoutParams(blp);
            back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (showSkinPage) { showSkinPage = false; showSettings = true; }
                else showSettings = false;
                render();
            }});
            topBar.addView(back);
            topBar.addView(title);
        } else if (tab == 0 && detailEvent == null && !showCategories) {
            topBar.addView(title);
            topBar.addView(topIcon("⌕", new Act() { public void run() { showSearch = !showSearch; render(); } }));
        } else {
            topBar.addView(title);
        }
    }

    private void renderNav() {
        navBar.removeAllViews();
        GradientDrawable navBg = new GradientDrawable();
        navBg.setColor(alphaColor(themeCard()));
        navBg.setStroke(Math.max(1, dp(1)), themeTint());
        navBar.setBackground(navBg);
        navBar.setPadding(dp(18), dp(6), dp(18), dp(8));
        // v4.3 diary preview: only 倒数日 / 日历 / 我的. Tools/news live in 我的.
        String[] icons = {"⌂", "▦", "○"};
        String[] labels = {"倒数日", "日历", "我的"};
        int[] targets = {0, 4, 3};
        for (int i = 0; i < 3; i++) {
            final int idx = targets[i];
            boolean selected = (tab == idx) || (idx == 3 && tab == 2);
            Button b = new Button(this);
            boolean updBadge = (idx == 3 && hasUpdateBadge());
            b.setText(icons[i] + (updBadge ? " ●" : "") + "\n" + labels[i] + (updBadge ? " ●" : ""));
            b.setContentDescription(labels[i]);
            b.setAllCaps(false); b.setTextSize(13); b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setMaxLines(2); b.setSingleLine(false); b.setEllipsize(null);
            b.setMinWidth(0); b.setMinimumWidth(0);
            b.setPadding(dp(2), dp(3), dp(2), dp(2)); b.setLineSpacing(0, 1.0f);
            if (updBadge) b.setBackground(rounded(Color.rgb(253, 232, 232), 999));
            else if (selected && !showArchive) b.setBackground(rounded(alphaColor(themeTint()), 999));
            else b.setBackgroundColor(Color.TRANSPARENT);
            b.setTextColor(updBadge ? Color.rgb(220, 38, 38)
                    : (selected && !showArchive ? themePrimary() : themeSub()));
            b.setShadowLayer(0, 0, 0, 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            lp.setMargins(dp(8), 0, dp(8), 0); b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { tab = idx; showArchive = false; showSettings = false; showSkinPage = false; newsDetail = null; detailEvent = null; showCategories = false; render(); }
            });
            navBar.addView(b);
        }
    }

    private LinearLayout header(String title, boolean showAdd) {
        LinearLayout row = new LinearLayout(this);
        if (blueWhite()) { row.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0)); return row; }
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = text(title, 34, curSkin.text, true); t.setLetterSpacing(-0.01f);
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

    private View diaryFloralArt() {
        View v = new View(this) {
            protected void onDraw(Canvas c) {
                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                float w = getWidth(), h = getHeight();
                // soft apricot sun
                paint.setColor(Color.argb(105, 242, 201, 155));
                c.drawCircle(w * 0.62f, h * 0.48f, Math.min(w, h) * 0.20f, paint);
                // blue-purple petals / leaves (original abstract shapes)
                int[][] petals = {{113,131,198,120},{150,165,220,105},{190,199,235,90},{113,131,198,80},{242,201,155,70}};
                float[][] pos = {{0.72f,0.28f,0.34f,-28f},{0.88f,0.48f,0.30f,24f},{0.58f,0.68f,0.28f,-48f},{0.92f,0.78f,0.24f,55f},{0.42f,0.30f,0.18f,-15f}};
                for (int i = 0; i < pos.length; i++) {
                    paint.setColor(Color.argb(petals[i][3], petals[i][0], petals[i][1], petals[i][2]));
                    c.save();
                    c.translate(w * pos[i][0], h * pos[i][1]);
                    c.rotate(pos[i][3]);
                    float rw = w * pos[i][2], rh = rw * 0.42f;
                    c.drawOval(-rw / 2f, -rh / 2f, rw / 2f, rh / 2f, paint);
                    c.restore();
                }
                paint.setColor(Color.argb(70, 113, 131, 198));
                paint.setStrokeWidth(Math.max(1f, dp(1)));
                paint.setStyle(Paint.Style.STROKE);
                c.drawLine(w * 0.45f, h * 0.92f, w * 0.78f, h * 0.18f, paint);
            }
        };
        return v;
    }
    private String diaryVerb(long d) {
        if (prefs().getBoolean("hide_affix", false)) return "";
        return d == 0 ? "就是今天" : (d > 0 ? "还有" : "已经");
    }
    private View diaryHeroCard(final Event e) {
        long d = daysDiff(e);
        FrameLayout card = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(alphaColor(themeCard())); bg.setCornerRadius(dp(32));
        bg.setStroke(Math.max(1, dp(1)), Color.argb(200, 255, 255, 255));
        card.setBackground(bg); card.setElevation(dp(6));
        card.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(252)));
        View art = diaryFloralArt();
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(dp(190), LinearLayout.LayoutParams.MATCH_PARENT);
        alp.gravity = Gravity.END; card.addView(art, alp);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setPadding(dp(22), dp(20), dp(110), dp(18));
        String tagText = (e.category == null || e.category.isEmpty()) ? e.name : e.category;
        TextView tag = text("  " + emojiFor(e) + " " + tagText + "  ", 13, themePrimary(), true);
        GradientDrawable tagBg = new GradientDrawable();
        tagBg.setColor(themeTint()); tagBg.setCornerRadius(dp(999));
        tag.setBackground(tagBg); tag.setGravity(Gravity.CENTER);
        tag.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(30)));
        left.addView(tag);
        TextView verb = text(diaryVerb(d), 17, themeText(), false);
        verb.setPadding(0, dp(16), 0, 0); left.addView(verb);
        LinearLayout numRow = new LinearLayout(this);
        numRow.setOrientation(LinearLayout.HORIZONTAL); numRow.setGravity(Gravity.BOTTOM);
        TextView num = text(String.valueOf(Math.abs(d)), 64, themeLight(), true);
        num.setTypeface(numTypeface()); num.setIncludeFontPadding(false); numRow.addView(num);
        TextView unit = text(" 天", 22, themeText(), false);
        unit.setPadding(0, 0, 0, dp(10)); numRow.addView(unit);
        left.addView(numRow);
        TextView name = text(e.name, 17, themeText(), true);
        name.setPadding(0, dp(6), 0, 0); left.addView(name);
        Calendar eff = effectiveDate(e);
        TextView date = text("▦ " + fmt(eff) + " · 农历" + lunarStr(eff) + " " + "  " + WEEK[eff.get(Calendar.DAY_OF_WEEK) - 1], 13, themeSub(), false);
        date.setPadding(0, dp(6), 0, 0); left.addView(date);
        card.addView(left, new FrameLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { detailEvent = e; detailUnit = 0; render(); }
        });
        return card;
    }
    private View diaryListCard(final Event e, int index) {
        long d = daysDiff(e);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(alphaColor(themeCard())); bg.setCornerRadius(dp(26));
        bg.setStroke(Math.max(1, dp(1)), Color.argb(200, 255, 255, 255));
        card.setBackground(bg); card.setElevation(dp(3));
        card.setPadding(dp(16), dp(14), dp(18), dp(14));
        boolean apricot = (index % 2 == 1);
        TextView icon = text(emojiFor(e), 24, themeLight(), false);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setColor(themeTint());
        iconBg.setCornerRadius(dp(18)); icon.setBackground(iconBg);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(58), dp(58)));
        card.addView(icon);
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL); mid.setPadding(dp(14), 0, dp(8), 0);
        mid.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        mid.addView(text(e.name, 18, themeText(), true));
        Calendar eff = effectiveDate(e);
        TextView date = text(fmt(eff) + "  " + WEEK[eff.get(Calendar.DAY_OF_WEEK) - 1], 13, themeSub(), false);
        date.setPadding(0, dp(4), 0, 0); mid.addView(date);
        card.addView(mid);
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.HORIZONTAL); right.setGravity(Gravity.BOTTOM);
        right.addView(text(diaryVerb(d) + " ", 14, themeText(), false));
        TextView num = text(String.valueOf(Math.abs(d)), 30, themeLight(), true);
        num.setTypeface(numTypeface()); num.setIncludeFontPadding(false); right.addView(num);
        right.addView(text(" 天", 14, themeText(), false));
        card.addView(right);
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { detailEvent = e; detailUnit = 0; render(); }
        });
        return card;
    }
    private void renderCalendarPage() {
        TextView sub = text("记录值得期待的日子", 14, themeSub(), false);
        sub.setLayoutParams(lpMatch(16)); root.addView(sub);
        showCalendar = true;
        renderCalendar();
    }

    // v6.0 轻快色块：颜色控制在四组柔和色块
    private static final int[] BLOCK_BG = {rgb(232,238,251), rgb(253,236,239), rgb(231,242,233), rgb(255,241,226)};
    private static final int[] BLOCK_ACCENT = {rgb(91,106,168), rgb(156,70,96), rgb(66,106,77), rgb(154,91,46)};
    private int blockIndex(Event e) {
        String c = e.category == null ? "" : e.category;
        int idx = categories.indexOf(c);
        if (idx < 0) idx = Math.abs(c.hashCode());
        return idx % BLOCK_BG.length;
    }
    private View categoryDot(Event e) {
        View dot = new View(this);
        GradientDrawable dd = new GradientDrawable(); dd.setShape(GradientDrawable.OVAL);
        dd.setColor(BLOCK_ACCENT[blockIndex(e)]); dot.setBackground(dd);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(8), dp(8));
        lp.rightMargin = dp(6); dot.setLayoutParams(lp); return dot;
    }
    private boolean isTravel(Event e) {
        String n = e.name + e.category;
        return n.contains("旅行") || n.contains("出行") || n.contains("飞机") || n.contains("航班") || n.contains("出发");
    }
    private View blockCard(final Event e) {
        long d = daysDiff(e); int bi = blockIndex(e);
        int accent = themePrimary();
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(alphaColor(themeCard())); bg.setCornerRadius(dp(22));
        bg.setStroke(Math.max(1, dp(1)), themeTint());
        card.setBackground(bg); card.setElevation(dp(2));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView icon = text(emojiFor(e), 20, accent, false); icon.setGravity(Gravity.CENTER);
        GradientDrawable ib = new GradientDrawable(); ib.setShape(GradientDrawable.OVAL);
        ib.setColor(themeTint()); icon.setBackground(ib);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44))); card.addView(icon);
        LinearLayout mid = new LinearLayout(this); mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(12), 0, dp(8), 0);
        mid.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout tagRow = new LinearLayout(this); tagRow.setOrientation(LinearLayout.HORIZONTAL);
        tagRow.setGravity(Gravity.CENTER_VERTICAL); tagRow.addView(categoryDot(e));
        TextView tag = text((e.category == null ? "" : e.category) + (e.pinned ? " 📌" : ""), 12, themeSub(), false);
        tagRow.addView(tag); mid.addView(tagRow);
        TextView name = text(e.name, 17, themeText(), true);
        name.setSingleLine(true); name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(0, dp(2), 0, 0); mid.addView(name);
        Calendar eff = effectiveDate(e);
        TextView date = text(fmt(eff) + " " + WEEK[eff.get(Calendar.DAY_OF_WEEK)-1] + " · 农历" + lunarMonthDay(eff), 12, themeSub(), false);
        date.setSingleLine(true); date.setEllipsize(android.text.TextUtils.TruncateAt.END);
        date.setPadding(0, dp(3), 0, 0); mid.addView(date);
        LinearLayout bar = new LinearLayout(this); bar.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable barBg = new GradientDrawable(); barBg.setColor(themeTint()); barBg.setCornerRadius(dp(2));
        bar.setBackground(barBg);
        View fill = new View(this);
        GradientDrawable fillBg = new GradientDrawable(); fillBg.setColor(accent); fillBg.setCornerRadius(dp(2));
        fill.setBackground(fillBg);
        float frac = progressFor(e);
        fill.setLayoutParams(new LinearLayout.LayoutParams(0, dp(4), Math.max(0.03f, frac)));
        bar.addView(fill);
        View rest = new View(this);
        rest.setLayoutParams(new LinearLayout.LayoutParams(0, dp(4), Math.max(0.03f, 1f - frac)));
        bar.addView(rest);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(4));
        barLp.topMargin = dp(8); bar.setLayoutParams(barLp);
        mid.addView(bar);
        card.addView(mid);
        LinearLayout numRow = new LinearLayout(this); numRow.setOrientation(LinearLayout.HORIZONTAL);
        numRow.setGravity(Gravity.BOTTOM);
        String verb = diaryVerb(d);
        if (!verb.isEmpty()) numRow.addView(text(verb + " ", 13, themeText(), false));
        TextView num = text(String.valueOf(Math.abs(d)), 34, accent, true);
        num.setTypeface(numTypeface()); num.setIncludeFontPadding(false); numRow.addView(num);
        numRow.addView(text(" 天", 13, themeText(), false));
        card.addView(numRow);
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { detailEvent = e; detailUnit = 0; render(); }
        });
        return card;
    }
    private View ticketCard(final Event e) {
        long d = daysDiff(e); int bi = blockIndex(e);
        int accent = themePrimary();
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(alphaColor(themeCard())); bg.setCornerRadius(dp(24));
        bg.setStroke(Math.max(1, dp(1)), themeTint());
        card.setBackground(bg); card.setElevation(dp(2));
        LinearLayout main = new LinearLayout(this); main.setOrientation(LinearLayout.VERTICAL);
        main.setPadding(dp(18), dp(14), dp(14), dp(14));
        main.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout trow=new LinearLayout(this); trow.setOrientation(LinearLayout.HORIZONTAL); trow.setGravity(Gravity.CENTER_VERTICAL);
        trow.addView(categoryDot(e)); trow.addView(text("✈️ 旅行票根", 12, themeSub(), false)); main.addView(trow);
        TextView name = text(e.name, 19, themeText(), true);
        name.setSingleLine(true); name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(0, dp(6), 0, 0); main.addView(name);
        Calendar eff = effectiveDate(e);
        main.addView(text(fmt(eff) + " " + WEEK[eff.get(Calendar.DAY_OF_WEEK)-1] + " · 农历" + lunarMonthDay(eff), 12, themeSub(), false));
        card.addView(main);
        View dash = new View(this) {
            protected void onDraw(Canvas c) {
                Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG); pt.setColor(Color.argb(140, 255, 255, 255));
                pt.setStrokeWidth(dp(2)); pt.setPathEffect(new android.graphics.DashPathEffect(new float[]{dp(5), dp(5)}, 0));
                c.drawLine(getWidth()/2f, dp(10), getWidth()/2f, getHeight()-dp(10), pt);
            }
        };
        dash.setLayoutParams(new LinearLayout.LayoutParams(dp(2), LinearLayout.LayoutParams.MATCH_PARENT));
        card.addView(dash);
        LinearLayout stub = new LinearLayout(this); stub.setOrientation(LinearLayout.VERTICAL);
        stub.setGravity(Gravity.CENTER); stub.setPadding(dp(12), dp(14), dp(16), dp(14));
        String verb = diaryVerb(d);
        if (!verb.isEmpty()) stub.addView(text(verb, 12, themeText(), false));
        TextView num = text(String.valueOf(Math.abs(d)), 34, accent, true);
        num.setTypeface(numTypeface()); num.setIncludeFontPadding(false); stub.addView(num);
        stub.addView(text("天", 12, themeText(), false));
        card.addView(stub);
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { detailEvent = e; detailUnit = 0; render(); }
        });
        return card;
    }
    private View timelineRow(final Event e) {
        long d = daysDiff(e); int bi = blockIndex(e);
        int accent = themePrimary();
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout rail = new LinearLayout(this); rail.setOrientation(LinearLayout.VERTICAL);
        rail.setGravity(Gravity.CENTER_HORIZONTAL);
        rail.setLayoutParams(new LinearLayout.LayoutParams(dp(28), LinearLayout.LayoutParams.MATCH_PARENT));
        TextView dot = text("●", 14, accent, false); dot.setGravity(Gravity.CENTER); rail.addView(dot);
        View line = new View(this);
        GradientDrawable lb = new GradientDrawable(); lb.setColor(tint(accent, 0.35f)); line.setBackground(lb);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(2), 0, 1f);
        llp.topMargin = dp(4); line.setLayoutParams(llp); rail.addView(line);
        row.addView(rail);
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(alphaColor(themeCard())); bg.setCornerRadius(dp(20));
        bg.setStroke(Math.max(1, dp(1)), themeTint());
        card.setBackground(bg); card.setElevation(dp(2));
        card.setPadding(dp(14), dp(12), dp(16), dp(12));
        card.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView icon = text(emojiFor(e), 20, accent, false); icon.setGravity(Gravity.CENTER);
        GradientDrawable ib = new GradientDrawable(); ib.setShape(GradientDrawable.OVAL);
        ib.setColor(themeTint()); icon.setBackground(ib);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40))); card.addView(icon);
        LinearLayout mid = new LinearLayout(this); mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(12), 0, dp(8), 0);
        mid.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Calendar eff = effectiveDate(e);
        mid.addView(text(fmt(eff) + " " + WEEK[eff.get(Calendar.DAY_OF_WEEK)-1], 12, accent, true));
        TextView nm = text(e.name, 16, themeText(), true);
        nm.setSingleLine(true); nm.setEllipsize(android.text.TextUtils.TruncateAt.END); mid.addView(nm);
        card.addView(mid);
        LinearLayout right = new LinearLayout(this); right.setOrientation(LinearLayout.HORIZONTAL);
        right.setGravity(Gravity.BOTTOM);
        String verb = diaryVerb(d);
        if (!verb.isEmpty()) right.addView(text(verb + " ", 12, themeText(), false));
        TextView num = text(String.valueOf(Math.abs(d)), 26, accent, true);
        num.setTypeface(numTypeface()); num.setIncludeFontPadding(false); right.addView(num);
        right.addView(text(" 天", 12, themeText(), false));
        card.addView(right);
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { detailEvent = e; detailUnit = 0; render(); }
        });
        row.addView(card);
        return row;
    }
    private void renderHome() {
        TextView sub = text("记录值得期待的日子", 14, themeSub(), false);
        sub.setLayoutParams(lpMatch(12));
        root.addView(sub);
        // today reminder bar: today's date + days to nearest event
        Calendar now = today();
        Event nearest = null; long nearestD = Long.MAX_VALUE; int todayCount = 0;
        for (Event e : events) {
            if (e.archived || e.hidden) continue;
            long d = daysDiff(e);
            if (d == 0) todayCount++;
            if (d >= 0 && d < nearestD) { nearestD = d; nearest = e; }
        }
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greet = hour < 5 ? "夜深了" : hour < 9 ? "早上好" : hour < 12 ? "上午好"
                : hour < 14 ? "中午好" : hour < 18 ? "下午好" : hour < 23 ? "晚上好" : "夜深了";
        String dynCopy;
        if (nearest == null) dynCopy = "今天还没有特别的日子\n记下一个吧";
        else if (nearestD == 0) dynCopy = todayCount > 1 ? "今天有" + todayCount + "个重要日子" : "今天是" + nearest.name;
        else if (nearestD == 1) dynCopy = "距离" + nearest.name + "还有1天";
        else if (nearestD <= 7) dynCopy = "距离" + nearest.name + "还有" + nearestD + "天";
        else if (nearestD <= 30) dynCopy = "距离" + nearest.name + "还有" + nearestD + "天";
        else dynCopy = "距离" + nearest.name + "还有" + nearestD + "天";
        final Event nearestF = nearest;
        LinearLayout overview = new LinearLayout(this);
        overview.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable ovBg = new GradientDrawable();
        ovBg.setColor(themeNight() ? themeCard() : alphaColor(themeCard())); ovBg.setCornerRadius(dp(20));
        ovBg.setStroke(Math.max(1, dp(1)), tint(themePrimary(), 0.45f));
        overview.setBackground(ovBg); overview.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams ovLp = lpMatch(14); ovLp.topMargin = dp(4); overview.setLayoutParams(ovLp);
        LinearLayout ovLeft = new LinearLayout(this); ovLeft.setOrientation(LinearLayout.VERTICAL);
        ovLeft.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        ovLeft.addView(text("今天 · " + greet, 12, themeSub(), false));
        TextView ovDate = text((now.get(Calendar.MONTH)+1) + "月" + now.get(Calendar.DAY_OF_MONTH) + "日 · " + WEEK[now.get(Calendar.DAY_OF_WEEK) - 1], 17, themeText(), true);
        ovDate.setSingleLine(true); ovLeft.addView(ovDate);
        TextView ovLunar = text("农历 " + lunarStr(now), 12, themeSub(), false);
        ovLunar.setPadding(0, dp(2), 0, 0); ovLeft.addView(ovLunar);
        final TextView petSpeech = text("拖我 · 点我说话 · 长按换形象", 11, themePrimary(), false);
        petSpeech.setPadding(0, dp(3), 0, 0); ovLeft.addView(petSpeech);
        final int[] petMood = {prefs().getInt("pet_mood", 60)};
        long petDay = prefs().getLong("pet_mood_day", 0);
        long todayDay = now.getTimeInMillis() / 86400000L;
        if (petDay > 0 && todayDay > petDay) petMood[0] = Math.max(10, petMood[0] - (int)Math.min(30, (todayDay-petDay)*10));
        prefs().edit().putInt("pet_mood", petMood[0]).putLong("pet_mood_day", todayDay).apply();
        final FrameLayout pet = new FrameLayout(this);
        GradientDrawable petBg = new GradientDrawable(); petBg.setShape(GradientDrawable.OVAL);
        petBg.setColor(themeNight() ? themeTint() : Color.WHITE);
        petBg.setStroke(Math.max(1, dp(3)), themePrimary()); pet.setElevation(dp(4)); pet.setContentDescription("桌宠，点我聊聊，长按换形象");
        pet.setBackground(petBg);
        pet.setClipToOutline(true);
        pet.setOutlineProvider(new android.view.ViewOutlineProvider() {
            public void getOutline(View v, android.graphics.Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
        });
        File petFile = new File(getFilesDir(), "pet_custom.jpg");
        Bitmap petBmp = prefs().getBoolean("pet_custom", false) && petFile.exists()
                ? BitmapFactory.decodeFile(petFile.getAbsolutePath()) : null;
        if (petBmp != null) {
            ImageView petImg = new ImageView(this);
            petImg.setImageBitmap(petBmp); petImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
            pet.addView(petImg, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        } else {
            TextView petCat = text("🐱", 34, themePrimary(), false);
            petCat.setGravity(Gravity.CENTER);
            pet.addView(petCat, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        }
        LinearLayout.LayoutParams petLp = new LinearLayout.LayoutParams(dp(62), dp(62));
        petLp.rightMargin = dp(10); pet.setLayoutParams(petLp);
        final Runnable petLong = new Runnable() { public void run() {
                new ThemedBuilder(MainActivity.this)
                    .setTitle("桌宠形象")
                    .setItems(new String[]{"从相册选图片做2D小人", "恢复小猫", "回到原位"}, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            if (which == 0) {
                                Intent i = new Intent(Intent.ACTION_PICK); i.setType("image/*");
                                try { startActivityForResult(Intent.createChooser(i, "选择桌宠图片"), 96); }
                                catch (Exception e) { Toast.makeText(MainActivity.this, "打不开相册", Toast.LENGTH_SHORT).show(); }
                            } else if (which == 1) {
                                prefs().edit().putBoolean("pet_custom", false).apply();
                                new File(getFilesDir(), "pet_custom.jpg").delete(); render();
                            } else pet.animate().translationX(0).translationY(0).setDuration(220).start();
                        }
                    }).show();
        }};
        final String[] petLines = nearest == null
            ? new String[]{"喵～加个日子吧", "今天也要开心呀", "点 ＋ 记下期待吧", "喂我一点好吃的嘛"}
            : nearestD == 0 ? new String[]{"🎉 今天就是「" + nearest.name + "」！", "喵呜～值得庆祝", "别忘了拍照留念", "今天心情超好！"}
            : nearestD == 1 ? new String[]{"明天就是「" + nearest.name + "」啦", "今晚早点休息哦", "喵～准备好了吗", "陪我玩一会儿吧"}
            : new String[]{"「" + nearest.name + "」还有 " + nearestD + " 天", "慢慢期待，我陪你等", "喵～今天也要加油", "拖我走走也行哦"};
        final int[] petIdx = {0};
        final TextView[] moodRef = new TextView[1];
        final View[] moodFillRef = new View[1];
        final Runnable[] moodUpdate = new Runnable[1];
        moodUpdate[0] = new Runnable() { public void run() {
            petMood[0] = Math.max(0, Math.min(100, petMood[0]));
            prefs().edit().putInt("pet_mood", petMood[0]).putLong("pet_mood_day", todayDay).apply();
            if (moodRef[0] != null) moodRef[0].setText("心情 " + petMood[0] + (petMood[0]>=80?" · 超开心 😻":petMood[0]>=55?" · 开心 😺":petMood[0]>=30?" · 一般 🐱":" · 想被陪陪 🥺"));
            if (moodFillRef[0] != null) moodFillRef[0].post(new Runnable(){public void run(){
                View parent=(View)moodFillRef[0].getParent();
                if(parent!=null) moodFillRef[0].setLayoutParams(new FrameLayout.LayoutParams((int)(parent.getWidth()*petMood[0]/100f), dp(6)));
            }});
        }};
        final Runnable petTalk = new Runnable() { public void run() {
            petSpeech.setText(petLines[petIdx[0] % petLines.length]); petIdx[0]++;
            petMood[0] += 2; moodUpdate[0].run();
            pet.animate().cancel(); pet.setScaleX(1f); pet.setScaleY(1f);
            float keepY = pet.getTranslationY();
            pet.animate().scaleX(1.22f).scaleY(0.82f).setDuration(110)
                .withEndAction(new Runnable() { public void run() {
                    pet.animate().scaleX(0.94f).scaleY(1.16f).translationY(keepY-dp(10)).setDuration(140)
                        .withEndAction(new Runnable() { public void run() {
                            pet.animate().scaleX(1f).scaleY(1f).translationY(keepY).setDuration(160).start();
                        }}).start();
                }}).start();
        }};
        pet.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY, startTX, startTY; long downT; boolean moved, longFired;
            public boolean onTouch(View v, android.view.MotionEvent ev) {
                if (ev.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    downX = ev.getRawX(); downY = ev.getRawY(); startTX = v.getTranslationX(); startTY = v.getTranslationY();
                    downT = System.currentTimeMillis(); moved = false; longFired = false;
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    v.postDelayed(new Runnable(){public void run(){ if(!moved && System.currentTimeMillis()-downT>=480){ longFired=true; petLong.run(); } }}, 500);
                    return true;
                } else if (ev.getAction() == android.view.MotionEvent.ACTION_MOVE) {
                    float dx = ev.getRawX()-downX, dy = ev.getRawY()-downY;
                    if (Math.abs(dx) > dp(8) || Math.abs(dy) > dp(8)) moved = true;
                    if (moved) {
                        v.setTranslationX(Math.max(-dp(10), Math.min(dp(220), startTX+dx)));
                        v.setTranslationY(Math.max(-dp(46), Math.min(dp(46), startTY+dy)));
                        petSpeech.setText("哇～被你拖着走啦");
                    }
                    return true;
                } else if (ev.getAction() == android.view.MotionEvent.ACTION_UP || ev.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                    if (!moved && !longFired && System.currentTimeMillis()-downT < 480) petTalk.run();
                    else if (moved) { petMood[0] += 3; moodUpdate[0].run(); petSpeech.setText("嘿嘿，好玩！长按可回到原位"); }
                    return true;
                }
                return true;
            }
        });
        LinearLayout ovTop = new LinearLayout(this); ovTop.setOrientation(LinearLayout.HORIZONTAL); ovTop.setGravity(Gravity.CENTER_VERTICAL);
        ovTop.addView(pet);
        ovTop.addView(ovLeft);
        TextView ovNear = text(dynCopy, 14, themeText(), false);
        ovNear.setPadding(dp(8), 0, 0, 0);
        ovNear.setLayoutParams(new LinearLayout.LayoutParams(dp(118), LinearLayout.LayoutParams.WRAP_CONTENT));
        ovNear.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        ovNear.setSingleLine(false); ovNear.setMaxLines(2);
        ovNear.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ovTop.addView(ovNear);
        overview.addView(ovTop);
        LinearLayout moodRow = new LinearLayout(this); moodRow.setOrientation(LinearLayout.HORIZONTAL); moodRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams moodLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        moodLp.topMargin = dp(10); moodRow.setLayoutParams(moodLp);
        LinearLayout moodLeft = new LinearLayout(this); moodLeft.setOrientation(LinearLayout.VERTICAL);
        moodLeft.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final TextView moodText = text("", 12, themePrimary(), true); moodRef[0] = moodText; moodLeft.addView(moodText);
        FrameLayout moodBar = new FrameLayout(this);
        GradientDrawable moodBg = new GradientDrawable(); moodBg.setColor(tint(themePrimary(),0.16f)); moodBg.setCornerRadius(dp(3)); moodBar.setBackground(moodBg);
        View moodFill = new View(this); GradientDrawable moodFg = new GradientDrawable(); moodFg.setColor(themePrimary()); moodFg.setCornerRadius(dp(3)); moodFill.setBackground(moodFg);
        moodFillRef[0] = moodFill; moodBar.addView(moodFill, new FrameLayout.LayoutParams(0, dp(6)));
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6)); barLp.topMargin=dp(4); barLp.rightMargin=dp(10); moodBar.setLayoutParams(barLp);
        moodLeft.addView(moodBar); moodRow.addView(moodLeft);
        Button feedBtn = btn("🍪 喂食", true, new Act(){ public void run(){
            petMood[0] += 12; moodUpdate[0].run(); petSpeech.setText("好吃好吃，谢谢你！😻");
            pet.animate().scaleX(1.28f).scaleY(1.28f).setDuration(160).withEndAction(new Runnable(){public void run(){pet.animate().scaleX(1f).scaleY(1f).setDuration(180).start();}}).start();
        }});
        Button playBtn = btn("🧶 玩耍", false, new Act(){ public void run(){
            petMood[0] += 8; moodUpdate[0].run(); petSpeech.setText("来追毛线球啦！🧶");
            float keepX = pet.getTranslationX();
            pet.animate().translationX(keepX+dp(36)).rotation(12f).setDuration(180).withEndAction(new Runnable(){public void run(){
                pet.animate().translationX(keepX).rotation(0f).setDuration(220).start();}}).start();
        }});
        LinearLayout.LayoutParams fbLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(38)); fbLp.rightMargin=dp(8); feedBtn.setLayoutParams(fbLp);
        playBtn.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(38)));
        moodRow.addView(feedBtn); moodRow.addView(playBtn);
        overview.addView(moodRow);
        moodUpdate[0].run();
        overview.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (nearestF != null) { detailEvent = nearestF; detailUnit = 0; render(); }
                else { tab = 4; calYear = now.get(Calendar.YEAR); calMonth = now.get(Calendar.MONTH);
                       calSelDay = now.get(Calendar.DAY_OF_MONTH); render(); }
            }
        });
        LinearLayout chips = new LinearLayout(this); chips.setOrientation(LinearLayout.HORIZONTAL);
        ArrayList<String> chipCats = new ArrayList<String>(); chipCats.add("全部"); chipCats.addAll(categories);
        for (String cc : chipCats) {
            final String cat = cc.equals("全部") ? null : cc;
            Button chip = btn(cc + " " + countIn(cat), (cat==null && filterCategory==null) || cc.equals(filterCategory), new Act(){ public void run(){ filterCategory=cat; render(); }});
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = dp(8); chip.setLayoutParams(clp); chips.addView(chip);
        }
        Button tpl = btn("模板", false, new Act(){ public void run(){ showEventLibrary(); }});
        chips.addView(tpl);
        final HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setHorizontalFadingEdgeEnabled(true); chipScroll.setFadingEdgeLength(dp(36));
        chips.setPadding(0, 0, dp(34), 0); chipScroll.addView(chips);
        FrameLayout chipWrap = new FrameLayout(this);
        chipScroll.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        chipWrap.addView(chipScroll);
        final TextView chipHint = text("›", 22, themePrimary(), true);
        chipHint.setGravity(Gravity.CENTER);
        GradientDrawable hintBg = new GradientDrawable(); hintBg.setShape(GradientDrawable.OVAL);
        hintBg.setColor(alphaColor(themeCard())); hintBg.setStroke(Math.max(1, dp(1)), tint(themePrimary(), 0.35f));
        chipHint.setBackground(hintBg); chipHint.setElevation(dp(3));
        FrameLayout.LayoutParams hintLp = new FrameLayout.LayoutParams(dp(30), dp(30), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        chipHint.setLayoutParams(hintLp);
        chipHint.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { chipScroll.smoothScrollBy(dp(180), 0); }
        });
        chipWrap.addView(chipHint);
        chipWrap.setLayoutParams(lpMatch(12)); root.addView(chipWrap);
        View mood = moodBanner(); if (mood != null) root.addView(mood);
        if (showSearch) {
            LinearLayout srow = new LinearLayout(this);
            srow.setOrientation(LinearLayout.HORIZONTAL);
            final EditText search = new EditText(this);
            search.setHint("搜索日子…"); search.setText(searchQuery);
            search.setTextColor(themeText()); search.setBackground(glass(16));
            search.setPadding(dp(14), dp(8), dp(14), dp(8));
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
            srow.setLayoutParams(lpMatch(14)); root.addView(srow);
        }
        ArrayList<Event> list = visibleEvents();
        if (list.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL); empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setBackground(glass(20)); empty.setPadding(dp(22), dp(36), dp(22), dp(36));
            empty.setLayoutParams(lpMatch(14));
            boolean filtering = !searchQuery.isEmpty() || filterCategory != null;
            empty.addView(text(filtering ? "🔍" : "🌱", 40, themeText(), false));
            TextView t = text(filtering ? "没有找到日子" : "还没有日子", 20, themeText(), true);
            t.setPadding(0, dp(10), 0, 0); empty.addView(t);
            TextView h = text(filtering ? "换个关键词，或清除筛选看看全部"
                    : "点右下角 ＋，记下第一个值得期待的日子", 14, themeSub(), false);
            h.setPadding(0, dp(6), 0, 0); empty.addView(h);
            if (filtering) {
                Button clearBtn = btn("清除筛选", true, new Act() {
                    public void run() { searchQuery = ""; filterCategory = null; render(); }
                });
                LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                clp2.topMargin = dp(14); clearBtn.setLayoutParams(clp2);
                empty.addView(clearBtn);
            }
            root.addView(empty);
            root.addView(overview);
            return;
        }
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL); head.setGravity(Gravity.CENTER_VERTICAL);
        TextView ht = text("接下来的日子", 20, themeText(), true);
        ht.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(ht);
        TextView all = text(filterCategory == null ? "全部 ›" : filterCategory + " ›", 14, themeSub(), false);
        all.setPadding(dp(10), dp(8), dp(2), dp(8));
        all.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showCategories = true; render(); }
        });
        head.addView(all);
        head.setLayoutParams(lpMatch(12)); root.addView(head);
        boolean timeline = prefs().getInt("home_view", 0) == 1;
        if (timeline) {
            for (int i = 0; i < list.size(); i++) {
                View row = timelineRow(list.get(i));
                row.setLayoutParams(lpMatch(10));
                row.setAlpha(0f); row.setTranslationY(dp(14));
                final View fr = row; final int delay = i * 50;
                row.postDelayed(new Runnable() { public void run() {
                    fr.animate().alpha(1f).translationY(0f).setDuration(300).start(); } }, delay);
                root.addView(row);
            }
        } else {
            for (int i = 0; i < list.size(); i++) {
                Event e = list.get(i);
                View card = isTravel(e) ? ticketCard(e) : blockCard(e);
                card.setLayoutParams(lpMatch(10));
                card.setAlpha(0f); card.setTranslationY(dp(14));
                final View fc = card; final int delay = i * 40;
                card.postDelayed(new Runnable() { public void run() {
                    fc.animate().alpha(1f).translationY(0f).setDuration(300).start(); } }, delay);
                root.addView(card);
            }
        }
        root.addView(overview);
    }

    private String emojiFor(Event e) {
        String n = e.name + e.category;
        if (n.contains("生日")) return "🎂";
        if (n.contains("过年") || n.contains("春节")) return "🧧";
        if (n.contains("圣诞")) return "🎄";
        if (n.contains("中秋")) return "🌕";
        if (n.contains("端午")) return "🐲";
        if (n.contains("情人")) return "💘";
        if (n.contains("纪念") || n.contains("在一起") || n.contains("结婚")) return "💍";
        if (n.contains("考试") || n.contains("答辩") || n.contains("论文") || n.contains("学习")) return "📚";
        if (n.contains("工作")) return "💼";
        if (n.contains("旅行") || n.contains("飞机") || n.contains("出行")) return "✈️";
        if (n.contains("生活")) return "🏠";
        if (n.contains("节日") || n.contains("元旦") || n.contains("国庆")) return "🎉";
        return "📅";
    }
    private float progressFor(Event e) {
        long d = daysDiff(e);
        float p;
        if (d == 0) p = 1f;
        else if (d > 0) {
            long total = 365;
            if (e.createdAt > 0) total = Math.max(1, (effectiveDate(e).getTimeInMillis() - e.createdAt) / 86400000L);
            p = 1f - (float) d / (float) Math.max(total, d);
        } else p = Math.min(0.95f, 0.15f + Math.abs(d) / 730f);
        return Math.max(0.03f, Math.min(1f, p));
    }
    private int tint(int color, float f) {
        return Color.rgb((int)(Color.red(color)*f + 255*(1-f)), (int)(Color.green(color)*f + 255*(1-f)), (int)(Color.blue(color)*f + 255*(1-f)));
    }
    private View ringView(final float frac, final int color, int sizeDp, final String center) {
        View v = new View(this) {
            protected void onDraw(Canvas c) {
                float sw = dp(5); float r = (Math.min(getWidth(), getHeight()) - sw) / 2f;
                float cx = getWidth() / 2f, cy = getHeight() / 2f;
                Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG); bg.setStyle(Paint.Style.STROKE);
                bg.setStrokeWidth(sw); bg.setColor(tint(color, 0.18f));
                c.drawCircle(cx, cy, r, bg);
                Paint fg = new Paint(Paint.ANTI_ALIAS_FLAG); fg.setStyle(Paint.Style.STROKE);
                fg.setStrokeWidth(sw); fg.setStrokeCap(Paint.Cap.ROUND); fg.setColor(color);
                c.drawArc(cx - r, cy - r, cx + r, cy + r, -90, 360f * frac, false, fg);
                if (center != null) {
                    Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG); tp.setColor(color);
                    tp.setTextSize(dp(13)); tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setTextAlign(Paint.Align.CENTER);
                    c.drawText(center, cx, cy + dp(5), tp);
                }
            }
        };
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return v;
    }
    private View eventCard(final Event e) {
        long d = daysDiff(e);
        final int color = themePrimary();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(alphaColor(tint(color, 0.08f))); cardBg.setCornerRadius(dp(16));
        cardBg.setStroke(Math.max(1, dp(1)), tint(color, 0.25f));
        card.setBackground(cardBg); card.setElevation(dp(1));
        card.setPadding(dp(16), dp(14), dp(16), dp(0));
        LinearLayout topRow = new LinearLayout(this); topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout left = new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView title = text((e.pinned ? "📌 " : "") + e.name, 16, Color.rgb(71, 85, 105), false);
        left.addView(title);
        Calendar eff = effectiveDate(e);
        TextView date = text(fmt(eff) + " · " + WEEK[eff.get(Calendar.DAY_OF_WEEK) - 1] + " · " + lunarStr(eff), 12, Color.rgb(148, 163, 184), false);
        left.addView(date);
        topRow.addView(left);
        TextView emoji = text(emojiFor(e), 26, Color.BLACK, false);
        topRow.addView(emoji);
        card.addView(topRow);
        LinearLayout mid = new LinearLayout(this); mid.setOrientation(LinearLayout.HORIZONTAL);
        mid.setGravity(Gravity.CENTER_VERTICAL); mid.setPadding(0, dp(10), 0, dp(12));
        LinearLayout pill = new LinearLayout(this); pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable pillBg = new GradientDrawable(); pillBg.setColor(alphaColor(themeCard()));
        pillBg.setCornerRadius(dp(999)); pill.setBackground(pillBg);
        pill.setPadding(dp(14), dp(4), dp(14), dp(4));
        String verb = prefs().getBoolean("hide_affix", false) ? "" : (d == 0 ? "就是今天" : (d > 0 ? "还有" : "已经"));
        if (!verb.isEmpty()) pill.addView(text(verb + " ", 14, color, false));
        final TextView num = text(String.valueOf(Math.abs(d)), 34, color, true);
        num.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)); num.setLetterSpacing(-0.02f);
        pill.addView(num);
        pill.addView(text(" 天", 14, color, false));
        mid.addView(pill);
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f)); mid.addView(spacer);
        mid.addView(ringView(progressFor(e), color, 44, null));
        card.addView(mid);
        // thin progress bar at card bottom
        FrameLayout bar = new FrameLayout(this);
        GradientDrawable barBg = new GradientDrawable(); barBg.setColor(tint(color, 0.15f));
        barBg.setCornerRadius(dp(2)); bar.setBackground(barBg);
        View fill = new View(this);
        GradientDrawable fillBg = new GradientDrawable(); fillBg.setColor(color); fillBg.setCornerRadius(dp(2));
        fill.setBackground(fillBg);
        final float frac = progressFor(e);
        bar.addView(fill, new FrameLayout.LayoutParams(0, dp(4)));
        bar.post(new Runnable() { public void run() {
            // width set after layout via parent card width estimate
        }});
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(4));
        blp.bottomMargin = dp(0); bar.setLayoutParams(blp);
        // set fill width proportionally once measured
        final FrameLayout fbar = bar; final View ffill = fill;
        bar.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int orr, int ob) {
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams((int)((r - l) * frac), dp(4));
                ffill.setLayoutParams(lp);
            }
        });
        card.addView(bar);
        if (e.bgPath != null && !e.bgPath.isEmpty()) {
            try {
                Bitmap bm = BitmapFactory.decodeFile(e.bgPath);
                if (bm != null) { BitmapDrawable bd = new BitmapDrawable(getResources(), bm); bd.setAlpha(70); card.setBackground(bd); }
            } catch (Exception ignored) {}
        }
        card.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, android.view.MotionEvent ev) {
                if (ev.getAction() == android.view.MotionEvent.ACTION_DOWN)
                    v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
                else if (ev.getAction() == android.view.MotionEvent.ACTION_UP || ev.getAction() == android.view.MotionEvent.ACTION_CANCEL)
                    v.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                return false;
            }
        });
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                num.animate().scaleX(1.18f).scaleY(1.18f).setDuration(110)
                    .withEndAction(new Runnable() { public void run() {
                        detailEvent = e; detailUnit = 0; render(); } }).start();
            }
        });
        return card;
    }

    private void renderCategories() {
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        Button back = btn("‹ 返回", false, new Act() { public void run() { showCategories = false; render(); } });
        head.addView(back);
        TextView t = text("分类", 24, curSkin.text, true); t.setPadding(dp(12), 0, 0, 0); head.addView(t);
        head.setLayoutParams(lpMatch(14)); root.addView(head);
        ArrayList<String> cats = new ArrayList<String>(); cats.add(null); cats.addAll(categories);
        for (int i = 0; i < cats.size(); i += 2) {
            LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(categoryCover(cats.get(i), i));
            if (i + 1 < cats.size()) row.addView(categoryCover(cats.get(i + 1), i + 1));
            else { View sp = new View(this); sp.setLayoutParams(lpWeight()); row.addView(sp); }
            row.setLayoutParams(lpMatch(12)); root.addView(row);
        }
        TextView tip = text("双列封面网格 · 点开看该分类", 12, curSkin.sub, false);
        tip.setGravity(Gravity.CENTER); root.addView(tip);
    }
    private View categoryCover(final String cat, int idx) {
        int color = themePrimary();
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable(); bg.setColor(alphaColor(themeCard()));
        bg.setCornerRadius(dp(16)); bg.setStroke(Math.max(1, dp(1)), themeTint());
        card.setBackground(bg); card.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(150), 1f);
        lp.setMargins(dp(4), 0, dp(4), 0); card.setLayoutParams(lp);
        Event fake = new Event(); fake.name = cat == null ? "全部" : cat; fake.category = cat == null ? "" : cat;
        card.addView(text(cat == null ? "🌍" : emojiFor(fake), 30, Color.BLACK, false));
        TextView name = text(cat == null ? "全部" : cat, 18, Color.rgb(31, 41, 55), true);
        name.setPadding(0, dp(10), 0, 0); card.addView(name);
        int cnt = countIn(cat);
        card.addView(text(cnt + " 个", 13, Color.rgb(100, 116, 139), false));
        FrameLayout bar = new FrameLayout(this);
        GradientDrawable bb = new GradientDrawable(); bb.setColor(tint(color, 0.15f)); bb.setCornerRadius(dp(2));
        bar.setBackground(bb);
        View fill = new View(this);
        GradientDrawable fb = new GradientDrawable(); fb.setColor(color); fb.setCornerRadius(dp(2));
        fill.setBackground(fb);
        final float frac = Math.min(1f, cnt / 6f);
        bar.addView(fill, new FrameLayout.LayoutParams(0, dp(4)));
        final View ff = fill;
        bar.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int orr, int ob) {
                ff.setLayoutParams(new FrameLayout.LayoutParams((int)((r - l) * Math.max(0.08f, frac)), dp(4)));
            }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(4));
        blp.topMargin = dp(8); bar.setLayoutParams(blp); card.addView(bar);
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { filterCategory = cat; showCategories = false; tab = 0; render(); }
        });
        return card;
    }

    private void renderDetail() {
        final Event e = detailEvent;
        long d = daysDiff(e);
        final int color = themePrimary();
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        Button back = btn("‹ 返回", false, new Act() { public void run() { detailEvent = null; render(); } });
        head.addView(back);
        Button edit = btn("编辑", false, new Act() { public void run() { showEditor(e); } });
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        elp.leftMargin = dp(8); edit.setLayoutParams(elp); head.addView(edit);
        head.setLayoutParams(lpMatch(14)); root.addView(head);
        LinearLayout frameCard = new LinearLayout(this); frameCard.setOrientation(LinearLayout.VERTICAL);
        frameCard.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable fbg = new GradientDrawable(); fbg.setColor(alphaColor(tint(color, 0.07f)));
        fbg.setCornerRadius(dp(24)); fbg.setStroke(Math.max(1, dp(1)), tint(color, 0.30f));
        frameCard.setBackground(fbg); frameCard.setPadding(dp(20), dp(28), dp(20), dp(28));
        frameCard.setLayoutParams(lpMatch(16));
        TextView emoji = text(emojiFor(e), 44, Color.BLACK, false); emoji.setGravity(Gravity.CENTER);
        frameCard.addView(emoji);
        TextView name = text(e.name, 26, tint(color, 0.75f), true); name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(10), 0, 0); frameCard.addView(name);
        String verb = d == 0 ? "就是今天" : (d > 0 ? "还有" : "已经");
        TextView verbTv = text(verb, 15, color, false); verbTv.setGravity(Gravity.CENTER);
        frameCard.addView(verbTv);
        long abs = Math.abs(d);
        final long val; final String unit;
        if (detailUnit == 1) { val = abs / 7; unit = "周"; }
        else if (detailUnit == 2) { val = abs / 30; unit = "月"; }
        else if (detailUnit == 3) { val = abs * 24; unit = "小时"; }
        else if (detailUnit == 4) { val = abs * 24 * 60; unit = "分钟"; }
        else { val = abs; unit = "天"; }
        LinearLayout circle = new LinearLayout(this); circle.setOrientation(LinearLayout.VERTICAL);
        circle.setGravity(Gravity.CENTER);
        GradientDrawable cbg = new GradientDrawable(); cbg.setShape(GradientDrawable.OVAL);
        cbg.setColor(alphaColor(themeCard())); cbg.setStroke(Math.max(1, dp(1)), tint(color, 0.45f));
        circle.setBackground(cbg);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(210), dp(210));
        clp.topMargin = dp(16); clp.bottomMargin = dp(16); circle.setLayoutParams(clp);
        final TextView big = text("0", 72, color, true);
        big.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        big.setGravity(Gravity.CENTER); circle.addView(big);
        TextView unitTv = text(unit, 17, color, false); unitTv.setGravity(Gravity.CENTER);
        circle.addView(unitTv);
        frameCard.addView(circle);
        // rolling count animation
        android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofInt(0, (int) Math.min(val, Integer.MAX_VALUE));
        anim.setDuration(650);
        anim.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(android.animation.ValueAnimator a) {
                big.setText(String.valueOf(a.getAnimatedValue()));
            }
        });
        anim.start();
        Calendar eff = effectiveDate(e);
        TextView date = text(fmt(eff) + " · " + WEEK[eff.get(Calendar.DAY_OF_WEEK) - 1], 15, Color.rgb(71, 85, 105), false);
        date.setGravity(Gravity.CENTER); frameCard.addView(date);
        TextView lunar = text("农历 " + lunarStr(eff), 13, Color.rgb(148, 163, 184), false);
        lunar.setGravity(Gravity.CENTER); frameCard.addView(lunar);
        if (prefs().getBoolean("detail_ring", true)) {
            View ring = ringView(progressFor(e), color, 64, Math.round(progressFor(e) * 100) + "%");
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(dp(64), dp(64));
            rlp.topMargin = dp(16); ring.setLayoutParams(rlp); frameCard.addView(ring);
        }
        root.addView(frameCard);
        String[] units = {"天", "周", "月", "小时", "分钟"};
        LinearLayout urow = new LinearLayout(this); urow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < units.length; i++) {
            final int ui = i;
            Button ub = btn(units[i], detailUnit == i, new Act() { public void run() { detailUnit = ui; render(); } });
            ub.setLayoutParams(lpWeight()); urow.addView(ub);
        }
        urow.setLayoutParams(lpMatch(14)); root.addView(urow);
        LinearLayout info = new LinearLayout(this); info.setOrientation(LinearLayout.VERTICAL);
        info.setBackground(glass(20)); info.setPadding(dp(18),dp(16),dp(18),dp(16)); info.setLayoutParams(lpMatch(12));
        String remind = e.remindDays < 0 ? "关闭" : (e.remindDays == 0 ? "当天提醒" : e.remindDays == 30 ? "提前30天提醒" : e.remindDays == 7 ? "提前一周提醒" : "提前"+e.remindDays+"天提醒");
        String repeat = new String[]{"不重复","每周","每月","每年","农历每年"}[Math.max(0,Math.min(4,e.repeatMode))];
        String status = d == 0 ? "就是今天" : (e.archived ? "已归档" : (e.hidden ? "已隐藏" : "进行中"));
        info.addView(text("完整日期：" + fmt(eff) + " " + WEEK[eff.get(Calendar.DAY_OF_WEEK)-1] + " · 农历" + lunarStr(eff), 15, curSkin.text, false));
        info.addView(text("计算说明：按自然日计算（目标日0点减今天0点）；小时/分钟为自然日×24/×1440，非精确时刻倒计时。", 13, themeSub(), false));
        info.addView(text("状态：" + status + "　分类：" + e.category, 15, curSkin.text, false));
        info.addView(text("提醒：" + remind + "　重复：" + repeat + (e.repeatMode>0 ? "　下一次：" + fmtShort(eff) : ""), 15, curSkin.text, false));
        if ((e.repeatMode == 2 || e.repeatMode == 3) && parseDate(e.date).get(Calendar.DAY_OF_MONTH) > 28)
            info.addView(text("无该日规则：" + (e.monthEndRule == 1 ? "顺延到下月1日（如每月31号，2月没有31号则3月1日）" : "提前到当月最后一天（如每月31号，2月则2月最后一天）") + "，可在编辑页修改。", 13, themeSub(), false));
        if (e.note != null && !e.note.isEmpty()) info.addView(text("备注：" + e.note, 15, curSkin.text, false));
        if (e.bgPath != null && !e.bgPath.isEmpty()) {
            try { Bitmap bm = BitmapFactory.decodeFile(e.bgPath); if (bm != null) {
                android.widget.ImageView iv = new android.widget.ImageView(this); iv.setImageBitmap(bm);
                iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(180));
                ilp.topMargin = dp(10); iv.setLayoutParams(ilp); info.addView(iv);
            }} catch (Exception ignored) {}
        }
        root.addView(info);
        Button archBtn = btn(e.archived ? "取消归档" : "归档这个日子", false, new Act() { public void run() { e.archived = !e.archived; save(); render(); } });
        archBtn.setLayoutParams(lpMatch(10)); root.addView(archBtn);
        Button share = btn("生成分享海报（选模板）", true, new Act() { public void run() { chooseShareTemplate(e); } });
        share.setLayoutParams(lpMatch(10)); root.addView(share);
        Button ro = btn("只读分享（文本）", false, new Act() { public void run() {
            Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, "【只读分享】" + e.name + " " + verb + " " + Math.abs(d) + "天\n日期：" + fmt(eff) + " " + WEEK[eff.get(Calendar.DAY_OF_WEEK)-1] + " 农历" + lunarStr(eff) + "\n分类：" + e.category + (e.note==null||e.note.isEmpty()?"":"\n备注："+e.note));
            startActivity(Intent.createChooser(i, "只读分享"));
        }});
        ro.setLayoutParams(lpMatch(10)); root.addView(ro);
    }

    private int t0Year() { return today().get(Calendar.YEAR); }
    private int t0Month() { return today().get(Calendar.MONTH); }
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
        Calendar midMonth = Calendar.getInstance(); midMonth.clear(); midMonth.set(calYear, calMonth, 15);
        String gzYear = lunarStr(midMonth);
        if (gzYear.contains("年")) gzYear = gzYear.substring(0, gzYear.indexOf("年") + 1);
        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL); titleBox.setGravity(Gravity.CENTER);
        titleBox.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView title = text(calYear + "年" + (calMonth + 1) + "月", 17, themeText(), true);
        title.setGravity(Gravity.CENTER); titleBox.addView(title);
        TextView gz = text("农历" + gzYear, 12, themeSub(), false);
        gz.setGravity(Gravity.CENTER); titleBox.addView(gz);
        head.addView(titleBox);
        Button next = btn("›", false, new Act() {
            public void run() { calMonth++; if (calMonth > 11) { calMonth = 0; calYear++; } render(); }
        });
        next.setLayoutParams(new LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT));
        head.addView(next);
        box.addView(head);
        boolean isCurrentMonth = t0Year() == calYear && t0Month() == calMonth;
        if (!isCurrentMonth) {
            Button backToday = btn("回到今天", false, new Act() {
                public void run() {
                    Calendar tt = today();
                    calYear = tt.get(Calendar.YEAR); calMonth = tt.get(Calendar.MONTH);
                    calSelDay = tt.get(Calendar.DAY_OF_MONTH); render();
                }
            });
            LinearLayout.LayoutParams btlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            btlp.gravity = Gravity.CENTER_HORIZONTAL; btlp.topMargin = dp(4);
            backToday.setLayoutParams(btlp);
            box.addView(backToday);
        }
        // swipe left/right to change month
        final float[] touchX = new float[1];
        box.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, android.view.MotionEvent ev) {
                if (ev.getAction() == android.view.MotionEvent.ACTION_DOWN) touchX[0] = ev.getX();
                else if (ev.getAction() == android.view.MotionEvent.ACTION_UP) {
                    float dx = ev.getX() - touchX[0];
                    if (Math.abs(dx) > dp(70)) {
                        if (dx < 0) { calMonth++; if (calMonth > 11) { calMonth = 0; calYear++; } }
                        else { calMonth--; if (calMonth < 0) { calMonth = 11; calYear--; } }
                        calSelDay = 1; render(); return true;
                    }
                }
                return false;
            }
        });

        String[] heads = {"日", "一", "二", "三", "四", "五", "六"};
        LinearLayout hrow = new LinearLayout(this);
        hrow.setOrientation(LinearLayout.HORIZONTAL);
        for (int hi = 0; hi < heads.length; hi++) {
            String h = heads[hi];
            TextView tv = text(h, 13, (hi == 0 || hi == 6) ? themeSub() : themeText(), true);
            tv.setGravity(Gravity.CENTER);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            hrow.addView(tv);
        }
        box.addView(hrow);

        if (calSelDay < 1) calSelDay = (t0Year() == calYear && t0Month() == calMonth) ? today().get(Calendar.DAY_OF_MONTH) : 1;
        Calendar first = Calendar.getInstance(); first.clear(); first.set(calYear, calMonth, 1);
        int startDow = first.get(Calendar.DAY_OF_WEEK) - 1;
        int daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        if (calSelDay > daysInMonth) calSelDay = daysInMonth;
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
                v.setLayoutParams(new LinearLayout.LayoutParams(0, dp(58), 1f));
                row.addView(v);
                continue;
            }
            final int day = i - startDow + 1;
            final ArrayList<Event> dayEvents = eventsOnDay(calYear, calMonth, day);
            boolean isToday = t.get(Calendar.YEAR) == calYear && t.get(Calendar.MONTH) == calMonth
                    && t.get(Calendar.DAY_OF_MONTH) == day;
            boolean isSel = day == calSelDay;
            Calendar cellDate = Calendar.getInstance(); cellDate.clear(); cellDate.set(calYear, calMonth, day);
            LinearLayout cellBox = new LinearLayout(this);
            cellBox.setOrientation(LinearLayout.VERTICAL);
            cellBox.setGravity(Gravity.CENTER);
            cellBox.setPadding(dp(1), dp(3), dp(1), dp(3));
            boolean weekend = cellDate.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                    || cellDate.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY;
            if (isSel) {
                GradientDrawable selBg = new GradientDrawable();
                selBg.setColor(themePrimary()); selBg.setCornerRadius(dp(14));
                if (isToday) selBg.setStroke(Math.max(2, dp(2)), themeText());
                cellBox.setBackground(selBg);
            } else if (isToday) {
                GradientDrawable todayBg = new GradientDrawable();
                todayBg.setColor(themeTint()); todayBg.setCornerRadius(dp(14));
                todayBg.setStroke(Math.max(2, dp(2)), themePrimary());
                cellBox.setBackground(todayBg);
            }
            int dayColor = isSel ? (themeNight() ? Color.rgb(25,27,34) : Color.WHITE)
                    : isToday ? themePrimary() : weekend ? themeSub() : themeText();
            TextView tv = text(String.valueOf(day), 15, dayColor, isToday || isSel);
            tv.setGravity(Gravity.CENTER); cellBox.addView(tv);
            TextView lunar = text(lunarShort(cellDate), 10,
                    isSel ? (themeNight() ? Color.rgb(25,27,34) : Color.WHITE) : themeSub(), false);
            lunar.setGravity(Gravity.CENTER); lunar.setSingleLine(true); cellBox.addView(lunar);
            if (!dayEvents.isEmpty()) {
                String label = dayEvents.size() > 1 ? "● " + dayEvents.get(0).name + " +" + (dayEvents.size() - 1) : "● " + dayEvents.get(0).name;
                TextView ev = text(label, 9, isSel ? (themeNight() ? Color.rgb(25,27,34) : Color.WHITE) : themePrimary(), true);
                ev.setGravity(Gravity.CENTER); ev.setSingleLine(true);
                ev.setEllipsize(android.text.TextUtils.TruncateAt.END);
                cellBox.addView(ev);
            }
            cellBox.setLayoutParams(new LinearLayout.LayoutParams(0, dp(58), 1f));
            cellBox.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { calSelDay = day; render(); }
            });
            row.addView(cellBox);
        }
        root.addView(box);
        // selected day detail: lunar + registered anniversaries
        Calendar sel = Calendar.getInstance(); sel.clear(); sel.set(calYear, calMonth, calSelDay);
        LinearLayout detail = new LinearLayout(this);
        detail.setOrientation(LinearLayout.VERTICAL);
        detail.setBackground(glass(18));
        detail.setPadding(dp(16), dp(14), dp(16), dp(14));
        detail.setLayoutParams(lpMatch(12));
        detail.addView(text(fmt(sel) + " · " + WEEK[sel.get(Calendar.DAY_OF_WEEK) - 1], 17, themeText(), true));
        long selDiff = (sel.getTimeInMillis() - today().getTimeInMillis()) / 86400000L;
        String selWhen = selDiff == 0 ? "就是今天" : (selDiff > 0 ? "还有 " + selDiff + " 天" : "已过 " + (-selDiff) + " 天");
        TextView lunarFull = text("农历 " + lunarStr(sel) + " · " + selWhen, 15, themePrimary(), true);
        lunarFull.setPadding(0, dp(4), 0, dp(8)); detail.addView(lunarFull);
        ArrayList<Event> selEvents = eventsOnDay(calYear, calMonth, calSelDay);
        if (selEvents.isEmpty()) {
            TextView none = text("这一天还没有日子", 14, themeSub(), false);
            none.setPadding(0, 0, 0, dp(10)); detail.addView(none);
            Button addDay = btn("＋ 添加日子", true, new Act() { public void run() {
                presetEditorDate = calYear + "-" + (calMonth + 1) + "-" + calSelDay;
                showEditor(null);
            }});
            addDay.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            detail.addView(addDay);
        } else {
            long diff = (sel.getTimeInMillis() - today().getTimeInMillis()) / 86400000L;
            String when = diff == 0 ? "就是今天" : (diff > 0 ? "还有 " + diff + " 天" : "已过 " + (-diff) + " 天");
            for (final Event e : selEvents) {
                LinearLayout line = new LinearLayout(this);
                line.setOrientation(LinearLayout.VERTICAL);
                line.setBackground(glass(16));
                line.setPadding(dp(14), dp(10), dp(14), dp(10));
                LinearLayout.LayoutParams llp2 = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                llp2.bottomMargin = dp(8); line.setLayoutParams(llp2);
                LinearLayout nameRow = new LinearLayout(this);
                nameRow.setOrientation(LinearLayout.HORIZONTAL); nameRow.setGravity(Gravity.CENTER_VERTICAL);
                nameRow.addView(categoryDot(e));
                nameRow.addView(text(emojiFor(e) + " " + e.name + " · " + when, 16, themeText(), true));
                line.addView(nameRow);
                String meta = e.category + (e.note == null || e.note.isEmpty() ? "" : " · " + e.note);
                line.addView(text(meta, 13, themeSub(), false));
                line.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { detailEvent = e; detailUnit = 0; render(); }
                });
                detail.addView(line);
            }
            Button addDay2 = btn("＋ 添加日子", false, new Act() { public void run() {
                presetEditorDate = calYear + "-" + (calMonth + 1) + "-" + calSelDay;
                showEditor(null);
            }});
            addDay2.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            detail.addView(addDay2);
        }
        root.addView(detail);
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
        // Apple glass transparency slider (realtime)
        LinearLayout glassBox = new LinearLayout(this);
        glassBox.setOrientation(LinearLayout.VERTICAL);
        glassBox.setBackground(glass(20)); glassBox.setPadding(dp(16), dp(12), dp(16), dp(12));
        glassBox.setLayoutParams(lpMatch(10));
        final TextView glassLabel = text("苹果玻璃通透度：" + Math.round(effectiveCardAlpha()*100/255f) + "%（左更通透 → 右更实）", 15, themeText(), true);
        glassBox.addView(glassLabel);
        final TextView glassPreview = text("● 生日 · 还有 12 天（预览）", 14, themeText(), false);
        glassPreview.setGravity(Gravity.CENTER); glassPreview.setPadding(dp(12), dp(14), dp(12), dp(14));
        LinearLayout.LayoutParams gplp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gplp.setMargins(0, dp(10), 0, dp(6)); glassPreview.setLayoutParams(gplp);
        glassPreview.setBackground(glass(18)); glassBox.addView(glassPreview);
        SeekBar glassBar = new SeekBar(this);
        glassBar.setMax(255); glassBar.setProgress(effectiveCardAlpha());
        glassBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int prog, boolean fromUser) {
                cardAlpha = prog;
                getSharedPreferences("daoshuri", MODE_PRIVATE).edit().putInt("card_alpha", prog).apply();
                glassLabel.setText("苹果玻璃通透度：" + Math.round(prog*100/255f) + "%（左更通透 → 右更实）");
                glassPreview.setBackground(glass(18));
                renderNav(); renderTopBar();
            }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) { render(); }
        });
        glassBox.addView(glassBar);
        Button glassReset = btn("恢复默认通透度", false, new Act() { public void run() {
            cardAlpha = -1; getSharedPreferences("daoshuri", MODE_PRIVATE).edit().putInt("card_alpha", -1).apply(); render();
        }});
        glassBox.addView(glassReset);
        root.addView(glassBox);
        root.addView(settingsSection("功能"));
        Button lib = btn("▦ 事件库", false, new Act() { public void run() { showEventLibrary(); } });
        lib.setLayoutParams(lpWeight()); r2.addView(lib);
        Button arch = btn("▤ 归档与隐藏", false, new Act() {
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
        new ThemedBuilder(this).setTitle("新增分类").setView(input)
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

    private TextView mineText(String value, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(sp * fontScale()); t.setTextColor(color);
        t.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        t.setLineSpacing(dp(2), 1.12f); t.setShadowLayer(0, 0, 0, 0);
        return t;
    }
    private GradientDrawable mineCardBg() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(themeCard()); d.setCornerRadius(dp(18));
        d.setStroke(Math.max(1, dp(1)), themeTint());
        return d;
    }
    private TextView mineSection(String title) {
        TextView t = mineText(title, 14, themeSub(), true);
        t.setPadding(dp(2), dp(12), 0, dp(6));
        return t;
    }
    private LinearLayout mineRow(String icon, String label, String value, final Act act, boolean divider) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), 0, dp(14), 0);
        row.setMinimumHeight(dp(52));
        TextView ic = mineText(icon, 18, themePrimary(), false);
        ic.setGravity(Gravity.CENTER);
        ic.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(36)));
        row.addView(ic);
        TextView name = mineText(label, 16, themeText(), false);
        name.setPadding(dp(8), 0, 0, 0);
        name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(name);
        boolean updRow = hasUpdateBadge() && ("检查更新".equals(label) || "设置".equals(label));
        if (updRow) {
            TextView dot = mineText("●", 12, Color.rgb(220, 38, 38), true);
            dot.setPadding(0, 0, dp(4), 0); row.addView(dot);
            TextView uv = mineText("有新版 v" + knownUpdateName(), 14, Color.rgb(220, 38, 38), true);
            uv.setPadding(0, 0, dp(6), 0); row.addView(uv);
        } else if (value != null && !value.isEmpty()) {
            TextView v = mineText(value, 14, themeSub(), false);
            v.setPadding(0, 0, dp(6), 0); row.addView(v);
        }
        row.addView(mineText("›", 22, updRow ? Color.rgb(220, 38, 38) : themeSub(), false));
        if (divider) {
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(themeCard());
            // A hairline inset from the left keeps grouped rows calm and aligned.
            row.setBackground(bg);
            View line = new View(this);
            line.setBackgroundColor(themeTint());
            LinearLayout wrap = new LinearLayout(this);
            wrap.setOrientation(LinearLayout.VERTICAL);
            wrap.addView(row);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
            llp.leftMargin = dp(52); line.setLayoutParams(llp); wrap.addView(line);
            wrap.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { act.run(); } });
            return wrap;
        }
        row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { act.run(); } });
        return row;
    }
    private LinearLayout mineGroup() {
        LinearLayout group = new LinearLayout(this);
        group.setOrientation(LinearLayout.VERTICAL);
        group.setBackground(mineCardBg()); group.setElevation(dp(1));
        group.setClipToOutline(true);
        group.setLayoutParams(lpMatch(0));
        return group;
    }

    private void renderMine() {
        if (showSettings) { renderSettingsPage(); return; }
        // The profile page always uses the calm diary palette, even with a custom/photo skin.
        if (frame != null) frame.setBackgroundColor(themeBg());
        if (bgImage != null) bgImage.setVisibility(View.GONE);
        if (bgOverlay != null) bgOverlay.setVisibility(View.GONE);
        root.setPadding(dp(16), dp(6), dp(16), dp(16));

        String displayName = currentAccount.isEmpty() ? prefs().getString("display_name", "东东") : currentAccount;
        LinearLayout profile = new LinearLayout(this);
        profile.setOrientation(LinearLayout.HORIZONTAL); profile.setGravity(Gravity.CENTER_VERTICAL);
        profile.setBackground(mineCardBg()); profile.setElevation(dp(1));
        profile.setPadding(dp(14), dp(13), dp(14), dp(13));
        profile.setLayoutParams(lpMatch(0));
        TextView avatar = mineText(displayName.substring(0, 1), 22, Color.WHITE, true);
        avatar.setGravity(Gravity.CENTER);
        GradientDrawable avatarBg = new GradientDrawable();
        avatarBg.setShape(GradientDrawable.OVAL); avatarBg.setColor(themePrimary());
        avatar.setBackground(avatarBg);
        avatar.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        profile.addView(avatar);
        LinearLayout profileText = new LinearLayout(this);
        profileText.setOrientation(LinearLayout.VERTICAL);
        profileText.setPadding(dp(14), 0, 0, 0);
        profileText.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        profileText.addView(mineText(displayName, 20, themeText(), true));
        TextView accountKind = mineText(currentAccount.isEmpty() ? "游客模式" : "本地账号", 14, themeSub(), false);
        accountKind.setPadding(0, dp(3), 0, 0); profileText.addView(accountKind);
        TextView stats = mineText(countIn(null) + " 个日子 · " + categories.size() + " 个分类", 14, themeSub(), false);
        stats.setPadding(0, dp(3), 0, 0); profileText.addView(stats);
        profile.addView(profileText);
        root.addView(profile);

        root.addView(mineSection("账号管理"));
        renderAccountSection();

        root.addView(mineSection("快捷入口"));
        LinearLayout entryRow = new LinearLayout(this);
        entryRow.setOrientation(LinearLayout.HORIZONTAL);
        entryRow.setLayoutParams(lpMatch(0));
        LinearLayout newsEntry = mineGroup();
        newsEntry.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        newsEntry.addView(mineRow("◉", "热点", "", new Act() {
            public void run() { tab = 2; showSettings = false; render(); }
        }, false));
        entryRow.addView(newsEntry);
        root.addView(entryRow);

        root.addView(mineSection("通用"));
        LinearLayout settingsGroup = mineGroup();
        settingsGroup.addView(mineRow("○", "设置", "", new Act() {
            public void run() { showSettings = true; render(); }
        }, true));
        settingsGroup.addView(mineRow("↻", "检查更新", "v" + VERSION_NAME, new Act() {
            public void run() { checkUpdate(); }
        }, false));
        root.addView(settingsGroup);
    }

    // v7.1 settings: grouped list rows (screenshot style)
    private View groupRow(String icon, String label, String value, int[] swatch, final Act act, boolean divider) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), 0, dp(14), 0);
        row.setMinimumHeight(dp(56));
        TextView ic = mineText(icon, 18, themeText(), false);
        ic.setGravity(Gravity.CENTER);
        ic.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(36)));
        row.addView(ic);
        TextView name = mineText(label, 16, themeText(), false);
        name.setPadding(dp(10), 0, 0, 0);
        name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(name);
        if (swatch != null && swatch.length >= 2) {
            View sw = new View(this);
            GradientDrawable sd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, swatch);
            sd.setCornerRadius(dp(8)); sd.setStroke(Math.max(1, dp(1)), themeTint());
            sw.setBackground(sd);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(26), dp(26));
            slp.rightMargin = dp(8); sw.setLayoutParams(slp);
            row.addView(sw);
        }
        boolean updRow = hasUpdateBadge() && "检查更新".equals(label);
        if (updRow) {
            TextView dot = mineText("●", 12, Color.rgb(220, 38, 38), true);
            dot.setPadding(0, 0, dp(4), 0); row.addView(dot);
            TextView uv = mineText("有新版 v" + knownUpdateName() + "，点我更新", 14, Color.rgb(220, 38, 38), true);
            uv.setPadding(0, 0, dp(6), 0); row.addView(uv);
        } else if (value != null && !value.isEmpty()) {
            TextView v = mineText(value, 14, themeSub(), false);
            v.setPadding(0, 0, dp(6), 0); row.addView(v);
        }
        row.addView(mineText("›", 22, updRow ? Color.rgb(220, 38, 38) : themeSub(), false));
        row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { act.run(); } });
        if (!divider) return row;
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(row);
        View line = new View(this);
        line.setBackgroundColor(themeTint());
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        llp.leftMargin = dp(54); line.setLayoutParams(llp);
        wrap.addView(line);
        return wrap;
    }
    private void addSettingsGroup(String title, View[] rows) {
        root.addView(mineSection(title));
        LinearLayout group = mineGroup();
        for (View r : rows) group.addView(r);
        root.addView(group);
    }

    private void renderSettingsPage() {
        if (frame != null) frame.setBackgroundColor(themeBg());
        root.setPadding(dp(16), dp(2), dp(16), dp(20));
        final String[] fonts = {"默认粗体", "宋体衬线", "等宽数字", "细体轻盈"};
        final String[] homeViews = {"全宽列表", "时间轴"};
        final String[] fontSizes = {"小", "标准", "大", "特大"};
        int[] skinSwatch = blueWhite()
                ? new int[]{themeBg(), themeTint(), themePrimary()}
                : new int[]{curSkin.bg1, curSkin.bg2, curSkin.accent};

        addSettingsGroup("外观", new View[]{
            groupRow("◐", "换肤", skinName(), skinSwatch, new Act() {
                public void run() { showSkinPicker(); } }, false),
        });
        addSettingsGroup("首页显示", new View[]{
            groupRow("T", "倒数字体", fonts[Math.max(0, Math.min(3, prefs().getInt("num_font", 0)))], null, new Act() {
                public void run() { chooseSetting("倒数字体", fonts, "num_font", 0); } }, true),
            groupRow("⇅", "首页排序", SORT_NAMES[Math.max(0, Math.min(SORT_NAMES.length - 1, sortMode))], null, new Act() {
                public void run() {
                    new ThemedBuilder(MainActivity.this).setTitle("首页排序（默认按日期）")
                            .setSingleChoiceItems(SORT_NAMES, sortMode, new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d, int w) {
                                    sortMode = w; prefs().edit().putInt("sort_mode_v52", w).apply(); d.dismiss(); render();
                                }
                            }).setNegativeButton("取消", null).show();
                } }, true),
            groupRow("▦", "首页视图", homeViews[Math.max(0, Math.min(1, prefs().getInt("home_view", 0)))], null, new Act() {
                public void run() { chooseSetting("首页视图", homeViews, "home_view", 0); } }, true),
            groupRow("◎", "详情页进度环", prefs().getBoolean("detail_ring", true) ? "开" : "关", null, new Act() {
                public void run() { toggleSetting("detail_ring", true); } }, true),
            groupRow("Aa", "隐藏「还有/已经」前后缀", prefs().getBoolean("hide_affix", false) ? "开" : "关", null, new Act() {
                public void run() { toggleSetting("hide_affix", false); } }, false),
        });
        addSettingsGroup("日历与数据", new View[]{
            groupRow("☰", "事件库", "", null, new Act() {
                public void run() { showEventLibrary(); } }, true),
            groupRow("▤", "导入系统日历", "去重", null, new Act() {
                public void run() { importSystemCalendar(); } }, true),
            groupRow("↩", "撤销上次日历导入", "", null, new Act() {
                public void run() { undoCalendarImport(); } }, false),
        });
        addSettingsGroup("通用", new View[]{
            groupRow("A", "字体大小", fontSizes[Math.max(0, Math.min(3, prefs().getInt("font_size", 1)))], null, new Act() {
                public void run() { chooseSetting("字体大小", fontSizes, "font_size", 1); } }, true),
            groupRow("✦", "启动页（每日一句）", prefs().getBoolean("show_splash", true) ? "开" : "关", null, new Act() {
                public void run() { toggleSetting("show_splash", true); } }, true),
            groupRow("◍", "修改资料（显示昵称）", prefs().getString("display_name", "东东"), null, new Act() {
                public void run() { editDisplayName(); } }, true),
            groupRow("⌫", "清除缓存", cacheSizeStr(), null, new Act() {
                public void run() { confirmClearCache(); } }, true),
            groupRow("↗", "分享APP给朋友", "下载链接", null, new Act() {
                public void run() { shareApp(); } }, true),
            groupRow("↻", "检查更新", "v" + VERSION_NAME, null, new Act() {
                public void run() { checkUpdate(); } }, true),
            groupRow("≡", "更新日志", "", null, new Act() {
                public void run() {
                    new ThemedBuilder(MainActivity.this).setTitle("更新日志")
                            .setMessage(CHANGELOG).setPositiveButton("知道了", null).show();
                } }, true),
            groupRow("ⓘ", "关于倒数日", "v" + VERSION_NAME, null, new Act() {
                public void run() { showAbout(); } }, false),
        });
        TextView ver = text("当前版本 v" + VERSION_NAME, 13, themeSub(), false);
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(0, dp(16), 0, dp(6));
        root.addView(ver);
    }

    // ---- local accounts (v3.1) ----
    private String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(input.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format(Locale.US, "%02x", b));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }
    private String dataPrefix() {
        if (currentAccount == null || currentAccount.isEmpty()) return "";
        return "acct_" + sha256Hex(currentAccount).substring(0, 16) + "_";
    }
    private JSONArray accounts() {
        try { return new JSONArray(getSharedPreferences("daoshuri", MODE_PRIVATE).getString("accounts", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }
    private JSONObject findAccount(String name) {
        JSONArray arr = accounts();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && name.equals(o.optString("name"))) return o;
        }
        return null;
    }
    private String hashPassword(String salt, String password) {
        String h = salt + ":" + password;
        for (int i = 0; i < 10000; i++) h = sha256Hex(h);
        return h;
    }
    private boolean verifyPassword(JSONObject acct, String password) {
        return acct != null && hashPassword(acct.optString("salt"), password).equals(acct.optString("hash"));
    }
    private void setCurrentAccount(String name) {
        currentAccount = name;
        getSharedPreferences("daoshuri", MODE_PRIVATE).edit().putString("current_account", name).apply();
        filterCategory = null; searchQuery = "";
        load(); render();
    }
    private void renderAccountSection() {
        LinearLayout group = mineGroup();
        if (currentAccount.isEmpty()) {
            group.addView(mineRow("→", "登录本地账号", "", new Act() {
                public void run() { showAuthDialog(false); }
            }, true));
            group.addView(mineRow("＋", "注册本地账号", "", new Act() {
                public void run() { showAuthDialog(true); }
            }, false));
        } else {
            group.addView(mineRow("⇄", "切换账号", "", new Act() {
                public void run() { showSwitchDialog(); }
            }, true));
            group.addView(mineRow("←", "退出登录", "", new Act() {
                public void run() {
                    save();
                    setCurrentAccount("");
                    Toast.makeText(MainActivity.this, "已退出，回到游客模式（游客数据还在）", Toast.LENGTH_LONG).show();
                }
            }, false));
        }
        root.addView(group);
        // QQ/WeChat login is not available yet, so it stays hidden instead of looking tappable.
    }
    private void showThirdPartyInfo(String platform) {
        new ThemedBuilder(this).setTitle(platform + "登录")
                .setMessage(platform + "登录还没接通：需要先在腾讯开放平台申请应用、审核通过拿到 AppID（微信移动应用还要企业认证），拿到后我再把真正的" + platform + "授权登录接进来。\n\n现在请先用本地账号注册登录，数据一样保存在本机。")
                .setPositiveButton("知道了", null).show();
    }
    private void showAuthDialog(final boolean register) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(10), dp(20), dp(10));
        final EditText nameIn = new EditText(this);
        nameIn.setHint("昵称（账号名）");
        form.addView(nameIn);
        final EditText pwdIn = new EditText(this);
        pwdIn.setHint("密码（至少4位）");
        pwdIn.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        form.addView(pwdIn);
        final EditText pwd2In = new EditText(this);
        if (register) {
            pwd2In.setHint("再输一次密码");
            pwd2In.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            form.addView(pwd2In);
            form.addView(text("账号只存在这台手机上，密码加盐哈希保存、不存明文。首个注册账号会自动继承现在的游客数据，游客数据本身也保留。", 12, Color.GRAY, false));
        }
        new ThemedBuilder(this).setTitle(register ? "注册本地账号" : "登录")
                .setView(form)
                .setNegativeButton("取消", null)
                .setPositiveButton(register ? "注册并登录" : "登录", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String name = nameIn.getText().toString().trim();
                        String pwd = pwdIn.getText().toString();
                        if (register) doRegister(name, pwd, pwd2In.getText().toString());
                        else doLogin(name, pwd);
                    }
                }).show();
    }
    private void doRegister(String name, String pwd, String pwd2) {
        if (name.isEmpty() || name.length() > 20) { Toast.makeText(this, "昵称填 1-20 个字", Toast.LENGTH_LONG).show(); return; }
        if (pwd.length() < 4) { Toast.makeText(this, "密码至少 4 位", Toast.LENGTH_LONG).show(); return; }
        if (!pwd.equals(pwd2)) { Toast.makeText(this, "两次密码不一样", Toast.LENGTH_LONG).show(); return; }
        if (findAccount(name) != null) { Toast.makeText(this, "这个昵称已经注册过了，换一个或直接登录", Toast.LENGTH_LONG).show(); return; }
        try {
            save(); // persist current (guest) data before switching namespace
            JSONArray arr = accounts();
            boolean firstAccount = arr.length() == 0;
            byte[] saltBytes = new byte[16];
            new SecureRandom().nextBytes(saltBytes);
            StringBuilder salt = new StringBuilder();
            for (byte b : saltBytes) salt.append(String.format(Locale.US, "%02x", b));
            JSONObject o = new JSONObject();
            o.put("name", name); o.put("salt", salt.toString());
            o.put("hash", hashPassword(salt.toString(), pwd));
            o.put("created", System.currentTimeMillis());
            arr.put(o);
            SharedPreferences sp = getSharedPreferences("daoshuri", MODE_PRIVATE);
            SharedPreferences.Editor ed = sp.edit().putString("accounts", arr.toString());
            if (firstAccount) {
                // inherit guest data (copy, guest originals kept)
                String prefix = "acct_" + sha256Hex(name).substring(0, 16) + "_";
                String[] keys = {"events", "categories", "tool_subs", "tool_ledger", "tool_gift"};
                for (String k : keys) {
                    String v = sp.getString(k, null);
                    if (v != null) ed.putString(prefix + k, v);
                }
            }
            ed.apply();
            setCurrentAccount(name);
            Toast.makeText(this, firstAccount ? "注册成功，已登录并继承游客数据" : "注册成功，已登录（新账号数据独立）", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "注册失败，再试一次", Toast.LENGTH_LONG).show();
        }
    }
    private void doLogin(String name, String pwd) {
        JSONObject acct = findAccount(name);
        if (acct == null) { Toast.makeText(this, "没有这个账号，先注册", Toast.LENGTH_LONG).show(); return; }
        if (!verifyPassword(acct, pwd)) { Toast.makeText(this, "密码不对", Toast.LENGTH_LONG).show(); return; }
        save();
        setCurrentAccount(name);
        Toast.makeText(this, "欢迎回来，" + name, Toast.LENGTH_SHORT).show();
    }
    private void showSwitchDialog() {
        JSONArray arr = accounts();
        final ArrayList<String> names = new ArrayList<String>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && !currentAccount.equals(o.optString("name"))) names.add(o.optString("name"));
        }
        if (names.isEmpty()) {
            new ThemedBuilder(this).setTitle("切换账号")
                    .setMessage("还没有其他账号。可以退出后注册新账号，或直接注册一个新账号切换过去。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("注册新账号", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) { showAuthDialog(true); }
                    }).show();
            return;
        }
        String[] items = names.toArray(new String[names.size()]);
        new ThemedBuilder(this).setTitle("切换到哪个账号？")
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        final String target = names.get(which);
                        LinearLayout form = new LinearLayout(MainActivity.this);
                        form.setOrientation(LinearLayout.VERTICAL);
                        form.setPadding(dp(20), dp(10), dp(20), dp(10));
                        final EditText pwdIn = new EditText(MainActivity.this);
                        pwdIn.setHint("输入「" + target + "」的密码");
                        pwdIn.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                        form.addView(pwdIn);
                        new ThemedBuilder(MainActivity.this).setTitle("切换账号")
                                .setView(form).setNegativeButton("取消", null)
                                .setPositiveButton("切换", new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface dd, int w) {
                                        doLogin(target, pwdIn.getText().toString());
                                    }
                                }).show();
                    }
                }).show();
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
        new ThemedBuilder(this).setTitle("日期计算器").setView(form)
                .setPositiveButton("关闭", null).show();
    }

    private void pickDate(Calendar cur, final Act after, final Calendar[] holder) {
        themedDatePicker(new DatePickerDialog.OnDateSetListener() {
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
        new ThemedBuilder(this).setTitle("里程碑")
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
                {"圣诞节", "12", "25", "生活"}, {"我的生日", "12", "25", "纪念日"}, {"考试", "6", "7", "工作"}, {"旅行出发", "5", "1", "生活"}, {"结婚纪念日", "2", "14", "纪念日"}, {"发工资", "15", "15", "工作"},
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
        holder[0] = new ThemedBuilder(this).setTitle("事件模板（一键添加）")
                .setView(sv).setNegativeButton("关闭", null).show();
    }

    // ---- v3 atmosphere ----
    private View moodBanner() {
        Calendar t = today();
        int m = t.get(Calendar.MONTH) + 1, d = t.get(Calendar.DAY_OF_MONTH);
        String lunar = lunarStr(t);
        String title = null, sub = ""; int c1 = 0, c2 = 0;
        for (Event e : events) {
            if (e.archived || e.hidden) continue;
            if (daysDiff(e) == 0) {
                String n = e.name;
                if (n.contains("生日")) { title = "🎂 生日快乐！"; sub = "今天是「" + n + "」，粉彩氛围为你庆祝"; c1 = rgb(255,107,171); c2 = rgb(255,183,213); }
                else if (n.contains("过年") || n.contains("春节") || n.contains("除夕")) { title = "🧧 新年快乐！"; sub = "今天是「" + n + "」，红红火火过大年"; c1 = rgb(200,16,46); c2 = rgb(255,140,0); }
                else if (n.contains("圣诞")) { title = "🎄 圣诞快乐！"; sub = "今天是「" + n + "」"; c1 = rgb(16,122,62); c2 = rgb(200,16,46); }
                else { title = "🎉 就是今天！"; sub = "「" + n + "」到了，好好庆祝一下"; c1 = rgb(124,58,237); c2 = rgb(255,45,120); }
                break;
            }
        }
        if (title == null) {
            if (lunar.contains("正月 初一") || lunar.contains("正月初一")) { title = "🧧 春节快乐！"; sub = "农历正月初一，红金喜庆氛围"; c1 = rgb(200,16,46); c2 = rgb(255,170,0); }
            else if (lunar.contains("腊月 三十") || lunar.contains("腊月 廿九")) { title = "🧨 除夕团圆"; sub = "今晚吃年夜饭，守岁迎新年"; c1 = rgb(180,10,40); c2 = rgb(255,140,0); }
            else if (lunar.contains("八月 十五")) { title = "🌕 中秋快乐！"; sub = "月圆人团圆"; c1 = rgb(30,41,120); c2 = rgb(245,180,60); }
            else if (lunar.contains("五月 初五")) { title = "🐲 端午安康"; sub = "吃粽子，赛龙舟"; c1 = rgb(5,150,105); c2 = rgb(120,200,80); }
            else if (m == 1 && d == 1) { title = "🎆 元旦快乐！"; sub = "新年第一天"; c1 = rgb(220,38,38); c2 = rgb(255,170,0); }
            else if (m == 2 && d == 14) { title = "💘 情人节快乐"; sub = "浪漫粉色氛围"; c1 = rgb(255,45,120); c2 = rgb(255,150,190); }
            else if (m == 10 && d == 1) { title = "🇨🇳 国庆快乐！"; sub = "红金氛围，祖国生日"; c1 = rgb(200,16,46); c2 = rgb(255,170,0); }
            else if (m == 12 && d == 25) { title = "🎄 圣诞快乐！"; sub = "绿红圣诞氛围"; c1 = rgb(16,122,62); c2 = rgb(200,16,46); }
            else if (m == 6 && d == 1) { title = "🎈 儿童节快乐"; sub = "保持童心"; c1 = rgb(66,133,244); c2 = rgb(255,200,60); }
            else if (m == 9 && d == 10) { title = "💐 教师节快乐"; sub = "感谢老师"; c1 = rgb(124,58,237); c2 = rgb(255,150,190); }
        }
        if (title == null) return null;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{c1, c2});
        g.setCornerRadius(dp(20));
        box.setBackground(g);
        box.setPadding(dp(16), dp(18), dp(16), dp(18));
        box.setLayoutParams(lpMatch(12));
        TextView tv = text(title, 24, Color.WHITE, true); tv.setGravity(Gravity.CENTER);
        box.addView(tv);
        TextView sv = text(sub, 14, Color.WHITE, false); sv.setGravity(Gravity.CENTER);
        sv.setPadding(0, dp(4), 0, 0);
        box.addView(sv);
        return box;
    }

    // ---- v3.9 news: in-app cards + detail, multi-source CN+world, real refresh ----
    private static final String[][] NEWS_SOURCES = {
            {"🇨🇳 中新网", "https://www.chinanews.com.cn/rss/scroll-news.xml"},
            {"🇨🇳 科技之家", "https://www.ithome.com/rss/"},
            {"🌍 英国广播公司", "https://feeds.bbci.co.uk/news/world/rss.xml"},
            {"🌍 卫报", "https://www.theguardian.com/world/rss"},
            {"🌍 全国公共广播电台", "https://feeds.npr.org/1001/rss.xml"},
            {"🌍 半岛电视台", "https://www.aljazeera.com/xml/rss/all.xml"}};
    private void renderNews() {
        if (newsDetail != null) { renderNewsDetail(); return; }
        root.addView(header("热点新闻", false));
        TextView sub = text("国内 + 国外实时热点（国外自动译中文）· 点卡片在应用内看", 13, curSkin.sub, false);
        sub.setLayoutParams(lpMatch(10)); root.addView(sub);
        Button refresh = btn(newsFetching ? "⏳ 正在拉取最新…" : "🔄 刷新热点（拉最新）", true, new Act() { public void run() { fetchNews(true); } });
        refresh.setLayoutParams(lpMatch(12)); root.addView(refresh);
        String cache = getSharedPreferences("daoshuri", MODE_PRIVATE).getString("news_cache_v41", "");
        long ts = getSharedPreferences("daoshuri", MODE_PRIVATE).getLong("news_ts", 0);
        if (cache.isEmpty()) {
            TextView loading = text("正在拉取国内外最新热点…", 15, curSkin.sub, false);
            loading.setGravity(Gravity.CENTER); loading.setPadding(0, dp(40), 0, dp(40));
            root.addView(loading);
            fetchNews(false);
            return;
        }
        TextView when = text("🕐 更新于 " + new SimpleDateFormat("M月d日 HH:mm:ss", Locale.CHINA).format(new java.util.Date(ts)) + " · 点刷新换一批最新", 12, curSkin.sub, false);
        when.setLayoutParams(lpMatch(10)); root.addView(when);
        try {
            JSONArray arr = new JSONArray(cache);
            for (int i = 0; i < arr.length(); i++) {
                final JSONObject o = arr.getJSONObject(i);
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(glass(18)); card.setElevation(dp(2));
                card.setPadding(dp(16), dp(14), dp(16), dp(14));
                card.setLayoutParams(lpMatch(10));
                String img = o.optString("img");
                if (!img.isEmpty()) {
                    ImageView iv = new ImageView(this);
                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    iv.setBackground(rounded(Color.rgb(226,232,240), 14));
                    LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(170));
                    ilp.bottomMargin = dp(10); iv.setLayoutParams(ilp);
                    card.addView(iv); loadImageInto(iv, img);
                }
                TextView tt = text(o.optString("title"), 16, curSkin.text, true);
                tt.setLineSpacing(dp(2), 1.15f); card.addView(tt);
                String desc = o.optString("desc");
                if (!desc.isEmpty()) {
                    TextView dv = text(desc.length() > 90 ? desc.substring(0, 90) + "…" : desc, 13, curSkin.sub, false);
                    dv.setPadding(0, dp(6), 0, 0); dv.setMaxLines(2); dv.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    card.addView(dv);
                }
                TextView meta = text(o.optString("src") + "  ·  " + o.optString("date") + "   ›", 12, curSkin.accent, true);
                meta.setPadding(0, dp(8), 0, 0); card.addView(meta);
                card.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { newsDetail = o; render(); }
                });
                root.addView(card);
            }
        } catch (Exception ignored) {}
        if (System.currentTimeMillis() - ts > 900000L) fetchNews(false);
    }
    private void renderNewsDetail() {
        final JSONObject o = newsDetail;
        Button back = btn("‹ 返回热点", false, new Act() { public void run() { newsDetail = null; render(); } });
        back.setLayoutParams(lpMatch(12)); root.addView(back);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(glass(20)); card.setElevation(dp(2));
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setLayoutParams(lpMatch(12));
        boolean foreign = o.optBoolean("foreign");
        boolean needZh = foreign && !o.optBoolean("bodyZh");
        TextView tt = text(needZh && !o.optBoolean("titleZh") ? "国外热点" : o.optString("title"), 21, curSkin.text, true);
        tt.setLineSpacing(dp(3), 1.2f); card.addView(tt);
        TextView meta = text(o.optString("src") + "  ·  " + o.optString("date"), 12, curSkin.sub, false);
        meta.setPadding(0, dp(8), 0, dp(4)); card.addView(meta);
        String img = o.optString("img");
        if (!img.isEmpty()) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackground(rounded(Color.rgb(226,232,240), 14));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(210));
            ilp.topMargin = dp(8); ilp.bottomMargin = dp(12); iv.setLayoutParams(ilp);
            card.addView(iv); loadImageInto(iv, img);
        }
        String body = o.optString("body");
        if (needZh && !o.optBoolean("translating")) {
            try { o.put("translating", true); } catch (Exception ignored) {}
            final String rawTitle = o.optString("titleRaw", o.optString("title"));
            final String rawBody = body.length() > 1800 ? body.substring(0, 1800) : body;
            new Thread(new Runnable() { public void run() {
                String zhTitle = o.optBoolean("titleZh") ? o.optString("title") : translateZh(rawTitle);
                String zhBody = rawBody.isEmpty() ? "" : translateZh(rawBody);
                try {
                    o.put("translating", false);
                    if (zhTitle != null) { o.put("title", zhTitle); o.put("titleZh", true); }
                    if (zhBody != null && !zhBody.isEmpty()) { o.put("body", zhBody); o.put("bodyZh", true); }
                    else o.put("bodyZh", false);
                } catch (Exception ignored) {}
                new Handler(Looper.getMainLooper()).post(new Runnable() { public void run() { if (newsDetail == o) render(); } });
            } }).start();
        }
        String show;
        if (foreign && !o.optBoolean("bodyZh")) {
            show = o.optBoolean("translating") ? "正在翻译成中文，请稍候…"
                    : "翻译暂时没成功，点下面按钮重试。";
        } else {
            show = body.isEmpty() ? o.optString("desc") : body;
            if (show.isEmpty()) show = "该来源未提供正文摘要。";
        }
        TextView bv = text(show, 15, curSkin.text, false);
        bv.setLineSpacing(dp(4), 1.35f); card.addView(bv);
        if (foreign && !o.optBoolean("bodyZh") && !o.optBoolean("translating")) {
            Button retry = btn("重新翻译成中文", true, new Act() { public void run() { render(); } });
            retry.setLayoutParams(lpMatch(8)); card.addView(retry);
        }
        TextView src = text("来源：" + o.optString("src") + "（应用内阅读）", 12, curSkin.sub, false);
        src.setPadding(0, dp(16), 0, 0); card.addView(src);
        root.addView(card);
    }
    private void loadImageInto(final ImageView iv, final String url) {
        new Thread(new Runnable() { public void run() {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(8000); c.setReadTimeout(12000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0");
                final Bitmap bmp = BitmapFactory.decodeStream(c.getInputStream());
                if (bmp != null) new Handler(Looper.getMainLooper()).post(new Runnable() {
                    public void run() { iv.setImageBitmap(bmp); } });
            } catch (Exception ignored) {}
        } }).start();
    }
    private void fetchNews(final boolean manual) {
        if (newsFetching) { if (manual) Toast.makeText(this, "正在拉取，稍等一下", Toast.LENGTH_SHORT).show(); return; }
        newsFetching = true;
        if (manual && tab == 2 && newsDetail == null) render();
        new Thread(new Runnable() {
            public void run() {
                final JSONArray[] per = new JSONArray[NEWS_SOURCES.length];
                Thread[] ths = new Thread[NEWS_SOURCES.length];
                for (int si = 0; si < NEWS_SOURCES.length; si++) {
                    final int idx = si; per[idx] = new JSONArray();
                    ths[si] = new Thread(new Runnable() { public void run() {
                        try {
                            String u = NEWS_SOURCES[idx][1];
                            u += (u.contains("?") ? "&" : "?") + "_t=" + System.currentTimeMillis();
                            String xml = httpGet(u);
                            java.util.regex.Matcher mm = java.util.regex.Pattern.compile("(?s)<item[ >](.*?)</item>").matcher(xml);
                            int cnt = 0;
                            while (mm.find() && cnt < (idx >= 2 ? 8 : 12)) {
                                String item = mm.group(1);
                                String title = stripHtml(xmlTag(item, "title"));
                                if (title.isEmpty()) continue;
                                String desc = stripHtml(xmlTag(item, "description"));
                                String body = stripHtml(xmlTag(item, "content:encoded"));
                                if (body.length() < desc.length()) body = desc;
                                JSONObject o = new JSONObject();
                                o.put("title", title);
                                o.put("link", xmlTag(item, "link"));
                                o.put("src", NEWS_SOURCES[idx][0]);
                                o.put("date", cnDate(xmlTag(item, "pubDate")));
                                o.put("foreign", idx >= 2);
                                if (idx >= 2) {
                                    o.put("titleRaw", title);
                                    String zhTitle = translateZh(title);
                                    // never show English in list; detail page retries translation
                                    o.put("title", zhTitle == null ? "国外热点 · 点开翻译成中文" : zhTitle);
                                    o.put("titleZh", zhTitle != null);
                                    desc = ""; // translated on detail open, saves translation quota
                                }
                                o.put("desc", desc.length() > 400 ? desc.substring(0, 400) : desc);
                                o.put("body", body.length() > 3000 ? body.substring(0, 3000) : body);
                                o.put("img", newsImage(item));
                                per[idx].put(o); cnt++;
                            }
                        } catch (Exception ignored) {}
                    } });
                    ths[si].start();
                }
                for (Thread t : ths) { try { t.join(20000); } catch (Exception ignored) {} }
                // interleave sources + dedupe + shuffle so refresh visibly changes order
                ArrayList<JSONObject> all = new ArrayList<JSONObject>();
                java.util.HashSet<String> seen = new java.util.HashSet<String>();
                for (int r = 0; r < 12; r++)
                    for (int si = 0; si < per.length; si++)
                        if (r < per[si].length()) {
                            JSONObject o = per[si].optJSONObject(r);
                            if (o != null && seen.add(o.optString("title"))) all.add(o);
                        }
                Collections.shuffle(all, new java.util.Random(System.nanoTime()));
                JSONArray out = new JSONArray();
                for (JSONObject o : all) out.put(o);
                newsFetching = false;
                if (out.length() > 0) {
                    getSharedPreferences("daoshuri", MODE_PRIVATE).edit()
                            .putString("news_cache_v41", out.toString())
                            .putLong("news_ts", System.currentTimeMillis()).apply();
                    final int n = out.length();
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        public void run() {
                            if (tab == 2 && newsDetail == null) render();
                            if (manual) Toast.makeText(MainActivity.this, "已刷新 " + n + " 条国内外热点", Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        public void run() { if (tab == 2 && newsDetail == null) render(); }
                    });
                    if (manual) toast("拉取失败，显示缓存，检查网络再试");
                }
            }
        }).start();
    }
    private String newsImage(String item) {
        String[] pats = {"media:thumbnail[^>]*url=\"([^\"]+)\"", "media:content[^>]*url=\"([^\"]+)\"",
                "enclosure[^>]*url=\"([^\"]+\\.(?:jpg|jpeg|png|webp)[^\"]*)\"", "<img[^>]*src=\"([^\"]+)\""};
        for (String pat : pats) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?is)" + pat).matcher(item);
            if (m.find()) return m.group(1).replace("&amp;", "&");
        }
        return "";
    }
    private String stripHtml(String v) {
        if (v == null) return "";
        for (int k = 0; k < 3; k++) {
            String before = v;
            v = decodeEntities(v);
            v = v.replaceAll("(?is)<script.*?</script>", " ").replaceAll("(?is)<style.*?</style>", " ");
            v = v.replaceAll("(?is)<br[^>]*>", "\n").replaceAll("(?is)</(p|div|li|h[1-6]|tr|blockquote)>", "\n\n");
            v = v.replaceAll("(?is)<[^>]+>", " ");
            if (v.equals(before)) break;
        }
        v = decodeEntities(v);
        v = v.replaceAll("https?://\\S+", " ").replaceAll("www\\.\\S+", " ");
        v = v.replaceAll("<[^>]*>", " ");
        v = v.replaceAll("[ \t]+", " ").replaceAll(" *\n *", "\n").replaceAll("\n{3,}", "\n\n");
        return v.trim();
    }
    private String decodeEntities(String v) {
        v = v.replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">")
             .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
             .replace("&mdash;", "—").replace("&ndash;", "–").replace("&hellip;", "…")
             .replace("&ldquo;", "“").replace("&rdquo;", "”");
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("&#(x[0-9a-fA-F]+|\\d+);").matcher(v);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            try {
                String g = m.group(1);
                int cp = g.startsWith("x") ? Integer.parseInt(g.substring(1), 16) : Integer.parseInt(g);
                m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(String.valueOf((char) cp)));
            } catch (Exception e) { m.appendReplacement(sb, " "); }
        }
        m.appendTail(sb);
        return sb.toString().replace("&amp;", "&");
    }
    private String cnDate(String d) {
        String[] fmts = {"EEE, dd MMM yyyy HH:mm:ss Z", "EEE, dd MMM yyyy HH:mm:ss zzz"};
        for (String f : fmts) {
            try {
                java.util.Date dt = new SimpleDateFormat(f, Locale.ENGLISH).parse(d.trim());
                return new SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(dt);
            } catch (Exception ignored) {}
        }
        return "";
    }
    private String translateZh(String text) {
        if (text == null || text.trim().isEmpty()) return text == null ? "" : text;
        int han = 0, letters = 0;
        for (char c : text.toCharArray()) { if (c >= 0x4E00 && c <= 0x9FFF) han++; else if (Character.isLetter(c)) letters++; }
        if (han > letters) return text;
        String cacheKey = "tr_" + sha256Hex(text).substring(0, 24);
        String cached = prefs().getString(cacheKey, "");
        if (!cached.isEmpty()) return cached;
        StringBuilder out = new StringBuilder();
        for (String para : text.split("\n")) {
            if (para.trim().isEmpty()) { out.append("\n"); continue; }
            int i = 0;
            while (i < para.length()) {
                int end = Math.min(para.length(), i + 380);
                String chunk = para.substring(i, end);
                String zh = null;
                for (int attempt = 0; attempt < 2 && zh == null; attempt++) zh = translateChunk(chunk);
                if (zh == null) return null; // caller shows Chinese retry prompt, never English
                out.append(zh);
                i = end;
            }
            out.append("\n");
        }
        String result = out.toString().trim();
        if (!result.isEmpty()) prefs().edit().putString(cacheKey, result).apply();
        return result;
    }
    private String bingIg = "", bingKey = "", bingToken = "";
    private synchronized boolean fetchBingToken(String host) {
        try {
            String html = httpGet("https://" + host + "/translator");
            java.util.regex.Matcher m1 = java.util.regex.Pattern.compile("IG:\"([^\"]+)\"").matcher(html);
            java.util.regex.Matcher m2 = java.util.regex.Pattern.compile("params_AbusePreventionHelper\\s*=\\s*\\[(\\d+),\"([^\"]+)\"").matcher(html);
            if (m1.find() && m2.find()) { bingIg = m1.group(1); bingKey = m2.group(1); bingToken = m2.group(2); return true; }
        } catch (Exception ignored) {}
        return false;
    }
    private String translateBing(String chunk) {
        String[] hosts = {"cn.bing.com", "www.bing.com"};
        for (String host : hosts) {
            try {
                if (bingToken.isEmpty() && !fetchBingToken(host)) continue;
                String form = "fromLang=en&to=zh-Hans&text=" + java.net.URLEncoder.encode(chunk, "UTF-8")
                        + "&token=" + java.net.URLEncoder.encode(bingToken, "UTF-8") + "&key=" + bingKey;
                String resp = httpPostForm("https://" + host + "/ttranslatev3?isVertical=1&IG=" + bingIg + "&IID=translator.5023.1", form);
                JSONArray arr = new JSONArray(resp);
                String t = arr.getJSONObject(0).getJSONArray("translations").getJSONObject(0).optString("text");
                if (!t.isEmpty()) return t;
            } catch (Exception e) { bingToken = ""; }
        }
        return null;
    }
    private String httpPostForm(String urlStr, String form) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setConnectTimeout(6000); c.setReadTimeout(8000);
        c.setRequestMethod("POST"); c.setDoOutput(true); c.setUseCaches(false);
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        java.io.OutputStream os = c.getOutputStream();
        os.write(form.getBytes("UTF-8")); os.close();
        InputStream in = c.getInputStream();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        StringBuilder sb = new StringBuilder(); String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();
        return sb.toString();
    }
    private String translateChunk(String chunk) {
        String bing = translateBing(chunk); // domestic-reachable first
        if (bing != null) return bing;
        try {
            String u = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=zh-CN&dt=t&q="
                    + java.net.URLEncoder.encode(chunk, "UTF-8");
            JSONArray parts = new JSONArray(httpGet(u)).getJSONArray(0);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) sb.append(parts.getJSONArray(i).optString(0));
            if (sb.length() > 0) return sb.toString();
        } catch (Exception ignored) {}
        try {
            String u = "https://api.mymemory.translated.net/get?langpair=en|zh-CN&q="
                    + java.net.URLEncoder.encode(chunk, "UTF-8");
            String t = new JSONObject(httpGet(u)).getJSONObject("responseData").optString("translatedText");
            String up = t.toUpperCase();
            if (!t.isEmpty() && !up.contains("QUERY") && !up.contains("INVALID") && !up.contains("WARNING") && !up.contains("LIMIT")) return t;
        } catch (Exception ignored) {}
        return null;
    }
    private String xmlTag(String s, String tag) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?s)<" + tag + ">(.*?)</" + tag + ">").matcher(s);
        if (!m.find()) return "";
        String v = m.group(1).trim();
        v = v.replaceAll("(?s)<!\\[CDATA\\[(.*?)\\]\\]>", "$1");
        return v.trim();
    }

    private Bitmap loadBitmap(Uri uri) throws Exception {
        InputStream in = getContentResolver().openInputStream(uri);
        Bitmap b = BitmapFactory.decodeStream(in);
        in.close();
        return b;
    }
    private String saveToGallery(Bitmap bmp, String name, Bitmap.CompressFormat fmt, int quality) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                cv.put(MediaStore.Images.Media.MIME_TYPE, fmt == Bitmap.CompressFormat.PNG ? "image/png" : "image/jpeg");
                cv.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/倒数日工具箱");
                Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                OutputStream out = getContentResolver().openOutputStream(uri);
                bmp.compress(fmt, quality, out); out.close();
                return "已存相册 Pictures/倒数日工具箱/" + name;
            } else {
                File dir = new File(getExternalFilesDir(null), "工具箱");
                dir.mkdirs();
                File f = new File(dir, name);
                FileOutputStream out = new FileOutputStream(f);
                bmp.compress(fmt, quality, out); out.close();
                return "已存 " + f.getAbsolutePath();
            }
        } catch (Exception e) { return "保存失败：" + e.getMessage(); }
    }
    private void handleToolImage(final Uri uri) {
        Toast.makeText(this, "处理中…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                try {
                    Bitmap bmp = loadBitmap(uri);
                    if (bmp == null) { toast("图片读取失败"); return; }
                    String ts = String.valueOf(System.currentTimeMillis() % 100000000);
                    if (toolArg.equals("compress")) {
                        int w = bmp.getWidth(), h = bmp.getHeight();
                        float scale = Math.min(1f, 1600f / Math.max(w, h));
                        Bitmap small = Bitmap.createScaledBitmap(bmp, (int)(w*scale), (int)(h*scale), true);
                        toast(saveToGallery(small, "压缩_" + ts + ".jpg", Bitmap.CompressFormat.JPEG, 70)
                                + "\n" + w + "×" + h + " → " + small.getWidth() + "×" + small.getHeight());
                    } else if (toolArg.equals("convert")) {
                        toast(saveToGallery(bmp, "转换_" + ts + ".png", Bitmap.CompressFormat.PNG, 100) + "（PNG）\n"
                                + saveToGallery(bmp, "转换_" + ts + ".jpg", Bitmap.CompressFormat.JPEG, 92) + "（JPG）");
                    } else if (toolArg.equals("nine")) {
                        int w = bmp.getWidth() / 3, h = bmp.getHeight() / 3;
                        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) {
                            Bitmap part = Bitmap.createBitmap(bmp, c * w, r * h, w, h);
                            saveToGallery(part, "九宫格_" + ts + "_" + (r * 3 + c + 1) + ".jpg", Bitmap.CompressFormat.JPEG, 92);
                        }
                        toast("九宫格 9 张已存相册，按 1-9 顺序发朋友圈");
                    } else if (toolArg.equals("watermark")) {
                        Bitmap copy = bmp.copy(Bitmap.Config.ARGB_8888, true);
                        Canvas canvas = new Canvas(copy);
                        Paint paint = new Paint();
                        paint.setColor(Color.argb(180, 255, 255, 255));
                        paint.setTextSize(Math.max(28, copy.getWidth() / 18f));
                        paint.setShadowLayer(4, 2, 2, Color.argb(160, 0, 0, 0));
                        paint.setTypeface(Typeface.DEFAULT_BOLD);
                        String wm = "东东 · 倒数日";
                        canvas.drawText(wm, copy.getWidth() - paint.measureText(wm) - 24,
                                copy.getHeight() - 24, paint);
                        toast(saveToGallery(copy, "水印_" + ts + ".jpg", Bitmap.CompressFormat.JPEG, 92));
                    }
                } catch (Exception e) { toast("处理失败，换一张图试试"); }
            }
        }).start();
    }
    private LinearLayout dialogForm() {
        LinearLayout f = new LinearLayout(this);
        f.setOrientation(LinearLayout.VERTICAL);
        f.setPadding(dp(20), dp(10), dp(20), dp(10));
        return f;
    }
    private void toolQr() {
        LinearLayout form = dialogForm();
        final EditText input = new EditText(this);
        input.setHint("输入文字或链接");
        form.addView(input);
        final ImageView iv = new ImageView(this);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(240), dp(240)));
        form.addView(iv);
        Button gen = btn("生成二维码（需联网）", true, new Act() {
            public void run() {
                final String txt = input.getText().toString().trim();
                if (txt.isEmpty()) return;
                new Thread(new Runnable() {
                    public void run() {
                        try {
                            String url = "https://api.qrserver.com/v1/create-qr-code/?size=600x600&data="
                                    + java.net.URLEncoder.encode(txt, "UTF-8");
                            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                            c.setConnectTimeout(10000); c.setReadTimeout(15000);
                            final Bitmap bmp = BitmapFactory.decodeStream(c.getInputStream());
                            new Handler(Looper.getMainLooper()).post(new Runnable() {
                                public void run() {
                                    iv.setImageBitmap(bmp);
                                    toast(saveToGallery(bmp, "二维码_" + (System.currentTimeMillis() % 100000) + ".png",
                                            Bitmap.CompressFormat.PNG, 100));
                                }
                            });
                        } catch (Exception e) { toast("生成失败，检查网络"); }
                    }
                }).start();
            }
        });
        form.addView(gen);
        new ThemedBuilder(this).setTitle("二维码生成").setView(form).setPositiveButton("关闭", null).show();
    }
    private void toolLight() {
        LinearLayout form = dialogForm();
        TextView tv = text("💡", 60, Color.rgb(255,200,60), true);
        tv.setGravity(Gravity.CENTER);
        form.addView(tv);
        form.addView(text("把屏幕亮度调到最高就是补光灯，关掉对话框恢复。", 14, Color.GRAY, false));
        final float old = getWindow().getAttributes().screenBrightness;
        android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = 1f; getWindow().setAttributes(lp);
        new ThemedBuilder(this).setTitle("补光灯").setView(form)
                .setPositiveButton("关灯", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        android.view.WindowManager.LayoutParams p = getWindow().getAttributes();
                        p.screenBrightness = old; getWindow().setAttributes(p);
                    }
                }).show();
    }
    private JSONArray toolData(String key) {
        try { return new JSONArray(getSharedPreferences("daoshuri", MODE_PRIVATE).getString(dataPrefix() + "tool_" + key, "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }
    private void toolList(final String key, final String title, String hint1, String hint2, final boolean monthly) {
        LinearLayout form = dialogForm();
        final TextView listTv = text("", 15, Color.rgb(28,28,30), false);
        form.addView(listTv);
        final EditText in1 = new EditText(this); in1.setHint(hint1); form.addView(in1);
        final EditText in2 = new EditText(this); in2.setHint(hint2);
        in2.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        form.addView(in2);
        final Runnable refresh = new Runnable() {
            public void run() {
                JSONArray arr = toolData(key);
                StringBuilder sb = new StringBuilder();
                double total = 0;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    sb.append("• ").append(o.optString("name")).append("  ¥").append(o.optDouble("amount"))
                            .append(monthly ? "/月" : "").append("  ").append(o.optString("date")).append("\n");
                    total += o.optDouble("amount");
                }
                if (arr.length() == 0) sb.append("还没有记录，下面添加。\n");
                sb.append("\n合计：¥").append(String.format(Locale.CHINA, "%.2f", total)).append(monthly ? "/月" : "");
                listTv.setText(sb.toString());
            }
        };
        Button add = btn("添加", true, new Act() {
            public void run() {
                String n = in1.getText().toString().trim();
                if (n.isEmpty()) return;
                double amt = 0;
                try { amt = Double.parseDouble(in2.getText().toString().trim()); } catch (Exception ignored) {}
                try {
                    JSONArray arr = toolData(key);
                    JSONObject o = new JSONObject();
                    o.put("name", n); o.put("amount", amt);
                    o.put("date", new SimpleDateFormat("M月d日", Locale.CHINA).format(new java.util.Date()));
                    arr.put(o);
                    getSharedPreferences("daoshuri", MODE_PRIVATE).edit().putString(dataPrefix() + "tool_" + key, arr.toString()).apply();
                } catch (Exception ignored) {}
                in1.setText(""); in2.setText(""); refresh.run();
            }
        });
        form.addView(add);
        Button clear = btn("清空全部", false, new Act() {
            public void run() {
                getSharedPreferences("daoshuri", MODE_PRIVATE).edit().putString(dataPrefix() + "tool_" + key, "[]").apply();
                refresh.run();
            }
        });
        form.addView(clear);
        refresh.run();
        ScrollView sv = new ScrollView(this); sv.addView(form);
        new ThemedBuilder(this).setTitle(title).setView(sv).setPositiveButton("关闭", null).show();
    }
    private void toolUnit() {
        LinearLayout form = dialogForm();
        final EditText input = new EditText(this);
        input.setHint("数值"); input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        form.addView(input);
        final TextView out = text("", 15, Color.rgb(28,28,30), false);
        String[][] units = {{"米→厘米/千米/英尺", "len"}, {"千克→斤/磅", "weight"}, {"℃→℉", "temp"}, {"平方米→亩", "area"}};
        for (final String[] u : units) {
            Button b = btn(u[0], false, new Act() {
                public void run() {
                    double v = 0;
                    try { v = Double.parseDouble(input.getText().toString().trim()); } catch (Exception e) { return; }
                    if (u[1].equals("len")) out.setText(v + " 米 = " + v * 100 + " 厘米 = " + v / 1000 + " 千米 = " + String.format(Locale.CHINA, "%.2f", v * 3.28084) + " 英尺");
                    else if (u[1].equals("weight")) out.setText(v + " 千克 = " + v * 2 + " 斤 = " + String.format(Locale.CHINA, "%.2f", v * 2.20462) + " 磅");
                    else if (u[1].equals("temp")) out.setText(v + "℃ = " + String.format(Locale.CHINA, "%.1f", v * 9 / 5 + 32) + "℉");
                    else out.setText(v + " 平方米 = " + String.format(Locale.CHINA, "%.3f", v / 666.67) + " 亩");
                }
            });
            b.setLayoutParams(lpMatch(8)); form.addView(b);
        }
        form.addView(out);
        new ThemedBuilder(this).setTitle("单位换算").setView(form).setPositiveButton("关闭", null).show();
    }
    private void toolFx() {
        LinearLayout form = dialogForm();
        form.addView(text("静态参考汇率（非实时，约数）：1美元≈7.2元，1欧元≈7.8元，1英镑≈9.1元，100日元≈4.7元，1港元≈0.92元", 13, Color.GRAY, false));
        final EditText input = new EditText(this);
        input.setHint("人民币金额"); input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        form.addView(input);
        final TextView out = text("", 15, Color.rgb(28,28,30), false);
        Button b = btn("换算", true, new Act() {
            public void run() {
                double v = 0;
                try { v = Double.parseDouble(input.getText().toString().trim()); } catch (Exception e) { return; }
                out.setText("¥" + v + " ≈ $" + String.format(Locale.CHINA, "%.2f", v / 7.2)
                        + " / €" + String.format(Locale.CHINA, "%.2f", v / 7.8)
                        + " / £" + String.format(Locale.CHINA, "%.2f", v / 9.1)
                        + " / " + String.format(Locale.CHINA, "%.0f", v / 0.047) + "日元"
                        + " / " + String.format(Locale.CHINA, "%.2f", v / 0.92) + "港元");
            }
        });
        form.addView(b); form.addView(out);
        new ThemedBuilder(this).setTitle("货币换算（静态汇率）").setView(form).setPositiveButton("关闭", null).show();
    }
    private void toolTime() {
        LinearLayout form = dialogForm();
        final EditText input = new EditText(this);
        input.setHint("分钟数"); input.setInputType(InputType.TYPE_CLASS_NUMBER);
        form.addView(input);
        final TextView out = text("现在：" + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new java.util.Date())
                + "\n时间戳：" + System.currentTimeMillis() / 1000, 15, Color.rgb(28,28,30), false);
        Button b = btn("分钟换算", true, new Act() {
            public void run() {
                long v = 0;
                try { v = Long.parseLong(input.getText().toString().trim()); } catch (Exception e) { return; }
                out.setText(v + " 分钟 = " + v / 60 + " 小时 " + v % 60 + " 分 = " + String.format(Locale.CHINA, "%.2f", v / 1440.0) + " 天");
            }
        });
        form.addView(b); form.addView(out);
        new ThemedBuilder(this).setTitle("时间计算器").setView(form).setPositiveButton("关闭", null).show();
    }
    private void toolWords() {
        LinearLayout form = dialogForm();
        final EditText input = new EditText(this);
        input.setHint("粘贴文字"); input.setMinLines(4);
        form.addView(input);
        final TextView out = text("", 15, Color.rgb(28,28,30), true);
        Button b = btn("统计", true, new Act() {
            public void run() {
                String s = input.getText().toString();
                int han = 0;
                for (char c : s.toCharArray()) if (c >= 0x4e00 && c <= 0x9fa5) han++;
                out.setText("总字符 " + s.length() + " · 汉字 " + han + " · 不含空格 " + s.replaceAll("\\s", "").length());
            }
        });
        form.addView(b); form.addView(out);
        new ThemedBuilder(this).setTitle("字数统计").setView(form).setPositiveButton("关闭", null).show();
    }
    private void toolPwd() {
        final String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%";
        StringBuilder sb = new StringBuilder();
        java.security.SecureRandom r = new java.security.SecureRandom();
        for (int i = 0; i < 16; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        new ThemedBuilder(this).setTitle("随机密码（16位）")
                .setMessage(sb.toString())
                .setPositiveButton("再来一个", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { toolPwd(); }
                })
                .setNegativeButton("关闭", null).show();
    }
    private void toolTomato() {
        LinearLayout form = dialogForm();
        final TextView tv = text("25:00", 44, Color.rgb(220,38,38), true);
        tv.setGravity(Gravity.CENTER);
        form.addView(tv);
        final int[] sec = {1500};
        final boolean[] running = {false};
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable[] tick = new Runnable[1];
        tick[0] = new Runnable() {
            public void run() {
                if (!running[0]) return;
                sec[0]--;
                tv.setText(String.format(Locale.CHINA, "%02d:%02d", sec[0] / 60, sec[0] % 60));
                if (sec[0] <= 0) { running[0] = false; tv.setText("🍅 完成！休息5分钟"); return; }
                h.postDelayed(tick[0], 1000);
            }
        };
        Button start = btn("开始/暂停", true, new Act() {
            public void run() {
                running[0] = !running[0];
                if (running[0]) h.postDelayed(tick[0], 1000);
            }
        });
        form.addView(start);
        new ThemedBuilder(this).setTitle("番茄钟 25分钟").setView(form)
                .setPositiveButton("关闭", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { running[0] = false; }
                }).show();
    }
    private void toolRandom() {
        LinearLayout form = dialogForm();
        final EditText input = new EditText(this);
        input.setHint("选项用空格或逗号隔开，如：火锅 烧烤 麻辣烫");
        form.addView(input);
        final TextView out = text("", 20, Color.rgb(220,38,38), true);
        out.setGravity(Gravity.CENTER);
        Button b = btn("抽一个", true, new Act() {
            public void run() {
                String[] parts = input.getText().toString().trim().split("[\\s,，]+");
                if (parts.length == 0 || parts[0].isEmpty()) return;
                out.setText("🎲 " + parts[new java.util.Random().nextInt(parts.length)]);
            }
        });
        form.addView(b); form.addView(out);
        new ThemedBuilder(this).setTitle("随机抽签（纠结终结者）").setView(form).setPositiveButton("关闭", null).show();
    }
    private void toolRecord() {
        LinearLayout form = dialogForm();
        final TextView tv = text("点开始录音，再点停止，存到 APP 目录", 14, Color.GRAY, false);
        form.addView(tv);
        Button b = btn("🎙 开始/停止录音", true, new Act() {
            public void run() {
                try {
                    if (recorder == null) {
                        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 55);
                            tv.setText("请先允许录音权限，再点一次");
                            return;
                        }
                        recordFile = new File(getExternalFilesDir(null), "录音_" + System.currentTimeMillis() + ".m4a");
                        recorder = new MediaRecorder();
                        recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
                        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                        recorder.setOutputFile(recordFile.getAbsolutePath());
                        recorder.prepare(); recorder.start();
                        tv.setText("🔴 录音中…再点停止");
                    } else {
                        recorder.stop(); recorder.release(); recorder = null;
                        tv.setText("已保存：" + recordFile.getAbsolutePath());
                    }
                } catch (Exception e) { tv.setText("录音失败：" + e.getMessage()); recorder = null; }
            }
        });
        form.addView(b);
        new ThemedBuilder(this).setTitle("录音机").setView(form).setPositiveButton("关闭", null).show();
    }


    // ---- editor (v4.4 simplified, row style) ----
    private LinearLayout editorRow(String icon, String label) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(18), dp(14), dp(18), dp(14));
        TextView i = text(icon, 19, themeSub(), false);
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(42), LinearLayout.LayoutParams.WRAP_CONTENT));
        r.addView(i);
        r.addView(text(label, 17, themeText(), false));
        View sp = new View(this);
        sp.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        r.addView(sp);
        return r;
    }
    private TextView editorValue(String s) {
        TextView t = text(s, 16, themePrimary(), false);
        t.setGravity(Gravity.RIGHT);
        return t;
    }
    private View editorDivider() {
        View v = new View(this);
        v.setBackgroundColor(Color.rgb(238, 238, 238));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        lp.leftMargin = dp(60);
        v.setLayoutParams(lp);
        return v;
    }
    private LinearLayout editorSwitchRow(String icon, String label, Switch sw) {
        LinearLayout r = editorRow(icon, label);
        r.addView(sw);
        return r;
    }

    private void showEditor(final Event existing) {
        final Event e = existing == null ? new Event() : existing;
        final boolean isNew = existing == null;
        if (isNew) {
            e.id = System.currentTimeMillis();
            Calendar c = today(); c.add(Calendar.DAY_OF_MONTH, 7);
            e.date = presetEditorDate != null ? presetEditorDate : c.get(Calendar.YEAR) + "-" + (c.get(Calendar.MONTH) + 1) + "-" + c.get(Calendar.DAY_OF_MONTH);
            presetEditorDate = null;
            if (filterCategory != null) e.category = filterCategory;
        }
        final String[] dateHolder = {e.date};
        final boolean[] lunarMode = {e.repeatMode == 4};
        final int[] colorIdx = {Math.abs(e.color) % COLORS.length};
        final int[] catIdx = {Math.max(0, categories.indexOf(e.category))};
        final int[] repMode = {e.repeatMode == 0 && e.repeatYearly ? 3 : e.repeatMode};
        final int[] monthEndRule = {e.monthEndRule};
        final String[] ruleNames = {"提前到当月最后一天", "顺延到下月1日"};
        final int[] remind = {e.remindDays};
        final String[] repNames = {"不重复", "每周", "每月", "每年", "农历每年"};
        final String[] remNames = {"关闭", "当天", "提前1天", "提前一周", "提前30天", "自定义天数"}; final int[] remVals = {-1,0,1,7,30,-2};

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(themeBg());

        // header bar like reference: back / title / save
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(themePrimary());
        header.setPadding(dp(8), dp(10), dp(8), dp(10));
        final AlertDialog[] holder = new AlertDialog[1];
        TextView back = text("‹", 30, Color.WHITE, false);
        back.setGravity(Gravity.CENTER);
        back.setLayoutParams(new LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (holder[0] != null) holder[0].dismiss(); } });
        header.addView(back);
        TextView title = text(isNew ? "添加新日子" : "编辑日子", 20, Color.WHITE, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);
        final TextView headerSave = text("保存", 17, Color.WHITE, false);
        headerSave.setGravity(Gravity.CENTER);
        headerSave.setLayoutParams(new LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT));
        header.addView(headerSave);
        root.addView(header);

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);

        // event name
        LinearLayout nameRow = editorRow("💼", "");
        final EditText nameInput = new EditText(this);
        nameInput.setText(e.name);
        nameInput.setHint("输入事件名称");
        nameInput.setTextSize(18 * fontScale());
        nameInput.setBackgroundColor(Color.TRANSPARENT);
        nameInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        nameRow.addView(nameInput);
        form.addView(nameRow);
        form.addView(editorDivider());

        // target date + solar/lunar toggle
        LinearLayout dateLabelRow = editorRow("🗓", "目标日");
        TextView dateHint = text("未来为倒数，过去为正数", 12, themeSub(), false);
        dateLabelRow.addView(dateHint);
        form.addView(dateLabelRow);
        LinearLayout dateRow = new LinearLayout(this);
        dateRow.setOrientation(LinearLayout.HORIZONTAL);
        dateRow.setGravity(Gravity.CENTER_VERTICAL);
        dateRow.setPadding(dp(60), dp(2), dp(18), dp(14));
        final TextView dateValue = text("", 18, themePrimary(), false);
        dateValue.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        dateRow.addView(dateValue);
        final TextView solarBtn = text("公历", 15, themePrimary(), true);
        final TextView lunarBtn = text("农历", 15, themeSub(), false);
        for (TextView b : new TextView[]{solarBtn, lunarBtn}) {
            b.setGravity(Gravity.CENTER);
            b.setPadding(dp(16), dp(7), dp(16), dp(7));
        }
        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable segBg = new GradientDrawable();
        segBg.setColor(Color.rgb(240, 240, 240)); segBg.setCornerRadius(dp(10));
        seg.setBackground(segBg);
        seg.addView(solarBtn); seg.addView(lunarBtn);
        dateRow.addView(seg);
        form.addView(dateRow);
        form.addView(editorDivider());

        final Runnable refreshDate = new Runnable() { public void run() {
            Calendar c = parseDate(dateHolder[0]);
            dateValue.setText(lunarMode[0] ? lunarStr(c) : fmtShort(c));
            GradientDrawable on = new GradientDrawable();
            on.setColor(Color.WHITE); on.setCornerRadius(dp(10));
            on.setStroke(Math.max(1, dp(1)), Color.rgb(210, 215, 230));
            solarBtn.setBackground(lunarMode[0] ? null : on);
            lunarBtn.setBackground(lunarMode[0] ? on : null);
            solarBtn.setTextColor(lunarMode[0] ? themeSub() : themePrimary());
            lunarBtn.setTextColor(lunarMode[0] ? themePrimary() : themeSub());
        }};
        refreshDate.run();
        solarBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { lunarMode[0] = false; refreshDate.run(); } });
        lunarBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { lunarMode[0] = true; refreshDate.run(); } });
        dateValue.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (!lunarMode[0]) {
                    Calendar c = parseDate(dateHolder[0]);
                    themedDatePicker(new DatePickerDialog.OnDateSetListener() {
                        public void onDateSet(android.widget.DatePicker view, int y, int m, int d) {
                            dateHolder[0] = y + "-" + (m + 1) + "-" + d;
                            refreshDate.run();
                        }
                    }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
                } else {
                    // lunar date picker: year / month / day -> convert to solar
                    int ly = 2026, lm = 1, ld = 1;
                    try {
                        Calendar pc = parseDate(dateHolder[0]);
                        android.icu.util.ChineseCalendar cc = new android.icu.util.ChineseCalendar();
                        cc.setTimeInMillis(pc.getTimeInMillis());
                        ly = pc.get(Calendar.YEAR); if (pc.get(Calendar.MONTH) <= 1 && cc.get(android.icu.util.Calendar.MONTH) >= 10) ly--;
                        lm = cc.get(android.icu.util.Calendar.MONTH) + 1;
                        ld = cc.get(android.icu.util.Calendar.DAY_OF_MONTH);
                    } catch (Exception ignored) {}
                    LinearLayout pick = new LinearLayout(MainActivity.this);
                    pick.setOrientation(LinearLayout.HORIZONTAL);
                    pick.setGravity(Gravity.CENTER);
                    final NumberPicker yp = new NumberPicker(MainActivity.this);
                    yp.setMinValue(1900); yp.setMaxValue(2100); yp.setValue(ly);
                    final NumberPicker mp = new NumberPicker(MainActivity.this);
                    mp.setMinValue(1); mp.setMaxValue(12); mp.setValue(lm);
                    mp.setDisplayedValues(LUNAR_MONTHS);
                    final NumberPicker dpick = new NumberPicker(MainActivity.this);
                    dpick.setMinValue(1); dpick.setMaxValue(30); dpick.setValue(ld);
                    dpick.setDisplayedValues(LUNAR_DAYS);
                    pick.addView(yp); pick.addView(mp); pick.addView(dpick);
                    new ThemedBuilder(MainActivity.this).setTitle("选择农历日期").setView(pick)
                        .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                try {
                                    // Convert, then verify the resulting lunar year and
                                    // correct any EXTENDED_YEAR offset on this device.
                                    Calendar solar = Calendar.getInstance();
                                    int extYear = yp.getValue() + 2637;
                                    for (int attempt = 0; attempt < 3; attempt++) {
                                        android.icu.util.ChineseCalendar cc = new android.icu.util.ChineseCalendar();
                                        cc.clear();
                                        cc.set(android.icu.util.Calendar.EXTENDED_YEAR, extYear);
                                        cc.set(android.icu.util.Calendar.MONTH, mp.getValue() - 1);
                                        cc.set(android.icu.util.Calendar.DAY_OF_MONTH, dpick.getValue());
                                        cc.set(android.icu.util.Calendar.IS_LEAP_MONTH, 0);
                                        solar.setTimeInMillis(cc.getTimeInMillis());
                                        int gotYear = solar.get(Calendar.YEAR);
                                        if (solar.get(Calendar.MONTH) <= 1 && mp.getValue() >= 11) gotYear--;
                                        int diff = yp.getValue() - gotYear;
                                        if (diff == 0) break;
                                        extYear += diff;
                                    }
                                    dateHolder[0] = solar.get(Calendar.YEAR) + "-" + (solar.get(Calendar.MONTH) + 1) + "-" + solar.get(Calendar.DAY_OF_MONTH);
                                } catch (Exception ex) {
                                    Toast.makeText(MainActivity.this, "这个农历日期不存在，换一天试试", Toast.LENGTH_SHORT).show();
                                }
                                refreshDate.run();
                            }
                        }).setNegativeButton("取消", null).show();
                }
            }
        });

        // category (倒数本)
        LinearLayout catRow = editorRow("📖", "倒数本");
        final TextView catValue = editorValue("❤️ " + categories.get(catIdx[0]) + "  ›");
        catRow.addView(catValue);
        catRow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            new ThemedBuilder(MainActivity.this).setTitle("倒数本")
                .setSingleChoiceItems(categories.toArray(new String[0]), catIdx[0], new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        catIdx[0] = which;
                        catValue.setText("❤️ " + categories.get(which) + "  ›");
                        d.dismiss();
                    }
                }).show();
        }});
        form.addView(catRow);
        form.addView(editorDivider());

        // pinned switch
        final Switch pinnedSw = new Switch(this);
        pinnedSw.setChecked(e.pinned);
        form.addView(editorSwitchRow("⬆️", "置顶", pinnedSw));
        form.addView(editorDivider());

        // repeat
        final LinearLayout[] ruleRowHolder = new LinearLayout[1];
        LinearLayout repRow = editorRow("🔁", "重复");
        final TextView repValue = editorValue(repNames[repMode[0]] + "  ›");
        repRow.addView(repValue);
        repRow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            new ThemedBuilder(MainActivity.this).setTitle("重复")
                .setSingleChoiceItems(repNames, repMode[0], new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        repMode[0] = which;
                        repValue.setText(repNames[which] + "  ›");
                        if (ruleRowHolder[0] != null) ruleRowHolder[0].setVisibility((which == 2 || which == 3) ? View.VISIBLE : View.GONE);
                        if (which == 4) { lunarMode[0] = true; refreshDate.run(); }
                        d.dismiss();
                    }
                }).show();
        }});
        form.addView(repRow);
        form.addView(editorDivider());
        // 无该日规则（仅每月/每年显示，如发薪日31号、2月29日）
        final LinearLayout ruleRow = editorRow("📅", "无该日时");
        ruleRowHolder[0] = ruleRow;
        final TextView ruleValue = editorValue(ruleNames[monthEndRule[0]] + "  ›");
        ruleRow.addView(ruleValue);
        ruleRow.setVisibility((repMode[0] == 2 || repMode[0] == 3) ? View.VISIBLE : View.GONE);
        ruleRow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            new ThemedBuilder(MainActivity.this).setTitle("当月没有这一天时")
                .setMessage("例如每月31号发薪：2月没有31号。\n· 提前到当月最后一天：2月最后一天\n· 顺延到下月1日：3月1日\n每年2月29日同理。")
                .setSingleChoiceItems(ruleNames, monthEndRule[0], new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        monthEndRule[0] = which;
                        ruleValue.setText(ruleNames[which] + "  ›");
                        d.dismiss();
                    }
                }).setNegativeButton("取消", null).show();
        }});
        form.addView(ruleRow);
        form.addView(editorDivider());

        // advanced (collapsed)
        LinearLayout advRow = editorRow("🧩", "进阶设置");
        final TextView advArrow = editorValue("›");
        advRow.addView(advArrow);
        form.addView(advRow);
        TextView advHint = text("颜色 / 备注 / 提醒 / 纪念日 / 归档", 13, themeSub(), false);
        advHint.setPadding(dp(60), 0, dp(18), dp(12));
        form.addView(advHint);

        final LinearLayout adv = new LinearLayout(this);
        adv.setOrientation(LinearLayout.VERTICAL);
        adv.setVisibility(View.GONE);
        // color dots
        LinearLayout colorRow = editorRow("🎨", "卡片颜色");
        final LinearLayout dots = new LinearLayout(this);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        final TextView[] dotViews = new TextView[COLORS.length];
        for (int i = 0; i < COLORS.length; i++) {
            final int idx = i;
            TextView dot = text("●", 26, COLORS[i], false);
            dot.setPadding(dp(3), 0, dp(3), 0);
            dot.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                colorIdx[0] = idx;
                for (int j = 0; j < dotViews.length; j++) dotViews[j].setText(j == idx ? "◉" : "●");
            }});
            dotViews[i] = dot;
            dots.addView(dot);
        }
        dotViews[colorIdx[0]].setText("◉");
        colorRow.addView(dots);
        adv.addView(colorRow);
        adv.addView(editorDivider());
        // note
        LinearLayout noteRow = editorRow("📝", "");
        final EditText noteInput = new EditText(this);
        noteInput.setText(e.note); noteInput.setHint("备注（可空）");
        noteInput.setTextSize(16 * fontScale());
        noteInput.setBackgroundColor(Color.TRANSPARENT);
        noteInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        noteRow.addView(noteInput);
        adv.addView(noteRow);
        adv.addView(editorDivider());
        // remind
        LinearLayout remRow = editorRow("🔔", "提醒通知");
        final TextView remValue = editorValue(remNames[remind[0]==30?4:remind[0]==7?3:remind[0]>=0&&remind[0]<=1?remind[0]+1:remind[0]<0?0:5] + "  ›");
        remRow.addView(remValue);
        remRow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            new ThemedBuilder(MainActivity.this).setTitle("提醒通知（需允许通知权限）")
                .setSingleChoiceItems(remNames, remind[0]==30?4:remind[0]==7?3:remind[0]>=0&&remind[0]<=1?remind[0]+1:remind[0]<0?0:5, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        if (remVals[which] == -2) {
                            final EditText inp = new EditText(MainActivity.this); inp.setHint("提前多少天，如 3");
                            inp.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                            new ThemedBuilder(MainActivity.this).setTitle("自定义提醒").setView(inp)
                              .setPositiveButton("确定", new DialogInterface.OnClickListener(){ public void onClick(DialogInterface dd,int ww){
                                try { remind[0]=Math.max(0,Integer.parseInt(inp.getText().toString().trim())); } catch(Exception ex){ remind[0]=1; }
                                remValue.setText("提前"+remind[0]+"天  ›"); }}).setNegativeButton("取消",null).show();
                        } else { remind[0] = remVals[which]; remValue.setText(remNames[which] + "  ›"); }
                        d.dismiss();
                    }
                }).show();
        }});
        adv.addView(remRow);
        adv.addView(editorDivider());
        final Switch memorialSw = new Switch(this); memorialSw.setChecked(e.memorial);
        adv.addView(editorSwitchRow("💍", "纪念日模式（数已过天数）", memorialSw));
        adv.addView(editorDivider());
        final Switch archivedSw = new Switch(this); archivedSw.setChecked(e.archived);
        adv.addView(editorSwitchRow("📦", "归档（不在首页显示）", archivedSw));
        adv.addView(editorDivider());
        final Switch hiddenSw = new Switch(this); hiddenSw.setChecked(e.hidden);
        adv.addView(editorSwitchRow("🙈", "隐藏", hiddenSw));
        if (!isNew) {
            adv.addView(editorDivider());
            LinearLayout bgRow = editorRow("🖼", "设置背景图");
            bgRow.addView(editorValue("›"));
            bgRow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pendingBgEvent = e; pickEventBg(); } });
            adv.addView(bgRow);
            adv.addView(editorDivider());
            LinearLayout shareRow = editorRow("📤", "生成分享卡片");
            shareRow.addView(editorValue("›"));
            shareRow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { shareCard(e); } });
            adv.addView(shareRow);
            adv.addView(editorDivider());
            LinearLayout delRow = editorRow("🗑", "删除这个日子");
            delRow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                new ThemedBuilder(MainActivity.this)
                    .setTitle("删除「" + e.name + "」？").setMessage("删了就没了，确认吗？")
                    .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            events.remove(e); if (detailEvent == e) detailEvent = null; save(); render();
                            if (holder[0] != null) holder[0].dismiss();
                            Toast.makeText(MainActivity.this, "已删除", Toast.LENGTH_SHORT).show();
                        }
                    }).setNegativeButton("取消", null).show();
            }});
            adv.addView(delRow);
        }
        form.addView(adv);
        advRow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            boolean open = adv.getVisibility() != View.VISIBLE;
            adv.setVisibility(open ? View.VISIBLE : View.GONE);
            advArrow.setText(open ? "⌄" : "›");
        }});

        ScrollView sv = new ScrollView(this);
        sv.addView(form);
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(sv);

        // big save button
        Button saveBtn = new Button(this);
        saveBtn.setText("保存");
        saveBtn.setTextSize(18 * fontScale());
        GradientDrawable saveBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{themeLight(), themePrimary()});
        saveBg.setCornerRadius(dp(999));
        saveBtn.setBackground(saveBg);
        saveBtn.setTextColor(themeNight()?Color.rgb(25,27,34):Color.WHITE);
        saveBtn.setTypeface(Typeface.DEFAULT_BOLD);
        saveBtn.setAllCaps(false);
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        saveLp.setMargins(dp(18), dp(14), dp(18), dp(22));
        saveBtn.setLayoutParams(saveLp);
        root.addView(saveBtn);

        View.OnClickListener doSave = new View.OnClickListener() {
            public void onClick(View v) {
                String name = nameInput.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(MainActivity.this, "先输入事件名称", Toast.LENGTH_SHORT).show();
                    nameInput.requestFocus();
                    return;
                }
                e.name = name; e.date = dateHolder[0];
                e.note = noteInput.getText().toString().trim();
                e.color = colorIdx[0];
                e.category = categories.get(catIdx[0]);
                e.pinned = pinnedSw.isChecked();
                e.memorial = memorialSw.isChecked();
                e.archived = archivedSw.isChecked();
                e.hidden = hiddenSw.isChecked();
                e.repeatMode = repMode[0];
                e.monthEndRule = monthEndRule[0];
                e.repeatYearly = e.repeatMode == 3;
                e.remindDays = remind[0];
                if (e.createdAt == 0) e.createdAt = System.currentTimeMillis();
                if (e.remindDays >= 0) requestNotifPermission();
                if (e.pinned) { int pc=0; for (Event o : events) if (o != e && o.pinned) pc++;
                    if (pc >= 3) { e.pinned = false; Toast.makeText(MainActivity.this,"置顶最多3个",Toast.LENGTH_LONG).show(); } }
                if (isNew) events.add(e);
                save(); render();
                if (holder[0] != null) holder[0].dismiss();
                Toast.makeText(MainActivity.this, "已保存", Toast.LENGTH_SHORT).show();
            }
        };
        saveBtn.setOnClickListener(doSave);
        headerSave.setOnClickListener(doSave);

        AlertDialog dialog = new ThemedBuilder(this).setView(root).create();
        holder[0] = dialog;
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(themeBg()));
        }
    }
    private CheckBox check(String label, boolean val) {
        CheckBox c = new CheckBox(this);
        c.setText(label); c.setChecked(val);
        return c;
    }

    // ---- v7.1 skin page (independent page, screenshot style) ----
    private int mixColor(int a, int b, float t) {
        return Color.rgb(
            (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
            (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
            (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }
    private void initSkinSelection() {
        SharedPreferences sp = prefs();
        if (blueWhite()) { skinSelKind = 0; skinSelIndex = themeIndex(); }
        else if (skinIndex == 7) { skinSelKind = 2; skinSelIndex = 7; }
        else { skinSelKind = 1; skinSelIndex = Math.max(0, Math.min(SKINS.length - 1, skinIndex)); }
        custBg1 = sp.getInt("custom_bg1", SKINS[0].bg1);
        custBg2 = sp.getInt("custom_bg2", SKINS[0].bg2);
        custAccent = sp.getInt("custom_accent", SKINS[0].accent);
        boolean dark = isDark(custBg1) && isDark(custBg2);
        custCard = sp.getInt("custom_card", dark ? rgb(40,42,58) : rgb(255,255,255));
        custAlphaPct = Math.max(0, Math.min(100, sp.getInt("custom_alpha", 68)));
        custRadius = Math.max(0, Math.min(40, sp.getInt("custom_radius", 24)));
        custInit = true;
    }
    private void showSkinPicker() {
        initSkinSelection();
        showSkinPage = true;
        render();
        if (scrollView != null) scrollView.post(new Runnable() { public void run() { scrollView.scrollTo(0, 0); } });
    }
    private String pendingSkinName() {
        if (skinSelKind == 0) return THEME_NAMES[Math.max(0, Math.min(THEME_NAMES.length - 1, skinSelIndex))];
        if (skinSelKind == 1) return SKINS[Math.max(0, Math.min(SKINS.length - 1, skinSelIndex))].name;
        return "我的主题";
    }
    private int[] pendingSkinColors() { // bg1, bg2, card, primary, text
        if (skinSelKind == 0) {
            int i = Math.max(0, Math.min(THEME_NAMES.length - 1, skinSelIndex));
            return new int[]{THEME_BG[i], THEME_BG2[i], THEME_CARD[i], THEME_PRIMARY[i], THEME_TEXT[i]};
        }
        if (skinSelKind == 1) {
            Skin sk = SKINS[Math.max(0, Math.min(SKINS.length - 1, skinSelIndex))];
            return new int[]{sk.bg1, sk.bg2, sk.cardRgb, sk.accent, sk.text};
        }
        boolean dark = isDark(custBg1) && isDark(custBg2);
        return new int[]{custBg1, custBg2, custCard, custAccent, dark ? rgb(245,245,247) : rgb(28,28,30)};
    }
    private boolean pendingIsCurrent() {
        if (skinSelKind == 0) return blueWhite() && themeIndex() == skinSelIndex;
        if (skinSelKind == 1) return !blueWhite() && !photoSkin && skinIndex == skinSelIndex;
        return !blueWhite() && skinIndex == 7;
    }
    private void selectSkinPending(int kind, int index) {
        final int y = scrollView == null ? 0 : scrollView.getScrollY();
        skinSelKind = kind; skinSelIndex = index;
        render();
        if (scrollView != null) scrollView.post(new Runnable() { public void run() { scrollView.scrollTo(0, y); } });
    }
    private View miniEventPill(int card, int primary, int sub) {
        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL); pill.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable pd = new GradientDrawable();
        pd.setColor(card); pd.setCornerRadius(dp(10));
        pd.setStroke(Math.max(1, dp(1)), Color.argb(60, 128, 128, 128));
        pill.setBackground(pd); pill.setPadding(dp(8), dp(5), dp(8), dp(5));
        TextView t = new TextView(this);
        t.setText("生日 · 还有 12 天"); t.setTextSize(10); t.setTextColor(sub);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        pill.addView(t);
        TextView n = new TextView(this);
        n.setText("12"); n.setTextSize(15); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(primary);
        pill.addView(n);
        return pill;
    }
    private View skinPreviewCard(String name, int bg1, int bg2, int card, int primary, int textColor, boolean selected, final Act act) {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{bg1, bg2});
        d.setCornerRadius(dp(18));
        d.setStroke(Math.max(1, dp(selected ? 3 : 1)), selected ? primary : Color.argb(70, 128, 128, 128)); // v8.4 clear selected border
        c.setBackground(d); c.setPadding(dp(9), dp(8), dp(9), dp(8));
        c.addView(miniEventPill(card, primary, mixColor(textColor, bg1, 0.35f)));
        TextView nm = new TextView(this);
        nm.setText(name); nm.setTextSize(15); nm.setTypeface(Typeface.DEFAULT_BOLD); nm.setTextColor(textColor);
        nm.setPadding(dp(2), dp(6), 0, 0);
        c.addView(nm);
        wrap.addView(c, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        if (selected) {
            TextView check = new TextView(this);
            check.setText("✓"); check.setTextSize(16); check.setTypeface(Typeface.DEFAULT_BOLD);
            check.setTextColor(isDark(primary) ? Color.WHITE : Color.rgb(25,27,34));
            check.setGravity(Gravity.CENTER);
            GradientDrawable cd = new GradientDrawable();
            cd.setShape(GradientDrawable.OVAL); cd.setColor(primary); cd.setStroke(Math.max(1, dp(2)), Color.WHITE);
            check.setBackground(cd);
            FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(dp(28), dp(28));
            clp.gravity = Gravity.TOP | Gravity.END; clp.setMargins(0, dp(6), dp(6), 0);
            wrap.addView(check, clp);
        }
        wrap.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { act.run(); } });
        return wrap;
    }
    private void addSkinCardRows(View[] cards) {
        for (int i = 0; i < cards.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(80));
            rlp.topMargin = dp(10); row.setLayoutParams(rlp);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            clp.rightMargin = dp(5); cards[i].setLayoutParams(clp); row.addView(cards[i]);
            if (i + 1 < cards.length) {
                LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                clp2.leftMargin = dp(5); cards[i + 1].setLayoutParams(clp2); row.addView(cards[i + 1]);
            } else {
                View spacer = new View(this);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                slp.leftMargin = dp(5); spacer.setLayoutParams(slp); row.addView(spacer);
            }
            root.addView(row);
        }
    }
    private TextView skinSection(String title) {
        TextView t = mineText(title, 16, themeText(), true);
        t.setPadding(dp(2), dp(20), 0, dp(2));
        return t;
    }
    private LinearLayout swatchRow(final int[] colors, final int current, final Act[] acts) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(6), 0, dp(2));
        for (int i = 0; i < colors.length; i++) {
            final int idx = i;
            TextView b = new TextView(this);
            b.setText(current == colors[i] ? "✓" : "");
            b.setTextSize(15); b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setTextColor(isDark(colors[i]) ? Color.WHITE : themePrimary());
            b.setGravity(Gravity.CENTER);
            GradientDrawable d = new GradientDrawable();
            d.setColor(colors[i]); d.setCornerRadius(dp(12));
            d.setStroke(Math.max(1, dp(current == colors[i] ? 3 : 1)),
                    current == colors[i] ? themePrimary() : Color.argb(90, 128, 128, 128));
            b.setBackground(d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
            lp.setMargins(dp(3), 0, dp(3), 0); b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { acts[idx].run(); } });
            row.addView(b);
        }
        return row;
    }
    private View sliderRow(String label, String valueText, int max, int progress,
                           final SeekBar.OnSeekBarChangeListener listener, final TextView[] valueOut) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.HORIZONTAL); wrap.setGravity(Gravity.CENTER_VERTICAL);
        wrap.setPadding(0, dp(8), 0, 0);
        TextView lab = mineText(label, 14, themeText(), false);
        lab.setLayoutParams(new LinearLayout.LayoutParams(dp(92), LinearLayout.LayoutParams.WRAP_CONTENT));
        wrap.addView(lab);
        TextView val = mineText(valueText, 14, themeSub(), false);
        val.setLayoutParams(new LinearLayout.LayoutParams(dp(52), LinearLayout.LayoutParams.WRAP_CONTENT));
        wrap.addView(val);
        if (valueOut != null) valueOut[0] = val;
        SeekBar bar = new SeekBar(this);
        bar.setMax(max); bar.setProgress(Math.max(0, Math.min(max, progress)));
        bar.setOnSeekBarChangeListener(listener);
        bar.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        wrap.addView(bar);
        return wrap;
    }
    private void saveCustomTheme(boolean apply) {
        prefs().edit().putInt("custom_bg1", custBg1).putInt("custom_bg2", custBg2)
                .putInt("custom_accent", custAccent).putInt("custom_card", custCard)
                .putInt("custom_alpha", custAlphaPct).putInt("custom_radius", custRadius).apply();
        if (apply) {
            skinSelKind = 2; skinSelIndex = 7;
            applySkin(7); // render() keeps us on the skin page
        }
    }
    private void applyPendingSkin() {
        if (skinSelKind == 0) {
            prefs().edit().putInt("theme_index", skinSelIndex).putInt("ui_style", 1)
                    .putBoolean("photo_skin", false).apply();
            photoSkin = false; loadSkin(); applyBackground(); render();
            Toast.makeText(this, "已应用主题：" + pendingSkinName(), Toast.LENGTH_SHORT).show();
        } else if (skinSelKind == 1) {
            applySkin(skinSelIndex);
            Toast.makeText(this, "已应用主题：" + pendingSkinName(), Toast.LENGTH_SHORT).show();
        } else {
            saveCustomTheme(true);
            Toast.makeText(this, "已应用我的主题", Toast.LENGTH_SHORT).show();
        }
    }
    private void addSkinFooter() {
        int[] pc = pendingSkinColors();
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL); // v8.3 two small buttons side by side
        footer.setBackgroundColor(pc[0]); // v8.4 footer follows selected theme bg
        footer.setPadding(dp(16), dp(8), dp(16), dp(10));
        Button apply = new Button(this);
        apply.setText("应用主题"); apply.setAllCaps(false); apply.setTextSize(14); apply.setMinWidth(0); apply.setMinimumWidth(0); apply.setPadding(dp(6),0,dp(6),0);
        apply.setTypeface(Typeface.DEFAULT_BOLD);
        apply.setTextColor(isDark(pc[3]) ? Color.WHITE : Color.rgb(25,27,34));
        GradientDrawable ad = new GradientDrawable();
        ad.setColor(pc[3]); ad.setCornerRadius(dp(999)); apply.setBackground(ad);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        alp.rightMargin = dp(5); apply.setLayoutParams(alp);
        apply.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { applyPendingSkin(); } });
        footer.addView(apply);
        Button save = new Button(this);
        save.setText("保存为我的主题"); save.setAllCaps(false); save.setTextSize(14); save.setMinWidth(0); save.setMinimumWidth(0); save.setPadding(dp(6),0,dp(6),0);
        save.setTypeface(Typeface.DEFAULT_BOLD); save.setTextColor(pc[3]); // v8.4 follows selected theme
        GradientDrawable sd = new GradientDrawable();
        sd.setColor(pc[2]); sd.setCornerRadius(dp(999));
        sd.setStroke(Math.max(1, dp(1)), pc[3]); save.setBackground(sd);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        slp.leftMargin = dp(5); save.setLayoutParams(slp);
        save.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            saveCustomTheme(true);
            Toast.makeText(MainActivity.this, "我的主题已保存并应用", Toast.LENGTH_SHORT).show();
        }});
        footer.addView(save);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.gravity = Gravity.BOTTOM; flp.bottomMargin = dp(76); // above bottom nav
        footer.setLayoutParams(flp);
        footer.setElevation(dp(8));
        skinFooter = footer;
        frame.addView(footer);
    }

    private void renderSkinPage() {
        if (!custInit || skinSelKind < 0) initSkinSelection();
        if (frame != null) frame.setBackgroundColor(themeBg());
        if (bgImage != null) bgImage.setVisibility(View.GONE);
        if (bgOverlay != null) bgOverlay.setVisibility(View.GONE);
        root.setPadding(dp(16), dp(2), dp(16), dp(176)); // v8.4 room so fixed footer never covers last cards

        // current / selected preview (small card, screenshot style)
        root.addView(skinSection(pendingIsCurrent() ? "当前主题" : "已选主题（点应用主题生效）"));
        int[] pc = pendingSkinColors();
        LinearLayout curRow = new LinearLayout(this);
        curRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(80));
        crlp.topMargin = dp(10); curRow.setLayoutParams(crlp);
        View curCard = skinPreviewCard(pendingSkinName(), pc[0], pc[1], pc[2], pc[3], pc[4], true,
                new Act() { public void run() {} });
        LinearLayout.LayoutParams cclp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        cclp.rightMargin = dp(5); curCard.setLayoutParams(cclp); curRow.addView(curCard);
        View curSpacer = new View(this);
        LinearLayout.LayoutParams cslp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        cslp.leftMargin = dp(5); curSpacer.setLayoutParams(cslp); curRow.addView(curSpacer);
        root.addView(curRow);

        // builtin skins, double-column small preview cards
        root.addView(skinSection("内置主题"));
        View[] skinCards = new View[SKINS.length];
        for (int i = 0; i < SKINS.length; i++) {
            final int idx = i; Skin sk = SKINS[i];
            skinCards[i] = skinPreviewCard(sk.name, sk.bg1, sk.bg2, sk.cardRgb, sk.accent, sk.text,
                    skinSelKind == 1 && skinSelIndex == idx,
                    new Act() { public void run() { selectSkinPending(1, idx); } });
        }
        addSkinCardRows(skinCards);

        // theme palettes, double-column small preview cards
        root.addView(skinSection("主题配色（" + THEME_NAMES.length + "套）"));
        View[] themeCards = new View[THEME_NAMES.length];
        for (int i = 0; i < THEME_NAMES.length; i++) {
            final int idx = i;
            themeCards[i] = skinPreviewCard(THEME_NAMES[i], THEME_BG[i], THEME_BG2[i],
                    THEME_CARD[i], THEME_PRIMARY[i], THEME_TEXT[i],
                    skinSelKind == 0 && skinSelIndex == idx,
                    new Act() { public void run() { selectSkinPending(0, idx); } });
        }
        addSkinCardRows(themeCards);

        // custom theme
        root.addView(skinSection("自定义主题"));
        final LinearLayout custBox = new LinearLayout(this);
        custBox.setOrientation(LinearLayout.VERTICAL);
        custBox.setBackground(mineCardBg()); custBox.setElevation(dp(1));
        custBox.setPadding(dp(14), dp(12), dp(14), dp(14));
        custBox.setLayoutParams(lpMatch(0));
        root.addView(custBox);
        final LinearLayout[] custInner = new LinearLayout[1];
        final Runnable[] refreshCust = new Runnable[1];
        refreshCust[0] = new Runnable() { public void run() {
            if (custInner[0] != null) custBox.removeView(custInner[0]);
            LinearLayout inner = new LinearLayout(MainActivity.this);
            inner.setOrientation(LinearLayout.VERTICAL);
            custInner[0] = inner;
            // live preview
            boolean dark = isDark(custBg1) && isDark(custBg2);
            View preview = skinPreviewCard("我的主题", custBg1, custBg2, custCard, custAccent,
                    dark ? rgb(245,245,247) : rgb(28,28,30), skinSelKind == 2,
                    new Act() { public void run() { selectSkinPending(2, 7); } });
            preview.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(80)));
            inner.addView(preview);
            // background colors
            TextView bgLab = mineText("背景色", 14, themeText(), false);
            bgLab.setPadding(0, dp(14), 0, 0); inner.addView(bgLab);
            final int[] bgColors = {PALETTE[0], PALETTE[1], PALETTE[2], PALETTE[3],
                    PALETTE[4], PALETTE[5], PALETTE[6], PALETTE[7]};
            Act[] bgActs = new Act[bgColors.length];
            for (int i = 0; i < bgColors.length; i++) {
                final int c = bgColors[i];
                bgActs[i] = new Act() { public void run() {
                    custBg1 = c; custBg2 = mixColor(c, Color.WHITE, 0.45f);
                    skinSelKind = 2; skinSelIndex = 7; refreshCust[0].run();
                }};
            }
            inner.addView(swatchRow(bgColors, custBg1, bgActs));
            final int[] bgDark = {PALETTE[8], PALETTE[9], PALETTE[10], PALETTE[11],
                    rgb(18,22,38), rgb(10,32,48), rgb(51,51,51), rgb(0,0,0)};
            Act[] bgDarkActs = new Act[bgDark.length];
            for (int i = 0; i < bgDark.length; i++) {
                final int c = bgDark[i];
                bgDarkActs[i] = new Act() { public void run() {
                    custBg1 = c; custBg2 = mixColor(c, Color.WHITE, 0.18f);
                    skinSelKind = 2; skinSelIndex = 7; refreshCust[0].run();
                }};
            }
            inner.addView(swatchRow(bgDark, custBg1, bgDarkActs));
            // card colors
            TextView cardLab = mineText("卡片色", 14, themeText(), false);
            cardLab.setPadding(0, dp(12), 0, 0); inner.addView(cardLab);
            final int[] cardColors = {rgb(255,255,255), rgb(255,248,240), rgb(240,246,255),
                    rgb(238,250,240), rgb(255,242,245), rgb(40,42,58), rgb(32,38,58), rgb(20,48,68)};
            Act[] cardActs = new Act[cardColors.length];
            for (int i = 0; i < cardColors.length; i++) {
                final int c = cardColors[i];
                cardActs[i] = new Act() { public void run() {
                    custCard = c; skinSelKind = 2; skinSelIndex = 7; refreshCust[0].run();
                }};
            }
            inner.addView(swatchRow(cardColors, custCard, cardActs));
            // accent colors
            TextView acLab = mineText("强调色", 14, themeText(), false);
            acLab.setPadding(0, dp(12), 0, 0); inner.addView(acLab);
            final int[] acColors = {PALETTE[12], PALETTE[13], PALETTE[14], PALETTE[15],
                    PALETTE[16], PALETTE[17], PALETTE[18], rgb(128,92,64)};
            Act[] acActs = new Act[acColors.length];
            for (int i = 0; i < acColors.length; i++) {
                final int c = acColors[i];
                acActs[i] = new Act() { public void run() {
                    custAccent = c; skinSelKind = 2; skinSelIndex = 7; refreshCust[0].run();
                }};
            }
            inner.addView(swatchRow(acColors, custAccent, acActs));
            // sliders
            final TextView[] alphaVal = new TextView[1];
            inner.addView(sliderRow("卡片透明度", custAlphaPct + "%", 100, custAlphaPct,
                    new SeekBar.OnSeekBarChangeListener() {
                        public void onProgressChanged(SeekBar sb, int p, boolean u) {
                            custAlphaPct = p; skinSelKind = 2; skinSelIndex = 7;
                            if (alphaVal[0] != null) alphaVal[0].setText(p + "%");
                        }
                        public void onStartTrackingTouch(SeekBar sb) {}
                        public void onStopTrackingTouch(SeekBar sb) {}
                    }, alphaVal));
            final TextView[] radiusVal = new TextView[1];
            inner.addView(sliderRow("圆角大小", String.valueOf(custRadius), 40, custRadius,
                    new SeekBar.OnSeekBarChangeListener() {
                        public void onProgressChanged(SeekBar sb, int p, boolean u) {
                            custRadius = p; skinSelKind = 2; skinSelIndex = 7;
                            if (radiusVal[0] != null) radiusVal[0].setText(String.valueOf(p));
                        }
                        public void onStartTrackingTouch(SeekBar sb) {}
                        public void onStopTrackingTouch(SeekBar sb) {}
                    }, radiusVal));
            final TextView[] glassVal = new TextView[1];
            final SeekBar[] glassBarRef = new SeekBar[1];
            View glassRow = sliderRow("玻璃透明度",
                    Math.round(effectiveCardAlpha() * 100 / 255f) + "%", 255, effectiveCardAlpha(),
                    new SeekBar.OnSeekBarChangeListener() {
                        public void onProgressChanged(SeekBar sb, int p, boolean u) {
                            cardAlpha = p;
                            prefs().edit().putInt("card_alpha", p).apply();
                            if (glassVal[0] != null) glassVal[0].setText(Math.round(p * 100 / 255f) + "%");
                            renderNav();
                        }
                        public void onStartTrackingTouch(SeekBar sb) {}
                        public void onStopTrackingTouch(SeekBar sb) {}
                    }, glassVal);
            inner.addView(glassRow);
            TextView glassReset = mineText("恢复默认", 14, themePrimary(), false);
            glassReset.setPadding(dp(92), dp(4), 0, 0);
            glassReset.setPaintFlags(glassReset.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
            glassReset.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                cardAlpha = -1; prefs().edit().putInt("card_alpha", -1).apply();
                refreshCust[0].run(); renderNav();
                Toast.makeText(MainActivity.this, "已恢复默认透明度", Toast.LENGTH_SHORT).show();
            }});
            inner.addView(glassReset);
            // photo skin
            Button photo = btn(photoSkin ? "更换相册背景图" : "从相册选图作皮肤背景", false, new Act() {
                public void run() { pickPhoto(); }
            });
            LinearLayout.LayoutParams plp = lpMatch(0); plp.topMargin = dp(14);
            photo.setLayoutParams(plp); inner.addView(photo);
            if (photoSkin) {
                final TextView[] ovVal = new TextView[1];
                inner.addView(sliderRow("遮罩浓度", String.valueOf(overlayAlpha), 200,
                        Math.max(0, Math.min(200, overlayAlpha)),
                        new SeekBar.OnSeekBarChangeListener() {
                            public void onProgressChanged(SeekBar sb, int p, boolean u) {
                                overlayAlpha = p;
                                prefs().edit().putInt("overlay_alpha", p).apply();
                                if (ovVal[0] != null) ovVal[0].setText(String.valueOf(p));
                            }
                            public void onStartTrackingTouch(SeekBar sb) {}
                            public void onStopTrackingTouch(SeekBar sb) {}
                        }, ovVal));
                Button remove = btn("移除图片皮肤", false, new Act() {
                    public void run() {
                        photoSkin = false;
                        prefs().edit().putBoolean("photo_skin", false).apply();
                        render();
                    }
                });
                LinearLayout.LayoutParams rlp2 = lpMatch(0); rlp2.topMargin = dp(10);
                remove.setLayoutParams(rlp2); inner.addView(remove);
            }
            custBox.addView(inner);
        }};
        refreshCust[0].run();

        addSkinFooter();
    }

    // ---- v3.3 helpers ----
    private int progressPct(Event e) {
        long d = daysDiff(e);
        if (d <= 0) return d == 0 ? 100 : -1;
        long start;
        if (e.createdAt > 0) start = e.createdAt;
        else start = today().getTimeInMillis() - 30L * 86400000L;
        long end = effectiveDate(e).getTimeInMillis();
        if (end <= start) return -1;
        long now = today().getTimeInMillis();
        int pct = (int) ((now - start) * 100 / (end - start));
        return Math.max(0, Math.min(99, pct));
    }
    private View listRow(final Event e) {
        long d = daysDiff(e);
        int color = COLORS[Math.abs(e.color) % COLORS.length];
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(glass(18)); row.setElevation(dp(3));
        row.setPadding(dp(16), dp(14), dp(16), dp(14)); row.setLayoutParams(lpMatch(10));
        LinearLayout left = new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        left.addView(text((e.pinned ? "📌 " : "") + e.name, 17, curSkin.text, true));
        left.addView(text(fmtShort(effectiveDate(e)) + " · " + e.category, 12, curSkin.sub, false));
        row.addView(left);
        TextView num = text((d == 0 ? "今天" : Math.abs(d) + "天"), 26, color, true);
        num.setTypeface(numTypeface()); row.addView(num);
        row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showEditor(e); } });
        return row;
    }
    private View bigCard(final Event e) {
        long d = daysDiff(e);
        int color = COLORS[Math.abs(e.color) % COLORS.length];
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(glass(24)); card.setElevation(dp(6));
        card.setPadding(dp(20), dp(18), dp(20), dp(18));
        card.setLayoutParams(lpMatch(14));
        TextView label = text((e.pinned ? "📌 置顶 · " : "⭐ 最近 · ") + e.category, 13, color, true);
        card.addView(label);
        TextView name = text(e.name + (d == 0 ? " 就是今天" : d > 0 ? " 还有" : " 已经"), 22, curSkin.text, true);
        name.setPadding(0, dp(6), 0, 0); card.addView(name);
        TextView num = text(Math.abs(d) + " 天", 56, color, true); num.setLetterSpacing(-0.02f); num.setTypeface(numTypeface());
        card.addView(num);
        card.addView(text(fmtShort(effectiveDate(e)) + " · " + lunarStr(effectiveDate(e)), 13, curSkin.sub, false));
        int pct = progressPct(e);
        if (pct >= 0) {
            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(100); pb.setProgress(pct);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8));
            plp.setMargins(0, dp(12), 0, dp(4)); pb.setLayoutParams(plp); card.addView(pb);
            card.addView(text("进度已过 " + pct + "%", 12, curSkin.sub, false));
        }
        card.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showEditor(e); } });
        return card;
    }
    private void pickEventBg() {
        Intent i = new Intent(Intent.ACTION_PICK);
        i.setType("image/*");
        try { startActivityForResult(Intent.createChooser(i, "选择背景图"), 88); }
        catch (Exception ex) { Toast.makeText(this, "无法打开相册", Toast.LENGTH_LONG).show(); }
    }
    private void requestNotifPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            try { requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 55); } catch (Exception ignored) {}
        }
    }
    private void scheduleReminders() {
        try {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            for (Event e : events) {
                Intent i = new Intent(this, ReminderReceiver.class);
                i.putExtra("title", e.name);
                long d = daysDiff(e);
                i.putExtra("text", d == 0 ? "就是今天，别忘了" : "还有 " + d + " 天");
                PendingIntent pi = PendingIntent.getBroadcast(this, (int) (e.id % 100000),
                        i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                if (e.remindDays < 0 || e.archived || e.hidden) { am.cancel(pi); continue; }
                Calendar c = effectiveDate(e);
                c.add(Calendar.DAY_OF_MONTH, -e.remindDays);
                c.set(Calendar.HOUR_OF_DAY, prefs().getInt("remind_hour", 9)); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0);
                if (c.getTimeInMillis() > System.currentTimeMillis()) {
                    try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi); }
                    catch (Exception ex) { am.set(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi); }
                }
            }
        } catch (Exception ignored) {}
    }


    private void importSystemCalendar() {
        if (checkSelfPermission("android.permission.READ_CALENDAR") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.READ_CALENDAR"}, 77);
            Toast.makeText(this,"请允许读取日历后再点一次导入",Toast.LENGTH_LONG).show(); return;
        }
        try {
            android.database.Cursor cur = getContentResolver().query(
                android.provider.CalendarContract.Events.CONTENT_URI,
                new String[]{"title","dtstart"}, null, null, "dtstart ASC");
            int added=0, skipped=0; StringBuilder ids=new StringBuilder();
            if (cur != null) while (cur.moveToNext()) {
                String title=cur.getString(0); long start=cur.getLong(1);
                if (title==null||title.trim().isEmpty()||start<=0) continue;
                Calendar c=Calendar.getInstance(); c.setTimeInMillis(start);
                String date=String.format(java.util.Locale.CHINA,"%04d-%02d-%02d",c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH));
                boolean dup=false; for(Event e:events) if(e.name.equals(title.trim())&&e.date.equals(date)) dup=true;
                if(dup){skipped++;continue;}
                Event e=new Event(); e.id=System.currentTimeMillis()+added; e.name=title.trim(); e.date=date; e.category="生活"; e.createdAt=System.currentTimeMillis();
                events.add(e); ids.append(e.id).append(","); added++;
                if(added>=200) break;
            }
            if(cur!=null) cur.close();
            prefs().edit().putString("last_cal_import_ids",ids.toString()).apply();
            save(); scheduleReminders(); render();
            Toast.makeText(this,"已导入 "+added+" 个，跳过重复 "+skipped+" 个",Toast.LENGTH_LONG).show();
        } catch(Exception ex){ Toast.makeText(this,"导入系统日历失败",Toast.LENGTH_LONG).show(); }
    }
    private void undoCalendarImport() {
        String ids=prefs().getString("last_cal_import_ids","");
        if(ids.isEmpty()){Toast.makeText(this,"没有可撤销的导入",Toast.LENGTH_SHORT).show();return;}
        java.util.HashSet<String> set=new java.util.HashSet<String>(java.util.Arrays.asList(ids.split(",")));
        int before=events.size();
        java.util.Iterator<Event> it=events.iterator();
        while(it.hasNext()) if(set.contains(String.valueOf(it.next().id))) it.remove();
        prefs().edit().remove("last_cal_import_ids").apply(); save(); render();
        Toast.makeText(this,"已撤销导入 "+(before-events.size())+" 个",Toast.LENGTH_LONG).show();
    }
    private void chooseShareTemplate(final Event e) {
        new ThemedBuilder(this).setTitle("选择分享卡片模板")
            .setItems(new String[]{"蓝紫渐变","暖白日记","深色大字"}, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) { shareCard(e, w); }
            }).show();
    }
    // v6.8 quick-add redesign: theme shallow bg + thin border, top-right x,
    // primary "识别并继续" -> confirm page, lighter dim, theme text colors.
    private AlertDialog showThemedCard(LinearLayout card) {
        AlertDialog d = new ThemedBuilder(this).setView(card).create();
        d.setCanceledOnTouchOutside(true);
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            android.view.WindowManager.LayoutParams lp = d.getWindow().getAttributes();
            lp.dimAmount = 0.25f; // lighter mask
            d.getWindow().setAttributes(lp);
            d.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            int width = Math.min(dp(360), (int) (getResources().getDisplayMetrics().widthPixels * 0.88f));
            d.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            d.getWindow().setGravity(Gravity.CENTER);
        }
        return d;
    }
    private LinearLayout quickCardBase() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(22), dp(18), dp(22), dp(20));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(themeBg()); bg.setCornerRadius(dp(28));
        bg.setStroke(Math.max(1, dp(1)), themeTint()); // shallow bg, thin border
        card.setBackground(bg); card.setElevation(dp(10));
        return card;
    }
    private void showQuickAdd() { showQuickAdd(""); }
    private void showQuickAdd(String preset) {
        LinearLayout card = quickCardBase();
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this); title.setText("一句话添加");
        title.setTextSize(20); title.setTypeface(Typeface.DEFAULT_BOLD); title.setTextColor(themeText());
        head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final AlertDialog[] holder = new AlertDialog[1];
        TextView close = new TextView(this); close.setText("×"); close.setTextSize(26);
        close.setTextColor(themeSub()); close.setGravity(Gravity.CENTER);
        close.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ if(holder[0]!=null) holder[0].dismiss(); }});
        head.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        card.addView(head);
        TextView sub = new TextView(this); sub.setText("说一句，自动识别日期");
        sub.setTextSize(13); sub.setTextColor(themeSub()); sub.setPadding(0, dp(4), 0, dp(14));
        card.addView(sub);
        final EditText input = new EditText(this);
        input.setText(preset); input.setSelection(input.getText().length());
        input.setHint("例如：明天考试 / 3天后生日 / 12月25日生日 / 下周五旅行");
        input.setTextColor(themeText()); input.setHintTextColor(themeSub()); input.setTextSize(16);
        GradientDrawable ib = new GradientDrawable(); ib.setColor(themeTint()); ib.setCornerRadius(dp(18));
        ib.setStroke(Math.max(1, dp(1)), themeTint());
        input.setBackground(ib); input.setPadding(dp(16), dp(14), dp(16), dp(14));
        input.setMinLines(2); input.setGravity(Gravity.TOP);
        card.addView(input, lpMatch(16));
        LinearLayout actions = new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
        Button manual = btn("手动填写", false, new Act(){ public void run(){ if(holder[0]!=null) holder[0].dismiss(); showEditor(null); }});
        manual.setTextColor(themePrimary());
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, dp(52), 1f); mlp.rightMargin = dp(6);
        actions.addView(manual, mlp);
        Button go = btn("识别并继续", true, new Act(){ public void run(){
            String raw = input.getText().toString().trim();
            if (raw.isEmpty()) { Toast.makeText(MainActivity.this,"先输入一句话",Toast.LENGTH_SHORT).show(); return; }
            Event cand = quickAddParse(raw);
            if (cand == null) { Toast.makeText(MainActivity.this,"没识别到日期，改手动填写",Toast.LENGTH_LONG).show(); if(holder[0]!=null) holder[0].dismiss(); showEditor(null); return; }
            if (holder[0]!=null) holder[0].dismiss();
            showQuickConfirm(cand, raw);
        }});
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(0, dp(52), 1.3f); glp.leftMargin = dp(6);
        actions.addView(go, glp);
        card.addView(actions);
        holder[0] = showThemedCard(card);
    }
    private void showQuickConfirm(final Event e, final String raw) {
        LinearLayout card = quickCardBase();
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this); title.setText("确认添加");
        title.setTextSize(20); title.setTypeface(Typeface.DEFAULT_BOLD); title.setTextColor(themeText());
        head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final AlertDialog[] holder = new AlertDialog[1];
        TextView close = new TextView(this); close.setText("×"); close.setTextSize(26);
        close.setTextColor(themeSub()); close.setGravity(Gravity.CENTER);
        close.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ if(holder[0]!=null) holder[0].dismiss(); }});
        head.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        card.addView(head);
        Calendar c = parseDate(e.date); long d = daysDiff(e);
        TextView body = new TextView(this);
        body.setText(e.name + "\n" + fmt(c) + " " + WEEK[c.get(Calendar.DAY_OF_WEEK)-1] + "\n" + lunarStr(c)
            + "\n" + (d==0 ? "就是今天" : d>0 ? "还有 " + d + " 天" : "已经 " + (-d) + " 天"));
        body.setTextSize(16); body.setTextColor(themeText()); body.setLineSpacing(dp(4), 1.25f);
        GradientDrawable bb = new GradientDrawable(); bb.setColor(themeTint()); bb.setCornerRadius(dp(18));
        bb.setStroke(Math.max(1, dp(1)), themeTint());
        body.setBackground(bb); body.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams blp = lpMatch(16); blp.topMargin = dp(14);
        card.addView(body, blp);
        LinearLayout actions = new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
        Button back = btn("返回修改", false, new Act(){ public void run(){ if(holder[0]!=null) holder[0].dismiss(); showQuickAdd(raw); }});
        back.setTextColor(themePrimary());
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(0, dp(52), 1f); blp2.rightMargin = dp(6);
        actions.addView(back, blp2);
        Button ok = btn("确认添加", true, new Act(){ public void run(){
            e.id = System.currentTimeMillis(); e.createdAt = System.currentTimeMillis();
            events.add(e); save(); scheduleReminders(); render();
            if(holder[0]!=null) holder[0].dismiss();
            Toast.makeText(MainActivity.this,"已添加「"+e.name+"」"+e.date,Toast.LENGTH_LONG).show();
        }});
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0, dp(52), 1.3f); olp.leftMargin = dp(6);
        actions.addView(ok, olp);
        card.addView(actions);
        holder[0] = showThemedCard(card);
    }
    private Event quickAddParse(String raw) {
        if (raw.isEmpty()) return null;
        Calendar c = today(); String name = raw; boolean found = false;
        java.util.regex.Matcher m;
        m = java.util.regex.Pattern.compile("(\\d+)\\s*天后").matcher(raw);
        if (m.find()) { c.add(Calendar.DAY_OF_YEAR, Integer.parseInt(m.group(1))); name = raw.replace(m.group(0),"").trim(); found=true; }
        else if (raw.contains("后天")) { c.add(Calendar.DAY_OF_YEAR,2); name=raw.replace("后天","").trim(); found=true; }
        else if (raw.contains("明天")) { c.add(Calendar.DAY_OF_YEAR,1); name=raw.replace("明天","").trim(); found=true; }
        else if (raw.contains("今天")) { name=raw.replace("今天","").trim(); found=true; }
        else if ((m = java.util.regex.Pattern.compile("(\\d{4})[-年/](\\d{1,2})[-月/](\\d{1,2})日?").matcher(raw)).find()) {
            c.set(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))-1, Integer.parseInt(m.group(3)));
            name = raw.replace(m.group(0),"").trim(); found=true;
        } else if ((m = java.util.regex.Pattern.compile("(\\d{1,2})月(\\d{1,2})日").matcher(raw)).find()) {
            c.set(Calendar.MONTH, Integer.parseInt(m.group(1))-1); c.set(Calendar.DAY_OF_MONTH, Integer.parseInt(m.group(2)));
            if (c.before(today())) c.add(Calendar.YEAR,1);
            name = raw.replace(m.group(0),"").trim(); found=true;
        } else if ((m = java.util.regex.Pattern.compile("下周([一二三四五六日天])").matcher(raw)).find()) {
            int target = "一二三四五六日".indexOf(m.group(1).equals("天")?"日":m.group(1)) + 2; if (target>7) target=1;
            int cur = c.get(Calendar.DAY_OF_WEEK); int add = (target - cur + 7) % 7; if (add==0) add=7; add += 7;
            c.add(Calendar.DAY_OF_YEAR, add); name = raw.replace(m.group(0),"").trim(); found=true;
        }
        name = name.replaceAll("^[的\\s]+|[\\s]+$",""); if (name.isEmpty()) name = "新日子";
        if (!found) return null;
        Event e = new Event(); e.name = name;
        e.date = String.format(java.util.Locale.CHINA,"%04d-%02d-%02d",c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH));
        return e;
    }
    private void shareCard(Event e) { shareCard(e, 0); }
    private void shareCard(Event e, int template) {
        try {
            int W = 1080, H = 1350;
            Bitmap bm = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bm);
            int color = template==1 ? Color.rgb(247,246,242) : template==2 ? Color.rgb(24,24,32) : COLORS[Math.abs(e.color) % COLORS.length];
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(color); cv.drawRect(0, 0, W, H, p);
            p.setColor(Color.argb(70, 255, 255, 255)); cv.drawCircle(W - 120, 180, 320, p);
            cv.drawCircle(80, H - 160, 260, p);
            long d = daysDiff(e);
            p.setColor(template==1 ? Color.rgb(91,106,168) : Color.WHITE); p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(64);
            cv.drawText(e.name + (d == 0 ? " 就是今天" : d > 0 ? " 还有" : " 已经"), W / 2, 360, p);
            p.setTextSize(300); cv.drawText(String.valueOf(Math.abs(d)), W / 2, 720, p);
            p.setTextSize(72); cv.drawText("天", W / 2, 830, p);
            p.setTextSize(48); p.setTypeface(Typeface.DEFAULT);
            cv.drawText(fmtShort(effectiveDate(e)), W / 2, 980, p);
            cv.drawText(lunarStr(effectiveDate(e)), W / 2, 1060, p);
            p.setTextSize(42); cv.drawText("— 倒数日 —", W / 2, 1240, p);
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, "倒数日-" + e.name + ".png");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            if (Build.VERSION.SDK_INT >= 29) values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/倒数日");
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            OutputStream out = getContentResolver().openOutputStream(uri);
            bm.compress(Bitmap.CompressFormat.PNG, 100, out); out.close();
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/png"); share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "分享卡片"));
            Toast.makeText(this, "分享卡片已保存到相册", Toast.LENGTH_SHORT).show();
        } catch (Exception ex) { Toast.makeText(this, "生成分享卡片失败", Toast.LENGTH_LONG).show(); }
    }
    private void exportBackup(Uri uri) {
        try {
            JSONObject rootObj = new JSONObject();
            JSONArray arr = new JSONArray();
            for (Event e : events) {
                JSONObject o = new JSONObject();
                o.put("id", e.id); o.put("name", e.name); o.put("date", e.date); o.put("note", e.note);
                o.put("color", e.color); o.put("pinned", e.pinned); o.put("repeatYearly", e.repeatYearly);
                o.put("memorial", e.memorial); o.put("category", e.category);
                o.put("archived", e.archived); o.put("hidden", e.hidden);
                o.put("repeatMode", e.repeatMode); o.put("monthEndRule", e.monthEndRule); o.put("remindDays", e.remindDays); o.put("createdAt", e.createdAt);
                arr.put(o);
            }
            rootObj.put("events", arr);
            JSONArray cats = new JSONArray(); for (String c : categories) cats.put(c);
            rootObj.put("categories", cats);
            OutputStream out = getContentResolver().openOutputStream(uri);
            out.write(rootObj.toString(2).getBytes("UTF-8")); out.close();
            Toast.makeText(this, "备份已导出", Toast.LENGTH_SHORT).show();
        } catch (Exception ex) { Toast.makeText(this, "导出失败", Toast.LENGTH_LONG).show(); }
    }
    private void importBackup(Uri uri) {
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder(); String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            JSONObject rootObj = new JSONObject(sb.toString());
            JSONArray arr = rootObj.optJSONArray("events");
            if (arr == null) throw new Exception("bad");
            int added = 0;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Event e = new Event();
                e.id = o.optLong("id", System.currentTimeMillis() + i);
                boolean dup = false;
                for (Event x : events) if (x.id == e.id) { dup = true; break; }
                if (dup) e.id = System.currentTimeMillis() + i * 7 + 1;
                e.name = o.optString("name", ""); e.date = o.optString("date", "");
                if (e.name.isEmpty() || e.date.isEmpty()) continue;
                e.note = o.optString("note", ""); e.color = o.optInt("color", 0);
                e.pinned = false; e.repeatYearly = o.optBoolean("repeatYearly", false);
                e.memorial = o.optBoolean("memorial", false); e.category = o.optString("category", "生活");
                e.archived = o.optBoolean("archived", false); e.hidden = o.optBoolean("hidden", false);
                e.repeatMode = o.optInt("repeatMode", e.repeatYearly ? 3 : 0);
                e.monthEndRule = o.optInt("monthEndRule", 0);
                e.remindDays = o.optInt("remindDays", -1); e.createdAt = o.optLong("createdAt", 0);
                if (!categories.contains(e.category)) categories.add(e.category);
                events.add(e); added++;
            }
            save(); render();
            Toast.makeText(this, "已导入 " + added + " 个日子", Toast.LENGTH_SHORT).show();
        } catch (Exception ex) { Toast.makeText(this, "导入失败，文件不对", Toast.LENGTH_LONG).show(); }
    }


    // ---- settings (v3.3) ----
    private SharedPreferences prefs() { return getSharedPreferences("daoshuri", MODE_PRIVATE); }
    private Typeface numTypeface() {
        int f = prefs().getInt("num_font", 0);
        if (f == 1) return Typeface.create(Typeface.SERIF, Typeface.BOLD);
        if (f == 2) return Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
        if (f == 3) return Typeface.create("sans-serif-light", Typeface.NORMAL);
        return Typeface.DEFAULT_BOLD;
    }
    private TextView settingsSection(String title) {
        TextView t = text(title, 14, themeSub(), true);
        t.setPadding(dp(2), dp(14), 0, dp(6)); return t;
    }
    private void chooseSetting(final String title, final String[] options, final String key, final int def) {
        new ThemedBuilder(this).setTitle(title)
                .setSingleChoiceItems(options, prefs().getInt(key, def), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        prefs().edit().putInt(key, w).apply(); d.dismiss(); render();
                    }
                }).setNegativeButton("取消", null).show();
    }
    private void toggleSetting(String key, boolean def) {
        prefs().edit().putBoolean(key, !prefs().getBoolean(key, def)).apply(); render();
    }
    private long dirSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long n = 0; File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) n += dirSize(k);
        return n;
    }
    private void deleteDir(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) { File[] kids = f.listFiles(); if (kids != null) for (File k : kids) deleteDir(k); }
        f.delete();
    }
    private String cacheSizeStr() {
        long kb = dirSize(getCacheDir()) / 1024;
        return kb >= 1024 ? String.format(Locale.CHINA, "%.1f MB", kb / 1024.0) : kb + " KB";
    }
    private void confirmClearCache() {
        new ThemedBuilder(this).setTitle("清除缓存")
                .setMessage("当前缓存 " + cacheSizeStr() + "（含热点新闻缓存）。清除不会删除你的日子、账号、皮肤和记账数据。")
                .setPositiveButton("清除", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        deleteDir(getCacheDir());
                        prefs().edit().remove("news_cache").remove("news_cache_time").remove("news_cache_v40").remove("news_cache_v41").remove("news_ts").apply();
                        cachedBg = null; cachedBgStamp = -1;
                        Toast.makeText(MainActivity.this, "缓存已清除", Toast.LENGTH_SHORT).show();
                        render();
                    }
                }).setNegativeButton("取消", null).show();
    }
    private void shareApp() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, "倒数日APP（安卓）：不再忘记重要的日子。下载链接打开自动下载：https://rawcdn.githack.com/jiangyuan23/-/main/%E5%80%92%E6%95%B0%E6%97%A5.html");
        try { startActivity(Intent.createChooser(i, "分享给朋友")); }
        catch (Exception e) { Toast.makeText(this, "没有可用的分享应用", Toast.LENGTH_SHORT).show(); }
    }
    private void showAbout() {
        new ThemedBuilder(this).setTitle("关于倒数日")
                .setMessage("倒数日 v" + VERSION_NAME + "\n不再忘记重要的日子。\n\n倒数/纪念日、分类筛选、日历农历、热点新闻、相册皮肤、本地账号、提醒通知。")
                .setPositiveButton("检查更新", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { checkUpdate(); }
                })
                .setNeutralButton("更新日志", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        new ThemedBuilder(MainActivity.this).setTitle("更新日志").setMessage(CHANGELOG)
                                .setPositiveButton("知道了", null).show();
                    }
                })
                .setNegativeButton("关闭", null).show();
    }
    private void editDisplayName() {
        final EditText input = new EditText(this);
        input.setText(prefs().getString("display_name", "东东"));
        new ThemedBuilder(this).setTitle("修改资料").setView(input)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String v = input.getText().toString().trim();
                        if (!v.isEmpty()) { prefs().edit().putString("display_name", v).apply(); render(); }
                    }
                }).setNegativeButton("取消", null).show();
    }
    private void showAccountSecurity() {
        String msg = currentAccount.isEmpty()
                ? "当前是游客模式。在上方注册/登录本地账号后，数据按账号隔离；QQ/微信登录待腾讯开放平台申请后接入。"
                : "当前账号：" + currentAccount + "\n密码以加盐哈希存在本机。退出登录在上方账号区。";
        new ThemedBuilder(this).setTitle("账号与安全").setMessage(msg)
                .setPositiveButton("知道了", null).show();
    }
    private void setupAppLock() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint("设置4-6位PIN，留空保存则关闭");
        new ThemedBuilder(this).setTitle("应用锁PIN").setMessage("开启后每次打开APP需输入PIN。忘记PIN只能清除APP数据，请记好。")
                .setView(input)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String v = input.getText().toString().trim();
                        if (v.isEmpty()) { prefs().edit().remove("app_lock_pin").apply(); Toast.makeText(MainActivity.this, "应用锁已关闭", Toast.LENGTH_SHORT).show(); }
                        else if (v.length() < 4) Toast.makeText(MainActivity.this, "PIN至少4位", Toast.LENGTH_SHORT).show();
                        else { prefs().edit().putString("app_lock_pin", sha256Hex("lock:" + v)).apply(); Toast.makeText(MainActivity.this, "应用锁已开启", Toast.LENGTH_SHORT).show(); }
                        render();
                    }
                }).setNegativeButton("取消", null).show();
    }
    private void checkAppLock() {
        final String pin = prefs().getString("app_lock_pin", "");
        if (pin.isEmpty()) return;
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint("输入PIN解锁");
        AlertDialog dlg = new ThemedBuilder(this).setTitle("🔒 请输入PIN").setView(input)
                .setCancelable(false)
                .setPositiveButton("解锁", null).create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (sha256Hex("lock:" + input.getText().toString().trim()).equals(pin)) dlg.dismiss();
                else Toast.makeText(MainActivity.this, "PIN不对", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ---- persistence ----
    private void load() {
        events.clear(); categories.clear();
        SharedPreferences sp = getSharedPreferences("daoshuri", MODE_PRIVATE);
        currentAccount = sp.getString("current_account", "");
        try {
            JSONArray cats = new JSONArray(sp.getString(dataPrefix() + "categories", "[]"));
            for (int i = 0; i < cats.length(); i++) categories.add(cats.getString(i));
        } catch (Exception ignored) {}
        if (categories.isEmpty()) {
            categories.add("生活"); categories.add("工作"); categories.add("纪念日");
        }
        try {
            JSONArray arr = new JSONArray(sp.getString(dataPrefix() + "events", "[]"));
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
                e.repeatMode = o.optInt("repeatMode", e.repeatYearly ? 3 : 0);
                e.monthEndRule = o.optInt("monthEndRule", 0);
                e.remindDays = o.optInt("remindDays", -1);
                e.bgPath = o.optString("bgPath", "");
                e.createdAt = o.optLong("createdAt", 0);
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
                    .putString(dataPrefix() + "categories", cats.toString()).apply();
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
                o.put("repeatMode", e.repeatMode); o.put("monthEndRule", e.monthEndRule); o.put("remindDays", e.remindDays);
                o.put("bgPath", e.bgPath); o.put("createdAt", e.createdAt);
                arr.put(o);
            }
            getSharedPreferences("daoshuri", MODE_PRIVATE).edit()
                    .putString(dataPrefix() + "events", arr.toString()).apply();
            saveCategories();
            scheduleReminders();
        } catch (Exception ex) {
            Toast.makeText(this, "保存失败", Toast.LENGTH_SHORT).show();
        }
    }

    // ---- update ----
    private static String httpGet(String urlStr) throws Exception { return httpGet(urlStr, 6000, 8000); }
    private static String httpGet(String urlStr, int connectMs, int readMs) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setConnectTimeout(connectMs); c.setReadTimeout(readMs);
        c.setUseCaches(false);
        c.setRequestProperty("User-Agent", "dao-shu-ri-app");
        c.setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0");
        c.setRequestProperty("Pragma", "no-cache");
        if (urlStr.contains("api.github.com")) c.setRequestProperty("Accept", "application/vnd.github.raw");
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
    // v6.5: fetch ALL sources in parallel (old serial loop could take minutes when
    // GitHub timed out in China, so the popup never appeared in time).
    // Returns as soon as any source reports a newer version; otherwise best result.
    private static JSONObject fetchLatestUpdate() throws Exception {
        final Object lock = new Object();
        final JSONObject[] best = new JSONObject[1];
        final int[] done = new int[1];
        final long stamp = System.currentTimeMillis();
        for (final String base : UPDATE_URLS) {
            new Thread(new Runnable() {
                public void run() {
                    try {
                        String u = buildUpdateUrl(base, stamp);
                        JSONObject cand = new JSONObject(httpGet(u, 1200, 1500)); // v7.3: shorter timeouts
                        synchronized (lock) {
                            if (best[0] == null || cand.optInt("versionCode",0) > best[0].optInt("versionCode",0)) best[0] = cand;
                            lock.notifyAll(); // wake waiter: newer version pops immediately
                        }
                    } catch (Exception ignored) {}
                    synchronized (lock) { done[0]++; lock.notifyAll(); }
                }
            }).start();
        }
        long deadline = System.currentTimeMillis() + 2500; // v7.3
        synchronized (lock) {
            while (true) {
                if (best[0] != null && best[0].optInt("versionCode",0) > VERSION_CODE) return best[0];
                if (done[0] >= UPDATE_URLS.length) break;
                long remain = deadline - System.currentTimeMillis();
                if (remain <= 0) break;
                try { lock.wait(remain); } catch (InterruptedException e) { break; }
            }
        }
        if (best[0] == null) throw new Exception("no response");
        // _complete=false means some sources timed out: a best==current result
        // may just be a stale cache, callers must retry instead of "latest".
        try { best[0].put("_complete", done[0] >= UPDATE_URLS.length); } catch (Exception ignored) {}
        return best[0];
    }
    private String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new java.util.Date());
    }
    private boolean isUpdateSnoozed(int code) {
        SharedPreferences sp = getSharedPreferences("daoshuri", MODE_PRIVATE);
        return code == sp.getInt("update_snooze_code", 0)
                && todayKey().equals(sp.getString("update_snooze_date", ""));
    }
    private void snoozeUpdate() {
        getSharedPreferences("daoshuri", MODE_PRIVATE).edit()
                .putInt("update_snooze_code", pendingUpdateCode)
                .putString("update_snooze_date", todayKey()).apply();
    }
    // v6.1: centered popup card (not a top banner). One card at a time.
    private void showUpdateCard(final int code, final String name, final String log, final String dl) {
        if (isFinishing()) return;
        if (updateDialog != null && updateDialog.isShowing()) return;
        pendingUpdateCode = code; pendingUpdateUrl = dl;
        rememberUpdate(code, name, log, dl);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(24), dp(24), dp(24), dp(20));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(themeBg());
        cardBg.setCornerRadius(dp(28));
        cardBg.setStroke(Math.max(1, dp(1)), themeTint());
        card.setBackground(cardBg);
        card.setElevation(dp(10));

        TextView icon = new TextView(this);
        icon.setText("↑");
        icon.setTextSize(26); icon.setGravity(Gravity.CENTER);
        icon.setTextColor(themeNight() ? Color.rgb(25,27,34) : Color.WHITE);
        icon.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setShape(GradientDrawable.OVAL); iconBg.setColor(themePrimary());
        icon.setBackground(iconBg);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(56), dp(56));
        iconLp.gravity = Gravity.CENTER_HORIZONTAL; iconLp.bottomMargin = dp(14);
        card.addView(icon, iconLp);

        TextView title = new TextView(this);
        title.setText("发现新版 v" + name);
        title.setTextSize(21); title.setGravity(Gravity.CENTER);
        title.setTextColor(themeText()); title.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(title);

        TextView sub = new TextView(this);
        sub.setText("当前版本 v" + VERSION_NAME + "，更新后数据不会丢失");
        sub.setTextSize(14); sub.setGravity(Gravity.CENTER); sub.setTextColor(themeSub());
        sub.setPadding(0, dp(6), 0, dp(14));
        card.addView(sub);

        String brief = log == null ? "" : log.trim();
        if (!brief.isEmpty()) {
            TextView body = new TextView(this);
            body.setText(brief);
            body.setTextSize(15); body.setTextColor(themeText());
            body.setLineSpacing(dp(3), 1.2f);
            body.setPadding(dp(14), dp(12), dp(14), dp(12));
            GradientDrawable bodyBg = new GradientDrawable();
            bodyBg.setColor(themeTint()); bodyBg.setCornerRadius(dp(18));
            body.setBackground(bodyBg);
            ScrollView bodyScroll = new ScrollView(this);
            bodyScroll.addView(body);
            LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            bodyLp.bottomMargin = dp(18);
            card.addView(bodyScroll, bodyLp);
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button later = btn("稍后", false, new Act() { public void run() {
            // v6.5: no snooze record; next open/resume checks and pops again
            if (updateDialog != null) updateDialog.dismiss();
        }});
        later.setTextSize(16);
        LinearLayout.LayoutParams laterLp = new LinearLayout.LayoutParams(0, dp(52), 1f);
        laterLp.rightMargin = dp(6); actions.addView(later, laterLp);
        Button now = btn("立即更新", true, new Act() { public void run() {
            if (updateDialog != null) updateDialog.dismiss();
            downloadAndInstall(dl);
        }});
        now.setTextSize(16);
        LinearLayout.LayoutParams nowLp = new LinearLayout.LayoutParams(0, dp(52), 1.25f);
        nowLp.leftMargin = dp(6); actions.addView(now, nowLp);
        card.addView(actions);

        updateDialog = new ThemedBuilder(this).setView(card).create();
        updateDialog.setCanceledOnTouchOutside(true);
        updateDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface d) {
                updateDialog = null;
                refreshUpdateBadge(); // v8.2: red dot stays until updated
            }
        });
        updateDialog.show();
        if (updateDialog.getWindow() != null) {
            updateDialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            int width = Math.min(dp(360), (int) (getResources().getDisplayMetrics().widthPixels * 0.88f));
            updateDialog.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            updateDialog.getWindow().setGravity(Gravity.CENTER);
        }
        card.setAlpha(0f); card.setScaleX(0.92f); card.setScaleY(0.92f);
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).start();
    }
    // v7.3: SplashActivity prefetches the update check the moment the app opens,
    // so by the time the home page shows, the result is usually already in hand
    // and the popup appears immediately instead of after a fresh network round.
    private static volatile JSONObject prefetchedUpdate = null;
    private static volatile boolean prefetchRunning = false;
    static void prefetchUpdate() {
        if (prefetchRunning || prefetchedUpdate != null) return;
        prefetchRunning = true;
        new Thread(new Runnable() {
            public void run() {
                try { prefetchedUpdate = fetchLatestUpdate(); } catch (Exception ignored) {}
                prefetchRunning = false;
            }
        }).start();
    }
    private boolean showIfNewer(JSONObject o) {
        final int code = o.optInt("versionCode", 0);
        if (code <= VERSION_CODE) return false;
        final String name = o.optString("versionName", "");
        final String log = o.optString("changelog", "");
        final String dl = o.optString("download_url", "");
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            public void run() {
                if (!isFinishing() && !isDestroyed()) showUpdateCard(code, name, log, dl);
            }
        });
        return true;
    }
    // Launch/resume check: if a newer version exists, show one centered popup card.
    private volatile boolean autoCheckRunning = false;
    private void autoCheckUpdate() {
        if (autoCheckRunning) return;
        if (updateDialog != null && updateDialog.isShowing()) return;
        autoCheckRunning = true;
        new Thread(new Runnable() {
            public void run() {
                try {
                    // v7.3: consume the splash prefetch first (wait briefly if
                    // it is still in flight: it started earlier than we did).
                    for (int w = 0; w < 36 && prefetchedUpdate == null && prefetchRunning; w++) {
                        try { Thread.sleep(50L); } catch (Exception ignored) {}
                    }
                    JSONObject pre = prefetchedUpdate; prefetchedUpdate = null;
                    if (pre != null) {
                        if (showIfNewer(pre)) return;
                        if (pre.optInt("versionCode", 0) == VERSION_CODE
                                && pre.optBoolean("_complete", false)) return;
                    }
                    for (int i = 0; i < 6; i++) {
                        try {
                            final JSONObject o = fetchLatestUpdate();
                            final int code = o.optInt("versionCode", 0);
                            if (code > VERSION_CODE) {
                                final String name = o.optString("versionName", "");
                                final String log = o.optString("changelog", "");
                                final String dl = o.optString("download_url", "");
                                new Handler(Looper.getMainLooper()).post(new Runnable() {
                                    public void run() {
                                        if (!isFinishing() && !isDestroyed()) showUpdateCard(code, name, log, dl);
                                    }
                                });
                                return;
                            }
                            if (code == VERSION_CODE && o.optBoolean("_complete", false)) return;
                            // code < VERSION, or ==VERSION but sources timed out
                            // (stale cache may mask a new release): retry
                        } catch (Exception ignored) {}
                        try { Thread.sleep(350L); } catch (Exception ignored) {} // v7.3
                    }
                } finally { autoCheckRunning = false; }
            }
        }).start();
    }
    @Override protected void onResume() {
        super.onResume();
        // v8.2: a known newer version MUST pop on every open/resume,
        // even if the network check below fails or is slow.
        if (hasUpdateBadge()) {
            final android.content.SharedPreferences sp = getSharedPreferences("daoshuri", MODE_PRIVATE);
            final int code = sp.getInt("update_known_code", 0);
            final String name = sp.getString("update_known_name", "");
            final String log = sp.getString("update_known_log", "");
            final String dl = sp.getString("update_known_url", "");
            final Handler h = new Handler(Looper.getMainLooper());
            final int[] tries = {0};
            Runnable pop = new Runnable() {
                public void run() {
                    if (isFinishing() || isDestroyed()) return;
                    if (updateDialog != null && updateDialog.isShowing()) return;
                    if (!hasWindowFocus() && tries[0] < 10) {
                        tries[0]++; h.postDelayed(this, 300L); return;
                    }
                    showUpdateCard(code, name, log, dl);
                }
            };
            h.postDelayed(pop, 350L);
        }
        autoCheckUpdate(); // v6.8: immediate, no delay
    }
    private void checkUpdate() {
        // v8.2: already-known new version pops instantly, no network wait.
        if (hasUpdateBadge()) {
            android.content.SharedPreferences sp = getSharedPreferences("daoshuri", MODE_PRIVATE);
            showUpdateCard(sp.getInt("update_known_code", 0),
                    sp.getString("update_known_name", ""),
                    sp.getString("update_known_log", ""),
                    sp.getString("update_known_url", ""));
            return;
        }
        Toast.makeText(this, "正在检查更新…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject fetched = fetchLatestUpdate();
                    for (int i = 0; i < 3 && fetched.optInt("versionCode",0) <= VERSION_CODE
                            && !(fetched.optInt("versionCode",0) == VERSION_CODE && fetched.optBoolean("_complete", false)); i++) {
                        try { Thread.sleep(300L); } catch (Exception ignored) {} // v7.3
                        JSONObject again = fetchLatestUpdate();
                        if (again.optInt("versionCode",0) >= fetched.optInt("versionCode",0)) fetched = again;
                    }
                    final JSONObject o = fetched;
                    final int code = o.optInt("versionCode", 0);
                    final String name = o.optString("versionName", "");
                    final String log = o.optString("changelog", "");
                    final String dl = o.optString("download_url", "");
                    new Handler(Looper.getMainLooper()).post(new Runnable() {
                        public void run() {
                            if (code > VERSION_CODE) {
                                showUpdateCard(code, name, log, dl);
                            } else {
                                Toast.makeText(MainActivity.this, "已是最新版 v" + VERSION_NAME, Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                } catch (Exception e) {
                    showUpdateError();
                }
            }
        }).start();
    }
    private void showUpdateError() {
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            public void run() {
                new ThemedBuilder(MainActivity.this)
                        .setTitle("检查更新失败")
                        .setMessage("已自动重试 3 次，还是没连上更新服务器。\n请检查网络（换 Wi-Fi/流量）后，再点一次「检查更新」。\n当前版本 v" + VERSION_NAME)
                        .setPositiveButton("再试一次", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) { checkUpdate(); }
                        })
                        .setNegativeButton("知道了", null).show();
            }
        });
    }
    private void downloadAndInstall(final String dl) {
        Toast.makeText(this, "正在下载新版…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                try {
                    // v6.5: try download_url, then China mirrors of the same file
                    String[] dlCandidates = new String[] { dl,
                        "https://gh-proxy.com/https://raw.githubusercontent.com/jiangyuan23/-/main/dao-shu-ri.apk.b64",
                        "https://gh-proxy.org/https://raw.githubusercontent.com/jiangyuan23/-/main/dao-shu-ri.apk.b64",
                        "https://raw.githubusercontent.com/jiangyuan23/-/main/dao-shu-ri.apk.b64" };
                    String body = null; Exception dlErr = null;
                    for (String cand : dlCandidates) {
                        if (cand == null || cand.isEmpty()) continue;
                        try {
                            String u = cand + (cand.contains("?") ? "&" : "?") + "t=" + System.currentTimeMillis();
                            body = httpGet(u, 8000, 30000).trim();
                            if (body.length() > 1000) break;
                            body = null;
                        } catch (Exception e) { dlErr = e; body = null; }
                    }
                    if (body == null) throw dlErr == null ? new Exception("download failed") : dlErr;
                    if (!dl.contains(".b64")) throw new Exception("unsupported");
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
