package studio.spool.device;

import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.io.*;
import java.util.EnumMap;
import org.json.JSONArray;

/** Label coordinates are printer dots. All output paths use this compositor. */
final class Raster {
    final Context app;
    final int width,height,finish;
    final boolean round;
    final JSONArray layers;
    Bitmap image;
    // Keep barcode matrices local to the current document during gestures.
    private final LruCache<String,BitMatrix> symbols=new LruCache<>(12);
    byte[] packet;
    String problem;
    boolean smallText;
    private static final Typeface[] fonts = new Typeface[FontCatalog.FILES.length];
    private static final java.util.regex.Pattern fractions=java.util.regex.Pattern.compile("[¼½¾⅐-⅞]");
    private static final LruCache<String,Bitmap> images=new LruCache<String,Bitmap>(16*1024*1024){
        protected int sizeOf(String key,Bitmap b){return b.getAllocationByteCount();}
    };
    Raster(Context ctx,JSONArray design){
        app=ctx.getApplicationContext();
        width=design.optInt(1)*8;
        height=design.optInt(2)*8;
        round=design.optBoolean(3);
        finish=design.optInt(9,0);
        layers=design.optJSONArray(4);
        if(width<160 || width>640 || height<80 || height>1200 || layers==null || (round && width!=height))
            throw new IllegalArgumentException("Invalid label size");
    }
    static synchronized Typeface face(Context ctx,int n){
        if(n==IranSans.ID){
            Typeface imported=IranSans.load(ctx);
            if(imported==null)throw new IllegalArgumentException("Import IRANSans before printing.");
            return imported;
        }
        if(n<0 || n>=fonts.length)n=0;
        if(fonts[n]==null)fonts[n]=Typeface.createFromAsset(ctx.getAssets(),"content/fonts/"+FontCatalog.FILES[n]);
        return fonts[n];
    }
    Bitmap bitmap(String name) throws IOException {
        Bitmap b=images.get(name);
        if(b==null){
            if(name.equals("nidec")){
                try(InputStream f=app.getAssets().open("content/nidec.png")){b=BitmapFactory.decodeStream(f);}
            }else if(name.matches("[a-f0-9-]+\\.png")){
                b=BitmapFactory.decodeFile(new File(app.getFilesDir(),name).getPath());
            }
            if(b==null) throw new IOException("Image unavailable");
            images.put(name,b);
        }
        return b;
    }
    // config = [surface, document, selection, night, threshold, dither, flip, fed, zoom, profile]
    void paint(JSONArray config) {
        boolean proof="proof".equals(config.optString(0));
        packet=null;
        // Keep document coordinates at 8 units/mm. Render directly into
        // the printer grid so the 300 dpi proof retains vector detail.
        PrinterProfile spec=proof?PrinterProfile.from(config.optString(9,"M220")):PrinterProfile.P220;
        int pw=spec.pixels(width/8), ph=spec.pixels(height/8);
        if(image==null || image.getWidth()!=pw || image.getHeight()!=ph)
            image=Bitmap.createBitmap(pw,ph,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(image);
        c.drawColor(Color.WHITE);
        if(pw!=width)c.scale(pw/(float)width,ph/(float)height);
        if(proof&&!config.optBoolean(11)){
            android.content.SharedPreferences prefs=app.getSharedPreferences("paper",0);
            String key=Studio.calKey(config);
            c.translate(prefs.getInt(key+"x",0),prefs.getInt(key+"y",0));
        }
        if(proof && config.optBoolean(6)) c.rotate(180,width/2f,height/2f);
        if(round){
            Path path=new Path();
            path.addOval(0,0,width,height,Path.Direction.CW);
            c.clipPath(path);
        }
        drawLayers(c,false);
        if(proof && problem==null){
            int fed=config.optInt(7);
            if(width>8*spec.paperMm||fed<0||fed>150||height+fed*8>1200||((round||spec!=PrinterProfile.P220)&&fed>0)){
                problem=spec==PrinterProfile.TP_P300?"Check the Meva paper size.":"Check the roll size for "+spec.id+".";
                return;
            }
            int dots=Math.min(pw,spec.dots), pad=(pw-dots)/2;
            int[] p=new int[dots*ph];
            image.getPixels(p,0,dots,pad,0,dots,ph);
            try{ packet=spec.pack(p,dots,ph,config.optInt(4,160),config.optBoolean(5)); }
            catch(IllegalArgumentException ex){problem=ex.getMessage();}
            if(pad>0)image.eraseColor(Color.WHITE);
            image.setPixels(p,0,dots,pad,0,dots,ph);
        }
    }
    static Raster proof(Context ctx,JSONArray config){
        Raster r=new Raster(ctx,config.optJSONArray(1));
        r.paint(config);
        if(r.packet==null || r.problem!=null) throw new IllegalArgumentException(r.problem);
        return r;
    }
    // Record draw commands in document units. The view plays them at screen
    // resolution, including during zoom, without enlarging a printer bitmap.
    Picture recordEditor(){
        Picture picture=new Picture();
        Canvas canvas=picture.beginRecording(width,height);
        try{drawLayers(canvas,true);}
        finally{picture.endRecording();}
        return picture;
    }
    private void drawLayers(Canvas c,boolean editor){
        problem=null;smallText=false;
        for(int i=0;i<layers.length();i++){
            int save=c.save();
            try{if(!Artwork.flag(layers.optJSONArray(i),1))draw(c,layers.optJSONArray(i),editor);}
            catch(IllegalArgumentException ex){
                problem=ex.getMessage()!=null&&ex.getMessage().startsWith("Import ")?ex.getMessage():"Check the size or contents of the code.";
            }
            catch(Exception e){ problem=e instanceof IOException?"Image unavailable. Reinsert it before printing.":"Check the size or contents of the code."; }
            finally{c.restoreToCount(save);}
        }
    }
    private void draw(Canvas c,JSONArray a,boolean editor) throws Exception {
        String kind=a.optString(0),v=a.optString(1);
        int turns=a.optInt(11);
        float bw=(float)a.optDouble(4),bh=(float)a.optDouble(5);
        float w=turns%2==0?bw:bh,h=turns%2==0?bh:bw;
        c.translate((float)a.optDouble(2)+bw/2,(float)a.optDouble(3)+bh/2);
        c.rotate(turns*90);
        c.translate(-w/2,-h/2); c.clipRect(0,0,w,h);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean arc=kind.equals("text")&&a.optJSONArray(14)!=null&&a.optJSONArray(14).optInt(2)>=2;
        if(a.optBoolean(8)){if(!arc)c.drawColor(Color.BLACK); p.setColor(Color.WHITE);}
        JSONArray crop=a.optJSONArray(12);
        if(crop!=null || kind.equals("picture")){
            Bitmap src=bitmap(crop!=null?"nidec":v);
            if(crop==null&&Artwork.editedPicture(a)){Artwork.picture(c,src,a,w,h,editor);return;}
            Rect r=crop==null?new Rect(0,0,src.getWidth(),src.getHeight()):
                new Rect(crop.optInt(0),crop.optInt(1),crop.optInt(0)+crop.optInt(2),crop.optInt(1)+crop.optInt(3));
            float k=Math.min(w/r.width(),h/r.height()),x=(w-r.width()*k)/2,y=(h-r.height()*k)/2;
            p.setFilterBitmap(editor||crop==null);
            c.drawBitmap(src,r,new RectF(x,y,w-x,h-y),p);
        }else if(kind.equals("text")){
            float pad=a.optBoolean(8)&&!arc?Math.min(w,h)*.1f:0;
            c.translate(pad,pad);
            // Optional tracking, in hundredths of an em. Old documents retain their metrics.
            if(a.length()>13 || a.optInt(6)==3)p.setLetterSpacing(a.optInt(13,5)/100f);
            Artwork.lettering(this,c,a,p,w-2*pad,h-2*pad,editor);
        }else if(kind.equals("shape")){
            if(v.equals("Lancet")||v.equals("Coffin")||v.equals("Plaque")||v.equals("Wax seal")){
                c.scale(w/100,h/100);
                Symbols.get(app,v).draw(c,p);
                return;
            }
            boolean outline=v.equals("Circle")||v.equals("Box");
            float d=outline?Math.min(2.5f,Math.min(w,h)/12):0;
            if(outline){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2*d);}
            if(v.equals("Circle")||v.equals("Dot")) c.drawOval(d,d,w-d,h-d,p);
            else c.drawRect(d,d,w-d,h-d,p);
        }else if(kind.equals("art")||kind.equals("symbol")){
            float side=Math.min(w,h);
            c.translate((w-side)/2,(h-side)/2); c.scale(side/100,side/100);
            if(kind.equals("symbol"))Symbols.get(app,v).draw(c,p);
            else art(c,v,p);
        }else if(kind.matches("arrow|dimension|table|ink|border")){
            Artwork.extra(this,c,a,p,w,h);
        }else{
            boolean qr=kind.equals("qr"),caption=!qr&&a.optBoolean(10);
            EnumMap<EncodeHintType,Object> hints=new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN,qr?4:20);
            if(qr){hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);hints.put(EncodeHintType.CHARACTER_SET,"UTF-8");}
            String key=kind+"|"+v;
            BitMatrix mat=symbols.get(key);
            if(mat==null){
                mat=new MultiFormatWriter().encode(v,qr?BarcodeFormat.QR_CODE:BarcodeFormat.CODE_128,1,1,hints);
                symbols.put(key,mat);
            }
            int k=(int)((qr?Math.min(w,h):w)/mat.getWidth());
            if(k<1){problem="Code too small. Enlarge it or shorten its contents."; k=1;}
            float x=Math.round((w-mat.getWidth()*k)/2), y=qr?Math.round((h-mat.getHeight()*k)/2):0;
            float bar=qr?k:Math.round(caption?h*.62f:h);
            p.setAntiAlias(false);
            for(int j=0;j<mat.getHeight();j++) for(int i=0;i<mat.getWidth();i++)
                if(mat.get(i,j)) c.drawRect(x+i*k,y+j*bar,x+(i+1)*k,y+(j+1)*bar,p);
            if(caption){p.setAntiAlias(true);c.translate(0,bar+2);text(c,v,w,h-bar-2,2,false,1,p);}
        }
    }
    private static boolean hasPersian(String s) {
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if((ch>=0x600 && ch<=0x6ff) || (ch>=0x750 && ch<=0x77f) || (ch>=0x8a0 && ch<=0x8ff)) return true;
        }
        return false;
    }
    void text(Canvas c,String s,float w,float h,int font,boolean bold,int align,Paint p){
        // Keep logical Unicode order for Android's bidi and contextual shaping.
        // Old Latin templates and batch fields can receive Persian text too.
        if (hasPersian(s)) {
            if (font < FontCatalog.PERSIAN || (font >= fonts.length && font!=IranSans.ID)) font=FontCatalog.PERSIAN;
            p.setLetterSpacing(0);
            p.setTextLocale(new java.util.Locale("fa"));
        }
        boolean supplied=p.getTypeface()!=null;
        if(!supplied)p.setTypeface(face(app,font));p.setFakeBoldText(bold);p.setTextSize(100);
        String[] lines=s.split("\n",-1);
        // Keep the original four faces pixel-identical for saved documents.
        if(supplied || font==IranSans.ID || (font>=4 && font<fonts.length)){fitInk(c,s,lines,w,h,align,p);return;}
        float widest=1;
        for(String line:lines) widest=Math.max(widest,p.measureText(line));
        float k=Math.min(w/widest,h/(104*lines.length));
        if(k<=0)return;
        // Use the effective cap height after fitting to both dimensions. This is
        // an advisory for the preview, independent of print validation.
        Rect bounds=new Rect();
        if(!s.trim().isEmpty()){
            p.getTextBounds("H",0,1,bounds);
            float cap=bounds.height()*k;
            if(cap<19.5f || (cap<36 && fractions.matcher(s).find()))smallText=true;
        }
        c.translate(0,(h-lines.length*104*k)/2);c.scale(k,k);
        float base=52-(p.ascent()+p.descent())/2;
        for(String line:lines){
            float baseline=base;
            // Some faces extend past the font metrics (e.g. DM Serif's y).
            // Respect descenders on the new tracked lines without reflowing saved work.
            if(p.getLetterSpacing()>0 && lines.length==1){
                p.getTextBounds(line,0,line.length(),bounds);
                baseline=Math.max(2-bounds.top,Math.min(base,102-bounds.bottom));
            }
            c.drawText(line,(w/k-p.measureText(line))*align/2,baseline,p);
            base+=104;
        }
    }
    // Ink can extend beyond the advance on script faces. Include those
    // overhangs and the tallest accents/descenders when fitting new faces.
    private void fitInk(Canvas c,String text,String[] lines,float w,float h,int align,Paint p){
        Rect bounds=new Rect();
        float[] left=new float[lines.length],widths=new float[lines.length];
        float widest=1,top=0,bottom=0;
        for(int i=0;i<lines.length;i++){
            String line=lines[i];
            p.getTextBounds(line,0,line.length(),bounds);
            left[i]=Math.min(0,bounds.left);
            widths[i]=Math.max(p.measureText(line),bounds.right)-left[i];
            widest=Math.max(widest,widths[i]);
            top=Math.min(top,bounds.top);
            bottom=Math.max(bottom,bounds.bottom);
        }
        // The hinted outline at printer scale can extend beyond getTextBounds,
        // especially with synthetic bold. Reserve two device dots on each side.
        float gutter=Math.min(2,Math.min(w,h)*.04f);
        float advance=Math.max(104,bottom-top+12);
        float k=Math.min((w-2*gutter)/(widest+6),(h-2*gutter)/(advance*lines.length));
        if(k<=0)return;
        if(!text.trim().isEmpty()){
            String reference = hasPersian(text) ? "باک" : "H";
            p.getTextBounds(reference,0,reference.length(),bounds);
            float cap=bounds.height()*k;
            if(cap<19.5f || (cap<36 && fractions.matcher(text).find()))smallText=true;
        }
        c.scale(k,k);
        float y=(h/k-(lines.length-1)*advance-top-bottom)/2;
        for(int i=0;i<lines.length;i++){
            float x=gutter/k+3+((w-2*gutter)/k-6-widths[i])*align/2-left[i];
            c.drawText(lines[i],x,y,p);
            y+=advance;
        }
    }
    void art(Canvas c,String v,Paint p) throws Exception {
        Path z=new Path();
        p.setStrokeWidth(6);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        p.setStyle(Paint.Style.STROKE);
        switch(v){
            case "Screw":
                c.translate(50,50);c.rotate(-45);c.drawRoundRect(-23,-53,23,-27,4,4,p);
                z.moveTo(-13,-26);z.lineTo(-13,44);z.lineTo(-7,50);z.lineTo(7,50);z.lineTo(13,44);z.lineTo(13,-26);c.drawPath(z,p);
                p.setStrokeWidth(4);for(int i=-12;i<=13;i+=8)c.drawLine(i,-52,i,-40,p);
                for(int i=-21;i<=39;i+=10)c.drawLine(-14,i+7,14,i,p);break;
            case "Beans":
                z.moveTo(3,-39);z.cubicTo(-18,1,18,-2,-4,40);
                for(int i=0;i<2;i++){
                    c.save();c.translate(i==0?67:34,i==0?58:40);c.rotate(i==0?42:29);
                    p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE);c.drawOval(-27,-43,27,43,p);
                    p.setColor(Color.BLACK);c.drawOval(-23,-39,23,39,p);
                    p.setColor(Color.WHITE);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);c.drawPath(z,p);c.restore();
                }break;
            case "Leaf":
                z.moveTo(18,79);z.quadTo(1,26,91,9);z.quadTo(84,101,18,79);z.lineTo(68,34);c.drawPath(z,p);c.drawLine(18,79,9,89,p);break;
            case "Heart":
                z.moveTo(50,90);z.cubicTo(-48,24,31,-13,50,27);z.cubicTo(69,-13,148,24,50,90);p.setStyle(Paint.Style.FILL);c.drawPath(z,p);break;
            case "Wi-Fi":
                p.setStrokeWidth(10);for(int i=28;i<82;i+=26)c.drawArc(50-i,90-i,50+i,90+i,-127,74,false,p);
                p.setStyle(Paint.Style.FILL);c.drawCircle(50,90,7,p);break;
            case "Smile":
                c.drawCircle(50,50,45,p);c.drawArc(25,27,75,76,22,136,false,p);p.setStrokeWidth(8);
                c.drawLine(35,32,35,42,p);c.drawLine(65,32,65,42,p);break;
            default:Symbols.get(app,v).draw(c,p);
        }
    }
}
