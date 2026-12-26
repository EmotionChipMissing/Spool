package studio.spool.device;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import org.json.JSONArray;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.moi.scheme.MoiView;

/** The main thread owns update state. All networking, archive inspection and
 * package writes run off the UI and Bluetooth threads. */
@SuppressWarnings("deprecation")
final class Updates {
    static final int SETTINGS=73;
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private static final long DAY=TimeUnit.DAYS.toMillis(1);
    private final Activity host;
    private final Fragment picker;
    private final MoiView.Channel channel;
    private final PackageManager pm;
    private final SharedPreferences prefs;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final File cache;
    private final String current;
    private final String action;
    private String phase="idle";
    private GitHubRelease release;
    private boolean running, closed, waiting, receiverActive;
    private int percent, sessionId=-1;
    private volatile Future<?> job;

    Updates(Activity host,Fragment picker,MoiView.Channel channel) {
        this.host=host;this.picker=picker;this.channel=channel;
        pm=host.getPackageManager();
        prefs=host.getSharedPreferences("updates",Context.MODE_PRIVATE);
        cache=new File(host.getCacheDir(),"spool-update.apk");
        action=host.getPackageName()+".UPDATE."+UUID.randomUUID();
        PackageInfo installed;
        try {
            installed=pm.getPackageInfo(host.getPackageName(),0);
            current=installed.versionName;
        }
        catch(PackageManager.NameNotFoundException e){throw new IllegalStateException(e);}
        if(current==null)return;
        if(recordVersion(prefs,installed))IO.execute(cache::delete);
        emit(false);
        // Local notes work even when network updates are disabled.
        if(current.equals(prefs.getString("newsPending","")))channel.emit("news",current);
        ui.postDelayed(this::automatic,1800);
    }
    // 1.7 and 1.8 already wrote "installed". Preserve an outstanding dialog
    // across activity recreation, and avoid announcing fresh installs or downgrades.
    static boolean recordVersion(SharedPreferences prefs,PackageInfo installed){
        String current=installed.versionName, previous=prefs.getString("installed","");
        if(current==null || current.equals(previous))return false;
        boolean upgrade=false;
        if(previous.isEmpty()){
            // Older versions predate the GitHub updater.
            upgrade=installed.firstInstallTime>0 && installed.lastUpdateTime>installed.firstInstallTime;
        }else{
            try{upgrade=GitHubRelease.newer(current,previous);}
            catch(IOException ignored){}
        }
        SharedPreferences.Editor change=prefs.edit().putString("installed",current).remove("checked");
        if(upgrade)change.putString("newsPending",current);
        else change.remove("newsPending");
        change.apply();
        return true;
    }
    static void dismissNews(SharedPreferences prefs,String version){
        if(version!=null && version.equals(prefs.getString("newsPending","")))
            prefs.edit().remove("newsPending").apply();
    }
    private boolean enabled(){return prefs.getBoolean("enabled",true);}
    private void emit(boolean prompt) {
        if(closed)return;
        channel.emit("release", new JSONArray().put(phase).put(current)
            .put(release==null?"":release.version)
            .put(release==null?"":String.format(Locale.ROOT,"%.1f MB",release.size/1000000.0))
            .put(percent).put(enabled()).put(prompt).toString());
    }
    private void finish(String state,boolean prompt){
        running=false;phase=state;emit(prompt);
    }
    void automatic() {
        long elapsed=System.currentTimeMillis()-prefs.getLong("checked",0);
        if(current!=null && !closed && enabled() && !running && (elapsed<0 || elapsed>=DAY))check(true);
    }
    void command(String cmd){
        if("news-seen".equals(cmd)){
            dismissNews(prefs,current);
        }else if("update-auto".equals(cmd)){
            prefs.edit().putBoolean("enabled",!enabled()).apply();
            emit(false);
        }else if(!running){
            if("update-check".equals(cmd))check(false);
            if("update-install".equals(cmd) && release!=null){
                running=true;phase="installing";emit(false);
                prepare(release,true);
            }
        }
    }
    private void post(Runnable work){
        ui.post(()->{if(!closed)work.run();});
    }
    private void check(boolean automatic){
        running=true;phase="checking";percent=0;emit(false);
        job=IO.submit(()->{
            try{
                GitHubRelease next=GitHubRelease.latest(current);
                boolean unmetered=!host.getSystemService(ConnectivityManager.class).isActiveNetworkMetered();
                boolean local=next!=null && next.matches(cache);
                if(next==null)cache.delete();
                post(()->{
                    release=next;
                    prefs.edit().putLong("checked",System.currentTimeMillis()).apply();
                    if(next==null)finish("latest",false);
                    else if(local || (unmetered && enabled())){
                        phase="fetching";emit(false);prepare(next,false);
                    }else finish("available",automatic && enabled());
                });
            }catch(Exception e){
                post(()->{
                    if(automatic)prefs.edit().putLong("checked",System.currentTimeMillis()-DAY+3600000).apply();
                    finish("offline",false);
                });
            }
        });
    }

