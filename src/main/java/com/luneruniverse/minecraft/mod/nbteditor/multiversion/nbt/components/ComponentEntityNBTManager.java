package com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.components;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.Attempt;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt.NBTManager;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.storage.NbtReadView;
import net.minecraft.storage.NbtWriteView;
import net.minecraft.util.ErrorReporter;

public class ComponentEntityNBTManager implements NBTManager<Entity> {

	@Override
	public Attempt<NbtCompound> trySerialize(Entity subject) {
		NbtWriteView view = NbtWriteView.create(ErrorReporter.EMPTY);
		view.putString("id", EntityType.getId(subject.getType()).toString());
		subject.writeData(view);
		return new Attempt<>(view.getNbt());
	}

	@Override
	public boolean hasNbt(Entity subject) {
		return true;
	}
	@Override
	public NbtCompound getNbt(Entity subject) {
		NbtWriteView view = NbtWriteView.create(ErrorReporter.EMPTY);
		subject.writeData(view);
		return view.getNbt();
	}
	@Override
	public NbtCompound getOrCreateNbt(Entity subject) {
		return getNbt(subject);
	}
	@Override
	public void setNbt(Entity subject, NbtCompound nbt) {
		subject.readData(NbtReadView.create(ErrorReporter.EMPTY, subject.getRegistryManager(), nbt));
	}

}
