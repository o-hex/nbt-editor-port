package com.luneruniverse.minecraft.mod.nbteditor.multiversion;

import java.lang.invoke.MethodType;
import java.util.function.Supplier;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.luneruniverse.minecraft.mod.nbteditor.util.TextUtil;
import com.mojang.serialization.JsonOps;

import net.minecraft.registry.RegistryWrapper;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;

public class TextInst {
	
	public static Text of(String msg) {
		return Text.of(msg);
	}
	public static EditableText literal(String msg) {
		return new EditableText(Version.<MutableText>newSwitch()
				.range("1.19.0", null, () -> Text.literal(msg))
				.range(null, "1.18.2", () -> Reflection.newInstance("net.minecraft.class_2585", new Class[] {String.class}, msg)) // new LiteralText(msg)
				.get());
	}
	public static EditableText translatable(String key, Object... args) {
		return new EditableText(Version.<MutableText>newSwitch()
				.range("1.20.3", null, () -> Text.stringifiedTranslatable(key, args))
				.range("1.19.0", "1.20.2", () -> Text.translatable(key, args))
				.range(null, "1.18.2", () -> Reflection.newInstance("net.minecraft.class_2588", new Class[] {String.class, Object[].class}, key, args)) // new TranslatableText(key, args)
				.get());
	}
	
	public static EditableText copy(Text text) {
		return new EditableText(text.copy());
	}
	public static EditableText copyContentOnly(Text text) {
		return new EditableText(text.copyContentOnly());
	}
	
	public static EditableText bracketed(Text text) {
		return translatable("chat.square_brackets", text);
	}
	
	
	// Text$Serialization class (net.minecraft.class_2561$class_2562) - only exists in versions before 1.21.8
	private static final Supplier<Class<?>> Text$Serialization =
			Reflection.getOptionalClass("net.minecraft.class_2561$class_2562");
	// For 1.20.4 and earlier: fromJson(String) -> MutableText
	private static final Supplier<Reflection.MethodInvoker> Text$Serialization_fromJson_old =
			Reflection.getOptionalMethod(Text$Serialization, () -> "method_10877", () -> MethodType.methodType(MutableText.class, String.class));
	// For 1.20.5 to 1.21.7: fromJson(String, WrapperLookup) -> MutableText
	private static final Supplier<Reflection.MethodInvoker> Text$Serialization_fromJson =
			Reflection.getOptionalMethod(Text$Serialization, () -> "method_10877", () -> MethodType.methodType(MutableText.class, String.class, RegistryWrapper.WrapperLookup.class));
	private static final Gson GSON = new Gson();
	/**
	 * <strong>CONSIDER USING {@link TextUtil#fromJsonSafely(String)}</strong>
	 */
	public static Text fromJson(String json) {
		return Version.<Text>newSwitch()
				.range("1.21.8", null, () -> TextCodecs.CODEC.parse(JsonOps.INSTANCE, GSON.fromJson(json, JsonElement.class)).getOrThrow(JsonParseException::new))
				.range("1.20.5", "1.21.7", () -> Text$Serialization_fromJson.get().invokeThrowable(JsonParseException.class, null, json, DynamicRegistryManagerHolder.get()))
				.range(null, "1.20.4", () -> Text$Serialization_fromJson_old.get().invokeThrowable(JsonParseException.class, null, json))
				.get();
	}
	// For 1.20.4 and earlier: toJsonString(Text) -> String
	private static final Supplier<Reflection.MethodInvoker> Text$Serialization_toJsonString_old =
			Reflection.getOptionalMethod(Text$Serialization, () -> "method_10867", () -> MethodType.methodType(String.class, Text.class));
	// For 1.20.5 to 1.21.7: toJsonString(Text, WrapperLookup) -> String
	private static final Supplier<Reflection.MethodInvoker> Text$Serialization_toJsonString =
			Reflection.getOptionalMethod(Text$Serialization, () -> "method_10867", () -> MethodType.methodType(String.class, Text.class, RegistryWrapper.WrapperLookup.class));
	public static String toJsonString(Text text) {
		return Version.<String>newSwitch()
				.range("1.21.8", null, () -> GSON.toJson(TextCodecs.CODEC.encodeStart(JsonOps.INSTANCE, text).getOrThrow()))
				.range("1.20.5", "1.21.7", () -> Text$Serialization_toJsonString.get().invoke(null, text, DynamicRegistryManagerHolder.get()))
				.range(null, "1.20.4", () -> Text$Serialization_toJsonString_old.get().invoke(null, text))
				.get();
	}
	// For 1.20.4 and earlier: toJson(Text) -> JsonElement
	private static final Supplier<Reflection.MethodInvoker> Text$Serialization_toJsonTree_old =
			Reflection.getOptionalMethod(Text$Serialization, () -> "method_10868", () -> MethodType.methodType(JsonElement.class, Text.class));
	// For 1.20.5 to 1.21.7: toJson(Text, WrapperLookup) -> JsonElement
	private static final Supplier<Reflection.MethodInvoker> Text$Serialization_toJsonTree =
			Reflection.getOptionalMethod(Text$Serialization, () -> "method_10868", () -> MethodType.methodType(JsonElement.class, Text.class, RegistryWrapper.WrapperLookup.class));
	public static JsonElement toJsonTree(Text text) {
		return Version.<JsonElement>newSwitch()
				.range("1.21.8", null, () -> TextCodecs.CODEC.encodeStart(JsonOps.INSTANCE, text).getOrThrow())
				.range("1.20.5", "1.21.7", () -> Text$Serialization_toJsonTree.get().invoke(null, text, DynamicRegistryManagerHolder.get()))
				.range(null, "1.20.4", () -> Text$Serialization_toJsonTree_old.get().invoke(null, text))
				.get();
	}

	/**
	 * Converts Text to the appropriate NBT element for component storage.
	 * In 1.21.5+, uses TextCodecs.CODEC with NbtOps to create NBT compound.
	 * In older versions, falls back to JSON string encoding.
	 */
	public static net.minecraft.nbt.NbtElement toNbtElement(Text text) {
		return Version.<net.minecraft.nbt.NbtElement>newSwitch()
				.range("1.21.5", null, () -> TextCodecs.CODEC.encodeStart(
						DynamicRegistryManagerHolder.get().getOps(net.minecraft.nbt.NbtOps.INSTANCE), text).getOrThrow())
				.range(null, "1.21.4", () -> net.minecraft.nbt.NbtString.of(toJsonString(text)))
				.get();
	}

	/**
	 * Parses Text from an NBT element.
	 * In 1.21.5+, uses TextCodecs.CODEC with NbtOps to parse NBT compound.
	 * In older versions, parses from JSON string.
	 */
	public static Text fromNbtElement(net.minecraft.nbt.NbtElement element) {
		if (element == null)
			return of("");
		return Version.<Text>newSwitch()
				.range("1.21.5", null, () -> {
					try {
						return TextCodecs.CODEC.parse(
								DynamicRegistryManagerHolder.get().getOps(net.minecraft.nbt.NbtOps.INSTANCE), element).getOrThrow();
					} catch (Exception e) {
						// Fallback for malformed NBT
						if (element instanceof net.minecraft.nbt.NbtString str)
							return TextUtil.fromJsonSafely(str.asString().orElse(""));
						return of("");
					}
				})
				.range(null, "1.21.4", () -> {
					if (element instanceof net.minecraft.nbt.NbtString str)
						return TextUtil.fromJsonSafely(str.asString().orElse(""));
					return of("");
				})
				.get();
	}

}
