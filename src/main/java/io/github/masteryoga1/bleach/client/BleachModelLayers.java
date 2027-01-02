package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Captain;
import io.github.masteryoga1.bleach.entity.RoyalGuard;
import io.github.masteryoga1.bleach.entity.VisoredMember;
import io.github.masteryoga1.bleach.entity.XcutionMember;
import io.github.masteryoga1.bleach.pet.PetKind;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The mod's own entity model layers. The Spider Hollow and the Hexapodus borrow the vanilla spider's
 * layer and the Plus the villager's, so only the Hollows with models of their own are here, with
 * what the Quincy arts put on a player: the Sanrei Glove, Vollständig's wings and halo, and the
 * shell Blut Vene's veins are drawn on over armour; a Hollow player's mask; a Bankai's coat;
 * Complete Fullbring's armour; a lieutenant's badge; and a captain's haori.
 */
public final class BleachModelLayers {
    public static final ModelLayerLocation HOUND_HOLLOW = layer("hound_hollow");
    public static final ModelLayerLocation SERPENT_HOLLOW = layer("serpent_hollow");
    public static final ModelLayerLocation BAT_HOLLOW = layer("bat_hollow");
    public static final ModelLayerLocation OWN_HOLLOW_MASK = layer("own_hollow_mask"), OWN_HOLLOW_BONES = layer("own_hollow_bones"),
            OWN_HOLLOW_BEHIND = layer("own_hollow_behind");
    public static final ModelLayerLocation HOLLOW_PARTS = layer("hollow_parts"), HOLLOW_CROWN = layer("hollow_crown");
    public static final ModelLayerLocation BRUTE_HOLLOW = layer("brute_hollow");
    public static final ModelLayerLocation SCORPION_HOLLOW = layer("scorpion_hollow");
    public static final ModelLayerLocation SAND_LIZARD = layer("sand_lizard");
    public static final ModelLayerLocation FISHBONE_D = layer("fishbone_d");
    public static final ModelLayerLocation GILLIAN = layer("gillian");
    public static final ModelLayerLocation ADJUCHAS = layer("adjuchas");
    public static final ModelLayerLocation SHRIEKER = layer("shrieker");
    public static final ModelLayerLocation HELL_GATE = layer("hell_gate");
    public static final ModelLayerLocation TENCHUREN = layer("tenchuren");
    public static final ModelLayerLocation SOUL_KING = layer("soul_king");
    public static final ModelLayerLocation SHRIEKER_LEECH = layer("shrieker_leech");
    public static final ModelLayerLocation TOGABITO = layer("togabito");
    public static final ModelLayerLocation KUSHANADA = layer("kushanada");
    public static final ModelLayerLocation HELL_HOOK = layer("hell_hook");
    public static final ModelLayerLocation HELL_BUTTERFLY = layer("hell_butterfly");
    public static final ModelLayerLocation KOI = layer("koi");
    /** Of the story adventure: little Mugi, its cloud, and a bad dream. */
    public static final ModelLayerLocation MUGI = layer("mugi"), MUGI_CLOUD = layer("mugi_cloud"), BAD_DREAM = layer("bad_dream"), NEMURAZU = layer("nemurazu");
    /** And what stands and lies about there. */
    public static final ModelLayerLocation STORY_YARN = layer("story_yarn"), STORY_LAMP = layer("story_lamp"), STORY_WHEEL = layer("story_wheel"), STORY_DOOR = layer("story_door"), STORY_PILLOW = layer("story_pillow"), STORY_FEATHER = layer("story_feather");
    /** The little spirits, by kind (see {@link SpiritPetModel}). */
    public static final Map<PetKind, ModelLayerLocation> SPIRIT_PETS = Stream.of(PetKind.values())
            .collect(Collectors.toUnmodifiableMap(Function.identity(), kind -> layer("spirit_pet_" + kind.getSerializedName())));
    public static final ModelLayerLocation KONJIKI = layer("konjiki");
    public static final ModelLayerLocation MYOO = layer("myoo");
    public static final ModelLayerLocation GRAND_FISHER = layer("grand_fisher");
    /** A Vasto Lorde: a person's shape with the bone of its look (see {@link VastoLordeModel}). */
    public static final ModelLayerLocation VASTO_LORDE = layer("vasto_lorde");
    /** Runuganga: a giant of sand drawn at four times a mob's size (see {@link RunugangaModel}). */
    public static final ModelLayerLocation RUNUGANGA = layer("runuganga");
    /** Grimmjow's own look over an NPC's, his jaw of bone (see {@link GrimmjowModel}). */
    public static final ModelLayerLocation GRIMMJOW = layer("grimmjow");
    /** Aaroniero's, his mask and his collar (see {@link AaronieroModel}). */
    public static final ModelLayerLocation AARONIERO = layer("aaroniero");
    /** Szayelaporro's, his hair, frame, collar and coat's tails, and his release's parts (see {@link SzayelaporroModel}). */
    public static final ModelLayerLocation SZAYELAPORRO = layer("szayelaporro");
    /** His two servants', small and round (see {@link EspadaServantRenderer}). */
    public static final ModelLayerLocation ESPADA_SERVANT = layer("espada_servant");
    /** Zommari's, his mask's points, marks, beads, collar and sleeves, and his release's parts (see {@link ZommariModel}). */
    public static final ModelLayerLocation ZOMMARI = layer("zommari");
    /** Nnoitra's, his face, patch, hair, hood, hakama and toes, and his release's parts (see {@link NnoitraModel}). */
    public static final ModelLayerLocation NNOITRA = layer("nnoitra");
    /** Tesla's, his hair, his band, his coat's tails and his sword (see {@link TeslaRenderer}). */
    public static final ModelLayerLocation TESLA = layer("tesla");
    /** His once released, the brute (see {@link TeslaRenderer}). */
    public static final ModelLayerLocation VERRUGA = layer("verruga");
    /** Ulquiorra's, his face, hair, helmet, collar, tails, hakama and his releases' parts (see {@link UlquiorraModel}). */
    public static final ModelLayerLocation ULQUIORRA = layer("ulquiorra");
    /** Yammy's, his face, his jaw of teeth, his skull's ridges, his hair and his blade (see {@link YammyModel}). */
    public static final ModelLayerLocation YAMMY = layer("yammy");
    /** Harribel's, her hair and braids, her collar and jaw's bone, and her release's armour (see {@link HarribelModel}). */
    public static final ModelLayerLocation HARRIBEL = layer("harribel");
    /** Apacci's (see {@link ApacciModel}). */
    public static final ModelLayerLocation APACCI = layer("apacci");
    /** Ayon's (see {@link AyonModel}). */
    public static final ModelLayerLocation AYON = layer("ayon");
    /** Mila Rose's (see {@link MilaRoseModel}). */
    public static final ModelLayerLocation MILA_ROSE = layer("mila_rose");
    /** Sung-Sun's (see {@link SungSunModel}). */
    public static final ModelLayerLocation SUNG_SUN = layer("sung_sun");
    /** Charlotte's (see {@link CharlotteModel}). */
    public static final ModelLayerLocation CHARLOTTE = layer("charlotte");
    /** Abirama's (see {@link AbiramaModel}). */
    public static final ModelLayerLocation ABIRAMA = layer("abirama");
    /** Findorr's (see {@link FindorrModel}). */
    public static final ModelLayerLocation FINDORR = layer("findorr");
    /** Choe's (see {@link PowwModel}). */
    public static final ModelLayerLocation POWW = layer("poww");
    /** Ggio's (see {@link GgioModel}). */
    public static final ModelLayerLocation GGIO = layer("ggio");
    /** Nirgge's (see {@link NirggeModel}). */
    public static final ModelLayerLocation NIRGGE = layer("nirgge");
    /** Di's (see {@link DiRoyModel}). */
    public static final ModelLayerLocation DI_ROY = layer("di_roy");
    /** Nakeem's (see {@link NakeemModel}). */
    public static final ModelLayerLocation NAKEEM = layer("nakeem");
    /** Edrad's (see {@link EdradModel}). */
    public static final ModelLayerLocation EDRAD = layer("edrad");
    /** Yylfordt's (see {@link YylfordtModel}). */
    public static final ModelLayerLocation YYLFORDT = layer("yylfordt");
    /** Shawlong's (see {@link ShawlongModel}). */
    public static final ModelLayerLocation SHAWLONG = layer("shawlong");
    /** Loly's (see {@link LolyModel}). */
    public static final ModelLayerLocation LOLY = layer("loly");
    /** Menoly's (see {@link MenolyModel}). */
    public static final ModelLayerLocation MENOLY = layer("menoly");
    /** Wonderweiss's (see {@link WonderweissModel}). */
    public static final ModelLayerLocation WONDERWEISS = layer("wonderweiss");
    /** Rudbornn's (see {@link RudbornnModel}). */
    public static final ModelLayerLocation RUDBORNN = layer("rudbornn");
    /** Baraggan's, his crown, face, hair and fur, his coat's skirts and his release's robe (see {@link BaragganModel}). */
    public static final ModelLayerLocation BARAGGAN = layer("baraggan");
    /** Starrk's, his hair, his collar and the jaw of bone round his throat (see {@link StarrkModel}). */
    public static final ModelLayerLocation STARRK = layer("starrk");
    /** Dordoni's (see {@link DordoniModel}). */
    public static final ModelLayerLocation DORDONI = layer("dordoni");
    /** Cirucci's (see {@link CirucciModel}). */
    public static final ModelLayerLocation CIRUCCI = layer("cirucci");
    /** Gantenbainne's (see {@link GantenbainneModel}). */
    public static final ModelLayerLocation GANTENBAINNE = layer("gantenbainne");
    /** Luppi's (see {@link LuppiModel}). */
    public static final ModelLayerLocation LUPPI = layer("luppi");
    /** Bawabawa's head, a length of his body and his tail (see {@link BawabawaModel}). */
    public static final ModelLayerLocation BAWABAWA = layer("bawabawa");
    /** The beasts to ride. */
    public static final ModelLayerLocation BOAR = layer("ride_boar"), EEL = layer("ride_eel"), RAY = layer("ride_ray");
    /** Nelliel's (see {@link NellielModel}). */
    public static final ModelLayerLocation NELLIEL = layer("nelliel");
    public static final ModelLayerLocation ORIHIME = layer("orihime");
    public static final ModelLayerLocation ROKA = layer("roka");
    /** Tessai of the Urahara Shop (see {@link TessaiModel}). */
    public static final ModelLayerLocation TESSAI = layer("tessai");
    public static final ModelLayerLocation TOWN = layer("town");
    /** Nel's, Pesche's and Dondochakka's (see {@link NelFriendModel}). */
    public static final ModelLayerLocation NEL = layer("nel"), PESCHE = layer("pesche"), DONDOCHAKKA = layer("dondochakka");
    /** Lilynette's, her hair and her mask's cap (see {@link LilynetteRenderer}). */
    public static final ModelLayerLocation LILYNETTE = layer("lilynette");
    public static final ModelLayerLocation SANREI_GLOVE = layer("sanrei_glove");
    public static final ModelLayerLocation VOLLSTANDIG = layer("vollstandig");
    /** An Arrancar's second release: wings, horns and a tail. */
    public static final ModelLayerLocation SEGUNDA = layer("segunda");
    public static final ModelLayerLocation FULL_HOLLOW = layer("full_hollow");
    public static final ModelLayerLocation FULL_HOLLOW_MANE = layer("full_hollow_mane");
    public static final ModelLayerLocation BAZZ_B = layer("bazz_b");
    public static final ModelLayerLocation BAMBIETTA = layer("bambietta");
    public static final ModelLayerLocation AS_NODT = layer("as_nodt");
    public static final ModelLayerLocation MASK_DE_MASCULINE = layer("mask_de_masculine");
    public static final ModelLayerLocation CANDICE = layer("candice");
    public static final ModelLayerLocation ASKIN = layer("askin");
    public static final ModelLayerLocation GREMMY = layer("gremmy");
    public static final ModelLayerLocation LILLE_BARRO = layer("lille_barro");
    public static final ModelLayerLocation PERNIDA = layer("pernida");
    public static final ModelLayerLocation GERARD = layer("gerard");
    public static final ModelLayerLocation HASCHWALTH = layer("haschwalth");
    public static final ModelLayerLocation YHWACH = layer("yhwach");
    public static final ModelLayerLocation PERNIDA_HAND = layer("pernida_hand");
    public static final ModelLayerLocation NERVE_KNOT = layer("nerve_knot");
    /** Blut Vene's veins over armour: the outer armour layer, a little larger, on the skin's layout. */
    public static final ModelLayerLocation VEIN_SHELL = layer("vein_shell");
    private static final CubeDeformation VEIN_SHELL_SIZE = new CubeDeformation(1.25F);
    /** A Hollow player's bone mask, worn on the head (see {@link HollowMaskModel}). */
    public static final ModelLayerLocation HOLLOW_PLAYER_MASK = layer("hollow_player_mask");
    /** A Visored's Hollow mask, in each of its shapes (see {@link VisoredMaskModel}). */
    public static final ModelLayerLocation VISORED_MASK = layer("visored_mask");
    /** A Bankai's coat, over the garb and armour and under Blut Vene's shell (see {@link BankaiCoatModel}). */
    public static final ModelLayerLocation BANKAI_COAT = layer("bankai_coat");
    /** Hihiō Zabimaru's pelt, worn as the coat is (see {@link BankaiPeltModel}). */
    public static final ModelLayerLocation BANKAI_PELT = layer("bankai_pelt");
    public static final ModelLayerLocation BANKAI_BANDS = layer("bankai_bands");
    /** Complete Fullbring's armour of bone, under a Bankai's coat (see {@link CompleteFullbringModel}). */
    public static final ModelLayerLocation COMPLETE_FULLBRING = layer("complete_fullbring"), OWN_BOOTS = layer("own_boots");
    /** A lieutenant's badge, over the Shihakushō's left sleeve (see {@link GoteiLayer}). */
    public static final ModelLayerLocation LIEUTENANT_BADGE = layer("lieutenant_badge");
    /** A captain's haori, over the Shihakushō's top (see {@link HaoriModel}). */
    public static final ModelLayerLocation CAPTAIN_HAORI = layer("captain_haori");
    /** What a closet puts on with clothes (see {@link ExtrasLayer}). */
    public static final ModelLayerLocation CLOSET_EXTRAS = layer("closet_extras");
    /** Yamamoto's beard (see {@link BeardLayer}). */
    public static final ModelLayerLocation YAMAMOTO_BEARD = layer("yamamoto_beard");
    /** The five of the Royal Guard, by {@code RoyalGuard.Person} (see {@link RoyalGuardModel}). */
    public static final Map<RoyalGuard.Person, ModelLayerLocation> ROYAL_GUARD = Stream.of(RoyalGuard.Person.values())
            .collect(Collectors.toUnmodifiableMap(Function.identity(), person -> layer("royal_guard_" + person.key())));
    /** The eight Visored, by {@code VisoredMember.Person} (see {@link VisoredModel}). */
    public static final Map<VisoredMember.Person, ModelLayerLocation> VISORED = Stream.of(VisoredMember.Person.values())
            .collect(Collectors.toUnmodifiableMap(Function.identity(), person -> layer("visored_" + person.key())));
    /** The thirteen who lead the divisions, by {@code Captain.Person} (see {@link CaptainModel}). */
    public static final Map<Captain.Person, ModelLayerLocation> CAPTAINS = Stream.of(Captain.Person.values())
            .collect(Collectors.toUnmodifiableMap(Function.identity(), person -> layer("captain_" + person.key())));
    /** The seven of Xcution, by {@code XcutionMember.Person} (see {@link XcutionModel}). */
    public static final Map<XcutionMember.Person, ModelLayerLocation> XCUTION = Stream.of(XcutionMember.Person.values())
            .collect(Collectors.toUnmodifiableMap(Function.identity(), person -> layer("xcution_" + person.key())));
    /** Zabimaru drawn out, the baboon and its snake tail (see {@link ZabimaruSpiritModel}). */
    public static final ModelLayerLocation ZABIMARU_SPIRIT = layer("zabimaru_spirit");

