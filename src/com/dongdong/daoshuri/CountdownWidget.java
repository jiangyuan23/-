package com.dongdong.daoshuri;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;
public class CountdownWidget extends AppWidgetProvider {
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        SharedPreferences sp = ctx.getSharedPreferences("daoshuri", Context.MODE_PRIVATE);
        for (int id : ids) {
            RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_countdown);
            v.setTextViewText(R.id.widget_title, sp.getString("widget_title", "倒数日"));
            v.setTextViewText(R.id.widget_num, sp.getString("widget_num", "—"));
            v.setTextViewText(R.id.widget_date, sp.getString("widget_date", "打开添加日子"));
            Intent i = new Intent(ctx, MainActivity.class);
            PendingIntent pi = PendingIntent.getActivity(ctx, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            v.setOnClickPendingIntent(R.id.widget_root, pi);
            mgr.updateAppWidget(id, v);
        }
    }
}
