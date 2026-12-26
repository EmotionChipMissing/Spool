package studio.spool.device;

import android.graphics.*;

/** Screen-only clear stock. Record gradients once at the size of the die cut.
 * The view supplies the clipped, dotted work surface and composites the ink last. */
final class GelFilm {
    private static final Shader.TileMode CLAMP=Shader.TileMode.CLAMP;
    private Picture surface;
    private float width,height,radius;
    private boolean dark;

    void draw(Canvas canvas,RectF page,float corner,boolean night){
        float w=page.width(),h=page.height();
        if(surface==null||Math.abs(width-w)>.1f||Math.abs(height-h)>.1f||radius!=corner||night!=dark){
            width=w;height=h;radius=corner;dark=night;
            surface=new Picture();
            Canvas c=surface.beginRecording((int)Math.ceil(w),(int)Math.ceil(h));
            try{paint(c);}finally{surface.endRecording();}
        }
        canvas.save();
        canvas.translate(page.left,page.top);
        canvas.drawPicture(surface);
        canvas.restore();
    }

    private void paint(Canvas c){
        float w=width,h=height,s=Math.min(w,h);
        boolean round=radius>=s*.499f;
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
        // Keep the middle translucent so the real workspace dots show through.
        // On light surfaces a cool tint distinguishes the edge from the mat.
        p.setShader(new LinearGradient(0,0,w*.35f,h,
            dark?new int[]{0x80e0e0ff,0x55dedbff,0x52dcd9ff,0x63d9deff}
                :new int[]{0xafffffff,0x52cecbef,0x4abbb8eb,0x97e4e6ff},
            new float[]{0,.32f,.74f,1},CLAMP));
        c.drawRect(0,0,w,h,p);
        p.setShader(null);
        // Progressively finer inner strokes keep the bevel narrow on long rolls.
        float rim=Math.max(1,s*.0034f);
        p.setStyle(Paint.Style.STROKE);
        for(int i=6;i>0;i--){
            float inset=s*.00057f*i*i;
            p.setStrokeWidth(2*inset);
            p.setColor(dark?0x0cc9d7ff:0x0c585280);
            c.drawRoundRect(0,0,w,h,radius,radius,p);
        }
        // Diffuse window reflections live near the edge and never cover ink.
        p.setStyle(Paint.Style.FILL);
        if(round){
            glow(c,p,.323f*w,.103f*h,.164f*s,.049f*s,-19,0x6fffffff);
            glow(c,p,.535f*w,.056f*h,.134f*s,.041f*s,-12,0x55ffffff);
            glow(c,p,.842f*w,.848f*h,.154f*s,.04f*s,-46,0x66869aff);
            glow(c,p,.155f*w,.142f*h,.095f*s,.027f*s,-44,0x95ffffff);
        }else{
            glow(c,p,.21f*w,.066f*h,.22f*w,.064f*s,-5,0x60ffffff);
            glow(c,p,.48f*w,.026f*h,.086f*w,.041f*s,-5,0x50ffffff);
            glow(c,p,w-.04f*s,h*.8f,.032f*s,.18f*h,0,0x548699ff);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(rim);
        p.setShader(new LinearGradient(0,0,w,h,new int[]{
            0xfff9f8ff,0x9fe0ddfb,0x54a298ca,0x97eaeaff,0xffa9baff,0xa0f8f6ff
        },new float[]{0,.24f,.43f,.65f,.84f,1},CLAMP));
        float a=rim/2;
        c.drawRoundRect(a,a,w-a,h-a,Math.max(0,radius-a),Math.max(0,radius-a),p);
        p.setShader(null);
        p.setStrokeWidth(rim*.7f);
        p.setColor(dark?0x40f9fbff:0x9cffffff);
        a=rim*1.65f;
        c.drawRoundRect(a,a,w-a,h-a,Math.max(0,radius-a),Math.max(0,radius-a),p);
        p.setStyle(Paint.Style.FILL);
        if(round){
            glow(c,p,.157f*w,.139f*h,.057f*s,.007f*s,-44,0xfffffdff);
            glow(c,p,.856f*w,.845f*h,.085f*s,.009f*s,-46,0xd4eaf3ff);
        }else{
            glow(c,p,.18f*w,rim,.14f*w,.011f*s,0,0xffffffff);
            glow(c,p,.85f*w,h-rim,.12f*w,.011f*s,0,0xd6e0eaff);
        }
    }

    private static void glow(Canvas c,Paint p,float x,float y,float rx,float ry,float angle,int color){
        c.save();
        c.translate(x,y);
        c.rotate(angle);
        c.scale(rx,ry);
        p.setColor(Color.WHITE);
        p.setShader(new RadialGradient(0,0,1,new int[]{color,color&0xffffff|((color>>>24)/2<<24),color&0xffffff},
            new float[]{0,.52f,1},CLAMP));
        c.drawRect(-1,-1,1,1,p);
        p.setShader(null);
        c.restore();
    }
}
