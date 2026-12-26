package studio.spool.device;

import android.app.Activity;
import android.graphics.*;
import android.view.*;
import android.os.SystemClock;
import org.moi.scheme.MoiView;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import org.json.JSONArray;
import java.nio.file.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RenderTest {
    private static byte[] read(String file) throws Exception {
        return Files.readAllBytes(Paths.get(System.getProperty("spool.fixtures"),file));
    }
    private JSONArray designs;
    @Before public void setup() throws Exception { designs=new JSONArray(new String(read("templates.json"),"UTF-8")); }
    private Raster render(int i) throws Exception {
        return Raster.proof(RuntimeEnvironment.getApplication(), new JSONArray().put("proof").put(designs.get(i)).put(-1).put(false).put(160).put(false).put(false).put(0).put(false));
    }
    private JSONArray proofConfig(int width,int height,String profile) throws Exception {
        JSONArray d=designs.getJSONArray(0).put(1,width).put(2,height);
        return new JSONArray().put("proof").put(d).put(-1).put(false).put(160).put(false).put(false).put(0).put(false).put(profile);
    }
    @Test public void profilesAndWireLimits() throws Exception {
        for(String profile:new String[]{"M110","M120","M220"}){
            int max=profile.equals("M220")?75:50;
            Raster r=Raster.proof(RuntimeEnvironment.getApplication(),proofConfig(max,150,profile));
            int stride=profile.equals("M220")?72:48;
            assertEquals(16+stride*1200,r.packet.length);
            assertEquals(stride,r.packet[4]);
            byte[] job=M220.job(profile,"Phomemo "+profile,r.packet);
            if(profile.equals("M220"))assertArrayEquals(r.packet,job);
            else{
                assertArrayEquals(new byte[]{27,78,13,5,27,78,4,8,31,17,10},java.util.Arrays.copyOf(job,11));
                assertArrayEquals(r.packet,java.util.Arrays.copyOfRange(job,11,job.length));
            }
            for(int[] pair:new int[][]{{19,30},{max+1,30},{50,9},{50,151}}){
                try{Raster.proof(RuntimeEnvironment.getApplication(),proofConfig(pair[0],pair[1],profile));fail("Invalid roll accepted");}
                catch(IllegalArgumentException expected){}
            }
            assertEquals(profile,M220.detect("Phomemo "+profile+"-123"));
        }
        assertEquals("M220",M220.detect("Q198-example"));
        assertEquals("",M220.detect("M1100"));
        try{M220.job("M220","M120",render(2).packet);fail("mismatch");}catch(IllegalStateException expected){}
    }
    @Test public void m221CentersWithoutShiftingOtherGapModels() throws Exception {
        PrinterProfile model=PrinterProfile.P221;
        int[] pixels=new int[328*80];
        java.util.Arrays.fill(pixels,Color.WHITE);
        pixels[0]=pixels[327]=Color.BLACK;
        byte[] job=model.job("Phomemo M221-23",model.pack(pixels,328,80,160,false));
        assertArrayEquals(new byte[]{27,78,13,5,27,78,4,10,31,17,10,29,118,48,0,72,0,80,0},
            java.util.Arrays.copyOf(job,19));
        assertEquals(8,job[19+15]);
        assertEquals(16,job[19+56]);
        assertArrayEquals(new byte[]{31,(byte)240,5,0,31,(byte)240,3,0},
            java.util.Arrays.copyOfRange(job,job.length-8,job.length));
        assertEquals(16+72*1200,Raster.proof(RuntimeEnvironment.getApplication(),proofConfig(75,150,"M221")).packet.length);
        assertThrows(IllegalStateException.class,()->model.job("M220",job));
    }
    @Test public void pocketFramesAndProofAreIdenticalAtBothResolutions() throws Exception {
        for(PrinterProfile m:new PrinterProfile[]{PrinterProfile.M02,PrinterProfile.M02S}){
            Raster r=Raster.proof(RuntimeEnvironment.getApplication(),proofConfig(53,150,m.id).put(5,true));
            byte[] job=m.job("Mr.in_"+m.id,r.packet);
            int h=m==PrinterProfile.M02?1200:1772, stride=m.dots/8;
            assertEquals(h,r.image.getHeight());
            assertEquals(m==PrinterProfile.M02?424:626,r.image.getWidth());
            assertArrayEquals(new byte[]{27,64,27,97,1},java.util.Arrays.copyOf(job,5));
            int pos=5;
            int[] scan=new int[m.dots];
            for(int y=0;y<h;y++){
                if(y%255==0){
                    assertArrayEquals(new byte[]{29,118,48,0,(byte)stride,0,(byte)Math.min(255,h-y),0},
                        java.util.Arrays.copyOfRange(job,pos,pos+8));
                    pos+=8;
                }
                r.image.getPixels(scan,0,m.dots,(r.image.getWidth()-m.dots)/2,y,m.dots,1);
                byte[] row=new byte[stride];
                for(int x=0;x<m.dots;x++)if(scan[x]==Color.BLACK)row[x/8]|=128>>(x%8);
                assertArrayEquals(row,java.util.Arrays.copyOfRange(job,pos,pos+stride));
                pos+=stride;
            }
            assertArrayEquals(new byte[]{27,100,2},java.util.Arrays.copyOfRange(job,pos,job.length));
            assertEquals(m.id,PrinterProfile.detect("Mr.in_"+m.id));
            assertThrows(IllegalArgumentException.class,()->Raster.proof(RuntimeEnvironment.getApplication(),proofConfig(54,50,m.id)));
            assertThrows(IllegalArgumentException.class,()->Raster.proof(RuntimeEnvironment.getApplication(),proofConfig(53,50,m.id).put(7,2)));
            assertThrows(IllegalStateException.class,()->m.job("Q198",r.packet));
            assertThrows(IllegalStateException.class,()->m.job("M02 Pro",r.packet));
        }
    }
    @Test public void newPrintersBatchAndM02sCode128Scans() throws Exception {
        for(String name:new String[]{"M221","M02","M02S"}){
            TestWriter out=new TestWriter();
            JSONArray args=series(50,5,"1k","10k");
            args.getJSONArray(0).put(9,name);
            assertEquals(2,LabelQueue.run(RuntimeEnvironment.getApplication(),name,args,()->false,out));
            assertFalse(java.util.Arrays.equals(out.packets.get(0),out.packets.get(1)));
        }
        Bitmap b=Raster.proof(RuntimeEnvironment.getApplication(),proofConfig(50,30,"M02S")).image;
        assertEquals("M308-A2",scan(Bitmap.createBitmap(b,0,210,b.getWidth(),115)));
    }
    @Test public void paperNeverChangesPrintedDots() throws Exception {
        byte[] reference=read("reference.bin");
        for(int i=0;i<8;i++){
            designs.getJSONArray(2).put(9,i);
            assertArrayEquals(reference,render(2).packet);
        }
    }
    private static Paper.Sheet makeSheet(){
        Activity activity=Robolectric.buildActivity(Activity.class).setup().get();
        return new Paper.Sheet(activity,new MoiView.Channel(){
            public boolean emit(String k,String s){return true;}
            public boolean alive(){return true;}
            public boolean onUi(Runnable r){r.run();return true;}
            public void ready(boolean flag){assertTrue(flag);}
        });
    }
    @Test public void stockFollowsPageAndStaysOutOfTheInk() throws Exception {
        Paper.Sheet view=makeSheet();
        view.layout(0,0,512,512);
        Bitmap preview=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888);
        java.util.Set<Integer> centers=new java.util.HashSet<>();
        for(int i:new int[]{0,1,2,3,4,5,6,7,1}){
            JSONArray doc=new JSONArray().put("Stock").put(50).put(50).put(true).put(new JSONArray()).put(9,i);
            view.sync(new JSONArray().put("edit").put(doc).put(-1).put(false));
            preview.eraseColor(Color.TRANSPARENT);
            view.draw(new Canvas(preview));
            centers.add(preview.getPixel(256,256));
            Bitmap ink=Bitmap.createBitmap(400,400,Bitmap.Config.ARGB_8888);
            ink.eraseColor(Color.WHITE);
            new Canvas(ink).drawPicture(view.editorInk);
            assertEquals(Color.WHITE,ink.getPixel(200,200));
            if(i==1||i==2||i==4||i==5){
                assertNotNull(view.paperFace);
                assertEquals(256,view.paperFace.getWidth());
                assertNotEquals(preview.getPixel(256,95),preview.getPixel(256,400));
                assertTrue(Color.alpha(preview.getPixel(60,60))<255);
            }
        }
        assertEquals(8,centers.size());
    }
    @Test public void clearFilmTracksThemeAndLetsWorkspaceDotsThrough() throws Exception {
        Paper.Sheet view=makeSheet();
        view.layout(0,0,512,512);
        Bitmap screen=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888);
        JSONArray d=designs.getJSONArray(0).put(1,20).put(2,20).put(3,true).put(4,new JSONArray()).put(9,3);
        JSONArray cfg=new JSONArray().put("edit").put(d).put(-1).put(true);
        view.sync(cfg);
        view.draw(new Canvas(screen));
        GelFilm film=view.film;
        assertNotNull(film);
        int middle=Color.red(screen.getPixel(256,256));
        int background=Color.red(screen.getPixel(3,3));
        assertTrue(background<middle&&middle<155);
        int dot=Math.round(view.dp*8*(1+2*Math.round((256/view.dp-8)/16)));
        assertTrue(Color.red(screen.getPixel(dot,dot))>Color.red(screen.getPixel(dot+3,dot)));
        view.sync(cfg.put(3,false));
        view.draw(new Canvas(screen));
        assertSame(film,view.film);
        assertTrue(Color.red(screen.getPixel(256,256))>middle+60);
        view.sync(cfg.put(1,d.put(9,0)));
        assertNull(view.film);
        view.draw(new Canvas(screen));
        assertEquals(Color.WHITE,screen.getPixel(256,256));
    }
    @Test public void smallEditorUsesScreenDetailAcrossStockAndZoom() throws Exception {
        Paper.Sheet view=makeSheet();
        view.layout(0,0,1168,1168);
        Bitmap screen=Bitmap.createBitmap(1168,1168,Bitmap.Config.ARGB_8888);
        Paper.Sheet blank=makeSheet();
        blank.layout(0,0,1168,1168);
        Bitmap stock=Bitmap.createBitmap(1168,1168,Bitmap.Config.ARGB_8888);
        JSONArray d=designs.getJSONArray(0).put(1,20).put(2,20).put(3,true);
        // Same centered fit as switching Parts bin from 50 x 30 to a 20 mm circle.
        double scale=160/Math.hypot(400,240);
        for(int i=0;i<d.getJSONArray(4).length();i++){
            JSONArray layer=d.getJSONArray(4).getJSONArray(i);
            for(int j=2;j<=5;j++)layer.put(j,Math.max(2,Math.round(layer.getDouble(j)*scale+
                (j==2?80-200*scale:j==3?80-120*scale:0))));
        }
        byte[] before=null;
        for(int finish:new int[]{0,3,1,3}){
            d.put(9,finish);
            JSONArray cfg=new JSONArray().put("edit").put(d).put(-1).put(true);
            view.sync(cfg);
            assertTrue(view.raster.smallText);
            assertNull(view.raster.problem);
            Picture commands=view.editorInk;
            for(boolean zoom:new boolean[]{false,true}){
                view.sync(cfg.put(8,zoom));
                view.draw(new Canvas(screen));
                assertSame(commands,view.editorInk);
                // The barcode must have hard transitions even at 7x magnification.
                JSONArray bg=new JSONArray(cfg.toString());
                bg.getJSONArray(1).put(4,new JSONArray());
                blank.sync(bg);
                blank.draw(new Canvas(stock));
                int y=Math.round(view.oy+94*view.k),edges=0,intermediate=0;
                for(int x=80;x<1088;x++){
                    int red=Color.red(screen.getPixel(x,y));
                    if(red>0&&screen.getPixel(x,y)!=stock.getPixel(x,y))intermediate++;
                    // A dark sheet can be much dimmer than 180. Count direct
                    // transitions to/from black and require every non-ink pixel
                    // to exactly match the paper beneath it.
                    if(x>80&&(red==0)!=(Color.red(screen.getPixel(x-1,y))==0))edges++;
                }
                assertTrue("unfiltered bar edges "+edges,edges>15);
                assertEquals("blurred bars on finish "+finish+" zoom="+zoom,0,intermediate);
            }
            Raster proof=render(0);
            assertEquals(160,proof.image.getWidth());
            if(before==null)before=proof.packet;
            assertArrayEquals(before,proof.packet);
        }
    }
    @Test public void advisoryRespondsToFittingWithoutBlockingPrint() throws Exception {
        JSONArray text=designs.getJSONArray(50).getJSONArray(4).getJSONArray(6);
        assertFalse(render(50).smallText);
        text.put(1,"1% · ¼ W");
        assertTrue(render(50).smallText);
        text.put(1,"1% · 1/4 W").put(4,100);
        Raster proof=render(50);
        assertTrue(proof.smallText);
        assertNotNull(proof.packet);
        text.put(4,243);
        assertFalse(render(50).smallText);
    }
    @Test public void catalogueCaptionsStayReadable() throws Exception {
        java.util.List<String> small=new java.util.ArrayList<>();
        for(int i=0;i<designs.length();i++){
            if(i==2)continue; // Image crops from the original Nidec label.
            Raster r=render(i);
            if(r.smallText)small.add("fit "+i);
            for(int j=0;j<r.layers.length();j++){
                JSONArray a=r.layers.getJSONArray(j);
                boolean caption=a.getBoolean(10);
                if(!caption && !a.getString(0).equals("text"))continue;
                int x=a.getInt(2),y=a.getInt(3),w=a.getInt(4),h=a.getInt(5);
                int top=caption?Math.round(h*.62f)+2:0;
                int ink=a.getBoolean(8)?Color.WHITE:Color.BLACK;
                int lo=h,hi=-1,groups=0,space=w,minSpace=w;
                for(int u=0;u<w;u++){
                    boolean marked=false;
                    for(int v=top;v<h;v++){
                        if(r.image.getPixel(x+u,y+v)==ink){
                            lo=Math.min(lo,v);hi=Math.max(hi,v);marked=true;
                        }
                    }
                    if(marked){
                        if(space>0){
                            if(groups++>0)minSpace=Math.min(minSpace,space);
                            space=0;
                        }
                    }else space++;
                }
                String label=a.getString(1);
                if(hi-lo+1<20)small.add(i+" "+label+" height "+(hi-lo+1));
                // Compact annotations, including the old fused mm and inverted badges.
                if(designs.getJSONArray(i).getString(5).equals("Electronics") && (a.getBoolean(8)||label.contains("·")||label.equals("WHITE LED")||label.equals("SCHOTTKY"))){
                    if(groups!=label.replace(" ","").length() || minSpace<2)
                        small.add(i+" "+label+" ("+groups+" shapes, "+minSpace+" gap)");
                }
            }
        }
        assertTrue(small.toString(),small.isEmpty());
    }
    @Test public void originalPacket() throws Exception {
        assertArrayEquals(read("reference.bin"),render(2).packet);
    }
    private static String scan(Bitmap b) throws Exception {
        int w=b.getWidth(),h=b.getHeight();
        int[] p=new int[w*h];
        b.getPixels(p,0,w,0,0,w,h);
        return new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(w,h,p)))).getText();
    }
    @Test public void scanMonochromeSymbols() throws Exception {
        assertEquals("WIFI:T:WPA;S:Guest;P:welcome123;;",scan(Bitmap.createBitmap(render(3).image,215,34,252,252)));
        assertEquals("M308-A2",scan(Bitmap.createBitmap(render(0).image,4,144,392,80)));
        assertEquals("ASSET024",scan(Bitmap.createBitmap(render(9).image,16,92,448,81)));
    }
    @Test public void repliesAndPacking() throws Exception {
        M220.Reply parser=new M220.Reply();
        assertEquals(-1,parser.push(0));assertEquals(-1,parser.push(26));assertEquals(-1,parser.push(12));
        assertEquals(11,parser.push(11));
        assertArrayEquals(new byte[]{31,17,10},M220.mode(M220.GAP));
        assertArrayEquals(new byte[]{31,17,11},M220.mode(M220.CONTINUOUS));
        assertArrayEquals(new byte[]{31,17,25},M220.mode(M220.QUERY));
        int[] pixels={0,-1,-1,-1,-1,-1,-1,0,0};
        byte[] frame=M220.pack(pixels,9,1,160,false);
        assertEquals(18,frame.length);
        assertEquals(129,frame[8]&255);assertEquals(128,frame[9]&255);
        try{M220.pack(new int[]{-1},1,1,160,true);fail("Empty image");}catch(IllegalArgumentException expected){}
    }
    @Test public void displayedProofMatchesBits() throws Exception {
        Raster r=render(2);int dots=0;
        for(int y=0;y<320;y++)for(int x=0;x<320;x++){
            boolean black=(r.packet[8+y*40+x/8]&(128>>(x%8)))!=0;
            assertEquals(black?Color.BLACK:Color.WHITE,r.image.getPixel(x,y));
            if(black)dots++;
        }
        assertEquals(12340,dots);
    }
    @Test public void paperDragReportsOneTransaction() throws Exception {
        Activity a=Robolectric.buildActivity(Activity.class).setup().get();
        final java.util.List<String> moves=new java.util.ArrayList<>();
        Paper paper=new Paper();
        View sheet=paper.mount(a,new MoiView.Channel(){
            public void ready(boolean flag){assertTrue(flag);}
            public boolean alive(){return true;}
            public boolean onUi(Runnable r){r.run();return true;}
            public boolean emit(String k,String value){if(k.equals("move"))moves.add(value);return true;}
        });
        String config=new JSONArray().put("edit").put(designs.get(0)).put(-1).put(false).put(160).put(false).put(false).put(0).put(false).toString();
        paper.update(config,false);
        sheet.layout(0,0,800,600);
        sheet.draw(new Canvas(Bitmap.createBitmap(800,600,Bitmap.Config.ARGB_8888)));
        long now=SystemClock.uptimeMillis();
        for(int i=0;i<4;i++){
            MotionEvent e=MotionEvent.obtain(now,now+i*42,i==0?0:i==3?1:2,400+15*i,175,0);
            sheet.onTouchEvent(e);e.recycle();
        }
        assertEquals(1,moves.size());assertEquals(1,new JSONArray(moves.get(0)).getInt(0));
        paper.close();
    }
    @Test public void serviceRestoresMarkerWithoutSending() throws Exception {
        Activity a=Robolectric.buildActivity(Activity.class).setup().get();
        String id="00:00:00:00:00:00";
        a.getSharedPreferences("paper",0).edit().putString("restore",id).commit();
        final java.util.Map<String,String> events=new java.util.HashMap<>();
        Hardware hw=new Hardware();
        hw.attach(a,new MoiView.Channel(){
            public void ready(boolean flag){}
            public boolean alive(){return true;}
            public boolean onUi(Runnable r){r.run();return true;}
            public boolean emit(String k,String value){events.put(k,value);return true;}
        });
        hw.update("[\"\",\"\",false]",false);
        JSONArray state=new JSONArray(events.get("state"));
        assertEquals("",state.getString(0));assertEquals(id,state.getString(1));
        try{hw.print(new JSONArray());fail("Recovery must lock printing");}
        catch(IllegalStateException expected){assertTrue(expected.getMessage().contains("Gap"));}
        assertFalse(events.containsKey("sent"));
        hw.close();
    }
    @Test public void importedImageAndExport() throws Exception {
        Activity a=Robolectric.buildActivity(Activity.class).setup().get();
        final java.util.Map<String,String> events=new java.util.HashMap<>();
        Hardware hw=new Hardware();
        hw.attach(a,new MoiView.Channel(){
            public void ready(boolean flag){}
            public boolean alive(){return true;}
            public boolean onUi(Runnable r){r.run();return true;}
            public boolean emit(String k,String value){events.put(k,value);return true;}
        });
        java.io.File photo=new java.io.File(a.getCacheDir(),"source.png");
        try(java.io.OutputStream out=new java.io.FileOutputStream(photo)){
            assertTrue(render(2).image.compress(Bitmap.CompressFormat.PNG,100,out));
        }
        hw.importImage(android.net.Uri.fromFile(photo));
        JSONArray data=new JSONArray(events.get("image"));
        assertEquals(320,data.getInt(1));assertEquals(320,data.getInt(2));
        JSONArray d=designs.getJSONArray(2);
        JSONArray item=new JSONArray().put("picture").put(data.getString(0)).put(0).put(0).put(320).put(320);
        d.put(4,new JSONArray().put(item));
        Raster r=render(2);
        assertArrayEquals(read("reference.bin"),r.packet);
        java.io.ByteArrayOutputStream png=new java.io.ByteArrayOutputStream();
        assertTrue(r.image.compress(Bitmap.CompressFormat.PNG,100,png));
        Bitmap decoded=BitmapFactory.decodeByteArray(png.toByteArray(),0,png.size());
        assertTrue(r.image.sameAs(decoded));
        hw.close();
    }
    private void thumb(String folder,int index,Bitmap b) throws Exception {
        java.nio.file.Path dir=Paths.get(System.getProperty("spool.catalog"),folder);
        Files.createDirectories(dir);
        try(java.io.OutputStream dest=Files.newOutputStream(dir.resolve(index+".png"))){
            assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,dest));
        }
    }
    @Test public void symbols() throws Exception {
        JSONArray names=new JSONArray(new String(read("symbols.json"),"UTF-8"));
        assertEquals(144,names.length());
        java.util.HashSet<Integer> hashes=new java.util.HashSet<>();
        for(int i=0;i<names.length();i++){
            String name=names.getString(i);
            JSONArray a=new JSONArray().put("symbol").put(name).put(0).put(0).put(160).put(160);
            JSONArray doc=new JSONArray().put(name).put(20).put(20).put(false).put(new JSONArray().put(a));
            Raster r=Raster.proof(RuntimeEnvironment.getApplication(),new JSONArray().put("proof").put(doc));
            assertTrue(name,hashes.add(java.util.Arrays.hashCode(r.packet)));
            for(int j=0;j<160;j++){
                assertEquals(name,Color.WHITE,r.image.getPixel(0,j));
                assertEquals(name,Color.WHITE,r.image.getPixel(159,j));
                assertEquals(name,Color.WHITE,r.image.getPixel(j,0));
                assertEquals(name,Color.WHITE,r.image.getPixel(j,159));
            }
            thumb("symbols",i,r.image);
        }
    }
    static class TestWriter implements LabelQueue.Writer {
        final java.util.List<byte[]> packets = new java.util.ArrayList<>();
        int pauses;
        public void write(byte[] packet, int number) {
            assertEquals(packets.size()+1, number);
            packets.add(packet);
        }
        public void between(){pauses++;}
    }
    private JSONArray series(int design,int field,String... values) throws Exception {
        JSONArray proof = proofConfig(50,25,"M220").put(1,designs.getJSONArray(design));
        JSONArray cols = new JSONArray().put(new JSONArray().put(field).put(new JSONArray(values)));
        return new JSONArray().put(proof).put(values.length).put(cols);
    }
    // Parse the bytes independently of the encoder. Only consecutive normal
    // GS v 0 frames are valid. A gap command or feed trailer fails this check.
    private static byte[] readContinuous(byte[] stream, int dots, int height) {
        int p=0, y=0, stride=dots/8;
        byte[] image=new byte[height*stride];
        while(p<stream.length){
            assertArrayEquals(new byte[]{29,118,48,0,(byte)stride,0},
                java.util.Arrays.copyOfRange(stream,p,p+6));
            int rows=(stream[p+6]&255)+((stream[p+7]&255)<<8);
            assertTrue(rows>0 && rows*stride+8<=4096 && y+rows<=height);
            p+=8;
            System.arraycopy(stream,p,image,y*stride,rows*stride);
            p+=rows*stride;
            y+=rows;
        }
        assertEquals(stream.length,p);
        assertEquals(height,y);
        return image;
    }
    @Test public void tpP300ModelDetectionRequiresACompleteName() {
        for(String name:new String[]{"MEVA TP-P300","tp-p300","Meva TP P300","MEVA_TP-P300_03","میوا TP-P300","TPP300"}){
            assertEquals("TP-P300",PrinterProfile.detect(name));
            PrinterProfile.TP_P300.checkFamily(name);
            assertThrows(IllegalStateException.class,()->PrinterProfile.P220.checkFamily(name));
        }
        for(String name:new String[]{"MEVA TP-P3000","TP-P300Pro","MEVA TP-UNW","MEVA MBP-P500","POS-58"}){
            assertEquals("",PrinterProfile.detect(name));
            assertThrows(IllegalStateException.class,()->PrinterProfile.TP_P300.checkFamily(name));
        }
        assertEquals("",PrinterProfile.detect("Meva"));
        assertEquals("",PrinterProfile.detect("RPP300"));
        assertEquals("M220",PrinterProfile.detect("Q198-example"));
        assertEquals("M120",PrinterProfile.detect("Phomemo M120"));
    }
    @Test public void tpP300BitsMatchThe80mmProofAtFullHeight() throws Exception {
        PrinterProfile profile=PrinterProfile.from("TP-P300");
        assertEquals(576,profile.dots);
        assertEquals(80,profile.paperMm);
        Raster r=Raster.proof(RuntimeEnvironment.getApplication(),proofConfig(80,150,profile.id).put(5,true));
        byte[] data=readContinuous(profile.job("MEVA TP-P300",r.packet),576,1200);
        int[] scan=new int[640];
        byte[] expected=new byte[data.length];
        for(int y=0;y<1200;y++){
            r.image.getPixels(scan,0,scan.length,0,y,scan.length,1);
            for(int x=0;x<scan.length;x++){
                if(x<32||x>=608)assertEquals(Color.WHITE,scan[x]);
                else if(scan[x]==Color.BLACK)
                    expected[(y*576+x-32)/8]|=128>>((x-32)%8);
            }
        }
        assertArrayEquals(expected,data);
        JSONArray tooWide=proofConfig(81,30,profile.id);
        assertThrows(IllegalArgumentException.class,()->Raster.proof(RuntimeEnvironment.getApplication(),tooWide));
        JSONArray partial=proofConfig(80,30,profile.id).put(7,1);
        assertThrows(IllegalArgumentException.class,()->Raster.proof(RuntimeEnvironment.getApplication(),partial));
    }
    @Test public void continuousRollCentersToHalfAByteAndKeepsBandBoundaries() {
        for(PrinterProfile profile:PrinterProfile.values()){
            if(profile!=PrinterProfile.TP_P300)continue;
            int w=41*8,h=25*8;
            int[] pixels=new int[w*h];
            java.util.Arrays.fill(pixels,Color.WHITE);
            byte[] expected=new byte[h*profile.dots/8];
            for(int y=0;y<h;y++){
                int x=y%2==0?0:w-1;
                pixels[y*w+x]=Color.BLACK;
                int dot=y*profile.dots+(profile.dots-w)/2+x;
                expected[dot/8]|=128>>(dot%8);
            }
            assertArrayEquals(expected,readContinuous(profile.pack(pixels,w,h,160,false),profile.dots,h));
        }
    }
    @Test public void mevaBatchesAndCopiesAreContinuousAndCancellable() throws Exception {
        JSONArray args=series(50,5,"1k","10k","1k");
        args.getJSONArray(0).put(9,"TP-P300");
        TestWriter writer=new TestWriter();
        assertEquals(2,LabelQueue.run(RuntimeEnvironment.getApplication(),"TP-P300",args,
            ()->writer.packets.size()==2,writer));
        byte[] first=readContinuous(writer.packets.get(0),576,200);
        byte[] second=readContinuous(writer.packets.get(1),576,200);
        assertFalse(java.util.Arrays.equals(first,second));
        args.remove(2);
        TestWriter copies=new TestWriter();
        assertEquals(3,LabelQueue.run(RuntimeEnvironment.getApplication(),"BT-Printer",args,()->false,copies));
        assertArrayEquals(copies.packets.get(0),copies.packets.get(2));
        readContinuous(copies.packets.get(0),576,200);
    }
    @Test public void wrongFamilyAndInvalidMevaJobsDoNotWrite() throws Exception {
        TestWriter writer=new TestWriter();
        for(String name:new String[]{"MEVA-01","میوا","TP-P300"}){
            JSONArray args=series(50,5,"1k");
            assertThrows(IllegalStateException.class,()->LabelQueue.run(RuntimeEnvironment.getApplication(),name,args,()->false,writer));
            assertEquals("",M220.detect(name));
        }
        JSONArray meva=series(50,5,"1k");
        meva.getJSONArray(0).put(9,"TP-P300");
        for(String name:new String[]{"Q198","M110","M120","Phomemo M220","Phomemo M200","MEVA TP-UN","MEVA MBP-P500","TP-P3000"})
            assertThrows(IllegalStateException.class,()->LabelQueue.run(RuntimeEnvironment.getApplication(),name,meva,()->false,writer));
        JSONArray invalid=series(52,5,"A01","THIS IS MUCH TOO LONG FOR THE BARCODE SPACE");
        invalid.getJSONArray(0).put(9,"TP-P300");
        assertThrows(IllegalArgumentException.class,()->LabelQueue.run(RuntimeEnvironment.getApplication(),"MEVA",invalid,()->false,writer));
        assertTrue(writer.packets.isEmpty());
    }
    @Test public void batchPacketsMatchSeparateProofs() throws Exception {
        String[] list={"100 Ω","220 Ω","1 kΩ","4.7 kΩ","100 Ω"};
        String[] ids={"A01","A02","A03","A04","A05"};
        JSONArray args=series(50,5,list);
        args.getJSONArray(2).put(new JSONArray().put(1).put(new JSONArray(ids)));
        String before=args.toString();
        TestWriter writer=new TestWriter();
        assertEquals(5,LabelQueue.run(RuntimeEnvironment.getApplication(),"Q198",args,()->false,writer));
        assertEquals(4,writer.pauses);
        assertEquals(before,args.toString());
        for(int i=0;i<list.length;i++){
            JSONArray layers=designs.getJSONArray(50).getJSONArray(4);
            layers.getJSONArray(5).put(1,list[i]);
            layers.getJSONArray(1).put(1,ids[i]);
            assertArrayEquals(render(50).packet,writer.packets.get(i));
            if(i>0)assertFalse(java.util.Arrays.equals(writer.packets.get(0),writer.packets.get(i)));
        }
    }
    @Test public void batchPreflightBlocksLaterErrorsBeforeWriting() throws Exception {
        JSONArray badBarcode=series(52,5,"A01","THIS IS MUCH TOO LONG FOR THE BARCODE SPACE");
        JSONArray partial=series(50,5,"10","20");
        partial.getJSONArray(0).put(7,5);
        for(JSONArray args:new JSONArray[]{badBarcode,partial,series(50,3,"10","20"),series(50,5,"10"," ")}){
            TestWriter writer=new TestWriter();
            try{
                LabelQueue.run(RuntimeEnvironment.getApplication(),"M220",args,()->false,writer);
                fail("Invalid batch accepted");
            }catch(IllegalArgumentException|IllegalStateException expected){
                if(args==badBarcode)assertTrue(expected.getMessage().contains("Label 2"));
            }
            assertTrue(writer.packets.isEmpty());
        }
    }
    @Test public void queueStopsBetweenRowsAndNormalCopiesStillMatch() throws Exception {
        TestWriter a=new TestWriter(), b=new TestWriter(), aborted=new TestWriter();
        JSONArray args=series(50,5,"10","20","30");
        assertEquals(0,LabelQueue.run(RuntimeEnvironment.getApplication(),"M220",args,()->true,aborted));
        assertEquals(2,LabelQueue.run(RuntimeEnvironment.getApplication(),"M220",args,()->a.packets.size()==2,a));
        assertEquals(2,a.packets.size());
        assertEquals(1,a.pauses);
        args.remove(2);
        assertEquals(3,LabelQueue.run(RuntimeEnvironment.getApplication(),"M220",args,()->false,b));
        for(byte[] packet:b.packets)assertArrayEquals(render(50).packet,packet);
    }
    @Test public void fullHundredRowBatch() throws Exception {
        String[] list=new String[100];
        for(int i=0;i<list.length;i++)list[i]=(i+1)+" kΩ";
        JSONArray args=series(50,5,list);
        TestWriter writer=new TestWriter();
        assertEquals(100,LabelQueue.run(RuntimeEnvironment.getApplication(),"Q198",args,()->false,writer));
        assertEquals(99,writer.pauses);
        assertEquals(100,writer.packets.size());
        for(int i=0;i<list.length;i++){
            designs.getJSONArray(50).getJSONArray(4).getJSONArray(5).put(1,list[i]);
            assertArrayEquals(render(50).packet,writer.packets.get(i));
        }
    }
    @Test public void resistorWattageHasSeparateFullHeightDigits() throws Exception {
        // Center the 50 x 25 mm artwork on the same 50 x 50 mm roll as the Pixel.
        JSONArray doc=designs.getJSONArray(50).put(2,50);
        JSONArray layers=doc.getJSONArray(4);
        for(int i=0;i<layers.length();i++){
            JSONArray layer=layers.getJSONArray(i);
            layer.put(3,layer.getInt(3)+100);
        }
        JSONArray detail=layers.getJSONArray(6);
        assertEquals("1% · 1/4 W",detail.getString(1));
        assertFalse(detail.getBoolean(7));
        int left=detail.getInt(2),top=detail.getInt(3);
        int right=left+detail.getInt(4),bottom=top+detail.getInt(5);
        for(int i=0;i<2;i++){
            layers.getJSONArray(1).put(1,i==0?"A01":"A02");
            layers.getJSONArray(5).put(1,i==0?"1k":"10k");
            for(int cutoff:new int[]{128,160,192}){
                JSONArray config=new JSONArray().put("proof").put(doc).put(-1).put(false)
                    .put(cutoff).put(false).put(false).put(0).put(false).put("M220");
                Raster r=Raster.proof(RuntimeEnvironment.getApplication(),config);
                if(cutoff==160)thumb("resistor",i,r.image);
                // Inspect actual GS v 0 bits. The seven glyphs must be distinct
                // and each character of 1/4 must be at least 3 mm high.
                int glyphs=0,last=left-1,lo=bottom,hi=top;
                boolean printing=false;
                for(int x=left;x<=right;x++){
                    boolean ink=false;
                    for(int y=top;x<right && y<bottom;y++){
                        if((r.packet[8+y*(r.width/8)+x/8] & (128>>(x%8)))!=0){
                            ink=true;lo=Math.min(lo,y);hi=Math.max(hi,y);
                        }
                    }
                    if(ink && !printing){
                        glyphs++;
                        if(glyphs==5 || glyphs==6)assertTrue("Fraction gap",x-last-1>=4);
                    }
                    if(!ink && printing){
                        if(glyphs>=4 && glyphs<=6)assertTrue("Fraction height",hi-lo+1>=24);
                        last=x-1;lo=bottom;hi=top;
                    }
                    printing=ink;
                }
                assertEquals(7,glyphs);
            }
        }
    }
    @Test public void gothicArtwork() throws Exception {
        JSONArray names=new JSONArray(new String(read("artwork.json"),"UTF-8"));
        assertEquals(18,names.length());
        java.util.HashSet<Integer> unique=new java.util.HashSet<>();
        for(int i=0;i<names.length();i++){
            String name=names.getString(i);
            JSONArray art=new JSONArray().put("art").put(name).put(0).put(0).put(160).put(160);
            JSONArray doc=new JSONArray().put(name).put(20).put(20).put(false).put(new JSONArray().put(art));
            Raster r=Raster.proof(RuntimeEnvironment.getApplication(),new JSONArray().put("proof").put(doc));
            assertTrue(name,unique.add(java.util.Arrays.hashCode(r.packet)));
            thumb("artwork",i,r.image);
        }
    }
    @Test public void gothicHeadingsAreEditableOnTheM220() throws Exception {
        java.util.HashSet<Integer> unique=new java.util.HashSet<>();
        for(int i=100;i<115;i++){
            JSONArray doc=designs.getJSONArray(i);
            assertEquals("Gothic",doc.getString(5));
            assertTrue(doc.getInt(1)<=50 && doc.getInt(2)<=50);
            Raster r=render(i);
            assertTrue(unique.add(java.util.Arrays.hashCode(r.packet)));
            JSONArray heading=null;
            for(int j=0;j<r.layers.length();j++){
                JSONArray a=r.layers.getJSONArray(j);
                if(a.getInt(6)==3)heading=a;
            }
            assertNotNull(heading);
            heading.put(1,"Vale");
            assertFalse(java.util.Arrays.equals(r.packet,render(i).packet));
        }
    }
    @Test public void radioBatchPrintsTheMatchingBarcodeOnEachDrawer() throws Exception {
        String[] values={"3 dB","6 dB","10 dB"};
        String[] bins={"F05","F06","F07"};
        JSONArray args=series(129,3,values);
        for(int field:new int[]{0,5})
            args.getJSONArray(2).put(new JSONArray().put(field).put(new JSONArray(bins)));
        TestWriter writer=new TestWriter();
        assertEquals(3,LabelQueue.run(RuntimeEnvironment.getApplication(),"Q198",args,()->false,writer));
        JSONArray layers=designs.getJSONArray(129).getJSONArray(4);
        for(int i=0;i<values.length;i++){
            layers.getJSONArray(3).put(1,values[i]);
            layers.getJSONArray(0).put(1,bins[i]);
            layers.getJSONArray(5).put(1,bins[i]);
            Raster r=render(129);
            assertArrayEquals(r.packet,writer.packets.get(i));
            JSONArray code=layers.getJSONArray(5);
            assertEquals(bins[i],scan(Bitmap.createBitmap(r.image,code.getInt(2),code.getInt(3),code.getInt(4),code.getInt(5))));
        }
    }
    @Test public void radioTemplatesHaveDistinctEditableProofs() throws Exception {
        java.util.Set<Integer> packets = new java.util.HashSet<>();
        for(int i=115;i<145;i++){
            JSONArray doc=designs.getJSONArray(i);
            assertEquals("RF & Comms",doc.getString(5));
            Raster original=render(i);
            assertTrue(doc.getString(0),packets.add(java.util.Arrays.hashCode(original.packet)));
            JSONArray primary=null;
            boolean symbol=false;
            for(int j=0;j<original.layers.length();j++){
                JSONArray a=original.layers.getJSONArray(j);
                symbol |= a.getString(0).equals("symbol");
                if(a.getString(0).equals("text") && (primary==null || a.getInt(5)>primary.getInt(5))) primary=a;
            }
            assertTrue(symbol);
            assertNotNull(primary);
            primary.put(1,"TEST");
            assertFalse(doc.getString(0),java.util.Arrays.equals(original.packet,render(i).packet));
        }
    }
    @Test public void gallery() throws Exception {
        assertEquals(145,designs.length());
        for(int i=0;i<designs.length();i++){
            Raster r=render(i);
            assertNull(r.problem);
            assertEquals(16+r.width*r.height/8,r.packet.length);
            if(i>=10){
                for(int j=0;j<r.layers.length();j++){
                    JSONArray el=r.layers.getJSONArray(j);
                    if(el.getString(0).equals("barcode")||el.getString(0).equals("qr")){
                        Bitmap code=Bitmap.createBitmap(r.image,el.getInt(2),el.getInt(3),el.getInt(4),el.getInt(5));
                        assertEquals("Design "+i,el.getString(1),scan(code));
                    }
                }
            }
            thumb("tiles",i,r.image);
        }
    }
}
