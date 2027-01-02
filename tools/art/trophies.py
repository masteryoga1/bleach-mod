"""The trophies: a stand for each group, and on it a small picture that is cut out thick, its middle thicker than its edge.

Each picture is at most 14 by 14 pixels, a letter of COLOURS a pixel; one that starts with "|" is a left half, mirrored.
What is lower than 14 stands on a rod. FILES holds the blockstates and models made from the same pictures.
"""
import json

from paint import CLEAR, Canvas, grain, mix, pick, tones

SIZE, SHEET = 14, 32
WHITE, BLACK = (255, 255, 255, 255), (10, 8, 16, 255)
COLOURS = {letter: tones(code)[0] for letter, code in {
    "w": "e4e4ec", "g": "8f94a2", "s": "b9c3d2", "d": "474856", "k": "24232d", "r": "bf2f2f", "o": "e2792c", "y": "f2cd4a",
    "a": "cf9c33", "b": "3a74d6", "c": "62bfe8", "n": "2f9457", "l": "8fe08a", "p": "e583b3", "v": "7746b8", "m": "a83a94",
    "t": "7b5232", "u": "dccda4", "x": "6e1a28", "i": "d2effb", "z": "d3bd84"}.items()}

# Each trophy by the name of the advancement it is for: its group, what its plate says, its picture.
TROPHIES = {
    # ---- Hollows ----
    "fishbone_d": ("hollow", "", """
.uu...........
uuuu..u..u..u.
ukuu.uu.uu.uu.
uuuuuuuuuuuuuu
uuuu.uu.uu.uu.
.uu...u..u..u."""),
    "shrieker": ("hollow", "", """|
k.....k
kk...dk
kdk.ddd
kddkddd
kdddddr
.kdkddd
..k.kdd
.....kd
......k"""),
    "grand_fisher": ("hollow", "", """
...tttt.......
..tt..tt......
.tt.....t.....
.t.......s....
tt.......s....
t.......yyy...
t......yyiyy..
t......yiiiy..
t......yyiyy..
t.......yyy...
tt............
tt............
ttt...........
tttt.........."""),
    "menos_grande": ("hollow", "", """|
....www
..wwwww
.wwwwww
.wwwwww
.wkkwww
.wkkkwg
.wwkkwg
.wwwwwg
..wwwww
..wrwrw
...wkwk
....www
.....ww
......w"""),
    "runuganga": ("hollow", "", """
......cc......
.....cccc.....
.....cicc.....
.....cccc.....
......cc......
....zzzz......
...zzzzzzz....
..zzaazzzzz...
..zzkkzzkkzz..
.zzzkkzzkkzzz.
.zzazzzzzzazz.
zzzzzaaaazzzzz
zzazzzzzzzzazz
zzzzzzzzzzzzzz"""),
    "vasto_lorde_fallen": ("hollow", "", """|
k......
kk.....
kkk....
.kkk.ww
..kkwww
...wwww
...wwww
...wkkw
...wkkw
...wwww
....www
....wkw
.....ww
......w"""),
    "kushanada": ("hollow", "", """|
....ddd
...ddd.
...dd..
...dd..
.dddddd
.dggggg
.dggggo
.dgggoo
.dgggoo
.dggggo
.dggggo
.dggggg
.dggggg
.dddddd"""),
    # ---- Las Noches ----
    "yammy": ("las_noches", "0", """
..rr.rr.rr.rr.
.rrrrrrrrrrrrr
.rxrrxrrxrrxrr
.rxrrxrrxrrxrr
.rrrrrrrrrrrrr
.rxxxxxxxrrrr.
.rrrrrrrrxrrr.
.rrrrrrrrrrrr.
..rrrrrrrrrr..
...rrrrrrrr...
...rrrrrrrr...
...dddddddd...
...daddaddd...
...dddddddd..."""),
    "aaroniero": ("las_noches", "9", """|
..mmmmm
.mmmmmm
mmwmwmw
mwwwwww
mkwkwkw
mkkkkkk
mkkrrrr
mkrrrrr
mkwkwkw
mwwwwww
.mwmwmw
.mmmmmm
..mmmmm"""),
    "szayelaporro": ("las_noches", "8", """|
....ggg
.....si
.....si
.....si
.....si
....sii
...sipp
...sppp
..sppwp
..spppp
.sppppp
.spwppp
.sppppp
..sssss"""),
    "zommari": ("las_noches", "7", """|
....vvv
..vvvww
.vvwwvv
vvwwvvk
vwwwvkk
vvwwvvk
.vvwwvv
..vvvww
....vvv"""),
    "grimmjow": ("las_noches", "6", """
b...b...b.....
bc..bc..bc....
.bc..bc..bc...
.bcc.bcc.bcc..
..bcc.bcc.bcc.
..bcc.bcc.bcc.
..bccbbccbbcc.
..bbbbbbbbbbb.
..wwwwwwwwwww.
...wwwwwwwww..
...wwwwwwwww..
....wwwwwww...
....ddddddd...
....ddddddd..."""),
    "nnoitra": ("las_noches", "5", """|
.yy....
yy.....
yy....t
yyy...t
yyyy..t
.yyyyyt
...yyyt
......t
......t
......t
......t
......t
......t
......t"""),
    "ulquiorra": ("las_noches", "4", """|
....nnn
..nnlll
.nnllnn
.nlln..
nnln...
nlln...
nlln...
nnln...
.nlln..
.nnllnn
..nnlll
....nnn"""),
    "harribel": ("las_noches", "3", """
.......gg.....
......ggg.....
.....gggg.....
....ggggg.....
...gggggg.....
...ggggggg....
..gggggggg....
..gggggggg....
.ggggggggg....
ccggccccggccc.
cccccccccccccc
bccccbbccccbbc
bbccbbbbccbbbb
bbbbbbbbbbbbbb"""),
    "baraggan": ("las_noches", "2", """|
.aaaaaa
.aaaaaa
..iiiii
..ivvvv
..ivvvv
...ivvv
....ivv
.....iv
....iiv
...iiiv
..iiivv
..ivvvv
.aaaaaa
.aaaaaa"""),
    "starrk": ("las_noches", "1", """|
b......
bb.....
bcb....
bccb...
bbbbbbb
bbbbbbb
bbiibbb
bbikbbb
.bbbbcc
.bbccii
..bciii
..bciik
...ciik
....iii"""),
    "dordoni": ("las_noches", "103", """
.cccccccccccc.
cciiiicciiiccc
.cccccccccccc.
...ciiicccc...
..ccccciicc...
...cccccccc...
.....ciiccc...
....cccccc....
.....cicc.....
......cccc....
.....ccic.....
......cc......
......ccc.....
.......c......"""),
    "cirucci": ("las_noches", "105", """|
.....aa
.a.aaaa
..aammm
.aammmm
.ammmaa
aammaaw
aammaww
aammaww
aammaaw
.ammmaa
.aammmm
..aammm
.a.aaaa
.....aa"""),
    "gantenbainne": ("las_noches", "107", """|
...s..s
..ss.ss
.aaaaaa
aaaaaaa
aa..aa.
a....a.
a....a.
aa..aa.
aaaaaaa
.aaaaaa
...aaaa
..aaaaa
..aaaaa"""),
    "luppi": ("las_noches", "6", """|
....vvv
...vvvv
...vvvv
...vkvv
...vkvv
...vvvv
.v.vvpp
vv.vvvv
v..vvvv
vvvvvvv
.vvv.vv
...vvv.
vv.vv.v
.vvv..v"""),
    "wonderweiss": ("las_noches", "", """|
....ddd
...dd..
...dddd
..ddddd
..diiii
..diioo
..diooy
..dioyy
..dioyy
..diooy
..diiii
..ddddd
...dddd"""),
    "grimmjow_raid": ("las_noches", "", """|
t......
tt.....
uut....
uuttt..
uu.uutt
uu.uuuu
.u.uuuu
...uuuu
....uuu
....uuu
.....uu
.....uu
......u"""),
    "baraggan_fraccion": ("las_noches", "", """|
.....xx
...xxxx
.xxxxaa
xxxxxaa
xaaxxxx
xaaxxxx
xxxxxxx
xxxxxxx
xaaxxxx
xaaxxxx
xxxxxaa
.xxxxaa
...xxxx
.....xx"""),
    "exequias": ("las_noches", "", """
.tt...........
.tkkkkkkkkkk..
.tkkkkkkkkkkk.
.tkkkwwwwkkkk.
.tkkwwwwwwkkk.
.tkkwkwwkwkkk.
.tkkwwwwwwkk..
.tkkkwkkwkkk..
.tkkkkkkkkkkk.
.tkkkkkkkkkkkk
.tt..kkk..kkk.
.tt...........
.tt...........
tttt.........."""),
    # ---- Quincy ----
    "bazz_b": ("quincy", "H", """
......r.......
......rr......
.....rrr..r...
..r..rorr.rr..
..rr.roorrrr..
.rrrrroorrorr.
.rrorooooroor.
rrooooyyoooorr
rrooyyyyyyoorr
rrooyywwyyoorr
.rooywwwwyoor.
.rrooywwyoorr.
..rrooyyoorr..
....rroorr...."""),
    "bambietta": ("quincy", "E", """
.........y.y..
........y.o.y.
.......tt.y...
......tt..y.y.
....dddd......
..dddddddd....
.ddwwdddddd...
.dwwddddddd...
dddddddddddd..
dddddddddddd..
dddddddddddd..
.dddddddddd...
..dddddddd....
....dddd......"""),
    "as_nodt": ("quincy", "F", """|
......k
.....kk
.....kw
..k..kw
..k.kkw
..kkkkw
k.kwkkw
kkkwkkw
kkkwkkw
kkwwkkw
.kkwkkw
..kkkkw
...kkkw
....kkk"""),
    "mask_de_masculine": ("quincy", "S", """|
......y
......y
.....yy
.....yy
yyyyyyy
.yyyyyy
..yyryy
...yryy
...yyyy
..yyyyy
..yyyy.
.yyyy..
.yy...."""),
    "candice": ("quincy", "T", """
......yyyyyy..
.....yyyyyy...
.....yyyyy....
....yyyyyy....
....yyyyy.....
...yyyyyyyyy..
...yyyyyyyy...
.......yyyy...
......yyyy....
......yyy.....
.....yyy......
.....yy.......
....yy........
....y........."""),
    "askin": ("quincy", "D", """|
......v
......v
.....vv
.....vm
....vmm
...vmmm
..vmmmm
..vmmmm
.vmkkmm
.vmkkmm
.vmmmmk
..vmmmm
..vvmkm
....vvv"""),
    "gremmy": ("quincy", "V", """
..........o..o
.........oo.oo
........oyooo.
.......oyyoo..
...tttoyyooo.o
..ttttttyooooo
.tttdtttoooo..
ttttttttyoo...
ttdtttttyo....
ttttttdtt.....
ttttttttt.....
.ttdttttt.....
..tttttt......
....ttt......."""),
    "lille_barro": ("quincy", "X", """|
......k
...bbbk
..bbb.k
.bb...k
.bb...k
bb.....
kkkkk.r
kkkkk.r
bb.....
.bb...k
.bb...k
..bbb.k
...bbbk
......k"""),
    "pernida": ("quincy", "C", """
....u..u......
...uu.uu.u....
...uu.uu.uu...
...uu.uu.uu...
u..uu.uu.uu...
uu.uuuuu.uu...
uu.uuuuuuuu...
.uuuuuuuuuu...
.uuuuuuuuuu...
..uuuuuuuuu...
...uuuuuuu....
....uuuuuu....
....cccccc....
....cccccc...."""),
    "gerard": ("quincy", "M", """|
aaaaaaa
abbbbba
abbbbaa
abbbbaa
abbbbaa
aaaaaaa
aaaaaaa
abbbbaa
abbbbaa
.abbbaa
.aabbaa
..aabaa
...aaaa
.....aa"""),
    "haschwalth": ("quincy", "B", """|
......a
......a
.aaaaaa
..a...a
.a.a..a
.a.a..a
a...a.a
sssss.a
.sss..a
......a
......a
......a
....aaa
...aaaa"""),
    "yhwach": ("quincy", "A", """
k....k..k....k
kk..kk..kk..kk
kkk.kkk.kkkkkk
krkkkk..kkkrkk
kkkkk..kkkkkkk
kkkkkk..kkkkkk
kkrkk..kkrkkrk
kkkkkk..kkkkkk
sssss..sssssss
ssssss..ssssss"""),
    "invasion": ("quincy", "", """|
....sss
..sssbb
.ssbbbw
.sbbbbw
ssbbbww
sbbwwww
sbbwwww
ssbbbww
.sbbbbw
.ssbbbw
..sssbb
....sss"""),
    # ---- Matches ----
    "captains_twelve": ("match", "12", """|
...ww..
..wwww.
.wwwwwg
wwwwwwk
wwwwwwk
ww.wwwk
ww.wwwk
ww.wwwk
...wwwk
...wwwk
...wwwk
...wwwk
...vvvk
...wwwk"""),
    "captain_commander": ("match", "1", """
....tttt......
...tttttt.....
...tt..tt..r..
...tt..tt.rr..
.......tt.ror.
......tt.rroor
......tt.royor
......tt.ryyor
......tt..ryr.
......tt......
......tt......
......tt......
......tt......
......tt......"""),
    "royal_bouts": ("match", "0", """|
....ppp
...pppp
...ppwp
.pp.ppp
pppp.pa
ppwppaa
ppppaaa
.ppppaa
..pp.pa
.pppp.p
.ppwpp.
.ppppp.
..ppp.."""),
    "xcution_five": ("match", "", """
..vvvv..vvvv..
.vvvvvvvvvvvv.
vvwvvvvvvvvrvv
vwwwvvvvvvbvyv
vvwvvvkkvvvnvv
vvvvvvvvvvvvvv
vvvvvvvvvvvvvv
vvvv......vvvv
vvv........vvv
.v..........v."""),
    "xcution_ginjo": ("match", "", """|
..s....
...s...
....s..
.....s.
......s
.....ss
.....sk
..sssks
.sskkks
..sssks
.....sk
.....sk
.....ss
......s"""),
    "visored_seven": ("match", "7", """|
..wwwww
.wwwwww
wwwwwww
wrwwwww
wrkkwww
wrkykww
wrkkkww
wrwwwww
.rwwwww
.wwwwww
.wkwkwk
..wkwkw
...wwww"""),
    "visored_shinji": ("match", "", """
...yy....bb...
..yyyy...bb...
.yyyyyy..bb...
yyyyyyyy.bb...
...yy....bb...
...yy....bb...
...yy....bb...
...yy....bb...
...yy....bb...
...yy....bb...
...yy.bbbbbbbb
...yy..bbbbbb.
...yy...bbbb..
...yy....bb..."""),
    # ---- Deeds ----
    "arena_ten": ("match", "X", """|
..aaaaa
..aokoo
..avvvv
..avkkk
..avwkw
..avkwk
..avkkk
..avvvv
.aaaaaa
.agrgyb
.aaaaaa
..avvvv
..avvdd
..aaaaa"""),
    "arena_twenty": ("match", "XX", """|
..s.s.s
..sssss
..svvvv
..svkkk
..svwkw
..svkwk
..svkkk
..svvvv
.ssssss
.sgrgyb
.ssssss
..svvvv
..svvdd
..sssss"""),
    "arena_thirty": ("match", "XXX", """|
y..y..y
yy.y.yy
yyyyyyy
.yrykyr
.yvkkkk
.yvwwkw
.yvkwww
.yvkkkk
.yyyyyy
yygrgyb
.yyyyyy
..yvvvv
..yvvdd
.yyyyyy"""),
    # Three cups, each finer than the last: a plain one, one with a star on it, and one with a crown.
    "tournament_bronze": ("match", "", """|
aaaaaaa
a.aaaaa
a.aaaaa
a.aaaaa
.aaaaaa
..taaaa
...taaa
....taa
.....ta
......a
......a
.....aa
...tttt
..ttttt"""),
    "tournament_silver": ("match", "", """|
sssssss
s.ssssb
s.sssbb
s.sbbbb
.sssbbb
..gsbbs
...gbss
....gss
.....gs
......s
.....ss
......s
...dddd
..ddddd"""),
    "tournament_gold": ("match", "", """|
..y...y
..yy.yy
yyyyyyy
y.ryyrb
y.yyyyy
y.yyyyr
.yyyyrr
..ayyyr
...ayyy
.....ay
......y
.....yy
...xxxx
..xxxxx"""),
    "bankai": ("deed", "", """|
......r
.....rk
.....rk
.....rk
.....rk
.....rk
.....rk
.....rk
..k..rk
..kkkkk
...kkkk
......w
......k
......w"""),
    "bankai_mastered": ("deed", "", """|
s......
ss.....
.ss....
.sss...
..sss..
...sss.
....sss
.....ss
.a..sss
.aasss.
..aas..
.ttaaa.
tt...a.
t......"""),
    "captain": ("deed", "", """|
......a
.....aa
....aak
...aakk
..aakkw
.aakkww
aakkwww
aakkwww
.aakkww
..aakkw
...aakk
....aak
.....aa
......a"""),
    "great_kido_all": ("deed", "", """|
....ccc
..ccbbb
.cbbbii
.cbbiii
cbbiiww
cbbiwww
cbbiwww
cbbiiww
.cbbiii
.cbbbii
..ccbbb
....ccc
.aa.aaa
..aaaaa"""),
    "vollstandig": ("deed", "", """|
i....yy
ii..yy.
cii..yy
cii....
ccii..i
.ciii.i
.cciiii
..ciiii
..cciii
...ccii
....cci
.....ci
......c
......c"""),
    "schrift_mastered": ("deed", "", """|
aaaaaaa
arrrrrr
aaaaaaa
aaaaaaa
.aabbaa
.aabbaa
..aaaaa
...aaaa
.....aa
......a
......a
.....aa
...aaaa
..aaaaa"""),
    "complete_fullbring": ("deed", "", """|
.....aa
.....a.
.....aa
...aaaa
..aaiii
.aaiiik
.aiiiik
aaiiiik
aaiiiik
.aiiiii
.aaiiii
..aaiii
...aaaa"""),
    "visored": ("deed", "", """
..wwwww.kkkk..
.wwwwww.kkkkk.
wwwwwww..kkkkk
wwwwwwww.kkkkk
wwkkkwww.krrrk
wwkykww..kryrk
wwkkkww.kkrrrk
wwwwwww.kkkkkk
.wwwwwww.kkkk.
.wwwwwww.kkkk.
.wkwkww.wkwkw.
..wkwkw.kwkw..
...wwww.kkk...
....www.kk...."""),
    "full_hollow_won": ("deed", "", """|
w......
ww.....
.ww..ww
.wwwwww
..wwrww
..wwrww
..wwrww
..wkrkw
..wkykw
..wwkww
..wwwww
...wkwk
...wwww
....www"""),
    "vasto_lorde": ("deed", "", """|
.k.....
kk.....
kk....k
kkk..kk
.kkkkkk
..kkkkk
..koyyk
..kkyyk
..kkkkk
..kwkwk
...kwkw
...kkkk
....kkk"""),
    "crown": ("deed", "", """|
a.....a
aa...aa
aya..aa
aaa.aaa
aaaaaaa
aaaaaaa
arraabb
arraabb
aaaaaaa
xxxxxxx
aaaaaaa"""),
    "espada": ("deed", "", """|
..ww...
.wwwwww
.wwwwww
.wrrrrr
.wrrrrr
.wrrrrr
.wrrrrr
wwrrrrr
wwwwwww
wwrrrrr
wwwwwww
.ww....
.ww....
.ww...."""),
    "segunda_etapa": ("deed", "", """|
k......
kk.....
kkk...n
kdkk.nn
kddkknl
kdddknl
.kddknl
.kkddkn
..kkdkn
...kkkn
....kkn
.....kn
......n
......n"""),
    "karakura_stories": ("deed", "", """|
......r
.....rr
....rrr
...rrrr
..rrrrr
.rrrrrr
..uuuuu
..uyyuu
..uyyuu
..uuuuu
..uuutt
..uuutt
..uuutt"""),
    "regarded": ("deed", "", """|
......i
.....ii
....iic
...iicc
...iccw
...iccw
...iccw
...iccw
...iccw
...iccb
...icbb
....cbb
.....bb
......b"""),
    "mission_master": ("deed", "", """
.....gssg.....
.tttggggggttt.
.tuuuuuuuuuut.
.tuuunuuuuuut.
.tunnuuddddut.
.tuuuuuuuuuut.
.tuuunuuuuuut.
.tunnuuddddut.
.tuuuuuuuuuut.
.tuuunuuuuuut.
.tunnuuddddut.
.tuuuuuuuuuut.
.tttttttttttt."""),
    "pet_best": ("deed", "", """|
..rrr..
.rprrrr
rpprrrr
rprrrrr
rrrrrww
rrrrwww
.rrrwww
.rwwrrw
..wwrrw
..rwwww
...rrww
....rrw
.....rr
......r"""),
    "pet_all": ("deed", "", """
......c.......
.....ccc......
.w...ckc...k..
www..ccc..kkk.
wkw.......kyk.
www..r.r..kkk.
.....rrr......
.u....r....t..
uuu.......ttt.
uku..rrr..tkt.
uuu..ryr..ttt.
.....rrr......
.aaaaaaaaaaaa.
..aaaaaaaaaa.."""),
    "cook_all": ("deed", "", """
....wwwwww....
..wwwwwwwwww..
.wwwwswwswwww.
.wwwwswwswwww.
.wwwwswwswwww.
..wwwswwswww..
...wwwwwwww...
...wwswwsww...
...wwswwsww...
...rrrrrrrr...
...rryrryrr...
...wwwwwwww..."""),
    "festival_champion": ("deed", "", """
.ww........ww.
.wrw......wrw.
.wrrw....wrrw.
.wwwwwwwwwwww.
.wwwwwrrwwwww.
.wrrwwrrwwrrw.
.wkkkwwwwkkkw.
.wwwkwwwwkwww.
.rwwwwwwwwwwr.
.rrwwwwwwwwrr.
..wwwwkkwwww..
...wwwkkwww...
....wwwwww....
.....wwww....."""),
    "race_gold_all": ("deed", "", """
....yyyyyy....
..yyyyyyyyyy..
.yyyaaaaaayyy.
.yya....ccayy.
yyya...cc.ayyy
yya...cc...ayy
yya..cccc..ayy
yya....cc..ayy
yya...cc...ayy
yyya.cc...ayyy
.yya.c....ayy.
.yyyaaaaaayyy.
..yyyyyyyyyy..
....yyyyyy...."""),
    "garden_all": ("deed", "", """
....cccccc....
..ccbbbbbbcc..
.cbbbbwwbbbbc.
.cbbbrrwwbbbc.
cbbbbrrrwwbbbc
cbbbbwwwrrbbbc
cbbbbbwwrrbbbc
cbbpbbwwwwbbbc
cbppybbwwrbbbc
cbbpbbbrwwbbbc
.cbnbbbwbwbbc.
.cbnnbwwbwwbc.
..ccnbbbbbcc..
....cccccc...."""),
    "hunt_all": ("deed", "", """
......yy......
..w.yyaayy.w..
.w..aayyaa..w.
....yrccyl....
..tttttttttt..
.toooooooooot.
.tottttttttot.
.ttttttttttt..
aaaaaayyaaaaaa
.tottykkytttt.
.tottykkyttot.
.totttyytttot.
.toooooooooot.
..tttttttttt.."""),
    "ride_best": ("deed", "", """
..rr......rr..
.rrrr.rr.rrrr.
.rrrrrxxrrrrr.
..rr.rrrr.rr..
.tt.r.rr.r.tt.
.tottttttttot.
..toooooooot..
..okkoooookk..
..ookoooooko..
..oooppppooo..
.w.ppkppkpp.w.
.wwppkppkppww.
..woppppppow..
...otttttto..."""),
    "ride_all": ("deed", "", """
......bb......
..bbbbccbbbb..
.bbccbccbccbb.
bb...bbbb...bb
......bb......
......b.......
..tt..........
.tootttt..zz..
tookooooo.zkz.
wtoooooot.zz..
..t.t.t.t.zzz.
....zz.....zz.
.zzzzzzzzzzzz.
..zz..zzzz...."""),
    "fish_all": ("deed", "", """
...y..y..y....
...yy.y.yy....
...yyyyyyy....
....bbbbb.....
..bbcccccbb..b
.bccccccccbbcb
.bckccccbcccb.
bcccccccbcccb.
bwwwccccbccbcb
.bwwwwwccbb.cb
..bbwwwwbb...b
....bbbb......
.cc..cc..cc..c
cc.cc..cc..cc."""),
    "hide_stars": ("deed", "", """
......yy......
.....yyyy.....
..yyyyyyyyyy..
...yyyyyyyy...
....yyyyyy....
...nyynnyyn...
..nnnlnnnnnn..
.nlnnnnnnnlnn.
nnnkkknnkkknnn
nnnkwknnkwknln
nlnkkknnkkknnn
nnnnnnlnnnnnnn
.nnlnnnnnnlnn.
..nnnnnnnnnn.."""),
    "squad_stars": ("deed", "", """
.y............
yyy...........
.y............
.tyyyyyyyyyyyy
.trrrrryrrrrry
.trrrryyyrrry.
.tryyyyyyyyry.
.trryyyyyyry..
.trryyryyyry..
.trryrrryyrry.
.trrrrrrrrrrry
.tyyyyyyyyyyyy
.t............
.t............"""),
    # The owl, asleep at last.
    "story_owl": ("deed", "", """
.vv........vv.
.vvv......vvv.
.vvvvvvvvvvvv.
vvuuuuvvuuuuvv
vuuuuuuuuuuuuv
vukuukuukuukuv
vuukkuuyukkuuv
vuuuuuyyuuuuuv
vvuuuvyyvuuuvv
vvvvvvvvvvvvvv
.vvlvvlvvlvvv.
.vvvvvvvvvvvv.
..vvvvvvvvvv..
...yy....yy..."""),
}

