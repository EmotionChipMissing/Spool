package studio.spool.device;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import org.json.JSONArray;
import org.moi.scheme.MoiView;

/** Moi owns selection, history, layer data and print settings. A drag remains local
 * until ACTION_UP so there is one transaction per gesture. */
public final class Paper implements MoiView {
    private Sheet sheet;
    public View mount(Activity owner, Channel sink){return sheet=new Sheet(owner,sink);}
    public void update(String settings,boolean rtl){
        try {sheet.sync(new JSONArray(settings));sheet.sink.ready(true);}
        catch(Exception e){sheet.sink.ready(false);sheet.sink.emit("fault","Unable to render label");}
    }
    public void close(){sheet.animate().cancel();sheet=null;}

    static final class Sheet extends View {
        final Channel sink;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final float dp;
        String mode;
        JSONArray config, before;
        String renderKey;
        // The four stock photos share a 1 MiB cache. Clear film uses draw commands.
        private static final android.util.LruCache<Integer,Bitmap> papers=new android.util.LruCache<>(4);
        Bitmap paperFace;
        GelFilm film;
        int textureFinish=-1;
        final PorterDuffXfermode ink=new PorterDuffXfermode(PorterDuff.Mode.MULTIPLY);
        final Path outline=new Path();
        final RectF page=new RectF(), imageBounds=new RectF();
        float[] grid;
        boolean repaint;
        Raster raster;
        Picture editorInk;
        float ox,oy,k,downX,downY,panX,panY;
        boolean resize,moved,zoom;
        int selected,last=-1;
        long tap;
        Sheet(Context context,Channel sink){
            super(context); this.sink=sink;
            dp=getResources().getDisplayMetrics().density;
            // Use the host’s hardware-accelerated view canvas. Only print dots use a CPU bitmap.
        }
        final float[] rule={-1,-1},gap={-1,-1};
        boolean snapped,showGrid,rulers,snap;
        long aligned,gleam;
        float snapTo(float initial,float width,float extent,int axis){
            int i=axis-2;
            rule[i]=-1;gap[i]=-1;
            if(!snap||resize)return initial;
            float best=initial,delta=Math.min(7,6*dp/k),first=-1,last=extent+1;
            for(int j=-1;j<raster.layers.length();j++){
                if(j==selected)continue;
                JSONArray other=raster.layers.optJSONArray(j);
                if(Artwork.flag(other,1))continue;
                float lo=j<0?0:num(other,axis),size=j<0?extent:num(other,axis+2),hi=lo+size;
                if(j>=0){
                    if(hi<=initial)first=Math.max(first,hi);
                    if(lo>=initial+width)last=Math.min(last,lo);
                }
                for(int l=0;l<=2;l++)for(int r=0;r<=2;r++){
                    if(j<0&&l!=r)continue;
                    float edge=lo+size*l/2,v=edge-r*width/2,d=Math.abs(initial-v);
                    if(v>=0&&v+width<=extent&&d<delta){best=v;delta=d;rule[i]=edge;}
                }
            }
            if(first>=0&&last<=extent&&Math.abs((last+first-width)/2-initial)<=delta){
                best=(last+first-width)/2;gap[i]=best-first;rule[i]=best;
            }
            return best;
        }
        void gapCaption(Canvas c,float x,float y,String text){
            float half=p.measureText(text)/2+4*dp;
            x=Math.max(half,Math.min(x,getWidth()-half));
            p.setColor(0xff9a1348);
            c.drawRoundRect(x-half,y-8*dp,x+half,y+8*dp,5*dp,5*dp,p);
            p.setColor(Color.WHITE);
            c.drawText(text,x,y-(p.descent()+p.ascent())/2,p);
            p.setColor(0xffe23579);
        }
        void guides(Canvas c,boolean night){
            p.reset();p.setAntiAlias(true);
            if(showGrid&&k*8>=3){
                int save=c.save();c.clipPath(outline);
                for(int axis=0;axis<2;axis++){
                    int end=axis==0?raster.width:raster.height;
                    for(int i=8;i<end;i+=8){
                        p.setColor(i%40==0?0x512d254c:0x242d254c);
                        if(axis==0)line(ox+i*k,oy,ox+i*k,page.bottom);else line(ox,oy+i*k,page.right,oy+i*k);
                    }
                }
                c.restoreToCount(save);
            }
            if(rulers){
                p.setTextSize(10*dp);p.setColor(night?0xffefeaff:0xff554876);
                int step=8*k>5*dp?5:10;
                p.setTextAlign(Paint.Align.CENTER);
                for(int i=0;i<raster.width/8;i+=step)c.drawText(""+i,ox+8*i*k,oy-5*dp,p);
                p.setTextAlign(Paint.Align.RIGHT);
                for(int i=0;i<raster.height/8;i+=step)c.drawText(""+i,ox-4*dp,oy+8*i*k+3*dp,p);
            }
            if(!moved||resize||before==null)return;
            boolean engaged=rule[0]>=0||rule[1]>=0;
            if(engaged&&!snapped){
                performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                aligned=android.os.SystemClock.uptimeMillis();
            }
            snapped=engaged;
            float f=android.animation.ValueAnimator.areAnimatorsEnabled()?Math.min(1,(android.os.SystemClock.uptimeMillis()-aligned)/130f):1;
            p.setColor(0xffe23579);p.setStrokeWidth(dp*(2-f));p.setTextSize(12*dp);p.setTextAlign(Paint.Align.CENTER);
            JSONArray a=raster.layers.optJSONArray(selected);
            if(a==null)return;
            for(int i=0;i<2;i++){
                if(rule[i]<0)continue;
                if(gap[i]<0){
                    if(i==0)line(ox+rule[i]*k,oy+page.height()*(1-f)/2,ox+rule[i]*k,page.bottom-page.height()*(1-f)/2);
                    else line(ox+page.width()*(1-f)/2,oy+rule[i]*k,page.right-page.width()*(1-f)/2,oy+rule[i]*k);
                }else for(int j=0;j<=1;j++){
                    float a1=rule[i]+(j==0?-gap[i]:num(a,i+4)),b1=a1+gap[i];
                    String label=String.format(java.util.Locale.ROOT,"%.2f",gap[i]/8);
                    if(i==0){
                        float mid=ox+k*(a1+b1)/2;
                        line(mid-k*gap[i]*f/2,page.centerY(),mid+k*gap[i]*f/2,page.centerY());
                        gapCaption(c,mid,page.centerY()-12*dp,label);
                    }
                    else{
                        float mid=oy+k*(a1+b1)/2;
                        line(page.centerX(),mid-k*gap[i]*f/2,page.centerX(),mid+k*gap[i]*f/2);
                        gapCaption(c,page.centerX()+25*dp,mid,label);
                    }
                }
            }
            if(f<1)postInvalidateOnAnimation();
        }

