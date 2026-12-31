package io.github.masteryoga1.bleach.guide;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Runuganga;
import io.github.masteryoga1.bleach.entity.UraharaCounter;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.Missions;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.AcademyLocator;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.github.masteryoga1.bleach.world.RingHouse;
import io.github.masteryoga1.bleach.world.UraharaShop;
import io.github.masteryoga1.bleach.world.VisoredWarehouse;
import io.github.masteryoga1.bleach.world.XcutionHouse;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A player as the guide looks at it, once, on the server: its soul, what it has done, and the ways from where it stands. */
record GuideView(ServerPlayer player, SoulData data, GuideRecord record, long now) {
    /** Within this many blocks a way is told to the nearest 10 blocks, further off to the nearest 50. */
    private static final double NEAR = 200.0;
    /** How far above or below, in blocks, a way says so. */
    private static final double STOREY = 8.0;
    /** So near the chunk of a house, in blocks, one can see it. */
    private static final double AT_HOUSE = 24.0;
    /** From this much maximum reiryoku on the big Hollows make a soul grow fastest, and from this much the Espada do. */
    private static final int MENOS_GROWTH = 250, ESPADA_GROWTH = 800;
    /** The Quincy tier that can fill the Gintō a Hollow Bait takes. */
    private static final int BAIT_TIER = 2;

    static GuideView of(ServerPlayer player) {
        return new GuideView(player, SoulLogic.get(player), player.getData(SoulAttachments.GUIDE),
                player.level().getGameTime());
    }

    /** Whether this player has this advancement of the mod's. */
    boolean has(String advancement) {
        return Milestones.has(player, advancement);
    }

    /** How many of these advancements it has. */
    int count(List<String> advancements) {
        return (int) advancements.stream().filter(this::has).count();
    }

    int reiryoku() {
        return Math.round(data.maxReiryoku());
    }

    /** Whether it has a board of missions ({@link Missions}). */
    boolean onMissions() {
        return Missions.refusal(player, data) == null;
    }

    /** Where this soul grows fastest, as strong as it is now and by what its kind can do, and that its missions help. */
    Component grow() {
        return onMissions() ? fastest().copy().append(" ").append(grow("missions")) : fastest();
    }

    private Component fastest() {
        SoulState state = data.state();
        boolean tears = state == SoulState.ARRANCAR || state == SoulState.HOLLOW && HollowTier.of(data) != HollowTier.HOLLOW;
        boolean baits = state != SoulState.HOLLOW && state != SoulState.ARRANCAR && SoulLogic.isAware(data)
                && BleachConfig.get(BleachConfig.BAIT_ENABLED);
        boolean sold = baits && UraharaShop.whereabouts(player.server) != null;
        boolean small = state == SoulState.HOLLOW && !tears;
        if (reiryoku() >= ESPADA_GROWTH && !small) {
            return grow("espada", BleachConfig.get(BleachConfig.GRIMMJOW_RETURN_DAYS));
        }
        if (reiryoku() >= MENOS_GROWTH && !small) {
            return grow(baits ? "menos.bait" : "menos");
        }
        if (tears) {
            return grow("sand");
        }
        if (baits && QuincyLogic.canUsePowers(data) && QuincyLogic.tier(data) >= BAIT_TIER) {
            return grow("bait.quincy");
        }
        // An order opens tears of its own.
        if (state == SoulState.SHINIGAMI && Gotei.enabled() && Gotei.mayServe(data, now)) {
            return grow(sold ? "jobs.bait" : "jobs", BleachConfig.get(BleachConfig.ORDERS_A_DAY));
        }
        return sold ? grow("bait", UraharaCounter.BAIT_PRICE)
                : grow("release", GuideBook.key("reiatsu_release"));
    }

    private static Component grow(String how, Object... words) {
        return Component.translatable("guide.bleach.grow." + how, words);
    }

    boolean in(ResourceKey<Level> world) {
        return player.level().dimension() == world;
    }

    /** "It lies to the north-east, about 350 blocks away." from here to there, in the same world. */
    Component way(Vec3 to) {
        double dx = to.x - player.getX(), dz = to.z - player.getZ(), dy = to.y - player.getY();
        double far = Math.sqrt(dx * dx + dz * dz);
        Component way = Component.translatable("guide.bleach.way",
                Component.translatable(ShinigamiLogic.compassKey(dx, dz)),
                ShinigamiLogic.roundedDistance(far, far < NEAR ? 10L : 50L));
        if (far >= NEAR || Math.abs(dy) < STOREY) {
            return way;
        }
        return way.copy().append(" ").append(Component.translatable("guide.bleach.way." + (dy > 0 ? "up" : "down")));
    }

