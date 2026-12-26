package studio.spool.device;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.json.JSONArray;
import org.moi.scheme.MoiView;

/** Optional, user-supplied IRANSans. ID stays independent of the bundled catalog. */
public final class IranSans implements MoiView {
    static final int ID=1000;
    private static final int MAX_BYTES=8*1024*1024;
    private static File file(Context ctx){return new File(ctx.getFilesDir(),"iransans.font");}
    private static Typeface cached;
    static synchronized Typeface load(Context ctx){
        File f=file(ctx);
        if (!f.isFile()) return null;
        if(cached==null){
            try {cached=new Typeface.Builder(f).build();}
            catch(RuntimeException e){return null;}
        }
        return cached;
    }
    // Read only family / full / PostScript names, never trust the picker filename.
    static boolean matches(byte[] bytes){
        ByteBuffer b=ByteBuffer.wrap(bytes);
        if(bytes.length<12 || (b.getInt(0)!=0x00010000 && b.getInt(0)!=0x4f54544f))return false;
        int n=b.getShort(4)&65535;
        if(n>(bytes.length-12)/16)return false;
        for(int i=0;i<n;i++){
            int pos=12+16*i;
            if(b.getInt(pos)!=0x6e616d65)continue;
            int base=b.getInt(pos+8),len=b.getInt(pos+12);
            if(base<0 || len<6 || base>bytes.length-len)return false;
            int count=b.getShort(base+2)&65535,strings=b.getShort(base+4)&65535;
            if(count>(len-6)/12 || strings>len)return false;
            for(int j=0;j<count;j++){
                int at=base+6+12*j,platform=b.getShort(at)&65535,kind=b.getShort(at+6)&65535;
                if(kind!=1 && kind!=4 && kind!=6 && kind!=16)continue;
                int size=b.getShort(at+8)&65535,off=strings+(b.getShort(at+10)&65535);
                if(size>512 || off>len-size) continue;
                String name=new String(bytes,base+off,size,platform==1 ?
                        StandardCharsets.ISO_8859_1 : StandardCharsets.UTF_16BE);
                String normalized=name.toLowerCase(Locale.ROOT).replaceAll("[\\s_\\-\u200c]","");
                if(normalized.startsWith("iransans") || normalized.startsWith("ایرانسنس"))return true;
            }
        }
        return false;
    }
    static synchronized void install(Context ctx,InputStream input) throws IOException {
        if(input==null)throw new IOException();
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        byte[] chunk=new byte[16384];
        for(int n;(n=input.read(chunk))!=-1;){
            if(data.size()+n>MAX_BYTES)throw new IOException();
            data.write(chunk,0,n);
        }
        byte[] bytes=data.toByteArray();
        if(!matches(bytes))throw new IOException();
        File tmp=File.createTempFile("type-", ".tmp",ctx.getFilesDir());
        try {
            try(FileOutputStream out=new FileOutputStream(tmp)){out.write(bytes);}
            // Typeface may memory-map a file. Move it before opening it, and
            // never replace a face already referenced by a saved document.
            if(load(ctx)!=null)throw new IOException("Already imported");
            File stored=file(ctx);
            java.nio.file.Files.move(tmp.toPath(),stored.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            if(load(ctx)==null){
                stored.delete();
                throw new IOException("Invalid font");
            }
        } finally {tmp.delete();}
    }

    // Moi's canvas loads APK assets. Use a native text row for the private font.
    private TextView row;
    private Channel channel;
    public View mount(Activity owner, Channel sink){
        channel=sink;
        row=new TextView(owner);
        row.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        row.setSingleLine(true);
        row.setHorizontallyScrolling(false);
        row.setEllipsize(TextUtils.TruncateAt.END);
        row.setOnClickListener(v->sink.emit("iran-select",""));
        return row;
    }
    public void update(String data,boolean rtl){
        try {
            JSONArray a=new JSONArray(data);
            Typeface face=load(row.getContext());
            if(face==null){channel.ready(false);return;}
            int pad=Math.round(12*row.getResources().getDisplayMetrics().density);
            row.setPadding(pad,0,pad,0);
            row.setTypeface(face);
            row.getPaint().setFakeBoldText(a.optBoolean(1));
            row.setTextSize(TypedValue.COMPLEX_UNIT_DIP,22);
            row.setTextColor(a.optBoolean(2)?0xfffaf8ff:0xff201c2b);
            row.setText(a.getString(0));
            row.setContentDescription("IRANSans · "+a.getString(0));
            channel.ready(true);
        } catch(Exception e){channel.ready(false);}
    }
    public void close(){row=null;channel=null;}
}
