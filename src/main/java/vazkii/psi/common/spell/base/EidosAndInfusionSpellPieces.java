package vazkii.psi.common.spell.base;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.player.NetworkPlayerPsiSync;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.LegacyInfusionCrafting;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceBehavior.Evaluation;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Eidos history and crafting-trick pieces retained by the 1.7.10 runtime. */
public final class EidosAndInfusionSpellPieces {

    private static final String NUMBER = "psi.spellparam.number";
    private static final String TIME = "psi.spellparam.time";

    private EidosAndInfusionSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:selector_eidos_changelog", new EidosChangelog());
        registry.register("psi:trick_eidos_anchor", new EidosAnchor());
        registry.register("psi:trick_eidos_reversal", new EidosReversal());
        registry.register("psi:selector_sucession_counter", new SuccessCounter());
        registry.register("psi:trick_infusion", new Infusion(100, 1200, LegacyInfusionCrafting.Kind.INFUSION));
        registry.register(
            "psi:trick_greater_infusion",
            new Infusion(250, 2600, LegacyInfusionCrafting.Kind.GREATER_INFUSION));
        registry.register(
            "psi:trick_ebony_ivory",
            new Infusion(250, 3000, LegacyInfusionCrafting.Kind.EBONY_IVORY));
    }

    private abstract static class Base implements PieceBehavior {

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
            metadata.addProjection(1);
        }
    }

    private static final class EidosChangelog implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections.singletonList(
            new SpellParameter(NUMBER, Number.class, false, false));

        public Kind kind() {
            return Kind.SELECTOR;
        }

        public Class<?> evaluationType() {
            return Vector3.class;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Number number = (Number) execution.parameter(NUMBER);
            if (number == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            Vector3 result = PsiPlayerProperties.get(execution.castContext().caster())
                .eidosChangelog(number.intValue());
            if (result == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            return result;
        }
    }

    private static final class EidosAnchor extends Base {

        private final List<SpellParameter> parameters = Collections.singletonList(
            new SpellParameter(TIME, Number.class, false, true));

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            int time = positiveInteger((Number) evaluation.parameter(TIME), evaluation);
            metadata.addPotency(time * 11 / 2 + 20);
            metadata.addCost(time * 40);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            int time = positiveInteger((Number) execution.parameter(TIME), null);
            SpellCastContext cast = execution.castContext();
            EntityPlayer caster = cast.caster();
            if (caster == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            PsiPlayerProperties data = PsiPlayerProperties.get(caster);
            boolean wasReverting = data.eidosReverting();
            data.setEidosAnchor(Vector3.fromEntity(caster), caster.rotationPitch, caster.rotationYaw, time * 20);
            if (caster instanceof EntityPlayerMP) {
                NetworkPlayerPsiSync.INSTANCE.sendFull((EntityPlayerMP) caster);
                if (wasReverting) NetworkPlayerPsiSync.INSTANCE.sendEidos(caster, 0);
            }
            return null;
        }
    }

    private static final class EidosReversal extends Base {

        private final List<SpellParameter> parameters = Collections.singletonList(
            new SpellParameter(TIME, Number.class, false, true));

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            int time = positiveInteger((Number) evaluation.parameter(TIME), evaluation);
            metadata.addPotency(time * 11 + 20);
            metadata.addCost(time * 40);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            int time = positiveInteger((Number) execution.parameter(TIME), null);
            EntityPlayer caster = execution.castContext().caster();
            if (caster == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            PsiPlayerProperties data = PsiPlayerProperties.get(caster);
            if (!data.eidosReverting()) {
                data.beginEidosReversal(time * 10);
                if (data.eidosReverting()) NetworkPlayerPsiSync.INSTANCE.sendEidos(caster, data.eidosReversionTime());
            }
            return null;
        }
    }

    private static final class SuccessCounter implements PieceBehavior {

        public Kind kind() {
            return Kind.SELECTOR;
        }

        public Class<?> evaluationType() {
            return Double.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            ItemStack tool = execution.castContext().slotContext().tool;
            if (tool == null || !(tool.getItem() instanceof ItemArmor)) {
                throw new SpellRuntimeException(SpellRuntimeException.ARMOR);
            }
            if (!tool.hasTagCompound()) return 0D;
            net.minecraft.nbt.NBTTagCompound tag = tool.getTagCompound();
            return (double) Math.max(0, tag.hasKey("timesCast") ? tag.getInteger("timesCast")
                : tag.getInteger("psiTimesCast"));
        }
    }

    private static final class Infusion extends Base {

        private final int potency;
        private final int cost;
        private final LegacyInfusionCrafting.Kind kind;

        private Infusion(int potency, int cost, LegacyInfusionCrafting.Kind kind) {
            this.potency = potency;
            this.cost = cost;
            this.kind = kind;
        }

        public List<SpellParameter> parameters() {
            return Collections.emptyList();
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            super.addToMetadata(piece, metadata);
            metadata.addPotency(potency);
            metadata.addCost(cost);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            EntityPlayer caster = execution.castContext().caster();
            LegacyInfusionCrafting.craft(caster, kind);
            return null;
        }
    }

    private static int positiveInteger(Number value, Evaluation evaluation) {
        double number = value == null ? 0D : value.doubleValue();
        if (!(number > 0) || number != Math.rint(number)) {
            if (evaluation != null) throw evaluation.error("psi.spellerror.nonpositiveinteger");
            throw new SpellRuntimeException("psi.spellerror.nonpositiveinteger");
        }
        return (int) number;
    }
}
