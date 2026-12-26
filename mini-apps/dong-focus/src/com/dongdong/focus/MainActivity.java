package com.dongdong.focus;
import android.app.Activity;import android.content.*;import android.graphics.*;
import android.graphics.drawable.GradientDrawable;import android.media.*;import android.os.*;
import android.view.*;import android.widget.*;import java.util.*;
public class MainActivity extends Activity{
  TextView big,state,stat;ProgressBar bar;Button startBtn;
  CountDownTimer timer;long totalMs=25*60*1000,leftMs=totalMs;boolean running=false,focusMode=true;
  int dp(int v){return(int)(v*getResources().getDisplayMetrics().density+0.5f);}
  TextView tv(String s,int sp,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
  Button btn(String s,boolean pri,View.OnClickListener l){Button b=new Button(this);b.setText(s);b.setAllCaps(false);
    GradientDrawable d=new GradientDrawable();d.setColor(pri?Color.rgb(244,67,54):Color.WHITE);d.setCornerRadius(dp(12));
    d.setStroke(1,Color.rgb(255,205,210));b.setBackground(d);b.setTextColor(pri?Color.WHITE:Color.rgb(198,40,40));
    b.setTypeface(Typeface.DEFAULT_BOLD);b.setMinHeight(dp(52));b.setOnClickListener(l);return b;}
  LinearLayout.LayoutParams match(int mb){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(mb);return lp;}
  LinearLayout.LayoutParams weight(){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);lp.setMargins(dp(3),0,dp(3),0);return lp;}
  SharedPreferences sp(){return getSharedPreferences("focus",MODE_PRIVATE);}
  protected void onCreate(Bundle s){super.onCreate(s);
    LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
    root.setGravity(Gravity.CENTER_HORIZONTAL);
    root.setPadding(dp(20),dp(24),dp(20),dp(24));root.setBackgroundColor(Color.rgb(255,248,248));
    root.addView(tv("🍅 番茄专注",30,Color.rgb(198,40,40),true));
    TextView sub=tv("专注25分钟，休息5分钟",13,Color.GRAY,false);sub.setPadding(0,dp(4),0,dp(10));root.addView(sub);
    state=tv("准备专注",18,Color.rgb(198,40,40),true);root.addView(state);
    big=tv("25:00",84,Color.rgb(51,51,51),true);big.setPadding(0,dp(10),0,dp(10));root.addView(big);
    bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgress(1000);
    bar.setLayoutParams(match(18));root.addView(bar);
    LinearLayout presets=new LinearLayout(this);presets.setOrientation(LinearLayout.HORIZONTAL);
    int[][] ps={{15,1},{25,1},{45,1},{5,0}};
    String[] pl={"专注15分","专注25分","专注45分","休息5分"};
    for(int i=0;i<ps.length;i++){final int m=ps[i][0];final boolean f=ps[i][1]==1;
      Button b=btn(pl[i],false,v->setMode(m,f));b.setLayoutParams(weight());presets.addView(b);}
    presets.setLayoutParams(match(12));root.addView(presets);
    LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
    startBtn=btn("▶ 开始专注",true,v->toggle());startBtn.setLayoutParams(weight());row.addView(startBtn);
    Button reset=btn("↺ 重置",false,v->{stopTimer();leftMs=totalMs;refresh();startBtn.setText(focusMode?"▶ 开始专注":"▶ 开始休息");});
    reset.setLayoutParams(weight());row.addView(reset);
    row.setLayoutParams(match(18));root.addView(row);
    stat=tv("",15,Color.rgb(120,120,120),false);stat.setGravity(Gravity.CENTER);root.addView(stat);
    TextView tip=tv("计时结束会响铃+震动。切到后台计时可能被系统暂停，建议专注时别杀后台。",12,Color.rgb(170,170,170),false);
    tip.setGravity(Gravity.CENTER);tip.setPadding(dp(10),dp(16),dp(10),0);root.addView(tip);
    setContentView(root);refresh();}
  void setMode(int min,boolean focus){stopTimer();focusMode=focus;totalMs=min*60L*1000;leftMs=totalMs;
    state.setText(focus?"准备专注":"准备休息");startBtn.setText(focus?"▶ 开始专注":"▶ 开始休息");refresh();}
  void toggle(){if(running){stopTimer();startBtn.setText("▶ 继续");state.setText("已暂停");return;}
    running=true;state.setText(focusMode?"专注中，别玩手机":"休息中，活动一下");startBtn.setText("⏸ 暂停");
    timer=new CountDownTimer(leftMs,200){
      public void onTick(long ms){leftMs=ms;refresh();}
      public void onFinish(){leftMs=0;running=false;refresh();alarm();
        if(focusMode){int n=sp().getInt("done",0)+1;int mins=sp().getInt("minutes",0)+(int)(totalMs/60000);
          sp().edit().putInt("done",n).putInt("minutes",mins).apply();
          state.setText("🎉 专注完成！休息5分钟吧");setModeLater(5,false);}
        else{state.setText("休息结束，开始下一轮");setModeLater(25,true);}
        refresh();}}.start();}
  void setModeLater(int min,boolean focus){focusMode=focus;totalMs=min*60L*1000;leftMs=totalMs;
    startBtn.setText(focus?"▶ 开始专注":"▶ 开始休息");}
  void stopTimer(){if(timer!=null)timer.cancel();running=false;}
  void refresh(){long sec=(leftMs+999)/1000;
    big.setText(String.format(Locale.US,"%02d:%02d",sec/60,sec%60));
    bar.setProgress(totalMs>0?(int)(leftMs*1000/totalMs):0);
    stat.setText("累计完成 "+sp().getInt("done",0)+" 个番茄 · 专注 "+sp().getInt("minutes",0)+" 分钟");}
  void alarm(){try{Vibrator v=(Vibrator)getSystemService(VIBRATOR_SERVICE);
      if(v!=null)v.vibrate(VibrationEffect.createWaveform(new long[]{0,400,200,400},-1));}catch(Exception e){}
    try{ToneGenerator tg=new ToneGenerator(AudioManager.STREAM_ALARM,90);
      tg.startTone(ToneGenerator.TONE_PROP_BEEP,1200);}catch(Exception e){}}
  protected void onDestroy(){stopTimer();super.onDestroy();}
}
