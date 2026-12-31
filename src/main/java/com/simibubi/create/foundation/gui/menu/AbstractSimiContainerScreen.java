package com.simibubi.create.foundation.gui.menu;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

import org.lwjgl.glfw.GLFW;

import com.simibubi.create.foundation.gui.AllGuiTextures;

import net.createmod.catnip.api.client.animation.AnimationTickHolder;
import net.createmod.catnip.api.client.gui.TickableGuiEventListener;
import net.createmod.catnip.api.client.gui.widget.AbstractSimiWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
@ParametersAreNonnullByDefault
public abstract class AbstractSimiContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {

	protected int windowXOffset, windowYOffset;
	protected int simiWindowWidth = 176, simiWindowHeight = 166;

	public AbstractSimiContainerScreen(T container, Inventory inv, Component title) {
		super(container, inv, title);
	}

	/**
	 * This method must be called before {@code super.init()}!
	 */
	protected void setWindowSize(int width, int height) {
		simiWindowWidth = width;
		simiWindowHeight = height;
	}

	/**
	 * This method must be called before {@code super.init()}!
	 */
	protected void setWindowOffset(int xOffset, int yOffset) {
		windowXOffset = xOffset;
		windowYOffset = yOffset;
	}

	@Override
	protected void init() {
		super.init();
		leftPos = (this.width - simiWindowWidth) / 2 + windowXOffset;
		topPos = (this.height - simiWindowHeight) / 2 + windowYOffset;
	}

	@Override
	protected void containerTick() {
		for (GuiEventListener listener : children()) {
			if (listener instanceof TickableGuiEventListener tickable) {
				tickable.tick();
			}
		}
	}

	@SuppressWarnings("unchecked")
	protected <W extends GuiEventListener & Renderable & NarratableEntry> void addRenderableWidgets(W... widgets) {
		for (W widget : widgets) {
			addRenderableWidget(widget);
		}
	}

	protected <W extends GuiEventListener & Renderable & NarratableEntry> void addRenderableWidgets(Collection<W> widgets) {
		for (W widget : widgets) {
			addRenderableWidget(widget);
		}
	}

	protected void removeWidgets(GuiEventListener... widgets) {
		for (GuiEventListener widget : widgets) {
			removeWidget(widget);
		}
	}

	protected void removeWidgets(Collection<? extends GuiEventListener> widgets) {
		for (GuiEventListener widget : widgets) {
			removeWidget(widget);
		}
	}

