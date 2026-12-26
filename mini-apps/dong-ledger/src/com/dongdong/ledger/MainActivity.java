
package com.dongdong.ledger;
import android.app.*; import android.content.*; import android.graphics.*; import android.graphics.drawable.GradientDrawable;
import android.os.Bundle; import android.view.*; import android.widget.*;
import org.json.*; import java.text.SimpleDateFormat; import java.util.*;
public class MainActivity extends Activity {
 EditText amt,note; Spinner cat; TextView total; LinearLayout list; boolean income=false; Button typeBtn;
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 TextView tv(String s,int sp,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
 JSONArray data(){try{return new JSONArray(getSharedPreferences("l",0).getString("d","[]"));}catch(Exception e){return new JSONArray();}}
 void save(JSONArray a){getSharedPreferences("l",0).edit().putString("d",a.toString()).apply();}
 protected void onCreate(Bundle b){super.onCreate(b);
  ScrollView sv=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(18),dp(28),dp(18),dp(18));root.setBackgroundColor(Color.rgb(255,248,225));sv.addView(root);
  root.addView(tv("💰 东东记账",28,Color.rgb(230,126,34),true));
  total=tv("",17,Color.rgb(93,64,55),true);total.setPadding(0,dp(8),0,dp(12));root.addView(total);
  LinearLayout row=new LinearLayout(this);
  typeBtn=new Button(this);typeBtn.setText("支出");typeBtn.setTextColor(Color.WHITE);typeBtn.setBackground(bg(Color.rgb(239,83,80),12));
  typeBtn.setOnClickListener(v->{income=!income;typeBtn.setText(income?"收入":"支出");typeBtn.setBackground(bg(income?Color.rgb(102,187,106):Color.rgb(239,83,80),12));});
  row.addView(typeBtn,new LinearLayout.LayoutParams(dp(90),dp(52)));
  amt=new EditText(this);amt.setHint("金额");amt.setInputType(8194);amt.setBackground(bg(Color.WHITE,12));amt.setPadding(dp(12),0,dp(12),0);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(52),1);lp.leftMargin=dp(8);row.addView(amt,lp);root.addView(row);
  cat=new Spinner(this);cat.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
   new String[]{"餐饮","交通","购物","娱乐","学习","住房","工资","其他"}));
  cat.setBackground(bg(Color.WHITE,12));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(52));cp.topMargin=dp(8);root.addView(cat,cp);
  note=new EditText(this);note.setHint("备注（可不填）");note.setBackground(bg(Color.WHITE,12));note.setPadding(dp(12),dp(10),dp(12),dp(10));
  LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,dp(52));np.topMargin=dp(8);root.addView(note,np);
  Button add=new Button(this);add.setText("记一笔");add.setTextColor(Color.WHITE);add.setTextSize(17);add.setBackground(bg(Color.rgb(255,143,0),14));
  LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(54));ap.topMargin=dp(10);root.addView(add,ap);
  add.setOnClickListener(v->{try{double m=Double.parseDouble(amt.getText().toString());if(m<=0)throw new Exception();
   JSONObject o=new JSONObject();o.put("m",income?m:-m);o.put("c",cat.getSelectedItem().toString());o.put("n",note.getText().toString());
   o.put("t",System.currentTimeMillis());JSONArray a=data();JSONArray n=new JSONArray();n.put(o);for(int i=0;i<a.length();i++)n.put(a.get(i));save(n);
   amt.setText("");note.setText("");render();}catch(Exception e){Toast.makeText(this,"请输入正确金额",Toast.LENGTH_SHORT).show();}});
  root.addView(tv("长按一条可删除",12,Color.GRAY,false));
  list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);root.addView(list);
  setContentView(sv);render();
 }
 void render(){list.removeAllViews();JSONArray a=data();double in=0,out=0,monIn=0,monOut=0;
  Calendar c=Calendar.getInstance();int ym=c.get(Calendar.YEAR)*100+c.get(Calendar.MONTH);
  SimpleDateFormat f=new SimpleDateFormat("MM-dd HH:mm",Locale.CHINA);
  for(int i=0;i<a.length();i++){try{JSONObject o=a.getJSONObject(i);double m=o.getDouble("m");
   Calendar oc=Calendar.getInstance();oc.setTimeInMillis(o.getLong("t"));boolean same=oc.get(Calendar.YEAR)*100+oc.get(Calendar.MONTH)==ym;
   if(m>0){in+=m;if(same)monIn+=m;}else{out-=m;if(same)monOut-=m;}
   final int idx=i;
   TextView t=tv((m>0?"＋":"－")+"¥"+String.format(Locale.CHINA,"%.2f",Math.abs(m))+"  "+o.getString("c")+
    (o.optString("n").isEmpty()?"":" · "+o.optString("n"))+"\n"+f.format(new Date(o.getLong("t"))),16,m>0?Color.rgb(46,125,50):Color.rgb(198,40,40),false);
   t.setBackground(bg(Color.WHITE,14));t.setPadding(dp(14),dp(12),dp(14),dp(12));
   t.setOnLongClickListener(v->{new AlertDialog.Builder(this).setTitle("删除这条？").setPositiveButton("删除",(d,w)->{
     JSONArray n=new JSONArray();JSONArray cur=data();for(int j=0;j<cur.length();j++)if(j!=idx)try{n.put(cur.get(j));}catch(Exception e){}
     save(n);render();}).setNegativeButton("取消",null).show();return true;});
   LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,-2);q.topMargin=dp(8);list.addView(t,q);
  }catch(Exception e){}}
  total.setText("本月 收入 ¥"+String.format(Locale.CHINA,"%.2f",monIn)+" · 支出 ¥"+String.format(Locale.CHINA,"%.2f",monOut)+
   " · 结余 ¥"+String.format(Locale.CHINA,"%.2f",monIn-monOut)+"\n全部 收入 ¥"+String.format(Locale.CHINA,"%.2f",in)+" · 支出 ¥"+String.format(Locale.CHINA,"%.2f",out));
  if(a.length()==0)list.addView(tv("还没有记录，记第一笔吧",15,Color.GRAY,false));
 }
}
