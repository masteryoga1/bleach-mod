package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DialogueView;
import io.github.masteryoga1.bleach.entity.NpcAction;
import io.github.masteryoga1.bleach.entity.RoyalGuard;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.ReiokyuTravel;
import io.github.masteryoga1.bleach.soul.RoyalGifts;
import io.github.masteryoga1.bleach.soul.RoyalRecord;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.ZanpakutoEvents;
import io.github.masteryoga1.bleach.soul.ZanpakutoLogic;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import io.github.masteryoga1.bleach.world.ReiokyuPlan.Island;
import io.github.masteryoga1.bleach.world.RoyalKeeper;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The five of the Royal Guard: who a summon brings, what they say, where they stand, and what their palaces do for a soul. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class RoyalGuardTests {
    private RoyalGuardTests() {
    }

    /** Each number brings its own Guard, bare of the garb other Shinigami wear, whom nothing harms, with words for every kind of soul. */
    @GameTest(template = "empty")
    public static void aSummonNamesTheGuard(GameTestHelper helper) {
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        for (RoyalGuard.Person person : RoyalGuard.Person.values()) {
            GateTests.run(helper.getLevel().getServer().createCommandSourceStack().withPosition(at),
                    "summon bleach:royal_guard ~ ~ ~ {Person:" + person.ordinal() + "}");
            List<RoyalGuard> come = helper.getLevel().getEntitiesOfClass(RoyalGuard.class, new AABB(at, at).inflate(0.5));
            try {
                helper.assertTrue(come.size() == 1 && come.getFirst().person() == person, person + " brought " + come);
                RoyalGuard guard = come.getFirst();
                helper.assertTrue(Language.getInstance().has("entity.bleach.royal_guard." + person.key())
                        && guard.saveWithoutId(new CompoundTag()).getInt("Person") == person.ordinal(), person + " has no name or is not kept");
                helper.assertTrue(guard.isInvulnerable() && !guard.hurt(helper.getLevel().damageSources().generic(), 5.0F) && !guard.canBeSeenAsEnemy()
                        && guard.getArmorCoverPercentage() == 0.0F && SoulKind.of(guard) == SoulKind.SHINIGAMI, person + " can be harmed, or wears something");
                for (SoulState state : SoulState.values()) {
                    SoulData soul = new SoulData();
                    SoulLogic.initialize(soul);
                    SoulLogic.changeState(soul, state);
                    String key = guard.speechKey(DialogueView.ROYAL, soul);
                    helper.assertTrue(guard.viewFor(soul, 0L) == DialogueView.ROYAL && Language.getInstance().has(key), key + " has no words");
                }
            } finally {
                QuincyArtsTests.discardAll(come);
            }
        }
        helper.succeed();
    }

    /** Each stands at its place while that is loaded, one of each; a carpet or a block set there lifts it, and one that is gone is made anew. */
    @GameTest(template = "field", timeoutTicks = 1200)
    public static void eachStandsInItsPalace(GameTestHelper helper) {
        ServerLevel palace = ReiokyuTests.palace(helper);
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        List<RoyalGuard> kept = new ArrayList<>();
        helper.startSequence().thenExecuteAfter(5, () -> helper.assertTrue(ReiokyuTravel.enter(soul), "the soul was not sent"))
                .thenWaitUntil(() -> GateTests.patiently(helper, ticking(palace), "the Guards' places never tick")).thenExecute(() -> {
            for (RoyalGuard.Person person : RoyalGuard.Person.values()) {
                RoyalGuard guard = RoyalKeeper.keep(palace, person);
                helper.assertTrue(guard != null && guard.person() == person && guard.position().closerThan(RoyalKeeper.post(person), 0.1)
                        && guard.getYRot() == RoyalKeeper.yaw(person), person + " stands at " + (guard == null ? null : guard.position()));
                helper.assertTrue(RoyalKeeper.keep(palace, person) == guard, person + " was made twice");
                List<Vec3> marks = RoyalKeeper.openMarks(guard);
                helper.assertTrue(marks.size() == 2 && marks.getFirst().closerThan(marks.getLast(), 11.0), person + " would cross blades at " + marks);
                kept.add(guard);
            }
        }).thenExecuteAfter(5, () -> {
            for (RoyalGuard guard : kept) {
                helper.assertTrue(guard.isAlive() && palace.getEntity(RoyalKeeper.id(guard.person())) == guard
                        && guard.position().closerThan(RoyalKeeper.post(guard.person()), 0.1), guard.person() + " went to " + guard.position());
            }
            RoyalGuard ichibe = kept.getLast();
            helper.assertTrue(ichibe.getBbHeight() > 2.3F, "Ichibē is " + ichibe.getBbHeight() + " high");
            BlockPos seat = ReiokyuPlan.SEATS.get(Island.ICHIBE);
            palace.setBlockAndUpdate(seat, Blocks.STONE.defaultBlockState());
            helper.assertTrue(RoyalKeeper.keep(palace, RoyalGuard.Person.ICHIBE) == ichibe && ichibe.getY() == seat.getY() + 1.0, "with a block at his place he is at " + ichibe.position());
            palace.setBlockAndUpdate(seat, Blocks.AIR.defaultBlockState());
            helper.assertTrue(RoyalKeeper.keep(palace, RoyalGuard.Person.ICHIBE) == ichibe && ichibe.getY() == seat.getY(), "he did not come down again");
            palace.setBlockAndUpdate(seat, Blocks.WATER.defaultBlockState());
            palace.setBlockAndUpdate(seat.above(2), Blocks.STONE.defaultBlockState());
            helper.assertTrue(RoyalKeeper.keep(palace, RoyalGuard.Person.ICHIBE) == ichibe && ichibe.isAlive(), "water at his feet sent him away");
            ichibe.discard();
        }).thenExecuteAfter(2, () -> {
            RoyalGuard anew = RoyalKeeper.keep(palace, RoyalGuard.Person.ICHIBE);
            BlockPos seat = ReiokyuPlan.SEATS.get(Island.ICHIBE);
            palace.setBlockAndUpdate(seat.above(2), Blocks.AIR.defaultBlockState());
            palace.setBlockAndUpdate(seat, Blocks.AIR.defaultBlockState());
            helper.assertTrue(anew != null && anew != kept.getLast(), "he was not made anew, with water at his place");
            QuincyArtsTests.discardAll(kept);
            anew.discard();
        }).thenSucceed();
    }

    private static boolean ticking(ServerLevel palace) {
        boolean ticks = true;
        for (BlockPos seat : ReiokyuPlan.SEATS.values()) {
            palace.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(seat), 3, seat);
            ticks &= palace.isPositionEntityTicking(seat) && palace.areEntitiesLoaded(ChunkPos.asLong(seat));
        }
        return ticks;
    }

    /** The white spring mends a soul and draws its ills out; the red one fills its reiryoku; on dry ground by them nothing does. */
    @GameTest(template = "field", timeoutTicks = 1200)
    public static void theSpringsHeal(GameTestHelper helper) {
        ServerLevel palace = ReiokyuTests.palace(helper);
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        SoulData data = SoulLogic.get(soul);
        BlockPos white = Island.KIRINDEN.place(ReiokyuPlan.WHITE_SPRING.x(), -1, ReiokyuPlan.WHITE_SPRING.z()),
                red = Island.KIRINDEN.place(ReiokyuPlan.BLOOD_SPRING.x(), -1, ReiokyuPlan.BLOOD_SPRING.z());
        helper.startSequence().thenExecuteAfter(5, () -> {
            helper.assertTrue(ReiokyuTravel.enter(soul), "the soul was not sent");
            put(soul, white);
        }).thenWaitUntil(() -> GateTests.patiently(helper, palace.isPositionEntityTicking(white) && soul.isInWater(), "the soul is not in the white spring")).thenExecute(() -> {
            soul.setHealth(4.0F);
            soul.addEffect(new MobEffectInstance(MobEffects.POISON, 20000));
            soul.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20000));
            data.setQuincy(data.quincy().withPoison(5.0F));
            data.setMaxReiryoku(1000.0F);
            data.setReiryoku(0.0F);
            data.setReiatsuReleased(true);
        }).thenExecuteAfter(45, () -> {
            helper.assertTrue(!soul.hasEffect(MobEffects.POISON) && !soul.hasEffect(MobEffects.WEAKNESS) && data.quincy().poison() == 0.0F
                    && soul.hasEffect(MobEffects.REGENERATION) && soul.getHealth() > 4.0F, "the white spring left " + soul.getActiveEffects() + " on it");
            helper.assertTrue(data.reiryoku() < 100.0F, "the white spring gave it " + data.reiryoku() + " reiryoku");
            put(soul, red);
        }).thenWaitUntil(() -> GateTests.patiently(helper, data.reiryoku() >= 400.0F, "the red spring gave it only " + data.reiryoku())).thenExecute(() -> {
            data.setReiryoku(0.0F);
            put(soul, Island.KIRINDEN.place(0, 0, 14));
        }).thenExecuteAfter(25, () ->
            helper.assertTrue(data.reiryoku() < 40.0F, "on dry ground it was given " + data.reiryoku())
        ).thenSucceed();
    }

    private static void put(ServerPlayer soul, BlockPos at) {
        soul.connection.teleport(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        soul.serverLevel().getChunkSource().move(soul);
    }

    /** About Ichibē's dojo all training counts for more, and nowhere else, on his mountain's foot neither. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void trainingByTheDojoCountsTwice(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        SoulData data = SoulLogic.get(soul);
        BlockPos dojo = ReiokyuPlan.SEATS.get(Island.ICHIBE);
        helper.startSequence().thenExecuteAfter(5, () -> {
            helper.assertTrue(trained(soul, data) == 6, "in the field six points were " + trained(soul, data));
            helper.assertTrue(ReiokyuTravel.enter(soul), "the soul was not sent");
            helper.assertTrue(trained(soul, data) == 6, "on the approach they were not six");
            soul.moveTo(dojo.getX() + 6.5, dojo.getY(), dojo.getZ() + 0.5);
            helper.assertTrue(trained(soul, data) == (int) Math.round(6 * BleachConfig.get(BleachConfig.DOJO_TRAINING)), "by the dojo they were " + trained(soul, data));
            soul.moveTo(dojo.getX() + 6.5, Island.ICHIBE.y, dojo.getZ() + 40.5);
            helper.assertTrue(trained(soul, data) == 6, "at the foot of the mountain they were not six");
        }).thenSucceed();
    }

    /** One meal a day fills a soul and has it hold more, so many times and no more; tomorrow there is another. */
    @GameTest(template = "field")
    public static void hikifuneFeedsASoul(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        SoulData data = SoulLogic.get(soul);
        RoyalGuard hikifune = guard(helper, RoyalGuard.Person.HIKIFUNE);
        data.setMaxReiryoku(1000.0F);
        data.setReiryoku(1.0F);
        soul.getFoodData().setFoodLevel(3);
        helper.assertTrue(hikifune.viewFor(soul, data, 0L) == DialogueView.ROYAL_TABLE && !hikifune.unreadyFor(soul, data, 0L).contains(NpcAction.FEAST), "she has no meal for it");
        hikifune.perform(soul, NpcAction.FEAST);
        helper.assertTrue(Math.abs(data.maxReiryoku() - 1030.0F) < 0.1F && data.reiryoku() == data.maxReiryoku() && soul.getFoodData().getFoodLevel() == 20
                && DangaiTests.earned(soul, "feast"), "after a meal it holds " + data.reiryoku() + " of " + data.maxReiryoku());
        hikifune.perform(soul, NpcAction.FEAST);
        RoyalRecord record = soul.getData(SoulAttachments.ROYAL);
        helper.assertTrue(record.meals() == 1 && data.maxReiryoku() < 1031.0F && hikifune.unreadyFor(soul, data, 0L).contains(NpcAction.FEAST), "it ate twice in a day");
        soul.setData(SoulAttachments.ROYAL, new RoyalRecord(record.mealDay() - 1L, BleachConfig.get(BleachConfig.FEASTS) - 1, false, 0, false));
        hikifune.perform(soul, NpcAction.FEAST);
        float most = data.maxReiryoku();
        soul.setData(SoulAttachments.ROYAL, new RoyalRecord(record.mealDay() - 1L, soul.getData(SoulAttachments.ROYAL).meals(), false, 0, false));
        soul.getFoodData().setFoodLevel(3);
        hikifune.perform(soul, NpcAction.FEAST);
        helper.assertTrue(most > 1060.0F && data.maxReiryoku() == most && soul.getFoodData().getFoodLevel() == 20,
                "its last meals made it hold " + most + ", then " + data.maxReiryoku());
        helper.succeed();
    }

    /** A blade whose name is known, once, for the levels: its cuts and arts are the harder, and a borrowed blade's cuts are not. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void nimaiyaReforgesABlade(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        SoulData data = SoulLogic.get(soul);
        RoyalGuard nimaiya = guard(helper, RoyalGuard.Person.NIMAIYA);
        helper.assertTrue(nimaiya.viewFor(soul, data, 0L) == DialogueView.ROYAL, "he would reforge a blade that has no name");
        data.setState(SoulState.SHINIGAMI);
        soul.setItemInHand(InteractionHand.MAIN_HAND, ZanpakutoTests.asauchi());
        ZanpakutoEvents.learnName(soul, data, ZanpakutoSpirits.ZANGETSU.location(), ZanpakutoTests.spirit(helper, ZanpakutoSpirits.ZANGETSU), soul.getMainHandItem());
        ItemStack blade = soul.getMainHandItem();
        int asked = BleachConfig.get(BleachConfig.REFORGE_LEVELS);
        soul.setExperienceLevels(asked - 1);
        nimaiya.perform(soul, NpcAction.REFORGE);
        helper.assertTrue(!soul.getData(SoulAttachments.ROYAL).reforged() && nimaiya.viewFor(soul, data, 0L) == DialogueView.ROYAL_FORGE, "he did it for too little");
        soul.setExperienceLevels(asked + 2);
        float plain = ZanpakutoLogic.getsugaDamage(data, 1.0F);
        nimaiya.perform(soul, NpcAction.REFORGE);
        helper.assertTrue(soul.getData(SoulAttachments.ROYAL).reforged() && soul.experienceLevel == 2 && DangaiTests.earned(soul, "reforged")
                && nimaiya.viewFor(soul, data, 0L) == DialogueView.ROYAL, "it has " + soul.experienceLevel + " levels left, and a blade that is not done");
        helper.startSequence().thenExecuteAfter(3, () -> {
            float strength = (float) BleachConfig.get(BleachConfig.REFORGED), art = ZanpakutoLogic.getsugaDamage(data, 1.0F);
            helper.assertTrue(Math.abs(art / plain - strength) < 0.001F, "its art strikes " + art + ", " + plain + " before");
            float keen = cut(helper, soul, blade), borrowed = cut(helper, soul, ZanpakutoTests.asauchi());
            soul.setData(SoulAttachments.ROYAL, RoyalRecord.NONE);
            helper.runAfterDelay(3, () -> {
                float dull = cut(helper, soul, blade);
                helper.assertTrue(dull > 0.0F && Math.abs(keen / dull - strength) < 0.01F, "it cuts " + keen + ", and " + dull + " unforged");
                helper.assertTrue(cut(helper, soul, ZanpakutoTests.asauchi()) == borrowed, "a borrowed blade cuts as if it were reforged");
                helper.succeed();
            });
        });
    }

    /** What a cut with this in hand does to an animal of a hundred hearts. */
    private static float cut(GameTestHelper helper, ServerPlayer soul, ItemStack with) {
        soul.setItemInHand(InteractionHand.MAIN_HAND, with);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 2, 4));
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        cow.setHealth(200.0F);
        cow.hurt(helper.getLevel().damageSources().playerAttack(soul), 10.0F);
        float lost = 200.0F - cow.getHealth();
        cow.discard();
        return lost;
    }

    /** All of the mod's own cloth a soul wears, and nothing else, for its price; as hard as diamond, with what it had, and once. */
    @GameTest(template = "field")
    public static void senjumaruWeavesAGarb(GameTestHelper helper) {
        ServerPlayer soul = TogabitoTests.soul(helper, new Vec3(4.5, 2.0, 4.5));
        SoulData data = SoulLogic.get(soul);
        RoyalGuard senjumaru = guard(helper, RoyalGuard.Person.SENJUMARU);
        soul.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        soul.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        soul.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        soul.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        helper.assertTrue(senjumaru.viewFor(soul, data, 0L) == DialogueView.ROYAL, "she would weave an iron helmet");
        soul.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SHIHAKUSHO_KOSODE.get()));
        soul.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SHIHAKUSHO_HAKAMA.get()));
        soul.getInventory().add(new ItemStack(Items.GOLD_INGOT, 20));
        soul.getInventory().add(new ItemStack(Items.STRING, 15));
        senjumaru.perform(soul, NpcAction.WEAVE);
        helper.assertTrue(!RoyalGifts.isWoven(soul.getItemBySlot(EquipmentSlot.CHEST)) && soul.getInventory().countItem(Items.GOLD_INGOT) == 20, "she did it for too little");
        soul.getInventory().add(new ItemStack(Items.STRING, 2));
        senjumaru.perform(soul, NpcAction.WEAVE);
        ItemStack kosode = soul.getItemBySlot(EquipmentSlot.CHEST), hakama = soul.getItemBySlot(EquipmentSlot.LEGS);
        helper.assertTrue(RoyalGifts.isWoven(kosode) && RoyalGifts.isWoven(hakama) && !RoyalGifts.isWoven(soul.getItemBySlot(EquipmentSlot.HEAD))
                && soul.getInventory().countItem(Items.GOLD_INGOT) == 4 && soul.getInventory().countItem(Items.STRING) == 1
                && DangaiTests.earned(soul, "woven") && senjumaru.viewFor(soul, data, 0L) == DialogueView.ROYAL, "she took " + soul.getInventory().items);
        double[] guards = {0.0};
        kosode.forEachModifier(EquipmentSlot.CHEST, (attribute, modifier) -> guards[0] += attribute.is(Attributes.ARMOR) ? modifier.amount() : 0.0);
        hakama.forEachModifier(EquipmentSlot.LEGS, (attribute, modifier) -> guards[0] += attribute.is(Attributes.ARMOR) ? modifier.amount() : 0.0);
        helper.assertTrue(guards[0] == 14.0, "the two guard as " + guards[0]);
        helper.succeed();
    }

    private static RoyalGuard guard(GameTestHelper helper, RoyalGuard.Person person) {
        RoyalGuard guard = helper.spawn(ModEntities.ROYAL_GUARD.get(), new Vec3(5.5, 2.0, 5.5));
        guard.setPerson(person);
        return guard;
    }

    /** What six points of Kidō come to where this soul stands. */
    private static int trained(ServerPlayer soul, SoulData data) {
        data.setLevel(Stat.KIDO, 5);
        int before = data.xp(Stat.KIDO);
        SoulLogic.addStatXp(soul, data, Stat.KIDO, 6);
        return data.xp(Stat.KIDO) - before;
    }
}
