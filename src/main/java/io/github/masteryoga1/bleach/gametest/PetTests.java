package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.SpiritPet;
import io.github.masteryoga1.bleach.pet.Pet;
import io.github.masteryoga1.bleach.pet.PetHelp;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.PetPage;
import io.github.masteryoga1.bleach.pet.PetRecord;
import io.github.masteryoga1.bleach.pet.Pets;
import io.github.masteryoga1.bleach.pet.WildPets;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.story.Stories;
import io.github.masteryoga1.bleach.story.StoryRun;
import io.netty.buffer.Unpooled;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** The little spirits: how they make friends, how they are cared for, that they keep by their friend and are never lost or hurt, and what each does. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class PetTests {
    private PetTests() {
    }

    private static Pet pet(ServerPlayer player, PetKind kind) {
        return Pets.record(player).pet(kind);
    }

    /** One that is this fond of its friend, and along. */
    private static SpiritPet along(GameTestHelper helper, ServerPlayer player, PetKind kind, int hearts) {
        helper.assertTrue(Pets.befriend(player, kind, null) && Pets.setHearts(player, kind, hearts), "no " + kind + " for a friend");
        Pets.look(player);
        SpiritPet body = Pets.bodyOf(player);
        helper.assertTrue(body != null && body.kind() == kind && !body.isWild() && body.friend() == player, "no " + kind + " beside its friend: " + body);
        return body;
    }

    private static void touch(ServerPlayer player, SpiritPet body, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        body.interact(player, InteractionHand.MAIN_HAND);
    }

    /** Each has its words, eats its own snack and no other's, has something to bring and lives somewhere; and only those who see spirits see it. */
    @GameTest(template = "empty")
    public static void everyKindIsWhole(GameTestHelper helper) {
        for (PetKind kind : PetKind.values()) {
            String key = "pet.bleach." + kind.getSerializedName();
            for (String each : List.of(key, key + ".home", key + ".help")) {
                helper.assertTrue(Language.getInstance().has(each), each + " has no words");
            }
            for (PetKind other : PetKind.values()) {
                helper.assertTrue(kind.eats(new ItemStack(other.snack())) == (kind == other), kind + " and the snack of " + other);
            }
            helper.assertTrue(helper.getLevel().getServer().reloadableRegistries().getLootTable(kind.gifts()) != LootTable.EMPTY, kind + " has nothing to bring");
            helper.assertTrue(PetKind.named(kind.getSerializedName()) == kind && PetKind.byId(kind.ordinal()) == kind && kind.names().size() >= 3
                    && kind.names().stream().allMatch(name -> name.length() <= Pet.NAME_LENGTH), kind + " is named otherwise");
        }
        for (int hearts = Pets.HELPS; hearts <= Pet.MOST_HEARTS; hearts++) {
            helper.assertTrue(Language.getInstance().has("message.bleach.pet.hearts." + hearts), hearts + " hearts have no words");
        }
        helper.assertTrue(ModEntities.SPIRIT_PET.get().is(SoulLogic.SPIRITS) && !ModEntities.SPIRIT_PET.get().canSerialize(), "the unaware see it, or a world saves it");
        helper.succeed();
    }

    /** A wild one takes three snacks of its own from a hand, one at a time, and is a friend then: that very body, its gift of trust an advancement. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void threeSnacksMakeAFriend(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        SpiritPet wild = SpiritPet.loose(helper.getLevel(), PetKind.FOX, helper.absoluteVec(new Vec3(6.5, 2.0, 4.5)));
        helper.assertTrue(wild != null && wild.isWild() && wild.wants(), "no wild one: " + wild);
        ItemStack berries = new ItemStack(Items.SWEET_BERRIES, 8);
        touch(player, wild, new ItemStack(Items.COAL, 2));
        touch(player, wild, berries);
        touch(player, wild, berries);
        helper.assertTrue(berries.getCount() == 7 && Pets.record(player).pets().isEmpty(), "it ate two at once, or none: " + berries);
        ServerPlayer other = FriendsTests.soul(helper, 4.5, 6.5);
        ItemStack his = new ItemStack(Items.SWEET_BERRIES, 8);
        int rest = SpiritPet.CHEWS + 2;
        helper.startSequence().thenExecuteAfter(rest, () -> touch(other, wild, his)).thenExecuteAfter(rest, () -> touch(player, wild, berries)).thenExecuteAfter(rest, () -> touch(other, wild, his)).thenExecuteAfter(rest, () -> {
            helper.assertTrue(wild.isWild() && his.getCount() == 6 && berries.getCount() == 6, "it counts what another gave it");
            touch(player, wild, berries);
            Pet pet = pet(player, PetKind.FOX);
            helper.assertTrue(pet != null && pet.hearts() == 1 && PetKind.FOX.names().contains(pet.name()) && Pets.record(player).company() == PetKind.FOX
                    && Pets.bodyOf(player) == wild && !wild.isWild() && !wild.wants() && wild.getName().getString().equals(pet.name()), "no friend came of it: " + pet);
            helper.assertTrue(Milestones.has(player, Milestones.PET) && !Milestones.has(player, Milestones.PET_ALL), "its advancement");
            helper.assertFalse(Pets.befriend(player, PetKind.FOX, null), "it has two of a kind");
            // Another of the kind is not for this one.
            SpiritPet second = SpiritPet.loose(helper.getLevel(), PetKind.FOX, helper.absoluteVec(new Vec3(8.5, 2.0, 4.5)));
            touch(player, second, berries);
            helper.assertTrue(berries.getCount() == 5 && second.isWild(), "a second fox ate too");
            second.discard();
            // And whoever fed it too goes not empty-handed: another is there, that knows of the two snacks.
            List<SpiritPet> others = helper.getLevel().getEntitiesOfClass(SpiritPet.class, wild.getBoundingBox().inflate(2.0), SpiritPet::isWild);
            helper.assertTrue(others.size() == 1 && others.get(0).kind() == PetKind.FOX && TestPlayers.chat(other).stream().anyMatch(line -> GateTests.says(line, "message.bleach.pet.another", -1))
                    && TestPlayers.chat(player).stream().noneMatch(line -> GateTests.says(line, "message.bleach.pet.another", -1)), "none came for the other one: " + others);
            touch(other, others.get(0), his);
            helper.assertTrue(his.getCount() == 5 && Pets.record(other).has(PetKind.FOX) && Pets.bodyOf(other) == others.get(0), "it forgot the other's snacks");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(SpiritPet.class, wild.getBoundingBox().inflate(4.0), SpiritPet::isWild).isEmpty(), "yet another came");
        }).thenSucceed();
    }

    /** A meal and a stroke make it fonder, each when there is room for it; hearts come with that and are told of, and the fifth is the last. */
    @GameTest(template = "field")
    public static void careMakesHearts(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        SpiritPet body = along(helper, player, PetKind.CAT, 1);
        long now = helper.getLevel().getGameTime();
        ItemStack fish = new ItemStack(Items.COD, 9);
        touch(player, body, fish);
        helper.assertTrue(fish.getCount() == 9 && pet(player, PetKind.CAT).bond() == 0, "it ate though it was full");
        helper.assertTrue(Pets.starve(player) && pet(player, PetKind.CAT).isHungry(now) && body.wants(), "it is not hungry");
        touch(player, body, fish);
        helper.assertTrue(fish.getCount() == 8 && pet(player, PetKind.CAT).bond() == Pets.FED && !body.wants() && pet(player, PetKind.CAT).fullness(now) == 1.0F, "a meal: " + pet(player, PetKind.CAT));
        touch(player, body, ItemStack.EMPTY);
        touch(player, body, ItemStack.EMPTY);
        helper.assertTrue(pet(player, PetKind.CAT).bond() == Pets.FED + Pets.STROKED, "strokes: " + pet(player, PetKind.CAT));
        TestPlayers.chat(player).clear();
        for (int hearts = 2; hearts <= Pet.MOST_HEARTS; hearts++) {
            Pets.grow(player, PetKind.CAT, Pet.bondOf(hearts) - 1 - pet(player, PetKind.CAT).bond());
            helper.assertTrue(pet(player, PetKind.CAT).hearts() == hearts - 1, hearts + " hearts came too soon");
            Pets.grow(player, PetKind.CAT, 1);
            String key = "message.bleach.pet.hearts." + hearts;
            helper.assertTrue(pet(player, PetKind.CAT).hearts() == hearts && TestPlayers.chat(player).stream().filter(line -> GateTests.says(line, key, -1)).count() == 1, hearts + " hearts: " + TestPlayers.chat(player));
        }
        Pets.grow(player, PetKind.CAT, 1000);
        helper.assertTrue(pet(player, PetKind.CAT).bond() == Pet.bondOf(Pet.MOST_HEARTS) && Milestones.has(player, Milestones.PET_BEST), "the best of friends: " + pet(player, PetKind.CAT));
        helper.succeed();
    }

    /** A cookie is for every kind, on a full belly too, and makes one that hardly knows its friend help as the best of friends does, one cookie at a time. */
    @GameTest(template = "field")
    public static void aCookieMakesItMerry(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        long now = helper.getLevel().getGameTime();
        for (PetKind kind : PetKind.values()) {
            helper.assertTrue(kind.eats(ModItems.STAR_COOKIE.toStack()) && !kind.snack().equals(ModItems.STAR_COOKIE.get()), kind + " leaves a cookie");
        }
        SpiritPet body = along(helper, player, PetKind.SPARROW, 1);
        helper.assertTrue(PetHelp.refill(player) == 1.0, "it helps a stranger");
        ItemStack cookies = ModItems.STAR_COOKIE.toStack(3);
        touch(player, body, cookies);
        Pet pet = pet(player, PetKind.SPARROW);
        helper.assertTrue(cookies.getCount() == 2 && pet.isMerry(now) && pet.bond() == Pets.TREATED && PetHelp.refill(player) == PetHelp.REFILL_MORE, "a cookie makes " + pet);
        touch(player, body, cookies);
        helper.assertTrue(cookies.getCount() == 2, "it ate a second at once");
        helper.assertTrue(!pet.isMerry(now + Pet.merry(false)) && pet.helpHearts(now + Pet.merry(false)) == 1 && !pet.isMerry(now - Pet.merry(true)), "it is merry for ever");
        helper.assertTrue(Pet.CODEC.encodeStart(JsonOps.INSTANCE, pet).flatMap(json -> Pet.CODEC.parse(JsonOps.INSTANCE, json)).getOrThrow().equals(pet), "it is saved otherwise");
        SpiritPet wild = SpiritPet.loose(helper.getLevel(), PetKind.PUP, helper.absoluteVec(new Vec3(8.5, 2.0, 4.5)));
        touch(player, wild, cookies);
        helper.assertTrue(cookies.getCount() == 1, "a wild one leaves a cookie");
        wild.discard();
        helper.succeed();
    }

    /** It is told to stay and to follow, given a name and a ribbon by hand; and somebody else can only stroke it. */
    @GameTest(template = "field")
    public static void itObeysItsFriendAlone(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5), other = FriendsTests.soul(helper, 7.5, 4.5);
        SpiritPet body = along(helper, player, PetKind.PUP, 1);
        ItemStack dye = new ItemStack(Items.BLUE_DYE, 2), tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, Component.literal("Rex"));
        Pets.starve(player);
        ItemStack bone = new ItemStack(Items.BONE);
        for (ItemStack held : List.of(dye, tag, bone, ItemStack.EMPTY)) {
            touch(other, body, held);
        }
        helper.assertTrue(dye.getCount() == 2 && tag.getCount() == 1 && bone.getCount() == 1 && body.ribbon() == Pet.NO_RIBBON && pet(player, PetKind.PUP).bond() == 0, "it obeyed a stranger");
        helper.assertTrue(TestPlayers.actionBar(other).stream().anyMatch(line -> GateTests.says(line, "message.bleach.pet.not_yours.of", -1) && line.getString().contains(player.getDisplayName().getString())), "whose it is: " + TestPlayers.actionBar(other));
        touch(player, body, dye);
        touch(player, body, tag);
        helper.assertTrue(dye.getCount() == 1 && tag.isEmpty() && body.ribbon() == (DyeColor.BLUE.getTextureDiffuseColor() & 0xFFFFFF) && pet(player, PetKind.PUP).name().equals("Rex")
                && body.getName().getString().equals("Rex"), "its ribbon " + body.ribbon() + " and its name " + body.getName().getString());
        player.setShiftKeyDown(true);
        touch(player, body, ItemStack.EMPTY);
        helper.assertTrue(body.isStaying() && body.isSitting(), "it does not stay");
        touch(player, body, ItemStack.EMPTY);
        helper.assertTrue(!body.isStaying() && !body.isSitting(), "it does not come");
        helper.assertTrue(Pets.rename(player, PetKind.PUP, "  ") != null && Pets.rename(player, PetKind.CAT, "Tom") != null && Pets.rename(player, PetKind.PUP, "x".repeat(99)) == null
                && pet(player, PetKind.PUP).name().length() == Pet.NAME_LENGTH, "a name that is none, or too long");
        helper.succeed();
    }

    /** It walks to its friend, and is beside it afresh where that one is far off; called, another takes its place, and sent home none is there. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void itKeepsByItsFriend(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 2.5, 2.5);
        SpiritPet body = along(helper, player, PetKind.CAT, 1);
        Vec3 corner = helper.absoluteVec(new Vec3(12.5, 2.0, 12.5));
        body.teleportTo(corner.x, corner.y, corner.z);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(body.distanceTo(player) < 4.6, "it is " + body.distanceTo(player) + " off")).thenExecute(() -> {
            helper.assertTrue(Pets.bodyOf(player) == body && !body.isRemoved(), "it did not walk there");
            body.setPos(body.position().add(0.0, 60.0, 0.0));
            Pets.look(player);
            SpiritPet next = Pets.bodyOf(player);
            helper.assertTrue(next != null && next != body && body.isRemoved() && next.distanceTo(player) < 6.0, "it was left behind: " + next);
            helper.assertTrue(Pets.befriend(player, PetKind.TOAD, null), "no toad");
            Pets.look(player);
            SpiritPet toad = Pets.bodyOf(player);
            helper.assertTrue(toad != null && toad.kind() == PetKind.TOAD && next.isRemoved(), "the cat is there still");
            helper.assertTrue(Pets.call(player, PetKind.CAT) == null && Pets.bodyOf(player).kind() == PetKind.CAT && toad.isRemoved() && Pets.call(player, PetKind.WISP) != null, "the cat does not come");
            helper.assertTrue(Pets.sendHome(player) == null && Pets.bodyOf(player) == null && Pets.sendHome(player) != null && Pets.record(player).kinds().size() == 2, "it does not go home");
        }).thenSucceed();
    }

    /** One that hops and one that flies get there too, over a wall one block high. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void allOfThemGetOverAStep(GameTestHelper helper) {
        for (int z = 0; z < 16; z++) {
            helper.setBlock(new BlockPos(7, 2, z), Blocks.STONE);
        }
        ServerPlayer first = FriendsTests.soul(helper, 2.5, 2.5), second = FriendsTests.soul(helper, 2.5, 7.5), third = FriendsTests.soul(helper, 2.5, 12.5);
        List<ServerPlayer> friends = List.of(first, second, third);
        List<SpiritPet> bodies = List.of(along(helper, first, PetKind.TOAD, 1), along(helper, second, PetKind.SPARROW, 1), along(helper, third, PetKind.WISP, 1));
        for (int i = 0; i < 3; i++) {
            Vec3 far = helper.absoluteVec(new Vec3(13.5, 2.0, 2.5 + 5 * i));
            bodies.get(i).teleportTo(far.x, far.y, far.z);
        }
        helper.succeedWhen(() -> {
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(bodies.get(i).distanceTo(friends.get(i)) < 4.9 && !bodies.get(i).isRemoved(), bodies.get(i).kind() + " is " + bodies.get(i).distanceTo(friends.get(i)) + " off");
            }
        });
    }

    /** Nothing hurts it or hunts it, and a blast leaves it be. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void nothingHurtsIt(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        SpiritPet body = along(helper, player, PetKind.SPARROW, 1);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(!body.hurt(level.damageSources().playerAttack(player), 50.0F) && !body.hurt(level.damageSources().lava(), 50.0F) && !body.isAttackable() && !body.isPickable()
                && !body.canBeHitByProjectile() && !body.canUsePortal(true), "it can be struck");
        Vec3 near = body.position().add(1.0, 0.0, 0.0);
        level.explode(null, near.x, near.y, near.z, 2.0F, Level.ExplosionInteraction.NONE);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(Pets.bodyOf(player) == body && body.isAlive(), "a blast drove it off");
            helper.succeed();
        });
    }

    /** What is saved comes back as it was, one of an unknown kind and a broken one too; and it is kept through death. */
    @GameTest(template = "field")
    public static void theyAreNeverLost(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        along(helper, player, PetKind.WISP, 3);
        Pets.tie(player, PetKind.WISP, 0x123456);
        PetRecord record = Pets.record(player);
        helper.assertTrue(PetRecord.CODEC.parse(NbtOps.INSTANCE, PetRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow()).getOrThrow().equals(record), "it comes back otherwise: " + record);
        PetRecord later = PetRecord.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"along\": \"dragon\", \"pets\": {\"dragon\": {\"name\": \"Smoke\", \"bond\": 77}, \"cat\": {\"name\": 5, \"bond\": \"much\", \"hat\": true}}}")).getOrThrow();
        helper.assertTrue(later.pets().get("dragon").bond() == 77 && later.kinds().equals(List.of(PetKind.CAT)) && later.company() == null && later.pet(PetKind.CAT).hearts() == 1, "read as " + later);
        ServerPlayer copy = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "again"));
        copy.restoreFrom(player, false);
        helper.assertTrue(Pets.record(copy).equals(record), "death took it: " + Pets.record(copy));
        helper.succeed();
    }

    /** What each does from its second heart on, more at its fifth, and not while it is hungry or at home: the cat softens falls, the toad fire, the sparrow refills. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void friendsHelp(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        for (PetKind kind : List.of(PetKind.CAT, PetKind.TOAD, PetKind.SPARROW)) {
            along(helper, player, kind, 1);
            helper.assertTrue(harm(helper, player, kind) == 10.0F && PetHelp.refill(player) == 1.0, kind + " helps a stranger");
            for (int hearts : new int[] {Pets.HELPS, Pet.MOST_HEARTS}) {
                Pets.setHearts(player, kind, hearts);
                boolean best = hearts == Pet.MOST_HEARTS;
                float harm = harm(helper, player, kind), due = 10.0F * switch (kind) {
                    case CAT -> best ? PetHelp.SOFTER : PetHelp.SOFT;
                    case TOAD -> best ? PetHelp.COOLER : PetHelp.COOL;
                    default -> 1.0F;
                };
                helper.assertTrue(Math.abs(harm - due) < 0.01F, kind + " of " + hearts + " hearts let " + harm + " through");
                helper.assertTrue(PetHelp.refill(player) == (kind != PetKind.SPARROW ? 1.0 : best ? PetHelp.REFILL_MORE : PetHelp.REFILL), kind + " refills by " + PetHelp.refill(player));
            }
            if (kind == PetKind.TOAD) {
                Hollow foe = ModEntities.HOUND_HOLLOW.get().create(helper.getLevel());
                player.setLastHurtByMob(foe);
                helper.assertTrue(harm(helper, player, kind) == 10.0F, "the toad puts out a fight's fire");
                player.setLastHurtByMob(null);
            }
            Pets.starve(player);
            helper.assertTrue(harm(helper, player, kind) == 10.0F && PetHelp.refill(player) == 1.0, kind + " helps with an empty belly");
        }
        Pets.sendHome(player);
        helper.assertTrue(PetHelp.refill(player) == 1.0, "the sparrow helps from home");
        helper.succeed();
    }

    /** What is left of ten of a fall, or for the toad of burning, as the events say it. */
    private static float harm(GameTestHelper helper, ServerPlayer player, PetKind kind) {
        if (kind == PetKind.CAT) {
            return 10.0F * NeoForge.EVENT_BUS.post(new LivingFallEvent(player, 13.0F, 1.0F)).getDamageMultiplier();
        }
        return NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(player,
                new DamageContainer(helper.getLevel().damageSources().onFire(), 10.0F))).getAmount();
    }

    /** The fox draws in what lies about, but nothing a player threw, and nothing while its friend sneaks. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theFoxFetches(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 3.5, 3.5);
        player.setShiftKeyDown(true);
        along(helper, player, PetKind.FOX, Pet.MOST_HEARTS);
        ItemEntity lying = item(helper, Items.GOLD_NUGGET), thrown = item(helper, Items.IRON_NUGGET);
        thrown.setThrower(player);
        ItemEntity kept = item(helper, Items.EMERALD);
        kept.setTarget(UUID.randomUUID());
        // What fell out of another's bag as that one died, and out of its friend's own.
        ServerPlayer dead = FriendsTests.soul(helper, 13.5, 13.5);
        ItemEntity lost = item(helper, Items.DIAMOND), own = item(helper, Items.COAL);
        NeoForge.EVENT_BUS.post(new LivingDropsEvent(dead, dead.damageSources().generic(), List.of(lost), true));
        NeoForge.EVENT_BUS.post(new LivingDropsEvent(player, player.damageSources().generic(), List.of(own), true));
        Vec3 was = lying.position();
        PetHelp.gather(player, 9.0);
        helper.assertTrue(lying.getDeltaMovement().horizontalDistance() < 0.01, "it came though its friend sneaks");
        helper.startSequence().thenExecuteAfter(20, () -> {
            helper.assertTrue(lying.position().subtract(was).horizontalDistance() < 0.1, "it came though its friend sneaks");
            player.setShiftKeyDown(false);
        }).thenWaitUntil(() -> helper.assertTrue(player.getInventory().countItem(Items.GOLD_NUGGET) == 1 && player.getInventory().countItem(Items.COAL) == 1, "the nugget lies " + lying.distanceTo(player) + " off")).thenExecute(() ->
                helper.assertTrue(thrown.isAlive() && thrown.distanceTo(player) > 5.0F && kept.distanceTo(player) > 5.0F && lost.isAlive() && lost.distanceTo(player) > 5.0F, "it fetched what was thrown away, or is another's")).thenSucceed();
    }

    /** It leaves what lies nearer to another soul, and all there is no room for. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void theFoxLeavesWhatIsAnothers(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 3.5, 3.5), other = FriendsTests.soul(helper, 12.5, 3.5);
        player.setShiftKeyDown(true);
        along(helper, player, PetKind.FOX, Pet.MOST_HEARTS);
        ItemEntity lying = item(helper, Items.GOLD_NUGGET);
        player.setShiftKeyDown(false);
        PetHelp.gather(player, 9.0);
        helper.assertTrue(lying.getDeltaMovement().horizontalDistance() < 0.01, "it takes what another dug");
        other.setGameMode(GameType.SPECTATOR);
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(Items.STICK, 64));
        }
        PetHelp.gather(player, 9.0);
        helper.assertTrue(lying.getDeltaMovement().horizontalDistance() < 0.01, "it drags about what has no room");
        player.getInventory().items.set(20, new ItemStack(Items.GOLD_NUGGET, 63));
        PetHelp.gather(player, 9.0);
        helper.assertTrue(lying.getDeltaMovement().horizontalDistance() > 0.01, "it leaves what an onlooker is near, or what there is room for");
        helper.succeed();
    }

    private static ItemEntity item(GameTestHelper helper, Item what) {
        Vec3 at = helper.absoluteVec(new Vec3(9.5, 2.0, 3.5));
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(what), 0.0, 0.0, 0.0);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    /** The pup tells of a Hollow once and looks at it, and the wisp lights the dark and no more than that. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void thePupSmellsAndTheWispShines(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        player.getAbilities().invulnerable = true;
        along(helper, player, PetKind.PUP, Pets.HELPS);
        Hollow hollow = ModEntities.HOUND_HOLLOW.get().create(helper.getLevel());
        hollow.setNoAi(true);
        hollow.setPos(helper.absoluteVec(new Vec3(12.5, 2.0, 12.5)));
        helper.getLevel().addFreshEntity(hollow);
        String key = "message.bleach.pet.smells";
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(TestPlayers.actionBar(player).stream().anyMatch(line -> GateTests.says(line, key, -1)), "the pup says nothing")).thenExecuteAfter(40, () -> {
            helper.assertTrue(TestPlayers.actionBar(player).stream().filter(line -> GateTests.says(line, key, -1)).count() == 1, "it says it again and again");
            hollow.discard();
            along(helper, player, PetKind.WISP, Pets.HELPS);
            // A lit room without a door.
            BlockPos.betweenClosed(2, 1, 2, 6, 5, 6).forEach(pos -> helper.setBlock(pos, pos.getX() == 2 || pos.getX() == 6 || pos.getZ() == 2 || pos.getZ() == 6 || pos.getY() == 1 || pos.getY() == 5 ? Blocks.STONE : Blocks.AIR));
            helper.setBlock(new BlockPos(5, 2, 5), Blocks.GLOWSTONE);
        }).thenIdle(20).thenExecute(() -> player.removeEffect(MobEffects.NIGHT_VISION)).thenExecuteAfter(25, () -> {
            helper.assertTrue(!player.hasEffect(MobEffects.NIGHT_VISION), "it lights what is light");
            helper.setBlock(new BlockPos(5, 2, 5), Blocks.AIR);
        }).thenWaitUntil(() -> helper.assertTrue(player.hasEffect(MobEffects.NIGHT_VISION), "the wisp gives no light in the dark")).thenSucceed();
    }

    /** It runs after a ball its friend throws and gives it back into the hand, over a wall too; that counts once in half a minute. Without one the ball lies there. */
    @GameTest(template = "field", timeoutTicks = 500)
    public static void itFetchesABall(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 2.5, 7.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.TEMARI.toStack());
        for (int z = 0; z < 16; z++) {
            helper.setBlock(new BlockPos(6, 2, z), Blocks.STONE);
        }
        player.setYRot(helper.getTestRotation().rotate(Direction.EAST).toYRot());
        player.setXRot(0.0F);
        ItemEntity[] alone = {null};
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().isEmpty() && TestPlayers.actionBar(player).stream().anyMatch(line -> GateTests.says(line, "message.bleach.pet.ball.none", -1)), "it is not thrown, or nobody says why it stays");
        helper.startSequence().thenExecuteAfter(40, () -> {
            alone[0] = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(16.0), item -> item.getItem().is(ModItems.TEMARI)).getFirst();
            helper.assertTrue(alone[0].distanceTo(player) > 4.0F && alone[0].onGround(), "the ball is " + alone[0].distanceTo(player) + " off");
            alone[0].discard();
            along(helper, player, PetKind.PUP, 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.TEMARI.toStack());
            player.getCooldowns().removeCooldown(ModItems.TEMARI.get());
            player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        }).thenWaitUntil(() -> helper.assertTrue(player.getMainHandItem().is(ModItems.TEMARI) && pet(player, PetKind.PUP).bond() > 0, "the ball is not back")).thenExecute(() -> {
            helper.assertTrue(pet(player, PetKind.PUP).bond() == Pets.PLAYED && Pets.bodyOf(player).getPassengers().isEmpty(), "play makes it no fonder: " + pet(player, PetKind.PUP));
            Pets.played(player, Pets.bodyOf(player));
            helper.assertTrue(pet(player, PetKind.PUP).bond() == Pets.PLAYED, "it counts twice at once");
        }).thenSucceed();
    }

    /** One that carries a ball lets go of it for another, and goes home without one: that is in its friend's bag then. */
    @GameTest(template = "field", timeoutTicks = 800)
    public static void noBallIsLost(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 2.5, 7.5);
        SpiritPet body = along(helper, player, PetKind.FOX, 1);
        // It hides from any fight within ten blocks, be it the next test's, and forgets its ball over that: then it is thrown anew.
        boolean[] hid = {false};
        ItemEntity[] thrown = {null};
        helper.onEachTick(() -> {
            if (hid[0] && !body.isShy() && !body.isRemoved() && thrown[0].isAlive() && !thrown[0].isPassenger()) {
                body.fetch(thrown[0]);
            }
            hid[0] = body.isShy();
        });
        ItemEntity ball = item(helper, ModItems.TEMARI.get());
        thrown[0] = ball;
        helper.assertTrue(body.fetch(ball), "it does not play");
        ItemEntity other = item(helper, ModItems.TEMARI.get());
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(ball.getVehicle() == body, "it has no ball")).thenExecute(() -> {
            ServerPlayer thief = FriendsTests.soul(helper, 9.5, 12.5);
            ball.playerTouch(thief);
            helper.assertTrue(ball.isAlive() && thief.getInventory().countItem(ModItems.TEMARI.get()) == 0, "another took it out of its mouth");
            thrown[0] = other;
            helper.assertTrue(body.fetch(other) && !ball.isPassenger() && ball.isAlive(), "the first ball is stuck in its mouth");
            ball.playerTouch(thief);
            helper.assertTrue(ball.isRemoved() && thief.getInventory().countItem(ModItems.TEMARI.get()) == 1, "a ball that lies there is kept from others");
        }).thenWaitUntil(() -> helper.assertTrue(other.getVehicle() == body, "it has not the other")).thenExecute(() -> {
            Pets.sendHome(player);
            helper.assertTrue(body.isRemoved() && other.isRemoved() && player.getInventory().countItem(ModItems.TEMARI.get()) == 1, "the ball went with it");
        }).thenSucceed();
    }

    /** Nor does one go lost with the land that falls asleep about it, as its friend is far off at once. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void noBallSleepsWithTheLand(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 2.5, 7.5);
        SpiritPet body = along(helper, player, PetKind.FOX, 1);
        ItemEntity ball = item(helper, ModItems.TEMARI.get());
        helper.assertTrue(body.fetch(ball), "it does not play");
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(ball.getVehicle() == body, "it has no ball")).thenExecute(() -> {
            body.onRemovedFromLevel();
            helper.assertTrue(ball.getItem().isEmpty() && player.getInventory().countItem(ModItems.TEMARI.get()) == 1, "the ball sleeps with it");
        }).thenIdle(5).thenExecute(() -> {
            Pets.sendHome(player);
            helper.assertTrue(ball.isRemoved() && player.getInventory().countItem(ModItems.TEMARI.get()) == 1, "there are two balls now");
        }).thenSucceed();
    }

    /** The page tells all over the wire, and does what is pressed there. */
    @GameTest(template = "field")
    public static void thePageShowsThemAll(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        along(helper, player, PetKind.TOAD, 4);
        Pets.tie(player, PetKind.TOAD, 0x10F0A0);
        PetPage.act(player, PetPage.Act.RENAME, PetKind.TOAD, "Hops");
        PetPage.Board board = PetPage.of(player, Optional.of(Component.literal("no")));
        RegistryFriendlyByteBuf wire = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess(), ConnectionType.NEOFORGE);
        PetPage.Board.STREAM_CODEC.encode(wire, board);
        PetPage.Board come = PetPage.Board.STREAM_CODEC.decode(wire);
        Pet toad = come.cards().get(PetKind.TOAD.ordinal()).pet().orElseThrow();
        helper.assertTrue(!wire.isReadable() && come.cards().size() == PetKind.values().length && come.along().equals(Optional.of(PetKind.TOAD)) && come.said().equals(board.said()) && toad.name().equals("Hops")
                && toad.hearts() == 4 && toad.ribbon() == 0x10F0A0 && come.cards().get(PetKind.TOAD.ordinal()).fullness() > 0.9F && come.cards().get(PetKind.CAT.ordinal()).pet().isEmpty(), "it came as " + come);
        PetPage.act(player, PetPage.Act.HOME, PetKind.TOAD, "");
        helper.assertTrue(Pets.bodyOf(player) == null, "it does not go home");
        PetPage.act(player, PetPage.Act.CALL, PetKind.CAT, "");
        helper.assertTrue(Pets.bodyOf(player) == null, "one that is no friend came");
        PetPage.act(player, PetPage.Act.CALL, PetKind.TOAD, "");
        helper.assertTrue(Pets.bodyOf(player) != null, "it does not come along");
        helper.succeed();
    }

    /** The baku out of the story lives nowhere, keeps phantoms off its friend and watches over its sleep; and is no second one while the story is played. */
    @GameTest(template = "field", skyAccess = true)
    public static void theBakuEatsBadDreams(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5), other = FriendsTests.soul(helper, 8.5, 4.5);
        helper.assertTrue(!PetKind.BAKU.roams() && Stream.of(PetKind.values()).filter(kind -> !kind.roams()).count() == 1 && !PetKind.BAKU.livesIn(helper.getLevel(), player.blockPosition()), "a baku runs about wild");
        along(helper, player, PetKind.BAKU, 1);
        helper.assertTrue("Mugi".equals(pet(player, PetKind.BAKU).name()), "it is called " + pet(player, PetKind.BAKU).name());
        for (int hearts : new int[] {1, 2, Pet.MOST_HEARTS}) {
            Pets.setHearts(player, PetKind.BAKU, hearts);
            boolean helps = hearts >= Pets.HELPS;
            PlayerSpawnPhantomsEvent phantoms = NeoForge.EVENT_BUS.post(new PlayerSpawnPhantomsEvent(player, 2));
            helper.assertTrue((phantoms.getResult() == PlayerSpawnPhantomsEvent.Result.DENY) == helps, "with " + hearts + " hearts phantoms are " + phantoms.getResult());
            Phantom phantom = helper.spawn(EntityType.PHANTOM, new BlockPos(2, 6, 2));
            phantom.setTarget(player);
            helper.assertTrue((phantom.getTarget() == null) == helps, "with " + hearts + " hearts a phantom goes for " + phantom.getTarget());
            phantom.setTarget(other);
            helper.assertTrue(phantom.getTarget() == other, "it keeps phantoms off anybody");
            phantom.discard();
            for (Player.BedSleepingProblem problem : Player.BedSleepingProblem.values()) {
                CanPlayerSleepEvent lies = NeoForge.EVENT_BUS.post(new CanPlayerSleepEvent(player, player.blockPosition(), problem));
                helper.assertTrue((lies.getProblem() == null) == (helps && problem == Player.BedSleepingProblem.NOT_SAFE), "with " + hearts + " hearts " + problem + " is " + lies.getProblem());
            }
            // Out of bed by itself, and then as the night is over.
            NeoForge.EVENT_BUS.post(new PlayerWakeUpEvent(player, false, true));
            helper.assertTrue(!player.hasEffect(MobEffects.ABSORPTION), "half a night is enough");
            NeoForge.EVENT_BUS.post(new PlayerWakeUpEvent(player, false, false));
            helper.assertTrue(player.hasEffect(MobEffects.ABSORPTION) == (hearts == Pet.MOST_HEARTS), "with " + hearts + " hearts a night gives " + player.getActiveEffects());
        }
        StoryRun run = StoryTests.town(helper, player);
        Pets.look(player);
        helper.assertTrue(Pets.bodyOf(player) != null, "it is gone though Mugi is not in the story yet");
        run.lead(2);
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, Stories.isWithMugi(player), "Mugi is not there")).thenExecute(() -> {
            Pets.look(player);
            helper.assertTrue(Pets.bodyOf(player) == null && Pets.call(player, PetKind.BAKU) != null, "there are two of it in the story");
            Stories.leave(player);
            Pets.look(player);
            helper.assertTrue(Pets.bodyOf(player) != null, "it does not come back from the story");
        }).thenSucceed();
    }

    /** It keeps its own time for gifts: none before the third heart or a day is over, and one then, which it lays down. */
    @GameTest(template = "field")
    public static void itBringsGifts(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        for (PetKind kind : PetKind.values()) {
            SpiritPet body = along(helper, player, kind, 3);
            int before = helper.getLevel().getEntitiesOfClass(ItemEntity.class, body.getBoundingBox().inflate(3.0)).size();
            Pets.bring(player, body);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, body.getBoundingBox().inflate(3.0)).size() > before && pet(player, kind).giftAt() == helper.getLevel().getGameTime(), kind + " brought nothing");
        }
        long now = helper.getLevel().getGameTime(), day = now - 24_000L;
        helper.assertTrue(!Pets.mayBring(pet(player, PetKind.CAT), now) && Pets.mayBring(new Pet("Mochi", 100, now, now, day, Pet.NO_RIBBON, 0L), now)
                && !Pets.mayBring(new Pet("Mochi", 99, now, now, day, Pet.NO_RIBBON, 0L), now), "two a day, none the next, or one before the third heart");
        helper.assertTrue(Milestones.has(player, Milestones.PET_ALL), "one of each is no advancement");
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(8.0)).forEach(ItemEntity::discard);
        helper.succeed();
    }

    /** Wild ones come only of kinds the soul lacks, each where it lives; to no blind soul, and none with the config or the game rule off. */
    @GameTest(template = "field", batch = "wildPets")
    public static void wildOnesComeToWhoLacksThem(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 7.5, 7.5);
        Set<PetKind> here = EnumSet.noneOf(PetKind.class);
        here.addAll(WildPets.strangers(player));
        helper.assertTrue(here.equals(helper.getLevel().isNight() ? EnumSet.of(PetKind.WISP) : EnumSet.of(PetKind.CAT, PetKind.SPARROW)), "here live " + here);
        double lonely = WildPets.chance(player);
        GameRules.BooleanValue spawning = helper.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        boolean before = spawning.get();
        ServerPlayer near = FriendsTests.soul(helper, 12.5, 12.5), has = FriendsTests.soul(helper, 3.5, 12.5);
        here.forEach(kind -> Pets.befriend(has, kind, null));
        try {
            spawning.set(false, helper.getLevel().getServer());
            helper.assertTrue(WildPets.come(player) == null, "one came though nothing spawns");
            spawning.set(true, helper.getLevel().getServer());
            KidoTests.withConfig(BleachConfig.PETS, false, () -> helper.assertTrue(WildPets.come(player) == null && Pets.call(player, PetKind.CAT) != null, "one came though there are none"));
            ServerPlayer blind = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(3.5, 2.0, 3.5));
            blind.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 5.0F));
            helper.assertTrue(WildPets.come(blind) == null, "one came to a soul that sees none");
            for (PetKind kind : here) {
                SpiritPet wild = null;
                for (int i = 0; i < 20 && wild == null; i++) {
                    wild = WildPets.come(player);
                }
                helper.assertTrue(wild != null && wild.isWild() && here.contains(wild.kind()) && !Pets.record(player).has(wild.kind()), "none came: " + wild);
                helper.assertTrue(WildPets.come(player) == null, "a second came");
                helper.assertTrue(TestPlayers.chat(near).stream().anyMatch(line -> GateTests.says(line, "message.bleach.pet.near", -1)), "whoever is with that soul hears nothing of it");
                helper.assertTrue(Stream.of(has, blind).flatMap(soul -> Stream.concat(TestPlayers.chat(soul).stream(), TestPlayers.actionBar(soul).stream()))
                        .noneMatch(line -> GateTests.says(line, "message.bleach.pet.near", -1) || GateTests.says(line, "message.bleach.pet.near.again", -1)), "one is told that has it, or cannot see it");
                TestPlayers.chat(near).clear();
                wild.discard();
                Pets.befriend(player, wild.kind(), null);
            }
            helper.assertTrue(WildPets.strangers(player).isEmpty() && WildPets.come(player) == null && WildPets.chance(player) < lonely, "more come though it has them all");
            KidoTests.withConfig(BleachConfig.PET_MINUTES, 0.0, () -> helper.assertTrue(WildPets.chance(player) == 0.0, "they come though the config says never"));
        } finally {
            spawning.set(before, helper.getLevel().getServer());
        }
        helper.succeed();
    }

    /** It is not beside a guest of a duel's stage, and is again once that one is back. */
    @GameTest(template = "field", timeoutTicks = 600)
    public static void noneComesToADuel(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5), two = FriendsTests.soul(helper, 4.5, 9.5);
        SpiritPet body = along(helper, one, PetKind.FOX, 5);
        ItemEntity ball = item(helper, ModItems.TEMARI.get());
        helper.assertTrue(body.fetch(ball), "it does not play");
        helper.startSequence().thenWaitUntil(() -> {
            DuelTests.free(helper);
            // It waits for a stage that is free, with its ball or without.
            helper.assertTrue(ball.getVehicle() == body || ball.isRemoved(), "it has no ball");
        }).thenExecute(() -> helper.assertTrue(Duel.begin(one, two), "no duel: " + Duel.refusal(one) + ", " + Duel.refusal(two))).thenIdle(Pets.LOOK_TICKS + 2).thenExecute(() -> {
            helper.assertTrue(Duel.isGuest(one) && !Pets.mayBeWith(one) && Pets.bodyOf(one) == null && body.isRemoved() && Pets.call(one, PetKind.FOX) != null, "it is beside a duellist");
            XcutionGame.leave(two);
        }).thenWaitUntil(() -> helper.assertTrue(!Duel.isGuest(one) && Pets.bodyOf(one) != null && Pets.bodyOf(one).level() == helper.getLevel(), "it is not back from the duel")).thenExecute(() ->
                helper.assertTrue(one.getInventory().countItem(ModItems.TEMARI.get()) == 1 && ball.isRemoved(), "the ball is not back in the bag")).thenSucceed();
    }

    /** It is not beside the dead, an onlooker or one that sees no spirits. */
    @GameTest(template = "field")
    public static void noneIsWithWhoCannotHaveIt(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        along(helper, player, PetKind.CAT, 5);
        player.setHealth(0.0F);
        helper.assertTrue(!Pets.mayBeWith(player), "it is beside the dead");
        player.setHealth(20.0F);
        player.setGameMode(GameType.SPECTATOR);
        Pets.look(player);
        helper.assertTrue(Pets.bodyOf(player) == null && Pets.call(player, PetKind.CAT) != null, "it is beside an onlooker");
        player.setGameMode(GameType.SURVIVAL);
        Pets.look(player);
        helper.assertTrue(Pets.bodyOf(player) != null, "it is not back");
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 5.0F));
        Pets.look(player);
        helper.assertTrue(Pets.bodyOf(player) == null && Pets.record(player).has(PetKind.CAT), "it is beside one that cannot see it, or gone for good");
        helper.succeed();
    }
}
