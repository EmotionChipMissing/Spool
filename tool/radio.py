"""Editable RF bench, antenna and communications labels at 8 dots/mm."""


def symbols(group, add, path, dot, box, arr):
    # Keep one page of twelve per group. These are normalized vector layers,
    # including the four response curves, so they can be resized and reused.
    group("RF parts")
    add("Coax", "coaxial cable feedline RG shield",
        "M5 50L95 50M18 37L78 37M18 63L78 63M49 63L49 80",
        "M18 37C7 37 7 63 18 63M78 37C90 37 90 63 78 63C66 63 66 37 78 37")
    add("SMA plug", "RF connector adapter male pigtail",
        "M4 39L22 39M4 61L22 61M22 33L36 33M22 67L36 67M22 33L22 67",
        box(36,24,71,76), "M36 35L71 35M36 65L71 65M71 32L85 32 85 68 71 68M85 50L96 50",
        path("M45 40L45 60M53 40L53 60M61 40L61 60",3))
    add("BNC jack", "coaxial bayonet connector socket",
        box(8,19,23,81),box(23,29,79,71),box(79,24,91,76),
        "M52 29L52 16 64 16 64 29M52 71L52 84 64 84 64 71M23 41L45 41M23 59L45 59")
    leads="M4 50L19 50M81 50L96 50"
    add("Attenuator","fixed pad dB RF loss",leads,box(19,24,81,76),"M32 36L68 64")
    add("Power split","RF divider combiner splitter",box(22,16,78,84),
        "M4 50L43 50 62 32 96 32M43 50L62 68 96 68",dot(43,50))
    add("Mixer","RF LO IF frequency converter",leads,dot(50,50,31,4),
        "M29 29L71 71M29 71L71 29M50 81L50 95")
    add("Oscillator","LO VCO local oscillator frequency clock",dot(43,50,34,4),
        "M20 50C27 26 36 26 43 50C50 74 59 74 66 50M77 50L96 50")
    for name,alias,curve in [
        ("Low pass","LPF","M23 34L43 34Q48 34 51 40L66 66 77 66"),
        ("High pass","HPF","M23 66L34 66 49 40Q52 34 57 34L77 34"),
        ("Band pass","BPF","M22 66L28 66 41 34 59 34 72 66 78 66"),
        ("Band stop","BSF notch reject","M22 34L31 34 44 66 56 66 69 34 78 34")]:
        add(name,"RF frequency filter response "+alias,box(13,17,87,83),
            "M4 50L13 50M87 50L96 50",path(curve,5))
    add("Termination","dummy load terminator impedance ohm",
        "M5 50L20 50 25 36 34 64 43 36 52 64 61 36 66 50 76 50M76 22L76 78M85 32L85 68M94 42L94 58")

    group("Radio links")
    add("Radio mast","antenna repeater tower station broadcast",
        "M27 93L50 27 73 93M21 93L79 93M37 67L67 87M63 67L33 87M42 52L58 52",
        dot(50,27,6),"M32 12Q18 27 32 42M68 12Q82 27 68 42M22 5Q2 27 22 49M78 5Q98 27 78 49")
    add("Dipole","antenna balanced wire HF",
        path("M6 28L42 28M58 28L94 28",7),"M42 28L42 86M58 28L58 86")
    add("Yagi","beam antenna Uda directional VHF",
        "M8 56L91 31M47 45L47 91M31 91L63 91",
        *[path(f"M{x-d} {y-d*2}L{x+d} {y+d*2}",5)
          for x,y,d in ((17,53,14),(37,47,12),(56,41,10),(73,36,9),(87,32,8))])
    add("Dish","satellite microwave parabolic downlink",
        "M10 19L77 86Q9 89 10 19ZM41 50L70 21M28 75L21 93 48 93 43 81",
        dot(70,21,6),"M70 8Q84 8 84 22M74 34Q95 34 95 13")
    add("Handheld","radio HT walkie talkie portable PTT",
        box(23,29,77,93),box(32,38,68,57),box(57,18,70,29),
        path("M33 8L33 29",7),"M36 69L64 69M36 80L64 80M17 43L17 58")
    add("Spectrum","SDR analyzer waterfall receiver frequency",
        "M7 10L7 87 95 87",path("M14 74L22 74 28 54 34 74 41 74 50 13 59 74 66 74 73 41 81 74 92 74",5))
    add("Radio module","LoRa telemetry transceiver wireless PCB",
        box(15,9,85,91),box(29,48,71,78),
        "M28 23L38 23 38 36 50 36 50 23 62 23 62 36 73 36",
        *[path(f"M6 {y}L15 {y}M85 {y}L94 {y}") for y in range(20,90,15)])
    add("Ethernet","RJ45 network LAN patch port cat6",box(6,13,94,87),
        "M17 37L34 37 34 26 66 26 66 37 83 37 83 73 17 73Z",
        *[path(f"M{x} 57L{x} 72",3.5) for x in range(25,81,7)])
    add("Optical fiber","fibre optic LC SC light",
        "M6 24L94 24M6 76L94 76M6 35L94 35M6 65L94 65",
        "M8 59L23 36 43 64 63 36 78 56",*arr(78,56,94,40,9))
    add("Satellite","GNSS GPS orbit space",
        "M35 41L58 18 82 42 59 65ZM45 29L24 8 7 25 28 46ZM70 54L92 76 75 93 53 71Z",
        "M16 17L36 37M63 63L83 84M46 54L35 65M27 57L43 73M12 63Q12 87 36 87M22 65Q22 77 34 77")
    add("Radio link","point to point wireless bridge WiFi",
        dot(12,50,6),dot(88,50,6),
        "M23 34Q39 50 23 66M33 23Q56 50 33 77M77 34Q61 50 77 66M67 23Q44 50 67 77")
    add("Data bus","serial RS485 CAN differential pair",
        box(9,8,35,30),box(65,70,91,92),
        "M5 42L95 42M5 58L95 58M16 30L16 42M28 30L28 58M72 70L72 42M84 70L84 58",
        dot(16,42),dot(28,58),dot(72,42),dot(84,58))


