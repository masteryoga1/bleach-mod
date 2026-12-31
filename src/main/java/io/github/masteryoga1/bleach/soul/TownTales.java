package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.Gillian;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.entity.TownFolk.Person;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraPlan.Kind;
import io.github.masteryoga1.bleach.world.gen.Karakura;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/** What happens in each of the little stories of Karakura Town ({@link TownStories}), part by part. */
final class TownTales {
    /** How many of the lesser Hollows of a tale come for a soul this strong, at most three. */
    private static int many(ServerPlayer player) {
        float reiryoku = SoulLogic.get(player).maxReiryoku();
        return reiryoku >= 1500.0F ? 3 : reiryoku >= 600.0F ? 2 : 1;
    }

    private TownTales() {
    }

    /** Those about a ghost: it is found, wants something, is hunted, and is sent on. */
    private abstract static class Haunting extends TownStory {
        static final int FOUND = 0, WISH = 1, HUNTED = 2, FREE = 3;
        /** How long it is quiet after the wish before the Hollow comes. */
        static final int QUIET = 60;

        Haunting(TownStories.Tale tale, ServerPlayer soul, BlockPos corner) {
            super(tale, soul, corner);
        }

        /** Where the ghost waits. */
        abstract Vec3 haunt();

        abstract TownLook look();

        /** How far from there it goes. */
        abstract int radius();

        abstract HollowKind hunter();

        /** One tick of what it wants. */
        void wish(ServerPlayer player) {
        }

        @Override
        void play(ServerPlayer player) {
            PlusSpirit one = haunt(haunt(), look(), radius());
            if (one == null) {
                return;
            }
            switch (stage()) {
                case FOUND -> {
                    if (near(player, one)) {
                        one.getLookControl().setLookAt(player);
                        say(player, one, "found");
                        go(WISH);
                    }
                }
                case WISH -> wish(player);
                case HUNTED -> {
                    if (age() == 20) {
                        tell(player, "hunted");
                    }
                    if (age() > QUIET && hunt(player, many(player), 2, () -> drop(one, hunter()))) {
                        one.setHealth(one.getMaxHealth());
                        say(player, one, "free");
                        go(FREE);
                    }
                }
                default -> {
                    waits(player, one);
                    if (one.isDeparting()) {
                        say(player, one, "bye");
                        finish(player);
                    }
                }
            }
        }

        @Override
        @Nullable
        Vec3 aim() {
            return ghost == null ? haunt() : ghost.position();
        }

        @Override
        float progress() {
            return stage() == HUNTED && ghost != null ? ghost.getHealth() / ghost.getMaxHealth() : 1.0F;
        }

        @Override
        boolean touched(ServerPlayer player, Entity whom) {
            return whom != ghost || !freed() || sendOn(player);
        }

        @Override
        boolean freed() {
            return stage() == FREE;
        }
    }

    /** She wants flowers. */
    static final class Girl extends Haunting {
        Girl(ServerPlayer soul, BlockPos corner) {
            super(TownStories.Tale.GIRL, soul, corner);
        }

        @Override
        Vec3 haunt() {
            return at(Karakura.GIRL.offset(0, 0, 2));
        }

        @Override
        TownLook look() {
            return TownLook.CHILD_PINK;
        }

        @Override
        int radius() {
            return 4;
        }

        @Override
        HollowKind hunter() {
            return HollowKind.SPIDER;
        }

        @Override
        boolean touched(ServerPlayer player, Entity whom) {
            ItemStack held = player.getMainHandItem();
            if (stage() == WISH && whom == ghost) {
                if (held.is(ItemTags.FLOWERS)) {
                    held.consume(1, player);
                    level.sendParticles(player, ParticleTypes.HEART, true, whom.getX(), whom.getY() + 1.4, whom.getZ(), 5, 0.3, 0.3, 0.3, 0.0);
                    say(player, whom, "flowers");
                    go(HUNTED);
                } else {
                    say(player, whom, "found");
                }
                return true;
            }
            return super.touched(player, whom);
        }
    }

    /** He wants to play tag, and runs off each time he is caught. */
    static final class Boy extends Haunting {
        private static final int CATCHES = 3, START = 30;
        private static final double CAUGHT = 1.8;
        private int caught, last;

        Boy(ServerPlayer soul, BlockPos corner) {
            super(TownStories.Tale.BOY, soul, corner);
        }

        @Override
        Vec3 haunt() {
            return at(KarakuraPlan.lot(Kind.PARK).at(17, 0, 22));
        }

        @Override
        TownLook look() {
            return TownLook.CHILD_BLUE;
        }

