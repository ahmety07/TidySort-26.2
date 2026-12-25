package dev.tidysort;

import com.mojang.blaze3d.platform.InputConstants;
import dev.tidysort.mixin.ContainerScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TidySortClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("TidySort");

	private Config config;
	private Sorter sorter;
	private KeyMapping sortKey;
	private KeyMapping sortAltKey;
	private KeyMapping transferKey;
	private KeyMapping modeKey;

	@Override
	public void onInitializeClient() {
		config = Config.load();
		sorter = new Sorter(config);

		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath("tidysort", "main"));
		sortKey = key("sort", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_MIDDLE, category);
		sortAltKey = key("sort_alt", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, category);
		transferKey = key("transfer", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_T, category);
		modeKey = key("mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category);

		ClientTickEvents.END_CLIENT_TICK.register(sorter::tick);

		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof AbstractContainerScreen<?> container)) return;

			// Returning false stops vanilla from handling the input too.
			ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
				if (sorter.busy()) return false;
				if (!sortKey.matchesMouse(event) && !sortAltKey.matchesMouse(event)) return true;
				Slot hovered = hovered(container);
				if (hovered == null) return true;
				// In creative, middle click on an item keeps its vanilla "clone" action.
				if (event.button() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE && hovered.hasItem()
						&& client.player.hasInfiniteMaterials()) return true;
				return !sorter.sort(client, container, hovered);
			});

			ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
				// Escape must always work; everything else waits.
				if (sorter.busy()) return event.key() == GLFW.GLFW_KEY_ESCAPE;
				// Do not steal letters from text fields.
				if (screen.getFocused() instanceof EditBox) return true;
				if (screen instanceof CreativeModeInventoryScreen creative && !creative.isInventoryOpen()) return true;
				Slot hovered = hovered(container);
				if (sortKey.matches(event) || sortAltKey.matches(event)) {
					return hovered == null || !sorter.sort(client, container, hovered);
				}
				if (transferKey.matches(event)) {
					return hovered == null || !sorter.transfer(client, container, hovered);
				}
				if (modeKey.matches(event)) {
					nextMode(client);
					return false;
				}
				return true;
			});
		});
	}

	private static KeyMapping key(String name, InputConstants.Type type, int code, KeyMapping.Category category) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.tidysort." + name, type, code, category));
	}

	private static Slot hovered(AbstractContainerScreen<?> screen) {
		return ((ContainerScreenAccessor) screen).tidysort$hoveredSlot();
	}

	private void nextMode(Minecraft client) {
		Config.Mode[] modes = Config.Mode.values();
		config.mode = modes[(config.mode.ordinal() + 1) % modes.length];
		config.save();
		client.player.sendOverlayMessage(Component.translatable("tidysort.mode",
				Component.translatable("tidysort.mode." + config.mode.name().toLowerCase(java.util.Locale.ROOT))));
	}
}
