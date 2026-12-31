package com.simibubi.create.content.equipment.armor;

import com.simibubi.create.Create;

import net.createmod.catnip.api.animation.LerpedFloat;
import net.createmod.catnip.api.animation.LerpedFloat.Chaser;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.neoforged.neoforge.client.gui.GuiLayer;

public class CardboardArmorStealthOverlay implements GuiLayer {

	public static final CardboardArmorStealthOverlay INSTANCE = new CardboardArmorStealthOverlay();

	private static final Identifier PACKAGE_BLUR_LOCATION = Create.asResource("textures/misc/package_blur.png");

	private static LerpedFloat opacity = LerpedFloat.linear()
		.startWithValue(0)
		.chase(0, 0.25f, Chaser.EXP);

	public static void clientTick() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null)
			return;

		opacity.tickChaser();
		opacity.updateChaseTarget(CardboardArmorHandler.testForStealth(player) ? 1 : 0);
	}

	@Override
	public void render(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || !mc.options.getCameraType().isFirstPerson())
			return;

		float value = opacity.getValue(deltaTracker.getGameTimeDeltaPartialTick(false));
		if (value <= 0)
			return;

		int width = guiGraphics.guiWidth();
		int height = guiGraphics.guiHeight();
		guiGraphics.blit(
			RenderPipelines.GUI_TEXTURED,
			PACKAGE_BLUR_LOCATION,
			0,
			0,
			0.0F,
			0.0F,
			width,
			height,
			width,
			height,
			ARGB.white(value)
		);
	}

}
