"""Draws the mod's placeholder textures, so they can be rebuilt and reviewed as code.

Run from the repository root:

    python3 tools/art/make_placeholders.py          # write every texture
    python3 tools/art/make_placeholders.py --check  # fail if a committed texture differs

The check compares decoded pixels, not bytes, so a different zlib build does not trip it. When a
texture gets real art, drop it from TEXTURES below so the check stops covering it.

Uses only the standard library.
"""
import math
import struct
import sys
import zlib
from pathlib import Path

ASSETS = Path("src/main/resources/assets/bleach/textures")

CLEAR = (0, 0, 0, 0)


def rgb(r, g, b):
    return (r, g, b, 255)


# The Asauchi: a plain katana, blade from bottom left to top right like vanilla swords.
EDGE = rgb(232, 236, 240)
STEEL = rgb(170, 178, 188)
SHADE = rgb(110, 116, 126)
GUARD = rgb(200, 160, 60)
WRAP = rgb(40, 36, 60)
DIAMOND = rgb(220, 220, 220)

# The Shihakusho: black kosode and hakama over a white juban, white tabi in straw waraji.
BLACK = rgb(26, 26, 26)
FOLD = rgb(52, 52, 56)
WHITE = rgb(240, 240, 236)
KIRINJI_SKIN, KIRINJI_HAIR, KIRINJI_SHINE = rgb(214, 168, 128), rgb(26, 26, 36), rgb(72, 80, 112)
HIKIFUNE_SKIN, HIKIFUNE_CHEEK = rgb(246, 208, 184), rgb(240, 160, 150)
HIKIFUNE_HAIR, HIKIFUNE_SHINE = rgb(206, 104, 156), rgb(232, 146, 190)
APRON, APRON_FOLD = rgb(250, 246, 238), rgb(222, 210, 200)
NIMAIYA_SKIN, NIMAIYA_HAIR, NIMAIYA_LENS = rgb(196, 146, 106), rgb(30, 26, 28), rgb(58, 40, 86)
PUFFER, PUFFER_LIT, PUFFER_SEAM = rgb(92, 58, 150), rgb(128, 92, 190), rgb(58, 34, 102)
FUR, FUR_SHADE = rgb(236, 228, 214), rgb(202, 190, 172)
# Xcution: skin, hair and its light, then what each wears.
GINJO_SKIN, GINJO_HAIR, GINJO_SHINE = rgb(222, 180, 148), rgb(24, 24, 30), rgb(62, 64, 80)
GINJO_COAT, GINJO_COAT_LIT, GINJO_SHIRT, GINJO_STUBBLE = rgb(44, 42, 50), rgb(66, 64, 74), rgb(104, 34, 40), rgb(170, 138, 116)
TSUKISHIMA_SKIN, TSUKISHIMA_HAIR, TSUKISHIMA_SHINE = rgb(236, 206, 184), rgb(36, 30, 34), rgb(74, 64, 74)
TSUKISHIMA_SHIRT, TSUKISHIMA_WEAVE, BOOK_COVER = rgb(112, 74, 52), rgb(140, 98, 70), rgb(40, 74, 62)
PAGE, PAGE_FOLD, PAGE_PRINT = rgb(240, 232, 212), rgb(170, 160, 146), rgb(120, 112, 104)
GIRIKO_SKIN, GIRIKO_HAIR, GIRIKO_SHINE = rgb(226, 190, 162), rgb(64, 54, 50), rgb(110, 96, 88)
BAR_VEST, BAR_VEST_LIT = rgb(34, 34, 42), rgb(58, 58, 70)
RIRUKA_SKIN, RIRUKA_HAIR, RIRUKA_SHINE = rgb(244, 214, 196), rgb(150, 34, 74), rgb(202, 72, 116)
RIRUKA_PINK, RIRUKA_BLACK, RIRUKA_EYE = rgb(238, 150, 184), rgb(38, 32, 40), rgb(170, 40, 90)
JACKIE_SKIN, JACKIE_HAIR, JACKIE_CAP, JACKIE_CAP_RIB = rgb(118, 78, 56), rgb(22, 18, 20), rgb(96, 100, 110), rgb(70, 74, 84)
JACKIE_JACKET, JACKIE_JACKET_LIT, JACKIE_BOOT, JACKIE_MUD = rgb(58, 62, 48), rgb(82, 88, 68), rgb(66, 46, 34), rgb(104, 78, 52)
YUKIO_SKIN, YUKIO_HAIR, YUKIO_SHINE, YUKIO_EYE = rgb(246, 222, 204), rgb(226, 196, 112), rgb(250, 230, 164), rgb(70, 140, 96)
YUKIO_COAT, YUKIO_COAT_LIT, YUKIO_BUTTON = rgb(40, 46, 70), rgb(62, 70, 100), rgb(206, 176, 84)
CONSOLE, CONSOLE_SCREEN = rgb(52, 54, 60), rgb(110, 236, 196)
MOE_SKIN, MOE_HAIR, MOE_SHINE = rgb(228, 188, 156), rgb(34, 26, 28), rgb(84, 66, 66)
MOE_JACKET, MOE_JACKET_LIT, MOE_SHIRT, BRASS, BRASS_LIT = rgb(36, 38, 48), rgb(60, 64, 78), rgb(206, 62, 44), rgb(196, 152, 58), rgb(244, 212, 116)
# The Visored, the same.
SHINJI_SKIN, SHINJI_HAIR, SHINJI_SHINE, SHINJI_EYE = rgb(242, 214, 190), rgb(232, 202, 116), rgb(252, 234, 168), rgb(120, 96, 64)
SHINJI_CAP, SHINJI_CAP_LIT, SHINJI_TIE, SHINJI_TONGUE = rgb(74, 72, 80), rgb(104, 102, 112), rgb(44, 48, 72), rgb(176, 96, 88)
SHINJI_COAT, SHINJI_COAT_LIT = rgb(108, 84, 62), rgb(136, 110, 84)
HIYORI_SKIN, HIYORI_HAIR, HIYORI_SHINE, HIYORI_EYE = rgb(244, 208, 178), rgb(230, 190, 92), rgb(196, 148, 58), rgb(140, 96, 48)
HIYORI_FRECKLE, HIYORI_SANDAL = rgb(212, 154, 120), rgb(240, 206, 70)
TRACK_RED, TRACK_RED_DARK, TRACK_GREEN, TRACK_GREEN_DARK = rgb(196, 42, 48), rgb(146, 28, 38), rgb(48, 122, 78), rgb(34, 90, 58)
LOVE_SKIN, LOVE_HAIR, LOVE_SHINE, LOVE_GLASS = rgb(196, 148, 112), rgb(26, 24, 28), rgb(66, 62, 70), rgb(150, 160, 176)
LOVE_LENS, LOVE_COMIC, LISA_COMIC = rgb(78, 88, 112), rgb(206, 74, 52), rgb(214, 104, 152)
ROSE_SKIN, ROSE_HAIR, ROSE_SHINE, ROSE_SHADE = rgb(246, 222, 204), rgb(222, 186, 110), rgb(248, 224, 158), rgb(196, 160, 150)
ROSE_EYE, ROSE_COAT, ROSE_COAT_LIT = rgb(130, 96, 160), rgb(92, 38, 58), rgb(126, 60, 82)
LISA_SKIN, LISA_HAIR, LISA_SHINE, LISA_EYE = rgb(240, 208, 186), rgb(28, 26, 36), rgb(70, 72, 100), rgb(60, 150, 140)
GLASSES_RED, SAILOR, SAILOR_DARK = rgb(204, 48, 56), rgb(52, 60, 92), rgb(34, 38, 62)
KENSEI_SKIN, KENSEI_HAIR, KENSEI_SHINE, KENSEI_SHADE = rgb(222, 178, 144), rgb(206, 210, 218), rgb(240, 242, 248), rgb(140, 138, 146)
KENSEI_EYE, KENSEI_VEST, KENSEI_GLOVE = rgb(138, 90, 48), rgb(72, 50, 98), rgb(222, 126, 48)
CARGO, CARGO_FOLD = rgb(88, 98, 62), rgb(68, 76, 46)
MASHIRO_SKIN, MASHIRO_HAIR, MASHIRO_SHINE, MASHIRO_EYE = rgb(248, 220, 200), rgb(122, 200, 92), rgb(176, 234, 140), rgb(120, 86, 40)
MASHIRO_ORANGE, MASHIRO_ORANGE_DARK, MASHIRO_LENS = rgb(238, 134, 44), rgb(200, 100, 28), rgb(120, 210, 220)
TESSAI_SKIN, TESSAI_HAIR, TESSAI_SHINE = rgb(206, 156, 118), rgb(44, 30, 26), rgb(92, 64, 50)
TESSAI_SHIRT, TESSAI_SHIRT_FOLD = rgb(238, 238, 234), rgb(206, 208, 210)
TESSAI_APRON, TESSAI_APRON_LIT, TESSAI_APRON_DARK = rgb(44, 74, 140), rgb(74, 108, 178), rgb(28, 50, 102)
TESSAI_TROUSERS, TESSAI_TROUSERS_FOLD = rgb(150, 132, 102), rgb(120, 104, 78)
COFFIN_BLACK, COFFIN_DEEP, COFFIN_SHEEN = rgb(16, 11, 26), rgb(8, 5, 14), rgb(34, 24, 54)
COFFIN_LINE, COFFIN_GLINT = rgb(70, 40, 122), rgb(158, 104, 236)
CLOTH_PALE, CLOTH_SHADE, CLOTH_MARK = rgb(236, 230, 212), rgb(186, 176, 150), rgb(96, 74, 60)
SEAL_STONE, SEAL_DARK, SEAL_LIT, SEAL_GOLD = rgb(96, 92, 98), rgb(56, 53, 60), rgb(140, 136, 142), rgb(212, 172, 84)
DRAGON_GOLD, DRAGON_DEEP, DRAGON_PALE, DRAGON_DARK = rgb(240, 208, 116), rgb(190, 142, 58), rgb(255, 246, 208), rgb(72, 46, 20)
BLADE_RED, BLADE_ORANGE, BLADE_YELLOW, BLADE_WHITE = rgb(206, 48, 18), rgb(255, 122, 26), rgb(255, 204, 78), rgb(255, 250, 224)
PILLAR_IRON, PILLAR_LIT, PILLAR_DARK, PILLAR_SEAM = rgb(74, 78, 90), rgb(118, 124, 138), rgb(48, 51, 60), rgb(26, 27, 33)
HACHI_SKIN, HACHI_HAIR, HACHI_SHINE = rgb(236, 196, 166), rgb(228, 138, 164), rgb(248, 182, 200)
HACHI_COAT, HACHI_COAT_LIT = rgb(58, 104, 72), rgb(84, 136, 98)
DENIM, DENIM_FOLD, SHOE = rgb(58, 70, 98), rgb(44, 54, 78), rgb(34, 30, 32)
SENJUMARU_SKIN, SENJUMARU_LIP = rgb(244, 222, 208), rgb(196, 62, 74)
ICHIBE_SKIN, ICHIBE_SCALP = rgb(206, 158, 120), rgb(222, 178, 142)
KING_SKIN, KING_SHADE, KING_IRIS = rgb(226, 214, 208), rgb(160, 140, 140), rgb(120, 96, 150)
BEAD, BEAD_LIT, BEAD_SHADE = rgb(186, 34, 30), rgb(236, 104, 84), rgb(122, 16, 20)
INK_ROBE, INK_FOLD = rgb(30, 30, 36), rgb(52, 52, 62)
STRAW = rgb(196, 160, 100)
STRAW_DARK = rgb(150, 118, 66)

# The Glutton's mouth: skin, lips, gums, tongue and teeth.
MAW_SKIN, MAW_SKIN_SHADE, MAW_LIP = rgb(240, 200, 176), rgb(224, 176, 152), rgb(214, 122, 122)
MAW_GUM, MAW_TONGUE, MAW_TONGUE_LIT = rgb(120, 22, 34), rgb(180, 62, 74), rgb(206, 92, 98)
MAW_TOOTH, MAW_TOOTH_SHADE = rgb(246, 242, 226), rgb(206, 198, 170)

# The emperor's cup: the shade of its gold, the star on it, and the blood in it.
CUP_SHADE, CUP_CREST, CUP_BLOOD, CUP_BLOOD_LIT = rgb(150, 108, 34), rgb(232, 240, 250), rgb(136, 10, 24), rgb(196, 32, 44)

# The Shin'o Academy's uniform: a white kosode trimmed in blue or red over a hakama of the trim's colour.
ACADEMY_WHITE = rgb(242, 242, 238)
ACADEMY_FOLD = rgb(212, 212, 206)
ACADEMY_BLUE = rgb(44, 78, 160)
ACADEMY_BLUE_FOLD = rgb(32, 58, 124)
ACADEMY_RED = rgb(170, 40, 46)
ACADEMY_RED_FOLD = rgb(128, 28, 34)

# Hollows: black hides, bone-white masks, the hole that goes right through them.
HOLLOW_BLACK = rgb(28, 26, 32)
HOLLOW_SHADE = rgb(48, 44, 56)
BONE = rgb(232, 228, 214)
BONE_SHADE = rgb(188, 182, 166)
VOID = rgb(6, 4, 10)
CRACK = rgb(90, 84, 80)
RIFT_EDGE = rgb(70, 40, 90)

# The Hexapodus: a grey-green insect with orange markings, and a lock of hair over its mask.
GREY_GREEN = rgb(104, 116, 92)
GREEN_SHADE = rgb(80, 90, 70)
ORANGE = rgb(214, 120, 40)
HAIR_BROWN = rgb(110, 70, 40)
PURPLE = rgb(130, 60, 160)

# The Serpent Hollow's scales and Fishbone D's fish-grey hide.
SCALE_DARK = rgb(40, 52, 44)
SCALE_LIGHT = rgb(70, 88, 72)
FISH_GREY = rgb(70, 78, 90)
FISH_STRIPE = rgb(50, 56, 66)

# The Menos Grande: a Gillian's black robe and long pale hands, and an Adjuchas's dark striped hide.
ROBE = rgb(20, 18, 24)
ROBE_FOLD = rgb(36, 32, 42)
HAND = rgb(200, 196, 188)
ADJ_HIDE = rgb(46, 48, 64)
ADJ_STRIPE = rgb(34, 36, 50)
ADJ_BELLY = rgb(84, 86, 104)

# The Shrieker: dark fur, wings of purple-grey membrane on bone spars, and a red tongue.
SHRIEKER_FUR = rgb(40, 34, 38)
SHRIEKER_WING = rgb(60, 48, 66)
SHRIEKER_TONGUE = rgb(150, 60, 70)

# The Denreishinki: a dark flip phone with a green screen.
DEVICE = rgb(44, 44, 52)
DEVICE_EDGE = rgb(80, 80, 92)
SCREEN = rgb(120, 200, 150)
KEY = rgb(170, 170, 180)

# Zangetsu: a guardless cleaver with a dark back, a white-wrapped hilt and a trailing cloth.
CLEAVER_EDGE = rgb(236, 240, 244)
CLEAVER = rgb(196, 202, 210)
CLEAVER_SHADE = rgb(150, 156, 166)
CLEAVER_BACK = rgb(44, 44, 50)
CLOTH = rgb(236, 232, 220)
CLOTH_SHADE = rgb(190, 184, 170)
# Zabimaru: a red-wrapped hilt and bronze guard, and fangs along the Shikai's segments.
ZABI_WRAP = rgb(150, 36, 36)
ZABI_WRAP_DARK = rgb(96, 20, 24)
BRONZE = rgb(170, 120, 60)
SENBONZAKURA_WRAP = rgb(154, 140, 190)
# His spirit's armour: plates of dark violet, their lit edges and their pale lacing, and the dull steel of his mask.
WARRIOR_CLOTH = rgb(30, 26, 38)
WARRIOR_PLATE = rgb(66, 54, 88)
WARRIOR_EDGE = rgb(98, 84, 126)
WARRIOR_LACE = rgb(214, 204, 226)
WARRIOR_MASK = rgb(136, 134, 146)
WARRIOR_MASK_DARK = rgb(88, 86, 98)
# Hyōrinmaru: a light blue hilt, a steel-blue blade once released, and the ice of his crescent and of his rime.
HYORIN_WRAP = rgb(130, 185, 220)
HYORIN_WRAP_DARK = rgb(84, 136, 178)
HYORIN_STEEL = rgb(128, 164, 200)
ICE = rgb(206, 238, 250)
# Sode no Shirayuki: a red-brown hilt and a dark guard; released, white all over, with a shade to show it by.
SHIRAYUKI_WRAP = rgb(140, 78, 62)
SHIRAYUKI_WRAP_DARK = rgb(96, 50, 42)
SHIRAYUKI_GUARD = rgb(66, 64, 72)
SNOW = rgb(252, 254, 255)
# Her spirit: her skin, her very pale hair, and the folds of her kimono and of her Bankai's robe.
SHIRAYUKI_SKIN = rgb(240, 230, 232)
SHIRAYUKI_HAIR = rgb(206, 210, 230)
SHIRAYUKI_FOLD = rgb(182, 204, 226)
# Suzumebachi: a hornet's amber and black, on the hilt and then on the fitting of the hand.
HORNET = rgb(226, 185, 59)
HORNET_DARK = rgb(158, 112, 28)
HORNET_BLACK = rgb(30, 28, 34)
TOOTH = rgb(240, 236, 226)
# Complete Fullbring: a dark wrap under plates of the Hollows' bone, its seams and its core, and the light added over them.
FULLBRING_WRAP = rgb(30, 34, 38)
FULLBRING_WRAP_FOLD = rgb(48, 56, 60)
FULLBRING_SEAM = rgb(30, 84, 64)
FULLBRING_CORE = rgb(96, 150, 126)
FULLBRING_LIGHT = {FULLBRING_SEAM: rgb(66, 206, 138), FULLBRING_CORE: rgb(150, 196, 172)}
# Hihiō Zabimaru: great bone segments, shaded along their backs, red mane at each joint, a dark gum under the fangs.
HIHIO_BONE = rgb(226, 218, 196)
HIHIO_BONE_SHADE = rgb(170, 160, 136)
HIHIO_MANE = rgb(186, 44, 40)
HIHIO_GUM = rgb(90, 24, 28)
# Its baboon pelt: shaggy fur, streaked darker, with paler tips.
PELT_FUR = rgb(148, 116, 84)
PELT_SHADE = rgb(104, 80, 58)
PELT_TIP = rgb(196, 168, 128)
# Tensa Zangetsu: a slim black blade with a pale edge, a black hilt, and the chain broken off its end.
TENSA = rgb(24, 24, 28)
TENSA_SHADE = rgb(10, 10, 12)
TENSA_EDGE = rgb(128, 132, 142)
TENSA_GUARD = rgb(40, 40, 46)
TENSA_WRAP = rgb(32, 30, 36)
TENSA_WRAP_LIGHT = rgb(66, 62, 72)
CHAIN = rgb(92, 92, 100)
CHAIN_LIGHT = rgb(132, 132, 142)
# Its coat: blacker than the garb under it, with a dark grey lining and folds.
COAT = rgb(12, 12, 14)
COAT_FOLD = rgb(36, 34, 40)
COAT_LINING = rgb(58, 54, 62)

# The Schatten Bereich: stone pale with frost, slate-blue paving, the Quincy's blue, and the Gate of the Sun's light.
SILBERN = rgb(214, 224, 236)
SILBERN_LIT = rgb(236, 243, 250)
SILBERN_GRAIN = rgb(202, 213, 228)
SILBERN_SEAM = rgb(168, 184, 206)
SILBERN_TILE = rgb(128, 146, 172)
SILBERN_TILE_GRAIN = rgb(118, 136, 163)
SILBERN_TILE_LIT = rgb(156, 173, 197)
SILBERN_TILE_SEAM = rgb(92, 108, 134)
QUINCY_CREST = rgb(44, 92, 190)
QUINCY_CREST_LIT = rgb(120, 180, 250)
SHADOW_POOL_DARK = (6, 8, 18, 235)
SHADOW_POOL_SWIRL = (38, 74, 138, 220)
SHADOW_POOL_RIM = (70, 128, 214, 150)
SUN_KEY_GOLD = rgb(236, 184, 62)
SUN_KEY_LIGHT = rgb(255, 228, 132)
SUN_KEY_DARK = rgb(158, 108, 28)
SHADOW_SUN_DARK = rgb(4, 7, 16)
SHADOW_SUN_RIM = rgb(226, 240, 255)
SHADOW_SUN_GLOW = rgb(130, 176, 236)
SUN_LIGHT = (255, 206, 92, 190)
SUN_LIGHT_MID = (255, 224, 138, 200)
SUN_LIGHT_PALE = (255, 246, 205, 215)

# The Soul King Palace: white stone with a vein of gold, red lacquer, and the sky's noon sun.
REIOKYU = rgb(243, 240, 232)
REIOKYU_LIT = rgb(253, 251, 246)
REIOKYU_GRAIN = rgb(233, 229, 219)
REIOKYU_SEAM = rgb(206, 199, 184)
REIOKYU_GOLD = rgb(226, 184, 82)
REIOKYU_GOLD_LIT = rgb(250, 222, 134)
REIOKYU_GOLD_SHADE = rgb(178, 132, 44)
REIOKYU_RED = rgb(176, 40, 32)
REIOKYU_RED_LIT = rgb(206, 66, 52)
REIOKYU_RED_SHADE = rgb(136, 26, 24)
PALACE_SUN = rgb(255, 250, 226)
PALACE_SUN_GOLD = rgb(255, 224, 140)

# The Quincy: a silver cross, white cloth with blue trim, and pale blue reishi.
SILVER = rgb(206, 212, 222)
SILVER_SHADE = rgb(140, 148, 162)
REISHI = rgb(200, 232, 255)
REISHI_CORE = rgb(250, 254, 255)
SHUNKO_GLOW = rgb(70, 120, 210)
REISHI_EDGE = rgb(110, 170, 230)
QUINCY_WHITE = rgb(244, 246, 250)
QUINCY_FOLD = rgb(206, 212, 224)
QUINCY_BLUE = rgb(40, 84, 170)
VEIN = rgb(90, 170, 255)
VEIN_DIM = rgb(60, 120, 220)
# The Wandenreich uniform, white with black bands and silver buttons; a fragment of a Hollow's mask,
# and the red glow in a ravenous Hollow player's eyes; a Visored's whiter mask and its red stripes; and
# the Hollow Bait, a pale wafer with a dark red heart.
WANDENREICH_WHITE = rgb(240, 240, 236)
WANDENREICH_BLACK = rgb(34, 34, 40)
WANDENREICH_SILVER = rgb(176, 184, 196)
MEDALLION_BLUE = rgb(64, 132, 232)
SHINEIYAKU_BLACK, SHINEIYAKU_GLINT = rgb(26, 22, 30), rgb(178, 30, 48)
SHINEIYAKU_PAPER, SHINEIYAKU_FOLD = rgb(232, 226, 208), rgb(196, 188, 166)
WANDENREICH_FOLD = rgb(206, 206, 200)
# Bazz-B's mohawk, its tips, his shaven sides and his eyes.
BAZZ_HAIR = rgb(224, 86, 122)
BAZZ_TIPS = rgb(246, 142, 160)
BAZZ_STUBBLE = rgb(196, 140, 132)
BAZZ_EYE = rgb(150, 60, 40)
# Bambietta's hair and eyes, and her reishi's heart and rim.
BAMBI_HAIR = rgb(34, 32, 42)
BAMBI_SHINE = rgb(58, 56, 74)
BAMBI_EYE = rgb(70, 110, 200)
EXPLODE_HEART = rgb(255, 246, 236)
EXPLODE_RIM = rgb(120, 190, 255)
# Äs Nödt's skin, his mask, his eyes, and a thorn's heart and rim.
NODT_SKIN = rgb(214, 210, 212)
NODT_MASK = rgb(40, 38, 46)
NODT_EYE = rgb(150, 30, 60)
THORN_HEART = rgb(250, 244, 255)
THORN_RIM = rgb(176, 130, 240)
# The Superstar's skin, its shade, his mask and dress, and his gold; and James's cheeks.
STAR_SKIN, STAR_SKIN_SHADE = rgb(214, 160, 120), rgb(186, 132, 96)
STAR_WHITE, STAR_BLUE = rgb(244, 244, 248), rgb(40, 70, 170)
STAR_GOLD = rgb(255, 208, 60)
JAMES_CHEEK = rgb(236, 150, 140)
# Candice's hair, its dark, her eyes, and her lightning's heart and rim.
CANDICE_HAIR, CANDICE_SHADE = rgb(176, 226, 120), rgb(134, 188, 88)
CANDICE_EYE = rgb(60, 130, 214)
BOLT_HEART, BOLT_RIM = rgb(255, 255, 232), rgb(246, 230, 84)
# Askin's hair, its shine, his eyes and his skin, and his Gift, light and dark.
ASKIN_HAIR, ASKIN_SHINE = rgb(28, 26, 34), rgb(56, 52, 68)
ASKIN_EYE, ASKIN_SKIN = rgb(150, 120, 196), rgb(232, 208, 190)
GIFT_LIGHT, GIFT_DARK, GIFT_RIM = rgb(240, 170, 240), rgb(176, 64, 180), rgb(120, 36, 130)
# Gremmy's hair and its shade, his eyes; a cookie and its chips; what he imagines: outer space and a meteor.
GREMMY_HAIR, GREMMY_SHADE, GREMMY_EYE = rgb(240, 214, 130), rgb(206, 172, 92), rgb(196, 48, 52)
COOKIE_BROWN, COOKIE_CHIP = rgb(214, 160, 92), rgb(92, 54, 34)
SPACE_DARK, SPACE_BLUE = rgb(8, 8, 20), rgb(26, 22, 56)
METEOR_ROCK, METEOR_DARK, METEOR_GLOW = rgb(98, 70, 62), rgb(56, 38, 38), rgb(255, 150, 50)
# Lille Barro's skin, its shade, his white hair, his eyes, the green of his cloth and its fur, his rifle; and his wings.
LILLE_SKIN, LILLE_SHADE, LILLE_HAIR = rgb(122, 82, 60), rgb(94, 62, 46), rgb(240, 240, 244)
LILLE_EYE, LILLE_GREEN, LILLE_FUR = rgb(236, 196, 72), rgb(38, 68, 54), rgb(66, 104, 82)
DIAGRAMM, DIAGRAMM_DARK = rgb(210, 220, 230), rgb(52, 58, 72)
JILLIEL_LIGHT, JILLIEL_EDGE = (236, 250, 255, 190), (150, 214, 255, 235)
# Pernida's hand, its shade, lines and nails, its eye and that eye's rim, the stone it raises, and its nerves.
HAND_SKIN, HAND_SHADE, HAND_LINE, HAND_NAIL = rgb(206, 192, 186), rgb(178, 160, 156), rgb(136, 114, 114), rgb(92, 84, 96)
HAND_WHITE, HAND_IRIS, HAND_RIM = rgb(244, 240, 232), rgb(176, 40, 52), rgb(74, 40, 48)
RAISED_STONE, RAISED_SHADE, RAISED_CRACK = rgb(140, 140, 144), rgb(116, 116, 122), rgb(78, 78, 86)
NERVE_LIGHT, NERVE_DARK, NERVE_CORE = rgb(200, 255, 230), rgb(110, 214, 190), rgb(240, 255, 250)
# Gerard's fair hair, its shade, his eyes; the gold and the steel of his arms, and his sword as it shines.
GERARD_HAIR, GERARD_LOCK, GERARD_EYE = rgb(226, 190, 112), rgb(192, 152, 80), rgb(70, 116, 172)
MIRACLE_GOLD, MIRACLE_STEEL, MIRACLE_EDGE = rgb(214, 168, 72), rgb(176, 186, 200), rgb(232, 238, 246)
HOPE_LIGHT, HOPE_HEART = rgb(255, 214, 96), rgb(255, 250, 214)
MASK_BONE = rgb(234, 230, 218)
MASK_SHADE = rgb(188, 182, 168)
MASK_LINE = rgb(92, 88, 82)
EYE_RED = rgb(230, 40, 40)
VISORED_BONE = rgb(244, 242, 236)
VISORED_SHADE = rgb(206, 202, 192)
MASK_RED = rgb(176, 30, 36)
MASK_INK = rgb(44, 40, 46)              # the dark lines and bands of the Visored's own masks
BAIT_WHITE = rgb(226, 220, 206)
BAIT_EDGE = rgb(150, 140, 124)
BAIT_RED = rgb(150, 30, 36)
BAIT_CORE = rgb(70, 14, 18)
# The white Arrancar uniform, the Shihakusho in reversed colours: white cloth with a black sash, and black
# tabi under white zori. The number tattoo's digits are pure white, because TattooLayer inks them by vertex colour.
ARRANCAR_WHITE = rgb(242, 242, 238)
ARRANCAR_FOLD = rgb(214, 214, 208)
ARRANCAR_BLACK = rgb(30, 30, 34)
TATTOO_GLYPH = rgb(255, 255, 255)
# An Arrancar NPC's pale skin, and Grimmjow's blue hair over it and its shade; Pantera's deep blue wrap and grey guard.
ARRANCAR_SKIN = rgb(226, 214, 200)
GRIMMJOW_HAIR = rgb(84, 156, 214)
GRIMMJOW_HAIR_SHADE = rgb(58, 120, 184)
PANTERA_WRAP = rgb(46, 92, 150)
PANTERA_GUARD = rgb(160, 166, 176)
# Glotonería's purple wrap and dark guard.
GLOTONERIA_WRAP = rgb(96, 66, 118)
GLOTONERIA_GUARD = rgb(84, 80, 92)
# Nejibana's sea-green hilt; released, its dark blue shaft, its shade, and the water-blue tassel under its head.
NEJIBANA_WRAP = rgb(63, 156, 142)
NEJIBANA_SHAFT = rgb(66, 84, 126)
NEJIBANA_SHAFT_SHADE = rgb(44, 56, 88)
NEJIBANA_TASSEL = rgb(111, 199, 207)
# Haineko: a dark red hilt and a plain iron guard; released, three greys of ash.
HAINEKO_WRAP = rgb(110, 34, 48)
HAINEKO_GUARD = rgb(124, 122, 128)
HAINEKO_ASH = [rgb(118, 115, 112), rgb(169, 166, 161), rgb(206, 203, 198)]
# Wabisuke: a hilt of dark cord and a dark iron guard.
WABISUKE_CORD = rgb(35, 38, 46)
WABISUKE_KNOT = rgb(86, 91, 102)
# Shinsō: a light blue hilt, a pale gold guard and, released, a blade nearly white.
SHINSO_WRAP = rgb(143, 178, 204)
SHINSO_WRAP_DARK = rgb(98, 132, 160)
SHINSO_GUARD = rgb(200, 178, 122)
SHINSO_GLEAM = rgb(248, 251, 255)
KAMISHINI_CAST = rgb(178, 222, 194)
TOBIUME_WRAP = rgb(208, 112, 140)
TOBIUME_WRAP_DARK = rgb(150, 66, 94)
TOBIUME_ROSE = rgb(255, 214, 222)
TOBIUME_EMBER = rgb(255, 140, 84)
JIZO_WRAP = rgb(76, 107, 74)
JIZO_WRAP_DARK = rgb(48, 70, 52)
JIZO_GOLD = rgb(232, 194, 74)
JIZO_GOLD_LIGHT = rgb(255, 232, 150)
JIZO_GOLD_DARK = rgb(158, 112, 36)
JIZO_POISON = rgb(154, 95, 192)
JIZO_CAPE = rgb(168, 34, 40)
JIZO_CAPE_DARK = rgb(112, 18, 30)
JIZO_BLUSH = rgb(240, 158, 96)
JIZO_POISON_LIGHT = rgb(206, 158, 232)
JIZO_POISON_DARK = rgb(98, 52, 132)
RYUJIN_WRAP = rgb(86, 58, 112)
RYUJIN_WRAP_DARK = rgb(52, 34, 72)
RYUJIN_GUARD = rgb(150, 112, 52)
KAZESHINI_WRAP = rgb(44, 102, 96)
KAZESHINI_WRAP_DARK = rgb(24, 62, 60)
KAZESHINI_BLACK = rgb(40, 44, 52)       # the back of his sickles
KAZESHINI_IRON = rgb(70, 76, 86)
KATEN_WRAP = rgb(194, 90, 126)
KATEN_WRAP_DARK = rgb(128, 48, 82)
KATEN_BLACK = rgb(30, 28, 40)           # the broad back of his released blades
KATEN_TASSEL = rgb(196, 34, 44)
KATEN_GOLD = rgb(216, 176, 74)
KATEN_ASH = rgb(120, 122, 134)          # what is left of the colours in his Bankai
KATEN_SKIN = rgb(240, 222, 208)         # his spirit
KATEN_HAIR = rgb(74, 44, 92)
KATEN_HAIR_DARK = rgb(48, 28, 64)
KATEN_ROBE = rgb(94, 40, 104)
KATEN_ROBE_DARK = rgb(62, 26, 74)
KATEN_BONE = rgb(232, 230, 214)
HOZUKI_RED = rgb(190, 44, 38)
HOZUKI_RED_DARK = rgb(124, 24, 26)
HOZUKI_WOOD = rgb(222, 176, 84)         # wax wood
HOZUKI_WOOD_DARK = rgb(168, 122, 48)
HOZUKI_SKIN = rgb(150, 98, 64)          # his spirit
HOZUKI_SKIN_DARK = rgb(116, 72, 46)
RYUMON_IRON = rgb(92, 98, 108)          # his Bankai: the great axe, its dragon while it sleeps, and awake
RYUMON_GREY = rgb(58, 62, 72)
RYUMON_RED = rgb(226, 30, 34)
RYUMON_RED_LIGHT = rgb(255, 104, 72)
SUZUMUSHI_WRAP = rgb(154, 148, 200)     # Suzumushi, and the blades it rains
SUZUMUSHI_WRAP_DARK = rgb(98, 90, 150)
SUZUMUSHI_RING = rgb(180, 188, 196)
SUZUMUSHI_GLOW = rgb(190, 196, 255)
SUZUMUSHI_NIGHT = rgb(16, 13, 26)
SUZUMUSHI_NIGHT_LIGHT = rgb(48, 42, 76)
SUZUMUSHI_SKIN = rgb(122, 84, 60)
SAKANADE_WRAP = rgb(62, 122, 82)         # Sakanade, green where it is held, and its scent
SAKANADE_WRAP_DARK = rgb(38, 82, 56)
SAKANADE_GOLD = rgb(210, 180, 90)
SAKANADE_GOLD_DARK = rgb(150, 122, 56)
SAKANADE_SCENT = rgb(231, 154, 198)
SAKANADE_PALE = rgb(246, 228, 160)
SAKANADE_SKIN = rgb(244, 214, 194)
KINSHARA_WRAP = rgb(217, 120, 42)        # Kinshara, orange where it is held, and all gold when it plays
KINSHARA_WRAP_DARK = rgb(160, 78, 26)
KINSHARA_GOLD = rgb(242, 194, 74)
KINSHARA_GOLD_DARK = rgb(188, 134, 38)
KINSHARA_PALE = rgb(255, 236, 160)
TACHIKAZE_WHITE = rgb(228, 228, 232)     # Tachikaze, white where it is held, and lilac and grey when it blows
TACHIKAZE_GREY = rgb(104, 104, 114)
TACHIKAZE_GREY_DARK = rgb(68, 68, 78)
TACHIKAZE_LILAC = rgb(190, 168, 226)
TACHIKAZE_LILAC_DARK = rgb(140, 116, 184)
TACHIKAZE_BRONZE = rgb(176, 124, 66)
TACHIKAZE_BRONZE_DARK = rgb(124, 82, 40)
BENIHIKO_RED = rgb(214, 40, 48)
TENKEN_WRAP = rgb(110, 112, 122)        # Tenken, the giant's sword
TENKEN_WRAP_DARK = rgb(70, 72, 82)
TENKEN_GLOW = rgb(255, 176, 104)
MYOO_PLATE = rgb(46, 44, 54)            # and the giant: black plate, red lacing, bronze, and his mask
MYOO_PLATE_LIGHT = rgb(74, 72, 86)
MYOO_LACE = rgb(156, 38, 34)
MYOO_LACE_DARK = rgb(108, 24, 26)
MYOO_MASK = rgb(128, 34, 30)
MYOO_EYE = rgb(255, 214, 96)
SOGYO_WRAP = rgb(142, 42, 52)
SOGYO_WRAP_DARK = rgb(94, 24, 34)
SOGYO_BLUE = rgb(150, 208, 236)         # the edge of his released blades
SOGYO_PAPER = rgb(240, 236, 220)        # the charms on their cord
KAZESHINI_LINK = rgb(126, 134, 146)
KAZESHINI_SKIN = rgb(52, 66, 62)        # his spirit
KAZESHINI_SKIN_DARK = rgb(34, 44, 42)
KAZESHINI_BONE = rgb(214, 220, 208)
KAZESHINI_EYE = rgb(150, 240, 170)
RYUJIN_WHITE = rgb(255, 246, 196)      # his flames, from the blade out
RYUJIN_YELLOW = rgb(255, 204, 72)
RYUJIN_ORANGE = rgb(244, 126, 32)
RYUJIN_RED = rgb(196, 48, 20)
ZANKA_CHAR = rgb(38, 32, 34)            # what is left of the steel, and of whoever wears his skin
ZANKA_CHAR_LIGHT = rgb(74, 64, 64)
ZANKA_ASH = rgb(176, 168, 162)
SHINSO_CLOTH = rgb(236, 240, 244)       # his spirit, wound in cloth as a short sword is in its bag
SHINSO_CLOTH_SHADE = rgb(196, 206, 216)
SHINSO_CLOTH_DARK = rgb(158, 172, 188)
# The eyes and lips of the dead lieutenant's face Aaroniero takes, and the glass and small heads under it.
AARONIERO_EYE = rgb(64, 150, 138)
AARONIERO_LIP = rgb(188, 160, 148)
AARONIERO_GLASS = rgb(176, 206, 214)
AARONIERO_HEAD = rgb(232, 226, 232)
AARONIERO_LIQUID = (168, 28, 38, 120)
AARONIERO_FLESH = rgb(120, 86, 140)
AARONIERO_SUCKER = rgb(196, 168, 200)
# Szayelaporro's pink hair and its shade, and his amber eyes; Fornicarás's grey-blue wrap and steel guard.
SZAYELAPORRO_HAIR = rgb(232, 150, 180)
SZAYELAPORRO_HAIR_SHADE = rgb(204, 116, 150)
SZAYELAPORRO_EYE = rgb(216, 156, 48)
FORNICARAS_WRAP = rgb(104, 124, 148)
FORNICARAS_GUARD = rgb(176, 184, 196)
# Released, the pale of his strands and wings, its shade, and the dark wine that beads on the wings and tips his fingers.
FORNICARAS_PALE, FORNICARAS_SHADE, FORNICARAS_WINE = rgb(230, 222, 230), rgb(190, 174, 194), rgb(112, 36, 78)
# His two servants' plum hair, a shade apart.
LUMINA_HAIR, VERONA_HAIR = rgb(134, 84, 120), rgb(100, 78, 128)
# Zommari's dark brown skin, its shade, for his ears, mouth and jaw, and his amber eyes; Brujería's rose wrap and dark guard.
ZOMMARI_SKIN = rgb(126, 84, 58)
ZOMMARI_SKIN_SHADE = rgb(100, 64, 44)
ZOMMARI_EYE = rgb(222, 168, 56)
BRUJERIA_WRAP = rgb(186, 116, 130)
BRUJERIA_GUARD = rgb(74, 70, 82)
# The gold of Nnoitra's mark; and Tesla's dark blond hair and its shade.
NNOITRA_GOLD = rgb(232, 200, 74)
TESLA_HAIR, TESLA_HAIR_SHADE = rgb(158, 126, 70), rgb(124, 96, 52)
# Ulquiorra: his skin, paler than any other's, and the green of his eyes and of the line down from each.
ULQUIORRA_SKIN = rgb(226, 231, 227)
ULQUIORRA_GREEN = rgb(30, 142, 86)
# Released: the bone along his wings, paler than their black so that it reads by night, and his lance of light.
BAT_BONE, LANCE_LIGHT = rgb(74, 70, 86), (150, 255, 196, 200)
# Released again: the edge and the ribs of the same wings, green in place of grey.
SEGUNDA_EDGE, SEGUNDA_RIB = rgb(58, 92, 76), rgb(32, 54, 44)
# Murciélago's dark green wrap and bronze guard.
MURCIELAGO_WRAP, MURCIELAGO_GUARD = rgb(42, 104, 74), rgb(132, 108, 60)
# Yammy's tan skin, its shade on his skull's ridges, his orange brows, and the red mark under each of his brown eyes.
YAMMY_SKIN, YAMMY_SKIN_SHADE = rgb(220, 176, 134), rgb(190, 144, 104)
YAMMY_BROW, YAMMY_MARK, YAMMY_EYE = rgb(214, 112, 34), rgb(184, 42, 34), rgb(92, 56, 34)
# As Ira: the purplish grey of his plates, and its shade.
IRA_PLATE, IRA_PLATE_SHADE = rgb(138, 126, 150), rgb(100, 90, 114)
TUBE_RIM, YAMMY_SKIN_DEEP = rgb(84, 80, 94), rgb(140, 100, 70)
# In his last rage: his dark red fur, and what is darker and lighter in it.
YAMMY_FUR, YAMMY_FUR_SHADE, YAMMY_FUR_TIP = rgb(104, 28, 26), rgb(70, 18, 20), rgb(134, 44, 36)
# Harribel: her tan skin, her green eyes, her fair hair and its shade, and the blue her blade's grip is wrapped in.
HARRIBEL_SKIN, HARRIBEL_EYE = rgb(176, 124, 88), rgb(52, 160, 112)
HARRIBEL_HAIR, HARRIBEL_HAIR_SHADE = rgb(232, 206, 120), rgb(192, 160, 78)
# The Espada's own Fracción.
APACCI_SKIN, APACCI_HAIR, APACCI_HAIR_SHADE = rgb(238, 204, 178), rgb(44, 50, 84), rgb(62, 72, 116)
APACCI_BLUE, APACCI_AMBER, APACCI_MARK = rgb(88, 158, 222), rgb(224, 152, 52), rgb(192, 56, 56)
CIERVA_FUR, CIERVA_FUR_SHADE, CIERVA_CREAM = rgb(134, 90, 56), rgb(104, 66, 40), rgb(228, 208, 176)
CIERVA_HORN, CIERVA_HOOF = rgb(196, 168, 128), rgb(52, 38, 32)
MILA_SKIN, MILA_BLUSH, MILA_EYE = rgb(158, 106, 74), rgb(128, 78, 60), rgb(86, 178, 116)
MILA_HAIR, MILA_HAIR_SHADE = rgb(70, 42, 32), rgb(96, 60, 44)
LEONA_MANE, LEONA_MANE_SHADE, LEONA_GOLD = rgb(182, 116, 48), rgb(140, 82, 34), rgb(222, 180, 84)
# Ayon: its hide, that of its swollen arms, its mane, its hooves, and the light in its one open eye.
AYON_HIDE, AYON_HIDE_SHADE, AYON_VEIN = rgb(98, 88, 92), rgb(72, 64, 70), rgb(134, 72, 70)
AYON_MANE, AYON_MANE_SHADE, AYON_MANE_TIP = rgb(92, 58, 36), rgb(62, 38, 26), rgb(134, 90, 54)
AYON_HOOF, AYON_EYE = rgb(40, 34, 34), rgb(255, 122, 40)
SUNG_SKIN, SUNG_EYE, SUNG_MARK = rgb(246, 232, 226), rgb(168, 104, 184), rgb(230, 130, 168)
SUNG_HAIR, SUNG_HAIR_SHADE = rgb(44, 78, 62), rgb(62, 104, 84)
ANACONDA_SCALE, ANACONDA_SHADE, ANACONDA_BELLY = rgb(236, 226, 228), rgb(204, 156, 176), rgb(250, 244, 236)
# Baraggan's Fracción. Charlotte: his skin, hair, lips, and released his rose, its shade and the thorns. Abirama: his skin,
# hair, war paint, and released his feathers.
CHARLOTTE_SKIN, CHARLOTTE_LIP, CHARLOTTE_EYE = rgb(232, 198, 172), rgb(206, 92, 130), rgb(112, 74, 150)
CHARLOTTE_HAIR, CHARLOTTE_HAIR_SHADE = rgb(122, 78, 150), rgb(94, 56, 122)
ROSE_PETAL, ROSE_SHADE, ROSE_BRIAR = rgb(200, 112, 218), rgb(150, 70, 170), rgb(44, 26, 48)
ABIRAMA_SKIN, ABIRAMA_PAINT, ABIRAMA_EYE = rgb(206, 156, 116), rgb(166, 48, 40), rgb(222, 170, 52)
ABIRAMA_HAIR, ABIRAMA_HAIR_SHADE = rgb(176, 84, 42), rgb(136, 58, 32)
AGUILA_QUILL, AGUILA_SHADE, AGUILA_TIP = rgb(202, 92, 44), rgb(150, 60, 34), rgb(242, 196, 112)
# Findorr: his skin, hair, eyes, and released his shell. Poww: his skin and eyes, and released his hide and throat.
FINDORR_SKIN, FINDORR_EYE = rgb(238, 208, 184), rgb(120, 96, 170)
FINDORR_HAIR, FINDORR_HAIR_SHADE = rgb(230, 204, 118), rgb(190, 160, 82)
PINZA_SHELL, PINZA_SHADE, PINZA_PALE = rgb(212, 108, 74), rgb(162, 70, 52), rgb(240, 214, 186)
POWW_SKIN, POWW_SKIN_SHADE, POWW_EYE = rgb(188, 140, 106), rgb(158, 112, 84), rgb(70, 50, 40)
CALDERON_HIDE, CALDERON_SHADE, CALDERON_PALE = rgb(74, 92, 112), rgb(56, 70, 88), rgb(214, 214, 204)
# Ggio: his skin, hair, eyes, and released his fur and its stripes. Nirgge: his skin and eyes, and released his fur.
GGIO_SKIN, GGIO_EYE = rgb(228, 190, 158), rgb(216, 166, 52)
GGIO_HAIR, GGIO_HAIR_SHADE = rgb(38, 34, 44), rgb(64, 58, 72)
TIGRE_FUR, TIGRE_STRIPE, TIGRE_CREAM = rgb(216, 152, 70), rgb(70, 44, 28), rgb(238, 220, 186)
NIRGGE_SKIN, NIRGGE_SKIN_SHADE, NIRGGE_EYE = rgb(146, 100, 74), rgb(118, 78, 58), rgb(196, 150, 60)
MAMUT_FUR, MAMUT_SHADE, MAMUT_PALE = rgb(112, 76, 50), rgb(82, 54, 36), rgb(150, 110, 78)
# Grimmjow's Fracción. Di Roy's skin and eyes, Nakeem's skin, and Edrad's skin, hair, and released his rock and its fire.
DI_ROY_SKIN, DI_ROY_EYE, DI_ROY_HAIR = rgb(214, 186, 160), rgb(190, 60, 52), rgb(48, 46, 52)
NAKEEM_SKIN, NAKEEM_SKIN_SHADE, NAKEEM_HAIR = rgb(204, 160, 126), rgb(174, 128, 98), rgb(34, 32, 38)
EDRAD_SKIN, EDRAD_EYE = rgb(198, 142, 104), rgb(222, 176, 70)
EDRAD_HAIR, EDRAD_HAIR_SHADE = rgb(204, 72, 40), rgb(158, 48, 32)
VOLCANICA_ROCK, VOLCANICA_SHADE, VOLCANICA_FIRE, VOLCANICA_CORE = rgb(82, 66, 62), rgb(56, 44, 44), rgb(240, 116, 36), rgb(255, 210, 90)
# Yylfordt's skin, hair and eyes, and released his hide, horns and hooves; Shawlong's skin and hair, and released his shell.
YYLFORDT_SKIN, YYLFORDT_EYE = rgb(232, 200, 172), rgb(150, 52, 48)
YYLFORDT_HAIR, YYLFORDT_HAIR_SHADE = rgb(236, 214, 132), rgb(200, 172, 92)
TORO_HIDE, TORO_SHADE, TORO_HORN, TORO_HOOF = rgb(222, 218, 210), rgb(186, 180, 172), rgb(200, 184, 150), rgb(78, 70, 66)
SHAWLONG_SKIN, SHAWLONG_HAIR, SHAWLONG_HAIR_SHADE = rgb(210, 180, 146), rgb(38, 34, 42), rgb(64, 58, 70)
TIJERETA_SHELL, TIJERETA_SHADE = rgb(206, 198, 178), rgb(146, 134, 116)
# Loly's and Menoly's skin, hair and eyes, and the plates and legs of Loly's arms, released.
LOLY_SKIN, LOLY_EYE = rgb(246, 226, 212), rgb(196, 74, 140)
LOLY_HAIR, LOLY_HAIR_SHADE = rgb(34, 30, 42), rgb(66, 58, 84)
ESCOLOPENDRA_PLATE, ESCOLOPENDRA_SHADE, ESCOLOPENDRA_LEG = rgb(214, 204, 206), rgb(132, 84, 140), rgb(150, 44, 60)
MENOLY_SKIN, MENOLY_EYE = rgb(244, 220, 198), rgb(72, 148, 96)
MENOLY_HAIR, MENOLY_HAIR_SHADE = rgb(226, 204, 122), rgb(188, 160, 82)
# Wonderweiss's skin, hair and eyes, his blade, and the pale flesh Extinguir grows on him.
WONDERWEISS_SKIN, WONDERWEISS_EYE = rgb(244, 228, 222), rgb(166, 134, 206)
WONDERWEISS_HAIR, WONDERWEISS_HAIR_SHADE = rgb(238, 220, 140), rgb(204, 178, 96)
EXTINGUIR_BLADE, EXTINGUIR_SHADE, EXTINGUIR_EDGE = rgb(122, 88, 176), rgb(88, 60, 136), rgb(186, 160, 224)
EXTINGUIR_FLESH, EXTINGUIR_FLESH_SHADE = rgb(224, 214, 234), rgb(178, 160, 200)
# Rudbornn's bark, its grain, and the hollows of a skull.
ARBOL_BARK, ARBOL_SHADE, SKULL_DARK = rgb(206, 196, 172), rgb(150, 136, 110), rgb(38, 30, 34)
# Orihime's skin, eyes and hair, and her flower pins.
ORIHIME_SKIN, ORIHIME_EYE = rgb(248, 222, 202), rgb(118, 104, 104)
ORIHIME_HAIR, ORIHIME_HAIR_SHADE = rgb(214, 112, 48), rgb(172, 82, 36)
ROKA_SKIN, ROKA_EYE = rgb(240, 222, 210), rgb(134, 138, 146)
ROKA_HAIR, ROKA_HAIR_SHADE = rgb(36, 34, 42), rgb(58, 56, 68)
ROKA_DRESS, ROKA_RIB = rgb(74, 92, 78), rgb(54, 68, 58)
ORIHIME_PIN, ORIHIME_PIN_SHADE = rgb(122, 198, 226), rgb(70, 142, 186)
TIBURON_WRAP = rgb(58, 104, 148)
# The yellow light in her blade's hollow, and its edge.
OLA_LIGHT, OLA_EDGE = rgb(255, 246, 178), rgb(255, 227, 107)
# Released: the deep blue suit under her armour, the blue of her marks and ribbons, and the water about her and its foam.
TIBURON_SUIT, TIBURON_SUIT_SHADE = rgb(42, 56, 82), rgb(32, 43, 64)
TIBURON_BLUE = rgb(54, 128, 190)
TIBURON_WATER, TIBURON_FOAM = (92, 164, 214, 130), (214, 238, 248, 190)
# Baraggan: his skin, its shade and the pale line of an old scar; his one olive eye, white hair, his collar's fur, his gold.
BARAGGAN_SKIN, BARAGGAN_SHADE, BARAGGAN_SCAR = rgb(206, 160, 124), rgb(146, 104, 78), rgb(244, 218, 196)
BARAGGAN_EYE = rgb(112, 120, 56)
BARAGGAN_HAIR, BARAGGAN_HAIR_SHADE = rgb(238, 236, 230), rgb(204, 202, 198)
BARAGGAN_FUR, BARAGGAN_FUR_TIP = rgb(44, 38, 44), rgb(78, 68, 76)
BARAGGAN_GOLD, BARAGGAN_GOLD_SHADE = rgb(226, 188, 88), rgb(166, 126, 50)
ARROGANTE_HAFT, ARROGANTE_IRON = rgb(75, 59, 99), rgb(92, 90, 106)
ARROGANTE_ROBE, ARROGANTE_BLADE = rgb(40, 30, 54), rgb(56, 48, 68)
# Starrk: his skin, his lids and his faint beard; his grey-blue eyes, his hair and its strands; his blade's wrap and guard.
STARRK_SKIN, STARRK_SHADE, STARRK_BEARD = rgb(222, 190, 162), rgb(198, 164, 138), rgb(174, 142, 118)
STARRK_EYE, STARRK_HAIR, STARRK_HAIR_SHADE = rgb(84, 106, 128), rgb(58, 42, 36), rgb(82, 62, 52)
LOS_LOBOS_WRAP, LOS_LOBOS_GUARD = rgb(40, 58, 88), rgb(62, 64, 72)
STARRK_COAT, STARRK_COAT_SHADE = rgb(112, 112, 122), rgb(90, 90, 100)
STARRK_FUR, STARRK_FUR_TIP = rgb(150, 148, 154), rgb(188, 186, 190)
# Those who held a seat once.
DORDONI_SKIN, DORDONI_SHADE, DORDONI_HAIR = rgb(214, 172, 138), rgb(186, 144, 112), rgb(44, 30, 26)
DORDONI_EYE, GIRALDA_WRAP, GIRALDA_GUARD = rgb(110, 84, 48), rgb(96, 128, 116), rgb(190, 164, 92)
WIND_PALE, WIND_DEEP, WIND_CREST = (214, 236, 228, 120), (150, 196, 184, 150), (244, 252, 250, 190)
CIRUCCI_HAIR, CIRUCCI_HAIR_SHADE, CIRUCCI_EYE = rgb(104, 62, 128), rgb(80, 46, 102), rgb(150, 96, 190)
CIRUCCI_SKIN, CIRUCCI_BLUSH, GOLONDRINA_EDGE = rgb(240, 216, 200), rgb(220, 186, 176), rgb(204, 168, 240)
GANTEN_HAIR, GANTEN_HAIR_SHADE, GANTEN_STAR = rgb(202, 98, 36), rgb(168, 74, 26), rgb(64, 120, 206)
GANTEN_SKIN, GANTEN_SHADE, DRAGRA_GLOW = rgb(208, 160, 124), rgb(180, 132, 100), rgb(250, 176, 66)
DRAGRA_PLATE, DRAGRA_PLATE_SHADE, DRAGRA_RED = rgb(222, 208, 180), rgb(168, 148, 118), rgb(158, 62, 34)
LUPPI_HAIR, LUPPI_HAIR_SHADE, LUPPI_EYE, LUPPI_STAR = rgb(40, 36, 46), rgb(64, 58, 74), rgb(172, 140, 206), rgb(236, 124, 176)
LUPPI_SKIN, LUPPI_BLUSH = rgb(242, 220, 206), rgb(228, 190, 182)
TREPADORA_HIDE, TREPADORA_FOLD, TREPADORA_UNDER = rgb(226, 214, 222), rgb(190, 170, 190), rgb(206, 130, 176)
NEL_SKIN, NEL_HAIR, NEL_HAIR_SHADE, NEL_EYE = rgb(246, 220, 196), rgb(98, 190, 142), rgb(68, 152, 112), rgb(140, 128, 74)
NEL_LINE, NEL_SMOCK, NEL_SMOCK_SHADE = rgb(222, 96, 104), rgb(112, 128, 84), rgb(84, 98, 62)
EEL, EEL_SHADE, EEL_BELLY, EEL_RING, EEL_EYE = rgb(112, 92, 142), rgb(90, 72, 118), rgb(222, 206, 178), rgb(184, 164, 134), rgb(236, 196, 84)
PESCHE_SKIN, PESCHE_SKIN_SHADE, PESCHE_CLOTH = rgb(206, 164, 128), rgb(178, 136, 104), rgb(236, 234, 226)
ULTIMA_LIGHT = rgb(190, 246, 236)
IBEX_HIDE, IBEX_SHADE = rgb(150, 108, 74), rgb(118, 82, 56)
DONDO_SUIT, DONDO_SPOT, DONDO_MASK, DONDO_MASK_SHADE = rgb(232, 190, 62), rgb(38, 34, 30), rgb(196, 146, 92), rgb(150, 104, 62)
CARTRIDGE = rgb(206, 168, 92)
# Lilynette's pale green hair and its strands, and her rose eye.
LILYNETTE_HAIR, LILYNETTE_HAIR_SHADE, LILYNETTE_EYE = rgb(188, 226, 166), rgb(156, 202, 136), rgb(222, 120, 150)
# A Shinigami on duty's warm skin and short dark hair.
DUTY_SKIN = rgb(222, 184, 150)
DUTY_HAIR = rgb(44, 34, 30)
# The four faces of the divisions' officers: fair skin and black hair, brown and brown, tan and grey, pale and auburn.
OFFICER_SKINS = [rgb(236, 204, 176), rgb(164, 118, 84), rgb(204, 160, 122), rgb(240, 214, 194)]
OFFICER_HAIR = [rgb(26, 24, 30), rgb(58, 38, 26), rgb(136, 136, 140), rgb(118, 58, 36)]
# Yamamoto: an old man's weathered skin and paler scars, and his white beard and brows with their grey strands.
YAMAMOTO_SKIN, YAMAMOTO_SCAR = rgb(206, 164, 132), rgb(232, 200, 178)
YAMAMOTO_BEARD, YAMAMOTO_STRAND = rgb(238, 236, 230), rgb(200, 198, 194)
# Kyōraku's tanned skin and brown hair, and Ukitake's pale skin, white hair and darker brows.
KYORAKU_SKIN, KYORAKU_HAIR = rgb(222, 176, 138), rgb(78, 52, 38)
UKITAKE_SKIN, UKITAKE_HAIR, UKITAKE_BROW = rgb(244, 222, 204), rgb(242, 242, 240), rgb(124, 114, 110)
UKITAKE_SHINE = rgb(214, 214, 218)
# Those who lead the divisions, each its skin, hair, the light on it, and eyes.
SOI_FON_LOOK = rgb(238, 206, 180), rgb(34, 38, 72), rgb(62, 70, 116), rgb(110, 114, 132)
KIRA_LOOK = rgb(242, 218, 198), rgb(226, 200, 112), rgb(246, 228, 158), rgb(108, 146, 184)
UNOHANA_LOOK = rgb(244, 220, 202), rgb(26, 24, 32), rgb(56, 54, 74), rgb(60, 74, 130)
HINAMORI_LOOK = rgb(244, 214, 190), rgb(48, 34, 34), rgb(84, 62, 60), rgb(108, 68, 40)
BYAKUYA_LOOK = rgb(242, 220, 206), rgb(24, 22, 30), rgb(58, 56, 76), rgb(96, 98, 118)
KYORAKU_LOOK = KYORAKU_SKIN, KYORAKU_HAIR, rgb(112, 78, 58), rgb(74, 60, 52)
HISAGI_LOOK = rgb(230, 194, 166), rgb(28, 28, 34), rgb(66, 68, 80), rgb(70, 70, 80)
HITSUGAYA_LOOK = rgb(236, 200, 172), rgb(240, 242, 246), rgb(202, 212, 224), rgb(46, 168, 168)
ZARAKI_LOOK = rgb(212, 170, 138), rgb(30, 28, 32), rgb(64, 62, 72), rgb(120, 140, 70)
MAYURI_LOOK = rgb(236, 236, 236), rgb(40, 42, 58), rgb(76, 80, 108), rgb(214, 176, 60)
UKITAKE_LOOK = UKITAKE_SKIN, UKITAKE_HAIR, UKITAKE_SHINE, rgb(98, 70, 50)
WOLF_FUR, WOLF_LIGHT, WOLF_DARK, WOLF_EYE = rgb(156, 98, 58), rgb(206, 158, 110), rgb(108, 64, 40), rgb(226, 180, 60)
CAPTAIN_WHITE, CAPTAIN_WHITE_SHADE, CAPTAIN_GOLD, CAPTAIN_IRON = rgb(238, 236, 228), rgb(200, 198, 194), rgb(214, 176, 74), rgb(94, 100, 116)
KIMONO_PINK, KIMONO_FLOWER, KIMONO_LINING = rgb(226, 138, 164), rgb(250, 222, 230), rgb(150, 62, 92)
SCAR, FACE_BAND, FACE_INK = rgb(186, 112, 98), rgb(92, 130, 178), rgb(36, 34, 40)
# Kisuke Urahara: fair skin, pale hair, a dark green coat over a darker robe, wooden sandals, and the green and white
# striped bucket hat the reference notes give him.
URAHARA_SKIN = rgb(232, 200, 170)
URAHARA_HAIR = rgb(222, 204, 150)
URAHARA_COAT = rgb(46, 90, 58)
URAHARA_ROBE = rgb(40, 44, 40)
URAHARA_GETA = rgb(120, 84, 50)
URAHARA_HAT_GREEN = rgb(46, 110, 64)
URAHARA_HAT_WHITE = rgb(237, 237, 224)
# The Tenshintai: a life-sized doll of pale cloth, stitched with dark seams, its head blank.
SOUL_CANDY_WHITE = rgb(244, 244, 248)
SOUL_CANDY_PINK = rgb(240, 132, 172)
SOUL_CANDY_SHADE = rgb(206, 98, 140)
SOUL_CANDY_GREEN = rgb(96, 190, 110)
# A gigai, folded: a body's skin in a plain wrap tied with cord.
GIGAI_SKIN = rgb(232, 190, 156)
GIGAI_HAIR = rgb(58, 44, 40)
GIGAI_WRAP = rgb(150, 168, 186)
GIGAI_WRAP_SHADE = rgb(118, 134, 152)
GIGAI_CORD = rgb(70, 60, 54)
# A Substitute's badge: a five-sided plate of dark wood with a pale skull on it.
DAIKOSHO_WOOD = rgb(112, 74, 44)
DAIKOSHO_EDGE = rgb(74, 46, 26)
DAIKOSHO_SKULL = rgb(236, 230, 214)
TENSHINTAI_CLOTH = rgb(214, 204, 184)
TENSHINTAI_SHADE = rgb(184, 172, 150)
TENSHINTAI_SEAM = rgb(92, 80, 70)
# The gatekeepers, by gate in the plan's order (GateState.NAMES): Kaiwan, Higonyūdō, Jidanbō and Danzōmaru.
GATE_KEEPER_SKIN, GATE_KEEPER_HAIR = rgb(196, 150, 112), rgb(40, 30, 26)
GATE_NAMES = ("shoryumon", "shuwaimon", "hakutomon", "kokuryomon")
# Each keeper's robe and sash.
GATE_KEEPER_ROBES = ((rgb(58, 92, 128), rgb(214, 196, 140)), (rgb(140, 52, 44), rgb(60, 44, 36)),
                     (rgb(232, 228, 214), rgb(52, 48, 60)), (rgb(36, 34, 40), rgb(150, 120, 70)))
# The Caja Negación: a slate cube, lit from above and its left, seamed in Negación's pale gold.
CAJA_FACE = rgb(0x3A, 0x3D, 0x48)
CAJA_SIDE = rgb(0x2A, 0x2C, 0x35)
CAJA_TOP = rgb(0x4A, 0x4E, 0x5A)
CAJA_SEAM = rgb(0xFF, 0xF2, 0xB0)  # Negación's pale gold
# The later arts: Letzt Stil's pale gold, Ginrei Kojaku's silver-blue, Vollständig's halo and its
# translucent wings, the cloud of a Gintō spell, and the Sanrei Glove's blue cuff.
LETZT = rgb(255, 214, 160)
LETZT_CORE = rgb(255, 246, 228)
LETZT_EDGE = rgb(240, 150, 70)
GINREI = rgb(214, 226, 255)
GINREI_EDGE = rgb(140, 160, 230)
HALO = rgb(255, 232, 150)
WING = (236, 244, 255, 200)
WING_EDGE = (150, 196, 255, 235)
CLOUD = (200, 232, 255, 110)
CLOUD_EDGE = (110, 170, 230, 220)
GLOVE_CUFF = QUINCY_BLUE
# A Visored's inner Hollow: its host's white double, with a Hollow's black eyes and yellow irises.
INNER_SKIN = rgb(232, 234, 238)
INNER_ROBE = rgb(208, 210, 216)
HOLLOW_IRIS = rgb(236, 200, 40)
# Zangetsu drawn out: a weathered old man's skin, grey at the jaw, and his shirt, which is the mod's own.
ZANGETSU_SKIN = rgb(206, 172, 140)
ZANGETSU_STUBBLE = rgb(126, 116, 106)
ZANGETSU_SHIRT = rgb(84, 80, 88)
# Zabimaru drawn out: the baboon's bare face, and its dark hands and feet; its fur is Hihiō Zabimaru's mane.
ZABIMARU_FACE = rgb(196, 110, 100)
ZABIMARU_PAW = rgb(70, 30, 30)
# Sekkiseki, the Seireiheki's stone: pale grey, faintly flecked, with darker joints.
SEKKISEKI = rgb(222, 222, 214)
SEKKISEKI_FLECK = rgb(204, 204, 197)
SEKKISEKI_SEAM = rgb(176, 176, 170)
# The Kōryū, the Dangai's current: translucent violet with brighter streaks wavering up it, flecked with light.
KORYU = (112, 64, 196, 120)
KORYU_STREAK = (176, 132, 255, 170)
KORYU_GLINT = (226, 208, 255, 200)
# Hueco Mundo's white sand, its sandstone and Hueco quartz: bone white, the sand a shade warm and the quartz a shade
# cold, so the two read apart.
WHITE_SAND = rgb(236, 234, 226)
WHITE_SAND_GRAIN = rgb(218, 215, 204)
WHITE_SAND_GLINT = rgb(248, 247, 243)
WHITE_SANDSTONE = rgb(226, 223, 212)
WHITE_SANDSTONE_BAND = rgb(208, 204, 191)
HUECO_QUARTZ = rgb(240, 241, 238)
HUECO_QUARTZ_GRAIN = rgb(218, 220, 218)
HUECO_QUARTZ_SEAM = rgb(196, 198, 196)
# Las Noches' stone and tiles, a cold white brighter than the sand, the sandstone, Hueco quartz and plaster, so the
# fortress reads apart from the ground it stands on; and its dark band.
LAS_NOCHES = rgb(246, 247, 250)
LAS_NOCHES_GRAIN = rgb(234, 236, 241)
LAS_NOCHES_LIT = rgb(253, 253, 254)
LAS_NOCHES_SEAM = rgb(210, 213, 221)
# Hell's rock, its shade, its red grain and its cracks; and the black iron of its chains.
HELL_ROCK = rgb(38, 28, 30)
HELL_ROCK_SHADE = rgb(30, 21, 24)
HELL_ROCK_GRAIN = rgb(58, 30, 31)
HELL_ROCK_CRACK = rgb(76, 28, 26)
BLACK_IRON = rgb(34, 33, 38)
BLACK_IRON_GRAIN = rgb(42, 41, 47)
BLACK_IRON_LIT = rgb(64, 62, 70)
BLACK_IRON_RUST = rgb(72, 40, 32)
CHAIN_IRON = rgb(50, 48, 55)
LAS_NOCHES_TRIM = rgb(38, 38, 44)
LAS_NOCHES_TRIM_GRAIN = rgb(48, 48, 55)
# Las Noches' sky, the clear day blue that lines the dome, with a paler haze and a near-white wisp.
LAS_NOCHES_SKY = rgb(122, 172, 230)
LAS_NOCHES_SKY_HAZE = rgb(136, 184, 236)
LAS_NOCHES_SKY_WISP = rgb(176, 208, 244)
# Seireitei's building blocks: white plaster; black plaster, a dark grey; and blue-grey fired roof tiles.
PLASTER = rgb(240, 238, 230)
PLASTER_GRAIN = rgb(230, 228, 219)
BLACK_PLASTER = rgb(58, 58, 63)
BLACK_PLASTER_GRAIN = rgb(67, 67, 72)
ROOF_TILE = rgb(80, 87, 99)
ROOF_TILE_RIDGE = rgb(106, 113, 126)
ROOF_TILE_SHADOW = rgb(48, 52, 62)
# Shōji, see-through paper on a dark wooden lattice; and tatami, woven straw with a dark cloth edge.
SHOJI_PAPER = (238, 234, 220, 214)
SHOJI_FRAME = rgb(74, 56, 40)
SHOJI_PANEL = rgb(98, 76, 56)
TATAMI = rgb(198, 192, 124)
TATAMI_WEAVE = rgb(178, 172, 106)
TATAMI_EDGE = rgb(40, 44, 42)
# The division banner: white cloth hung from a dark wooden rod, its division's glyph in black ink.
BANNER_CLOTH = rgb(242, 240, 234)
BANNER_INK = rgb(26, 24, 28)
BANNER_ROD = rgb(62, 46, 34)
# A lieutenant's badge: a plate of pale wood, its number in the banners' ink, on a band of undyed cloth.
BADGE_WOOD = rgb(226, 202, 156)
BADGE_GRAIN = rgb(212, 184, 134)
BADGE_EDGE = rgb(158, 124, 80)
BADGE_BAND = rgb(222, 216, 200)
BADGE_FOLD = rgb(172, 164, 146)
# A captain's haori: white, its emblem in the banners' ink, and lined plain grey for all, as no source gives us colours.
HAORI_WHITE = rgb(244, 243, 240)
HAORI_FOLD = rgb(208, 208, 212)
HAORI_LINING = rgb(142, 142, 148)
# The great gates, faced in Sekkiseki and banded in dark iron.
GATE_IRON = rgb(50, 50, 56)
GATE_STUD = rgb(98, 98, 106)
# The wickets, dark oak boards strapped in the gates' iron.
WICKET_WOOD = rgb(68, 48, 32)
WICKET_JOINT = rgb(48, 34, 24)


class Canvas:
    def __init__(self, width, height):
        self.width = width
        self.height = height
        self.rows = [[CLEAR] * width for _ in range(height)]

    def put(self, x, y, colour):
        if 0 <= x < self.width and 0 <= y < self.height:
            self.rows[y][x] = colour

    def rect(self, x0, y0, x1, y1, colour):
        """Fills x0 <= x < x1, y0 <= y < y1."""
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.put(x, y, colour)

    def get(self, x, y):
        return self.rows[y][x] if 0 <= x < self.width and 0 <= y < self.height else CLEAR


# Entity models wrap each box in a net laid out from its texture offset (u, v), for a box w wide,
# h high and d deep. Seen from in front of the creature, "right" is the creature's own right.
def faces(u, v, w, h, d):
    """The six faces of a model box's net as (x0, y0, x1, y1) rectangles, ends exclusive."""
    return [
        (u + d, v, u + d + w, v + d),                    # top: the row nearest v + d is the front edge
        (u + d + w, v, u + d + 2 * w, v + d),            # bottom
        (u, v + d, u + d, v + d + h),                    # right: the column nearest u + d is the front edge
        (u + d, v + d, u + d + w, v + d + h),            # front
        (u + d + w, v + d, u + 2 * d + w, v + d + h),    # left: the column nearest u + d + w is the front edge
        (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),  # back
    ]


def box(c, u, v, w, h, d, colour):
    """Paints every face of a model box's net."""
    for x0, y0, x1, y1 in faces(u, v, w, h, d):
        c.rect(x0, y0, x1, y1, colour)


def paint_where(c, rects, colour, test):
    """Paints the pixels of these rectangles that pass test(x, y)."""
    for x0, y0, x1, y1 in rects:
        for y in range(y0, y1):
            for x in range(x0, x1):
                if test(x, y):
                    c.put(x, y, colour)


def mottle(c, x0, y0, x1, y1, colour, every, seed=0):
    """Scatters colour over the opaque pixels of a rectangle, in a fixed pattern."""
    paint_where(c, [(x0, y0, x1, y1)], colour,
                lambda x, y: (x * 7 + y * 13 + seed) % every == 0 and c.get(x, y)[3] != 0)


def line(c, x0, y0, x1, y1, colour):
    """A straight line of pixels between two points, both included."""
    steps = max(abs(x1 - x0), abs(y1 - y0), 1)
    for i in range(steps + 1):
        # Rounds half up, in integers, so the line is the same everywhere.
        x = x0 + ((x1 - x0) * 2 * i + steps) // (2 * steps)
        y = y0 + ((y1 - y0) * 2 * i + steps) // (2 * steps)
        c.put(x, y, colour)


def crack(c, points):
    """A crack along straight segments between the points, and the two pixels after the last one, on
    its row, chipped out."""
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        line(c, x0, y0, x1, y1, CRACK)
    x, y = points[-1]
    c.put(x + 1, y, CLEAR)
    c.put(x + 2, y, CLEAR)


def cracked(base, points):
    """A drawing function for the cracked version of a mask."""
    def draw():
        c = base()
        crack(c, points)
        return c
    draw.__name__ = base.__name__ + "_cracked"
    return draw


def recoloured(base, mapping, name=None):
    """A drawing function for base with each colour that is a key of mapping swapped for its value, in
    one pass, so a swap never feeds another. Named after the base unless given a name."""
    def draw():
        c = base()
        for y in range(c.height):
            for x in range(c.width):
                colour = c.get(x, y)
                if colour in mapping:
                    c.put(x, y, mapping[colour])
        return c
    draw.__name__ = name or base.__name__ + "_recoloured"
    return draw


def asauchi():
    c = Canvas(16, 16)
    for i in range(11):
        x, y = 5 + i, 10 - i
        c.put(x, y, STEEL)
        c.put(x - 1, y, SHADE if i < 10 else CLEAR)
        c.put(x, y + 1, EDGE if i < 10 else CLEAR)
    c.put(15, 0, EDGE)
    for x, y in [(3, 10), (4, 11), (5, 12), (4, 9), (6, 11), (3, 11), (5, 11)]:
        c.put(x, y, GUARD)
    for i in range(4):
        x, y = 3 - i, 12 + i
        c.put(x, y, WRAP)
        c.put(x + 1, y, WRAP if i < 3 else CLEAR)
        if i % 2 == 0:
            c.put(x, y, DIAMOND)
    c.put(0, 15, GUARD)
    return c


def zangetsu():
    """Zangetsu in Shikai: a broad cleaver with no guard, its hilt wrapped in white cloth that trails off."""
    c = Canvas(32, 32)
    for i in range(22):
        x, y = 9 + i, 22 - i
        width = min(6, 22 - i)  # the edge side slants in over the last five steps
        for w in range(width):
            colour = CLEAVER_BACK if w == 0 else CLEAVER_EDGE if w == width - 1 else CLEAVER_SHADE if w == 1 else CLEAVER
            c.put(x + w // 2, y + (w + 1) // 2, colour)
    for px in range(3, 10):
        c.put(px, 33 - px, CLOTH if px % 2 == 0 else CLOTH_SHADE)
        c.put(px, 34 - px, CLOTH_SHADE if px % 2 == 0 else CLOTH)
    for k, (x, y) in enumerate([(2, 30), (1, 30), (0, 29), (0, 28), (1, 27), (1, 26), (0, 25)]):
        c.put(x, y, CLOTH if k % 2 == 0 else CLOTH_SHADE)
    return c


def zabimaru():
    """Zabimaru sealed: the Asauchi's shape with a red-wrapped hilt and a bronze guard."""
    c = asauchi()
    for y in range(16):
        for x in range(16):
            colour = c.get(x, y)
            if colour == WRAP:
                c.put(x, y, ZABI_WRAP)
            elif colour == DIAMOND:
                c.put(x, y, ZABI_WRAP_DARK)
            elif colour == GUARD:
                c.put(x, y, BRONZE)
    return c


def zabimaru_shikai():
    """Zabimaru in Shikai: a longer blade in six segments with a fang on each, the hilt still wrapped red."""
    c = Canvas(32, 32)
    for i in range(24):
        if i % 4 == 3:
            continue  # the gap between two segments
        x, y = 7 + i, 24 - i
        for w in range(3):
            c.put(x + w // 2, y + (w + 1) // 2, SHADE if w == 0 else STEEL if w == 1 else EDGE)
        if i % 4 == 0:
            c.put(x + 1, y + 2, TOOTH)
    for px in range(1, 7):
        c.put(px, 31 - px, ZABI_WRAP if px % 2 else ZABI_WRAP_DARK)
        c.put(px, 32 - px, ZABI_WRAP_DARK if px % 2 else ZABI_WRAP)
    for x, y in [(4, 23), (5, 24), (7, 26), (8, 27)]:
        c.put(x, y, BRONZE)
    return c


def senbonzakura(released=False):
    """Senbonzakura: the Asauchi with a lavender hilt and an open bronze guard; released, that hilt and a few petals."""
    c = recoloured(asauchi, {WRAP: SENBONZAKURA_WRAP, GUARD: BRONZE})()
    if released:
        c = recoloured(lambda: c, {STEEL: CLEAR, SHADE: CLEAR, EDGE: CLEAR}, "hilt")()
        for x, y in [(6, 9), (9, 9), (8, 6), (11, 7), (12, 3), (14, 5)]:
            c.put(x, y, rgb(250, 240, 246))
    c.put(3, 11, CLEAR)
    c.put(5, 11, CLEAR)
    return c


def senbonzakura_kageyoshi():
    """Senbonzakura Kageyoshi, whose blade no hand holds: a crescent of petals turning in the air, for its slot alone."""
    c = Canvas(16, 16)
    for i, (x, y) in enumerate([(9, 1), (6, 2), (12, 3), (4, 4), (7, 5), (2, 7), (5, 8), (3, 10), (8, 10), (5, 12),
                                (8, 13), (11, 12), (13, 10), (11, 14)]):
        line(c, x, y, x + 1, y + i % 2, SENBONZAKURA_WRAP if i % 5 == 4 else rgb(250, 240, 246))
    return c


def hyorinmaru(released=False):
    """Hyōrinmaru: the Asauchi with a light blue hilt, its guard a bronze star of four points; released, a longer blade of
    steel-blue, and from the end of the grip a chain to a crescent of ice."""
    if released:
        c = Canvas(32, 32)
        for x0, y0, x1, y1, colour in [
                (10, 20, 30, 0, HYORIN_WRAP_DARK), (11, 20, 31, 0, HYORIN_STEEL), (11, 21, 30, 2, ICE),
                (3, 28, 8, 23, HYORIN_WRAP), (4, 28, 9, 23, HYORIN_WRAP_DARK), (3, 29, 6, 31, CHAIN),
                (7, 31, 17, 25, CHAIN_LIGHT), (18, 21, 20, 24, ICE), (20, 24, 17, 28, ICE), (17, 21, 19, 24, HYORIN_STEEL),
                (19, 24, 16, 28, HYORIN_STEEL)]:
            line(c, x0, y0, x1, y1, colour)
        x, y, long = 9, 22, 3
    else:
        c = recoloured(asauchi, {WRAP: HYORIN_WRAP, DIAMOND: HYORIN_WRAP_DARK, GUARD: CLEAR})()
        c.put(0, 15, BRONZE)
        x, y, long = 4, 11, 2
    line(c, x - long, y, x + long, y, BRONZE)
    line(c, x, y - long, x, y + long, BRONZE)
    c.put(x, y, EDGE)
    return c


def daiguren_hyorinmaru():
    """Daiguren Hyōrinmaru: the released blade out of the open jaws of a dragon's head of ice, over its guard and grip."""
    c = hyorinmaru(True)
    for y in range(32):
        for x in range(32):
            along, off = x + 31 - y, x - 31 + y  # from the end of the grip to the point, and below the blade or above it
            top, far = (6, 36) if off < 0 else (5, 32)
            deep = top if along < 24 else top - (along - 24) // 3
            if 10 <= along <= far and abs(off) <= deep and (along < 24 or abs(off) > 1):
                c.put(x, y, HYORIN_STEEL if abs(off) == deep or along < 12 else ICE)
    line(c, 7, 17, 2, 14, HYORIN_WRAP_DARK)  # Two horns, swept back, and an eye.
    line(c, 10, 14, 5, 9, HYORIN_WRAP_DARK)
    c.put(9, 17, HYORIN_WRAP_DARK)
    return c


def sode_no_shirayuki(released=False):
    """Sode no Shirayuki: the Asauchi, its hilt red-brown, its guard square; released, white, a ring and a long ribbon."""
    if not released:
        c = recoloured(asauchi, {WRAP: SHIRAYUKI_WRAP, DIAMOND: SHIRAYUKI_WRAP_DARK, GUARD: SHIRAYUKI_GUARD})()
        c.put(3, 9, SHIRAYUKI_GUARD)
        c.put(6, 12, SHIRAYUKI_GUARD)
        return c
    c = Canvas(32, 32)
    for x0, y0, x1, y1, colour in [
            (11, 20, 31, 0, SNOW), (11, 21, 30, 2, ICE), (3, 28, 8, 23, SNOW),
            (4, 28, 9, 23, ICE), (3, 29, 6, 31, SNOW), (7, 31, 11, 29, ICE), (12, 28, 15, 29, SNOW),
            (16, 30, 20, 30, ICE), (21, 29, 24, 26, SNOW), (25, 26, 28, 27, ICE)]:
        line(c, x0, y0, x1, y1, colour)
    for x, y in [(8, 19), (9, 19), (10, 20), (7, 20), (7, 21), (11, 21), (12, 22), (12, 23), (11, 24), (10, 24), (9, 23)]:
        c.put(x, y, SNOW if x + y < 31 else ICE)
    return c


def hakka_no_togame():
    """Hakka no Togame: her blade gone clear as ice between two bright edges, its guard a star of frost, and no ribbon."""
    c = Canvas(32, 32)
    for x0, y0, x1, y1, colour in [
            (10, 20, 30, 0, SNOW), (11, 20, 31, 0, ICE[:3] + (120,)), (11, 21, 31, 1, ICE[:3] + (120,)),
            (12, 21, 31, 2, SHIRAYUKI_FOLD), (3, 28, 8, 23, SNOW), (4, 28, 9, 23, ICE), (6, 19, 13, 26, SHIRAYUKI_FOLD),
            (9, 18, 9, 27, SNOW), (5, 22, 14, 22, SNOW)]:
        line(c, x0, y0, x1, y1, colour)
    return c


def suzumebachi(released=False):
    """Suzumebachi: a short blade with an amber hilt and a black guard; released, a fitting striped black and gold over the
    back of the hand, and one long sting."""
    c = recoloured(asauchi, {WRAP: HORNET, DIAMOND: HORNET_DARK, GUARD: HORNET_BLACK})()
    for x in range(12, 16):
        for y in range(5):
            c.put(x, y, CLEAR)
    if released:
        c = Canvas(16, 16)
        for y in range(16):
            for x in range(16):
                along, across = x + 15 - y, x - 15 + y  # from the wrist to the sting's tip, and to its under side
                broad = 2 if along < 6 else 1 if along < 9 else min(4, (20 - along) // 2)
                if along >= 18 and across in (0, 1):
                    c.put(x, y, EDGE if along == 30 else HORNET if across == 0 else HORNET_DARK)
                elif 3 <= along < 18 and abs(across) <= broad:
                    c.put(x, y, HORNET if along // 2 % 2 and abs(across) < broad else HORNET_BLACK)
    return c


def nejibana_sealed():
    """Nejibana sealed: the Asauchi with a sea-green hilt and a silver guard, and a cord hanging from its end."""
    c = recoloured(asauchi, {WRAP: NEJIBANA_WRAP, DIAMOND: NEJIBANA_TASSEL, GUARD: PANTERA_GUARD})()
    for x, y in [(1, 15), (2, 15), (3, 14), (4, 14), (5, 15)]:
        c.put(x, y, NEJIBANA_TASSEL)
    return c


def nejibana():
    """Nejibana released: a long dark blue shaft to a trident's head, the middle prong the longest, and a tassel below."""
    c = Canvas(32, 32)
    line(c, 1, 31, 20, 12, NEJIBANA_SHAFT_SHADE)
    line(c, 1, 30, 20, 11, NEJIBANA_SHAFT)
    line(c, 16, 8, 23, 15, SHADE)                  # the bar the three prongs stand on
    line(c, 16, 7, 24, 15, STEEL)
    for x, y, long in [(16, 7, 7), (20, 11, 11), (24, 15, 7)]:
        line(c, x, y + 1, x + long - 1, y - long + 2, STEEL)
        line(c, x, y, x + long - 1, y - long + 1, EDGE)
    for x, y in [(16, 14), (15, 14), (15, 13), (14, 12), (14, 11), (13, 10), (17, 16), (18, 17)]:
        c.put(x, y, NEJIBANA_TASSEL)
    return c


def haineko(released=False):
    """Haineko: the Asauchi with a dark red hilt and a round iron guard; released, that hilt and a curl of ash off it."""
    c = recoloured(asauchi, {WRAP: HAINEKO_WRAP, GUARD: HAINEKO_GUARD})()
    if released:
        c = recoloured(lambda: c, {STEEL: CLEAR, SHADE: CLEAR, EDGE: CLEAR}, "hilt")()
        for i, (x, y) in enumerate([(6, 10), (7, 9), (8, 9), (9, 8), (10, 7), (10, 6), (10, 5), (9, 4), (8, 4), (7, 5),
                                    (7, 6), (8, 7), (12, 4), (13, 6), (12, 1), (14, 3)]):
            c.put(x, y, HAINEKO_ASH[i % 3])
    return c


def wabisuke(released=False):
    """Wabisuke: the Asauchi with a hilt of dark cord and an iron guard; released, its blade turns at the end, twice and
    squarely, into a hook that points back at the hilt."""
    c = recoloured(asauchi, {WRAP: WABISUKE_CORD, DIAMOND: WABISUKE_KNOT, GUARD: WABISUKE_KNOT})()
    if released:
        c.rect(9, 0, 16, 7, CLEAR)
        line(c, 9, 5, 11, 3, SHADE)
        line(c, 9, 6, 11, 4, STEEL)
        line(c, 11, 2, 15, 6, STEEL)
        line(c, 11, 3, 14, 6, SHADE)
        line(c, 15, 7, 12, 10, EDGE)
        line(c, 14, 7, 12, 9, STEEL)
    return c


def shinso(released=False):
    """Shinsō: a short sword with a light blue hilt, its guard two hooks turned from each other; released, the same with a
    blade gone white, and a thread of light on out of its point."""
    c = recoloured(asauchi, {WRAP: SHINSO_WRAP, DIAMOND: SHINSO_WRAP_DARK, GUARD: SHINSO_GUARD})()
    c.rect(11, 0, 16, 5, CLEAR)
    for x, y in [(4, 8), (7, 11)]:
        c.put(x, y, SHINSO_GUARD)
    for x, y in [(3, 10), (5, 12)]:
        c.put(x, y, CLEAR)
    if released:
        c = recoloured(lambda: c, {STEEL: SHINSO_GLEAM, SHADE: EDGE, EDGE: SHINSO_GLEAM}, "gleam")()
        line(c, 11, 4, 15, 0, SHINSO_GLEAM)
    return c


def kamishini_no_yari():
    """Kamishini no Yari: Shinsō as it is released, for his Bankai keeps its shape, with a green cast on the blade's back,
    after what is in it."""
    return recoloured(lambda: shinso(True), {EDGE: KAMISHINI_CAST}, "cast")()


def tobiume(released=False):
    """Tobiume: a sword with a hilt the pink of plum blossom and a bronze guard; released, a straight blade, pale rose along
    the edge, with a short prong out of either side a third of the way up, and another, higher, on the one side."""
    c = recoloured(asauchi, {WRAP: TOBIUME_WRAP, DIAMOND: TOBIUME_WRAP_DARK, GUARD: BRONZE})()
    if released:
        c = recoloured(lambda: c, {EDGE: TOBIUME_ROSE}, "rose")()
        for x, y in ((6, 7), (6, 6), (9, 9), (10, 9), (9, 4), (9, 3)):
            c.put(x, y, STEEL)
        for x, y in ((6, 5), (11, 9), (9, 2)):
            c.put(x, y, TOBIUME_EMBER)
    return c


def ashisogi_jizo(released=False):
    """Ashisogi Jizō: the Asauchi with a hilt the green of old bronze and a bright gold guard; released, a gold trident whose
    three blades each bend their own way, out of the brow of a baby's face with its eyes shut."""
    if not released:
        return recoloured(asauchi, {WRAP: JIZO_WRAP, DIAMOND: JIZO_WRAP_DARK, GUARD: JIZO_GOLD})()
    c = Canvas(32, 32)
    for i in range(9):
        c.put(1 + i, 30 - i, JIZO_WRAP)
        c.put(2 + i, 30 - i, JIZO_WRAP if i % 3 else JIZO_WRAP_DARK)
    # The three blades, each a crooked line two pixels broad, bright along its upper side.
    for points in ([(14, 13), (12, 9), (15, 5), (13, 1)], [(17, 14), (20, 12), (22, 7), (25, 6), (30, 1)],
                   [(18, 17), (22, 19), (26, 16), (30, 18)]):
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            line(c, x0 + 1, y0 + 1, x1 + 1, y1 + 1, JIZO_GOLD_DARK)
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            line(c, x0 + 1, y0, x1 + 1, y1, JIZO_GOLD)
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            line(c, x0, y0, x1, y1, JIZO_GOLD_LIGHT)
    for y in range(13, 24):  # The face: round, its eyes two dark lines, its mouth a violet one.
        for x in range(8, 19):
            away = (x - 13) ** 2 + (y - 18) ** 2
            if away <= 27:
                c.put(x, y, JIZO_GOLD_DARK if away > 20 else JIZO_GOLD_LIGHT if x + y < 28 else JIZO_GOLD)
    for x, y in [(10, 17), (11, 18), (15, 18), (16, 17)]:
        c.put(x, y, SHADE)
    for x in (12, 13, 14):
        c.put(x, 21, JIZO_POISON)
    return c


def konjiki_ashisogi_jizo():
    """Konjiki Ashisogi Jizō's blade: the trident still, its gold gone violet with the poison its Bankai breathes."""
    return recoloured(lambda: ashisogi_jizo(True), {JIZO_GOLD_DARK: JIZO_POISON_DARK, JIZO_GOLD: JIZO_POISON}, "konjiki")()


def ryujin_jakka(released=False):
    """Ryūjin Jakka: a plain sword with a dark purple hilt and an old bronze guard; released, no steel is left to see of it but
    a white-hot core, and tongues of flame go up off the whole length of it."""
    if not released:
        return recoloured(asauchi, {WRAP: RYUJIN_WRAP, DIAMOND: RYUJIN_WRAP_DARK, GUARD: RYUJIN_GUARD})()
    c = Canvas(32, 32)
    # Each tongue goes straight up from its place on the blade, red at the tip.
    for i, high in enumerate([3, 5, 4, 7, 5, 9, 6, 8, 11, 7, 9, 6, 8, 5, 7, 4, 5, 3]):
        x, y = 11 + i, 21 - i
        for up in range(high):
            share = up / high
            c.put(x, y - up, RYUJIN_YELLOW if share < 0.35 else RYUJIN_ORANGE if share < 0.7 else RYUJIN_RED)
        c.put(x + 1, y + 1, RYUJIN_ORANGE)
        c.put(x + 2, y + 1, RYUJIN_RED if i % 3 else CLEAR)
    line(c, 10, 22, 28, 4, RYUJIN_WHITE)
    line(c, 10, 23, 28, 5, RYUJIN_YELLOW)
    line(c, 6, 20, 12, 26, RYUJIN_GUARD)
    line(c, 7, 20, 12, 25, RYUJIN_GUARD)
    for i in range(8):
        c.put(1 + i, 31 - i, RYUJIN_WRAP_DARK if i % 3 == 1 else RYUJIN_WRAP)
        c.put(1 + i, 30 - i, RYUJIN_WRAP)
        c.put(2 + i, 31 - i, RYUJIN_WRAP_DARK)
    return c


def zanka_no_tachi():
    """Zanka no Tachi: the flames are gone, and the blade is a thin, notched thing burnt black, with a line of ember along the
    edge and an end that has crumbled to ash."""
    c = Canvas(32, 32)
    for i in range(18):
        x, y = 10 + i, 22 - i
        c.put(x, y, ZANKA_CHAR)
        c.put(x + 1, y, RYUJIN_RED if i % 5 else RYUJIN_YELLOW)
        if i % 4:                                               # the back, notched
            c.put(x, y - 1, ZANKA_CHAR_LIGHT)
    for x, y in ((28, 4), (28, 2), (30, 3), (29, 1)):
        c.put(x, y, ZANKA_ASH)
    line(c, 6, 20, 12, 26, RYUJIN_GUARD)
    line(c, 7, 20, 12, 25, RYUJIN_GUARD)
    for i in range(8):
        c.put(1 + i, 31 - i, RYUJIN_WRAP_DARK if i % 3 == 1 else RYUJIN_WRAP)
        c.put(1 + i, 30 - i, RYUJIN_WRAP)
        c.put(2 + i, 31 - i, RYUJIN_WRAP_DARK)
    return c


def curved(c, points, wide, tone, edge):
    """A blade that curves through a start, a bend and a point, as broad as this at its root and drawn out to nothing, with
    its edge along the inside of the bend."""
    (x0, y0), (x1, y1), (x2, y2) = points
    n = 48
    way = []
    for t in range(n + 1):
        s = n - t
        way.append((s * s * x0 + 2 * s * t * x1 + t * t * x2, s * s * y0 + 2 * s * t * y1 + t * t * y2, wide * s))
    for y in range(c.height):
        for x in range(c.width):
            near = [(x * n * n - px) ** 2 + (y * n * n - py) ** 2 for px, py, _ in way]
            i = min(range(n + 1), key=near.__getitem__)
            px, py, broad = way[i]
            reach = broad * n // 2 + n * n // 2
            if near[i] <= reach * reach:
                # Inside the bend is the side its chord lies on.
                a, b = way[max(0, i - 1)], way[min(n, i + 1)]
                side = (b[0] - a[0]) * (y * n * n - py) - (b[1] - a[1]) * (x * n * n - px)
                turn = (x1 - x0) * (y2 - y1) - (y1 - y0) * (x2 - x1)
                inner = side * turn > 0 or near[i] * 9 < reach * reach
                c.put(x, y, edge if inner else tone)


def kazeshini(released=False):
    """Kazeshini: a plain sword with a dark teal hilt and a steel guard; released, one of his two sickles: a short shaft with
    two blades on it that curve away from each other as a pinwheel's do, black at the back and bright along the edge."""
    if not released:
        return recoloured(asauchi, {WRAP: KAZESHINI_WRAP, DIAMOND: KAZESHINI_WRAP_DARK, GUARD: SHADE})()
    c = Canvas(32, 32)
    curved(c, [(20, 10), (13, 1), (2, 6)], 5, KAZESHINI_BLACK, EDGE)
    curved(c, [(18, 14), (30, 17), (27, 30)], 5, KAZESHINI_BLACK, EDGE)
    line(c, 2, 30, 21, 11, KAZESHINI_WRAP)
    line(c, 2, 29, 21, 10, KAZESHINI_WRAP_DARK)
    line(c, 3, 30, 22, 11, KAZESHINI_BLACK)
    for x, y in ((19, 12), (20, 11), (21, 10), (22, 9), (20, 12), (21, 11), (22, 10), (1, 31), (2, 31), (1, 30)):
        c.put(x, y, SHADE)
    return c


def fushi_no_kojo():
    """Fushi no Kōjō: the sickle gone black but for its very edge, with a length of dark chain wound along the shaft."""
    c = recoloured(lambda: kazeshini(True), {EDGE: KAZESHINI_IRON, KAZESHINI_WRAP: KAZESHINI_BLACK,
                                             KAZESHINI_WRAP_DARK: KAZESHINI_IRON}, "black")()
    curved(c, [(19, 9), (12, 2), (2, 7)], 1, SHADE, EDGE)
    curved(c, [(19, 15), (28, 18), (26, 30)], 1, SHADE, EDGE)
    for i in range(0, 18, 3):
        x, y = 2 + i, 29 - i
        c.rect(x, y, x + 3, y + 1, KAZESHINI_LINK)
        c.put(x + 1, y + 1, KAZESHINI_LINK)
    return c


def karamatsu_shinju():
    """Karamatsu Shinjū: the scimitar with the colour gone out of all of it but the tassel, and a white thread off its point."""
    c = recoloured(lambda: katen_kyokotsu(True), {KATEN_WRAP: KATEN_ASH, KATEN_WRAP_DARK: SHADE, KATEN_GOLD: SHADE,
                                                  STEEL: KATEN_ASH}, "ashen")()
    for i in range(12):
        c.put(28 - i, 2 + (i * i) // 14, EDGE)
    return c


def sogyo_no_kotowari(released=False):
    """Sōgyo no Kotowari: a plain sword with a crimson hilt and a bronze guard; released, one of its twin blades: straight and
    slender, blue along the edge, with a prong that turns back towards the hand, and a red cord with paper charms from the hilt."""
    if not released:
        return recoloured(asauchi, {WRAP: SOGYO_WRAP, DIAMOND: SOGYO_WRAP_DARK, GUARD: BRONZE})()
    c = Canvas(32, 32)
    line(c, 10, 21, 29, 2, STEEL)
    line(c, 10, 20, 28, 2, SHADE)
    line(c, 11, 21, 30, 2, SOGYO_BLUE)
    c.put(30, 1, EDGE)
    for x, y, colour in ((20, 13, STEEL), (21, 13, SOGYO_BLUE), (21, 14, STEEL), (22, 14, SOGYO_BLUE), (22, 15, STEEL),
                         (22, 16, STEEL), (23, 15, SOGYO_BLUE), (23, 16, SOGYO_BLUE), (22, 17, STEEL), (22, 18, EDGE)):
        c.put(x, y, colour)                                     # the prong
    line(c, 7, 20, 11, 24, BRONZE)
    line(c, 7, 19, 12, 24, BRONZE)
    for i in range(8):
        c.put(1 + i, 30 - i, SOGYO_WRAP_DARK if i % 3 == 1 else SOGYO_WRAP)
        c.put(2 + i, 30 - i, SOGYO_WRAP)
        c.put(2 + i, 31 - i, SOGYO_WRAP_DARK)
    for i in range(16):                                         # the cord, hanging in a bow, and its charms
        x, y = 3 + i, 31 - (15 - abs(2 * i - 15)) // 7
        c.put(x, y, SOGYO_WRAP)
        if i % 5 == 4:
            c.rect(x, y - 3, x + 2, y, SOGYO_PAPER)
            c.put(x, y - 2, SOGYO_WRAP)
    return c


def katen_kyokotsu(released=False):
    """Katen Kyōkotsu: a sword with a rose hilt and a gold guard; released, one of its two great scimitars: broad and black,
    curved, with a silver edge, and a red tassel from the end of the hilt."""
    if not released:
        return recoloured(asauchi, {WRAP: KATEN_WRAP, DIAMOND: KATEN_WRAP_DARK, GUARD: KATEN_GOLD})()
    c = Canvas(32, 32)
    for x, y in ((8, 22), (9, 21), (10, 20)):                   # the blade's root
        c.rect(x, y, x + 3, y + 3, KATEN_BLACK)
    curved(c, [(10, 21), (25, 20), (29, 2)], 8, KATEN_BLACK, KATEN_BLACK)
    n = 60
    for t in range(n + 1):                                      # the edge, along the outside of the bend
        s = t / n
        x = (1 - s) ** 2 * 12.5 + 2 * s * (1 - s) * 29.5 + s * s * 30
        y = (1 - s) ** 2 * 24.0 + 2 * s * (1 - s) * 22.0 + s * s * 1
        c.put(min(31, round(x)), round(y), EDGE)
        if t < n - 8:
            c.put(min(31, round(x - 0.8)), round(y - 0.8), STEEL)
    line(c, 6, 20, 11, 25, KATEN_GOLD)
    line(c, 6, 21, 10, 25, KATEN_GOLD)
    for i in range(7):
        c.put(2 + i, 29 - i, KATEN_WRAP_DARK if i % 3 == 1 else KATEN_WRAP)
        c.put(3 + i, 29 - i, KATEN_WRAP)
        c.put(3 + i, 30 - i, KATEN_WRAP_DARK)
    for x, y in ((1, 29), (0, 28), (0, 27), (1, 26), (0, 26), (1, 25), (1, 27)):
        c.put(x, y, KATEN_TASSEL)
    return c


def hozukimaru(released=False, split=False):
    """Hōzukimaru: a sword with a red hilt and a dark guard; released, a spear with a shaft of yellow wax wood in three
    lengths, a broad leaf of steel at its head and a red tassel at its end; split, the first length alone, and its chain."""
    if not released:
        return recoloured(asauchi, {WRAP: HOZUKI_RED, DIAMOND: HOZUKI_RED_DARK, GUARD: KAZESHINI_LINK})()
    c = Canvas(32, 32)
    long = 9 if split else 22
    line(c, 2, 29, 2 + long, 29 - long, HOZUKI_WOOD)
    line(c, 3, 29, 3 + long, 29 - long, HOZUKI_WOOD_DARK)
    for i in (0, 8, 16):                                        # the rings where it comes apart
        if i <= long:
            line(c, 1 + i, 28 - i, 3 + i, 30 - i, KAZESHINI_LINK)
    if split:
        for i in range(4):
            c.put(12 + 2 * i, 18 - i, KAZESHINI_LINK)
            c.put(13 + 2 * i, 18 - i, SHADE)
    else:
        for i, half in enumerate((1, 2, 2, 2, 1, 1, 0)):        # the head
            line(c, 24 + i - half, 7 - i - half, 24 + i + half, 7 - i + half, STEEL)
            line(c, 25 + i - half, 7 - i - half, 25 + i + half, 7 - i + half, EDGE)
        line(c, 23, 8, 30, 1, SHADE)
    for x, y in ((1, 30), (0, 30), (1, 31), (0, 29), (2, 31), (3, 31), (0, 28), (4, 31)):
        c.put(x, y, HOZUKI_RED if (x + y) % 2 else HOZUKI_RED_DARK)
    return c


def ryumon_hozukimaru(left=False):
    """Ryūmon Hōzukimaru's two smaller blades, no smaller than their bearer's arm: a broad sabre for the right hand, and for the
    left one with a crescent at its end, its horns forward. Red cord on the hilts, and chain from the ends of them."""
    c = Canvas(32, 32)
    line(c, 4, 27, 12, 19, HOZUKI_RED)
    line(c, 5, 27, 13, 19, HOZUKI_RED_DARK)
    for i in range(0, 8, 3):
        c.put(4 + i, 27 - i, HOZUKI_RED_DARK)
    for i in range(4):
        c.put(3 - i, 28 + i, KAZESHINI_LINK if i % 2 else KAZESHINI_IRON)
        c.put(4 - i, 28 + i, KAZESHINI_LINK if i % 2 else KAZESHINI_IRON)
    if left:
        line(c, 13, 18, 19, 12, RYUMON_IRON)
        line(c, 14, 18, 20, 12, STEEL)
        for y in range(32):
            for x in range(32):
                outer = (x - 21) ** 2 + (y - 10) ** 2           # a disc with one bitten out of it, towards the point
                inner = (x - 25) ** 2 + (y - 6) ** 2
                if outer <= 100 and inner > 72:
                    c.put(x, y, EDGE if inner <= 98 else SHADE if outer >= 82 else STEEL)
        line(c, 10, 18, 14, 22, KAZESHINI_LINK)
        return c
    curved(c, [(12, 20), (24, 17), (30, 1)], 12, STEEL, EDGE)
    line(c, 15, 21, 21, 18, SHADE)                              # the groove along it
    line(c, 21, 18, 26, 11, SHADE)
    line(c, 9, 17, 15, 23, KAZESHINI_LINK)
    line(c, 9, 18, 14, 23, KAZESHINI_IRON)
    return c


# The dragon on Ryūmon Hōzukimaru's axe, from its tail at the bottom to its head, as the turns of its back.
RYUMON_DRAGON = [(9, 25), (15, 27), (21, 25), (23, 21), (19, 18), (12, 18), (8, 15), (9, 11), (14, 9), (19, 10)]


def dragon(c, body, light):
    for (x0, y0), (x1, y1) in zip(RYUMON_DRAGON, RYUMON_DRAGON[1:]):
        line(c, x0, y0, x1, y1, body)
        line(c, x0, y0 + 1, x1, y1 + 1, body)
        line(c, x0 + 1, y0, x1 + 1, y1, body)
    for i, (x, y) in enumerate(RYUMON_DRAGON):                  # its scales
        c.put(x, y, light)
        if i % 2:
            c.put(x + 1, y - 1, body)
    c.rect(19, 9, 24, 13, body)                                 # its head, jaws open, horns back
    c.rect(22, 11, 24, 12, CLEAR if body == RYUMON_RED else RYUMON_IRON)
    for x, y in ((18, 8), (17, 7), (20, 8), (19, 7), (24, 9), (24, 12)):
        c.put(x, y, body)
    c.put(21, 10, light)


def ryumon_axe():
    """The great axe: a fan of dark iron as broad as a man's reach, steel along the round of it, a ring at its foot for the
    chain, and the dragon on it in grey."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            far = (x - 15.5) ** 2 + (y - 24) ** 2
            if y <= 29 and far <= 23.5 ** 2 and abs(x - 15.5) <= 4 + (30 - y) * 0.75 and (y <= 27 or abs(x - 15.5) < 6):
                c.put(x, y, EDGE if far > 22 ** 2 else STEEL if far > 19.5 ** 2 else RYUMON_IRON)
    mottle(c, 0, 0, 32, 32, SHADE, 19)
    dragon(c, RYUMON_GREY, SHADE)
    c.rect(13, 28, 19, 32, KAZESHINI_LINK)
    c.rect(15, 29, 17, 31, CLEAR)
    return c


def ryumon_crest():
    """What the dragon on it turns to."""
    c = Canvas(32, 32)
    dragon(c, RYUMON_RED, RYUMON_RED_LIGHT)
    return c


def tenken(released=False, bankai=False):
    """Tenken: a long sword with a grey hilt and a bronze guard; released, the same, its edge aglow; in Bankai the edge red
    and the guard black, as the giant's plate is."""
    base = {WRAP: TENKEN_WRAP, DIAMOND: TENKEN_WRAP_DARK, GUARD: MYOO_PLATE if bankai else BRONZE}
    if released:
        base[EDGE] = MYOO_LACE if bankai else TENKEN_GLOW
    return recoloured(asauchi, base)()


def plated(c, u, v, w, h, d, rows):
    """A box of black plate: laced with red every so many rows, a light upper edge to each plate, and rivets."""
    box(c, u, v, w, h, d, MYOO_PLATE)
    for y in range(h):
        for x in range(u, u + 2 * (w + d)):
            if y % rows == 0:
                c.put(x, v + d + y, MYOO_PLATE_LIGHT)
            elif y % rows == rows - 1:
                c.put(x, v + d + y, MYOO_LACE if x % 3 else MYOO_LACE_DARK)


def myoo():
    """Tenken's giant, 128 by 128: see MyooModel for where each part of him is."""
    c = Canvas(128, 128)
    box(c, 0, 0, 8, 8, 8, KATEN_BLACK)                          # the head, all shadow but for the mask
    c.rect(8, 10, 16, 16, MYOO_MASK)
    c.rect(9, 11, 11, 12, MYOO_EYE)
    c.rect(13, 11, 15, 12, MYOO_EYE)
    c.rect(11, 12, 13, 14, MYOO_LACE)                           # a long nose, a snarl and tusks
    c.rect(9, 14, 15, 15, KATEN_BLACK)
    c.put(9, 13, KATEN_BONE)
    c.put(14, 13, KATEN_BONE)
    for x in (10, 12, 14):
        c.put(x, 14, KATEN_BONE)
    box(c, 32, 0, 10, 5, 10, MYOO_PLATE)                        # the helmet: ribbed, with a bronze rim
    for x in range(32, 72):
        if x % 3 == 0:
            c.rect(x, 0, x + 1, 14, MYOO_PLATE_LIGHT)
        c.put(x, 14, BRONZE)
    c.rect(32, 0, 42, 10, CLEAR)
    c.rect(62, 0, 72, 10, CLEAR)
    plated(c, 72, 0, 12, 4, 9, 2)
    plated(c, 0, 16, 10, 13, 6, 4)                              # the breastplate, with a bronze sun on it
    c.rect(9, 24, 13, 28, BRONZE)
    c.rect(10, 25, 12, 27, MYOO_EYE)
    plated(c, 32, 16, 12, 7, 8, 3)
    c.rect(32, 24, 72, 25, BRONZE)
    plated(c, 72, 16, 5, 15, 5, 5)                              # an arm: plates, then cloth, then the fist
    c.rect(72, 28, 92, 31, MYOO_LACE_DARK)
    c.rect(72, 32, 92, 36, MYOO_PLATE_LIGHT)
    for x in range(72, 92, 2):
        c.put(x, 35, MYOO_PLATE)
    plated(c, 92, 16, 5, 12, 5, 6)
    c.rect(92, 31, 112, 33, KATEN_BLACK)
    plated(c, 0, 36, 2, 9, 7, 3)
    c.rect(0, 43, 18, 44, BRONZE)
    box(c, 20, 36, 4, 4, 1, BRONZE)
    box(c, 40, 40, 2, 4, 40, STEEL)                             # the sword: its edge below
    c.rect(40, 83, 124, 84, EDGE)
    c.rect(40, 80, 124, 81, SHADE)
    c.rect(82, 40, 84, 80, EDGE)
    c.rect(80, 40, 82, 80, SHADE)
    for x in range(14):                                         # the horns on the helmet, a pair, bronze
        high = 8 - min(abs(2 * x - 13), 13) * 8 // 14
        c.rect(x, 56 + (high if 3 <= x <= 10 else high // 2), x + 1, 56 + min(8, high + 3), BRONZE)
        c.rect(14 + x, 56 + (high if 3 <= x <= 10 else high // 2), 15 + x, 56 + min(8, high + 3), BRONZE)
    return c


def myoo_bare():
    """The giant with its armour cut away: dark red sinew, glowing where the plates were laced."""
    return recoloured(myoo, {MYOO_PLATE: MYOO_MASK, MYOO_PLATE_LIGHT: MYOO_LACE, MYOO_LACE: TENKEN_GLOW,
                             MYOO_LACE_DARK: RYUMON_RED, KATEN_BLACK: MYOO_LACE_DARK, MYOO_MASK: KATEN_BONE,
                             BRONZE: TENKEN_GLOW}, "myoo_bare")()


def suzumushi(released=False, dome=False):
    """Suzumushi: a sword with a pale violet hilt and a long silver guard; released, its edge shines, and a ring that rings
    as it is swung hangs from its back, near the guard; in Bankai it is as black as its dome but for the edge."""
    base = {WRAP: SUZUMUSHI_WRAP, DIAMOND: SUZUMUSHI_WRAP_DARK, GUARD: SUZUMUSHI_RING}
    if released:
        base[EDGE] = SUZUMUSHI_GLOW
    if dome:
        base.update({STEEL: SUZUMUSHI_NIGHT_LIGHT, SHADE: SUZUMUSHI_NIGHT})
    c = recoloured(asauchi, base)()
    c.put(2, 9, SUZUMUSHI_RING)
    c.put(6, 13, SUZUMUSHI_RING)
    if released:
        for x, y in ((7, 6), (6, 5), (7, 4), (8, 5)):
            c.put(x, y, SUZUMUSHI_RING)
    return c


def sakanade(released=False, spun=False, flower=False):
    """Sakanade: a sword with a green hilt; released, a slim straight blade cut off at a slant, five holes along it, its guard
    drawn up over its root, and a great ring at the end of its hilt. As it spins, the hand holds only the ring. In Bankai its
    tip is a ring too, as great as the one at its hilt, with an edge all round."""
    if not released:
        return recoloured(asauchi, {WRAP: SAKANADE_WRAP, DIAMOND: SAKANADE_WRAP_DARK, GUARD: SAKANADE_GOLD})()
    c = Canvas(32, 32)
    for y in range(22, 32):
        for x in range(10):
            off = ((x - 4.5) ** 2 + (y - 27.0) ** 2) ** 0.5
            if 2.6 <= off <= 4.4:
                c.put(x, y, SAKANADE_GOLD if x + y < 32 else SAKANADE_GOLD_DARK)
    if spun:
        return c
    for i in range(18):                                         # the blade, and the slant it ends in
        x, y = 12 + i, 19 - i
        c.put(x, y, STEEL)
        if i < 17:
            c.put(x - 1, y, SHADE)
            c.put(x, y + 1, EDGE)
    for i in range(4, 17, 3):
        c.put(12 + i, 19 - i, SAKANADE_SCENT)
    for i in range(3):                                          # the guard, which goes up over its root
        for x, y in ((12 + i, 19 - i), (11 + i, 19 - i), (12 + i, 20 - i)):
            c.put(x, y, SAKANADE_GOLD)
    for k in range(-3, 4):
        c.put(11 + k, 20 + k, SAKANADE_GOLD if k % 2 else SAKANADE_GOLD_DARK)
    for i in range(3):
        c.put(10 - i, 21 + i, SAKANADE_WRAP if i % 2 else SAKANADE_WRAP_DARK)
        c.put(11 - i, 21 + i, SAKANADE_WRAP)
    if flower:
        for y in range(10):
            for x in range(22, 32):
                off = ((x - 26.5) ** 2 + (y - 4.5) ** 2) ** 0.5
                if off <= 4.8:
                    c.put(x, y, CLEAR if off < 2.4 else EDGE if off > 3.6 else SAKANADE_GOLD)
    return c


def treasure_flower():
    """A petal of the flower of Sakanade's Bankai, from its tip down to its root: gold, brighter towards its middle, its brim
    pale, and a breath of pink where it comes out of the ground."""
    c = Canvas(16, 16)
    for x in range(16):
        near = 7 - abs(2 * x - 15) // 2                         # 0 at the brim, 7 in the middle
        c.rect(x, 0, x + 1, 16, rgb(196 + 5 * near, 162 + 6 * near, 76 + 7 * near) if near else SAKANADE_PALE)
    for y in range(11, 16):
        c.rect(1, y, 15, y + 1, SAKANADE_SCENT if y > 13 else rgb(222, 172, 146) if y == 13 else rgb(216, 176, 112))
    return c


def kinshara(released=False, baton=False):
    """Kinshara: a sword with an orange hilt and a guard like a diamond with hollow sides; released, the same hilt and a whip of
    gold, coiled, with a flower at its end. In Bankai the hand holds a conductor's slim baton."""
    if not released:
        return recoloured(asauchi, {WRAP: KINSHARA_WRAP, DIAMOND: KINSHARA_WRAP_DARK, GUARD: KINSHARA_GOLD})()
    c = Canvas(32, 32)
    for i in range(7):                                          # the hilt, and its pommel
        for x, y, colour in ((3 + i, 28 - i, KINSHARA_WRAP if i % 2 else KINSHARA_WRAP_DARK), (4 + i, 28 - i, KINSHARA_WRAP)):
            c.put(x, y, colour)
    c.rect(2, 29, 4, 31, KINSHARA_GOLD_DARK)
    for k in range(-3, 4):                                      # the guard, drawn out to four points
        c.put(10 + k, 21 + k, KINSHARA_GOLD if abs(k) < 3 else KINSHARA_GOLD_DARK)
    for x, y in ((11, 20), (9, 22), (11, 21), (10, 20), (12, 19)):
        c.put(x, y, KINSHARA_GOLD)
    if baton:
        for i in range(17):
            c.put(12 + i, 19 - i, KINSHARA_PALE if i % 5 else KINSHARA_GOLD)
            if i < 6:
                c.put(13 + i, 19 - i, KINSHARA_GOLD_DARK)
        c.rect(28, 2, 30, 4, KINSHARA_GOLD)
        return c
    for i in range(240):                                        # the coil, from the guard round and inwards
        t = i / 239
        angle, off = 2.36 + t * 8.2, 10.2 - 6.0 * t
        x, y = int(21 + off * math.cos(angle)), int(11 + off * math.sin(angle))
        c.put(x, y, KINSHARA_GOLD if (x + y) % 3 else KINSHARA_GOLD_DARK)
    for x, y in ((12, 18), (13, 18), (13, 17)):
        c.put(x, y, KINSHARA_GOLD)
    for dx, dy in ((0, -2), (2, 0), (1, 2), (-1, 2), (-2, 0)):   # the flower
        c.rect(20 + dx, 10 + dy, 22 + dx, 12 + dy, KINSHARA_PALE)
    c.rect(20, 10, 22, 12, KINSHARA_GOLD_DARK)
    return c


def golden_whip():
    """The rope of Kinshara: gold, twisted."""
    c = Canvas(8, 8)
    for y in range(8):
        for x in range(8):
            c.put(x, y, (KINSHARA_PALE, KINSHARA_PALE, KINSHARA_GOLD, rgb(226, 168, 52))[(x + y) % 4])
    return c


def sea_drift():
    """The water of Sea Drift, that goes round: blue bands aslant, foam along its brim, and to be seen through."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            band = (x + y * 2) % 16
            c.put(x, y, (214, 238, 246, 220) if y < 2 or band == 0 and y < 26 else (92, 168, 214, 150) if band < 5
                  else (44, 104, 176, 150) if band < 11 else (66, 134, 200, 130))
    return c


def tachikaze(released=False):
    """Tachikaze: a short sword with white weaving and an H for a guard; released, a broad combat knife, its back straight and its
    edge curved up to the point, with a bronze guard, a ring on that, and a grey grip wrapped with lilac about its middle."""
    if not released:
        c = Canvas(16, 16)
        for i in range(8):
            x, y = 5 + i, 10 - i
            c.put(x, y, STEEL)
            c.put(x - 1, y, SHADE if i < 7 else CLEAR)
            c.put(x, y + 1, EDGE if i < 7 else CLEAR)
        c.put(12, 3, EDGE)
        for x, y in ((2, 9), (3, 9), (3, 10), (4, 11), (5, 12), (6, 12), (6, 13), (4, 9), (6, 11), (3, 11)):
            c.put(x, y, SHADE)
        for i in range(4):
            c.put(3 - i, 12 + i, TACHIKAZE_WHITE if i % 2 else TACHIKAZE_GREY)
            if i < 3:
                c.put(4 - i, 12 + i, TACHIKAZE_WHITE)
        return c
    c = Canvas(32, 32)
    for i in range(16):                                         # the blade, from its root to its point
        x, y = 12 + i, 19 - i
        half = 3 if i < 10 else (16 - i) // 2
        for k in range(half + 1):
            c.put(x + k, y + k, EDGE if k == half else STEEL)
            if i < 12:
                c.put(x + k + 1, y + k, EDGE if k == half else STEEL)
        c.put(x, y, SHADE)
    c.put(28, 3, EDGE)
    for k in range(-3, 5):                                      # the guard, and its ring
        c.put(11 + k, 20 + k, TACHIKAZE_BRONZE)
        c.put(10 + k, 20 + k, TACHIKAZE_BRONZE_DARK)
    for x, y in ((6, 14), (7, 14), (5, 15), (5, 16), (8, 15), (8, 16), (6, 17), (7, 17)):
        c.put(x, y, TACHIKAZE_BRONZE)
    for i in range(8):                                          # the grip
        x, y = 9 - i, 22 + i
        light, dark = (TACHIKAZE_LILAC, TACHIKAZE_LILAC_DARK) if 2 <= i <= 5 else (TACHIKAZE_GREY, TACHIKAZE_GREY_DARK)
        for k, colour in ((-1, dark), (0, light), (1, light), (2, dark)):
            c.put(x + k, y + (1 if k > 0 else 0), colour)
            c.put(x + k, y + (1 if k > 0 else 0) + 1, dark if k > 0 else light)
    return c


def tekken_tachikaze():
    """A knuckle blade of Tekken Tachikaze: a grip across the fist and a lilac guard over it, and before that a broad curved edge
    of silver that runs out to a point at either end."""
    c = Canvas(32, 32)
    for i in range(-13, 14):                                    # the edge, across the way the fist goes
        off = abs(i)
        deep = 5 - off // 3
        for k in range(max(1, deep)):
            x, y = 15 + i / 1.45 - off * off / 34 + k, 16 + i / 1.45 + off * off / 34 - k
            c.put(int(x), int(y), EDGE if k == max(1, deep) - 1 else STEEL if k else SHADE)
            c.put(int(x) + 1, int(y), EDGE if k == max(1, deep) - 1 else STEEL if k else SHADE)
    for i in range(-5, 6):                                      # the guard over the knuckles
        for k, colour in ((0, TACHIKAZE_LILAC_DARK), (1, TACHIKAZE_LILAC), (2, TACHIKAZE_LILAC)):
            c.put(11 + i + k, 19 + i - k, colour)
            c.put(12 + i + k, 19 + i - k, colour)
    for i in range(-4, 5):                                      # the grip, and what holds it
        c.put(7 + i, 24 + i, TACHIKAZE_GREY)
        c.put(8 + i, 24 + i, TACHIKAZE_GREY_DARK)
    for i in range(4):
        c.put(4 + i, 19 - i + 1, TACHIKAZE_LILAC_DARK)
        c.put(12 + i, 27 - i, TACHIKAZE_LILAC_DARK)
    return c


def tekken_tachikaze_bands():
    """What Tekken Tachikaze puts about the arms and over the head: bands of lilac, dark along their brims."""
    c = Canvas(32, 16)
    box(c, 0, 0, 4, 1, 4, TACHIKAZE_LILAC)
    for x in range(0, 16, 4):
        c.put(x, 4, TACHIKAZE_LILAC_DARK)
    box(c, 0, 8, 5, 3, 2, TACHIKAZE_LILAC)
    c.rect(0, 10, 14, 11, rgb(214, 198, 240))
    c.rect(0, 12, 14, 13, TACHIKAZE_LILAC_DARK)
    for x in (2, 6, 9, 13):                                     # where one length ends and the next begins
        c.rect(x, 10, x + 1, 13, TACHIKAZE_LILAC_DARK)
    return c


def benihiko():
    """One of the blades that Suzumushi rains, point down, on the left half; on the right the red streak above it."""
    c = Canvas(16, 32)
    c.rect(3, 6, 5, 28, STEEL)
    c.rect(3, 6, 4, 27, SHADE)
    c.rect(4, 6, 5, 29, EDGE)
    c.put(4, 29, EDGE)
    c.put(4, 30, STEEL)
    c.rect(1, 5, 7, 6, BENIHIKO_RED)
    c.rect(3, 0, 5, 5, SUZUMUSHI_WRAP_DARK)
    for y in (1, 3):
        c.put(3 + y % 2, y, SUZUMUSHI_WRAP)
    for y in range(32):
        strength = 40 + 190 * y // 31
        c.rect(11, y, 13, y + 1, (*BENIHIKO_RED[:3], strength))
        if y > 12:
            c.put(10, y, (*BENIHIKO_RED[:3], strength // 3))
            c.put(13, y, (*BENIHIKO_RED[:3], strength // 3))
    return c


def korogi_dome():
    """Enma Kōrogi: its black on the left half, and the light of its rings, brightest in the middle, on the right."""
    c = Canvas(16, 8)
    c.rect(0, 0, 8, 8, SUZUMUSHI_NIGHT)
    for x, y in ((1, 2), (5, 1), (3, 5), (6, 6)):
        c.put(x, y, rgb(20, 17, 32))
    for y in range(8):
        away = abs(2 * y - 7)
        c.rect(8, y, 16, y + 1, (*SUZUMUSHI_GLOW[:3], 255 - 30 * away))
    return c


def split_staff():
    """One of the three staves on each face: yellow wax wood, dark iron at both ends."""
    c = Canvas(8, 8)
    c.rect(0, 0, 8, 8, HOZUKI_WOOD)
    mottle(c, 0, 0, 8, 8, HOZUKI_WOOD_DARK, 5)
    c.rect(0, 0, 8, 1, KAZESHINI_LINK)
    c.rect(0, 7, 8, 8, KAZESHINI_LINK)
    return c


def long_blade():
    """Shinsō's blade run out, a part of its length on each face: its edge below, white, and its back above."""
    c = Canvas(8, 8)
    for x, colour in enumerate([SHINSO_GLEAM, SHINSO_GLEAM, EDGE, EDGE, STEEL, STEEL, STEEL, SHADE]):
        c.rect(x, 0, x + 1, 8, colour)
    return c


# The guard's 卍, five pixels square, row by row from the top: the top arm turns left and the left arm down.
MANJI = ["XXX.X", "..X.X", "XXXXX", "X.X..", "X.XXX"]


def tensa_zangetsu():
    """Tensa Zangetsu: a slim black blade two pixels wide, longer than the Asauchi's, with a pale edge; the 卍 guard at
    its root; a black hilt; and a few links of chain trailing off the pommel, broken at the canvas edge."""
    c = Canvas(32, 32)
    for i in range(20):
        x, y = 11 + i, 20 - i
        c.put(x, y, TENSA)
        c.put(x - 1, y, TENSA_SHADE)
        c.put(x, y + 1, TENSA_EDGE if i < 19 else CLEAR)
    c.put(31, 0, TENSA_EDGE)
    for row, cells in enumerate(MANJI):
        for col, cell in enumerate(cells):
            if cell == "X":
                c.put(7 + col, 20 + row, TENSA_GUARD)
    for i in range(5):
        x, y = 7 - i, 25 + i
        c.put(x, y, TENSA_WRAP_LIGHT if i % 2 == 0 else TENSA_WRAP)
        c.put(x + 1, y, TENSA_WRAP)
    for k, (x, y) in enumerate([(2, 30), (1, 30), (1, 31), (0, 31)]):
        c.put(x, y, CHAIN if k % 2 == 0 else CHAIN_LIGHT)
    return c


def ragged(c, x0, x1, y, colour, every=3):
    """A torn hem along row y from x0 to x1 (end exclusive): every few pixels one hangs a row lower, and the one after
    is torn away."""
    for x in range(x0, x1):
        step = (x - x0) % every
        if step == 0:
            c.put(x, y, colour)
            c.put(x, y + 1, colour)
        elif step == 1:
            c.put(x, y, CLEAR)
        else:
            c.put(x, y, colour)


def tensa_zangetsu_coat():
    """Tensa Zangetsu's long black coat on the armour layout of the coat model (HumanoidModel's mesh, 64x64): the
    body closed at the chest and open down the front below it, sleeves to the wrist with torn cuffs, a skirt round
    the thighs open at the front with a torn hem above the knee, and the tails below (a 10x11x1 box at 0, 32), lined
    dark grey on the face against the back and torn along the bottom. The head, the hat and the shins stay clear."""
    c = Canvas(64, 64)
    # Body: shoulders, then the sides, the front and the back.
    c.rect(20, 16, 28, 20, COAT)
    c.rect(16, 20, 40, 32, COAT)
    c.rect(23, 26, 25, 32, CLEAR)  # open down the front from the waist
    for y in range(20, 26):        # the collar's V, in the fold colour
        c.put(20 + (y - 20) // 2, y, COAT_FOLD)
        c.put(27 - (y - 20) // 2, y, COAT_FOLD)
    for x in (17, 34, 38):         # folds down the sides and back
        c.rect(x, 21, x + 1, 32, COAT_FOLD)
    # Arms: the whole sleeve, torn at the cuff.
    c.rect(44, 16, 48, 20, COAT)
    c.rect(40, 20, 56, 30, COAT)
    c.rect(40, 23, 41, 30, COAT_FOLD)
    ragged(c, 40, 56, 30, COAT)
    # Legs: the skirt round the thigh, open at the front, torn above the knee.
    c.rect(0, 20, 4, 25, COAT)
    c.rect(8, 20, 16, 25, COAT)
    ragged(c, 0, 4, 25, COAT)
    ragged(c, 8, 16, 25, COAT)
    # Tails: lined on the face against the back, black outside, its last row torn to the hem's few hanging ends.
    box(c, 0, 32, 10, 11, 1, COAT)
    c.rect(1, 33, 11, 44, COAT_LINING)
    for x in (14, 17, 20):
        c.rect(x, 33, x + 1, 42, COAT_FOLD)
    c.rect(0, 43, 22, 44, CLEAR)
    ragged(c, 12, 22, 42, COAT, every=4)
    ragged(c, 1, 11, 42, COAT_LINING, every=4)
    return c


def kimono(c, body, arms, legs):
    """A white kimono on these nets of a person's shape, each arm's and each leg's or one for both: crossed at the collar,
    a broad pale sash, sleeves to the knuckles, and closed all round to the floor."""
    u, v = body
    box(c, u, v, 8, 12, 4, SNOW)
    line(c, u + 5, v + 4, u + 7, v + 6, SHIRAYUKI_FOLD)
    line(c, u + 10, v + 4, u + 5, v + 9, SHIRAYUKI_FOLD)
    c.rect(u, v + 10, u + 24, v + 14, SHIRAYUKI_FOLD)
    c.rect(u, v + 12, u + 24, v + 13, SNOW)
    for u, v in arms:
        box(c, u, v, 4, 12, 4, SNOW)
        c.rect(u + 1, v + 6, u + 2, v + 14, SHIRAYUKI_FOLD)
        c.rect(u, v + 14, u + 16, v + 15, SHIRAYUKI_FOLD)
        c.rect(u, v + 15, u + 16, v + 16, CLEAR)
        c.rect(u + 8, v, u + 12, v + 4, CLEAR)
    for u, v in legs:
        box(c, u, v, 4, 12, 4, SNOW)
        for x in (u + 2, u + 6, u + 9, u + 13):
            c.rect(x, v + 6, x + 1, v + 16, SHIRAYUKI_FOLD)
        c.rect(u, v + 15, u + 16, v + 16, SHIRAYUKI_FOLD)


def hakka_no_togame_robe():
    """Hakka no Togame's white robe, on Tensa Zangetsu's coat's layout: her spirit's own kimono, with the long ends of its
    sash where the coat has its tails. The head stays clear, so the white of the hair is left out."""
    c = Canvas(64, 64)
    kimono(c, (16, 16), [(40, 16)], [(0, 16)])
    box(c, 0, 32, 10, 11, 1, SNOW)
    for u in (1, 12):               # the two ends, apart from the knot down, on both faces
        for x in (u, u + 3, u + 6, u + 9):
            c.rect(x, 34, x + 1, 44, SHIRAYUKI_FOLD)
        c.rect(u + 4, 36, u + 6, 44, CLEAR)
    return c


def getsuga_tensho():
    """The flame of the crescent, four times over: solid at its edge, the top row, and frayed at its end. The game tints it."""
    c = Canvas(64, 128)
    for y in range(128):
        frame, down = y // 32, (y % 32 + 0.5) / 32
        for x in range(64):
            reach = 0.42 + 0.72 * fx_noise(x * 0.3 + frame * 9.7, frame * 3.1, 17)
            left = (reach - down) / 0.34 - 0.75 * down * fx_noise(x * 0.8, y % 32 * 0.24 - frame * 1.6 + 40.0, 23)
            alpha = 255 if down < 0.2 else 235 if left > 0.6 else 180 if left > 0.33 else 110 if left > 0.12 else 55 if left > 0.0 else 0
            c.put(x, y, (255, 255, 255, alpha))
    return c


def cero():
    """Streaks of light that run down it and join at its ends, for the game to tint and wind about a beam."""
    c = Canvas(32, 64)
    for x in range(32):
        turns = [1 + int(fx_hash(k, wave, 71) * 3) for wave in range(2) for k in ((x // 2) % 16,)]
        phases = [fx_hash((x // 2) % 16, wave, 73) for wave in range(2)]
        for y in range(64):
            s = 0.5 + 0.25 * math.sin(2 * math.pi * (turns[0] * y / 64 + phases[0])) + 0.25 * math.sin(2 * math.pi * (turns[1] * 2 * y / 64 + phases[1]))
            c.put(x, y, (255, 255, 255, 255 if s > 0.72 else 215 if s > 0.45 else 165 if s > 0.22 else 120))
    return c


def zabimaru_segment():
    """One segment of Zabimaru's blade, for the lash: steel with a bright edge and fangs."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, STEEL)
    c.rect(0, 0, 16, 2, EDGE)
    c.rect(0, 14, 16, 16, SHADE)
    for x in range(2, 16, 5):
        c.rect(x, 2, x + 2, 5, TOOTH)
    return c


def ice_dragon_segment():
    """Hyōrinmaru's dragon, for its head and each segment of its body: clear ice, in rows of pale-edged scales."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            c.put(x, y, (ICE if y % 4 == 3 or (x + y // 4 * 2) % 4 == 0 else HYORIN_WRAP)[:3] + (176,))
    return c


def hihio_zabimaru():
    """Hihiō Zabimaru: a great blade of bone on the diagonal, five pixels across, in segments with a tuft of red mane at
    each joint and a fang below each, a broader skull at its tip with a dark eye, and Zabimaru's red-wrapped hilt and
    bronze guard at its root."""
    c = Canvas(32, 32)
    for py in range(32):
        for px in range(32):
            along = (px - 8) - (py - 23)  # twice the steps up the blade from its guard
            across = (px - 8) + (py - 23)  # 0 down its middle, its back above, its edge below
            if -10 <= along < 0 and abs(across) <= 1:
                c.put(px, py, ZABI_WRAP if (along // 2) % 2 else ZABI_WRAP_DARK)
            elif 0 <= along < 2 and abs(across) <= 4:
                c.put(px, py, BRONZE)
            elif 2 <= along < 34 and abs(across) <= 2:
                if along % 9 >= 8:
                    if across <= 0:
                        c.put(px, py, HIHIO_MANE)
                else:
                    c.put(px, py, HIHIO_BONE_SHADE if across == -2 else HIHIO_BONE)
            elif 2 <= along < 34 and across == 3 and along % 9 in (1, 2):
                c.put(px, py, TOOTH)
            elif 2 <= along < 34 and across == -3 and along % 9 >= 7:
                c.put(px, py, HIHIO_MANE)
            elif 34 <= along < 42 and abs(across) <= 3:
                eye = along in (36, 37) and across in (-1, 0)
                c.put(px, py, HIHIO_GUM if eye else HIHIO_BONE_SHADE if abs(across) == 3 else HIHIO_BONE)
    return c


def hihio_zabimaru_segment():
    """One of Hihiō Zabimaru's bone segments, for the serpent: bone shaded down its middle, cracked, with a red mane along
    its back and fangs along a dark gum at its front."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, HIHIO_BONE)
    c.rect(0, 7, 16, 9, HIHIO_BONE_SHADE)
    c.rect(0, 0, 16, 2, HIHIO_MANE)
    for x in range(0, 16, 3):
        c.put(x, 2, HIHIO_MANE)
    for x in (4, 11):
        c.rect(x, 3, x + 1, 7, HIHIO_BONE_SHADE)
    c.rect(0, 12, 16, 13, HIHIO_GUM)
    for x in range(1, 16, 4):
        c.rect(x, 13, x + 2, 16, TOOTH)
    return c


def hihio_zabimaru_pelt():
    """Hihiō Zabimaru's baboon pelt on the pelt model's 64x32 layout: the mane about the neck (a 10x3x6 box at 0, 0), the
    mantle over the shoulders and chest (8x6x4 at 0, 9), the hide down the back (8x10x1 at 24, 9), torn along its foot,
    and a pad on each shoulder (4x4x4 at 44, 0), all in shaggy fur, streaked with its shade and tipped paler."""
    c = Canvas(64, 32)
    for u, v, w, h, d in ((0, 0, 10, 3, 6), (0, 9, 8, 6, 4), (24, 9, 8, 10, 1), (44, 0, 4, 4, 4)):
        box(c, u, v, w, h, d, PELT_FUR)
        for x0, y0, x1, y1 in faces(u, v, w, h, d):
            for x in range(x0, x1):
                if x % 3 == 1:
                    c.rect(x, y0 + (x % 2), x + 1, y1, PELT_SHADE)
                elif x % 3 == 2:
                    c.put(x, y0, PELT_TIP)
    for x in range(24, 42, 3):
        c.put(x, 19, CLEAR)
    return c


def fullbring_plate(c, u, v, w, h, d):
    """A plate of bone on this box's net, each face shaded along its foot and its hinder edge."""
    box(c, u, v, w, h, d, BONE)
    for x0, y0, x1, y1 in faces(u, v, w, h, d)[2:]:
        c.rect(x0, y1 - 1, x1, y1, BONE_SHADE)
        if x1 - x0 > 2:
            c.rect(x1 - 1, y0, x1, y1, BONE_SHADE)


def complete_fullbring():
    """Complete Fullbring's armour on its model's 128x64 layout: the chest (8x12x4 at 0, 0), a rib cage of bone about a
    core of light on a dark wrap, with a spine down its back; the collar's back and sides; the shoulders' two plates; the
    horn, the bracer and the hip's plate, the waist's strips of cloth; and below them the greave, the knee, a feather's
    three boxes, a weapon's upper arm and a dial's plate. The dial's ring (16x16 at 0, 40) stays clear, as it is light alone."""
    c = Canvas(128, 64)
    key = {"b": BONE, "s": BONE_SHADE, "w": FULLBRING_WRAP, "f": FULLBRING_WRAP_FOLD, "g": FULLBRING_SEAM,
           "c": FULLBRING_CORE, ".": CLEAR}

    def art(x, y, rows):
        for j, row in enumerate(rows):
            for i, pixel in enumerate(row):
                c.put(x + i, y + j, key[pixel])

    box(c, 0, 0, 8, 12, 4, FULLBRING_WRAP)
    c.rect(4, 0, 12, 4, BONE)
    c.rect(7, 0, 9, 4, FULLBRING_WRAP)
    front = ["bbbwwbbb", "bbbbbbbb", "bbsggsbb", "bbgccgbb", "sbsggsbs", "wsbbbbsw", "wwwggwww", "bbbssbbb", "wwwggwww",
             "wbbssbbw", "wwwggwww", "wwfwwfww"]
    back = ["bbbbbbbb", "sbbggbbs", "wbbbbbbw", "wsbggbsw", "wwsbbsww", "wwwggwww", "bbbbbbbb", "wwwggwww", "wbbbbbbw",
            "wwwggwww", "wwsbbsww", "wwfggfww"]
    # The ribs go on round the sides, from the front's edge to the back's.
    side = ["bbbb", "bbbb", "sbbs", "wssw", "wwww", "wwww", "wwww", "bbbb", "wwww", "wbbw", "wwww", "wffw"]
    for x, rows in ((0, side), (4, front), (12, side), (16, back)):
        art(x, 4, rows)

    fullbring_plate(c, 24, 0, 10, 4, 1)                  # collar, lit along the rim it shows behind
    c.rect(26, 2, 34, 3, FULLBRING_SEAM)
    for x in (38, 43):
        c.rect(x, 1, x + 1, 4, BONE_SHADE)
    c.rect(40, 2, 42, 5, FULLBRING_SEAM)
    fullbring_plate(c, 24, 5, 1, 3, 5)
    fullbring_plate(c, 48, 0, 6, 2, 7)                   # shoulder: the upper plate has a lit seam along its top
    c.rect(57, 1, 58, 6, FULLBRING_SEAM)
    fullbring_plate(c, 48, 9, 5, 2, 6)
    c.rect(49, 15, 53, 16, FULLBRING_SEAM)
    fullbring_plate(c, 76, 0, 1, 5, 3)
    box(c, 84, 0, 4, 5, 4, BONE)                    # bracer: a dark seam round it, lit on the outer side
    c.rect(84, 8, 100, 9, BONE_SHADE)
    c.rect(84, 6, 100, 7, FULLBRING_WRAP)
    c.rect(84, 6, 88, 7, FULLBRING_SEAM)
    fullbring_plate(c, 100, 0, 1, 6, 5)
    c.rect(102, 6, 103, 10, FULLBRING_SEAM)
    box(c, 112, 0, 4, 11, 1, FULLBRING_WRAP)        # strips: dark cloth, folded, its foot cut to a point and lit
    for x in (114, 119):
        c.rect(x, 1, x + 1, 9, FULLBRING_WRAP_FOLD)
    for x in (113, 118):
        c.rect(x, 9, x + 4, 12, CLEAR)
        art(x, 9, ["gwwg", ".gg.", "...."])
    c.rect(112, 9, 113, 12, CLEAR)
    c.rect(117, 9, 118, 12, CLEAR)
    c.rect(117, 0, 121, 1, CLEAR)

    fullbring_plate(c, 0, 20, 4, 6, 4)                   # greave: shin of bone, a lit seam down each side
    for x in (2, 10):
        c.rect(x, 24, x + 1, 29, FULLBRING_SEAM)
    fullbring_plate(c, 16, 20, 4, 3, 1)
    c.rect(18, 22, 20, 23, FULLBRING_SEAM)
    box(c, 28, 20, 1, 2, 6, BONE)                   # feather, lit along its foot from the limb to its end
    box(c, 28, 28, 1, 1, 4, BONE_SHADE)
    box(c, 38, 28, 1, 1, 2, BONE)
    for x0, x1 in ((28, 34), (35, 41)):
        c.rect(x0, 27, x1, 28, FULLBRING_SEAM)
    box(c, 64, 20, 4, 4, 4, BONE)                   # a weapon's upper arm, banded
    c.rect(64, 25, 80, 26, FULLBRING_WRAP)
    c.rect(64, 27, 80, 28, BONE_SHADE)
    c.rect(64, 25, 68, 26, FULLBRING_SEAM)
    fullbring_plate(c, 84, 20, 3, 4, 1)                  # dial's plate, a lit mark on both faces
    for x in (86, 90):
        c.rect(x, 22, x + 1, 24, FULLBRING_SEAM)
    return c


def complete_fullbring_light():
    """The light alone of Complete Fullbring's armour, on the same layout: the game adds it to the dim seams there. Only
    here is the dial's ring drawn, with a star of four points in its middle."""
    c = complete_fullbring()
    for y in range(c.height):
        for x in range(c.width):
            c.put(x, y, FULLBRING_LIGHT.get(c.get(x, y), CLEAR))
    seam, core = FULLBRING_LIGHT[FULLBRING_SEAM], FULLBRING_LIGHT[FULLBRING_CORE]
    for u in (0, 16):
        paint_where(c, [(u, 40, u + 16, 56)], seam, lambda x, y: 19 <= (x - u - 7.5) ** 2 + (y - 47.5) ** 2 <= 28)
        c.rect(u + 7, 46, u + 9, 50, seam)
        c.rect(u + 6, 47, u + 10, 49, seam)
        c.rect(u + 7, 47, u + 9, 49, core)
    return c


def kosode_icon():
    c = Canvas(16, 16)
    c.rect(1, 3, 15, 10, BLACK)   # sleeves
    c.rect(4, 2, 12, 15, BLACK)   # body
    c.rect(6, 2, 10, 3, CLEAR)    # neck
    c.rect(1, 9, 4, 10, FOLD)     # sleeve hems
    c.rect(12, 9, 15, 10, FOLD)
    c.rect(3, 6, 4, 9, FOLD)      # where the sleeves meet the body
    c.rect(12, 6, 13, 9, FOLD)
    # The white collar of the juban, crossing left over right.
    for x, y in [(5, 2), (6, 3), (7, 4), (8, 5), (10, 2), (9, 3), (8, 4)]:
        c.put(x, y, WHITE)
    c.rect(4, 14, 12, 15, FOLD)   # hem
    return c


def hakama_icon():
    c = Canvas(16, 16)
    c.rect(4, 2, 12, 4, BLACK)    # waist
    c.rect(4, 3, 12, 4, FOLD)     # himo, the ties
    for y in range(4, 15):
        flare = (y - 4) // 4
        c.rect(4 - flare, y, 8, y + 1, BLACK)
        c.rect(8, y, 12 + flare, y + 1, BLACK)
    c.rect(7, 8, 9, 15, CLEAR)    # between the legs
    for y in range(4, 14):        # pleats
        c.put(5, y, FOLD)
        c.put(10, y, FOLD)
    return c


def waraji_icon():
    c = Canvas(16, 16)
    for left in (1, 8):
        c.rect(left + 1, 3, left + 4, 9, WHITE)    # ankle
        c.rect(left, 9, left + 6, 12, WHITE)       # foot
        c.put(left + 5, 9, CLEAR)
        c.rect(left - 1, 12, left + 7, 13, STRAW)  # sole
        for x in range(left - 1, left + 7, 2):
            c.put(x, 12, STRAW_DARK)
        c.put(left + 2, 10, STRAW)                 # straps
        c.put(left + 3, 11, STRAW)
        c.put(left + 1, 11, STRAW)
    return c


def armor_layer_1():
    """Kosode on the body and arms, waraji and tabi on the legs (the boots use this layer too)."""
    c = Canvas(64, 32)
    # Body: top and bottom faces, then right, front, left and back sides.
    c.rect(20, 16, 36, 20, BLACK)
    c.rect(16, 20, 40, 32, BLACK)
    c.rect(16, 31, 40, 32, FOLD)
    for x, y in [(21, 20), (22, 21), (23, 22), (24, 23), (26, 20), (25, 21), (24, 22)]:
        c.put(x, y, WHITE)
    c.rect(23, 20, 25, 21, CLEAR)  # the neck shows between the collars
    # Arms: wide sleeves to just above the wrist, so the hands show.
    c.rect(44, 16, 48, 20, BLACK)
    c.rect(40, 20, 56, 30, BLACK)
    c.rect(40, 29, 56, 30, FOLD)
    # Legs: the bottom three rows are white tabi on a straw sole with a strap; the rest stays bare.
    c.rect(8, 16, 12, 20, STRAW)
    c.rect(0, 29, 16, 31, WHITE)
    c.rect(0, 31, 16, 32, STRAW)
    for x in range(0, 16, 2):
        c.put(x, 31, STRAW_DARK)
    c.put(5, 30, STRAW)
    c.put(6, 30, STRAW)
    return c


def armor_layer_2():
    """The hakama, from the waist to the ankles."""
    c = Canvas(64, 32)
    c.rect(16, 27, 40, 32, BLACK)  # the waist, low on the body
    c.rect(16, 27, 40, 28, FOLD)   # himo
    c.rect(4, 16, 8, 20, BLACK)    # top of the legs
    c.rect(0, 20, 16, 31, BLACK)
    for x in (1, 5, 9, 13):        # pleats
        c.rect(x, 21, x + 1, 31, FOLD)
    return c


def academy(base, trim, trim_fold, name):
    """The Shihakusho's kosode or hakama in the Academy's colours: the kosode white with its collar in the trim, the
    hakama all in the trim. Layer 1's leg rows (tabi and straw) are drawn only for boots, which the uniform has none of."""
    top = base in (kosode_icon, armor_layer_1)
    mapping = {BLACK: ACADEMY_WHITE, FOLD: ACADEMY_FOLD, WHITE: trim} if top else {BLACK: trim, FOLD: trim_fold}
    return recoloured(base, mapping, name)


# The vanilla spider's boxes (SpiderModel): body0 the waist, body1 the abdomen, the head, and one net
# shared by all eight legs. The Hexapodus uses the same model with two legs hidden.
SPIDER_WAIST = (0, 0, 6, 6, 6)
SPIDER_ABDOMEN = (0, 12, 10, 8, 12)
SPIDER_HEAD = (32, 4, 8, 8, 8)
SPIDER_LEG = (18, 0, 16, 2, 2)


def spider():
    c = Canvas(64, 32)
    box(c, *SPIDER_WAIST, HOLLOW_BLACK)
    box(c, *SPIDER_ABDOMEN, HOLLOW_BLACK)
    mottle(c, 0, 0, 64, 32, HOLLOW_SHADE, 5)
    box(c, *SPIDER_HEAD, HOLLOW_SHADE)
    box(c, *SPIDER_LEG, BONE_SHADE)
    paint_where(c, faces(*SPIDER_LEG), HOLLOW_BLACK, lambda x, y: x % 4 == 0)  # the joints
    c.rect(15, 16, 19, 20, VOID)  # the Hollow's hole, through the top of the abdomen
    return c


def spider_mask():
    """Over the face and the front of the head, wrapping a little round the sides."""
    c = Canvas(64, 32)
    c.rect(40, 12, 48, 20, BONE)
    c.rect(40, 8, 48, 12, BONE)
    c.rect(38, 12, 40, 20, BONE_SHADE)
    c.rect(48, 12, 50, 20, BONE_SHADE)
    c.rect(41, 14, 43, 16, VOID)  # eye holes
    c.rect(45, 14, 47, 16, VOID)
    for x in (41, 43, 45):        # gaps between the teeth
        c.put(x, 19, VOID)
    return c


def hexapodus():
    c = Canvas(64, 32)
    for part in (SPIDER_WAIST, SPIDER_ABDOMEN, SPIDER_HEAD, SPIDER_LEG):
        box(c, *part, GREY_GREEN)
    mottle(c, 0, 0, 64, 32, GREEN_SHADE, 4)
    paint_where(c, faces(*SPIDER_LEG), ORANGE, lambda x, y: x % 4 == 0)
    for x, y in [(14, 14), (18, 18), (16, 22)]:  # spots on the back
        c.rect(x, y, x + 2, y + 2, ORANGE)
    return c


def hexapodus_mask():
    """A plain mask with a lock of brown hair and a purple clip showing on top."""
    c = Canvas(64, 32)
    c.rect(40, 12, 48, 20, BONE)
    c.rect(40, 8, 48, 12, BONE)
    c.rect(41, 14, 43, 16, VOID)
    c.rect(45, 14, 47, 16, VOID)
    c.rect(40, 8, 48, 10, HAIR_BROWN)
    c.put(44, 10, PURPLE)
    return c


# The vanilla wolf's boxes (WolfModel.createMeshDefinition). The body and the mane are turned to lie
# along the back, so the face of their nets marked "back" is the top of the hound.
HOUND_HEAD = (0, 0, 6, 6, 4)
HOUND_EAR = (16, 14, 2, 2, 1)
HOUND_MUZZLE = (0, 10, 3, 3, 4)
HOUND_BODY = (18, 14, 6, 9, 6)
HOUND_MANE = (21, 0, 8, 6, 7)
HOUND_LEG = (0, 18, 2, 8, 2)
HOUND_TAIL = (9, 18, 2, 8, 2)


def hound():
    c = Canvas(64, 32)
    for part in (HOUND_HEAD, HOUND_EAR, HOUND_MUZZLE, HOUND_BODY, HOUND_MANE, HOUND_LEG, HOUND_TAIL):
        box(c, *part, HOLLOW_BLACK)
    mottle(c, 0, 0, 64, 32, HOLLOW_SHADE, 6)
    c.rect(37, 23, 41, 26, VOID)  # the hole, through the middle of the back
    return c


def hound_mask():
    """Over the face and brow, wrapping round the sides, and down over the muzzle."""
    c = Canvas(64, 32)
    c.rect(4, 4, 10, 10, BONE)
    c.rect(4, 2, 10, 4, BONE)
    c.rect(2, 4, 4, 10, BONE_SHADE)
    c.rect(10, 4, 12, 10, BONE_SHADE)
    c.rect(4, 6, 6, 7, VOID)      # eye holes, out at the edges of the face
    c.rect(8, 6, 10, 7, VOID)
    c.rect(4, 10, 7, 14, BONE_SHADE)  # muzzle top
    c.rect(4, 14, 7, 17, BONE)        # muzzle front, with the corners of the mouth
    c.put(4, 16, VOID)
    c.put(6, 16, VOID)
    return c


# The Serpent Hollow's boxes (SerpentHollowModel): two coils, the thick base of the neck, the net the
# three thinner neck segments share, the head and the hood behind it.
SERPENT_PARTS = [(0, 0, 14, 3, 14), (0, 17, 10, 3, 10), (40, 17, 5, 6, 5), (40, 28, 4, 6, 4),
                 (0, 30, 7, 5, 8), (30, 40, 12, 9, 1)]


def serpent():
    c = Canvas(64, 64)
    for part in SERPENT_PARTS:
        box(c, *part, SCALE_DARK)
    for part in SERPENT_PARTS:
        paint_where(c, faces(*part), SCALE_LIGHT, lambda x, y: (x + y) % 4 == 0)
    c.rect(46, 24, 49, 27, VOID)  # the hole, through the front of the neck
    return c


def serpent_mask():
    """Over the whole top of the head and the face, with slit eyes."""
    c = Canvas(64, 64)
    c.rect(8, 30, 15, 38, BONE)
    c.rect(8, 38, 15, 43, BONE)
    c.rect(6, 38, 8, 43, BONE_SHADE)
    c.rect(15, 38, 17, 43, BONE_SHADE)
    c.put(9, 39, VOID)
    c.put(13, 39, VOID)
    for x in (9, 11, 13):
        c.put(x, 42, VOID)
    return c


# Fishbone D's boxes (FishboneDModel).
FISHBONE_BODY = (0, 0, 16, 16, 10)
FISHBONE_HEAD = (52, 0, 10, 8, 10)
FISHBONE_JAW = (92, 0, 8, 3, 9)
FISHBONE_FIN = (52, 18, 2, 10, 8)
FISHBONE_LEG = (0, 26, 6, 12, 6)
FISHBONE_ARM = (24, 26, 5, 22, 6)


def fishbone_d():
    c = Canvas(128, 64)
    for part in (FISHBONE_BODY, FISHBONE_HEAD, FISHBONE_JAW, FISHBONE_FIN, FISHBONE_LEG, FISHBONE_ARM):
        box(c, *part, FISH_GREY)
    paint_where(c, faces(*FISHBONE_BODY), FISH_STRIPE, lambda x, y: y % 3 == 0)
    paint_where(c, faces(*FISHBONE_FIN), BONE_SHADE, lambda x, y: x % 2 == 0)
    c.rect(24, 52, 46, 54, BONE_SHADE)  # claws, round the bottom of the arms
    c.rect(16, 14, 20, 18, VOID)        # the hole, through the chest
    return c


def fishbone_d_mask():
    """A fish skull over the whole head, its sides ribbed, and bone over the jaw."""
    c = Canvas(128, 64)
    c.rect(62, 0, 72, 10, BONE)        # top of the skull, with a ridge down the middle
    c.rect(66, 0, 68, 10, BONE_SHADE)
    c.rect(62, 10, 72, 18, BONE)       # face
    c.rect(63, 12, 65, 14, VOID)
    c.rect(69, 12, 71, 14, VOID)
    for x in range(62, 72, 2):         # the mouth
        c.put(x, 17, VOID)
    c.rect(52, 10, 62, 18, BONE)       # sides: solid for four columns behind the face, then ribs
    c.rect(72, 10, 82, 18, BONE)
    for back in range(4, 10, 2):
        c.rect(61 - back, 10, 62 - back, 18, VOID)
        c.rect(72 + back, 10, 73 + back, 18, VOID)
    c.rect(101, 0, 109, 9, BONE)       # jaw: top, sides and front
    c.rect(92, 9, 101, 12, BONE)
    c.rect(109, 9, 118, 12, BONE)
    c.rect(101, 9, 109, 12, BONE)
    for x in (102, 104, 106):
        c.put(x, 11, VOID)
    return c


# The Gillian's boxes (GillianModel). One spike net serves the six collar spikes front and back, and
# another the two that stick out at the sides.
GILLIAN_ROBE_LOWER = (0, 0, 10, 18, 8)
GILLIAN_ROBE_UPPER = (36, 0, 9, 12, 7)
GILLIAN_HEAD = (68, 0, 8, 8, 8)
GILLIAN_NOSE = (100, 0, 2, 2, 7)
GILLIAN_SPIKE = (100, 10, 1, 1, 3)
GILLIAN_SIDE_SPIKE = (108, 10, 3, 1, 1)
GILLIAN_ARM = (0, 26, 3, 20, 3)
GILLIAN_FOOT = (12, 26, 3, 2, 5)


def gillian():
    """A black robe from the collar to the ground, long pale hands, and bone under the mask."""
    c = Canvas(128, 64)
    for part in (GILLIAN_ROBE_LOWER, GILLIAN_ROBE_UPPER, GILLIAN_ARM):
        box(c, *part, ROBE)
    for part in (GILLIAN_HEAD, GILLIAN_NOSE, GILLIAN_SPIKE, GILLIAN_SIDE_SPIKE):
        box(c, *part, BONE_SHADE)
    robe = faces(*GILLIAN_ROBE_LOWER)
    paint_where(c, [robe[3], robe[5]], ROBE_FOLD, lambda x, y: x % 3 == 0)  # folds down the front and back
    paint_where(c, faces(*GILLIAN_ARM)[2:], HAND, lambda x, y: y >= 45)  # the hands: the arms' bottom four rows
    c.rect(6, 26, 9, 29, HAND)  # and their bottom face
    box(c, *GILLIAN_FOOT, HAND)
    return c


def gillian_mask():
    """The long-nosed mask over the whole head, with its collar of spikes."""
    c = Canvas(128, 64)
    for part in (GILLIAN_HEAD, GILLIAN_NOSE, GILLIAN_SPIKE, GILLIAN_SIDE_SPIKE):
        box(c, *part, BONE)
    c.rect(77, 10, 79, 12, VOID)   # eye holes
    c.rect(81, 10, 83, 12, VOID)
    c.rect(77, 14, 83, 15, VOID)   # the mouth, with two teeth
    c.put(78, 14, BONE)
    c.put(81, 14, BONE)
    c.rect(76, 15, 84, 16, BONE_SHADE)  # chin
    c.rect(*faces(*GILLIAN_NOSE)[1], BONE_SHADE)  # underside of the nose
    return c


# The Adjuchas's boxes (AdjuchasModel). The four dorsal spikes share one net, as do the two horns and
# the four legs.
ADJ_BODY = (0, 0, 10, 9, 18)
ADJ_HEAD = (56, 0, 7, 7, 6)
ADJ_HORN = (82, 0, 1, 4, 1)
ADJ_SPIKE = (86, 0, 1, 4, 1)
ADJ_LEG = (0, 27, 3, 10, 3)
ADJ_TAIL = (12, 27, 2, 2, 12)
ADJ_TAIL_TIP = (40, 27, 2, 2, 10)


def adjuchas():
    """A dark, striped beast's hide with a hole through the flank."""
    c = Canvas(128, 64)
    for part in (ADJ_BODY, ADJ_HEAD, ADJ_LEG, ADJ_TAIL, ADJ_TAIL_TIP):
        box(c, *part, ADJ_HIDE)
    box(c, *ADJ_HORN, BONE)       # bone, as the mask draws them too
    box(c, *ADJ_SPIKE, BONE)
    paint_where(c, faces(*ADJ_BODY), ADJ_STRIPE, lambda x, y: (x + y) % 4 == 0)
    paint_where(c, faces(*ADJ_TAIL) + faces(*ADJ_TAIL_TIP), ADJ_STRIPE, lambda x, y: x % 3 == 0)
    c.rect(*faces(*ADJ_BODY)[1], ADJ_BELLY)
    c.rect(0, 37, 12, 40, BONE_SHADE)  # claws, the bottom three rows of the legs
    c.rect(8, 20, 12, 24, VOID)        # the hole, through the right flank
    return c


def adjuchas_mask():
    """A beast's skull over the snout, with slit eyes and a row of teeth."""
    c = Canvas(128, 64)
    c.rect(62, 6, 69, 13, BONE)    # face
    c.rect(62, 3, 69, 6, BONE)     # the front half of the top
    c.rect(59, 6, 62, 13, BONE)    # the front three columns of each side
    c.rect(69, 6, 72, 13, BONE)
    c.rect(63, 8, 65, 9, VOID)     # eye slits, mirrored about the middle column
    c.rect(66, 8, 68, 9, VOID)
    c.rect(62, 11, 69, 12, VOID)   # the mouth, and the teeth in it
    for x in (63, 65, 67):
        c.put(x, 11, BONE)
    box(c, *ADJ_HORN, BONE)
    box(c, *ADJ_SPIKE, BONE)
    return c


# The Shrieker's boxes (ShriekerModel), as (u, v, w, h, d). Each wing is a spar and a flat membrane; the left ones are
# mirrored, so one net serves both, as it does for the arms and legs.
SHRIEKER_BODY = (0, 0, 14, 16, 10)
SHRIEKER_HEAD = (48, 0, 8, 10, 7)
SHRIEKER_JAW = (78, 0, 6, 2, 5)
SHRIEKER_TONGUE_BOX = (100, 0, 2, 1, 8)
SHRIEKER_FORK = (100, 9, 1, 1, 3)   # the tongue's two tips, one net for both
SHRIEKER_ARM = (0, 26, 4, 18, 4)
SHRIEKER_LEG = (16, 26, 4, 9, 4)
SHRIEKER_SPAR = (60, 26, 22, 2, 2)
SHRIEKER_MEMBRANE = (0, 48, 22, 0, 16)


def shrieker():
    """Dark fur over a hunched body, long arms and short legs, bone claws, the hole through the chest, wings of dark
    membrane ribbed with shade on spars of bone, and a red forked tongue."""
    c = Canvas(128, 64)
    for part in (SHRIEKER_BODY, SHRIEKER_HEAD, SHRIEKER_JAW, SHRIEKER_ARM, SHRIEKER_LEG):
        box(c, *part, SHRIEKER_FUR)
    mottle(c, 0, 0, 78, 48, HOLLOW_SHADE, 5)
    box(c, *SHRIEKER_SPAR, BONE_SHADE)
    box(c, *SHRIEKER_MEMBRANE, SHRIEKER_WING)
    paint_where(c, faces(*SHRIEKER_MEMBRANE), HOLLOW_SHADE, lambda x, y: x % 5 == 0)  # the ribs
    box(c, *SHRIEKER_TONGUE_BOX, SHRIEKER_TONGUE)
    box(c, *SHRIEKER_FORK, SHRIEKER_TONGUE)
    c.rect(0, 45, 16, 48, BONE_SHADE)   # claws, round the bottom of the arms
    c.rect(15, 14, 19, 18, VOID)        # the hole, through the chest
    return c


def shrieker_mask():
    """A tall, narrow bone face over the front of the head: dark eyes either side of a ridge, and bared teeth along its
    foot; the front of the crown is bone too, so the mask shows from above."""
    c = Canvas(128, 64)
    x0, y0, x1, y1 = faces(*SHRIEKER_HEAD)[3]   # the front: (55, 7) to (63, 17)
    c.rect(x0, y0, x1, y1, BONE)
    c.rect(x0 + 3, y0 + 1, x1 - 3, y0 + 6, BONE_SHADE)   # the ridge down the middle
    c.rect(x0 + 1, y0 + 2, x0 + 3, y0 + 4, VOID)         # eyes
    c.rect(x1 - 3, y0 + 2, x1 - 1, y0 + 4, VOID)
    c.rect(x0 + 1, y1 - 3, x1 - 1, y1 - 1, VOID)         # the mouth, and the teeth across it
    for x in range(x0 + 1, x1 - 1, 2):
        c.put(x, y1 - 3, BONE)
        c.put(x + 1, y1 - 2, BONE)
    tx0, ty0, tx1, ty1 = faces(*SHRIEKER_HEAD)[0]   # the top: its front rows, nearest v + d
    c.rect(tx0, ty1 - 3, tx1, ty1, BONE)
    return c


# The Bat Hollow (BatHollowModel): each ear, wing and leg is drawn once, the left one mirrored.
BAT_HEAD = (0, 0, 8, 7, 6)
BAT_EAR = (28, 0, 4, 7, 1)
BAT_JAW = (38, 0, 4, 1, 3)
BAT_BODY = (0, 13, 6, 7, 5)
BAT_LEG = (22, 13, 2, 3, 2)
BAT_SPAR = (0, 26, 14, 1, 1)
BAT_MEMBRANE = (0, 28, 14, 0, 11)
BAT_FUR = rgb(58, 48, 64)
BAT_WING = rgb(104, 62, 78)
BAT_EAR_INNER = rgb(150, 98, 104)


def bat_hollow():
    """Dusky fur, wide ears rosy inside, thin wings of wine-red membrane with darker ribs on spars of bone, claws of bone,
    and the hole through the chest."""
    c = Canvas(64, 64)
    for part in (BAT_HEAD, BAT_EAR, BAT_BODY, BAT_LEG):
        box(c, *part, BAT_FUR)
    mottle(c, 0, 0, 38, 26, HOLLOW_SHADE, 6)
    x0, y0, x1, y1 = faces(*BAT_EAR)[3]
    c.rect(x0 + 1, y0 + 1, x1 - 1, y1, BAT_EAR_INNER)
    box(c, *BAT_JAW, BONE_SHADE)
    box(c, *BAT_SPAR, BONE_SHADE)
    box(c, *BAT_MEMBRANE, BAT_WING)
    paint_where(c, faces(*BAT_MEMBRANE), HOLLOW_SHADE, lambda x, y: x % 4 == 0)
    lx0, ly0, lx1, ly1 = BAT_LEG[0], BAT_LEG[1] + BAT_LEG[4] + BAT_LEG[3] - 1, BAT_LEG[0] + 8, BAT_LEG[1] + 5
    c.rect(lx0, ly0, lx1, ly1, BONE_SHADE)
    bx0, by0, _, _ = faces(*BAT_BODY)[3]
    c.rect(bx0 + 2, by0 + 2, bx0 + 4, by0 + 4, VOID)
    return c


def bat_hollow_mask():
    """A short, wide bone face: big round eyes, a snub nose, and two long fangs over a dark grin."""
    c = Canvas(64, 64)
    x0, y0, x1, y1 = faces(*BAT_HEAD)[3]   # the front: (6, 6) to (14, 13)
    c.rect(x0, y0, x1, y1, BONE)
    c.rect(x0 + 1, y0 + 1, x0 + 3, y0 + 3, VOID)
    c.rect(x1 - 3, y0 + 1, x1 - 1, y0 + 3, VOID)
    c.rect(x0 + 3, y0 + 3, x1 - 3, y0 + 4, BONE_SHADE)
    c.rect(x0 + 1, y1 - 2, x1 - 1, y1, VOID)
    for x in (x0 + 1, x1 - 2):
        c.rect(x, y1 - 2, x + 1, y1, BONE)
    c.put(x0 + 3, y1 - 2, BONE)
    c.put(x0 + 4, y1 - 2, BONE)
    tx0, _, tx1, ty1 = faces(*BAT_HEAD)[0]
    c.rect(tx0, ty1 - 2, tx1, ty1, BONE)
    return c


# The Brute Hollow (BruteHollowModel): each horn, arm, fist and leg is drawn once, the left one mirrored.
BRUTE_BODY = (0, 0, 20, 20, 12)
BRUTE_HEAD = (64, 0, 10, 10, 9)
BRUTE_HORN = (102, 0, 3, 8, 3)
BRUTE_ARM = (0, 32, 8, 24, 8)
BRUTE_FIST = (62, 32, 10, 8, 10)
BRUTE_LEG = (32, 32, 7, 10, 8)
BRUTE_HIDE = rgb(74, 58, 52)
BRUTE_HIDE_SHADE = rgb(54, 42, 40)
BRUTE_BELLY = rgb(98, 80, 70)


def brute_hollow():
    """A thick brown hide, paler over the chest, ridged along the arms, with the hole through the chest, bone horns and
    bone over the knuckles."""
    c = Canvas(128, 64)
    for part in (BRUTE_BODY, BRUTE_HEAD, BRUTE_ARM, BRUTE_FIST, BRUTE_LEG):
        box(c, *part, BRUTE_HIDE)
    x0, y0, x1, y1 = faces(*BRUTE_BODY)[3]
    c.rect(x0 + 3, y0 + 3, x1 - 3, y1 - 1, BRUTE_BELLY)
    paint_where(c, [(x0 + 3, y0 + 3, x1 - 3, y1 - 1)], BRUTE_HIDE, lambda x, y: y % 5 == 0)
    mottle(c, 0, 0, 128, 64, BRUTE_HIDE_SHADE, 7)
    paint_where(c, faces(*BRUTE_ARM)[2:], BRUTE_HIDE_SHADE, lambda x, y: y % 6 == 0)
    c.rect(x0 + 8, y0 + 5, x1 - 8, y0 + 9, VOID)
    box(c, *BRUTE_HORN, BONE_SHADE)
    fx0, fy0, fx1, fy1 = faces(*BRUTE_FIST)[3]
    c.rect(fx0, fy1 - 3, fx1, fy1, BONE_SHADE)   # knuckles, with gaps
    for x in range(fx0 + 2, fx1, 3):
        c.rect(x, fy1 - 3, x + 1, fy1, BRUTE_HIDE_SHADE)
    return c


def brute_hollow_mask():
    """A square, heavy bone face with a brow over small eyes and a jaw of blunt tusks."""
    c = Canvas(128, 64)
    x0, y0, x1, y1 = faces(*BRUTE_HEAD)[3]   # the front: (73, 9) to (83, 19)
    c.rect(x0, y0, x1, y1, BONE)
    c.rect(x0, y0 + 2, x1, y0 + 3, BONE_SHADE)
    c.rect(x0 + 1, y0 + 3, x0 + 4, y0 + 5, VOID)
    c.rect(x1 - 4, y0 + 3, x1 - 1, y0 + 5, VOID)
    c.rect(x0 + 1, y1 - 4, x1 - 1, y1 - 1, VOID)
    for x in (x0 + 1, x0 + 4, x0 + 5, x1 - 2):
        c.rect(x, y1 - 3, x + 1, y1 - 1, BONE)
    for side in (2, 4):
        sx0, sy0, sx1, sy1 = faces(*BRUTE_HEAD)[side]
        edge = (sx1 - 3, sx1) if side == 2 else (sx0, sx0 + 3)
        c.rect(edge[0], sy0, edge[1], sy1, BONE_SHADE)
    tx0, _, tx1, ty1 = faces(*BRUTE_HEAD)[0]
    c.rect(tx0, ty1 - 4, tx1, ty1, BONE)
    return c


# The Scorpion Hollow (ScorpionHollowModel): two joints of the tail share a net, as do all six legs, both pincers and all
# four of their fingers.
SCORPION_BODY = (0, 0, 10, 5, 14)
SCORPION_HEAD = (48, 0, 8, 5, 4)
SCORPION_PARTS = [SCORPION_BODY, SCORPION_HEAD, (0, 19, 5, 4, 7), (24, 19, 4, 4, 6), (0, 30, 3, 3, 7), (20, 30, 5, 4, 6),
                  (0, 40, 9, 2, 2)]
SCORPION_BULB = (44, 19, 3, 3, 4)
SCORPION_STING = (58, 19, 1, 1, 4)
SCORPION_FINGER = (42, 30, 2, 2, 4)
SCORPION_PLATE = rgb(150, 132, 100)
SCORPION_SEAM = rgb(98, 82, 62)
SCORPION_VENOM = rgb(120, 70, 130)


def scorpion_hollow():
    """Plates the colour of old sand with dark seams between them, the hole through its back, and a dark venom bulb with a
    sting of bone at the end of its tail."""
    c = Canvas(128, 64)
    for part in SCORPION_PARTS:
        box(c, *part, SCORPION_PLATE)
    for part in SCORPION_PARTS:
        paint_where(c, faces(*part), SCORPION_SEAM, lambda x, y: y % 4 == 3)
    mottle(c, 0, 0, 128, 64, BONE_SHADE, 11)
    tx0, ty0, tx1, ty1 = faces(*SCORPION_BODY)[0]
    c.rect(tx0 + 3, ty0 + 5, tx1 - 3, ty0 + 9, VOID)
    box(c, *SCORPION_BULB, SCORPION_VENOM)
    box(c, *SCORPION_STING, BONE)
    box(c, *SCORPION_FINGER, BONE_SHADE)
    return c


def scorpion_hollow_mask():
    """A flat bone plate over the face: a row of four eyes and two curved fangs, and bone over the front of the brow."""
    c = Canvas(128, 64)
    x0, y0, x1, y1 = faces(*SCORPION_HEAD)[3]   # the front: (52, 4) to (60, 9)
    c.rect(x0, y0, x1, y1, BONE)
    for x in (x0 + 1, x1 - 2):
        c.rect(x, y0 + 1, x + 1, y0 + 3, VOID)
    c.put(x0 + 3, y0 + 1, VOID)
    c.put(x1 - 4, y0 + 1, VOID)
    c.rect(x0 + 1, y1 - 1, x1 - 1, y1, VOID)
    c.put(x0 + 2, y1 - 1, BONE)
    c.put(x1 - 3, y1 - 1, BONE)
    tx0, ty0, tx1, ty1 = faces(*SCORPION_HEAD)[0]
    c.rect(tx0, ty0, tx1, ty1, BONE)
    c.rect(tx0 + 3, ty0, tx1 - 3, ty1, BONE_SHADE)
    for side in (2, 4):
        sx0, sy0, sx1, sy1 = faces(*SCORPION_HEAD)[side]
        c.rect(sx0, sy0, sx1, sy1 - 2, BONE_SHADE)
    return c


# The Sand Lizard Hollow (SandLizardModel): all four legs share a net.
LIZARD_BODY = (0, 0, 4, 2, 7)
LIZARD_HEAD = (0, 9, 3, 2, 4)
LIZARD_PARTS = [LIZARD_BODY, LIZARD_HEAD, (0, 15, 2, 2, 5), (14, 15, 1, 1, 5), (22, 0, 3, 1, 1)]
LIZARD_SCALE = rgb(212, 200, 170)
LIZARD_BAND = rgb(150, 134, 108)


def sand_lizard():
    """The colour of white sand, banded across the back and tail, with a tiny hole in the back."""
    c = Canvas(32, 32)
    for part in LIZARD_PARTS:
        box(c, *part, LIZARD_SCALE)
    for part in LIZARD_PARTS:
        paint_where(c, faces(*part)[:1], LIZARD_BAND, lambda x, y: y % 3 == 0)
    x0, y0, x1, _ = faces(*LIZARD_BODY)[0]
    c.rect(x0 + 1, y0 + 3, x1 - 1, y0 + 4, VOID)
    return c


def sand_lizard_mask():
    """A scrap of bone over the face and the top of the head, with two dots of eyes."""
    c = Canvas(32, 32)
    x0, y0, x1, y1 = faces(*LIZARD_HEAD)[3]   # the front: (4, 13) to (7, 15)
    c.rect(x0, y0, x1, y1, BONE)
    c.put(x0, y0, VOID)
    c.put(x1 - 1, y0, VOID)
    tx0, ty0, tx1, ty1 = faces(*LIZARD_HEAD)[0]
    c.rect(tx0, ty0 + 1, tx1, ty1, BONE)
    c.put(tx0 + 1, ty0 + 2, BONE_SHADE)
    return c


# The Gate of Hell (HellGateModel), as (u, v, w, h, d): a post (both share it), the lintel, a door (the right one
# mirrored), the dark behind them, a door's skull and the blade; and its colours, bone-grey stone and darker doors.
HELL_POST = (0, 0, 2, 26, 10)
HELL_LINTEL = (24, 0, 20, 2, 10)
HELL_DOOR_BOX = (24, 12, 8, 26, 1)
HELL_DARK = (42, 12, 16, 26, 1)
HELL_SKULL = (76, 12, 3, 3, 1)
HELL_BLADE = (0, 40, 16, 2, 16)
HELL_STONE = rgb(118, 110, 102)
HELL_STONE_SHADE = rgb(90, 84, 78)
HELL_DOOR = rgb(66, 58, 56)


def hell_gate():
    """Two posts and a lintel of mottled bone-grey stone, two dark doors with a spine and ribs of bone down each, a skull
    on each door, the dark behind them, and the blade, steel with a darker edge down both its long sides."""
    c = Canvas(128, 64)
    for frame in (HELL_POST, HELL_LINTEL):
        box(c, *frame, HELL_STONE)
        u, v, w, h, d = frame
        mottle(c, u, v, u + 2 * (w + d), v + h + d, HELL_STONE_SHADE, 5)
    box(c, *HELL_DOOR_BOX, HELL_DOOR)
    x0, y0, x1, y1 = faces(*HELL_DOOR_BOX)[3]   # the front: a spine down the middle, ribs off it
    line(c, (x0 + x1) // 2, y0 + 2, (x0 + x1) // 2, y1 - 3, BONE_SHADE)
    for y in range(y0 + 4, y1 - 4, 3):
        line(c, x0 + 1, y, x1 - 2, y, BONE_SHADE)
    box(c, *HELL_DARK, VOID)
    box(c, *HELL_SKULL, BONE)
    x0, y0, _, _ = faces(*HELL_SKULL)[3]        # the skull's face: two dark eyes over a dark mouth
    c.put(x0, y0, BLACK)
    c.put(x0 + 2, y0, BLACK)
    c.put(x0 + 1, y0 + 2, BLACK)
    box(c, *HELL_BLADE, STEEL)
    for x0, y0, x1, y1 in faces(*HELL_BLADE)[:2]:   # its two broad faces: the long edges darker
        line(c, x0, y0, x0, y1 - 1, HOLLOW_SHADE)
        line(c, x1 - 1, y0, x1 - 1, y1 - 1, HOLLOW_SHADE)
    return c


# A Shrieker's leech (ShriekerLeechModel), as (u, v, w, h, d): its body, the sucker at its front, and a wing (the left
# one mirrored).
LEECH_BODY = rgb(56, 34, 48)
LEECH_BODY_BOX = (0, 0, 5, 4, 7)
LEECH_SUCKER = (24, 0, 3, 3, 1)
LEECH_WING = (0, 11, 5, 0, 4)


def shrieker_leech():
    """A swollen body of dark, oily hide flecked with shade, a small bone mask over its front about a red sucker, and
    wings of the Shrieker's own membrane."""
    c = Canvas(32, 16)
    box(c, *LEECH_BODY_BOX, LEECH_BODY)
    mottle(c, 0, 0, 24, 11, HOLLOW_SHADE, 4)
    c.rect(*faces(*LEECH_BODY_BOX)[3], BONE)   # the front: a mask about the sucker
    box(c, *LEECH_SUCKER, SHRIEKER_TONGUE)
    box(c, *LEECH_WING, SHRIEKER_WING)
    return c


# Grand Fisher's boxes (GrandFisherModel), as (u, v, w, h, d). One net serves both arms with their claws, and one
# both legs with theirs, the left ones mirrored.
GRAND_FISHER_FUR = rgb(96, 84, 72)
GRAND_FISHER_FUR_SHADE = rgb(70, 60, 52)
GRAND_FISHER_CLAW = rgb(176, 32, 40)
GRAND_FISHER_SKIN = rgb(158, 124, 118)
GRAND_FISHER_BODY = (0, 0, 14, 15, 11)
GRAND_FISHER_HEAD = (52, 0, 12, 10, 9)
GRAND_FISHER_EAR = (96, 0, 3, 3, 1)
GRAND_FISHER_STALK_ROOT = (96, 6, 2, 3, 2)
GRAND_FISHER_ARM = (0, 28, 5, 15, 5)
GRAND_FISHER_HAND = (22, 28, 5, 4, 2)
GRAND_FISHER_FOOT = (22, 36, 6, 2, 2)
GRAND_FISHER_LEG = (40, 28, 6, 8, 6)
GRAND_FISHER_TAIL = (66, 28, 2, 2, 16)


def grand_fisher():
    """Shaggy grey-brown fur over a hunched body, long arms and thick legs, red bird-like claws on the hands and feet,
    bare pink skin inside the ears, on the stalk's root and down the long tail, and the hole through the chest."""
    c = Canvas(128, 64)
    for part in (GRAND_FISHER_BODY, GRAND_FISHER_HEAD, GRAND_FISHER_ARM, GRAND_FISHER_LEG):
        box(c, *part, GRAND_FISHER_FUR)
    mottle(c, 0, 0, 94, 48, GRAND_FISHER_FUR_SHADE, 4)
    box(c, *GRAND_FISHER_EAR, GRAND_FISHER_FUR)
    c.rect(*faces(*GRAND_FISHER_EAR)[3], GRAND_FISHER_SKIN)   # the inside of the ear, at its front
    box(c, *GRAND_FISHER_STALK_ROOT, GRAND_FISHER_SKIN)
    box(c, *GRAND_FISHER_TAIL, GRAND_FISHER_SKIN)
    paint_where(c, faces(*GRAND_FISHER_TAIL), GRAND_FISHER_FUR_SHADE, lambda x, y: (x + y) % 4 == 0)  # its rings
    box(c, *GRAND_FISHER_HAND, GRAND_FISHER_CLAW)
    box(c, *GRAND_FISHER_FOOT, GRAND_FISHER_CLAW)
    x0, y0, x1, y1 = faces(*GRAND_FISHER_BODY)[3]   # the front of the chest: the hole, high in its middle
    c.rect(x0 + 5, y0 + 3, x1 - 5, y0 + 7, VOID)
    return c


def grand_fisher_mask():
    """A broad bone face over the front of the head: two great round eyes, a short ridge between them, and a wide mouth
    of long teeth along its foot; the front of the crown is bone too, so the mask shows from above."""
    c = Canvas(128, 64)
    x0, y0, x1, y1 = faces(*GRAND_FISHER_HEAD)[3]   # the front: (61, 9) to (73, 19)
    c.rect(x0, y0, x1, y1, BONE)
    for left in (x0 + 1, x1 - 5):                   # the eyes, rounded by their corners left as bone
        c.rect(left, y0 + 1, left + 4, y0 + 5, VOID)
        for x, y in ((left, y0 + 1), (left + 3, y0 + 1), (left, y0 + 4), (left + 3, y0 + 4)):
            c.put(x, y, BONE)
    c.rect(x0 + 5, y0 + 1, x1 - 5, y0 + 6, BONE_SHADE)   # the ridge between them
    c.rect(x0 + 1, y1 - 4, x1 - 1, y1 - 1, VOID)         # the mouth, and its long teeth from above and below
    for x in range(x0 + 1, x1 - 1, 2):
        c.rect(x, y1 - 4, x + 1, y1 - 2, BONE)
        c.put(x + 1, y1 - 2, BONE)
    tx0, ty0, tx1, ty1 = faces(*GRAND_FISHER_HEAD)[0]   # the top: its front rows, nearest v + d
    c.rect(tx0, ty1 - 3, tx1, ty1, BONE)
    return c


# A Vasto Lorde: a person's shape, in the humanoid layout the zombie's layer uses (the left arm and leg mirror the right
# ones' nets), each box as (u, v, w, h, d).
VASTO_HEAD = (0, 0, 8, 8, 8)
VASTO_BODY = (16, 16, 8, 12, 4)
VASTO_ARM = (40, 16, 4, 12, 4)
VASTO_LEG = (0, 16, 4, 12, 4)
# The bone of the looks, each net in the texture's lower half, which the humanoid mesh leaves free: the plated look's
# plate over the top of the chest and its pauldron over each shoulder (the left mirroring the right), on the body; the
# horned look's two horns and the crested look's crest, on the mask.
VASTO_PLATE = (36, 32, 8, 3, 1)
VASTO_PAULDRON = (0, 48, 5, 2, 5)
VASTO_HORNS = ((0, 32, 2, 5, 2), (8, 32, 2, 5, 2))
VASTO_CREST = (16, 32, 1, 3, 8)


def vasto_lorde():
    """A Vasto Lorde's hide: black and faintly mottled over the head, body, arm and leg, the hole through the middle of
    the chest, and bone-white claws round the last row of each hand and foot; and the plated look's bone, shaded along
    the foot of each side. The hat layer stays clear."""
    c = Canvas(64, 64)
    for part in (VASTO_HEAD, VASTO_BODY, VASTO_ARM, VASTO_LEG):
        box(c, *part, HOLLOW_BLACK)
    mottle(c, 0, 0, 56, 32, HOLLOW_SHADE, 5)
    x0, y0, x1, y1 = faces(*VASTO_BODY)[3]   # the chest's front: (20, 20) to (28, 32)
    hole(c, x0 + 2, y0 + 5)
    # The corners it rounds off its rim are cleared, which on a hide would be holes right through: hide again.
    paint_where(c, [(x0, y0, x1, y1)], HOLLOW_BLACK, lambda x, y: c.get(x, y)[3] == 0)
    for part in (VASTO_ARM, VASTO_LEG):
        for x0, y0, x1, y1 in faces(*part)[2:]:   # its right, front, left and back, each its last row
            c.rect(x0, y1 - 1, x1, y1, BONE)
    for part in (VASTO_PLATE, VASTO_PAULDRON):
        box(c, *part, BONE)
        for x0, y0, x1, y1 in faces(*part)[2:]:
            c.rect(x0, y1 - 1, x1, y1, BONE_SHADE)
    return c


def vasto_lorde_mask():
    """A narrow bone face over the front of the head: two slits for eyes slanting down towards a shaded ridge between
    them, and a mouth of fangs along its foot; the face wraps a pixel round each side, and the crown's front rows are
    bone too, so the mask shows from aside and above. The horned look's horns and the crested look's crest are bone,
    the horns shaded at the back and the crest along its left."""
    c = Canvas(64, 64)
    x0, y0, x1, y1 = faces(*VASTO_HEAD)[3]   # the front: (8, 8) to (16, 16)
    c.rect(x0, y0, x1, y1, BONE)
    c.rect(x0 + 3, y0 + 1, x0 + 5, y0 + 5, BONE_SHADE)
    for dx, dy in ((1, 3), (2, 3), (2, 4), (5, 3), (6, 3), (5, 4)):
        c.put(x0 + dx, y0 + dy, VOID)
    c.rect(x0 + 1, y0 + 6, x1 - 1, y0 + 7, VOID)
    for dx in (2, 5):                         # the fangs, from above
        c.put(x0 + dx, y0 + 6, BONE)
    rx0, ry0, rx1, ry1 = faces(*VASTO_HEAD)[2]   # the right side: its column nearest the front
    c.rect(rx1 - 1, ry0, rx1, ry1 - 1, BONE)
    lx0, ly0, lx1, ly1 = faces(*VASTO_HEAD)[4]   # the left side: its column nearest the front
    c.rect(lx0, ly0, lx0 + 1, ly1 - 1, BONE)
    tx0, ty0, tx1, ty1 = faces(*VASTO_HEAD)[0]   # the crown: its front rows, nearest v + d
    c.rect(tx0, ty1 - 2, tx1, ty1, BONE)
    for horn in VASTO_HORNS:
        box(c, *horn, BONE)
        c.rect(*faces(*horn)[5], BONE_SHADE)
    box(c, *VASTO_CREST, BONE)
    c.rect(*faces(*VASTO_CREST)[4], BONE_SHADE)
    return c


# Runuganga's boxes (RunugangaModel) as (u, v, w, h, d), and his colours: grey sand grained darker, a brown cloth,
# darker bands, and the paler packed sand of his face.
RUNU_BASE = (0, 0, 16, 14, 12)
RUNU_WAIST = (56, 0, 17, 4, 13)
RUNU_TURRET = (116, 0, 3, 3, 3)
RUNU_ARM = (116, 6, 3, 9, 3)
RUNU_TORSO = (0, 26, 14, 18, 10)
RUNU_HEAD = (48, 26, 10, 11, 10)
RUNU_FOREARM = (88, 26, 7, 12, 7)
RUNU_BAND = (48, 47, 8, 2, 8)
RUNU_SAND = rgb(176, 172, 160)
RUNU_GRAIN = rgb(150, 146, 134)
RUNU_CLOTH = rgb(112, 92, 70)
RUNU_CLOTH_FOLD = rgb(88, 72, 56)
RUNU_BAND_GREY = rgb(96, 92, 84)
RUNU_FACE = rgb(214, 210, 198)


def runuganga():
    """Grained grey sand, a folded brown cloth at the waist, darker wrist bands, and the hole through the chest."""
    c = Canvas(128, 64)
    for part in (RUNU_BASE, RUNU_TURRET, RUNU_ARM, RUNU_TORSO, RUNU_HEAD, RUNU_FOREARM):
        box(c, *part, RUNU_SAND)
    mottle(c, 0, 0, 128, 64, RUNU_GRAIN, 5, seed=3)
    box(c, *RUNU_WAIST, RUNU_CLOTH)
    paint_where(c, faces(*RUNU_WAIST)[2:], RUNU_CLOTH_FOLD, lambda x, y: x % 4 == 0)
    box(c, *RUNU_BAND, RUNU_BAND_GREY)
    for x0, y0, x1, y1 in (faces(*RUNU_TORSO)[3], faces(*RUNU_TORSO)[5]):   # the chest's front and its back
        c.rect(x0 + 4, y0 + 5, x1 - 4, y0 + 11, VOID)
    return c


def runuganga_mask():
    """His face, the mask a Hollow is struck in: pale packed sand under a shaded brow, dark eyes and mouth."""
    c = Canvas(128, 64)
    x0, y0, x1, y1 = faces(*RUNU_HEAD)[3]   # the front: (58, 36) to (68, 47)
    c.rect(x0, y0, x1, y1, RUNU_FACE)
    c.rect(x0 + 1, y0 + 1, x1 - 1, y0 + 2, RUNU_GRAIN)
    c.rect(x0 + 2, y0 + 3, x0 + 4, y0 + 5, VOID)
    c.rect(x1 - 4, y0 + 3, x1 - 2, y0 + 5, VOID)
    c.rect(x0 + 3, y0 + 7, x1 - 3, y0 + 9, VOID)
    return c


# Grand Fisher's lure: a small girl, on the slim player skin's layout, and the stalk she hangs from.
LURE_SKIN = rgb(238, 206, 186)
LURE_HAIR = rgb(58, 40, 34)
LURE_DRESS = rgb(176, 198, 224)
LURE_SHOES = rgb(120, 52, 58)
LURE_TEAR = rgb(150, 196, 236)
STALK_FLESH = rgb(150, 118, 112)
STALK_RING = rgb(112, 84, 80)


def grand_fisher_lure():
    """A small girl in the slim player skin's layout: pale skin, long dark hair over the top, back and sides of the head
    and a fringe down the face, her eyes shut tight over tears running down her cheeks, a pale blue dress with short
    sleeves and a skirt to the knee, and red shoes. Every overlay layer stays clear."""
    c = Canvas(64, 64)
    # Head, body, right arm, left arm (slim, three wide), right leg, left leg: where each net starts, and the box's size.
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 3, 12, 4), (32, 48, 3, 12, 4),
                          (0, 16, 4, 12, 4), (16, 48, 4, 12, 4)):
        box(c, u, v, w, h, d, LURE_SKIN)
    c.rect(8, 0, 16, 8, LURE_HAIR)        # the top of the head
    c.rect(0, 8, 8, 16, LURE_HAIR)        # its right side, the hair down to the jaw
    c.rect(16, 8, 32, 16, LURE_HAIR)      # its left side and back
    c.rect(8, 8, 16, 10, LURE_HAIR)       # the fringe, two rows down the face
    c.rect(9, 11, 11, 12, VOID)           # eyes shut tight, and the tears beneath them
    c.rect(13, 11, 15, 12, VOID)
    for x in (9, 14):
        c.rect(x, 12, x + 1, 15, LURE_TEAR)
    # The dress: over the whole body and the shoulders, the sleeves' top three rows and the skirt's top five on each leg.
    for u, v, w, d, rows in ((16, 16, 8, 4, 12), (40, 16, 3, 4, 3), (32, 48, 3, 4, 3), (0, 16, 4, 4, 5),
                             (16, 48, 4, 4, 5)):
        for x0, y0, x1, y1 in faces(u, v, w, 12, d)[2:]:
            c.rect(x0, y0, x1, y0 + rows, LURE_DRESS)
        c.rect(*faces(u, v, w, 12, d)[0], LURE_DRESS)
    for u, v in ((0, 16), (16, 48)):      # the shoes, round the bottom of each leg and under it
        for x0, y0, x1, y1 in faces(u, v, 4, 12, 4)[2:]:
            c.rect(x0, y1 - 2, x1, y1, LURE_SHOES)
        c.rect(*faces(u, v, 4, 12, 4)[1], LURE_SHOES)
    return c


def grand_fisher_stalk():
    """The lure's stalk: dull pink flesh in rings, drawn whole on each face of each segment."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, STALK_FLESH)
    for y in range(1, 16, 4):
        c.rect(0, y, 16, y + 1, STALK_RING)
    mottle(c, 0, 0, 16, 16, STALK_RING, 7)
    return c


def garganta():
    """A tear in the air: black, ragged at the edges and narrow at both ends."""
    c = Canvas(32, 64)
    for y in range(64):
        half = round(14 * math.sin(math.pi * (y + 0.5) / 64)) + (1 if (y // 3) % 2 else 0)
        for x in range(32):
            off = abs(x - 15.5)
            if off < half - 1:
                c.put(x, y, VOID)
            elif off < half:
                c.put(x, y, RIFT_EDGE)
    return c


def denreishinki():
    """A soul pager: a flip phone with a green screen, a row of keys and a stub antenna."""
    c = Canvas(16, 16)
    c.rect(4, 3, 12, 15, DEVICE_EDGE)
    c.rect(5, 4, 11, 14, DEVICE)
    c.rect(5, 4, 11, 8, SCREEN)
    c.rect(4, 9, 12, 10, DEVICE_EDGE)  # the hinge
    for x, y in [(5, 10), (7, 10), (9, 10), (5, 12), (7, 12), (9, 12)]:
        c.put(x, y, KEY)
    c.rect(11, 0, 12, 3, DEVICE_EDGE)  # the antenna
    return c


def hell_butterfly():
    """A Jigokuchō: a black body between purple wings edged in black, two antennae curling up from the head."""
    c = Canvas(16, 16)
    rows = [(2, 11, 14), (3, 10, 15), (4, 9, 16), (5, 9, 16), (6, 9, 15), (7, 9, 14), (8, 9, 13),
            (9, 9, 13), (10, 9, 14), (11, 9, 14), (12, 10, 13)]
    wing = set()
    for y, x0, x1 in rows:  # the right wings, mirrored to the left about the body
        for x in range(x0, x1):
            wing |= {(x, y), (15 - x, y)}
    for x, y in wing:
        inside = all((x + dx, y + dy) in wing for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        c.put(x, y, PURPLE if inside else BLACK)
    c.rect(7, 4, 9, 13, BLACK)  # the body
    for x, y in [(6, 3), (5, 2), (9, 3), (10, 2)]:  # the antennae
        c.put(x, y, BLACK)
    return c


# A Hell Butterfly (HellButterflyModel), as (u, v, w, h, d): its body, its feelers and a wing (the left one mirrored).
BUTTERFLY_BODY = (0, 0, 1, 1, 5)
BUTTERFLY_FEELERS = (14, 0, 3, 0, 2)
BUTTERFLY_WING = (0, 8, 5, 0, 7)
# The right wing seen from above, its tip at the left and its front at the bottom: black, purple within, clear outside.
BUTTERFLY_WING_ROWS = (".#...", ".##..", ".#o##", "..#o#", "##oo#", "#ooo#", "####.")


def loose_hell_butterfly():
    """A Jigokuchō on the wing: a black body, and black swallowtail wings with purple in the middle of them."""
    c = Canvas(32, 16)
    box(c, *BUTTERFLY_BODY, BLACK)
    # Of the feelers and the wings only the top is drawn, seen from below too.
    x0, y0, x1, y1 = faces(*BUTTERFLY_FEELERS)[0]
    for x, y in ((x0 + 1, y0), (x0, y1 - 1), (x1 - 1, y1 - 1)):   # out from the head to two tips in front
        c.put(x, y, BLACK)
    x0, y0, _, _ = faces(*BUTTERFLY_WING)[0]
    for dy, row in enumerate(BUTTERFLY_WING_ROWS):
        for dx, pixel in enumerate(row):
            if pixel != ".":
                c.put(x0 + dx, y0 + dy, PURPLE if pixel == "o" else BLACK)
    return c


def quincy_cross():
    """The Quincy Cross: a silver cross on a short chain, with a pale blue stone where the arms meet."""
    c = Canvas(16, 16)
    line(c, 5, 0, 7, 2, SILVER_SHADE)   # the chain
    line(c, 10, 0, 8, 2, SILVER_SHADE)
    c.rect(7, 3, 9, 15, SILVER)         # the upright, shaded down its right side
    c.rect(8, 3, 9, 15, SILVER_SHADE)
    c.rect(4, 6, 12, 8, SILVER)         # the crossbar, shaded along its bottom
    c.rect(4, 7, 12, 8, SILVER_SHADE)
    c.rect(7, 6, 9, 8, REISHI_EDGE)     # the stone
    c.put(7, 14, SILVER_SHADE)          # the foot
    c.put(8, 14, SILVER_SHADE)
    return c


def heilig_bogen(stage):
    """A drawing function for the Heilig Bogen at a stage of the draw (0, 1 or 2): a bow of reishi
    curving round the bottom left corner, its string pulled back further and its arrow longer at each
    stage. Used while the Cross is drawn, with the vanilla bow's held transforms."""
    def draw():
        c = Canvas(16, 16)
        d = stage + 1
        for y in range(15):
            for x in range(1, 16):
                r = math.hypot(x + 0.5, 16 - (y + 0.5))
                if 12.5 <= r < 13.5:
                    c.put(x, y, REISHI)
                elif 11.5 <= r < 12.5:
                    c.put(x, y, REISHI_EDGE)
        mx, my = 6 - d, 9 + d                # where the string is drawn back to
        line(c, 1, 3, mx, my, REISHI_CORE)
        line(c, mx, my, 12, 14, REISHI_CORE)
        length = 3 + 2 * d
        ex, ey = mx + length, my - length    # the arrow's tip, with two barbs behind it
        line(c, mx, my, ex, ey, REISHI_CORE)
        c.put(ex - 1, ey, REISHI)
        c.put(ex, ey + 1, REISHI)
        return c
    draw.__name__ = "heilig_bogen_%d" % stage
    return draw


def quincy_tunic_icon():
    c = Canvas(16, 16)
    c.rect(4, 3, 12, 14, QUINCY_WHITE)   # body
    c.rect(1, 4, 4, 10, QUINCY_WHITE)    # sleeves, with blue cuffs
    c.rect(12, 4, 15, 10, QUINCY_WHITE)
    c.rect(1, 9, 4, 10, QUINCY_BLUE)
    c.rect(12, 9, 15, 10, QUINCY_BLUE)
    c.rect(6, 1, 10, 3, QUINCY_FOLD)     # the high collar
    c.rect(8, 3, 9, 14, QUINCY_BLUE)     # the seam down the front
    c.rect(4, 13, 12, 14, QUINCY_BLUE)   # hem
    for x, y in [(10, 5), (9, 6), (10, 6), (11, 6), (10, 7)]:  # a small cross on the chest
        c.put(x, y, QUINCY_BLUE)
    return c


def quincy_trousers_icon():
    c = Canvas(16, 16)
    c.rect(4, 2, 12, 4, QUINCY_WHITE)    # waist, with a blue belt
    c.rect(4, 3, 12, 4, QUINCY_BLUE)
    c.rect(4, 4, 7, 15, QUINCY_WHITE)    # legs
    c.rect(9, 4, 12, 15, QUINCY_WHITE)
    c.rect(7, 4, 9, 6, QUINCY_WHITE)     # crotch
    c.rect(5, 6, 6, 15, QUINCY_FOLD)     # creases
    c.rect(10, 6, 11, 15, QUINCY_FOLD)
    return c


def quincy_shoes_icon():
    c = Canvas(16, 16)
    for left in (2, 9):
        c.rect(left, 9, left + 5, 13, QUINCY_WHITE)
        c.rect(left, 13, left + 5, 14, QUINCY_BLUE)  # sole
        c.put(left + 2, 10, QUINCY_FOLD)             # laces
    return c


def quincy_armor_layer_1():
    """The tunic on the body and arms, and the shoes on the legs (the boots use this layer)."""
    c = Canvas(64, 32)
    # Body: a long white tunic with a high collar, a blue seam down the front and a blue hem.
    c.rect(20, 16, 36, 20, QUINCY_WHITE)
    c.rect(16, 20, 40, 32, QUINCY_WHITE)
    c.rect(20, 20, 28, 21, QUINCY_FOLD)
    c.rect(24, 21, 25, 32, QUINCY_BLUE)
    # A small cross on the wearer's left breast: the right half of the front face as drawn.
    for x, y in [(26, 22), (25, 23), (26, 23), (27, 23), (26, 24), (26, 25)]:
        c.put(x, y, QUINCY_BLUE)
    c.rect(16, 31, 40, 32, QUINCY_BLUE)
    # Arms: sleeves to the wrist, with blue cuffs.
    c.rect(44, 16, 48, 20, QUINCY_WHITE)
    c.rect(40, 20, 56, 32, QUINCY_WHITE)
    c.rect(40, 30, 56, 32, QUINCY_BLUE)
    # Legs: white shoes over the bottom three rows on a blue sole; the rest stays bare.
    c.rect(0, 29, 16, 32, QUINCY_WHITE)
    c.rect(0, 31, 16, 32, QUINCY_BLUE)
    c.rect(8, 16, 12, 20, QUINCY_BLUE)
    return c


def quincy_armor_layer_2():
    """The trousers, from a belted waist to just above the shoes."""
    c = Canvas(64, 32)
    c.rect(16, 27, 40, 32, QUINCY_WHITE)  # the waist, low on the body
    c.rect(16, 27, 40, 28, QUINCY_BLUE)   # belt
    c.rect(4, 16, 8, 20, QUINCY_WHITE)    # top of the legs
    c.rect(0, 20, 16, 29, QUINCY_WHITE)
    c.rect(6, 21, 7, 29, QUINCY_FOLD)     # creases, front and back
    c.rect(14, 21, 15, 29, QUINCY_FOLD)
    return c


def wandenreich_cap_icon():
    c = Canvas(16, 16)
    c.rect(3, 4, 13, 9, WANDENREICH_WHITE)    # crown
    c.rect(3, 8, 13, 10, WANDENREICH_BLACK)   # band
    c.rect(2, 10, 10, 12, WANDENREICH_BLACK)  # peak
    for x, y in [(8, 5), (7, 6), (8, 6), (9, 6), (8, 7)]:  # a silver plus on the front
        c.put(x, y, WANDENREICH_SILVER)
    return c


def wandenreich_coat_icon():
    c = Canvas(16, 16)
    c.rect(4, 2, 12, 15, WANDENREICH_WHITE)   # body
    c.rect(1, 3, 4, 11, WANDENREICH_WHITE)    # sleeves, with black cuffs
    c.rect(12, 3, 15, 11, WANDENREICH_WHITE)
    c.rect(1, 10, 4, 11, WANDENREICH_BLACK)
    c.rect(12, 10, 15, 11, WANDENREICH_BLACK)
    c.rect(5, 1, 11, 3, WANDENREICH_BLACK)    # collar
    c.rect(8, 3, 9, 15, WANDENREICH_BLACK)    # the opening down the front
    for x, y in [(6, 5), (6, 8), (6, 11), (10, 5), (10, 8), (10, 11)]:  # two rows of buttons
        c.put(x, y, WANDENREICH_SILVER)
    c.rect(4, 14, 12, 15, WANDENREICH_BLACK)  # hem
    return c


def wandenreich_trousers_icon():
    c = Canvas(16, 16)
    c.rect(4, 2, 12, 4, WANDENREICH_WHITE)    # waist, with a black belt
    c.rect(4, 3, 12, 4, WANDENREICH_BLACK)
    c.rect(4, 4, 7, 15, WANDENREICH_WHITE)    # legs
    c.rect(9, 4, 12, 15, WANDENREICH_WHITE)
    c.rect(7, 4, 9, 6, WANDENREICH_WHITE)     # crotch
    c.rect(4, 6, 5, 15, WANDENREICH_BLACK)    # stripes down the outer seams
    c.rect(11, 6, 12, 15, WANDENREICH_BLACK)
    return c


def wandenreich_boots_icon():
    c = Canvas(16, 16)
    for left in (2, 9):
        c.rect(left, 6, left + 5, 13, WANDENREICH_WHITE)  # shaft
        c.rect(left, 6, left + 5, 7, WANDENREICH_BLACK)   # top band
        c.rect(left, 13, left + 5, 14, WANDENREICH_BLACK)  # sole
        c.put(left + 2, 9, WANDENREICH_FOLD)               # lace
    return c


def wandenreich_armor_layer_1():
    """The cap on the head, the coat on the body and arms, and the boots on the legs (the boots use
    this layer)."""
    c = Canvas(64, 32)
    # Head: the top face is the crown; each side face is white for three rows above a black band,
    # the rest left clear so the face shows; the front also has the peak and a silver plus.
    c.rect(8, 0, 16, 8, WANDENREICH_WHITE)
    c.rect(0, 8, 32, 11, WANDENREICH_WHITE)
    c.rect(0, 11, 32, 12, WANDENREICH_BLACK)
    c.rect(8, 11, 16, 12, WANDENREICH_BLACK)
    for x, y in [(12, 8), (11, 9), (12, 9), (13, 9), (12, 10)]:
        c.put(x, y, WANDENREICH_SILVER)
    # Body: a long white coat with a black collar, a black opening down the front between two rows of
    # silver buttons, folds at the sides and a black hem.
    c.rect(20, 16, 36, 20, WANDENREICH_WHITE)
    c.rect(16, 20, 40, 32, WANDENREICH_WHITE)
    c.rect(20, 20, 28, 21, WANDENREICH_BLACK)
    c.rect(24, 21, 25, 32, WANDENREICH_BLACK)
    for x, y in [(22, 23), (22, 26), (22, 29), (26, 23), (26, 26), (26, 29)]:
        c.put(x, y, WANDENREICH_SILVER)
    c.rect(16, 31, 40, 32, WANDENREICH_BLACK)
    c.rect(17, 22, 18, 31, WANDENREICH_FOLD)
    c.rect(33, 22, 34, 31, WANDENREICH_FOLD)
    # Arms: sleeves to the wrist, with black cuffs.
    c.rect(44, 16, 48, 20, WANDENREICH_WHITE)
    c.rect(40, 20, 56, 32, WANDENREICH_WHITE)
    c.rect(40, 30, 56, 32, WANDENREICH_BLACK)
    # Legs: white boots over the bottom five rows, a black band at the top and a black sole.
    c.rect(0, 27, 16, 32, WANDENREICH_WHITE)
    c.rect(0, 31, 16, 32, WANDENREICH_BLACK)
    c.rect(8, 16, 12, 20, WANDENREICH_BLACK)
    c.rect(0, 27, 16, 28, WANDENREICH_BLACK)
    return c


def wandenreich_armor_layer_2():
    """The trousers, from a belted waist to the tops of the boots, with black stripes."""
    c = Canvas(64, 32)
    c.rect(16, 27, 40, 32, WANDENREICH_WHITE)  # the waist, low on the body
    c.rect(16, 27, 40, 28, WANDENREICH_BLACK)  # belt
    c.rect(4, 16, 8, 20, WANDENREICH_WHITE)    # top of the legs
    c.rect(0, 20, 16, 29, WANDENREICH_WHITE)
    c.rect(0, 20, 1, 29, WANDENREICH_BLACK)    # stripes
    c.rect(8, 20, 9, 29, WANDENREICH_BLACK)
    c.rect(6, 21, 7, 29, WANDENREICH_FOLD)     # creases
    c.rect(14, 21, 15, 29, WANDENREICH_FOLD)
    return c


def arrancar_jacket_icon():
    c = Canvas(16, 16)
    c.rect(4, 2, 12, 15, ARRANCAR_WHITE)      # body
    c.rect(1, 3, 4, 12, ARRANCAR_WHITE)       # sleeves, with black cuffs
    c.rect(12, 3, 15, 12, ARRANCAR_WHITE)
    c.rect(1, 11, 4, 12, ARRANCAR_BLACK)
    c.rect(12, 11, 15, 12, ARRANCAR_BLACK)
    for x, y in [(5, 2), (6, 3), (7, 4), (10, 2), (9, 3), (8, 4)]:  # the lapels' edges, meeting in a V
        c.put(x, y, ARRANCAR_BLACK)
    c.rect(4, 10, 12, 12, ARRANCAR_BLACK)     # sash
    c.rect(5, 12, 6, 15, ARRANCAR_FOLD)       # a fold below it
    return c


def arrancar_hakama_icon():
    c = Canvas(16, 16)
    c.rect(3, 2, 13, 4, ARRANCAR_WHITE)       # waist, under the black sash
    c.rect(3, 2, 13, 3, ARRANCAR_BLACK)
    c.rect(2, 4, 7, 15, ARRANCAR_WHITE)       # wide legs
    c.rect(9, 4, 14, 15, ARRANCAR_WHITE)
    c.rect(7, 4, 9, 7, ARRANCAR_WHITE)        # crotch
    c.rect(4, 6, 5, 15, ARRANCAR_FOLD)        # pleats
    c.rect(11, 6, 12, 15, ARRANCAR_FOLD)
    return c


def arrancar_zori_icon():
    c = Canvas(16, 16)
    for left in (2, 9):
        c.rect(left + 1, 6, left + 4, 12, ARRANCAR_BLACK)  # tabi
        c.rect(left, 12, left + 5, 14, ARRANCAR_WHITE)     # sole
        c.put(left + 1, 11, ARRANCAR_WHITE)                # the thong over the foot
        c.put(left + 3, 11, ARRANCAR_WHITE)
    return c


def arrancar_uniform_layer_1():
    """The jacket on the body and arms, and the zori over black tabi on the legs (the zori use this layer). The head
    stays clear: the uniform has no headpiece."""
    c = Canvas(64, 32)
    # Body: a white jacket whose lapels meet in a black-edged V at the front, a black sash low round the waist,
    # and folds at the sides.
    c.rect(20, 16, 36, 20, ARRANCAR_WHITE)
    c.rect(16, 20, 40, 32, ARRANCAR_WHITE)
    for x, y in [(21, 20), (22, 21), (23, 22), (23, 23), (26, 20), (25, 21), (24, 22), (24, 23)]:
        c.put(x, y, ARRANCAR_BLACK)
    c.rect(16, 28, 40, 30, ARRANCAR_BLACK)
    c.rect(17, 22, 18, 28, ARRANCAR_FOLD)
    c.rect(33, 22, 34, 28, ARRANCAR_FOLD)
    # Arms: sleeves to the wrist, with black cuffs.
    c.rect(44, 16, 52, 20, ARRANCAR_WHITE)
    c.rect(40, 20, 56, 32, ARRANCAR_WHITE)
    c.rect(40, 31, 56, 32, ARRANCAR_BLACK)
    # Legs: black tabi over the bottom rows, the white edge and underside of the sole, and a white thong across
    # the front of the foot.
    c.rect(0, 28, 16, 31, ARRANCAR_BLACK)
    c.rect(0, 31, 16, 32, ARRANCAR_WHITE)
    c.rect(8, 16, 12, 20, ARRANCAR_WHITE)
    for x, y in [(4, 29), (5, 30), (6, 30), (7, 29)]:
        c.put(x, y, ARRANCAR_WHITE)
    return c


def arrancar_uniform_layer_2():
    """The hakama, from a black sash low on the waist down to the tabi, pleated all round."""
    c = Canvas(64, 32)
    c.rect(16, 26, 40, 32, ARRANCAR_WHITE)    # the waist, low on the body
    c.rect(16, 27, 40, 29, ARRANCAR_BLACK)    # sash
    c.rect(4, 16, 8, 20, ARRANCAR_WHITE)      # top of the legs
    c.rect(0, 20, 16, 30, ARRANCAR_WHITE)
    for u in range(1, 16, 2):                 # pleats, every other column
        c.rect(u, 22, u + 1, 30, ARRANCAR_FOLD)
    return c


def grimmjow_uniform_layer_1():
    """Grimmjow's jacket: the uniform's, with no sash, open down the whole front between black edges, and cut short at
    the back, so his belly's hole and the 6 low on his back show."""
    c = arrancar_uniform_layer_1()
    c.rect(16, 28, 40, 30, ARRANCAR_WHITE)    # no sash
    c.rect(21, 20, 27, 32, CLEAR)             # open at the front
    c.rect(20, 20, 21, 32, ARRANCAR_BLACK)
    c.rect(27, 20, 28, 32, ARRANCAR_BLACK)
    c.rect(32, 29, 40, 32, CLEAR)             # short at the back
    return c


def grimmjow_uniform_layer_2():
    """Grimmjow's hakama: the uniform's legs, with none of it on the body, so his open jacket shows his belly, and the
    black sash round the top of the legs."""
    c = arrancar_uniform_layer_2()
    c.rect(16, 16, 40, 32, CLEAR)
    c.rect(0, 20, 16, 22, ARRANCAR_BLACK)
    return c


def grimmjow_uniform_layer_1_released():
    """Grimmjow released: no jacket, his chest and back bare, but white plates of bone all round his forearms, where his
    blades stand, and greaves from his knees down over his feet, shaded at the wrist and the sole."""
    c = Canvas(64, 32)
    bone_plate(c, 40, 26, 56, 32)
    bone_plate(c, 0, 25, 16, 32)
    return c


def grimmjow_look():
    """The parts of Grimmjow's look no NPC shares, on GrimmjowModel's boxes: the jaw of bone across his right cheek,
    shaded along its lower edge, with a dark notch between its teeth, its side running back along the cheek, and the
    teeth; and his release's: his ears, deep blue inside, the marks by his eyes, the mane and the fall, streaked down
    their backs, the fall's hem ragged, the tail and its darker tip, his hands' claws, tipped at each corner and shaded
    beneath, his toes' two claws, and his forearm's blade, its outer edge shaded."""
    c = Canvas(64, 64)
    box(c, 0, 0, 3, 2, 1, BONE)
    c.rect(1, 2, 4, 3, BONE_SHADE)
    c.put(2, 1, VOID)
    box(c, 0, 4, 1, 2, 3, BONE_SHADE)
    box(c, 0, 10, 1, 1, 1, TOOTH)
    box(c, 8, 0, 2, 3, 1, GRIMMJOW_HAIR)
    c.rect(9, 2, 11, 4, PANTERA_WRAP)
    for x, y in ((9, 1), (13, 1)):
        c.put(x, y, CLEAR)
    for x, y in ((16, 0), (17, 0), (16, 1), (22, 0), (23, 0), (23, 1)):
        c.put(x, y, PANTERA_WRAP)
    box(c, 24, 0, 8, 8, 1, GRIMMJOW_HAIR)
    box(c, 42, 0, 5, 10, 1, GRIMMJOW_HAIR)
    for x, bottom in ((35, 9), (38, 9), (41, 9), (50, 11), (52, 11)):
        c.rect(x, 1, x + 1, bottom, GRIMMJOW_HAIR_SHADE)
    for x in (43, 45, 47, 49, 51, 53):
        c.put(x, 10, CLEAR)
    box(c, 0, 12, 1, 1, 7, GRIMMJOW_HAIR)
    box(c, 16, 12, 1, 1, 6, GRIMMJOW_HAIR_SHADE)
    c.rect(30, 15, 42, 17, BONE)
    c.rect(30, 17, 42, 18, BONE_SHADE)
    for x in (31, 34, 37, 40):
        c.put(x, 17, CLEAR)
    c.rect(36, 12, 39, 15, BONE_SHADE)
    box(c, 42, 12, 3, 1, 2, BONE)
    for x, y in ((45, 13), (45, 14)):
        c.put(x, y, CLEAR)
    box(c, 52, 12, 2, 7, 1, BONE)
    c.rect(52, 13, 53, 20, BONE_SHADE)
    return c


def aaroniero_uniform_layer_1():
    """Aaroniero's coat: the uniform's jacket shut to the neck with a black seam down the front and no sash, its black
    cuffs at the wrist over white gloves. The uniform's zori and hakama go with it as they are."""
    c = arrancar_uniform_layer_1()
    c.rect(20, 20, 28, 32, ARRANCAR_WHITE)
    c.rect(16, 28, 40, 30, ARRANCAR_WHITE)
    c.rect(23, 20, 24, 32, ARRANCAR_BLACK)
    c.rect(40, 31, 56, 32, ARRANCAR_WHITE)
    c.rect(40, 28, 56, 29, ARRANCAR_BLACK)
    return c


def legless(base):
    """A drawing function for a uniform's layer with nothing on its legs, for a body that has none."""
    def draw():
        c = base()
        c.rect(0, 16, 16, 32, CLEAR)
        return c
    draw.__name__ = base.__name__ + "_legless"
    return draw


def aaroniero():
    """Aaroniero's skin, an Arrancar NPC's with a dead lieutenant's face on its head: black hair falling in spikes over the
    brow, longest at the sides, blue-green eyes with a lash under the outside of each, and a straight mouth."""
    c = arrancar_npc()
    c.rect(8, 10, 16, 16, ARRANCAR_SKIN)
    for x, bottom in ((8, 13), (9, 11), (11, 12), (12, 11), (14, 11), (15, 13)):
        c.rect(x, 10, x + 1, bottom, HOLLOW_BLACK)
    for outer, inner in ((9, 10), (14, 13)):
        c.put(outer, 12, WHITE)
        c.put(inner, 12, AARONIERO_EYE)
        c.put(outer, 13, VOID)
    c.rect(11, 14, 13, 15, AARONIERO_LIP)
    return c


def aaroniero_look():
    """Aaroniero's mask, capsule and collar, on AaronieroModel's boxes: the mask white bone, shaded round its foot and its
    crown's, with eight dark holes in two columns down its face; the capsule clear glass, its edges and a glint down each
    side drawn, the liquid in it a red seen through, and the two heads in that pale, with dark eyes and mouths; the collar
    white cloth in pleats, its lower edge notched; his hair black, streaked lighter; his bared hand's tentacles purple
    flesh, paler suckers down them; and in the right half his release's mass, three steps of that flesh flecked darker,
    its tentacles' three pieces, and an eaten Hollow's mask of bone, its eyes and open mouth dark."""
    c = Canvas(128, 64)
    box(c, 0, 0, 9, 14, 9, BONE)
    c.rect(0, 22, 36, 23, BONE_SHADE)
    for y in (13, 15, 17, 19):
        c.put(11, y, VOID)
        c.put(15, y, VOID)
    box(c, 36, 0, 7, 2, 7, BONE)
    c.rect(36, 8, 64, 9, BONE_SHADE)
    box(c, 0, 24, 12, 2, 12, ARRANCAR_WHITE)
    paint_where(c, faces(0, 24, 12, 2, 12), ARRANCAR_FOLD, lambda x, y: x % 2 == 0)
    for x in range(0, 48, 4):
        c.put(x, 37, CLEAR)
    for x0, y0, x1, y1 in faces(0, 38, 7, 12, 7):
        paint_where(c, [(x0, y0, x1, y1)], AARONIERO_GLASS, lambda x, y: x in (x0, x1 - 1) or y in (y0, y1 - 1)
                    or x == x0 + 1 and y0 + 2 <= y < y0 + 5)
    for u in (28, 40):
        box(c, u, 38, 3, 3, 3, AARONIERO_HEAD)
        c.put(u + 3, 41, VOID)
        c.put(u + 5, 41, VOID)
    c.put(32, 43, VOID)
    c.rect(43, 43, 46, 44, VOID)
    box(c, 52, 38, 4, 2, 2, AARONIERO_HEAD)
    box(c, 52, 42, 2, 4, 2, AARONIERO_HEAD)
    box(c, 28, 44, 6, 11, 6, AARONIERO_LIQUID)
    for u, v, w, h, d, skin, mark in ((48, 24, 2, 2, 2, HOLLOW_BLACK, HOLLOW_SHADE), (56, 24, 1, 2, 1, HOLLOW_BLACK, None),
                                      (36, 9, 6, 4, 6, AARONIERO_FLESH, GLOTONERIA_WRAP),
                                      (48, 30, 2, 4, 2, AARONIERO_FLESH, AARONIERO_SUCKER),
                                      (56, 30, 1, 3, 1, AARONIERO_FLESH, None),
                                      (64, 0, 16, 7, 16, AARONIERO_FLESH, None),
                                      (64, 23, 10, 10, 10, AARONIERO_FLESH, None),
                                      (104, 23, 6, 5, 5, AARONIERO_FLESH, None),
                                      (104, 33, 3, 5, 3, AARONIERO_FLESH, AARONIERO_SUCKER),
                                      (116, 33, 2, 4, 2, AARONIERO_FLESH, AARONIERO_SUCKER),
                                      (124, 33, 1, 4, 1, AARONIERO_FLESH, None)):
        box(c, u, v, w, h, d, skin)
        if mark:
            paint_where(c, faces(u, v, w, h, d)[2:], mark, lambda x, y: x % 2 == 0 and (x // 2 + y) % 2 == 0)
    mottle(c, 64, 0, 128, 33, GLOTONERIA_WRAP, 5)
    mottle(c, 64, 33, 104, 43, GLOTONERIA_WRAP, 5)
    box(c, 64, 44, 4, 5, 2, BONE_SHADE)
    c.rect(66, 46, 70, 51, BONE)
    for x, y in ((66, 47), (69, 47), (66, 48), (69, 48), (67, 50), (68, 50)):
        c.put(x, y, VOID)
    return c


def szayelaporro_uniform_layer_1():
    """Szayelaporro's coat: the uniform's jacket shut to the neck with no sash, a fold where it closes, its black cuffs at the
    wrist over white gloves. The uniform's zori and hakama go with it as they are."""
    c = aaroniero_uniform_layer_1()
    c.rect(23, 20, 24, 32, ARRANCAR_FOLD)
    return c


def szayelaporro_uniform_layer_1_released():
    """Szayelaporro released: a thin white robe in segments, from his neck to his waist and down over his wrists, with
    nothing on the legs he then has not."""
    c = Canvas(64, 32)
    for x0, y0, x1, y1 in ((20, 16, 36, 20), (44, 16, 52, 20), (16, 20, 56, 32)):
        c.rect(x0, y0, x1, y1, ARRANCAR_WHITE)
    for y in (22, 25, 28, 31):
        c.rect(16, y, 56, y + 1, ARRANCAR_FOLD)
    return c


def szayelaporro():
    """Szayelaporro's skin, an Arrancar NPC's in pink hair, streaked at the fringe, one lock of it falling between his
    eyes, which are amber. His collar hides his mouth, so none is drawn."""
    c = recoloured(arrancar_npc, {HOLLOW_BLACK: SZAYELAPORRO_HAIR})()
    for x, y in ((9, 9), (9, 10), (11, 8), (11, 9), (14, 9), (14, 10)):
        c.put(x, y, SZAYELAPORRO_HAIR_SHADE)
    c.put(12, 11, SZAYELAPORRO_HAIR)
    for outer, inner in ((9, 10), (14, 13)):
        c.put(outer, 12, WHITE)
        c.put(inner, 12, SZAYELAPORRO_EYE)
    return c


def szayelaporro_look():
    """The parts of Szayelaporro's look no NPC shares, on SzayelaporroModel's boxes: the spectacle frame, two rims of bone,
    shaded below, and the bridge between them, clear within; his hair, streaked, its ends ragged; the collar, white, with
    three black stripes down its front; and one half of his coat's tails, folded, hemmed in black. Under them his release's:
    a strand of his skirt, shaded at its foot; a finger, dark at the tip; and a wing's three pieces and a twig, beaded."""
    c = Canvas(64, 64)
    for y, xs in ((0, (1, 2, 5, 6)), (1, (0, 3, 4, 7)), (2, (1, 2, 5, 6))):
        for x in xs:
            c.put(x, y, BONE if y == 0 else BONE_SHADE)
    box(c, 16, 0, 9, 10, 1, SZAYELAPORRO_HAIR)
    box(c, 36, 0, 1, 7, 9, SZAYELAPORRO_HAIR)
    for x, bottom in ((28, 9), (31, 7), (34, 10), (38, 14), (41, 16), (48, 15), (51, 13)):
        c.rect(x, 9 if x > 36 else 1, x + 1, bottom, SZAYELAPORRO_HAIR_SHADE)
    for x in (18, 21, 23, 28, 30, 33, 35):
        c.put(x, 10, CLEAR)
    box(c, 0, 16, 11, 2, 10, ARRANCAR_WHITE)
    for x in (12, 15, 18):
        c.rect(x, 26, x + 1, 28, ARRANCAR_BLACK)
    box(c, 42, 16, 5, 8, 6, ARRANCAR_WHITE)
    paint_where(c, [(42, 22, 64, 30)], ARRANCAR_FOLD, lambda x, y: x % 3 == 1)
    c.rect(42, 29, 64, 30, ARRANCAR_BLACK)
    box(c, 0, 32, 2, 17, 1, FORNICARAS_PALE)
    paint_where(c, [(0, 33, 6, 50)], FORNICARAS_SHADE, lambda x, y: x in (0, 2, 5) or y > 47)
    box(c, 8, 32, 1, 8, 1, ARRANCAR_SKIN)
    c.rect(8, 38, 12, 41, FORNICARAS_WINE)
    for u, w, h in ((12, 2, 13), (20, 1, 12), (24, 1, 11), (28, 1, 5)):
        box(c, u, 32, w, h, w, FORNICARAS_PALE)
        mottle(c, u, 32, u + 4 * w, 32 + w + h, FORNICARAS_SHADE, 3)
        mottle(c, u, 32, u + 4 * w, 32 + w + h, FORNICARAS_WINE, 11, u)
    for u in (24, 28):
        c.rect(u, 32, u + 4, 35, FORNICARAS_WINE)
    return c


def servant(name, hair):
    """One of Szayelaporro's servants, on EspadaServantRenderer's boxes: this hair, a white smock hemmed in black, hose."""
    def draw():
        c = recoloured(arrancar_npc, {HOLLOW_BLACK: hair})()
        for net in ((32, 0, 3, 7, 3, hair), (44, 0, 2, 3, 2, hair), (0, 32, 10, 12, 8, ARRANCAR_WHITE),
                    (0, 16, 4, 12, 4, ARRANCAR_BLACK)):
            box(c, *net)
        c.rect(0, 50, 36, 52, ARRANCAR_BLACK)
        c.rect(40, 16, 56, 29, ARRANCAR_WHITE)
        return c
    draw.__name__ = name
    return draw


def soul_copy_eyes():
    """What tells a copy of a soul from the soul, in the player skin layout: on the face, over whatever eyes the skin has,
    two blank white ones, each with a black mark at its four corners. The rest stays clear."""
    c = Canvas(64, 64)
    for x in (9, 13):
        for corner in ((x - 1, 11), (x + 2, 11), (x - 1, 14), (x + 2, 14)):
            c.put(*corner, VOID)
        c.rect(x, 12, x + 2, 14, WHITE)
    return c


def fornicaras():
    """Fornicarás sealed: an Asauchi's blade over a grey-blue wrap, its steel guard rounded out into an atom's orbits."""
    c = recoloured(asauchi, {WRAP: FORNICARAS_WRAP, GUARD: FORNICARAS_GUARD})()
    for x, y in ((3, 8), (2, 9), (2, 11), (4, 13), (6, 13), (7, 12)):
        c.put(x, y, FORNICARAS_GUARD)
    return c


def zommari_uniform_layer_1():
    """Zommari's jacket: the uniform's with no sash, open at the throat in a deeper V between black edges, its own sleeves
    ending short inside the wide ones of his look, so his hands show. The uniform's zori and hakama go with it as they are."""
    c = arrancar_uniform_layer_1()
    c.rect(20, 20, 28, 32, ARRANCAR_WHITE)
    c.rect(16, 28, 40, 30, ARRANCAR_WHITE)
    for y, half in ((20, 2), (21, 2), (22, 1), (23, 1), (24, 0)):
        c.rect(23 - half, y, 25 + half, y + 1, ARRANCAR_BLACK)
        c.rect(24 - half, y, 24 + half, y + 1, CLEAR)
    c.rect(48, 16, 52, 20, CLEAR)
    c.rect(40, 29, 56, 32, CLEAR)
    return c


def open_eye(c, x, y):
    """A small open eye, 5 pixels wide and 3 high: amber in white between dark lids."""
    c.rect(x + 1, y, x + 4, y + 3, HOLLOW_BLACK)
    c.rect(x, y + 1, x + 5, y + 2, HOLLOW_BLACK)
    c.rect(x + 1, y + 1, x + 4, y + 2, WHITE)
    c.put(x + 2, y + 1, ZOMMARI_EYE)


def zommari_uniform_layer_1_released():
    """Zommari released, at twice a uniform's fineness: a close white covering from his neck to his waist and his wrists,
    small open eyes over all of it but where his great ones are, and nothing on his hands or on the legs he then has not."""
    c = Canvas(128, 64)
    for x0, y0, x1, y1 in ((40, 32, 72, 40), (88, 32, 96, 40), (32, 40, 80, 64), (80, 40, 112, 60)):
        c.rect(x0, y0, x1, y1, ARRANCAR_WHITE)
    for x, y in ((46, 54), (34, 46), (58, 50), (69, 42), (72, 48), (67, 53), (82, 45), (81, 52), (88, 45), (88, 54),
                 (107, 43), (107, 53)):
        open_eye(c, x, y)
    return c


def zommari():
    """Zommari's skin, an Arrancar NPC's in dark brown, his head shaved: amber eyes, an ear at each side and a straight, shut
    mouth in the skin's shade, as is the edge of his jaw but at the chin. What marks his brow and his jaw is his look's."""
    c = recoloured(arrancar_npc, {ARRANCAR_SKIN: ZOMMARI_SKIN, HOLLOW_BLACK: ZOMMARI_SKIN})()
    c.rect(0, 15, 10, 16, ZOMMARI_SKIN_SHADE)
    c.rect(14, 15, 32, 16, ZOMMARI_SKIN_SHADE)
    for x in (3, 19):
        c.rect(x, 11, x + 2, 13, ZOMMARI_SKIN_SHADE)
    for outer, inner in ((9, 10), (14, 13)):
        c.put(outer, 12, WHITE)
        c.put(inner, 12, ZOMMARI_EYE)
    c.rect(11, 14, 13, 15, ZOMMARI_SKIN_SHADE)
    return c


def zommari_look():
    """The parts of Zommari's look no NPC shares, on ZommariModel's boxes: before his face, at twice the skin's fineness,
    eight short dark lines on his brow, in two rows, and a dark point up from each side of his jaw, all else clear; the
    collar, white, open before the throat between black edges; a wide sleeve, folded, hemmed in black; and in bone the
    foot and the tip of a point of his mask's, the tip an earring's too, and a bead, shaded beneath.

    Of his release: the skull of his hood, clear before his face but for a brow and a jaw's edge with teeth, a hollow at
    each temple, and in its crown two dark eyes and a nose; his collar and his shoulders' domes in the covering's white,
    lined; a great eye, open, amber between dark lids; a pale plain face, shaven and unsmiling, one eye open and one shut;
    a great eye's back, the same eye shut; eight small eyes, to open over the lines on his brow;
    and a rib's four pieces, shaded towards its edges, so that the grooves between them show."""
    c = Canvas(128, 96)
    for y in (2, 5):
        for x in (1, 5, 9, 13):
            c.rect(x, y, x + 2, y + 1, HOLLOW_BLACK)
    for x in (1, 12):
        c.rect(x, 15, x + 3, 16, HOLLOW_BLACK)
        c.rect(x + 1, 13, x + 2, 15, HOLLOW_BLACK)
    c.rect(16, 11, 62, 14, ARRANCAR_WHITE)
    c.rect(28, 11, 38, 14, ARRANCAR_BLACK)
    c.rect(29, 11, 37, 14, CLEAR)
    box(c, 0, 16, 7, 5, 7, ARRANCAR_WHITE)
    paint_where(c, faces(0, 16, 7, 5, 7)[2:], ARRANCAR_FOLD, lambda x, y: x % 4 == 2)
    c.rect(0, 27, 28, 28, ARRANCAR_BLACK)
    box(c, 32, 16, 2, 2, 2, BONE_SHADE)
    box(c, 40, 16, 1, 2, 1, BONE)
    box(c, 32, 20, 2, 2, 2, BONE)
    c.rect(32, 23, 40, 24, BONE_SHADE)
    box(c, 0, 32, 18, 18, 18, WHITE)
    c.rect(36, 32, 54, 50, CLEAR)
    c.rect(20, 53, 34, 68, CLEAR)
    paint_where(c, [(18, 58, 20, 68), (34, 58, 36, 68)], ARRANCAR_BLACK, lambda x, y: y % 3 == 0)
    for front, back in ((14, 7), (39, 46)):
        left, right = min(front, back), max(front, back)
        c.rect(left, 54, right, 59, BONE_SHADE)
        c.rect(left + 1, 55, right - 1, 58, HOLLOW_BLACK)
        c.rect(min(left, 18 if front < 18 else 36), 63, max(right, 18 if front < 18 else 36), 64, BONE_SHADE)
    box(c, 64, 0, 14, 4, 14, WHITE)
    for x in (79, 87):
        c.rect(x, 14, x + 4, 17, HOLLOW_BLACK)
    c.rect(84, 16, 86, 18, HOLLOW_BLACK)
    box(c, 64, 18, 11, 3, 10, ARRANCAR_WHITE)
    c.rect(64, 30, 106, 31, ARRANCAR_FOLD)
    box(c, 102, 18, 6, 4, 7, ARRANCAR_WHITE)
    c.rect(102, 28, 128, 29, ARRANCAR_FOLD)
    box(c, 106, 29, 4, 1, 5, ARRANCAR_WHITE)
    box(c, 72, 32, 8, 6, 2, ARRANCAR_WHITE)
    for grow, colour in ((0, HOLLOW_BLACK), (1, WHITE), (2, ZOMMARI_EYE)):
        for y, half in ((34, 2), (35, 3), (36, 4), (37, 4), (38, 3), (39, 2)):
            if half - grow > 0 and grow - 1 < y - 34 < 6 - grow:
                c.rect(78 - half + grow, y, 78 + half - grow, y + 1, colour)
    c.rect(77, 36, 79, 38, HOLLOW_BLACK)
    c.rect(84, 36, 92, 37, HOLLOW_BLACK)
    c.rect(86, 37, 90, 38, HOLLOW_BLACK)
    box(c, 72, 40, 12, 14, 2, BONE)
    for x0, x1 in ((74, 76), (84, 86)):
        c.rect(x0, 42, x1, 43, CLEAR)
        c.rect(x0, 54, x1, 56, CLEAR)
    open_eye(c, 75, 46)
    for y in (45, 48):
        for x in (104, 108, 113, 117):
            c.rect(x, y, x + 3, y + 1, HOLLOW_BLACK)
            c.rect(x, y + 1, x + 3, y + 2, WHITE)
            c.put(x + 1, y + 1, ZOMMARI_EYE)
    c.rect(81, 47, 85, 48, BONE_SHADE)
    c.rect(79, 50, 81, 51, BONE_SHADE)
    c.rect(78, 53, 82, 54, BONE_SHADE)
    for u, w, h, d in ((0, 7, 10, 4), (22, 8, 12, 5), (48, 7, 10, 4), (70, 5, 9, 4)):
        box(c, u, 68, w, h, d, ARRANCAR_FOLD)
        c.rect(u + d + 1, 68 + d, u + d + w - 1, 68 + d + h, ARRANCAR_WHITE)
    return c


def brujeria():
    """Brujería sealed: an Asauchi's blade over a rose wrap, its guard round, thick and dark, with short points about it."""
    c = recoloured(asauchi, {WRAP: BRUJERIA_WRAP, GUARD: BRUJERIA_GUARD})()
    for x, y in ((3, 9), (5, 10), (6, 12), (3, 12), (2, 8), (7, 13), (2, 11), (4, 13)):
        c.put(x, y, BRUJERIA_GUARD)
    return c


def murcielago():
    """Murciélago sealed: an Asauchi's blade over a green wrap, its bronze guard drawn out to a point at each side."""
    c = recoloured(asauchi, {WRAP: MURCIELAGO_WRAP, GUARD: MURCIELAGO_GUARD})()
    for x, y in ((3, 8), (2, 7), (7, 12), (8, 13)):
        c.put(x, y, MURCIELAGO_GUARD)
    return c


def nnoitra_uniform_layer_1():
    """Nnoitra's jacket: the uniform's, open from the neck to the belly between black edges, his bare chest within. Its zori
    are black boots here, to the shin, over the white soles."""
    c = arrancar_uniform_layer_1()
    for y in range(20, 26):
        half = 3 if y < 23 else 2 if y < 25 else 1
        c.rect(23 - half, y, 25 + half, y + 1, ARRANCAR_BLACK)
        c.rect(24 - half, y, 24 + half, y + 1, CLEAR)
    c.rect(0, 27, 16, 31, ARRANCAR_BLACK)
    return c


def nnoitra_uniform_layer_1_released():
    """Nnoitra released: his boots and nothing over them, his jacket gone."""
    c = nnoitra_uniform_layer_1()
    c.rect(16, 16, 64, 32, CLEAR)
    return c


def nnoitra_look():
    """The parts of Nnoitra's look no NPC shares, on NnoitraModel's boxes: before his face, at twice the skin's fineness, his
    right eye, narrow under a dark lid, and a grin from cheek to cheek, long teeth in a dark line; the patch, white; the
    hood's round middle, a leaf of its rim, ribbed, edged in black, and its stem; his hair; and a leg of his hakama,
    pleated, hemmed in black, a boot's toe and the tip it curls up in.

    Of his release: before his face again, a gold streak over his right eye and, where the patch was, a dark hollow under a
    rim of bone with a row of teeth; a piece of a horn, ringed; a scythe's pole; its blade's three pieces, edged below; the
    bare upper half of a lower arm, as his skin's are; and the dark, ridged shell over any arm's forearm and hand."""
    c = Canvas(64, 96)
    c.rect(1, 8, 7, 9, HOLLOW_BLACK)
    c.rect(3, 9, 6, 10, WHITE)
    c.rect(4, 9, 5, 10, VOID)
    c.rect(2, 10, 14, 12, HOLLOW_BLACK)
    c.rect(3, 10, 13, 11, CLEAR)
    c.rect(3, 12, 13, 14, TOOTH)
    c.rect(3, 14, 13, 15, HOLLOW_BLACK)
    for x in (5, 8, 10):
        c.rect(x, 12, x + 1, 14, BONE_SHADE)
    box(c, 46, 0, 7, 6, 1, ARRANCAR_WHITE)
    c.rect(47, 6, 54, 7, ARRANCAR_FOLD)
    paint_where(c, [(16, 0, 32, 16)], ARRANCAR_WHITE, lambda x, y: abs(x - 23.5) + abs(y - 7.5) <= 12)
    for y in range(10):
        half = math.ceil(3.3 + (9 - y) * 0.29)
        c.rect(39 - half, y, 39 + half, y + 1, ARRANCAR_WHITE if y else ARRANCAR_BLACK)
    c.rect(38, 1, 40, 10, ARRANCAR_FOLD)
    for u, v, w, h, d in ((0, 16, 9, 8, 1), (20, 16, 1, 7, 8), (38, 16, 2, 13, 1)):
        box(c, u, v, w, h, d, HOLLOW_BLACK)
        paint_where(c, faces(u, v, w, h, d)[2:], HOLLOW_SHADE, lambda x, y: x % 4 == 1)
    box(c, 0, 50, 8, 4, 5, ARRANCAR_WHITE)
    box(c, 0, 34, 7, 8, 7, ARRANCAR_WHITE)
    paint_where(c, faces(0, 34, 7, 8, 7)[2:], ARRANCAR_FOLD, lambda x, y: x % 2 == 0 and y > 41)
    c.rect(0, 48, 28, 49, ARRANCAR_BLACK)
    box(c, 28, 34, 2, 2, 1, ARRANCAR_BLACK)
    box(c, 28, 40, 3, 1, 4, ARRANCAR_BLACK)
    line(c, 45, 21, 50, 23, NNOITRA_GOLD)
    c.rect(53, 20, 60, 22, BONE)
    c.rect(53, 22, 60, 26, VOID)
    paint_where(c, [(53, 22, 60, 24)], TOOTH, lambda x, y: x % 2 == 1)
    for d in range(4, 0, -1):
        box(c, 4, 64, 5, d, d, BONE)
        paint_where(c, faces(4, 64, 5, d, d), BONE_SHADE, lambda x, y: x % 3 == 0)
    box(c, 0, 64, 1, 26, 1, HOLLOW_SHADE)
    for u, h, d in ((4, 4, 7), (20, 3, 7), (36, 2, 7)):
        box(c, u, 72, 1, h, d, STEEL)
        c.rect(u, 72 + d + h - 1, u + 2 * d + 2, 72 + d + h, EDGE)
    box(c, 8, 84, 4, 7, 4, ARRANCAR_SKIN)
    box(c, 24, 84, 4, 6, 4, HOLLOW_BLACK)
    paint_where(c, faces(24, 84, 4, 6, 4)[2:], HOLLOW_SHADE, lambda x, y: y % 2 == 0)
    return c


def tesla():
    """Tesla's skin, an Arrancar NPC's in dark blond hair: a black patch over his right eye, a small blue mark on the cheek
    under it, his coat, shut, and black gloves. Below it TeslaRenderer's own boxes: his hair, the band of his mask, a half of
    his coat's tails, his sword's grip, guard, spike, piece of ring, blade and tip, and a slab of his shield."""
    c = Canvas(64, 128)
    c.rows[:64] = recoloured(arrancar_npc, {HOLLOW_BLACK: TESLA_HAIR})().rows
    c.rect(8, 11, 12, 14, HOLLOW_BLACK)
    line(c, 11, 11, 14, 8, HOLLOW_BLACK)
    c.rect(9, 14, 11, 15, GRIMMJOW_HAIR_SHADE)
    c.rect(16, 16, 40, 32, ARRANCAR_WHITE)
    c.rect(23, 20, 24, 32, ARRANCAR_BLACK)
    for u, v in ((40, 16), (32, 48)):
        box(c, u, v, 4, 12, 4, ARRANCAR_WHITE)
        c.rect(u + 8, v, u + 12, v + 4, ARRANCAR_BLACK)
        c.rect(u, v + 11, u + 16, v + 16, ARRANCAR_BLACK)
    for u, w, h, d in ((0, 9, 9, 1), (20, 1, 6, 6)):
        box(c, u, 64, w, h, d, TESLA_HAIR)
        paint_where(c, faces(u, 64, w, h, d)[2:], TESLA_HAIR_SHADE, lambda x, y: x % 3 == 1)
    box(c, 0, 76, 9, 1, 9, BONE)
    box(c, 36, 64, 5, 10, 6, ARRANCAR_WHITE)
    paint_where(c, [(36, 70, 58, 79)], ARRANCAR_FOLD, lambda x, y: x % 3 == 1)
    c.rect(36, 79, 58, 80, ARRANCAR_BLACK)
    for u, w, h, d, colour in ((0, 1, 8, 1, ARRANCAR_BLACK), (4, 2, 1, 9, SILVER_SHADE), (26, 1, 5, 1, SILVER_SHADE),
                               (30, 1, 1, 3, SILVER_SHADE), (40, 1, 10, 4, SILVER), (50, 1, 2, 2, SILVER)):
        box(c, u, 86, w, h, d, colour)
    paint_where(c, [(40, 90, 50, 100)], STEEL, lambda x, y: x in (41, 42, 46, 47))
    box(c, 0, 100, 1, 20, 8, SILVER_SHADE)
    paint_where(c, faces(0, 100, 1, 20, 8)[2:], STEEL, lambda x, y: y in (108, 109, 126, 127))
    return c


def verruga():
    """Tesla released: his hump, an arm and its fist, dark hide, a rag of sleeve at the shoulder; his belly, his coat open on
    it; a leg of his hakama, hoofed; his skull, its left eye amber, its right a smooth plate; snout, mane, crest and tusk."""
    c = Canvas(128, 64)
    for u, v, w, h, d in ((0, 0, 13, 10, 11), (64, 21, 5, 10, 6), (86, 21, 6, 10, 7)):
        box(c, u, v, w, h, d, HOLLOW_BLACK)
        paint_where(c, faces(u, v, w, h, d), HOLLOW_SHADE, lambda x, y: (y + (x % 6 == 0)) % 3 == 0)
    paint_where(c, [(64, 21, 86, 31)], ARRANCAR_WHITE, lambda x, y: y < 29 + x % 2)
    paint_where(c, [(93, 35, 99, 38)], BONE, lambda x, y: x % 2)
    for u, w, h, d in ((48, 12, 11, 9), (90, 6, 14, 6)):
        box(c, u, 0, w, h, d, ARRANCAR_WHITE)
        paint_where(c, faces(u, 0, w, h, d)[2:], ARRANCAR_FOLD, lambda x, y: x % 3 == 1)
        paint_where(c, [faces(u, 0, w, h, d)[1], (u, h + d - 3, u + 2 * (w + d), h + d)], HOLLOW_BLACK, lambda x, y: True)
    paint_where(c, [(57, 9, 69, 18)], HOLLOW_BLACK, lambda x, y: abs(x - 62.5) < 4 - (y % 3 == 0) - y // 13)
    box(c, 0, 21, 8, 8, 8, BONE)
    mottle(c, 0, 21, 32, 37, BONE_SHADE, 6)
    c.rect(9, 30, 11, 33, BONE_SHADE)
    c.rect(12, 30, 16, 33, VOID)
    c.rect(13, 31, 15, 33, HOLLOW_IRIS)
    for u, v, w, h, d in ((32, 21, 9, 9, 7), (0, 37, 3, 2, 8)):
        box(c, u, v, w, h, d, TESLA_HAIR)
        paint_where(c, faces(u, v, w, h, d), TESLA_HAIR_SHADE, lambda x, y: (x + y // 4) % 3 == 1)
    for u, w, h, d, colour in ((22, 6, 3, 3, BONE_SHADE), (40, 2, 2, 6, BONE_SHADE), (56, 2, 5, 2, TOOTH)):
        box(c, u, 37, w, h, d, colour)
    paint_where(c, [(26, 41, 30, 42)], VOID, lambda x, y: x in (26, 29))
    return c


def santa_teresa():
    """Santa Teresa sealed: a long, dark pole, two great crescents back to back at its head, three large rings at its butt."""
    c = Canvas(32, 32)
    for x, y in ((3, 28), (5, 25), (7, 22)):
        for dx, dy in ((-2, -1), (-2, 0), (-1, 1), (0, 1), (1, 0), (1, -1), (0, -2), (-1, -2)):
            c.put(x + dx, y + dy, STEEL if dy < 0 else SHADE)
    line(c, 8, 22, 24, 6, HOLLOW_BLACK)
    line(c, 8, 21, 24, 5, HOLLOW_SHADE)
    for y in range(32):
        for x in range(32):
            along, across = (x - y - 12) / math.sqrt(2), abs(x + y - 30.5) / math.sqrt(2)
            hollow = math.hypot(along, across - 6.8)
            if math.hypot(along, across - 5.4) <= 5.6 and hollow > 4.2:
                c.put(x, y, EDGE if hollow <= 5.2 else STEEL if hollow <= 6.1 else SHADE)
    return c


def ulquiorra_uniform_layer_1():
    """Ulquiorra's coat: the uniform's jacket with its black sash, its neck open on the hole at his throat between lapels,
    pale as black ones would read as part of it."""
    c = arrancar_uniform_layer_1()
    c.rect(20, 20, 28, 28, ARRANCAR_WHITE)
    for y, half in ((20, 2), (21, 2), (22, 2), (23, 2), (24, 1)):
        c.rect(23 - half, y, 25 + half, y + 1, ARRANCAR_FOLD)
        c.rect(24 - half, y, 24 + half, y + 1, CLEAR)
    return c


def ulquiorra_robe():
    """Ulquiorra's coat once released: the uniform's jacket shut close to his waist, with no sash, its neck open as before."""
    c = ulquiorra_uniform_layer_1()
    c.rect(16, 28, 40, 30, ARRANCAR_WHITE)
    c.rect(23, 25, 24, 32, ARRANCAR_FOLD)
    return c


def ulquiorra_segunda():
    """Ulquiorra's coat released again: gone, his tabi with it, as his skin and his look have what he is then."""
    return Canvas(64, 32)


def ulquiorra_segunda_skin():
    """Ulquiorra's skin released again: black from his elbows and his waist down, ragged where that begins, his feet clawed;
    and the hole at his throat larger, front and back, dark streaks running down his chest from it."""
    c = recoloured(arrancar_npc, {ARRANCAR_SKIN: ULQUIORRA_SKIN, VOID: ULQUIORRA_SKIN})()
    for u, v, w, top in ((0, 16, 4, 0), (16, 48, 4, 0), (40, 16, 4, 7), (32, 48, 4, 7), (16, 16, 8, 9)):
        c.rect(u + 4 + w, v, u + 4 + 2 * w, v + 4, HOLLOW_BLACK)
        paint_where(c, [(u, v + 4, u + 8 + 2 * w, v + 16)], HOLLOW_BLACK, lambda x, y: y >= v + 4 + top - x * 5 % 3)
    for x, y in ((4, 31), (6, 31), (21, 63), (23, 63)):
        c.put(x, y, BAT_BONE)
    for x in (21, 33):
        paint_where(c, [(x, 20, x + 6, 25)], VOID, lambda px, y: px not in (x, x + 5) or y not in (20, 24))
    for x, low in ((22, 27), (23, 26), (24, 29), (25, 27)):
        c.rect(x, 25, x + 1, low, HOLLOW_BLACK)
    return c


def bat_wing(c, u, v, w, top, ribs):
    """A piece of a bat's wing, w wide: black, its bone along the top, ribs from (x, y) to (x, y), and between the feet of
    each two its lower edge cut up in a curve. top(x) is the bone's height."""
    feet = sorted(rib[2:] for rib in ribs)
    for x in range(w):
        low = next(y0 + (y1 - y0) * (x - x0) / (x1 - x0) - 3.4 * math.sin(math.pi * (x - x0) / (x1 - x0))
                   for (x0, y0), (x1, y1) in zip(feet, feet[1:]) if x0 <= x <= x1)
        c.rect(u + x, v + top(x), u + x + 1, v + round(low) + 1, HOLLOW_BLACK)
    for x0, y0, x1, y1 in ribs:
        line(c, u + x0, v + y0, u + x1, v + y1, HOLLOW_SHADE)
    for x in range(w):
        c.rect(u + x, v + top(x), u + x + 1, v + top(x) + 2, BAT_BONE)


def ulquiorra_look():
    """The parts of Ulquiorra's look no NPC shares, on UlquiorraModel's boxes: his face at twice the skin's fineness, with a
    green line down from each eye; his hair, streaked, ragged at its edge; the helmet and the horn, of bone; the collar, clear
    before his mouth between black edges; and a leg of his hakama, a tail of his coat and an end of his sash. Released: the
    face again, its lines black and broad; the helmet's ridge; a lock of long hair; a wing's two pieces; a half of his robe,
    black at its edges, torn at its hem; and the lance, seen through. Released again, all black: a long horn's three pieces;
    of his fur, streaked and ragged at its hem, a sleeve ending in claws, a leg's box and a shoulder's piece; and a piece of
    his tail, ringed."""
    c = Canvas(128, 64)
    for u, colour in ((0, ULQUIORRA_GREEN), (64, HOLLOW_BLACK)):
        for eye, tear in ((u + 2, u + 3), (u + 10, u + 12)):
            c.rect(eye, 7, eye + 4, 8, HOLLOW_BLACK)
            c.rect(eye, 8, eye + 4, 10, WHITE)
            c.rect(eye + 1, 8, eye + 3, 10, ULQUIORRA_GREEN)
            c.rect(tear, 10, tear + 1, 16, colour)
            if u:
                c.rect(tear + (1 if tear < 72 else -1), 10, tear + (2 if tear < 72 else 0), 13, colour)
        c.rect(u + 6, 13, u + 10, 14, ARRANCAR_FOLD)
    c.rect(7, 6, 8, 9, HOLLOW_BLACK)
    box(c, 80, 0, 1, 5, 9, BONE)
    box(c, 100, 0, 3, 14, 1, HOLLOW_BLACK)
    paint_where(c, faces(100, 0, 3, 14, 1)[2:], HOLLOW_SHADE, lambda x, y: x % 3 == 0)
    paint_where(c, faces(100, 0, 3, 14, 1)[2:], CLEAR, lambda x, y: y > 13 - x % 2 * 2)
    bat_wing(c, 64, 16, 16, lambda x: x * 9 // 15, ((0, 0, 0, 23), (0, 0, 8, 21), (15, 9, 15, 17)))
    bat_wing(c, 80, 16, 20, lambda x: (19 - x) * 13 // 19, ((19, 0, 0, 13), (19, 0, 6, 20), (19, 0, 13, 23), (19, 0, 19, 23)))
    box(c, 64, 40, 7, 12, 7, ARRANCAR_WHITE)
    paint_where(c, faces(64, 40, 7, 12, 7)[2:], ARRANCAR_FOLD, lambda x, y: x % 3 == 0 and y > 50)
    paint_where(c, faces(64, 40, 7, 12, 7)[2:], CLEAR, lambda x, y: y > 58 - x * 5 % 4)
    c.rect(77, 47, 78, 57, ARRANCAR_BLACK)
    box(c, 108, 0, 1, 20, 1, LANCE_LIGHT)
    box(c, 112, 0, 2, 10, 2, LANCE_LIGHT)
    for u, w in ((100, 3), (112, 2), (120, 1)):
        box(c, u, 24, w, 5, w, HOLLOW_BLACK)
        paint_where(c, faces(u, 24, w, 5, w)[2:], HOLLOW_SHADE, lambda x, y: x % 3 == 0)
    box(c, 54, 4, 2, 10, 2, HOLLOW_BLACK)
    paint_where(c, faces(54, 4, 2, 10, 2)[2:], HOLLOW_SHADE, lambda x, y: y % 3 == 0)
    for u, v, w, h, d in ((42, 47, 5, 8, 5), (92, 40, 5, 6, 5), (92, 52, 5, 4, 7)):
        box(c, u, v, w, h, d, HOLLOW_BLACK)
        paint_where(c, faces(u, v, w, h, d), HOLLOW_SHADE, lambda x, y: (x * 3 + y // 2) % 4 == 0)
        c.rect(u + d + w, v, u + d + 2 * w, v + d, CLEAR)
        paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y > v + d + h - 1 - x * 5 % 3)
    c.rect(47, 47, 52, 52, CLEAR)
    paint_where(c, [(42, 52, 62, 54)], CLEAR, lambda x, y: y < 52 + x * 5 % 3)
    paint_where(c, [(42, 58, 62, 60)], BAT_BONE, lambda x, y: x % 2 == 0)
    paint_where(c, [(42, 58, 62, 60)], CLEAR, lambda x, y: x % 2 == 1)
    for u, v, w, h, d in ((16, 0, 9, 3, 9), (16, 12, 9, 4, 4), (52, 0, 2, 3, 1)):
        box(c, u, v, w, h, d, HOLLOW_BLACK)
        paint_where(c, faces(u, v, w, h, d), HOLLOW_SHADE, lambda x, y: x % 4 == 1)
        paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y == v + d + h - 1 and x % 3 == 0)
    for u, w, h, d in ((0, 5, 4, 8), (26, 1, 3, 5), (38, 3, 4, 3), (50, 2, 4, 2), (58, 1, 4, 1)):
        box(c, u, 20, w, h, d, BONE)
        paint_where(c, faces(u, 20, w, h, d)[2:], BONE_SHADE, lambda x, y: y == 19 + d + h)
    c.rect(10, 20, 11, 28, BONE_SHADE)
    box(c, 0, 32, 12, 4, 11, ARRANCAR_WHITE)
    c.rect(0, 43, 46, 44, ARRANCAR_BLACK)
    c.rect(12, 43, 22, 47, ARRANCAR_BLACK)
    c.rect(13, 43, 21, 47, CLEAR)
    box(c, 0, 47, 7, 9, 7, ARRANCAR_WHITE)
    paint_where(c, faces(0, 47, 7, 9, 7)[2:], ARRANCAR_FOLD, lambda x, y: x % 2 == 0 and y > 55)
    box(c, 28, 47, 4, 10, 1, ARRANCAR_BLACK)
    c.rect(34, 48, 37, 57, ARRANCAR_WHITE)
    box(c, 38, 47, 1, 5, 1, ARRANCAR_BLACK)
    return c


def ulquiorra_segunda_look():
    """Ulquiorra's look released again: its wings edged and ribbed in a dark green, and his eyes yellow."""
    c = ulquiorra_look()
    for y in range(16, 40):
        for x in range(64, 100):
            c.put(x, y, {BAT_BONE: SEGUNDA_EDGE, HOLLOW_SHADE: SEGUNDA_RIB}.get(c.get(x, y), c.get(x, y)))
    for x in (66, 74):
        c.rect(x, 8, x + 4, 10, ULQUIORRA_GREEN)
        c.rect(x + 1, 8, x + 3, 10, HOLLOW_IRIS)
    return c


def yammy_uniform_layer_1():
    """Yammy's jacket: the uniform's with its black sash, hanging open down to that on the hole in his chest, and with no
    sleeves, as both arms share one texture and the number on his left shoulder shows."""
    c = arrancar_uniform_layer_1()
    c.rect(21, 20, 27, 28, CLEAR)
    c.rect(40, 16, 56, 32, CLEAR)
    return c


def yammy_uniform_layer_2():
    """Yammy's hakama: the uniform's, but no higher on the body than his jacket's sash, so the hole over it shows whole."""
    c = arrancar_uniform_layer_2()
    c.rect(16, 26, 40, 28, CLEAR)
    return c


def yammy_uniform_released():
    """Either of his uniform's layers once he is Ira: nothing."""
    return Canvas(64, 32)


def yammy_last():
    """Yammy's skin in his last rage: his own, in dark red fur from his waist down and on his arms, but for the side of each
    his number may be on, ragged where it begins; and nothing of them past his elbows, where YammyModel's own bend."""
    c = TEXTURES["entity/yammy.png"]()
    paint_where(c, [(16, 20, 40, 32)], YAMMY_FUR, lambda x, y: y >= 29 - x * 5 % 3)
    for u, v, outer in ((40, 16, 0), (32, 48, 8)):
        paint_where(c, [(u, v, u + 16, v + 13)], YAMMY_FUR,
                    lambda x, y: x - u - outer not in range(4) or y >= v + 10 - x * 5 % 3)
        c.rect(u, v + 13, u + 16, v + 16, CLEAR)
        c.rect(u + 8, v, u + 12, v + 4, CLEAR)
    return c


def yammy_look():
    """The parts of Yammy's look no NPC shares, on YammyModel's boxes: his face at twice the skin's fineness, cross, orange
    brows down to its middle, a red mark under each eye and a dark mouth; the jaw of bone, its eight teeth apart up to
    that mouth; a tuft of his hair, ragged below, its tail and a ridge of his skull; his blade's sheath, guard and hilt.

    Of Ira, on the right half: his face again, each mark now a flame up his temple, and the jaw, its teeth shut and its
    sides grown up his cheeks; a ring of his low body, dark below; one leg of the sixteen and a toe; a
    tube of his back, one of an elbow and a knob; a piece of his tail and its club; and the plates, purplish grey."""
    c = Canvas(128, 64)
    for x, y in ((0, 0), (64, 20)):
        for side in (0, 1):
            def put(x0, y0, x1, y1, colour):
                c.rect(x + (16 - x1 if side else x0), y + y0, x + (16 - x0 if side else x1), y + y1, colour)
            put(1, 4, 4, 6, YAMMY_BROW)
            put(3, 5, 7, 7, YAMMY_BROW)
            put(2, 7, 6, 9, WHITE)
            put(4, 7, 6, 9, YAMMY_EYE)
            put(2, 9, 6, 10, YAMMY_MARK)
            put(4, 11, 8, 15, HOLLOW_BLACK)
            if x:
                put(0, 8, 2, 10, YAMMY_MARK)
                put(0, 6, 1, 8, YAMMY_MARK)
                put(4, 10, 6, 11, YAMMY_MARK)
    box(c, 0, 16, 18, 5, 8, BONE)
    c.rect(8, 16, 26, 24, CLEAR)
    c.rect(34, 24, 52, 29, CLEAR)
    c.rect(0, 28, 34, 29, BONE_SHADE)
    paint_where(c, [(0, 24, 34, 26)], CLEAR, lambda x, y: not 5 <= x <= 28 or x % 3 == 1)
    for u, w, h, d in ((0, 3, 5, 3), (26, 1, 10, 1)):
        box(c, u, 30, w, h, d, HOLLOW_BLACK)
        paint_where(c, faces(u, 30, w, h, d)[2:], HOLLOW_SHADE, lambda x, y: x % 3 == 1)
        paint_where(c, faces(u, 30, w, h, d)[2:], CLEAR, lambda x, y: y == 29 + d + h and x % 2 == 0)
    box(c, 36, 30, 1, 1, 7, YAMMY_SKIN_SHADE)
    box(c, 0, 42, 1, 2, 11, ARRANCAR_WHITE)
    box(c, 24, 42, 3, 3, 1, GUARD)
    box(c, 32, 42, 1, 1, 5, YAMMY_MARK)
    box(c, 64, 49, 18, 5, 8, BONE)
    paint_where(c, faces(64, 49, 18, 5, 8)[2:], BONE_SHADE, lambda x, y: y == 61 or y < 59 and x % 3 == 1)
    for u, v, w, h, d, colour, shade in ((64, 0, 12, 7, 4, YAMMY_SKIN, YAMMY_SKIN_SHADE),
                                         (96, 0, 4, 11, 3, YAMMY_SKIN, YAMMY_SKIN_SHADE),
                                         (64, 11, 6, 5, 4, YAMMY_SKIN, YAMMY_SKIN_SHADE),
                                         (110, 0, 2, 2, 1, BONE, BONE_SHADE), (84, 14, 8, 6, 5, BONE, BONE_SHADE),
                                         (110, 3, 2, 6, 2, HOLLOW_BLACK, TUBE_RIM),
                                         (118, 3, 1, 1, 1, HOLLOW_BLACK, HOLLOW_SHADE),
                                         (118, 5, 2, 2, 3, IRA_PLATE, IRA_PLATE_SHADE),
                                         (84, 26, 3, 3, 10, IRA_PLATE, IRA_PLATE_SHADE)):
        box(c, u, v, w, h, d, colour)
        paint_where(c, faces(u, v, w, h, d)[1:], shade, lambda x, y: y == v + d + h - 1 or y < v + d)
    # Dark before and behind each leg and on his flank between them, so that they stand apart from any side.
    for part in (3, 5):
        c.rect(*faces(96, 0, 4, 11, 3)[part], YAMMY_SKIN_DEEP)
    paint_where(c, [faces(64, 0, 12, 7, 4)[2], faces(64, 0, 12, 7, 4)[4]], YAMMY_SKIN_DEEP, lambda x, y: y > 5)
    # The mouths of his tubes.
    c.rect(112, 3, 114, 5, TUBE_RIM)
    paint_where(c, faces(110, 3, 2, 6, 2)[2:], TUBE_RIM, lambda x, y: y == 5)
    return c


def yammy_last_look():
    """The same in his last rage: cracks from his eyes for his flames, and over what he shows no more a tuft of his fur, a
    fist or a foot, its fingers apart, a piece of a ringed horn, and the mantle, open on his chest."""
    c = yammy_look()
    c.rect(64, 29, 80, 31, CLEAR)
    for x, y in ((1, 5), (0, 4), (1, 9), (0, 10), (3, 9), (2, 10), (3, 11), (2, 12), (5, 9), (6, 10), (5, 11)):
        c.put(64 + x, 20 + y, YAMMY_MARK)
        c.put(79 - x, 20 + y, YAMMY_MARK)
    for u, v, w, h, d in ((0, 0, 5, 8, 5), (20, 0, 5, 4, 5), (0, 42, 14, 8, 9)):
        box(c, u, v, w, h, d, YAMMY_FUR)
        paint_where(c, faces(u, v, w, h, d), YAMMY_FUR_SHADE, lambda x, y: (x * 5 + y * 2) % 7 < 2)
        paint_where(c, faces(u, v, w, h, d), YAMMY_FUR_TIP, lambda x, y: (x * 5 + y * 2) % 11 == 5)
    paint_where(c, faces(20, 0, 5, 4, 5)[2:], HOLLOW_BLACK, lambda x, y: y > 6 and x % 5 in (1, 3))
    paint_where(c, faces(0, 42, 14, 8, 9)[1:], CLEAR, lambda x, y: y < 51 or y > 58 - x * 5 % 3 or y > 52 and 10 < x < 21)
    box(c, 40, 0, 3, 6, 3, BONE)
    paint_where(c, faces(40, 0, 3, 6, 3)[2:], BONE_SHADE, lambda x, y: y % 3 == 0)
    return c


def harribel_uniform_layer_1():
    """Harribel's jacket: the uniform's, shut from its collar to its black sash, a fold down the front where it closes."""
    c = arrancar_uniform_layer_1()
    c.rect(20, 20, 28, 28, ARRANCAR_WHITE)
    c.rect(24, 20, 25, 28, ARRANCAR_FOLD)
    return c


def harribel_uniform_layer_1_released():
    """Harribel released: white armour shut from her neck to her waist, over a dark blue suit that shows down the middle, in
    front and behind; long white gloves from over the elbow, their bands level with the armour's, so that where a hanging arm
    lies in the body's plane the two are one colour; and white boots to the knee, a ridge down the shin."""
    c = Canvas(64, 32)
    c.rect(20, 16, 36, 20, BONE)
    c.rect(44, 16, 52, 20, TIBURON_SUIT)
    for x0, x1 in ((16, 40), (40, 56)):
        c.rect(x0, 20, x1, 32, BONE)
        c.rect(x0, 20, x1, 23, TIBURON_SUIT)
        c.rect(x0, 23, x1, 24, BONE_SHADE)
        c.rect(x0, 27, x1, 28, BONE_SHADE)
    for u in (20, 32):
        c.rect(u + 2, 26, u + 6, 32, TIBURON_SUIT)
        c.rect(u + 3, 26, u + 4, 32, TIBURON_SUIT_SHADE)
    bone_plate(c, 0, 24, 16, 32)
    c.rect(8, 16, 12, 20, BONE_SHADE)
    c.rect(0, 24, 16, 25, BONE_SHADE)
    c.rect(5, 25, 7, 31, WHITE)
    return c


def fraccion_skin(skin, hair, right, left, blush=None):
    """The skin of one of an Espada's own Fracción, an Arrancar NPC's in this skin and hair: an eye of each colour, dark
    lashes over them, and a line for the mouth."""
    def draw():
        c = recoloured(arrancar_npc, {ARRANCAR_SKIN: skin, HOLLOW_BLACK: hair})()
        c.rect(9, 10, 15, 11, skin)
        for outer, inner, eye in ((9, 10, right), (14, 13, left)):
            c.put(outer, 11, HOLLOW_BLACK)
            c.put(inner, 11, HOLLOW_BLACK)
            c.put(outer, 12, WHITE)
            c.put(inner, 12, eye)
        if blush:
            c.rect(11, 14, 13, 15, blush)
        return c
    return draw


def apacci():
    """Apacci's skin: fair, dark blue hair, one blue eye and one amber, red under the amber one."""
    c = fraccion_skin(APACCI_SKIN, APACCI_HAIR, APACCI_BLUE, APACCI_AMBER, rgb(206, 158, 138))()
    c.put(13, 13, APACCI_MARK)
    c.put(14, 13, APACCI_MARK)
    c.put(14, 14, APACCI_MARK)
    return c


def apacci_uniform_layer_1(released=False):
    """Apacci's jacket, white, a black line down its front and round its hem, cut off at the elbow; released, brown fur down
    her arms, a cream front and back."""
    c = arrancar_uniform_layer_1()
    if released:
        c.rect(16, 16, 40, 32, CIERVA_FUR)
        c.rect(21, 21, 27, 32, CIERVA_CREAM)
        c.rect(40, 16, 56, 32, CIERVA_FUR)
        c.rect(0, 16, 16, 32, CLEAR)
        mottle(c, 16, 16, 56, 32, CIERVA_FUR_SHADE, 5)
        return c
    c.rect(20, 20, 28, 28, ARRANCAR_WHITE)
    c.rect(23, 20, 25, 28, ARRANCAR_BLACK)
    c.rect(20, 20, 28, 21, ARRANCAR_BLACK)
    c.rect(40, 26, 56, 32, CLEAR)
    c.rect(48, 16, 52, 20, CLEAR)  # her open sleeve's end
    c.rect(40, 25, 56, 26, ARRANCAR_BLACK)
    return c


def apacci_uniform_layer_2(released=False):
    """Apacci's short white skirt over black stockings; released, a deer's legs, paler within."""
    c = arrancar_uniform_layer_2()
    if released:
        c.rect(16, 26, 40, 32, CIERVA_FUR)
        c.rect(0, 16, 16, 32, CIERVA_FUR)
        c.rect(8, 20, 12, 32, CIERVA_FUR_SHADE)
        mottle(c, 0, 16, 40, 32, CIERVA_FUR_SHADE, 5)
        return c
    c.rect(0, 24, 16, 30, ARRANCAR_BLACK)
    return c


def apacci_look():
    """Apacci's own parts, on ApacciModel's boxes: ragged hair, a band of bone and its horn, and a ring of steel, sharp all
    round; and released, antlers, an ear, a ruff of fur with a tail, and hooves with fur over them."""
    c = Canvas(128, 64)
    for u, v, w, h, d in ((0, 0, 9, 4, 9), (0, 13, 9, 4, 5)):
        box(c, u, v, w, h, d, APACCI_HAIR)
        paint_where(c, faces(u, v, w, h, d), APACCI_HAIR_SHADE, lambda x, y: (x + y // 2) % 4 == 1)
        paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y >= v + d + h - 1 - x % 2 and x % 3 != 0)
    for u, v, w, h, d in ((36, 0, 10, 2, 10), (76, 0, 2, 5, 2)):
        for x0, y0, x1, y1 in faces(u, v, w, h, d)[2:]:
            bone_plate(c, x0, y0, x1, y1)
    box(c, 76, 0, 2, 0, 2, BONE)
    for u in (10, 20):  # a ring's two sides
        for y in range(10):
            for x in range(10):
                far = (x - 4.5) ** 2 + (y - 4.5) ** 2
                if 9.0 < far < 26.0:
                    c.put(u + x, 22 + y, EDGE if far > 16.0 else STEEL)
    box(c, 40, 22, 1, 6, 1, CIERVA_HORN)
    box(c, 46, 22, 1, 4, 1, CIERVA_HORN)
    c.rect(46, 23, 50, 24, BONE)
    for u, v, w, h, d in ((52, 22, 11, 5, 7), (0, 34, 3, 5, 2), (32, 34, 4, 2, 1), (10, 34, 6, 5, 6)):
        box(c, u, v, w, h, d, CIERVA_FUR)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, CIERVA_CREAM if u == 52 else CIERVA_FUR_SHADE, 3)
        paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y == v + d + h - 1 and x % 3 == 0)
    box(c, 84, 0, 5, 3, 6, CIERVA_HOOF)
    c.rect(92, 6, 93, 9, CLEAR)  # cloven
    return c


def mila_rose():
    """Mila Rose's skin: dark, brown hair, green eyes."""
    return fraccion_skin(MILA_SKIN, MILA_HAIR, MILA_EYE, MILA_EYE, MILA_BLUSH)()


def mila_rose_uniform_layer_1(released=False):
    """Mila Rose's white top edged in black, her arms bare over black bands at the wrist, and white boots to the knee;
    released, a breastplate of bone edged in gold, and no boots."""
    c = arrancar_uniform_layer_1()
    c.rect(44, 16, 52, 20, CLEAR)
    c.rect(40, 20, 56, 32, CLEAR)
    if released:
        for x0, y0, x1, y1 in ((20, 16, 36, 20), (16, 20, 40, 26), (16, 26, 40, 32)):
            bone_plate(c, x0, y0, x1, y1)
        c.rect(16, 20, 40, 21, LEONA_GOLD)
        c.rect(23, 21, 25, 32, LEONA_GOLD)
        c.rect(0, 16, 16, 32, CLEAR)
        return c
    c.rect(20, 20, 28, 28, ARRANCAR_WHITE)
    c.rect(16, 20, 40, 21, ARRANCAR_BLACK)
    c.rect(23, 21, 25, 26, MILA_SKIN)
    c.rect(40, 28, 56, 31, ARRANCAR_BLACK)
    c.rect(0, 25, 16, 32, ARRANCAR_WHITE)
    c.rect(0, 25, 16, 26, ARRANCAR_BLACK)
    c.rect(0, 31, 16, 32, ARRANCAR_BLACK)
    return c


def mila_rose_uniform_layer_2(released=False):
    """Mila Rose's short white skirt, black at its hem; released, a skirt of leather straps and a lioness's legs."""
    c = arrancar_uniform_layer_2()
    c.rect(0, 25, 16, 32, CLEAR)
    c.rect(0, 24, 16, 25, ARRANCAR_BLACK)
    if released:
        c.rect(0, 16, 16, 32, LEONA_GOLD)
        mottle(c, 0, 20, 16, 32, LEONA_MANE, 6)
        paint_where(c, [(0, 20, 16, 25), (16, 26, 40, 32)], LEONA_MANE_SHADE, lambda x, y: x % 3 != 0)
    return c


def mila_rose_look():
    """Mila Rose's own parts, on MilaRoseModel's boxes: waves of hair, a crown and a collar of bone, a broad sword, plain and
    great; and released, a mane and ears, plates edged in gold, and a tail with its tuft."""
    c = Canvas(128, 128)
    for u, v, w, h, d in ((0, 0, 9, 3, 9), (0, 12, 10, 9, 5)):
        box(c, u, v, w, h, d, MILA_HAIR)
        paint_where(c, faces(u, v, w, h, d), MILA_HAIR_SHADE, lambda x, y: (x + (y // 2) % 2) % 4 == 1)
        paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y >= v + d + h - 1 - x % 2 and x % 3 != 0)
    for u, v, w, h, d in ((36, 0, 10, 1, 6), (68, 0, 2, 4, 1), (82, 0, 7, 2, 6)):
        box(c, u, v, w, h, d, BONE)
        paint_where(c, faces(u, v, w, h, d)[2:], BONE_SHADE, lambda x, y: x % 4 == 3)
    for u, v, w, h, d in ((0, 26, 14, 13, 4), (36, 26, 12, 15, 4), (74, 0, 3, 3, 1), (108, 8, 2, 2, 3)):
        box(c, u, v, w, h, d, LEONA_MANE)
        paint_where(c, faces(u, v, w, h, d), LEONA_MANE_SHADE, lambda x, y: (x * 2 + y) % 5 == 0)
        paint_where(c, faces(u, v, w, h, d)[2:], LEONA_GOLD, lambda x, y: (x * 2 + y) % 11 == 3)
        if h > 9:
            paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y >= v + d + h - 2 + x % 2 and x % 4 != 0)
    box(c, 108, 0, 1, 1, 5, LEONA_GOLD)
    for u, v, w, h, d in ((68, 26, 6, 4, 6), (92, 26, 5, 4, 5), (68, 36, 6, 6, 6)):
        for x0, y0, x1, y1 in faces(u, v, w, h, d):
            bone_plate(c, x0, y0, x1, y1)
        paint_where(c, faces(u, v, w, h, d)[2:], LEONA_GOLD, lambda x, y: y == v + d)
    box(c, 88, 46, 1, 1, 7, WRAP)
    box(c, 104, 46, 2, 5, 1, LEONA_GOLD)
    for v, long in ((46, 15), (70, 22)):
        box(c, 0, v, 1, 5, long, STEEL)
        x0, y0, x1, y1 = faces(0, v, 1, 5, long)[2][0], v + long, 2 * long + 2, v + long + 5
        paint_where(c, [(x0, y0, x1, y1)], EDGE, lambda x, y: y in (y0, y1 - 1))
        paint_where(c, [(x0, y0, x1, y1)], SHADE, lambda x, y: y == y0 + 2)
        for i in range(2):  # its point, at the far end: the first column of one side, the last of the other
            for x in (i, 2 * long + 1 - i):
                paint_where(c, [(x, y0, x + 1, y1)], CLEAR, lambda x, y: abs(y - y0 - 2) > i)
    return c


def sung_sun():
    """Sung-Sun's skin: very fair, dark green hair, violet eyes, and three pink marks under one of them."""
    c = fraccion_skin(SUNG_SKIN, SUNG_HAIR, SUNG_EYE, SUNG_EYE, SUNG_MARK)()
    c.put(8, 13, SUNG_MARK)
    c.put(9, 13, SUNG_MARK)
    c.put(10, 13, SUNG_MARK)
    return c


def sung_sun_uniform_layer_1(released=False):
    """Sung-Sun's long white robe, closed to the throat, a black line down it; released, its top alone."""
    c = arrancar_uniform_layer_1()
    c.rect(20, 20, 28, 32, ARRANCAR_WHITE)
    c.rect(23, 20, 25, 32, ARRANCAR_BLACK)
    c.rect(16, 28, 40, 30, SUNG_MARK if released else ARRANCAR_BLACK)
    c.rect(40, 31, 56, 32, ARRANCAR_WHITE)
    if released:
        c.rect(0, 16, 16, 32, CLEAR)
    return c


def sung_sun_uniform_layer_2(released=False):
    """Sung-Sun's hakama; released, nothing, as she has no legs."""
    return Canvas(64, 32) if released else arrancar_uniform_layer_2()


def sung_sun_look():
    """Sung-Sun's own parts, on SungSunModel's boxes: long straight hair, a clasp of bone, wide sleeves edged in black, a
    snake's body and tail, scaled, pale before; a snake's head, a neck; and her sai."""
    c = Canvas(128, 64)
    for u, v, w, h, d in ((0, 0, 9, 3, 9), (0, 12, 9, 6, 4), (26, 12, 9, 11, 1)):
        box(c, u, v, w, h, d, SUNG_HAIR)
        paint_where(c, faces(u, v, w, h, d), SUNG_HAIR_SHADE, lambda x, y: x % 4 == 1)
    for x0, y0, x1, y1 in faces(36, 0, 3, 3, 6):
        bone_plate(c, x0, y0, x1, y1)
    box(c, 54, 0, 6, 10, 7, ARRANCAR_WHITE)
    paint_where(c, faces(54, 0, 6, 10, 7)[2:], ARRANCAR_FOLD, lambda x, y: x % 5 == 2)
    c.rect(54, 16, 80, 17, ARRANCAR_BLACK)
    for i, (u, v, w, h, d) in enumerate(((0, 30, 7, 6, 5), (26, 24, 7, 6, 7), (26, 34, 6, 6, 6), (26, 44, 5, 6, 5), (80, 0, 3, 3, 16))):
        box(c, u, v, w, h, d, ANACONDA_SCALE)
        paint_where(c, faces(u, v, w, h, d), ANACONDA_SHADE, lambda x, y: (x + y) % 4 == 0 or (x - y) % 4 == 0 and y % 2 == 0)
        if i < 4:
            x0, y0, x1, y1 = faces(u, v, w, h, d)[3]
            c.rect(x0 + 1, y0, x1 - 1, y1, ANACONDA_BELLY)
            paint_where(c, [(x0 + 1, y0, x1 - 1, y1)], ANACONDA_SHADE, lambda x, y: y % 3 == 0)
    box(c, 54, 18, 4, 2, 6, ANACONDA_SCALE)
    paint_where(c, faces(54, 18, 4, 2, 6)[:1], ANACONDA_SHADE, lambda x, y: (x + y) % 3 == 0)
    c.put(57, 24, SUNG_EYE)
    c.put(66, 24, SUNG_EYE)
    c.rect(64, 18, 68, 24, SUNG_MARK)
    box(c, 54, 27, 3, 1, 5, SUNG_MARK)
    c.rect(62, 27, 65, 32, ANACONDA_SCALE)
    box(c, 80, 20, 1, 1, 12, STEEL)
    box(c, 106, 20, 1, 1, 4, EDGE)
    box(c, 80, 34, 5, 1, 1, GUARD)
    return c


def plain_sword(c, u, v, high, blade):
    """The hilt, guard and blade of FraccionPoses.sword, its blade at u, v: an edge above and below, and a point."""
    box(c, 88, 46, 1, 1, 7, WRAP)
    box(c, 104, 46, 2, 3, 1, GUARD)
    box(c, u, v, 1, high, blade, STEEL)
    y0 = v + blade
    paint_where(c, [(u, y0, u + 2 * blade + 2, y0 + high)], EDGE, lambda x, y: y == y0 + high - 1)
    for x in (u, u + 2 * blade + 1):
        c.rect(x, y0, x + 1, y0 + high - 1, CLEAR)


def tressed(c, u, v, w, h, d, colour, shade, ragged=0):
    """A box of hair or feathers: strands down it of the shade, and its lower edge ragged this deep."""
    box(c, u, v, w, h, d, colour)
    paint_where(c, faces(u, v, w, h, d), shade, lambda x, y: (x + y // 3 % 2) % 4 == 1)
    if ragged:
        paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y >= v + d + h - 1 - (x * 5) % (ragged + 1))


def charlotte():
    """Charlotte's skin: fair, purple hair, violet eyes, long lashes, painted lips."""
    return fraccion_skin(CHARLOTTE_SKIN, CHARLOTTE_HAIR, CHARLOTTE_EYE, CHARLOTTE_EYE, CHARLOTTE_LIP)()


def charlotte_uniform_layer_1(released=False):
    """Charlotte's short white vest, open to his belly, his arms bare; released, a tight bodice of rose."""
    c = arrancar_uniform_layer_1()
    c.rect(44, 16, 52, 20, CLEAR)
    c.rect(40, 20, 56, 32, CLEAR)
    if released:
        c.rect(16, 16, 40, 32, ROSE_PETAL)
        paint_where(c, [(16, 20, 40, 32)], ROSE_SHADE, lambda x, y: (x + y) % 6 == 0 or (x - y) % 6 == 0)
        c.rect(0, 16, 16, 32, CLEAR)
        c.rect(0, 26, 16, 32, ROSE_SHADE)
        return c
    c.rect(16, 25, 40, 32, CLEAR)
    c.rect(16, 24, 40, 25, ARRANCAR_BLACK)
    c.rect(23, 20, 25, 25, CHARLOTTE_SKIN)
    return c


def charlotte_uniform_layer_2(released=False):
    """Charlotte's hakama; released, white tights laced with rose."""
    c = arrancar_uniform_layer_2()
    if released:
        c.rect(16, 26, 40, 32, ROSE_PETAL)
        c.rect(0, 16, 16, 32, ARRANCAR_WHITE)
        paint_where(c, [(0, 20, 16, 32)], ROSE_SHADE, lambda x, y: (x + y) % 5 == 0 or (x - y) % 5 == 0)
    return c


def charlotte_look():
    """Charlotte's own parts, on CharlotteModel's boxes: waves of hair, a tiara of bone, a frill, a slim sword; released, a
    ruff of petals, a stiff skirt, thorns, and briars round his arms."""
    c = Canvas(128, 128)
    for u, v, w, h, d, r in ((0, 0, 9, 3, 9, 0), (0, 12, 10, 9, 5, 0), (30, 12, 10, 12, 2, 2)):
        tressed(c, u, v, w, h, d, CHARLOTTE_HAIR, CHARLOTTE_HAIR_SHADE, r)
    for u, v, w, h, d in ((36, 0, 9, 1, 5), (66, 0, 2, 4, 1)):
        box(c, u, v, w, h, d, BONE)
    c.rect(67, 2, 69, 3, ROSE_PETAL)
    box(c, 72, 0, 9, 3, 6, ARRANCAR_WHITE)
    paint_where(c, faces(72, 0, 9, 3, 6)[2:], ARRANCAR_FOLD, lambda x, y: x % 2 == 0)
    paint_where(c, faces(72, 0, 9, 3, 6)[2:], CLEAR, lambda x, y: y == 8 and x % 3 == 0)
    box(c, 104, 0, 1, 5, 1, ROSE_BRIAR)
    box(c, 0, 28, 16, 2, 12, ROSE_PETAL)
    paint_where(c, faces(0, 28, 16, 2, 12), ROSE_SHADE, lambda x, y: (x * 3 + y * 2) % 7 < 2)
    for u, v, w, h, d in ((0, 74, 18, 1, 18), (0, 94, 12, 3, 12)):
        box(c, u, v, w, h, d, ARRANCAR_WHITE if h == 1 else ROSE_PETAL)
        paint_where(c, faces(u, v, w, h, d), ROSE_PETAL if h == 1 else ROSE_SHADE, lambda x, y: (x + 2 * y) % 5 == 0)
    paint_where(c, faces(56, 28, 5, 9, 5)[2:], ROSE_BRIAR, lambda x, y: (x + 2 * y) % 6 < 2)
    paint_where(c, faces(56, 28, 5, 9, 5)[2:], ROSE_PETAL, lambda x, y: (x + 2 * y) % 18 == 7)
    plain_sword(c, 0, 46, 2, 15)
    return c


def abirama():
    """Abirama's skin: tan, rust red hair, amber eyes, two strokes of red paint down his cheeks."""
    c = fraccion_skin(ABIRAMA_SKIN, ABIRAMA_HAIR, ABIRAMA_EYE, ABIRAMA_EYE)()
    for x in (9, 14):
        c.rect(x, 13, x + 1, 16, ABIRAMA_PAINT)
    return c


def abirama_uniform_layer_1(released=False):
    """Abirama's white jacket, open over his chest, its sleeves torn off at the shoulder; released, feathers down his arms and
    his breast."""
    c = arrancar_uniform_layer_1()
    c.rect(48, 16, 52, 20, CLEAR)
    c.rect(40, 24, 56, 32, CLEAR)
    if released:
        c.rect(16, 16, 40, 32, AGUILA_TIP)
        c.rect(40, 16, 56, 32, AGUILA_QUILL)
        c.rect(0, 16, 16, 32, CLEAR)
        paint_where(c, [(16, 20, 40, 32), (40, 16, 56, 32)], AGUILA_SHADE, lambda x, y: (x + 2 * (y // 2 % 2)) % 4 == 0 and y % 2 == 0)
        return c
    c.rect(22, 20, 26, 28, ABIRAMA_SKIN)
    c.rect(21, 20, 22, 28, ARRANCAR_BLACK)
    c.rect(26, 20, 27, 28, ARRANCAR_BLACK)
    paint_where(c, [(40, 23, 56, 24)], CLEAR, lambda x, y: x % 2 == 0)
    return c


def abirama_uniform_layer_2(released=False):
    """Abirama's hakama; released, an eagle's legs, feathered to the shin."""
    c = arrancar_uniform_layer_2()
    if released:
        c.rect(16, 26, 40, 32, AGUILA_TIP)
        c.rect(0, 16, 16, 32, AGUILA_TIP)
    return c


def abirama_look():
    """Abirama's own parts, on AbiramaModel's boxes: hair on end, an eagle's beak, a sword; released, a crest, a tail, wings in
    two pieces, and talons."""
    c = Canvas(128, 96)
    for u, v, w, h, d in ((0, 0, 9, 3, 9), (0, 12, 9, 5, 4), (26, 12, 6, 6, 1)):
        tressed(c, u, v, w, h, d, ABIRAMA_HAIR, ABIRAMA_HAIR_SHADE)
    paint_where(c, faces(26, 12, 6, 6, 1)[2:], CLEAR, lambda x, y: y < 14 and x % 3 != 0)
    for u, v, w, h, d in ((36, 0, 9, 3, 5), (66, 0, 3, 3, 3), (78, 0, 2, 2, 1)):
        for x0, y0, x1, y1 in faces(u, v, w, h, d):
            bone_plate(c, x0, y0, x1, y1)
    for x in (42, 48):
        c.rect(x, 6, x + 2, 7, HOLLOW_BLACK)
    tressed(c, 84, 0, 1, 7, 10, AGUILA_QUILL, AGUILA_TIP, 3)
    paint_where(c, faces(84, 0, 1, 7, 10)[2:], CLEAR, lambda x, y: y < 10 + x % 3)
    tressed(c, 108, 0, 8, 13, 1, AGUILA_QUILL, AGUILA_SHADE, 3)
    paint_where(c, faces(108, 0, 8, 13, 1)[2:], AGUILA_TIP, lambda x, y: y >= 10 and c.get(x, y)[3] != 0)
    for u, w, h in ((0, 13, 11), (32, 14, 16)):
        box(c, u, 66, w, 3 if u == 0 else 2, 2 if u == 0 else 1, AGUILA_SHADE)
        box(c, u, 72, w, h, 1, AGUILA_QUILL)
        feathers = faces(u, 72, w, h, 1)[2:]
        paint_where(c, feathers, AGUILA_SHADE, lambda x, y: x % 3 == 0)
        paint_where(c, feathers, AGUILA_TIP, lambda x, y: y >= 73 + h - 4)
        paint_where(c, feathers, CLEAR, lambda x, y: y >= 73 + h - 1 - x % 3)
    tressed(c, 66, 66, 5, 6, 5, AGUILA_TIP, AGUILA_QUILL, 2)
    box(c, 88, 66, 5, 2, 8, CIERVA_HORN)
    paint_where(c, faces(88, 66, 5, 2, 8), HOLLOW_BLACK, lambda x, y: x % 2 == 0 and y > 74)
    plain_sword(c, 0, 46, 3, 15)
    return c


def findorr():
    """Findorr's skin: fair, blond hair, violet eyes."""
    return fraccion_skin(FINDORR_SKIN, FINDORR_HAIR, FINDORR_EYE, FINDORR_EYE)()


def findorr_uniform_layer_1(released=False):
    """Findorr's long white coat, closed, edged in black, its cuffs black; released, a crab's plates over his chest."""
    c = arrancar_uniform_layer_1()
    if released:
        c.rect(16, 16, 40, 32, PINZA_SHELL)
        c.rect(20, 20, 28, 32, PINZA_PALE)
        paint_where(c, [(16, 20, 40, 32)], PINZA_SHADE, lambda x, y: y % 4 == 3)
        c.rect(40, 16, 56, 32, PINZA_SHELL)
        mottle(c, 40, 16, 56, 32, PINZA_SHADE, 5)
        c.rect(0, 16, 16, 32, CLEAR)
        return c
    c.rect(20, 20, 28, 32, ARRANCAR_WHITE)
    c.rect(24, 20, 25, 32, ARRANCAR_BLACK)
    c.rect(16, 20, 40, 21, ARRANCAR_BLACK)
    c.rect(40, 29, 56, 32, ARRANCAR_BLACK)
    return c


def findorr_uniform_layer_2(released=False):
    """Findorr's hakama; released, its legs too are plated."""
    c = arrancar_uniform_layer_2()
    if released:
        c.rect(16, 26, 40, 32, PINZA_SHADE)
        c.rect(0, 16, 16, 32, PINZA_SHELL)
        paint_where(c, [(0, 20, 16, 32)], PINZA_SHADE, lambda x, y: y % 4 == 3)
    return c


def shelled(c, u, v, w, h, d, every=5):
    """A box of a crab's shell, knobbed, and darker along its lower edge."""
    box(c, u, v, w, h, d, PINZA_SHELL)
    mottle(c, u, v, u + 2 * (w + d), v + d + h, PINZA_SHADE, every)
    mottle(c, u, v, u + 2 * (w + d), v + d + h, PINZA_PALE, 23, 4)
    paint_where(c, faces(u, v, w, h, d)[2:], PINZA_SHADE, lambda x, y: y == v + d + h - 1)


def findorr_look():
    """Findorr's own parts, on FindorrModel's boxes: long fair hair, the four pieces of his mask, a sword; released, eyes on
    stalks, a crab's shell and legs, a great claw and a small one."""
    c = Canvas(128, 96)
    for u, v, w, h, d, r in ((0, 0, 9, 3, 9, 0), (0, 12, 9, 8, 5, 0), (28, 12, 8, 9, 2, 3)):
        tressed(c, u, v, w, h, d, FINDORR_HAIR, FINDORR_HAIR_SHADE, r)
    for i in range(4):
        u, left = 36 + 14 * i, i % 2 == 0
        box(c, u, 0, 4, 3, 1, BONE)
        if i < 2:  # a slit for the eye
            c.rect(u + (2 if left else 1), 3, u + (4 if left else 3), 4, HOLLOW_BLACK)
        else:  # rows of round holes
            for x in range(u + 1, u + 5, 2):
                c.put(x, 1 + x % 4 // 2 + 1, HOLLOW_BLACK)
        c.rect(u + (1 if left else 4), 1, u + (2 if left else 5), 4, BONE_SHADE)
    box(c, 50, 12, 1, 4, 1, PINZA_SHADE)
    box(c, 56, 12, 2, 2, 2, HOLLOW_BLACK)
    c.put(58, 14, WHITE)
    shelled(c, 0, 28, 14, 13, 4)
    shelled(c, 36, 28, 10, 9, 2, 4)
    shelled(c, 64, 12, 7, 2, 2)
    box(c, 84, 12, 7, 1, 1, PINZA_SHADE)
    for u, v, w, h, d in ((0, 46, 8, 8, 8), (34, 46, 7, 15, 5), (60, 46, 6, 13, 3), (0, 74, 4, 6, 4), (22, 74, 4, 9, 3), (38, 74, 3, 7, 1)):
        shelled(c, u, v, w, h, d)
    for u, v, w, h, d, back in ((34, 46, 7, 15, 5, True), (60, 46, 6, 13, 3, False), (22, 74, 4, 9, 3, True), (38, 74, 3, 7, 1, False)):
        x0, y0, x1, y1 = faces(u, v, w, h, d)[5 if back else 3]  # the edge it bites with, toothed
        paint_where(c, [(x0, y0, x1, y1)], PINZA_PALE, lambda x, y: (x + y) % 3 != 0)
        paint_where(c, faces(u, v, w, h, d)[2:], HOLLOW_BLACK, lambda x, y: y >= y1 - 2)
    plain_sword(c, 78, 56, 2, 15)
    return c


def fat_giant(c, skin, shade):
    """The belly, arms and legs of FraccionPoses.giant: an open white jacket edged in black, and a hakama."""
    box(c, 0, 0, 13, 13, 9, ARRANCAR_WHITE)
    x0, y0, x1, y1 = faces(0, 0, 13, 13, 9)[3]
    c.rect(x0 + 3, y0, x1 - 3, y1, skin)
    c.rect(x0 + 2, y0, x0 + 3, y1, ARRANCAR_BLACK)
    c.rect(x1 - 3, y0, x1 - 2, y1, ARRANCAR_BLACK)
    c.put(x0 + 6, y1 - 4, shade)
    c.rect(x0 + 4, y0 + 4, x1 - 4, y0 + 5, shade)
    paint_where(c, faces(0, 0, 13, 13, 9)[2:], ARRANCAR_BLACK, lambda x, y: y in (y1 - 2, y1 - 1))
    box(c, 0, 22, 6, 13, 6, ARRANCAR_WHITE)
    paint_where(c, faces(0, 22, 6, 13, 6)[2:], skin, lambda x, y: y >= 37)
    paint_where(c, faces(0, 22, 6, 13, 6)[2:], ARRANCAR_BLACK, lambda x, y: y == 36)
    c.rect(12, 22, 18, 28, skin)
    box(c, 24, 22, 6, 12, 6, ARRANCAR_WHITE)
    paint_where(c, faces(24, 22, 6, 12, 6)[2:], ARRANCAR_FOLD, lambda x, y: x % 3 == 0)
    paint_where(c, faces(24, 22, 6, 12, 6)[2:], ARRANCAR_BLACK, lambda x, y: y >= 38)


def poww():
    """Poww's skin: brown and bald, heavy lids over small eyes, thick lips."""
    c = fraccion_skin(POWW_SKIN, POWW_SKIN, POWW_EYE, POWW_EYE, POWW_SKIN_SHADE)()
    c.rect(9, 11, 11, 12, POWW_SKIN_SHADE)
    c.rect(13, 11, 15, 12, POWW_SKIN_SHADE)
    c.rect(10, 14, 14, 15, POWW_SKIN_SHADE)
    return c


def poww_look():
    """Poww's own parts, on PowwModel's boxes: a crest of bone, a round belly in an open white jacket, thick limbs; released, a
    whale's bulk, dark above and pale and furrowed at the throat, long arms, stout legs, and a tail."""
    c = Canvas(128, 128)
    box(c, 44, 0, 2, 2, 9, BONE)
    paint_where(c, faces(44, 0, 2, 2, 9)[2:], BONE_SHADE, lambda x, y: x % 3 == 0)
    box(c, 66, 0, 8, 1, 8, BONE)
    paint_where(c, faces(66, 0, 8, 1, 8)[:1], POWW_SKIN, lambda x, y: x in (75, 76, 79, 80))
    fat_giant(c, POWW_SKIN, POWW_SKIN_SHADE)
    for u, v, w, h, d in ((0, 42, 20, 20, 14), (68, 58, 14, 6, 9), (0, 76, 9, 18, 9), (36, 76, 7, 12, 8), (66, 76, 8, 6, 9), (66, 92, 16, 1, 7)):
        box(c, u, v, w, h, d, CALDERON_HIDE)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, CALDERON_SHADE, 19)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, CALDERON_PALE, 61, 5)
    box(c, 68, 42, 16, 13, 2, CALDERON_PALE)
    paint_where(c, faces(68, 42, 16, 13, 2)[2:], CALDERON_SHADE, lambda x, y: x % 3 == 0)
    x0, y0, x1, y1 = faces(68, 58, 14, 6, 9)[0]
    c.rect(x0 + 5, y0 + 3, x0 + 9, y0 + 5, HOLLOW_BLACK)  # its blowhole
    x0, y0, x1, y1 = faces(68, 58, 14, 6, 9)[3]
    for x in (x0 + 2, x1 - 3):
        c.rect(x, y0 + 3, x + 1, y0 + 4, WHITE)
    paint_where(c, faces(0, 76, 9, 18, 9)[2:], CALDERON_PALE, lambda x, y: y >= 99)
    paint_where(c, faces(36, 76, 7, 12, 8)[2:], CALDERON_PALE, lambda x, y: y >= 94)
    c.rect(66 + 7 + 7, 92, 66 + 7 + 9, 95, CLEAR)
    return c


def striped(c, u, v, w, h, d, every=4):
    """A box of a tiger's fur, barred across, its middle paler."""
    box(c, u, v, w, h, d, TIGRE_FUR)
    paint_where(c, faces(u, v, w, h, d), TIGRE_STRIPE, lambda x, y: (y + (x // 2) % 2) % every == 1 and x % 5 != 2)


def ggio():
    """Ggio's skin: black hair, yellow eyes, thick brows."""
    c = fraccion_skin(GGIO_SKIN, GGIO_HAIR, GGIO_EYE, GGIO_EYE)()
    c.rect(9, 10, 11, 11, GGIO_HAIR)
    c.rect(13, 10, 15, 11, GGIO_HAIR)
    return c


def ggio_uniform_layer_1(released=False):
    """Ggio's white coat with a black collar, closed at the side, its sleeves wide; released, stripes on his arms and chest."""
    c = arrancar_uniform_layer_1()
    if released:
        c.rect(40, 16, 56, 32, TIGRE_FUR)
        paint_where(c, [(40, 20, 56, 32)], TIGRE_STRIPE, lambda x, y: (y + (x // 2) % 2) % 4 == 1)
        c.rect(0, 16, 16, 32, CLEAR)
        c.rect(22, 20, 26, 27, GGIO_SKIN)
        c.rect(21, 20, 22, 27, ARRANCAR_BLACK)
        c.rect(26, 20, 27, 27, ARRANCAR_BLACK)
        return c
    c.rect(20, 20, 28, 28, ARRANCAR_WHITE)
    c.rect(16, 20, 40, 22, ARRANCAR_BLACK)
    c.rect(26, 22, 27, 32, ARRANCAR_BLACK)
    c.rect(40, 30, 56, 32, ARRANCAR_BLACK)
    return c


def ggio_uniform_layer_2(released=False):
    """Ggio's hakama; released, a cat's legs from the knee."""
    c = arrancar_uniform_layer_2()
    if released:
        c.rect(0, 26, 16, 32, TIGRE_FUR)
        paint_where(c, [(0, 26, 16, 32)], TIGRE_STRIPE, lambda x, y: y % 3 == 1)
    return c


def ggio_look():
    """Ggio's own parts, on GgioModel's boxes: hair and braid, a band of bone with two fangs, a short sword; released, ears, a
    tail, a curved blade for each arm; and El Sable's mane, snout, fangs, shoulders and limbs."""
    c = Canvas(128, 96)
    for u, v, w, h, d in ((0, 0, 9, 3, 9), (0, 12, 9, 5, 4), (26, 12, 2, 5, 2)):
        tressed(c, u, v, w, h, d, GGIO_HAIR, GGIO_HAIR_SHADE)
    c.rect(26, 20, 34, 21, TIGRE_FUR)
    striped(c, 34, 12, 1, 1, 5, 3)
    box(c, 36, 0, 9, 2, 6, BONE)
    paint_where(c, faces(36, 0, 9, 2, 6)[2:], BONE_SHADE, lambda x, y: x % 4 == 3)
    box(c, 68, 0, 1, 6, 1, BONE)
    c.rect(68, 6, 72, 7, BONE_SHADE)
    box(c, 74, 0, 3, 3, 1, TIGRE_FUR)
    c.rect(76, 2, 77, 4, TIGRE_CREAM)
    box(c, 86, 0, 1, 15, 3, STEEL)
    paint_where(c, faces(86, 0, 1, 15, 3)[2:], EDGE, lambda x, y: (x - 86) % 4 == 0)
    paint_where(c, faces(86, 0, 1, 15, 3)[2:], CLEAR, lambda x, y: y > 13 and (x - 86) % 4 < y - 14)
    tressed(c, 0, 24, 12, 12, 6, TIGRE_FUR, TIGRE_STRIPE, 2)
    striped(c, 62, 24, 9, 4, 4, 3)
    box(c, 36, 24, 6, 3, 3, TIGRE_CREAM)
    c.rect(41, 27, 43, 28, HOLLOW_BLACK)
    box(c, 54, 24, 1, 8, 2, BONE)
    paint_where(c, faces(54, 24, 1, 8, 2)[2:], BONE_SHADE, lambda x, y: y < 28)
    for u, v, w, h, d in ((0, 42, 16, 9, 9), (50, 42, 11, 6, 7), (0, 60, 7, 8, 7), (28, 60, 6, 9, 6), (66, 60, 6, 13, 6)):
        striped(c, u, v, w, h, d)
    for u, v, w, h, d in ((0, 42, 16, 9, 9), (50, 42, 11, 6, 7)):
        x0, y0, x1, y1 = faces(u, v, w, h, d)[3]
        c.rect(x0 + 3, y0, x1 - 3, y1, TIGRE_CREAM)
    box(c, 52, 60, 5, 2, 2, BONE)
    paint_where(c, faces(52, 60, 5, 2, 2)[2:], CLEAR, lambda x, y: x % 2 == 0)
    plain_sword(c, 88, 80, 2, 10)
    return c


def nirgge():
    """Nirgge's skin: dark, small eyes, a wide mouth."""
    c = fraccion_skin(NIRGGE_SKIN, NIRGGE_SKIN, NIRGGE_EYE, NIRGGE_EYE, NIRGGE_SKIN_SHADE)()
    c.rect(10, 14, 14, 15, HOLLOW_BLACK)
    return c


def furred(c, u, v, w, h, d, ragged=2):
    """A box of a mammoth's fur, hanging in strands."""
    tressed(c, u, v, w, h, d, MAMUT_FUR, MAMUT_SHADE, ragged)
    paint_where(c, faces(u, v, w, h, d), MAMUT_PALE, lambda x, y: (x * 5 + y) % 13 == 0 and c.get(x, y)[3] != 0)


def nirgge_look():
    """Nirgge's own parts, on NirggeModel's boxes: a cap of bone with two short tusks, a giant's body in white; released, a
    mammoth's skull, ears, tusks and trunk, its hump, and fur to its feet."""
    c = Canvas(128, 128)
    fat_giant(c, NIRGGE_SKIN, NIRGGE_SKIN_SHADE)
    box(c, 44, 0, 9, 3, 9, BONE)
    paint_where(c, faces(44, 0, 9, 3, 9)[2:], BONE_SHADE, lambda x, y: y == 11 or x % 5 == 4)
    box(c, 80, 0, 1, 5, 1, BONE)
    furred(c, 0, 42, 11, 12, 11, 0)
    x0, y0, x1, y1 = faces(0, 42, 11, 12, 11)[3]
    c.rect(x0 + 1, y0 + 1, x1 - 1, y0 + 6, BONE)
    c.rect(x0 + 1, y0 + 6, x1 - 1, y0 + 7, BONE_SHADE)
    for x in (x0 + 2, x1 - 4):
        c.rect(x, y0 + 4, x + 2, y0 + 5, HOLLOW_BLACK)
        c.put(x + (x == x0 + 2), y0 + 4, NIRGGE_EYE)
    furred(c, 44, 42, 8, 2, 7, 1)
    for i in range(5):
        w = int(4.0 - 0.5 * i)
        box(c, 74, 42 + 9 * i, w, 5, w, MAMUT_PALE)
        paint_where(c, faces(74, 42 + 9 * i, w, 5, w)[2:], MAMUT_FUR, lambda x, y: y % 2 == 0)
    furred(c, 92, 0, 7, 9, 1, 1)
    for u, w in ((92, 2), (102, 1)):
        box(c, u, 12, w, 8, w, BONE)
        paint_where(c, faces(u, 12, w, 8, w)[2:], BONE_SHADE, lambda x, y: x == u)
    furred(c, 0, 65, 18, 17, 12)
    furred(c, 60, 87, 14, 5, 10, 1)
    furred(c, 0, 95, 8, 17, 8)
    furred(c, 32, 103, 8, 12, 8, 0)
    paint_where(c, faces(32, 103, 8, 12, 8)[2:], NIRGGE_SKIN_SHADE, lambda x, y: y >= 120)
    paint_where(c, faces(32, 103, 8, 12, 8)[2:], BONE, lambda x, y: y == 122 and x % 3 == 0)
    return c


def di_roy():
    """Di Roy's skin: pale, red eyes, and a grin of pointed teeth from cheek to cheek."""
    c = fraccion_skin(DI_ROY_SKIN, DI_ROY_HAIR, DI_ROY_EYE, DI_ROY_EYE)()
    c.rect(9, 13, 15, 15, WHITE)
    for x in range(9, 15):
        c.put(x, 13 + x % 2, HOLLOW_BLACK)
    return c


def di_roy_uniform_layer_1():
    """Di Roy's white jacket, short, open over his ribs, its sleeves torn at the elbow."""
    c = arrancar_uniform_layer_1()
    c.rect(48, 16, 52, 20, CLEAR)
    c.rect(40, 26, 56, 32, CLEAR)
    paint_where(c, [(40, 25, 56, 26)], CLEAR, lambda x, y: x % 2 == 0)
    c.rect(16, 28, 40, 32, CLEAR)
    c.rect(16, 27, 40, 28, ARRANCAR_BLACK)
    c.rect(23, 20, 25, 27, DI_ROY_SKIN)
    return c


def di_roy_uniform_layer_2():
    """Di Roy's hakama."""
    return arrancar_uniform_layer_2()


def di_roy_look():
    """Di Roy's own parts, on DiRoyModel's boxes: a hammer shark's helm of bone with a fin, a collar, and long nails."""
    c = Canvas(128, 32)
    for u, v, w, h, d in ((0, 0, 9, 5, 9), (38, 0, 4, 2, 4), (56, 0, 1, 3, 6)):
        box(c, u, v, w, h, d, BONE)
        paint_where(c, faces(u, v, w, h, d)[2:], BONE_SHADE, lambda x, y: y == v + d + h - 1 and x % 2 == 0)
    paint_where(c, faces(0, 0, 9, 5, 9)[2:], CLEAR, lambda x, y: y == 13 and x % 3 == 1)
    for x in (11, 15):
        c.rect(x, 10, x + 2, 11, HOLLOW_BLACK)
    box(c, 0, 16, 9, 3, 5, ARRANCAR_WHITE)
    paint_where(c, faces(0, 16, 9, 3, 5)[2:], ARRANCAR_BLACK, lambda x, y: y == 21)
    box(c, 30, 16, 4, 4, 1, BONE)
    paint_where(c, faces(30, 16, 4, 4, 1), CLEAR, lambda x, y: x % 2 == 0)
    return c


def nakeem():
    """Nakeem's skin: heavy, small dark eyes, a mouth that never opens."""
    c = fraccion_skin(NAKEEM_SKIN, NAKEEM_HAIR, HOLLOW_BLACK, HOLLOW_BLACK)()
    c.rect(9, 11, 11, 12, NAKEEM_SKIN_SHADE)
    c.rect(13, 11, 15, 12, NAKEEM_SKIN_SHADE)
    c.rect(11, 14, 13, 15, NAKEEM_SKIN_SHADE)
    return c


def nakeem_look():
    """Nakeem's own parts, on NakeemModel's boxes: a straight fringe, a plate of bone over half his face, a giant in white."""
    c = Canvas(128, 64)
    fat_giant(c, NAKEEM_SKIN, NAKEEM_SKIN_SHADE)
    for u, v, w, h, d in ((44, 0, 9, 4, 9), (80, 0, 9, 3, 4)):
        tressed(c, u, v, w, h, d, NAKEEM_HAIR, rgb(58, 54, 64))
    box(c, 48, 22, 5, 7, 6, BONE)
    paint_where(c, faces(48, 22, 5, 7, 6)[2:], BONE_SHADE, lambda x, y: y == 34 or x == 58)
    c.rect(55, 32, 57, 33, HOLLOW_BLACK)
    return c


def edrad():
    """Edrad's skin: brown, yellow eyes behind his visor, a broad jaw."""
    c = fraccion_skin(EDRAD_SKIN, EDRAD_SKIN, EDRAD_EYE, EDRAD_EYE)()
    c.rect(10, 14, 14, 15, rgb(140, 92, 68))
    return c


def edrad_uniform_layer_1(released=False):
    """Edrad's white jacket without sleeves, open to the belt; released, cracked rock over his chest, fire in its cracks."""
    c = arrancar_uniform_layer_1()
    c.rect(48, 16, 52, 20, CLEAR)
    c.rect(40, 20, 56, 32, CLEAR)
    c.rect(22, 20, 26, 29, EDRAD_SKIN)
    c.rect(21, 20, 22, 29, ARRANCAR_BLACK)
    c.rect(26, 20, 27, 29, ARRANCAR_BLACK)
    if released:
        c.rect(40, 16, 56, 32, CLEAR)
        c.rect(16, 16, 40, 24, VOLCANICA_ROCK)
        mottle(c, 16, 16, 40, 24, VOLCANICA_SHADE, 5)
        mottle(c, 16, 16, 40, 24, VOLCANICA_FIRE, 17)
    return c


def edrad_uniform_layer_2(released=False):
    """Edrad's hakama, the same in both forms."""
    return arrancar_uniform_layer_2()


def edrad_look():
    """Edrad's own parts, on EdradModel's boxes: a red crest, a visor of bone, bracers; released, arms of rock with fire in
    their cracks, a crater on each shoulder, and a vent behind it."""
    c = Canvas(128, 64)
    for u, v, w, h, d in ((0, 0, 8, 1, 8), (34, 0, 3, 4, 9), (58, 0, 3, 8, 1)):
        tressed(c, u, v, w, h, d, EDRAD_HAIR, EDRAD_HAIR_SHADE)
    box(c, 68, 0, 9, 2, 5, BONE)
    x0, y0, x1, y1 = faces(68, 0, 9, 2, 5)[3]
    for x in (x0 + 1, x1 - 3):
        c.rect(x, y0, x + 2, y1, HOLLOW_BLACK)
        c.put(x + 1, y0, EDRAD_EYE)
    box(c, 0, 14, 5, 4, 5, ARRANCAR_BLACK)
    paint_where(c, faces(0, 14, 5, 4, 5)[2:], BONE, lambda x, y: y in (19, 22))
    for u, v, w, h, d in ((0, 26, 9, 8, 9), (36, 26, 6, 3, 6), (60, 26, 2, 5, 2), (0, 44, 8, 8, 8), (32, 44, 7, 4, 7)):
        box(c, u, v, w, h, d, VOLCANICA_ROCK)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, VOLCANICA_SHADE, 5)
        paint_where(c, faces(u, v, w, h, d)[2:], VOLCANICA_FIRE, lambda x, y: (x * 3 + y * 5 + x * y) % 19 == 0)
    c.rect(43, 27, 47, 31, VOLCANICA_FIRE)
    c.rect(44, 28, 46, 30, VOLCANICA_CORE)
    c.rect(62, 26, 64, 28, VOLCANICA_CORE)
    return c


def yylfordt():
    """Yylfordt's skin: fair, long fair hair, dark red eyes."""
    return fraccion_skin(YYLFORDT_SKIN, YYLFORDT_HAIR, YYLFORDT_EYE, YYLFORDT_EYE)()


def yylfordt_uniform_layer_1(released=False):
    """Yylfordt's white jacket, open to the belt, its cuffs black; released, a bull's white hide over chest and arms."""
    c = arrancar_uniform_layer_1()
    if released:
        for x0, y0, x1, y1 in ((16, 16, 40, 32), (40, 16, 56, 32)):
            c.rect(x0, y0, x1, y1, TORO_HIDE)
            mottle(c, x0, y0, x1, y1, TORO_SHADE, 6)
        c.rect(0, 16, 16, 32, CLEAR)
        return c
    c.rect(22, 20, 26, 28, YYLFORDT_SKIN)
    c.rect(21, 20, 22, 29, ARRANCAR_BLACK)
    c.rect(26, 20, 27, 29, ARRANCAR_BLACK)
    c.rect(40, 30, 56, 32, ARRANCAR_BLACK)
    return c


def yylfordt_uniform_layer_2(released=False):
    """Yylfordt's hakama; released, a bull's legs, dark hooves below."""
    c = arrancar_uniform_layer_2()
    if released:
        c.rect(16, 26, 40, 32, TORO_HIDE)
        c.rect(0, 16, 16, 32, TORO_HIDE)
        mottle(c, 0, 16, 40, 32, TORO_SHADE, 6)
        c.rect(0, 29, 16, 32, TORO_HOOF)
    return c


def yylfordt_look():
    """Yylfordt's own parts, on YylfordtModel's boxes: fair hair to his waist, a horned piece of a mask, a sword; released, a
    bull's helm and horns, its shoulders, plated fists, and a tufted tail."""
    c = Canvas(128, 96)
    for u, v, w, h, d, ragged in ((0, 0, 9, 3, 9, 0), (0, 12, 9, 7, 4, 0), (26, 12, 8, 11, 1, 3)):
        tressed(c, u, v, w, h, d, YYLFORDT_HAIR, YYLFORDT_HAIR_SHADE, ragged)
    for u, v, w, h, d in ((36, 0, 4, 3, 7), (60, 0, 3, 2, 2), (70, 0, 1, 4, 1)):
        box(c, u, v, w, h, d, BONE)
        paint_where(c, faces(u, v, w, h, d)[2:], BONE_SHADE, lambda x, y: y == v + d + h - 1)
    box(c, 0, 26, 10, 7, 10, BONE)
    paint_where(c, faces(0, 26, 10, 7, 10)[2:], BONE_SHADE, lambda x, y: y in (38, 42) and x % 2 == 0)
    for x in (11, 17):
        c.rect(x, 38, x + 2, 40, HOLLOW_BLACK)
        c.put(x + 1, 39, YYLFORDT_EYE)
    box(c, 40, 26, 6, 4, 3, BONE)
    for x in (44, 47):
        c.put(x, 30, HOLLOW_BLACK)
    c.rect(43, 32, 49, 33, BONE_SHADE)
    for u, v, w, h, d in ((58, 26, 6, 3, 3), (76, 26, 2, 2, 7), (94, 26, 1, 4, 1)):
        box(c, u, v, w, h, d, TORO_HORN)
        paint_where(c, faces(u, v, w, h, d), TORO_HOOF, lambda x, y: (x + y) % 5 == 0)
    for u, v, w, h, d in ((0, 44, 11, 8, 8), (0, 60, 7, 7, 7)):
        tressed(c, u, v, w, h, d, TORO_HIDE, TORO_SHADE, 2)
    box(c, 28, 60, 6, 6, 6, BONE)
    paint_where(c, faces(28, 60, 6, 6, 6)[2:], BONE_SHADE, lambda x, y: y % 3 == 0)
    box(c, 52, 60, 1, 10, 1, TORO_HIDE)
    tressed(c, 58, 60, 2, 4, 2, YYLFORDT_HAIR, YYLFORDT_HAIR_SHADE, 2)
    plain_sword(c, 0, 78, 2, 15)
    return c


def shawlong():
    """Shawlong's skin: sallow, narrow dark eyes, thin black moustaches down to his chin."""
    c = fraccion_skin(SHAWLONG_SKIN, SHAWLONG_HAIR, HOLLOW_BLACK, HOLLOW_BLACK)()
    c.rect(9, 11, 15, 12, SHAWLONG_SKIN)
    for x in (10, 13):
        c.rect(x, 14, x + 1, 16, SHAWLONG_HAIR)
    return c


def shawlong_uniform_layer_1(released=False):
    """Shawlong's long white coat, buttoned to the throat, a line of black down it; released, an earwig's pale shell."""
    c = arrancar_uniform_layer_1()
    if released:
        for x0, y0, x1, y1 in ((16, 16, 40, 32), (40, 16, 56, 32)):
            c.rect(x0, y0, x1, y1, TIJERETA_SHELL)
            paint_where(c, [(x0, y0 + 4, x1, y1)], TIJERETA_SHADE, lambda x, y: y % 3 == 1)
        c.rect(0, 16, 16, 32, CLEAR)
        return c
    c.rect(20, 20, 28, 32, ARRANCAR_WHITE)
    c.rect(23, 20, 25, 32, ARRANCAR_BLACK)
    paint_where(c, [(23, 20, 24, 32)], BONE, lambda x, y: y % 3 == 1)
    c.rect(16, 20, 40, 21, ARRANCAR_BLACK)
    return c


def shawlong_uniform_layer_2(released=False):
    """Shawlong's hakama; released, his legs too are in rings of shell."""
    c = arrancar_uniform_layer_2()
    if released:
        c.rect(16, 26, 40, 32, TIJERETA_SHADE)
        c.rect(0, 16, 16, 32, TIJERETA_SHELL)
        paint_where(c, [(0, 20, 16, 32)], TIJERETA_SHADE, lambda x, y: y % 3 == 1)
    return c


def shawlong_look():
    """Shawlong's own parts, on ShawlongModel's boxes: black hair and a braid, half a helm of bone, a sword; released, a shell
    in rings, a mask over his face, five blades to each hand, and a tail with pincers."""
    c = Canvas(128, 96)
    for u, v, w, h, d in ((0, 0, 8, 2, 8), (0, 12, 8, 6, 4), (26, 12, 2, 6, 2)):
        tressed(c, u, v, w, h, d, SHAWLONG_HAIR, SHAWLONG_HAIR_SHADE)
    box(c, 36, 0, 4, 5, 9, BONE)
    paint_where(c, faces(36, 0, 4, 5, 9)[2:], BONE_SHADE, lambda x, y: y == 13 or y == 10 and x % 2 == 0)
    c.rect(46, 12, 48, 13, HOLLOW_BLACK)
    box(c, 64, 0, 1, 4, 3, BONE)
    for u, v, w, h, d in ((34, 12, 4, 3, 6), (0, 26, 10, 9, 10), (0, 46, 10, 9, 6), (32, 46, 7, 4, 5), (0, 62, 6, 5, 6), (24, 62, 5, 6, 5)):
        box(c, u, v, w, h, d, TIJERETA_SHELL)
        paint_where(c, faces(u, v, w, h, d)[2:], TIJERETA_SHADE, lambda x, y: (y - v - d) % 3 == 2)
    x0, y0, x1, y1 = faces(0, 26, 10, 9, 10)[3]
    c.rect(x0, y0 + 2, x1, y1, BONE)
    for x in (x0 + 1, x1 - 3):
        c.rect(x, y0 + 4, x + 2, y0 + 5, HOLLOW_BLACK)
    paint_where(c, [(x0 + 1, y0 + 7, x1 - 1, y0 + 8)], HOLLOW_BLACK, lambda x, y: x % 2 == 0)
    box(c, 42, 26, 1, 5, 1, TIJERETA_SHADE)
    box(c, 54, 12, 1, 1, 8, STEEL)
    for one in range(5):
        box(c, 44 + 6 * one, 62, 1, 13, 1, STEEL)
        paint_where(c, faces(44 + 6 * one, 62, 1, 13, 1)[2:], EDGE, lambda x, y: x % 2 == 0)
    plain_sword(c, 0, 76, 2, 15)
    return c


def loly():
    """Loly's skin: fair, black hair, pink eyes, her mouth drawn down at one side."""
    c = fraccion_skin(LOLY_SKIN, LOLY_HAIR, LOLY_EYE, LOLY_EYE)()
    c.put(10, 14, rgb(170, 90, 96))
    return c


def loly_uniform_layer_1(released=False):
    """Loly's white jacket, short sleeved, black edged; released, it has no sleeves."""
    c = arrancar_uniform_layer_1()
    c.rect(48, 16, 52, 20, CLEAR)
    c.rect(40, 25, 56, 32, CLEAR)
    c.rect(40, 24, 56, 25, ARRANCAR_BLACK)
    if released:
        c.rect(40, 16, 56, 32, CLEAR)
    return c


def loly_uniform_layer_2(released=False):
    """Loly's hakama, the same in both forms."""
    return arrancar_uniform_layer_2()


def loly_look():
    """Loly's own parts, on LolyModel's boxes: black hair and its two tails, a patch of bone; released, a centipede's plates
    and legs."""
    c = Canvas(128, 64)
    for u, v, w, h, d in ((0, 0, 9, 3, 9), (36, 0, 9, 5, 4), (64, 0, 3, 10, 3), (76, 0, 3, 10, 3)):
        tressed(c, u, v, w, h, d, LOLY_HAIR, LOLY_HAIR_SHADE)
    paint_where(c, faces(64, 0, 3, 10, 3)[2:], ARRANCAR_WHITE, lambda x, y: y == 4)
    box(c, 0, 13, 4, 4, 1, BONE)
    paint_where(c, faces(0, 13, 4, 4, 1)[2:], HOLLOW_BLACK, lambda x, y: y == 15 and x in (2, 3))
    paint_where(c, faces(0, 13, 4, 4, 1)[2:], BONE_SHADE, lambda x, y: y == 17)
    box(c, 12, 13, 1, 5, 6, BONE)
    for u, w in ((0, 5), (20, 3)):
        box(c, u, 24, w, 4, w, ESCOLOPENDRA_PLATE)
        paint_where(c, faces(u, 24, w, 4, w)[2:], ESCOLOPENDRA_SHADE, lambda x, y: y == 24 + w + 3 or (x + y) % 7 == 0)
    box(c, 32, 24, 11, 1, 1, ESCOLOPENDRA_LEG)
    return c


def menoly():
    """Menoly's skin: fair, short fair hair, green eyes."""
    return fraccion_skin(MENOLY_SKIN, MENOLY_HAIR, MENOLY_EYE, MENOLY_EYE)()


def menoly_uniform_layer_1():
    """Menoly's white jacket, long sleeved, with a black collar."""
    c = arrancar_uniform_layer_1()
    c.rect(16, 20, 40, 21, ARRANCAR_BLACK)
    return c


def menoly_uniform_layer_2():
    """Menoly's hakama."""
    return arrancar_uniform_layer_2()


def menoly_look():
    """Menoly's own parts, on MenolyModel's boxes: short fair hair, and a mask of bone with a horn over her right eye."""
    c = Canvas(64, 32)
    tressed(c, 0, 0, 9, 3, 9, MENOLY_HAIR, MENOLY_HAIR_SHADE)
    tressed(c, 36, 0, 9, 5, 5, MENOLY_HAIR, MENOLY_HAIR_SHADE, 2)
    box(c, 0, 13, 5, 5, 1, BONE)
    paint_where(c, faces(0, 13, 5, 5, 1)[2:], HOLLOW_BLACK, lambda x, y: y == 16 and x in (3, 4))
    box(c, 12, 13, 1, 4, 5, BONE)
    box(c, 26, 13, 1, 4, 1, BONE)
    paint_where(c, faces(26, 13, 1, 4, 1)[2:], BONE_SHADE, lambda x, y: y % 2 == 0)
    return c



def wonderweiss():
    """Wonderweiss's skin: very fair, untidy fair hair, wide violet eyes, freckles, his mouth a little open."""
    c = fraccion_skin(WONDERWEISS_SKIN, WONDERWEISS_HAIR, WONDERWEISS_EYE, WONDERWEISS_EYE)()
    for x in (9, 10, 13, 14):
        c.put(x, 11, WONDERWEISS_HAIR_SHADE)
    for x in (9, 14):
        c.put(x, 13, rgb(220, 178, 160))
    c.put(11, 14, rgb(120, 60, 70))
    c.put(12, 14, rgb(120, 60, 70))
    return c


def wonderweiss_uniform_layer_1(released=False):
    """Wonderweiss's white robe, its collar high and its sleeves long over his hands; released, only his chest is wrapped."""
    c = arrancar_uniform_layer_1()
    if released:
        c.rect(40, 16, 56, 32, CLEAR)
        c.rect(16, 16, 40, 32, EXTINGUIR_FLESH)
        paint_where(c, [(16, 20, 40, 32)], EXTINGUIR_FLESH_SHADE, lambda x, y: (x * 3 + y * 5) % 23 == 0)
        c.rect(16, 22, 40, 26, ARRANCAR_WHITE)
        c.rect(16, 24, 40, 25, ARRANCAR_FOLD)
        c.rect(0, 16, 16, 32, CLEAR)
    else:
        c.rect(16, 28, 40, 30, ARRANCAR_WHITE)
        c.rect(23, 20, 25, 32, ARRANCAR_BLACK)
        c.rect(16, 20, 40, 21, ARRANCAR_BLACK)
    return c


def wonderweiss_uniform_layer_2(released=False):
    """The skirts of his robe; released, bare pale legs under a torn sash."""
    c = arrancar_uniform_layer_2()
    if released:
        c.rect(0, 16, 16, 30, EXTINGUIR_FLESH)
        paint_where(c, [(0, 20, 16, 30)], EXTINGUIR_FLESH_SHADE, lambda x, y: x in (4, 7) or (x * 5 + y * 3) % 23 == 0)
    else:
        c.rect(5, 20, 6, 30, ARRANCAR_BLACK)
    return c


def wonderweiss_look():
    """Wonderweiss's own parts, on WonderweissModel's boxes: fair hair, a small crown of bone, a violet blade; released, a tall
    crown, swollen shoulders and thighs, and the arms with their hands."""
    c = Canvas(128, 64)
    tressed(c, 0, 0, 9, 4, 9, WONDERWEISS_HAIR, WONDERWEISS_HAIR_SHADE, 2)
    tressed(c, 36, 0, 9, 4, 5, WONDERWEISS_HAIR, WONDERWEISS_HAIR_SHADE, 2)
    paint_where(c, faces(0, 13, 10, 1, 10)[2:], BONE, lambda x, y: True)
    box(c, 40, 13, 1, 2, 1, BONE)
    box(c, 0, 26, 2, 8, 1, ARRANCAR_BLACK)
    paint_where(c, faces(0, 26, 2, 8, 1)[2:], EXTINGUIR_EDGE, lambda x, y: (x + y) % 3 == 0)
    box(c, 6, 26, 8, 2, 2, EXTINGUIR_SHADE)
    box(c, 26, 26, 5, 24, 1, EXTINGUIR_BLADE)
    paint_where(c, faces(26, 26, 5, 24, 1)[2:], EXTINGUIR_SHADE, lambda x, y: (x + y // 4) % 5 == 0)
    c.rect(27, 27, 28, 51, EXTINGUIR_EDGE)
    c.rect(31, 27, 32, 51, EXTINGUIR_EDGE)
    for u, v, w, h, d in ((64, 0, 10, 5, 10), (104, 0, 2, 7, 2), (112, 0, 3, 10, 2)):
        box(c, u, v, w, h, d, BONE)
        paint_where(c, faces(u, v, w, h, d)[2:], BONE_SHADE, lambda x, y: (x * 3 + y) % 7 == 0 or y == v + d + h - 1)
    for u, v, w, h, d in ((64, 15, 9, 9, 9), (100, 15, 6, 7, 6), (64, 34, 2, 14, 2), (72, 34, 3, 4, 4)):
        box(c, u, v, w, h, d, EXTINGUIR_FLESH)
        paint_where(c, faces(u, v, w, h, d), EXTINGUIR_FLESH_SHADE, lambda x, y: (x * 5 + y * 3) % 23 < 2)
    paint_where(c, faces(64, 15, 9, 9, 9)[2:], HOLLOW_BLACK, lambda x, y: y in (27, 28) and x % 3 == 1)
    paint_where(c, faces(72, 34, 3, 4, 4)[2:], EXTINGUIR_SHADE, lambda x, y: y > 39 and x % 2 == 0)
    return c


def ayon_look():
    """All of Ayon, on AyonModel's boxes: a deer's skull, one eye dark and the other alight, a jaw, antlers; a lion's mane on
    its head and down its back; its hide, and its swollen arms, veined; hooves; and a snake for a tail."""
    c = Canvas(128, 128)
    for u, v, w, h, d in ((0, 0, 8, 7, 7), (30, 0, 5, 4, 5), (50, 0, 4, 1, 8), (76, 0, 1, 8, 1), (82, 0, 1, 4, 1)):
        box(c, u, v, w, h, d, BONE)
        paint_where(c, faces(u, v, w, h, d), BONE_SHADE, lambda x, y: y == v + d and w > 1 or (x * 5 + y * 3) % 23 == 0)
    for x in (7, 12):  # its sockets
        c.rect(x, 8, x + 3, 11, AYON_HOOF)
    c.rect(13, 9, 14, 10, AYON_EYE)
    c.rect(35, 6, 36, 7, AYON_HOOF)
    c.rect(39, 6, 40, 7, AYON_HOOF)
    paint_where(c, [(35, 8, 40, 9)], AYON_HOOF, lambda x, y: x % 2 == 1)
    for u, v, w, h, d in ((0, 16, 13, 14, 9), (46, 16, 13, 14, 4)):
        box(c, u, v, w, h, d, AYON_MANE)
        paint_where(c, faces(u, v, w, h, d), AYON_MANE_SHADE, lambda x, y: (x * 2 + y) % 5 == 0)
        paint_where(c, faces(u, v, w, h, d), AYON_MANE_TIP, lambda x, y: (x * 2 + y) % 11 == 3)
        paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y >= v + d + h - 1 - x % 3)
    for u, v, w, h, d in ((0, 40, 16, 9, 9), (50, 40, 10, 6, 6), (0, 60, 6, 10, 6), (24, 60, 7, 11, 7), (52, 60, 10, 14, 10),
                          (92, 60, 8, 9, 8), (0, 86, 6, 7, 7), (26, 86, 4, 6, 4)):
        box(c, u, v, w, h, d, AYON_HIDE)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, AYON_HIDE_SHADE, 9)
        paint_where(c, [(u, v, u + d, v + d), (u + d + 2 * w, v, u + 2 * (w + d), v + d)], CLEAR, lambda x, y: True)
        if v == 60:  # its knuckles
            paint_where(c, faces(u, v, w, h, d)[2:], AYON_HIDE_SHADE, lambda x, y: h > 10 and y >= v + d + h - 3 and x % 2 == 0)
        if u in (52, 92):
            paint_where(c, faces(u, v, w, h, d)[2:], AYON_VEIN, lambda x, y: (x + y // 2 + (y // 5) % 2) % 6 == 0)
    paint_where(c, faces(0, 40, 16, 9, 9)[3:4], AYON_HIDE_SHADE, lambda x, y: x in (16, 17) or y == 54)
    paint_where(c, faces(0, 86, 6, 7, 7), AYON_MANE, lambda x, y: (x * 2 + y) % 3 != 0)
    box(c, 42, 86, 5, 2, 6, AYON_HOOF)
    for u, v, w, h, d in ((80, 28, 3, 3, 7), (100, 16, 4, 3, 6)):
        box(c, u, v, w, h, d, ANACONDA_SCALE)
        paint_where(c, faces(u, v, w, h, d), ANACONDA_SHADE, lambda x, y: (x + y) % 4 == 0 or (x - y) % 4 == 0 and y % 2 == 0)
    return c


def harribel():
    """Harribel's skin, an Arrancar NPC's, tanned, in fair hair, ragged over her brow, with green eyes."""
    c = recoloured(arrancar_npc, {ARRANCAR_SKIN: HARRIBEL_SKIN, HOLLOW_BLACK: HARRIBEL_HAIR})()
    for x, y, colour in ((8, 11, HARRIBEL_HAIR), (11, 11, HARRIBEL_HAIR_SHADE), (14, 11, HARRIBEL_HAIR), (9, 12, WHITE),
                         (15, 11, HARRIBEL_HAIR), (10, 12, HARRIBEL_EYE), (13, 12, HARRIBEL_EYE), (14, 12, WHITE)):
        c.put(x, y, colour)
    return c


def harribel_look():
    """The parts of Harribel's look no NPC shares, on HarribelModel's boxes: her hair, streaked, ragged at its edge; a braid,
    banded, tied near its end; the bone, fine, a row of teeth in it; and the collar, clear before it between black edges.

    Of her release: the blue mark under each eye, fine; the plate about her neck; a shoulder's plate and its fin's two steps;
    the great blade's sleeve, ribbed, and the blade, its edge bright and a dark slot down its middle; half the skirt, four
    plates to a side, cut to points; a ribbon; and the water, streaked, foam at its edges."""
    c = Canvas(128, 128)
    for u, v, w, h, d in ((0, 0, 9, 3, 9), (0, 12, 9, 4, 4), (36, 0, 2, 3, 1)):
        box(c, u, v, w, h, d, HARRIBEL_HAIR)
        paint_where(c, faces(u, v, w, h, d), HARRIBEL_HAIR_SHADE, lambda x, y: x % 4 == 1)
        paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y == v + d + h - 1 and x % 3 == 0)
    box(c, 42, 0, 1, 8, 1, HARRIBEL_HAIR)
    paint_where(c, [(42, 1, 46, 9)], HARRIBEL_HAIR_SHADE, lambda x, y: (x + y) % 2 == 0)
    c.rect(42, 7, 46, 8, HOLLOW_BLACK)
    box(c, 0, 20, 18, 6, 10, BONE)
    c.rect(0, 35, 56, 36, BONE_SHADE)
    paint_where(c, [(0, 32, 38, 34)], BONE_SHADE, lambda x, y: x % 3 == 0)
    box(c, 0, 36, 12, 5, 11, ARRANCAR_WHITE)
    c.rect(0, 47, 46, 48, ARRANCAR_BLACK)
    c.rect(12, 47, 22, 52, ARRANCAR_BLACK)
    c.rect(13, 47, 21, 52, CLEAR)
    c.rect(50, 0, 58, 20, OLA_EDGE)     # her bolt, on no box of hers
    c.rect(52, 2, 56, 18, OLA_LIGHT)
    c.rect(0, 53, 12, 65, TIBURON_BLUE)     # and a drop of La Gota
    c.rect(1, 54, 11, 64, rgb(*TIBURON_WATER[:3]))
    for x in (66, 76):
        paint_where(c, [(x, 57, x + 2, 61)], TIBURON_BLUE, lambda u, v: u - x == (v > 58) * (x > 70) or v < 59)
    for u, v, w, h, d in ((64, 0, 11, 5, 7), (100, 0, 6, 2, 7), (64, 12, 1, 3, 6), (78, 12, 1, 2, 4), (92, 11, 7, 8, 7),
                          (64, 43, 7, 7, 7)):
        for x0, y0, x1, y1 in faces(u, v, w, h, d):
            bone_plate(c, x0, y0, x1, y1)
    c.rect(64, 7, 100, 8, WHITE)
    paint_where(c, faces(92, 11, 7, 8, 7)[2:], BONE_SHADE, lambda x, y: y in (20, 23))
    for u, v, w, h, d in ((64, 26, 2, 8, 9), (86, 26, 1, 4, 6), (102, 26, 1, 2, 3)):
        box(c, u, v, w, h, d, STEEL)
        for x0, y0, x1, y1 in faces(u, v, w, h, d)[2::2]:
            c.rect(x0, y0, x0 + 1, y1, EDGE)
            c.rect(x1 - 1, y0, x1, y1, EDGE)
    for x0, y0, x1, y1 in faces(64, 26, 2, 8, 9)[2::2]:
        c.rect(x0 + 3, y0, x1 - 3, y1 - 1, TIBURON_SUIT)
    paint_where(c, [(64, 50, 92, 57)], BONE_SHADE, lambda x, y: x % 4 == 3)
    paint_where(c, [(64, 50, 92, 57)], CLEAR, lambda x, y: y >= 55 and x % 4 != 1 and (y == 56 or x % 4 == 3))
    c.rect(92, 44, 94, 56, TIBURON_BLUE)
    c.rect(93, 55, 94, 56, CLEAR)
    for x0, y0, x1, y1 in ((64, 64, 75, 97), (75, 64, 86, 78)):
        c.rect(x0, y0, x1, y1, TIBURON_WATER)
        paint_where(c, [(x0, y0, x1, y1)], TIBURON_FOAM, lambda x, y: (x * 5 + y * 2) % 23 == 0 or x < 75 and y == 64)
    return c


def tiburon_water(boiling=False):
    """A pool of Harribel's from above, 16 texels to a block: round, blue enough to show on white stone, paler at its edge.
    Boiling, white within that blue, with rings of bubbles that fall elsewhere as it is turned."""
    c = Canvas(48, 48)
    for reach, colour in ((23.9, TIBURON_FOAM), (22.0, TIBURON_WATER), (20.5, (38, 124, 202, 170))):
        paint_where(c, [(0, 0, 48, 48)], colour, lambda x, y: math.hypot(x - 23.5, y - 23.5) < reach)
    if boiling:
        paint_where(c, [(0, 0, 48, 48)], (240, 248, 252, 235), lambda x, y: math.hypot(x - 23.5, y - 23.5) < 19.5)
        for u, v, size in ((12, 17, 4), (23, 9, 3), (20, 25, 2), (34, 16, 2), (29, 33, 5), (14, 33, 3), (38, 26, 3)):
            paint_where(c, [(0, 0, 48, 48)], TIBURON_BLUE, lambda x, y: size - 1 <= math.hypot(x - u, y - v) < size)
    return c


def tiburon_cascada():
    """Cascada's wall from its foot over its crest to its tail, which thins away: foam at both edges, streaks between."""
    c = Canvas(64, 64)
    for x, y in ((i % 64, i // 64) for i in range(64 * 64)):
        foam = y < 5 + x * 7 % 4 or abs(y - 32) < 4 + x * 5 % 3
        r, g, b, a = TIBURON_FOAM if foam else (38, 124, 202, 190) if (x + y // 6 * 3) % 8 < 3 else (92, 164, 214, 170)
        c.put(x, y, (r, g, b, a * min(20, 63 - y) // 20))
    return c


def tiburon(slot=CLEAR):
    """Tiburón sealed: a short, very broad blade, a slot cut down its middle, over a narrow guard and a blue grip."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            along, across, half = x - y + 31, x + y - 31, min(8, (26 - x + y) * 2 // 3)
            if 2 <= along <= 15 and abs(across) <= 1:
                c.put(x, y, SILVER if along <= 3 else TIBURON_WRAP if along % 4 < 2 else WRAP)
            elif 16 <= along <= 18 and abs(across) <= 6:
                c.put(x, y, SILVER_SHADE if along == 16 else SILVER)
            elif 19 <= along and abs(across) <= half and not (24 <= along <= 44 and abs(across) <= 2):
                c.put(x, y, EDGE if abs(across) >= half - 1 else SHADE if across < 0 else STEEL)
            elif 24 <= along <= 44 and abs(across) <= 2:
                c.put(x, y, slot)
    return c


def baraggan():
    """Baraggan's skin, an Arrancar NPC's in white hair, which leaves his brow bare; his eyes are his look's."""
    c = recoloured(arrancar_npc, {ARRANCAR_SKIN: BARAGGAN_SKIN, HOLLOW_BLACK: BARAGGAN_HAIR, VOID: BARAGGAN_SKIN})()
    c.rect(8, 8, 16, 11, BARAGGAN_SKIN)
    return c


def baraggan_uniform_layer_1():
    """Baraggan's coat: the uniform's jacket with its black sash, shut from his collar down along a black edge."""
    c = arrancar_uniform_layer_1()
    c.rect(20, 20, 28, 28, ARRANCAR_WHITE)
    c.rect(24, 20, 25, 28, ARRANCAR_BLACK)
    return c


def baraggan_look():
    """The parts of Baraggan's look no NPC shares, on BaragganModel's boxes: his face at twice the skin's fineness, with heavy
    brows, his left eye open and his right shut under the line of an old scar; his moustache; the crown of bone, its band and
    a point; his hair, streaked back; the fur; the chain and the sun of gold, a band; a half of his coat's skirts; and the axe
    he holds out, its haft with a spike at its end and one of its two blades, which are each other's mirror."""
    c = Canvas(96, 112)
    for x in (2, 9):
        c.rect(x, 5, x + 5, 7, BARAGGAN_HAIR)
        c.rect(x, 9 - x // 4, x + 5, 10 - x // 4, BARAGGAN_SHADE)
    c.rect(10, 8, 14, 10, WHITE)
    c.rect(11, 8, 13, 10, BARAGGAN_EYE)
    line(c, 6, 4, 3, 12, BARAGGAN_SCAR)
    for u, v, w, h, d in ((32, 0, 12, 3, 3), (32, 6, 4, 7, 2), (0, 32, 9, 4, 8), (34, 32, 7, 7, 2), (54, 32, 3, 6, 1)):
        box(c, u, v, w, h, d, BARAGGAN_HAIR)
        paint_where(c, faces(u, v, w, h, d), BARAGGAN_HAIR_SHADE, lambda x, y: x % 3 == 1)
    for u, v, w, h, d in ((0, 16, 20, 4, 12), (44, 6, 3, 3, 1), (52, 6, 1, 6, 1)):
        box(c, u, v, w, h, d, BONE)
    c.rect(0, 31, 64, 32, BONE_SHADE)
    for u, w, h, d in ((0, 11, 5, 3), (28, 4, 3, 6), (48, 3, 6, 1)):
        box(c, u, 45, w, h, d, BARAGGAN_FUR)
        paint_where(c, faces(u, 45, w, h, d), BARAGGAN_FUR_TIP, lambda x, y: (x * 2 + y * 3) % 5 == 0)
    for u, v, w, h, d in ((0, 54, 11, 1, 7), (36, 54, 5, 5, 1), (28, 62, 7, 2, 7)):
        box(c, u, v, w, h, d, BARAGGAN_GOLD)
    paint_where(c, [(0, 61, 36, 62), (28, 70, 56, 71)], BARAGGAN_GOLD_SHADE, lambda x, y: x % 2 == 0 or y == 70)
    # The sun: round, with no corners, its rays between.
    paint_where(c, [(36, 54, 48, 60)], CLEAR, lambda x, y: y == 54 and x in (37, 41, 42, 46)
                or y in (55, 59) and x in (36, 37, 41, 42, 43, 47))
    paint_where(c, [(37, 55, 42, 60)], BARAGGAN_GOLD_SHADE, lambda x, y: abs(x - 39) + abs(y - 57) == 2)
    box(c, 0, 62, 7, 11, 7, ARRANCAR_WHITE)
    paint_where(c, faces(0, 62, 7, 11, 7)[2:], ARRANCAR_FOLD, lambda x, y: x % 3 == 2 and y > 70)
    c.rect(0, 79, 28, 80, ARRANCAR_BLACK)
    c.rect(10, 69, 11, 80, ARRANCAR_BLACK)
    c.rect(11, 69, 21, 80, CLEAR)
    box(c, 64, 0, 2, 56, 2, ARROGANTE_HAFT)
    for y, ends, colour in ((2, 4, BARAGGAN_GOLD), (28, 30, BARAGGAN_GOLD), (44, 47, BARAGGAN_GOLD), (52, 58, STEEL)):
        c.rect(64, y, 72, ends, colour)
    box(c, 72, 0, 10, 9, 1, BARAGGAN_GOLD_SHADE)
    # Broadening to its edge, which is this far from the haft's side in the front face and the back.
    for face, out in (((73, 11, 79, 27), lambda x: x - 73), ((80, 11, 86, 27), lambda x: 85 - x)):
        paint_where(c, [face], ARROGANTE_IRON, lambda x, y: abs(2 * y - 37) <= 9 + out(x) * 6 // 5)
        paint_where(c, [face], EDGE, lambda x, y: out(x) == 5)
    c.rect(79, 11, 80, 27, EDGE)
    return c


def baraggan_released():
    """Baraggan's skin released: bone, whole and plain, from his crown to the hands that his sleeves leave bare."""
    c = recoloured(arrancar_npc, {ARRANCAR_SKIN: BONE, HOLLOW_BLACK: BONE, VOID: BONE})()
    for u, v in ((40, 16), (32, 48)):
        paint_where(c, [(u, v + 14, u + 16, v + 16)], BONE_SHADE, lambda x, y: x % 2 == 1)    # between his fingers
        c.rect(u + 8, v, u + 12, v + 4, BONE_SHADE)
    return c


def baraggan_uniform_layer_1_released():
    """Baraggan's robe about his chest and arms, shut down a seam of purple, its sleeves to his knuckles; none on his legs."""
    c = Canvas(64, 32)
    c.rect(20, 16, 36, 20, ARROGANTE_ROBE)
    c.rect(16, 20, 40, 32, ARROGANTE_ROBE)
    c.rect(44, 16, 48, 20, ARROGANTE_ROBE)
    c.rect(40, 20, 56, 30, ARROGANTE_ROBE)
    paint_where(c, [(16, 20, 40, 32), (40, 20, 56, 30)], ROBE, lambda x, y: x % 4 == 1)
    c.rect(23, 20, 25, 32, ARROGANTE_HAFT)
    c.rect(40, 29, 56, 30, ARROGANTE_HAFT)
    return c


def baraggan_released_look():
    """The parts of Arrogante's look, on BaragganModel's boxes, his hair, belt and skirts clear: a skull's face, pale and
    shut, a still point in each eye; the crown and the bands of gold; the fur; Gran Caída, its haft and one of two like
    blades; the robe to the floor, black over dark purple; the necklace and the chain."""
    c = Canvas(96, 112)
    c.rect(0, 0, 16, 16, BONE)
    c.rect(1, 5, 15, 6, BONE_SHADE)
    for x, brow, eye, cheek in ((2, 5, 4, 1), (10, 10, 11, 13)):
        c.rect(x, 6, x + 4, 10, VOID)
        c.put(brow, 6, BONE_SHADE)
        c.put(eye, 8, BONE_SHADE)
        c.rect(cheek, 11, cheek + 2, 14, BONE_SHADE)
    paint_where(c, [(6, 10, 10, 12)], VOID, lambda x, y: y == 11 or x in (7, 8))
    c.rect(0, 13, 1, 16, BONE_SHADE)
    c.rect(15, 13, 16, 16, BONE_SHADE)
    paint_where(c, [(4, 13, 12, 16)], BONE_SHADE, lambda x, y: y == 14 or x % 2 == 0)
    for u, v, w, h, d in ((0, 16, 20, 4, 12), (44, 6, 3, 3, 1), (52, 6, 1, 6, 1), (28, 62, 7, 2, 7)):
        box(c, u, v, w, h, d, BARAGGAN_GOLD)
    c.rect(0, 31, 64, 32, BARAGGAN_GOLD_SHADE)
    c.rect(28, 70, 56, 71, BARAGGAN_GOLD_SHADE)
    for u, w, h, d in ((0, 11, 5, 3), (28, 4, 3, 6), (48, 3, 6, 1)):
        box(c, u, 45, w, h, d, BARAGGAN_FUR)
        paint_where(c, faces(u, 45, w, h, d), BARAGGAN_FUR_TIP, lambda x, y: (x * 2 + y * 3) % 5 == 0)
    box(c, 64, 0, 2, 56, 2, ROBE)
    for y, ends, colour in ((2, 4, BARAGGAN_GOLD), (40, 42, BARAGGAN_GOLD), (50, 58, ARROGANTE_IRON)):
        c.rect(64, y, 72, ends, colour)
    # A blade grows from the haft and narrows, swept on, to its point, which is this far out in the front face and the back.
    for face, out in (((73, 1, 81, 18), lambda x: x - 73), ((82, 1, 90, 18), lambda x: 89 - x)):
        paint_where(c, [face], ARROGANTE_BLADE, lambda x, y: 2 + out(x) ** 2 // 4 <= y - 1 <= 10 + out(x) * 6 // 7)
        paint_where(c, [face], EDGE, lambda x, y: y - 1 == 10 + out(x) * 6 // 7)
    for u, w, h, d in ((0, 12, 9, 8), (40, 14, 9, 10)):
        box(c, u, 80, w, h, d, ARROGANTE_ROBE)
        paint_where(c, faces(u, 80, w, h, d)[2:], ROBE, lambda x, y: x % 4 < 2)
        c.rect(u + d + w // 2 - 1, 80 + d, u + d + w // 2 + 1, 80 + d + h, ARROGANTE_HAFT)
    c.rect(40, 97, 88, 98, ARROGANTE_HAFT)
    for x, y in ((0, 0), (0, 1), (1, 2), (1, 3), (2, 4), (5, 0), (5, 1), (4, 2), (4, 3), (3, 4)):
        c.put(x, 100 + y, BARAGGAN_GOLD)
    c.rect(2, 105, 4, 107, BARAGGAN_GOLD_SHADE)
    box(c, 12, 100, 1, 9, 1, BARAGGAN_GOLD)
    paint_where(c, [(12, 101, 16, 110)], BARAGGAN_GOLD_SHADE, lambda x, y: y % 3 == 0)
    return c


def arrogante():
    """Arrogante sealed: a great axe, a broad blade either side of its haft's head, a spike between, gold at its collars."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            along, across = x - y + 31, abs(x + y - 31)
            off = math.hypot(along - 40, across)
            if 2 <= along <= 56 and across <= 1:
                c.put(x, y, BARAGGAN_GOLD if along in (2, 3, 30, 31, 49, 50) else STEEL if along > 50 else ARROGANTE_HAFT)
            elif 2 <= across and off <= 16 and abs(along - 40) <= 4 + across * 3 // 4:
                c.put(x, y, EDGE if off > 13.5 else ARROGANTE_IRON if across > 3 else BARAGGAN_GOLD_SHADE)
    return c


def starrk():
    """Starrk's skin, an Arrancar NPC's in dark hair parted over his brow, with tired eyes, a faint beard and white gloves."""
    c = recoloured(arrancar_npc, {ARRANCAR_SKIN: STARRK_SKIN, HOLLOW_BLACK: STARRK_HAIR, VOID: STARRK_EYE})()
    c.rect(11, 10, 14, 11, STARRK_SKIN)
    for x in (9, 13):
        c.rect(x, 11, x + 2, 12, STARRK_SHADE)
        c.put(x if x < 12 else x + 1, 12, WHITE)
    c.rect(11, 14, 13, 15, STARRK_SHADE)
    paint_where(c, [(10, 14, 14, 16)], STARRK_BEARD, lambda x, y: y == 15 or x in (10, 13))
    for u, v in ((40, 16), (32, 48)):
        c.rect(u + 8, v, u + 12, v + 4, ARRANCAR_WHITE)
        c.rect(u, v + 12, u + 16, v + 16, ARRANCAR_WHITE)
        c.rect(u, v + 13, u + 16, v + 14, ARRANCAR_FOLD)
    return c


def starrk_uniform_layer_1():
    """Starrk's jacket: black at the throat behind the bone, shut down a broad black edge, its sleeves short of his gloves."""
    c = arrancar_uniform_layer_1()
    c.rect(20, 20, 28, 28, ARRANCAR_WHITE)
    c.rect(20, 20, 28, 22, ARRANCAR_BLACK)
    c.rect(47, 20, 48, 22, ARRANCAR_BLACK)  # the sleeves' own strip in the throat's plane, so none flickers
    c.rect(23, 22, 25, 28, ARRANCAR_BLACK)
    c.rect(48, 16, 52, 20, CLEAR)
    c.rect(40, 29, 56, 32, CLEAR)
    c.rect(40, 28, 56, 29, ARRANCAR_BLACK)
    return c


def starrk_uniform_layer_1_released():
    """Starrk's coat: grey, open before on his white jacket, its sleeves furred short of his hands, two belts round it."""
    c = starrk_uniform_layer_1()
    for x0, y0, x1, y1 in ((20, 16, 36, 20), (16, 20, 22, 32), (26, 20, 40, 32), (44, 16, 48, 20), (40, 20, 56, 28)):
        c.rect(x0, y0, x1, y1, STARRK_COAT)
        paint_where(c, [(x0, max(y0, 20), x1, y1)], STARRK_COAT_SHADE, lambda x, y: x % 4 == 1)
    fur(c, 40, 26, 56, 28)
    c.rect(40, 28, 56, 29, CLEAR)
    for y in (27, 30):
        c.rect(16, y, 40, y + 2, ARRANCAR_BLACK)
        paint_where(c, [(16, y, 40, y + 2)], CARTRIDGE, lambda x, y: x % 2 == 0)
    return c


def fur(c, x0, y0, x1, y1):
    """Paints this rectangle with the grey fur of Starrk's coat."""
    c.rect(x0, y0, x1, y1, STARRK_FUR)
    paint_where(c, [(x0, y0, x1, y1)], STARRK_FUR_TIP, lambda x, y: (x * 2 + y * 3) % 5 == 0)
    paint_where(c, [(x0, y0, x1, y1)], STARRK_COAT_SHADE, lambda x, y: (x * 2 + y * 3) % 7 == 1)


def starrk_look():
    """Starrk's own parts, on StarrkModel's boxes: hair, a lock, a shut lid; the jaw, toothed; the collar, clear in front;
    and released, his eyepiece, his coat's fur and half its skirts, and a pistol's barrel, lock, grip and muzzle, these
    once more, 26 lower and half as bright, for the pair at his hips."""
    c = Canvas(64, 128)
    for u, v, w, h, d in ((0, 0, 9, 3, 9), (0, 12, 9, 5, 4), (36, 0, 3, 6, 1)):
        box(c, u, v, w, h, d, STARRK_HAIR)
        paint_where(c, faces(u, v, w, h, d), STARRK_HAIR_SHADE, lambda x, y: x % 4 == 1)
        paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y == v + d + h - 1 and x % 3 == 0 and x < 36)
    c.rect(48, 0, 50, 1, STARRK_HAIR_SHADE)
    box(c, 0, 21, 19, 6, 9, BONE)
    c.rect(9, 21, 28, 30, CLEAR)
    c.rect(0, 35, 56, 36, BONE_SHADE)
    paint_where(c, [(0, 30, 37, 32)], CLEAR, lambda x, y: x % 3 == 0 or y == 30 and x not in (10, 11, 25, 26))
    paint_where(c, [(8, 35, 29, 36)], CLEAR, lambda x, y: x < 10 or x > 26)
    box(c, 0, 36, 12, 4, 11, ARRANCAR_WHITE)
    c.rect(0, 47, 46, 48, ARRANCAR_BLACK)
    c.rect(12, 47, 22, 51, ARRANCAR_BLACK)
    c.rect(13, 47, 21, 51, CLEAR)
    box(c, 52, 0, 3, 3, 1, BONE)
    c.put(54, 2, STARRK_EYE)
    for u, w, h, d in ((0, 11, 5, 3), (28, 4, 3, 6), (48, 3, 10, 1)):
        for net in faces(u, 51, w, h, d):
            fur(c, *net)
    box(c, 0, 62, 7, 11, 7, STARRK_COAT)
    paint_where(c, faces(0, 62, 7, 11, 7)[2:], STARRK_COAT_SHADE, lambda x, y: x % 4 == 1)
    fur(c, 0, 78, 28, 80)
    c.rect(11, 69, 21, 80, CLEAR)
    fur(c, 10, 69, 11, 80)
    for u, v, w, h, d, colour in ((28, 70, 3, 22, 3, STEEL), (40, 70, 4, 10, 5, LOS_LOBOS_GUARD),
                                  (0, 80, 3, 4, 8, LOS_LOBOS_WRAP), (46, 36, 4, 2, 4, EDGE)):
        box(c, u, v, w, h, d, colour)
    paint_where(c, [(28, 73, 40, 95)], LOS_LOBOS_GUARD, lambda x, y: y in (78, 85) or x == 32 and y > 85)
    c.rect(55, 37, 57, 39, VOID)
    for x0, y0, x1, y1 in ((46, 36, 62, 42), (28, 70, 64, 95), (0, 80, 28, 95)):
        for x, y in ((x, y) for x in range(x0, x1) for y in range(y0, y1)):
            r, g, b, a = c.get(x, y)
            c.put(x, y + 26, (r // 2, g // 2, b // 2, a))
    return c


def dordoni():
    """Dordoni's skin, an Arrancar NPC's, tan, his dark hair swept back from his brow, with thick brows, a small beard and
    brown eyes. His moustache is his look's."""
    c = recoloured(arrancar_npc, {ARRANCAR_SKIN: DORDONI_SKIN, HOLLOW_BLACK: DORDONI_HAIR})()
    c.rect(9, 9, 15, 11, DORDONI_SKIN)
    c.rect(0, 13, 6, 16, DORDONI_SKIN)
    c.rect(18, 13, 24, 16, DORDONI_SKIN)
    for outer, inner in ((9, 10), (14, 13)):
        c.put(outer, 11, DORDONI_HAIR)
        c.put(inner, 11, DORDONI_HAIR)
        c.put(outer, 12, WHITE)
        c.put(inner, 12, DORDONI_EYE)
    c.rect(11, 14, 13, 15, DORDONI_SHADE)
    c.rect(11, 15, 13, 16, DORDONI_HAIR)
    return c


def dordoni_uniform_layer_1(released=False):
    """Dordoni's jacket: short as a dancer's, open below the ruff on a black shirt, its edges and cuffs broad and black."""
    c = arrancar_uniform_layer_1()
    c.rect(20, 20, 28, 32, ARRANCAR_BLACK)
    for x in (20, 26):
        c.rect(x, 20, x + 2, 27, ARRANCAR_WHITE)
    c.rect(16, 26, 40, 28, ARRANCAR_BLACK)
    c.rect(16, 28, 40, 30, GIRALDA_WRAP if released else ARRANCAR_WHITE)
    c.rect(16, 30, 40, 32, ARRANCAR_BLACK)
    c.rect(40, 29, 56, 32, ARRANCAR_BLACK)
    return c


def giralda():
    """Giralda sealed: an Asauchi's blade over a wrap in the wind's green, its guard of brass curled up at both ends."""
    c = recoloured(asauchi, {WRAP: GIRALDA_WRAP, GUARD: GIRALDA_GUARD})()
    for x, y in ((3, 8), (3, 7), (7, 12), (8, 12)):
        c.put(x, y, GIRALDA_GUARD)
    return c


def wind(c, x0, y0, x1, y1):
    """Paints this rectangle with wind that is seen through, in slanting streaks."""
    c.rect(x0, y0, x1, y1, WIND_PALE)
    paint_where(c, [(x0, y0, x1, y1)], WIND_DEEP, lambda x, y: (x + 2 * y) % 7 < 2)
    paint_where(c, [(x0, y0, x1, y1)], WIND_CREST, lambda x, y: (x + 2 * y) % 7 == 4)


def dordoni_look():
    """Dordoni's own parts, on DordoniModel's boxes: the band of bone and its horns, his moustache, the ruff; and released,
    shin plates with their spurs, the hips' spikes, and all his wind: the cyclones' rings, the birds and their long necks."""
    c = Canvas(128, 128)
    for u, v, w, h, d in ((0, 0, 9, 2, 9), (36, 0, 2, 5, 2), (44, 0, 1, 4, 1)):
        box(c, u, v, w, h, d, BONE)
    paint_where(c, faces(0, 0, 9, 2, 9)[2:], BONE_SHADE, lambda x, y: y == 10)
    c.rect(9, 0, 27, 9, CLEAR)
    paint_where(c, faces(36, 0, 2, 5, 2)[2:], BONE_SHADE, lambda x, y: x % 2 == 0)
    box(c, 48, 0, 4, 1, 1, DORDONI_HAIR)
    box(c, 48, 3, 1, 2, 1, DORDONI_HAIR)
    box(c, 0, 12, 10, 2, 7, WHITE)
    paint_where(c, faces(0, 12, 10, 2, 7), ARRANCAR_FOLD, lambda x, y: x % 2 == 0)
    box(c, 0, 22, 6, 7, 6, BONE)
    paint_where(c, faces(0, 22, 6, 7, 6)[2:], BONE_SHADE, lambda x, y: y in (28, 34) or x % 6 == 0)
    c.rect(8, 30, 10, 33, GIRALDA_GUARD)
    box(c, 24, 22, 1, 6, 4, BONE_SHADE)
    box(c, 36, 22, 2, 9, 2, BONE)
    paint_where(c, faces(36, 22, 2, 9, 2)[2:], BONE_SHADE, lambda x, y: x % 2 == 0)
    wind(c, 0, 64, 64, 80)
    c.rect(10, 64, 30, 74, CLEAR)
    wind(c, 48, 64, 64, 76)
    wind(c, 64, 64, 86, 75)
    wind(c, 88, 64, 104, 76)
    paint_where(c, [(88, 64, 104, 76)], WIND_CREST, lambda x, y: True)
    for x in (68, 77):  # an eye at each side of its head
        c.rect(x, 71, x + 1, 73, VOID)
    wind(c, 0, 84, 38, 103)
    return c


def cirucci():
    """Cirucci's skin, an Arrancar NPC's, fair, in purple hair to her jaw, with violet eyes, long lashes and a dark drop under
    each eye."""
    c = recoloured(arrancar_npc, {ARRANCAR_SKIN: CIRUCCI_SKIN, HOLLOW_BLACK: CIRUCCI_HAIR})()
    c.rect(9, 10, 12, 11, CIRUCCI_SKIN)
    c.rect(8, 11, 9, 14, CIRUCCI_HAIR)
    c.rect(15, 11, 16, 14, CIRUCCI_HAIR)
    for outer, inner in ((9, 10), (14, 13)):
        c.put(outer, 11, HOLLOW_BLACK)
        c.put(inner, 11, HOLLOW_BLACK)
        c.put(outer, 12, WHITE)
        c.put(inner, 12, CIRUCCI_EYE)
        c.put(outer, 14, CIRUCCI_EYE)
    c.rect(11, 14, 13, 15, CIRUCCI_BLUSH)
    c.rect(0, 14, 8, 16, CIRUCCI_SKIN)
    c.rect(16, 14, 24, 16, CIRUCCI_SKIN)
    return c


def cirucci_uniform_layer_1():
    """Cirucci's bodice, white and laced in black down the middle, with bare shoulders over long white gloves; and boots to
    the knee, laced too."""
    c = arrancar_uniform_layer_1()
    c.rect(20, 20, 28, 28, ARRANCAR_WHITE)
    c.rect(20, 20, 28, 21, ARRANCAR_BLACK)
    paint_where(c, [(22, 22, 26, 30)], ARRANCAR_BLACK, lambda x, y: (x + y) % 3 == 0)
    c.rect(44, 16, 52, 20, CLEAR)
    c.rect(40, 20, 56, 32, CLEAR)
    c.rect(40, 25, 56, 32, ARRANCAR_WHITE)
    c.rect(40, 25, 56, 26, ARRANCAR_BLACK)
    c.rect(0, 24, 16, 31, ARRANCAR_WHITE)
    c.rect(0, 24, 16, 25, ARRANCAR_BLACK)
    paint_where(c, [(5, 25, 7, 31)], ARRANCAR_BLACK, lambda x, y: (x + y) % 2 == 0)
    return c


def cirucci_uniform_layer_2():
    """Under her skirt: short white drawers and dark stockings."""
    c = arrancar_uniform_layer_2()
    c.rect(0, 20, 16, 30, ARRANCAR_BLACK)
    c.rect(0, 20, 16, 22, ARRANCAR_WHITE)
    return c


def golondrina():
    """Golondrina sealed: a short handle, a loop of thread, and the round disc edged with points."""
    c = Canvas(16, 16)
    for i in range(5):
        c.rect(1 + i, 13 - i, 3 + i, 15 - i, CIRUCCI_HAIR)
    for x, y in ((6, 8), (7, 7), (7, 6), (6, 5), (5, 5), (4, 6), (4, 7), (5, 8), (8, 6)):
        c.put(x, y, GOLONDRINA_EDGE)
    for y in range(1, 9):
        for x in range(7, 16):
            far = (x - 11) ** 2 + (y - 4.5) ** 2
            if far < 16:
                c.put(x, y, EDGE if far > 9 else STEEL if far > 2.5 else CIRUCCI_HAIR)
    for x, y in ((11, 0), (15, 2), (15, 7), (11, 9), (7, 7), (7, 2)):
        c.put(x, y, WHITE)
    return c


def cirucci_look():
    """Cirucci's own parts, on CirucciModel's boxes: hair, the pin of bone, a bow, skirts and sleeves with their frills; and
    released, her claws, the wings' arms, one moon-shaped blade, the tail and its long edge; the thread and the disc."""
    c = Canvas(128, 128)
    for u, v, w, h, d in ((0, 0, 9, 3, 9), (0, 12, 9, 5, 5)):
        box(c, u, v, w, h, d, CIRUCCI_HAIR)
        paint_where(c, faces(u, v, w, h, d), CIRUCCI_HAIR_SHADE, lambda x, y: x % 4 == 1)
    box(c, 36, 0, 1, 2, 6, BONE)
    box(c, 50, 0, 1, 5, 1, BONE)
    c.rect(50, 5, 54, 6, BONE_SHADE)
    box(c, 56, 0, 5, 2, 1, ARRANCAR_BLACK)
    c.rect(59, 1, 60, 3, CIRUCCI_EYE)
    for u, v, w, h, d in ((0, 24, 10, 4, 7), (0, 36, 12, 4, 9), (36, 12, 6, 5, 6)):
        box(c, u, v, w, h, d, ARRANCAR_WHITE)
        paint_where(c, faces(u, v, w, h, d)[2:], ARRANCAR_FOLD, lambda x, y: x % 3 == 0)
        base = v + d + h
        c.rect(u, base - 2, u + 2 * (w + d), base - 1, ARRANCAR_BLACK)
        paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y == base - 1 and x % 3 == 1)
    box(c, 64, 12, 5, 8, 5, BONE)
    paint_where(c, faces(64, 12, 5, 8, 5)[2:], CIRUCCI_HAIR, lambda x, y: y in (17, 24) or x % 5 == 2 and y > 20)
    box(c, 64, 0, 14, 2, 2, BONE)
    paint_where(c, faces(64, 0, 14, 2, 2), BONE_SHADE, lambda x, y: x % 4 == 0)
    for u in (0, 8):  # the blade's two sides, a moon on its back that bulges outwards
        for y in range(20):
            for x in range(8):
                outer = (x + 3.0) ** 2 / 100.0 + (y - 9.5) ** 2 / 100.0
                inner = (x + 5.0) ** 2 / 64.0 + (y - 9.5) ** 2 / 81.0
                if outer <= 1.0 and inner > 1.0:
                    shade = outer > 0.78
                    c.put(u + (x if u == 0 else 7 - x), 64 + y, GOLONDRINA_EDGE if shade else EDGE if x % 3 else SILVER)
    box(c, 96, 0, 2, 2, 6, BONE)
    paint_where(c, faces(96, 0, 2, 2, 6), BONE_SHADE, lambda x, y: x % 3 == 0)
    box(c, 96, 10, 1, 4, 14, EDGE)
    paint_where(c, faces(96, 10, 1, 4, 14)[2:], GOLONDRINA_EDGE, lambda x, y: y in (24, 27))
    c.rect(0, 92, 34, 110, GOLONDRINA_EDGE)
    box(c, 36, 92, 7, 1, 7, STEEL)
    paint_where(c, faces(36, 92, 7, 1, 7)[:2], EDGE, lambda x, y: (x - 36) % 7 in (0, 6) or y in (92, 98))
    paint_where(c, faces(36, 92, 7, 1, 7)[:2], CIRUCCI_HAIR, lambda x, y: (x - 36) % 7 in (3, 4) and y in (95, 96))
    return c


def gantenbainne():
    """Gantenbainne's skin, an Arrancar NPC's, tan, with his burnt orange hair, thick brows, brown eyes and a small beard."""
    c = recoloured(arrancar_npc, {ARRANCAR_SKIN: GANTEN_SKIN, HOLLOW_BLACK: GANTEN_HAIR})()
    c.rect(9, 10, 15, 11, GANTEN_SKIN)
    for outer, inner in ((9, 10), (14, 13)):
        c.put(outer, 11, GANTEN_HAIR_SHADE)
        c.put(inner, 11, GANTEN_HAIR_SHADE)
        c.put(outer, 12, WHITE)
        c.put(inner, 12, DORDONI_EYE)
    c.rect(11, 14, 13, 15, GANTEN_SHADE)
    c.rect(11, 15, 13, 16, GANTEN_HAIR)
    return c


def gantenbainne_uniform_layer_1(released=False):
    """Gantenbainne's jacket: white, crossed over his chest with broad black edges; its sleeves gone once he releases."""
    c = arrancar_uniform_layer_1()
    c.rect(20, 20, 28, 32, ARRANCAR_WHITE)
    paint_where(c, [(20, 20, 28, 29)], ARRANCAR_BLACK, lambda x, y: x - 20 in (y - 20, y - 19) or 27 - x in (y - 20, y - 19))
    c.rect(16, 29, 40, 31, ARRANCAR_BLACK)
    c.rect(40, 29, 56, 32, ARRANCAR_BLACK)
    if released:
        c.rect(40, 16, 56, 32, CLEAR)
    return c


def cross_of_scaffold():
    """Cross of Scaffold: a great sword as long as its bearer, its broad blade open down the middle, a cross for its guard."""
    c = Canvas(32, 32)
    edge, steel, dark, wrap = rgb(226, 230, 232), rgb(150, 156, 164), rgb(78, 82, 92), rgb(52, 44, 58)
    for i in range(20):
        x, y = 10 + i, 21 - i
        width = min(5, 20 - i)
        for w in range(width):
            # A slit runs up the middle of it, from the guard to half its length.
            if w == 2 and 2 < i < 13:
                continue
            c.put(x + w // 2, y + (w + 1) // 2, dark if w == 0 else edge if w == width - 1 else steel)
    # The guard: an arm to each side, with a foot at its end.
    for k in range(-5, 6):
        c.put(10 + k, 22 + k, dark if abs(k) == 5 else steel)
        c.put(11 + k, 22 + k, edge if abs(k) < 5 else dark)
    for x, y in ((4, 18), (6, 16), (14, 28), (16, 26)):
        c.put(x, y, steel)
    for px in range(1, 9):
        c.put(px, 31 - px, wrap if px % 2 else dark)
        c.put(px, 32 - px, dark if px % 2 else wrap)
    return c


def kubikiri_orochi():
    """Hiyori's Kubikiri Orochi: a broad cleaver as long as she is, with teeth like a saw's all along its edge."""
    c = Canvas(32, 32)
    edge, steel, dark, wrap = rgb(224, 228, 232), rgb(150, 156, 166), rgb(84, 88, 98), rgb(150, 44, 40)
    for i in range(21):
        x, y = 9 + i, 22 - i
        width = 5 if i < 18 else 5 - 2 * (i - 17)
        for w in range(max(1, width)):
            c.put(x + w // 2, y + (w + 1) // 2, dark if w == 0 else edge if w == width - 1 else steel)
        if i % 4 == 1 and i < 18:
            # A tooth, two points out.
            c.put(x + 3, y + 3, edge)
            c.put(x + 2, y + 3, edge)
            c.put(x + 3, y + 4, steel)
    for px in range(1, 9):
        c.put(px, 31 - px, wrap if px % 2 else dark)
        c.put(px, 32 - px, dark if px % 2 else wrap)
    for k in range(-2, 3):
        c.put(9 + k, 23 + k, dark)
    return c


def zarakis_sword():
    """Zaraki's sword, whose name he does not know: long and thin, its edge chipped all over, with a hilt of rags and no guard."""
    c = Canvas(32, 32)
    edge, steel, dark, rag, old = rgb(214, 210, 196), rgb(158, 154, 146), rgb(92, 88, 84), rgb(196, 184, 158), rgb(140, 126, 102)
    chips = {2, 5, 6, 10, 13, 14, 18}
    for i in range(22):
        x, y = 8 + i, 23 - i
        c.put(x, y, dark)
        c.put(x + 1, y, steel)
        if i not in chips and i < 21:
            c.put(x + 1, y + 1, edge)
    for px in range(0, 8):
        c.put(px, 31 - px, rag if px % 3 else old)
        c.put(px + 1, 31 - px, old if px % 3 else rag)
    # The end of a rag hangs loose.
    c.put(3, 30, old)
    c.put(4, 31, old)
    return c


def raikoben():
    """Soi Fon's Jakuhō Raikōben: a missile of gold as long as she is, with a black band, fins, and a guard for her arm."""
    c = Canvas(32, 32)
    light, gold, dark, black, white = rgb(255, 232, 140), rgb(226, 178, 52), rgb(150, 104, 22), rgb(34, 30, 34), rgb(240, 238, 232)
    for i in range(24):
        x, y = 4 + i, 27 - i
        # Thick, and drawn to a point over its last six.
        half = 3 if i < 18 else max(0, 3 - (i - 17) // 2)
        for w in range(-half, half + 1):
            tone = black if i in (5, 6, 15) else white if i >= 18 else light if w <= -half + 1 else dark if w == half else gold
            c.put(x + w, y + w, tone)
            c.put(x + w + 1, y + w, tone)
    for far in range(4, 7):
        # Two fins at its end.
        for i in range(0, 8 - far):
            c.put(4 + i - far, 27 - i - far, dark if far == 6 else gold)
            c.put(4 + i + far, 27 - i + far, dark if far == 6 else gold)
    return c


def minazuki_blood():
    """Unohana's Bankai: a blade of blood, that drips."""
    c = recoloured(zarakis_sword, {rgb(214, 210, 196): rgb(196, 24, 36), rgb(158, 154, 146): rgb(150, 12, 26), rgb(92, 88, 84): rgb(88, 4, 16),
                                   rgb(196, 184, 158): rgb(60, 70, 58), rgb(140, 126, 102): rgb(36, 42, 36)})()
    for x, y, long in ((12, 21, 3), (17, 16, 4), (22, 11, 2), (26, 7, 3)):
        for i in range(long):
            c.put(x, y + i, rgb(150, 12, 26) if i < long - 1 else rgb(196, 24, 36))
    return c


def hakuteiken():
    """Byakuya's last: every petal in one white blade, with a light round it."""
    c = Canvas(32, 32)
    for i in range(23):
        x, y = 8 + i, 23 - i
        c.put(x, y, rgb(222, 228, 255))
        c.put(x + 1, y, rgb(255, 255, 255))
        if i < 22:
            c.put(x + 1, y + 1, rgb(255, 255, 255))
        if i % 3 == 0:
            c.put(x - 1, y - 1, rgb(250, 214, 232))
    line(c, 6, 20, 11, 25, rgb(230, 232, 244))
    for px in range(8):
        c.put(px, 31 - px, rgb(236, 236, 246))
        c.put(px + 1, 31 - px, rgb(196, 200, 220))
    return c


def tengumaru():
    """Love's Tengumaru: a club of dark iron, thicker towards its end, with thorns all over it."""
    c = Canvas(32, 32)
    light, iron, dark, wrap = rgb(150, 146, 138), rgb(98, 94, 90), rgb(56, 52, 50), rgb(150, 116, 64)
    for i in range(22):
        x, y, half = 8 + i, 23 - i, 1 + i // 5
        for w in range(-half, half + 1):
            for px, py in ((x + w, y + w), (x + w + 1, y + w)):
                c.put(px, py, light if w <= -half + 1 else dark if w == half else iron)
        if i % 4 == 2:
            for side in (-1, 1):
                for far in (1, 2):
                    c.put(x + side * (half + far), y + side * (half + far), light if far == 2 else iron)
        if i % 4 == 0 and i > 3:
            c.put(x, y, light)
    for px in range(1, 9):
        c.put(px, 31 - px, wrap if px % 2 else dark)
        c.put(px, 32 - px, dark if px % 2 else wrap)
    return c


def haguro_tonbo():
    """Lisa's Haguro Tonbo: a long pole, and at its end two blades side by side, like a dragonfly's wings folded back."""
    c = Canvas(32, 32)
    pole, shade, edge, steel, tie = rgb(60, 92, 104), rgb(38, 60, 70), rgb(228, 236, 238), rgb(150, 172, 180), rgb(206, 178, 92)
    for i in range(21):
        c.put(1 + i, 30 - i, pole)
        c.put(2 + i, 30 - i, shade)
    for i in range(10):
        c.put(21 + i, 10 - i, edge)
        c.put(22 + i, 10 - i, steel)
    for i in range(7):
        for side, out in ((-1, edge), (1, steel)):
            c.put(20 + i + side * 3, 11 - i + side * 3 - (side > 0), out)
            c.put(20 + i + side * 2, 11 - i + side * 2, steel if side < 0 else edge)
    for k in range(-2, 3):
        c.put(20 + k, 11 + k, tie)
        c.put(21 + k, 11 + k, tie)
    return c


def book_of_the_end():
    """Book of the End: a bookmark grown into a slender blade, a hole at its foot and a ribbon through it."""
    c = Canvas(16, 16)
    pale, shade, ribbon, wrap = rgb(232, 236, 226), rgb(166, 178, 160), rgb(98, 196, 128), rgb(48, 40, 52)
    for i in range(11):
        c.put(4 + i, 11 - i, shade)
        c.put(5 + i, 11 - i, pale)
    for px in range(1, 4):
        c.put(px, 15 - px, wrap)
    c.put(4, 12, ribbon)
    for x, y in ((3, 10), (2, 10), (2, 9), (1, 9), (1, 8)):
        c.put(x, y, ribbon)
    return c


def dragra():
    """Dragra sealed: a wrapped bar to grip, and two straight prongs."""
    c = Canvas(16, 16)
    for i in range(6):
        c.rect(2 + i, 9 - i + 4, 4 + i, 15 - i, GANTEN_HAIR_SHADE if i % 2 else DRAGRA_RED)
    for i in range(7):
        c.put(5 + i, 7 - i, EDGE)
        c.put(6 + i, 7 - i, STEEL)
        c.put(8 + i, 10 - i, EDGE)
        c.put(9 + i, 10 - i, STEEL)
    for i in range(5):
        c.put(4 + i, 6 + i, GIRALDA_GUARD)
    return c


def dragon_plates(c, u, v, w, h, d, every=3):
    """Paints a box as a dragon's hide in this file: plates of bone, one under the other, their edges dark."""
    box(c, u, v, w, h, d, DRAGRA_PLATE)
    paint_where(c, faces(u, v, w, h, d), DRAGRA_PLATE_SHADE, lambda x, y: (y - v) % every == every - 1)
    paint_where(c, faces(u, v, w, h, d)[2:], DRAGRA_RED, lambda x, y: (y - v) % every == 0 and x % 4 == 0)


def gantenbainne_look():
    """Gantenbainne's own parts, on GantenbainneModel's boxes: hair in tight curls, sideburns, the visor with its teeth and
    star, frills, the daggers; and released, the dragons' plates, heads, jaws and horns, and the wall both make shut."""
    c = Canvas(128, 128)
    for u, v, w, h, d in ((0, 0, 12, 7, 12), (0, 20, 9, 2, 9), (0, 32, 12, 4, 8), (50, 0, 1, 5, 2)):
        box(c, u, v, w, h, d, GANTEN_HAIR)
        paint_where(c, faces(u, v, w, h, d), GANTEN_HAIR_SHADE, lambda x, y: (x * 3 + y * 5) % 7 < 2)
    box(c, 58, 0, 10, 4, 1, BONE)
    paint_where(c, faces(58, 0, 10, 4, 1)[2:], BONE_SHADE, lambda x, y: y == 1)
    # Its teeth, four over each eye, hang from its lower edge; its star is in the middle.
    x0, y0, x1, y1 = faces(58, 0, 10, 4, 1)[3]
    paint_where(c, [(x0, y1 - 1, x1, y1)], CLEAR, lambda x, y: x - x0 in (4, 5))
    paint_where(c, [(x0, y1 - 1, x1, y1)], BONE_SHADE, lambda x, y: (x - x0) % 2 == 1 and x - x0 not in (4, 5))
    c.rect(x0 + 4, y0, x0 + 6, y0 + 3, GANTEN_STAR)
    c.rect(x0 + 3, y0 + 1, x0 + 7, y0 + 2, GANTEN_STAR)
    for u, v, w, h, d in ((42, 20, 11, 3, 7), (82, 0, 6, 3, 6)):
        box(c, u, v, w, h, d, ARRANCAR_WHITE)
        paint_where(c, faces(u, v, w, h, d), ARRANCAR_FOLD, lambda x, y: x % 2 == 0)
        base = v + d + h
        paint_where(c, faces(u, v, w, h, d)[2:], CLEAR, lambda x, y: y == base - 1 and x % 3 == 1)
    box(c, 82, 10, 5, 3, 5, DRAGRA_RED)
    paint_where(c, faces(82, 10, 5, 3, 5)[2:], GIRALDA_GUARD, lambda x, y: y == 16)
    box(c, 104, 10, 1, 9, 2, STEEL)
    paint_where(c, faces(104, 10, 1, 9, 2)[2:], EDGE, lambda x, y: x % 2 == 0)
    dragon_plates(c, 0, 46, 9, 6, 9)
    dragon_plates(c, 38, 46, 7, 9, 7)
    dragon_plates(c, 68, 46, 6, 8, 4, 4)
    for x0, y0, x1, y1 in (faces(68, 46, 6, 8, 4)[2], faces(68, 46, 6, 8, 4)[4]):  # an eye on each side of its head
        c.rect(x0 + 1, y0 + 2, x0 + 3, y0 + 4, HOLLOW_BLACK)
        c.put(x0 + 1, y0 + 2, DRAGRA_GLOW)
        c.put(x0 + 2, y0 + 3, DRAGRA_GLOW)
    paint_where(c, [faces(68, 46, 6, 8, 4)[5]], DRAGRA_RED, lambda x, y: True)
    paint_where(c, [faces(68, 46, 6, 8, 4)[5]], WHITE, lambda x, y: x in (84, 85, 92, 93)[::3] or y == 57)
    dragon_plates(c, 90, 46, 5, 7, 2, 4)
    paint_where(c, [faces(90, 46, 5, 7, 2)[3]], DRAGRA_RED, lambda x, y: True)
    paint_where(c, [faces(90, 46, 5, 7, 2)[3]], WHITE, lambda x, y: y == 54 and x % 2 == 0)
    box(c, 106, 46, 1, 5, 1, BONE_SHADE)
    dragon_plates(c, 0, 64, 9, 25, 2, 5)
    return c


def luppi():
    """Luppi's skin, an Arrancar NPC's, fair, with short black hair, wide lavender eyes and three pink stars over the left
    of them."""
    c = recoloured(arrancar_npc, {ARRANCAR_SKIN: LUPPI_SKIN, HOLLOW_BLACK: LUPPI_HAIR})()
    c.rect(9, 10, 15, 11, LUPPI_SKIN)
    c.rect(0, 14, 8, 16, LUPPI_SKIN)
    c.rect(16, 14, 24, 16, LUPPI_SKIN)
    for outer, inner in ((9, 10), (14, 13)):
        c.put(outer, 11, LUPPI_HAIR)
        c.put(inner, 11, LUPPI_HAIR)
        for y in (12, 13):
            c.put(outer, y, WHITE if y == 12 else LUPPI_EYE)
            c.put(inner, y, LUPPI_EYE)
    for x in (12, 13, 14):
        c.put(x, 10, LUPPI_STAR if x != 13 else LUPPI_SKIN)
    c.put(13, 9, LUPPI_STAR)
    c.rect(11, 14, 13, 15, LUPPI_BLUSH)
    return c


def luppi_uniform_layer_1():
    """Luppi's coat: white, high at the neck, short enough to bare his hips, under a black sash; its sleeves cover his hands."""
    c = arrancar_uniform_layer_1()
    c.rect(20, 20, 28, 28, ARRANCAR_WHITE)
    c.rect(20, 20, 28, 21, ARRANCAR_BLACK)
    c.rect(23, 21, 25, 28, ARRANCAR_BLACK)
    c.rect(16, 27, 40, 28, ARRANCAR_BLACK)
    c.rect(16, 28, 40, 32, CLEAR)
    c.rect(40, 20, 56, 32, ARRANCAR_WHITE)
    return c


def luppi_uniform_layer_2():
    """Luppi's trousers, cut away over his right hip, where his number is."""
    c = arrancar_uniform_layer_2()
    c.rect(20, 29, 25, 32, CLEAR)
    return c


def trepadora():
    """Trepadora sealed: an Asauchi's blade, small, over a wrap of pink."""
    return recoloured(asauchi, {WRAP: TREPADORA_UNDER, GUARD: TREPADORA_FOLD})()


def luppi_look():
    """Luppi's own parts, on LuppiModel's boxes: hair and its tufts, the shard of his mask with its teeth, his sleeves; and
    released, the cowl, the plate, a tentacle's three girths, ringed and pink beneath, and its spikes."""
    c = Canvas(128, 128)
    for u, v, w, h, d in ((0, 0, 9, 3, 9), (0, 12, 10, 5, 6), (36, 0, 2, 3, 2)):
        box(c, u, v, w, h, d, LUPPI_HAIR)
        paint_where(c, faces(u, v, w, h, d), LUPPI_HAIR_SHADE, lambda x, y: (x * 2 + y) % 5 == 0)
    box(c, 46, 0, 1, 5, 5, BONE)
    paint_where(c, faces(46, 0, 1, 5, 5)[2:], BONE_SHADE, lambda x, y: y == 8)
    paint_where(c, faces(46, 0, 1, 5, 5)[2:], HOLLOW_BLACK, lambda x, y: y == 9 and x % 2 == 0)
    box(c, 60, 0, 6, 9, 6, ARRANCAR_WHITE)
    paint_where(c, faces(60, 0, 6, 9, 6)[2:], ARRANCAR_FOLD, lambda x, y: x % 3 == 0 and y > 8)
    paint_where(c, faces(60, 0, 6, 9, 6)[2:], ARRANCAR_BLACK, lambda x, y: y == 14)
    for u, v, w, h, d in ((0, 24, 10, 4, 9), (40, 24, 1, 5, 7), (0, 40, 10, 10, 2)):
        box(c, u, v, w, h, d, BONE)
        paint_where(c, faces(u, v, w, h, d), BONE_SHADE, lambda x, y: (x + y) % 5 == 0)
    paint_where(c, faces(0, 24, 10, 4, 9)[2:], HOLLOW_BLACK, lambda x, y: y == 36 and x % 2 == 0)
    for i, girth in enumerate((4, 3, 2)):
        u = 16 * i
        box(c, u, 56, girth, 9, girth, TREPADORA_HIDE)
        paint_where(c, faces(u, 56, girth, 9, girth)[2:], TREPADORA_FOLD, lambda x, y: y % 3 == 0)
        paint_where(c, [faces(u, 56, girth, 9, girth)[5]], TREPADORA_UNDER, lambda x, y: y % 3 != 0)
    box(c, 52, 40, 1, 1, 9, STEEL)
    paint_where(c, faces(52, 40, 1, 1, 9), EDGE, lambda x, y: x % 2 == 0)
    return c


def nel():
    """Little Nel's sheet, on NelFriendModel.nel's boxes: her face with its red line over the nose, green hair about it, the
    skull with its hole of an eye on either side, a crack and a gap in the teeth, and the torn smock with its hood."""
    c = Canvas(64, 64)
    box(c, 0, 0, 7, 6, 6, NEL_SKIN)
    for white, eye in ((7, 8), (12, 11)):
        c.rect(white, 8, white + 1, 10, WHITE)
        c.rect(eye, 8, eye + 1, 10, NEL_EYE)
        c.put(eye, 8, VOID)
    c.rect(6, 10, 13, 11, NEL_LINE)
    c.rect(9, 11, 11, 12, VOID)
    box(c, 0, 12, 8, 8, 7, NEL_HAIR)
    paint_where(c, faces(0, 12, 8, 8, 7), NEL_HAIR_SHADE, lambda x, y: (x * 2 + y) % 5 == 0)
    c.rect(8, 12 + 7 + 2, 14, 27, CLEAR)            # her face, under the fringe
    c.rect(8, 12, 23, 19, CLEAR)
    c.rect(7, 12, 15, 19, NEL_HAIR)                 # the crown; nothing beneath
    paint_where(c, faces(0, 12, 8, 8, 7)[2:3] + faces(0, 12, 8, 8, 7)[4:], CLEAR, lambda x, y: y == 26 and x % 2 == 0)
    box(c, 30, 0, 7, 4, 7, BONE)
    mottle(c, 30, 0, 58, 11, BONE_SHADE, 9)
    for x in (38, 41):
        c.rect(x, 7, x + 2, 9, VOID)
    c.put(40, 9, VOID)
    c.put(40, 10, VOID)
    for x, y in ((42, 0), (42, 1), (41, 2), (42, 3), (43, 4), (42, 5), (43, 6)):
        c.put(x, y, HOLLOW_BLACK)
    box(c, 30, 11, 5, 1, 1, BONE)
    for x in (32, 34):
        c.put(x, 12, VOID)
    box(c, 0, 27, 5, 5, 3, NEL_SKIN)
    box(c, 16, 27, 6, 9, 4, NEL_SMOCK)
    paint_where(c, faces(16, 27, 6, 9, 4)[2:], NEL_SMOCK_SHADE, lambda x, y: (x * 3 + y) % 7 == 0 or y == 31 and x % 3 == 0)
    paint_where(c, faces(16, 27, 6, 9, 4)[2:], CLEAR, lambda x, y: y == 39 and x % 3 != 0 or y == 38 and x % 5 == 1)
    c.rect(20, 27, 32, 31, NEL_SMOCK)
    c.rect(26, 27, 32, 31, CLEAR)
    box(c, 36, 27, 6, 4, 3, NEL_SMOCK_SHADE)
    box(c, 0, 40, 2, 6, 2, NEL_SKIN)
    paint_where(c, faces(0, 40, 2, 6, 2)[2:], NEL_SMOCK, lambda x, y: y < 45 or y == 45 and x % 2)
    c.rect(2, 40, 4, 42, NEL_SMOCK)
    box(c, 8, 40, 2, 5, 2, NEL_SKIN)
    return c


def pesche():
    """Pesche's sheet, on NelFriendModel.pesche's boxes: a beetle's mask with round black eyes, horns and jaws, a long bare
    body, bone on the shoulders and a white loincloth."""
    c = Canvas(64, 64)
    box(c, 0, 0, 7, 8, 7, BONE)
    mottle(c, 0, 0, 28, 15, BONE_SHADE, 11)
    for x in (7, 11):
        c.rect(x, 9, x + 3, 12, VOID)
    c.put(8, 10, WHITE)
    c.put(12, 10, WHITE)
    c.rect(10, 0, 11, 9, BONE_SHADE)
    box(c, 28, 0, 5, 3, 2, BONE)
    paint_where(c, faces(28, 0, 5, 3, 2)[3:4], VOID, lambda x, y: y == 3 and x % 2 == 0)
    box(c, 42, 0, 1, 8, 1, BONE_SHADE)
    box(c, 46, 0, 1, 1, 3, BONE_SHADE)
    box(c, 0, 16, 7, 13, 4, PESCHE_SKIN)
    paint_where(c, faces(0, 16, 7, 13, 4)[3:4], PESCHE_SKIN_SHADE, lambda x, y: x == 7 and y > 24 or y in (24, 27, 30) and 5 < x < 10)
    paint_where(c, faces(0, 16, 7, 13, 4)[3:4], PESCHE_SKIN_SHADE, lambda x, y: y == 23)
    box(c, 22, 16, 8, 3, 5, PESCHE_CLOTH)
    box(c, 48, 16, 5, 8, 1, PESCHE_CLOTH)
    paint_where(c, faces(48, 16, 5, 8, 1)[2:], BONE_SHADE, lambda x, y: x % 3 == 0)
    box(c, 28, 5, 5, 3, 5, BONE)
    paint_where(c, faces(28, 5, 5, 3, 5)[2:], BONE_SHADE, lambda x, y: y == 12)
    box(c, 0, 34, 3, 13, 3, PESCHE_SKIN)
    paint_where(c, faces(0, 34, 3, 13, 3)[2:], PESCHE_CLOTH, lambda x, y: 44 <= y < 47)
    box(c, 12, 34, 3, 14, 3, PESCHE_SKIN)
    paint_where(c, faces(12, 34, 3, 14, 3)[2:], HOLLOW_BLACK, lambda x, y: y >= 48)
    box(c, 56, 28, 1, 18, 1, ULTIMA_LIGHT)
    paint_where(c, faces(56, 28, 1, 18, 1), WHITE, lambda x, y: x % 2 == 0)
    box(c, 48, 28, 2, 4, 2, BONE_SHADE)
    return c


def dondochakka():
    """Dondochakka's sheet, on NelFriendModel.dondochakka's boxes: a great wooden mask of a face with round eyes and two rows
    of teeth, and a yellow suit with black spots all over the barrel of him."""
    c = Canvas(128, 128)
    box(c, 0, 0, 16, 13, 11, DONDO_MASK)
    paint_where(c, faces(0, 0, 16, 13, 11), DONDO_MASK_SHADE, lambda x, y: (x + 3 * (y // 3)) % 7 == 0)
    for x in (13, 21):
        c.rect(x, 13, x + 4, 17, BONE)
        c.rect(x + 1, 14, x + 3, 16, VOID)
    c.rect(18, 15, 20, 18, DONDO_MASK_SHADE)
    c.rect(11, 11, 27, 12, HOLLOW_BLACK)
    box(c, 54, 0, 14, 5, 2, DONDO_MASK_SHADE)
    c.rect(57, 3, 69, 6, BONE)
    paint_where(c, [(57, 3, 69, 6)], VOID, lambda x, y: y == 4 or x % 3 == 0)
    box(c, 54, 7, 2, 8, 3, BONE)
    for u, v, w, h, d in ((0, 24, 16, 16, 12), (56, 24, 14, 11, 2), (0, 52, 5, 13, 5), (20, 52, 5, 8, 5)):
        box(c, u, v, w, h, d, DONDO_SUIT)
        paint_where(c, faces(u, v, w, h, d), DONDO_SPOT, lambda x, y: (x + (y // 5) * 3) % 6 < 2 and y % 5 < 2)
    paint_where(c, faces(0, 52, 5, 13, 5)[2:], DONDO_MASK, lambda x, y: y > 66)
    paint_where(c, faces(20, 52, 5, 8, 5)[2:], HOLLOW_BLACK, lambda x, y: y > 62)
    box(c, 48, 52, 5, 12, 5, DONDO_MASK_SHADE)
    paint_where(c, faces(48, 52, 5, 12, 5), BONE, lambda x, y: x % 3 == 0 and y % 4 == 1)
    box(c, 68, 52, 2, 11, 2, DONDO_MASK)
    return c


def bawabawa():
    """Bawabawa's sheet, on BawabawaModel's boxes: a dusky violet back, a pale belly in rings, and a plate of bone on his face
    with two holes for eyes, and two horns."""
    c = Canvas(256, 128)
    for u, v, w, h, d in ((0, 0, 26, 24, 26), (104, 0, 28, 26, 28), (0, 68, 16, 16, 26)):
        box(c, u, v, w, h, d, EEL)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, EEL_SHADE, 11)
        c.rect(u + d + w, v, u + d + 2 * w, v + d, EEL_BELLY)
        c.rect(u, v + d + h * 2 // 3, u + 2 * (w + d), v + d + h, EEL_BELLY)
        for x in range(u + 3, u + 2 * (w + d), 7):
            c.rect(x, v + d + h * 2 // 3, x + 1, v + d + h, EEL_RING)
        for y in range(v + 3, v + d, 7):
            c.rect(u + d + w, y, u + d + 2 * w, y + 1, EEL_RING)
    box(c, 0, 50, 24, 16, 2, BONE)
    c.rect(2, 66, 26, 68, BONE_SHADE)
    for x in (6, 17):
        c.rect(x, 56, x + 5, 61, BLACK)
        c.rect(x + 2, 58, x + 3, 59, EEL_EYE)
    c.rect(13, 54, 15, 62, BONE_SHADE)
    box(c, 52, 50, 20, 7, 6, EEL_BELLY)
    c.rect(58, 59, 78, 60, EEL_RING)
    for u, v, w, h, d in ((216, 0, 5, 12, 5), (216, 17, 3, 10, 3)):
        box(c, u, v, w, h, d, BONE)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, BONE_SHADE, 5)
    box(c, 84, 68, 2, 20, 16, EEL_SHADE)
    return c


def skull_face(c, u, v, w, h, d):
    """A man's skull on a box's front: two sockets, the nose's hollow and a row of teeth."""
    box(c, u, v, w, h, d, BONE)
    paint_where(c, faces(u, v, w, h, d)[2:], BONE_SHADE, lambda x, y: y == v + d + h - 1)
    x, y = u + d, v + d
    half = w // 2
    gap = 1 if w > 6 else 0
    c.rect(x + 1, y + h // 3 + 1, x + half - gap, y + h // 3 + 1 + max(1, h // 4), SKULL_DARK)
    c.rect(x + half + w % 2 + gap, y + h // 3 + 1, x + w - 1, y + h // 3 + 1 + max(1, h // 4), SKULL_DARK)
    if h > 5:
        c.rect(x + half - 1, y + h - 3, x + half + 1, y + h - 2, BONE_SHADE)
        for tooth in range(x + 1, x + w - 1, 2):
            c.put(tooth, y + h - 1, SKULL_DARK)


def calavera():
    """One of the Exequias' soldiers: a skull, a white jacket with a black sash and collar, hakama and gloves."""
    c = Canvas(64, 64)
    skull_face(c, 0, 0, 8, 8, 8)
    box(c, 16, 16, 8, 12, 4, ARRANCAR_WHITE)
    c.rect(16, 20, 40, 21, ARRANCAR_BLACK)
    c.rect(23, 21, 25, 28, ARRANCAR_BLACK)
    c.rect(16, 28, 40, 30, ARRANCAR_BLACK)
    for u, v in ((40, 16), (32, 48)):
        box(c, u, v, 4, 12, 4, ARRANCAR_WHITE)
        paint_where(c, faces(u, v, 4, 12, 4)[2:], ARRANCAR_BLACK, lambda x, y: y > v + 12)
        paint_where(c, faces(u, v, 4, 12, 4)[1:2], ARRANCAR_BLACK, lambda x, y: True)
    for u, v in ((0, 16), (16, 48)):
        box(c, u, v, 4, 12, 4, ARRANCAR_WHITE)
        paint_where(c, faces(u, v, 4, 12, 4)[2:], ARRANCAR_FOLD, lambda x, y: x % 4 == 1)
        paint_where(c, faces(u, v, 4, 12, 4)[2:], ARRANCAR_BLACK, lambda x, y: y > v + 13)
    return c


def rudbornn():
    """Rudbornn's skin, of which only his hands are seen."""
    return arrancar_npc()


def rudbornn_uniform_layer_1(released=False):
    """Rudbornn's white jacket, a black collar up to his skull and a black cross on his chest."""
    c = arrancar_uniform_layer_1()
    c.rect(16, 20, 40, 22, ARRANCAR_BLACK)
    c.rect(23, 22, 25, 28, ARRANCAR_BLACK)
    c.rect(21, 24, 27, 25, ARRANCAR_BLACK)
    return c


def rudbornn_uniform_layer_2(released=False):
    """Rudbornn's hakama, the same in both forms."""
    return arrancar_uniform_layer_2()


def rudbornn_look():
    """Rudbornn's own parts, on RudbornnModel's boxes: a bull's skull and horns, a cloak, a sword; released, bark and skulls."""
    c = Canvas(128, 96)
    box(c, 0, 0, 9, 9, 9, BONE)
    paint_where(c, faces(0, 0, 9, 9, 9)[2:], BONE_SHADE, lambda x, y: y == 17 or (x * 7 + y * 3) % 23 == 0)
    c.rect(10, 11, 12, 13, SKULL_DARK)
    c.rect(15, 11, 17, 13, SKULL_DARK)
    c.rect(4, 11, 7, 13, SKULL_DARK)
    c.rect(20, 11, 23, 13, SKULL_DARK)
    box(c, 36, 0, 5, 5, 5, BONE)
    c.rect(41, 9, 46, 10, BONE_SHADE)
    paint_where(c, faces(36, 0, 5, 5, 5)[2:4], SKULL_DARK, lambda x, y: y == 9 and x % 2 == 0)
    c.rect(41, 7, 42, 9, SKULL_DARK)
    c.rect(45, 7, 46, 9, SKULL_DARK)
    for u, w, h in ((56, 5, 2), (70, 2, 6)):
        box(c, u, 0, w, h, 2, BONE)
        paint_where(c, faces(u, 0, w, h, 2), BONE_SHADE, lambda x, y: (x + y) % 3 == 0)
    box(c, 0, 18, 10, 20, 1, ARRANCAR_WHITE)
    paint_where(c, faces(0, 18, 10, 20, 1)[2:], ARRANCAR_FOLD, lambda x, y: x % 4 == 2)
    paint_where(c, faces(0, 18, 10, 20, 1)[2:], ARRANCAR_BLACK, lambda x, y: y > 36)
    for u, w, h, d in ((0, 6, 18, 4), (20, 2, 14, 2), (28, 1, 9, 1), (48, 5, 8, 5)):
        box(c, u, 40, w, h, d, ARBOL_BARK)
        paint_where(c, faces(u, 40, w, h, d)[2:], ARBOL_SHADE, lambda x, y: (x * 3 + y // 3) % 5 == 0)
    skull_face(c, 32, 40, 4, 4, 4)
    box(c, 0, 64, 1, 2, 14, STEEL)
    paint_where(c, faces(0, 64, 1, 2, 14)[2:], EDGE, lambda x, y: y == 79)
    box(c, 88, 46, 1, 1, 7, ARRANCAR_BLACK)
    box(c, 104, 46, 2, 3, 1, BONE_SHADE)
    return c


def orihime():
    """Orihime's sheet, on OrihimeModel's boxes: grey eyes, burnt orange hair, blue flower pins, and a long white dress edged
    in black with a seam down its front."""
    c = Canvas(128, 64)
    box(c, 0, 0, 8, 8, 8, ORIHIME_SKIN)
    for white, eye in ((9, 10), (14, 13)):
        c.put(white, 12, WHITE)
        c.put(eye, 12, ORIHIME_EYE)
        c.put(white, 11, ORIHIME_HAIR_SHADE)
        c.put(eye, 11, ORIHIME_HAIR_SHADE)
    c.rect(11, 14, 13, 15, rgb(212, 132, 124))
    tressed(c, 32, 0, 8, 8, 8, ORIHIME_HAIR, ORIHIME_HAIR_SHADE)
    c.rect(48, 0, 56, 8, CLEAR)
    c.rect(41, 11, 47, 16, CLEAR)
    c.rect(43, 10, 44, 11, CLEAR)
    tressed(c, 64, 0, 9, 17, 2, ORIHIME_HAIR, ORIHIME_HAIR_SHADE, 1)
    tressed(c, 88, 0, 2, 9, 2, ORIHIME_HAIR, ORIHIME_HAIR_SHADE, 1)
    box(c, 98, 0, 1, 3, 3, ORIHIME_PIN)
    paint_where(c, faces(98, 0, 1, 3, 3)[2:], ORIHIME_PIN_SHADE, lambda x, y: (x + y) % 2 == 0)
    box(c, 16, 16, 8, 12, 4, ARRANCAR_WHITE)
    c.rect(16, 20, 40, 21, ARRANCAR_BLACK)
    c.rect(24, 21, 25, 32, ARRANCAR_FOLD)
    c.rect(16, 30, 40, 31, ARRANCAR_BLACK)
    box(c, 40, 16, 3, 12, 4, ARRANCAR_WHITE)
    paint_where(c, faces(40, 16, 3, 12, 4)[2:], ORIHIME_SKIN, lambda x, y: y > 28)
    c.rect(47, 16, 50, 20, ORIHIME_SKIN)
    box(c, 56, 20, 4, 4, 5, ARRANCAR_WHITE)
    paint_where(c, faces(56, 20, 4, 4, 5)[2:], ARRANCAR_BLACK, lambda x, y: y == 28)
    box(c, 0, 16, 4, 12, 4, ARRANCAR_WHITE)
    paint_where(c, faces(0, 16, 4, 12, 4)[2:], ARRANCAR_BLACK, lambda x, y: y > 29)
    for u, w, h, d in ((0, 9, 6, 5), (28, 10, 5, 6)):
        box(c, u, 32, w, h, d, ARRANCAR_WHITE)
        paint_where(c, faces(u, 32, w, h, d)[2:], ARRANCAR_FOLD, lambda x, y: x % 4 == 1)
    paint_where(c, faces(28, 32, 10, 5, 6)[2:], ARRANCAR_BLACK, lambda x, y: y == 42)
    return c


def roka():
    """Roka's sheet, on RokaModel's boxes: grey eyes, black hair to the shoulders, half a skull of bone, a ribbed green dress
    closed to her chin, black boots."""
    c = Canvas(128, 64)
    box(c, 0, 0, 8, 8, 8, ROKA_SKIN)
    for white, eye in ((9, 10), (14, 13)):
        c.put(white, 12, WHITE)
        c.put(eye, 12, ROKA_EYE)
        c.put(white, 11, ROKA_HAIR)
        c.put(eye, 11, ROKA_HAIR)
    c.rect(11, 14, 13, 15, rgb(196, 146, 140))
    tressed(c, 32, 0, 8, 8, 8, ROKA_HAIR, ROKA_HAIR_SHADE)
    c.rect(48, 0, 56, 8, CLEAR)
    c.rect(41, 11, 47, 16, CLEAR)
    c.rect(44, 10, 46, 11, CLEAR)
    tressed(c, 64, 0, 9, 7, 2, ROKA_HAIR, ROKA_HAIR_SHADE, 1)
    box(c, 88, 0, 5, 8, 1, BONE)
    paint_where(c, faces(88, 0, 5, 8, 1)[2:], BONE_SHADE, lambda x, y: (x * 3 + y * 5) % 11 == 0)
    front = 89
    c.rect(front + 1, 4, front + 4, 6, HOLLOW_BLACK)      # The socket her right eye looks out of.
    c.put(front + 2, 5, ROKA_EYE)
    for x in range(front, front + 5):                     # Teeth, down to her chin.
        c.put(x, 8, BONE if x % 2 else HOLLOW_BLACK)
    c.put(front + 4, 7, CLEAR)
    c.put(front + 4, 8, CLEAR)
    box(c, 100, 0, 1, 6, 5, BONE)
    paint_where(c, faces(100, 0, 1, 6, 5)[2:], BONE_SHADE, lambda x, y: (x + y) % 5 == 0)
    ribs = lambda x, y: x % 2 == 0
    for u, v, w, h, d in ((16, 16, 8, 12, 4), (64, 12, 5, 2, 5), (0, 32, 9, 9, 5), (40, 16, 3, 12, 4)):
        box(c, u, v, w, h, d, ROKA_DRESS)
        paint_where(c, faces(u, v, w, h, d)[2:], ROKA_RIB, ribs)
    paint_where(c, faces(40, 16, 3, 12, 4)[2:], ROKA_SKIN, lambda x, y: y > 29)
    c.rect(47, 16, 50, 20, ROKA_SKIN)
    paint_where(c, faces(0, 32, 9, 9, 5)[2:], ARRANCAR_BLACK, lambda x, y: y == 45)
    box(c, 0, 16, 4, 12, 4, ARRANCAR_BLACK)
    paint_where(c, faces(0, 16, 4, 12, 4)[2:], ROKA_HAIR_SHADE, lambda x, y: y == 25)
    return c


def nelliel():
    """Nelliel's sheet, on NellielModel's boxes: Nel's face grown up, her line over the nose, long green hair, the ram's skull
    and its ringed horns, a white uniform edged in black; the ibex's brown hide and pale belly, plates, blade and lance."""
    c = Canvas(128, 128)
    box(c, 0, 0, 8, 8, 8, NEL_SKIN)
    for white, eye in ((9, 10), (14, 13)):
        c.put(white, 12, WHITE)
        c.put(eye, 12, NEL_EYE)
        c.put(white, 11, NEL_HAIR_SHADE)
        c.put(eye, 11, NEL_HAIR_SHADE)
    c.rect(8, 13, 16, 14, NEL_LINE)
    c.rect(11, 15, 13, 16, rgb(206, 128, 122))
    box(c, 32, 0, 8, 8, 8, NEL_HAIR)
    paint_where(c, faces(32, 0, 8, 8, 8), NEL_HAIR_SHADE, lambda x, y: (x * 2 + y) % 6 == 0)
    c.rect(48, 0, 56, 8, CLEAR)
    c.rect(41, 11, 47, 16, CLEAR)
    c.rect(43, 10, 45, 11, CLEAR)
    c.rect(40, 14, 48, 16, CLEAR)
    box(c, 16, 16, 8, 12, 4, ARRANCAR_WHITE)
    for x, y in ((21, 20), (22, 21), (23, 22), (23, 23), (26, 20), (25, 21), (24, 22), (24, 23)):
        c.put(x, y, ARRANCAR_BLACK)
    c.rect(22, 20, 26, 21, NEL_SKIN)
    c.rect(23, 21, 25, 22, NEL_SKIN)
    c.rect(16, 30, 40, 32, ARRANCAR_BLACK)
    box(c, 40, 32, 7, 4, 2, ARRANCAR_WHITE)
    c.rect(45, 34, 46, 38, ARRANCAR_BLACK)
    box(c, 40, 16, 3, 12, 4, ARRANCAR_WHITE)
    paint_where(c, faces(40, 16, 3, 12, 4)[2:], ARRANCAR_BLACK, lambda x, y: y == 28)
    paint_where(c, faces(40, 16, 3, 12, 4)[2:], NEL_SKIN, lambda x, y: y > 28)
    c.rect(47, 16, 50, 20, NEL_SKIN)
    box(c, 0, 16, 4, 12, 4, ARRANCAR_WHITE)
    paint_where(c, faces(0, 16, 4, 12, 4)[2:], ARRANCAR_FOLD, lambda x, y: x % 4 == 1 and y < 29)
    paint_where(c, faces(0, 16, 4, 12, 4)[2:], ARRANCAR_BLACK, lambda x, y: y > 29)
    box(c, 0, 48, 9, 7, 5, ARRANCAR_WHITE)
    paint_where(c, faces(0, 48, 9, 7, 5)[2:], ARRANCAR_FOLD, lambda x, y: x % 4 == 0)
    paint_where(c, faces(0, 48, 9, 7, 5)[2:], ARRANCAR_BLACK, lambda x, y: y == 59 or y == 53)
    c.rect(14, 48, 23, 53, CLEAR)
    for u, v, w, h, d in ((0, 34, 9, 9, 2), (22, 34, 8, 6, 1)):
        box(c, u, v, w, h, d, NEL_HAIR)
        paint_where(c, faces(u, v, w, h, d), NEL_HAIR_SHADE, lambda x, y: (x + y // 3) % 3 == 0)
    paint_where(c, faces(22, 34, 8, 6, 1)[2:], CLEAR, lambda x, y: y == 40 and x % 2 == 0)
    box(c, 64, 0, 6, 3, 6, BONE)
    for x in (71, 74):
        c.put(x, 7, VOID)
    box(c, 88, 0, 4, 2, 2, BONE)
    paint_where(c, faces(88, 0, 4, 2, 2)[2:], VOID, lambda x, y: y == 3 and x % 2 == 0)
    for u, v, w, h, d in ((64, 9, 2, 2, 6), (80, 9, 2, 6, 2), (88, 9, 1, 1, 4)):
        box(c, u, v, w, h, d, BONE)
        paint_where(c, faces(u, v, w, h, d), BONE_SHADE, lambda x, y: (x + y) % 2 == 0)
    box(c, 64, 18, 5, 4, 6, BONE)
    paint_where(c, faces(64, 18, 5, 4, 6)[2:], BONE_SHADE, lambda x, y: y == 27 or x % 5 == 0)
    box(c, 120, 0, 1, 16, 1, STEEL)
    paint_where(c, faces(120, 0, 1, 16, 1), EDGE, lambda x, y: x % 2 == 0)
    box(c, 112, 0, 2, 1, 2, STAR_GOLD)
    box(c, 112, 4, 1, 5, 1, NEL_SMOCK)
    box(c, 120, 20, 1, 28, 1, BONE_SHADE)
    for u, v, w, h, d in ((100, 20, 4, 7, 4), (100, 31, 2, 7, 2)):
        box(c, u, v, w, h, d, BONE)
        paint_where(c, faces(u, v, w, h, d)[2:], BONE_SHADE, lambda x, y: (x + y) % 3 == 0)
    box(c, 0, 64, 9, 9, 19, IBEX_HIDE)
    paint_where(c, faces(0, 64, 9, 9, 19), IBEX_SHADE, lambda x, y: (x * 5 + y * 3) % 11 == 0)
    c.rect(28, 64, 37, 83, BONE)
    paint_where(c, faces(0, 64, 9, 9, 19)[2:], BONE, lambda x, y: y > 90)
    box(c, 56, 64, 3, 9, 4, IBEX_HIDE)
    paint_where(c, faces(56, 64, 3, 9, 4), IBEX_SHADE, lambda x, y: (x + y * 2) % 7 == 0)
    box(c, 70, 64, 2, 6, 2, IBEX_SHADE)
    paint_where(c, faces(70, 64, 2, 6, 2)[2:], HOLLOW_BLACK, lambda x, y: y > 69)
    box(c, 78, 64, 2, 2, 5, IBEX_SHADE)
    return c


def lilynette():
    """Lilynette's sheet, on LilynetteRenderer's boxes: a humanoid's, in a white jacket, trousers and boots edged in black,
    one eye showing; her hair about it; and below, the cap of her mask, the plate over her other eye, a horn and a stump."""
    c = recoloured(arrancar_npc, {HOLLOW_BLACK: LILYNETTE_HAIR, VOID: ARRANCAR_SKIN})()
    c.rect(9, 12, 10, 13, WHITE)
    c.rect(10, 12, 11, 14, LILYNETTE_EYE)
    c.rect(9, 11, 11, 12, LILYNETTE_HAIR_SHADE)
    c.rect(11, 14, 13, 15, ZOMMARI_SKIN_SHADE)
    box(c, 16, 16, 8, 12, 4, ARRANCAR_WHITE)
    box(c, 40, 16, 4, 12, 4, ARRANCAR_WHITE)
    box(c, 0, 16, 4, 12, 4, ARRANCAR_WHITE)
    for x0, y0, x1, y1, colour in (
            (16, 20, 40, 21, ARRANCAR_BLACK), (24, 21, 25, 32, ARRANCAR_BLACK), (16, 27, 40, 29, ARRANCAR_BLACK),
            (18, 21, 19, 27, ARRANCAR_FOLD), (34, 21, 35, 27, ARRANCAR_FOLD),
            (40, 28, 56, 29, ARRANCAR_BLACK), (40, 29, 56, 32, ARRANCAR_SKIN), (48, 16, 52, 20, ARRANCAR_SKIN),
            (42, 21, 43, 28, ARRANCAR_FOLD), (2, 20, 3, 26, ARRANCAR_FOLD), (13, 20, 14, 26, ARRANCAR_FOLD),
            (0, 26, 16, 27, ARRANCAR_BLACK), (0, 31, 16, 32, ARRANCAR_BLACK), (8, 16, 12, 20, ARRANCAR_BLACK)):
        c.rect(x0, y0, x1, y1, colour)
    box(c, 32, 0, 8, 8, 8, LILYNETTE_HAIR)
    c.rect(48, 0, 56, 8, CLEAR)
    c.rect(40, 11, 48, 16, CLEAR)
    paint_where(c, faces(32, 0, 8, 8, 8)[2:], LILYNETTE_HAIR_SHADE, lambda x, y: x % 4 == 1 and c.get(x, y)[3])
    paint_where(c, [(32, 14, 64, 16)], CLEAR, lambda x, y: (x * 5 + y) % 7 < 2)
    paint_where(c, [(40, 10, 48, 11)], CLEAR, lambda x, y: x % 3 == 0)
    for u, v, w, h, d in ((0, 32, 10, 4, 10), (40, 32, 5, 5, 1), (0, 48, 3, 4, 3), (12, 48, 2, 4, 2), (20, 48, 3, 2, 3)):
        box(c, u, v, w, h, d, BONE)
        paint_where(c, faces(u, v, w, h, d)[2:], BONE_SHADE, lambda x, y: y == v + d + h - 1)
    paint_where(c, [(23, 48, 26, 51)], CRACK, lambda x, y: (x, y) != (24, 49))
    return c


def caja_negacion_icon():
    """The Caja Negación: a small slate cube in three-quarter view, its edges seamed in Negación's pale gold."""
    c = Canvas(16, 16)
    c.rect(3, 6, 10, 14, CAJA_FACE)     # the front face
    c.rect(10, 4, 13, 12, CAJA_SIDE)    # the right side
    c.rect(5, 3, 12, 6, CAJA_TOP)       # the top, short of the side's corner below the seam
    for x0, y0, x1, y1 in [(3, 6, 10, 6), (3, 13, 10, 13), (3, 6, 3, 13), (10, 6, 10, 13),
                           (5, 3, 13, 3), (13, 3, 13, 11), (3, 6, 5, 3), (10, 6, 13, 3), (10, 13, 13, 11)]:
        line(c, x0, y0, x1, y1, CAJA_SEAM)
    return c


def mask_fragment_icon():
    """A jagged shard of bone with a crack across it. The shade falls on its lower right: the
    right-most pixel of each row, and the bottom-most of each column."""
    c = Canvas(16, 16)
    rows = [(3, 7, 10), (4, 6, 11), (5, 5, 12), (6, 5, 13), (7, 4, 13), (8, 4, 12), (9, 5, 12), (10, 5, 11),
            (11, 6, 10), (12, 7, 9)]
    for y, x0, x1 in rows:
        c.rect(x0, y, x1, y + 1, MASK_BONE)
    # Found on the plain shard first, so shading one edge never moves another.
    shaded = {(x1 - 1, y) for y, x0, x1 in rows}
    for x in range(c.width):
        bone = [y for y in range(c.height) if c.get(x, y) == MASK_BONE]
        if bone:
            shaded.add((x, max(bone)))
    for x, y in shaded:
        c.put(x, y, MASK_SHADE)
    line(c, 7, 4, 9, 8, MASK_LINE)
    line(c, 9, 8, 8, 11, MASK_LINE)
    return c


def hollow_bait_icon():
    """A round wafer, pale with a darker rim, a dark red heart and a few red specks."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            d2 = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if d2 <= 1.5:
                c.put(x, y, BAIT_CORE)
            elif d2 <= 5:
                c.put(x, y, BAIT_RED)
            elif d2 <= 20:
                c.put(x, y, BAIT_WHITE)
            elif d2 <= 30:
                c.put(x, y, BAIT_EDGE)
    for x, y in [(5, 6), (10, 9), (6, 10)]:
        c.put(x, y, BAIT_RED)
    return c


def war_declaration_icon():
    """A folded white letter, ruled in grey, with the Wandenreich's blue five-pointed star for a seal."""
    c = Canvas(16, 16)
    c.rect(2, 3, 14, 13, BAIT_EDGE)
    c.rect(3, 4, 13, 12, BAIT_WHITE)
    for i in range(5):
        c.put(3 + i, 4 + i, BAIT_EDGE)
        c.put(12 - i, 4 + i, BAIT_EDGE)
    for x, y in [(8, 6), (7, 6), (5, 8), (6, 8), (7, 8), (8, 8), (9, 8), (10, 8), (7, 7), (8, 7), (6, 9), (7, 9), (8, 9),
                 (9, 9), (6, 10), (9, 10), (5, 11), (10, 11)]:
        c.put(x, y, REISHI)
    return c


def heilig_pfeil():
    """The arrow of reishi, laid out where vanilla's ArrowRenderer samples: the shaft from x 0..16 and
    y 0..5, the end cap from x 0..5 and y 5..10. It is a spindle, the same from either end, so it
    cannot be drawn the wrong way round; the renderer makes it glow."""
    c = Canvas(32, 32)
    c.rect(0, 2, 16, 3, REISHI_CORE)
    c.rect(2, 1, 14, 2, REISHI)
    c.rect(2, 3, 14, 4, REISHI)
    c.rect(5, 0, 11, 1, REISHI_EDGE)
    c.rect(5, 4, 11, 5, REISHI_EDGE)
    c.rect(2, 5, 3, 10, REISHI_CORE)  # the cap, a small bright cross
    c.rect(0, 7, 5, 8, REISHI_CORE)
    c.put(2, 7, REISHI_CORE)
    return c


def vein(c, points):
    """A vein along straight segments between the points, fading at its last one."""
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        line(c, x0, y0, x1, y1, VEIN)
    c.put(*points[-1], VEIN_DIM)


def blut_vene():
    """Blut Vene's veins, in the player skin layout and drawn over the player's model. Only the base
    layer's arm and body faces get veins, in columns inside both the wide and the slim arms; the
    rest, the outer layer's included, stays clear."""
    c = Canvas(64, 64)
    vein(c, [(45, 20), (46, 23), (45, 26), (46, 29), (45, 31)])  # right arm, front
    vein(c, [(42, 21), (41, 25), (42, 28), (42, 31)])            # right arm, outer side
    vein(c, [(38, 52), (37, 55), (38, 58), (37, 61), (38, 63)])  # left arm, front
    vein(c, [(41, 53), (42, 57), (41, 60), (42, 63)])            # left arm, outer side
    vein(c, [(23, 20), (22, 23), (21, 26)])                      # body, front
    vein(c, [(24, 20), (25, 23), (26, 26), (27, 29)])
    return c


def shunko(frame):
    """A drawing function for one of Shunkō's four frames: bolts of lightning in the player skin layout, down the back and
    round every side of both arms, with a ring of sparks about the shoulders. All else is clear."""
    def draw():
        c = Canvas(64, 64)

        def bolt(left, top, wide, high, seed):
            """A bolt down this part, that goes a pixel to one side or the other as it falls."""
            x = (seed * 5 + frame * 3) % wide
            for y in range(high):
                beside = x + (1 if (seed + y + frame) % 2 else -1)
                if 0 <= beside < wide:
                    c.put(left + beside, top + y, SHUNKO_GLOW)
                c.put(left + x, top + y, REISHI_CORE)
                x = min(wide - 1, max(0, x + ((seed + frame) * 7 + y * y * 3 + y * seed) % 3 - 1))

        for seed, left in enumerate((32, 36)):      # the back
            bolt(left, 20, 4, 12, seed)
        for seed, left in enumerate((20, 24)):      # the chest, only just
            bolt(left, 20, 4, 4, seed + 2)
        for seed in range(4):                       # the arms: the right's four sides, then the left's
            bolt(40 + 4 * seed, 20, 4, 12, seed + 4)
            bolt(32 + 4 * seed, 52, 4, 12, seed + 8)
        for left, top, wide in ((16, 20, 24), (40, 20, 16), (32, 52, 16), (20, 17, 8), (44, 17, 4), (36, 49, 4)):
            for x in range(wide):                   # the shoulders
                if (x * 3 + frame * 5) % 7 < 3:
                    c.put(left + x, top + (x + frame) % 2, REISHI_CORE if (x + frame) % 3 else SHUNKO_GLOW)
        return c
    draw.__name__ = "shunko_%d" % frame
    return draw


def sanrei_glove_icon():
    """The Sanrei Glove: a white glove with a blue cuff and a small silver cross on its back."""
    c = Canvas(16, 16)
    c.rect(4, 6, 12, 13, QUINCY_WHITE)  # the palm
    for x in (4, 6, 8, 10):             # the fingers
        c.rect(x, 2, x + 1, 6, QUINCY_WHITE)
    c.rect(2, 8, 4, 11, QUINCY_WHITE)   # the thumb
    c.rect(4, 13, 12, 16, GLOVE_CUFF)   # the cuff
    for x in (5, 7, 9, 11):             # folds between the fingers, and where the thumb meets the palm
        c.put(x, 6, QUINCY_FOLD)
    c.rect(4, 8, 5, 11, QUINCY_FOLD)
    c.rect(7, 8, 9, 12, SILVER)         # the cross
    c.rect(6, 9, 10, 11, SILVER)
    return c


def seele_schneider_icon():
    """The Seele Schneider as everyone sees it: a silver hilt and a short guard, slanted like a sword,
    with no blade."""
    c = Canvas(16, 16)
    line(c, 2, 13, 6, 9, SILVER)
    line(c, 2, 14, 6, 10, SILVER_SHADE)
    c.put(5, 8, GUARD)
    c.put(7, 10, GUARD)
    c.put(1, 14, SILVER_SHADE)          # the pommel
    return c


def seele_schneider_formed_icon():
    """The Seele Schneider with its blade of reishi formed, which only those who see spirits see."""
    c = seele_schneider_icon()
    line(c, 7, 8, 14, 1, REISHI_EDGE)
    line(c, 7, 7, 14, 0, REISHI_CORE)   # the upper-left side of the blade
    c.put(15, 0, REISHI_CORE)           # the tip
    return c


def ginto_tube(inside):
    """A Gintō tube upright: silver walls and caps around what it holds."""
    c = Canvas(16, 16)
    c.rect(6, 2, 7, 14, SILVER)
    c.rect(9, 2, 10, 14, SILVER)
    c.rect(7, 2, 9, 14, inside)
    c.rect(6, 1, 10, 2, SILVER_SHADE)
    c.rect(6, 14, 10, 15, SILVER_SHADE)
    return c


def empty_ginto_icon():
    return ginto_tube(SILVER_SHADE)


def ginto_icon():
    """A filled Gintō: reishi to the top, with a bright streak down the glass."""
    c = ginto_tube(REISHI)
    c.rect(7, 2, 9, 3, REISHI_EDGE)     # the meniscus
    c.rect(7, 3, 8, 7, REISHI_CORE)
    return c


def quincy_zeichen_icon():
    """The restored Cross at rest: a silver ring round a five-point star of reishi, on a stub of chain."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 8, y - 8)
            if 6.0 <= r < 7.0:
                c.put(x, y, SILVER)
            elif 5.0 <= r < 6.0:
                c.put(x, y, SILVER_SHADE)
    # Every second vertex of a pentagon in turn, so the lines cross into a star. Rounds half up.
    star = [(math.floor(8 + 5 * math.cos(math.radians(-90 + 144 * k)) + 0.5),
             math.floor(8 + 5 * math.sin(math.radians(-90 + 144 * k)) + 0.5)) for k in range(5)]
    for (x0, y0), (x1, y1) in zip(star, star[1:] + star[:1]):
        line(c, x0, y0, x1, y1, REISHI_EDGE)
    c.put(8, 8, REISHI_CORE)
    c.rect(8, 0, 9, 2, SILVER_SHADE)    # the chain
    return c


def letzt_bogen(stage):
    """A drawing function for Letzt Stil's bow at a stage of the draw: the Heilig Bogen in pale gold."""
    return recoloured(heilig_bogen(stage), {REISHI: LETZT, REISHI_EDGE: LETZT_EDGE, REISHI_CORE: LETZT_CORE},
                      "letzt_bogen_%d" % stage)


def ginrei_kojaku(stage):
    """A drawing function for Ginrei Kojaku at a stage of the draw: the Heilig Bogen in silver-blue,
    with a silver pentacle in the corner the bow curves round."""
    base = recoloured(heilig_bogen(stage), {REISHI: GINREI, REISHI_EDGE: GINREI_EDGE})

    def draw():
        c = base()
        for x, y in [(1, 13), (2, 12), (3, 13), (2, 14)]:
            c.put(x, y, SILVER)
        c.put(2, 13, REISHI_CORE)
        return c
    draw.__name__ = "ginrei_kojaku_%d" % stage
    return draw


def gritz_cross(c, ox, oy, size):
    """Gritz's cross with its top left corner at (ox, oy), drawn as on the 18-pixel effect icon and
    scaled to size: reishi in a 1-pixel outline, brightest where the arms meet."""
    def scaled(x0, y0, x1, y1):
        return [math.floor(v * size / 18 + 0.5) for v in (x0, y0, x1, y1)]
    cross = set()
    for x0, y0, x1, y1 in (scaled(8, 2, 10, 16), scaled(3, 6, 15, 8)):
        cross.update((x, y) for y in range(y0, y1) for x in range(x0, x1))
    for y in range(size):
        for x in range(size):
            if (x, y) in cross:
                c.put(ox + x, oy + y, REISHI)
            elif any((x + dx, y + dy) in cross for dx in (-1, 0, 1) for dy in (-1, 0, 1)):
                c.put(ox + x, oy + y, REISHI_EDGE)
    x0, y0, x1, y1 = scaled(8, 6, 10, 8)
    c.rect(ox + x0, oy + y0, ox + x1, oy + y1, REISHI_CORE)


def gritz_icon():
    """The Gritz effect's icon."""
    c = Canvas(18, 18)
    gritz_cross(c, 0, 0, 18)
    return c


def senescencia_icon():
    """The icon of Baraggan's years: an hourglass of bone, its sand run down."""
    c = Canvas(18, 18)
    for y in range(3, 15):
        half = max(1, abs(2 * y - 17) // 2)
        c.rect(8 - half, y, 10 + half, y + 1, BONE_SHADE)
        c.rect(9 - half, y, 9 + half, y + 1, BARAGGAN_FUR_TIP if y < 7 else BONE)
    c.rect(2, 2, 16, 3, BONE)
    c.rect(2, 15, 16, 16, BONE)
    return c


def rime_icon():
    """The icon of Hyōrinmaru's rime: a flake of six arms, each forked."""
    c = Canvas(18, 18)
    for x0, y0, x1, y1 in [(2, 5, 14, 12), (2, 12, 14, 5), (4, 3, 4, 6), (12, 3, 12, 6), (4, 11, 4, 14), (12, 11, 12, 14)]:
        line(c, x0, y0, x1, y1, HYORIN_WRAP)
    for x0, y0, x1, y1 in [(8, 1, 8, 16), (6, 2, 8, 4), (10, 2, 8, 4), (6, 15, 8, 13), (10, 15, 8, 13)]:
        line(c, x0, y0, x1, y1, ICE)
    return c


def weight_icon():
    """The icon of Wabisuke's weight: a block of slate with a ring to lift it by."""
    c = Canvas(18, 18)
    c.rect(6, 1, 12, 7, SHADE)
    c.rect(8, 3, 10, 7, CLEAR)
    c.rect(3, 6, 15, 17, SHADE)
    c.rect(3, 6, 5, 17, STEEL)
    return c


def numb_legs_icon():
    """The icon of legs that Ashisogi Jizō has cut: a leg and its foot, gold, a violet line across the knee."""
    c = Canvas(18, 18)
    c.rect(6, 1, 11, 14, JIZO_GOLD)
    c.rect(10, 1, 11, 14, JIZO_GOLD_DARK)
    c.rect(6, 13, 15, 17, JIZO_GOLD)
    c.rect(6, 16, 15, 17, JIZO_GOLD_DARK)
    line(c, 3, 9, 13, 5, JIZO_POISON)
    line(c, 3, 10, 13, 6, JIZO_POISON)
    return c


def numb_arms_icon():
    """The same of arms: a hand held up, its fingers apart, a violet line across the wrist."""
    c = Canvas(18, 18)
    c.rect(6, 7, 13, 17, JIZO_GOLD)
    c.rect(12, 7, 13, 17, JIZO_GOLD_DARK)
    for x, top in ((6, 2), (8, 1), (10, 1), (12, 3)):
        c.rect(x, top, x + 1, 8, JIZO_GOLD)
    line(c, 3, 8, 5, 10, JIZO_GOLD)
    line(c, 3, 15, 15, 11, JIZO_POISON)
    line(c, 3, 16, 15, 12, JIZO_POISON)
    return c


def liquid_puddle():
    """A soul turned to liquid by Ashisogi Jizō, from above: a violet puddle, lit at its rim, with Mayuri's gold eyes in it."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            dx, dy = x - 15.5, y - 15.5
            angle = math.atan2(dy, dx)
            edge = 13.2 + 1.5 * math.sin(3 * angle + 0.6) + 0.9 * math.sin(7 * angle)
            far = math.hypot(dx, dy)
            if far <= edge:
                rim = far > edge - 2
                c.put(x, y, JIZO_POISON_DARK if rim else JIZO_POISON if (x * 5 + y * 3) % 11 else JIZO_POISON_LIGHT)
    line(c, 7, 11, 10, 7, JIZO_POISON_LIGHT)
    for x in (11, 18):
        c.rect(x, 9, x + 2, 12, JIZO_GOLD)
        c.rect(x + 1, 10, x + 1, 11, (0x18, 0x10, 0x1C))
    return c


def liquid_icon():
    """The icon of that: a drop over a puddle, both violet."""
    c = Canvas(18, 18)
    c.rect(8, 2, 9, 4, JIZO_POISON)
    c.rect(7, 5, 10, 9, JIZO_POISON)
    c.rect(7, 6, 7, 8, JIZO_POISON_LIGHT)
    c.rect(4, 13, 13, 15, JIZO_POISON)
    c.rect(2, 14, 15, 14, JIZO_POISON)
    c.rect(4, 15, 13, 15, JIZO_POISON_DARK)
    return c


def saketsu_icon():
    """The icon of a Saketsu pierced by Senka: two links of the soul's chain, a white thrust through each."""
    c = Canvas(18, 18)
    for x, y in [(2, 2), (8, 8)]:
        c.rect(x, y, x + 8, y + 8, SHADE)
        c.rect(x + 1, y + 1, x + 7, y + 7, STEEL)
        c.rect(x + 3, y + 3, x + 5, y + 5, CLEAR)
    line(c, 9, 1, 1, 9, REISHI_CORE)
    line(c, 16, 8, 8, 16, REISHI_CORE)
    return c


def sanrei_glove_layer():
    """The glove on the player's hand (SanreiGloveModel, one 4x6x4 box): white, with a blue cuff along
    the top row at the wrist, a line of knuckles low on the front, and a silver cross on the back."""
    c = Canvas(32, 16)
    box(c, 0, 0, 4, 6, 4, QUINCY_WHITE)
    c.rect(0, 4, 16, 5, GLOVE_CUFF)
    c.rect(4, 9, 8, 10, QUINCY_FOLD)
    c.rect(13, 5, 15, 9, SILVER)
    c.rect(12, 6, 16, 7, SILVER)
    return c


def letzt_stil():
    """Letzt Stil's glow, in the player skin layout and drawn lit over the player's model: thin upright
    lines of pale gold, brighter every fourth row, over the front and back of the body and the fronts
    of both arms. Every second column, so the slim arms get the same lines; the rest, the outer layer
    included, stays clear."""
    c = Canvas(64, 64)
    for x0, y0, x1, y1 in [(20, 20, 28, 32), (32, 20, 40, 32), (44, 20, 48, 32), (36, 52, 40, 64)]:
        for y in range(y0, y1):
            for x in range(x0, x1, 2):
                c.put(x, y, LETZT_CORE if (y - y0) % 4 == 0 else LETZT)
    return c


def letzt_pfeil():
    """Letzt Stil's great arrow, in heilig_pfeil's layout: a shaft of pale gold, brightest along its
    middle, and a small diamond for the end cap. The same from either end, like the Heilig Pfeil."""
    c = Canvas(32, 32)
    for y, colour in enumerate([LETZT_EDGE, LETZT, LETZT_CORE, LETZT, LETZT_EDGE]):
        c.rect(0, y, 16, y + 1, colour)
    for dy in range(-2, 3):
        for dx in range(-2, 3):
            if abs(dx) + abs(dy) <= 2:
                c.put(2 + dx, 7 + dy, LETZT)
    c.put(2, 7, LETZT_CORE)
    return c


def seele_schneider_entity():
    """The Seele Schneider fired or stuck, in heilig_pfeil's layout. ArrowRenderer draws the right end
    of the shaft (x 16) forward, so the blade is on the right, leading in flight and buried when
    stuck; then the guard and the hilt. The end cap, at the back, is the pommel."""
    c = Canvas(32, 32)
    for y, (hilt, blade) in enumerate([(SILVER_SHADE, REISHI_EDGE), (SILVER, REISHI), (SILVER, REISHI_CORE),
                                       (SILVER, REISHI), (SILVER_SHADE, REISHI_EDGE)]):
        c.rect(0, y, 5, y + 1, hilt)
        c.rect(6, y, 16, y + 1, blade)
    c.rect(5, 0, 6, 5, GUARD)
    for dy in range(-2, 3):
        for dx in range(-2, 3):
            distance = dx * dx + dy * dy
            if distance <= 5:  # a round 5x5 disc, its outer ring shaded
                c.put(2 + dx, 7 + dy, SILVER_SHADE if distance >= 4 else SILVER)
    return c


def halo_ring(c, left, top, gaps=()):
    """A ring of light on a 12x12 face of the halo, with these spans of angle (degrees, clockwise from
    the right as drawn) left clear."""
    cx, cy = left + 6, top + 6
    for y in range(top, top + 12):
        for x in range(left, left + 12):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            angle = math.degrees(math.atan2(dy, dx)) % 360
            if 4.5 <= math.hypot(dx, dy) < 6.0 and not any(start <= angle < end for start, end in gaps):
                c.put(x, y, HALO)


def vollstandig():
    """Vollständig's wings and halo (VollstandigModel). Each wing is one flat 16x24 box, front face
    (0,0)-(16,24) and back face (16,0)-(32,24). On both faces, and on both wings (the left one is
    mirrored), the root by the shoulder is at the side where the faces meet, so five feather spines
    fan down and out from there and the far edge is drawn in full. The halo is a flat 12x12 box, its
    two faces drawn the same way up, so the gaps of the broken halo line up above and below."""
    c = Canvas(64, 64)
    c.rect(0, 0, 32, 24, WING)
    for k in range(5):
        line(c, 14, 1, 12 - 3 * k, 23, WING_EDGE)  # front face
        line(c, 17, 1, 19 + 3 * k, 23, WING_EDGE)  # back face, its mirror image
    c.rect(0, 0, 1, 24, WING_EDGE)
    c.rect(31, 0, 32, 24, WING_EDGE)
    for left in (12, 24):
        halo_ring(c, left, 32)
        halo_ring(c, left, 48, gaps=((20, 60), (200, 230)))
    return c


SEGUNDA_RIBS = (((0, 0, 0, 23), (0, 0, 8, 21), (15, 9, 15, 17)),
                ((19, 0, 0, 13), (19, 0, 6, 20), (19, 0, 13, 23), (19, 0, 19, 23)))


def segunda():
    """An Arrancar player's second release (SegundaModel), black: a wing's two pieces, a horn's three and a piece of the
    tail."""
    c = Canvas(64, 32)
    bat_wing(c, 0, 0, 16, lambda x: x * 9 // 15, SEGUNDA_RIBS[0])
    bat_wing(c, 16, 0, 20, lambda x: (19 - x) * 13 // 19, SEGUNDA_RIBS[1])
    for u, w in ((40, 3), (52, 2), (60, 1)):
        box(c, u, 0, w, 5, w, HOLLOW_BLACK)
        mottle(c, u, 0, u + 4 * w, w + 5, HOLLOW_SHADE, 5, seed=u)
    box(c, 40, 10, 2, 9, 2, HOLLOW_BLACK)
    c.rect(40, 14, 48, 15, HOLLOW_SHADE)
    c.rect(40, 18, 48, 19, HOLLOW_SHADE)
    return c


def segunda_glow():
    """What burns on it in the blade's colour, so drawn white: the wings' ribs and the points they end in, the horns' last
    piece and a ring at their feet, and a ring round the tail."""
    c = Canvas(64, 32)
    whole = segunda()
    for u, ribs in zip((0, 16), SEGUNDA_RIBS):
        for x0, y0, x1, y1 in ribs:
            line(c, u + x0, y0, u + x1, y1, (255, 255, 255, 150))
            c.rect(u + x1, y1 - 1, u + x1 + 1, y1 + 1, WHITE)
    # Nothing burns where the wing itself is cut away.
    paint_where(c, [(0, 0, 36, 24)], CLEAR, lambda x, y: whole.get(x, y)[3] == 0)
    box(c, 60, 0, 1, 5, 1, (255, 255, 255, 220))
    c.rect(40, 7, 52, 8, (255, 255, 255, 150))
    c.rect(40, 20, 48, 21, WHITE)
    return c


HOLLOW_FUR, HOLLOW_FUR_SHADE = rgb(168, 28, 38), rgb(112, 14, 26)


def fringe(c, x0, x1, y0, y1, deep=3):
    """Cuts the last rows of a strip into points."""
    paint_where(c, [(x0, y0, x1, y1)], CLEAR, lambda x, y: y1 - y <= (0, 1, 2, 1, 3, 2, 0, 2, 1)[(x * 5) % 9] * deep // 3)


def full_hollow():
    """A Visored's Hollow whole (FullHollowModel), all but its hair: the chalk-white head, bare chest and hands, the horns,
    pale at the root and black to the tip, and the red fur."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, INNER_SKIN)
    c.rect(9, 11, 12, 14, VOID)                # the eyes, where no mask covers them
    c.rect(12 + 1, 11, 15, 14, VOID)
    c.put(11, 12, HOLLOW_IRIS)
    c.put(13, 12, HOLLOW_IRIS)
    for u, w, long, colour in ((32, 3, 4, BONE), (44, 2, 5, BONE), (52, 2, 5, HOLLOW_BLACK), (60, 1, 4, HOLLOW_BLACK)):
        box(c, u, 0, w, long, w, colour)
        mottle(c, u, 0, u + 4 * w, w + long, BONE_SHADE if colour == BONE else HOLLOW_SHADE, 5, seed=u)
    c.rect(32, 3 + 1, 44, 3 + 2, HOLLOW_BLACK)      # two bands round the root, and the black it runs into
    c.rect(32, 3 + 3, 44, 3 + 4, HOLLOW_BLACK)
    c.rect(44, 2, 52, 3, HOLLOW_BLACK)
    # The chest: bare over a torn edge, with the hole in its middle and the black marks that run down to it.
    box(c, 0, 16, 8, 7, 4, INNER_SKIN)
    mottle(c, 0, 16, 24, 27, INNER_ROBE, 7)
    for x, y in ((4, 20), (5, 21), (6, 22), (11, 20), (10, 21), (9, 22), (4, 23), (5, 23), (10, 23), (11, 23), (6, 25), (9, 25)):
        c.put(x, y, HOLLOW_BLACK)
    c.rect(7, 22, 9, 25, VOID)
    c.rect(6, 23, 10, 24, VOID)
    c.rect(19, 22, 21, 25, VOID)               # and out through the back
    c.rect(18, 23, 22, 24, VOID)
    fringe(c, 0, 24, 23, 27)
    # A hand, with black nails.
    box(c, 24, 16, 4, 3, 4, INNER_SKIN)
    paint_where(c, [(24, 22, 40, 23)], HOLLOW_BLACK, lambda x, y: x % 2 == 0)
    # The fur: a ruff round the neck, and a tuft for each limb.
    for u, v, w, h, d in ((0, 28, 10, 3, 6), (32, 28, 4, 2, 4)):
        box(c, u, v, w, h, d, HOLLOW_FUR)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, HOLLOW_FUR_SHADE, 3, seed=u)
        paint_where(c, [(u + d + w, v, u + d + 2 * w, v + d), (u, v + d + h - 1, u + 2 * (w + d), v + d + h)], CLEAR,
                    lambda x, y: y < v + d or x % 3 == 0)
    return c


def hollow_crown():
    """What a king of Hueco Mundo wears (CrownLayer): the bone of the ring, its spikes and the collar; the horns, bone at the root and
    black to the tip with a red band; and the cape, black, red at its fold lines, torn at its foot."""
    c = Canvas(64, 64)
    box(c, 0, 0, 2, 5, 2, BONE)
    mottle(c, 0, 0, 8, 7, BONE_SHADE, 4)
    c.rect(0, 6, 8, 7, BONE_SHADE)
    for u in (8, 12):
        box(c, u, 0, 1, 3, 1, BONE)
        c.rect(u, 1, u + 4, 2, HOLLOW_BLACK)
    box(c, 0, 8, 8, 2, 8, BONE)
    mottle(c, 0, 16, 32, 18, BONE_SHADE, 3, seed=2)
    c.rect(0, 17, 32, 18, BONE_SHADE)
    c.rect(8, 8, 24, 16, CLEAR)                 # open above and below
    for x in range(1, 32, 4):
        c.put(x, 16, HOLLOW_FUR)
    for u, w, long, colour in ((32, 3, 4, BONE), (44, 2, 5, HOLLOW_BLACK), (52, 1, 4, HOLLOW_BLACK)):
        box(c, u, 0, w, long, w, colour)
        mottle(c, u, 0, u + 4 * w, w + long, BONE_SHADE if colour == BONE else HOLLOW_SHADE, 5, seed=u)
    c.rect(32, 3, 44, 4, HOLLOW_BLACK)
    c.rect(32, 4, 44, 5, HOLLOW_FUR)
    for i in range(3):
        v = 20 + 10 * i
        box(c, 0, v, 12, 8, 1, HOLLOW_BLACK)
        paint_where(c, [(0, v + 1, 26, v + 9)], HOLLOW_SHADE, lambda x, y: (x * 5 + (y // 4) * 3) % 7 == 0)
        paint_where(c, [(0, v + 1, 26, v + 9)], HOLLOW_FUR_SHADE, lambda x, y: x % 13 in (3, 8, 11) and (y + x) % 5 != 0)
    fringe(c, 0, 26, 41, 49, deep=7)
    for x, y in ((4, 43), (5, 44), (18, 42), (18, 43), (9, 34), (22, 33)):
        c.put(x, y, CLEAR)
    box(c, 0, 50, 12, 3, 6, HOLLOW_FUR_SHADE)
    mottle(c, 0, 50, 36, 59, HOLLOW_BLACK, 3)
    mottle(c, 0, 50, 36, 59, HOLLOW_FUR, 5, seed=1)
    fringe(c, 0, 36, 56, 59)
    return c


def full_hollow_mane():
    """Its long hair, in greys that take the colour it is drawn in: over the head but for the face, three lengths down the
    back, each ending in points, and a lock before each shoulder."""
    c = Canvas(64, 64)
    light, mid, dark = (rgb(v, v, v) for v in (255, 226, 178))
    box(c, 0, 0, 8, 8, 8, mid)
    c.rect(8, 8, 16, 16, CLEAR)                # the face
    c.rect(16, 0, 24, 8, CLEAR)                # and the neck
    c.rect(8, 8, 16, 9, mid)
    for x in (8, 9, 11, 14, 15):
        c.put(x, 9, mid)
    for u, v, w, h, d in ((0, 16, 9, 8, 2), (22, 16, 10, 9, 2), (0, 27, 9, 8, 1), (46, 16, 2, 11, 2)):
        box(c, u, v, w, h, d, mid)
    strands = [(0, 0, 32, 16), (0, 16, 54, 36)]
    paint_where(c, strands, dark, lambda x, y: c.get(x, y)[3] != 0 and (x * 5 + (y // 5) * 3) % 7 == 0)
    paint_where(c, strands, light, lambda x, y: c.get(x, y)[3] != 0 and (x * 5 + (y // 4) * 2) % 7 == 3)
    fringe(c, 0, 8, 12, 16)
    fringe(c, 16, 24, 12, 16)
    fringe(c, 0, 20, 29, 36, deep=6)
    fringe(c, 46, 54, 25, 29, deep=6)
    return c


def ginto_cast():
    """A Gintō spell's shapes, where GintoCastRenderer samples them: a disc of cloud for Wolke and
    Sprenger's ring (u 0..0.5, v 0..0.5), a column of reishi fading as it rises for Heizen and
    Sprenger (u 0.5..0.75, v 0..1), and Gritz's cross (u 0.75..1, v 0..0.25)."""
    c = Canvas(64, 64)
    for y in range(32):
        for x in range(32):
            r = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if 14.0 <= r < 15.5:
                c.put(x, y, CLOUD_EDGE)
            elif r < 15.0:
                c.put(x, y, CLOUD)
    for y in range(64):
        alpha = round(40 + (230 - 40) * y / 63)  # the bottom row is the column's foot
        for x in range(32, 48):
            out = abs(x + 0.5 - 40) / 8          # 0 at the middle, 1 at the edges
            mixed = (round(core + (edge - core) * out) for core, edge in zip(REISHI_CORE[:3], REISHI_EDGE[:3]))
            c.put(x, y, (*mixed, alpha))
    gritz_cross(c, 48, 0, 16)
    return c


def hole(c, x, y):
    """A hole four pixels across at x..x+3, y..y+3, its corners rounded off into a dark rim around it."""
    c.rect(x - 1, y - 1, x + 5, y + 5, HOLLOW_SHADE)
    c.rect(x, y, x + 4, y + 4, VOID)
    for dx, dy in ((0, 0), (3, 0), (0, 3), (3, 3)):
        c.put(x + dx, y + dy, HOLLOW_SHADE)
    for dx, dy in ((-1, -1), (4, -1), (-1, 4), (4, 4)):
        c.put(x + dx, y + dy, CLEAR)


def forearm(c, u, v, front):
    """The lower half of an arm (or sleeve) whose net starts at u, v: dark all round, a bone plate on the front
    and three claw tips on the front's last row. The columns used fit the wide and the slim arm alike."""
    c.rect(u, v + 10, u + 16, v + 16, HOLLOW_BLACK)
    mottle(c, u, v + 10, u + 16, v + 16, HOLLOW_SHADE, 5, seed=u)
    c.rect(front, v + 10, front + 3, v + 13, BONE)
    c.rect(front, v + 13, front + 3, v + 14, BONE_SHADE)
    c.put(front, v + 15, BONE)
    c.put(front + 1, v + 15, VOID)
    c.put(front + 2, v + 15, BONE)


def hollow_player():
    """A Hollow player's body over its skin, in the player skin layout: a hole through the chest, front and back,
    on the body and on the jacket layer; dark forearms with bone plates and claws, on the arms and the sleeves.
    Everything else stays clear, so the skin shows through."""
    c = Canvas(64, 64)
    for x, y in ((22, 23), (34, 23), (22, 39), (34, 39)):  # body front, body back, jacket front, jacket back
        hole(c, x, y)
    # Right arm, right sleeve, left arm, left sleeve: where each net starts, and the first column of its front.
    for u, v, front in ((40, 16, 44), (40, 32, 44), (32, 48, 36), (48, 48, 52)):
        forearm(c, u, v, front)
    return c


def bone_plate(c, x0, y0, x1, y1):
    """A plate of bone over x0..x1-1, y0..y1-1, shaded along its bottom row."""
    c.rect(x0, y0, x1, y1 - 1, BONE)
    c.rect(x0, y1 - 1, x1, y1, BONE_SHADE)


def hollow_vasto_lorde():
    """A Vasto Lorde's bone, drawn over a Hollow player's body (hollow_player) in the player skin layout: three
    ribs each side of the chest hole, curving in round it, caps on the tops of the shoulders and plates down the
    fronts of the shins, on the skin and on the jacket, sleeve and trouser layers alike. The hole itself and
    everything else stay clear, so the body and the skin show through."""
    c = Canvas(64, 64)
    for top in (20, 36):  # body front, jacket front
        holed = Canvas(64, 64)
        hole(holed, 22, top + 3)  # where hollow_player draws the hole, which the ribs leave clear
        for y in (top + 2, top + 5, top + 8):
            for x in (20, 21, 22, 25, 26, 27):
                if holed.get(x, y) == CLEAR:
                    c.put(x, y, BONE if x in (20, 27) else BONE_SHADE)
    # Right arm, right sleeve, left arm, left sleeve: the top face of each.
    for u, v in ((44, 16), (44, 32), (36, 48), (52, 48)):
        bone_plate(c, u, v, u + 4, v + 4)
    # Right leg, right trouser leg, left leg, left trouser leg: the lower half of each front.
    for x, y in ((4, 26), (4, 42), (20, 58), (4, 58)):
        bone_plate(c, x, y, x + 4, y + 6)
    return c


def arrancar_hole():
    """An Arrancar's hole over its skin, in the player skin layout: hollow_player's hole alone, through the chest
    front and back, on the body and on the jacket layer. SoulLayer moves it to the throat or the belly by player."""
    c = Canvas(64, 64)
    for x, y in ((22, 23), (34, 23), (22, 39), (34, 39)):  # body front, body back, jacket front, jacket back
        hole(c, x, y)
    return c


# The digits of an Arrancar's number tattoo, 0 to 9, each three pixels wide and five tall, a row to a string.
DIGIT_GLYPHS = [
    ("###", "#.#", "#.#", "#.#", "###"),
    (".#.", "##.", ".#.", ".#.", "###"),
    ("###", "..#", "###", "#..", "###"),
    ("###", "..#", ".##", "..#", "###"),
    ("#.#", "#.#", "###", "..#", "..#"),
    ("###", "#..", "###", "..#", "###"),
    ("###", "#..", "###", "#.#", "###"),
    ("###", "..#", "..#", ".#.", ".#."),
    ("###", "#.#", "###", "#.#", "###"),
    ("###", "#.#", "###", "..#", "###"),
]


def arrancar_digits():
    """The atlas TattooLayer draws an Arrancar's number from: digit d at x 4d to 4d+2, y 1 to 5, in white, which
    the layer inks by vertex colour (dark on skin, pale on a released forearm). Everything else stays clear."""
    c = Canvas(40, 8)
    for d, glyph in enumerate(DIGIT_GLYPHS):
        for y, row in enumerate(glyph):
            for x, cell in enumerate(row):
                if cell == "#":
                    c.put(4 * d + x, 1 + y, TATTOO_GLYPH)
    return c


def arrancar_npc():
    """The skin every Arrancar NPC wears under its uniform, in the player skin layout with wide arms: pale skin on the
    head, body, arms and legs, black hair over the top, back and sides of the head and down the face to its third row,
    and two dark eyes beneath, with no mouth. Every overlay layer (hat, jacket, sleeves, trousers) stays clear. The
    hole, the mask remnant and the tattoo are drawn over it by the renderer, so a bare chest shows them."""
    c = Canvas(64, 64)
    # Head, body, right arm, left arm, right leg, left leg: where each net starts, and the box's size.
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4),
                          (0, 16, 4, 12, 4), (16, 48, 4, 12, 4)):
        box(c, u, v, w, h, d, ARRANCAR_SKIN)
    c.rect(8, 0, 16, 8, HOLLOW_BLACK)     # the top of the head
    c.rect(0, 8, 8, 16, HOLLOW_BLACK)     # its right side
    c.rect(16, 8, 32, 16, HOLLOW_BLACK)   # its left side and back
    c.rect(8, 8, 16, 11, HOLLOW_BLACK)    # the hair down the face, to its third row
    c.rect(9, 12, 11, 13, VOID)           # the eyes, two pixels wide, either side of the middle
    c.rect(13, 12, 15, 13, VOID)
    return c


def soldat():
    """The skin a soldier of the Wandenreich wears under its uniform, in the player skin layout with wide arms: a white mask
    over the whole head, folded at the cheeks, with one dark slit across the eyes, black gloves, and pale skin."""
    c = Canvas(64, 64)
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4),
                          (0, 16, 4, 12, 4), (16, 48, 4, 12, 4)):
        box(c, u, v, w, h, d, DUTY_SKIN)
    box(c, 0, 0, 8, 8, 8, WANDENREICH_WHITE)
    paint_where(c, [(0, 13, 32, 16)], WANDENREICH_FOLD, lambda x, y: (x + y) % 4 == 0)
    c.rect(8, 12, 16, 13, WANDENREICH_BLACK)  # the slit, and what shows of its eyes in it
    c.put(10, 12, QUINCY_BLUE)
    c.put(13, 12, QUINCY_BLUE)
    c.rect(11, 14, 13, 16, WANDENREICH_FOLD)  # the breath hole's seam
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 13, u + 16, v + 16, WANDENREICH_BLACK)
        c.rect(u + 8, v, u + 12, v + 4, WANDENREICH_BLACK)
    return c


def sternritter(hair, brows, eyes, sheet=96):
    """What the Sternritter share, in the player skin layout with wide arms on a sheet half as tall again: a fair face with
    white-rimmed eyes, a white coat's cloth under the uniform, black gloves and boots, and hair over the scalp and nape."""
    c = Canvas(64, sheet)
    box(c, 0, 0, 8, 8, 8, DUTY_SKIN)
    box(c, 16, 16, 8, 12, 4, WANDENREICH_WHITE)
    for u, v in ((40, 16), (32, 48)):
        box(c, u, v, 4, 12, 4, WANDENREICH_WHITE)
        c.rect(u, v + 13, u + 16, v + 16, WANDENREICH_BLACK)
        c.rect(u + 8, v, u + 12, v + 4, WANDENREICH_BLACK)
    for u, v in ((0, 16), (16, 48)):
        box(c, u, v, 4, 12, 4, WANDENREICH_BLACK)
    if hair:
        c.rect(8, 0, 16, 8, hair)
        c.rect(24, 8, 32, 15, hair)
    for x in (9, 13):
        c.rect(x, 11, x + 2, 12, brows)
        c.put(x if x == 9 else x + 1, 12, WANDENREICH_WHITE)
        c.put(x + 1 if x == 9 else x, 12, eyes)
    c.rect(11, 14, 13, 15, WANDENREICH_FOLD)
    # The medallion, a disc of five pixels in its hand: silver, a blue star cross on its face, which is its underside.
    box(c, 40, 80, 5, 1, 5, WANDENREICH_SILVER)
    c.rect(52, 80, 53, 85, MEDALLION_BLUE)
    c.rect(50, 82, 55, 83, MEDALLION_BLUE)
    c.put(52, 82, WANDENREICH_WHITE)
    return c


def bazz_b():
    """Bazz-B: shaven at the sides, a pink mohawk standing from brow to nape (its own box at 0, 64), a chain of nuts in
    his ears and a grin."""
    c = sternritter(None, BAZZ_HAIR, BAZZ_EYE)
    c.rect(11, 0, 13, 8, BAZZ_HAIR)
    c.rect(27, 8, 29, 14, BAZZ_HAIR)
    for x0 in (0, 16):
        paint_where(c, [(x0, 8, x0 + 8, 11)], BAZZ_STUBBLE, lambda x, y: (x + y) % 2 == 0)
        c.rect(x0 + 3, 12, x0 + 5, 14, WANDENREICH_FOLD)
        c.put(x0 + 3, 13, WANDENREICH_BLACK)
    c.rect(10, 14, 14, 15, WANDENREICH_WHITE)
    box(c, 0, 64, 2, 5, 10, BAZZ_HAIR)
    paint_where(c, [(0, 74, 24, 79)], BAZZ_TIPS, lambda x, y: y < 76 and x % 3 != 1)
    return c


def bambietta():
    """Bambietta Basterbine: long black hair over the crown, the sides and in a fringe, down her back and in two locks (their own
    boxes at 0, 64 and 24, 64); a short white skirt, bare knees and high black boots."""
    c = sternritter(BAMBI_HAIR, BAMBI_HAIR, BAMBI_EYE)
    c.rect(0, 8, 6, 16, BAMBI_HAIR)
    c.rect(18, 8, 24, 16, BAMBI_HAIR)
    for x in range(8, 16):
        c.rect(x, 8, x + 1, 11 if x in (8, 15) else 10, BAMBI_HAIR)
    for u, v in ((0, 16), (16, 48)):
        box(c, u, v, 4, 12, 4, DUTY_SKIN)
        c.rect(u, v + 4, u + 16, v + 8, WANDENREICH_WHITE)
        c.rect(u, v + 7, u + 16, v + 8, WANDENREICH_FOLD)
        c.rect(u, v + 10, u + 16, v + 16, WANDENREICH_BLACK)
        c.rect(u + 8, v, u + 12, v + 4, WANDENREICH_BLACK)
    box(c, 0, 64, 9, 15, 2, BAMBI_HAIR)
    box(c, 24, 64, 1, 13, 4, BAMBI_HAIR)
    paint_where(c, [(0, 66, 22, 81)], BAMBI_SHINE, lambda x, y: x % 4 == 1 and y % 7 < 4)
    return c


def as_nodt():
    """Äs Nödt: a corpse's pale face with sunken eyes over a black mask with spikes (their own boxes at 40, 64), long black
    hair (its own at 0, 64 and 24, 64)."""
    c = sternritter(BAMBI_HAIR, NODT_SKIN, NODT_EYE)
    c.rect(8, 8, 16, 16, NODT_SKIN)
    c.rect(0, 8, 6, 16, BAMBI_HAIR)
    c.rect(18, 8, 24, 16, BAMBI_HAIR)
    c.rect(8, 8, 9, 16, BAMBI_HAIR)
    c.rect(15, 8, 16, 16, BAMBI_HAIR)
    c.rect(9, 11, 15, 12, WANDENREICH_FOLD)
    for x in (10, 13):
        c.rect(x - (x == 10), 11, x + 1 + (x == 13), 13, SHADE)
        c.put(x, 12, NODT_EYE)
    c.rect(9, 13, 15, 16, NODT_MASK)
    c.rect(6, 13, 9, 16, NODT_MASK)
    c.rect(15, 13, 18, 16, NODT_MASK)
    box(c, 0, 64, 9, 18, 2, BAMBI_HAIR)
    box(c, 24, 64, 1, 15, 5, BAMBI_HAIR)
    paint_where(c, [(0, 66, 22, 84), (24, 69, 36, 84)], BAMBI_SHINE, lambda x, y: x % 5 == 2 and y % 9 < 5)
    c.rect(40, 64, 48, 68, WANDENREICH_WHITE)
    return c


def fear_icon():
    """The icon of Äs Nödt's fear: a wide eye in the dark, slit down the middle."""
    c = Canvas(18, 18)
    for y in range(18):
        for x in range(18):
            if ((x - 8.5) / 8.5) ** 2 + ((y - 8.5) / 5.5) ** 2 <= 1.0:
                c.put(x, y, THORN_RIM)
            if (x - 8.5) ** 2 + (y - 8.5) ** 2 <= 17:
                c.put(x, y, NODT_EYE)
    c.rect(8, 5, 10, 13, NODT_MASK)
    return c


def mask_de_masculine():
    """Mask De Masculine: a wrestler's white mask, blue about the eyes and laced behind, a gold star on its brow (its own box at
    0, 64); a bare chest, gold on blue trunks and belt, white boots and wristbands."""
    c = sternritter(None, STAR_BLUE, STAR_BLUE)
    box(c, 0, 0, 8, 8, 8, STAR_WHITE)
    c.rect(8, 11, 16, 14, STAR_BLUE)
    for x in (9, 13):
        c.rect(x, 12, x + 2, 13, WANDENREICH_WHITE)
        c.put(x if x == 13 else x + 1, 12, VOID)
    c.rect(10, 14, 14, 16, STAR_SKIN)
    c.rect(11, 15, 13, 16, WANDENREICH_FOLD)
    c.rect(27, 8, 29, 16, STAR_BLUE)
    box(c, 16, 16, 8, 12, 4, STAR_SKIN)
    c.rect(23, 21, 25, 27, STAR_SKIN_SHADE)
    c.rect(20, 23, 28, 24, STAR_SKIN_SHADE)
    c.rect(20, 25, 28, 26, STAR_SKIN_SHADE)
    c.rect(16, 28, 40, 30, STAR_GOLD)
    c.rect(16, 30, 40, 32, STAR_BLUE)
    c.rect(23, 28, 25, 30, STAR_WHITE)
    for u, v in ((40, 16), (32, 48)):
        box(c, u, v, 4, 12, 4, STAR_SKIN)
        c.rect(u, v + 11, u + 16, v + 13, STAR_WHITE)
        c.rect(u, v + 13, u + 16, v + 14, STAR_GOLD)
    for u, v in ((0, 16), (16, 48)):
        box(c, u, v, 4, 12, 4, STAR_BLUE)
        c.rect(u, v + 4, u + 16, v + 5, STAR_GOLD)
        c.rect(u, v + 10, u + 16, v + 16, STAR_WHITE)
        c.rect(u, v + 10, u + 16, v + 11, STAR_GOLD)
        c.rect(u + 8, v, u + 12, v + 4, STAR_WHITE)
    # The star: five points cut out of its box's front.
    for y, (x0, x1) in enumerate(((3, 4), (2, 5), (0, 7), (1, 6), (1, 6), (1, 6))):
        c.rect(1 + x0, 65 + y, 1 + x1, 66 + y, STAR_GOLD)
    c.put(4, 70, CLEAR)
    c.rect(18, 64, 24, 70, STAR_BLUE)
    c.rect(0, 72, 6, 81, STAR_BLUE)
    return c


def candice():
    """Candice Catnipp: long light green hair in jagged strands over the crown, the sides and in a fringe (its own boxes at 0, 64
    and 24, 64, the two locks at 0, 84), brows like bolts, a bare waist, white shorts on a black belt and high black boots."""
    c = sternritter(CANDICE_HAIR, CANDICE_SHADE, CANDICE_EYE)
    c.rect(0, 8, 6, 16, CANDICE_HAIR)
    c.rect(18, 8, 24, 16, CANDICE_HAIR)
    for x in range(8, 16):
        c.rect(x, 8, x + 1, (11, 10, 9, 10, 9, 10, 9, 11)[x - 8], CANDICE_HAIR)
    for x in (9, 14):
        c.put(x, 10, CANDICE_SHADE)
    c.rect(16, 27, 40, 30, DUTY_SKIN)
    c.rect(16, 30, 40, 31, WANDENREICH_BLACK)
    c.put(24, 30, WANDENREICH_SILVER)
    for u, v in ((0, 16), (16, 48)):
        box(c, u, v, 4, 12, 4, DUTY_SKIN)
        c.rect(u, v + 4, u + 16, v + 7, WANDENREICH_WHITE)
        c.rect(u, v + 6, u + 16, v + 7, WANDENREICH_FOLD)
        c.rect(u, v + 11, u + 16, v + 16, WANDENREICH_BLACK)
        c.rect(u + 8, v, u + 12, v + 4, WANDENREICH_BLACK)
    box(c, 0, 64, 10, 17, 2, CANDICE_HAIR)
    box(c, 24, 64, 1, 13, 5, CANDICE_HAIR)
    paint_where(c, [(0, 66, 24, 83), (24, 69, 36, 82)], CANDICE_SHADE, lambda x, y: (x + (y // 3) % 2) % 4 == 1)
    # The ends hang in points.
    for x in range(2, 24):
        c.rect(x, 83 - (x * 5) % 3, x + 1, 83, CLEAR)
    c.rect(0, 84, 12, 88, CANDICE_HAIR)
    return c


def askin():
    """Askin Nakk Le Vaar: a pale long face with hollow cheeks and sharp brows, black hair swept back (its own boxes at 0, 64,
    24, 64 and, the strand, 0, 78), a ribbed grey collar."""
    c = sternritter(ASKIN_HAIR, ASKIN_HAIR, ASKIN_EYE)
    c.rect(8, 8, 16, 16, ASKIN_SKIN)
    c.rect(0, 8, 8, 12, ASKIN_HAIR)
    c.rect(16, 8, 24, 12, ASKIN_HAIR)
    for x in (9, 13):
        c.rect(x, 11, x + 2, 12, ASKIN_HAIR)
        c.put(x if x == 9 else x + 1, 12, WANDENREICH_WHITE)
        c.put(x + 1 if x == 9 else x, 12, ASKIN_EYE)
    c.put(8, 14, WANDENREICH_FOLD)
    c.put(15, 14, WANDENREICH_FOLD)
    c.rect(11, 14, 14, 15, WANDENREICH_FOLD)
    c.rect(16, 20, 40, 22, WANDENREICH_SILVER)
    box(c, 0, 64, 9, 10, 3, ASKIN_HAIR)
    box(c, 24, 64, 9, 2, 7, ASKIN_HAIR)
    paint_where(c, [(0, 64, 24, 77), (24, 64, 56, 73)], ASKIN_SHINE, lambda x, y: x % 4 == 2 and y % 6 < 4)
    c.rect(0, 78, 4, 84, ASKIN_HAIR)
    return c


def lille_barro():
    """Lille Barro: dark of skin, his short white hair shaven at the sides, his left eye shut under a cross in a ring; the
    same eye open (at 12, 84); green trousers, black boots; his bicorn and its brim of fur (0, 64 and 0, 76), the fur on his
    shoulder (40, 64) and his rifle (0, 84, 8, 84 and 32, 76)."""
    c = sternritter(LILLE_HAIR, LILLE_HAIR, LILLE_EYE)
    box(c, 0, 0, 8, 8, 8, LILLE_SKIN)
    c.rect(8, 0, 16, 8, LILLE_HAIR)
    c.rect(24, 8, 32, 14, LILLE_HAIR)
    for x0 in (0, 16):
        c.rect(x0, 8, x0 + 8, 11, LILLE_HAIR)
        paint_where(c, [(x0, 11, x0 + 8, 13)], LILLE_HAIR, lambda x, y: (x + y) % 2 == 0)
    c.rect(8, 8, 16, 9, LILLE_HAIR)
    c.rect(9, 11, 11, 12, LILLE_HAIR)
    c.put(9, 12, WANDENREICH_WHITE)
    c.put(10, 12, LILLE_EYE)
    c.rect(11, 14, 13, 15, LILLE_SHADE)
    for x, y in ((12, 10), (15, 10), (12, 13), (15, 13)):
        c.put(x, y, DIAGRAMM_DARK)
    c.rect(13, 12, 15, 13, LILLE_SHADE)
    # The same, open: a ring about a bright eye.
    c.rect(12, 84, 16, 88, DIAGRAMM_DARK)
    c.rect(13, 85, 15, 87, WANDENREICH_WHITE)
    c.put(13, 86, LILLE_EYE)
    c.put(14, 86, LILLE_EYE)
    c.rect(16, 84, 20, 88, LILLE_SKIN)
    for u, v in ((0, 16), (16, 48)):
        box(c, u, v, 4, 12, 4, LILLE_GREEN)
        c.rect(u, v + 11, u + 16, v + 16, WANDENREICH_BLACK)
        c.rect(u + 8, v, u + 12, v + 4, WANDENREICH_BLACK)
    box(c, 0, 64, 10, 2, 10, LILLE_FUR)
    paint_where(c, [(0, 64, 40, 76)], LILLE_GREEN, lambda x, y: (x * 3 + y * 5) % 7 < 2)
    box(c, 0, 76, 14, 5, 2, LILLE_GREEN)
    c.rect(2, 78, 16, 79, WANDENREICH_SILVER)
    c.rect(18, 78, 32, 79, WANDENREICH_SILVER)
    # Cut to two horns: its middle lies lower than its ends.
    for x0 in (2, 18):
        c.rect(x0 + 5, 78, x0 + 9, 80, LILLE_FUR)
    box(c, 40, 64, 6, 4, 6, LILLE_FUR)
    paint_where(c, [(40, 64, 64, 74)], LILLE_GREEN, lambda x, y: (x * 5 + y * 3) % 7 < 2)
    box(c, 0, 84, 2, 8, 2, DIAGRAMM)
    c.rect(0, 89, 8, 91, DIAGRAMM_DARK)
    box(c, 8, 84, 1, 5, 1, DIAGRAMM_DARK)
    box(c, 32, 76, 1, 13, 1, DIAGRAMM)
    for y in (79, 84, 89):
        c.rect(32, y, 36, y + 1, DIAGRAMM_DARK)
    return c


def pernida():
    """Pernida: a white hood (0, 64) deep over a face there is nothing to be seen of but the dark, the hood's hem and brow marked
    in red; gloves, trousers and boots as the others wear."""
    c = sternritter(None, WANDENREICH_BLACK, HAND_IRIS)
    box(c, 0, 0, 8, 8, 8, WANDENREICH_BLACK)
    box(c, 0, 64, 10, 10, 10, WANDENREICH_WHITE)
    paint_where(c, [(0, 74, 40, 84)], WANDENREICH_FOLD, lambda x, y: (x * 3 + y) % 11 == 0)
    c.rect(12, 76, 18, 83, WANDENREICH_BLACK)
    c.rect(11, 77, 12, 82, WANDENREICH_FOLD)
    c.rect(18, 77, 19, 82, WANDENREICH_FOLD)
    # The mark on its brow, and the hem.
    c.rect(14, 74, 16, 76, HAND_IRIS)
    c.put(13, 75, HAND_IRIS)
    c.put(16, 75, HAND_IRIS)
    c.rect(0, 83, 40, 84, WANDENREICH_SILVER)
    return c


def standing_hand(skin, shade, line_colour, nail, cloak):
    """The left hand that is Pernida, on its wrist: the palm (0, 0) with its lines, the wrist (0, 17), the cloak about it
    (0, 27), and the joints of its fingers from the palm out (36, 0, 36, 7 and 36, 14), the last with a nail at its back."""
    c = Canvas(64, 64)
    box(c, 0, 0, 12, 12, 5, skin)
    box(c, 0, 17, 8, 6, 4, skin)
    mottle(c, 0, 0, 34, 27, shade, 5)
    # Lines of the palm, and the bones of the back.
    line(c, 5, 8, 10, 6, line_colour)
    line(c, 5, 15, 9, 16, line_colour)
    line(c, 13, 16, 16, 13, line_colour)
    for x in (24, 27, 30, 33):
        line(c, x, 5, x, 12, shade)
    for x in (5, 8, 11):
        line(c, x, 21, x, 26, shade)
    for i in range(3):
        box(c, 36, 7 * i, 3, 4, 3, skin)
        mottle(c, 36, 7 * i, 48, 7 * i + 7, shade, 4, i)
        c.rect(36, 7 * i + 6, 48, 7 * i + 7, line_colour)
    c.rect(45, 17, 48, 20, nail)
    box(c, 0, 27, 10, 5, 6, cloak)
    paint_where(c, [(0, 33, 32, 38)], shade, lambda x, y: x % 4 == 0)
    return c


def pernida_hand():
    """Pernida bared: a pale left hand, a great red eye in its palm."""
    c = standing_hand(HAND_SKIN, HAND_SHADE, HAND_LINE, HAND_NAIL, WANDENREICH_WHITE)
    # The eye, a lens nine wide and five high, in the middle of the palm's face (5, 5 to 17, 17).
    for y, (x0, x1) in zip(range(8, 15), ((9, 13), (7, 15), (6, 16), (6, 16), (6, 16), (7, 15), (9, 13))):
        c.rect(x0, y, x1, y + 1, HAND_RIM)
        if 8 < y < 14:
            c.rect(x0 + 1, y, x1 - 1, y + 1, HAND_WHITE)
    c.rect(10, 9, 12, 14, HAND_IRIS)
    c.rect(9, 10, 13, 13, HAND_IRIS)
    c.rect(10, 10, 12, 13, HAND_RIM)
    c.put(10, 10, HAND_WHITE)
    return c


def pernida_stone_hand():
    """The same hand out of the ground, of stone and cracked, with no eye."""
    c = standing_hand(RAISED_STONE, RAISED_SHADE, RAISED_CRACK, RAISED_SHADE, RAISED_SHADE)
    line(c, 7, 5, 11, 11, RAISED_CRACK)
    line(c, 11, 11, 9, 16, RAISED_CRACK)
    line(c, 24, 7, 29, 15, RAISED_CRACK)
    return c


def nerve_knot():
    """A bundle of nerves, open between them: every face of one box of eight."""
    c = Canvas(32, 16)
    for x0, y0, x1, y1 in faces(0, 0, 8, 8, 8):
        for y in range(y0, y1):
            for x in range(x0, x1):
                k = ((x - x0) * 3 + (y - y0) * 5) % 8, ((x - x0) * 5 - (y - y0) * 3) % 8
                if min(k) == 0:
                    c.put(x, y, NERVE_CORE if max(k) == 0 else NERVE_LIGHT)
                elif 1 in k:
                    c.put(x, y, NERVE_DARK)
    return c


def gerard():
    """Gerard Valkyrie: a broad grin under long fair hair (0, 64), a gold band with a wing at either temple (24, 64), a round
    shield's face with the star cross (0, 96), and his sword (24, 96), its guard and grip (24, 88 and 24, 92), and the same
    all light (32, 96)."""
    c = sternritter(GERARD_HAIR, GERARD_LOCK, GERARD_EYE, 128)
    c.rect(8, 8, 16, 9, GERARD_HAIR)
    for x0 in (0, 16):
        c.rect(x0, 8, x0 + 8, 13, GERARD_HAIR)
    # The band about his head, a grin, and a scar's line down the cheek.
    c.rect(0, 9, 32, 10, MIRACLE_GOLD)
    c.rect(10, 14, 14, 15, WANDENREICH_WHITE)
    c.put(9, 13, WANDENREICH_FOLD)
    c.put(14, 13, WANDENREICH_FOLD)
    box(c, 0, 64, 9, 14, 2, GERARD_HAIR)
    paint_where(c, [(0, 66, 22, 80)], GERARD_LOCK, lambda x, y: x % 3 == 0)
    box(c, 24, 64, 1, 5, 4, WANDENREICH_WHITE)
    for y in range(68, 73, 2):
        c.rect(24, y, 34, y + 1, MIRACLE_GOLD)
    # The shield: gold rim, white face, a blue star cross on both.
    box(c, 0, 96, 1, 12, 10, MIRACLE_GOLD)
    for x0 in (0, 11):
        c.rect(x0 + 1, 107, x0 + 9, 117, WANDENREICH_WHITE)
        c.rect(x0 + 4, 107, x0 + 6, 117, MEDALLION_BLUE)
        c.rect(x0 + 1, 111, x0 + 9, 113, MEDALLION_BLUE)
        c.rect(x0 + 4, 111, x0 + 6, 113, MIRACLE_GOLD)
        for x, y in ((0, 106), (9, 106), (0, 117), (9, 117)):
            c.put(x0 + x, y, MIRACLE_STEEL)
    box(c, 24, 96, 2, 17, 1, MIRACLE_STEEL)
    for x in (25, 29):
        c.rect(x, 97, x + 1, 114, MIRACLE_EDGE)
    box(c, 32, 96, 2, 17, 1, HOPE_LIGHT)
    for x in (33, 37):
        c.rect(x, 97, x + 1, 114, HOPE_HEART)
    box(c, 24, 88, 5, 1, 2, MIRACLE_GOLD)
    box(c, 24, 92, 1, 3, 1, WANDENREICH_BLACK)
    return c


def jilliel():
    """The wings of Lille Barro's Vollständig, laid out as those of vollstandig(): pale light with round holes in it, two to a
    wing, and a whole halo."""
    c = Canvas(64, 64)
    c.rect(0, 0, 32, 24, JILLIEL_LIGHT)
    for k in range(5):
        line(c, 14, 1, 12 - 3 * k, 23, JILLIEL_EDGE)
        line(c, 17, 1, 19 + 3 * k, 23, JILLIEL_EDGE)
    c.rect(0, 0, 1, 24, JILLIEL_EDGE)
    c.rect(31, 0, 32, 24, JILLIEL_EDGE)
    for cx, cy, r in ((8, 8, 3.2), (5, 16, 2.6)):
        for left in (cx, 32 - cx):
            for y in range(24):
                for x in range(32):
                    far = math.hypot(x + 0.5 - left, y + 0.5 - cy)
                    if far < r:
                        c.put(x, y, CLEAR)
                    elif far < r + 1.0:
                        c.put(x, y, JILLIEL_EDGE)
    for left in (12, 24):
        halo_ring(c, left, 32)
        halo_ring(c, left, 48)
    return c


def gremmy():
    """Gremmy Thoumeaux: a child's face with large red eyes, tousled blond hair (its own boxes at 0, 64 and 36, 64) with a
    ragged fringe, and a white hood on his shoulders (0, 76)."""
    c = sternritter(GREMMY_HAIR, GREMMY_SHADE, GREMMY_EYE)
    c.rect(0, 8, 8, 12, GREMMY_HAIR)
    c.rect(16, 8, 24, 12, GREMMY_HAIR)
    for x in range(8, 16):
        c.rect(x, 8, x + 1, (11, 10, 11, 9, 10, 11, 10, 11)[x - 8], GREMMY_HAIR)
    for x in (9, 13):
        c.rect(x, 11, x + 2, 12, WANDENREICH_WHITE)
        c.rect(x, 12, x + 2, 13, WANDENREICH_WHITE)
        c.rect(x + 1 if x == 9 else x, 11, x + 2 if x == 9 else x + 1, 13, GREMMY_EYE)
    box(c, 0, 64, 9, 3, 9, GREMMY_HAIR)
    box(c, 36, 64, 9, 5, 4, GREMMY_HAIR)
    paint_where(c, [(0, 64, 36, 76), (36, 64, 62, 73)], GREMMY_SHADE, lambda x, y: (x * 3 + y) % 5 == 0)
    # Its ends stand out in points.
    for x in range(36):
        if x % 3 == 1:
            c.put(x, 75, CLEAR)
    for x in range(36, 62):
        c.rect(x, 73 - (x * 5) % 3, x + 1, 73, CLEAR)
    box(c, 0, 76, 10, 3, 5, WANDENREICH_WHITE)
    paint_where(c, [(0, 76, 30, 84)], WANDENREICH_FOLD, lambda x, y: y == 83 or x % 7 == 3 and y > 80)
    return c


def brittle_icon():
    """The icon of bones turned to cookies: a cookie, with a bite out of it."""
    c = Canvas(18, 18)
    for y in range(18):
        for x in range(18):
            if (x - 8.5) ** 2 + (y - 8.5) ** 2 <= 56 and (x - 15) ** 2 + (y - 4) ** 2 > 15:
                c.put(x, y, COOKIE_BROWN)
    for x, y in ((5, 5), (9, 7), (6, 10), (11, 11), (8, 14), (13, 9), (9, 3)):
        c.rect(x, y, x + 2, y + 2, COOKIE_CHIP)
    return c


def space_sphere():
    """The skin of a piece of outer space, to be tiled: dark, with a blue mist and stars in it."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            mist = math.sin((x + 4 * math.sin(y * math.pi / 16)) * math.pi / 8) + math.cos((y + x) * math.pi / 16)
            c.put(x, y, SPACE_BLUE if mist > 0.9 else SPACE_DARK)
    for i in range(26):
        c.put((i * 13 + 5) % 32, (i * i * 7 + i * 3) % 32, WANDENREICH_WHITE if i % 3 else BOLT_HEART)
    return c


def icicle():
    """The skin of a spike of ice: pale at its foot, a deep blue at its point, a bright edge on every side."""
    c = Canvas(16, 32)
    for y in range(32):
        for x in range(16):
            edge = x in (0, 15) or abs(x - 7.5) < 1 and y % 7 < 4
            deep = y > 22 or (x * 5 + y * 3) % 13 == 0
            c.put(x, y, ICICLE_EDGE if edge else ICICLE_DEEP if deep else ICICLE_BLUE)
    return c


def meteor():
    """The skin of a meteor, to be tiled: dark rock, with fire in its cracks."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            wave = math.sin((x + 3 * math.sin(y * math.pi / 8)) * math.pi / 8) + math.sin((y + 2 * math.cos(x * math.pi / 8)) * math.pi / 8)
            c.put(x, y, METEOR_GLOW if abs(wave) < 0.26 else METEOR_DARK if wave < -0.7 or (x * 7 + y * 5) % 11 == 0 else METEOR_ROCK)
    return c


def dose_icon():
    """The icon of a lethal dose: a drop of the Gift with a skull's eyes in it."""
    c = Canvas(18, 18)
    for y in range(18):
        for x in range(18):
            if (x - 8.5) ** 2 + (y - 11) ** 2 <= 32 or 1 <= y <= 9 and abs(x - 8.5) <= (y - 1) * 0.55:
                c.put(x, y, GIFT_DARK)
            if (x - 8.5) ** 2 + (y - 11) ** 2 <= 19:
                c.put(x, y, GIFT_LIGHT)
    c.rect(6, 9, 8, 12, NODT_MASK)
    c.rect(10, 9, 12, 12, NODT_MASK)
    for x in (7, 9, 11):
        c.rect(x - 1, 13, x, 15, NODT_MASK)
    return c


def gift_sphere():
    """The skin of a ball of Askin's Gift: a thin violet all over, with thicker bubbles and veins in it, to be tiled."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            wave = math.sin((x + 3 * math.sin(y * math.pi / 8)) * math.pi / 8) * math.cos((y + 2 * math.sin(x * math.pi / 8)) * math.pi / 8)
            c.put(x, y, (*GIFT_LIGHT[:3], 120) if wave > 0.78 else (*GIFT_DARK[:3], 92) if abs(wave) < 0.12 else (*GIFT_DARK[:3], 48))
    return c


def james():
    """James: a bald round head with big round glasses, red cheeks and an open mouth, a white shirt with a gold star on it."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, DUTY_SKIN)
    for x in (8, 13):
        c.rect(x, 11, x + 3, 14, VOID)
        c.put(x + 1, 12, WANDENREICH_WHITE)
    c.rect(11, 12, 13, 13, VOID)
    c.put(9, 14, JAMES_CHEEK)
    c.put(14, 14, JAMES_CHEEK)
    c.rect(11, 14, 13, 16, VOID)
    box(c, 16, 16, 8, 12, 4, WANDENREICH_WHITE)
    c.rect(23, 21, 25, 26, STAR_GOLD)
    c.rect(21, 22, 27, 24, STAR_GOLD)
    for u, v in ((40, 16), (32, 48)):
        box(c, u, v, 4, 12, 4, WANDENREICH_WHITE)
        c.rect(u, v + 10, u + 16, v + 16, DUTY_SKIN)
        c.rect(u + 8, v, u + 12, v + 4, DUTY_SKIN)
    for u, v in ((0, 16), (16, 48)):
        box(c, u, v, 4, 12, 4, WANDENREICH_BLACK)
    return c


# Haschwalth's straight blond hair, its shade, his eyes, the grey of his cloak's folds, and the gold on his arms.
BALANCE_HAIR, BALANCE_LOCK, BALANCE_EYE = rgb(238, 214, 136), rgb(208, 178, 98), rgb(92, 150, 128)
BALANCE_FOLD, BALANCE_GOLD, BALANCE_STEEL, BALANCE_EDGE = rgb(206, 212, 222), rgb(222, 188, 96), rgb(188, 198, 212), rgb(240, 245, 252)
ICICLE_BLUE, ICICLE_DEEP, ICICLE_EDGE = rgb(168, 206, 240), rgb(112, 160, 218), rgb(232, 245, 255)


def haschwalth():
    """Jugram Haschwalth: a still face under long straight blond hair, down his back (0, 64) and in a lock at either side
    (24, 64); a white cloak with a blue star cross (40, 96), a broadsword (24, 96) with its guard and grip (24, 88 and 24, 92),
    and the shield Freund Schild, white and gold, with the scales on its face (0, 96)."""
    c = sternritter(BALANCE_HAIR, BALANCE_LOCK, BALANCE_EYE, 128)
    c.rect(8, 8, 16, 10, BALANCE_HAIR)
    c.rect(11, 9, 13, 10, DUTY_SKIN)
    for x0 in (0, 16):
        c.rect(x0, 8, x0 + 8, 15, BALANCE_HAIR)
    paint_where(c, [(0, 8, 8, 15), (16, 8, 32, 15)], BALANCE_LOCK, lambda x, y: x % 3 == 1)
    box(c, 0, 64, 9, 18, 2, BALANCE_HAIR)
    paint_where(c, [(0, 66, 22, 84)], BALANCE_LOCK, lambda x, y: x % 3 == 0)
    box(c, 24, 64, 1, 14, 6, BALANCE_HAIR)
    paint_where(c, [(24, 70, 38, 84)], BALANCE_LOCK, lambda x, y: x % 3 == 2)
    # The cloak, its folds, a gold hem, and on its back the star cross.
    box(c, 40, 96, 11, 22, 1, WANDENREICH_WHITE)
    paint_where(c, [(40, 97, 64, 117)], BALANCE_FOLD, lambda x, y: (x + y // 7) % 4 == 0)
    c.rect(40, 118, 64, 119, BALANCE_GOLD)
    c.rect(57, 99, 58, 110, MEDALLION_BLUE)
    c.rect(54, 102, 61, 103, MEDALLION_BLUE)
    box(c, 24, 96, 3, 19, 1, BALANCE_STEEL)
    for x in (25, 29):
        c.rect(x, 97, x + 1, 116, BALANCE_EDGE)
        c.rect(x + 2, 97, x + 3, 116, BALANCE_EDGE)
    box(c, 24, 88, 6, 1, 2, BALANCE_GOLD)
    box(c, 24, 92, 1, 3, 1, WANDENREICH_BLACK)
    # The shield: a gold rim, a white face, a beam and two pans on it.
    box(c, 0, 96, 1, 13, 8, BALANCE_GOLD)
    for x0 in (0, 9):
        c.rect(x0 + 1, 105, x0 + 7, 116, WANDENREICH_WHITE)
        c.rect(x0 + 1, 107, x0 + 7, 108, MEDALLION_BLUE)
        c.rect(x0 + 3, 106, x0 + 5, 114, MEDALLION_BLUE)
        for x in (1, 6):
            c.rect(x0 + x, 108, x0 + x + 1, 111, BALANCE_GOLD)
    return c


# Yhwach's black hair and its shine, the red of his eyes, the many pupils in them; his cloak, dark over dark red.
KING_HAIR, KING_SHINE, KING_EYE = rgb(20, 16, 20), rgb(48, 40, 50), rgb(156, 26, 40)
KING_GLOW, KING_PUPIL, KING_CLOAK, KING_FOLD = rgb(232, 40, 52), rgb(24, 4, 8), rgb(34, 22, 30), rgb(74, 18, 30)


def yhwach():
    """Yhwach: a hard face with a moustache (0, 88) under long black hair, down his back (0, 64) and at either side (24, 64);
    The Almighty's eyes, with more than one pupil each (0, 92), and his lids (0, 96); a dark cloak with the star cross
    (40, 96) and its collar (0, 118); a broadsword (24, 96) with its guard and grip (24, 88 and 24, 92)."""
    c = sternritter(KING_HAIR, KING_HAIR, KING_EYE, 128)
    c.rect(8, 8, 16, 9, KING_HAIR)
    for x0 in (0, 16):
        c.rect(x0, 8, x0 + 8, 15, KING_HAIR)
    paint_where(c, [(0, 8, 8, 15), (16, 8, 32, 15)], KING_SHINE, lambda x, y: x % 4 == 1)
    c.rect(9, 15, 15, 16, KING_SHINE)
    box(c, 0, 64, 9, 18, 2, KING_HAIR)
    paint_where(c, [(0, 66, 22, 84)], KING_SHINE, lambda x, y: (x + y // 6) % 5 == 0)
    box(c, 24, 64, 1, 13, 5, KING_HAIR)
    paint_where(c, [(24, 69, 36, 82)], KING_SHINE, lambda x, y: x % 4 == 2)
    box(c, 0, 88, 5, 1, 1, KING_HAIR)
    for x in (1, 5):
        c.rect(x, 92, x + 2, 94, KING_GLOW)
        c.put(x, 92, KING_PUPIL)
        c.put(x + 1, 93, KING_PUPIL)
        c.rect(x, 96, x + 2, 97, DUTY_SKIN)
        c.rect(x, 97, x + 2, 98, WANDENREICH_FOLD)
    box(c, 40, 96, 11, 23, 1, KING_CLOAK)
    paint_where(c, [(40, 97, 64, 120)], KING_FOLD, lambda x, y: (x + y // 6) % 4 == 0)
    c.rect(41, 97, 52, 120, KING_FOLD)
    c.rect(57, 100, 58, 112, WANDENREICH_SILVER)
    c.rect(54, 103, 61, 104, WANDENREICH_SILVER)
    box(c, 0, 118, 10, 3, 6, KING_CLOAK)
    paint_where(c, [(0, 124, 32, 127)], KING_FOLD, lambda x, y: y == 126)
    box(c, 24, 96, 2, 20, 1, BALANCE_STEEL)
    for x in (25, 28):
        c.rect(x, 97, x + 1, 117, BALANCE_EDGE)
    box(c, 24, 88, 6, 1, 2, WANDENREICH_SILVER)
    box(c, 24, 92, 1, 3, 1, WANDENREICH_BLACK)
    return c


def darkness():
    """The dark that drowns Yhwach's floor, to be tiled: black, with red eyes in it here and there."""
    c = Canvas(32, 32)
    c.rect(0, 0, 32, 32, KING_PUPIL)
    paint_where(c, [(0, 0, 32, 32)], KING_HAIR, lambda x, y: (x * 7 + y * 11 + x * y) % 5 < 2)
    for x, y in ((5, 6), (20, 3), (13, 17), (27, 21), (4, 26)):
        c.rect(x, y, x + 3, y + 1, KING_GLOW)
        c.put(x + 1, y, KING_PUPIL)
    return c


def still_silver():
    """An arrowhead of still silver in flight, three wide and nine long: a bright edge, a grey one, and a dull shank."""
    c = Canvas(16, 16)
    c.rect(0, 0, 1, 9, BALANCE_EDGE)
    c.rect(1, 0, 2, 9, WANDENREICH_SILVER)
    c.rect(2, 0, 3, 9, BALANCE_STEEL)
    c.rect(0, 7, 3, 9, KING_FOLD)
    return c


def still_silver_icon():
    """The arrowhead, on a slant, with a drop of what it was cut out of."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            along, across = (x + 15 - y) / 2, (x - 15 + y) / 2
            if 3 <= along <= 13 and abs(across) <= (13 - along) * 0.62 and abs(across) <= 3.2:
                c.put(x, y, BALANCE_EDGE if across < -0.4 else BALANCE_STEEL if across < 0.6 else WANDENREICH_SILVER)
            elif 1 <= along < 3 and abs(across) <= 1:
                c.put(x, y, KING_FOLD)
    return c


def sternritter_darts():
    """What the Sternritter throw: Bambietta's sphere at 0, 0, bright at heart in a blue rim, Äs Nödt's thorn at 8, 0, and
    Candice's crooked javelin at 10, 0, Askin's Gift Ball at 0, 8, the bullet of Gremmy's guns at 13, 0 and
    Pernida's arrow at 13, 4."""
    c = Canvas(16, 16)
    for y in range(8):
        for x in range(8):
            d2 = (x - 3.5) ** 2 + (y - 3.5) ** 2
            c.put(x, y, EXPLODE_HEART if d2 <= 7 else EXPLODE_RIM)
    c.rect(8, 0, 10, 14, THORN_RIM)
    c.rect(8, 2, 9, 11, THORN_HEART)
    for y in range(16):
        c.rect(10, y, 13, y + 1, BOLT_RIM)
        c.put(10 + (1, 1, 2, 2, 1, 0, 0, 1)[y % 8], y, BOLT_HEART)
    for y in range(8):
        for x in range(8):
            d2, shine = (x - 3.5) ** 2 + (y - 3.5) ** 2, (x - 2.5) ** 2 + (y - 2.5) ** 2
            c.put(x, 8 + y, GIFT_LIGHT if shine <= 3 else GIFT_DARK if d2 <= 13 else GIFT_RIM)
    c.rect(13, 0, 15, 4, METEOR_GLOW)
    c.rect(13, 0, 15, 1, WANDENREICH_WHITE)
    for y in range(4, 16):
        c.rect(13, y, 16, y + 1, NERVE_DARK)
        c.put(13 + (1, 2, 1, 0)[y % 4], y, NERVE_LIGHT)
    c.rect(14, 4, 15, 6, NERVE_CORE)
    return c


def duty_shinigami():
    """The skin a Shinigami on duty wears under its Shihakushō, in the player skin layout with wide arms: warm skin on
    the head, body, arms and legs, short dark hair over the top, back and sides of the head and two rows down the face,
    and two dark eyes beneath. Every overlay layer (hat, jacket, sleeves, trousers) stays clear: the renderer draws the
    Shihakushō and the blade at the hip over it."""
    c = Canvas(64, 64)
    # Head, body, right arm, left arm, right leg, left leg: where each net starts, and the box's size.
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4),
                          (0, 16, 4, 12, 4), (16, 48, 4, 12, 4)):
        box(c, u, v, w, h, d, DUTY_SKIN)
    c.rect(8, 0, 16, 8, DUTY_HAIR)        # the top of the head
    c.rect(0, 8, 8, 16, DUTY_HAIR)        # its right side
    c.rect(16, 8, 32, 16, DUTY_HAIR)      # its left side and back
    c.rect(8, 8, 16, 10, DUTY_HAIR)       # the fringe, two rows down the face
    c.rect(9, 12, 11, 13, VOID)           # the eyes, two pixels wide, either side of the middle
    c.rect(13, 12, 15, 13, VOID)
    return c


def division_officer(face, *hair):
    """A skin a division's officer wears under his Shihakushō, one of four: the Shinigami on duty's in another skin and hair
    colour, with this more hair on its face, each a rectangle in its hair's colour."""
    base = recoloured(duty_shinigami, {DUTY_SKIN: OFFICER_SKINS[face], DUTY_HAIR: OFFICER_HAIR[face]})

    def draw():
        c = base()
        for rect in hair:
            c.rect(*rect, OFFICER_HAIR[face])
        return c
    draw.__name__ = "division_officer(%d)" % face
    return draw


def yamamoto():
    """The skin the Captain-Commander wears under his Shihakushō and haori, in the player skin layout with wide arms:
    weathered skin all over and no hair on the crown, two scars that cross there, one of them on down the forehead, white
    brows that droop at their ends, dark eyes, and a white beard round the mouth, jaw and chin, whose length is
    yamamoto_beard's. Every overlay layer stays clear."""
    c = recoloured(duty_shinigami, {DUTY_SKIN: YAMAMOTO_SKIN, DUTY_HAIR: YAMAMOTO_SKIN})()
    line(c, 10, 2, 13, 9, YAMAMOTO_SCAR)
    line(c, 14, 3, 10, 7, YAMAMOTO_SCAR)
    for rect in ((9, 11, 11, 12), (13, 11, 15, 12), (8, 12, 9, 14), (15, 12, 16, 14),    # the brows
                 (10, 13, 14, 14), (8, 14, 16, 16), (16, 4, 24, 8),    # the moustache, the chin, and under it
                 (5, 14, 8, 16), (16, 14, 19, 16)):                    # the jaw, to either side
        c.rect(*rect, YAMAMOTO_BEARD)
    return c


def yamamoto_beard():
    """What hangs of his beard: BeardLayer's three locks, one under another, white with grey strands down them."""
    c = Canvas(16, 16)
    for v, w, h in ((0, 6, 4), (5, 4, 4), (10, 2, 3)):
        box(c, 0, v, w, h, 1, YAMAMOTO_BEARD)
        for x in range(1, 2 * (w + 1), 3):
            c.rect(x, v + 1, x + 1, v + 1 + h, YAMAMOTO_STRAND)
    return c


def kyoraku():
    """The skin Shunsui Kyōraku wears under his Shihakushō and haori: the Shinigami on duty's in his colours, with brown hair
    down each cheek, stubble round the mouth and jaw, and on the hat layer a wide straw hat over the crown and the top two
    rows, its brim darker beneath. The other overlays stay clear."""
    c = recoloured(duty_shinigami, {DUTY_SKIN: KYORAKU_SKIN, DUTY_HAIR: KYORAKU_HAIR})()
    for rect in ((8, 10, 9, 15), (15, 10, 16, 15), (10, 13, 14, 14), (9, 15, 15, 16)):
        c.rect(*rect, KYORAKU_HAIR)
    top, _, *sides = faces(32, 0, 8, 8, 8)
    c.rect(*top, STRAW)
    for x0, y0, x1, _ in sides:
        c.rect(x0, y0, x1, y0 + 2, STRAW)
        c.rect(x0, y0 + 2, x1, y0 + 3, STRAW_DARK)
    return c


def ukitake():
    """The skin Jūshirō Ukitake wears under his Shihakushō and haori: the Shinigami on duty's in his colours, with white hair
    down each cheek to the chin, one lock of it over the brow, and darker brows. Every overlay layer stays clear."""
    c = recoloured(duty_shinigami, {DUTY_SKIN: UKITAKE_SKIN, DUTY_HAIR: UKITAKE_HAIR})()
    c.rect(9, 11, 11, 12, UKITAKE_BROW)
    c.rect(13, 11, 15, 12, UKITAKE_BROW)
    for rect in ((8, 10, 9, 16), (15, 10, 16, 16), (11, 10, 12, 12)):
        c.rect(*rect, UKITAKE_HAIR)
    return c


def captain_body(look, deep=4):
    """What those who lead the divisions share: royal_body's, in their own skin, hair and eyes, with hair over the crown this
    deep (at 64, 0)."""
    skin, hair, shine, eye = look
    c = royal_body(skin, hair)
    c.put(10, 12, eye)
    c.put(13, 12, eye)
    c.rect(8, 8, 16, 10, hair)
    hair_net(c, (64, 0, 9, deep, 9), hair, shine, 3)
    return c


def captain_yamamoto():
    """Yamamoto as he fights: yamamoto's face, and yamamoto_beard's three locks (at 64, 0)."""
    c = royal_body(YAMAMOTO_SKIN, None)
    line(c, 10, 2, 13, 9, YAMAMOTO_SCAR)
    line(c, 14, 3, 10, 7, YAMAMOTO_SCAR)
    for rect in ((9, 11, 11, 12), (13, 11, 15, 12), (8, 12, 9, 14), (15, 12, 16, 14), (10, 13, 14, 14), (8, 14, 16, 16),
                 (16, 4, 24, 8), (5, 14, 8, 16), (16, 14, 19, 16)):
        c.rect(*rect, YAMAMOTO_BEARD)
    for v, w, h in ((0, 6, 4), (5, 4, 4), (10, 2, 3)):
        box(c, 64, v, w, h, 1, YAMAMOTO_BEARD)
        for x in range(1, 2 * (w + 1), 3):
            c.rect(64 + x, v + 1, 64 + x + 1, v + 1 + h, YAMAMOTO_STRAND)
    return c


def soi_fon():
    """Soi Fon: short dark blue hair, and two plaits wrapped in white (at 64, 16) with a gold ring on each (at 70, 16)."""
    c = captain_body(SOI_FON_LOOK)
    box(c, 64, 16, 1, 14, 1, CAPTAIN_WHITE)
    paint_where(c, faces(64, 16, 1, 14, 1)[2:], CAPTAIN_WHITE_SHADE, lambda x, y: (x + y) % 3 == 0)
    box(c, 70, 16, 3, 3, 1, CAPTAIN_GOLD)
    c.rect(72, 18, 73, 19, CLEAR)
    c.rect(76, 18, 77, 19, CLEAR)
    c.rect(9, 11, 11, 12, SOI_FON_LOOK[1])
    c.rect(13, 11, 15, 12, SOI_FON_LOOK[1])
    return c


def kira():
    """Izuru Kira: fair hair with one long lock over his left eye (at 64, 16), and a sad mouth."""
    c = captain_body(KIRA_LOOK)
    hair_net(c, (64, 16, 4, 7, 1), KIRA_LOOK[1], KIRA_LOOK[2], 2)
    c.rect(66, 23, 69, 24, CLEAR)
    c.rect(11, 14, 13, 15, SCAR)
    return c


def unohana():
    """Retsu Unohana: black hair drawn forward past her cheeks (at 64, 16) into one plait (at 64, 30), and a small smile."""
    c = captain_body(UNOHANA_LOOK)
    sides = (64, 16, 10, 5, 7)
    hair_net(c, sides, UNOHANA_LOOK[1], UNOHANA_LOOK[2], 3)
    x0, y0, x1, y1 = faces(*sides)[3]
    c.rect(x0 + 2, y0, x1 - 2, y1, CLEAR)
    for i in (0, 1):
        c.rect(*faces(*sides)[i], CLEAR)
    plait = (64, 30, 3, 11, 2)
    box(c, *plait, UNOHANA_LOOK[1])
    paint_where(c, faces(*plait)[2:], UNOHANA_LOOK[2], lambda x, y: (x + 2 * y) % 5 == 0)
    c.rect(11, 14, 13, 15, SCAR)
    return c


def hinamori():
    """Momo Hinamori: brown hair in a bun (at 64, 16) wrapped in a white cloth."""
    c = captain_body(HINAMORI_LOOK)
    bun = (64, 16, 4, 4, 3)
    box(c, *bun, CAPTAIN_WHITE)
    paint_where(c, faces(*bun)[2:], rgb(168, 190, 220), lambda x, y: y == 22)
    paint_where(c, faces(*bun), CAPTAIN_WHITE_SHADE, lambda x, y: (x + y) % 4 == 0 and y < 21)
    c.rect(8, 10, 9, 13, HINAMORI_LOOK[1])
    c.rect(15, 10, 16, 13, HINAMORI_LOOK[1])
    c.rect(11, 14, 13, 15, rgb(206, 128, 116))
    return c


def byakuya():
    """Byakuya Kuchiki: long black hair (at 64, 16) with strands between his eyes, the white Kenseikan (at 64, 30 and 80, 30),
    and a scarf of pale silk (at 64, 42) with its tail down his back (at 100, 42)."""
    c = captain_body(BYAKUYA_LOOK)
    hair_net(c, (64, 16, 9, 9, 2), BYAKUYA_LOOK[1], BYAKUYA_LOOK[2], 3)
    c.rect(11, 10, 12, 13, BYAKUYA_LOOK[1])
    c.rect(8, 10, 9, 15, BYAKUYA_LOOK[1])
    c.rect(15, 10, 16, 15, BYAKUYA_LOOK[1])
    for part in ((64, 30, 1, 2, 7), (80, 30, 1, 5, 2)):
        box(c, *part, CAPTAIN_WHITE)
        paint_where(c, faces(*part)[2:], CAPTAIN_WHITE_SHADE, lambda x, y: (x + y) % 4 == 0)
    for part in ((64, 42, 11, 3, 7), (100, 42, 4, 12, 1)):
        box(c, *part, rgb(226, 236, 232))
        paint_where(c, faces(*part)[2:], rgb(186, 206, 204), lambda x, y: (x + 2 * y) % 5 == 0)
    c.rect(11, 14, 13, 15, SCAR)
    return c


def komamura():
    """Sajin Komamura: a wolf's brown fur and yellow eyes, its muzzle (at 64, 0 and 82, 0), ears (at 64, 8), ruff (at 64, 16)
    and tail (at 64, 32), and iron plates for his shoulders (at 64, 46)."""
    c = royal_body(WOLF_FUR, None)
    mottle(c, 0, 0, 32, 16, WOLF_DARK, 5)
    c.rect(8, 11, 16, 12, WOLF_DARK)
    for white, iris in ((9, 10), (14, 13)):
        c.put(white, 12, WOLF_EYE)
        c.put(iris, 12, VOID)
    c.rect(9, 13, 15, 16, WOLF_LIGHT)
    muzzle = (64, 0, 4, 3, 4)
    box(c, *muzzle, WOLF_LIGHT)
    c.rect(*faces(*muzzle)[0], WOLF_FUR)
    x0, y0, x1, y1 = faces(*muzzle)[3]
    c.rect(x0 + 1, y0, x1 - 1, y0 + 1, VOID)
    c.rect(x0, y1 - 1, x1, y1, WOLF_DARK)
    box(c, 82, 0, 3, 1, 3, WOLF_LIGHT)
    box(c, 64, 8, 3, 3, 1, WOLF_FUR)
    c.rect(66, 10, 67, 12, WOLF_LIGHT)
    ruff, tail, plate = (64, 16, 10, 9, 6), (64, 32, 3, 3, 10), (64, 46, 7, 4, 7)
    for part in (ruff, tail):
        box(c, *part, WOLF_FUR)
        mottle(c, part[0], part[1], part[0] + 2 * (part[2] + part[4]), part[1] + part[3] + part[4], WOLF_DARK, 4)
    c.rect(*faces(*ruff)[1], CLEAR)
    c.rect(*faces(*tail)[5], WOLF_LIGHT)
    box(c, *plate, CAPTAIN_IRON)
    paint_where(c, faces(*plate)[2:], rgb(138, 146, 164), lambda x, y: y == 53)
    paint_where(c, faces(*plate)[2:], rgb(60, 64, 78), lambda x, y: y == 56)
    c.rect(*faces(*plate)[1], CLEAR)
    return c


def captain_kyoraku():
    """Shunsui Kyōraku in his own colours: stubble, a wide straw hat (at 64, 0 and 64, 16), a tail of brown hair (at 64, 28), and
    a pink kimono with flowers, open down his front (at 0, 64)."""
    c = royal_body(KYORAKU_SKIN, KYORAKU_HAIR)
    for rect in ((8, 8, 16, 10), (8, 10, 9, 15), (15, 10, 16, 15), (10, 13, 14, 14), (9, 15, 15, 16)):
        c.rect(*rect, KYORAKU_HAIR)
    c.put(10, 12, KYORAKU_LOOK[3])
    c.put(13, 12, KYORAKU_LOOK[3])
    brim, crown = (64, 0, 14, 1, 14), (64, 16, 7, 3, 7)
    for part in (brim, crown):
        box(c, *part, STRAW)
        paint_where(c, faces(*part), STRAW_DARK, lambda x, y: (x + y) % 3 == 0)
    c.rect(*faces(*brim)[1], STRAW_DARK)
    hair_net(c, (64, 28, 2, 8, 2), KYORAKU_HAIR, KYORAKU_LOOK[2], 2)
    kimono = (0, 64, 11, 18, 7)
    box(c, *kimono, KIMONO_PINK)
    for x0, y0, x1, y1 in faces(*kimono)[2:]:
        for i, y in enumerate(range(y0 + 2, y1 - 2, 4)):
            for x in range(x0 + 1 + 3 * (i % 2), x1 - 1, 6):
                c.put(x, y, KIMONO_FLOWER)
                c.put(x + 1, y, KIMONO_FLOWER)
                c.put(x, y + 1, KIMONO_FLOWER)
        c.rect(x0, y1 - 1, x1, y1, KIMONO_LINING)
    x0, y0, x1, y1 = faces(*kimono)[3]
    c.rect(x0 + 2, y0, x1 - 2, y1, CLEAR)
    c.rect(x0 + 2, y0, x0 + 3, y1, KIMONO_LINING)
    c.rect(x1 - 3, y0, x1 - 2, y1, KIMONO_LINING)
    c.rect(*faces(*kimono)[1], CLEAR)
    return c


def hisagi():
    """Shūhei Hisagi: black hair on end (its points at 64, 14), three scars down his right eye, a blue band across his nose and
    left cheek, and a 69 on that cheek."""
    c = captain_body(HISAGI_LOOK)
    hair_net(c, (64, 14, 2, 4, 2), HISAGI_LOOK[1], HISAGI_LOOK[2], 3)
    for y in range(10, 16):
        if y != 12:
            c.put(9, y, SCAR)
            c.put(11, y, SCAR)
    c.rect(12, 13, 16, 14, FACE_BAND)
    c.rect(16, 13, 19, 14, FACE_BAND)
    c.rect(13, 14, 15, 16, FACE_INK)
    c.put(14, 14, HISAGI_LOOK[0])
    c.put(13, 15, HISAGI_LOOK[0])
    return c


def hitsugaya():
    """Tōshirō Hitsugaya: white hair on end (its points at 64, 14), dark brows drawn together, and sea-green eyes."""
    c = captain_body(HITSUGAYA_LOOK)
    hair_net(c, (64, 14, 3, 5, 3), HITSUGAYA_LOOK[1], HITSUGAYA_LOOK[2], 2)
    c.rect(9, 11, 11, 12, HITSUGAYA_LOOK[2])
    c.rect(13, 11, 15, 12, HITSUGAYA_LOOK[2])
    c.rect(9, 9, 11, 10, HITSUGAYA_LOOK[0])
    c.rect(13, 9, 15, 10, HITSUGAYA_LOOK[0])
    c.rect(11, 14, 13, 15, SCAR)
    return c


def zaraki(patch=True):
    """Kenpachi Zaraki: black spikes of hair (at 64, 14) with a bell on each (at 74, 14), a patch over his right eye unless he has
    taken it off, a long scar down the left of his face, and a grin."""
    c = captain_body(ZARAKI_LOOK, 3)
    hair_net(c, (64, 14, 2, 7, 2), ZARAKI_LOOK[1], ZARAKI_LOOK[2], 2)
    box(c, 74, 14, 2, 2, 2, CAPTAIN_GOLD)
    c.rect(8, 8, 16, 9, ZARAKI_LOOK[1])
    c.rect(8, 9, 16, 10, ZARAKI_LOOK[0])
    if patch:
        c.rect(8, 11, 11, 14, VOID)
        c.rect(11, 10, 16, 11, VOID)
    else:
        # Both eyes, and they shine.
        c.rect(9, 12, 11, 13, rgb(246, 224, 74))
        c.rect(13, 12, 15, 13, rgb(246, 224, 74))
    for y in range(9, 16):
        c.put(14 if y < 13 else 15, y, SCAR) if y != 12 else None
    c.rect(10, 14, 14, 15, WHITE)
    c.put(9, 14, SCAR)
    c.put(14, 13, SCAR)
    return c


def mayuri():
    """Mayuri Kurotsuchi: a face painted white, black about the eyes, golden eyes and golden teeth, a dark headdress trimmed with
    gold (at 64, 0) with a flap over each ear (at 64, 14), and a gold stick of a beard (at 64, 28)."""
    c = royal_body(MAYURI_LOOK[0], MAYURI_LOOK[1])
    c.rect(8, 11, 11, 14, VOID)
    c.rect(13, 11, 16, 14, VOID)
    c.rect(11, 8, 13, 13, VOID)
    for x in (9, 10, 13, 14):
        c.put(x, 12, MAYURI_LOOK[3])
    c.rect(10, 14, 14, 15, CAPTAIN_GOLD)
    dress = (64, 0, 10, 4, 10)
    box(c, *dress, MAYURI_LOOK[1])
    paint_where(c, faces(*dress)[2:], CAPTAIN_GOLD, lambda x, y: y == 13)
    paint_where(c, faces(*dress)[2:], MAYURI_LOOK[2], lambda x, y: x % 3 == 0 and y < 13)
    flap = (64, 14, 2, 8, 5)
    box(c, *flap, MAYURI_LOOK[1])
    paint_where(c, faces(*flap)[2:], CAPTAIN_GOLD, lambda x, y: y in (19, 26))
    box(c, 64, 28, 2, 4, 1, CAPTAIN_GOLD)
    return c


def captain_ukitake():
    """Jūshirō Ukitake: long white hair (at 64, 16), darker brows, and a kind mouth."""
    c = captain_body(UKITAKE_LOOK)
    hair_net(c, (64, 16, 9, 14, 2), UKITAKE_HAIR, UKITAKE_SHINE, 3)
    c.rect(9, 11, 11, 12, UKITAKE_BROW)
    c.rect(13, 11, 15, 12, UKITAKE_BROW)
    for rect in ((8, 10, 9, 16), (15, 10, 16, 16), (11, 10, 12, 12)):
        c.rect(*rect, UKITAKE_HAIR)
    c.rect(11, 14, 13, 15, SCAR)
    return c


def royal_body(skin, hair):
    """What the five of the Royal Guard share, in the player skin layout with wide arms at the left of a sheet of 128 by 96: a
    face with two dark eyes and hair over the scalp, a black Shihakushō with a white collar, bare hands, and white tabi in
    straw sandals."""
    c = Canvas(128, 96)
    box(c, 0, 0, 8, 8, 8, skin)
    if hair:
        c.rect(8, 0, 16, 8, hair)
        c.rect(0, 8, 8, 13, hair)
        c.rect(16, 8, 24, 13, hair)
        c.rect(24, 8, 32, 15, hair)
    for x in (9, 13):
        c.put(x if x == 9 else x + 1, 12, HAORI_WHITE)
        c.put(x + 1 if x == 9 else x, 12, VOID)
    box(c, 16, 16, 8, 12, 4, INK_ROBE)
    for u, v in ((40, 16), (32, 48)):
        box(c, u, v, 4, 12, 4, INK_ROBE)
        c.rect(u, v + 13, u + 16, v + 16, skin)
        c.rect(u + 8, v, u + 12, v + 4, skin)
        c.rect(u, v + 12, u + 16, v + 13, INK_FOLD)
    for u, v in ((0, 16), (16, 48)):
        box(c, u, v, 4, 12, 4, INK_ROBE)
        for x in range(u + 1, u + 16, 3):
            c.rect(x, v + 4, x + 1, v + 14, INK_FOLD)
        c.rect(u, v + 14, u + 16, v + 15, HAORI_WHITE)
        c.rect(u, v + 15, u + 16, v + 16, STRAW)
        c.rect(u + 8, v, u + 12, v + 4, STRAW)
    # The collar, crossed at the throat, and a white sash.
    for y in range(20, 25):
        c.put(21 + (y - 20) // 2, y, HAORI_WHITE)
        c.put(26 - (y - 20) // 2, y, HAORI_WHITE)
    c.rect(16, 28, 40, 30, HAORI_FOLD)
    return c


def hair_net(c, part, hair, shine, every=4):
    """A box of hair with light down its strands."""
    box(c, *part, hair)
    for x0, y0, x1, y1 in faces(*part):
        paint_where(c, [(x0, y0, x1, y1)], shine, lambda x, y: x % every == 1 and (y + x) % 7 < 4)


def kirinji():
    """Tenjirō Kirinji: a black pompadour with a blue light on it (its own boxes at 64, 0 to 64, 34), thick brows, a stick in his
    mouth (at 100, 0), and a haori cut down to a short white jacket, open over a bare chest and a white belly band."""
    c = royal_body(KIRINJI_SKIN, KIRINJI_HAIR)
    for part in ((64, 0, 9, 4, 9), (64, 16, 7, 6, 11), (64, 34, 8, 5, 2)):
        hair_net(c, part, KIRINJI_HAIR, KIRINJI_SHINE)
    c.rect(8, 8, 16, 10, KIRINJI_HAIR)
    c.rect(9, 11, 11, 12, KIRINJI_HAIR)
    c.rect(13, 11, 15, 12, KIRINJI_HAIR)
    c.rect(100, 0, 108, 4, STRAW)
    c.rect(22, 20, 26, 27, KIRINJI_SKIN)
    c.rect(16, 27, 40, 31, HAORI_WHITE)
    c.rect(16, 28, 40, 29, HAORI_FOLD)
    # The jacket, on its overlay: to the ribs, open before, with sleeves to the elbow.
    for x0, y0, x1, y1 in faces(16, 32, 8, 12, 4)[2:]:
        c.rect(x0, y0, x1, y0 + 8, HAORI_WHITE)
        c.rect(x0, y0 + 7, x1, y0 + 8, HAORI_FOLD)
    c.rect(20, 32, 28, 36, HAORI_WHITE)
    c.rect(22, 36, 26, 44, CLEAR)
    for u, v in ((40, 32), (48, 48)):
        c.rect(u + 4, v, u + 8, v + 4, HAORI_WHITE)
        c.rect(u, v + 4, u + 16, v + 10, HAORI_WHITE)
        c.rect(u, v + 9, u + 16, v + 10, HAORI_FOLD)
    return c


def hikifune():
    """Kirio Hikifune: pink hair in a bun with a pin through it (at 64, 42 and 88, 42), round red cheeks (at 64, 28), and a white
    apron over a robe as wide as she is (at 64, 0 and 0, 64)."""
    c = royal_body(HIKIFUNE_SKIN, HIKIFUNE_HAIR)
    c.rect(8, 8, 16, 10, HIKIFUNE_HAIR)
    c.rect(8, 10, 10, 11, HIKIFUNE_HAIR)
    c.rect(14, 10, 16, 11, HIKIFUNE_HAIR)
    hair_net(c, (64, 42, 5, 5, 5), HIKIFUNE_HAIR, HIKIFUNE_SHINE)
    box(c, 88, 42, 10, 1, 1, REIOKYU_GOLD)
    jowl = (64, 28, 9, 4, 8)
    box(c, *jowl, HIKIFUNE_SKIN)
    x0, y0, x1, _ = faces(*jowl)[3]
    c.rect(x0, y0 + 1, x0 + 2, y0 + 3, HIKIFUNE_CHEEK)
    c.rect(x1 - 2, y0 + 1, x1, y0 + 3, HIKIFUNE_CHEEK)
    c.rect(x0 + 3, y0 + 1, x1 - 3, y0 + 2, SENJUMARU_LIP)
    # The eyes, over the cheeks, closed with laughter.
    c.rect(8, 11, 16, 13, HIKIFUNE_SKIN)
    c.rect(9, 11, 11, 12, VOID)
    c.rect(13, 11, 15, 12, VOID)
    x0, y0, x1, y1 = faces(*jowl)[5]
    c.rect(x0, y0, x1, y1, HIKIFUNE_HAIR)
    belly, skirt = (64, 0, 15, 13, 13), (0, 64, 14, 8, 12)
    box(c, *belly, INK_ROBE)
    box(c, *skirt, INK_ROBE)
    for x0, y0, x1, y1 in faces(*skirt)[2:]:
        for x in range(x0 + 1, x1, 4):
            c.rect(x, y0, x + 1, y1, INK_FOLD)
    x0, y0, x1, y1 = faces(*belly)[3]
    c.rect(x0 + 2, y0 + 2, x1 - 2, y1, APRON)
    for x in (x0 + 2, x1 - 4):
        c.rect(x, y0, x + 2, y0 + 2, APRON)
    c.rect(x0 + 5, y0 + 6, x1 - 5, y0 + 9, APRON_FOLD)
    for x0, y0, x1, y1 in (faces(*belly)[2], faces(*belly)[4], faces(*belly)[5]):
        c.rect(x0, y0 + 7, x1, y0 + 9, APRON)
    x0, y0, x1, y1 = faces(*skirt)[3]
    c.rect(x0 + 1, y0, x1 - 1, y1 - 2, APRON)
    c.rect(x0 + 1, y1 - 3, x1 - 1, y1 - 2, APRON_FOLD)
    return c


def nimaiya():
    """Ōetsu Nimaiya: hair on end (at 64, 4), dark glasses in a gold frame (at 64, 0), a beard on his chin, and a long quilted
    coat (at 64, 16) with a collar of fur (at 64, 42) over a bare chest."""
    c = royal_body(NIMAIYA_SKIN, NIMAIYA_HAIR)
    hair_net(c, (64, 4, 5, 3, 8), NIMAIYA_HAIR, INK_FOLD, 3)
    c.rect(8, 8, 16, 9, NIMAIYA_HAIR)
    c.rect(11, 15, 13, 16, NIMAIYA_HAIR)
    c.rect(10, 14, 14, 15, HAORI_WHITE)
    c.rect(64, 0, 84, 3, REIOKYU_GOLD)
    c.rect(65, 1, 69, 3, NIMAIYA_LENS)
    c.rect(70, 1, 74, 3, NIMAIYA_LENS)
    c.rect(22, 20, 26, 26, NIMAIYA_SKIN)
    coat, collar = (64, 16, 10, 18, 6), (64, 42, 11, 3, 7)
    box(c, *coat, PUFFER)
    for x0, y0, x1, y1 in faces(*coat)[2:]:
        for y in range(y0, y1, 4):
            c.rect(x0, y, x1, y + 1, PUFFER_LIT)
            c.rect(x0, y + 3, x1, min(y + 4, y1), PUFFER_SEAM)
    x0, y0, x1, y1 = faces(*coat)[3]
    c.rect(x0 + 3, y0, x1 - 3, y1, CLEAR)
    c.rect(*faces(*coat)[1], CLEAR)
    box(c, *collar, FUR)
    mottle(c, 64, 42, 100, 52, FUR_SHADE, 3)
    for u, v in ((40, 32), (48, 48)):
        c.rect(u + 4, v, u + 8, v + 4, PUFFER)
        c.rect(u, v + 4, u + 16, v + 14, PUFFER)
        for y in range(v + 4, v + 14, 4):
            c.rect(u, y, u + 16, y + 1, PUFFER_LIT)
            c.rect(u, y + 3, u + 16, min(y + 4, v + 14), PUFFER_SEAM)
        c.rect(u, v + 13, u + 16, v + 14, FUR)
    return c


def senjumaru():
    """Senjumaru Shutara: long black hair (at 64, 0 and 88, 0) under a crescent of gold (at 102, 0), red lips, layers of white
    robe to the ground (at 0, 64 and 64, 24), and arms of golden bone (at 100, 20)."""
    c = royal_body(SENJUMARU_SKIN, KIRINJI_HAIR)
    for part in ((64, 0, 9, 20, 2), (88, 0, 1, 13, 5)):
        hair_net(c, part, KIRINJI_HAIR, INK_FOLD, 5)
    c.rect(8, 8, 16, 11, KIRINJI_HAIR)
    c.rect(11, 9, 13, 11, SENJUMARU_SKIN)
    c.rect(9, 11, 11, 12, KIRINJI_HAIR)
    c.rect(13, 11, 15, 12, KIRINJI_HAIR)
    c.rect(11, 14, 13, 15, SENJUMARU_LIP)
    c.rect(102, 0, 114, 9, REIOKYU_GOLD)
    c.rect(102, 0, 114, 1, REIOKYU_GOLD_LIT)
    for u in (100, 106):
        box(c, u, 20, 1, 9, 1, REIOKYU_GOLD_LIT)
        c.rect(u, 24, u + 4, 25, REIOKYU_GOLD)
    box(c, 112, 20, 2, 2, 1, REIOKYU_GOLD_LIT)
    robe, collar = (0, 64, 12, 15, 8), (64, 24, 10, 4, 6)
    box(c, *robe, HAORI_WHITE)
    for x0, y0, x1, y1 in faces(*robe)[2:]:
        for x in range(x0 + 2, x1, 5):
            c.rect(x, y0 + 2, x + 1, y1 - 1, HAORI_FOLD)
        c.rect(x0, y1 - 2, x1, y1 - 1, REIOKYU_GOLD)
        c.rect(x0, y0, x1, y0 + 2, INK_ROBE)
    box(c, *collar, HAORI_WHITE)
    for x0, y0, x1, y1 in faces(*collar)[2:]:
        c.rect(x0, y1 - 1, x1, y1, REIOKYU_GOLD)
    for u, v in ((40, 32), (48, 48)):
        c.rect(u + 4, v, u + 8, v + 4, HAORI_WHITE)
        c.rect(u, v + 4, u + 16, v + 14, HAORI_WHITE)
        c.rect(u, v + 13, u + 16, v + 14, REIOKYU_GOLD)
        for x in range(u + 1, u + 16, 4):
            c.rect(x, v + 6, x + 1, v + 13, HAORI_FOLD)
    return c


def ichibe():
    """Ichibē Hyōsube: a bald crown, thick black brows, a great black beard (at 64, 0), a string of red beads (at 64, 14), a robe over his
    belly (at 64, 20) under a white haori, and his brush (its handle at 110, 0, its cap at 100, 40, its tip at 100, 46)."""
    c = royal_body(ICHIBE_SKIN, None)
    c.rect(8, 0, 16, 8, ICHIBE_SCALP)
    c.rect(8, 10, 11, 12, VOID)
    c.rect(13, 10, 16, 12, VOID)
    c.rect(8, 12, 16, 13, ICHIBE_SKIN)
    for x in (9, 14):
        c.put(x, 12, HAORI_WHITE)
        c.put(x + (1 if x == 9 else -1), 12, VOID)
    for x0 in (5, 16):
        c.rect(x0, 11, x0 + 3, 16, VOID)
    hair_net(c, (64, 0, 10, 8, 4), VOID, INK_FOLD, 3)
    x0, y0, x1, _ = faces(64, 0, 10, 8, 4)[3]
    c.rect(x0 + 3, y0 + 1, x1 - 3, y0 + 2, HAORI_WHITE)
    box(c, 64, 14, 2, 2, 2, BEAD)
    for x0, y0, x1, y1 in faces(64, 14, 2, 2, 2):
        c.put(x0, y0, BEAD_LIT)
        c.put(x1 - 1, y1 - 1, BEAD_SHADE)
    belly = (64, 20, 10, 13, 7)
    box(c, *belly, HAORI_WHITE)
    x0, y0, x1, y1 = faces(*belly)[3]
    c.rect(x0 + 2, y0, x1 - 2, y1, INK_ROBE)
    c.rect(x0 + 2, y0 + 8, x1 - 2, y0 + 10, HAORI_FOLD)
    for x0, y0, x1, y1 in (faces(*belly)[2], faces(*belly)[4], faces(*belly)[5]):
        for x in range(x0 + 1, x1, 4):
            c.rect(x, y0 + 3, x + 1, y1, HAORI_FOLD)
    for u, v in ((40, 32), (48, 48)):
        c.rect(u + 4, v, u + 8, v + 4, HAORI_WHITE)
        c.rect(u, v + 4, u + 16, v + 13, HAORI_WHITE)
        c.rect(u, v + 12, u + 16, v + 13, HAORI_FOLD)
    box(c, 110, 0, 1, 26, 1, STRAW)
    box(c, 100, 40, 2, 2, 2, BEAD)
    box(c, 100, 46, 3, 6, 3, VOID)
    c.rect(100, 49, 112, 50, REIOKYU_GOLD)
    return c


def street_body(skin, hair, eye, shirt, trousers, fold, shoe):
    """What the seven of Xcution share, in the player skin layout with wide arms at the left of a sheet of 128 by 96: a face with
    two eyes and hair over the scalp, a shirt with sleeves to the wrist, bare hands, trousers with folds, and shoes."""
    c = Canvas(128, 96)
    box(c, 0, 0, 8, 8, 8, skin)
    c.rect(8, 0, 16, 8, hair)
    c.rect(0, 8, 8, 13, hair)
    c.rect(16, 8, 24, 13, hair)
    c.rect(24, 8, 32, 15, hair)
    for white, iris in ((9, 10), (14, 13)):
        c.put(white, 12, WHITE)
        c.put(iris, 12, eye)
    box(c, 16, 16, 8, 12, 4, shirt)
    for u, v in ((40, 16), (32, 48)):
        box(c, u, v, 4, 12, 4, shirt)
        c.rect(u, v + 14, u + 16, v + 16, skin)
        c.rect(u + 8, v, u + 12, v + 4, skin)
    for u, v in ((0, 16), (16, 48)):
        box(c, u, v, 4, 12, 4, trousers)
        for x in range(u + 1, u + 16, 4):
            c.rect(x, v + 5, x + 1, v + 13, fold)
        c.rect(u, v + 14, u + 16, v + 16, shoe)
        c.rect(u + 8, v, u + 12, v + 4, shoe)
    c.rect(16, 30, 40, 32, trousers)
    return c


def ginjo():
    """Kūgo Ginjō: black hair combed back (at 64, 0 and 64, 14), heavy brows, stubble, a long dark coat (at 64, 22), open over a
    red shirt cut low, and a cross of silver (at 100, 0)."""
    c = street_body(GINJO_SKIN, GINJO_HAIR, VOID, GINJO_SHIRT, INK_ROBE, INK_FOLD, SHOE)
    for part in ((64, 0, 9, 4, 9), (64, 14, 8, 5, 2)):
        hair_net(c, part, GINJO_HAIR, GINJO_SHINE, 3)
    c.rect(9, 11, 11, 12, GINJO_HAIR)
    c.rect(13, 11, 15, 12, GINJO_HAIR)
    paint_where(c, [(8, 14, 16, 16)], GINJO_STUBBLE, lambda x, y: (x + y) % 2 == 0 or y == 15)
    c.rect(11, 14, 13, 15, rgb(176, 122, 100))
    for y in range(20, 25):
        c.rect(22 + (y - 20) // 2, y, 26 - (y - 20) // 2, y + 1, GINJO_SKIN)
    coat = (64, 22, 10, 19, 6)
    box(c, *coat, GINJO_COAT)
    paint_where(c, faces(*coat)[2:], GINJO_COAT_LIT, lambda x, y: x % 5 == 2 and y > 34)
    x0, y0, x1, y1 = faces(*coat)[3]
    c.rect(x0 + 3, y0, x1 - 3, y1, CLEAR)
    c.rect(x0 + 2, y0, x0 + 3, y1, GINJO_COAT_LIT)
    c.rect(x1 - 3, y0, x1 - 2, y1, GINJO_COAT_LIT)
    c.rect(*faces(*coat)[1], CLEAR)
    cross = (100, 0, 3, 4, 1)
    x0, y0, x1, y1 = faces(*cross)[3]
    c.rect(x0 + 1, y0, x0 + 2, y1, HAORI_WHITE)
    c.rect(x0, y0 + 1, x1, y0 + 2, HAORI_WHITE)
    for u, v in ((40, 32), (48, 48)):
        c.rect(u + 4, v, u + 8, v + 4, GINJO_COAT)
        c.rect(u, v + 4, u + 16, v + 14, GINJO_COAT)
        c.rect(u, v + 13, u + 16, v + 14, GINJO_COAT_LIT)
    return c


def tsukishima():
    """Shūkurō Tsukishima: smooth dark hair (at 64, 0), narrow eyes, a brown shirt of fine weave under white braces, dark
    trousers, and an open book (at 64, 16)."""
    c = street_body(TSUKISHIMA_SKIN, TSUKISHIMA_HAIR, VOID, TSUKISHIMA_SHIRT, INK_ROBE, INK_FOLD, SHOE)
    part = (64, 0, 9, 6, 9)
    hair_net(c, part, TSUKISHIMA_HAIR, TSUKISHIMA_SHINE)
    c.rect(*faces(*part)[1], CLEAR)
    x0, y0, x1, y1 = faces(*part)[3]
    for x in range(x0 + 1, x1 - 1):
        c.rect(x, y0 + (3 if x < x0 + 4 else 4 if x == x0 + 4 else 2), x + 1, y1, CLEAR)
    c.rect(9, 11, 11, 12, TSUKISHIMA_HAIR)
    c.rect(13, 11, 15, 12, TSUKISHIMA_HAIR)
    c.rect(11, 14, 13, 15, rgb(196, 144, 130))
    paint_where(c, [(16, 20, 40, 30), (40, 20, 56, 30), (32, 52, 48, 62)], TSUKISHIMA_WEAVE, lambda x, y: (x + 2 * y) % 5 == 0)
    for x in (21, 26, 34, 37):
        c.rect(x, 20, x + 1, 30, HAORI_WHITE)
    c.rect(22, 20, 26, 21, HAORI_WHITE)
    c.rect(16, 29, 40, 30, SHOE)
    book = (64, 16, 7, 6, 1)
    box(c, *book, BOOK_COVER)
    x0, y0, x1, y1 = faces(*book)[3]
    c.rect(x0, y0, x1, y1, PAGE)
    c.rect(x0 + 3, y0, x0 + 4, y1, PAGE_FOLD)
    for y in range(y0 + 1, y1, 2):
        c.rect(x0 + 1, y, x0 + 3, y + 1, PAGE_PRINT)
        c.rect(x0 + 4, y, x1, y + 1, PAGE_PRINT)
    return c


def giriko():
    """Giriko Kutsuzawa: greying hair combed back (at 64, 0), a patch over his left eye, a moustache (at 64, 15), and a barman's
    white shirt, black waistcoat (its skirt at 64, 20) and bow tie (at 76, 15), with the chain of a watch across it."""
    c = street_body(GIRIKO_SKIN, GIRIKO_HAIR, VOID, HAORI_WHITE, INK_ROBE, INK_FOLD, VOID)
    hair_net(c, (64, 0, 9, 5, 9), GIRIKO_HAIR, GIRIKO_SHINE, 3)
    box(c, 64, 15, 5, 1, 1, GIRIKO_HAIR)
    c.rect(9, 11, 11, 12, GIRIKO_HAIR)
    c.rect(13, 11, 15, 14, VOID)
    c.rect(8, 10, 13, 11, VOID)
    c.rect(15, 11, 24, 12, VOID)
    c.rect(16, 20, 40, 30, BAR_VEST)
    c.rect(20, 16, 28, 20, HAORI_WHITE)
    for y in range(20, 25):
        c.rect(22 + (y - 20) // 2, y, 26 - (y - 20) // 2, y + 1, HAORI_WHITE)
    c.rect(24, 25, 25, 30, BAR_VEST_LIT)
    for x, y in ((20, 27), (21, 28), (22, 28), (23, 27)):
        c.put(x, y, BRASS_LIT)
    box(c, 76, 15, 3, 2, 1, VOID)
    c.put(78, 16, BAR_VEST_LIT)
    skirt = (64, 20, 9, 5, 5)
    box(c, *skirt, BAR_VEST)
    paint_where(c, faces(*skirt)[2:], BAR_VEST_LIT, lambda x, y: x % 6 == 0)
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 13, u + 16, v + 14, HAORI_FOLD)
    return c


def riruka():
    """Riruka Dokugamine: wine-red hair in two tails (at 64, 14) under a white hat of fur (at 64, 0) with a pink heart on it (at
    100, 0), a black and white dress with pink bows, its skirt (at 0, 64 and 0, 76) edged in lace, and long black boots."""
    c = street_body(RIRUKA_SKIN, RIRUKA_HAIR, RIRUKA_EYE, HAORI_WHITE, RIRUKA_SKIN, RIRUKA_SKIN, RIRUKA_BLACK)
    c.rect(8, 8, 16, 10, RIRUKA_HAIR)
    for x in (8, 10, 13, 15):
        c.put(x, 10, RIRUKA_HAIR)
    for x in (9, 14):
        c.put(x, 11, RIRUKA_HAIR)
        c.put(x, 13, RIRUKA_PINK)
    c.rect(11, 14, 13, 15, RIRUKA_PINK)
    hat = (64, 0, 9, 3, 9)
    box(c, *hat, FUR)
    mottle(c, 64, 0, 100, 12, FUR_SHADE, 4)
    box(c, 100, 0, 2, 2, 1, RIRUKA_PINK)
    hair_net(c, (64, 14, 3, 13, 3), RIRUKA_HAIR, RIRUKA_SHINE, 3)
    c.rect(64, 17, 76, 19, RIRUKA_BLACK)
    # The bodice: black over the white blouse, laced before.
    c.rect(16, 22, 40, 30, RIRUKA_BLACK)
    for y in (23, 25, 27):
        c.rect(23, y, 25, y + 1, HAORI_WHITE)
    c.rect(22, 20, 26, 22, RIRUKA_PINK)
    c.rect(16, 29, 40, 30, RIRUKA_PINK)
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 12, u + 16, v + 13, RIRUKA_BLACK)
        c.rect(u, v + 13, u + 16, v + 14, RIRUKA_PINK)
    for u, v in ((0, 16), (16, 48)):
        c.rect(u, v + 7, u + 16, v + 16, RIRUKA_BLACK)
        c.rect(u, v + 7, u + 16, v + 8, RIRUKA_PINK)
        c.rect(u + 8, v, u + 12, v + 4, RIRUKA_BLACK)
    for part in ((0, 64, 10, 3, 8), (0, 76, 12, 4, 10)):
        box(c, *part, RIRUKA_BLACK)
        for x0, y0, x1, y1 in faces(*part)[2:]:
            c.rect(x0, y1 - 1, x1, y1, HAORI_WHITE)
            for x in range(x0 + 1, x1, 4):
                c.rect(x, y0, x + 1, y1 - 1, RIRUKA_PINK)
    return c


def jackie():
    """Jackie Tristan: dark skin, short black hair under a grey knitted cap (at 64, 0), a jacket of dull green with a collar of
    fur (at 64, 14), jeans, and great boots, muddied to the shin (at 64, 26 and 84, 26)."""
    c = street_body(JACKIE_SKIN, JACKIE_HAIR, VOID, JACKIE_JACKET, DENIM, DENIM_FOLD, JACKIE_BOOT)
    cap = (64, 0, 9, 4, 9)
    box(c, *cap, JACKIE_CAP)
    paint_where(c, faces(*cap)[2:], JACKIE_CAP_RIB, lambda x, y: x % 2 == 0 or y == 12)
    c.rect(8, 8, 16, 10, JACKIE_HAIR)
    c.rect(9, 11, 11, 12, JACKIE_HAIR)
    c.rect(13, 11, 15, 12, JACKIE_HAIR)
    c.rect(11, 14, 13, 15, rgb(150, 82, 78))
    c.rect(23, 20, 25, 30, HAORI_FOLD)
    for x in (22, 25):
        c.rect(x, 20, x + 1, 30, JACKIE_JACKET_LIT)
    c.rect(16, 29, 40, 30, JACKIE_JACKET_LIT)
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 12, u + 16, v + 14, JACKIE_JACKET_LIT)
    box(c, 64, 14, 10, 3, 7, FUR)
    mottle(c, 64, 14, 98, 24, FUR_SHADE, 3)
    for part in ((64, 26, 5, 7, 5), (84, 26, 5, 3, 2)):
        box(c, *part, JACKIE_BOOT)
        for x0, y0, x1, y1 in faces(*part)[2:]:
            paint_where(c, [(x0, y0, x1, y1)], JACKIE_MUD, lambda x, y: y > y1 - 4 and (x * 5 + y * 3) % 4 < 2)
            c.rect(x0, y1 - 1, x1, y1, VOID)
    c.rect(69, 32, 74, 33, BRASS)
    return c


def yukio():
    """Yukio Hans Vorarlberna: fair hair (at 64, 14 and 78, 14) over his left eye under a dark cap (at 64, 0), the other eye green,
    a dark coat to the knee with two rows of buttons (its skirt at 0, 64), and his console (at 64, 28), its screen alight."""
    c = street_body(YUKIO_SKIN, YUKIO_HAIR, YUKIO_EYE, YUKIO_COAT, INK_ROBE, INK_FOLD, SHOE)
    cap = (64, 0, 9, 4, 9)
    box(c, *cap, YUKIO_COAT)
    for x0, y0, x1, y1 in faces(*cap)[2:]:
        c.rect(x0, y1 - 1, x1, y1, YUKIO_COAT_LIT)
    c.rect(8, 8, 16, 11, YUKIO_HAIR)
    c.rect(9, 11, 11, 12, YUKIO_SHINE)
    c.rect(11, 14, 13, 15, rgb(214, 160, 146))
    for part in ((64, 14, 5, 5, 1), (78, 14, 9, 5, 6)):
        hair_net(c, part, YUKIO_HAIR, YUKIO_SHINE, 3)
    c.rect(*faces(78, 14, 9, 5, 6)[1], CLEAR)
    x0, y0, x1, y1 = faces(64, 14, 5, 5, 1)[3]
    c.rect(x0, y1 - 2, x0 + 1, y1, CLEAR)
    c.rect(x0, y1 - 1, x0 + 3, y1, CLEAR)
    c.rect(22, 20, 26, 21, HAORI_WHITE)
    c.rect(23, 21, 25, 22, HAORI_WHITE)
    for x in (22, 25):
        for y in (23, 25, 27):
            c.put(x, y, YUKIO_BUTTON)
    c.rect(16, 29, 40, 30, YUKIO_COAT_LIT)
    skirt = (0, 64, 9, 7, 6)
    box(c, *skirt, YUKIO_COAT)
    c.rect(*faces(*skirt)[1], CLEAR)
    for x0, y0, x1, y1 in faces(*skirt)[2:]:
        c.rect(x0, y1 - 1, x1, y1, YUKIO_COAT_LIT)
    x0, y0, x1, y1 = faces(*skirt)[3]
    c.rect(x0 + 4, y0 + 2, x0 + 5, y1, CLEAR)
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 13, u + 16, v + 14, YUKIO_COAT_LIT)
    console = (64, 28, 7, 1, 4)
    box(c, *console, CONSOLE)
    x0, y0, x1, y1 = faces(*console)[0]
    c.rect(x0 + 2, y0, x1 - 2, y1, CONSOLE_SCREEN)
    c.put(x0, y0 + 1, WHITE)
    c.put(x1 - 1, y0 + 1, rgb(230, 80, 90))
    return c


def moe():
    """Moe Shishigawara: black hair on end over his brow (at 64, 14), tied behind (at 64, 26), a school jacket, open over a red
    shirt, its sleeves pushed up, and knuckles of brass (at 74, 26)."""
    c = street_body(MOE_SKIN, MOE_HAIR, VOID, MOE_JACKET, MOE_JACKET, MOE_JACKET_LIT, HAORI_WHITE)
    for part in ((64, 0, 9, 3, 9), (64, 14, 7, 4, 7), (64, 26, 2, 6, 2)):
        hair_net(c, part, MOE_HAIR, MOE_SHINE, 3)
    c.rect(9, 11, 11, 12, MOE_HAIR)
    c.rect(13, 11, 15, 12, MOE_HAIR)
    c.rect(11, 14, 14, 15, HAORI_WHITE)
    c.rect(22, 20, 26, 30, MOE_SHIRT)
    for y in range(21, 30, 3):
        c.put(21, y, BRASS_LIT)
    c.rect(26, 20, 27, 30, MOE_JACKET_LIT)
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 9, u + 16, v + 16, MOE_SKIN)
        c.rect(u, v + 8, u + 16, v + 9, MOE_JACKET_LIT)
    knuckle = (74, 26, 5, 2, 5)
    box(c, *knuckle, BRASS)
    paint_where(c, faces(*knuckle)[2:], BRASS_LIT, lambda x, y: x % 2 == 0)
    return c


def shinji():
    """Shinji Hirako: straight fair hair cut level at the jaw (at 64, 14) under a flat cap (at 64, 0, its brim at 64, 28), a wide
    grin, a white shirt with a dark tie, and an open coat (at 0, 64)."""
    c = street_body(SHINJI_SKIN, SHINJI_HAIR, SHINJI_EYE, HAORI_WHITE, INK_ROBE, INK_FOLD, SHOE)
    cap = (64, 0, 10, 3, 10)
    box(c, *cap, SHINJI_CAP)
    paint_where(c, faces(*cap), SHINJI_CAP_LIT, lambda x, y: (x + y) % 6 == 0 or (x - y) % 6 == 0)
    box(c, 64, 28, 8, 1, 3, SHINJI_CAP_LIT)
    hair = (64, 14, 9, 7, 6)
    hair_net(c, hair, SHINJI_HAIR, SHINJI_SHINE, 3)
    c.rect(*faces(*hair)[1], CLEAR)
    c.rect(8, 8, 16, 10, SHINJI_HAIR)
    c.rect(9, 10, 15, 11, SHINJI_SHINE)
    # All his teeth.
    c.rect(10, 14, 15, 15, WHITE)
    c.put(10, 14, SHINJI_TONGUE)
    c.put(15, 13, SHINJI_TONGUE)
    c.rect(23, 20, 25, 28, SHINJI_TIE)
    c.rect(23, 28, 25, 29, SHOE)
    coat = (0, 64, 10, 17, 6)
    box(c, *coat, SHINJI_COAT)
    paint_where(c, faces(*coat)[2:], SHINJI_COAT_LIT, lambda x, y: x % 5 == 2 and y > 76)
    x0, y0, x1, y1 = faces(*coat)[3]
    c.rect(x0 + 3, y0, x1 - 3, y1, CLEAR)
    c.rect(*faces(*coat)[1], CLEAR)
    for u, v in ((40, 32), (48, 48)):
        c.rect(u + 4, v, u + 8, v + 4, SHINJI_COAT)
        c.rect(u, v + 4, u + 16, v + 13, SHINJI_COAT)
        c.rect(u, v + 12, u + 16, v + 13, SHINJI_COAT_LIT)
    return c


def hiyori():
    """Hiyori Sarugaki: fair hair in two spiky tails (at 64, 14), clips over her brow, freckles and a fang, a red tracksuit with
    white lines, and flip-flops."""
    c = street_body(HIYORI_SKIN, HIYORI_HAIR, HIYORI_EYE, TRACK_RED, TRACK_RED, TRACK_RED_DARK, HIYORI_SKIN)
    for part in ((64, 0, 9, 3, 9), (64, 14, 3, 6, 5)):
        hair_net(c, part, HIYORI_HAIR, HIYORI_SHINE, 3)
    c.rect(64, 14, 80, 16, TRACK_RED)
    c.rect(8, 8, 16, 10, HIYORI_HAIR)
    for x in (9, 12, 15):
        c.put(x, 10, HIYORI_HAIR)
    for x in (10, 11, 14):
        c.put(x, 9, TRACK_RED)
    # A scowl, freckles, and one tooth too long.
    c.rect(9, 11, 11, 12, HIYORI_SHINE)
    c.rect(13, 11, 15, 12, HIYORI_SHINE)
    for x, y in ((9, 13), (10, 13), (13, 13), (14, 13)):
        c.put(x, y, HIYORI_FRECKLE)
    c.rect(10, 14, 14, 15, rgb(170, 78, 74))
    c.put(13, 14, WHITE)
    c.rect(23, 20, 25, 30, HAORI_WHITE)
    c.rect(24, 21, 25, 30, TRACK_RED_DARK)
    c.rect(16, 20, 40, 21, HAORI_WHITE)
    for u, v in ((40, 16), (32, 48), (0, 16), (16, 48)):
        # A white line down the outside.
        side = u + 1 if u in (40, 0) else u + 9
        c.rect(side, v + 4, side + 1, v + 14, HAORI_WHITE)
    for u, v in ((0, 16), (16, 48)):
        c.rect(u, v + 13, u + 16, v + 14, HIYORI_SKIN)
        c.rect(u, v + 15, u + 16, v + 16, HIYORI_SANDAL)
        c.rect(u + 5, v + 14, u + 7, v + 15, HIYORI_SANDAL)
        c.rect(u + 8, v, u + 12, v + 4, HIYORI_SANDAL)
    return c


def love():
    """Love Aikawa: black hair on end all round, like a star (at 64, 0, its points at 64, 22), dark glasses, a green tracksuit with
    white lines, and a comic book in his hand (at 100, 0)."""
    c = street_body(LOVE_SKIN, LOVE_HAIR, VOID, TRACK_GREEN, TRACK_GREEN, TRACK_GREEN_DARK, HAORI_WHITE)
    hair_net(c, (64, 0, 12, 8, 12), LOVE_HAIR, LOVE_SHINE, 3)
    hair_net(c, (64, 22, 4, 4, 4), LOVE_HAIR, LOVE_SHINE, 3)
    c.rect(8, 8, 16, 10, LOVE_HAIR)
    c.rect(8, 11, 12, 14, LOVE_LENS)
    c.rect(12, 11, 16, 14, LOVE_LENS)
    c.rect(9, 11, 10, 12, LOVE_GLASS)
    c.rect(13, 11, 14, 12, LOVE_GLASS)
    c.rect(11, 12, 13, 14, LOVE_SKIN)
    c.rect(11, 14, 13, 15, rgb(150, 96, 78))
    c.rect(22, 20, 26, 22, HAORI_WHITE)
    c.rect(24, 22, 25, 30, HAORI_WHITE)
    c.rect(16, 29, 40, 30, TRACK_GREEN_DARK)
    for u, v in ((40, 16), (32, 48), (0, 16), (16, 48)):
        side = u + 1 if u in (40, 0) else u + 9
        c.rect(side, v + 4, side + 2, v + 14, HAORI_WHITE)
    comic(c, 100, 0, LOVE_COMIC)
    return c


def comic(c, u, v, cover):
    """An open comic book, 7 by 5 by 1: its cover without, and within two pages of pictures."""
    book = (u, v, 7, 5, 1)
    box(c, *book, cover)
    x0, y0, x1, y1 = faces(*book)[3]
    c.rect(x0, y0, x1, y1, PAGE)
    c.rect(x0 + 3, y0, x0 + 4, y1, PAGE_FOLD)
    for x, y in ((x0, y0 + 1), (x0 + 1, y0 + 1), (x0 + 5, y0 + 1), (x0 + 1, y0 + 3), (x0 + 4, y0 + 3), (x0 + 5, y0 + 3)):
        c.put(x, y, PAGE_PRINT)


def rose():
    """Rōjūrō Ōtoribashi, called Rose: fair hair in long waves (at 64, 0 and 64, 14), sleepy violet eyes, a shirt all ruffles (at
    64, 30) under a long wine coat (at 0, 64), and dark trousers."""
    c = street_body(ROSE_SKIN, ROSE_HAIR, ROSE_EYE, HAORI_WHITE, INK_ROBE, INK_FOLD, SHOE)
    for part in ((64, 0, 9, 4, 9), (64, 14, 10, 12, 3)):
        hair_net(c, part, ROSE_HAIR, ROSE_SHINE, 3)
    c.rect(8, 8, 16, 10, ROSE_HAIR)
    c.rect(8, 10, 10, 13, ROSE_HAIR)
    for x in (9, 14):
        c.put(x, 11, ROSE_SHADE)
    c.rect(11, 14, 13, 15, rgb(206, 140, 134))
    ruffle = (64, 30, 4, 7, 1)
    box(c, *ruffle, HAORI_WHITE)
    for x0, y0, x1, y1 in faces(*ruffle)[2:]:
        paint_where(c, [(x0, y0, x1, y1)], HAORI_FOLD, lambda x, y: (y - y0) % 2 == 1 and (x + y) % 3 != 0)
    coat = (0, 64, 10, 17, 6)
    box(c, *coat, ROSE_COAT)
    paint_where(c, faces(*coat)[2:], ROSE_COAT_LIT, lambda x, y: x % 5 == 2 and y > 76)
    x0, y0, x1, y1 = faces(*coat)[3]
    c.rect(x0 + 3, y0, x1 - 3, y1, CLEAR)
    c.rect(x0 + 2, y0, x0 + 3, y1, ROSE_COAT_LIT)
    c.rect(x1 - 3, y0, x1 - 2, y1, ROSE_COAT_LIT)
    c.rect(*faces(*coat)[1], CLEAR)
    for u, v in ((40, 32), (48, 48)):
        c.rect(u + 4, v, u + 8, v + 4, ROSE_COAT)
        c.rect(u, v + 4, u + 16, v + 12, ROSE_COAT)
        c.rect(u, v + 12, u + 16, v + 14, HAORI_WHITE)
        for x in range(u, u + 16, 2):
            c.put(x, v + 13, HAORI_FOLD)
    return c


def lisa():
    """Lisa Yadōmaru: black hair to the chin (at 64, 0) and one long plait (at 64, 16), glasses with red rims, a sailor's school
    uniform, dark, with a red scarf and a short skirt (at 0, 64), long socks, and a magazine (at 100, 0)."""
    c = street_body(LISA_SKIN, LISA_HAIR, LISA_EYE, SAILOR, LISA_SKIN, LISA_SKIN, SHOE)
    hair = (64, 0, 9, 7, 9)
    hair_net(c, hair, LISA_HAIR, LISA_SHINE)
    c.rect(*faces(*hair)[1], CLEAR)
    x0, y0, x1, y1 = faces(*hair)[3]
    for x in range(x0 + 1, x1 - 1):
        c.rect(x, y0 + (3 if x % 3 else 4), x + 1, y1, CLEAR)
    plait = (64, 16, 2, 14, 2)
    box(c, *plait, LISA_HAIR)
    for x0, y0, x1, y1 in faces(*plait)[2:]:
        paint_where(c, [(x0, y0, x1, y1)], LISA_SHINE, lambda x, y: (x + y) % 3 == 0)
        c.rect(x0, y1 - 3, x1, y1 - 2, GLASSES_RED)
    for x in range(8, 16):
        c.put(x, 11, GLASSES_RED)
    for x in (8, 11, 12, 15):
        c.put(x, 12, GLASSES_RED)
    for x in (9, 10, 13, 14):
        c.put(x, 13, GLASSES_RED)
    c.rect(11, 14, 13, 15, rgb(190, 110, 106))
    # The collar, with its two white lines, and the scarf.
    c.rect(16, 20, 40, 23, SAILOR_DARK)
    c.rect(16, 22, 40, 23, HAORI_WHITE)
    c.rect(23, 20, 25, 21, LISA_SKIN)
    c.rect(22, 23, 26, 25, GLASSES_RED)
    c.put(23, 25, GLASSES_RED)
    c.put(24, 26, GLASSES_RED)
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 11, u + 16, v + 14, SAILOR_DARK)
        c.rect(u, v + 12, u + 16, v + 13, HAORI_WHITE)
    for u, v in ((0, 16), (16, 48)):
        c.rect(u, v + 8, u + 16, v + 14, SAILOR_DARK)
    skirt = (0, 64, 10, 6, 6)
    box(c, *skirt, SAILOR_DARK)
    for x0, y0, x1, y1 in faces(*skirt)[2:]:
        paint_where(c, [(x0, y0, x1, y1)], SAILOR, lambda x, y: x % 2 == 0)
    comic(c, 100, 0, LISA_COMIC)
    return c


def kensei():
    """Kensei Muguruma: short silver hair (at 64, 0), a scowl, rings through his ear and brow, a violet vest edged in white with a
    69 on the skin under it, bare arms, gloves without fingers, green trousers full of pockets, and black boots."""
    c = street_body(KENSEI_SKIN, KENSEI_HAIR, KENSEI_EYE, KENSEI_VEST, CARGO, CARGO_FOLD, VOID)
    hair_net(c, (64, 0, 9, 3, 9), KENSEI_HAIR, KENSEI_SHINE, 2)
    hair_net(c, (64, 12, 7, 2, 6), KENSEI_HAIR, KENSEI_SHINE, 2)
    for x in (9, 10, 13, 14):
        c.put(x, 11, KENSEI_SHADE)
    c.put(15, 11, HAORI_WHITE)
    c.put(20, 12, HAORI_WHITE)
    c.put(20, 13, HAORI_WHITE)
    c.rect(11, 14, 14, 15, rgb(150, 98, 82))
    c.rect(20, 20, 28, 21, KENSEI_SKIN)
    c.rect(22, 21, 26, 23, KENSEI_SKIN)
    c.rect(20, 21, 22, 22, HAORI_WHITE)
    c.rect(26, 21, 28, 22, HAORI_WHITE)
    c.rect(22, 23, 26, 24, HAORI_WHITE)
    # The number, on his ribs under a cut of the vest.
    for x, y in ((21, 25), (21, 26), (21, 27), (22, 25), (22, 27), (22, 26), (24, 25), (24, 26), (25, 25), (25, 26), (25, 27)):
        c.put(x, y, HAORI_WHITE)
    c.rect(16, 29, 40, 30, SHOE)
    for u, v in ((40, 16), (32, 48)):
        box(c, u, v, 4, 12, 4, KENSEI_SKIN)
        c.rect(u, v + 4, u + 16, v + 5, KENSEI_VEST)
        c.rect(u + 4, v, u + 8, v + 4, KENSEI_VEST)
        c.rect(u, v + 12, u + 16, v + 15, KENSEI_GLOVE)
    for u, v in ((0, 16), (16, 48)):
        c.rect(u, v + 8, u + 4, v + 11, CARGO_FOLD)
        c.rect(u + 8, v + 8, u + 12, v + 11, CARGO_FOLD)
        c.rect(u, v + 13, u + 16, v + 16, VOID)
    return c


def mashiro():
    """Mashiro Kuna: green hair to her chin (at 64, 0), goggles up on it (at 64, 18), big eyes, a white suit, an orange scarf (at 64,
    26, its ends at 64, 38), and orange gloves and boots."""
    c = street_body(MASHIRO_SKIN, MASHIRO_HAIR, MASHIRO_EYE, HAORI_WHITE, HAORI_WHITE, HAORI_FOLD, MASHIRO_ORANGE)
    hair = (64, 0, 9, 7, 9)
    hair_net(c, hair, MASHIRO_HAIR, MASHIRO_SHINE)
    c.rect(*faces(*hair)[1], CLEAR)
    x0, y0, x1, y1 = faces(*hair)[3]
    for x in range(x0 + 1, x1 - 1):
        c.rect(x, y0 + (3 if x % 2 else 2), x + 1, y1, CLEAR)
    goggles = (64, 18, 10, 2, 1)
    box(c, *goggles, SHOE)
    x0, y0, x1, y1 = faces(*goggles)[3]
    c.rect(x0 + 1, y0, x0 + 4, y1, MASHIRO_LENS)
    c.rect(x1 - 4, y0, x1 - 1, y1, MASHIRO_LENS)
    for x in (9, 14):
        c.put(x, 11, WHITE)
        c.put(x, 12, WHITE)
    for x in (10, 13):
        c.put(x, 11, MASHIRO_EYE)
    c.rect(11, 14, 13, 15, rgb(214, 110, 104))
    box(c, 64, 26, 9, 2, 5, MASHIRO_ORANGE)
    mottle(c, 64, 26, 92, 33, MASHIRO_ORANGE_DARK, 4)
    box(c, 64, 38, 5, 11, 1, MASHIRO_ORANGE)
    mottle(c, 64, 38, 76, 50, MASHIRO_ORANGE_DARK, 5)
    for y in (24, 27):
        for x in (22, 25):
            c.put(x, y, MASHIRO_ORANGE)
    c.rect(16, 29, 40, 30, MASHIRO_ORANGE)
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 11, u + 16, v + 16, MASHIRO_ORANGE)
        c.rect(u + 8, v, u + 12, v + 4, MASHIRO_ORANGE)
    for u, v in ((0, 16), (16, 48)):
        c.rect(u, v + 10, u + 16, v + 16, MASHIRO_ORANGE)
        c.rect(u, v + 10, u + 16, v + 11, MASHIRO_ORANGE_DARK)
        c.rect(u + 8, v, u + 12, v + 4, MASHIRO_ORANGE_DARK)
    return c


def hachigen():
    """Hachigen Ushōda: a very big man, with pink hair marked with a black cross (at 64, 0), a pink moustache (at 64, 14), kind eyes,
    a green tailcoat over his great belly (at 64, 20, its tails at 0, 64), a white shirt front and a bow tie (at 100, 0)."""
    c = street_body(HACHI_SKIN, HACHI_HAIR, VOID, HACHI_COAT, HACHI_COAT, HACHI_COAT_LIT, SHOE)
    hair = (64, 0, 9, 4, 9)
    hair_net(c, hair, HACHI_HAIR, HACHI_SHINE)
    x0, y0, x1, y1 = faces(*hair)[0]
    c.rect(x0 + 4, y0 + 1, x0 + 5, y1, VOID)
    c.rect(x0 + 1, y0 + 6, x1 - 1, y0 + 7, VOID)
    x0, y0, x1, y1 = faces(*hair)[3]
    c.rect(x0 + 4, y0, x0 + 5, y1 - 1, VOID)
    # Eyes that smile.
    c.rect(9, 12, 11, 13, VOID)
    c.rect(13, 12, 15, 13, VOID)
    c.rect(9, 10, 11, 11, HACHI_HAIR)
    c.rect(13, 10, 15, 11, HACHI_HAIR)
    hair_net(c, (64, 14, 7, 2, 1), HACHI_HAIR, HACHI_SHINE, 2)
    belly = (64, 20, 10, 10, 7)
    box(c, *belly, HACHI_COAT)
    x0, y0, x1, y1 = faces(*belly)[3]
    c.rect(x0 + 3, y0, x1 - 3, y1, HAORI_WHITE)
    c.rect(x0 + 2, y0, x0 + 3, y1, HACHI_COAT_LIT)
    c.rect(x1 - 3, y0, x1 - 2, y1, HACHI_COAT_LIT)
    for y in (y0 + 3, y0 + 6):
        c.rect(x0 + 5, y, x0 + 6, y + 1, BRASS)
    box(c, 100, 0, 3, 2, 1, VOID)
    c.put(102, 1, HACHI_COAT_LIT)
    tails = (0, 64, 9, 8, 1)
    box(c, *tails, HACHI_COAT)
    for face in (faces(*tails)[3], faces(*tails)[5]):
        c.rect(face[0] + 4, face[1] + 2, face[0] + 5, face[3], CLEAR)
    c.rect(20, 20, 28, 30, HAORI_WHITE)
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 13, u + 16, v + 14, HAORI_WHITE)
    return c


def tessai():
    """Tessai Tsukabishi: a broad man, brown hair in tight rows (at 64, 0) whose ends hang behind (at 64, 22), a great moustache
    turned down (at 64, 14 and 84, 14), glasses that hide his eyes (at 64, 18), and the shop's blue apron over a white shirt with
    short sleeves (at 64, 32, its skirt at 0, 64)."""
    c = street_body(TESSAI_SKIN, TESSAI_HAIR, VOID, TESSAI_SHIRT, TESSAI_TROUSERS, TESSAI_TROUSERS_FOLD, SHOE)
    hair, ends = (64, 0, 9, 4, 9), (64, 22, 7, 6, 2)
    box(c, *hair, TESSAI_HAIR)
    # The rows run from his brow to his nape.
    x0, y0, x1, y1 = faces(*hair)[0]
    for x in range(x0, x1, 2):
        c.rect(x, y0, x + 1, y1, TESSAI_SHINE)
    for face in (faces(*hair)[2], faces(*hair)[4]):
        for y in range(face[1], face[3], 2):
            c.rect(face[0], y, face[2], y + 1, TESSAI_SHINE)
    for face in (faces(*hair)[3], faces(*hair)[5]):
        for x in range(face[0], face[2], 2):
            c.rect(x, face[1], x + 1, face[3], TESSAI_SHINE)
    c.rect(faces(*hair)[3][0], faces(*hair)[3][1] + 2, faces(*hair)[3][2], faces(*hair)[3][3], CLEAR)
    box(c, *ends, TESSAI_HAIR)
    for face in faces(*ends)[2:]:
        for x in range(face[0] + 1, face[2], 2):
            c.rect(x, face[1], x + 1, face[3] - 1, CLEAR if face[2] - face[0] > 2 else TESSAI_HAIR)
        paint_where(c, [face], TESSAI_SHINE, lambda x, y: y % 2 == 0 and c.get(x, y)[3] != 0)
    box(c, 64, 14, 7, 2, 1, TESSAI_HAIR)
    box(c, 84, 14, 2, 2, 1, TESSAI_HAIR)
    for x in range(65, 80, 3):
        c.put(x, 15, TESSAI_SHINE)
    glasses = (64, 18, 8, 2, 1)
    box(c, *glasses, CLEAR)
    x0, y0, x1, y1 = faces(*glasses)[3]
    for at in (x0, x0 + 5):
        c.rect(at, y0, at + 3, y1, rgb(206, 226, 236))
        c.put(at, y0, WHITE)
    c.rect(x0 + 3, y0, x0 + 5, y0 + 1, SHOE)
    for face in (faces(*glasses)[2], faces(*glasses)[4]):
        c.rect(face[0], face[1], face[2], face[1] + 1, SHOE)
    c.rect(9, 11, 11, 12, TESSAI_HAIR)
    c.rect(13, 11, 15, 12, TESSAI_HAIR)
    # Bare forearms below the short sleeves.
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 9, u + 16, v + 16, TESSAI_SKIN)
        c.rect(u, v + 8, u + 16, v + 9, TESSAI_SHIRT_FOLD)
        c.rect(u + 8, v, u + 12, v + 4, TESSAI_SKIN)
    chest, skirt = (64, 32, 10, 12, 6), (0, 64, 9, 8, 1)
    box(c, *chest, TESSAI_SHIRT)
    x0, y0, x1, y1 = faces(*chest)[3]
    c.rect(x0 + 1, y0 + 3, x1 - 1, y1, TESSAI_APRON)
    for x in (x0 + 2, x1 - 3):
        c.rect(x, y0, x + 1, y0 + 3, TESSAI_APRON_DARK)
    c.rect(x0 + 1, y0 + 3, x1 - 1, y0 + 4, TESSAI_APRON_LIT)
    # The shop's mark on his chest.
    c.rect(x0 + 4, y0 + 5, x1 - 4, y0 + 8, WHITE)
    c.put(x0 + 4, y0 + 5, TESSAI_APRON)
    c.put(x1 - 5, y0 + 7, TESSAI_APRON)
    for face in (faces(*chest)[2], faces(*chest)[4], faces(*chest)[5]):
        c.rect(face[0], face[3] - 3, face[2], face[3] - 2, TESSAI_APRON_DARK)
        paint_where(c, [(face[0], face[1] + 2, face[2], face[3] - 3)], TESSAI_SHIRT_FOLD, lambda x, y: (x + y) % 5 == 0)
    box(c, *skirt, TESSAI_APRON)
    for face in (faces(*skirt)[3], faces(*skirt)[5]):
        for x in range(face[0] + 2, face[2], 3):
            c.rect(x, face[1] + 1, x + 1, face[3], TESSAI_APRON_DARK)
        c.rect(face[0], face[3] - 1, face[2], face[3], TESSAI_APRON_LIT)
    return c


def kido_pillar():
    """Gochūtekkan: one side of an iron pillar (the left half), banded and riveted, and the chain between two (at 16, 0)."""
    c = Canvas(32, 64)
    c.rect(0, 0, 16, 64, PILLAR_IRON)
    mottle(c, 0, 0, 16, 64, PILLAR_DARK, 6)
    mottle(c, 0, 0, 16, 64, PILLAR_LIT, 17, 3)
    c.rect(0, 0, 2, 64, PILLAR_LIT)
    c.rect(14, 0, 16, 64, PILLAR_DARK)
    c.rect(5, 0, 6, 64, PILLAR_SEAM)
    c.rect(10, 0, 11, 64, PILLAR_SEAM)
    for y in range(0, 64, 16):
        c.rect(0, y, 16, y + 4, PILLAR_DARK)
        c.rect(0, y, 16, y + 1, PILLAR_LIT)
        c.rect(0, y + 4, 16, y + 5, PILLAR_SEAM)
        for x in (3, 8, 12):
            c.put(x, y + 2, HAORI_WHITE)
    for x in range(16, 32, 8):
        # A link seen flat, and the next on its edge.
        c.rect(x, 1, x + 5, 7, PILLAR_LIT)
        c.rect(x + 1, 3, x + 4, 5, CLEAR)
        c.rect(x + 1, 5, x + 5, 7, PILLAR_IRON)
        c.rect(x + 5, 3, x + 8, 5, PILLAR_DARK)
    return c


def kido_coffin():
    """Kurohitsugi: a wall of the black box (48 wide), framed and barred in dull violet, and a spear beside it (at 48, 0)."""
    c = Canvas(64, 64)
    c.rect(0, 0, 48, 64, COFFIN_BLACK)
    mottle(c, 0, 0, 48, 64, COFFIN_DEEP, 5)
    mottle(c, 0, 0, 48, 64, COFFIN_SHEEN, 23, 4)
    for inset, colour in ((0, COFFIN_DEEP), (1, COFFIN_LINE), (5, COFFIN_SHEEN), (8, COFFIN_LINE)):
        c.rect(inset, inset, 48 - inset, inset + 1, colour)
        c.rect(inset, 63 - inset, 48 - inset, 64 - inset, colour)
        c.rect(inset, inset, inset + 1, 64 - inset, colour)
        c.rect(47 - inset, inset, 48 - inset, 64 - inset, colour)
    for x in range(16, 34, 5):
        c.rect(x, 16, x + 1, 48, COFFIN_LINE)
    c.rect(14, 16, 34, 17, COFFIN_LINE)
    c.rect(14, 47, 34, 48, COFFIN_LINE)
    for x, y in ((12, 12), (35, 12), (12, 51), (35, 51)):
        c.rect(x - 1, y, x + 2, y + 1, COFFIN_GLINT)
        c.rect(x, y - 1, x + 1, y + 2, COFFIN_GLINT)
    c.rect(48, 0, 64, 64, COFFIN_BLACK)
    c.rect(50, 0, 52, 64, COFFIN_LINE)
    c.rect(59, 0, 61, 64, COFFIN_LINE)
    c.rect(55, 0, 56, 64, COFFIN_GLINT)
    return c


def kido_blade():
    """Ittō Kasō: the point of a katana made of flame, its back straight on the left and its edge curved, ragged, white at the heart."""
    c = Canvas(32, 96)
    for y in range(96):
        # The slanted point takes the top fifth; below it the blade widens a little towards the ground.
        tip = min(1.0, (y + 1) / 22.0) ** 0.6
        back = 7.0 - y / 24.0
        edge = back + (15.0 + y / 9.0) * tip
        lick = (0, 1, 2, 1, 0, -1, 0, 2, 3, 1, 0, 1)
        left, right = back - max(0, lick[(y * 5) % 12]) * 0.7, edge + lick[y % 12] * 0.8
        for x in range(32):
            if not left <= x <= right:
                continue
            deep = min(x - left, right - x)
            colour = BLADE_RED if deep < 1.5 else BLADE_ORANGE if deep < 3.5 else BLADE_YELLOW if deep < 6.0 else BLADE_WHITE
            c.put(x, y, colour)
    return c


def kido_seal():
    """Bankin: the cloth's wraps (32 square, at 0, 0), the great weight's side (32 square, at 32, 0) and a bolt (8 by 32, at 0, 32)."""
    c = Canvas(64, 64)
    c.rect(0, 0, 32, 32, CLOTH_PALE)
    for y in range(0, 32, 5):
        for x in range(32):
            # Every strap runs a little downhill.
            c.put(x, min(31, y + x // 11), CLOTH_SHADE)
            if (x + y) % 9 == 0:
                c.put(x, min(31, y + 2 + x // 11), CLOTH_MARK)
    c.rect(32, 0, 64, 32, SEAL_STONE)
    mottle(c, 32, 0, 64, 32, SEAL_DARK, 6)
    mottle(c, 32, 0, 64, 32, SEAL_LIT, 17, 3)
    for inset, colour in ((0, SEAL_DARK), (1, SEAL_LIT), (4, SEAL_GOLD)):
        c.rect(32 + inset, inset, 64 - inset, inset + 1, colour)
        c.rect(32 + inset, 31 - inset, 64 - inset, 32 - inset, colour)
        c.rect(32 + inset, inset, 33 + inset, 32 - inset, colour)
        c.rect(63 - inset, inset, 64 - inset, 32 - inset, colour)
    for y in range(8, 24):
        for x in range(40, 56):
            far = (x - 47.5) ** 2 + (y - 15.5) ** 2
            if 36.0 <= far <= 56.0 or far <= 5.0:
                c.put(x, y, SEAL_GOLD)
    c.rect(0, 32, 8, 64, PILLAR_IRON)
    c.rect(0, 32, 2, 64, PILLAR_LIT)
    c.rect(6, 32, 8, 64, PILLAR_DARK)
    c.rect(0, 32, 8, 36, PILLAR_DARK)
    return c


def kido_dragon():
    """Goryūtenmetsu: a dragon's scales (32 square, at 0, 0), its pale belly (32, 0), and its head's side (32, 32), eye and teeth."""
    c = Canvas(64, 64)
    c.rect(0, 0, 32, 32, DRAGON_GOLD)
    for y in range(0, 32, 4):
        for x in range(32):
            at = (x + (y // 4 % 2) * 3) % 6
            if at == 0:
                c.put(x, y, DRAGON_DEEP)
            c.put(x, y + (3 if at in (2, 3, 4) else 2), DRAGON_DEEP)
            if at == 3:
                c.put(x, y, DRAGON_PALE)
    c.rect(32, 0, 64, 32, DRAGON_PALE)
    for y in range(0, 32, 4):
        c.rect(32, y, 64, y + 1, DRAGON_GOLD)
    c.rect(32, 32, 64, 64, DRAGON_GOLD)
    mottle(c, 32, 32, 64, 64, DRAGON_DEEP, 7)
    c.rect(36, 38, 42, 42, DRAGON_DARK)
    c.rect(38, 39, 40, 41, HAORI_WHITE)
    c.rect(32, 54, 64, 55, DRAGON_DARK)
    for x in range(33, 64, 4):
        c.rect(x, 55, x + 2, 58, HAORI_WHITE)
    c.rect(0, 32, 32, 64, DRAGON_DEEP)
    mottle(c, 0, 32, 32, 64, DRAGON_DARK, 5)
    return c


def soul_king(awake=False):
    """The Soul King: a pale face under black hair (its own box at 32, 0), eyes shut or open with four pupils each, a trunk in a
    white wrap (at 0, 18), and the bound ends of his arms (at 24, 18) and legs (at 36, 18)."""
    c = Canvas(72, 36)
    box(c, 0, 0, 8, 8, 8, KING_SKIN)
    if awake:
        for x in (9, 13):
            c.rect(x, 11, x + 2, 13, HAORI_WHITE)
            c.put(x, 11, VOID)
            c.put(x + 1, 12, VOID)
            c.put(x + 1, 11, KING_IRIS)
            c.put(x, 12, KING_IRIS)
    else:
        c.rect(9, 12, 11, 13, KING_SHADE)
        c.rect(13, 12, 15, 13, KING_SHADE)
    c.rect(11, 14, 13, 15, KING_SHADE)
    hair_net(c, (32, 0, 9, 9, 8), VOID, INK_FOLD, 3)
    trunk = (0, 18, 8, 12, 4)
    box(c, *trunk, HAORI_WHITE)
    for x0, y0, x1, y1 in faces(*trunk)[2:]:
        for y in range(y0 + 1, y1, 3):
            c.rect(x0, y, x1, y + 1, HAORI_FOLD)
    x0, y0, x1, _ = faces(*trunk)[3]
    c.rect(x0 + 3, y0, x1 - 3, y0 + 2, KING_SKIN)
    box(c, 24, 18, 2, 3, 3, HAORI_FOLD)
    box(c, 36, 18, 3, 2, 3, HAORI_FOLD)
    return c


def kisuke_urahara():
    """Kisuke Urahara's placeholder, in the player skin layout with wide arms: a dark robe on the body and legs under a
    dark green coat open down the front, its sleeves to the wrist, bare hands, wooden sandals, pale hair over a fair
    face, and on the hat layer his striped bucket hat over the crown and the top three rows. The other overlays stay
    clear."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, URAHARA_SKIN)
    box(c, 16, 16, 8, 12, 4, URAHARA_ROBE)
    # The coat: the body's sides and back, and two columns down its front either side of the robe.
    body = faces(16, 16, 8, 12, 4)
    for face in (2, 4, 5):
        c.rect(*body[face], URAHARA_COAT)
    x0, y0, x1, y1 = body[3]
    c.rect(x0, y0, x0 + 2, y1, URAHARA_COAT)
    c.rect(x1 - 2, y0, x1, y1, URAHARA_COAT)
    # Arms in the coat's sleeves, the last two rows and the end bare; legs robed to the last row, sandals beneath.
    for (u, v), cloth, end, rows in (((40, 16), URAHARA_COAT, URAHARA_SKIN, 2), ((32, 48), URAHARA_COAT, URAHARA_SKIN, 2),
                                     ((0, 16), URAHARA_ROBE, URAHARA_GETA, 1), ((16, 48), URAHARA_ROBE, URAHARA_GETA, 1)):
        box(c, u, v, 4, 12, 4, cloth)
        nets = faces(u, v, 4, 12, 4)
        c.rect(*nets[1], end)
        for x0, y0, x1, y1 in nets[2:]:
            c.rect(x0, y1 - rows, x1, y1, end)
    # Pale hair over the top, sides and back of the head and a ragged fringe; two dark eyes beneath it.
    c.rect(8, 0, 16, 8, URAHARA_HAIR)
    c.rect(0, 8, 8, 14, URAHARA_HAIR)
    c.rect(16, 8, 32, 14, URAHARA_HAIR)
    for x in range(8, 16):
        c.rect(x, 8, x + 1, 10 if x % 3 else 11, URAHARA_HAIR)
    c.rect(9, 12, 11, 13, VOID)
    c.rect(13, 12, 15, 13, VOID)
    # The hat layer (net at 32, 0): stripes two pixels wide over the crown and down the top three rows of each side.
    top, _, *sides = faces(32, 0, 8, 8, 8)
    for x0, y0, x1, y1 in [top] + [(x0, y0, x1, y0 + 3) for x0, y0, x1, _ in sides]:
        for x in range(x0, x1):
            c.rect(x, y0, x + 1, y1, URAHARA_HAT_GREEN if (x // 2) % 2 == 0 else URAHARA_HAT_WHITE)
    return c


def training_dummy():
    """A training dummy of bound straw, in the humanoid layout the zombie's layer uses (the left arm and leg mirror the
    right ones' nets): straw on the head, body, arm and leg, dark straw cords round the neck, waist, wrist and ankle,
    and a dark cross on the face for a target. The hat layer stays clear."""
    c = Canvas(64, 64)
    # Head, body, arm and leg: where each net starts, and the box's size.
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4)):
        box(c, u, v, w, h, d, STRAW)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, STRAW_DARK, 7)
    c.rect(16, 20, 40, 21, STRAW_DARK)    # the cord round the neck
    c.rect(16, 30, 40, 31, STRAW_DARK)    # round the waist
    c.rect(40, 30, 56, 31, STRAW_DARK)    # round the wrist
    c.rect(0, 30, 16, 31, STRAW_DARK)     # round the ankle
    line(c, 9, 9, 14, 14, STRAW_DARK)     # the cross on the face
    line(c, 14, 9, 9, 14, STRAW_DARK)
    return c


def tenshintai():
    """A Tenshintai, a doll faintly like a person, in the humanoid layout the zombie's layer uses (the left arm and leg
    mirror the right ones' nets): pale cloth on the head, body, arm and leg, shaded on the back and underneath, a dark
    seam round the neck, shoulder and hip and round the waist, wrist and ankle, and down the middle of the body before
    and behind, and a head with no face. The hat layer stays clear."""
    c = Canvas(64, 64)
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4)):
        box(c, u, v, w, h, d, TENSHINTAI_CLOTH)
        net = faces(u, v, w, h, d)
        for x0, y0, x1, y1 in (net[1], net[5]):    # underneath and the back
            c.rect(x0, y0, x1, y1, TENSHINTAI_SHADE)
    for y in (20, 30):
        c.rect(0, y, 56, y + 1, TENSHINTAI_SEAM)   # round the hip, neck and shoulder, then the ankle, waist and wrist
    c.rect(23, 21, 25, 30, TENSHINTAI_SEAM)       # down the middle of the body's front
    c.rect(35, 21, 37, 30, TENSHINTAI_SEAM)       # and of its back
    return c


def soul_candy_icon():
    """A dispenser of Soul Candy: a white rabbit's head with long ears and dots for eyes, on a pink tube, a green pill
    beside it."""
    c = Canvas(16, 16)
    for x0, y0, x1, y1 in ((4, 0, 6, 5), (8, 0, 10, 5), (3, 4, 11, 9)):
        c.rect(x0, y0, x1, y1, SOUL_CANDY_WHITE)
    c.rect(5, 6, 6, 7, VOID)
    c.rect(8, 6, 9, 7, VOID)
    c.rect(4, 9, 10, 15, SOUL_CANDY_PINK)
    c.rect(8, 9, 10, 15, SOUL_CANDY_SHADE)
    c.rect(12, 12, 15, 15, SOUL_CANDY_GREEN)
    return c


def shineiyaku_icon():
    """A Shin'eiyaku: a round black pill with a red glint, on a folded paper."""
    c = Canvas(16, 16)
    c.rect(2, 10, 14, 14, SHINEIYAKU_PAPER)
    c.rect(2, 13, 14, 14, SHINEIYAKU_FOLD)
    for y in range(3, 13):
        for x in range(3, 13):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 21:
                c.put(x, y, SHINEIYAKU_BLACK)
    c.rect(5, 5, 7, 7, SHINEIYAKU_GLINT)
    c.put(10, 10, SHINEIYAKU_GLINT)
    return c


def gigai_icon():
    """A folded gigai: a head with dark hair and shut eyes over a body rolled in a plain wrap, tied with two cords."""
    c = Canvas(16, 16)
    c.rect(5, 1, 11, 6, GIGAI_SKIN)
    c.rect(5, 1, 11, 3, GIGAI_HAIR)
    c.rect(6, 4, 7, 5, GIGAI_HAIR)
    c.rect(9, 4, 10, 5, GIGAI_HAIR)
    c.rect(4, 6, 12, 15, GIGAI_WRAP)
    c.rect(10, 6, 12, 15, GIGAI_WRAP_SHADE)
    c.rect(4, 8, 12, 9, GIGAI_CORD)
    c.rect(4, 12, 12, 13, GIGAI_CORD)
    return c


def substitute_badge_icon():
    """A Substitute's badge: a five-sided plate of dark wood, its point down, with a pale skull on it."""
    c = Canvas(16, 16)
    for y in range(1, 15):
        inset = 2 if y < 9 else y - 6
        c.rect(inset, y, 16 - inset, y + 1, DAIKOSHO_EDGE)
        if 1 < y < 13:
            c.rect(inset + 1, y, 15 - inset, y + 1, DAIKOSHO_WOOD)
    c.rect(5, 3, 11, 7, DAIKOSHO_SKULL)
    c.rect(6, 7, 10, 9, DAIKOSHO_SKULL)
    for x in (6, 9):
        c.rect(x, 5, x + 1, 6, VOID)
    c.rect(7, 8, 9, 9, DAIKOSHO_EDGE)
    return c


def tenshintai_icon():
    """The doll in the hand, seen from the front: a pale cloth figure with a blank head, its arms held a little off its
    sides, its far edges in shade, and a dark seam down its middle and round its waist."""
    c = Canvas(16, 16)
    for x0, y0, x1, y1 in ((6, 1, 10, 5), (5, 5, 11, 11), (3, 6, 4, 12), (12, 6, 13, 12), (4, 6, 5, 7), (11, 6, 12, 7),
                           (5, 11, 7, 15), (9, 11, 11, 15)):
        c.rect(x0, y0, x1, y1, TENSHINTAI_CLOTH)
    for x0, y0, x1, y1 in ((9, 1, 10, 5), (10, 5, 11, 11), (12, 6, 13, 12), (10, 11, 11, 15)):
        c.rect(x0, y0, x1, y1, TENSHINTAI_SHADE)
    c.rect(7, 5, 9, 11, TENSHINTAI_SEAM)
    c.rect(5, 9, 11, 10, TENSHINTAI_SEAM)
    return c


def gate_keeper(gate):
    """A drawing function for a gatekeeper's skin, in the player skin layout with wide arms: weathered skin on the head
    and arms, dark hair over the top, back and sides of the head and two rows down the face, two dark eyes, the keeper's
    robe over the body and legs, and a sash across the waist. Every overlay layer stays clear."""
    robe, sash = GATE_KEEPER_ROBES[gate]

    def draw():
        c = Canvas(64, 64)
        # Head, right arm and left arm in skin; body, right leg and left leg in the robe.
        for u, v, w, h, d in ((0, 0, 8, 8, 8), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4)):
            box(c, u, v, w, h, d, GATE_KEEPER_SKIN)
        for u, v, w, h, d in ((16, 16, 8, 12, 4), (0, 16, 4, 12, 4), (16, 48, 4, 12, 4)):
            box(c, u, v, w, h, d, robe)
        c.rect(16, 28, 40, 30, sash)              # the sash, round the body's net at the waist
        c.rect(8, 0, 16, 8, GATE_KEEPER_HAIR)     # the top of the head
        c.rect(0, 8, 8, 16, GATE_KEEPER_HAIR)     # its right side
        c.rect(16, 8, 32, 16, GATE_KEEPER_HAIR)   # its left side and back
        c.rect(8, 8, 16, 10, GATE_KEEPER_HAIR)    # two rows down the face
        c.rect(9, 12, 11, 13, VOID)               # the eyes, two pixels wide, either side of the middle
        c.rect(13, 12, 15, 13, VOID)
        return c
    draw.__name__ = "gate_keeper_" + GATE_NAMES[gate]
    return draw


def inner_hollow():
    """A Visored's inner Hollow, its host's white double, in the player skin layout with wide arms: white skin, and
    white hair over the top, back and sides of the head and down the face to its third row, over two black eyes with
    a yellow iris each, on the side nearest the nose. A white kosode with a black collar V on the chest and a black
    sash at the waist, its sleeves ending above white hands, and a white hakama down to straw soles. Every overlay
    layer (hat, jacket, sleeves, trousers) stays clear. It wears no mask: in canon its inner Hollow meets its host
    unmasked."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, INNER_SKIN)       # the head
    c.rect(8, 0, 16, 8, WHITE)              # the top of the head
    c.rect(0, 8, 8, 16, WHITE)              # its right side
    c.rect(16, 8, 32, 16, WHITE)            # its left side and back
    c.rect(8, 8, 16, 11, WHITE)             # the hair down the face, to its third row
    c.rect(9, 12, 11, 13, VOID)             # the eyes, two pixels wide, either side of the middle
    c.rect(13, 12, 15, 13, VOID)
    c.put(10, 12, HOLLOW_IRIS)
    c.put(13, 12, HOLLOW_IRIS)
    # Body: the kosode, its collars meeting in a black V with bare skin between, and a black sash all round.
    box(c, 16, 16, 8, 12, 4, INNER_ROBE)
    for x, y in [(21, 20), (22, 21), (23, 22), (23, 23), (26, 20), (25, 21), (24, 22), (24, 23)]:
        c.put(x, y, BLACK)
    c.rect(22, 20, 26, 21, INNER_SKIN)
    c.rect(23, 21, 25, 22, INNER_SKIN)
    c.rect(16, 28, 40, 30, BLACK)
    # Arms: sleeves to just above the wrist, so the hands show, and the palms beneath.
    box(c, 40, 16, 4, 12, 4, INNER_ROBE)
    c.rect(40, 30, 56, 32, INNER_SKIN)
    c.rect(48, 16, 52, 20, INNER_SKIN)
    box(c, 32, 48, 4, 12, 4, INNER_ROBE)
    c.rect(32, 62, 48, 64, INNER_SKIN)
    c.rect(40, 48, 44, 52, INNER_SKIN)
    # Legs: the hakama down to straw soles, under the feet and round their last row.
    box(c, 0, 16, 4, 12, 4, INNER_ROBE)
    c.rect(0, 31, 16, 32, STRAW)
    c.rect(8, 16, 12, 20, STRAW)
    box(c, 16, 48, 4, 12, 4, INNER_ROBE)
    c.rect(16, 63, 32, 64, STRAW)
    c.rect(24, 48, 28, 52, STRAW)
    return c


def zangetsu_spirit():
    """Zangetsu drawn out, in the player skin layout with wide arms: a weathered face under long, dark, wavy hair that
    falls past the jaw at the sides and down the back of the neck, dark glasses across the eyes and grey stubble on the
    jaw; a dark shirt, hands bare, and black boots. His long ragged coat is drawn on the overlays in Tensa Zangetsu's
    colours: the jacket closed to the chest and open below, its back under the hair, sleeves to the wrist with torn
    cuffs, and its skirt on the trouser layers down past the knee, torn along the hem and open at the front."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, ZANGETSU_SKIN)    # the head
    c.rect(8, 0, 16, 8, BLACK)              # the top of the head
    c.rect(0, 8, 8, 16, BLACK)              # the right side, hair to the jaw
    c.rect(16, 8, 32, 16, BLACK)            # the left side and the back
    c.rect(8, 8, 16, 10, BLACK)             # hair over the brow
    for x in range(8, 16, 3):               # its waves along the brow
        c.put(x, 10, BLACK)
    c.rect(9, 11, 15, 13, VOID)             # the glasses, the bridge between them
    c.put(12, 11, ZANGETSU_SKIN)
    mottle(c, 9, 14, 15, 16, ZANGETSU_STUBBLE, 2)
    box(c, 16, 16, 8, 12, 4, ZANGETSU_SHIRT)
    box(c, 40, 16, 4, 12, 4, ZANGETSU_SHIRT)
    c.rect(40, 30, 56, 32, ZANGETSU_SKIN)   # the hands
    c.rect(48, 16, 52, 20, ZANGETSU_SKIN)
    box(c, 32, 48, 4, 12, 4, ZANGETSU_SHIRT)
    c.rect(32, 62, 48, 64, ZANGETSU_SKIN)
    c.rect(40, 48, 44, 52, ZANGETSU_SKIN)
    for u, v in ((0, 16), (16, 48)):        # the legs, dark, in black boots from the shin
        box(c, u, v, 4, 12, 4, ZANGETSU_SHIRT)
        c.rect(u, v + 10, u + 16, v + 16, BLACK)
        c.rect(u + 8, v, u + 12, v + 4, BLACK)
    # The coat: the jacket layer, closed at the chest and open from the waist, the hair down its back's top rows.
    box(c, 16, 32, 8, 12, 4, COAT)
    c.rect(23, 42, 25, 48, CLEAR)
    for x in (17, 34, 38):
        c.rect(x, 37, x + 1, 48, COAT_FOLD)
    c.rect(32, 36, 40, 39, BLACK)
    # The sleeves, torn at the cuff.
    for u, v in ((40, 32), (48, 48)):
        box(c, u, v, 4, 12, 4, COAT)
        c.rect(u, v + 4, u + 1, v + 14, COAT_FOLD)
        ragged(c, u, u + 16, v + 14, COAT)
        c.rect(u, v + 15, u + 16, v + 16, CLEAR)
    # The skirt on the trouser layers, past the knee, torn at the hem and open at the front of each leg.
    for u, v in ((0, 32), (0, 48)):
        box(c, u, v, 4, 12, 4, COAT)
        c.rect(u + 5, v + 4, u + 7, v + 16, CLEAR)
        ragged(c, u, u + 16, v + 12, COAT)
        c.rect(u, v + 13, u + 16, v + 16, CLEAR)
        c.rect(u + 4, v, u + 12, v + 4, CLEAR)
    return c


def senbonzakura_spirit():
    """Senbonzakura drawn out, in the player skin layout with wide arms: a warrior in full armour, no skin of him showing.
    Under it dark cloth, gauntlets and boots; over his face a mask of dull steel, two dark slits for his eyes. On the
    overlays the armour itself, in dark violet plates laced with pale cord: a helmet, its brow crested in bronze and its
    guard down to his collar, open before the mask; a cuirass; shoulder plates and bracers; and a skirt of plates down to
    the knee, with greaves below it."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, WARRIOR_CLOTH)
    c.rect(8, 9, 16, 16, WARRIOR_MASK)
    for x0, x1 in ((9, 11), (13, 15)):
        c.rect(x0, 12, x1, 13, VOID)            # his eyes, in shadow under the mask's brow
        c.rect(x0, 11, x1, 12, WARRIOR_MASK_DARK)
    c.rect(10, 14, 14, 15, WARRIOR_MASK_DARK)   # the mask's mouth
    c.rect(8, 15, 16, 16, WARRIOR_MASK_DARK)
    for u, v, w in ((16, 16, 8), (40, 16, 4), (32, 48, 4), (0, 16, 4), (16, 48, 4)):
        box(c, u, v, w, 12, 4, WARRIOR_CLOTH)
    for u, v in ((40, 16), (32, 48), (0, 16), (16, 48)):    # gauntlets, and boots
        c.rect(u, v + 13, u + 16, v + 16, WARRIOR_PLATE)
        c.rect(u + 8, v, u + 12, v + 4, WARRIOR_PLATE)

    def plates(x0, x1, y0, y1):
        """Rows of plates, each three pixels high: a lit edge, the plate, and the cord that ties it to the next."""
        for y in range(y0, y1):
            c.rect(x0, y, x1, y + 1, WARRIOR_EDGE if (y - y0) % 3 == 0 else WARRIOR_PLATE)
            for x in range(x0, x1):
                if (y - y0) % 3 == 2 and x % 2 == 0:
                    c.put(x, y, WARRIOR_LACE)

    c.rect(40, 0, 48, 8, WARRIOR_PLATE)         # the helmet's bowl, ridged from brow to nape
    c.rect(43, 0, 45, 8, WARRIOR_EDGE)
    plates(32, 40, 8, 16)
    plates(48, 64, 8, 16)
    c.rect(40, 8, 48, 10, WARRIOR_EDGE)
    for x, y in ((41, 8), (42, 9), (43, 10), (44, 10), (45, 9), (46, 8)):
        c.put(x, y, BRONZE)
    plates(16, 40, 36, 46)                      # the cuirass, and its belt
    c.rect(16, 46, 40, 48, BRONZE)
    c.rect(20, 32, 28, 36, WARRIOR_PLATE)
    for u, v in ((40, 32), (48, 48)):           # the shoulder plates, standing out over the arm, and the bracers
        c.rect(u + 4, v, u + 8, v + 4, WARRIOR_EDGE)
        plates(u, u + 16, v + 4, v + 9)
        c.rect(u, v + 11, u + 16, v + 14, WARRIOR_MASK_DARK)
    for u, v in ((0, 32), (0, 48)):             # the skirt, and the greaves on his shins
        plates(u, u + 16, v + 4, v + 10)
        c.rect(u + 4, v + 11, u + 8, v + 16, WARRIOR_MASK_DARK)
    return c


def sode_no_shirayuki_spirit():
    """Sode no Shirayuki drawn out, in the player skin layout with wide arms, the figure the anime alone gives her: a pale
    woman, her very long pale hair down her back and past her shoulders, in a white kimono from her collar to the floor."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, SHIRAYUKI_HAIR)
    c.rect(9, 10, 15, 16, SHIRAYUKI_SKIN)       # her face between two falls of hair, parted over the brow
    c.rect(11, 9, 13, 10, SHIRAYUKI_SKIN)
    for x in (10, 13):
        c.put(x, 11, SHIRAYUKI_FOLD)
        c.put(x, 12, HYORIN_WRAP_DARK)
    c.rect(11, 14, 13, 15, rgb(206, 158, 170))
    c.rect(16, 0, 24, 8, SHIRAYUKI_SKIN)        # under the chin
    for u, v, w in ((16, 16, 8), (40, 16, 4), (32, 48, 4), (0, 16, 4), (16, 48, 4)):
        box(c, u, v, w, 12, 4, SNOW)
    for u, v in ((40, 16), (32, 48)):           # her hands
        c.rect(u, v + 14, u + 16, v + 16, SHIRAYUKI_SKIN)
        c.rect(u + 8, v, u + 12, v + 4, SHIRAYUKI_SKIN)
    kimono(c, (16, 32), [(40, 32), (48, 48)], [(0, 32), (0, 48)])
    box(c, 32, 0, 8, 8, 8, SHIRAYUKI_HAIR)      # the hair again, standing out about her face and down her back
    c.rect(41, 9, 47, 16, CLEAR)
    c.rect(48, 0, 56, 8, CLEAR)
    c.rect(32, 36, 40, 48, SHIRAYUKI_HAIR)
    for x, top, foot in ((34, 10, 16), (52, 10, 16), (57, 9, 16), (61, 11, 16), (33, 38, 47), (36, 37, 48), (38, 40, 46)):
        c.rect(x, top, x + 1, foot, SHIRAYUKI_FOLD)
    for x in (20, 27):
        c.rect(x, 36, x + 1, 41, SHIRAYUKI_HAIR)
    return c


def shinso_spirit():
    """Shinsō drawn out, in the player skin layout with wide arms: somebody thin, wound from crown to foot in white cloth as
    a short sword is, with its blue cord about his neck, waist and wrists. Of a face there is only the smile."""
    c = Canvas(64, 64)

    def wound(u, v, w, h, d, step):
        """Bands of cloth round a box of this net, each a pixel lower to the right, with a shadow under its edge."""
        box(c, u, v, w, h, d, SHINSO_CLOTH)
        for x in range(u, u + 2 * (w + d)):
            for y in range(v + d, v + d + h):
                if (y - v - d + (x - u) // 4) % step == 0:
                    c.put(x, y, SHINSO_CLOTH_SHADE)

    wound(0, 0, 8, 8, 8, 3)
    for x, y in ((9, 13), (10, 14), (11, 14), (12, 14), (13, 14), (14, 13)):    # the smile, ear to ear
        c.put(x, y, VOID)
    for u, v, w in ((16, 16, 8), (40, 16, 4), (32, 48, 4), (0, 16, 4), (16, 48, 4)):
        wound(u, v, w, 12, 4, 4)
    c.rect(16, 20, 40, 21, SHINSO_WRAP)         # the cord: at his neck, his waist with its knot, and his wrists
    c.rect(16, 28, 40, 29, SHINSO_WRAP)
    c.rect(23, 27, 25, 31, SHINSO_WRAP_DARK)
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 12, u + 16, v + 13, SHINSO_WRAP)
    for u, v in ((0, 16), (16, 48)):            # his feet, in the shade of the rest
        c.rect(u, v + 14, u + 16, v + 16, SHINSO_CLOTH_DARK)
    box(c, 16, 32, 8, 12, 4, CLEAR)
    for x, foot in ((33, 46), (34, 48), (37, 44)):      # the cloth's loose ends, down his back
        c.rect(x, 36, x + 1, foot, SHINSO_CLOTH_SHADE)
    return c


def ashisogi_jizo_spirit():
    """Ashisogi Jizō drawn out, in the player skin layout with wide arms: somebody all of gold with a baby's face, its eyes
    shut and its mouth violet, in a red cape with bare gold hands and feet."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, JIZO_GOLD)
    mottle(c, 0, 8, 32, 16, JIZO_GOLD_LIGHT, 7)
    for x, y, colour in ((9, 12, SHADE), (10, 12, SHADE), (13, 12, SHADE), (14, 12, SHADE), (9, 13, JIZO_BLUSH),
                         (14, 13, JIZO_BLUSH), (11, 14, JIZO_POISON), (12, 14, JIZO_POISON)):
        c.put(x, y, colour)
    for u, v, w in ((16, 16, 8), (40, 16, 4), (32, 48, 4), (0, 16, 4), (16, 48, 4)):
        box(c, u, v, w, 12, 4, JIZO_GOLD)
        mottle(c, u, v + 4, u + 2 * (w + 4), v + 16, JIZO_GOLD_DARK, 9, u)
    box(c, 16, 32, 8, 12, 4, JIZO_CAPE)             # the cape: over his body and down to his elbows, open in front
    c.rect(23, 37, 25, 48, CLEAR)
    c.rect(16, 46, 40, 47, JIZO_CAPE_DARK)
    for u, v in ((40, 32), (48, 48)):
        box(c, u, v, 4, 12, 4, JIZO_CAPE)
        c.rect(u, v + 10, u + 16, v + 11, JIZO_CAPE_DARK)
        c.rect(u, v + 11, u + 16, v + 16, CLEAR)
    return c


def ryujin_jakka_spirit():
    """Ryūjin Jakka drawn out, in the player skin layout with wide arms: an old man burnt black, embers glowing in the cracks
    of him, with two white-hot eyes and a long beard of flame."""
    c = Canvas(64, 64)
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4), (0, 16, 4, 12, 4),
                          (16, 48, 4, 12, 4)):
        box(c, u, v, w, h, d, ZANKA_CHAR)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, ZANKA_CHAR_LIGHT, 5, u)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, RYUJIN_RED, 11, v)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, RYUJIN_ORANGE, 23, u + v)
    for x in (9, 10, 13, 14):
        c.put(x, 11, ZANKA_ASH)                                 # his brows, over his eyes
        c.put(x, 12, RYUJIN_WHITE if x in (10, 13) else RYUJIN_YELLOW)
    c.rect(9, 14, 15, 16, RYUJIN_ORANGE)
    c.rect(10, 15, 14, 16, RYUJIN_YELLOW)
    for row, (x0, x1, colour) in enumerate(((21, 27, RYUJIN_YELLOW), (21, 27, RYUJIN_ORANGE), (22, 26, RYUJIN_ORANGE),
                                            (22, 26, RYUJIN_RED), (23, 25, RYUJIN_RED), (23, 25, RYUJIN_RED))):
        c.rect(x0, 20 + row, x1, 21 + row, colour)              # the beard goes on down his chest
    return c


def katen_kyokotsu_spirit():
    """Katen Kyōkotsu drawn out, in the player skin layout with wide arms: the tall one of the two, in a courtesan's robes that
    leave the shoulders bare, purple hair with a bone through it, and a patch over the right eye."""
    c = Canvas(64, 64)
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4), (0, 16, 4, 12, 4),
                          (16, 48, 4, 12, 4)):
        box(c, u, v, w, h, d, KATEN_SKIN)
    box(c, 0, 0, 8, 3, 8, KATEN_HAIR)                           # her hair, all down the back
    c.rect(24, 8, 32, 16, KATEN_HAIR)
    c.rect(0, 11, 2, 16, KATEN_HAIR)
    c.rect(22, 11, 24, 16, KATEN_HAIR)
    mottle(c, 0, 0, 32, 11, KATEN_HAIR_DARK, 3, 7)
    c.rect(0, 9, 8, 10, KATEN_BONE)                             # the bone through it
    c.rect(16, 9, 24, 10, KATEN_BONE)
    c.rect(8, 11, 12, 13, KATEN_BLACK)                          # the patch, its string, and the other eye
    c.put(12, 11, KATEN_BLACK)
    c.put(13, 12, KATEN_BONE)
    c.put(14, 12, KATEN_ROBE)
    c.rect(11, 14, 13, 15, KATEN_TASSEL)
    for x in range(16, 40):                                     # the robe, from under the shoulders, with a red sash
        for y in range(23, 32):
            c.put(x, y, KATEN_ROBE_DARK if (x * 3 + y * 5) % 11 == 0 else KATEN_ROBE)
        for y in (27, 28):
            c.put(x, y, KATEN_TASSEL if y == 27 else KATEN_GOLD)
    for u, v in ((40, 20), (32, 52)):                           # long sleeves
        for x in range(u, u + 16):
            for y in range(v + 4, v + 11):
                c.put(x, y, KATEN_GOLD if y == v + 10 else KATEN_ROBE_DARK if (x * 3 + y * 5) % 11 == 0 else KATEN_ROBE)
    for u, v in ((0, 20), (16, 52)):                            # and down to the feet
        for x in range(u, u + 16):
            for y in range(v, v + 11):
                c.put(x, y, KATEN_ROBE_DARK if (x * 3 + y * 5) % 11 == 0 else KATEN_ROBE)
    return c


def hozukimaru_spirit():
    """Hōzukimaru drawn out, in the player skin layout with wide arms: a huge brown man, bare to the waist, all muscle, his head
    shaved but for a topknot, a red tassel tied about his neck, and wide trousers the yellow of wax wood."""
    c = Canvas(64, 64)
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4), (0, 16, 4, 12, 4),
                          (16, 48, 4, 12, 4)):
        box(c, u, v, w, h, d, HOZUKI_SKIN)
    c.rect(11, 3, 13, 5, KATEN_BLACK)                           # the topknot
    for x in (9, 10, 13, 14):
        c.put(x, 11, KATEN_BLACK)
        c.put(x, 12, KATEN_BONE if x in (9, 14) else HOZUKI_RED)
    c.rect(10, 14, 14, 15, KATEN_BONE)                          # he grins
    c.put(9, 13, HOZUKI_SKIN_DARK)
    c.put(14, 13, HOZUKI_SKIN_DARK)
    c.rect(20, 23, 28, 24, HOZUKI_SKIN_DARK)                    # chest and belly
    c.rect(23, 20, 25, 30, HOZUKI_SKIN_DARK)
    for y in (25, 27):
        c.rect(21, y, 27, y + 1, HOZUKI_SKIN_DARK)
    c.rect(33, 20, 35, 29, HOZUKI_SKIN_DARK)
    c.rect(16, 20, 40, 21, HOZUKI_RED)                          # the tassel
    c.rect(22, 21, 26, 25, HOZUKI_RED)
    c.rect(22, 24, 23, 27, HOZUKI_RED_DARK)
    c.rect(24, 24, 25, 28, HOZUKI_RED_DARK)
    for u, v in ((40, 20), (32, 52)):                           # his arms
        for x in range(u, u + 16):
            c.put(x, v + 5, HOZUKI_SKIN_DARK)
            c.put(x, v + 9, HOZUKI_RED)
            c.put(x, v + 10, HOZUKI_RED_DARK if x % 2 else HOZUKI_RED)
    c.rect(16, 29, 40, 32, HOZUKI_WOOD)
    c.rect(16, 29, 40, 30, HOZUKI_RED_DARK)
    for u, v in ((0, 20), (16, 52)):
        for x in range(u, u + 16):
            for y in range(v, v + 9):
                c.put(x, y, HOZUKI_WOOD_DARK if x % 4 == 3 else HOZUKI_WOOD)
    return c


def tenken_spirit():
    """Tenken drawn out, in the player skin layout with wide arms: the giant no larger than a man, in his black plate and mask,
    his helmet in the hat's place."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, KATEN_BLACK)
    c.rect(8, 10, 16, 16, MYOO_MASK)
    for x in (9, 13):
        c.rect(x, 11, x + 2, 12, MYOO_EYE)
    c.rect(11, 12, 13, 14, MYOO_LACE)
    c.rect(9, 14, 15, 15, KATEN_BONE)
    for x in (10, 12, 14):
        c.put(x, 14, KATEN_BLACK)
    box(c, 32, 0, 8, 3, 8, MYOO_PLATE)
    c.rect(32, 10, 64, 11, BRONZE)
    c.rect(56, 11, 64, 15, MYOO_PLATE)                          # its skirt, down his neck
    c.rect(56, 14, 64, 15, MYOO_LACE)
    for u, v, w in ((16, 16, 8), (40, 16, 4), (32, 48, 4), (0, 16, 4), (16, 48, 4)):
        plated(c, u, v, w, 12, 4, 4)
    c.rect(22, 21, 26, 25, BRONZE)
    c.rect(23, 22, 25, 24, MYOO_EYE)
    for u, v in ((40, 20), (32, 52)):                           # his hands
        c.rect(u, v + 10, u + 16, v + 12, MYOO_LACE_DARK)
    return c


def suzumushi_spirit():
    """Suzumushi drawn out, in the player skin layout with wide arms: a slender figure in robes the colour of the night, a pale
    band over its eyes, wings folded down its back like a cricket's, and two feelers over its hair."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, SUZUMUSHI_SKIN)
    box(c, 0, 0, 8, 3, 8, SUZUMUSHI_WRAP_DARK)                  # its hair, longer behind
    c.rect(24, 8, 32, 16, SUZUMUSHI_WRAP_DARK)
    c.rect(0, 11, 32, 13, SUZUMUSHI_GLOW)                       # the band, all round
    c.rect(11, 14, 13, 15, SUZUMUSHI_NIGHT)
    for x in (41, 46):                                          # the feelers, in the hat's place: up the brow and back
        c.rect(x, 8, x + 1, 10, SUZUMUSHI_RING)
        c.rect(x, 0, x + 1, 8, SUZUMUSHI_RING)
    for u, v, w in ((16, 16, 8), (40, 16, 4), (32, 48, 4), (0, 16, 4), (16, 48, 4)):
        box(c, u, v, w, 12, 4, SUZUMUSHI_NIGHT)
        c.rect(u, v + 14, u + 2 * (w + 4), v + 15, SUZUMUSHI_WRAP_DARK)
    for i in range(4):                                          # the robe crossed over its chest, and a sash
        c.put(20 + i, 20 + i, SUZUMUSHI_WRAP)
        c.put(27 - i, 20 + i, SUZUMUSHI_WRAP)
    c.rect(16, 27, 40, 29, SUZUMUSHI_WRAP)
    for x in range(33, 39):                                     # wings
        c.rect(x, 21, x + 1, 27 + (x % 2), SUZUMUSHI_NIGHT_LIGHT if x % 2 else SUZUMUSHI_RING)
    for u, v in ((40, 20), (32, 52)):                           # its hands
        c.rect(u, v + 10, u + 16, v + 12, SUZUMUSHI_SKIN)
    return c


def sakanade_spirit():
    """Sakanade drawn out, in the player skin layout with wide arms: a hostess with gold hair cut straight at her chin and over
    her brow, laughing eyes, and a pink robe with a broad green sash; her two sides are not the same colour."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, SAKANADE_SKIN)
    box(c, 0, 0, 8, 2, 8, SAKANADE_PALE)
    c.rect(0, 8, 7, 15, SAKANADE_PALE)                          # the hair at both sides and behind
    c.rect(17, 8, 32, 15, SAKANADE_PALE)
    c.rect(8, 8, 16, 11, SAKANADE_PALE)
    for x in (9, 13):                                           # eyes shut with laughing, and the grin
        c.rect(x, 12, x + 2, 13, SAKANADE_WRAP_DARK)
    c.rect(10, 14, 14, 15, rgb(190, 74, 92))
    for u, v, w, half in ((16, 16, 8, SAKANADE_SCENT), (40, 16, 4, SAKANADE_SCENT), (32, 48, 4, SAKANADE_WRAP),
                          (0, 16, 4, SAKANADE_SCENT), (16, 48, 4, SAKANADE_WRAP)):
        box(c, u, v, w, 12, 4, half)
    c.rect(24, 20, 28, 32, SAKANADE_WRAP)
    c.rect(28, 20, 36, 32, SAKANADE_WRAP)
    for i in range(4):                                          # the robe crossed over her chest, and the sash
        c.put(20 + i, 20 + i, SAKANADE_PALE)
        c.put(27 - i, 20 + i, SAKANADE_PALE)
    c.rect(16, 26, 40, 29, SAKANADE_GOLD)
    for u, v in ((40, 20), (32, 52)):                           # her hands
        c.rect(u, v + 10, u + 16, v + 12, SAKANADE_SKIN)
    return c


def kinshara_spirit():
    """Kinshara drawn out, in the player skin layout with wide arms: a dancer of gold in white tights, a ruff about its neck,
    petals where a face would be, and nothing at all where a heart would."""
    c = Canvas(64, 64)
    box(c, 0, 0, 8, 8, 8, KINSHARA_GOLD)
    for y in range(8):                                          # five petals about a dark middle
        for x in range(8):
            dx, dy = x - 3.5, y - 3.5
            off, way = (dx * dx + dy * dy) ** 0.5, math.atan2(dy, dx)
            c.put(8 + x, 8 + y, KINSHARA_WRAP_DARK if off < 1.0 else KINSHARA_WRAP if off < 1.8
                  else KINSHARA_PALE if math.cos(5 * way + 1.57) > -0.3 else KINSHARA_GOLD_DARK)
    for u, v, w, colour in ((16, 16, 8, KINSHARA_GOLD), (40, 16, 4, KINSHARA_GOLD), (32, 48, 4, KINSHARA_GOLD),
                            (0, 16, 4, WHITE), (16, 48, 4, WHITE)):
        box(c, u, v, w, 12, 4, colour)
        for y in range(20, 32, 3):                              # wound of rope
            c.rect(u, v + y - 16, u + (24 if w == 8 else 16), v + y - 15, KINSHARA_GOLD_DARK if colour is KINSHARA_GOLD else KINSHARA_PALE)
    c.rect(16, 20, 40, 22, KINSHARA_PALE)
    c.rect(23, 23, 26, 26, rgb(40, 26, 16))
    c.rect(35, 23, 38, 26, rgb(40, 26, 16))
    for u, v in ((0, 16), (16, 48)):                            # its shoes
        c.rect(u, v + 14, u + 16, v + 16, KINSHARA_WRAP)
    return c


def tachikaze_spirit():
    """Tachikaze drawn out, in the player skin layout with wide arms: a broad man with grey hair cropped short, a lilac vest,
    grey trousers with a bronze ring at the belt, and white bandages about his fists and shins."""
    c = Canvas(64, 64)
    skin = rgb(222, 178, 142)
    box(c, 0, 0, 8, 8, 8, skin)
    box(c, 0, 0, 8, 2, 8, TACHIKAZE_GREY)
    c.rect(24, 8, 32, 13, TACHIKAZE_GREY)
    for x in (9, 13):                                           # brows drawn together, and eyes under them
        c.rect(x, 11, x + 2, 12, TACHIKAZE_GREY_DARK)
        c.put(x + (1 if x == 9 else 0), 12, TACHIKAZE_BRONZE_DARK)
    c.rect(10, 14, 14, 15, rgb(150, 100, 80))
    c.rect(13, 12, 14, 15, rgb(196, 140, 112))                  # a scar down his cheek
    box(c, 16, 16, 8, 12, 4, TACHIKAZE_LILAC)
    c.rect(16, 24, 40, 26, TACHIKAZE_LILAC_DARK)
    c.rect(16, 30, 40, 32, TACHIKAZE_GREY_DARK)
    c.rect(23, 30, 25, 32, TACHIKAZE_BRONZE)
    c.rect(22, 20, 26, 22, skin)
    for u, v in ((40, 16), (32, 48)):
        box(c, u, v, 4, 12, 4, skin)
        c.rect(u, v + 10, u + 16, v + 16, WHITE)
        c.rect(u, v + 12, u + 16, v + 13, TACHIKAZE_GREY)
    for u, v in ((0, 16), (16, 48)):
        box(c, u, v, 4, 12, 4, TACHIKAZE_GREY)
        c.rect(u, v + 11, u + 16, v + 14, WHITE)
        c.rect(u, v + 14, u + 16, v + 16, TACHIKAZE_GREY_DARK)
    return c


def kazeshini_spirit():
    """Kazeshini drawn out, in the player skin layout with wide arms: something thin and dark, all sinew, with white hair, a
    grin from ear to ear in a face of bone, and chains across its chest and round its wrists and ankles."""
    c = Canvas(64, 64)
    for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4), (0, 16, 4, 12, 4),
                          (16, 48, 4, 12, 4)):
        box(c, u, v, w, h, d, KAZESHINI_SKIN)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, KAZESHINI_SKIN_DARK, 4, u + v)
    box(c, 0, 0, 8, 4, 8, KAZESHINI_BONE)                       # its hair, longer down the back
    c.rect(24, 8, 32, 16, KAZESHINI_BONE)
    c.rect(0, 11, 24, 16, KAZESHINI_SKIN)
    c.rect(8, 10, 16, 16, KAZESHINI_BONE)                       # the face
    for x in (9, 10, 13, 14):
        c.put(x, 11, KAZESHINI_BLACK)
        c.put(x, 12, KAZESHINI_EYE if x in (10, 13) else KAZESHINI_BLACK)
    c.rect(8, 14, 16, 15, KAZESHINI_BLACK)                      # the grin, its corners up, and its teeth
    c.put(8, 13, KAZESHINI_BLACK)
    c.put(15, 13, KAZESHINI_BLACK)
    for x in range(9, 15, 2):
        c.put(x, 14, KAZESHINI_BONE)
    for i in range(12):                                         # two chains across the chest
        for x in (20 + i * 8 // 12, 27 - i * 8 // 12):
            c.put(x, 20 + i, KAZESHINI_LINK if i % 2 else KAZESHINI_IRON)
    for u, v, w in ((40, 29, 16), (32, 61, 16), (0, 30, 16), (16, 62, 16)):     # wrists and ankles
        for x in range(u, u + w):
            c.put(x, v, KAZESHINI_LINK if x % 2 else KAZESHINI_IRON)
    return c


def konjiki():
    """Konjiki Ashisogi Jizō on its model's 128x72 layout: the baby's head (14x14x13 at 0, 0) in gold, its eyes shut, blushing,
    with a violet mouth; the silver halo behind it (26x26 at 56, 0), a ring with studs; the chest in its red cape (16x13x9 at
    0, 28); the banded segments (12x11x8 at 50, 28, 10x9x7 at 0, 50 and 7x7x7 at 34, 50); a leg (3x4x3 at 62, 50); and a blade
    of its chest (1x1x10 at 62, 58)."""
    c = Canvas(128, 72)
    box(c, 0, 0, 14, 14, 13, JIZO_GOLD)
    mottle(c, 0, 0, 54, 27, JIZO_GOLD_LIGHT, 11)
    for x0 in (14, 21):                             # the shut eyes, a cheek under each, and the mouth between
        for x, y in ((x0, 19), (x0 + 1, 20), (x0 + 2, 20), (x0 + 3, 20), (x0 + 4, 19)):
            c.put(x, y, SHADE)
        c.rect(x0 + 1, 22, x0 + 4, 24, JIZO_BLUSH)
    c.rect(18, 23, 22, 25, JIZO_POISON_DARK)
    c.rect(19, 24, 21, 25, JIZO_POISON_LIGHT)
    c.rect(19, 14, 21, 15, JIZO_GOLD_DARK)          # the mark on its brow
    for y in range(26):
        for x in range(26):
            away = (2 * x - 25) ** 2 + (2 * y - 25) ** 2
            if 400 <= away <= 625:
                c.put(56 + x, y, SILVER if away < 540 else SILVER_SHADE)
            elif 256 <= away <= 400 and (abs(2 * x - 25) < 3 or abs(2 * y - 25) < 3 or abs(abs(2 * x - 25) - abs(2 * y - 25)) < 2):
                c.put(56 + x, y, SILVER_SHADE)      # studs on the inner side, eight round it
    box(c, 0, 28, 16, 13, 9, JIZO_CAPE)
    for x in range(0, 50, 4):                       # its folds
        c.rect(x, 37, x + 1, 50, JIZO_CAPE_DARK)
    c.rect(0, 48, 50, 50, JIZO_CAPE_DARK)
    c.rect(14, 37, 20, 48, JIZO_GOLD)               # open over the chest
    for u, v, w, h, d in ((50, 28, 12, 11, 8), (0, 50, 10, 9, 7), (34, 50, 7, 7, 7)):
        box(c, u, v, w, h, d, JIZO_GOLD)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, JIZO_GOLD_LIGHT, 13, u)
        c.rect(u, v + d, u + 1, v + d + h, JIZO_GOLD_DARK)                      # a band where it meets the next
        c.rect(u + 2 * d + w - 1, v + d, u + 2 * d + w, v + d + h, JIZO_GOLD_DARK)
        c.rect(u + d, v, u + d + 2 * w, v + 1, JIZO_GOLD_DARK)
        for x0 in (u + d // 2 - 1, u + d + w + d // 2 - 1):                      # a violet eyespot on either side
            c.rect(x0, v + d + 3, x0 + 3, v + d + 6, JIZO_POISON)
            c.put(x0 + 1, v + d + 4, JIZO_POISON_LIGHT)
    box(c, 62, 50, 3, 4, 3, JIZO_GOLD_DARK)
    box(c, 62, 58, 1, 1, 10, SILVER)
    return c


def zabimaru_spirit():
    """Zabimaru drawn out, on its model's 128x64 layout: red fur, in Hihiō Zabimaru's mane colour streaked with its gum,
    over the legs (a 5x12x5 box at 0, 0) and the long arms (5x25x5 at 0, 17), with dark palms and soles, the body
    (14x16x10 at 20, 0) and the shaggy mane over its shoulders (16x7x12 at 20, 26); the head (8x8x7 at 68, 0) with a
    bare face and the muzzle (5x4x4 at 98, 0); and the snake in Hihiō Zabimaru's segment, scaled down to each face of a
    tail segment (4x4x5 at 76, 15) and of its head (5x4x7 at 94, 15), with the segment's gum and teeth on its jaw (4x1x6
    at 98, 26)."""
    c = Canvas(128, 64)
    fur = ((0, 0, 5, 12, 5), (0, 17, 5, 25, 5), (20, 0, 14, 16, 10), (20, 26, 16, 7, 12), (68, 0, 8, 8, 7))
    for u, v, w, h, d in fur:
        box(c, u, v, w, h, d, HIHIO_MANE)
        mottle(c, u, v, u + 2 * (w + d), v + d + h, HIHIO_GUM, 5, u)
    c.rect(10, 0, 15, 5, ZABIMARU_PAW)      # a sole, and a palm
    c.rect(10, 17, 15, 22, ZABIMARU_PAW)
    c.rect(76, 8, 82, 13, ZABIMARU_FACE)    # the face under the brow, about the eyes
    c.rect(77, 9, 78, 10, VOID)
    c.rect(80, 9, 81, 10, VOID)
    box(c, 98, 0, 5, 4, 4, ZABIMARU_FACE)
    c.rect(102, 7, 107, 8, HIHIO_GUM)       # the mouth along the muzzle's foot
    segment = hihio_zabimaru_segment()
    for u, v, w, h, d in ((76, 15, 4, 4, 5), (94, 15, 5, 4, 7)):
        for x0, y0, x1, y1 in faces(u, v, w, h, d):
            for y in range(y0, y1):
                for x in range(x0, x1):
                    c.put(x, y, segment.get((x - x0) * 16 // (x1 - x0), (y - y0) * 16 // (y1 - y0)))
    box(c, 98, 26, 4, 1, 6, HIHIO_GUM)
    for x in range(104, 108, 2):            # teeth along the jaw's top, the snake's mouth
        c.put(x, 26, TOOTH)
    return c


def hollow_player_mask():
    """A Hollow player's mask (HollowMaskModel): a bone plate with dark eye holes, a ridge down the brow and gaps
    between the teeth along its lower edge; a jaw with teeth along its top; fangs, horns and a beak for the
    other three shapes."""
    c = Canvas(64, 32)
    box(c, 0, 0, 9, 7, 1, BONE)          # plate: front x 1-9, y 1-7
    c.rect(11, 1, 20, 8, BONE_SHADE)     # the plate's back, against the face
    box(c, 0, 8, 7, 2, 1, BONE_SHADE)    # jaw: front x 1-7, y 9-10
    box(c, 20, 5, 1, 3, 1, TOOTH)        # a fang (both fangs share the net)
    box(c, 20, 0, 1, 4, 1, BONE_SHADE)   # a horn (both horns share the net)
    c.put(21, 0, BONE)                   # the horn's tip (its top face)
    box(c, 24, 0, 3, 2, 3, BONE)         # beak
    c.rect(27, 3, 30, 5, BONE_SHADE)     # the beak's front
    c.rect(2, 3, 4, 5, VOID)             # eye holes, two pixels square, either side of x 5
    c.rect(7, 3, 9, 5, VOID)
    c.put(5, 1, MASK_LINE)               # a ridge down the brow
    c.put(5, 2, MASK_LINE)
    for x in (2, 4, 6, 8):               # gaps between the upper teeth, on the plate's last row
        c.put(x, 7, VOID)
    for x in (2, 4, 6):                  # and between the lower ones, on the jaw's top row
        c.put(x, 9, VOID)
    return c


def hollow_player_mask_eyes():
    """The ravenous glow: the mask's eye holes in red, drawn emissive over the mask. The rest stays clear."""
    c = Canvas(64, 32)
    c.rect(2, 3, 4, 5, EYE_RED)
    c.rect(7, 3, 9, 5, EYE_RED)
    return c


# The Visored's own masks (VisoredMaskModel), each on a 64x32 net of its own, in whiter bone than a Hollow's. A face plate
# is 9 wide and its front starts at x 1, y 1, the wearer's right first; x 5 is its middle. Each comes with the boxes that
# lie across the middle of the face, whose right half a half mask leaves out.
VISORED_PLATE, VISORED_FACE = (0, 0, 9, 7, 1), (0, 0, 9, 9, 1)


def visored_plate(plate, *boxes):
    """A canvas with this plate in bone, its rim and back in shade, and each of these further boxes in bone."""
    c = Canvas(64, 32)
    box(c, *plate, VISORED_SHADE)
    x0, y0, x1, y1 = faces(*plate)[3]
    c.rect(x0, y0, x1, y1, VISORED_BONE)
    for each in boxes:
        box(c, *each, VISORED_BONE)
    return c


def visored_skull():
    """The plain skull, the plate and the shut jaw of a Hollow player's mask: eye holes at x 2-3 and 7-8, y 3-4, and the
    jaw's front at x 1-7, y 9-10, under the plate's x 2-8."""
    return recoloured(hollow_player_mask, {BONE: VISORED_BONE, BONE_SHADE: VISORED_SHADE}, "visored_skull_base")()


def visored_striped():
    """Ichigo's: the skull with two red stripes down over the wearer's left eye, which is the texture's right."""
    c = visored_skull()
    for y in (1, 2, 5, 6, 7):            # through the eye hole, above and below it
        c.put(7, y, MASK_RED)
    for y in range(1, 8):                # beside it, at the plate's edge
        c.put(9, y, MASK_RED)
    c.put(6, 10, MASK_RED)               # on, under the first stripe (the jaw's x 6, y 9 is a gap)
    return c


def visored_pharaoh():
    """Shinji's: long eyes drawn out in black, a shut row of teeth, and a hood banded in black."""
    crown, neck, lappet = (20, 0, 11, 1, 9), (0, 10, 11, 12, 1), (24, 10, 1, 10, 8)
    c = visored_plate(VISORED_FACE, crown, neck, lappet)
    for hood in (crown, neck, lappet):
        paint_where(c, faces(*hood), MASK_INK, lambda x, y: y % 2 == 0)
    c.rect(29, 9, 40, 10, VISORED_BONE)  # the band over the brow
    c.rect(40, 0, 51, 9, VISORED_SHADE)  # the crown's underside
    for x in (2, 3, 7, 8):
        c.put(x, 4, VOID)
        c.put(x, 2, MASK_INK)
    for x in (1, 9):                     # the paint at the eyes' outer corners
        c.put(x, 5, MASK_INK)
    c.rect(5, 4, 6, 7, VISORED_SHADE)    # the nose
    for x in range(2, 9):
        c.put(x, 8, MASK_INK if x % 2 else TOOTH)
    c.rect(2, 9, 9, 10, VISORED_SHADE)
    return c


def visored_lozenge():
    """Lisa's: rows of a lozenge, blank but for a tall black cross."""
    rows = [(0, 0, 9, 3, 1), (20, 0, 7, 1, 1), (36, 0, 5, 1, 1), (48, 0, 3, 1, 1), (56, 0, 1, 1, 1)]
    c = Canvas(64, 32)
    for row in rows:
        box(c, *row, VISORED_SHADE)
        x0, y0, x1, y1 = faces(*row)[3]
        c.rect(x0, y0, x1, y1, VISORED_BONE)
    c.rect(2, 2, 9, 3, VOID)             # the cross: along the eyes, and up and down over the rows beside them
    c.rect(5, 1, 6, 4, VOID)
    c.put(24, 1, VOID)
    c.put(39, 1, VOID)
    return c


def visored_guard():
    """Kensei's: a flat guard with six slits in two columns, and its bands, shaded along the lower edge."""
    band, end = (20, 0, 1, 2, 9), (40, 0, 4, 2, 1)
    c = visored_plate(VISORED_FACE, band, end)
    for y in (3, 5, 7):
        c.rect(2, y, 5, y + 1, VOID)
        c.rect(6, y, 9, y + 1, VOID)
    for x, y in ((1, 1), (9, 1), (1, 9), (9, 9)):    # the corners, turned away from the light
        c.put(x, y, VISORED_SHADE)
    c.rect(20, 10, 40, 11, VISORED_SHADE)
    c.rect(40, 2, 50, 3, VISORED_SHADE)
    return c


def visored_hornet():
    """Mashiro's: black many-sided eyes with a glint, a banded brow, a ridged muzzle, and black jaws and feelers."""
    muzzle, eye = (0, 8, 5, 3, 1), (20, 0, 3, 5, 2)
    c = visored_plate(VISORED_PLATE, muzzle)
    box(c, *eye, MASK_INK)
    mottle(c, 20, 0, 30, 7, VOID, 2)
    c.put(23, 3, VISORED_SHADE)
    for part in ((30, 0, 1, 3, 1), (34, 0, 1, 4, 1), (38, 0, 1, 3, 1)):
        box(c, *part, MASK_INK)
    for y in (1, 3):                     # the bands between the eyes
        c.rect(4, y, 7, y + 1, MASK_INK)
    for x in (2, 4):                     # the muzzle's ridges, and the mouth under it
        c.rect(x, 9, x + 1, 11, VISORED_SHADE)
    c.rect(2, 11, 5, 12, VOID)
    return c


def visored_horned():
    """Hiyori's: the skull with a row of small lozenges over the eyes, and a horn ringed at its root."""
    c = visored_skull()
    box(c, 20, 0, 3, 2, 2, VISORED_SHADE)
    box(c, 30, 0, 1, 4, 1, VISORED_BONE)
    c.rect(20, 3, 30, 4, MASK_LINE)
    c.put(5, 1, VISORED_BONE)
    for x in range(1, 10):
        c.put(x, 2, MASK_INK if x % 2 else VISORED_BONE)
    return c


def visored_mouth(c, gum):
    """The broad open mouth an oni and a demon share (9 x 3 x 2 at 0, 8): a row of teeth between two lips."""
    box(c, 0, 8, 9, 3, 2, VISORED_BONE)
    c.rect(0, 11, 22, 12, gum)
    for x in range(2, 11):
        c.put(x, 11, TOOTH if x % 2 else VOID)


def visored_demon():
    """Hachigen's: round eyes ringed in red, furrows about a broad nose, tusks, and spikes with pale tips."""
    c = visored_plate(VISORED_PLATE, (28, 0, 3, 2, 2))
    visored_mouth(c, MASK_RED)
    box(c, 20, 0, 3, 3, 1, VISORED_BONE)
    c.rect(21, 2, 24, 3, MASK_RED)
    c.rect(22, 1, 23, 4, MASK_RED)
    c.put(22, 2, VOID)
    c.put(30, 3, VOID)                   # the nostrils
    c.put(32, 3, VOID)
    box(c, 38, 0, 1, 3, 1, TOOTH)
    box(c, 42, 0, 1, 4, 1, VISORED_SHADE)
    c.rect(42, 0, 46, 2, VISORED_BONE)
    for x in (2, 4, 6, 8):               # the furrows of the brow, and under the eyes
        c.put(x, 1, MASK_INK)
    for x in (1, 9):
        c.put(x, 6, MASK_INK)
    return c


def visored_beaked():
    """Rose's: round eyes set in dark rims, a seam down the brow, and the beak, with a line along it and two slits."""
    beak, length, tip = (20, 0, 5, 4, 2), (34, 0, 3, 3, 3), (46, 0, 1, 2, 3)
    c = visored_plate(VISORED_FACE, beak, length, tip)
    for x in (2, 7):
        c.rect(x, 3, x + 2, 5, VOID)
        c.rect(x, 5, x + 2, 6, MASK_LINE)
        c.rect(x, 2, x + 2, 3, MASK_LINE)
    c.rect(5, 1, 6, 3, VISORED_SHADE)
    for x0, x1, y in ((20, 22, 4), (27, 29, 4), (34, 37, 5), (40, 43, 5), (46, 49, 4), (50, 53, 4)):
        c.rect(x0, y, x1, y + 1, MASK_INK)    # where the beak shuts, on both its sides
    c.put(35, 3, VOID)
    c.put(41, 3, VOID)
    return c


def visored_oni():
    """Love's: narrow eyes under a brow drawn down to the middle, fangs, and horns ringed in black."""
    c = visored_plate(VISORED_PLATE, (20, 0, 9, 2, 1), (40, 0, 3, 2, 1), (60, 0, 1, 2, 1))
    visored_mouth(c, MASK_INK)
    for x in (2, 3, 7, 8):
        c.put(x, 4, VOID)
    for x in (1, 9):
        c.put(x, 5, MASK_INK)
    for x, y in ((21, 1), (22, 1), (23, 2), (24, 2), (26, 2), (27, 2), (28, 1), (29, 1)):    # the brows
        c.put(x, y, MASK_INK)
    c.rect(40, 2, 48, 3, VISORED_SHADE)
    box(c, 48, 0, 2, 3, 2, VISORED_SHADE)
    c.rect(48, 3, 56, 4, MASK_INK)
    box(c, 56, 0, 1, 3, 1, VISORED_BONE)
    return c


VISORED_MASKS = {
    "striped": (visored_striped, [VISORED_PLATE, (0, 8, 7, 2, 1)]),
    "pharaoh": (visored_pharaoh, [VISORED_FACE, (20, 0, 11, 1, 9), (0, 10, 11, 12, 1)]),
    "lozenge": (visored_lozenge, [(0, 0, 9, 3, 1), (20, 0, 7, 1, 1), (36, 0, 5, 1, 1), (48, 0, 3, 1, 1), (56, 0, 1, 1, 1)]),
    "guard": (visored_guard, [VISORED_FACE]),
    "hornet": (visored_hornet, [VISORED_PLATE, (0, 8, 5, 3, 1)]),
    "horned": (visored_horned, [VISORED_PLATE, (0, 8, 7, 2, 1), (20, 0, 3, 2, 2), (30, 0, 1, 4, 1)]),
    "demon": (visored_demon, [VISORED_PLATE, (0, 8, 9, 3, 2), (28, 0, 3, 2, 2), (42, 0, 1, 4, 1)]),
    "beaked": (visored_beaked, [VISORED_FACE, (20, 0, 5, 4, 2), (34, 0, 3, 3, 3), (46, 0, 1, 2, 3)]),
    "oni": (visored_oni, [VISORED_PLATE, (0, 8, 9, 3, 2), (20, 0, 9, 2, 1), (40, 0, 3, 2, 1)]),
}


def visored_half(draw, middle):
    """The half mask the Hollow forms when it seizes a soul before it is beaten (Ch. 165): the soul's own mask on the
    wearer's left alone. Each box across the middle of the face loses the wearer's right half of its net, but for the
    middle column of an odd one: top, bottom and front run from the wearer's right, the back the other way, and the
    right side goes whole."""
    def half():
        c = draw()
        for u, v, w, h, d in middle:
            top, bottom, right, front, _, back = faces(u, v, w, h, d)
            for x0, y0, _, y1 in (top, bottom, front):
                c.rect(x0, y0, x0 + w // 2, y1, CLEAR)
            c.rect(back[2] - w // 2, back[1], back[2], back[3], CLEAR)
            if w > 1:
                c.rect(*right, CLEAR)
        return c
    half.__name__ = draw.__name__ + "_half"
    return half


def mask_edge_reach(x, y):
    """Where a pixel of the edge lies against the oval a Hollow sees through: above 1 is outside it."""
    return ((x + 0.5 - 32) / 29) ** 2 + ((y + 0.5 - 16) / 13) ** 2


def hollow_mask_edge():
    """The inside of a Hollow's mask, seen in first person over the whole screen: bone outside an oval, shaded
    where it meets it, a bridge between the eye holes at the top middle and the ridge of the nose at the bottom.
    The middle stays clear."""
    c = Canvas(64, 32)
    for y in range(32):
        for x in range(64):
            reach = mask_edge_reach(x, y)
            if reach > 1.15:
                c.put(x, y, BONE)
            elif reach > 1.0:
                c.put(x, y, BONE_SHADE)
    c.rect(30, 0, 34, 5, BONE_SHADE)     # the bridge between the eye holes
    c.rect(31, 0, 33, 4, BONE)
    c.rect(30, 27, 34, 32, BONE_SHADE)   # the ridge of the nose
    c.rect(31, 28, 33, 32, BONE)
    return c


def hollow_mask_edge_cracked():
    """The same edge, cracked across the top left and the bottom right."""
    c = hollow_mask_edge()
    crack(c, [(3, 1), (7, 3), (10, 3), (13, 2)])
    crack(c, [(60, 30), (56, 28), (53, 30)])
    return c


def sekkiseki():
    """Sekkiseki: pale grey cut stone in two courses, the lower one's joint offset half a block, faintly flecked."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, SEKKISEKI)
    mottle(c, 0, 0, 16, 16, SEKKISEKI_FLECK, 5, seed=3)
    c.rect(0, 7, 16, 8, SEKKISEKI_SEAM)    # the joint between the courses
    c.rect(0, 15, 16, 16, SEKKISEKI_SEAM)  # the bottom joint, which meets the next block's top course
    c.rect(7, 0, 8, 7, SEKKISEKI_SEAM)     # the upper course's upright joint
    c.rect(15, 8, 16, 15, SEKKISEKI_SEAM)  # the lower course's, half a block along
    return c


def koryu():
    """The Kōryū: a see-through violet current, three brighter streaks wavering up the block, flecked with light."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, KORYU)
    for x0 in (2, 7, 12):
        for y in range(16):
            c.put(x0 + (1 if (y // 3 + x0) % 2 else 0), y, KORYU_STREAK)
    mottle(c, 0, 0, 16, 16, KORYU_GLINT, 11, seed=5)
    return c


def white_sand():
    """White sand: bone-pale grains, flecked darker and lighter in a fixed scatter."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, WHITE_SAND)
    mottle(c, 0, 0, 16, 16, WHITE_SAND_GRAIN, 11, seed=1)
    mottle(c, 0, 0, 16, 16, WHITE_SAND_GLINT, 17, seed=4)
    return c


def pressed_white_sand():
    """White sand pressed level: the sandstone's ground, faintly flecked."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, WHITE_SANDSTONE)
    mottle(c, 0, 0, 16, 16, WHITE_SAND_GRAIN, 11, seed=2)
    return c


def white_sandstone():
    """White sandstone's side: pressed sand in three layers, a darker band under each, its top rim smooth."""
    c = pressed_white_sand()
    for y in (3, 9, 15):
        c.rect(0, y, 16, y + 1, WHITE_SANDSTONE_BAND)
    c.rect(0, 0, 16, 2, WHITE_SAND)
    return c


def white_sandstone_top():
    """White sandstone's ends, and smooth white sandstone all over: level pressed sand with a rim on two edges."""
    c = pressed_white_sand()
    c.rect(0, 0, 16, 1, WHITE_SANDSTONE_BAND)
    c.rect(0, 0, 1, 16, WHITE_SANDSTONE_BAND)
    return c


def hueco_quartz():
    """Hueco quartz's side: a white mineral grained lengthways like wood, darker at its two edges."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, HUECO_QUARTZ)
    for x in (3, 7, 12):
        for y in range(16):
            if (y + x) % 7 != 0:
                c.put(x + (1 if (y // 4 + x) % 3 == 0 else 0), y, HUECO_QUARTZ_GRAIN)
    c.rect(0, 0, 1, 16, HUECO_QUARTZ_SEAM)
    c.rect(15, 0, 16, 16, HUECO_QUARTZ_SEAM)
    return c


def hueco_quartz_top():
    """Hueco quartz's ends: rings of growth like a cut trunk's, white on white."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, HUECO_QUARTZ)
    for inset, colour in ((0, HUECO_QUARTZ_SEAM), (3, HUECO_QUARTZ_GRAIN), (6, HUECO_QUARTZ_GRAIN)):
        c.rect(inset, inset, 16 - inset, inset + 1, colour)
        c.rect(inset, 15 - inset, 16 - inset, 16 - inset, colour)
        c.rect(inset, inset, inset + 1, 16 - inset, colour)
        c.rect(15 - inset, inset, 16 - inset, 16 - inset, colour)
    return c


def hueco_quartz_bricks():
    """Hueco quartz bricks: four courses of white bricks, each course's joints half a brick from the last's."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, HUECO_QUARTZ)
    mottle(c, 0, 0, 16, 16, HUECO_QUARTZ_GRAIN, 11, seed=6)
    for y in (3, 7, 11, 15):
        c.rect(0, y, 16, y + 1, HUECO_QUARTZ_SEAM)
        x = 7 if y % 8 == 3 else 15
        c.rect(x, y - 3, x + 1, y, HUECO_QUARTZ_SEAM)
    return c


def las_noches_stone():
    """Las Noches stone: long white blocks in two courses, the lower one's joint a quarter along, with a faint grain."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, LAS_NOCHES)
    mottle(c, 0, 0, 16, 16, LAS_NOCHES_GRAIN, 9, seed=4)
    c.rect(0, 7, 16, 8, LAS_NOCHES_SEAM)    # the joint between the courses
    c.rect(0, 15, 16, 16, LAS_NOCHES_SEAM)  # the bottom joint, which meets the next block's top course
    c.rect(11, 0, 12, 7, LAS_NOCHES_SEAM)   # the upper course's upright joint
    c.rect(3, 8, 4, 15, LAS_NOCHES_SEAM)    # the lower course's, a quarter along
    return c


def las_noches_tiles():
    """Las Noches tiles: four by four square white tiles, each lit along its top edge, with pale joints between."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, LAS_NOCHES)
    for i in (0, 4, 8, 12):
        c.rect(0, i, 16, i + 1, LAS_NOCHES_LIT)
    for i in (3, 7, 11, 15):
        c.rect(0, i, 16, i + 1, LAS_NOCHES_SEAM)
        c.rect(i, 0, i + 1, 16, LAS_NOCHES_SEAM)
    return c


def las_noches_trim():
    """Las Noches trim: a near-black stone with a faint grain and no joint, so two courses read as one band."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, LAS_NOCHES_TRIM)
    mottle(c, 0, 0, 16, 16, LAS_NOCHES_TRIM_GRAIN, 7, seed=2)
    return c


def hell_stone():
    """Hell stone: near-black rock, a dark red grain through it, and a few thin cracks a little redder."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, HELL_ROCK)
    mottle(c, 0, 0, 16, 16, HELL_ROCK_SHADE, 5, seed=1)
    mottle(c, 0, 0, 16, 16, HELL_ROCK_GRAIN, 11, seed=4)
    for x0, y0, x1, y1 in ((1, 3, 5, 5), (5, 5, 6, 9), (10, 1, 12, 4), (9, 12, 14, 10), (2, 13, 4, 15)):
        line(c, x0, y0, x1, y1, HELL_ROCK_CRACK)
    return c


def silbern_stone():
    """Silbern stone: pale blue-white ashlar in two courses, each block lit along its top, with frost in its corners."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, SILBERN)
    mottle(c, 0, 0, 16, 16, SILBERN_GRAIN, 9, seed=3)
    for top, joint in ((0, 11), (8, 4)):
        c.rect(0, top, 16, top + 1, SILBERN_LIT)
        c.rect(0, top + 7, 16, top + 8, SILBERN_SEAM)
        c.rect(joint, top, joint + 1, top + 8, SILBERN_SEAM)
        c.rect(joint + 1, top, joint + 2, top + 7, SILBERN_LIT)
    return c


def silbern_tiles():
    """Silbern tiles: one great slab of slate blue to a block, bevelled, with a fine inlaid square turned on its corner."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, SILBERN_TILE)
    mottle(c, 0, 0, 16, 16, SILBERN_TILE_GRAIN, 7, seed=5)
    c.rect(0, 0, 16, 1, SILBERN_TILE_LIT)
    c.rect(0, 0, 1, 16, SILBERN_TILE_LIT)
    c.rect(0, 15, 16, 16, SILBERN_TILE_SEAM)
    c.rect(15, 0, 16, 16, SILBERN_TILE_SEAM)
    for x0, y0, x1, y1 in ((8, 3, 12, 7), (12, 8, 8, 12), (7, 12, 3, 8), (3, 7, 7, 3)):
        line(c, x0, y0, x1, y1, SILBERN_TILE_LIT)
    return c


def silbern_pillar():
    """A Silbern pillar's side: five flutes, each shaded to its right."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, SILBERN)
    for x in range(0, 16, 4):
        c.rect(x, 0, x + 1, 16, SILBERN_LIT)
        c.rect(x + 2, 0, x + 3, 16, SILBERN_GRAIN)
        c.rect(x + 3, 0, x + 4, 16, SILBERN_SEAM)
    return c


def silbern_pillar_top():
    """A Silbern pillar's end: a square within a square."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, SILBERN_SEAM)
    c.rect(1, 1, 15, 15, SILBERN)
    c.rect(3, 3, 13, 13, SILBERN_SEAM)
    c.rect(4, 4, 12, 12, SILBERN_LIT)
    return c


def silbern_crest():
    """The Silbern crest: the Quincy's five-armed cross in blue on a framed stone."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, SILBERN_SEAM)
    c.rect(1, 1, 15, 15, SILBERN)
    c.rect(1, 1, 15, 2, SILBERN_LIT)
    # Up, to both sides, and two arms down and out.
    c.rect(7, 2, 9, 9, QUINCY_CREST)
    c.rect(3, 6, 13, 8, QUINCY_CREST)
    for x, y in ((6, 9), (5, 10), (5, 11), (4, 12), (4, 13)):
        c.rect(x, y, x + 2, y + 1, QUINCY_CREST)
        c.rect(14 - x, y, 16 - x, y + 1, QUINCY_CREST)
    c.rect(7, 7, 9, 9, QUINCY_CREST_LIT)
    c.put(7, 2, QUINCY_CREST_LIT)
    c.put(3, 6, QUINCY_CREST_LIT)
    c.put(12, 6, QUINCY_CREST_LIT)
    return c


def sun_gate():
    """The Gate of the Sun: a sheet of golden light, seen through, with slow bands of a paler gold rising in it."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            band = (x + 2 * y + (x * y) // 5) % 16
            c.put(x, y, SUN_LIGHT_PALE if band < 3 else SUN_LIGHT_MID if band < 8 else SUN_LIGHT)
    return c


def reiokyu_stone():
    """Reiokyu stone: one great white block, lit along its top and left, with a thin vein of gold wandering through it."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, REIOKYU)
    mottle(c, 0, 0, 16, 16, REIOKYU_GRAIN, 11, seed=2)
    c.rect(0, 0, 16, 1, REIOKYU_LIT)
    c.rect(0, 15, 16, 16, REIOKYU_SEAM)
    for x, y in ((3, 4), (4, 4), (5, 5), (11, 10), (12, 11), (13, 11)):
        c.put(x, y, REIOKYU_GOLD_LIT)
    return c


def reiokyu_tiles():
    """Reiokyu tiles: four white slabs to a block, a small golden square set where they meet."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, REIOKYU)
    mottle(c, 0, 0, 16, 16, REIOKYU_GRAIN, 9, seed=4)
    for at in (0, 8):
        c.rect(at, 0, at + 1, 16, REIOKYU_SEAM)
        c.rect(0, at, 16, at + 1, REIOKYU_SEAM)
    for x, y in ((8, 8), (0, 0), (0, 8), (8, 0)):
        c.rect(x, y, x + 1, y + 1, REIOKYU_GOLD)
    for x, y in ((7, 8), (9, 8), (8, 7), (8, 9)):
        c.put(x, y, REIOKYU_GOLD_LIT)
    return c


def reiokyu_pillar():
    """A Reiokyu pillar's side: red lacquer, rounded by its light, with a golden band at its foot."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, REIOKYU_RED)
    c.rect(3, 0, 6, 16, REIOKYU_RED_LIT)
    c.rect(0, 0, 1, 16, REIOKYU_RED_SHADE)
    c.rect(12, 0, 16, 16, REIOKYU_RED_SHADE)
    c.rect(0, 14, 16, 15, REIOKYU_GOLD)
    c.rect(3, 14, 6, 15, REIOKYU_GOLD_LIT)
    return c


def reiokyu_pillar_top():
    """A Reiokyu pillar's end: a golden plate in a red rim."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, REIOKYU_RED_SHADE)
    c.rect(1, 1, 15, 15, REIOKYU_RED)
    c.rect(3, 3, 13, 13, REIOKYU_GOLD_SHADE)
    c.rect(4, 4, 12, 12, REIOKYU_GOLD)
    c.rect(4, 4, 12, 5, REIOKYU_GOLD_LIT)
    return c


def reiokyu_crest():
    """The palace's crest: a golden ring open to a white heart, eight short rays about it, on a framed white stone."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, REIOKYU_GOLD_SHADE)
    c.rect(1, 1, 15, 15, REIOKYU)
    for y in range(16):
        for x in range(16):
            dx, dy = 2 * x - 15, 2 * y - 15
            out = dx * dx + dy * dy
            if 20 <= out < 66:
                c.put(x, y, REIOKYU_GOLD_LIT if dx + dy < 0 else REIOKYU_GOLD)
    for x, y in ((7, 2), (8, 2), (7, 13), (8, 13), (2, 7), (2, 8), (13, 7), (13, 8), (3, 3), (12, 3), (3, 12), (12, 12)):
        c.put(x, y, REIOKYU_GOLD)
    return c


def reiokyu_dais():
    """A dais' top: three golden rings on white stone, the innermost the brightest."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, REIOKYU)
    for y in range(16):
        for x in range(16):
            dx, dy = 2 * x - 15, 2 * y - 15
            out = math.isqrt(dx * dx + dy * dy)
            if out < 4:
                c.put(x, y, PALACE_SUN)
            elif 6 <= out < 8 or 13 <= out < 15:
                c.put(x, y, REIOKYU_GOLD_LIT)
            elif 10 <= out < 11:
                c.put(x, y, REIOKYU_GOLD)
    return c


def maw_skin():
    """The drawn-out skin about The Glutton's mouth and along its neck."""
    c = Canvas(8, 8)
    c.rect(0, 0, 8, 8, MAW_SKIN)
    for x, y in ((1, 2), (5, 1), (6, 4), (2, 5), (4, 3)):
        c.put(x, y, MAW_SKIN_SHADE)
    c.rect(0, 0, 8, 1, MAW_LIP)
    c.rect(0, 7, 8, 8, MAW_LIP)
    return c


def maw_gum():
    """The inside of The Glutton's jaws: dark red, the tongue lighter down its middle."""
    c = Canvas(8, 8)
    c.rect(0, 0, 8, 8, MAW_GUM)
    c.rect(2, 1, 6, 8, MAW_TONGUE)
    c.rect(3, 3, 5, 8, MAW_TONGUE_LIT)
    return c


def maw_tooth():
    """One of its teeth."""
    c = Canvas(8, 8)
    c.rect(0, 0, 8, 8, MAW_TOOTH)
    c.rect(0, 6, 8, 8, MAW_TOOTH_SHADE)
    return c


def emperors_cup():
    """The emperor's cup: its golden bowl with the Wandenreich's star on it, the blood in it, its foot, its stem, its inside."""
    c = Canvas(16, 16)
    c.rect(0, 0, 8, 8, REIOKYU_GOLD)
    c.rect(0, 0, 8, 1, REIOKYU_GOLD_LIT)
    c.rect(0, 5, 8, 6, CUP_SHADE)
    for x, y in ((3, 1), (4, 1), (2, 2), (3, 2), (4, 2), (5, 2), (3, 3), (4, 3), (2, 4), (5, 4)):
        c.put(x, y, CUP_CREST)
    c.rect(0, 8, 6, 14, REIOKYU_GOLD)
    c.rect(1, 9, 5, 13, REIOKYU_GOLD_LIT)
    c.rect(0, 14, 6, 16, CUP_SHADE)
    c.rect(6, 8, 7, 14, REIOKYU_GOLD_LIT)
    c.rect(7, 8, 8, 14, REIOKYU_GOLD)
    c.rect(8, 0, 16, 8, CUP_BLOOD)
    mottle(c, 8, 0, 16, 8, CUP_BLOOD_LIT, 9, seed=2)
    c.rect(8, 8, 16, 16, CUP_SHADE)
    return c


def palace_sun():
    """The Soul King Palace's sun: a white disc, a soft golden glow, and two thin rings of gold about it."""
    c = Canvas(128, 128)
    for y in range(128):
        for x in range(128):
            dx, dy = 2 * x - 127, 2 * y - 127
            out = math.isqrt(dx * dx + dy * dy)
            if out < 34:
                c.put(x, y, PALACE_SUN)
            elif 70 <= out < 74 or 104 <= out < 106:
                c.put(x, y, PALACE_SUN_GOLD[:3] + (170 if out < 80 else 110,))
            elif out < 100:
                fade = 150 - (out - 34) * 9 // 4
                if fade > 0:
                    c.put(x, y, PALACE_SUN_GOLD[:3] + (fade,))
    return c


# The Tenchuren's boxes, as in TenchurenModel: its pillar, its base and cap, the cap's step, its finial and its posts.
TENCHUREN_PILLAR = (0, 0, 22, 46, 22)
TENCHUREN_BASE = (0, 68, 26, 3, 26)
TENCHUREN_STEP = (0, 97, 16, 5, 16)
TENCHUREN_FINIAL = (88, 0, 4, 6, 4)
TENCHUREN_POST = (104, 0, 3, 46, 3)


def tenchuren():
    """The Tenchuren: white walls with two golden bands and a ring on each side, red posts, golden base, cap and finial."""
    c = Canvas(128, 128)
    box(c, *TENCHUREN_PILLAR, REIOKYU)
    for x0, y0, x1, y1 in faces(*TENCHUREN_PILLAR)[2:]:
        mottle(c, x0, y0, x1, y1, REIOKYU_GRAIN, 13)
        for y in (y0 + 5, y1 - 8):
            c.rect(x0, y, x1, y + 2, REIOKYU_GOLD)
            c.rect(x0, y, x1, y + 1, REIOKYU_GOLD_LIT)
        line(c, (x0 + x1) // 2, y0 + 7, (x0 + x1) // 2, y1 - 9, REIOKYU_SEAM)
        middle = (y0 + y1) // 2
        for y in range(middle - 7, middle + 7):
            for x in range(x0, x1):
                dx, dy = 2 * x - (x0 + x1 - 1), 2 * y - (2 * middle - 1)
                if 80 <= dx * dx + dy * dy < 150:
                    c.put(x, y, REIOKYU_GOLD)
    for part in (TENCHUREN_BASE, TENCHUREN_STEP, TENCHUREN_FINIAL):
        box(c, *part, REIOKYU_GOLD)
        for x0, y0, x1, y1 in faces(*part)[2:]:
            c.rect(x0, y0, x1, y0 + 1, REIOKYU_GOLD_LIT)
            c.rect(x0, y1 - 1, x1, y1, REIOKYU_GOLD_SHADE)
    box(c, *TENCHUREN_POST, REIOKYU_RED)
    for x0, y0, x1, y1 in faces(*TENCHUREN_POST)[2:]:
        c.rect(x0, y0, x0 + 1, y1, REIOKYU_RED_LIT)
        c.rect(x1 - 1, y0, x1, y1, REIOKYU_RED_SHADE)
    return c


def shadow_sun():
    """The Schatten Bereich's sun: a black disc, the shadow before it, with a cold rim that frays into four faint rays."""
    c = Canvas(64, 64)
    for y in range(64):
        for x in range(64):
            dx, dy = 2 * x - 63, 2 * y - 63
            out = math.isqrt(dx * dx + dy * dy)
            if out < 34:
                c.put(x, y, SHADOW_SUN_DARK)
            elif out < 38:
                c.put(x, y, SHADOW_SUN_RIM)
            else:
                ray = min(abs(dx), abs(dy)) * 6
                fade = max(0, 150 - (out - 38) * 10, 130 - (out - 38) * 5 - ray)
                if fade > 0 and out < 63:
                    c.put(x, y, SHADOW_SUN_GLOW[:3] + (min(fade, 150),))
    return c


def wahrwelt_sun():
    """Wahrwelt's sun: the shadow before it, a pale rim, and the Quincy's five rays about it, one of them straight down."""
    c = Canvas(128, 128)
    for y in range(128):
        for x in range(128):
            dx, dy = 2 * x - 127, 2 * y - 127
            out = math.isqrt(dx * dx + dy * dy)
            if out < 44:
                c.put(x, y, SHADOW_SUN_DARK)
            elif out < 49:
                c.put(x, y, SHADOW_SUN_RIM)
            elif out < 126:
                off = abs((int(math.degrees(math.atan2(dx, dy))) + 36) % 72 - 36)
                wide = 24 * (126 - out) // 77
                fade = max(120 - (out - 49) * 4, 190 - (out - 49) if off < wide else 0)
                if fade > 0:
                    c.put(x, y, (SHADOW_SUN_RIM if off * 2 < wide else SHADOW_SUN_GLOW)[:3] + (min(fade, 190),))
    return c


INVADER_GREEN = rgb(92, 242, 154)
INVADER_LINE = rgb(55, 184, 119)
INVADER_ROWS = ("..#.....#..", "...#...#...", "..#######..", ".##.###.##.", "###########", "#.#######.#", "#.#.....#.#", "...##.##...")


def digital_invader():
    """The great invader in the sky of Yukio's game, in eight rows of light, each with the lines of a screen across it."""
    c = Canvas(128, 128)
    for row, cells in enumerate(INVADER_ROWS):
        for column, cell in enumerate(cells):
            if cell != "#":
                continue
            for y in range(10):
                for x in range(10):
                    c.put(9 + column * 10 + x, 24 + row * 10 + y, INVADER_LINE if y % 3 == 2 else INVADER_GREEN)
    return c


def invader():
    """One small invader in white, for its row's colour: two frames side by side, its arms down and up."""
    c = Canvas(32, 16)
    for frame in range(2):
        rows = list(INVADER_ROWS)
        if frame:
            rows[4], rows[5], rows[6], rows[7] = "###########", "..#######..", "..#.....#..", ".#.......#."
            rows[2], rows[3] = "#.#######.#", "###.###.###"
        for y, cells in enumerate(rows):
            for x, cell in enumerate(cells):
                if cell == "#":
                    c.put(frame * 16 + 2 + x, 4 + y, rgb(255, 255, 255) if (x + y) % 5 else rgb(214, 214, 224))
    return c


def doll_icon():
    """The icon of a body made as small as a doll: a pink heart with a small one in it."""
    c = Canvas(18, 18)
    pink, light = rgb(255, 127, 182), rgb(255, 214, 232)
    for x, y, w in ((3, 3, 4), (10, 3, 4), (2, 4, 13), (2, 5, 13), (2, 6, 13), (2, 7, 13), (3, 8, 11), (4, 9, 9), (5, 10, 7), (6, 11, 5), (7, 12, 3), (8, 13, 1)):
        c.rect(x, y, x + w, y + 1, pink)
    for x, y, w in ((6, 5, 2), (9, 5, 2), (6, 6, 5), (7, 7, 3), (8, 8, 1)):
        c.rect(x, y, x + w, y + 1, light)
    return c


def old_friend_icon():
    """The icon of a soul that has an old friend it never met: an open book, a green bookmark in it."""
    c = Canvas(18, 18)
    cover, page, ink, green = rgb(92, 58, 34), rgb(244, 238, 222), rgb(172, 162, 146), rgb(98, 196, 128)
    c.rect(1, 5, 17, 15, cover)
    c.rect(2, 4, 16, 14, page)
    c.rect(8, 4, 10, 15, ink)
    for y in (6, 8, 10):
        c.rect(3, y, 7, y + 1, ink)
        c.rect(11, y, 15, y + 1, ink)
    c.rect(11, 2, 13, 13, green)
    c.put(11, 13, green)
    return c


def shadow_pool():
    """A pool of shadow from above: black, a blue swirl in it, its edge frayed and thin, the Quincy's blue on its rim."""
    c = Canvas(64, 64)
    for y in range(64):
        for x in range(64):
            dx, dy = 2 * x - 63, 2 * y - 63
            out = math.isqrt(dx * dx + dy * dy)
            fray = (x * 7 + y * 5 + (x ^ y) * 3) % 9
            if out + fray >= 62:
                continue
            arm = (int(math.degrees(math.atan2(dy, dx))) + out * 5) % 120
            if out + fray >= 56:
                c.put(x, y, SHADOW_POOL_RIM)
            elif 8 < out < 52 and arm < 16:
                c.put(x, y, SHADOW_POOL_SWIRL)
            else:
                c.put(x, y, SHADOW_POOL_DARK)
    return c


def sun_key():
    """A golden key laid aslant, a sun with eight rays for its bow."""
    c = Canvas(16, 16)
    for x, y in [(5, 0), (1, 1), (9, 1), (0, 5), (10, 5), (1, 9), (5, 10)]:
        c.put(x, y, SUN_KEY_LIGHT)
    for y in range(2, 9):
        for x in range(2, 9):
            out = (x - 5) ** 2 + (y - 5) ** 2
            if out <= 10:
                c.put(x, y, SUN_KEY_DARK if out > 6 else SUN_KEY_GOLD if out > 2 else SHADOW_POOL_SWIRL)
    for i in range(8, 15):
        c.put(i, i, SUN_KEY_GOLD)
        c.put(i, i - 1, SUN_KEY_LIGHT)
    for x, y in [(11, 13), (10, 14), (13, 15), (12, 14)]:
        c.put(x, y, SUN_KEY_DARK)
    return c


def oken():
    """A key of white bone laid aslant, its bow a ring about a red bead, with a red cord from it."""
    c = Canvas(16, 16)
    for y in range(1, 10):
        for x in range(1, 10):
            out = (x - 5) ** 2 + (y - 5) ** 2
            if out <= 17:
                c.put(x, y, HIHIO_BONE if out > 12 else VISORED_BONE if out > 4 else REIOKYU_RED)
    for i in range(8, 15):
        c.put(i, i, HIHIO_BONE)
        c.put(i, i - 1, VISORED_BONE)
    for x, y in [(11, 13), (10, 14), (13, 15), (12, 14)]:
        c.put(x, y, SUN_KEY_GOLD)
    for x, y in [(1, 9), (1, 10), (2, 11), (2, 12), (3, 13)]:
        c.put(x, y, REIOKYU_RED)
    return c


def black_iron():
    """Black iron: dark metal with a lit upper left edge, a dark lower right one, and a few flecks of old rust."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, BLACK_IRON)
    mottle(c, 0, 0, 16, 16, BLACK_IRON_GRAIN, 6, seed=3)
    mottle(c, 2, 2, 14, 14, BLACK_IRON_RUST, 23, seed=7)
    c.rect(0, 0, 16, 1, BLACK_IRON_LIT)
    c.rect(0, 0, 1, 16, BLACK_IRON_LIT)
    c.rect(0, 15, 16, 16, VOID)
    c.rect(15, 0, 16, 16, VOID)
    return c


def chain_strip(c, u, v, faces_wide, h):
    """Links of black iron down a strip of one-pixel faces: a link seen flat, then the next one's edge, by turns."""
    for face in range(faces_wide):
        for y in range(h):
            if (y + 2 * (face % 2)) % 4 != 3:
                c.put(u + face, v + y, BLACK_IRON_LIT if (y + face) % 4 == 0 else CHAIN_IRON)


def togabito(skin, shade, cloth, fold, mask, slit, whole):
    """A Togabito's skin, in the humanoid layout on 64 by 96: ashen skin with cracks in it, a rag at the waist, a hood on the
    hat layer; below, its iron collar, its mask (half gone unless whole), its ragged cloak and its chains."""
    def draw():
        c = Canvas(64, 96)
        for u, v, w, h, d in ((0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4)):
            box(c, u, v, w, h, d, skin)
            for x0, y0, x1, y1 in faces(u, v, w, h, d):
                mottle(c, x0, y0, x1, y1, shade, 5, seed=u)
        # The eyes, embers in dark pits.
        for x in (9, 13):
            c.rect(x, 11, x + 2, 13, VOID)
            c.put(x + (x == 9), 12, slit)
        c.rect(10, 14, 14, 15, shade)
        # The rag about the hips and thighs, torn at its hem.
        paint_where(c, [(16, 26, 40, 32), (0, 20, 16, 27)], cloth, lambda x, y: y < 25 + (x * 5) % 3 or y >= 26)
        paint_where(c, [(16, 26, 40, 32), (0, 20, 16, 25)], fold, lambda x, y: x % 4 == 1)
        # The hood: over the crown, the sides and the back of the head, open at the face.
        for x0, y0, x1, y1 in (faces(32, 0, 8, 8, 8)[i] for i in (0, 2, 4, 5)):
            c.rect(x0, y0, x1, y1, cloth)
            paint_where(c, [(x0, y0, x1, y1)], fold, lambda x, y: (x + y // 3) % 4 == 0)
        c.rect(40, 8, 48, 9, fold)
        # The collar, a band of black iron with a rivet to each few pixels.
        box(c, 0, 64, 9, 2, 5, CHAIN_IRON)
        paint_where(c, faces(0, 64, 9, 2, 5)[2:], BLACK_IRON_LIT, lambda x, y: x % 4 == 2 and y == 69)
        # The mask: a skull's face with slits for eyes and a row of teeth; a wretch's has lost its left half.
        box(c, 28, 64, 8, 8, 1, mask)
        mottle(c, 28, 64, 46, 73, BONE_SHADE if mask == BONE else BLACK_IRON_LIT, 9, seed=3)
        for x in (30, 34):
            c.rect(x, 68, x + 2, 70, VOID)
            c.put(x + (x == 30), 69, slit)
        paint_where(c, [(30, 71, 36, 73)], VOID, lambda x, y: x % 2 == 1)
        if not whole:
            paint_where(c, [(33, 65, 37, 73)], CLEAR, lambda x, y: x > 33 + (y % 3 == 0))
            c.rect(37, 64, 46, 73, CLEAR)
            c.rect(29, 64, 33, 65, mask)
        # The cloak, in folds, its hem in rags.
        for x0, y0, x1, y1 in faces(0, 73, 10, 16, 6)[2:]:
            paint_where(c, [(x0, y0, x1, y1)], cloth, lambda x, y: y < 95 - (x * 7 + 3) % 6)
            paint_where(c, [(x0, y0, x1, y1)], fold, lambda x, y: x % 3 == 0 and y < 95 - (x * 7 + 3) % 6)
        # Open down the front, over the rag.
        paint_where(c, [faces(0, 73, 10, 16, 6)[3]], CLEAR, lambda x, y: 8 + (y < 84) <= x < 14 - (y < 84))
        chain_strip(c, 48, 65, 4, 9)
        chain_strip(c, 52, 65, 4, 22)
        return c
    draw.__name__ = "togabito"
    return draw


def kushanada(embers):
    """A warden of Hell, in KushanadaModel's layout on 128 by 64, drawn twice as fine: old bone, ribs over the dark, a horned
    skull with a fire in each socket, and black iron at the neck and on one shoulder. Its fires alone, if embers."""
    def draw():
        c = Canvas(256, 128)
        ember, glow = rgb(170, 40, 16), rgb(255, 150, 40)
        old, worn, lit = rgb(190, 180, 156), rgb(138, 126, 106), rgb(222, 214, 192)

        def net(u, v, w, h, d):
            return [tuple(2 * at for at in face) for face in faces(u, v, w, h, d)]

        def fires(rects, test):
            paint_where(c, rects, glow if embers else ember, test)

        bones = ((0, 0, 10, 7, 16), (52, 0, 10, 9, 6), (0, 23, 8, 8, 8), (32, 23, 6, 2, 6), (56, 23, 4, 8, 4), (72, 23, 2, 8, 2),
                 (80, 23, 4, 2, 5), (98, 23, 3, 3, 3), (0, 39, 2, 8, 2), (8, 39, 2, 9, 2), (16, 39, 3, 2, 3), (28, 39, 1, 3, 1),
                 (66, 39, 1, 4, 2), (72, 39, 2, 2, 12), (100, 39, 2, 5, 2), (108, 39, 1, 4, 1))
        for u, v, w, h, d in bones if not embers else ():
            for x0, y0, x1, y1 in net(u, v, w, h, d):
                c.rect(x0, y0, x1, y1, old)
                mottle(c, x0, y0, x1, y1, worn, 9, seed=u + v)
                # Lit along its left edge, dark along its right and its foot, so that each bone looks round.
                c.rect(x0, y0, x0 + 1, y1, lit)
                c.rect(x1 - 1, y0, x1, y1, worn)
                c.rect(x0, y1 - 1, x1, y1, worn)
        # Ribs, two pixels each, with the dark between them: down the barrel's sides, across the chest.
        for u, v, w, h, d in bones[:2]:
            for i, (x0, y0, x1, y1) in enumerate(net(u, v, w, h, d)):
                if i < 2:
                    continue
                mid = (x0 + x1) // 2
                if u == 0 and i in (2, 4):
                    gap = lambda x, y, x0=x0, y0=y0: (x - x0) % 5 in (2, 3, 4) and y > y0 + 2
                else:
                    gap = lambda x, y, x0=x0, x1=x1, y0=y0, mid=mid: ((y - y0 + abs(x - mid) // 4) % 5 in (2, 3, 4)
                                                                     and x not in (x0, x1 - 1) and not mid - 2 <= x < mid + 2)
                if not embers:
                    paint_where(c, [(x0, y0, x1, y1)], VOID, gap)
                fires([(x0, y0, x1, y1)], lambda x, y, gap=gap: gap(x, y) and (x * 7 + y * 5) % 23 == 0)
        # The skull's face: deep slanted sockets with a fire in each, a nose, and long teeth.
        x0, y0, x1, y1 = net(0, 23, 8, 8, 8)[3]
        for left in (True, False):
            for step in range(5):
                x = x0 + 2 + step if left else x1 - 3 - step
                if not embers:
                    c.rect(x, y0 + 4 + step // 2, x + 1, y0 + 10, VOID)
            at = x0 + 4 if left else x1 - 6
            c.rect(at, y0 + 7, at + 2, y0 + 9, glow)
        if embers:
            return c
        c.rect(x0 + 7, y0 + 9, x0 + 9, y0 + 12, VOID)
        paint_where(c, [(x0, y0 + 12, x1, y1)], VOID, lambda x, y: (x - x0) % 3 == 2 or y == y0 + 12 and (x - x0) % 3 == 0)
        # A crack down the brow, a hollow at each temple, teeth along the sides, and nothing under it but the dark.
        for step, x in enumerate((8, 8, 9, 9, 8, 7, 8)):
            c.put(x0 + x, y0 + step, VOID)
        for i in (2, 4):
            sx0, sy0, sx1, sy1 = net(0, 23, 8, 8, 8)[i]
            c.rect(sx0 + 5, sy0 + 5, sx1 - 5, sy0 + 9, worn)
            c.rect(sx0 + 6, sy0 + 6, sx1 - 6, sy0 + 9, VOID)
            paint_where(c, [(sx0, sy0 + 13, sx1, sy1)], VOID, lambda x, y: x % 3 == 2)
        c.rect(*net(0, 23, 8, 8, 8)[1], VOID)
        c.rect(*net(32, 23, 6, 2, 6)[0], VOID)
        for i in (2, 3, 4):
            jx0, jy0, jx1, _ = net(32, 23, 6, 2, 6)[i]
            paint_where(c, [(jx0, jy0, jx1, jy0 + 2)], VOID, lambda x, y: x % 3 == 1)
        # The spine along its back and its tail.
        for x0, y0, x1, y1 in (net(0, 0, 10, 7, 16)[0], net(72, 39, 2, 2, 12)[0]):
            mid = (x0 + x1) // 2
            paint_where(c, [(x0, y0, x1, y1)], VOID, lambda x, y: y % 4 == 3 and abs(x - mid + 0.5) > 1)
        # Claws and horns, darker to their tips.
        for u, v, w, h, d in ((28, 39, 1, 3, 1), (108, 39, 1, 4, 1), (100, 39, 2, 5, 2)):
            for x0, y0, x1, y1 in net(u, v, w, h, d)[2:]:
                c.rect(x0, y0, x1, y1, CHAIN_IRON)
                c.rect(x0, y0, x0 + 1, y1, BLACK_IRON_LIT)
                paint_where(c, [(x0, y0, x1, y1)], BLACK_IRON, lambda x, y: y % 3 == 2)
        for x0, y0, x1, y1 in net(80, 23, 4, 2, 5)[2:]:
            paint_where(c, [(x0, y1 - 2, x1, y1)], CHAIN_IRON, lambda x, y: x % 3 != 2)
        # The iron: the shoulder's plate, rimmed and studded, the collar, and its broken chains.
        for u, v, w, h, d in ((40, 39, 6, 4, 7), (0, 51, 9, 2, 7)):
            for x0, y0, x1, y1 in net(u, v, w, h, d):
                c.rect(x0, y0, x1, y1, BLACK_IRON)
                mottle(c, x0, y0, x1, y1, BLACK_IRON_RUST, 13, seed=u)
                c.rect(x0, y0, x1, y0 + 1, BLACK_IRON_LIT)
                c.rect(x0, y1 - 1, x1, y1, VOID)
                paint_where(c, [(x0, y1 - 2, x1, y1 - 1)], BLACK_IRON_LIT, lambda x, y: x % 4 == 1)
        for face in range(4):
            for y in range(24):
                for x in range(2):
                    at = (y + 4 * (face % 2)) % 8
                    if at < 6 and (at in (0, 5) or face % 2 == 0):
                        c.put(64 + face * 2 + x, 104 + y, BLACK_IRON_LIT if x == 0 else CHAIN_IRON)
        return c
    draw.__name__ = "kushanada"
    return draw


def hell_link():
    """A Link of Hell: one heavy oval link of black iron on the slant, an ember of the pit still in it."""
    c = Canvas(16, 16)
    for x, y in ((9, 2), (10, 2), (11, 2), (12, 3), (13, 4), (13, 5), (13, 6), (12, 7), (11, 8), (10, 9), (9, 10), (8, 11),
                 (7, 12), (6, 13), (5, 13), (4, 13), (3, 12), (2, 11), (2, 10), (2, 9), (3, 8), (4, 7), (5, 6), (6, 5), (7, 4),
                 (8, 3)):
        c.put(x, y, CHAIN_IRON)
        c.put(x + (1 if x < 8 else -1), y + (1 if y < 8 else -1), BLACK_IRON if x >= 8 else BLACK_IRON_LIT)
    for x, y in ((9, 2), (8, 3), (7, 4), (6, 5), (5, 6), (4, 7), (3, 8), (2, 9)):
        c.put(x, y, BLACK_IRON_LIT)
    for x, y in ((12, 7), (6, 13)):
        c.put(x, y, rgb(190, 60, 24))
    return c


def chain_of_hell():
    """A Chain of Hell in the hand: links on the slant, a grip's ring at the foot and a three-clawed hook at the head."""
    c = Canvas(16, 16)
    for i in range(4):
        x, y = 3 + 2 * i, 12 - 2 * i
        c.put(x, y, BLACK_IRON_LIT)
        c.put(x + 1, y, CHAIN_IRON)
        c.put(x + 1, y - 1, CHAIN_IRON)
        c.put(x, y + 1, BLACK_IRON)
    for x, y in ((1, 13), (1, 14), (2, 15), (3, 15), (4, 14), (2, 12), (3, 13)):
        c.put(x, y, CHAIN_IRON)
    # The hook: a weight, and claws up, across and down from it.
    c.rect(10, 4, 13, 7, BLACK_IRON)
    c.rect(10, 4, 13, 5, BLACK_IRON_LIT)
    c.put(11, 5, rgb(190, 60, 24))
    for x, y in ((9, 3), (8, 2), (9, 1), (10, 0), (13, 3), (14, 2), (15, 2), (13, 7), (14, 8), (15, 7), (15, 6)):
        c.put(x, y, BLACK_IRON_LIT if x < 11 else CHAIN_IRON)
    return c


def hell_hook():
    """The thrown hook, in HellHookRenderer's layout on 32 by 16: black iron, its claws lit along their edges."""
    c = Canvas(32, 16)
    for u, v, w, h, d in ((0, 0, 3, 3, 5), (0, 8, 1, 4, 1), (4, 8, 1, 1, 4)):
        box(c, u, v, w, h, d, CHAIN_IRON)
        for x0, y0, x1, y1 in faces(u, v, w, h, d):
            c.rect(x0, y0, x1, y0 + 1, BLACK_IRON_LIT)
            mottle(c, x0, y0, x1, y1, BLACK_IRON, 3, seed=u + v)
    return c


def hell_chain():
    """A chain of Hell along a strip, for HellChain: the left half shows its links face on, the right half edge on."""
    c = Canvas(16, 16)
    for u, turned in ((0, 0), (8, 8)):
        for top in (0, 8):
            y0 = top + turned // 2
            for y in range(6):
                row = (y0 + y) % 16
                for x in ((3, 4) if y in (0, 5) else (2, 5)):
                    c.put(u + x, row, CHAIN_IRON)
                    c.put(u + x - (x < 4), row, BLACK_IRON_LIT)
            for y in range(-2, 2):
                c.rect(u + 3, (y0 + y) % 16, u + 5, (y0 + y) % 16 + 1, BLACK_IRON)
    return c


def las_noches_sky():
    """Las Noches sky: a clear day blue crossed by fine diagonal stripes of haze, every fourth fleck a pale wisp."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, LAS_NOCHES_SKY)
    mottle(c, 0, 0, 16, 16, LAS_NOCHES_SKY_HAZE, 4, seed=1)
    mottle(c, 0, 0, 16, 16, LAS_NOCHES_SKY_WISP, 16, seed=5)
    return c


def las_noches_screen():
    """A screen of Las Noches' control rooms: in a dark frame, a hall in violet light seen from above, lined as a picture sent."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, LAS_NOCHES_TRIM)
    c.rect(1, 1, 15, 15, rgb(52, 40, 84))
    c.rect(1, 9, 15, 15, rgb(120, 98, 176))
    paint_where(c, [(1, 9, 15, 15)], rgb(154, 132, 206), lambda x, y: (x - 8) * (15 - y) % 5 == 0)
    for x in (3, 7, 11):
        c.rect(x, 3, x + 2, 10, rgb(172, 154, 218))
        c.rect(x, 3, x + 1, 10, rgb(212, 200, 240))
    paint_where(c, [(1, 1, 15, 15)], rgb(38, 30, 64), lambda x, y: y % 4 == 2 and x % 2 == 0)
    return c


def white_plaster():
    """White plaster: one flat white with a faint grain in a fixed scatter."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, PLASTER)
    mottle(c, 0, 0, 16, 16, PLASTER_GRAIN, 11, seed=3)
    return c


def roof_tiles():
    """Roof tiles: rounded tiles in columns, each with a lit ridge and a dark channel, laid in four courses, each
    course's lower edge throwing a shadow on the next."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, ROOF_TILE)
    for x in (0, 4, 8, 12):
        c.rect(x + 1, 0, x + 2, 16, ROOF_TILE_RIDGE)
        c.rect(x + 3, 0, x + 4, 16, ROOF_TILE_SHADOW)
    for y in (3, 7, 11, 15):
        c.rect(0, y, 16, y + 1, ROOF_TILE_SHADOW)
    return c


def shoji():
    """Shōji: see-through paper on a dark wooden lattice of three by three panes, its frame on every edge, so shōji in a
    row read as one screen through the pane's cut-out."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, SHOJI_PAPER)
    for i in (0, 5, 10, 15):
        c.rect(i, 0, i + 1, 16, SHOJI_FRAME)
        c.rect(0, i, 16, i + 1, SHOJI_FRAME)
    return c


def shoji_top():
    """The top and bottom edge of a shōji pane, and its post: the frame's bare wood."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, SHOJI_FRAME)
    return c


def shoji_door(lower):
    """A half of the shōji door: a shōji panel in a frame two pixels wide, its lattice running on from half to half;
    the lower half ends in a wooden kick panel, with the pull above it."""
    def draw():
        c = shoji()
        c.rect(0, 0, 2, 16, SHOJI_FRAME)
        c.rect(14, 0, 16, 16, SHOJI_FRAME)
        if lower:
            c.rect(0, 10, 16, 16, SHOJI_PANEL)
            c.rect(0, 15, 16, 16, SHOJI_FRAME)
            c.rect(12, 6, 13, 8, SHOJI_FRAME)
        else:
            c.rect(0, 0, 16, 2, SHOJI_FRAME)
        return c
    draw.__name__ = "shoji_door_" + ("bottom" if lower else "top")
    return draw


def shoji_door_icon():
    """The shōji door's item: a narrow shōji panel with its kick panel."""
    c = Canvas(16, 16)
    c.rect(3, 0, 13, 16, SHOJI_FRAME)
    c.rect(4, 1, 12, 11, SHOJI_PAPER)
    for x in (6, 9):
        c.rect(x, 1, x + 1, 11, SHOJI_FRAME)
    for y in (4, 7):
        c.rect(4, y, 12, y + 1, SHOJI_FRAME)
    c.rect(4, 12, 12, 15, SHOJI_PANEL)
    return c


def great_gate():
    """A great gate's face: pale Sekkiseki slabs, a joint down the middle, crossed by an iron band with two studs, so a
    gate ten blocks across reads as boards banded at every block."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, SEKKISEKI)
    mottle(c, 0, 0, 16, 16, SEKKISEKI_FLECK, 7, seed=2)
    c.rect(7, 0, 8, 16, SEKKISEKI_SEAM)
    c.rect(0, 6, 16, 9, GATE_IRON)
    for x in (3, 11):
        c.put(x, 7, GATE_STUD)
    return c


def wicket(lower):
    """A half of the wicket: dark oak boards with joints between them and a darker frame at the sides, an iron strap
    across each half; the lower one has a ring to pull it by."""
    def draw():
        c = Canvas(16, 16)
        c.rect(0, 0, 16, 16, WICKET_WOOD)
        for x in (0, 5, 10, 15):
            c.rect(x, 0, x + 1, 16, WICKET_JOINT)
        if lower:
            c.rect(0, 11, 16, 13, GATE_IRON)
            c.rect(0, 15, 16, 16, WICKET_JOINT)
            c.rect(11, 3, 13, 5, GATE_STUD)
        else:
            c.rect(0, 3, 16, 5, GATE_IRON)
            c.rect(0, 0, 16, 1, WICKET_JOINT)
        return c
    draw.__name__ = "wicket_" + ("bottom" if lower else "top")
    return draw


def wicket_icon():
    """The wicket's item: a narrow door of dark boards with two iron straps and the ring."""
    c = Canvas(16, 16)
    c.rect(4, 0, 12, 16, WICKET_WOOD)
    c.rect(7, 0, 8, 16, WICKET_JOINT)
    for y in (3, 12):
        c.rect(4, y, 12, y + 1, GATE_IRON)
    c.put(10, 8, GATE_STUD)
    return c


def tatami():
    """Tatami's face: straw woven in rows across the mat, with a dark cloth edge down its two long sides."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, TATAMI)
    for y in range(0, 16, 2):
        c.rect(2, y, 14, y + 1, TATAMI_WEAVE)
    c.rect(0, 0, 2, 16, TATAMI_EDGE)
    c.rect(14, 0, 16, 16, TATAMI_EDGE)
    return c


def tatami_side():
    """Tatami's sides: the pressed straw of its core, in layers."""
    c = Canvas(16, 16)
    c.rect(0, 0, 16, 16, TATAMI_WEAVE)
    for y in (1, 5, 9, 13):
        c.rect(0, y, 16, y + 2, TATAMI)
    return c


# Each division's glyph, in the divisions' order, as straight strokes (x0, y0, x1, y1), both ends included, in the
# 9 by 12 box inside the banner's cloth: the numerals 一 to 十; 十一 to 十三 written 十 over the units, as a hanging
# banner reads top to bottom; 鬼 for the Kidō Corps, 隠 for the Onmitsukidō and 〇 for Zero.
DIVISION_GLYPHS = {
    "first": [(0, 5, 8, 5)],  # 一
    "second": [(1, 3, 7, 3), (0, 8, 8, 8)],  # 二
    "third": [(1, 2, 7, 2), (2, 5, 6, 5), (0, 8, 8, 8)],  # 三
    "fourth": [(0, 2, 8, 2), (0, 2, 0, 9), (8, 2, 8, 9), (0, 9, 8, 9),
               (3, 2, 3, 5), (3, 5, 1, 7), (5, 2, 5, 7), (5, 7, 7, 7)],  # 四
    "fifth": [(1, 2, 7, 2), (3, 2, 3, 9), (3, 5, 7, 5), (7, 5, 7, 9), (0, 9, 8, 9)],  # 五
    "sixth": [(4, 1, 5, 2), (0, 4, 8, 4), (3, 6, 0, 9), (5, 6, 8, 9)],  # 六
    "seventh": [(0, 4, 8, 4), (3, 1, 3, 9), (4, 10, 7, 10), (8, 10, 8, 9)],  # 七
    "eighth": [(3, 1, 3, 4), (3, 4, 0, 9), (5, 1, 6, 4), (6, 4, 8, 9)],  # 八
    "ninth": [(3, 1, 3, 4), (3, 4, 0, 10), (0, 3, 5, 3), (5, 3, 5, 9), (6, 10, 7, 10), (8, 10, 8, 8)],  # 九
    "tenth": [(4, 1, 4, 9), (0, 4, 8, 4)],  # 十
    "eleventh": [(4, 0, 4, 4), (0, 2, 8, 2), (0, 9, 8, 9)],  # 十一
    "twelfth": [(4, 0, 4, 4), (0, 2, 8, 2), (1, 7, 7, 7), (0, 11, 8, 11)],  # 十二
    "thirteenth": [(4, 0, 4, 4), (0, 2, 8, 2), (1, 7, 7, 7), (2, 9, 6, 9), (0, 11, 8, 11)],  # 十三
    "kido_corps": [(4, 0, 3, 1), (0, 2, 6, 2), (0, 4, 6, 4), (0, 6, 6, 6), (0, 2, 0, 6), (3, 2, 3, 6), (6, 2, 6, 6),
                   (2, 7, 0, 11), (4, 7, 4, 10), (5, 11, 8, 11), (7, 7, 6, 8), (8, 8, 8, 8), (6, 9, 8, 9)],  # 鬼
    "onmitsukido": [(0, 0, 0, 11), (0, 0, 2, 0), (2, 1, 1, 2), (2, 3, 2, 4), (1, 5, 1, 5),
                    (5, 0, 8, 0), (4, 1, 4, 1), (6, 1, 6, 1), (8, 1, 8, 1),
                    (4, 3, 8, 3), (8, 3, 8, 7), (5, 5, 8, 5), (4, 7, 8, 7),
                    (6, 9, 6, 9), (8, 9, 8, 10), (4, 10, 5, 10), (5, 11, 7, 11)],  # 隠
    "zero": [(2, 1, 6, 1), (6, 1, 8, 3), (8, 3, 8, 7), (8, 7, 6, 9),
             (6, 9, 2, 9), (2, 9, 0, 7), (0, 7, 0, 3), (0, 3, 2, 1)],  # 〇
}


def division_banner(name):
    """A division's banner, for its block and its item: white cloth eleven pixels wide on a dark rod a pixel longer
    each side, the division's glyph in black inside a pixel's margin of cloth, and clear around them so the wall
    behind shows."""
    def draw():
        c = Canvas(16, 16)
        c.rect(1, 0, 14, 2, BANNER_ROD)
        c.rect(2, 2, 13, 16, BANNER_CLOTH)
        for x0, y0, x1, y1 in DIVISION_GLYPHS[name]:
            line(c, 3 + x0, 3 + y0, 3 + x1, 3 + y1, BANNER_INK)
        return c
    draw.__name__ = "division_banner_" + name
    return draw


def lieutenant_badges():
    """The badges GoteiLayer draws, four pixels to one of the model's: the nets of thirteen plates 13 wide and 16 high, nine
    to a row, each with its division's glyph on the outer face, and after them the net of the band, knotted in front."""
    c = Canvas(256, 64)
    plates = set()
    for i, glyph in enumerate(list(DIVISION_GLYPHS.values())[:13]):
        u, v = 28 * (i % 9), 32 * (i // 9)
        box(c, u, v, 1, 16, 13, BADGE_EDGE)
        x0, y0, x1, y1 = faces(u, v, 1, 16, 13)[4]
        c.rect(x0 + 1, y0 + 1, x1 - 1, y1 - 1, BADGE_WOOD)
        for x in (x0 + 3, x0 + 8, x0 + 11):
            c.rect(x, y0 + 1, x + 1, y1 - 1, BADGE_GRAIN)
        for ax, ay, bx, by in glyph:
            line(c, x0 + 2 + ax, y0 + 2 + ay, x0 + 2 + bx, y0 + 2 + by, BANNER_INK)
        plates.add(tuple(tuple(row[x0:x1]) for row in c.rows[y0:y1]))
    assert len(plates) == 13, "two divisions' plates are alike"
    box(c, 112, 32, 16, 8, 16, BADGE_BAND)
    c.rect(112, 51, 176, 52, BADGE_FOLD)
    x0, y0, x1, y1 = faces(112, 32, 16, 8, 16)[3]
    c.rect(x0 + 6, y0 + 2, x0 + 10, y0 + 6, BADGE_FOLD)
    for dx in (5, 10):  # the knot's two ends
        line(c, x0 + dx, y0 + 5, x0 + dx + (dx - 7) // 2, y1 - 1, BADGE_FOLD)
    return c


def captain_haori(name):
    """A division's captain's haori as HaoriModel wears it, four pixels to one of the model's: the body, open in front, the
    net of both sleeves, which end short of the garb's cuffs, and the skirt's back and sides, white and then lined. On the
    back, in the Gotei's rhombus, is the glyph of the division's banner, half as large again and two pixels thick."""
    def draw():
        c = Canvas(256, 256)
        top, _, right, front, left, back = faces(64, 64, 32, 48, 16)
        for x0, y0, x1, y1 in (top, right, front, left, back):
            c.rect(x0, y0, x1, y1, HAORI_WHITE)
        x0, y0, x1, y1 = front
        for y in range(y0, y1):  # the collar's two edges, drawing apart down to the chest
            half = min(10, 4 + (y - y0) // 3)
            c.rect(x0 + 14 - half, y, x1 - 14 + half, y + 1, HAORI_FOLD)
            c.rect(x0 + 16 - half, y, x1 - 16 + half, y + 1, CLEAR)
        c.rect(176, 64, 192, 80, HAORI_WHITE)
        c.rect(160, 80, 224, 116, HAORI_WHITE)
        c.rect(160, 114, 224, 116, HAORI_FOLD)
        for u, cloth, fold in ((0, HAORI_WHITE, HAORI_FOLD), (96, HAORI_LINING, HAORI_LINING)):
            _, _, right, _, left, tail = faces(u, 128, 32, 24, 16)
            for x0, y0, x1, y1 in (right, left, tail):
                c.rect(x0, y0, x1, y1, cloth)
                c.rect(x0, y1 - 2, x1, y1, fold)
                for x in range(x0 + 7, x1, 9):
                    c.rect(x, y0 + 6, x + 1, y1, fold)
        x0, y0, x1, _ = back
        for ax, ay, bx, by in ((15, 3, 0, 24), (0, 25, 15, 46)):  # the rhombus's left edges, and their likeness
            for x in (0, 1):
                line(c, x0 + ax + x, y0 + ay, x0 + bx + x, y0 + by, BANNER_INK)
                line(c, x1 - 1 - ax - x, y0 + ay, x1 - 1 - bx - x, y0 + by, BANNER_INK)
        ends = [y for stroke in DIVISION_GLYPHS[name] for y in stroke[1::2]]
        x0, y0 = x0 + 9, y0 + 23 - 3 * (min(ends) + max(ends)) // 4
        for ax, ay, bx, by in DIVISION_GLYPHS[name]:
            for x, y in ((0, 0), (1, 0), (0, 1), (1, 1)):
                line(c, x0 + x + (3 * ax + 1) // 2, y0 + y + (3 * ay + 1) // 2,
                     x0 + x + (3 * bx + 1) // 2, y0 + y + (3 * by + 1) // 2, BANNER_INK)
        return c
    draw.__name__ = "captain_haori_" + name
    return draw


# The parts a Hollow player grows (HollowPartsLayer), each in the colours of the kind it comes from.
PART_FEELER, PART_FEELER_TIP = (0, 0, 1, 7, 1), (4, 0, 1, 5, 1)
PART_SPAR, PART_MEMBRANE = (0, 8, 16, 1, 1), (0, 10, 16, 10, 0)
PART_SHELL, PART_SPINE = (36, 0, 9, 11, 3), (60, 0, 1, 2, 1)
PART_FIST, PART_FOREARM = (0, 20, 6, 6, 6), (24, 20, 5, 4, 5)
PART_SPIDER_THIGH, PART_SPIDER_SHIN = (44, 20, 8, 1, 1), (44, 22, 1, 10, 1)
PART_HOUND_THIGH, PART_HOUND_HOCK, PART_HOUND_PAW = (0, 32, 5, 7, 5), (20, 32, 2, 4, 2), (28, 32, 5, 2, 7)
PART_VENOM = [(0, 44, 3, 3, 6), (18, 44, 2, 2, 6)]
PART_VENOM_BULB, PART_VENOM_STING = (34, 44, 3, 3, 3), (46, 44, 1, 1, 3)
PART_LIZARD = [(0, 53, 3, 2, 6), (18, 53, 2, 2, 6), (34, 53, 1, 1, 6)]
PART_VENOM_SCALE, PART_VENOM_BAND = rgb(58, 78, 62), rgb(38, 52, 46)
PART_HOUND_FUR = rgb(66, 62, 74)


def hollow_parts():
    """Bone feelers, a bat's wings, a scorpion's shell, a brute's fists, a spider's and a hound's legs, and two tails."""
    c = Canvas(64, 64)
    box(c, *PART_FEELER, HOLLOW_SHADE)
    box(c, *PART_FEELER_TIP, BONE_SHADE)
    box(c, *PART_SPAR, BONE_SHADE)
    box(c, *PART_MEMBRANE, BAT_WING)
    paint_where(c, faces(*PART_MEMBRANE), HOLLOW_SHADE, lambda x, y: x % 5 == 0)
    # The lower edge hangs in points between the ribs.
    for x0, y0, x1, y1 in (faces(*PART_MEMBRANE)[3], faces(*PART_MEMBRANE)[5]):
        paint_where(c, [(x0, y1 - 3, x1, y1)], CLEAR, lambda x, y: y - (y1 - 3) >= (0, 2, 3, 3, 2)[(x + 2) % 5])
    box(c, *PART_SHELL, SCORPION_PLATE)
    paint_where(c, faces(*PART_SHELL), SCORPION_SEAM, lambda x, y: (y - PART_SHELL[4]) % 4 == 3)
    box(c, *PART_SPINE, BONE)
    box(c, *PART_FIST, BRUTE_HIDE)
    box(c, *PART_FOREARM, BRUTE_HIDE)
    mottle(c, 0, 20, 44, 32, BRUTE_HIDE_SHADE, 5)
    x0, y0, x1, y1 = faces(*PART_FIST)[3]
    c.rect(x0, y1 - 3, x1, y1, BONE)
    paint_where(c, [(x0, y1 - 3, x1, y1)], BONE_SHADE, lambda x, y: (x - x0) % 2 == 1 and y == y1 - 1)
    for side in (2, 4, 5):
        x0, y0, x1, y1 = faces(*PART_FIST)[side]
        c.rect(x0, y1 - 1, x1, y1, BONE_SHADE)
    box(c, *PART_SPIDER_THIGH, HOLLOW_SHADE)
    box(c, *PART_SPIDER_SHIN, HOLLOW_SHADE)
    for x0, _, x1, y1 in faces(*PART_SPIDER_SHIN)[2:]:
        c.rect(x0, y1 - 3, x1, y1, BONE)
    for part in (PART_HOUND_THIGH, PART_HOUND_HOCK, PART_HOUND_PAW):
        box(c, *part, PART_HOUND_FUR)
    mottle(c, 0, 32, 52, 44, HOLLOW_SHADE, 4)
    x0, y0, x1, y1 = faces(*PART_HOUND_PAW)[3]
    paint_where(c, [(x0, y0, x1, y1)], BONE, lambda x, y: (x - x0) % 2 == 0 and y == y1 - 1)
    for part in PART_VENOM:
        box(c, *part, PART_VENOM_SCALE)
        paint_where(c, faces(*part), PART_VENOM_BAND, lambda x, y: y % 3 == 0)
    box(c, *PART_VENOM_BULB, SCORPION_VENOM)
    box(c, *PART_VENOM_STING, BONE)
    for part in PART_LIZARD:
        box(c, *part, LIZARD_SCALE)
        paint_where(c, faces(*part)[:1], LIZARD_BAND, lambda x, y: y % 3 == 0)
    return c


# The sparkles, flames, slashes and rings of power (textures/particle): grey, as the game tints them. Each has an outer
# picture, which takes the power's colour, and a core drawn over it, which is light, or black for a dark power.

def fx_hash(x, y, seed):
    """A number from 0 to 1 that looks picked at random, but is always the same for the same place and seed."""
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def fx_noise(x, y, seed):
    """Smooth noise from 0 to 1, one bump to each whole step of x and y."""
    ix, iy = math.floor(x), math.floor(y)
    fx, fy = x - ix, y - iy
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    top = fx_hash(ix, iy, seed) * (1 - fx) + fx_hash(ix + 1, iy, seed) * fx
    low = fx_hash(ix, iy + 1, seed) * (1 - fx) + fx_hash(ix + 1, iy + 1, seed) * fx
    return top * (1 - fy) + low * fy


def fx_canvas(size, strength, core, height=None):
    """
    A picture of light: strength(x, y), from the middle of each pixel, says how strong it is there. The outer picture has
    four steps of see-through white, and the core only what is strong, so both keep hard pixel edges.
    """
    c = Canvas(size, height or size)
    for y in range(height or size):
        for x in range(size):
            s = strength(x + 0.5, y + 0.5)
            if core:
                alpha = 255 if s > 0.72 else 150 if s > 0.52 else 0
            else:
                alpha = 235 if s > 0.62 else 170 if s > 0.38 else 100 if s > 0.18 else 46 if s > 0.05 else 0
            if alpha:
                c.put(x, y, (255, 255, 255, alpha))
    return c


def fx_wisp(frame, core):
    """A lick of flame: it stands up, sways, thins and tears into flecks. Six frames."""
    tall = (8.0, 12.5, 15.0, 15.5, 15.0, 14.0)[frame]
    foot = (0.0, 0.0, 0.0, 1.5, 4.5, 8.0)[frame]
    wide = (3.2, 4.4, 4.6, 4.0, 3.2, 2.4)[frame]
    torn = (0.0, 0.0, 0.18, 0.42, 0.7, 0.95)[frame]

    def strength(x, y):
        up = 16.0 - y
        if up < foot or up > tall:
            return 0.0
        t = (up - foot) / (tall - foot)
        middle = 8.0 + math.sin(t * 3.4 + frame * 1.05) * (0.5 + 1.9 * t)
        half = wide * (math.sin(min(1.0, t * 2.6 + 0.25) * math.pi / 2) * (1.0 - t) ** 0.8 + 0.06)
        s = 1.0 - abs(x - middle) / max(half, 0.4)
        return s * 1.25 - torn * fx_noise(x * 0.45, y * 0.33 + frame, 11) * 1.5 if s > 0 else 0.0
    return fx_canvas(16, strength, core)


def fx_glow(core):
    """A ball of light, in rings of pixels each a little fainter than the one inside it."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            left = 1.0 - math.hypot(x - 15.5, y - 15.5) / (9.5 if core else 15.8)
            if left > 0.0:
                step = math.ceil(left * 7.0) / 7.0
                c.put(x, y, (255, 255, 255, int(228 * step ** (1.2 if core else 1.9)) + 27))
    return c


def fx_spark(core):
    """A streak: its head is on the right and its tail runs out to the left. The game stretches it along its way."""
    def strength(x, y):
        t = x / 16.0
        half = 3.4 * min(1.0, t * 1.15) ** 1.2 * (1.0 if t < 0.9 else 0.6)
        s = 1.0 - abs(y - 4.0) / max(half, 0.2)
        return max(0.0, s) * (0.35 + 0.75 * t)
    return fx_canvas(16, strength, core, 8)


def fx_ring(frame, core):
    """A ring that bursts outwards, lies flat or stands: thick at first, then thin, then in pieces. Four frames."""
    thick = (10.0, 7.0, 4.6, 3.2)[frame]
    torn = (0.15, 0.4, 0.75, 1.1)[frame]

    def strength(x, y):
        dx, dy = x - 32.0, y - 32.0
        r, turn = math.hypot(dx, dy), math.atan2(dy, dx)
        # Licks of light run out from the ring's inside to its edge.
        lick = fx_noise(math.cos(turn) * 7.0 + 20.0, math.sin(turn) * 7.0 + 20.0, 5 + frame)
        edge = 30.5 - 3.0 * lick
        if r > edge or r < edge - thick - 6.0 * lick:
            return 0.0
        inward = (edge - r) / (thick + 6.0 * lick)
        s = (1.0 - inward) ** 0.9 * min(1.0, (edge - r) / 1.2 + 0.45)
        return s * 1.15 - torn * fx_noise(math.cos(turn) * 5.0 + 40.0, math.sin(turn) * 5.0 + 40.0, 31) * 1.05
    return fx_canvas(64, strength, core)


def fx_slash(frame, core):
    """The mark a cut leaves in the air: a crescent that runs from one tip to the other and is gone from behind. Five."""
    start, end = ((0.0, 0.45), (0.0, 0.85), (0.08, 1.0), (0.35, 1.0), (0.62, 1.0))[frame]

    def strength(x, y):
        dx, dy = x - 16.0, y - 22.0
        r, turn = math.hypot(dx, dy), math.atan2(-dy, dx)
        along = (math.pi * 1.02 - turn) / (math.pi * 1.04)
        if along < start or along > end:
            return 0.0
        half = 4.2 * math.sin(math.pi * min(1.0, max(0.0, along))) ** 0.8 * (1.0, 1.0, 1.0, 0.7, 0.45)[frame]
        # Its outer edge is the cut's, and the light hangs behind it.
        outside = r - 14.5 + half * 0.35
        s = 1.0 - abs(outside) / max(half, 0.3)
        fade = min(1.0, (along - start) * 3.0 + (0.5 if frame < 2 else 0.15))
        return max(0.0, s) * fade * 1.25
    return fx_canvas(32, strength, core)


def fx_bolt(core):
    """A length of lightning, seen from the side: the game strings these end to end."""
    def strength(x, y):
        s = 1.0 - abs(y - 4.0) / (1.7 if core else 3.9)
        return max(0.0, s) ** (0.4 if core else 1.4) * 1.1
    return fx_canvas(16, strength, core, 8)


# ---- The people of Karakura Town ----

TOWN_LIGHT, TOWN_TAN = rgb(244, 212, 186), rgb(222, 180, 144)
TOWN_BLACK_HAIR, TOWN_BLACK_SHINE = rgb(30, 26, 32), rgb(62, 58, 74)
TOWN_BROWN_HAIR, TOWN_BROWN_SHINE = rgb(104, 66, 40), rgb(146, 98, 62)
TOWN_FAIR_HAIR, TOWN_FAIR_SHINE = rgb(192, 148, 92), rgb(224, 186, 130)
TOWN_GREY_HAIR, TOWN_GREY_SHINE = rgb(178, 178, 184), rgb(214, 214, 220)
BLAZER, BLAZER_DARK = rgb(136, 140, 148), rgb(104, 108, 118)
SKIRT_GREY, SKIRT_GREY_DARK = rgb(112, 116, 126), rgb(88, 92, 102)
SCHOOL_RED, SCHOOL_TIE = rgb(186, 44, 52), rgb(74, 82, 104)
TOWN_JEANS, TOWN_JEANS_FOLD = rgb(66, 88, 132), rgb(50, 68, 106)
TOWN_SUIT, TOWN_SUIT_FOLD = rgb(62, 66, 82), rgb(46, 50, 64)
TOWN_LENS = rgb(206, 226, 236)

# Where the model of the town's people has its own boxes: a cap of hair, hair down the back, a tail, spikes, glasses, a skirt, the
# skirts of a coat, a hat's brim, and an afro.
TOWN_HAIR, TOWN_LONG, TOWN_TAIL, TOWN_SPIKES = (64, 0, 9, 5, 9), (64, 14, 9, 10, 2), (88, 14, 3, 9, 3), (64, 28, 7, 4, 7)
TOWN_GLASSES, TOWN_SKIRT, TOWN_COAT = (100, 0, 8, 2, 1), (64, 40, 10, 7, 6), (64, 54, 9, 10, 5)
TOWN_BRIM, TOWN_AFRO = (64, 72, 13, 1, 13), (0, 64, 13, 9, 13)


def townsperson(skin, hair, shine, eye, shirt, trousers, fold, shoe=SHOE, fringe=(3, 2, 3, 2, 1, 2, 3, 2, 3)):
    """Somebody of Karakura Town: a face, hair in every shape the model may show, how far it falls over the brow by the column, and
    clothes for the street."""
    c = street_body(skin, hair, eye, shirt, trousers, fold, shoe)
    for part in (TOWN_HAIR, TOWN_LONG, TOWN_TAIL, TOWN_SPIKES, TOWN_AFRO):
        hair_net(c, part, hair, shine, 3)
    x0, y0, x1, y1 = faces(*TOWN_HAIR)[3]
    for x in range(x0, x1):
        c.rect(x, y0 + fringe[x - x0], x + 1, y1, CLEAR)
    c.rect(*faces(*TOWN_HAIR)[1], CLEAR)
    # Ends cut unevenly, so that no head of hair looks like a box.
    for part in (TOWN_HAIR, TOWN_LONG, TOWN_SPIKES):
        for face in faces(*part)[2:]:
            if part is TOWN_SPIKES:
                for x in range(face[0], face[2]):
                    c.rect(x, face[1], x + 1, face[1] + (x * 5) % 3, CLEAR)
            elif face is not faces(*part)[3] and not (part is TOWN_HAIR and face == faces(*part)[3]):
                for x in range(face[0], face[2], 2):
                    c.put(x, face[3] - 1, CLEAR)
    c.rect(*faces(*TOWN_SPIKES)[0], CLEAR)
    mottle(c, 0, 64, 52, 86, shine, 5)
    c.rect(9, 11, 11, 12, hair)
    c.rect(13, 11, 15, 12, hair)
    return c


def town_smile(c, colour):
    c.rect(11, 14, 13, 15, colour)
    return c


def town_over(c, colour, fold, length=12, sleeves=12, gap=2):
    """A jacket over the shirt: open before by so much, to so far down, with sleeves to so far."""
    for i, (x0, y0, x1, y1) in enumerate(faces(16, 32, 8, 12, 4)[2:]):
        c.rect(x0, y0, x1, y0 + length, colour)
        c.rect(x0, y0 + length - 1, x1, y0 + length, fold)
        if i == 1 and gap:
            c.rect(24 - gap // 2, y0, 24 + (gap + 1) // 2, y0 + length, CLEAR)
            c.rect(24 - gap // 2 - 1, y0, 24 - gap // 2, y0 + length, fold)
    c.rect(20, 32, 28, 36, colour)
    for u, v in ((40, 32), (48, 48)):
        if sleeves:
            c.rect(u + 4, v, u + 8, v + 4, colour)
            c.rect(u, v + 4, u + 16, v + 4 + sleeves - 2, colour)
            c.rect(u, v + 1 + sleeves, u + 16, v + 2 + sleeves, fold)
    return c


def town_coat(c, colour, fold):
    """The skirts of a coat that is open before."""
    box(c, *TOWN_COAT, colour)
    x0, y0, x1, y1 = faces(*TOWN_COAT)[3]
    c.rect(x0 + 3, y0, x1 - 3, y1, CLEAR)
    c.rect(x0 + 2, y0, x0 + 3, y1, fold)
    c.rect(x1 - 3, y0, x1 - 2, y1, fold)
    for face in faces(*TOWN_COAT)[2:]:
        c.rect(face[0], y1 - 1, face[2], y1, fold)
    for face in faces(*TOWN_COAT)[:2]:
        c.rect(*face, CLEAR)
    return c


def town_skirt(c, colour, fold, skin, socks, shoe=SHOE):
    """A skirt, pleated, over bare knees, and socks to so many pixels up."""
    box(c, *TOWN_SKIRT, colour)
    for face in faces(*TOWN_SKIRT)[2:]:
        for x in range(face[0] + 1, face[2], 2):
            c.rect(x, face[1], x + 1, face[3], fold)
    c.rect(16, 29, 40, 32, colour)
    for u, v in ((0, 16), (16, 48)):
        c.rect(u, v + 4, u + 16, v + 14, skin)
        if socks:
            c.rect(u, v + 14 - socks, u + 16, v + 14, HAORI_WHITE)
        c.rect(u, v + 14, u + 16, v + 16, shoe)
    return c


def town_sleeves(c, skin, bare):
    """Arms bare from so far down."""
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 4 + bare, u + 16, v + 16, skin)
        c.rect(u + 8, v, u + 12, v + 4, skin)
    return c


def town_glasses(c, frame, lens):
    box(c, *TOWN_GLASSES, CLEAR)
    x0, y0, x1, y1 = faces(*TOWN_GLASSES)[3]
    for at in (x0, x0 + 5):
        c.rect(at, y0, at + 3, y1, lens)
        c.put(at, y0, WHITE)
    c.rect(x0 + 3, y0, x0 + 5, y0 + 1, frame)
    for face in (faces(*TOWN_GLASSES)[2], faces(*TOWN_GLASSES)[4]):
        c.rect(face[0], face[1], face[2], face[1] + 1, frame)
    return c


def town_tie(c, colour, length=7):
    c.rect(23, 20, 25, 21, colour)
    c.rect(23, 21, 25, 20 + length, colour)
    return c


def town_collar(c, skin):
    """An open collar."""
    c.rect(22, 20, 26, 21, skin)
    c.rect(23, 21, 25, 22, skin)
    return c


def pupil(girl, skin, hair, shine, eye, **more):
    """One of Karakura High School, in its grey blazer: a tie or a red ribbon."""
    c = townsperson(skin, hair, shine, eye, HAORI_WHITE, SKIRT_GREY, SKIRT_GREY_DARK, **more)
    town_over(c, BLAZER, BLAZER_DARK, 11, 11, 4)
    if girl:
        town_skirt(c, SKIRT_GREY, SKIRT_GREY_DARK, skin, 6)
        c.rect(22, 20, 26, 22, SCHOOL_RED)
        c.rect(23, 22, 25, 23, SCHOOL_RED)
    else:
        town_collar(c, skin)
        town_tie(c, SCHOOL_TIE, 6)
    return c


def town_isshin():
    """Isshin Kurosaki: short black hair, a beard cut close, a loud red shirt and a doctor's white coat."""
    c = townsperson(TOWN_TAN, TOWN_BLACK_HAIR, TOWN_BLACK_SHINE, VOID, rgb(172, 42, 44), TOWN_SUIT, TOWN_SUIT_FOLD,
                    fringe=(2, 1, 1, 2, 1, 1, 1, 2, 2))
    paint_where(c, [(8, 13, 16, 16), (0, 13, 8, 16), (16, 13, 24, 16)], TOWN_BLACK_HAIR,
                lambda x, y: (x + y) % 2 == 0 or y == 15 or x in (8, 15))
    c.rect(11, 14, 13, 15, HAORI_WHITE)
    mottle(c, 16, 20, 40, 32, rgb(238, 198, 74), 7)
    town_collar(c, TOWN_TAN)
    town_over(c, HAORI_WHITE, HAORI_FOLD, 12, 12, 4)
    return town_coat(c, HAORI_WHITE, HAORI_FOLD)


def town_yuzu():
    """Yuzu Kurosaki: light brown hair to her chin with a clip in it, and a pink apron over a yellow dress."""
    skin = TOWN_LIGHT
    c = townsperson(skin, TOWN_FAIR_HAIR, TOWN_FAIR_SHINE, rgb(118, 78, 46), rgb(244, 220, 130), skin, skin,
                    fringe=(4, 3, 2, 2, 2, 2, 3, 3, 4))
    x0, y0, _, _ = faces(*TOWN_HAIR)[3]
    c.rect(x0 + 6, y0 + 1, x0 + 8, y0 + 2, SCHOOL_RED)
    town_skirt(c, rgb(244, 220, 130), rgb(222, 194, 104), skin, 3)
    town_sleeves(c, skin, 4)
    c.rect(20, 36, 28, 48, rgb(244, 164, 184))
    for x in (21, 26):
        c.rect(x, 32, x + 1, 36, rgb(244, 164, 184))
    c.rect(22, 42, 26, 45, HAORI_WHITE)
    x0, y0, x1, y1 = faces(*TOWN_SKIRT)[3]
    c.rect(x0 + 1, y0, x1 - 1, y1 - 1, rgb(244, 164, 184))
    return town_smile(c, rgb(214, 112, 112))


def town_karin():
    """Karin Kurosaki: black hair tied behind, a look that has seen it all, a red football shirt and blue shorts."""
    skin = TOWN_LIGHT
    c = townsperson(skin, TOWN_BLACK_HAIR, TOWN_BLACK_SHINE, rgb(56, 48, 60), rgb(198, 48, 48), rgb(52, 70, 128), rgb(40, 54, 102),
                    HAORI_WHITE, fringe=(4, 2, 3, 2, 3, 1, 1, 2, 4))
    c.rect(16, 20, 40, 21, HAORI_WHITE)
    c.rect(23, 23, 24, 28, HAORI_WHITE)
    c.rect(24, 23, 26, 24, HAORI_WHITE)
    town_sleeves(c, skin, 4)
    for u, v in ((0, 16), (16, 48)):
        c.rect(u, v + 8, u + 16, v + 11, skin)
        c.rect(u, v + 11, u + 16, v + 14, HAORI_WHITE)
    c.rect(11, 14, 13, 15, rgb(196, 144, 126))
    return c


def town_tatsuki():
    """Tatsuki Arisawa: black hair in short spikes, and the white gi of her karate with a black belt."""
    skin = TOWN_LIGHT
    c = townsperson(skin, TOWN_BLACK_HAIR, TOWN_BLACK_SHINE, rgb(104, 66, 40), HAORI_WHITE, HAORI_WHITE, HAORI_FOLD, skin,
                    fringe=(4, 2, 3, 1, 3, 2, 3, 2, 4))
    for y in range(20, 27):
        c.rect(22 + (y - 20) // 2, y, 26 - (y - 20) // 2, y + 1, skin)
        c.put(21 + (y - 20) // 2, y, HAORI_FOLD)
    c.rect(16, 28, 40, 30, VOID)
    c.rect(22, 30, 23, 32, VOID)
    c.rect(25, 30, 26, 32, VOID)
    town_sleeves(c, skin, 8)
    return town_smile(c, rgb(206, 124, 110))


def town_keigo():
    """Keigo Asano: brown hair on end, his mouth open, and his uniform worn as it should not be."""
    c = pupil(False, TOWN_LIGHT, TOWN_BROWN_HAIR, TOWN_BROWN_SHINE, rgb(110, 74, 44), fringe=(3, 1, 2, 3, 1, 2, 1, 3, 3))
    c.rect(23, 20, 25, 27, rgb(214, 96, 40))
    c.rect(11, 14, 13, 16, rgb(150, 52, 52))
    return c


def town_mizuiro():
    """Mizuiro Kojima: neat dark hair, blue eyes, a telephone he looks at."""
    c = pupil(False, TOWN_LIGHT, rgb(44, 40, 58), rgb(80, 76, 104), rgb(70, 110, 176), fringe=(4, 3, 3, 2, 2, 2, 3, 3, 4))
    c.rect(4, 30, 8, 31, VOID)
    return town_smile(c, rgb(206, 140, 130))


def town_ochi():
    """Misato Ochi, who teaches Japanese and lets nothing trouble her: glasses, long dark hair, a white blouse, a brown skirt."""
    skin = TOWN_LIGHT
    c = townsperson(skin, rgb(70, 48, 44), rgb(108, 78, 68), rgb(80, 56, 44), HAORI_WHITE, skin, skin)
    town_skirt(c, rgb(122, 84, 64), rgb(98, 66, 50), skin, 0)
    town_collar(c, skin)
    town_glasses(c, VOID, TOWN_LENS)
    return town_smile(c, rgb(206, 104, 104))


def town_ikumi():
    """Ikumi Unagiya, who takes on any job: long dark hair, a black shirt without sleeves, work trousers, gloves."""
    skin = TOWN_TAN
    c = townsperson(skin, rgb(58, 38, 44), rgb(96, 64, 72), rgb(94, 60, 46), rgb(40, 38, 46), TOWN_JEANS, TOWN_JEANS_FOLD,
                    fringe=(4, 3, 2, 1, 2, 3, 3, 4, 4))
    town_sleeves(c, skin, 0)
    for u, v in ((40, 16), (32, 48)):
        c.rect(u, v + 12, u + 16, v + 16, rgb(196, 160, 96))
        c.rect(u + 8, v, u + 12, v + 4, rgb(196, 160, 96))
    c.rect(16, 29, 40, 31, rgb(148, 98, 56))
    c.rect(23, 29, 25, 31, BRASS_LIT)
    town_collar(c, skin)
    return town_smile(c, rgb(196, 90, 90))


def town_ryuken():
    """Ryūken Ishida: white hair, glasses, eyes as cold as his son's, a white coat over a blue shirt and a tie."""
    c = townsperson(TOWN_LIGHT, rgb(222, 224, 232), HAORI_WHITE, rgb(74, 104, 170), rgb(110, 146, 198), TOWN_SUIT, TOWN_SUIT_FOLD,
                    fringe=(4, 3, 3, 2, 1, 1, 2, 3, 4))
    town_tie(c, TOWN_SUIT, 10)
    town_over(c, HAORI_WHITE, HAORI_FOLD, 12, 12, 4)
    town_coat(c, HAORI_WHITE, HAORI_FOLD)
    c.rect(11, 14, 13, 15, rgb(196, 150, 136))
    return town_glasses(c, rgb(120, 124, 134), TOWN_LENS)


def town_kanonji():
    """Don Kanonji, the star of the ghost show: a hat with a wide brim, dark glasses, a moustache and beard, a gold chain, and a coat
    of purple edged in fur."""
    skin, robe, dark = rgb(190, 134, 92), rgb(104, 56, 130), rgb(76, 38, 98)
    c = townsperson(skin, TOWN_BLACK_HAIR, TOWN_BLACK_SHINE, VOID, rgb(232, 190, 80), HAORI_WHITE, HAORI_FOLD, rgb(140, 92, 48))
    box(c, *TOWN_HAIR, rgb(226, 214, 186))
    for face in faces(*TOWN_HAIR)[2:]:
        c.rect(face[0], face[1] + 3, face[2], face[1] + 4, dark)
        c.rect(face[0], face[1] + 4, face[2], face[3], CLEAR)
    c.rect(*faces(*TOWN_HAIR)[1], CLEAR)
    box(c, *TOWN_BRIM, rgb(226, 214, 186))
    mottle(c, 64, 72, 116, 86, rgb(204, 190, 158), 6)
    for x in range(8, 16):
        c.put(x, 13, TOWN_BLACK_HAIR)
    c.rect(10, 14, 14, 16, TOWN_BLACK_HAIR)
    c.rect(11, 14, 13, 15, HAORI_WHITE)
    town_glasses(c, BRASS_LIT, rgb(52, 26, 34))
    for x, y in ((21, 20), (22, 22), (23, 23), (24, 23), (25, 22), (26, 20)):
        c.put(x, y, BRASS_LIT)
    c.rect(23, 24, 25, 26, BRASS_LIT)
    town_over(c, robe, dark, 12, 12, 4)
    town_coat(c, robe, dark)
    for u, v in ((40, 32), (48, 48)):
        c.rect(u, v + 12, u + 16, v + 14, FUR)
    c.rect(20, 32, 28, 36, FUR)
    return c


def town_zennosuke():
    """Zennosuke Kurumadani, the Shinigami in charge of the town: a great black afro over the black robe."""
    skin = TOWN_TAN
    c = townsperson(skin, TOWN_BLACK_HAIR, TOWN_BLACK_SHINE, VOID, BLACK, BLACK, FOLD, STRAW, fringe=(1,) * 9)
    for y in range(20, 27):
        c.rect(22 + (y - 20) // 2, y, 26 - (y - 20) // 2, y + 1, skin)
        c.put(21 + (y - 20) // 2, y, HAORI_WHITE)
        c.put(26 - (y - 20) // 2, y, HAORI_WHITE)
    c.rect(16, 28, 40, 30, HAORI_WHITE)
    c.rect(10, 13, 14, 14, TOWN_BLACK_HAIR)
    c.rect(11, 15, 13, 16, TOWN_BLACK_HAIR)
    for u, v in ((0, 16), (16, 48)):
        c.rect(u, v + 13, u + 16, v + 15, HAORI_WHITE)
    return c


def town_man():
    """A man on his way to the office."""
    c = townsperson(TOWN_LIGHT, TOWN_BLACK_HAIR, TOWN_BLACK_SHINE, VOID, HAORI_WHITE, TOWN_SUIT, TOWN_SUIT_FOLD,
                    fringe=(2, 2, 1, 1, 1, 1, 2, 2, 2))
    town_tie(c, SCHOOL_RED, 9)
    return town_over(c, TOWN_SUIT, TOWN_SUIT_FOLD, 12, 12, 4)


def town_neighbour():
    """A man in a green jumper."""
    c = townsperson(TOWN_TAN, TOWN_BROWN_HAIR, TOWN_BROWN_SHINE, VOID, rgb(86, 124, 88), rgb(150, 126, 92), rgb(122, 102, 74))
    c.rect(16, 24, 40, 26, rgb(222, 212, 184))
    return town_smile(c, rgb(190, 120, 100))


def town_workman():
    """A man of the building trade: a yellow helmet and blue overalls."""
    c = townsperson(TOWN_TAN, TOWN_BLACK_HAIR, TOWN_BLACK_SHINE, VOID, rgb(212, 208, 196), rgb(60, 88, 140), rgb(46, 68, 112))
    box(c, *TOWN_HAIR, rgb(240, 196, 48))
    for face in faces(*TOWN_HAIR)[2:]:
        c.rect(face[0], face[1] + 3, face[2], face[3], CLEAR)
        c.rect(face[0], face[1] + 2, face[2], face[1] + 3, rgb(206, 160, 30))
    c.rect(*faces(*TOWN_HAIR)[1], CLEAR)
    c.rect(20, 23, 28, 32, rgb(60, 88, 140))
    for x in (20, 27, 33, 38):
        c.rect(x, 20, x + 1, 32, rgb(60, 88, 140))
    c.rect(16, 28, 40, 32, rgb(60, 88, 140))
    return c


def town_grandfather():
    """An old man in a brown cardigan."""
    c = townsperson(TOWN_LIGHT, TOWN_GREY_HAIR, TOWN_GREY_SHINE, VOID, HAORI_WHITE, rgb(112, 104, 96), rgb(92, 84, 78),
                    fringe=(2, 1, 0, 0, 0, 0, 0, 1, 2))
    c.rect(9, 13, 15, 14, TOWN_GREY_HAIR)
    return town_over(c, rgb(132, 92, 62), rgb(106, 72, 48), 12, 12, 3)


def town_woman():
    """A woman with long brown hair, a blue blouse and a long skirt."""
    skin = TOWN_LIGHT
    c = townsperson(skin, TOWN_BROWN_HAIR, TOWN_BROWN_SHINE, rgb(96, 62, 40), rgb(132, 172, 214), skin, skin)
    town_skirt(c, rgb(232, 224, 206), rgb(206, 196, 176), skin, 0)
    return town_smile(c, rgb(206, 104, 104))


def town_shopper():
    """A woman with dark hair cut short, a red cardigan and jeans."""
    c = townsperson(TOWN_LIGHT, TOWN_BLACK_HAIR, TOWN_BLACK_SHINE, VOID, HAORI_WHITE, TOWN_JEANS, TOWN_JEANS_FOLD,
                    fringe=(4, 3, 2, 2, 2, 2, 2, 3, 4))
    town_over(c, rgb(188, 66, 74), rgb(150, 48, 56), 12, 12, 3)
    return town_smile(c, rgb(206, 104, 104))


def town_grandmother():
    """An old woman, her grey hair in a knot, in a plum kimono for every day."""
    c = townsperson(TOWN_LIGHT, TOWN_GREY_HAIR, TOWN_GREY_SHINE, VOID, rgb(124, 78, 112), rgb(124, 78, 112), rgb(100, 60, 90),
                    HAORI_WHITE, fringe=(2, 1, 1, 0, 0, 0, 1, 1, 2))
    town_skirt(c, rgb(124, 78, 112), rgb(100, 60, 90), rgb(124, 78, 112), 0, HAORI_WHITE)
    c.rect(16, 25, 40, 29, rgb(214, 186, 116))
    town_collar(c, HAORI_WHITE)
    return town_smile(c, rgb(196, 130, 120))


def town_child(shirt, girl):
    """A child of the primary school, with the yellow cap all of them wear."""
    skin = TOWN_LIGHT
    hair, shine = (TOWN_BROWN_HAIR, TOWN_BROWN_SHINE) if girl else (TOWN_BLACK_HAIR, TOWN_BLACK_SHINE)
    c = townsperson(skin, hair, shine, VOID, shirt, rgb(58, 74, 124), rgb(44, 58, 100), HAORI_WHITE)
    box(c, *TOWN_HAIR, rgb(246, 206, 60))
    for face in faces(*TOWN_HAIR)[2:]:
        c.rect(face[0], face[1] + 3, face[2], face[3], CLEAR)
        c.rect(face[0], face[1] + 2, face[2], face[1] + 3, rgb(214, 168, 40))
    c.rect(*faces(*TOWN_HAIR)[1], CLEAR)
    c.rect(8, 8, 16, 11, hair)
    if girl:
        town_skirt(c, rgb(58, 74, 124), rgb(44, 58, 100), skin, 4, HAORI_WHITE)
    else:
        for u, v in ((0, 16), (16, 48)):
            c.rect(u, v + 8, u + 16, v + 12, skin)
            c.rect(u, v + 12, u + 16, v + 14, HAORI_WHITE)
    town_sleeves(c, skin, 4)
    # The satchel on the back, its straps before.
    satchel = SCHOOL_RED if girl else rgb(36, 34, 42)
    c.rect(32, 36, 40, 45, satchel)
    for x in (21, 26):
        c.rect(x, 36, x + 1, 43, satchel)
    return town_smile(c, rgb(214, 112, 112))


TOWN_LOOKS = {
    "isshin": town_isshin, "yuzu": town_yuzu, "karin": town_karin, "tatsuki": town_tatsuki, "keigo": town_keigo,
    "mizuiro": town_mizuiro, "ochi": town_ochi, "ikumi": town_ikumi, "ryuken": town_ryuken, "kanonji": town_kanonji,
    "zennosuke": town_zennosuke,
    "man": town_man, "neighbour": town_neighbour, "workman": town_workman, "grandfather": town_grandfather,
    "woman": town_woman, "shopper": town_shopper, "grandmother": town_grandmother,
    "boy": lambda: pupil(False, TOWN_LIGHT, TOWN_BLACK_HAIR, TOWN_BLACK_SHINE, VOID),
    "lad": lambda: pupil(False, TOWN_TAN, TOWN_FAIR_HAIR, TOWN_FAIR_SHINE, rgb(96, 62, 40), fringe=(4, 2, 3, 3, 1, 2, 2, 3, 4)),
    "girl": lambda: town_smile(pupil(True, TOWN_LIGHT, TOWN_BROWN_HAIR, TOWN_BROWN_SHINE, rgb(96, 62, 40)), rgb(214, 112, 112)),
    "lass": lambda: town_smile(pupil(True, TOWN_LIGHT, TOWN_BLACK_HAIR, TOWN_BLACK_SHINE, VOID), rgb(214, 112, 112)),
    "child_blue": lambda: town_child(rgb(118, 178, 220), False),
    "child_pink": lambda: town_child(rgb(244, 172, 190), True),
}


TEXTURES = {
    "item/asauchi.png": asauchi,
    "item/pantera.png": recoloured(asauchi, {WRAP: PANTERA_WRAP, GUARD: PANTERA_GUARD}, "pantera"),
    "item/glotoneria.png": recoloured(asauchi, {WRAP: GLOTONERIA_WRAP, GUARD: GLOTONERIA_GUARD}, "glotoneria"),
    "item/nejibana.png": nejibana,
    "item/fornicaras.png": fornicaras,
    "item/brujeria.png": brujeria,
    "item/santa_teresa.png": santa_teresa,
    "item/murcielago.png": murcielago,
    "item/tiburon.png": tiburon,
    "item/tiburon_lit.png": lambda: tiburon(OLA_LIGHT),
    "item/arrogante.png": arrogante,
    "item/giralda.png": giralda,
    "item/golondrina.png": golondrina,
    "item/dragra.png": dragra,
    "item/cross_of_scaffold.png": cross_of_scaffold,
    "item/kubikiri_orochi.png": kubikiri_orochi,
    "item/zarakis_sword.png": zarakis_sword,
    "item/raikoben.png": raikoben,
    "item/minazuki_blood.png": minazuki_blood,
    "item/hakuteiken.png": hakuteiken,
    "item/tengumaru.png": tengumaru,
    "item/haguro_tonbo.png": haguro_tonbo,
    "item/book_of_the_end.png": book_of_the_end,
    "item/trepadora.png": trepadora,
    "item/los_lobos.png": recoloured(asauchi, {WRAP: LOS_LOBOS_WRAP, GUARD: LOS_LOBOS_GUARD}, "los_lobos"),
    "item/zangetsu.png": zangetsu,
    "item/zabimaru.png": zabimaru,
    "item/zabimaru_shikai.png": zabimaru_shikai,
    "item/tensa_zangetsu.png": tensa_zangetsu,
    "item/hihio_zabimaru.png": hihio_zabimaru,
    "item/senbonzakura.png": senbonzakura,
    "item/senbonzakura_shikai.png": lambda: senbonzakura(True),
    "item/senbonzakura_kageyoshi.png": senbonzakura_kageyoshi,
    "item/hyorinmaru.png": hyorinmaru,
    "item/hyorinmaru_shikai.png": lambda: hyorinmaru(True),
    "item/daiguren_hyorinmaru.png": daiguren_hyorinmaru,
    "item/sode_no_shirayuki.png": sode_no_shirayuki,
    "item/sode_no_shirayuki_shikai.png": lambda: sode_no_shirayuki(True),
    "item/hakka_no_togame.png": hakka_no_togame,
    "item/nejibana_sealed.png": nejibana_sealed,
    "item/haineko.png": haineko,
    "item/haineko_shikai.png": lambda: haineko(True),
    "item/wabisuke.png": wabisuke,
    "item/wabisuke_shikai.png": lambda: wabisuke(True),
    "item/shinso.png": shinso,
    "item/shinso_shikai.png": lambda: shinso(True),
    "item/kamishini_no_yari.png": kamishini_no_yari,
    "item/tobiume.png": tobiume,
    "item/tobiume_shikai.png": lambda: tobiume(True),
    "item/ashisogi_jizo.png": ashisogi_jizo,
    "item/ashisogi_jizo_shikai.png": lambda: ashisogi_jizo(True),
    "item/konjiki_ashisogi_jizo.png": konjiki_ashisogi_jizo,
    "item/zanka_no_tachi.png": zanka_no_tachi,
    "item/fushi_no_kojo.png": fushi_no_kojo,
    "item/karamatsu_shinju.png": karamatsu_shinju,
    "item/katen_kyokotsu.png": katen_kyokotsu,
    "item/katen_kyokotsu_shikai.png": lambda: katen_kyokotsu(True),
    "item/hozukimaru.png": hozukimaru,
    "item/hozukimaru_shikai.png": lambda: hozukimaru(True),
    "item/hozukimaru_split.png": lambda: hozukimaru(True, True),
    "item/ryumon_hozukimaru.png": ryumon_hozukimaru,
    "item/ryumon_hozukimaru_left.png": lambda: ryumon_hozukimaru(True),
    "item/tenken.png": tenken,
    "item/tenken_shikai.png": lambda: tenken(True),
    "item/suzumushi.png": suzumushi,
    "item/suzumushi_shikai.png": lambda: suzumushi(True),
    "item/sakanade.png": sakanade,
    "item/sakanade_shikai.png": lambda: sakanade(True),
    "item/sakanade_spun.png": lambda: sakanade(True, True),
    "item/happo_fusagari.png": lambda: sakanade(True, flower=True),
    "item/kinshara.png": kinshara,
    "item/kinshara_butodan.png": lambda: kinshara(True, True),
    "item/kinshara_shikai.png": lambda: kinshara(True),
    "item/tachikaze.png": tachikaze,
    "item/tachikaze_shikai.png": lambda: tachikaze(True),
    "item/tekken_tachikaze.png": tekken_tachikaze,
    "item/enma_korogi.png": lambda: suzumushi(True, True),
    "item/kokujo_tengen_myoo.png": lambda: tenken(True, True),
    "item/sogyo_no_kotowari.png": sogyo_no_kotowari,
    "item/sogyo_no_kotowari_shikai.png": lambda: sogyo_no_kotowari(True),
    "item/kazeshini.png": kazeshini,
    "item/kazeshini_shikai.png": lambda: kazeshini(True),
    "item/ryujin_jakka.png": ryujin_jakka,
    "item/ryujin_jakka_shikai.png": lambda: ryujin_jakka(True),
    "item/suzumebachi.png": suzumebachi,
    "item/suzumebachi_shikai.png": lambda: suzumebachi(True),
    "item/shihakusho_kosode.png": kosode_icon,
    "item/shihakusho_hakama.png": hakama_icon,
    "item/waraji.png": waraji_icon,
    "models/armor/shihakusho_layer_1.png": armor_layer_1,
    "models/armor/shihakusho_layer_2.png": armor_layer_2,
    "item/academy_kosode.png": academy(kosode_icon, ACADEMY_BLUE, ACADEMY_BLUE_FOLD, "academy_kosode_icon"),
    "item/academy_kosode_red.png": academy(kosode_icon, ACADEMY_RED, ACADEMY_RED_FOLD, "academy_kosode_red_icon"),
    "item/academy_hakama.png": academy(hakama_icon, ACADEMY_BLUE, ACADEMY_BLUE_FOLD, "academy_hakama_icon"),
    "item/academy_hakama_red.png": academy(hakama_icon, ACADEMY_RED, ACADEMY_RED_FOLD, "academy_hakama_red_icon"),
    "models/armor/academy_uniform_layer_1.png": academy(armor_layer_1, ACADEMY_BLUE, ACADEMY_BLUE_FOLD, "academy_layer_1"),
    "models/armor/academy_uniform_layer_2.png": academy(armor_layer_2, ACADEMY_BLUE, ACADEMY_BLUE_FOLD, "academy_layer_2"),
    "models/armor/academy_uniform_red_layer_1.png": academy(armor_layer_1, ACADEMY_RED, ACADEMY_RED_FOLD,
                                                            "academy_red_layer_1"),
    "models/armor/academy_uniform_red_layer_2.png": academy(armor_layer_2, ACADEMY_RED, ACADEMY_RED_FOLD,
                                                            "academy_red_layer_2"),
    "entity/hollow/spider.png": spider,
    "entity/hollow/spider_mask.png": spider_mask,
    "entity/hollow/spider_mask_cracked.png": cracked(spider_mask, [(40, 9), (43, 13), (44, 17), (46, 19)]),
    "entity/hollow/hexapodus.png": hexapodus,
    "entity/hollow/hexapodus_mask.png": hexapodus_mask,
    "entity/hollow/hexapodus_mask_cracked.png": cracked(hexapodus_mask, [(41, 12), (44, 16), (43, 19)]),
    "entity/hollow/hound.png": hound,
    "entity/hollow/hound_mask.png": hound_mask,
    "entity/hollow/hound_mask_cracked.png": cracked(hound_mask, [(4, 4), (6, 7), (5, 9)]),
    "entity/hollow/serpent.png": serpent,
    "entity/hollow/serpent_mask.png": serpent_mask,
    "entity/hollow/serpent_mask_cracked.png": cracked(serpent_mask, [(9, 32), (11, 36), (10, 41)]),
    "entity/hollow/fishbone_d.png": fishbone_d,
    "entity/hollow/fishbone_d_mask.png": fishbone_d_mask,
    "entity/hollow/fishbone_d_mask_cracked.png": cracked(fishbone_d_mask, [(63, 2), (66, 8), (65, 13), (67, 17)]),
    "entity/hollow/gillian.png": gillian,
    "entity/hollow/gillian_mask.png": gillian_mask,
    "entity/hollow/gillian_mask_cracked.png": cracked(gillian_mask, [(77, 8), (78, 11), (80, 13), (79, 15)]),
    "entity/hollow/adjuchas.png": adjuchas,
    "entity/hollow/adjuchas_mask.png": adjuchas_mask,
    "entity/hollow/adjuchas_mask_cracked.png": cracked(adjuchas_mask, [(63, 6), (64, 9), (66, 10), (65, 12)]),
    "entity/hollow_parts.png": hollow_parts,
    "entity/hollow/bat.png": bat_hollow,
    "entity/hollow/bat_mask.png": bat_hollow_mask,
    "entity/hollow/bat_mask_cracked.png": cracked(bat_hollow_mask, [(8, 6), (9, 8), (8, 10), (10, 11)]),
    "entity/hollow/brute.png": brute_hollow,
    "entity/hollow/brute_mask.png": brute_hollow_mask,
    "entity/hollow/brute_mask_cracked.png": cracked(brute_hollow_mask, [(80, 9), (78, 12), (80, 14), (78, 17)]),
    "entity/hollow/scorpion.png": scorpion_hollow,
    "entity/hollow/scorpion_mask.png": scorpion_hollow_mask,
    "entity/hollow/scorpion_mask_cracked.png": cracked(scorpion_hollow_mask, [(57, 4), (56, 6), (55, 8)]),
    "entity/hollow/lizard.png": sand_lizard,
    "entity/hollow/lizard_mask.png": sand_lizard_mask,
    "entity/hollow/lizard_mask_cracked.png": cracked(sand_lizard_mask, [(5, 11), (5, 14)]),
    "entity/hollow/shrieker.png": shrieker,
    "entity/hollow/shrieker_mask.png": shrieker_mask,
    "entity/hollow/shrieker_mask_cracked.png": cracked(shrieker_mask, [(57, 7), (58, 10), (57, 13), (59, 15)]),
    "entity/hell_gate.png": hell_gate,
    "entity/hollow/shrieker_leech.png": shrieker_leech,
    "entity/hollow/grand_fisher.png": grand_fisher,
    "entity/hollow/grand_fisher_mask.png": grand_fisher_mask,
    "entity/hollow/grand_fisher_mask_cracked.png": cracked(grand_fisher_mask, [(66, 9), (67, 12), (65, 15), (67, 17)]),
    "entity/hollow/vasto_lorde.png": vasto_lorde,
    "entity/hollow/vasto_lorde_mask.png": vasto_lorde_mask,
    "entity/hollow/vasto_lorde_mask_cracked.png": cracked(vasto_lorde_mask, [(10, 9), (11, 11), (10, 13), (12, 15)]),
    "entity/hollow/runuganga.png": runuganga,
    "entity/hollow/runuganga_mask.png": runuganga_mask,
    "entity/hollow/runuganga_mask_cracked.png": cracked(runuganga_mask, [(62, 36), (61, 38), (59, 41), (60, 44)]),
    "entity/grand_fisher_lure.png": grand_fisher_lure,
    "entity/grand_fisher_stalk.png": grand_fisher_stalk,
    "entity/garganta.png": garganta,
    "entity/getsuga_tensho.png": getsuga_tensho,
    "entity/cero.png": cero,
    "entity/zabimaru_segment.png": zabimaru_segment,
    "entity/hell_butterfly.png": loose_hell_butterfly,
    "entity/hell_chain.png": hell_chain,
    "item/hell_link.png": hell_link,
    "item/chain_of_hell.png": chain_of_hell,
    "entity/hell_hook.png": hell_hook,
    "entity/kushanada.png": kushanada(False),
    "entity/kushanada_embers.png": kushanada(True),
    "entity/soldat.png": soldat,
    "entity/bazz_b.png": bazz_b,
    "entity/bambietta.png": bambietta,
    "entity/as_nodt.png": as_nodt,
    "entity/mask_de_masculine.png": mask_de_masculine,
    "entity/candice.png": candice,
    "entity/askin.png": askin,
    "entity/gift_sphere.png": gift_sphere,
    "entity/gremmy.png": gremmy,
    "entity/lille_barro.png": lille_barro,
    "entity/gerard.png": gerard,
    "entity/haschwalth.png": haschwalth,
    "entity/yhwach.png": yhwach,
    "entity/still_silver.png": still_silver,
    "entity/icicle.png": icicle,
    "entity/darkness.png": darkness,
    "entity/pernida.png": pernida,
    "entity/pernida_hand.png": pernida_hand,
    "entity/pernida_stone_hand.png": pernida_stone_hand,
    "entity/nerve_knot.png": nerve_knot,
    "entity/jilliel.png": jilliel,
    "entity/meteor.png": meteor,
    "entity/space_sphere.png": space_sphere,
    "entity/james.png": james,
    "entity/sternritter_darts.png": sternritter_darts,
    "entity/togabito/wretch.png": togabito(rgb(122, 112, 108), rgb(98, 88, 86), rgb(74, 62, 52), rgb(58, 48, 41),
                                           BONE, rgb(255, 150, 40), False),
    "entity/togabito/lasher.png": togabito(rgb(104, 96, 104), rgb(82, 74, 84), rgb(44, 34, 48), rgb(32, 24, 36),
                                           BONE, rgb(255, 60, 40), True),
    "entity/togabito/brute.png": togabito(rgb(110, 62, 54), rgb(86, 46, 42), rgb(52, 40, 36), rgb(40, 30, 28),
                                          BLACK_IRON, rgb(255, 120, 30), True),
    "entity/maw_skin.png": maw_skin,
    "entity/maw_gum.png": maw_gum,
    "entity/maw_tooth.png": maw_tooth,
    "entity/long_blade.png": long_blade,
    "entity/split_staff.png": split_staff,
    "entity/ryumon_axe.png": ryumon_axe,
    "entity/ryumon_crest.png": ryumon_crest,
    "entity/myoo.png": myoo,
    "entity/benihiko.png": benihiko,
    "entity/korogi_dome.png": korogi_dome,
    "entity/treasure_flower.png": treasure_flower,
    "entity/golden_whip.png": golden_whip,
    "entity/sea_drift.png": sea_drift,
    "entity/myoo_bare.png": myoo_bare,
    "entity/hihio_zabimaru_segment.png": hihio_zabimaru_segment,
    "entity/ice_dragon_segment.png": ice_dragon_segment,
    "item/denreishinki.png": denreishinki,
    "item/hell_butterfly.png": hell_butterfly,
    "item/quincy_cross.png": quincy_cross,
    "item/heilig_bogen_pulling_0.png": heilig_bogen(0),
    "item/heilig_bogen_pulling_1.png": heilig_bogen(1),
    "item/heilig_bogen_pulling_2.png": heilig_bogen(2),
    "item/quincy_tunic.png": quincy_tunic_icon,
    "item/quincy_trousers.png": quincy_trousers_icon,
    "item/quincy_shoes.png": quincy_shoes_icon,
    "models/armor/quincy_garb_layer_1.png": quincy_armor_layer_1,
    "models/armor/quincy_garb_layer_2.png": quincy_armor_layer_2,
    "item/wandenreich_cap.png": wandenreich_cap_icon,
    "item/wandenreich_coat.png": wandenreich_coat_icon,
    "item/wandenreich_trousers.png": wandenreich_trousers_icon,
    "item/wandenreich_boots.png": wandenreich_boots_icon,
    "models/armor/wandenreich_layer_1.png": wandenreich_armor_layer_1,
    "models/armor/wandenreich_layer_2.png": wandenreich_armor_layer_2,
    "item/arrancar_jacket.png": arrancar_jacket_icon,
    "item/arrancar_hakama.png": arrancar_hakama_icon,
    "item/arrancar_zori.png": arrancar_zori_icon,
    "models/armor/arrancar_uniform_layer_1.png": arrancar_uniform_layer_1,
    "models/armor/arrancar_uniform_layer_2.png": arrancar_uniform_layer_2,
    "models/armor/grimmjow_uniform_layer_1.png": grimmjow_uniform_layer_1,
    "models/armor/grimmjow_uniform_layer_2.png": grimmjow_uniform_layer_2,
    "models/armor/grimmjow_uniform_layer_1_released.png": grimmjow_uniform_layer_1_released,
    "models/armor/grimmjow_uniform_layer_2_released.png": recoloured(grimmjow_uniform_layer_2,
                                                                       {ARRANCAR_BLACK: ARRANCAR_WHITE},
                                                                       "grimmjow_uniform_layer_2_released"),
    "models/armor/aaroniero_uniform_layer_1.png": aaroniero_uniform_layer_1,
    "models/armor/aaroniero_uniform_layer_2.png": arrancar_uniform_layer_2,
    "models/armor/aaroniero_uniform_layer_1_released.png": legless(aaroniero_uniform_layer_1),
    "models/armor/aaroniero_uniform_layer_2_released.png": legless(arrancar_uniform_layer_2),
    "models/armor/szayelaporro_uniform_layer_1.png": szayelaporro_uniform_layer_1,
    "models/armor/szayelaporro_uniform_layer_2.png": arrancar_uniform_layer_2,
    "models/armor/szayelaporro_uniform_layer_1_released.png": szayelaporro_uniform_layer_1_released,
    "models/armor/szayelaporro_uniform_layer_2_released.png": legless(arrancar_uniform_layer_2),
    "models/armor/zommari_uniform_layer_1.png": zommari_uniform_layer_1,
    "models/armor/zommari_uniform_layer_2.png": arrancar_uniform_layer_2,
    "models/armor/zommari_uniform_layer_1_released.png": zommari_uniform_layer_1_released,
    "models/armor/zommari_uniform_layer_2_released.png": legless(arrancar_uniform_layer_2),
    "models/armor/nnoitra_uniform_layer_1.png": nnoitra_uniform_layer_1,
    "models/armor/nnoitra_uniform_layer_2.png": arrancar_uniform_layer_2,
    "models/armor/nnoitra_uniform_layer_1_released.png": nnoitra_uniform_layer_1_released,
    "models/armor/nnoitra_uniform_layer_2_released.png": arrancar_uniform_layer_2,
    "models/armor/ulquiorra_uniform_layer_1.png": ulquiorra_uniform_layer_1,
    "models/armor/ulquiorra_uniform_layer_2.png": arrancar_uniform_layer_2,
    "models/armor/ulquiorra_uniform_layer_1_released.png": ulquiorra_robe,
    "models/armor/ulquiorra_uniform_layer_2_released.png": recoloured(arrancar_uniform_layer_2,
                                                                     {ARRANCAR_BLACK: ARRANCAR_WHITE}, "ulquiorra_robe_2"),
    "models/armor/ulquiorra_uniform_layer_1_segunda.png": ulquiorra_segunda,
    "models/armor/ulquiorra_uniform_layer_2_segunda.png": recoloured(
        yammy_uniform_layer_2, dict.fromkeys((ARRANCAR_WHITE, ARRANCAR_BLACK, ARRANCAR_FOLD), HOLLOW_BLACK),
        "ulquiorra_segunda_2"),
    "models/armor/yammy_uniform_layer_1.png": yammy_uniform_layer_1,
    "models/armor/yammy_uniform_layer_2.png": yammy_uniform_layer_2,
    "models/armor/yammy_uniform_layer_1_released.png": yammy_uniform_released,
    "models/armor/yammy_uniform_layer_2_released.png": yammy_uniform_released,
    "models/armor/apacci_uniform_layer_1.png": apacci_uniform_layer_1,
    "models/armor/apacci_uniform_layer_2.png": apacci_uniform_layer_2,
    "models/armor/apacci_uniform_layer_1_released.png": lambda: apacci_uniform_layer_1(True),
    "models/armor/apacci_uniform_layer_2_released.png": lambda: apacci_uniform_layer_2(True),
    "models/armor/mila_rose_uniform_layer_1.png": mila_rose_uniform_layer_1,
    "models/armor/mila_rose_uniform_layer_2.png": mila_rose_uniform_layer_2,
    "models/armor/mila_rose_uniform_layer_1_released.png": lambda: mila_rose_uniform_layer_1(True),
    "models/armor/mila_rose_uniform_layer_2_released.png": lambda: mila_rose_uniform_layer_2(True),
    "models/armor/sung_sun_uniform_layer_1.png": sung_sun_uniform_layer_1,
    "models/armor/sung_sun_uniform_layer_2.png": sung_sun_uniform_layer_2,
    "models/armor/sung_sun_uniform_layer_1_released.png": lambda: sung_sun_uniform_layer_1(True),
    "models/armor/sung_sun_uniform_layer_2_released.png": lambda: sung_sun_uniform_layer_2(True),
    "models/armor/charlotte_uniform_layer_1.png": charlotte_uniform_layer_1,
    "models/armor/charlotte_uniform_layer_2.png": charlotte_uniform_layer_2,
    "models/armor/charlotte_uniform_layer_1_released.png": lambda: charlotte_uniform_layer_1(True),
    "models/armor/charlotte_uniform_layer_2_released.png": lambda: charlotte_uniform_layer_2(True),
    "models/armor/abirama_uniform_layer_1.png": abirama_uniform_layer_1,
    "models/armor/abirama_uniform_layer_2.png": abirama_uniform_layer_2,
    "models/armor/abirama_uniform_layer_1_released.png": lambda: abirama_uniform_layer_1(True),
    "models/armor/abirama_uniform_layer_2_released.png": lambda: abirama_uniform_layer_2(True),
    "models/armor/findorr_uniform_layer_1.png": findorr_uniform_layer_1,
    "models/armor/findorr_uniform_layer_2.png": findorr_uniform_layer_2,
    "models/armor/findorr_uniform_layer_1_released.png": lambda: findorr_uniform_layer_1(True),
    "models/armor/findorr_uniform_layer_2_released.png": lambda: findorr_uniform_layer_2(True),
    "models/armor/poww_uniform_layer_1.png": lambda: Canvas(64, 32),
    "models/armor/poww_uniform_layer_2.png": lambda: Canvas(64, 32),
    "models/armor/poww_uniform_layer_1_released.png": lambda: Canvas(64, 32),
    "models/armor/poww_uniform_layer_2_released.png": lambda: Canvas(64, 32),
    "models/armor/ggio_uniform_layer_1.png": ggio_uniform_layer_1,
    "models/armor/ggio_uniform_layer_2.png": ggio_uniform_layer_2,
    "models/armor/ggio_uniform_layer_1_released.png": lambda: ggio_uniform_layer_1(True),
    "models/armor/ggio_uniform_layer_2_released.png": lambda: ggio_uniform_layer_2(True),
    "models/armor/nirgge_uniform_layer_1.png": lambda: Canvas(64, 32),
    "models/armor/nirgge_uniform_layer_2.png": lambda: Canvas(64, 32),
    "models/armor/nirgge_uniform_layer_1_released.png": lambda: Canvas(64, 32),
    "models/armor/nirgge_uniform_layer_2_released.png": lambda: Canvas(64, 32),
    "models/armor/di_roy_uniform_layer_1.png": di_roy_uniform_layer_1,
    "models/armor/di_roy_uniform_layer_2.png": di_roy_uniform_layer_2,
    "models/armor/nakeem_uniform_layer_1.png": lambda: Canvas(64, 32),
    "models/armor/nakeem_uniform_layer_2.png": lambda: Canvas(64, 32),
    "models/armor/edrad_uniform_layer_1.png": edrad_uniform_layer_1,
    "models/armor/edrad_uniform_layer_2.png": edrad_uniform_layer_2,
    "models/armor/edrad_uniform_layer_1_released.png": lambda: edrad_uniform_layer_1(True),
    "models/armor/edrad_uniform_layer_2_released.png": lambda: edrad_uniform_layer_2(True),
    "models/armor/yylfordt_uniform_layer_1.png": yylfordt_uniform_layer_1,
    "models/armor/yylfordt_uniform_layer_2.png": yylfordt_uniform_layer_2,
    "models/armor/yylfordt_uniform_layer_1_released.png": lambda: yylfordt_uniform_layer_1(True),
    "models/armor/yylfordt_uniform_layer_2_released.png": lambda: yylfordt_uniform_layer_2(True),
    "models/armor/shawlong_uniform_layer_1.png": shawlong_uniform_layer_1,
    "models/armor/shawlong_uniform_layer_2.png": shawlong_uniform_layer_2,
    "models/armor/shawlong_uniform_layer_1_released.png": lambda: shawlong_uniform_layer_1(True),
    "models/armor/shawlong_uniform_layer_2_released.png": lambda: shawlong_uniform_layer_2(True),
    "models/armor/loly_uniform_layer_1.png": loly_uniform_layer_1,
    "models/armor/loly_uniform_layer_2.png": loly_uniform_layer_2,
    "models/armor/loly_uniform_layer_1_released.png": lambda: loly_uniform_layer_1(True),
    "models/armor/loly_uniform_layer_2_released.png": lambda: loly_uniform_layer_2(True),
    "models/armor/menoly_uniform_layer_1.png": menoly_uniform_layer_1,
    "models/armor/menoly_uniform_layer_2.png": menoly_uniform_layer_2,
    "models/armor/wonderweiss_uniform_layer_1.png": wonderweiss_uniform_layer_1,
    "models/armor/wonderweiss_uniform_layer_2.png": wonderweiss_uniform_layer_2,
    "models/armor/wonderweiss_uniform_layer_1_released.png": lambda: wonderweiss_uniform_layer_1(True),
    "models/armor/wonderweiss_uniform_layer_2_released.png": lambda: wonderweiss_uniform_layer_2(True),
    "models/armor/rudbornn_uniform_layer_1.png": rudbornn_uniform_layer_1,
    "models/armor/rudbornn_uniform_layer_2.png": rudbornn_uniform_layer_2,
    "models/armor/rudbornn_uniform_layer_1_released.png": lambda: rudbornn_uniform_layer_1(True),
    "models/armor/rudbornn_uniform_layer_2_released.png": lambda: rudbornn_uniform_layer_2(True),
    "models/armor/ayon_uniform_layer_1.png": lambda: Canvas(64, 32),
    "models/armor/ayon_uniform_layer_2.png": lambda: Canvas(64, 32),
    "models/armor/ayon_uniform_layer_1_released.png": lambda: Canvas(64, 32),
    "models/armor/ayon_uniform_layer_2_released.png": lambda: Canvas(64, 32),
    "models/armor/harribel_uniform_layer_1.png": harribel_uniform_layer_1,
    "models/armor/harribel_uniform_layer_2.png": arrancar_uniform_layer_2,
    "models/armor/harribel_uniform_layer_1_released.png": harribel_uniform_layer_1_released,
    "models/armor/harribel_uniform_layer_2_released.png": recoloured(
        arrancar_uniform_layer_2, {ARRANCAR_WHITE: TIBURON_SUIT, ARRANCAR_FOLD: TIBURON_SUIT_SHADE,
                                   ARRANCAR_BLACK: BONE}, "harribel_suit"),
    "models/armor/baraggan_uniform_layer_1.png": baraggan_uniform_layer_1,
    "models/armor/baraggan_uniform_layer_1_released.png": baraggan_uniform_layer_1_released,
    "models/armor/baraggan_uniform_layer_2.png": arrancar_uniform_layer_2,
    "models/armor/baraggan_uniform_layer_2_released.png": legless(arrancar_uniform_layer_2),
    "models/armor/dordoni_uniform_layer_1.png": dordoni_uniform_layer_1,
    "models/armor/dordoni_uniform_layer_2.png": arrancar_uniform_layer_2,
    "models/armor/dordoni_uniform_layer_1_released.png": lambda: dordoni_uniform_layer_1(True),
    "models/armor/dordoni_uniform_layer_2_released.png": arrancar_uniform_layer_2,
    "models/armor/cirucci_uniform_layer_1.png": cirucci_uniform_layer_1,
    "models/armor/cirucci_uniform_layer_2.png": cirucci_uniform_layer_2,
    "models/armor/cirucci_uniform_layer_1_released.png": cirucci_uniform_layer_1,
    "models/armor/cirucci_uniform_layer_2_released.png": cirucci_uniform_layer_2,
    "models/armor/gantenbainne_uniform_layer_1.png": gantenbainne_uniform_layer_1,
    "models/armor/gantenbainne_uniform_layer_2.png": arrancar_uniform_layer_2,
    "models/armor/gantenbainne_uniform_layer_1_released.png": lambda: gantenbainne_uniform_layer_1(True),
    "models/armor/gantenbainne_uniform_layer_2_released.png": arrancar_uniform_layer_2,
    "models/armor/luppi_uniform_layer_1.png": luppi_uniform_layer_1,
    "models/armor/luppi_uniform_layer_2.png": luppi_uniform_layer_2,
    "models/armor/luppi_uniform_layer_1_released.png": luppi_uniform_layer_1,
    "models/armor/luppi_uniform_layer_2_released.png": luppi_uniform_layer_2,
    "models/armor/starrk_uniform_layer_1.png": starrk_uniform_layer_1,
    "models/armor/starrk_uniform_layer_1_released.png": starrk_uniform_layer_1_released,
    "models/armor/starrk_uniform_layer_2.png": arrancar_uniform_layer_2,
    "models/armor/starrk_uniform_layer_2_released.png": arrancar_uniform_layer_2,
    "item/caja_negacion.png": caja_negacion_icon,
    "item/mask_fragment.png": mask_fragment_icon,
    "item/hollow_bait.png": hollow_bait_icon,
    "item/war_declaration.png": war_declaration_icon,
    "item/sun_key.png": sun_key,
    "item/oken.png": oken,
    "entity/shadow_pool.png": shadow_pool,
    "item/soul_candy.png": soul_candy_icon,
    "item/shineiyaku.png": shineiyaku_icon,
    "item/still_silver.png": still_silver_icon,
    "item/gigai.png": gigai_icon,
    "item/substitute_badge.png": substitute_badge_icon,
    "item/tenshintai.png": tenshintai_icon,
    "entity/heilig_pfeil.png": heilig_pfeil,
    "entity/blut_vene.png": blut_vene,
    "entity/shunko_0.png": shunko(0),
    "entity/shunko_1.png": shunko(1),
    "entity/shunko_2.png": shunko(2),
    "entity/shunko_3.png": shunko(3),
    "entity/tensa_zangetsu_coat.png": tensa_zangetsu_coat,
    "entity/hihio_zabimaru_pelt.png": hihio_zabimaru_pelt,
    "entity/hakka_no_togame_robe.png": hakka_no_togame_robe,
    "entity/complete_fullbring.png": complete_fullbring,
    "entity/complete_fullbring_light.png": complete_fullbring_light,
    "entity/lieutenant_badges.png": lieutenant_badges,
    **{"entity/haori_%s.png" % name: captain_haori(name) for name in list(DIVISION_GLYPHS)[:13]},
    "item/sanrei_glove.png": sanrei_glove_icon,
    "item/seele_schneider.png": seele_schneider_icon,
    "item/seele_schneider_formed.png": seele_schneider_formed_icon,
    "item/empty_ginto.png": empty_ginto_icon,
    "item/ginto.png": ginto_icon,
    "item/quincy_zeichen.png": quincy_zeichen_icon,
    "item/letzt_bogen_pulling_0.png": letzt_bogen(0),
    "item/letzt_bogen_pulling_1.png": letzt_bogen(1),
    "item/letzt_bogen_pulling_2.png": letzt_bogen(2),
    "item/ginrei_kojaku_pulling_0.png": ginrei_kojaku(0),
    "item/ginrei_kojaku_pulling_1.png": ginrei_kojaku(1),
    "item/ginrei_kojaku_pulling_2.png": ginrei_kojaku(2),
    "mob_effect/gritz.png": gritz_icon,
    "mob_effect/senescencia.png": senescencia_icon,
    "mob_effect/rime.png": rime_icon,
    "mob_effect/weight.png": weight_icon,
    "mob_effect/fear.png": fear_icon,
    "mob_effect/lethal_dose.png": dose_icon,
    "mob_effect/brittle.png": brittle_icon,
    "mob_effect/saketsu.png": saketsu_icon,
    "mob_effect/numb_legs.png": numb_legs_icon,
    "mob_effect/numb_arms.png": numb_arms_icon,
    "mob_effect/liquid.png": liquid_icon,
    "entity/liquid.png": liquid_puddle,
    "entity/sanrei_glove.png": sanrei_glove_layer,
    "entity/letzt_stil.png": letzt_stil,
    "entity/letzt_pfeil.png": letzt_pfeil,
    "entity/seele_schneider.png": seele_schneider_entity,
    "entity/vollstandig.png": vollstandig,
    "entity/segunda.png": segunda,
    "entity/segunda_glow.png": segunda_glow,
    "entity/full_hollow.png": full_hollow,
    "entity/full_hollow_mane.png": full_hollow_mane,
    "entity/hollow_crown.png": hollow_crown,
    "entity/ginto_cast.png": ginto_cast,
    "entity/hollow_player.png": hollow_player,
    "entity/hollow_vasto_lorde.png": hollow_vasto_lorde,
    "entity/arrancar_hole.png": arrancar_hole,
    "entity/arrancar_digits.png": arrancar_digits,
    "entity/arrancar.png": arrancar_npc,
    "entity/grimmjow.png": recoloured(arrancar_npc, {HOLLOW_BLACK: GRIMMJOW_HAIR}, "grimmjow"),
    "entity/grimmjow_look.png": grimmjow_look,
    "entity/aaroniero.png": aaroniero,
    "entity/aaroniero_look.png": aaroniero_look,
    "entity/szayelaporro.png": szayelaporro,
    "entity/szayelaporro_look.png": szayelaporro_look,
    "entity/lumina.png": servant("lumina", LUMINA_HAIR),
    "entity/verona.png": servant("verona", VERONA_HAIR),
    "entity/soul_copy_eyes.png": soul_copy_eyes,
    "entity/zommari.png": zommari,
    "entity/zommari_look.png": zommari_look,
    "entity/nnoitra.png": recoloured(arrancar_npc, {VOID: ARRANCAR_SKIN}, "nnoitra"),  # his one eye is his look's
    "entity/nnoitra_look.png": nnoitra_look,
    "entity/tesla.png": tesla,
    "entity/verruga.png": verruga,
    "entity/ulquiorra.png": recoloured(arrancar_npc, {ARRANCAR_SKIN: ULQUIORRA_SKIN, VOID: ULQUIORRA_SKIN}, "ulquiorra"),
    "entity/ulquiorra_look.png": ulquiorra_look,
    "entity/ulquiorra_segunda.png": ulquiorra_segunda_skin,
    "entity/ulquiorra_segunda_look.png": ulquiorra_segunda_look,
    "entity/yammy.png": recoloured(
        arrancar_npc, dict.fromkeys((ARRANCAR_SKIN, HOLLOW_BLACK, VOID), YAMMY_SKIN), "yammy"),
    "entity/yammy_look.png": yammy_look,
    "entity/yammy_last.png": yammy_last,
    "entity/yammy_last_look.png": yammy_last_look,
    "entity/harribel.png": harribel,
    "entity/harribel_look.png": harribel_look,
    "entity/apacci.png": apacci,
    "entity/apacci_look.png": apacci_look,
    "entity/ayon.png": lambda: Canvas(64, 64),
    "entity/ayon_look.png": ayon_look,
    "entity/mila_rose.png": mila_rose,
    "entity/mila_rose_look.png": mila_rose_look,
    "entity/sung_sun.png": sung_sun,
    "entity/sung_sun_look.png": sung_sun_look,
    "entity/charlotte.png": charlotte,
    "entity/charlotte_look.png": charlotte_look,
    "entity/abirama.png": abirama,
    "entity/abirama_look.png": abirama_look,
    "entity/findorr.png": findorr,
    "entity/findorr_look.png": findorr_look,
    "entity/poww.png": poww,
    "entity/poww_look.png": poww_look,
    "entity/ggio.png": ggio,
    "entity/ggio_look.png": ggio_look,
    "entity/nirgge.png": nirgge,
    "entity/nirgge_look.png": nirgge_look,
    "entity/di_roy.png": di_roy,
    "entity/di_roy_look.png": di_roy_look,
    "entity/nakeem.png": nakeem,
    "entity/nakeem_look.png": nakeem_look,
    "entity/edrad.png": edrad,
    "entity/edrad_look.png": edrad_look,
    "entity/yylfordt.png": yylfordt,
    "entity/yylfordt_look.png": yylfordt_look,
    "entity/shawlong.png": shawlong,
    "entity/shawlong_look.png": shawlong_look,
    "entity/loly.png": loly,
    "entity/loly_look.png": loly_look,
    "entity/menoly.png": menoly,
    "entity/menoly_look.png": menoly_look,
    "entity/wonderweiss.png": wonderweiss,
    "entity/wonderweiss_look.png": wonderweiss_look,
    "entity/rudbornn.png": rudbornn,
    "entity/rudbornn_look.png": rudbornn_look,
    "entity/tiburon_water.png": tiburon_water,
    "entity/tiburon_water_boiling.png": lambda: tiburon_water(True),
    "entity/tiburon_water_cascada.png": tiburon_cascada,
    "entity/baraggan.png": baraggan,
    "entity/baraggan_look.png": baraggan_look,
    "entity/baraggan_released.png": baraggan_released,
    "entity/baraggan_released_look.png": baraggan_released_look,
    "entity/dordoni.png": dordoni,
    "entity/dordoni_look.png": dordoni_look,
    "entity/cirucci.png": cirucci,
    "entity/cirucci_look.png": cirucci_look,
    "entity/gantenbainne.png": gantenbainne,
    "entity/gantenbainne_look.png": gantenbainne_look,
    "entity/luppi.png": luppi,
    "entity/luppi_look.png": luppi_look,
    "entity/nel.png": nel,
    "entity/nelliel.png": nelliel,
    "entity/bawabawa.png": bawabawa,
    "entity/orihime.png": orihime,
    "entity/roka.png": roka,
    "entity/calavera.png": calavera,
    "entity/pesche.png": pesche,
    "entity/dondochakka.png": dondochakka,
    "entity/starrk.png": starrk,
    "entity/starrk_look.png": starrk_look,
    "entity/starrk_released.png": recoloured(starrk, dict.fromkeys((ARRANCAR_WHITE, ARRANCAR_FOLD), STARRK_SKIN)),
    "entity/lilynette.png": lilynette,
    # A wolf of his pack: the hound without its hole, in grey-blue light half seen through.
    "entity/pack_wolf.png": recoloured(hound, {HOLLOW_BLACK: (108, 134, 176, 130), HOLLOW_SHADE: (164, 188, 222, 160),
                                               VOID: (108, 134, 176, 130)}, "pack_wolf"),
    "entity/duty_shinigami.png": duty_shinigami,
    "entity/division_officer_1.png": division_officer(0),
    "entity/division_officer_2.png": division_officer(1, (8, 10, 9, 14), (15, 10, 16, 14)),  # a lock down each cheek
    "entity/division_officer_3.png": division_officer(2, (8, 14, 16, 16)),                   # a beard
    "entity/division_officer_4.png": division_officer(3, (12, 10, 16, 12), (15, 12, 16, 15)),  # a fringe swept to one side
    "entity/kirinji.png": kirinji,
    "entity/hikifune.png": hikifune,
    "entity/nimaiya.png": nimaiya,
    "entity/senjumaru.png": senjumaru,
    "entity/ichibe.png": ichibe,
    "entity/ginjo.png": ginjo,
    "entity/tsukishima.png": tsukishima,
    "entity/giriko.png": giriko,
    "entity/riruka.png": riruka,
    "entity/jackie.png": jackie,
    "entity/yukio.png": yukio,
    "entity/moe.png": moe,
    "entity/shinji.png": shinji,
    "entity/hiyori.png": hiyori,
    "entity/love.png": love,
    "entity/rose.png": rose,
    "entity/lisa.png": lisa,
    "entity/kensei.png": kensei,
    "entity/mashiro.png": mashiro,
    "entity/hachigen.png": hachigen,
    "entity/tessai.png": tessai,
    "entity/kido_pillar.png": kido_pillar,
    "entity/kido_coffin.png": kido_coffin,
    "entity/kido_blade.png": kido_blade,
    "entity/kido_seal.png": kido_seal,
    "entity/kido_dragon.png": kido_dragon,
    "entity/yamamoto.png": yamamoto,
    "entity/yamamoto_beard.png": yamamoto_beard,
    "entity/kyoraku.png": kyoraku,
    "entity/ukitake.png": ukitake,
    "entity/captain/yamamoto.png": captain_yamamoto,
    "entity/captain/soi_fon.png": soi_fon,
    "entity/captain/kira.png": kira,
    "entity/captain/unohana.png": unohana,
    "entity/captain/hinamori.png": hinamori,
    "entity/captain/byakuya.png": byakuya,
    "entity/captain/komamura.png": komamura,
    "entity/captain/kyoraku.png": captain_kyoraku,
    "entity/captain/hisagi.png": hisagi,
    "entity/captain/hitsugaya.png": hitsugaya,
    "entity/captain/zaraki.png": zaraki,
    "entity/captain/zaraki_unpatched.png": lambda: zaraki(False),
    "entity/captain/mayuri.png": mayuri,
    "entity/captain/ukitake.png": captain_ukitake,
    "entity/kisuke_urahara.png": kisuke_urahara,
    "entity/training_dummy.png": training_dummy,
    "entity/tenshintai.png": tenshintai,
    **{"entity/gate_keeper/%s.png" % name: gate_keeper(gate) for gate, name in enumerate(GATE_NAMES)},
    "entity/inner_hollow.png": inner_hollow,
    "entity/zangetsu_spirit.png": zangetsu_spirit,
    "entity/zabimaru_spirit.png": zabimaru_spirit,
    "entity/senbonzakura_spirit.png": senbonzakura_spirit,
    "entity/sode_no_shirayuki_spirit.png": sode_no_shirayuki_spirit,
    "entity/shinso_spirit.png": shinso_spirit,
    "entity/ashisogi_jizo_spirit.png": ashisogi_jizo_spirit,
    "entity/konjiki.png": konjiki,
    "entity/ryujin_jakka_spirit.png": ryujin_jakka_spirit,
    "entity/kazeshini_spirit.png": kazeshini_spirit,
    "entity/katen_kyokotsu_spirit.png": katen_kyokotsu_spirit,
    "entity/hozukimaru_spirit.png": hozukimaru_spirit,
    "entity/tenken_spirit.png": tenken_spirit,
    "entity/suzumushi_spirit.png": suzumushi_spirit,
    "entity/sakanade_spirit.png": sakanade_spirit,
    "entity/kinshara_spirit.png": kinshara_spirit,
    "entity/tachikaze_spirit.png": tachikaze_spirit,
    "entity/tekken_tachikaze_bands.png": tekken_tachikaze_bands,
    "entity/hollow_player_mask.png": hollow_player_mask,
    "entity/hollow_player_mask_cracked.png": cracked(hollow_player_mask, [(8, 1), (6, 2), (6, 5), (5, 6)]),
    "entity/hollow_player_mask_eyes.png": hollow_player_mask_eyes,
    **{"entity/visored_mask/%s.png" % name: draw for name, (draw, _) in VISORED_MASKS.items()},
    **{"entity/visored_mask/%s_half.png" % name: visored_half(*mask) for name, mask in VISORED_MASKS.items()},
    "misc/hollow_mask_edge.png": hollow_mask_edge,
    "misc/hollow_mask_edge_cracked.png": hollow_mask_edge_cracked,
    "block/sekkiseki.png": sekkiseki,
    "block/koryu.png": koryu,
    "block/white_sand.png": white_sand,
    "block/white_sandstone.png": white_sandstone,
    "block/white_sandstone_top.png": white_sandstone_top,
    "block/hueco_quartz.png": hueco_quartz,
    "block/hueco_quartz_top.png": hueco_quartz_top,
    "block/hueco_quartz_bricks.png": hueco_quartz_bricks,
    "block/las_noches_stone.png": las_noches_stone,
    "block/las_noches_tiles.png": las_noches_tiles,
    "block/las_noches_trim.png": las_noches_trim,
    "block/las_noches_sky.png": las_noches_sky,
    "block/las_noches_screen.png": las_noches_screen,
    "block/hell_stone.png": hell_stone,
    "block/silbern_stone.png": silbern_stone,
    "block/silbern_tiles.png": silbern_tiles,
    "block/silbern_pillar.png": silbern_pillar,
    "block/silbern_pillar_top.png": silbern_pillar_top,
    "block/silbern_crest.png": silbern_crest,
    "block/sun_gate.png": sun_gate,
    "environment/shadow_sun.png": shadow_sun,
    "environment/wahrwelt_sun.png": wahrwelt_sun,
    "environment/digital_invader.png": digital_invader,
    "entity/invader.png": invader,
    "mob_effect/doll.png": doll_icon,
    "mob_effect/old_friend.png": old_friend_icon,
    "block/reiokyu_stone.png": reiokyu_stone,
    "block/reiokyu_tiles.png": reiokyu_tiles,
    "block/reiokyu_pillar.png": reiokyu_pillar,
    "block/reiokyu_pillar_top.png": reiokyu_pillar_top,
    "block/reiokyu_crest.png": reiokyu_crest,
    "block/reiokyu_dais.png": reiokyu_dais,
    "block/emperors_cup.png": emperors_cup,
    "environment/palace_sun.png": palace_sun,
    "entity/tenchuren.png": tenchuren,
    "entity/soul_king.png": soul_king,
    "entity/soul_king_awake.png": lambda: soul_king(True),
    "block/black_iron.png": black_iron,
    "block/white_plaster.png": white_plaster,
    "block/black_plaster.png": recoloured(white_plaster, {PLASTER: BLACK_PLASTER, PLASTER_GRAIN: BLACK_PLASTER_GRAIN},
                                          "black_plaster"),
    "block/roof_tiles.png": roof_tiles,
    "block/shoji.png": shoji,
    "block/shoji_top.png": shoji_top,
    "block/shoji_door_top.png": shoji_door(False),
    "block/shoji_door_bottom.png": shoji_door(True),
    "item/shoji_door.png": shoji_door_icon,
    "block/tatami.png": tatami,
    "block/tatami_side.png": tatami_side,
    **{"block/division_banner_%s.png" % name: division_banner(name) for name in DIVISION_GLYPHS},
    "block/great_gate.png": great_gate,
    "block/wicket_top.png": wicket(False),
    "block/wicket_bottom.png": wicket(True),
    "item/wicket.png": wicket_icon,
}
TEXTURES.update({"entity/town/%s.png" % name: draw for name, draw in TOWN_LOOKS.items()})
for fx_part in ("outer", "core"):
    for fx_name, fx_draw, fx_frames in (("wisp", fx_wisp, 6), ("ring", fx_ring, 4), ("slash", fx_slash, 5)):
        for fx_frame in range(fx_frames):
            TEXTURES["particle/%s_%s_%d.png" % (fx_name, fx_part, fx_frame)] = (
                lambda draw=fx_draw, frame=fx_frame, core=fx_part == "core": draw(frame, core))
    for fx_name, fx_draw in (("glow", fx_glow), ("spark", fx_spark), ("bolt", fx_bolt)):
        TEXTURES["particle/%s_%s.png" % (fx_name, fx_part)] = lambda draw=fx_draw, core=fx_part == "core": draw(core)


def encode(canvas):
    raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in canvas.rows)

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    header = struct.pack(">IIBBBBB", canvas.width, canvas.height, 8, 6, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")


def decode(data):
    """Returns (width, height, rows of RGBA tuples) for an 8-bit RGBA PNG, or raises ValueError."""
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("not a PNG")
    pos, idat, header = 8, b"", None
    while pos < len(data):
        length, tag = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + length]
        if tag == b"IHDR":
            header = struct.unpack(">IIBBBBB", body)
        elif tag == b"IDAT":
            idat += body
        pos += 12 + length
    if header is None or header[2:5] != (8, 6, 0) or header[6] != 0:
        raise ValueError("not an 8-bit RGBA PNG without interlacing")
    width, height = header[0], header[1]
    raw = zlib.decompress(idat)
    stride = width * 4
    rows, previous, pos = [], bytearray(stride), 0
    for _ in range(height):
        kind, line = raw[pos], bytearray(raw[pos + 1:pos + 1 + stride])
        pos += 1 + stride
        for i in range(stride):
            left = line[i - 4] if i >= 4 else 0
            up = previous[i]
            corner = previous[i - 4] if i >= 4 else 0
            if kind == 1:
                line[i] = (line[i] + left) & 0xFF
            elif kind == 2:
                line[i] = (line[i] + up) & 0xFF
            elif kind == 3:
                line[i] = (line[i] + (left + up) // 2) & 0xFF
            elif kind == 4:
                guess = left + up - corner
                pa, pb, pc = abs(guess - left), abs(guess - up), abs(guess - corner)
                pick = left if pa <= pb and pa <= pc else up if pb <= pc else corner
                line[i] = (line[i] + pick) & 0xFF
            elif kind != 0:
                raise ValueError("unknown PNG filter %d" % kind)
        rows.append([tuple(line[x * 4:x * 4 + 4]) for x in range(width)])
        previous = line
    return width, height, rows


def main(argv):
    check = "--check" in argv
    stale = []
    for name, draw in TEXTURES.items():
        canvas = draw()
        path = ASSETS / name
        if check:
            try:
                width, height, rows = decode(path.read_bytes())
            except (OSError, ValueError) as error:
                stale.append("%s: %s" % (path, error))
                continue
            if (width, height) != (canvas.width, canvas.height) or rows != canvas.rows:
                stale.append("%s: differs from what %s draws" % (path, draw.__name__))
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(encode(canvas))
            print("wrote", path)
    if stale:
        print("Placeholder textures are out of date. Run python3 tools/art/make_placeholders.py", file=sys.stderr)
        for line in stale:
            print("  " + line, file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
