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
        // Four 256 px photos plus one transparency grid share at most 1.25 MiB.
        private static final android.util.LruCache<Integer,Bitmap> papers=new android.util.LruCache<>(5);
        Bitmap paperFace;
        Shader checker;
        int textureFinish=-1;
        final Matrix textureMatrix=new Matrix();
        final PorterDuffXfermode ink=new PorterDuffXfermode(PorterDuff.Mode.MULTIPLY);
        final Path outline=new Path();
        final RectF page=new RectF(), imageBounds=new RectF();
        float[] grid;
        boolean repaint;
        Raster raster;
        float ox,oy,k,downX,downY,panX,panY;
        boolean resize,moved,zoom;
        int selected,last=-1;
        long tap;
        Sheet(Context context,Channel sink){
            super(context); this.sink=sink;
            dp=getResources().getDisplayMetrics().density;
            // Use the host’s hardware-accelerated view canvas. Only print dots use a CPU bitmap.
        }
        void sync(JSONArray data) throws Exception {
            boolean entry=mode==null;
            config=data;mode=data.getString(0);selected=data.getInt(2);
            zoom=data.optBoolean(8);
            if(!zoom){panX=panY=0;}
            String key=mode+"|"+data.getJSONArray(1).toString();
            if("proof".equals(mode))key+="|"+data.optInt(4)+"|"+data.optBoolean(5)+"|"+data.optBoolean(6)+"|"+data.optInt(7)+"|"+data.optString(9);
            if(!key.equals(renderKey)){
                raster=new Raster(getContext(),data.getJSONArray(1));
                prepareStock(raster.finish);
                raster.paint(config);
                renderKey=key;
                repaint=false;
            }
            boolean thumb=mode.equals("tile");
            setContentDescription(thumb?null:data.getJSONArray(1).optString(0)+" label");
            if(entry){
                setAlpha(0f);setScaleX(.95f);setScaleY(.95f);
                animate().alpha(1).scaleX(1).scaleY(1).setInterpolator(new OvershootInterpolator(.75f)).setDuration(280).start();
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
            paperFace=null;checker=null;
            if(finish>=1 && finish<=5){
                Bitmap face=papers.get(finish);
                if(face==null){
                    if(finish==3){
                        face=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);
                        Canvas grid=new Canvas(face);
                        grid.drawColor(0xfffafaff);
                        Paint block=new Paint();
                        block.setColor(0xffdedfea);
                        grid.drawRect(0,0,32,32,block);
                        grid.drawRect(32,32,64,64,block);
                    }else{
                        try(java.io.InputStream input=getContext().getAssets().open("content/stock/"+finish+".png")){
                            face=BitmapFactory.decodeStream(input);
                        }
                        if(face==null)throw new java.io.IOException("Unreadable paper preview");
                    }
                    papers.put(finish,face);
                }
                if(finish==3)checker=new BitmapShader(face,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
                else paperFace=face;
            }
            textureFinish=finish;
        }
        void stock(Canvas c,RectF box){
            p.setFilterBitmap(true);
            if(paperFace!=null){
                c.drawBitmap(paperFace,null,box,p);
            }else if(checker!=null){
                float scale=Math.max(.25f,k*.54f);
                textureMatrix.setScale(scale,scale);
                textureMatrix.postTranslate(box.left,box.top);
                checker.setLocalMatrix(textureMatrix);
                p.setShader(checker);
                c.drawRect(box,p);
                p.setShader(null);
            }else if(textureFinish==6||textureFinish==7){
                p.setColor(textureFinish==6?0xfffff562:0xfff6d2b8);
                c.drawRect(box,p);
                p.setColor(Color.WHITE);
            }
        }
        protected void onSizeChanged(int w,int h,int oldW,int oldH){
            grid=null;
        }
        protected void onDraw(Canvas c){
            if(raster==null)return;
            if(repaint){raster.paint(config);repaint=false;}
            drawCanvas=c;
            float w=getWidth(),h=getHeight(),W=raster.width,H=raster.height;
            boolean tile=mode.equals("tile"),edit=mode.equals("edit"),night=config.optBoolean(3);
            int fed=config.optInt(7)*8;
            float pad=(tile?12:24)*dp;
            k=Math.max(.01f,Math.min((w-2*pad)/W,(h-2*pad)/(H+fed)))*(zoom?1.65f:1);
            float maxX=Math.max(0,(k*W-w)/2+pad),maxY=Math.max(0,(k*H-h)/2+pad);
            panX=Math.max(-maxX,Math.min(maxX,panX));panY=Math.max(-maxY,Math.min(maxY,panY));
            ox=(w-W*k)/2+panX;oy=(h-(H+fed)*k)/2+panY;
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
            for(int i=4;i>0;i--){
                float spread=dp*i;
                p.setColor(0x0916003a);
                c.drawRoundRect(page.left-spread,page.top-spread*.35f,page.right+spread,page.bottom+spread*1.6f,r+spread,r+spread,p);
            }
            p.setColor(Color.WHITE);c.drawPath(outline,p);
            c.save();c.clipPath(outline);
            stock(c,page);
            if(fed>0){
                p.setColor(0xffddd6f6);c.drawRect(ox,oy,ox+W*k,oy+fed*k,p);
                p.setColor(0xffb7abe6);p.setStrokeWidth(dp);
                for(float x=ox-fed*k;x<ox+W*k;x+=7*dp) line(x,oy,x+fed*k,oy+fed*k);
                oy+=fed*k;
            }
            p.setFilterBitmap(tile || edit);
            imageBounds.set(ox,oy,ox+W*k,oy+H*k);
            if(raster.finish!=0)p.setXfermode(ink);
            c.drawBitmap(raster.image,null,imageBounds,p);
            p.setXfermode(null);
            c.restore();
            JSONArray a=raster.layers.optJSONArray(selected);
            if(edit && a!=null){
                float x=ox+num(a,2)*k,y=oy+num(a,3)*k,b=x+num(a,4)*k,d=y+num(a,5)*k;
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp*1.6f);p.setColor(0xff7143ea);
                c.drawRoundRect(x,y,b,d,4*dp,4*dp,p);
                if(moved){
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
                        resize=old!=null && Math.hypot(x-num(old,2)-num(old,4),y-num(old,3)-num(old,5))*k<19*dp;
                        if(!resize){
                            selected=-1;
                            for(int i=raster.layers.length()-1;i>=0;i--){
                                JSONArray a=raster.layers.getJSONArray(i);
                                float dx=x-num(a,2),dy=y-num(a,3),pad=3*dp/k;
                                if(dx>=-pad&&dy>=-pad&&dx<num(a,4)+pad&&dy<num(a,5)+pad){selected=i;break;}
                            }
                        }
                        before=selected<0?null:new JSONArray(raster.layers.getJSONArray(selected).toString());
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
                            if(!resize && Math.abs(2*v+other-extent)*k<7*dp)v=(extent-other)/2;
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
