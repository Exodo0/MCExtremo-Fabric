package com.egologic.mcextremo.client.settings;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Per-client accessibility and presentation options. These are never synced to the server. */
public final class ClientPreferences {
    private static final Logger LOGGER = LoggerFactory.getLogger("mcextremo/client-preferences");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("mcextremo-client.json");
    private static volatile ClientPreferences current = new ClientPreferences();

    public boolean bloodMoonPostEffect = true;
    public boolean cinematicAnnouncements = true;
    public boolean reduceMotion = false;
    public float bloodMoonIntensity = 0.72f;

    private ClientPreferences() {}

    public static ClientPreferences get() {
        return current;
    }

    public static void load() {
        if (!Files.isRegularFile(FILE)) {
            current = new ClientPreferences();
            return;
        }
        try {
            ClientPreferences loaded = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), ClientPreferences.class);
            current = loaded == null ? new ClientPreferences() : loaded;
            current.clamp();
        } catch (IOException | JsonParseException | IllegalStateException error) {
            current = new ClientPreferences();
            LOGGER.warn("No se pudieron leer las preferencias locales de MCExtremo en {}. Se usaran los valores por defecto.", FILE, error);
        }
    }

    public synchronized void save() {
        Path temporary = FILE.resolveSibling(FILE.getFileName() + ".tmp");
        try {
            clamp();
            Files.createDirectories(FILE.getParent());
            Files.writeString(temporary, GSON.toJson(this), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException error) {
            LOGGER.warn("No se pudieron guardar las preferencias locales de MCExtremo en {}.", FILE, error);
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupError) {
                LOGGER.debug("No se pudo limpiar el archivo temporal {}.", temporary, cleanupError);
            }
        }
    }

    private void clamp() {
        if (!Float.isFinite(bloodMoonIntensity)) bloodMoonIntensity = 0.72f;
        bloodMoonIntensity = Math.max(0.0f, Math.min(1.0f, bloodMoonIntensity));
    }
}
