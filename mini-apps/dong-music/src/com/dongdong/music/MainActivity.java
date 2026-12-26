package com.dongdong.music;
import android.app.Activity;import android.content.*;import android.database.Cursor;import android.graphics.*;
import android.graphics.drawable.GradientDrawable;import android.media.MediaPlayer;import android.net.Uri;import android.os.*;
import android.provider.OpenableColumns;import android.view.*;import android.widget.*;
import org.json.*;import java.util.*;
public class MainActivity extends Activity{
  final ArrayList<String> uris=new ArrayList<String>();final ArrayList<String> names=new ArrayList<String>();
  MediaPlayer player;int cur=-1;TextView now,time;SeekBar seek;LinearLayout listBox;Button playBtn;
  Handler h=new Handler(Looper.getMainLooper());boolean dragging=false;
  int dp(int v){return(int)(v*getResources().getDisplayMetrics().density+0.5f);}
  TextView tv(String s,int sp,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
  Button btn(String s,boolean pri,View.OnClickListener l){Button b=new Button(this);b.setText(s);b.setAllCaps(false);
    GradientDrawable d=new GradientDrawable();d.setColor(pri?Color.rgb(76,175,80):Color.WHITE);d.setCornerRadius(dp(12));
    d.setStroke(1,Color.rgb(200,220,200));b.setBackground(d);b.setTextColor(pri?Color.WHITE:Color.rgb(56,142,60));
    b.setTypeface(Typeface.DEFAULT_BOLD);b.setMinHeight(dp(52));b.setOnClickListener(l);return b;}
  LinearLayout.LayoutParams match(int mb){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(mb);return lp;}
  LinearLayout.LayoutParams weight(){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);lp.setMargins(dp(3),0,dp(3),0);return lp;}
  protected void onCreate(Bundle s){super.onCreate(s);load();
    LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(dp(18),dp(20),dp(18),dp(20));root.setBackgroundColor(Color.rgb(245,250,245));
    root.addView(tv("🎵 东东音乐",30,Color.rgb(46,125,50),true));
    TextView sub=tv("本地音乐播放 · 数据只存本机",13,Color.GRAY,false);sub.setPadding(0,dp(4),0,dp(14));root.addView(sub);
    Button add=btn("＋ 添加本地歌曲（可多选）",true,v->pick());add.setLayoutParams(match(12));root.addView(add);
    now=tv("还没选歌，点上面添加，或点列表里的歌播放",16,Color.rgb(51,51,51),true);now.setLayoutParams(match(8));root.addView(now);
    seek=new SeekBar(this);seek.setMax(1000);root.addView(seek);
    time=tv("0:00 / 0:00",13,Color.GRAY,false);time.setGravity(Gravity.CENTER);time.setLayoutParams(match(10));root.addView(time);
    seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onProgressChanged(SeekBar sb,int p,boolean u){if(u&&player!=null){try{player.seekTo(player.getDuration()*p/1000);}catch(Exception e){}}}
      public void onStartTrackingTouch(SeekBar sb){dragging=true;}public void onStopTrackingTouch(SeekBar sb){dragging=false;}});
    LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
    Button prev=btn("⏮ 上一首",false,v->step(-1));prev.setLayoutParams(weight());row.addView(prev);
    playBtn=btn("▶ 播放",true,v->toggle());playBtn.setLayoutParams(weight());row.addView(playBtn);
    Button next=btn("下一首 ⏭",false,v->step(1));next.setLayoutParams(weight());row.addView(next);
    row.setLayoutParams(match(14));root.addView(row);
    ScrollView sv=new ScrollView(this);listBox=new LinearLayout(this);listBox.setOrientation(LinearLayout.VERTICAL);
    sv.addView(listBox);root.addView(sv,new LinearLayout.LayoutParams(-1,0,1f));
    setContentView(root);renderList();tick();}
  void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);
    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);try{startActivityForResult(i,1);}catch(Exception e){toast("打不开文件选择");}}
  protected void onActivityResult(int rq,int rc,Intent data){super.onActivityResult(rq,rc,data);
    if(rq!=1||rc!=RESULT_OK||data==null)return;
    ArrayList<Uri> got=new ArrayList<Uri>();
    if(data.getClipData()!=null)for(int i=0;i<data.getClipData().getItemCount();i++)got.add(data.getClipData().getItemAt(i).getUri());
    else if(data.getData()!=null)got.add(data.getData());
    for(Uri u:got){try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception e){}
      if(!uris.contains(u.toString())){uris.add(u.toString());names.add(nameOf(u));}}
    save();renderList();toast("已添加 "+got.size()+" 首");}
  String nameOf(Uri u){Cursor c=null;try{c=getContentResolver().query(u,null,null,null,null);
    if(c!=null&&c.moveToFirst()){int i=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(i>=0)return c.getString(i);}}catch(Exception e){}
    finally{if(c!=null)c.close();}return u.getLastPathSegment();}
  void renderList(){listBox.removeAllViews();
    if(uris.isEmpty()){TextView e=tv("🎧 歌单是空的\n添加手机里的 mp3 / flac / m4a 就能听",15,Color.GRAY,false);
      e.setGravity(Gravity.CENTER);e.setPadding(0,dp(30),0,0);listBox.addView(e);return;}
    for(int i=0;i<uris.size();i++){final int idx=i;
      LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);
      GradientDrawable d=new GradientDrawable();d.setColor(idx==cur?Color.rgb(232,245,233):Color.WHITE);d.setCornerRadius(dp(12));
      r.setBackground(d);r.setPadding(dp(14),dp(14),dp(14),dp(14));r.setLayoutParams(match(8));
      TextView n=tv((idx==cur?"▶ ":"🎵 ")+names.get(i),15,Color.rgb(51,51,51),idx==cur);
      n.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));r.addView(n);
      TextView del=tv("✕",16,Color.rgb(200,80,80),true);del.setPadding(dp(10),0,dp(2),0);
      del.setOnClickListener(v->{uris.remove(idx);names.remove(idx);if(cur==idx)stop();else if(cur>idx)cur--;save();renderList();});
      r.addView(del);r.setOnClickListener(v->play(idx));listBox.addView(r);}}
  void play(int idx){if(idx<0||idx>=uris.size())return;cur=idx;
    try{if(player!=null){player.release();}player=new MediaPlayer();
      player.setDataSource(this,Uri.parse(uris.get(idx)));player.prepare();player.start();
      player.setOnCompletionListener(mp->step(1));
      now.setText("正在播放："+names.get(idx));playBtn.setText("⏸ 暂停");renderList();}
    catch(Exception e){toast("这首播不了，文件可能被移动了");}}
  void toggle(){if(player==null){if(!uris.isEmpty())play(0);else pick();return;}
    if(player.isPlaying()){player.pause();playBtn.setText("▶ 播放");}else{player.start();playBtn.setText("⏸ 暂停");}}
  void step(int d){if(uris.isEmpty())return;int n=cur<0?0:(cur+d+uris.size())%uris.size();play(n);}
  void stop(){if(player!=null){player.release();player=null;}cur=-1;playBtn.setText("▶ 播放");now.setText("已停止");}
  String fmt(int ms){int s=ms/1000;return (s/60)+":"+String.format(Locale.US,"%02d",s%60);}
  void tick(){h.postDelayed(new Runnable(){public void run(){
    if(player!=null){try{int pos=player.getCurrentPosition(),dur=player.getDuration();
      if(!dragging&&dur>0)seek.setProgress(pos*1000/dur);time.setText(fmt(pos)+" / "+fmt(dur));}catch(Exception e){}}
    h.postDelayed(this,500);}},500);}
  void save(){try{JSONArray a=new JSONArray();for(int i=0;i<uris.size();i++){JSONObject o=new JSONObject();
    o.put("u",uris.get(i));o.put("n",names.get(i));a.put(o);}
    getSharedPreferences("music",MODE_PRIVATE).edit().putString("songs",a.toString()).apply();}catch(Exception e){}}
  void load(){try{JSONArray a=new JSONArray(getSharedPreferences("music",MODE_PRIVATE).getString("songs","[]"));
    for(int i=0;i<a.length();i++){uris.add(a.getJSONObject(i).optString("u"));names.add(a.getJSONObject(i).optString("n"));}}catch(Exception e){}}
  void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
  protected void onDestroy(){if(player!=null)player.release();super.onDestroy();}
}