        @Override
        int radius() {
            return 12;
        }

        @Override
        HollowKind hunter() {
            return HollowKind.HEXAPODUS;
        }

        @Override
        Object[] details() {
            return new Object[] {caught, CATCHES};
        }

        @Override
        void wish(ServerPlayer player) {
            if (age() - last >= START && player.closerThan(ghost, CAUGHT)) {
                caught(player);
            } else if (age() % 10 == 0 && ghost.getNavigation().isDone() && player.closerThan(ghost, 5.0)) {
                run(player);
            }
        }

        private void caught(ServerPlayer player) {
            last = age();
            player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.0F + caught * 0.25F);
            if (++caught >= CATCHES) {
                say(player, ghost, "caught");
                ghost.getNavigation().stop();
                go(HUNTED);
            } else {
                say(player, ghost, "tag." + caught);
                run(player);
            }
        }

        /** Off to somewhere in the park that is further from the soul. */
        private void run(ServerPlayer player) {
            for (int each = 0; each < 12; each++) {
                Vec3 to = haunt().add(level.getRandom().nextInt(21) - 10, 0.0, level.getRandom().nextInt(17) - 8);
                if (to.distanceToSqr(player.position()) > 49.0 && ghost.getNavigation().moveTo(to.x, to.y, to.z, 1.3)) {
                    return;
                }
            }
        }

