
package com.dongdong.calculator;
import android.app.Activity; import android.graphics.*; import android.graphics.drawable.GradientDrawable;
import android.os.Bundle; import android.view.*; import android.widget.*;
import java.util.*;
public class MainActivity extends Activity {
 TextView disp,hist; String expr=""; boolean justEq=false;
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
 protected void onCreate(Bundle b){super.onCreate(b);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(16),dp(26),dp(16),dp(16));root.setBackgroundColor(Color.rgb(38,50,56));
  TextView title=new TextView(this);title.setText("🧮 东东计算器");title.setTextSize(24);title.setTextColor(Color.WHITE);title.setTypeface(Typeface.DEFAULT_BOLD);root.addView(title);
  hist=new TextView(this);hist.setTextColor(Color.rgb(176,190,197));hist.setTextSize(14);hist.setPadding(0,dp(10),0,0);
  hist.setText(getSharedPreferences("c",0).getString("h",""));root.addView(hist);
  disp=new TextView(this);disp.setText("0");disp.setTextSize(44);disp.setTextColor(Color.WHITE);disp.setTypeface(Typeface.DEFAULT_BOLD);
  disp.setGravity(Gravity.END);disp.setPadding(dp(10),dp(18),dp(10),dp(18));root.addView(disp);
  String[][] keys={{"C","⌫","%","÷"},{"7","8","9","×"},{"4","5","6","-"},{"1","2","3","+"},{"±","0",".","="}};
  for(String[] row:keys){LinearLayout r=new LinearLayout(this);
   for(final String k:row){Button btn=new Button(this);btn.setText(k);btn.setTextSize(24);btn.setAllCaps(false);
    boolean op="÷×-+=".contains(k),fn="C⌫%±".contains(k);
    btn.setTextColor(Color.WHITE);btn.setBackground(bg(k.equals("=")?Color.rgb(255,143,0):op?Color.rgb(84,110,122):fn?Color.rgb(120,144,156):Color.rgb(55,71,79),18));
    LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,dp(72),1);q.setMargins(dp(4),dp(4),dp(4),dp(4));r.addView(btn,q);
    btn.setOnClickListener(v->press(k));}
   root.addView(r);}
  setContentView(root);
 }
 void press(String k){
  if(k.equals("C")){expr="";}
  else if(k.equals("⌫")){if(expr.length()>0)expr=expr.substring(0,expr.length()-1);}
  else if(k.equals("±")){if(expr.startsWith("-"))expr=expr.substring(1);else if(!expr.isEmpty())expr="-"+expr;}
  else if(k.equals("=")){try{double v=eval(expr.replace("×","*").replace("÷","/"));
     String out=fmt(v);String line=expr+" = "+out;
     String old=getSharedPreferences("c",0).getString("h","");String[] ls=old.split("\n");
     StringBuilder sb=new StringBuilder(line);int n=0;for(String l:ls){if(l.isEmpty())continue;if(++n>4)break;sb.append("\n").append(l);}
     getSharedPreferences("c",0).edit().putString("h",sb.toString()).apply();hist.setText(sb.toString());
     expr=out;justEq=true;}catch(Exception e){disp.setText("出错");expr="";return;}}
  else{if(justEq&&"0123456789.".contains(k))expr="";justEq=false;expr+=k;}
  disp.setText(expr.isEmpty()?"0":expr);
 }
 String fmt(double v){if(v==Math.floor(v)&&Math.abs(v)<1e15)return String.valueOf((long)v);
  String s=String.format(Locale.US,"%.10f",v);s=s.replaceAll("0+$","").replaceAll("\\.$","");return s;}
 // recursive descent: + - * / % parentheses-free
 int pos; String s;
 double eval(String str){s=str;pos=0;double v=parseExpr();if(pos<s.length())throw new RuntimeException();return v;}
 double parseExpr(){double v=parseTerm();while(pos<s.length()&&(s.charAt(pos)=='+'||s.charAt(pos)=='-')){char op=s.charAt(pos++);double r=parseTerm();v=op=='+'?v+r:v-r;}return v;}
 double parseTerm(){double v=parseFactor();while(pos<s.length()&&(s.charAt(pos)=='*'||s.charAt(pos)=='/'||s.charAt(pos)=='%')){char op=s.charAt(pos++);double r=parseFactor();v=op=='*'?v*r:op=='/'?v/r:v%r;}return v;}
 double parseFactor(){if(pos<s.length()&&s.charAt(pos)=='-'){pos++;return -parseFactor();}
  if(pos<s.length()&&s.charAt(pos)=='+'){pos++;return parseFactor();}
  int st=pos;while(pos<s.length()&&(Character.isDigit(s.charAt(pos))||s.charAt(pos)=='.'))pos++;
  if(st==pos)throw new RuntimeException();return Double.parseDouble(s.substring(st,pos));}
}