# Each group's stand: its stone or wood, its rim, its plate and what is cut into that.
STANDS = {
    "hollow": (tones("2c2a30", "38353b", "444047", "504c53", "5e5960"), "dccda4", "cfc09a", "2a2024"),
    "las_noches": (tones("b9bfcd", "ccd2dd", "dde1e9", "e9ecf2", "f5f7fa"), "26262d", "2a2a33", "f0f2f7"),
    "quincy": (tones("8b9cb8", "a3b3cb", "bccadc", "d3deeb", "e8eff7"), "3a6cc8", "2450a8", "f2f6fc"),
    "match": (tones("2f2014", "3f2b1b", "503824", "63472f", "78583b"), "a32020", "cf9c33", "2f2014"),
    "deed": (tones("241a2c", "31243c", "3e2f4b", "4b3a5a", "5b486b"), "dba93e", "f0dc9c", "4a2f10"),
}
GLYPHS = {
    "0": "xxx x.x x.x x.x xxx", "1": ".x. xx. .x. .x. xxx", "2": "xxx ..x xxx x.. xxx", "3": "xxx ..x xxx ..x xxx",
    "4": "x.x x.x xxx ..x ..x", "5": "xxx x.. xxx ..x xxx", "6": "xxx x.. xxx x.x xxx", "7": "xxx ..x ..x .x. .x.",
    "8": "xxx x.x xxx x.x xxx", "9": "xxx x.x xxx ..x xxx", "A": ".x. x.x xxx x.x x.x", "B": "xx. x.x xx. x.x xx.",
    "C": "xxx x.. x.. x.. xxx", "D": "xx. x.x x.x x.x xx.", "E": "xxx x.. xx. x.. xxx", "F": "xxx x.. xx. x.. x..",
    "H": "x.x x.x xxx x.x x.x", "M": "x.x xxx xxx x.x x.x", "S": "xxx x.. xxx ..x xxx", "T": "xxx .x. .x. .x. .x.",
    "V": "x.x x.x x.x x.x .x.", "X": "x.x x.x .x. x.x x.x",
}
PLATE_WIDE, PLATE_HIGH, PLATE_Y = 14, 7, 16
# How large a pixel of the picture is on the block, and how far from the middle each layer of it comes to both sides.
PIXEL, LAYERS = 0.75, (0.55, 1.0, 1.4)


