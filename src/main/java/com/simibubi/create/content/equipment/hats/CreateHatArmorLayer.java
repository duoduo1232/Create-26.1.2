package com.simibubi.create.content.equipment.hats;

import java.util.List;

import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.Create;
import com.simibubi.create.content.trains.schedule.hat.TrainHatInfo;
import com.simibubi.create.content.trains.schedule.hat.TrainHatInfoReloadListener;
import com.simibubi.create.foundation.mixin.accessor.EntityRenderDispatcherAccessor;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

public class CreateHatArmorLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {

	public static final ContextKey<PartialModel> HAT_KEY = new ContextKey<>(Create.asResource("hat"));
	public static final ContextKey<TrainHatInfo> HAT_INFO_KEY = new ContextKey<>(Create.asResource("hat_info"));

	public CreateHatArmorLayer(RenderLayerParent<S, M> renderer) {
		super(renderer);
	}

	public static void registerRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
		event.registerEntityModifier(
			new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {},
			(entity, state) -> {
				PartialModel hat = EntityHats.getHatFor(entity);
				state.setRenderData(HAT_KEY, hat);
				state.setRenderData(HAT_INFO_KEY, hat != null ? TrainHatInfoReloadListener.getHatInfoFor(entity) : null);
			}
		);
	}

	@Override
	public void submit(PoseStack ms, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		PartialModel hat = state.getRenderData(HAT_KEY);
		if (hat == null)
			return;
		TrainHatInfo info = state.getRenderData(HAT_INFO_KEY);
		if (info == null)
			return;

		M entityModel = getParentModel();
		ms.pushPose();

		var msr = TransformStack.of(ms);
		List<ModelPart> partsToHead = TrainHatInfo.getAdjustedPart(info, entityModel.root(), "head");

		if (!partsToHead.isEmpty()) {
			partsToHead.forEach(part -> part.translateAndRotate(ms));

			ModelPart lastChild = partsToHead.get(partsToHead.size() - 1);
			if (!lastChild.isEmpty()) {
				Cube cube = lastChild.cubes.get(Mth.clamp(info.cubeIndex(), 0, lastChild.cubes.size() - 1));
				ms.translate(info.offset().x() / 16.0F, (cube.minY - cube.maxY + info.offset().y()) / 16.0F, info.offset().z() / 16.0F);
				float max = Math.max(cube.maxX - cube.minX, cube.maxZ - cube.minZ) / 8.0F * info.scale();
				ms.scale(max, max, max);
			}

			ms.scale(1, -1, -1);
			ms.translate(0, -2.25F / 16.0F, 0);
			msr.rotateXDegrees(-8.5F);
			BlockState air = Blocks.AIR.defaultBlockState();
			collector.submitCustomGeometry(ms, RenderTypes.cutoutMovingBlock(), (pose, vc) -> {
				PoseStack local = new PoseStack();
				local.last().pose().set(pose.pose());
				local.last().normal().set(pose.normal());
				com.simibubi.create.foundation.render.CreateCachedBuffers.partial(hat, air)
					.disableDiffuse()
					.light(light)
					.renderInto(local, vc);
			});
		}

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
		CreateHatArmorLayer<?, ?> layer = new CreateHatArmorLayer<>(livingRenderer);
		livingRenderer.addLayer((CreateHatArmorLayer) layer);
	}
}
