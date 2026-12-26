package com.dongdong.music;
import android.app.Activity;import android.content.*;import android.database.Cursor;import android.graphics.*;
import android.graphics.drawable.GradientDrawable;import android.media.*;import android.net.Uri;import android.os.*;
import android.provider.OpenableColumns;import android.view.*;import android.widget.*;
import org.json.*;import java.io.*;import java.net.*;import java.util.*;
// 东东音乐 v2.0：本地 + 在线免费曲库
// 在线来源：ccMixter（Creative Commons 授权音乐，公开 API 免 key）https://ccmixter.org
// 只接合法免费来源，不接网易云/QQ音乐等版权曲库接口。每首标注来源与 CC 授权。
public class MainActivity extends Activity{
  static class Track{String title,artist,url,license,source,page;
    Track(String t,String a,String u,String l,String s,String pg){title=t;artist=a;url=u;license=l;source=s;page=pg;}
    JSONObject json(){JSONObject o=new JSONObject();try{o.put("t",title);o.put("a",artist);o.put("u",url);o.put("l",license);o.put("s",source);o.put("p",page);}catch(Exception e){}return o;}
    static Track from(JSONObject o){return new Track(o.optString("t"),o.optString("a"),o.optString("u"),o.optString("l"),o.optString("s"),o.optString("p"));}}
  final ArrayList<String> uris=new ArrayList<String>();final ArrayList<String> names=new ArrayList<String>();
  final ArrayList<Track> online=new ArrayList<Track>();final ArrayList<Track> favs=new ArrayList<Track>();
  MediaPlayer player;int cur=-1;String mode="online";Track curTrack;
  TextView now,time,status;SeekBar seek;LinearLayout listBox;Button playBtn;EditText searchBox;
  Button tabOnline,tabLocal,tabFav;
  Handler h=new Handler(Looper.getMainLooper());boolean dragging=false;
  int dp(int v){return(int)(v*getResources().getDisplayMetrics().density+0.5f);}
  TextView tv(String s,int sp,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
  Button btn(String s,boolean pri,View.OnClickListener l){Button b=new Button(this);b.setText(s);b.setAllCaps(false);
    GradientDrawable d=new GradientDrawable();d.setColor(pri?Color.rgb(76,175,80):Color.WHITE);d.setCornerRadius(dp(12));
    d.setStroke(1,Color.rgb(200,220,200));b.setBackground(d);b.setTextColor(pri?Color.WHITE:Color.rgb(56,142,60));
    b.setTypeface(Typeface.DEFAULT_BOLD);b.setMinHeight(dp(48));b.setOnClickListener(l);return b;}
  LinearLayout.LayoutParams match(int mb){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(mb);return lp;}
  LinearLayout.LayoutParams weight(){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);lp.setMargins(dp(3),0,dp(3),0);return lp;}
  protected void onCreate(Bundle s){super.onCreate(s);load();loadFavs();
    LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(dp(18),dp(20),dp(18),dp(16));root.setBackgroundColor(Color.rgb(245,250,245));
    root.addView(tv("🎵 东东音乐",30,Color.rgb(46,125,50),true));
    TextView sub=tv("v2.0 在线免费曲库（ccMixter · CC授权）+ 本地播放",13,Color.GRAY,false);
    sub.setPadding(0,dp(4),0,dp(12));root.addView(sub);
    LinearLayout tabs=new LinearLayout(this);tabs.setOrientation(LinearLayout.HORIZONTAL);
    tabOnline=btn("🌐 在线曲库",true,v->setMode("online"));tabOnline.setLayoutParams(weight());tabs.addView(tabOnline);
    tabLocal=btn("📁 本地",false,v->setMode("local"));tabLocal.setLayoutParams(weight());tabs.addView(tabLocal);
    tabFav=btn("❤️ 收藏",false,v->setMode("fav"));tabFav.setLayoutParams(weight());tabs.addView(tabFav);
    tabs.setLayoutParams(match(10));root.addView(tabs);
    LinearLayout srow=new LinearLayout(this);srow.setOrientation(LinearLayout.HORIZONTAL);
    searchBox=new EditText(this);searchBox.setHint("搜歌名/风格，如 piano、钢琴、jazz");
    searchBox.setSingleLine(true);searchBox.setTextSize(15);
    GradientDrawable sd=new GradientDrawable();sd.setColor(Color.WHITE);sd.setCornerRadius(dp(12));sd.setStroke(1,Color.rgb(200,220,200));
    searchBox.setBackground(sd);searchBox.setPadding(dp(14),dp(10),dp(14),dp(10));
    searchBox.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));srow.addView(searchBox);
    Button go=btn("搜索",true,v->doSearch(searchBox.getText().toString()));go.setLayoutParams(weight());srow.addView(go);
    srow.setLayoutParams(match(8));root.addView(srow);
    HorizontalScrollView hsv=new HorizontalScrollView(this);LinearLayout chips=new LinearLayout(this);
    String[][] cats={{"🎹 钢琴","piano"},{"🎷 爵士","jazz"},{"🎤 流行","pop"},{"🎸 摇滚","rock"},{"🎻 轻音乐","instrumental"},{"🎧 电子","electronic"},{"🌙 放松","chill"},{"💃 舞曲","dance"}};
    for(String[] c:cats){final String tag=c[1];Button ch=btn(c[0],false,v->{searchBox.setText(tag);doSearch(tag);});
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(dp(3),0,dp(3),0);ch.setLayoutParams(lp);chips.addView(ch);}
    hsv.addView(chips);hsv.setLayoutParams(match(8));root.addView(hsv);
    status=tv("在线曲库是 CC 免费授权音乐（独立音乐人），没有网易云/QQ 的版权流行歌",12,Color.rgb(120,120,120),false);
    status.setLayoutParams(match(10));root.addView(status);
    now=tv("点列表里的歌播放",16,Color.rgb(51,51,51),true);now.setLayoutParams(match(8));root.addView(now);
    seek=new SeekBar(this);seek.setMax(1000);root.addView(seek);
    time=tv("0:00 / 0:00",13,Color.GRAY,false);time.setGravity(Gravity.CENTER);time.setLayoutParams(match(8));root.addView(time);
    seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onProgressChanged(SeekBar sb,int p,boolean u){if(u&&player!=null){try{player.seekTo(player.getDuration()*p/1000);}catch(Exception e){}}}
      public void onStartTrackingTouch(SeekBar sb){dragging=true;}public void onStopTrackingTouch(SeekBar sb){dragging=false;}});
    LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
    Button prev=btn("⏮ 上一首",false,v->step(-1));prev.setLayoutParams(weight());row.addView(prev);
    playBtn=btn("▶ 播放",true,v->toggle());playBtn.setLayoutParams(weight());row.addView(playBtn);
    Button next=btn("下一首 ⏭",false,v->step(1));next.setLayoutParams(weight());row.addView(next);
    row.setLayoutParams(match(12));root.addView(row);
    ScrollView sv=new ScrollView(this);listBox=new LinearLayout(this);listBox.setOrientation(LinearLayout.VERTICAL);
    sv.addView(listBox);root.addView(sv,new LinearLayout.LayoutParams(-1,0,1f));
    setContentView(root);renderList();tick();doSearch("pop");}
  void setMode(String m){mode=m;
    styleTab(tabOnline,m.equals("online"));styleTab(tabLocal,m.equals("local"));styleTab(tabFav,m.equals("fav"));renderList();}
  void styleTab(Button b,boolean on){GradientDrawable d=new GradientDrawable();
    d.setColor(on?Color.rgb(76,175,80):Color.WHITE);d.setCornerRadius(dp(12));d.setStroke(1,Color.rgb(200,220,200));
    b.setBackground(d);b.setTextColor(on?Color.WHITE:Color.rgb(56,142,60));}
  // 中文关键词 -> ccMixter 英文标签
  String mapTag(String q){q=q.trim().toLowerCase(Locale.US);
    String[][] m={{"钢琴","piano"},{"爵士","jazz"},{"流行","pop"},{"摇滚","rock"},{"轻音乐","instrumental"},
      {"电子","electronic"},{"放松","chill"},{"舞曲","dance"},{"吉他","guitar"},{"古典","classical"},
      {"民谣","folk"},{"嘻哈","hip_hop"},{"说唱","rap"},{"蓝调","blues"},{"乡村","country"},
      {"爱情","love"},{"伤感","sad"},{"快乐","happy"},{"夜晚","night"},{"夏天","summer"},{"冬天","winter"}};
    for(String[] e:m)if(q.contains(e[0]))return e[1];
    return q.replaceAll("\\s+","_");}
  void doSearch(String raw){if(raw==null||raw.trim().isEmpty()){toast("输入歌名或风格");return;}
    setMode("online");final String tag=mapTag(raw);
    status.setText("正在搜「"+raw.trim()+"」…（来源 ccMixter）");
    new Thread(()->{try{
      String u="https://ccmixter.org/api/query?f=json&limit=30&sort=rank&tags="+URLEncoder.encode(tag,"UTF-8");
      String body=httpGet(u);JSONArray a=new JSONArray(body);
      ArrayList<Track> got=new ArrayList<Track>();
      for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);
        JSONArray fs=o.optJSONArray("files");if(fs==null)continue;
        for(int j=0;j<fs.length();j++){JSONObject f=fs.getJSONObject(j);
          String du=f.optString("download_url");
          if(du.toLowerCase(Locale.US).endsWith(".mp3")){
            got.add(new Track(o.optString("upload_name"),o.optString("user_name"),du,
              shortLicense(o.optString("license_url")),"ccMixter",o.optString("file_page_url")));break;}}}
      h.post(()->{online.clear();online.addAll(got);
        status.setText(got.isEmpty()?"没搜到，换个英文词或点上面的分类试试":"搜到 "+got.size()+" 首 · 来源 ccMixter（CC授权，点歌播放）");
        renderList();});
    }catch(Exception e){h.post(()->status.setText("搜索失败，检查网络后重试"));}}).start();}
  String shortLicense(String u){if(u==null||u.isEmpty())return "CC授权";
    String s=u.replace("https://creativecommons.org/licenses/","CC ").replace("http://creativecommons.org/licenses/","CC ");
    s=s.replace("https://creativecommons.org/publicdomain/zero/1.0/","CC0 公共领域");
    return s.replaceAll("/$","").toUpperCase(Locale.US).replace("CC ","CC ");}
  String httpGet(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();
    c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestProperty("User-Agent","DongMusic/2.0 Android");
    InputStream in=c.getInputStream();ByteArrayOutputStream bo=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
    while((n=in.read(buf))>0)bo.write(buf,0,n);in.close();return bo.toString("UTF-8");}
  void renderList(){listBox.removeAllViews();
    if(mode.equals("local")){renderLocal();return;}
    ArrayList<Track> src=mode.equals("fav")?favs:online;
    if(src.isEmpty()){TextView e=tv(mode.equals("fav")?"❤️ 还没有收藏\n在在线曲库点 ❤ 收藏":"🌐 搜一下或点分类，免费歌马上来",
      15,Color.GRAY,false);e.setGravity(Gravity.CENTER);e.setPadding(0,dp(30),0,0);listBox.addView(e);return;}
    for(int i=0;i<src.size();i++){final Track t=src.get(i);final int idx=i;
      LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
      GradientDrawable d=new GradientDrawable();d.setColor(Color.WHITE);d.setCornerRadius(dp(14));
      card.setBackground(d);card.setPadding(dp(14),dp(12),dp(14),dp(12));card.setLayoutParams(match(8));
      card.addView(tv("🎵 "+t.title,16,Color.rgb(51,51,51),true));
      TextView meta=tv(t.artist+" · "+t.source+" · "+t.license,12,Color.GRAY,false);
      meta.setPadding(0,dp(3),0,dp(8));card.addView(meta);
      LinearLayout ops=new LinearLayout(this);ops.setOrientation(LinearLayout.HORIZONTAL);
      Button p=btn("▶ 播放",true,v->playOnline(t,idx));p.setLayoutParams(weight());ops.addView(p);
      boolean isFav=isFav(t);
      Button fv=btn(isFav?"💔 取消":"❤ 收藏",false,v->{toggleFav(t);renderList();});fv.setLayoutParams(weight());ops.addView(fv);
      Button dl=btn("⬇ 下载",false,v->download(t));dl.setLayoutParams(weight());ops.addView(dl);
      card.addView(ops);listBox.addView(card);}}
  void renderLocal(){
    Button add=btn("＋ 添加本地歌曲（可多选）",true,v->pick());add.setLayoutParams(match(10));listBox.addView(add);
    if(uris.isEmpty()){TextView e=tv("🎧 本地歌单是空的\n添加手机里的 mp3 / flac / m4a，或在在线曲库下载",15,Color.GRAY,false);
      e.setGravity(Gravity.CENTER);e.setPadding(0,dp(24),0,0);listBox.addView(e);return;}
    for(int i=0;i<uris.size();i++){final int idx=i;
      LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);
      GradientDrawable d=new GradientDrawable();d.setColor(Color.WHITE);d.setCornerRadius(dp(12));
      r.setBackground(d);r.setPadding(dp(14),dp(14),dp(14),dp(14));r.setLayoutParams(match(8));
      TextView n=tv("🎵 "+names.get(i),15,Color.rgb(51,51,51),false);
      n.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));r.addView(n);
      TextView del=tv("✕",16,Color.rgb(200,80,80),true);del.setPadding(dp(10),0,dp(2),0);
      del.setOnClickListener(v->{uris.remove(idx);names.remove(idx);save();renderList();});
      r.addView(del);r.setOnClickListener(v->playLocal(idx));listBox.addView(r);}}
  boolean isFav(Track t){for(Track f:favs)if(f.url.equals(t.url))return true;return false;}
  void toggleFav(Track t){if(isFav(t)){Iterator<Track> it=favs.iterator();
      while(it.hasNext())if(it.next().url.equals(t.url))it.remove();toast("已取消收藏");}
    else{favs.add(t);toast("已收藏 ❤");}saveFavs();}
  void download(Track t){toast("开始下载…");new Thread(()->{try{
      File dir=getExternalFilesDir(Environment.DIRECTORY_MUSIC);if(dir==null)dir=getFilesDir();
      String fn=t.title.replaceAll("[\\\\/:*?\"<>|]","_")+".mp3";File out=new File(dir,fn);
      HttpURLConnection c=(HttpURLConnection)new URL(t.url).openConnection();
      c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestProperty("User-Agent","DongMusic/2.0 Android");
      InputStream in=c.getInputStream();FileOutputStream fo=new FileOutputStream(out);byte[] buf=new byte[16384];int n;
      while((n=in.read(buf))>0)fo.write(buf,0,n);fo.close();in.close();
      h.post(()->{String u=Uri.fromFile(out).toString();
        if(!uris.contains(u)){uris.add(u);names.add(t.title+" - "+t.artist);save();}
        toast("下载完成，已加入本地歌单");});
    }catch(Exception e){h.post(()->toast("下载失败，检查网络"));}}).start();}
  void playOnline(Track t,int idx){cur=idx;curTrack=t;now.setText("加载中："+t.title);
    try{if(player!=null)player.release();player=new MediaPlayer();
      player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
      player.setDataSource(t.url);
      player.setOnPreparedListener(mp->{mp.start();now.setText("▶ "+t.title+" - "+t.artist);playBtn.setText("⏸ 暂停");});
      player.setOnCompletionListener(mp->step(1));
      player.setOnErrorListener((mp,w,e)->{toast("这首播不了，换一首");return true;});
      player.prepareAsync();}catch(Exception e){toast("播放失败");}}
  void playLocal(int idx){if(idx<0||idx>=uris.size())return;cur=idx;curTrack=null;
    try{if(player!=null)player.release();player=new MediaPlayer();
      player.setDataSource(this,Uri.parse(uris.get(idx)));player.prepare();player.start();
      player.setOnCompletionListener(mp->step(1));
      now.setText("▶ "+names.get(idx));playBtn.setText("⏸ 暂停");}
    catch(Exception e){toast("这首播不了，文件可能被移动了");}}
  void toggle(){if(player==null){if(mode.equals("local")&&!uris.isEmpty())playLocal(0);
      else if(!online.isEmpty())playOnline(online.get(0),0);return;}
    try{if(player.isPlaying()){player.pause();playBtn.setText("▶ 播放");}
      else{player.start();playBtn.setText("⏸ 暂停");}}catch(Exception e){}}
  void step(int d){if(mode.equals("local")){if(uris.isEmpty())return;
      playLocal(cur<0?0:(cur+d+uris.size())%uris.size());}
    else{ArrayList<Track> src=mode.equals("fav")?favs:online;if(src.isEmpty())return;
      int n=cur<0?0:(cur+d+src.size())%src.size();playOnline(src.get(n),n);}}
  void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);
    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);try{startActivityForResult(i,1);}catch(Exception e){toast("打不开文件选择");}}
  protected void onActivityResult(int rq,int rc,Intent data){super.onActivityResult(rq,rc,data);
    if(rq!=1||rc!=RESULT_OK||data==null)return;ArrayList<Uri> got=new ArrayList<Uri>();
    if(data.getClipData()!=null)for(int i=0;i<data.getClipData().getItemCount();i++)got.add(data.getClipData().getItemAt(i).getUri());
    else if(data.getData()!=null)got.add(data.getData());
    for(Uri u:got){try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception e){}
      if(!uris.contains(u.toString())){uris.add(u.toString());names.add(nameOf(u));}}
    save();renderList();toast("已添加 "+got.size()+" 首");}
  String nameOf(Uri u){Cursor c=null;try{c=getContentResolver().query(u,null,null,null,null);
    if(c!=null&&c.moveToFirst()){int i=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(i>=0)return c.getString(i);}}catch(Exception e){}
    finally{if(c!=null)c.close();}return u.getLastPathSegment();}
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
  void saveFavs(){try{JSONArray a=new JSONArray();for(Track t:favs)a.put(t.json());
    getSharedPreferences("music",MODE_PRIVATE).edit().putString("favs",a.toString()).apply();}catch(Exception e){}}
  void loadFavs(){try{JSONArray a=new JSONArray(getSharedPreferences("music",MODE_PRIVATE).getString("favs","[]"));
    for(int i=0;i<a.length();i++)favs.add(Track.from(a.getJSONObject(i)));}catch(Exception e){}}
  void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
  protected void onDestroy(){if(player!=null)player.release();super.onDestroy();}
}
