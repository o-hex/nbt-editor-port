package com.luneruniverse.minecraft.mod.nbteditor.commands.factories;

import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.argument;
import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.literal;

import com.luneruniverse.minecraft.mod.nbteditor.commands.ClientCommand;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.FabricClientCommandSource;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.factories.AppearanceScreen;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class AppearanceCommand extends ClientCommand {

	@Override
	public String getName() {
		return "appearance";
	}

	@Override
	public String getExtremeAlias() {
		return "ap";
	}

	@Override
	public void register(LiteralArgumentBuilder<FabricClientCommandSource> builder, String path) {
		builder.executes(context -> {
			ItemReference ref = ItemReference.getHeldItem();
			MainUtil.client.setScreen(new AppearanceScreen(ref));
			return Command.SINGLE_SUCCESS;
		});

		// glint <true|false|clear>
		builder.then(literal("glint")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
					ref.saveItem(item, TextInst.literal("Cleared glint override").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("enabled", BoolArgumentType.bool()).executes(context -> {
					boolean enabled = BoolArgumentType.getBool(context, "enabled");
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, enabled);
					ref.saveItem(item, TextInst.literal("Set glint override to " + enabled).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		// rarity <common|uncommon|rare|epic|clear>
		LiteralArgumentBuilder<FabricClientCommandSource> rarityBuilder = literal("rarity")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.RARITY);
					ref.saveItem(item, TextInst.literal("Cleared rarity override").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}));
		for (Rarity rarity : Rarity.values()) {
			rarityBuilder.then(literal(rarity.name().toLowerCase()).executes(context -> {
				ItemReference ref = ItemReference.getHeldItem();
				ItemStack item = ref.getItem();
				item.set(DataComponentTypes.RARITY, rarity);
				ref.saveItem(item, TextInst.literal("Set rarity to " + rarity.name().toLowerCase()).formatted(rarity.getFormatting()));
				return Command.SINGLE_SUCCESS;
			}));
		}
		builder.then(rarityBuilder);

		// model <id|clear>
		builder.then(literal("model")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.ITEM_MODEL);
					ref.saveItem(item, TextInst.literal("Cleared item model override").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("id", StringArgumentType.greedyString()).executes(context -> {
					String raw = StringArgumentType.getString(context, "id").trim();
					Identifier id = IdentifierInst.of(raw);
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.set(DataComponentTypes.ITEM_MODEL, id);
					ref.saveItem(item, TextInst.literal("Set item model to " + id).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		// dyecolor <#RRGGBB|clear>
		builder.then(literal("dyecolor")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.DYED_COLOR);
					ref.saveItem(item, TextInst.literal("Cleared dye color").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("hex", StringArgumentType.word()).executes(context -> {
					String hex = StringArgumentType.getString(context, "hex").trim();
					if (hex.startsWith("#"))
						hex = hex.substring(1);
					if (hex.startsWith("0x") || hex.startsWith("0X"))
						hex = hex.substring(2);
					int rgb;
					try {
						rgb = Integer.parseInt(hex, 16) & 0xFFFFFF;
					} catch (NumberFormatException e) {
						MainUtil.client.player.sendMessage(TextInst.literal("Invalid hex color: " + hex).formatted(Formatting.RED), false);
						return Command.SINGLE_SUCCESS;
					}
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(rgb));
					ref.saveItem(item, TextInst.literal(String.format("Set dye color to #%06X", rgb)).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		// tooltipstyle <id|clear>
		builder.then(literal("tooltipstyle")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.TOOLTIP_STYLE);
					ref.saveItem(item, TextInst.literal("Cleared tooltip style").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("id", StringArgumentType.greedyString()).executes(context -> {
					String raw = StringArgumentType.getString(context, "id").trim();
					Identifier id = IdentifierInst.of(raw);
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.set(DataComponentTypes.TOOLTIP_STYLE, id);
					ref.saveItem(item, TextInst.literal("Set tooltip style to " + id).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));
	}

}
