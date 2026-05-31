package com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.components;

import java.util.Map;
import java.util.Optional;

import com.luneruniverse.minecraft.mod.nbteditor.misc.MixinLink;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.DynamicRegistryManagerHolder;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.Attempt;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.DeserializableNBTManager;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;

import net.minecraft.component.ComponentChanges;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;

public class ComponentItemNBTManager implements DeserializableNBTManager<ItemStack> {
	
	@Override
	public Attempt<NbtCompound> trySerialize(ItemStack subject) {
		if (subject.isEmpty())
			return new Attempt<>(new NbtCompound());
		
		DataResult<NbtElement> result = ItemStack.CODEC.encodeStart(
				DynamicRegistryManagerHolder.get().getOps(NbtOps.INSTANCE), subject);
		return new Attempt<>(
				result.resultOrPartial().map(nbt -> (NbtCompound) nbt.copy()),
				result.error().map(DataResult.Error::message).orElse(null));
	}
	@Override
	public Attempt<ItemStack> tryDeserialize(NbtCompound nbt) {
		if (nbt.contains("id") && nbt.get("id").getType() == NbtElement.STRING_TYPE &&
				IdentifierInst.of(nbt.getString("id").orElse("")).equals(IdentifierInst.of("minecraft", "air")))
			return new Attempt<>(ItemStack.EMPTY);
		if (nbt.contains("count") && nbt.get("count").getType() == NbtElement.INT_TYPE && nbt.getInt("count").orElse(0) <= 0)
			return new Attempt<>(ItemStack.EMPTY);
		
		DataResult<Pair<ItemStack, NbtElement>> result = ItemStack.OPTIONAL_CODEC.decode(
				DynamicRegistryManagerHolder.get().getOps(NbtOps.INSTANCE), nbt.copy());
		return new Attempt<>(
				result.resultOrPartial().map(Pair::getFirst).map(item -> {
					if (item.contains(DataComponentTypes.MAX_DAMAGE) && item.getOrDefault(DataComponentTypes.MAX_STACK_SIZE, 1) > 1)
						item.remove(DataComponentTypes.MAX_DAMAGE);
					return item;
				}),
				result.error().map(DataResult.Error::message).orElse(null));
	}
	
	@Override
	public boolean hasNbt(ItemStack subject) {
		return !subject.getComponentChanges().isEmpty();
	}
	@Override
	public NbtCompound getNbt(ItemStack subject) {
		try {
			return (NbtCompound) ComponentChanges.CODEC.encodeStart(
					DynamicRegistryManagerHolder.get().getOps(NbtOps.INSTANCE), subject.getComponentChanges()).getOrThrow().copy();
		} catch (ClassCastException e) {
			// 1.21.11: some component types like ENTITY_DATA changed from NbtComponent to TypedEntityData
			// Fall back to encoding components individually, skipping the problematic ones
			NbtCompound result = new NbtCompound();
			for (Map.Entry<ComponentType<?>, Optional<?>> entry : subject.getComponentChanges().entrySet()) {
				try {
					DataResult<NbtElement> encoded = encodeComponent(entry.getKey(), entry.getValue().orElse(null));
					encoded.resultOrPartial().ifPresent(element -> {
						String componentId = entry.getKey().toString();
						if (entry.getValue().isPresent()) {
							result.put(componentId, element);
						}
					});
				} catch (Exception ignored) {
					// Skip components that fail to encode
				}
			}
			return result;
		}
	}
	@Override
	public NbtCompound getOrCreateNbt(ItemStack subject) {
		return getNbt(subject);
	}
	@Override
	public void setNbt(ItemStack subject, NbtCompound nbt) {
		try {
			ComponentChanges components = ComponentChanges.CODEC.decode(
					DynamicRegistryManagerHolder.get().getOps(NbtOps.INSTANCE), nbt.copy()).getPartialOrThrow().getFirst();
			Optional<? extends Integer> maxDamage = components.get(DataComponentTypes.MAX_DAMAGE);
			Optional<? extends Integer> maxStackSize = components.get(DataComponentTypes.MAX_STACK_SIZE);
			if (maxDamage != null && maxDamage.isPresent() &&
					(maxStackSize == null ?
							subject.getDefaultComponents().get(DataComponentTypes.MAX_STACK_SIZE) > 1 :
							maxStackSize.isPresent() && maxStackSize.get() > 1)) {
				components = components.withRemovedIf(component -> component == DataComponentTypes.MAX_DAMAGE);
			}
			MixinLink.setChanges(subject, components);
		} catch (Exception e) {
			// 1.21.11: some component types changed and may fail to decode
			// Just log and continue - better than crashing
			System.err.println("NBTEditor: Failed to set NBT components: " + e.getMessage());
		}
	}
	
	@Override
	public String getNbtString(ItemStack subject) {
		ComponentChanges components = subject.getComponentChanges();
		StringBuilder builder = new StringBuilder("[");
		boolean first = true;
		for (Map.Entry<ComponentType<?>, Optional<?>> entry : components.entrySet()) {
			try {
				if (first)
					first = false;
				else
					builder.append(",");
				entry.getValue().ifPresentOrElse(value -> {
					builder.append(entry.getKey());
					builder.append("=");
					try {
						builder.append(encodeComponent(entry.getKey(), value).getPartialOrThrow());
					} catch (Exception e) {
						// Component encoding failed - use a placeholder
						builder.append("{}");
					}
				}, () -> {
					builder.append("!");
					builder.append(entry.getKey());
				});
			} catch (Exception e) {
				// Skip components that fail
			}
		}
		builder.append(']');
		return builder.toString();
	}
	@SuppressWarnings("unchecked")
	private <T> DataResult<NbtElement> encodeComponent(ComponentType<T> component, Object value) {
		return component.getCodecOrThrow().encodeStart(
				DynamicRegistryManagerHolder.get().getOps(NbtOps.INSTANCE), (T) value);
	}
	
}
