package com.dongdong.daoshuri;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
public class SplashActivity extends Activity {
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        MainActivity.prefetchUpdate(); // v7.3: start update check at app open
        if (!getSharedPreferences("daoshuri", MODE_PRIVATE).getBoolean("show_splash", true)) {
            startActivity(new Intent(this, MainActivity.class)); finish(); return;
        }
        FrameLayout frame = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(219,234,254), Color.rgb(252,231,243), Color.rgb(255,237,213)});
        frame.setBackground(bg);
        String[] deco = {"🎂", "🎓", "💍", "✈️", "🎄", "🧧"};
        int[][] pos = {{60,140},{820,220},{120,1050},{780,980},{450,90},{880,620}};
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < deco.length; i++) {
            TextView t = new TextView(this);
            t.setText(deco[i]); t.setTextSize(34); t.setAlpha(0.28f);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = (int) (pos[i][0] / 3 * density);
            lp.topMargin = (int) (pos[i][1] / 3 * density);
            frame.addView(t, lp);
        }
        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        TextView icon = new TextView(this);
        icon.setText("📅"); icon.setTextSize(84); icon.setGravity(Gravity.CENTER);
        center.addView(icon);
        TextView title = new TextView(this);
        title.setText("倒数日"); title.setTextSize(44); title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.rgb(28,28,30)); title.setGravity(Gravity.CENTER);
        title.setPadding(0, (int)(14*density), 0, 0);
        center.addView(title);
        TextView slogan = new TextView(this);
        slogan.setText("不再忘记重要的日子"); slogan.setTextSize(17);
        slogan.setTextColor(Color.rgb(90,90,100)); slogan.setGravity(Gravity.CENTER);
        slogan.setPadding(0, (int)(10*density), 0, 0);
        center.addView(slogan);
        String[][] quotes = {
            {"海内存知己，天涯若比邻。", "—— 王勃《送杜少府之任蜀州》"},
            {"长风破浪会有时，直挂云帆济沧海。", "—— 李白《行路难》"},
            {"不积跬步，无以至千里。", "—— 《荀子·劝学》"},
            {"山重水复疑无路，柳暗花明又一村。", "—— 陆游《游山西村》"},
            {"欲穷千里目，更上一层楼。", "—— 王之涣《登鹳雀楼》"},
            {"The best time to start is now.", "—— English proverb"},
            {"Small steps every day.", "—— English proverb"},
            {"Stay hungry, stay foolish.", "—— Steve Jobs"},
            {"Whether you think you can or you can't, you're right.", "—— Henry Ford"},
            {"It always seems impossible until it's done.", "—— Nelson Mandela"},
            {"落霞与孤鹜齐飞，秋水共长天一色。", "—— 王勃《滕王阁序》"},
            {"纸上得来终觉浅，绝知此事要躬行。", "—— 陆游《冬夜读书示子聿》"},
            {"Believe you can and you're halfway there.", "—— Theodore Roosevelt"},
            {"Do what you can, with what you have, where you are.", "—— Theodore Roosevelt"},
        };
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int dayIdx = cal.get(java.util.Calendar.DAY_OF_YEAR) + cal.get(java.util.Calendar.YEAR) * 31;
        String[] q = quotes[Math.abs(dayIdx) % quotes.length];
        TextView quote = new TextView(this);
        quote.setText(q[0]); quote.setTextSize(16);
        quote.setTextColor(Color.rgb(70,70,85)); quote.setGravity(Gravity.CENTER);
        quote.setPadding((int)(36*density), (int)(42*density), (int)(36*density), 0);
        center.addView(quote);
        TextView from = new TextView(this);
        from.setText(q[1]); from.setTextSize(13);
        from.setTextColor(Color.rgb(140,140,155)); from.setGravity(Gravity.CENTER);
        from.setPadding(0, (int)(8*density), 0, 0);
        center.addView(from);
        frame.addView(center, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(frame);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            public void run() {
                startActivity(new Intent(SplashActivity.this, MainActivity.class));
                finish();
            }
        }, 150); // v7.3: shorter splash, popup sooner
    }
}
