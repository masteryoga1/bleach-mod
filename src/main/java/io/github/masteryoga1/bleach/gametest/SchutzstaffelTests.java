package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Gerard;
import io.github.masteryoga1.bleach.entity.LilleBarro;
import io.github.masteryoga1.bleach.entity.NerveKnot;
import io.github.masteryoga1.bleach.entity.Pernida;
import io.github.masteryoga1.bleach.entity.PernidaFinger;
import io.github.masteryoga1.bleach.entity.PernidaThrall;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SilbernPlan;
import io.github.masteryoga1.bleach.world.SternritterKeeper;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The emperor's own guard, the Schutzstaffel. What they share with the other Sternritter is {@link SternritterTests}'. Lille's
 * shots reach the fields of other tests, so each of his has the run of them alone.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SchutzstaffelTests {
    private static final Vec3 HERE = new Vec3(7.5, 2.0, 3.5);
    private static final int THEN = TogabitoTests.HURTABLE;

    private SchutzstaffelTests() {
    }

    // ---- Lille Barro ----

    /** Neither a wall nor a shield long raised stops his shot; who stands off its line, or is no enemy, is not struck. */
    @GameTest(template = "field", batch = "lille_1", timeoutTicks = 200)
    public static void lillesShotGoesThroughWallsAndShields(GameTestHelper helper) {
        LilleBarro lille = SternritterTests.knight(helper, ModEntities.LILLE_BARRO.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 10.5));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(7.5, 2.0, 8.5));
        for (BlockPos pos : BlockPos.betweenClosed(5, 2, 6, 10, 4, 6)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        var level = helper.getLevel();
        helper.runAtTickTime(THEN - 20, () -> {
            soul.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            face(soul, 180.0F);
            soul.startUsingItem(InteractionHand.OFF_HAND);
        });
        helper.runAtTickTime(THEN, () -> {
            lille.setTarget(soul);
            lille.begin(LilleBarro.X_AXIS);
            Vec3 chest = lille.position().add(0.0, 1.3, 0.0), along = soul.getBoundingBox().getCenter().subtract(chest).normalize();
            helper.assertTrue(soul.isBlocking() && lille.pierce(level, chest, along, 1.0, LilleBarro.SHOT_WIDTH).equals(List.of(soul))
                    && soul.getHealth() < soul.getMaxHealth() && cow.getHealth() == cow.getMaxHealth(),
                    "his shot did not go through a wall and a shield, or struck a cow: " + soul.getHealth());
            helper.assertTrue(helper.getBlockState(new BlockPos(7, 3, 6)).is(Blocks.STONE), "it broke the wall");
            SternritterTests.heal(soul);
            soul.setPos(soul.position().add(1.5, 0.0, 0.0));
            helper.assertTrue(lille.pierce(level, chest, along, 1.0, LilleBarro.SHOT_WIDTH).isEmpty(), "his shot struck one beside it");
            helper.assertTrue(lille.pierce(level, chest, along, 1.0, LilleBarro.TROMPETE_WIDTH).equals(List.of(soul)),
                    "the Trompete is no wider than a shot");
            soul.stopUsingItem();
            SternritterTests.heal(soul);
            lille.setNoAi(false);
            lille.begin(null);
        });
        // He sees nobody, and begins all the same.
        helper.runAtTickTime(THEN + 4, () -> {
            helper.assertTrue(!lille.hasLineOfSight(soul) && lille.art() == LilleBarro.X_AXIS, "a wall hides one from him: " + lille.art());
            helper.succeed();
        });
    }

    /** Hurt enough he opens his left eye for a moment, twice: nothing harms him but as he shoots. */
    @GameTest(template = "field", batch = "lille_2", timeoutTicks = 300)
    public static void everythingPassesThroughLilleWithHisEyeOpen(GameTestHelper helper) {
        LilleBarro lille = SternritterTests.knight(helper, ModEntities.LILLE_BARRO.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 10.5));
        var level = helper.getLevel();
        helper.runAtTickTime(THEN, () -> {
            helper.assertTrue(!lille.passes() && lille.hurt(level.damageSources().playerAttack(soul), 5.0F), "nothing harms him");
            lille.setHealth(lille.getMaxHealth() * 0.8F);
            lille.setNoAi(false);
        });
        helper.runAtTickTime(THEN + 2, () -> {
            lille.setNoAi(true);
            lille.begin(null);
            lille.invulnerableTime = 0;
            float had = lille.getHealth();
            helper.assertTrue(lille.eyeOpen() && lille.passes() && !lille.hurt(level.damageSources().playerAttack(soul), 20.0F)
                    && lille.getHealth() == had && !SpiritProjectiles.mayStrike(soul, lille) && !lille.canBeHitByProjectile(),
                    "his eye is open, and something harms him");
            lille.setTarget(soul);
            lille.begin(LilleBarro.X_AXIS);
            helper.assertTrue(lille.passes(), "he can be struck as he begins to aim");
        });
        helper.runAtTickTime(THEN + 2 + LilleBarro.X_AXIS.tell() - 4, () -> {
            helper.assertTrue(!lille.passes() && lille.hurt(level.damageSources().playerAttack(soul), 5.0F), "he cannot be struck as he shoots");
            lille.begin(null);
            lille.setNoAi(false);
            lille.setTarget(null);
            soul.teleportTo(soul.getX(), soul.getY() + 60.0, soul.getZ());
        });
        helper.runAtTickTime(THEN + 110, () -> {
            helper.assertTrue(!lille.eyeOpen(), "his eye stays open");
            lille.setReleased(true);
            helper.assertTrue(lille.eyeOpen() && lille.passes(), "in his Vollständig his eye is shut");
            lille.addEffect(new MobEffectInstance(ModEffects.BAKUDO_BOUND, 100));
            helper.assertFalse(lille.passes(), "a bind does not hold him");
            helper.succeed();
        });
    }

    /** A shield raised, or a blade swung, just as his light comes throws it back; those behind are sheltered, and he is dazed. */
    @GameTest(template = "field", batch = "lille_3", timeoutTicks = 300)
    public static void lillesLightIsThrownBack(GameTestHelper helper) {
        LilleBarro lille = SternritterTests.knight(helper, ModEntities.LILLE_BARRO.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 9.5));
        ServerPlayer behind = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 12.5));
        int shot = THEN + LilleBarro.X_AXIS.tell(), again = shot + LilleBarro.DAZED.ticks() + 10;
        helper.runAtTickTime(THEN, () -> {
            soul.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            face(soul, 180.0F);
            aims(lille, soul);
        });
        helper.runAtTickTime(shot - 5, () -> soul.startUsingItem(InteractionHand.OFF_HAND));
        helper.runAtTickTime(shot + 2, () -> {
            helper.assertTrue(lille.art() == LilleBarro.DAZED && lille.getHealth() < lille.getMaxHealth()
                    && soul.getHealth() == soul.getMaxHealth() && behind.getHealth() == behind.getMaxHealth(),
                    "a shield did not throw his light back: " + lille.art() + ", he has " + lille.getHealth() + ", " + soul.getHealth()
                            + " and " + behind.getHealth());
            soul.stopUsingItem();
            soul.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            soul.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            lille.setHealth(lille.getMaxHealth());
        });
        // It need not be his foe who does it.
        helper.runAtTickTime(again, () -> {
            lille.setPos(helper.absoluteVec(HERE));
            aims(lille, behind);
        });
        helper.runAtTickTime(again + LilleBarro.X_AXIS.tell() - 4, () -> soul.swing(InteractionHand.MAIN_HAND));
        helper.runAtTickTime(again + LilleBarro.X_AXIS.tell() + 2, () -> {
            helper.assertTrue(lille.art() == LilleBarro.DAZED && lille.getHealth() < lille.getMaxHealth() && soul.getHealth() == soul.getMaxHealth(),
                    "a blade did not throw his light back: " + lille.art() + ", " + soul.getHealth());
            helper.succeed();
        });
    }

    /** Three shots running are each aimed anew, and each stands still before it comes. */
    @GameTest(template = "field", batch = "lille_5", timeoutTicks = 200)
    public static void lillesThreeShotsCanBeSteppedOutOf(GameTestHelper helper) {
        LilleBarro lille = SternritterTests.knight(helper, ModEntities.LILLE_BARRO.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 11.5));
        float[] had = {0.0F};
        int first = THEN + LilleBarro.THRICE.tell(), every = LilleBarro.THRICE.every();
        helper.runAtTickTime(THEN, () -> {
            lille.setNoAi(false);
            lille.setTarget(soul);
            lille.begin(LilleBarro.THRICE);
        });
        for (int i = 1; i < LilleBarro.THRICE.times(); i++) {
            double aside = i % 2 == 1 ? 3.0 : -3.0;
            boolean last = i == LilleBarro.THRICE.times() - 1;
            helper.runAtTickTime(first + every * i - 4, () -> {
                had[0] = soul.getHealth();
                helper.assertTrue(last || had[0] < soul.getMaxHealth(), "the first shot missed one that stood still");
                soul.setPos(soul.position().add(aside, 0.0, 0.0));
            });
            helper.runAtTickTime(first + every * i + 3, () -> {
                helper.assertTrue(soul.getHealth() >= had[0], "a shot followed one that stepped off its line");
                if (last) {
                    helper.succeed();
                }
            });
        }
    }

    private static void aims(LilleBarro lille, ServerPlayer soul) {
        lille.setNoAi(false);
        lille.setTarget(soul);
        lille.begin(LilleBarro.X_AXIS);
    }

    /** Each shot of his wings goes where his foe was: who stands still takes them all, who goes on takes none. */
    @GameTest(template = "field", batch = "lille_4", timeoutTicks = 200)
    public static void lillesWingsStrikeWhoStandsStill(GameTestHelper helper) {
        LilleBarro lille = SternritterTests.knight(helper, ModEntities.LILLE_BARRO.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 10.5));
        float[] lost = {0.0F};
        helper.runAtTickTime(THEN, () -> {
            lille.setReleased(true);
            lille.setNoAi(false);
            lille.setTarget(soul);
            lille.begin(LilleBarro.WINGS);
        });
        helper.runAtTickTime(THEN + LilleBarro.WINGS.ticks() - 4, () -> {
            lost[0] = soul.getMaxHealth() - soul.getHealth();
            helper.assertTrue(lost[0] > 40.0F, "eight shots took " + lost[0]);
            lille.setNoAi(true);
            lille.begin(null);
            helper.succeed();
        });
    }

    /** At home he stands on the keep's top floor, and never leaves it: fallen from it, he is back at once, his foe still his foe. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void lilleKeepsTheTopFloor(GameTestHelper helper) {
        ServerLevel shadow = helper.getLevel().getServer().getLevel(BleachWorlds.SCHATTEN_BEREICH);
        SternritterKeeper keeper = SternritterKeeper.all().stream().filter(each -> each.id().equals("lille_barro")).findFirst().orElseThrow();
        Vec3 post = keeper.post();
        for (int x = -1; x <= 0; x++) {
            ShakonmakuTests.hold(helper, shadow, x, -1);
            ShakonmakuTests.hold(helper, shadow, x, 0);
        }
        ServerPlayer soul = ShakonmakuTests.soulAt(helper, shadow, GameType.SURVIVAL, post.add(0.0, 0.0, 30.0));
        soul.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2000, 4));
        LilleBarro[] body = {null};
        helper.startSequence()
                .thenWaitUntil(() -> {
                    body[0] = body[0] == null ? (LilleBarro) keeper.keep(shadow) : body[0];
                    GateTests.patiently(helper, body[0] != null, "nobody was set down on the top floor");
                })
                .thenExecute(() -> {
                    helper.assertTrue(keeper.home() == SilbernPlan.TOP_FLOOR && shadow.noCollision(body[0])
                            && shadow.getBlockState(BlockPos.containing(post.x - 0.5, post.y - 1.0, post.z - 0.5)).isSolid(), "he stands on nothing");
                    body[0].setTarget(soul);
                    body[0].teleportTo(0.0, post.y - 10.0, 0.0);
                    helper.assertFalse(keeper.home().holds(body[0].position()), "ten blocks under it is still his room");
                })
                .thenWaitUntil(() -> helper.assertTrue(keeper.home().holds(body[0].position()), "he fell, and did not come back"))
                .thenExecute(() -> {
                    helper.assertTrue(body[0].getTarget() == soul, "he fell, and forgot his foe");
                    body[0].discard();
                })
                .thenSucceed();
    }

    // ---- Pernida ----

    /** Its nerves run along the ground, and strike whoever stands there; who is over the ground is not struck. */
    @GameTest(template = "field", batch = "pernida_1", timeoutTicks = 200)
    public static void pernidasNervesRunAlongTheGround(GameTestHelper helper) {
        Pernida pernida = SternritterTests.knight(helper, ModEntities.PERNIDA.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 9.5));
        ServerPlayer over = SternritterTests.hardy(helper, new Vec3(7.5, 2.8, 11.5));
        over.setNoGravity(true);
        helper.runAtTickTime(THEN, () -> {
            pernida.setNoAi(false);
            pernida.setTarget(soul);
            pernida.begin(Pernida.NERVES);
        });
        helper.runAtTickTime(THEN + Pernida.NERVES.tell() + 2, () -> {
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth() && over.getHealth() == over.getMaxHealth(),
                    "its nerves took " + (soul.getMaxHealth() - soul.getHealth()) + " and " + (over.getMaxHealth() - over.getHealth()));
            helper.succeed();
        });
    }

    /** A nerve that meets its foe ties a knot in it, which jerks and in the end crushes it; cut, it is over. */
    @GameTest(template = "field", batch = "pernida_2", timeoutTicks = 500)
    public static void pernidasKnotCrushesUnlessItIsCut(GameTestHelper helper) {
        Pernida pernida = SternritterTests.knight(helper, ModEntities.PERNIDA.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 9.5));
        int tied = THEN + Pernida.SEIZE.tell() + 1, again = tied + 80, crushed = again + Pernida.SEIZE.tell() + NerveKnot.HOLDS;
        float[] had = {0.0F};
        helper.runAtTickTime(THEN, () -> seizes(pernida, soul));
        helper.runAtTickTime(tied + 1, () -> pernida.setNoAi(true));
        helper.runAtTickTime(tied + 20, () -> {
            NerveKnot knot = knot(pernida);
            helper.assertTrue(knot != null && knot.held() == soul && soul.getMaxHealth() - soul.getHealth() > 3.0F, "it tied no knot in its foe: " + knot + ", " + soul.getHealth());
            helper.assertTrue(knot.hurt(helper.getLevel().damageSources().playerAttack(soul), 400.0F) && !knot.isAlive(), "the knot cannot be cut");
            had[0] = soul.getHealth();
        });
        helper.runAtTickTime(again, () -> {
            helper.assertTrue(soul.getHealth() >= had[0] && knot(pernida) == null, "the knot was cut, and its foe is still bent: " + soul.getHealth() + " of " + had[0] + ", " + knot(pernida));
            soul.teleportTo(helper.absoluteVec(HERE).x, soul.getY(), helper.absoluteVec(HERE).z + 6.0);
            seizes(pernida, soul);
        });
        helper.runAtTickTime(again + Pernida.SEIZE.tell() + 2, () -> pernida.setNoAi(true));
        helper.runAtTickTime(crushed - 6, () -> {
            helper.assertTrue(knot(pernida) != null, "the knot is gone too soon");
            had[0] = soul.getHealth();
        });
        helper.runAtTickTime(crushed + 6, () -> {
            helper.assertTrue(knot(pernida) == null && had[0] - soul.getHealth() > 15.0F, "it did not crush its foe: " + (had[0] - soul.getHealth()));
            helper.succeed();
        });
    }

    private static void seizes(Pernida pernida, ServerPlayer soul) {
        pernida.setNoAi(false);
        pernida.setTarget(soul);
        pernida.begin(Pernida.SEIZE);
    }

    @Nullable
    private static NerveKnot knot(Pernida pernida) {
        return pernida.level().getEntitiesOfClass(NerveKnot.class, pernida.getBoundingBox().inflate(24.0)).stream().findFirst().orElse(null);
    }

    /** From three quarters of its health on it is a great hand, which loses a finger at a time; one that comes back mends it. */
    @GameTest(template = "field", batch = "pernida_3", timeoutTicks = 300)
    public static void pernidaIsAHandThatLosesItsFingers(GameTestHelper helper) {
        Pernida pernida = SternritterTests.knight(helper, ModEntities.PERNIDA.get(), HERE);
        int bared = THEN + Pernida.RELEASE.ticks() + 4;
        helper.runAtTickTime(THEN, () -> {
            pernida.setNoAi(false);
            pernida.setHealth(pernida.getMaxHealth() * 0.74F);
        });
        helper.runAtTickTime(bared, () -> {
            helper.assertTrue(pernida.released() && pernida.getBbHeight() > 2.5F && pernida.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                    && pernida.fingers() == Pernida.FINGERS, "it is not the hand: " + pernida.getBbHeight() + ", " + pernida.fingers());
            pernida.setHealth(pernida.getMaxHealth() * 0.5F);
        });
        helper.runAtTickTime(bared + 3, () -> {
            List<PernidaFinger> fingers = pernida.level().getEntitiesOfClass(PernidaFinger.class, pernida.getBoundingBox().inflate(6.0));
            helper.assertTrue(fingers.size() == 1 && pernida.fingers() == Pernida.FINGERS - 1, "it lost " + fingers.size() + " fingers");
            // Too far off, it goes back at once.
            fingers.getFirst().setPos(pernida.position().add(0.0, 45.0, 0.0));
        });
        helper.runAtTickTime(bared + 6, () -> {
            helper.assertTrue(pernida.fingers() == Pernida.FINGERS && pernida.getHealth() > pernida.getMaxHealth() * 0.55F,
                    "its finger did not grow back: " + pernida.fingers() + ", " + pernida.getHealth());
            PernidaFinger another = pernida.shed(helper.getLevel());
            helper.assertTrue(another != null && another.isAlive(), "it lost no other finger");
            pernida.discard();
        });
        helper.runAtTickTime(bared + 10, () -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(PernidaThrall.class, helper.getBounds().inflate(50.0)).isEmpty(), "what is its own outlives it");
            helper.succeed();
        });
    }

    /** A potion that heals harms it, the more so the first time, and it writhes. */
    @GameTest(template = "field", batch = "pernida_4", timeoutTicks = 200)
    public static void pernidaCannotStopHealing(GameTestHelper helper) {
        Pernida pernida = SternritterTests.knight(helper, ModEntities.PERNIDA.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 9.5));
        helper.runAtTickTime(THEN, () -> {
            ThrownPotion potion = new ThrownPotion(helper.getLevel(), soul);
            MobEffects.HEAL.value().applyInstantenousEffect(potion, soul, pernida, 0, 1.0);
            float lost = pernida.getMaxHealth() - pernida.getHealth();
            helper.assertTrue(lost > pernida.getMaxHealth() * 0.1F && lost < pernida.getMaxHealth() * 0.14F && pernida.art() == Pernida.CONVULSES,
                    "healing took " + lost + ", " + pernida.art());
            pernida.invulnerableTime = 0;
            MobEffects.HEAL.value().applyInstantenousEffect(potion, soul, pernida, 0, 1.0);
            helper.assertTrue(pernida.getMaxHealth() - pernida.getHealth() < lost + 8.0F, "it bursts again at once");
            helper.succeed();
        });
    }

    // ---- Gerard ----

    /** Felled, he gets up again a giant, and again, in his Vollständig; the third time he falls. */
    @GameTest(template = "field", batch = "gerard_1", timeoutTicks = 400)
    public static void gerardFallsOnlyTheThirdTime(GameTestHelper helper) {
        Gerard gerard = SternritterTests.knight(helper, ModEntities.GERARD.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 12.5));
        int up = THEN + Gerard.MIRACLE.ticks() + 3, last = up + Gerard.MIRACLE.ticks() + Gerard.RELEASE.ticks() + 6;
        helper.runAtTickTime(THEN, () -> {
            gerard.setNoAi(false);
            falls(helper, gerard, soul, 1);
            helper.assertFalse(gerard.hurt(helper.getLevel().damageSources().playerAttack(soul), 100.0F), "he is struck as he gets up");
        });
        helper.runAtTickTime(up, () -> {
            helper.assertTrue(gerard.getHealth() > gerard.getMaxHealth() * 0.6F && gerard.getScale() > 2.6F && !gerard.released(),
                    "he got up with " + gerard.getHealth() + ", " + gerard.getScale() + " times as large");
            falls(helper, gerard, soul, 2);
        });
        helper.runAtTickTime(last, () -> {
            helper.assertTrue(gerard.released() && gerard.getScale() > 4.0F, "he is not in his Vollständig, " + gerard.getScale() + " times as large");
            gerard.begin(null);
            gerard.setHealth(1.0F);
            gerard.invulnerableTime = 0;
            gerard.hurt(helper.getLevel().damageSources().playerAttack(soul), 100.0F);
            helper.assertFalse(gerard.isAlive(), "he gets up a third time");
            helper.succeed();
        });
    }

    private static void falls(GameTestHelper helper, Gerard gerard, ServerPlayer soul, int risen) {
        gerard.begin(null);
        gerard.setHealth(1.0F);
        gerard.invulnerableTime = 0;
        gerard.hurt(helper.getLevel().damageSources().playerAttack(soul), 100.0F);
        helper.assertTrue(gerard.isAlive() && gerard.risen() == risen && gerard.art() == Gerard.MIRACLE, "he does not get up again: " + gerard.art());
    }

    /** While Hoffnung shines a blow comes back at who struck; else his shield takes half of what comes from before him. */
    @GameTest(template = "field", batch = "gerard_2", timeoutTicks = 200)
    public static void gerardThrowsBlowsBack(GameTestHelper helper) {
        Gerard gerard = SternritterTests.knight(helper, ModEntities.GERARD.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 5.5));
        ServerPlayer behind = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 1.5));
        helper.runAtTickTime(THEN, () -> {
            gerard.setTarget(soul);
            gerard.setYRot(0.0F);
            gerard.setYBodyRot(0.0F);
            gerard.begin(Gerard.HOFFNUNG);
            float had = gerard.getHealth();
            helper.assertFalse(gerard.hurt(helper.getLevel().damageSources().playerAttack(soul), 30.0F), "Hoffnung lets a blow through");
            helper.assertTrue(gerard.getHealth() == had && soul.getHealth() < soul.getMaxHealth() - 4.0F, "the blow did not come back: " + soul.getHealth());
            gerard.begin(null);
            gerard.hurt(helper.getLevel().damageSources().playerAttack(soul), 60.0F);
            float before = had - gerard.getHealth();
            gerard.setHealth(had);
            gerard.invulnerableTime = 0;
            gerard.hurt(helper.getLevel().damageSources().playerAttack(behind), 60.0F);
            float back = had - gerard.getHealth();
            helper.assertTrue(before > 0.0F && back > before * 1.7F, "his shield is no use: " + before + " before him, " + back + " behind him");
            helper.succeed();
        });
    }

    /** The ring his foot sends out strikes whoever stands on the ground as it passes, once, and none over it. */
    @GameTest(template = "field", batch = "gerard_3", timeoutTicks = 200)
    public static void gerardsStompIsJumpedOver(GameTestHelper helper) {
        Gerard gerard = SternritterTests.knight(helper, ModEntities.GERARD.get(), HERE);
        ServerPlayer soul = SternritterTests.hardy(helper, new Vec3(7.5, 2.0, 9.5));
        ServerPlayer over = SternritterTests.hardy(helper, new Vec3(8.5, 2.8, 9.5));
        over.setNoGravity(true);
        helper.setBlock(new BlockPos(6, 2, 10), Blocks.STONE);
        ServerPlayer higher = SternritterTests.hardy(helper, new Vec3(6.5, 3.0, 10.5));
        helper.runAtTickTime(THEN, () -> {
            int struck = 0, onStep = 0;
            for (int beat = 0; beat < Gerard.STOMP.times(); beat++) {
                List<LivingEntity> met = gerard.wave(helper.getLevel(), beat);
                helper.assertFalse(met.contains(over), "it struck one over the ground");
                struck += met.contains(soul) ? 1 : 0;
                onStep += met.contains(higher) ? 1 : 0;
            }
            helper.assertTrue(struck == 1 && soul.getHealth() < soul.getMaxHealth(), "it struck who stood there " + struck + " times");
            helper.assertTrue(onStep == 1, "it struck who stood on a step " + onStep + " times");
            helper.succeed();
        });
    }

    /** At home he stands before the throne, with room for all he will grow to. Not beside Lille's, who holds the same chunks. */
    @GameTest(template = "empty", batch = "gerard_4", timeoutTicks = 700)
    public static void gerardKeepsTheThroneHall(GameTestHelper helper) {
        ServerLevel shadow = helper.getLevel().getServer().getLevel(BleachWorlds.SCHATTEN_BEREICH);
        SternritterKeeper keeper = SternritterKeeper.all().stream().filter(each -> each.id().equals("gerard")).findFirst().orElseThrow();
        Vec3 post = keeper.post();
        for (int x = -2; x <= 1; x++) {
            for (int z = -2; z <= 1; z++) {
                ShakonmakuTests.hold(helper, shadow, x, z);
            }
        }
        ServerPlayer soul = ShakonmakuTests.soulAt(helper, shadow, GameType.SURVIVAL, post.add(0.0, 0.0, -8.0));
        soul.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2000, 4));
        Gerard[] body = {null};
        helper.startSequence()
                .thenWaitUntil(() -> {
                    body[0] = body[0] == null ? (Gerard) keeper.keep(shadow) : body[0];
                    GateTests.patiently(helper, body[0] != null, "nobody was set down before the throne");
                })
                .thenExecute(() -> {
                    helper.assertTrue(keeper.home() == SilbernPlan.THRONE_HALL && keeper.home().holds(post)
                            && shadow.getBlockState(BlockPos.containing(post.x - 0.5, post.y - 1.0, post.z - 0.5)).isSolid(), "he stands on nothing");
                    helper.assertTrue(shadow.noCollision(ModEntities.GERARD.get().getDimensions().scale(5.0F).makeBoundingBox(post.add(0.0, 0.1, 0.0))),
                            "the hall is too small for him");
                    // Felled a step outside of it, he gets up there no less.
                    body[0].teleportTo(0.0, post.y, -28.0);
                    helper.assertFalse(keeper.home().holds(body[0].position()), "behind the pillars is still his room");
                    falls(helper, body[0], soul, 1);
                })
                .thenWaitUntil(() -> helper.assertTrue(keeper.home().holds(body[0].position()), "he did not come back"))
                .thenExecute(() -> helper.assertTrue(body[0].art() == Gerard.MIRACLE, "on his way back he forgot to get up"))
                .thenWaitUntil(() -> helper.assertTrue(body[0].art() != Gerard.MIRACLE, "he is not up yet"))
                .thenExecute(() -> {
                    helper.assertTrue(body[0].getHealth() >= body[0].getMaxHealth() * 0.69F, "he got up with " + body[0].getHealth());
                    body[0].discard();
                })
                .thenSucceed();
    }

    /** Turned this way, its head too. */
    private static void face(ServerPlayer soul, float yaw) {
        soul.setYRot(yaw);
        soul.setYHeadRot(yaw);
        soul.setXRot(0.0F);
    }
}
