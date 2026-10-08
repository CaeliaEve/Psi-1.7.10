# Review package d006f973a0f37b3c9e12a6530232578755e3565c..dfef1e2c635edb24ffa1b3da238e1818f946f2de

## Commits
dfef1e2 feat: synchronize player energy through Forge networking

## Files
 src/main/java/vazkii/psi/Psi.java                  |  10 +
 .../java/vazkii/psi/client/ClientEnergyInbox.java  |  45 ++
 src/main/java/vazkii/psi/client/ClientProxy.java   |  49 ++
 src/main/java/vazkii/psi/common/CommonProxy.java   |  15 +
 .../common/legacy/player/NetworkPlayerPsiSync.java |  36 +
 .../psi/common/legacy/player/PsiEnergyRuntime.java |  13 +
 .../common/legacy/player/PsiPlayerEnergyView.java  |  73 ++
 .../common/legacy/player/PsiPlayerGameplay.java    |  51 ++
 .../common/legacy/player/PsiPlayerProperties.java  |   5 +
 .../java/vazkii/psi/common/network/PsiNetwork.java |  55 ++
 .../psi/common/network/message/EnergyMessage.java  |  12 +
 .../common/network/message/MessageDataSync.java    |  50 ++
 .../common/network/message/MessageDeductPsi.java   |  63 ++
 .../common/network/message/MessagePsiOverflow.java |  42 ++
 src/main/resources/mcmod.info                      |   2 +-
 src/test/java/vazkii/psi/ModContractTest.java      |  81 ++-
 .../player/LegacyEnergyNetworkScenarios.java       | 793 +++++++++++++++++++++
 .../legacy/player/LegacyForgeFixtureRuntime.java   |   6 +
 .../common/legacy/player/PsiEnergyNetworkTest.java |  51 ++
 19 files changed, 1450 insertions(+), 2 deletions(-)

## Diff
diff --git a/src/main/java/vazkii/psi/Psi.java b/src/main/java/vazkii/psi/Psi.java
index dfba7c4..06adbcc 100644
--- a/src/main/java/vazkii/psi/Psi.java
+++ b/src/main/java/vazkii/psi/Psi.java
@@ -1,33 +1,43 @@
 /*
  * This class is distributed as part of the Psi Mod.
  * Get the Source Code in GitHub:
  * https://github.com/Vazkii/Psi
  * Psi is Open Source and distributed under the
  * Psi License: https://psi.vazkii.net/license.php
  */
 package vazkii.psi;
 
 import cpw.mods.fml.common.Mod;
+import cpw.mods.fml.common.SidedProxy;
 import cpw.mods.fml.common.event.FMLPreInitializationEvent;
+import vazkii.psi.common.CommonProxy;
 import vazkii.psi.common.item.base.ModCADComponents;
 import vazkii.psi.common.item.base.ModCADItem;
 import vazkii.psi.common.item.component.DefaultStats;
+import vazkii.psi.common.legacy.player.PsiPlayerGameplay;
 import vazkii.psi.common.legacy.player.PsiPlayerLifecycle;
+import vazkii.psi.common.network.PsiNetwork;
 
 /** Forge identity for the independent 1.7.10 backport foundation. */
 @Mod(
     modid = "psi",
     name = "Psi",
     version = "1.7.10-0.1.0-foundation",
     acceptedMinecraftVersions = "[1.7.10]",
     dependencies = "required-after:angelica@[2.2.29,);required-after:gtnhlib@[0.11.52,)")
 public final class Psi {
 
+    @SidedProxy(clientSide = "vazkii.psi.client.ClientProxy", serverSide = "vazkii.psi.common.CommonProxy")
+    public static CommonProxy proxy;
+
     @Mod.EventHandler
     public void preInit(FMLPreInitializationEvent event) {
         ModCADComponents.register();
         ModCADItem.register();
         DefaultStats.register();
         PsiPlayerLifecycle.register();
+        PsiNetwork.initialize();
+        PsiPlayerGameplay.register();
+        proxy.registerHandlers();
     }
 }
