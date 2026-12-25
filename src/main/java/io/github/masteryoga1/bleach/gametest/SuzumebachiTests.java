package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.Crests;
import io.github.masteryoga1.bleach.soul.Crests.Side;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Suzumebachi's crests: blows of a mock at the ticks a test names, whatever the time, and swings of its own. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SuzumebachiTests {
    /** What a second sting does to a bare husk, in tenths: 0.9 of a Getsuga Tenshō's base at 510 maximum reiryoku. */
    private static final int SURE = 235;
    private static final int FRONT = 0, RIGHT = 1, BACK = 2, LEFT = 3;

    private SuzumebachiTests() {
    }

    /** A mock with Suzumebachi released, whose every swing is a full one of 4. */
    private static Player wielder(GameTestHelper helper) {
        Player soi = ZanpakutoTests.named(helper, ZanpakutoSpirits.SUZUMEBACHI);
        soi.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0);
        soi.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(4.0);
        BankaiReleaseTests.released(helper, soi, ShikaiEvents.Result.RELEASED, "Suzumebachi's Shikai");
        SoulLogic.get(soi).setReiryoku(500.0F);
        return soi;
    }

    /** A still husk with no armour and health for every blow, turned this way. */
    private static Husk husk(GameTestHelper helper, int x, float yaw) {
        Husk foe = MenosTests.husk(helper, x, 8);
        foe.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        foe.setHealth(1000.0F);
        GrimmjowKitTests.face(foe, yaw);
        return foe;
    }

    /** A blow of this harm, from this side, at this time: what the body loses past it, in tenths. */
    private static int blow(Player soi, LivingEntity on, int side, float harm, long at) {
        soi.setPos(on.position().add(Vec3.directionFromRotation(0.0F, on.yBodyRot + 90.0F * side).scale(1.5)));
        on.invulnerableTime = 0;
        float before = on.getHealth();
        on.hurt(soi.damageSources().playerAttack(soi), harm);
        Crests.sting((ServerLevel) soi.level(), soi, on, at);
        return Math.round(10.0F * (before - harm - on.getHealth()));
    }

    /** Blows of 4, {ticks after the last, whose, at whom, from which side, what it does past its 4}: the last's time. */
    private static long blows(GameTestHelper helper, List<Player> who, List<Husk> whom, long at, int[]... blows) {
        List<Integer> did = new ArrayList<>(), should = new ArrayList<>();
        for (int[] each : blows) {
            did.add(blow(who.get(each[1]), whom.get(each[2]), each[3], 4.0F, at += each[0]));
            should.add(each[4]);
        }
        helper.assertTrue(did.equals(should), "past their harm the blows did " + did + ", not " + should);
        return at;
    }

    /**
     * Another side moves the crest. It opens on the 20th tick and is gone on the 200th. After a second sting its side bears
     * none for 160 ticks. The front takes three, each a second after the last. A second sting costs 5% of 510, and nothing
     * else costs. Kills: any two blows; no opening, end or rest, or one a tick out; the front like the others; a side off by
     * a turn, or not a quarter.
     */
    @GameTest(template = "field")
    public static void twiceOnTheSameSideAndNotOnTwo(GameTestHelper helper) {
        Player soi = wielder(helper);
        Husk foe = husk(helper, 5, 0.0F);
        List<Side> west = Stream.of(0, -44, -46, -134, -136, 136, 134, 46, 44).map(round -> {
            GrimmjowKitTests.face(foe, 90.0F + round);
            return Side.of(foe, foe.position().add(-2.0, 0.0, 0.0));
        }).toList();
        helper.assertTrue(west.equals(List.of(Side.FRONT, Side.FRONT, Side.RIGHT, Side.RIGHT, Side.BACK, Side.BACK, Side.LEFT,
                Side.LEFT, Side.FRONT)), "turned round from the west, it has the west at its " + west);
        blows(helper, List.of(soi), List.of(foe), helper.getLevel().getGameTime(), new int[][] {
                {0, 0, 0, LEFT, 0}, {30, 0, 0, BACK, 0}, {30, 0, 0, LEFT, 0}, {19, 0, 0, LEFT, 0}, {1, 0, 0, LEFT, SURE},
                {159, 0, 0, LEFT, 0}, {1, 0, 0, LEFT, 0}, {19, 0, 0, LEFT, 0}, {1, 0, 0, LEFT, SURE},
                {200, 0, 0, BACK, 0}, {199, 0, 0, BACK, SURE}, {200, 0, 0, BACK, 0}, {200, 0, 0, BACK, 0},
                {199, 0, 0, BACK, SURE}, {200, 0, 0, FRONT, 0}, {20, 0, 0, FRONT, 0}, {19, 0, 0, FRONT, 0},
                {1, 0, 0, FRONT, SURE}});
        HollowPlayerTests.assertClose(helper, SoulLogic.get(soi).reiryoku(), 500.0 - 5 * 25.5, "what five leave him");
        helper.succeed();
    }

    /**
     * Two souls have each their own on one side, and once one has stung there twice neither lays a new one. A blow at another
     * body takes a soul's crest there. It turns with the body, goes as the blade is sealed, and waits for a soul that cannot
     * pay. Kills: one crest for all, or one for each body; a rest only for who stung; a mark on the world's side and not the
     * body's; one that outlasts the seal; a sting on credit, or a crest spent on none.
     */
    @GameTest(template = "field")
    public static void aCrestIsOneSoulsOnOneBody(GameTestHelper helper) {
        List<Player> souls = List.of(wielder(helper), wielder(helper));
        List<Husk> foes = List.of(husk(helper, 5, 70.0F), husk(helper, 11, 0.0F));
        Player soi = souls.getFirst();
        SoulData data = SoulLogic.get(soi);
        long at = blows(helper, souls, foes, helper.getLevel().getGameTime(), new int[][] {
                {0, 0, 0, LEFT, 0}, {15, 1, 0, LEFT, 0}, {5, 0, 0, LEFT, SURE}, {15, 1, 0, LEFT, SURE},
                {5, 0, 0, BACK, 0}, {20, 0, 0, BACK, SURE}, {10, 1, 0, BACK, 0}, {20, 1, 0, BACK, 0},
                {10, 0, 0, RIGHT, 0}, {50, 0, 1, RIGHT, 0}, {50, 0, 0, RIGHT, 0}, {50, 0, 0, RIGHT, SURE},
                {50, 0, 0, LEFT, 0}});
        GrimmjowKitTests.face(foes.getFirst(), 160.0F);
        at = blows(helper, souls, foes, at, new int[][] {{50, 0, 0, LEFT, SURE}, {50, 0, 1, LEFT, 0}});
        ShikaiEvents.forceSeal(soi, data, null);
        soi.tickCount += ShikaiEvents.SETTLE_TICKS;
        BankaiReleaseTests.released(helper, soi, ShikaiEvents.Result.RELEASED, "his Shikai again");
        at = blows(helper, souls, foes, at, new int[] {50, 0, 1, LEFT, 0});
        data.setReiryoku(25.9F); // It costs 25.5, and he keeps a half.
        at = blows(helper, souls, foes, at, new int[] {50, 0, 1, LEFT, 0});
        data.setReiryoku(26.1F);
        blows(helper, souls, foes, at, new int[] {50, 0, 1, LEFT, SURE});
        helper.succeed();
    }

    /**
     * A blow under 1, or one a shield takes, neither lays a crest nor stings on one. A real swing lays one on the husk it is
     * aimed at, though its sweep then takes the next. Kills: a crest before the harm is known; one for the last body swept;
     * none by the game's own attack.
     */
    @GameTest(template = "field")
    public static void aHardBodyBearsNoCrest(GameTestHelper helper) {
        Player soi = wielder(helper);
        List<Husk> foes = List.of(husk(helper, 5, 90.0F), husk(helper, 6, 90.0F), husk(helper, 11, 90.0F));
        Husk foe = foes.getFirst(), next = foes.get(1), shield = foes.getLast();
        shield.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        shield.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(8, () -> {
            long now = helper.getLevel().getGameTime();
            List<Player> he = List.of(soi);
            blow(soi, foe, BACK, 0.9F, now);
            blows(helper, he, foes, now, new int[] {20, 0, 0, BACK, 0});
            helper.assertTrue(blow(soi, foe, BACK, 0.9F, now + 45) == 0, "a blow under 1 stung on a crest");
            blows(helper, he, foes, now, new int[] {50, 0, 0, BACK, SURE});
            helper.assertTrue(shield.isBlocking(), "its shield is not up");
            soi.setPos(shield.position().add(-1.5, 0.0, 0.0));
            soi.attack(shield);
            shield.stopUsingItem();
            blows(helper, he, foes, now, new int[][] {{20, 0, 2, FRONT, 0}, {20, 0, 2, FRONT, 0}, {20, 0, 2, FRONT, SURE}});
            soi.setPos(foe.position().add(0.3, 0.0, -1.3)); // To the right of both, who face west.
            foe.invulnerableTime = 0;
            soi.attack(foe);
            helper.assertTrue(next.getHealth() < 1000.0F, "the swing swept nobody");
            blows(helper, he, foes, now, new int[] {20, 0, 0, RIGHT, SURE});
            helper.succeed();
        });
    }

    /**
     * A joined soul stung in the back is sent the mark there. As the crest opens it hears one click and is told, once, on
     * which side it lies. Kills: no word; one as it is laid, or at every tick; another side; a mark elsewhere.
     */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theMarkedIsToldOnWhichSide(GameTestHelper helper) {
        ServerPlayer marked = BankaiTests.join(helper, ZanpakutoTests.soul(SoulState.SHINIGAMI, 500.0F), false);
        BankaiSpiritTests.stand(helper, marked, new Vec3(8.0, 2.0, 8.0));
        Player soi = wielder(helper);
        SoulData data = SoulLogic.get(soi);
        helper.startSequence()
                .thenWaitUntil(() -> GateTests.patiently(helper, marked.tickCount > 61, "it cannot be hurt yet"))
                .thenExecute(() -> {
                    ServerLevel level = helper.getLevel();
                    long now = level.getGameTime();
                    boolean pvp = level.getServer().isPvpAllowed();
                    level.getServer().setPvpAllowed(true);
                    TestPlayers.watchEffects(marked);
                    blow(soi, marked, BACK, 2.0F, now);
                    level.getServer().setPvpAllowed(pvp);
                    List<Long> told = new ArrayList<>();
                    for (int tick = 0; tick < 40; tick++) {
                        if (tick == 20) {
                            told.add(told(marked));
                        }
                        Crests.tick(level, data, now + tick);
                    }
                    told.add(told(marked));
                    Set<Side> seen = new HashSet<>();
                    long clicks = 0;
                    for (Packet<?> sent : TestPlayers.takeEffects(marked)) {
                        if (sent instanceof ClientboundLevelParticlesPacket dust) {
                            seen.add(Side.of(marked, new Vec3(dust.getX(), dust.getY(), dust.getZ())));
                        } else if (sent instanceof ClientboundSoundPacket heard
                                && heard.getSound().value() == SoundEvents.TRIPWIRE_CLICK_ON) {
                            clicks++;
                        }
                    }
                    boolean words = Arrays.stream(Side.values()).allMatch(side -> Language.getInstance().has(
                            "message.bleach.crest." + side.name().toLowerCase(Locale.ROOT)));
                    helper.assertTrue(told.equals(List.of(0L, 1L)) && clicks == 1L && seen.equals(Set.of(Side.BACK)) && words,
                            "told, before and after, " + told + " times, by " + clicks + " clicks, it saw marks at " + seen
                                    + ", and every side has words: " + words);
                }).thenSucceed();
    }

    /** How often this soul has been told that a crest lies open on its back. */
    private static long told(ServerPlayer marked) {
        return TestPlayers.actionBar(marked).stream().filter(Component.translatable("message.bleach.crest.back")
                .withStyle(ChatFormatting.GOLD)::equals).count();
    }
}
