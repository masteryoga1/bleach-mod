package io.github.masteryoga1.bleach.config;

import io.github.masteryoga1.bleach.quincy.BloodlineMode;
import io.github.masteryoga1.bleach.soul.CaptainLesson;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.KonsoTarget;
import java.util.Arrays;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server settings, saved in {@code config/bleach-server.toml} for every world of a game or server, unless a world has a
 * {@code serverconfig/bleach-server.toml} of its own, and sent to every client that joins. {@link SettingsFile} reads them.
 */
public final class BleachConfig {
    public static final ModConfigSpec.BooleanValue GUIDE_CHAT;
    public static final ModConfigSpec.IntValue FRIENDS_MOST;
    public static final ModConfigSpec.BooleanValue SQUADS;
    public static final ModConfigSpec.BooleanValue DUELS;
    public static final ModConfigSpec.IntValue DUEL_SECONDS;
    public static final ModConfigSpec.DoubleValue DUEL_BODY;
    public static final ModConfigSpec.DoubleValue DUEL_MOST;
    public static final ModConfigSpec.IntValue DUEL_LESSON_XP;
    public static final ModConfigSpec.BooleanValue ARENA;
    /** The ring races ({@link io.github.masteryoga1.bleach.soul.Race}). */
    public static final ModConfigSpec.BooleanValue RACES, HUNTS, STORY;
    public static final ModConfigSpec.IntValue HUNT_PAY, HUNT_CLEVER_PAY, HUNTS_A_DAY;
    public static final ModConfigSpec.IntValue RACE_LESSON_XP, RACE_PAY;
    /** Hide-and-seek ({@link io.github.masteryoga1.bleach.soul.HideGame}). */
    public static final ModConfigSpec.BooleanValue HIDE;
    public static final ModConfigSpec.IntValue HIDE_SEEK_SECONDS, HIDE_LESSON_XP, HIDE_PAY;
    public static final ModConfigSpec.BooleanValue TOURNAMENT;
    public static final ModConfigSpec.IntValue TOURNAMENT_SECONDS, TOURNAMENT_PAY;
    public static final ModConfigSpec.DoubleValue TOURNAMENT_BLOW, TOURNAMENT_BODY, TOURNAMENT_GROWTH;
    public static final ModConfigSpec.BooleanValue OVER_ARMOUR;
    public static final ModConfigSpec.IntValue ARENA_REST_SECONDS, ARENA_WAVE_SECONDS;
    public static final ModConfigSpec.DoubleValue ARENA_BODY, ARENA_HARM, ARENA_REIRYOKU_BACK, ARENA_GROWTH, ARENA_GROWTH_MOST, ARENA_PAY;
    public static final ModConfigSpec.BooleanValue FRIENDS_SHARED_DEEDS;
    public static final ModConfigSpec.BooleanValue KARAKURA_TOWN;
    public static final ModConfigSpec.IntValue TOWN_PASSERS_BY;
    public static final ModConfigSpec.IntValue TOWN_LESSON_XP;
    public static final ModConfigSpec.IntValue TOWN_CLASS_XP;
    public static final ModConfigSpec.IntValue TOWN_ERRANDS;
    public static final ModConfigSpec.IntValue TOWN_ERRAND_PAY;
    public static final ModConfigSpec.DoubleValue TOWN_TROUBLE_MINUTES;
    public static final ModConfigSpec.IntValue TOWN_TROUBLE_REST;
    public static final ModConfigSpec.IntValue TOWN_TROUBLE_PAY;
    public static final ModConfigSpec.IntValue FESTIVAL_DAYS, SNOW_DAYS;
    public static final ModConfigSpec.BooleanValue MISSIONS, MISSION_GIFTS;
    public static final ModConfigSpec.IntValue MISSIONS_A_DAY, MISSION_XP, MISSION_PAY, MISSION_TEAR_SECONDS, MISSION_NEXT_SECONDS;
    public static final ModConfigSpec.DoubleValue MISSION_GROWTH_SHARE, MISSION_GROWTH_LEAST;
    public static final ModConfigSpec.BooleanValue PETS;
    public static final ModConfigSpec.DoubleValue PET_MINUTES;
    public static final ModConfigSpec.BooleanValue RIDES;
    public static final ModConfigSpec.DoubleValue RIDE_MINUTES, RIDE_SPEED;
    public static final ModConfigSpec.IntValue RIDE_REST;
    public static final ModConfigSpec.BooleanValue FISHING;
    public static final ModConfigSpec.BooleanValue CAMERA;
    public static final ModConfigSpec.IntValue ALBUM_PICTURES, WORLD_PICTURES;
    public static final ModConfigSpec.DoubleValue FISHING_WAIT;
    public static final ModConfigSpec.DoubleValue MEAL_MINUTES;
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue STARTING_REIRYOKU;
    public static final ModConfigSpec.DoubleValue AWARENESS_THRESHOLD;
    public static final ModConfigSpec.DoubleValue MAX_REIRYOKU;
    public static final ModConfigSpec.DoubleValue REGEN_FRACTION_PER_SECOND;
    public static final ModConfigSpec.DoubleValue REST_REGEN_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue RESPAWN_REIRYOKU_FRACTION;
    public static final ModConfigSpec.DoubleValue SHIMMER_FRACTION;

    public static final ModConfigSpec.DoubleValue MUNDANE_KILL_GROWTH_PER_MAX_HEALTH;
    public static final ModConfigSpec.DoubleValue SPIRIT_KILL_GROWTH_PER_REIATSU;
    public static final ModConfigSpec.DoubleValue PURIFICATION_GROWTH_MULTIPLIER;
    public static final ModConfigSpec.IntValue PLAYER_KILL_GROWTH_COOLDOWN_MINUTES;
    public static final ModConfigSpec.DoubleValue CLOSE_CALL_GROWTH;
    public static final ModConfigSpec.IntValue CLOSE_CALL_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue LEVEL_UP_GROWTH;

    public static final ModConfigSpec.IntValue MAX_STAT_LEVEL;
    public static final ModConfigSpec.DoubleValue ZANJUTSU_DAMAGE_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue HAKUDA_DAMAGE_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue HOHO_SPEED_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue REIATSU_CONTROL_REGEN_PER_LEVEL;

    public static final ModConfigSpec.BooleanValue DEATH_INTO_PLUS;
    public static final ModConfigSpec.BooleanValue ALWAYS_BECOME_PLUS;
    public static final ModConfigSpec.IntValue PLUS_DEATH_CHAIN_COST_SECONDS;

    public static final ModConfigSpec.IntValue CHAIN_OF_FATE_MINUTES;
    public static final ModConfigSpec.DoubleValue LOW_HEALTH_EROSION_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue NEAR_SHINIGAMI_EROSION_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue ENCROACHMENT_FRACTION;
    public static final ModConfigSpec.BooleanValue HOLLOWFICATION;
    public static final ModConfigSpec.DoubleValue HOLLOWFICATION_GROWTH;
    public static final ModConfigSpec.IntValue HOLLOW_BITE_CHAIN_COST_SECONDS;

    public static final ModConfigSpec.DoubleValue REIATSU_DIFFERENCE_RATIO;
    public static final ModConfigSpec.DoubleValue REIATSU_DIFFERENCE_MIN_DAMAGE;
    public static final ModConfigSpec.DoubleValue PRESSURE_DRAIN_FRACTION_PER_SECOND;
    public static final ModConfigSpec.DoubleValue PRESSURE_MIN_RATIO;
    public static final ModConfigSpec.DoubleValue PRESSURE_BASE_RADIUS;
    public static final ModConfigSpec.DoubleValue PRESSURE_MAX_RADIUS;

    public static final ModConfigSpec.DoubleValue SENSING_RANGE;
    public static final ModConfigSpec.DoubleValue SENSING_RANGE_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue SENSING_MAX_RANGE;
    public static final ModConfigSpec.DoubleValue SENSING_LOUD_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SENSING_HELD_IN_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SENSING_COST_FRACTION;
    public static final ModConfigSpec.DoubleValue SENSING_MIN_COST;
    public static final ModConfigSpec.IntValue SENSING_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue SENSING_MARK_SECONDS;
    public static final ModConfigSpec.IntValue SENSING_TRAINING_XP;
    public static final ModConfigSpec.DoubleValue SENSING_MIN_REIATSU;

    public static final ModConfigSpec.DoubleValue AWAKENING_GROWTH;

    public static final ModConfigSpec.IntValue GRADUATION_ZANJUTSU_LEVEL;
    public static final ModConfigSpec.IntValue GRADUATION_HAKUDA_LEVEL;
    public static final ModConfigSpec.IntValue GRADUATION_HOHO_LEVEL;
    public static final ModConfigSpec.IntValue GRADUATION_KIDO_LEVEL;
    public static final ModConfigSpec.IntValue ASAUCHI_REISSUE_MINUTES;
    public static final ModConfigSpec.IntValue KIDO_LESSON_XP;
    public static final ModConfigSpec.IntValue TESSAI_DRILL_XP;
    public static final ModConfigSpec.IntValue DUMMY_XP_PER_DAY;
    public static final ModConfigSpec.BooleanValue DUMMY_STUDENT_LESSONS;
    public static final ModConfigSpec.BooleanValue FIELD_TRIAL;
    public static final ModConfigSpec.DoubleValue FIELD_TRIAL_BREAK_IN_CHANCE;
    public static final ModConfigSpec.BooleanValue GOTEI_ENABLED;
    public static final ModConfigSpec.BooleanValue CANON_POSTS;
    public static final ModConfigSpec.IntValue POST_HOURS;
    public static final ModConfigSpec.IntValue MOVE_DAYS;
    public static final ModConfigSpec.IntValue ORDERS_A_DAY;
    public static final ModConfigSpec.IntValue ORDER_XP;
    public static final ModConfigSpec.IntValue ORDER_TEAR_SECONDS;
    public static final ModConfigSpec.BooleanValue ORDER_PAY;
    public static final ModConfigSpec.IntValue BOUT_SECONDS;
    public static final ModConfigSpec.DoubleValue BOUT_HEALTH;
    public static final ModConfigSpec.DoubleValue BOUT_BLOW;
    public static final ModConfigSpec.DoubleValue COMMANDER_HEALTH;
    public static final ModConfigSpec.DoubleValue COMMANDER_BLOW;
    public static final ModConfigSpec.DoubleValue CAPTAIN_SPAR_HEALTH, CAPTAIN_SPAR_BLOW, CAPTAIN_SPAR_VICTORY_SHARE;
    /** What each of the thirteen teaches does, in their order ({@link CaptainLesson}). */
    public static final List<ModConfigSpec.DoubleValue> CAPTAIN_LESSONS;

    public static final ModConfigSpec.DoubleValue KONSO_GROWTH;
    public static final ModConfigSpec.IntValue KONSO_REWARDED_PER_DAY;
    public static final ModConfigSpec.EnumValue<KonsoTarget> KONSO_SENDS_TO;
    public static final ModConfigSpec.BooleanValue KONSO_DUTY_SHINIGAMI;
    public static final ModConfigSpec.BooleanValue KONSO_DUTY_SENDS_HOME;
    public static final ModConfigSpec.IntValue KONSO_DUTY_AFTER_MINUTES;
    public static final ModConfigSpec.IntValue KONSO_DUTY_REVISIT_MINUTES;

    public static final ModConfigSpec.DoubleValue TRANSFER_FRACTION;
    public static final ModConfigSpec.IntValue GIVER_RECOVERY_MINUTES;
    public static final ModConfigSpec.DoubleValue LENT_REGEN_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue WOUNDED_ENCOUNTERS;
    public static final ModConfigSpec.DoubleValue ENCOUNTER_MIN_REIRYOKU;
    public static final ModConfigSpec.DoubleValue ENCOUNTER_CHANCE_PER_MINUTE;
    public static final ModConfigSpec.IntValue ENCOUNTER_COOLDOWN_MINUTES;

    public static final ModConfigSpec.IntValue SHUNPO_MIN_HOHO_LEVEL;
    public static final ModConfigSpec.DoubleValue SHUNPO_BASE_DISTANCE;
    public static final ModConfigSpec.DoubleValue SHUNPO_DISTANCE_PER_HOHO_LEVEL;
    public static final ModConfigSpec.DoubleValue SHUNPO_MAX_DISTANCE;
    public static final ModConfigSpec.DoubleValue SHUNPO_COST_FRACTION;
    public static final ModConfigSpec.DoubleValue SHUNPO_MASTER_COST_FRACTION;
    public static final ModConfigSpec.IntValue SHUNPO_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue SHUNPO_MASTER_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue SHUNPO_MASTERY_HOHO_LEVEL;
    public static final ModConfigSpec.IntValue SHUNPO_HOHO_XP;
    public static final ModConfigSpec.IntValue UTSUSEMI_MIN_HOHO_LEVEL;
    public static final ModConfigSpec.DoubleValue UTSUSEMI_COST_MULTIPLIER;
    public static final ModConfigSpec.IntValue UTSUSEMI_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue UTSUSEMI_IMAGE_SECONDS;

    public static final ModConfigSpec.IntValue SENKA_MIN_HOHO_LEVEL;
    public static final ModConfigSpec.IntValue SENKA_MIN_ZANJUTSU_LEVEL;
    public static final ModConfigSpec.DoubleValue SENKA_COST_FRACTION;
    public static final ModConfigSpec.IntValue SENKA_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue SENKA_THRUST_SHARE;
    public static final ModConfigSpec.IntValue SENKA_SEALED_SECONDS;
    public static final ModConfigSpec.DoubleValue SENKA_REIATSU_LEFT;
    public static final ModConfigSpec.DoubleValue SENKA_DRAWN_FRACTION;
    public static final ModConfigSpec.IntValue SENKA_XP;

    public static final ModConfigSpec.IntValue SHUNKO_MIN_HAKUDA_LEVEL;
    public static final ModConfigSpec.IntValue SHUNKO_MIN_KIDO_LEVEL;
    public static final ModConfigSpec.DoubleValue SHUNKO_CALL_FRACTION;
    public static final ModConfigSpec.DoubleValue SHUNKO_DRAIN_FRACTION_PER_SECOND;
    public static final ModConfigSpec.DoubleValue SHUNKO_HAKUDA_DRAIN_REDUCTION_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue SHUNKO_BLOW_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SHUNKO_SHOCK_SHARE;
    public static final ModConfigSpec.DoubleValue SHUNKO_THROW_BONUS;
    public static final ModConfigSpec.DoubleValue SHUNKO_SPEED_BONUS;
    public static final ModConfigSpec.DoubleValue SHUNKO_BURST_RADIUS;
    public static final ModConfigSpec.IntValue SHUNKO_REST_SECONDS;

    public static final ModConfigSpec.IntValue FOOTING_MIN_HOHO_LEVEL;
    public static final ModConfigSpec.DoubleValue FOOTING_DRAIN_FRACTION_PER_SECOND;
    public static final ModConfigSpec.DoubleValue FOOTING_HOHO_DRAIN_REDUCTION_PER_LEVEL;

    public static final ModConfigSpec.DoubleValue SHIHAKUSHO_SET_REGEN_BONUS;

    public static final ModConfigSpec.BooleanValue GARGANTA_ARRIVALS;
    public static final ModConfigSpec.DoubleValue ARRIVAL_CHANCE_PER_MINUTE;
    public static final ModConfigSpec.DoubleValue MAX_ARRIVAL_CHANCE_PER_MINUTE;
    public static final ModConfigSpec.DoubleValue ARRIVAL_NIGHT_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue ARRIVAL_PLUS_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue ARRIVAL_RELEASED_MULTIPLIER;
    public static final ModConfigSpec.IntValue ARRIVAL_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue ARRIVAL_GRACE_SECONDS;
    public static final ModConfigSpec.IntValue MAX_NEARBY_HOLLOWS;
    public static final ModConfigSpec.IntValue ACADEMY_SAFE_RADIUS;

    public static final ModConfigSpec.DoubleValue HOLLOW_HEALTH_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue HOLLOW_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue MASK_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue HOLLOW_REGEN_PER_SECOND;
    public static final ModConfigSpec.IntValue MASK_REGEN_PAUSE_SECONDS;
    public static final ModConfigSpec.DoubleValue MASK_FRAGMENT_CHANCE;
    public static final ModConfigSpec.BooleanValue HUNT_UNAWARE;
    public static final ModConfigSpec.BooleanValue HUNT_HOLLOW_PLAYERS;
    public static final ModConfigSpec.IntValue HOLLOW_LEAVE_AFTER_MINUTES;
    public static final ModConfigSpec.IntValue HOLLOW_HIT_STAT_XP;
    public static final ModConfigSpec.IntValue MASK_HIT_STAT_XP_BONUS;
    public static final ModConfigSpec.IntValue PURIFICATION_ZANJUTSU_XP;

    // Hollow players
    public static final ModConfigSpec.DoubleValue SATIETY_START;
    public static final ModConfigSpec.DoubleValue SATIETY_DRAIN_PER_MINUTE;
    public static final ModConfigSpec.DoubleValue SATIETY_PER_EXHAUSTION;
    public static final ModConfigSpec.DoubleValue SATIETY_RESPAWN_FLOOR;
    public static final ModConfigSpec.DoubleValue PEACEFUL_SATIETY_PER_SECOND;
    public static final ModConfigSpec.DoubleValue RAVENOUS_BELOW;
    public static final ModConfigSpec.DoubleValue RAVENOUS_REGEN_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue RAVENOUS_CLAW_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue HUNGRY_REIRYOKU_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue STARVING_DAMAGE;
    public static final ModConfigSpec.IntValue STARVING_INTERVAL_TICKS;
    public static final ModConfigSpec.DoubleValue HOLLOW_REGEN_BASE;
    public static final ModConfigSpec.DoubleValue HOLLOW_REGEN_PER_100;
    public static final ModConfigSpec.DoubleValue HOLLOW_REGEN_MAX;
    public static final ModConfigSpec.DoubleValue REGEN_SATIETY_PER_HEALTH;
    public static final ModConfigSpec.DoubleValue CLAW_DAMAGE_BASE;
    public static final ModConfigSpec.DoubleValue CLAW_DAMAGE_PER_SQRT;
    public static final ModConfigSpec.DoubleValue CLAW_DAMAGE_MAX;
    public static final ModConfigSpec.DoubleValue CLAW_ATTACKS_PER_SECOND;
    public static final ModConfigSpec.DoubleValue HIDE_ARMOR_BASE;
    public static final ModConfigSpec.DoubleValue HIDE_ARMOR_PER_SQRT;
    public static final ModConfigSpec.DoubleValue HIDE_ARMOR_MAX;
    public static final ModConfigSpec.BooleanValue HOLLOW_WEARS_ARMOR;
    public static final ModConfigSpec.BooleanValue HOLLOW_NIGHT_SIGHT;
    public static final ModConfigSpec.DoubleValue HOLLOW_SAFE_FALL;
    public static final ModConfigSpec.BooleanValue VILLAGERS_TRADE_WITH_HOLLOWS;
    public static final ModConfigSpec.IntValue DEVOUR_HOLD_TICKS;
    public static final ModConfigSpec.IntValue DEVOUR_PLUS_HOLD_TICKS;
    public static final ModConfigSpec.IntValue DEVOUR_COOLDOWN_TICKS;
    public static final ModConfigSpec.DoubleValue DEVOUR_HEALTH_FRACTION;
    public static final ModConfigSpec.DoubleValue DEVOUR_CRACKED_HEALTH_FRACTION;
    public static final ModConfigSpec.DoubleValue DEVOUR_REIATSU_RATIO;
    public static final ModConfigSpec.BooleanValue DEVOUR_PLAYERS;
    public static final ModConfigSpec.DoubleValue DEVOUR_HEAL_FRACTION;
    public static final ModConfigSpec.DoubleValue DEVOUR_REIRYOKU_FRACTION;
    public static final ModConfigSpec.DoubleValue DEVOUR_GROWTH_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue PLUS_SATIETY;
    public static final ModConfigSpec.DoubleValue MEAL_SATIETY_BASE;
    public static final ModConfigSpec.DoubleValue MEAL_SATIETY_PER_REIATSU;
    public static final ModConfigSpec.DoubleValue MEAL_SATIETY_MAX;
    public static final ModConfigSpec.DoubleValue REIATSU_PER_SOUL;
    public static final ModConfigSpec.DoubleValue DEATH_SOUL_LOSS_FRACTION;
    public static final ModConfigSpec.DoubleValue GNAW_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue HOLLOW_ARRIVAL_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SMALL_HOLLOW_HASTE;
    public static final ModConfigSpec.BooleanValue SMALL_HOLLOW_KEEPS_SOULS;
    public static final ModConfigSpec.BooleanValue RIVALS_HUNT_DRAWER;
    public static final ModConfigSpec.IntValue SCENT_RANGE;
    public static final ModConfigSpec.IntValue SCENT_INTERVAL_SECONDS;
    public static final ModConfigSpec.DoubleValue SCENT_BELOW;
    public static final ModConfigSpec.BooleanValue PURIFICATION_FREES;
    public static final ModConfigSpec.BooleanValue INSTRUCTOR_PURIFIES;
    public static final ModConfigSpec.DoubleValue HOLLOW_PLAYER_MASK_DAMAGE_MULTIPLIER;
    /** The leap of an Adjuchas and a Vasto Lorde, and their flesh growing back at once. */
    public static final ModConfigSpec.DoubleValue POUNCE_DISTANCE, POUNCE_VASTO_DISTANCE, POUNCE_DISTANCE_PER_ROOT, POUNCE_MAX_DISTANCE,
            POUNCE_COST, POUNCE_SHARE, POUNCE_VASTO_SHARE, REGROWTH_SHARE, REGROWTH_VASTO_SHARE, REGROWTH_COST, REGROWTH_SATIETY,
            REGROWTH_DEADLY_REST;
    public static final ModConfigSpec.IntValue POUNCE_REST, POUNCE_VASTO_REST, REGROWTH_REST_SECONDS;
    /** The numbers of the power of one kind of Hollow a player has eaten: each in its own section of {@code [hollow_player.gifts]}. */
    public record GiftNumbers(ModConfigSpec.DoubleValue cost, ModConfigSpec.IntValue restSeconds, ModConfigSpec.DoubleValue share) {
    }

    public static final ModConfigSpec.IntValue PACK_ADJUCHAS;
    public static final ModConfigSpec.IntValue PACK_VASTO_LORDE;
    public static final ModConfigSpec.DoubleValue PACK_KNEELS_AT;
    public static final ModConfigSpec.DoubleValue PACK_HEALTH;
    public static final ModConfigSpec.DoubleValue PACK_BITE;
    public static final ModConfigSpec.DoubleValue PACK_GREAT_SHARE;
    public static final ModConfigSpec.IntValue CROWN_HOLLOWS, CROWN_VASTO_LORDES, CROWN_PACK, ASTADO_GATHER_TICKS, ASTADO_REST_SECONDS;
    public static final ModConfigSpec.BooleanValue OWN_HOLLOWS, OWN_BOWS, OWN_FULLBRINGS;
    public static final ModConfigSpec.IntValue OWN_HOLLOW_WAIT_MINUTES, OWN_BOW_WAIT_MINUTES, OWN_FULLBRING_WAIT_MINUTES;
    public static final ModConfigSpec.DoubleValue OWN_HOLLOW_STRENGTH, OWN_BOW_STRENGTH, OWN_FULLBRING_STRENGTH;
    public static final ModConfigSpec.BooleanValue CROWN_BARAGGAN;
    public static final ModConfigSpec.DoubleValue CROWN_CLAWS, CROWN_HEALTH, CROWN_GIFTS, CROWN_REST, CROWN_REGROWTH_SHARE, ASTADO_DAMAGE, ASTADO_COST;
    public static final ModConfigSpec.IntValue GIFT_MEALS;
    public static final GiftNumbers GIFT_WEB, GIFT_SCREECH, GIFT_STING, GIFT_QUAKE, GIFT_BREATH, GIFT_HUNT, GIFT_PULSE, GIFT_SKIN;
    public static final ModConfigSpec.BooleanValue MUTATIONS;
    public static final ModConfigSpec.IntValue MUTATION_MEALS;
    public static final ModConfigSpec.DoubleValue WINGS_SINK;
    public static final ModConfigSpec.DoubleValue CARAPACE_ARMOR;
    public static final ModConfigSpec.DoubleValue CARAPACE_THORNS;
    public static final ModConfigSpec.DoubleValue FISTS_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue FISTS_SLAM_SHARE;
    public static final ModConfigSpec.DoubleValue HOUND_LEGS_SPEED;
    public static final ModConfigSpec.IntValue VENOM_TAIL_SECONDS;
    public static final ModConfigSpec.DoubleValue TAIL_HEALTH;
    public static final ModConfigSpec.IntValue TAIL_REGROW_SECONDS;

    public static final ModConfigSpec.BooleanValue FIRST_HOLLOW;
    public static final ModConfigSpec.IntValue FIRST_HOLLOW_DELAY_MINUTES;
    public static final ModConfigSpec.IntValue FIRST_HOLLOW_RETRY_MINUTES;
    public static final ModConfigSpec.BooleanValue FIRST_HOLLOW_WOUNDED_SHINIGAMI;

    public static final ModConfigSpec.BooleanValue AMBIENT_PLUSES;
    public static final ModConfigSpec.DoubleValue PLUS_CHANCE_PER_MINUTE;
    public static final ModConfigSpec.DoubleValue PLUS_VILLAGE_MULTIPLIER;
    public static final ModConfigSpec.IntValue MAX_NEARBY_PLUSES;
    public static final ModConfigSpec.IntValue PLUS_CHAIN_MINUTES;
    public static final ModConfigSpec.BooleanValue VILLAGER_PLUSES;
    public static final ModConfigSpec.IntValue VILLAGER_PLUS_CAP;

    public static final ModConfigSpec.IntValue DENREISHINKI_RANGE;

    public static final ModConfigSpec.DoubleValue BOND_MULTIPLIER;
    public static final ModConfigSpec.IntValue BOND_PER_MINUTE_CARRIED;
    public static final ModConfigSpec.IntValue BOND_PER_MEDITATION;
    public static final ModConfigSpec.IntValue BOND_PER_JINZEN;
    public static final ModConfigSpec.IntValue JINZEN_BOND_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue BOND_PER_PURIFIED_REIATSU;
    public static final ModConfigSpec.IntValue BOND_PURIFICATION_CAP;
    public static final ModConfigSpec.IntValue BOND_PER_CLOSE_CALL;
    public static final ModConfigSpec.DoubleValue SUBSTITUTE_CLOSE_CALL_MULTIPLIER;
    public static final ModConfigSpec.IntValue BOND_PER_SLEEP;
    public static final ModConfigSpec.IntValue SLEEP_BOND_COOLDOWN_MINUTES;
    public static final ModConfigSpec.IntValue SUBSTITUTE_CONSTANT_LEAN;
    public static final ModConfigSpec.DoubleValue NAME_MIN_REIRYOKU;
    public static final ModConfigSpec.DoubleValue NAME_GROWTH;
    public static final ModConfigSpec.IntValue JINZEN_RETRY_SECONDS;
    public static final ModConfigSpec.BooleanValue KEEP_ON_DEATH;

    public static final ModConfigSpec.DoubleValue SHIKAI_DRAIN_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue DRAIN_REDUCTION_PER_REIATSU_CONTROL_LEVEL;
    public static final ModConfigSpec.DoubleValue MIN_DRAIN_FRACTION;
    public static final ModConfigSpec.DoubleValue CONSTANT_RELEASE_ARRIVAL_MULTIPLIER;
    public static final ModConfigSpec.IntValue LASH_RETRACT_TICKS;

    public static final ModConfigSpec.DoubleValue BANKAI_RELEASE_COST_RATIO;
    public static final ModConfigSpec.DoubleValue BANKAI_DRAIN_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue BANKAI_MIN_DRAIN;
    public static final ModConfigSpec.DoubleValue BANKAI_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue BANKAI_BLACK_GETSUGA_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue BANKAI_SPEED_MOVEMENT_BONUS;
    public static final ModConfigSpec.DoubleValue BANKAI_SPEED_ATTACK_SPEED_BONUS;
    public static final ModConfigSpec.DoubleValue BANKAI_SPEED_SHUNPO_DISTANCE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue BANKAI_SPEED_SHUNPO_COST_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue BANKAI_SERPENT_REACH_BONUS;
    public static final ModConfigSpec.DoubleValue BANKAI_SERPENT_SWEEP_SHARE;
    public static final ModConfigSpec.DoubleValue BANKAI_SERPENT_BLAST_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue BANKAI_SERPENT_BLAST_RANGE;
    public static final ModConfigSpec.DoubleValue BANKAI_SPIRIT_HEALTH_BASE;
    public static final ModConfigSpec.DoubleValue BANKAI_SPIRIT_HEALTH_PER_ROOT;
    public static final ModConfigSpec.DoubleValue BANKAI_SPIRIT_BLOW_BASE;
    public static final ModConfigSpec.DoubleValue BANKAI_SPIRIT_BLOW_PER_ROOT;
    public static final ModConfigSpec.DoubleValue BANKAI_SPIRIT_FLOOR_SHARE;
    public static final ModConfigSpec.IntValue BANKAI_TRIAL_BOUT_SECONDS;
    public static final ModConfigSpec.DoubleValue BANKAI_TRIAL_LOSS_HEALTH;
    public static final ModConfigSpec.IntValue BANKAI_TRIAL_RING_RADIUS;
    public static final ModConfigSpec.BooleanValue BANKAI_TRIAL_SPIRIT_TESTS;
    public static final ModConfigSpec.IntValue BANKAI_TRIAL_HALVES_SECONDS;
    public static final ModConfigSpec.DoubleValue BANKAI_TRIAL_RISE_SHARE;
    public static final ModConfigSpec.IntValue BANKAI_TRIAL_BLADES;
    public static final ModConfigSpec.IntValue BANKAI_TENSHINTAI_WINDOW_DAYS;
    public static final ModConfigSpec.IntValue BANKAI_TENSHINTAI_PRICE;
    public static final ModConfigSpec.IntValue BANKAI_ROAD_HOURS;
    public static final ModConfigSpec.DoubleValue BANKAI_ROAD_MIN_MAX_REIRYOKU;
    public static final ModConfigSpec.IntValue BANKAI_MASTERY_FIRST_MINUTES, BANKAI_MASTERY_SECOND_MINUTES,
            BANKAI_MASTERY_THIRD_MINUTES;
    public static final ModConfigSpec.DoubleValue BANKAI_MASTERY_EASE, BANKAI_HIGA_ZEKKO_SHARE,
            BANKAI_GOKEI_SHARE, BANKAI_SENNEN_HYORO_SHARE, BANKAI_SENNEN_HYORO_HOLD_SECONDS,
            BANKAI_KUROI_GETSUGA_SHARE, BANKAI_ZETTAI_REIDO_SHARE, BANKAI_MUGETSU_SHARE,
            BANKAI_ZAGA_TEPPO_SHARE, BANKAI_SENKEI_SHARE, BANKAI_HAKUTEIKEN_SHARE,
            BANKAI_HYOTEN_HYAKKASO_SHARE, BANKAI_BUTO_RENJIN_SHARE, BANKAI_KOROSE_SHARE,
            BANKAI_TOTSUGEKI_SHARE, BANKAI_MAKAI_FUKUIN_SHOTAI_SHARE, BANKAI_DAISOJIN_SHARE, BANKAI_TENCHI_KAIJIN_SHARE, BANKAI_KUSARI_ARASHI_SHARE,
            BANKAI_KUSARI_ARASHI_HOLD_SECONDS, BANKAI_KOSHUKEI_SHARE,
            BANKAI_DANGYO_NO_FUCHI_SHARE, BANKAI_ITOKIRIBASAMI_SHARE, BANKAI_TSUKI_TSUKI_NO_MAI_SHARE,
            BANKAI_RYUMON_KAIKA_SHARE, BANKAI_NIGIRI_TSUBUSHI_SHARE, BANKAI_DANGAI_JOE_FACTOR,
            BANKAI_MUMYO_SHARE, BANKAI_TSUI_NO_NE_SHARE, BANKAI_TOMOGUI_SHARE, BANKAI_RAKKA_SHARE,
            BANKAI_PROMETHEUS_SHARE, BANKAI_EIN_HELDENLEBEN_SHARE, BANKAI_SANDBAG_BEAT_SHARE, BANKAI_DANCHI_SHARE,
            BANKAI_DAIRIN_SHARE, BANKAI_TENCHU_SHARE;
    public static final ModConfigSpec.IntValue BANKAI_DANGAI_JOE_SECONDS;
    public static final ModConfigSpec.IntValue BANKAI_MUGETSU_POWERLESS_MINUTES;

    public static final ModConfigSpec.DoubleValue GETSUGA_BASE_DAMAGE;
    public static final ModConfigSpec.DoubleValue GETSUGA_DAMAGE_PER_ROOT_REIRYOKU;
    public static final ModConfigSpec.DoubleValue GETSUGA_MAX_DAMAGE;
    public static final ModConfigSpec.DoubleValue GETSUGA_UNNAMED_MULTIPLIER;
    public static final ModConfigSpec.IntValue GETSUGA_NAMED_AFTER;
    public static final ModConfigSpec.DoubleValue GETSUGA_MIN_COST;
    public static final ModConfigSpec.DoubleValue GETSUGA_TAP_COST_FRACTION;
    public static final ModConfigSpec.DoubleValue GETSUGA_FULL_COST_FRACTION;
    public static final ModConfigSpec.IntValue GETSUGA_FULL_CHARGE_TICKS;
    public static final ModConfigSpec.IntValue GETSUGA_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue GETSUGA_GATHER_FADE_TICKS;
    public static final ModConfigSpec.DoubleValue GETSUGA_RANGE;
    public static final ModConfigSpec.BooleanValue GETSUGA_BREAKS_BLOCKS;
    public static final ModConfigSpec.DoubleValue GETSUGA_MAX_HARDNESS;
    public static final ModConfigSpec.IntValue GETSUGA_BLOCK_BUDGET;

    public static final ModConfigSpec.BooleanValue OWN_SWORDS;
    public static final ModConfigSpec.IntValue OWN_SWORD_WAIT_MINUTES;
    public static final ModConfigSpec.DoubleValue OWN_SWORD_STRENGTH, OWN_SWORD_MIST_HEALTH;

    public static final ModConfigSpec.DoubleValue SENBONZAKURA_HARM_SHARE, SENBONZAKURA_COST_PER_SECOND,
            SENBONZAKURA_SPEED, SENBONZAKURA_DRAG, SENBONZAKURA_WALL_SHARE, HYORINMARU_DRAGON_SHARE, HYORINMARU_HEAT_SHARE,
            HYORINMARU_HOLD_SECONDS, SODE_NO_SHIRAYUKI_FIRST_SHARE, SODE_NO_SHIRAYUKI_SECOND_SHARE,
            SODE_NO_SHIRAYUKI_THIRD_SHARE, SODE_NO_SHIRAYUKI_RING_RADIUS, SUZUMEBACHI_SECOND_STING_SHARE,
            NEJIBANA_WAVE_SHARE, NEJIBANA_THRUST_SHARE, NEJIBANA_NEAR_SHARE, HAINEKO_CUT_SHARE, HAINEKO_SPEED,
            HAINEKO_COST_PER_SECOND, WABISUKE_HOOK_SHARE, SENBONZAKURA_BANKAI_SPEED, SODE_NO_SHIRAYUKI_WHITE_OUT_SHARE,
            SHINSO_THRUST_SHARE, SHINSO_SWING_SHARE, SHINSO_REACH, SHINSO_BANKAI_REACH, TOBIUME_BALL_SHARE, TOBIUME_NET_SHARE,
            ASHISOGI_JIZO_NUMB_SECONDS, ASHISOGI_JIZO_HOLD_SECONDS, ASHISOGI_JIZO_BREATH_SHARE, ASHISOGI_JIZO_KONJIKI_SHARE,
            RYUJIN_JAKKA_SWEEP_SHARE, RYUJIN_JAKKA_RING_SHARE, ZANKA_CUT_SHARE, ZANKA_ROBE_SHARE,
            KAZESHINI_THROW_SHARE, KAZESHINI_CHAIN_SHARE, KAZESHINI_SLAM_SHARE, KAZESHINI_NOOSE_SHARE, KAZESHINI_DRAG_SHARE,
            KAZESHINI_LIFE_COST, SOGYO_HOLD_SHARE, SOGYO_RETURN_SHARE, SOGYO_BOLT_SHARE,
            KATEN_TOP_SHARE, KATEN_LEAP_SHARE, KATEN_LEAP_PER_BLOCK, KATEN_LEAP_MOST, KATEN_SHADOW_SHARE, KATEN_HIGH_FACTOR,
            KATEN_LOW_FACTOR, KARAMATSU_WOUND_SHARE, KARAMATSU_SPOTS_SHARE, KARAMATSU_ACT_SHARE,
            HOZUKIMARU_SPLIT_SHARE, HOZUKIMARU_LAST_SHARE, HOZUKIMARU_SALVE_SHARE, RYUMON_WHIRL_SHARE, RYUMON_CREST_BONUS,
            RYUMON_CREST_FILL, TENKEN_SWORD_SHARE, TENKEN_FIST_SHARE, TENKEN_GIANT_SHARE,
            TENKEN_SWEEP_SHARE, TENKEN_GIANT_FIST_SHARE, TENKEN_SHARED_WOUND, SUZUMUSHI_FAINT_SECONDS,
            SUZUMUSHI_RAIN_SHARE, SUZUMUSHI_DOME_RADIUS, SUZUMUSHI_UNSEEN_FACTOR,
            SAKANADE_INVERTED_SECONDS, SAKANADE_CUT_SHARE, SAKANADE_MIST_RADIUS, SAKANADE_MIST_BLOW_SHARE, SAKANADE_FLOWER_SHELTER,
            KINSHARA_FLOWER_SHARE, KINSHARA_ROSE_SHARE, KINSHARA_ROSE_FULL_SHARE, KINSHARA_WIRE_SHARE, KINSHARA_WIRE_LAST_SHARE,
            KINSHARA_WIRE_SECONDS, KINSHARA_HEARD, KINSHARA_SEA_SHARE, KINSHARA_LIFE_SECONDS,
            TACHIKAZE_CUT_SHARE, TACHIKAZE_BLAST_SHARE, TACHIKAZE_THRUST_SHARE, TACHIKAZE_THRUST_FULL_SHARE, TACHIKAZE_ARMS_LENGTH,
            TACHIKAZE_FIST_SHARE, TACHIKAZE_CONTACT_SHARE;
    public static final ModConfigSpec.IntValue ZANPAKUTO_ARTS_SCATTERED_SECONDS, HYORINMARU_COAT_SECONDS,
            HYORINMARU_DRAGON_WAIT_TICKS, HYORINMARU_CHAIN_WAIT_SECONDS, SODE_NO_SHIRAYUKI_RING_TICKS,
            SODE_NO_SHIRAYUKI_BEAT_TICKS, SODE_NO_SHIRAYUKI_WAIT_TICKS, SUZUMEBACHI_OPENS_TICKS, SUZUMEBACHI_LASTS_SECONDS,
            SUZUMEBACHI_SIDE_REST_SECONDS, NEJIBANA_WAIT_TICKS, HAINEKO_MOST, HAINEKO_LASTS_SECONDS, HAINEKO_WAIT_TICKS,
            WABISUKE_MOST, WABISUKE_LASTS_SECONDS, WABISUKE_WAIT_TICKS, SODE_NO_SHIRAYUKI_WHITE_OUT_TICKS,
            SODE_NO_SHIRAYUKI_THAW_TICKS, SHINSO_WAIT_TICKS, TOBIUME_WAIT_TICKS, TOBIUME_NET_WAIT_SECONDS,
            TOBIUME_NET_LASTS_SECONDS, ASHISOGI_JIZO_BREATH_TICKS, ASHISOGI_JIZO_WAIT_TICKS,
            ASHISOGI_JIZO_LIQUID_TICKS, ASHISOGI_JIZO_LIQUID_WAIT_SECONDS, RYUJIN_JAKKA_BURN_SECONDS, RYUJIN_JAKKA_WAIT_TICKS,
            RYUJIN_JAKKA_RING_SECONDS, RYUJIN_JAKKA_RING_WAIT_SECONDS, KAZESHINI_WAIT_TICKS, KAZESHINI_CHAIN_WAIT_TICKS,
            KAZESHINI_DRAG_WAIT_TICKS, SOGYO_HOLD_TICKS, SOGYO_WAIT_TICKS, SOGYO_CHARM_SECONDS,
            KATEN_WAIT_TICKS, KATEN_SHADOW_WAIT_TICKS, KARAMATSU_SPOTS_WAIT_TICKS, HOZUKIMARU_WAIT_TICKS,
            HOZUKIMARU_SALVE_WAIT_SECONDS, TENKEN_WAIT_TICKS, TENKEN_FIST_WAIT_TICKS,
            SUZUMUSHI_SONG_WAIT_SECONDS, SUZUMUSHI_RAIN_WAIT_SECONDS, SUZUMUSHI_DOME_WAIT_SECONDS,
            SAKANADE_WAIT_SECONDS, SAKANADE_CUT_WAIT_TICKS, SAKANADE_FLOWER_WAIT_SECONDS,
            KINSHARA_WAIT_TICKS, KINSHARA_WIRE_WAIT_SECONDS, KINSHARA_SEA_WAIT_SECONDS,
            TACHIKAZE_WAIT_TICKS, TACHIKAZE_THRUST_WAIT_SECONDS, TACHIKAZE_CONTACT_WAIT_TICKS;

    public static final ModConfigSpec.DoubleValue KIDO_POWER_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue KIDO_EISHOHAKI_SHARE;
    public static final ModConfigSpec.DoubleValue KIDO_EISHOHAKI_SHARE_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue KIDO_EISHOHAKI_MAX_SHARE;
    public static final ModConfigSpec.IntValue KIDO_STRIKE_XP_BONUS;
    public static final ModConfigSpec.BooleanValue KIDO_CHAT_CASTING;
    public static final ModConfigSpec.IntValue KIDO_CHANT_XP_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue KIDO_MISFIRE_CHANCE;
    public static final ModConfigSpec.IntValue KIDO_MISFIRE_LEVELS;
    public static final ModConfigSpec.DoubleValue KIDO_MISFIRE_DAMAGE_SHARE;
    public static final ModConfigSpec.IntValue KAIDO_SELF_LEVEL;
    public static final ModConfigSpec.DoubleValue KAIDO_SELF_SHARE;
    public static final ModConfigSpec.DoubleValue KAIDO_REFILL_BELOW;
    public static final ModConfigSpec.DoubleValue KAIDO_REFILL_FACTOR;
    public static final ModConfigSpec.DoubleValue KIDO_BAKUDO_GRADE_PER_NUMBER;
    public static final ModConfigSpec.DoubleValue KIDO_BAKUDO_SKILL_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue KIDO_BAKUDO_BREAK_BELOW;
    public static final ModConfigSpec.DoubleValue KIDO_BAKUDO_TAKEN_OVER_STRENGTH;
    public static final ModConfigSpec.IntValue KIDO_BAKUDO_PIN_SECONDS;
    public static final ModConfigSpec.DoubleValue KIDO_DANKU_REIATSU_MARGIN;
    public static final ModConfigSpec.DoubleValue KIDO_DANKU_WEIGHT_BALA;
    public static final ModConfigSpec.DoubleValue KIDO_DANKU_WEIGHT_CERO;
    public static final ModConfigSpec.DoubleValue KIDO_DANKU_WEIGHT_GRAN_REY_CERO;
    public static final ModConfigSpec.DoubleValue KIDO_DANKU_WEIGHT_GETSUGA;
    public static final ModConfigSpec.DoubleValue KIDO_DANKU_WEIGHT_HEILIG_PFEIL;
    public static final ModConfigSpec.DoubleValue KIDO_DANKU_WEIGHT_LETZT_PFEIL;

    public static final ModConfigSpec.EnumValue<BloodlineMode> QUINCY_BLOODLINE_MODE;
    public static final ModConfigSpec.DoubleValue QUINCY_CHANCE;
    public static final ModConfigSpec.DoubleValue QUINCY_ECHT_CHANCE;
    public static final ModConfigSpec.BooleanValue SOUL_FORM_ENABLED;
    public static final ModConfigSpec.BooleanValue SOUL_FORM_BODY_CAN_DIE;
    public static final ModConfigSpec.DoubleValue SOUL_FORM_REFILL_OUT;
    public static final ModConfigSpec.DoubleValue SOUL_FORM_REFILL_GIGAI;
    public static final ModConfigSpec.IntValue SOUL_FORM_BADGE_HOLLOWS;
    public static final ModConfigSpec.BooleanValue SOUL_FORM_STRICT;
    public static final ModConfigSpec.DoubleValue SOUL_FORM_KON_CHANCE;
    public static final ModConfigSpec.DoubleValue FULLBRING_BIRTH_CHANCE;
    public static final ModConfigSpec.IntValue FULLBRING_BOND_MINUTES;
    public static final ModConfigSpec.DoubleValue FULLBRING_AWAKEN_GROWTH;
    public static final ModConfigSpec.DoubleValue FULLBRING_RELEASE_COST;
    public static final ModConfigSpec.DoubleValue FULLBRING_RELEASE_DRAIN;
    public static final ModConfigSpec.DoubleValue FULLBRING_WEAPON_DAMAGE;
    public static final ModConfigSpec.DoubleValue FULLBRING_FOOTWEAR_SPEED;
    public static final ModConfigSpec.DoubleValue FULLBRING_KEEPSAKE_ARMOR;
    public static final ModConfigSpec.DoubleValue BRINGER_LIGHT_DISTANCE;
    public static final ModConfigSpec.DoubleValue BRINGER_LIGHT_COST;
    public static final ModConfigSpec.IntValue BRINGER_LIGHT_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue FULLBRING_COMPLETE_MASTERY;
    public static final ModConfigSpec.DoubleValue FULLBRING_COMPLETE_GROWTH;
    public static final ModConfigSpec.DoubleValue FULLBRING_COMPLETE_GIFT_FACTOR, FULLBRING_REGAINED_GIFT_FACTOR, FULLBRING_REGAINED_DRAIN;
    public static final ModConfigSpec.BooleanValue QUINCY_GIVE_CROSS;
    public static final ModConfigSpec.BooleanValue QUINCY_ALLOW_HYBRIDS;
    public static final ModConfigSpec.BooleanValue QUINCY_DEATH_INTO_PLUS;
    public static final ModConfigSpec.BooleanValue FULLBRING_DEATH_INTO_PLUS;
    public static final ModConfigSpec.DoubleValue QUINCY_SENSE_RANGE;
    public static final ModConfigSpec.IntValue QUINCY_TIER_1_TRAINING;
    public static final ModConfigSpec.IntValue QUINCY_TIER_2_TRAINING;
    public static final ModConfigSpec.IntValue QUINCY_TIER_3_TRAINING;
    public static final ModConfigSpec.DoubleValue QUINCY_TIER_UP_GROWTH;
    public static final ModConfigSpec.DoubleValue REISHI_BASE_MAX;
    public static final ModConfigSpec.DoubleValue REISHI_MAX_PER_TIER;
    public static final ModConfigSpec.DoubleValue REISHI_PASSIVE_PER_SECOND;
    public static final ModConfigSpec.DoubleValue REISHI_CHANNEL_PER_SECOND;
    public static final ModConfigSpec.DoubleValue QUINCY_GARB_GATHER_BONUS;
    public static final ModConfigSpec.DoubleValue BOGEN_BASE_DAMAGE;
    public static final ModConfigSpec.DoubleValue BOGEN_DAMAGE_PER_TIER;
    public static final ModConfigSpec.DoubleValue BOGEN_DAMAGE_PER_ROOT_REIRYOKU;
    public static final ModConfigSpec.DoubleValue BOGEN_MAX_DAMAGE;
    public static final ModConfigSpec.DoubleValue BOGEN_HOLLOW_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue BOGEN_BASE_COST;
    public static final ModConfigSpec.DoubleValue BOGEN_FULL_DRAW_EXTRA_COST;
    public static final ModConfigSpec.DoubleValue BOGEN_REIRYOKU_FALLBACK_RATE;
    public static final ModConfigSpec.IntValue PFEIL_LIFE_TICKS;
    public static final ModConfigSpec.IntValue HIRENKYAKU_MIN_TIER;
    public static final ModConfigSpec.DoubleValue HIRENKYAKU_BASE_DISTANCE;
    public static final ModConfigSpec.DoubleValue HIRENKYAKU_MAX_DISTANCE;
    public static final ModConfigSpec.DoubleValue HIRENKYAKU_COST;
    public static final ModConfigSpec.DoubleValue HIRENKYAKU_MASTER_COST;
    public static final ModConfigSpec.IntValue HIRENKYAKU_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue HIRENKYAKU_MASTER_COOLDOWN_TICKS;
    public static final ModConfigSpec.DoubleValue QUINCY_FOOTING_REISHI_PER_SECOND;
    public static final ModConfigSpec.DoubleValue VENE_REDUCTION;
    public static final ModConfigSpec.DoubleValue VENE_MAX_REDUCTION;
    public static final ModConfigSpec.DoubleValue ARTERIE_BONUS;
    public static final ModConfigSpec.DoubleValue ARTERIE_MAX_BONUS;
    public static final ModConfigSpec.DoubleValue VENE_DRAIN_PER_SECOND;
    public static final ModConfigSpec.DoubleValue ARTERIE_DRAIN_PER_SECOND;
    public static final ModConfigSpec.DoubleValue ARTERIE_REIATSU_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue HOLLOW_POISON_ENABLED;
    public static final ModConfigSpec.DoubleValue HOLLOW_POISON_PER_DAMAGE;
    public static final ModConfigSpec.DoubleValue HOLLOW_POISON_DECAY_PER_MINUTE;
    public static final ModConfigSpec.DoubleValue HOLLOW_POISON_AURA_PER_SECOND;
    public static final ModConfigSpec.IntValue SANREI_DRAW_TICKS;
    public static final ModConfigSpec.DoubleValue SANREI_HOLD_UPKEEP_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SANREI_GATHER_MULTIPLIER;
    public static final ModConfigSpec.IntValue SANREI_POINTS_PER_DAY;
    public static final ModConfigSpec.IntValue SANREI_DAYS_TO_MASTER;
    public static final ModConfigSpec.DoubleValue SANREI_MASTERED_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SANREI_MASTERED_DAMAGE_CAP;
    public static final ModConfigSpec.DoubleValue SANREI_FLANK_DAMAGE_FRACTION;
    public static final ModConfigSpec.DoubleValue SANREI_FLANK_COST;
    public static final ModConfigSpec.BooleanValue LETZT_ENABLED;
    public static final ModConfigSpec.IntValue LETZT_DURATION_TICKS;
    public static final ModConfigSpec.DoubleValue LETZT_POOL_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue LETZT_GATHER_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue LETZT_MIN_DENSITY;
    public static final ModConfigSpec.IntValue LETZT_DRAW_TICKS;
    public static final ModConfigSpec.DoubleValue LETZT_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue LETZT_DAMAGE_CAP;
    public static final ModConfigSpec.DoubleValue LETZT_SHOT_SPEED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue LETZT_MOVEMENT_BONUS;
    public static final ModConfigSpec.DoubleValue LETZT_REIATSU_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue LETZT_HIRENKYAKU_DISTANCE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue LETZT_HIRENKYAKU_COST_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue LETZT_HIRENKYAKU_COOLDOWN_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue LETZT_PFEIL_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue LETZT_PFEIL_MAX_DAMAGE;
    public static final ModConfigSpec.IntValue LETZT_PFEIL_PIERCE;
    public static final ModConfigSpec.DoubleValue LETZT_PFEIL_SPEED;
    public static final ModConfigSpec.DoubleValue LETZT_PFEIL_COST;
    public static final ModConfigSpec.BooleanValue LETZT_PFEIL_BREAKS_BLOCKS;
    public static final ModConfigSpec.IntValue LETZT_PFEIL_CARVE_BLOCKS;
    public static final ModConfigSpec.DoubleValue LETZT_PFEIL_MAX_HARDNESS;
    public static final ModConfigSpec.IntValue RESTORE_SEALED_TICKS;
    public static final ModConfigSpec.IntValue RESTORE_ARROW_SEALED_TICKS;
    public static final ModConfigSpec.BooleanValue RESTORE_SOLO_RITE;
    public static final ModConfigSpec.IntValue RESTORE_RITE_TICKS;
    public static final ModConfigSpec.DoubleValue RESTORE_MAX_HEALTH_FRACTION;
    public static final ModConfigSpec.IntValue RESTORE_MAX_FOOD;
    public static final ModConfigSpec.DoubleValue SEALED_REIATSU_MULTIPLIER;
    public static final ModConfigSpec.IntValue GINREI_DRAW_TICKS;
    public static final ModConfigSpec.DoubleValue GINREI_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue GINREI_DAMAGE_CAP;
    public static final ModConfigSpec.DoubleValue GINREI_STREAM_COST;
    public static final ModConfigSpec.DoubleValue GINREI_STREAM_DAMAGE_FRACTION;
    public static final ModConfigSpec.DoubleValue LICHT_REGEN_COST;
    public static final ModConfigSpec.IntValue LICHT_REGEN_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue LICHT_REGEN_ARROWS;
    public static final ModConfigSpec.DoubleValue LICHT_REGEN_DAMAGE_FRACTION;
    public static final ModConfigSpec.DoubleValue SEELE_FORM_COST;
    public static final ModConfigSpec.DoubleValue SEELE_UPKEEP_PER_SECOND;
    public static final ModConfigSpec.DoubleValue SEELE_DAMAGE;
    public static final ModConfigSpec.DoubleValue SEELE_ATTACK_SPEED;
    public static final ModConfigSpec.DoubleValue SEELE_HOLLOW_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SEELE_ARMOR_IGNORED;
    public static final ModConfigSpec.DoubleValue SEELE_DRAIN_FRACTION;
    public static final ModConfigSpec.DoubleValue SEELE_DRAIN_MAX;
    public static final ModConfigSpec.DoubleValue SEELE_FIRED_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SEELE_FIRED_COST;
    public static final ModConfigSpec.IntValue SEELE_STUCK_DESPAWN_TICKS;
    public static final ModConfigSpec.DoubleValue GINTO_FILL_COST;
    public static final ModConfigSpec.IntValue GINTO_COOLDOWN_TICKS;
    public static final ModConfigSpec.DoubleValue GINTO_RANGE;
    public static final ModConfigSpec.DoubleValue HEIZEN_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue HEIZEN_MAX_DAMAGE;
    public static final ModConfigSpec.IntValue GRITZ_MAX_TICKS;
    public static final ModConfigSpec.IntValue WOLKE_TICKS;
    public static final ModConfigSpec.DoubleValue WOLKE_RADIUS;
    public static final ModConfigSpec.DoubleValue SPRENGER_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SPRENGER_MAX_DAMAGE;
    public static final ModConfigSpec.IntValue VOLL_TRAINING_AFTER_RESTORE;
    public static final ModConfigSpec.DoubleValue VOLL_START_COST;
    public static final ModConfigSpec.DoubleValue VOLL_START_MIN_REISHI;
    public static final ModConfigSpec.IntValue VOLL_COOLDOWN_TICKS;
    public static final ModConfigSpec.DoubleValue VOLL_POOL_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue VOLL_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue VOLL_DAMAGE_CAP;
    public static final ModConfigSpec.DoubleValue VOLL_REIATSU_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue VOLL_UPKEEP_PER_SECOND;
    public static final ModConfigSpec.DoubleValue VOLL_FLIGHT_UPKEEP_PER_SECOND;
    public static final ModConfigSpec.DoubleValue VOLL_HALO_BREAK_FRACTION;
    public static final ModConfigSpec.IntValue SCHRIFT_CHANGE_DAYS;
    public static final ModConfigSpec.DoubleValue ANTITHESIS_COST;
    public static final ModConfigSpec.IntValue ANTITHESIS_REST_SECONDS;
    public static final ModConfigSpec.DoubleValue ANTITHESIS_REMEMBERS_SECONDS;
    public static final ModConfigSpec.DoubleValue ANTITHESIS_MOST_SHARE;
    public static final ModConfigSpec.DoubleValue WIND_COST;
    public static final ModConfigSpec.IntValue WIND_REST_SECONDS;
    public static final ModConfigSpec.DoubleValue WIND_SECONDS;
    public static final ModConfigSpec.DoubleValue WIND_MOST_SHARE;
    public static final ModConfigSpec.DoubleValue POWER_COST;
    public static final ModConfigSpec.IntValue POWER_REST_SECONDS;
    public static final ModConfigSpec.DoubleValue POWER_SHARE;
    public static final ModConfigSpec.DoubleValue POWER_BLOWS;
    public static final ModConfigSpec.DoubleValue GLUTTON_COST;
    public static final ModConfigSpec.IntValue GLUTTON_REST_SECONDS;
    public static final ModConfigSpec.DoubleValue GLUTTON_SHARE;
    public static final ModConfigSpec.DoubleValue GLUTTON_MENDS;
    public static final ModConfigSpec.DoubleValue GLUTTON_POWER_SECONDS;
    public static final ModConfigSpec.DoubleValue ZOMBIE_COST;
    public static final ModConfigSpec.IntValue ZOMBIE_REST_SECONDS;
    public static final ModConfigSpec.DoubleValue ZOMBIE_SPLASH_SHARE;
    public static final ModConfigSpec.DoubleValue ZOMBIE_BLOOD_SECONDS;
    public static final ModConfigSpec.IntValue ZOMBIE_MOST;
    public static final ModConfigSpec.DoubleValue ZOMBIE_SECONDS;
    public static final ModConfigSpec.DoubleValue ZOMBIE_BLOW_SHARE;
    public static final ModConfigSpec.DoubleValue LOVE_COST;
    public static final ModConfigSpec.IntValue LOVE_REST_SECONDS;
    public static final ModConfigSpec.DoubleValue LOVE_SHARE;
    public static final ModConfigSpec.DoubleValue LOVE_SECONDS;
    public static final ModConfigSpec.IntValue LOVE_MOST;
    public static final ModConfigSpec.DoubleValue LOVE_BLOW_SHARE;
    public static final ModConfigSpec.DoubleValue SKLAVEREI_RADIUS;
    public static final ModConfigSpec.DoubleValue SKLAVEREI_UPKEEP_PER_SECOND;
    public static final ModConfigSpec.DoubleValue SKLAVEREI_HOLLOW_DAMAGE;
    public static final ModConfigSpec.DoubleValue SKLAVEREI_PLAYER_DRAIN;
    public static final ModConfigSpec.DoubleValue SKLAVEREI_PROJECTILE_GAIN;
    public static final ModConfigSpec.DoubleValue SKLAVEREI_MAX_GAIN_PER_PULSE;
    public static final ModConfigSpec.DoubleValue SKLAVEREI_POISON_PER_HOLLOW;
    public static final ModConfigSpec.BooleanValue ELDER_VISITS;
    public static final ModConfigSpec.IntValue ELDER_COOLDOWN_MINUTES;
    public static final ModConfigSpec.IntValue ELDER_LESSON_TRAINING;
    public static final ModConfigSpec.IntValue ELDER_MAX_LESSONS;
    public static final ModConfigSpec.IntValue ELDER_RESTORE_AFTER_TICKS;
    public static final ModConfigSpec.DoubleValue ELDER_ARROW_DAMAGE;
    public static final ModConfigSpec.BooleanValue HUNTER_ENABLED;
    public static final ModConfigSpec.DoubleValue HUNTER_CHANCE;
    public static final ModConfigSpec.IntValue HUNTER_GUARANTEE_KILLS;
    public static final ModConfigSpec.IntValue HUNTER_COOLDOWN_MINUTES;
    public static final ModConfigSpec.DoubleValue HUNTER_ARROW_DAMAGE;
    public static final ModConfigSpec.DoubleValue HUNTER_IN_BAIT_CHANCE;
    public static final ModConfigSpec.BooleanValue HOLLOWS_HUNT_HUNTER;
    public static final ModConfigSpec.DoubleValue RANSOTENGAI_DRAIN_PERCENT;
    public static final ModConfigSpec.DoubleValue RANSOTENGAI_MIN_REIRYOKU;
    public static final ModConfigSpec.DoubleValue RANSOTENGAI_FAILING_HEALTH;
    public static final ModConfigSpec.IntValue RANSOTENGAI_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue RANSOTENGAI_COLLAPSE_SECONDS;
    public static final ModConfigSpec.IntValue RANSOTENGAI_TRIAL_SECONDS;
    public static final ModConfigSpec.IntValue RANSOTENGAI_TRIAL_HOLD_SECONDS;
    public static final ModConfigSpec.DoubleValue RANSOTENGAI_HYBRID_DRAIN;

    public static final ModConfigSpec.BooleanValue BAIT_ENABLED;
    public static final ModConfigSpec.IntValue BAIT_DURATION_MINUTES;
    public static final ModConfigSpec.IntValue BAIT_RADIUS;
    public static final ModConfigSpec.IntValue BAIT_MAX_SITES;
    public static final ModConfigSpec.IntValue BAIT_SITE_SPACING;
    public static final ModConfigSpec.IntValue BAIT_FINALE_ARRIVALS;
    public static final ModConfigSpec.IntValue BAIT_FIRST_WAVE_SECONDS;
    public static final ModConfigSpec.IntValue BAIT_INTERVAL_START_SECONDS;
    public static final ModConfigSpec.IntValue BAIT_INTERVAL_END_SECONDS;
    public static final ModConfigSpec.IntValue BAIT_MAX_ALIVE;
    public static final ModConfigSpec.IntValue BAIT_ALIVE_PER_SOUL;
    public static final ModConfigSpec.IntValue BAIT_ALIVE_CAP;
    public static final ModConfigSpec.DoubleValue BAIT_LURE_START;
    public static final ModConfigSpec.DoubleValue BAIT_LURE_GAIN;
    public static final ModConfigSpec.IntValue BAIT_FINALE_MIN_SECONDS;
    public static final ModConfigSpec.IntValue BAIT_FINALE_MAX_SECONDS;
    public static final ModConfigSpec.IntValue BAIT_ABANDON_MINUTES;
    public static final ModConfigSpec.IntValue CONTEST_MINUTES;

    public static final ModConfigSpec.DoubleValue MENOS_FINALE_GILLIAN_CHANCE;
    public static final ModConfigSpec.DoubleValue MENOS_ARRIVAL_SHARE;
    public static final ModConfigSpec.DoubleValue MENOS_GILLIAN_MIN_REIATSU;
    public static final ModConfigSpec.DoubleValue MENOS_ADJUCHAS_MIN_REIATSU;
    public static final ModConfigSpec.DoubleValue MENOS_ADJUCHAS_SHARE;
    public static final ModConfigSpec.IntValue MENOS_ADJUCHAS_PACK_SIZE;
    public static final ModConfigSpec.DoubleValue MENOS_ADJUCHAS_EXTRA_AT_REIATSU;
    public static final ModConfigSpec.IntValue MENOS_MAX_ALIVE;
    public static final ModConfigSpec.IntValue MENOS_SPACING;
    public static final ModConfigSpec.IntValue MENOS_LIFETIME_MINUTES;
    public static final ModConfigSpec.DoubleValue GILLIAN_RETREAT_HEALTH;
    public static final ModConfigSpec.IntValue GILLIAN_FEED_INTERVAL_SECONDS;
    public static final ModConfigSpec.DoubleValue GILLIAN_FEED_REACH;
    public static final ModConfigSpec.BooleanValue GILLIAN_TRAMPLES_LEAVES;
    public static final ModConfigSpec.DoubleValue ADJUCHAS_HUNGER_HEALTH;
    public static final ModConfigSpec.BooleanValue CERO_BREAKS_BLOCKS;
    public static final ModConfigSpec.DoubleValue CERO_MAX_HARDNESS;
    public static final ModConfigSpec.DoubleValue CERO_BLAST_SHARE;
    public static final ModConfigSpec.DoubleValue GILLIAN_CERO_DAMAGE;
    public static final ModConfigSpec.IntValue GILLIAN_CERO_CHARGE_TICKS;
    public static final ModConfigSpec.IntValue GILLIAN_CERO_AIM_LOCK_TICKS;
    public static final ModConfigSpec.DoubleValue GILLIAN_CERO_RANGE;
    public static final ModConfigSpec.DoubleValue GILLIAN_CERO_MIN_RANGE;
    public static final ModConfigSpec.DoubleValue GILLIAN_CERO_RADIUS;
    public static final ModConfigSpec.DoubleValue GILLIAN_CERO_BLAST_RADIUS;
    public static final ModConfigSpec.IntValue GILLIAN_CERO_MAX_BLOCKS;
    public static final ModConfigSpec.IntValue GILLIAN_CERO_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue GILLIAN_CERO_KNOCKBACK;
    public static final ModConfigSpec.DoubleValue ADJUCHAS_CERO_DAMAGE;
    public static final ModConfigSpec.IntValue ADJUCHAS_CERO_CHARGE_TICKS;
    public static final ModConfigSpec.IntValue ADJUCHAS_CERO_AIM_LOCK_TICKS;
    public static final ModConfigSpec.DoubleValue ADJUCHAS_CERO_RANGE;
    public static final ModConfigSpec.DoubleValue ADJUCHAS_CERO_MIN_RANGE;
    public static final ModConfigSpec.DoubleValue ADJUCHAS_CERO_RADIUS;
    public static final ModConfigSpec.DoubleValue ADJUCHAS_CERO_BLAST_RADIUS;
    public static final ModConfigSpec.IntValue ADJUCHAS_CERO_MAX_BLOCKS;
    public static final ModConfigSpec.IntValue ADJUCHAS_CERO_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue ADJUCHAS_CERO_KNOCKBACK;
    public static final ModConfigSpec.BooleanValue NEGACION_MOB_RESCUE;
    public static final ModConfigSpec.IntValue NEGACION_MOB_INTERVAL_SECONDS;
    public static final ModConfigSpec.DoubleValue NEGACION_MOB_CHANCE;
    public static final ModConfigSpec.IntValue NEGACION_MOB_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue NEGACION_MOB_REACH;
    public static final ModConfigSpec.DoubleValue NEGACION_RESCUE_HEALTH;
    public static final ModConfigSpec.BooleanValue NEGACION_PLAYER_CAST;
    public static final ModConfigSpec.DoubleValue NEGACION_PLAYER_RANGE;
    public static final ModConfigSpec.DoubleValue NEGACION_PLAYER_COST_FRACTION;
    public static final ModConfigSpec.DoubleValue NEGACION_PLAYER_MIN_COST;
    public static final ModConfigSpec.IntValue NEGACION_PLAYER_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue NEGACION_OFFER_SECONDS;
    public static final ModConfigSpec.IntValue NEGACION_HOLD_SECONDS;
    public static final ModConfigSpec.DoubleValue NEGACION_RISE_SPEED;
    public static final ModConfigSpec.BooleanValue NEGACION_PLAYER_TO_RESPAWN;
    public static final ModConfigSpec.IntValue NEGACION_FALL_GUARD_SECONDS;

    /** The numbers of one Menos form a Hollow player can rise to, each in its own section of {@code [hollow_evolution]}. */
    public record MenosForm(ModConfigSpec.DoubleValue scale, ModConfigSpec.DoubleValue healthBonus,
            ModConfigSpec.DoubleValue speedMultiplier, ModConfigSpec.DoubleValue clawMultiplier,
            ModConfigSpec.DoubleValue clawAttacksPerSecond, ModConfigSpec.DoubleValue hideBonus,
            ModConfigSpec.DoubleValue regenerationMultiplier, ModConfigSpec.DoubleValue stepBonus,
            ModConfigSpec.DoubleValue reiryokuGrowth, ModConfigSpec.DoubleValue ceroDamage,
            ModConfigSpec.IntValue ceroChargeTicks, ModConfigSpec.DoubleValue ceroRadius) {
    }

    public static final MenosForm GILLIAN_FORM;
    public static final MenosForm ADJUCHAS_FORM;
    public static final MenosForm VASTO_LORDE_FORM;
    public static final ModConfigSpec.IntValue GILLIAN_SOULS;
    public static final ModConfigSpec.IntValue GILLIAN_HOLLOWS;
    public static final ModConfigSpec.IntValue ADJUCHAS_HOLLOWS;
    public static final ModConfigSpec.IntValue ADJUCHAS_MENOS;
    public static final ModConfigSpec.IntValue VASTO_HOLLOWS;
    public static final ModConfigSpec.IntValue VASTO_ADJUCHAS;
    public static final ModConfigSpec.DoubleValue VASTO_DESTINED_SHARE;
    public static final ModConfigSpec.IntValue VASTO_MAX;
    public static final ModConfigSpec.EnumValue<HollowTier.Regression> ADJUCHAS_REGRESSION;
    public static final ModConfigSpec.IntValue REGRESS_MINUTES;
    public static final ModConfigSpec.BooleanValue GILLIAN_MINDLESS;
    public static final ModConfigSpec.DoubleValue MENOS_RIVAL_SHARE;
    public static final ModConfigSpec.DoubleValue CERO_MIN_CHARGE;
    public static final ModConfigSpec.DoubleValue CERO_COST_FRACTION;
    public static final ModConfigSpec.DoubleValue CERO_MIN_COST;
    public static final ModConfigSpec.IntValue CERO_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue CERO_DAMAGE_PER_ROOT_REIRYOKU;
    public static final ModConfigSpec.DoubleValue CERO_MAX_DAMAGE;
    public static final ModConfigSpec.DoubleValue CERO_RANGE;

    public static final ModConfigSpec.DoubleValue SHRIEKER_HEALTH;
    public static final ModConfigSpec.DoubleValue SHRIEKER_DAMAGE;
    public static final ModConfigSpec.IntValue SHRIEKER_RETURN_DAYS;
    public static final ModConfigSpec.DoubleValue SHRIEKER_MIN_MAX_REIRYOKU;
    public static final ModConfigSpec.DoubleValue SHRIEKER_ARRIVAL_SHARE;
    public static final ModConfigSpec.IntValue SHRIEKER_LEECHES;
    public static final ModConfigSpec.IntValue SHRIEKER_LEECHES_AT_ONCE;
    public static final ModConfigSpec.DoubleValue SHRIEKER_LEECH_DAMAGE;
    public static final ModConfigSpec.DoubleValue SHRIEKER_HEAD_DAMAGE;
    public static final ModConfigSpec.DoubleValue SINNER_SHARE;

    public static final ModConfigSpec.DoubleValue GRAND_FISHER_HEALTH;
    public static final ModConfigSpec.DoubleValue GRAND_FISHER_DAMAGE;
    public static final ModConfigSpec.IntValue GRAND_FISHER_RETURN_DAYS;
    public static final ModConfigSpec.DoubleValue GRAND_FISHER_LURE_REACH;
    public static final ModConfigSpec.IntValue GRAND_FISHER_LURE_FADE_SECONDS;
    public static final ModConfigSpec.DoubleValue GRAND_FISHER_LURE_HEALTH;
    public static final ModConfigSpec.DoubleValue GRAND_FISHER_FLOOR_SHARE;
    public static final ModConfigSpec.IntValue GRAND_FISHER_ESCAPE_DAYS;
    public static final ModConfigSpec.DoubleValue GRAND_FISHER_AMBUSH_CHANCE;
    public static final ModConfigSpec.DoubleValue GRAND_FISHER_RAIN_WEIGHT;
    public static final ModConfigSpec.DoubleValue GRAND_FISHER_AMBUSH_MIN_REIRYOKU;
    public static final ModConfigSpec.IntValue GRAND_FISHER_LURE_WAIT_SECONDS;

    public static final ModConfigSpec.DoubleValue VASTO_LORDE_HEALTH;
    public static final ModConfigSpec.DoubleValue VASTO_LORDE_DAMAGE;
    public static final ModConfigSpec.IntValue VASTO_LORDE_MIN_RADIUS;
    public static final ModConfigSpec.IntValue VASTO_LORDE_MAX_ALIVE;
    public static final ModConfigSpec.IntValue VASTO_LORDE_LOOK_SECONDS;
    public static final ModConfigSpec.DoubleValue VASTO_LORDE_CHANCE;
    public static final ModConfigSpec.DoubleValue VASTO_LORDE_CERO_DAMAGE;
    public static final ModConfigSpec.IntValue VASTO_LORDE_CERO_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue VASTO_LORDE_DASH_BLOCKS;
    public static final ModConfigSpec.IntValue VASTO_LORDE_DASH_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue VASTO_LORDE_PRESENCE_RADIUS;
    public static final ModConfigSpec.DoubleValue VASTO_LORDE_PRESENCE_HARM;
    public static final ModConfigSpec.DoubleValue VASTO_LORDE_HIDE_SHARE;
    public static final ModConfigSpec.DoubleValue VASTO_LORDE_REGEN_PER_SECOND;
    public static final ModConfigSpec.IntValue VASTO_LORDE_REGEN_DELAY_SECONDS;
    public static final ModConfigSpec.IntValue VASTO_LORDE_DEVOUR_COUNT;
    public static final ModConfigSpec.DoubleValue RUNUGANGA_HEALTH;
    public static final ModConfigSpec.DoubleValue RUNUGANGA_DAMAGE;
    public static final ModConfigSpec.IntValue RUNUGANGA_REFORM_SECONDS;
    public static final ModConfigSpec.DoubleValue RUNUGANGA_REFORM_SHARE;
    public static final ModConfigSpec.IntValue RUNUGANGA_RETURN_DAYS;
    public static final ModConfigSpec.IntValue RUNUGANGA_LANDING_GRACE_SECONDS;
    public static final ModConfigSpec.IntValue RUNUGANGA_SOAK_SECONDS;
    public static final ModConfigSpec.DoubleValue RUNUGANGA_SOAKED_HARM;
    public static final ModConfigSpec.DoubleValue RUNUGANGA_PIT_RADIUS;
    public static final ModConfigSpec.IntValue RUNUGANGA_PIT_SECONDS;
    public static final ModConfigSpec.DoubleValue RUNUGANGA_PIT_PULL;
    public static final ModConfigSpec.IntValue RUNUGANGA_PIT_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue GRIMMJOW_HEALTH;
    public static final ModConfigSpec.IntValue GRIMMJOW_RETURN_DAYS;
    public static final ModConfigSpec.DoubleValue GRIMMJOW_CATCH_CHANCE;
    public static final ModConfigSpec.IntValue GRIMMJOW_GARRA_SECONDS;
    public static final ModConfigSpec.DoubleValue GRIMMJOW_GARRA_DAMAGE;
    public static final ModConfigSpec.IntValue GRIMMJOW_DESGARRON_SECONDS;
    public static final ModConfigSpec.IntValue GRIMMJOW_DESGARRON_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue GRIMMJOW_DESGARRON_DAMAGE;
    public static final ModConfigSpec.DoubleValue AARONIERO_HEALTH;
    public static final ModConfigSpec.IntValue AARONIERO_RETURN_DAYS;
    public static final ModConfigSpec.DoubleValue AARONIERO_BARE_MULTIPLIER;
    public static final ModConfigSpec.IntValue AARONIERO_NEJIBANA_SECONDS;
    public static final ModConfigSpec.IntValue AARONIERO_NEJIBANA_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue AARONIERO_NEJIBANA_DAMAGE;
    public static final ModConfigSpec.IntValue AARONIERO_LASH_SECONDS;
    public static final ModConfigSpec.IntValue AARONIERO_LASH_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue AARONIERO_LASH_DAMAGE;
    public static final ModConfigSpec.IntValue AARONIERO_THRUST_SECONDS;
    public static final ModConfigSpec.IntValue AARONIERO_THRUST_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue AARONIERO_THRUST_DAMAGE;
    public static final ModConfigSpec.DoubleValue SZAYELAPORRO_HEALTH;
    public static final ModConfigSpec.IntValue SZAYELAPORRO_RETURN_DAYS;
    public static final ModConfigSpec.BooleanValue SZAYELAPORRO_SEAL;
    public static final ModConfigSpec.DoubleValue SZAYELAPORRO_ENGINE_HEALTH;
    public static final ModConfigSpec.DoubleValue SZAYELAPORRO_SERVANT_HEALTH;
    public static final ModConfigSpec.DoubleValue SZAYELAPORRO_MEND_HEALTH;
    public static final ModConfigSpec.IntValue SZAYELAPORRO_MEND_SECONDS;
    public static final ModConfigSpec.IntValue SZAYELAPORRO_MEND_TICKS;
    public static final ModConfigSpec.IntValue SZAYELAPORRO_COPIES;
    public static final ModConfigSpec.IntValue SZAYELAPORRO_RAIN_SECONDS;
    public static final ModConfigSpec.IntValue SZAYELAPORRO_RAIN_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue SZAYELAPORRO_COPY_HEALTH;
    public static final ModConfigSpec.DoubleValue SZAYELAPORRO_COPY_DAMAGE;
    public static final ModConfigSpec.IntValue SZAYELAPORRO_COPY_SECONDS;
    public static final ModConfigSpec.IntValue SZAYELAPORRO_TITERE_SECONDS;
    public static final ModConfigSpec.IntValue SZAYELAPORRO_TITERE_WIND_UP_TICKS;
    public static final ModConfigSpec.IntValue SZAYELAPORRO_TITERE_GEM_TICKS;
    public static final ModConfigSpec.DoubleValue SZAYELAPORRO_TITERE_DAMAGE;
    public static final ModConfigSpec.BooleanValue SZAYELAPORRO_GABRIEL;
    public static final ModConfigSpec.IntValue SZAYELAPORRO_GABRIEL_TICKS;
    public static final ModConfigSpec.DoubleValue SZAYELAPORRO_GABRIEL_HEALTH;
    public static final ModConfigSpec.DoubleValue ZOMMARI_HEALTH;
    public static final ModConfigSpec.IntValue ZOMMARI_RETURN_DAYS;
    public static final ModConfigSpec.IntValue ZOMMARI_SONIDO_TICKS;
    public static final ModConfigSpec.IntValue ZOMMARI_GEMELOS_SECONDS;
    public static final ModConfigSpec.IntValue ZOMMARI_GEMELOS_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue ZOMMARI_GEMELOS_DAMAGE;
    public static final ModConfigSpec.IntValue ZOMMARI_AMOR_SECONDS;
    public static final ModConfigSpec.IntValue ZOMMARI_AMOR_WIND_UP_TICKS;
    public static final ModConfigSpec.IntValue ZOMMARI_AMOR_HOLD_TICKS;
    public static final ModConfigSpec.IntValue ZOMMARI_EMBRION_TICKS;
    public static final ModConfigSpec.DoubleValue ZOMMARI_EMBRION_HEALTH;
    public static final ModConfigSpec.DoubleValue ZOMMARI_EMBRION_HARM;
    public static final ModConfigSpec.DoubleValue NNOITRA_HEALTH;
    public static final ModConfigSpec.IntValue NNOITRA_RETURN_DAYS;
    public static final ModConfigSpec.DoubleValue NNOITRA_SKIN_FIRST_SHARE;
    public static final ModConfigSpec.IntValue NNOITRA_SKIN_SECONDS;
    public static final ModConfigSpec.IntValue NNOITRA_SWEEP_SECONDS;
    public static final ModConfigSpec.IntValue NNOITRA_SWEEP_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue NNOITRA_SWEEP_DAMAGE;
    public static final ModConfigSpec.DoubleValue NNOITRA_HAND_SHARE;
    public static final ModConfigSpec.IntValue NNOITRA_THROW_SECONDS;
    public static final ModConfigSpec.IntValue NNOITRA_THROW_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue NNOITRA_THROW_DAMAGE;
    public static final ModConfigSpec.IntValue NNOITRA_SCYTHES_SECONDS;
    public static final ModConfigSpec.IntValue NNOITRA_SCYTHES_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue NNOITRA_SCYTHES_DAMAGE;
    public static final ModConfigSpec.IntValue NNOITRA_ARM_SECONDS;
    public static final ModConfigSpec.DoubleValue NNOITRA_SIX_ARMS_SHARE;
    public static final ModConfigSpec.DoubleValue NNOITRA_TESLA_HEALTH;
    public static final ModConfigSpec.IntValue NNOITRA_GUARD_SECONDS;
    public static final ModConfigSpec.BooleanValue NNOITRA_VERRUGA;
    public static final ModConfigSpec.DoubleValue NNOITRA_VERRUGA_DAMAGE;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_HEALTH;
    public static final ModConfigSpec.IntValue ULQUIORRA_RETURN_DAYS;
    public static final ModConfigSpec.IntValue ULQUIORRA_HAND_SECONDS;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_HAND_SHARE;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_DRAW_SHARE;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_RELEASED_HEALTH_SHARE;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_SEGUNDA_HEALTH_SHARE;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_CERO_OSCURAS_DAMAGE;
    public static final ModConfigSpec.IntValue ULQUIORRA_CERO_OSCURAS_SECONDS;
    public static final ModConfigSpec.IntValue ULQUIORRA_CERO_OSCURAS_CHARGE_TICKS;
    public static final ModConfigSpec.IntValue ULQUIORRA_DIVE_SECONDS;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_DIVE_DAMAGE;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_DIVE_RADIUS;
    public static final ModConfigSpec.IntValue ULQUIORRA_TAIL_SECONDS;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_TAIL_DAMAGE;
    public static final ModConfigSpec.IntValue ULQUIORRA_LANZA_SECONDS;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_LANZA_DAMAGE;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_LANZA_RADIUS;
    public static final ModConfigSpec.IntValue ULQUIORRA_LANZA_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue ULQUIORRA_MEND_HEALTH;
    public static final ModConfigSpec.IntValue ULQUIORRA_MEND_TICKS;
    public static final ModConfigSpec.DoubleValue YAMMY_HEALTH;
    public static final ModConfigSpec.IntValue YAMMY_RETURN_DAYS;
    public static final ModConfigSpec.IntValue YAMMY_FIST_SECONDS;
    public static final ModConfigSpec.IntValue YAMMY_FIST_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue YAMMY_FIST_DAMAGE;
    public static final ModConfigSpec.IntValue YAMMY_DRIVEN_TICKS;
    public static final ModConfigSpec.IntValue YAMMY_TOPPLE_BLOWS;
    public static final ModConfigSpec.IntValue YAMMY_DOWN_TICKS;
    public static final ModConfigSpec.DoubleValue YAMMY_DOWN_MULTIPLIER;
    public static final ModConfigSpec.IntValue YAMMY_ANGRY_SECONDS;
    public static final ModConfigSpec.DoubleValue YAMMY_RELEASED_HEALTH_SHARE;
    public static final ModConfigSpec.DoubleValue YAMMY_IRA_FIST_DAMAGE;
    public static final ModConfigSpec.DoubleValue YAMMY_THROWN_BALA_DAMAGE;
    public static final ModConfigSpec.IntValue YAMMY_STAMP_SECONDS;
    public static final ModConfigSpec.IntValue YAMMY_STAMP_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue YAMMY_STAMP_DAMAGE;
    public static final ModConfigSpec.DoubleValue YAMMY_LAST_HEALTH_SHARE;
    public static final ModConfigSpec.DoubleValue YAMMY_LAST_FIST_DAMAGE;
    public static final ModConfigSpec.IntValue YAMMY_LAST_FIST_SECONDS;
    public static final ModConfigSpec.IntValue YAMMY_GONZUI_SECONDS;
    public static final ModConfigSpec.DoubleValue YAMMY_GONZUI_SHARE;
    public static final ModConfigSpec.DoubleValue HARRIBEL_HEALTH;
    public static final ModConfigSpec.DoubleValue HARRIBEL_RELEASED_HEALTH_SHARE;
    public static final ModConfigSpec.IntValue HARRIBEL_RETURN_DAYS;
    public static final ModConfigSpec.IntValue HARRIBEL_OLA_AZUL_SECONDS;
    public static final ModConfigSpec.IntValue HARRIBEL_OLA_AZUL_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue HARRIBEL_OLA_AZUL_DAMAGE;
    public static final ModConfigSpec.IntValue HARRIBEL_GOTA_SECONDS, HARRIBEL_GOTA_WIND_UP_TICKS, HARRIBEL_WATER_SECONDS;
    public static final ModConfigSpec.IntValue HARRIBEL_HIRVIENDO_SECONDS, HARRIBEL_HIRVIENDO_WIND_UP_TICKS;
    public static final ModConfigSpec.IntValue HARRIBEL_CASCADA_SECONDS, HARRIBEL_CASCADA_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue HARRIBEL_GOTA_DAMAGE, HARRIBEL_HIRVIENDO_DAMAGE;
    public static final ModConfigSpec.DoubleValue HARRIBEL_CASCADA_DAMAGE;
    public static final ModConfigSpec.BooleanValue HARRIBEL_MERCY;
    public static final ModConfigSpec.DoubleValue BARAGGAN_HEALTH;
    public static final ModConfigSpec.DoubleValue BARAGGAN_RELEASED_HEALTH_SHARE;
    public static final ModConfigSpec.IntValue BARAGGAN_RETURN_DAYS;
    public static final ModConfigSpec.IntValue BARAGGAN_AXE_SECONDS;
    public static final ModConfigSpec.IntValue BARAGGAN_AXE_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue BARAGGAN_AXE_DAMAGE;
    public static final ModConfigSpec.IntValue BARAGGAN_SONIDO_SECONDS;
    public static final ModConfigSpec.DoubleValue BARAGGAN_RING_PACE;
    public static final ModConfigSpec.IntValue BARAGGAN_TOUCH_SECONDS;
    public static final ModConfigSpec.IntValue BARAGGAN_TOUCH_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue BARAGGAN_TOUCH_DAMAGE;
    public static final ModConfigSpec.IntValue BARAGGAN_YEARS_SECONDS;
    public static final ModConfigSpec.DoubleValue BARAGGAN_YEARS_RETURNED;
    public static final ModConfigSpec.IntValue BARAGGAN_RESPIRA_SECONDS, BARAGGAN_RESPIRA_WIND_UP_TICKS;
    public static final ModConfigSpec.IntValue BARAGGAN_RESPIRA_LIES_SECONDS;
    public static final ModConfigSpec.DoubleValue STARRK_HEALTH;
    public static final ModConfigSpec.DoubleValue STARRK_RELEASED_HEALTH_SHARE;
    public static final ModConfigSpec.IntValue STARRK_RETURN_DAYS;
    public static final ModConfigSpec.DoubleValue FORMER_ART_DAMAGE;
    public static final ModConfigSpec.BooleanValue FRACCION_COME;
    public static final ModConfigSpec.DoubleValue HARRIBEL_BESTIAS_HEALTH;
    public static final ModConfigSpec.DoubleValue AYON_HEALTH;
    public static final ModConfigSpec.DoubleValue BARAGGAN_FRACCION_HEALTH;
    public static final ModConfigSpec.DoubleValue GRIMMJOW_FRACCION_HEALTH;
    public static final ModConfigSpec.DoubleValue RAID_NIGHTS;
    public static final ModConfigSpec.DoubleValue CELL_WARDENS_HEALTH;
    public static final ModConfigSpec.IntValue CELL_WARDENS_RETURN_DAYS;
    public static final ModConfigSpec.DoubleValue WONDERWEISS_HEALTH;
    public static final ModConfigSpec.DoubleValue WONDERWEISS_MEND;
    public static final ModConfigSpec.DoubleValue WONDERWEISS_BURST;
    public static final ModConfigSpec.IntValue WONDERWEISS_RETURN_DAYS;
    public static final ModConfigSpec.IntValue ORIHIME_DAYS;
    public static final ModConfigSpec.DoubleValue ROKA_MENDS;
    public static final ModConfigSpec.DoubleValue EXEQUIAS_CHANCE;
    public static final ModConfigSpec.DoubleValue RUDBORNN_HEALTH;
    public static final ModConfigSpec.DoubleValue CALAVERA_HEALTH;
    public static final ModConfigSpec.DoubleValue CALAVERA_DAMAGE;
    public static final ModConfigSpec.IntValue RAID_LEAST_REIRYOKU;
    public static final ModConfigSpec.DoubleValue DORDONI_HEALTH;
    public static final ModConfigSpec.IntValue DORDONI_RETURN_DAYS;
    public static final ModConfigSpec.DoubleValue CIRUCCI_HEALTH;
    public static final ModConfigSpec.IntValue CIRUCCI_RETURN_DAYS;
    public static final ModConfigSpec.DoubleValue GANTENBAINNE_HEALTH;
    public static final ModConfigSpec.IntValue GANTENBAINNE_RETURN_DAYS;
    public static final ModConfigSpec.DoubleValue LUPPI_HEALTH;
    public static final ModConfigSpec.IntValue LUPPI_RETURN_DAYS;
    public static final ModConfigSpec.IntValue STARRK_LET_BE_SECONDS;
    public static final ModConfigSpec.DoubleValue STARRK_CERO_DAMAGE;
    public static final ModConfigSpec.IntValue STARRK_CERO_GATHER_TICKS;
    public static final ModConfigSpec.IntValue STARRK_CERO_SECONDS;
    public static final ModConfigSpec.IntValue STARRK_NEAR_SECONDS;
    public static final ModConfigSpec.IntValue STARRK_VOLLEY_SECONDS;
    public static final ModConfigSpec.IntValue STARRK_VOLLEY_WIND_UP_TICKS;
    public static final ModConfigSpec.DoubleValue STARRK_VOLLEY_DAMAGE;
    public static final ModConfigSpec.IntValue STARRK_VOLLEY_DEGREES;
    public static final ModConfigSpec.IntValue STARRK_PACK_SECONDS, STARRK_WOLVES;
    public static final ModConfigSpec.DoubleValue STARRK_WOLF_DAMAGE, STARRK_EMPTY_HARM, STARRK_BOTH_SHARE;
    public static final ModConfigSpec.DoubleValue ESPADA_GRAN_REY_CERO_SHARE;
    public static final ModConfigSpec.IntValue ESPADA_GRAN_REY_CERO_SECONDS;
    public static final ModConfigSpec.IntValue ESPADA_GRAN_REY_CERO_AIM_LOCK_TICKS;
    public static final ModConfigSpec.BooleanValue ESPADA_STAMP_IN_OLD_WORLDS;

    public static final ModConfigSpec.BooleanValue NATURAL_ARRANCAR;
    public static final ModConfigSpec.DoubleValue ADJUCHAS_TEAR_CHANCE;
    public static final ModConfigSpec.DoubleValue VASTO_TEAR_CHANCE;
    public static final ModConfigSpec.DoubleValue TEAR_CHANCE_PER_FAILURE;
    public static final ModConfigSpec.IntValue TEAR_CHANNEL_SECONDS;
    public static final ModConfigSpec.IntValue TEAR_RETRY_MINUTES;
    public static final ModConfigSpec.IntValue TEAR_CALM_SECONDS;
    public static final ModConfigSpec.DoubleValue TEAR_MIN_REIRYOKU_FRACTION;
    public static final ModConfigSpec.DoubleValue TEAR_COST_FRACTION;
    public static final ModConfigSpec.DoubleValue TEAR_FAILURE_HEALTH_FRACTION;
    public static final ModConfigSpec.IntValue TEAR_FAILURE_PAUSE_SECONDS;
    public static final ModConfigSpec.IntValue BLADE_REFORM_MINUTES;
    public static final ModConfigSpec.DoubleValue RESURRECCION_MIN_FRACTION;
    public static final ModConfigSpec.DoubleValue RESURRECCION_COST_FRACTION;
    public static final ModConfigSpec.DoubleValue RESURRECCION_END_FRACTION;
    public static final ModConfigSpec.IntValue RESURRECCION_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue RESURRECCION_CERO_MULTIPLIER;

    public static final ModConfigSpec.IntValue SEGUNDA_FOUGHT_MINUTES, SEGUNDA_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue SEGUNDA_BRINK, SEGUNDA_GROWTH, SEGUNDA_EASE, SEGUNDA_MIN_FRACTION,
            SEGUNDA_COST_FRACTION, SEGUNDA_DRAIN_MULTIPLIER, SEGUNDA_HEALTH_MULTIPLIER, SEGUNDA_SPEED_BONUS,
            SEGUNDA_DAMAGE_BONUS, SEGUNDA_CERO_MULTIPLIER;

    /** The numbers of one aspect of death, the power an Espada's seat gives: each in its own section of {@code [arrancar.aspects]}. */
    public record AspectNumbers(ModConfigSpec.DoubleValue cost, ModConfigSpec.IntValue restSeconds,
                                ModConfigSpec.DoubleValue share, ModConfigSpec.DoubleValue fullShare) {
    }

    public static final AspectNumbers SOLITUDE, OLD_AGE, SACRIFICE, EMPTINESS, DESPAIR, DESTRUCTION, INTOXICATION, MADNESS, GREED, RAGE;
    public static final ModConfigSpec.DoubleValue SOLITUDE_SECONDS, OLD_AGE_LIES_SECONDS, SACRIFICE_BLOOD, DESPAIR_HIDE, INTOXICATION_SECONDS,
            INTOXICATION_BLOW, GREED_MENDS, RAGE_SECONDS, RAGE_BLOWS;

    /**
     * The numbers of an Arrancar by the Menos form it rose from, each in its own section of {@code [arrancar]}:
     * what it is worth sealed and in Resurrección, its blade, what becoming one adds, the release's drain, and
     * where its Sonído's reach, its Hierro's share and its Bala's damage start before reiryoku adds to them.
     */
    public record ArrancarOrigin(ModConfigSpec.DoubleValue sealedHealthBonus, ModConfigSpec.DoubleValue releasedHealthBonus,
            ModConfigSpec.DoubleValue releasedSpeedBonus, ModConfigSpec.DoubleValue releasedDamageMultiplier,
            ModConfigSpec.DoubleValue bladeDamage, ModConfigSpec.DoubleValue reiryokuGrowth,
            ModConfigSpec.DoubleValue releaseDrainPerSecond, ModConfigSpec.DoubleValue sonidoDistance,
            ModConfigSpec.DoubleValue hierroShare, ModConfigSpec.DoubleValue balaDamage) {
    }

    public static final ArrancarOrigin GILLIAN_ARRANCAR;
    public static final ArrancarOrigin ADJUCHAS_ARRANCAR;
    public static final ArrancarOrigin VASTO_LORDE_ARRANCAR;

    public static final ModConfigSpec.DoubleValue SONIDO_DISTANCE_PER_ROOT;
    public static final ModConfigSpec.DoubleValue SONIDO_MAX_DISTANCE;
    public static final ModConfigSpec.DoubleValue SONIDO_RELEASED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SONIDO_COST_FRACTION;
    public static final ModConfigSpec.DoubleValue SONIDO_MIN_COST;
    public static final ModConfigSpec.IntValue SONIDO_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue SONIDO_RELEASED_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue SONIDO_UNSENSED_TICKS;

    public static final ModConfigSpec.DoubleValue HIERRO_SHARE_PER_ROOT;
    public static final ModConfigSpec.DoubleValue HIERRO_RELEASED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue HIERRO_MAX_SHARE;
    public static final ModConfigSpec.DoubleValue HIERRO_PIERCE_RATIO;

    public static final ModConfigSpec.DoubleValue PESQUISA_RANGE;
    public static final ModConfigSpec.DoubleValue PESQUISA_RANGE_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue PESQUISA_MAX_RANGE;
    public static final ModConfigSpec.DoubleValue PESQUISA_RELEASED_MULTIPLIER;
    public static final ModConfigSpec.IntValue PESQUISA_FOCUS_TICKS;
    public static final ModConfigSpec.DoubleValue PESQUISA_COST_FRACTION;
    public static final ModConfigSpec.DoubleValue PESQUISA_MIN_COST;
    public static final ModConfigSpec.IntValue PESQUISA_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue PESQUISA_MARK_SECONDS;
    public static final ModConfigSpec.IntValue PESQUISA_TRAINING_XP;
    public static final ModConfigSpec.DoubleValue PESQUISA_MIN_REIATSU;

    public static final ModConfigSpec.DoubleValue BALA_DAMAGE_PER_ROOT;
    public static final ModConfigSpec.DoubleValue BALA_MAX_DAMAGE;
    public static final ModConfigSpec.DoubleValue BALA_RELEASED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue BALA_COST_FRACTION;
    public static final ModConfigSpec.DoubleValue BALA_MIN_COST;
    public static final ModConfigSpec.IntValue BALA_COOLDOWN_TICKS;
    public static final ModConfigSpec.DoubleValue BALA_RANGE;
    public static final ModConfigSpec.DoubleValue BALA_RADIUS;
    public static final ModConfigSpec.DoubleValue BALA_KNOCKBACK;

    public static final ModConfigSpec.DoubleValue GRAN_REY_CERO_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue GRAN_REY_CERO_MAX_DAMAGE;
    public static final ModConfigSpec.DoubleValue GRAN_REY_CERO_CHARGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue GRAN_REY_CERO_RANGE;
    public static final ModConfigSpec.DoubleValue GRAN_REY_CERO_RADIUS;
    public static final ModConfigSpec.DoubleValue GRAN_REY_CERO_BLAST_RADIUS;
    public static final ModConfigSpec.IntValue GRAN_REY_CERO_MAX_BLOCKS;
    public static final ModConfigSpec.BooleanValue GRAN_REY_CERO_BREAKS_BLOCKS;
    public static final ModConfigSpec.DoubleValue GRAN_REY_CERO_KNOCKBACK;
    public static final ModConfigSpec.DoubleValue GRAN_REY_CERO_COST_FRACTION;
    public static final ModConfigSpec.DoubleValue GRAN_REY_CERO_MIN_COST;
    public static final ModConfigSpec.IntValue GRAN_REY_CERO_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue GRAN_REY_CERO_BLOOD_HEALTH;
    public static final ModConfigSpec.DoubleValue GRAN_REY_CERO_MIN_HEALTH_LEFT;
    public static final ModConfigSpec.BooleanValue GRAN_REY_CERO_PRIVARON_FIRES;
    public static final ModConfigSpec.DoubleValue ESPADA_MIN_MAX_REIRYOKU;
    public static final ModConfigSpec.IntValue RANK_ABSENT_HOURS;
    public static final ModConfigSpec.BooleanValue PRIVARON_ESPADA;
    public static final ModConfigSpec.BooleanValue NUMERO_TATTOO;

    public static final ModConfigSpec.BooleanValue ARRANCAR_NPC_ARRIVALS;
    public static final ModConfigSpec.BooleanValue ARRANCAR_NPC_NIGHT_ONLY;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_ARRIVAL_SHARE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_MIN_REIATSU;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_GROUP_MIN_REIATSU;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_GROUP_SHARE;
    public static final ModConfigSpec.IntValue ARRANCAR_NPC_FRACCION_MIN;
    public static final ModConfigSpec.IntValue ARRANCAR_NPC_FRACCION_MAX;
    public static final ModConfigSpec.IntValue ARRANCAR_NPC_MAX_ALIVE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_SPACING;
    public static final ModConfigSpec.IntValue ARRANCAR_NPC_LIFETIME_MINUTES;
    public static final ModConfigSpec.IntValue ARRANCAR_NPC_IDLE_LEAVE_SECONDS;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_FOLLOW_RANGE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.IntValue ARRANCAR_NPC_FIRST_CERO_SECONDS;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_CERO_RANGE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_CERO_MIN_RANGE;
    public static final ModConfigSpec.IntValue ARRANCAR_NPC_CERO_AIM_LOCK_TICKS;
    public static final ModConfigSpec.BooleanValue ARRANCAR_NPC_CERO_BREAKS_BLOCKS;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_BALA_MIN_RANGE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_SONIDO_MIN_RANGE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_SONIDO_MAX_RANGE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_SONIDO_DODGE_CHANCE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_SONIDO_DODGE_BLOCKS;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_FOLLOW_DISTANCE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_CATCH_UP_DISTANCE;
    public static final ModConfigSpec.BooleanValue ARRANCAR_NPC_LEADER_HOLDS_BACK;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_LEADER_JOINS_WITHIN;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_GUARD_RANGE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_BARE_CHESTED_SHARE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_UNIFORM_DROP_CHANCE;
    public static final ModConfigSpec.BooleanValue ARRANCAR_NPC_RECALL;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_RECALL_HEALTH;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_RECALL_CHANCE;
    public static final ModConfigSpec.DoubleValue ARRANCAR_NPC_RECALL_REACH;

    /**
     * The numbers of one kind of Arrancar NPC, each in its own section of {@code [arrancar.npc]}: its body, the
     * band its maximum reiryoku is rolled in, the forms it may have risen from, its Cero, the pace of its Bala and
     * Sonído, and the experience its slayer is given.
     */
    public record ArrancarNpcKind(ModConfigSpec.DoubleValue health, ModConfigSpec.DoubleValue armor,
            ModConfigSpec.DoubleValue attackBonus, ModConfigSpec.DoubleValue speed,
            ModConfigSpec.DoubleValue knockbackResistance, ModConfigSpec.DoubleValue minMaxReiryoku,
            ModConfigSpec.DoubleValue maxMaxReiryoku, ModConfigSpec.DoubleValue gillianShare,
            ModConfigSpec.DoubleValue vastoLordeShare, ModConfigSpec.DoubleValue ceroDamage,
            ModConfigSpec.IntValue ceroChargeTicks, ModConfigSpec.IntValue ceroCooldownSeconds,
            ModConfigSpec.IntValue balaCooldownTicks, ModConfigSpec.IntValue sonidoCooldownTicks,
            ModConfigSpec.IntValue xp) {
    }

    public static final ArrancarNpcKind ARRANCAR_NPC_NUMERO;
    public static final ArrancarNpcKind ARRANCAR_NPC_PRIVARON;

    public static final ModConfigSpec.BooleanValue CAJA_ENABLED;
    public static final ModConfigSpec.IntValue CAJA_MAX_SECONDS;
    public static final ModConfigSpec.IntValue CAJA_MIN_SECONDS;
    public static final ModConfigSpec.IntValue CAJA_ESPADA_SECONDS;
    public static final ModConfigSpec.DoubleValue CAJA_FULL_SHARE;
    public static final ModConfigSpec.IntValue CAJA_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue CAJA_REISSUE_MINUTES;
    public static final ModConfigSpec.BooleanValue CAJA_PVP;
    public static final ModConfigSpec.BooleanValue CAJA_FROM_BEHIND;

    public static final ModConfigSpec.IntValue FRACCION_MAX;
    public static final ModConfigSpec.DoubleValue FRACCION_YIELD_HEALTH;
    public static final ModConfigSpec.IntValue FRACCION_YIELD_SECONDS;
    public static final ModConfigSpec.DoubleValue FRACCION_FOLLOW_LEASH;
    public static final ModConfigSpec.IntValue FRACCION_POST_RADIUS;
    public static final ModConfigSpec.IntValue FRACCION_HEAL_SECONDS;

    public static final ModConfigSpec.BooleanValue VISORED_ENABLED;
    public static final ModConfigSpec.IntValue VISORED_MIN_MAX_REIRYOKU;
    public static final ModConfigSpec.DoubleValue VISORED_WOUND_HEALTH_SHARE;
    public static final ModConfigSpec.IntValue VISORED_WOUND_SPACING_SECONDS;
    public static final ModConfigSpec.IntValue VISORED_WOUNDS_TO_ROOT;
    public static final ModConfigSpec.IntValue VISORED_SUBSTITUTE_WOUNDS_TO_ROOT;
    public static final ModConfigSpec.IntValue VISORED_STIR_MINUTES;

    public static final ModConfigSpec.IntValue INNER_HOLLOW_ARENA_RADIUS;
    public static final ModConfigSpec.IntValue INNER_HOLLOW_TIME_LIMIT_SECONDS;
    public static final ModConfigSpec.IntValue INNER_HOLLOW_RETRY_MINUTES;
    public static final ModConfigSpec.DoubleValue INNER_HOLLOW_HEALTH_BASE;
    public static final ModConfigSpec.DoubleValue INNER_HOLLOW_HEALTH_PER_ROOT_REIRYOKU;
    public static final ModConfigSpec.DoubleValue INNER_HOLLOW_BLOW_BASE;
    public static final ModConfigSpec.DoubleValue INNER_HOLLOW_BLOW_PER_ROOT_REIRYOKU;
    public static final ModConfigSpec.DoubleValue INNER_HOLLOW_RANGED_SHARE;
    public static final ModConfigSpec.DoubleValue INNER_HOLLOW_MEND_PER_SECOND;
    public static final ModConfigSpec.DoubleValue INNER_HOLLOW_LOSS_HEALTH;

    public static final ModConfigSpec.DoubleValue VISORED_MASK_COST_SHARE;
    public static final ModConfigSpec.DoubleValue VISORED_MASK_MIN_COST;
    public static final ModConfigSpec.DoubleValue VISORED_MASK_DRAIN_SHARE_PER_SECOND;
    public static final ModConfigSpec.IntValue VISORED_MASK_BASE_SECONDS;
    public static final ModConfigSpec.DoubleValue VISORED_MASK_SECONDS_PER_MINUTE_WORN;
    public static final ModConfigSpec.IntValue VISORED_MASK_MAX_SECONDS;
    public static final ModConfigSpec.IntValue VISORED_MASK_MIN_WAIT_SECONDS;
    public static final ModConfigSpec.IntValue VISORED_MASK_CRUMBLE_WAIT_SECONDS;
    public static final ModConfigSpec.DoubleValue VISORED_MASK_SPEED_BONUS;
    public static final ModConfigSpec.DoubleValue VISORED_MASK_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue VISORED_MASK_REIATSU_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue VISORED_MASK_SHATTER_HEALTH_SHARE;

    public static final ModConfigSpec.IntValue VISORED_CERO_AFTER_MINUTES_WORN;
    public static final ModConfigSpec.DoubleValue VISORED_CERO_DAMAGE_SHARE;
    public static final ModConfigSpec.DoubleValue VISORED_CERO_COST_SHARE;
    public static final ModConfigSpec.DoubleValue VISORED_CERO_RADIUS;
    public static final ModConfigSpec.DoubleValue VISORED_BLACK_GETSUGA_MULTIPLIER;

    public static final ModConfigSpec.DoubleValue VISORED_TAKEOVER_CHANCE;
    public static final ModConfigSpec.DoubleValue VISORED_TAKEOVER_CHANCE_AFTER_GETSUGA;
    public static final ModConfigSpec.IntValue VISORED_TAKEOVER_GETSUGA_WINDOW_SECONDS;
    public static final ModConfigSpec.DoubleValue VISORED_TAKEOVER_HEALTH_SHARE;
    public static final ModConfigSpec.IntValue VISORED_TAKEOVER_SPACING_SECONDS;
    public static final ModConfigSpec.IntValue VISORED_TAKEOVER_SECONDS;
    public static final ModConfigSpec.DoubleValue VISORED_TAKEOVER_DAMAGE_BONUS;
    public static final ModConfigSpec.DoubleValue VISORED_TAKEOVER_HEAL_PER_SECOND;
    public static final ModConfigSpec.IntValue VISORED_TAKEOVER_WEARINESS_SECONDS;
    public static final ModConfigSpec.DoubleValue VISORED_TAKEOVER_MASKED_HEALTH_SHARE;
    public static final ModConfigSpec.IntValue VISORED_TAKEOVER_MASKED_SECONDS;
    public static final ModConfigSpec.BooleanValue VISORED_FALL_INTO_HOLLOW;
    public static final ModConfigSpec.IntValue VISORED_LOSSES_TO_FALL;

    public static final ModConfigSpec.BooleanValue FULL_HOLLOW_ENABLED;
    public static final ModConfigSpec.IntValue FULL_HOLLOW_MASKS_WORN_MINUTES, FULL_HOLLOW_WILD_SECONDS,
            FULL_HOLLOW_STIR_MINUTES, FULL_HOLLOW_DUEL_SECONDS, FULL_HOLLOW_BASE_SECONDS, FULL_HOLLOW_MAX_SECONDS,
            FULL_HOLLOW_COOLDOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue FULL_HOLLOW_BRINK, FULL_HOLLOW_GROWTH, FULL_HOLLOW_DUEL_HEALTH,
            FULL_HOLLOW_DUEL_BLOW, FULL_HOLLOW_MIN_FRACTION, FULL_HOLLOW_COST_FRACTION,
            FULL_HOLLOW_SECONDS_PER_MINUTE_WORN, FULL_HOLLOW_DRAIN_MULTIPLIER, FULL_HOLLOW_HEALTH_BONUS,
            FULL_HOLLOW_SPEED_BONUS, FULL_HOLLOW_DAMAGE_MULTIPLIER, FULL_HOLLOW_REIATSU_MULTIPLIER,
            FULL_HOLLOW_REGENERATION, FULL_HOLLOW_SHATTER_HEALTH_SHARE, FULL_HOLLOW_KNOCKBACK_RESISTANCE,
            FULL_HOLLOW_CERO_DAMAGE, FULL_HOLLOW_CERO_GATHER, FULL_HOLLOW_BLACK_GETSUGA_MULTIPLIER, FULL_HOLLOW_SONIDO_DISTANCE,
            FULL_HOLLOW_SONIDO_REST, FULL_HOLLOW_ROAR_RADIUS, FULL_HOLLOW_ROAR_DAMAGE, FULL_HOLLOW_ROAR_PUSH,
            FULL_HOLLOW_ROAR_COST;
    public static final ModConfigSpec.IntValue FULL_HOLLOW_ROAR_SLOW_SECONDS, FULL_HOLLOW_ROAR_COOLDOWN_SECONDS;

    public static final ModConfigSpec.DoubleValue SENKAIMON_UNLOCK_SECONDS;
    public static final ModConfigSpec.IntValue SENKAIMON_OPEN_SECONDS;
    public static final ModConfigSpec.DoubleValue SENKAIMON_COST_SHARE;
    public static final ModConfigSpec.DoubleValue SENKAIMON_MIN_COST;
    public static final ModConfigSpec.IntValue SENKAIMON_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue BUTTERFLY_REISSUE_DAYS;
    public static final ModConfigSpec.DoubleValue GARGANTA_HOLD_SECONDS;
    public static final ModConfigSpec.IntValue GARGANTA_OPEN_SECONDS;
    public static final ModConfigSpec.DoubleValue GARGANTA_COST_SHARE;
    public static final ModConfigSpec.DoubleValue GARGANTA_MIN_COST;
    public static final ModConfigSpec.IntValue GARGANTA_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue DANGAI_KOTOTSU_DELAY_SECONDS;
    public static final ModConfigSpec.DoubleValue DANGAI_KOTOTSU_SPEED;
    public static final ModConfigSpec.DoubleValue DANGAI_KORYU_HOLD_SECONDS;
    public static final ModConfigSpec.IntValue DANGAI_OFF_COURSE_MIN;
    public static final ModConfigSpec.IntValue DANGAI_OFF_COURSE_MAX;
    public static final ModConfigSpec.IntValue DANGAI_EXIT_HEIGHT;

    public static final ModConfigSpec.DoubleValue KONSO_INNER_BIAS;
    public static final ModConfigSpec.IntValue KONSO_MAX_DISTRICT;
    public static final ModConfigSpec.BooleanValue HOME_WORLD_RESPAWN;
    public static final ModConfigSpec.BooleanValue DISTRICT_NAMES;
    public static final ModConfigSpec.IntValue HELL_BUTTERFLIES;
    public static final ModConfigSpec.DoubleValue HUECO_MUNDO_HUNGER_SHARE;
    public static final ModConfigSpec.BooleanValue HUECO_MUNDO_NATURAL_SPAWNS;
    public static final ModConfigSpec.IntValue HUECO_MUNDO_RESIDENTS;
    public static final ModConfigSpec.IntValue HUECO_MUNDO_RESIDENT_SECONDS;
    public static final ModConfigSpec.IntValue HELL_GATE_STAYS;
    public static final ModConfigSpec.IntValue HELL_TOLL;
    public static final ModConfigSpec.IntValue NEL_MINUTES;
    public static final ModConfigSpec.IntValue NEL_TAG_SECONDS;
    public static final ModConfigSpec.DoubleValue NEL_DROOL;
    public static final ModConfigSpec.DoubleValue NEL_BROTHERS_DAMAGE;
    public static final ModConfigSpec.IntValue NELLIEL_MINUTES;
    public static final ModConfigSpec.IntValue NELLIEL_SECONDS;
    public static final ModConfigSpec.DoubleValue NELLIEL_DAMAGE;
    public static final ModConfigSpec.DoubleValue BAWABAWA_SPEED;
    public static final ModConfigSpec.IntValue TOGABITO_NEAR;
    public static final ModConfigSpec.IntValue TOGABITO_SECONDS;
    public static final ModConfigSpec.DoubleValue TOGABITO_HEALTH;
    public static final ModConfigSpec.DoubleValue TOGABITO_DAMAGE;
    public static final ModConfigSpec.IntValue KUSHANADA_MINUTES;
    public static final ModConfigSpec.DoubleValue KUSHANADA_HEALTH;
    public static final ModConfigSpec.DoubleValue KUSHANADA_DAMAGE;
    public static final ModConfigSpec.DoubleValue SOLDAT_HEALTH;
    public static final ModConfigSpec.DoubleValue SOLDAT_DAMAGE;
    public static final ModConfigSpec.DoubleValue INVASION_DAYS;
    public static final ModConfigSpec.BooleanValue INVASION_STERNRITTER;
    public static final ModConfigSpec.BooleanValue MEDALLION;
    public static final ModConfigSpec.IntValue MEDALLION_DAYS;
    public static final ModConfigSpec.DoubleValue STERNRITTER_HEALTH;
    public static final ModConfigSpec.DoubleValue STERNRITTER_DAMAGE;
    public static final ModConfigSpec.DoubleValue DOJO_TRAINING, FEAST_SHARE, REFORGED, ROYAL_HEALTH, ROYAL_BLOW, VICTORY_SHARE, KINGS_SHARE;
    /** Xcution in Yukio's game. */
    public static final ModConfigSpec.DoubleValue XCUTION_HEALTH, XCUTION_BLOW, XCUTION_VICTORY_SHARE;
    public static final ModConfigSpec.IntValue XCUTION_VICTORY_MASTERY;
    public static final ModConfigSpec.DoubleValue VISORED_SPAR_HEALTH, VISORED_SPAR_BLOW, VISORED_SPAR_VICTORY_SHARE;
    public static final ModConfigSpec.DoubleValue LESSON_CERO, LESSON_SOONER, LESSON_HARDER, LESSON_CHEAPER, LESSON_FASTER, LESSON_TOUGHER, LESSON_LONGER;
    public static final ModConfigSpec.BooleanValue LESSON_BARRIER;
    /** The shares of Xcution's Fullbrings: what all of them go by, then each one's own numbers. */
    public static final ModConfigSpec.DoubleValue SHARE_POWER, SHARE_POWER_PER_ROOT, SHARE_MATCH, SHARE_DOLL_SECONDS, SHARE_INVADERS_SECONDS,
            SHARE_FRIEND_SECONDS;
    public static final AspectNumbers SHARE_TIME, SHARE_DOLLHOUSE, SHARE_BOOTS, SHARE_INVADERS, SHARE_JACKPOT, SHARE_BOOK, SHARE_CROSS;
    public static final ModConfigSpec.IntValue FEASTS, REFORGE_LEVELS;
    public static final ModConfigSpec.IntValue STERNRITTER_RETURN_DAYS;
    public static final ModConfigSpec.DoubleValue PATROL_MINUTES;
    public static final ModConfigSpec.IntValue GARRISON;
    public static final ModConfigSpec.IntValue GARRISON_SECONDS;
    public static final ModConfigSpec.IntValue WANDENREICH_LEAST_REIRYOKU;
    public static final ModConfigSpec.IntValue INVASION_LEAST_REIRYOKU;
    public static final ModConfigSpec.DoubleValue EMPERORS_SHARE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Written by the mod, which reads by it whether it has seen this file before. Leave it as it is.")
                .defineInRange(SettingsFile.VERSION, SettingsFile.NOW, SettingsFile.NOW, SettingsFile.NOW);
        builder.push("guide");
        GUIDE_CHAT = builder
                .comment("Whether chat tells each player, once each, how to open the guide's page and what its next step is"
                        + " whenever that changes. The page itself is always there, on the soul screen.")
                .define("chat", true);
        builder.pop();

        builder.push("friends");
        FRIENDS_MOST = builder
                .comment("How many players may be on one team of friends (/friends), whose powers do nothing to each other.")
                .defineInRange("most", 8, 2, 64);
        FRIENDS_SHARED_DEEDS = builder
                .comment("Whether all who had a part in bringing a spirit down have the growth, experience and advancement of it, and"
                        + " not only the one who struck last: whoever struck or bound it, and their friends who stood in its blows or"
                        + " healed them. The Espada and Yhwach credit all who struck them either way.")
                .define("shared_deeds", true);
        builder.pop();

        builder.push("squad");
        SQUADS = builder
                .comment("Whether players may make a squad (/squad): a name and a flag for themselves and their team of friends. Off,"
                        + " those there are stay, and nothing of them is seen or changed.")
                .define("enabled", true);
        builder.pop();

        builder.push("duel");
        DUELS = builder
                .comment("Whether two players may practise on each other (/duel), on a stage in a world of its own, where nobody dies and"
                        + " both have all they came with back afterwards. It is so whether or not players may fight elsewhere (pvp).")
                .define("enabled", true);
        DUEL_SECONDS = builder
                .comment("Seconds a duel lasts at most. Nobody has won one that goes on so long.")
                .defineInRange("seconds", 300, 10, 3_600);
        DUEL_BODY = builder
                .comment("How much health each of the two counts as having against the other's small blows, whatever its own is (20 for most, 80"
                        + " for a released Arrancar): a small blow takes the share of its bar that it would take of this. Higher makes duels longer.")
                .defineInRange("body", 60.0, 1.0, 10_000.0);
        DUEL_MOST = builder
                .comment("The share of a bar that no blow in a duel goes beyond, however strong: the stronger it is, the nearer it comes. All that strikes"
                        + " within half a second is one blow, such as a rain of arrows.")
                .defineInRange("most", 0.125, 0.01, 1.0);
        DUEL_LESSON_XP = builder
                .comment("Hakuda and Hohō xp, of each so much, that both learn from a duel fought to its end, once a day.")
                .defineInRange("lesson_xp", 60, 0, 10_000);
        builder.pop();

        builder.push("closet");
        OVER_ARMOUR = builder
                .comment("Whether the mod's clothes can be shown over armour at a closet, or armour hidden. The armour protects as ever. Off, all armour is"
                        + " seen as it is, also what was covered before: for a server where players fight and are to see what the other has on.")
                .define("over_armour", true);
        builder.pop();

        builder.push("arena");
        ARENA = builder
                .comment("Whether players may play the Hollow arena (/arena), alone or with their team: Hollows come in waves, each harder than"
                        + " the last, on a stage in a world of its own, where nobody dies and all have what they came with back afterwards.")
                .define("enabled", true);
        ARENA_REST_SECONDS = builder
                .comment("Seconds of rest between two waves.")
                .defineInRange("rest_seconds", 8, 1, 600);
        ARENA_WAVE_SECONDS = builder
                .comment("Seconds a wave may take before the game is over.")
                .defineInRange("wave_seconds", 600, 30, 7_200);
        ARENA_BODY = builder
                .comment("What the health of all that come there is multiplied by.")
                .defineInRange("foe_health", 1.0, 0.05, 100.0);
        ARENA_HARM = builder
                .comment("What the damage of all that come there is multiplied by.")
                .defineInRange("foe_damage", 1.0, 0.0, 100.0);
        ARENA_REIRYOKU_BACK = builder
                .comment("The share of its maximum reiryoku that each soul that stands there has back for each Hollow that falls; a great one gives four times as much.")
                .defineInRange("reiryoku_back", 0.05, 0.0, 1.0);
        ARENA_GROWTH = builder
                .comment("The share of the reiryoku that as many Hollows would have brought in the wild that a beaten wave brings; never less than one at this share.")
                .defineInRange("growth", 0.8, 0.0, 100.0);
        ARENA_GROWTH_MOST = builder
                .comment("The most a beaten wave brings, as a share of a soul's maximum reiryoku (but never less than 6 for a strong enough wave).")
                .defineInRange("growth_most", 0.03, 0.0, 10.0);
        ARENA_PAY = builder
                .comment("Emeralds for each wave beaten. A Hollow has none, as it has no use for any.")
                .defineInRange("emeralds", 0.5, 0.0, 64.0);
        builder.pop();

        builder.push("tournament");
        TOURNAMENT = builder
                .comment("Whether players may hold tournaments (/tournament), alone or with friends: eight fight one on one until one of them is the champion,"
                        + " nobody is hurt for real, and all have what they came with back afterwards.")
                .define("enabled", true);
        TOURNAMENT_SECONDS = builder
                .comment("How long a match lasts at most, in seconds. Then the one with more of its bar left wins it.")
                .defineInRange("match_seconds", 120, 10, 1_200);
        TOURNAMENT_BLOW = builder
                .comment("The share of a player's bar that a plain blow of one of the tournament's computer fighters takes, in a silver cup's first round;"
                        + " what they tell beforehand takes up to twice as much. Half of it is the most that armour turns away.")
                .defineInRange("fighter_damage", 0.05, 0.0, 1.0);
        TOURNAMENT_BODY = builder
                .comment("How many times longer than a player's the bar of a computer fighter lasts there.")
                .defineInRange("fighter_health", 1.5, 0.05, 100.0);
        TOURNAMENT_GROWTH = builder
                .comment("The share of its maximum reiryoku that a champion of the bronze cup grows by, once a day and for a cup it wins for the first time;"
                        + " twice that for silver, three times for gold.")
                .defineInRange("growth_share", 0.01, 0.0, 1.0);
        TOURNAMENT_PAY = builder
                .comment("Emeralds it has then, and twice and three times as many. A Hollow has none, as it has no use for any.")
                .defineInRange("emeralds", 6, 0, 64);
        builder.pop();

        builder.push("race");
        RACES = builder
                .comment("Whether players may race through rings (/race), alone or with friends, on tracks in a world of its own, where all step alike"
                        + " whatever kind of soul they are, nobody is hurt, and all have what they came with back afterwards.")
                .define("enabled", true);
        RACE_LESSON_XP = builder
                .comment("Hohō xp for each race run to its end: about what running for as long teaches.")
                .defineInRange("lesson_xp", 60, 0, 10_000);
        RACE_PAY = builder
                .comment("Emeralds for a bronze medal; a silver one is worth twice and a gold one three times as many. Each is paid once. A Hollow gets souls instead.")
                .defineInRange("emeralds", 2, 0, 64);
        builder.pop();

        builder.push("hide");
        HIDE = builder
                .comment("Whether players may play hide-and-seek (/hide), alone or with friends, on playgrounds in a world of its own, where nobody is hurt and all have what they came with back afterwards.")
                .define("enabled", true);
        HIDE_SEEK_SECONDS = builder
                .comment("How long the others are sought. Who is still hidden then has won.")
                .defineInRange("seek_seconds", 180, 30, 1200);
        HIDE_LESSON_XP = builder
                .comment("Reiatsu Control xp for each game played to its end: it is all about holding one's power in, and feeling that of others.")
                .defineInRange("lesson_xp", 60, 0, 10_000);
        HIDE_PAY = builder
                .comment("Emeralds for a first star; a second one is worth twice and a third one three times as many. Each is paid once. A Hollow gets souls instead.")
                .defineInRange("emeralds", 2, 0, 64);
        builder.pop();

        builder.push("treasure");
        HUNTS = builder
                .comment("Whether players may go on treasure hunts (/treasure), alone or with friends: notes with clues, and a chest to dig up. Nothing is built or buried for it.")
                .define("enabled", true);
        HUNT_PAY = builder
                .comment("Emeralds for a treasure dug up, beside what lies in the chest. A Hollow gets souls instead.")
                .defineInRange("emeralds", 3, 0, 64);
        HUNT_CLEVER_PAY = builder
                .comment("How many more for one found without any help.")
                .defineInRange("clever_emeralds", 2, 0, 64);
        HUNTS_A_DAY = builder
                .comment("How many treasures a player has emeralds and goods from in one day of the game. Those after hold a little treasure to collect, and no more. 0 for no limit.")
                .defineInRange("a_day", 3, 0, 1000);
        builder.pop();

        builder.push("story");
        STORY = builder
                .comment("Whether players may go on the story adventure (/story), alone or with friends. Nao sits by the swings of Karakura Town's playground for whoever has not been on it. Nothing is built for it.")
                .define("enabled", true);
        builder.pop();

        builder.push("reiryoku");
        STARTING_REIRYOKU = builder
                .comment("Maximum reiryoku a new player starts with.")
                .defineInRange("starting_reiryoku", 40.0, 0.0, 1_000_000.0);
        AWARENESS_THRESHOLD = builder
                .comment("Maximum reiryoku a living Human needs to be spiritually aware.")
                .defineInRange("awareness_threshold", 30.0, 0.0, 1_000_000.0);
        MAX_REIRYOKU = builder
                .comment("Hard cap on maximum reiryoku.")
                .defineInRange("max_reiryoku", 10_000.0, 1.0, 1_000_000.0);
        REGEN_FRACTION_PER_SECOND = builder
                .comment("Share of maximum reiryoku regained each second.")
                .defineInRange("regen_fraction_per_second", 0.02, 0.0, 1.0);
        REST_REGEN_MULTIPLIER = builder
                .comment("Regeneration multiplier while meditating (crouching still) or sleeping.")
                .defineInRange("rest_regen_multiplier", 2.0, 1.0, 100.0);
        RESPAWN_REIRYOKU_FRACTION = builder
                .comment("Share of maximum reiryoku a player has after respawning.")
                .defineInRange("respawn_reiryoku_fraction", 0.5, 0.0, 1.0);
        SHIMMER_FRACTION = builder
                .comment("Share of the awareness threshold at which an unaware Human starts to sense spirits: a faint shimmer and distant screams. 1 turns it off.")
                .defineInRange("shimmer_fraction", 0.67, 0.0, 1.0);
        builder.pop();

        builder.push("growth");
        MUNDANE_KILL_GROWTH_PER_MAX_HEALTH = builder
                .comment("Maximum reiryoku gained per point of max health of a hostile creature that is not a spirit.")
                .defineInRange("mundane_kill_growth_per_max_health", 0.0, 0.0, 100.0);
        SPIRIT_KILL_GROWTH_PER_REIATSU = builder
                .comment("Maximum reiryoku gained per point of a slain Hollow's reiatsu, down to a tenth against one far weaker than you.")
                .defineInRange("spirit_kill_growth_per_reiatsu", 0.025, 0.0, 100.0);
        PURIFICATION_GROWTH_MULTIPLIER = builder
                .comment("Extra growth for purifying a Hollow with a zanpakutō.")
                .defineInRange("purification_growth_multiplier", 1.5, 1.0, 100.0);
        PLAYER_KILL_GROWTH_COOLDOWN_MINUTES = builder
                .comment("Minutes before killing another Hollow or Arrancar player can grow your reiryoku again.")
                .defineInRange("player_kill_growth_cooldown_minutes", 10, 0, 1_440);
        CLOSE_CALL_GROWTH = builder
                .comment("Maximum reiryoku gained for surviving a hit that leaves you below 30% health.")
                .defineInRange("close_call_growth", 0.25, 0.0, 1_000.0);
        CLOSE_CALL_COOLDOWN_SECONDS = builder
                .comment("Seconds before another close call can grow your reiryoku.")
                .defineInRange("close_call_cooldown_seconds", 30, 0, 86_400);
        LEVEL_UP_GROWTH = builder
                .comment("Maximum reiryoku gained each time a stat levels up.")
                .defineInRange("level_up_growth", 1.0, 0.0, 1_000.0);
        builder.pop();

        builder.push("stats");
        MAX_STAT_LEVEL = builder
                .comment("Highest level a Zankensoki stat or Reiatsu Control can reach.")
                .defineInRange("max_level", 50, 1, 1_000);
        ZANJUTSU_DAMAGE_PER_LEVEL = builder
                .comment("Extra sword damage per Zanjutsu level, as a share of the hit (0.03 = +3%).")
                .defineInRange("zanjutsu_damage_per_level", 0.03, 0.0, 10.0);
        HAKUDA_DAMAGE_PER_LEVEL = builder
                .comment("Extra unarmed damage per Hakuda level, in half-hearts.")
                .defineInRange("hakuda_damage_per_level", 0.25, 0.0, 100.0);
        HOHO_SPEED_PER_LEVEL = builder
                .comment("Extra movement speed per Hohō level, as a share of base speed (0.01 = +1%).")
                .defineInRange("hoho_speed_per_level", 0.01, 0.0, 1.0);
        REIATSU_CONTROL_REGEN_PER_LEVEL = builder
                .comment("Extra reiryoku regeneration per Reiatsu Control level (0.02 = +2%).")
                .defineInRange("reiatsu_control_regen_per_level", 0.02, 0.0, 10.0);
        builder.pop();

        builder.push("death");
        DEATH_INTO_PLUS = builder
                .comment("Whether a spiritually aware Human who dies comes back as a Plus at the place they died.")
                .define("death_into_plus", true);
        ALWAYS_BECOME_PLUS = builder
                .comment("Whether every Human who dies becomes a Plus, aware or not.")
                .define("always_become_plus", false);
        PLUS_DEATH_CHAIN_COST_SECONDS = builder
                .comment("Seconds of Chain of Fate a Plus loses each time it dies.")
                .defineInRange("plus_death_chain_cost_seconds", 300, 0, 86_400);
        builder.pop();

        builder.push("chain_of_fate");
        CHAIN_OF_FATE_MINUTES = builder
                .comment("How long a new Plus's Chain of Fate lasts, in minutes of play.")
                .defineInRange("chain_of_fate_minutes", 60, 1, 10_080);
        LOW_HEALTH_EROSION_MULTIPLIER = builder
                .comment("How much faster the chain erodes while the Plus is below 30% health.")
                .defineInRange("low_health_erosion_multiplier", 2.0, 1.0, 100.0);
        NEAR_SHINIGAMI_EROSION_MULTIPLIER = builder
                .comment("Erosion speed while a Shinigami is within 16 blocks (0.5 = half speed).")
                .defineInRange("near_shinigami_erosion_multiplier", 0.5, 0.0, 1.0);
        ENCROACHMENT_FRACTION = builder
                .comment("Share of the chain left when Encroachment starts: the links eat each other, causing pain and brief blindness.")
                .defineInRange("encroachment_fraction", 0.25, 0.0, 1.0);
        HOLLOWFICATION = builder
                .comment("Whether a Plus whose chain runs out becomes a Hollow. If false the chain stops at its last link.")
                .define("hollowfication", true);
        HOLLOWFICATION_GROWTH = builder
                .comment("Maximum reiryoku gained on becoming a Hollow.")
                .defineInRange("hollowfication_growth", 50.0, 0.0, 100_000.0);
        HOLLOW_BITE_CHAIN_COST_SECONDS = builder
                .comment("Seconds of chain a Hollow's bite takes from a Plus, never below a minute.")
                .defineInRange("hollow_bite_chain_cost_seconds", 30, 0, 3_600);
        builder.pop();

        builder.push("reiatsu");
        REIATSU_DIFFERENCE_RATIO = builder
                .comment("How many times stronger a soul's reiatsu must be than its attacker's before hits are weakened.")
                .defineInRange("difference_ratio", 3.0, 1.0, 1_000.0);
        REIATSU_DIFFERENCE_MIN_DAMAGE = builder
                .comment("The smallest share of damage a much weaker attacker still deals.")
                .defineInRange("difference_min_damage", 0.1, 0.0, 1.0);
        PRESSURE_DRAIN_FRACTION_PER_SECOND = builder
                .comment("Share of maximum reiryoku the pressure aura drains each second.")
                .defineInRange("pressure_drain_fraction_per_second", 0.05, 0.0, 1.0);
        PRESSURE_MIN_RATIO = builder
                .comment("How many times stronger you must be for your pressure aura to affect someone.")
                .defineInRange("pressure_min_ratio", 2.0, 1.0, 1_000.0);
        PRESSURE_BASE_RADIUS = builder
                .comment("Pressure aura radius in blocks before reiatsu is added.")
                .defineInRange("pressure_base_radius", 6.0, 1.0, 64.0);
        PRESSURE_MAX_RADIUS = builder
                .comment("Largest pressure aura radius in blocks.")
                .defineInRange("pressure_max_radius", 24.0, 1.0, 128.0);
        builder.pop();

        builder.comment("What any soul that sees spirits feels with the Sense key. An Arrancar's is its Pesquisa:"
                + " see [arrancar.pesquisa].").push("sensing");
        SENSING_RANGE = builder
                .comment("Blocks a soul feels others from at Reiatsu Control 0.")
                .defineInRange("range", 24.0, 0.0, 256.0);
        SENSING_RANGE_PER_LEVEL = builder
                .comment("Blocks more for each Reiatsu Control level.")
                .defineInRange("range_per_reiatsu_control_level", 0.5, 0.0, 8.0);
        SENSING_MAX_RANGE = builder
                .comment("The furthest in blocks, before the two multipliers below.")
                .defineInRange("max_range", 64.0, 0.0, 256.0);
        SENSING_LOUD_MULTIPLIER = builder
                .comment("From how much further a soul is felt that has let its reiatsu loose, or has over twice the"
                        + " reiatsu of the one that feels for it. A Pesquisa's reach too.")
                .defineInRange("loud_multiplier", 2.0, 1.0, 4.0);
        SENSING_HELD_IN_MULTIPLIER = builder
                .comment("From what share of the range a player is felt that sneaks, holding its reiatsu in, however strong"
                        + " it is, unless it has let it loose. A Pesquisa does not mind it.")
                .defineInRange("held_in_multiplier", 0.5, 0.0, 1.0);
        SENSING_COST_FRACTION = builder
                .comment("Share of maximum reiryoku a press costs: 0.03 is 3 at 100.")
                .defineInRange("cost_fraction", 0.03, 0.0, 0.5);
        SENSING_MIN_COST = builder
                .comment("Least reiryoku a press costs.")
                .defineInRange("min_cost", 1.0, 0.0, 100.0);
        SENSING_COOLDOWN_SECONDS = builder
                .comment("Seconds between one press and the next.")
                .defineInRange("cooldown_seconds", 10, 0, 600);
        SENSING_MARK_SECONDS = builder
                .comment("Seconds the souls felt stay outlined, through walls, for the one that felt them.")
                .defineInRange("mark_seconds", 5, 1, 60);
        SENSING_TRAINING_XP = builder
                .comment("Reiatsu Control XP a press trains that feels anyone.")
                .defineInRange("training_xp", 2, 0, 100);
        SENSING_MIN_REIATSU = builder
                .comment("Reiatsu weaker than this is not felt. A Plus has 12.")
                .defineInRange("min_reiatsu", 10.0, 0.0, 10_000.0);
        builder.pop();

        builder.push("shinigami");
        AWAKENING_GROWTH = builder
                .comment("Maximum reiryoku gained on graduating from the Academy or receiving a Shinigami's power.")
                .defineInRange("awakening_growth", 25.0, 0.0, 10_000.0);
        builder.pop();

        builder.push("academy");
        GRADUATION_ZANJUTSU_LEVEL = builder
                .comment("Zanjutsu level a student needs to graduate.")
                .defineInRange("graduation_zanjutsu_level", 5, 0, 100);
        GRADUATION_HAKUDA_LEVEL = builder
                .comment("Hakuda level a student needs to graduate.")
                .defineInRange("graduation_hakuda_level", 5, 0, 100);
        GRADUATION_HOHO_LEVEL = builder
                .comment("Hohō level a student needs to graduate.")
                .defineInRange("graduation_hoho_level", 5, 0, 100);
        GRADUATION_KIDO_LEVEL = builder
                .comment("Kidō level a student needs to graduate. Kidō trains by casting spells (see [kido]) and"
                        + " from the instructor's daily lesson.")
                .defineInRange("graduation_kido_level", 5, 0, 100);
        ASAUCHI_REISSUE_MINUTES = builder
                .comment("Minutes before the Academy hands the same soul another Asauchi.")
                .defineInRange("asauchi_reissue_minutes", 10, 0, 1_440);
        KIDO_LESSON_XP = builder
                .comment("Kidō xp the Academy instructor's lesson gives a student, once a day (a new day comes each"
                        + " morning, or every 20 minutes of play). 0 gives the lesson without xp.")
                .defineInRange("kido_lesson_xp", 40, 0, 1_000);
        DUMMY_XP_PER_DAY = builder
                .comment("Zanjutsu and Hakuda xp, between the two, that a soul's blows on the Academy's training dummies"
                        + " can give it in a day (a new day comes each morning, or every 20 minutes of play). Each blow"
                        + " gives a quarter of [hollows] hit_stat_xp. 0 turns their training off.")
                .defineInRange("dummy_xp_per_day", 80, 0, 1_000);
        DUMMY_STUDENT_LESSONS = builder
                .comment("Whether a student's blows on a training dummy teach as much as blows on a Hollow, outside the"
                        + " day's cap, until the art stands at its exam's mark. False gives a student only what the cap"
                        + " lets anyone have. Nothing while dummy_xp_per_day is 0.")
                .define("dummy_student_lessons", true);
        FIELD_TRIAL = builder
                .comment("Whether a student must pass the field trial to graduate: a hunt of practice Hollows in the Human"
                        + " World, which the Academy instructor offers once it stands at every exam's mark. False offers"
                        + " no trial, and the exams alone graduate.")
                .define("field_trial", true);
        FIELD_TRIAL_BREAK_IN_CHANCE = builder
                .comment("Chance that a real Hollow tears into a field trial through a Garganta, one to three minutes in,"
                        + " where Garganta may open and no instructor stands within [garganta] academy_safe_radius: 0.25 is"
                        + " 25%. It counts as any Hollow does, not toward the five practice Hollows. 0 for never.")
                .defineInRange("field_trial_break_in_chance", 0.25, 0.0, 1.0);
        builder.pop();

        builder.push("gotei");
        GOTEI_ENABLED = builder
                .comment("Whether Shinigami may hold a place in the Gotei 13, in one of its thirteen divisions. False hides"
                        + " every member's rank, refuses /bleach gotei and sends home the officers who stand in the"
                        + " divisions' halls, and the Captain-Commander. Each member keeps the place it had, for when"
                        + " this is true again.")
                .define("enabled", true);
        CANON_POSTS = builder
                .comment("Whether canon's own captains and lieutenants keep their posts. True leaves players the four that"
                        + " stand empty in the war with the Arrancar: captain of the Third, the Fifth and the Ninth"
                        + " Division, and lieutenant of the Thirteenth. A player who holds any other becomes a Third Seat."
                        + " False leaves them every post but the First's captaincy.")
                .define("canon_posts", false);
        POST_HOURS = builder
                .comment("Hours of the server running a captain or a lieutenant may go without serving before the post is"
                        + " open to another player who is fit for it and asks. Until one does, it stays its holder's. 0"
                        + " opens none.")
                .defineInRange("post_hours", 168, 0, 8760);
        MOVE_DAYS = builder
                .comment("Days before a member who moved to another division may move again (a new day comes each morning, or"
                        + " every 20 minutes of play). 0 lets it move at any time.")
                .defineInRange("move_days", 10, 0, 1_000);
        ORDERS_A_DAY = builder
                .comment("How many orders a member of a division may take in a day with the Denreishinki (a new day comes"
                        + " each morning, or every 20 minutes of play). One given up counts. 0 gives none.")
                .defineInRange("orders_a_day", 3, 0, 24);
        ORDER_XP = builder
                .comment("Xp a member's finished order gives, in the art it trains (Hohō for souls sent on, else mostly"
                        + " Zanjutsu). 0 finishes it without xp.")
                .defineInRange("order_xp", 40, 0, 1_000);
        ORDER_TEAR_SECONDS = builder
                .comment("Seconds at least between two tears an order to bring down Hollows opens near its member, and"
                        + " between two Pluses an order for Konsō brings, looked at every 10 seconds. Only where and while"
                        + " [garganta], [menos] and [pluses] let them come at all, their chances and cooldown aside. 0: no"
                        + " order brings either, and none asks for a marked Hollow or a Menos.")
                .defineInRange("order_tear_seconds", 60, 0, 3_600);
        ORDER_PAY = builder
                .comment("Whether a finished order also pays its member emeralds, by its seat: 1 without a seat and from the"
                        + " Twentieth to the Eleventh, 2 from the Tenth to the Fourth, 3 in the Third, 4 a lieutenant and 5"
                        + " a captain.")
                .define("pay", true);
        BOUT_SECONDS = builder
                .comment("Seconds a soul has to beat a division's officer in a bout, before it ends with neither beaten.")
                .defineInRange("bout_seconds", 300, 30, 1_800);
        BOUT_HEALTH = builder
                .comment("A division's officer's health in a bout with a soul, as a share of what that soul's zanpakutō"
                        + " spirit has when it is drawn out ([bankai.spirit]). In a bout for the lieutenant's post his health"
                        + " and his blow are 1.2 times what these two make them.")
                .defineInRange("bout_health", 1.0, 0.1, 10.0);
        BOUT_BLOW = builder
                .comment("His blow in a bout, as a share of that spirit's.")
                .defineInRange("bout_blow", 1.0, 0.0, 10.0);
        COMMANDER_HEALTH = builder
                .comment("The Captain-Commander's health in the captain's test, times what bout_health makes an officer's.")
                .defineInRange("commander_health", 2.0, 0.1, 10.0);
        COMMANDER_BLOW = builder
                .comment("His blow in that test, times what bout_blow makes an officer's.")
                .defineInRange("commander_blow", 1.5, 0.0, 10.0);

        builder.push("spar");
        CAPTAIN_SPAR_HEALTH = builder
                .comment("The health of one who leads a division in a fight in their training hall, times what bout_health makes an",
                        "officer's. Each of them is a little stronger or weaker than that.")
                .defineInRange("health", 2.4, 0.1, 10.0);
        CAPTAIN_SPAR_BLOW = builder
                .comment("Its blow there, times what bout_blow makes an officer's.")
                .defineInRange("blow", 0.8, 0.0, 10.0);
        CAPTAIN_SPAR_VICTORY_SHARE = builder
                .comment("The share of its maximum reiryoku a soul grows by as it beats each of them for the first time.")
                .defineInRange("victory_share", 0.03, 0.0, 10.0);
        builder.pop();

        // What a soul has of each of them it has beaten (CaptainLesson).
        builder.push("lessons");
        CAPTAIN_LESSONS = Arrays.stream(CaptainLesson.values()).map(lesson -> builder
                .comment("Of who leads the " + (lesson.ordinal() + 1) + ". division (" + lesson.person().key() + "): " + lesson.comment + ".")
                .defineInRange(lesson.person().key(), lesson.usual, 0.0, lesson.most)).toList();
        builder.pop();
        builder.pop();

        builder.push("konso");
        KONSO_GROWTH = builder
                .comment("Maximum reiryoku a Shinigami gains for each Konsō they perform.")
                .defineInRange("growth", 3.0, 0.0, 1_000.0);
        KONSO_REWARDED_PER_DAY = builder
                .comment("How many Konsō a day grow a Shinigami's reiryoku.")
                .defineInRange("rewarded_per_day", 10, 0, 1_000);
        KONSO_SENDS_TO = builder
                .comment("Where a player sent on by Konsō from outside Soul Society goes: RUKONGAI, to a district of the"
                        + " Rukongai drawn by chance (see [soul_society]); ACADEMY, straight to the gates of the Academy"
                        + " in Seireitei; or NOWHERE, staying where it stands, free of its chain. Konsō in Soul Society"
                        + " moves no one.")
                .defineEnum("sends_to", KonsoTarget.RUKONGAI);
        KONSO_DUTY_SHINIGAMI = builder
                .comment("Whether a Shinigami on duty comes down in the Overworld to a Plus whose chain has begun to wear,"
                        + " to perform its Konsō, and to a soul that has passed on while duty_sends_home is on. It comes"
                        + " at any hour, whatever the mob spawning rule.")
                .define("duty_shinigami", true);
        KONSO_DUTY_SENDS_HOME = builder
                .comment("Whether the Shinigami on duty also sends home a soul that has passed on and lingers in the Human"
                        + " World: one with no bed or anchor of its own in the Overworld that stays near it for half a"
                        + " minute goes to its Rukongai home, or the Academy. Only while [soul_society] home_world_respawn"
                        + " is on and sends_to is not NOWHERE.")
                .define("duty_sends_home", true);
        KONSO_DUTY_AFTER_MINUTES = builder
                .comment("Minutes of play a Plus's chain wears before a Shinigami on duty first comes, never more than a"
                        + " quarter of the chain.")
                .defineInRange("duty_after_minutes", 5, 0, 1_440);
        KONSO_DUTY_REVISIT_MINUTES = builder
                .comment("Minutes before a Shinigami on duty comes again to a soul it came to, and before a Plus that"
                        + " none could reach, or one in another world but Soul Society, is told so again.")
                .defineInRange("duty_revisit_minutes", 10, 1, 1_440);
        builder.pop();

        builder.push("substitute");
        TRANSFER_FRACTION = builder
                .comment("Share of a Shinigami player's maximum reiryoku that flows out when they give their power to a Human.")
                .defineInRange("transfer_fraction", 0.5, 0.0, 1.0);
        GIVER_RECOVERY_MINUTES = builder
                .comment("Minutes before a Shinigami who gave their power away gets it back.")
                .defineInRange("giver_recovery_minutes", 20, 0, 1_440);
        LENT_REGEN_MULTIPLIER = builder
                .comment("Reiryoku regeneration multiplier for a Shinigami whose power has not come back yet.")
                .defineInRange("lent_regen_multiplier", 0.5, 0.0, 1.0);
        WOUNDED_ENCOUNTERS = builder
                .comment("Whether a wounded Shinigami sometimes appears at night near a spiritually aware Human.")
                .define("wounded_encounters", true);
        ENCOUNTER_MIN_REIRYOKU = builder
                .comment("Maximum reiryoku a Human needs before a wounded Shinigami can find them.")
                .defineInRange("encounter_min_reiryoku", 60.0, 0.0, 10_000.0);
        ENCOUNTER_CHANCE_PER_MINUTE = builder
                .comment("Chance each minute at night that a wounded Shinigami appears near such a Human.")
                .defineInRange("encounter_chance_per_minute", 0.1, 0.0, 1.0);
        ENCOUNTER_COOLDOWN_MINUTES = builder
                .comment("Minutes before the same Human can meet another wounded Shinigami.")
                .defineInRange("encounter_cooldown_minutes", 60, 0, 10_000);
        builder.pop();

        builder.push("shunpo");
        SHUNPO_MIN_HOHO_LEVEL = builder
                .comment("Hohō level needed to flash step.")
                .defineInRange("min_hoho_level", 5, 0, 100);
        SHUNPO_BASE_DISTANCE = builder
                .comment("Flash step distance in blocks before Hohō is added.")
                .defineInRange("base_distance", 6.0, 1.0, 64.0);
        SHUNPO_DISTANCE_PER_HOHO_LEVEL = builder
                .comment("Extra flash step distance in blocks per Hohō level.")
                .defineInRange("distance_per_hoho_level", 0.2, 0.0, 4.0);
        SHUNPO_MAX_DISTANCE = builder
                .comment("Longest flash step in blocks.")
                .defineInRange("max_distance", 16.0, 1.0, 64.0);
        SHUNPO_COST_FRACTION = builder
                .comment("Share of maximum reiryoku a flash step costs at the lowest Hohō level that can use it.")
                .defineInRange("cost_fraction", 0.05, 0.0, 1.0);
        SHUNPO_MASTER_COST_FRACTION = builder
                .comment("Share of maximum reiryoku a flash step costs at the mastery Hohō level.")
                .defineInRange("master_cost_fraction", 0.025, 0.0, 1.0);
        SHUNPO_COOLDOWN_TICKS = builder
                .comment("Ticks between flash steps at the lowest Hohō level that can use it.")
                .defineInRange("cooldown_ticks", 30, 5, 200);
        SHUNPO_MASTER_COOLDOWN_TICKS = builder
                .comment("Ticks between flash steps at the mastery Hohō level.")
                .defineInRange("master_cooldown_ticks", 10, 5, 200);
        SHUNPO_MASTERY_HOHO_LEVEL = builder
                .comment("Hohō level at which flash steps are cheapest and quickest.")
                .defineInRange("mastery_hoho_level", 50, 1, 100);
        SHUNPO_HOHO_XP = builder
                .comment("Hohō XP each flash step trains.")
                .defineInRange("hoho_xp", 2, 0, 100);
        builder.comment("Utsusemi, the flash step taken while sneaking that leaves an image behind.").push("utsusemi");
        UTSUSEMI_MIN_HOHO_LEVEL = builder
                .comment("Hohō level needed to leave an image.")
                .defineInRange("min_hoho_level", 15, 0, 100);
        UTSUSEMI_COST_MULTIPLIER = builder
                .comment("What such a step costs, as a multiple of a plain flash step.")
                .defineInRange("cost_multiplier", 2.0, 1.0, 20.0);
        UTSUSEMI_COOLDOWN_SECONDS = builder
                .comment("Seconds before the next image; a step taken sneaking in the meantime is a plain one.")
                .defineInRange("cooldown_seconds", 8, 0, 600);
        UTSUSEMI_IMAGE_SECONDS = builder
                .comment("Seconds an image stands, and fools those after its soul, unless it is struck first.")
                .defineInRange("image_seconds", 3, 1, 30);
        builder.pop();
        builder.comment("Senka, the flash step behind a foe with two thrusts of the zanpakutō at its end.").push("senka");
        SENKA_MIN_HOHO_LEVEL = builder
                .comment("Hohō level needed for it.")
                .defineInRange("min_hoho_level", 20, 0, 100);
        SENKA_MIN_ZANJUTSU_LEVEL = builder
                .comment("Zanjutsu level needed for it.")
                .defineInRange("min_zanjutsu_level", 15, 0, 100);
        SENKA_COST_FRACTION = builder
                .comment("Share of maximum reiryoku it costs.")
                .defineInRange("cost_fraction", 0.12, 0.0, 1.0);
        SENKA_COOLDOWN_SECONDS = builder
                .comment("Seconds before the next.")
                .defineInRange("cooldown_seconds", 15, 0, 600);
        SENKA_THRUST_SHARE = builder
                .comment("What each of its two thrusts does, as a share of a full blow of the blade in hand.")
                .defineInRange("thrust_share", 0.75, 0.0, 10.0);
        SENKA_SEALED_SECONDS = builder
                .comment("Seconds the power of one it pierced is mostly sealed: weaker blows, less reiatsu, no reiryoku back.",
                        "0 turns that off.")
                .defineInRange("sealed_seconds", 6, 0, 120);
        SENKA_REIATSU_LEFT = builder
                .comment("Share of its reiatsu such a one has left meanwhile.")
                .defineInRange("reiatsu_left", 0.75, 0.05, 1.0);
        SENKA_DRAWN_FRACTION = builder
                .comment("Share of its maximum reiryoku such a one loses at once, though never its last tenth.")
                .defineInRange("drawn_fraction", 0.2, 0.0, 1.0);
        SENKA_XP = builder
                .comment("Hohō XP, and as much Zanjutsu XP, one that does harm trains.")
                .defineInRange("xp", 4, 0, 100);
        builder.pop();
        builder.pop();

        builder.comment("Shunkō, Kidō driven into the limbs, for bare hands.").push("shunko");
        SHUNKO_MIN_HAKUDA_LEVEL = builder
                .comment("Hakuda level needed for it.")
                .defineInRange("min_hakuda_level", 25, 0, 100);
        SHUNKO_MIN_KIDO_LEVEL = builder
                .comment("Kidō level needed for it.")
                .defineInRange("min_kido_level", 15, 0, 100);
        SHUNKO_CALL_FRACTION = builder
                .comment("Share of maximum reiryoku it costs to call up.")
                .defineInRange("call_fraction", 0.06, 0.0, 1.0);
        SHUNKO_DRAIN_FRACTION_PER_SECOND = builder
                .comment("Share of maximum reiryoku it takes each second, before Hakuda lowers it.")
                .defineInRange("drain_fraction_per_second", 0.02, 0.0, 1.0);
        SHUNKO_HAKUDA_DRAIN_REDUCTION_PER_LEVEL = builder
                .comment("How much each Hakuda level lowers that (0.01 = 1% less). It never falls below half.")
                .defineInRange("hakuda_drain_reduction_per_level", 0.01, 0.0, 1.0);
        SHUNKO_BLOW_MULTIPLIER = builder
                .comment("How many times as hard a bare blow strikes meanwhile.")
                .defineInRange("blow_multiplier", 1.5, 1.0, 20.0);
        SHUNKO_SHOCK_SHARE = builder
                .comment("Share of such a blow's harm that goes on into those within 3 blocks behind what it struck. 0 turns that off.")
                .defineInRange("shock_share", 0.5, 0.0, 10.0);
        SHUNKO_THROW_BONUS = builder
                .comment("How much further such a blow throws, as levels of Knockback.")
                .defineInRange("throw_bonus", 1.0, 0.0, 5.0);
        SHUNKO_SPEED_BONUS = builder
                .comment("How much faster the soul is meanwhile (0.15 = 15%).")
                .defineInRange("speed_bonus", 0.15, 0.0, 5.0);
        SHUNKO_BURST_RADIUS = builder
                .comment("How near a creature must stand to be thrown back as it is called up, in blocks.")
                .defineInRange("burst_radius", 3.0, 0.0, 16.0);
        SHUNKO_REST_SECONDS = builder
                .comment("Seconds after it ends before it can be called up again.")
                .defineInRange("rest_seconds", 5, 0, 600);
        builder.pop();

        builder.push("reishi_footing");
        FOOTING_MIN_HOHO_LEVEL = builder
                .comment("Hohō level needed to stand on hardened reishi in mid-air.")
                .defineInRange("min_hoho_level", 3, 0, 100);
        FOOTING_DRAIN_FRACTION_PER_SECOND = builder
                .comment("Share of maximum reiryoku reishi footing drains each second, before Hohō lowers it.")
                .defineInRange("drain_fraction_per_second", 0.015, 0.0, 1.0);
        FOOTING_HOHO_DRAIN_REDUCTION_PER_LEVEL = builder
                .comment("How much each Hohō level lowers the footing drain (0.015 = 1.5% less). It never falls below a quarter.")
                .defineInRange("hoho_drain_reduction_per_level", 0.015, 0.0, 0.1);
        builder.pop();

        builder.push("shihakusho");
        SHIHAKUSHO_SET_REGEN_BONUS = builder
                .comment("Extra reiryoku regeneration from wearing the full Shihakushō, for Shinigami and Academy students,"
                        + " or the Academy's whole uniform, for students; never both (0.1 = +10%).")
                .defineInRange("set_regen_bonus", 0.1, 0.0, 10.0);
        builder.pop();

        builder.push("garganta");
        GARGANTA_ARRIVALS = builder
                .comment("Whether Hollows come through Garganta near spiritually aware souls.")
                .define("arrivals", true);
        ARRIVAL_CHANCE_PER_MINUTE = builder
                .comment("Chance a minute at 40 reiatsu; grows with the square root of reiatsu.")
                .defineInRange("chance_per_minute", 0.06, 0.0, 1.0);
        MAX_ARRIVAL_CHANCE_PER_MINUTE = builder
                .comment("Highest chance a minute, however strong the soul, before the multipliers below.")
                .defineInRange("max_chance_per_minute", 0.4, 0.0, 1.0);
        ARRIVAL_NIGHT_MULTIPLIER = builder
                .comment("How much likelier an arrival is at night.")
                .defineInRange("night_multiplier", 1.5, 0.0, 10.0);
        ARRIVAL_PLUS_MULTIPLIER = builder
                .comment("How much likelier an arrival is for a Plus.")
                .defineInRange("plus_multiplier", 1.5, 0.0, 10.0);
        ARRIVAL_RELEASED_MULTIPLIER = builder
                .comment("How much likelier an arrival is while reiatsu is released.")
                .defineInRange("released_multiplier", 2.0, 0.0, 10.0);
        ARRIVAL_COOLDOWN_SECONDS = builder
                .comment("Seconds that pass at least between an arrival near a soul and the next by chance.")
                .defineInRange("cooldown_seconds", 120, 0, 86_400);
        ARRIVAL_GRACE_SECONDS = builder
                .comment("Seconds without arrivals after joining, respawning or changing dimension.")
                .defineInRange("grace_seconds", 60, 0, 3_600);
        MAX_NEARBY_HOLLOWS = builder
                .comment("No arrivals while this many Hollows are within 64 blocks.")
                .defineInRange("max_nearby_hollows", 4, 1, 32);
        ACADEMY_SAFE_RADIUS = builder
                .comment("No tears this close to an Academy instructor, in blocks.")
                .defineInRange("academy_safe_radius", 32, 0, 256);
        builder.pop();

        builder.push("hollows");
        HOLLOW_HEALTH_MULTIPLIER = builder
                .comment("Multiplier on every Hollow's health.")
                .defineInRange("health_multiplier", 1.0, 0.1, 100.0);
        HOLLOW_DAMAGE_MULTIPLIER = builder
                .comment("Multiplier on every Hollow's attack damage.")
                .defineInRange("damage_multiplier", 1.0, 0.1, 100.0);
        MASK_DAMAGE_MULTIPLIER = builder
                .comment("Damage multiplier for a blow or arrow that strikes a Hollow's mask.")
                .defineInRange("mask_damage_multiplier", 2.0, 1.0, 10.0);
        HOLLOW_REGEN_PER_SECOND = builder
                .comment("Health a Hollow heals each second once nothing has hurt it for 5 seconds.")
                .defineInRange("regeneration_per_second", 0.5, 0.0, 100.0);
        MASK_REGEN_PAUSE_SECONDS = builder
                .comment("Seconds a Hollow cannot heal after a blow to its mask.")
                .defineInRange("mask_regeneration_pause_seconds", 10, 0, 600);
        MASK_FRAGMENT_CHANCE = builder
                .comment("Chance that a player's blow which freshly cracks a Hollow's mask knocks a fragment loose, once"
                        + " in each Hollow's life. Fishbone D, a Menos and a Vasto Lorde always give one.")
                .defineInRange("mask_fragment_chance", 0.25, 0.0, 1.0);
        HUNT_UNAWARE = builder
                .comment("Whether Hollows hunt players who cannot see them.")
                .define("hunt_unaware", false);
        HUNT_HOLLOW_PLAYERS = builder
                .comment("Whether Hollows hunt players who are Hollows or Arrancar themselves (a named Espada hunts any"
                        + " aware soul on his ground, whatever this says).")
                .define("hunt_hollow_players", false);
        HOLLOW_LEAVE_AFTER_MINUTES = builder
                .comment("Minutes a Hollow with no prey near an aware soul waits before it leaves through a tear. 0 means"
                        + " they never leave; in Hueco Mundo, their home, none ever does.")
                .defineInRange("leave_after_minutes", 2, 0, 1_440);
        HOLLOW_HIT_STAT_XP = builder
                .comment("Zanjutsu or Hakuda XP for a landed hit on a Hollow.")
                .defineInRange("hit_stat_xp", 2, 1, 100);
        MASK_HIT_STAT_XP_BONUS = builder
                .comment("Extra Zanjutsu or Hakuda XP when that hit strikes the mask.")
                .defineInRange("mask_hit_stat_xp_bonus", 1, 0, 100);
        PURIFICATION_ZANJUTSU_XP = builder
                .comment("Zanjutsu XP for purifying a Hollow.")
                .defineInRange("purification_zanjutsu_xp", 5, 0, 1_000);
        builder.pop();

        builder.push("hollow_player");
        SATIETY_START = builder
                .comment("Soul hunger a Hollow starts at, out of 100.")
                .defineInRange("satiety_start", 60.0, 0.0, 100.0);
        SATIETY_DRAIN_PER_MINUTE = builder
                .comment("Soul hunger a Hollow loses each minute, doing nothing; in Hueco Mundo, [hueco_mundo] hunger_share"
                        + " of it.")
                .defineInRange("drain_per_minute", 2.0, 0.0, 100.0);
        SATIETY_PER_EXHAUSTION = builder
                .comment("Soul hunger lost per point of vanilla exhaustion (sprinting, jumping, fighting); in Hueco Mundo,"
                        + " [hueco_mundo] hunger_share of it.")
                .defineInRange("satiety_per_exhaustion", 0.6, 0.0, 10.0);
        SATIETY_RESPAWN_FLOOR = builder
                .comment("A Hollow comes back from death with at least this much soul hunger.")
                .defineInRange("respawn_floor", 30.0, 0.0, 100.0);
        PEACEFUL_SATIETY_PER_SECOND = builder
                .comment("Soul hunger a Hollow regains each second on Peaceful.")
                .defineInRange("peaceful_refill_per_second", 1.0, 0.0, 100.0);
        RAVENOUS_BELOW = builder
                .comment("Below this soul hunger a Hollow is ravenous.")
                .defineInRange("ravenous_below", 30.0, 0.0, 100.0);
        RAVENOUS_REGEN_MULTIPLIER = builder
                .comment("Multiplier on a ravenous Hollow's regeneration.")
                .defineInRange("ravenous_regeneration_multiplier", 0.5, 0.0, 1.0);
        RAVENOUS_CLAW_MULTIPLIER = builder
                .comment("Multiplier on the claws of a ravenous or starving Hollow.")
                .defineInRange("ravenous_claw_multiplier", 1.2, 1.0, 5.0);
        HUNGRY_REIRYOKU_MULTIPLIER = builder
                .comment("Multiplier on reiryoku regeneration while ravenous or starving.")
                .defineInRange("hungry_reiryoku_multiplier", 0.5, 0.0, 1.0);
        STARVING_DAMAGE = builder
                .comment("Damage a starving Hollow takes each interval (with vanilla's floors by difficulty).")
                .defineInRange("starving_damage", 1.0, 0.0, 100.0);
        STARVING_INTERVAL_TICKS = builder
                .comment("Ticks between two starving hurts.")
                .defineInRange("starving_interval_ticks", 80, 1, 1_200);
        HOLLOW_REGEN_BASE = builder
                .comment("Health a Hollow player heals each second, at any reiryoku.")
                .defineInRange("regeneration_base", 1.0, 0.0, 100.0);
        HOLLOW_REGEN_PER_100 = builder
                .comment("Extra health a second for each 100 maximum reiryoku.")
                .defineInRange("regeneration_per_100_reiryoku", 0.25, 0.0, 100.0);
        HOLLOW_REGEN_MAX = builder
                .comment("Most health a Hollow player heals each second.")
                .defineInRange("regeneration_max", 4.0, 0.0, 100.0);
        REGEN_SATIETY_PER_HEALTH = builder
                .comment("Soul hunger each healed point of health costs.")
                .defineInRange("regeneration_satiety_per_health", 1.5, 0.0, 100.0);
        CLAW_DAMAGE_BASE = builder
                .comment("Bare-handed damage a Hollow's claws add.")
                .defineInRange("claw_damage_base", 3.0, 0.0, 100.0);
        CLAW_DAMAGE_PER_SQRT = builder
                .comment("Claw damage added per square root of maximum reiryoku.")
                .defineInRange("claw_damage_per_sqrt_reiryoku", 0.25, 0.0, 10.0);
        CLAW_DAMAGE_MAX = builder
                .comment("Most damage the claws add.")
                .defineInRange("claw_damage_max", 12.0, 0.0, 1_000.0);
        CLAW_ATTACKS_PER_SECOND = builder
                .comment("Bare-handed attack speed of a Hollow.")
                .defineInRange("claw_attacks_per_second", 2.0, 0.25, 20.0);
        HIDE_ARMOR_BASE = builder
                .comment("Armour a Hollow's hide gives.")
                .defineInRange("hide_armor_base", 4.0, 0.0, 30.0);
        HIDE_ARMOR_PER_SQRT = builder
                .comment("Hide armour added per square root of maximum reiryoku.")
                .defineInRange("hide_armor_per_sqrt_reiryoku", 0.4, 0.0, 10.0);
        HIDE_ARMOR_MAX = builder
                .comment("Most armour the hide gives.")
                .defineInRange("hide_armor_max", 16.0, 0.0, 30.0);
        HOLLOW_WEARS_ARMOR = builder
                .comment("Whether Hollow players can wear armour (elytra, carved pumpkins and skulls always can).")
                .define("wears_armor", false);
        HOLLOW_NIGHT_SIGHT = builder
                .comment("Whether Hollow players see in the dark (each can turn it off with Sneak + Devour).")
                .define("night_sight", true);
        HOLLOW_SAFE_FALL = builder
                .comment("Extra blocks a Hollow player can fall unharmed.")
                .defineInRange("safe_fall_extra", 3.0, 0.0, 64.0);
        VILLAGERS_TRADE_WITH_HOLLOWS = builder
                .comment("Whether villagers and wandering traders trade with Hollow and Arrancar players, and masked"
                        + " Visored.")
                .define("villagers_trade", false);
        DEVOUR_HOLD_TICKS = builder
                .comment("Ticks the Devour key must be held on a Hollow or a player.")
                .defineInRange("devour_hold_ticks", 40, 1, 600);
        DEVOUR_PLUS_HOLD_TICKS = builder
                .comment("Ticks the Devour key must be held on a Plus.")
                .defineInRange("devour_plus_hold_ticks", 20, 1, 600);
        DEVOUR_COOLDOWN_TICKS = builder
                .comment("Ticks after a hold ends before the next can start.")
                .defineInRange("devour_cooldown_ticks", 20, 0, 1_200);
        DEVOUR_HEALTH_FRACTION = builder
                .comment("A Hollow or player can be devoured at or below this share of its health.")
                .defineInRange("devour_health_fraction", 0.3, 0.0, 1.0);
        DEVOUR_CRACKED_HEALTH_FRACTION = builder
                .comment("The same share for a Hollow whose mask is cracked.")
                .defineInRange("devour_cracked_health_fraction", 0.5, 0.0, 1.0);
        DEVOUR_REIATSU_RATIO = builder
                .comment("Prey with more than this many times the devourer's reiatsu cannot be devoured.")
                .defineInRange("devour_reiatsu_ratio", 3.0, 0.0, 100.0);
        DEVOUR_PLAYERS = builder
                .comment("Whether Hollow players can devour other players (PvP and team rules still apply).")
                .define("devour_players", true);
        DEVOUR_HEAL_FRACTION = builder
                .comment("Share of maximum health a meal heals.")
                .defineInRange("devour_heal_fraction", 0.25, 0.0, 1.0);
        DEVOUR_REIRYOKU_FRACTION = builder
                .comment("Share of maximum reiryoku a meal refills.")
                .defineInRange("devour_reiryoku_fraction", 0.2, 0.0, 1.0);
        DEVOUR_GROWTH_MULTIPLIER = builder
                .comment("Reiryoku growth from a meal, as a multiple of slaying the same soul.")
                .defineInRange("devour_growth_multiplier", 2.0, 0.0, 100.0);
        PLUS_SATIETY = builder
                .comment("Soul hunger a devoured Plus restores.")
                .defineInRange("plus_satiety", 30.0, 0.0, 100.0);
        MEAL_SATIETY_BASE = builder
                .comment("Soul hunger any other meal restores, before its reiatsu.")
                .defineInRange("meal_satiety_base", 15.0, 0.0, 100.0);
        MEAL_SATIETY_PER_REIATSU = builder
                .comment("Soul hunger restored per point of the prey's reiatsu.")
                .defineInRange("meal_satiety_per_reiatsu", 0.4, 0.0, 10.0);
        MEAL_SATIETY_MAX = builder
                .comment("Most soul hunger one meal restores.")
                .defineInRange("meal_satiety_max", 60.0, 0.0, 100.0);
        REIATSU_PER_SOUL = builder
                .comment("Prey reiatsu per soul taken in (at least one).")
                .defineInRange("reiatsu_per_soul", 10.0, 1.0, 1_000.0);
        DEATH_SOUL_LOSS_FRACTION = builder
                .comment("Share of its souls a Hollow loses when it dies (taken by whoever devoured it).")
                .defineInRange("death_soul_loss_fraction", 0.25, 0.0, 1.0);
        GNAW_MULTIPLIER = builder
                .comment("How much faster a Plus's chain erodes while it gnaws at it. 1 turns gnawing off.")
                .defineInRange("gnaw_multiplier", 40.0, 1.0, 1_000.0);
        HOLLOW_ARRIVAL_MULTIPLIER = builder
                .comment("Multiplier on the Garganta chance for Hollow players, who have neither bait nor orders. 0 turns their",
                        "arrivals off.")
                .defineInRange("arrival_multiplier", 2.5, 0.0, 10.0);
        SMALL_HOLLOW_HASTE = builder
                .comment("How much faster still Hollows come for a Hollow player who is no Gillian yet, and has nothing else to grow on:",
                        "the chance is multiplied by this, and the rest between two arrivals divided by it.")
                .defineInRange("small_hollow_haste", 2.0, 1.0, 10.0);
        SMALL_HOLLOW_KEEPS_SOULS = builder
                .comment("Whether a Hollow that is no Gillian yet keeps all its souls when it dies, whatever death_soul_loss_fraction says.")
                .define("small_hollow_keeps_souls", true);
        RIVALS_HUNT_DRAWER = builder
                .comment("Whether Hollows that come for a Hollow player hunt it.")
                .define("rivals_hunt_drawer", true);
        SCENT_RANGE = builder
                .comment("Blocks a hungry Hollow can smell a soul from. 0 turns the scent off.")
                .defineInRange("scent_range", 48, 0, 256);
        SCENT_INTERVAL_SECONDS = builder
                .comment("Seconds between two scents.")
                .defineInRange("scent_interval_seconds", 15, 1, 600);
        SCENT_BELOW = builder
                .comment("A Hollow smells souls only below this soul hunger.")
                .defineInRange("scent_below", 50.0, 0.0, 100.0);
        PURIFICATION_FREES = builder
                .comment("Whether a Hollow player killed by a purifying blow comes back as a soul.")
                .define("purification_frees", true);
        INSTRUCTOR_PURIFIES = builder
                .comment("Whether the Academy's instructor, and Kisuke Urahara at his shop, offer to purify a Hollow player.")
                .define("instructor_purifies", true);
        HOLLOW_PLAYER_MASK_DAMAGE_MULTIPLIER = builder
                .comment("Damage multiplier for a blow that strikes a Hollow player's mask.")
                .defineInRange("mask_damage_multiplier", 1.5, 1.0, 10.0);
        builder.comment("The body parts a Hollow player grows from the Hollows it devours.").push("mutations");
        MUTATIONS = builder
                .comment("Whether they grow and work at all.")
                .define("enabled", true);
        MUTATION_MEALS = builder
                .comment("Hollows of one kind to devour before its part grows.")
                .defineInRange("meals", 5, 1, 1_000);
        WINGS_SINK = builder
                .comment("Blocks a tick a Hollow sinks as it glides on a Bat's wings.")
                .defineInRange("wings_sink", 0.12, 0.04, 1.0);
        CARAPACE_ARMOR = builder
                .comment("Armour a Scorpion's shell gives.")
                .defineInRange("carapace_armor", 4.0, 0.0, 30.0);
        CARAPACE_THORNS = builder
                .comment("Damage its spines do to whoever strikes it by hand.")
                .defineInRange("carapace_thorns", 2.0, 0.0, 100.0);
        FISTS_MULTIPLIER = builder
                .comment("Multiplier on the claws' damage with a Brute's fists.")
                .defineInRange("fists_multiplier", 1.15, 1.0, 10.0);
        FISTS_SLAM_SHARE = builder
                .comment("Share of a bare-handed blow that a landing on those fists does to everyone about.")
                .defineInRange("fists_slam_share", 0.75, 0.0, 10.0);
        HOUND_LEGS_SPEED = builder
                .comment("Speed a Hound's legs add, as a share.")
                .defineInRange("hound_legs_speed", 0.15, 0.0, 2.0);
        VENOM_TAIL_SECONDS = builder
                .comment("Seconds the claws poison for with a Serpent's tail.")
                .defineInRange("venom_tail_seconds", 4, 1, 600);
        TAIL_HEALTH = builder
                .comment("A Sand Lizard's tail is cast off to halve a blow that would leave this share of health or less.")
                .defineInRange("cast_tail_health", 0.3, 0.0, 1.0);
        TAIL_REGROW_SECONDS = builder
                .comment("Seconds until it has grown back.")
                .defineInRange("cast_tail_seconds", 180, 1, 86_400);
        builder.pop();
        builder.comment("The powers a Hollow player has eaten, on the advanced art key. None without the body parts, which are counted first.")
                .push("gifts");
        GIFT_MEALS = builder
                .comment("Hollows of one kind to devour before its power is the eater's. Three times as many make it half as strong again.")
                .defineInRange("meals", 10, 1, 1_000);
        GIFT_WEB = gift(builder, "web", "The Spider's web", 0.1, 16, 0.3, "What the web does to each it holds, in its bearer's full Ceros.");
        GIFT_SCREECH = gift(builder, "screech", "The Bat's screech", 0.1, 14, 0.7, "What the screech does, in its bearer's full Ceros.");
        GIFT_STING = gift(builder, "sting", "The Scorpion's sting", 0.12, 14, 1.6, "What the sting does before its poison, in its bearer's full Ceros.");
        GIFT_QUAKE = gift(builder, "quake", "The Brute's quake", 0.12, 16, 1.1, "What the breaking ground does, in its bearer's full Ceros.");
        GIFT_BREATH = gift(builder, "breath", "The Serpent's breath", 0.12, 16, 1.5, "What the whole of the breath does before its poison, in its bearer's full Ceros.");
        GIFT_HUNT = gift(builder, "hunt", "The Hound's hunt", 0.1, 30, 0.3, "How much harder its bearer's claws strike for ten seconds: 0.3 is 30%.");
        GIFT_PULSE = gift(builder, "pulse", "The Hexapodus's pulse", 0.1, 25, 0.2, "How much more all its bearer does hurts those it found for ten seconds: 0.2 is 20%.");
        GIFT_SKIN = gift(builder, "skin", "The Lizard's shed skin", 0.1, 25, 3.0, "Seconds its bearer is not seen.");
        builder.pop();
        builder.comment("The Hollows that players make up themselves.").push("own");
        OWN_HOLLOWS = builder.comment("Whether a soul may make one. Those made already stay as they are.")
                .define("enabled", true);
        OWN_HOLLOW_WAIT_MINUTES = builder.comment("Minutes until one may be given another power again. Its name and its looks may change at any time.")
                .defineInRange("wait_minutes", 10, 0, 100_000);
        OWN_HOLLOW_STRENGTH = builder.comment("What its move does is multiplied by this.")
                .defineInRange("strength", 1.0, 0.0, 100.0);
        builder.pop();
        builder.comment("The common Hollows that follow an Adjuchas or a Vasto Lorde player, on the Technique key.").push("pack");
        PACK_ADJUCHAS = builder
                .comment("How many may follow an Adjuchas. 0 for none.")
                .defineInRange("adjuchas", 2, 0, 16);
        PACK_VASTO_LORDE = builder
                .comment("How many may follow a Vasto Lorde. 0 for none.")
                .defineInRange("vasto_lorde", 4, 0, 16);
        PACK_KNEELS_AT = builder
                .comment("A Hollow with this share of its health or less kneels.")
                .defineInRange("kneels_at", 0.5, 0.0, 1.0);
        PACK_HEALTH = builder
                .comment("Health each of them has more, as a share of its leader's greatest health.")
                .defineInRange("health", 0.5, 0.0, 100.0);
        PACK_BITE = builder
                .comment("What each of its bites does more, as a multiple of its leader's full Cero.")
                .defineInRange("bite", 0.05, 0.0, 100.0);
        PACK_GREAT_SHARE = builder
                .comment("The share of a bite that a foe with more than 300 health feels, such as an Espada.")
                .defineInRange("great_share", 0.25, 0.0, 1.0);
        builder.pop();
        builder.comment("The crown of Hueco Mundo, for a Vasto Lorde player that keeps its mask, and its Cero Astado, on sneak and the Cero key.").push("crown");
        CROWN_HOLLOWS = builder
                .comment("How many Hollows it must devour since it became a Vasto Lorde. A Vasto Lorde counts as [bosses.vasto_lorde] devour_count of them.")
                .defineInRange("hollows", 40, 0, 10_000);
        CROWN_VASTO_LORDES = builder
                .comment("How many of them must be Vasto Lordes.")
                .defineInRange("vasto_lordes", 1, 0, 100);
        CROWN_BARAGGAN = builder
                .comment("Whether it must have beaten Baraggan, the old king.")
                .define("baraggan", true);
        CROWN_CLAWS = builder
                .comment("What the crown multiplies its claws by.")
                .defineInRange("claws", 1.25, 1.0, 10.0);
        CROWN_HEALTH = builder
                .comment("Health the crown adds.")
                .defineInRange("health", 20.0, 0.0, 1_000.0);
        CROWN_REGROWTH_SHARE = builder
                .comment("Share of its greatest health it grows back at once.")
                .defineInRange("regrowth_share", 0.75, 0.0, 1.0);
        CROWN_GIFTS = builder
                .comment("What the crown multiplies the powers it has eaten by.")
                .defineInRange("gifts", 1.35, 1.0, 10.0);
        CROWN_REST = builder
                .comment("What is left of the wait after an eaten power or a regrowth.")
                .defineInRange("rest", 0.7, 0.0, 1.0);
        CROWN_PACK = builder
                .comment("How many Hollows may follow it.")
                .defineInRange("pack", 6, 0, 16);
        ASTADO_DAMAGE = builder
                .comment("A Cero Astado's damage, in its own Ceros, up to [arrancar.gran_rey_cero] max_damage.")
                .defineInRange("astado_damage", 3.0, 0.0, 10.0);
        ASTADO_COST = builder
                .comment("Share of maximum reiryoku it costs.")
                .defineInRange("astado_cost", 0.4, 0.0, 1.0);
        ASTADO_GATHER_TICKS = builder
                .comment("Ticks it gathers before it fires.")
                .defineInRange("astado_gather_ticks", 40, 1, 200);
        ASTADO_REST_SECONDS = builder
                .comment("Seconds until the next.")
                .defineInRange("astado_rest_seconds", 60, 0, 3_600);
        builder.pop();
        builder.comment("The leap of an Adjuchas or a Vasto Lorde player, on the flash step key.").push("pounce");
        POUNCE_DISTANCE = builder
                .comment("Blocks an Adjuchas leaps.")
                .defineInRange("distance", 8.0, 0.0, 64.0);
        POUNCE_VASTO_DISTANCE = builder
                .comment("Blocks a Vasto Lorde leaps.")
                .defineInRange("vasto_lorde_distance", 10.0, 0.0, 64.0);
        POUNCE_DISTANCE_PER_ROOT = builder
                .comment("Blocks more for each square root of maximum reiryoku.")
                .defineInRange("distance_per_root", 0.1, 0.0, 10.0);
        POUNCE_MAX_DISTANCE = builder
                .comment("The furthest leap of either, in blocks.")
                .defineInRange("max_distance", 16.0, 1.0, 64.0);
        POUNCE_COST = builder
                .comment("Share of maximum reiryoku a leap costs.")
                .defineInRange("cost", 0.04, 0.0, 1.0);
        POUNCE_REST = builder
                .comment("Ticks from one leap of an Adjuchas to the next.")
                .defineInRange("rest_ticks", 30, 0, 1_200);
        POUNCE_VASTO_REST = builder
                .comment("Ticks from one leap of a Vasto Lorde to the next.")
                .defineInRange("vasto_lorde_rest_ticks", 20, 0, 1_200);
        POUNCE_SHARE = builder
                .comment("What an Adjuchas's leap does to each it strikes, as a share of a blow by its hand.")
                .defineInRange("share", 0.8, 0.0, 10.0);
        POUNCE_VASTO_SHARE = builder
                .comment("The same for a Vasto Lorde.")
                .defineInRange("vasto_lorde_share", 1.0, 0.0, 10.0);
        builder.pop();
        builder.comment("An Adjuchas or a Vasto Lorde player growing its flesh back at once, on the Seal key.").push("regrowth");
        REGROWTH_SHARE = builder
                .comment("Share of its greatest health an Adjuchas grows back, over two seconds.")
                .defineInRange("share", 0.4, 0.0, 1.0);
        REGROWTH_VASTO_SHARE = builder
                .comment("The same for a Vasto Lorde.")
                .defineInRange("vasto_lorde_share", 0.6, 0.0, 1.0);
        REGROWTH_COST = builder
                .comment("Share of maximum reiryoku it costs.")
                .defineInRange("cost", 0.15, 0.0, 1.0);
        REGROWTH_SATIETY = builder
                .comment("Soul hunger it costs, out of 100. With no more than this left, it does not work.")
                .defineInRange("soul_hunger", 15.0, 0.0, 100.0);
        REGROWTH_REST_SECONDS = builder
                .comment("Seconds until it works again.")
                .defineInRange("rest_seconds", 45, 0, 3_600);
        REGROWTH_DEADLY_REST = builder
                .comment("How many times longer that is after a Vasto Lorde lived through a deadly blow by it.")
                .defineInRange("deadly_rest", 3.0, 1.0, 100.0);
        builder.pop();
        builder.pop();

        builder.push("first_hollow");
        FIRST_HOLLOW = builder
                .comment("Whether a soul's first Hollow is Fishbone D, who comes for it alone before any other Hollow does.")
                .define("enabled", true);
        FIRST_HOLLOW_DELAY_MINUTES = builder
                .comment("Minutes of play while aware before Fishbone D comes, on the first night after that.")
                .defineInRange("delay_minutes", 10, 0, 1_440);
        FIRST_HOLLOW_RETRY_MINUTES = builder
                .comment("Minutes before Fishbone D comes back after it retreats.")
                .defineInRange("retry_minutes", 10, 1, 1_440);
        FIRST_HOLLOW_WOUNDED_SHINIGAMI = builder
                .comment("Whether a wounded Shinigami stumbles in just ahead of Fishbone D for a Human who could take her power. Also needs substitute.wounded_encounters.")
                .define("wounded_shinigami", true);
        builder.pop();

        builder.push("pluses");
        AMBIENT_PLUSES = builder
                .comment("Whether Pluses sometimes wander near spiritually aware souls.")
                .define("ambient", true);
        PLUS_CHANCE_PER_MINUTE = builder
                .comment("Chance each minute that a Plus appears near such a soul.")
                .defineInRange("chance_per_minute", 0.1, 0.0, 1.0);
        PLUS_VILLAGE_MULTIPLIER = builder
                .comment("How much likelier a Plus is in a village.")
                .defineInRange("village_multiplier", 3.0, 0.0, 100.0);
        MAX_NEARBY_PLUSES = builder
                .comment("No more Pluses appear while this many are within 48 blocks.")
                .defineInRange("max_nearby", 3, 0, 32);
        PLUS_CHAIN_MINUTES = builder
                .comment("How long a Plus spirit's Chain of Fate lasts, in minutes of play.")
                .defineInRange("chain_minutes", 20, 1, 10_080);
        VILLAGER_PLUSES = builder
                .comment("Whether villagers who die leave a Plus.")
                .define("villager_pluses", true);
        VILLAGER_PLUS_CAP = builder
                .comment("A villager who dies leaves no Plus while this many Pluses are within 16 blocks.")
                .defineInRange("villager_cap", 8, 0, 64);
        builder.pop();

        builder.push("denreishinki");
        DENREISHINKI_RANGE = builder
                .comment("How far, in blocks, a Denreishinki hears tears open and Pluses turn Hollow, and finds the nearest Hollow.")
                .defineInRange("range", 96, 16, 512);
        builder.pop();

        builder.push("zanpakuto");
        BOND_MULTIPLIER = builder
                .comment("Multiplier on all Asauchi bond, from every source below. The bond is full at 1000.")
                .defineInRange("bond_multiplier", 1.0, 0.0, 100.0);
        BOND_PER_MINUTE_CARRIED = builder
                .comment("Bond gained for each minute a soul carries a nameless Asauchi.")
                .defineInRange("bond_per_minute_carried", 2, 0, 1_000);
        BOND_PER_MEDITATION = builder
                .comment("Bond gained each time meditating trains Reiatsu Control, while a nameless Asauchi is carried.")
                .defineInRange("bond_per_meditation", 1, 0, 1_000);
        BOND_PER_JINZEN = builder
                .comment("Bond gained for sitting in Jinzen with a nameless Asauchi.")
                .defineInRange("bond_per_jinzen", 25, 0, 1_000);
        JINZEN_BOND_COOLDOWN_SECONDS = builder
                .comment("Seconds before another Jinzen can grow the bond.")
                .defineInRange("jinzen_bond_cooldown_seconds", 300, 0, 86_400);
        BOND_PER_PURIFIED_REIATSU = builder
                .comment("Bond gained per point of a Hollow's reiatsu for purifying it with a nameless Asauchi.")
                .defineInRange("bond_per_purified_reiatsu", 0.5, 0.0, 100.0);
        BOND_PURIFICATION_CAP = builder
                .comment("Most bond a single purification can give.")
                .defineInRange("bond_purification_cap", 50, 0, 1_000);
        BOND_PER_CLOSE_CALL = builder
                .comment("Bond gained for surviving a close call that grows reiryoku, while a nameless Asauchi is carried.")
                .defineInRange("bond_per_close_call", 15, 0, 1_000);
        SUBSTITUTE_CLOSE_CALL_MULTIPLIER = builder
                .comment("Multiplier on the close-call bond for a Substitute Shinigami, whose power grows in a fight.")
                .defineInRange("substitute_close_call_multiplier", 2.0, 0.0, 10.0);
        BOND_PER_SLEEP = builder
                .comment("Bond gained for a full night's sleep with a nameless Asauchi.")
                .defineInRange("bond_per_sleep", 30, 0, 1_000);
        SLEEP_BOND_COOLDOWN_MINUTES = builder
                .comment("Minutes before another night's sleep can grow the bond.")
                .defineInRange("sleep_bond_cooldown_minutes", 20, 0, 1_440);
        SUBSTITUTE_CONSTANT_LEAN = builder
                .comment("Extra leaning towards a constant-release spirit, such as Zangetsu, for a Substitute Shinigami.")
                .defineInRange("substitute_constant_lean", 60, 0, 10_000);
        NAME_MIN_REIRYOKU = builder
                .comment("Maximum reiryoku a soul needs before its spirit will set its test and tell it its name.")
                .defineInRange("name_min_reiryoku", 100.0, 0.0, 100_000.0);
        NAME_GROWTH = builder
                .comment("Maximum reiryoku gained on learning the zanpakutō's name.")
                .defineInRange("name_growth", 10.0, 0.0, 1_000.0);
        JINZEN_RETRY_SECONDS = builder
                .comment("Seconds before a soul that failed its spirit's test can face it again.")
                .defineInRange("jinzen_retry_seconds", 180, 0, 86_400);
        KEEP_ON_DEATH = builder
                .comment("Whether a soul keeps its own named zanpakutō when it dies, instead of dropping it.")
                .define("keep_on_death", true);
        builder.pop();

        builder.push("shikai");
        SHIKAI_DRAIN_MULTIPLIER = builder
                .comment("Multiplier on the reiryoku every Shikai drains while it lasts. Constant releases never drain.")
                .defineInRange("drain_multiplier", 1.0, 0.0, 10.0);
        DRAIN_REDUCTION_PER_REIATSU_CONTROL_LEVEL = builder
                .comment("How much each Reiatsu Control level lowers the Shikai drain (0.02 = 2% less).")
                .defineInRange("drain_reduction_per_reiatsu_control_level", 0.02, 0.0, 1.0);
        MIN_DRAIN_FRACTION = builder
                .comment("The smallest share of its drain a Shikai keeps, however high Reiatsu Control goes.")
                .defineInRange("min_drain_fraction", 0.4, 0.0, 1.0);
        CONSTANT_RELEASE_ARRIVAL_MULTIPLIER = builder
                .comment("How much likelier a Hollow arrival is for a soul whose constant-release zanpakutō has been released, as it never seals.")
                .defineInRange("constant_release_arrival_multiplier", 1.25, 0.0, 10.0);
        LASH_RETRACT_TICKS = builder
                .comment("Ticks Zabimaru's reach stays short after a lash, while its segments draw back together.")
                .defineInRange("lash_retract_ticks", 20, 0, 200);
        builder.pop();

        builder.push("bankai");
        BANKAI_RELEASE_COST_RATIO = builder
                .comment("A Bankai release's cost as a multiple of its Shikai release's, for a spirit whose file gives"
                        + " none. It never costs more than all of a soul's reiryoku.")
                .defineInRange("release_cost_ratio", 2.4, 0.0, 10.0);
        BANKAI_DRAIN_MULTIPLIER = builder
                .comment("Bankai's drain as a multiple of its Shikai's, for a spirit whose file gives none.")
                .defineInRange("drain_multiplier", 2.5, 0.0, 10.0);
        BANKAI_MIN_DRAIN = builder
                .comment("The least share of maximum reiryoku a Bankai drains each second, before Reiatsu Control"
                        + " lowers it, for a spirit whose file gives none: a constant release's Shikai drains nothing.")
                .defineInRange("min_drain", 0.01, 0.0, 1.0);
        BANKAI_DAMAGE_MULTIPLIER = builder
                .comment("Bankai's attack damage as a multiple of its Shikai's, for a spirit whose file gives no form.")
                .defineInRange("damage_multiplier", 1.5, 1.0, 10.0);
        BANKAI_BLACK_GETSUGA_MULTIPLIER = builder
                .comment("A Getsuga Tenshō loosed in Bankai is the black one, this many times as strong, after its cap."
                        + " From behind a Visored's mask as well, this and the mask's multiply.")
                .defineInRange("black_getsuga_multiplier", 1.5, 1.0, 10.0);
        builder.push("speed");
        BANKAI_SPEED_MOVEMENT_BONUS = builder
                .comment("Movement speed a Bankai whose art is speed, as Tensa Zangetsu's is, adds while it is held, as a"
                        + " share of the wielder's base speed. It adds to Hohō's and a Visored's mask's.")
                .defineInRange("movement_bonus", 0.3, 0.0, 4.0);
        BANKAI_SPEED_ATTACK_SPEED_BONUS = builder
                .comment("Attack speed it adds while it is held, as a share of the attack speed the blade in hand gives.")
                .defineInRange("attack_speed_bonus", 0.5, 0.0, 4.0);
        BANKAI_SPEED_SHUNPO_DISTANCE_MULTIPLIER = builder
                .comment("How much further a flash step goes while it is held, after the longest Hohō gives.")
                .defineInRange("shunpo_distance_multiplier", 1.5, 1.0, 4.0);
        BANKAI_SPEED_SHUNPO_COST_MULTIPLIER = builder
                .comment("How much of its reiryoku cost a flash step keeps while it is held. A flash step never costs less"
                        + " than 1.")
                .defineInRange("shunpo_cost_multiplier", 0.5, 0.0, 1.0);
        builder.pop();
        builder.push("serpent");
        BANKAI_SERPENT_REACH_BONUS = builder
                .comment("Blocks a Bankai whose art is the serpent, as Hihiō Zabimaru's is, adds to its wielder's reach"
                        + " while it is held, on top of its Shikai's, except while the serpent draws back after a lash.")
                .defineInRange("reach_bonus", 9.0, 0.0, 48.0);
        BANKAI_SERPENT_SWEEP_SHARE = builder
                .comment("The share of its Bankai's blade damage the serpent's passage deals to all it passes on its way"
                        + " to a far blow, as a Cero strikes. What the blow struck takes the larger of the two. 0 turns the"
                        + " passage off.")
                .defineInRange("sweep_share", 0.5, 0.0, 4.0);
        BANKAI_SERPENT_BLAST_MULTIPLIER = builder
                .comment("Hikotsu Taihō, the serpent's blast, is gathered and paid for as a Getsuga Tenshō is, and is this"
                        + " many times a named Getsuga Tenshō's damage, after its cap. Behind a Visored's mask, the mask's"
                        + " too. It is never below 0.1, so a blast never strikes for nothing.")
                .defineInRange("blast_multiplier", 1.5, 0.1, 10.0);
        BANKAI_SERPENT_BLAST_RANGE = builder
                .comment("How far Hikotsu Taihō reaches, in blocks, from the serpent's jaws.")
                .defineInRange("blast_range", 32.0, 4.0, 128.0);
        builder.pop();
        builder.push("spirit");
        BANKAI_SPIRIT_HEALTH_BASE = builder
                .comment("A zanpakutō spirit's health, drawn out, before it is scaled to its wielder (2 is a heart): half"
                        + " again the inner Hollow's, as Bankai is half again Shikai's blow.")
                .defineInRange("health_base", 45.0, 1.0, 1024.0);
        BANKAI_SPIRIT_HEALTH_PER_ROOT = builder
                .comment("Health it gains per square root of its wielder's maximum reiryoku: 90 more at 900, and never"
                        + " more than 1,024 in all.")
                .defineInRange("health_per_root", 3.0, 0.0, 64.0);
        BANKAI_SPIRIT_BLOW_BASE = builder
                .comment("Its blow before it is scaled to its wielder.")
                .defineInRange("blow_base", 2.0, 0.0, 100.0);
        BANKAI_SPIRIT_BLOW_PER_ROOT = builder
                .comment("Blow it gains per square root of its wielder's maximum reiryoku: 3 more at 900. The whole is"
                        + " then multiplied by its wielder's Zanjutsu, as a blade's is, and is never more than 30.")
                .defineInRange("blow_per_root", 0.1, 0.0, 10.0);
        BANKAI_SPIRIT_FLOOR_SHARE = builder
                .comment("The share of its full health that no blow takes a spirit below but /kill: beaten there, it goes"
                        + " home, or in a Bankai trial yields.")
                .defineInRange("floor_share", 0.1, 0.01, 0.5);
        builder.pop();
        builder.push("trial");
        BANKAI_TRIAL_BOUT_SECONDS = builder
                .comment("Seconds a soul has in its Bankai trial to beat its zanpakutō's spirit down, before the spirit goes"
                        + " back into its inner world with nothing won or lost but the try.")
                .defineInRange("bout_seconds", 300, 30, 1_800);
        BANKAI_TRIAL_LOSS_HEALTH = builder
                .comment("A soul's health at which its zanpakutō's spirit's last blow stops, in its Bankai trial or out of"
                        + " one, and the spirit goes home: 2 is one heart. No spirit ever kills its wielder.")
                .defineInRange("loss_health", 2.0, 1.0, 20.0);
        BANKAI_TRIAL_RING_RADIUS = builder
                .comment("Blocks from a Bankai trial's centre (where its soul began or, for a bout by a Tenshintai, the"
                        + " doll) to its ring, which keeps the soul and its spirit in and everyone else out. No trial"
                        + " begins, and no inner Hollow comes out, where its ring would meet another trial's or an inner"
                        + " Hollow fight's.")
                .defineInRange("ring_radius", 12, 6, 24);
        BANKAI_TRIAL_SPIRIT_TESTS = builder
                .comment("Whether a zanpakutō spirit tests its soul in a Bankai trial in its own way, as its file's"
                        + " bankai test says, rather than in a plain bout.")
                .define("spirit_tests", true);
        BANKAI_TRIAL_HALVES_SECONDS = builder
                .comment("Seconds within which a spirit tested by its two halves (Zabimaru) must have both beaten down to"
                        + " their floor in its Bankai trial; a half down alone for longer rises again.")
                .defineInRange("halves_seconds", 5, 1, 30);
        BANKAI_TRIAL_RISE_SHARE = builder
                .comment("The share of its full health with which a half beaten down alone rises again, unless it has"
                        + " more by then.")
                .defineInRange("rise_share", 0.5, 0.2, 1.0);
        BANKAI_TRIAL_BLADES = builder
                .comment("How many blades rise from open ground in the ring of a Bankai trial whose spirit tests its soul"
                        + " with blades (Zangetsu); one of them is true. No such trial begins where fewer than half of"
                        + " them find ground.")
                .defineInRange("blades", 40, 2, 64);
        builder.pop();
        builder.push("tenshintai");
        BANKAI_TENSHINTAI_WINDOW_DAYS = builder
                .comment("Game days a Tenshintai stands from its setting down, holding its soul's zanpakutō spirit out to be"
                        + " fought by it; then it crumbles.")
                .defineInRange("window_days", 3, 1, 30);
        BANKAI_TENSHINTAI_PRICE = builder
                .comment("Emeralds Kisuke Urahara asks for a Tenshintai.")
                .defineInRange("price", 32, 1, 64);
        builder.pop();
        builder.push("road");
        BANKAI_ROAD_HOURS = builder
                .comment("Hours of play (72,000 ticks each) a soul must spend with its own Shikai released, in all, before"
                        + " its spirit steps out of the blade as it sits in Jinzen, for a Bankai trial, once a game day:"
                        + " the slow road to Bankai. 0 asks none.")
                .defineInRange("slow_road_hours", 10, 0, 1_000);
        BANKAI_ROAD_MIN_MAX_REIRYOKU = builder
                .comment("Maximum reiryoku a soul needs before its spirit steps out of the blade for it by the slow road.")
                .defineInRange("min_max_reiryoku", 1_000.0, 0.0, 10_000.0);
        builder.pop();
        builder.push("mastery");
        BANKAI_MASTERY_FIRST_MINUTES = builder
                .comment("Minutes a soul must have fought in its Bankai, in all, for the first stage of its mastery. Only time"
                        + " within 10 seconds of a blow given or taken counts.")
                .defineInRange("first_stage_minutes", 5, 0, 10_000);
        BANKAI_MASTERY_SECOND_MINUTES = builder.comment("The same for the second stage, never fewer than for the first.")
                .defineInRange("second_stage_minutes", 15, 0, 10_000);
        BANKAI_MASTERY_THIRD_MINUTES = builder.comment("The same for the third and last, never fewer than for the second.")
                .defineInRange("third_stage_minutes", 40, 0, 10_000);
        BANKAI_MASTERY_EASE = builder
                .comment("How much less a Bankai costs to call and drains with each stage (0.15 = 15% less, 45% at the last)."
                        + " It always keeps a tenth.")
                .defineInRange("ease_per_stage", 0.15, 0.0, 0.3);
        BANKAI_HIGA_ZEKKO_SHARE = artShare(builder, "higa_zekko", "Higa Zekkō, Hihiō Zabimaru's first art,", 1.5);
        BANKAI_GOKEI_SHARE = artShare(builder, "gokei", "Gōkei, Senbonzakura Kageyoshi's first art,", 2.0);
        BANKAI_KUROI_GETSUGA_SHARE = artShare(builder, "kuroi_getsuga",
                "each full blow with the black Getsuga held on the blade, Tensa Zangetsu's first art,", 0.25);
        BANKAI_MUGETSU_SHARE = artShare(builder, "mugetsu", "Mugetsu, Tensa Zangetsu's last art,", 8.0);
        BANKAI_MUGETSU_POWERLESS_MINUTES = builder
                .comment("Minutes a soul is without its Shinigami power once it has loosed Mugetsu; 0 for no such price.")
                .defineInRange("mugetsu_powerless_minutes", 10, 0, 1_440);
        BANKAI_ZAGA_TEPPO_SHARE = artShare(builder, "zaga_teppo", "Zaga Teppō, Hihiō Zabimaru's last art,", 5.0);
        BANKAI_SENKEI_SHARE = artShare(builder, "senkei", "each sword of Senkei, Senbonzakura Kageyoshi's last art,", 0.3);
        BANKAI_HAKUTEIKEN_SHARE = artShare(builder, "hakuteiken", "Shūkei: Hakuteiken, the thrust that ends Senkei,", 3.5);
        BANKAI_HYOTEN_HYAKKASO_SHARE = artShare(builder, "hyoten_hyakkaso",
                "Hyōten Hyakkasō, Daiguren Hyōrinmaru's last art, all its flowers open,", 5.0);
        BANKAI_ZETTAI_REIDO_SHARE = artShare(builder, "zettai_reido",
                "each of the four waves of Zettai Reido, Hakka no Togame's last art,", 0.75);
        BANKAI_BUTO_RENJIN_SHARE = artShare(builder, "buto_renjin",
                "each of the five thrusts of Butō: Renjin, Kamishini no Yari's first art,", 0.4);
        BANKAI_KOROSE_SHARE = artShare(builder, "korose", "Korose, Kamishini no Yari's last art,", 5.0);
        BANKAI_TOTSUGEKI_SHARE = artShare(builder, "totsugeki", "Totsugeki, Konjiki Ashisogi Jizō's first art,", 1.6);
        BANKAI_MAKAI_FUKUIN_SHOTAI_SHARE = artShare(builder, "makai_fukuin_shotai",
                "each stab while Makai Fukuin Shōtai, Konjiki Ashisogi Jizō's last art, lasts,", 0.6);
        BANKAI_DAISOJIN_SHARE = artShare(builder, "kaka_jumanokushi_daisojin",
                "each of the six dead of Kaka Jūmanokushi Daisōjin, Zanka no Tachi's first art,", 0.35);
        BANKAI_TENCHI_KAIJIN_SHARE = artShare(builder, "tenchi_kaijin", "Tenchi Kaijin, Zanka no Tachi's last art,", 6.0);
        BANKAI_KUSARI_ARASHI_SHARE = artShare(builder, "kusari_arashi", "Kusari Arashi, Fushi no Kōjō's first art,", 1.5);
        BANKAI_KUSARI_ARASHI_HOLD_SECONDS = builder
                .comment("Seconds Kusari Arashi holds a body no stronger than its wielder; a stronger one less, or not at all.")
                .defineInRange("kusari_arashi_hold_seconds", 3.0, 0.0, 15.0);
        BANKAI_KOSHUKEI_SHARE = artShare(builder, "koshukei", "Kōshukei, Fushi no Kōjō's last art,", 6.0);
        BANKAI_DANGYO_NO_FUCHI_SHARE = artShare(builder, "dangyo_no_fuchi",
                "Dangyo no Fuchi, Karamatsu Shinjū's first art, each of the four times it drowns,", 0.5);
        BANKAI_ITOKIRIBASAMI_SHARE = artShare(builder, "itokiribasami_chizome_no_nodobue",
                "Itokiribasami Chizome no Nodobue, Karamatsu Shinjū's last art, before what each act adds,", 2.0);
        BANKAI_TSUKI_TSUKI_NO_MAI_SHARE = artShare(builder, "tsuki_tsuki_no_mai",
                "Tsuki Tsuki no Mai, Ryūmon Hōzukimaru's first art, each of its five times round,", 0.35);
        BANKAI_RYUMON_KAIKA_SHARE = artShare(builder, "ryumon_kaika", "Ryūmon Kaika, Ryūmon Hōzukimaru's last art,", 7.0);
        BANKAI_NIGIRI_TSUBUSHI_SHARE = artShare(builder, "nigiri_tsubushi",
                "Nigiri Tsubushi, Kokujō Tengen Myō'ō's first art, as the giant beats the ground with whom it holds,", 1.5);
        BANKAI_DANGAI_JOE_FACTOR = builder
                .comment("How many times as hard that giant strikes with its armour off, in Dangai Jōe, its last art,")
                .defineInRange("dangai_joe_factor", 1.5, 1.0, 10.0);
        BANKAI_DANGAI_JOE_SECONDS = builder.comment("and for how many seconds.").defineInRange("dangai_joe_seconds", 15, 1, 120);
        BANKAI_MUMYO_SHARE = artShare(builder, "mumyo", "each of the three cuts of Mumyō, Enma Kōrogi's first art,", 0.5);
        BANKAI_TSUI_NO_NE_SHARE = artShare(builder, "tsui_no_ne", "Tsui no Ne, its last art,", 2.5);
        BANKAI_TOMOGUI_SHARE = artShare(builder, "tomogui",
                "each creature's blow of Tomogui, Sakashima Yokoshima Happō Fusagari's first art, beside its own strength,", 0.8);
        BANKAI_RAKKA_SHARE = artShare(builder, "rakka", "Rakka, its last art,", 2.5);
        BANKAI_PROMETHEUS_SHARE = artShare(builder, "prometheus", "Prometheus, Kinshara Butōdan's first art,", 1.6);
        BANKAI_EIN_HELDENLEBEN_SHARE = artShare(builder, "ein_heldenleben", "Ein Heldenleben, its last art,", 2.5);
        BANKAI_SANDBAG_BEAT_SHARE = artShare(builder, "sandbag_beat",
                "each of the twelve blows of Sandbag Beat, Tekken Tachikaze's first art,", 0.14);
        BANKAI_DANCHI_SHARE = artShare(builder, "danchi", "Danchi, its last art,", 2.5);
        BANKAI_DAIRIN_SHARE = artShare(builder, "dairin", "Dairin, the first art of every sword of a player's own making,", 1.5);
        BANKAI_TENCHU_SHARE = artShare(builder, "tenchu", "Tenchū, its last art,", 3.0);
        BANKAI_SENNEN_HYORO_SHARE = artShare(builder, "sennen_hyoro", "Sennen Hyōrō, Daiguren Hyōrinmaru's first art,", 1.25);
        BANKAI_SENNEN_HYORO_HOLD_SECONDS = builder
                .comment("Seconds Sennen Hyōrō and Hyōten Hyakkasō hold a body no stronger than their wielder; a stronger one less, or not at all.")
                .defineInRange("sennen_hyoro_hold_seconds", 4.0, 0.0, 15.0);
        builder.pop();
        builder.pop();

        builder.push("getsuga_tensho");
        GETSUGA_BASE_DAMAGE = builder
                .comment("Getsuga Tenshō damage before reiryoku is added.")
                .defineInRange("base_damage", 8.0, 0.0, 1_000.0);
        GETSUGA_DAMAGE_PER_ROOT_REIRYOKU = builder
                .comment("Extra damage per square root of maximum reiryoku.")
                .defineInRange("damage_per_root_reiryoku", 0.8, 0.0, 100.0);
        GETSUGA_MAX_DAMAGE = builder
                .comment("Highest damage, however strong the soul, before the charge scales it (from 60% ungathered to 120% fully gathered).")
                .defineInRange("max_damage", 60.0, 0.0, 10_000.0);
        GETSUGA_UNNAMED_MULTIPLIER = builder
                .comment("Damage multiplier until Zangetsu names the technique.")
                .defineInRange("unnamed_multiplier", 0.75, 0.0, 1.0);
        GETSUGA_NAMED_AFTER = builder
                .comment("How many Getsuga Tenshō a soul looses before Zangetsu names the technique.")
                .defineInRange("named_after", 10, 0, 10_000);
        GETSUGA_MIN_COST = builder
                .comment("The least reiryoku one costs.")
                .defineInRange("min_cost", 3.0, 0.0, 10_000.0);
        GETSUGA_TAP_COST_FRACTION = builder
                .comment("Share of maximum reiryoku one costs when loosed without gathering.")
                .defineInRange("tap_cost_fraction", 0.06, 0.0, 1.0);
        GETSUGA_FULL_COST_FRACTION = builder
                .comment("Share of maximum reiryoku one costs when fully gathered.")
                .defineInRange("full_cost_fraction", 0.16, 0.0, 1.0);
        GETSUGA_FULL_CHARGE_TICKS = builder
                .comment("Ticks the Technique key must be held to gather a full charge.")
                .defineInRange("full_charge_ticks", 30, 1, 200);
        GETSUGA_COOLDOWN_TICKS = builder
                .comment("Ticks before another can be gathered.")
                .defineInRange("cooldown_ticks", 20, 0, 1_200);
        GETSUGA_GATHER_FADE_TICKS = builder
                .comment("Ticks gathered reiatsu holds before it fades unused.")
                .defineInRange("gather_fade_ticks", 200, 20, 2_400);
        GETSUGA_RANGE = builder
                .comment("How far a Getsuga Tenshō flies, in blocks.")
                .defineInRange("range", 40.0, 4.0, 128.0);
        GETSUGA_BREAKS_BLOCKS = builder
                .comment("Whether it cuts through soft blocks on its way. Mob griefing, spawn protection and building rights still apply.")
                .define("breaks_blocks", true);
        GETSUGA_MAX_HARDNESS = builder
                .comment("The hardest block it cuts through (dirt is 0.5, stone 1.5). Blocks with a block entity, such as chests and signs, and blocks the Wither cannot break are never cut.")
                .defineInRange("max_hardness", 0.8, 0.0, 50.0);
        GETSUGA_BLOCK_BUDGET = builder
                .comment("Most blocks one can cut through.")
                .defineInRange("block_budget", 24, 0, 256);
        builder.pop();

        builder.push("zanpakuto_arts");
        ZANPAKUTO_ARTS_SCATTERED_SECONDS = builder
                .comment("Seconds until petals or ash blown apart, or undone by Sekkiseki, can go out again.")
                .defineInRange("scattered_seconds", 3, 0, 60);
        builder.comment("Senbonzakura's petals, held out with the Technique key.").push("senbonzakura");
        SENBONZAKURA_HARM_SHARE = builder.comment("Share of a Getsuga Tenshō's damage before its charge each cut does.")
                .defineInRange("harm_share", 0.2, 0.0, 10.0);
        SENBONZAKURA_COST_PER_SECOND = builder.comment("Share of maximum reiryoku each second they are held out costs.")
                .defineInRange("cost_per_second", 0.04, 0.0, 1.0);
        SENBONZAKURA_SPEED = builder.comment("Blocks they fly in a tick, out or following the wielder's look.")
                .defineInRange("speed", 0.3, 0.1, 1.0);
        SENBONZAKURA_BANKAI_SPEED = builder.comment("The same of each of the two clouds of Senbonzakura Kageyoshi.")
                .defineInRange("bankai_speed", 0.8, 0.1, 2.0);
        SENBONZAKURA_DRAG = builder.comment("Share of speed, not of bankai_speed, they keep for half a second after a cut.")
                .defineInRange("drag", 0.4, 0.0, 1.0);
        SENBONZAKURA_WALL_SHARE = builder.comment("Share of a blow that their wall lets by: in front, in Bankai all round.")
                .defineInRange("wall_share", 0.4, 0.0, 1.0);
        builder.pop();
        builder.comment("Hyōrinmaru's cold.").push("hyorinmaru");
        HYORINMARU_COAT_SECONDS = builder
                .comment("Seconds without a new one after which a coat of rime falls off, and each under it in turn.")
                .defineInRange("coat_seconds", 5, 1, 60);
        HYORINMARU_HOLD_SECONDS = builder
                .comment("Seconds the third coat holds a body fast, less on one stronger than the wielder. 0 for no hold.")
                .defineInRange("hold_seconds", 1.5, 0.0, 10.0);
        HYORINMARU_DRAGON_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that a dragon gathered in full does.")
                .defineInRange("dragon_share", 1.1, 0.0, 10.0);
        HYORINMARU_DRAGON_WAIT_TICKS = builder.comment("Ticks from one dragon to the next gather.")
                .defineInRange("dragon_wait_ticks", 40, 0, 1_200);
        HYORINMARU_HEAT_SHARE = builder.comment("Share of its harm ice or water keeps in the Nether, where no rime holds.")
                .defineInRange("heat_share", 0.75, 0.0, 1.0);
        HYORINMARU_CHAIN_WAIT_SECONDS = builder.comment("Seconds from one throw of his chain to the next.")
                .defineInRange("chain_wait_seconds", 8, 0, 600);
        builder.pop();
        builder.comment("Sode no Shirayuki's dances.").push("sode_no_shirayuki");
        SODE_NO_SHIRAYUKI_FIRST_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that the first dance's ring does.")
                .defineInRange("first_share", 0.7, 0.0, 10.0);
        SODE_NO_SHIRAYUKI_SECOND_SHARE = builder.comment("The same of the second dance's wave.")
                .defineInRange("second_share", 0.6, 0.0, 10.0);
        SODE_NO_SHIRAYUKI_THIRD_SHARE = builder.comment("The same of the third dance's thrust.")
                .defineInRange("third_share", 0.9, 0.0, 10.0);
        SODE_NO_SHIRAYUKI_WHITE_OUT_SHARE = builder.comment("The same of the white-out her Bankai begins with.")
                .defineInRange("white_out_share", 1.2, 0.0, 10.0);
        SODE_NO_SHIRAYUKI_RING_TICKS = builder.comment("Ticks its line takes to run round, in which one can step out of it.")
                .defineInRange("ring_ticks", 24, 2, 200);
        SODE_NO_SHIRAYUKI_RING_RADIUS = builder.comment("How far from its middle it lies, in blocks.")
                .defineInRange("ring_radius", 2.5, 0.5, 8.0);
        SODE_NO_SHIRAYUKI_BEAT_TICKS = builder
                .comment("Ticks from the landing of the first or the second dance to the last at which the next follows it.")
                .defineInRange("beat_ticks", 60, 10, 1_200);
        SODE_NO_SHIRAYUKI_WAIT_TICKS = builder.comment("Ticks from the landing of the third dance to the next first.")
                .defineInRange("wait_ticks", 100, 0, 1_200);
        SODE_NO_SHIRAYUKI_WHITE_OUT_TICKS = builder.comment("Ticks from her Bankai's call to it, in which one can step out.")
                .defineInRange("white_out_ticks", 40, 2, 200);
        SODE_NO_SHIRAYUKI_THAW_TICKS = builder.comment("Ticks its wielder goes at half pace after it, with no dance.")
                .defineInRange("thaw_ticks", 160, 0, 1_200);
        builder.pop();
        builder.comment("Suzumebachi's crests.").push("suzumebachi");
        SUZUMEBACHI_SECOND_STING_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that Nigeki Kessatsu does on top of the blow.")
                .defineInRange("second_sting_share", 0.9, 0.0, 10.0);
        SUZUMEBACHI_OPENS_TICKS = builder.comment("Ticks from a sting to the soonest that can follow it on the same side.")
                .defineInRange("opens_ticks", 20, 1, 1_200);
        SUZUMEBACHI_LASTS_SECONDS = builder.comment("Seconds a crest stays on a body from the last sting in it.")
                .defineInRange("lasts_seconds", 10, 1, 600);
        SUZUMEBACHI_SIDE_REST_SECONDS = builder.comment("Seconds a side bears no new crest after Nigeki Kessatsu there.")
                .defineInRange("side_rest_seconds", 8, 0, 600);
        builder.pop();
        builder.comment("Nejibana's water, and its trident.").push("nejibana");
        NEJIBANA_WAVE_SHARE = builder.comment("Share of a Getsuga Tenshō's damage before its charge that the wave does.")
                .defineInRange("wave_share", 0.5, 0.0, 10.0);
        NEJIBANA_THRUST_SHARE = builder.comment("The same of the thrust.").defineInRange("thrust_share", 0.9, 0.0, 10.0);
        NEJIBANA_NEAR_SHARE = builder.comment("Share of a plain blow it does within two blocks of its wielder.")
                .defineInRange("near_share", 0.6, 0.0, 1.0);
        NEJIBANA_WAIT_TICKS = builder.comment("Ticks from a wave or a thrust to the next gather.")
                .defineInRange("wait_ticks", 60, 0, 1_200);
        builder.pop();
        builder.comment("Haineko's ash, held out with the Technique key and let go to cut.").push("haineko");
        HAINEKO_CUT_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that the cut does for each dusting on a body.")
                .defineInRange("cut_share", 0.3, 0.0, 10.0);
        HAINEKO_MOST = builder.comment("The most dustings a body bears.").defineInRange("most", 3, 1, 20);
        HAINEKO_LASTS_SECONDS = builder.comment("Seconds from the last dusting on a body until they all fall off it.")
                .defineInRange("lasts_seconds", 8, 1, 60);
        HAINEKO_SPEED = builder.comment("Blocks the ash drifts in a tick, out or following the wielder's look.")
                .defineInRange("speed", 0.2, 0.1, 1.0);
        HAINEKO_COST_PER_SECOND = builder.comment("Share of maximum reiryoku each second it is held out costs.")
                .defineInRange("cost_per_second", 0.03, 0.0, 1.0);
        HAINEKO_WAIT_TICKS = builder.comment("Ticks from a cut until the ash can go out again.")
                .defineInRange("wait_ticks", 60, 0, 1_200);
        builder.pop();
        builder.comment("Wabisuke's weights, and the hook that lifts them.").push("wabisuke");
        WABISUKE_MOST = builder.comment("The most weights a body bears.").defineInRange("most", 4, 1, 10);
        WABISUKE_LASTS_SECONDS = builder.comment("Seconds from the last touch until they all go at once.")
                .defineInRange("lasts_seconds", 8, 1, 60);
        WABISUKE_HOOK_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that the hook does for each weight on a body.")
                .defineInRange("hook_share", 0.3, 0.0, 10.0);
        WABISUKE_WAIT_TICKS = builder.comment("Ticks from the hook's landing until it can be raised again.")
                .defineInRange("wait_ticks", 80, 0, 1_200);
        builder.pop();
        builder.comment("Shinsō's blade, run out with the Technique key and swung while it is held.").push("shinso");
        SHINSO_THRUST_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that it does to whom it runs through.")
                .defineInRange("thrust_share", 0.7, 0.0, 10.0);
        SHINSO_SWING_SHARE = builder.comment("The same to each it meets once it is out, as it swings.")
                .defineInRange("swing_share", 0.4, 0.0, 10.0);
        SHINSO_REACH = builder.comment("Blocks it runs out.").defineInRange("reach", 24.0, 4.0, 64.0);
        SHINSO_BANKAI_REACH = builder.comment("The same in his Bankai, Kamishini no Yari.")
                .defineInRange("bankai_reach", 48.0, 4.0, 64.0);
        SHINSO_WAIT_TICKS = builder.comment("Ticks from its drawing back until it can run out again.")
                .defineInRange("wait_ticks", 50, 0, 1_200);
        builder.pop();
        builder.comment("Tobiume's balls of fire, thrown with the Technique key, and the net it weaves with it while sneaking.")
                .push("tobiume");
        TOBIUME_BALL_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that a ball does to whom it meets.")
                .defineInRange("ball_share", 0.5, 0.0, 10.0);
        TOBIUME_NET_SHARE = builder.comment("The same of the net, to each in it as fire touches it.")
                .defineInRange("net_share", 1.3, 0.0, 10.0);
        TOBIUME_WAIT_TICKS = builder.comment("Ticks from one ball to the next.").defineInRange("wait_ticks", 25, 0, 1_200);
        TOBIUME_NET_WAIT_SECONDS = builder.comment("Seconds from one net to the next.")
                .defineInRange("net_wait_seconds", 8, 0, 600);
        TOBIUME_NET_LASTS_SECONDS = builder.comment("Seconds a net waits for fire before it comes undone.")
                .defineInRange("net_lasts_seconds", 20, 1, 600);
        builder.pop();
        builder.comment("Ashisogi Jizō's cuts, which numb the arms or the legs, and the poison breathed with the Technique key.")
                .push("ashisogi_jizo");
        ASHISOGI_JIZO_NUMB_SECONDS = builder
                .comment("Seconds a cut takes the use of the arms or the legs for, less on a body of more reiatsu.")
                .defineInRange("numb_seconds", 5.0, 0.0, 60.0);
        ASHISOGI_JIZO_HOLD_SECONDS = builder.comment("Seconds a cut holds a body whose arms and legs are numb already, the same.")
                .defineInRange("hold_seconds", 2.0, 0.0, 10.0);
        ASHISOGI_JIZO_BREATH_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that the poison does each half second.")
                .defineInRange("breath_share", 0.14, 0.0, 10.0);
        ASHISOGI_JIZO_KONJIKI_SHARE = builder.comment("The same for each stab of Konjiki Ashisogi Jizō, his Bankai.")
                .defineInRange("konjiki_share", 0.3, 0.0, 10.0);
        ASHISOGI_JIZO_BREATH_TICKS = builder.comment("Ticks the poison hangs in the air.")
                .defineInRange("breath_ticks", 100, 10, 600);
        ASHISOGI_JIZO_WAIT_TICKS = builder.comment("Ticks from one breath to the next.")
                .defineInRange("wait_ticks", 160, 0, 1_200);
        ASHISOGI_JIZO_LIQUID_TICKS = builder.comment("Ticks its wielder is liquid for, who can be neither hurt nor attack.")
                .defineInRange("liquid_ticks", 60, 1, 1_200);
        ASHISOGI_JIZO_LIQUID_WAIT_SECONDS = builder.comment("Seconds from one turning to liquid to the next.")
                .defineInRange("liquid_wait_seconds", 40, 0, 1_200);
        builder.pop();
        builder.comment("Ryūjin Jakka, the oldest of the blades of fire.").push("ryujin_jakka");
        RYUJIN_JAKKA_SWEEP_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that the front of flame does.")
                .defineInRange("sweep_share", 1.0, 0.0, 10.0);
        RYUJIN_JAKKA_WAIT_TICKS = builder.comment("Ticks from one front of flame to the next.")
                .defineInRange("wait_ticks", 60, 0, 1_200);
        RYUJIN_JAKKA_RING_SHARE = builder.comment("The same share of the ring, each time it burns whoever is in its fire.")
                .defineInRange("ring_share", 0.35, 0.0, 10.0);
        RYUJIN_JAKKA_RING_SECONDS = builder.comment("Seconds the ring burns for.").defineInRange("ring_seconds", 8, 1, 120);
        RYUJIN_JAKKA_RING_WAIT_SECONDS = builder.comment("Seconds from one ring to the next.")
                .defineInRange("ring_wait_seconds", 25, 0, 1_200);
        RYUJIN_JAKKA_BURN_SECONDS = builder.comment("Seconds a full blow of his, or either fire, sets a body alight for.")
                .defineInRange("burn_seconds", 4, 0, 60);
        ZANKA_CUT_SHARE = builder.comment("The share of a cut with the edge of Zanka no Tachi, his Bankai. It waits as the front does.")
                .defineInRange("cut_share", 1.5, 0.0, 10.0);
        ZANKA_ROBE_SHARE = builder.comment("The share of its robe of heat, each half second. It lasts and waits as the ring does.")
                .defineInRange("robe_share", 0.25, 0.0, 10.0);
        builder.pop();
        builder.comment("Kazeshini, the two sickles on one chain.").push("kazeshini");
        KAZESHINI_THROW_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that a thrown sickle does, each time it cuts a body.")
                .defineInRange("throw_share", 0.7, 0.0, 10.0);
        KAZESHINI_WAIT_TICKS = builder.comment("Ticks from a sickle's coming home to the next throw.")
                .defineInRange("wait_ticks", 30, 0, 1_200);
        KAZESHINI_CHAIN_SHARE = builder.comment("The same share of Kubikake, as the chain takes a body by the neck.")
                .defineInRange("chain_share", 0.6, 0.0, 10.0);
        KAZESHINI_SLAM_SHARE = builder.comment("The same share of the ground, when the chain pulls that body down again.")
                .defineInRange("slam_share", 0.9, 0.0, 10.0);
        KAZESHINI_CHAIN_WAIT_TICKS = builder.comment("Ticks from one Kubikake to the next.")
                .defineInRange("chain_wait_ticks", 160, 0, 1_200);
        KAZESHINI_NOOSE_SHARE = builder
                .comment("The same share of the rope of Fushi no Kōjō, his Bankai, each second, on whom it holds. As it ties him, the"
                        + " chain's.")
                .defineInRange("noose_share", 0.15, 0.0, 10.0);
        KAZESHINI_DRAG_SHARE = builder.comment("The same share of being dragged in by that rope.")
                .defineInRange("drag_share", 0.8, 0.0, 10.0);
        KAZESHINI_DRAG_WAIT_TICKS = builder.comment("Ticks from one tie or drag to the next.")
                .defineInRange("drag_wait_ticks", 60, 0, 1_200);
        KAZESHINI_LIFE_COST = builder
                .comment("Share of maximum reiryoku a blow that would kill the wielder takes instead, while the rope holds somebody."
                        + " Without that much left it kills him.")
                .defineInRange("life_cost", 0.2, 0.0, 1.0);
        builder.pop();
        builder.comment("Sōgyo no Kotowari, the twin blades.").push("sogyo_no_kotowari");
        SOGYO_HOLD_SHARE = builder
                .comment("The most harm its charms hold, as a share of a Getsuga Tenshō's damage before its charge.")
                .defineInRange("hold_share", 3.0, 0.0, 100.0);
        SOGYO_RETURN_SHARE = builder.comment("How much of what it took it gives back (1.25 = a quarter more).")
                .defineInRange("return_share", 1.25, 0.0, 10.0);
        SOGYO_BOLT_SHARE = builder.comment("Share of a Getsuga Tenshō's damage before its charge that its lightning does with nothing taken.")
                .defineInRange("bolt_share", 0.6, 0.0, 10.0);
        SOGYO_HOLD_TICKS = builder.comment("Ticks the left blade can be held up for.").defineInRange("hold_ticks", 60, 1, 1_200);
        SOGYO_WAIT_TICKS = builder.comment("Ticks from giving back to the next raising.").defineInRange("wait_ticks", 40, 0, 1_200);
        SOGYO_CHARM_SECONDS = builder.comment("Seconds the charms keep what they hold for the next blow.")
                .defineInRange("charm_seconds", 30, 0, 1_200);
        builder.pop();
        builder.comment("Katen Kyōkotsu, whose games are real.").push("katen_kyokotsu");
        KATEN_TOP_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that Bushōgoma, the top, does at each of its four cuts.")
                .defineInRange("top_share", 0.35, 0.0, 10.0);
        KATEN_LEAP_SHARE = builder.comment("The same share of Takaoni's leap,").defineInRange("leap_share", 0.8, 0.0, 10.0);
        KATEN_LEAP_PER_BLOCK = builder.comment("and what each block he comes down from adds to it,")
                .defineInRange("leap_share_per_block", 0.25, 0.0, 10.0);
        KATEN_LEAP_MOST = builder.comment("and the most it comes to.").defineInRange("leap_share_most", 2.0, 0.0, 10.0);
        KATEN_WAIT_TICKS = builder.comment("Ticks from the end of either to the next.")
                .defineInRange("wait_ticks", 60, 0, 1_200);
        KATEN_SHADOW_SHARE = builder.comment("The same share of Kageoni's stab out of a shadow.")
                .defineInRange("shadow_share", 1.2, 0.0, 10.0);
        KATEN_SHADOW_WAIT_TICKS = builder.comment("Ticks from one Kageoni to the next.")
                .defineInRange("shadow_wait_ticks", 160, 0, 1_200);
        KATEN_HIGH_FACTOR = builder
                .comment("What a blow is multiplied by between the wielder and another, either way, from a block or more higher,")
                .defineInRange("high_factor", 1.25, 0.0, 10.0);
        KATEN_LOW_FACTOR = builder.comment("and from a block or more lower.").defineInRange("low_factor", 0.8, 0.0, 10.0);
        KARAMATSU_WOUND_SHARE = builder
                .comment("In Karamatsu Shinjū, its Bankai: how much of a wound of the wielder's whoever struck it bears too.")
                .defineInRange("shared_wound", 0.6, 0.0, 10.0);
        KARAMATSU_SPOTS_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that the second act's black spots do each second.")
                .defineInRange("spots_share", 0.25, 0.0, 10.0);
        KARAMATSU_SPOTS_WAIT_TICKS = builder.comment("Ticks from one second act to the next.")
                .defineInRange("spots_wait_ticks", 200, 0, 1_200);
        KARAMATSU_ACT_SHARE = builder.comment("What each act a foe has been in adds to that share of the last act.")
                .defineInRange("share_per_act", 2.0, 0.0, 50.0);
        builder.pop();
        builder.comment("Hōzukimaru, the spear that comes apart.").push("hozukimaru");
        HOZUKIMARU_SPLIT_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that each of the first two blows of its three staves does,")
                .defineInRange("split_share", 0.5, 0.0, 10.0);
        HOZUKIMARU_LAST_SHARE = builder.comment("and the third, all round.").defineInRange("last_share", 0.8, 0.0, 10.0);
        HOZUKIMARU_WAIT_TICKS = builder.comment("Ticks from its coming together to the next splitting.")
                .defineInRange("wait_ticks", 50, 0, 1_200);
        HOZUKIMARU_SALVE_SHARE = builder.comment("Share of maximum health the salve in its hilt gives back.")
                .defineInRange("salve_share", 0.25, 0.0, 1.0);
        HOZUKIMARU_SALVE_WAIT_SECONDS = builder.comment("Seconds from one salve to the next: a quarter of it if a blow spilt it.")
                .defineInRange("salve_wait_seconds", 60, 0, 1_200);
        RYUMON_WHIRL_SHARE = builder
                .comment("The same share of each round of the great axe of Ryūmon Hōzukimaru, his Bankai, before what its crest adds.")
                .defineInRange("whirl_share", 0.7, 0.0, 10.0);
        RYUMON_CREST_BONUS = builder.comment("How much harder that Bankai strikes with its crest all red (0.8 = 80% harder).")
                .defineInRange("crest_bonus", 0.8, 0.0, 10.0);
        RYUMON_CREST_FILL = builder
                .comment("The harm given that fills the crest, as a share of a Getsuga Tenshō's damage before its charge. Harm taken"
                        + " counts twice.")
                .defineInRange("crest_fill", 10.0, 0.1, 100.0);
        builder.pop();
        builder.comment("Tenken, the giant that does as its wielder does.").push("tenken");
        TENKEN_SWORD_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that each blow of the giant's sword does,")
                .defineInRange("sword_share", 0.6, 0.0, 10.0);
        TENKEN_FIST_SHARE = builder.comment("and its fist.").defineInRange("fist_share", 0.7, 0.0, 10.0);
        TENKEN_WAIT_TICKS = builder.comment("Ticks from the sword arm's going to its next call,")
                .defineInRange("wait_ticks", 60, 0, 1_200);
        TENKEN_FIST_WAIT_TICKS = builder.comment("and from one call of the fist to the next.")
                .defineInRange("fist_wait_ticks", 120, 0, 1_200);
        TENKEN_GIANT_SHARE = builder
                .comment("The same share of each blow that the giant of Kokujō Tengen Myō'ō, his Bankai, strikes with him,")
                .defineInRange("giant_share", 0.5, 0.0, 10.0);
        TENKEN_SWEEP_SHARE = builder.comment("of its sword's all across,").defineInRange("sweep_share", 1.0, 0.0, 10.0);
        TENKEN_GIANT_FIST_SHARE = builder.comment("and of its fist's.").defineInRange("giant_fist_share", 1.2, 0.0, 10.0);
        TENKEN_SHARED_WOUND = builder.comment("Share of a blow on that giant that its wielder bears.")
                .defineInRange("shared_wound", 0.5, 0.0, 1.0);
        builder.pop();
        builder.comment("Suzumushi, the cricket.").push("suzumushi");
        SUZUMUSHI_FAINT_SECONDS = builder.comment("Seconds for which whoever hears its song lies senseless.")
                .defineInRange("faint_seconds", 3.0, 0.0, 30.0);
        SUZUMUSHI_SONG_WAIT_SECONDS = builder.comment("Seconds from one song to the next.")
                .defineInRange("song_wait_seconds", 12, 0, 600);
        SUZUMUSHI_RAIN_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that each of the five falls of Benihikō's blades does.")
                .defineInRange("rain_share", 0.3, 0.0, 10.0);
        SUZUMUSHI_RAIN_WAIT_SECONDS = builder.comment("Seconds from one Benihikō to the next.")
                .defineInRange("rain_wait_seconds", 10, 0, 600);
        SUZUMUSHI_DOME_RADIUS = builder
                .comment("How far to every side the dome of Enma Kōrogi, his Bankai, goes, in blocks,")
                .defineInRange("dome_radius", 14.0, 4.0, 32.0);
        SUZUMUSHI_DOME_WAIT_SECONDS = builder.comment("and the seconds from one call of it by the key to the next.")
                .defineInRange("dome_wait_seconds", 20, 0, 600);
        SUZUMUSHI_UNSEEN_FACTOR = builder
                .comment("What his blow on one in the dome who does not know where he is is multiplied by.")
                .defineInRange("unseen_factor", 1.5, 1.0, 10.0);
        builder.pop();
        builder.comment("Sakanade, whose scent turns the world upside down.").push("sakanade");
        SAKANADE_INVERTED_SECONDS = builder.comment("Seconds for which whoever smells it is in the inverted world.")
                .defineInRange("inverted_seconds", 6.0, 0.0, 60.0);
        SAKANADE_WAIT_SECONDS = builder.comment("Seconds from one spin of it to the next.")
                .defineInRange("wait_seconds", 16, 0, 600);
        SAKANADE_CUT_SHARE = builder
                .comment("Share of a Getsuga Tenshō's damage before its charge that a cut does to each of those in there.")
                .defineInRange("cut_share", 0.6, 0.0, 10.0);
        SAKANADE_CUT_WAIT_TICKS = builder.comment("Ticks from one such cut to the next.")
                .defineInRange("cut_wait_ticks", 60, 0, 12000);
        SAKANADE_MIST_RADIUS = builder
                .comment("How far to every side the mist of Sakashima Yokoshima Happō Fusagari, its Bankai, goes, in blocks,")
                .defineInRange("mist_radius", 24.0, 4.0, 48.0);
        SAKANADE_MIST_BLOW_SHARE = builder
                .comment("the share of a Getsuga Tenshō that a creature's blow at its fellow does in it, beside its own strength,")
                .defineInRange("mist_blow_share", 0.2, 0.0, 10.0);
        SAKANADE_FLOWER_SHELTER = builder.comment("and what a blow on its wielder is multiplied by while he stands in the flower.")
                .defineInRange("flower_shelter", 0.35, 0.0, 1.0);
        SAKANADE_FLOWER_WAIT_SECONDS = builder.comment("Seconds from one call of the flower by the key to the next.")
                .defineInRange("flower_wait_seconds", 20, 0, 600);
        builder.pop();
        builder.comment("Kinshara, the golden whip. Its shares are of a Getsuga Tenshō's damage before its charge.").push("kinshara");
        KINSHARA_FLOWER_SHARE = builder.comment("Share that the flower at its tip does to whom it takes hold of.")
                .defineInRange("flower_share", 0.4, 0.0, 10.0);
        KINSHARA_ROSE_SHARE = builder.comment("Share that Izayoi Bara does to each body near the flower, played at once,")
                .defineInRange("rose_share", 0.8, 0.0, 10.0);
        KINSHARA_ROSE_FULL_SHARE = builder.comment("and tuned to the full first.")
                .defineInRange("rose_full_share", 1.6, 0.0, 10.0);
        KINSHARA_WAIT_TICKS = builder.comment("Ticks from the end of it to the next throw.")
                .defineInRange("wait_ticks", 30, 0, 12000);
        KINSHARA_WIRE_SHARE = builder.comment("Share that each of the first four notes of Arpeggio does,")
                .defineInRange("wire_share", 0.15, 0.0, 10.0);
        KINSHARA_WIRE_LAST_SHARE = builder.comment("and the last.").defineInRange("wire_last_share", 0.5, 0.0, 10.0);
        KINSHARA_WIRE_SECONDS = builder.comment("Seconds for which its wire holds a body fast.")
                .defineInRange("wire_seconds", 2.5, 0.0, 30.0);
        KINSHARA_WIRE_WAIT_SECONDS = builder.comment("Seconds from one Arpeggio to the next.")
                .defineInRange("wire_wait_seconds", 10, 0, 600);
        KINSHARA_HEARD = builder
                .comment("How far off the music of Kinshara Butōdan, its Bankai, is heard, in blocks; its programs harm only who hears it.")
                .defineInRange("heard", 24.0, 4.0, 48.0);
        KINSHARA_SEA_SHARE = builder.comment("Share that each of the eight blows of Sea Drift does to each body in it.")
                .defineInRange("sea_share", 0.2, 0.0, 10.0);
        KINSHARA_SEA_WAIT_SECONDS = builder.comment("Seconds from one Sea Drift to the next.")
                .defineInRange("sea_wait_seconds", 10, 0, 600);
        KINSHARA_LIFE_SECONDS = builder.comment("Seconds for which Ein Heldenleben, its last art, holds whoever hears it.")
                .defineInRange("life_seconds", 2.5, 0.0, 20.0);
        builder.pop();
        builder.comment("Tachikaze, the wind that explodes. Its shares are of a Getsuga Tenshō's damage before its charge.").push("tachikaze");
        TACHIKAZE_CUT_SHARE = builder.comment("Share that its cut does to each body in its way,")
                .defineInRange("cut_share", 0.3, 0.0, 10.0);
        TACHIKAZE_BLAST_SHARE = builder.comment("and the share that this way does as it explodes half a second later.")
                .defineInRange("blast_share", 0.7, 0.0, 10.0);
        TACHIKAZE_WAIT_TICKS = builder.comment("Ticks from one cut to the next.")
                .defineInRange("wait_ticks", 30, 0, 12000);
        TACHIKAZE_THRUST_SHARE = builder.comment("Share that Bakudantsuki does to each body it bursts on, let go at once,")
                .defineInRange("thrust_share", 1.0, 0.0, 10.0);
        TACHIKAZE_THRUST_FULL_SHARE = builder.comment("and charged to the full first.")
                .defineInRange("thrust_full_share", 2.0, 0.0, 10.0);
        TACHIKAZE_ARMS_LENGTH = builder.comment("What that is multiplied by when its foe is at arm's length.")
                .defineInRange("arms_length", 1.4, 1.0, 10.0);
        TACHIKAZE_THRUST_WAIT_SECONDS = builder.comment("Seconds from one Bakudantsuki to the next.")
                .defineInRange("thrust_wait_seconds", 10, 0, 600);
        TACHIKAZE_FIST_SHARE = builder
                .comment("Share that each full blow of Tekken Tachikaze, its Bankai, does beside its own harm as it explodes,")
                .defineInRange("fist_share", 0.2, 0.0, 10.0);
        TACHIKAZE_CONTACT_SHARE = builder.comment("and each of the explosions of a fist that stays; who stands by takes half of either.")
                .defineInRange("contact_share", 0.15, 0.0, 10.0);
        TACHIKAZE_CONTACT_WAIT_TICKS = builder.comment("Ticks from the end of that to the next.")
                .defineInRange("contact_wait_ticks", 80, 0, 12000);
        builder.pop();

        builder.comment("The swords that players make up themselves.").push("own");
        OWN_SWORDS = builder.comment("Whether a soul may make one. Those made already stay as they are.")
                .define("enabled", true);
        OWN_SWORD_WAIT_MINUTES = builder.comment("Minutes until one may be given another power again, or put to sleep for the"
                        + " soul's other sword. Its looks and names may change at any time.")
                .defineInRange("wait_minutes", 10, 0, 10_000);
        OWN_SWORD_STRENGTH = builder.comment("What all its moves do is multiplied by this.")
                .defineInRange("strength", 1.0, 0.0, 10.0);
        OWN_SWORD_MIST_HEALTH = builder.comment("A creature with this much maximum health or more, as a boss has, does not lose"
                        + " sight of who hides in its mist.")
                .defineInRange("mist_health", 100.0, 0.0, 1_000_000.0);
        builder.pop(2);

        builder.comment("Kidō. The spells themselves are data, at data/<namespace>/bleach/kido_spell/<name>.json, read when"
                        + " a world loads (not on /reload).")
                .push("kido");
        TESSAI_DRILL_XP = builder
                .comment("Kidō xp Tessai's drill in the Urahara Shop gives a Shinigami, once a day (a new day comes each morning,"
                        + " or every 20 minutes of play). 0 gives the drill without xp.")
                .defineInRange("tessai_drill_xp", 200, 0, 10_000);
        KIDO_POWER_PER_LEVEL = builder
                .comment("How much stronger each Kidō level makes a spell, as a share of its strength: 0.02 is 2% a level,"
                        + " so Kidō 40 makes a spell 1.8 times as strong, before its cap.")
                .defineInRange("power_per_level", 0.02, 0.0, 0.2);
        KIDO_EISHOHAKI_SHARE = builder
                .comment("Share of its strength a spell that has an incantation keeps when it is cast by name alone with"
                        + " the Kidō key (Eishōhaki), at the Kidō level it needs for that: 0.5 is half. Spells without an"
                        + " incantation always cast at full strength.")
                .defineInRange("eishohaki_share", 0.5, 0.0, 1.0);
        KIDO_EISHOHAKI_SHARE_PER_LEVEL = builder
                .comment("Share added to that for each Kidō level above the one the spell needs: 0.02 brings half to 80%"
                        + " in 15 levels.")
                .defineInRange("eishohaki_share_per_level", 0.02, 0.0, 0.2);
        KIDO_EISHOHAKI_MAX_SHARE = builder
                .comment("Most of its strength a spell with an incantation keeps cast by name alone. Never below"
                        + " eishohaki_share.")
                .defineInRange("eishohaki_max_share", 0.8, 0.0, 1.0);
        KIDO_STRIKE_XP_BONUS = builder
                .comment("Kidō xp a cast earns on top of the spell's own when it strikes a creature it may strike. 0 for"
                        + " none.")
                .defineInRange("strike_xp_bonus", 1, 0, 100);
        KIDO_CHAT_CASTING = builder
                .comment("Whether typing a spell's whole incantation in chat casts it, spoken aloud to those nearby who see"
                        + " spirits instead of being sent to chat. Off, chat is never read for Kidō: spells that have an"
                        + " incantation are cast only by name with the Kidō key, choosing one does not print its"
                        + " incantation, and a Shinigami whose power is lent cannot cast.")
                .define("chat_casting", true);
        KIDO_CHANT_XP_MULTIPLIER = builder
                .comment("How many times the Kidō xp of a cast by name a chanted cast earns: 2 is twice.")
                .defineInRange("chant_xp_multiplier", 2, 1, 10);
        KIDO_MISFIRE_CHANCE = builder
                .comment("Chance that a spell with an incantation, cast by name alone with the Kidō key, bursts in its"
                        + " caster's hand at the Kidō level it needs for that: 0.3 is 30%. A chanted spell, a spell without"
                        + " an incantation, and creative never misfire. 0 for never.")
                .defineInRange("misfire_chance", 0.3, 0.0, 1.0);
        KIDO_MISFIRE_LEVELS = builder
                .comment("Kidō levels above that over which the chance falls away to nothing: 10 takes 30% down by 3% a"
                        + " level.")
                .defineInRange("misfire_levels", 10, 1, 100);
        KIDO_MISFIRE_DAMAGE_SHARE = builder
                .comment("Share of the spell's damage a misfire does to its caster, who is never put below one heart by"
                        + " it. The reiryoku is spent and the hands wait as for a cast.")
                .defineInRange("misfire_damage_share", 0.25, 0.0, 1.0);
        builder.comment("Kaidō, the healing art: whom it mends and by how much. Its four levels are Kubo's; they and"
                + " their rates are not settings.").push("kaido");
        KAIDO_SELF_LEVEL = builder
                .comment("Kidō level from which a healer with no one else in reach mends its own wounds with Kaidō.")
                .defineInRange("self_level", 40, 0, 100);
        KAIDO_SELF_SHARE = builder
                .comment("Share of the level's healing a healer gives its own wounds: 0.5 is half.")
                .defineInRange("self_share", 0.5, 0.0, 1.0);
        KAIDO_REFILL_BELOW = builder
                .comment("Below this share of its maximum, a patient's reiryoku is refilled before its body is mended:"
                        + " 0.5 is half. 0 never refills it.")
                .defineInRange("refill_below", 0.5, 0.0, 1.0);
        KAIDO_REFILL_FACTOR = builder
                .comment("How many times a pulse's cost a refill gives the patient: 2 is twice. Less where its own"
                        + " regeneration is slowed (lent power, Hollow poison, hunger), and never more for a bonus.")
                .defineInRange("refill_factor", 2.0, 0.0, 10.0);
        builder.pop();
        builder.comment("Bakudō, the binds: how strong a bind is against what it binds.").push("bakudo");
        KIDO_BAKUDO_GRADE_PER_NUMBER = builder
                .comment("How much stronger a bind is for each number of its spell, as a share of its caster's reiatsu:"
                        + " 0.01 makes Bakudō #61 1.61 times as strong as #0 would be.")
                .defineInRange("grade_per_number", 0.01, 0.0, 1.0);
        KIDO_BAKUDO_SKILL_PER_LEVEL = builder
                .comment("How much stronger each Kidō level makes a bind: 0.01 is 1% a level, so Kidō 40 makes it 1.4"
                        + " times as strong.")
                .defineInRange("skill_per_level", 0.01, 0.0, 1.0);
        KIDO_BAKUDO_BREAK_BELOW = builder
                .comment("A bind whose strength is below this share of its target's reiatsu is shrugged off at once: 0.5"
                        + " is half. At or above it, the bind lasts its full time times its strength over that reiatsu,"
                        + " never more than its full time.")
                .defineInRange("break_below", 0.5, 0.0, 1.0);
        KIDO_BAKUDO_TAKEN_OVER_STRENGTH = builder
                .comment("How many times its own reiatsu a body seized by its Hollow counts against a bind. Anyone may"
                        + " bind such a body, whatever the PvP and team rules.")
                .defineInRange("taken_over_strength", 2.0, 1.0, 100.0);
        KIDO_BAKUDO_PIN_SECONDS = builder
                .comment("Seconds a Bakudō must hold a body its Hollow has seized to pin it, which ends the seizure at"
                        + " once and wearies the host as a torn-off mask does. 0 turns the pin off.")
                .defineInRange("pin_seconds", 3, 0, 60);
        builder.pop();
        builder.comment("Wards: what Bakudō #81 Dankū's wall stops. Every Hadō and every other projectile is stopped,"
                + " and the wall stands; the arts below are weighed.").push("wards");
        KIDO_DANKU_REIATSU_MARGIN = builder
                .comment("How many times its caster's reiatsu, taken at the cast, a Dankū withstands: a shot whose shooter's"
                        + " reiatsu times its art's weight is at most this is stopped, and a heavier one shatters the wall"
                        + " and goes on.")
                .defineInRange("danku_reiatsu_margin", 1.25, 0.0, 100.0);
        KIDO_DANKU_WEIGHT_BALA = builder
                .comment("How heavily a Bala weighs against a Dankū, times its shooter's reiatsu, and each line of Starrk's"
                        + " Cero Metralleta and each burst of his wolves. 0 lets every wall stop it.")
                .defineInRange("danku_weight_bala", 0.5, 0.0, 100.0);
        KIDO_DANKU_WEIGHT_CERO = builder
                .comment("The same for a Cero, a Menos's or anyone's.")
                .defineInRange("danku_weight_cero", 1.0, 0.0, 100.0);
        KIDO_DANKU_WEIGHT_GRAN_REY_CERO = builder
                .comment("The same for a Gran Rey Cero, and for Ulquiorra's Cero Oscuras and Lanza del Relámpago.")
                .defineInRange("danku_weight_gran_rey_cero", 2.0, 0.0, 100.0);
        KIDO_DANKU_WEIGHT_GETSUGA = builder
                .comment("The same for a Getsuga Tenshō.")
                .defineInRange("danku_weight_getsuga", 1.0, 0.0, 100.0);
        KIDO_DANKU_WEIGHT_HEILIG_PFEIL = builder
                .comment("The same for a Heilig Pfeil, Seele Schneider's and Licht Regen's arrows too.")
                .defineInRange("danku_weight_heilig_pfeil", 0.5, 0.0, 100.0);
        KIDO_DANKU_WEIGHT_LETZT_PFEIL = builder
                .comment("The same for a Letzt Pfeil.")
                .defineInRange("danku_weight_letzt_pfeil", 1.0, 0.0, 100.0);
        builder.pop();
        builder.pop();

        builder.push("quincy");
        QUINCY_BLOODLINE_MODE = builder
                .comment("How a new living Human without Shinigami power learns what they were born with, Quincy blood"
                        + " or the Fullbring trait: CHOICE asks them once, RANDOM rolls it for them as if they let fate"
                        + " decide, and OFF leaves it to commands.")
                .defineEnum("bloodline_mode", BloodlineMode.CHOICE);
        QUINCY_CHANCE = builder
                .comment("Chance of Quincy blood for a soul that lets fate decide, or that RANDOM rolls for.")
                .defineInRange("quincy_chance", 0.05, 0.0, 1.0);
        QUINCY_ECHT_CHANCE = builder
                .comment("Chance that Quincy blood is Echt, pure, rather than Gemischt, mixed.")
                .defineInRange("echt_chance", 0.25, 0.0, 1.0);
        QUINCY_GIVE_CROSS = builder
                .comment("Whether a soul that learns it has Quincy blood is handed a Quincy Cross.")
                .define("give_cross", true);
        QUINCY_ALLOW_HYBRIDS = builder
                .comment("Whether an awakened Quincy may still take a Shinigami's power or enroll at the Academy, and a Substitute Shinigami may still awaken as a Quincy.")
                .define("allow_hybrids", false);
        QUINCY_DEATH_INTO_PLUS = builder
                .comment("Whether a soul with Quincy blood, awakened or not, that dies lingers as a Plus like any aware"
                        + " Human, instead of waking alive. True can end the path at the first death: only the living awaken.")
                .define("death_into_plus", false);
        QUINCY_SENSE_RANGE = builder
                .comment("How far, in blocks, a Quincy senses a Garganta open and which way it lies.")
                .defineInRange("sense_range", 128.0, 0.0, 512.0);

        builder.comment("The spirit bows that Quincy make up themselves.").push("own");
        OWN_BOWS = builder.comment("Whether a Quincy may make one. Those made already stay as they are.")
                .define("enabled", true);
        OWN_BOW_WAIT_MINUTES = builder.comment("Minutes until one may be given other powers again. Its name and its looks may change at any time.")
                .defineInRange("wait_minutes", 10, 0, 100_000);
        OWN_BOW_STRENGTH = builder.comment("What its move and its element do is multiplied by this.")
                .defineInRange("strength", 1.0, 0.0, 100.0);
        builder.pop();

        builder.push("training");
        QUINCY_TIER_1_TRAINING = builder
                .comment("Training a soul with Quincy blood needs to awaken, reaching the first Quincy tier.")
                .defineInRange("tier_1", 40, 1, 100_000);
        QUINCY_TIER_2_TRAINING = builder
                .comment("Training needed for the second tier: Hirenkyaku, reishi footing and arrows that pierce.")
                .defineInRange("tier_2", 150, 1, 100_000);
        QUINCY_TIER_3_TRAINING = builder
                .comment("Training needed for the third and highest tier.")
                .defineInRange("tier_3", 500, 1, 100_000);
        QUINCY_TIER_UP_GROWTH = builder
                .comment("Maximum reiryoku gained for each Quincy tier reached.")
                .defineInRange("tier_up_growth", 10.0, 0.0, 10_000.0);
        builder.pop();

        builder.push("reishi");
        REISHI_BASE_MAX = builder
                .comment("Reishi an awakened Quincy can hold before tiers and a tenth of maximum reiryoku are added.")
                .defineInRange("base_max", 30.0, 0.0, 10_000.0);
        REISHI_MAX_PER_TIER = builder
                .comment("Extra reishi a Quincy can hold for each tier.")
                .defineInRange("max_per_tier", 20.0, 0.0, 10_000.0);
        REISHI_PASSIVE_PER_SECOND = builder
                .comment("Reishi a Quincy gathers each second without trying, where reishi is neither rich nor thin.")
                .defineInRange("passive_per_second", 0.4, 0.0, 1_000.0);
        REISHI_CHANNEL_PER_SECOND = builder
                .comment("Reishi gathered each second while meditating with a Quincy Cross in hand, before Reiatsu Control adds 2% a level.")
                .defineInRange("channel_per_second", 3.0, 0.0, 1_000.0);
        QUINCY_GARB_GATHER_BONUS = builder
                .comment("Extra reishi gathering from wearing the full Quincy garb (0.15 = +15%).")
                .defineInRange("garb_bonus", 0.15, 0.0, 10.0);
        builder.pop();

        builder.push("heilig_bogen");
        BOGEN_BASE_DAMAGE = builder
                .comment("Heilig Pfeil damage at full draw before tiers, reiryoku and Reiatsu Control add to it.")
                .defineInRange("base_damage", 3.0, 0.0, 1_000.0);
        BOGEN_DAMAGE_PER_TIER = builder
                .comment("Extra full-draw damage for each Quincy tier.")
                .defineInRange("damage_per_tier", 2.0, 0.0, 1_000.0);
        BOGEN_DAMAGE_PER_ROOT_REIRYOKU = builder
                .comment("Extra full-draw damage per square root of maximum reiryoku.")
                .defineInRange("damage_per_root_reiryoku", 0.6, 0.0, 100.0);
        BOGEN_MAX_DAMAGE = builder
                .comment("Highest full-draw damage, however strong the soul. A release under a fifth of a second fires nothing; the quickest shot does about a third of the full draw.")
                .defineInRange("max_damage", 35.0, 0.0, 10_000.0);
        BOGEN_HOLLOW_DAMAGE_MULTIPLIER = builder
                .comment("Damage multiplier for a Heilig Pfeil that strikes a Hollow, or a Hollow or Arrancar player.")
                .defineInRange("hollow_damage_multiplier", 1.25, 0.0, 10.0);
        BOGEN_BASE_COST = builder
                .comment("Reishi a shot costs before the draw adds to it (the quickest shot that fires costs about half a reishi more).")
                .defineInRange("base_cost", 1.0, 0.0, 1_000.0);
        BOGEN_FULL_DRAW_EXTRA_COST = builder
                .comment("Extra reishi a full draw costs on top of that.")
                .defineInRange("full_draw_extra_cost", 3.0, 0.0, 1_000.0);
        BOGEN_REIRYOKU_FALLBACK_RATE = builder
                .comment("Reiryoku burned for each point of reishi a shot is short. When that would leave too little reiryoku, or this is 0, the shot fires weaker instead.")
                .defineInRange("reiryoku_fallback_rate", 2.0, 0.0, 100.0);
        PFEIL_LIFE_TICKS = builder
                .comment("Ticks a Heilig Pfeil flies before it fades.")
                .defineInRange("life_ticks", 30, 1, 200);
        builder.pop();

        builder.push("hirenkyaku");
        HIRENKYAKU_MIN_TIER = builder
                .comment("Quincy tier needed for Hirenkyaku and for standing on reishi footing.")
                .defineInRange("min_tier", 2, 1, 3);
        HIRENKYAKU_BASE_DISTANCE = builder
                .comment("Hirenkyaku distance in blocks at that tier, before higher tiers and Reiatsu Control add to it.")
                .defineInRange("base_distance", 7.0, 1.0, 64.0);
        HIRENKYAKU_MAX_DISTANCE = builder
                .comment("Longest Hirenkyaku in blocks.")
                .defineInRange("max_distance", 16.0, 1.0, 64.0);
        HIRENKYAKU_COST = builder
                .comment("Reishi a Hirenkyaku costs below the third tier.")
                .defineInRange("cost", 3.0, 0.0, 1_000.0);
        HIRENKYAKU_MASTER_COST = builder
                .comment("Reishi a Hirenkyaku costs at the third tier.")
                .defineInRange("master_cost", 2.0, 0.0, 1_000.0);
        HIRENKYAKU_COOLDOWN_TICKS = builder
                .comment("Ticks after a dash of either kind before the next Hirenkyaku, below the third tier. Shunpo keeps its own cooldown, counted from the same moment.")
                .defineInRange("cooldown_ticks", 20, 0, 1_200);
        HIRENKYAKU_MASTER_COOLDOWN_TICKS = builder
                .comment("The same at the third tier.")
                .defineInRange("master_cooldown_ticks", 12, 0, 1_200);
        QUINCY_FOOTING_REISHI_PER_SECOND = builder
                .comment("Reishi a Quincy's reishi footing drains each second, in place of the reiryoku a Shinigami pays.")
                .defineInRange("footing_reishi_per_second", 1.0, 0.0, 1_000.0);
        builder.pop();

        builder.push("blut");
        VENE_REDUCTION = builder
                .comment("Share of each hit Blut Vene stops at the first Quincy tier (0.2 = 20%), growing 5% a tier.")
                .defineInRange("vene_reduction", 0.2, 0.0, 1.0);
        VENE_MAX_REDUCTION = builder
                .comment("The largest share of a hit Blut Vene can stop.")
                .defineInRange("vene_max_reduction", 0.4, 0.0, 1.0);
        ARTERIE_BONUS = builder
                .comment("Extra damage Blut Arterie adds to each hit at the second Quincy tier (0.25 = +25%), growing 5% a tier.")
                .defineInRange("arterie_bonus", 0.25, 0.0, 10.0);
        ARTERIE_MAX_BONUS = builder
                .comment("The most extra damage Blut Arterie can add.")
                .defineInRange("arterie_max_bonus", 0.5, 0.0, 10.0);
        VENE_DRAIN_PER_SECOND = builder
                .comment("Reishi Blut Vene drains each second, besides half a reishi for each point of damage it stops.")
                .defineInRange("vene_drain_per_second", 0.8, 0.0, 1_000.0);
        ARTERIE_DRAIN_PER_SECOND = builder
                .comment("Reishi Blut Arterie drains each second.")
                .defineInRange("arterie_drain_per_second", 1.2, 0.0, 1_000.0);
        ARTERIE_REIATSU_MULTIPLIER = builder
                .comment("How many times over a Quincy's reiatsu counts in the reiatsu difference while Blut Arterie runs.")
                .defineInRange("arterie_reiatsu_multiplier", 1.5, 1.0, 10.0);
        builder.pop();

        builder.push("hollow_poison");
        HOLLOW_POISON_ENABLED = builder
                .comment("Whether Hollow reiatsu poisons awakened Quincy, up to 100, where the soul tears apart.")
                .define("enabled", true);
        HOLLOW_POISON_PER_DAMAGE = builder
                .comment("Poison a Quincy takes for each point of damage a Hollow deals them, mob or player, before difficulty, Blut Vene and their tier change it.")
                .defineInRange("per_damage", 1.0, 0.0, 100.0);
        HOLLOW_POISON_DECAY_PER_MINUTE = builder
                .comment("Poison that wears off each minute, once a minute has passed without more.")
                .defineInRange("decay_per_minute", 4.0, 0.0, 100.0);
        HOLLOW_POISON_AURA_PER_SECOND = builder
                .comment("Poison a Quincy takes each second inside the released reiatsu of a Hollow or Arrancar player.")
                .defineInRange("aura_per_second", 1.0, 0.0, 100.0);
        builder.pop();

        builder.push("sanrei");
        SANREI_DRAW_TICKS = builder
                .comment("Ticks a full draw takes while the Sanrei Glove is worn and not yet mastered.")
                .defineInRange("draw_ticks", 40, 1, 200);
        SANREI_HOLD_UPKEEP_MULTIPLIER = builder
                .comment("How many times over holding a full draw costs while the unmastered glove is worn.")
                .defineInRange("hold_upkeep_multiplier", 2.0, 0.0, 100.0);
        SANREI_GATHER_MULTIPLIER = builder
                .comment("Reishi gathering multiplier while the unmastered glove is worn.")
                .defineInRange("gather_multiplier", 0.5, 0.0, 10.0);
        SANREI_POINTS_PER_DAY = builder
                .comment("Glove training points that make a day count: 2 for a full draw, 1 for a Heilig Pfeil hit on a Hollow and 5 for a destroyed soul.")
                .defineInRange("points_per_day", 80, 1, 100_000);
        SANREI_DAYS_TO_MASTER = builder
                .comment("Separate days of training that master the glove; sleeping through the night starts a new day.")
                .defineInRange("days_to_master", 7, 1, 365);
        SANREI_MASTERED_DAMAGE_MULTIPLIER = builder
                .comment("Heilig Pfeil damage multiplier while the mastered glove is worn.")
                .defineInRange("mastered_damage_multiplier", 1.1, 1.0, 10.0);
        SANREI_MASTERED_DAMAGE_CAP = builder
                .comment("Highest full-draw damage while the mastered glove is worn, never below the Heilig Bogen's own max_damage.")
                .defineInRange("mastered_damage_cap", 40.0, 0.0, 10_000.0);
        SANREI_FLANK_DAMAGE_FRACTION = builder
                .comment("Share of a full draw's damage each of the two arrows loosed beside it with the mastered glove does.")
                .defineInRange("flank_damage_fraction", 0.5, 0.0, 1.0);
        SANREI_FLANK_COST = builder
                .comment("Reishi the two flank arrows cost together; they are not loosed when it cannot be paid.")
                .defineInRange("flank_cost", 1.0, 0.0, 1_000.0);
        builder.pop();

        builder.push("letzt_stil");
        LETZT_ENABLED = builder
                .comment("Whether tearing off the mastered Sanrei Glove burns a Quincy's power out in Letzt Stil, once per soul, and seals it after.")
                .define("enabled", true);
        LETZT_DURATION_TICKS = builder
                .comment("Ticks Letzt Stil lasts before the power is sealed.")
                .defineInRange("duration_ticks", 1_800, 20, 72_000);
        LETZT_POOL_MULTIPLIER = builder
                .comment("How many times over the reishi a Quincy can hold during Letzt Stil; a soul that also has a Shinigami's power gets half the extra, as with Letzt Stil's damage, gathering, speed and reiatsu.")
                .defineInRange("pool_multiplier", 3.0, 1.0, 100.0);
        LETZT_GATHER_MULTIPLIER = builder
                .comment("Reishi gathering multiplier during Letzt Stil, which gathers during Blut and on reishi footing too.")
                .defineInRange("gather_multiplier", 4.0, 0.0, 100.0);
        LETZT_MIN_DENSITY = builder
                .comment("Reishi density Letzt Stil gathers at wherever the reishi around it is thinner than that.")
                .defineInRange("min_density", 2.0, 0.0, 10.0);
        LETZT_DRAW_TICKS = builder
                .comment("Ticks a full draw takes during Letzt Stil.")
                .defineInRange("draw_ticks", 10, 1, 200);
        LETZT_DAMAGE_MULTIPLIER = builder
                .comment("Heilig Pfeil damage multiplier during Letzt Stil.")
                .defineInRange("damage_multiplier", 1.6, 1.0, 100.0);
        LETZT_DAMAGE_CAP = builder
                .comment("Highest full-draw damage during Letzt Stil, never below the Heilig Bogen's own max_damage.")
                .defineInRange("damage_cap", 60.0, 0.0, 10_000.0);
        LETZT_SHOT_SPEED_MULTIPLIER = builder
                .comment("Heilig Pfeil speed multiplier during Letzt Stil.")
                .defineInRange("shot_speed_multiplier", 1.25, 0.1, 10.0);
        LETZT_MOVEMENT_BONUS = builder
                .comment("Extra movement speed during Letzt Stil (0.2 = +20%).")
                .defineInRange("movement_bonus", 0.2, 0.0, 10.0);
        LETZT_REIATSU_MULTIPLIER = builder
                .comment("How many times over a Quincy's reiatsu counts in the reiatsu difference during Letzt Stil.")
                .defineInRange("reiatsu_multiplier", 2.0, 1.0, 100.0);
        LETZT_HIRENKYAKU_DISTANCE_MULTIPLIER = builder
                .comment("Hirenkyaku distance multiplier during Letzt Stil, applied after the longest dash is reached.")
                .defineInRange("hirenkyaku_distance_multiplier", 1.5, 0.1, 10.0);
        LETZT_HIRENKYAKU_COST_MULTIPLIER = builder
                .comment("Hirenkyaku reishi cost multiplier during Letzt Stil.")
                .defineInRange("hirenkyaku_cost_multiplier", 0.5, 0.0, 10.0);
        LETZT_HIRENKYAKU_COOLDOWN_MULTIPLIER = builder
                .comment("Hirenkyaku cooldown multiplier during Letzt Stil.")
                .defineInRange("hirenkyaku_cooldown_multiplier", 0.5, 0.0, 10.0);
        LETZT_PFEIL_DAMAGE_MULTIPLIER = builder
                .comment("Damage of the Letzt Pfeil, the shot of a draw held two seconds past full, as a multiple of a full draw's.")
                .defineInRange("pfeil_damage_multiplier", 3.0, 0.0, 100.0);
        LETZT_PFEIL_MAX_DAMAGE = builder
                .comment("Highest Letzt Pfeil damage.")
                .defineInRange("pfeil_max_damage", 120.0, 0.0, 10_000.0);
        LETZT_PFEIL_PIERCE = builder
                .comment("How many creatures a Letzt Pfeil passes through.")
                .defineInRange("pfeil_pierce", 10, 0, 100);
        LETZT_PFEIL_SPEED = builder
                .comment("Letzt Pfeil speed in blocks a tick.")
                .defineInRange("pfeil_speed", 3.5, 0.1, 10.0);
        LETZT_PFEIL_COST = builder
                .comment("Reishi a Letzt Pfeil costs; without it the charged draw looses an ordinary full-draw arrow.")
                .defineInRange("pfeil_cost", 15.0, 0.0, 1_000.0);
        LETZT_PFEIL_BREAKS_BLOCKS = builder
                .comment("Whether a Letzt Pfeil carves through soft blocks where block protection allows it.")
                .define("pfeil_breaks_blocks", true);
        LETZT_PFEIL_CARVE_BLOCKS = builder
                .comment("Most blocks one Letzt Pfeil carves through.")
                .defineInRange("pfeil_carve_blocks", 16, 0, 256);
        LETZT_PFEIL_MAX_HARDNESS = builder
                .comment("Hardest block a Letzt Pfeil carves through (dirt is 0.5, stone 1.5, obsidian 50).")
                .defineInRange("pfeil_max_hardness", 3.0, 0.0, 100.0);
        builder.pop();

        builder.push("restoration");
        RESTORE_SEALED_TICKS = builder
                .comment("Ticks a sealed Quincy's power stays gone before the rite can bring it back.")
                .defineInRange("sealed_ticks", 48_000, 0, 10_000_000);
        RESTORE_ARROW_SEALED_TICKS = builder
                .comment("Ticks a sealed Quincy's power stays gone before another Quincy's full-draw arrow beside the heart can bring it back.")
                .defineInRange("arrow_sealed_ticks", 6_000, 0, 10_000_000);
        RESTORE_SOLO_RITE = builder
                .comment("Whether a sealed Quincy can win their power back alone, holding the Cross through a rite.")
                .define("solo_rite", true);
        RESTORE_RITE_TICKS = builder
                .comment("Ticks the Cross must be held through the rite.")
                .defineInRange("rite_ticks", 100, 1, 6_000);
        RESTORE_MAX_HEALTH_FRACTION = builder
                .comment("Share of maximum health a sealed Quincy must be down to for their power to return.")
                .defineInRange("max_health_fraction", 0.3, 0.0, 1.0);
        RESTORE_MAX_FOOD = builder
                .comment("Food level, out of 20, a sealed Quincy must be down to for their power to return.")
                .defineInRange("max_food", 6, 0, 20);
        SEALED_REIATSU_MULTIPLIER = builder
                .comment("How much a sealed Quincy's reiatsu counts for in the reiatsu difference, unless they have a Shinigami's power.")
                .defineInRange("sealed_reiatsu_multiplier", 0.5, 0.0, 1.0);
        builder.pop();

        builder.push("ginrei_kojaku");
        GINREI_DRAW_TICKS = builder
                .comment("Ticks a full draw of Ginrei Kojaku, the restored Quincy's bow, takes.")
                .defineInRange("draw_ticks", 15, 1, 200);
        GINREI_DAMAGE_MULTIPLIER = builder
                .comment("Heilig Pfeil damage multiplier from Ginrei Kojaku.")
                .defineInRange("damage_multiplier", 1.2, 1.0, 100.0);
        GINREI_DAMAGE_CAP = builder
                .comment("Highest full-draw damage from Ginrei Kojaku, never below the Heilig Bogen's own max_damage.")
                .defineInRange("damage_cap", 45.0, 0.0, 10_000.0);
        GINREI_STREAM_COST = builder
                .comment("Reishi each arrow of the stream from a held Ginrei Kojaku draw costs.")
                .defineInRange("stream_cost", 0.75, 0.0, 1_000.0);
        GINREI_STREAM_DAMAGE_FRACTION = builder
                .comment("Share of a full draw's damage each stream arrow does.")
                .defineInRange("stream_damage_fraction", 0.25, 0.0, 1.0);
        LICHT_REGEN_COST = builder
                .comment("Reishi Licht Regen costs.")
                .defineInRange("licht_regen_cost", 25.0, 0.0, 1_000.0);
        LICHT_REGEN_COOLDOWN_TICKS = builder
                .comment("Ticks after Licht Regen before it can be called on again.")
                .defineInRange("licht_regen_cooldown_ticks", 300, 0, 72_000);
        LICHT_REGEN_ARROWS = builder
                .comment("Arrows a Licht Regen volley looses.")
                .defineInRange("licht_regen_arrows", 20, 1, 200);
        LICHT_REGEN_DAMAGE_FRACTION = builder
                .comment("Share of a full draw's damage each Licht Regen arrow does.")
                .defineInRange("licht_regen_damage_fraction", 0.25, 0.0, 1.0);
        builder.pop();

        builder.push("seele_schneider");
        SEELE_FORM_COST = builder
                .comment("Reishi forming a Seele Schneider's blade costs.")
                .defineInRange("form_cost", 3.0, 0.0, 1_000.0);
        SEELE_UPKEEP_PER_SECOND = builder
                .comment("Reishi a formed Seele Schneider drains each second.")
                .defineInRange("upkeep_per_second", 0.25, 0.0, 1_000.0);
        SEELE_DAMAGE = builder
                .comment("Attack damage of a formed Seele Schneider.")
                .defineInRange("damage", 7.0, 1.0, 1_000.0);
        SEELE_ATTACK_SPEED = builder
                .comment("Attack speed of a formed Seele Schneider (a sword's is 1.6).")
                .defineInRange("attack_speed", 1.8, 0.1, 4.0);
        SEELE_HOLLOW_MULTIPLIER = builder
                .comment("Damage multiplier for a formed Seele Schneider's cut on a Hollow, or a Hollow or Arrancar player.")
                .defineInRange("hollow_multiplier", 1.25, 1.0, 10.0);
        SEELE_ARMOR_IGNORED = builder
                .comment("Share of armour a Seele Schneider ignores, cutting or loosed.")
                .defineInRange("armor_ignored", 0.5, 0.0, 1.0);
        SEELE_DRAIN_FRACTION = builder
                .comment("Share of a Seele Schneider cut's damage that comes back as reishi, twice that from a Hollow or a soul releasing its reiatsu.")
                .defineInRange("drain_fraction", 0.3, 0.0, 10.0);
        SEELE_DRAIN_MAX = builder
                .comment("Most reishi one Seele Schneider cut gives back.")
                .defineInRange("drain_max", 5.0, 0.0, 1_000.0);
        SEELE_FIRED_DAMAGE_MULTIPLIER = builder
                .comment("Damage multiplier for a Seele Schneider loosed from a full Ginrei Kojaku draw, over the arrow it replaces.")
                .defineInRange("fired_damage_multiplier", 1.5, 0.0, 10.0);
        SEELE_FIRED_COST = builder
                .comment("Extra reishi loosing a Seele Schneider costs; without it the draw looses an ordinary arrow.")
                .defineInRange("fired_cost", 2.0, 0.0, 1_000.0);
        SEELE_STUCK_DESPAWN_TICKS = builder
                .comment("Ticks a stuck Seele Schneider stands before its blade fades and it drops as a hilt.")
                .defineInRange("stuck_despawn_ticks", 6_000, 20, 1_000_000);
        builder.pop();

        builder.push("ginto");
        GINTO_FILL_COST = builder
                .comment("Reishi filling an empty Gintō costs.")
                .defineInRange("fill_cost", 8.0, 0.0, 1_000.0);
        GINTO_COOLDOWN_TICKS = builder
                .comment("Ticks after a Gintō spell before the next.")
                .defineInRange("cooldown_ticks", 40, 0, 1_200);
        GINTO_RANGE = builder
                .comment("How far, in blocks, a Gintō spell reaches.")
                .defineInRange("range", 24.0, 1.0, 64.0);
        HEIZEN_DAMAGE_MULTIPLIER = builder
                .comment("Heizen damage as a multiple of the caster's full-draw Heilig Pfeil damage, twice that on a Hollow.")
                .defineInRange("heizen_damage_multiplier", 1.5, 0.0, 100.0);
        HEIZEN_MAX_DAMAGE = builder
                .comment("Highest Heizen damage.")
                .defineInRange("heizen_max_damage", 60.0, 0.0, 10_000.0);
        GRITZ_MAX_TICKS = builder
                .comment("Ticks Gritz binds a creature whose reiatsu is no greater than the caster's, down to a quarter of that against far stronger ones, and a quarter again on bosses.")
                .defineInRange("gritz_max_ticks", 100, 1, 1_200);
        WOLKE_TICKS = builder
                .comment("Ticks a Wolke cloud lasts.")
                .defineInRange("wolke_ticks", 200, 1, 6_000);
        WOLKE_RADIUS = builder
                .comment("Radius of a Wolke cloud in blocks.")
                .defineInRange("wolke_radius", 3.5, 0.5, 16.0);
        SPRENGER_DAMAGE_MULTIPLIER = builder
                .comment("Sprenger damage as a multiple of the caster's full-draw Heilig Pfeil damage.")
                .defineInRange("sprenger_damage_multiplier", 2.5, 0.0, 100.0);
        SPRENGER_MAX_DAMAGE = builder
                .comment("Highest Sprenger damage.")
                .defineInRange("sprenger_max_damage", 80.0, 0.0, 10_000.0);
        builder.pop();

        builder.push("vollstandig");
        VOLL_TRAINING_AFTER_RESTORE = builder
                .comment("Training a restored Quincy needs after their power returns to take Vollständig.")
                .defineInRange("training_after_restore", 500, 0, 100_000);
        VOLL_START_COST = builder
                .comment("Reishi taking Vollständig costs.")
                .defineInRange("start_cost", 20.0, 0.0, 1_000.0);
        VOLL_START_MIN_REISHI = builder
                .comment("Reishi a Quincy needs to take Vollständig.")
                .defineInRange("start_min_reishi", 30.0, 0.0, 1_000.0);
        VOLL_COOLDOWN_TICKS = builder
                .comment("Ticks after Vollständig ends before it can be taken again.")
                .defineInRange("cooldown_ticks", 600, 0, 72_000);
        VOLL_POOL_MULTIPLIER = builder
                .comment("How many times over the reishi a Quincy can hold in Vollständig; a soul that also has a Shinigami's power gets half the extra, as with Vollständig's damage and reiatsu.")
                .defineInRange("pool_multiplier", 1.5, 1.0, 100.0);
        VOLL_DAMAGE_MULTIPLIER = builder
                .comment("Heilig Pfeil damage multiplier in Vollständig.")
                .defineInRange("damage_multiplier", 1.3, 1.0, 100.0);
        VOLL_DAMAGE_CAP = builder
                .comment("Highest full-draw damage in Vollständig, never below the Heilig Bogen's own max_damage.")
                .defineInRange("damage_cap", 55.0, 0.0, 10_000.0);
        VOLL_REIATSU_MULTIPLIER = builder
                .comment("How many times over a Quincy's reiatsu counts in the reiatsu difference in Vollständig.")
                .defineInRange("reiatsu_multiplier", 1.5, 1.0, 100.0);
        VOLL_UPKEEP_PER_SECOND = builder
                .comment("Reishi Vollständig drains each second.")
                .defineInRange("upkeep_per_second", 1.0, 0.0, 1_000.0);
        VOLL_FLIGHT_UPKEEP_PER_SECOND = builder
                .comment("Extra reishi Vollständig drains each second while flying.")
                .defineInRange("flight_upkeep_per_second", 1.5, 0.0, 1_000.0);
        VOLL_HALO_BREAK_FRACTION = builder
                .comment("Share of maximum health one hit must take to shatter the halo, ending Sklaverei for the rest of the form; a hit from above the brow shatters it too.")
                .defineInRange("halo_break_fraction", 0.3, 0.0, 1.0);
        builder.pop();

        builder.push("schrift");
        SCHRIFT_CHANGE_DAYS = builder
                .comment("Days a letter must settle in a soul before the emperor's cup gives it another.")
                .defineInRange("change_days", 3, 0, 1_000);
        ANTITHESIS_COST = builder
                .comment("The Antithesis: the share of all the reishi a soul can hold that a call takes.")
                .defineInRange("antithesis_cost", 0.2, 0.0, 1.0);
        ANTITHESIS_REST_SECONDS = builder
                .comment("Seconds The Antithesis rests after a call; a quarter less once it is mastered, as every letter.")
                .defineInRange("antithesis_rest_seconds", 35, 0, 3_600);
        ANTITHESIS_REMEMBERS_SECONDS = builder
                .comment("How many seconds back The Antithesis turns wounds round; half as long again in Vollständig.")
                .defineInRange("antithesis_remembers_seconds", 8.0, 0.5, 60.0);
        ANTITHESIS_MOST_SHARE = builder
                .comment("The most The Antithesis does to a foe with far more health than its bearer, for a whole life's wounds, as a multiple of a full-draw Heilig Pfeil.")
                .defineInRange("antithesis_most_share", 6.0, 0.0, 1_000.0);
        WIND_COST = builder
                .comment("The Wind: the share of all the reishi a soul can hold that a call takes.")
                .defineInRange("wind_cost", 0.25, 0.0, 1.0);
        WIND_REST_SECONDS = builder
                .comment("Seconds The Wind rests, from the call on.")
                .defineInRange("wind_rest_seconds", 45, 0, 3_600);
        WIND_SECONDS = builder
                .comment("Seconds whatever is meant for its bearer winds away from it; half as long again once it is mastered.")
                .defineInRange("wind_seconds", 5.0, 0.5, 60.0);
        WIND_MOST_SHARE = builder
                .comment("The most a blow that The Wind sends back in Vollständig does, as a multiple of a full-draw Heilig Pfeil.")
                .defineInRange("wind_most_share", 1.5, 0.0, 1_000.0);
        POWER_COST = builder
                .comment("The Power: the share of all the reishi a soul can hold that tearing out a boulder takes.")
                .defineInRange("power_cost", 0.15, 0.0, 1.0);
        POWER_REST_SECONDS = builder
                .comment("Seconds The Power rests after a boulder.")
                .defineInRange("power_rest_seconds", 20, 0, 3_600);
        POWER_SHARE = builder
                .comment("What a boulder does where it lands, as a multiple of a full-draw Heilig Pfeil. In Vollständig there are three.")
                .defineInRange("power_share", 2.5, 0.0, 1_000.0);
        POWER_BLOWS = builder
                .comment("How much harder the own blows of The Power's bearer land at all times: 0.3 is 30%, and 45% once it is mastered.")
                .defineInRange("power_blows", 0.3, 0.0, 100.0);
        GLUTTON_COST = builder
                .comment("The Glutton: the share of all the reishi a soul can hold that a bite takes.")
                .defineInRange("glutton_cost", 0.15, 0.0, 1.0);
        GLUTTON_REST_SECONDS = builder
                .comment("Seconds The Glutton rests after a bite; half of that once it has eaten someone whole.")
                .defineInRange("glutton_rest_seconds", 24, 0, 3_600);
        GLUTTON_SHARE = builder
                .comment("What its bite does, as a multiple of a full-draw Heilig Pfeil.")
                .defineInRange("glutton_share", 2.5, 0.0, 1_000.0);
        GLUTTON_MENDS = builder
                .comment("The share of the health it bites off that mends its bearer.")
                .defineInRange("glutton_mends", 0.2, 0.0, 1.0);
        GLUTTON_POWER_SECONDS = builder
                .comment("Seconds that whoever it eats whole gives its bearer strength, speed and a few more hearts.")
                .defineInRange("glutton_power_seconds", 30.0, 0.0, 3_600.0);
        ZOMBIE_COST = builder
                .comment("The Zombie: the share of all the reishi a soul can hold that a splash of blood takes.")
                .defineInRange("zombie_cost", 0.2, 0.0, 1.0);
        ZOMBIE_REST_SECONDS = builder
                .comment("Seconds The Zombie rests after a splash.")
                .defineInRange("zombie_rest_seconds", 20, 0, 3_600);
        ZOMBIE_SPLASH_SHARE = builder
                .comment("What the splash itself does, as a multiple of a full-draw Heilig Pfeil.")
                .defineInRange("zombie_splash_share", 1.0, 0.0, 1_000.0);
        ZOMBIE_BLOOD_SECONDS = builder
                .comment("Seconds the blood stays on whoever it met: who dies in that time gets up again.")
                .defineInRange("zombie_blood_seconds", 20.0, 0.5, 3_600.0);
        ZOMBIE_MOST = builder
                .comment("How many risen dead its bearer may have at once; twice as many raised in Vollständig. 0 raises none.")
                .defineInRange("zombie_most", 3, 0, 32);
        ZOMBIE_SECONDS = builder
                .comment("Seconds each of them fights for its bearer.")
                .defineInRange("zombie_seconds", 30.0, 1.0, 3_600.0);
        ZOMBIE_BLOW_SHARE = builder
                .comment("What a blow of theirs does, about one a second, as a multiple of a full-draw Heilig Pfeil.")
                .defineInRange("zombie_blow_share", 0.3, 0.0, 1_000.0);
        LOVE_COST = builder
                .comment("The Love: the share of all the reishi a soul can hold that a heart of light takes.")
                .defineInRange("love_cost", 0.18, 0.0, 1.0);
        LOVE_REST_SECONDS = builder
                .comment("Seconds The Love rests after a heart.")
                .defineInRange("love_rest_seconds", 16, 0, 3_600);
        LOVE_SHARE = builder
                .comment("What the heart itself does to whom it meets, as a multiple of a full-draw Heilig Pfeil.")
                .defineInRange("love_share", 1.0, 0.0, 1_000.0);
        LOVE_SECONDS = builder
                .comment("Seconds one is in love, up to half as long again with the letter mastered, cut by its reiatsu as a Bakudō's are; for twice as long it does not fall in love again.")
                .defineInRange("love_seconds", 20.0, 0.0, 3_600.0);
        LOVE_MOST = builder
                .comment("How many may be in love with one soul; twice as many struck in Vollständig. 0 for none.")
                .defineInRange("love_most", 2, 0, 32);
        LOVE_BLOW_SHARE = builder
                .comment("What a blow of one in love does, one a second, as a multiple of a full-draw Heilig Pfeil, besides its own strength.")
                .defineInRange("love_blow_share", 0.4, 0.0, 1_000.0);
        builder.pop();

        builder.push("sklaverei");
        SKLAVEREI_RADIUS = builder
                .comment("How far, in blocks, Sklaverei draws in the reishi around its user.")
                .defineInRange("radius", 8.0, 1.0, 32.0);
        SKLAVEREI_UPKEEP_PER_SECOND = builder
                .comment("Extra reishi Vollständig drains each second while Sklaverei runs.")
                .defineInRange("upkeep_per_second", 1.0, 0.0, 1_000.0);
        SKLAVEREI_HOLLOW_DAMAGE = builder
                .comment("Damage each Sklaverei pulse, twice a second, does to each Hollow in reach.")
                .defineInRange("hollow_damage", 2.0, 0.0, 1_000.0);
        SKLAVEREI_PLAYER_DRAIN = builder
                .comment("Most reishi, or else reiryoku, each pulse draws from each spiritually aware player in reach whom the user may harm.")
                .defineInRange("player_drain", 1.5, 0.0, 1_000.0);
        SKLAVEREI_PROJECTILE_GAIN = builder
                .comment("Reishi gained for each enemy Heilig Pfeil, Letzt Pfeil or Getsuga Tenshō Sklaverei unravels.")
                .defineInRange("projectile_gain", 1.5, 0.0, 1_000.0);
        SKLAVEREI_MAX_GAIN_PER_PULSE = builder
                .comment("Most reishi one Sklaverei pulse gains.")
                .defineInRange("max_gain_per_pulse", 3.0, 0.0, 1_000.0);
        SKLAVEREI_POISON_PER_HOLLOW = builder
                .comment("Hollow poison the user takes for each Hollow a pulse draws on.")
                .defineInRange("poison_per_hollow", 1.0, 0.0, 100.0);
        builder.pop();

        builder.push("npcs");
        ELDER_VISITS = builder
                .comment("Whether a Quincy Elder sometimes visits players with Quincy blood, to give lessons, teach Ransōtengai and bring a sealed power back.")
                .define("elder_visits", true);
        ELDER_COOLDOWN_MINUTES = builder
                .comment("Minutes that pass at least between two of the Elder's visits to the same soul. A new world has none until this has passed.")
                .defineInRange("elder_cooldown_minutes", 10, 1, 1_440);
        ELDER_LESSON_TRAINING = builder
                .comment("Quincy training each of the Elder's lessons gives.")
                .defineInRange("elder_lesson_training", 10, 0, 1_000);
        ELDER_MAX_LESSONS = builder
                .comment("How many lessons the Elder gives a soul in all, never more than one a day.")
                .defineInRange("elder_max_lessons", 12, 0, 1_000);
        ELDER_RESTORE_AFTER_TICKS = builder
                .comment("Ticks a Quincy's power must have been sealed before the Elder comes to bring it back.")
                .defineInRange("elder_restore_after_ticks", 24_000, 0, 10_000_000);
        ELDER_ARROW_DAMAGE = builder
                .comment("Damage of the Elder's Heilig Pfeil.")
                .defineInRange("elder_arrow_damage", 9.0, 0.0, 100.0);
        HUNTER_ENABLED = builder
                .comment("Whether a young Quincy Hunter sometimes turns up where a Garganta opens, or at a Hollow Bait, and challenges souls to a contest.")
                .define("hunter_enabled", true);
        HUNTER_CHANCE = builder
                .comment("Chance the Hunter follows a Garganta that opens near a soul of its own accord.")
                .defineInRange("hunter_chance", 0.1, 0.0, 1.0);
        HUNTER_GUARANTEE_KILLS = builder
                .comment("Hollows a soul must have purified or slain before the Hunter surely follows its next Garganta, until they have met.")
                .defineInRange("hunter_guarantee_kills", 10, 0, 10_000);
        HUNTER_COOLDOWN_MINUTES = builder
                .comment("Minutes that pass at least between two of the Hunter's arrivals near the same soul. A Hollow Bait ignores this.")
                .defineInRange("hunter_cooldown_minutes", 20, 0, 1_440);
        HUNTER_ARROW_DAMAGE = builder
                .comment("Damage of the Hunter's Heilig Pfeil.")
                .defineInRange("hunter_arrow_damage", 7.0, 0.0, 100.0);
        HUNTER_IN_BAIT_CHANCE = builder
                .comment("Chance the Hunter comes to fight a Hollow Bait's Hollows at its third wave.")
                .defineInRange("hunter_in_bait_chance", 0.25, 0.0, 1.0);
        HOLLOWS_HUNT_HUNTER = builder
                .comment("Whether Hollows hunt the Hunter as they hunt players. Nothing can hunt the Elder.")
                .define("hollows_hunt_hunter", true);
        builder.pop();

        builder.push("ransotengai");
        RANSOTENGAI_DRAIN_PERCENT = builder
                .comment("Share of maximum reiryoku Ransōtengai drains each second, in percent (2.5 = 2.5%).")
                .defineInRange("drain_percent_per_second", 2.5, 0.0, 100.0);
        RANSOTENGAI_MIN_REIRYOKU = builder
                .comment("Share of maximum reiryoku a soul needs to weave the threads.")
                .defineInRange("min_reiryoku_fraction", 0.2, 0.0, 1.0);
        RANSOTENGAI_FAILING_HEALTH = builder
                .comment("Share of maximum health at which a body counts as failing, so sneak and the Quincy Form key weave the threads. Slowness, mining fatigue, weakness and a Bakudō's bind or hold count as failing too.")
                .defineInRange("failing_health_fraction", 0.25, 0.0, 1.0);
        RANSOTENGAI_COOLDOWN_SECONDS = builder
                .comment("Seconds after the threads let go before they will hold again: after every collapse, and after logging out while woven (not after death, a change of game mode, the trial or a command).")
                .defineInRange("cooldown_seconds", 180, 0, 3_600);
        RANSOTENGAI_COLLAPSE_SECONDS = builder
                .comment("Seconds of Slowness and Weakness after the threads let go, as the body gives out.")
                .defineInRange("collapse_seconds", 10, 0, 600);
        RANSOTENGAI_TRIAL_SECONDS = builder
                .comment("Seconds the Elder's Ransōtengai trial stays open, and always at least 5 more than trial_hold_seconds.")
                .defineInRange("trial_seconds", 30, 5, 600);
        RANSOTENGAI_TRIAL_HOLD_SECONDS = builder
                .comment("Seconds the threads must hold unbroken in the trial for the art to be learned. In the trial they never run dry.")
                .defineInRange("trial_hold_seconds", 5, 1, 60);
        RANSOTENGAI_HYBRID_DRAIN = builder
                .comment("How many times over the drain costs a Quincy who also has a Shinigami's power.")
                .defineInRange("hybrid_drain_multiplier", 1.5, 0.0, 10.0);
        builder.pop();
        builder.pop();

        builder.push("soul_form");
        SOUL_FORM_ENABLED = builder
                .comment("Whether a living soul can leave its body. Off, one already out can still go back in.")
                .define("enabled", true);
        SOUL_FORM_BODY_CAN_DIE = builder
                .comment("Whether a body its soul has left can be hurt and killed. Its soul then becomes what death would"
                        + " make of it, at once and with all it carries: a Substitute a Shinigami, another a Plus. One"
                        + " that death would leave alive, as an awakened Quincy, dies. Off, only the void kills one.")
                .define("body_can_die", true);
        SOUL_FORM_REFILL_OUT = builder
                .comment("How many times as fast reiryoku refills for a living soul out of its body.")
                .defineInRange("refill_out", 1.25, 0.0, 10.0);
        SOUL_FORM_REFILL_GIGAI = builder
                .comment("How many times as fast reiryoku refills for a soul in a gigai.")
                .defineInRange("refill_gigai", 1.5, 0.0, 10.0);
        SOUL_FORM_BADGE_HOLLOWS = builder
                .comment("How many Hollows a Substitute purifies before it is given its badge.")
                .defineInRange("badge_hollows", 5, 0, 1000);
        SOUL_FORM_STRICT = builder
                .comment("Whether a Substitute's Shinigami arts answer it only out of its body: no Shikai, Kidō, Shunpo, mask,"
                        + " Jinzen, Konsō or Senkaimon in it. Its badge is then given at once, by Kisuke Urahara too.")
                .define("substitute_needs_soul_form", false);
        SOUL_FORM_KON_CHANCE = builder
                .comment("Chance that a Soul Candy holds Kon, the Mod Soul, who leaps about in the body and kicks small Hollows.")
                .defineInRange("kon_chance", 0.1, 0.0, 1.0);
        builder.pop();

        builder.push("fullbring");
        FULLBRING_BIRTH_CHANCE = builder
                .comment("Chance of the Fullbring birth trait, a mother who survived a Hollow before the soul was born,"
                        + " for a soul that lets fate decide or that RANDOM rolls for, whatever blood it got.")
                .defineInRange("birth_chance", 0.05, 0.0, 1.0);
        FULLBRING_DEATH_INTO_PLUS = builder
                .comment("Whether a soul born with the trait that dies lingers as a Plus like any aware Human, instead of"
                        + " waking alive. True can end the path at the first death: only the living have a Fullbring.")
                .define("death_into_plus", false);
        FULLBRING_BOND_MINUTES = builder
                .comment("Minutes a Fullbringer must hold or wear an object it cherishes before the bond is whole,"
                        + " which awakens its Fullbring.")
                .defineInRange("bond_minutes", 10, 1, 1440);
        FULLBRING_AWAKEN_GROWTH = builder
                .comment("Maximum reiryoku gained when a Fullbring awakens.")
                .defineInRange("awaken_growth", 10.0, 0.0, 10_000.0);
        FULLBRING_RELEASE_COST = builder
                .comment("Share of maximum reiryoku a Fullbring release costs up front.")
                .defineInRange("release_cost", 0.05, 0.0, 1.0);
        FULLBRING_RELEASE_DRAIN = builder
                .comment("Share of maximum reiryoku a released Fullbring drains each second.")
                .defineInRange("release_drain", 0.005, 0.0, 1.0);
        FULLBRING_WEAPON_DAMAGE = builder
                .comment("Attack damage a released weapon adds.")
                .defineInRange("weapon_damage", 5.0, 0.0, 100.0);
        FULLBRING_FOOTWEAR_SPEED = builder
                .comment("Share of base movement speed released boots add.")
                .defineInRange("footwear_speed", 0.4, 0.0, 5.0);
        FULLBRING_KEEPSAKE_ARMOR = builder
                .comment("Armour a released keepsake gives, like the cloak of Ichigo's first Fullbring.")
                .defineInRange("keepsake_armor", 6.0, 0.0, 30.0);
        BRINGER_LIGHT_DISTANCE = builder
                .comment("Blocks a Bringer Light step carries a Fullbringer along the ground.")
                .defineInRange("bringer_light_distance", 6.0, 1.0, 16.0);
        BRINGER_LIGHT_COST = builder
                .comment("Share of maximum reiryoku a Bringer Light step costs.")
                .defineInRange("bringer_light_cost", 0.03, 0.0, 1.0);
        BRINGER_LIGHT_COOLDOWN_TICKS = builder
                .comment("Ticks between Bringer Light steps.")
                .defineInRange("bringer_light_cooldown_ticks", 30, 5, 200);
        FULLBRING_COMPLETE_MASTERY = builder
                .comment("Mastery a Fullbringer needs for Complete Fullbring: one for each second its Fullbring is drawn out,"
                        + " and two for each Bringer Light step.")
                .defineInRange("complete_mastery", 900, 1, 100000);
        FULLBRING_COMPLETE_GROWTH = builder
                .comment("Maximum reiryoku gained on reaching Complete Fullbring.")
                .defineInRange("complete_growth", 20.0, 0.0, 10000.0);
        FULLBRING_COMPLETE_GIFT_FACTOR = builder
                .comment("How much stronger the gifts of a released object are in Complete Fullbring.")
                .defineInRange("complete_gift_factor", 1.5, 1.0, 5.0);
        FULLBRING_REGAINED_GIFT_FACTOR = builder
                .comment("How much stronger again they are for one who has won its Complete Fullbring back from Ginjō in Yukio's game.")
                .defineInRange("regained_gift_factor", 1.4, 1.0, 5.0);
        FULLBRING_REGAINED_DRAIN = builder
                .comment("How many times as fast a Fullbring won back drains.")
                .defineInRange("regained_drain", 0.5, 0.0, 1.0);
        builder.comment("The Fullbrings that Fullbringers make up themselves.").push("own");
        OWN_FULLBRINGS = builder.comment("Whether a Fullbringer may make one. Those made already stay as they are.")
                .define("enabled", true);
        OWN_FULLBRING_WAIT_MINUTES = builder.comment("Minutes until one may be given other powers again. Its name and its looks may change at any time.")
                .defineInRange("wait_minutes", 10, 0, 100_000);
        OWN_FULLBRING_STRENGTH = builder.comment("What its move and its element do is multiplied by this.")
                .defineInRange("strength", 1.0, 0.0, 100.0);
        builder.pop();
        builder.pop();

        builder.push("hollow_bait");
        BAIT_ENABLED = builder
                .comment("Whether Hollow Bait can be crushed to draw Hollows.")
                .define("enabled", true);
        BAIT_DURATION_MINUTES = builder
                .comment("Minutes a crushed bait draws Hollows, counting only the time its ground is loaded.")
                .defineInRange("duration_minutes", 20, 1, 120);
        BAIT_RADIUS = builder
                .comment("Radius of a bait site in blocks. Souls a little beyond it are hunted and see its bar too.")
                .defineInRange("radius", 64, 16, 128);
        BAIT_MAX_SITES = builder
                .comment("Most bait sites open at once in the world.")
                .defineInRange("max_sites", 4, 1, 16);
        BAIT_SITE_SPACING = builder
                .comment("No bait can be crushed this close, in blocks, to the centre of another.")
                .defineInRange("site_spacing", 128, 32, 512);
        BAIT_FINALE_ARRIVALS = builder
                .comment("Hollows that must come through before the sky above the bait cracks.")
                .defineInRange("arrivals_for_finale", 30, 5, 200);
        BAIT_FIRST_WAVE_SECONDS = builder
                .comment("Seconds after the crush before the first wave.")
                .defineInRange("first_wave_seconds", 10, 1, 300);
        BAIT_INTERVAL_START_SECONDS = builder
                .comment("Seconds between waves at first. The gap moves towards wave_interval_end_seconds as more Hollows arrive.")
                .defineInRange("wave_interval_start_seconds", 30, 5, 600);
        BAIT_INTERVAL_END_SECONDS = builder
                .comment("Seconds between waves just before the sky cracks. It may be longer than the first gap.")
                .defineInRange("wave_interval_end_seconds", 12, 5, 600);
        BAIT_MAX_ALIVE = builder
                .comment("Most of a site's Hollows about at once, counting those still to come through, while one soul is hunted.")
                .defineInRange("max_alive", 6, 1, 64);
        BAIT_ALIVE_PER_SOUL = builder
                .comment("More Hollows allowed about for each hunted soul past the first.")
                .defineInRange("max_alive_per_extra_soul", 2, 0, 16);
        BAIT_ALIVE_CAP = builder
                .comment("Most of a site's Hollows about at once, however many souls are hunted.")
                .defineInRange("max_alive_cap", 12, 1, 64);
        BAIT_LURE_START = builder
                .comment("Reiatsu the bait draws Hollows as at first, or the hunted soul's own when that is stronger.")
                .defineInRange("lure_reiatsu_start", 40.0, 0.0, 10_000.0);
        BAIT_LURE_GAIN = builder
                .comment("Reiatsu the lure gains by the time the sky cracks, so later waves bring stronger Hollows.")
                .defineInRange("lure_reiatsu_gain", 60.0, 0.0, 10_000.0);
        BAIT_FINALE_MIN_SECONDS = builder
                .comment("Fewest seconds the cracked sky holds open while the Hollows gather beneath it.")
                .defineInRange("finale_seconds_min", 15, 1, 120);
        BAIT_FINALE_MAX_SECONDS = builder
                .comment("Most seconds the cracked sky holds open.")
                .defineInRange("finale_seconds_max", 20, 1, 120);
        BAIT_ABANDON_MINUTES = builder
                .comment("Minutes a site can stay frozen, with its ground unloaded or no Hollows able to come, before it is given up (a contest is called off).")
                .defineInRange("abandon_minutes", 20, 1, 1_440);
        CONTEST_MINUTES = builder
                .comment("Minutes the Quincy Hunter's contest lasts: whoever destroys more Hollows in that time wins.")
                .defineInRange("contest_minutes", 6, 1, 60);
        builder.pop();

        builder.push("menos");
        MENOS_FINALE_GILLIAN_CHANCE = builder
                .comment("Chance that a Gillian pushes through the cracked sky at the end of a Hollow Bait.")
                .defineInRange("finale_gillian_chance", 1.0, 0.0, 1.0);
        MENOS_ARRIVAL_SHARE = builder
                .comment("Share of Garganta arrivals for strong souls that bring a Menos Grande instead.")
                .defineInRange("arrival_share", 0.05, 0.0, 1.0);
        MENOS_GILLIAN_MIN_REIATSU = builder
                .comment("Maximum reiryoku a soul needs before a Gillian may come for it.")
                .defineInRange("gillian_min_reiatsu", 300.0, 0.0, 10_000.0);
        MENOS_ADJUCHAS_MIN_REIATSU = builder
                .comment("Maximum reiryoku a soul needs before an Adjuchas pack may come for it.")
                .defineInRange("adjuchas_min_reiatsu", 500.0, 0.0, 10_000.0);
        MENOS_ADJUCHAS_SHARE = builder
                .comment("Share of Menos arrivals that are an Adjuchas pack, for souls strong enough.")
                .defineInRange("adjuchas_share", 0.35, 0.0, 1.0);
        MENOS_ADJUCHAS_PACK_SIZE = builder
                .comment("Adjuchas in a pack.")
                .defineInRange("adjuchas_pack_size", 2, 1, 6);
        MENOS_ADJUCHAS_EXTRA_AT_REIATSU = builder
                .comment("Maximum reiryoku at which a pack brings one Adjuchas more.")
                .defineInRange("adjuchas_extra_at_reiatsu", 800.0, 0.0, 10_000.0);
        MENOS_MAX_ALIVE = builder
                .comment("Most Menos alive at once outside Hueco Mundo; Hueco Mundo, counted apart, holds as many of its"
                        + " own. 0 brings none.")
                .defineInRange("max_alive", 4, 0, 32);
        MENOS_SPACING = builder
                .comment("No Menos comes within this many blocks of another.")
                .defineInRange("spacing", 128, 16, 512);
        MENOS_LIFETIME_MINUTES = builder
                .comment("Minutes a Menos stays before it goes back through a tear.")
                .defineInRange("lifetime_minutes", 6, 1, 60);
        GILLIAN_RETREAT_HEALTH = builder
                .comment("Share of its health at which a beaten Gillian pulls back into the sky.")
                .defineInRange("gillian_retreat_health", 0.25, 0.0, 1.0);
        GILLIAN_FEED_INTERVAL_SECONDS = builder
                .comment("Seconds between the Hollows a Gillian draws up to its mouth.")
                .defineInRange("gillian_feed_interval_seconds", 5, 1, 120);
        GILLIAN_FEED_REACH = builder
                .comment("How far, in blocks, a Gillian reaches for a Hollow to eat.")
                .defineInRange("gillian_feed_reach", 10.0, 2.0, 24.0);
        GILLIAN_TRAMPLES_LEAVES = builder
                .comment("Whether a blocked Gillian tramples through leaves (mob griefing must allow it too).")
                .define("gillian_tramples_leaves", true);
        ADJUCHAS_HUNGER_HEALTH = builder
                .comment("Share of its health below which an Adjuchas hunts weaker Hollows to eat.")
                .defineInRange("adjuchas_hunger_health", 0.6, 0.0, 1.0);
        CERO_BREAKS_BLOCKS = builder
                .comment("Whether a Cero blasts soft blocks where it strikes (mob griefing must allow it too).")
                .define("cero_breaks_blocks", true);
        CERO_MAX_HARDNESS = builder
                .comment("Hardest block a Cero can blast away.")
                .defineInRange("cero_max_hardness", 0.8, 0.0, 50.0);
        CERO_BLAST_SHARE = builder
                .comment("Share of a Cero's damage dealt around where it strikes a block.")
                .defineInRange("cero_blast_share", 0.5, 0.0, 1.0);

        builder.push("gillian_cero");
        GILLIAN_CERO_DAMAGE = builder
                .comment("Damage of the beam on Normal, before the hollows damage multiplier.")
                .defineInRange("damage", 18.0, 0.0, 200.0);
        GILLIAN_CERO_CHARGE_TICKS = builder
                .comment("Ticks the Cero gathers before it fires.")
                .defineInRange("charge_ticks", 50, 5, 200);
        GILLIAN_CERO_AIM_LOCK_TICKS = builder
                .comment("Ticks before firing that the aim stops following the prey.")
                .defineInRange("aim_lock_ticks", 12, 0, 200);
        GILLIAN_CERO_RANGE = builder
                .comment("Blocks the beam reaches.")
                .defineInRange("range", 48.0, 4.0, 96.0);
        GILLIAN_CERO_MIN_RANGE = builder
                .comment("Closest, in blocks, the prey may be.")
                .defineInRange("min_range", 6.0, 0.0, 32.0);
        GILLIAN_CERO_RADIUS = builder
                .comment("Half-width of the beam in blocks.")
                .defineInRange("radius", 1.4, 0.1, 4.0);
        GILLIAN_CERO_BLAST_RADIUS = builder
                .comment("Radius of the blast where it strikes a block.")
                .defineInRange("blast_radius", 2.5, 0.0, 8.0);
        GILLIAN_CERO_MAX_BLOCKS = builder
                .comment("Most blocks one blast can break.")
                .defineInRange("max_blocks", 16, 0, 64);
        GILLIAN_CERO_COOLDOWN_SECONDS = builder
                .comment("Seconds between one Cero and the next.")
                .defineInRange("cooldown_seconds", 8, 1, 120);
        GILLIAN_CERO_KNOCKBACK = builder
                .comment("Extra knockback along the beam.")
                .defineInRange("knockback", 1.2, 0.0, 5.0);
        builder.pop();

        builder.push("adjuchas_cero");
        ADJUCHAS_CERO_DAMAGE = builder
                .comment("Damage of the beam on Normal, before the hollows damage multiplier.")
                .defineInRange("damage", 10.0, 0.0, 200.0);
        ADJUCHAS_CERO_CHARGE_TICKS = builder
                .comment("Ticks the Cero gathers before it fires.")
                .defineInRange("charge_ticks", 25, 5, 200);
        ADJUCHAS_CERO_AIM_LOCK_TICKS = builder
                .comment("Ticks before firing that the aim stops following the prey.")
                .defineInRange("aim_lock_ticks", 6, 0, 200);
        ADJUCHAS_CERO_RANGE = builder
                .comment("Blocks the beam reaches.")
                .defineInRange("range", 32.0, 4.0, 96.0);
        ADJUCHAS_CERO_MIN_RANGE = builder
                .comment("Closest, in blocks, the prey may be.")
                .defineInRange("min_range", 4.0, 0.0, 32.0);
        ADJUCHAS_CERO_RADIUS = builder
                .comment("Half-width of the beam in blocks.")
                .defineInRange("radius", 0.8, 0.1, 4.0);
        ADJUCHAS_CERO_BLAST_RADIUS = builder
                .comment("Radius of the blast where it strikes a block.")
                .defineInRange("blast_radius", 1.5, 0.0, 8.0);
        ADJUCHAS_CERO_MAX_BLOCKS = builder
                .comment("Most blocks one blast can break.")
                .defineInRange("max_blocks", 6, 0, 64);
        ADJUCHAS_CERO_COOLDOWN_SECONDS = builder
                .comment("Seconds between one Cero and the next.")
                .defineInRange("cooldown_seconds", 6, 1, 120);
        ADJUCHAS_CERO_KNOCKBACK = builder
                .comment("Extra knockback along the beam.")
                .defineInRange("knockback", 0.6, 0.0, 5.0);
        builder.pop();

        builder.push("negacion");
        NEGACION_MOB_RESCUE = builder
                .comment("Whether a Gillian calls down Negación, the pillar of light, on a beaten Hollow ally to lift it"
                        + " away.")
                .define("mob_rescue", true);
        NEGACION_MOB_INTERVAL_SECONDS = builder
                .comment("Seconds between a Gillian's looks for an ally to rescue.")
                .defineInRange("mob_interval_seconds", 2, 1, 60);
        NEGACION_MOB_CHANCE = builder
                .comment("Chance that a look which finds a beaten ally calls the light down: 0.5 is half the time.")
                .defineInRange("mob_chance", 0.5, 0.0, 1.0);
        NEGACION_MOB_COOLDOWN_SECONDS = builder
                .comment("Seconds before the same Gillian calls down Negación again.")
                .defineInRange("mob_cooldown_seconds", 20, 1, 600);
        NEGACION_MOB_REACH = builder
                .comment("Blocks across that a Gillian looks for an ally to rescue (it always looks 32 up or down).")
                .defineInRange("mob_reach", 24.0, 4.0, 64.0);
        NEGACION_RESCUE_HEALTH = builder
                .comment("Share of its maximum health at or below which a Hollow ally, just hurt by something that is not"
                        + " a Hollow, is rescued.")
                .defineInRange("rescue_health", 0.25, 0.01, 1.0);
        NEGACION_PLAYER_CAST = builder
                .comment("Whether a Gillian player can call down Negación on a comrade with the Technique key.")
                .define("player_cast", true);
        NEGACION_PLAYER_RANGE = builder
                .comment("Blocks a Gillian player's aim reaches for the comrade to lift.")
                .defineInRange("player_range", 32.0, 4.0, 64.0);
        NEGACION_PLAYER_COST_FRACTION = builder
                .comment("Share of maximum reiryoku a Gillian player's Negación costs: 0.15 is 60 at 400.")
                .defineInRange("player_cost_fraction", 0.15, 0.0, 1.0);
        NEGACION_PLAYER_MIN_COST = builder
                .comment("Least reiryoku a Gillian player's Negación costs.")
                .defineInRange("player_min_cost", 10.0, 0.0, 10_000.0);
        NEGACION_PLAYER_COOLDOWN_SECONDS = builder
                .comment("Seconds between one Negación of a Gillian player and the next.")
                .defineInRange("player_cooldown_seconds", 20, 1, 600);
        NEGACION_OFFER_SECONDS = builder
                .comment("Seconds a player has to use the light offered to it before it fades. A player is never taken"
                        + " unwilling.")
                .defineInRange("offer_seconds", 10, 2, 60);
        NEGACION_HOLD_SECONDS = builder
                .comment("Seconds the light rises with what it holds before it carries it off into the Garganta.")
                .defineInRange("hold_seconds", 5, 1, 30);
        NEGACION_RISE_SPEED = builder
                .comment("Blocks a second the light rises; a roof, the build height or unloaded ground stops it sooner.")
                .defineInRange("rise_speed", 1.6, 0.2, 8.0);
        NEGACION_PLAYER_TO_RESPAWN = builder
                .comment("Whether a carried player is set down at its respawn point, when that is in the same world;"
                        + " otherwise, and when this is off, where the light found it.")
                .define("player_to_respawn", true);
        NEGACION_FALL_GUARD_SECONDS = builder
                .comment("Seconds of Slow Falling a player keeps after leaving the light, so the drop cannot hurt it.")
                .defineInRange("fall_guard_seconds", 5, 0, 30);
        builder.pop();
        builder.pop();

        builder.push("hollow_evolution");
        GILLIAN_SOULS = builder
                .comment("Souls a Hollow player must hold within to become a Gillian.")
                .defineInRange("gillian_souls", 100, 0, 100_000);
        GILLIAN_HOLLOWS = builder
                .comment("Hollow mobs a Hollow player must have devoured in its life to become a Gillian.")
                .defineInRange("gillian_hollows", 20, 0, 10_000);
        ADJUCHAS_HOLLOWS = builder
                .comment("Hollows (mobs, Menos or Hollow players) a Gillian must devour to become an Adjuchas. Under SOFT"
                        + " regression, a Gillian that has sunk back needs this many more for each time it did.")
                .defineInRange("adjuchas_hollows", 30, 0, 10_000);
        ADJUCHAS_MENOS = builder
                .comment("How many of those must be Menos, a Gillian or an Adjuchas.")
                .defineInRange("adjuchas_menos", 2, 0, 100);
        VASTO_HOLLOWS = builder
                .comment("Hollows (mobs, Menos or Hollow players) an Adjuchas must devour to become a Vasto Lorde, if it is"
                        + " destined to.")
                .defineInRange("vasto_hollows", 40, 0, 10_000);
        VASTO_ADJUCHAS = builder
                .comment("How many of those must be Adjuchas.")
                .defineInRange("vasto_adjuchas", 3, 0, 100);
        VASTO_DESTINED_SHARE = builder
                .comment("Share of souls destined to become a Vasto Lorde, fixed for each player in each world. 1 makes every"
                        + " Adjuchas destined; about 0.25 keeps them as rare as in canon.")
                .defineInRange("vasto_destined_share", 1.0, 0.0, 1.0);
        VASTO_MAX = builder
                .comment("Most Vasto Lorde the server holds by devouring, counting those offline. 0 allows none. Commands"
                        + " ignore it.")
                .defineInRange("vasto_max", 10, 0, 100);
        ADJUCHAS_REGRESSION = builder
                .comment("What an Adjuchas risks when it goes without devouring a Hollow: SOFT, it sinks back into a Gillian"
                        + " and may rise again for more Hollows; CANON, it sinks back for good; OFF, nothing. The clock runs"
                        + " only where Hollows come for it: in the Overworld, off Peaceful, with mob spawning and Garganta"
                        + " arrivals on, or on Hueco Mundo's dunes and in its Forest of Menos while its own Hollows spawn"
                        + " there.")
                .defineEnum("regression", HollowTier.Regression.SOFT);
        REGRESS_MINUTES = builder
                .comment("Minutes of play without devouring a Hollow before an Adjuchas sinks back into a Gillian.")
                .defineInRange("regress_minutes", 30, 1, 600);
        GILLIAN_MINDLESS = builder
                .comment("Whether a Gillian is too mindless to use items, place blocks or deal with creatures (a bare hand"
                        + " still opens doors and chests).")
                .define("gillian_mindless", true);
        MENOS_RIVAL_SHARE = builder
                .comment("Share of the Garganta arrivals for a Menos Hollow player that bring a Menos Grande, at any"
                        + " reiatsu.")
                .defineInRange("menos_rival_share", 0.3, 0.0, 1.0);
        CERO_MIN_CHARGE = builder
                .comment("Share of its gather a player's Cero needs to fire when the key is let go. Less fizzles out.")
                .defineInRange("cero_min_charge", 0.5, 0.05, 1.0);
        CERO_COST_FRACTION = builder
                .comment("Share of maximum reiryoku a player's Cero costs when it fires.")
                .defineInRange("cero_cost_fraction", 0.12, 0.0, 1.0);
        CERO_MIN_COST = builder
                .comment("Least reiryoku a player's Cero costs.")
                .defineInRange("cero_min_cost", 5.0, 0.0, 10_000.0);
        CERO_COOLDOWN_SECONDS = builder
                .comment("Seconds between one Cero a player fires and the next.")
                .defineInRange("cero_cooldown_seconds", 4, 0, 120);
        CERO_DAMAGE_PER_ROOT_REIRYOKU = builder
                .comment("Damage a player's Cero gains for each square root of maximum reiryoku.")
                .defineInRange("cero_damage_per_root_reiryoku", 0.6, 0.0, 10.0);
        CERO_MAX_DAMAGE = builder
                .comment("Most damage a player's Cero deals.")
                .defineInRange("cero_max_damage", 80.0, 0.0, 1_000.0);
        CERO_RANGE = builder
                .comment("Blocks a player's Cero reaches.")
                .defineInRange("cero_range", 48.0, 4.0, 96.0);
        GILLIAN_FORM = form(builder, "gillian", "a Gillian", 6.0, 60.0, 0.7, 1.5, 1.0, 4.0, 1.0, 1.4, 0.2, 10.0, 50, 1.4);
        ADJUCHAS_FORM = form(builder, "adjuchas", "an Adjuchas", 1.5, 40.0, 1.3, 1.3, 2.0, 6.0, 1.5, 0.4, 0.4, 12.0, 25, 0.8);
        VASTO_LORDE_FORM = form(builder, "vasto_lorde", "a Vasto Lorde", 1.0, 60.0, 1.2, 1.6, 2.5, 10.0, 2.0, 0.0, 0.65, 16.0,
                15, 1.0);
        builder.pop();

        builder.push("bosses");
        SINNER_SHARE = builder
                .comment("Share of the lesser Hollows that were sinners in life, whom the Gate of Hell takes when"
                        + " a zanpakutō cuts them down. Never a Menos, a Vasto Lorde, Runuganga, Fishbone D or Grand"
                        + " Fisher; every Shrieker is one, whatever this says.")
                .defineInRange("sinner_share", 0.0, 0.0, 1.0);
        builder.push("shrieker");
        SHRIEKER_HEALTH = builder
                .comment("A Shrieker's health on Normal, before the hollows health multiplier. Easy takes some away.")
                .defineInRange("health", 120.0, 1.0, 10_000.0);
        SHRIEKER_DAMAGE = builder
                .comment("Damage of a Shrieker's swoop on Normal, before the hollows damage multiplier.")
                .defineInRange("damage", 7.0, 0.0, 200.0);
        SHRIEKER_LEECHES = builder
                .comment("Leeches a Shrieker carries in all. It looses a few at a time and hides how many it still holds.")
                .defineInRange("leeches", 6, 0, 32);
        SHRIEKER_LEECHES_AT_ONCE = builder
                .comment("Leeches a Shrieker looses at once; it looses more only a while after those are spent.")
                .defineInRange("leeches_at_once", 3, 1, 4);
        SHRIEKER_LEECH_DAMAGE = builder
                .comment("Damage of one leech's burst on Normal, before the hollows damage multiplier. Bursts add up.")
                .defineInRange("leech_damage", 4.0, 0.0, 200.0);
        SHRIEKER_HEAD_DAMAGE = builder
                .comment("Damage a Shrieker takes when one of its own leeches bursts by its head.")
                .defineInRange("head_damage", 20.0, 0.0, 1_000.0);
        SHRIEKER_RETURN_DAYS = builder
                .comment("Game days, of twenty minutes whether anyone sleeps or not, before a Shrieker may come again"
                        + " after one dies, killed or purified alike. 0 lets the next come at once.")
                .defineInRange("return_days", 3, 0, 365);
        SHRIEKER_MIN_MAX_REIRYOKU = builder
                .comment("Maximum reiryoku a soul needs before a Shrieker may come for it by itself, at night, in place of"
                        + " a Garganta's Hollows.")
                .defineInRange("min_max_reiryoku", 200.0, 0.0, 10_000.0);
        SHRIEKER_ARRIVAL_SHARE = builder
                .comment("Share of the Garganta arrivals at night, for a soul strong enough that is no Hollow, that bring a"
                        + " Shrieker instead, while none is about and its days away are over. 0 brings none by itself.")
                .defineInRange("arrival_share", 0.1, 0.0, 1.0);
        builder.pop();
        builder.push("grand_fisher");
        GRAND_FISHER_HEALTH = builder
                .comment("Grand Fisher's health on Normal, before the hollows health multiplier. Easy takes some away.")
                .defineInRange("health", 180.0, 1.0, 10_000.0);
        GRAND_FISHER_DAMAGE = builder
                .comment("Damage of Grand Fisher's blow on Normal, before the hollows damage multiplier.")
                .defineInRange("damage", 8.0, 0.0, 200.0);
        GRAND_FISHER_RETURN_DAYS = builder
                .comment("Game days, of twenty minutes whether anyone sleeps or not, before Grand Fisher may come again"
                        + " after it dies, killed or purified alike. 0 lets it come again at once.")
                .defineInRange("return_days", 7, 0, 365);
        GRAND_FISHER_LURE_REACH = builder
                .comment("How far Grand Fisher's lure may stray from its brow, in blocks, before its stalk draws it back."
                        + " Pulled half as far again, the stalk tears. At least 8: her head stands 3 below the brow, and a"
                        + " body that bursts out of the ground up to 6 above her and 6 off must not tear it at once.")
                .defineInRange("lure_reach", 12.0, 8.0, 64.0);
        GRAND_FISHER_LURE_FADE_SECONDS = builder
                .comment("Seconds a lure cut off from its stalk lies before it fades away.")
                .defineInRange("lure_fade_seconds", 20, 1, 600);
        GRAND_FISHER_LURE_HEALTH = builder
                .comment("The health of Grand Fisher's lure. A blade's blow cuts her from her stalk and does her no harm;"
                        + " every other blow hurts her, as a blade does once she is cut off.")
                .defineInRange("lure_health", 15.0, 1.0, 1_000.0);
        GRAND_FISHER_FLOOR_SHARE = builder
                .comment("The share of its health at which Grand Fisher escapes into its lure while one of its lures lives,"
                        + " on her stalk or cut off: no blow but /kill or the void takes it lower then. With none left it"
                        + " dies as any Hollow. 0 never lets it escape.")
                .defineInRange("floor_share", 0.1, 0.0, 0.9);
        GRAND_FISHER_ESCAPE_DAYS = builder
                .comment("Game days, of twenty minutes whether anyone sleeps or not, before Grand Fisher may come again"
                        + " after it escapes into its lure. 0 lets it come again once she has faded.")
                .defineInRange("escape_days", 1, 0, 365);
        GRAND_FISHER_AMBUSH_CHANCE = builder
                .comment("The chance each minute that Grand Fisher lays its lure for one of the souls it hunts in the"
                        + " Overworld, once it may come again and none is about. Never on Peaceful or with mob spawning off."
                        + " 0 stops it coming by itself.")
                .defineInRange("ambush_chance", 0.05, 0.0, 1.0);
        GRAND_FISHER_RAIN_WEIGHT = builder
                .comment("How many times likelier its ambush is when it rains on the soul it hunts.")
                .defineInRange("rain_weight", 3.0, 1.0, 20.0);
        GRAND_FISHER_AMBUSH_MIN_REIRYOKU = builder
                .comment("The least maximum reiryoku of a soul Grand Fisher hunts: it preys on the spiritually gifted."
                        + " Only souls who see spirits, playing by survival's rules, and no Arrancar.")
                .defineInRange("ambush_min_reiryoku", 100.0, 0.0, 10_000.0);
        GRAND_FISHER_LURE_WAIT_SECONDS = builder
                .comment("Seconds a lure laid alone waits for her prey to come near or strike her before she fades and"
                        + " nothing came.")
                .defineInRange("lure_wait_seconds", 300, 10, 3_600);
        builder.pop();
        builder.push("vasto_lorde");
        VASTO_LORDE_HEALTH = builder
                .comment("A Vasto Lorde's health on Normal, before the hollows health multiplier. Easy takes some away.")
                .defineInRange("health", 400.0, 1.0, 10_000.0);
        VASTO_LORDE_DAMAGE = builder
                .comment("Damage of a Vasto Lorde's blow on Normal, before the hollows damage multiplier.")
                .defineInRange("damage", 16.0, 0.0, 200.0);
        VASTO_LORDE_MIN_RADIUS = builder
                .comment("The least distance in blocks from Hueco Mundo's centre at which a Vasto Lorde comes by itself,"
                        + " out on the dunes and never in the Forest of Menos under them. At least 232, where the dunes"
                        + " begin in full past Las Noches' grounds. Commands ignore it.")
                .defineInRange("min_radius", 1_000, 232, 100_000);
        VASTO_LORDE_MAX_ALIVE = builder
                .comment("Another Vasto Lorde comes by itself only while fewer than this many, however they came, are"
                        + " alive in Hueco Mundo's loaded chunks, counted apart from the Menos and from the players who"
                        + " became Vasto Lorde (vasto_max). 0 lets none come by itself. Commands ignore it.")
                .defineInRange("max_alive", 2, 0, 16);
        VASTO_LORDE_LOOK_SECONDS = builder
                .comment("Seconds between Hueco Mundo's looks for a Vasto Lorde to come by itself, while any soul is there.")
                .defineInRange("look_seconds", 60, 10, 3_600);
        VASTO_LORDE_CHANCE = builder
                .comment("The chance on each look that a Vasto Lorde comes by itself, 24 to 48 blocks from one of the souls"
                        + " at least min_radius out on the dunes who see spirits and play by survival's rules, Hollows and"
                        + " Arrancar too, while fewer than max_alive live there. Never on Peaceful or with mob spawning"
                        + " off. 0 stops them coming by themselves.")
                .defineInRange("chance", 0.1, 0.0, 1.0);
        VASTO_LORDE_CERO_DAMAGE = builder
                .comment("Damage of a Vasto Lorde's Cero on Normal, before the hollows damage multiplier. It gathers and"
                        + " reaches as a Vasto Lorde player's does ([hollow_evolution.vasto_lorde] cero_charge_ticks,"
                        + " [hollow_evolution] cero_range), breaking soft blocks only where [menos] cero_breaks_blocks and"
                        + " mob griefing allow.")
                .defineInRange("cero_damage", 20.0, 0.0, 200.0);
        VASTO_LORDE_CERO_COOLDOWN_SECONDS = builder
                .comment("Seconds between a Vasto Lorde's Cero and its next, and up to a second more at random.")
                .defineInRange("cero_cooldown_seconds", 5, 1, 120);
        VASTO_LORDE_DASH_BLOCKS = builder
                .comment("The furthest a Vasto Lorde rushes along the ground at prey in sight too far for its blow, landing"
                        + " two blocks short of it; never into a wall, off a ledge or into the void.")
                .defineInRange("dash_blocks", 12.0, 2.0, 16.0);
        VASTO_LORDE_DASH_COOLDOWN_SECONDS = builder
                .comment("Seconds between a Vasto Lorde's rush and its next.")
                .defineInRange("dash_cooldown_seconds", 3, 1, 60);
        VASTO_LORDE_PRESENCE_RADIUS = builder
                .comment("Blocks out to which a Vasto Lorde's presence weighs on every creature each second, as a released"
                        + " soul of its reiatsu would, Menos and bosses too. 0 turns it off.")
                .defineInRange("presence_radius", 12.0, 0.0, 24.0);
        VASTO_LORDE_PRESENCE_HARM = builder
                .comment("Health its presence withers each second from the small Hollows and the Pluses it weighs on"
                        + " hardest, never a named or tamed one, a Menos, a boss or a player, and never in Peaceful. At 0 it"
                        + " only weighs.")
                .defineInRange("presence_harm", 2.0, 0.0, 20.0);
        VASTO_LORDE_HIDE_SHARE = builder
                .comment("Most of a blow a Vasto Lorde's hard hide turns aside, as an Arrancar's Hierro does: all of it"
                        + " against an attacker no stronger than it, none against one [arrancar.hierro] pierce_ratio times as"
                        + " strong. It is weighed against its armour and the reiatsu difference, never on top of them: a blow"
                        + " lands as the hide leaves it, or as they do when they take more. 0 turns it off.")
                .defineInRange("hide_share", 0.35, 0.0, 0.95);
        VASTO_LORDE_REGEN_PER_SECOND = builder
                .comment("Health a Vasto Lorde heals each second, on top of every Hollow's, once nothing has hurt it for"
                        + " regen_delay_seconds. A fresh crack in its mask holds it back as it holds back every Hollow's. 0"
                        + " stops it.")
                .defineInRange("regen_per_second", 4.0, 0.0, 50.0);
        VASTO_LORDE_REGEN_DELAY_SECONDS = builder
                .comment("Seconds nothing must hurt a Vasto Lorde before its own healing starts.")
                .defineInRange("regen_delay_seconds", 3, 0, 60);
        VASTO_LORDE_DEVOUR_COUNT = builder
                .comment("How many Hollows a Vasto Lorde counts for toward the next form of a Gillian or an Adjuchas player"
                        + " that devours it, never as a Menos; a plain Hollow counts it once, as any meal. The soul still"
                        + " rises one form at a time, and only where the server has room.")
                .defineInRange("devour_count", 10, 1, 40);
        builder.pop();
        builder.push("runuganga");
        RUNUGANGA_HEALTH = builder
                .comment("Runuganga's health on Normal, before the hollows health multiplier. Easy takes some away.")
                .defineInRange("health", 300.0, 1.0, 10_000.0);
        RUNUGANGA_DAMAGE = builder
                .comment("Damage of Runuganga's blow on Normal, before the hollows damage multiplier.")
                .defineInRange("damage", 12.0, 0.0, 200.0);
        RUNUGANGA_REFORM_SECONDS = builder
                .comment("Seconds Runuganga lies as sand once a blow has brought him to his last health, harmed only by"
                        + " /kill and the void while he is dry, before he rises again; soaked, he is struck as sand and"
                        + " does not rise.")
                .defineInRange("reform_seconds", 5, 1, 600);
        RUNUGANGA_REFORM_SHARE = builder
                .comment("The share of his health Runuganga rises out of the sand with, or what he has if that is more.")
                .defineInRange("reform_share", 0.5, 0.05, 1.0);
        RUNUGANGA_RETURN_DAYS = builder
                .comment("Game days, of twenty minutes whether anyone sleeps or not, before Runuganga may rise again after"
                        + " he dies; sinking back into the sand when no one is left on his ground keeps him away only a"
                        + " minute. 0 lets him rise again at once.")
                .defineInRange("return_days", 3, 0, 365);
        RUNUGANGA_LANDING_GRACE_SECONDS = builder
                .comment("Seconds after a Garganta sets a soul down in Hueco Mundo in which Runuganga neither rises for it"
                        + " nor sets out against it unless it strikes him, so a newcomer may find its feet. Landing again"
                        + " in that time does not lengthen it. 0 gives none.")
                .defineInRange("landing_grace_seconds", 30, 0, 600);
        RUNUGANGA_SOAK_SECONDS = builder
                .comment("Seconds water keeps Runuganga soaked after it last reaches him. Soaked he has no last health to"
                        + " slump at, takes soaked_harm times a blow's harm, can be struck even as sand and does not rise"
                        + " from it, so a blow ends him.")
                .defineInRange("soak_seconds", 10, 1, 120);
        RUNUGANGA_SOAKED_HARM = builder
                .comment("How many times a blow's harm Runuganga takes while he is soaked.")
                .defineInRange("soaked_harm", 2.0, 1.0, 10.0);
        RUNUGANGA_PIT_RADIUS = builder
                .comment("Blocks across Runuganga's antlion pit reaches: he opens it under an intruder he is set on, out"
                        + " of reach of his blow and within this, and it draws every intruder on his ground past his reach"
                        + " (5 blocks), within this and within 4 blocks of his height.")
                .defineInRange("pit_radius", 12.0, 6.0, 48.0);
        RUNUGANGA_PIT_SECONDS = builder
                .comment("Seconds Runuganga's pit stays open; twice a second it draws the intruders in it toward him and"
                        + " slows them.")
                .defineInRange("pit_seconds", 4, 1, 30);
        RUNUGANGA_PIT_PULL = builder
                .comment("How hard each draw of Runuganga's pit pulls, in blocks a tick before the soul's own footing"
                        + " slows it. 0 slows without pulling.")
                .defineInRange("pit_pull", 0.3, 0.0, 1.0);
        RUNUGANGA_PIT_COOLDOWN_SECONDS = builder
                .comment("Seconds from one opening of Runuganga's pit to the next, at the soonest.")
                .defineInRange("pit_cooldown_seconds", 15, 1, 600);
        builder.pop();
        builder.push("espada");
        GRIMMJOW_HEALTH = builder
                .comment("Grimmjow's health, sealed and released alike (2 is a heart): brought to half of it, he releases"
                        + " his Resurrección and is healed in full. Difficulty does not change it, as for every Arrancar"
                        + " NPC; the rest of his body is a Privaron Espada's (arrancar.npc.privaron).")
                .defineInRange("grimmjow_health", 400.0, 1.0, 1024.0);
        GRIMMJOW_RETURN_DAYS = builder
                .comment("Game days, of twenty minutes whether anyone sleeps or not, before Grimmjow stands at his post again"
                        + " once he is beaten and lifted away, or killed by a command. 0 sets him there again at once.")
                .defineInRange("grimmjow_return_days", 3, 0, 365);
        GRIMMJOW_CATCH_CHANCE = builder
                .comment("The chance that Grimmjow catches a soul's full swing of a blade bare-handed as it strikes him from"
                        + " in front: the blow does nothing and its soul is thrown back. His hand is then not ready for 3"
                        + " seconds, and he never catches a stronger soul's blade, nor once released. 0 turns his catch off.")
                .defineInRange("grimmjow_catch_chance", 0.25, 0.0, 1.0);
        GRIMMJOW_GARRA_SECONDS = builder
                .comment("Seconds from one Garra de la Pantera of Grimmjow's, once released, to the soonest next:"
                        + " four darts loosed from his forearm blades at a foe 3 to 20 blocks off. His blades grow back"
                        + " in half this time.")
                .defineInRange("grimmjow_garra_seconds", 12, 1, 600);
        GRIMMJOW_GARRA_DAMAGE = builder
                .comment("The damage each dart of Grimmjow's Garra de la Pantera deals the creature it strikes, more or"
                        + " less by difficulty against a player (2 is a heart); every dart of a volley lands.")
                .defineInRange("grimmjow_garra_damage", 4.0, 0.0, 100.0);
        GRIMMJOW_DESGARRON_SECONDS = builder
                .comment("Seconds from one Desgarrón of Grimmjow's, once released, to the soonest next: at a foe"
                        + " within 4 blocks, ten claws raked across the 150 degrees before him, 6 blocks out.")
                .defineInRange("grimmjow_desgarron_seconds", 20, 1, 600);
        GRIMMJOW_DESGARRON_WIND_UP_TICKS = builder
                .comment("Ticks Grimmjow's hands stay raised, rooted, before his Desgarrón rakes; 30 is 1.5 seconds.")
                .defineInRange("grimmjow_desgarron_wind_up_ticks", 30, 1, 100);
        GRIMMJOW_DESGARRON_DAMAGE = builder
                .comment("Damage Grimmjow's Desgarrón deals each creature in its arc, once for all ten claws: 2 is a heart.")
                .defineInRange("grimmjow_desgarron_damage", 14.0, 0.0, 200.0);
        AARONIERO_HEALTH = builder
                .comment("Aaroniero's health (2 is a heart), sealed and again released: no blow takes him below half of it"
                        + " sealed, where he releases Glotonería and is healed whole, nor below a tenth released, where he"
                        + " falls. Difficulty does not change it, and the rest of his body is a Privaron Espada's"
                        + " (arrancar.npc.privaron), as Grimmjow's.")
                .defineInRange("aaroniero_health", 370.0, 1.0, 1024.0);
        AARONIERO_RETURN_DAYS = builder
                .comment("Game days before Aaroniero stands at his post again once he is beaten and lifted away, or killed"
                        + " by a command, counted as Grimmjow's. 0 sets him there again at once.")
                .defineInRange("aaroniero_return_days", 3, 0, 365);
        AARONIERO_BARE_MULTIPLIER = builder
                .comment("How many times its harm a blow does Aaroniero from when the day bares the glass capsule and the"
                        + " two small heads in it until his face is back, whoever deals it. 1 makes the light cost him"
                        + " nothing.")
                .defineInRange("aaroniero_bare_multiplier", 1.5, 1.0, 4.0);
        AARONIERO_NEJIBANA_SECONDS = builder
                .comment("Seconds from one wave of Aaroniero's Nejibana to the soonest next, while he is sealed and wears"
                        + " the dead lieutenant's face: at a foe within 5 blocks, water thrown over the 140 degrees before"
                        + " him, 6 blocks out.")
                .defineInRange("aaroniero_nejibana_seconds", 10, 1, 600);
        AARONIERO_NEJIBANA_WIND_UP_TICKS = builder
                .comment("Ticks Aaroniero stands rooted, Nejibana raised, before the wave is thrown; 16 is 0.8 seconds.")
                .defineInRange("aaroniero_nejibana_wind_up_ticks", 16, 1, 100);
        AARONIERO_NEJIBANA_DAMAGE = builder
                .comment("Damage a wave of Aaroniero's Nejibana deals each creature in its arc, once: 2 is a heart. What it"
                        + " hurts it flings back and up.")
                .defineInRange("aaroniero_nejibana_damage", 8.0, 0.0, 200.0);
        AARONIERO_LASH_SECONDS = builder
                .comment("Seconds between lashes of Aaroniero's tentacles, once released: each at a foe within 5 blocks.")
                .defineInRange("aaroniero_lash_seconds", 8, 1, 600);
        AARONIERO_LASH_WIND_UP_TICKS = builder
                .comment("Ticks Aaroniero stands rooted, his tentacles raised, before they lash; 20 is a second.")
                .defineInRange("aaroniero_lash_wind_up_ticks", 20, 1, 100);
        AARONIERO_LASH_DAMAGE = builder
                .comment("Damage a lash of Aaroniero's tentacles deals each creature it reaches: 2 is a heart.")
                .defineInRange("aaroniero_lash_damage", 8.0, 0.0, 200.0);
        AARONIERO_THRUST_SECONDS = builder
                .comment("Seconds between Aaroniero's thrusts of Nejibana, once released with the dead lieutenant's face on.")
                .defineInRange("aaroniero_thrust_seconds", 15, 1, 600);
        AARONIERO_THRUST_WIND_UP_TICKS = builder
                .comment("Ticks Aaroniero stands rooted, Nejibana drawn back, before the thrust; 30 is 1.5 seconds.")
                .defineInRange("aaroniero_thrust_wind_up_ticks", 30, 1, 100);
        AARONIERO_THRUST_DAMAGE = builder
                .comment("Damage a thrust of Aaroniero's Nejibana deals the first creature on its line: 2 is a heart.")
                .defineInRange("aaroniero_thrust_damage", 14.0, 0.0, 200.0);
        SZAYELAPORRO_HEALTH = builder
                .comment("Szayelaporro's health sealed (2 is a heart), 0.85 of it once released: no blow takes him below half"
                        + " of it sealed, where he releases Fornicarás and is healed whole, nor below a tenth released,"
                        + " where he falls. Difficulty does not change it, and the rest of his body is a Privaron Espada's"
                        + " (arrancar.npc.privaron), as Grimmjow's.")
                .defineInRange("szayelaporro_health", 380.0, 1.0, 1024.0);
        SZAYELAPORRO_RETURN_DAYS = builder
                .comment("Game days before Szayelaporro stands at his post again once he is beaten and lifted away, or"
                        + " killed by a command, counted as Grimmjow's. 0 sets him there again at once.")
                .defineInRange("szayelaporro_return_days", 3, 0, 365);
        SZAYELAPORRO_SEAL = builder
                .comment("Whether a Sealing Engine is set behind Szayelaporro at his post. While one stands whole, no soul in"
                        + " his laboratory can begin a Bankai, a Resurrección, a Hollow mask, Letzt Stil or Vollständig."
                        + " He puts it out at his own release.")
                .define("szayelaporro_seal", true);
        SZAYELAPORRO_ENGINE_HEALTH = builder
                .comment("The Sealing Engine's health (2 is a heart). Nothing mends it; one broken stays so for that fight.")
                .defineInRange("szayelaporro_engine_health", 60.0, 1.0, 1024.0);
        SZAYELAPORRO_SERVANT_HEALTH = builder
                .comment("Lumina's health, and Verona's (2 is a heart). One cut down does not come back for that fight,"
                        + " and both go at his release.")
                .defineInRange("szayelaporro_servant_health", 30.0, 1.0, 1024.0);
        SZAYELAPORRO_MEND_HEALTH = builder
                .comment("Health Szayelaporro gains (2 is a heart) as a servant he has made a light reaches his hand: each of"
                        + " the two once, only while he is sealed, at 7 tenths of his health or under and with a foe. It"
                        + " never makes him whole, whatever this says. 0 turns it off.")
                .defineInRange("szayelaporro_mend_health", 40.0, 0.0, 1024.0);
        SZAYELAPORRO_MEND_SECONDS = builder
                .comment("Seconds from Szayelaporro's calling one servant to mend him to the soonest he may call the other.")
                .defineInRange("szayelaporro_mend_seconds", 15, 1, 600);
        SZAYELAPORRO_MEND_TICKS = builder
                .comment("Ticks a servant drawn in takes to reach Szayelaporro's hand, in which any soul's blow on the light"
                        + " frees it and nothing mends him; 40 is 2 seconds.")
                .defineInRange("szayelaporro_mend_ticks", 40, 1, 200);
        SZAYELAPORRO_COPIES = builder
                .comment("Copies of souls, one of each at most, that Szayelaporro's black rain may have standing; 0: none.")
                .defineInRange("szayelaporro_copies", 4, 0, 16);
        SZAYELAPORRO_RAIN_SECONDS = builder
                .comment("Seconds from the start of one black rain of Szayelaporro's to the soonest he may begin another.")
                .defineInRange("szayelaporro_rain_seconds", 25, 1, 600);
        SZAYELAPORRO_RAIN_WIND_UP_TICKS = builder
                .comment("Ticks the rings of his black rain lie on the ground before they close; 30 is 1.5 seconds.")
                .defineInRange("szayelaporro_rain_wind_up_ticks", 30, 1, 100);
        SZAYELAPORRO_COPY_HEALTH = builder
                .comment("A copy's health (2 is a heart), whoever it is a copy of and whatever that soul wears.")
                .defineInRange("szayelaporro_copy_health", 40.0, 1.0, 1024.0);
        SZAYELAPORRO_COPY_DAMAGE = builder
                .comment("Damage of a copy's blow, one a second: 2 is a heart.")
                .defineInRange("szayelaporro_copy_damage", 5.0, 0.0, 200.0);
        SZAYELAPORRO_COPY_SECONDS = builder
                .comment("Seconds a copy stands, unless it is cut down or Szayelaporro falls first.")
                .defineInRange("szayelaporro_copy_seconds", 30, 1, 600);
        SZAYELAPORRO_TITERE_SECONDS = builder
                .comment("Seconds from one Teatro de Títere of his to the next, never while its doll hangs. 0 turns it off.")
                .defineInRange("szayelaporro_titere_seconds", 20, 0, 600);
        SZAYELAPORRO_TITERE_WIND_UP_TICKS = builder
                .comment("Ticks his wing is drawn back before it closes on the nearest soul before him; 30 is 1.5 seconds.")
                .defineInRange("szayelaporro_titere_wind_up_ticks", 30, 1, 100);
        SZAYELAPORRO_TITERE_GEM_TICKS = builder
                .comment("Ticks to the first of a doll's three gems breaking, and from each to the next; 60 is 3 seconds.")
                .defineInRange("szayelaporro_titere_gem_ticks", 60, 1, 600);
        SZAYELAPORRO_TITERE_DAMAGE = builder
                .comment("Damage a soul takes as each gem of its doll breaks: 2 is a heart. 0 leaves only the gems' effects.")
                .defineInRange("szayelaporro_titere_damage", 4.0, 0.0, 20.0);
        SZAYELAPORRO_GABRIEL = builder
                .comment("Whether Szayelaporro, once a fight, at the blow that would be his fall, goes into the nearest copy"
                        + " of his that stands, which glows, and comes back through it unless it is cut down in time.")
                .define("szayelaporro_gabriel", true);
        SZAYELAPORRO_GABRIEL_TICKS = builder
                .comment("Ticks the copy he is in glows, in which cutting it down is his fall; 80 is 4 seconds.")
                .defineInRange("szayelaporro_gabriel_ticks", 80, 1, 600);
        SZAYELAPORRO_GABRIEL_HEALTH = builder
                .comment("The share of his released health Szayelaporro has as he steps out of it.")
                .defineInRange("szayelaporro_gabriel_health", 0.3, 0.15, 1.0);
        ZOMMARI_HEALTH = builder
                .comment("Zommari's health, sealed and released (2 is a heart): no blow takes him below half of it sealed,"
                        + " where he releases Brujería and is healed whole, nor below a tenth released, where he falls."
                        + " Difficulty does not change it, and the rest of his body is a Privaron Espada's"
                        + " (arrancar.npc.privaron), as Grimmjow's.")
                .defineInRange("zommari_health", 390.0, 1.0, 1024.0);
        ZOMMARI_RETURN_DAYS = builder
                .comment("Game days before Zommari stands at his post again once he is beaten and lifted away, or killed by"
                        + " a command, counted as Grimmjow's. 0 sets him there again at once.")
                .defineInRange("zommari_return_days", 3, 0, 365);
        ZOMMARI_SONIDO_TICKS = builder
                .comment("Ticks from one Sonído of Zommari's to the next, whatever it was for. Sealed, he meets the first"
                        + " blow struck at him by hand once they are over with a step that leaves only his image to"
                        + " strike, and until they are over again the next blow lands.")
                .defineInRange("zommari_sonido_ticks", 30, 10, 1200);
        ZOMMARI_GEMELOS_SECONDS = builder
                .comment("Seconds from one Gemelos Sonído of Zommari's, five of him about a foe within 8 blocks, to the"
                        + " soonest next. 0 turns it off.")
                .defineInRange("zommari_gemelos_seconds", 14, 0, 600);
        ZOMMARI_GEMELOS_WIND_UP_TICKS = builder
                .comment("Ticks the five of him stand with their arms raised before they strike; 24 is 1.2 seconds.")
                .defineInRange("zommari_gemelos_wind_up_ticks", 24, 1, 100);
        ZOMMARI_GEMELOS_DAMAGE = builder
                .comment("Damage the five of him deal each creature in their ring, once for them all: 2 is a heart.")
                .defineInRange("zommari_gemelos_damage", 10.0, 0.0, 200.0);
        ZOMMARI_AMOR_SECONDS = builder
                .comment("Seconds from one opening of an eye of Zommari's, released, to the soonest next.")
                .defineInRange("zommari_amor_seconds", 10, 1, 600);
        ZOMMARI_AMOR_WIND_UP_TICKS = builder
                .comment("Ticks the eye is open on a soul before it takes its limb: never fewer than 20, a second.")
                .defineInRange("zommari_amor_wind_up_ticks", 30, 20, 100);
        ZOMMARI_AMOR_HOLD_TICKS = builder
                .comment("Ticks an eye of Zommari's holds a limb at most, while it sees the soul. 0 turns Amor off.")
                .defineInRange("zommari_amor_hold_ticks", 80, 0, 200);
        ZOMMARI_EMBRION_TICKS = builder
                .comment("Ticks El Embrión stays shut over Zommari. 0 turns it off, and his brow's eyes open at once.")
                .defineInRange("zommari_embrion_ticks", 100, 0, 600);
        ZOMMARI_EMBRION_HEALTH = builder
                .comment("Damage, as struck, that breaks El Embrión open sooner; he then begins no art for 5 seconds.")
                .defineInRange("zommari_embrion_health", 60.0, 1.0, 1024.0);
        ZOMMARI_EMBRION_HARM = builder
                .comment("The share of a blow's damage that reaches Zommari in El Embrión.")
                .defineInRange("zommari_embrion_harm", 0.25, 0.05, 1.0);
        NNOITRA_HEALTH = builder
                .comment("Nnoitra's health sealed (2 is a heart), 0.85 of it once released: no blow takes him below half of"
                        + " it sealed, where he releases Santa Teresa and is healed whole, nor below a tenth released, where"
                        + " he falls. Difficulty does not change it, and the rest of his body is a Privaron Espada's"
                        + " (arrancar.npc.privaron), as Grimmjow's.")
                .defineInRange("nnoitra_health", 430.0, 1.0, 1024.0);
        NNOITRA_RETURN_DAYS = builder
                .comment("Game days before Nnoitra stands at his post again once he is beaten and lifted away, or killed by"
                        + " a command, counted as Grimmjow's. 0 sets him there again at once.")
                .defineInRange("nnoitra_return_days", 3, 0, 365);
        NNOITRA_SKIN_FIRST_SHARE = builder
                .comment("The share of a soul's first blow by hand that Nnoitra's skin lets through while he is sealed. Each"
                        + " full swing after it does evenly more, the fourth the whole. 1 turns his skin off.")
                .defineInRange("nnoitra_skin_first_share", 0.25, 0.05, 1.0);
        NNOITRA_SKIN_SECONDS = builder
                .comment("Seconds without a full swing of a soul's before Nnoitra's skin turns its blows as at first.")
                .defineInRange("nnoitra_skin_seconds", 8, 1, 600);
        NNOITRA_SWEEP_SECONDS = builder
                .comment("Seconds from one great sweep of Nnoitra's to the soonest next: at a foe 2.5 to 6 blocks off, over"
                        + " the 260 degrees before him, 5.5 blocks out but for the 2.5 nearest him.")
                .defineInRange("nnoitra_sweep_seconds", 6, 1, 600);
        NNOITRA_SWEEP_WIND_UP_TICKS = builder
                .comment("Ticks Nnoitra stands rooted, his blade raised, before it sweeps; 16 is 0.8 seconds.")
                .defineInRange("nnoitra_sweep_wind_up_ticks", 16, 1, 100);
        NNOITRA_SWEEP_DAMAGE = builder
                .comment("Damage Nnoitra's great sweep deals each creature it meets, once: 2 is a heart.")
                .defineInRange("nnoitra_sweep_damage", 10.0, 0.0, 200.0);
        NNOITRA_HAND_SHARE = builder
                .comment("The share of its harm Nnoitra's plain blow does while he is sealed.")
                .defineInRange("nnoitra_hand_share", 0.6, 0.0, 1.0);
        NNOITRA_THROW_SECONDS = builder
                .comment("Seconds from one throw of Nnoitra's great blade on its chain to the soonest next. 0 turns it off.")
                .defineInRange("nnoitra_throw_seconds", 12, 0, 600);
        NNOITRA_THROW_WIND_UP_TICKS = builder
                .comment("Ticks Nnoitra stands rooted, his blade drawn back, before he throws it; 20 is 1 second.")
                .defineInRange("nnoitra_throw_wind_up_ticks", 20, 1, 100);
        NNOITRA_THROW_DAMAGE = builder
                .comment("Damage Nnoitra's thrown blade deals each creature it meets, going out and again coming home.")
                .defineInRange("nnoitra_throw_damage", 8.0, 0.0, 200.0);
        NNOITRA_SCYTHES_SECONDS = builder
                .comment("Seconds from the end of released Nnoitra's scythes to the soonest next. 0 turns them off.")
                .defineInRange("nnoitra_scythes_seconds", 8, 0, 600);
        NNOITRA_SCYTHES_WIND_UP_TICKS = builder
                .comment("Ticks Nnoitra stands rooted, every arm raised, before the first falls; 20 is 1 second.")
                .defineInRange("nnoitra_scythes_wind_up_ticks", 20, 1, 100);
        NNOITRA_SCYTHES_DAMAGE = builder
                .comment("Damage each stroke of Nnoitra's scythes, one for each arm, deals each creature it meets.")
                .defineInRange("nnoitra_scythes_damage", 6.0, 0.0, 200.0);
        NNOITRA_ARM_SECONDS = builder
                .comment("Seconds an arm Nnoitra has lost to a blow is gone. 0: no blow takes one.")
                .defineInRange("nnoitra_arm_seconds", 10, 0, 600);
        NNOITRA_SIX_ARMS_SHARE = builder
                .comment("The share of his released health at which Nnoitra's two hidden arms come out. 0: they never do.")
                .defineInRange("nnoitra_six_arms_share", 0.4, 0.0, 1.0);
        NNOITRA_TESLA_HEALTH = builder
                .comment("Health of Tesla, who comes once with each Nnoitra kept at his post. 0 keeps him away.")
                .defineInRange("nnoitra_tesla_health", 80.0, 0.0, 1024.0);
        NNOITRA_GUARD_SECONDS = builder
                .comment("Seconds from one time Tesla steps between a foe and Nnoitra to the soonest next. 0: he never does.")
                .defineInRange("nnoitra_guard_seconds", 20, 0, 600);
        NNOITRA_VERRUGA = builder
                .comment("Whether Tesla releases Verruga, once, as a blow leaves him at half his health.")
                .define("nnoitra_verruga", true);
        NNOITRA_VERRUGA_DAMAGE = builder
                .comment("Damage released Tesla's charge deals the soul he fights, once each charge: 2 is a heart.")
                .defineInRange("nnoitra_verruga_damage", 7.0, 0.0, 200.0);
        ULQUIORRA_HEALTH = builder
                .comment("Ulquiorra's health sealed (2 is a heart), whatever the difficulty; no blow takes him below 0.6 of"
                        + " it, where he releases Murciélago, below 0.3 of what he has then, where his Segunda Etapa comes,"
                        + " nor below a tenth of what he has in that, where he falls. The rest of his body is a Privaron"
                        + " Espada's (arrancar.npc.privaron).")
                .defineInRange("ulquiorra_health", 480.0, 1.0, 1024.0);
        ULQUIORRA_RETURN_DAYS = builder
                .comment("Game days before Ulquiorra is at his post again after a fall, counted as Grimmjow's; 0 is at once.")
                .defineInRange("ulquiorra_return_days", 3, 0, 365);
        ULQUIORRA_HAND_SECONDS = builder
                .comment("Seconds Ulquiorra's free hand stays down once it falls, before it may come up to turn another.")
                .defineInRange("ulquiorra_hand_seconds", 4, 1, 60);
        ULQUIORRA_HAND_SHARE = builder
                .comment("The share of its harm Ulquiorra's plain blow does until he draws his sword.")
                .defineInRange("ulquiorra_hand_share", 0.6, 0.0, 1.0);
        ULQUIORRA_DRAW_SHARE = builder
                .comment("The share of his health at or under which Ulquiorra draws his sword, and has his whole blow, his"
                        + " pace and his Sonído. 1 is drawn from the start.")
                .defineInRange("ulquiorra_draw_share", 0.85, 0.0, 1.0);
        ULQUIORRA_RELEASED_HEALTH_SHARE = builder
                .comment("Ulquiorra's whole health released, as a share of his health sealed: his release heals him to it.")
                .defineInRange("ulquiorra_released_health_share", 0.6, 0.05, 1.0);
        ULQUIORRA_SEGUNDA_HEALTH_SHARE = builder
                .comment("The same once he releases again, in his Segunda Etapa: a share of his health sealed too.")
                .defineInRange("ulquiorra_segunda_health_share", 0.5, 0.05, 1.0);
        ULQUIORRA_CERO_OSCURAS_DAMAGE = builder
                .comment("Damage of Cero Oscuras, the black Cero Ulquiorra fires once released, before [arrancar.npc]"
                        + " damage_multiplier (2 is a heart).")
                .defineInRange("ulquiorra_cero_oscuras_damage", 19.0, 0.0, 200.0);
        ULQUIORRA_CERO_OSCURAS_SECONDS = builder
                .comment("Seconds from one Cero Oscuras of Ulquiorra's to the next, and up to 2 more at random.")
                .defineInRange("ulquiorra_cero_oscuras_seconds", 14, 1, 600);
        ULQUIORRA_CERO_OSCURAS_CHARGE_TICKS = builder
                .comment("Ticks Ulquiorra takes to gather a Cero Oscuras, its aim locked for the last 12; 40 is 2 seconds.")
                .defineInRange("ulquiorra_cero_oscuras_charge_ticks", 40, 5, 200);
        ULQUIORRA_DIVE_SECONDS = builder
                .comment("Seconds from one dive of Ulquiorra's, released, to the soonest next. 0: he never leaves his feet.")
                .defineInRange("ulquiorra_dive_seconds", 10, 0, 600);
        ULQUIORRA_DIVE_DAMAGE = builder
                .comment("Damage Ulquiorra's dive deals each creature in the ring he comes down on: 2 is a heart.")
                .defineInRange("ulquiorra_dive_damage", 12.0, 0.0, 200.0);
        ULQUIORRA_DIVE_RADIUS = builder
                .comment("How far that ring reaches from its middle, in blocks.")
                .defineInRange("ulquiorra_dive_radius", 2.5, 0.5, 8.0);
        ULQUIORRA_TAIL_SECONDS = builder
                .comment("Seconds from one round of Ulquiorra's tail, in his Segunda Etapa, to the soonest next. 0: never.")
                .defineInRange("ulquiorra_tail_seconds", 5, 0, 600);
        ULQUIORRA_TAIL_DAMAGE = builder
                .comment("Damage Ulquiorra's tail deals each creature it meets as it goes round him: 2 is a heart.")
                .defineInRange("ulquiorra_tail_damage", 10.0, 0.0, 200.0);
        ULQUIORRA_LANZA_SECONDS = builder
                .comment("Seconds from one Lanza del Relámpago of Ulquiorra's to the soonest next. 0: he never throws it.")
                .defineInRange("ulquiorra_lanza_seconds", 16, 0, 600);
        ULQUIORRA_LANZA_DAMAGE = builder
                .comment("Damage it deals each creature in the ring it falls on, through a raised shield: 2 is a heart.")
                .defineInRange("ulquiorra_lanza_damage", 18.0, 0.0, 200.0);
        ULQUIORRA_LANZA_RADIUS = builder
                .comment("How far that ring reaches from its middle, in blocks. It goes with ulquiorra_lanza_wind_up_ticks: a"
                        + " soul walks a block in 5 ticks and runs one in 4, and too wide a ring told too late is one nobody"
                        + " can leave.")
                .defineInRange("ulquiorra_lanza_radius", 5.0, 1.0, 12.0);
        ULQUIORRA_LANZA_WIND_UP_TICKS = builder
                .comment("Ticks the ring shows before it falls, as the spear grows in his hands; 50 is 2.5 seconds.")
                .defineInRange("ulquiorra_lanza_wind_up_ticks", 50, 5, 200);
        ULQUIORRA_MEND_HEALTH = builder
                .comment("Health Ulquiorra mends once in each release, at half of what he has in it. 0: he never does.")
                .defineInRange("ulquiorra_mend_health", 40.0, 0.0, 1024.0);
        ULQUIORRA_MEND_TICKS = builder
                .comment("Ticks he stands still for it, any harm done him ending it; 50 is 2.5 seconds.")
                .defineInRange("ulquiorra_mend_ticks", 50, 5, 200);
        YAMMY_HEALTH = builder
                .comment("Yammy's health sealed (2 is a heart), whatever the difficulty; no blow takes him below half of it,"
                        + " where he releases Ira, nor below 0.4 of Ira's, where his last rage comes, nor below a tenth of"
                        + " that one's, where he falls. The rest of his body is a Privaron Espada's (arrancar.npc.privaron).")
                .defineInRange("yammy_health", 360.0, 1.0, 1024.0);
        YAMMY_RETURN_DAYS = builder
                .comment("Game days before Yammy is at his post again after a fall, counted as Grimmjow's; 0 is at once.")
                .defineInRange("yammy_return_days", 3, 0, 365);
        YAMMY_FIST_SECONDS = builder
                .comment("Seconds from one blow of Yammy's fist being told to the next, at the soonest, at a foe within 3.5,"
                        + " or as Ira within 7, or 24 with the Bala he then throws from it.")
                .defineInRange("yammy_fist_seconds", 4, 1, 600);
        YAMMY_FIST_WIND_UP_TICKS = builder
                .comment("Ticks Yammy stands rooted, his fist up and its ring on the floor, before it falls; 20 is 1 second."
                        + " A fifth more as Ira.")
                .defineInRange("yammy_fist_wind_up_ticks", 20, 1, 100);
        YAMMY_FIST_DAMAGE = builder
                .comment("Damage Yammy's fist deals each creature in its ring, once: 2 is a heart.")
                .defineInRange("yammy_fist_damage", 10.0, 0.0, 200.0);
        YAMMY_DRIVEN_TICKS = builder
                .comment("Ticks Yammy's fist, or his third in a run, then sticks in the floor, and he does nothing; 0: none.")
                .defineInRange("yammy_driven_ticks", 50, 0, 200);
        YAMMY_TOPPLE_BLOWS = builder
                .comment("How many blows, whoever's, put Yammy on his back while his fist sticks or he rears; 0: none.")
                .defineInRange("yammy_topple_blows", 3, 0, 100);
        YAMMY_DOWN_TICKS = builder
                .comment("Ticks Yammy lies on his back before he gets up; 20 is 1 second.")
                .defineInRange("yammy_down_ticks", 80, 1, 400);
        YAMMY_DOWN_MULTIPLIER = builder
                .comment("How many times its harm a blow does Yammy down, or bent over his third fist, whoever deals it.")
                .defineInRange("yammy_down_multiplier", 2.0, 1.0, 4.0);
        YAMMY_ANGRY_SECONDS = builder
                .comment("Seconds Yammy is angry once up: quicker in pace and fist, and not to be put down. 0: he is not.")
                .defineInRange("yammy_angry_seconds", 8, 0, 60);
        YAMMY_RELEASED_HEALTH_SHARE = builder
                .comment("Yammy's whole health released, as a share of his health sealed: his release heals him to it, and no"
                        + " creature's health passes 1024.")
                .defineInRange("yammy_released_health_share", 1.5, 0.05, 4.0);
        YAMMY_IRA_FIST_DAMAGE = builder
                .comment("Damage Yammy's fist deals each creature in its ring, once, while he is Ira: 2 is a heart.")
                .defineInRange("yammy_ira_fist_damage", 13.0, 0.0, 200.0);
        YAMMY_THROWN_BALA_DAMAGE = builder
                .comment("Damage the Bala Yammy throws as Ira deals each creature in its ring, once: 2 is a heart.")
                .defineInRange("yammy_thrown_bala_damage", 10.0, 0.0, 200.0);
        YAMMY_STAMP_SECONDS = builder
                .comment("Seconds from one stamp of Yammy's, as Ira, being told to the next, at the soonest, angry or not.")
                .defineInRange("yammy_stamp_seconds", 8, 1, 600);
        YAMMY_STAMP_WIND_UP_TICKS = builder
                .comment("Ticks Yammy rears up, its ring on the floor, before he stamps, angry or not; 20 is 1 second.")
                .defineInRange("yammy_stamp_wind_up_ticks", 40, 1, 200);
        YAMMY_STAMP_DAMAGE = builder
                .comment("Damage Yammy's stamp deals each creature in its ring, once: 2 is a heart.")
                .defineInRange("yammy_stamp_damage", 12.0, 0.0, 200.0);
        YAMMY_LAST_HEALTH_SHARE = builder
                .comment("Yammy's whole health in his last rage, as a share of his health sealed; no health passes 1024.")
                .defineInRange("yammy_last_health_share", 0.45, 0.05, 4.0);
        YAMMY_LAST_FIST_DAMAGE = builder
                .comment("Damage the three fists of Yammy's last rage deal a creature, once in a run: 2 is a heart.")
                .defineInRange("yammy_last_fist_damage", 11.0, 0.0, 200.0);
        YAMMY_LAST_FIST_SECONDS = builder
                .comment("Seconds from one run of Yammy's three fists to the next, at the soonest. A run takes nearly 5.")
                .defineInRange("yammy_last_fist_seconds", 6, 1, 600);
        YAMMY_GONZUI_SECONDS = builder
                .comment("Seconds from one Gonzui of Yammy's, a breath that draws souls to him, to the next. 0: none.")
                .defineInRange("yammy_gonzui_seconds", 14, 0, 600);
        YAMMY_GONZUI_SHARE = builder
                .comment("Share of its greatest reiryoku one breath takes of a soul in it to its end, never its last tenth.")
                .defineInRange("yammy_gonzui_share", 0.03, 0.0, 1.0);
        HARRIBEL_HEALTH = builder
                .comment("Harribel's health sealed (2 is a heart), whatever the difficulty; she releases at half of it, and"
                        + " no blow takes her below a tenth of her health released (harribel_released_health_share), where"
                        + " she falls. The rest of her body is a Privaron Espada's (arrancar.npc.privaron).")
                .defineInRange("harribel_health", 540.0, 1.0, 1024.0);
        HARRIBEL_RELEASED_HEALTH_SHARE = builder
                .comment("Harribel's whole health released, as a share of her health sealed: her release heals her to it.")
                .defineInRange("harribel_released_health_share", 0.7, 0.05, 1.0);
        HARRIBEL_RETURN_DAYS = builder
                .comment("Game days before Harribel is at her post again after a fall, counted as Grimmjow's; 0 is at once.")
                .defineInRange("harribel_return_days", 3, 0, 365);
        HARRIBEL_OLA_AZUL_SECONDS = builder
                .comment("Seconds from one use of the light in Harribel's blade until it is lit again, her arms free.")
                .defineInRange("harribel_ola_azul_seconds", 5, 1, 600);
        HARRIBEL_OLA_AZUL_WIND_UP_TICKS = builder
                .comment("Ticks Harribel stands rooted, her lit blade drawn back, before she looses it; 20 is 1 second.")
                .defineInRange("harribel_ola_azul_wind_up_ticks", 14, 1, 100);
        HARRIBEL_OLA_AZUL_DAMAGE = builder
                .comment("Damage Harribel's Ola Azul deals each creature it meets, thrown or cut: 2 is a heart.")
                .defineInRange("harribel_ola_azul_damage", 12.0, 0.0, 200.0);
        HARRIBEL_GOTA_SECONDS = builder.comment("Seconds from the start of released Harribel's La Gota to the soonest next.")
                .defineInRange("harribel_gota_seconds", 7, 1, 600);
        HARRIBEL_GOTA_WIND_UP_TICKS = builder.comment("Ticks Harribel stands rooted before La Gota's first drop.")
                .defineInRange("harribel_gota_wind_up_ticks", 16, 1, 100);
        HARRIBEL_GOTA_DAMAGE = builder.comment("Damage each of La Gota's three drops deals whom it meets: 2 is a heart.")
                .defineInRange("harribel_gota_damage", 6.0, 0.0, 200.0);
        HARRIBEL_WATER_SECONDS = builder.comment("Seconds the pool a drop of La Gota leaves lies there, unless she boils it.")
                .defineInRange("harribel_water_seconds", 20, 1, 600);
        HARRIBEL_HIRVIENDO_SECONDS = builder.comment("Seconds from the start of Harribel's Hirviendo to the soonest next.")
                .defineInRange("harribel_hirviendo_seconds", 10, 1, 600);
        HARRIBEL_HIRVIENDO_WIND_UP_TICKS = builder.comment("Ticks Harribel stands rooted, her pools boiling, till the burst.")
                .defineInRange("harribel_hirviendo_wind_up_ticks", 24, 1, 100);
        HARRIBEL_HIRVIENDO_DAMAGE = builder.comment("Damage Hirviendo deals whoever stands in her pools, once: 2 is a heart.")
                .defineInRange("harribel_hirviendo_damage", 9.0, 0.0, 200.0);
        HARRIBEL_CASCADA_SECONDS = builder.comment("Seconds from the start of Harribel's Cascada to the next, or 0: none.")
                .defineInRange("harribel_cascada_seconds", 16, 0, 600);
        HARRIBEL_CASCADA_WIND_UP_TICKS = builder.comment("Ticks Harribel stands rooted, water over her blade, till it falls.")
                .defineInRange("harribel_cascada_wind_up_ticks", 45, 1, 100);
        HARRIBEL_CASCADA_DAMAGE = builder.comment("Damage Cascada's wall deals each creature it passes, once: 2 is a heart.")
                .defineInRange("harribel_cascada_damage", 12.0, 0.0, 200.0);
        HARRIBEL_MERCY = builder
                .comment("Whether Harribel spares each soul once: her first blow that would fell it leaves it one heart, and"
                        + " she lets it go till it strikes her or leaves her ground. False: no blow of hers spares anyone.")
                .define("harribel_mercy", true);
        BARAGGAN_HEALTH = builder
                .comment("Baraggan's health sealed (2 is a heart), whatever the difficulty; he releases at half of it, and"
                        + " no blow takes him below a tenth of his health released (baraggan_released_health_share), where"
                        + " he falls. The rest of his body is a Privaron Espada's (arrancar.npc.privaron).")
                .defineInRange("baraggan_health", 600.0, 1.0, 1024.0);
        BARAGGAN_RELEASED_HEALTH_SHARE = builder
                .comment("Baraggan's whole health released, as a share of his health sealed: his release heals him to it.")
                .defineInRange("baraggan_released_health_share", 0.6, 0.05, 1.0);
        BARAGGAN_RETURN_DAYS = builder
                .comment("Game days before Baraggan is at his post again after a fall, counted as Grimmjow's; 0 is at once.")
                .defineInRange("baraggan_return_days", 3, 0, 365);
        BARAGGAN_AXE_SECONDS = builder
                .comment("Seconds from one turn of Baraggan's axe being told to the next, at the soonest, at a foe within 4.")
                .defineInRange("baraggan_axe_seconds", 7, 1, 600);
        BARAGGAN_AXE_WIND_UP_TICKS = builder
                .comment("Ticks Baraggan stands with his back to his foe, his axe held out, before it turns; 20 is 1 second."
                        + " Released, 2 fewer.")
                .defineInRange("baraggan_axe_wind_up_ticks", 16, 1, 100);
        BARAGGAN_AXE_DAMAGE = builder
                .comment("Damage Baraggan's axe deals each creature it passes within 4 blocks, once a turn: 2 is a heart.")
                .defineInRange("baraggan_axe_damage", 12.0, 0.0, 200.0);
        BARAGGAN_SONIDO_SECONDS = builder
                .comment("Seconds with no foe within 4 before a Sonído takes Baraggan, sealed, to one in reach; 0 is never.")
                .defineInRange("baraggan_sonido_seconds", 8, 0, 600);
        BARAGGAN_RING_PACE = builder
                .comment("The share of its pace a foe keeps within 6 blocks of Baraggan, 7 once released, where it begins no"
                        + " flash step. Under some 0.47 it cannot outwalk him; at 1 it keeps it all, and its flash step too.")
                .defineInRange("baraggan_ring_pace", 0.5, 0.25, 1.0);
        BARAGGAN_TOUCH_SECONDS = builder
                .comment("Seconds from one touch of Baraggan's hand being told to the next, at the soonest, one within 2.5.")
                .defineInRange("baraggan_touch_seconds", 8, 1, 600);
        BARAGGAN_TOUCH_WIND_UP_TICKS = builder
                .comment("Ticks Baraggan holds his hand out at his foe before it touches; 20 is 1 second.")
                .defineInRange("baraggan_touch_wind_up_ticks", 22, 1, 100);
        BARAGGAN_TOUCH_DAMAGE = builder
                .comment("Damage Baraggan's hand deals one within 3 before him, with three of his years: 2 is a heart.")
                .defineInRange("baraggan_touch_damage", 4.0, 0.5, 200.0);
        BARAGGAN_YEARS_SECONDS = builder
                .comment("Seconds each of Baraggan's years lasts: a tenth of a soul's greatest health, a 20th of its pace."
                        + " Those of an Arrancar player with his aspect too.")
                .defineInRange("baraggan_years_seconds", 4, 1, 60);
        BARAGGAN_YEARS_RETURNED = builder
                .comment("Damage each of his years does Baraggan as a soul with three or more gives them back: 2 is a heart.")
                .defineInRange("baraggan_years_returned", 5.0, 0.0, 200.0);
        BARAGGAN_RESPIRA_SECONDS = builder
                .comment("Seconds from Baraggan, released, drawing breath to the next, at the soonest, at a foe within 20.")
                .defineInRange("baraggan_respira_seconds", 10, 1, 600);
        BARAGGAN_RESPIRA_WIND_UP_TICKS = builder
                .comment("Ticks Baraggan draws breath before it creeps out over the floor; 20 is 1 second.")
                .defineInRange("baraggan_respira_wind_up_ticks", 30, 1, 100);
        BARAGGAN_RESPIRA_LIES_SECONDS = builder
                .comment("Seconds Baraggan's breath lies where it was laid, a year for each half second a soul stands in it.")
                .defineInRange("baraggan_respira_lies_seconds", 14, 1, 60);
        STARRK_HEALTH = builder
                .comment("Starrk's health sealed (2 is a heart), whatever the difficulty; he releases at half of it, and no"
                        + " blow takes him below a tenth of his health released (starrk_released_health_share), where he"
                        + " falls. The rest of his body is a Privaron Espada's (arrancar.npc.privaron).")
                .defineInRange("starrk_health", 660.0, 1.0, 1024.0);
        STARRK_RELEASED_HEALTH_SHARE = builder
                .comment("Starrk's whole health released, as a share of his health sealed: his release heals him to it.")
                .defineInRange("starrk_released_health_share", 0.55, 0.05, 1.0);
        STARRK_RETURN_DAYS = builder
                .comment("Game days before Starrk is at his post again after a fall, counted as Grimmjow's; 0 is at once.")
                .defineInRange("starrk_return_days", 3, 0, 365);
        FORMER_ART_DAMAGE = builder
                .comment("How hard the arts of those strike who held a seat once (Dordoni and the others of Tres Cifras), and"
                        + " those of an Espada's Fracción: 1 is as built, 0.5 half as hard.")
                .defineInRange("former_art_damage", 1.0, 0.0, 10.0);
        FRACCION_COME = builder
                .comment("Whether an Espada's own Fracción come to his side at his post, and fight before him. False: he is alone.")
                .define("fraccion_come", true);
        HARRIBEL_BESTIAS_HEALTH = builder
                .comment("The health of each of Harribel's Tres Bestias, sealed and released alike (2 is a heart): each releases"
                        + " at half of it. The rest of their bodies is a Número's (arrancar.npc.numero).")
                .defineInRange("harribel_bestias_health", 110.0, 1.0, 1024.0);
        AYON_HEALTH = builder
                .comment("The health of Ayon, the beast the Tres Bestias make of their left arms, before its arms swell and after"
                        + " alike (2 is a heart): they do at half of it.")
                .defineInRange("ayon_health", 240.0, 1.0, 1024.0);
        BARAGGAN_FRACCION_HEALTH = builder
                .comment("The health of each of Baraggan's Fracción, who come two at a time, sealed and released alike (2 is a"
                        + " heart): each releases at half of it.")
                .defineInRange("baraggan_fraccion_health", 80.0, 1.0, 1024.0);
        GRIMMJOW_FRACCION_HEALTH = builder
                .comment("The health of each of Grimmjow's Fracción, sealed and released alike (2 is a heart): those of them who"
                        + " have a release release at half of it.")
                .defineInRange("grimmjow_fraccion_health", 80.0, 1.0, 1024.0);
        RAID_NIGHTS = builder
                .comment("About how many nights pass between the raids of Grimmjow's Fracción on one soul in the Overworld, where"
                        + " Arrancar come through Gargantas at all. 0 for none; the command still calls one.")
                .defineInRange("raid_nights", 6.0, 0.0, 1000.0);
        RAID_LEAST_REIRYOKU = builder
                .comment("The most reiryoku a soul must be able to hold before they come for it by themselves.")
                .defineInRange("raid_least_reiryoku", 900, 0, 1000000);
        CELL_WARDENS_HEALTH = builder
                .comment("The health of Loly and of Menoly, before Orihime's cell, sealed and released alike (2 is a heart).")
                .defineInRange("cell_wardens_health", 70.0, 1.0, 1024.0);
        CELL_WARDENS_RETURN_DAYS = builder
                .comment("Game days before either of them is back after a fall, counted as Grimmjow's; 0 is at once.")
                .defineInRange("cell_wardens_return_days", 2, 0, 365);
        WONDERWEISS_HEALTH = builder
                .comment("Wonderweiss's health, sealed and released alike (2 is a heart): he releases at half of it. The rest of"
                        + " his body is a Privaron Espada's (arrancar.npc.privaron).")
                .defineInRange("wonderweiss_health", 320.0, 1.0, 1024.0);
        WONDERWEISS_MEND = builder
                .comment("The health he mends a second, released, once 3 seconds have gone by without a blow on him; 0 is none.")
                .defineInRange("wonderweiss_mend", 4.0, 0.0, 100.0);
        WONDERWEISS_BURST = builder
                .comment("The harm the flames of Ryūjin Jakka he took in do as they burst out of him, beaten, if he is full of them"
                        + " (eight); one alone does two fifths of it. 0 is none.")
                .defineInRange("wonderweiss_burst", 24.0, 0.0, 1024.0);
        WONDERWEISS_RETURN_DAYS = builder
                .comment("Game days before Wonderweiss is back after a fall, counted as Grimmjow's; 0 is at once.")
                .defineInRange("wonderweiss_return_days", 3, 0, 365);
        ORIHIME_DAYS = builder
                .comment("Game days before Orihime puts the same soul under her shield again; 0 is whenever it asks.")
                .defineInRange("orihime_days", 1, 0, 365);
        ROKA_MENDS = builder
                .comment("The health Roka's thread mends a second in the medical wing (2 is a heart).")
                .defineInRange("roka_mends", 1.0, 0.0, 100.0);
        EXEQUIAS_CHANCE = builder
                .comment("The chance that the Exequias come for a soul that has felled one of those kept at a post in Las Noches; 0 is never.")
                .defineInRange("exequias_chance", 0.4, 0.0, 1.0);
        RUDBORNN_HEALTH = builder
                .comment("The health of Rudbornn, who leads them, sealed and released alike (2 is a heart).")
                .defineInRange("rudbornn_health", 100.0, 1.0, 1024.0);
        CALAVERA_HEALTH = builder
                .comment("The health of one of his soldiers.")
                .defineInRange("calavera_health", 16.0, 1.0, 1024.0);
        CALAVERA_DAMAGE = builder
                .comment("The harm of one of their cuts, before armour.")
                .defineInRange("calavera_damage", 4.0, 0.0, 1024.0);
        DORDONI_HEALTH = builder
                .comment("Dordoni's health, sealed and released alike (2 is a heart): he releases at half of it. The rest of"
                        + " his body is a Privaron Espada's (arrancar.npc.privaron).")
                .defineInRange("dordoni_health", 260.0, 1.0, 1024.0);
        DORDONI_RETURN_DAYS = builder
                .comment("Game days before Dordoni is back after a fall, counted as Grimmjow's; 0 is at once.")
                .defineInRange("dordoni_return_days", 2, 0, 365);
        CIRUCCI_HEALTH = builder
                .comment("Cirucci's health, sealed and released alike (2 is a heart): she releases at half of it. The rest of"
                        + " her body is a Privaron Espada's (arrancar.npc.privaron).")
                .defineInRange("cirucci_health", 240.0, 1.0, 1024.0);
        CIRUCCI_RETURN_DAYS = builder
                .comment("Game days before Cirucci is back after a fall, counted as Grimmjow's; 0 is at once.")
                .defineInRange("cirucci_return_days", 2, 0, 365);
        GANTENBAINNE_HEALTH = builder
                .comment("Gantenbainne's health, sealed and released alike (2 is a heart): he releases at half of it. The rest of"
                        + " his body is a Privaron Espada's (arrancar.npc.privaron).")
                .defineInRange("gantenbainne_health", 280.0, 1.0, 1024.0);
        GANTENBAINNE_RETURN_DAYS = builder
                .comment("Game days before Gantenbainne is back after a fall, counted as Grimmjow's; 0 is at once.")
                .defineInRange("gantenbainne_return_days", 2, 0, 365);
        LUPPI_HEALTH = builder
                .comment("Luppi's health, sealed and released alike (2 is a heart): he releases at half of it. The rest of"
                        + " his body is a Privaron Espada's (arrancar.npc.privaron).")
                .defineInRange("luppi_health", 300.0, 1.0, 1024.0);
        LUPPI_RETURN_DAYS = builder
                .comment("Game days before Luppi may be back after a fall, counted as Grimmjow's; 0 is at once. He comes"
                        + " only while Grimmjow has been away for a day or more and no soul holds the seat.")
                .defineInRange("luppi_return_days", 2, 0, 365);
        STARRK_LET_BE_SECONDS = builder
                .comment("Seconds with no blow of its own landed before Starrk, sealed, lets a foe be; and released, left"
                        + " alone at his post for 3 times as many, he goes back to bed. 0 is never, for both.")
                .defineInRange("starrk_let_be_seconds", 20, 0, 600);
        STARRK_CERO_DAMAGE = builder
                .comment("Damage Starrk's Cero deals each foe it meets, before arrancar.npc damage_multiplier: 2 is a heart.")
                .defineInRange("starrk_cero_damage", 13.0, 0.0, 200.0);
        STARRK_CERO_GATHER_TICKS = builder
                .comment("Ticks Starrk's Cero gathers before it fires, its aim locked for the last 8; 20 is 1 second.")
                .defineInRange("starrk_cero_gather_ticks", 16, 10, 60);
        STARRK_CERO_SECONDS = builder
                .comment("Seconds from Starrk's Cero to his next, and up to 2 more at random.")
                .defineInRange("starrk_cero_seconds", 5, 1, 600);
        STARRK_NEAR_SECONDS = builder
                .comment("Seconds a foe is within 3.5 blocks of Starrk released before he is gone some 9 off; 0 is never.")
                .defineInRange("starrk_near_seconds", 3, 0, 600);
        STARRK_VOLLEY_SECONDS = builder.comment("Seconds from Starrk's Cero Metralleta to the soonest next, or 0: none.")
                .defineInRange("starrk_volley_seconds", 14, 0, 600);
        STARRK_VOLLEY_WIND_UP_TICKS = builder.comment("Ticks its row of lights is lit in, before its first line.")
                .defineInRange("starrk_volley_wind_up_ticks", 30, 20, 100);
        STARRK_VOLLEY_DAMAGE = builder
                .comment("Damage it deals each foe it meets, once over and once back, before arrancar.npc damage_multiplier:"
                        + " 2 is a heart.")
                .defineInRange("starrk_volley_damage", 6.0, 0.0, 200.0);
        STARRK_VOLLEY_DEGREES = builder
                .comment("How wide it goes in its 2 seconds over, half to each side of where his foe stood as it began. Past"
                        + " 120 its lines part before their end, at 24 blocks.")
                .defineInRange("starrk_volley_degrees", 120, 60, 180);
        STARRK_PACK_SECONDS = builder.comment("Seconds from Starrk calling his pack to the soonest next, or 0: never.")
                .defineInRange("starrk_pack_seconds", 24, 0, 600);
        STARRK_WOLVES = builder.comment("How many wolves come, shared out evenly among all who struck him.")
                .defineInRange("starrk_wolves", 6, 1, 9);
        STARRK_WOLF_DAMAGE = builder.comment("Damage of a wolf's burst, before arrancar.npc damage_multiplier: 2 is a heart.")
                .defineInRange("starrk_wolf_damage", 4.0, 0.0, 200.0);
        STARRK_EMPTY_HARM = builder
                .comment("How many times as hard a blow on Starrk is from the call of his pack to 2 seconds after its last"
                        + " wolf, while his hands are empty. 1 is no harder.")
                .defineInRange("starrk_empty_harm", 1.5, 1.0, 3.0);
        STARRK_BOTH_SHARE = builder
                .comment("The share of his bar released under which his Cero Metralleta goes over once and not back, half of"
                        + " starrk_wolves coming with it. 0 is never, as it is with starrk_pack_seconds 0.")
                .defineInRange("starrk_both_share", 0.4, 0.0, 1.0);
        ESPADA_GRAN_REY_CERO_SHARE = builder
                .comment("The share of a named Espada's health at or under which it may spill its blood into a Gran Rey"
                        + " Cero ([arrancar.gran_rey_cero] blood_health), never when the cut would bring it to its release"
                        + " or its fall; below 1, so never while it is whole. 0 turns it off.")
                .defineInRange("gran_rey_cero_share", 0.75, 0.0, 0.95);
        ESPADA_GRAN_REY_CERO_SECONDS = builder
                .comment("Seconds from the start of a named Espada's Gran Rey Cero, once begun, to the soonest start of the"
                        + " next, whether the first fired or fizzled, so its blood is spilt at most once in that time.")
                .defineInRange("gran_rey_cero_seconds", 60, 1, 3600);
        ESPADA_GRAN_REY_CERO_AIM_LOCK_TICKS = builder
                .comment("Ticks before a named Espada's Gran Rey Cero fires that its aim stays where it locked, so a soul may"
                        + " step out of its way; at most the whole gather.")
                .defineInRange("gran_rey_cero_aim_lock_ticks", 20, 0, 100);
        ESPADA_STAMP_IN_OLD_WORLDS = builder
                .comment("Whether each Espada's palace is laid into a world explored before it, or made with structures off,"
                        + " a chunk at a time once Las Noches' halls stand in it, or its shell for one outside the"
                        + " dome, over whatever souls built there. Off, such"
                        + " a world keeps what it has, and an Espada whose palace is not laid there never comes to his post,"
                        + " though /summon still makes one. On again, a chunk held back is laid when a chunk beside it next"
                        + " loads, or when the halls' or the shell's nudge reaches it.")
                .define("stamp_in_old_worlds", true);
        builder.pop();
        builder.pop();

        builder.push("arrancar");
        NATURAL_ARRANCAR = builder
                .comment("Whether an Adjuchas or Vasto Lorde Hollow player can tear off its own mask and become an Arrancar"
                        + " (Release Zanpakutō twice, then hold still). Commands make one either way.")
                .define("natural_arrancar", true);
        ADJUCHAS_TEAR_CHANCE = builder
                .comment("Chance an Adjuchas's first try at tearing off its mask succeeds: 0.15 is 3 in 20.")
                .defineInRange("adjuchas_tear_chance", 0.15, 0.0, 1.0);
        VASTO_TEAR_CHANCE = builder
                .comment("Chance a Vasto Lorde's first try at tearing off its mask succeeds: 0.9 is 9 in 10.")
                .defineInRange("vasto_tear_chance", 0.9, 0.0, 1.0);
        TEAR_CHANCE_PER_FAILURE = builder
                .comment("Chance each failed try adds to the next, so no Adjuchas is shut out for good (at the defaults it"
                        + " needs about 4 tries, about an hour with the waits).")
                .defineInRange("tear_chance_per_failure", 0.05, 0.0, 1.0);
        TEAR_CHANNEL_SECONDS = builder
                .comment("Seconds a Hollow must hold still, tearing at its mask, before it comes away or fails. A step of"
                        + " more than a block, a jump, a blow, a devour or a Cero breaks it for free.")
                .defineInRange("tear_channel_seconds", 5, 1, 60);
        TEAR_RETRY_MINUTES = builder
                .comment("Minutes from one failed try at tearing the mask to the next.")
                .defineInRange("tear_retry_minutes", 20, 0, 1440);
        TEAR_CALM_SECONDS = builder
                .comment("Seconds a Hollow must go unhurt before it can start tearing at its mask.")
                .defineInRange("tear_calm_seconds", 30, 0, 600);
        TEAR_MIN_REIRYOKU_FRACTION = builder
                .comment("Share of maximum reiryoku a Hollow needs to start tearing at its mask.")
                .defineInRange("tear_min_reiryoku_fraction", 0.9, 0.0, 1.0);
        TEAR_COST_FRACTION = builder
                .comment("Share of maximum reiryoku each try at tearing the mask costs, won or lost (it never leaves less"
                        + " than 0.5).")
                .defineInRange("tear_cost_fraction", 0.5, 0.0, 1.0);
        TEAR_FAILURE_HEALTH_FRACTION = builder
                .comment("Share of maximum health a failed try tears away. It never leaves less than half a heart.")
                .defineInRange("tear_failure_health_fraction", 0.5, 0.0, 1.0);
        TEAR_FAILURE_PAUSE_SECONDS = builder
                .comment("Seconds a failed try stops a Hollow's regeneration and leaves its mask cracked.")
                .defineInRange("tear_failure_pause_seconds", 60, 0, 600);
        BLADE_REFORM_MINUTES = builder
                .comment("Minutes an Arrancar goes without its blade before a new one forms from its mask, and every older"
                        + " one crumbles. 0 never forms one again.")
                .defineInRange("blade_reform_minutes", 5, 0, 120);
        RESURRECCION_MIN_FRACTION = builder
                .comment("Share of maximum reiryoku an Arrancar needs to call out its Resurrección.")
                .defineInRange("release_min_fraction", 0.5, 0.0, 1.0);
        RESURRECCION_COST_FRACTION = builder
                .comment("Share of maximum reiryoku a Resurrección costs to call out.")
                .defineInRange("release_cost_fraction", 0.15, 0.0, 1.0);
        RESURRECCION_END_FRACTION = builder
                .comment("A Resurrección seals itself once reiryoku falls below this share of the maximum.")
                .defineInRange("release_end_fraction", 0.05, 0.0, 1.0);
        RESURRECCION_COOLDOWN_SECONDS = builder
                .comment("Seconds after a Resurrección ends, however it ends, before the next. Logging out does not skip it.")
                .defineInRange("release_cooldown_seconds", 120, 0, 3600);
        RESURRECCION_CERO_MULTIPLIER = builder
                .comment("What a Cero's damage is multiplied by in Resurrección, after the cap on a player's Cero (1.25 takes"
                        + " the most from 80 to 100).")
                .defineInRange("release_cero_multiplier", 1.25, 1.0, 5.0);
        GILLIAN_ARRANCAR = arrancarOrigin(builder, "gillian", "a Gillian-born Arrancar", 4.0, 20.0, 0.1, 1.15, 6.0, 0.05,
                0.008, 7.0, 0.15, 3.0);
        ADJUCHAS_ARRANCAR = arrancarOrigin(builder, "adjuchas", "an Adjuchas-born Arrancar", 10.0, 40.0, 0.25, 1.3, 7.0, 0.15,
                0.006, 8.0, 0.25, 3.5);
        VASTO_LORDE_ARRANCAR = arrancarOrigin(builder, "vasto_lorde", "a Vasto Lorde-born Arrancar", 20.0, 60.0, 0.35, 1.5,
                8.0, 0.25, 0.005, 9.0, 0.35, 4.0);

        builder.push("segunda");
        SEGUNDA_FOUGHT_MINUTES = builder
                .comment("Minutes an Arrancar has to fight in Resurrección, in all, before its second release, the Segunda"
                        + " Etapa, can wake. A fight goes on for 10 seconds after each blow of it. It must have held an"
                        + " Espada's seat too.")
                .defineInRange("fought_minutes", 15, 0, 1440);
        SEGUNDA_BRINK = builder
                .comment("The second release first wakes by itself, as a blow would leave no more than this share of maximum"
                        + " health. That blow does nothing, and health and reiryoku fill.")
                .defineInRange("brink_health_share", 0.3, 0.0, 1.0);
        SEGUNDA_GROWTH = builder
                .comment("Share of maximum reiryoku its waking adds, once.")
                .defineInRange("reiryoku_growth", 0.1, 0.0, 5.0);
        SEGUNDA_EASE = builder
                .comment("Share of its drain a Resurrección loses by the time those minutes are fought, little by little.")
                .defineInRange("release_ease", 0.3, 0.0, 0.9);
        SEGUNDA_MIN_FRACTION = builder
                .comment("Share of maximum reiryoku needed to call the second release out once it has woken.")
                .defineInRange("min_fraction", 0.3, 0.0, 1.0);
        SEGUNDA_COST_FRACTION = builder
                .comment("Share of maximum reiryoku it costs to call out.")
                .defineInRange("cost_fraction", 0.15, 0.0, 1.0);
        SEGUNDA_COOLDOWN_SECONDS = builder
                .comment("Seconds after a second release ends, with its Resurrección, before the next.")
                .defineInRange("cooldown_seconds", 300, 0, 7200);
        SEGUNDA_DRAIN_MULTIPLIER = builder
                .comment("What a Resurrección's drain is multiplied by in its second release.")
                .defineInRange("drain_multiplier", 2.0, 0.0, 20.0);
        SEGUNDA_HEALTH_MULTIPLIER = builder
                .comment("What the maximum health a Resurrección gives is multiplied by in its second release.")
                .defineInRange("health_multiplier", 1.5, 1.0, 10.0);
        SEGUNDA_SPEED_BONUS = builder
                .comment("Share of walking speed the second release adds to the Resurrección's.")
                .defineInRange("speed_bonus", 0.1, 0.0, 5.0);
        SEGUNDA_DAMAGE_BONUS = builder
                .comment("What the second release adds to the Resurrección's melee multiplier: 0.35 takes 1.5 to 1.85.")
                .defineInRange("damage_bonus", 0.35, 0.0, 10.0);
        SEGUNDA_CERO_MULTIPLIER = builder
                .comment("What a Cero's damage is multiplied by in the second release, in release_cero_multiplier's place.")
                .defineInRange("cero_multiplier", 1.5, 1.0, 5.0);
        builder.pop();

        builder.comment("The aspects of death: the power that each Espada's seat an Arrancar has won gives it, in Resurrección.")
                .push("aspects");
        SOLITUDE = aspect(builder, "solitude", "Solitude, the 1st seat's", 0.16, 26, 0.5, 0.6,
                "each of the three wolves does as it bursts", "each of the six wolves does");
        SOLITUDE_SECONDS = builder
                .comment("Seconds the wolves run at most.")
                .defineInRange("seconds", 14.0, 0.5, 600.0);
        builder.pop();
        OLD_AGE = aspect(builder, "old_age", "Old age, the 2nd seat's", 0.18, 28, 0.12, 0.15,
                "each half second in the breath does", "each half second in it does");
        OLD_AGE_LIES_SECONDS = builder
                .comment("Seconds the breath lies where it has gone.")
                .defineInRange("lies_seconds", 5.0, 0.5, 600.0);
        builder.pop();
        SACRIFICE = aspect(builder, "sacrifice", "Sacrifice, the 3rd seat's", 0.12, 20, 1.4, 1.8,
                "the wave does", "the wave to every side does");
        SACRIFICE_BLOOD = builder
                .comment("The share of maximum health its bearer gives for the wave.")
                .defineInRange("blood", 0.1, 0.0, 1.0);
        builder.pop();
        EMPTINESS = aspect(builder, "emptiness", "Emptiness, the 4th seat's", 0.18, 30, 1.6, 2.6,
                "the black Cero does", "the lance of light does");
        builder.pop();
        DESPAIR = aspect(builder, "despair", "Despair, the 5th seat's", 0.15, 24, 0.5, 0.6,
                "each of the four cuts does", "each of the six cuts does");
        DESPAIR_HIDE = builder
                .comment("The share of a blow that does its bearer no harm while the scythes cut.")
                .defineInRange("hide", 0.4, 0.0, 1.0);
        builder.pop();
        DESTRUCTION = aspect(builder, "destruction", "Destruction, the 6th seat's", 0.12, 14, 1.2, 1.7,
                "the claws do", "the claws that fly far do");
        builder.pop();
        INTOXICATION = aspect(builder, "intoxication", "Intoxication, the 7th seat's", 0.16, 35, 0.3, 0.4,
                "the look of the eye does", "the look of each eye does");
        INTOXICATION_SECONDS = builder
                .comment("Seconds a foe fights for its bearer, up to half as long again once it is mastered, cut by its reiatsu as a Bakudō's are;"
                        + " for twice as long no eye takes it again.")
                .defineInRange("seconds", 20.0, 0.0, 3_600.0);
        INTOXICATION_BLOW = builder
                .comment("What a blow of such a foe does, one a second, as a multiple of its bearer's full Cero; its own strength adds as much at most.")
                .defineInRange("blow_share", 0.2, 0.0, 1_000.0);
        builder.pop();
        MADNESS = aspect(builder, "madness", "Madness, the 8th seat's", 0.15, 24, 0.5, 0.55,
                "each of the three pieces of the doll does as it breaks", "each piece of each doll does");
        builder.pop();
        GREED = aspect(builder, "greed", "Greed, the 9th seat's", 0.14, 22, 0.8, 1.0,
                "each creature seized is bitten for", "each creature seized is bitten for");
        GREED_MENDS = builder
                .comment("The share of the health bitten off that mends its bearer.")
                .defineInRange("mends", 0.25, 0.0, 10.0);
        builder.pop();
        RAGE = aspect(builder, "rage", "Rage, the 10th seat's", 0.2, 50, 0.7, 1.0,
                "the stamp it begins with does", "that stamp does");
        RAGE_SECONDS = builder
                .comment("Seconds its bearer stays grown; half as long again in the second release.")
                .defineInRange("seconds", 12.0, 0.5, 600.0);
        RAGE_BLOWS = builder
                .comment("How much harder its bearer's own blows land meanwhile, next to death: 0.8 is 80%. A fourth of it unhurt.")
                .defineInRange("blows", 0.8, 0.0, 100.0);
        builder.pop();
        builder.pop();

        builder.push("sonido");
        SONIDO_DISTANCE_PER_ROOT = builder
                .comment("Blocks a Sonído gains for each square root of maximum reiryoku, on top of the origin's"
                        + " sonido_distance: 0.15 adds 3 at 400.")
                .defineInRange("distance_per_root_reiryoku", 0.15, 0.0, 2.0);
        SONIDO_MAX_DISTANCE = builder
                .comment("The furthest a Sonído goes in blocks, released or not.")
                .defineInRange("max_distance", 16.0, 1.0, 32.0);
        SONIDO_RELEASED_MULTIPLIER = builder
                .comment("What a Sonído's reach is multiplied by in Resurrección, before the cap.")
                .defineInRange("released_distance_multiplier", 1.25, 1.0, 4.0);
        SONIDO_COST_FRACTION = builder
                .comment("Share of maximum reiryoku a Sonído costs: 0.03 is 12 at 400.")
                .defineInRange("cost_fraction", 0.03, 0.0, 0.5);
        SONIDO_MIN_COST = builder
                .comment("Least reiryoku a Sonído costs.")
                .defineInRange("min_cost", 1.0, 0.0, 100.0);
        SONIDO_COOLDOWN_TICKS = builder
                .comment("Ticks between one Sonído and the next while sealed (20 is a second).")
                .defineInRange("cooldown_ticks", 20, 0, 200);
        SONIDO_RELEASED_COOLDOWN_TICKS = builder
                .comment("Ticks between one Sonído and the next in Resurrección.")
                .defineInRange("released_cooldown_ticks", 12, 0, 200);
        SONIDO_UNSENSED_TICKS = builder
                .comment("Ticks after a Sonído during which Pesquisa cannot find the Arrancar that used it. 0 lets Pesquisa"
                        + " always find it.")
                .defineInRange("unsensed_ticks", 20, 0, 200);
        builder.pop();

        builder.push("hierro");
        HIERRO_SHARE_PER_ROOT = builder
                .comment("Share of a blow Hierro turns aside for each square root of maximum reiryoku, on top of the"
                        + " origin's hierro_share: 0.004 adds 0.08 at 400.")
                .defineInRange("share_per_root_reiryoku", 0.004, 0.0, 0.1);
        HIERRO_RELEASED_MULTIPLIER = builder
                .comment("What Hierro's share is multiplied by in Resurrección, before the cap.")
                .defineInRange("released_multiplier", 1.6, 1.0, 5.0);
        HIERRO_MAX_SHARE = builder
                .comment("Most of any blow Hierro turns aside, released or not.")
                .defineInRange("max_share", 0.75, 0.0, 0.95);
        HIERRO_PIERCE_RATIO = builder
                .comment("How many times the Arrancar's reiatsu an attacker needs for Hierro to stop nothing. Hierro holds"
                        + " fully against an attacker no stronger than the Arrancar and gives way evenly in between: at 2, an"
                        + " attacker half as strong again meets half of it. It never adds to the reiatsu difference: the"
                        + " larger cut wins.")
                .defineInRange("pierce_ratio", 2.0, 1.01, 10.0);
        builder.pop();

        builder.push("pesquisa");
        PESQUISA_RANGE = builder
                .comment("Blocks a Pesquisa reaches at Reiatsu Control 0.")
                .defineInRange("range", 32.0, 4.0, 256.0);
        PESQUISA_RANGE_PER_LEVEL = builder
                .comment("Blocks a Pesquisa's reach gains for each Reiatsu Control level.")
                .defineInRange("range_per_reiatsu_control_level", 1.0, 0.0, 8.0);
        PESQUISA_MAX_RANGE = builder
                .comment("The furthest a Pesquisa reaches in blocks, released or not, before [sensing] loud_multiplier.")
                .defineInRange("max_range", 96.0, 4.0, 256.0);
        PESQUISA_RELEASED_MULTIPLIER = builder
                .comment("What a Pesquisa's reach is multiplied by in Resurrección, before the cap.")
                .defineInRange("released_range_multiplier", 1.25, 1.0, 4.0);
        PESQUISA_FOCUS_TICKS = builder
                .comment("Ticks the Devour key must be held, standing still, before the pulse goes out (20 is a second). 0"
                        + " sends it out at once.")
                .defineInRange("focus_ticks", 20, 0, 200);
        PESQUISA_COST_FRACTION = builder
                .comment("Share of maximum reiryoku a pulse costs, paid when it goes out: 0.05 is 20 at 400. A focus broken"
                        + " or let go before then is free.")
                .defineInRange("cost_fraction", 0.05, 0.0, 0.5);
        PESQUISA_MIN_COST = builder
                .comment("Least reiryoku a pulse costs.")
                .defineInRange("min_cost", 2.0, 0.0, 100.0);
        PESQUISA_COOLDOWN_SECONDS = builder
                .comment("Seconds between one pulse and the next.")
                .defineInRange("cooldown_seconds", 10, 0, 600);
        PESQUISA_MARK_SECONDS = builder
                .comment("Seconds the souls a pulse finds stay outlined, through walls, for the Arrancar that sent it.")
                .defineInRange("mark_seconds", 5, 1, 60);
        PESQUISA_TRAINING_XP = builder
                .comment("Reiatsu Control XP each pulse trains.")
                .defineInRange("training_xp", 3, 0, 100);
        PESQUISA_MIN_REIATSU = builder
                .comment("Reiatsu weaker than this is not felt. A Plus has 12.")
                .defineInRange("min_reiatsu", 10.0, 0.0, 10_000.0);
        builder.pop();

        builder.push("bala");
        BALA_DAMAGE_PER_ROOT = builder
                .comment("Damage a Bala gains for each square root of maximum reiryoku, on top of the origin's"
                        + " bala_damage: 0.1 adds 2 at 400.")
                .defineInRange("damage_per_root_reiryoku", 0.1, 0.0, 5.0);
        BALA_MAX_DAMAGE = builder
                .comment("Most damage a sealed Bala deals.")
                .defineInRange("max_damage", 12.0, 0.0, 200.0);
        BALA_RELEASED_MULTIPLIER = builder
                .comment("What a Bala's damage and knockback are multiplied by in Resurrección, after the cap.")
                .defineInRange("released_multiplier", 1.25, 1.0, 5.0);
        BALA_COST_FRACTION = builder
                .comment("Share of maximum reiryoku a Bala costs: 0.04 is 16 at 400.")
                .defineInRange("cost_fraction", 0.04, 0.0, 0.5);
        BALA_MIN_COST = builder
                .comment("Least reiryoku a Bala costs.")
                .defineInRange("min_cost", 2.0, 0.0, 100.0);
        BALA_COOLDOWN_TICKS = builder
                .comment("Ticks between one Bala and the next, held or pressed again. Below 10, a second Bala on the same"
                        + " target comes while it still cannot be hurt again, and does nothing.")
                .defineInRange("cooldown_ticks", 10, 1, 200);
        BALA_RANGE = builder
                .comment("Blocks a Bala reaches.")
                .defineInRange("range", 24.0, 2.0, 64.0);
        BALA_RADIUS = builder
                .comment("Half-width of a Bala in blocks, for what it hits and for the trace it leaves.")
                .defineInRange("radius", 0.15, 0.05, 1.0);
        BALA_KNOCKBACK = builder
                .comment("How hard a Bala pushes its target along the shot, on top of the blow's own: 0.8 is as hard as a"
                        + " Vasto Lorde-born Arrancar's Cero.")
                .defineInRange("knockback", 0.8, 0.0, 5.0);
        builder.pop();

        builder.push("gran_rey_cero");
        GRAN_REY_CERO_PRIVARON_FIRES = builder
                .comment("Whether a Privaron Espada (an Arrancar that lost its seat) may fire a Gran Rey Cero too. Otherwise"
                        + " only the Espada have it; [arrancar.ranks] says who holds a seat.")
                .define("privaron_fires", false);
        GRAN_REY_CERO_DAMAGE_MULTIPLIER = builder
                .comment("How many times the Arrancar's own Cero a Gran Rey Cero deals, before the release.")
                .defineInRange("damage_multiplier", 3.0, 1.0, 10.0);
        GRAN_REY_CERO_MAX_DAMAGE = builder
                .comment("Most damage a sealed Gran Rey Cero deals. Resurrección multiplies after the cap, as for the Cero,"
                        + " but never past 1000.")
                .defineInRange("max_damage", 240.0, 1.0, 1000.0);
        GRAN_REY_CERO_CHARGE_MULTIPLIER = builder
                .comment("What the gather time of the Cero of the form the Arrancar rose from is multiplied by. A Gran Rey"
                        + " Cero fires itself when full; let go sooner, it scatters, the blood spent.")
                .defineInRange("charge_multiplier", 1.0, 0.25, 4.0);
        GRAN_REY_CERO_RANGE = builder
                .comment("Blocks a Gran Rey Cero reaches.")
                .defineInRange("range", 64.0, 8.0, 128.0);
        GRAN_REY_CERO_RADIUS = builder
                .comment("Half-width of the beam in blocks.")
                .defineInRange("radius", 2.0, 0.5, 8.0);
        GRAN_REY_CERO_BLAST_RADIUS = builder
                .comment("Radius of the blast where it strikes a block.")
                .defineInRange("blast_radius", 4.0, 0.0, 16.0);
        GRAN_REY_CERO_MAX_BLOCKS = builder
                .comment("Most blocks one blast can break.")
                .defineInRange("max_blocks", 48, 0, 256);
        GRAN_REY_CERO_BREAKS_BLOCKS = builder
                .comment("Whether a Gran Rey Cero blasts soft blocks where it strikes ([menos] cero_breaks_blocks, mob"
                        + " griefing and the right to build there must allow it too).")
                .define("breaks_blocks", true);
        GRAN_REY_CERO_KNOCKBACK = builder
                .comment("Extra knockback along the beam: a Vasto Lorde-born Arrancar's Cero has 0.8.")
                .defineInRange("knockback", 1.6, 0.0, 10.0);
        GRAN_REY_CERO_COST_FRACTION = builder
                .comment("Share of maximum reiryoku a Gran Rey Cero costs when it fires: 0.4 is 640 at 1600. One that"
                        + " scatters costs none.")
                .defineInRange("cost_fraction", 0.4, 0.0, 1.0);
        GRAN_REY_CERO_MIN_COST = builder
                .comment("Least reiryoku a Gran Rey Cero costs.")
                .defineInRange("min_cost", 50.0, 0.0, 10_000.0);
        GRAN_REY_CERO_COOLDOWN_SECONDS = builder
                .comment("Seconds after a Gran Rey Cero fires before the next. Logging out does not skip it.")
                .defineInRange("cooldown_seconds", 60, 1, 3600);
        GRAN_REY_CERO_BLOOD_HEALTH = builder
                .comment("Health the Arrancar's own blood costs when the gather starts (4 is 2 hearts). Nothing softens it,"
                        + " and creative pays none.")
                .defineInRange("blood_health", 4.0, 0.0, 20.0);
        GRAN_REY_CERO_MIN_HEALTH_LEFT = builder
                .comment("Health that must remain after the blood is spilt, or the Gran Rey Cero is refused, so it can"
                        + " never kill.")
                .defineInRange("min_health_left", 4.0, 1.0, 40.0);
        builder.pop();

        builder.push("ranks");
        ESPADA_MIN_MAX_REIRYOKU = builder
                .comment("Maximum reiryoku an Arrancar needs to win a seat among the Espada, what the fall adds counted. No"
                        + " strength gives a seat by itself: a named Espada of Las Noches holds each of the ten, and the"
                        + " Arrancar that did one the most harm by its fall holds its seat until it may come again. A Caja"
                        + " Negación (arrancar.caja) also measures a soul against this. (This was [arrancar.gran_rey_cero] min_max_reiryoku.)")
                .defineInRange("espada_min_max_reiryoku", 1000.0, 0.0, 10_000.0);
        RANK_ABSENT_HOURS = builder
                .comment("Hours of the server running an Arrancar may stay away before it gives up its seat, and its"
                        + " Número once all 89 are in use. 0 keeps them for the absent forever.")
                .defineInRange("absent_hours", 168, 0, 8760);
        PRIVARON_ESPADA = builder
                .comment("Whether an Arrancar that loses its seat becomes a Privaron Espada, numbered 100 and the last digit"
                        + " of its old seat, rather than going back to its Número.")
                .define("privaron_espada", true);
        NUMERO_TATTOO = builder
                .comment("Whether a Número's number is tattooed on its body too. Canon shows only the Espada's (and a"
                        + " Privaron Espada keeps its old seat's).")
                .define("numero_tattoo", false);
        builder.pop();

        builder.push("npc");
        ARRANCAR_NPC_ARRIVALS = builder
                .comment("Whether Arrancar ever come through a Garganta that opens by chance, in place of Hollows.")
                .define("arrivals", true);
        ARRANCAR_NPC_NIGHT_ONLY = builder
                .comment("Whether Arrancar come only at night.")
                .define("night_only", true);
        ARRANCAR_NPC_ARRIVAL_SHARE = builder
                .comment("Share of the Garganta arrivals for a soul they would come for that bring Arrancar instead of"
                        + " Hollows: 0.04 is one in 25.")
                .defineInRange("arrival_share", 0.04, 0.0, 1.0);
        ARRANCAR_NPC_MIN_REIATSU = builder
                .comment("Maximum reiryoku a soul needs to draw Arrancar at all.")
                .defineInRange("min_reiatsu", 600.0, 0.0, 10_000.0);
        ARRANCAR_NPC_GROUP_MIN_REIATSU = builder
                .comment("Maximum reiryoku a soul needs to draw a Privaron Espada and its Fracción.")
                .defineInRange("group_min_reiatsu", 1000.0, 0.0, 10_000.0);
        ARRANCAR_NPC_GROUP_SHARE = builder
                .comment("Share of the Arrancar arrivals for such a soul that are a Privaron Espada and its Fracción, not"
                        + " a lone Número.")
                .defineInRange("group_share", 0.5, 0.0, 1.0);
        ARRANCAR_NPC_FRACCION_MIN = builder
                .comment("Fewest Números a Privaron Espada brings as its Fracción.")
                .defineInRange("fraccion_min", 2, 1, 8);
        ARRANCAR_NPC_FRACCION_MAX = builder
                .comment("Most Números a Privaron Espada brings as its Fracción (fraccion_min if this is less).")
                .defineInRange("fraccion_max", 4, 1, 8);
        ARRANCAR_NPC_MAX_ALIVE = builder
                .comment("Arrancar NPCs alive in loaded chunks across the server before no more come by chance. A"
                        + " Fracción is cut to fit.")
                .defineInRange("max_alive", 8, 1, 64);
        ARRANCAR_NPC_SPACING = builder
                .comment("Blocks from the soul within which another Arrancar keeps more from coming by chance.")
                .defineInRange("spacing", 96.0, 0.0, 512.0);
        ARRANCAR_NPC_LIFETIME_MINUTES = builder
                .comment("Minutes Arrancar that came through a Garganta stay before they leave through one. 0: no set"
                        + " time, though they still leave once idle.")
                .defineInRange("lifetime_minutes", 8, 0, 1440);
        ARRANCAR_NPC_IDLE_LEAVE_SECONDS = builder
                .comment("Seconds such an Arrancar stays with no prey and no aware soul within 32 blocks before it leaves."
                        + " 0: never.")
                .defineInRange("idle_leave_seconds", 60, 0, 3600);
        ARRANCAR_NPC_FOLLOW_RANGE = builder
                .comment("Blocks an Arrancar notices and follows its prey from.")
                .defineInRange("follow_range", 40.0, 8.0, 128.0);
        ARRANCAR_NPC_DAMAGE_MULTIPLIER = builder
                .comment("What the blade, Bala and Cero damage of every Arrancar NPC is multiplied by.")
                .defineInRange("damage_multiplier", 1.0, 0.1, 10.0);
        ARRANCAR_NPC_FIRST_CERO_SECONDS = builder
                .comment("Seconds after it appears before an Arrancar's first Cero, and up to 2 more at random.")
                .defineInRange("first_cero_seconds", 4, 0, 60);
        ARRANCAR_NPC_CERO_RANGE = builder
                .comment("Furthest an Arrancar fires a Cero, in blocks.")
                .defineInRange("cero_range", 32.0, 4.0, 96.0);
        ARRANCAR_NPC_CERO_MIN_RANGE = builder
                .comment("Nearest, in blocks across the ground, an Arrancar fires a Cero; closer, it uses the blade.")
                .defineInRange("cero_min_range", 6.0, 0.0, 32.0);
        ARRANCAR_NPC_CERO_AIM_LOCK_TICKS = builder
                .comment("Ticks before an Arrancar's Cero fires when its aim stops following the prey: 10 is half a"
                        + " second to step aside.")
                .defineInRange("cero_aim_lock_ticks", 10, 0, 100);
        ARRANCAR_NPC_CERO_BREAKS_BLOCKS = builder
                .comment("Whether an Arrancar's Cero blasts soft blocks where it strikes ([menos] cero_breaks_blocks and"
                        + " mob griefing must allow it too).")
                .define("cero_breaks_blocks", true);
        ARRANCAR_NPC_BALA_MIN_RANGE = builder
                .comment("Nearest an Arrancar fires a Bala, in blocks; the furthest is the Bala's own reach,"
                        + " [arrancar.bala] range.")
                .defineInRange("bala_min_range", 5.0, 0.0, 24.0);
        ARRANCAR_NPC_SONIDO_MIN_RANGE = builder
                .comment("Nearest prey an Arrancar closes on by Sonído, in blocks.")
                .defineInRange("sonido_min_range", 6.0, 2.0, 32.0);
        ARRANCAR_NPC_SONIDO_MAX_RANGE = builder
                .comment("Furthest prey an Arrancar closes on by Sonído, in blocks.")
                .defineInRange("sonido_max_range", 16.0, 2.0, 32.0);
        ARRANCAR_NPC_SONIDO_DODGE_CHANCE = builder
                .comment("Chance a blow from within 4 blocks makes an Arrancar Sonído aside, when its Sonído is ready.")
                .defineInRange("sonido_dodge_chance", 0.25, 0.0, 1.0);
        ARRANCAR_NPC_SONIDO_DODGE_BLOCKS = builder
                .comment("Blocks such a dodge goes, at most as far as its Sonído reaches.")
                .defineInRange("sonido_dodge_blocks", 6.0, 1.0, 16.0);
        ARRANCAR_NPC_FOLLOW_DISTANCE = builder
                .comment("Blocks from its leader a Fracción with no prey walks back to within.")
                .defineInRange("follow_distance", 6.0, 2.0, 32.0);
        ARRANCAR_NPC_CATCH_UP_DISTANCE = builder
                .comment("Blocks from its leader beyond which a Fracción catches up by Sonído.")
                .defineInRange("catch_up_distance", 12.0, 4.0, 64.0);
        ARRANCAR_NPC_LEADER_HOLDS_BACK = builder
                .comment("Whether a Privaron Espada lets its Fracción fight first, and joins in only when hurt, when its"
                        + " prey comes close, or when none of its Fracción is near.")
                .define("leader_holds_back", true);
        ARRANCAR_NPC_LEADER_JOINS_WITHIN = builder
                .comment("Blocks from a holding-back leader within which its prey makes it fight.")
                .defineInRange("leader_joins_within", 4.0, 0.0, 32.0);
        ARRANCAR_NPC_GUARD_RANGE = builder
                .comment("Blocks within which one of its Fracción must be for a leader to hold back.")
                .defineInRange("guard_range", 16.0, 4.0, 64.0);
        ARRANCAR_NPC_BARE_CHESTED_SHARE = builder
                .comment("Share of Arrancar that wear no jacket, showing the hole.")
                .defineInRange("bare_chested_share", 0.25, 0.0, 1.0);
        ARRANCAR_NPC_UNIFORM_DROP_CHANCE = builder
                .comment("Chance an Arrancar that dies within 5 seconds of a player's blow drops one piece of the"
                        + " uniform it wore.")
                .defineInRange("uniform_drop_chance", 0.05, 0.0, 1.0);
        ARRANCAR_NPC_RECALL = builder
                .comment("Whether a beaten Privaron Espada may be lifted away by Negación, with its Fracción.")
                .define("recall", true);
        ARRANCAR_NPC_RECALL_HEALTH = builder
                .comment("Share of its maximum health at or below which a Privaron Espada has its one chance of a"
                        + " recall: 0.3 is 45 of 150 (22.5 hearts).")
                .defineInRange("recall_health", 0.3, 0.01, 1.0);
        ARRANCAR_NPC_RECALL_CHANCE = builder
                .comment("Chance of that one roll.")
                .defineInRange("recall_chance", 0.5, 0.0, 1.0);
        ARRANCAR_NPC_RECALL_REACH = builder
                .comment("Blocks from the leader within which its Fracción are lifted away with it.")
                .defineInRange("recall_reach", 32.0, 4.0, 64.0);
        ARRANCAR_NPC_NUMERO = npcKind(builder, "numero", "a Número", 60.0, 4.0, 0.0, 0.30, 0.3, 500.0, 900.0, 0.3, 0.0,
                12.0, 30, 12, 40, 60, 40);
        ARRANCAR_NPC_PRIVARON = npcKind(builder, "privaron", "a Privaron Espada", 150.0, 8.0, 4.0, 0.32, 0.5, 1100.0,
                1400.0, 0.0, 0.5, 18.0, 24, 9, 30, 40, 80);
        builder.pop();

        builder.push("caja");
        CAJA_ENABLED = builder
                .comment("Whether the seated Espada carry a Caja Negación. Off: none is given, any carried crumbles, and"
                        + " none can be used.")
                .define("enabled", true);
        CAJA_MAX_SECONDS = builder
                .comment("Seconds a Caja Negación holds a soul of at most full_share of an Espada's strength"
                        + " (espada_min_max_reiryoku).")
                .defineInRange("max_seconds", 60, 5, 600);
        CAJA_MIN_SECONDS = builder
                .comment("Seconds it holds a soul at or past an Espada's strength. Between the two the time falls in a"
                        + " straight line.")
                .defineInRange("min_seconds", 10, 1, 600);
        CAJA_ESPADA_SECONDS = builder
                .comment("Seconds it holds a seated Espada, whatever its strength: it was never made for use between"
                        + " Espada.")
                .defineInRange("espada_seconds", 5, 1, 600);
        CAJA_FULL_SHARE = builder
                .comment("Share of espada_min_max_reiryoku up to which a soul is held the full max_seconds.")
                .defineInRange("full_share", 0.5, 0.0, 1.0);
        CAJA_COOLDOWN_SECONDS = builder
                .comment("Seconds before an Espada's Caja Negación can be used again, kept across a relog. Creative"
                        + " players need not wait.")
                .defineInRange("cooldown_seconds", 300, 0, 3600);
        CAJA_REISSUE_MINUTES = builder
                .comment("Minutes a seated Espada goes without its Caja Negación before a new one is given. 0 never gives"
                        + " another.")
                .defineInRange("reissue_minutes", 10, 0, 1440);
        CAJA_PVP = builder
                .comment("Whether it can shut away a player at all (a Hollow or an Arrancar). The server's PvP rule and"
                        + " teams still apply.")
                .define("pvp", true);
        CAJA_FROM_BEHIND = builder
                .comment("Whether it must be used from behind or the side, outside the target's 120-degree view; never"
                        + " needed on one's own Fracción.")
                .define("from_behind", true);
        builder.pop();

        builder.push("fraccion");
        FRACCION_MAX = builder
                .comment("Most Números one Espada may hold as its Fracción. 0 turns the Fracción off.")
                .defineInRange("max_fraccion", 3, 0, 6);
        FRACCION_YIELD_HEALTH = builder
                .comment("Share of its health at or below which a Número struck by a seated Espada kneels to it: 0.3 is"
                        + " 18 of 60 (9 hearts).")
                .defineInRange("yield_health", 0.3, 0.05, 1.0);
        FRACCION_YIELD_SECONDS = builder
                .comment("Seconds a kneeling Número waits to be taken with an empty hand before it stands again.")
                .defineInRange("yield_seconds", 30, 5, 300);
        FRACCION_FOLLOW_LEASH = builder
                .comment("Blocks from its Espada beyond which a Fracción stops following and holds its post.")
                .defineInRange("follow_leash", 64.0, 16.0, 256.0);
        FRACCION_POST_RADIUS = builder
                .comment("Blocks a Fracción strays from its post while its Espada is away, offline or in another world.")
                .defineInRange("post_radius", 8, 2, 32);
        FRACCION_HEAL_SECONDS = builder
                .comment("Seconds between each half-heart a Fracción heals while it has no target. 0 turns healing off.")
                .defineInRange("heal_seconds", 4, 0, 60);
        builder.pop();
        builder.pop();

        builder.push("visored");
        VISORED_ENABLED = builder
                .comment("Whether souls can take a Hollow in and face it at all. Off: no wound counts, the Hollow stays"
                        + " silent, the soul screen says nothing of it, no fight starts (one under way breaks off) and no"
                        + " mask goes on (one that is on comes off), but every soul keeps its Hollow for when it is"
                        + " turned on again.")
                .define("enabled", true);
        builder.push("hollowfication");
        VISORED_MIN_MAX_REIRYOKU = builder
                .comment("Maximum reiryoku a Shinigami or Substitute with a named zanpakutō needs to take a Hollow into"
                        + " its wounds.")
                .defineInRange("min_max_reiryoku", 500, 0, 100_000);
        VISORED_WOUND_HEALTH_SHARE = builder
                .comment("Share of its health at or below which a blow from a Menos-class Hollow must leave a soul to"
                        + " count as a wound: 0.25 is 5 of 20 (2.5 hearts).")
                .defineInRange("wound_health_share", 0.25, 0.05, 1.0);
        VISORED_WOUND_SPACING_SECONDS = builder
                .comment("Seconds from one counted wound to the next: a wound sooner than that does not count.")
                .defineInRange("wound_spacing_seconds", 300, 0, 86_400);
        VISORED_WOUNDS_TO_ROOT = builder
                .comment("Wounds that root the Hollow in a Shinigami's soul.")
                .defineInRange("wounds_to_root", 3, 1, 20);
        VISORED_SUBSTITUTE_WOUNDS_TO_ROOT = builder
                .comment("Wounds that root the Hollow in a Substitute's soul, for whom a blow from any Hollow counts.")
                .defineInRange("substitute_wounds_to_root", 2, 1, 20);
        VISORED_STIR_MINUTES = builder
                .comment("Minutes after rooting before the Hollow can be faced in Jinzen (20 is one Minecraft day).")
                .defineInRange("stir_minutes", 20, 0, 1_440);
        builder.pop();

        builder.push("duel");
        INNER_HOLLOW_ARENA_RADIUS = builder
                .comment("Blocks from the centre of a fight with the inner Hollow to its ring, which keeps everyone else"
                        + " out.")
                .defineInRange("arena_radius", 10, 6, 32);
        INNER_HOLLOW_TIME_LIMIT_SECONDS = builder
                .comment("Seconds before a fight with the inner Hollow is lost.")
                .defineInRange("time_limit_seconds", 180, 30, 1_800);
        INNER_HOLLOW_RETRY_MINUTES = builder
                .comment("Minutes after a lost or broken-off fight before the inner Hollow can be faced again.")
                .defineInRange("retry_minutes", 20, 0, 1_440);
        INNER_HOLLOW_HEALTH_BASE = builder
                .comment("The inner Hollow's health before it is scaled to its host (2 is a heart).")
                .defineInRange("health_base", 30.0, 1.0, 1024.0);
        INNER_HOLLOW_HEALTH_PER_ROOT_REIRYOKU = builder
                .comment("Health the inner Hollow gains per square root of its host's maximum reiryoku: 60 more at 900,"
                        + " and never more than 1,024 in all.")
                .defineInRange("health_per_root_reiryoku", 2.0, 0.0, 50.0);
        INNER_HOLLOW_BLOW_BASE = builder
                .comment("The inner Hollow's blow before it is scaled to its host and to the difficulty.")
                .defineInRange("blow_base", 2.0, 0.0, 100.0);
        INNER_HOLLOW_BLOW_PER_ROOT_REIRYOKU = builder
                .comment("Blow the inner Hollow gains per square root of its host's maximum reiryoku: 3 more at 900, and"
                        + " never more than 20 in all.")
                .defineInRange("blow_per_root_reiryoku", 0.1, 0.0, 10.0);
        INNER_HOLLOW_RANGED_SHARE = builder
                .comment("Share of a blow its host does not strike by hand (an arrow, a Getsuga Tenshō) that hurts the"
                        + " inner Hollow.")
                .defineInRange("ranged_share", 0.5, 0.0, 1.0);
        INNER_HOLLOW_MEND_PER_SECOND = builder
                .comment("Health the inner Hollow mends each second once 5 seconds pass without a blow from its host.")
                .defineInRange("mend_per_second", 1.0, 0.0, 100.0);
        INNER_HOLLOW_LOSS_HEALTH = builder
                .comment("The host's health at which the inner Hollow's last blow stops and the fight is lost, and below"
                        + " which no blow takes it while the Hollow holds its body ([visored.hold]), so neither kills: 2 is"
                        + " one heart.")
                .defineInRange("loss_health", 2.0, 1.0, 20.0);
        builder.pop();

        builder.push("spar");
        VISORED_SPAR_HEALTH = builder
                .comment("The health of one of the eight Visored in a fight under their warehouse, times what [gotei] bout_health",
                        "makes a division's officer's. Each of them is a little stronger or weaker than that.")
                .defineInRange("health", 2.4, 0.1, 10.0);
        VISORED_SPAR_BLOW = builder
                .comment("Its blow there, times what [gotei] bout_blow makes an officer's. Its mask adds to that.")
                .defineInRange("blow", 0.8, 0.0, 10.0);
        VISORED_SPAR_VICTORY_SHARE = builder
                .comment("The share of its maximum reiryoku a soul grows by as it beats each of them for the first time.")
                .defineInRange("victory_share", 0.04, 0.0, 10.0);
        builder.pop();

        // What a Visored has of each of the eight it has beaten (MaskLesson).
        builder.push("lessons");
        LESSON_CERO = builder
                .comment("Shinji's: how much more harm a Visored's Cero does.")
                .defineInRange("shinji_cero", 0.25, 0.0, 10.0);
        LESSON_SOONER = builder
                .comment("Hiyori's: how much shorter the wait between two masks is, as a share of it.")
                .defineInRange("hiyori_sooner", 0.25, 0.0, 1.0);
        LESSON_HARDER = builder
                .comment("Love's: how much harder a blow in the mask is.")
                .defineInRange("love_harder", 0.15, 0.0, 10.0);
        LESSON_CHEAPER = builder
                .comment("Rose's: how much less reiryoku the mask drains, as a share of it.")
                .defineInRange("rose_cheaper", 0.25, 0.0, 1.0);
        LESSON_FASTER = builder
                .comment("Lisa's: the movement speed the mask adds besides its own, as a share of base speed.")
                .defineInRange("lisa_faster", 0.10, 0.0, 2.0);
        LESSON_TOUGHER = builder
                .comment("Kensei's: how much more the mask takes before it shatters.")
                .defineInRange("kensei_tougher", 0.5, 0.0, 10.0);
        LESSON_LONGER = builder
                .comment("Mashiro's: how much longer the mask lasts, past its longest too.")
                .defineInRange("mashiro_longer", 0.5, 0.0, 10.0);
        LESSON_BARRIER = builder
                .comment("Hachigen's: whether the first blow of a creature's after the mask is put on does nothing.")
                .define("hachigen_barrier", true);
        builder.pop();

        builder.push("mask");
        VISORED_MASK_COST_SHARE = builder
                .comment("Share of maximum reiryoku paid to call the mask.")
                .defineInRange("cost_share", 0.10, 0.0, 1.0);
        VISORED_MASK_MIN_COST = builder
                .comment("The least it costs to call.")
                .defineInRange("min_cost", 10.0, 0.0, 1_000.0);
        VISORED_MASK_DRAIN_SHARE_PER_SECOND = builder
                .comment("Share of maximum reiryoku drained each second it is on, less with Reiatsu Control as Shikai's"
                        + " is.")
                .defineInRange("drain_share_per_second", 0.004, 0.0, 0.1);
        VISORED_MASK_BASE_SECONDS = builder
                .comment("How long a first mask lasts.")
                .defineInRange("base_seconds", 11, 1, 3_600);
        VISORED_MASK_SECONDS_PER_MINUTE_WORN = builder
                .comment("Seconds a mask gains for every minute masks have been worn.")
                .defineInRange("seconds_per_minute_worn", 3.0, 0.0, 600.0);
        VISORED_MASK_MAX_SECONDS = builder
                .comment("The longest a mask lasts. The top of the range is Mashiro's 15 hours.")
                .defineInRange("max_seconds", 180, 1, 54_000);
        VISORED_MASK_MIN_WAIT_SECONDS = builder
                .comment("The least wait after taking it off. The wait is otherwise as long as it was worn.")
                .defineInRange("min_wait_seconds", 3, 0, 600);
        VISORED_MASK_CRUMBLE_WAIT_SECONDS = builder
                .comment("The least wait after it crumbles, runs dry or shatters.")
                .defineInRange("crumble_wait_seconds", 60, 0, 3_600);
        VISORED_MASK_SPEED_BONUS = builder
                .comment("Movement speed added, as a share of base speed.")
                .defineInRange("speed_bonus", 0.25, 0.0, 2.0);
        VISORED_MASK_DAMAGE_MULTIPLIER = builder
                .comment("Melee damage multiplier.")
                .defineInRange("damage_multiplier", 1.5, 1.0, 5.0);
        VISORED_MASK_REIATSU_MULTIPLIER = builder
                .comment("Reiatsu multiplier, for the reiatsu difference and every sense of it.")
                .defineInRange("reiatsu_multiplier", 1.5, 1.0, 10.0);
        VISORED_MASK_SHATTER_HEALTH_SHARE = builder
                .comment("Share of maximum health lost to blows in one wearing that shatters it; half of it cracks it.")
                .defineInRange("shatter_health_share", 0.30, 0.05, 10.0);
        builder.pop();

        builder.push("arts");
        VISORED_CERO_AFTER_MINUTES_WORN = builder
                .comment("Minutes of masks worn, in all, before a masked Visored can fire a Cero. 0 gives it with the first"
                        + " mask.")
                .defineInRange("cero_after_minutes_worn", 10, 0, 1_440);
        VISORED_CERO_DAMAGE_SHARE = builder
                .comment("The masked Cero's damage, as a share of a Gillian player's Cero at the same maximum reiryoku.")
                .defineInRange("cero_damage_share", 0.8, 0.0, 5.0);
        VISORED_CERO_COST_SHARE = builder
                .comment("Share of maximum reiryoku it costs when it fires, never less than [hollow_evolution]"
                        + " cero_min_cost.")
                .defineInRange("cero_cost_share", 0.15, 0.0, 1.0);
        VISORED_CERO_RADIUS = builder
                .comment("Its half-width in blocks. Its blast, the blocks it breaks and its push grow with it.")
                .defineInRange("cero_radius", 2.0, 0.1, 8.0);
        VISORED_BLACK_GETSUGA_MULTIPLIER = builder
                .comment("Damage multiplier of a Getsuga Tenshō loosed with the mask on: the black one.")
                .defineInRange("black_getsuga_multiplier", 1.5, 1.0, 5.0);
        builder.pop();

        builder.push("hold");
        VISORED_TAKEOVER_CHANCE = builder
                .comment("Chance that a blow which brings a soul whose Hollow is rooted but not beaten from above"
                        + " health_share of its health to that or less, in a fight, lets the Hollow seize its body. 0 leaves"
                        + " only chance_after_getsuga.")
                .defineInRange("chance", 0.35, 0.0, 1.0);
        VISORED_TAKEOVER_CHANCE_AFTER_GETSUGA = builder
                .comment("The chance instead, when higher, within getsuga_window_seconds of the soul loosing a Getsuga"
                        + " Tenshō: reaching for the blade's power lets the Hollow in.")
                .defineInRange("chance_after_getsuga", 0.6, 0.0, 1.0);
        VISORED_TAKEOVER_GETSUGA_WINDOW_SECONDS = builder
                .comment("Seconds after a Getsuga Tenshō during which chance_after_getsuga is used. 0 turns it off.")
                .defineInRange("getsuga_window_seconds", 30, 0, 600);
        VISORED_TAKEOVER_HEALTH_SHARE = builder
                .comment("Share of maximum health a blow must bring the soul to, from above it: 0.2 is 2 hearts of 10.")
                .defineInRange("health_share", 0.2, 0.01, 1.0);
        VISORED_TAKEOVER_SPACING_SECONDS = builder
                .comment("Seconds from the start of one takeover, of either kind, before another can start. Not saved: it"
                        + " starts over on logging in.")
                .defineInRange("spacing_seconds", 120, 0, 3_600);
        VISORED_TAKEOVER_SECONDS = builder
                .comment("Seconds the Hollow holds the body, unless the Hollow Mask key tears its mask off sooner.")
                .defineInRange("seconds", 10, 1, 120);
        VISORED_TAKEOVER_DAMAGE_BONUS = builder
                .comment("Melee damage added while the Hollow holds the body, as a share of all of it (0.3 is 30% more).")
                .defineInRange("damage_bonus", 0.3, 0.0, 5.0);
        VISORED_TAKEOVER_HEAL_PER_SECOND = builder
                .comment("Health healed each whole second the Hollow holds the body: 1 is half a heart.")
                .defineInRange("heal_per_second", 1.0, 0.0, 20.0);
        VISORED_TAKEOVER_WEARINESS_SECONDS = builder
                .comment("Seconds of Slowness and Weakness after the Hollow lets go or its mask is torn off. 0 for none.")
                .defineInRange("weariness_seconds", 10, 0, 120);
        VISORED_TAKEOVER_MASKED_HEALTH_SHARE = builder
                .comment("A Visored who looses the black Getsuga Tenshō at this share of maximum health or less loses"
                        + " control to its Hollow (0.25 is 2½ hearts of 10). 0 turns it off.")
                .defineInRange("masked_health_share", 0.25, 0.0, 1.0);
        VISORED_TAKEOVER_MASKED_SECONDS = builder
                .comment("Seconds a Visored's Hollow holds the body when it loses control behind the mask.")
                .defineInRange("masked_seconds", 5, 1, 120);
        VISORED_FALL_INTO_HOLLOW = builder
                .comment("Whether losing the fight with the inner Hollow losses_to_fall times makes the soul a Hollow, its"
                        + " Shinigami power gone under the mask. Off, a loss only puts the next fight off.")
                .define("fall_into_hollow", false);
        VISORED_LOSSES_TO_FALL = builder
                .comment("With fall_into_hollow on: a fight lost that brings the soul's count of losses to this or past it"
                        + " makes it a Hollow.")
                .defineInRange("losses_to_fall", 3, 1, 100);
        builder.pop();

        builder.comment("A Visored's Hollow whole: horned, long-haired and healing fast, as Ichigo's came out against Ulquiorra.")
                .push("full");
        FULL_HOLLOW_ENABLED = builder
                .comment("Whether a Visored's Hollow can come out whole.")
                .define("enabled", true);
        FULL_HOLLOW_MASKS_WORN_MINUTES = builder
                .comment("Minutes masks have to be worn, in all, before the Hollow can come out whole.")
                .defineInRange("masks_worn_minutes", 20, 0, 1440);
        FULL_HOLLOW_BRINK = builder
                .comment("It first comes by itself, as a blow would leave no more than this share of maximum health. That blow does"
                        + " nothing, and health fills.")
                .defineInRange("brink_health_share", 0.2, 0.0, 1.0);
        FULL_HOLLOW_WILD_SECONDS = builder
                .comment("Seconds it holds the body when it comes by itself, striking whatever fights its host.")
                .defineInRange("wild_seconds", 15, 1, 120);
        FULL_HOLLOW_STIR_MINUTES = builder
                .comment("Minutes after that before it can be fought for in Jinzen.")
                .defineInRange("stir_minutes", 5, 0, 1440);
        FULL_HOLLOW_GROWTH = builder
                .comment("Share of maximum reiryoku that beating it whole adds, once.")
                .defineInRange("reiryoku_growth", 0.1, 0.0, 5.0);
        FULL_HOLLOW_DUEL_HEALTH = builder
                .comment("What the inner Hollow's health is multiplied by when it is fought whole.")
                .defineInRange("duel_health_multiplier", 1.75, 0.1, 20.0);
        FULL_HOLLOW_DUEL_BLOW = builder
                .comment("What its blow is multiplied by then.")
                .defineInRange("duel_blow_multiplier", 1.25, 0.1, 20.0);
        FULL_HOLLOW_DUEL_SECONDS = builder
                .comment("Seconds that fight may take before it is lost.")
                .defineInRange("duel_seconds", 240, 10, 3600);
        FULL_HOLLOW_MIN_FRACTION = builder
                .comment("Share of maximum reiryoku needed to call the whole form once it is won.")
                .defineInRange("min_fraction", 0.4, 0.0, 1.0);
        FULL_HOLLOW_COST_FRACTION = builder
                .comment("Share of maximum reiryoku it costs to call; the mask comes with it for nothing.")
                .defineInRange("cost_fraction", 0.2, 0.0, 1.0);
        FULL_HOLLOW_BASE_SECONDS = builder
                .comment("Seconds the first one called lasts.")
                .defineInRange("base_seconds", 20, 1, 3600);
        FULL_HOLLOW_SECONDS_PER_MINUTE_WORN = builder
                .comment("Seconds more for every minute it has been worn.")
                .defineInRange("seconds_per_minute_worn", 5.0, 0.0, 600.0);
        FULL_HOLLOW_MAX_SECONDS = builder
                .comment("The longest it lasts, in seconds.")
                .defineInRange("max_seconds", 90, 1, 3600);
        FULL_HOLLOW_COOLDOWN_SECONDS = builder
                .comment("Seconds after one ends before the next.")
                .defineInRange("cooldown_seconds", 300, 0, 7200);
        FULL_HOLLOW_DRAIN_MULTIPLIER = builder
                .comment("What the mask's drain is multiplied by in the whole form.")
                .defineInRange("drain_multiplier", 3.0, 0.0, 20.0);
        FULL_HOLLOW_HEALTH_BONUS = builder
                .comment("Maximum health the whole form adds.")
                .defineInRange("health_bonus", 20.0, 0.0, 1000.0);
        FULL_HOLLOW_SPEED_BONUS = builder
                .comment("Share of walking speed it adds, in the mask's place.")
                .defineInRange("speed_bonus", 0.4, 0.0, 5.0);
        FULL_HOLLOW_DAMAGE_MULTIPLIER = builder
                .comment("What it multiplies melee damage by, in the mask's place.")
                .defineInRange("damage_multiplier", 2.0, 1.0, 20.0);
        FULL_HOLLOW_REIATSU_MULTIPLIER = builder
                .comment("What it weighs the soul's reiatsu by, in the mask's place.")
                .defineInRange("reiatsu_multiplier", 2.5, 1.0, 20.0);
        FULL_HOLLOW_REGENERATION = builder
                .comment("Share of maximum health it heals each second, by High-Speed Regeneration.")
                .defineInRange("regeneration_per_second", 0.03, 0.0, 1.0);
        FULL_HOLLOW_SHATTER_HEALTH_SHARE = builder
                .comment("Share of maximum health blows have to take in one wearing to break a horn, which ends it, in the mask's place.")
                .defineInRange("shatter_health_share", 1.0, 0.01, 100.0);
        FULL_HOLLOW_KNOCKBACK_RESISTANCE = builder
                .comment("Knockback resistance it gives.")
                .defineInRange("knockback_resistance", 0.5, 0.0, 1.0);
        builder.comment("What it can do while its host leads it.").push("arts");
        FULL_HOLLOW_CERO_DAMAGE = builder
                .comment("What the masked Cero's damage is multiplied by when it is fired from the horns.")
                .defineInRange("cero_damage_multiplier", 2.0, 0.0, 20.0);
        FULL_HOLLOW_CERO_GATHER = builder
                .comment("What the time it takes to gather is multiplied by.")
                .defineInRange("cero_gather_multiplier", 0.5, 0.0, 10.0);
        FULL_HOLLOW_BLACK_GETSUGA_MULTIPLIER = builder
                .comment("What it multiplies a Getsuga Tensho's damage by, in the mask's place. One gathered in full takes a Cero"
                        + " with it, if the Cero has had its rest and can be paid for.")
                .defineInRange("black_getsuga_multiplier", 2.0, 1.0, 20.0);
        FULL_HOLLOW_SONIDO_DISTANCE = builder
                .comment("What the reach of the host's flash step is multiplied by for its Sonido.")
                .defineInRange("sonido_distance_multiplier", 1.5, 0.1, 10.0);
        FULL_HOLLOW_SONIDO_REST = builder
                .comment("What the wait between two flash steps is multiplied by.")
                .defineInRange("sonido_wait_multiplier", 0.5, 0.0, 10.0);
        FULL_HOLLOW_ROAR_RADIUS = builder
                .comment("How far its roar throws foes back and turns arrows round, in blocks.")
                .defineInRange("roar_radius", 8.0, 0.5, 32.0);
        FULL_HOLLOW_ROAR_DAMAGE = builder
                .comment("The roar's damage, as a share of its Cero's.")
                .defineInRange("roar_damage_share", 0.3, 0.0, 10.0);
        FULL_HOLLOW_ROAR_PUSH = builder
                .comment("How hard the roar pushes.")
                .defineInRange("roar_push", 1.8, 0.0, 10.0);
        FULL_HOLLOW_ROAR_SLOW_SECONDS = builder
                .comment("Seconds the roar leaves foes slowed.")
                .defineInRange("roar_slow_seconds", 3, 0, 60);
        FULL_HOLLOW_ROAR_COST = builder
                .comment("Share of maximum reiryoku a roar costs.")
                .defineInRange("roar_cost_fraction", 0.05, 0.0, 1.0);
        FULL_HOLLOW_ROAR_COOLDOWN_SECONDS = builder
                .comment("Seconds from one roar to the next.")
                .defineInRange("roar_cooldown_seconds", 15, 0, 3600);
        builder.pop();
        builder.pop();
        builder.pop();

        builder.push("travel");
        builder.push("senkaimon");
        SENKAIMON_UNLOCK_SECONDS = builder
                .comment("Seconds the Gate key is held, the blade turned like a key, before a Senkaimon opens.")
                .defineInRange("unlock_seconds", 1.5, 0.05, 10.0);
        SENKAIMON_OPEN_SECONDS = builder
                .comment("Seconds a Senkaimon stays open.")
                .defineInRange("open_seconds", 30, 5, 300);
        SENKAIMON_COST_SHARE = builder
                .comment("Share of maximum reiryoku a Senkaimon costs its opener as it opens (0.05 is 5%).")
                .defineInRange("cost_share", 0.05, 0.0, 1.0);
        SENKAIMON_MIN_COST = builder
                .comment("The least reiryoku a Senkaimon costs.")
                .defineInRange("min_cost", 5.0, 0.0, 10_000.0);
        SENKAIMON_COOLDOWN_SECONDS = builder
                .comment("Seconds before the same soul can open another Senkaimon. Creative mode never waits or pays.")
                .defineInRange("cooldown_seconds", 30, 0, 3_600);
        BUTTERFLY_REISSUE_DAYS = builder
                .comment("Game days before the Academy instructor hands the same soul another Jigokuchō (a new day comes"
                        + " each morning, or every 20 minutes of play). 0 hands one whenever none is carried.")
                .defineInRange("butterfly_reissue_days", 1, 0, 30);
        builder.pop();
        builder.push("garganta");
        GARGANTA_HOLD_SECONDS = builder
                .comment("Seconds the Gate key is held, tearing at the air, before a Garganta opens. A Gillian, Adjuchas or"
                        + " Vasto Lorde Hollow or an Arrancar opens one.")
                .defineInRange("hold_seconds", 1.0, 0.05, 10.0);
        GARGANTA_OPEN_SECONDS = builder
                .comment("Seconds a Garganta stays, from the moment it starts to open.")
                .defineInRange("open_seconds", 20, 5, 300);
        GARGANTA_COST_SHARE = builder
                .comment("Share of maximum reiryoku a Garganta costs its opener as it opens (0.05 is 5%).")
                .defineInRange("cost_share", 0.05, 0.0, 1.0);
        GARGANTA_MIN_COST = builder
                .comment("The least reiryoku a Garganta costs.")
                .defineInRange("min_cost", 5.0, 0.0, 10_000.0);
        GARGANTA_COOLDOWN_SECONDS = builder
                .comment("Seconds before the same soul can open another Garganta. Creative mode never waits or pays.")
                .defineInRange("cooldown_seconds", 30, 0, 3_600);
        builder.pop();
        builder.push("dangai");
        DANGAI_KOTOTSU_DELAY_SECONDS = builder
                .comment("Seconds after the first soul of a crossing enters its Dangai lane before the Kōtotsu sets out"
                        + " down the lane behind it.")
                .defineInRange("kototsu_delay_seconds", 10, 0, 600);
        DANGAI_KOTOTSU_SPEED = builder
                .comment("Blocks a second the Kōtotsu comes down a Dangai lane. A walk is about 4.3 and a sprint about 5.6.")
                .defineInRange("kototsu_speed", 7.0, 0.5, 100.0);
        DANGAI_KORYU_HOLD_SECONDS = builder
                .comment("Seconds the Kōryū, the current the Dangai's lanes are walled with, holds a soul that touches"
                        + " it. It cannot hold the same soul again until 2 seconds after it lets go.")
                .defineInRange("koryu_hold_seconds", 1.5, 0.05, 30.0);
        DANGAI_OFF_COURSE_MIN = builder
                .comment("The fewest blocks off course the Kōtotsu throws a soul it catches, measured across from where"
                        + " the lane's end would have let it out.")
                .defineInRange("off_course_min", 1_000, 0, 100_000);
        DANGAI_OFF_COURSE_MAX = builder
                .comment("The most blocks off course the Kōtotsu throws a soul it catches. Below off_course_min, the two"
                        + " swap.")
                .defineInRange("off_course_max", 2_000, 0, 100_000);
        DANGAI_EXIT_HEIGHT = builder
                .comment("Blocks over the ground a soul comes out at a Dangai lane's end, falling slowly. Under a roof it"
                        + " comes out lower, on the floor if it must.")
                .defineInRange("exit_height", 24, 0, 64);
        builder.pop();
        builder.pop();

        builder.push("soul_society");
        KONSO_INNER_BIAS = builder
                .comment("How strongly Konsō favours the Rukongai's inner districts: a soul sent there lands in district"
                        + " 1 + floor(80 u^bias) for an even chance u. 1 gives every district the same chance, as canon"
                        + " has it; at 2, half land in the first 20.")
                .defineInRange("konso_inner_bias", 2.0, 1.0, 10.0);
        KONSO_MAX_DISTRICT = builder
                .comment("The outermost Rukongai district Konsō sends a soul to. It has to walk from there to the Academy:"
                        + " from District 10 that takes three to five minutes, from District 80 ten or more. 80, as canon"
                        + " has it, lets a soul wake anywhere.")
                .defineInRange("konso_max_district", 10, 1, 80);
        HOME_WORLD_RESPAWN = builder
                .comment("Whether a soul with no spawn of its own can wake in its home world when it dies: in Soul Society,"
                        + " at the place that is home to a soul of its kind, or in Hueco Mundo, outside Las Noches for a"
                        + " Gillian, Adjuchas or Vasto Lorde Hollow and inside it for an Arrancar; off, every soul wakes"
                        + " where vanilla puts it.")
                .define("home_world_respawn", true);
        DISTRICT_NAMES = builder
                .comment("Whether the action bar names the place a soul comes into in Soul Society: Seireitei, the"
                        + " Seireiheki, or the Rukongai's district and region, with the name canon gives it where it has"
                        + " one.")
                .define("district_names", true);
        HELL_BUTTERFLIES = builder
                .comment("How many Hell Butterflies flit about each soul that sees spirits in Seireitei (0 for none). They"
                        + " come one a second, not with mob spawning off, do nothing but look the part, and none is saved.")
                .defineInRange("hell_butterflies", 10, 0, 40);
        builder.pop();

        builder.push("hueco_mundo");
        HUECO_MUNDO_HUNGER_SHARE = builder
                .comment("Share of its usual soul hunger a Hollow player loses in Hueco Mundo, standing still and in effort"
                        + " alike (0.5 is half). Healing costs the same everywhere.")
                .defineInRange("hunger_share", 0.5, 0.0, 1.0);
        HUECO_MUNDO_NATURAL_SPAWNS = builder
                .comment("Whether Hollows spawn in Hueco Mundo by themselves, in any light: basic Hollows on the dunes'"
                        + " white sand, Gillian and Adjuchas on the Forest of Menos's white sandstone, none in Peaceful."
                        + " Hueco Mundo holds at most [menos] max_alive Menos of its own, apart from the Human World's.")
                .define("natural_spawns", true);
        HUECO_MUNDO_RESIDENTS = builder
                .comment("How many Números live in Las Noches' halls at once, counted in loaded chunks (0 for none). One"
                        + " comes at a time onto the halls' floor, out of every soul's sight, never in Peaceful or with mob"
                        + " spawning off; none is saved, so the halls fill again as souls come back.")
                .defineInRange("residents", 6, 0, 24);
        HUECO_MUNDO_RESIDENT_SECONDS = builder
                .comment("Seconds between looks for a place for one more resident, while any soul is in Hueco Mundo.")
                .defineInRange("resident_seconds", 20, 5, 600);
        builder.pop();

        builder.push("nel");
        NEL_MINUTES = builder
                .comment("About how many minutes a soul that sees spirits is out on Hueco Mundo's open dunes, well outside the wall"
                        + " of Las Noches, before little Nel, Pesche and Dondochakka come by at their Endless Tag (0 for never).")
                .defineInRange("minutes", 8, 0, 1440);
        NEL_TAG_SECONDS = builder
                .comment("Seconds a soul has to catch all three in Endless Tag.")
                .defineInRange("tag_seconds", 60, 10, 600);
        NEL_DROOL = builder
                .comment("Health little Nel's drool gives back to the soul she is out with every 2 seconds, once 8 have gone by"
                        + " without a blow given or taken (0 for none).")
                .defineInRange("drool", 1.0, 0.0, 20.0);
        NEL_BROTHERS_DAMAGE = builder
                .comment("Multiplies what Pesche and Dondochakka do to whoever fights the soul Nel is out with in Hueco Mundo:"
                        + " 3 a cut, 6 a blow of the club, 22 the Cero Sincretico they fire together (0: they only come along).")
                .defineInRange("brothers_damage", 1.0, 0.0, 20.0);
        NELLIEL_MINUTES = builder
                .comment("Minutes before Nel can grow up into Nelliel again for the same soul: she does when a monster leaves it with"
                        + " less than three tenths of its health.")
                .defineInRange("nelliel_rest_minutes", 20, 0, 1440);
        NELLIEL_SECONDS = builder
                .comment("Seconds she stays grown up at most (0: she never grows up).")
                .defineInRange("nelliel_seconds", 45, 0, 600);
        NELLIEL_DAMAGE = builder
                .comment("Multiplies what Nelliel does: 7 a blow, 11 with the lance, 34 the Lanzador Verde, 20 her own Cero in the"
                        + " Cero Doble, on top of the one she swallowed.")
                .defineInRange("nelliel_damage", 1.0, 0.0, 20.0);
        BAWABAWA_SPEED = builder
                .comment("How fast Bawabawa swims through the sand with a soul on his head, in blocks a second (a sprint is 5.6).")
                .defineInRange("bawabawa_speed", 16.0, 2.0, 40.0);
        builder.pop();

        builder.push("hell");
        HELL_GATE_STAYS = builder
                .comment("Seconds the Gate of Hell stands open once it has taken its sinner, in which a player who sees spirits"
                        + " can go down into Hell by sneaking into it. 0 slams it at once, and it lets nobody in.")
                .defineInRange("gate_stays_seconds", 6, 0, 60);
        HELL_TOLL = builder
                .comment("How many sinners a soul must fell in Hell before the Gate hears it and lets it out (0 for none). A"
                        + " Togabito counts for one, a brute for two, a Kushanada for five. In Peaceful, or with togabito at 0, none is owed.")
                .defineInRange("toll", 7, 0, 1000);
        TOGABITO_NEAR = builder
                .comment("How many Togabito, the chained sinners, may be within 64 blocks of a soul in Hell before no more come"
                        + " for it (0 for none). They never come in Peaceful or with mob spawning off.")
                .defineInRange("togabito", 7, 0, 40);
        TOGABITO_SECONDS = builder
                .comment("Seconds between looks for a place for one more about each soul in Hell.")
                .defineInRange("togabito_seconds", 5, 1, 600);
        TOGABITO_HEALTH = builder
                .comment("Multiplies every Togabito's health: a wretch's 45, a lasher's 60, a brute's 130.")
                .defineInRange("togabito_health", 1.0, 0.1, 20.0);
        TOGABITO_DAMAGE = builder
                .comment("Multiplies every Togabito's blow: 8, a brute's 14, and 1.25 times that where its fists come down.")
                .defineInRange("togabito_damage", 1.0, 0.0, 20.0);
        KUSHANADA_MINUTES = builder
                .comment("How many minutes pass, on average, before a Kushanada, a giant warden of Hell, comes up for a soul there,"
                        + " while none is about (0 for never). None comes in Peaceful or with mob spawning off.")
                .defineInRange("kushanada_minutes", 4, 0, 1440);
        KUSHANADA_HEALTH = builder
                .comment("Multiplies every Kushanada's health, 360. No creature's passes 1024.")
                .defineInRange("kushanada_health", 1.0, 0.1, 2.8);
        KUSHANADA_DAMAGE = builder
                .comment("Multiplies every Kushanada's harm: 18 where its foot comes down, 22.5 in its jaws.")
                .defineInRange("kushanada_damage", 1.0, 0.0, 20.0);
        builder.pop();

        builder.push("wandenreich");
        SOLDAT_HEALTH = builder
                .comment("Multiplies the health of every Soldat, a foot soldier of the Wandenreich: an archer's 36, a blade's 48.")
                .defineInRange("soldat_health", 1.0, 0.1, 20.0);
        SOLDAT_DAMAGE = builder
                .comment("Multiplies every Soldat's harm: 6 for an archer's arrow, 8 for a blade's cut.")
                .defineInRange("soldat_damage", 1.0, 0.0, 20.0);
        STERNRITTER_HEALTH = builder
                .comment("Multiplies the health of every one of the Sternritter: Bazz-B's 420, Bambietta's 360, Äs Nödt's 340,",
                        "Mask's 440, Candice's 370, Askin's 390, Gremmy's 320; and of the emperor's own guard: Lille's 450,",
                        "Pernida's 460, Gerard's 320, of which he gets up with 224 each of the two times he does; and Haschwalth's 800.")
                .defineInRange("sternritter_health", 1.0, 0.1, 20.0);
        STERNRITTER_DAMAGE = builder
                .comment("Multiplies the harm of all their arts.")
                .defineInRange("sternritter_damage", 1.0, 0.0, 20.0);
        STERNRITTER_RETURN_DAYS = builder
                .comment("Game days, of twenty minutes whether anyone sleeps or not, before one of the Sternritter felled at home",
                        "in Silbern or Wahrwelt stands in its chamber again. 0 sets it there again at once; Yhwach then never sleeps.")
                .defineInRange("sternritter_return_days", 3, 0, 365);
        INVASION_DAYS = builder
                .comment("About how many days (of 20 minutes) pass between the invasions that come by themselves for one soul.",
                        "0 for none; a declaration of war or the command still calls one.")
                .defineInRange("invasion_days", 4.0, 0.0, 1000.0);
        INVASION_STERNRITTER = builder
                .comment("Whether one of the Sternritter comes with an invasion's last wave.")
                .define("invasion_sternritter", true);
        MEDALLION = builder
                .comment("Whether a Sternritter's medallion can steal a Bankai called out near it. Off, every stolen one goes back.")
                .define("medallion", true);
        MEDALLION_DAYS = builder
                .comment("Days (of 20 minutes) after which a stolen Bankai slips out of the medallion by itself, for a soul that",
                        "neither fells the thief nor takes Shin'eiyaku.")
                .defineInRange("medallion_days", 3, 1, 1000);
        PATROL_MINUTES = builder
                .comment("About how many minutes pass between the patrols that come for one soul. 0 for none.")
                .defineInRange("patrol_minutes", 40.0, 0.0, 100000.0);
        WANDENREICH_LEAST_REIRYOKU = builder
                .comment("The most reiryoku a soul must be able to hold before the empire comes for it by itself.")
                .defineInRange("least_reiryoku", 500, 0, 1000000);
        INVASION_LEAST_REIRYOKU = builder
                .comment("The same before an invasion comes by itself, and not only patrols: a Sternritter comes with it, whom a far",
                        "weaker soul's blows hardly hurt. A declaration of war or the command calls one for anybody.")
                .defineInRange("invasion_least_reiryoku", 1000, 0, 1000000);
        EMPERORS_SHARE = builder
                .comment("The share of its maximum reiryoku a soul grows by the first time it has fought Yhwach to his end.")
                .defineInRange("emperors_share", 0.2, 0.0, 10.0);
        GARRISON = builder
                .comment("How many Soldaten may be within 64 blocks of a soul in the Schatten Bereich before no more patrols come",
                        "about it (0 for none). They never come in Peaceful or with mob spawning off.")
                .defineInRange("garrison", 6, 0, 40);
        GARRISON_SECONDS = builder
                .comment("Seconds between looks for a street for one more patrol about each soul in the Schatten Bereich.")
                .defineInRange("garrison_seconds", 12, 1, 3600);
        builder.pop();

        builder.push("royal_guard");
        DOJO_TRAINING = builder
                .comment("Multiplies all training in the thick air about Ichibē Hyōsube's dojo in the Soul King Palace.")
                .defineInRange("dojo_training", 2.0, 1.0, 20.0);
        FEAST_SHARE = builder
                .comment("The share of its maximum reiryoku a soul grows by at each meal at Kirio Hikifune's table, one a day.")
                .defineInRange("feast_share", 0.03, 0.0, 10.0);
        FEASTS = builder
                .comment("How many of a soul's meals there make it grow. The rest only fill it.")
                .defineInRange("feasts", 10, 0, 1000000);
        REFORGED = builder
                .comment("Multiplies the cuts and the arts of a zanpakutō that Ōetsu Nimaiya has reforged.")
                .defineInRange("reforged_strength", 1.15, 1.0, 20.0);
        REFORGE_LEVELS = builder
                .comment("The levels of experience he asks for it.")
                .defineInRange("reforge_levels", 30, 0, 1000);
        ROYAL_HEALTH = builder
                .comment("The health of one of the Royal Guard in a bout, times what [gotei] bout_health makes a division's officer's.")
                .defineInRange("bout_health", 2.2, 0.1, 10.0);
        ROYAL_BLOW = builder
                .comment("Its blow in a bout, times what [gotei] bout_blow makes an officer's.")
                .defineInRange("bout_blow", 1.3, 0.0, 10.0);
        VICTORY_SHARE = builder
                .comment("The share of its maximum reiryoku a soul grows by as it beats each of the five for the first time.")
                .defineInRange("victory_share", 0.05, 0.0, 10.0);
        KINGS_SHARE = builder
                .comment("The share it grows by, once, as it kneels to the Soul King having beaten all five.")
                .defineInRange("kings_share", 0.2, 0.0, 10.0);
        builder.pop();

        builder.push("karakura");
        KARAKURA_TOWN = builder
                .comment("Whether Karakura Town is built in the Human World, near the Urahara Shop, on land nobody has lived on.",
                        "Off, a town not begun yet waits for this to be turned on; one that stands stays.")
                .define("town", true);
        TOWN_PASSERS_BY = builder
                .comment("How many people without a name are about in the town's streets by day while a player is there; fewer by"
                        + " night. 0 for empty streets.")
                .defineInRange("passers_by", 16, 0, 64);
        TOWN_LESSON_XP = builder
                .comment("Hakuda xp of Tatsuki's training, and Reiatsu Control xp of Ryūken Ishida's for a Quincy, once a day each.")
                .defineInRange("lesson_xp", 150, 0, 10_000);
        TOWN_CLASS_XP = builder
                .comment("Experience points for a lesson in Misato Ochi's class, once a day.")
                .defineInRange("class_xp", 60, 0, 10_000);
        TOWN_ERRANDS = builder
                .comment("How many of Ikumi Unagiya's parcels a player may carry a day.")
                .defineInRange("errands_a_day", 5, 0, 1000);
        TOWN_ERRAND_PAY = builder
                .comment("Emeralds for a parcel brought.")
                .defineInRange("errand_pay", 2, 0, 64);
        TOWN_TROUBLE_MINUTES = builder
                .comment("Hollows come to the town in waves about once in this many minutes that a soul who can fight them is"
                        + " there, twice as often by night. 0 for never by themselves; Zennosuke's watch still brings them.")
                .defineInRange("trouble_minutes", 30.0, 0.0, 100_000.0);
        TOWN_TROUBLE_REST = builder
                .comment("Minutes for which none come by themselves after the last.")
                .defineInRange("trouble_rest_minutes", 15, 0, 100_000);
        TOWN_TROUBLE_PAY = builder
                .comment("Emeralds each soul that beat them gets for each of the people still alive.")
                .defineInRange("trouble_pay", 1, 0, 64);
        builder.pop();

        builder.push("festival");
        FESTIVAL_DAYS = builder
                .comment("Every so many days there is a festival by Karakura Town's river in the evening, with stalls and fireworks."
                        + " 0 for none by itself; a festival poster still calls for one.")
                .defineInRange("every_days", 4, 0, 1000);
        builder.pop();

        builder.push("snow");
        SNOW_DAYS = builder
                .comment("On one morning of every so many days it begins to snow on Karakura Town, and the snow melts again by the evening."
                        + " 0 for never by itself; a snow doll still calls for it.")
                .defineInRange("every_days", 5, 0, 1000);
        builder.pop();

        builder.push("missions");
        MISSIONS = builder
                .comment("Whether Hollows, Arrancar, Quincy, Fullbringers, Visored and Substitutes are given missions, seen with"
                        + " /missions. A Shinigami in a division has its orders instead ([gotei]).")
                .define("enabled", true);
        MISSIONS_A_DAY = builder
                .comment("How many missions there are for a soul each day (a new day comes each morning, or every 20 minutes of"
                        + " play). 0 gives none.")
                .defineInRange("a_day", 3, 0, 9);
        MISSION_GROWTH_SHARE = builder
                .comment("The share of its maximum reiryoku a soul grows by for an easy mission; twice and three times that for"
                        + " harder ones, and twice that again once all of a day's are done.")
                .defineInRange("growth_share", 0.01, 0.0, 1.0);
        MISSION_GROWTH_LEAST = builder
                .comment("The least maximum reiryoku that share comes to.")
                .defineInRange("growth_least", 4.0, 0.0, 1_000.0);
        MISSION_XP = builder
                .comment("Xp an easy mission gives in the art it trains; twice and three times that for harder ones.")
                .defineInRange("xp", 40, 0, 1_000);
        MISSION_PAY = builder
                .comment("Emeralds an easy mission pays; twice and three times that for harder ones. A Hollow gets none.")
                .defineInRange("pay", 2, 0, 20);
        MISSION_GIFTS = builder
                .comment("Whether a mission also gives what only that kind of soul needs: souls and food for a Hollow, training for"
                        + " a Quincy's, a Fullbringer's or a Substitute's power, for a Visored's mask or for an Arrancar's second"
                        + " release.")
                .define("gifts", true);
        MISSION_TEAR_SECONDS = builder
                .comment("Seconds at least between two times the mission under way brings Hollows, a Menos or a Plus near its soul,"
                        + " or an order did, looked at every 10 seconds. Only in the Human World, and where and while [garganta],"
                        + " [menos] and [pluses] let them come at all, their chances and cooldown aside. 0: none brings any.")
                .defineInRange("tear_seconds", 45, 0, 3_600);
        MISSION_NEXT_SECONDS = builder
                .comment("The same, but once nothing of the kind is left near the soul: the next then comes this soon after the last came,"
                        + " if that is sooner. A Menos always takes tear_seconds.")
                .defineInRange("next_seconds", 20, 0, 3_600);
        builder.pop();

        builder.push("kitchen");
        MEAL_MINUTES = builder
                .comment("For how many minutes a dish from the stove does its good; an extra yummy one half as long again. 0: dishes only fill.")
                .defineInRange("meal_minutes", 5.0, 0.0, 1_000.0);
        builder.pop();

        builder.push("pets");
        PETS = builder
                .comment("Whether little spirits may be made friends with and come along. Off, those a player has wait at home.")
                .define("enabled", true);
        PET_MINUTES = builder
                .comment("A wild little spirit shows itself near a soul that sees spirits about once in this many minutes, as long as"
                        + " it has no friend of a kind that lives there; three times as often for one that has none at all, until it"
                        + " has heard of them twice. Never in a player's first eight minutes of play, nor with mob spawning off."
                        + " 0 for never.")
                .defineInRange("wild_minutes", 6.0, 0.0, 100_000.0);
        builder.pop();

        builder.push("fishing");
        FISHING = builder
                .comment("Whether players may catch spirit fish with a spirit rod.")
                .define("enabled", true);
        FISHING_WAIT = builder
                .comment("How long one waits for a bite: 1 is some nine seconds, 2 nearly twice as long.")
                .defineInRange("wait", 1.0, 0.1, 20.0);
        builder.pop();

        builder.push("camera");
        CAMERA = builder
                .comment("Whether players may take pictures with a camera. Off, no new ones are taken, and those there are stay.")
                .define("enabled", true);
        ALBUM_PICTURES = builder
                .comment("How many pictures one player's album holds. Each takes up to 24 KB of the world's folder, mostly some 18.")
                .defineInRange("album_pictures", 40, 1, 500);
        WORLD_PICTURES = builder
                .comment("How many pictures there may be in all albums of a world together: 1000 take some 20 MB.")
                .defineInRange("world_pictures", 1000, 1, 100_000);
        builder.pop();

        builder.push("rides");
        RIDES = builder
                .comment("Whether beasts to ride may be made friends with and whistled for. Off, those a player has wait at home.")
                .define("enabled", true);
        RIDE_MINUTES = builder
                .comment("A wild beast to ride comes by a soul about once in this many minutes, as long as it has none of a kind that"
                        + " lives there; three times as often for one that has none at all, until it has heard of them twice, and five"
                        + " times as often for one that holds what it loves to eat. Never in a player's first 22 minutes of play (five"
                        + " for one that holds such food), nor with mob spawning off. 0 for never.")
                .defineInRange("wild_minutes", 8.0, 0.0, 100_000.0);
        RIDE_SPEED = builder
                .comment("How many times as fast as ours all of them are. A boar at full speed runs 12 blocks a second at first, and a"
                        + " fifth more once it is as fond of its friend as can be.")
                .defineInRange("speed", 1.0, 0.1, 4.0);
        RIDE_REST = builder
                .comment("For how many seconds one that was hurt too much rests at home.")
                .defineInRange("rest_seconds", 60, 0, 86_400);
        builder.pop();

        builder.push("xcution");
        XCUTION_HEALTH = builder
                .comment("The health of one of Xcution in Yukio's game, times what [gotei] bout_health makes a division's officer's.",
                        "Each of the seven is a little stronger or weaker than that.")
                .defineInRange("game_health", 2.0, 0.1, 10.0);
        XCUTION_BLOW = builder
                .comment("Its blow there, times what [gotei] bout_blow makes an officer's.")
                .defineInRange("game_blow", 0.75, 0.0, 10.0);
        XCUTION_VICTORY_SHARE = builder
                .comment("The share of its maximum reiryoku a soul grows by as it beats each of them for the first time.")
                .defineInRange("victory_share", 0.04, 0.0, 10.0);
        XCUTION_VICTORY_MASTERY = builder
                .comment("The mastery of its Fullbring a Fullbringer gains with each of those, on its way to Complete Fullbring.")
                .defineInRange("victory_mastery", 120, 0, 1000000);
        builder.push("shares");
        SHARE_POWER = builder
                .comment("Whoever beats one of Xcution has a share of its Fullbring to call on. What a share of 1.0 does, in half hearts,",
                        "before reiryoku adds to it.")
                .defineInRange("power", 6.0, 0.0, 1_000.0);
        SHARE_POWER_PER_ROOT = builder
                .comment("What each square root of maximum reiryoku adds to that.")
                .defineInRange("power_per_root_reiryoku", 0.55, 0.0, 100.0);
        SHARE_MATCH = builder
                .comment("How many times as strong one is with a cherished object of its owner's kind: Jackie's with boots, Moe's, Tsukishima's and Ginjō's with a weapon,",
                        "the others' with a keepsake.")
                .defineInRange("matching_object", 1.25, 1.0, 10.0);
        SHARE_DOLL_SECONDS = builder
                .comment("Dollhouse: the seconds a foe as strong as its bearer stays a doll; half as long again in Complete Fullbring.")
                .defineInRange("doll_seconds", 8.0, 0.0, 600.0);
        SHARE_INVADERS_SECONDS = builder
                .comment("Invaders Must Die: the seconds invaders go round their player at most.")
                .defineInRange("invaders_seconds", 20.0, 0.0, 600.0);
        SHARE_FRIEND_SECONDS = builder
                .comment("Book of the End: the seconds a foe as strong as its bearer takes it for a friend; half as long again in Complete Fullbring.")
                .defineInRange("friend_seconds", 12.0, 0.0, 600.0);
        SHARE_TIME = share(builder, "time_tells_no_lies", "Giriko's", 0.14, 14, 1.3, 1.9, "time takes as its contract ends");
        SHARE_DOLLHOUSE = share(builder, "dollhouse", "Riruka's", 0.14, 18, 0.4, 0.6, "the heart does");
        SHARE_BOOTS = share(builder, "dirty_boots", "Jackie's", 0.1, 9, 0.9, 1.4, "the stomp does to each about it");
        SHARE_INVADERS = share(builder, "invaders_must_die", "Yukio's", 0.16, 30, 0.7, 1.0, "an invader does as it bursts; it takes half as much again of a blow");
        SHARE_JACKPOT = share(builder, "jackpot_knuckle", "Moe's", 0.1, 8, 1.0, 1.5, "the punch does with two reels alike, or nearly");
        SHARE_BOOK = share(builder, "book_of_the_end", "Tsukishima's", 0.18, 26, 0.6, 0.9, "the cut does; each blow of the friend it makes does half of it, or up to all");
        SHARE_CROSS = share(builder, "cross_of_scaffold", "Ginjō's", 0.16, 14, 1.2, 1.7, "the great sword does to each before its bearer");
        builder.pop();
        builder.pop();

        SPEC = builder.build();
    }

    private BleachConfig() {
    }

    /** What one art of a mastered Bankai does to each it strikes, as {@code <art>_share}. */
    private static ModConfigSpec.DoubleValue artShare(ModConfigSpec.Builder builder, String art, String what, double share) {
        return builder.comment("What " + what + " does to each it strikes, as a share of a Getsuga Tenshō before its charge,"
                + " in Bankai.").defineInRange(art + "_share", share, 0.1, 20.0);
    }

    /** One Menos form's section, {@code [hollow_evolution.<name>]}, with its defaults; {@code who} names it in comments. */
    private static MenosForm form(ModConfigSpec.Builder builder, String name, String who, double scale, double health,
                                  double speed, double claws, double clawRate, double hide, double regeneration, double step,
                                  double growth, double ceroDamage, int ceroChargeTicks, double ceroRadius) {
        builder.push(name);
        MenosForm form = new MenosForm(
                builder.comment("How many times a person's height " + who + " stands (a person is 1.8 blocks tall).")
                        .defineInRange("scale", scale, 1.0, 8.0),
                builder.comment("Maximum health " + who + " gains on top of a person's 20 (2 is a heart).")
                        .defineInRange("health_bonus", health, 0.0, 400.0),
                builder.comment("What the walking speed of " + who + " is multiplied by.")
                        .defineInRange("speed_multiplier", speed, 0.2, 3.0),
                builder.comment("What the damage the claws add is multiplied by for " + who + ".")
                        .defineInRange("claw_multiplier", claws, 0.5, 5.0),
                builder.comment("Bare-handed blows " + who + " strikes each second.")
                        .defineInRange("claw_attacks_per_second", clawRate, 0.25, 20.0),
                builder.comment("Armour points added to the hide of " + who + ", on top of a Hollow's (30 at most in all).")
                        .defineInRange("hide_bonus", hide, 0.0, 30.0),
                builder.comment("What a Hollow's regeneration is multiplied by for " + who + ".")
                        .defineInRange("regeneration_multiplier", regeneration, 0.0, 10.0),
                builder.comment("Blocks " + who + " steps up beyond a person's 0.6.")
                        .defineInRange("step_bonus", step, 0.0, 4.0),
                builder.comment("Share of maximum reiryoku added once, the first time a soul becomes " + who + ".")
                        .defineInRange("reiryoku_growth", growth, 0.0, 2.0),
                builder.comment("Damage of the Cero " + who + " fires at full gather, before the part that grows with"
                                + " maximum reiryoku.")
                        .defineInRange("cero_damage", ceroDamage, 0.0, 200.0),
                builder.comment("Ticks " + who + " takes to gather a Cero.")
                        .defineInRange("cero_charge_ticks", ceroChargeTicks, 5, 200),
                builder.comment("Half-width, in blocks, of the Cero beam " + who + " fires.")
                        .defineInRange("cero_radius", ceroRadius, 0.2, 4.0));
        builder.pop();
        return form;
    }

    /** One share's section, with its defaults; {@code what} says what does the harm. */
    private static AspectNumbers share(ModConfigSpec.Builder builder, String name, String whose, double cost, int rest, double share, double fullShare,
                                       String what) {
        builder.push(name);
        AspectNumbers numbers = new AspectNumbers(
                builder.comment(whose + ": the share of maximum reiryoku a call costs.").defineInRange("cost", cost, 0.0, 1.0),
                builder.comment("Seconds until its bearer may call on a share again; a quarter less once it is mastered.")
                        .defineInRange("rest_seconds", rest, 0, 3_600),
                builder.comment("What " + what + ", as a multiple of what a share does.").defineInRange("share", share, 0.0, 1_000.0),
                builder.comment("The same in Complete Fullbring.").defineInRange("full_share", fullShare, 0.0, 1_000.0));
        builder.pop();
        return numbers;
    }

    /** One eaten power's section, with its defaults; {@code what} says what its share is. */
    private static GiftNumbers gift(ModConfigSpec.Builder builder, String name, String whose, double cost, int rest, double share, String what) {
        builder.push(name);
        GiftNumbers numbers = new GiftNumbers(
                builder.comment(whose + ": the share of maximum reiryoku a call costs.").defineInRange("cost", cost, 0.0, 1.0),
                builder.comment("Seconds until its bearer may call on one again.").defineInRange("rest_seconds", rest, 0, 3_600),
                builder.comment(what).defineInRange("share", share, 0.0, 1_000.0));
        builder.pop();
        return numbers;
    }

    /** The section of one aspect, left open for what else it has. */
    private static AspectNumbers aspect(ModConfigSpec.Builder builder, String name, String whose, double cost, int rest,
                                        double share, double fullShare, String what, String fullWhat) {
        builder.push(name);
        return new AspectNumbers(
                builder.comment(whose + ": the share of maximum reiryoku a call costs.").defineInRange("cost", cost, 0.0, 1.0),
                builder.comment("Seconds until its bearer may call on an aspect again; a quarter less once it is mastered.")
                        .defineInRange("rest_seconds", rest, 0, 3_600),
                builder.comment("What " + what + ", as a multiple of its bearer's full Cero.")
                        .defineInRange("share", share, 0.0, 1_000.0),
                builder.comment("In the second release: what " + fullWhat + ", as such a multiple.").defineInRange("full_share", fullShare, 0.0, 1_000.0));
    }

    /**
     * One origin's section, {@code [arrancar.<name>]}, with its defaults; {@code who} names it in comments. The
     * released health replaces the sealed health, and does not add to it.
     */
    private static ArrancarOrigin arrancarOrigin(ModConfigSpec.Builder builder, String name, String who, double sealedHealth,
                                                 double releasedHealth, double releasedSpeed, double releasedDamage,
                                                 double bladeDamage, double growth, double drain, double sonido,
                                                 double hierro, double bala) {
        builder.push(name);
        ArrancarOrigin origin = new ArrancarOrigin(
                builder.comment("Maximum health " + who + " gains on top of a person's 20 while sealed (2 is a heart).")
                        .defineInRange("sealed_health_bonus", sealedHealth, 0.0, 400.0),
                builder.comment("Maximum health " + who + " gains on top of a person's 20 in Resurrección, in place of the"
                                + " sealed bonus.")
                        .defineInRange("released_health_bonus", releasedHealth, 0.0, 400.0),
                builder.comment("Share of walking speed " + who + " gains in Resurrección (a person walks 4.3 blocks a"
                                + " second).")
                        .defineInRange("released_speed_bonus", releasedSpeed, 0.0, 2.0),
                builder.comment("What every melee blow of " + who + " in Resurrección is multiplied by, blade or claws.")
                        .defineInRange("released_damage_multiplier", releasedDamage, 1.0, 5.0),
                builder.comment("Damage the sealed blade of " + who + " deals (an Asauchi deals 6).")
                        .defineInRange("blade_damage", bladeDamage, 1.0, 100.0),
                builder.comment("Share of maximum reiryoku added once, the first time a soul becomes " + who + ".")
                        .defineInRange("reiryoku_growth", growth, 0.0, 2.0),
                builder.comment("Share of maximum reiryoku the Resurrección of " + who + " drains each second, less with"
                                + " Reiatsu Control.")
                        .defineInRange("release_drain_per_second", drain, 0.0, 0.1),
                builder.comment("Blocks the Sonído of " + who + " goes before maximum reiryoku adds to it (see"
                                + " [arrancar.sonido]).")
                        .defineInRange("sonido_distance", sonido, 1.0, 32.0),
                builder.comment("Share of a blow from a soul as strong as " + who + " that its Hierro turns aside, before"
                                + " maximum reiryoku adds to it (see [arrancar.hierro]).")
                        .defineInRange("hierro_share", hierro, 0.0, 1.0),
                builder.comment("Damage the Bala of " + who + " deals before maximum reiryoku adds to it (see"
                                + " [arrancar.bala]).")
                        .defineInRange("bala_damage", bala, 0.0, 100.0));
        builder.pop();
        return origin;
    }

    /**
     * One kind's section, {@code [arrancar.npc.<name>]}, with its defaults; {@code who} names it in comments ("a
     * Número", "a Privaron Espada").
     */
    private static ArrancarNpcKind npcKind(ModConfigSpec.Builder builder, String name, String who, double health,
                                           double armor, double attackBonus, double speed, double knockbackResistance,
                                           double minReiryoku, double maxReiryoku, double gillianShare, double vastoShare,
                                           double ceroDamage, int ceroChargeTicks, int ceroCooldownSeconds,
                                           int balaCooldownTicks, int sonidoCooldownTicks, int xp) {
        builder.push(name);
        ArrancarNpcKind kind = new ArrancarNpcKind(
                builder.comment("Maximum health of " + who + " (2 is a heart).")
                        .defineInRange("health", health, 1.0, 1024.0),
                builder.comment("Armour points of " + who + "; the uniform gives none.")
                        .defineInRange("armor", armor, 0.0, 30.0),
                builder.comment("Damage a blow of " + who + " deals on top of its blade's (2 is a heart).")
                        .defineInRange("attack_bonus", attackBonus, 0.0, 100.0),
                builder.comment("Movement speed of " + who + ", as the attribute (a zombie has 0.23).")
                        .defineInRange("speed", speed, 0.05, 1.0),
                builder.comment("Share of knockback " + who + " shrugs off (1 is all of it).")
                        .defineInRange("knockback_resistance", knockbackResistance, 0.0, 1.0),
                builder.comment("Lowest maximum reiryoku " + who + " is given.")
                        .defineInRange("min_max_reiryoku", minReiryoku, 0.0, 10_000.0),
                builder.comment("Highest maximum reiryoku " + who + " is given, always kept below the 1,500 of Yammy, the"
                                + " weakest of the ten Espada.")
                        .defineInRange("max_max_reiryoku", maxReiryoku, 0.0, 10_000.0),
                builder.comment("Share of " + who + " risen from a Gillian.")
                        .defineInRange("gillian_share", gillianShare, 0.0, 1.0),
                builder.comment("Share of " + who + " risen from a Vasto Lorde; the rest rose from an Adjuchas.")
                        .defineInRange("vasto_lorde_share", vastoShare, 0.0, 1.0),
                builder.comment("Damage of a fully gathered Cero of " + who + ", before [arrancar.npc] damage_multiplier"
                                + " (2 is a heart).")
                        .defineInRange("cero_damage", ceroDamage, 0.0, 200.0),
                builder.comment("Ticks " + who + " takes to gather a Cero (20 is a second).")
                        .defineInRange("cero_charge_ticks", ceroChargeTicks, 5, 200),
                builder.comment("Seconds between one Cero of " + who + " and the next, and up to 2 more at random.")
                        .defineInRange("cero_cooldown_seconds", ceroCooldownSeconds, 1, 600),
                builder.comment("Ticks between one Bala of " + who + " and the next (20 is a second).")
                        .defineInRange("bala_cooldown_ticks", balaCooldownTicks, 5, 1200),
                builder.comment("Ticks between one Sonído step of " + who + " and the next (20 is a second).")
                        .defineInRange("sonido_cooldown_ticks", sonidoCooldownTicks, 10, 1200),
                builder.comment("Experience the player who slays " + who + " is given (a Gillian gives 60).")
                        .defineInRange("xp", xp, 0, 10_000));
        builder.pop();
        return kind;
    }

    /** The configured value, or its default when no world is loaded (for example on the title screen). */
    public static double get(ModConfigSpec.DoubleValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    /** The configured value, or its default when no world is loaded. */
    public static int get(ModConfigSpec.IntValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    /** The configured value, or its default when no world is loaded. */
    public static boolean get(ModConfigSpec.BooleanValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    /** The configured value, or its default when no world is loaded. */
    public static <T extends Enum<T>> T get(ModConfigSpec.EnumValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }
}
