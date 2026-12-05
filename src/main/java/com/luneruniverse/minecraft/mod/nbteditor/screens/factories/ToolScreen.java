package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.ArrayList;
import java.util.List;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.ScreenTexts;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigBar;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigButton;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueNumber;

import net.minecraft.block.Block;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;

public class ToolScreen extends LocalEditorScreen<LocalItem> {

	private static <T> void restoreDefault(ItemStack stack, ComponentType<T> type) {
		T def = stack.getDefaultComponents().get(type);
		if (def != null)
			stack.set(type, def);
		else
			stack.remove(type);
	}

	private static List<ToolComponent.Rule> buildRulesForPreset(String preset, float ruleSpeed) {
		List<ToolComponent.Rule> rules = new ArrayList<>();
		if ("Pickaxe".equals(preset) || "All Mineable".equals(preset))
			addTagRule(rules, BlockTags.PICKAXE_MINEABLE, ruleSpeed);
		if ("Axe".equals(preset) || "All Mineable".equals(preset))
			addTagRule(rules, BlockTags.AXE_MINEABLE, ruleSpeed);
		if ("Shovel".equals(preset) || "All Mineable".equals(preset))
			addTagRule(rules, BlockTags.SHOVEL_MINEABLE, ruleSpeed);
		if ("Hoe".equals(preset) || "All Mineable".equals(preset))
			addTagRule(rules, BlockTags.HOE_MINEABLE, ruleSpeed);
		return rules;
	}

	private static void addTagRule(List<ToolComponent.Rule> rules, TagKey<Block> tag, float speed) {
		Registries.BLOCK.getOptional(tag).ifPresent(entryList ->
				rules.add(ToolComponent.Rule.ofAlwaysDropping(entryList, speed)));
	}

	private final ConfigCategory config;
	private ConfigPanel panel;
	private boolean updating = false;

