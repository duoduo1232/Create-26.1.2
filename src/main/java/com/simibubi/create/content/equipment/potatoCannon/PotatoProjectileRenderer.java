package com.simibubi.create.content.equipment.potatoCannon;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class PotatoProjectileRenderer extends EntityRenderer<PotatoProjectileEntity, PotatoProjectileRenderer.State> {
	private final ItemModelResolver itemModelResolver;

	public PotatoProjectileRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.itemModelResolver = context.getItemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PotatoProjectileEntity entity, State state, float pt) {
		super.extractRenderState(entity, state, pt);
		state.entity = entity;
		state.pt = pt;
		state.yOffset = entity.getBoundingBox().getYsize() / 2 - 1 / 8f;
		ItemStack item = entity.getItem();
		if (!item.isEmpty()) {
			itemModelResolver.updateForNonLiving(state.itemState, item, ItemDisplayContext.GROUND, entity);
		} else {
			state.itemState.clear();
		}
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.itemState.isEmpty() || state.entity == null)
			return;
		ms.pushPose();
		ms.translate(0, state.yOffset, 0);
		state.entity.getRenderMode().transform(ms, state.entity, state.pt);
		state.itemState.submit(ms, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		ms.popPose();
	}

	public static class State extends EntityRenderState {
		public final ItemStackRenderState itemState = new ItemStackRenderState();
		public PotatoProjectileEntity entity;
		public float pt;
		public double yOffset;
	}

}
