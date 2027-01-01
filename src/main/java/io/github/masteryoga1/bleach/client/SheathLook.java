package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.soul.OwnSwords;
import javax.annotation.Nullable;
import net.minecraft.util.FastColor;

/**
 * How a sheathed zanpakutō looks, chosen by the model number of the blade (its
 * {@code custom_model_data}, see {@code ShinigamiLogic.sheathedModel}). Most blades hang at the hip
 * in a saya; Zangetsu has none and is carried across the back, wrapped in white cloth. Colours are
 * plain RGB.
 *
 * @param onBack    carried across the back instead of at the hip
 * @param saya      the scabbard, or for a blade on the back the cloth wrapped round it
 * @param fitting   the guard, the end caps and the bands round a wrapped blade
 * @param tsuka     the hilt wrap
 * @param length    how long the scabbard (or the wrapped blade) is, in blocks
 * @param thickness how deep the scabbard is, or how broad the wrapped blade, in blocks
 */
public record SheathLook(boolean onBack, int saya, int fitting, int tsuka, float length, float thickness) {
    /** The plain Asauchi: a black saya, gold fittings and a dark blue-grey hilt. */
    public static final SheathLook ASAUCHI = new SheathLook(false, 0x16161A, 0xC49C3A, 0x28243E, 0.70F, 0.09F);
    /** Zabimaru, sealed or released: a dark red saya, bronze fittings and a red hilt. */
    public static final SheathLook ZABIMARU = new SheathLook(false, 0x5A1418, 0xAA783C, 0x962424, 0.72F, 0.09F);
    /** Senbonzakura, sealed or a bare hilt put away: a white saya, bronze fittings and a lavender hilt. */
    public static final SheathLook SENBONZAKURA = new SheathLook(false, 0xE9E7EC, 0xA8763E, 0x9A8CBE, 0.70F, 0.09F);
    /** Hyōrinmaru, sealed or released: a dark blue saya, bronze fittings and a light blue hilt. */
    public static final SheathLook HYORINMARU = new SheathLook(false, 0x1E2C52, 0xAA783C, 0x82B9DC, 0.74F, 0.09F);
    /** Sode no Shirayuki, sealed or released: a black saya, iron fittings and a red-brown hilt. */
    public static final SheathLook SODE_NO_SHIRAYUKI = new SheathLook(false, 0x1B1A20, 0x6C6A76, 0x8C4E3E, 0.72F, 0.09F);
    /** Suzumebachi, sealed or released: a short black saya, gold fittings and an amber hilt. */
    public static final SheathLook SUZUMEBACHI = new SheathLook(false, 0x17161A, 0xC49C3A, 0xD9A92F, 0.44F, 0.08F);
    /** Nejibana, sealed or released, its shaft drawn in: a dark green saya, silver fittings and a sea-green hilt. */
    public static final SheathLook NEJIBANA = new SheathLook(false, 0x173A38, 0xB4BCC4, 0x3F9C8E, 0.72F, 0.09F);
    /** Haineko, sealed or a bare hilt put away: a dark grey saya, iron fittings and a dark red hilt. */
    public static final SheathLook HAINEKO = new SheathLook(false, 0x37343A, 0x7C7A80, 0x6E2230, 0.70F, 0.09F);
    /** Wabisuke, sealed or released: a slate saya, dark iron fittings and a hilt of dark cord. */
    public static final SheathLook WABISUKE = new SheathLook(false, 0x434A58, 0x565B66, 0x23262E, 0.70F, 0.09F);
    /** Shinsō, sealed or released: a short white saya, pale gold fittings and a light blue hilt. */
    public static final SheathLook SHINSO = new SheathLook(false, 0xDCDEE4, 0xC8B27A, 0x8FB2CC, 0.44F, 0.08F);
    /** Tobiume, sealed or released: a dark plum saya, bronze fittings and a hilt the pink of its flower. */
    public static final SheathLook TOBIUME = new SheathLook(false, 0x4A2030, 0xB08A54, 0xD0708C, 0.68F, 0.08F);
    /** Ashisogi Jizō, sealed or released: a dark violet saya, bright gold fittings and a hilt the green of old bronze. */
    public static final SheathLook ASHISOGI_JIZO = new SheathLook(false, 0x2C2038, 0xE0B23C, 0x4C6B4A, 0.66F, 0.09F);
    /** Ryūjin Jakka, sealed or released: a saya of dark red-brown wood, old gold fittings and a dark purple hilt. */
    public static final SheathLook RYUJIN_JAKKA = new SheathLook(false, 0x3A1C16, 0xB98A3A, 0x4A2F5E, 0.66F, 0.09F);
    /** Kazeshini, sealed or his two sickles put away: a black-green saya, dull steel fittings and a hilt of dark teal. */
    public static final SheathLook KAZESHINI = new SheathLook(false, 0x14201F, 0x8A9498, 0x2C6660, 0.70F, 0.09F);
    /** Sōgyo no Kotowari, sealed or its two blades put away: a dark blue-grey saya, bronze fittings and a crimson hilt. */
    public static final SheathLook SOGYO_NO_KOTOWARI = new SheathLook(false, 0x26303E, 0xAA8450, 0x8E2A34, 0.70F, 0.09F);
    /** Katen Kyōkotsu, sealed or its two blades put away: a midnight blue saya, gold fittings and a rose hilt. */
    public static final SheathLook KATEN_KYOKOTSU = new SheathLook(false, 0x1E2440, 0xD8B04A, 0xC25A7E, 0.80F, 0.10F);
    /** Hōzukimaru, sealed or its spear put together again: a saya of bare yellow wood, dark fittings and a red hilt. */
    public static final SheathLook HOZUKIMARU = new SheathLook(false, 0xC99A4A, 0x3A3436, 0xA8322C, 0.72F, 0.09F);
    /** Tenken, sealed or its giant sent away: a long saya of dark red, bronze fittings and a grey hilt. */
    public static final SheathLook TENKEN = new SheathLook(false, 0x6A2420, 0xAA783C, 0x6E7078, 0.84F, 0.10F);
    /** Suzumushi, sealed or released: a saya of dark violet, silver fittings and a hilt of pale violet. */
    public static final SheathLook SUZUMUSHI = new SheathLook(false, 0x2B2440, 0xB4BCC4, 0x9A94C8, 0.70F, 0.09F);
    /** Sakanade, sealed or released: a green saya, pale gold fittings and a hilt of a darker green. */
    public static final SheathLook SAKANADE = new SheathLook(false, 0x3E7A52, 0xD2B45A, 0x2E5C40, 0.72F, 0.09F);
    /** Kinshara, sealed or released: a dark red saya, gold fittings and an orange hilt. */
    public static final SheathLook KINSHARA = new SheathLook(false, 0x5A2A1E, 0xD9B04A, 0xD9782A, 0.72F, 0.09F);
    /** Tachikaze, sealed or released: a short black saya and white weaving. */
    public static final SheathLook TACHIKAZE = new SheathLook(false, 0x141416, 0x8A8A92, 0xE4E4E8, 0.46F, 0.08F);
    /** Zangetsu in Shikai: the broad cleaver across the back, wrapped in white cloth with the hilt over the shoulder. */
    public static final SheathLook ZANGETSU = new SheathLook(true, 0xECE8DC, 0xBEB8AA, 0xECE8DC, 1.25F, 0.30F);

