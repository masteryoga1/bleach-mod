package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The missions: small jobs that a soul with a power of its own can do again and again, a few new ones each day ({@link
 * Missions}). They are the mod's own. A Shinigami has its division's orders ({@link Orders}) instead, but a Visored among
 * them has both. Each is saved by its name.
 */
public enum Mission implements StringRepresentable {
    // ---- A Hollow's: nobody sends it but its own hunger ----
    FEED("feed", Deed.EATEN, 2, 1, 0, Stat.HAKUDA, Brings.HOLLOWS, Side.HOLLOW),
    LOST_SOULS("lost_souls", Deed.EATEN_PLUS, 2, 1, 0, Stat.HOHO, Brings.PLUS, Side.HOLLOW),
    FEAST("feast", Deed.EATEN, 5, 2, 100, Stat.HAKUDA, Brings.HOLLOWS, Side.HOLLOW),
    SAND_MEAL("sand_meal", Deed.EATEN_THERE, 4, 2, 150, Stat.HAKUDA, Brings.NOTHING, Side.HOLLOW),
    BIG_GAME("big_game", Deed.EATEN_MENOS, 1, 3, 150, Stat.REIATSU_CONTROL, Brings.MENOS, Side.HOLLOW),

    // ---- An Arrancar's: no tear opens for it, so all of them are done in Hueco Mundo ----
    BLADE("blade", 4, 1, 0, Stat.ZANJUTSU, fall -> fall.own() && HollowLogic.swung(fall.blow())
            && ArrancarLogic.isArrancarBlade(weapon(fall)), Side.ARRANCAR),
    RELEASED("released", 4, 1, 0, Stat.REIATSU_CONTROL, fall -> ArrancarLogic.released(fall.soul()), Side.ARRANCAR),

    // ---- A Quincy's ----
    ARROWS("arrows", 4, 1, 0, Stat.REIATSU_CONTROL, fall -> fall.own() && HollowLogic.destroysSouls(fall.blow()), Side.QUINCY),
    FAR_SHOT("far_shot", 2, 2, 0, Stat.REIATSU_CONTROL, fall -> fall.own() && fall.blow().is(BleachTags.DESTROYS_SOULS)
            && fall.member().distanceTo(fall.hollow()) >= Mission.FAR, Side.QUINCY),

    // ---- A Fullbringer's ----
    DRAWN("drawn", 4, 1, 0, Stat.HAKUDA, fall -> FullbringLogic.isDrawnOut(fall.member(), fall.soul()), Side.FULLBRINGER),
    GAME("game", Deed.GAME, 1, 3, 90, Stat.HAKUDA, Brings.NOTHING, Side.FULLBRINGER),

    // ---- A Visored's ----
    MASKED("masked", 4, 1, 0, Stat.ZANJUTSU, fall -> VisoredLogic.isMasked(fall.soul()), Side.VISORED),
    SPAR("spar", Deed.SPAR, 1, 3, 0, Stat.ZANJUTSU, Brings.NOTHING, Side.VISORED),
    CERO("cero", 2, 2, 0, Stat.REIATSU_CONTROL, fall -> fall.own() && fall.blow().is(BleachTags.CEROS), Side.VISORED, Side.ARRANCAR),

    // ---- A Substitute's: a Shinigami's work, without a division ----
    HUNT("hunt", 4, 1, 0, Stat.ZANJUTSU, fall -> true, Side.SUBSTITUTE),
    SEND_ON("send_on", Deed.SENT_ON, 3, 1, 0, Stat.HOHO, Brings.PLUS, Side.SUBSTITUTE),

    // ---- For more than one ----
    MASKS("masks", Deed.CRACKED, 3, 1, 0, Stat.HAKUDA, Brings.HOLLOWS, Side.HOLLOW, Side.QUINCY, Side.FULLBRINGER, Side.VISORED, Side.SUBSTITUTE),
    NIGHT("night", 3, 2, 0, Stat.HOHO, fall -> fall.night() && fall.hollow().level().dimension() == Level.OVERWORLD,
            Side.SUBSTITUTE, Side.QUINCY, Side.FULLBRINGER),
    UNHURT("unhurt", 3, 2, 0, Stat.HOHO, Duty.Fall::unhurt, Side.QUINCY, Side.FULLBRINGER, Side.VISORED, Side.SUBSTITUTE, Side.ARRANCAR),
    GUARD("guard", 2, 2, 0, Stat.HOHO, Duty.Fall::guards, Side.SUBSTITUTE, Side.QUINCY, Side.FULLBRINGER),
    ARENA("arena", Deed.ARENA, 5, 2, 0, Stat.HAKUDA, Brings.NOTHING, Side.values()),
    TOWN("town", Deed.TOWN, 1, 3, 120, Stat.HOHO, Brings.NOTHING, Side.SUBSTITUTE, Side.QUINCY, Side.FULLBRINGER, Side.VISORED),
    SAND("sand", Deed.FELLED, 6, 2, 250, Stat.ZANJUTSU, Brings.NOTHING, fall -> fall.hollow().level().dimension() == BleachWorlds.HUECO_MUNDO,
            Side.ARRANCAR, Side.QUINCY, Side.FULLBRINGER, Side.VISORED, Side.SUBSTITUTE),
    MENOS("menos", Deed.MENOS, 1, 3, 300, Stat.REIATSU_CONTROL, Brings.MENOS, Side.ARRANCAR, Side.QUINCY, Side.FULLBRINGER, Side.VISORED, Side.SUBSTITUTE),
    NUMEROS("numeros", Deed.THERE, 3, 3, 500, Stat.ZANJUTSU, Brings.NOTHING, Side.ARRANCAR, Side.QUINCY, Side.FULLBRINGER, Side.VISORED, Side.SUBSTITUTE);

