"""Original two-colour ornaments and label layouts for Spool.

Paths use the same 100-unit square as the schematic catalog. Interior contours
knock out ink in the path itself, so the paper still shows through.
"""
import re
from math import cos, sin, tau


def mirror(d):
    return re.sub(r'(-?\d+) (-?\d+)', lambda m: f'{100-int(m[1])} {m[2]}', d)


def star(x, y, r):
    return f'M{x} {y-r}L{x+2} {y-2} {x+r} {y} {x+2} {y+2} {x} {y+r} {x-2} {y+2} {x-r} {y} {x-2} {y-2}Z'


def art_catalog(path, dot):
    def ink(d):
        return [0, d, True]  # Even-odd fill for nested contours.

    def pair(d, width=0):
        if width==0:
            return [ink(d), ink(mirror(d))]
        return [path(d, width), path(mirror(d), width)]

    wing = ('M46 40Q29 19 5 17Q0 42 13 55Q17 58 26 56Q9 70 28 81'
            'Q41 87 46 61L46 55Q37 66 27 68Q39 60 46 48Z'
            'M10 24Q25 27 40 41Q19 30 10 30Z'
            'M13 44Q18 32 28 41Q31 51 20 52Q14 51 13 44Z'
            'M31 70Q39 65 39 73Q32 81 28 74Z')
    leaf = 'M49 85Q25 86 13 63Q37 62 49 85ZM20 68Q30 69 40 80Z'
    return {
        'Night moth': [
            *pair(wing), dot(21,44,3),dot(79,44,3),
            ink('M50 28Q57 30 54 38Q60 47 50 86Q40 47 46 38Q43 30 50 28Z'),
            *pair('M49 34Q45 18 32 15',2.4),dot(32,15,2),dot(68,15,2),
            ink(star(50,13,9))],
        'Raven': [
            ink('M4 86Q22 66 28 47Q35 33 49 30Q51 11 67 11Q78 10 82 22'
                'Q96 26 97 36L79 33Q74 39 76 48L72 45Q76 59 62 72'
                'Q57 76 53 73L48 82 56 85 37 85 41 82 45 74 36 76'
                'L14 95 18 85 5 92 14 81Z'
                'M30 59Q38 36 59 38Q43 41 30 59Z'
                'M29 70Q52 55 58 44Q54 59 29 70Z'
                'M42 70Q61 56 63 48Q61 65 42 70Z'
                'M65 23Q71 18 76 22Q72 30 65 23Z'),
            path('M17 85L91 85M69 85L80 75M76 85L83 91M55 71L52 82 60 85',3),
            ink(star(28,21,11)),dot(16,34,2)],
        'Bat': [
            *pair('M50 44Q27 18 3 22Q14 34 8 55Q24 47 29 65Q43 60 50 81L50 44Z'
                  'M15 28Q26 32 33 54Q31 37 15 28ZM25 30Q39 35 45 59Q42 36 25 30Z'),
            ink('M42 28L48 34 52 34 58 28 56 43 50 58 44 43Z'),ink(star(50,16,8))],
        'Rose': [
            ink('M48 62Q26 65 24 48Q9 34 25 25Q24 14 39 14Q51 2 62 13'
                'Q82 12 77 29Q90 47 69 55Q65 67 48 62Z'
                'M24 33Q44 35 54 59Q38 40 24 33Z'
                'M28 24Q46 25 50 40Q35 28 28 24Z'
                'M39 19Q51 10 65 22Q54 21 49 29Q47 21 39 19Z'
                'M55 31Q59 22 71 22Q65 31 55 31Z'
                'M52 48Q51 37 73 30Q60 39 52 48Z'
                'M56 57Q59 45 77 37Q64 51 56 57Z'),
            *pair(leaf),path('M50 59Q53 76 48 94M50 75L59 69',3.5)],
        'Skeleton key': [
            ink('M37 59L61 35Q54 23 64 18Q71 2 86 13Q100 24 86 35'
                'Q82 47 68 42L19 91 12 84 19 77 10 68 16 62 23 69 26 66 20 60 26 54 33 62Z'
                'M68 26Q71 13 80 17Q90 22 82 30Q78 40 68 34Q62 31 68 26Z'),
            path('M50 38L62 50M45 43L57 55',3.2),ink(star(25,27,13)),ink(star(77,73,10))],
        'Crescent': [
            ink('M61 7C26 22 37 75 85 70C65 105 13 91 12 51Q13 10 61 7Z'),
            ink(star(67,36,21)),ink(star(86,15,8)),dot(87,51,3),dot(50,29,2)],
        'Skull': [
            ink('M22 55Q12 50 13 33C15 -3 85 -3 87 33Q88 50 78 55L80 64 65 70'
                'L64 80 58 82 58 72 54 72 54 84 47 84 47 72 43 72 43 82 36 80 35 70 20 64Z'
                'M24 43Q24 30 43 40Q48 56 31 56Q23 54 24 43Z'
                'M76 43Q76 30 57 40Q52 56 69 56Q77 54 76 43Z'
                'M50 51L43 65 50 62 57 65Z'+star(50,22,10)),
            path('M28 73L32 86Q50 96 68 86L72 73',3)],
        'Candle': [
            ink('M49 3Q69 23 53 35Q56 25 50 21Q43 26 47 35Q30 27 49 3Z'),
            path('M50 35L50 43M32 44L68 44 68 83 32 83ZM23 84L77 84 67 92 33 92Z',4),
            ink('M32 44L68 44 68 58Q61 63 59 52L57 65Q52 75 49 64L46 54Q43 51 41 60Q38 66 32 60Z'),
            *pair('M29 33L17 29M31 23L24 15',3),ink(star(16,55,9)),ink(star(84,55,9))],
        'Thorns': [
            *pair('M49 89Q10 51 34 6Q20 57 49 84Z'),
            *pair('M26 42Q10 36 8 18Q26 23 26 42Z'
                  'M25 51Q26 30 41 25Q41 45 25 51ZM31 65Q13 64 6 46Q27 48 31 65Z'
                  'M40 77Q29 59 42 47Q48 61 40 77ZM46 85Q24 91 17 74Q30 70 46 85Z'),
            ink(star(50,16,9)),dot(50,91,4)],
        'Compass star': [
            *pair('M50 3L43 36 19 19 36 43 3 50 36 57 19 81 43 64 50 97Z'),
            path('M50 5L50 95',3),
            *[dot(round(50+40*cos((2*i+1)*tau/16)),round(50+40*sin((2*i+1)*tau/16)),3) for i in range(8)]],
        'All-seeing eye': [
            path('M5 50Q50 5 95 50Q50 95 5 50Z',4),dot(50,50,21,3.8),
            ink('M50 35Q69 49 50 65Q31 49 50 35Z'+star(50,50,7)),
            *pair('M32 24L27 12M18 31L9 23M32 76L27 88M18 69L9 77',3.5),
            ink(star(50,13,10)),ink(star(50,87,10))],
        'Fleur-de-lis': [
            ink('M50 3C24 35 48 34 46 64L54 64C52 34 76 35 50 3ZM50 96L39 79 50 68 61 79Z'),
            *pair('M41 62C36 14 -14 31 16 62C13 39 33 46 35 62ZM35 70Q32 78 21 77Q30 89 42 70Z'),
            path('M30 65L70 65',6)],
    }


