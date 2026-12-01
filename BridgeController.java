package dev.bridgeclient;

import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Drives movement keys and places blocks under the player.
 * Everything goes through normal client input and the normal block-place
 * path, so the server just sees ordinary player packets.
 */
public final class BridgeController {
	private static final Direction[] ORDER = {
		Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP
	};

	/** Cha-Cha rhythm: place, place twice, place (lengths in beats, sides alternate each segment). */
	private static final int[] CHACHA_PATTERN = {1, 2, 1};
	private static final int CHACHA_PATTERN_SUM = 4;

	private static BridgeMode active = null;
	private static int ticks = 0;
	private static int cooldown = 0;
	private static int bridgeY = Integer.MIN_VALUE;

	private BridgeController() {}

	public static BridgeMode active() {
		return active;
	}

	public static void toggle(BridgeMode mode) {
		if (active == mode) {
			stop();
			return;
		}
		active = mode;
		ticks = 0;
		cooldown = 0;
		bridgeY = Integer.MIN_VALUE;
		// Clear keys left pressed by the previous mode.
		KeyBinding.updatePressedStates();
	}

	public static void stop() {
		if (active != null) {
			active = null;
			// Hand all keys back to the real keyboard state.
			KeyBinding.updatePressedStates();
		}
	}

	public static void tick(MinecraftClient mc) {
		if (active == null) return;

		ClientPlayerEntity p = mc.player;
		ClientWorld w = mc.world;
		if (p == null || w == null || mc.interactionManager == null) {
			active = null;
			return;
		}
		// Pause while any menu is open.
		if (mc.currentScreen != null) return;

		if (bridgeY == Integer.MIN_VALUE || p.isOnGround()) {
			bridgeY = MathHelper.floor(p.getY()) - 1;
		}

		if (!ensureBlock(p, w)) {
			stop();
			p.sendMessage(Text.literal("Bridge Client: no blocks in your hotbar"), true);
			return;
		}

		Vec3d v = p.getVelocity();
		BlockPos cur = new BlockPos(MathHelper.floor(p.getX()), bridgeY, MathHelper.floor(p.getZ()));
		BlockPos pred = new BlockPos(
			MathHelper.floor(p.getX() + v.x * 2.5),
			bridgeY,
			MathHelper.floor(p.getZ() + v.z * 2.5)
		);
		boolean predAir = w.getBlockState(pred).isReplaceable();

		GameOptions o = mc.options;
		switch (active) {
			case NINJA -> o.sneakKey.setPressed(predAir);
			case TELLY -> {
				o.forwardKey.setPressed(true);
				o.sprintKey.setPressed(true);
				o.jumpKey.setPressed(p.isOnGround());
				o.sneakKey.setPressed(false);
			}
			case CHACHA -> {
				int step = BridgeConfig.chaChaStep;
				int cycle = CHACHA_PATTERN_SUM * step;
				int cycles = ticks / cycle;
				int t = ticks % cycle;
				int seg = 0;
				int acc = 0;
				while (t >= acc + CHACHA_PATTERN[seg] * step) {
					acc += CHACHA_PATTERN[seg] * step;
					seg++;
				}
				boolean left = (cycles * CHACHA_PATTERN.length + seg) % 2 == 0;
				o.forwardKey.setPressed(false);
				o.backKey.setPressed(true);
				o.leftKey.setPressed(left);
				o.rightKey.setPressed(!left);
				o.sneakKey.setPressed(false); // no edge sneaking in Cha-Cha
				o.useKey.setPressed(true);    // hold the place button
			}
			case BREEZILY -> {
				boolean left = (ticks / 6) % 2 == 0;
				o.forwardKey.setPressed(false);
				o.backKey.setPressed(true);
				o.leftKey.setPressed(left);
				o.rightKey.setPressed(!left);
				o.sneakKey.setPressed(predAir);
			}
		}

		if (BridgeConfig.aimPitch) {
			if (active == BridgeMode.CHACHA) {
				// Lock the real camera down so the crosshair stays on the bridge edge.
				p.setPitch(80f);
			} else {
				p.setPitch(MathHelper.lerp(0.35f, p.getPitch(), 78f));
			}
		}

		if (cooldown > 0) {
			cooldown--;
		} else {
			// In Cha-Cha the held place button does the work while the crosshair is on a block;
			// the manual placement below only fills in when the crosshair misses.
			boolean heldPlaceWorks = active == BridgeMode.CHACHA
				&& mc.crosshairTarget != null
				&& mc.crosshairTarget.getType() == HitResult.Type.BLOCK;
			if (!heldPlaceWorks) {
				BlockPos target = null;
				if (w.getBlockState(cur).isReplaceable()) target = cur;
				else if (predAir) target = pred;
				if (target != null && placeAt(mc, p, w, target)) {
					cooldown = BridgeConfig.placeDelay;
				}
			}
		}

		ticks++;
	}

	private static boolean placeAt(MinecraftClient mc, ClientPlayerEntity p, ClientWorld w, BlockPos target) {
		for (Direction d : ORDER) {
			BlockPos n = target.offset(d);
			BlockState s = w.getBlockState(n);
			if (s.isReplaceable() || s.getCollisionShape(w, n).isEmpty()) continue;

			Direction face = d.getOpposite();
			Vec3d hit = Vec3d.ofCenter(n).add(face.getOffsetX() * 0.5, face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
			if (p.getEyePos().squaredDistanceTo(hit) > 20.25) continue; // stay inside 4.5 blocks

			BlockHitResult result = new BlockHitResult(hit, face, n, false);
			ActionResult res = mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, result);
			if (res.isAccepted()) {
				p.swingHand(Hand.MAIN_HAND);
				return true;
			}
			return false;
		}
		return false;
	}

	private static boolean ensureBlock(ClientPlayerEntity p, ClientWorld w) {
		PlayerInventory inv = p.getInventory();
		if (isBridgeBlock(inv.getStack(inv.selectedSlot), w)) return true;
		if (!BridgeConfig.autoSwitch) return false;
		for (int i = 0; i < 9; i++) {
			if (isBridgeBlock(inv.getStack(i), w)) {
				inv.selectedSlot = i;
				return true;
			}
		}
		return false;
	}

	private static boolean isBridgeBlock(ItemStack stack, ClientWorld w) {
		if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem bi)) return false;
		BlockState def = bi.getBlock().getDefaultState();
		return !(bi.getBlock() instanceof FallingBlock)
			&& !def.hasBlockEntity()
			&& def.isFullCube(w, BlockPos.ORIGIN);
	}
}
