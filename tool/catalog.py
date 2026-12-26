"""Build the offline Spool starters and normalized vector symbol descriptions.
Run with tool/catalog.ps1 to render thumbnails using the Android compositor.
"""
import json
import gothic
import radio
from pathlib import Path
from math import hypot
base = Path(__file__).resolve().parents[1]
def js(v):
    return json.dumps(v,ensure_ascii=False,separators=(',',':'))
def vec(v):
    if isinstance(v,list): return '#('+' '.join(map(vec,v))+')'
    if isinstance(v,bool): return '#t' if v else '#f'
    return js(v)
def save(file,content):
    (base/file).write_text(content+'\n',encoding='utf-8')
def path(d,w=4):
    return [w,d]
def dot(x,y,r=4,w=0):
    return [w,x,y,r]
def txt(x,y,s,size=18):
    return ['T',x,y,size,s]
def arr(x,y,X,Y,size=10):
    k=size/hypot(X-x,Y-y)
    a,b=(X-x)*k,(Y-y)*k
    return [path(f'M{x} {y}L{X} {Y}',3.4),path(f'M{X} {Y}L{X-a+b*.48:.1f} {Y-b-a*.48:.1f} {X-a-b*.48:.1f} {Y-b+a*.48:.1f}Z',0)]
def box(x,y,X,Y,w=4):
    return path(f'M{x} {y}L{X} {y} {X} {Y} {x} {Y}Z',w)
catalog={}
icons=[]
def add(name,aliases,*ops):
    assert name not in catalog
    icons.append([name,group,aliases,len(icons)])
    catalog[name]=[path(op) if isinstance(op,str) else op for op in ops]
def group_start(name):
    global group
    if icons: assert len(icons)%12==0, (len(icons), group)
    group=name
