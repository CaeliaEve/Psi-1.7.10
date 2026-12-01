package vazkii.psi.common.legacy.player;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;

import vazkii.psi.api.internal.Vector3;

/** Player-owned persisted state; rebinding never resets progress. */
public final class PsiPlayerProperties implements IExtendedEntityProperties {

    public static final String KEY = "psi.player_data";
    private PlayerPsiState state = new PlayerPsiState();
    private final PsiPlayerEnergyView energyView = new PsiPlayerEnergyView();
    private WeakReference<EntityPlayer> owner = new WeakReference<>(null);
    private int cadProgrammingCooldown;
    private Vector3 latestMotionPosition;
    private Vector3 penultimateMotionPosition;
    private Integer motionDimension;
    private final Deque<Vector3> eidosChangelog = new ArrayDeque<>();
    private boolean eidosReverting;
    private int eidosReversionTime;
    private Integer eidosDimension;
    private boolean loopcasting;
    private int loopcastHand;
    private ItemStack lastTickLoopcastStack;
    private int loopcastTime = 1;
    private int loopcastAmount;
    private int loopcastFadeTime;

    public PlayerPsiState state() {
        return state;
    }

    public PsiPlayerEnergyView energyView() {
        return energyView;
    }

    public EntityPlayer boundPlayer() {
        return owner.get();
    }

    public int getCADProgrammingCooldown() {
        return cadProgrammingCooldown;
    }

    /** Live server timer; intentionally excluded from persisted state and Clone copies. */
    public void setCADProgrammingCooldown(int ticks) {
        cadProgrammingCooldown = Math.max(0, ticks);
    }

    public void tickCADProgrammingCooldown() {
        if (cadProgrammingCooldown > 0) cadProgrammingCooldown--;
    }

    public Vector3 penultimateMotionPosition() {
        return penultimateMotionPosition == null ? null : penultimateMotionPosition.copy();
    }

    /** The two latest samples needed by Motion; not the full Eidos changelog. */
    public void sampleMotionPosition() {
        EntityPlayer player = boundPlayer();
        if (player == null) return;
        int dimension = player.worldObj.provider.dimensionId;
        if (!player.isEntityAlive() || motionDimension == null || motionDimension != dimension) clearMotionHistory();
        penultimateMotionPosition = latestMotionPosition;
        latestMotionPosition = Vector3.fromEntity(player);
        motionDimension = dimension;
    }

    public void clearMotionHistory() {
        latestMotionPosition = null;
        penultimateMotionPosition = null;
        motionDimension = null;
    }

    /** Returns the requested Eidos snapshot, where one is the latest position. */
    public Vector3 eidosChangelog(int index) {
        if (index <= 0 || index > eidosChangelog.size()) return null;
        int skip = eidosChangelog.size() - index;
        int current = 0;
        for (Vector3 position : eidosChangelog) {
            if (current++ == skip) return position.copy();
        }
        return null;
    }

    public void setEidosAnchor(Vector3 position, double pitch, double yaw, int ticks) {
        state.setEidosAnchor(position, pitch, yaw, ticks);
        endEidosReversal();
    }

    public boolean eidosReverting() {
        return eidosReverting;
    }

    public int eidosReversionTime() {
        return eidosReversionTime;
    }

    public void beginEidosReversal(int ticks) {
        if (ticks > 0 && !eidosReverting) {
            eidosReversionTime = ticks;
            eidosReverting = true;
        }
    }

    public void clearEidosHistory() {
        eidosChangelog.clear();
        endEidosReversal();
        eidosDimension = null;
    }

    public void endEidosReversal() {
        eidosReversionTime = 0;
        eidosReverting = false;
    }

    /** Advances the client countdowns without replaying server positions. */
    void tickEidosDisplay() {
        if (state.eidosAnchorTime() > 0) state.eidosAnchorTime(state.eidosAnchorTime() - 1);
        if (eidosReverting && --eidosReversionTime <= 0) endEidosReversal();
    }

    /** Advances the server-side Eidos anchor/reversal state once per player tick. */
    public void tickEidos() {
        EntityPlayer player = boundPlayer();
        if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
        int dimension = player.worldObj.provider.dimensionId;
        if (!player.isEntityAlive() || (eidosDimension != null && eidosDimension != dimension)) {
            if (eidosReverting) NetworkPlayerPsiSync.INSTANCE.sendEidos(player, 0);
            clearEidosHistory();
            state.eidosAnchorTime(0);
        }
        eidosDimension = dimension;

        int anchorTime = state.eidosAnchorTime();
        if (anchorTime > 0) {
            if (anchorTime == 1) {
                teleport(state.eidosAnchor(), state.eidosAnchorYaw(), state.eidosAnchorPitch());
            }
            state.eidosAnchorTime(anchorTime - 1);
        }

        if (eidosReversionTime > 0) {
            if (eidosChangelog.size() <= 1) {
                eidosChangelog.clear();
                endEidosReversal();
                NetworkPlayerPsiSync.INSTANCE.sendEidos(player, 0);
            } else {
                eidosChangelog.removeLast();
                Vector3 position = eidosChangelog.removeLast();
                teleport(position, player.rotationYaw, player.rotationPitch);
                player.setVelocity(0, 0, 0);
                player.fallDistance = 0;
                eidosReversionTime--;
                if (eidosReversionTime == 0 || player.isSneaking()) {
                    eidosChangelog.clear();
                    endEidosReversal();
                    NetworkPlayerPsiSync.INSTANCE.sendEidos(player, 0);
                }
            }
        } else {
            if (eidosChangelog.size() >= 600) eidosChangelog.removeFirst();
            eidosChangelog.addLast(Vector3.fromEntity(player));
        }
    }

