package studio.spool.device;

/** Phomemo commands and status parser. No Android classes or socket access. */
public final class M220 {
    public static final int GAP = 10, CONTINUOUS = 11, QUERY = 25;
    public static byte[] mode(int op) {
        if (op != GAP && op != CONTINUOUS && op != QUERY) throw new IllegalArgumentException();
        return new byte[]{31,17,(byte)op};
    }
    public static final class Reply {
        private int prev, last;
        public int push(int b) {
            int value = prev == 26 && last == 12 ? b & 255 : -1;
            prev = last;
            last = b & 255;
            return value;
        }
    }

    static boolean unsupportedPocket(String id) {
        return id.matches("^(?:(?:PHOMEMO|MR[.]?IN)[ _-]*)?M02[ _-]*(?:PRO|X|PLUS|S[ _-]*PRO).*");
    }
    static String detect(String name) {
        String id=name.trim().toUpperCase(java.util.Locale.ROOT);
        if(unsupportedPocket(id))return "";
        if(id.startsWith("Q198"))return "M220";
        for(String profile:new String[]{"M110","M120","M220","M221","M02S","M02"})
            if(id.matches("^(?:(?:PHOMEMO|MR[.]?IN)[ _-]*)?"+profile+"(?:$|[ _-].*)"))return profile;
        return "";
    }
    static byte[] job(String profile, String advertised, byte[] raster) {
        PrinterProfile spec=PrinterProfile.from(profile);
        if(spec.continuous)throw new IllegalArgumentException("Select a Phomemo printer.");
        int limit=spec.dots;
        String detected=detect(advertised);
        if(PrinterProfile.mevaName(advertised)||(!detected.isEmpty()&&!detected.equals(profile)))
            throw new IllegalStateException("Select the connected printer before printing.");
        int stride=(raster[4]&255)+((raster[5]&255)<<8);
        int height=(raster[6]&255)+((raster[7]&255)<<8);
        if(stride<20||stride*8>limit||(spec==PrinterProfile.P221&&stride!=72)||height<80||height>1200||raster.length!=16+stride*height)
            throw new IllegalArgumentException("Check the loaded roll size.");
        // Preserve the Q198 job byte for byte. M110/M120 use the public
        // ESC N speed/density defaults and gap media initialization.
        if(profile.equals("M220"))return raster;
        byte[] init={27,78,13,5,27,78,4,(byte)(spec==PrinterProfile.P221?10:8),31,17,GAP};
        byte[] job=java.util.Arrays.copyOf(init,init.length+raster.length);
        System.arraycopy(raster,0,job,init.length,raster.length);
        return job;
    }

    public static byte[] pack(int[] pixels, int w, int h, int cutoff, boolean dither) {
        return PrinterProfile.P220.pack(pixels,w,h,cutoff,dither);
    }
}
