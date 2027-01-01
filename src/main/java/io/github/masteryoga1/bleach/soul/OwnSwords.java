package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.zanpakuto.JinzenBackdrop;
import io.github.masteryoga1.bleach.zanpakuto.SwordColours;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.SwordOffer;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The zanpakutō that players made up themselves, one a soul, kept with the world. Such a sword is a spirit like any other,
 * {@code bleach:own/<the soul's id>}, which {@code ZanpakutoSpirits} asks for here: so a blade of it in a chest, on the
 * ground or in somebody else's hand is as whole as Zangetsu. A soul has it beside the spirit that chose it, and one of the
 * two sleeps with all it has learnt, its Bankai too, until the soul wakes it again.
 */
public final class OwnSwords extends SavedData {
    public static final String NAME = "bleach_own_swords";
    private static final String SWORDS = "swords", FOLDER = "own/";
    /** Their looks: a model for each blade with each guard, from this number on. */
    public static final int FIRST_MODEL = 61;
    public static final int MODELS = SwordDesign.Shape.values().length * SwordDesign.Guard.values().length;
    /** In Bankai each is as many numbers on, and one that is a giant as many again. */
    public static final int GREAT = MODELS, GIANT = 2 * MODELS;
    /** What marks the number of a sheathed one, above every look's. */
    private static final int SHEATHED = 1 << 30;
    /** What a release of one costs, and what it takes each second, of maximum reiryoku: as most that come by themselves. */
    private static final float RELEASE_COST = 0.08F, DRAIN = 0.005F;

    private final Map<UUID, Own> swords = new HashMap<>();

    /**
     * One soul's.
     *
     * @param asleep    the soul's bond with the sword that sleeps now, this or the other, if it has two
     * @param changedAt the world's time when its power was last changed, or the soul last went from one to the other
     * @param spirit    what the design comes to, made once
     */
    private record Own(SwordDesign design, Optional<ZanpakutoBond> asleep, long changedAt, ZanpakutoSpirit spirit) {
        private Own(SwordDesign design, Optional<ZanpakutoBond> asleep, long changedAt) {
            this(design, asleep, changedAt, spiritOf(design));
        }
    }

    private record Saved(UUID soul, SwordDesign design, Optional<ZanpakutoBond> asleep, long changedAt) {
        private static final Codec<Saved> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("soul").forGetter(Saved::soul),
                SwordDesign.CODEC.fieldOf("design").forGetter(Saved::design),
                ZanpakutoBond.CODEC.lenientOptionalFieldOf("asleep").forGetter(Saved::asleep),
                Codec.LONG.lenientOptionalFieldOf("changed_at", ZanpakutoBond.NEVER).forGetter(Saved::changedAt)
        ).apply(instance, Saved::new));
    }

    public static OwnSwords get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(OwnSwords::new, OwnSwords::load, null), NAME);
    }

    /** As saved. One that cannot be read is lost alone. Public for tests. */
    public static OwnSwords load(CompoundTag tag, HolderLookup.Provider registries) {
        OwnSwords all = new OwnSwords();
        tag.getList(SWORDS, CompoundTag.TAG_COMPOUND).forEach(each -> Saved.CODEC
                .parse(registries.createSerializationContext(NbtOps.INSTANCE), each)
                .resultOrPartial(wrong -> BleachMod.LOGGER.warn("A player's own sword cannot be read: {}", wrong))
                .ifPresent(own -> all.swords.put(own.soul, new Own(own.design, own.asleep, own.changedAt))));
        return all;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        List<Saved> all = swords.entrySet().stream().map(each -> new Saved(each.getKey(), each.getValue().design,
                each.getValue().asleep, each.getValue().changedAt)).toList();
        Saved.CODEC.listOf().encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), all)
                .resultOrPartial(wrong -> BleachMod.LOGGER.warn("The players' own swords cannot be saved: {}", wrong))
                .ifPresent(list -> tag.put(SWORDS, list));
        return tag;
    }

    // ---- The spirit of one ----

    /** The id of this soul's own. */
    public static ResourceLocation idOf(UUID soul) {
        return BleachMod.id(FOLDER + soul);
    }

    /** Whose own this spirit is, or null for one that is nobody's. */
    @Nullable
    public static UUID soulOf(ResourceLocation id) {
        if (!id.getNamespace().equals(BleachMod.MODID) || !id.getPath().startsWith(FOLDER)) {
            return null;
        }
        try {
            return UUID.fromString(id.getPath().substring(FOLDER.length()));
        } catch (IllegalArgumentException none) {
            return null;
        }
    }

    public static boolean isOwn(Optional<ResourceLocation> id) {
        return id.isPresent() && soulOf(id.get()) != null;
    }

    /** What the spirit of this id was made as, if it is a soul's own and made in this world; on a client, never. */
    public static Optional<SwordDesign> design(Level level, ResourceLocation id) {
        return own(level, id).map(Own::design);
    }

    /** The same of a soul, whether it is awake or not. */
    public static Optional<SwordDesign> design(Player soul) {
        return design(soul.level(), idOf(soul.getUUID()));
    }

    public static Optional<ZanpakutoSpirit> spirit(Level level, ResourceLocation id) {
        return own(level, id).map(Own::spirit);
    }

    /** What it is coloured in, or null for a spirit that is drawn in its own colours. */
    @Nullable
    public static SwordColours colours(Level level, ResourceLocation id) {
        return design(level, id).map(SwordDesign::colours).orElse(null);
    }

    private static Optional<Own> own(Level level, ResourceLocation id) {
        UUID soul = level instanceof ServerLevel ? soulOf(id) : null;
        return soul == null ? Optional.empty() : Optional.ofNullable(get(((ServerLevel) level).getServer()).swords.get(soul));
    }

    /** The number of this blade's look with this guard. */
    public static int model(SwordDesign.Shape shape, SwordDesign.Guard guard) {
        return FIRST_MODEL + shape.ordinal() * SwordDesign.Guard.values().length + guard.ordinal();
    }

    /** What others are told of one in its sheath, in place of its look's number: the colours of its hilt and its power. */
    static int sheathed(SwordColours colours) {
        return SHEATHED | packed(colours.hilt()) << 15 | packed(colours.power());
    }

    private static int packed(int colour) {
        return (colour >> 19 & 31) << 10 | (colour >> 11 & 31) << 5 | colour >> 3 & 31;
    }

    /** The hilt's colour out of such a number, or else the power's; -1 if it is none. */
    public static int sheathedColour(int model, boolean hilt) {
        int from = hilt ? model >> 15 : model;
        return model < SHEATHED ? -1 : (from >> 10 & 31) << 19 | (from >> 5 & 31) << 11 | (from & 31) << 3 | 0x070707;
    }

    private static ZanpakutoSpirit spiritOf(SwordDesign design) {
        JinzenBackdrop world = switch (design.element()) {
            case ICE -> JinzenBackdrop.STILL_SNOW;
            case THUNDER -> JinzenBackdrop.SIDEWAYS_CITY;
            case STONE, POISON -> JinzenBackdrop.JUNGLE;
            case WIND, LIGHT -> JinzenBackdrop.MIST;
            case FIRE, SHADOW -> JinzenBackdrop.VOID;
        };
        ZanpakutoSpirit.Form plain = ZanpakutoSpirit.Form.ASAUCHI;
        int look = model(design.shape(), design.guard());
        return new ZanpakutoSpirit(ZanpakutoType.KIDO, Component.literal(design.name()), Optional.of(Component.literal(design.call())),
                design.power(), new ZanpakutoSpirit.Weights(0.0F, 0.0F, 0.0F, Map.of()),
                new ZanpakutoSpirit.Form(model(SwordDesign.Shape.KATANA, design.guard()), plain.damage(), plain.speed(), plain.reach()),
                design.feel().form(look), ZanpakutoSpirit.Ability.DESIGNED, RELEASE_COST, DRAIN,
                new ZanpakutoSpirit.InnerWorld(world, design.power()), List.of(),
                new ZanpakutoSpirit.JinzenScript(List.of(), List.of(), List.of(), List.of(
                        Component.translatable("zanpakuto.bleach.own.visit." + design.element().getSerializedName()))),
                Optional.of(new ZanpakutoSpirit.Bankai(Component.literal(design.bankai()), Optional.empty(),
                        Optional.of(look + (design.might() == SwordDesign.Might.GIANT ? GIANT : GREAT)), Optional.empty(), Optional.empty(),
                        ZanpakutoSpirit.BankaiAbility.DESIGNED, ZanpakutoSpirit.BankaiTest.NONE,
                        Optional.of(ModEntities.PERSON_SPIRIT.getId()))));
    }

    // ---- Making one, and going from one to the other ----

    /** Why this soul may not make or change its own sword now, as the end of the words' key, or null when it may. */
    @Nullable
    public static String refusal(Player soul, SoulData data, long now) {
        if (!BleachConfig.get(BleachConfig.OWN_SWORDS)) {
            return "off";
        }
        if (!ZanpakutoLogic.canWield(data) || ShinigamiLogic.isPowerLent(data, now)) {
            return "no_power";
        }
        // One whose own sword sleeps has earned it already, however it stands with the spirit it goes by now.
        if (!data.zanpakuto().named() && !ZanpakutoLogic.canLearnName(data, now) && asleep(soul).filter(ZanpakutoBond::named).isEmpty()) {
            return "not_yet";
        }
        return Duel.isGuest(soul) || VisoredLogic.takenOver(data) || BankaiTrial.trial(soul.getUUID()) != null ? "not_here" : null;
    }

    /** Ticks until this soul may change what its own sword does, or go from one sword to the other: 0 when it may. */
    public static long rests(Player soul, long now) {
        Own own = own(soul.level(), idOf(soul.getUUID())).orElse(null);
        long wait = 1200L * BleachConfig.get(BleachConfig.OWN_SWORD_WAIT_MINUTES);
        return own == null || now < own.changedAt ? 0L : Math.max(0L, own.changedAt + wait - now);
    }

    /** Whether the sword this soul goes by now is its own. */
    public static boolean awake(SoulData data) {
        return data.zanpakuto().named() && isOwn(data.zanpakuto().spirit());
    }

    /** The bond with this soul's other sword, which sleeps, if it has one. */
    public static Optional<ZanpakutoBond> asleep(Player soul) {
        return own(soul.level(), idOf(soul.getUUID())).flatMap(Own::asleep);
    }

    /**
     * Makes this the soul's own sword, or changes the one it has to this, and wakes it: whatever it went by until now falls
     * asleep as it is. A soul that had no name to call yet learns this one, as it would any other.
     *
     * @return why it did not, as the end of the words' key, or null when it did
     */
    @Nullable
    public static String make(Player soul, SoulData data, SwordDesign design, long now) {
        String no = refusal(soul, data, now);
        if (no != null || !(soul.level() instanceof ServerLevel level)) {
            return no == null ? "not_here" : no;
        }
        OwnSwords all = get(level.getServer());
        Own had = all.swords.get(soul.getUUID());
        boolean awake = awake(data), same = had != null && awake && had.design.fightsAs(design);
        if (had != null && !same && rests(soul, now) > 0L) {
            return "rests";
        }
        ResourceLocation id = idOf(soul.getUUID());
        ZanpakutoBond was = data.zanpakuto();
        Optional<ZanpakutoBond> mine = awake ? Optional.of(was)
                : had == null ? Optional.empty() : had.asleep.filter(bond -> isOwn(bond.spirit()));
        Own made = new Own(design, awake ? had == null ? Optional.empty() : had.asleep : Optional.of(was),
                same ? had.changedAt : now);
        ShikaiEvents.forceSeal(soul, data, null);
        all.swords.put(soul.getUUID(), made);
        all.setDirty();
        if (!was.named() && mine.isEmpty()) {
            ItemStack held = soul.getMainHandItem();
            ZanpakutoEvents.learnName(soul, data, id, made.spirit, held);
        } else {
            ZanpakutoBond bond = mine.orElseGet(() -> ZanpakutoBond.NONE.withSpirit(Optional.of(id)).withWhispered(4)
                    .withJinzens(was.jinzens())).asNamed(made.spirit.name().copy().withColor(made.spirit.colour()), false);
            data.setZanpakuto(BankaiLogic.nameOf(made.spirit).map(great -> bond.withBankai(bond.bankai().renamed(great))).orElse(bond));
        }
        settle(soul, data);
        return null;
    }

    /**
     * Puts the soul's own sword to sleep and wakes the other. A soul that never had another carries a nameless Asauchi again,
     * which may come to know some spirit in time.
     *
     * @return why it did not, as {@link #make}
     */
    @Nullable
    public static String sleep(Player soul, SoulData data, long now) {
        String no = refusal(soul, data, now);
        if (no != null || !(soul.level() instanceof ServerLevel level)) {
            return no == null ? "not_here" : no;
        }
        OwnSwords all = get(level.getServer());
        Own had = all.swords.get(soul.getUUID());
        if (had == null || !awake(data)) {
            return "not_awake";
        }
        if (rests(soul, now) > 0L) {
            return "rests";
        }
        ShikaiEvents.forceSeal(soul, data, null);
        all.swords.put(soul.getUUID(), new Own(had.design, Optional.of(data.zanpakuto()), now));
        all.setDirty();
        data.setZanpakuto(had.asleep.orElse(ZanpakutoBond.NONE));
        settle(soul, data);
        return null;
    }

    /** Nothing keeps this soul from changing its sword again: for an operator. */
    public static void rested(Player soul) {
        if (soul.level() instanceof ServerLevel level) {
            OwnSwords all = get(level.getServer());
            all.swords.computeIfPresent(soul.getUUID(), (id, own) -> new Own(own.design, own.asleep, ZanpakutoBond.NEVER));
            all.setDirty();
        }
    }

    /** What the page of this soul's sitting says about its own sword, and why what it asked for was not done, if it was not. */
    public static SwordOffer offer(Player soul, SoulData data, long now, @Nullable String no) {
        Optional<SwordDesign> made = design(soul);
        return new SwordOffer(made.orElse(SwordDesign.PLAIN), made.isPresent(), awake(data), asleep(soul).filter(ZanpakutoBond::named).map(ZanpakutoBond::name),
                (int) Math.min(Integer.MAX_VALUE, rests(soul, now)), Optional.ofNullable(no).map(why -> told(why, soul, now)));
    }

    /** Why not, in words, for the soul itself. */
    public static Component told(String no, Player soul, long now) {
        return Component.translatable("message.bleach.own_sword." + no, (rests(soul, now) + 1199L) / 1200L);
    }

    /** Both of this soul's swords are as good as never made: for an operator who takes its bond from it. */
    public static void forget(Player soul) {
        if (soul.level() instanceof ServerLevel level) {
            OwnSwords all = get(level.getServer());
            all.swords.remove(soul.getUUID());
            all.setDirty();
        }
    }

    private static void settle(Player soul, SoulData data) {
        ZanpakutoEvents.reconcile(soul, data);
        if (soul instanceof ServerPlayer player) {
            BleachNetwork.syncSoul(player, data);
        }
    }

    /** A blade of a soul's own takes the name and colours it has by now: it may have lain in a chest as they changed. */
    static void refresh(ItemStack stack, Player soul, ResourceLocation id) {
        SwordColours now = colours(soul.level(), id);
        if (now != null) {
            spirit(soul.level(), id).ifPresent(spirit -> ZanpakutoItem.look(stack, spirit, now));
        }
    }

    /** A new Asauchi in this soul's own sword's make, as the page shows it: bound to nobody. */
    public static ItemStack shown(SwordDesign design, boolean released) {
        ItemStack stack = new ItemStack(ModItems.ASAUCHI.get());
        ZanpakutoSpirit spirit = spiritOf(design);
        ZanpakutoItem.applyForm(stack, released ? spirit.shikai() : spirit.sealed());
        ZanpakutoItem.look(stack, spirit, design.colours());
        return stack;
    }
}
