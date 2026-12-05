package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import net.minecraft.network.play.server.S27PacketExplosion;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.StringTranslate;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.api.spell.SpellCastEvent;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.client.ClientAuxiliaryInbox;
import vazkii.psi.common.core.handler.PsiConfig;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.spell.PieceDocument;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.network.message.MessageSpellError;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellContext;
import vazkii.psi.common.spell.SpellRuntimeException;
import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.common.spell.base.BlinkSpellPieces;
import vazkii.psi.common.spell.base.HarvestBlockSpellPieces;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.FeedbackPackets;
import vazkii.psi.fixture.runtime.PlayerFixture;

/** Real MP, transport, default compiler, stack magazine and transformed Forge events. */
public final class LegacyCADCastingScenarios {

    public static void run(String scenario, File directory) throws Exception {
        new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
        EntityPlayerMP player = EnergyServerFixture.player(directory);
        PsiPlayerProperties data = PsiPlayerProperties.attach(player);
        data.state()
            .availablePsi(1000);
        ItemStack cad = ItemCAD
            .makeCAD(component("cad_assembly_iron"), component("cad_core_basic"), component("cad_socket_basic"));
        ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET);
        ItemSpellDrive.setSpell(bullet, debug("psi:selector_caster_energy"));
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        ISocketable.socketable(cad)
            .setSelectedSlot(1);
        ItemStack decoy = new ItemStack(ModSpellItems.SPELL_BULLET);
        ItemSpellDrive.setSpell(decoy, constantDebug("9"));
        ISocketable.socketable(cad)
            .setBulletInSocket(0, decoy);
        player.inventory.setInventorySlotContents(0, cad);
        EmbeddedChannel channel = LegacyEnergyNetworkScenarios.transport(player);
        Events events = new Events(player, data, cad);
        MinecraftForge.EVENT_BUS.register(events);
        try {
            if (scenario.endsWith("success")) success(player, data, cad, channel, events, directory);
            else if (scenario.endsWith("denied")) denied(player, data, cad, channel, events);
            else if (scenario.endsWith("errors")) errors(player, data, cad, channel, events);
            else throw new IllegalArgumentException(scenario);
            System.out.println(
                "CAD_CASTING_EVIDENCE " + scenario
                    + " native MP/chat/FML/Forge/IEEP; client: controlled logical side only");
        } finally {
            player.worldObj.isRemote = false;
            MinecraftForge.EVENT_BUS.unregister(events);
            channel.finish();
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            EnergyServerFixture.cleanup();
        }
    }

    // Missing payment, wrong selected spell, skipped dispatch, duplicate events or owner synchronization fail here.
    private static void success(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad, EmbeddedChannel channel,
        Events events, File directory) {
        NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
            .copy();
        assertSame(
            cad,
            cad.getItem()
                .onItemRightClick(cad, player.worldObj, player));
        assertEquals(1, events.pre, "right click must post the real pre-cast event once");
        assertEquals(
            875,
            data.state()
                .availablePsi());
        assertEquals(
            40,
            data.state()
                .regenCooldown());
        assertEquals(1, events.post);
        assertEquals(875, events.postEnergy, "post event observes payment and execution");
        assertEquals(40, events.postCooldown);
        deduction(channel, 1000, 875, 40);
        chat(channel, "875.0");
        assertNull(channel.readOutbound());
        assertEquals(before, cad.getTagCompound(), "cast keeps magazine, selection and bullet count");
        assertEquals(
            1,
            ISocketable.socketable(cad)
                .getSelectedBullet().stackSize);
        assertEquals(
            875,
            player.getEntityData()
                .getCompoundTag("PlayerPersisted")
                .getCompoundTag("PsiData")
                .getInteger("availablePsi"));

        // A listener replaces both context and spell; setSpell must compile into the replacement context.
        data.state()
            .availablePsi(1000);
        events.replacement = constantDebug("7");
        events.context = new SpellContext().setPlayer(player)
            .setSpell(constantDebug("9"));
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        deduction(channel, 1000, 875, 40);
        chat(channel, "7.0");
        assertSame(events.context, events.postContext);
        assertSame(events.replacement, events.postSpell);
        assertEquals(2, events.pre);
        assertEquals(2, events.post);
        assertNull(channel.readOutbound());

        // Source cost subtracts reservoir before clamping; zero never invokes deduction or changes cooldown.
        events.replacement = null;
        events.context = null;
        events.cost = null;
        data.state()
            .availablePsi(1000);
        assertTrue(
            ItemCAD.cast(
                player.worldObj,
                player,
                data,
                selected(cad),
                cad,
                3,
                0,
                0,
                ctx -> ctx.cspell.metadata()
                    .setStat(EnumSpellStat.COST, 140),
                125)
                .isPresent());
        deduction(channel, 1000, 925, 40);
        chat(channel, "925.0");
        data.state()
            .regenCooldown(11);
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 3, 0, 0, null, 125)
                .isPresent());
        chat(channel, "925.0");
        assertEquals(
            11,
            data.state()
                .regenCooldown());
        assertNull(channel.readOutbound());

        // Every potion goes through the existing paid CAD and real MP effect packet path.
        String[] tricks = { "speed", "haste", "strength", "jump_boost", "water_breathing", "fire_resistance",
            "invisibility", "regeneration", "resistance", "night_vision", "wither", "slowness", "weakness" };
        Potion[] effects = { Potion.moveSpeed, Potion.digSpeed, Potion.damageBoost, Potion.jump, Potion.waterBreathing,
            Potion.fireResistance, Potion.invisibility, Potion.regeneration, Potion.resistance, Potion.nightVision,
            Potion.wither, Potion.moveSlowdown, Potion.weakness };
        events.cost = null;
        for (int index = 0; index < tricks.length; index++) {
            String trick = tricks[index];
            boolean powered = index != 4 && index != 5 && index != 6 && index != 9;
            SpellDocument spell = new SpellDocument("potion " + trick, new UUID(0, 18));
            spell.put(4, 4, piece("psi:trick_" + trick, "target", 4, "power", 1, "time", 2));
            spell.put(5, 4, piece("psi:selector_caster"));
            NBTTagCompound one = piece("psi:constant_number").data();
            one.setString("constantValue", "1");
            if (powered) spell.put(4, 3, new PieceDocument(one));
            spell.put(4, 5, new PieceDocument(one));
            ItemStack potionBullet = selected(cad);
            ItemSpellDrive.setSpell(potionBullet, spell);
            ISocketable.socketable(cad)
                .setBulletInSocket(1, potionBullet);
            data.state()
                .availablePsi(1000);
            assertTrue(
                ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                    .isPresent(),
                trick);
            int paid = index == 10 ? 200 : 92; // Iron assembly efficiency is 70%.
            assertEquals(
                index == 10 ? 40 : 25,
                events.postContext.cspell.metadata()
                    .potency());
            assertEquals(
                index == 10 ? 140 : 65,
                events.postContext.cspell.metadata()
                    .cost());
            assertEquals(
                1,
                events.postContext.cspell.metadata()
                    .projection());
            assertEquals(1000 - paid, events.postEnergy);
            deduction(channel, 1000, 1000 - paid, 40);
            S1DPacketEntityEffect packet = assertInstanceOf(S1DPacketEntityEffect.class, channel.readOutbound());
            assertEquals(player.getEntityId(), packet.func_149426_d());
            assertEquals(effects[index].id, packet.func_149427_e());
            assertEquals(0, packet.func_149428_f());
            assertEquals(20, packet.func_149425_g());
            PotionEffect effect = player.getActivePotionEffect(effects[index]);
            assertNotNull(effect, trick);
            assertEquals(20, effect.getDuration());
            assertEquals(0, effect.getAmplifier());
            assertNull(channel.readOutbound());
            player.removePotionEffect(effects[index].id);
            assertInstanceOf(S1EPacketRemoveEntityEffect.class, channel.readOutbound());
            assertNull(channel.readOutbound());
        }
        smelting(player, data, cad, channel, events);
        blockTools(player, data, cad, channel, events);
        blockEffects(player, data, cad, channel, events);
        blockSequences(player, data, cad, channel, events);
        placement(player, data, cad, channel, events);
        inventorySlots(player, data, cad, channel, events);
        conjuration(player, data, cad, channel, events);
        harvesting(player, data, cad, channel, events, directory);
        entityTricks(player, data, cad, channel, events);
        blink(player, data, cad, channel, events);
        clientMotion(player, data, cad, channel, events);
    }

    private static void conjuration(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events) {
        net.minecraft.world.WorldServer world = (net.minecraft.world.WorldServer) player.worldObj;
        vazkii.psi.common.block.BlockConjured block = vazkii.psi.common.block.base.ModConjuredBlock.BLOCK;
        NBTTagCompound saved = (NBTTagCompound) cad.getTagCompound()
            .copy();
        long originalTime = world.getTotalWorldTime();
        vazkii.psi.api.cad.ICAD api = (vazkii.psi.api.cad.ICAD) cad.getItem();
        PieceBehavior single = BasicSpellPieces.registry()
            .resolve("psi:trick_conjure_block");
        PieceBehavior sequence = BasicSpellPieces.registry()
            .resolve("psi:trick_conjure_block_sequence");
        class Inputs implements PieceBehavior.Execution {

            Vector3 position = new Vector3(-.25, 64, 3), target = new Vector3(1, 0, 0);
            Number time, max = 3;
            String reads = "";

            public Object parameter(String name) {
                String key = name.substring("psi.spellparam.".length());
                reads += key + ",";
                return key.equals("position") ? position
                    : key.equals("target") ? target : key.equals("max") ? max : time;
            }

            public SpellCastContext castContext() {
                return new SpellCastContext(player);
            }

            public void debug(String message) {
                fail(message);
            }

            public void stop() {
                fail("conjure must not stop execution");
            }
        }
        Inputs input = new Inputs();
        try {
            player.setPosition(0, 64, 3);
            for (int x : new int[] { -1, 0, 1, 31, 32, 33 }) world.setBlockToAir(x, 64, 3);
            events.place = event -> fail("Source conjure does not post placement events");
            assertNull(net.minecraft.item.Item.getItemFromBlock(block));
            api.setCADComponent(cad, component("cad_colorizer_red"));
            SpellDocument timed = toolSpell("trick_conjure_block", "-0.25", "64", "3");
            timed.put(4, 4, piece("psi:trick_conjure_block", "position", 4, "time", 1));
            timed.put(4, 3, number("3.75"));
            castBlockSpell(player, data, cad, channel, events, timed, null, 28);
            assertSame(block, world.getBlock(-1, 64, 3));
            assertEquals(1, world.getBlockMetadata(-1, 64, 3));
            vazkii.psi.common.block.tile.TileConjured tile = assertInstanceOf(
                vazkii.psi.common.block.tile.TileConjured.class,
                world.getTileEntity(-1, 64, 3));
            assertFalse(tile.canUpdate());
            assertEquals(0xFFFF0000, vazkii.psi.api.cad.CADComponentLookup.color(tile.colorizer));
            assertEquals(0, block.getLightValue(world, -1, 64, 3));
            net.minecraft.util.AxisAlignedBB box = block.getCollisionBoundingBoxFromPool(world, -1, 64, 3);
            assertEquals(-1D, box.minX);
            assertEquals(0D, box.maxX);
            assertEquals(65D, box.maxY);
            assertTrue(block.isSideSolid(world, -1, 64, 3, net.minecraftforge.common.util.ForgeDirection.UP));
            assertFalse(block.isNormalCube(world, -1, 64, 3));
            assertFalse(block.isOpaqueCube());
            assertEquals(0, block.quantityDropped(world.rand));
            api.setCADComponent(cad, component("cad_colorizer_blue"));
            world.getWorldInfo()
                .incrementTotalWorldTime(originalTime + 1);
            SpellDocument repeat = toolSpell("trick_conjure_light", "-0.25", "64", "3");
            repeat.put(4, 4, piece("psi:trick_conjure_light", "position", 4, "time", 1));
            repeat.put(4, 3, number("40"));
            castBlockSpell(player, data, cad, channel, events, repeat, null, 142);
            assertSame(tile, world.getTileEntity(-1, 64, 3));
            assertEquals(1, world.getBlockMetadata(-1, 64, 3));
            assertEquals(0xFFFF0000, vazkii.psi.api.cad.CADComponentLookup.color(tile.colorizer));
            world.getWorldInfo()
                .incrementTotalWorldTime(originalTime + 2);
            world.tickUpdates(false);
            assertSame(block, world.getBlock(-1, 64, 3));
            world.getWorldInfo()
                .incrementTotalWorldTime(originalTime + 3);
            world.tickUpdates(false);
            assertSame(Blocks.air, world.getBlock(-1, 64, 3));
            assertNull(world.getTileEntity(-1, 64, 3));
            SpellDocument light = toolSpell("trick_conjure_light", "0", "64", "3");
            light.put(4, 4, piece("psi:trick_conjure_light", "position", 4, "time", 1));
            light.put(4, 3, number("0.75"));
            castBlockSpell(player, data, cad, channel, events, light, null, 142);
            assertEquals(2, world.getBlockMetadata(0, 64, 3));
            assertEquals(15, block.getLightValue(world, 0, 64, 3));
            assertNull(block.getCollisionBoundingBoxFromPool(world, 0, 64, 3));
            box = block.getSelectedBoundingBoxFromPool(world, 0, 64, 3);
            assertEquals(.25D, box.minX);
            assertEquals(.75D, box.maxX);
            assertFalse(block.isSideSolid(world, 0, 64, 3, net.minecraftforge.common.util.ForgeDirection.UP));
            world.getWorldInfo()
                .incrementTotalWorldTime(originalTime + 4);
            world.tickUpdates(false);
            assertSame(block, world.getBlock(0, 64, 3));
            castBlockSpell(
                player,
                data,
                cad,
                channel,
                events,
                toolSpell("trick_conjure_block", "0", "64", "3"),
                null,
                28);
            assertEquals(2, world.getBlockMetadata(0, 64, 3), "solid cannot replace the light mode");
            for (int x = -1; x <= 1; x++) world.setBlockToAir(x, 64, 3);
            world.setBlock(0, 64, 3, Blocks.stone, 0, 2);
            castBlockSpell(
                player,
                data,
                cad,
                channel,
                events,
                blockSequenceSpell("trick_conjure_block_sequence", "-0.25", "3"),
                null,
                74);
            assertSame(block, world.getBlock(-1, 64, 3));
            assertSame(Blocks.stone, world.getBlock(0, 64, 3));
            assertSame(block, world.getBlock(1, 64, 3));
            for (int x = -1; x <= 1; x++) world.setBlockToAir(x, 64, 3);
            castBlockSpell(
                player,
                data,
                cad,
                channel,
                events,
                blockSequenceSpell("trick_conjure_block_sequence", "-0.25", "1.25"),
                null,
                38);
            assertSame(block, world.getBlock(-1, 64, 3));
            assertSame(Blocks.air, world.getBlock(0, 64, 3));
            input.position = null;
            assertEquals(
                SpellRuntimeException.NULL_VECTOR,
                assertThrows(SpellRuntimeException.class, () -> single.execute(null, input)).getMessage());
            assertEquals("position,time,", input.reads);
            input.reads = "";
            assertEquals(
                SpellRuntimeException.NULL_VECTOR,
                assertThrows(SpellRuntimeException.class, () -> sequence.execute(null, input)).getMessage());
            assertEquals("position,target,max,time,", input.reads);
            input.position = new Vector3(31.25, 64, 3);
            assertEquals(
                SpellRuntimeException.OUTSIDE_RADIUS,
                assertThrows(SpellRuntimeException.class, () -> sequence.execute(null, input)).getMessage());
            assertSame(block, world.getBlock(31, 64, 3));
            assertSame(block, world.getBlock(32, 64, 3));
            assertSame(Blocks.air, world.getBlock(33, 64, 3));
            input.position = new Vector3(5000, 64, 3);
            input.max = .25;
            assertNull(sequence.execute(null, input));
            input.position = new Vector3(-.25, 64, 3);
            input.target = new Vector3();
            input.max = 1;
            world.setBlockToAir(0, 64, 3);
            assertNull(sequence.execute(null, input));
            assertSame(block, world.getBlock(0, 64, 3), "zero ray keeps Source integer truncation rather than floor");
            assertNull(channel.readOutbound());
            // Serialized snapshots must not retain ItemStack's mutable legacy tag reference.
            tile = new vazkii.psi.common.block.tile.TileConjured();
            tile.colorizer = new ItemStack(net.minecraft.init.Items.dye, 2, 14);
            tile.colorizer.setTagCompound(new NBTTagCompound());
            tile.colorizer.getTagCompound()
                .setString("note", "original");
            NBTTagCompound disk = new NBTTagCompound();
            tile.writeToNBT(disk);
            net.minecraft.network.play.server.S35PacketUpdateTileEntity packet = (net.minecraft.network.play.server.S35PacketUpdateTileEntity) tile
                .getDescriptionPacket();
            tile.colorizer.getTagCompound()
                .setString("note", "changed");
            assertEquals(
                "original",
                packet.func_148857_g()
                    .getCompoundTag("colorizer")
                    .getCompoundTag("tag")
                    .getString("note"),
                "packet snapshot is independent");
            assertEquals(
                "original",
                disk.getCompoundTag("colorizer")
                    .getCompoundTag("tag")
                    .getString("note"));
            vazkii.psi.common.block.tile.TileConjured restored = new vazkii.psi.common.block.tile.TileConjured();
            restored.readFromNBT(disk);
            assertEquals(2, restored.colorizer.stackSize);
            assertEquals(14, restored.colorizer.getItemDamage());
            restored.colorizer.getTagCompound()
                .setString("note", "restored");
            assertEquals(
                "original",
                disk.getCompoundTag("colorizer")
                    .getCompoundTag("tag")
                    .getString("note"));
            restored.onDataPacket(null, packet);
            assertEquals(
                "original",
                restored.colorizer.getTagCompound()
                    .getString("note"));
            restored.colorizer.getTagCompound()
                .setString("note", "client change");
            assertEquals(
                "original",
                packet.func_148857_g()
                    .getCompoundTag("colorizer")
                    .getCompoundTag("tag")
                    .getString("note"));
            restored.readFromNBT(new NBTTagCompound());
            assertNull(restored.colorizer);
            assertEquals(0xFF13C5FF, vazkii.psi.api.cad.CADComponentLookup.color(null));
            class ColorItem extends net.minecraft.item.Item implements vazkii.psi.api.cad.ICADColorizer {

                public int getColor(ItemStack stack) {
                    return stack.getTagCompound()
                        .getInteger("color");
                }

                public int getCADStatValue(ItemStack stack, EnumCADStat stat) {
                    return 0;
                }

                public String getContributorName(ItemStack stack) {
                    return "";
                }

                public void setContributorName(ItemStack stack, String name) {}
            }
            ItemStack custom = new ItemStack(new ColorItem());
            custom.setTagCompound(new NBTTagCompound());
            custom.getTagCompound()
                .setInteger("color", 0xFF123456);
            assertEquals(0xFF123456, vazkii.psi.api.cad.CADComponentLookup.color(custom));
            assertEquals(
                vazkii.psi.api.cad.EnumCADComponent.DYE,
                vazkii.psi.api.cad.CADComponentLookup.componentType(custom));

        } finally {
            events.place = null;
            cad.setTagCompound(saved);
            world.getWorldInfo()
                .incrementTotalWorldTime(originalTime);
            for (int x : new int[] { -1, 0, 1, 31, 32, 33 }) world.setBlockToAir(x, 64, 3);
            player.setPosition(0, 64, 0);
        }
    }

    private static void inventorySlots(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events) {
        ItemStack[] saved = player.inventory.mainInventory.clone();
        ItemStack armor = player.inventory.armorInventory[0];
        NBTTagCompound cadBefore = (NBTTagCompound) cad.getTagCompound()
            .copy();
        class Inputs implements PieceBehavior.Execution {

            Number slot, position, shift;
            SpellCastContext cast = new SpellCastContext(player);

            public SpellCastContext castContext() {
                return cast;
            }

            public Object parameter(String name) {
                return name.endsWith("slot") ? slot : name.endsWith("position") ? position : shift;
            }

            public void debug(String message) {
                fail(message);
            }

            public void stop() {
                fail("unexpected stop");
            }
        }
        Inputs input = new Inputs();
        PieceBehavior presence = BasicSpellPieces.registry()
            .resolve("psi:selector_item_presence");
        PieceBehavior count = BasicSpellPieces.registry()
            .resolve("psi:selector_item_count");
        PieceBehavior change = BasicSpellPieces.registry()
            .resolve("psi:trick_change_slot");
        PieceBehavior shift = BasicSpellPieces.registry()
            .resolve("psi:trick_switch_target_slot");
        try {
            for (int i = 1; i < player.inventory.mainInventory.length; i++) player.inventory.mainInventory[i] = null;
            player.inventory.mainInventory[1] = new ItemStack(Blocks.wool, 4, 0);
            player.inventory.mainInventory[18] = new ItemStack(Blocks.wool, 2, 0);
            ItemStack colored = new ItemStack(Blocks.wool, 5, 14);
            colored.setTagCompound(new NBTTagCompound());
            colored.getTagCompound()
                .setString("different", "NBT");
            player.inventory.mainInventory[19] = colored;
            player.inventory.mainInventory[20] = new ItemStack(Blocks.wool, 0, 5);
            player.inventory.mainInventory[21] = new ItemStack(Blocks.wool, -7, 5);
            player.inventory.mainInventory[22] = new ItemStack(Blocks.dirt, 13);
            player.inventory.mainInventory[4] = new ItemStack(Blocks.dirt, 9);
            player.inventory.armorInventory[0] = new ItemStack(Blocks.wool, 31, 0);
            assertEquals(4D, assertInstanceOf(Double.class, presence.execute(null, input)));
            assertEquals(11, assertInstanceOf(Integer.class, count.execute(null, input)));
            for (double[] row : new double[][] { { 19, 2 }, { 19.9, 2 }, { 55, 2 }, { 0, 4 }, { -1, 0 }, { 21, 0 },
                { 22, 0 } }) {
                input.slot = row[0];
                assertEquals(row[1], presence.execute(null, input));
            }
            input.slot = 19D;
            player.inventory.mainInventory[0] = null;
            assertEquals(2D, presence.execute(null, input));
            input.slot = null;
            assertEquals(
                SpellRuntimeException.NO_CAD,
                assertThrows(SpellRuntimeException.class, () -> presence.execute(null, input)).getMessage());
            assertEquals(
                SpellRuntimeException.NO_CAD,
                assertThrows(SpellRuntimeException.class, () -> count.execute(null, input)).getMessage());
            player.inventory.mainInventory[0] = cad;
            SpellContext owner = input.cast.slotContext();
            owner.shiftTargetSlot = false;
            owner.targetSlot = -1;
            assertEquals(9D, presence.execute(null, input));
            assertThrows(IndexOutOfBoundsException.class, () -> count.execute(null, input));
            input.slot = 18.9;
            change.execute(null, input);
            assertTrue(owner.customTargetSlot);
            assertFalse(owner.shiftTargetSlot);
            assertEquals(18, owner.targetSlot);
            input.shift = 1;
            shift.execute(null, input);
            assertTrue(owner.customTargetSlot);
            assertTrue(owner.shiftTargetSlot);
            assertEquals(1, owner.targetSlot);
            input.shift = null;
            input.position = 19;
            shift.execute(null, input);
            assertTrue(owner.customTargetSlot);
            assertFalse(owner.shiftTargetSlot);
            assertEquals(19, owner.getTargetSlot());
            assertEquals(11, count.execute(null, input));
            owner.targetSlot = 20;
            assertEquals(0, count.execute(null, input));
            owner.targetSlot = 1;
            player.inventory.mainInventory[1].stackSize = Integer.MAX_VALUE;
            player.inventory.mainInventory[18].stackSize = 1;
            player.inventory.mainInventory[19] = null;
            assertEquals(Integer.MIN_VALUE, count.execute(null, input));
            player.inventory.mainInventory[1].stackSize = 0;
            assertEquals(0, count.execute(null, input));
            input.slot = (double) (Integer.MIN_VALUE + 1);
            assertThrows(IndexOutOfBoundsException.class, () -> presence.execute(null, input));
            // Actual paid Change Slot -> Delay -> Place uses a main-backpack slot beyond the hotbar.
            ((vazkii.psi.api.cad.ICAD) cad.getItem()).setCADComponent(cad, component("cad_core_overclocked"));
            player.inventory.mainInventory[18] = new ItemStack(Blocks.wool, 2, 0);
            player.inventory.mainInventory[19] = colored;
            player.setPosition(0, 64, 3);
            player.worldObj.setBlockToAir(-1, 64, 3);
            SpellDocument doc = toolSpell("trick_place_block", "-0.25", "64", "3");
            doc.put(4, 1, piece("psi:trick_change_slot", "slot", 4));
            doc.put(5, 1, number("18"));
            doc.put(4, 2, piece("psi:trick_delay", "time", 4));
            doc.put(5, 2, number("1"));
            castBlockSpell(player, data, cad, channel, events, doc, null, 11);
            assertEquals(18, events.postContext.targetSlot);
            assertTrue(events.postContext.customTargetSlot);
            assertTrue(events.postContext.shiftTargetSlot);
            assertSame(Blocks.air, player.worldObj.getBlock(-1, 64, 3));
            events.postContext.targetSlot = 19;
            cpw.mods.fml.common.FMLCommonHandler.instance()
                .bus()
                .post(
                    new cpw.mods.fml.common.gameevent.TickEvent.ServerTickEvent(
                        cpw.mods.fml.common.gameevent.TickEvent.Phase.END));
            assertSame(Blocks.wool, player.worldObj.getBlock(-1, 64, 3));
            assertEquals(14, player.worldObj.getBlockMetadata(-1, 64, 3));
            assertEquals(4, colored.stackSize);
            assertEquals(2, player.inventory.mainInventory[18].stackSize);
            assertNull(channel.readOutbound());
            input.cast = new SpellCastContext(player, player, 0, () -> null, events.postContext);
            input.slot = null;
            assertEquals(4D, presence.execute(null, input));
            assertEquals(6, count.execute(null, input));
        } finally {
            System.arraycopy(saved, 0, player.inventory.mainInventory, 0, saved.length);
            player.inventory.armorInventory[0] = armor;
            cad.setTagCompound(cadBefore);
            player.worldObj.setBlockToAir(-1, 64, 3);
            player.setPosition(0, 64, 0);
        }
    }

    private static void placement(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events) {
        net.minecraft.world.World world = player.worldObj;
        ItemStack[] inventory = player.inventory.mainInventory.clone();
        float yaw = player.rotationYaw;
        boolean creative = player.capabilities.isCreativeMode;
        java.util.List<Integer> positions = new java.util.ArrayList<>();
        events.place = event -> {
            assertSame(player, event.player);
            assertSame(cad, event.itemInHand);
            assertSame(world.getBlock(event.x, event.y + 1, event.z), event.placedAgainst);
            positions.add(event.x);
        };
        try {
            player.setPosition(0, 64, 3);
            player.rotationYaw = 37;
            for (int x = -1; x <= 1; x++) world.setBlockToAir(x, 64, 3);
            net.minecraft.item.ItemBlock probe = new net.minecraft.item.ItemBlock(Blocks.dispenser) {

                public boolean onItemUse(ItemStack stack, net.minecraft.entity.player.EntityPlayer user,
                    net.minecraft.world.World usedWorld, int x, int y, int z, int side, float hx, float hy, float hz) {
                    assertSame(player, user);
                    assertSame(world, usedWorld);
                    assertSame(cad, user.getHeldItem());
                    assertEquals(3, stack.stackSize);
                    assertNotSame(player.inventory.getStackInSlot(20), stack);
                    assertEquals(2, side);
                    assertEquals(1F, hx);
                    assertEquals(-64F, hy);
                    assertEquals(-3F, hz);
                    assertEquals(180F, user.rotationYaw);
                    return super.onItemUse(stack, user, usedWorld, x, y, z, side, hx, hy, hz);
                }
            };
            player.inventory.setInventorySlotContents(1, new ItemStack(probe, 3));
            player.inventory.setInventorySlotContents(20, new ItemStack(probe, 3));
            player.inventory.setInventorySlotContents(21, new ItemStack(probe, 4));
            ItemStack tagged = new ItemStack(probe, 3);
            tagged.setTagCompound(new NBTTagCompound());
            tagged.getTagCompound()
                .setInteger("different", 1);
            player.inventory.setInventorySlotContents(22, tagged);
            castBlockSpell(
                player,
                data,
                cad,
                channel,
                events,
                toolSpell("trick_place_block", "-0.25", "64", "3"),
                null,
                11);
            assertSame(Blocks.dispenser, world.getBlock(-1, 64, 3));
            assertEquals(3, world.getBlockMetadata(-1, 64, 3));
            assertEquals(3, player.inventory.getStackInSlot(1).stackSize);
            assertEquals(2, player.inventory.getStackInSlot(20).stackSize);
            assertEquals(4, player.inventory.getStackInSlot(21).stackSize);
            assertEquals(3, tagged.stackSize);
            assertEquals(0D, player.posX);
            assertEquals(64D, player.posY);
            assertEquals(3D, player.posZ);
            assertEquals(37F, player.rotationYaw);
            assertNull(channel.readOutbound());
            for (int i = 20; i <= 22; i++) player.inventory.setInventorySlotContents(i, null);
            // A cast keeps its slot state through Delay, and fresh casts start at the default next slot.
            world.setBlockToAir(-1, 64, 3);
            player.inventory.setInventorySlotContents(2, new ItemStack(Blocks.stone, 3));
            player.inventory.setInventorySlotContents(3, new ItemStack(Blocks.dirt, 3));
            SpellDocument delayed = toolSpell("trick_place_block", "-0.25", "64", "3");
            delayed.put(4, 1, piece("psi:trick_switch_target_slot", "position", 4));
            delayed.put(5, 1, number("2"));
            delayed.put(4, 2, piece("psi:trick_delay", "time", 4));
            delayed.put(5, 2, number("1"));
            castBlockSpell(player, data, cad, channel, events, delayed, null, 11);
            assertEquals(2, events.postContext.targetSlot);
            assertFalse(events.postContext.shiftTargetSlot);
            assertSame(Blocks.air, world.getBlock(-1, 64, 3));
            events.postContext.targetSlot = 3;
            cpw.mods.fml.common.FMLCommonHandler.instance()
                .bus()
                .post(
                    new cpw.mods.fml.common.gameevent.TickEvent.ServerTickEvent(
                        cpw.mods.fml.common.gameevent.TickEvent.Phase.END));
            assertSame(Blocks.dirt, world.getBlock(-1, 64, 3));
            assertEquals(3, player.inventory.getStackInSlot(2).stackSize);
            assertEquals(2, player.inventory.getStackInSlot(3).stackSize);
            assertNull(channel.readOutbound());
            player.inventory.setInventorySlotContents(1, new ItemStack(Blocks.stone, 3));
            player.inventory.setInventorySlotContents(2, new ItemStack(Blocks.dirt, 3));
            SpellContext sequenceOwner = new SpellContext().setPlayer(player)
                .setSpell(blockSequenceSpell("trick_place_in_sequence", "-0.25", "3"));
            sequenceOwner.shiftTargetSlot = false;
            events.context = sequenceOwner;
            positions.clear();
            events.place = event -> {
                assertSame(cad, event.itemInHand);
                positions.add(event.x);
                event.setCanceled(true);
                if (event.x == -1) sequenceOwner.targetSlot = 2;
            };
            for (int x = -1; x <= 1; x++) world.setBlockToAir(x, 64, 3);
            world.setBlock(0, 63, 3, Blocks.grass, 0, 2);
            world.setBlock(0, 64, 3, Blocks.tallgrass, 1, 2);
            castBlockSpell(
                player,
                data,
                cad,
                channel,
                events,
                blockSequenceSpell("trick_place_in_sequence", "-0.25", "3"),
                null,
                28);
            assertEquals(java.util.Arrays.asList(-1, 0, 1), positions);
            assertSame(Blocks.stone, world.getBlock(-1, 64, 3));
            assertSame(Blocks.tallgrass, world.getBlock(0, 64, 3));
            assertSame(Blocks.dirt, world.getBlock(1, 64, 3));
            assertEquals(2, player.inventory.getStackInSlot(1).stackSize);
            assertEquals(2, player.inventory.getStackInSlot(2).stackSize);
            events.context = null;
            events.place = null;
            SpellContext slot = new SpellContext().setPlayer(player);
            assertEquals(1, slot.getTargetSlot());
            slot.shiftTargetSlot = false;
            for (int[] row : new int[][] { { -1, 40 }, { -2, 8 }, { -11, -1 }, { 36, 0 } }) {
                slot.targetSlot = row[0];
                assertEquals(row[1], slot.getTargetSlot());
            }
            slot.customTargetSlot = true;
            slot.targetSlot = 36;
            assertEquals(40, slot.getTargetSlot());
            slot.targetSlot = 37;
            assertEquals(1, slot.getTargetSlot());
            slot.customTargetSlot = false;
            slot.shiftTargetSlot = true;
            slot.targetSlot = 1;
            player.inventory.setInventorySlotContents(0, null);
            player.inventory.setInventorySlotContents(12, cad);
            player.inventory.currentItem = 4;
            assertEquals(5, slot.getTargetSlot());
            player.inventory.setInventorySlotContents(12, null);
            assertEquals(
                SpellRuntimeException.NO_CAD,
                assertThrows(SpellRuntimeException.class, slot::getTargetSlot).getMessage());
            player.inventory.setInventorySlotContents(0, cad);
            player.inventory.currentItem = 0;
            // Native callbacks retain axis/half/orientation handling; player pose is restored after every use.
            class Inputs implements PieceBehavior.Execution {

                Vector3 position = new Vector3(-.25, 64, 3), direction = new Vector3(0, 1, 0);
                SpellCastContext cast = new SpellCastContext(player);

                public SpellCastContext castContext() {
                    return cast;
                }

                public Object parameter(String name) {
                    return name.endsWith("position") ? position
                        : name.endsWith("direction") ? direction : name.endsWith("target") ? new Vector3(1, 0, 0) : 3D;
                }

                public void debug(String value) {
                    fail(value);
                }

                public void stop() {
                    fail("unexpected stop");
                }
            }
            Inputs input = new Inputs();
            PieceBehavior single = BasicSpellPieces.registry()
                .resolve("psi:trick_place_block");
            for (Object[] row : new Object[][] { { Blocks.piston, 0 }, { Blocks.dispenser, 0 }, { Blocks.log, 0 },
                { Blocks.stone_slab, 0 }, { Blocks.oak_stairs, 3 }, { Blocks.furnace, 3 } }) {
                Block block = (Block) row[0];
                world.setBlockToAir(-1, 64, 3);
                player.inventory.setInventorySlotContents(1, new ItemStack(block, 3));
                single.execute(null, input);
                assertSame(block, world.getBlock(-1, 64, 3));
                assertEquals(row[1], world.getBlockMetadata(-1, 64, 3));
                assertEquals(2, player.inventory.getStackInSlot(1).stackSize);
                assertEquals(37F, player.rotationYaw);
                assertEquals(0D, player.posX);
                assertEquals(64D, player.posY);
                assertEquals(3D, player.posZ);
            }
            world.setBlockToAir(-1, 64, 3);
            player.capabilities.isCreativeMode = true;
            single.execute(null, input);
            assertEquals(2, player.inventory.getStackInSlot(1).stackSize);
            player.capabilities.isCreativeMode = false;
            world.setBlockToAir(-1, 64, 3);
            input.cast.slotContext().shiftTargetSlot = false;
            input.cast.slotContext().targetSlot = -1;
            single.execute(null, input);
            assertSame(Blocks.air, world.getBlock(-1, 64, 3));
            input.cast.slotContext().targetSlot = 1;
            net.minecraft.item.ItemBlock throwing = new net.minecraft.item.ItemBlock(Blocks.piston) {

                public boolean onItemUse(ItemStack stack, net.minecraft.entity.player.EntityPlayer p,
                    net.minecraft.world.World w, int x, int y, int z, int side, float hx, float hy, float hz) {
                    throw new IllegalStateException("callback");
                }
            };
            player.inventory.setInventorySlotContents(1, new ItemStack(throwing, 3));
            assertThrows(IllegalStateException.class, () -> single.execute(null, input));
            assertEquals(37F, player.rotationYaw);
            assertEquals(0D, player.posX);
            assertEquals(64D, player.posY);
            assertEquals(3D, player.posZ);
            assertEquals(3, player.inventory.getStackInSlot(1).stackSize);
            player.inventory.setInventorySlotContents(1, new ItemStack(new net.minecraft.item.ItemBlock(Blocks.stone) {

                public boolean onItemUse(ItemStack stack, net.minecraft.entity.player.EntityPlayer p,
                    net.minecraft.world.World w, int x, int y, int z, int side, float hx, float hy, float hz) {
                    return false;
                }
            }, 3));
            single.execute(null, input);
            assertEquals(3, player.inventory.getStackInSlot(1).stackSize);
            for (int x = 31; x <= 33; x++) world.setBlockToAir(x, 64, 3);
            player.inventory.setInventorySlotContents(1, new ItemStack(Blocks.stone, 3));
            castBlockSpell(
                player,
                data,
                cad,
                channel,
                events,
                blockSequenceSpell("trick_place_in_sequence", "31.25", "3"),
                null,
                28);
            FeedbackPackets.spellError(channel, SpellRuntimeException.OUTSIDE_RADIUS, 5, 5);
            assertSame(Blocks.stone, world.getBlock(31, 64, 3));
            assertSame(Blocks.stone, world.getBlock(32, 64, 3));
            assertSame(Blocks.air, world.getBlock(33, 64, 3));
            assertEquals(1, player.inventory.getStackInSlot(1).stackSize);
            assertNull(channel.readOutbound());
        } finally {
            events.context = null;
            events.place = null;
            System.arraycopy(inventory, 0, player.inventory.mainInventory, 0, inventory.length);
            player.inventory.currentItem = 0;
            player.capabilities.isCreativeMode = creative;
            player.rotationYaw = yaw;
            for (int x : new int[] { -1, 0, 1, 31, 32, 33 }) world.setBlockToAir(x, 64, 3);
            world.setBlockToAir(0, 63, 3);
            player.setPosition(0, 64, 0);
        }
    }

    private static void blockSequences(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events) {
        net.minecraft.world.WorldServer world = (net.minecraft.world.WorldServer) player.worldObj;
        java.util.Map<ItemStack, ItemStack> recipes = FurnaceRecipes.smelting()
            .getSmeltingList();
        java.util.Map<ItemStack, ItemStack> saved = new java.util.HashMap<>(recipes);
        SequenceEvents sequence = new SequenceEvents(player, cad);
        net.minecraft.world.WorldManager access = new net.minecraft.world.WorldManager(player.mcServer, world) {

            public void playAuxSFX(net.minecraft.entity.player.EntityPlayer source, int id, int x, int y, int z,
                int value) {
                assertEquals(2001, id);
                assertEquals(64, y);
                assertEquals(3, z);
                assertEquals(Block.getIdFromBlock(Blocks.stained_hardened_clay), value);
                sequence.effects.add(x);
            }

            public void playSound(String name, double x, double y, double z, float volume, float pitch) {}
        };
        world.addWorldAccess(access);
        MinecraftForge.EVENT_BUS.register(sequence);
        class Inputs implements PieceBehavior.Execution {

            Vector3 position = new Vector3(-.25, 64, 3), target = new Vector3(1, 0, 0);
            Number max = 3D;
            String reads = "";

            public Object parameter(String name) {
                reads += name.substring("psi.spellparam.".length()) + ",";
                return name.endsWith("position") ? position : name.endsWith("target") ? target : max;
            }

            public SpellCastContext castContext() {
                return new SpellCastContext(player);
            }

            public void debug(String message) {
                fail(message);
            }

            public void stop() {
                fail("unexpected stop");
            }
        }
        Inputs input = new Inputs();
        PieceBehavior smelt = BasicSpellPieces.registry()
            .resolve("psi:trick_smelt_block_sequence");
        PieceBehavior till = BasicSpellPieces.registry()
            .resolve("psi:trick_till_sequence");
        try {
            player.setPosition(0, 64, 3);
            recipes.clear();
            recipes.put(new ItemStack(Blocks.wool), new ItemStack(Blocks.stained_hardened_clay, 3, 14));
            recipes.put(new ItemStack(Blocks.iron_ore), new ItemStack(net.minecraft.init.Items.iron_ingot));
            // Missing recipes and non-block results both continue; event cancellation stops after earlier changes.
            for (int mode = 0; mode < 3; mode++) {
                sequence.clear();
                sequence.cancelAt = mode == 2 ? 0 : Integer.MIN_VALUE;
                Block middle = mode == 0 ? Blocks.stone : mode == 1 ? Blocks.iron_ore : Blocks.wool;
                for (int x = -1; x <= 1; x++) world.setBlock(x, 64, 3, x == 0 ? middle : Blocks.wool, 7, 2);
                castBlockSpell(
                    player,
                    data,
                    cad,
                    channel,
                    events,
                    blockSequenceSpell("trick_smelt_block_sequence", "-0.25", "3"),
                    null,
                    320);
                assertSame(Blocks.stained_hardened_clay, world.getBlock(-1, 64, 3));
                assertEquals(0, world.getBlockMetadata(-1, 64, 3));
                assertSame(middle, world.getBlock(0, 64, 3));
                assertSame(mode == 2 ? Blocks.wool : Blocks.stained_hardened_clay, world.getBlock(1, 64, 3));
                assertEquals(
                    mode == 2 ? java.util.Arrays.asList(-1, 0) : java.util.Arrays.asList(-1, 0, 1),
                    sequence.breaks);
                assertEquals(
                    mode == 2 ? java.util.Arrays.asList(-1) : java.util.Arrays.asList(-1, 1),
                    sequence.effects);
                assertNull(channel.readOutbound());
            }
            // Native hoe no-op and cancellation do not prevent a later successful till; each tool is fresh.
            for (boolean cancel : new boolean[] { false, true }) {
                sequence.clear();
                sequence.cancelAt = cancel ? 0 : Integer.MIN_VALUE;
                for (int x = -1; x <= 1; x++) {
                    world.setBlockToAir(x, 65, 3);
                    world.setBlock(x, 64, 3, x == 0 && !cancel ? Blocks.stone : Blocks.grass, 0, 2);
                }
                castBlockSpell(
                    player,
                    data,
                    cad,
                    channel,
                    events,
                    blockSequenceSpell("trick_till_sequence", "-0.25", "3"),
                    null,
                    37);
                assertSame(Blocks.farmland, world.getBlock(-1, 64, 3));
                assertSame(cancel ? Blocks.grass : Blocks.stone, world.getBlock(0, 64, 3));
                assertSame(Blocks.farmland, world.getBlock(1, 64, 3));
                assertEquals(java.util.Arrays.asList(-1, 0, 1), sequence.hoes);
                assertEquals(3, sequence.tools.size());
                for (int i = 0; i < 3; i++) assertEquals(
                    i == 1 ? 0 : 1,
                    sequence.tools.get(i)
                        .getItemDamage());
                assertNotSame(sequence.tools.get(0), sequence.tools.get(2));
                assertNull(channel.readOutbound());
            }
            sequence.cancelAt = Integer.MIN_VALUE;
            // Positive fractional max bills its full value but visits only intValue blocks.
            for (boolean smelting : new boolean[] { true, false }) {
                sequence.clear();
                Block original = smelting ? Blocks.wool : Blocks.grass;
                for (int x = -1; x <= 0; x++) world.setBlock(x, 64, 3, original, 0, 2);
                castBlockSpell(
                    player,
                    data,
                    cad,
                    channel,
                    events,
                    blockSequenceSpell(
                        smelting ? "trick_smelt_block_sequence" : "trick_till_sequence",
                        "-0.25",
                        "1.25"),
                    null,
                    smelting ? 160 : 18);
                assertSame(smelting ? Blocks.stained_hardened_clay : Blocks.farmland, world.getBlock(-1, 64, 3));
                assertSame(original, world.getBlock(0, 64, 3));
                assertEquals(java.util.Arrays.asList(-1), smelting ? sequence.breaks : sequence.hoes);
                assertNull(channel.readOutbound());
            }
            for (PieceBehavior behavior : new PieceBehavior[] { smelt, till }) {
                input.position = null;
                input.reads = "";
                assertEquals(
                    SpellRuntimeException.NULL_VECTOR,
                    assertThrows(SpellRuntimeException.class, () -> behavior.execute(null, input)).getMessage());
                assertEquals(behavior == smelt ? "position,target,max," : "position,", input.reads);
            }
            input.position = new Vector3(32.01, 64, 3);
            input.target = null;
            input.reads = "";
            assertEquals(
                SpellRuntimeException.OUTSIDE_RADIUS,
                assertThrows(SpellRuntimeException.class, () -> till.execute(null, input)).getMessage());
            assertEquals("position,", input.reads);
            input.position = new Vector3(-.25, 64, 3);
            for (Vector3 target : new Vector3[] { null, new Vector3() }) {
                input.target = target;
                input.reads = "";
                assertEquals(
                    SpellRuntimeException.NULL_VECTOR,
                    assertThrows(SpellRuntimeException.class, () -> till.execute(null, input)).getMessage());
                assertEquals("position,target,", input.reads);
            }
            input.position = new Vector3();
            input.target = new Vector3();
            input.max = .25;
            assertNull(smelt.execute(null, input), "smelt permits original zero vectors and truncates max to zero");
            assertEquals(
                SpellRuntimeException.NULL_VECTOR,
                assertThrows(SpellRuntimeException.class, () -> till.execute(null, input)).getMessage());
            input.position = new Vector3(5000, 64, 3);
            assertNull(smelt.execute(null, input), "smelt has no initial-position radius check");
            input.target = new Vector3(1, 0, 0);
            input.position = new Vector3(31.25, 64, 3);
            input.max = 3;
            sequence.clear();
            for (int x = 31; x <= 33; x++) world.setBlock(x, 64, 3, Blocks.wool, 0, 2);
            assertEquals(
                SpellRuntimeException.OUTSIDE_RADIUS,
                assertThrows(SpellRuntimeException.class, () -> smelt.execute(null, input)).getMessage());
            assertEquals(java.util.Arrays.asList(31, 32), sequence.breaks);
            assertSame(Blocks.stained_hardened_clay, world.getBlock(31, 64, 3));
            assertSame(Blocks.stained_hardened_clay, world.getBlock(32, 64, 3));
            assertSame(Blocks.wool, world.getBlock(33, 64, 3));
            // Original position is in range, its block center is outside; skip it, then till inward.
            sequence.clear();
            input.position = new Vector3(32, 64, 3);
            input.target = new Vector3(-1, 0, 0);
            input.max = 2;
            for (int x = 31; x <= 32; x++) {
                world.setBlockToAir(x, 65, 3);
                world.setBlock(x, 64, 3, Blocks.grass, 0, 2);
            }
            assertNull(till.execute(null, input));
            assertEquals(java.util.Arrays.asList(31), sequence.hoes);
            assertSame(Blocks.grass, world.getBlock(32, 64, 3));
            assertSame(Blocks.farmland, world.getBlock(31, 64, 3));
            sequence.clear();
            player.setPosition(5000, 64, 3);
            input.position = new Vector3(5000, 64, 3);
            input.target = new Vector3(1, 0, 0);
            assertFalse(
                world.getChunkProvider()
                    .chunkExists(5000 >> 4, 0));
            assertNull(till.execute(null, input));
            assertTrue(sequence.hoes.isEmpty());
            assertFalse(
                world.getChunkProvider()
                    .chunkExists(5000 >> 4, 0));
            assertSame(cad, player.getHeldItem());
            assertNull(channel.readOutbound());
        } finally {
            MinecraftForge.EVENT_BUS.unregister(sequence);
            world.removeWorldAccess(access);
            recipes.clear();
            recipes.putAll(saved);
            for (int x : new int[] { -1, 0, 1, 31, 32, 33 }) world.setBlockToAir(x, 64, 3);
            player.setPosition(0, 64, 0);
        }
    }

    public static final class SequenceEvents {

        final EntityPlayerMP player;
        final ItemStack cad;
        final java.util.List<Integer> breaks = new java.util.ArrayList<>(), hoes = new java.util.ArrayList<>(),
            effects = new java.util.ArrayList<>();
        final java.util.List<ItemStack> tools = new java.util.ArrayList<>();
        int cancelAt = Integer.MIN_VALUE;

        SequenceEvents(EntityPlayerMP player, ItemStack cad) {
            this.player = player;
            this.cad = cad;
        }

        void clear() {
            breaks.clear();
            hoes.clear();
            effects.clear();
            tools.clear();
        }

        @SubscribeEvent
        public void breaking(BlockEvent.BreakEvent event) {
            assertSame(player, event.getPlayer());
            assertSame(cad, player.getHeldItem());
            assertEquals(event.world.getBlockMetadata(event.x, event.y, event.z), event.blockMetadata);
            breaks.add(event.x);
            if (event.x == cancelAt) event.setCanceled(true);
        }

        @SubscribeEvent
        public void hoe(net.minecraftforge.event.entity.player.UseHoeEvent event) {
            assertSame(player, event.entityPlayer);
            assertSame(player.worldObj, event.world);
            assertSame(cad, player.getHeldItem());
            assertSame(net.minecraft.init.Items.iron_hoe, event.current.getItem());
            assertEquals(0, event.current.getItemDamage());
            tools.add(event.current);
            hoes.add(event.x);
            if (event.x == cancelAt) event.setCanceled(true);
        }
    }

    private static void harvesting(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events, File directory) {
        net.minecraft.world.World world = player.worldObj;
        File config = new File(directory, "harvest-check.cfg");
        HarvestEvents harvest = new HarvestEvents(player);
        ItemStack[] explicit = { null };
        class Inputs implements PieceBehavior.Execution {

            Vector3 position = new Vector3(-.25, 64, 3), target = new Vector3(1, 0, 0);
            Number max = 1.25;
            String reads = "";

            public Object parameter(String name) {
                reads += name.substring("psi.spellparam.".length()) + ",";
                return name.endsWith("position") ? position : name.endsWith("target") ? target : max;
            }

            public SpellCastContext castContext() {
                return new SpellCastContext(player, player, 0, () -> explicit[0]);
            }

            public void debug(String message) {
                fail(message);
            }

            public void stop() {
                fail("unexpected stop");
            }
        }
        Inputs input = new Inputs();
        PieceBehavior single = BasicSpellPieces.registry()
            .resolve("psi:trick_break_block");
        PieceBehavior sequence = BasicSpellPieces.registry()
            .resolve("psi:trick_break_in_sequence");
        MinecraftForge.EVENT_BUS.register(harvest);
        try {
            assertEquals(3, PsiConfig.cadHarvestLevel());
            assertEquals(
                -1,
                cad.getItem()
                    .getHarvestLevel(cad, "pickaxe"));
            assertFalse(
                cad.getItem()
                    .canHarvestBlock(Blocks.stone, cad));
            player.inventory.setInventorySlotContents(0, null);
            for (PieceBehavior behavior : new PieceBehavior[] { single, sequence }) {
                assertEquals(
                    SpellRuntimeException.NO_CAD,
                    assertThrows(SpellRuntimeException.class, () -> behavior.execute(null, input)).getMessage());
                assertEquals("", input.reads, "missing tool precedes parameter reads");
            }
            explicit[0] = new ItemStack(net.minecraft.init.Items.stick);
            assertSame(
                explicit[0],
                input.castContext()
                    .getHarvestTool(),
                "any nonempty explicit stack wins");
            player.inventory.setInventorySlotContents(0, cad);
            explicit[0].stackSize = 0;
            assertSame(
                cad,
                input.castContext()
                    .getHarvestTool());
            explicit[0] = null;
            input.position = null;
            for (PieceBehavior behavior : new PieceBehavior[] { single, sequence }) {
                input.reads = "";
                assertEquals(
                    SpellRuntimeException.NULL_VECTOR,
                    assertThrows(SpellRuntimeException.class, () -> behavior.execute(null, input)).getMessage());
                assertEquals(behavior == single ? "position," : "position,target,max,", input.reads);
            }
            input.position = new Vector3(-.25, 64, 3);
            harvestLevel(config, 255);
            HarvestBlockSpellPieces.doingHarvestCheck.set(true);
            assertEquals(
                3,
                cad.getItem()
                    .getHarvestLevel(cad, "pickaxe"));
            assertEquals(
                -1,
                cad.getItem()
                    .getHarvestLevel(cad, "unknown_tool"));
            HarvestBlockSpellPieces.doingHarvestCheck.set(false);
            // A low-tier CAD is filtered for one block, but sequence still removes without drops.
            harvestLevel(config, 0);
            harvest.expected = cad;
            world.setBlock(-1, 64, 3, Blocks.iron_ore, 0, 3);
            int calls = harvest.calls;
            castBlockSpell(player, data, cad, channel, events, harvestSpell(false, "-0.25", "1"), null, 71);
            assertSame(Blocks.iron_ore, world.getBlock(-1, 64, 3));
            assertEquals(calls, harvest.calls);
            assertEquals(0, harvestPackets(channel));
            castBlockSpell(player, data, cad, channel, events, harvestSpell(true, "-0.25", "1.25"), null, 97);
            assertSame(Blocks.air, world.getBlock(-1, 64, 3));
            assertTrue(harvest.spawned.isEmpty());
            assertEquals(1, harvestPackets(channel));
            harvestLevel(config, 3);
            // The config OR branch admits a wooden explicit tool; native manager still correctly withholds ore loot.
            ItemStack wood = new ItemStack(net.minecraft.init.Items.wooden_pickaxe);
            harvest.expected = wood;
            world.setBlock(-1, 64, 3, Blocks.iron_ore, 0, 3);
            castBlockSpell(player, data, cad, channel, events, harvestSpell(false, "-0.25", "1"), wood, 71);
            assertSame(Blocks.air, world.getBlock(-1, 64, 3));
            assertEquals(1, wood.getItemDamage());
            assertTrue(harvest.spawned.isEmpty());
            assertEquals(1, harvestPackets(channel));
            // Forge cancellation and item refusal restore held stack and the previous nested harvest flag.
            boolean[] throwInTool = { false };
            ItemStack refusal = new ItemStack(new net.minecraft.item.Item() {

                public boolean onBlockStartBreak(ItemStack stack, int x, int y, int z,
                    net.minecraft.entity.player.EntityPlayer owner) {
                    if (throwInTool[0]) throw new IllegalStateException("tool callback");
                    return true;
                }
            });
            for (boolean canceled : new boolean[] { true, false }) {
                harvest.cancel = canceled;
                harvest.expected = canceled ? cad : refusal;
                HarvestBlockSpellPieces.doingHarvestCheck.set(!canceled);
                world.setBlock(-1, 64, 3, Blocks.iron_ore, 0, 3);
                castBlockSpell(
                    player,
                    data,
                    cad,
                    channel,
                    events,
                    harvestSpell(false, "-0.25", "1"),
                    canceled ? null : refusal,
                    71);
                assertSame(Blocks.iron_ore, world.getBlock(-1, 64, 3));
                assertEquals(!canceled, HarvestBlockSpellPieces.doingHarvestCheck.get());
                assertEquals(0, harvestPackets(channel));
                HarvestBlockSpellPieces.doingHarvestCheck.set(false);
            }
            harvest.cancel = false;
            throwInTool[0] = true;
            explicit[0] = refusal;
            assertThrows(IllegalStateException.class, () -> single.execute(null, input));
            assertSame(cad, player.getHeldItem());
            assertFalse(HarvestBlockSpellPieces.doingHarvestCheck.get());
            assertEquals(0, harvestPackets(channel));
            explicit[0] = null;
            ItemStack diamond = new ItemStack(net.minecraft.init.Items.diamond_pickaxe);
            harvest.expected = diamond;
            harvest.awardXp = true;
            world.setBlock(-1, 64, 3, Blocks.iron_ore, 5, 3);
            castBlockSpell(player, data, cad, channel, events, harvestSpell(false, "-0.25", "1"), diamond, 71);
            assertEquals(1, diamond.getItemDamage());
            assertTrue(
                harvest.spawned.stream()
                    .anyMatch(
                        entity -> entity instanceof EntityItem && ((EntityItem) entity).getEntityItem()
                            .getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.iron_ore)));
            assertEquals(
                3,
                harvest.spawned.stream()
                    .filter(entity -> entity instanceof net.minecraft.entity.item.EntityXPOrb)
                    .mapToInt(entity -> ((net.minecraft.entity.item.EntityXPOrb) entity).xpValue)
                    .sum());
            assertTrue(world.loadedEntityList.containsAll(harvest.spawned));
            assertEquals(1, harvestPackets(channel, 5));
            harvest.awardXp = false;
            // A real delayed cast must observe replacement of the tool field, not only mutations of its initial stack.
            world.setBlock(-1, 64, 3, Blocks.iron_ore, 0, 3);
            SpellDocument delayed = harvestSpell(false, "-0.25", "1");
            delayed.put(4, 2, piece("psi:trick_delay", "time", 4));
            delayed.put(5, 2, number("1"));
            harvest.expected = wood;
            castBlockSpell(player, data, cad, channel, events, delayed, diamond, 71);
            assertSame(Blocks.iron_ore, world.getBlock(-1, 64, 3));
            assertEquals(0, harvestPackets(channel));
            events.postContext.tool = wood;
            cpw.mods.fml.common.FMLCommonHandler.instance()
                .bus()
                .post(
                    new cpw.mods.fml.common.gameevent.TickEvent.ServerTickEvent(
                        cpw.mods.fml.common.gameevent.TickEvent.Phase.END));
            assertSame(Blocks.air, world.getBlock(-1, 64, 3));
            assertEquals(2, wood.getItemDamage());
            assertEquals(1, diamond.getItemDamage());
            assertEquals(1, harvestPackets(channel));
            assertSame(cad, player.getHeldItem());
            player.setPosition(0, 64, 3);
            input.position = new Vector3(32.01, 64, 3);
            assertEquals(
                SpellRuntimeException.OUTSIDE_RADIUS,
                assertThrows(SpellRuntimeException.class, () -> single.execute(null, input)).getMessage());
            input.position = new Vector3();
            input.target = new Vector3();
            input.max = 0.25;
            assertNull(sequence.execute(null, input), "zero vectors and a max truncating to zero make no visits");
            assertEquals(0, harvestPackets(channel));
            input.target = new Vector3(1, 0, 0);
            // Integer block-corner radius retains successful earlier removals when a later position is outside.
            player.setPosition(0, 64, 3);
            for (int x = 31; x <= 33; x++) world.setBlock(x, 64, 3, Blocks.iron_ore, 0, 3);
            input.position = new Vector3(31.25, 64, 3);
            input.max = 3;
            harvest.expected = cad;
            assertEquals(
                SpellRuntimeException.OUTSIDE_RADIUS,
                assertThrows(SpellRuntimeException.class, () -> sequence.execute(null, input)).getMessage());
            assertSame(Blocks.air, world.getBlock(31, 64, 3));
            assertSame(Blocks.air, world.getBlock(32, 64, 3));
            assertSame(Blocks.iron_ore, world.getBlock(33, 64, 3));
            assertEquals(2, harvestPackets(channel));
            player.setPosition(5000, 64, 3);
            input.position = new Vector3(5000, 64, 3);
            calls = harvest.calls;
            assertFalse(
                world.getChunkProvider()
                    .chunkExists(5000 >> 4, 0));
            assertNull(single.execute(null, input));
            assertFalse(
                world.getChunkProvider()
                    .chunkExists(5000 >> 4, 0));
            assertEquals(calls, harvest.calls);
            assertEquals(0, harvestPackets(channel));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(harvest);
            HarvestBlockSpellPieces.doingHarvestCheck.set(false);
            player.inventory.setInventorySlotContents(player.inventory.currentItem, cad);
            vazkii.psi.common.spell.DelayedSpellHandler.clear();
            harvestLevel(config, 3);
            world.setBlockToAir(-1, 64, 3);
            for (int x = 31; x <= 33; x++) world.setBlockToAir(x, 64, 3);
            player.setPosition(0, 64, 0);
        }
    }

    private static void harvestLevel(File file, int level) {
        net.minecraftforge.common.config.Configuration config = new net.minecraftforge.common.config.Configuration(
            file);
        config.load();
        config.get("common", "cadHarvestLevel", 3)
            .set(level);
        config.save();
        PsiConfig.load(file);
        assertEquals(level, PsiConfig.cadHarvestLevel());
    }

    private static SpellDocument harvestSpell(boolean sequence, String x, String max) {
        return sequence ? blockSequenceSpell("trick_break_in_sequence", x, max)
            : toolSpell("trick_break_block", x, "64", "3");
    }

    private static SpellDocument blockSequenceSpell(String id, String x, String max) {
        SpellDocument doc = toolSpell(id, x, "64", "3");
        doc.put(4, 4, piece("psi:" + id, "position", 4, "target", 3, "max", 2));
        doc.put(3, 4, piece("psi:operator_vector_construct", "x", 1));
        doc.put(3, 3, number("1"));
        doc.put(4, 5, number(max));
        return doc;
    }

    private static void castBlockSpell(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events, SpellDocument spell, ItemStack tool, int paid) {
        ItemStack bullet = selected(cad);
        ItemSpellDrive.setSpell(bullet, spell);
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
            .copy();
        data.state()
            .availablePsi(1000);
        events.cost = null;
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, ctx -> ctx.tool = tool)
                .isPresent());
        deduction(channel, 1000, 1000 - paid, 40);
        assertSame(cad, player.getHeldItem());
        assertEquals(before, cad.getTagCompound());
    }

    private static int harvestPackets(EmbeddedChannel channel) {
        return harvestPackets(channel, 0);
    }

    private static int harvestPackets(EmbeddedChannel channel, int meta) {
        int count = 0;
        Object wire;
        while ((wire = channel.readOutbound()) != null) {
            if (wire instanceof net.minecraft.network.play.server.S23PacketBlockChange) continue;
            net.minecraft.network.play.server.S28PacketEffect effect = assertInstanceOf(
                net.minecraft.network.play.server.S28PacketEffect.class,
                wire);
            io.netty.buffer.ByteBuf bytes = io.netty.buffer.Unpooled.buffer();
            try {
                effect.writePacketData(new net.minecraft.network.PacketBuffer(bytes));
                assertEquals(2001, bytes.readInt());
                int x = bytes.readInt();
                assertTrue(x == -1 || x == 31 || x == 32);
                assertEquals(64, bytes.readUnsignedByte());
                assertEquals(3, bytes.readInt());
                assertEquals(Block.getIdFromBlock(Blocks.iron_ore) | meta << 12, bytes.readInt());
                assertFalse(bytes.readBoolean());
                assertFalse(bytes.isReadable());
                count++;
            } catch (java.io.IOException error) {
                throw new AssertionError(error);
            } finally {
                bytes.release();
            }
        }
        return count;
    }

    public static final class HarvestEvents {

        final EntityPlayerMP player;
        ItemStack expected;
        boolean cancel, awardXp;
        int calls;
        final java.util.List<Entity> spawned = new java.util.ArrayList<>();

        HarvestEvents(EntityPlayerMP player) {
            this.player = player;
        }

        @SubscribeEvent
        public void breaking(BlockEvent.BreakEvent event) {
            if (event.getPlayer() != player) return;
            calls++;
            assertSame(expected, player.getHeldItem());
            assertTrue(HarvestBlockSpellPieces.doingHarvestCheck.get());
            event.setCanceled(cancel);
            if (awardXp) event.setExpToDrop(3);
        }

        @SubscribeEvent
        public void spawn(net.minecraftforge.event.entity.EntityJoinWorldEvent event) {
            if (event.world == player.worldObj && HarvestBlockSpellPieces.doingHarvestCheck.get())
                spawned.add(event.entity);
        }
    }

    private static void blockEffects(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events) {
        net.minecraft.world.WorldServer world = (net.minecraft.world.WorldServer) player.worldObj;
        player.setPosition(0, 64, 0);
        java.util.Map<ItemStack, ItemStack> recipes = FurnaceRecipes.smelting()
            .getSmeltingList();
        java.util.Map<ItemStack, ItemStack> saved = new java.util.HashMap<>(recipes);
        BlockEffectsEvents effects = new BlockEffectsEvents(player, cad);
        int[] aux = { 0, 0 };
        net.minecraft.world.WorldManager access = new net.minecraft.world.WorldManager(player.mcServer, world) {

            public void playAuxSFX(net.minecraft.entity.player.EntityPlayer source, int id, int x, int y, int z,
                int value) {
                assertEquals(2001, id);
                assertEquals(-1, x);
                assertEquals(64, y);
                assertEquals(3, z);
                aux[0]++;
                aux[1] = value;
            }

            public void playSound(String name, double x, double y, double z, float volume, float pitch) {}
        };
        world.addWorldAccess(access);
        boolean addPlayer = !world.playerEntities.contains(player);
        if (addPlayer) world.playerEntities.add(player);
        MinecraftForge.EVENT_BUS.register(effects);
        try {
            // Start cancellation exposes raw power/state flags without running invalid-power engine arithmetic.
            Block[] blocks = { Blocks.air, Blocks.water, Blocks.flowing_water, Blocks.lava, Blocks.flowing_lava };
            for (Block block : blocks) {
                for (int meta : new int[] { 0, 1 }) {
                    world.setBlock(-1, 64, 3, block, meta, 2);
                    int starts = effects.starts;
                    castBlockEffect(player, data, cad, channel, events, "trick_explode", 150);
                    assertEquals(starts + 1, effects.starts);
                    assertEquals(0, effects.detonations);
                    assertEquals(0.25F, effects.explosion.explosionSize);
                    assertEquals(-0.25D, effects.explosion.explosionX);
                    assertEquals(64D, effects.explosion.explosionY);
                    assertEquals(3D, effects.explosion.explosionZ);
                    assertFalse(effects.explosion.isFlaming);
                    assertEquals(block == Blocks.air || meta != 0, effects.explosion.isSmoking);
                    assertNull(channel.readOutbound());
                }
            }
            effects.cancel = false;
            for (boolean liquid : new boolean[] { true, false }) {
                world.setBlock(-1, 64, 3, liquid ? Blocks.water : Blocks.wool, 0, 2);
                effects.victim = new net.minecraft.entity.passive.EntityPig(world);
                effects.victim.setPosition(0.1, 64, 3);
                float health = effects.victim.getHealth();
                int detonations = effects.detonations;
                castBlockEffect(player, data, cad, channel, events, "trick_explode", 150);
                assertEquals(detonations + 1, effects.detonations);
                assertTrue(effects.victim.getHealth() < health, "native NONE and TNT both affect entities");
                assertSame(liquid ? Blocks.water : Blocks.air, world.getBlock(-1, 64, 3));
                S27PacketExplosion packet = assertInstanceOf(S27PacketExplosion.class, channel.readOutbound());
                io.netty.buffer.ByteBuf bytes = io.netty.buffer.Unpooled.buffer();
                try {
                    packet.writePacketData(new net.minecraft.network.PacketBuffer(bytes));
                    assertEquals(-0.25F, bytes.readFloat());
                    assertEquals(64F, bytes.readFloat());
                    assertEquals(3F, bytes.readFloat());
                    assertEquals(0.25F, bytes.readFloat());
                    assertEquals(liquid ? 0 : 1, bytes.readInt(), "native packet clears NONE block list");
                } catch (java.io.IOException error) {
                    throw new AssertionError(error);
                } finally {
                    bytes.release();
                }
                assertNull(channel.readOutbound());
            }
            effects.victim = null;
            // A listener installs the recipe: lookup must happen after the event, using input metadata zero.
            for (int mode = 0; mode < 5; mode++) {
                recipes.clear();
                effects.cancel = mode == 0;
                effects.recipe = mode == 1 ? null
                    : mode == 2 ? new ItemStack(net.minecraft.init.Items.iron_ingot)
                        : new ItemStack(mode == 4 ? Blocks.wool : Blocks.stained_hardened_clay, 3, 14);
                if (effects.recipe != null) {
                    effects.recipe.setTagCompound(new NBTTagCompound());
                    effects.recipe.getTagCompound()
                        .setString("ignored", "payload");
                }
                world.setBlock(-1, 64, 3, Blocks.wool, mode == 4 ? 0 : 7, 2);
                int breaks = effects.breaks, played = aux[0];
                castBlockEffect(player, data, cad, channel, events, "trick_smelt_block", 114);
                assertEquals(breaks + 1, effects.breaks, "even no-recipe inputs post BreakEvent");
                assertEquals(mode == 4 ? 0 : 7, effects.inputMeta);
                assertSame(mode == 3 ? Blocks.stained_hardened_clay : Blocks.wool, world.getBlock(-1, 64, 3));
                assertEquals(mode < 3 ? 7 : 0, world.getBlockMetadata(-1, 64, 3));
                assertEquals(played + (mode >= 3 ? 1 : 0), aux[0], "same output state still plays effect");
                if (mode >= 3) assertEquals(Block.getIdFromBlock(world.getBlock(-1, 64, 3)), aux[1]);
                if (effects.recipe != null) {
                    assertEquals(mode == 2 ? 1 : 3, effects.recipe.stackSize);
                    assertEquals(mode == 2 ? 0 : 14, effects.recipe.getItemDamage());
                    assertEquals(
                        "payload",
                        effects.recipe.getTagCompound()
                            .getString("ignored"));
                }
                assertNull(channel.readOutbound());
            }
            class Inputs implements PieceBehavior.Execution {

                Vector3 position;
                boolean context, failPower;
                String reads = "";

                public Object parameter(String name) {
                    reads += name.substring("psi.spellparam.".length()) + ",";
                    if (name.endsWith("power")) {
                        if (failPower) throw new IllegalStateException("power first");
                        return 0.25D;
                    }
                    return position;
                }

                public SpellCastContext castContext() {
                    assertTrue(context, "null position rejects before context access");
                    return new SpellCastContext(player);
                }

                public void debug(String message) {
                    fail(message);
                }

                public void stop() {
                    fail("unexpected stop");
                }
            }
            Inputs input = new Inputs();
            effects.cancel = true;
            for (String id : new String[] { "trick_explode", "trick_smelt_block" }) {
                PieceBehavior behavior = BasicSpellPieces.registry()
                    .resolve("psi:" + id);
                input.position = null;
                input.context = false;
                input.reads = "";
                assertEquals(
                    SpellRuntimeException.NULL_VECTOR,
                    assertThrows(SpellRuntimeException.class, () -> behavior.execute(null, input)).getMessage());
                assertEquals(id.equals("trick_explode") ? "position,power," : "position,", input.reads);
                if (id.equals("trick_explode")) {
                    input.failPower = true;
                    assertThrows(IllegalStateException.class, () -> behavior.execute(null, input));
                    input.failPower = false;
                }
                input.context = true;
                player.setPosition(0, 64, 0);
                for (double x : new double[] { 32.01, Double.NaN, Double.POSITIVE_INFINITY }) {
                    input.position = new Vector3(x, 64, 0);
                    assertEquals(
                        SpellRuntimeException.OUTSIDE_RADIUS,
                        assertThrows(SpellRuntimeException.class, () -> behavior.execute(null, input)).getMessage());
                }
                player.setPosition(0, 0, 0);
                input.position = new Vector3();
                assertNull(behavior.execute(null, input), "original zero vector is allowed");
            }
        } finally {
            MinecraftForge.EVENT_BUS.unregister(effects);
            world.removeWorldAccess(access);
            if (addPlayer) world.playerEntities.remove(player);
            recipes.clear();
            recipes.putAll(saved);
            world.setBlockToAir(-1, 64, 3);
            player.setPosition(0, 64, 0);
        }
    }

    private static void castBlockEffect(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events, String id, int paid) {
        SpellDocument doc = toolSpell(id, "-0.25", "64", "3");
        if (id.equals("trick_explode")) {
            doc.put(4, 4, piece("psi:" + id, "position", 4, "power", 1));
            doc.put(4, 3, number("0.25"));
        }
        ItemStack bullet = selected(cad);
        ItemSpellDrive.setSpell(bullet, doc);
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
            .copy();
        data.state()
            .availablePsi(1000);
        events.cost = null;
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        deduction(channel, 1000, 1000 - paid, 40);
        assertSame(cad, player.getHeldItem());
        assertEquals(before, cad.getTagCompound());
    }

    public static final class BlockEffectsEvents {

        final EntityPlayerMP player;
        final ItemStack cad;
        boolean cancel = true;
        int starts, detonations, breaks, inputMeta;
        net.minecraft.world.Explosion explosion;
        net.minecraft.entity.EntityLivingBase victim;
        ItemStack recipe;

        BlockEffectsEvents(EntityPlayerMP player, ItemStack cad) {
            this.player = player;
            this.cad = cad;
        }

        @SubscribeEvent
        public void start(ExplosionEvent.Start event) {
            starts++;
            explosion = event.explosion;
            assertSame(player, explosion.exploder);
            assertSame(player.worldObj, event.world);
            assertSame(cad, player.getHeldItem());
            if (cancel) event.setCanceled(true);
        }

        @SubscribeEvent
        public void detonate(ExplosionEvent.Detonate event) {
            detonations++;
            event.getAffectedEntities()
                .clear();
            event.getAffectedEntities()
                .add(victim);
            event.getAffectedBlocks()
                .clear();
            event.getAffectedBlocks()
                .add(new net.minecraft.world.ChunkPosition(-1, 64, 3));
        }

        @SubscribeEvent
        public void block(BlockEvent.BreakEvent event) {
            breaks++;
            inputMeta = event.blockMetadata;
            assertSame(player, event.getPlayer());
            assertSame(cad, player.getHeldItem());
            assertSame(event.world.getBlock(event.x, event.y, event.z), event.block);
            if (cancel) event.setCanceled(true);
            if (recipe != null) FurnaceRecipes.smelting()
                .getSmeltingList()
                .put(new ItemStack(event.block), recipe);
        }
    }

    private static void blockTools(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events) {
        net.minecraft.world.World world = player.worldObj;
        player.setPosition(0, 64, 0);
        world.getChunkFromChunkCoords(-1, 0);
        ToolEvents tools = new ToolEvents(player, cad);
        MinecraftForge.EVENT_BUS.register(tools);
        try {
            for (boolean grow : new boolean[] { false, true }) {
                String id = grow ? "trick_overgrow" : "trick_till";
                for (int mode = 0; mode < 3; mode++) {
                    tools.mode = mode;
                    if (grow) {
                        world.setBlock(-1, 64, 3, net.minecraft.init.Blocks.farmland, 7, 3);
                        assertTrue(
                            net.minecraft.init.Items.wheat_seeds.onItemUse(
                                new ItemStack(net.minecraft.init.Items.wheat_seeds),
                                player,
                                world,
                                -1,
                                64,
                                3,
                                1,
                                0,
                                0,
                                0));
                        world.setBlockMetadataWithNotify(-1, 65, 3, 6, 2);
                    } else {
                        world.setBlockToAir(-1, 65, 3);
                        world.setBlock(-1, 64, 3, net.minecraft.init.Blocks.grass, 0, 3);
                    }
                    ItemStack bullet = selected(cad);
                    ItemSpellDrive.setSpell(bullet, toolSpell(id, "-0.25", grow ? "65" : "64", "3"));
                    ISocketable.socketable(cad)
                        .setBulletInSocket(1, bullet);
                    NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
                        .copy();
                    int damage = cad.getItemDamage(), calls = tools.calls;
                    data.state()
                        .availablePsi(1000);
                    events.cost = null;
                    assertTrue(
                        ItemCAD.cast(world, player, data, selected(cad), cad, 1, 0, 0, null)
                            .isPresent());
                    assertEquals(calls + 1, tools.calls);
                    assertEquals(
                        grow ? 100 : 10,
                        events.postContext.cspell.metadata()
                            .potency());
                    assertEquals(
                        grow ? 200 : 10,
                        events.postContext.cspell.metadata()
                            .cost());
                    assertEquals(
                        1,
                        events.postContext.cspell.metadata()
                            .projection());
                    deduction(channel, 1000, grow ? 715 : 986, 40);
                    assertNull(channel.readOutbound());
                    assertSame(cad, player.getHeldItem());
                    assertEquals(before, cad.getTagCompound());
                    assertEquals(damage, cad.getItemDamage());
                    if (grow) {
                        assertEquals(mode == 0 ? 7 : 6, world.getBlockMetadata(-1, 65, 3));
                        world.setBlockToAir(-1, 65, 3);
                    } else {
                        assertSame(
                            mode == 0 ? net.minecraft.init.Blocks.farmland : net.minecraft.init.Blocks.grass,
                            world.getBlock(-1, 64, 3));
                        assertEquals(mode == 1 ? 0 : 1, tools.hoe.getItemDamage(), "only the temporary hoe is damaged");
                    }
                }
            }
            class Inputs implements PieceBehavior.Execution {

                vazkii.psi.api.internal.Vector3 position;
                boolean allowContext;

                public Object parameter(String name) {
                    return position;
                }

                public SpellCastContext castContext() {
                    assertTrue(allowContext, "null/zero position rejects before context access");
                    return new SpellCastContext(player);
                }

                public void debug(String message) {
                    fail(message);
                }

                public void stop() {
                    fail("unexpected stop");
                }
            }
            Inputs input = new Inputs();
            tools.mode = 0;
            for (String id : new String[] { "trick_overgrow", "trick_till" }) {
                PieceBehavior behavior = BasicSpellPieces.registry()
                    .resolve("psi:" + id);
                input.allowContext = false;
                for (vazkii.psi.api.internal.Vector3 vector : new vazkii.psi.api.internal.Vector3[] { null,
                    new vazkii.psi.api.internal.Vector3(-0D, 0D, 0D) }) {
                    input.position = vector;
                    assertEquals(
                        SpellRuntimeException.NULL_VECTOR,
                        assertThrows(SpellRuntimeException.class, () -> behavior.execute(null, input)).getMessage());
                }
                input.allowContext = true;
                player.setPosition(0, 64, 0);
                for (double x : new double[] { 32.01, Double.NaN, Double.POSITIVE_INFINITY }) {
                    input.position = new vazkii.psi.api.internal.Vector3(x, 64, 0);
                    assertEquals(
                        SpellRuntimeException.OUTSIDE_RADIUS,
                        assertThrows(SpellRuntimeException.class, () -> behavior.execute(null, input)).getMessage());
                }
                int calls = tools.calls;
                player.setPosition(5000, 64, 0);
                assertFalse(
                    world.getChunkProvider()
                        .chunkExists(5000 >> 4, 0));
                int loaded = world.getChunkProvider()
                    .getLoadedChunkCount();
                ItemStack bullet = selected(cad);
                ItemSpellDrive.setSpell(bullet, toolSpell(id, "5000", "64", "0"));
                ISocketable.socketable(cad)
                    .setBulletInSocket(1, bullet);
                data.state()
                    .availablePsi(1000);
                assertTrue(
                    ItemCAD.cast(world, player, data, selected(cad), cad, 1, 0, 0, null)
                        .isPresent());
                deduction(channel, 1000, id.equals("trick_overgrow") ? 715 : 986, 40);
                assertNull(channel.readOutbound());
                assertEquals(calls, tools.calls);
                assertFalse(
                    world.getChunkProvider()
                        .chunkExists(5000 >> 4, 0));
                assertEquals(
                    loaded,
                    world.getChunkProvider()
                        .getLoadedChunkCount());
            }
            // A nonzero vector flooring to block origin is valid; native bedrock use is a no-op.
            MinecraftForge.EVENT_BUS.unregister(tools);
            player.setPosition(0, 0, 0);
            input.position = new vazkii.psi.api.internal.Vector3(0.1, 0.1, 0.1);
            for (String id : new String[] { "trick_overgrow", "trick_till" }) {
                assertEquals(
                    false,
                    BasicSpellPieces.registry()
                        .resolve("psi:" + id)
                        .execute(null, input));
            }
        } finally {
            MinecraftForge.EVENT_BUS.unregister(tools);
            world.setBlockToAir(-1, 65, 3);
            world.setBlockToAir(-1, 64, 3);
            player.setPosition(0, 64, 0);
        }
    }

    private static SpellDocument toolSpell(String id, String x, String y, String z) {
        SpellDocument doc = new SpellDocument("native tool", new UUID(0, 114));
        doc.put(4, 4, piece("psi:" + id, "position", 4));
        doc.put(5, 4, piece("psi:operator_vector_construct", "x", 4, "y", 1, "z", 2));
        doc.put(6, 4, number(x));
        doc.put(5, 3, number(y));
        doc.put(5, 5, number(z));
        return doc;
    }

    public static final class ToolEvents {

        private final EntityPlayerMP player;
        private final ItemStack cad;
        int mode, calls;
        ItemStack hoe;

        ToolEvents(EntityPlayerMP player, ItemStack cad) {
            this.player = player;
            this.cad = cad;
        }

        private void handle(cpw.mods.fml.common.eventhandler.Event event, net.minecraft.world.World world, int x, int y,
            int z) {
            assertSame(cad, player.getHeldItem(), "tool callbacks retain the actual held CAD");
            assertSame(player.worldObj, world);
            assertEquals(-1, x, "negative fractional position is floored");
            assertEquals(3, z);
            assertTrue(y == 64 || y == 65);
            calls++;
            if (mode == 1) event.setCanceled(true);
            if (mode == 2) event.setResult(cpw.mods.fml.common.eventhandler.Event.Result.ALLOW);
        }

        @SubscribeEvent
        public void hoe(net.minecraftforge.event.entity.player.UseHoeEvent event) {
            if (event.entityPlayer != player) return;
            hoe = event.current;
            assertSame(net.minecraft.init.Items.iron_hoe, hoe.getItem());
            assertNotSame(cad, hoe);
            assertEquals(0, hoe.getItemDamage());
            handle(event, event.world, event.x, event.y, event.z);
        }

        @SubscribeEvent
        public void bone(net.minecraftforge.event.entity.player.BonemealEvent event) {
            if (event.entityPlayer == player) handle(event, event.world, event.x, event.y, event.z);
        }
    }

    private static void smelting(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events) {
        player.setPosition(0, 64, 0);
        player.worldObj.getChunkFromChunkCoords(0, 0);
        java.util.Map<ItemStack, ItemStack> recipes = net.minecraft.item.crafting.FurnaceRecipes.smelting()
            .getSmeltingList();
        ItemStack recipe = new ItemStack(net.minecraft.init.Items.stick, 1, 8123);
        ItemStack result = new ItemStack(net.minecraft.init.Items.paper, 2, 8124);
        result.setTagCompound(new NBTTagCompound());
        NBTTagCompound payload = new NBTTagCompound();
        payload.setString("value", "recipe");
        result.getTagCompound()
            .setTag("payload", payload);
        ItemStack input = recipe.copy();
        input.stackSize = 2;
        input.setTagCompound(new NBTTagCompound());
        input.getTagCompound()
            .setString("input", "ignored by native recipe matching");
        EntityItem target = new EntityItem(player.worldObj, 2, 64, 2, input);
        target.age = 100;
        target.delayBeforeCanPickup = 60;
        target.motionY = -1;
        EntityItem noRecipe = new EntityItem(
            player.worldObj,
            3,
            64,
            2,
            new ItemStack(net.minecraft.init.Items.stick, 1, 8122));
        PieceBehavior smelt = BasicSpellPieces.registry()
            .resolve("psi:trick_smelt_item");
        PieceBehavior nearby = BasicSpellPieces.registry()
            .resolve("psi:selector_nearby_smeltables");
        class Inputs implements PieceBehavior.Execution {

            Entity selected = noRecipe;
            boolean allowContext;

            public Object parameter(String name) {
                return name.endsWith("target") ? selected : null;
            }

            public SpellCastContext castContext() {
                assertTrue(allowContext, "no-recipe/error paths must not access the focal context");
                return new SpellCastContext(player);
            }

            public void debug(String message) {
                fail(message);
            }

            public void stop() {
                fail("unexpected stop");
            }
        }
        Inputs inputs = new Inputs();
        SmeltingSpawns spawns = new SmeltingSpawns();
        spawns.consumed = target;
        recipes.put(recipe, result);
        MinecraftForge.EVENT_BUS.register(spawns);
        try {
            assertNull(smelt.execute(null, inputs));
            assertEquals(1, noRecipe.getEntityItem().stackSize);
            EntityItem dead = new EntityItem(player.worldObj, 0, 64, 0, recipe.copy());
            dead.setDead();
            for (Entity invalid : new Entity[] { null, player, dead }) {
                inputs.selected = invalid;
                assertEquals(
                    SpellRuntimeException.NULL_TARGET,
                    assertThrows(SpellRuntimeException.class, () -> smelt.execute(null, inputs)).getMessage());
            }
            assertTrue(player.worldObj.spawnEntityInWorld(target));
            assertTrue(player.worldObj.spawnEntityInWorld(noRecipe));
            inputs.allowContext = true;
            assertSame(target, ((EntityListWrapper) nearby.execute(null, inputs)).get(0));
            input.setItemDamage(8125);
            assertEquals(0, ((EntityListWrapper) nearby.execute(null, inputs)).size());
            recipe.setItemDamage(32767);
            assertEquals(
                2,
                ((EntityListWrapper) nearby.execute(null, inputs)).size(),
                "native wildcard matches both metadata values");
            recipe.setItemDamage(8123);
            input.setItemDamage(8123);
            input.stackSize = 0;
            assertEquals(0, ((EntityListWrapper) nearby.execute(null, inputs)).size());
            input.stackSize = 2;
            result.stackSize = 0;
            assertEquals(0, ((EntityListWrapper) nearby.execute(null, inputs)).size());
            inputs.allowContext = false;
            inputs.selected = target;
            assertNull(smelt.execute(null, inputs));
            assertEquals(2, input.stackSize, "empty recipe output must not consume input");
            result.stackSize = 2;
            SpellDocument doc = new SpellDocument("smelting", new UUID(0, 112));
            doc.put(4, 4, piece("psi:trick_smelt_item", "target", 4));
            doc.put(5, 4, piece("psi:operator_list_index", "list", 4, "number", 2));
            doc.put(6, 4, piece("psi:selector_nearby_smeltables"));
            doc.put(5, 5, number("0"));
            ItemStack bullet = selected(cad);
            ItemSpellDrive.setSpell(bullet, doc);
            ISocketable.socketable(cad)
                .setBulletInSocket(1, bullet);
            events.cost = null;
            for (int remaining = 1; remaining >= 0; remaining--) {
                spawns.remaining = remaining;
                target.getDataWatcher()
                    .getChanged();
                data.state()
                    .availablePsi(1000);
                assertTrue(
                    ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                        .isPresent());
                assertEquals(
                    80,
                    events.postContext.cspell.metadata()
                        .potency());
                assertEquals(
                    240,
                    events.postContext.cspell.metadata()
                        .cost());
                assertEquals(
                    1,
                    events.postContext.cspell.metadata()
                        .projection());
                deduction(channel, 1000, 658, 40);
                assertNull(channel.readOutbound());
                assertSame(input, target.getEntityItem());
                assertEquals(remaining, input.stackSize);
                assertEquals(remaining == 0, target.isDead);
                assertEquals(2 - remaining, spawns.outputs.size());
                EntityItem output = spawns.outputs.get(spawns.outputs.size() - 1);
                assertTrue(player.worldObj.loadedEntityList.contains(output));
                assertSame(player.worldObj, output.worldObj);
                assertEquals(target.posX, output.posX);
                assertEquals(target.posY, output.posY);
                assertEquals(target.posZ, output.posZ);
                assertEquals(0, output.age);
                assertEquals(0, output.delayBeforeCanPickup);
                assertEquals((double) 0.2F, output.motionY);
                ItemStack made = output.getEntityItem();
                assertNotSame(result, made);
                assertEquals(2, made.stackSize);
                assertEquals(8124, made.getItemDamage());
                assertEquals(result.getTagCompound(), made.getTagCompound());
                made.getTagCompound()
                    .getCompoundTag("payload")
                    .setString("value", "output");
                assertEquals("recipe", payload.getString("value"), "recipe NBT is deeply copied");
            }
            assertEquals(
                "ignored by native recipe matching",
                input.getTagCompound()
                    .getString("input"));
            class ImmuneItem extends EntityItem implements vazkii.psi.api.spell.ISpellImmune {

                ImmuneItem() {
                    super(player.worldObj, 80, 64, 0, recipe.copy());
                }

                public boolean isImmune() {
                    return true;
                }
            }
            EntityItem far = new ImmuneItem();
            player.worldObj.getChunkFromChunkCoords(5, 0);
            inputs.selected = far;
            inputs.allowContext = true;
            spawns.consumed = far;
            spawns.remaining = 0;
            spawns.cancel = true;
            assertNull(smelt.execute(null, inputs));
            assertEquals(0, far.getEntityItem().stackSize);
            assertTrue(far.isDead);
            assertEquals(3, spawns.outputs.size(), "far immune item reaches native spawn event");
            assertFalse(
                player.worldObj.loadedEntityList.contains(spawns.outputs.get(2)),
                "canceled spawn is not forced or refunded");
        } finally {
            recipes.remove(recipe);
            MinecraftForge.EVENT_BUS.unregister(spawns);
            player.worldObj.removeEntity(target);
            player.worldObj.removeEntity(noRecipe);
            for (EntityItem output : spawns.outputs) player.worldObj.removeEntity(output);
        }
    }

    public static final class SmeltingSpawns {

        final java.util.List<EntityItem> outputs = new java.util.ArrayList<>();
        EntityItem consumed;
        int remaining;
        boolean cancel;

        @SubscribeEvent
        public void join(net.minecraftforge.event.entity.EntityJoinWorldEvent event) {
            if (!(event.entity instanceof EntityItem)) return;
            EntityItem item = (EntityItem) event.entity;
            if (item.getEntityItem()
                .getItem() != net.minecraft.init.Items.paper) return;
            assertEquals(remaining, consumed.getEntityItem().stackSize, "input changes before the spawn event");
            assertEquals(remaining == 0, consumed.isDead);
            assertTrue(
                consumed.getDataWatcher()
                    .hasChanges(),
                "input stack update marks the watcher");
            outputs.add(item);
            if (cancel) event.setCanceled(true);
        }
    }

    private static void entityTricks(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events) {
        class Target extends EntityItem implements vazkii.psi.api.spell.ISpellImmune {

            boolean immune;

            Target() {
                super(player.worldObj);
                setEntityItemStack(new ItemStack(net.minecraft.init.Items.stick));
            }

            public boolean isImmune() {
                return immune;
            }
        }
        Target near = new Target(), other = new Target();
        near.setEntityId(110000);
        other.setEntityId(110001);
        near.setPosition(0, 64, 0);
        player.setPosition(1, 64, 0);
        events.cost = null;
        for (String speed : new String[] { "1", "-1" }) {
            near.motionX = near.motionY = near.motionZ = 0;
            near.velocityChanged = false;
            SpellDocument doc = new SpellDocument("exodus", new UUID(0, 109));
            doc.put(4, 4, piece("psi:trick_mass_exodus", "target", 4, "position", 1, "speed", 2));
            doc.put(5, 4, piece("psi:operator_list_add", "target", 4));
            doc.put(6, 4, piece("psi:selector_focal_point"));
            doc.put(4, 3, piece("psi:operator_vector_construct", "x", 1, "y", 3));
            doc.put(4, 2, number("1"));
            doc.put(3, 3, number("64"));
            doc.put(4, 5, number(speed));
            ItemStack bullet = selected(cad);
            ItemSpellDrive.setSpell(bullet, doc);
            ISocketable.socketable(cad)
                .setBulletInSocket(1, bullet);
            data.state()
                .availablePsi(1000);
            assertTrue(
                ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, ctx -> ctx.focalPoint = near)
                    .isPresent());
            deduction(channel, 1000, 858, 40);
            assertNull(channel.readOutbound());
            assertEquals(0D, near.motionX);
            cpw.mods.fml.common.FMLCommonHandler.instance()
                .onPreWorldTick(player.worldObj);
            assertEquals(0D, near.motionX);
            cpw.mods.fml.common.FMLCommonHandler.instance()
                .onPostWorldTick(player.worldObj);
            assertEquals(speed.equals("1") ? 0.3 : -0.3, near.motionX, 1e-12);
            cpw.mods.fml.common.FMLCommonHandler.instance()
                .onPostWorldTick(player.worldObj);
            assertEquals(speed.equals("1") ? 0.3 : -0.3, near.motionX, 1e-12, "apply once on END");
        }
        player.setPosition(0, 64, 0);
        class Inputs implements PieceBehavior.Execution {

            Object target;
            vazkii.psi.api.internal.Vector3 position;
            Number value = 1D;
            final java.util.List<String> reads = new java.util.ArrayList<>();

            public Object parameter(String name) {
                reads.add(name);
                if (name.endsWith("target")) return target;
                if (name.endsWith("position")) return position;
                return value;
            }

            public SpellCastContext castContext() {
                return new SpellCastContext(player);
            }

            public void debug(String message) {
                fail(message);
            }

            public void stop() {
                fail("unexpected stop");
            }
        }
        Inputs inputs = new Inputs();
        PieceBehavior exodus = BasicSpellPieces.registry()
            .resolve("psi:trick_mass_exodus");
        inputs.position = new vazkii.psi.api.internal.Vector3(0, 64, 0);
        near.setPosition(-1, 64, 0);
        other.setPosition(1, 64, 0);
        near.motionX = other.motionX = 0;
        inputs.target = EntityListWrapper.make(java.util.Arrays.asList(near, other));
        exodus.execute(null, inputs);
        assertEquals(
            java.util.Arrays.asList("psi.spellparam.target", "psi.spellparam.position", "psi.spellparam.speed"),
            inputs.reads);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .onPostWorldTick(player.worldObj);
        assertEquals(0.3, near.motionX, 1e-12);
        assertEquals(-0.3, other.motionX, 1e-12, "direction is recalculated for each entity");
        assertEquals(0D, inputs.position.x, "copy the position input");
        inputs.position.x = 1000;
        near.motionX = other.motionX = 0;
        other.setPosition(40, 64, 0);
        inputs.target = EntityListWrapper.make(java.util.Arrays.asList(near, near, other));
        assertEquals(
            SpellRuntimeException.OUTSIDE_RADIUS,
            assertThrows(SpellRuntimeException.class, () -> exodus.execute(null, inputs)).getMessage());
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .onPostWorldTick(player.worldObj);
        assertEquals(0.6, near.motionX, 1e-12, "duplicates survive later failure; position itself has no radius limit");
        assertEquals(0D, other.motionX);
        inputs.target = EntityListWrapper.EMPTY;
        inputs.position = null;
        inputs.reads.clear();
        exodus.execute(null, inputs);
        assertEquals(3, inputs.reads.size(), "empty list still reads position/speed without dereferencing position");

        SpellDocument igniteDoc = new SpellDocument("ignite", new UUID(0, 110));
        igniteDoc.put(4, 4, piece("psi:trick_ignite", "target", 4, "time", 2));
        igniteDoc.put(5, 4, piece("psi:selector_focal_point"));
        igniteDoc.put(4, 5, number("1"));
        ItemStack bullet = selected(cad);
        ItemSpellDrive.setSpell(bullet, igniteDoc);
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        data.state()
            .availablePsi(1000);
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, ctx -> ctx.focalPoint = near)
                .isPresent());
        deduction(channel, 1000, 908, 40);
        assertEquals(20, fireTicks(near));
        assertNull(channel.readOutbound(), "native fire state uses vanilla tracking");
        PieceBehavior ignite = BasicSpellPieces.registry()
            .resolve("psi:trick_ignite");
        inputs.target = near;
        inputs.value = 2D;
        near.extinguish();
        ignite.execute(null, inputs);
        assertEquals(40, fireTicks(near));
        near.setFire(8);
        ignite.execute(null, inputs);
        assertEquals(160, fireTicks(near), "cannot shorten existing burning");
        inputs.value = 10D;
        ignite.execute(null, inputs);
        assertEquals(200, fireTicks(near));
        near.setPosition(80, 64, 0);
        near.extinguish();
        inputs.value = 2D;
        ignite.execute(null, inputs);
        assertEquals(40, fireTicks(near), "Ignite deliberately has no radius gate");
        near.immune = true;
        inputs.reads.clear();
        assertEquals(
            SpellRuntimeException.IMMUNE_TARGET,
            assertThrows(SpellRuntimeException.class, () -> ignite.execute(null, inputs)).getMessage());
        assertEquals(java.util.Arrays.asList("psi.spellparam.target", "psi.spellparam.time"), inputs.reads);
        assertEquals(40, fireTicks(near));
        near.immune = false;
        near.onEntityUpdate();
        assertTrue(
            (near.getDataWatcher()
                .getWatchableObjectByte(0) & 1) != 0,
            "vanilla update exposes burning to tracking");
        inputs.target = null;
        assertEquals(
            SpellRuntimeException.NULL_TARGET,
            assertThrows(SpellRuntimeException.class, () -> ignite.execute(null, inputs)).getMessage());
        ItemStack previousBoots = player.inventory.armorInventory[0];
        try {
            ItemStack boots = new ItemStack(net.minecraft.init.Items.iron_boots);
            boots.addEnchantment(net.minecraft.enchantment.Enchantment.fireProtection, 4);
            player.inventory.armorInventory[0] = boots;
            player.extinguish();
            inputs.target = player;
            ignite.execute(null, inputs);
            assertEquals(16, fireTicks(player), "native Fire Protection IV subtracts60% from40ticks");
        } finally {
            player.inventory.armorInventory[0] = previousBoots;
            player.extinguish();
        }
    }

    private static int fireTicks(Entity entity) {
        NBTTagCompound tag = new NBTTagCompound();
        entity.writeToNBT(tag);
        return tag.getShort("Fire");
    }

    private static void blink(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad, EmbeddedChannel channel,
        Events events) {
        events.cost = null;
        player.setPosition(0, 64, 0);
        player.rotationYaw = player.rotationPitch = 0;
        player.rotationYawHead = 90;
        player.motionX = 0.25;
        player.motionY = -0.5;
        player.motionZ = 0.75;
        player.fallDistance = 7;
        player.isAirBorne = player.velocityChanged = false;
        for (boolean mass : new boolean[] { false, true }) {
            for (String distance : new String[] { "1", "0" }) {
                ItemStack bullet = selected(cad);
                ItemSpellDrive.setSpell(bullet, blinkSpell(mass, distance));
                ISocketable.socketable(cad)
                    .setBulletInSocket(1, bullet);
                data.state()
                    .availablePsi(1000);
                data.state()
                    .regenCooldown(11);
                double z = player.posZ;
                assertTrue(
                    ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                        .isPresent());
                boolean zero = distance.equals("0");
                int paid = zero ? 0 : mass ? 142 : 57;
                assertEquals(z + (zero ? 0 : 1), player.posZ);
                assertEquals(0D, player.posX, "body yaw, not head yaw");
                assertEquals(player.posZ, (player.boundingBox.minZ + player.boundingBox.maxZ) / 2);
                assertEquals(
                    1000 - paid,
                    data.state()
                        .availablePsi());
                assertEquals(
                    zero ? 11 : 40,
                    data.state()
                        .regenCooldown());
                if (!zero) deduction(channel, 1000, 1000 - paid, 40);
                blinkPacket(channel, 0, 0, zero ? 0 : 1, true);
                assertNull(channel.readOutbound(), "immediate owner delta without S08 or deferred flush");
            }
        }
        assertEquals(0.25, player.motionX);
        assertEquals(-0.5, player.motionY);
        assertEquals(0.75, player.motionZ);
        assertEquals(7F, player.fallDistance);
        assertFalse(player.isAirBorne);
        assertFalse(player.velocityChanged);

        SpellCastContext context = new SpellCastContext(player);
        EntityItem near = new EntityItem(player.worldObj), outside = new EntityItem(player.worldObj);
        near.setEntityId(100000);
        outside.setEntityId(100001);
        near.setPosition(0, 64, 0);
        outside.setPosition(40, 64, 0);
        near.rotationYaw = outside.rotationYaw = 0;
        near.rotationPitch = 90;
        BlinkSpellPieces.blink(context, near, 1);
        assertEquals(64D, near.posY, "noncaster cannot move down");
        BlinkSpellPieces.blink(context, near, -1);
        assertEquals(65D, near.posY, "clamp follows signed multiplication");
        near.setEntityId(player.getEntityId());
        BlinkSpellPieces.blink(context, near, 1);
        assertEquals(64D, near.posY, "vertical rule uses equals, not identity");
        near.setEntityId(100000);
        near.rotationPitch = 0;
        near.setPosition(0, 64, 0);
        player.setPosition(0, 64, 0);
        PieceBehavior group = BasicSpellPieces.registry()
            .resolve("psi:trick_mass_blink");
        class Inputs implements PieceBehavior.Execution {

            Object target;
            int distanceReads;

            public Object parameter(String name) {
                if (name.endsWith("target")) return target;
                distanceReads++;
                return 1D;
            }

            public SpellCastContext castContext() {
                return context;
            }

            public void debug(String message) {
                fail(message);
            }

            public void stop() {
                fail("unexpected stop");
            }
        }
        Inputs inputs = new Inputs();
        inputs.target = EntityListWrapper.make(java.util.Arrays.asList(near, near, outside));
        assertThrows(SpellRuntimeException.class, () -> group.execute(null, inputs));
        assertEquals(2D, near.posZ, "ordered duplicates persist before a later failure");
        assertEquals(0D, outside.posZ);
        near.setPosition(0, 64, 31.5);
        inputs.target = EntityListWrapper.make(java.util.Arrays.asList(near, near));
        assertThrows(SpellRuntimeException.class, () -> group.execute(null, inputs));
        assertEquals(32.5, near.posZ, "recheck radius after each move; destination may leave radius");
        assertThrows(SpellRuntimeException.class, () -> BlinkSpellPieces.blink(context, null, 1));

        vazkii.psi.common.CommonProxy previous = Psi.proxy;
        double[] predicted = { 0, 0 };
        Psi.proxy = new vazkii.psi.common.CommonProxy() {

            public void recordPredictedBlink(double x, double y, double z) {
                predicted[0] += z;
                predicted[1]++;
            }
        };
        player.worldObj.isRemote = true;
        try {
            for (boolean mass : new boolean[] { false, true }) {
                data.state()
                    .availablePsi(1000);
                ItemStack bullet = selected(cad);
                ItemSpellDrive.setSpell(bullet, blinkSpell(mass, "1"));
                ISocketable.socketable(cad)
                    .setBulletInSocket(1, bullet);
                cad.getItem()
                    .onItemRightClick(cad, player.worldObj, player);
                assertEquals(
                    mass ? 858 : 943,
                    data.state()
                        .availablePsi());
            }
            assertEquals(2D, player.posZ);
            assertEquals(2D, predicted[0]);
            assertNull(channel.readOutbound());
            inputs.target = EntityListWrapper.make(java.util.Arrays.asList(player, player, near));
            ((IClientPredictable) group).executePrediction(null, inputs);
            assertEquals(3D, player.posZ, "only first caster identity is predicted");
            int reads = inputs.distanceReads;
            inputs.target = EntityListWrapper.make(java.util.Arrays.asList(near, outside));
            ((IClientPredictable) group).executePrediction(null, inputs);
            assertEquals(reads, inputs.distanceReads, "prediction must read distance lazily");
            BlinkSpellPieces.blink(context, player, 0);
            assertEquals(4D, predicted[1], "zero delta still records a prediction");
            BlinkSpellPieces.blink(new SpellCastContext(player, near, 0), player, 1);
            assertEquals(4D, player.posZ, "noncaster focal point does not cancel the move");
            assertEquals(4D, predicted[1], "different focal point is not prediction eligible");
            blinkPacket(channel, 0, 0, 1, false); // Controlled client MP still takes Source's else-if MP branch.
            assertNull(channel.readOutbound());
        } finally {
            player.worldObj.isRemote = false;
            Psi.proxy = previous;
        }
    }

    private static SpellDocument blinkSpell(boolean mass, String distance) {
        SpellDocument doc = new SpellDocument("blink", new UUID(0, 105));
        doc.put(4, 4, piece(mass ? "psi:trick_mass_blink" : "psi:trick_blink", "target", 4, "distance", 1));
        doc.put(5, 4, piece(mass ? "psi:operator_list_add" : "psi:selector_caster", "target", 4));
        if (mass) doc.put(6, 4, piece("psi:selector_caster"));
        doc.put(4, 3, number(distance));
        return doc;
    }

    private static void blinkPacket(EmbeddedChannel channel, double x, double y, double z, boolean eligible) {
        FMLProxyPacket packet = assertInstanceOf(FMLProxyPacket.class, channel.readOutbound());
        try {
            io.netty.buffer.ByteBuf wire = packet.payload();
            assertEquals(5, wire.readUnsignedByte());
            assertEquals(25, wire.readableBytes(), "three doubles and boolean, no entity ID");
            assertEquals(x, wire.readDouble(), 0D);
            assertEquals(y, wire.readDouble(), 0D);
            assertEquals(z, wire.readDouble(), 0D);
            assertEquals(eligible, wire.readBoolean());
        } finally {
            packet.payload()
                .release();
        }
    }

    private static void clientMotion(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events) {
        vazkii.psi.common.CommonProxy previous = Psi.proxy;
        double[] recorded = { 0 };
        Psi.proxy = new vazkii.psi.common.CommonProxy() {

            public void recordPredictedMotion(double x, double y, double z) {
                recorded[0] += y;
            }
        };
        player.worldObj.isRemote = true;
        player.motionX = player.motionY = player.motionZ = 0;
        events.cost = null;
        try {
            int pre = events.pre, post = events.post;
            for (int cast = 0; cast < 2; cast++) {
                data.state()
                    .availablePsi(1000);
                ItemStack bullet = selected(cad);
                ItemSpellDrive.setSpell(bullet, motionSpell());
                ISocketable.socketable(cad)
                    .setBulletInSocket(1, bullet);
                cad.getItem()
                    .onItemRightClick(cad, player.worldObj, player);
                assertEquals(
                    876,
                    data.state()
                        .availablePsi()); // 87 / 70% = 124, source truncation.
            }
            assertEquals(pre + 2, events.pre);
            assertEquals(post + 2, events.post);
            assertEquals(0.6, player.motionY, 1e-12);
            assertEquals(0.6, recorded[0], 1e-12);
            assertNull(channel.readOutbound(), "prediction neither dispatches server effects nor sends owner packets");
            for (String control : new String[] { "trick_debug", "trick_delay", "trick_evaluate", "trick_die" }) {
                SpellDocument doc = motionSpell();
                doc.put(0, 0, piece("psi:" + control, control.equals("trick_delay") ? "time" : "target", 4));
                doc.put(1, 0, number(control.equals("trick_die") ? "0" : "1"));
                SpellContext context = new SpellContext().setPlayer(player)
                    .setSpell(doc);
                assertTrue(context.isValid());
                context.safePredict();
                assertEquals(0.6, player.motionY, 1e-12, control);
            }
            SpellDocument doc = motionSpell();
            doc.put(0, 0, piece("psi:trick_save_vector", "number", 4, "target", 2));
            doc.put(1, 0, number("1"));
            doc.put(0, 1, piece("psi:operator_vector_construct"));
            ((vazkii.psi.api.cad.ICAD) cad.getItem())
                .setStoredVector(cad, 0, new vazkii.psi.api.internal.Vector3(9, 9, 9));
            SpellContext context = new SpellContext().setPlayer(player)
                .setSpell(doc);
            assertTrue(context.isValid());
            context.safePredict();
            assertEquals(0D, ((vazkii.psi.api.cad.ICAD) cad.getItem()).getStoredVector(cad, 0).x);
            assertEquals(0.9, player.motionY, 1e-12, "Save Vector opts in and permits later motion");
            doc = motionSpell();
            doc.put(4, 3, piece("psi:operator_vector_divide", "vector1", 3, "number2", 4));
            doc.put(3, 3, piece("psi:operator_vector_construct"));
            doc.put(5, 3, number("0"));
            doc.put(4, 2, piece("psi:error_catch", "target", 2, "fallback", 4));
            doc.put(5, 2, piece("psi:operator_vector_construct", "y", 1));
            doc.put(5, 1, number("1"));
            context = new SpellContext().setPlayer(player)
                .setSpell(doc);
            assertTrue(context.isValid());
            context.safePredict();
            context.safePredict();
            assertEquals(1.5, player.motionY, 1e-12, "catcher replacement and fresh prediction state");
            assertNull(channel.readOutbound());
            NBTTagCompound beforeBarrier = (NBTTagCompound) cad.getTagCompound()
                .copy();
            vazkii.psi.api.cad.ICAD api = (vazkii.psi.api.cad.ICAD) cad.getItem();
            api.setCADComponent(cad, component("cad_assembly_psimetal"));
            api.setCADComponent(cad, component("cad_core_overclocked"));
            api.setCADComponent(cad, component("cad_socket_large"));
            try {
                for (String trick : new String[] { "trick_mass_exodus", "trick_ignite", "trick_smelt_item",
                    "trick_overgrow", "trick_till", "trick_explode", "trick_smelt_block", "trick_break_block",
                    "trick_break_in_sequence", "trick_smelt_block_sequence", "trick_till_sequence", "trick_place_block",
                    "trick_place_in_sequence", "trick_switch_target_slot", "trick_change_slot", "trick_conjure_block",
                    "trick_conjure_light", "trick_conjure_block_sequence" }) {
                    boolean exodus = trick.equals("trick_mass_exodus");
                    boolean smeltItem = trick.equals("trick_smelt_item");
                    SpellDocument barrier = motionSpell();
                    barrier.put(0, 2, piece("psi:" + trick, "target", 4, exodus ? "speed" : "time", 2, "position", 1));
                    barrier
                        .put(1, 2, piece(exodus ? "psi:operator_list_add" : "psi:selector_focal_point", "target", 4));
                    if (exodus) {
                        barrier.put(2, 2, piece("psi:selector_caster"));
                        barrier.put(0, 1, piece("psi:operator_vector_construct"));
                    }
                    barrier.put(0, 3, number("1"));
                    if (trick.equals("trick_overgrow") || trick.equals("trick_till")
                        || trick.equals("trick_explode")
                        || trick.equals("trick_smelt_block")
                        || trick.equals("trick_break_block")
                        || trick.equals("trick_break_in_sequence")
                        || trick.equals("trick_smelt_block_sequence")
                        || trick.equals("trick_till_sequence")
                        || trick.equals("trick_place_block")
                        || trick.equals("trick_place_in_sequence")
                        || trick.equals("trick_conjure_block")
                        || trick.equals("trick_conjure_light")
                        || trick.equals("trick_conjure_block_sequence")) {
                        barrier.put(0, 2, piece("psi:" + trick, "position", 4));
                        barrier.put(1, 2, piece("psi:operator_vector_construct", "y", 1));
                        barrier.put(1, 1, number("64"));
                        if (trick.equals("trick_explode")) {
                            barrier.put(0, 2, piece("psi:" + trick, "position", 4, "power", 2));
                        }
                        if (trick.equals("trick_break_in_sequence") || trick.equals("trick_smelt_block_sequence")
                            || trick.equals("trick_till_sequence")
                            || trick.equals("trick_place_in_sequence")
                            || trick.equals("trick_conjure_block_sequence")) {
                            barrier.put(0, 2, piece("psi:" + trick, "position", 4, "target", 1, "max", 2));
                            barrier.put(0, 1, piece("psi:operator_vector_construct"));
                        }
                    }
                    if (trick.equals("trick_switch_target_slot")) barrier.put(0, 2, piece("psi:" + trick));
                    if (trick.equals("trick_change_slot")) barrier.put(0, 2, piece("psi:" + trick, "slot", 2));
                    ItemStack bullet = selected(cad);
                    ItemSpellDrive.setSpell(bullet, barrier);
                    ISocketable.socketable(cad)
                        .setBulletInSocket(1, bullet);
                    data.state()
                        .availablePsi(1000);
                    int beforePost = events.post;
                    EntityItem clientInput = new EntityItem(
                        player.worldObj,
                        player.posX,
                        player.posY,
                        player.posZ,
                        new ItemStack(net.minecraft.init.Blocks.iron_ore));
                    if (smeltItem) {
                        assertTrue(
                            ItemCAD
                                .cast(
                                    player.worldObj,
                                    player,
                                    data,
                                    selected(cad),
                                    cad,
                                    1,
                                    0,
                                    0,
                                    ctx -> ctx.focalPoint = clientInput)
                                .isPresent());
                        assertEquals(1, clientInput.getEntityItem().stackSize);
                        assertFalse(clientInput.isDead);
                    } else {
                        cad.getItem()
                            .onItemRightClick(cad, player.worldObj, player);
                    }
                    assertEquals(beforePost + 1, events.post, "barrier spell was admitted and cast");
                    assertEquals(1.5, player.motionY, 1e-12, "nonpredictable trick also stops later motion");
                    assertEquals(1.5, recorded[0], 1e-12);
                    assertEquals(0, fireTicks(player));
                    assertNull(channel.readOutbound());
                }
            } finally {
                cad.setTagCompound(beforeBarrier);
            }
        } finally {
            player.worldObj.isRemote = false;
            Psi.proxy = previous;
        }
    }

    static SpellDocument motionSpell() {
        SpellDocument doc = new SpellDocument("motion", new UUID(0, 104));
        doc.put(4, 4, piece("psi:trick_add_motion", "target", 4, "direction", 1, "speed", 2));
        doc.put(5, 4, piece("psi:selector_caster"));
        doc.put(4, 3, piece("psi:operator_vector_construct", "y", 1));
        doc.put(4, 2, number("1"));
        doc.put(4, 5, number("1"));
        return doc;
    }

    private static PieceDocument number(String value) {
        NBTTagCompound tag = piece("psi:constant_number").data();
        tag.setString("constantValue", value);
        return new PieceDocument(tag);
    }

    // Cancel and each literal guard must leave energy, cooldown, magazine, execution and post event unchanged.
    private static void denied(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad, EmbeddedChannel channel,
        Events events) throws Exception {
        events.cancel = true;
        NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
            .copy();
        NBTTagCompound energy = data.state()
            .write();
        assertFalse(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        assertEquals(1, events.pre, "cancellation must be offered to Forge before execution");
        translated(channel, "psimisc.canceled_spell");
        assertNull(channel.readOutbound());
        assertEquals(
            energy,
            data.state()
                .write());
        assertEquals(before, cad.getTagCompound());
        assertEquals(0, events.post);
        events.cancel = false;

        player.inventory.setInventorySlotContents(20, ItemCAD.makeCAD());
        assertSame(
            cad,
            cad.getItem()
                .onItemRightClick(cad, player.worldObj, player));
        translated(channel, "psimisc.multiple_cads");
        player.inventory.setInventorySlotContents(20, null);
        // Client admission still rejects an overflowed player without events/payment.
        data.state()
            .overflowed(true);
        player.worldObj.isRemote = true;
        cad.getItem()
            .onItemRightClick(cad, player.worldObj, player);
        player.worldObj.isRemote = false;
        data.state()
            .overflowed(true);
        assertFalse(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        data.state()
            .overflowed(false);
        data.state()
            .availablePsi(0);
        assertFalse(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        data.state()
            .availablePsi(1000);
        ItemStack bullet = selected(cad);
        ISocketable.socketable(cad)
            .setBulletInSocket(1, null);
        cad.getItem()
            .onItemRightClick(cad, player.worldObj, player);
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        events.weak = true;
        assertFalse(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        translated(channel, "psimisc.weak_cad");
        events.weak = false;
        // FakePlayer obtains its server from FML, unlike the other native MP constructors.
        cpw.mods.fml.common.FMLCommonHandler common = cpw.mods.fml.common.FMLCommonHandler.instance();
        java.lang.reflect.Field delegateField = common.getClass()
            .getDeclaredField("sidedDelegate");
        delegateField.setAccessible(true);
        Object previousDelegate = delegateField.get(common);
        cpw.mods.fml.server.FMLServerHandler handler = cpw.mods.fml.server.FMLServerHandler.instance();
        java.lang.reflect.Field serverField = handler.getClass()
            .getDeclaredField("server");
        serverField.setAccessible(true);
        Object previousServer = serverField.get(handler);
        FakePlayer fake;
        try {
            delegateField.set(common, handler);
            serverField.set(handler, player.mcServer);
            fake = new FakePlayer(
                (net.minecraft.world.WorldServer) player.worldObj,
                new GameProfile(UUID.randomUUID(), "automation"));
        } finally {
            serverField.set(handler, previousServer);
            delegateField.set(common, previousDelegate);
        }
        assertFalse(
            ItemCAD.cast(player.worldObj, fake, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        EntityPlayerMP named = new EntityPlayerMP(
            player.mcServer,
            (net.minecraft.world.WorldServer) player.worldObj,
            new GameProfile(UUID.randomUUID(), "[robot]"),
            new net.minecraft.server.management.ItemInWorldManager(player.worldObj));
        assertFalse(
            ItemCAD.cast(player.worldObj, named, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        assertFalse(
            ItemCAD.isTruePlayer(
                new EntityPlayerMP(
                    player.mcServer,
                    (net.minecraft.world.WorldServer) player.worldObj,
                    new GameProfile(UUID.randomUUID(), "ComputerCraft"),
                    new net.minecraft.server.management.ItemInWorldManager(player.worldObj))));
        assertEquals(1, events.pre);
        assertEquals(0, events.post);
        assertEquals(
            energy,
            data.state()
                .write());
        assertEquals(before, cad.getTagCompound());
        assertNull(channel.readOutbound());
    }

    // Runtime failure must retain payment/post event, suppression must remove only its error chat; invalid compile is
    // free.
    private static void errors(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad, EmbeddedChannel channel,
        Events events) throws Exception {
        ItemStack bullet = selected(cad);
        ItemSpellDrive.setSpell(bullet, divisionByZero());
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent(),
            "a handled runtime error retains the cast result");
        deduction(channel, 1000, 875, 40);
        renderedSpellError(player, FeedbackPackets.spellError(channel, "psi.spellerror.dividebyzero", 6, 5));
        assertEquals(
            875,
            data.state()
                .availablePsi());
        assertEquals(
            40,
            data.state()
                .regenCooldown());
        assertEquals(1, events.post);
        assertNull(channel.readOutbound());
        assertTrue(
            ItemCAD
                .cast(
                    player.worldObj,
                    player,
                    data,
                    selected(cad),
                    cad,
                    1,
                    0,
                    0,
                    ctx -> ctx.cspell.metadata().errorsSuppressed = true)
                .isPresent());
        deduction(channel, 875, 750, 40);
        assertEquals(
            750,
            data.state()
                .availablePsi());
        assertEquals(2, events.post);
        assertNull(channel.readOutbound(), "suppression removes runtime error feedback");
        ItemSpellDrive.setSpell(bullet, new SpellDocument("invalid", new UUID(0, 11)));
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        assertFalse(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        assertEquals(
            750,
            data.state()
                .availablePsi());
        assertEquals(2, events.pre);
        assertEquals(2, events.post);
        assertNull(channel.readOutbound());

        // Missing translations or argument-taking templates must fail on the actual zero-argument runtime message.
        ItemSpellDrive.setSpell(bullet, constantDebug("NaN"));
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        deduction(channel, 750, 625, 40);
        readableNonFinite(player, channel);
        assertEquals(
            625,
            data.state()
                .availablePsi());
        assertEquals(
            40,
            data.state()
                .regenCooldown());
        assertEquals(3, events.post);
        assertEquals(625, events.postEnergy);
        assertEquals(40, events.postCooldown);
        assertNull(channel.readOutbound());

        ItemSpellDrive.setSpell(bullet, constantDebug("1e309"));
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        deduction(channel, 625, 500, 40);
        readableNonFinite(player, channel);
        assertEquals(
            500,
            data.state()
                .availablePsi());
        assertEquals(4, events.post);
        assertEquals(500, events.postEnergy);
        assertTrue(
            ItemCAD
                .cast(
                    player.worldObj,
                    player,
                    data,
                    selected(cad),
                    cad,
                    1,
                    0,
                    0,
                    ctx -> ctx.cspell.metadata().errorsSuppressed = true)
                .isPresent());
        deduction(channel, 500, 375, 40);
        assertEquals(
            375,
            data.state()
                .availablePsi());
        assertEquals(
            40,
            data.state()
                .regenCooldown());
        assertEquals(5, events.pre);
        assertEquals(5, events.post);
        assertEquals(375, events.postEnergy);
        assertEquals(40, events.postCooldown);
        assertNull(channel.readOutbound(), "suppression also removes non-finite number feedback");
    }

    public static final class Events {

        final EntityPlayerMP player;
        final PsiPlayerProperties data;
        final ItemStack cad;
        int pre, post, postEnergy, postCooldown;
        Integer cost = 125;
        boolean cancel, weak;
        SpellDocument replacement, postSpell;
        SpellContext context, postContext;
        java.util.function.Consumer<BlockEvent.PlaceEvent> place;

        Events(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad) {
            this.player = player;
            this.data = data;
            this.cad = cad;
        }

        @SubscribeEvent
        public void before(PreSpellCastEvent event) {
            pre++;
            assertSame(player, event.getPlayer());
            assertSame(data, event.getPlayerData());
            assertSame(cad, event.getCad());
            if (cost != null) event.setCost(cost);
            event.setCooldown(40);
            event.setSound(0);
            if (context != null) event.setContext(context);
            if (replacement != null) event.setSpell(replacement);
            if (cancel) event.setCanceled(true);
        }

        @SubscribeEvent
        public void after(SpellCastEvent event) {
            post++;
            postEnergy = data.state()
                .availablePsi();
            postCooldown = data.state()
                .regenCooldown();
            postSpell = event.spell;
            postContext = event.context;
        }

        @SubscribeEvent
        public void placing(BlockEvent.PlaceEvent event) {
            if (place != null) place.accept(event);
        }

        @SubscribeEvent
        public void stat(CADStatEvent event) {
            if (weak && event.getCad() == cad && event.getStat() == EnumCADStat.COMPLEXITY) event.setStatValue(0);
        }
    }

    private static ItemStack component(String id) {
        return new ItemStack(ModCADComponents.get(id));
    }

    private static ItemStack selected(ItemStack cad) {
        return ISocketable.socketable(cad)
            .getSelectedBullet();
    }

    private static void deduction(EmbeddedChannel channel, int previous, int current, int cooldown) {
        Object wire = channel.readOutbound();
        assertInstanceOf(FMLProxyPacket.class, wire, "payment must reach owner before execution chat");
        FMLProxyPacket packet = (FMLProxyPacket) wire;
        try {
            assertEquals(
                1,
                packet.payload()
                    .readUnsignedByte());
            assertEquals(
                previous,
                packet.payload()
                    .readInt());
            assertEquals(
                current,
                packet.payload()
                    .readInt());
            assertEquals(
                cooldown,
                packet.payload()
                    .readInt());
            assertFalse(
                packet.payload()
                    .readBoolean());
            assertEquals(
                0,
                packet.payload()
                    .readableBytes());
        } finally {
            packet.payload()
                .release();
        }
    }

    private static void chat(EmbeddedChannel channel, String text) {
        Object wire = channel.readOutbound();
        assertInstanceOf(S02PacketChat.class, wire);
        assertEquals(
            text,
            ((S02PacketChat) wire).func_148915_c()
                .getUnformattedText());
    }

    private static void translated(EmbeddedChannel channel, String key) {
        Object wire = channel.readOutbound();
        assertInstanceOf(S02PacketChat.class, wire);
        net.minecraft.util.IChatComponent message = ((S02PacketChat) wire).func_148915_c();
        assertInstanceOf(ChatComponentTranslation.class, message);
        assertEquals(key, ((ChatComponentTranslation) message).getKey());
        assertEquals(
            EnumChatFormatting.RED,
            message.getChatStyle()
                .getColor());
    }

    private static ChatComponentTranslation renderedSpellError(EntityPlayerMP player, MessageSpellError error) {
        List<IChatComponent> chat = new ArrayList<>();
        EntityPlayer recipient = PlayerFixture.player(player.worldObj, "feedback", chat::add);
        ClientAuxiliaryInbox inbox = new ClientAuxiliaryInbox();
        inbox.connected(player.playerNetServerHandler);
        inbox.enqueue(player.playerNetServerHandler, error);
        inbox.drain(player.playerNetServerHandler, recipient);
        assertEquals(1, chat.size());
        ChatComponentTranslation message = assertInstanceOf(ChatComponentTranslation.class, chat.get(0));
        assertEquals(error.message(), message.getKey());
        assertEquals(EnumChatFormatting.RED, message.getChatStyle().getColor());
        return message;
    }

    private static void readableNonFinite(EntityPlayerMP player, EmbeddedChannel channel) throws Exception {
        ChatComponentTranslation message = renderedSpellError(
            player,
            FeedbackPackets.spellError(channel, "psi.spellerror.nan", 5, 5));
        assertEquals(0, message.getFormatArgs().length);
        String[] languages = { "en_US", "zh_CN" };
        String[] feedback = { "ERROR: A number is not finite.", "错误:数值不是有限数." };
        String[] noCAD = { "ERROR: Caster has no CAD.", "错误:施术者无CAD." };
        for (int i = 0; i < languages.length; i++) {
            try (InputStream resource = LegacyCADCastingScenarios.class
                .getResourceAsStream("/assets/psi/lang/" + languages[i] + ".lang")) {
                assertNotNull(resource);
                StringTranslate.replaceWith(StringTranslate.parseLangFile(resource));
            }
            assertEquals(
                feedback[i] + " [5, 5]",
                message.createCopy()
                    .getUnformattedText(),
                languages[i]);
            assertEquals(
                noCAD[i],
                new ChatComponentTranslation("psi.spellerror.nocad").getUnformattedText(),
                languages[i]);
        }
    }

    private static SpellDocument debug(String selector) {
        SpellDocument doc = new SpellDocument("energy", new UUID(0, 8));
        doc.put(4, 4, piece("psi:trick_debug", "target", 4));
        doc.put(5, 4, piece(selector));
        return doc;
    }

    private static SpellDocument constantDebug(String value) {
        SpellDocument doc = debug("psi:constant_number");
        NBTTagCompound constant = doc.get(5, 4)
            .data();
        constant.setString("constantValue", value);
        doc.put(5, 4, new PieceDocument(constant));
        return doc;
    }

    private static SpellDocument divisionByZero() {
        SpellDocument doc = debug("psi:operator_vector_divide");
        doc.put(5, 4, piece("psi:operator_vector_divide", "vector1", 1, "number2", 4));
        doc.put(5, 3, piece("psi:operator_vector_construct"));
        doc.put(6, 4, piece("psi:constant_number"));
        return doc;
    }

    private static PieceDocument piece(String id, Object... parameters) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", id);
        NBTTagCompound params = new NBTTagCompound();
        for (int i = 0; i < parameters.length; i += 2)
            params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
        data.setTag("params", params);
        return new PieceDocument(data);
    }
}
