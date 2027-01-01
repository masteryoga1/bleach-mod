package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What a Bankai's form brings its wielder while it is held, on the server: the art its spirit's file names
 * ({@link ZanpakutoSpirit.BankaiAbility}). A soul holds its Bankai while its Bankai is released and its own blade is
 * in its main hand in Bankai; the two can disagree for up to the away time, so both are read. Tensa Zangetsu's art is
 * speed: its owner moves and swings faster, as transient modifiers on the player and never on the blade, and flash
 * steps further for less ({@link FlashStep#distanceFor}, {@link FlashStep#costFor}). Hihiō Zabimaru's is the serpent:
 * its owner reaches far further, except while the serpent draws back after a lash ({@code ShikaiEvents.lash}). Senbonzakura
 * Kageyoshi's gives the body nothing: it is in what the Technique key sends out ({@link Petals}). Daiguren Hyōrinmaru's
 * is the great cold: no fall harms its owner, and the rest is in the coats he lays ({@link RimeEffect#lay}). Hakka no
 * Togame's is the white-out its call begins ({@link Dances.WhiteOut}), and what the body bears here is its price.
 * Kamishini no Yari gives the body nothing: its blade runs out further and faster ({@link Shinso}). Nor does Konjiki
 * Ashisogi Jizō: it is a body of its own ({@link io.github.masteryoga1.bleach.entity.Konjiki}). Zanka no
 * Tachi's is in its edge and its heat ({@link Zanka}), Fushi no Kōjō's in its rope ({@link Noose}), Karamatsu Shinjū is a play
 * ({@link Karamatsu}), Ryūmon Hōzukimaru's is in its crest ({@link Ryumon}),
 * Kokujō Tengen Myō'ō is a giant at one's back ({@link Tengen}), Enma Kōrogi a dome over a place ({@link Enma}),
 * Sakashima Yokoshima Happō Fusagari a flower one stands in ({@link Fusagari}), Kinshara Butōdan a troupe that dances
 * ({@link Butodan}), and Tekken Tachikaze two fists whose blows explode ({@link Tekken}).
 * That of a sword of a player's own making is what the player chose ({@link OwnBankai}). Each
 * other art puts its own on in its branch of {@link #keep} and lists their ids for {@link #clear}. A soul has one spirit,
 * so one art at a time. How it looks is the client's, read from the held stack alone, since a client knows no spirits.
 */
public final class BankaiForms {
    /** The movement a Bankai of speed adds, as a share of the player's base speed, as Hohō's and the mask's are. */
    public static final ResourceLocation SPEED_ID = BleachMod.id("bankai_speed");
    /** The swings a second a Bankai of speed adds, as a share of the blade's own. */
    public static final ResourceLocation ATTACK_SPEED_ID = BleachMod.id("bankai_attack_speed");
    /** The blocks a Bankai of the serpent adds to its owner's reach, while the serpent is not drawing back. */
    public static final ResourceLocation SERPENT_REACH_ID = BleachMod.id("bankai_serpent_reach");
    /** What a Bankai of the great cold takes from the harm of a fall: all of it, whatever its height. */
    public static final ResourceLocation COLD_FALL_ID = BleachMod.id("bankai_cold_fall");
    /** What Hakka no Togame's own cold takes from its owner's pace while he thaws: half. */
    public static final ResourceLocation THAW_ID = BleachMod.id("bankai_thaw");

    /** Every modifier an art puts on, with the attribute it is on. */
    private static final List<Worn> WORN = List.of(new Worn(Attributes.MOVEMENT_SPEED, SPEED_ID),
            new Worn(Attributes.ATTACK_SPEED, ATTACK_SPEED_ID),
            new Worn(Attributes.ENTITY_INTERACTION_RANGE, SERPENT_REACH_ID),
            new Worn(Attributes.FALL_DAMAGE_MULTIPLIER, COLD_FALL_ID), new Worn(Attributes.MOVEMENT_SPEED, THAW_ID),
            new Worn(Attributes.ENTITY_INTERACTION_RANGE, OwnBankai.ID), new Worn(Attributes.KNOCKBACK_RESISTANCE, OwnBankai.ID),
            new Worn(Attributes.MOVEMENT_SPEED, OwnBankai.ID), new Worn(Attributes.JUMP_STRENGTH, OwnBankai.ID),
            new Worn(Attributes.FALL_DAMAGE_MULTIPLIER, OwnBankai.ID), new Worn(Attributes.GRAVITY, OwnBankai.ID));

    private BankaiForms() {
    }

    /** Whether the soul holds its Bankai: released, with its own blade in its main hand in Bankai. */
    public static boolean inBankai(Player player, SoulData data) {
        ItemStack held = player.getMainHandItem();
        return data.isBankaiActive() && ZanpakutoLogic.isOwnBlade(held, player)
                && ZanpakutoItem.blade(held).stage() == ZanpakutoStage.BANKAI;
    }

    /**
     * The art of the Bankai the soul holds (see {@link #inBankai}), as its spirit's file names it; empty when it holds
     * none, or its blade holds a spirit the soul no longer has. Server side only: a client knows no spirits.
     */
    public static Optional<ZanpakutoSpirit.BankaiAbility> held(Player player, SoulData data) {
        if (!inBankai(player, data)) {
            return Optional.empty();
        }
        ZanpakutoBlade blade = ZanpakutoItem.blade(player.getMainHandItem());
        if (!blade.spirit().equals(data.zanpakuto().spirit())) {
            return Optional.empty();
        }
        return ZanpakutoSpirits.get(player.level(), blade.spirit()).flatMap(ZanpakutoSpirit::bankai)
                .map(ZanpakutoSpirit.Bankai::ability);
    }

    /**
     * Puts on what the held Bankai's art gives the body, or takes it off when the soul holds none: called as a Bankai
     * is called and on each of the player's server ticks, so the away time, a copy in hand or a soul replaced without
     * a seal take it off by the next tick, and a blade taken up again puts it back. Writes only on a change.
     */
    public static void keep(Player player, SoulData data) {
        switch (held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE)) {
            case SPEED -> {
                wear(player, Attributes.MOVEMENT_SPEED, SPEED_ID, BleachConfig.get(BleachConfig.BANKAI_SPEED_MOVEMENT_BONUS));
                wear(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID,
                        BleachConfig.get(BleachConfig.BANKAI_SPEED_ATTACK_SPEED_BONUS));
            }
            // Withheld while the serpent draws back, as Shikai's own reach is, so the far reach is never free every swing.
            case SERPENT -> HollowBody.setModifier(player, Attributes.ENTITY_INTERACTION_RANGE, SERPENT_REACH_ID,
                    data.lashRetractUntil == ZanpakutoBond.NEVER ? BleachConfig.get(BleachConfig.BANKAI_SERPENT_REACH_BONUS)
                            : 0.0, AttributeModifier.Operation.ADD_VALUE);
            case GREAT_COLD -> HollowBody.setModifier(player, Attributes.FALL_DAMAGE_MULTIPLIER, COLD_FALL_ID, -1.0,
                    AttributeModifier.Operation.ADD_VALUE);
            // Off with any end of the Bankai, and on again if it is called again before he has thawed.
            case WHITE_OUT -> HollowBody.setModifier(player, Attributes.MOVEMENT_SPEED, THAW_ID,
                    player.level().getGameTime() < data.thawsAt ? -0.5 : 0.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            case DESIGNED -> OwnBankai.wear(player, data);
            default -> clear(player);
        }
    }

    /** Takes off everything a Bankai's art gave the body, at once: every end of a Bankai calls it. */
    public static void clear(Player player) {
        for (Worn worn : WORN) {
            // At nought it comes off, whatever it was filed under.
            HollowBody.setModifier(player, worn.attribute(), worn.id(), 0.0, AttributeModifier.Operation.ADD_VALUE);
        }
    }

    /** How much further this soul's flash step goes: more in a Bankai of speed, after Hohō's longest. */
    public static double shunpoDistanceFactor(Player player, SoulData data) {
        return speedy(player, data) ? BleachConfig.get(BleachConfig.BANKAI_SPEED_SHUNPO_DISTANCE_MULTIPLIER) : 1.0;
    }

    /** How much of its cost this soul's flash step keeps: less in a Bankai of speed. */
    public static double shunpoCostFactor(Player player, SoulData data) {
        return speedy(player, data) ? BleachConfig.get(BleachConfig.BANKAI_SPEED_SHUNPO_COST_MULTIPLIER) : 1.0;
    }

    /** Whether the soul holds a Bankai whose art is the serpent, as Hihiō Zabimaru is (see {@link #inBankai}). */
    public static boolean serpentine(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.SERPENT;
    }

    /** Whether the soul holds a Bankai whose petals are two clouds, as Senbonzakura Kageyoshi's are. */
    static boolean twoClouds(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.TWO_CLOUDS;
    }

    /** Whether the soul holds a Bankai of the great cold, as Daiguren Hyōrinmaru is. */
    static boolean greatCold(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.GREAT_COLD;
    }

    /** Whether the soul holds Hakka no Togame, whose bearer goes as near to death as the cold it gives. */
    static boolean whiteOut(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.WHITE_OUT;
    }

    /** Whether the soul holds Shinsō's Bankai, whose blade runs out further and faster. */
    static boolean godSpear(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.GOD_SPEAR;
    }

    /** Whether the soul holds Ashisogi Jizō's Bankai, the caterpillar that goes beside its wielder. */
    static boolean caterpillar(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.CATERPILLAR;
    }

    /** Whether the soul holds Ryūjin Jakka's Bankai, all his fire in one edge. */
    static boolean remnantFlame(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.REMNANT_FLAME;
    }

    /** Whether the soul holds Kazeshini's Bankai, one rope about two necks. */
    static boolean noose(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.NOOSE;
    }

    /** Whether the soul holds Katen Kyōkotsu's Bankai, the play. */
    static boolean play(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.PLAY;
    }

    /** Whether the soul holds Hōzukimaru's Bankai, whose dragon wakes as he fights. */
    static boolean crested(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.CREST;
    }

    /** Whether the soul holds Tenken's Bankai, and has the giant behind it. */
    static boolean followed(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.GIANT;
    }

    /** Whether the soul holds Suzumushi's Bankai, whose dome takes the senses of all others in it. */
    static boolean domed(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.DOME;
    }

    /** Whether the soul holds Sakanade's Bankai, whose flower has friend and foe change places. */
    static boolean flowered(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.FLOWER;
    }

    /** Whether the soul holds Kinshara's Bankai, whose dancers make music real. */
    static boolean conducts(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.TROUPE;
    }

    /** Whether the soul holds Tachikaze's Bankai, whose blows explode. */
    static boolean fisted(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.FISTS;
    }

    /** Whether the soul holds the Bankai of a sword of its own making. */
    static boolean designed(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.DESIGNED;
    }

    /** Whether the soul holds a Bankai of speed, as Tensa Zangetsu is. */
    private static boolean speedy(Player player, SoulData data) {
        return held(player, data).orElse(ZanpakutoSpirit.BankaiAbility.NONE) == ZanpakutoSpirit.BankaiAbility.SPEED;
    }

    /** A share of the base, as Hohō's and the mask's are, so the arts add to theirs. */
    private static void wear(Player player, Holder<Attribute> attribute, ResourceLocation id, double share) {
        HollowBody.setModifier(player, attribute, id, share, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    /** One modifier an art puts on the body. */
    private record Worn(Holder<Attribute> attribute, ResourceLocation id) {
    }
}
