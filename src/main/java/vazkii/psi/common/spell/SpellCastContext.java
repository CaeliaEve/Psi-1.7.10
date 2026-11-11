package vazkii.psi.common.spell;

import java.util.function.Supplier;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.ISpellImmune;

public final class SpellCastContext {

    public static final SpellCastContext EMPTY = new SpellCastContext(null, null, 0);

    private final EntityPlayer caster;
    private final Entity focalPoint;
    private final int loopcastIndex;
    private final Supplier<ItemStack> harvestTool;
    private final SpellContext slotContext;

    public SpellCastContext(EntityPlayer caster) {
        this(caster, caster, 0);
    }

    public SpellCastContext(EntityPlayer caster, Entity focalPoint, int loopcastIndex) {
        this(caster, focalPoint, loopcastIndex, () -> null);
    }

    public SpellCastContext(EntityPlayer caster, Entity focalPoint, int loopcastIndex,
        Supplier<ItemStack> harvestTool) {
        this(caster, focalPoint, loopcastIndex, harvestTool, new SpellContext().setPlayer(caster));
    }

    public SpellCastContext(EntityPlayer caster, Entity focalPoint, int loopcastIndex, Supplier<ItemStack> harvestTool,
        SpellContext slotContext) {
        this.slotContext = slotContext;
        this.caster = caster;
        this.focalPoint = focalPoint;
        this.loopcastIndex = loopcastIndex;
        this.harvestTool = harvestTool;
    }

    public SpellContext slotContext() {
        return slotContext;
    }

    public int getTargetSlot() {
        return slotContext.getTargetSlot();
    }

    public ItemStack getHarvestTool() {
        ItemStack tool = harvestTool.get();
        if (tool != null && tool.getItem() != null && tool.stackSize > 0) return tool;
        ItemStack cad = PsiAPI.getPlayerCAD(caster);
        if (cad == null) throw new SpellRuntimeException(SpellRuntimeException.NO_CAD);
        return cad;
    }

    public boolean isPositionInRadius(Vector3 position) {
        double x = position.x, y = position.y, z = position.z;
        World world = focalPoint.worldObj;
        double dx = x - focalPoint.posX, dy = y - focalPoint.posY, dz = z - focalPoint.posZ;
        return dx * dx + dy * dy + dz * dz <= 1024D;
    }

    public void verifyEntity(Entity target) {
        if (target == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
        if (ISpellImmune.isImmune(target)) throw new SpellRuntimeException(SpellRuntimeException.IMMUNE_TARGET);
    }

    public boolean isInRadius(Entity target) {
        if (target == null) return false;
        if (target == focalPoint || target == caster) return true;
        double x = target.posX, y = target.posY, z = target.posZ;
        // Route A preserves the focal-world evaluation and uses ordinary legacy coordinates.
        World world = focalPoint.worldObj;
        double dx = x - focalPoint.posX, dy = y - focalPoint.posY, dz = z - focalPoint.posZ;
        return dx * dx + dy * dy + dz * dz <= 1024D;
    }

    public EntityPlayer caster() {
        return caster;
    }

    public Entity focalPoint() {
        return focalPoint;
    }

    public int loopcastIndex() {
        return loopcastIndex;
    }
}
