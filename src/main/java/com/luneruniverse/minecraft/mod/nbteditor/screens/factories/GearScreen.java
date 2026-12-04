package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.ArrayList;
import java.util.List;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.ScreenTexts;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueNumber;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DamageResistantComponent;
import net.minecraft.component.type.DeathProtectionComponent;
import net.minecraft.component.type.EnchantableComponent;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.util.Unit;

public class GearScreen extends LocalEditorScreen<LocalItem> {

	private final ConfigCategory config;
	private ConfigPanel panel;

	public GearScreen(ItemReference ref) {
		super(TextInst.of("Gear & Wearables"), ref);
		ItemStack item = localNBT.getEditableItem();

		config = new ConfigCategory(TextInst.of("Gear & Wearables"));

		List<String> slots = new ArrayList<>();
		slots.add("None");
		for (EquipmentSlot s : EquipmentSlot.values())
			slots.add(s.name());
		EquippableComponent eq = item.get(DataComponentTypes.EQUIPPABLE);
		String curSlot = eq == null ? "None" : eq.slot().name();
		ConfigValueDropdown<String> slotDrop = ConfigValueDropdown.forList(curSlot, "None", slots);
		slotDrop.addValueListener(src -> {
			String v = src.getValidValue();
			if ("None".equals(v))
				localNBT.getEditableItem().remove(DataComponentTypes.EQUIPPABLE);
			else
				localNBT.getEditableItem().set(DataComponentTypes.EQUIPPABLE, EquippableComponent.builder(EquipmentSlot.valueOf(v)).build());
			checkSave();
		});
		config.setConfigurable("slot", new ConfigItem<>(TextInst.of("Wearable Slot"), slotDrop));

		ConfigValueBoolean glider = new ConfigValueBoolean(item.contains(DataComponentTypes.GLIDER), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		glider.addValueListener(src -> {
			if (src.getValidValue())
				localNBT.getEditableItem().set(DataComponentTypes.GLIDER, Unit.INSTANCE);
			else
				localNBT.getEditableItem().remove(DataComponentTypes.GLIDER);
			checkSave();
		});
		config.setConfigurable("glider", new ConfigItem<>(TextInst.of("Elytra Glider"), glider));

		ConfigValueBoolean fireproof = new ConfigValueBoolean(item.contains(DataComponentTypes.DAMAGE_RESISTANT), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		fireproof.addValueListener(src -> {
			if (src.getValidValue())
				localNBT.getEditableItem().set(DataComponentTypes.DAMAGE_RESISTANT, new DamageResistantComponent(DamageTypeTags.IS_FIRE));
			else
				localNBT.getEditableItem().remove(DataComponentTypes.DAMAGE_RESISTANT);
			checkSave();
		});
		config.setConfigurable("fireproof", new ConfigItem<>(TextInst.of("Fireproof"), fireproof));

		ConfigValueBoolean totem = new ConfigValueBoolean(item.contains(DataComponentTypes.DEATH_PROTECTION), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		totem.addValueListener(src -> {
			if (src.getValidValue())
				localNBT.getEditableItem().set(DataComponentTypes.DEATH_PROTECTION, DeathProtectionComponent.TOTEM_OF_UNDYING);
			else
				localNBT.getEditableItem().remove(DataComponentTypes.DEATH_PROTECTION);
			checkSave();
		});
		config.setConfigurable("totem", new ConfigItem<>(TextInst.of("Totem Protection"), totem));

		int curMaxDmg = item.getOrDefault(DataComponentTypes.MAX_DAMAGE, 0);
		ConfigValueNumber<Integer> maxDmg = ConfigValueNumber.forInt(curMaxDmg, 0, 0, Integer.MAX_VALUE);
		maxDmg.addValueListener(src -> {
			int v = src.getValidValue();
			ItemStack stack = localNBT.getEditableItem();
			if (v <= 0) {
				stack.remove(DataComponentTypes.MAX_DAMAGE);
				stack.remove(DataComponentTypes.DAMAGE);
			} else {
				stack.set(DataComponentTypes.MAX_STACK_SIZE, 1);
				if (stack.getCount() > 1)
					stack.setCount(1);
				stack.set(DataComponentTypes.MAX_DAMAGE, v);
			}
			checkSave();
		});
		config.setConfigurable("max_damage", new ConfigItem<>(TextInst.of("Max Durability (0=none)"), maxDmg));

		int curDmg = item.getOrDefault(DataComponentTypes.DAMAGE, 0);
		ConfigValueNumber<Integer> dmg = ConfigValueNumber.forInt(curDmg, 0, 0, Integer.MAX_VALUE);
		dmg.addValueListener(src -> {
			int v = src.getValidValue();
			ItemStack stack = localNBT.getEditableItem();
			if (stack.contains(DataComponentTypes.MAX_DAMAGE)) {
				stack.set(DataComponentTypes.DAMAGE, v);
				checkSave();
			}
		});
		config.setConfigurable("damage", new ConfigItem<>(TextInst.of("Damage Taken"), dmg));

		int curRepair = item.getOrDefault(DataComponentTypes.REPAIR_COST, 0);
		ConfigValueNumber<Integer> repairCost = ConfigValueNumber.forInt(curRepair, 0, 0, Integer.MAX_VALUE);
		repairCost.addValueListener(src -> {
			localNBT.getEditableItem().set(DataComponentTypes.REPAIR_COST, src.getValidValue());
			checkSave();
		});
		config.setConfigurable("repair_cost", new ConfigItem<>(TextInst.of("Anvil Repair Cost"), repairCost));

		EnchantableComponent ench = item.get(DataComponentTypes.ENCHANTABLE);
		ConfigValueNumber<Integer> enchantable = ConfigValueNumber.forInt(ench == null ? 0 : ench.value(), 0, 0, 100);
		enchantable.addValueListener(src -> {
			int v = src.getValidValue();
			if (v <= 0)
				localNBT.getEditableItem().remove(DataComponentTypes.ENCHANTABLE);
			else
				localNBT.getEditableItem().set(DataComponentTypes.ENCHANTABLE, new EnchantableComponent(v));
			checkSave();
		});
		config.setConfigurable("enchantable", new ConfigItem<>(TextInst.of("Enchantability (0=none)"), enchantable));
	}

	@Override
	protected FactoryLink<LocalItem> getFactoryLink() {
		return null;
	}

	@Override
	protected void initEditor() {
		ConfigPanel newPanel = addDrawableChild(new ConfigPanel(16, 64, width - 32, height - 80, config));
		if (panel != null)
			newPanel.setScroll(panel.getScroll());
		panel = newPanel;
	}

}
