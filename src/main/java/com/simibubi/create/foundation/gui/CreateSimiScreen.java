package com.simibubi.create.foundation.gui;

import net.createmod.catnip.api.client.gui.AbstractSimiScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

/**
 * Local 26.1.2 base class restoring Catnip 1.x windowed AbstractSimiScreen fields and hooks.
 */
public abstract class CreateSimiScreen extends AbstractSimiScreen {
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
		for (Class<?> c = type; c != null && c != CreateSimiScreen.class; c = c.getSuperclass()) {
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
			return super.mouseClicked(activeMouseClickedEvent, activeMouseClickedDouble);
		}
		return super.mouseClicked(event, doubleClick);
	}

	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (dispatchingMouseClicked && activeMouseClickedEvent != null && activeMouseClickedEvent.x() == mouseX
			&& activeMouseClickedEvent.y() == mouseY && activeMouseClickedEvent.button() == button) {
			return super.mouseClicked(activeMouseClickedEvent, activeMouseClickedDouble);
		}
		return super.mouseClicked(new MouseButtonEvent(mouseX, mouseY, new MouseButtonInfo(button, 0)), false);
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

	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (dispatchingMouseReleased && activeMouseReleasedEvent != null && activeMouseReleasedEvent.x() == mouseX
			&& activeMouseReleasedEvent.y() == mouseY && activeMouseReleasedEvent.button() == button) {
			return super.mouseReleased(activeMouseReleasedEvent);
		}
		return super.mouseReleased(new MouseButtonEvent(mouseX, mouseY, new MouseButtonInfo(button, 0)));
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

	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (dispatchingMouseDragged && activeMouseDraggedEvent != null && activeMouseDraggedEvent.x() == mouseX
			&& activeMouseDraggedEvent.y() == mouseY && activeMouseDraggedEvent.button() == button) {
			return super.mouseDragged(activeMouseDraggedEvent, dragX, dragY);
		}
		return super.mouseDragged(new MouseButtonEvent(mouseX, mouseY, new MouseButtonInfo(button, 0)), dragX, dragY);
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
			return super.keyPressed(activeKeyPressedEvent);
		}
		return super.keyPressed(event);
	}

	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (dispatchingKeyPressed && activeKeyPressedEvent != null && activeKeyPressedEvent.key() == keyCode
			&& activeKeyPressedEvent.scancode() == scanCode && activeKeyPressedEvent.modifiers() == modifiers) {
			return super.keyPressed(activeKeyPressedEvent);
		}
		return super.keyPressed(new KeyEvent(keyCode, scanCode, modifiers));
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

	public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
		if (dispatchingKeyReleased && activeKeyReleasedEvent != null && activeKeyReleasedEvent.key() == keyCode
			&& activeKeyReleasedEvent.scancode() == scanCode && activeKeyReleasedEvent.modifiers() == modifiers) {
			return super.keyReleased(activeKeyReleasedEvent);
		}
		return super.keyReleased(new KeyEvent(keyCode, scanCode, modifiers));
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

	public boolean charTyped(char codePoint, int modifiers) {
		if (dispatchingCharTyped && activeCharTypedEvent != null && activeCharTypedEvent.codepoint() == codePoint) {
			return super.charTyped(activeCharTypedEvent);
		}
		return super.charTyped(new CharacterEvent(codePoint));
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
