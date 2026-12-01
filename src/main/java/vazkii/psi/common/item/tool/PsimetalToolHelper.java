package vazkii.psi.common.item.tool;

import java.util.function.Consumer;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModPsiItems;
import vazkii.psi.common.legacy.player.NetworkPlayerPsiSync;
import vazkii.psi.common.legacy.player.PlayerPsiState;
import vazkii.psi.common.legacy.player.PsiEnergyRuntime;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

/** Shared casting, programming and repair for Psimetal equipment. */
public final class PsimetalToolHelper {

    private static final int REPAIR_COST = 150;

    private PsimetalToolHelper() {}

    public static void regen(ItemStack stack, Entity entity) {
        if (entity.worldObj.isRemote || !(entity instanceof EntityPlayer)
            || stack.getItemDamage() <= 0 || entity.ticksExisted % 20 != 0) return;
        PsiPlayerProperties data = PsiPlayerProperties.get((EntityPlayer) entity);
        PlayerPsiState state = data.state();
        if (state.overflowed() || state.regenCooldown() != 0 || state.availablePsi() < REPAIR_COST) return;
        PsiEnergyRuntime.deduct(data, REPAIR_COST, 0, true, false, false, NetworkPlayerPsiSync.INSTANCE);
        stack.setItemDamage(stack.getItemDamage() - 1);
    }

    public static boolean isRepairMaterial(ItemStack repair) {
        return repair != null && repair.getItem() == ModPsiItems.PSIMETAL;
    }

    static void onBlockDestroyed(ItemStack stack, World world, Block block, int x, int y, int z,
        EntityLivingBase entity) {
        if (world.isRemote || !(entity instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) entity;
        castSelected(stack, world, player, context -> context.positionBroken = brokenBlock(world, block, x, y, z, player));
    }

    static void hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        World world = attacker.worldObj;
        if (world.isRemote || !(attacker instanceof EntityPlayer)) return;
        castSelected(stack, world, (EntityPlayer) attacker, context -> context.attackedEntity = target);
    }

    private static void castSelected(ItemStack stack, World world, EntityPlayer player, Consumer<SpellContext> configure) {
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        ItemStack bullet = ISocketable.socketable(stack).getSelectedBullet();
        if (cad == null || !ISpellAcceptor.hasSpell(bullet)) return;
        ItemCAD.cast(world, player, PsiPlayerProperties.get(player), bullet, cad, 5, 0, 0.025F, context -> {
            context.tool = stack;
            configure.accept(context);
        });
    }

    private static MovingObjectPosition brokenBlock(World world, Block block, int x, int y, int z, EntityPlayer player) {
        Vec3 eye = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3 look = player.getLook(1F);
        Vec3 center = Vec3.createVectorHelper(x + 0.5D, y + 0.5D, z + 0.5D);
        double reach = eye.distanceTo(center) + 1D;
        Vec3 end = eye.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);

        // Forge calls this before removing the block, so its own bounds give the struck face.
        MovingObjectPosition hit = world.getBlock(x, y, z) == block
            ? block.collisionRayTrace(world, x, y, z, eye, end) : null;
        if (hit != null) return hit;

        // Other callers may have already removed the block, or the player may have since looked away.
        AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(x, y, z, x + 1D, y + 1D, z + 1D);
        hit = bounds.calculateIntercept(eye, end);
        if (hit == null) hit = bounds.calculateIntercept(eye, center);
        return new MovingObjectPosition(x, y, z, hit == null ? -1 : hit.sideHit, hit == null ? center : hit.hitVec);
    }

    @SideOnly(Side.CLIENT)
    public static String selectedSpellTooltip(ItemStack stack) {
        SpellDocument spell = ISpellAcceptor.acceptor(stack).getSpell();
        String name = spell == null || spell.name().isEmpty() ? StatCollector.translateToLocal("psimisc.none")
            : spell.name();
        return StatCollector.translateToLocalFormatted("psimisc.spell_selected", name);
    }

    /** A proxy for programming equipment; the equipment itself is not ammunition. */
    static ISpellAcceptor spellAcceptor(ItemStack stack) {
        return new ISpellAcceptor() {

            @Override
            public void setSpell(EntityPlayer player, SpellDocument spell) {
                ISocketable magazine = ISocketable.socketable(stack);
                int slot = magazine.getSelectedSlot();
                ItemStack bullet = magazine.getBulletInSocket(slot);
                if (!ISpellAcceptor.isAcceptor(bullet)) return;
                ISpellAcceptor.acceptor(bullet).setSpell(player, spell);
                magazine.setBulletInSocket(slot, bullet);
            }

            @Override
            public SpellDocument getSpell() {
                ItemStack bullet = ISocketable.socketable(stack).getSelectedBullet();
                return ISpellAcceptor.isAcceptor(bullet) ? ISpellAcceptor.acceptor(bullet).getSpell() : null;
            }
        };
    }
}
