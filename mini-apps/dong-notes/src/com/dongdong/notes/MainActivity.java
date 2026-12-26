
package com.dongdong.notes;
import android.app.*; import android.graphics.*; import android.graphics.drawable.GradientDrawable;
import android.os.Bundle; import android.view.*; import android.widget.*;
import org.json.*; import java.text.SimpleDateFormat; import java.util.*;
public class MainActivity extends Activity {
 EditText title,body,search; LinearLayout list; int editIdx=-1;
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 TextView tv(String s,int sp,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
 JSONArray data(){try{return new JSONArray(getSharedPreferences("n",0).getString("d","[]"));}catch(Exception e){return new JSONArray();}}
 void save(JSONArray a){getSharedPreferences("n",0).edit().putString("d",a.toString()).apply();}
 EditText field(String hint,int h){EditText e=new EditText(this);e.setHint(hint);e.setBackground(bg(Color.WHITE,12));e.setPadding(dp(12),dp(10),dp(12),dp(10));
  LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,h);q.topMargin=dp(8);e.setLayoutParams(q);return e;}
 protected void onCreate(Bundle b){super.onCreate(b);
  ScrollView sv=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(18),dp(28),dp(18),dp(18));root.setBackgroundColor(Color.rgb(243,229,245));sv.addView(root);
  root.addView(tv("📝 东东笔记",28,Color.rgb(106,27,154),true));
  title=field("标题",dp(52));root.addView(title);
  body=field("写点什么…",dp(110));body.setGravity(Gravity.TOP);root.addView(body);
  LinearLayout row=new LinearLayout(this);
  Button saveBtn=new Button(this);saveBtn.setText("保存笔记");saveBtn.setTextColor(Color.WHITE);saveBtn.setBackground(bg(Color.rgb(142,36,170),14));
  Button clear=new Button(this);clear.setText("新建");clear.setBackground(bg(Color.WHITE,14));
  LinearLayout.LayoutParams q1=new LinearLayout.LayoutParams(0,dp(52),2);q1.topMargin=dp(10);row.addView(saveBtn,q1);
  LinearLayout.LayoutParams q2=new LinearLayout.LayoutParams(0,dp(52),1);q2.topMargin=dp(10);q2.leftMargin=dp(8);row.addView(clear,q2);root.addView(row);
  saveBtn.setOnClickListener(v->{String t=title.getText().toString().trim(),bd=body.getText().toString().trim();
   if(t.isEmpty()&&bd.isEmpty()){Toast.makeText(this,"先写点内容",Toast.LENGTH_SHORT).show();return;}
   try{JSONObject o=new JSONObject();o.put("t",t.isEmpty()?"无标题":t);o.put("b",bd);o.put("time",System.currentTimeMillis());
    JSONArray a=data();JSONArray n=new JSONArray();
    if(editIdx>=0){for(int i=0;i<a.length();i++)n.put(i==editIdx?o:a.get(i));}
    else{n.put(o);for(int i=0;i<a.length();i++)n.put(a.get(i));}
    save(n);editIdx=-1;title.setText("");body.setText("");render();
    Toast.makeText(this,"已保存",Toast.LENGTH_SHORT).show();}catch(Exception e){}});
  clear.setOnClickListener(v->{editIdx=-1;title.setText("");body.setText("");});
  search=field("搜索笔记",dp(50));root.addView(search);
  Button sb=new Button(this);sb.setText("搜索");sb.setBackground(bg(Color.WHITE,12));
  LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(46));sp.topMargin=dp(8);root.addView(sb,sp);
  sb.setOnClickListener(v->render());
  root.addView(tv("点一条编辑 · 长按删除",12,Color.GRAY,false));
  list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);root.addView(list);
  setContentView(sv);render();
 }
 void render(){list.removeAllViews();JSONArray a=data();String kw=search.getText().toString().trim();
  SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.CHINA);int shown=0;
  for(int i=0;i<a.length();i++){try{JSONObject o=a.getJSONObject(i);
   if(!kw.isEmpty()&&!(o.getString("t")+o.getString("b")).contains(kw))continue;shown++;
   final int idx=i;String bd=o.getString("b");if(bd.length()>80)bd=bd.substring(0,80)+"…";
   TextView t=tv(o.getString("t")+"\n"+bd+"\n"+f.format(new Date(o.getLong("time"))),16,Color.rgb(74,20,140),false);
   t.setBackground(bg(Color.WHITE,14));t.setPadding(dp(14),dp(12),dp(14),dp(12));
   t.setOnClickListener(v->{try{JSONObject oo=data().getJSONObject(idx);editIdx=idx;title.setText(oo.getString("t"));body.setText(oo.getString("b"));
     Toast.makeText(this,"已载入，改完点保存",Toast.LENGTH_SHORT).show();}catch(Exception e){}});
   t.setOnLongClickListener(v->{new AlertDialog.Builder(this).setTitle("删除这条笔记？").setPositiveButton("删除",(d,w)->{
     JSONArray n=new JSONArray();JSONArray cur=data();for(int j=0;j<cur.length();j++)if(j!=idx)try{n.put(cur.get(j));}catch(Exception e){}
     save(n);editIdx=-1;render();}).setNegativeButton("取消",null).show();return true;});
   LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,-2);q.topMargin=dp(8);list.addView(t,q);
  }catch(Exception e){}}
  if(shown==0)list.addView(tv("没有笔记",15,Color.GRAY,false));
 }
}
