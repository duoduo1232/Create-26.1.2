package com.simibubi.create.content.equipment.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.mixin.accessor.EntityRenderDispatcherAccessor;

import net.createmod.catnip.api.client.animation.AnimationTickHolder;
import net.createmod.catnip.api.math.AngleHelper;
import com.simibubi.create.foundation.render.CreateSuperByteBuffer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class BacktankArmorLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {

	public BacktankArmorLayer(RenderLayerParent<S, M> renderer) {
		super(renderer);
	}

	@Override
	public void submit(PoseStack ms, SubmitNodeCollector collector, int light, S state,
					   float yRot, float xRot) {
		if (state.pose == Pose.SLEEPING)
			return;
		if (!(state instanceof HumanoidRenderState hrs))
			return;
		ItemStack chest = hrs.chestEquipment;
		if (chest == null || !(chest.getItem() instanceof BacktankItem item))
			return;

		M entityModel = getParentModel();
		if (!(entityModel instanceof HumanoidModel<?> model))
			return;

		BlockState renderedState = item.getBlock().defaultBlockState()
			.setValue(BacktankBlock.HORIZONTAL_FACING, Direction.SOUTH);

		ms.pushPose();
		model.body.translateAndRotate(ms);
		ms.translate(-1 / 2f, 10 / 16f, 1f);
		ms.scale(1, -1, -1);

		collector.submitCustomGeometry(ms, RenderTypes.cutoutMovingBlock(), (pose, vc) -> {
			PoseStack local = new PoseStack();
			local.last().pose().set(pose.pose());
			local.last().normal().set(pose.normal());

			CreateSuperByteBuffer backtank = com.simibubi.create.foundation.render.CreateCachedBuffers.block(renderedState);
			CreateSuperByteBuffer cogs = com.simibubi.create.foundation.render.CreateCachedBuffers.partial(BacktankRenderer.getCogsModel(renderedState), renderedState);
			CreateSuperByteBuffer nob = com.simibubi.create.foundation.render.CreateCachedBuffers.partial(BacktankRenderer.getShaftModel(renderedState), renderedState);

			backtank.disableDiffuse()
				.light(light)
				.renderInto(local, vc);

			nob.translate(0f, -3f / 16f, 0f)
				.disableDiffuse()
				.light(light)
				.renderInto(local, vc);

			cogs.center()
				.rotateYDegrees(180)
				.uncenter()
				.translate(0, 6.5f / 16, 11f / 16)
				.rotate(AngleHelper.rad(2 * AnimationTickHolder.getRenderTime() % 360), Direction.EAST)
				.translate(0, -6.5f / 16, -11f / 16);

			cogs.disableDiffuse()
				.light(light)
				.renderInto(local, vc);
		});

		ms.popPose();
	}

	public static void registerOnAll(EntityRenderDispatcher renderManager) {
		for (EntityRenderer<?, ?> renderer : renderManager.getPlayerRenderers().values())
			registerOn(renderer);
		for (EntityRenderer<?, ?> renderer : ((EntityRenderDispatcherAccessor) renderManager).create$getRenderers().values())
			registerOn(renderer);
	}

	@SuppressWarnings({"rawtypes", "unchecked"})
	public static void registerOn(EntityRenderer<?, ?> entityRenderer) {
		if (!(entityRenderer instanceof LivingEntityRenderer<?, ?, ?> livingRenderer))
			return;
		if (!(livingRenderer.getModel() instanceof HumanoidModel))
			return;
		BacktankArmorLayer<?, ?> layer = new BacktankArmorLayer<>(livingRenderer);
		livingRenderer.addLayer((BacktankArmorLayer) layer);
	}

}
