package me.tinyoverflow.pulseline.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;

/** Switches on Iris for pretty pictures. By reflection, so the build does not need it. */
final class Shaders {
    private Shaders() {}

    /** Uses the first pack from the folder in GALLERY_SHADERS, or nothing if it is not set. */
    static void use(ClientGameTestContext context) {
        String folder = System.getenv("GALLERY_SHADERS");
        if (folder == null) return;
        context.runOnClient(client -> {
            try {
                String name = install(Path.of(folder));
                Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
                Object config = iris.getMethod("getIrisConfig").invoke(null);
                config.getClass().getMethod("setShaderPackName", String.class).invoke(config, name);
                config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, true);
                // Iris reads the file when it reloads.
                config.getClass().getMethod("save").invoke(config);
                iris.getMethod("reload").invoke(null);
            } catch (ReflectiveOperationException | IOException e) {
                throw new AssertionError("No shaders", e);
            }
        });
        context.waitTicks(100);
    }

    private static String install(Path folder) throws IOException {
        Path target = Files.createDirectories(FabricLoader.getInstance().getGameDir().resolve("shaderpacks"));
        String pack = null;
        try (var files = Files.list(folder)) {
            for (Path file : files.sorted().toList()) {
                String name = file.getFileName().toString();
                Files.copy(file, target.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                if (pack == null && name.endsWith(".zip")) pack = name;
            }
        }
        if (pack == null) throw new AssertionError("No shader pack in " + folder);
        return pack;
    }
}
