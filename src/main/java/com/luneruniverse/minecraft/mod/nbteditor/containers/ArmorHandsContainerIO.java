package com.luneruniverse.minecraft.mod.nbteditor.containers;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.NBTManagers;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

public class ArmorHandsContainerIO implements NonItemNBTContainerIO {

	public static final String[] SLOT_KEYS = {
			"head", "chest", "legs", "feet", "mainhand", "offhand", "body", "saddle"
	};
	public static final String[] SLOT_SHORT = {
			"H", "C", "L", "F", "M", "O", "B", "S"
	};
	public static final String[] SLOT_NAMES = {
			"Head", "Chest", "Legs", "Feet", "Mainhand", "Offhand", "Body", "Saddle"
	};

	@Override
	public int getMaxNBTSize(NbtCompound nbt, SourceContainerType source) {
		return SLOT_KEYS.length;
	}

	@Override
	public ItemStack[] readNBT(NbtCompound container, SourceContainerType source) {
		ItemStack[] items = new ItemStack[SLOT_KEYS.length];

		if (container.contains("equipment")) {
			NbtCompound equip = container.getCompound("equipment").orElse(new NbtCompound());
			for (int i = 0; i < SLOT_KEYS.length; i++) {
				if (equip.contains(SLOT_KEYS[i]))
					items[i] = NBTManagers.ITEM.deserialize(equip.getCompound(SLOT_KEYS[i]).orElse(new NbtCompound()), true);
				else
					items[i] = ItemStack.EMPTY;
			}
			return items;
		}

		// Legacy pre-1.21.5 fallback
		NbtList armorItemsNbt = container.getListOrEmpty("ArmorItems");
		for (int i = 0; i < armorItemsNbt.size() && i < 4; i++)
			items[3 - i] = NBTManagers.ITEM.deserialize(armorItemsNbt.getCompound(i).orElse(new NbtCompound()), true);

		NbtList handItemsNbt = container.getListOrEmpty("HandItems");
		for (int i = 0; i < handItemsNbt.size() && i < 2; i++)
			items[4 + i] = NBTManagers.ITEM.deserialize(handItemsNbt.getCompound(i).orElse(new NbtCompound()), true);

		for (int i = 0; i < items.length; i++) {
			if (items[i] == null)
				items[i] = ItemStack.EMPTY;
		}
		return items;
	}

	@Override
	public int writeNBT(NbtCompound container, ItemStack[] contents, SourceContainerType source) {
		NbtCompound equip = new NbtCompound();
		for (int i = 0; i < SLOT_KEYS.length; i++) {
			ItemStack item = (i < contents.length && contents[i] != null) ? contents[i] : ItemStack.EMPTY;
			if (!item.isEmpty())
				equip.put(SLOT_KEYS[i], item.manager$serialize(true));
		}

		container.remove("ArmorItems");
		container.remove("HandItems");
		if (equip.isEmpty())
			container.remove("equipment");
		else
			container.put("equipment", equip);

		return SLOT_KEYS.length;
	}

}