group_start("Resistors")
R='M4 50L17 50 23 35 33 65 44 35 55 65 66 35 77 65 83 50 96 50'
iec=['M4 50L22 50M78 50L96 50',box(22,37,78,63)]
add("Resistor","resistance ohm R ANSI zigzag",R)
add("IEC resistor","resistance ohm R rectangular",*iec)
add("Potentiometer","variable resistor pot VR wiper",R,*arr(50,93,50,59))
add("Rheostat","variable resistor adjustable",R,*arr(20,83,81,18,14))
add("Trimmer","preset potentiometer trim pot",*iec,'M24 80L77 20M69 14L84 26')
add("Thermistor","temperature resistor sensor NTC PTC",*iec,'M9 78L23 78 78 22',txt(27,18,"t°",30))
add("Photoresistor","light sensor LDR CdS",*iec,dot(50,50,36,3),*arr(9,8,26,28),*arr(25,4,42,24))
add("Varistor","MOV VDR voltage resistor surge",*iec,'M12 80L26 80 78 20',txt(28,21,"U"))
add("Shunt","current sense resistor Kelvin",*iec,'M15 50L15 79 32 79M85 50L85 79 68 79')
add("Resistor array","network SIP parallel pack",*[path(f'M5 {y}L25 {y}M75 {y}L95 {y}') for y in (22,50,78)],*[box(25,y-8,75,y+8,3) for y in (22,50,78)])
add("Fuse","protection F cartridge",*iec,'M22 50L78 50')
add("Resettable fuse","polyfuse PTC protection",*iec,'M22 50L78 50M14 82L26 82 78 18')
group_start("Reactive")
C='M4 50L42 50M42 20L42 80M58 20L58 80M58 50L96 50'
plus='M17 25L33 25M25 17L25 33'
coil='M4 54L14 54C14 26 32 26 32 54C32 26 50 26 50 54C50 26 68 26 68 54C68 26 86 26 86 54L96 54'
add("Capacitor","ceramic C MLCC nonpolar film",C)
add("Polarized cap","electrolytic tantalum polarized capacitor",plus,'M4 50L40 50M40 20L40 80M65 20Q47 50 65 80M56 50L96 50')
add("Variable cap","capacitor tuning",C,*arr(22,82,79,16,13))
add("Trimmer cap","preset adjustable capacitor",C,'M22 82L76 18M67 12L84 25')
add("Inductor","L air core coil choke",coil)
add("Iron core","inductor coil choke",'M16 20L84 20M16 27L84 27',coil)
add("Ferrite core","choke inductor coil",coil,'M16 23L32 23M42 23L58 23M68 23L84 23')
add("Variable coil","inductor tuning",coil,*arr(21,83,81,16,14))
primary='M17 6L17 17C40 17 40 33 17 33C40 33 40 50 17 50C40 50 40 67 17 67C40 67 40 83 17 83L17 94'
secondary='M83 6L83 17C60 17 60 33 83 33C60 33 60 50 83 50C60 50 60 67 83 67C60 67 60 83 83 83L83 94'
add("Transformer","coil power winding isolation",primary,secondary,'M45 16L45 84M55 16L55 84')
add("Air transformer","RF coupled inductors coil",primary,secondary)
add("Center tap","transformer CT winding",primary,secondary,'M45 16L45 84M55 16L55 84M83 50L96 50')
add("Crystal","quartz resonator oscillator XTAL",box(40,23,60,77),'M4 50L29 50M29 26L29 74M71 26L71 74M71 50L96 50')
group_start("Diodes")
leads='M4 50L33 50M64 50L96 50'
tri='M33 31L33 69 64 50Z'
bar='M64 30L64 70'
di=[leads,tri,bar]
add("Diode","D rectifier switching signal",*di)
add("Zener","breakdown regulator diode",leads,tri,'M54 23L64 30 64 70 74 77')
add("Schottky","barrier diode",leads,tri,'M53 33L53 26 64 26 64 74 75 74 75 67')
add("LED","light emitting diode lamp",*di,*arr(51,30,69,9),*arr(68,30,86,9))
add("Photodiode","optical sensor light diode",*di,*arr(71,8,52,29),*arr(87,8,68,29))
add("Varactor","varicap tuning diode capacitor",'M4 50L27 50M75 50L96 50M27 31L27 69 57 50ZM57 29L57 71M70 29Q81 50 70 71')
add("Tunnel diode","Esaki negative resistance",leads,tri,'M54 30L64 30 64 70 54 70')
add("TVS pair","bidirectional transient suppressor diode",'M4 50L15 50M85 50L96 50M15 31L15 69 50 50ZM85 31L85 69 50 50ZM40 23L50 30 50 70 60 77')
add("SCR","thyristor silicon controlled rectifier",*di,'M64 59L83 79 95 79')
add("DIAC","bidirectional trigger diode",'M4 50L34 50M66 50L96 50M34 14L34 86M66 14L66 86M34 18L66 34 34 50M66 50L34 66 66 82')
add("TRIAC","thyristor bidirectional AC",'M4 50L34 50M66 50L96 50M34 14L34 86M66 14L66 86M34 18L66 34 34 50M66 50L34 66 66 82M66 64L83 86 96 86')
add("Bridge","full wave rectifier diode AC DC",'M50 12L88 50 50 88 12 50ZM4 50L12 50M88 50L96 50M50 5L50 12M50 88L50 95',txt(50,38,'+',20),txt(50,63,'−',22),txt(32,50,'~'),txt(68,50,'~'))
group_start("Transistors")
bjt='M38 23L38 77M38 39L72 17 72 5M38 61L72 83 72 95'
basewire='M4 50L38 50'
for name,n in [('NPN',True),('PNP',False)]:
    arrow=arr(42,64,70,82,14) if n else arr(70,82,42,64,14)
    add(name,'bipolar transistor BJT',basewire,bjt,*arrow)
    add(name+' photo','phototransistor optical sensor',bjt,*arrow,*arr(6,16,29,37),*arr(6,37,29,58))
    add(name+' pair','Darlington pair transistor',
        'M4 50L23 50M23 32L23 68M23 44L44 25 77 25M23 56L42 71 52 71M52 45L52 86M52 56L77 38 77 5M52 75L77 90 77 96',
        *(arr(25,58,41,70,10)+arr(54,76,76,89,11) if n else arr(41,70,25,58)+arr(76,89,54,76,11)))
    ch='N' if n else 'P'
    add(ch+' JFET','field effect transistor junction',
        'M46 22L46 78M46 28L74 28 74 5M46 72L74 72 74 95M4 50L46 50',
        *(arr(24,50,44,50,13) if n else arr(44,50,24,50,13)))
    for depletion in (False,True):
        add(ch+(' depletion' if depletion else ' MOSFET'),'mos transistor '+ch+' channel FET '+('depletion' if depletion else 'enhancement'),
            'M4 71L31 71 31 25M43 26L78 26 78 5M43 74L78 74 78 95M43 50L78 50 78 74',dot(78,74),
            ('M43 18L43 82' if depletion else 'M43 18L43 34M43 43L43 57M43 66L43 82'),
            *(arr(72,50,46,50,13) if n else arr(46,50,72,50,13)))
