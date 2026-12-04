package com.luneruniverse.minecraft.mod.nbteditor.commands.factories;

import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.argument;
import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.literal;

import com.luneruniverse.minecraft.mod.nbteditor.commands.ClientCommand;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.FabricClientCommandSource;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.component.ComponentChanges;
import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public class StripCommand extends ClientCommand {

	@Override
	public String getName() {
		return "strip";
	}

	@Override
	public String getExtremeAlias() {
		return "st";
	}

	@Override
	public void register(LiteralArgumentBuilder<FabricClientCommandSource> builder, String path) {
		builder.then(literal("all").executes(context -> {
			ItemReference ref = ItemReference.getHeldItem();
			ItemStack old = ref.getItem();
			ItemStack clean = new ItemStack(old.getItem(), old.getCount());
			ref.saveItem(clean, TextInst.literal("Stripped all custom components").formatted(Formatting.GREEN));
			return Command.SINGLE_SUCCESS;
		}));

		builder.then(argument("component", StringArgumentType.greedyString())
				.suggests((context, sb) -> {
					String rem = sb.getRemaining().toLowerCase();
					for (Identifier id : Registries.DATA_COMPONENT_TYPE.getIds()) {
						String full = id.toString();
						String pathOnly = id.getPath();
						if (full.startsWith(rem) || pathOnly.startsWith(rem))
							sb.suggest(pathOnly);
					}
					return sb.buildFuture();
				})
				.executes(context -> {
					String raw = StringArgumentType.getString(context, "component").trim();
					Identifier id = IdentifierInst.of(raw);
					ComponentType<?> type = Registries.DATA_COMPONENT_TYPE.get(id);
					if (type == null) {
						MainUtil.client.player.sendMessage(TextInst.literal("Unknown component: " + id).formatted(Formatting.RED), false);
						return Command.SINGLE_SUCCESS;
					}
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.applyChanges(ComponentChanges.builder().remove(type).build());
					ref.saveItem(item, TextInst.literal("Stripped component " + id).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}));
	}

}