    /** The way to there in that world, or the name of the world it is in. */
    Component way(ResourceKey<Level> world, Vec3 to) {
        return in(world) ? way(to) : Component.translatable("guide.bleach.way.world",
                Component.translatable("guide.bleach.place." + world.location().getPath()));
    }

    /** The way to the Academy, in Soul Society and not at it already. */
    @Nullable
    Component academy() {
        BlockPos at = player.blockPosition();
        return in(BleachWorlds.SOUL_SOCIETY) && !AcademyLocator.atAcademy(at) ? AcademyLocator.wayLine(at) : null;
    }

    /** The way to the Urahara Shop, or that this world has none. */
    Component shop() {
        return house(UraharaShop.HOUSE, "no_shop");
    }

    /** The way to Xcution's house, or that this world has none. */
    Component xcution() {
        return house(XcutionHouse.HOUSE, "no_house");
    }

    /** The way to the Visored's hideout, or that this world has none. */
    Component warehouse() {
        return house(VisoredWarehouse.HOUSE, "no_warehouse");
    }

    /** The way to the middle of Karakura Town, or that this world has none, or none yet: an old one still looks for a place. */
    Component karakura() {
        BlockPos at = KarakuraTown.middle(player.server);
        return at == null ? Component.translatable("guide.bleach.way." + (KarakuraTown.seeking() ? "town_soon" : "no_town")) : way(Level.OVERWORLD, Vec3.atBottomCenterOf(at));
    }

    /**
     * The way to the one place where this mission can be done, for its card and as it is started, or null for one that can be
     * done anywhere, and for a soul that is there already.
     */
    @Nullable
    Component mission(Mission mission) {
        return switch (mission.deed()) {
            case GAME -> atHouse(XcutionHouse.HOUSE) ? null : xcution();
            case SPAR -> atHouse(VisoredWarehouse.HOUSE) ? null : warehouse();
            case TOWN -> KarakuraTown.contains(player.level(), player.blockPosition()) ? null : karakura();
            case THERE -> in(BleachWorlds.HUECO_MUNDO) && player.position().subtract(GuideBook.CENTRE).horizontalDistance() > HuecoMundoPlan.DOME_INNER_RADIUS
                    ? way(GuideBook.CENTRE) : null;
            default -> null;
        };
    }

    /** Whether the player stands before this house, in it or in what lies below it. */
    private boolean atHouse(RingHouse house) {
        BlockPos at = in(Level.OVERWORLD) ? house.whereabouts(player.server) : null;
        return at != null && Vec3.atBottomCenterOf(at).subtract(player.position()).horizontalDistance() < AT_HOUSE;
    }

    private Component house(RingHouse house, String none) {
        BlockPos at = house.whereabouts(player.server);
        return at == null ? Component.translatable("guide.bleach.way." + none)
                // Only its chunk is known, not how high it stands, so it is taken to be level with the player.
                : way(Level.OVERWORLD, new Vec3(at.getX() + 0.5, player.getY(), at.getZ() + 0.5));
    }

    /** The way to the level sand around Las Noches, which Runuganga guards; none for one on it already. */
    @Nullable
    Component sand() {
        if (in(BleachWorlds.HUECO_MUNDO) && Runuganga.onTheSand(player.getBlockX(), player.getBlockZ())) {
            return null;
        }
        Vec3 out = new Vec3(player.getX(), 0.0, player.getZ());
        Vec3 middle = (out.lengthSqr() < 1.0 ? new Vec3(0.0, 0.0, 1.0) : out.normalize())
                .scale((HuecoMundoPlan.WALL_OUTER_RADIUS + HuecoMundoPlan.LEVEL_RADIUS) / 2.0);
        return way(BleachWorlds.HUECO_MUNDO, middle.add(0.0, HuecoMundoPlan.LEVEL_Y, 0.0));
    }

    /** The way to a boss kept at a post, by its name, and when it comes back if it is away. */
    Component boss(String id, ResourceKey<Level> world, Vec3 post) {
        Component name = Component.translatable("entity.bleach." + id).withStyle(ChatFormatting.WHITE);
        long left = BossLedger.get(player.server).waitLeft(id, BossLedger.now(player.server));
        Component there = Component.translatable("guide.bleach.next_foe", name).append(" ").append(way(world, post));
        return left <= 0L ? there : there.copy().append(" ").append(
                Component.translatable("guide.bleach.away", (left + Level.TICKS_PER_DAY - 1) / Level.TICKS_PER_DAY));
    }
}
