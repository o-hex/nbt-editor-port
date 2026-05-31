package com.luneruniverse.minecraft.mod.nbteditor.tagreferences.specific;

import java.util.Optional;

import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.general.TagReference;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;

public class GameProfileNameNBTTagReference implements TagReference<Optional<String>, NbtCompound> {
	
	@Override
	public Optional<String> get(NbtCompound object) {
		// 1.21.11: contains(String, byte) removed, getString/getCompound return Optional
		if (object.contains("SkullOwner") && object.get("SkullOwner").getType() == NbtElement.STRING_TYPE)
			return object.getString("SkullOwner");
		if (object.contains("SkullOwner") && object.get("SkullOwner").getType() == NbtElement.COMPOUND_TYPE) {
			Optional<NbtCompound> skullOwnerOpt = object.getCompound("SkullOwner");
			if (skullOwnerOpt.isEmpty())
				return Optional.empty();
			NbtCompound skullOwner = skullOwnerOpt.get();
			if (skullOwner.contains("Name") && skullOwner.get("Name").getType() == NbtElement.STRING_TYPE)
				return skullOwner.getString("Name");
			return Optional.empty();
		}
		return Optional.empty();
	}
	
	@Override
	public void set(NbtCompound object, Optional<String> value) {
		value.ifPresentOrElse(name -> object.putString("SkullOwner", name), () -> object.remove("SkullOwner"));
	}
	
}