def templates(design, layer, text, line, symbol, frame):
    # The tallest text layer is the batch field. Keep ratings, connector
    # types and identifiers independent so a batch can also target any one.
    def label(name,w,h,*layers,round_=False):
        design(name,"RF & Comms",w,h,list(layers),round_)

    def title(s,x,y,w,h,face=0):
        return text(s,x,y,w,h,face,True,tracking=3)

    def spec(s,x,y,w,h=40):
        return text(s,x,y,w,h,2,tracking=5)

    def badge(s,x,y,w,h=49):
        return text(s,x,y,w,h,2,False,True,tracking=6)

    def seal(name,icon,value,detail):
        label(name,40,40,layer("shape","Circle",9,9,302,302),
              symbol(icon,102,29,116),title(value,28,149,264,64),
              line(78,222,164),spec(detail,59,236,202,36),round_=True)

    # 1. Antennas, feed lines and connectors
    label("Yagi antenna",50,30,
          symbol("Yagi",15,15,139),badge("VHF",187,12,174),
          title("144 MHz",165,70,226,76),line(12,164,376),
          spec("5 ELEM",12,181,165),line(185,180,4,43),spec("HORIZ",198,181,190))
    seal("Coax spool","Coax","RG-58","50 Ω")
    label("Feed line",50,20,
          badge("ROOF",9,8,125),spec("NORTH MAST",147,11,245),
          title("ANT 02",8,66,259,83,26),symbol("Radio mast",280,55,99))
    label("HF dipole",40,30,frame(320,240),symbol("Dipole",23,33,104),
          title("20 m",135,25,156,79),spec("DIPOLE",134,107,158),
          line(23,157,274),badge("HF",23,170,110),spec("E-W",147,175,148))
    label("Satellite dish",50,30,
          symbol("Dish",7,20,146),line(166,12,4,149),title("DISH 01",179,14,209,71),
          badge("LNB A",192,99,184),line(11,173,378),spec("ROOF  /  WEST",11,186,378))
    label("SMA adapters",40,20,symbol("SMA plug",9,9,116),
          title("SMA",132,9,176,68),badge("M TO F",135,86,170),spec("50 Ω",9,110,115))
    label("BNC patch lead",50,20,
          symbol("BNC jack",7,10,106),title("75 Ω",118,10,155,73),
          badge("2 m",288,22,101),line(119,92,270),spec("BNC TO BNC",118,105,271))
    label("Balun",40,25,frame(320,200),symbol("Transformer",19,34,132),
          title("4:1",154,18,144,82),line(162,107,129),
          spec("BALUN",152,126,150))
    seal("Dummy load","Termination","50 Ω","5 W")
    label("VNA test port",50,25,frame(400,200),badge("VNA",19,17,109),
          title("PORT 1",133,15,242,65,26),line(21,88,358),
          symbol("Coax",19,93,91),spec("TEST CABLE",111,115,268))

    # 2. Bench drawers. F01–F10 and their matching barcodes can advance
    # with a batch. Keep the four transfer functions visually comparable.
    def filter_bin(name,icon,code,kind,value,detail):
        label(name,50,25,symbol(icon,9,52,136),
              text(kind,12,6,264,41,2,True,align=0),badge(code,297,6,94,46),
              line(10,58,380),title(value,153,69,235,66),
              spec(detail,150,144,239))

    filter_bin("Low-pass filter","Low pass","F01","LOW PASS","30 MHz","HF · 50 Ω")
    filter_bin("High-pass filter","High pass","F02","HIGH PASS","100 MHz","VHF · 50 Ω")
    filter_bin("Band-pass filter","Band pass","F03","BAND PASS","433 MHz","UHF · 50 Ω")
    filter_bin("Notch filter","Band stop","F04","BAND STOP","88–108","MHz · FM")

    def inventory(name,icon,code,kind,value,detail):
        label(name,50,30,
              badge(code,12,9,89),text(kind,114,10,273,43,2,True,align=0),
              symbol(icon,6,56,116),title(value,127,59,258,72),
              spec(detail,124,134,265),layer("barcode",code,8,181,384,50))

    inventory("RF attenuator","Attenuator","F05","ATTENUATOR","10 dB","50 Ω · 2 W")
    inventory("Low-noise amp","Amplifier","F06","LNA","20 dB","GAIN · 5 V")
    label("RF mixer",40,30,frame(320,240),symbol("Mixer",16,50,113),
          spec("MIXER",136,26,164),title("NE602",136,68,163,71),
          line(24,160,272),spec("DIP-8",20,174,164),badge("F07",195,170,103))
    label("Local oscillator",50,25,symbol("Oscillator",12,54,131),
          badge("LO",12,8,110),spec("REFERENCE",133,10,250),
          title("10 MHz",145,59,241,71),spec("TCXO",139,142,126),badge("F08",280,136,106))
    inventory("RF splitter","Power split","F09","SPLITTER","2 WAY","50 Ω · SMA")
    # Series DC block, with the choke feeding the combined RF + DC port.
    choke=symbol("Inductor",61,7,67)
    choke[11]=1
    label("Bias tee",40,25,symbol("Capacitor",7,42,66),choke,
          line(68,73,55),line(90,66,4,10),layer("shape","Dot",87,70,10,10),
          title("12 V",130,15,175,68),line(12,105,296),
          spec("BIAS TEE",9,132,196),badge("F10",211,127,98))

    # 3. Station ID, portable radios, wireless links and patch panels
    label("Call sign",50,40,frame(400,320),
          line(30,74,108),symbol("Radio mast",147,20,106),line(262,74,108),
          title("N0CALL",26,129,348,89,26),line(42,233,316),
          spec("FIELD STATION",30,248,340))
    label("Handheld radio",40,30,symbol("Handheld",7,8,135),
          title("HT 04",142,13,170,78),badge("UHF",154,94,146),
          line(13,159,294),spec("TEAM BLUE",12,179,296))
    label("Repeater",50,50,frame(400,400),
          symbol("Radio mast",20,22,112),title("RPT 03",132,27,246,83),
          line(21,149,358),badge("RX",26,177,81,62),spec("145.650",118,179,249,57),
          badge("TX",26,258,81,62),spec("145.050",118,260,249,57),
          spec("MHz · FM",41,338,318))
    label("SDR receiver",50,30,
          badge("RX",12,8,86),spec("SDR RECEIVER",107,10,280),
          symbol("Spectrum",11,68,147),title("SDR 01",174,68,212,72,25),
          line(175,153,211),spec("USB · SMA",172,173,215))
    label("LoRa module",40,30,frame(320,240),symbol("Radio module",19,26,104),
          badge("LoRa",140,26,157),spec("SPI",139,90,160),
          line(20,144,280),title("868 MHz",21,155,278,63))
    seal("GNSS antenna","Satellite","GNSS","ACTIVE")
    label("Wireless bridge",50,25,symbol("Radio link",10,8,110),
          title("LINK A",125,10,260,70,26),spec("5 GHz",129,80,252),
          badge("SITE 01",12,134,174),line(191,157,18),badge("SITE 02",214,134,174))
    label("Ethernet patch",50,20,
          symbol("Ethernet",9,9,100),title("SW1-24",113,5,275,78,25),
          line(114,89,274),spec("CAT6",10,110,114),spec("RACK 02",133,105,251))
    label("Fiber pair",50,25,
          badge("LC",10,14,83),title("FIBER 07",109,7,277,65),
          symbol("Optical fiber",10,73,109),line(133,86,250),
          spec("TX",138,111,100,54),line(254,111,4,54),spec("RX",269,111,107,54))
    label("RS-485 bus",40,25,frame(320,200),symbol("Data bus",19,32,113),
          spec("RS-485",137,22,160),title("BUS 2",139,67,156,64),
          spec("NODE 08",119,138,182))