    private BleachModelLayers() {
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(BleachMod.id(name), "main");
    }

    /** Tells the game how to build each layer's mesh. On the mod bus. */
    static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HOUND_HOLLOW, HoundHollowModel::createBodyLayer);
        event.registerLayerDefinition(SERPENT_HOLLOW, SerpentHollowModel::createBodyLayer);
        event.registerLayerDefinition(BAT_HOLLOW, BatHollowModel::createBodyLayer);
        event.registerLayerDefinition(HOLLOW_PARTS, HollowPartsLayer::createLayer);
        event.registerLayerDefinition(OWN_HOLLOW_MASK, OwnHollowModel::createMasks);
        event.registerLayerDefinition(OWN_HOLLOW_BONES, OwnHollowModel::createBones);
        event.registerLayerDefinition(OWN_HOLLOW_BEHIND, OwnHollowModel::createBehind);
        event.registerLayerDefinition(HOLLOW_CROWN, CrownLayer::createLayer);
        event.registerLayerDefinition(BRUTE_HOLLOW, BruteHollowModel::createBodyLayer);
        event.registerLayerDefinition(SCORPION_HOLLOW, ScorpionHollowModel::createBodyLayer);
        event.registerLayerDefinition(SAND_LIZARD, SandLizardModel::createBodyLayer);
        event.registerLayerDefinition(FISHBONE_D, FishboneDModel::createBodyLayer);
        event.registerLayerDefinition(GILLIAN, GillianModel::createBodyLayer);
        event.registerLayerDefinition(ADJUCHAS, AdjuchasModel::createBodyLayer);
        event.registerLayerDefinition(SHRIEKER, ShriekerModel::createBodyLayer);
        event.registerLayerDefinition(HELL_GATE, HellGateModel::createLayer);
        event.registerLayerDefinition(TENCHUREN, TenchurenModel::createLayer);
        event.registerLayerDefinition(SOUL_KING, SoulKingModel::createLayer);
        event.registerLayerDefinition(SHRIEKER_LEECH, ShriekerLeechModel::createLayer);
        event.registerLayerDefinition(TOGABITO, TogabitoModel::createLayer);
        event.registerLayerDefinition(KUSHANADA, KushanadaModel::createLayer);
        event.registerLayerDefinition(HELL_HOOK, HellHookRenderer::createLayer);
        event.registerLayerDefinition(HELL_BUTTERFLY, HellButterflyModel::createLayer);
        event.registerLayerDefinition(KOI, KoiModel::createLayer);
        event.registerLayerDefinition(MUGI, MugiModel::createLayer);
        event.registerLayerDefinition(MUGI_CLOUD, MugiModel::createCloud);
        event.registerLayerDefinition(BAD_DREAM, BadDreamModel::createLayer);
        event.registerLayerDefinition(NEMURAZU, NemurazuModel::createLayer);
        event.registerLayerDefinition(STORY_PILLOW, StoryThingModels::pillow);
        event.registerLayerDefinition(STORY_FEATHER, StoryThingModels::feather);
        event.registerLayerDefinition(STORY_YARN, StoryThingModels::yarn);
        event.registerLayerDefinition(STORY_LAMP, StoryThingModels::lamp);
        event.registerLayerDefinition(STORY_WHEEL, StoryThingModels::wheel);
        event.registerLayerDefinition(STORY_DOOR, StoryThingModels::door);
        SPIRIT_PETS.forEach((kind, layer) -> event.registerLayerDefinition(layer, () -> SpiritPetModel.createLayer(kind)));
        event.registerLayerDefinition(KONJIKI, KonjikiModel::createLayer);
        event.registerLayerDefinition(MYOO, MyooModel::createLayer);
        event.registerLayerDefinition(GRAND_FISHER, GrandFisherModel::createBodyLayer);
        event.registerLayerDefinition(VASTO_LORDE, VastoLordeModel::createBodyLayer);
        event.registerLayerDefinition(RUNUGANGA, RunugangaModel::createBodyLayer);
        event.registerLayerDefinition(GRIMMJOW, GrimmjowModel::createLayer);
        event.registerLayerDefinition(AARONIERO, AaronieroModel::createLayer);
        event.registerLayerDefinition(SZAYELAPORRO, SzayelaporroModel::createLayer);
        event.registerLayerDefinition(ESPADA_SERVANT, EspadaServantRenderer::createLayer);
        event.registerLayerDefinition(ZOMMARI, ZommariModel::createLayer);
        event.registerLayerDefinition(NNOITRA, NnoitraModel::createLayer);
        event.registerLayerDefinition(TESLA, TeslaRenderer::createLayer);
        event.registerLayerDefinition(VERRUGA, TeslaRenderer::createVerruga);
        event.registerLayerDefinition(ULQUIORRA, UlquiorraModel::createLayer);
        event.registerLayerDefinition(YAMMY, YammyModel::createLayer);
        event.registerLayerDefinition(HARRIBEL, HarribelModel::createLayer);
        event.registerLayerDefinition(APACCI, ApacciModel::createLayer);
        event.registerLayerDefinition(AYON, AyonModel::createLayer);
        event.registerLayerDefinition(MILA_ROSE, MilaRoseModel::createLayer);
        event.registerLayerDefinition(SUNG_SUN, SungSunModel::createLayer);
        event.registerLayerDefinition(CHARLOTTE, CharlotteModel::createLayer);
        event.registerLayerDefinition(ABIRAMA, AbiramaModel::createLayer);
        event.registerLayerDefinition(FINDORR, FindorrModel::createLayer);
        event.registerLayerDefinition(POWW, PowwModel::createLayer);
        event.registerLayerDefinition(GGIO, GgioModel::createLayer);
        event.registerLayerDefinition(NIRGGE, NirggeModel::createLayer);
        event.registerLayerDefinition(DI_ROY, DiRoyModel::createLayer);
        event.registerLayerDefinition(NAKEEM, NakeemModel::createLayer);
        event.registerLayerDefinition(EDRAD, EdradModel::createLayer);
        event.registerLayerDefinition(YYLFORDT, YylfordtModel::createLayer);
        event.registerLayerDefinition(SHAWLONG, ShawlongModel::createLayer);
        event.registerLayerDefinition(LOLY, LolyModel::createLayer);
        event.registerLayerDefinition(MENOLY, MenolyModel::createLayer);
        event.registerLayerDefinition(WONDERWEISS, WonderweissModel::createLayer);
        event.registerLayerDefinition(RUDBORNN, RudbornnModel::createLayer);
        event.registerLayerDefinition(BARAGGAN, BaragganModel::createLayer);
        event.registerLayerDefinition(STARRK, StarrkModel::createLayer);
        event.registerLayerDefinition(DORDONI, DordoniModel::createLayer);
        event.registerLayerDefinition(CIRUCCI, CirucciModel::createLayer);
        event.registerLayerDefinition(GANTENBAINNE, GantenbainneModel::createLayer);
        event.registerLayerDefinition(LUPPI, LuppiModel::createLayer);
        event.registerLayerDefinition(NELLIEL, NellielModel::createLayer);
        event.registerLayerDefinition(BAWABAWA, BawabawaModel::createLayer);
        event.registerLayerDefinition(BOAR, BoarModel::createLayer);
        event.registerLayerDefinition(EEL, EelModel::createLayer);
        event.registerLayerDefinition(RAY, RayModel::createLayer);
        event.registerLayerDefinition(ORIHIME, OrihimeModel::createLayer);
        event.registerLayerDefinition(ROKA, RokaModel::createLayer);
        event.registerLayerDefinition(TESSAI, TessaiModel::createLayer);
        event.registerLayerDefinition(TOWN, TownModel::createLayer);
        event.registerLayerDefinition(NEL, NelFriendModel::nel);
        event.registerLayerDefinition(PESCHE, NelFriendModel::pesche);
        event.registerLayerDefinition(DONDOCHAKKA, NelFriendModel::dondochakka);
        event.registerLayerDefinition(LILYNETTE, LilynetteRenderer::createLayer);
        event.registerLayerDefinition(SANREI_GLOVE, SanreiGloveModel::createLayer);
        event.registerLayerDefinition(VOLLSTANDIG, VollstandigModel::createLayer);
        event.registerLayerDefinition(SEGUNDA, SegundaModel::createLayer);
        event.registerLayerDefinition(FULL_HOLLOW, FullHollowModel::createLayer);
        event.registerLayerDefinition(FULL_HOLLOW_MANE, FullHollowModel::createMane);
        event.registerLayerDefinition(BAZZ_B, SternritterModel::bazzB);
        event.registerLayerDefinition(BAMBIETTA, SternritterModel::bambietta);
        event.registerLayerDefinition(AS_NODT, SternritterModel::asNodt);
        event.registerLayerDefinition(MASK_DE_MASCULINE, SternritterModel::maskDeMasculine);
        event.registerLayerDefinition(CANDICE, SternritterModel::candice);
        event.registerLayerDefinition(ASKIN, SternritterModel::askin);
        event.registerLayerDefinition(GREMMY, SternritterModel::gremmy);
        event.registerLayerDefinition(LILLE_BARRO, SternritterModel::lilleBarro);
        event.registerLayerDefinition(PERNIDA, SternritterModel::pernida);
        event.registerLayerDefinition(GERARD, SternritterModel::gerard);
        event.registerLayerDefinition(HASCHWALTH, SternritterModel::haschwalth);
        event.registerLayerDefinition(YHWACH, SternritterModel::yhwach);
        event.registerLayerDefinition(PERNIDA_HAND, PernidaHandModel::create);
        event.registerLayerDefinition(NERVE_KNOT, PernidaThrallRenderer::knot);
        ROYAL_GUARD.forEach((person, layer) -> event.registerLayerDefinition(layer, () -> RoyalGuardModel.layer(person)));
        CAPTAINS.forEach((person, layer) -> event.registerLayerDefinition(layer, () -> CaptainModel.layer(person)));
        VISORED.forEach((person, layer) -> event.registerLayerDefinition(layer, () -> VisoredModel.layer(person)));
        XCUTION.forEach((person, layer) -> event.registerLayerDefinition(layer, () -> XcutionModel.layer(person)));
        event.registerLayerDefinition(VEIN_SHELL,
                () -> LayerDefinition.create(HumanoidArmorModel.createBodyLayer(VEIN_SHELL_SIZE), 64, 64));
        event.registerLayerDefinition(HOLLOW_PLAYER_MASK, HollowMaskModel::createLayer);
        event.registerLayerDefinition(VISORED_MASK, VisoredMaskModel::createLayer);
        event.registerLayerDefinition(BANKAI_COAT, BankaiCoatModel::createLayer);
        event.registerLayerDefinition(BANKAI_PELT, BankaiPeltModel::createLayer);
        event.registerLayerDefinition(BANKAI_BANDS, BankaiBandModel::createLayer);
        event.registerLayerDefinition(COMPLETE_FULLBRING, CompleteFullbringModel::createLayer);
        event.registerLayerDefinition(OWN_BOOTS, OwnBootsLayer::createLayer);
        event.registerLayerDefinition(LIEUTENANT_BADGE, GoteiLayer::createBadge);
        event.registerLayerDefinition(CAPTAIN_HAORI, HaoriModel::createLayer);
        event.registerLayerDefinition(CLOSET_EXTRAS, ExtrasModel::createLayer);
        event.registerLayerDefinition(YAMAMOTO_BEARD, BeardLayer::createLayer);
        event.registerLayerDefinition(ZABIMARU_SPIRIT, ZabimaruSpiritModel::createLayer);
    }
}