	public ToolScreen(ItemReference ref) {
		super(TextInst.of("Tool"), ref);
		ItemStack item = localNBT.getEditableItem();

		config = new ConfigCategory(TextInst.of("Tool"));

		ToolComponent tool = item.get(DataComponentTypes.TOOL);

		// Toggle
		ConfigValueBoolean creativeBreak = new ConfigValueBoolean(
				tool == null || tool.canDestroyBlocksInCreative(), true, 100, ScreenTexts.ON, ScreenTexts.OFF);

		// Dropdown
		ConfigValueDropdown<String> rulePreset = ConfigValueDropdown.forList(
				"Keep Existing", "Keep Existing",
				List.of("Keep Existing", "None", "Pickaxe", "Axe", "Shovel", "Hoe", "All Mineable"));

		// Blank-when-unset Number fields
		ConfigValueNumber<Double> speed = ConfigValueNumber.forDouble(1.0, 1.0, 0.01, 100000.0);
		speed.setText(tool != null ? String.valueOf(tool.defaultMiningSpeed()) : "");

		ConfigValueNumber<Double> ruleSpeed = ConfigValueNumber.forDouble(8.0, 8.0, 0.01, 100000.0);
		ruleSpeed.setText("");

		ConfigValueNumber<Integer> dmgPerBlock = ConfigValueNumber.forInt(1, 1, 0, 1000);
		dmgPerBlock.setText(tool != null ? String.valueOf(tool.damagePerBlock()) : "");

		Runnable syncTool = () -> {
			if (updating) return;
			ItemStack stack = localNBT.getEditableItem();
			ToolComponent prev = stack.get(DataComponentTypes.TOOL);
			String preset = rulePreset.getValidValue();
			float rSpd = ruleSpeed.isValueValid() ? Math.max(0.01f, ruleSpeed.getValidValue().floatValue()) : 8.0f;
			List<ToolComponent.Rule> rules;
			if ("Keep Existing".equals(preset))
				rules = prev != null ? prev.rules() : List.of();
			else if ("None".equals(preset))
				rules = List.of();
			else
				rules = buildRulesForPreset(preset, rSpd);

			float spd = speed.isValueValid() ? Math.max(0.01f, speed.getValidValue().floatValue()) : (prev != null ? prev.defaultMiningSpeed() : 1.0f);
			int dmg = dmgPerBlock.isValueValid() ? dmgPerBlock.getValidValue() : (prev != null ? prev.damagePerBlock() : 1);
			stack.set(DataComponentTypes.TOOL, new ToolComponent(rules, spd, dmg, creativeBreak.getValidValue()));
			checkSave();
		};
		creativeBreak.addValueListener(src -> syncTool.run());
		rulePreset.addValueListener(src -> syncTool.run());
		speed.addValueListener(src -> syncTool.run());
		ruleSpeed.addValueListener(src -> {
			if (updating) return;
			if (!"Keep Existing".equals(rulePreset.getValidValue()) && !"None".equals(rulePreset.getValidValue()))
				syncTool.run();
		});
		dmgPerBlock.addValueListener(src -> syncTool.run());

		Runnable refreshUI = () -> {
			updating = true;
			ToolComponent t = localNBT.getEditableItem().get(DataComponentTypes.TOOL);
			speed.setText(t != null ? String.valueOf(t.defaultMiningSpeed()) : "");
			dmgPerBlock.setText(t != null ? String.valueOf(t.damagePerBlock()) : "");
			creativeBreak.setValue(t == null || t.canDestroyBlocksInCreative());
			rulePreset.setValue("Keep Existing");
			updating = false;
			checkSave();
		};

		// 1. Action bar
		ConfigBar actions = new ConfigBar();
		actions.setConfigurable("reset_all", new ConfigButton(125, TextInst.of("Reset to Defaults"), btn -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.TOOL);
			refreshUI.run();
		}));
		actions.setConfigurable("instant_preset", new ConfigButton(130, TextInst.of("Preset: Instant Mine"), btn -> {
			List<ToolComponent.Rule> allRules = buildRulesForPreset("All Mineable", 9999.0f);
			localNBT.getEditableItem().set(DataComponentTypes.TOOL, new ToolComponent(allRules, 9999.0f, 0, true));
			refreshUI.run();
		}));
		actions.setConfigurable("omni_preset", new ConfigButton(125, TextInst.of("Preset: Omni-Tool"), btn -> {
			List<ToolComponent.Rule> allRules = buildRulesForPreset("All Mineable", 10.0f);
			localNBT.getEditableItem().set(DataComponentTypes.TOOL, new ToolComponent(allRules, 1.0f, 1, true));
			refreshUI.run();
		}));
		config.setConfigurable("actions", actions);

		// 2. Toggle
		config.setConfigurable("creative_break", new ConfigItem<>(TextInst.of("Break Blocks In Creative"), creativeBreak));

		// 3. Dropdown
		config.setConfigurable("rule_preset", new ConfigItem<>(TextInst.of("Mineable Drop Rules"), rulePreset));

		// 4. Number fields with Default buttons
		config.setConfigurable("speed", withDefault("Default Mining Speed", speed, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.TOOL);
			refreshUI.run();
		}));
		config.setConfigurable("rule_speed", withDefault("Rule Mining Speed", ruleSpeed, () -> {
			updating = true;
			ruleSpeed.setText("");
			updating = false;
		}));
		config.setConfigurable("damage_per_block", withDefault("Damage Per Block", dmgPerBlock, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.TOOL);
			refreshUI.run();
		}));
	}

	private ConfigBar withDefault(String label, ConfigValueNumber<?> field, Runnable onReset) {
		ConfigBar row = new ConfigBar();
		row.setConfigurable("val", new ConfigItem<>(TextInst.of(label), field));
		row.setConfigurable("def", new ConfigButton(60, TextInst.of("Default"), btn -> onReset.run()));
		return row;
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
