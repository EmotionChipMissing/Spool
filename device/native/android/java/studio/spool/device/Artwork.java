package studio.spool.device;

import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import java.io.File;
import java.util.Locale;
import org.json.JSONArray;

/** Editor extensions used by the paper, thumbnail and thermal proof. */
final class Artwork {
    static JSONArray style(JSONArray a) {
        JSONArray v=a==null?null:a.optJSONArray(14);
        if(v!=null)return v;
        try{return new JSONArray("[0,0,0,0,0,3,3,3,0,0,0,100,100,\"\",0,0,0,0,180]");}
        catch(Exception ex){throw new AssertionError(ex);}
    }
    static JSONArray edit(JSONArray a)throws Exception {
        if(a.length()<14)a.put(13,a.optInt(6)==3?5:0);
        if(a.length()<15)a.put(14,style(a));
        return a.getJSONArray(14);
    }
    static boolean flag(JSONArray a,int i){return a!=null&&a.optJSONArray(14)!=null&&a.optJSONArray(14).optInt(i)!=0;}
    static String digits(String s,int mode){
        if(mode==0)return s;
        StringBuilder b=new StringBuilder();
        for(char ch:s.toCharArray()){
            int d=Character.digit(ch,10);b.append(d<0?ch:(char)((mode==1?'0':'۰')+d));
        }
        return b.toString();
    }
    static final LruCache<String,Typeface> faces=new LruCache<>(12);
    static Typeface font(Context ctx,String key){
        if(!key.matches("[a-f0-9]{64}"))throw new IllegalArgumentException("Invalid font.");
        Typeface face=faces.get(key);
        if(face==null){
            face=new Typeface.Builder(new File(ctx.getFilesDir(),key+".font")).build();
            if(face==null)throw new IllegalArgumentException("Import the original font or select a replacement.");
            faces.put(key,face);
        }
        return face;
    }
    static void lettering(Raster r,Canvas c,JSONArray a,Paint p,float w,float h,boolean editor){
        JSONArray o=style(a);
        String s=digits(a.optString(1),o.optInt(4));
        int type=o.optInt(2),align=a.optInt(9,1),face=a.optInt(6);
        if(type==1){
            StringBuilder sb=new StringBuilder();
            for(int i=0;i<s.length();){int ch=s.codePointAt(i);if(i>0)sb.append('\n');sb.appendCodePoint(ch);i+=Character.charCount(ch);}
            s=sb.toString();
        }
        if(o.optInt(3)!=0)s=(o.optInt(3)==1?"\u200e":"\u200f")+s;
        if(!o.optString(13).isEmpty())p.setTypeface(font(r.app,o.optString(13)));
        if(type<2){r.text(c,s,w,h,face,a.optBoolean(7),align,p);return;}
        float radius=Math.min(w,h)*.438f;
        double arc=Math.toRadians(o.optInt(18,180));
        int W=Math.max(2,(int)(radius*arc*2)),H=Math.max(2,(int)(radius*.50));
        // The mesh needs a bitmap. Give small curved labels extra samples in
        // the editor without changing their arc, text metrics or proof.
        int scale=editor?Math.max(1,Math.min(4,2048/W)):1;
        Bitmap strip=Bitmap.createBitmap(W*scale,H*scale,Bitmap.Config.ARGB_8888);
        Canvas band=new Canvas(strip);
        if(scale>1)band.scale(scale,scale);
        if(a.optBoolean(8))band.drawColor(Color.BLACK);
        band.translate(W*.026f,H*.06f);
        r.text(band,s,W*.948f,H*.88f,face,a.optBoolean(7),align,p);
        // Keep ligatures and RTL runs together by bending an already shaped line.
        int n=Math.max(12,W/5);
        float[] vertices=new float[4*(n+1)];
        for(int j=0;j<2;j++)for(int i=0;i<=n;i++){
            double angle=(i/(double)n-.5)*arc*(type==3?-1:1);
            double distance=(type==3?1:-1)*(radius-H/4.-1)+(j-.5)*H/2.;
            int off=2*(j*(n+1)+i);
            vertices[off]=w/2-(float)(distance*Math.sin(angle));
            vertices[off+1]=h/2+(float)(distance*Math.cos(angle));
        }
        c.drawBitmapMesh(strip,n,1,vertices,0,null,0,new Paint(Paint.FILTER_BITMAP_FLAG));
    }
    static void extra(Raster r,Canvas c,JSONArray a,Paint p,float w,float h)throws Exception{
        JSONArray o=style(a);String kind=a.getString(0),v=a.getString(1);
        float pen=o.optInt(5,3),d=pen/2;
        p.setStrokeWidth(pen);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        p.setStyle(Paint.Style.STROKE);
        if(kind.equals("border")){
            if(v.equals("Dashed")||v.equals("Dots"))p.setPathEffect(new DashPathEffect(new float[]{v.equals("Dashed")?3*pen:.1f,pen*2.5f},0));
            for(int j=0;j<(v.equals("Ornate")||v.equals("Double")?2:1);j++){
                float b=j==0?d:pen*2.7f,k=Math.min(w,h)*.08f;
                if(o.optInt(8)==1)c.drawOval(b,b,w-b,h-b,p);else c.drawRoundRect(b,b,w-b,h-b,k,k,p);
            }
            if(v.equals("Ornate")){
                p.setStyle(Paint.Style.FILL);
                if(o.optInt(8)==1){
                    for(int i=0;i<4;i++)for(int j=-1;j<=1;j++){
                        double angle=Math.PI*(.25+i*.5)+j*.105;
                        c.drawCircle(w/2+(w/2-2*pen)*(float)Math.cos(angle),
                            h/2+(h/2-2*pen)*(float)Math.sin(angle),pen*(j==0?2:1.2f),p);
                    }
                }else for(float x:new float[]{pen*3,w-pen*3})for(float y:new float[]{pen*3,h-pen*3})c.drawCircle(x,y,pen*2,p);
            }
        }else if(kind.equals("table")){
            int rows=o.optInt(6),cols=o.optInt(7);
            float u=w/cols,t=h/rows,padX=Math.max(pen+1,u*.075f),padY=Math.max(pen+1,t*.11f);
            c.drawRect(d,d,w-d,h-d,p);
            for(int i=1;i<cols;i++)c.drawLine(i*u,0,i*u,h,p);
            for(int i=1;i<rows;i++)c.drawLine(0,i*t,w,i*t,p);
            String[] lines=v.split("\n");
            for(int i=0;i<Math.min(lines.length,rows);i++){
                String[] cells=lines[i].split("\\|");
                for(int j=0;j<Math.min(cols,cells.length);j++){
                    c.save();c.translate(j*u+padX,i*t+padY);
                    r.text(c,cells[j].trim(),Math.max(1,u-2*padX),Math.max(1,t-2*padY),0,i==0,1,new Paint(Paint.ANTI_ALIAS_FLAG));c.restore();
                }
            }
        }else if(kind.equals("ink")){
            JSONArray lines=new JSONArray(v);
            for(int i=0;i<lines.length();i++){
                JSONArray line=lines.getJSONArray(i);Path path=new Path();
                for(int j=0;j<line.length();j++){
                    JSONArray point=line.getJSONArray(j);
                    float x=d+point.getInt(0)*(w-pen)/1000,y=d+point.getInt(1)*(h-pen)/1000;
                    if(j==0)path.moveTo(x,y);else path.lineTo(x,y);
                }
                c.drawPath(path,p);
            }
        }else{
            float k=Math.min(14,Math.min(w/5,h/2)),y=kind.equals("arrow")?h/2:h-k;
            c.drawLine(d,y,w-d,y,p);p.setStyle(Paint.Style.FILL);
            for(int i=0;i<(kind.equals("arrow")?1:2);i++){
                float x=i==0?w:0,z=i==0?w-k:k;Path tri=new Path();
                tri.moveTo(x,y);tri.lineTo(z,y-.64f*k);tri.lineTo(z,y+.64f*k);tri.close();c.drawPath(tri,p);
            }
            if(kind.equals("dimension"))r.text(c,v.isEmpty()?new java.math.BigDecimal(w/8).stripTrailingZeros().toPlainString()+" mm":v,w,Math.max(1,y-k),2,false,1,p);
        }
    }
    static final LruCache<String,Bitmap> processed=new LruCache<String,Bitmap>(4*1024*1024){
        protected int sizeOf(String key,Bitmap b){return b.getAllocationByteCount();}
    };
    static int clip(int v){return Math.max(0,Math.min(255,v));}
    static void tone(int[] pixel,int W,int H,JSONArray o){
        int n=W*H,mode=o.optInt(14);
        int[] g=new int[n],err=new int[n+W+1],ordered={0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5};
        for(int i=0;i<n;i++){
            int p=pixel[i];g[i]=(299*Color.red(p)+587*Color.green(p)+114*Color.blue(p))/1000;
        }
        for(int i=0;i<n;i++){
            int x=i%W,y=i/W,v=g[i];
            int blur=((x==0?v:g[i-1])+(x==W-1?v:g[i+1])+(y==0?v:g[i-W])+(y==H-1?v:g[i+W]))/4;
            int k=clip(128+(v-128)*(100+o.optInt(16))/100+o.optInt(15)+(v-blur)*o.optInt(17)/25);
            if(mode==1)k=k<150?0:255;
            if(mode==2){
                int light=clip(k+err[i]/16);k=light<128?0:255;
                int e=light-k;
                if(x+1<W){err[i+1]+=e*7;err[i+W+1]+=e;}
                if(x>0)err[i+W-1]+=e*3;
                err[i+W]+=e*5;
            }
            if(mode==3)k=k<ordered[(y%4)*4+x%4]*16+8?0:255;
            pixel[i]=Color.argb(Color.alpha(pixel[i]),k,k,k);
        }
    }
    static boolean editedPicture(JSONArray a){
        if(a.optJSONArray(14)==null)return false;
        JSONArray o=style(a);
        for(int j:new int[]{8,9,10,14,15,16,17})if(o.optInt(j)!=0)return true;
        return o.optInt(11)!=100||o.optInt(12)!=100;
    }
    static void picture(Canvas c,Bitmap src,JSONArray a,float w,float h,boolean editor){
        JSONArray o=style(a);float sw=src.getWidth()/100f,sh=src.getHeight()/100f;
        int x=Math.min(src.getWidth()-1,(int)(o.optInt(9)*sw)),y=Math.min(src.getHeight()-1,(int)(o.optInt(10)*sh));
        int iw=Math.max(1,Math.round(o.optInt(11)*sw)),ih=Math.max(1,Math.round(o.optInt(12)*sh));
        float k=Math.min(w/iw,h/ih);
        int W=Math.max(1,Math.round(k*iw)),H=Math.max(1,Math.round(k*ih));
        c.translate((w-W)/2,(h-H)/2);
        clipMask(c,o,W,H);
        // Keep the original samples for a crop or mask. Thermal effects such
        // as ordered dithering still need their individual printer dots.
        if(editor&&o.optInt(14)==0&&o.optInt(15)==0&&o.optInt(16)==0&&o.optInt(17)==0){
            c.drawBitmap(src,new Rect(x,y,x+iw,y+ih),new RectF(0,0,W,H),new Paint(Paint.FILTER_BITMAP_FLAG));
            return;
        }
        String key=a.optString(1)+o.toString()+W+"/"+H;
        Bitmap bmp=processed.get(key);
        if(bmp==null){
            bmp=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
            new Canvas(bmp).drawBitmap(src,new Rect(x,y,x+iw,y+ih),new Rect(0,0,W,H),new Paint(Paint.FILTER_BITMAP_FLAG));
            int[] p=new int[W*H];bmp.getPixels(p,0,W,0,0,W,H);tone(p,W,H,o);bmp.setPixels(p,0,W,0,0,W,H);
            processed.put(key,bmp);
        }
        c.drawBitmap(bmp,0,0,null);
    }
    private static void clipMask(Canvas c,JSONArray o,int W,int H){
        Path path=new Path();
        switch(o.optInt(8)){
            case 1:path.addOval(0,0,W,H,Path.Direction.CW);break;
            case 2:float b=.18f*Math.min(W,H);path.addRoundRect(0,0,W,H,b,b,Path.Direction.CW);break;
            case 3:path.moveTo(W/2f,0);path.lineTo(W,H/2f);path.lineTo(W/2f,H);path.lineTo(0,H/2f);path.close();break;
            default:path.addRect(0,0,W,H,Path.Direction.CW);
        }
        c.clipPath(path);
    }
}
