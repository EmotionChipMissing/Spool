import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Contact sheet of actual Android proofs. Run after catalog.ps1 from the project root. */
class RadioSheet {
    static Font face(String file, float size) throws Exception {
        return Font.createFont(Font.TRUETYPE_FONT, new File("assets/fonts/"+file+".ttf")).deriveFont(size);
    }
    static void label(Graphics2D g,String str,Font face,int color,int x,int y) {
        g.setColor(new Color(color));
        g.setFont(face);
        g.drawString(str,x,y);
    }
    public static void main(String[] args) throws Exception {
        var index=Files.readAllLines(Path.of("verification/build/catalog/radio.txt"));
        var groups=new String[]{"Antennas & cables","RF bench","Radio & data links"};
        int[] heights={320,320,240,240,400,320};
        int[] tints={0xd1c2ff,0xa7ebd8,0xffd69a};
        var body=face("DMSans",31);
        var heading=body.deriveFont(Font.BOLD,39);
        var mono=face("DMMono",24);
        var b=new BufferedImage(2300,2860,BufferedImage.TYPE_INT_RGB);
        var g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x1b182a));
        g.fillRect(0,0,b.getWidth(),b.getHeight());
        label(g,"Spool   /   RF & Comms",body.deriveFont(Font.BOLD,72),0xf7f4ff,56,105);
        label(g,"30 TEMPLATES    /    203 DPI",mono,0xd1c2ff,1820,97);
        int top=143;
        for(int row=0;row<6;row++){
            int accent=tints[row/2];
            if(row%2==0){
                label(g,"0"+(row/2+1),mono,accent,58,top+43);
                label(g,groups[row/2],heading,accent,119,top+46);
                g.setColor(new Color(0x615b79));
                g.fillRect(535,top+33,1709,2);
                top+=91;
            }
            for(int col=0;col<5;col++){
                int i=row*5+col;
                var doc=index.get(i).split("[|]");
                var art=ImageIO.read(new File("assets/tiles/"+doc[0]+".png"));
                int w=art.getWidth(),h=art.getHeight(),cx=262+444*col;
                int x=cx-w/2,y=top+(heights[row]-h)/2;
                Shape mask=Boolean.parseBoolean(doc[2])?new Ellipse2D.Float(x,y,w,h):new RoundRectangle2D.Float(x,y,w,h,18,18);
                g.setClip(mask);
                g.drawImage(art,x,y,null);
                g.setClip(null);
                label(g,doc[1],body,0xf5f2ff,cx-g.getFontMetrics(body).stringWidth(doc[1])/2,top+heights[row]+51);
            }
            top+=heights[row]+100;
        }
        g.dispose();
        Files.createDirectories(Path.of("dist"));
        ImageIO.write(b,"png",new File("dist/Spool-RF-Comms.png"));
    }
}
