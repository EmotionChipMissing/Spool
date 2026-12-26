package studio.spool.device;

import android.graphics.*;
import java.util.*;
import java.io.*;
import org.json.JSONArray;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FontTest {
    private static Raster sample(int id,String text,boolean bold,int align) throws Exception {
        JSONArray layer=new JSONArray().put("text").put(text).put(8).put(8)
            .put(384).put(112).put(id).put(bold).put(false).put(align);
        JSONArray label=new JSONArray().put("Font sample").put(50).put(16)
            .put(false).put(new JSONArray().put(layer));
        JSONArray config=new JSONArray().put("proof").put(label).put(-1)
            .put(false).put(160).put(false).put(false).put(0).put(false).put("M220");
        return Raster.proof(RuntimeEnvironment.getApplication(),config);
    }
    @Test public void optionalFaceRejectsUnrelatedFiles() throws Exception {
        android.content.Context ctx=RuntimeEnvironment.getApplication();
        try(InputStream in=ctx.getAssets().open("content/fonts/Vazirmatn.ttf")){
            assertThrows(IOException.class,()->IranSans.install(ctx,in));
        }
        assertFalse(IranSans.matches(new byte[15]));
        assertThrows(IllegalArgumentException.class,()->sample(IranSans.ID,"باغ ۱۲",false,1));
    }
    @Test public void userSuppliedFontUsesPrivateStorageAndPrints() throws Exception {
        android.content.Context ctx=RuntimeEnvironment.getApplication();
        File stored=new File(ctx.getFilesDir(),"iransans.font");
        // Exercise the file picker path with a temporary synthetic test fixture.
        // Leave the actual font data intact and add a name alias in the test buffer.
        byte[] source;
        try(InputStream in=ctx.getAssets().open("content/fonts/Vazirmatn.ttf")){
            source=in.readAllBytes();
        }
        byte[] old="Vazirmatn".getBytes("UTF-16BE"), test="IRANSansX".getBytes("UTF-16BE");
        for(int i=0;i<=source.length-old.length;i++){
            if(Arrays.equals(source,i,i+old.length,old,0,old.length))
                System.arraycopy(test,0,source,i,test.length);
        }
        try {
            assertTrue(IranSans.matches(source));
            IranSans.install(ctx,new ByteArrayInputStream(source));
            assertTrue(stored.isFile());
            assertArrayEquals(sample(34,"پژوهشگر ۱۲",true,1).packet,
                    sample(IranSans.ID,"پژوهشگر ۱۲",true,1).packet);
            assertThrows(IOException.class,()->IranSans.install(ctx,new ByteArrayInputStream(new byte[8])));
            assertTrue(stored.isFile());
        } finally {stored.delete();}
    }
    @Test public void actualPrintSamples() throws Exception {
        assertEquals(44,FontCatalog.FILES.length);
        Set<Integer> hashes=new HashSet<>();
        File out=new File(System.getProperty("spool.catalog"),"font-proofs");
        out.mkdirs();
        Bitmap sheet=Bitmap.createBitmap(1056,1190,Bitmap.Config.ARGB_8888);
        Canvas proof=new Canvas(sheet);
        proof.drawColor(0xfff3effc);
        Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        ink.setTypeface(Raster.face(RuntimeEnvironment.getApplication(),0));
        ink.setColor(0xff211e31);
        ink.setTextSize(36);
        proof.drawText("Spool   /   Persian type",44,67,ink);
        ink.setTextSize(21);
        proof.drawText("10 fonts     ·     203 dpi",784,63,ink);
        String[] names={"Vazirmatn","Lalezar","Shabnam","IranNastaliq","Sahel","Gandom",
            "Marhey","Amiri","Aref Ruqaa","Parastoo"};
        for(int i=0;i<FontCatalog.FILES.length;i++){
            Raster r=sample(i,i<FontCatalog.PERSIAN?"Black Rose 07":"گل سرخ ۰۷",false,1);
            assertTrue(FontCatalog.FILES[i],hashes.add(Arrays.hashCode(r.packet)));
            assertFalse(FontCatalog.FILES[i],r.smallText);
            if(i>=FontCatalog.PERSIAN){
                int j=i-FontCatalog.PERSIAN, x=38+j%2*498, y=102+j/2*192;
                ink.setColor(Color.WHITE);
                proof.drawRoundRect(x,y,x+480,y+176,24,24,ink);
                ink.setColor(0xff6542b0);
                proof.drawText(names[j],x+26,y+32,ink);
                proof.drawBitmap(r.image,x+40,y+39,null);
            }
            try(FileOutputStream file=new FileOutputStream(new File(out,i+".png"))){
                assertTrue(r.image.compress(Bitmap.CompressFormat.PNG,100,file));
            }
        }
        ink.setTypeface(Raster.face(RuntimeEnvironment.getApplication(),34));
        ink.setTextAlign(Paint.Align.RIGHT);
        ink.setTextSize(42);
        proof.drawText("گل سرخ ۰۷",980,1100,ink);
        ink.setTypeface(Raster.face(RuntimeEnvironment.getApplication(),0));
        ink.setTextSize(20);
        proof.drawText("50 × 16 mm    /    400 × 128 dots",980,1144,ink);
        try(FileOutputStream file=new FileOutputStream(new File(out,"persian.png"))){
            assertTrue(sheet.compress(Bitmap.CompressFormat.PNG,100,file));
        }
    }
    @Test public void persianOnLatinTemplateMatchesVazirmatn() throws Exception {
        String text = "مقاومت 10kΩ • کشوی ۱۲";
        assertArrayEquals(sample(FontCatalog.PERSIAN,text,false,2).packet,sample(3,text,false,2).packet);
        assertFalse(Arrays.equals(sample(34,"می‌رود",false,1).packet,sample(34,"میرود",false,1).packet));
    }
    @Test public void persianDiacriticsAndMixedNumbersFit() throws Exception {
        for(int i=FontCatalog.PERSIAN;i<FontCatalog.FILES.length;i++) {
            for(int align=0;align<3;align++) {
                Raster r=sample(i,"پژوهشگرِ کوچک ۱۲۳\nکشوی A01 • 10kΩ",true,align);
                int ink=0;
                for(int y=8;y<120;y++) for(int x=8;x<392;x++) {
                    if(Color.red(r.image.getPixel(x,y))<128) {
                        ink++;
                        assertTrue(FontCatalog.FILES[i]+" clips",x>8 && x<391 && y>8 && y<119);
                    }
                }
                assertTrue(FontCatalog.FILES[i],ink>350);
            }
        }
    }
    @Test public void newFacesKeepAccentsAndOverhangsInsideFrame() throws Exception {
        for(int i=4;i<FontCatalog.FILES.length;i++){
            for(int align:new int[]{0,1,2}){
                Raster r=sample(i,"Ággy! 12\nJoy fQ",true,align);
                int ink=0;
                int[] pixels=new int[400*128];
                r.image.getPixels(pixels,0,400,0,0,400,128);
                for(int y=8;y<120;y++)for(int x=8;x<392;x++){
                    if(Color.red(pixels[y*400+x])<128){
                        ink++;
                        if(x==8 || x==391 || y==8 || y==119)fail(FontCatalog.FILES[i]+" touches edge "+x+","+y);
                    }
                }
                assertTrue(ink>350);
            }
        }
    }
}
