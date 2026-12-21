package io.github.shamanalle.regionlens;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

final class DisplaySettings {
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("regionlens.properties");
    boolean grid = true;
    boolean names = true;

    void load() {
        if (!Files.isRegularFile(file)) return;
        try (var input = Files.newInputStream(file)) {
            var values = new Properties();
            values.load(input);
            grid = Boolean.parseBoolean(values.getProperty("grid", "true"));
            names = Boolean.parseBoolean(values.getProperty("names", "true"));
        } catch (IOException | IllegalArgumentException e) {
            LoggerFactory.getLogger("WorldGuard: Region Borders").warn("Cannot read display settings", e);
        }
    }

    boolean save() {
        var values = new Properties();
        values.setProperty("grid", Boolean.toString(grid));
        values.setProperty("names", Boolean.toString(names));
        try {
            Files.createDirectories(file.getParent());
            try (var output = Files.newOutputStream(file)) {
                values.store(output, "WorldGuard: Region Borders");
            }
            return true;
        } catch (IOException e) {
            LoggerFactory.getLogger("WorldGuard: Region Borders").warn("Cannot save display settings", e);
            return false;
        }
    }
}
