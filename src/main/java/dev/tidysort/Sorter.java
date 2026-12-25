package dev.tidysort;

import dev.tidysort.mixin.ContainerScreenAccessor;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Finds the slots to work on and feeds the clicks to the game a few per tick. */
public final class Sorter {
	private record Click(Slot slot, ContainerInput input) {}

	/** The part of the screen a slot belongs to. */
	private enum Area { CONTAINER, INVENTORY, HOTBAR, NONE }

	private final Config config;
	private final ArrayDeque<Click> queue = new ArrayDeque<>();
	private AbstractContainerScreen<?> screen;

	public Sorter(Config config) {
		this.config = config;
	}

	public boolean busy() {
		return !queue.isEmpty();
	}

	public void tick(Minecraft client) {
		if (queue.isEmpty()) return;
		if (client.gui.screen() != screen) {
			// Screen closed: the server returns any carried item to the inventory.
			queue.clear();
			return;
		}
		for (int i = 0; i < config.clicksPerTick && !queue.isEmpty(); i++) {
			Click click = queue.poll();
			if (config.debug) {
				TidySortClient.LOGGER.info("click slot={} input={}", click.slot().index, click.input());
			}
			((ContainerScreenAccessor) screen)
					.tidysort$slotClicked(click.slot(), click.slot().index, 0, click.input());
		}
	}

	public boolean sort(Minecraft client, AbstractContainerScreen<?> current, Slot hovered) {
		Area area = areaOf(client, current, hovered);
		if (area == Area.NONE || !ready(client, current)) return false;

		List<Slot> slots = new ArrayList<>();
		for (Slot slot : slotsIn(client, current, area)) {
			// Clicking a bundle puts items inside it, so bundles stay where they are.
			if (!slot.mayPickup(client.player) || isBundle(slot.getItem())) continue;
			slots.add(slot);
		}

		// One sample per distinct item, ordered by the chosen mode.
		List<ItemStack> kinds = new ArrayList<>();
		List<Integer> totals = new ArrayList<>();
		for (Slot slot : slots) {
			ItemStack stack = slot.getItem();
			if (stack.isEmpty()) continue;
			// Skip filtered containers where an item could not be moved around.
			if (!slot.mayPlace(stack)) return false;
			int k = indexOf(kinds, stack);
			if (k < 0) {
				kinds.add(stack.copy());
				totals.add(stack.getCount());
			} else {
				totals.set(k, totals.get(k) + stack.getCount());
			}
		}
		List<Integer> order = new ArrayList<>();
		for (int k = 0; k < kinds.size(); k++) order.add(k);
		Comparator<Integer> byName = Comparator
				.comparing((Integer k) -> kinds.get(k).getHoverName().getString(), String.CASE_INSENSITIVE_ORDER)
				.thenComparing(k -> BuiltInRegistries.ITEM.getKey(kinds.get(k).getItem()).toString());
		order.sort(switch (config.mode) {
			case NAME -> byName;
			case ID -> Comparator.comparingInt((Integer k) -> Item.getId(kinds.get(k).getItem()));
			case COUNT -> Comparator.comparingInt((Integer k) -> totals.get(k)).reversed().thenComparing(byName);
		});

		SortPlanner.Stack[] snapshot = new SortPlanner.Stack[slots.size()];
		for (int i = 0; i < slots.size(); i++) {
			ItemStack stack = slots.get(i).getItem();
			if (stack.isEmpty()) continue;
			snapshot[i] = new SortPlanner.Stack(
					order.indexOf(indexOf(kinds, stack)), stack.getCount(), slots.get(i).getMaxStackSize(stack));
		}

		screen = current;
		for (int i : SortPlanner.plan(snapshot)) {
			queue.add(new Click(slots.get(i), ContainerInput.PICKUP));
		}
		return true;
	}

	/** Shift-clicks every item on this side that the other side already holds. */
	public boolean transfer(Minecraft client, AbstractContainerScreen<?> current, Slot hovered) {
		Area from = areaOf(client, current, hovered);
		if (from == Area.NONE || current instanceof CreativeModeInventoryScreen || !ready(client, current)) {
			return false;
		}
		List<ItemStack> there = new ArrayList<>();
		for (Slot slot : current.getMenu().slots) {
			Area area = areaOf(client, current, slot);
			boolean otherSide = from == Area.CONTAINER
					? area == Area.INVENTORY || area == Area.HOTBAR
					: area == Area.CONTAINER;
			if (otherSide && slot.hasItem()) there.add(slot.getItem());
		}
		screen = current;
		for (Slot slot : slotsIn(client, current, from)) {
			if (slot.hasItem() && slot.mayPickup(client.player) && indexOf(there, slot.getItem()) >= 0) {
				queue.add(new Click(slot, ContainerInput.QUICK_MOVE));
			}
		}
		return true;
	}

	private boolean ready(Minecraft client, AbstractContainerScreen<?> current) {
		if (busy()) return false;
		if (!current.getMenu().getCarried().isEmpty()) {
			client.player.sendOverlayMessage(Component.translatable("tidysort.busy_cursor"));
			return false;
		}
		return true;
	}

	private static List<Slot> slotsIn(Minecraft client, AbstractContainerScreen<?> current, Area area) {
		List<Slot> result = new ArrayList<>();
		for (Slot slot : current.getMenu().slots) {
			if (areaOf(client, current, slot) == area) result.add(slot);
		}
		return result;
	}

	private static Area areaOf(Minecraft client, AbstractContainerScreen<?> current, Slot slot) {
		Container container = slot.container;
		Inventory inventory = client.player.getInventory();
		if (current instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()) {
			// These slots wrap the survival inventory menu, in the same order:
			// 9-35 is the main inventory and 36-44 the hotbar.
			if (container != inventory) return Area.NONE;
			int position = current.getMenu().slots.indexOf(slot);
			if (position >= 9 && position < 36) return Area.INVENTORY;
			return position >= 36 && position < 45 ? Area.HOTBAR : Area.NONE;
		}
		if (container == inventory) {
			int index = slot.getContainerSlot();
			if (index < 9) return Area.HOTBAR;
			return index < 36 ? Area.INVENTORY : Area.NONE;
		}
		// The creative item list is not a real container.
		if (current instanceof CreativeModeInventoryScreen) return Area.NONE;
		// Leave crafting grids, furnaces, anvils and the like alone.
		boolean storage = current.getMenu() instanceof HopperMenu
				? container.getContainerSize() == 5
				: container.getContainerSize() >= 9
						&& !(container instanceof net.minecraft.world.inventory.CraftingContainer);
		return storage ? Area.CONTAINER : Area.NONE;
	}

	private static boolean isBundle(ItemStack stack) {
		return stack.has(DataComponents.BUNDLE_CONTENTS);
	}

	private static int indexOf(List<ItemStack> list, ItemStack stack) {
		for (int i = 0; i < list.size(); i++) {
			if (ItemStack.isSameItemSameComponents(list.get(i), stack)) return i;
		}
		return -1;
	}
}
