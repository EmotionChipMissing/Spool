import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Compile the offline paper textures from Phomemo's unprinted roll faces.
 * Run from the project root with java tool/StockTextures.java path/to/rolls.jpg
 * using the 1398 x 1500 supplier photo linked in README.md.
 */
class StockTextures {
    static final int SIZE=256;
    static final File OUT=new File("assets/stock");

    // Sample between the label's two curved edges. Each row describes a
    // quadratic Bezier (start, handle, end) in source texture coordinates.
    static double edge(int[] xy,int axis,double v) {
        return (1-v)*(1-v)*xy[axis]+2*(1-v)*v*xy[axis+2]+v*v*xy[axis+4];
    }
    static void stock(BufferedImage src,int id,int[] left,int[] right,double margin,double end) throws Exception {
        BufferedImage out=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<SIZE;y++){
            double v=.04+(end-.04)*(y+.5)/SIZE;
            double x0=edge(left,0,v),y0=edge(left,1,v);
            double dx=edge(right,0,v)-x0,dy=edge(right,1,v)-y0;
            for(int x=0;x<SIZE;x++){
                double u=margin+(1-2*margin)*(x+.5)/SIZE;
                out.setRGB(x,y,src.getRGB((int)Math.round(x0+dx*u),(int)Math.round(y0+dy*u)));
            }
        }
        ImageIO.write(out,"png",new File(OUT,id+".png"));
    }
    static void mask(String name,int diameter) throws Exception {
        BufferedImage image=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRoundRect(0,0,SIZE,SIZE,diameter,diameter);
        g.dispose();
        ImageIO.write(image,"png",new File(OUT,name+".png"));
    }
    public static void main(String[] args) throws Exception {
        BufferedImage src=ImageIO.read(new File(args[0]));
        if(src.getWidth()!=1398 || src.getHeight()!=1500)throw new IllegalArgumentException("Expected full-size Phomemo roll photo");
        OUT.mkdirs();
        stock(src,1,new int[]{187,906,104,1052,2,1112},new int[]{395,1004,286,1186,204,1218},.075,.955);
        stock(src,2,new int[]{752,1104,662,1255,563,1325},new int[]{986,1214,858,1416,792,1441},.08,.95);
        // The front rolls obscure the very bottom of the pink and mint labels.
        stock(src,4,new int[]{804,676,758,778,658,880},new int[]{1014,762,924,904,849,961},.115,.733);
        stock(src,5,new int[]{277,526,180,678,112,708},new int[]{466,604,335,684,248,752},.09,.808);
        mask("round",SIZE);
        mask("rect",38);
    }
}
