package studio.spool.host;

import studio.spool.device.RecentWidget;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.*;
import android.os.Build;
import android.provider.Settings;
import java.io.*;
import java.util.Arrays;
import java.util.concurrent.*;
import org.json.JSONArray;
import org.moi.scheme.MoiService;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class Bridge implements MoiService {
    // Android owns the decoding and recovery of SharedPreferences. Moi reads
    // this private snapshot before any UI, update check or printer action.
    public static final class Startup extends ContentProvider {
        @Override public boolean onCreate() {
            snapshot(getContext());
            return true;
        }
        public String getType(Uri uri) { return null; }
        public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
        public android.database.Cursor query(Uri uri, String[] p, String s, String[] a, String o) { throw new UnsupportedOperationException(); }
        public int delete(Uri uri, String s, String[] a) { throw new UnsupportedOperationException(); }
        public int update(Uri uri, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
        private void snapshot(Context context) {
            File dir = new File(context.getFilesDir(), "data");
            File out = new File(dir, "legacy-android.json");
            if (out.exists() || new File(dir, "legacy-done").exists()) return;
            try {
                org.json.JSONObject fields = new org.json.JSONObject();
                for (String store : new String[]{"paper", "updates"}) {
                    for (java.util.Map.Entry<String, ?> pair : context.getSharedPreferences(store, Context.MODE_PRIVATE).getAll().entrySet()) {
                        String key = pair.getKey();
                        boolean keep = store.equals("paper")
                            ? key.startsWith("cal/") || Arrays.asList("history","widgetPin","restore","snap","grid","rulers","last","label").contains(key)
                            : key.equals("enabled") || key.equals("installed");
                        if (keep) fields.put(key, pair.getValue());
                    }
                }
                if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException();
                File temp = new File(dir, "legacy.tmp");
                try (FileOutputStream stream = new FileOutputStream(temp)) {
                    stream.write(fields.toString().getBytes(UTF_8));
                    stream.getFD().sync();
                }
                if (!temp.renameTo(out)) throw new IOException();
            } catch (Exception e) {
                android.util.Log.w("Spool", "Unable to snapshot previous preferences");
            }
        }
    }

    private Activity owner;
    private Channel channel;
    private SharedPreferences prefs;
    private String last;
    private boolean settings;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    public void attach(Activity a, Channel c) {
        owner = a;
        channel = c;
        prefs = a.getSharedPreferences("paper", 0);
    }
    public void update(String value, boolean rtl) {
        if (value.equals(last)) return;
        try {
            JSONArray labels = new JSONArray(value);
            prefs.edit().putString("head",labels.getString(0)).putString("item",labels.getString(1)).apply();
            RecentWidget.refresh(owner);
            last = value;
        } catch (Exception ignored) {}
    }
    public void resume() {
        if (settings) {
            settings = false;
            channel.emit("permission",owner.getPackageManager().canRequestPackageInstalls()?"yes":"no");
        }
        if (prefs.contains("widget") && channel.emit("widget","open"))
            prefs.edit().remove("widget").apply();
        if (prefs.contains("result") && channel.emit("installer",prefs.getString("result","failed")))
            prefs.edit().remove("result").apply();
    }
    public void close() { io.shutdownNow(); }

    // Four binary IPv4 octets and optionally one opaque job. Never retry a write.
    private void sendTcp(byte[] raw, Request request) {
        if (raw.length < 4 || raw.length > 65536) { request.fail("size"); return; }
        try (java.nio.channels.SocketChannel socket = java.nio.channels.SocketChannel.open()) {
            if (!request.active()) return;
            java.net.InetAddress ip = java.net.InetAddress.getByAddress(Arrays.copyOf(raw,4));
            socket.socket().connect(new java.net.InetSocketAddress(ip, 9100), 4000);
            socket.configureBlocking(false);
            java.nio.ByteBuffer data = java.nio.ByteBuffer.wrap(raw,4,raw.length-4);
            long until = android.os.SystemClock.elapsedRealtime()+5000;
            while (data.hasRemaining()) {
                if (!request.active()) return;
                if (android.os.SystemClock.elapsedRealtime() >= until) throw new IOException("timeout");
                if (socket.write(data)==0) Thread.sleep(10);
            }
            socket.socket().shutdownOutput();
            request.succeed(new byte[0]);
        } catch (Exception e) { request.fail("tcp"); }
    }

    public void command(String name, byte[] raw, Request request) {
        try {
            if ("tcp9100".equals(name)) {
                io.execute(() -> sendTcp(raw, request));
            } else if ("sample".equals(name)) {
                io.execute(() -> {
                    try {
                        File source = new File(new String(raw, UTF_8)).getCanonicalFile();
                        if (!source.equals(new File(owner.getFilesDir(),"data/sample.bin").getCanonicalFile()))
                            throw new IOException("Invalid location");
                        android.graphics.Bitmap image;
                        if (Build.VERSION.SDK_INT>=28) {
                            image=android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(source),
                                (reader,info,input)->{
                                    int w=info.getSize().getWidth(), h=info.getSize().getHeight();
                                    if ((long)w*h>80000000L) throw new IllegalArgumentException();
                                    reader.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
                                    float k=Math.min(1f, 1440f/Math.max(w,h));
                                    reader.setTargetSize(Math.max(1,Math.round(w*k)),Math.max(1,Math.round(h*k)));
                                });
                        } else {
                            android.graphics.BitmapFactory.Options o=new android.graphics.BitmapFactory.Options();
                            o.inJustDecodeBounds=true;
                            android.graphics.BitmapFactory.decodeFile(source.getPath(),o);
                            if (o.outWidth<1 || o.outHeight<1 || (long)o.outWidth*o.outHeight>80000000L) throw new IOException();
                            o.inJustDecodeBounds=false;
                            o.inSampleSize=1;
                            while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1440)o.inSampleSize*=2;
                            image=android.graphics.BitmapFactory.decodeFile(source.getPath(),o);
                        }
                        if(image==null)throw new IOException();
                        try(FileOutputStream file=new FileOutputStream(source+".png")) {
                            if(!image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,file))throw new IOException();
                        } finally {image.recycle();}
                        request.succeed(new byte[0]);
                    } catch(Exception | OutOfMemoryError ex) {request.fail("invalid image");}
                });
            } else if ("pair".equals(name)) {
                owner.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
                request.succeed(new byte[0]);
            } else if ("resume".equals(name)) {
                resume();
                request.succeed(new byte[0]);
            } else if ("cost".equals(name)) {
                ConnectivityManager network = (ConnectivityManager)owner.getSystemService(Context.CONNECTIVITY_SERVICE);
                request.succeed((network.isActiveNetworkMetered()?"metered":"free").getBytes(UTF_8));
            } else if ("verify".equals(name) || "install".equals(name)) {
                io.execute(() -> {
                    try {
                        JSONArray target = new JSONArray(new String(raw,UTF_8));
                        File file = new File(target.getString(0)).getCanonicalFile();
                        if (!file.getName().equals("upgrade.apk") ||
                            !file.getPath().startsWith(owner.getApplicationInfo().dataDir+File.separator))
                            throw new IOException("Invalid location");
                        verify(file,target.getString(1),target.getString(2));
                        if (!request.active()) return;
                        if ("verify".equals(name)) request.succeed("ready".getBytes(UTF_8));
                        else if (!owner.getPackageManager().canRequestPackageInstalls()) {
                            channel.onUi(() -> {
                                try {
                                    if (!request.active()) return;
                                    owner.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                        Uri.parse("package:"+owner.getPackageName())));
                                    settings = true;
                                    request.succeed("permission".getBytes(UTF_8));
                                } catch (Exception e) { request.fail("permission"); }
                            });
                        } else install(file,request);
                    } catch (Exception e) { request.fail("invalid"); }
                });
            } else request.fail("unsupported");
        } catch (Exception e) { request.fail("unavailable"); }
    }

    private static Signature[] signatures(PackageInfo app) {
        return Build.VERSION.SDK_INT>=28 ? app.signingInfo.getApkContentsSigners() : app.signatures;
    }
    private void verify(File file,String version,String digest) throws Exception {
        PackageManager pm = owner.getPackageManager();
        int flags = Build.VERSION.SDK_INT>=28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo here = pm.getPackageInfo(owner.getPackageName(),flags);
        PackageInfo next = pm.getPackageArchiveInfo(file.getPath(),flags);
        if (next==null || !here.packageName.equals(next.packageName) || !version.equals(next.versionName)
            || (Build.VERSION.SDK_INT>=28 ? next.getLongVersionCode()<=here.getLongVersionCode() : next.versionCode<=here.versionCode)
            || signatures(here).length==0 || !Arrays.equals(signatures(here),signatures(next)))
            throw new IOException("Invalid package");
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        try (InputStream stream=new FileInputStream(file)) {
            byte[] buf = new byte[65536];
            for (int n;(n=stream.read(buf))>0;) md.update(buf,0,n);
        }
        StringBuilder sha=new StringBuilder();
        for(byte b:md.digest()) sha.append(String.format(java.util.Locale.ROOT,"%02x",b & 255));
        if(!sha.toString().equals(digest)) throw new IOException("Checksum mismatch");
    }
    private void install(File file,Request request) throws Exception {
        PackageInstaller pm = owner.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(owner.getPackageName());
        params.setSize(file.length());
        int id = pm.createSession(params);
        try (PackageInstaller.Session session = pm.openSession(id)) {
            try (InputStream in = new FileInputStream(file);
                 OutputStream out = session.openWrite("base.apk",0,file.length())) {
                byte[] buf = new byte[65536];
                for(int n;(n=in.read(buf))>0;){
                    if(!request.active()) throw new IOException("Cancelled");
                    out.write(buf,0,n);
                }
                session.fsync(out);
            }
            Intent result = new Intent(owner,Result.class);
            PendingIntent callback = PendingIntent.getBroadcast(owner,id,result,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT>=31 ? PendingIntent.FLAG_MUTABLE : 0));
            session.commit(callback.getIntentSender());
            request.succeed("installing".getBytes(UTF_8));
        } catch(Exception e) { pm.abandonSession(id); throw e; }
    }
    public static final class Result extends BroadcastReceiver {
        public void onReceive(Context ctx,Intent i) {
            int state=i.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
            if(state==PackageInstaller.STATUS_SUCCESS) return;
            if(state==PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent next=i.getParcelableExtra(Intent.EXTRA_INTENT);
                if(next!=null) {
                    try { ctx.startActivity(next.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; }
                    catch(RuntimeException ignored) {}
                }
            }
            ctx.getSharedPreferences("paper",0).edit().putString("result",
                state==PackageInstaller.STATUS_FAILURE_ABORTED?"cancelled":"failed").apply();
        }
    }
}
