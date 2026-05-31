package com.luneruniverse.minecraft.mod.nbteditor.multiversion.mixin.toggled;

import java.util.function.BiFunction;
import java.util.function.UnaryOperator;

import org.spongepowered.asm.mixin.Mixin;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVComponentType;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.MVItemStackParent;

import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;

@Mixin(ItemStack.class)
public class ItemStackMixin implements MVItemStackParent {
	@Override
	public boolean contains(MVComponentType<?> type) {
		// Handle null component types (removed in certain versions)
		Object internalValue = type.getInternalValueOrNull();
		if (internalValue == null) return false;
		return ((ItemStack) (Object) this).contains((ComponentType<?>) internalValue);
	}
	@SuppressWarnings("unchecked")
	@Override
	public <T> T get(MVComponentType<T> type) {
		// Handle null component types (removed in certain versions)
		Object internalValue = type.getInternalValueOrNull();
		if (internalValue == null) return null;
		return ((ItemStack) (Object) this).get((ComponentType<T>) internalValue);
	}
	@SuppressWarnings("unchecked")
	@Override
	public <T> T getOrDefault(MVComponentType<T> type, T fallback) {
		// Handle null component types (removed in certain versions)
		Object internalValue = type.getInternalValueOrNull();
		if (internalValue == null) return fallback;
		return ((ItemStack) (Object) this).getOrDefault((ComponentType<T>) internalValue, fallback);
	}
	@SuppressWarnings("unchecked")
	@Override
	public <T> T set(MVComponentType<T> type, T value) {
		// Handle null component types (removed in certain versions)
		Object internalValue = type.getInternalValueOrNull();
		if (internalValue == null) return null;
		return ((ItemStack) (Object) this).set((ComponentType<T>) internalValue, value);
	}
	@SuppressWarnings("unchecked")
	@Override
	public <T> T apply(MVComponentType<T> type, T defaultValue, UnaryOperator<T> applier) {
		// Handle null component types (removed in certain versions)
		Object internalValue = type.getInternalValueOrNull();
		if (internalValue == null) return defaultValue;
		return ((ItemStack) (Object) this).apply((ComponentType<T>) internalValue, defaultValue, applier);
	}
	@SuppressWarnings("unchecked")
	@Override
	public <T, U> T apply(MVComponentType<T> type, T defaultValue, U change, BiFunction<T, U, T> applier) {
		// Handle null component types (removed in certain versions)
		Object internalValue = type.getInternalValueOrNull();
		if (internalValue == null) return defaultValue;
		return ((ItemStack) (Object) this).apply((ComponentType<T>) internalValue, defaultValue, change, applier);
	}
	@SuppressWarnings("unchecked")
	@Override
	public <T> T remove(MVComponentType<T> type) {
		// Handle null component types (removed in certain versions)
		Object internalValue = type.getInternalValueOrNull();
		if (internalValue == null) return null;
		return ((ItemStack) (Object) this).remove((ComponentType<T>) internalValue);
	}
}
