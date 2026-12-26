import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;

/** Independent decoder for exports made by the packaged WebView renderer. */
class Scan {
    public static void main(String[] args) throws Exception {
        Path dir=Path.of(args[0]);
        int passed=0, failed=0;
        for(String line:Files.readAllLines(Path.of(args[1]))) {
            String[] parts=line.split("\t");
            BufferedImage image=ImageIO.read(dir.resolve(parts[0]+".png").toFile());
            int width=image.getWidth(),height=image.getHeight();
            int[] rgb=image.getRGB(0,0,width,height,null,0,width);
            BinaryBitmap bitmap=new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(width,height,rgb)));
            try{
                Result result=new MultiFormatReader().decode(bitmap,Map.of(
                    DecodeHintType.TRY_HARDER,true,DecodeHintType.POSSIBLE_FORMATS,List.of(BarcodeFormat.CODE_128,BarcodeFormat.QR_CODE)));
                if(!result.getText().equals(parts[1]))throw new IllegalArgumentException("Unexpected code");
                passed++;
            }catch(Exception e){System.err.println("Failed "+parts[0]+" "+e);failed++;}
        }
        System.out.printf("%d decoded, %d failed%n",passed,failed);
        if(failed>0||passed!=42)System.exit(1);
    }
}
