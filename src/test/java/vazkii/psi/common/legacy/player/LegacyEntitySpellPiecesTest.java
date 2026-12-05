package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.Session;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.IExtendedEntityProperties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.EventBus;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import vazkii.psi.Psi;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.ISpellImmune;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.client.ClientProxy;
import vazkii.psi.common.CommonProxy;
import vazkii.psi.common.player.PlayerPsiState;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.spell.PieceDocument;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.CompiledSpell;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellRuntimeException;
import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.ForgeFixtureRuntime;
import vazkii.psi.fixture.runtime.PlayerFixture;

class LegacyEntitySpellPiecesTest {

    @TempDir
    File directory;

    @Test
    void nativeReadersObserveLiveServerEntities() throws Throwable {
        run(directory);
    }

    private static void run(File directory) throws Throwable {
        ClassLoader context = Thread.currentThread()
            .getContextClassLoader();
        LaunchClassLoader original = Launch.classLoader;
        File originalHome = Launch.minecraftHome;
        Map<String, Object> blackboard = Launch.blackboard;
        Set<URL> urls = new LinkedHashSet<URL>();
        urls.add(
            new File(System.getProperty("psi.fixture.classes")).toURI()
                .toURL());
        urls.add(
            new File(System.getProperty("psi.fixture.main")).toURI()
                .toURL());
        for (ClassLoader loader = LegacyEntitySpellPiecesTest.class.getClassLoader(); loader
            != null; loader = loader.getParent()) {
            if (loader instanceof URLClassLoader) {
                Collections.addAll(urls, ((URLClassLoader) loader).getURLs());
            }
        }
        if (urls.size() == 2) {
            for (String path : System.getProperty("java.class.path")
                .split(java.util.regex.Pattern.quote(File.pathSeparator))) {
                urls.add(
                    new File(path).toURI()
                        .toURL());
            }
        }
        urls.add(
            LegacyEntitySpellPiecesTest.class.getProtectionDomain()
                .getCodeSource()
                .getLocation());
        for (Class<?> type : new Class<?>[] { PlayerPsiState.class, net.minecraft.entity.player.EntityPlayer.class,
            net.minecraftforge.common.IExtendedEntityProperties.class, LaunchClassLoader.class }) {
            URL source = type.getProtectionDomain()
                .getCodeSource()
                .getLocation();
            if (!urls.contains(source)) throw new IllegalStateException("Missing runtime code source: " + source);
        }
        try (LaunchClassLoader runtime = new LaunchClassLoader(urls.toArray(new URL[0]))) {
            runtime.addClassLoaderExclusion("org.junit.");
            runtime.addClassLoaderExclusion("org.opentest4j.");
            Launch.classLoader = runtime;
            Launch.blackboard = new java.util.HashMap<String, Object>();
            Thread.currentThread()
                .setContextClassLoader(runtime);
            runtime.registerTransformer("cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer");
            try {
                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyEntitySpellPiecesTest$Runtime")
                    .getMethod("run", File.class)
                    .invoke(null, directory);
            } catch (InvocationTargetException exception) {
                throw exception.getCause();
            }
        } finally {
            Launch.classLoader = original;
            Launch.minecraftHome = originalHome;
            Launch.blackboard = blackboard;
            Thread.currentThread()
                .setContextClassLoader(context);
        }
    }

    public static final class Runtime {

        public static void run(File directory) throws Exception {
            ForgeFixtureRuntime.run("environment", directory);
            new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
            nativeEntityReaders(directory);
        }

