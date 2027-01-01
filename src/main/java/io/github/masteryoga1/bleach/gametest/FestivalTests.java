package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.FestivalCounter;
import io.github.masteryoga1.bleach.entity.FestivalProp;
import io.github.masteryoga1.bleach.entity.StallKeeper;
import io.github.masteryoga1.bleach.entity.TownFolk.Person;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.festival.FestivalMark;
import io.github.masteryoga1.bleach.festival.FestivalPlan;
import io.github.masteryoga1.bleach.festival.FestivalStalls;
import io.github.masteryoga1.bleach.festival.FestivalThing;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import io.github.masteryoga1.bleach.soul.WandenreichComing;
import io.github.masteryoga1.bleach.world.KarakuraFolk;
import io.github.masteryoga1.bleach.world.KarakuraFolk.Post;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The festival by Karakura Town's river: where it stands, when it is, what it does for who comes, and that nothing of it stays. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FestivalTests {
    private FestivalTests() {
    }

    /** In the town as it is built, every stall has ground and room, none stands in another, and who comes has a floor to stand on. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyStallHasRoomByTheRiver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = KarakuraTests.land(4);
        KarakuraTests.lay(level, corner);
        List<String> wrong = new ArrayList<>();
        List<FestivalPlan.Spot> solid = FestivalPlan.SPOTS.stream().filter(spot -> spot.thing().solid()).toList();
        for (FestivalPlan.Spot spot : FestivalPlan.SPOTS) {
            if (!Festival.free(level, spot, corner)) {
                wrong.add(spot.name() + " has no room");
            }
        }
        for (FestivalPlan.Spot one : solid) {
            solid.stream().filter(other -> other != one && room(one).inflate(1.0).intersects(room(other))).forEach(other -> wrong.add(one.name() + " stands by " + other.name()));
        }
        FestivalPlan.LIGHTS.stream().filter(light -> !level.getBlockState(corner.offset(light)).isAir()).forEach(light -> wrong.add("no light fits in " + light));
        Map<String, Vec3> places = new TreeMap<>();
        for (Person person : Person.values()) {
            Post post = FestivalPlan.post(person);
            if (post != null) {
                places.put(person.toString(), post.at());
            }
        }
        helper.assertTrue(places.size() == 8, "of them come to it: " + places.keySet());
        RandomSource random = RandomSource.create(7);
        for (int each = 0; each < 1000; each++) {
            BlockPos to = FestivalPlan.somewhere(random);
            places.put("a walk to " + to.toShortString(), Vec3.atBottomCenterOf(to));
        }
        FestivalPlan.ways().forEach(way -> places.put("a way from " + way.toShortString(), Vec3.atBottomCenterOf(way)));
        places.forEach((who, at) -> {
            Vec3 there = Vec3.atLowerCornerOf(corner).add(at);
            AABB body = new AABB(there.x - 0.3, there.y + 0.5, there.z - 0.3, there.x + 0.3, there.y + 1.9, there.z + 0.3);
            if (!level.getBlockState(BlockPos.containing(there).below()).blocksMotion() || !level.noBlockCollision(null, body)) {
                wrong.add(who + " cannot stand");
            }
            solid.stream().filter(spot -> room(spot).move(Vec3.atLowerCornerOf(corner)).intersects(body)).forEach(spot -> wrong.add(who + " stands in " + spot.name()));
        });
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong.stream().limit(14).toList());
        helper.succeed();
    }

    private static AABB room(FestivalPlan.Spot spot) {
        return spot.thing().room(spot.at().x, spot.at().y, spot.at().z, spot.yaw());
    }

    /** One every fourth evening, one more for who calls, none twice on a day; and a world remembers all of it. */
    @GameTest(template = "empty")
    public static void festivalKeepsItsDays(GameTestHelper helper) {
        FestivalMark mark = new FestivalMark();
        List<Long> days = new ArrayList<>();
        for (long day = 0; day < 12; day++) {
            if (Festival.isOn(mark, day)) {
                days.add(day);
            }
        }
        helper.assertTrue(days.equals(List.of(2L, 6L, 10L)), "it is on the days " + days);
        mark.call(3);
        helper.assertTrue(Festival.isOn(mark, 3) && !Festival.isOn(mark, 4) && !mark.on(), "nobody came who was called");
        mark.begin(-500, true);
        FestivalMark read = FestivalMark.load(mark.save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.assertTrue(read.on() && read.began() == -500 && read.forced() && Festival.isOn(read, 3), "a world that is saved forgets it");
        read.end(3);
        helper.assertTrue(!read.on() && !read.forced() && !Festival.isOn(read, 3) && Festival.isOn(read, 6), "there are two on one day");
        FestivalMark old = FestivalMark.load(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertTrue(!old.on() && !Festival.isOn(old, 0) && Festival.isOn(old, 2), "a world of before has a strange one");
        helper.succeed();
    }

    /** What the stalls sell costs something and is something, and everything said there has words. */
    @GameTest(template = "empty")
    public static void festivalStallsSellForEmeralds(GameTestHelper helper) {
        for (FestivalThing stall : List.of(FestivalThing.FOOD, FestivalThing.FIREWORKS)) {
            List<MerchantOffer> offers = FestivalCounter.offers(stall);
            helper.assertTrue(offers.size() == (stall == FestivalThing.FOOD ? 6 : 15), stall + " sells " + offers.size() + " things");
            for (MerchantOffer offer : offers) {
                helper.assertTrue(offer.getCostA().is(Items.EMERALD) && !offer.getResult().isEmpty() && !offer.isOutOfStock(), stall + " gives " + offer.getResult() + " for " + offer.getCostA());
            }
        }
        List<String> keys = new ArrayList<>(List.of("container.bleach.festival.food", "container.bleach.festival.fireworks", "title.bleach.festival", "title.bleach.festival.sub", "tooltip.bleach.festival_poster",
                "commands.bleach.festival.start", "commands.bleach.festival.finale", "commands.bleach.festival.stop"));
        for (String line : List.of("begins", "ends", "tonight", "welcome", "welcome.spirit", "finale", "treat", "no_town", "already", "not_on", "trouble", "planned.tonight", "planned.tomorrow", "called.tonight", "called.tomorrow",
                "news.on", "news.great", "news.over", "news.none", "news.tonight", "news.tomorrow", "news.days")) {
            keys.add("message.bleach.festival." + line);
        }
        List<String> missing = keys.stream().filter(key -> !Language.getInstance().has(key)).toList();
        helper.assertTrue(missing.isEmpty(), "no words for " + missing);
        helper.succeed();
    }

    /**
     * One from its first tick to its last, in a batch of its own, as there is one in a world at a time: its stall stands with somebody
     * behind it, gives the first snack for nothing, nobody fights there, the great fireworks are seen, and then all of it is gone.
     */
    @GameTest(template = "field", batch = "festival", timeoutTicks = 300)
    public static void festivalComesAndGoes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos stall = helper.absolutePos(new BlockPos(12, 2, 8)), corner = stall.subtract(BlockPos.containing(FestivalPlan.SPOTS.get(1).at())), light = corner.offset(FestivalPlan.LIGHTS.get(1));
        for (BlockPos ground : BlockPos.betweenClosed(stall.offset(-3, -1, -3), stall.offset(2, -1, 3))) {
            level.setBlockAndUpdate(ground, Blocks.GRASS_BLOCK.defaultBlockState());
        }
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(8.5, 2.0, 8.5));
        visitor.addItem(new ItemStack(Items.EMERALD, 3));
        FestivalMark mark = FestivalMark.get(level);
        KarakuraTown.found(level, corner);
        Runnable over = () -> {
            mark.forget();
            KarakuraTown.found(level, null);
        };
        try {
            helper.assertTrue(!Festival.near(visitor) && !WandenreichComing.busy(visitor) && Festival.age(level) == -1, "there is one before it begins");
            helper.assertTrue(Festival.call(visitor) == null && mark.called() >= 0 && Festival.call(visitor) != null, "nobody can call for one, or for two on a day");
            // One begun by a command on the evening of another is that one.
            long time = level.getDayTime();
            level.setDayTime(2 * 24000 + 12000);
            Festival.begin(level, corner, 0, true);
            Festival.end(level);
            boolean once = mark.held() == 2 && !Festival.isOn(mark, 2);
            level.setDayTime(time);
            helper.assertTrue(once, "a second one follows at once, as the last was on day " + mark.held());
            Festival.begin(level, corner, 0, true);
            Festival.set(level, corner);
            Festival.set(level, corner);
            List<FestivalProp> props = helper.getEntities(ModEntities.FESTIVAL_PROP.get()).stream().filter(prop -> prop.thing() == FestivalThing.FOOD).toList();
            List<StallKeeper> keepers = helper.getEntities(ModEntities.STALL_KEEPER.get());
            helper.assertTrue(props.size() == 1 && keepers.size() == 1 && keepers.getFirst().look() == TownLook.HAPPI_WOMAN, "there stand " + props + " and " + keepers);
            helper.assertTrue(level.getBlockState(light).is(ModBlocks.FESTIVAL_LIGHT), "no lantern shines at " + light + " but " + level.getBlockState(light));
            FestivalProp food = props.getFirst();
            helper.assertTrue(food.canBeCollidedWith() && food.getBoundingBox().getXsize() < food.getBoundingBox().getZsize() && food.getBoundingBox().contains(keepers.getFirst().position().add(0.0, 0.1, 0.0)),
                    "the stall is " + food.getBoundingBox() + " and its keeper at " + keepers.getFirst().position());
            helper.assertTrue(Festival.near(visitor) && WandenreichComing.busy(visitor) && TownTrouble.refusal(visitor) != null, "there may be a fight at it");
            helper.assertTrue(KarakuraFolk.post(Person.YUZU, level).place().equals("festival") && !KarakuraFolk.post(Person.RYUKEN, level).place().equals("festival"), "the wrong ones come to it");
            food.interact(visitor, InteractionHand.MAIN_HAND);
            FestivalStalls.use(visitor, food);
            int snacks = visitor.getInventory().countItem(ModItems.CANDY_APPLE.get()) + visitor.getInventory().countItem(ModItems.COTTON_CANDY.get()) + visitor.getInventory().countItem(ModItems.TAKOYAKI.get());
            helper.assertTrue(snacks == 1 && visitor.containerMenu != visitor.inventoryMenu, "for nothing there were " + snacks + " snacks, and the counter is " + visitor.containerMenu);
            visitor.closeContainer();
            helper.assertTrue(!food.hurt(level.damageSources().playerAttack(visitor), 100.0F) && !food.isRemoved(), "it can be broken");
        } catch (RuntimeException failed) {
            over.run();
            throw failed;
        }
        helper.onEachTick(() -> {
            if (mark.on()) {
                Festival.tick(level);
            }
        });
        helper.runAfterDelay(25, () -> {
            check(helper, over, Milestones.has(visitor, Milestones.FESTIVAL) && !Milestones.has(visitor, Milestones.FESTIVAL_FINALE), "who came has not come, or has seen what was not there yet");
            Festival.skipTo(level, Festival.FINALE + 600);
        });
        helper.runAfterDelay(50, () -> {
            check(helper, over, Festival.finale(level) && Milestones.has(visitor, Milestones.FESTIVAL_FINALE), "nobody saw the great fireworks");
            Festival.skipTo(level, Festival.END - 5);
        });
        helper.runAfterDelay(150, () -> {
            boolean gone = helper.getEntities(ModEntities.FESTIVAL_PROP.get()).isEmpty() && helper.getEntities(ModEntities.STALL_KEEPER.get()).isEmpty();
            check(helper, over, !Festival.on(level) && gone && level.getBlockState(light).is(Blocks.AIR), "of it is left: " + level.getBlockState(light) + (gone ? "" : " and a stall"));
            over.run();
            helper.succeed();
        });
    }

    private static void check(GameTestHelper helper, Runnable over, boolean well, String why) {
        if (!well) {
            over.run();
        }
        helper.assertTrue(well, why);
    }
}
