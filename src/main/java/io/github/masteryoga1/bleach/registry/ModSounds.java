package io.github.masteryoga1.bleach.registry;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.emote.Tune;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's sound events. What is heard most (a release, a Getsuga Tenshō, a Cero, the steps, the Quincy's arts, Kidō) has
 * sounds of our own, made by {@code tools/sound/make_sounds.py}; the rest are vanilla sounds, pitched and spread out in
 * {@code assets/bleach/sounds.json}. A Hollow's howl, a Shrieker's cry and its ringing tongue, the Gate of Hell,
 * Fishbone D's roar, a Menos Grande's cries, a Cero, the tearing sky, a Shikai release, a loosed Getsuga Tenshō, a
 * Quincy's awakening and the great Quincy arts (Letzt Stil, the power's return, Heizen, Sprenger and Vollständig)
 * carry much further than a normal mob's sounds, so they are fixed-range events; the rest reach as far as their
 * volume takes them, as usual.
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, BleachMod.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_AMBIENT = fixed("entity.hollow.ambient", 48.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_HURT = variable("entity.hollow.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_DEATH = variable("entity.hollow.death");
    /** A blow to a Hollow's mask, its weak point. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MASK_CRACK = variable("entity.hollow.mask_crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> FISHBONE_D_ROAR = fixed("entity.fishbone_d.roar", 64.0F);
    /** The sky tearing open as a Garganta forms. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GARGANTA_OPEN = fixed("entity.garganta.open", 64.0F);
    /** The soul pager's beep, played only to its holder. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DENREISHINKI_PING = variable("item.denreishinki.ping");
    /** The Asauchi whispering as the bond passes another quarter. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZANPAKUTO_WHISPER = variable("item.zanpakuto.whisper");
    /** A soul settling into Jinzen. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZANPAKUTO_JINZEN = variable("item.zanpakuto.jinzen");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZANPAKUTO_RELEASE = fixed("item.zanpakuto.release", 32.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> BANKAI_RELEASE = fixed("item.zanpakuto.bankai", 64.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> ZANPAKUTO_SEAL = variable("item.zanpakuto.seal");
    /** Zabimaru's segments whipping out and back. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZABIMARU_LASH = variable("item.zabimaru.lash");
    /** A Shinigami's flash step, at where it was. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FLASH_STEP = variable("player.flash_step");
    /** A soul's reiatsu let loose, a Visored's mask drawn over its face, and an Arrancar's blade giving back its beast. */
    public static final DeferredHolder<SoundEvent, SoundEvent> REIATSU_RELEASE = variable("player.reiatsu_release");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_MASK = fixed("player.hollow_mask", 24.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> RESURRECCION = fixed("player.resurreccion", 48.0F);
    /** Kidō: a spell gathering on the key, each Hadō, a Bakudō that binds and one that walls off. Spells name their own. */
    public static final DeferredHolder<SoundEvent, SoundEvent> KIDO_GATHER = variable("kido.gather"),
            KIDO_SHO = variable("kido.sho"), KIDO_BYAKURAI = variable("kido.byakurai"),
            KIDO_SHAKKAHO = variable("kido.shakkaho"), KIDO_SOKATSUI = variable("kido.sokatsui"),
            KIDO_TENRAN = variable("kido.tenran"), KIDO_RAIKOHO = fixed("kido.raikoho", 48.0F),
            KIDO_RAIHO = fixed("kido.raiho", 80.0F), KIDO_PILLARS = variable("kido.pillars"),
            KIDO_COFFIN = fixed("kido.coffin", 64.0F), KIDO_LANCES = fixed("kido.lances", 64.0F),
            KIDO_PYRE = fixed("kido.pyre", 64.0F), KIDO_SONGS = fixed("kido.songs", 48.0F), KIDO_DRAGONS = fixed("kido.dragons", 80.0F),
            KIDO_BIND = variable("kido.bind"), KIDO_WARD = variable("kido.ward");
    /** Reiatsu gathering in the blade for a Getsuga Tenshō. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GETSUGA_GATHER = variable("entity.getsuga_tensho.gather");
    public static final DeferredHolder<SoundEvent, SoundEvent> GETSUGA_FIRE = fixed("entity.getsuga_tensho.fire", 48.0F);
    /** Reishi gathering into the Quincy Cross as a draw begins. */
    public static final DeferredHolder<SoundEvent, SoundEvent> QUINCY_CROSS_DRAW = variable("item.quincy_cross.draw");
    /** A Quincy's power awakening, or growing by a tier. */
    public static final DeferredHolder<SoundEvent, SoundEvent> QUINCY_AWAKEN = fixed("item.quincy_cross.awaken", 24.0F);
    /** Reishi slipping away from a Cross that cannot hold it yet, or from a shot too weak to fire. */
    public static final DeferredHolder<SoundEvent, SoundEvent> QUINCY_CROSS_FIZZLE = variable("item.quincy_cross.fizzle");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEILIG_PFEIL_FIRE = variable("entity.heilig_pfeil.fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEILIG_PFEIL_HIT = variable("entity.heilig_pfeil.hit");
    /** The rush of reishi under a Quincy's feet. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIRENKYAKU = variable("player.hirenkyaku");
    /** Reishi flooding the blood as Blut Vene or Arterie comes on, and ebbing as it ends. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLUT = variable("player.blut");
    /** The pounding heart of a Quincy deep in Hollow poison, played only to them. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_POISON = variable("player.hollow_poison");
    /** The Cross humming once a Letzt Stil draw is charged, or the rite has been held long enough. */
    public static final DeferredHolder<SoundEvent, SoundEvent> QUINCY_CROSS_CHARGED = variable("item.quincy_cross.charged");
    /** The Sanrei Glove torn from the hand. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SANREI_GLOVE_TEAR = variable("item.sanrei_glove.tear");
    /** A Quincy's power flaring up as Letzt Stil begins. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PLAYER_LETZT_STIL = fixed("player.letzt_stil", 32.0F);
    /** The power burning out into the seal. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PLAYER_QUINCY_SEALED = variable("player.quincy_sealed");
    /** The sealed power coming back as Ginrei Kojaku. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PLAYER_QUINCY_RESTORED = fixed("player.quincy_restored", 24.0F);
    /** A blade of reishi forming on a Seele Schneider hilt. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SEELE_SCHNEIDER_FORM = variable("item.seele_schneider.form");
    /** A fired or planted Seele Schneider sticking fast. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SEELE_SCHNEIDER_STICK = variable("entity.seele_schneider.stick");
    /** Reishi running into an empty Gintō. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GINTO_FILL = variable("item.ginto.fill");
    /** A Gintō shattering as its spell is cast. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GINTO_CAST = variable("item.ginto.cast");
    /** Heizen's pillar of light rising. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HEIZEN = fixed("entity.ginto.heizen", 24.0F);
    /** Sprenger setting off the five blades. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SPRENGER = fixed("entity.ginto.sprenger", 32.0F);
    /** Licht Regen loosing its volley. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LICHT_REGEN = variable("player.licht_regen");
    /** Wings of reishi unfolding as Vollständig is taken. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PLAYER_VOLLSTANDIG = fixed("player.vollstandig", 32.0F);
    /** Sklaverei starting to draw in the reishi around its user. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SKLAVEREI = variable("player.sklaverei");
    /** A Hollow player devouring a soul, and gnawing its own chain. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_DEVOUR = variable("player.hollow.devour");
    /** An Adjuchas or a Vasto Lorde player leaping at its foe, and its flesh growing back at once. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_POUNCE = variable("player.hollow.pounce");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_REGROW = variable("player.hollow.regrow");
    /** A Hollow player calling on the power of a kind it has eaten ({@link io.github.masteryoga1.bleach.soul.HollowGift}). */
    public static final DeferredHolder<SoundEvent, SoundEvent> GIFT_WEB = variable("player.gift.web");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIFT_SCREECH = variable("player.gift.screech");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIFT_STING = variable("player.gift.sting");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIFT_QUAKE = variable("player.gift.quake");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIFT_BREATH = variable("player.gift.breath");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIFT_HUNT = variable("player.gift.hunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIFT_PULSE = variable("player.gift.pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIFT_SKIN = variable("player.gift.skin");
    /** A common Hollow kneeling to a stronger one, and that one's call to its pack ({@link io.github.masteryoga1.bleach.soul.HollowPack}); one crowned king, and its Cero gathering ({@link io.github.masteryoga1.bleach.soul.HollowCrown}). */
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_CROWN = variable("player.hollow.crown");
    public static final DeferredHolder<SoundEvent, SoundEvent> ASTADO_GATHER = variable("player.hollow.astado_gather");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_KNEELS = variable("player.hollow.kneels");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_PACK_CALL = variable("player.hollow.pack_call");
    /** The heartbeat of soul hunger, played to the hungry Hollow alone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_PANG = variable("player.hollow.pang");
    /** A hungry Hollow smelling a soul, played to it alone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_SCENT = variable("player.hollow.scent");
    public static final DeferredHolder<SoundEvent, SoundEvent> GILLIAN_AMBIENT = fixed("entity.gillian.ambient", 96.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> GILLIAN_HURT = variable("entity.gillian.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GILLIAN_DEATH = fixed("entity.gillian.death", 96.0F);
    /** A Gillian's tread, every few blocks it walks. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GILLIAN_STEP = variable("entity.gillian.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> ADJUCHAS_AMBIENT = fixed("entity.adjuchas.ambient", 48.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> ADJUCHAS_HURT = variable("entity.adjuchas.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ADJUCHAS_DEATH = variable("entity.adjuchas.death");
    /** A Shrieker's cry, heard from far off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SHRIEKER_AMBIENT = fixed("entity.shrieker.ambient", 48.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> SHRIEKER_HURT = variable("entity.shrieker.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHRIEKER_DEATH = variable("entity.shrieker.death");
    /** The Gate of Hell rising out of the ground, its doors swinging open, the blade from the dark and what laughs there. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HELL_GATE_RISE = fixed("entity.hell_gate.rise", 48.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> HELL_GATE_OPEN = fixed("entity.hell_gate.open", 48.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> HELL_GATE_BLADE = fixed("entity.hell_gate.blade", 48.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> HELL_GATE_LAUGH = fixed("entity.hell_gate.laugh", 48.0F);
    /** Its doors slamming on what it took, and the Gate crumbling away. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HELL_GATE_SLAM = fixed("entity.hell_gate.slam", 48.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> HELL_GATE_CRUMBLE = fixed("entity.hell_gate.crumble", 48.0F);
    /** A Shrieker folding its wings to dive. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SHRIEKER_SWOOP = variable("entity.shrieker.swoop");
    /** A Shrieker's wingbeat, every Shrieker.FLAP_TICKS while it flies. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SHRIEKER_FLAP = variable("entity.shrieker.flap");
    /** A Bat Hollow's screech, and its dive. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BAT_HOLLOW_AMBIENT = variable("entity.bat_hollow.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> BAT_HOLLOW_SWOOP = variable("entity.bat_hollow.swoop");
    /** A Brute Hollow heaving its arms up, and slamming the ground. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTE_HOLLOW_WIND_UP = variable("entity.brute_hollow.wind_up");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRUTE_HOLLOW_SLAM = variable("entity.brute_hollow.slam");
    /** A Hollow of the dunes going down into the sand or coming out of it, and a Scorpion Hollow bursting out at its prey. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SAND_HOLLOW_DIG = variable("entity.sand_hollow.dig");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCORPION_HOLLOW_BURST = variable("entity.scorpion_hollow.burst");
    /** A Shrieker loosing its leeches from its chest, and a leech fastening on a back. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SHRIEKER_LOOSE = variable("entity.shrieker.loose");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHRIEKER_LEECH_CLING = variable("entity.shrieker_leech.cling");
    /** A Shrieker's tongue ringing, heard well beyond the fight, and a leech bursting as the ring ends. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SHRIEKER_RING = fixed("entity.shrieker.ring", 32.0F);
    public static final DeferredHolder<SoundEvent, SoundEvent> SHRIEKER_LEECH_BURST = variable("entity.shrieker_leech.burst");
    /** Grand Fisher's low laugh. It hides its reiatsu, so its cries carry no further than a mob's. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GRAND_FISHER_AMBIENT = variable("entity.grand_fisher.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRAND_FISHER_HURT = variable("entity.grand_fisher.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRAND_FISHER_DEATH = variable("entity.grand_fisher.death");
    /** Its lure's sobbing, and her cry as she is hurt or cut off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GRAND_FISHER_LURE_SOB =
            variable("entity.grand_fisher_lure.sob");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRAND_FISHER_LURE_CRY =
            variable("entity.grand_fisher_lure.cry");
    /** A Vasto Lorde's rush along the ground. */
    public static final DeferredHolder<SoundEvent, SoundEvent> VASTO_LORDE_DASH = variable("entity.vasto_lorde.dash");
    /** Runuganga rising out of the sand, and slumping back into it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RUNUGANGA_RISE = variable("entity.runuganga.rise");
    public static final DeferredHolder<SoundEvent, SoundEvent> RUNUGANGA_SLUMP = variable("entity.runuganga.slump");
    /** Water soaking Runuganga's sand. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RUNUGANGA_SOAK = variable("entity.runuganga.soak");
    /** The sand about Runuganga sinking into his pit. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RUNUGANGA_PIT = variable("entity.runuganga.pit");
    /** Grimmjow's forearm blades loosed as darts. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GRIMMJOW_GARRA = variable("entity.grimmjow.garra");
    /** The claws of Grimmjow's Desgarrón gathering at his raised fingertips. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GRIMMJOW_DESGARRON = variable("entity.grimmjow.desgarron");
    /** The water welling up about Nejibana, raised in Aaroniero's hands. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AARONIERO_NEJIBANA = variable("entity.aaroniero.nejibana");
    /** Aaroniero's tentacles rising to lash. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AARONIERO_LASH = variable("entity.aaroniero.lash");
    /** Zommari stepping into five places at once. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMMARI_GEMELOS = variable("entity.zommari.gemelos");
    /** One of Zommari's great eyes opening on a soul, and its leg taken. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMMARI_AMOR_OPENS = variable("entity.zommari.amor_opens"),
            ZOMMARI_AMOR_TAKES = variable("entity.zommari.amor_takes");
    /** The ribs of Zommari's bulb closing over him, and falling open. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZOMMARI_EMBRION_SHUTS =
            variable("entity.zommari.embrion_shuts"), ZOMMARI_EMBRION_OPENS = variable("entity.zommari.embrion_opens");
    /** Nnoitra's Santa Teresa raised for his great sweep. */
    public static final DeferredHolder<SoundEvent, SoundEvent> NNOITRA_SWEEP = variable("entity.nnoitra.sweep");
    /** Every arm of his raised for his scythes; one going to light; and the two he hid out. */
    public static final DeferredHolder<SoundEvent, SoundEvent> NNOITRA_SCYTHES = variable("entity.nnoitra.scythes"),
            NNOITRA_ARM = variable("entity.nnoitra.arm"), NNOITRA_LAUGH = variable("entity.nnoitra.laugh");
    /** The chain of Nnoitra's Santa Teresa, let out as he draws it back and as he throws it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> NNOITRA_CHAIN = variable("entity.nnoitra.chain");
    /** A blow ringing on Tesla's ring shield, or on Nnoitra's blade out on its chain; and that shield cracking. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TESLA_SHIELD = variable("entity.tesla.shield"),
            TESLA_SHIELD_CRACKS = variable("entity.tesla.shield_cracks");
    /** Tesla, released, telling his charge. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TESLA_CHARGE = variable("entity.tesla.charge");
    /** Ulquiorra's bare hand turning a blow aside, fainter and higher for a light one. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ULQUIORRA_HAND = variable("entity.ulquiorra.hand");
    /** Ulquiorra's Cero Oscuras as it begins to gather, low under the Cero's own charge. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ULQUIORRA_OSCURAS =
            variable("entity.ulquiorra.cero_oscuras");
    /** Ulquiorra's wings beating as he rises for his dive. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ULQUIORRA_WINGS = variable("entity.ulquiorra.wings");
    /** Ulquiorra's tail drawn back, before it goes round him. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ULQUIORRA_TAIL = variable("entity.ulquiorra.tail");
    /** Ulquiorra's spear of light gathering, a note higher each time; and let go, its foe too near. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ULQUIORRA_LANZA = variable("entity.ulquiorra.lanza"),
            ULQUIORRA_LANZA_LET_GO = variable("entity.ulquiorra.lanza_let_go");
    /** Ulquiorra beginning to mend; and the first of him going to dust, once he is beaten. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ULQUIORRA_MEND = variable("entity.ulquiorra.mend"),
            ULQUIORRA_DUST = variable("entity.ulquiorra.dust");
    /** Yammy's fist going up; his grunt at a blow that counts, higher for each; and his shout as he gets up angry. */
    public static final DeferredHolder<SoundEvent, SoundEvent> YAMMY_FIST = variable("entity.yammy.fist"),
            YAMMY_GRUNT = variable("entity.yammy.grunt"), YAMMY_SHOUT = variable("entity.yammy.shout");
    /** Yammy grunting as he rears up to stamp. */
    public static final DeferredHolder<SoundEvent, SoundEvent> YAMMY_STAMP = variable("entity.yammy.stamp");
    /** Yammy snoring as he sleeps; and a small bark where he has fallen, of nobody seen. */
    public static final DeferredHolder<SoundEvent, SoundEvent> YAMMY_SNORE = variable("entity.yammy.snore"),
            YAMMY_BARK = variable("entity.yammy.bark");
    /** Yammy's Gonzui: one long breath in, and deeper as it draws. */
    public static final DeferredHolder<SoundEvent, SoundEvent> YAMMY_GONZUI = variable("entity.yammy.gonzui");
    /** The hollow of Harribel's blade filled with light, and that light drawn back to be loosed. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HARRIBEL_HOLLOW = variable("entity.harribel.hollow"),
            HARRIBEL_OLA_AZUL = variable("entity.harribel.ola_azul");
    /** Water gathering at her great blade's point; and a pool of hers coming to the boil. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HARRIBEL_LA_GOTA = variable("entity.harribel.la_gota"),
            HARRIBEL_HIRVIENDO = variable("entity.harribel.hirviendo");
    /** Cascada's water roaring as it climbs, louder and higher; and falling. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HARRIBEL_CASCADA = variable("entity.harribel.cascada"),
            HARRIBEL_CASCADA_FALLS = variable("entity.harribel.cascada_falls");
    /** A bell, as Baraggan turns his back, is up from his throne, or falls. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BARAGGAN_BELL = variable("entity.baraggan.bell");
    /** The air as Baraggan's ring opens, and lower as it shuts. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BARAGGAN_RING = variable("entity.baraggan.ring");
    /** Baraggan's breath, slow as he holds his hand out, and caught short as he chokes; and Starrk's yawn. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BARAGGAN_BREATH = variable("entity.baraggan.breath");
    /** A rattle, higher each time, as Baraggan draws his Respira. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BARAGGAN_RATTLE = variable("entity.baraggan.rattle");
    /** Lilynette as she ducks before Starrk's Cero, or calls it or his Cero Metralleta out of his pistols; and lower, her
     * laugh. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LILYNETTE_DUCK = variable("entity.lilynette.duck");
    /** The row of Starrk's Cero Metralleta clicking alight, higher as it goes; and a beat of the roll of its lines. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STARRK_LIGHT = variable("entity.starrk.light"),
            STARRK_METRALLETA = variable("entity.starrk.metralleta");
    /** A blow on Starrk while his hands are empty; and his pistols up out of his belts, 1 second before he is ready again. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STARRK_OPEN = variable("entity.starrk.open"),
            STARRK_DRAW = variable("entity.starrk.draw");
    /** The wind gathers at Dordoni's feet as he is about to strike. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DORDONI_WHIRL = variable("entity.dordoni.whirl");
    /** He, or a bird of his wind, strikes. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DORDONI_PECK = variable("entity.dordoni.peck");
    /** Golondrina begins to hum, before each blow. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CIRUCCI_HUM = variable("entity.cirucci.hum");
    /** Her disc or her blades fly. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CIRUCCI_CUT = variable("entity.cirucci.cut");
    /** Dragra gathers, before each blow. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GANTENBAINNE_GATHER = variable("entity.gantenbainne.gather");
    /** His fist strikes, or his plates close or open. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GANTENBAINNE_FIST = variable("entity.gantenbainne.fist");
    /** Both dragons fire. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GANTENBAINNE_ROAR = variable("entity.gantenbainne.roar");
    /** His tentacles writhe, before each blow. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LUPPI_WRITHE = variable("entity.luppi.writhe");
    /** A tentacle strikes. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LUPPI_LASH = variable("entity.luppi.lash");
    /** The cage closes, or squeezes. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LUPPI_CRUSH = variable("entity.luppi.crush");
    /** Nel, Pesche or Dondochakka laughs. */
    public static final DeferredHolder<SoundEvent, SoundEvent> NEL_LAUGHS = variable("entity.nel.laughs");
    /** And cries. */
    public static final DeferredHolder<SoundEvent, SoundEvent> NEL_CRIES = variable("entity.nel.cries");
    /** Bawabawa comes out, or goes back in. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BAWABAWA_CALLS = variable("entity.bawabawa.calls");
    /** A player whistles for the beast it rides. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RIDE_WHISTLE = variable("player.ride_whistle");
    /** A great boar of the Rukongai: at ease, and glad or hurt. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BOAR_GRUNTS = variable("entity.ride_boar.grunts");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOAR_SQUEALS = variable("entity.ride_boar.squeals");
    /** A dune eel, and a sky ray: the same. */
    public static final DeferredHolder<SoundEvent, SoundEvent> EEL_CALLS = variable("entity.ride_eel.calls");
    public static final DeferredHolder<SoundEvent, SoundEvent> EEL_GIGGLES = variable("entity.ride_eel.giggles");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAY_SINGS = variable("entity.ride_ray.sings");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAY_CHIRPS = variable("entity.ride_ray.chirps");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAY_FLAPS = variable("entity.ride_ray.flaps");
    /** Szayelaporro's Sealing Engine humming, and higher as it undoes a release. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAL_ENGINE_HUM = variable("entity.seal_engine.hum");
    /** The Sealing Engine broken. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAL_ENGINE_BREAK = variable("entity.seal_engine.break");
    /** A gem breaking on a doll of Szayelaporro's Teatro de Títere, and the doll taken from him. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TITERE_DOLL_GEM = variable("entity.titere_doll.gem");
    public static final DeferredHolder<SoundEvent, SoundEvent> TITERE_DOLL_FREED = variable("entity.titere_doll.freed");
    /** Reiatsu gathering at a Menos's mouth for a Cero. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CERO_CHARGE = fixed("entity.cero.charge", 48.0F);
    /** A Cero let go. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CERO_FIRE = fixed("entity.cero.fire", 96.0F);
    /** The low thud of an Arrancar's Sonído, at both ends of the step. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SONIDO = variable("player.sonido");
    /** A blow ringing off an Arrancar's Hierro. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIERRO = variable("player.hierro");
    /** An Arrancar's Pesquisa going out. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PESQUISA = variable("player.pesquisa");
    /** A soul feeling for those about it, played only to it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SENSE = variable("player.sense");
    /** The crack of a Bala fired. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BALA = variable("player.bala");
    /** An Arrancar cutting itself on its blade or claws for the blood of a Gran Rey Cero. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GRAN_REY_CERO_CUT = variable("player.gran_rey_cero.cut");
    /** A Gran Rey Cero let go, heard over the Cero's own roar and further. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GRAN_REY_CERO_FIRE =
            fixed("entity.gran_rey_cero.fire", 128.0F);
    /** The pillar of Negación coming down. */
    public static final DeferredHolder<SoundEvent, SoundEvent> NEGACION_DESCEND = fixed("entity.negacion.descend", 64.0F);
    /** The pillar of Negación carrying what it holds away. */
    public static final DeferredHolder<SoundEvent, SoundEvent> NEGACION_DEPART = fixed("entity.negacion.depart", 64.0F);
    /** A Caja Negación closing round what it holds. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CAJA_NEGACION_CLOSE =
            fixed("entity.caja_negacion.close", 32.0F);

    private ModSounds() {
    }

    /** A sound heard out to {@code range} blocks whatever its volume. */
    private static DeferredHolder<SoundEvent, SoundEvent> fixed(String name, float range) {
        return SOUNDS.register(name, () -> SoundEvent.createFixedRangeEvent(BleachMod.id(name), range));
    }

    /** A sound whose range grows with its volume, 16 blocks at full volume. */
    /** A soldier of the Wandenreich struck, and felled; the shadow its own come and go by; and a pillar of its blue flame. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SOLDAT_HURT = variable("entity.soldat.hurt"),
            SOLDAT_DEATH = variable("entity.soldat.death"), WANDENREICH_SHADOW = variable("entity.wandenreich.shadow"),
            BLUE_PILLAR = variable("entity.blue_pillar.rise");

    /**
     * One of the Sternritter: struck, felled, an art told, its Vollständig; then Bazz-B's fire off a finger, and its bursts; Bambietta's
     * reishi thrown, and what it met going off; Äs Nödt's thorns and his eyes, and a heart that stops. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STERNRITTER_HURT = variable("entity.sternritter.hurt"),
            STERNRITTER_DEATH = variable("entity.sternritter.death"), STERNRITTER_WINDS = variable("entity.sternritter.winds"),
            STERNRITTER_RELEASE = variable("entity.sternritter.release"), BURNER_FINGER = variable("entity.bazz_b.finger"),
            BURNER_BLAST = variable("entity.bazz_b.blast"), EXPLODE_THROW = variable("entity.bambietta.throw"),
            EXPLODE = variable("entity.bambietta.explode"), FEAR_THORNS = variable("entity.as_nodt.thorns"),
            FEAR_EYES = variable("entity.as_nodt.eyes"), FEAR_STOPS = variable("entity.as_nodt.stops"),
            /** A medallion reaching for a Bankai, taking it, and a Bankai back where it belongs. */
            MEDALLION_REACHES = variable("medallion.reaches"), MEDALLION_TAKES = variable("medallion.takes"),
            MEDALLION_BACK = variable("medallion.back"), STOLEN_BANKAI = variable("medallion.stolen_bankai"),
            /** Mask De Masculine: a leap, a blow, his star, and up again; and James's cheer. */
            SUPERSTAR_LEAPS = variable("entity.mask_de_masculine.leaps"), SUPERSTAR_LANDS = variable("entity.mask_de_masculine.lands"),
            SUPERSTAR_SHINES = variable("entity.mask_de_masculine.shines"), SUPERSTAR_RISES = variable("entity.mask_de_masculine.rises"),
            JAMES_CHEERS = variable("entity.james.cheers"),
            /** Candice: a javelin thrown, lightning that runs along the ground, her ride on it, and her six wings. */
            THUNDERBOLT_THROW = variable("entity.candice.throw"), THUNDERBOLT_ARC = variable("entity.candice.arc"),
            THUNDERBOLT_RIDE = variable("entity.candice.ride"), THUNDERBOLT_STRIKES = variable("entity.candice.strikes"),
            /** Askin: his Gift thrown and set free, its ring, its great ball come and broken, and a blow he is used to. */
            GIFT_THROW = variable("entity.askin.throw"), GIFT_BURST = variable("entity.askin.burst"),
            GIFT_RING = variable("entity.askin.ring"), GIFT_DELUXE = variable("entity.askin.deluxe"),
            GIFT_BREAKS = variable("entity.askin.breaks"), GIFT_IMMUNE = variable("entity.askin.immune"),
            /** What Gremmy imagines: cookies, guns, outer space, stone, a meteor, which strikes or is cut, and himself. */
            VISIONARY_COOKIES = variable("entity.gremmy.cookies"), VISIONARY_GUN = variable("entity.gremmy.gun"),
            VISIONARY_SPACE = variable("entity.gremmy.space"), VISIONARY_STONE = variable("entity.gremmy.stone"),
            VISIONARY_METEOR = variable("entity.gremmy.meteor"), VISIONARY_IMPACT = variable("entity.gremmy.impact"),
            VISIONARY_CUT = variable("entity.gremmy.cut"), VISIONARY_TWICE = variable("entity.gremmy.twice"),
            /** Lille: his line fixed, a shot, his Trompete, his eye opening, what passes through him, and his light thrown back. */
            X_AXIS_LOCKS = variable("entity.lille_barro.locks"), X_AXIS_SHOT = variable("entity.lille_barro.shot"),
            X_AXIS_TROMPETE = variable("entity.lille_barro.trompete"), X_AXIS_EYE = variable("entity.lille_barro.eye"),
            X_AXIS_PASSES = variable("entity.lille_barro.passes"), X_AXIS_THROWN_BACK = variable("entity.lille_barro.thrown_back"),
            /** Pernida: its nerves along the ground, one that seizes, jerks, crushes and is cut, a hand of stone, its arrows, its slam. */
            COMPULSORY_RUNS = variable("entity.pernida.runs"), COMPULSORY_SEIZES = variable("entity.pernida.seizes"),
            COMPULSORY_TWITCHES = variable("entity.pernida.twitches"), COMPULSORY_CRUSHES = variable("entity.pernida.crushes"),
            COMPULSORY_SNAPS = variable("entity.pernida.snaps"), COMPULSORY_STONE = variable("entity.pernida.stone"),
            COMPULSORY_LOOSES = variable("entity.pernida.looses"), COMPULSORY_SLAMS = variable("entity.pernida.slams"),
            /** Gerard: his sword, his rush, his foot and his hand, his arrow, Hoffnung's cut and what it throws back, his shield; and he gets up. */
            MIRACLE_CLEAVES = variable("entity.gerard.cleaves"), MIRACLE_RUSHES = variable("entity.gerard.rushes"),
            MIRACLE_STAMPS = variable("entity.gerard.stamps"), MIRACLE_SHOOTS = variable("entity.gerard.shoots"),
            MIRACLE_CUTS = variable("entity.gerard.cuts"), MIRACLE_THROWS_BACK = variable("entity.gerard.throws_back"),
            MIRACLE_SHIELDS = variable("entity.gerard.shields"), MIRACLE_RISES = variable("entity.gerard.rises"),
            /** Haschwalth: his cut, the one in passing, what befalls the lucky; his shield, and the scales as they come out and come to rest. */
            BALANCE_CUTS = variable("entity.haschwalth.cuts"), BALANCE_PASSES = variable("entity.haschwalth.passes"),
            BALANCE_BEFALLS = variable("entity.haschwalth.befalls"), BALANCE_SHIELDS = variable("entity.haschwalth.shields"),
            BALANCE_WEIGHS = variable("entity.haschwalth.weighs"), BALANCE_WEIGHS_OUT = variable("entity.haschwalth.weighs_out"),
            /** Yhwach: he wakes, sees a blow before it comes, darkens the floor; his arts; what he breaks, drowns and rewrites; and the silver in him. */
            ALMIGHTY_WAKES = variable("entity.yhwach.wakes"), ALMIGHTY_FORESEES = variable("entity.yhwach.foresees"),
            ALMIGHTY_DARKENS = variable("entity.yhwach.darkens"), ALMIGHTY_CUTS = variable("entity.yhwach.cuts"),
            ALMIGHTY_SHOOTS = variable("entity.yhwach.shoots"), ALMIGHTY_RAISES = variable("entity.yhwach.raises"),
            ALMIGHTY_BURNS = variable("entity.yhwach.burns"), ALMIGHTY_BLEEDS = variable("entity.yhwach.bleeds"),
            ALMIGHTY_TAKES = variable("entity.yhwach.takes"), ALMIGHTY_BREAKS = variable("entity.yhwach.breaks"),
            ALMIGHTY_DROWNS = variable("entity.yhwach.drowns"), ALMIGHTY_REWRITES = variable("entity.yhwach.rewrites"),
            STILL_SILVER_PIERCES = variable("entity.still_silver.pierces");

    /** A sinner of Hell: its moan, its cry, its fall; its art told by the rattle of its chains; the chain; the fists. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TOGABITO_AMBIENT = variable("entity.togabito.ambient"),
            TOGABITO_HURT = variable("entity.togabito.hurt"), TOGABITO_DEATH = variable("entity.togabito.death"),
            TOGABITO_WINDS = variable("entity.togabito.winds"), TOGABITO_LASH = variable("entity.togabito.lash"),
            TOGABITO_SLAM = variable("entity.togabito.slam");
    /** A Chain of Hell thrown, and its hook biting into ground or a foe. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAIN_OF_HELL_THROW = variable("item.chain_of_hell.throw"),
            CHAIN_OF_HELL_BITES = variable("item.chain_of_hell.bites");
    /** A warden of Hell: its growl, hurt and fall; its tread; its coming up or going down; its arts told; foot; jaws. */
    public static final DeferredHolder<SoundEvent, SoundEvent> KUSHANADA_AMBIENT = variable("entity.kushanada.ambient"),
            KUSHANADA_HURT = variable("entity.kushanada.hurt"), KUSHANADA_DEATH = variable("entity.kushanada.death"),
            KUSHANADA_STEP = variable("entity.kushanada.step"), KUSHANADA_RISE = variable("entity.kushanada.rise"),
            KUSHANADA_WINDS = variable("entity.kushanada.winds"), KUSHANADA_STOMP = variable("entity.kushanada.stomp"),
            KUSHANADA_BITE = variable("entity.kushanada.bite");

    /** The festival: a rocket on its way up, one bursting, its last stars; a drum's skin and its rim; and the band, which plays eight seconds at a time. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREWORK_RISE = variable("festival.rise"), FIREWORK_BOOM = variable("festival.boom"),
            FIREWORK_CRACKLE = variable("festival.crackle"), FESTIVAL_DON = variable("festival.don"), FESTIVAL_KA = variable("festival.ka"),
            FESTIVAL_MUSIC = variable("festival.music");
    /** A snow day: a hand goes into the snow, and a snowball hits somebody. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SNOW_SCOOP = variable("snow.scoop"), SNOW_SPLAT = variable("snow.splat"), SNOW_GLIDE = variable("snow.glide");
    /** A clack on each beat until the music to a dance sets in. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DANCE_COUNT = variable("dance.count");
    /** A camera: it clicks, and it counts down to that. */
    public static final DeferredHolder<SoundEvent, SoundEvent> OWL_HOOT = variable("story.owl_hoot"), OWL_SNORE = variable("story.owl_snore");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAMERA_CLICK = variable("camera.click"), CAMERA_COUNT = variable("camera.count");
    /** What is danced to: each bar of each tune, to be played one after the other. */
    public static final Map<Tune, List<DeferredHolder<SoundEvent, SoundEvent>>> DANCE_MUSIC = Arrays.stream(Tune.values())
            .collect(Collectors.toUnmodifiableMap(tune -> tune, tune -> IntStream.range(0, Tune.BARS).mapToObj(bar -> variable(tune.key(bar))).toList()));

    private static DeferredHolder<SoundEvent, SoundEvent> variable(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(BleachMod.id(name)));
    }
}
