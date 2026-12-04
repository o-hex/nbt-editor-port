package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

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
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueNumber;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.item.ItemStack;

public class ToolScreen extends LocalEditorScreen<LocalItem> {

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

		// Number fields
		ConfigValueNumber<Double> speed = ConfigValueNumber.forDouble(
				tool == null ? 1.0 : (double) tool.defaultMiningSpeed(), 1.0, 0.01, 100000.0);
		ConfigValueNumber<Integer> dmgPerBlock = ConfigValueNumber.forInt(
				tool == null ? 1 : tool.damagePerBlock(), 1, 0, 1000);

		Runnable syncTool = () -> {
			if (updating) return;
			ItemStack stack = localNBT.getEditableItem();
			ToolComponent prev = stack.get(DataComponentTypes.TOOL);
			List<ToolComponent.Rule> rules = prev != null ? prev.rules() : List.of();
			stack.set(DataComponentTypes.TOOL, new ToolComponent(
					rules, speed.getValidValue().floatValue(), dmgPerBlock.getValidValue(), creativeBreak.getValidValue()));
			checkSave();
		};
		creativeBreak.addValueListener(src -> syncTool.run());
		speed.addValueListener(src -> syncTool.run());
		dmgPerBlock.addValueListener(src -> syncTool.run());

		// 1. Action bar
		ConfigBar actions = new ConfigBar();
		actions.setConfigurable("reset_all", new ConfigButton(130, TextInst.of("Reset to Defaults"), btn -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.TOOL);
			speed.setValue(1.0);
			dmgPerBlock.setValue(1);
			creativeBreak.setValue(true);
			updating = false;
			checkSave();
		}));
		actions.setConfigurable("instant_preset", new ConfigButton(150, TextInst.of("Preset: Instant Mine"), btn -> {
			updating = true;
			localNBT.getEditableItem().set(DataComponentTypes.TOOL, new ToolComponent(List.of(), 9999.0f, 0, true));
			speed.setValue(9999.0);
			dmgPerBlock.setValue(0);
			creativeBreak.setValue(true);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("actions", actions);

		// 2. Toggle
		config.setConfigurable("creative_break", new ConfigItem<>(TextInst.of("Break Blocks In Creative"), creativeBreak));

		// 3. Number fields with Default buttons
		config.setConfigurable("speed", withDefault("Default Mining Speed", speed, () -> {
			updating = true;
			speed.setValue(1.0);
			updating = false;
			syncTool.run();
		}));
		config.setConfigurable("damage_per_block", withDefault("Damage Per Block", dmgPerBlock, () -> {
			updating = true;
			dmgPerBlock.setValue(1);
			updating = false;
			syncTool.run();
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
