package studio.spool.device;

import android.content.Context;
import android.graphics.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.regex.*;
import java.io.*;
import org.json.*;

/** Shared normalized paths for schematic layers. The gallery previews use the
 * same painter as the full dot-resolution label. Only bundled paths are parsed. */
final class Symbols {
    private static JSONObject catalog;
    private static final HashMap<String,Symbols> cache=new HashMap<>();
    private static final Pattern tokens=Pattern.compile("[MLQCZ]|-?[0-9]+(?:[.][0-9]+)?");
    private static final class Op {
        Path path;
        float width,x,y,size;
        String text;
    }
    private final ArrayList<Op> operations=new ArrayList<>();

    static synchronized Symbols get(Context ctx,String key) throws IOException,JSONException {
        Symbols value=cache.get(key);
        if(value!=null)return value;
        if(catalog==null) {
            try(InputStream input=ctx.getAssets().open("content/parts.json")){
                ByteArrayOutputStream data=new ByteArrayOutputStream();
                byte[] b=new byte[4096];
                for(int n;(n=input.read(b))!=-1;)data.write(b,0,n);
                catalog=new JSONObject(data.toString("UTF-8"));
            }
        }
        value=new Symbols(catalog.getJSONArray(key));
        cache.put(key,value);
        return value;
    }
    private static float next(Matcher m){
        if(!m.find())throw new IllegalArgumentException("Invalid schematic path");
        return Float.parseFloat(m.group());
    }
    private Symbols(JSONArray data) throws JSONException{
        for(int i=0;i<data.length();i++){
            JSONArray row=data.getJSONArray(i);
            Op op=new Op();
            if("T".equals(row.optString(0))){
                op.x=row.getInt(1);op.y=row.getInt(2);op.size=row.getInt(3);op.text=row.getString(4);
            }else{
                Path p=new Path();op.path=p;op.width=(float)row.getDouble(0);
                if(row.length()==4)p.addCircle(row.getInt(1),row.getInt(2),row.getInt(3),Path.Direction.CW);
                else{
                    if(row.optBoolean(2))p.setFillType(Path.FillType.EVEN_ODD);
                    Matcher m=tokens.matcher(row.getString(1));
                    while(m.find()){
                        switch(m.group()){
                            case "M":p.moveTo(next(m),next(m));break;
                            case "L":p.lineTo(next(m),next(m));break;
                            case "Q":p.quadTo(next(m),next(m),next(m),next(m));break;
                            case "C":p.cubicTo(next(m),next(m),next(m),next(m),next(m),next(m));break;
                            case "Z":p.close();break;
                            default:p.lineTo(Float.parseFloat(m.group()),next(m));
                        }
                    }
                }
            }
            operations.add(op);
        }
    }
    void draw(Canvas c,Paint p){
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        for(Op op:operations){
            if(op.text!=null){
                p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(op.size);
                c.drawText(op.text,op.x,op.y-(p.ascent()+p.descent())*.5f,p);
            }else{
                p.setStyle(op.width==0?Paint.Style.FILL:Paint.Style.STROKE);
                p.setStrokeWidth(op.width);
                c.drawPath(op.path,p);
            }
        }
    }
}
