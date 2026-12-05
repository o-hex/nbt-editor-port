package com.luneruniverse.minecraft.mod.nbteditor.screens.nbtfolder;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.luneruniverse.minecraft.mod.nbteditor.screens.NBTEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.NBTValue;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;

import net.minecraft.nbt.AbstractNbtList;
import net.minecraft.nbt.AbstractNbtNumber;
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

public class ListNBTFolder implements NBTFolder<AbstractNbtList> {

	private final Supplier<AbstractNbtList> get;
	private final Consumer<AbstractNbtList> set;

	public ListNBTFolder(Supplier<AbstractNbtList> get, Consumer<AbstractNbtList> set) {
		this.get = get;
		this.set = set;
	}

	// 1.21.11: AbstractNbtList.get(int) removed, use type-specific access
	private static NbtElement getElement(AbstractNbtList nbt, int index) {
		if (nbt instanceof NbtList list)
			return list.get(index);
		if (nbt instanceof NbtByteArray arr)
			return NbtByte.of(arr.getByteArray()[index]);
		if (nbt instanceof NbtIntArray arr)
			return NbtInt.of(arr.getIntArray()[index]);
		if (nbt instanceof NbtLongArray arr)
			return NbtLong.of(arr.getLongArray()[index]);
		throw new IllegalArgumentException("Unknown list type: " + nbt.getClass().getName());
	}

	// 1.21.11: AbstractNbtList.remove(int) removed, use type-specific access
	// For arrays, we need to create a new array without that element
	// Returns a record containing the removed element and the new array (for primitive arrays)
	private record RemoveResult(NbtElement removed, AbstractNbtList newArray) {}

	private static RemoveResult removeElement(AbstractNbtList nbt, int index) {
		if (nbt instanceof NbtList list)
			return new RemoveResult(list.remove(index), list);
		if (nbt instanceof NbtByteArray arr) {
			byte[] old = arr.getByteArray();
			NbtByte removed = NbtByte.of(old[index]);
			byte[] newArr = new byte[old.length - 1];
			System.arraycopy(old, 0, newArr, 0, index);
			System.arraycopy(old, index + 1, newArr, index, old.length - index - 1);
			return new RemoveResult(removed, new NbtByteArray(newArr));
		}
		if (nbt instanceof NbtIntArray arr) {
			int[] old = arr.getIntArray();
			NbtInt removed = NbtInt.of(old[index]);
			int[] newArr = new int[old.length - 1];
			System.arraycopy(old, 0, newArr, 0, index);
			System.arraycopy(old, index + 1, newArr, index, old.length - index - 1);
			return new RemoveResult(removed, new NbtIntArray(newArr));
		}
		if (nbt instanceof NbtLongArray arr) {
			long[] old = arr.getLongArray();
			NbtLong removed = NbtLong.of(old[index]);
			long[] newArr = new long[old.length - 1];
			System.arraycopy(old, 0, newArr, 0, index);
			System.arraycopy(old, index + 1, newArr, index, old.length - index - 1);
			return new RemoveResult(removed, new NbtLongArray(newArr));
		}
		throw new IllegalArgumentException("Unknown list type: " + nbt.getClass().getName());
	}

	// 1.21.11: AbstractNbtList.getHeldType() removed, determine by list type
	private static int getHeldType(AbstractNbtList nbt) {
		if (nbt instanceof NbtList list) {
			// NbtList can hold any type - check the first element if non-empty, or 0 for empty
			return list.isEmpty() ? 0 : list.get(0).getType();
		}
		if (nbt instanceof NbtByteArray)
			return NbtElement.BYTE_TYPE;
		if (nbt instanceof NbtIntArray)
			return NbtElement.INT_TYPE;
		if (nbt instanceof NbtLongArray)
			return NbtElement.LONG_TYPE;
		return 0;
	}
	
	@Override
	public AbstractNbtList getNBT() {
		return get.get();
	}
	
	@Override
	public void setNBT(AbstractNbtList value) {
		set.accept(value);
	}
	
	@Override
	public List<NBTValue> getEntries(NBTEditorScreen<?> screen) {
		AbstractNbtList nbt = getNBT();
		return IntStream.range(0, nbt.size())
				.mapToObj(i -> new NBTValue(screen, i + "", getElement(nbt, i), nbt)).collect(Collectors.toList());
	}
	
	@Override
	public boolean hasEmptyKey() {
		return false;
	}
	
	@Override
	public NbtElement getValue(String key) {
		AbstractNbtList nbt = getNBT();
		try {
			int i = Integer.parseInt(key);
			if (i < 0 || i >= nbt.size())
				return null;
			return getElement(nbt, i);
		} catch (NumberFormatException e) {
			return null;
		}
	}
	
