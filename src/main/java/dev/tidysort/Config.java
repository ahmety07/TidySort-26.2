package dev.tidysort;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Stored in config/tidysort.json. */
public final class Config {
	public enum Mode { NAME, ID, COUNT }

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("tidysort.json");

	public Mode mode = Mode.NAME;
	/** Lower this if a server undoes clicks or kicks you. */
	public int clicksPerTick = 8;
	/** Developer option: log every click. */
	public boolean debug = false;

	public static Config load() {
		Config config = null;
		if (Files.exists(FILE)) {
			try {
				config = GSON.fromJson(Files.readString(FILE), Config.class);
			} catch (IOException | RuntimeException e) {
				// Keep the broken file so the user can fix it.
				TidySortClient.LOGGER.warn("Could not read {}", FILE, e);
				return new Config();
			}
		}
		if (config == null) config = new Config();
		if (config.mode == null) config.mode = Mode.NAME;
		config.clicksPerTick = Math.clamp(config.clicksPerTick, 1, 100);
		config.save();
		return config;
	}

	public void save() {
		try {
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			TidySortClient.LOGGER.warn("Could not save {}", FILE, e);
		}
	}
}
