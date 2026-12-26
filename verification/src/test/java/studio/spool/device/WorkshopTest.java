package studio.spool.device;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.moi.scheme.MoiView;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import org.json.JSONArray;
import java.nio.file.*;
import java.nio.file.Path;
import java.util.*;
import java.io.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WorkshopTest {
    Activity ctx;
    JSONArray fixtures;
    @Before public void setup()throws Exception{
        ctx=Robolectric.buildActivity(Activity.class).setup().get();
        fixtures=new JSONArray(new String(Files.readAllBytes(Paths.get(System.getProperty("spool.fixtures"),"templates.json")),"UTF-8"));
    }
    JSONArray config(JSONArray doc){
        return new JSONArray().put("proof").put(doc).put(-1).put(false).put(160).put(false).put(false).put(0).put(false).put("M220");
    }
    @Test public void allSeries()throws Exception{
        for(int n:new int[]{12,24,48,96,192})assertEquals(n,Studio.series(n,100,999).length());
        JSONArray values=Studio.series(12,1000,10000);
        assertEquals(13,values.length());assertEquals("4.7 kΩ",values.getString(8));assertEquals("10 kΩ",values.getString(12));
        assertEquals(0,Studio.series(12,100,10).length());
        assertEquals("۱۲۳ abc",Artwork.digits("123 abc",2));
        assertEquals("123",Artwork.digits("۱٢3",1));
        assertThrows(IllegalArgumentException.class,()->Studio.url("file:///bad"));
        assertEquals("https://example.com/data.pdf",Studio.url("https://example.com/data.pdf"));
    }
    @Test public void paperCalibrationMovesProof()throws Exception{
        JSONArray d=Studio.label("test",50,50,false,new JSONArray().put(Studio.item("shape","Line",100,100,70,3)));
        JSONArray proof=config(d);Raster a=Raster.proof(ctx,proof);
        String key=Studio.calKey(proof);
        ctx.getSharedPreferences("paper",0).edit().putInt(key+"x",8).commit();
        Raster b=Raster.proof(ctx,proof);
        assertFalse(Arrays.equals(a.packet,b.packet));assertEquals(Color.WHITE,b.image.getPixel(101,101));assertEquals(Color.BLACK,b.image.getPixel(109,101));
        ctx.getSharedPreferences("paper",0).edit().clear().commit();
    }
    @Test public void printOnlyVisible()throws Exception{
        JSONArray doc=fixtures.getJSONArray(50),a=doc.getJSONArray(4).getJSONArray(5);
        byte[] base=Raster.proof(ctx,config(doc)).packet;
        Artwork.edit(a).put(0,1);assertArrayEquals(base,Raster.proof(ctx,config(doc)).packet);
        Artwork.edit(a).put(1,1);assertFalse(Arrays.equals(base,Raster.proof(ctx,config(doc)).packet));
    }
    @Test public void advancedGraphics()throws Exception{
        for(String kind:new String[]{"arrow","dimension","ink","table","border","text","picture"}){
            String value=kind.equals("ink")?"[[[10,80],[500,350],[990,900]]]":kind.equals("table")?"A|B|C\n10|20|30":kind.equals("picture")?"nidec":kind.equals("border")?"Dashed":"اسپول ABC ۱۲";
            JSONArray a=Studio.item(kind,value,10,10,380,380);
            JSONArray o=Artwork.edit(a);
            JSONArray doc=Studio.label("test",50,50,false,new JSONArray().put(a));
            for(int i=0;i<4;i++){
                o.put(2,i).put(14,i).put(8,i);
                Projects.validate(doc);
                assertNotNull(kind,Raster.proof(ctx,config(doc)).packet);
            }
        }
    }
    @Test public void evenlySpaced(){
        List<JSONArray> items=new ArrayList<>();
        for(int x:new int[]{5,100,155})items.add(Studio.item("text","x",x,0,20,20));
        try{Studio.distribute(items,2);}catch(Exception e){fail(e.toString());}
        assertEquals(80,items.get(1).optInt(2));
    }
    @Test public void portablePicturesAndTemplates()throws Exception{
        Bitmap bmp=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);bmp.eraseColor(Color.BLACK);
        String file=UUID.randomUUID()+".png";try(FileOutputStream s=ctx.openFileOutput(file,0)){bmp.compress(Bitmap.CompressFormat.PNG,100,s);}
        JSONArray a=Studio.item("picture",file,30,30,220,220);Artwork.edit(a).put(8,3);
        JSONArray doc=Studio.label("shared",50,50,false,new JSONArray().put(a));
        JSONArray many=new JSONArray().put(doc).put(fixtures.getJSONArray(50).put(8,true));
        Raster first=Raster.proof(ctx,config(doc));
        ByteArrayOutputStream data=new ByteArrayOutputStream();Projects.write(ctx,many,true,data);
        String payload=data.toString("UTF-8");assertFalse(payload.contains(file));assertTrue(payload.contains("base64"));
        JSONArray opened=Projects.parse(ctx,payload).getJSONArray(3);
        assertTrue(opened.getJSONArray(1).getBoolean(8));assertArrayEquals(first.packet,Raster.proof(ctx,config(opened.getJSONArray(0))).packet);
        assertThrows(Exception.class,()->Projects.parse(ctx,payload.replace("base64","file")));
        JSONArray bad=Studio.label("bad",50,50,false,new JSONArray().put(Studio.item("picture","../../file",0,0,200,200)));
        assertThrows(Exception.class,()->Projects.parse(ctx,new JSONArray().put("Spool").put(1).put("project").put(new JSONArray().put(bad)).toString()));
        JSONArray wrong=Studio.item("table","",0,0,55,50);Artwork.edit(wrong).put(6,99999);
        assertThrows(Exception.class,()->Projects.validate(Studio.label("bad",50,50,false,new JSONArray().put(wrong))));
    }
    @Test public void readDesktopAndExportPortable()throws Exception{
        Path source=Paths.get(System.getProperty("spool.fixtures"),"workshop.spool");
        JSONArray project=Projects.parse(ctx,new String(Files.readAllBytes(source),"UTF-8"));
        JSONArray doc=project.getJSONArray(3).getJSONArray(0);
        assertEquals(2,Artwork.style(doc.getJSONArray(4).getJSONArray(0)).getInt(2));
        Raster r=Raster.proof(ctx,config(doc));assertNotNull(r.packet);
        Path dir=Paths.get(System.getProperty("spool.catalog"));Files.createDirectories(dir);
        try(OutputStream s=Files.newOutputStream(dir.resolve("curve.png"))){r.image.compress(Bitmap.CompressFormat.PNG,100,s);}
        try(OutputStream s=Files.newOutputStream(dir.resolve("android.spool"))){Projects.write(ctx,project.getJSONArray(3),false,s);}
    }
    @Test public void libraryCatalog()throws Exception{
        for(int i=0;i<fixtures.length();i++)try{Projects.validate(fixtures.getJSONArray(i));}catch(Exception e){fail(i+" "+fixtures.getJSONArray(i).optString(0)+" "+e);}
    }
    @Test public void thermalProcessing(){
        int[] pixels=new int[256];for(int i=0;i<pixels.length;i++)pixels[i]=Color.rgb(i,i,i);
        int[] before=pixels.clone();
        Artwork.tone(pixels,16,16,Artwork.style(null));
        assertArrayEquals(before,pixels);
        for(int mode=1;mode<=3;mode++){
            int[] p=before.clone();JSONArray o=Artwork.style(null);
            try{o.put(14,mode);}catch(Exception e){fail();}
            Artwork.tone(p,16,16,o);
            for(int pixel:p)assertTrue(pixel==Color.BLACK||pixel==Color.WHITE);
        }
    }
    @Test public void importFontAndRender()throws Exception{
        try(InputStream s=ctx.getAssets().open("content/fonts/DMSans.ttf")){
            String id=Projects.importFont(ctx,s);assertEquals(64,id.length());
            JSONArray a=Studio.item("text","Spool",10,10,300,100);
            Artwork.edit(a).put(13,id);
            assertNotNull(Raster.proof(ctx,config(Studio.label("test",50,50,false,new JSONArray().put(a)))).packet);
        }
        assertThrows(Exception.class,()->Projects.importFont(ctx,new ByteArrayInputStream(new byte[24])));
    }
    @Test public void workshopScreensAndHistory()throws Exception{
        MoiView.Channel channel=new MoiView.Channel(){
            public boolean emit(String n,String d){return true;}
            public boolean onUi(Runnable r){r.run();return true;}
            public void ready(boolean r){}
            public boolean alive(){return true;}
        };
        Studio ui=new Studio(ctx,null,ctx.getSharedPreferences("paper",0),channel);
        File file=new File(ctx.getFilesDir(),"exchange.json");
        JSONArray d=fixtures.getJSONArray(50);
        JSONArray job=new JSONArray().put(config(d)).put(3).put(new JSONArray().put(new JSONArray().put(5).put(new JSONArray().put("1k").put("2k").put("3k"))));
        ui.record(job,2);
        JSONArray stored=new JSONArray(ui.settings.getString("history","[]")).getJSONArray(0).getJSONArray(1);
        assertEquals(2,stored.getInt(1));assertEquals(2,stored.getJSONArray(2).getJSONArray(0).getJSONArray(1).length());
        for(boolean rtl:new boolean[]{false,true}){
            JSONArray req=new JSONArray().put("home").put(rtl).put(rtl).put("M220").put(new JSONArray("[50,50,false]")).put(d).put(5).put(new JSONArray()).put(0).put(false).put(160).put(d);
            Files.write(file.toPath(),req.toString().getBytes("UTF-8"));ui.open(file.getAbsolutePath());assertTrue(ui.dialog.isShowing());
            ui.resistors();ui.component(1);ui.component(2);ui.component(3);ui.editor();ui.drawing();ui.guides();ui.distribute();ui.layerStack();
            ui.options(ui.selected());ui.sketch();ui.history();ui.calibrate();ui.files();ui.appearance();ui.cancel();
        }
        ui.close();
    }

    @Test public void reprintAndWidgetLoadOnlyTheTransferredRows()throws Exception{
        List<String> events=new ArrayList<>();
        Studio ui=new Studio(ctx,null,ctx.getSharedPreferences("paper",0),new MoiView.Channel(){
            public boolean emit(String n,String d){events.add(n);return true;}
            public boolean onUi(Runnable r){r.run();return true;}
            public void ready(boolean r){}
            public boolean alive(){return true;}
        });
        JSONArray label=fixtures.getJSONArray(50);
        JSONArray batch=new JSONArray("[[5,[\"1 kΩ\",\"10 kΩ\",\"100 kΩ\"]]]");
        JSONArray job=new JSONArray().put(config(label)).put(3).put(batch);
        ui.record(job,2);
        File file=new File(ctx.getFilesDir(),"exchange.json");
        for(boolean rtl:new boolean[]{false,true}){
            for(String route:new String[]{"history","widget"}){
                events.clear();
                JSONArray req=new JSONArray().put(route).put(rtl).put(!rtl).put("M220").put(new JSONArray("[50,50,false]")).put(label).put(-1).put(new JSONArray()).put(0).put(false).put(160).put(label);
                Files.write(file.toPath(),req.toString().getBytes("UTF-8"));
                ui.open(file.getAbsolutePath());
                if(route.equals("history")){
                    assertTrue(events.isEmpty());
                    assertTrue(ui.body.getChildAt(ui.body.getChildCount()-2).performClick());
                }
                assertEquals(Collections.singletonList("workshop-result"),events);
                JSONArray result=new JSONArray(new String(Files.readAllBytes(file.toPath()),"UTF-8"));
                assertEquals("reprint",result.getString(0));
                assertEquals(2,result.getJSONArray(1).getInt(1));
                assertEquals(2,result.getJSONArray(1).getJSONArray(2).getJSONArray(0).getJSONArray(1).length());
            }
        }
        ui.close();
    }
}
