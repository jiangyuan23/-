package com.dongdong.habit;
import android.app.*;import android.content.*;import android.graphics.*;
import android.graphics.drawable.GradientDrawable;import android.os.*;
import android.view.*;import android.widget.*;
import org.json.*;import java.text.SimpleDateFormat;import java.util.*;
public class MainActivity extends Activity{
  static class Habit{String name;TreeSet<String> days=new TreeSet<String>();}
  final ArrayList<Habit> habits=new ArrayList<Habit>();LinearLayout listBox;TextView head;
  int dp(int v){return(int)(v*getResources().getDisplayMetrics().density+0.5f);}
  TextView tv(String s,int sp,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
  Button btn(String s,boolean pri,View.OnClickListener l){Button b=new Button(this);b.setText(s);b.setAllCaps(false);
    GradientDrawable d=new GradientDrawable();d.setColor(pri?Color.rgb(33,150,243):Color.WHITE);d.setCornerRadius(dp(12));
    d.setStroke(1,Color.rgb(187,222,251));b.setBackground(d);b.setTextColor(pri?Color.WHITE:Color.rgb(21,101,192));
    b.setTypeface(Typeface.DEFAULT_BOLD);b.setMinHeight(dp(52));b.setOnClickListener(l);return b;}
  LinearLayout.LayoutParams match(int mb){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(mb);return lp;}
  String dayStr(Calendar c){return new SimpleDateFormat("yyyy-MM-dd",Locale.CHINA).format(c.getTime());}
  String today(){return dayStr(Calendar.getInstance());}
  protected void onCreate(Bundle s){super.onCreate(s);load();
    if(habits.isEmpty()&&!getSharedPreferences("habit",MODE_PRIVATE).getBoolean("seeded",false)){
      String[] seed={"早睡","运动30分钟","背单词","喝够水"};
      for(String n:seed){Habit h=new Habit();h.name=n;habits.add(h);}
      getSharedPreferences("habit",MODE_PRIVATE).edit().putBoolean("seeded",true).apply();save();}
    LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(dp(18),dp(20),dp(18),dp(20));root.setBackgroundColor(Color.rgb(245,249,255));
    root.addView(tv("✅ 习惯打卡",30,Color.rgb(21,101,192),true));
    head=tv("",14,Color.GRAY,false);head.setPadding(0,dp(4),0,dp(14));root.addView(head);
    Button add=btn("＋ 新增习惯",true,v->addHabit());add.setLayoutParams(match(12));root.addView(add);
    ScrollView sv=new ScrollView(this);listBox=new LinearLayout(this);listBox.setOrientation(LinearLayout.VERTICAL);
    sv.addView(listBox);root.addView(sv,new LinearLayout.LayoutParams(-1,0,1f));
    TextView tip=tv("点圆圈打卡/取消，长按习惯可删除。数据只存本机。",12,Color.rgb(170,170,170),false);
    tip.setGravity(Gravity.CENTER);tip.setPadding(0,dp(10),0,0);root.addView(tip);
    setContentView(root);render();}
  int streak(Habit h){int n=0;Calendar c=Calendar.getInstance();
    if(!h.days.contains(dayStr(c)))c.add(Calendar.DAY_OF_MONTH,-1);
    while(h.days.contains(dayStr(c))){n++;c.add(Calendar.DAY_OF_MONTH,-1);}return n;}
  void render(){listBox.removeAllViews();int done=0;
    for(Habit h:habits)if(h.days.contains(today()))done++;
    head.setText(new SimpleDateFormat("M月d日 EEEE",Locale.CHINA).format(new Date())
      +" · 今日已打卡 "+done+" / "+habits.size());
    if(habits.isEmpty()){TextView e=tv("🌱 还没有习惯，点上面新增",15,Color.GRAY,false);
      e.setGravity(Gravity.CENTER);e.setPadding(0,dp(30),0,0);listBox.addView(e);return;}
    for(final Habit h:habits){boolean checked=h.days.contains(today());
      LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);
      GradientDrawable d=new GradientDrawable();d.setColor(checked?Color.rgb(227,242,253):Color.WHITE);d.setCornerRadius(dp(14));
      r.setBackground(d);r.setPadding(dp(16),dp(16),dp(16),dp(16));r.setLayoutParams(match(10));
      TextView circle=tv(checked?"✓":"○",24,checked?Color.WHITE:Color.rgb(33,150,243),true);
      circle.setGravity(Gravity.CENTER);
      GradientDrawable cd=new GradientDrawable();cd.setShape(GradientDrawable.OVAL);
      cd.setColor(checked?Color.rgb(33,150,243):Color.WHITE);cd.setStroke(dp(2),Color.rgb(33,150,243));
      circle.setBackground(cd);circle.setLayoutParams(new LinearLayout.LayoutParams(dp(52),dp(52)));
      circle.setOnClickListener(v->{if(h.days.contains(today()))h.days.remove(today());else h.days.add(today());save();render();});
      r.addView(circle);
      LinearLayout mid=new LinearLayout(this);mid.setOrientation(LinearLayout.VERTICAL);
      mid.setPadding(dp(14),0,0,0);mid.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
      mid.addView(tv(h.name,18,Color.rgb(51,51,51),true));
      mid.addView(tv("连续 "+streak(h)+" 天 · 累计 "+h.days.size()+" 天",13,Color.GRAY,false));
      r.addView(mid);
      // last 7 days dots
      StringBuilder dots=new StringBuilder();
      Calendar c=Calendar.getInstance();c.add(Calendar.DAY_OF_MONTH,-6);
      for(int i=0;i<7;i++){dots.append(h.days.contains(dayStr(c))?"●":"○");c.add(Calendar.DAY_OF_MONTH,1);}
      r.addView(tv(dots.toString(),13,Color.rgb(33,150,243),false));
      r.setOnLongClickListener(v->{new AlertDialog.Builder(this).setTitle("删除习惯")
        .setMessage("删除「"+h.name+"」和它的打卡记录？")
        .setPositiveButton("删除",(di,w)->{habits.remove(h);save();render();})
        .setNegativeButton("取消",null).show();return true;});
      listBox.addView(r);}}
  void addHabit(){final EditText in=new EditText(this);in.setHint("例如：跑步、读书、早起");
    new AlertDialog.Builder(this).setTitle("新增习惯").setView(in)
      .setPositiveButton("添加",(d,w)->{String n=in.getText().toString().trim();if(n.isEmpty())return;
        Habit h=new Habit();h.name=n;habits.add(h);save();render();})
      .setNegativeButton("取消",null).show();}
  void save(){try{JSONArray a=new JSONArray();for(Habit h:habits){JSONObject o=new JSONObject();
    o.put("n",h.name);JSONArray ds=new JSONArray();for(String d:h.days)ds.put(d);o.put("d",ds);a.put(o);}
    getSharedPreferences("habit",MODE_PRIVATE).edit().putString("habits",a.toString()).apply();}catch(Exception e){}}
  void load(){try{JSONArray a=new JSONArray(getSharedPreferences("habit",MODE_PRIVATE).getString("habits","[]"));
    for(int i=0;i<a.length();i++){Habit h=new Habit();h.name=a.getJSONObject(i).optString("n");
      JSONArray ds=a.getJSONObject(i).optJSONArray("d");
      if(ds!=null)for(int j=0;j<ds.length();j++)h.days.add(ds.optString(j));habits.add(h);}}catch(Exception e){}}
}