group_start("Switches")
ends=['M4 50L26 50M74 50L96 50',dot(26,50,5),dot(74,50,5)]
add("SPST open","switch single pole NO",*ends,'M26 50L70 24')
add("SPST closed","switch NC single pole",*ends,'M26 50L74 50')
add("SPDT","switch selector changeover",'M4 50L26 50 74 25 96 25M74 75L96 75',dot(26,50,5),dot(74,25,5),dot(74,75,5))
add("DPST","switch double pole",'M4 33L24 33 70 11M76 33L96 33M4 83L24 83 70 61M76 83L96 83M47 22L47 32M47 42L47 52M47 62L47 72',*[dot(x,y) for x in (24,76) for y in (33,83)])
add("DPDT","switch double changeover",'M4 25L24 25 76 9 96 9M76 40L96 40M4 75L24 75 76 59 96 59M76 90L96 90M50 17L50 27M50 37L50 47M50 57L50 67',*[dot(76,y) for y in (9,40,59,90)],dot(24,25),dot(24,75))
add("Push NO","momentary switch button normally open",*ends,'M18 37L82 37M50 37L50 14M37 14L63 14')
add("Push NC","momentary switch button normally closed",*ends,'M18 54L82 54M50 54L50 23M37 23L63 23')
add("Reed switch","magnetic sensor relay",box(10,30,90,70),'M4 50L31 50 58 45M96 54L43 54')
add("Relay coil","electromagnetic K contactor",box(24,32,76,68),'M4 50L24 50M76 50L96 50')
add("Relay","switch electromagnetic SPST coil",box(26,59,74,85),'M4 72L26 72M74 72L96 72M4 32L25 32 71 9M75 32L96 32M50 20L50 29M50 39L50 48',dot(25,32),dot(75,32))
add("Rotary","selector switch pole multiposition",'M6 50L32 50 70 27M73 27L94 27M79 50L96 50M73 73L94 73',dot(32,50,5),dot(73,27),dot(79,50),dot(73,73))
add("DIP switch","binary switch bank",box(8,20,92,80),*[box(x,31,x+10,69,3) for x in (18,39,61,82-1) if x<80],*[box(x,y,x+10,y+13,0) for x,y in ((18,31),(39,56),(61,31))])
group_start("Power")
add("Cell","DC source battery single",'M5 50L41 50M41 19L41 81M60 33L60 67M60 50L95 50',plus,'M70 25L86 25')
add("Battery","cells DC pack power",'M4 50L29 50M29 19L29 81M42 34L42 66M58 19L58 81M71 34L71 66M71 50L96 50M6 24L20 24M13 17L13 31M80 24L94 24')
src=['M50 4L50 20M50 80L50 96',dot(50,50,30,4)]
add("DC source","voltage power supply",*src,'M42 38L58 38M50 30L50 46M42 63L58 63')
add("AC source","voltage sine power",*src,'M30 50C36 17 45 34 50 50C55 66 64 83 70 50')
add("Current source","constant generator power",*src,*arr(50,69,50,31,14))
add("Earth","ground PE protective earth GND",'M50 6L50 47M15 47L85 47M27 62L73 62M40 77L60 77')
add("Signal ground","common GND reference",'M50 6L50 47M17 47L83 47 50 82Z')
add("Chassis","ground frame GND",'M50 6L50 46M22 46L86 46M29 46L13 74M56 46L40 74M83 46L67 74')
add("Positive rail","VCC VDD supply power",'M50 88L50 20M24 20L76 20',txt(76,51,'+',24))
add("Negative rail","VEE VSS power supply",'M50 12L50 80M24 80L76 80',txt(76,46,'−',24))
add("AC","sine alternating current",'M6 50C20 4 34 4 50 50C66 96 80 96 94 50')
add("DC","direct current",'M8 37L92 37M8 62L25 62M42 62L58 62M75 62L92 62')
group_start("Logic")
for gate in ('AND','OR','XOR'):
    for inv in (False,True):
        name={'AND':'NAND','OR':'NOR','XOR':'XNOR'}[gate] if inv else gate
        ops=['M4 35L23 35M4 65L23 65','M23 20L46 20C86 20 86 80 46 80L23 80Z'] if gate=='AND' else [
            'M4 35L29 35M4 65L29 65','M22 20Q42 50 22 80Q57 81 76 50Q57 19 22 20Z']
        if gate=='XOR': ops.append('M12 20Q32 50 12 80')
        if inv: ops += [dot(82,50,6,3.5),'M88 50L96 50']
        else: ops.append('M76 50L96 50')
        add(name,"gate logic "+('exclusive' if gate=='XOR' else ''),*ops)
