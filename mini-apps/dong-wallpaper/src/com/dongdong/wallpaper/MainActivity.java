
package com.dongdong.wallpaper;
import android.app.*; import android.content.*; import android.graphics.*; import android.graphics.drawable.GradientDrawable;
import android.net.Uri; import android.os.*; import android.provider.MediaStore; import android.view.*; import android.widget.*;
import org.json.*; import java.io.*; import java.net.*; import java.util.*;
public class MainActivity extends Activity {
 LinearLayout grid; Handler h=new Handler(Looper.getMainLooper()); int page=1; Random rnd=new Random();
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 TextView tv(String s,int sp,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
 protected void onCreate(Bundle b){super.onCreate(b);
  ScrollView sv=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(16),dp(26),dp(16),dp(16));root.setBackgroundColor(Color.rgb(26,35,126));sv.addView(root);
  root.addView(tv("🖼️ 东东壁纸",28,Color.WHITE,true));
  root.addView(tv("免费无版权图 · 来源 Lorem Picsum（Unsplash 摄影师作品）\n点图预览，可设为壁纸或保存到相册",13,Color.rgb(197,202,233),false));
  Button refresh=new Button(this);refresh.setText("🔀 换一批");refresh.setTextColor(Color.WHITE);refresh.setBackground(bg(Color.rgb(92,107,192),14));
  LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(50));rp.topMargin=dp(12);root.addView(refresh,rp);
  refresh.setOnClickListener(v->{page=1+rnd.nextInt(30);load();});
  grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);root.addView(grid);
  setContentView(sv);page=1+rnd.nextInt(30);load();
 }
 byte[] bytes(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();
  c.setConnectTimeout(15000);c.setReadTimeout(20000);InputStream in=c.getInputStream();ByteArrayOutputStream o=new ByteArrayOutputStream();
  byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)o.write(buf,0,n);return o.toByteArray();}
 void load(){grid.removeAllViews();grid.addView(tv("加载中…",16,Color.WHITE,false));
  new Thread(()->{try{
   JSONArray a=new JSONArray(new String(bytes("https://picsum.photos/v2/list?page="+page+"&limit=12"),"UTF-8"));
   final List<String[]> items=new ArrayList<>();
   for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);items.add(new String[]{o.getString("id"),o.optString("author","")});}
   h.post(()->render(items));
  }catch(Exception e){h.post(()->{grid.removeAllViews();grid.addView(tv("加载失败，检查网络后点换一批",16,Color.WHITE,false));});}}).start();
 }
 void render(List<String[]> items){grid.removeAllViews();
  for(int i=0;i<items.size();i+=2){LinearLayout row=new LinearLayout(this);
   for(int j=i;j<Math.min(i+2,items.size());j++){final String[] it=items.get(j);
    ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);iv.setBackground(bg(Color.rgb(57,73,171),14));
    LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,dp(240),1);q.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(iv,q);
    new Thread(()->{try{byte[] bs=bytes("https://picsum.photos/id/"+it[0]+"/360/640");
      final Bitmap bm=BitmapFactory.decodeByteArray(bs,0,bs.length);h.post(()->iv.setImageBitmap(bm));}catch(Exception e){}}).start();
    iv.setOnClickListener(v->preview(it));
   }
   grid.addView(row);}
 }
 void preview(final String[] it){
  ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
  new Thread(()->{try{byte[] bs=bytes("https://picsum.photos/id/"+it[0]+"/720/1280");
    final Bitmap bm=BitmapFactory.decodeByteArray(bs,0,bs.length);h.post(()->iv.setImageBitmap(bm));}catch(Exception e){}}).start();
  new AlertDialog.Builder(this).setTitle("摄影师："+it[1]).setView(iv)
   .setPositiveButton("设为壁纸",(d,w)->setWall(it))
   .setNeutralButton("保存到相册",(d,w)->save(it))
   .setNegativeButton("关闭",null).show();
 }
 void setWall(final String[] it){Toast.makeText(this,"正在设置壁纸…",Toast.LENGTH_SHORT).show();
  new Thread(()->{try{byte[] bs=bytes("https://picsum.photos/id/"+it[0]+"/1080/1920");
    Bitmap bm=BitmapFactory.decodeByteArray(bs,0,bs.length);
    WallpaperManager.getInstance(this).setBitmap(bm);
    h.post(()->Toast.makeText(this,"壁纸已设置 ✅",Toast.LENGTH_LONG).show());
   }catch(Exception e){h.post(()->Toast.makeText(this,"设置失败："+e.getMessage(),Toast.LENGTH_LONG).show());}}).start();}
 void save(final String[] it){new Thread(()->{try{byte[] bs=bytes("https://picsum.photos/id/"+it[0]+"/1080/1920");
   ContentValues cv=new ContentValues();cv.put(MediaStore.Images.Media.DISPLAY_NAME,"dong-wallpaper-"+it[0]+".jpg");
   cv.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
   if(Build.VERSION.SDK_INT>=29)cv.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/DongWallpaper");
   Uri uri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,cv);
   OutputStream o=getContentResolver().openOutputStream(uri);o.write(bs);o.close();
   h.post(()->Toast.makeText(this,"已保存到相册 ✅",Toast.LENGTH_LONG).show());
  }catch(Exception e){h.post(()->Toast.makeText(this,"保存失败："+e.getMessage(),Toast.LENGTH_LONG).show());}}).start();}
}