    /** The look for a sheathed blade of this model number, or null for -1 (no blade sheathed) and a Bankai's. */
    @Nullable
    public static SheathLook forModel(int model) {
        if (model < 0) {
            return null;
        }
        int hilt = OwnSwords.sheathedColour(model, true);
        if (hilt >= 0) { // One its owner made up: its saya is a darker shade of its power.
            int power = OwnSwords.sheathedColour(model, false);
            return new SheathLook(false, FastColor.ARGB32.lerp(0.62F, power, 0x0A0A10) & 0xFFFFFF, 0xC49C3A, hilt, 0.72F, 0.09F);
        }
        return switch (model) {
            case 1 -> ZANGETSU;
            case 2, 3 -> ZABIMARU;
            // Out of hand its Bankai is over within a second, and it has no sheath until then.
            case 4, 5, 20, 21, 22, 36, 41, 44, 45, 48, 51, 54, 57, 60 -> null;
            case 6, 7 -> SENBONZAKURA;
            case 8, 9 -> HYORINMARU;
            case 10, 11 -> SODE_NO_SHIRAYUKI;
            case 12, 13 -> SUZUMEBACHI;
            case 14, 15 -> NEJIBANA;
            case 16, 17 -> HAINEKO;
            case 18, 19 -> WABISUKE;
            case 23, 24 -> SHINSO;
            case 26, 27 -> TOBIUME;
            case 28, 29 -> ASHISOGI_JIZO;
            case 30, 31 -> RYUJIN_JAKKA;
            case 34, 35 -> KAZESHINI;
            case 37, 38 -> SOGYO_NO_KOTOWARI;
            case 39, 40 -> KATEN_KYOKOTSU;
            case 42, 43 -> HOZUKIMARU;
            case 46, 47 -> TENKEN;
            case 49, 50 -> SUZUMUSHI;
            case 52, 53 -> SAKANADE;
            case 55, 56 -> KINSHARA;
            case 58, 59 -> TACHIKAZE;
            default -> ASAUCHI;
        };
    }
}
