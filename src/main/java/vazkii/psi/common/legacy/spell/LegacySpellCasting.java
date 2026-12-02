package vazkii.psi.common.legacy.spell;

import java.util.ArrayList;
import java.util.Optional;
import java.util.function.Consumer;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import vazkii.psi.Psi;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.api.spell.SpellCastEvent;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemLoopcastSpellBullet;
import vazkii.psi.common.legacy.player.NetworkPlayerPsiSync;
import vazkii.psi.common.legacy.player.PsiEnergyRuntime;
import vazkii.psi.common.legacy.player.PsiPlayerProperties;
import vazkii.psi.common.spell.SpellContext;

/** Shared admission/payment with authoritative server execution and opt-in client prediction. */
public final class LegacySpellCasting {

    private LegacySpellCasting() {}

    public static Optional<ArrayList<Entity>> cast(World world, EntityPlayer player, PsiPlayerProperties data,
        ItemStack bullet, ItemStack cad, int cooldown, int particles, float sound, Consumer<SpellContext> configure,
        int reservoir) {
        if (ItemLoopcastSpellBullet.stopIfLoopcasting(bullet, player, data)) return Optional.empty();
        if (data.state()
            .overflowed()
            || data.state()
                .availablePsi() <= 0
            || cad == null
            || cad.stackSize <= 0
            || !ISpellAcceptor.hasSpell(bullet)
            || !ItemCAD.isTruePlayer(player)) {
            return Optional.empty();
        }
        ISpellAcceptor acceptor = ISpellAcceptor.acceptor(bullet);
        SpellDocument spell = acceptor.getSpell();
        SpellContext context = new SpellContext().setPlayer(player)
            .setSpell(spell);
        if (configure != null) configure.accept(context);
        if (!context.isValid()) return Optional.empty();
        if (!context.cspell.metadata()
            .evaluateAgainst(cad)) {
            if (!world.isRemote) feedback(player, "psimisc.weak_cad");
            return Optional.empty();
        }
        int cost = Math.max(
            ItemCAD.getRealCost(
                cad,
                bullet,
                context.cspell.metadata()
                    .cost())
                - reservoir,
            0);
        PreSpellCastEvent event = new PreSpellCastEvent(
            cost,
            sound,
            particles,
            cooldown,
            spell,
            context,
            player,
            data,
            cad,
            bullet);
        if (MinecraftForge.EVENT_BUS.post(event)) {
            String message = event.getCancellationMessage();
            if (message != null && !message.isEmpty()) feedback(player, message);
            return Optional.empty();
        }
        cooldown = event.getCooldown();
        sound = event.getSound();
        particles = event.getParticles();
        cost = event.getCost();
        spell = event.getSpell();
        context = event.getContext();
        if (cost > 0) PsiEnergyRuntime.deduct(data, cost, cooldown, true, false, false, NetworkPlayerPsiSync.INSTANCE);
        if (!world.isRemote && cost != 0 && sound > 0)
            world.playSoundAtEntity(player, "psi:cad_shoot", sound, (float) (0.5 + Math.random() * 0.5));
        ArrayList<Entity> entities = new ArrayList<>();
        if (world.isRemote) {
            if (particles > 0) Psi.proxy.spawnCastParticles(world, player, cad, particles);
            acceptor.predictSpell(context);
        } else entities = acceptor.castSpell(context);
        MinecraftForge.EVENT_BUS.post(new SpellCastEvent(spell, context, player, data, cad, bullet));
        return Optional.of(entities);
    }

    private static void feedback(EntityPlayer player, String key) {
        ChatComponentTranslation message = new ChatComponentTranslation(key);
        message.getChatStyle()
            .setColor(EnumChatFormatting.RED);
        player.addChatMessage(message);
    }
}