    private static Signature[] signers(PackageInfo p){
        if(Build.VERSION.SDK_INT>=28)return p.signingInfo==null?null:p.signingInfo.getApkContentsSigners();
        return p.signatures;
    }
    static boolean sameApp(PackageInfo app,PackageInfo apk,String version){
        if(apk==null || !app.packageName.equals(apk.packageName) || !version.equals(apk.versionName)
            || apk.applicationInfo==null || apk.applicationInfo.minSdkVersion>Build.VERSION.SDK_INT)return false;
        if(Build.VERSION.SDK_INT>=28 ? apk.getLongVersionCode()<=app.getLongVersionCode()
                : apk.versionCode<=app.versionCode)return false;
        Signature[] installed=signers(app), incoming=signers(apk);
        return installed!=null && installed.length>0 && Arrays.equals(installed,incoming);
    }

    private void verify(GitHubRelease item) throws Exception {
        if(!item.matches(cache))throw new SecurityException();
        int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
        if(!sameApp(pm.getPackageInfo(host.getPackageName(),flags),
                pm.getPackageArchiveInfo(cache.getPath(),flags),item.version))throw new SecurityException();
    }

    private void prepare(GitHubRelease item,boolean install) {
        job=IO.submit(()->{
            try{
                if(!item.matches(cache)){
                    cache.delete();
                    item.download(cache,n->post(()->{percent=n;emit(false);}));
                }
                verify(item);
                post(()->{
                    percent=100;
                    if(!install){finish("ready",enabled());return;}
                    try{
                        if(pm.canRequestPackageInstalls())install(item);
                        else{
                            waiting=true;
                            picker.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:"+host.getPackageName())),SETTINGS);
                        }
                    }catch(Exception e){waiting=false;finish("permission",false);}
                });
            }catch(SecurityException e){
                cache.delete();post(()->finish("invalid",false));
            }catch(Exception e){
                cache.delete();post(()->finish("failed",false));
            }
        });
    }

    void settingsResult(){
        if(!waiting || closed)return;
        waiting=false;
        try{
            if(pm.canRequestPackageInstalls()){install(release);return;}
        }catch(Exception ignored){}
        finish("permission",false);
    }

    private final BroadcastReceiver result=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){
            if(!action.equals(intent.getAction()) || sessionId<0 ||
                intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID,-1)!=sessionId)return;
            int status=intent.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
            if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
                Intent confirm=intent.getParcelableExtra(Intent.EXTRA_INTENT);
                try{
                    if(confirm==null)throw new IllegalStateException();
                    host.startActivity(confirm);
                    return;
                }catch(Exception e){clearReceiver();finish("failed",false);return;}
            }
            clearReceiver();
            if(status==PackageInstaller.STATUS_SUCCESS){cache.delete();finish("latest",false);}
            else finish(status==PackageInstaller.STATUS_FAILURE_ABORTED?"cancelled":"failed",false);
        }
    };
    private void clearReceiver(){
        if(receiverActive){host.unregisterReceiver(result);receiverActive=false;}
        sessionId=-1;
    }
    private void install(GitHubRelease item) {
        IntentFilter filter=new IntentFilter(action);
        if(Build.VERSION.SDK_INT>=33)host.registerReceiver(result,filter,Context.RECEIVER_NOT_EXPORTED);
        else host.registerReceiver(result,filter);
        receiverActive=true;
        PackageInstaller installer=pm.getPackageInstaller();
        job=IO.submit(()->{
            int id=-1;
            try{
                // Recheck after returning from Settings. The cache can be evicted at any time.
                verify(item);
                PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(
                    PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                params.setAppPackageName(host.getPackageName());
                params.setSize(item.size);
                if(Build.VERSION.SDK_INT>=31)params.setRequireUserAction(
                    PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
                id=installer.createSession(params);
                final int pending=id;
                try(PackageInstaller.Session session=installer.openSession(id)){
                    try(InputStream in=new FileInputStream(cache);
                        OutputStream out=session.openWrite("base.apk",0,item.size)){
                        byte[] buf=new byte[65536];
                        for(int n;(n=in.read(buf))!=-1;)out.write(buf,0,n);
                        session.fsync(out);
                    }
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                    ui.post(()->{
                        if(closed){IO.execute(()->abandon(installer,pending));return;}
                        sessionId=pending;
                        int flags=PendingIntent.FLAG_UPDATE_CURRENT;
                        if(Build.VERSION.SDK_INT>=31)flags|=PendingIntent.FLAG_MUTABLE;
                        Intent callback=new Intent(action).setPackage(host.getPackageName());
                        PendingIntent pi=PendingIntent.getBroadcast(host,pending,callback,flags);
                        IO.execute(()->{
                            try(PackageInstaller.Session ready=installer.openSession(pending)){
                                ready.commit(pi.getIntentSender());
                            }catch(Exception e){
                                abandon(installer,pending);post(()->{clearReceiver();finish("failed",false);});
                            }
                        });
                    });
                }
            }catch(Exception e){
                if(id>=0)abandon(installer,id);
                post(()->{clearReceiver();finish("failed",false);});
            }
        });
    }
    private static void abandon(PackageInstaller p,int id){
        try{p.abandonSession(id);}catch(Exception ignored){}
    }
    void close(){
        closed=true;
        if(job!=null)job.cancel(true);
        clearReceiver();
    }
}
