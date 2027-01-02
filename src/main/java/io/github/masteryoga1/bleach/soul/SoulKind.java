package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Bawabawa;
import io.github.masteryoga1.bleach.entity.Citizen;
import io.github.masteryoga1.bleach.entity.GateKeeper;
import io.github.masteryoga1.bleach.entity.GrandFisherLure;
import io.github.masteryoga1.bleach.entity.HellBeing;
import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.entity.MaterialisedSpirit;
import io.github.masteryoga1.bleach.entity.NelFriend;
import io.github.masteryoga1.bleach.entity.QuincyNpc;
import io.github.masteryoga1.bleach.entity.Roka;
import io.github.masteryoga1.bleach.entity.ShinigamiNpc;
import io.github.masteryoga1.bleach.entity.TownFolk;
import io.github.masteryoga1.bleach.entity.WandenreichQuincy;
import io.github.masteryoga1.bleach.entity.XcutionMember;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.story.StoryFoe;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import java.util.function.IntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * What a soul feels like to one that senses it, and the colour it is outlined in ({@link Sensing}, {@link Pesquisa}). Canon
 * has spirit ribbons, the Reiraku, white for ordinary souls and red for Shinigami; the other colours are the mod's.
 * The most dangerous to most come first, which is the order they are told in. Sent by ordinal.
 */
public enum SoulKind {
    ARRANCAR(0xFF9A3D),
    HOLLOW(0xA864FF),
    /** One that Hell keeps. */
    HELL(0x9C8F86),
    SHINIGAMI(0xF03C3C),
    QUINCY(0x4DA6FF),
    FULLBRINGER(0x5FE07A),
    /** A living Human with no power awakened. */
    HUMAN(0xFFE38A),
    /** A Plus, or a soul that has passed on. */
    SOUL(0xFFFFFF);

    private static final IntFunction<SoulKind> BY_ID =
            ByIdMap.continuous(SoulKind::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, SoulKind> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, SoulKind::ordinal);

    private final int colour;

    SoulKind(int colour) {
        this.colour = colour;
    }

    /** The colour of its ribbon and its outline, as red, green and blue. */
    public int colour() {
        return colour;
    }

    /** Its name, in its colour. */
    public MutableComponent displayName() {
        return Component.translatable("soul_kind.bleach." + name().toLowerCase(Locale.ROOT)).withColor(colour);
    }

    /**
     * What this creature feels like now. Of a player's powers the one worn outermost tells: a Hollow's mask, a Visored's
     * too, or a Hollow in its body, then a Shinigami's power, a Quincy's and a Fullbringer's. A zanpakutō's spirit out in the world
     * is of its Shinigami's soul, and an Espada's own creatures are none ({@link Pesquisa} feels none of them).
     */
    public static SoulKind of(LivingEntity target) {
        if (target instanceof Player && SoulLogic.hasSoul(target)) {
            return of(SoulLogic.get(target));
        }
        if (target instanceof ArrancarNpc || target instanceof NelFriend || target instanceof Roka) {
            return ARRANCAR;
        }
        if (target.getType().is(BleachTags.HOLLOWS) || target instanceof InnerHollow || target instanceof GrandFisherLure
                || target instanceof Bawabawa || target instanceof StoryFoe) {
            return HOLLOW;
        }
        if (target instanceof XcutionMember) {
            return FULLBRINGER;
        }
        if (target instanceof ShinigamiNpc || target instanceof GateKeeper || target instanceof MaterialisedSpirit) {
            return SHINIGAMI;
        }
        if (target instanceof TownFolk || target instanceof Citizen) {
            return target.getType() == ModEntities.KARAKURA_SPIRIT.get() ? SHINIGAMI : HUMAN;
        }
        if (target instanceof HellBeing) {
            return HELL;
        }
        return target instanceof QuincyNpc || target instanceof WandenreichQuincy ? QUINCY : SOUL;
    }

    /** What a player with this soul feels like now. */
    static SoulKind of(SoulData data) {
        if (data.state() == SoulState.ARRANCAR) {
            return ARRANCAR;
        }
        if (data.state() == SoulState.HOLLOW || VisoredLogic.isMasked(data) || VisoredLogic.takenOver(data)) {
            return HOLLOW;
        }
        if (ShinigamiLogic.hasShinigamiPower(data)) {
            return SHINIGAMI;
        }
        if (QuincyLogic.isAwakened(data)) {
            return QUINCY;
        }
        if (FullbringLogic.isAwakened(data)) {
            return FULLBRINGER;
        }
        return data.state() == SoulState.HUMAN ? HUMAN : SOUL;
    }
}
