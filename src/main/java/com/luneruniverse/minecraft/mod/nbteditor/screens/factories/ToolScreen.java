package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.List;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.ScreenTexts;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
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

	public ToolScreen(ItemReference ref) {
		super(TextInst.of("Tool"), ref);
		ItemStack item = localNBT.getEditableItem();

		config = new ConfigCategory(TextInst.of("Tool"));

		ToolComponent tool = item.get(DataComponentTypes.TOOL);
		ConfigValueNumber<Double> speed = ConfigValueNumber.forDouble(
				tool == null ? 1.0 : (double) tool.defaultMiningSpeed(), 1.0, 0.01, 100000.0);
		speed.addValueListener(src -> {
			ItemStack stack = localNBT.getEditableItem();
			ToolComponent prev = stack.get(DataComponentTypes.TOOL);
			List<ToolComponent.Rule> rules = prev != null ? prev.rules() : List.of();
			int dmg = prev != null ? prev.damagePerBlock() : 1;
			boolean creative = prev == null || prev.canDestroyBlocksInCreative();
			stack.set(DataComponentTypes.TOOL, new ToolComponent(rules, src.getValidValue().floatValue(), dmg, creative));
			checkSave();
		});
		config.setConfigurable("speed", new ConfigItem<>(TextInst.of("Default Mining Speed"), speed));

		ConfigValueNumber<Integer> dmgPerBlock = ConfigValueNumber.forInt(
				tool == null ? 1 : tool.damagePerBlock(), 1, 0, 1000);
		dmgPerBlock.addValueListener(src -> {
			ItemStack stack = localNBT.getEditableItem();
			ToolComponent prev = stack.get(DataComponentTypes.TOOL);
			List<ToolComponent.Rule> rules = prev != null ? prev.rules() : List.of();
			float spd = prev != null ? prev.defaultMiningSpeed() : 1.0f;
			boolean creative = prev == null || prev.canDestroyBlocksInCreative();
			stack.set(DataComponentTypes.TOOL, new ToolComponent(rules, spd, src.getValidValue(), creative));
			checkSave();
		});
		config.setConfigurable("damage_per_block", new ConfigItem<>(TextInst.of("Damage Per Block"), dmgPerBlock));

		ConfigValueBoolean creativeBreak = new ConfigValueBoolean(
				tool == null || tool.canDestroyBlocksInCreative(), true, 100, ScreenTexts.ON, ScreenTexts.OFF);
		creativeBreak.addValueListener(src -> {
			ItemStack stack = localNBT.getEditableItem();
			ToolComponent prev = stack.get(DataComponentTypes.TOOL);
			List<ToolComponent.Rule> rules = prev != null ? prev.rules() : List.of();
			float spd = prev != null ? prev.defaultMiningSpeed() : 1.0f;
			int dmg = prev != null ? prev.damagePerBlock() : 1;
			stack.set(DataComponentTypes.TOOL, new ToolComponent(rules, spd, dmg, src.getValidValue()));
			checkSave();
		});
		config.setConfigurable("creative_break", new ConfigItem<>(TextInst.of("Break Blocks in Creative"), creativeBreak));

		config.setConfigurable("instant_preset", new ConfigButton(150, TextInst.of("Preset: Instant Mine"), btn -> {
			localNBT.getEditableItem().set(DataComponentTypes.TOOL, new ToolComponent(List.of(), 9999.0f, 0, true));
			speed.setValue(9999.0);
			dmgPerBlock.setValue(0);
			creativeBreak.setValue(true);
			checkSave();
		}));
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