buf='M4 50L24 50M24 20L24 80 76 50Z'
add("NOT","logic inverter gate",buf,dot(82,50,6,3.5),'M88 50L96 50')
add("Buffer","logic gate",buf,'M76 50L96 50')
add("Tri-state","logic gate buffer enable",buf,'M76 50L96 50M45 32L45 8')
add("Schmitt","logic trigger buffer hysteresis",buf,'M76 50L96 50',path('M30 57L42 57 42 43 54 43M36 57L36 43',2.6))
add("D flip-flop","register memory logic clock",box(21,15,79,85),'M4 31L21 31M4 67L21 67 31 74 21 81M79 31L96 31M89 67L96 67',dot(84,67,5,3),txt(36,33,'D'),txt(65,33,'Q'))
add("Multiplexer","mux logic selector",'M24 12L74 29 74 71 24 88ZM4 33L24 33M4 67L24 67M74 50L96 50M49 79L49 96',txt(46,50,"2:1",17))
group_start("ICs")
amp='M20 10L20 90 84 50ZM4 32L20 32M4 68L20 68M84 50L96 50'
pol=path('M27 32L39 32M27 68L39 68M33 62L33 74',3)
add("Op-amp","operational amplifier analog",amp,pol)
add("Comparator","analog IC",amp,pol,path('M38 56L47 56 47 44 56 44',3))
add("Amplifier","gain analog audio",'M4 50L20 50M20 10L20 90 84 50ZM84 50L96 50',txt(42,50,"A",24))
add("Regulator","voltage LDO IC power",'M4 40L17 40M83 40L96 40M50 65L50 94',box(17,14,83,65),txt(50,40,"REG",26))
add("Converter","buck boost DC DC power module",box(16,16,84,84),'M4 50L16 50M84 50L96 50M16 84L84 16M24 30L49 30M24 37L32 37M40 37L49 37M51 64L76 64M51 71L60 71M68 71L76 71')
add("Optocoupler","optoisolator optoisolator phototransistor",box(10,12,90,88,3),'M4 25L25 25 25 35M14 35L36 35 25 55ZM13 55L37 55M25 55L25 75 4 75M63 32L63 68M63 42L81 25 96 25M63 58L81 75 96 75',*arr(38,42,55,34,8),*arr(38,55,55,47,8),*arr(64,59,80,74,9))
for tag,name,keywords in [('IC','IC','integrated circuit chip package DIP'),('MCU','MCU','microcontroller processor module'),('MEM','Memory','RAM EEPROM flash ROM'),('ADC','ADC','analog digital converter'),('DAC','DAC','digital analog converter'),('555','Timer','oscillator timer')]:
    add(name,keywords,box(14,12,86,88),'M3 25L14 25M3 42L14 42M3 59L14 59M3 76L14 76M86 25L97 25M86 42L97 42M86 59L97 59M86 76L97 76',dot(24,22,3),txt(50,52,tag,25 if tag in ('MEM','MCU') else 28))
group_start("I/O")
for name,abbr,kw in [('Motor','M','DC actuator'),('Generator','G','dynamo')]:
    add(name,kw,'M4 50L20 50M80 50L96 50',dot(50,50,30,4),txt(50,50,abbr,32))
add("Lamp","bulb indicator light",'M4 50L19 50M81 50L96 50M28 28L72 72M28 72L72 28',dot(50,50,31,4))
add("Speaker","audio loudspeaker driver sound",'M5 38L26 38M5 62L26 62M43 32L78 11 78 89 43 68',box(26,32,43,68))
add("Buzzer","piezo beeper sound",'M4 35L26 35M4 65L26 65M26 17L26 83C70 83 70 17 26 17ZM69 29Q87 50 69 71M81 16Q108 50 81 84')
add("Microphone","audio electret mic transducer",dot(50,49,26,4),'M13 18L13 80M63 27L78 15 96 15M63 71L78 83 96 83')
add("Antenna","aerial RF radio",'M50 94L50 9M12 9L50 50 88 9')
add("Loop antenna","RF radio aerial",'M33 95L33 69C-11 -7 111 -7 67 69L67 95')
add("Fan","cooling blower motor",dot(50,50,42,3),dot(50,50,6),path('M50 50C16 26 45 4 58 16Q66 26 50 50M50 50C74 16 96 45 84 58Q74 66 50 50M50 50C84 74 55 96 42 84Q34 74 50 50M50 50C26 84 4 55 16 42Q26 34 50 50',0))
add("Solenoid","valve actuator electromagnet",coil,'M22 75L22 90M78 75L78 90M5 82L95 82M20 17L80 17')
add("7-segment","display LED digit",'M31 12L74 12M26 17L24 45M22 55L20 83M25 88L68 88M73 83L75 55M77 45L79 17M29 50L70 50',dot(88,86))
add("Sensor","module transducer",box(20,25,80,75),'M50 6L50 25M50 75L50 94M80 50L96 50',txt(50,50,'S',28))
group_start("Wiring")
for name,text in [('Voltmeter','V'),('Ammeter','A'),('Ohmmeter','Ω')]:
    add(name,'measurement meter test instrument',dot(50,50,32,4),'M4 50L18 50M82 50L96 50',txt(50,50,text,33))