def picture(name):
    """The rows of a trophy's picture, always 14 by 14, with a rod under one that is lower."""
    lines = TROPHIES[name][2].split("\n")
    half, lines = lines[0] == "|", lines[1:]
    if half:
        lines = [line + line[::-1] for line in lines]
    assert len(lines) <= SIZE and all(len(line) == SIZE for line in lines), "%s: %s" % (name, [len(line) for line in lines])
    short = SIZE - len(lines)
    if short < 2:
        return ["." * SIZE] * short + lines
    # The rod goes up to the lowest pixel over it.
    rows = lines + ["." * SIZE] * short
    for y in range(SIZE - 1, -1, -1):
        if rows[y][6] != "." or rows[y][7] != ".":
            break
        rows[y] = rows[y][:6] + "gg" + rows[y][8:]
    return rows


def eroded(cells):
    """The cells whose four neighbours are in it too."""
    return {(x, y) for x, y in cells if {(x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)} <= cells}


def sheet(name):
    """A trophy's picture, lit from the top left, and under it the plate with its number or letter."""
    group, says, _ = TROPHIES[name]
    rows, c = picture(name), Canvas(SHEET, SHEET)

    def at(x, y):
        return rows[y][x] if 0 <= x < SIZE and 0 <= y < SIZE else "."

    for y in range(SIZE):
        for x in range(SIZE):
            own = at(x, y)
            if own == ".":
                continue
            light = 0.10 * (0.5 - y / SIZE)
            for near, by in ((at(x, y - 1), 0.20), (at(x - 1, y), 0.10), (at(x, y + 1), -0.20), (at(x + 1, y), -0.10)):
                light += by if near == "." else by * 0.55 if near != own else 0
            c.put(x, y, mix(COLOURS[own], WHITE if light > 0 else BLACK, abs(light)))
    _, _, plate, cut = STANDS[group]
    plate, cut = tones(plate)[0], tones(cut)[0]
    for y in range(PLATE_HIGH):
        for x in range(PLATE_WIDE):
            edge = 0.22 if y == 0 or x == 0 else -0.22 if y == PLATE_HIGH - 1 or x == PLATE_WIDE - 1 else 0
            c.put(x, PLATE_Y + y, mix(plate, WHITE if edge > 0 else BLACK, abs(edge)))
    if says:
        left = (PLATE_WIDE - 4 * len(says) + 2) // 2
        for index, letter in enumerate(says):
            for y, row in enumerate(GLYPHS[letter].split()):
                for x, dot in enumerate(row):
                    if dot == "x":
                        c.put(left + 4 * index + x, PLATE_Y + 1 + y, cut)
    else:
        for x, y in ((6, 2), (7, 2), (5, 3), (6, 3), (7, 3), (8, 3), (6, 4), (7, 4), (2, 3), (3, 3), (10, 3), (11, 3)):
            c.put(x, PLATE_Y + y, cut)
    return c


