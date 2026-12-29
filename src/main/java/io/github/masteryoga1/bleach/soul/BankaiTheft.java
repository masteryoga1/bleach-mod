package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/**
 * Who holds a soul's Bankai in place of the soul, the last part of its {@link BankaiRecord} (see {@link Medallion}).
 *
 * @param by        the Sternritter whose medallion holds it; empty while it is the soul's own
 * @param until     when it slips out of the medallion by itself, on the world's game time
 * @param safeUntil until when no medallion can hold it, for the Shin'eiyaku taken; NEVER without one
 */
public record BankaiTheft(Optional<UUID> by, long until, long safeUntil) {
    public static final BankaiTheft NONE = new BankaiTheft(Optional.empty(), ZanpakutoBond.NEVER, ZanpakutoBond.NEVER);

    public static final Codec<BankaiTheft> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.lenientOptionalFieldOf("by").forGetter(BankaiTheft::by),
            Codec.LONG.lenientOptionalFieldOf("until", ZanpakutoBond.NEVER).forGetter(BankaiTheft::until),
            Codec.LONG.lenientOptionalFieldOf("safe_until", ZanpakutoBond.NEVER).forGetter(BankaiTheft::safeUntil)
    ).apply(instance, BankaiTheft::new));

    /** Whether the Bankai is stolen. */
    public boolean stolen() {
        return by.isPresent();
    }

    public boolean by(UUID thief) {
        return by.isPresent() && by.get().equals(thief);
    }

    public boolean safe(long now) {
        return safeUntil != ZanpakutoBond.NEVER && now < safeUntil;
    }
}
