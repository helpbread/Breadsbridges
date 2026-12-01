package dev.bridgeclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Brown / black / white menu, drawn by hand so it has no vanilla textures. */
public class BridgeScreen extends Screen {
	private static final int OVERLAY = 0xB0000000;
	private static final int BLACK = 0xFF0E0B09;
	private static final int BROWN_DARK = 0xFF2B1F16;
	private static final int BROWN = 0xFF4A3322;
	private static final int BROWN_HOVER = 0xFF5C4029;
	private static final int ACCENT = 0xFF9C6B43;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int DIM = 0xFFC9B8A6;

	private record Hit(int x, int y, int w, int h, Runnable action) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private final List<Hit> hits = new ArrayList<>();

	public BridgeScreen() {
		super(Text.literal("Bridge Client"));
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void removed() {
		BridgeConfig.save();
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		hits.clear();
		ctx.fill(0, 0, width, height, OVERLAY);

		int pw = 320, ph = 386;
		int px = (width - pw) / 2, py = (height - ph) / 2;

		// Panel + header
		ctx.fill(px, py, px + pw, py + ph, BLACK);
		ctx.drawBorder(px, py, pw, ph, ACCENT);
		ctx.fill(px + 1, py + 1, px + pw - 1, py + 28, BROWN);
		ctx.drawText(textRenderer, "BRIDGE CLIENT", px + 12, py + 10, WHITE, false);
		String ver = BridgeController.active() == null ? "idle" : BridgeController.active().label;
		ctx.drawText(textRenderer, ver, px + pw - 12 - textRenderer.getWidth(ver), py + 10, DIM, false);

		// Mode rows
		int y = py + 38;
		ctx.drawText(textRenderer, "MODES", px + 12, y, ACCENT, false);
		y += 14;
		for (BridgeMode m : BridgeMode.values()) {
			boolean on = BridgeController.active() == m;
			int rx = px + 10, rw = pw - 20, rh = 30;
			boolean hover = mouseX >= rx && mouseX < rx + rw && mouseY >= y && mouseY < y + rh;
			ctx.fill(rx, y, rx + rw, y + rh, hover ? BROWN_HOVER : BROWN_DARK);
			if (on) ctx.fill(rx, y, rx + 3, y + rh, WHITE);

			ctx.drawText(textRenderer, m.label, rx + 10, y + 5, WHITE, false);
			ctx.drawText(textRenderer, m.blurb, rx + 10, y + 17, DIM, false);

			String key = BridgeClient.KEYS.get(m).getBoundKeyLocalizedText().getString();
			ctx.drawText(textRenderer, "[" + key + "]", rx + rw - 62 - textRenderer.getWidth("[" + key + "]"), y + 5, DIM, false);

			chip(ctx, rx + rw - 54, y + 6, 44, 18, on ? "ON" : "OFF", on);
			final BridgeMode mode = m;
			hits.add(new Hit(rx, y, rw, rh, () -> BridgeController.toggle(mode)));
			y += rh + 4;
		}

		// Settings
		y += 6;
		ctx.drawText(textRenderer, "SETTINGS", px + 12, y, ACCENT, false);
		y += 14;
		y = toggleRow(ctx, mouseX, mouseY, px, y, pw, "Auto switch to blocks", BridgeConfig.autoSwitch,
			() -> BridgeConfig.autoSwitch = !BridgeConfig.autoSwitch);
		y = toggleRow(ctx, mouseX, mouseY, px, y, pw, "Tilt camera down", BridgeConfig.aimPitch,
			() -> BridgeConfig.aimPitch = !BridgeConfig.aimPitch);
		y = toggleRow(ctx, mouseX, mouseY, px, y, pw, "Show on-screen badge", BridgeConfig.showHud,
			() -> BridgeConfig.showHud = !BridgeConfig.showHud);

		y = stepperRow(ctx, mouseX, mouseY, px, y, pw, "Place delay (ticks)", BridgeConfig.placeDelay,
			() -> BridgeConfig.placeDelay = Math.max(0, BridgeConfig.placeDelay - 1),
			() -> BridgeConfig.placeDelay = Math.min(5, BridgeConfig.placeDelay + 1));
		y = stepperRow(ctx, mouseX, mouseY, px, y, pw, "Cha-Cha stack every (columns)", BridgeConfig.stackEvery,
			() -> BridgeConfig.stackEvery = Math.max(2, BridgeConfig.stackEvery - 1),
			() -> BridgeConfig.stackEvery = Math.min(4, BridgeConfig.stackEvery + 1));
		y = stepperRow(ctx, mouseX, mouseY, px, y, pw, "Cha-Cha A/D speed (lower = faster)", BridgeConfig.chaChaStep,
			() -> BridgeConfig.chaChaStep = Math.max(2, BridgeConfig.chaChaStep - 1),
			() -> BridgeConfig.chaChaStep = Math.min(6, BridgeConfig.chaChaStep + 1));

		String hint = "Rebind keys in Options > Controls > Bridge Client";
		ctx.drawText(textRenderer, hint, px + (pw - textRenderer.getWidth(hint)) / 2, py + ph - 14, DIM, false);
	}

	private int toggleRow(DrawContext ctx, int mx, int my, int px, int y, int pw, String label, boolean on, Runnable action) {
		int rx = px + 10, rw = pw - 20, rh = 22;
		boolean hover = mx >= rx && mx < rx + rw && my >= y && my < y + rh;
		ctx.fill(rx, y, rx + rw, y + rh, hover ? BROWN_HOVER : BROWN_DARK);
		ctx.drawText(textRenderer, label, rx + 10, y + 7, WHITE, false);
		chip(ctx, rx + rw - 54, y + 2, 44, 18, on ? "ON" : "OFF", on);
		hits.add(new Hit(rx, y, rw, rh, action));
		return y + rh + 4;
	}

	private int stepperRow(DrawContext ctx, int mx, int my, int px, int y, int pw, String label, int value,
	                       Runnable minus, Runnable plus) {
		int rx = px + 10, rw = pw - 20;
		ctx.fill(rx, y, rx + rw, y + 22, BROWN_DARK);
		ctx.drawText(textRenderer, label, rx + 10, y + 7, WHITE, false);
		int bx = rx + rw - 90;
		boolean hMinus = mx >= bx && mx < bx + 20 && my >= y + 2 && my < y + 20;
		boolean hPlus = mx >= bx + 70 && mx < bx + 90 && my >= y + 2 && my < y + 20;
		ctx.fill(bx, y + 2, bx + 20, y + 20, hMinus ? BROWN_HOVER : BROWN);
		ctx.drawText(textRenderer, "-", bx + 8, y + 7, WHITE, false);
		String val = String.valueOf(value);
		ctx.drawText(textRenderer, val, bx + 45 - textRenderer.getWidth(val) / 2, y + 7, WHITE, false);
		ctx.fill(bx + 70, y + 2, bx + 90, y + 20, hPlus ? BROWN_HOVER : BROWN);
		ctx.drawText(textRenderer, "+", bx + 77, y + 7, WHITE, false);
		hits.add(new Hit(bx, y + 2, 20, 18, minus));
		hits.add(new Hit(bx + 70, y + 2, 20, 18, plus));
		return y + 26;
	}

	private void chip(DrawContext ctx, int x, int y, int w, int h, String text, boolean on) {
		ctx.fill(x, y, x + w, y + h, on ? ACCENT : BLACK);
		if (!on) ctx.drawBorder(x, y, w, h, BROWN);
		ctx.drawText(textRenderer, text, x + (w - textRenderer.getWidth(text)) / 2, y + (h - 8) / 2, on ? WHITE : DIM, false);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0) {
			for (Hit h : hits) {
				if (h.contains(mouseX, mouseY)) {
					h.action().run();
					return true;
				}
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (BridgeClient.MENU_KEY.matchesKey(keyCode, scanCode)) {
			close();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
}
