package vazkii.psi.common.core.handler;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.WorldServer;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import vazkii.psi.Psi;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageAdditiveMotion;
import vazkii.psi.mixins.NetHandlerPlayServerAccessor;

/** Tick-batched additive motion; ordinary velocity packets take priority. */
public final class AdditiveMotionHandler {

    private static final AdditiveMotionHandler INSTANCE = new AdditiveMotionHandler();
    private static final Map<Entity, MotionUpdate> PENDING = new WeakHashMap<>();
    private static boolean registered;

    private AdditiveMotionHandler() {}

    public static synchronized void register() {
        if (registered) return;
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        registered = true;
    }

    public static void addMotion(Entity entity, double x, double y, double z) {
        addMotion(entity, x, y, z, false);
    }

    public static void addMotion(Entity entity, double x, double y, double z, boolean eligible) {
        if (x == 0 && y == 0 && z == 0) return;
        if (entity.worldObj.isRemote) {
            if (eligible) {
                entity.addVelocity(x, y, z);
                Psi.proxy.recordPredictedMotion(x, y, z);
            }
        } else {
            MotionUpdate update = PENDING.computeIfAbsent(entity, ignored -> new MotionUpdate());
            (eligible ? update.predicted : update.unpredicted).add(x, y, z);
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        for (Entity entity : PENDING.keySet()) {
            if (entity.velocityChanged) continue;
            MotionUpdate update = PENDING.get(entity);
            if (update == null) continue;
            Vector3 total = update.predicted.copy()
                .add(update.unpredicted);
            if (entity instanceof EntityPlayerMP) {
                EntityPlayerMP player = (EntityPlayerMP) entity;
                reduceFloatingTicks(player);
                if (!update.predicted.isZero()) send(player, update.predicted, true);
                if (!update.unpredicted.isZero()) send(player, update.unpredicted, false);
                reduceFloatingTicks(player);
            } else entity.addVelocity(total.x, total.y, total.z);
            if (entity.worldObj instanceof WorldServer) {
                MessageAdditiveMotion message = new MessageAdditiveMotion(
                    entity.getEntityId(),
                    total.x,
                    total.y,
                    total.z,
                    false);
                for (EntityPlayer observer : ((WorldServer) entity.worldObj).getEntityTracker()
                    .getTrackingPlayers(entity)) {
                    if (observer != entity && observer instanceof EntityPlayerMP) PsiNetwork.channel()
                        .sendTo(message, (EntityPlayerMP) observer);
                }
            }
        }
        PENDING.clear();
    }

    private static void send(EntityPlayerMP player, Vector3 motion, boolean eligible) {
        PsiNetwork.channel()
            .sendTo(new MessageAdditiveMotion(player.getEntityId(), motion.x, motion.y, motion.z, eligible), player);
    }

    private static void reduceFloatingTicks(EntityPlayerMP player) {
        NetHandlerPlayServerAccessor connection = (NetHandlerPlayServerAccessor) player.playerNetServerHandler;
        // Legacy vanilla has a fixed 80-tick flight threshold.
        connection.psi$setFloatingTickCount(connection.psi$getFloatingTickCount() - 160);
    }

    private static final class MotionUpdate {

        final Vector3 predicted = new Vector3();
        final Vector3 unpredicted = new Vector3();
    }
}
