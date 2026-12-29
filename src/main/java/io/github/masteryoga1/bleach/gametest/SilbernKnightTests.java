package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Sternritter;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SilbernPlan;
import io.github.masteryoga1.bleach.world.SternritterKeeper;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Sternritter at home in their chambers in Silbern. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SilbernKnightTests {
    private SilbernKnightTests() {
    }

    /** Each of them has a chamber of its own and is a boss of the ledger's by its own name. */
    @GameTest(template = "empty")
    public static void everySternritterHasAChamber(GameTestHelper helper) {
        Set<SilbernPlan.Chamber> chambers = new HashSet<>();
        for (SternritterKeeper keeper : SternritterKeeper.all()) {
            helper.assertTrue(BossLedger.boss(keeper.id()) == keeper && chambers.add(keeper.chamber())
                    && keeper.chamber().holds(keeper.post()), keeper.id() + " is no boss listed, or has no chamber of its own");
        }
        helper.assertTrue(chambers.size() == ModEntities.sternritter().size(), "only " + chambers.size() + " have a chamber");
        helper.succeed();
    }

    /**
     * Bazz-B is made at his post, once; goes for who comes into his chamber, and for who struck him outside it, not too
     * far; goes back when too far; and, felled, stays away until the ledger lets him come.
     */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void aSternritterKeepsItsChamber(GameTestHelper helper) {
        ServerLevel shadow = helper.getLevel().getServer().getLevel(BleachWorlds.SCHATTEN_BEREICH);
        SternritterKeeper keeper = SternritterKeeper.all().get(0);
        BossLedger ledger = BossLedger.get(shadow.getServer());
        Vec3 middle = Vec3.atBottomCenterOf(keeper.chamber().middle());
        Direction door = keeper.chamber().door();
        Vec3 outside = middle.add(door.getStepX() * 22.0, 0.0, door.getStepZ() * 22.0);
        ShakonmakuTests.hold(helper, shadow, (int) middle.x >> 4, 3);
        ShakonmakuTests.hold(helper, shadow, (int) middle.x >> 4, 4);
        // The avenue before the door too: he strolls there until he goes back, and would stand still for ever where nothing ticks.
        ShakonmakuTests.hold(helper, shadow, ((int) middle.x >> 4) - 2, 4);
        ServerPlayer soul = ShakonmakuTests.soulAt(helper, shadow, GameType.SURVIVAL, outside);
        soul.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2000, 4));
        Sternritter[] body = {null};
        helper.startSequence()
                .thenWaitUntil(() -> {
                    body[0] = body[0] == null ? keeper.keep(shadow) : body[0];
                    GateTests.patiently(helper, body[0] != null, "nobody was set down in the chamber");
                })
                .thenExecute(() -> {
                    Sternritter knight = body[0];
                    helper.assertTrue(keeper.keep(shadow) == null && keeper.present(shadow.getServer()) == 1 && keeper.isBody(knight)
                            && SternritterKeeper.keeping(knight) == keeper, "a second was made, or the first is not his");
                    helper.assertTrue(knight.position().distanceTo(keeper.post()) < 0.1 && shadow.noCollision(knight)
                            && shadow.getBlockState(knight.blockPosition().below()).isSolid(), "he stands at " + knight.position());
                    helper.assertFalse(knight.canAttack(soul), "he goes for one outside his chamber");
                    soul.teleportTo(middle.x, middle.y, middle.z);
                    helper.assertTrue(knight.canAttack(soul), "he does not go for one who comes into his chamber");
                    soul.teleportTo(outside.x, outside.y, outside.z);
                    knight.hurt(shadow.damageSources().playerAttack(soul), 5.0F);
                    helper.assertTrue(knight.canAttack(soul), "he does not go after one who struck him");
                    Vec3 far = keeper.post().add(door.getStepX() * 50.0, 0.0, door.getStepZ() * 50.0);
                    soul.teleportTo(far.x, far.y, far.z);
                    knight.invulnerableTime = 0;
                    helper.assertFalse(knight.canAttack(soul) || knight.hurt(shadow.damageSources().playerAttack(soul), 5.0F),
                            "he goes after one too far away, or is harmed by it");
                    helper.assertTrue(knight.saveAsPassenger(new CompoundTag()), "he is not saved in his chamber");
                    knight.teleportTo(outside.x, outside.y, outside.z);
                    helper.assertFalse(knight.saveAsPassenger(new CompoundTag()), "he is saved outside it");
                })
                .thenWaitUntil(() -> helper.assertTrue(body[0].position().distanceTo(keeper.post()) < 8.0,
                        "he did not go back but is at " + body[0].position()))
                .thenExecute(() -> {
                    body[0].kill();
                    long now = BossLedger.now(shadow.getServer());
                    helper.assertTrue(ledger.waitLeft(keeper.id(), now) == keeper.returnDays() * BossLedger.TICKS_PER_DAY
                            && keeper.keep(shadow) == null, "he is not away for his days");
                    ledger.reset(keeper.id());
                })
                .thenWaitUntil(() -> {
                    Sternritter again = keeper.keep(shadow);
                    helper.assertTrue(again != null, "he did not come again");
                    again.discard();
                })
                .thenSucceed();
    }
}
