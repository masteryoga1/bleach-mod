package io.github.masteryoga1.bleach.hunt;

import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;

/** The little treasures to collect, three in each land. A hunt brings one this player has not had yet, as long as there is one. */
public enum Curio implements StringRepresentable {
    LUCKY_CAT(HuntLand.TOWN), GOLDEN_TICKET(HuntLand.TOWN), TIN_ROBOT(HuntLand.TOWN),
    BOTTLE_LETTER(HuntLand.WILD), OLD_COMPASS(HuntLand.WILD), PIRATE_COIN(HuntLand.WILD),
    JADE_HAIRPIN(HuntLand.SOCIETY), GOLDEN_TEAPOT(HuntLand.SOCIETY), SILVER_CRANE(HuntLand.SOCIETY),
    MOONSTONE(HuntLand.SANDS), BONE_FLUTE(HuntLand.SANDS), SAND_ROSE(HuntLand.SANDS);

    public static final StreamCodec<ByteBuf, Curio> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Curio::ordinal);

    private final HuntLand land;

    Curio(HuntLand land) {
        this.land = land;
    }

    public HuntLand land() {
        return land;
    }

    /** The name of its item, and the one it is noted down by. */
    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
