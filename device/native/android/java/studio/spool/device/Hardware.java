package studio.spool.device;

import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.*;
import android.view.Window;
import android.view.WindowManager;
import org.json.JSONArray;
import org.moi.scheme.MoiService;
import java.io.*;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Single serialized Bluetooth writer. Permission and picker results stay in
 * Android's activity lifecycle. No printer operation runs in a view painter. */
@SuppressWarnings("deprecation")
public final class Hardware implements MoiService {
    private static final UUID SPP=UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");
    private static String lastRequest="";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final AtomicBoolean busy=new AtomicBoolean();
    private volatile BluetoothSocket link;
    private volatile boolean cancel;
    private volatile CompletableFuture<Integer> pendingRead;
    private Activity activity;
    private Channel channel;
    private BluetoothAdapter bt;
    private SharedPreferences prefs;
    private Picker picker;
    private Updates updates;
    private Studio studio;
    private volatile String address="",model="";
    private Bitmap export;
    private boolean registered;
    private android.view.ViewTreeObserver.OnGlobalFocusChangeListener inputFocus;

    private void useKeyboardInsets() {
        Window window = activity.getWindow();
        // Keep ownership of keyboard avoidance with the layout, including
        // focus changes to the platform's hidden text input proxy.
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
    }
    private void send(String event,String data){channel.emit(event,data);}
    private void state(){
        String pending=prefs.getString("restore","");
        send("state",new JSONArray().put(address).put(pending).put(prefs.getString("last",""))
            .put(model).put(prefs.getString("label","")).put(PrinterProfile.detect(model)).toString());
    }
    private void error(String msg){send("fault",msg);}
    private final BroadcastReceiver receiver=new BroadcastReceiver(){
        public void onReceive(Context ctx,Intent i){
            String action=i.getAction();
            if(BluetoothDevice.ACTION_FOUND.equals(action)) found(i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE));
            if(BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action))send("scanned","");
            if(BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)&&i.getIntExtra(BluetoothAdapter.EXTRA_STATE,0)==BluetoothAdapter.STATE_OFF)disconnect();
        }
    };
    public void attach(Activity a, Channel sink){
        activity=a;channel=sink;bt=BluetoothAdapter.getDefaultAdapter();
        if(Build.VERSION.SDK_INT>=30) {
            inputFocus=(old,next)->{
                if(next!=null) {
                    useKeyboardInsets();
                    next.post(()->{if(sink.alive())useKeyboardInsets();});
                }
            };
            a.getWindow().getDecorView().getViewTreeObserver().addOnGlobalFocusChangeListener(inputFocus);
            useKeyboardInsets();
        }
        prefs=a.getSharedPreferences("paper",Context.MODE_PRIVATE);
        FragmentManager fm=a.getFragmentManager();
        picker=(Picker)fm.findFragmentByTag("spool-picker");
        if(picker==null){picker=new Picker();fm.beginTransaction().add(picker,"spool-picker").commitNowAllowingStateLoss();}
        picker.owner=this;
        IntentFilter f=new IntentFilter(BluetoothDevice.ACTION_FOUND);
        f.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        f.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        if(Build.VERSION.SDK_INT>=33)a.registerReceiver(receiver,f,Context.RECEIVER_EXPORTED);
        else a.registerReceiver(receiver,f);
        registered=true;state();
        if(IranSans.load(a)!=null)send("iran-ready","");
        studio=new Studio(a,picker,prefs,sink);updates=new Updates(a,picker,sink);ui.postDelayed(this::widget,400);
    }
    void found(BluetoothDevice d){
        if(d==null)return;
        try{
            String name=d.getName();
            if(name==null || name.isEmpty())return;
            if(name.startsWith("Q198"))name="Phomemo M220";
            name=name.replaceAll("[\\p{Cntrl}]"," ").trim();
            if(name.isEmpty()||!BluetoothAdapter.checkBluetoothAddress(d.getAddress()))return;
            send("device",new JSONArray().put(name).put(d.getAddress()).put(d.getBondState()==BluetoothDevice.BOND_BONDED)
                .put(PrinterProfile.detect(name)).toString());
        }catch(SecurityException ignored){}
    }
    private String reconnect;
    private PrinterProfile requestedProfile;
    void scan(){
        if(bt==null){error("No Bluetooth adapter found.");return;}
        String[] permissions=Build.VERSION.SDK_INT>=31?
            new String[]{Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT}:
            new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION};
        for(String p:permissions) if(activity.checkSelfPermission(p)!=PackageManager.PERMISSION_GRANTED){
            picker.requestPermissions(permissions,12);return;
        }
        if(!bt.isEnabled()){error("Turn on Bluetooth, then try Find printer again.");return;}
        if(reconnect!=null){
            final String addr=reconnect;reconnect=null;
            final PrinterProfile selected=requestedProfile;
            work("connect",()->connect(addr,selected));return;
        }
        for(BluetoothDevice d:bt.getBondedDevices())found(d);
        if(!bt.isDiscovering()&&!bt.startDiscovery())error("Discovery unavailable. Check Bluetooth and location settings.");
    }
    void stopScan(){try{if(bt!=null&&bt.isDiscovering())bt.cancelDiscovery();}catch(SecurityException ignored){}}
    void disconnect(){
        BluetoothSocket old=link;link=null;address="";model="";
        if(old!=null)try{old.close();}catch(IOException ignored){}
        state();
    }
    void connect(String addr,PrinterProfile selected) throws Exception {
        stopScan();disconnect();
        BluetoothDevice d=bt.getRemoteDevice(addr);
        String known=d.getName();
        if(known!=null)selected.checkFamily(known);
        BluetoothSocket socket=d.getBondState()==BluetoothDevice.BOND_BONDED?
            d.createRfcommSocketToServiceRecord(SPP):d.createInsecureRfcommSocketToServiceRecord(SPP);
        link=socket;
        Runnable timeout=()->{if(link==socket&&!socket.isConnected())disconnect();};
        ui.postDelayed(timeout,17000);
        try{
            socket.connect();Thread.sleep(250);
            if(link!=socket || !channel.alive()) throw new IOException();
            String name=d.getName();
            model=name==null?"Bluetooth device":name.replaceAll("[\\p{Cntrl}]"," ").trim();
            selected.checkFamily(model);
            if(model.startsWith("Q198"))model="Phomemo M220";
            address=addr; prefs.edit().putString("last",addr).putString("label",model).apply(); state();
            new Thread(()->read(socket),"Spool status").start();
        }catch(Exception e){disconnect();throw e;}
        finally{ui.removeCallbacks(timeout);}
    }
    void read(BluetoothSocket s){
        try{
            InputStream in=s.getInputStream();
            byte[] buf=new byte[512];int n;
            M220.Reply parser=new M220.Reply();
            while((n=in.read(buf))!=-1&&link==s){
                StringBuilder hex=new StringBuilder();
                for(int i=0;i<n;i++){
                    if(i<14){if(i>0)hex.append(' '); hex.append(String.format(java.util.Locale.ROOT,"%02X",buf[i]&255));}
                    int value=parser.push(buf[i]);
                    CompletableFuture<Integer> q=pendingRead;
                    if(q!=null && value>=0)q.complete(value);
                }
                send("reply",hex.toString());
            }
        }catch(IOException ignored){}
        finally{channel.onUi(()->{if(link==s){disconnect();error("Connection lost. Check the printer before retrying.");}});}
    }
    void write(byte[] packet) throws Exception {
        BluetoothSocket s=link;
        if(s==null||!s.isConnected())throw new IOException();
        OutputStream out=s.getOutputStream();
        Runnable timeout=()->{if(link==s)disconnect();};
        ui.postDelayed(timeout,20000);
        try{
            for(int i=0;i<packet.length;i+=256){
                out.write(packet,i,Math.min(256,packet.length-i));out.flush();Thread.sleep(16);
            }
        }finally{ui.removeCallbacks(timeout);}
    }
    int mode() throws Exception {
        for(int i=0;i<2;i++){
            pendingRead=new CompletableFuture<>();
            try{write(M220.mode(M220.QUERY));return pendingRead.get(1100,TimeUnit.MILLISECONDS);}
            catch(TimeoutException ignored){}finally{pendingRead=null;}
        }
        throw new IllegalStateException("No paper mode reply. Reconnect and verify the display.");
    }
    void gap(String addr) throws Exception{
        if(addr.isEmpty()||!addr.equals(address)||!addr.equals(prefs.getString("restore","")))
            throw new IllegalStateException("Reconnect the same printer to restore Gap.");
        write(M220.mode(M220.GAP));Thread.sleep(250);
        if(mode()!=M220.GAP || !address.equals(addr))throw new IllegalStateException("Gap unconfirmed. Restore Gap again.");
        if(!prefs.edit().remove("restore").commit())throw new IOException();
        state();
    }
    void begin() throws Exception{
        String addr=address;
        if(!model.matches("(?i)^(Q198.*|(?:Phomemo[ -]+)?M220\\b.*)$"))throw new IllegalStateException("Recovery requires an M220.");
        if(addr.isEmpty()||prefs.contains("restore")||mode()!=M220.GAP||!addr.equals(address))
            throw new IllegalStateException("Start with the connected M220 in Gap mode.");
        if(!prefs.edit().putString("restore",addr).commit())throw new IOException();
        state();
        try{
            write(M220.mode(M220.CONTINUOUS));Thread.sleep(250);
            if(mode()!=M220.CONTINUOUS)throw new IllegalStateException("Could not confirm Continuous.");
        }catch(Exception e){gap(addr);throw e;}
    }
    void print(JSONArray args) throws Exception{
        if(prefs.contains("restore"))throw new IllegalStateException("Restore Gap before printing.");
        final BluetoothSocket printer = link;
        int[] written={0};int count;
        try{count = LabelQueue.run(activity,model,args,()->cancel,new LabelQueue.Writer(){
            public void write(byte[] job, int number) throws Exception {
                if(printer==null || link!=printer || prefs.contains("restore"))throw new IOException();
                Hardware.this.write(job);
                written[0]=number;send("progress",String.valueOf(number));
            }
            public void between() throws InterruptedException {Thread.sleep(1200);}
        });}finally{if(written[0]>0)studio.record(args,written[0]);}
        send("sent",String.valueOf(count));
    }
    interface Task {void run() throws Exception;}
    void work(String op,Task task){
        if(!busy.compareAndSet(false,true)){error("Wait for the current operation to finish.");return;}
        cancel=false;
        worker.execute(()->{
            try{task.run();busy.set(false);send("done",op);}
            catch(Exception e){
                busy.set(false);
                state();
                error((e instanceof IllegalArgumentException||e instanceof IllegalStateException)&&e.getMessage()!=null?e.getMessage():
                    op.equals("print")?"Transmission interrupted. Inspect the label before retrying.":
                    op.equals("import-iran")?"Choose an IRANSans TTF or OTF file (up to 8 MB).":
                    op.equals("open")||op.equals("export")?"File unavailable. Choose a different image or location.":
                    "Could not reach the printer. Check Bluetooth and reconnect.");
            }
        });
    }
    public void update(String command,boolean rtl){
        try{
            JSONArray j=new JSONArray(command);
            String key=j.getString(0),op=j.getString(1);
            if(op.isEmpty()||key.equals(lastRequest))return;
            lastRequest=key;
            switch(op){
                case "workshop":studio.open(j.getString(2));break;
                case "news-seen":
                case "update-check":case "update-auto":case "update-install":updates.command(op);break;
                case "scan":reconnect=null;scan();break;
                case "stop":stopScan();send("scanned","");break;
                case "connect":
                    JSONArray target=j.getJSONArray(2);
                    requestedProfile=PrinterProfile.from(target.getString(1));
                    reconnect=target.getString(0);scan();break;
                case "disconnect":disconnect();send("done",op);break;
                case "forget":prefs.edit().remove("last").remove("label").apply();state();send("done",op);break;
                case "begin":work(op,this::begin);break;
                case "restore":work(op,()->gap(address));break;
                case "print":work(op,()->print(j.getJSONArray(2)));break;
                case "cancel":cancel=true;break;
                case "import-iran":
                    picker.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),12);break;
                case "open":
                    picker.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),10);break;
                case "export":
                    export=Raster.proof(activity,j.getJSONArray(2)).image;
                    picker.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("image/png")
                        .putExtra(Intent.EXTRA_TITLE,"Spool.png"),11);break;
            }
        }catch(Exception e){error(e instanceof IllegalArgumentException?e.getMessage():"Unable to start. Check app permissions.");}
    }
    void importImage(Uri uri) throws Exception{
        ContentResolver cr=activity.getContentResolver();
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
        try(InputStream s=cr.openInputStream(uri)){BitmapFactory.decodeStream(s,null,o);}
        if(o.outWidth<=0||o.outHeight<=0)throw new IOException();
        o.inJustDecodeBounds=false;
        while(Math.max(o.outWidth,o.outHeight)/Math.max(1,o.inSampleSize)>2048)o.inSampleSize=Math.max(1,o.inSampleSize)*2;
        Bitmap image;
        try(InputStream s=cr.openInputStream(uri)){image=BitmapFactory.decodeStream(s,null,o);}
        if(image==null)throw new IOException();
        try(InputStream s=cr.openInputStream(uri)){
            int orientation=new ExifInterface(s).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);
            Matrix m=new Matrix();
            if(orientation==3||orientation==4)m.postRotate(180);
            if(orientation==5||orientation==6)m.postRotate(90);
            if(orientation==7||orientation==8)m.postRotate(270);
            if(orientation==2||orientation==4||orientation==5||orientation==7)m.postScale(-1,1);
            image=Bitmap.createBitmap(image,0,0,image.getWidth(),image.getHeight(),m,true);
        }catch(IOException ignored){}
        String name=UUID.randomUUID()+".png";
        try(OutputStream out=activity.openFileOutput(name,Context.MODE_PRIVATE)){
            if(!image.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();
        }
        send("image",new JSONArray().put(name).put(image.getWidth()).put(image.getHeight()).toString());
    }
    public static final class Picker extends Fragment {
        Hardware owner;
        public void onRequestPermissionsResult(int code,String[] p,int[] result){
            if(owner==null)return;
            if(result.length==p.length&&result.length>0){
                for(int r:result)if(r!=PackageManager.PERMISSION_GRANTED){owner.error("Allow Bluetooth discovery in app permissions.");return;}
                try{owner.scan();}catch(SecurityException ex){owner.error("Check Bluetooth permissions.");}
            }else owner.error("Permission request cancelled.");
        }
        public void onActivityResult(int request,int result,Intent data){
            Hardware h=owner;if(h==null)return;
            if(request>=70&&request<=73){h.studio.result(request,result,data);return;}
            if(request==Updates.SETTINGS){h.updates.settingsResult();return;}
            Bitmap image=h.export;h.export=null;
            if(result!=Activity.RESULT_OK||data==null||data.getData()==null){h.send("done","dismiss");return;}
            Uri uri=data.getData();
            if(request==12)h.work("import-iran",()->{
                try(InputStream in=h.activity.getContentResolver().openInputStream(uri)){
                    IranSans.install(h.activity,in);
                }catch(RuntimeException error){throw new IOException(error);}
                h.send("iran-ready","");
            });
            else if(request==10)h.work("open",()->h.importImage(uri));
            else h.work("export",()->{
                try(OutputStream stream=h.activity.getContentResolver().openOutputStream(uri,"wt")){
                    if(image==null||stream==null||!image.compress(Bitmap.CompressFormat.PNG,100,stream))throw new IOException();
                }
            });
        }
    }
    void widget(){
        if(prefs!=null&&prefs.contains("widget")){
            long time=prefs.getLong("widget",0);
            prefs.edit().remove("widget").apply();
            if(Math.abs(System.currentTimeMillis()-time)<60000)send("widget","");
        }
    }
    public void resume(){widget();if(updates!=null)updates.automatic();}
    public void close(){
        if(studio!=null)studio.close();
        if(updates!=null)updates.close();
        if(inputFocus!=null)activity.getWindow().getDecorView().getViewTreeObserver().removeOnGlobalFocusChangeListener(inputFocus);
        if(picker!=null&&picker.owner==this)picker.owner=null;
        if(registered)activity.unregisterReceiver(receiver);
        cancel=true;stopScan();disconnect();worker.shutdownNow();ui.removeCallbacksAndMessages(null);
    }
}
