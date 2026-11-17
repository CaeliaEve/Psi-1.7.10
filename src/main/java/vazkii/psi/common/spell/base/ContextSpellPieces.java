package vazkii.psi.common.spell.base;

import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;

import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Source player and CAD selectors over the explicit invocation context. */
public final class ContextSpellPieces {

    private ContextSpellPieces() {}

    public static void register(PieceRegistry registry) {
        registry.register(
            "psi:selector_caster",
            selector(
                EntityPlayer.class,
                execution -> execution.castContext()
                    .caster()));
        registry.register(
            "psi:selector_focal_point",
            selector(
                Entity.class,
                execution -> execution.castContext()
                    .focalPoint()));
        registry.register(
            "psi:selector_loopcast_index",
            selector(
                Double.class,
                execution -> (double) execution.castContext()
                    .loopcastIndex()));
        registry.register(
            "psi:selector_sneak_status",
            selector(
                Double.class,
                execution -> execution.castContext()
                    .caster()
                    .isSneaking() ? 0D : 1D));
        registry.register("psi:selector_is_elytra_flying", selector(Double.class, execution -> 0D));
        registry.register("psi:selector_time", selector(Double.class, ContextSpellPieces::time));
        registry.register("psi:selector_tick_time", selector(Double.class, ContextSpellPieces::tickTime));
        registry.register("psi:selector_tps", selector(Double.class, ContextSpellPieces::tps));
        registry.register(
            "psi:selector_damage_taken",
            selector(
                Double.class,
                execution -> execution.castContext()
                    .slotContext()
                    .damageTaken));
        registry.register(
            "psi:selector_caster_energy",
            selector(
                Double.class,
                execution -> (double) PsiPlayerProperties.get(
                    execution.castContext()
                        .caster())
                    .state()
                    .availablePsi()));
        registry.register("psi:selector_caster_battery", selector(Double.class, ContextSpellPieces::battery));
    }

    private static Object time(PieceBehavior.Execution execution) {
        ItemStack stack = PsiAPI.getPlayerCAD(
            execution.castContext()
                .caster());
        if (stack == null) throw new SpellRuntimeException(SpellRuntimeException.NO_CAD);
        return (double) ((ICAD) stack.getItem()).getTime(stack);
    }

    private static Object battery(PieceBehavior.Execution execution) {
        ItemStack stack = PsiAPI.getPlayerCAD(
            execution.castContext()
                .caster());
        return stack == null ? 0D : (double) ((ICAD) stack.getItem()).getStatValue(stack, EnumCADStat.OVERFLOW);
    }

    private static Object tickTime(PieceBehavior.Execution execution) {
        long[] tickTimes = tickTimes(execution.castContext().focalPoint());
        if (tickTimes == null || tickTimes.length == 0) return 0D;
        long sum = 0L;
        for (long tickTime : tickTimes) sum += tickTime;
        return (sum / tickTimes.length) * 1.0E-6D;
    }

    private static Object tps(PieceBehavior.Execution execution) {
        double mspt = ((Number) tickTime(execution)).doubleValue();
        return Math.min(1000.0D / mspt, 20.0D);
    }

    private static long[] tickTimes(Entity focalPoint) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) return null;
        if (focalPoint != null && focalPoint.worldObj != null) {
            long[] dimensionTimes = server.worldTickTimes.get(focalPoint.worldObj.provider.dimensionId);
            if (dimensionTimes != null) return dimensionTimes;
        }
        return server.tickTimeArray;
    }

    private static PieceBehavior selector(Class<?> type, Function<PieceBehavior.Execution, Object> execute) {
        return new Selector(type, execute);
    }

    private static final class Selector implements PieceBehavior {

        private final Class<?> type;
        private final Function<Execution, Object> execute;

        private Selector(Class<?> type, Function<Execution, Object> execute) {
            this.type = type;
            this.execute = execute;
        }

        public Kind kind() {
            return Kind.SELECTOR;
        }

        public Class<?> evaluationType() {
            return type;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            return execute.apply(execution);
        }
    }
}
