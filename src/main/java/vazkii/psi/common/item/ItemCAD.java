package vazkii.psi.common.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import vazkii.psi.Psi;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.ICADData;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.block.BlockProgrammer;
import vazkii.psi.common.core.handler.PsiConfig;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.legacy.cad.LegacyCADData;
import vazkii.psi.common.legacy.cad.LegacyCADSpellAcceptor;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.spell.LegacyInfusionCrafting;
import vazkii.psi.common.legacy.spell.LegacySpellCasting;
import vazkii.psi.common.spell.SpellContext;
import vazkii.psi.common.spell.SpellRuntimeException;
import vazkii.psi.common.spell.base.HarvestBlockSpellPieces;

/** Legacy CAD components and data, with stack-bound magazines and selected-bullet spell programming. */
public final class ItemCAD extends Item implements ICAD, ISpellAcceptor.Provider {

    private static final Pattern FAKE_PLAYER_PATTERN = Pattern.compile("^\\[.*]|ComputerCraft$");

    @Override
    public int getHarvestLevel(ItemStack stack, String toolClass) {
        return HarvestBlockSpellPieces.doingHarvestCheck.get()
            ? HarvestBlockSpellPieces.nativeHarvestLevel(PsiConfig.cadHarvestLevel(), toolClass)
            : super.getHarvestLevel(stack, toolClass);
    }

    @Override
    public boolean canHarvestBlock(Block block, ItemStack stack) {
        if (!HarvestBlockSpellPieces.doingHarvestCheck.get()) return super.canHarvestBlock(block, stack);
        int level = PsiConfig.cadHarvestLevel();
        return level >= 0 && HarvestBlockSpellPieces.canHarvest(level, block, 0);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        return BlockProgrammer.setSpell(world, x, y, z, player, stack);
    }

    public static Optional<ArrayList<Entity>> cast(World world, EntityPlayer player, PsiPlayerProperties data,
        ItemStack bullet, ItemStack cad, int cooldown, int particles, float sound, Consumer<SpellContext> configure) {
        return cast(world, player, data, bullet, cad, cooldown, particles, sound, configure, 0);
    }

    public static Optional<ArrayList<Entity>> cast(World world, EntityPlayer player, PsiPlayerProperties data,
        ItemStack bullet, ItemStack cad, int cooldown, int particles, float sound, Consumer<SpellContext> configure,
        int reservoir) {
        return LegacySpellCasting
            .cast(world, player, data, bullet, cad, cooldown, particles, sound, configure, reservoir);
    }

    public static boolean isTruePlayer(Entity entity) {
        if (!(entity instanceof EntityPlayer) || entity instanceof FakePlayer) return false;
        return !FAKE_PLAYER_PATTERN.matcher(((EntityPlayer) entity).getCommandSenderName())
            .matches();
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        PsiPlayerProperties data = PsiPlayerProperties.get(player);
        ItemStack bullet = ISocketable.socketable(stack).getSelectedBullet();
        if (ItemLoopcastSpellBullet.stopIfLoopcasting(bullet, player, data)) return stack;
        if (data.getCADProgrammingCooldown() > 0) return stack;
        if (PsiAPI.getPlayerCAD(player) != stack) {
            ChatComponentTranslation message = new ChatComponentTranslation("psimisc.multiple_cads");
            message.getChatStyle()
                .setColor(EnumChatFormatting.RED);
            if (!world.isRemote) player.addChatMessage(message);
            return stack;
        }
        if (ISpellAcceptor.hasSpell(bullet)) {
            cast(world, player, data, bullet, stack, 40, 25, 0.5F, null);
        } else if (!world.isRemote && isTruePlayer(player)) {
            LegacyInfusionCrafting.craft(player, LegacyInfusionCrafting.Kind.PSIDUST);
        }
        return stack;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        String name = entity.getCommandSenderName();
        String key = vazkii.psi.common.item.component.ItemCADColorizer.CONTRIBUTOR_TAG;
        if (!world.isRemote && getComponentInSlot(stack, EnumCADComponent.DYE) != null
            && vazkii.psi.common.core.handler.ContributorSpellCircleHandler
                .isContributor(name.toLowerCase(java.util.Locale.ROOT))
            && !name.equalsIgnoreCase(
                stack.hasTagCompound() ? stack.getTagCompound()
                    .getString(key) : "")) {
            tagForWrite(stack).setString(key, name);
        }
    }

