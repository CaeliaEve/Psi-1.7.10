package vazkii.psi.common.legacy.player;

import java.lang.ref.WeakReference;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;

/** Player-owned persisted state; rebinding never resets progress. */
public final class PsiPlayerProperties implements IExtendedEntityProperties {

    public static final String KEY = "psi.player_data";
    private PlayerPsiState state = new PlayerPsiState();
    private final PsiPlayerEnergyView energyView = new PsiPlayerEnergyView();
    private WeakReference<EntityPlayer> owner = new WeakReference<>(null);
    private int cadProgrammingCooldown;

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

    @Override
    public void init(Entity entity, World world) {
        if (!(entity instanceof EntityPlayer)) {
            throw new IllegalArgumentException("Psi properties require a player");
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

    public void copyFrom(PsiPlayerProperties source) {
        state = source.state.copy();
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