def frames(path):
    # A scalloped rim with a small variation in the wax at each impression.
    def point(a, radius):
        return f'{50+radius*cos(a):.2f} {50+radius*sin(a):.2f}'

    def ring(r):
        return 'M'+'L'.join(point(i*tau/120,r) for i in range(120))+'Z'

    wax='M'+point(0,44)
    for i,r in enumerate([51,53,49,54,51,50,53,51,54,50,53,51,52,54,49,52,51,54,50,53]):
        wax+='Q'+point((i+.5)*tau/20,r)+' '+point((i+1)*tau/20,44)
    return {
        'Wax seal': [[0,wax+'Z'+ring(42),True],path(ring(39),1)],
        'Lancet': [
            path('M4 97L4 43Q4 17 50 3Q96 17 96 43L96 97Z',1.45),
            path('M7 94L7 43Q7 19 50 6Q93 19 93 43L93 94Z',.75)],
        'Coffin': [
            path('M26 2L74 2 97 24 76 98 24 98 3 24Z',1.6),
            path('M29 5L71 5 93 25 73 95 27 95 7 25Z',.85)],
        'Plaque': [
            path('M10 4L90 4Q90 14 98 14L98 86Q90 86 90 96L10 96Q10 86 2 86L2 14Q10 14 10 4Z',1.5),
            path('M12 8L88 8Q88 18 95 18L95 82Q88 82 88 92L12 92Q12 82 5 82L5 18Q12 18 12 8Z',.8)],
    }


