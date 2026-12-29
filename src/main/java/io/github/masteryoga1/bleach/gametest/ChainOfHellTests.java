package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.HellHook;
import io.github.masteryoga1.bleach.entity.Kushanada;
import io.github.masteryoga1.bleach.entity.Togabito;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Chain of Hell: whom its hook drags, what it holds fast to, who may throw it, and the links it is forged of. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class ChainOfHellTests {
    private ChainOfHellTests() {
    }

    /** A joined Shinigami here, looking along +z, the chain in hand. */
    private static ServerPlayer thrower(GameTestHelper helper, Vec3 at) {
        ServerPlayer soul = TogabitoTests.soul(helper, at);
        soul.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHAIN_OF_HELL.get()));
        return soul;
    }

    private static void use(Player soul) {
        soul.getMainHandItem().use(soul.level(), soul, InteractionHand.MAIN_HAND);
    }

    /** A light foe is struck and dragged to the thrower's side, and the hook comes home. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theChainDragsALightFoe(GameTestHelper helper) {
        ServerPlayer soul = thrower(helper, new Vec3(7.5, 2.0, 2.5));
        Togabito wretch = helper.spawn(ModEntities.TOGABITO.get(), new Vec3(7.5, 2.0, 12.5));
        wretch.become(Togabito.Kind.WRETCH);
        wretch.goalSelector.removeAllGoals(goal -> true);
        wretch.targetSelector.removeAllGoals(goal -> true);
        helper.runAtTickTime(5, () -> use(soul));
        helper.succeedWhen(() -> helper.assertTrue(wretch.getHealth() < wretch.getMaxHealth() && wretch.distanceTo(soul) < 3.0F
                && HellHook.of(soul) == null, "the sinner is " + wretch.distanceTo(soul) + " blocks off at " + wretch.getHealth()));
    }

    /** Ground and a giant hold it fast, and are not dragged; a second use lets it go. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theChainHoldsFastToWhatIsHeavy(GameTestHelper helper) {
        ServerPlayer soul = thrower(helper, new Vec3(3.5, 2.0, 2.5));
        ServerPlayer other = thrower(helper, new Vec3(12.5, 2.0, 2.5));
        for (int y = 2; y < 6; y++) {
            helper.setBlock(3, y, 12, Blocks.STONE);
        }
        Kushanada warden = helper.spawnWithNoFreeWill(ModEntities.KUSHANADA.get(), new Vec3(12.5, 2.0, 12.0));
        Vec3 stood = warden.position();
        helper.assertTrue(HellHook.heavy(warden) && !HellHook.heavy(TogabitoTests.sinner(helper, Togabito.Kind.WRETCH,
                new Vec3(8.0, 2.0, 1.5))), "a warden is light, or a wretch heavy");
        helper.assertTrue(HellHook.heavy(ModEntities.GRIMMJOW.get().create(helper.getLevel())), "a boss is dragged about");
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    use(soul);
                    use(other);
                })
                .thenExecuteAfter(10, () -> {
                    HellHook ground = HellHook.of(soul), giant = HellHook.of(other);
                    helper.assertTrue(ground != null && ground.state() == HellHook.State.HOLDS && giant != null
                                    && giant.state() == HellHook.State.HOLDS && warden.getHealth() < warden.getMaxHealth(),
                            "the hooks do not hold: " + (ground == null ? null : ground.state()) + ", "
                                    + (giant == null ? null : giant.state()));
                    helper.assertFalse(soul.getCooldowns().isOnCooldown(ModItems.CHAIN_OF_HELL.get()), "the chain cannot be let go");
                    use(soul);
                    helper.assertTrue(ground.state() == HellHook.State.HOME && soul.getCooldowns()
                            .isOnCooldown(ModItems.CHAIN_OF_HELL.get()), "the hook called back still holds, or is thrown at once");
                })
                .thenWaitUntil(() -> helper.assertTrue(HellHook.of(soul) == null && HellHook.of(other) == null,
                        "a hook never came home"))
                .thenExecute(() -> helper.assertTrue(warden.position().closerThan(stood, 0.1), "the chain dragged a giant"))
                .thenSucceed();
    }

    /** It answers no one who cannot see spirits, and goes when its thrower puts the chain away. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theChainAnswersThoseWhoSee(GameTestHelper helper) {
        Player unaware = helper.makeMockPlayer(GameType.SURVIVAL);
        unaware.moveTo(helper.absoluteVec(new Vec3(3.5, 2.0, 2.5)));
        unaware.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHAIN_OF_HELL.get()));
        helper.assertFalse(SoulLogic.seesSpirits(unaware), "a mock player sees spirits");
        helper.assertTrue(unaware.getMainHandItem().is(ItemTags.DURABILITY_ENCHANTABLE), "the chain takes no Unbreaking");
        use(unaware);
        helper.assertTrue(HellHook.of(unaware) == null, "the chain answered one that sees no spirits");
        ServerPlayer soul = thrower(helper, new Vec3(12.5, 2.0, 2.5));
        helper.runAfterDelay(5, () -> {
            use(soul);
            helper.assertTrue(HellHook.of(soul) != null && soul.getMainHandItem().getDamageValue() == 1, "the chain was not thrown");
            soul.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(HellHook.of(soul) == null, "the hook is out with its chain put away");
            helper.succeed();
        });
    }

    /** A lasher and a brute always leave a link to whoever fells them; a warden three or more. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void thoseOfHellLeaveLinks(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(7.5, 2.0, 1.5));
        Kushanada warden = helper.spawnWithNoFreeWill(ModEntities.KUSHANADA.get(), new Vec3(9.5, 2.0, 11.0));
        helper.runAfterDelay(2, () -> {
            // Enough of each that the link any sinner leaves half the time does not hide one that is missing.
            for (int i = 0; i < 12; i++) {
                Togabito.Kind kind = i % 2 == 0 ? Togabito.Kind.LASHER : Togabito.Kind.BRUTE;
                int had = links(helper);
                TogabitoTests.sinner(helper, kind, new Vec3(2.5, 2.0, 4.5))
                        .hurt(helper.getLevel().damageSources().playerAttack(soul), 1000.0F);
                helper.assertTrue(links(helper) > had, "a " + kind + " left no link");
            }
            int before = links(helper);
            warden.hurt(helper.getLevel().damageSources().playerAttack(soul), 5000.0F);
            helper.assertTrue(links(helper) >= before + 3, "a warden left " + (links(helper) - before) + " links");
            helper.succeed();
        });
    }

    private static int links(GameTestHelper helper) {
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds());
        return items.stream().map(ItemEntity::getItem).filter(stack -> stack.is(ModItems.HELL_LINK.get()))
                .mapToInt(ItemStack::getCount).sum();
    }
}
