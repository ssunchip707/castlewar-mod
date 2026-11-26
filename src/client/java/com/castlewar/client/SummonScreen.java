package com.castlewar.client;

import com.castlewar.game.MobKind;
import com.castlewar.game.SummonRules;
import com.castlewar.net.OpenSummonPayload;
import com.castlewar.net.SummonRequestPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.lwjgl.glfw.GLFW;

/**
 * 스폰알 우클릭 시 열리는 하늘 시점 소환 화면.
 * 마우스 커서 위치에 소환 미리보기(초록=가능, 빨강=불가), 좌클릭 소환, 쉬프트 취소.
 */
public class SummonScreen extends Screen {
	private static final double MIN_HEIGHT = 15, MAX_HEIGHT = 90;

	private final OpenSummonPayload data;
	private final MobKind kind;
	private ArmorStandEntity cam;
	private Entity prevCamera;
	private boolean prevHudHidden;
	private double camX, camY, camZ;
	private double camHeight = 45;

	BlockPos hovered;
	boolean hoveredValid;

	public SummonScreen(OpenSummonPayload data) {
		super(Text.literal("몬스터 소환"));
		this.data = data;
		this.kind = MobKind.values()[MathHelper.clamp(data.kind(), 0, MobKind.values().length - 1)];
	}

	@Override
	protected void init() {
		if (cam != null || client == null || client.world == null) return;
		// 상대 성 앞쪽(우리 성 방향) 위에서 시작
		double yawRad = Math.toRadians(data.yaw());
		double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
		camX = data.cx() + 0.5 - fx * (data.outer() + 8);
		camZ = data.cz() + 0.5 - fz * (data.outer() + 8);
		camY = data.cy() + camHeight;
		cam = new ArmorStandEntity(client.world, camX, camY, camZ);
		cam.setInvisible(true);
		applyCam(true);
		prevCamera = client.getCameraEntity();
		prevHudHidden = client.options.hudHidden;
		client.options.hudHidden = true;
		client.setCameraEntity(cam);
	}

	private void applyCam(boolean snap) {
		if (snap) {
			cam.prevX = camX;
			cam.prevY = camY;
			cam.prevZ = camZ;
		} else {
			cam.prevX = cam.getX();
			cam.prevY = cam.getY();
			cam.prevZ = cam.getZ();
		}
		cam.setPosition(camX, camY, camZ);
		cam.lastRenderX = cam.prevX;
		cam.lastRenderY = cam.prevY;
		cam.lastRenderZ = cam.prevZ;
		cam.setYaw(data.yaw());
		cam.prevYaw = data.yaw();
		cam.setPitch(90.0f);
		cam.prevPitch = 90.0f;
		cam.setHeadYaw(data.yaw());
	}

	@Override
	public void tick() {
		if (cam == null || client == null) return;
		long win = client.getWindow().getHandle();
		double yawRad = Math.toRadians(data.yaw());
		double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
		double rx = -Math.cos(yawRad), rz = -Math.sin(yawRad);
		double speed = 0.6 + camHeight * 0.02;
		double mx = 0, mz = 0;
		if (key(win, GLFW.GLFW_KEY_W) || key(win, GLFW.GLFW_KEY_UP)) { mx += fx; mz += fz; }
		if (key(win, GLFW.GLFW_KEY_S) || key(win, GLFW.GLFW_KEY_DOWN)) { mx -= fx; mz -= fz; }
		if (key(win, GLFW.GLFW_KEY_D) || key(win, GLFW.GLFW_KEY_RIGHT)) { mx += rx; mz += rz; }
		if (key(win, GLFW.GLFW_KEY_A) || key(win, GLFW.GLFW_KEY_LEFT)) { mx -= rx; mz -= rz; }
		camX += mx * speed;
		camZ += mz * speed;
		double lim = data.zone() + 25;
		camX = MathHelper.clamp(camX, data.cx() - lim, data.cx() + lim);
		camZ = MathHelper.clamp(camZ, data.cz() - lim, data.cz() + lim);
		double targetY = data.cy() + camHeight;
		camY += (targetY - camY) * 0.4;
		applyCam(false);
	}

