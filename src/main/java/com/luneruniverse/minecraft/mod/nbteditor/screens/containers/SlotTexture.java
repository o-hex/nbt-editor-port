package com.luneruniverse.minecraft.mod.nbteditor.screens.containers;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;

import net.minecraft.util.Identifier;

public final class SlotTexture {

	public static final Identifier HELMET = IdentifierInst.of("minecraft", "container/slot/helmet");
	public static final Identifier CHESTPLATE = IdentifierInst.of("minecraft", "container/slot/chestplate");
	public static final Identifier LEGGINGS = IdentifierInst.of("minecraft", "container/slot/leggings");
	public static final Identifier BOOTS = IdentifierInst.of("minecraft", "container/slot/boots");

	public static final Identifier SADDLE = IdentifierInst.of("minecraft", "container/slot/saddle");
	public static final Identifier HORSE_ARMOR = IdentifierInst.of("minecraft", "container/slot/horse_armor");
	public static final Identifier LLAMA_ARMOR = IdentifierInst.of("minecraft", "container/slot/llama_armor");

	public static final Identifier SWORD = IdentifierInst.of("minecraft", "container/slot/sword");
	public static final Identifier SHIELD = IdentifierInst.of("minecraft", "container/slot/shield");

	public static final Identifier BREWING_FUEL = IdentifierInst.of("minecraft", "container/slot/brewing_fuel");
	public static final Identifier POTION = IdentifierInst.of("minecraft", "container/slot/potion");

	public static final Identifier[] EQUIPMENT = new Identifier[] {
			HELMET, CHESTPLATE, LEGGINGS, BOOTS, SWORD, SHIELD, HORSE_ARMOR, SADDLE
	};

	public static final Identifier[] BREWING_STAND = new Identifier[] {
			POTION, POTION, POTION, null, BREWING_FUEL
	};

	private SlotTexture() {}

}
