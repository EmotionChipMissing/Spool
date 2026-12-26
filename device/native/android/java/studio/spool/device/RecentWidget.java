package studio.spool.device;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import org.json.JSONArray;

/** The widget enters print preview. A tap never transmits data. */
public final class RecentWidget extends AppWidgetProvider {
    public static final class Open extends Activity {
        protected void onCreate(android.os.Bundle b){
            super.onCreate(b);
            getSharedPreferences("paper",0).edit().putLong("widget",System.currentTimeMillis()).apply();
            Intent open=getPackageManager().getLaunchIntentForPackage(getPackageName());
            if(open!=null)startActivity(open.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
        }
    }
    static JSONArray entry(SharedPreferences prefs,JSONArray rows){
        long pinned=prefs.getLong("widgetPin",-1);
        for(int i=0;i<rows.length();i++)if(rows.optJSONArray(i).optLong(0)==pinned)return rows.optJSONArray(i);
        return rows.optJSONArray(0);
    }
    public void onUpdate(Context ctx,AppWidgetManager manager,int[] ids){refresh(ctx);}
    static void refresh(Context ctx){
        AppWidgetManager manager=AppWidgetManager.getInstance(ctx);
        ComponentName widget=new ComponentName(ctx,RecentWidget.class);
        if(manager==null||manager.getAppWidgetIds(widget).length==0)return;
        String pkg=ctx.getPackageName();
        int layout=ctx.getResources().getIdentifier("spool_device_card","layout",pkg);
        int head=ctx.getResources().getIdentifier("spool_head","id",pkg),item=ctx.getResources().getIdentifier("spool_recent","id",pkg);
        if(layout==0||item==0||head==0)return;
        SharedPreferences prefs=ctx.getSharedPreferences("paper",0);
        boolean fa=prefs.getBoolean("widgetFa",false);
        RemoteViews view=new RemoteViews(pkg,layout);
        view.setTextViewText(head,fa?"اسپول   ·   چاپ دوباره":"Spool   ·   Reprint");
        String title=fa?"تاریخچهٔ چاپ":"Print history";
        try{title=entry(prefs,new JSONArray(prefs.getString("history","[]"))).getJSONArray(1).getJSONArray(0).getJSONArray(1).getString(0);}catch(Exception ignored){}
        view.setTextViewText(item,title);
        PendingIntent tap=PendingIntent.getActivity(ctx,71,new Intent(ctx,Open.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        view.setOnClickPendingIntent(head,tap);view.setOnClickPendingIntent(item,tap);
        manager.updateAppWidget(widget,view);
    }
}
