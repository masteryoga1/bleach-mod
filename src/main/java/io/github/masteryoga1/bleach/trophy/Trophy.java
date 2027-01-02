package io.github.masteryoga1.bleach.trophy;

import io.github.masteryoga1.bleach.registry.ModItems;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Rarity;

/**
 * The trophies there are, each for the advancement of the same name: whoever makes that one has it. Their pictures are in
 * {@code tools/art/trophies.py}, which names the same ones, in the same groups. A new one goes at its group's end.
 */
public enum Trophy implements StringRepresentable {
    FISHBONE_D(Group.HOLLOW), SHRIEKER(Group.HOLLOW), GRAND_FISHER(Group.HOLLOW), MENOS_GRANDE(Group.HOLLOW),
    RUNUGANGA(Group.HOLLOW), VASTO_LORDE_FALLEN(Group.HOLLOW), KUSHANADA(Group.HOLLOW),
    YAMMY(Group.LAS_NOCHES), AARONIERO(Group.LAS_NOCHES), SZAYELAPORRO(Group.LAS_NOCHES), ZOMMARI(Group.LAS_NOCHES),
    GRIMMJOW(Group.LAS_NOCHES), NNOITRA(Group.LAS_NOCHES), ULQUIORRA(Group.LAS_NOCHES), HARRIBEL(Group.LAS_NOCHES),
    BARAGGAN(Group.LAS_NOCHES), STARRK(Group.LAS_NOCHES), DORDONI(Group.LAS_NOCHES), CIRUCCI(Group.LAS_NOCHES),
    GANTENBAINNE(Group.LAS_NOCHES), LUPPI(Group.LAS_NOCHES), WONDERWEISS(Group.LAS_NOCHES), GRIMMJOW_RAID(Group.LAS_NOCHES),
    BARAGGAN_FRACCION(Group.LAS_NOCHES), EXEQUIAS(Group.LAS_NOCHES),
    BAZZ_B(Group.QUINCY), BAMBIETTA(Group.QUINCY), AS_NODT(Group.QUINCY), MASK_DE_MASCULINE(Group.QUINCY),
    CANDICE(Group.QUINCY), ASKIN(Group.QUINCY), GREMMY(Group.QUINCY), LILLE_BARRO(Group.QUINCY), PERNIDA(Group.QUINCY),
    GERARD(Group.QUINCY), HASCHWALTH(Group.QUINCY), YHWACH(Group.QUINCY), INVASION(Group.QUINCY),
    CAPTAINS_TWELVE(Group.MATCH), CAPTAIN_COMMANDER(Group.MATCH), ROYAL_BOUTS(Group.MATCH), XCUTION_FIVE(Group.MATCH),
    XCUTION_GINJO(Group.MATCH), VISORED_SEVEN(Group.MATCH), VISORED_SHINJI(Group.MATCH), ARENA_TEN(Group.MATCH),
    ARENA_TWENTY(Group.MATCH), ARENA_THIRTY(Group.MATCH),
    BANKAI(Group.DEED), BANKAI_MASTERED(Group.DEED), CAPTAIN(Group.DEED), GREAT_KIDO_ALL(Group.DEED),
    VOLLSTANDIG(Group.DEED), SCHRIFT_MASTERED(Group.DEED), COMPLETE_FULLBRING(Group.DEED), VISORED(Group.DEED),
    FULL_HOLLOW_WON(Group.DEED), VASTO_LORDE(Group.DEED), CROWN(Group.DEED), ESPADA(Group.DEED), SEGUNDA_ETAPA(Group.DEED),
    KARAKURA_STORIES(Group.DEED), REGARDED(Group.DEED), MISSION_MASTER(Group.DEED), PET_BEST(Group.DEED),
    PET_ALL(Group.DEED), COOK_ALL(Group.DEED), FESTIVAL_CHAMPION(Group.DEED), RACE_GOLD_ALL(Group.DEED), GARDEN_ALL(Group.DEED), HUNT_ALL(Group.DEED),
    RIDE_BEST(Group.DEED), RIDE_ALL(Group.DEED), FISH_ALL(Group.DEED), HIDE_STARS(Group.DEED),
    TOURNAMENT_BRONZE(Group.MATCH), TOURNAMENT_SILVER(Group.MATCH), TOURNAMENT_GOLD(Group.MATCH), SQUAD_STARS(Group.DEED), STORY_OWL(Group.DEED);

    /** What it stands among on the page, and the stand it is on. */
    public enum Group {
        HOLLOW(Rarity.UNCOMMON), LAS_NOCHES(Rarity.RARE), QUINCY(Rarity.RARE), MATCH(Rarity.UNCOMMON), DEED(Rarity.EPIC);

        final Rarity rarity;

        Group(Rarity rarity) {
            this.rarity = rarity;
        }

        public Component title() {
            return Component.translatable("screen.bleach.trophies." + name().toLowerCase(Locale.ROOT));
        }
    }

    public static final StreamCodec<ByteBuf, Trophy> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Trophy::ordinal);
    private static final Map<String, Trophy> BY_ID = Arrays.stream(values()).collect(Collectors.toMap(Trophy::id, Function.identity()));

    private final Group group;

    Trophy(Group group) {
        this.group = group;
    }

    /** The name of the advancement it is for. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    /** The name of its block and its item. */
    public String block() {
        return "trophy_" + id();
    }

    public Group group() {
        return group;
    }

    public Rarity rarity() {
        return group.rarity;
    }

    public BlockItem item() {
        return ModItems.TROPHIES.get(this).get();
    }

    /** What has to be done for it: the advancement's own words. */
    public Component how() {
        return Component.translatable("advancements.bleach." + id() + ".description");
    }

    /** The one for this advancement, or null. */
    @Nullable
    public static Trophy of(String advancement) {
        return BY_ID.get(advancement);
    }
}