    public static final StreamCodec<ByteBuf, Mission> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Mission::ordinal);
    /** How far off, in blocks, a shot from far away is. */
    public static final double FAR = 15.0;

    /** What a mission can count. */
    public enum Deed {
        /** A Hollow brought down, by this soul or with its help, as the mission's rule has it. */
        FELLED,
        /** A Gillian or an Adjuchas brought down, or a Gillian driven off, in any world. */
        MENOS,
        /** An Arrancar or an Adjuchas brought down in Hueco Mundo. */
        THERE,
        /** A Hollow's mask cracked for the first time, by this soul. */
        CRACKED,
        /** A soul sent on by Konsō. */
        SENT_ON,
        /** A Hollow devoured, a mob or a player. */
        EATEN,
        /** The same, in Hueco Mundo. */
        EATEN_THERE,
        /** A Menos devoured. */
        EATEN_MENOS,
        /** A Plus devoured. */
        EATEN_PLUS,
        /** One of Xcution beaten in Yukio's game. */
        GAME,
        /** One of the Visored beaten in the hideout's room. */
        SPAR,
        /** Karakura Town kept safe from a raid ({@link TownTrouble}). */
        TOWN,
        /** A wave beaten in the Hollow arena ({@link WaveArena}). */
        ARENA
    }

    /** What comes to a soul for its mission, in the Human World. */
    public enum Brings { NOTHING, HOLLOWS, MENOS, PLUS }

    /** The kinds of soul that have missions, each with someone who gives them; a soul may be of more than one. */
    public enum Side implements StringRepresentable {
        HOLLOW("hollow"), ARRANCAR("arrancar"), VISORED("visored"), SUBSTITUTE("substitute"), QUINCY("quincy"), FULLBRINGER("fullbringer");

        private final String id;

        Side(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        /** Whether this soul is one of them for good, however things stand with its power just now. */
        public boolean fits(SoulData data) {
            return switch (this) {
                case HOLLOW -> data.state() == SoulState.HOLLOW;
                case ARRANCAR -> data.state() == SoulState.ARRANCAR;
                case VISORED -> VisoredLogic.enabled() && ShinigamiLogic.hasShinigamiPower(data) && VisoredLogic.isVisored(data);
                case SUBSTITUTE -> ShinigamiLogic.isSubstitute(data);
                case QUINCY -> data.state() == SoulState.HUMAN && QuincyLogic.isAwakened(data);
                case FULLBRINGER -> data.state() == SoulState.HUMAN && FullbringLogic.isAwakened(data);
            };
        }

        /** All that this soul is. */
        public static List<Side> of(SoulData data) {
            return Arrays.stream(values()).filter(side -> side.fits(data)).toList();
        }
    }

    private final String id;
    private final Deed deed;
    private final int need, worth, from;
    private final Stat art;
    private final Brings brings;
    /** What a Hollow's fall must be like to count; asked for {@link Deed#FELLED} alone. */
    private final Predicate<Duty.Fall> rule;
    private final List<Side> sides;

    /** One that no Hollow's fall is a deed for, or any at all. */
    Mission(String id, Deed deed, int need, int worth, int from, Stat art, Brings brings, Side... sides) {
        this(id, deed, need, worth, from, art, brings, fall -> true, sides);
    }

    /** One for Hollows brought down so. */
    Mission(String id, int need, int worth, int from, Stat art, Predicate<Duty.Fall> rule, Side... sides) {
        this(id, Deed.FELLED, need, worth, from, art, Brings.HOLLOWS, rule, sides);
    }

    Mission(String id, Deed deed, int need, int worth, int from, Stat art, Brings brings, Predicate<Duty.Fall> rule, Side... sides) {
        this.id = id;
        this.deed = deed;
        this.need = need;
        this.worth = worth;
        this.from = from;
        this.art = art;
        this.brings = brings;
        this.rule = rule;
        this.sides = List.of(sides);
    }

    private static ItemStack weapon(Duty.Fall fall) {
        ItemStack weapon = fall.blow().getWeaponItem();
        return weapon == null ? ItemStack.EMPTY : weapon;
    }

    /** The one of this name, or null, as for one from a later version. */
    @Nullable
    public static Mission named(String id) {
        return Arrays.stream(values()).filter(mission -> mission.id.equals(id)).findFirst().orElse(null);
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public Deed deed() {
        return deed;
    }

    /** How many of its deeds it asks for. */
    public int need() {
        return need;
    }

    /** How hard it is, from 1 to 3, which is what it pays by. */
    public int worth() {
        return worth;
    }

    /** The maximum reiryoku from which a soul is given it. */
    public int from() {
        return from;
    }

    /** The art it trains. */
    public Stat art() {
        return art;
    }

    public Brings brings() {
        return brings;
    }

    public List<Side> sides() {
        return sides;
    }

    /** What this soul is that this mission is for, the first of them, or null for none. */
    @Nullable
    public Side sideOf(SoulData data) {
        return sides.stream().filter(side -> side.fits(data)).findFirst().orElse(null);
    }

    /** Whether a Hollow that fell so counts. */
    public boolean judge(Duty.Fall fall) {
        return rule.test(fall);
    }

    /** What it asks, in a few words. */
    public MutableComponent title() {
        return Component.translatable("mission.bleach." + id, need);
    }

    /** How to do it, in full, with the names of the keys that any of them speaks of. */
    public MutableComponent how() {
        return Component.translatable("mission.bleach." + id + ".how", need, (int) FAR, key("devour"), key("zanpakuto_release"),
                key("visored_mask"), key("cero"));
    }

    private static Component key(String name) {
        return Component.keybind("key.bleach." + name);
    }
}
