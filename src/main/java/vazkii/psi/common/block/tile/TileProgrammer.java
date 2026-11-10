package vazkii.psi.common.block.tile;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import vazkii.psi.Psi;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.block.SpellProgrammer;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.SpellCompilationException;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.base.BasicSpellPieces;

/** Server-owned document storage with native persistence and independent S35 snapshots. */
public class TileProgrammer extends TileEntity implements SpellProgrammer {

    private SpellDocument spell;
    private String playerLock = "";
    private UUID editId = UUID.randomUUID();
    private long snapshotRevision;
    private ClientSnapshot clientSnapshot;

    public boolean isEnabled() {
        if (spell == null) return false;
        for (int x = 0; x < SpellDocument.GRID_SIZE; x++) {
            for (int y = 0; y < SpellDocument.GRID_SIZE; y++) {
                if (spell.get(x, y) != null) return true;
            }
        }
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return Psi.proxy.programmerRenderBounds(this);
    }

    public String getPlayerLock() {
        return playerLock;
    }

    public UUID getEditId() {
        return editId;
    }

    public boolean canPlayerInteract(EntityPlayer player) {
        return player != null && player.isEntityAlive()
            && worldObj != null
            && player.worldObj == worldObj
            && xCoord >= -30000000
            && xCoord < 30000000
            && zCoord >= -30000000
            && zCoord < 30000000
            && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64D
            && worldObj.blockExists(xCoord, yCoord, zCoord)
            && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    public boolean beginEditing(EntityPlayer player) {
        if (!canWrite(player)) return false;
        if (!isEnabled() || playerLock.isEmpty()) {
            playerLock = player.getCommandSenderName();
            onSpellChanged();
        }
        return true;
    }

    @Override
    public void setSpellFromEditor(EntityPlayer player, SpellDocument input) {
        if (!canWrite(player) || !playerLock.isEmpty() && !playerLock.equals(player.getCommandSenderName())) return;
        spell = validatedCopy(input);
        onSpellChanged();
    }

    @Override
    public boolean canCompile(EntityPlayer player) {
        if (!isEnabled()) return false;
        try {
            new SpellCompiler(BasicSpellPieces.registry()).compile(spell);
            return true;
        } catch (SpellCompilationException expected) {
            return false;
        }
    }

    /** Commits a new document identity after the void acceptor callback completes. */
    public boolean program(EntityPlayer player, ISpellAcceptor acceptor) {
        if (!canWrite(player) || acceptor == null || !canCompile(player)) return false;
        SpellDocument next = spell.withUuid(UUID.randomUUID());
        acceptor.setSpell(player, next.copy());
        // A normal callback return does not establish that a CAD had usable selected ammunition.
        spell = next;
        onSpellChanged();
        return true;
    }

    @Override
    public SpellDocument getSpellForDrive() {
        return spell == null ? null : spell.copy();
    }

    @Override
    public boolean setSpellFromDrive(EntityPlayer player, SpellDocument input) {
        if (!canWrite(player)
            || isEnabled() && !playerLock.isEmpty() && !playerLock.equals(player.getCommandSenderName())) return false;
        SpellDocument next = validatedCopy(input);
        if (!isEnabled() || playerLock.isEmpty()) playerLock = player.getCommandSenderName();
        spell = next;
        onSpellChanged();
        return true;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        SpellDocument nextSpell = readSpell(tag);
        String nextLock = readLock(tag);
        super.readFromNBT(tag);
        spell = nextSpell;
        playerLock = nextLock;
        clientSnapshot = null;
        // The identity belongs to this live instance, never to the disk save.
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("spell", spell == null ? new NBTTagCompound() : SpellDocumentCodec.write(spell));
        tag.setString("playerLock", playerLock);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        tag.setLong("editIdMost", editId.getMostSignificantBits());
        tag.setLong("editIdLeast", editId.getLeastSignificantBits());
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        World receivedWorld = worldObj;
        if (receivedWorld == null || !receivedWorld.isRemote) return;
        NBTTagCompound tag = packet.func_148857_g();
        if (tag == null || !tag.hasKey("editIdMost", 4) || !tag.hasKey("editIdLeast", 4)) {
            throw new IllegalArgumentException("tile packet: missing runtime UUID longs");
        }
        SpellDocument nextSpell = readSpell(tag);
        String nextLock = readLock(tag);
        UUID nextId = new UUID(tag.getLong("editIdMost"), tag.getLong("editIdLeast"));
        long nextRevision = snapshotRevision + 1;
        ClientSnapshot nextSnapshot = manager == null ? null
            : new ClientSnapshot(manager, receivedWorld, nextRevision, nextId, nextLock, nextSpell);
        spell = nextSpell;
        playerLock = nextLock;
        editId = nextId;
        snapshotRevision = nextRevision;
        clientSnapshot = nextSnapshot;
    }

    @Override
    public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta, World world, int x, int y,
        int z) {
        return oldBlock != newBlock;
    }

    private boolean canWrite(EntityPlayer player) {
        return canPlayerInteract(player) && !worldObj.isRemote;
    }

    private void onSpellChanged() {
        int metadata = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int next = (metadata & 7) | (isEnabled() ? 8 : 0);
        if (metadata != next) worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, 3);
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    private static SpellDocument validatedCopy(SpellDocument input) {
        return input == null ? null : SpellDocumentCodec.read(SpellDocumentCodec.write(input));
    }

    private static SpellDocument readSpell(NBTTagCompound tag) {
        if (tag.hasKey("spell") && !tag.hasKey("spell", 10)) {
            throw new IllegalArgumentException("spell: expected NBT compound");
        }
        return SpellDocumentCodec.read(tag.getCompoundTag("spell"));
    }

    private static String readLock(NBTTagCompound tag) {
        if (tag.hasKey("playerLock") && !tag.hasKey("playerLock", 8)) {
            throw new IllegalArgumentException("playerLock: expected NBT string");
        }
        return tag.getString("playerLock");
    }

    /** The latest coherent S35 source, never an activation or save acknowledgement. */
    public ClientSnapshot getClientSnapshot() {
        return clientSnapshot;
    }

    @Override
    public void invalidate() {
        super.invalidate();
        clientSnapshot = null;
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        clientSnapshot = null;
    }

    /** Runtime-only source and independent document committed after complete packet validation. */
    public static final class ClientSnapshot {

        private final NetworkManager manager;
        private final World world;
        private final long revision;
        private final UUID editId;
        private final String owner;
        private final SpellDocument document;

        private ClientSnapshot(NetworkManager manager, World world, long revision, UUID editId, String owner,
            SpellDocument document) {
            this.manager = manager;
            this.world = world;
            this.revision = revision;
            this.editId = editId;
            this.owner = owner;
            this.document = document == null ? null : document.copy();
        }

        public NetworkManager manager() {
            return manager;
        }

        public World world() {
            return world;
        }

        public long revision() {
            return revision;
        }

        public UUID editId() {
            return editId;
        }

        public String owner() {
            return owner;
        }

        public SpellDocument document() {
            return document == null ? null : document.copy();
        }
    }
}