	private static boolean key(long win, int k) {
		return InputUtil.isKeyPressed(win, k);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		updateHover(mouseX, mouseY);
		int cx = this.width / 2;
		context.drawCenteredTextWithShadow(textRenderer,
				Text.literal("[ " + kind.korean + " 소환 ]").formatted(Formatting.GOLD, Formatting.BOLD), cx, 10, 0xFFFFFF);
		context.drawCenteredTextWithShadow(textRenderer,
				Text.literal("좌클릭: 소환   WASD: 이동   휠: 확대/축소   Shift: 취소"), cx, 24, 0xFFFFFF);
		if (hovered != null) {
			Text t = hoveredValid ? Text.literal("소환 가능").formatted(Formatting.GREEN) : Text.literal("소환 불가").formatted(Formatting.RED);
			context.drawTextWithShadow(textRenderer, t, mouseX + 10, mouseY + 4, 0xFFFFFF);
		}
		super.render(context, mouseX, mouseY, delta);
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		// 배경 어둡게/블러 처리 안 함 (월드가 그대로 보이게)
	}

	private void updateHover(double mouseX, double mouseY) {
		hovered = null;
		hoveredValid = false;
		if (client == null || client.world == null || client.player == null || this.width == 0 || this.height == 0) return;
		Vec3d camPos = client.gameRenderer.getCamera().getPos();
		double yawRad = Math.toRadians(data.yaw());
		Vec3d f = new Vec3d(-Math.sin(yawRad), 0, Math.cos(yawRad));
		Vec3d r = new Vec3d(-Math.cos(yawRad), 0, -Math.sin(yawRad));
		double fov = client.options.getFov().getValue();
		double tanHalf = Math.tan(Math.toRadians(fov / 2.0));
		double aspect = (double) client.getWindow().getFramebufferWidth() / Math.max(1, client.getWindow().getFramebufferHeight());
		double ndcX = 2.0 * mouseX / this.width - 1.0;
		double ndcY = 1.0 - 2.0 * mouseY / this.height;
		Vec3d dir = new Vec3d(0, -1, 0).add(r.multiply(ndcX * tanHalf * aspect)).add(f.multiply(ndcY * tanHalf)).normalize();
		Vec3d end = camPos.add(dir.multiply(250));
		BlockHitResult hit = client.world.raycast(new RaycastContext(camPos, end, RaycastContext.ShapeType.COLLIDER,
				RaycastContext.FluidHandling.ANY, client.player));
		if (hit.getType() != HitResult.Type.BLOCK) return;
		hovered = hit.getBlockPos();
		hoveredValid = SummonRules.isValid(client.world, hovered, data.cx(), data.cz(), data.zone(), data.outer());
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			updateHover(mouseX, mouseY);
			if (hovered != null && hoveredValid) {
				ClientPlayNetworking.send(new SummonRequestPayload(data.kind(), hovered));
				close();
			} else if (client != null && client.player != null) {
				client.player.sendMessage(Text.literal("거기에는 소환할 수 없어요!").formatted(Formatting.RED), true);
			}
			return true;
		}
		if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
			close();
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		camHeight = MathHelper.clamp(camHeight - verticalAmount * 4.0, MIN_HEIGHT, MAX_HEIGHT);
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == GLFW.GLFW_KEY_LEFT_SHIFT || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT
				|| (client != null && client.options.sneakKey.matchesKey(keyCode, scanCode))) {
			close();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public void removed() {
		if (client != null) {
			client.options.hudHidden = prevHudHidden;
			client.setCameraEntity(prevCamera != null ? prevCamera : client.player);
		}
		super.removed();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	/** 마우스가 가리키는 위치에 반투명 상자 그리기 */
	public static void renderPreview(WorldRenderContext ctx) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (!(client.currentScreen instanceof SummonScreen screen) || screen.hovered == null) return;
		MatrixStack matrices = ctx.matrixStack();
		if (matrices == null || ctx.consumers() == null) return;
		Vec3d cam = ctx.camera().getPos();
		BlockPos p = screen.hovered;
		float red = screen.hoveredValid ? 0.2f : 1.0f;
		float green = screen.hoveredValid ? 1.0f : 0.2f;
		double h = screen.kind == MobKind.GHAST ? 2.0 : 1.9;
		matrices.push();
		matrices.translate(-cam.x, -cam.y, -cam.z);
		VertexConsumer fill = ctx.consumers().getBuffer(RenderLayer.getDebugFilledBox());
		// 바닥 하이라이트 (3x3)
		WorldRenderer.renderFilledBox(matrices, fill, p.getX() - 1, p.getY() + 1.01, p.getZ() - 1, p.getX() + 2, p.getY() + 1.06, p.getZ() + 2,
				red, green, 0.2f, 0.25f);
		// 몬스터 크기 상자
		WorldRenderer.renderFilledBox(matrices, fill, p.getX() + 0.2, p.getY() + 1.0, p.getZ() + 0.2, p.getX() + 0.8, p.getY() + 1.0 + h, p.getZ() + 0.8,
				red, green, 0.2f, 0.35f);
		matrices.pop();
	}
}
