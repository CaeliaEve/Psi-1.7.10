package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellCompilationException;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Source potion tricks using native legacy effects, merging and player synchronization. */
public final class PotionSpellPieces {

    private static final String TARGET = "psi.spellparam.target";
    private static final String POWER = "psi.spellparam.power";
    private static final String TIME = "psi.spellparam.time";

    private PotionSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_speed", new PotionTrick(Potion.moveSpeed, 2, 1));
        registry.register("psi:trick_haste", new PotionTrick(Potion.digSpeed, 2, 1));
        registry.register("psi:trick_strength", new PotionTrick(Potion.damageBoost, 3, 1));
        registry.register("psi:trick_jump_boost", new PotionTrick(Potion.jump, 2, 1));
        registry.register("psi:trick_water_breathing", new PotionTrick(Potion.waterBreathing, 0, 1));
        registry.register("psi:trick_fire_resistance", new PotionTrick(Potion.fireResistance, 0, 1));
        registry.register("psi:trick_invisibility", new PotionTrick(Potion.invisibility, 0, 1));
        registry.register("psi:trick_regeneration", new PotionTrick(Potion.regeneration, 3, 1));
        registry.register("psi:trick_resistance", new PotionTrick(Potion.resistance, 3, 1));
        registry.register("psi:trick_night_vision", new PotionTrick(Potion.nightVision, 0, 1));
        registry.register("psi:trick_wither", new PotionTrick(Potion.wither, 2, 4));
        registry.register("psi:trick_slowness", new PotionTrick(Potion.moveSlowdown, 2, 1));
        registry.register("psi:trick_weakness", new PotionTrick(Potion.weakness, 2, 1));
    }

    private static final class PotionTrick implements PieceBehavior {

        private final Potion potion;
        private final int powerExponent;
        private final int potencyMultiplier;
        private final List<SpellParameter> parameters;

        private PotionTrick(Potion potion, int powerExponent, int potencyMultiplier) {
            this.potion = potion;
            this.powerExponent = powerExponent;
            this.potencyMultiplier = potencyMultiplier;
            SpellParameter target = new SpellParameter(TARGET, Entity.class, false, false);
            SpellParameter time = new SpellParameter(TIME, Number.class, false, true);
            parameters = Collections.unmodifiableList(
                powerExponent == 0 ? Arrays.asList(target, time)
                    : Arrays.asList(target, new SpellParameter(POWER, Number.class, false, true), time));
        }

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            Double power = 1D;
            if (powerExponent != 0) power = (Double) evaluation.parameter(POWER);
            Double time = (Double) evaluation.parameter(TIME);
            if (power == null || time == null
                || power <= 0
                || power != power.intValue()
                || time <= 0
                || time != time.intValue()) throw evaluation.error("psi.spellerror.nonpositiveinteger");
            metadata.addPotency(20 + potency(power.intValue(), time.intValue()));
            // Source performs int multiplication/addition before the checked metadata accumulation.
            metadata.addCost(40 + (int) multiplySafe(potency(power.intValue(), time.intValue()) * 5));
        }

        private int potency(int power, int time) {
            int value = (int) (powerExponent == 3 ? multiplySafe(power, power, power, time, 5)
                : multiplySafe(time, power, power, 5));
            return value * potencyMultiplier;
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Entity target = (Entity) execution.parameter(TARGET);
            SpellCastContext context = execution.castContext();
            context.verifyEntity(target);
            if (!(target instanceof EntityLivingBase))
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            if (!context.isInRadius(target)) throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
            double power = powerExponent == 0 ? 1D : ((Number) execution.parameter(POWER)).doubleValue();
            double time = ((Number) execution.parameter(TIME)).doubleValue();
            ((EntityLivingBase) target).addPotionEffect(
                new PotionEffect(
                    potion.id,
                    Math.max(1, (int) time) * 20,
                    powerExponent == 0 ? 0 : Math.max(0, (int) power - 1)));
            return null;
        }
    }

    private static double multiplySafe(double first, double... factors) {
        double value = first;
        for (double factor : factors) {
            value *= factor;
            if ((int) value < 0 || (int) value == Integer.MAX_VALUE)
                throw new SpellCompilationException("psi.spellerror.statoverflow");
        }
        return value;
    }
}