        @Override
        boolean touched(ServerPlayer player, Entity whom) {
            if (stage() == WISH && whom == ghost && age() - last >= START) {
                caught(player);
            }
            return super.touched(player, whom);
        }
    }

    /** The boy in it runs from the Hollow that killed his mother: three months, and he shall have her back. */
    static final class Parakeet extends TownStory {
        private static final int FOUND = 0, WALK = 1, HUNTED = 2, FREE = 3;
        /** Ticks into the walk at which the bad luck of it strikes, harming nobody. */
        private static final int MISHAP = 160;
        @Nullable
        private Parrot bird;

        Parakeet(ServerPlayer soul, BlockPos corner) {
            super(TownStories.Tale.PARAKEET, soul, corner);
        }

        private Vec3 perch() {
            return at(KarakuraPlan.lot(Kind.APARTMENTS).at(9, 0, 11));
        }

        private Vec3 shrine() {
            return at(KarakuraPlan.lot(Kind.SHRINE).at(21, 0, 20));
        }

        /** The parakeet, there from now on; or null as long as nobody can be. */
        @Nullable
        private Parrot bird(ServerPlayer player) {
            if (bird == null || bird.isRemoved()) {
                Parrot parrot = EntityType.PARROT.create(level);
                if (parrot == null) {
                    return null;
                }
                EventHooks.finalizeMobSpawn(parrot, level, level.getCurrentDifficultyAt(player.blockPosition()), MobSpawnType.EVENT, null);
                parrot.setVariant(Parrot.Variant.YELLOW_BLUE);
                parrot.setCustomName(Component.translatable(tale.words("message", "bird")));
                parrot.setInvulnerable(true);
                parrot.addTag(TownStories.CAST);
                bird = enter(parrot, stage() == FOUND ? perch() : player.position()) ? parrot : null;
            }
            return bird;
        }

        @Override
        void play(ServerPlayer player) {
            Parrot one = bird(player);
            if (one == null) {
                return;
            }
            switch (stage()) {
                case FOUND -> {
                    one.getNavigation().stop();
                    if (near(player, one)) {
                        say(player, one, "found");
                        go(WALK);
                    }
                }
                case WALK -> {
                    follow(player, one);
                    if (age() == MISHAP) {
                        mishap(player);
                    }
                    if (player.position().closerThan(shrine(), 9.0) && age() > MISHAP + 40) {
                        say(player, Component.translatable("entity.bleach.shrieker"), "hunted");
                        go(HUNTED);
                    }
                }
                case HUNTED -> {
                    follow(player, one);
                    if (age() > 60 && hunt(player, 1, 1, () -> drop(player, HollowKind.SHRIEKER))) {
                        go(FREE);
                    }
                }
                default -> {
                    PlusSpirit boy = ghost != null ? ghost : haunt(one.position(), TownLook.CHILD_BLUE, 3);
                    if (boy != null && age() == 40) {
                        say(player, boy, "free");
                    }
                    waits(player, boy);
                    if (boy != null && boy.isDeparting()) {
                        say(player, boy, "bye");
                        keep(player, one);
                        finish(player);
                    }
                }
            }
        }

        private static void follow(ServerPlayer player, Parrot one) {
            if (!one.closerThan(player, 20.0)) {
                one.moveTo(player.getX(), player.getY() + 2.0, player.getZ());
            } else if (one.tickCount % 10 == 0 && !one.closerThan(player, 3.0)) {
                one.getNavigation().moveTo(player, 1.4);
            }
        }

        /** Something falls off a roof beside the soul, as it does wherever that bird is. */
        private void mishap(ServerPlayer player) {
            Vec3 at = player.position().add(player.getLookAngle().multiply(2.5, 0.0, 2.5));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BRICKS.defaultBlockState()), at.x, at.y + 0.3, at.z, 40,
                    0.3, 0.2, 0.3, 0.1);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.DECORATED_POT_SHATTER, SoundSource.BLOCKS, 1.5F, 0.7F);
            tell(player, "mishap");
        }

        /** The bird itself is only a bird now, and has taken to the soul. */
        private void keep(ServerPlayer player, Parrot one) {
            Parrot pet = EntityType.PARROT.create(level);
            if (pet != null) {
                pet.moveTo(one.getX(), one.getY(), one.getZ(), one.getYRot(), 0.0F);
                pet.setVariant(one.getVariant());
                pet.tame(player);
                level.addFreshEntity(pet);
                tell(player, "keep");
            }
        }

        @Override
        @Nullable
        Vec3 aim() {
            return switch (stage()) {
                case FOUND -> bird == null ? perch() : bird.position();
                case WALK -> shrine();
                case HUNTED -> null;
                default -> ghost == null ? null : ghost.position();
            };
        }

        @Override
        boolean touched(ServerPlayer player, Entity whom) {
            if (whom == bird && stage() != FREE) {
                say(player, whom, "found");
            }
            return whom != ghost || !freed() || sendOn(player);
        }

        @Override
        boolean freed() {
            return stage() == FREE;
        }
    }

    /** Don Kanonji means well, and pokes the hole in the ghost's chest with his cane until it is wide open. */
    static final class Show extends TownStory {
        private static final int FOUND = 0, CANE = 1, HUNTED = 2, AFTER = 3;
        private static final int TURNS = 190, BALL_TICKS = 80;
        /** How much more health than a Brute Hollow's his has. */
        private static final double MORE = 2.0;

        Show(ServerPlayer soul, BlockPos corner) {
            super(TownStories.Tale.SHOW, soul, corner);
        }

        private Vec3 yard() {
            return at(KarakuraPlan.lot(Kind.OLD_HOSPITAL).at(19, 0, 22));
        }

        private static Component kanonji() {
            return Person.KANONJI.title();
        }

        @Override
        void play(ServerPlayer player) {
            switch (stage()) {
                case FOUND -> {
                    PlusSpirit one = haunt(yard(), TownLook.MAN, 2);
                    if (one != null && player.closerThan(one, 9.0)) {
                        say(player, one, "found");
                        go(CANE);
                    }
                }
                case CANE -> {
                    PlusSpirit one = haunt(yard(), TownLook.MAN, 2);
                    if (one == null) {
                        hold();
                        return;
                    }
                    switch (age()) {
                        case 50 -> say(player, kanonji(), "cane");
                        case 90, 130, 170 -> {
                            turning(one);
                            say(player, one, "hurts." + (age() - 50) / 40);
                        }
                        case TURNS -> turn(player, one);
                        default -> {
                        }
                    }
                }
                case HUNTED -> {
                    if (age() % BALL_TICKS == 0) {
                        ball(player);
                    }
                    if (hunt(player, 1, 1, () -> drop(player, HollowKind.BRUTE))) {
                        go(AFTER);
                    }
                }
                default -> {
                    switch (age()) {
                        case 50 -> say(player, kanonji(), "after");
                        case 130 -> {
                            say(player, kanonji(), "pupil");
                            finish(player);
                        }
                        default -> {
                        }
                    }
                }
            }
        }

        /** The ghost is one no more. */
        private void turn(ServerPlayer player, PlusSpirit one) {
            turning(one);
            Hollow hollow = ModEntities.hollowType(HollowKind.BRUTE).create(level);
            go(HUNTED);
            if (hollow != null) {
                EventHooks.finalizeMobSpawn(hollow, level, level.getCurrentDifficultyAt(one.blockPosition()), MobSpawnType.EVENT, null);
                hollow.setCustomName(Component.translatable(tale.words("message", "hollow")));
                hollow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hollow.getAttributeBaseValue(Attributes.MAX_HEALTH) * MORE);
                hollow.setHealth(hollow.getMaxHealth());
                hollow.setRaider();
                hollow.startMaskForming();
                if (enter(hollow, one.position())) {
                    joins(hollow);
                    SpiritSenses.play(hollow, ModSounds.HOLLOW_HURT.get(), hollow.getSoundSource(), 2.0F, 0.7F, true);
                }
            }
            // The one who was it is not lost: he is this now.
            ghost = null;
            one.discard();
            tell(player, "turned");
        }

        /** It is small, but it is his. */
        private void ball(ServerPlayer player) {
            hollows().stream().filter(Hollow::isAddedToLevel).findFirst().ifPresent(hollow -> {
                level.sendParticles(ParticleTypes.EXPLOSION, hollow.getX(), hollow.getY(0.7), hollow.getZ(), 2, 0.3, 0.3, 0.3, 0.0);
                level.playSound(null, hollow.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.0F, 1.5F);
                hollow.setHealth(Math.max(1.0F, hollow.getHealth() - 5.0F));
                say(player, kanonji(), "ball");
            });
        }

        @Override
        @Nullable
        Vec3 aim() {
            return stage() <= CANE ? ghost == null ? yard() : ghost.position()
                    : hollows().stream().filter(Hollow::isAddedToLevel).findFirst().map(Entity::position).orElse(null);
        }

        @Override
        float progress() {
            return stage() == HUNTED && !hollows().isEmpty() ? hollows().getFirst().getHealth() / hollows().getFirst().getMaxHealth() : 1.0F;
        }

        @Override
        boolean touched(ServerPlayer player, Entity whom) {
            return true;
        }
    }

    /** Somebody has crumbled bait over the town, and more come than the sky can hold. */
    static final class Menos extends TownStory {
        private static final int FOUND = 0, HUNTED = 1, GIANT = 2, AFTER = 3;
        private static final int MANY = 8, AT_ONCE = 3;
        @Nullable
        private Gillian giant;
        /** Whether the giant was driven off, or felled. */
        private boolean driven;

        Menos(ServerPlayer soul, BlockPos corner) {
            super(TownStories.Tale.MENOS, soul, corner);
        }

        private Vec3 crossing() {
            return at(new BlockPos(KarakuraPlan.AVENUE + 5, 0, KarakuraPlan.MAIN_FROM + 4));
        }

        @Override
        void play(ServerPlayer player) {
            switch (stage()) {
                case FOUND -> {
                    if (player.position().closerThan(crossing(), 12.0)) {
                        tell(player, "found");
                        go(HUNTED);
                    }
                }
                case HUNTED -> {
                    if (age() > 60 && hunt(player, MANY, AT_ONCE, () -> drop(player,
                            HollowLogic.pickArrival(SoulLogic.get(player).maxReiryoku(), false, level.getRandom())))) {
                        tell(player, "giant");
                        go(GIANT);
                    }
                }
                case GIANT -> {
                    if (giant != null && (giant.isDeadOrDying() || giant.isDrivenOff())) {
                        driven = true;
                        go(AFTER);
                    } else if (giant == null || giant.isRemoved()) {
                        giant = age() > 60 && age() % 20 == 0 ? comes(player) : null;
                    }
                }
                default -> {
                    if (age() == 80) {
                        tell(player, "after");
                        finish(player);
                    }
                }
            }
        }

        /** The sky tears open for it as for any other of its kind. */
        @Nullable
        private Gillian comes(ServerPlayer player) {
            GargantaEvents.openMenosArrival(player, SoulLogic.get(player), HollowKind.GILLIAN, 1, level.getGameTime(), true);
            Gillian come = level.getEntitiesOfClass(Gillian.class, player.getBoundingBox().inflate(Gillian.BOSS_BAR_RANGE),
                    each -> each.tickCount == 0 && player.getUUID().equals(each.drawer())).stream().findFirst().orElse(null);
            if (come != null) {
                come.setRaider();
            }
            return come;
        }

        @Override
        void cleared() {
            if (giant != null && !driven) {
                giant.depart();
                if (!giant.isRetreating()) {
                    // Held, or still on its way down, it can't pull itself up again.
                    giant.discard();
                }
            }
        }

        @Override
        Object[] details() {
            return new Object[] {beaten(), MANY};
        }

        @Override
        float progress() {
            return stage() == HUNTED ? 1.0F - beaten() / (float) MANY : 1.0F;
        }

        @Override
        @Nullable
        Vec3 aim() {
            return stage() == FOUND ? crossing() : null;
        }

        @Override
        boolean touched(ServerPlayer player, Entity whom) {
            return true;
        }
    }
}