        void sync(JSONArray data) throws Exception {
            boolean entry=mode==null;
            boolean history=!entry&&"edit".equals(mode)&&config.optInt(13)!=data.optInt(13);
            android.content.SharedPreferences prefs=getContext().getSharedPreferences("paper",0);
            snap=prefs.getBoolean("snap",true);rulers=prefs.getBoolean("rulers",false);showGrid=prefs.getBoolean("grid",false);
            config=data;mode=data.getString(0);selected=data.getInt(2);
            zoom=data.optBoolean(8);
            if(!zoom){panX=panY=0;}
            String key=mode+"|"+data.getJSONArray(1).toString()+"|"+data.optInt(12);
            if("proof".equals(mode))key+="|"+data.optInt(4)+"|"+data.optBoolean(5)+"|"+data.optBoolean(6)+"|"+data.optInt(7)+"|"+data.optString(9);
            if(!key.equals(renderKey)){
                raster=new Raster(getContext(),data.getJSONArray(1));
                prepareStock(raster.finish);
                redrawInk();
                renderKey=key;
                repaint=false;
            }
            boolean thumb=mode.equals("tile");
            setContentDescription(thumb?null:data.getJSONArray(1).optString(0)+" label");
            if("proof".equals(mode)&&entry&&data.optBoolean(11)==false){
                String field=Studio.calKey(data)+"dark";
                if(prefs.contains(field)&&prefs.getInt(field,160)!=data.optInt(4))sink.emit("cal-dark",String.valueOf(prefs.getInt(field,160)));
            }
            if(history&&android.animation.ValueAnimator.areAnimatorsEnabled()){
                animate().cancel();setAlpha(.68f);setScaleX(.986f);setScaleY(.986f);
                animate().alpha(1).scaleX(1).scaleY(1).translationY(0).rotationX(0).setDuration(175).start();
            }
            if(entry&&android.animation.ValueAnimator.areAnimatorsEnabled()){
                gleam=android.os.SystemClock.uptimeMillis();
                setAlpha(0f);setScaleX(.95f);setScaleY(.95f);if("edit".equals(mode)){setRotationX(-10);setTranslationY(12*dp);}
                animate().alpha(1).rotationX(0).translationY(0).scaleX(1).scaleY(1).setInterpolator(new OvershootInterpolator(.75f)).setDuration(280).start();
            }
            if(!thumb){
                sink.emit("validation",raster.problem==null?"":raster.problem);
                sink.emit("legibility",raster.smallText?"Small text · Enlarge the text box or shorten the line":"");
            }
            invalidate();
        }
        void line(float x,float y,float a,float b){drawCanvas.drawLine(x,y,a,b,p);}
        private Canvas drawCanvas;
        // A roll face spans the label once. It follows the page through pan,
        // zoom and recovery and stays separate from every printed pixel.
        void prepareStock(int finish) throws java.io.IOException {
            if(textureFinish==finish)return;
            paperFace=null;
            film=finish==3?new GelFilm():null;
            if(finish>=1 && finish<=5 && film==null){
                paperFace=papers.get(finish);
                if(paperFace==null){
                    try(java.io.InputStream input=getContext().getAssets().open("content/stock/"+finish+".png")){
                        paperFace=BitmapFactory.decodeStream(input);
                    }
                    if(paperFace==null)throw new java.io.IOException("Unreadable paper preview");
                    papers.put(finish,paperFace);
                }
            }
            textureFinish=finish;
        }
        void stock(Canvas c,RectF box){
            p.setFilterBitmap(true);
            if(paperFace!=null){
                c.drawBitmap(paperFace,null,box,p);
            }else if(textureFinish==6||textureFinish==7){
                p.setColor(textureFinish==6?0xfffff562:0xfff6d2b8);
                c.drawRect(box,p);
                p.setColor(Color.WHITE);
            }
        }
        protected void onSizeChanged(int w,int h,int oldW,int oldH){
            grid=null;
        }
        private void drawPreview(Canvas c,boolean tile,int fed){
            float W=raster.width,H=raster.height;
            stock(c,page);
            if(fed>0){
                p.setColor(0xffddd6f6);c.drawRect(ox,oy,ox+W*k,oy+fed*k,p);
                p.setColor(0xffb7abe6);p.setStrokeWidth(dp);
                for(float x=ox-fed*k;x<ox+W*k;x+=7*dp) line(x,oy,x+fed*k,oy+fed*k);
                oy+=fed*k;
            }
            p.setFilterBitmap(tile);
            imageBounds.set(ox,oy,ox+W*k,oy+H*k);
            if(raster.finish!=0)p.setXfermode(ink);
            c.drawBitmap(raster.image,null,imageBounds,p);
            p.setXfermode(null);
        }
        void redrawInk(){
            editorInk="edit".equals(mode)?raster.recordEditor():null;
            if(editorInk==null)raster.paint(config);
        }
        protected void onDraw(Canvas c){
            if(raster==null)return;
            if(repaint){redrawInk();repaint=false;}
            drawCanvas=c;
            float w=getWidth(),h=getHeight(),W=raster.width,H=raster.height;
            boolean tile=mode.equals("tile"),edit=mode.equals("edit"),night=config.optBoolean(3);
            int fed=config.optInt(7)*8;
            float pad=(tile?12:24)*dp;
            k=Math.max(.01f,Math.min((w-2*pad)/W,(h-2*pad)/(H+fed)))*(zoom?1.65f:1);
            float maxX=Math.max(0,(k*W-w)/2+pad),maxY=Math.max(0,(k*H-h)/2+pad);
            panX=Math.max(-maxX,Math.min(maxX,panX));panY=Math.max(-maxY,Math.min(maxY,panY));
            ox=(w-W*k)/2+panX;oy=(h-(H+fed)*k)/2+panY;
            // Match app/style.moi's tint inside the native view. The clear
            // surface lets the same screen-space dots show through at any zoom.
            if(film!=null&&!tile)c.drawColor(night?0xff302d3e:0xffefedf5);
            if(tile)c.rotate(raster.layers.length()%2==0?3:-3,w/2,h/2);
            else{
                p.reset();p.setAntiAlias(true);p.setColor(night?0xff434050:0xffd5d3e2);
                if(grid==null){
                    float[] pts=new float[2*(int)Math.ceil(w/(16*dp))*(int)Math.ceil(h/(16*dp))];
                    int n=0;
                    for(float x=8*dp;x<w;x+=16*dp)for(float y=8*dp;y<h;y+=16*dp){pts[n++]=x;pts[n++]=y;}
                    grid=java.util.Arrays.copyOf(pts,n);
                }
                p.setStrokeWidth(1.6f*dp);p.setStrokeCap(Paint.Cap.ROUND);c.drawPoints(grid,p);
            }
            page.set(ox,oy,ox+W*k,oy+(H+fed)*k);
            float r=raster.round?page.width()/2:Math.min(page.height()*.09f,(tile?7:12)*dp);
            outline.rewind();outline.addRoundRect(page,r,r,Path.Direction.CW);
            p.reset();p.setAntiAlias(true);
            if(film!=null){c.save();c.clipOutPath(outline);}
            for(int i=4;i>0;i--){
                float spread=dp*i;
                p.setColor(0x0916003a);
                c.drawRoundRect(page.left-spread,page.top-spread*.35f,page.right+spread,page.bottom+spread*1.6f,r+spread,r+spread,p);
            }
            if(film!=null)c.restore();
            p.setColor(Color.WHITE);
            if(film==null)c.drawPath(outline,p);
            c.save();c.clipPath(outline);
            if(film!=null)film.draw(c,page,r,night);
            if(edit){
                // Group ink over white before multiplying onto clear film. This
                // keeps image whites and inverted text transparent to the stock.
                if(film!=null){
                    p.setXfermode(ink);
                    c.saveLayer(page,p);
                    p.setXfermode(null);
                    c.drawColor(Color.WHITE);
                }
                c.save();
                c.translate(ox,oy);
                c.scale(k,k);
                c.drawPicture(editorInk);
                c.restore();
                if(film!=null)c.restore();
                else{
                    p.setXfermode(ink);
                    stock(c,page);
                    p.setXfermode(null);
                }
            }else{
                drawPreview(c,tile,fed);
            }
            if(edit&&android.animation.ValueAnimator.areAnimatorsEnabled()&&!raster.round){
                float fold=1-(android.os.SystemClock.uptimeMillis()-gleam)/400f;
                if(fold>0){
                    float side=Math.min(page.width(),page.height())*.30f*fold*fold;
                    Path corner=new Path();corner.moveTo(page.right-side,page.bottom);corner.lineTo(page.right,page.bottom-side);
                    corner.lineTo(page.right,page.bottom);corner.close();
                    p.setShader(new LinearGradient(page.right-side,page.bottom-side,page.right,page.bottom,
                        new int[]{0xffa097b8,0xfffcfaff,0xffc7bfe4},null,Shader.TileMode.CLAMP));
                    c.drawPath(corner,p);p.setShader(null);postInvalidateOnAnimation();
                }
            }
            float light=(android.os.SystemClock.uptimeMillis()-gleam)/950f;
            if(edit&&light<1&&(raster.finish==1||raster.finish==2)){
                float sx=ox+(light*1.8f-.48f)*page.width(),ww=page.width()*.22f;
                p.setShader(new LinearGradient(sx,oy,sx+ww,oy+ww*.33f,new int[]{0x00ffffff,0x68ffffff,0x00ffffff},null,Shader.TileMode.CLAMP));
                c.drawRect(page,p);p.setShader(null);postInvalidateOnAnimation();
            }
            c.restore();if(edit)guides(c,night);
            JSONArray a=raster.layers.optJSONArray(selected);
            if(edit && a!=null&&!Artwork.flag(a,1)&&!Artwork.flag(a,0)){
                float x=ox+num(a,2)*k,y=oy+num(a,3)*k,b=x+num(a,4)*k,d=y+num(a,5)*k;
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp*1.6f);p.setColor(0xff7143ea);
                c.drawRoundRect(x,y,b,d,4*dp,4*dp,p);
                if(moved&&(!snap||resize)){
                    if(Math.abs(x+b-2*ox-W*k)<k)line(ox+W*k/2,oy,ox+W*k/2,oy+H*k);
                    if(Math.abs(y+d-2*oy-H*k)<k)line(ox,oy+H*k/2,ox+W*k,oy+H*k/2);
                }
                p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);c.drawCircle(b,d,12*dp,p);
                p.setColor(0xff7143ea);c.drawCircle(b,d,10.5f*dp,p);
                p.setColor(Color.WHITE);line(b-4*dp,d-4*dp,b+4*dp,d+4*dp);line(b+4*dp,d,b+4*dp,d+4*dp);line(b,d+4*dp,b+4*dp,d+4*dp);
            }
            drawCanvas=null;
        }
        float num(JSONArray a,int i){return (float)a.optDouble(i);}
        public boolean onTouchEvent(MotionEvent e){
            if(!"edit".equals(mode)||k<=0)return false;
            float x=(e.getX()-ox)/k,y=(e.getY()-oy)/k;
            try {
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        downX=e.getX();downY=e.getY();moved=false;
                        JSONArray old=raster.layers.optJSONArray(selected);
                        snapped=false;rule[0]=rule[1]=-1;
                        resize=old!=null&&!Artwork.flag(old,0)&&!Artwork.flag(old,1) && Math.hypot(x-num(old,2)-num(old,4),y-num(old,3)-num(old,5))*k<19*dp;
                        if(!resize){
                            selected=-1;
                            for(int i=raster.layers.length()-1;i>=0;i--){
                                JSONArray a=raster.layers.getJSONArray(i);
                                if(Artwork.flag(a,1))continue;
                                float dx=x-num(a,2),dy=y-num(a,3),pad=3*dp/k;
                                if(a.optString(0).equals("border")&&dx>9&&dy>9&&dx<num(a,4)-9&&dy<num(a,5)-9)continue;
                                if(dx>=-pad&&dy>=-pad&&dx<num(a,4)+pad&&dy<num(a,5)+pad){selected=i;break;}
                            }
                        }
                        before=selected<0||Artwork.flag(raster.layers.optJSONArray(selected),0)?null:new JSONArray(raster.layers.getJSONArray(selected).toString());
                        invalidate();break;
                    case MotionEvent.ACTION_MOVE:
                        float dx=(e.getX()-downX)/k,dy=(e.getY()-downY)/k;
                        if(!moved&&Math.hypot(dx,dy)*k<4*dp)break;
                        moved=true;
                        if(before==null){
                            if(zoom){panX+=dx*k;panY+=dy*k;downX=e.getX();downY=e.getY();invalidate();}
                            break;
                        }
                        JSONArray a=raster.layers.getJSONArray(selected);
                        for(int i=0;i<2;i++){
                            int j=resize?4+i:2+i;
                            float extent=i==0?raster.width:raster.height;
                            float v=num(before,j)+(i==0?dx:dy),other=num(before,resize?2+i:4+i);
                            v=snapTo(v,other,extent,2+i);
                            a.put(j,Math.min(extent-other,Math.max(resize?2:0,Math.round(v))));
                        }
                        repaint=true;postInvalidateOnAnimation();break;
                    case MotionEvent.ACTION_CANCEL:
                        if(before!=null)raster.layers.put(selected,before);
                        selected=config.getInt(2);moved=false;repaint=true;invalidate();break;
                    case MotionEvent.ACTION_UP:
                        if(moved&&before!=null){
                            JSONArray item=raster.layers.getJSONArray(selected),msg=new JSONArray().put(selected);
                            for(int i=2;i<=5;i++)msg.put(item.getDouble(i));
                            sink.emit("move",msg.toString());
                        }else if(!moved && last==selected&&selected>=0&&e.getEventTime()-tap<330){
                            sink.emit("edit",String.valueOf(selected));last=-1;
                        }else{
                            sink.emit("pick",String.valueOf(selected));tap=e.getEventTime();last=selected;
                        }
                        moved=false;invalidate();break;
                }
            }catch(Exception ex){sink.emit("fault","Could not move layer");}
            return true;
        }
    }
}