def stand(group):
    """A stand's sheet: its body's stone or wood over the whole of it, and its rim along the last four rows."""
    row, rim, _, _ = STANDS[group]
    rim, c = tones(rim)[0], Canvas(SHEET, SHEET)
    for y in range(SHEET):
        for x in range(SHEET):
            if y >= SHEET - 4:
                c.put(x, y, mix(rim, WHITE if y % 2 == 0 else BLACK, 0.14))
            else:
                # The match's stand is of wood, its grain lying down.
                light = grain(x // 4 * 4 if group == "match" else x, y, 71, SHEET, SHEET)
                c.put(x, y, pick(row, 0.25 + 0.6 * light))
    return c


TEXTURES = {"block/trophy/%s.png" % name: (lambda name=name: sheet(name)) for name in TROPHIES}
TEXTURES.update({"block/trophy/stand_%s.png" % group: (lambda group=group: stand(group)) for group in STANDS})


# ---- The models ----

def number(value):
    value = round(value, 4)
    return int(value) if value == int(value) else value


def box(start, end, faces, texture):
    """An element; each face with its corner of the sheet in pixels."""
    return {"from": [number(v) for v in start], "to": [number(v) for v in end], "faces": {
        side: {"uv": [number(v * 16 / SHEET) for v in uv], "texture": texture} for side, uv in faces.items()}}


def block(start, end, texture, high=None):
    """A box of the stand's: twice as many pixels as it is large, off the sheet's top or, for a rim, off its last rows."""
    wide, tall, deep = ((b - a) * 2 for a, b in zip(start, end))
    v = SHEET - 4 if high else 0
    sides = {side: (0, v, across, v + tall) for side, across in (("north", wide), ("south", wide), ("east", deep), ("west", deep))}
    top = (0, SHEET - 4, wide, SHEET - 3) if high else (0, 0, wide, deep)
    return box(start, end, {**sides, "up": top, "down": top}, texture)


def rectangles(cells):
    """These cells in as few upright and lying boxes as going row by row finds: (x0, y0, x1, y1), ends exclusive."""
    left, found = set(cells), []
    while left:
        x0, y0 = min(left, key=lambda cell: (cell[1], cell[0]))
        x1 = x0
        while (x1, y0) in left:
            x1 += 1
        y1 = y0 + 1
        while all((x, y1) in left for x in range(x0, x1)):
            y1 += 1
        found.append((x0, y0, x1, y1))
        left -= {(x, y) for x in range(x0, x1) for y in range(y0, y1)}
    return found


def emblem(name):
    """The picture's boxes, a layer over a layer, its front to the north."""
    cells = {(x, y) for y, row in enumerate(picture(name)) for x, letter in enumerate(row) if letter != "."}
    east, elements = 8 + SIZE * PIXEL / 2, []
    for half in LAYERS:
        for x0, y0, x1, y1 in rectangles(cells):
            across, down = range(x0, x1), range(y0, y1)
            faces = {"north": (x0, y0, x1, y1), "south": (x1, y0, x0, y1)}
            if any((x0 - 1, y) not in cells for y in down):
                faces["east"] = (x0, y0, x0 + 1, y1)
            if any((x1, y) not in cells for y in down):
                faces["west"] = (x1 - 1, y0, x1, y1)
            if any((x, y0 - 1) not in cells for x in across):
                faces["up"] = (x1, y0, x0, y0 + 1)
            if any((x, y1) not in cells for x in across):
                faces["down"] = (x1, y1 - 1, x0, y1)
            elements.append(box((east - x1 * PIXEL, 16 - y1 * PIXEL, 8 - half), (east - x0 * PIXEL, 16 - y0 * PIXEL, 8 + half),
                                faces, "#picture"))
        cells = eroded(cells)
    return elements


def model(name):
    plate = box((4.5, 1.25, 3.75), (11.5, 4.75, 4), {
        "north": (0, PLATE_Y, PLATE_WIDE, PLATE_Y + PLATE_HIGH), "up": (0, PLATE_Y, PLATE_WIDE, PLATE_Y + 1),
        "down": (0, PLATE_Y + 6, PLATE_WIDE, PLATE_Y + 7), "east": (0, PLATE_Y, 1, PLATE_Y + 7),
        "west": (13, PLATE_Y, 14, PLATE_Y + 7)}, "#picture")
    elements = [block((3, 0, 3), (13, 1, 13), "#stand", True), block((4, 1, 4), (12, 5, 12), "#stand"),
                block((3.5, 5, 3.5), (12.5, 5.5, 12.5), "#stand", True), plate] + emblem(name)
    head = {"parent": "bleach:block/trophy", "textures": {
        "picture": "bleach:block/trophy/" + name, "stand": "bleach:block/trophy/stand_" + TROPHIES[name][0]}}
    # A box a line.
    return "%s,\n  \"elements\": [\n    %s\n  ]\n}\n" % (json.dumps(head, indent=2)[:-2], ",\n    ".join(json.dumps(e, separators=(",", ":")) for e in elements))


def blockstate(name):
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    return json.dumps({"variants": {"facing=" + side: {"model": "bleach:block/trophy/" + name, **({"y": y} if y else {})}
                                    for side, y in turns.items()}}, indent=2) + "\n"


# Every other file made from the pictures, by its path under assets/bleach.
FILES = {}
for each in TROPHIES:
    FILES["blockstates/trophy_%s.json" % each] = lambda each=each: blockstate(each)
    FILES["models/block/trophy/%s.json" % each] = lambda each=each: model(each)
    FILES["models/item/trophy_%s.json" % each] = lambda each=each: json.dumps({"parent": "bleach:block/trophy/" + each}, indent=2) + "\n"
