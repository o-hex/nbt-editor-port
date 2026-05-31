package com.luneruniverse.minecraft.mod.nbteditor.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.regex.Pattern;

import com.google.common.collect.Lists;
import com.luneruniverse.minecraft.mod.nbteditor.mixin.StringNbtWriterAccessor;
import com.luneruniverse.minecraft.mod.nbteditor.screens.ConfigScreen;

import net.minecraft.nbt.NbtByte;
import net.minecraft.nbt.NbtByteArray;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtIntArray;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLong;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.nbt.NbtShort;
import net.minecraft.nbt.NbtString;
import net.minecraft.nbt.visitor.StringNbtWriter;

public class StringJsonWriterQuoted extends StringNbtWriter {

	// Pattern for simple NBT names that don't need escaping (alphanumeric, underscore, hyphen, dot, plus)
	// This replaces StringNbtWriter.SIMPLE_NAME which was removed in 1.21.11
	private static final Pattern SIMPLE_NAME = Pattern.compile("[A-Za-z0-9._+-]+");

	/**
	 * Apply this visitor to an NbtElement and return the string representation.
	 * This replaces the removed StringNbtWriter.apply() method in 1.21.11.
	 */
	public String apply(NbtElement element) {
		// Clear the result StringBuilder
		((StringNbtWriterAccessor) this).getResult().setLength(0);
		// Visit the element based on its type
		visitElement(element);
		// Return the result
		return ((StringNbtWriterAccessor) this).getResult().toString();
	}

	/**
	 * Visit an NbtElement by dispatching to the appropriate visit method based on type.
	 */
	private void visitElement(NbtElement element) {
		switch (element.getType()) {
			case NbtElement.BYTE_TYPE -> visitByte((NbtByte) element);
			case NbtElement.SHORT_TYPE -> visitShort((NbtShort) element);
			case NbtElement.INT_TYPE -> visitInt((NbtInt) element);
			case NbtElement.LONG_TYPE -> visitLong((NbtLong) element);
			case NbtElement.FLOAT_TYPE -> visitFloat((NbtFloat) element);
			case NbtElement.DOUBLE_TYPE -> visitDouble((NbtDouble) element);
			case NbtElement.BYTE_ARRAY_TYPE -> visitByteArray((NbtByteArray) element);
			case NbtElement.STRING_TYPE -> visitString((NbtString) element);
			case NbtElement.LIST_TYPE -> visitList((NbtList) element);
			case NbtElement.COMPOUND_TYPE -> visitCompound((NbtCompound) element);
			case NbtElement.INT_ARRAY_TYPE -> visitIntArray((NbtIntArray) element);
			case NbtElement.LONG_ARRAY_TYPE -> visitLongArray((NbtLongArray) element);
			default -> ((StringNbtWriterAccessor) this).getResult().append(element.asString().orElse(""));
		}
	}
	
	@Override
	public void visitByte(NbtByte element) {
		if (element.byteValue() == 0)
			((StringNbtWriterAccessor) this).getResult().append(false);
		else if (element.byteValue() == 1)
			((StringNbtWriterAccessor) this).getResult().append(true);
		else
			super.visitByte(element);
	}
	
	@Override
	public void visitString(NbtString element) {
		// 1.21.11: asString() returns Optional
		String value = element.asString().orElse("");
		((StringNbtWriterAccessor) this).getResult().append(ConfigScreen.isSingleQuotesAllowed() ? NbtString.escape(value) : escape(value));
	}
	
    @Override
    public void visitList(NbtList element) {
		StringBuilder result = ((StringNbtWriterAccessor) this).getResult();

        result.append('[');
        for (int i = 0; i < element.size(); ++i) {
            if (i != 0) {
                result.append(',');
            }
            // Use apply() method to convert element to string
            result.append(new StringJsonWriterQuoted().apply(element.get(i)));
        }
        result.append(']');
    }
	
	@Override
	public void visitCompound(NbtCompound compound) {
		StringBuilder result = ((StringNbtWriterAccessor) this).getResult();

		result.append('{');
        ArrayList<String> list = Lists.newArrayList(compound.getKeys());
        Collections.sort(list);
        for (String string : list) {
            if (result.length() != 1) {
                result.append(',');
            }
            // Use apply() method to convert element to string
            result.append(escapeNameWithQuotes(string)).append(':').append(new StringJsonWriterQuoted().apply(compound.get(string)));
        }
        result.append('}');
	}
	
	private String escapeNameWithQuotes(String str) {
		String output = escapeName(str);
		if (output.startsWith("\"") || output.startsWith("\'"))
			return output;
		return "\"" + output + "\"";
	}
	
	/**
	 * Escape a key name for NBT SNBT format.
	 * Replaces StringNbtWriter.escapeName() which was removed in 1.21.11.
	 */
	protected static String escapeName(String str) {
		// Check if the string matches the simple name pattern (no escaping needed)
		if (SIMPLE_NAME.matcher(str).matches()) {
			// Simple name, no escaping needed
			if (ConfigScreen.isSingleQuotesAllowed()) {
				return str;
			} else {
				return str;
			}
		}
		// Need to escape the string
		if (ConfigScreen.isSingleQuotesAllowed()) {
			return NbtString.escape(str);
		} else {
			return escape(str);
		}
	}
	
	// From NbtString.escape
	// Edited to always use double quotes
	private static String escape(String value) {
		StringBuilder stringBuilder = new StringBuilder(" ");
		int c = 34; // Force using double quotes
		for (int i = 0; i < value.length(); ++i) {
			int d = value.charAt(i);
			if (d == 92) {
				stringBuilder.append('\\');
			} else if (d == 34 || d == 39) {
				if (c == 0) {
					c = d == 34 ? 39 : 34;
				}
				if (c == d) {
					stringBuilder.append('\\');
				}
			}
			stringBuilder.append((char) d);
		}
		if (c == 0) {
			c = 34;
		}
		stringBuilder.setCharAt(0, (char) c);
		stringBuilder.append((char) c);
		return stringBuilder.toString();
	}
	
}
