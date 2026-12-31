package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.BazzB;
import io.github.masteryoga1.bleach.entity.Grimmjow;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.friends.TookPart;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.DevourLogic;
import io.github.masteryoga1.bleach.soul.HuntRecord;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the credit shared by all who had a part in bringing a spirit down ({@link TookPart}). */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class TookPartTests {
    /** By when a joined player can be hurt ({@code ServerPlayer.spawnInvulnerableTime}). */
    private static final int HURTS_FROM = 62;

    private TookPartTests() {
    }

    private static HuntRecord hunt(ServerPlayer soul) {
        return SoulLogic.get(soul).hunt();
    }

    private static Hollow spider(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(ModEntities.SPIDER_HOLLOW.get(), new Vec3(10.5, 2.0, 10.5));
    }

    /** A blow of this soul's, past the last blow's immunity. */
    private static void strike(LivingEntity body, ServerPlayer by, float amount) {
        body.invulnerableTime = 0;
        body.hurt(by.damageSources().playerAttack(by), amount);
    }

    /**
     * A Hollow counts for whoever struck it, friend or stranger, each by its own kind, and for a friend who stood in its blows;
     * not for a friend who did nothing, nor for a stranger it struck. With the setting off it is the last one's alone.
     */
    @GameTest(template = "field", timeoutTicks = 160)
    public static void aHollowIsSharedByWhoFoughtIt(GameTestHelper helper) {
        ServerPlayer killer = FriendsTests.soul(helper, 4.5, 4.5), human = FriendsTests.soul(helper, 6.5, 4.5), shield = FriendsTests.soul(helper, 8.5, 4.5),
                idle = FriendsTests.soul(helper, 10.5, 4.5), bitten = FriendsTests.soul(helper, 12.5, 4.5), striker = FriendsTests.soul(helper, 14.5, 4.5);
        HollowTests.arm(killer, ModItems.ASAUCHI.get());
        human.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 900.0F));
        FriendsTests.team(helper, killer, shield, idle);
        helper.runAfterDelay(HURTS_FROM, () -> {
            Hollow hollow = spider(helper);
            float before = SoulLogic.get(striker).maxReiryoku();
            strike(hollow, striker, 1.0F);
            strike(hollow, human, 1.0F);
            helper.assertTrue(shield.hurt(hollow.damageSources().mobAttack(hollow), 2.0F) && bitten.hurt(hollow.damageSources().mobAttack(hollow), 2.0F), "nobody bitten");
            strike(hollow, killer, 1000.0F);
            helper.assertTrue(hunt(killer).purified() == 1 && hunt(striker).purified() == 1 && hunt(shield).purified() == 1, "whom does it count for?");
            helper.assertTrue(hunt(human).slain() == 1 && hunt(human).purified() == 0, "a Human purified it");
            helper.assertTrue(hunt(idle).purified() + hunt(bitten).purified() + hunt(idle).slain() + hunt(bitten).slain() == 0, "it counts for one who did nothing");
            helper.assertTrue(SoulLogic.get(striker).maxReiryoku() > before && striker.totalExperience == killer.totalExperience && DangaiTests.earned(striker, Milestones.PURIFIED)
                    && TestPlayers.actionBar(striker).toString().contains("message.bleach.friends.helped"), "what did a helper get?");
            KidoTests.withConfig(BleachConfig.FRIENDS_SHARED_DEEDS, false, () -> {
                Hollow second = spider(helper);
                strike(second, striker, 1.0F);
                strike(second, killer, 1000.0F);
            });
            helper.assertTrue(hunt(killer).purified() == 2 && hunt(striker).purified() == 1, "shared, though not to be");
            // Devoured by another, it is the meal of that one, and slain by whoever had worn it down.
            Hollow third = spider(helper);
            strike(third, striker, 1.0F);
            third.invulnerableTime = 0;
            third.hurt(DevourLogic.source(helper.getLevel(), idle), DevourLogic.killingBlow(third));
            helper.assertTrue(!third.isAlive() && hunt(striker).slain() == 1 && hunt(idle).slain() == 0, "whose is a devoured one?");
            helper.succeed();
        });
    }

    /** Who heals a friend in a fight has a part in it, as long as it is fresh; and so has who struck an Arrancar or a knight before another felled it. */
    @GameTest(template = "field")
    public static void aHealerAndAStrikerShareAnyFoe(GameTestHelper helper) {
        ServerPlayer killer = FriendsTests.soul(helper, 4.5, 4.5), healer = FriendsTests.soul(helper, 6.5, 4.5), stranger = FriendsTests.soul(helper, 8.5, 4.5);
        FriendsTests.team(helper, killer, healer);
        TookPart.healed(killer, healer);
        TookPart.healed(killer, stranger);
        Hollow hollow = spider(helper);
        helper.assertTrue(TookPart.others(hollow, killer).equals(List.of(healer)), "who had a part? " + TookPart.others(hollow, killer));
        hollow.discard();
        ArrancarNpc numero = NamedEspadaTests.numero(helper, 10, 2, 10);
        BazzB knight = SternritterTests.knight(helper, ModEntities.BAZZ_B.get(), new Vec3(12.5, 2.0, 12.5));
        for (LivingEntity foe : List.of(numero, knight)) {
            strike(foe, stranger, 1.0F);
            foe.setHealth(0.0F);
            foe.die(killer.damageSources().playerAttack(killer));
        }
        for (ServerPlayer soul : List.of(killer, healer, stranger)) {
            helper.assertTrue(hunt(soul).slain() == 1 && DangaiTests.earned(soul, Milestones.ARRANCAR_SLAIN) && DangaiTests.earned(soul, knight.milestone()), "not shared with " + soul + ": " + hunt(soul).slain());
        }
        numero.discard();
        knight.discard();
        helper.succeed();
    }

    /** An Espada's fall counts for a friend who healed the one that felled him, and for one who bound him; no seat is offered to a friend for that. */
    @GameTest(template = "field")
    public static void anEspadasFallCountsForAHealer(GameTestHelper helper) {
        ServerPlayer killer = FriendsTests.soul(helper, 4.5, 4.5), healer = FriendsTests.soul(helper, 6.5, 4.5), idle = FriendsTests.soul(helper, 8.5, 4.5),
                binder = FriendsTests.soul(helper, 4.5, 8.5);
        FriendsTests.team(helper, killer, healer, idle);
        Grimmjow grimmjow = NamedEspadaSupport.espada(helper, ModEntities.GRIMMJOW.get(), 10, 2, 10);
        TookPart.healed(killer, healer);
        TookPart.struck(grimmjow, binder);
        float before = SoulLogic.get(healer).maxReiryoku();
        helper.assertTrue(NamedEspadaSupport.fell(grimmjow, killer.damageSources().playerAttack(killer)) && grimmjow.isBeaten(), "he still stands");
        helper.assertTrue(DangaiTests.earned(binder, Milestones.GRIMMJOW), "it is not his who bound him");
        helper.assertTrue(DangaiTests.earned(killer, Milestones.GRIMMJOW) && DangaiTests.earned(healer, Milestones.GRIMMJOW) && !DangaiTests.earned(idle, Milestones.GRIMMJOW), "whose is his fall?");
        helper.assertTrue(SoulLogic.get(healer).maxReiryoku() > before && Friends.mates(killer).size() == 2, "the healer has not grown");
        grimmjow.discard();
        helper.succeed();
    }
}