def templates(design, layer, text, line):
    def label(name, w, h, *items, circle=False):
        design(name, 'Gothic', w, h, list(items), circle)

    def mark(name, x, y, size, turns=0):
        item=layer('art', name, x-size//2, y-size//2, size, size)
        item[11]=turns
        return item

    def shape(name, x, y, w, h):
        return layer('shape', name, x, y, w, h)

    def title(s, x, y, w, h, **opts):
        return text(s, x, y, w, h, 3, tracking=5, **opts)

    def note(s, x, y, w, h=36, **opts):
        return text(s, x, y, w, h, 0, tracking=9, **opts)

    def rule(x, y, width):
        # A small lozenge between two fine horizontal rules.
        n=width//2
        return (line(x,y-1,n-21,3),mark('Compass star',x+n,y,34),line(x+n+21,y-1,n-21,3))

    label('Moth apothecary',50,50,
          shape('Lancet',3,2,394,396),mark('Night moth',200,126,180),
          note('APOTHECARY',51,198,298,38),title('Lavender',45,234,310,80),
          *rule(89,320,222),note('DRIED FLOWERS',51,335,298,32))

    label('Raven bookplate',50,30,
          shape('Plaque',2,1,396,238),mark('Raven',96,117,132),
          line(170,46,3,150),note('EX LIBRIS',185,47,181,35),
          title('Ada Vale',181,86,188,77),*rule(192,180,164))

    label('Midnight tea',50,50,
          shape('Circle',10,10,380,380),shape('Circle',21,21,358,358),
          mark('Crescent',200,103,116),mark('Compass star',107,116,42),
          mark('Compass star',293,116,42),title('Midnight',39,165,322,91),
          *rule(92,269,216),note('BLACK TEA',81,287,238,38),circle=True)

    label('Cathedral candle',40,50,
          shape('Lancet',1,1,318,398),mark('Candle',160,126,147),
          title('Vespers',35,197,250,81),note('CEDAR & PINE',36,277,248,34),
          line(76,320,168,3),text('SOY WAX',64,331,192,34,2,tracking=10))

    label('Cellar key',50,20,
          shape('Box',6,6,388,148),mark('Skeleton key',80,80,126),
          line(151,21,3,118),title('Cellar',168,14,205,83),
          text('NO. 13',195,98,153,42,2,False,True,tracking=10))

    label('Black rose perfume',40,40,
          mark('Rose',160,76,138),title('Black Rose',17,151,286,73),
          *rule(45,235,230),note('EAU DE PARFUM',28,254,264,37))

    label('Bat treat bag',50,30,
          mark('Bat',200,52,102),line(17,49,116,3),line(267,49,116,3),
          title('Night Bites',16,99,368,86,invert=True),
          note('DARK CHOCOLATE',24,192,352,37))

    label('Coffin keepsake',30,50,
          shape('Coffin',2,1,236,398),mark('Skull',120,101,132),
          title('Relics',48,176,144,72),*rule(57,266,126),
          text('NO. 7',66,294,108,38,2,tracking=7))

    label('Thorn herbarium',50,30,
          mark('Thorns',77,120,139),line(157,19,3,202),
          note('HERBARIUM',177,18,202,36,align=0),
          title('Yarrow',177,62,212,88,align=0),
          line(178,162,200,3),text('SPECIMEN 04',177,175,209,38,2,tracking=5))

    label('Moonlit tarot',40,40,
          shape('Circle',9,9,302,302),mark('All-seeing eye',160,93,115),
          title('Tarot',44,144,232,66),
          text('MAJOR ARCANA',47,210,226,36,tracking=2),circle=True)

    label('Fleur monogram',40,40,
          shape('Circle',8,8,304,304),shape('Circle',19,19,282,282),
          mark('Fleur-de-lis',160,63,59),title('V',85,84,150,145),
          mark('Compass star',68,159,44),mark('Compass star',252,159,44),
          note('VALE',87,234,146,38),circle=True)

    label('Gothic return address',50,30,
          shape('Plaque',1,1,398,238),title('Ash House',42,23,316,78),
          *rule(60,106,280),note('13 RAVEN LANE',34,123,332,34),
          note('SALEM, MA 01970',34,161,332,34))

    label('Astral ink',40,40,
          shape('Box',7,7,306,306),mark('Compass star',160,83,132),
          mark('Crescent',64,86,56),mark('Crescent',256,86,56,2),
          title('Obsidian',25,150,270,77),
          note('DRAWING INK',33,240,254,48,invert=True))

    label('Wax letter seal',50,50,
          shape('Wax seal',4,4,392,392),mark('Bat',200,116,124),
          title('Sealed',68,169,264,95),note('WITH LOVE',96,269,208,34),
          mark('Heart',200,323,30),circle=True)

    label('Curiosity cabinet',50,30,
          shape('Plaque',1,1,398,238),note('CABINET',99,32,202,34),
          mark('Fleur-de-lis',63,109,55),mark('Fleur-de-lis',337,109,55),
          title('Oddities',93,68,214,78),text('DRAWER 07',85,155,230,47,2,False,True,tracking=10))
