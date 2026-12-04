package com.luneruniverse.minecraft.mod.nbteditor.commands.factories;

import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.argument;
import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.literal;

import java.util.List;

import com.luneruniverse.minecraft.mod.nbteditor.commands.ClientCommand;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.FabricClientCommandSource;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.factories.ToolScreen;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Formatting;

public class ToolCommand extends ClientCommand {

	@Override
	public String getName() {
		return "tool";
	}

	@Override
	public String getExtremeAlias() {
		return "t";
	}

	@Override
	public void register(LiteralArgumentBuilder<FabricClientCommandSource> builder, String path) {
		builder.executes(context -> {
			ItemReference ref = ItemReference.getHeldItem();
			MainUtil.client.setScreen(new ToolScreen(ref));
			return Command.SINGLE_SUCCESS;
		});

		builder.then(literal("speed")
				.then(argument("multiplier", FloatArgumentType.floatArg(0.01f)).executes(context -> {
					float speed = FloatArgumentType.getFloat(context, "multiplier");
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					ToolComponent prev = item.get(DataComponentTypes.TOOL);
					List<ToolComponent.Rule> rules = prev != null ? prev.rules() : List.of();
					int dmg = prev != null ? prev.damagePerBlock() : 1;
					boolean creative = prev == null || prev.canDestroyBlocksInCreative();
					item.set(DataComponentTypes.TOOL, new ToolComponent(rules, speed, dmg, creative));
					ref.saveItem(item, TextInst.literal("Set tool mining speed to " + speed).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		builder.then(literal("instant").executes(context -> {
			ItemReference ref = ItemReference.getHeldItem();
			ItemStack item = ref.getItem();
			item.set(DataComponentTypes.TOOL, new ToolComponent(List.of(), 9999.0f, 0, true));
			ref.saveItem(item, TextInst.literal("Applied instant-mine tool preset").formatted(Formatting.GREEN));
			return Command.SINGLE_SUCCESS;
		}));

		builder.then(literal("damage")
				.then(argument("damage_per_block", IntegerArgumentType.integer(0)).executes(context -> {
					int dmg = IntegerArgumentType.getInteger(context, "damage_per_block");
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					ToolComponent prev = item.get(DataComponentTypes.TOOL);
					List<ToolComponent.Rule> rules = prev != null ? prev.rules() : List.of();
					float speed = prev != null ? prev.defaultMiningSpeed() : 1.0f;
					boolean creative = prev == null || prev.canDestroyBlocksInCreative();
					item.set(DataComponentTypes.TOOL, new ToolComponent(rules, speed, dmg, creative));
					ref.saveItem(item, TextInst.literal("Set tool damage_per_block to " + dmg).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		builder.then(literal("clear").executes(context -> {
			ItemReference ref = ItemReference.getHeldItem();
			ItemStack item = ref.getItem();
			item.remove(DataComponentTypes.TOOL);
			ref.saveItem(item, TextInst.literal("Cleared tool component").formatted(Formatting.GREEN));
			return Command.SINGLE_SUCCESS;
		}));
	}

}
