package com.luneruniverse.minecraft.mod.nbteditor.multiversion.nbt;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

/**
 * Helper class to work with NbtCompound in 1.21.11+ where getter methods return Optional.
 * This provides the old API behavior where methods return default values instead of Optional.
 */
public class NbtCompoundHelper {

	public static String getString(NbtCompound nbt, String key) {
		return nbt.getString(key).orElse("");
	}

	public static int getInt(NbtCompound nbt, String key) {
		return nbt.getInt(key).orElse(0);
	}

	public static double getDouble(NbtCompound nbt, String key) {
		return nbt.getDouble(key).orElse(0.0);
	}

	public static boolean getBoolean(NbtCompound nbt, String key) {
		return nbt.getBoolean(key).orElse(false);
	}

	public static float getFloat(NbtCompound nbt, String key) {
		return nbt.getFloat(key).orElse(0.0f);
	}

	public static long getLong(NbtCompound nbt, String key) {
		return nbt.getLong(key).orElse(0L);
	}

	public static byte getByte(NbtCompound nbt, String key) {
		return nbt.getByte(key).orElse((byte) 0);
	}

	public static short getShort(NbtCompound nbt, String key) {
		return nbt.getShort(key).orElse((short) 0);
	}

	public static NbtCompound getCompound(NbtCompound nbt, String key) {
		return nbt.getCompound(key).orElse(new NbtCompound());
	}

	public static NbtList getList(NbtCompound nbt, String key, int type) {
		// 1.21.11: getList takes only key parameter and returns Optional
		return nbt.getList(key).orElse(new NbtList());
	}

	public static byte[] getByteArray(NbtCompound nbt, String key) {
		return nbt.getByteArray(key).orElse(new byte[0]);
	}

	public static int[] getIntArray(NbtCompound nbt, String key) {
		return nbt.getIntArray(key).orElse(new int[0]);
	}

	public static long[] getLongArray(NbtCompound nbt, String key) {
		return nbt.getLongArray(key).orElse(new long[0]);
	}

}
