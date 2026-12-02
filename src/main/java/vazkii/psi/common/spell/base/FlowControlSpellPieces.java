package vazkii.psi.common.spell.base;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageSpamlessChat;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;

/** Flow control with compile-time bounds and cast-local runtime requests. */
public final class FlowControlSpellPieces {

    private static final String TIME = "psi.spellparam.time";
    private static final String TARGET = "psi.spellparam.target";
    private static final String NUMBER = "psi.spellparam.number";

    private FlowControlSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_delay", new Delay());
        registry.register("psi:trick_die", new Die());
        registry.register("psi:trick_evaluate", new Evaluate());
        registry.register("psi:trick_break_loop", new BreakLoop());
        registry.register("psi:trick_debug_spamless", new DebugSpamless());
    }

    private static final class Die implements PieceBehavior, IClientPredictable {

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.singletonList(new SpellParameter(TARGET, Number.class, false, false));
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }

        public Object executePrediction(PieceDocument piece, Execution execution) {
            return execute(piece, execution);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            double target = ((Number) execution.parameter(TARGET)).doubleValue();
            if (Math.abs(target) < 1) execution.stop();
            return null;
        }
    }

    private static final class Evaluate implements PieceBehavior {

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.singletonList(new SpellParameter(TARGET, SpellParameter.Any.class, false, false));
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

        public Object execute(PieceDocument piece, Execution execution) {
            return null;
        }
    }

    private static final class Delay implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections
            .singletonList(new SpellParameter(TIME, Number.class, false, true));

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
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
            addToMetadata(piece, metadata);
            Double time = (Double) evaluation.parameter(TIME);
            if (time == null || time <= 0 || time != time.intValue()) {
                throw evaluation.error("psi.spellerror.nonpositiveinteger");
            }
            metadata.addPotency(time.intValue());
        }

        public Object execute(PieceDocument piece, Execution execution) {
            execution.delay(((Number) execution.parameter(TIME)).intValue());
            return null;
        }
    }

    private static final class BreakLoop implements PieceBehavior, IClientPredictable {

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return Collections.singletonList(new SpellParameter(NUMBER, Number.class, false, false));
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

        public Object executePrediction(PieceDocument piece, Execution execution) {
            return execute(piece, execution);
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Number value = (Number) execution.parameter(NUMBER);
            if (value != null && Math.abs(value.doubleValue()) < 1D) execution.breakLoop();
            return null;
        }
    }

    private static final class DebugSpamless implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            java.util.Arrays.asList(
                new SpellParameter(TARGET, SpellParameter.Any.class, false, false),
                new SpellParameter(NUMBER, Number.class, true, false)));

        public Kind kind() {
            return Kind.TRICK;
        }

        public Class<?> evaluationType() {
            return Void.class;
        }

        public List<SpellParameter> parameters() {
            return parameters;
        }

        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

        public Object execute(PieceDocument piece, Execution execution) {
            Number number = (Number) execution.parameter(NUMBER);
            Object target = execution.parameter(TARGET);
            String message = String.valueOf(target);
            if (number != null) {
                String label = number.doubleValue() - number.intValue() == 0
                    ? String.valueOf(number.intValue()) : String.valueOf(number);
                message = "[" + label + "] " + message;
            }
            int magic = 1337 + (number != null ? number.intValue() : 0);
            EntityPlayer caster = execution.castContext().caster();
            SimpleNetworkWrapper channel = PsiNetwork.channel();
            if (caster instanceof EntityPlayerMP && channel != null) {
                EntityPlayerMP player = (EntityPlayerMP) caster;
                if (player.playerNetServerHandler != null) {
                    channel.sendTo(new MessageSpamlessChat(message, magic), player);
                }
            } else {
                execution.debug(message);
            }
            return null;
        }
    }
}
