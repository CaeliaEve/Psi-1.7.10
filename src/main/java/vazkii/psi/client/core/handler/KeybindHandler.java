package vazkii.psi.client.core.handler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.client.gui.GuiSocketSelect;
import vazkii.psi.common.item.ItemExosuitController;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitBoots;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageTriggerJumpSpell;

/** Routes the master key and fresh airborne jump presses to their client actions. */
public final class KeybindHandler {

    private static final int JUMP_COOLDOWN_TICKS = 4;
    private final KeyBinding masterKey;
    private boolean jumpWasDown;
    private int jumpCooldown;

    public KeybindHandler(KeyBinding masterKey) {
        this.masterKey = masterKey;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        boolean openSelector = false;
        while (masterKey.isPressed()) openSelector = true;

        boolean jumpDown = mc.gameSettings.keyBindJump.getIsKeyPressed();
        boolean jumpPressed = jumpDown && !jumpWasDown;
        jumpWasDown = jumpDown;
        if (jumpCooldown > 0) jumpCooldown--;
        if (player == null) return;

        if (mc.currentScreen instanceof GuiSocketSelect) {
            // Opening a GUI clears KeyBinding's pressed state. Read the physical key (or mouse button).
            if (!GameSettings.isKeyDown(masterKey)) ((GuiSocketSelect) mc.currentScreen).onMasterReleased();
            return;
        }
        if (mc.currentScreen != null || !player.isEntityAlive()) return;

        if (openSelector) {
            ItemStack held = player.getHeldItem();
            if (ISocketable.isSocketable(held) || (held != null && held.getItem() instanceof ItemExosuitController)) {
                mc.displayGuiScreen(new GuiSocketSelect(held));
                return;
            }
        }

        ItemStack boots = player.inventory.armorInventory[0];
        // At END the vanilla jump has already lifted the player off the ground.
        if (jumpPressed && jumpCooldown == 0 && boots != null && boots.getItem() instanceof ItemPsimetalExosuitBoots
            && !player.onGround && !player.capabilities.isFlying && !player.isInWater() && !player.handleLavaMovement()
            && player.ridingEntity == null) {
            PsiNetwork.channel().sendToServer(new MessageTriggerJumpSpell());
            jumpCooldown = JUMP_COOLDOWN_TICKS;
        }
    }
}
