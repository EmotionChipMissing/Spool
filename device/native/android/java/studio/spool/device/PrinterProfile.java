package studio.spool.device;

import java.util.Locale;

/** Use the advertised model when it is specific. A bare brand is ambiguous. */
enum PrinterProfile {
    P220("M220",75,576,false),
    P110("M110",50,384,false),
    P120("M120",50,384,false),
    // Meva TP-P300 quick guide: 79.5 ± 0.5 mm roll, 72 mm at 203 dpi.
    TP_P300("TP-P300",80,576,true);

    private static final java.util.regex.Pattern MEVA_MODEL=java.util.regex.Pattern.compile(
        "^(?:(?:MEVA|میوا)[ _-]*)?TP[ _-]*P300(?:$|[ _-].*)");
    private static final java.util.regex.Pattern OTHER_MEVA=java.util.regex.Pattern.compile(
        "^(?:(?:MEVA|میوا)[ _-]*)?(?:TP[ _-]*[A-Z0-9]|MBP[ _-]*[A-Z0-9]|POS[ _-]*(?:58|80)).*");

    final String id;
    final int paperMm, dots;
    final boolean continuous;

    PrinterProfile(String id, int paperMm, int dots, boolean continuous) {
        this.id=id;
        this.paperMm=paperMm;
        this.dots=dots;
        this.continuous=continuous;
    }
    static PrinterProfile from(String id) {
        for(PrinterProfile p:values())if(p.id.equals(id))return p;
        throw new IllegalArgumentException("Select a supported printer.");
    }
    static String detect(String name) {
        String n=name.trim().toUpperCase(Locale.ROOT);
        if(MEVA_MODEL.matcher(n).matches())return TP_P300.id;
        return M220.detect(n);
    }
    static boolean mevaName(String name) {
        String n=name.trim().toUpperCase(Locale.ROOT);
        return n.startsWith("MEVA")||n.startsWith("میوا")||MEVA_MODEL.matcher(n).matches();
    }
    void checkFamily(String advertised) {
        String n=advertised.trim().toUpperCase(Locale.ROOT);
        if(continuous && (!M220.detect(n).isEmpty()||n.startsWith("PHOMEMO")||n.startsWith("MR.IN")))
            throw new IllegalStateException("Select Phomemo before connecting.");
        if(!MEVA_MODEL.matcher(n).matches() && OTHER_MEVA.matcher(n).matches())
            throw new IllegalStateException("This printer has no matching profile.");
        if(!continuous && mevaName(n))
            throw new IllegalStateException("Select Meva TP-P300 before connecting.");
    }
    byte[] job(String advertised, byte[] packet) {
        checkFamily(advertised);
        if(!continuous)return M220.job(id,advertised,packet);
        // Already framed by pack(). Never send media, cutter, feed, or reset
        // commands to a receipt printer, including between copies.
        return packet;
    }

    /** Overwrite pixels with the precise proof used for export. */
    byte[] pack(int[] pixels, int w, int h, int cutoff, boolean dither) {
        if (w < 1 || h < 1 || w > dots || h > 1200 || pixels.length != w*h) throw new IllegalArgumentException();
        // GS v 0 uses bytes for width and dots for height. For continuous
        // rolls, center at dot precision and keep each command below 4 KiB.
        // Phomemo uses one image followed by two proprietary commands.
        int stride = continuous ? dots/8 : (w+7)/8;
        int left = continuous ? (dots-w)/2 : 0;
        int rows = continuous ? 48 : h;
        int bands = (h+rows-1)/rows;
        byte[] data = new byte[8*bands + stride*h + (continuous ? 0 : 8)];
        if(!continuous){
            byte[] end = {31,(byte)240,5,0,31,(byte)240,3,0};
            System.arraycopy(end,0,data,data.length-8,8);
        }
        int rowStart=0;
        float[] error = dither ? new float[pixels.length+w+1] : null;
        int ink = 0;
        for(int y=0;y<h;y++){
            if(y%rows==0){
                int count=Math.min(rows,h-y);
                byte[] start={29,118,48,0,(byte)stride,(byte)(stride>>8),(byte)count,(byte)(count>>8)};
                System.arraycopy(start,0,data,rowStart,8);
                rowStart+=8;
            }
            for(int x=0;x<w;x++){
                int i=y*w+x, p=pixels[i];
                double lum=(((p>>16)&255)*299+((p>>8)&255)*587+(p&255)*114)/1000d;
                double level=dither? Math.min(255,Math.max(0,lum+error[i]+128-cutoff)) : lum;
                boolean black=level < (dither?128:cutoff);
                pixels[i]=black?0xff000000:0xffffffff;
                if(black){
                    ink++;
                    int dot=left+x;
                    data[rowStart+dot/8] |= 128 >> (dot%8);
                }
                if(dither && lum!=0 && lum!=255) {
                    double delta=(level-(black?0:255))/16;
                    if(x+1<w){error[i+1]+=delta*7; error[i+w+1]+=delta;}
                    if(x>0) error[i+w-1]+=delta*3;
                    error[i+w]+=delta*5;
                }
            }
            rowStart+=stride;
        }
        if(ink==0) throw new IllegalArgumentException("The label has no black dots.");
        return data;
    }
}
