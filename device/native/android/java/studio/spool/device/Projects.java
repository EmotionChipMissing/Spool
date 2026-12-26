package studio.spool.device;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.util.Base64;
import org.json.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import android.graphics.Typeface;

/** Only data and inline PNGs cross the app boundary. Never open a path from an import. */
final class Projects {
    static final int LIMIT=64*1024*1024;
    static String read(InputStream source,int limit)throws IOException{
        return new String(bytes(source,limit),StandardCharsets.UTF_8);
    }
    static byte[] bytes(InputStream source,int limit)throws IOException{
        if(source==null)throw new IOException();
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        byte[] chunk=new byte[32768];
        for(int n;(n=source.read(chunk))!=-1;){
            if(data.size()+n>limit)throw new IOException("File too large");
            data.write(chunk,0,n);
        }
        return data.toByteArray();
    }
    static void need(boolean ok)throws IOException{if(!ok)throw new IOException("Invalid project");}
    static int number(JSONArray a,int field,int lo,int hi)throws Exception{
        Object o=a.get(field);int n=a.getInt(field);
        need(o instanceof Number&&n==a.getDouble(field)&&n>=lo&&n<=hi);return n;
    }
    static void validate(JSONArray d)throws Exception{
        need(d.length()>=9&&d.length()<=10&&d.get(0) instanceof String&&d.getString(0).length()<=100&&
            d.get(3) instanceof Boolean&&d.get(8) instanceof Boolean&&d.toString().length()<=7600);
        int w=number(d,1,20,80)*8,h=number(d,2,10,150)*8;
        if(d.length()>9)number(d,9,0,7);
        need(!d.getBoolean(3)||w==h);
        JSONArray layers=d.getJSONArray(4);
        need(layers.length()<=100);
        for(int i=0;i<layers.length();i++){
            JSONArray a=layers.getJSONArray(i);
            need(a.length()>=13&&a.length()<=15&&a.get(1) instanceof String&&a.getString(0).matches("text|picture|barcode|qr|art|symbol|shape|arrow|dimension|table|border|ink"));
            int x=number(a,2,0,w),y=number(a,3,0,h);number(a,4,1,w-x);number(a,5,1,h-y);
            int font=number(a,6,0,1000);need(font<44||font==1000);
            for(int j:new int[]{7,8,10})need(a.get(j) instanceof Boolean);
            number(a,9,0,2);number(a,11,0,3);
            if(!Boolean.FALSE.equals(a.get(12))){
                JSONArray crop=a.getJSONArray(12);need(crop.length()==4);
                for(int j=0;j<4;j++)number(crop,j,j<2?0:1,4096);
            }
            if(a.length()>13)number(a,13,0,50);
            if(a.length()==15){
                int[] range={1,1,3,2,2,12,12,12,3,99,99,100,100,0,3,100,100,100,350};
                JSONArray o=a.getJSONArray(14);need(o.length()==range.length);
                for(int j=0;j<range.length;j++)if(j==13)need(o.get(j) instanceof String&&o.getString(j).matches("([a-f0-9]{64})?"));
                else number(o,j,j==15||j==16?-100:j==5||j==6||j==7||j==11||j==12||j==18?1:0,range[j]);
                need(o.getInt(9)+o.getInt(11)<=100&&o.getInt(10)+o.getInt(12)<=100);
            }
            if(a.getString(0).equals("ink")){
                JSONArray paths=new JSONArray(a.getString(1));
                for(int j=0;j<paths.length();j++){
                    JSONArray path=paths.getJSONArray(j);
                    for(int k=0;k<path.length();k++){
                        JSONArray p=path.getJSONArray(k);need(p.length()==2);
                        number(p,0,0,1000);number(p,1,0,1000);
                    }
                }
            }
        }
    }
    static JSONArray parse(Context ctx,String input)throws Exception{
        JSONArray root=new JSONArray(input);need(root.getString(0).equals("Spool")&&number(root,1,1,1)==1);
        String kind=root.getString(2);need(kind.equals("project")||kind.equals("library"));
        JSONArray docs=root.getJSONArray(3);need(docs.length()>0&&docs.length()<=(kind.equals("library")?500:1));
        Map<String,byte[]> pending=new HashMap<>();
        for(int i=0;i<docs.length();i++){
            JSONArray d=docs.getJSONArray(i);d.put(5,"Mine").put(6,0).put(7,"");
            JSONArray ls=d.getJSONArray(4);
            for(int j=0;j<ls.length();j++){
                JSONArray a=ls.getJSONArray(j);if(!"picture".equals(a.optString(0))||"nidec".equals(a.optString(1)))continue;
                String v=a.getString(1);need(v.startsWith("data:image/png;base64,")&&v.length()<24000000);
                byte[] data=Base64.decode(v.substring(22),Base64.DEFAULT);
                BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(data,0,data.length,opts);
                need("image/png".equals(opts.outMimeType)&&opts.outWidth>0&&opts.outHeight>0&&Math.max(opts.outWidth,opts.outHeight)<=4096);
                String name=UUID.randomUUID()+".png";a.put(1,name);pending.put(name,data);
            }
            validate(d);
        }
        for(Map.Entry<String,byte[]> e:pending.entrySet())try(OutputStream s=ctx.openFileOutput(e.getKey(),0)){s.write(e.getValue());}
        return root;
    }
    static void write(Context ctx,JSONArray docs,boolean library,OutputStream output)throws Exception{
        need(docs.length()>0&&docs.length()<=(library?500:1));
        int size=0;
        for(int i=0;i<docs.length();i++){
            JSONArray d=docs.getJSONArray(i);d.put(5,"Mine").put(6,0).put(7,"");
            validate(d);
            JSONArray ls=d.getJSONArray(4);
            for(int j=0;j<ls.length();j++){
                JSONArray a=ls.getJSONArray(j);
                if(!"picture".equals(a.optString(0))||"nidec".equals(a.optString(1)))continue;
                String src=a.getString(1);need(src.matches("[a-f0-9-]+\\.png"));
                try(InputStream f=ctx.openFileInput(src)){
                    String url="data:image/png;base64,"+Base64.encodeToString(bytes(f,17500000),Base64.NO_WRAP);
                    size+=url.length();need(size<LIMIT);a.put(1,url);
                }
            }
        }
        byte[] data=new JSONArray().put("Spool").put(1).put(library?"library":"project").put(docs).toString().getBytes(StandardCharsets.UTF_8);
        need(data.length<=LIMIT);output.write(data);
    }
    static String importFont(Context ctx,InputStream source)throws Exception{
        byte[] data=bytes(source,8388608);
        int tag=java.nio.ByteBuffer.wrap(data).getInt();
        need(tag==0x10000||tag==0x4f54544f);
        StringBuilder key=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))key.append(String.format(Locale.ROOT,"%02x",b&255));
        File file=new File(ctx.getFilesDir(),key+".font");
        if(!file.exists()){
            File tmp=File.createTempFile("face",".tmp",ctx.getCacheDir());
            try{
                Files.write(tmp.toPath(),data);
                // Open only the final file. Typeface may hold a mapped buffer for its lifetime.
                Files.move(tmp.toPath(),file.toPath());
                if(new Typeface.Builder(file).build()==null){file.delete();throw new IOException("Invalid font");}
            }finally{tmp.delete();}
        }
        return key.toString();
    }
}
