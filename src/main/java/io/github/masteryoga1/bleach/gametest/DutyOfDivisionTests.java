package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Duty;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the divisions' duties: which falls of a Hollow each counts. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class DutyOfDivisionTests {
    /** High over every test about, so that nobody of theirs stands near the Hollow that falls. */
    private static final Vec3 ALOFT = new Vec3(1.5, 140.0, 1.5);

    private DutyOfDivisionTests() {
    }

    /**
     * One table of falls, each with every duty it counts for and no other: by hand, by a blade in each of its forms, by Kidō
     * and by every art there is, from before and from behind, hurt or not, by day and by night, alone and in company.
     */
    @GameTest(template = "empty")
    public static void eachDivisionJudgesAFall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Hollow hollow = ModEntities.SPIDER_HOLLOW.get().create(level);
        hollow.setPos(helper.absoluteVec(ALOFT));
        hollow.yBodyRot = 0.0F;
        Vec3 before = hollow.position().add(0.0, 0.0, 2.0);
        Player member = NamedEspadaSupport.soul(level, GameType.SURVIVAL, SoulState.SHINIGAMI, 200.0F, before,
                new ArrayList<>());
        DamageSource swing = level.damageSources().playerAttack(member);
        long hurt = level.getGameTime();
        helper.assertTrue(member.hurt(level.damageSources().magic(), 1.0F), "nothing hurt the member");

        // A blow from before by day, not ten seconds after that hurt, with nobody near: each fall below differs in one thing.
        Duty.Fall plain = new Duty.Fall(member, hollow, swing, false, hurt + 199L);
        assertCounts(helper, "to a bare hand", plain, Duty.SECOND);
        HollowTests.arm(member, Items.IRON_SWORD);
        assertCounts(helper, "to an iron sword", plain);
        member.setPos(hollow.position().add(0.0, 0.0, -2.0));
        assertCounts(helper, "to one from behind", plain, Duty.SECOND);
        member.setPos(before);
        assertCounts(helper, "to a member long unhurt", new Duty.Fall(member, hollow, swing, false, hurt + 200L), Duty.THIRD);
        assertCounts(helper, "by night", new Duty.Fall(member, hollow, swing, true, hurt + 199L), Duty.TENTH);
        Hollow there = ModEntities.SPIDER_HOLLOW.get().create(LasNochesTests.hueco(helper));
        there.setPos(hollow.position());
        there.yBodyRot = 0.0F;
        assertCounts(helper, "in Hueco Mundo", new Duty.Fall(member, there, swing, true, hurt + 199L));

        assertBlade(helper, plain, "nameless", ZanpakutoTests.asauchi(), Duty.SIXTH, Duty.ELEVENTH);
        ItemStack sealing = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZABIMARU).getMainHandItem();
        assertBlade(helper, plain, "sealed", sealing, Duty.SIXTH, Duty.ELEVENTH);
        ItemStack constant = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZANGETSU).getMainHandItem();
        for (ZanpakutoStage stage : List.of(ZanpakutoStage.SHIKAI, ZanpakutoStage.BANKAI)) {
            ZanpakutoItem.setStage(sealing, ZanpakutoTests.spirit(helper, ZanpakutoSpirits.ZABIMARU), stage);
            assertBlade(helper, plain, "in " + stage, sealing, Duty.ELEVENTH);
            ZanpakutoItem.setStage(constant, ZanpakutoTests.spirit(helper, ZanpakutoSpirits.ZANGETSU), stage);
            assertBlade(helper, plain, "constant, in " + stage, constant,
                    stage == ZanpakutoStage.SHIKAI ? new Duty[] {Duty.SIXTH, Duty.ELEVENTH} : new Duty[] {Duty.ELEVENTH});
        }

        // With a sealed blade in hand and with none, as either would count for a blow of its own.
        List<Holder<DamageType>> arts = new ArrayList<>();
        level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getTagOrEmpty(BleachTags.PURIFIES).forEach(arts::add);
        helper.assertTrue(arts.size() > 9, "the arts that purify are " + arts);
        arts.add(type(level, "cero"));
        for (Item held : List.of(ModItems.ASAUCHI.get(), Items.AIR)) {
            HollowTests.arm(member, held);
            for (Holder<DamageType> art : arts) {
                assertCounts(helper, "to " + art, new Duty.Fall(member, hollow, new DamageSource(art, member), false,
                        hurt + 199L));
            }
            assertCounts(helper, "to a Kidō", new Duty.Fall(member, hollow, new DamageSource(type(level, "hado"), member),
                    false, hurt + 199L), Duty.FIFTH);
        }

        HollowTests.arm(member, Items.IRON_SWORD);
        Entity villager = helper.spawn(EntityType.VILLAGER, ALOFT);
        assertNear(helper, plain, villager, 15.0, Duty.SEVENTH);
        assertNear(helper, plain, villager, 17.0);
        villager.discard();
        PlusSpirit plus = helper.spawn(ModEntities.PLUS.get(), ALOFT);
        assertNear(helper, plain, plus, 15.0, Duty.SEVENTH);
        plus.startDeparture(PlusSpirit.RISING);
        assertNear(helper, plain, plus, 15.0);
        plus.discard();
        ServerPlayer other = TestPlayers.join(helper, GameType.SURVIVAL, ALOFT.add(0.0, 2.0, 0.0));
        assertCounts(helper, "beside another player", plain, Duty.SEVENTH);
        HollowTests.arm(other, Items.IRON_SWORD);
        assertCounts(helper, "to that one, never hurt", new Duty.Fall(other, hollow, swing, false, hurt), Duty.THIRD);
        other.setGameMode(GameType.SPECTATOR);
        assertCounts(helper, "beside a spectator", plain);
        helper.succeed();
    }

    private static Holder<DamageType> type(ServerLevel level, String id) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id(id)));
    }

    /** Asserts that a Hollow that fell so counts for just these duties, in the order of their divisions. */
    private static void assertCounts(GameTestHelper helper, String how, Duty.Fall fall, Duty... duties) {
        List<Duty> counts = Stream.of(Duty.values()).filter(duty -> duty.judge(fall)).toList();
        helper.assertTrue(counts.equals(List.of(duties)), "a Hollow that falls " + how + " counts for " + counts + ", not "
                + List.of(duties));
    }

    /** The same of this fall with this blade in the member's hand. */
    private static void assertBlade(GameTestHelper helper, Duty.Fall fall, String form, ItemStack blade, Duty... duties) {
        fall.member().setItemInHand(InteractionHand.MAIN_HAND, blade);
        assertCounts(helper, "to a blade that is " + form, fall, duties);
    }

    /** The same of this fall with this one so many blocks above the Hollow, and so in the same chunk. */
    private static void assertNear(GameTestHelper helper, Duty.Fall fall, Entity one, double off, Duty... duties) {
        one.setPos(fall.hollow().position().add(0.0, off, 0.0));
        assertCounts(helper, off + " blocks from " + one, fall, duties);
    }
}
