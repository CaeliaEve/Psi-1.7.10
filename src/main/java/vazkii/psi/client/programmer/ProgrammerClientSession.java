package vazkii.psi.client.programmer;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.NetworkManager;
import net.minecraft.world.World;

import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.block.tile.TileProgrammer.ClientSnapshot;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.network.message.MessageSpellModified;

/** An independent draft bound to one live connection, player, world and Programmer instance. */
public final class ProgrammerClientSession {

    public enum State {
        WAITING,
        BROWSING,
        EDITABLE,
        INVALID
    }

    private final NetworkManager connection;
    private final World world;
    private final EntityPlayer player;
    private final TileProgrammer tile;
    private final int dimension;
    private final int x;
    private final int y;
    private final int z;
    private State state = State.WAITING;
    private UUID editId;
    private ProgrammerEditor editor;

    public ProgrammerClientSession(NetworkManager connection, World world, EntityPlayer player, TileProgrammer tile) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.world = Objects.requireNonNull(world, "world");
        this.player = Objects.requireNonNull(player, "player");
        this.tile = Objects.requireNonNull(tile, "tile");
        dimension = world.provider.dimensionId;
        x = tile.xCoord;
        y = tile.yCoord;
        z = tile.zCoord;
    }

    public State refresh(NetworkManager currentConnection, World currentWorld, EntityPlayer currentPlayer) {
        if (state == State.INVALID) return state;
        if (currentConnection != connection || currentWorld != world
            || currentPlayer != player
            || !connection.isChannelOpen()
            || !world.isRemote
            || world.provider.dimensionId != dimension
            || player.dimension != dimension
            || tile.getWorldObj() != world
            || tile.isInvalid()
            || tile.xCoord != x
            || tile.yCoord != y
            || tile.zCoord != z
            || !tile.canPlayerInteract(player)) {
            state = State.INVALID;
            return state;
        }
        ClientSnapshot snapshot = tile.getClientSnapshot();
        if (snapshot == null || snapshot.manager() != connection || snapshot.world() != world) {
            state = editor == null ? State.WAITING : State.INVALID;
            return state;
        }
        if (editor == null) {
            ProgrammerEditor initial = new ProgrammerEditor(snapshot.document());
            editId = snapshot.editId();
            editor = initial;
        } else if (!editId.equals(snapshot.editId())) {
            state = State.INVALID;
            return state;
        }
        String owner = snapshot.owner();
        state = owner.isEmpty() || owner.equals(player.getCommandSenderName()) ? State.EDITABLE : State.BROWSING;
        return state;
    }

    public SpellDocument document() {
        return editor == null ? null : editor.document();
    }

    public boolean replace(NetworkManager currentConnection, World currentWorld, EntityPlayer currentPlayer,
        SpellDocument next) {
        return refresh(currentConnection, currentWorld, currentPlayer) == State.EDITABLE && editor.replace(next);
    }

    public boolean undo(NetworkManager currentConnection, World currentWorld, EntityPlayer currentPlayer) {
        return refresh(currentConnection, currentWorld, currentPlayer) == State.EDITABLE && editor.undo();
    }

    public boolean redo(NetworkManager currentConnection, World currentWorld, EntityPlayer currentPlayer) {
        return refresh(currentConnection, currentWorld, currentPlayer) == State.EDITABLE && editor.redo();
    }

    /** Builds an independent payload; it neither sends it nor acknowledges a save. */
    public MessageSpellModified editMessage(NetworkManager currentConnection, World currentWorld,
        EntityPlayer currentPlayer) {
        if (refresh(currentConnection, currentWorld, currentPlayer) != State.EDITABLE) return null;
        return new MessageSpellModified(dimension, x, y, z, editId, editor.document());
    }
}
