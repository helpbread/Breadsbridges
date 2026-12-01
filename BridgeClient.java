package dev.bridgeclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.Map;

public class BridgeClient implements ClientModInitializer {
	public static final String CATEGORY = "category.bridgeclient";
	public static final Map<BridgeMode, KeyBinding> KEYS = new EnumMap<>(BridgeMode.class);
	public static KeyBinding MENU_KEY;
	public static KeyBinding STOP_KEY;

	@Override
	public void onInitializeClient() {
		BridgeConfig.load();

		MENU_KEY = register("key.bridgeclient.menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
		STOP_KEY = register("key.bridgeclient.stop", GLFW.GLFW_KEY_KP_0);

		int[] defaults = {GLFW.GLFW_KEY_KP_1, GLFW.GLFW_KEY_KP_2, GLFW.GLFW_KEY_KP_3, GLFW.GLFW_KEY_KP_4};
		BridgeMode[] modes = BridgeMode.values();
		for (int i = 0; i < modes.length; i++) {
			KEYS.put(modes[i], register(modes[i].keyName(), defaults[i]));
		}

		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			for (BridgeMode m : modes) {
				KeyBinding k = KEYS.get(m);
				while (k.wasPressed()) {
					BridgeController.toggle(m);
					announce(mc, BridgeController.active() == m ? m.label + " bridge ON" : "Bridging OFF");
				}
			}
			while (STOP_KEY.wasPressed()) {
				BridgeController.stop();
				announce(mc, "Bridging OFF");
			}
			while (MENU_KEY.wasPressed()) {
				mc.setScreen(new BridgeScreen());
			}
			BridgeController.tick(mc);
		});

		HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
			BridgeMode m = BridgeController.active();
			if (!BridgeConfig.showHud || m == null) return;
			MinecraftClient mc = MinecraftClient.getInstance();
			String text = "Bridge: " + m.label;
			int w = mc.textRenderer.getWidth(text) + 12;
			ctx.fill(6, 6, 6 + w, 22, 0xE0120D0A);
			ctx.fill(6, 6, 9, 22, 0xFF9C6B43);
			ctx.drawText(mc.textRenderer, text, 14, 10, 0xFFFFFFFF, false);
		});
	}

	private static KeyBinding register(String name, int key) {
		return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, InputUtil.Type.KEYSYM, key, CATEGORY));
	}

	private static void announce(MinecraftClient mc, String msg) {
		if (mc.player != null) mc.player.sendMessage(Text.literal(msg), true);
	}
}
