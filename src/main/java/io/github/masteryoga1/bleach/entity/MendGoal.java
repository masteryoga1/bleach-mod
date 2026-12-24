package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Ulquiorra's mending, once in Murciélago and once in his Segunda Etapa: at half of what that form has or under, his last
 * art 2 seconds over and no other to begin, he takes a Sonído back from a foe near him, once he has one ready, if one fits
 * on his ground, and stands, green motes drawn in to him; as {@code ulquiorra_mend_ticks} end he has {@code
 * ulquiorra_mend_health} more.
 *
 * <p>It is spent as it begins. Any harm ends it ({@link Ulquiorra#hurt}): what his Hierro leaves of a blow is harm; one a
 * Dankū takes, one too soon after a harder one, one of 0 or one absorbed whole is none. A bind, his next release and his
 * fall end it too. Bound feet only keep him from stepping back, no Negación may hold him, and with his foe gone, or set back
 * at his post, he mends on. Both add 80 at most to the 610 his forms have over their floors; and a soul he has stepped
 * back from is 12 off at most, 9 from its reach: 42 ticks at a walk, 33 at a run.
 */
public final class MendGoal extends WindUpGoal {
    private static final int REST_TICKS = 40, MOTES = 3;
    /** He steps back from a foe nearer than this, this far; and his motes come from this far, so hard that most reach him. */
    private static final double NEAR = 7.0, BACK = 5.0, FROM = 2.0, PULL = 6.5;

    private final Ulquiorra his;
    /** The form he last began it in; sealed, in which he never does, before the first. */
    private byte spent = NamedEspada.SEALED;

    MendGoal(Ulquiorra his) {
        super(his, () -> 0, BleachConfig.ULQUIORRA_MEND_TICKS);
        this.his = his;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return his.form() > spent && his.getHealth() <= his.getMaxHealth() / 2.0F
                && his.level().getGameTime() >= his.actedAt + REST_TICKS
                && (his.sonidoReady() || !his.closerThan(target, NEAR))
                && BleachConfig.get(BleachConfig.ULQUIORRA_MEND_HEALTH) > 0.0;
    }

    @Override
    protected void begins() {
        spent = his.form();
        LivingEntity foe = his.getTarget();
        if (foe != null && his.closerThan(foe, NEAR)) {
            his.sonido(his.position().subtract(foe.position()), BACK, ArrancarNpc.SONIDO_MIN_STEP);
        }
        his.setWinds(Ulquiorra.MEND); // After the step, as he takes none while he winds up.
        SpiritSenses.play(his, ModSounds.ULQUIORRA_MEND.get(), his.getSoundSource(), 1.0F, 1.0F, false);
    }

    @Override
    protected void winds(int ticks) {
        for (int mote = 0; mote < MOTES && his.level() instanceof ServerLevel server; mote++) {
            Vec3 out = Vec3.directionFromRotation(his.getRandom().nextFloat() * 90.0F - 60.0F,
                    his.getRandom().nextFloat() * 360.0F).scale(FROM), at = his.position().add(out);
            // A count of 0 sends one mote this way.
            SpiritSenses.particles(server, ParticleTypes.SCRAPE, at.x, at.y + 1.0, at.z, 0, -out.x, -out.y, -out.z, PULL);
        }
    }

    /** Never to the whole of what he has: a point short of it at most. */
    @Override
    protected void loose(Vec3 way) {
        his.heal(Math.min((float) BleachConfig.get(BleachConfig.ULQUIORRA_MEND_HEALTH),
                his.getMaxHealth() - 1.0F - his.getHealth()));
    }
}
