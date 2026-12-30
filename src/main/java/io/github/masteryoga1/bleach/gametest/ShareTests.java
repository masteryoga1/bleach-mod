package io.github.masteryoga1.bleach.gametest;

import static io.github.masteryoga1.bleach.gametest.AspectTests.foe;
import static io.github.masteryoga1.bleach.gametest.AspectTests.lost;

import com.mojang.serialization.JsonOps;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Invader;
import io.github.masteryoga1.bleach.entity.JackpotKnuckle;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.entity.XcutionMember.Person;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.AdvancedArt;
import io.github.masteryoga1.bleach.soul.FullbringEvents;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.FullbringProgress;
import io.github.masteryoga1.bleach.soul.FullbringShare;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ShareEvents;
import io.github.masteryoga1.bleach.soul.ShareLogic;
import io.github.masteryoga1.bleach.soul.ShareRecord;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TheLove;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoKey;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The shares of Xcution's Fullbrings: who has one, when it answers, and what each does. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ShareTests {
    private ShareTests() {
    }

    /** A Fullbringer of 900 reiryoku that cherishes this, joined to the test and looking south. */
    private static ServerPlayer fullbringer(GameTestHelper helper, ItemStack object, EquipmentSlot slot, int tier) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, AspectTests.STAND);
        SoulData data = ShinigamiTests.soul(SoulState.HUMAN, 900.0F);
        UUID id = UUID.randomUUID();
        data.setFullbring(new FullbringProgress(true, Optional.of(id)));
        data.setTier(PowerPath.FULLBRING, tier);
        player.setData(SoulAttachments.SOUL, data);
        object.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(player.getUUID(), id, 20));
        player.setItemSlot(slot, object);
        return player;
    }

    private static void beats(ServerPlayer soul, Person... persons) {
        for (Person person : persons) {
            soul.setData(SoulAttachments.XCUTION, soul.getData(SoulAttachments.XCUTION).withBeaten(person, true));
        }
        ShareEvents.heed(soul, SoulLogic.get(soul));
    }

    private static void draws(ServerPlayer soul) {
        FullbringEvents.onKey(soul, SoulLogic.get(soul), ZanpakutoKey.RELEASE);
        AspectTests.face(soul, 0.0F, 0.0F);
    }

    /** Whoever beats one has its share once its own Fullbring is awake, however late; the key goes from one to the next; and all is kept. */
    @GameTest(template = "field")
    public static void whoBeatsOneHasAShareOfItsPower(GameTestHelper helper) {
        ServerPlayer soul = fullbringer(helper, new ItemStack(Items.CLOCK), EquipmentSlot.OFFHAND, 0);
        SoulData data = SoulLogic.get(soul);
        beats(soul, Person.GIRIKO);
        helper.assertTrue(ShareLogic.won(data).isEmpty() && ShareLogic.borne(data).isEmpty(), "one asleep has " + ShareLogic.won(data));
        data.setTier(PowerPath.FULLBRING, FullbringLogic.AWAKENED);
        ShareEvents.heed(soul, data);
        helper.assertTrue(ShareLogic.won(data).equals(List.of(FullbringShare.TIME_TELLS_NO_LIES)), "awake it has " + ShareLogic.won(data));
        beats(soul, Person.JACKIE);
        helper.assertTrue(ShareLogic.won(data).size() == 2 && ShareLogic.borne(data).orElseThrow() == FullbringShare.DIRTY_BOOTS, "it bears " + ShareLogic.borne(data));
        soul.setShiftKeyDown(true);
        AdvancedArt.onKey(soul);
        helper.assertTrue(ShareLogic.borne(data).orElseThrow() == FullbringShare.TIME_TELLS_NO_LIES, "after the key it bears " + ShareLogic.borne(data));
        ShareLogic.set(data, ShareLogic.record(data).withMastered(FullbringShare.DIRTY_BOOTS, 40));
        FullbringProgress progress = data.fullbring().withMastery(7).withCherished(UUID.randomUUID());
        FullbringProgress read = FullbringProgress.CODEC.parse(JsonOps.INSTANCE, FullbringProgress.CODEC.encodeStart(JsonOps.INSTANCE, progress).getOrThrow())
                .getOrThrow();
        helper.assertTrue(read.equals(progress) && read.shares().mastered(FullbringShare.DIRTY_BOOTS) == 40, "read again it is " + read);
        for (FullbringShare share : FullbringShare.values()) {
            helper.assertTrue(FullbringShare.of(share.person()).orElseThrow() == share && ShareLogic.harm(soul, data, share, true)
                    > ShareLogic.harm(soul, data, share, false), share + " is no stronger in Complete Fullbring");
        }
        helper.succeed();
    }

    /** It answers only while the soul's own Fullbring is drawn out, is paid for, rests, and is learned by use. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void aShareAnswersOnlyADrawnFullbring(GameTestHelper helper) {
        ServerPlayer soul = fullbringer(helper, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND, 1);
        SoulData data = SoulLogic.get(soul);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 8.5));
        long now = helper.getLevel().getGameTime();
        AspectTests.face(soul, 0.0F, 0.0F);
        beats(soul, Person.RIRUKA);
        helper.assertFalse(ShareEvents.press(soul, data, now), "it answers one sealed");
        // To one who may do more with this key it says what to do first, and nothing of zanpakutō and bare hands.
        data.setTier(PowerPath.SHINIGAMI, 1);
        AdvancedArt.onKey(soul);
        helper.assertTrue(BankaiReleaseTests.lastSaid(soul, "message.bleach.share.sealed"), "a Substitute with a sealed sword in hand is told something else");
        draws(soul);
        float weapon = ShareLogic.harm(soul, data, FullbringShare.DOLLHOUSE, false), had = data.reiryoku();
        data.setReiryoku(5.0F);
        helper.assertFalse(ShareEvents.press(soul, data, now), "it answers one with no reiryoku");
        data.setReiryoku(had);
        helper.assertTrue(ShareEvents.press(soul, data, now), "it does not answer");
        HollowPlayerTests.assertClose(helper, had - data.reiryoku(), ShareLogic.cost(data, FullbringShare.DOLLHOUSE), "what it cost");
        HollowPlayerTests.assertClose(helper, lost(foe), weapon, "what the heart did");
        helper.assertTrue(foe.hasEffect(ModEffects.DOLL) && foe.getScale() < 0.5F, "the foe is no doll but " + foe.getScale());
        helper.assertTrue(ShareLogic.record(data).mastered(FullbringShare.DOLLHOUSE) == 2 && DangaiTests.earned(soul, "share")
                && ShareLogic.record(data).readyAt() == now + ShareLogic.rest(data, FullbringShare.DOLLHOUSE) + restsLess(data), "it learned " + ShareLogic.record(data));
        helper.assertFalse(ShareEvents.press(soul, data, now + 20), "it answers at once again");
        ShareLogic.set(data, ShareLogic.record(data).withMastered(FullbringShare.DOLLHOUSE, 99).rested());
        helper.assertTrue(ShareEvents.press(soul, data, now) && DangaiTests.earned(soul, "share_mastered"), "it does not master it");
        // One that nothing harms is no doll either.
        foe.removeEffect(ModEffects.DOLL);
        foe.setInvulnerable(true);
        ShareLogic.set(data, ShareLogic.record(data).rested());
        helper.assertTrue(ShareEvents.press(soul, data, now) && !foe.hasEffect(ModEffects.DOLL), "one that nothing harms is a doll");
        // A keepsake is of Riruka's kind, a sword is not.
        ServerPlayer other = fullbringer(helper, new ItemStack(Items.BOOK), EquipmentSlot.OFFHAND, 1);
        HollowPlayerTests.assertClose(helper, ShareLogic.harm(other, SoulLogic.get(other), FullbringShare.DOLLHOUSE, false), weapon * 1.25, "with a book");
        helper.succeed();
    }

    /** What the two points it learns by the call itself take off the next rest. */
    private static int restsLess(SoulData data) {
        return Math.round(FullbringShare.DOLLHOUSE.rest()) - ShareLogic.rest(data, FullbringShare.DOLLHOUSE);
    }

    /** One that has a share and draws out its object, its first call of it made here. */
    private static GameTestSequence calls(GameTestHelper helper, ServerPlayer soul, Person whose) {
        return helper.startSequence().thenExecuteAfter(SchriftTests.LANDED, () -> {
            beats(soul, whose);
            draws(soul);
            helper.assertTrue(ShareEvents.press(soul, SoulLogic.get(soul), helper.getLevel().getGameTime()), whose + "'s does not answer");
        });
    }

    /** Time takes its due after four seconds: more for what the foe has lost by then. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void timeTakesItsDue(GameTestHelper helper) {
        ServerPlayer soul = fullbringer(helper, new ItemStack(Items.CLOCK), EquipmentSlot.OFFHAND, FullbringLogic.COMPLETE);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 8.5)), beside = foe(helper, new Vec3(10.0, 2.0, 9.5));
        calls(helper, soul, Person.GIRIKO).thenExecuteAfter(40, () -> {
            helper.assertTrue(lost(foe) == 0.0F, "it is taken before its time");
            foe.setHealth(foe.getHealth() - 10.0F);
        }).thenWaitUntil(() -> helper.assertTrue(lost(foe) > 10.5F, "nothing is taken")).thenExecute(() -> {
            float harm = ShareLogic.harm(soul, SoulLogic.get(soul), FullbringShare.TIME_TELLS_NO_LIES, true);
            HollowPlayerTests.assertClose(helper, lost(foe), 10.0 + harm + 5.0, "what the foe lost");
            HollowPlayerTests.assertClose(helper, lost(beside), harm, "what the one beside it lost");
        }).thenSucceed();
    }

    /** Up, and down on all that stand about. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void bootsComeDownOnAll(GameTestHelper helper) {
        ServerPlayer soul = fullbringer(helper, new ItemStack(Items.IRON_BOOTS), EquipmentSlot.FEET, 1);
        Mob near = foe(helper, new Vec3(8.5, 2.0, 6.0)), far = foe(helper, new Vec3(8.5, 2.0, 14.5));
        near.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0);
        calls(helper, soul, Person.JACKIE).thenExecute(() -> {
            helper.assertTrue(soul.getDeltaMovement().y > 0.8, "it does not leap");
            helper.assertTrue(lost(near) == 0.0F, "it struck before it came down");
            // With no client to rise, the server has it down again as soon as its speed is spent, some 12 ticks on.
        }).thenExecuteAfter(8, () -> helper.assertTrue(lost(near) == 0.0F, "it struck in the air")).thenWaitUntil(() -> helper.assertTrue(lost(near) > 0.0F, "it strikes nobody")).thenExecute(() -> {
            HollowPlayerTests.assertClose(helper, lost(near), ShareLogic.harm(soul, SoulLogic.get(soul), FullbringShare.DIRTY_BOOTS, false), "what the stomp did");
            helper.assertTrue(near.getDeltaMovement().y > 0.2 && lost(far) == 0.0F, "it stands as it stood, or one far off is struck");
        }).thenSucceed();
    }

    /** Each invader takes a blow for its player and strikes back; and all are gone as its Fullbring is sealed. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void invadersTakeTheBlow(GameTestHelper helper) {
        ServerPlayer soul = fullbringer(helper, new ItemStack(Items.BOOK), EquipmentSlot.OFFHAND, 1);
        Mob foe = foe(helper, new Vec3(8.5, 2.0, 5.5));
        calls(helper, soul, Person.YUKIO).thenExecuteAfter(3, () -> {
            List<Invader> about = invaders(helper);
            helper.assertTrue(about.size() == 3 && about.stream().allMatch(each -> each.distanceTo(soul) < 3.0F && !each.isPickable()), "about it go " + about);
            helper.assertFalse(about.getFirst().hurt(soul.damageSources().playerAttack(soul), 5.0F), "it struck down its own");
            float had = soul.getHealth();
            SchriftTests.wound(foe, soul, 6.0F);
            // One as weak right after it is as none, as it is for anybody who has just been struck.
            SchriftTests.wound(foe, soul, 5.0F);
            helper.assertTrue(soul.getHealth() == had && !SpiritProjectiles.mayStrike(foe, about.getFirst()), "the blow reached it, or an art may strike its guard");
            HollowPlayerTests.assertClose(helper, lost(foe), ShareLogic.harm(soul, SoulLogic.get(soul), FullbringShare.INVADERS_MUST_DIE, false), "what it did back");
        }).thenExecuteAfter(2, () -> {
            helper.assertTrue(invaders(helper).size() == 2, "there are left " + invaders(helper));
            // One can take only so much of a blow.
            SchriftTests.wound(foe, soul, ShareLogic.harm(soul, SoulLogic.get(soul), FullbringShare.INVADERS_MUST_DIE, false) * 1.5F + 4.0F);
            helper.assertTrue(soul.getHealth() < soul.getMaxHealth() && soul.isAlive(), "a great blow did not reach it, or all of it did");
            FullbringEvents.onKey(soul, SoulLogic.get(soul), ZanpakutoKey.SEAL);
        }).thenExecuteAfter(3, () -> helper.assertTrue(invaders(helper).isEmpty(), "sealed, it has " + invaders(helper))).thenSucceed();
    }

    private static List<Invader> invaders(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Invader.class, helper.getBounds().inflate(4.0), Entity::isAlive);
    }

    /** The reels stop, and the punch is worth what they show. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void theReelsSayWhatAPunchIsWorth(GameTestHelper helper) {
        ServerPlayer soul = fullbringer(helper, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND, 1);
        Mob near = foe(helper, new Vec3(8.5, 2.0, 6.0)), behind = foe(helper, new Vec3(8.5, 2.0, 1.2));
        calls(helper, soul, Person.MOE).thenExecuteAfter(5, () -> helper.assertTrue(lost(near) == 0.0F, "it struck before the reels stood"))
                .thenWaitUntil(() -> helper.assertTrue(lost(near) > 0.0F, "it strikes nobody")).thenExecute(() -> {
                    double worth = lost(near) / ShareLogic.harm(soul, SoulLogic.get(soul), FullbringShare.JACKPOT_KNUCKLE, false);
                    helper.assertTrue(Stream.of(0, 1, 2, 3).anyMatch(i -> Math.abs(JackpotKnuckle.WORTH[i] - worth) < 0.02), "it is worth " + worth);
                    helper.assertTrue(lost(behind) == 0.0F, "it struck one behind");
                }).thenSucceed();
    }

    /** Whom the blade cuts was its bearer's friend all along: it does it no harm and strikes its foes, until the bearer strikes it. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void aFoeThatWasAFriendAllAlong(GameTestHelper helper) {
        ServerPlayer soul = fullbringer(helper, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND, 1);
        Mob near = foe(helper, new Vec3(8.5, 2.0, 6.0)), other = foe(helper, new Vec3(8.5, 2.0, 7.4));
        float[] cut = {0.0F};
        calls(helper, soul, Person.TSUKISHIMA).thenExecute(() -> {
            cut[0] = lost(near);
            // It has learned a little by the call itself.
            float now = ShareLogic.harm(soul, SoulLogic.get(soul), FullbringShare.BOOK_OF_THE_END, false);
            helper.assertTrue(cut[0] <= now && cut[0] > now * 0.98F, "the cut did " + cut[0] + ", not " + now);
            helper.assertTrue(TheLove.his(soul).equals(List.of(near)) && lost(other) == 0.0F, "friends with it are " + TheLove.his(soul));
            SchriftTests.wound(near, soul, 5.0F);
            helper.assertTrue(soul.getHealth() == soul.getMaxHealth(), "its friend harms it");
        }).thenWaitUntil(() -> helper.assertTrue(lost(other) > 0.0F, "its friend strikes nobody")).thenExecute(() -> {
            helper.assertTrue(lost(other) >= cut[0] * 0.5F && lost(other) <= cut[0] * 1.05F && lost(near) == cut[0], "its friend does " + lost(other));
            near.invulnerableTime = 0;
            soul.attack(near);
            helper.assertTrue(TheLove.his(soul).isEmpty(), "struck, it is a friend still");
        }).thenSucceed();
    }

    /** The great sword strikes all before its bearer, and in Complete Fullbring those far off too; none behind. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void aSwordAsLongAsItsBearer(GameTestHelper helper) {
        GameTestSequence steps = helper.startSequence();
        for (int tier : new int[] {FullbringLogic.AWAKENED, FullbringLogic.COMPLETE}) {
            ServerPlayer[] soul = {null};
            Mob[] foes = {null, null, null};
            steps = steps.thenExecute(() -> {
                soul[0] = fullbringer(helper, new ItemStack(Items.IRON_SWORD), EquipmentSlot.MAINHAND, tier);
                foes[0] = foe(helper, new Vec3(10.0, 2.0, 6.0));
                foes[1] = foe(helper, new Vec3(8.5, 2.0, 14.5));
                foes[2] = foe(helper, new Vec3(8.5, 2.0, 1.2));
            }).thenExecuteAfter(SchriftTests.LANDED, () -> {
                beats(soul[0], Person.GINJO);
                draws(soul[0]);
                boolean full = tier == FullbringLogic.COMPLETE;
                float harm = ShareLogic.harm(soul[0], SoulLogic.get(soul[0]), FullbringShare.CROSS_OF_SCAFFOLD, full);
                helper.assertTrue(ShareEvents.press(soul[0], SoulLogic.get(soul[0]), helper.getLevel().getGameTime()), "it does not answer");
                HollowPlayerTests.assertClose(helper, lost(foes[0]), harm, "what the swing did");
                helper.assertTrue(lost(foes[1]) > 0.0F == full && lost(foes[2]) == 0.0F, "one far off lost " + lost(foes[1]) + ", one behind " + lost(foes[2]));
                for (Mob each : foes) {
                    each.discard();
                }
                soul[0].discard();
            });
        }
        steps.thenSucceed();
    }
}
