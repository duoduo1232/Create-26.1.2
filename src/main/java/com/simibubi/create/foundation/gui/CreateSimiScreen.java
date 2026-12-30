package com.simibubi.create.foundation.gui;

import net.createmod.catnip.api.client.gui.AbstractSimiScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Local 26.1.2 base class restoring Catnip 1.x windowed AbstractSimiScreen fields and hooks.
 */
public abstract class CreateSimiScreen extends AbstractSimiScreen {
	protected int windowWidth;
	protected int windowHeight;
	protected int windowXOffset;
	protected int windowYOffset;
	protected int guiLeft;
	protected int guiTop;

	protected CreateSimiScreen() {
		this(Component.empty());
	}

	protected CreateSimiScreen(Component title) {
		super(title);
	}

	protected void setWindowSize(int width, int height) {
		this.windowWidth = width;
		this.windowHeight = height;
	}

	protected void setWindowOffset(int xOffset, int yOffset) {
		this.windowXOffset = xOffset;
		this.windowYOffset = yOffset;
	}

	@Override
	protected void init() {
		super.init();
		this.guiLeft = (this.width - this.windowWidth) / 2 + this.windowXOffset;
		this.guiTop = (this.height - this.windowHeight) / 2 + this.windowYOffset;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		this.renderWindow(graphics, mouseX, mouseY, partialTicks);
		super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
		this.renderWindowForeground(graphics, mouseX, mouseY, partialTicks);
	}

	protected abstract void renderWindow(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks);

	protected void renderWindowForeground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
	}

	protected void renderWindowBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
	}

	protected void addRenderableWidgets(net.minecraft.client.gui.components.Renderable... widgets) {
		for (var w : widgets) {
			if (w instanceof net.minecraft.client.gui.components.events.GuiEventListener l && w instanceof net.minecraft.client.gui.narration.NarratableEntry n) {
				addRenderableWidget((net.minecraft.client.gui.components.events.GuiEventListener & net.minecraft.client.gui.components.Renderable & net.minecraft.client.gui.narration.NarratableEntry) w);
			}
		}
	}

	protected void addRenderableWidgets(java.util.Collection<? extends net.minecraft.client.gui.components.events.GuiEventListener> widgets) {
		for (var w : widgets) {
			if (w instanceof net.minecraft.client.gui.components.Renderable && w instanceof net.minecraft.client.gui.narration.NarratableEntry) {
				addRenderableWidget((net.minecraft.client.gui.components.events.GuiEventListener & net.minecraft.client.gui.components.Renderable & net.minecraft.client.gui.narration.NarratableEntry) w);
			}
		}
	}

	protected void removeWidgets(java.util.Collection<? extends net.minecraft.client.gui.components.events.GuiEventListener> widgets) {
		for (var w : widgets) {
			removeWidget(w);
		}
	}
}