    @Override
    public ISpellAcceptor getSpellAcceptor(ItemStack stack) {
        return new LegacyCADSpellAcceptor(stack);
    }

    public static int getRealCost(ItemStack cad, ItemStack bullet, int cost) {
        if (cad != null && cad.stackSize > 0 && cad.getItem() instanceof ICAD) {
            int efficiency = ((ICAD) cad.getItem()).getStatValue(cad, EnumCADStat.EFFICIENCY);
            if (efficiency == -1) return -1;
            if (efficiency == 0) return cost;
            double processed = cost / ((double) efficiency / 100);
            // Flash Rings cast directly, so their multiplier applies even though they cannot go in a socket.
            boolean flashRing = bullet != null && bullet.stackSize > 0 && bullet.getItem() instanceof ItemFlashRing;
            if (flashRing || ISpellAcceptor.isContainer(bullet)) {
                processed *= ISpellAcceptor.acceptor(bullet)
                    .getCostModifier(bullet);
            }
            return (int) processed;
        }
        return cost;
    }

    private static final String SLOTS = "psi:cad_components";
    private static final String BATTERY = "storedPsi";

    public ItemCAD() {
        setMaxStackSize(1);
        setUnlocalizedName("psi.cad");
        setTextureName("psi:cad_assembly_iron");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderPasses(int metadata) {
        return 2;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int metadata) {
        return getIconFromDamageForRenderPass(metadata, 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int metadata, int pass) {
        return Psi.proxy.cadIcon(null, pass);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return Psi.proxy.cadIcon(pass == 0 ? getComponentInSlot(stack, EnumCADComponent.ASSEMBLY) : null, pass);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return pass == 1 ? CADComponentLookup.color(getComponentInSlot(stack, EnumCADComponent.DYE)) : 0xFFFFFF;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        ItemStack bullet = ISocketable.socketable(stack).getSelectedBullet();
        tooltip.add(StatCollector.translateToLocalFormatted(
            "psimisc.spell_selected", bullet == null ? StatCollector.translateToLocal("psimisc.none")
                : bullet.getDisplayName()));
        if (!Psi.proxy.isShiftKeyDown()) {
            tooltip.add(StatCollector.translateToLocal("psimisc.shift_for_info"));
            return;
        }

        for (EnumCADComponent component : EnumCADComponent.values()) {
            ItemStack installed = getComponentInSlot(stack, component);
            tooltip.add(StatCollector.translateToLocal(component.getName()) + ": " + (installed == null
                ? StatCollector.translateToLocal("psimisc.none") : installed.getDisplayName()));
        }
        tooltip.add(EnumChatFormatting.AQUA + StatCollector.translateToLocal("psimisc.stats"));
        for (EnumCADStat stat : EnumCADStat.values()) {
            int value = getStatValue(stack, stat);
            tooltip.add(StatCollector.translateToLocal(stat.getName()) + ": " + (value == -1
                ? StatCollector.translateToLocal("psimisc.hud.unlimited") : Integer.toString(value)));
        }
        int stored = getStoredPsi(stack);
        tooltip.add(StatCollector.translateToLocal("psimisc.stored_psi") + ": " + (stored == -1
            ? StatCollector.translateToLocal("psimisc.hud.unlimited") : Integer.toString(stored)));
    }

    public static ItemStack makeCAD(ItemStack... components) {
        ItemStack result = new ItemStack(ModCADItem.CAD);
        for (ItemStack component : components) ModCADItem.CAD.setCADComponent(result, component);
        return result;
    }

    private static NBTTagCompound tagForWrite(ItemStack stack) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        return stack.getTagCompound();
    }

    private ICADData getCADData(ItemStack stack) {
        return new LegacyCADData(stack);
    }

    @Override
    public void setCADComponent(ItemStack cad, ItemStack component) {
        EnumCADComponent type = CADComponentLookup.componentType(component);
        if (type == null) return;
        String id = (String) Item.itemRegistry.getNameForObject(component.getItem());
        if (id == null) return;
        NBTTagCompound root = tagForWrite(cad);
        if (!root.hasKey(SLOTS, 10)) root.setTag(SLOTS, new NBTTagCompound());
        root.getCompoundTag(SLOTS)
            .setString(type.getSerializedName(), id);
    }

    @Override
    public ItemStack getComponentInSlot(ItemStack cad, EnumCADComponent slot) {
        ItemStack component = readComponent(cad, slot);
        if (slot == EnumCADComponent.DYE && component != null
            && component.getItem() instanceof vazkii.psi.api.cad.ICADColorizer) {
            String name = cad.getTagCompound()
                .getString(vazkii.psi.common.item.component.ItemCADColorizer.CONTRIBUTOR_TAG);
            if (!name.isEmpty())
                ((vazkii.psi.api.cad.ICADColorizer) component.getItem()).setContributorName(component, name);
        }
        return component;
    }

    private ItemStack readComponent(ItemStack cad, EnumCADComponent slot) {
        if (cad == null || cad.stackSize <= 0 || !cad.hasTagCompound()) return null;
        NBTTagCompound root = cad.getTagCompound();
        if (root.hasKey(SLOTS, 10)) {
            NBTTagCompound slots = root.getCompoundTag(SLOTS);
            if (slots.hasKey(slot.getSerializedName(), 8)) {
                Item item = (Item) Item.itemRegistry.getObject(slots.getString(slot.getSerializedName()));
                return item == null ? null : new ItemStack(item);
            }
        }
        String oldKey = "component" + slot.name();
        if (!root.hasKey(oldKey, 10)) return null;
        ItemStack old = ItemStack.loadItemStackFromNBT(root.getCompoundTag(oldKey));
        return old == null || old.stackSize <= 0 ? null : new ItemStack(old.getItem());
    }

    @Override
    public int getStatValue(ItemStack cad, EnumCADStat stat) {
        ItemStack component = getComponentInSlot(cad, stat.getSourceType());
        CADStatEvent event = new CADStatEvent(stat, cad, component, CADComponentLookup.statValue(component, stat));
        MinecraftForge.EVENT_BUS.post(event);
        return event.getStatValue();
    }

    @Override
    public int getStoredPsi(ItemStack cad) {
        int max = getStatValue(cad, EnumCADStat.OVERFLOW);
        int raw = cad.hasTagCompound() ? cad.getTagCompound()
            .getInteger(BATTERY) : 0;
        return Math.min(raw, max);
    }

    @Override
    public void regenPsi(ItemStack cad, int psi) {
        int max = getStatValue(cad, EnumCADStat.OVERFLOW);
        if (max == -1) return;
        int current = getStoredPsi(cad);
        int end = Math.min(current + psi, max);
        if (end != current) tagForWrite(cad).setInteger(BATTERY, end);
    }

    @Override
    public int consumePsi(ItemStack cad, int psi) {
        if (psi == 0) return 0;
        int current = getStoredPsi(cad);
        if (current == -1) return 0;
        if (current >= psi) {
            tagForWrite(cad).setInteger(BATTERY, current - psi);
            return 0;
        }
        tagForWrite(cad).setInteger(BATTERY, 0);
        return psi - current;
    }

    @Override
    public int getTime(ItemStack stack) {
        return getCADData(stack).getTime();
    }

    @Override
    public void incrementTime(ItemStack stack) {
        ICADData data = getCADData(stack);
        data.setTime(data.getTime() + 1);
    }

    @Override
    public int getMemorySize(ItemStack stack) {
        int count = getStatValue(stack, EnumCADStat.SAVED_VECTORS);
        return count == -1 ? 0xFF : count;
    }

    @Override
    public void setStoredVector(ItemStack stack, int memorySlot, Vector3 value) {
        if (memorySlot < 0 || memorySlot >= getMemorySize(stack)) {
            throw new SpellRuntimeException(SpellRuntimeException.MEMORY_OUT_OF_BOUNDS);
        }
        getCADData(stack).setSavedVector(memorySlot, value);
    }

    @Override
    public Vector3 getStoredVector(ItemStack stack, int memorySlot) {
        if (memorySlot < 0 || memorySlot >= getMemorySize(stack)) {
            throw new SpellRuntimeException(SpellRuntimeException.MEMORY_OUT_OF_BOUNDS);
        }
        return getCADData(stack).getSavedVector(memorySlot);
    }
}
