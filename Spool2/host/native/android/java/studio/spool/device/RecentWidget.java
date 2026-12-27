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
    public void onUpdate(Context ctx,AppWidgetManager manager,int[] ids){refresh(ctx);}
    public static void refresh(Context ctx){
        AppWidgetManager manager=AppWidgetManager.getInstance(ctx);
        ComponentName widget=new ComponentName(ctx,RecentWidget.class);
        if(manager==null||manager.getAppWidgetIds(widget).length==0)return;
        String pkg=ctx.getPackageName();
        int layout=ctx.getResources().getIdentifier("spool_host_card","layout",pkg);
        int head=ctx.getResources().getIdentifier("spool_head","id",pkg),item=ctx.getResources().getIdentifier("spool_recent","id",pkg);
        if(layout==0||item==0||head==0)return;
        SharedPreferences prefs=ctx.getSharedPreferences("paper",0);
        RemoteViews view=new RemoteViews(pkg,layout);
        view.setTextViewText(head,prefs.getString("head","Spool 2"));
        view.setTextViewText(item,prefs.getString("item","Print history"));
        PendingIntent tap=PendingIntent.getActivity(ctx,71,new Intent(ctx,Open.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        view.setOnClickPendingIntent(head,tap);view.setOnClickPendingIntent(item,tap);
        manager.updateAppWidget(widget,view);
    }
}