diff --git a/src/main/java/vazkii/psi/client/ClientEnergyInbox.java b/src/main/java/vazkii/psi/client/ClientEnergyInbox.java
new file mode 100644
index 0000000..7e9e239
--- /dev/null
+++ b/src/main/java/vazkii/psi/client/ClientEnergyInbox.java
@@ -0,0 +1,45 @@
+package vazkii.psi.client;
+
+import java.util.ArrayDeque;
+import java.util.Queue;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.network.INetHandler;
+
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+import vazkii.psi.common.network.message.EnergyMessage;
+
+/** Connection-scoped FIFO: the network thread only copies, the game thread applies. */
+public final class ClientEnergyInbox {
+
+    private final Queue<EnergyMessage> pending = new ArrayDeque<>();
+    private INetHandler active;
+
+    public synchronized void connected(INetHandler connection) {
+        if (active == connection) return;
+        pending.clear();
+        active = connection;
+    }
+
+    public synchronized void disconnected(INetHandler connection) {
+        if (active != connection) return;
+        pending.clear();
+        active = null;
+    }
+
+    public synchronized void enqueue(INetHandler connection, EnergyMessage message) {
+        if (connection != null && connection == active) pending.add(message.snapshot());
+    }
+
+    public synchronized void drain(INetHandler connection, EntityPlayer player) {
+        // Minecraft has no play handler until its player/world is ready. Keep the first login full state.
+        if (connection == null) return;
+        // The connection event can precede Minecraft replacing its old play handler.
+        // Every queued message already belongs to active; a stale drain must leave that FIFO intact.
+        if (connection != active) return;
+        if (player == null) return;
+        PsiPlayerProperties properties = PsiPlayerProperties.get(player);
+        while (!pending.isEmpty()) pending.remove()
+            .apply(properties);
+    }
+}
diff --git a/src/main/java/vazkii/psi/client/ClientProxy.java b/src/main/java/vazkii/psi/client/ClientProxy.java
new file mode 100644
index 0000000..7cc3bc1
--- /dev/null
+++ b/src/main/java/vazkii/psi/client/ClientProxy.java
@@ -0,0 +1,49 @@
+package vazkii.psi.client;
+
+import net.minecraft.client.Minecraft;
+import net.minecraft.network.INetHandler;
+
+import cpw.mods.fml.common.FMLCommonHandler;
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+import cpw.mods.fml.common.gameevent.TickEvent;
+import cpw.mods.fml.common.network.FMLNetworkEvent;
+import vazkii.psi.common.CommonProxy;
+import vazkii.psi.common.network.message.EnergyMessage;
+
+/** The only boundary that links Minecraft's client singleton. */
+public final class ClientProxy extends CommonProxy {
+
+    private final ClientEnergyInbox inbox = new ClientEnergyInbox();
+    private boolean registered;
+
+    @Override
+    public synchronized void registerHandlers() {
+        if (registered) return;
+        FMLCommonHandler.instance()
+            .bus()
+            .register(this);
+        registered = true;
+    }
+
+    @Override
+    public void enqueue(INetHandler connection, EnergyMessage message) {
+        inbox.enqueue(connection, message);
+    }
+
+    @SubscribeEvent
+    public void connected(FMLNetworkEvent.ClientConnectedToServerEvent event) {
+        inbox.connected(event.handler);
+    }
+
+    @SubscribeEvent
+    public void disconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
+        inbox.disconnected(event.handler);
+    }
+
+    @SubscribeEvent
+    public void tick(TickEvent.ClientTickEvent event) {
+        if (event.phase != TickEvent.Phase.START) return;
+        Minecraft minecraft = Minecraft.getMinecraft();
+        inbox.drain(minecraft.getNetHandler(), minecraft.thePlayer);
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/CommonProxy.java b/src/main/java/vazkii/psi/common/CommonProxy.java
new file mode 100644
index 0000000..88471e7
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/CommonProxy.java
@@ -0,0 +1,15 @@
+package vazkii.psi.common;
+
+import net.minecraft.network.INetHandler;
+
+import vazkii.psi.common.network.message.EnergyMessage;
+
+/** Dedicated-server boundary; only the injected client proxy may accept client packets. */
+public class CommonProxy {
+
+    public void registerHandlers() {}
+
+    public void enqueue(INetHandler connection, EnergyMessage message) {
+        throw new IllegalStateException("Client energy packet received through the server proxy");
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/NetworkPlayerPsiSync.java b/src/main/java/vazkii/psi/common/legacy/player/NetworkPlayerPsiSync.java
new file mode 100644
index 0000000..2b5f6d0
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/NetworkPlayerPsiSync.java
@@ -0,0 +1,36 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.player.EntityPlayerMP;
+
+import vazkii.psi.common.network.PsiNetwork;
+import vazkii.psi.common.network.message.MessageDataSync;
+import vazkii.psi.common.network.message.MessageDeductPsi;
+import vazkii.psi.common.network.message.MessagePsiOverflow;
+
+/** The runtime's server-only transport, always addressed to the owning player. */
+public final class NetworkPlayerPsiSync implements PlayerPsiSync {
+
+    public static final NetworkPlayerPsiSync INSTANCE = new NetworkPlayerPsiSync();
+
+    private NetworkPlayerPsiSync() {}
+
+    public void sendFull(EntityPlayerMP player) {
+        if (!player.worldObj.isRemote) PsiNetwork.channel()
+            .sendTo(
+                new MessageDataSync(
+                    PsiPlayerProperties.get(player)
+                        .state()
+                        .write()),
+                player);
+    }
+
+    public void sendDeduction(EntityPlayerMP player, int previous, int current, int cooldown, boolean shatter) {
+        if (!player.worldObj.isRemote) PsiNetwork.channel()
+            .sendTo(new MessageDeductPsi(previous, current, cooldown, shatter), player);
+    }
+
+    public void sendOverflow(EntityPlayerMP player, boolean overflowed) {
+        if (!player.worldObj.isRemote) PsiNetwork.channel()
+            .sendTo(new MessagePsiOverflow(overflowed), player);
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java
index 625f646..668a378 100644
--- a/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java
@@ -11,20 +11,33 @@ import vazkii.psi.api.cad.ICAD;
 import vazkii.psi.api.cad.RegenPsiEvent;
 
 /** Applies source-ordered energy changes to the bound player, unique CAD, Forge events and server snapshot. */
 public final class PsiEnergyRuntime {
 
     private PsiEnergyRuntime() {}
 
     public static void tick(PsiPlayerProperties properties, PlayerPsiSync sync) {
         EntityPlayer player = properties.boundPlayer();
         if (player == null) return;
+        properties.energyView()
+            .beginTick(
+                properties.state()
+                    .availablePsi());
+        try {
+            tickEnergy(properties, player, sync);
+        } finally {
+            properties.energyView()
+                .endTick();
+        }
+    }
+
+    private static void tickEnergy(PsiPlayerProperties properties, EntityPlayer player, PlayerPsiSync sync) {
         PlayerPsiState state = properties.state();
         int max = properties.getTotalPsi();
         state.availablePsi(Math.min(max, state.availablePsi()));
         ItemStack stack = PsiAPI.getPlayerCAD(player);
         ICAD cad = stack == null ? null : (ICAD) stack.getItem();
         if (cad != null && cad.getStatValue(stack, EnumCADStat.OVERFLOW) == -1) {
             state.availablePsi(max);
             return;
         }
         RegenPsiEvent event = new RegenPsiEvent(player, properties, stack);
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerEnergyView.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerEnergyView.java
new file mode 100644
index 0000000..695cba0
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerEnergyView.java
@@ -0,0 +1,73 @@
+package vazkii.psi.common.legacy.player;
+
+import java.util.ArrayList;
+import java.util.Collections;
+import java.util.Iterator;
+import java.util.List;
+
+/** Transient interpolation and deduction animations; never serialized with PlayerPsiState. */
+public final class PsiPlayerEnergyView {
+
+    private int lastAvailablePsi;
+    private boolean deductTick;
+    private final List<Deduction> deductions = new ArrayList<>();
+
+    public int lastAvailablePsi() {
+        return lastAvailablePsi;
+    }
+
+    public boolean deductTick() {
+        return deductTick;
+    }
+
+    public List<Deduction> deductions() {
+        return Collections.unmodifiableList(deductions);
+    }
+
+    public void capture(int available) {
+        lastAvailablePsi = available;
+    }
+
+    public void deducted(int previous, int amount, boolean shatter) {
+        deductTick = true;
+        if (amount > previous) amount = previous;
+        if (amount < 0) amount = 0;
+        if (amount != 0) deductions.add(new Deduction(previous, amount, shatter));
+    }
+
+    void beginTick(int available) {
+        if (deductTick) deductTick = false;
+        else lastAvailablePsi = available;
+    }
+
+    void endTick() {
+        for (Iterator<Deduction> iterator = deductions.iterator(); iterator.hasNext();) {
+            Deduction deduction = iterator.next();
+            if (deduction.invalid) iterator.remove();
+            else deduction.tick();
+        }
+    }
+
+    public static final class Deduction {
+
+        public final int current, deduct, cd = 20;
+        public final boolean shatter;
+        public int elapsed;
+        public boolean invalid;
+
+        private Deduction(int current, int deduct, boolean shatter) {
+            this.current = current;
+            this.deduct = deduct;
+            this.shatter = shatter;
+        }
+
+        private void tick() {
+            elapsed++;
+            if (elapsed >= cd) invalid = true;
+        }
+
+        public float getPercentile(float partialTicks) {
+            return 1F - Math.min(1F, (elapsed + partialTicks) / cd);
+        }
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerGameplay.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerGameplay.java
new file mode 100644
index 0000000..ab3dd91
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerGameplay.java
@@ -0,0 +1,51 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.entity.player.EntityPlayerMP;
+
+import cpw.mods.fml.common.FMLCommonHandler;
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+import cpw.mods.fml.common.gameevent.PlayerEvent;
+import cpw.mods.fml.common.gameevent.TickEvent;
+
+/** Only the implemented energy tick and synchronization lifecycle are installed. */
+public final class PsiPlayerGameplay {
+
+    private static final PsiPlayerGameplay INSTANCE = new PsiPlayerGameplay();
+    private static boolean registered;
+
+    private PsiPlayerGameplay() {}
+
+    public static synchronized void register() {
+        if (registered) return;
+        FMLCommonHandler.instance()
+            .bus()
+            .register(INSTANCE);
+        registered = true;
+    }
+
+    @SubscribeEvent
+    public void tick(TickEvent.PlayerTickEvent event) {
+        if (event.phase == TickEvent.Phase.END)
+            PsiEnergyRuntime.tick(PsiPlayerProperties.get(event.player), NetworkPlayerPsiSync.INSTANCE);
+    }
+
+    @SubscribeEvent
+    public void login(PlayerEvent.PlayerLoggedInEvent event) {
+        full(event.player);
+    }
+
+    @SubscribeEvent
+    public void respawn(PlayerEvent.PlayerRespawnEvent event) {
+        full(event.player);
+    }
+
+    @SubscribeEvent
+    public void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
+        full(event.player);
+    }
+
+    private static void full(EntityPlayer player) {
+        if (player instanceof EntityPlayerMP) NetworkPlayerPsiSync.INSTANCE.sendFull((EntityPlayerMP) player);
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
index 0a4189d..c823db7 100644
--- a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
@@ -6,26 +6,31 @@ import net.minecraft.entity.Entity;
 import net.minecraft.entity.player.EntityPlayer;
 import net.minecraft.nbt.NBTTagCompound;
 import net.minecraft.world.World;
 import net.minecraftforge.common.IExtendedEntityProperties;
 
 /** Player-owned persisted state; rebinding never resets progress. */
 public final class PsiPlayerProperties implements IExtendedEntityProperties {
 
     public static final String KEY = "psi.player_data";
     private PlayerPsiState state = new PlayerPsiState();
+    private final PsiPlayerEnergyView energyView = new PsiPlayerEnergyView();
     private WeakReference<EntityPlayer> owner = new WeakReference<>(null);
 
     public PlayerPsiState state() {
         return state;
     }
 
+    public PsiPlayerEnergyView energyView() {
+        return energyView;
+    }
+
     public EntityPlayer boundPlayer() {
         return owner.get();
     }
 
     @Override
     public void init(Entity entity, World world) {
         if (!(entity instanceof EntityPlayer)) {
             throw new IllegalArgumentException("Psi properties require a player");
         }
         owner = new WeakReference<>((EntityPlayer) entity);
diff --git a/src/main/java/vazkii/psi/common/network/PsiNetwork.java b/src/main/java/vazkii/psi/common/network/PsiNetwork.java
new file mode 100644
index 0000000..4fc2ba4
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/network/PsiNetwork.java
@@ -0,0 +1,55 @@
+package vazkii.psi.common.network;
+
+import cpw.mods.fml.common.network.NetworkRegistry;
+import cpw.mods.fml.common.network.simpleimpl.IMessage;
+import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
+import cpw.mods.fml.common.network.simpleimpl.MessageContext;
+import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
+import cpw.mods.fml.relauncher.Side;
+import vazkii.psi.Psi;
+import vazkii.psi.common.network.message.MessageDataSync;
+import vazkii.psi.common.network.message.MessageDeductPsi;
+import vazkii.psi.common.network.message.MessagePsiOverflow;
+
+public final class PsiNetwork {
+
+    private static SimpleNetworkWrapper network;
+
+    private PsiNetwork() {}
+
+    public static synchronized void initialize() {
+        if (network != null) return;
+        network = NetworkRegistry.INSTANCE.newSimpleChannel("psi");
+        network.registerMessage(FullHandler.class, MessageDataSync.class, 0, Side.CLIENT);
+        network.registerMessage(DeductionHandler.class, MessageDeductPsi.class, 1, Side.CLIENT);
+        network.registerMessage(OverflowHandler.class, MessagePsiOverflow.class, 2, Side.CLIENT);
+    }
+
+    public static SimpleNetworkWrapper channel() {
+        return network;
+    }
+
+    public static final class FullHandler implements IMessageHandler<MessageDataSync, IMessage> {
+
+        public IMessage onMessage(MessageDataSync message, MessageContext context) {
+            Psi.proxy.enqueue(context.netHandler, message);
+            return null;
+        }
+    }
+
+    public static final class DeductionHandler implements IMessageHandler<MessageDeductPsi, IMessage> {
+
+        public IMessage onMessage(MessageDeductPsi message, MessageContext context) {
+            Psi.proxy.enqueue(context.netHandler, message);
+            return null;
+        }
+    }
+
+    public static final class OverflowHandler implements IMessageHandler<MessagePsiOverflow, IMessage> {
+
+        public IMessage onMessage(MessagePsiOverflow message, MessageContext context) {
+            Psi.proxy.enqueue(context.netHandler, message);
+            return null;
+        }
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/network/message/EnergyMessage.java b/src/main/java/vazkii/psi/common/network/message/EnergyMessage.java
new file mode 100644
index 0000000..4f83583
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/network/message/EnergyMessage.java
@@ -0,0 +1,12 @@
+package vazkii.psi.common.network.message;
+
+import cpw.mods.fml.common.network.simpleimpl.IMessage;
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+
+/** A decoded energy update, copied before crossing into the game thread. */
+public interface EnergyMessage extends IMessage {
+
+    EnergyMessage snapshot();
+
+    void apply(PsiPlayerProperties properties);
+}
diff --git a/src/main/java/vazkii/psi/common/network/message/MessageDataSync.java b/src/main/java/vazkii/psi/common/network/message/MessageDataSync.java
new file mode 100644
index 0000000..f6013f6
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/network/message/MessageDataSync.java
@@ -0,0 +1,50 @@
+package vazkii.psi.common.network.message;
+
+import net.minecraft.nbt.NBTTagCompound;
+
+import cpw.mods.fml.common.network.ByteBufUtils;
+import io.netty.buffer.ByteBuf;
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+
+/** Full persisted state, isolated both at construction and after native decoding. */
+public final class MessageDataSync implements EnergyMessage {
+
+    private NBTTagCompound payload;
+
+    public MessageDataSync() {}
+
+    public MessageDataSync(NBTTagCompound tag) {
+        if (tag == null) throw new IllegalArgumentException("Missing full state");
+        payload = (NBTTagCompound) tag.copy();
+    }
+
+    public void fromBytes(ByteBuf buffer) {
+        payload = null;
+        NBTTagCompound decoded = ByteBufUtils.readTag(buffer);
+        if (decoded == null) throw new IllegalArgumentException("Missing full state");
+        payload = (NBTTagCompound) decoded.copy();
+    }
+
+    public void toBytes(ByteBuf buffer) {
+        ByteBufUtils.writeTag(buffer, state());
+    }
+
+    public EnergyMessage snapshot() {
+        return new MessageDataSync(state());
+    }
+
+    public void apply(PsiPlayerProperties properties) {
+        NBTTagCompound tag = state();
+        properties.energyView()
+            .capture(
+                properties.state()
+                    .availablePsi());
+        properties.state()
+            .read(tag);
+    }
+
+    private NBTTagCompound state() {
+        if (payload == null) throw new IllegalStateException("Full state has not been decoded");
+        return payload;
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/network/message/MessageDeductPsi.java b/src/main/java/vazkii/psi/common/network/message/MessageDeductPsi.java
new file mode 100644
index 0000000..cdd993c
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/network/message/MessageDeductPsi.java
@@ -0,0 +1,63 @@
+package vazkii.psi.common.network.message;
+
+import io.netty.buffer.ByteBuf;
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+
+/** Fixed-width signed integers retain the original deduction arithmetic. */
+public final class MessageDeductPsi implements EnergyMessage {
+
+    private int previous, current, cooldown;
+    private boolean shatter, initialized;
+
+    public MessageDeductPsi() {}
+
+    public MessageDeductPsi(int previous, int current, int cooldown, boolean shatter) {
+        this.previous = previous;
+        this.current = current;
+        this.cooldown = cooldown;
+        this.shatter = shatter;
+        initialized = true;
+    }
+
+    public void fromBytes(ByteBuf buffer) {
+        initialized = false;
+        int decodedPrevious = buffer.readInt(), decodedCurrent = buffer.readInt(), decodedCooldown = buffer.readInt();
+        boolean decodedShatter = buffer.readBoolean();
+        previous = decodedPrevious;
+        current = decodedCurrent;
+        cooldown = decodedCooldown;
+        shatter = decodedShatter;
+        initialized = true;
+    }
+
+    public void toBytes(ByteBuf buffer) {
+        requirePayload();
+        buffer.writeInt(previous)
+            .writeInt(current)
+            .writeInt(cooldown)
+            .writeBoolean(shatter);
+    }
+
+    public EnergyMessage snapshot() {
+        requirePayload();
+        return new MessageDeductPsi(previous, current, cooldown, shatter);
+    }
+
+    public void apply(PsiPlayerProperties properties) {
+        requirePayload();
+        properties.energyView()
+            .capture(
+                properties.state()
+                    .availablePsi());
+        properties.state()
+            .availablePsi(current);
+        properties.state()
+            .regenCooldown(cooldown);
+        properties.energyView()
+            .deducted(previous, previous - current, shatter);
+    }
+
+    private void requirePayload() {
+        if (!initialized) throw new IllegalStateException("Deduction has not been decoded");
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/network/message/MessagePsiOverflow.java b/src/main/java/vazkii/psi/common/network/message/MessagePsiOverflow.java
new file mode 100644
index 0000000..b7a03b5
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/network/message/MessagePsiOverflow.java
@@ -0,0 +1,42 @@
+package vazkii.psi.common.network.message;
+
+import io.netty.buffer.ByteBuf;
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+
+public final class MessagePsiOverflow implements EnergyMessage {
+
+    private boolean overflowed, initialized;
+
+    public MessagePsiOverflow() {}
+
+    public MessagePsiOverflow(boolean overflowed) {
+        this.overflowed = overflowed;
+        initialized = true;
+    }
+
+    public void fromBytes(ByteBuf buffer) {
+        initialized = false;
+        overflowed = buffer.readBoolean();
+        initialized = true;
+    }
+
+    public void toBytes(ByteBuf buffer) {
+        requirePayload();
+        buffer.writeBoolean(overflowed);
+    }
+
+    public EnergyMessage snapshot() {
+        requirePayload();
+        return new MessagePsiOverflow(overflowed);
+    }
+
+    public void apply(PsiPlayerProperties properties) {
+        requirePayload();
+        properties.state()
+            .overflowed(overflowed);
+    }
+
+    private void requirePayload() {
+        if (!initialized) throw new IllegalStateException("Overflow has not been decoded");
+    }
+}
diff --git a/src/main/resources/mcmod.info b/src/main/resources/mcmod.info
index 1bc2b0a..3cb80b0 100644
--- a/src/main/resources/mcmod.info
+++ b/src/main/resources/mcmod.info
@@ -1,17 +1,17 @@
 {
   "modListVersion": 2,
   "modList": [
     {
       "modid": "${modId}",
       "name": "${modName}",
-      "description": "Independent Forge 1.7.10 backport of Psi. Foundation only; gameplay is not implemented.",
+      "description": "Independent Forge 1.7.10 backport of Psi. Partial implementation with CAD components and synchronized player energy; full gameplay port in progress.",
       "version": "${modVersion}",
       "mcversion": "${minecraftVersion}",
       "url": "https://github.com/Vazkii/Psi",
       "authorList": ["Vazkii", "Psi contributors"],
       "credits": "Original Psi by Vazkii and contributors. Independent 1.7.10 platform changes by Caelia with Codex assistance.",
       "requiredMods": ["angelica", "gtnhlib"],
       "dependencies": ["angelica", "gtnhlib"],
       "useDependencyInformation": false
     }
   ]
diff --git a/src/test/java/vazkii/psi/ModContractTest.java b/src/test/java/vazkii/psi/ModContractTest.java
index 4dc2f69..b085655 100644
--- a/src/test/java/vazkii/psi/ModContractTest.java
+++ b/src/test/java/vazkii/psi/ModContractTest.java
@@ -1,15 +1,16 @@
 package vazkii.psi;
 
 import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
 import static org.junit.jupiter.api.Assertions.assertEquals;
 import static org.junit.jupiter.api.Assertions.assertNotNull;
+import static org.junit.jupiter.api.Assertions.assertThrows;
 import static org.junit.jupiter.api.Assertions.assertTrue;
 import static org.junit.jupiter.api.Assertions.fail;
 
 import org.junit.jupiter.api.Test;
 
 import cpw.mods.fml.common.Mod;
 
 class ModContractTest {
 
     // Detects a missing entry, a wrong Forge identity, or an absent required mod.
@@ -32,21 +33,21 @@ class ModContractTest {
     @Test
     void dedicatedServerLoadsAndInitializesTheEntryWithoutClientClasses() {
         ClassLoader serverLoader = new ClassLoader(getClass().getClassLoader()) {
 
             @Override
             protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                 if (name.startsWith("net.minecraft.client.") || name.startsWith("org.lwjgl.")
                     || name.startsWith("com.gtnewhorizons.angelica.glsm.")) {
                     throw new ClassNotFoundException("Client class unavailable on dedicated server: " + name);
                 }
-                if (!name.equals("vazkii.psi.Psi")) {
+                if (!name.startsWith("vazkii.psi.") || name.startsWith("vazkii.psi.client.")) {
                     return super.loadClass(name, resolve);
                 }
                 Class<?> loaded = findLoadedClass(name);
                 if (loaded == null) {
                     String resource = name.replace('.', '/') + ".class";
                     try (java.io.InputStream input = getParent().getResourceAsStream(resource)) {
                         if (input == null) {
                             throw new ClassNotFoundException(name);
                         }
                         byte[] bytes = input.readAllBytes();
@@ -61,21 +62,99 @@ class ModContractTest {
                 return loaded;
             }
         };
         entryPoint(serverLoader);
         assertDoesNotThrow(() -> {
             Class<?> entry = Class.forName("vazkii.psi.Psi", true, serverLoader);
             entry.getDeclaredFields();
             entry.getDeclaredMethods();
             entry.getDeclaredConstructor()
                 .newInstance();
+            Class<?> proxy = Class.forName("vazkii.psi.common.CommonProxy", true, serverLoader);
+            proxy.getDeclaredFields();
+            proxy.getDeclaredMethods();
+            proxy.getDeclaredConstructor()
+                .newInstance();
         });
+        // Also catch direct client symbols in common/API methods that entry initialization has not called yet.
+        assertDoesNotThrow(() -> {
+            java.nio.file.Path output = java.nio.file.Path.of(System.getProperty("psi.fixture.main"));
+            try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(output)) {
+                for (java.nio.file.Path file : files.filter(
+                    path -> path.toString()
+                        .endsWith(".class"))
+                    .toList()) {
+                    String name = output.relativize(file)
+                        .toString()
+                        .replace('\\', '/');
+                    if (name.startsWith("vazkii/psi/common/") || name.startsWith("vazkii/psi/api/")
+                        || name.equals("vazkii/psi/Psi.class")) assertCommonBytecode(file);
+                }
+            }
+        });
+    }
+
+    // Detects silently dropping client packets at the dedicated-server side boundary.
+    @Test
+    void commonProxyRejectsClientEnergyPackets() {
+        assertThrows(
+            IllegalStateException.class,
+            () -> new vazkii.psi.common.CommonProxy()
+                .enqueue(null, new vazkii.psi.common.network.message.MessagePsiOverflow(true)));
+    }
+
+    private static void assertCommonBytecode(java.nio.file.Path file) throws java.io.IOException {
+        try (java.io.DataInputStream input = new java.io.DataInputStream(java.nio.file.Files.newInputStream(file))) {
+            assertEquals(0xcafebabe, input.readInt());
+            input.readUnsignedShort();
+            assertEquals(52, input.readUnsignedShort(), "Common/API base bytecode must be Java8: " + file);
+            int size = input.readUnsignedShort();
+            for (int index = 1; index < size; index++) {
+                int tag = input.readUnsignedByte();
+                switch (tag) {
+                    case 1:
+                        String symbol = input.readUTF();
+                        assertTrue(
+                            !symbol.contains("net/minecraft/client/") && !symbol.contains("org/lwjgl/")
+                                && !symbol.contains("com/gtnewhorizons/angelica/glsm/"),
+                            "Client symbol in common/API bytecode: " + file + " " + symbol);
+                        break;
+                    case 3:
+                    case 4:
+                    case 9:
+                    case 10:
+                    case 11:
+                    case 12:
+                    case 17:
+                    case 18:
+                        input.skipNBytes(4);
+                        break;
+                    case 5:
+                    case 6:
+                        input.skipNBytes(8);
+                        index++;
+                        break;
+                    case 7:
+                    case 8:
+                    case 16:
+                    case 19:
+                    case 20:
+                        input.skipNBytes(2);
+                        break;
+                    case 15:
+                        input.skipNBytes(3);
+                        break;
+                    default:
+                        fail("Unexpected class constant tag " + tag + " in " + file);
+                }
+            }
+        }
     }
 
     private static Class<?> entryPoint(ClassLoader loader) {
         try {
             return Class.forName("vazkii.psi.Psi", false, loader);
         } catch (ClassNotFoundException absent) {
             fail("Forge Psi entry point is not implemented");
             throw new AssertionError(absent);
         }
     }
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyNetworkScenarios.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyNetworkScenarios.java
new file mode 100644
index 0000000..c10d1cc
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyNetworkScenarios.java
@@ -0,0 +1,793 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.File;
+import java.lang.reflect.Field;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraft.network.INetHandler;
+import net.minecraft.util.IChatComponent;
+
+import cpw.mods.fml.common.FMLCommonHandler;
+import cpw.mods.fml.common.discovery.ASMDataTable;
+import cpw.mods.fml.common.event.FMLPreInitializationEvent;
+import cpw.mods.fml.common.gameevent.TickEvent;
+import cpw.mods.fml.common.network.ByteBufUtils;
+import cpw.mods.fml.common.network.FMLEmbeddedChannel;
+import cpw.mods.fml.common.network.FMLNetworkEvent;
+import cpw.mods.fml.common.network.NetworkRegistry;
+import cpw.mods.fml.common.network.internal.FMLProxyPacket;
+import cpw.mods.fml.common.network.simpleimpl.SimpleChannelHandlerWrapper;
+import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
+import cpw.mods.fml.relauncher.Side;
+import io.netty.buffer.ByteBuf;
+import io.netty.buffer.Unpooled;
+import io.netty.channel.embedded.EmbeddedChannel;
+import vazkii.psi.Psi;
+import vazkii.psi.client.ClientEnergyInbox;
+import vazkii.psi.common.network.PsiNetwork;
+import vazkii.psi.common.network.message.EnergyMessage;
+import vazkii.psi.common.network.message.MessageDataSync;
+import vazkii.psi.common.network.message.MessageDeductPsi;
+import vazkii.psi.common.network.message.MessagePsiOverflow;
+
+/** Exercises production packets/queues through the wrapper's registered native codec. */
+public final class LegacyEnergyNetworkScenarios {
+
+    public static void run(String scenario, File directory) throws Exception {
+        // Native Forge exception logging needs the same relaunch-side context as the MP fixture.
+        Field logSide = cpw.mods.fml.relauncher.FMLRelaunchLog.class.getDeclaredField("side");
+        logSide.setAccessible(true);
+        logSide.set(null, Side.SERVER);
+        try {
+            if (scenario.endsWith("lifecycle")) {
+                lifecycle(directory);
+                return;
+            }
+            if (scenario.endsWith("gameplay")) {
+                gameplay(directory);
+                return;
+            }
+            PsiNetwork.initialize();
+            if (scenario.endsWith("outbound")) {
+                outbound(directory);
+                return;
+            }
+            if (scenario.endsWith("codec")) codec();
+            else {
+                EntityPlayer player = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "clientenergy");
+                PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+                if (scenario.endsWith("application")) application(properties);
+                else if (scenario.endsWith("handlers")) handlers(player, properties);
+                else inbox(player, properties);
+            }
+            System.out.println(
+                "ENERGY_NETWORK_EVIDENCE " + scenario
+                    + " native registered codec/production messages/inbox; no game acceptance");
+        } finally {
+            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
+            LegacyEnergyServerFixture.cleanup();
+        }
+    }
+
+    static NBTTagCompound full() {
+        NBTTagCompound tag = new NBTTagCompound();
+        tag.setInteger("availablePsi", 321);
+        tag.setInteger("regenCd", 7);
+        tag.setBoolean("overflowed", true);
+        NBTTagCompound custom = new NBTTagCompound();
+        custom.setInteger("addon", 8);
+        tag.setTag("customData", custom);
+        tag.setDouble("eidosAnchorX", 12.5);
+        tag.setString("extension", "unknown");
+        return tag;
+    }
+
+    static EmbeddedChannel codecChannel() throws Exception {
+        Field field = SimpleNetworkWrapper.class.getDeclaredField("packetCodec");
+        field.setAccessible(true);
+        EmbeddedChannel channel = new EmbeddedChannel(
+            (io.netty.channel.ChannelHandler) field.get(PsiNetwork.channel()));
+        channel.attr(NetworkRegistry.FML_CHANNEL)
+            .set("psi");
+        return channel;
+    }
+
+    static EnergyMessage roundtrip(EnergyMessage message) throws Exception {
+        EmbeddedChannel channel = codecChannel();
+        FMLProxyPacket packet = null;
+        try {
+            assertTrue(channel.writeOutbound(message));
+            packet = (FMLProxyPacket) channel.readOutbound();
+            assertEquals("psi", packet.channel());
+            assertTrue(channel.writeInbound(packet));
+            EnergyMessage decoded = (EnergyMessage) channel.readInbound();
+            assertNotSame(message, decoded);
+            assertNull(channel.readInbound());
+            return decoded;
+        } finally {
+            if (packet != null) packet.payload()
+                .release();
+            channel.finish();
+        }
+    }
+
+    static void codec() throws Exception {
+        // Catches wire omission, wrong discriminator/field order and sharing the source NBT.
+        NBTTagCompound source = full();
+        MessageDataSync full = new MessageDataSync(source);
+        source.setInteger("availablePsi", 1);
+        source.getCompoundTag("customData")
+            .setInteger("addon", 9);
+        source.setString("extension", "changed");
+        FMLProxyPacket packet = (FMLProxyPacket) PsiNetwork.channel()
+            .getPacketFrom(full);
+        try {
+            ByteBuf wire = packet.payload();
+            assertEquals("psi", packet.channel());
+            assertEquals(0, wire.readUnsignedByte());
+            assertTrue(wire.readableBytes() > 2, "full packet must contain an independent NBT snapshot");
+            NBTTagCompound tag = ByteBufUtils.readTag(wire);
+            assertFull(tag);
+            assertEquals(0, wire.readableBytes());
+        } finally {
+            packet.payload()
+                .release();
+        }
+        assertTrue(roundtrip(full) instanceof MessageDataSync);
+        for (boolean flag : new boolean[] { true, false }) {
+            packet = (FMLProxyPacket) PsiNetwork.channel()
+                .getPacketFrom(new MessageDeductPsi(321, -9, 4, flag));
+            try {
+                ByteBuf wire = packet.payload();
+                assertEquals(1, wire.readUnsignedByte());
+                assertEquals(321, wire.readInt());
+                assertEquals(-9, wire.readInt());
+                assertEquals(4, wire.readInt());
+                assertEquals(flag, wire.readBoolean());
+                assertEquals(0, wire.readableBytes());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            PsiPlayerProperties data = new PsiPlayerProperties();
+            roundtrip(new MessageDeductPsi(321, -9, 4, flag)).apply(data);
+            assertEquals(
+                -9,
+                data.state()
+                    .availablePsi());
+            assertEquals(
+                4,
+                data.state()
+                    .regenCooldown());
+            assertEquals(
+                flag,
+                data.energyView()
+                    .deductions()
+                    .get(0).shatter);
+            packet = (FMLProxyPacket) PsiNetwork.channel()
+                .getPacketFrom(new MessagePsiOverflow(flag));
+            try {
+                ByteBuf wire = packet.payload();
+                assertEquals(2, wire.readUnsignedByte());
+                assertEquals(flag, wire.readBoolean());
+                assertEquals(0, wire.readableBytes());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            data.state()
+                .overflowed(!flag);
+            roundtrip(new MessagePsiOverflow(flag)).apply(data);
+            assertEquals(
+                flag,
+                data.state()
+                    .overflowed());
+        }
+        // Catches a truncated payload being accepted as a usable default-valued message.
+        for (int discriminator : new int[] { 0, 1, 2 }) {
+            EmbeddedChannel channel = codecChannel();
+            ByteBuf wire = Unpooled.buffer()
+                .writeByte(discriminator);
+            try {
+                assertThrows(
+                    io.netty.handler.codec.DecoderException.class,
+                    () -> channel.writeInbound(new FMLProxyPacket(wire, "psi")));
+                assertNull(channel.readInbound());
+            } finally {
+                wire.release();
+                channel.finish();
+            }
+        }
+        FMLEmbeddedChannel client = NetworkRegistry.INSTANCE.getChannel("psi", Side.CLIENT);
+        FMLEmbeddedChannel server = NetworkRegistry.INSTANCE.getChannel("psi", Side.SERVER);
+        assertEquals(3, handlerCount(client));
+        assertEquals(0, handlerCount(server));
+    }
+
+    static int handlerCount(FMLEmbeddedChannel channel) {
+        int count = 0;
+        for (java.util.Map.Entry<String, io.netty.channel.ChannelHandler> handler : channel.pipeline())
+            if (handler.getValue() instanceof SimpleChannelHandlerWrapper) count++;
+        return count;
+    }
+
+    static void assertFull(NBTTagCompound tag) {
+        assertEquals(321, tag.getInteger("availablePsi"));
+        assertEquals(7, tag.getInteger("regenCd"));
+        assertTrue(tag.getBoolean("overflowed"));
+        assertEquals(
+            8,
+            tag.getCompoundTag("customData")
+                .getInteger("addon"));
+        assertEquals(12.5, tag.getDouble("eidosAnchorX"));
+        assertEquals("unknown", tag.getString("extension"));
+    }
+
+    static void application(PsiPlayerProperties properties) throws Exception {
+        // Catches skipping previous-energy capture, deductTick, or source animation clamp/expiration ordering.
+        properties.state()
+            .availablePsi(77);
+        EnergyMessage full = roundtrip(new MessageDataSync(full()));
+        full.apply(properties);
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            77,
+            properties.energyView()
+                .lastAvailablePsi());
+        assertFull(
+            properties.state()
+                .write());
+        properties.getCustomData()
+            .setInteger("addon", 44);
+        PsiPlayerProperties independent = new PsiPlayerProperties();
+        full.apply(independent);
+        assertFull(
+            independent.state()
+                .write());
+        properties.state()
+            .availablePsi(77);
+        roundtrip(new MessageDeductPsi(100, 30, 4, true)).apply(properties);
+        assertEquals(
+            77,
+            properties.energyView()
+                .lastAvailablePsi());
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            4,
+            properties.state()
+                .regenCooldown());
+        assertTrue(
+            properties.energyView()
+                .deductTick());
+        PsiPlayerEnergyView.Deduction d = properties.energyView()
+            .deductions()
+            .get(0);
+        assertEquals(100, d.current);
+        assertEquals(70, d.deduct);
+        assertEquals(20, d.cd);
+        assertTrue(d.shatter);
+        roundtrip(new MessagePsiOverflow(false)).apply(properties);
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            4,
+            properties.state()
+                .regenCooldown());
+        LegacyEnergyRuntimeScenarios.RecordingSync sync = new LegacyEnergyRuntimeScenarios.RecordingSync(null);
+        PsiEnergyRuntime.tick(properties, sync);
+        assertFalse(
+            properties.energyView()
+                .deductTick());
+        assertEquals(
+            77,
+            properties.energyView()
+                .lastAvailablePsi());
+        int after = properties.state()
+            .availablePsi();
+        PsiEnergyRuntime.tick(properties, sync);
+        assertEquals(
+            after,
+            properties.energyView()
+                .lastAvailablePsi());
+        for (int tick = 2; tick < 20; tick++) PsiEnergyRuntime.tick(properties, sync);
+        assertEquals(20, d.elapsed);
+        assertTrue(d.invalid);
+        assertEquals(
+            1,
+            properties.energyView()
+                .deductions()
+                .size());
+        PsiEnergyRuntime.tick(properties, sync);
+        assertTrue(
+            properties.energyView()
+                .deductions()
+                .isEmpty());
+        int[][] values = { { 100, 110, 0 }, { 100, -30, 100 }, { 0, -5, 0 }, { -5, -10, 0 },
+            { Integer.MAX_VALUE, -1, 0 }, { Integer.MIN_VALUE, 1, 0 } };
+        for (int[] value : values) {
+            PsiPlayerProperties data = new PsiPlayerProperties();
+            roundtrip(new MessageDeductPsi(value[0], value[1], 0, false)).apply(data);
+            assertEquals(
+                value[2] == 0 ? 0 : 1,
+                data.energyView()
+                    .deductions()
+                    .size());
+            if (value[2] > 0) assertEquals(
+                value[2],
+                data.energyView()
+                    .deductions()
+                    .get(0).deduct);
+        }
+        assertFalse(
+            properties.state()
+                .write()
+                .hasKey("deductTick"));
+        assertFalse(
+            properties.state()
+                .write()
+                .hasKey("lastAvailablePsi"));
+    }
+
+    static final class Connection implements INetHandler {
+
+        public void onDisconnect(IChatComponent reason) {}
+
+        public void onNetworkTick() {}
+
+        public void onConnectionStateTransition(net.minecraft.network.EnumConnectionState oldState,
+            net.minecraft.network.EnumConnectionState newState) {}
+    }
+
+    static void inbox(EntityPlayer player, PsiPlayerProperties properties) throws Exception {
+        // Catches network-thread mutation, non-FIFO application, stale connection writes and lost initial login data.
+        ClientEnergyInbox inbox = new ClientEnergyInbox();
+        Connection old = new Connection(), fresh = new Connection();
+        inbox.connected(old);
+        properties.state()
+            .availablePsi(77);
+        final EnergyMessage full = roundtrip(new MessageDataSync(full()));
+        Thread worker = new Thread(() -> inbox.enqueue(old, full), "psi-network-fixture");
+        worker.start();
+        worker.join();
+        assertEquals(
+            77,
+            properties.state()
+                .availablePsi());
+        inbox.drain(old, player);
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi());
+        inbox.enqueue(old, roundtrip(new MessageDataSync(full())));
+        inbox.enqueue(old, roundtrip(new MessagePsiOverflow(false)));
+        inbox.enqueue(old, roundtrip(new MessageDeductPsi(100, 30, 4, true)));
+        inbox.drain(old, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertEquals(
+            321,
+            properties.energyView()
+                .lastAvailablePsi());
+        inbox.enqueue(old, roundtrip(new MessageDataSync(full())));
+        inbox.disconnected(old);
+        inbox.connected(fresh);
+        inbox.enqueue(old, full);
+        inbox.drain(fresh, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        inbox.enqueue(null, full);
+        inbox.drain(null, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        inbox.enqueue(fresh, full);
+        inbox.drain(null, null);
+        inbox.drain(fresh, null);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        inbox.drain(fresh, player);
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi());
+        inbox.enqueue(fresh, roundtrip(new MessageDeductPsi(321, 20, 4, false)));
+        inbox.drain(old, player);
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi(),
+            "old game handler must not apply new connection data");
+        inbox.drain(fresh, player);
+        assertEquals(
+            20,
+            properties.state()
+                .availablePsi());
+        inbox.connected(fresh);
+        inbox.enqueue(fresh, full);
+        inbox.disconnected(old);
+        inbox.drain(fresh, player);
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi());
+        // Reusing native decoder objects after enqueue must not mutate an already accepted snapshot.
+        inbox.enqueue(fresh, full);
+        ByteBuf changed = Unpooled.buffer();
+        try {
+            NBTTagCompound tag = full();
+            tag.setInteger("availablePsi", 999);
+            tag.getCompoundTag("customData")
+                .setInteger("addon", 99);
+            ByteBufUtils.writeTag(changed, tag);
+            full.fromBytes(changed);
+        } finally {
+            changed.release();
+        }
+        inbox.drain(fresh, player);
+        assertFull(
+            properties.state()
+                .write());
+        EnergyMessage deduction = roundtrip(new MessageDeductPsi(100, 30, 4, true));
+        inbox.enqueue(fresh, deduction);
+        changed = Unpooled.buffer()
+            .writeInt(10)
+            .writeInt(9)
+            .writeInt(1)
+            .writeBoolean(false);
+        try {
+            deduction.fromBytes(changed);
+        } finally {
+            changed.release();
+        }
+        inbox.drain(fresh, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            4,
+            properties.state()
+                .regenCooldown());
+        EnergyMessage overflow = roundtrip(new MessagePsiOverflow(false));
+        inbox.enqueue(fresh, overflow);
+        changed = Unpooled.buffer()
+            .writeBoolean(true);
+        try {
+            overflow.fromBytes(changed);
+        } finally {
+            changed.release();
+        }
+        inbox.drain(fresh, player);
+        assertFalse(
+            properties.state()
+                .overflowed());
+    }
+
+    static void gameplay(File directory) throws Exception {
+        Psi psi = new Psi();
+        FMLPreInitializationEvent event = new FMLPreInitializationEvent(new ASMDataTable(), directory);
+        psi.preInit(event);
+        psi.preInit(event);
+        EntityPlayer player = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "tickenergy");
+        PsiPlayerProperties properties = PsiPlayerProperties.get(player);
+        FMLCommonHandler.instance()
+            .bus()
+            .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
+        assertEquals(
+            0,
+            properties.state()
+                .availablePsi());
+        FMLCommonHandler.instance()
+            .bus()
+            .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
+        assertEquals(
+            25,
+            properties.state()
+                .availablePsi(),
+            "END must regenerate once after repeated preInit");
+        assertNotNull(PsiNetwork.channel());
+    }
+
+    static void handlers(EntityPlayer player, PsiPlayerProperties properties) throws Exception {
+        // Catches an installed message handler dropping a decoded update, replying, or applying it off-thread.
+        vazkii.psi.client.ClientProxy proxy = new vazkii.psi.client.ClientProxy();
+        Psi.proxy = proxy;
+        Field field = proxy.getClass()
+            .getDeclaredField("inbox");
+        field.setAccessible(true);
+        ClientEnergyInbox inbox = (ClientEnergyInbox) field.get(proxy);
+        net.minecraft.network.NetworkManager manager = new net.minecraft.network.NetworkManager(true);
+        net.minecraft.client.network.NetHandlerPlayClient connection = new net.minecraft.client.network.NetHandlerPlayClient(
+            null,
+            null,
+            manager);
+        manager.setNetHandler(connection);
+        proxy.registerHandlers();
+        proxy.registerHandlers();
+        FMLCommonHandler.instance()
+            .bus()
+            .post(new FMLNetworkEvent.ClientConnectedToServerEvent(manager, "MODDED"));
+        properties.state()
+            .availablePsi(77);
+        FMLEmbeddedChannel client = NetworkRegistry.INSTANCE.getChannel("psi", Side.CLIENT);
+        client.attr(NetworkRegistry.NET_HANDLER)
+            .set(connection);
+        FMLProxyPacket packet = (FMLProxyPacket) PsiNetwork.channel()
+            .getPacketFrom(new MessageDataSync(full()));
+        try {
+            final FMLProxyPacket incoming = packet;
+            Thread worker = new Thread(() -> client.writeInbound(incoming), "psi-codec-thread");
+            worker.start();
+            worker.join();
+            client.checkException();
+            assertEquals(
+                77,
+                properties.state()
+                    .availablePsi());
+            inbox.drain(connection, player);
+            assertEquals(
+                321,
+                properties.state()
+                    .availablePsi());
+            assertNull(client.readOutbound());
+            assertNull(client.readInbound());
+        } finally {
+            packet.payload()
+                .release();
+        }
+        for (EnergyMessage message : new EnergyMessage[] { new MessagePsiOverflow(false),
+            new MessageDeductPsi(100, 30, 4, true) }) {
+            packet = (FMLProxyPacket) PsiNetwork.channel()
+                .getPacketFrom(message);
+            try {
+                client.writeInbound(packet);
+            } finally {
+                packet.payload()
+                    .release();
+            }
+        }
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi());
+        inbox.drain(connection, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            321,
+            properties.energyView()
+                .lastAvailablePsi());
+        assertFalse(
+            properties.state()
+                .overflowed());
+        packet = (FMLProxyPacket) PsiNetwork.channel()
+            .getPacketFrom(new MessageDataSync(full()));
+        try {
+            client.writeInbound(packet);
+        } finally {
+            packet.payload()
+                .release();
+        }
+        FMLCommonHandler.instance()
+            .bus()
+            .post(new FMLNetworkEvent.ClientDisconnectionFromServerEvent(manager));
+        inbox.drain(connection, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        FMLCommonHandler.instance()
+            .bus()
+            .unregister(proxy);
+    }
+
+    static EmbeddedChannel transport(net.minecraft.entity.player.EntityPlayerMP player) throws Exception {
+        net.minecraft.network.NetworkManager manager = new net.minecraft.network.NetworkManager(false);
+        EmbeddedChannel channel = new EmbeddedChannel(manager);
+        manager.setConnectionState(net.minecraft.network.EnumConnectionState.PLAY);
+        new net.minecraft.network.NetHandlerPlayServer(player.mcServer, manager, player);
+        cpw.mods.fml.common.network.handshake.NetworkDispatcher
+            .allocAndSet(manager, player.mcServer.getConfigurationManager());
+        return channel;
+    }
+
+    static void outbound(File directory) throws Exception {
+        // Catches send-to-owner being omitted or using the wrong packet/side, through native MP/dispatcher/codec.
+        net.minecraft.entity.player.EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        properties.state()
+            .read(full());
+        EmbeddedChannel channel = transport(player);
+        net.minecraft.entity.player.EntityPlayerMP neighbor = new net.minecraft.entity.player.EntityPlayerMP(
+            player.mcServer,
+            (net.minecraft.world.WorldServer) player.worldObj,
+            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "neighbor"),
+            new net.minecraft.server.management.ItemInWorldManager(player.worldObj));
+        EmbeddedChannel neighborChannel = transport(neighbor);
+        try {
+            NetworkPlayerPsiSync.INSTANCE.sendFull(player);
+            FMLProxyPacket packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet, "full must reach the owning native network channel");
+            try {
+                assertEquals(
+                    0,
+                    packet.payload()
+                        .readUnsignedByte());
+                assertFull(ByteBufUtils.readTag(packet.payload()));
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            NetworkPlayerPsiSync.INSTANCE.sendDeduction(player, 321, -9, 4, true);
+            packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet);
+            try {
+                ByteBuf wire = packet.payload();
+                assertEquals(1, wire.readUnsignedByte());
+                assertEquals(321, wire.readInt());
+                assertEquals(-9, wire.readInt());
+                assertEquals(4, wire.readInt());
+                assertTrue(wire.readBoolean());
+                assertEquals(0, wire.readableBytes());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            NetworkPlayerPsiSync.INSTANCE.sendOverflow(player, false);
+            packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet);
+            try {
+                assertEquals(
+                    2,
+                    packet.payload()
+                        .readUnsignedByte());
+                assertFalse(
+                    packet.payload()
+                        .readBoolean());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            player.worldObj.isRemote = true;
+            NetworkPlayerPsiSync.INSTANCE.sendFull(player);
+            NetworkPlayerPsiSync.INSTANCE.sendDeduction(player, 321, 30, 4, false);
+            NetworkPlayerPsiSync.INSTANCE.sendOverflow(player, true);
+            assertNull(channel.readOutbound());
+            player.worldObj.isRemote = false;
+            PsiEnergyRuntime.deduct(properties, 400, 7, true, false, false, NetworkPlayerPsiSync.INSTANCE);
+            packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet);
+            try {
+                assertEquals(
+                    2,
+                    packet.payload()
+                        .readUnsignedByte());
+                assertTrue(
+                    packet.payload()
+                        .readBoolean());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet);
+            try {
+                ByteBuf wire = packet.payload();
+                assertEquals(1, wire.readUnsignedByte());
+                assertEquals(321, wire.readInt());
+                assertEquals(0, wire.readInt());
+                assertEquals(7, wire.readInt());
+                assertFalse(wire.readBoolean());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            assertNull(channel.readOutbound());
+            assertNull(neighborChannel.readOutbound(), "energy only synchronizes to its owning player");
+        } finally {
+            player.worldObj.isRemote = false;
+            channel.finish();
+            neighborChannel.finish();
+        }
+    }
+
+    static void lifecycle(File directory) throws Exception {
+        // Catches missing login/respawn/dimension synchronization or duplicated FML registration.
+        Psi psi = new Psi();
+        FMLPreInitializationEvent preInit = new FMLPreInitializationEvent(new ASMDataTable(), directory);
+        psi.preInit(preInit);
+        SimpleNetworkWrapper initial = PsiNetwork.channel();
+        psi.preInit(preInit);
+        assertSame(initial, PsiNetwork.channel());
+        net.minecraft.entity.player.EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.get(player);
+        properties.state()
+            .read(full());
+        EmbeddedChannel channel = transport(player);
+        cpw.mods.fml.common.eventhandler.Event[] events = {
+            new cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent(player),
+            new cpw.mods.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent(player),
+            new cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent(player, 0, 1) };
+        try {
+            for (cpw.mods.fml.common.eventhandler.Event event : events) {
+                FMLCommonHandler.instance()
+                    .bus()
+                    .post(event);
+                FMLProxyPacket packet = (FMLProxyPacket) channel.readOutbound();
+                assertNotNull(packet, "lifecycle must send full state");
+                try {
+                    assertEquals(
+                        0,
+                        packet.payload()
+                            .readUnsignedByte());
+                    assertFull(ByteBufUtils.readTag(packet.payload()));
+                } finally {
+                    packet.payload()
+                        .release();
+                }
+                assertNull(channel.readOutbound(), "registering twice must not duplicate full synchronization");
+            }
+            properties.state()
+                .availablePsi(0);
+            properties.state()
+                .regenCooldown(0);
+            FMLCommonHandler.instance()
+                .bus()
+                .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
+            assertEquals(
+                0,
+                properties.state()
+                    .availablePsi());
+            assertNull(channel.readOutbound());
+            FMLCommonHandler.instance()
+                .bus()
+                .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
+            assertEquals(
+                25,
+                properties.state()
+                    .availablePsi());
+            FMLProxyPacket packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet);
+            try {
+                ByteBuf wire = packet.payload();
+                assertEquals(1, wire.readUnsignedByte());
+                assertEquals(0, wire.readInt());
+                assertEquals(25, wire.readInt());
+                assertEquals(0, wire.readInt());
+                assertFalse(wire.readBoolean());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            assertNull(channel.readOutbound());
+        } finally {
+            channel.finish();
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
index 3f94862..e534a6f 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
@@ -46,21 +46,27 @@ public final class LegacyForgeFixtureRuntime {
         Bootstrap.func_151354_b();
         assertNotNull(net.minecraft.init.Blocks.fire);
         assertSame(net.minecraft.init.Blocks.fire, net.minecraft.block.Block.blockRegistry.getObject("minecraft:fire"));
         assertFalse(net.minecraft.block.Block.blockRegistry.containsKey("Minecraft:fire"));
         set(loader, "modController", controller);
         ModMetadata metadata = new ModMetadata();
         metadata.modId = "psi";
         metadata.name = "Psi fixture";
         metadata.version = "1";
         set(controller, "activeContainer", new DummyModContainer(metadata));
+        // FML normally injects this side boundary before preInit; the fresh fixture is a dedicated server.
+        vazkii.psi.Psi.proxy = new vazkii.psi.common.CommonProxy();
         if (scenario.equals("environment")) return;
+        if (scenario.startsWith("energy-network-")) {
+            LegacyEnergyNetworkScenarios.run(scenario, directory);
+            return;
+        }
         if (scenario.startsWith("energy-runtime-")) {
             LegacyEnergyRuntimeScenarios.run(scenario, directory);
             return;
         }
         if (scenario.startsWith("energy-selection-")) {
             LegacyEnergySelectionScenarios.run(scenario, directory);
             return;
         }
         if (scenario.startsWith("cad-") && !scenario.startsWith("cad-components-")) {
             LegacyCADItemScenarios.run(scenario, directory);
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyNetworkTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyNetworkTest.java
new file mode 100644
index 0000000..a2542c6
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyNetworkTest.java
@@ -0,0 +1,51 @@
+package vazkii.psi.common.legacy.player;
+
+import java.nio.file.Path;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiEnergyNetworkTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void registeredCodecPreservesDiscriminatorsWireValuesAndSnapshots() throws Throwable {
+        run("codec");
+    }
+
+    @Test
+    void decodedMessagesApplySourceViewAndAnimationRules() throws Throwable {
+        run("application");
+    }
+
+    @Test
+    void inboxAppliesOnlyOnDrainAndIsolatesConnections() throws Throwable {
+        run("inbox");
+    }
+
+    @Test
+    void preInitRegistersExactlyOneEndTickAndFullLifecycleSync() throws Throwable {
+        run("gameplay");
+    }
+
+    @Test
+    void nativeOwnerTransportCarriesAllThreePackets() throws Throwable {
+        run("outbound");
+    }
+
+    @Test
+    void registeredClientHandlersEnqueueActualDecodedMessages() throws Throwable {
+        run("handlers");
+    }
+
+    @Test
+    void fmlLifecycleSendsFullStateOnTheNativeOwnerChannel() throws Throwable {
+        run("lifecycle");
+    }
+
+    private void run(String scenario) throws Throwable {
+        LegacyForgeFixtureLauncher.run("energy-network-" + scenario, directory.toFile());
+    }
+}
