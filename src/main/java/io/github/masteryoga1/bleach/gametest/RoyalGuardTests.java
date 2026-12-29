package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.RoyalGuard;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ReiokyuTravel;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import io.github.masteryoga1.bleach.world.ReiokyuPlan.Island;
import io.github.masteryoga1.bleach.world.RoyalKeeper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The five of the Royal Guard: who a summon brings, what they say, where they stand, and what their palaces do for a soul. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class RoyalGuardTests {
    private RoyalGuardTests() {
    }

    /** Each number brings its own Guard, bare of the garb other Shinigami wear, whom nothing harms, with words for every kind of soul. */
    @GameTest(template = "empty")
    public static void aSummonNamesTheGuard(GameTestHelper helper) {
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        for (RoyalGuard.Person person : RoyalGuard.Person.values()) {
            GateTests.run(helper.getLevel().getServer().createCommandSourceStack().withPosition(at),
                    "summon bleach:royal_guard ~ ~ ~ {Person:" + person.ordinal() + "}");
            List<RoyalGuard> come = helper.getLevel().getEntitiesOfClass(RoyalGuard.class, new AABB(at, at).inflate(0.5));
            try {
                helper.assertTrue(come.size() == 1 && come.getFirst().person() == person, person + " brought " + come);
                RoyalGuard guard = come.getFirst();
                helper.assertTrue(Language.getInstance().has("entity.bleach.royal_guard." + person.key())
                        && guard.saveWithoutId(new CompoundTag()).getInt("Person") == person.ordinal(), person + " has no name or is not kept");
                helper.assertTrue(guard.isInvulnerable() && !guard.hurt(helper.getLevel().damageSources().generic(), 5.0F) && !guard.canBeSeenAsEnemy()
                        && guard.getArmorCoverPercentage() == 0.0F && SoulKind.of(guard) == SoulKind.SHINIGAMI, person + " can be harmed, or wears something");
                for (SoulState state : SoulState.values()) {
                    SoulData soul = new SoulData();
                    SoulLogic.initialize(soul);
                    SoulLogic.changeState(soul, state);
                    String key = guard.speechKey(DialogueView.ROYAL, soul);
                    helper.assertTrue(guard.viewFor(soul, 0L) == DialogueView.ROYAL && Language.getInstance().has(key), key + " has no words");
                }
            } finally {
                QuincyArtsTests.discardAll(come);
            }
        }
        helper.succeed();
    }

    /** Each stands at its place while that is loaded, one of each; a carpet or a block set there lifts it, and one that is gone is made anew. */
    @GameTest(template = "field", timeoutTicks = 1200)
    public static void eachStandsInItsPalace(GameTestHelper helper) {
        ServerLevel palace = ReiokyuTests.palace(helper);
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        List<RoyalGuard> kept = new ArrayList<>();
        helper.startSequence().thenExecuteAfter(5, () -> helper.assertTrue(ReiokyuTravel.enter(soul), "the soul was not sent"))
                .thenWaitUntil(() -> GateTests.patiently(helper, ticking(palace), "the Guards' places never tick")).thenExecute(() -> {
            for (RoyalGuard.Person person : RoyalGuard.Person.values()) {
                RoyalGuard guard = RoyalKeeper.keep(palace, person);
                helper.assertTrue(guard != null && guard.person() == person && guard.position().closerThan(RoyalKeeper.post(person), 0.1)
                        && guard.getYRot() == RoyalKeeper.yaw(person), person + " stands at " + (guard == null ? null : guard.position()));
                helper.assertTrue(RoyalKeeper.keep(palace, person) == guard, person + " was made twice");
                kept.add(guard);
            }
        }).thenExecuteAfter(5, () -> {
            for (RoyalGuard guard : kept) {
                helper.assertTrue(guard.isAlive() && palace.getEntity(RoyalKeeper.id(guard.person())) == guard
                        && guard.position().closerThan(RoyalKeeper.post(guard.person()), 0.1), guard.person() + " went to " + guard.position());
            }
            RoyalGuard ichibe = kept.getLast();
            helper.assertTrue(ichibe.getBbHeight() > 2.3F, "Ichibē is " + ichibe.getBbHeight() + " high");
            BlockPos seat = ReiokyuPlan.SEATS.get(Island.ICHIBE);
            palace.setBlockAndUpdate(seat, Blocks.STONE.defaultBlockState());
            helper.assertTrue(RoyalKeeper.keep(palace, RoyalGuard.Person.ICHIBE) == ichibe && ichibe.getY() == seat.getY() + 1.0, "with a block at his place he is at " + ichibe.position());
            palace.setBlockAndUpdate(seat, Blocks.AIR.defaultBlockState());
            helper.assertTrue(RoyalKeeper.keep(palace, RoyalGuard.Person.ICHIBE) == ichibe && ichibe.getY() == seat.getY(), "he did not come down again");
            palace.setBlockAndUpdate(seat, Blocks.WATER.defaultBlockState());
            palace.setBlockAndUpdate(seat.above(2), Blocks.STONE.defaultBlockState());
            helper.assertTrue(RoyalKeeper.keep(palace, RoyalGuard.Person.ICHIBE) == ichibe && ichibe.isAlive(), "water at his feet sent him away");
            ichibe.discard();
        }).thenExecuteAfter(2, () -> {
            RoyalGuard anew = RoyalKeeper.keep(palace, RoyalGuard.Person.ICHIBE);
            BlockPos seat = ReiokyuPlan.SEATS.get(Island.ICHIBE);
            palace.setBlockAndUpdate(seat.above(2), Blocks.AIR.defaultBlockState());
            palace.setBlockAndUpdate(seat, Blocks.AIR.defaultBlockState());
            helper.assertTrue(anew != null && anew != kept.getLast(), "he was not made anew, with water at his place");
            QuincyArtsTests.discardAll(kept);
            anew.discard();
        }).thenSucceed();
    }

    private static boolean ticking(ServerLevel palace) {
        boolean ticks = true;
        for (BlockPos seat : ReiokyuPlan.SEATS.values()) {
            palace.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(seat), 3, seat);
            ticks &= palace.isPositionEntityTicking(seat) && palace.areEntitiesLoaded(ChunkPos.asLong(seat));
        }
        return ticks;
    }

    /** The white spring mends a soul and draws its ills out; the red one fills its reiryoku; on dry ground by them nothing does. */
    @GameTest(template = "field", timeoutTicks = 1200)
    public static void theSpringsHeal(GameTestHelper helper) {
        ServerLevel palace = ReiokyuTests.palace(helper);
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        SoulData data = SoulLogic.get(soul);
        BlockPos white = Island.KIRINDEN.place(ReiokyuPlan.WHITE_SPRING.x(), -1, ReiokyuPlan.WHITE_SPRING.z()),
                red = Island.KIRINDEN.place(ReiokyuPlan.BLOOD_SPRING.x(), -1, ReiokyuPlan.BLOOD_SPRING.z());
        helper.startSequence().thenExecuteAfter(5, () -> {
            helper.assertTrue(ReiokyuTravel.enter(soul), "the soul was not sent");
            put(soul, white);
        }).thenWaitUntil(() -> GateTests.patiently(helper, palace.isPositionEntityTicking(white) && soul.isInWater(), "the soul is not in the white spring")).thenExecute(() -> {
            soul.setHealth(4.0F);
            soul.addEffect(new MobEffectInstance(MobEffects.POISON, 20000));
            soul.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20000));
            data.setQuincy(data.quincy().withPoison(5.0F));
            data.setMaxReiryoku(1000.0F);
            data.setReiryoku(0.0F);
            data.setReiatsuReleased(true);
        }).thenExecuteAfter(45, () -> {
            helper.assertTrue(!soul.hasEffect(MobEffects.POISON) && !soul.hasEffect(MobEffects.WEAKNESS) && data.quincy().poison() == 0.0F
                    && soul.hasEffect(MobEffects.REGENERATION) && soul.getHealth() > 4.0F, "the white spring left " + soul.getActiveEffects() + " on it");
            helper.assertTrue(data.reiryoku() < 100.0F, "the white spring gave it " + data.reiryoku() + " reiryoku");
            put(soul, red);
        }).thenWaitUntil(() -> GateTests.patiently(helper, data.reiryoku() >= 400.0F, "the red spring gave it only " + data.reiryoku())).thenExecute(() -> {
            data.setReiryoku(0.0F);
            put(soul, Island.KIRINDEN.place(0, 0, 14));
        }).thenExecuteAfter(25, () ->
            helper.assertTrue(data.reiryoku() < 40.0F, "on dry ground it was given " + data.reiryoku())
        ).thenSucceed();
    }

    private static void put(ServerPlayer soul, BlockPos at) {
        soul.connection.teleport(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        soul.serverLevel().getChunkSource().move(soul);
    }

    /** About Ichibē's dojo all training counts for more, and nowhere else, on his mountain's foot neither. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void trainingByTheDojoCountsTwice(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        SoulData data = SoulLogic.get(soul);
        BlockPos dojo = ReiokyuPlan.SEATS.get(Island.ICHIBE);
        helper.startSequence().thenExecuteAfter(5, () -> {
            helper.assertTrue(trained(soul, data) == 6, "in the field six points were " + trained(soul, data));
            helper.assertTrue(ReiokyuTravel.enter(soul), "the soul was not sent");
            helper.assertTrue(trained(soul, data) == 6, "on the approach they were not six");
            soul.moveTo(dojo.getX() + 6.5, dojo.getY(), dojo.getZ() + 0.5);
            helper.assertTrue(trained(soul, data) == (int) Math.round(6 * BleachConfig.get(BleachConfig.DOJO_TRAINING)), "by the dojo they were " + trained(soul, data));
            soul.moveTo(dojo.getX() + 6.5, Island.ICHIBE.y, dojo.getZ() + 40.5);
            helper.assertTrue(trained(soul, data) == 6, "at the foot of the mountain they were not six");
        }).thenSucceed();
    }

    /** What six points of Kidō come to where this soul stands. */
    private static int trained(ServerPlayer soul, SoulData data) {
        data.setLevel(Stat.KIDO, 5);
        int before = data.xp(Stat.KIDO);
        SoulLogic.addStatXp(soul, data, Stat.KIDO, 6);
        return data.xp(Stat.KIDO) - before;
    }
}
