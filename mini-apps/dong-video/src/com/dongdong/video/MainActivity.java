package com.dongdong.video;
import android.app.Activity;import android.content.*;import android.database.Cursor;import android.graphics.*;
import android.graphics.drawable.GradientDrawable;import android.net.Uri;import android.os.*;
import android.provider.OpenableColumns;import android.view.*;import android.widget.*;
import org.json.*;import java.io.*;import java.net.*;import java.util.*;import java.util.concurrent.*;
public class MainActivity extends Activity{
  // 本地
  final ArrayList<String> uris=new ArrayList<String>();final ArrayList<String> names=new ArrayList<String>();
  // 在线结果与收藏：title / id / url(url可空,点播时解析)
  final ArrayList<String[]> online=new ArrayList<String[]>();
  final ArrayList<String[]> favs=new ArrayList<String[]>();
  VideoView vv;TextView now,hint;LinearLayout listBox,tabRow,chipRow,searchRow;EditText searchBox;
  int cur=-1,tab=0;String curTitle="",curId="",curUrl="";
  final ExecutorService pool=Executors.newFixedThreadPool(4);
  final Handler ui=new Handler(Looper.getMainLooper());
  static final String BASE="mediatype:movies AND (collection:prelinger OR collection:nasa OR collection:fedflix OR collection:usgovernmentvideos)";
  int dp(int v){return(int)(v*getResources().getDisplayMetrics().density+0.5f);}
  TextView tv(String s,int sp,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
  Button btn(String s,boolean pri,View.OnClickListener l){Button b=new Button(this);b.setText(s);b.setAllCaps(false);
    GradientDrawable d=new GradientDrawable();d.setColor(pri?Color.rgb(255,87,34):Color.WHITE);d.setCornerRadius(dp(12));
    d.setStroke(1,Color.rgb(255,204,188));b.setBackground(d);b.setTextColor(pri?Color.WHITE:Color.rgb(230,74,25));
    b.setTypeface(Typeface.DEFAULT_BOLD);b.setMinHeight(dp(48));b.setOnClickListener(l);return b;}
  LinearLayout.LayoutParams match(int mb){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(mb);return lp;}
  LinearLayout.LayoutParams weight(){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);lp.setMargins(dp(3),0,dp(3),0);return lp;}
  protected void onCreate(Bundle s){super.onCreate(s);load();loadFavs();
    LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(dp(16),dp(18),dp(16),dp(14));root.setBackgroundColor(Color.rgb(255,248,245));
    root.addView(tv("🎬 东东视频",28,Color.rgb(216,67,21),true));
    TextView sub=tv("免费无版权片库 · Internet Archive 公共领域/政府影片",12,Color.GRAY,false);
    sub.setPadding(0,dp(3),0,dp(10));root.addView(sub);
    FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(Color.BLACK);
    vv=new VideoView(this);frame.addView(vv,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
    hint=tv("在下面片库选一个视频开始播放",15,Color.WHITE,false);hint.setGravity(Gravity.CENTER);
    frame.addView(hint,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
    root.addView(frame,new LinearLayout.LayoutParams(-1,dp(220)));
    MediaController mc=new MediaController(this);mc.setAnchorView(vv);vv.setMediaController(mc);
    vv.setOnPreparedListener(mp->{hint.setVisibility(View.GONE);vv.start();});
    vv.setOnErrorListener((mp,w,e)->{toast("这个视频播不了，换一个试试");return true;});
    now=tv("还没选视频",15,Color.rgb(51,51,51),true);now.setPadding(0,dp(9),0,dp(8));root.addView(now);
    LinearLayout act=new LinearLayout(this);act.setOrientation(LinearLayout.HORIZONTAL);
    Button fav=btn("⭐ 收藏当前",false,v->favCurrent());fav.setLayoutParams(weight());act.addView(fav);
    Button add=btn("＋ 本地视频",false,v->pick());add.setLayoutParams(weight());act.addView(add);
    act.setLayoutParams(match(10));root.addView(act);
    tabRow=new LinearLayout(this);tabRow.setOrientation(LinearLayout.HORIZONTAL);tabRow.setLayoutParams(match(8));root.addView(tabRow);
    searchRow=new LinearLayout(this);searchRow.setOrientation(LinearLayout.HORIZONTAL);searchRow.setLayoutParams(match(8));
    searchBox=new EditText(this);searchBox.setHint("搜索片库，如 cat / space / train（英文更准）");searchBox.setSingleLine(true);
    searchBox.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));searchRow.addView(searchBox);
    Button go=btn("搜索",true,v->{String q=searchBox.getText().toString().trim();if(!q.isEmpty())fetch(q);});
    searchRow.addView(go);root.addView(searchRow);
    HorizontalScrollView hsv=new HorizontalScrollView(this);chipRow=new LinearLayout(this);chipRow.setOrientation(LinearLayout.HORIZONTAL);
    hsv.addView(chipRow);hsv.setLayoutParams(match(8));root.addView(hsv);
    String[][] chips={{"🔥 热门",""},{"🌿 自然","nature"},{"🏙 城市","city"},{"🐱 动物","cat"},{"🚀 太空","space"},{"🎞 动画","cartoon"},{"🌊 海洋","ocean"},{"🚄 火车","train"}};
    for(String[] c:chips){final String kw=c[1];Button b=btn(c[0],false,v->fetch(kw));
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(dp(3),0,dp(3),0);b.setLayoutParams(lp);chipRow.addView(b);}
    ScrollView sv=new ScrollView(this);listBox=new LinearLayout(this);listBox.setOrientation(LinearLayout.VERTICAL);
    sv.addView(listBox);root.addView(sv,new LinearLayout.LayoutParams(-1,0,1f));
    setContentView(root);renderTabs();fetch("");}
  void renderTabs(){tabRow.removeAllViews();String[] ts={"🌐 在线片库","📁 本地视频","⭐ 我的收藏"};
    for(int i=0;i<3;i++){final int idx=i;Button b=btn(ts[i],tab==i,v->{tab=idx;renderTabs();renderList();});
      b.setLayoutParams(weight());tabRow.addView(b);}
    searchRow.setVisibility(tab==0?View.VISIBLE:View.GONE);
    chipRow.setVisibility(tab==0?View.VISIBLE:View.GONE);}
  // ---- 在线片库 ----
  String http(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();
    c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestProperty("User-Agent","DongDongVideo/2.0");
    InputStream in=c.getInputStream();ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
    while((n=in.read(buf))>0)o.write(buf,0,n);in.close();return o.toString("UTF-8");}
  void fetch(String kw){tab=0;renderTabs();listBox.removeAllViews();
    TextView ld=tv("正在加载片库…",15,Color.GRAY,false);ld.setGravity(Gravity.CENTER);ld.setPadding(0,dp(24),0,0);listBox.addView(ld);
    pool.execute(()->{try{
      String q=BASE+(kw.isEmpty()?"":" AND ("+kw+")");
      String u="https://archive.org/advancedsearch.php?q="+URLEncoder.encode(q,"UTF-8")
        +"&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=year&fl%5B%5D=downloads&sort%5B%5D=downloads+desc&rows=30&output=json";
      JSONArray docs=new JSONObject(http(u)).getJSONObject("response").getJSONArray("docs");
      online.clear();
      for(int i=0;i<docs.length();i++){JSONObject d=docs.getJSONObject(i);
        online.add(new String[]{d.optString("title","未命名"),d.optString("identifier"),
          d.optString("year",""),String.valueOf(d.optInt("downloads",0))});}
      ui.post(()->renderList());
    }catch(Exception e){ui.post(()->{listBox.removeAllViews();
      TextView er=tv("片库加载失败，检查网络后点分类重试",15,Color.GRAY,false);
      er.setGravity(Gravity.CENTER);er.setPadding(0,dp(24),0,0);listBox.addView(er);});}});}
  void playOnline(String[] item){now.setText("正在打开："+item[0]+" …");toast("正在打开，稍等一下");
    pool.execute(()->{try{
      JSONObject meta=new JSONObject(http("https://archive.org/metadata/"+URLEncoder.encode(item[1],"UTF-8")));
      JSONArray files=meta.optJSONArray("files");String best=null;long bestSize=Long.MAX_VALUE;
      if(files!=null)for(int i=0;i<files.length();i++){JSONObject f=files.getJSONObject(i);
        String name=f.optString("name").toLowerCase();
        if(!(name.endsWith(".mp4")||name.endsWith(".webm")))continue;
        long size=0;try{size=Long.parseLong(f.optString("size","0"));}catch(Exception e){}
        int score=name.endsWith(".mp4")?0:1000000000;
        if(best==null||size+score<bestSize){bestSize=size+score;best=f.optString("name");}}
      if(best==null){ui.post(()->toast("这个条目没有可播的视频文件"));return;}
      String url="https://archive.org/download/"+item[1]+"/"+URLEncoder.encode(best,"UTF-8").replace("+","%20");
      ui.post(()->{curTitle=item[0];curId=item[1];curUrl=url;cur=-1;
        vv.setVideoURI(Uri.parse(url));now.setText("正在播放："+item[0]);});
    }catch(Exception e){ui.post(()->toast("打开失败，换一个试试"));}});}
  void loadThumb(ImageView iv,String id){pool.execute(()->{try{
      HttpURLConnection c=(HttpURLConnection)new URL("https://archive.org/services/img/"+id).openConnection();
      c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","DongDongVideo/2.0");
      Bitmap bm=BitmapFactory.decodeStream(c.getInputStream());
      if(bm!=null)ui.post(()->iv.setImageBitmap(bm));}catch(Exception e){}});}
  // ---- 列表 ----
  void renderList(){listBox.removeAllViews();
    if(tab==0){
      if(online.isEmpty()){empty("片库是空的，点上面分类加载");return;}
      for(String[] it:online){final String[] item=it;
        LinearLayout r=row();ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackgroundColor(Color.rgb(238,238,238));
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(96),dp(60)));r.addView(iv);loadThumb(iv,item[1]);
        LinearLayout col=new LinearLayout(this);col.setOrientation(LinearLayout.VERTICAL);col.setPadding(dp(12),0,0,0);
        col.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
        TextView t=tv(item[0],15,Color.rgb(51,51,51),true);t.setMaxLines(2);col.addView(t);
        col.addView(tv("Internet Archive"+(item[2].isEmpty()?"":" · "+item[2])+" · 播放 "+item[3],12,Color.GRAY,false));
        r.addView(col);r.setOnClickListener(v->playOnline(item));listBox.addView(r);}
    }else if(tab==2){
      if(favs.isEmpty()){empty("⭐ 还没有收藏\n播放时点「收藏当前」就会存到这里");return;}
      for(int i=0;i<favs.size();i++){final int idx=i;final String[] f=favs.get(i);
        LinearLayout r=row();TextView n=tv("⭐ "+f[0],15,Color.rgb(51,51,51),true);
        n.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));r.addView(n);
        TextView del=tv("✕",16,Color.rgb(200,80,80),true);del.setPadding(dp(10),0,dp(2),0);
        del.setOnClickListener(v->{favs.remove(idx);saveFavs();renderList();});r.addView(del);
        r.setOnClickListener(v->{curTitle=f[0];curId=f[1];curUrl=f[2];cur=-1;
          vv.setVideoURI(Uri.parse(f[2]));now.setText("正在播放："+f[0]);});
        listBox.addView(r);}
    }else{
      if(uris.isEmpty()){empty("🍿 本地列表是空的\n点「＋ 本地视频」添加手机里的 mp4");return;}
      for(int i=0;i<uris.size();i++){final int idx=i;
        LinearLayout r=row();
        TextView n=tv((idx==cur?"▶ ":"🎬 ")+names.get(i),15,Color.rgb(51,51,51),idx==cur);
        n.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));r.addView(n);
        TextView del=tv("✕",16,Color.rgb(200,80,80),true);del.setPadding(dp(10),0,dp(2),0);
        del.setOnClickListener(v->{uris.remove(idx);names.remove(idx);if(cur>idx)cur--;save();renderList();});
        r.addView(del);r.setOnClickListener(v->playLocal(idx));listBox.addView(r);}}}
  LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);
    r.setGravity(Gravity.CENTER_VERTICAL);
    GradientDrawable d=new GradientDrawable();d.setColor(Color.WHITE);d.setCornerRadius(dp(12));
    r.setBackground(d);r.setPadding(dp(12),dp(10),dp(12),dp(10));r.setLayoutParams(match(8));return r;}
  void empty(String s){TextView e=tv(s,15,Color.GRAY,false);e.setGravity(Gravity.CENTER);
    e.setPadding(0,dp(24),0,0);listBox.addView(e);}
  // ---- 收藏 ----
  void favCurrent(){if(curUrl.isEmpty()){toast("先播一个在线视频再收藏");return;}
    for(String[] f:favs)if(f[2].equals(curUrl)){toast("已经收藏过了");return;}
    favs.add(new String[]{curTitle,curId,curUrl});saveFavs();toast("⭐ 已收藏");}
  void saveFavs(){try{JSONArray a=new JSONArray();for(String[] f:favs){JSONObject o=new JSONObject();
    o.put("t",f[0]);o.put("i",f[1]);o.put("u",f[2]);a.put(o);}
    getSharedPreferences("video",MODE_PRIVATE).edit().putString("favs",a.toString()).apply();}catch(Exception e){}}
  void loadFavs(){try{JSONArray a=new JSONArray(getSharedPreferences("video",MODE_PRIVATE).getString("favs","[]"));
    for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);
      favs.add(new String[]{o.optString("t"),o.optString("i"),o.optString("u")});}}catch(Exception e){}}
  // ---- 本地 ----
  void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("video/*");i.addCategory(Intent.CATEGORY_OPENABLE);
    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);try{startActivityForResult(i,1);}catch(Exception e){toast("打不开文件选择");}}
  protected void onActivityResult(int rq,int rc,Intent data){super.onActivityResult(rq,rc,data);
    if(rq!=1||rc!=RESULT_OK||data==null)return;
    ArrayList<Uri> got=new ArrayList<Uri>();
    if(data.getClipData()!=null)for(int i=0;i<data.getClipData().getItemCount();i++)got.add(data.getClipData().getItemAt(i).getUri());
    else if(data.getData()!=null)got.add(data.getData());
    for(Uri u:got){try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception e){}
      if(!uris.contains(u.toString())){uris.add(u.toString());names.add(nameOf(u));}}
    save();tab=1;renderTabs();renderList();if(!got.isEmpty())playLocal(uris.size()-got.size());}
  String nameOf(Uri u){Cursor c=null;try{c=getContentResolver().query(u,null,null,null,null);
    if(c!=null&&c.moveToFirst()){int i=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(i>=0)return c.getString(i);}}catch(Exception e){}
    finally{if(c!=null)c.close();}return u.getLastPathSegment();}
  void playLocal(int idx){if(idx<0||idx>=uris.size())return;cur=idx;curUrl="";
    vv.setVideoURI(Uri.parse(uris.get(idx)));now.setText("正在播放："+names.get(idx));renderList();}
  void save(){try{JSONArray a=new JSONArray();for(int i=0;i<uris.size();i++){JSONObject o=new JSONObject();
    o.put("u",uris.get(i));o.put("n",names.get(i));a.put(o);}
    getSharedPreferences("video",MODE_PRIVATE).edit().putString("videos",a.toString()).apply();}catch(Exception e){}}
  void load(){try{JSONArray a=new JSONArray(getSharedPreferences("video",MODE_PRIVATE).getString("videos","[]"));
    for(int i=0;i<a.length();i++){uris.add(a.getJSONObject(i).optString("u"));names.add(a.getJSONObject(i).optString("n"));}}catch(Exception e){}}
  void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
