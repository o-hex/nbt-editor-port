package com.luneruniverse.minecraft.mod.nbteditor.commands.factories;

import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.argument;
import static com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.ClientCommandManager.literal;

import java.util.Optional;

import com.luneruniverse.minecraft.mod.nbteditor.commands.ClientCommand;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.DynamicRegistryManagerHolder;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.FabricClientCommandSource;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.factories.GearScreen;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DamageResistantComponent;
import net.minecraft.component.type.DeathProtectionComponent;
import net.minecraft.component.type.EnchantableComponent;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.trim.ArmorTrim;
import net.minecraft.item.equipment.trim.ArmorTrimMaterial;
import net.minecraft.item.equipment.trim.ArmorTrimPattern;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Unit;

public class GearCommand extends ClientCommand {

	@Override
	public String getName() {
		return "gear";
	}

	@Override
	public String getExtremeAlias() {
		return "g";
	}

	@Override
	public void register(LiteralArgumentBuilder<FabricClientCommandSource> builder, String path) {
		builder.executes(context -> {
			ItemReference ref = ItemReference.getHeldItem();
			MainUtil.client.setScreen(new GearScreen(ref));
			return Command.SINGLE_SUCCESS;
		});

		// slot <head|chest|legs|feet|body|mainhand|offhand|clear>
		LiteralArgumentBuilder<FabricClientCommandSource> slotBuilder = literal("slot")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.EQUIPPABLE);
					ref.saveItem(item, TextInst.literal("Cleared wearable slot").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}));
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			slotBuilder.then(literal(slot.name().toLowerCase()).executes(context -> {
				ItemReference ref = ItemReference.getHeldItem();
				ItemStack item = ref.getItem();
				item.set(DataComponentTypes.EQUIPPABLE, EquippableComponent.builder(slot).build());
				ref.saveItem(item, TextInst.literal("Set wearable slot to " + slot.name().toLowerCase()).formatted(Formatting.GREEN));
				return Command.SINGLE_SUCCESS;
			}));
		}
		builder.then(slotBuilder);

		// glider <true|false>
		builder.then(literal("glider")
				.executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					boolean enable = !item.contains(DataComponentTypes.GLIDER);
					if (enable)
						item.set(DataComponentTypes.GLIDER, Unit.INSTANCE);
					else
						item.remove(DataComponentTypes.GLIDER);
					ref.saveItem(item, TextInst.literal("Glider " + (enable ? "enabled" : "disabled")).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})
				.then(argument("enabled", BoolArgumentType.bool()).executes(context -> {
					boolean enable = BoolArgumentType.getBool(context, "enabled");
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					if (enable)
						item.set(DataComponentTypes.GLIDER, Unit.INSTANCE);
					else
						item.remove(DataComponentTypes.GLIDER);
					ref.saveItem(item, TextInst.literal("Glider " + (enable ? "enabled" : "disabled")).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		// fireproof <true|false>
		builder.then(literal("fireproof")
				.executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					boolean enable = !item.contains(DataComponentTypes.DAMAGE_RESISTANT);
					if (enable)
						item.set(DataComponentTypes.DAMAGE_RESISTANT, new DamageResistantComponent(DamageTypeTags.IS_FIRE));
					else
						item.remove(DataComponentTypes.DAMAGE_RESISTANT);
					ref.saveItem(item, TextInst.literal("Fireproof " + (enable ? "enabled" : "disabled")).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})
				.then(argument("enabled", BoolArgumentType.bool()).executes(context -> {
					boolean enable = BoolArgumentType.getBool(context, "enabled");
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					if (enable)
						item.set(DataComponentTypes.DAMAGE_RESISTANT, new DamageResistantComponent(DamageTypeTags.IS_FIRE));
					else
						item.remove(DataComponentTypes.DAMAGE_RESISTANT);
					ref.saveItem(item, TextInst.literal("Fireproof " + (enable ? "enabled" : "disabled")).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		// totem <true|false>
		builder.then(literal("totem")
				.executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					boolean enable = !item.contains(DataComponentTypes.DEATH_PROTECTION);
					if (enable)
						item.set(DataComponentTypes.DEATH_PROTECTION, DeathProtectionComponent.TOTEM_OF_UNDYING);
					else
						item.remove(DataComponentTypes.DEATH_PROTECTION);
					ref.saveItem(item, TextInst.literal("Totem death protection " + (enable ? "enabled" : "disabled")).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})
				.then(argument("enabled", BoolArgumentType.bool()).executes(context -> {
					boolean enable = BoolArgumentType.getBool(context, "enabled");
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					if (enable)
						item.set(DataComponentTypes.DEATH_PROTECTION, DeathProtectionComponent.TOTEM_OF_UNDYING);
					else
						item.remove(DataComponentTypes.DEATH_PROTECTION);
					ref.saveItem(item, TextInst.literal("Totem death protection " + (enable ? "enabled" : "disabled")).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		// durability <damage> [max_damage]
		builder.then(literal("durability")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.DAMAGE);
					item.remove(DataComponentTypes.MAX_DAMAGE);
					ref.saveItem(item, TextInst.literal("Cleared durability components").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("damage", IntegerArgumentType.integer(0))
						.executes(context -> {
							int damage = IntegerArgumentType.getInteger(context, "damage");
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							if (!item.contains(DataComponentTypes.MAX_DAMAGE)) {
								item.set(DataComponentTypes.MAX_STACK_SIZE, 1);
								if (item.getCount() > 1)
									item.setCount(1);
								item.set(DataComponentTypes.MAX_DAMAGE, Math.max(damage + 1, 100));
							}
							item.set(DataComponentTypes.DAMAGE, damage);
							ref.saveItem(item, TextInst.literal("Set damage to " + damage).formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						})
						.then(argument("max_damage", IntegerArgumentType.integer(1)).executes(context -> {
							int damage = IntegerArgumentType.getInteger(context, "damage");
							int maxDamage = IntegerArgumentType.getInteger(context, "max_damage");
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.set(DataComponentTypes.MAX_STACK_SIZE, 1);
							if (item.getCount() > 1)
								item.setCount(1);
							item.set(DataComponentTypes.MAX_DAMAGE, maxDamage);
							item.set(DataComponentTypes.DAMAGE, damage);
							ref.saveItem(item, TextInst.literal("Set durability to " + damage + " / " + maxDamage).formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						}))));

		// repaircost <cost>
		builder.then(literal("repaircost")
				.then(argument("cost", IntegerArgumentType.integer(0)).executes(context -> {
					int cost = IntegerArgumentType.getInteger(context, "cost");
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.set(DataComponentTypes.REPAIR_COST, cost);
					ref.saveItem(item, TextInst.literal("Set repair cost to " + cost).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		// enchantable <value|clear>
		builder.then(literal("enchantable")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.ENCHANTABLE);
					ref.saveItem(item, TextInst.literal("Cleared enchantable component").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("value", IntegerArgumentType.integer(1)).executes(context -> {
					int value = IntegerArgumentType.getInteger(context, "value");
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.set(DataComponentTypes.ENCHANTABLE, new EnchantableComponent(value));
					ref.saveItem(item, TextInst.literal("Set enchantable value to " + value).formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				})));

		// trim <pattern> <material> | clear
		builder.then(literal("trim")
				.then(literal("clear").executes(context -> {
					ItemReference ref = ItemReference.getHeldItem();
					ItemStack item = ref.getItem();
					item.remove(DataComponentTypes.TRIM);
					ref.saveItem(item, TextInst.literal("Cleared armor trim").formatted(Formatting.GREEN));
					return Command.SINGLE_SUCCESS;
				}))
				.then(argument("pattern", StringArgumentType.word())
						.then(argument("material", StringArgumentType.word()).executes(context -> {
							String patRaw = StringArgumentType.getString(context, "pattern").trim();
							String matRaw = StringArgumentType.getString(context, "material").trim();
							Identifier patId = patRaw.contains(":") ? IdentifierInst.of(patRaw) : IdentifierInst.of("minecraft", patRaw);
							Identifier matId = matRaw.contains(":") ? IdentifierInst.of(matRaw) : IdentifierInst.of("minecraft", matRaw);
							Optional<RegistryEntry.Reference<ArmorTrimPattern>> patEntry = DynamicRegistryManagerHolder.get()
									.getOptional(RegistryKeys.TRIM_PATTERN)
									.flatMap(r -> r.getOptional(RegistryKey.of(RegistryKeys.TRIM_PATTERN, patId)));
							Optional<RegistryEntry.Reference<ArmorTrimMaterial>> matEntry = DynamicRegistryManagerHolder.get()
									.getOptional(RegistryKeys.TRIM_MATERIAL)
									.flatMap(r -> r.getOptional(RegistryKey.of(RegistryKeys.TRIM_MATERIAL, matId)));
							if (patEntry.isEmpty()) {
								MainUtil.client.player.sendMessage(TextInst.literal("Unknown trim pattern: " + patId).formatted(Formatting.RED), false);
								return 0;
							}
							if (matEntry.isEmpty()) {
								MainUtil.client.player.sendMessage(TextInst.literal("Unknown trim material: " + matId).formatted(Formatting.RED), false);
								return 0;
							}
							ItemReference ref = ItemReference.getHeldItem();
							ItemStack item = ref.getItem();
							item.set(DataComponentTypes.TRIM, new ArmorTrim(matEntry.get(), patEntry.get()));
							ref.saveItem(item, TextInst.literal("Applied trim " + patId.getPath() + " (" + matId.getPath() + ")").formatted(Formatting.GREEN));
							return Command.SINGLE_SUCCESS;
						}))));
	}

}
