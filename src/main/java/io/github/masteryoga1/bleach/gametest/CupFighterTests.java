package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Contender;
import io.github.masteryoga1.bleach.entity.ContenderArt;
import io.github.masteryoga1.bleach.entity.CupFighter;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for those who fight in the tournament where no player does ({@link CupFighter}): what they are, and how a match with one goes. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class CupFighterTests {
    private CupFighterTests() {
    }

    /** What came of a match. */
    private static final class Seen implements Duel.Match {
        private final AtomicReference<UUID> beaten = new AtomicReference<>();
        private boolean gone;

        @Override
        public void over(UUID beaten, boolean gone) {
            this.beaten.set(beaten);
            this.gone = gone;
        }

        @Override
        public List<ServerPlayer> watchers() {
            return List.of();
        }
    }

    /** Sixteen, four of each kind and of each rank, each with a name and three moves that one has time to get away from. */
    @GameTest(template = "empty")
    public static void sixteenOfThem(GameTestHelper helper) {
        helper.assertTrue(Contender.values().length == 16, "there are " + Contender.values().length);
        for (Contender each : Contender.values()) {
            helper.assertTrue(Language.getInstance().has("entity.bleach.cup_fighter." + each.key()) && Language.getInstance().has("entity.bleach.cup_fighter." + each.key() + ".short"),
                    "no name for " + each);
            helper.assertTrue(Arrays.stream(Contender.values()).filter(other -> other.rank() == each.rank()).count() == 4
                    && Arrays.stream(Contender.values()).filter(other -> other.gear().getClass() == each.gear().getClass()).count() == 4, "not four like " + each);
            helper.assertTrue(each.arts().stream().map(ContenderArt::move).distinct().count() == 3, each + " does " + each.arts());
            for (ContenderArt art : each.arts()) {
                helper.assertTrue(art.ground().toLeave() < art.tell(), each + " tells " + art.move() + " for " + art.tell() + " ticks, and it takes " + art.ground().toLeave());
            }
        }
        helper.succeed();
    }

    /** Twelve places to look on from, each in the stands with room for a body, and nothing on the floor to get behind. */
    @GameTest(template = "empty")
    public static void theStandsHaveRoom(GameTestHelper helper) {
        GameStage stage = GameStage.CUP;
        helper.assertTrue(stage.isPlayers() && IntStream.range(0, GameStage.STANDS).mapToObj(stage::stand).distinct().count() == GameStage.STANDS, "places are shared");
        for (int i = 0; i < GameStage.STANDS; i++) {
            Vec3 off = stage.stand(i).subtract(Vec3.atBottomCenterOf(stage.middle()));
            int x = (int) Math.round(off.x), y = (int) Math.round(off.y), z = (int) Math.round(off.z);
            helper.assertTrue(!stage.inRing(stage.stand(i)) && !stage.at(x, y - 1, z).isAir() && stage.at(x, y, z).isAir() && stage.at(x, y + 1, z).isAir(),
                    "place " + i + " at " + off + " lies under " + stage.at(x, y, z));
        }
        for (int x = -15; x <= 15; x++) {
            for (int z = -15; z <= 15; z++) {
                BlockState on = stage.at(x, 1, z);
                helper.assertTrue(on.isAir() && !stage.at(x, 0, z).isAir() && !stage.at(x, 0, z).is(Blocks.BARRIER), "on the floor at " + x + ", " + z + ": " + on);
            }
        }
        helper.succeed();
    }

    /** What the world's difficulty does to a blow on a player is taken back, whatever it is. */
    @GameTest(template = "empty")
    public static void aCupIsAsHardInEveryWorld(GameTestHelper helper) {
        ServerPlayer soul = FriendsTests.soul(helper, 0.5, 0.5);
        CupFighter fighter = ModEntities.CUP_FIGHTER.get().create(helper.getLevel());
        DamageSource blow = soul.damageSources().mobAttack(fighter);
        MinecraftServer server = helper.getLevel().getServer();
        Difficulty before = helper.getLevel().getDifficulty();
        helper.assertTrue(blow.scalesWithDifficulty(), "it is the same in every world already");
        try {
            for (Difficulty each : List.of(Difficulty.EASY, Difficulty.NORMAL, Difficulty.HARD)) {
                server.setDifficulty(each, true);
                for (float harm : new float[] {1.0F, 2.0F, 8.0F, 17.5F}) {
                    float there = blow.type().scaling().getScalingFunction().scaleDamage(blow, soul, harm, each);
                    helper.assertTrue(Math.abs(Duel.meant(there, each) - harm) < 0.01F, each + " makes " + there + " of " + harm + ", taken for " + Duel.meant(there, each));
                }
            }
        } finally {
            server.setDifficulty(before, true);
        }
        helper.succeed();
    }

    private static CupFighter match(GameTestHelper helper, GameStage stage, ServerPlayer soul, Contender who, double strength, Seen seen) {
        ServerLevel level = helper.getLevel().getServer().getLevel(BleachWorlds.DIGITAL_SPACE);
        helper.assertTrue(!XcutionGame.taken(level.getServer(), stage), stage + " is taken");
        level.getChunkSource().addRegionTicket(TicketType.FORCED, new ChunkPos(stage.middle()), 4, new ChunkPos(stage.middle()));
        stage.load(level);
        helper.assertTrue(Duel.takeIn(level, soul, stage.mark(true), 180.0F), "no way in");
        CupFighter fighter = ModEntities.CUP_FIGHTER.get().create(level);
        fighter.setContender(who);
        fighter.enters(stage, strength, BleachConfig.TOURNAMENT_BODY.get(), 3);
        Vec3 at = stage.mark(false);
        fighter.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        level.addFreshEntity(fighter);
        Duel.match(level, stage, soul, fighter, 60, seen);
        return fighter;
    }

    private static void end(ServerPlayer soul, GameStage stage) {
        XcutionGame.leave(soul);
        soul.serverLevel().getServer().getLevel(BleachWorlds.DIGITAL_SPACE).getChunkSource()
                .removeRegionTicket(TicketType.FORCED, new ChunkPos(stage.middle()), 4, new ChunkPos(stage.middle()));
    }

    /** A blow takes a share of a bar on either side, none but the one it fights harms it, and beaten it is gone and the soul has its things. */
    @GameTest(template = "field", timeoutTicks = 900, batch = "cups")
    public static void aMatchIsADuel(GameTestHelper helper) {
        ServerPlayer soul = FriendsTests.soul(helper, 4.5, 4.5), other = FriendsTests.soul(helper, 6.5, 4.5);
        soul.getInventory().clearContent();
        soul.getInventory().add(new ItemStack(Items.APPLE, 7));
        Seen seen = new Seen();
        CupFighter[] foe = new CupFighter[1];
        helper.startSequence().thenExecuteAfter(62, () -> {
            foe[0] = match(helper, GameStage.CUP, soul, Contender.GORO, 1.0, seen);
            foe[0].setNoAi(true);
            foe[0].hurt(soul.damageSources().playerAttack(soul), 10.0F);
            helper.assertTrue(Duel.of(foe[0]) != null && Duel.opposed(soul, foe[0]) && foe[0].getHealth() == foe[0].getMaxHealth(), "it is hurt before the count is over");
        }).thenWaitUntil(() -> helper.assertTrue(Duel.of(soul) != null && Duel.of(soul).running(), "the count goes on")).thenExecute(() -> {
            foe[0].hurt(other.damageSources().playerAttack(other), 10.0F);
            helper.assertTrue(foe[0].getHealth() == foe[0].getMaxHealth(), "anybody harms it");
            foe[0].hurt(soul.damageSources().playerAttack(soul), 10.0F);
            double left = foe[0].getMaxHealth() * (1.0 - Duel.share(10.0F) / BleachConfig.TOURNAMENT_BODY.get());
            helper.assertTrue(Math.abs(foe[0].getHealth() - left) < 0.5, "a blow left it " + foe[0].getHealth() + ", not " + left);
            soul.hurt(soul.damageSources().mobAttack(foe[0]), (float) CupFighter.BLOW);
            double bare = 1.0 - soul.getHealth() / soul.getMaxHealth();
            soul.setHealth(soul.getMaxHealth());
            soul.invulnerableTime = 0;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot.isArmor()) {
                    soul.setItemSlot(slot, new ItemStack(slot == EquipmentSlot.HEAD ? Items.NETHERITE_HELMET : slot == EquipmentSlot.CHEST ? Items.NETHERITE_CHESTPLATE
                            : slot == EquipmentSlot.LEGS ? Items.NETHERITE_LEGGINGS : Items.NETHERITE_BOOTS));
                }
            }
        }).thenExecuteAfter(2, () -> {
            soul.hurt(soul.damageSources().mobAttack(foe[0]), (float) CupFighter.BLOW);
            double clad = 1.0 - soul.getHealth() / soul.getMaxHealth();
            double plain = BleachConfig.TOURNAMENT_BLOW.get();
            helper.assertTrue(clad > plain * 0.49 && clad < plain * 1.01, "in armour its blow takes " + clad);
            foe[0].setHealth(2.0F);
            foe[0].invulnerableTime = 0;
            foe[0].hurt(soul.damageSources().playerAttack(soul), 1000.0F);
            helper.assertTrue(foe[0].isAlive() && foe[0].beaten() && foe[0].getHealth() >= 1.0F, "it died of it");
        }).thenExecuteAfter(2, () -> {
            helper.assertTrue(foe[0].getUUID().equals(seen.beaten.get()) && !seen.gone && foe[0].isRemoved() && Duel.of(soul) == null && Duel.isGuest(soul), "what came of it? " + seen.beaten);
            end(soul, GameStage.CUP);
            helper.assertTrue(!Duel.isGuest(soul) && soul.getInventory().countItem(Items.APPLE) == 7 && soul.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "it came home with " + soul.getInventory().items);
        }).thenSucceed();
    }

    /** One after the other, one of each kind goes for a soul that does nothing, and wins; and the soul is alive. */
    @GameTest(template = "field", timeoutTicks = 2400, batch = "cups")
    public static void eachKindFights(GameTestHelper helper) {
        List<Contender> who = List.of(Contender.KAEDE, Contender.LINUS, Contender.VESPER, Contender.DOT);
        ServerPlayer soul = FriendsTests.soul(helper, 4.5, 4.5);
        GameTestHelper here = helper;
        var steps = helper.startSequence().thenExecuteAfter(62, () -> {
        });
        for (Contender each : who) {
            Seen seen = new Seen();
            steps = steps.thenExecuteAfter(3, () -> match(here, GameStage.CUP_SECOND, soul, each, 2.5, seen))
                    .thenWaitUntil(() -> here.assertTrue(seen.beaten.get() != null, each + " has not won, " + soul.getHealth() + " is left"))
                    .thenExecute(() -> {
                        here.assertTrue(soul.getUUID().equals(seen.beaten.get()) && !seen.gone && soul.isAlive(), each + " lost to one who does nothing");
                        end(soul, GameStage.CUP_SECOND);
                    });
        }
        steps.thenSucceed();
    }
}
