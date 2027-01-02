package io.github.masteryoga1.bleach.squad;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.zanpakuto.SwordNames;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;

/** What a squad is known by: its name and its flag. The name is cleaned as a sword's is, wherever it comes from, as others read it. */
public record SquadLook(String name, SquadFlag flag) {
    private static final String NAME = "Our Squad";
    private static final String[] FIRSTS = {"Moon", "Star", "Thunder", "Flying", "Sleepy", "Lucky", "Golden", "Brave", "Jumping", "Snow", "Cherry", "Shadow", "Happy", "Tiny", "Fire", "Secret"};
    private static final String[] LASTS = {"Rabbits", "Foxes", "Tigers", "Dragons", "Crows", "Cats", "Swords", "Comets", "Butterflies", "Wolves", "Pandas", "Heroes", "Spirits", "Owls"};

    public static final Codec<SquadLook> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.lenientOptionalFieldOf("name", NAME).forGetter(SquadLook::name),
            SquadFlag.CODEC.lenientOptionalFieldOf("flag", SquadFlag.PLAIN).forGetter(SquadLook::flag)).apply(instance, SquadLook::new));
    public static final StreamCodec<ByteBuf, SquadLook> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(SwordNames.LONGEST), SquadLook::name, SquadFlag.STREAM_CODEC, SquadLook::flag,
            SquadLook::new);

    public SquadLook {
        name = SwordNames.clean(name, NAME);
    }

    /** One to begin with, both made by chance. */
    public static SquadLook surprise(RandomSource random) {
        return new SquadLook(surpriseName(random), SquadFlag.surprise(random));
    }

    public static String surpriseName(RandomSource random) {
        return FIRSTS[random.nextInt(FIRSTS.length)] + " " + LASTS[random.nextInt(LASTS.length)];
    }
}