add("Test point","probe TP pin",dot(50,25,11,4),'M50 36L50 83M15 83L85 83',dot(50,83,5))
add("Junction","wires connection node",'M5 50L95 50M50 5L50 95',dot(50,50,9))
add("Crossover","wire bridge crossing",'M4 50L34 50C34 28 66 28 66 50L96 50M50 4L50 27M50 45L50 96')
add("Terminal","contact lug post",'M4 50L62 50',dot(75,50,13,4))
add("Connector","plug socket pair contact",'M4 50L44 50M59 30C88 30 88 70 59 70M81 50L96 50',dot(46,50,8))
add("Header","male pin connector strip",box(21,11,61,89),*[path(f'M42 {y}L95 {y}') for y in (25,50,75)],*[box(35,y-5,45,y+5,0) for y in (25,50,75)])
add("Terminal block","screw connector barrier",box(15,9,65,91),*[dot(40,y,12,3) for y in (28,72)],'M32 36L48 20M32 80L48 64M65 28L96 28M65 72L96 72M15 50L65 50')
add("Jumper","shunt link short pins",'M4 64L28 64M72 64L96 64M28 64L28 31 72 31 72 64',dot(28,64,6),dot(72,64,6))
add("No connect","NC unused pin wire",'M5 50L62 50M45 33L79 67M45 67L79 33')
assert len(catalog)==120
radio.symbols(group_start,add,path,dot,box,arr)
assert len(catalog)==144
motifs=gothic.art_catalog(path,dot)
frames=gothic.frames(path)
artwork=list(motifs)+["Screw","Beans","Leaf","Heart","Wi-Fi","Smile"]
assert len({**catalog,**motifs,**frames})==len(catalog)+len(motifs)+len(frames)
save("assets/parts.json",js({**catalog,**motifs,**frames}))
save("tests/fixtures/artwork.json",js(artwork))
save("app/artwork.moi","(library (app artwork)\n  (export ornaments)\n  (import)\n  (def ornaments '("+' '.join(map(js,artwork))+")))")
save("tests/fixtures/symbols.json",js(list(catalog)))
groups=list(dict.fromkeys(x[1] for x in icons))
save('app/parts.moi','(library (app parts)\n  (export symbols symbol-groups)\n  (import)\n  (def symbol-groups \'("All" '+' '.join(map(js,groups))+'))\n  (def symbols \'(\n    '+'\n    '.join(map(vec,icons))+')))')

designs=json.loads((base/'tool/originals.json').read_text(encoding="utf-8-sig"))
assert len(designs)==10

def layer(kind,value,x,y,w,h,font=0,bold=False,invert=False,align=1,caption=False):
    return [kind,value,x,y,w,h,font,bold,invert,align,caption,0,False]
def text(value,x,y,w,h,font=0,bold=False,invert=False,align=1,tracking=None):
    # Leave extra air around mono capitals and fine serifs. Tracking is
    # opt-in for templates, so saved labels keep their previous spacing.
    if tracking is None:
        tracking = (7 if bold else 5) if font==2 else (4 if font==1 else 2)
    return layer('text',value,x,y,w,h,font,bold,invert,align) + ([tracking] if tracking else [])
def line(x,y,w,h=4):
    return layer('shape','Line',x,y,w,h)
def frame(w,h):
    return layer('shape','Box',6,6,w-12,h-12)
def symbol(key,x,y,size):
    assert key in catalog
    return layer('symbol',key,x,y,size,size)
def design(name,category,w,h,layers,round_=False):
    assert not any(d[0]==name for d in designs),name
    for a in layers:
        assert 0<=a[2]<a[2]+a[4]<=8*w and 0<=a[3]<a[3]+a[5]<=8*h,(name,a)
    designs.append([name,w,h,round_,layers,category,(len(designs)*5+3)%6,'',False])

