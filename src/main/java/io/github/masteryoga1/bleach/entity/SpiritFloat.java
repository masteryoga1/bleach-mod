package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.fish.FishLand;
import io.github.masteryoga1.bleach.fish.FishLand.Bed;
import io.github.masteryoga1.bleach.fish.Fishing;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The float of a spirit rod. It rests on water, on Hueco Mundo's sand or on lava; something comes to it, nibbles, and then pulls it under:
 * that is the moment to click. A little fish is out with that. A bigger one pulls it about, goes under again and again, and has to be
 * pulled each time it does, and only then. Three mistakes, and it is gone. It is a fishing hook to the game, which so draws its line and
 * knows that its owner fishes, but nothing of what a hook does by itself is left.
 */
public final class SpiritFloat extends FishingHook {
    /** How things stand. Clients know it: till it rests they have it fly by themselves, and after that it goes where the server says. */
    public enum Mood {
        FLYING,
        /** It lies where no fish are. */
        LYING, WAITING, BITTEN,
        /** A big one is on the hook, and swims about with it. */
        SWIMS,
        /** It goes under: now it has to be pulled. */
        DIVES
    }

    private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(SpiritFloat.class, EntityDataSerializers.BYTE);
    /** How far from its owner it may be. */
    private static final double REACH = 32.0;
    /** How long it may be without a fish to come, in ticks, and how much of that each level of Lure takes off. */
    private static final int LEAST_WAIT = 50, MOST_WAIT = 170, SOONEST = 30;
    private static final double LURED = 0.2;
    /** From how far a fish is seen to come, in ticks. */
    private static final int COMES_LEAST = 30, COMES_MOST = 60;
    /** How long one has to click: as it bites, and as a big one goes under. */
    private static final int BITE = 36, DIVE = 30;
    /** With so many mistakes it is gone. */
    public static final int MISTAKES = 3;
    /** Clicks that come this close upon each other are one button held down. */
    private static final int HELD = 5;
    /** How far it is pulled about, and how fast. */
    private static final double ROAMS = 1.7, PULLED = 0.16;
    /** How far it is under as it is pulled down. */
    private static final double UNDER = 0.45;

    private int luck;
    private double lure;
    @Nullable
    private FishLand land;
    /** What it lies on where there are no fish. */
    @Nullable
    private Bed lies;
    /** Where it came to rest. */
    private Vec3 anchor = Vec3.ZERO, aim = Vec3.ZERO;
    /** Of the 25 blocks about it, so many are what it rests on. */
    private int room;
    /** Counts down to what comes next. */
    private int left;
    /** How many nibbles are still to come, and how long the one that is on lasts. */
    private int nibbles, nibble;
    private boolean comes;
    /** Whether it is at the float already, and only tries it. */
    private boolean there;
    private double angle;
    /** What is coming or on the hook, or null for no fish. */
    @Nullable
    private SpiritFish fish;
    private int pulled, mistakes;
    private int clicked, ignored;
    /** On a client: where the server says it is. */
    @Nullable
    private Vec3 told;

    public SpiritFloat(EntityType<? extends SpiritFloat> type, Level level) {
        super(type, level);
    }

