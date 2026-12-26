
package com.dongdong.weather;
import android.app.Activity; import android.graphics.*; import android.graphics.drawable.GradientDrawable;
import android.os.*; import android.view.*; import android.widget.*;
import org.json.*; import java.io.*; import java.net.*; import java.util.*;
public class MainActivity extends Activity {
 EditText city; TextView main,sub; LinearLayout list; Handler h=new Handler(Looper.getMainLooper());
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 TextView tv(String s,int sp,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
 protected void onCreate(Bundle b){super.onCreate(b);
  ScrollView sv=new ScrollView(this); LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(18),dp(28),dp(18),dp(18)); root.setBackgroundColor(Color.rgb(227,242,253)); sv.addView(root);
  root.addView(tv("🌤️ 东东天气",28,Color.rgb(21,101,192),true));
  root.addView(tv("免费天气 · 数据来源 Open-Meteo",13,Color.GRAY,false));
  LinearLayout row=new LinearLayout(this);row.setPadding(0,dp(14),0,dp(10));
  city=new EditText(this);city.setHint("输入城市，如 北京/上海/广州");city.setText(getSharedPreferences("w",0).getString("city","北京"));
  city.setBackground(bg(Color.WHITE,12));city.setPadding(dp(14),dp(10),dp(14),dp(10));
  row.addView(city,new LinearLayout.LayoutParams(0,dp(52),1));
  Button go=new Button(this);go.setText("查询");go.setTextColor(Color.WHITE);go.setBackground(bg(Color.rgb(30,136,229),12));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(84),dp(52));lp.leftMargin=dp(10);row.addView(go,lp);root.addView(row);
  LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(18),dp(18),dp(18),dp(18));
  GradientDrawable gd=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(30,136,229),Color.rgb(0,172,193)});gd.setCornerRadius(dp(20));card.setBackground(gd);
  main=tv("加载中…",40,Color.WHITE,true);sub=tv("",15,Color.WHITE,false);card.addView(main);card.addView(sub);root.addView(card);
  root.addView(tv("未来7天",18,Color.rgb(21,101,192),true));
  list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);root.addView(list);
  go.setOnClickListener(v->query(city.getText().toString().trim()));
  setContentView(sv); query(city.getText().toString().trim());
 }
 String get(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(10000);
  BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));StringBuilder s=new StringBuilder();String l;while((l=r.readLine())!=null)s.append(l);return s.toString();}
 String desc(int code){if(code==0)return"☀️ 晴";if(code<=2)return"🌤️ 多云";if(code==3)return"☁️ 阴";if(code==45||code==48)return"🌫️ 雾";
  if(code>=51&&code<=57)return"🌦️ 毛毛雨";if(code>=61&&code<=67)return"🌧️ 雨";if(code>=71&&code<=77)return"🌨️ 雪";
  if(code>=80&&code<=82)return"🌧️ 阵雨";if(code>=95)return"⛈️ 雷阵雨";return"🌡️ 天气";}
 void query(final String name){ if(name.isEmpty())return; main.setText("查询中…");sub.setText("");
  new Thread(()->{try{
   JSONObject g=new JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=zh&name="+URLEncoder.encode(name,"UTF-8")));
   JSONArray rs=g.optJSONArray("results"); if(rs==null||rs.length()==0)throw new Exception("找不到这个城市，换个名字试试");
   JSONObject p=rs.getJSONObject(0); double lat=p.getDouble("latitude"),lon=p.getDouble("longitude");
   String place=p.optString("name",name)+" "+p.optString("admin1","")+" "+p.optString("country","");
   JSONObject f=new JSONObject(get("https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+
    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m"+
    "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=7"));
   JSONObject cur=f.getJSONObject("current"); JSONObject d=f.getJSONObject("daily");
   final String m=Math.round(cur.getDouble("temperature_2m"))+"°  "+desc(cur.getInt("weather_code"));
   final String s=place+"\n体感 "+Math.round(cur.getDouble("apparent_temperature"))+"° · 湿度 "+cur.getInt("relative_humidity_2m")+"% · 风速 "+cur.getDouble("wind_speed_10m")+" km/h";
   final List<String> rows=new ArrayList<>();
   JSONArray dt=d.getJSONArray("time"),dc=d.getJSONArray("weather_code"),mx=d.getJSONArray("temperature_2m_max"),mn=d.getJSONArray("temperature_2m_min"),pp=d.getJSONArray("precipitation_probability_max");
   for(int i=0;i<dt.length();i++)rows.add(dt.getString(i).substring(5)+"   "+desc(dc.getInt(i))+"   "+Math.round(mn.getDouble(i))+"° ~ "+Math.round(mx.getDouble(i))+"°   降雨概率 "+(pp.isNull(i)?0:pp.getInt(i))+"%");
   getSharedPreferences("w",0).edit().putString("city",name).apply();
   h.post(()->{main.setText(m);sub.setText(s);list.removeAllViews();
    for(String r:rows){TextView t=tv(r,16,Color.rgb(55,71,79),false);t.setBackground(bg(Color.WHITE,14));t.setPadding(dp(14),dp(13),dp(14),dp(13));
     LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,-2);q.topMargin=dp(8);list.addView(t,q);}});
  }catch(Exception e){final String msg=e.getMessage();h.post(()->{main.setText("查询失败");sub.setText(msg==null?"检查网络后重试":msg);});}}).start();
 }
}
