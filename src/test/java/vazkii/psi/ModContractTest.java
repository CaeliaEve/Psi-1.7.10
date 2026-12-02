package vazkii.psi;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;

import cpw.mods.fml.common.API;
import cpw.mods.fml.common.MissingModsException;
import cpw.mods.fml.common.Mod;

class ModContractTest {

    // Detects a missing entry, a wrong Forge identity, or an absent required mod.
    @Test
    void forgeDiscoversPsiWithItsRequiredLegacyDependencies() {
        Class<?> entry = entryPoint(getClass().getClassLoader());
        Mod mod = entry.getAnnotation(Mod.class);
        assertNotNull(mod, "Forge must discover Psi through its real Mod annotation");
        assertEquals("psi", mod.modid());
        assertEquals("1.7.10-0.1.0", mod.version());
        assertEquals("[1.7.10]", mod.acceptedMinecraftVersions());
        assertTrue(
            mod.dependencies()
                .contains("required-after:gtnhlib"));
        assertTrue(
            mod.dependencies()
                .contains("after:angelica"));
        assertTrue(
            !mod.dependencies()
                .contains("required-after:angelica"),
            "Angelica is client-only and must not block dedicated server startup");
        Package apiPackage = Package.getPackage("vazkii.psi.api");
        if (apiPackage == null) {
            try {
                Class.forName("vazkii.psi.api.PsiAPI", true, getClass().getClassLoader());
                apiPackage = Package.getPackage("vazkii.psi.api");
            } catch (ClassNotFoundException absent) {
                fail("PsiAPI must be present", absent);
            }
        }
        API api = apiPackage.getAnnotation(API.class);
        assertNotNull(api, "Psi API package must declare @API metadata");
        assertEquals("psi", api.owner());
        assertEquals("PsiAPI", api.provides());
        assertEquals("1", api.apiVersion());
    }

    @Test
    void dedicatedServerSkipsAngelicaWhileClientStillRequiresIt() throws Throwable {
        assertDoesNotThrow(() -> new vazkii.psi.common.CommonProxy().verifyDependencies());
        Class<?> clientProxy = Class.forName("vazkii.psi.client.ClientProxy", false, getClass().getClassLoader());
        java.lang.reflect.Method verifyAngelica = clientProxy
            .getDeclaredMethod("verifyAngelica", java.util.function.Function.class);
        verifyAngelica.setAccessible(true);
        java.lang.reflect.InvocationTargetException missing = assertThrows(
            java.lang.reflect.InvocationTargetException.class,
            () -> verifyAngelica.invoke(null, (java.util.function.Function<String, ?>) ignored -> null));
        assertTrue(missing.getCause() instanceof MissingModsException);
    }

    // Detects client references in the entry's load, linking, or initialization path.
    @Test
    void dedicatedServerLoadsAndInitializesTheEntryWithoutClientClasses() {
        ClassLoader serverLoader = new ClassLoader(getClass().getClassLoader()) {

            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.startsWith("net.minecraft.client.") || name.startsWith("org.lwjgl.")
                    || name.startsWith("com.gtnewhorizons.angelica.glsm.")) {
                    throw new ClassNotFoundException("Client class unavailable on dedicated server: " + name);
                }
                if (!name.startsWith("vazkii.psi.") || name.startsWith("vazkii.psi.client.")) {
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
                        loaded = defineClass(name, bytes, 0, bytes.length);
                    } catch (java.io.IOException failure) {
                        throw new ClassNotFoundException(name, failure);
                    }
                }
                if (resolve) {
                    resolveClass(loaded);
                }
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
            Class<?> proxy = Class.forName("vazkii.psi.common.CommonProxy", true, serverLoader);
            proxy.getDeclaredFields();
            proxy.getDeclaredMethods();
            proxy.getDeclaredConstructor()
                .newInstance();
        });
        // Also catch direct client symbols in common/API methods that entry initialization has not called yet.
        assertDoesNotThrow(() -> {
            java.nio.file.Path output = java.nio.file.Path.of(System.getProperty("psi.fixture.main"));
            try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(output)) {
                for (java.nio.file.Path file : files.filter(
                    path -> path.toString()
                        .endsWith(".class"))
                    .toList()) {
                    String name = output.relativize(file)
                        .toString()
                        .replace('\\', '/');
                    if (name.startsWith("vazkii/psi/common/") || name.startsWith("vazkii/psi/api/")
                        || name.equals("vazkii/psi/Psi.class")) assertCommonBytecode(file);
                }
            }
        });
    }

    // Detects silently dropping client packets at the dedicated-server side boundary.
    @Test
    void commonProxyRejectsClientEnergyPackets() {
        assertThrows(
            IllegalStateException.class,
            () -> new vazkii.psi.common.CommonProxy()
                .enqueue(null, new vazkii.psi.common.network.message.MessagePsiOverflow(true)));
    }

    private static void assertCommonBytecode(java.nio.file.Path file) throws java.io.IOException {
        try (java.io.DataInputStream input = new java.io.DataInputStream(java.nio.file.Files.newInputStream(file))) {
            assertEquals(0xcafebabe, input.readInt());
            input.readUnsignedShort();
            assertEquals(52, input.readUnsignedShort(), "Common/API base bytecode must be Java8: " + file);
            int size = input.readUnsignedShort();
            for (int index = 1; index < size; index++) {
                int tag = input.readUnsignedByte();
                switch (tag) {
                    case 1:
                        String symbol = input.readUTF();
                        assertTrue(
                            !symbol.contains("net/minecraft/client/") && !symbol.contains("org/lwjgl/")
                                && !symbol.contains("com/gtnewhorizons/angelica/glsm/"),
                            "Client symbol in common/API bytecode: " + file + " " + symbol);
                        break;
                    case 3:
                    case 4:
                    case 9:
                    case 10:
                    case 11:
                    case 12:
                    case 17:
                    case 18:
                        input.skipNBytes(4);
                        break;
                    case 5:
                    case 6:
                        input.skipNBytes(8);
                        index++;
                        break;
                    case 7:
                    case 8:
                    case 16:
                    case 19:
                    case 20:
                        input.skipNBytes(2);
                        break;
                    case 15:
                        input.skipNBytes(3);
                        break;
                    default:
                        fail("Unexpected class constant tag " + tag + " in " + file);
                }
            }
        }
    }

    private static Class<?> entryPoint(ClassLoader loader) {
        try {
            return Class.forName("vazkii.psi.Psi", false, loader);
        } catch (ClassNotFoundException absent) {
            fail("Forge Psi entry point is not implemented");
            throw new AssertionError(absent);
        }
    }
}
