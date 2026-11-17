package vazkii.psi.common.spell.base;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellCompilationException;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

/** Legacy note-block sound bridge for the source Play Sound trick. */
public final class SoundSpellPieces {

    private static final String POSITION = "psi.spellparam.position";
    private static final String INSTRUMENT = "psi.spellparam.instrument";
    private static final String PITCH = "psi.spellparam.pitch";
    private static final String VOLUME = "psi.spellparam.volume";
    private static final String[] INSTRUMENT_SOUNDS = { "harp", "bd", "snare", "hat", "bassattack" };

    private SoundSpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:trick_play_sound", new PlaySound());
    }

    private static final class PlaySound implements PieceBehavior {

        private final List<SpellParameter> parameters = Collections.unmodifiableList(
            Arrays.asList(
                new SpellParameter(POSITION, Vector3.class, false, false),
                new SpellParameter(INSTRUMENT, Number.class, false, false),
                new SpellParameter(PITCH, Number.class, true, false),
                new SpellParameter(VOLUME, Number.class, true, false)));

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
            Double pitch = (Double) evaluation.parameter(PITCH);
            Double volume = (Double) evaluation.parameter(VOLUME);
            if (pitch != null && (pitch < 0 || pitch > 24)) throw evaluation.error("psi.spellerror.pitch");
            if (volume != null && (volume < 0 || volume > 1)) throw evaluation.error("psi.spellerror.volume");
        }

        public Object execute(PieceDocument piece, Execution execution) {
            Vector3 position = (Vector3) execution.parameter(POSITION);
            if (position == null || position.isZero()) throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            SpellCastContext cast = execution.castContext();
            Entity focal = cast.focalPoint();
            if (focal == null || !cast.isPositionInRadius(position))
                throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
            int instrument = MathHelper.clamp_int(((Number) execution.parameter(INSTRUMENT)).intValue(), 0,
                INSTRUMENT_SOUNDS.length - 1);
            Number pitchNumber = (Number) execution.parameter(PITCH);
            Number volumeNumber = (Number) execution.parameter(VOLUME);
            double pitch = pitchNumber == null ? 0D : pitchNumber.doubleValue();
            double volume = volumeNumber == null ? 1D : volumeNumber.doubleValue();
            ChunkCoordinates block = position.toBlockPos();
            float notePitch = (float) Math.pow(2D, (pitch - 12D) / 12D);
            focal.worldObj.playSoundEffect(
                block.posX + .5D,
                block.posY + .5D,
                block.posZ + .5D,
                "note." + INSTRUMENT_SOUNDS[instrument],
                (float) volume,
                notePitch);
            return null;
        }
    }
}
