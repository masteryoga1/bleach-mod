package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Citizen;
import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.snow.SnowDay;
import io.github.masteryoga1.bleach.world.KarakuraFolk;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Hollow trouble in Karakura Town: tears open over its streets, {@link #WAVES} times over, and what comes out hunts whoever
 * is out in them, people and Pluses as well as the souls who stand in its way. It is won when the last of them is gone, by
 * every soul there, who are thanked for each of the people still alive; and lost once none of the people is, or nobody has
 * stood up for them for {@link #GONE_TICKS}. It comes by itself now and then while a soul that can fight is in the town, or
 * when one takes over Zennosuke Kurumadani's watch. There is one at a time, kept in memory only, its Hollows never saved.
 */
public final class TownTrouble {
    /** How many tears open in each wave for one soul; one more for each other soul there. */
    static final int[] WAVES = {2, 3, 4};
    /** How many people are out in the streets as it begins, at least. */
    static final int PEOPLE = 8;
    /** Ticks from the first word of it to the first wave, and from one wave's end to the next. */
    public static final int FIRST_TICKS = 120, REST_TICKS = 100;
    /** Ticks without a soul to fight after which it is lost, of one wave after which its last shine, and after which it is lost too. */
    static final int GONE_TICKS = 600, LIT_TICKS = 600, LATE_TICKS = 4800;
    /** Ticks after which one that never dropped went with its tear, and how often in a row a wave may find no room. */
    private static final int DROP_TICKS = 200, NO_ROOM = 20;
    /** With fewer than this many of its people left to come out after today's dead, the town has nobody to keep safe. */
    private static final int FEWEST = 3;
    /** How far from a soul the tears open, how many places are tried for each, and how high over the street. */
    private static final double NEAREST = 9.0, FURTHEST = 34.0;
    private static final int TRIES = 40, HEIGHT = 5;
    /** How much stronger a Hollow each soul draws with every wave. */
    private static final float WAVE_MORE = 0.35F;
    /** What standing it out is worth: the experience, and as the fall of a Hollow with this reiatsu. */
    private static final int EXPERIENCE = 80;
    private static final float WORTH = 400.0F;
    /** How often it is asked whether it comes by itself, and how long the town is left alone after one. */
    static final int LOOK_TICKS = 200;
    private static final int MINUTE = 1200;

    @Nullable
    private static TownTrouble active;
    /** The world's time until which none comes by itself. Not saved. */
    private static long rests;

    private final ServerLevel level;
    private final BlockPos corner;
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("event.bleach.karakura"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private final List<Hollow> hollows = new ArrayList<>();
    private final List<Citizen> people = new ArrayList<>();
    private int wave, sent, wait, waveAge, gone, began, noRoom;
    /** Whether one of the last wave went unbeaten, with its chunk or the tear it was still in. */
    private boolean slipped;
    private boolean over;

    private TownTrouble(ServerLevel level, BlockPos corner, int wait) {
        this.level = level;
        this.corner = corner;
        this.wait = wait;
    }

    public static void register(IEventBus bus) {
        bus.addListener(TownTrouble::onServerTick);
        bus.addListener((ServerStoppedEvent event) -> {
            active = null;
            rests = 0L;
        });
    }

    /** The one going on, or null. */
    @Nullable
    public static TownTrouble active() {
        return active != null && !active.over ? active : null;
    }

    // ---- Its beginning ----

    /**
     * Whether this soul can stand up to Hollows here: aware, with a power of its own, and no Hollow. A Visored's mask changes
     * nothing of that, as long as it is itself behind it.
     */
    public static boolean fights(Player soul) {
        if (!soul.isAlive() || !HollowPlayerLogic.survivalRules(soul) || !SoulLogic.hasSoul(soul) || !SoulLogic.seesSpirits(soul)) {
            return false;
        }
        SoulData data = SoulLogic.get(soul);
        return !HollowPlayerLogic.isHollowOrArrancar(data) && !VisoredLogic.takenOver(data) && !FullHollow.wild(data)
                && (VisoredLogic.isMasked(data) && ShinigamiLogic.hasShinigamiPower(data) || fights(data));
    }

    /** The same of a soul by itself. */
    public static boolean fights(SoulData data) {
        return switch (SoulKind.of(data)) {
            case SHINIGAMI, QUINCY, FULLBRINGER -> true;
            default -> false;
        };
    }

    /** Why none can begin for this soul here and now, or null if one can. */
    @Nullable
    public static Component refusal(ServerPlayer soul) {
        String why = !KarakuraTown.contains(soul.level(), soul.blockPosition()) ? "outside" : Festival.on(soul.serverLevel()) ? "festival" : SnowDay.on(soul.serverLevel()) ? "snow"
                : soul.level().getDifficulty() == Difficulty.PEACEFUL ? "peaceful" : active() != null ? "already"
                : PEOPLE - KarakuraFolk.lost(soul.serverLevel()) < FEWEST ? "empty" : null;
        return why == null ? null : Component.translatable("message.bleach.karakura.trouble." + why);
    }

    /** Begins one in the town this soul is in, its first wave this many ticks off; or null if none can ({@link #refusal}). */
    @Nullable
    public static TownTrouble begin(ServerPlayer soul, int wait) {
        BlockPos corner = KarakuraTown.corner(soul.serverLevel());
        return corner == null || refusal(soul) != null ? null : begin(soul, corner, wait);
    }

    /** The same in a town of this corner, whatever stands there. Public for tests. */
    public static TownTrouble begin(ServerPlayer soul, BlockPos corner, int wait) {
        active = new TownTrouble(soul.serverLevel(), corner, wait);
        active.gather(soul);
        active.tell(Component.translatable("message.bleach.karakura.trouble.begins").withStyle(ChatFormatting.RED));
        return active;
    }

    /** Sees to it that there are people out in the streets about this soul, by night too. */
    private void gather(ServerPlayer soul) {
        people.addAll(KarakuraFolk.out(level, corner));
        List<BlockPos> doors = new ArrayList<>(KarakuraFolk.doors().stream().map(corner::offset)
                .filter(door -> door.closerToCenterThan(soul.position(), 56.0)).toList());
        Util.shuffle(doors, level.getRandom());
        // Nobody comes out in place of today's dead.
        for (int each = 0; each < doors.size() && people.size() < PEOPLE - KarakuraFolk.lost(level); each++) {
            Citizen citizen = KarakuraFolk.comeOut(level, doors.get(each), level.getRandom());
            if (citizen != null) {
                people.add(citizen);
            }
        }
        people.forEach(Citizen::stayOut);
        began = people.size();
    }

    // ---- Its course ----

    private static void onServerTick(ServerTickEvent.Post event) {
        if (active != null) {
            active.tick();
        } else if (event.getServer().getTickCount() % LOOK_TICKS == 0 && !(event.getServer() instanceof GameTestServer)) {
            comeByItself(event.getServer().overworld());
        }
    }

    private static void comeByItself(ServerLevel level) {
        double every = BleachConfig.get(BleachConfig.TOWN_TROUBLE_MINUTES) * MINUTE;
        if (every <= 0.0 || level.getGameTime() < rests || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        // Twice as often by night.
        double chance = LOOK_TICKS / every * (KarakuraFolk.late(level.getDayTime()) ? 2.0 : 1.0);
        for (ServerPlayer soul : level.players()) {
            if (KarakuraTown.contains(level, soul.blockPosition()) && fights(soul) && !SoulForm.hidden(SoulLogic.get(soul))
                    && !WandenreichComing.busy(soul) && TownStories.playing(soul) == null
                    && !HollowLogic.awaitsFirstHollow(SoulLogic.get(soul))
                    && level.getRandom().nextDouble() < chance && begin(soul, FIRST_TICKS) != null) {
                return;
            }
        }
    }

    /** One tick of it. Public for tests. */
    public void tick() {
        if (over) {
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            end(false);
            return;
        }
        List<ServerPlayer> souls = souls();
        gone = souls.isEmpty() ? gone + 1 : 0;
        if (waveAge > DROP_TICKS) {
            hollows.stream().filter(hollow -> !hollow.isRemoved() && !hollow.isAddedToLevel()).forEach(Entity::discard);
        }
        slipped |= hollows.stream().anyMatch(hollow -> hollow.isRemoved() && !hollow.isDeadOrDying());
        hollows.removeIf(hollow -> !hollow.isAlive());
        people.removeIf(citizen -> citizen.isRemoved() || !citizen.isAlive());
        if (gone >= GONE_TICKS || people.isEmpty() && began > 0) {
            end(false);
            return;
        }
        if (level.getGameTime() % 20 == 0) {
            show();
        }
        bar.setName(Component.translatable("event.bleach.karakura.wave", Math.max(wave, 1), WAVES.length, people.size()));
        bar.setProgress(sent == 0 ? 1.0F : Mth.clamp(hollows.size() / (float) sent, 0.0F, 1.0F));
        if (souls.isEmpty()) {
            return;
        }
        if (wait > 0) {
            if (--wait == 0 && !send(souls)) {
                // Not one place in the streets for a tear: tried again each second, for a while.
                wait = 20;
                if (++noRoom >= NO_ROOM) {
                    end(false);
                }
            }
            return;
        }
        // The tears drop them only after a while; till then they are in no world, but alive.
        if (hollows.isEmpty()) {
            if (slipped) {
                // Left behind, not beaten: that wave comes again.
                slipped = false;
                wave--;
                wait = REST_TICKS;
            } else if (wave >= WAVES.length) {
                win(souls);
            } else {
                wait = REST_TICKS;
            }
            return;
        }
        if (++waveAge % 40 == 0) {
            press();
        }
        if (waveAge == LIT_TICKS) {
            hollows.forEach(each -> each.addEffect(new MobEffectInstance(MobEffects.GLOWING, LATE_TICKS, 0, false, false)));
        } else if (waveAge == LATE_TICKS) {
            // Nobody has got the better of them in all that time.
            end(false);
        }
    }

    /** Whichever of them has nobody in mind, or a soul it can't get at, goes for the nearest of the people, seen or not. */
    private void press() {
        for (Hollow each : hollows) {
            LivingEntity after = each.getTarget();
            if (each.isAddedToLevel() && (after == null || !after.isAlive()
                    || after instanceof Player && (!after.closerThan(each, 16.0) || !each.hasLineOfSight(after)))) {
                people.stream().min(Comparator.comparingDouble(each::distanceToSqr)).ifPresent(each::setTarget);
            }
        }
    }

    /** The souls in the town, or just beside it, who can stand up to them. */
    public List<ServerPlayer> souls() {
        return level.getPlayers(each -> fights(each) && near(each));
    }

    private boolean near(Player player) {
        return KarakuraPlan.out(player.getBlockX() - corner.getX(), player.getBlockZ() - corner.getZ()) <= 24
                && Math.abs(player.getY() - corner.getY()) < 64.0;
    }

    /** The next wave: a tear for each Hollow, over streets about these souls. False if there was room for none. */
    private boolean send(List<ServerPlayer> souls) {
        int many = Math.min(WAVES[wave] + souls.size() - 1, 12);
        int before = hollows.size();
        for (int each = 0; each < many; each++) {
            ServerPlayer soul = souls.get(each % souls.size());
            float reiatsu = SoulLogic.get(soul).maxReiryoku() * (1.0F + wave * WAVE_MORE);
            tear(soul, HollowLogic.pickArrival(reiatsu, false, level.getRandom()));
        }
        if (hollows.size() == before) {
            return false;
        }
        wave++;
        noRoom = 0;
        sent = hollows.size();
        waveAge = 0;
        return true;
    }

    /** Opens a tear over a street near this soul, out of which one of this kind drops. */
    private void tear(ServerPlayer soul, HollowKind kind) {
        EntityType<? extends Hollow> type = ModEntities.hollowType(kind);
        Vec3 landing = street(soul, type.getDimensions().scale(kind.scaleMax).makeBoundingBox(Vec3.ZERO));
        Hollow hollow = landing == null ? null : type.create(level);
        if (hollow == null) {
            return;
        }
        // At its biggest until it drops and rolls its size, so the tear seeks room enough for it.
        hollow.applySpawnStats(level.getDifficulty(), kind.scaleMax);
        hollow.setRaider();
        Vec3 at = landing.add(0.0, SpawnSpots.clearAbove(level, type, kind.scaleMax, landing, HEIGHT), 0.0);
        if (level.addFreshEntity(GargantaRift.arrival(level, at, level.getGameTime(), List.of(), null, GargantaEvents.riftSize(kind))
                .carrying(List.of(hollow)))) {
            hollows.add(hollow);
        }
    }

    /** A place in the streets with room for this box, neither under a soul's nose nor out of its sight, or null. */
    @Nullable
    private Vec3 street(ServerPlayer soul, AABB box) {
        BlockPos from = soul.blockPosition().subtract(corner);
        for (int each = 0; each < TRIES; each++) {
            BlockPos to = corner.offset(KarakuraFolk.somewhere(level.getRandom(), from));
            Vec3 at = Vec3.atBottomCenterOf(to);
            double far = Math.hypot(at.x - soul.getX(), at.z - soul.getZ());
            if (far >= NEAREST && far <= FURTHEST && level.isLoaded(to) && level.getBlockState(to.below()).blocksMotion()
                    && level.canSeeSky(to.above(2)) && level.noCollision(box.move(at))) {
                return at;
            }
        }
        return null;
    }

    // ---- Its end ----

    private void win(Collection<ServerPlayer> souls) {
        int saved = people.size(), pay = saved * BleachConfig.get(BleachConfig.TOWN_TROUBLE_PAY);
        for (ServerPlayer soul : souls) {
            SoulData data = SoulLogic.get(soul);
            SoulLogic.grow(data, HollowLogic.killGrowth(WORTH, data.maxReiryoku(), false));
            soul.giveExperiencePoints(EXPERIENCE);
            TownFavours.pay(soul, pay);
            soul.setData(SoulAttachments.TOWN, soul.getData(SoulAttachments.TOWN).withGuarded(saved));
            Milestones.grant(soul, Milestones.KARAKURA_GUARD);
        }
        end(true);
        tell(Component.translatable("message.bleach.karakura.trouble.thanks", saved, began, pay).withStyle(ChatFormatting.GREEN));
        souls.forEach(soul -> Missions.deed(soul, Mission.Deed.TOWN));
    }

    /** Ends it now: whatever is left of it leaves, and those about are told how it went. */
    public void end(boolean won) {
        if (over) {
            return;
        }
        over = true;
        rests = level.getGameTime() + (long) BleachConfig.get(BleachConfig.TOWN_TROUBLE_REST) * MINUTE;
        hollows.forEach(this::leave);
        hollows.clear();
        people.forEach(Citizen::comeBack);
        tell(Component.translatable("message.bleach.karakura.trouble." + (won ? "won" : "lost"))
                .withStyle(won ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        bar.removeAllPlayers();
        if (active == this) {
            active = null;
        }
    }

    /** One of them goes through a tear of its own; or, still in the one it came by, never comes. */
    private void leave(Hollow hollow) {
        if (level.getEntity(hollow.getId()) == hollow) {
            hollow.depart();
        } else {
            hollow.discard();
        }
    }

    public boolean over() {
        return over;
    }

    /** How many waves have come. */
    public int wave() {
        return wave;
    }

    /** Its Hollows still alive, in their tears or here. */
    public List<Hollow> hollows() {
        return List.copyOf(hollows);
    }

    /** The people still alive of those who were out as it began. */
    public List<Citizen> people() {
        return List.copyOf(people);
    }

    private void show() {
        List<ServerPlayer> about = about();
        for (ServerPlayer shown : List.copyOf(bar.getPlayers())) {
            if (!about.contains(shown)) {
                bar.removePlayer(shown);
            }
        }
        about.forEach(bar::addPlayer);
    }

    /** Whoever is about and sees what is going on: to all others the street is as empty as ever. */
    private List<ServerPlayer> about() {
        return level.getPlayers(each -> near(each) && SoulLogic.seesSpirits(each));
    }

    private void tell(Component line) {
        about().forEach(each -> each.sendSystemMessage(line));
    }
}
