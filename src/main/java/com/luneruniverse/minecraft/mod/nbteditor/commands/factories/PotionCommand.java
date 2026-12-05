package com.luneruniverse.minecraft.mod.nbteditor.commands.factories;

import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.argument;
import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.literal;

import java.util.List;
import java.util.Optional;

import com.luneruniverse.minecraft.mod.nbteditor.commands.ClientCommand;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.FabricClientCommandSource;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.factories.PotionScreen;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public class PotionCommand extends ClientCommand {

	@Override
	public String getName() {
		return "potion";
	}

	@Override
	public String getExtremeAlias() {
		return "p";
	}

	@Override
	public void register(LiteralArgumentBuilder<FabricClientCommandSource> builder, String path) {
		builder.executes(context -> {
			ItemReference ref = ItemReference.getHeldItem();
			MainUtil.client.setScreen(new PotionScreen(ref));
			return Command.SINGLE_SUCCESS;
		});

		builder.then(literal("color")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					PotionContentsComponent prev = item.get(DataComponentTypes.POTION_CONTENTS);
					if (prev != null) {
						item.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(
								prev.potion(), Optional.empty(), prev.customEffects(), prev.customName()));
					}
					ref.saveItem(item, TextInst.literal("Cleared potion custom color").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("hex", StringArgumentType.word()).executes(context -> {
					String raw = StringArgumentType.getString(context, "hex").trim();
					String hex = raw.startsWith("#") ? raw.substring(1) : raw;
					int rgb;
					try {
						rgb = Integer.parseInt(hex, 16) & 0xFFFFFF;
					} catch (NumberFormatException e) {
						MainUtil.client.player.sendMessage(
								TextInst.literal("Invalid hex color: " + raw + " (use #RRGGBB)").formatted(Formatting.RED), false);
						return 0;
					}
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					PotionContentsComponent prev = item.get(DataComponentTypes.POTION_CONTENTS);
					item.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(
							prev != null ? prev.potion() : Optional.empty(),
							Optional.of(rgb),
							prev != null ? prev.customEffects() : List.of(),
							prev != null ? prev.customName() : Optional.empty()));
					ref.saveItem(item, TextInst.literal(String.format("Set potion color to #%06X", rgb)).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		builder.then(literal("base")
				.then(literal("none").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					PotionContentsComponent prev = item.get(DataComponentTypes.POTION_CONTENTS);
					if (prev != null) {
						item.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(
								Optional.empty(), prev.customColor(), prev.customEffects(), prev.customName()));
					}
					ref.saveItem(item, TextInst.literal("Cleared base potion").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("potion_id", StringArgumentType.word()).executes(context -> {
					String raw = StringArgumentType.getString(context, "potion_id").trim();
					Identifier id = raw.contains(":") ? IdentifierInst.of(raw) : IdentifierInst.of("minecraft", raw);
					Optional<RegistryEntry.Reference<Potion>> entry = Registries.POTION.getEntry(id);
					if (entry.isEmpty()) {
						MainUtil.client.player.sendMessage(
								TextInst.literal("Unknown potion: " + id).formatted(Formatting.RED), false);
						return 0;
					}
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					PotionContentsComponent prev = item.get(DataComponentTypes.POTION_CONTENTS);
					item.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(
							Optional.of(entry.get()),
							prev != null ? prev.customColor() : Optional.empty(),
							prev != null ? prev.customEffects() : List.of(),
							prev != null ? prev.customName() : Optional.empty()));
					ref.saveItem(item, TextInst.literal("Set base potion to " + id).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		builder.then(literal("scale")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.POTION_DURATION_SCALE);
					ref.saveItem(item, TextInst.literal("Cleared potion_duration_scale").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("multiplier", FloatArgumentType.floatArg(0.01f)).executes(context -> {
					float scale = FloatArgumentType.getFloat(context, "multiplier");
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.set(DataComponentTypes.POTION_DURATION_SCALE, scale);
					ref.saveItem(item, TextInst.literal("Set potion_duration_scale to " + scale).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		builder.then(literal("clear").executes(context -> {
			ItemReference ref = ItemReference.getHeldItem();
			ItemStack item = ref.getItem();
			item.remove(DataComponentTypes.POTION_CONTENTS);
			item.remove(DataComponentTypes.POTION_DURATION_SCALE);
			item.remove(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS);
			ref.saveItem(item, TextInst.literal("Cleared potion & stew components").formatted(Formatting.GREEN));
			return Command.SINGLE_SUCCESS;
		}));
	}

}
