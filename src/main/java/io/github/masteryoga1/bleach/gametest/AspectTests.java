package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.AdvancedArt;
import io.github.masteryoga1.bleach.soul.ArrancarEvents;
import io.github.masteryoga1.bleach.soul.ArrancarLogic;
import io.github.masteryoga1.bleach.soul.AspectEvents;
import io.github.masteryoga1.bleach.soul.AspectLogic;
import io.github.masteryoga1.bleach.soul.AspectRecord;
import io.github.masteryoga1.bleach.soul.DeathAspect;
import io.github.masteryoga1.bleach.soul.EspadaRecord;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowCero;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SegundaEtapa;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The aspects of death: the power each Espada's seat gives an Arrancar that wins it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class AspectTests {
    /** Where the bearer stands, looking south, in the field. */
    static final Vec3 STAND = new Vec3(8.5, 2.0, 3.5);

    private AspectTests() {
    }

    /**
     * A mock released Arrancar with 1000 reiryoku, looking south, that bears this aspect; in its second release if {@code full}.
     * Adjuchas-born: the ticks of a Vasto Lorde-born one would take one of the world's few places, for which other tests ask.
     */
    static Player bearer(GameTestHelper helper, DeathAspect aspect, boolean full) {
        Player player = ArrancarTests.arrancar(helper, HollowTier.ADJUCHAS, 1000.0F, STAND);
        SoulData data = SoulLogic.get(player);
        SegundaEtapa.hold(player, data, aspect.seat());
        ResurreccionEvents.release(player, data, HollowPlayerTests.now(helper));
        if (full) {
            SegundaEtapa.enter(player, data);
        }
        data.setReiryoku(data.maxReiryoku());
        face(player, 0.0F, 0.0F);
        helper.assertTrue(ArrancarLogic.released(data) && SegundaEtapa.in(data) == full
                && AspectLogic.borne(data).orElse(null) == aspect, "it bears " + AspectLogic.borne(data) + " unreleased");
        return player;
    }

    /** Looks this way, now and a tick ago: a look at something starts from the last tick's. */
    static void face(Player player, float yaw, float pitch) {
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.yHeadRotO = yaw;
        player.xRotO = pitch;
    }

    static void call(GameTestHelper helper, Player player) {
        helper.assertTrue(AspectEvents.press(player, SoulLogic.get(player), HollowPlayerTests.now(helper)), "it did not answer");
    }

    /** A creature that neither moves nor dies soon, with 400 health and a bare hide. */
    static Mob foe(GameTestHelper helper, Vec3 at) {
        Mob foe = SchriftTests.foe(helper, at);
        foe.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        return foe;
    }

    static float lost(LivingEntity foe) {
        return foe.getMaxHealth() - foe.getHealth();
    }

    /** What this aspect should do a foe with no armour now: so many full Ceros, and more for what the bearer has learnt. */
    static float ceros(Player player, DeathAspect aspect, boolean full) {
        SoulData data = SoulLogic.get(player);
        return (float) (HollowCero.damage(data, ArrancarLogic.ceroForm(data)) * aspect.share(full))
                * AspectLogic.strength(data, aspect);
    }

    // ---- The record ----

    @GameTest(template = "empty")
    public static void theyAreSaved(GameTestHelper helper) {
        AspectRecord record = AspectRecord.NONE.withSeat(6).withMastered(6, 42).withMastered(10, 1000).resting(70L, 7);
        helper.assertTrue(record.mastered(6) == 42 && record.mastered(10) == AspectRecord.FULL && record.mastered(1) == 0,
                "mastered " + record.mastery());
        EspadaRecord espada = EspadaRecord.NONE.withSeat(6).withAspects(record);
        CompoundTag saved = (CompoundTag) EspadaRecord.CODEC.encodeStart(NbtOps.INSTANCE, espada).getOrThrow();
        helper.assertTrue(EspadaRecord.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(espada), "read back another");
        CompoundTag bad = saved.copy();
        bad.getCompound("aspects").putInt("seat", 11);
        bad.getCompound("aspects").put("mastery", new ListTag());
        AspectRecord spoiled = EspadaRecord.CODEC.parse(NbtOps.INSTANCE, bad).getOrThrow().aspects();
        helper.assertTrue(spoiled.equals(AspectRecord.NONE.resting(70L, 7)), "a bad save gave " + spoiled);
        saved.remove("aspects");
        helper.assertTrue(EspadaRecord.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().aspects().equals(AspectRecord.NONE),
                "an old save has some");
        helper.succeed();
    }

    /** Each has a seat of its own, and numbers that make sense. */
    @GameTest(template = "empty")
    public static void eachHasASeatOfItsOwn(GameTestHelper helper) {
        helper.assertTrue(Stream.of(DeathAspect.values()).map(DeathAspect::seat).distinct().count() == DeathAspect.values().length,
                "two share a seat");
        for (DeathAspect aspect : DeathAspect.values()) {
            helper.assertTrue(DeathAspect.of(aspect.seat()).orElse(null) == aspect && aspect.cost() > 0.0 && aspect.rest() > 0
                    && aspect.share(true) >= aspect.share(false), aspect + " is off");
        }
        helper.succeed();
    }

    /** The last seat won is taken up; sneaking, the key goes on to the next; a seat not won gives nothing. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void theKeyChangesBetweenSeats(GameTestHelper helper) {
        ServerPlayer soul = TestPlayers.join(helper, GameType.SURVIVAL, STAND);
        SoulData data = SoulLogic.get(soul);
        SoulLogic.initialize(data);
        SoulLogic.changeState(data, SoulState.HUMAN);
        ArrancarEvents.become(soul, data, HollowTier.ADJUCHAS, false);
        data.setMaxReiryoku(1000.0F);
        data.setReiryoku(1000.0F);
        AspectKeys keys = new AspectKeys(helper, soul);
        keys.press(false, "message.bleach.aspect.none");
        SegundaEtapa.hold(soul, data, 6);
        SegundaEtapa.hold(soul, data, 10);
        keys.bears(DeathAspect.RAGE);
        keys.press(false, "message.bleach.aspect.sealed");
        keys.press(true, null);
        keys.bears(DeathAspect.DESTRUCTION);
        keys.press(true, null);
        keys.bears(DeathAspect.RAGE);
        // A seat it never won is none of its.
        AspectLogic.set(data, AspectLogic.record(data).withSeat(4));
        keys.bears(DeathAspect.DESTRUCTION);
        // What a seat gave stays, and is taken up only by its bearer's own will.
        SegundaEtapa.hold(soul, data, 10);
        keys.bears(DeathAspect.DESTRUCTION);
        ResurreccionEvents.release(soul, data, helper.getLevel().getGameTime());
        keys.press(false, null);
        helper.assertTrue(DangaiTests.earned(soul, "aspect") && AspectLogic.record(data).mastered(6) == 2, "nothing was learnt");
        keys.press(false, "message.bleach.aspect.rests");
        AspectLogic.set(data, AspectLogic.record(data).rested().withMastered(6, AspectRecord.FULL - 1));
        data.setReiryoku(50.0F);
        keys.press(false, "message.bleach.aspect.reiryoku");
        helper.assertTrue(data.reiryoku() == 50.0F, "a call refused was paid for");
        data.setReiryoku(1000.0F);
        keys.press(false, null);
        HollowPlayerTests.assertClose(helper, data.reiryoku(), 1000.0 - AspectLogic.cost(data, DeathAspect.DESTRUCTION),
                "what the call left");
        helper.assertTrue(DangaiTests.earned(soul, "aspect_mastered") && AspectLogic.rest(data, DeathAspect.DESTRUCTION)
                == Math.round(DeathAspect.DESTRUCTION.rest() * 0.75F), "it is no better mastered");
        helper.succeed();
    }

    /** The key as this soul presses it, and what it is told. */
    private record AspectKeys(GameTestHelper helper, ServerPlayer soul) {
        void press(boolean sneaking, String told) {
            int before = TestPlayers.actionBar(soul).size();
            soul.setShiftKeyDown(sneaking);
            AdvancedArt.onKey(soul);
            soul.setShiftKeyDown(false);
            String said = TestPlayers.actionBar(soul).size() == before ? null : SchriftTests.said(soul);
            helper.assertTrue(Objects.equals(said, told), "it was told " + said + ", not " + told);
        }

        void bears(DeathAspect aspect) {
            helper.assertTrue(AspectLogic.borne(SoulLogic.get(soul)).orElse(null) == aspect,
                    "it bears " + AspectLogic.borne(SoulLogic.get(soul)) + ", not " + aspect);
        }
    }

    // ---- The arts ----

    /** Claws rake what is before their bearer and near; in the second release, far too; never behind. */
    @GameTest(template = "field")
    public static void clawsRakeWhatIsBefore(GameTestHelper helper) {
        for (boolean full : List.of(false, true)) {
            Mob near = foe(helper, new Vec3(8.5, 2.0, 7.0)), far = foe(helper, new Vec3(8.5, 2.0, 13.5)),
                    behind = foe(helper, new Vec3(8.5, 2.0, 1.5));
            Player player = bearer(helper, DeathAspect.DESTRUCTION, full);
            float harm = ceros(player, DeathAspect.DESTRUCTION, full);
            call(helper, player);
            HollowPlayerTests.assertClose(helper, lost(near), harm, "what the near foe lost, full " + full);
            HollowPlayerTests.assertClose(helper, lost(far), full ? harm : 0.0, "what the far foe lost, full " + full);
            helper.assertTrue(lost(behind) == 0.0F, "it struck behind");
            Stream.of(near, far, behind, player).forEach(LivingEntity::discard);
        }
        helper.succeed();
    }

    /** The black Cero gathers, then goes through one foe to the next. Bound arms, or the seal, let it go. */
    @GameTest(template = "field")
    public static void theBlackCeroGoesThroughAll(GameTestHelper helper) {
        Mob near = foe(helper, new Vec3(8.5, 2.0, 7.0)), far = foe(helper, new Vec3(8.5, 2.0, 13.5));
        Player player = bearer(helper, DeathAspect.EMPTINESS, false);
        SoulData data = SoulLogic.get(player);
        call(helper, player);
        ArrancarTests.tickBody(helper, player, 5);
        helper.assertTrue(lost(near) == 0.0F, "it did not gather");
        helper.assertFalse(AspectEvents.press(player, data, HollowPlayerTests.now(helper) + 100_000L), "it gathered two");
        ArrancarTests.tickBody(helper, player, 20);
        float harm = ceros(player, DeathAspect.EMPTINESS, false);
        helper.assertTrue(lost(near) > harm * 0.9F && lost(far) > harm * 0.9F, "they lost " + lost(near) + " and " + lost(far));
        float before = lost(near);
        ArrancarTests.tickBody(helper, player, 40);
        helper.assertTrue(lost(near) == before, "it fired twice");
        helper.assertTrue(AspectEvents.press(player, data, HollowPlayerTests.now(helper) + 100_000L), "it did not gather again");
        ResurreccionEvents.seal(player, data, HollowPlayerTests.now(helper));
        ArrancarTests.tickBody(helper, player, 40);
        helper.assertTrue(lost(near) == before, "it fired sealed");
        helper.succeed();
    }

    /** The lance bursts where its bearer looked, on all about there; the sky takes none. */
    @GameTest(template = "field", skyAccess = true)
    public static void theLanceBurstsWhereItWasAimed(GameTestHelper helper) {
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 13.5)), beside = foe(helper, new Vec3(11.5, 2.0, 13.5)),
                off = foe(helper, new Vec3(5.5, 2.0, 6.0));
        Player player = bearer(helper, DeathAspect.EMPTINESS, true);
        face(player, 0.0F, -90.0F);
        helper.assertFalse(AspectEvents.press(player, SoulLogic.get(player), HollowPlayerTests.now(helper)), "it threw at the sky");
        // Down at the floor beyond the one that stands in the way.
        Vec3 to = helper.absoluteVec(new Vec3(9.7, 2.0, 13.5)).subtract(player.getEyePosition());
        face(player, (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0F,
                (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
        call(helper, player);
        ArrancarTests.tickBody(helper, player, 40);
        float harm = ceros(player, DeathAspect.EMPTINESS, true);
        HollowPlayerTests.assertClose(helper, lost(foe), harm, "what the foe lost");
        HollowPlayerTests.assertClose(helper, lost(beside), harm, "what the one beside it lost");
        helper.assertTrue(lost(off) == 0.0F, "one far from it was hurt");
        helper.succeed();
    }

    /** Four cuts, each on every foe about; while they go on a blow hurts less. */
    @GameTest(template = "field")
    public static void theScythesCutAgainAndAgain(GameTestHelper helper) {
        Mob before = foe(helper, new Vec3(8.5, 2.0, 6.0)), behind = foe(helper, new Vec3(8.5, 2.0, 1.5));
        Player player = bearer(helper, DeathAspect.DESPAIR, false);
        float plain = taken(player, before);
        call(helper, player);
        float harm = ceros(player, DeathAspect.DESPAIR, false);
        ArrancarTests.tickBody(helper, player, 1);
        HollowPlayerTests.assertClose(helper, lost(before), harm, "what the first cut did");
        HollowPlayerTests.assertClose(helper, taken(player, before), plain * (1.0 - BleachConfig.get(BleachConfig.DESPAIR_HIDE)),
                "what a blow does its harder hide");
        ArrancarTests.tickBody(helper, player, 60);
        HollowPlayerTests.assertClose(helper, lost(before), harm * 4.0, "what they did in all");
        helper.assertTrue(lost(behind) == 0.0F, "they cut behind");
        HollowPlayerTests.assertClose(helper, taken(player, before), plain, "what a blow does once they are gone");
        Player full = bearer(helper, DeathAspect.DESPAIR, true);
        before.setHealth(before.getMaxHealth());
        call(helper, full);
        ArrancarTests.tickBody(helper, full, 60);
        harm = ceros(full, DeathAspect.DESPAIR, true);
        HollowPlayerTests.assertClose(helper, lost(before), harm * 6.0, "what the six did");
        HollowPlayerTests.assertClose(helper, lost(behind), harm, "what the last did behind");
        helper.succeed();
    }

    /** What a blow of 10 by this foe takes off this player, who is healed again. */
    private static float taken(Player player, LivingEntity foe) {
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        player.hurt(foe.damageSources().mobAttack(foe), 10.0F);
        float taken = lost(player);
        player.setHealth(player.getMaxHealth());
        return taken;
    }

    /** The arms drag their prey near and bite, which mends their bearer. With nobody there nothing is paid. */
    @GameTest(template = "field")
    public static void theArmsSeizeAndEat(GameTestHelper helper) {
        Player player = bearer(helper, DeathAspect.GREED, false);
        SoulData data = SoulLogic.get(player);
        helper.assertTrue(!AspectEvents.press(player, data, HollowPlayerTests.now(helper))
                && data.reiryoku() == data.maxReiryoku(), "it paid for nobody");
        Mob light = foe(helper, new Vec3(8.5, 2.0, 10.5)), heavy = foe(helper, new Vec3(10.5, 2.0, 10.5)),
                behind = foe(helper, new Vec3(8.5, 2.0, 1.5));
        light.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0);
        player.setHealth(10.0F);
        call(helper, player);
        ArrancarTests.tickBody(helper, player, 1);
        helper.assertTrue(light.getDeltaMovement().z < -0.5 && heavy.getDeltaMovement().z == 0.0 && lost(light) == 0.0F,
                "it was dragged " + light.getDeltaMovement() + ", the heavy one " + heavy.getDeltaMovement());
        ArrancarTests.tickBody(helper, player, 20);
        float harm = ceros(player, DeathAspect.GREED, false);
        HollowPlayerTests.assertClose(helper, lost(light), harm, "the bite");
        HollowPlayerTests.assertClose(helper, lost(heavy), harm, "the bite on the heavy one");
        helper.assertTrue(lost(behind) == 0.0F, "it seized one behind");
        HollowPlayerTests.assertClose(helper, player.getHealth(), 10.0 + 2.0 * harm * BleachConfig.get(BleachConfig.GREED_MENDS),
                "the health it was mended to");
        helper.succeed();
    }

    /** It grows into the room there is, strikes the harder the more it is hurt, and is itself again after, or sealed. */
    @GameTest(template = "field")
    public static void rageGrows(GameTestHelper helper) {
        for (boolean full : List.of(false, true)) {
            Mob foe = foe(helper, new Vec3(8.5, 2.0, 6.0));
            Player player = bearer(helper, DeathAspect.RAGE, full);
            SoulData data = SoulLogic.get(player);
            float plain = struck(player, foe);
            float stamp = ceros(player, DeathAspect.RAGE, full);
            call(helper, player);
            HollowPlayerTests.assertClose(helper, lost(foe), stamp, "the stamp");
            ArrancarTests.tickBody(helper, player, 30);
            HollowPlayerTests.assertClose(helper, player.getScale(), full ? 1.9 : 1.35, "its size");
            double blows = BleachConfig.get(BleachConfig.RAGE_BLOWS) * AspectLogic.strength(data, DeathAspect.RAGE);
            HollowPlayerTests.assertClose(helper, struck(player, foe) / plain, 1.0 + 0.25 * blows, "its blow unhurt");
            player.setHealth(player.getMaxHealth() / 2.0F);
            HollowPlayerTests.assertClose(helper, struck(player, foe) / plain, 1.0 + 0.625 * blows, "its blow half dead");
            if (full) {
                ResurreccionEvents.seal(player, data, HollowPlayerTests.now(helper));
            } else {
                HollowBody.tickBody(player, data, HollowPlayerTests.now(helper)
                        + (long) (BleachConfig.get(BleachConfig.RAGE_SECONDS) * 20.0));
            }
            HollowPlayerTests.assertClose(helper, player.getScale(), 1.0, "its size after");
            HollowPlayerTests.assertClose(helper, player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0, "its footing after");
            foe.discard();
            player.discard();
        }
        helper.succeed();
    }

    /** What a blow of 10 by this player takes off this foe. */
    private static float struck(Player player, LivingEntity foe) {
        float before = foe.getHealth();
        foe.invulnerableTime = 0;
        foe.hurt(player.damageSources().playerAttack(player), 10.0F);
        float struck = before - foe.getHealth();
        foe.setHealth(before);
        return struck;
    }
}
