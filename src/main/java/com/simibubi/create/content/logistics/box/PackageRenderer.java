package com.simibubi.create.content.logistics.box;

import net.minecraft.client.renderer.rendertype.RenderTypes;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;

import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.api.math.AngleHelper;
import com.simibubi.create.foundation.render.CreateSuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

public class PackageRenderer extends EntityRenderer<PackageEntity, PackageRenderer.State> {

	public PackageRenderer(Context pContext) {
		super(pContext);
		shadowRadius = 0.5f;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PackageEntity entity, State state, float pt) {
		super.extractRenderState(entity, state, pt);
		state.entity = entity;
		state.yaw = entity.getYRot(pt);
		state.skip = VisualizationManager.supportsVisualization(entity.level());
		ItemStack box = entity.box;
		if (box.isEmpty() || !PackageItem.isPackage(box))
			box = AllBlocks.CARDBOARD_BLOCK.asStack();
		state.model = AllPartialModels.PACKAGES.get(BuiltInRegistries.ITEM.getKey(box.getItem()));
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		if (!state.skip && state.entity != null && state.model != null) {
			collector.submitCustomGeometry(ms, RenderTypes.solidMovingBlock(), (pose, consumer) -> {
				PoseStack local = new PoseStack();
				local.last().pose().set(pose.pose());
				local.last().normal().set(pose.normal());
				CreateSuperByteBuffer sbb = com.simibubi.create.foundation.render.CreateCachedBuffers.partial(state.model, Blocks.AIR.defaultBlockState());
				sbb.translate(-.5, 0, -.5)
					.rotateCentered(-AngleHelper.rad(state.yaw + 90), Direction.UP)
					.light(state.lightCoords)
					.nudge(state.entity.getId());
				sbb.renderInto(local, consumer);
			});
		}
		super.submit(state, ms, collector, camera);
	}

	public static void renderBox(Entity entity, float yaw, PoseStack ms, MultiBufferSource buffer, int light,
		PartialModel model) {
		if (model == null)
			return;
		CreateSuperByteBuffer sbb = com.simibubi.create.foundation.render.CreateCachedBuffers.partial(model, Blocks.AIR.defaultBlockState());
		sbb.translate(-.5, 0, -.5)
			.rotateCentered(-AngleHelper.rad(yaw + 90), Direction.UP)
			.light(light)
			.nudge(entity.getId());
		sbb.renderInto(ms, buffer.getBuffer(RenderTypes.solidMovingBlock()));
	}

	public static class State extends EntityRenderState {
		public PackageEntity entity;
		public PartialModel model;
		public float yaw;
		public boolean skip;
	}

}
