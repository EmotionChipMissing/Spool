package studio.spool.device;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.*;
import android.view.*;
import android.widget.*;
import android.database.Cursor;
import android.provider.OpenableColumns;
import org.json.*;
import org.moi.scheme.MoiService;
import java.io.*;
import java.util.*;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.math.BigDecimal;

/** Android workshop. Changes only cross to Moi on Apply, as one undoable edit. */
final class Studio {
    final Activity ctx;
    final Hardware.Picker picker;
    final SharedPreferences settings;
    final MoiService.Channel sink;
    final ExecutorService io=Executors.newSingleThreadExecutor();
    File exchange;
    JSONArray input,doc,layers;
    int selected,bg,tint,fg,accent;
    boolean fa,dark,done;
    Dialog dialog;
    LinearLayout body,panel;
    ImageView fixedSample;
    JSONObject persian=new JSONObject();
    Runnable refresh;
    interface Action {void run()throws Exception;}
    Studio(Activity ctx,Hardware.Picker picker,SharedPreferences settings,MoiService.Channel sink){
        this.ctx=ctx;this.picker=picker;this.settings=settings;this.sink=sink;
        try(InputStream s=ctx.getAssets().open("content/studio-fa.json")){persian=new JSONObject(Projects.read(s,65536));}catch(Exception ignored){}
    }
    void close(){done=true;if(dialog!=null)dialog.dismiss();io.shutdownNow();}
    String tr(String s){return fa?persian.optString(s,s):s;}
    void toast(String s){Toast.makeText(ctx,tr(s),Toast.LENGTH_LONG).show();}
    int dp(float x){return Math.round(x*ctx.getResources().getDisplayMetrics().density);}
    void perform(Action f){
        try{f.run();}catch(NumberFormatException e){toast("Check the values.");}catch(Exception e){toast(e instanceof IllegalArgumentException&&e.getMessage()!=null?e.getMessage():"Check the values.");}
    }
    void open(String path)throws Exception{
        done=false;
        exchange=new File(path).getCanonicalFile();
        Projects.need(exchange.getName().equals("exchange.json")&&exchange.getPath().startsWith(ctx.getDataDir().getCanonicalPath()+File.separator));
        input=new JSONArray(new String(Files.readAllBytes(exchange.toPath()),StandardCharsets.UTF_8));
        fa=input.getBoolean(1);dark=input.getBoolean(2);doc=input.getJSONArray(5);layers=doc.getJSONArray(4);selected=input.getInt(6);
        bg=dark?(input.optBoolean(9)?Color.BLACK:0xff191821):0xfffbfaff;
        fg=dark?0xfff3f0ff:0xff221e33;tint=dark?0xff302d3e:0xffefedf6;
        accent=new int[]{0xff6241c3,0xff006779,0xffa33359,0xff206643}[input.optInt(8)];
        settings.edit().putBoolean("widgetFa",fa).apply();
        switch(input.getString(0)){
            case "peek":
                screen(input.optString(13,doc.optString(0)));
                Raster preview=new Raster(ctx,doc);preview.paint(new JSONArray().put("edit"));
                ImageView view=add(new ImageView(ctx),250);view.setImageBitmap(preview.image);
                button("Edit",true,()->apply("design",doc.put(7,"").put(8,false),0));break;
            case "widget":
                JSONArray latest=new JSONArray(settings.getString("history","[]"));
                if(latest.length()>0)apply("reprint",RecentWidget.entry(settings,latest).getJSONArray(1),0);else history();
                break;
            case "font":fonts();break;
            case "editor":editor();break;
            case "calibration":calibrate();break;
            case "files":files();break;
            case "history":history();break;
            default:home();
        }
    }
    void emit(String event,String payload){
        if(done)return;done=true;
        if(dialog!=null)dialog.dismiss();
        sink.emit(event,payload);
    }
    void cancel(){emit("done","dismiss");}
    void apply(String op,Object value,Object extra)throws Exception{
        JSONArray msg=new JSONArray().put(op).put(value).put(extra);
        Files.write(exchange.toPath(),msg.toString().getBytes(StandardCharsets.UTF_8));
        emit("workshop-result","");
    }
    void commit(int index)throws Exception{
        if(layers.length()>100||doc.toString().length()>7600)throw new IllegalArgumentException("This label is full. Shorten text or remove a layer.");
        apply("layers",layers,index);
    }
    GradientDrawable background(int color,int r){GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(r));return b;}
    void screen(String title){
        refresh=null;
        if(dialog==null||!dialog.isShowing()){
            dialog=new Dialog(ctx,dark?android.R.style.Theme_Material_Dialog_NoActionBar:android.R.style.Theme_Material_Light_Dialog_NoActionBar);
            dialog.setOnCancelListener(d->cancel());
            Window window=dialog.getWindow();
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setGravity(Gravity.BOTTOM);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            window.setDimAmount(.38f);
        }
        final int direction=fa?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR;
        panel=new LinearLayout(ctx){
            protected void onMeasure(int w,int h){
                int max=(int)(ctx.getResources().getDisplayMetrics().heightPixels*.87);
                if(MeasureSpec.getMode(h)!=MeasureSpec.UNSPECIFIED)max=Math.min(max,MeasureSpec.getSize(h));
                // Keep form controls reachable above the keyboard even in landscape.
                if(fixedSample!=null)fixedSample.getLayoutParams().height=Math.min(dp(136),Math.max(0,max-dp(305)));
                super.onMeasure(w,MeasureSpec.makeMeasureSpec(max,MeasureSpec.AT_MOST));
            }
        };
        panel.setOrientation(LinearLayout.VERTICAL);panel.setLayoutDirection(direction);
        GradientDrawable surface=background(bg,0);float r=dp(26);
        surface.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});panel.setBackground(surface);
        LinearLayout row=new LinearLayout(ctx);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20),dp(10),dp(12),0);
        TextView heading=text(title,22);heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        heading.setMaxLines(2);heading.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        TextView x=text("×",26);x.setContentDescription(tr("Close"));x.setGravity(Gravity.CENTER);x.setOnClickListener(v->cancel());
        row.addView(x,dp(48),dp(48));panel.addView(row,-1,-2);
        fixedSample=null;
        ScrollView scroll=new ScrollView(ctx);scroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        body=new LinearLayout(ctx);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(20),0,dp(20),dp(22));
        scroll.addView(body);panel.addView(scroll,new LinearLayout.LayoutParams(-1,-2,1));
        dialog.setContentView(panel);
        Window window=dialog.getWindow();
        window.setNavigationBarColor(bg);
        View decor=window.getDecorView();
        decor.setSystemUiVisibility((decor.getSystemUiVisibility()&~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)|
            (dark?0:View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
        dialog.show();window.setLayout(Math.min(dp(540),ctx.getResources().getDisplayMetrics().widthPixels),-2);
        if(android.animation.ValueAnimator.areAnimatorsEnabled()){
            panel.setAlpha(.2f);panel.setTranslationY(dp(18));panel.animate().alpha(1).translationY(0).setDuration(185).start();
        }
    }
    <T extends View> T add(T v,int height){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,height<0?-2:dp(height));p.topMargin=dp(8);body.addView(v,p);return v;
    }
    TextView text(String name,int size){
        TextView v=new TextView(ctx);v.setTextColor(fg);v.setTextSize(size);v.setText(tr(name));return v;
    }
    TextView note(String s){
        TextView v=add(text(s,14),-1);v.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);return v;
    }
    void pinAction(TextView b){
        body.removeView(b);body.setPadding(dp(20),0,dp(20),dp(6));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(dp(20),dp(8),dp(20),dp(16));panel.addView(b,p);
    }
    int controlColor(){
        return dark?new int[]{0xffc7b5ff,0xff8bdbea,0xffffadcb,0xff92deb2}[input.optInt(8)]:accent;
    }
    TextView button(String title,boolean main,Action fn){
        TextView b=text(title,16);b.setTextColor(main?Color.WHITE:fg);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(50));b.setPadding(dp(10),dp(10),dp(10),dp(10));
        b.setBackground(background(main?accent:tint,17));b.setFocusable(true);b.setOnClickListener(v->perform(fn));return add(b,-1);
    }
    void button(String title,Action fn){button(title,false,fn);}
    // Keep a field close to its own label, with more room before the next pair.
    <T extends View> T formControl(T v,int height){
        add(v,height);((LinearLayout.LayoutParams)v.getLayoutParams()).topMargin=dp(2);return v;
    }
    EditText field(String s,String value){
        note(s);EditText v=new EditText(dialog.getContext());v.setText(value);v.setTextColor(fg);v.setTextSize(16);v.setBackground(background(tint,15));
        v.setFilters(new InputFilter[]{new InputFilter.LengthFilter(256)});v.setPadding(dp(14),dp(12),dp(14),dp(12));v.setSingleLine(true);v.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);v.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_LTR);return formControl(v,-1);
    }
    String str(EditText e){return e.getText().toString().trim();}
    String numeric(EditText e){return Artwork.digits(str(e),1).replace('٫','.');}
    int num(EditText e,int min,int max){int n=Integer.parseInt(numeric(e));if(n<min||n>max)throw new IllegalArgumentException(min+" – "+max);return n;}
    CheckBox check(String name,boolean value){
        CheckBox b=new CheckBox(dialog.getContext());b.setText(tr(name));b.setTextColor(fg);b.setChecked(value);
        b.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);b.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        b.setTextDirection(fa?View.TEXT_DIRECTION_RTL:View.TEXT_DIRECTION_LTR);
        b.setButtonTintList(new android.content.res.ColorStateList(
            new int[][]{{android.R.attr.state_checked},{}},new int[]{controlColor(),dark?0xffc7c3d5:0xff615b73}));
        b.setMinHeight(dp(48));return add(b,-1);
    }
    Spinner choices(String name,int value,String... list){
        note(name);Spinner spin=new Spinner(dialog.getContext());
        String[] labels=list.clone();for(int i=0;i<list.length;i++)labels[i]=tr(list[i]);
        spin.setAdapter(new ArrayAdapter<String>(dialog.getContext(),android.R.layout.simple_spinner_dropdown_item,labels){
            View align(View v){
                v.setLayoutDirection(fa?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);
                v.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);return v;
            }
            public View getView(int i,View v,ViewGroup parent){return align(super.getView(i,v,parent));}
            public View getDropDownView(int i,View v,ViewGroup parent){return align(super.getDropDownView(i,v,parent));}
        });
        spin.setSelection(value);return formControl(spin,48);
    }
    void home(){
        screen("Workshop");
        button("Resistor",true,this::resistors);button("Integrated circuit",()->component(1));button("Battery",()->component(2));button("Datasheet QR",()->component(3));
        button("Project files",this::files);button("Calibrate printer",this::calibrate);button("Appearance",this::appearance);
    }
    void appearance(){
        screen("Appearance");Spinner palette=choices("Accent",input.optInt(8),"Iris","Ocean","Rose","Forest");
        CheckBox oled=check("AMOLED black",input.optBoolean(9));button("Apply",true,()->apply("appearance",palette.getSelectedItemPosition(),oled.isChecked()));
    }
    void files(){
        screen("Project files");note("Includes images. Install custom fonts separately.");
        button("Open project or backup",true,()->pick(70));
        if(input.optJSONArray(7).length()>0)button("Back up library",()->save(72));
    }
    void pick(int code){picker.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),code);}
    void save(int code){picker.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream")
        .putExtra(Intent.EXTRA_TITLE,code==72?"Spool-library.spool":"Label.spool"),code);}
    void result(int request,int result,Intent data){
        if(result!=Activity.RESULT_OK||data==null||data.getData()==null){if(dialog==null||!dialog.isShowing())cancel();return;}
        Uri uri=data.getData();ContentResolver resolver=ctx.getContentResolver();
        if(!"content".equals(uri.getScheme())){toast("Invalid project");return;}
        screen(request==73?"Import font":"Project files");note("Working…");
        io.execute(()->{
            try{
                if(request==70){
                    JSONArray resultFile;
                    try(InputStream s=resolver.openInputStream(uri)){resultFile=Projects.parse(ctx,Projects.read(s,Projects.LIMIT));}
                    JSONArray docs=resultFile.getJSONArray(3);
                    ctx.runOnUiThread(()->{if(done)return;perform(()->{
                        if("project".equals(resultFile.getString(2)))apply("design",docs.getJSONArray(0),0);
                        else{
                            screen("Restore library");note(docs.length()+" · "+tr("Adds copies. Existing designs stay unchanged."));
                            button("Restore library",true,()->apply("library",docs,0));
                        }
                    });});
                }else if(request==73){
                    String hash,name="Custom";
                    try(InputStream s=resolver.openInputStream(uri)){hash=Projects.importFont(ctx,s);}
                    try(Cursor cursor=resolver.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                        if(cursor!=null&&cursor.moveToFirst())name=cursor.getString(0);
                    }
                    settings.edit().putString("face:"+hash,name).apply();
                    ctx.runOnUiThread(()->{if(!done)perform(()->face(hash));});
                }else{
                    try(OutputStream s=resolver.openOutputStream(uri,"wt")){
                        Projects.write(ctx,request==72?input.getJSONArray(7):new JSONArray().put(new JSONArray(doc.toString())),request==72,s);
                    }
                    ctx.runOnUiThread(()->{toast("Exported");cancel();});
                }
            }catch(Exception e){ctx.runOnUiThread(()->{toast(request==73?"Choose a TTF or OTF under 8 MB.":"Invalid project");cancel();});}
        });
    }
    void record(JSONArray args,int n){
        try{
            JSONArray copy=new JSONArray(args.toString());copy.put(1,n);
            if(copy.length()==3)for(int j=0;j<copy.getJSONArray(2).length();j++){
                JSONArray values=copy.getJSONArray(2).getJSONArray(j).getJSONArray(1);
                while(values.length()>n)values.remove(values.length()-1);
            }
            JSONArray old=new JSONArray(settings.getString("history","[]")),result=new JSONArray().put(new JSONArray().put(System.currentTimeMillis()).put(copy));
            for(int i=0;i<Math.min(23,old.length());i++)result.put(old.get(i));
            settings.edit().putString("history",result.toString()).apply();RecentWidget.refresh(ctx);
        }catch(Exception ignored){/* A completed transmission must not be reported as a print failure. */}
    }
    void pin(long time){settings.edit().putLong("widgetPin",time).apply();RecentWidget.refresh(ctx);cancel();}
    void history()throws Exception{
        screen("Print history");JSONArray rows=new JSONArray(settings.getString("history","[]"));
        if(rows.length()==0)note("No prints yet");
        else button(fa?"انتخاب برچسب ویجت":"Choose widget label",()->{
            screen(fa?"انتخاب برچسب ویجت":"Choose widget label");
            button(fa?"آخرین چاپ":"Most recent",()->pin(-1));
            for(int j=0;j<rows.length();j++){
                JSONArray job=rows.getJSONArray(j);
                long time=job.getLong(0);
                String title=job.getJSONArray(1).getJSONArray(0).getJSONArray(1).getString(0);
                button(title+"  ·  "+java.text.DateFormat.getDateTimeInstance(3,3).format(new Date(time)),time==settings.getLong("widgetPin",-1),()->pin(time));
            }
        });
        for(int i=0;i<rows.length();i++){
            JSONArray entry=rows.getJSONArray(i),args=entry.getJSONArray(1),config=args.getJSONArray(0);
            note(java.text.DateFormat.getDateTimeInstance(3,3).format(new Date(entry.getLong(0)))+"  ·  "+config.optString(9)+"  ×"+args.optInt(1));
            if(i<5){
                Raster raster=new Raster(ctx,config.getJSONArray(1));raster.paint(config);ImageView img=add(new ImageView(ctx),88);img.setImageBitmap(raster.image);
            }
            button(tr("Reprint")+"   ·   "+config.getJSONArray(1).optString(0),()->apply("reprint",args,0));
        }
        if(rows.length()>0)button("Clear history",()->{screen("Clear history");button("Clear history",true,()->{settings.edit().remove("history").remove("widgetPin").apply();RecentWidget.refresh(ctx);cancel();});});
    }
    static JSONArray series(int n,double min,double max){
        int[] e24={10,11,12,13,15,16,18,20,22,24,27,30,33,36,39,43,47,51,56,62,68,75,82,91};
        JSONArray result=new JSONArray();
        if(!(min>0&&max>=min&&max<=1e9))return result;
        for(int p=-2;p<=9;p++)for(int i=0;i<n;i++){
            int step=n<=24?10*e24[i*24/n]:(int)Math.round(100*Math.pow(10,i/(double)n));
            if(n==192&&step==919)step=920;
            BigDecimal v=BigDecimal.valueOf(step).scaleByPowerOfTen(p-2);
            if(v.doubleValue()<min||v.doubleValue()>max)continue;
            int k=p>=9?9:p>=6?6:p>=3?3:0;
            result.put(v.scaleByPowerOfTen(-k).stripTrailingZeros().toPlainString()+" "+new String[]{"","k","M","G"}[k/3]+"Ω");
        }
        return result;
    }
    void resistors(){
        screen("Resistor");
        Spinner spin=choices("Series",0,"E12","E24","E48","E96","E192");
        EditText lo=field("Minimum Ω","1000"),hi=field("Maximum Ω","10000"),tol=field("Tolerance","1%"),power=field("Power","1/4 W"),pack=field("Package","Axial"),bin=field("First bin","A01");
        pinAction(button("Preview",true,()->{
            JSONArray values=series(12<<spin.getSelectedItemPosition(),Double.parseDouble(numeric(lo)),Double.parseDouble(numeric(hi)));
            String id=numeric(bin).toUpperCase(Locale.ROOT);
            if(!id.matches("[A-Z][0-9]{2}"))throw new IllegalArgumentException("A01 … Z99");
            if(values.length()==0)throw new IllegalArgumentException("Check the resistance range.");
            screen("Batch print");note(values.length()+" · "+tr("Labels"));
            for(int i=0;i<values.length();i+=100){
                int first=i,end=Math.min(i+100,values.length());
                button((i+1)+"–"+end+"   ·   "+values.getString(i)+" – "+values.getString(end-1),i==0,()->{
                    JSONArray d=input.getJSONArray(11),ls=d.getJSONArray(4),rows=new JSONArray(),bins=new JSONArray();
                    for(int j=first;j<end;j++){
                        rows.put(values.getString(j));
                        bins.put(String.format(Locale.ROOT,"%c%02d",id.charAt(0),j+Integer.parseInt(id.substring(1))));
                    }
                    ls.getJSONArray(0).put(1,str(pack).isEmpty()?"RESISTOR":str(pack));ls.getJSONArray(1).put(1,bins.getString(0));
                    ls.getJSONArray(5).put(1,rows.getString(0));ls.getJSONArray(6).put(1,str(tol)+" · "+str(power));
                    apply("resistors",d,new JSONArray().put(new JSONArray().put(5).put(rows)).put(new JSONArray().put(1).put(bins)));
                });
            }
        }));
    }
    static JSONArray item(String kind,String v,int x,int y,int w,int h){
        return new JSONArray().put(kind).put(v).put(x).put(y).put(w).put(h).put(0).put(false).put(false).put(1).put(false).put(0).put(false);
    }
    static JSONArray label(String name,int w,int h,boolean round,JSONArray layers){
        return new JSONArray().put(name).put(w).put(h).put(round).put(layers).put("Electronics").put(1).put("").put(false).put(0);
    }
    static String url(String v){
        Uri u=Uri.parse(v);
        if(!v.matches("(?i)https?://[^\\s]+")||TextUtils.isEmpty(u.getHost())||u.getUserInfo()!=null)throw new IllegalArgumentException("Enter a datasheet URL.");
        return v;
    }
    void component(int type){
        boolean ic=type==1,qr=type==3;
        screen(ic?"Integrated circuit":qr?"Datasheet QR":"Battery");
        EditText part=field(type==2?"Battery":"Part number",type==2?"18650":"NE555"),
            name=qr?null:field(ic?"Manufacturer":"Chemistry",ic?"TI":"Li-ion"),
            pack=qr?null:field(ic?"Package":"Voltage",ic?"DIP":"3.7 V"),
            pins=qr?null:field(ic?"Pins":"Capacity",ic?"8":"3000 mAh"),
            detail=qr?null:field(ic?"Function":"Date",ic?"Timer":""),link=field("Datasheet URL","");
        button("Create label",true,()->{
            if(str(part).isEmpty())throw new IllegalArgumentException("Part number");
            String code=qr||!str(link).isEmpty()?url(str(link)):"";
            int w=code.isEmpty()?364:212;
            JSONArray ls=new JSONArray().put(item("text",qr?"DATASHEET":str(name),14,12,372,45).put(6,2).put(7,true).put(8,true))
                    .put(item("text",str(part),16,75,w,68).put(7,true).put(9,0));
            if(!qr){
                ls.put(item("text",str(pack)+" · "+str(pins)+(ic?" "+tr("Pins"):""),16,150,w,37).put(6,2).put(9,0));
                if(!str(detail).isEmpty())ls.put(item("text",str(detail),16,191,w,34).put(9,0));
            }
            if(!code.isEmpty())ls.put(item("qr",code,234,72,152,152));
            apply("design",label(str(part),50,30,false,ls),0);
        });
    }
    static String key(String profile,JSONArray stock){
        return "cal/"+profile+"/"+stock.optInt(0)+"/"+stock.optInt(1)+"/"+stock.optBoolean(2)+"/"+stock.optInt(3)+"/";
    }
    static String calKey(JSONArray config){
        JSONArray d=config.optJSONArray(1),stock=config.optJSONArray(10);
        if(stock==null)stock=new JSONArray().put(d.optInt(1)).put(d.optInt(2)).put(d.optBoolean(3)).put(d.optInt(9));
        return key(config.optString(9),stock);
    }
    void calibrate()throws Exception{
        screen("Calibrate printer");
        JSONArray stock=input.getJSONArray(4);
        String profile=input.getString(3),key=key(profile,stock);
        int width=stock.getInt(0),height=stock.getInt(1),w=width*8,h=height*8;
        note(profile+"  ·  "+(fa?"ارتفاع "+height+" × طول "+width+" م‌م":"Height "+height+" × Length "+width+" mm"));
        note("Print one target. Measure the cross from the center, then enter the correction. Positive moves right or down.");
        JSONArray ls=new JSONArray().put(item("border","Dashed",8,8,w-16,h-16)).put(item("shape","Line",w/2-1,12,2,h-24)).put(item("shape","Line",12,h/2-1,w-24,2));
        if(h>=144)ls.put(item("text","1/4   10 kΩ",w/4,18,w/2,36).put(6,2));
        for(int i=1;i<=5;i++)ls.put(item("shape","Line",w/2+6+9*i,h/2+7,i,Math.min(27,h/4)));
        Artwork.edit(ls.getJSONArray(0)).put(8,stock.optBoolean(2)?1:0);
        if(input.getString(0).equals("home"))button("Create test label",()->apply("design",label("Calibration",width,height,stock.optBoolean(2),ls).put(9,stock.optInt(3)),0));
        else note(fa?"برای ساخت نمونه، از صفحهٔ خانه به کارگاه و تنظیم دقیق چاپگر بروید.":"To make a test label, open Workshop → Calibrate printer from Home.");
        EditText x=field("X · mm",String.valueOf(settings.getInt(key+"x",0)/8f)),y=field("Y · mm",String.valueOf(settings.getInt(key+"y",0)/8f)),
            darkness=field("Darkness",Integer.toString(settings.getInt(key+"dark",input.optInt(10))));
        button("Apply",true,()->{
            int dx=Math.round(Float.parseFloat(numeric(x))*8),dy=Math.round(Float.parseFloat(numeric(y))*8),cut=num(darkness,32,224);
            if(!Float.isFinite(Float.parseFloat(numeric(x)))||!Float.isFinite(Float.parseFloat(numeric(y)))||dx< -40||dy< -40||dx>40||dy>40)throw new IllegalArgumentException("±5 mm");
            settings.edit().putInt(key+"x",dx).putInt(key+"y",dy).putInt(key+"dark",cut).apply();
            apply("calibration",cut,0);
        });
    }
    JSONArray selected(){return layers.optJSONArray(selected);}
    int W(){return doc.optInt(1)*8;}
    int H(){return doc.optInt(2)*8;}
    void editor()throws Exception{
        screen("Tools");
        JSONArray a=selected();
        if(a!=null){
            boolean locked=Artwork.flag(a,0),hidden=Artwork.flag(a,1);
            String kind=a.getString(0);
            if(!locked&&!hidden){
                if(kind.equals("text")){button("Text layout",true,()->options(a));button("Custom fonts",this::fonts);}
                if(kind.equals("picture"))button("Crop & tone",true,()->options(a));
                if(kind.matches("arrow|dimension|table|ink|border"))button("Edit",true,()->options(a));
            }
            button(locked?"Unlock":"Lock",()->{Artwork.edit(a).put(0,locked?0:1);commit(selected);});
            button(hidden?"Show":"Hide",()->{Artwork.edit(a).put(1,hidden?0:1);commit(selected);});
        }
        button("Drawing tools",a==null,this::drawing);
        button("Guides",this::guides);button("Distribute",this::distribute);
        button("Layers",this::layerStack);button("Export .spool",()->save(71));
    }
    void guides(){
        screen("Guides");CheckBox snap=check("Snap",settings.getBoolean("snap",true)),
            grid=check("Millimeter grid",settings.getBoolean("grid",false)),ruler=check("Rulers",settings.getBoolean("rulers",false));
        button("Apply",true,()->{settings.edit().putBoolean("snap",snap.isChecked()).putBoolean("grid",grid.isChecked()).putBoolean("rulers",ruler.isChecked()).apply();apply("settings",0,0);});
    }
    String layerName(JSONArray a,int i){
        String name="text".equals(a.optString(0))?a.optString(1):tr(a.optString(0));
        if(!fa&&!"text".equals(a.optString(0))&&!name.isEmpty())name=name.substring(0,1).toUpperCase(Locale.ROOT)+name.substring(1);
        return (fa?"\u200f":"\u200e")+(i+1)+"   \u2068"+name.substring(0,Math.min(30,name.length()))+"\u2069";
    }
    void layerStack()throws Exception{
        screen("Layers");note("Hold and drag to reorder.");
        for(int i=layers.length()-1;i>=0;i--){
            int id=i;JSONArray a=layers.getJSONArray(i);
            TextView v=button((Artwork.flag(a,0)?"◆  ":"")+(Artwork.flag(a,1)?"◌  ":"")+layerName(a,i),i==selected,()->{selected=id;editor();});
            if(!Artwork.flag(a,0))v.setOnLongClickListener(b->b.startDragAndDrop(ClipData.newPlainText("Layer",""),new View.DragShadowBuilder(b),id,0));
            v.setOnDragListener((target,e)->{
                if(!(e.getLocalState() instanceof Integer))return false;
                if(e.getAction()==DragEvent.ACTION_DRAG_ENTERED)target.setAlpha(.45f);
                if(e.getAction()==DragEvent.ACTION_DRAG_EXITED||e.getAction()==DragEvent.ACTION_DRAG_ENDED)target.setAlpha(1);
                if(e.getAction()==DragEvent.ACTION_DROP)perform(()->{
                    int from=(int)e.getLocalState();
                    Object moving=layers.remove(from);JSONArray reordered=new JSONArray();
                    for(int k=0;k<=layers.length();k++)reordered.put(k==id?moving:layers.get(k<id?k:k-1));
                    layers=reordered;doc.put(4,layers);commit(id);
                });return true;
            });
        }
    }
    void distribute()throws Exception{
        screen("Distribute");note("Choose at least three visible, unlocked layers.");
        LinkedHashMap<JSONArray,CheckBox> chosen=new LinkedHashMap<>();
        for(int i=0;i<layers.length();i++){
            JSONArray a=layers.getJSONArray(i);
            if(!Artwork.flag(a,0)&&!Artwork.flag(a,1))chosen.put(a,check(layerName(a,i),true));
        }
        for(int axis:new int[]{2,3})button(axis==2?"Horizontal":"Vertical",()->{
            ArrayList<JSONArray> list=new ArrayList<>();for(JSONArray a:chosen.keySet())if(chosen.get(a).isChecked())list.add(a);
            distribute(list,axis);commit(selected);
        });
    }
    static void distribute(List<JSONArray> list,int axis)throws Exception{
        int n=list.size();if(n<3)throw new IllegalArgumentException("Choose at least three visible, unlocked layers.");
        list.sort(Comparator.comparingInt(a->a.optInt(axis)));
        double x=list.get(0).getInt(axis);
        JSONArray last=list.get(n-1);
        double gap=last.getInt(axis)+last.getInt(axis+2)-x;
        for(JSONArray a:list)gap-=a.getInt(axis+2);
        if(gap<0)throw new IllegalArgumentException("Spread the outer layers farther apart.");
        gap/=n-1;
        for(JSONArray a:list){a.put(axis,(int)Math.round(x));x+=gap+a.getInt(axis+2);}
    }
    void drawing(){
        screen("Drawing tools");
        button("Freehand",true,this::sketch);
        for(String kind:new String[]{"arrow","dimension","table","border","qr"})button(kind.equals("qr")?"Datasheet QR":kind.substring(0,1).toUpperCase(Locale.ROOT)+kind.substring(1),()->{
            int w=kind.equals("border")?W()-12:Math.round(W()*.78f),h=kind.equals("table")?Math.round(H()*.68f):kind.equals("border")?H()-12:Math.min(H()/2,kind.equals("arrow")?32:65);
            if(kind.equals("qr")){
                screen("Datasheet QR");EditText link=field("Datasheet URL","");
                button("Add",true,()->{int z=Math.min(W(),H())*3/4;layers.put(item("qr",url(str(link)),(W()-z)/2,(H()-z)/2,z,z));commit(layers.length()-1);});return;
            }
            JSONArray a=item(kind,kind.equals("border")?"Double":kind.equals("table")?"Part|Value|Qty\nA01|1 kΩ|20\nA02|10 kΩ|30":"",(W()-w)/2,(H()-h)/2,w,h);
            if(kind.equals("border")&&doc.optBoolean(3))Artwork.edit(a).put(8,1);
            layers.put(a);selected=layers.length()-1;options(a);
        });
    }
    void face(String key)throws Exception{
        if("font".equals(input.optString(0))){apply("font",key,0);return;}
        JSONArray a=selected();Artwork.edit(a).put(13,key);a.put(6,0).put(12,false);commit(selected);
    }
    void fonts(){
        screen("Custom fonts");button("Import font",true,()->pick(73));
        for(String k:settings.getAll().keySet())if(k.startsWith("face:")){
            String hash=k.substring(5);
            note(settings.getString(k,"Font"));
            TextView v=button(input.optString(0).equals("font")?input.optString(12):selected().optString(1),false,()->face(hash));v.setTypeface(Artwork.font(ctx,hash));v.setTextSize(21);
        }
    }
    void sketch(){
        screen("Freehand");
        JSONArray paths=new JSONArray();JSONArray a=item("ink","[]",0,0,W(),H());
        int ww=Math.min(dp(310),ctx.getResources().getDisplayMetrics().widthPixels-dp(42));
        int hh=Math.min(dp(370),ww*H()/W());
        View pad=new View(ctx){
            public boolean onTouchEvent(MotionEvent e){
                if(e.getActionMasked()==0){getParent().requestDisallowInterceptTouchEvent(true);paths.put(new JSONArray());}
                if(e.getActionMasked()==1||e.getActionMasked()==3)getParent().requestDisallowInterceptTouchEvent(false);
                JSONArray line=paths.optJSONArray(paths.length()-1);
                if(line==null)return true;
                int x=Math.max(0,Math.min(1000,Math.round(e.getX()*1000/getWidth()))),y=Math.max(0,Math.min(1000,Math.round(e.getY()*1000/getHeight())));
                JSONArray last=line.optJSONArray(line.length()-1);
                if(last!=null&&Math.hypot(last.optInt(0)-x,last.optInt(1)-y)<5)return true;
                if(paths.toString().length()+doc.toString().length()-a.optString(1).length()<7350)line.put(new JSONArray().put(x).put(y));
                else if(e.getActionMasked()==0)toast("This label is full. Shorten text or remove a layer.");
                invalidate();return true;
            }
            protected void onDraw(Canvas c){
                c.drawColor(Color.WHITE);
                try{a.put(1,paths.toString());c.scale(getWidth()/(float)W(),getHeight()/(float)H());Artwork.extra(null,c,a,new Paint(Paint.ANTI_ALIAS_FLAG),W(),H());}catch(Exception ignored){}
            }
        };
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(Math.min(ww,hh*W()/H()),hh);lp.gravity=Gravity.CENTER;body.addView(pad,lp);
        EditText pen=field("Stroke · dots","3");
        button("Undo",()->{if(paths.length()>0)paths.remove(paths.length()-1);pad.invalidate();});
        button("Add",true,()->{
            boolean hasLine=false;for(int j=0;j<paths.length();j++)if(paths.getJSONArray(j).length()>1)hasLine=true;
            if(!hasLine)throw new IllegalArgumentException("Freehand");
            a.put(1,paths.toString());Artwork.edit(a).put(5,num(pen,1,12));layers.put(a);commit(layers.length()-1);
        });
    }
    SeekBar slider(String name,JSONArray o,int i,int min,int max){
        TextView header=note(tr(name)+"   "+o.optInt(i));
        SeekBar bar=add(new SeekBar(dialog.getContext()),40);
        android.content.res.ColorStateList tone=android.content.res.ColorStateList.valueOf(controlColor());
        bar.setProgressTintList(tone);bar.setThumbTintList(tone);
        bar.setMax(max-min);bar.setProgress(o.optInt(i)-min);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int value,boolean user){
                try{o.put(i,value+min);}catch(Exception ignored){}
                header.setText(tr(name)+"   "+(value+min));if(refresh!=null)refresh.run();
            }
        });
        return bar;
    }
    Spinner choice(JSONArray o,int i,String title,String... options){
        Spinner spin=choices(title,o.optInt(i),options);
        spin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> v){}
            public void onItemSelected(AdapterView<?> v,View child,int index,long id){
                try{o.put(i,index);}catch(Exception ignored){}
                if(refresh!=null)refresh.run();
            }
        });
        return spin;
    }
    void options(JSONArray a)throws Exception{
        String kind=a.getString(0);JSONArray o=Artwork.edit(a);
        boolean picture=kind.equals("picture"),text=kind.equals("text");
        screen(picture?"Crop & tone":text?"Text layout":"Drawing tools");
        ImageView preview=new ImageView(ctx);fixedSample=preview;
        preview.setPadding(dp(20),dp(6),dp(20),dp(6));panel.addView(preview,1,new LinearLayout.LayoutParams(-1,dp(136)));
        Raster raster=new Raster(ctx,doc);
        ArrayList<Action> edits=new ArrayList<>();
        if(text){
            a.put(12,false);
            int[] bounds={a.getInt(2),a.getInt(3),a.getInt(4),a.getInt(5)};
            choice(o,2,"Layout","Standard","Vertical","Upper arc","Lower arc");
            slider("Arc · °",o,18,30,350);
            choice(o,3,"Direction","Automatic","Left to right","Right to left");
            choice(o,4,"Digits","Original","English","فارسی");
            CheckBox invert=check("White on black",a.optBoolean(8));invert.setOnCheckedChangeListener((b,v)->refresh.run());
            edits.add(()->{
                a.put(8,invert.isChecked());
                if(doc.optBoolean(3)&&o.optInt(2)>=2)a.put(2,0).put(3,0).put(4,W()).put(5,H());
                else for(int i=0;i<4;i++)a.put(i+2,bounds[i]);
            });
        }else if(picture){
            choice(o,14,"Thermal finish","Original","Logo","Photo","Ordered");
            slider("Brightness",o,15,-100,100);slider("Contrast",o,16,-100,100);slider("Sharpness",o,17,0,100);
            choice(o,8,"Mask","Rectangle","Oval","Rounded","Diamond");
            note("Crop");
            slider("Left %",o,9,0,99);slider("Top %",o,10,0,99);
            SeekBar cropW=slider("Width %",o,11,1,100),cropH=slider("Height %",o,12,1,100);
            edits.add(()->{
                for(int j=9;j<=10;j++){
                    int limit=100-o.optInt(j);
                    if(o.optInt(j+2)>limit){
                        o.put(j+2,limit);
                        (j==9?cropW:cropH).setProgress(limit-1);
                    }
                }
            });
        }else{
            slider("Stroke · dots",o,5,1,12);
            if(kind.equals("dimension")){
                EditText caption=field("Caption · blank for mm",a.getString(1));
                edits.add(()->a.put(1,str(caption)));
            }
            if(kind.equals("border")){
                String[] styles={"Dashed","Dots","Double","Ornate"};
                Spinner s=choices("Border",Math.max(0,Arrays.asList(styles).indexOf(a.getString(1))),styles);
                choice(o,8,"Outline","Rectangle","Round");
                edits.add(()->a.put(1,styles[s.getSelectedItemPosition()]));
                s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
                    public void onNothingSelected(AdapterView<?> p){}
                    public void onItemSelected(AdapterView<?> p,View v,int j,long id){if(refresh!=null)refresh.run();}
                });
            }
            if(kind.equals("table")){
                slider("Rows",o,6,1,12);slider("Columns",o,7,1,12);
                EditText cells=field("One row per line · separate cells with |",a.getString(1));cells.setSingleLine(false);
                cells.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1600)});cells.setMinLines(3);
                edits.add(()->a.put(1,cells.getText().toString()));
            }
        }
        Action update=()->{for(Action e:edits)e.run();};
        Runnable repaint=()->{
            try{update.run();raster.paint(new JSONArray().put("edit"));preview.setImageBitmap(raster.image);preview.invalidate();}
            catch(Exception ignored){}
        };
        refresh=()->{preview.removeCallbacks(repaint);preview.postDelayed(repaint,48);};
        for(int i=0;i<body.getChildCount();i++)if(body.getChildAt(i) instanceof EditText)
            ((EditText)body.getChildAt(i)).addTextChangedListener(new TextWatcher(){
                public void beforeTextChanged(CharSequence s,int start,int count,int after){}
                public void onTextChanged(CharSequence s,int start,int before,int count){}
                public void afterTextChanged(Editable s){if(refresh!=null)refresh.run();}
            });
        repaint.run();
        pinAction(button("Apply",true,()->{
            update.run();
            if(kind.equals("table")){
                String[] rows=a.getString(1).split("\n",-1);
                for(String r:rows)if(rows.length>o.getInt(6)||r.split("\\|",-1).length>o.getInt(7))
                    throw new IllegalArgumentException("Add rows or columns to fit the cells.");
            }
            commit(selected);
        }));
    }
}
