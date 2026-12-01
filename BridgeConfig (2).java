package dev.bridgeclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class BridgeConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bridgeclient.json");

	/** Ticks to wait between block placements (0 to 5). */
	public static int placeDelay = 0;
	/** Ticks per Cha-Cha beat (2 to 6). Lower is faster. */
	public static int chaChaStep = 3;
	/** Cha-Cha: every Nth column gets a block stacked on top (2 = 1 flat, then 2 in a stack). */
	public static int stackEvery = 2;
	/** Switch to a block in the hotbar automatically. */
	public static boolean autoSwitch = true;
	/** Gently tilt the camera down while bridging. */
	public static boolean aimPitch = true;
	/** Show the small status badge on screen. */
	public static boolean showHud = true;

	private BridgeConfig() {}

	public static void load() {
		try {
			if (!Files.exists(FILE)) return;
			JsonObject o = GSON.fromJson(Files.readString(FILE), JsonObject.class);
			if (o == null) return;
			if (o.has("placeDelay")) placeDelay = Math.max(0, Math.min(5, o.get("placeDelay").getAsInt()));
			if (o.has("chaChaStep")) chaChaStep = Math.max(2, Math.min(6, o.get("chaChaStep").getAsInt()));
			if (o.has("stackEvery")) stackEvery = Math.max(2, Math.min(4, o.get("stackEvery").getAsInt()));
			if (o.has("autoSwitch")) autoSwitch = o.get("autoSwitch").getAsBoolean();
			if (o.has("aimPitch")) aimPitch = o.get("aimPitch").getAsBoolean();
			if (o.has("showHud")) showHud = o.get("showHud").getAsBoolean();
		} catch (Exception ignored) {
			// A broken config just falls back to defaults.
		}
	}

	public static void save() {
		try {
			JsonObject o = new JsonObject();
			o.addProperty("placeDelay", placeDelay);
			o.addProperty("chaChaStep", chaChaStep);
			o.addProperty("stackEvery", stackEvery);
			o.addProperty("autoSwitch", autoSwitch);
			o.addProperty("aimPitch", aimPitch);
			o.addProperty("showHud", showHud);
			Files.writeString(FILE, GSON.toJson(o));
		} catch (Exception ignored) {
		}
	}
}