    /** Throws one out for this player, the way it looks. */
    public static SpiritFloat cast(ServerPlayer player, int luck, int lure) {
        SpiritFloat thrown = new SpiritFloat(ModEntities.SPIRIT_FLOAT.get(), player.level());
        thrown.luck = luck;
        thrown.lure = Math.max(0.2, 1.0 - LURED * lure);
        thrown.setOwner(player);
        Vec3 look = player.getViewVector(1.0F), flat = Vec3.directionFromRotation(0.0F, player.getYRot());
        thrown.moveTo(player.getX() + flat.x * 0.3, player.getEyeY(), player.getZ() + flat.z * 0.3, player.getYRot(), player.getXRot());
        // As far as vanilla's goes, and never straight up or down.
        Vec3 way = new Vec3(flat.x, Mth.clamp(look.y / Math.max(0.2, look.horizontalDistance()), -5.0, 5.0), flat.z);
        thrown.setDeltaMovement(way.scale(0.6 / way.length() + 0.5));
        player.level().addFreshEntity(thrown);
        return thrown;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOOD, (byte) 0);
    }

    public Mood mood() {
        return Mood.values()[Mth.clamp(entityData.get(MOOD), 0, Mood.values().length - 1)];
    }

    private void become(Mood mood) {
        entityData.set(MOOD, (byte) mood.ordinal());
    }

    /** What is on the hook or coming to it, if that is a fish. */
    @Nullable
    public SpiritFish fish() {
        return fish;
    }

    @Nullable
    private ServerPlayer fisher() {
        return getPlayerOwner() instanceof ServerPlayer player ? player : null;
    }

    /** Whether its fisher is in another world or far off. One left behind where nothing ticks any more would else stay, and its fish with it. */
    public boolean isLost(Player player) {
        return player.level() != level() || distanceToSqr(player) > REACH * REACH;
    }

    private static boolean holdsRod(Player player) {
        return player.getMainHandItem().is(ModItems.SPIRIT_ROD) || player.getOffhandItem().is(ModItems.SPIRIT_ROD);
    }

    /** It hooks nobody. */
    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        told = new Vec3(x, y, z);
    }

    @Override
    public void tick() {
        baseTick();
        Player owner = getPlayerOwner();
        if (owner == null) {
            discard();
            return;
        }
        if (level().isClientSide) {
            if (mood() == Mood.FLYING) {
                fly();
            } else if (told != null) {
                setPos(position().lerp(told, 0.5));
            }
            return;
        }
        if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.isRemoved() || isLost(player) || !holdsRod(player) || Fishing.refusal(player) != null) {
            discard();
            return;
        }
        switch (mood()) {
            case FLYING -> {
                fly();
                settle(player);
            }
            case LYING -> {
                if (tickCount > 1200) {
                    discard();
                } else if (Bed.at(level(), blockPosition()) != lies || lies == null && level().noCollision(this, getBoundingBox().move(0.0, -0.1, 0.0))) {
                    // The ground is gone, or there is water now.
                    become(Mood.FLYING);
                }
            }
            default -> {
                // Somebody may take the water away.
                if (land == null || Bed.at(level(), BlockPos.containing(anchor)) != land.bed()) {
                    become(Mood.FLYING);
                    fish = null;
                    return;
                }
                fishing(player);
            }
        }
    }

    private void fly() {
        setDeltaMovement(getDeltaMovement().add(0.0, -0.03, 0.0));
        move(MoverType.SELF, getDeltaMovement());
        if (onGround() || horizontalCollision) {
            setDeltaMovement(Vec3.ZERO);
        }
        setDeltaMovement(getDeltaMovement().scale(0.92));
    }

    // ---- At rest ----

    /** Looks whether it has come down on something, and whether there are fish in that. */
    private void settle(ServerPlayer player) {
        BlockPos pos = blockPosition();
        Bed bed = Bed.at(level(), pos);
        if (bed == null && !onGround() || bed == Bed.SAND && !onGround()) {
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        land = bed == null ? null : FishLand.at((ServerLevel) level(), pos, bed);
        if (land == null) {
            lies = bed;
            become(Mood.LYING);
            Fishing.tell(player, Fishing.words(bed == null ? "none.ground" : bed == Bed.SAND ? "none.sand" : bed == Bed.LAVA ? "none.lava" : "none.here"));
            return;
        }
        // Up to the top of it, if that is near: a waterfall goes on for long.
        for (int i = 0; i < 2 && bed != Bed.SAND && Bed.at(level(), pos.above()) == bed; i++) {
            pos = pos.above();
        }
        anchor = aim = new Vec3(getX(), pos.getY() + bed.top(level(), pos), getZ());
        room = room(pos, bed);
        burst(anchor, 6);
        sound(splash(), 0.3F, 1.2F);
        if (room < SpiritFish.Rank.CHOOSY.room()) {
            Fishing.tell(player, Fishing.words("small"));
        }
        become(Mood.WAITING);
        again(1.0);
    }

    private int room(BlockPos pos, Bed bed) {
        int room = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-2, 0, -2), pos.offset(2, 0, 2))) {
            // The dunes go up and down.
            room += Bed.at(level(), at) == bed || bed == Bed.SAND && (Bed.at(level(), at.above()) == bed || Bed.at(level(), at.below()) == bed) ? 1 : 0;
        }
        return room;
    }

    /** From here on it waits for the next one, so much of the whole time. */
    private void again(double share) {
        fish = null;
        comes = there = false;
        nibble = 0;
        aim = anchor;
        double rain = level().isRainingAt(BlockPos.containing(anchor).above()) ? 0.8 : 1.0;
        left = Math.max(SOONEST, (int) (Mth.nextInt(random, LEAST_WAIT, MOST_WAIT) * lure * rain * share * BleachConfig.get(BleachConfig.FISHING_WAIT)));
    }

    private void fishing(ServerPlayer player) {
        Mood mood = mood();
        double under = switch (mood) {
            case BITTEN, DIVES -> UNDER;
            case WAITING -> nibble > 0 ? 0.16 : 0.0;
            default -> 0.06;
        };
        Vec3 here = position(), to = aim.add(0.0, -under + (land.bed() == Bed.SAND ? 0.0 : 0.03 * Mth.sin(tickCount * 0.17F)), 0.0), way = to.subtract(here);
        Vec3 flat = new Vec3(way.x, 0.0, way.z);
        double far = flat.length();
        setPos(here.add(far > PULLED ? flat.scale(PULLED / far) : flat).add(0.0, Mth.clamp(way.y * 0.4, -0.25, 0.25), 0.0));
        left--;
        switch (mood) {
            case WAITING -> waiting(player);
            case BITTEN -> {
                if (left <= 0) {
                    Fishing.tell(player, Fishing.words("late"));
                    become(Mood.WAITING);
                    again(0.6);
                }
            }
            case SWIMS -> {
                if (left % 7 == 0) {
                    roam();
                }
                if (left % 3 == 0) {
                    burst(position(), 2);
                }
                if (left <= 0) {
                    dive(player);
                }
            }
            case DIVES -> {
                if (left <= 0) {
                    mistake(player, "late");
                }
            }
            default -> {
            }
        }
    }

    /** Nothing yet; then something comes, seen by the trail it draws; then it nibbles, or not; then it bites. */
    private void waiting(ServerPlayer player) {
        if (nibble > 0) {
            nibble--;
        }
        if (!comes) {
            if (left <= 0) {
                comes = true;
                fish = Fishing.isFind(player) ? null : SpiritFish.any(land, level(), BlockPos.containing(anchor), room, luck, Fishing.record(player), random);
                angle = random.nextDouble() * Math.PI * 2.0;
                left = Mth.nextInt(random, COMES_LEAST, COMES_MOST);
                nibbles = random.nextInt(3);
            }
            return;
        }
        if (left > 0 && !there) {
            angle += (random.nextDouble() - 0.5) * 0.3;
            trail(left * 0.09);
        }
        if (left <= 0) {
            if (nibbles > 0) {
                nibbles--;
                there = true;
                nibble = 5;
                left = Mth.nextInt(random, 16, 30);
                sound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.7F, 1.5F);
                burst(anchor, 2);
            } else {
                bite(player);
            }
        }
    }

    private void trail(double off) {
        Vec3 at = anchor.add(Math.cos(angle) * off, 0.0, Math.sin(angle) * off);
        BlockPos pos = BlockPos.containing(at.x, anchor.y - 0.1, at.z);
        if (Bed.at(level(), land.bed() == Bed.SAND ? pos.above() : pos) == land.bed()) {
            // The bigger it is, the more there is to see.
            int many = fish == null ? 1 : 1 + fish.rank().ordinal() * 2;
            ((ServerLevel) level()).sendParticles(land.bed() == Bed.WATER ? ParticleTypes.FISHING : dust(), at.x, anchor.y + 0.1, at.z, many, 0.06 * many, 0.0, 0.06 * many, 0.01);
        }
    }

    private void bite(ServerPlayer player) {
        become(Mood.BITTEN);
        left = BITE;
        ignored = 0;
        sound(splash(), 0.6F, 1.0F + (random.nextFloat() - random.nextFloat()) * 0.3F);
        burst(anchor, 12);
        Fishing.tell(player, Fishing.words("bite").withStyle(ChatFormatting.YELLOW));
    }

    // ---- A big one ----

    private Component pips(String words, ChatFormatting colour) {
        int all = fish.rank().pulls();
        return Component.literal("●".repeat(pulled) + "○".repeat(Math.max(0, all - pulled)) + " ").withStyle(ChatFormatting.AQUA).append(Fishing.words(words).withStyle(colour));
    }

    private void swim(ServerPlayer player, String words) {
        become(Mood.SWIMS);
        left = Mth.nextInt(random, 20, 40);
        roam();
        Fishing.tell(player, pips(words, ChatFormatting.WHITE));
    }

    /** Off to some place near where it came down, where it still swims in the same. */
    private void roam() {
        for (int i = 0; i < 8; i++) {
            double turn = random.nextDouble() * Math.PI * 2.0, far = ROAMS * (0.4 + 0.6 * random.nextDouble());
            Vec3 at = anchor.add(Math.cos(turn) * far, 0.0, Math.sin(turn) * far);
            if (Bed.at(level(), BlockPos.containing(at.x, land.bed() == Bed.SAND ? anchor.y + 0.1 : anchor.y - 0.1, at.z)) == land.bed()) {
                aim = at;
                return;
            }
        }
    }

    private void dive(ServerPlayer player) {
        become(Mood.DIVES);
        left = DIVE;
        ignored = 0;
        aim = new Vec3(getX(), anchor.y, getZ());
        sound(splash(), 0.6F, 0.9F + 0.15F * pulled);
        player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), getSoundSource(), 0.5F, 1.0F + 0.2F * pulled);
        burst(position(), 12);
        Fishing.tell(player, pips("fight.now", ChatFormatting.YELLOW));
    }

    private void mistake(ServerPlayer player, String how) {
        if (++mistakes < MISTAKES) {
            swim(player, "fight." + how);
            return;
        }
        Fishing.tell(player, Fishing.words("lost").withStyle(ChatFormatting.GRAY));
        sound(splash(), 0.5F, 0.7F);
        become(Mood.WAITING);
        again(1.0);
    }

    // ---- The button ----

    /** Its owner has clicked. Says how much that wears the rod. */
    @Override
    public int retrieve(ItemStack rod) {
        ServerPlayer player = fisher();
        if (level().isClientSide || player == null) {
            return 0;
        }
        boolean held = tickCount - clicked <= HELD;
        clicked = tickCount;
        Mood mood = mood();
        if (held) {
            if ((mood == Mood.BITTEN || mood == Mood.DIVES) && ++ignored == 3) {
                Fishing.tell(player, Fishing.words("held").withStyle(ChatFormatting.YELLOW));
            }
            return 0;
        }
        switch (mood) {
            case WAITING -> {
                if (there) {
                    Fishing.tell(player, Fishing.words("soon"));
                    again(0.6);
                    return 0;
                }
            }
            case BITTEN -> {
                if (fish != null && fish.rank().pulls() > 0) {
                    pulled = mistakes = 0;
                    swim(player, "fight.on");
                    return 0;
                }
                return out(player);
            }
            case SWIMS -> {
                mistake(player, "soon");
                return 0;
            }
            case DIVES -> {
                if (++pulled < fish.rank().pulls()) {
                    player.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), getSoundSource(), 0.6F, 1.0F + 0.25F * pulled);
                    swim(player, "fight.good");
                    return 0;
                }
                return out(player);
            }
            default -> {
            }
        }
        discard();
        return 0;
    }

    /** It is out of the water. */
    private int out(ServerPlayer player) {
        Vec3 from = new Vec3(getX(), anchor.y, getZ());
        burst(from, 16);
        sound(splash(), 0.5F, 1.3F);
        if (fish != null) {
            Fishing.land(player, fish, from);
        } else {
            Fishing.landFind(player, from, land);
        }
        discard();
        return 1;
    }

    /** Has this one bite at once, if the float rests where there are fish. For operators and tests. */
    public boolean biteNow(SpiritFish which) {
        ServerPlayer player = fisher();
        if (player == null || mood() != Mood.WAITING) {
            return false;
        }
        comes = true;
        fish = which;
        bite(player);
        return true;
    }

    // ---- What is seen and heard ----

    private SoundEvent splash() {
        return switch (land.bed()) {
            case WATER -> SoundEvents.FISHING_BOBBER_SPLASH;
            case SAND -> SoundEvents.SAND_BREAK;
            case LAVA -> SoundEvents.LAVA_POP;
        };
    }

    private void sound(SoundEvent sound, float loud, float pitch) {
        playSound(sound, land.bed() == Bed.WATER ? loud : loud * 2.0F, pitch);
    }

    /** What flies up from where it rests. */
    private ParticleOptions dust() {
        BlockState below = level().getBlockState(BlockPos.containing(anchor).below());
        return switch (land.bed()) {
            case WATER -> ParticleTypes.SPLASH;
            case SAND -> new BlockParticleOption(ParticleTypes.BLOCK, below);
            case LAVA -> ParticleTypes.SMALL_FLAME;
        };
    }

    private void burst(Vec3 at, int many) {
        ServerLevel level = (ServerLevel) level();
        level.sendParticles(dust(), at.x, anchor.y + 0.1, at.z, many, 0.2, 0.05, 0.2, land.bed() == Bed.LAVA ? 0.02 : 0.1);
        if (land.bed() == Bed.WATER && many > 6) {
            level.sendParticles(ParticleTypes.BUBBLE, at.x, anchor.y + 0.1, at.z, many, 0.2, 0.0, 0.2, 0.15);
        } else if (land.bed() == Bed.LAVA && many > 6) {
            level.sendParticles(ParticleTypes.LAVA, at.x, anchor.y + 0.1, at.z, many / 4, 0.1, 0.0, 0.1, 0.0);
        }
    }
}