# Four editable everyday sets. Geometry reflects the intended use of each label.
for name,a,b,c,mode in [
    ('Dry goods','PANTRY  /  04','Rolled oats','BEST BY   04 / 28',0),
    ('Baking jar','BAKING','Cocoa','UNSWEETENED',1),
    ('Tea tin','LOOSE LEAF','Earl Grey','STEEP 3–5 MIN',1),
    ('Meal prep','MONDAY','Chickpea bowl','PREPARED    /    /',2),
    ('Freezer bag','FREEZER','Tomato soup','DATE   /   /  QTY 2',2),
    ('Homemade jam','SMALL BATCH','Apricot','PRESERVES',1),
    ('Spice blend','SPICE NO. 7','Garam masala','BLENDED    /    /',0),
    ('Sourdough','STARTER','Fed today','TIME   :   AM/PM',0),
    ('Lunch box','LUNCH','ALEX','ROOM  6B',2),
    ('Coffee beans','SINGLE ORIGIN','Ethiopia','ROASTED    /    /',0)]:
    if mode==1:
        design(name,'Kitchen',40,40,[layer('shape','Circle',10,10,300,300),text(a,55,66,210,32,2),text(b,30,101,260,86,1),line(91,195,138,3),text(c,44,206,232,34)],True)
    elif mode==0:
        design(name,'Kitchen',50,30,[frame(400,240),text(a,27,22,346,32,2,True),line(32,64,336,3),text(b,23,80,354,77,1),text(c,30,178,340,36,2)])
    else:
        design(name,'Kitchen',50,30,[text(a,12,10,376,54,0,True,True),text(b,15,73,370,78,0,True),line(10,165,380),text(c,14,181,372,38,2)])

for name,room,item,code in [
    ('Storage tote','ATTIC','Winter clothes','B-04'),('Moving box','KITCHEN','Glassware','12'),
    ('File folder','FINANCE','Receipts','2026'),('Toy basket','PLAYROOM','Building blocks','03'),
    ('Linen shelf','BATH','Hand towels','L-2'),('Garden seeds','SPRING','Roma tomato','A-7'),
    ('School book','PROPERTY OF','Sam Rivera','6B'),('Key tag','FRONT','Spare key','02'),
    ('Craft drawer','STUDIO','Sewing thread','C-8'),('Photo archive','FAMILY','Summer trips','2025')]:
    i=len(designs)%3
    if i==0:
        design(name,'Home',50,20,[text(code,7,8,105,144,0,True,True),text(room,129,20,255,36,2,True,False,0),line(129,68,257,3),text(item,128,81,258,58,0,True,False,0)])
    elif i==1:
        design(name,'Home',40,30,[frame(320,240),text(room,22,22,176,35,2,True,False,0),text(code,203,17,99,51,2,True,True),line(21,83,278),text(item,21,102,278,98,1)])
    else:
        design(name,'Home',40,20,[text(room,9,10,214,44,0,False,True,tracking=5),text(code,228,9,83,44,2,True),text(item,10,68,300,70,0,True)])

for name,part,size,kind,loc in [
    ('Socket set','SOCKETS','10 mm','1/4 DRIVE','T-01'),('Hex keys','HEX KEYS','2.5 mm','METRIC','T-02'),
    ('Drill bits','HSS DRILL','3.2 mm','STEEL','T-03'),('Cable ties','CABLE TIES','150 mm','BLACK','F-04'),
    ('Washers','WASHERS','M4','FLAT  /  A2','F-05'),('Wood screws','SCREWS','4 × 30','WOOD  /  TX20','F-06'),
    ('Sandpaper','ABRASIVE','P240','FINE','S-07'),('Bearings','BEARINGS','608-2RS','8 × 22 × 7','M-08'),
    ('Heat shrink','TUBING','Ø 6 mm','2:1 / BLACK','W-09'),('Printer filament','FILAMENT','PLA','WHITE  /  1.75','P-10')]:
    if len(designs)%2:
        design(name,'Workshop',50,30,[text(part,12,9,248,45,2,True,False,0),text(loc,270,6,118,52,2,True,True),line(10,69,380),text(size,11,77,378,87,0,True),text(kind,15,179,370,42,2)])
    else:
        design(name,'Workshop',40,25,[text(part,6,6,308,46,0,True,True),text(size,7,60,306,81,0,True),text(kind,8,151,204,37,2,True,False,0),text(loc,218,151,94,37,2,True)])

