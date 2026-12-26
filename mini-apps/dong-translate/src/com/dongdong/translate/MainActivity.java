
package com.dongdong.translate;
import android.app.Activity; import android.graphics.*; import android.graphics.drawable.GradientDrawable;
import android.os.*; import android.view.*; import android.widget.*;
import org.json.*; import java.io.*; import java.net.*; import java.util.*;
public class MainActivity extends Activity {
 EditText input; TextView result,hist; boolean zhToEn=false; Button dir; Handler h=new Handler(Looper.getMainLooper());
 static final String[][] DICT={{"你好","hello"},{"谢谢","thank you"},{"再见","goodbye"},{"早上好","good morning"},{"晚安","good night"},
 {"朋友","friend"},{"爱","love"},{"学习","study"},{"工作","work"},{"学校","school"},{"老师","teacher"},{"学生","student"},
 {"书","book"},{"水","water"},{"食物","food"},{"家","home"},{"时间","time"},{"今天","today"},{"明天","tomorrow"},{"昨天","yesterday"},
 {"快乐","happy"},{"漂亮","beautiful"},{"中国","China"},{"音乐","music"},{"电影","movie"},{"天气","weather"},{"钱","money"},
 {"手机","phone"},{"电脑","computer"},{"猫","cat"},{"狗","dog"},{"苹果","apple"},{"是","yes"},{"不是","no"},{"请","please"},
 {"对不起","sorry"},{"没关系","it is okay"},{"我爱你","I love you"},{"生日快乐","happy birthday"},{"恭喜","congratulations"},
 {"hello","你好"},{"thank you","谢谢"},{"goodbye","再见"},{"friend","朋友"},{"love","爱"},{"study","学习"},{"work","工作"},
 {"school","学校"},{"teacher","老师"},{"student","学生"},{"book","书"},{"water","水"},{"food","食物"},{"home","家"},
 {"time","时间"},{"today","今天"},{"tomorrow","明天"},{"happy","快乐"},{"beautiful","漂亮"},{"music","音乐"},{"movie","电影"},
 {"weather","天气"},{"money","钱"},{"phone","手机"},{"computer","电脑"},{"cat","猫"},{"dog","狗"},{"apple","苹果"},{"please","请"},{"sorry","对不起"}};
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 TextView tv(String s,int sp,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
 protected void onCreate(Bundle b){super.onCreate(b);
  ScrollView sv=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(18),dp(28),dp(18),dp(18));root.setBackgroundColor(Color.rgb(224,242,241));sv.addView(root);
  root.addView(tv("🌐 东东翻译",28,Color.rgb(0,105,92),true));
  root.addView(tv("中英互译 · 在线免费接口 + 离线常用词典兜底",13,Color.GRAY,false));
  dir=new Button(this);dir.setText("英文 → 中文（点我切换）");dir.setBackground(bg(Color.WHITE,12));
  LinearLayout.LayoutParams dp1=new LinearLayout.LayoutParams(-1,dp(50));dp1.topMargin=dp(12);root.addView(dir,dp1);
  dir.setOnClickListener(v->{zhToEn=!zhToEn;dir.setText(zhToEn?"中文 → 英文（点我切换）":"英文 → 中文（点我切换）");});
  input=new EditText(this);input.setHint("输入要翻译的文字");input.setGravity(Gravity.TOP);
  input.setBackground(bg(Color.WHITE,14));input.setPadding(dp(14),dp(12),dp(14),dp(12));
  LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(110));ip.topMargin=dp(10);root.addView(input,ip);
  Button go=new Button(this);go.setText("翻译");go.setTextColor(Color.WHITE);go.setTextSize(17);go.setBackground(bg(Color.rgb(0,150,136),14));
  LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,dp(54));gp.topMargin=dp(10);root.addView(go,gp);
  result=tv("译文会显示在这里",19,Color.rgb(0,77,64),false);result.setBackground(bg(Color.WHITE,14));result.setPadding(dp(14),dp(14),dp(14),dp(14));
  LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=dp(10);root.addView(result,rp);
  hist=tv("",14,Color.GRAY,false);hist.setPadding(0,dp(14),0,0);root.addView(hist);showHist();
  go.setOnClickListener(v->translate(input.getText().toString().trim()));
  setContentView(sv);
 }
 void showHist(){hist.setText("最近翻译\n"+getSharedPreferences("t",0).getString("h","（暂无）"));}
 void addHist(String s){String old=getSharedPreferences("t",0).getString("h","");String[] lines=old.split("\n");
  StringBuilder sb=new StringBuilder(s);int n=0;for(String l:lines){if(l.isEmpty()||l.equals("（暂无）"))continue;if(++n>7)break;sb.append("\n").append(l);}
  getSharedPreferences("t",0).edit().putString("h",sb.toString()).apply();showHist();}
 String offline(String q){for(String[] p:DICT)if(p[0].equalsIgnoreCase(q))return p[1];return null;}
 void translate(final String q){if(q.isEmpty())return;
  String off=offline(q); if(off!=null){result.setText(off+"  （离线词典）");addHist(q+" → "+off);return;}
  result.setText("翻译中…");
  new Thread(()->{try{
   String pair=zhToEn?"zh-CN|en":"en|zh-CN";
   String u="https://api.mymemory.translated.net/get?q="+URLEncoder.encode(q,"UTF-8")+"&langpair="+URLEncoder.encode(pair,"UTF-8");
   HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(12000);c.setReadTimeout(12000);
   BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));StringBuilder s=new StringBuilder();String l;
   while((l=r.readLine())!=null)s.append(l);
   String out=new JSONObject(s.toString()).getJSONObject("responseData").getString("translatedText");
   if(out.contains("MYMEMORY WARNING"))out="免费接口今日额度用完了，明天再试；常用词可离线翻译。";
   final String fo=out;h.post(()->{result.setText(fo);if(!fo.startsWith("免费"))addHist(q+" → "+fo);});
  }catch(Exception e){h.post(()->result.setText("翻译失败，检查网络后重试"));}}).start();
 }
}
