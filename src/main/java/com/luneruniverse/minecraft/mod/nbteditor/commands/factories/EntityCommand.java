package com.luneruniverse.minecraft.mod.nbteditor.commands.factories;

import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.argument;
import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.literal;

import com.luneruniverse.minecraft.mod.nbteditor.commands.ClientCommand;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.FabricClientCommandSource;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.NBTReference;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.NBTReferenceFilter;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.factories.EntityScreen;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.TagNames;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public class EntityCommand extends ClientCommand {

	@Override
	public String getName() {
		return "entity";
	}

	@Override
	public String getExtremeAlias() {
		return "e";
	}

	@Override
	public void register(LiteralArgumentBuilder<FabricClientCommandSource> builder, String path) {
		builder.executes(context -> {
			NBTReference.getReference(NBTReferenceFilter.ANY, false,
					ref -> MainUtil.client.setScreen(new EntityScreen<>(ref)));
			return Command.SINGLE_SUCCESS;
		});

		builder.then(literal("id")
				.then(argument("entity_id", StringArgumentType.greedyString())
						.suggests((context, sb) -> {
							String rem = sb.getRemaining().toLowerCase();
							for (Identifier id : Registries.ENTITY_TYPE.getIds()) {
								if (id.toString().startsWith(rem) || id.getPath().startsWith(rem))
									sb.suggest(id.getPath());
							}
							return sb.buildFuture();
						})
						.executes(context -> {
							String raw = StringArgumentType.getString(context, "entity_id").trim();
							Identifier id = IdentifierInst.of(raw);
							if (!Registries.ENTITY_TYPE.containsId(id)) {
								MainUtil.client.player.sendMessage(TextInst.literal("Unknown entity type: " + id).formatted(Formatting.RED), false);
								return Command.SINGLE_SUCCESS;
							}
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.manager$modifyNbt(nbt -> {
								NbtCompound entityTag = nbt.getCompound(TagNames.ENTITY_TAG).orElse(new NbtCompound()).copy();
								entityTag.putString("id", id.toString());
								nbt.put(TagNames.ENTITY_TAG, entityTag);
							});
							ref.saveItem(item, TextInst.literal("Set spawn egg entity to " + id).formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						})));
	}

}
