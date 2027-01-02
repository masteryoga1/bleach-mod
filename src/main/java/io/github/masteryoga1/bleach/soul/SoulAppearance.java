package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.quincy.BlutMode;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.quincy.BowDesign;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * The part of another player's soul that a client needs in order to draw them: whether they are a
 * spirit, how much Chain of Fate is left, whether their reiatsu is released, which zanpakutō, if
 * any, hangs sheathed at their hip or across their back (other clients never see a player's hotbar),
 * the Blut a Quincy is calling on, how a Quincy's arts show on them, how a Hollow's mask looks, the
 * post they show in the Gotei 13, and whether they are out of their body or in a gigai. Players get this about others, never the full {@link SoulData}, and
 * about themselves only for what their own soul does not tell them (the Hollow's jaw and cracked mask, and
 * whether a post may show, which only the server knows).
 *
 * @param sheathModel the {@code custom_model_data} of the sheathed blade (0 for a plain Asauchi), or -1 for none
 * @param blut        the Blut the soul is calling on and can use, so Blut Vene's veins can be drawn
 * @param quincyLook  the Quincy arts showing on the soul, as the {@code LOOK_} bits of {@link QuincyArtsLogic}:
 *                    the Sanrei Glove, Letzt Stil, Ginrei Kojaku, Vollständig and its halo, the seal
 * @param hollowLook  the Hollow's look, as the {@code LOOK_} bits of {@link HollowPlayerLogic}: devouring (the jaw
 *                    hangs open), the mask cracked, ravenous (red eyes)
 * @param goteiLook   the number of the post the soul shows in the Gotei 13 ({@link GoteiLook#post}), or 0 for none
 * @param bodyLook    whether a living soul is out of its body, or another's is in a gigai, and whether Shunkō is about
 *                    it, as the {@code LOOK_} bits of {@link BodyRecord}
 * @param own         what the soul made up itself and has now
 */
public record SoulAppearance(SoulState state, float chainFraction, boolean reiatsuReleased, int sheathModel,
                             BlutMode blut, int quincyLook, int hollowLook, int goteiLook, int bodyLook,
                             Own own) {
    public static final SoulAppearance NONE = new SoulAppearance(SoulState.HUMAN, 0.0F, false, -1, BlutMode.OFF, 0, 0);

    /** Chain shown in steps of a tenth, so trackers only hear about it ten times over its life. */
    public static final int CHAIN_STEPS = 10;

    private static final IntFunction<SoulState> STATE_BY_ID =
            ByIdMap.continuous(SoulState::ordinal, SoulState.values(), ByIdMap.OutOfBoundsStrategy.ZERO);

    /**
     * How that looks which a soul made up itself.
     *
     * @param hollow its Hollow ({@link OwnHollows#look})
     * @param bow    its spirit bow ({@link OwnBows#look})
     * @param fullbring its Fullbring ({@link OwnFullbrings#look})
     */
    public record Own(Optional<HollowDesign.Look> hollow, Optional<BowDesign.Look> bow, Optional<FullbringDesign.Look> fullbring) {
        public static final Own NONE = new Own(Optional.empty(), Optional.empty(), Optional.empty());
        static final StreamCodec<ByteBuf, Own> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(HollowDesign.Look.STREAM_CODEC), Own::hollow,
                ByteBufCodecs.optional(BowDesign.Look.STREAM_CODEC), Own::bow, ByteBufCodecs.optional(FullbringDesign.Look.STREAM_CODEC), Own::fullbring, Own::new);

        static Own of(SoulData data) {
            return new Own(OwnHollows.look(data), OwnBows.look(data), OwnFullbrings.look(data));
        }
    }

    /** The three bit sets, the post and what is its own making, sent together so the record codec stays within six pairs. */
    private record Looks(int quincy, int hollow, int gotei, int body, Own own) {
        static final StreamCodec<ByteBuf, Looks> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Looks::quincy,
                ByteBufCodecs.VAR_INT, Looks::hollow,
                ByteBufCodecs.VAR_INT, Looks::gotei,
                ByteBufCodecs.VAR_INT, Looks::body,
                Own.STREAM_CODEC, Looks::own,
                Looks::new);
    }

    // Six pairs, the most StreamCodec.composite takes: the looks travel as one nested pair.
    // The lambdas spell out their (boxed) types, so inference never has to guess through them.
    public static final StreamCodec<ByteBuf, SoulAppearance> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(STATE_BY_ID, SoulState::ordinal), SoulAppearance::state,
            ByteBufCodecs.FLOAT, SoulAppearance::chainFraction,
            ByteBufCodecs.BOOL, SoulAppearance::reiatsuReleased,
            ByteBufCodecs.VAR_INT, SoulAppearance::sheathModel,
            BlutMode.STREAM_CODEC, SoulAppearance::blut,
            Looks.STREAM_CODEC,
            (SoulAppearance look) -> new Looks(look.quincyLook(), look.hollowLook(), look.goteiLook(), look.bodyLook(),
                    look.own()),
            (SoulState state, Float chain, Boolean released, Integer sheath, BlutMode blut, Looks looks) ->
                    new SoulAppearance(state, chain, released, sheath, blut, looks.quincy(), looks.hollow(), looks.gotei(),
                            looks.body(), looks.own()));

    /** An appearance without Blut, as every soul but a Quincy's looks. */
    public SoulAppearance(SoulState state, float chainFraction, boolean reiatsuReleased, int sheathModel) {
        this(state, chainFraction, reiatsuReleased, sheathModel, BlutMode.OFF);
    }

    /** An appearance with none of the Quincy arts showing. */
    public SoulAppearance(SoulState state, float chainFraction, boolean reiatsuReleased, int sheathModel,
                          BlutMode blut) {
        this(state, chainFraction, reiatsuReleased, sheathModel, blut, 0);
    }

    /** An appearance with nothing of a Hollow's look: every soul's but a Hollow's. */
    public SoulAppearance(SoulState state, float chainFraction, boolean reiatsuReleased, int sheathModel,
                          BlutMode blut, int quincyLook) {
        this(state, chainFraction, reiatsuReleased, sheathModel, blut, quincyLook, 0);
    }

    /** An appearance with no post in the Gotei 13, in the body its state gives. */
    public SoulAppearance(SoulState state, float chainFraction, boolean reiatsuReleased, int sheathModel,
                          BlutMode blut, int quincyLook, int hollowLook) {
        this(state, chainFraction, reiatsuReleased, sheathModel, blut, quincyLook, hollowLook, 0, 0);
    }

    /** An appearance with nothing of its own making. */
    public SoulAppearance(SoulState state, float chainFraction, boolean reiatsuReleased, int sheathModel,
                          BlutMode blut, int quincyLook, int hollowLook, int goteiLook, int bodyLook) {
        this(state, chainFraction, reiatsuReleased, sheathModel, blut, quincyLook, hollowLook, goteiLook, bodyLook,
                Own.NONE);
    }

    /** Never null: an appearance sent without Blut has none. */
    public SoulAppearance {
        blut = blut == null ? BlutMode.OFF : blut;
    }

    /** Whether this soul has no body about it, so the unaware do not see it: as {@link SoulData#isSpirit} has it. */
    public boolean isSpirit() {
        return state.isSpirit() ? (bodyLook & BodyRecord.LOOK_GIGAI) == 0 : (bodyLook & BodyRecord.LOOK_OUT) != 0;
    }

    /** How the Hollow looks that the soul made up itself, if it did and has one now. */
    public Optional<HollowDesign.Look> ownHollow() {
        return own.hollow();
    }

    /** The same of its bow. */
    public Optional<BowDesign.Look> ownBow() {
        return own.bow();
    }

    /** And of its Fullbring. */
    public Optional<FullbringDesign.Look> ownFullbring() {
        return own.fullbring();
    }

    /** Whether a zanpakutō is drawn sheathed on this soul. */
    public boolean bladeSheathed() {
        return sheathModel >= 0;
    }

    /** How a soul of this kind looks that has this Hollow, and nothing else to see. */
    public static SoulAppearance with(SoulState state, HollowDesign.Look own) {
        return new SoulAppearance(state, 0.0F, false, -1, BlutMode.OFF, 0, 0, 0, 0, new Own(Optional.of(own), Optional.empty(), Optional.empty()));
    }

    /** The same appearance with these Hollow look bits instead. */
    public SoulAppearance withHollowLook(int look) {
        return new SoulAppearance(state, chainFraction, reiatsuReleased, sheathModel, blut, quincyLook, look, goteiLook,
                bodyLook, own);
    }

    /** The same appearance with these body look bits instead. */
    public SoulAppearance withBodyLook(int look) {
        return new SoulAppearance(state, chainFraction, reiatsuReleased, sheathModel, blut, quincyLook, hollowLook, goteiLook,
                look, own);
    }

    /** The same appearance with the post of this number instead. */
    public SoulAppearance withGoteiLook(int number) {
        return new SoulAppearance(state, chainFraction, reiatsuReleased, sheathModel, blut, quincyLook, hollowLook, number,
                bodyLook, own);
    }

    /**
     * How this soul looks, leaving out what only its body shows (the sheathed blade), the Hollow look
     * that only the server's moment-to-moment bookkeeping gives (the jaw and the crack), and the post, which
     * may show only while the server says so: of the Hollow's look, only the red eyes of hunger, which the
     * saved soul tells. A living soul out of its body with no Shinigami's power shows its Chain of Fate whole, as it
     * still ties it to the body it left; a Substitute is dressed in the Shihakushō instead.
     */
    public static SoulAppearance of(SoulData data) {
        boolean out = data.body().kind() == BodyRecord.Kind.LEFT, dressed = out && ShinigamiLogic.hasShinigamiPower(data);
        boolean tied = out && !dressed;
        float chain = tied ? 1.0F : data.chainMaxTicks() <= 0 ? 0.0F
                : Mth.ceil(data.chainFraction() * CHAIN_STEPS) / (float) CHAIN_STEPS;
        return new SoulAppearance(data.state(), chain, data.isReiatsuReleased(), -1, QuincyLogic.activeBlut(data),
                QuincyArtsLogic.quincyLook(data), HollowPlayerLogic.hollowLook(data), 0,
                data.body().look() | (dressed ? BodyRecord.LOOK_GARB : 0) | (HollowCrown.wears(data) ? BodyRecord.LOOK_CROWN : 0),
                Own.of(data));
    }

    /**
     * How this creature looks, with its soul, now: the jaw open while it devours, the mask cracked after a blow, and the
     * post it shows.
     */
    public static SoulAppearance of(LivingEntity entity, SoulData data) {
        SoulAppearance soul = of(data);
        long now = entity.level().getGameTime();
        return new SoulAppearance(soul.state(), soul.chainFraction(), soul.reiatsuReleased(),
                ShinigamiLogic.sheathedModel(entity), soul.blut(), soul.quincyLook(),
                HollowPlayerLogic.hollowLook(data, now), GoteiLook.of(data, now),
                soul.bodyLook() | (data.shunko ? BodyRecord.LOOK_SHUNKO : 0)
                        | (entity.hasEffect(ModEffects.LIQUID) ? BodyRecord.LOOK_LIQUID : 0), soul.own());
    }
}
