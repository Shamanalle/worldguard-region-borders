package io.github.shamanalle.regionlens;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class DisplaySettings {
    private Path file;
    public boolean grid = true;
    public boolean names = true;
    public boolean feetGuide = false;
    public boolean focusNearby = true;

    public DisplaySettings() {
    }

    public DisplaySettings(Path configDir) {
        setConfigDir(configDir);
    }

    public void setConfigDir(Path configDir) {
        if (configDir != null) {
            this.file = configDir.resolve("regionlens.properties");
        }
    }

    public void load() {
        if (file == null || !Files.isRegularFile(file)) return;
        try (InputStream input = Files.newInputStream(file)) {
            Properties values = new Properties();
            values.load(input);
            feetGuide = Boolean.parseBoolean(values.getProperty("feetGuide", "false"));
            focusNearby = Boolean.parseBoolean(values.getProperty("focusNearby", "true"));
            grid = Boolean.parseBoolean(values.getProperty("grid", "true"));
            names = Boolean.parseBoolean(values.getProperty("names", "true"));
        } catch (IOException | IllegalArgumentException e) {
            ModLog.LOG.warn("Cannot read display settings", e);
        }
    }

    public boolean save() {
        if (file == null) return false;
        Properties values = new Properties();
        values.setProperty("grid", Boolean.toString(grid));
        values.setProperty("names", Boolean.toString(names));
        values.setProperty("feetGuide", Boolean.toString(feetGuide));
        values.setProperty("focusNearby", Boolean.toString(focusNearby));
        try {
            Path parent = file.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (OutputStream output = Files.newOutputStream(file)) {
                values.store(output, "WorldGuard: Region Borders");
            }
            return true;
        } catch (IOException e) {
            ModLog.LOG.warn("Cannot save display settings", e);
            return false;
        }
    }
}