    private void teleport(Vector3 position, double yaw, double pitch) {
        EntityPlayer player = boundPlayer();
        if (player == null) return;
        if (player instanceof EntityPlayerMP) {
            ((EntityPlayerMP) player).setPositionAndUpdate(position.x, position.y, position.z);
        } else {
            player.setPosition(position.x, position.y, position.z);
        }
        player.rotationYaw = (float) yaw;
        player.rotationPitch = (float) pitch;
        Entity riding = player.ridingEntity;
        while (riding != null) {
            riding.setPosition(position.x, position.y, position.z);
            riding = riding.ridingEntity;
        }
    }

    @Override
    public void init(Entity entity, World world) {
        if (!(entity instanceof EntityPlayer)) {
            throw new IllegalArgumentException("Psi properties require a player");
        }
        if (owner.get() != entity) {
            clearMotionHistory();
            clearEidosHistory();
        }
        owner = new WeakReference<>((EntityPlayer) entity);
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        tag.setTag("PsiData", state.write());
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        PlayerPsiState loaded = new PlayerPsiState();
        if (tag.hasKey("PsiData", 10)) {
            loaded.read(tag.getCompoundTag("PsiData"));
        } else if (tag.hasKey("ForgeData", 10)) {
            NBTTagCompound forge = tag.getCompoundTag("ForgeData");
            if (forge.hasKey("PlayerPersisted", 10)) {
                NBTTagCompound persisted = forge.getCompoundTag("PlayerPersisted");
                if (persisted.hasKey("PsiData", 10)) {
                    loaded.read(persisted.getCompoundTag("PsiData"));
                }
            }
        }
        state = loaded;
    }

    /** Mutable owner data. The state's public accessor still returns an isolated copy. */
    public NBTTagCompound getCustomData() {
        return state.customDataForOwner();
    }

    /** Explicit server snapshot; Forge IEEP serialization remains the canonical persistence path. */
    public void save() {
        EntityPlayer player = boundPlayer();
        if (player == null || player.worldObj.isRemote) return;
        NBTTagCompound entityData = player.getEntityData();
        NBTTagCompound persisted = entityData.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        persisted.setTag("PsiData", state.write());
        entityData.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
    }

    public int getTotalPsi() {
        return PsiPlayerAttributes.totalPsi(boundPlayer());
    }

    public int getRegenPerTick() {
        return PsiPlayerAttributes.regenPerTick(boundPlayer());
    }

    public boolean loopcasting() {
        return loopcasting;
    }

    public int loopcastHand() {
        return loopcastHand;
    }

    public void setLoopcastState(boolean loopcasting, int hand) {
        boolean changed = this.loopcasting != loopcasting
            || (loopcasting && this.loopcastHand != Math.max(0, hand));
        if (changed) {
            lastTickLoopcastStack = null;
            loopcastTime = 1;
            loopcastAmount = 0;
            loopcastFadeTime = loopcasting ? 0 : 5;
        }
        this.loopcasting = loopcasting;
        this.loopcastHand = loopcasting ? Math.max(0, hand) : 0;
    }

    public ItemStack loopcastSnapshot() {
        return lastTickLoopcastStack == null ? null : lastTickLoopcastStack.copy();
    }

    public void setLoopcastSnapshot(ItemStack stack) {
        lastTickLoopcastStack = stack == null ? null : stack.copy();
    }

    public int loopcastTime() {
        return loopcastTime;
    }

    public void advanceLoopcastTime() {
        loopcastTime++;
    }

    public int loopcastAmount() {
        return loopcastAmount;
    }

    public void incrementLoopcastAmount() {
        loopcastAmount++;
    }

    public int loopcastFadeTime() {
        return loopcastFadeTime;
    }

    public void tickLoopcastFade() {
        if (loopcastFadeTime > 0) loopcastFadeTime--;
    }

    public void resetLoopcastRuntime() {
        lastTickLoopcastStack = null;
        loopcastTime = 1;
        loopcastAmount = 0;
        loopcastFadeTime = 0;
    }

    public void copyFrom(PsiPlayerProperties source) {
        state = source.state.copy();
        clearMotionHistory();
        clearEidosHistory();
        setLoopcastState(source.loopcasting, source.loopcastHand);
        resetLoopcastRuntime();
    }

    public static PsiPlayerProperties attach(EntityPlayer player) {
        IExtendedEntityProperties registered = player.getExtendedProperties(KEY);
        if (registered == null) {
            PsiPlayerProperties created = new PsiPlayerProperties();
            String key = player.registerExtendedProperties(KEY, created);
            if (!KEY.equals(key)) {
                throw new IllegalStateException("Psi properties registered under unexpected key: " + key);
            }
            registered = created;
        }
        PsiPlayerProperties properties = checked(registered);
        properties.init(player, player.worldObj);
        return properties;
    }

    /** Lookup only: a transferred instance must not be rebound to its previous player. */
    public static PsiPlayerProperties get(EntityPlayer player) {
        return checked(player.getExtendedProperties(KEY));
    }

    private static PsiPlayerProperties checked(IExtendedEntityProperties registered) {
        if (!(registered instanceof PsiPlayerProperties)) {
            throw new IllegalStateException("Missing or invalid Psi player properties at " + KEY);
        }
        return (PsiPlayerProperties) registered;
    }
}
