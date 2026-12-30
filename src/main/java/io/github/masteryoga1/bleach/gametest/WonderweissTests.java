package io.github.masteryoga1.bleach.gametest;

import java.util.ArrayList;
import java.util.List;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.block.ScreenBlock;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Wonderweiss;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.Screens;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests of Wonderweiss, whom he is after, his arts and what he was made for, and of Tōsen's control room. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class WonderweissTests extends NamedEspadaSupport {
    private WonderweissTests() {
    }

    /** Test WW1. He is after no soul and no creature till it strikes him, then after it alone, till it is dead. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void heBeginsNothing(GameTestHelper helper) {
        Wonderweiss boy = espada(helper, ModEntities.WONDERWEISS.get(), 8, 2, 8);
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 3.5, 8.5), other = joined(helper, GameType.SURVIVAL, 12.5, 8.5);
        NamedEspada creature = espada(helper, ModEntities.LOLY.get(), 8, 2, 12);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, boy, creature));
        helper.assertTrue(!boy.hunts(striker) && !boy.canAttack(striker) && !boy.hunts(creature), "he is after one who did nothing");
        helper.assertTrue(strike(boy, striker, 1.0F) && boy.hunts(striker) && boy.canAttack(striker) && boy.getTarget() == striker,
                "he lets one who struck him be");
        helper.assertTrue(!boy.hunts(other) && !boy.canAttack(other), "he is after one who only stands by");
        helper.assertTrue(strike(boy, creature.damageSources().mobAttack(creature), 1.0F) && boy.hunts(creature),
                "he lets a creature that struck him be");
        boy.tickCount = 20;
        boy.everySecond(List.of());
        helper.assertTrue(boy.foes().contains(striker.getUUID()), "he forgets one who still stands");
        striker.setHealth(0.0F);
        boy.everySecond(List.of());
        striker.setHealth(striker.getMaxHealth());
        helper.assertTrue(boy.foes().isEmpty() && !boy.hunts(striker), "he does not forget the dead");
        helper.succeed();
    }

    /** Test WW2. He is behind his foe, no blow yet, and then his hand goes through it from there. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisHandComesFromBehind(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            FormerEspada boy = FormerEspadaTests.ready(helper, ModEntities.WONDERWEISS.get(), Wonderweiss.MANO);
            LivingEntity foe = MenosTests.husk(helper, 8, 9);
            GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, boy, foe));
            FormerEspadaTests.foe(boy, foe);
            HarribelArtsTests.stand(foe, boy.position(), 0.0, 0.0, 6.0);
            foe.setYRot(180.0F); // It faces him.
            FormerEspada.ArtGoal hand = FormerEspadaTests.goal(boy, Wonderweiss.MANO);
            hand.start();
            GantenbainneTests.ticks(hand, Wonderweiss.MANO.tell() + Wonderweiss.LATER - 1);
            helper.assertTrue(boy.getZ() > foe.getZ() + 1.0 && foe.getHealth() == foe.getMaxHealth(),
                    "he stands " + boy.position().subtract(foe.position()) + " from it, which has " + foe.getHealth());
            GantenbainneTests.ticks(hand, 2);
            helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "his hand misses it");
            hand.stop();
            helper.succeed();
        });
    }

    /** Test WW3. His arms go out in a fan: one before an arm is struck, one between two of them is not. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisArmsLeaveGaps(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            FormerEspada boy = FormerEspadaTests.ready(helper, ModEntities.WONDERWEISS.get(), Wonderweiss.BRAZOS);
            LivingEntity foe = MenosTests.husk(helper, 8, 9), aside = MenosTests.husk(helper, 9, 12);
            GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, boy, foe, aside));
            boy.setTarget(foe);
            boy.setLastHurtByMob(aside); // He strikes at whom he is told to and at who struck him last.
            for (float turned : new float[] {0.0F, Wonderweiss.APART, Wonderweiss.APART / 2.0F}) {
                HarribelArtsTests.stand(foe, boy.position(), 0.0, 0.0, 11.0);
                Vec3 there = new Vec3(0.0, 0.0, 11.0).yRot((float) Math.toRadians(turned));
                if (turned == 0.0F) {
                    HarribelArtsTests.stand(aside, boy.position(), 0.0, 0.0, -5.0);
                } else {
                    HarribelArtsTests.stand(aside, boy.position(), there.x, 0.0, there.z);
                }
                FormerEspada.ArtGoal fan = FormerEspadaTests.goal(boy, Wonderweiss.BRAZOS);
                fan.start();
                GantenbainneTests.ticks(fan, Wonderweiss.BRAZOS.tell() + 1);
                fan.stop();
                helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "the arm at his foe misses");
                helper.assertTrue(aside.getHealth() < aside.getMaxHealth() == (turned == Wonderweiss.APART),
                        "one stands " + turned + " degrees aside with " + aside.getHealth());
            }
            helper.succeed();
        });
    }

    /** Test WW4. His arms come down one after another, each where his foe stood as its shadow fell: one that walks on is not struck. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisArmsFallWhereItStood(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            Wonderweiss boy = (Wonderweiss) FormerEspadaTests.ready(helper, ModEntities.WONDERWEISS.get(), Wonderweiss.LLUVIA);
            LivingEntity foe = MenosTests.husk(helper, 8, 9);
            GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, boy, foe));
            FormerEspadaTests.foe(boy, foe);
            for (boolean walks : new boolean[] {true, false}) {
                HarribelArtsTests.stand(foe, boy.position(), -5.0, 0.0, 6.0);
                FormerEspada.ArtGoal rain = FormerEspadaTests.goal(boy, Wonderweiss.LLUVIA);
                rain.start();
                GantenbainneTests.ticks(rain, Wonderweiss.LLUVIA.tell() - 1);
                int struck = 0;
                float last = foe.getHealth();
                List<Vec3> stood = new ArrayList<>();
                for (int tick = 0; tick < Wonderweiss.LLUVIA.lasts() - 1; tick++) {
                    if (tick % Wonderweiss.EVERY == 0) {
                        if (walks) {
                            HarribelArtsTests.stand(foe, boy.position(), -5.0 + 3.0 * tick / Wonderweiss.EVERY, 0.0, 6.0);
                            last = foe.getHealth();
                        }
                        stood.add(foe.position());
                    }
                    foe.invulnerableTime = 0;
                    GantenbainneTests.ticks(rain, 1);
                    struck += foe.getHealth() < last ? 1 : 0;
                    foe.setHealth(last);
                    foe.setDeltaMovement(Vec3.ZERO);
                }
                rain.stop();
                helper.assertTrue(boy.falls().equals(stood.subList(0, Wonderweiss.FALLS)), "they fall at " + boy.falls() + ", not " + stood);
                helper.assertTrue(struck == (walks ? 0 : Wonderweiss.FALLS), "walking " + walks + ", it is struck " + struck + " times");
            }
            helper.succeed();
        });
    }

    /** Test WW5. His scream breaks the frost on him and on an Arrancar near him, on nobody else, and throws his foe back, but for one behind a shield. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisScreamBreaksTheFrost(GameTestHelper helper) {
        FormerEspadaTests.onShownField(helper, () -> {
            FormerEspada boy = FormerEspadaTests.ready(helper, ModEntities.WONDERWEISS.get(), Wonderweiss.GRITO);
            LivingEntity foe = MenosTests.husk(helper, 8, 9);
            NamedEspada kin = espada(helper, ModEntities.LOLY.get(), 13, 2, 3);
            GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, boy, foe, kin));
            FormerEspadaTests.foe(boy, foe);
            HarribelArtsTests.stand(foe, boy.position(), 0.0, 0.0, 5.0);
            FormerEspada.ArtGoal scream = FormerEspadaTests.goal(boy, Wonderweiss.GRITO);
            helper.assertTrue(!scream.canUse(), "he screams at one 5 off");
            for (LivingEntity body : List.of(boy, kin, foe)) {
                body.addEffect(new MobEffectInstance(ModEffects.RIME, 600));
                body.setTicksFrozen(200);
            }
            helper.assertTrue(boy.hasEffect(ModEffects.RIME) && kin.hasEffect(ModEffects.RIME), "no frost takes hold of them");
            HarribelArtsTests.stand(foe, boy.position(), 0.0, 0.0, 7.0);
            helper.assertTrue(scream.canUse(), "with frost on him he does not scream at one 7 off");
            HarribelArtsTests.stand(foe, boy.position(), 0.0, 0.0, 5.0);
            scream.start();
            GantenbainneTests.ticks(scream, Wonderweiss.GRITO.tell() + 1);
            scream.stop();
            helper.assertTrue(!boy.hasEffect(ModEffects.RIME) && !kin.hasEffect(ModEffects.RIME) && boy.getTicksFrozen() == 0
                    && kin.getTicksFrozen() == 0, "the frost still holds them");
            helper.assertTrue(foe.hasEffect(ModEffects.RIME) && foe.getHealth() < foe.getMaxHealth()
                    && foe.getDeltaMovement().z > 0.3, "it thaws his foe, or does not throw it: " + foe.getDeltaMovement());
            Player shielded = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 500.0F, boy.position().add(0.0, 0.0, 3.0), new ArrayList<>());
            shielded.setYRot(180.0F);
            shielded.setYHeadRot(180.0F);
            shielded.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            helper.getLevel().addFreshEntity(shielded);
            shielded.startUsingItem(InteractionHand.OFF_HAND);
            for (int i = 0; i < 8; i++) {
                shielded.tick();
            }
            foe.discard();
            FormerEspadaTests.foe(boy, shielded);
            scream.start();
            GantenbainneTests.ticks(scream, Wonderweiss.GRITO.tell() + 1);
            scream.stop();
            helper.assertTrue(shielded.isBlocking() && boy.harmed().contains(shielded) && !shielded.hasEffect(MobEffects.CONFUSION),
                    "it dazes one behind a shield");
            shielded.discard();
            helper.succeed();
        });
    }

    /** Test WW6. Released, a bare fist does him half as much again, and what is cut of him grows again once nobody strikes him. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void hisBodyAloneWasMadeForIt(GameTestHelper helper) {
        Wonderweiss boy = espada(helper, ModEntities.WONDERWEISS.get(), 8, 2, 8);
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, boy));
        for (boolean released : new boolean[] {false, true}) {
            if (released) {
                boy.release(0);
            }
            float[] taken = new float[2];
            for (int armed = 0; armed < 2; armed++) {
                striker.setItemInHand(InteractionHand.MAIN_HAND, armed == 1 ? new ItemStack(Items.STICK) : ItemStack.EMPTY);
                boy.setHealth(boy.getMaxHealth());
                strike(boy, striker, 10.0F);
                taken[armed] = boy.getMaxHealth() - boy.getHealth();
            }
            float more = taken[0] / taken[1];
            helper.assertTrue(taken[1] > 0.0F && Math.abs(more - (released ? Wonderweiss.FIST : 1.0F)) < 0.1F,
                    "released " + released + ", a fist takes " + taken[0] + " and a stick " + taken[1]);
        }
        float mends = (float) (double) BleachConfig.get(BleachConfig.WONDERWEISS_MEND), cut = boy.getMaxHealth() * 0.5F;
        boy.tickCount = 200;
        boy.setHealth(cut + 1.0F);
        strike(boy, striker, 1.0F);
        cut = boy.getHealth();
        for (int second = 1; second <= 4; second++) {
            boy.tickCount += 20;
            boy.everySecond(List.of());
            float grown = Math.max(0, second - Wonderweiss.UNHURT / 20 + 1) * mends;
            helper.assertTrue(Math.abs(boy.getHealth() - cut - grown) < 0.01F, second + " seconds on he has " + boy.getHealth()
                    + " of " + cut);
        }
        helper.succeed();
    }

    /** Test WW7. Tōsen's control room: a way in at its door and up to the desk, three screens, no lamp, and his post clear. */
    @GameTest(template = "empty")
    public static void aDarkRoomWithThreeScreens(GameTestHelper helper) {
        HuecoMundoPlan.Palace room = HuecoMundoPlan.Palace.TOSEN;
        int y = HuecoMundoPlan.LEVEL_Y, west = HuecoMundoPlan.TOSEN_ROOM.minX(), north = HuecoMundoPlan.TOSEN_ROOM.minZ();
        for (int x = west + 27; x > west + 4; x--) {
            BlockPos at = new BlockPos(x, y, north + 14);
            helper.assertTrue(FraccionTests.clear(room, at) && room.at(x, y - 1, north + 14) != null, "no way in at " + at.toShortString());
        }
        helper.assertTrue(FraccionTests.clear(room, BlockPos.containing(HuecoMundoPlan.WONDERWEISS_POST)), "something stands where he does");
        int screens = 0;
        for (BlockPos at : BlockPos.betweenClosed(west, y, north, west + 27, y + 10, north + 27)) {
            HuecoMundoPlan.Hall hall = room.at(at.getX(), at.getY(), at.getZ());
            helper.assertTrue(hall != HuecoMundoPlan.Hall.LAMP && hall != HuecoMundoPlan.Hall.SKY, "a lamp burns at " + at.toShortString());
            if (hall == HuecoMundoPlan.Hall.SCREEN) {
                screens++;
                helper.assertTrue(at.getX() == west + 1 && FraccionTests.clear(room, at.east()), "a screen is hidden at " + at.toShortString());
            }
        }
        helper.assertTrue(screens == 3 * 4 * 3, screens + " blocks of screen");
        helper.assertTrue(ModBlocks.LAS_NOCHES_SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, Direction.EAST)
                .getLightEmission(helper.getLevel(), BlockPos.ZERO) > 0, "a screen is dark");
        helper.succeed();
    }

    /** Test WW8. The kept one is beaten for {@code wonderweiss_return_days}, with an advancement. */
    @GameTest(template = "field", batch = "former_espada", timeoutTicks = 400)
    public static void heIsAwayForDays(GameTestHelper helper) {
        BossLedger ledger = BossLedger.get(helper.getLevel().getServer());
        long now = BossLedger.now(helper.getLevel().getServer());
        EspadaKeeper keeper = EspadaKeeper.WONDERWEISS;
        List<Entity> made = new ArrayList<>();
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            ledger.reset(keeper.id());
            sweep(helper, made.toArray(new Entity[0]));
        });
        ServerPlayer striker = joined(helper, GameType.SURVIVAL, 3.5, 8.5);
        ledger.reset(keeper.id());
        NamedEspada body = keptBody(helper, made, keeper.type(), keeper.id(), 8, 8);
        helper.assertTrue(EspadaKeeper.keeping(body) == keeper && fell(body, striker.damageSources().playerAttack(striker))
                && ledger.waitLeft(keeper.id(), now) == keeper.returnDays() * BossLedger.TICKS_PER_DAY
                && DangaiTests.earned(striker, "wonderweiss"), "he is not beaten, or is away " + ledger.waitLeft(keeper.id(), now) + " ticks");
        helper.succeed();
    }

    /**
     * Test WW9. While he stands released, and only then, a torch and a ring of Ryūjin Jakka go into him and burn nobody, and
     * its full swing lights nobody. In a batch of its own: another released one near would take them in too.
     */
    @GameTest(template = "field", batch = "wonderweiss_flames")
    public static void heTakesInTheFlames(GameTestHelper helper) {
        Wonderweiss boy = espada(helper, ModEntities.WONDERWEISS.get(), 13, 2, 13);
        Husk foe = WhirlTests.husk(helper, 5.0, 8.0);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, boy, foe));
        for (boolean released : new boolean[] {false, true}) {
            if (released) {
                boy.release(0);
            }
            foe.clearFire();
            Player yama = WhirlTests.wielder(helper, ZanpakutoSpirits.RYUJIN_JAKKA, 1.5);
            yama.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0);
            RyujinTests.press(yama, false);
            int torch = RyujinTests.run(helper, yama, 1, 12, List.of(foe)).getFirst();
            boolean lit = foe.isOnFire();
            foe.setPos(helper.absoluteVec(new Vec3(6.5, 2.0, 8.0)));
            foe.clearFire();
            RyujinTests.press(yama, true);
            foe.setPos(helper.absoluteVec(new Vec3(11.5, 2.0, 8.0))); // On the ring, 5 from its middle.
            int ring = RyujinTests.run(helper, yama, 1, 3, List.of(foe)).getFirst();
            foe.setPos(helper.absoluteVec(new Vec3(3.5, 2.0, 8.0)));
            foe.clearFire();
            foe.invulnerableTime = 0;
            yama.setShiftKeyDown(false);
            yama.attack(foe);
            helper.assertTrue(torch > 0 != released && lit != released && ring > 0 != released && foe.isOnFire() != released
                            && foe.getHealth() < foe.getMaxHealth(),
                    "released " + released + ", the torch took " + torch + ", the ring " + ring + ", and it is lit " + lit + ", " + foe.isOnFire());
            helper.assertTrue(boy.eaten() == (released ? 2 : 0), "he took in " + boy.eaten() + " flames");
            WhirlTests.lost(foe);
            foe.setPos(helper.absoluteVec(new Vec3(5.0, 2.0, 8.0)));
        }
        helper.succeed();
    }

    /** Test WW12. A torch swung out of his reach burns whoever it meets on the way, and goes into him as it comes near. */
    @GameTest(template = "field", batch = "wonderweiss_far")
    public static void itGoesIntoHimOnTheWay(GameTestHelper helper) {
        Wonderweiss boy = espada(helper, ModEntities.WONDERWEISS.get(), 13, 2, 8);
        Husk near = WhirlTests.husk(helper, 4.0, 8.0), far = WhirlTests.husk(helper, 11.5, 8.0);
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, boy, near, far));
        Player yama = WhirlTests.wielder(helper, ZanpakutoSpirits.RYUJIN_JAKKA, 1.5);
        boy.release(0);
        boy.setPos(yama.getEyePosition().add(11.5, 23.0, 0.0)); // 25.7 from the blade, 23 from where the flames end.
        RyujinTests.press(yama, false);
        List<Integer> took = RyujinTests.run(helper, yama, 1, 12, List.of(near, far));
        helper.assertTrue(took.getFirst() > 0 && took.getLast() == 0 && !far.isOnFire() && boy.eaten() == 1,
                "it took " + took + ", and he took in " + boy.eaten());
        helper.succeed();
    }

    /** Test WW10. Beaten, he swells and then bursts with what he took in: a soul near is burnt and thrown, one behind a wall is not. */
    @GameTest(template = "field", batch = "wonderweiss_flames", timeoutTicks = 400)
    public static void theFlamesBurstOutOfHim(GameTestHelper helper) {
        Wonderweiss boy = espada(helper, ModEntities.WONDERWEISS.get(), 8, 2, 8);
        ServerPlayer near = joined(helper, GameType.SURVIVAL, 4.5, 8.5), behind = joined(helper, GameType.SURVIVAL, 12.5, 8.5);
        for (BlockPos at : BlockPos.betweenClosed(10, 2, 6, 10, 6, 10)) {
            helper.setBlock(at, Blocks.STONE);
        }
        GrimmjowFallTests.Ends.atEnd(helper, () -> sweep(helper, boy));
        helper.runAfterDelay(80, () -> { // A soul that has just joined cannot be hurt.
            boy.release(0);
            helper.assertTrue(Wonderweiss.takes(helper.getLevel(), near, near.position()) && boy.eaten() == 1, "he takes in no flame");
            near.setHealth(near.getMaxHealth());
            behind.setHealth(behind.getMaxHealth());
            helper.assertTrue(fell(boy, near.damageSources().playerAttack(near)) && boy.isBeaten(), "he does not fall");
            helper.assertTrue(!Wonderweiss.takes(helper.getLevel(), near, near.position()), "beaten, he takes in flames");
            for (int tick = 1; tick < Wonderweiss.SWELLS; tick++) {
                boy.tick();
            }
            helper.assertTrue(near.getHealth() == near.getMaxHealth() && !near.isOnFire(), "he bursts too soon");
            boy.tick();
            float lost = near.getMaxHealth() - near.getHealth();
            helper.assertTrue(lost > 0.0F && near.isOnFire() && near.getDeltaMovement().x < 0.0, "near him one lost " + lost);
            helper.assertTrue(behind.getHealth() == behind.getMaxHealth() && !behind.isOnFire(), "it goes through a wall");
            helper.assertTrue(boy.isAlive() && !boy.isRemoved(), "he is gone with them");
            near.clearFire();
            helper.succeed();
        });
    }

    /** Test WW11. A hand on Tōsen's screens turns him on a soul he let be; and they show who is at a post and who is away how long. */
    @GameTest(template = "field", batch = "former_espada", timeoutTicks = 400)
    public static void theScreensShowWhoIsAway(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        BossLedger ledger = BossLedger.get(server);
        long now = BossLedger.now(server);
        List<EspadaKeeper> all = EspadaKeeper.kept();
        List<Component> told = new ArrayList<>();
        Wonderweiss boy = espada(helper, ModEntities.WONDERWEISS.get(), 8, 2, 8);
        Player soul = soul(helper.getLevel(), GameType.SURVIVAL, SoulState.SHINIGAMI, 500.0F, boy.position().add(2.0, 0.0, 0.0), told);
        Player creative = soul(helper.getLevel(), GameType.CREATIVE, SoulState.SHINIGAMI, 500.0F, boy.position().add(2.0, 0.0, 0.0), told);
        List<Entity> made = new ArrayList<>(List.of(boy));
        GrimmjowFallTests.Ends.atEnd(helper, () -> {
            all.forEach(keeper -> ledger.reset(keeper.id()));
            sweep(helper, made.toArray(Entity[]::new));
        });
        helper.assertTrue(!boy.guards(creative) && told.isEmpty() && !boy.hunts(soul), "he guards them from one he cannot fight");
        helper.assertTrue(boy.guards(soul) && boy.foes().contains(soul.getUUID()) && told.size() == 1
                && GateTests.says(told.getFirst(), "message.bleach.wonderweiss.guards", -1), "he lets a hand on them be: " + told);
        all.forEach(keeper -> ledger.reset(keeper.id()));
        ledger.markAway("wonderweiss", now, 3, List.of());
        ledger.markAway("dordoni", now, 1, List.of());
        // As those about the room do, she stands loaded at her post, and so is not to come again.
        keptBody(helper, made, ModEntities.CIRUCCI.get(), "cirucci", 8, 11);
        List<String> lines = Screens.shown(helper.getLevel()).stream().map(Component::toString).toList();
        String here = lines.stream().filter(line -> line.contains("screen.here")).findFirst().orElse(""),
                away = lines.stream().filter(line -> line.contains("screen.away'")).findFirst().orElse("");
        helper.assertTrue(here.contains("entity.bleach.starrk") && here.contains("entity.bleach.loly") && !here.contains("entity.bleach.dordoni")
                && !here.contains("entity.bleach.wonderweiss") && !here.contains("entity.bleach.luppi"), "at their posts: " + here);
        helper.assertTrue(here.contains("entity.bleach.cirucci"), "one who stands there is left out: " + here);
        helper.assertTrue(away.contains("entity.bleach.wonderweiss") && away.contains("3.0") && away.contains("entity.bleach.dordoni")
                && away.contains("1.0") && !away.contains("entity.bleach.starrk"), "away: " + away);
        helper.succeed();
    }
}
