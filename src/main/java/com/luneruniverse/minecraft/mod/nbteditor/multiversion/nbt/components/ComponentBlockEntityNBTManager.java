package com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.components;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.DynamicRegistryManagerHolder;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.Attempt;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.NBTManager;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.NbtReadView;
import net.minecraft.util.ErrorReporter;

public class ComponentBlockEntityNBTManager implements NBTManager<BlockEntity> {

	@Override
	public Attempt<NbtCompound> trySerialize(BlockEntity subject) {
		// 1.21.11: createNbtWithIdentifyingData handles all serialization
		RegistryWrapper.WrapperLookup registryLookup = DynamicRegistryManagerHolder.get();
		NbtCompound output = subject.createNbtWithIdentifyingData(registryLookup);
		return new Attempt<>(output, null);
	}

	@Override
	public boolean hasNbt(BlockEntity subject) {
		return true;
	}
	@Override
	public NbtCompound getNbt(BlockEntity subject) {
		return subject.createNbt(DynamicRegistryManagerHolder.get());
	}
	@Override
	public NbtCompound getOrCreateNbt(BlockEntity subject) {
		return getNbt(subject);
	}
	@Override
	public void setNbt(BlockEntity subject, NbtCompound nbt) {
		RegistryWrapper.WrapperLookup registryLookup = DynamicRegistryManagerHolder.get();
		// 1.21.11: use readData with NbtReadView
		subject.readData(NbtReadView.create(ErrorReporter.EMPTY, registryLookup, nbt));
	}

}
