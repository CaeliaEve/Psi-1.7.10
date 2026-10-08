package vazkii.psi;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;

import cpw.mods.fml.common.Mod;

class ModContractTest {

    // Detects a missing entry, a wrong Forge identity, or an absent required mod.
    @Test
    void forgeDiscoversPsiWithItsRequiredLegacyDependencies() {
        Class<?> entry = entryPoint(getClass().getClassLoader());
        Mod mod = entry.getAnnotation(Mod.class);
        assertNotNull(mod, "Forge must discover Psi through its real Mod annotation");
        assertEquals("psi", mod.modid());
        assertEquals("[1.7.10]", mod.acceptedMinecraftVersions());
        assertTrue(
            mod.dependencies()
                .contains("required-after:angelica"));
        assertTrue(
            mod.dependencies()
                .contains("required-after:gtnhlib"));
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
            proxy.getDeclaredConstructor().newInstance();
        });
    }

    // Detects silently dropping client packets at the dedicated-server side boundary.
    @Test
    void commonProxyRejectsClientEnergyPackets() {
        assertThrows(IllegalStateException.class, () -> new vazkii.psi.common.CommonProxy().enqueue(
            null, new vazkii.psi.common.network.message.MessagePsiOverflow(true)));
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