	/*@Override
	public void renderBackground(GuiGraphicsExtractor pGuiGraphicsExtractor, int pMouseX, int pMouseY, float pPartialTick) {
		NeoForge.EVENT_BUS.post(new ContainerScreenEvent.Render.Background(this, pGuiGraphicsExtractor, pMouseX, pMouseY));
		renderBg(pGuiGraphicsExtractor, pPartialTick, pMouseX, pMouseY);
	}*/

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		super.extractBackground(graphics, mouseX, mouseY, partialTicks);
		renderBg(graphics, partialTicks, mouseX, mouseY);
	}

	protected abstract void renderBg(GuiGraphicsExtractor graphics, float partialTicks, int mouseX, int mouseY);

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		partialTicks = AnimationTickHolder.getPartialTicks();

		super.extractRenderState(graphics, mouseX, mouseY, partialTicks);

		renderForeground(graphics, mouseX, mouseY, partialTicks);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		// no-op to prevent screen- and inventory-title from being rendered at incorrect
		// location
		// could also set this.titleX/Y and this.playerInventoryTitleX/Y to the proper
		// values instead
	}

	protected void renderForeground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		extractTooltip(graphics, mouseX, mouseY);
		for (Renderable widget : renderables) {
			if (widget instanceof AbstractSimiWidget simiWidget && simiWidget.isMouseOver(mouseX, mouseY)) {
				List<Component> tooltip = simiWidget.getToolTip();
				if (tooltip.isEmpty())
					continue;
				int ttx = simiWidget.lockedTooltipX == -1 ? mouseX : simiWidget.lockedTooltipX + simiWidget.getX();
				int tty = simiWidget.lockedTooltipY == -1 ? mouseY : simiWidget.lockedTooltipY + simiWidget.getY();
				graphics.setComponentTooltipForNextFrame(font, tooltip, ttx, tty);
			}
		}
	}

	public int getLeftOfCentered(int textureWidth) {
		return leftPos - windowXOffset + (imageWidth - textureWidth) / 2;
	}

	public void renderPlayerInventory(GuiGraphicsExtractor graphics, int x, int y) {
		AllGuiTextures.PLAYER_INVENTORY.render(graphics, x, y);
		graphics.text(font, playerInventoryTitle, x + 8, y + 6, 0x404040, false);
	}

	private static final int NEW_MOUSE_CLICKED = 1 << 0;
	private static final int LEGACY_MOUSE_CLICKED = 1 << 1;
	private static final int NEW_MOUSE_RELEASED = 1 << 2;
	private static final int LEGACY_MOUSE_RELEASED = 1 << 3;
	private static final int NEW_MOUSE_DRAGGED = 1 << 4;
	private static final int LEGACY_MOUSE_DRAGGED = 1 << 5;
	private static final int NEW_KEY_PRESSED = 1 << 6;
	private static final int LEGACY_KEY_PRESSED = 1 << 7;
	private static final int NEW_KEY_RELEASED = 1 << 8;
	private static final int LEGACY_KEY_RELEASED = 1 << 9;
	private static final int NEW_CHAR_TYPED = 1 << 10;
	private static final int LEGACY_CHAR_TYPED = 1 << 11;

	private static final ClassValue<Integer> INPUT_OVERRIDE_MASK = new ClassValue<>() {
		@Override
		protected Integer computeValue(Class<?> type) {
			int mask = 0;
			if (overridesBelow(type, "mouseClicked", MouseButtonEvent.class, boolean.class))
				mask |= NEW_MOUSE_CLICKED;
			if (overridesBelow(type, "mouseClicked", double.class, double.class, int.class))
				mask |= LEGACY_MOUSE_CLICKED;
			if (overridesBelow(type, "mouseReleased", MouseButtonEvent.class))
				mask |= NEW_MOUSE_RELEASED;
			if (overridesBelow(type, "mouseReleased", double.class, double.class, int.class))
				mask |= LEGACY_MOUSE_RELEASED;
			if (overridesBelow(type, "mouseDragged", MouseButtonEvent.class, double.class, double.class))
				mask |= NEW_MOUSE_DRAGGED;
			if (overridesBelow(type, "mouseDragged", double.class, double.class, int.class, double.class, double.class))
				mask |= LEGACY_MOUSE_DRAGGED;
			if (overridesBelow(type, "keyPressed", KeyEvent.class))
				mask |= NEW_KEY_PRESSED;
			if (overridesBelow(type, "keyPressed", int.class, int.class, int.class))
				mask |= LEGACY_KEY_PRESSED;
			if (overridesBelow(type, "keyReleased", KeyEvent.class))
				mask |= NEW_KEY_RELEASED;
			if (overridesBelow(type, "keyReleased", int.class, int.class, int.class))
				mask |= LEGACY_KEY_RELEASED;
			if (overridesBelow(type, "charTyped", CharacterEvent.class))
				mask |= NEW_CHAR_TYPED;
			if (overridesBelow(type, "charTyped", char.class, int.class))
				mask |= LEGACY_CHAR_TYPED;
			return mask;
		}
	};

	private static boolean overridesBelow(Class<?> type, String name, Class<?>... params) {
		for (Class<?> c = type; c != null && c != AbstractSimiContainerScreen.class; c = c.getSuperclass()) {
			try {
				c.getDeclaredMethod(name, params);
				return true;
			} catch (NoSuchMethodException ignored) {
			}
		}
		return false;
	}

	private boolean dispatchingMouseClicked;
	private MouseButtonEvent activeMouseClickedEvent;
	private boolean activeMouseClickedDouble;

	private boolean dispatchingMouseReleased;
	private MouseButtonEvent activeMouseReleasedEvent;

	private boolean dispatchingMouseDragged;
	private MouseButtonEvent activeMouseDraggedEvent;

	private boolean dispatchingKeyPressed;
	private KeyEvent activeKeyPressedEvent;

	private boolean dispatchingKeyReleased;
	private KeyEvent activeKeyReleasedEvent;

	private boolean dispatchingCharTyped;
	private CharacterEvent activeCharTypedEvent;

	private boolean shouldBridgeLegacy(int newBit, int legacyBit, boolean alreadyDispatching) {
		if (alreadyDispatching)
			return false;
		int mask = INPUT_OVERRIDE_MASK.get(getClass());
		return (mask & newBit) == 0 && (mask & legacyBit) != 0;
	}

	private static boolean matchesMouseEvent(MouseButtonEvent candidate, MouseButtonEvent active) {
		return active != null && candidate.x() == active.x() && candidate.y() == active.y()
			&& candidate.button() == active.button();
	}

	private static boolean matchesKeyEvent(KeyEvent candidate, KeyEvent active) {
		return active != null && candidate.key() == active.key() && candidate.scancode() == active.scancode()
			&& candidate.modifiers() == active.modifiers();
	}

	private boolean handleKeyPressedDefault(KeyEvent event) {
		if (getFocused() instanceof EditBox && event.key() != GLFW.GLFW_KEY_ESCAPE)
			return getFocused().keyPressed(event);
		return super.keyPressed(event);
	}

	private boolean handleMouseClickedDefault(MouseButtonEvent event, boolean doubleClick) {
		if (getFocused() != null && !getFocused().isMouseOver(event.x(), event.y()))
			setFocused(null);
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (shouldBridgeLegacy(NEW_KEY_PRESSED, LEGACY_KEY_PRESSED, dispatchingKeyPressed)) {
			dispatchingKeyPressed = true;
			activeKeyPressedEvent = event;
			try {
				return this.keyPressed(event.key(), event.scancode(), event.modifiers());
			} finally {
				dispatchingKeyPressed = false;
				activeKeyPressedEvent = null;
			}
		}
		if (dispatchingKeyPressed && matchesKeyEvent(event, activeKeyPressedEvent)) {
			return handleKeyPressedDefault(activeKeyPressedEvent);
		}
		return handleKeyPressedDefault(event);
	}

	public boolean keyPressed(int pKeyCode, int pScanCode, int pModifiers) {
		if (dispatchingKeyPressed && activeKeyPressedEvent != null && activeKeyPressedEvent.key() == pKeyCode
			&& activeKeyPressedEvent.scancode() == pScanCode && activeKeyPressedEvent.modifiers() == pModifiers) {
			return handleKeyPressedDefault(activeKeyPressedEvent);
		}
		return handleKeyPressedDefault(new KeyEvent(pKeyCode, pScanCode, pModifiers));
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (shouldBridgeLegacy(NEW_KEY_RELEASED, LEGACY_KEY_RELEASED, dispatchingKeyReleased)) {
			dispatchingKeyReleased = true;
			activeKeyReleasedEvent = event;
			try {
				return this.keyReleased(event.key(), event.scancode(), event.modifiers());
			} finally {
				dispatchingKeyReleased = false;
				activeKeyReleasedEvent = null;
			}
		}
		if (dispatchingKeyReleased && matchesKeyEvent(event, activeKeyReleasedEvent)) {
			return super.keyReleased(activeKeyReleasedEvent);
		}
		return super.keyReleased(event);
	}

	public boolean keyReleased(int pKeyCode, int pScanCode, int pModifiers) {
		if (dispatchingKeyReleased && activeKeyReleasedEvent != null && activeKeyReleasedEvent.key() == pKeyCode
			&& activeKeyReleasedEvent.scancode() == pScanCode && activeKeyReleasedEvent.modifiers() == pModifiers) {
			return super.keyReleased(activeKeyReleasedEvent);
		}
		return super.keyReleased(new KeyEvent(pKeyCode, pScanCode, pModifiers));
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (shouldBridgeLegacy(NEW_CHAR_TYPED, LEGACY_CHAR_TYPED, dispatchingCharTyped)) {
			dispatchingCharTyped = true;
			activeCharTypedEvent = event;
			try {
				return this.charTyped((char) event.codepoint(), 0);
			} finally {
				dispatchingCharTyped = false;
				activeCharTypedEvent = null;
			}
		}
		if (dispatchingCharTyped && activeCharTypedEvent != null && event.codepoint() == activeCharTypedEvent.codepoint()) {
			return super.charTyped(activeCharTypedEvent);
		}
		return super.charTyped(event);
	}

	public boolean charTyped(char pCodePoint, int pModifiers) {
		if (dispatchingCharTyped && activeCharTypedEvent != null && activeCharTypedEvent.codepoint() == pCodePoint) {
			return super.charTyped(activeCharTypedEvent);
		}
		return super.charTyped(new CharacterEvent(pCodePoint));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (shouldBridgeLegacy(NEW_MOUSE_CLICKED, LEGACY_MOUSE_CLICKED, dispatchingMouseClicked)) {
			dispatchingMouseClicked = true;
			activeMouseClickedEvent = event;
			activeMouseClickedDouble = doubleClick;
			try {
				return this.mouseClicked(event.x(), event.y(), event.button());
			} finally {
				dispatchingMouseClicked = false;
				activeMouseClickedEvent = null;
				activeMouseClickedDouble = false;
			}
		}
		if (dispatchingMouseClicked && matchesMouseEvent(event, activeMouseClickedEvent)) {
			return handleMouseClickedDefault(activeMouseClickedEvent, activeMouseClickedDouble);
		}
		return handleMouseClickedDefault(event, doubleClick);
	}

	public boolean mouseClicked(double pMouseX, double pMouseY, int pButton) {
		if (dispatchingMouseClicked && activeMouseClickedEvent != null && activeMouseClickedEvent.x() == pMouseX
			&& activeMouseClickedEvent.y() == pMouseY && activeMouseClickedEvent.button() == pButton) {
			return handleMouseClickedDefault(activeMouseClickedEvent, activeMouseClickedDouble);
		}
		return handleMouseClickedDefault(new MouseButtonEvent(pMouseX, pMouseY, new MouseButtonInfo(pButton, 0)), false);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (shouldBridgeLegacy(NEW_MOUSE_RELEASED, LEGACY_MOUSE_RELEASED, dispatchingMouseReleased)) {
			dispatchingMouseReleased = true;
			activeMouseReleasedEvent = event;
			try {
				return this.mouseReleased(event.x(), event.y(), event.button());
			} finally {
				dispatchingMouseReleased = false;
				activeMouseReleasedEvent = null;
			}
		}
		if (dispatchingMouseReleased && matchesMouseEvent(event, activeMouseReleasedEvent)) {
			return super.mouseReleased(activeMouseReleasedEvent);
		}
		return super.mouseReleased(event);
	}

	public boolean mouseReleased(double pMouseX, double pMouseY, int pButton) {
		if (dispatchingMouseReleased && activeMouseReleasedEvent != null && activeMouseReleasedEvent.x() == pMouseX
			&& activeMouseReleasedEvent.y() == pMouseY && activeMouseReleasedEvent.button() == pButton) {
			return super.mouseReleased(activeMouseReleasedEvent);
		}
		return super.mouseReleased(new MouseButtonEvent(pMouseX, pMouseY, new MouseButtonInfo(pButton, 0)));
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (shouldBridgeLegacy(NEW_MOUSE_DRAGGED, LEGACY_MOUSE_DRAGGED, dispatchingMouseDragged)) {
			dispatchingMouseDragged = true;
			activeMouseDraggedEvent = event;
			try {
				return this.mouseDragged(event.x(), event.y(), event.button(), dragX, dragY);
			} finally {
				dispatchingMouseDragged = false;
				activeMouseDraggedEvent = null;
			}
		}
		if (dispatchingMouseDragged && matchesMouseEvent(event, activeMouseDraggedEvent)) {
			return super.mouseDragged(activeMouseDraggedEvent, dragX, dragY);
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	public boolean mouseDragged(double pMouseX, double pMouseY, int pButton, double dragX, double dragY) {
		if (dispatchingMouseDragged && activeMouseDraggedEvent != null && activeMouseDraggedEvent.x() == pMouseX
			&& activeMouseDraggedEvent.y() == pMouseY && activeMouseDraggedEvent.button() == pButton) {
			return super.mouseDragged(activeMouseDraggedEvent, dragX, dragY);
		}
		return super.mouseDragged(new MouseButtonEvent(pMouseX, pMouseY, new MouseButtonInfo(pButton, 0)), dragX, dragY);
	}

	@Override
	public GuiEventListener getFocused() {
		GuiEventListener focused = super.getFocused();
		if (focused instanceof AbstractWidget && !((AbstractWidget) focused).isFocused())
			focused = null;
		setFocused(focused);
		return focused;
	}

	/**
	 * Used for moving JEI out of the way of extra things like block renders.
	 *
	 * @return the space that the GUI takes up outside the normal rectangle defined
	 *         by {@link ContainerScreen}.
	 */
	public List<Rect2i> getExtraAreas() {
		return Collections.emptyList();
	}

	@Deprecated
	protected void debugWindowArea(GuiGraphicsExtractor graphics) {
		graphics.fill(leftPos + imageWidth, topPos + imageHeight, leftPos, topPos, 0xD3D3D3D3);
	}

	@Deprecated
	protected void debugExtraAreas(GuiGraphicsExtractor graphics) {
		for (Rect2i area : getExtraAreas()) {
			graphics.fill(area.getX() + area.getWidth(), area.getY() + area.getHeight(), area.getX(), area.getY(),
				0xD3D3D3D3);
		}
	}

	protected void playUiSound(SoundEvent sound, float volume, float pitch) {
		Minecraft.getInstance()
			.getSoundManager()
			.play(SimpleSoundInstance.forUI(sound, pitch, volume * 0.25f));
	}

}