for name,top,primary,under,code in [
    ('Retail price','STUDIO 01','$12.50','HANDMADE','A1205'),('Stock barcode','INVENTORY','BIN  12','SMALL · BLUE','B120'),
    ('Device asset','PROPERTY OF','Workshop','RETURN TO DESK','IT043'),
    ('Parcel ID','DISPATCH','Order 024','BOX  1 / 2','PK024'),
    ('Web link','WEB LINK','Catalog','SCAN TO VIEW','https://example.com'),
    ('Contact QR','CONTACT','Alex Morgan','EMAIL ME','mailto:alex@example.com'),
    ('Event badge','VISITOR','Taylor','STUDIO TOUR',''),
    ('Quality check','INSPECTED','PASS','BY             DATE',''),
    ('Order pickup','PICKUP','No. 218','NAME    /    TIME',''),
    ('Gift seal','A LITTLE','Thank you','FOR YOUR ORDER','')]:
    if name=='Gift seal':
        design(name,'Business',40,40,[text(top,58,35,204,34,2),layer('art','Heart',131,74,58,58),text(primary,24,135,272,70,1),text(under,33,207,254,34,tracking=5)],True)
    elif len(code)>8:
        design(name,'Business',50,30,[text(top,9,30,202,36,2),text(primary,9,73,202,68,0,True),line(66,151,88,3),text(under,7,168,206,35),layer('qr',code,214,28,184,184)])
    elif code:
        if name=='Device asset':
            design(name,'Business',50,30,[text(top,8,9,208,42,0,False,True,tracking=5),
                text(under,8,112,384,32,2),text(primary,8,49,384,61,0,True),
                layer('barcode',code,12,149,376,88,caption=True),line(226,29,166,3)])
        else:
            design(name,'Business',50,30,[text(top,8,5,197,42,2,True,True),text(under,210,8,182,36),text(primary,11,52,378,65,0,True),layer('barcode',code,12,127,376,104,caption=True)])
    else:
        design(name,'Business',50,30,[text(top,6,6,388,54,0,True,True),text(primary,12,76,376,86,0,True),line(13,173,374,3),text(under,13,187,374,36,2)])
assert len(designs)==50

