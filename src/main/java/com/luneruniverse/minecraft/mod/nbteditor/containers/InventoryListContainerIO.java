package com.luneruniverse.minecraft.mod.nbteditor.containers;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.NBTManagers;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public class InventoryListContainerIO implements NonItemNBTContainerIO {

	private final String key;
	private final int maxSlots;

	public InventoryListContainerIO(String key, int maxSlots) {
		this.key = key;
		this.maxSlots = maxSlots;
	}

	@Override
	public int getMaxNBTSize(NbtCompound nbt, SourceContainerType source) {
		return maxSlots;
	}

	@Override
	public ItemStack[] readNBT(NbtCompound container, SourceContainerType source) {
		ItemStack[] items = new ItemStack[maxSlots];
		NbtList list = container.getListOrEmpty(key);
		int count = Math.min(list.size(), maxSlots);
		for (int i = 0; i < count; i++) {
			NbtElement el = list.get(i);
			if (el instanceof NbtCompound comp)
				items[i] = NBTManagers.ITEM.deserialize(comp, true);
		}
		return items;
	}

	@Override
	public int writeNBT(NbtCompound container, ItemStack[] contents, SourceContainerType source) {
		NbtList list = new NbtList();
		for (int i = 0; i < Math.min(contents.length, maxSlots); i++) {
			ItemStack item = contents[i];
			if (item != null && !item.isEmpty())
				list.add(item.manager$serialize(true));
		}
		container.put(key, list);
		return maxSlots;
	}

}