        private static void nativeEntityReaders(File directory) {
            EntityPlayerMP player = EnergyServerFixture.player(directory);
            double maxBase = player.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                .getBaseValue();
            float initialHealth = player.getHealth();
            try {
                EntityItem item = new EntityItem(player.worldObj, 4D, 5D, 6D, new ItemStack(Items.stick));
                CompiledSpell position = compile(graph("operator_entity_position"));
                CompiledSpell height = compile(graph("operator_entity_height"));
                CompiledSpell health = compile(graph("operator_entity_health"));
                SpellCastContext mp = new SpellCastContext(player, player, 0);
                SpellCastContext dropped = new SpellCastContext(player, item, 0);
                assertEquals(0F, player.yOffset);
                assertEquals(1.62F, player.getEyeHeight());
                player.setPosition(1D, 64D, -2D);
                Vector3 first = (Vector3) result(position, mp);
                assertVector(first, 1D, 64D + (double) player.getEyeHeight(), -2D);
                first.x = 99D;
                first.y = 99D;
                assertEquals(1D, player.posX);
                assertEquals(64D, player.posY);
                player.setPosition(2D, 65D, -3D);
                Vector3 second = (Vector3) result(position, mp);
                assertNotSame(first, second);
                assertVector(second, 2D, 65D + (double) player.getEyeHeight(), -3D);
                Vector3 itemFirst = (Vector3) result(position, dropped);
                assertVector(itemFirst, item.posX, item.posY, item.posZ);
                itemFirst.z = 99D;
                assertEquals(6D, item.posZ);
                item.setPosition(-4D, 8D, 9D);
                Vector3 itemSecond = (Vector3) result(position, dropped);
                assertNotSame(itemFirst, itemSecond);
                assertVector(itemSecond, -4D, 8D, 9D);

                Object playerHeight = result(height, mp);
                assertEquals(Float.class, playerHeight.getClass());
                assertEquals(Float.valueOf(player.height), playerHeight);
                Object itemHeight = result(height, dropped);
                assertEquals(Float.class, itemHeight.getClass());
                assertEquals(Float.valueOf(item.height), itemHeight);
                player.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                    .setBaseValue(20D);
                player.setHealth(7F);
                Object ratio = result(health, mp);
                assertEquals(Float.class, ratio.getClass());
                assertEquals(Float.valueOf(7F / 20F), ratio);
                player.setHealth(11F);
                assertEquals(Float.valueOf(11F / 20F), result(health, mp));
                SpellCastContext absent = new SpellCastContext(player, null, 0);
                for (CompiledSpell reader : new CompiledSpell[] { position, height, health }) assertEquals(
                    "psi.spellerror.nulltarget",
                    assertThrows(SpellRuntimeException.class, () -> result(reader, absent)).getMessage());
                assertEquals(
                    "psi.spellerror.nulltarget",
                    assertThrows(SpellRuntimeException.class, () -> result(health, dropped)).getMessage());

                class ImmunePig extends EntityPig implements ISpellImmune {

                    boolean immune;
                    int reads;

                    ImmunePig() {
                        super(player.worldObj);
                    }

                    public boolean isImmune() {
                        reads++;
                        return immune;
                    }
                }
                class Immunity implements IExtendedEntityProperties, ISpellImmune {

                    boolean immune;
                    int reads;

                    public boolean isImmune() {
                        reads++;
                        return immune;
                    }

                    public void init(Entity entity, World world) {}

                    public void saveNBTData(NBTTagCompound tag) {}

                    public void loadNBTData(NBTTagCompound tag) {}
                }
                ImmunePig potionTarget = new ImmunePig();
                potionTarget.setPosition(player.posX, player.posY, player.posZ);
                Object[] potionInputs = { potionTarget, 2D, 3D };
                java.util.List<String> potionReads = new java.util.ArrayList<>();
                SpellCastContext potionCast = new SpellCastContext(player);
                PieceBehavior.Execution potionExecution = new PieceBehavior.Execution() {

                    public Object parameter(String name) {
                        potionReads.add(name);
                        if (name.equals("psi.spellparam.target")) return potionInputs[0];
                        if (name.equals("psi.spellparam.power")) return potionInputs[1];
                        assertEquals("psi.spellparam.time", name);
                        return potionInputs[2];
                    }

                    public SpellCastContext castContext() {
                        return potionCast;
                    }

                    public void debug(String text) {
                        fail("Unexpected debug");
                    }

                    public void stop() {
                        fail("Unexpected stop");
                    }
                };
                PieceBehavior jump = BasicSpellPieces.registry()
                    .resolve("psi:trick_jump_boost");
                assertNull(jump.execute(null, potionExecution));
                assertEquals(
                    Arrays.asList("psi.spellparam.target", "psi.spellparam.power", "psi.spellparam.time"),
                    potionReads);
                assertEquals(
                    1,
                    potionTarget.getActivePotionEffect(Potion.jump)
                        .getAmplifier());
                assertEquals(
                    60,
                    potionTarget.getActivePotionEffect(Potion.jump)
                        .getDuration());
                potionInputs[1] = 1D;
                potionInputs[2] = 1D;
                jump.execute(null, potionExecution);
                assertEquals(
                    1,
                    potionTarget.getActivePotionEffect(Potion.jump)
                        .getAmplifier());
                assertEquals(
                    60,
                    potionTarget.getActivePotionEffect(Potion.jump)
                        .getDuration());
                potionTarget.removePotionEffect(Potion.jump.id);
                Object[][] narrowed = { { 2.9D, 3.9D, 1, 60 }, { Double.NaN, Double.NaN, 0, 20 },
                    { Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Integer.MAX_VALUE, -20 },
                    { 2147483648L, 1L, Integer.MAX_VALUE - 1, 20 } };
                for (Object[] row : narrowed) {
                    potionInputs[1] = row[0];
                    potionInputs[2] = row[1];
                    jump.execute(null, potionExecution);
                    PotionEffect effect = potionTarget.getActivePotionEffect(Potion.jump);
                    assertEquals(row[2], effect.getAmplifier());
                    assertEquals(row[3], effect.getDuration());
                    potionTarget.removePotionEffect(Potion.jump.id);
                }
                potionInputs[1] = potionInputs[2] = 1D;
                EntitySnowball thrown = new EntitySnowball(player.worldObj);
                thrown.isDead = true;
                thrown.ridingEntity = item;
                EntityPig sleeping = new EntityPig(player.worldObj) {

                    @Override
                    public boolean isPlayerSleeping() {
                        return true;
                    }
                };
                Object[][] rejected = { { null, "nulltarget" }, { item, "nulltarget" },
                    { new EntityFishHook(player.worldObj), "immunetarget" },
                    { new EntityDragon(player.worldObj), "immunetarget" },
                    { new EntityWither(player.worldObj), "immunetarget" }, { thrown, "nulltarget" },
                    { sleeping, "immunetarget" } };
                for (Object[] row : rejected) {
                    potionInputs[0] = row[0];
                    potionReads.clear();
                    assertEquals(
                        "psi.spellerror." + row[1],
                        assertThrows(SpellRuntimeException.class, () -> jump.execute(null, potionExecution))
                            .getMessage());
                    assertEquals(Collections.singletonList("psi.spellparam.target"), potionReads);
                }
                potionInputs[0] = potionTarget;
                potionTarget.immune = true;
                assertEquals(
                    "psi.spellerror.immunetarget",
                    assertThrows(SpellRuntimeException.class, () -> jump.execute(null, potionExecution)).getMessage());
                Immunity extension = new Immunity();
                assertEquals(
                    ISpellImmune.PROPERTY_KEY,
                    potionTarget.registerExtendedProperties(ISpellImmune.PROPERTY_KEY, extension));
                int interfaceReads = potionTarget.reads;
                assertNull(jump.execute(null, potionExecution)); // Explicit IEEP false overrides interface fallback.
                assertEquals(interfaceReads, potionTarget.reads);
                assertEquals(1, extension.reads);
                extension.immune = true;
                assertEquals(
                    "psi.spellerror.immunetarget",
                    assertThrows(SpellRuntimeException.class, () -> jump.execute(null, potionExecution)).getMessage());
                extension.immune = false;
                int extensionReads = extension.reads;
                potionTarget.ridingEntity = new EntityItem(player.worldObj) {

                    @Override
                    public boolean shouldRiderSit() {
                        return false;
                    }
                };
                assertFalse(potionTarget.isRiding());
                assertEquals(
                    "psi.spellerror.immunetarget",
                    assertThrows(SpellRuntimeException.class, () -> jump.execute(null, potionExecution)).getMessage());
                potionTarget.ridingEntity = null;
                potionTarget.setHealth(0);
                assertEquals(
                    "psi.spellerror.immunetarget",
                    assertThrows(SpellRuntimeException.class, () -> jump.execute(null, potionExecution)).getMessage());
                assertEquals(extensionReads, extension.reads);
                potionTarget.setHealth(20);
                assertFalse(potionCast.isInRadius(null));
                assertTrue(new SpellCastContext(player, item, 0).isInRadius(player));
                assertTrue(new SpellCastContext(player, item, 0).isInRadius(item));
                potionTarget.setPosition(player.posX + 32, player.posY, player.posZ);
                assertNull(jump.execute(null, potionExecution));
                for (double x : new double[] { player.posX + 32.001, Double.NaN }) {
                    potionTarget.setPosition(x, player.posY, player.posZ);
                    potionReads.clear();
                    assertEquals(
                        "psi.spellerror.outsideradius",
                        assertThrows(SpellRuntimeException.class, () -> jump.execute(null, potionExecution))
                            .getMessage());
                    assertEquals(Collections.singletonList("psi.spellparam.target"), potionReads);
                }

                CompiledSpell look = compile(graph("operator_entity_look"));
                CompiledSpell axialLook = compile(graph("operator_entity_axial_look"));
                float[] angles = { item.rotationYaw, item.rotationPitch, item.prevRotationYaw, item.prevRotationPitch,
                    player.rotationYaw, player.rotationPitch, player.rotationYawHead };
                CommonProxy originalProxy = Psi.proxy;
                try {
                    // Literal modern float results: live angles, both axis ties and zero-vector fallback.
                    float[][] cases = { { 0, 0, 0, -0F, 1, 0, 0, 1 }, { 90, 0, -1, -0F, 0, -1, 0, 0 },
                        { -45, 0, .70710677F, -0F, .70710677F, 0, 0, 1 },
                        { 0, 45, 0, -.70710677F, .70710677F, 0, -1, 0 }, { 0, -45, 0, .70710677F, .70710677F, 0, 1, 0 },
                        { Float.NaN, 0, 0, -0F, 0, 0, 0, -1 } };
                    item.prevRotationYaw = 143;
                    item.prevRotationPitch = 32;
                    for (float[] row : cases) {
                        item.rotationYaw = row[0];
                        item.rotationPitch = row[1];
                        Vector3 view = (Vector3) result(look, dropped);
                        assertVector(view, row[2], row[3], row[4]);
                        view.x = 99;
                        Vector3 again = (Vector3) result(look, dropped);
                        assertNotSame(view, again);
                        assertVector(again, row[2], row[3], row[4]);
                        assertVector((Vector3) result(axialLook, dropped), row[5], row[6], row[7]);
                    }
                    Entity[] moving = { new EntityArrow(player.worldObj), new EntitySnowball(player.worldObj),
                        new EntitySmallFireball(player.worldObj), new EntityFishHook(player.worldObj),
                        new EntityFireworkRocket(player.worldObj), new EntityFallingBlock(player.worldObj) };
                    for (Entity entity : moving) {
                        entity.motionX = .3;
                        entity.motionY = -.6;
                        entity.motionZ = .9;
                        entity.rotationYaw = entity.rotationPitch = 0;
                        SpellCastContext aimed = new SpellCastContext(player, entity, 0);
                        Vector3 velocity = (Vector3) result(look, aimed);
                        assertVector(velocity, .3, -.6, .9);
                        velocity.x = 99;
                        Vector3 again = (Vector3) result(look, aimed);
                        assertNotSame(velocity, again);
                        assertVector(again, .3, -.6, .9);
                        assertVector(new Vector3(entity.motionX, entity.motionY, entity.motionZ), .3, -.6, .9);
                        assertVector((Vector3) result(axialLook, aimed), 0, 0, 1);
                    }
                    Entity[] input = { moving[0] };
                    int[] reads = { 0 };
                    PieceBehavior.Execution execution = new PieceBehavior.Execution() {

                        public Object parameter(String name) {
                            assertEquals("psi.spellparam.target", name);
                            reads[0]++;
                            return input[0];
                        }

                        public SpellCastContext castContext() {
                            throw new AssertionError("Unexpected context access");
                        }

                        public void debug(String message) {
                            fail("Unexpected debug");
                        }

                        public void stop() {
                            fail("Unexpected stop");
                        }
                    };
                    PieceBehavior reader = BasicSpellPieces.registry()
                        .resolve("psi:operator_entity_look");
                    for (double[] row : new double[][] { { 0, -0D, 0 },
                        { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY } }) {
                        input[0].motionX = row[0];
                        input[0].motionY = row[1];
                        input[0].motionZ = row[2];
                        reads[0] = 0;
                        assertVector((Vector3) reader.execute(null, execution), row[0], row[1], row[2]);
                        assertEquals(1, reads[0]);
                    }
                    for (String id : new String[] { "operator_entity_look", "operator_entity_axial_look" }) {
                        PieceBehavior behavior = BasicSpellPieces.registry()
                            .resolve("psi:" + id);
                        input[0] = moving[1];
                        reads[0] = 0;
                        assertNotNull(behavior.execute(null, execution));
                        assertEquals(1, reads[0]);
                        input[0] = null;
                        reads[0] = 0;
                        assertEquals(
                            "psi.spellerror.nulltarget",
                            assertThrows(SpellRuntimeException.class, () -> behavior.execute(null, execution))
                                .getMessage());
                        assertEquals(1, reads[0]);
                    }
                    player.rotationYaw = player.rotationPitch = 0;
                    player.rotationYawHead = 90;
                    assertVector((Vector3) result(look, mp), -1, -0D, 0);
                    assertVector((Vector3) result(axialLook, mp), -1, 0, 0);
                    Session session = new Session("look-fixture", new UUID(0, 1).toString(), "", "legacy") {

                        @Override
                        public GameProfile func_148256_e() {
                            return new GameProfile(new UUID(0, 1), "");
                        }
                    };
                    EntityPlayerSP local = new EntityPlayerSP(null, player.worldObj, session, 0);
                    EntityOtherPlayerMP remote = new EntityOtherPlayerMP(player.worldObj, session.func_148256_e());
                    local.rotationYaw = local.rotationPitch = remote.rotationYaw = remote.rotationPitch = 0;
                    local.rotationYawHead = remote.rotationYawHead = 90;
                    Psi.proxy = new ClientProxy();
                    assertVector((Vector3) result(look, mp), -1, -0D, 0);
                    assertVector((Vector3) result(look, new SpellCastContext(player, remote, 0)), -1, -0D, 0);
                    SpellCastContext localCast = new SpellCastContext(player, local, 0);
                    assertVector((Vector3) result(look, localCast), 0, -0D, 1);
                    assertVector((Vector3) result(axialLook, localCast), 0, 0, 1);
                    local.ridingEntity = item;
                    assertVector((Vector3) result(look, localCast), -1, -0D, 0);
                    assertVector((Vector3) result(axialLook, localCast), -1, 0, 0);
                } finally {
                    Psi.proxy = originalProxy;
                    item.rotationYaw = angles[0];
                    item.rotationPitch = angles[1];
                    item.prevRotationYaw = angles[2];
                    item.prevRotationPitch = angles[3];
                    player.rotationYaw = angles[4];
                    player.rotationPitch = angles[5];
                    player.rotationYawHead = angles[6];
                }

                Vector3 itemVelocity = new Vector3(item.motionX, item.motionY, item.motionZ);
                int originalDimension = player.worldObj.provider.dimensionId;
                try {
                    CompiledSpell motion = compile(graph("operator_entity_motion"));
                    item.motionX = 0.3;
                    item.motionY = -0.6;
                    item.motionZ = 0.9;
                    Vector3 itemMotion = (Vector3) result(motion, dropped);
                    assertVector(itemMotion, 1, -2, 3);
                    itemMotion.x = 99;
                    Vector3 itemAgain = (Vector3) result(motion, dropped);
                    assertNotSame(itemMotion, itemAgain);
                    assertVector(itemAgain, 1, -2, 3);
                    assertVector(new Vector3(item.motionX, item.motionY, item.motionZ), 0.3, -0.6, 0.9);
                    EntityPlayer target = PlayerFixture.player(player.worldObj, "motion-target");
                    target.motionX = 0.3;
                    target.motionY = -0.6;
                    target.motionZ = 0.9;
                    SpellCastContext aimed = new SpellCastContext(player, target, 0);
                    EventBus bus = FMLCommonHandler.instance()
                        .bus();
                    Consumer<EntityPlayer> start = subject -> bus
                        .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, subject));
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    target.setPosition(0, 64, 0);
                    start.accept(target);
                    target.setPosition(1, 64, 0);
                    bus.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, target));
                    PsiPlayerProperties targetData = PsiPlayerProperties.get(target);
                    assertEquals(
                        25,
                        targetData.state()
                            .availablePsi());
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    NBTTagCompound beforeHistory = new NBTTagCompound();
                    targetData.saveNBTData(beforeHistory);
                    start.accept(target);
                    target.setPosition(1.5, 64, 0);
                    PsiPlayerProperties.attach(target);
                    Vector3 estimated = (Vector3) result(motion, aimed);
                    assertVector(estimated, 5, 0, 0);
                    estimated.x = 99;
                    Vector3 estimatedAgain = (Vector3) result(motion, aimed);
                    assertNotSame(estimated, estimatedAgain);
                    assertVector(estimatedAgain, 5, 0, 0);
                    assertEquals(1.5, target.posX);
                    assertEquals(0.3, target.motionX);
                    start.accept(target);
                    target.setPosition(2.5, 64, 0);
                    assertVector((Vector3) result(motion, aimed), 5, 0, 0);
                    for (double x : new double[] { 4, 7, Double.NaN }) {
                        target.setPosition(x, 64, 0);
                        assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    }
                    target.setPosition(0, 64, 0);
                    target.setHealth(0);
                    start.accept(target);
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    target.setHealth(20);
                    target.setPosition(1, 64, 0);
                    start.accept(target);
                    target.setPosition(1.5, 64, 0);
                    assertVector((Vector3) result(motion, aimed), 5, 0, 0);
                    bus.post(
                        new PlayerEvent.PlayerChangedDimensionEvent(target, originalDimension, originalDimension + 1));
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    start.accept(target);
                    target.setPosition(3, 64, 0);
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    start.accept(target);
                    assertVector((Vector3) result(motion, aimed), 5, 0, 0);
                    player.worldObj.provider.dimensionId = originalDimension + 1;
                    start.accept(target);
                    target.setPosition(4.5, 64, 0);
                    assertVector((Vector3) result(motion, aimed), 1, -2, 3);
                    start.accept(target);
                    assertVector((Vector3) result(motion, aimed), 5, 0, 0);
                    NBTTagCompound saved = new NBTTagCompound();
                    targetData.saveNBTData(saved);
                    assertEquals(beforeHistory, saved);
                    EntityPlayer clone = PlayerFixture.player(player.worldObj, "motion-clone");
                    PsiPlayerProperties.get(clone)
                        .loadNBTData(saved);
                    clone.setPosition(4.5, 64, 0);
                    SpellCastContext cloned = new SpellCastContext(player, clone, 0);
                    assertVector((Vector3) result(motion, cloned), 0, 0, 0);
                    clone.setPosition(0, 64, 0);
                    start.accept(clone);
                    clone.setPosition(1, 64, 0);
                    start.accept(clone);
                    clone.setPosition(1.5, 64, 0);
                    assertVector((Vector3) result(motion, cloned), 5, 0, 0);
                    assertVector((Vector3) result(motion, aimed), 5, 0, 0);
                    clone.clonePlayer(target, false);
                    assertVector((Vector3) result(motion, cloned), 0, 0, 0);
                    clone.setPosition(4.5, 64, 0);
                    clone.clonePlayer(target, true);
                    assertVector((Vector3) result(motion, cloned), 0, 0, 0);
                    assertEquals(
                        "psi.spellerror.nulltarget",
                        assertThrows(SpellRuntimeException.class, () -> result(motion, absent)).getMessage());
                } finally {
                    item.motionX = itemVelocity.x;
                    item.motionY = itemVelocity.y;
                    item.motionZ = itemVelocity.z;
                    player.worldObj.provider.dimensionId = originalDimension;
                }

                Vector3 closestPlayerPosition = Vector3.fromEntity(player);
                Vector3 closestItemPosition = Vector3.fromEntity(item);
                try {
                    SpellDocument closestGraph = new SpellDocument("closest to point", new UUID(0, 97));
                    closestGraph.put(0, 1, piece("trick_debug", "target", 4));
                    closestGraph.put(1, 1, piece("operator_closest_to_point", "position", 2, "target", 4));
                    closestGraph.put(1, 2, piece("operator_vector_construct"));
                    closestGraph.put(2, 1, piece("operator_list_add", "target", 4, "list", 2));
                    closestGraph.put(3, 1, piece("selector_focal_point"));
                    closestGraph.put(2, 2, piece("operator_list_add", "target", 4));
                    closestGraph.put(3, 2, piece("selector_caster"));
                    CompiledSpell closestSpell = compile(closestGraph);
                    player.setPosition(0, 1, 0);
                    item.setPosition(0, 2, 0);
                    assertSame(player, result(closestSpell, dropped));
                    item.setPosition(0, .5, 0);
                    assertSame(item, result(closestSpell, dropped));
                    item.setPosition(0, -1, 0);
                    EntityListWrapper closestList = EntityListWrapper.make(Arrays.asList(item, null, player, item));
                    assertSame(closestList.get(0), result(closestSpell, dropped));
                    Object[] closestOrder = { closestList.get(0), closestList.get(1), closestList.get(2) };
                    Vector3 closestPosition = new Vector3();
                    Object[] closestInputs = { closestList, closestPosition };
                    SpellCastContext[] closestCast = { dropped };
                    java.util.List<String> closestReads = new java.util.ArrayList<>();
                    IllegalStateException closestWorldFailure = new IllegalStateException("world access");
                    PieceBehavior closest = BasicSpellPieces.registry()
                        .resolve("psi:operator_closest_to_point");
                    PieceBehavior.Execution closestExecution = new PieceBehavior.Execution() {

                        public SpellCastContext castContext() {
                            closestReads.add("world");
                            if (closestCast[0] == null) throw closestWorldFailure;
                            return closestCast[0];
                        }

                        public Object parameter(String name) {
                            closestReads.add(name);
                            return closestInputs[name.equals("psi.spellparam.target") ? 0 : 1];
                        }

                        public void debug(String message) {}

                        public void stop() {}
                    };
                    closestPosition.y = 1;
                    assertSame(player, closest.execute(null, closestExecution));
                    assertEquals(
                        Arrays.asList("psi.spellparam.target", "psi.spellparam.position", "world", "world", "world"),
                        closestReads);
                    assertVector(closestPosition, 0, 1, 0);
                    closestPosition.y = -1;
                    assertSame(item, closest.execute(null, closestExecution));
                    assertVector(closestPosition, 0, -1, 0);
                    closestPosition.y = 0;
                    for (int i = 0; i < closestOrder.length; i++) assertSame(closestOrder[i], closestList.get(i));
                    assertVector(Vector3.fromEntity(player), 0, 1, 0);
                    assertVector(Vector3.fromEntity(item), 0, -1, 0);
                    EntityListWrapper single = EntityListWrapper.make(Collections.singletonList(item));
                    for (double x : new double[] { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
                        Double.MAX_VALUE }) {
                        item.posX = x;
                        item.posY = 0;
                        closestInputs[0] = closestList;
                        assertSame(player, closest.execute(null, closestExecution));
                        player.posX = x;
                        item.posX = 0;
                        assertSame(item, closest.execute(null, closestExecution));
                        player.posX = 0;
                        item.posX = x;
                        closestInputs[0] = single;
                        assertEquals(
                            "psi.spellerror.nulltarget",
                            assertThrows(SpellRuntimeException.class, () -> closest.execute(null, closestExecution))
                                .getMessage());
                    }
                    item.posX = 0;
                    for (double x : new double[] { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY }) {
                        closestPosition.x = x;
                        assertEquals(
                            "psi.spellerror.nulltarget",
                            assertThrows(SpellRuntimeException.class, () -> closest.execute(null, closestExecution))
                                .getMessage());
                        assertEquals(x, closestPosition.x);
                    }
                    closestPosition.x = 0;
                    item.posX = 0x1.fffffffffffffp511;
                    item.posY = 0x1.6a09e667f3bcdp485;
                    assertEquals(Double.MAX_VALUE, item.posX * item.posX + item.posY * item.posY);
                    assertEquals(
                        "psi.spellerror.nulltarget",
                        assertThrows(SpellRuntimeException.class, () -> closest.execute(null, closestExecution))
                            .getMessage());
                    item.posY = 0;
                    assertSame(item, closest.execute(null, closestExecution));
                    closestInputs[1] = null;
                    assertThrows(NullPointerException.class, () -> closest.execute(null, closestExecution));
                    closestCast[0] = null;
                    assertSame(
                        closestWorldFailure,
                        assertThrows(IllegalStateException.class, () -> closest.execute(null, closestExecution)));
                    closestInputs[1] = closestPosition;
                    closestCast[0] = new SpellCastContext(player, null, 0);
                    assertThrows(NullPointerException.class, () -> closest.execute(null, closestExecution));
                    closestInputs[0] = EntityListWrapper.EMPTY;
                    closestInputs[1] = null;
                    closestReads.clear();
                    assertEquals(
                        "psi.spellerror.nulltarget",
                        assertThrows(SpellRuntimeException.class, () -> closest.execute(null, closestExecution))
                            .getMessage());
                    assertEquals(Arrays.asList("psi.spellparam.target", "psi.spellparam.position"), closestReads);
                    closestGraph.put(1, 1, piece("operator_closest_to_line", "ray_start", 1, "ray_end", 2, "list", 4));
                    for (int i = 0; i < 2; i++) {
                        NBTTagCompound number = piece("constant_number").data();
                        number.setString("constantValue", i == 0 ? "1" : "5");
                        closestGraph.put(0, i * 2, new PieceDocument(number));
                        closestGraph.put(1, i * 2, piece("operator_vector_construct", "x", 3));
                    }
                    player.setPosition(2, 1, 0);
                    item.setPosition(9, 0, 0);
                    assertSame(player, result(compile(closestGraph), dropped));

                    PieceBehavior line = BasicSpellPieces.registry()
                        .resolve("psi:operator_closest_to_line");
                    Object[] lineInputs = { null, null, closestList };
                    int[] worldReads = { 0 };
                    SpellCastContext[] lineCast = { dropped };
                    PieceBehavior.Execution lineExecution = new PieceBehavior.Execution() {

                        public SpellCastContext castContext() {
                            worldReads[0]++;
                            return lineCast[0];
                        }

                        public Object parameter(String name) {
                            return lineInputs[name.endsWith("ray_start") ? 0 : name.endsWith("ray_end") ? 1 : 2];
                        }

                        public void debug(String message) {}

                        public void stop() {}
                    };
                    double[][] segments = { { 1, 1, 1, 5, 1, 1, 3, 2, 1, 2, 4, 1 },
                        { 1, 1, 1, 5, 1, 1, -1, 1, 1, 2, 2, 1 }, { 1, 1, 1, 5, 1, 1, 7, 1, 1, 4, 2, 1 },
                        { 5, 1, 1, 1, 1, 1, 3, 2, 1, 2, 4, 1 }, { 1, 1, 1, 1, 1, 1, 2, 1, 1, 3, 1, 1 },
                        { 1, 1, 1, 5, 1, 1, 3, 2, 1, 3, 0, 1 }, { 1, 1, 1, 4, 5, 1, 2.5, 3, 2, 2.5, 3, 3 },
                        { 0, 1, 0, 5e-5, 1, 0, 5e-5, 1, 0, 0, 1.00001, 0 },
                        { 0, 1, 0, 1e-4, 1, 0, 1e-4, 1, 0, 0, 1.00001, 0 },
                        { 1, 1, 1, 2, 1, 1, 1.000005, 1, 1, 1, 1.000001, 1 } };
                    Entity[] winners = { player, item, item, player, player, closestList.get(0), player, item, player,
                        player };
                    for (int i = 0; i < segments.length; i++) {
                        double[] row = segments[i];
                        Vector3 start = new Vector3(row[0], row[1], row[2]);
                        Vector3 end = new Vector3(row[3], row[4], row[5]);
                        lineInputs[0] = start;
                        lineInputs[1] = end;
                        player.setPosition(row[6], row[7], row[8]);
                        item.setPosition(row[9], row[10], row[11]);
                        worldReads[0] = 0;
                        assertSame(winners[i], line.execute(null, lineExecution), "segment row " + i);
                        assertEquals(i == 4 ? 3 : 2, worldReads[0]);
                        assertVector(start, row[0], row[1], row[2]);
                        assertVector(end, row[3], row[4], row[5]);
                        assertVector(Vector3.fromEntity(player), row[6], row[7], row[8]);
                        assertVector(Vector3.fromEntity(item), row[9], row[10], row[11]);
                    }
                    for (int i = 0; i < closestOrder.length; i++) assertSame(closestOrder[i], closestList.get(i));
                    for (double invalid : new double[] { Double.NaN, Double.POSITIVE_INFINITY,
                        Double.NEGATIVE_INFINITY }) {
                        player.posX = invalid;
                        item.posX = 1;
                        assertSame(item, line.execute(null, lineExecution));
                        player.posX = 1;
                        item.posX = invalid;
                        assertSame(player, line.execute(null, lineExecution));
                        ((Vector3) lineInputs[0]).x = invalid;
                        assertEquals(
                            "psi.spellerror.nulltarget",
                            assertThrows(SpellRuntimeException.class, () -> line.execute(null, lineExecution))
                                .getMessage());
                        ((Vector3) lineInputs[0]).x = 1;
                    }
                    lineCast[0] = new SpellCastContext(player, null, 0);
                    assertThrows(NullPointerException.class, () -> line.execute(null, lineExecution));
                    lineInputs[2] = EntityListWrapper.EMPTY;
                    worldReads[0] = 0;
                    assertNull(line.execute(null, lineExecution));
                    assertEquals(0, worldReads[0]);
                } finally {
                    player.setPosition(closestPlayerPosition.x, closestPlayerPosition.y, closestPlayerPosition.z);
                    item.setPosition(closestItemPosition.x, closestItemPosition.y, closestItemPosition.z);
                }

                Vector3 nearbyOriginal = Vector3.fromEntity(player);
                boolean nearbyAdded = player.addedToChunk;
                int[] nearbyIndex = { player.chunkCoordX, player.chunkCoordY, player.chunkCoordZ };
                assertFalse(nearbyAdded);
                Entity[] nearbyPool = { player, new EntityItem(player.worldObj, 8, 64, 8, new ItemStack(Items.stick)),
                    new EntityItem(player.worldObj, 8, 62, 8, new ItemStack(Items.stick)),
                    PlayerFixture.player(player.worldObj, "nearby-target"),
                    new EntityFallingBlock(player.worldObj), new EntityPig(player.worldObj),
                    new EntitySquid(player.worldObj), new EntitySlime(player.worldObj), new EntityBat(player.worldObj),
                    new EntityItem(player.worldObj, 12, 68, 8, new ItemStack(Items.stick)),
                    new EntityItem(player.worldObj, -8, 80, 24, new ItemStack(Items.stick)),
                    new EntityItem(player.worldObj, 40, 64, 8, new ItemStack(Items.stick)),
                    new EntityItem(player.worldObj, 40.01, 64, 8, new ItemStack(Items.stick)) };
                Chunk[] nearbyChunks = new Chunk[nearbyPool.length];
                try {
                    player.setPosition(8, 64, 8);
                    for (int i = 1; i < nearbyPool.length; i++) nearbyPool[i].setEntityId(2000 - i);
                    for (int i = 3; i <= 8; i++) nearbyPool[i].setPosition(9, 64, 8);
                    nearbyPool[2].isDead = true;
                    Vector3[] nearbyBefore = new Vector3[nearbyPool.length];
                    for (int i = nearbyPool.length - 1; i >= 0; i--) {
                        Entity entity = nearbyPool[i];
                        nearbyBefore[i] = Vector3.fromEntity(entity);
                        nearbyChunks[i] = player.worldObj.getChunkFromChunkCoords(
                            (int) Math.floor(entity.posX / 16),
                            (int) Math.floor(entity.posZ / 16));
                        nearbyChunks[i].addEntity(entity);
                    }
                    SpellCastContext[] nearbyCast = { new SpellCastContext(player, nearbyPool[1], 0) };
                    Object[] nearbyInputs = { null, 3D };
                    RuntimeException[] nearbyFailures = new RuntimeException[2];
                    boolean[] nearbyMove = { false };
                    java.util.List<String> nearbyReads = new java.util.ArrayList<>();
                    PieceBehavior.Execution nearbyExecution = new PieceBehavior.Execution() {

                        public SpellCastContext castContext() {
                            return nearbyCast[0];
                        }

                        public Object parameter(String name) {
                            nearbyReads.add(name);
                            int index = name.equals("psi.spellparam.position") ? 0 : 1;
                            if (index == 0 && nearbyMove[0]) nearbyPool[1].setPosition(7, 64, 8);
                            if (nearbyFailures[index] != null) throw nearbyFailures[index];
                            return nearbyInputs[index];
                        }

                        public void debug(String message) {}

                        public void stop() {}
                    };
                    String[] nearbySuffixes = { "items", "living", "players", "falling_blocks", "animals", "enemies" };
                    Entity[][] nearbyExpected = { { nearbyPool[2] },
                        { nearbyPool[8], nearbyPool[7], nearbyPool[6], nearbyPool[5], nearbyPool[3] },
                        { nearbyPool[3] }, { nearbyPool[4] }, { nearbyPool[6], nearbyPool[5] }, { nearbyPool[7] } };
                    for (int i = 0; i < nearbySuffixes.length; i++) {
                        EntityListWrapper selected = (EntityListWrapper) BasicSpellPieces.registry()
                            .resolve("psi:selector_nearby_" + nearbySuffixes[i])
                            .execute(null, nearbyExecution);
                        assertEquals(nearbyExpected[i].length, selected.size(), nearbySuffixes[i]);
                        for (int j = 0; j < selected.size(); j++) assertSame(nearbyExpected[i][j], selected.get(j));
                    }
                    PieceBehavior nearbyVehicles = BasicSpellPieces.registry()
                        .resolve("psi:selector_nearby_vehicles");
                    assertNotNull(nearbyVehicles);
                    EntityHorse rideHorse = new EntityHorse(player.worldObj);
                    EntityPig ridePig = (EntityPig) nearbyPool[5];
                    boolean oldPigSaddle = ridePig.getSaddled();
                    Entity[] rideEntities = new Entity[9];
                    rideEntities[0] = new EntityMinecartEmpty(player.worldObj, 9, 64, 8);
                    rideEntities[1] = new EntityBoat(player.worldObj, 9, 64, 8);
                    rideEntities[2] = rideHorse;
                    for (int type = 1; type <= 6; type++)
                        rideEntities[type + 2] = EntityMinecart.createMinecart(player.worldObj, 9, 64, 8, type);
                    Chunk[] rideChunks = new Chunk[rideEntities.length];
                    try {
                        for (int i = 0; i < rideEntities.length; i++) {
                            rideEntities[i].setEntityId(3000 + i);
                            rideEntities[i].setPosition(9, 64, 8);
                            rideChunks[i] = player.worldObj.getChunkFromChunkCoords(0, 0);
                            rideChunks[i].addEntity(rideEntities[i]);
                        }
                        boolean[][] saddles = { { false, false }, { true, false }, { true, true }, { false, true },
                            { false, false } };
                        Entity[][] rideExpected = { { rideEntities[0], rideEntities[1] },
                            { rideEntities[0], rideEntities[1], rideHorse },
                            { ridePig, rideEntities[0], rideEntities[1], rideHorse },
                            { ridePig, rideEntities[0], rideEntities[1] }, { rideEntities[0], rideEntities[1] } };
                        for (int i = 0; i < saddles.length; i++) {
                            rideHorse.setHorseSaddled(saddles[i][0]);
                            ridePig.setSaddled(saddles[i][1]);
                            EntityListWrapper selected = (EntityListWrapper) nearbyVehicles
                                .execute(null, nearbyExecution);
                            assertEquals(rideExpected[i].length, selected.size());
                            for (int j = 0; j < selected.size(); j++) assertSame(rideExpected[i][j], selected.get(j));
                        }
                    } finally {
                        ridePig.setSaddled(oldPigSaddle);
                        for (int i = 0; i < rideEntities.length; i++)
                            if (rideChunks[i] != null) rideChunks[i].removeEntity(rideEntities[i]);
                    }
                    SpellDocument nearbyGraph = new SpellDocument("nearby raw focal", new UUID(0, 98));
                    nearbyGraph.put(0, 1, piece("trick_debug", "target", 4));
                    nearbyGraph.put(1, 1, piece("operator_list_size", "list", 4));
                    nearbyGraph.put(2, 1, piece("selector_nearby_items", "radius", 2));
                    for (String value : new String[] { "2", "NaN", "1e309" }) {
                        NBTTagCompound data = piece("constant_number").data();
                        data.setString("constantValue", value);
                        nearbyGraph.put(2, 2, new PieceDocument(data));
                        assertEquals(value.equals("2") ? 2 : 5, ((Number) result(compile(nearbyGraph), mp)).intValue());
                    }
                    PieceBehavior nearbyItems = BasicSpellPieces.registry()
                        .resolve("psi:selector_nearby_items");
                    Object[][] nearbyCases = {
                        { null, null, new Entity[] { nearbyPool[11], nearbyPool[10], nearbyPool[9], nearbyPool[2] } },
                        { new Vector3(8, 64, 8), 6D, new Entity[] { nearbyPool[2] } },
                        { new Vector3(12, 68, 8), 1D, new Entity[] { nearbyPool[9] } },
                        { new Vector3(8, 70, 8), .5D, new Entity[0] },
                        { new Vector3(40, 64, 8), 64D, new Entity[] { nearbyPool[11], nearbyPool[9], nearbyPool[2] } },
                        { new Vector3(40, 64, 8), 80D,
                            new Entity[] { nearbyPool[11], nearbyPool[10], nearbyPool[9], nearbyPool[2] } } };
                    for (Object[] test : nearbyCases) {
                        nearbyInputs[0] = test[0];
                        nearbyInputs[1] = test[1];
                        Vector3 input = (Vector3) test[0];
                        Vector3 before = input == null ? null : input.copy();
                        Entity[] expected = (Entity[]) test[2];
                        EntityListWrapper selected = (EntityListWrapper) nearbyItems.execute(null, nearbyExecution);
                        assertEquals(expected.length, selected.size());
                        for (int j = 0; j < expected.length; j++) assertSame(expected[j], selected.get(j));
                        if (input != null) assertVector(input, before.x, before.y, before.z);
                    }
                    for (int i = 0; i < nearbyPool.length; i++) assertVector(
                        Vector3.fromEntity(nearbyPool[i]),
                        nearbyBefore[i].x,
                        nearbyBefore[i].y,
                        nearbyBefore[i].z);
                    assertTrue(nearbyPool[2].isDead);
                    nearbyInputs[0] = null;
                    nearbyInputs[1] = 2D;
                    nearbyMove[0] = true;
                    EntityListWrapper nearbyEager = (EntityListWrapper) nearbyItems.execute(null, nearbyExecution);
                    assertEquals(1, nearbyEager.size());
                    assertSame(nearbyPool[2], nearbyEager.get(0));
                    nearbyPool[1].setPosition(8, 64, 8);
                    nearbyInputs[1] = 64D;
                    assertEquals(3, ((EntityListWrapper) nearbyItems.execute(null, nearbyExecution)).size());
                    nearbyPool[1].setPosition(8, 64, 8);
                    nearbyMove[0] = false;
                    nearbyInputs[1] = null;
                    for (int i = 0; i < nearbyFailures.length; i++) {
                        nearbyFailures[i] = new SpellRuntimeException("optional");
                        nearbyReads.clear();
                        assertEquals(4, ((EntityListWrapper) nearbyItems.execute(null, nearbyExecution)).size());
                        assertEquals(Arrays.asList("psi.spellparam.position", "psi.spellparam.radius"), nearbyReads);
                        nearbyFailures[i] = new IllegalStateException("unchecked optional");
                        assertSame(
                            nearbyFailures[i],
                            assertThrows(
                                IllegalStateException.class,
                                () -> nearbyItems.execute(null, nearbyExecution)));
                        nearbyFailures[i] = null;
                    }
                    nearbyInputs[0] = new Vector3(8, 64, 8);
                    nearbyCast[0] = new SpellCastContext(player, null, 0);
                    nearbyReads.clear();
                    assertThrows(NullPointerException.class, () -> nearbyItems.execute(null, nearbyExecution));
                    assertTrue(nearbyReads.isEmpty());
                    nearbyCast[0] = new SpellCastContext(null, nearbyPool[1], 0);
                    for (double x : new double[] { 40.01, Double.NaN }) {
                        nearbyInputs[0] = new Vector3(x, 64, 8);
                        assertEquals(
                            "psi.spellerror.outsideradius",
                            assertThrows(SpellRuntimeException.class, () -> nearbyItems.execute(null, nearbyExecution))
                                .getMessage());
                    }
                } finally {
                    for (int i = 0; i < nearbyPool.length; i++)
                        if (nearbyChunks[i] != null) nearbyChunks[i].removeEntity(nearbyPool[i]);
                    player.setPosition(nearbyOriginal.x, nearbyOriginal.y, nearbyOriginal.z);
                    player.addedToChunk = nearbyAdded;
                    player.chunkCoordX = nearbyIndex[0];
                    player.chunkCoordY = nearbyIndex[1];
                    player.chunkCoordZ = nearbyIndex[2];
                }

                SpellDocument finite = new SpellDocument("finite consumer", new UUID(0, 96));
                finite.put(0, 1, piece("trick_debug", "target", 4));
                finite.put(1, 1, piece("operator_absolute", "target", 4));
                finite.put(2, 1, piece("operator_entity_health", "target", 4));
                finite.put(3, 1, piece("selector_focal_point"));
                CompiledSpell consumer = compile(finite);
                player.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                    .setBaseValue(0D);
                player.setHealth(0F);
                assertEquals(
                    "psi.spellerror.nan",
                    assertThrows(SpellRuntimeException.class, () -> consumer.execute(mp, ignored -> {})).getMessage());
            } finally {
                try {
                    player.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                        .setBaseValue(maxBase);
                    player.setHealth(initialHealth);
                } finally {
                    try {
                        net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
                    } finally {
                        EnergyServerFixture.cleanup();
                    }
                }
            }
        }

        private static Object result(CompiledSpell compiled, SpellCastContext cast) {
            return compiled.execute(cast, ignored -> {})
                .result(1, 1);
        }

        private static void assertVector(Vector3 vector, double x, double y, double z) {
            assertEquals(x, vector.x);
            assertEquals(y, vector.y);
            assertEquals(z, vector.z);
        }

        private static PieceDocument piece(String suffix, Object... parameters) {
            NBTTagCompound data = new NBTTagCompound();
            data.setString("key", "psi:" + suffix);
            NBTTagCompound params = new NBTTagCompound();
            for (int i = 0; i < parameters.length; i += 2)
                params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
            data.setTag("params", params);
            return new PieceDocument(data);
        }

        private static SpellDocument graph(String reader) {
            SpellDocument doc = new SpellDocument("entity readers", new UUID(0, 95));
            doc.put(0, 1, piece("trick_debug", "target", 4));
            doc.put(1, 1, piece(reader, "target", 4));
            doc.put(2, 1, piece("selector_focal_point"));
            return doc;
        }

        private static CompiledSpell compile(SpellDocument doc) {
            return new SpellCompiler(BasicSpellPieces.registry())
                .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(doc)));
        }
    }
}