# All values, package lines, lot IDs, codes and symbols are separate editable layers.
parts=[
("Resistor","Resistor","10 kΩ","1% · 1/4 W","AXIAL"),
("Chip resistor","IEC resistor","4.7 kΩ","1%  ·  0805","SMD"),
("Ceramic cap","Capacitor","100 nF","50 V  ·  X7R","0603"),
("Electrolytic","Polarized cap","470 µF","25 V  ·  RADIAL","THT"),
("Film capacitor","Capacitor","0.1 µF","100 V  ·  FILM","THT"),
("Tantalum cap","Polarized cap","10 µF","16 V  ·  CASE A","SMD"),
("Power inductor","Iron core","22 µH","SHIELDED","SMD"),
("Potentiometer","Potentiometer","B10K","10 kΩ  ·  LINEAR","PANEL"),
("Trimmer pot","Trimmer","103","10 kΩ·MULTITURN","3296"),
("Quartz crystal","Crystal","16 MHz","HC-49  ·  2 PIN","XTAL"),
("Rectifier","Diode","1N4007","STD · DO-41","THT"),
("Signal diode","Diode","1N4148","SWITCHING  ·  DO-35","THT"),
("Schottky","Schottky","SS34","SCHOTTKY  ·  SMA","SMD"),
("Zener diode","Zener","5.1 V","BZX55C5V1","DO-35"),
("Red LED","LED","RED","DIFFUSED  ·  5 mm","LED"),
("White LED","LED","WHITE","COOL  ·  2835","SMD"),
("Infrared LED","LED","940 nm","IR LED · 5 mm","IR"),
("Photodiode","Photodiode","BPW34","LIGHT SENSOR","THT"),
("TVS protection","TVS pair","SMBJ12CA","BIDIRECTIONAL","SMB"),
("Diode bridge","Bridge","DB107","FULL BRIDGE","DIP-4"),
("NPN transistor","NPN","2N3904","NPN  ·  TO-92","TO-92"),
("PNP transistor","PNP","2N3906","PNP  ·  TO-92","TO-92"),
("N MOSFET","N MOSFET","IRLZ44N","N-CH · LOGIC","TO-220"),
("P MOSFET","P MOSFET","AO3401A","P-CHANNEL","SOT-23"),
("Darlington","NPN pair","TIP120","NPN  ·  POWER","TO-220"),
("Optocoupler","Optocoupler","PC817","OPTO · DIP-4","DIP-4"),
("Triac","TRIAC","BT136","TRIAC · TO-220","TO-220"),
("NTC sensor","Thermistor","10 kΩ","NTC  ·  B3950","BEAD"),
("Light sensor","Photoresistor","GL5528","PHOTORESISTOR","LDR"),
("Temperature IC","Sensor","DS18B20","1-WIRE · DIGITAL","TO-92"),
("Dual op-amp","Op-amp","LM358","DUAL  ·  DIP-8","DIP-8"),
("Comparator","Comparator","LM393","DUAL  ·  DIP-8","DIP-8"),
("Timer IC","Timer","NE555","PRECISION TIMER","DIP-8"),
("NAND gates","NAND","74HC00","QUAD  ·  2 INPUT","DIP-14"),
("Shift register","IC","74HC595","SERIAL IN · 8 BIT","DIP-16"),
("Microcontroller","MCU","ATmega328P","AVR  ·  DIP-28","DIP-28"),
("EEPROM","Memory","24LC256","I2C  ·  DIP-8","DIP-8"),
("Voltage regulator","Regulator","L7805","FIXED  ·  5 V","TO-220"),
("Buck converter","Converter","LM2596","STEP DOWN","MODULE"),
("MCU board","MCU","ESP32","DEV BOARD","WI-FI"),
("Tactile switch","Push NO","6 × 6 mm","MOMENTARY NO","NO"),
("Toggle switch","SPDT","SPDT","ON  /  ON","PANEL"),
("Power relay","Relay","5 V","COIL  ·  SPDT","RELAY"),
("Glass fuse","Fuse","F1A","5×20 mm · FAST","FUSE"),
("Resettable fuse","Resettable fuse","500 mA","PTC  ·  HOLD","THT"),
("Pin headers","Header","2.54 mm","MALE  ·  1 × 40","PINS"),
("JST connectors","Connector","XH 2P","2.5 mm · WHITE","JST"),
("Screw terminals","Terminal block","5.08 mm","2 WAY  ·  GREEN","PCB"),
("Jumper caps","Jumper","2.54 mm","SHORTING LINK","2 PIN"),
("Piezo buzzer","Buzzer","5 V","ACTIVE BUZZER","THT")]
assert len(parts)==50
for i,(name,mark,value,detail,pack) in enumerate(parts):
    row=chr(ord('A')+i//10)
    loc=row+str(i%10+1).zfill(2)
    detail=detail.replace('  ·  ', ' · ')
    kind=i%5
    if kind==0:
        # DM Mono fits ¼ into one cell. Full-height digits in separate cells
        # keep the diagonal clear of both digits on thermal stock.
        spec = (text(detail,147,142,243,46,2,tracking=0) if name=="Resistor"
                else text(detail,144,144,250,42,0 if len(detail)>12 else 2,tracking=4))
        design(name,'Electronics',50,25,[
            text(name.upper(),9,8,283,38,2,True,False,0),text(loc,302,4,91,44,2,True,True),
            line(9,53,382),symbol(mark,12,68,112),line(135,67,4,118),
            text(value,151,64,235,75,0,True),spec])
    elif name in ('Signal diode','Infrared LED','JST connectors'):
        # A full-width spec line keeps the units away from the drawer tab.
        design(name,'Electronics',40,20,[
            symbol(mark,6,4,87),text(value,99,10,140,68,0,True),line(10,94,300,3),
            text(detail,8,105,304,46,0,tracking=4),text(loc,245,21,69,49,2,True,True)])
    elif name=='EEPROM':
        design(name,'Electronics',40,20,[
            symbol(mark,5,0,115),text(value,128,14,183,71,0,True),line(122,98,187,3),
            text(detail,10,112,223,40,2),text(loc,241,108,72,45,2,True,True)])
    elif kind==1:
        design(name,'Electronics',40,20,[
            symbol(mark,6,2,94),text(value,105,7,207,76,0,True),line(11,97,298,3),
            text(detail,10,106,223,45,0 if len(detail)>11 else 2,False,False,0,tracking=5),
            text(loc,241,106,72,45,2,True,True)])
    elif kind==2:
        design(name,'Electronics',50,30,[
            text(loc,9,8,81,43,2,True,True),text('VOLTAGE REG.' if name=='Voltage regulator' else name.upper(),101,11,293,37,2,True,False,0,tracking=9),
            symbol(mark,6,53,112),text(value,121,55,270,63,0,True),
            text(detail,121,123,271,37,0 if len(detail)>14 else 2),layer('barcode',loc,8,167,235,66),
            text(pack,248,174,143,48,2,False,True)])
    elif kind==3:
        design(name,'Electronics',40,30,[
            frame(320,240),text(name.upper(),19,17,282,33,2,True),line(17,58,286,3),
            symbol(mark,17,68,99),text(value,123,64,179,60,0,True),text(pack,128,130,170,43,2,False,True),
            text(detail,17,181,286,39,0 if name=='Glass fuse' else 2,tracking=6)])
    else:
        design(name,'Electronics',50,30,[
            symbol(mark,12,15,145),text(pack,169,123,138,43,2,False,True),line(11,178,378,3),
            text(value,169,8,222,66,0,True,False,0),text(name,169,76,222,38,0,False,False,0,tracking=4),
            text(detail,12,188,376,43,0 if 'mm' in detail else 2),
            text(loc,318,122,73,44,2,True)])
assert len(designs)==100
gothic.templates(design,layer,text,line)
assert len(designs)==115
radio.templates(design,layer,text,line,symbol,frame)
assert len(designs)==145
save('tests/fixtures/templates.json',js(designs))
save('app/templates.moi','(library (app templates)\n  (export starters)\n  (import)\n  ;; Generated by tool/catalog.py. All measurements are integer printer dots.\n  (def starters \'(\n    '+'\n    '.join(map(vec,designs))+')))')