	@Override
	public void setValue(String key, NbtElement value) {
		AbstractNbtList nbt = getNBT();
		int i = Integer.parseInt(key);
		if (nbt.size() == 1 && i == 0 && nbt instanceof NbtList list) {
			list.remove(0);
			list.add(value);
			setNBT(nbt);
		} else
			setValue(nbt, i, value);
	}
	private void setValue(AbstractNbtList nbt, int i, NbtElement value) {
		NbtElement convertedValue = convertToType(nbt, value);
		if (convertedValue != null) {
			nbt.setElement(i, convertedValue);
			setNBT(nbt);
		}
	}
	
	@Override
	public void addKey(String key) {
		AbstractNbtList nbt = getNBT();
		addKey(nbt, Integer.parseInt(key));
		setNBT(nbt);
	}
	private void addKey(AbstractNbtList nbt, int i) {
		nbt.addElement(i, getDefaultValue(nbt));
	}
	
	@Override
	public void removeKey(String key) {
		AbstractNbtList nbt = getNBT();
		try {
			int i = Integer.parseInt(key);
			if (i >= 0 && i < nbt.size()) {
				RemoveResult result = removeElement(nbt, i);
				setNBT(result.newArray());
			}
		} catch (NumberFormatException e) {}
	}
	
	@Override
	public Optional<String> getNextKey(Optional<String> pastingKey) {
		return Optional.of(getNBT().size() + "");
	}
	
	private NbtElement convertToType(AbstractNbtList nbt, NbtElement value) {
		int heldType = getHeldType(nbt);

		if (heldType == 0 || heldType == value.getType())
			return value;

		if (heldType == NbtElement.COMPOUND_TYPE) {
			NbtCompound output = new NbtCompound();
			output.put("value", value);
			return output;
		}
		if (heldType == NbtElement.LIST_TYPE) {
			NbtList output = new NbtList();
			output.add(value);
			return output;
		}
		if (heldType == NbtElement.STRING_TYPE)
			return NbtString.of(value.toString());

		if (value instanceof AbstractNbtNumber num) {
			return switch (heldType) {
				case NbtElement.BYTE_TYPE -> NbtByte.of(num.byteValue());
				case NbtElement.SHORT_TYPE -> NbtShort.of(num.shortValue());
				case NbtElement.INT_TYPE -> NbtInt.of(num.intValue());
				case NbtElement.LONG_TYPE -> NbtLong.of(num.longValue());
				case NbtElement.FLOAT_TYPE -> NbtFloat.of(num.floatValue());
				case NbtElement.DOUBLE_TYPE -> NbtDouble.of(num.doubleValue());
				case NbtElement.BYTE_ARRAY_TYPE -> new NbtByteArray(new byte[] {num.byteValue()});
				case NbtElement.INT_ARRAY_TYPE -> new NbtIntArray(new int[] {num.intValue()});
				case NbtElement.LONG_ARRAY_TYPE -> new NbtLongArray(new long[] {num.longValue()});
				default -> null;
			};
		}

		return null;
	}
	
	private NbtElement getDefaultValue(AbstractNbtList nbt) {
		int heldType = (nbt instanceof NbtList list && !list.isEmpty())
				? list.get(list.size() - 1).getType()
				: getHeldType(nbt);
		return switch (heldType) {
			case NbtElement.BYTE_TYPE -> NbtByte.ZERO;
			case NbtElement.SHORT_TYPE -> NbtShort.of((short) 0);
			case 0, NbtElement.INT_TYPE -> NbtInt.of(0);
			case NbtElement.LONG_TYPE -> NbtLong.of(0);
			case NbtElement.FLOAT_TYPE -> NbtFloat.ZERO;
			case NbtElement.DOUBLE_TYPE -> NbtDouble.ZERO;
			case NbtElement.BYTE_ARRAY_TYPE -> new NbtByteArray(new byte[0]);
			case NbtElement.INT_ARRAY_TYPE -> new NbtIntArray(new int[0]);
			case NbtElement.LONG_ARRAY_TYPE -> new NbtLongArray(new long[0]);
			case NbtElement.LIST_TYPE -> new NbtList();
			case NbtElement.COMPOUND_TYPE -> new NbtCompound();
			case NbtElement.STRING_TYPE -> NbtString.of("");
			default -> throw new IllegalArgumentException("Unknown NBT type: " + heldType);
		};
	}
	
	@Override
	public Predicate<String> getKeyValidator(boolean renaming) {
		return MainUtil.intPredicate(() -> 0, () -> getNBT().size() + (renaming ? -1 : 0), false);
	}
	
	@Override
	public boolean handlesDuplicateKeys() {
		return true;
	}
	
}
