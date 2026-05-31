package com.luneruniverse.minecraft.mod.nbteditor.tagreferences.specific.data;

import java.util.function.Supplier;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVComponentType;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.Version;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.NBTManagers;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.general.ComponentTagReference;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.general.TagReference;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.specific.HideFlagsNBTTagReference;

import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Unit;

public enum HideFlag implements TagReference<Boolean, ItemStack> {
	// 1.21.11: showInTooltip removed from most components
	// These flags now just check for component presence
	ENCHANTMENTS(TextInst.translatable("nbteditor.hide_flags.enchantments"), 1,
			getObjectComponent(MVComponentType.ENCHANTMENTS)),
	ATTRIBUTE_MODIFIERS(TextInst.translatable("nbteditor.hide_flags.attribute_modifiers"), 2,
			getObjectComponent(MVComponentType.ATTRIBUTE_MODIFIERS)),
	// UNBREAKABLE component changed to Unit in 1.21.11 - no showInTooltip
	UNBREAKABLE(TextInst.translatable("nbteditor.hide_flags.unbreakable"), 4,
			getUnitComponent(MVComponentType.UNBREAKABLE)),
	// BlockPredicatesChecker replaced in 1.21.11
	CAN_BREAK(TextInst.translatable("nbteditor.hide_flags.can_" + (NBTManagers.COMPONENTS_EXIST ? "break" : "destroy")), 8,
			getObjectComponent(MVComponentType.CAN_BREAK)),
	CAN_PLACE_ON(TextInst.translatable("nbteditor.hide_flags.can_place_on"), 16,
			getObjectComponent(MVComponentType.CAN_PLACE_ON)),
	MISC(TextInst.translatable("nbteditor.hide_flags.misc"), 32,
			() -> ComponentTagReference.forExistance(MVComponentType.HIDE_ADDITIONAL_TOOLTIP)),
	DYED_COLOR(TextInst.translatable("nbteditor.hide_flags.dyed_color"), 64,
			getObjectComponent(MVComponentType.DYED_COLOR)),

	TOOLTIP(TextInst.translatable("nbteditor.hide_flags.tooltip"), -1,
			() -> ComponentTagReference.forExistance(MVComponentType.HIDE_TOOLTIP)),
	/**
	 * Was previously covered by MISC
	 */
	STORED_ENCHANTMENTS(TextInst.translatable("nbteditor.hide_flags.stored_enchantments"), -1,
			getObjectComponent(MVComponentType.STORED_ENCHANTMENTS)),
	TRIM(TextInst.translatable("nbteditor.hide_flags.trim"), -1,
			getObjectComponent(MVComponentType.TRIM)),

	JUKEBOX_PLAYABLE(TextInst.translatable("nbteditor.hide_flags.jukebox_playable"), "1.20.6", "1.21.0",
			getObjectComponent(MVComponentType.JUKEBOX_PLAYABLE));

	// 1.21.11: showInTooltip removed from components

	// For Unit-based components (like UNBREAKABLE in 1.21.11)
	private static Supplier<ComponentTagReference<Boolean, Unit>> getUnitComponent(MVComponentType<Unit> component) {
		return () -> new ComponentTagReference<>(component,
				null,
				componentValue -> componentValue != null,
				(componentValue, value) -> (value != null && value) ? Unit.INSTANCE : null)
				.passNullValue();
	}

	// For Object-based components - uses wildcard to accept any component type
	@SuppressWarnings("unchecked")
	private static <C> Supplier<ComponentTagReference<Boolean, C>> getObjectComponent(MVComponentType<C> component) {
		return () -> new ComponentTagReference<>(component,
				null,
				componentValue -> componentValue != null,
				(componentValue, value) -> componentValue) // Can't modify, just return as-is
				.passNullValue();
	}

	private final Text text;
	private final int code;
	private final TagReference<Boolean, ItemStack> tagRef;

	private <C> HideFlag(Text text, int code, Supplier<ComponentTagReference<Boolean, C>> compTagRef) {
		this.text = text;
		this.code = code;
		this.tagRef = NBTManagers.COMPONENTS_EXIST ? compTagRef.get() : new HideFlagsNBTTagReference(this);
	}
	private <C> HideFlag(Text text, String maxMissingVersion, String minVersion, Supplier<ComponentTagReference<Boolean, C>> compTagRef) {
		this.text = text;
		this.code = -1;
		this.tagRef = Version.<TagReference<Boolean, ItemStack>>newSwitch()
				.range(minVersion, null, compTagRef::get)
				.range(null, maxMissingVersion, () -> null)
				.get();
	}

	public Text getText() {
		return text;
	}
	public boolean isInThisVersion() {
		return code > 0 || NBTManagers.COMPONENTS_EXIST && tagRef != null;
	}

	public boolean isEnabled(int code) {
		return (code & this.code) != 0;
	}
	public int set(int code, boolean enabled) {
		return enabled ? (code | this.code) : (code & ~this.code);
	}
	public int toggle(int code) {
		return (code & ~this.code) | (~code & this.code);
	}

	@Override
	public Boolean get(ItemStack object) {
		return tagRef.get(object);
	}
	@Override
	public void set(ItemStack object, Boolean value) {
		tagRef.set(object, value);
	}
}
