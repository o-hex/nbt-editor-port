package com.luneruniverse.minecraft.mod.nbteditor.commands.factories;

import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.literal;

import java.util.UUID;

import com.luneruniverse.minecraft.mod.nbteditor.commands.ClientCommand;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.FabricClientCommandSource;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.ItemTagReferences;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIntArray;
import net.minecraft.util.Formatting;

public class RandomUUIDCommand extends ClientCommand {

	// Helper to convert UUID to int array (like Uuids.toIntArray in older versions)
	private static int[] uuidToIntArray(UUID uuid) {
		long most = uuid.getMostSignificantBits();
		long least = uuid.getLeastSignificantBits();
		return new int[] {
			(int) (most >> 32),
			(int) most,
			(int) (least >> 32),
			(int) least
		};
	}

	@Override
	public String getName() {
		return "randomuuid";
	}

	@Override
	public String getExtremeAlias() {
		return "ru";
	}

	@Override
	public void register(LiteralArgumentBuilder<FabricClientCommandSource> builder, String path) {
		Command<FabricClientCommandSource> add = context -> {
			ItemReference ref = ItemReference.getHeldItem();
			ItemStack item = ref.getItem();
			NbtCompound nbt = ItemTagReferences.CUSTOM_DATA.get(item);
			UUID uuid = UUID.randomUUID();
			nbt.put("UUID", new NbtIntArray(uuidToIntArray(uuid)));
			ItemTagReferences.CUSTOM_DATA.set(item, nbt);
			ref.saveItem(item, TextInst.translatable("nbteditor.random_uuid.added",
					TextInst.literal(uuid.toString()).formatted(Formatting.GOLD)));
			return Command.SINGLE_SUCCESS;
		};
		Command<FabricClientCommandSource> remove = context -> {
			ItemReference ref = ItemReference.getHeldItem();
			ItemStack item = ref.getItem();
			NbtCompound nbt = ItemTagReferences.CUSTOM_DATA.get(item);
			// UUID stored as int array in 1.21.11
			if (!nbt.contains("UUID") || nbt.get("UUID").getType() != NbtElement.INT_ARRAY_TYPE) {
				MainUtil.client.player.sendMessage(TextInst.translatable("nbteditor.random_uuid.already_removed"), false);
				return Command.SINGLE_SUCCESS;
			}
			nbt.remove("UUID");
			ItemTagReferences.CUSTOM_DATA.set(item, nbt);
			ref.saveItem(item, TextInst.translatable("nbteditor.random_uuid.removed"));
			return Command.SINGLE_SUCCESS;
		};

		builder
				.then(literal("add").executes(add))
				.then(literal("remove").executes(remove))
				.executes(add);
	}

}
