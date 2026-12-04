package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.List;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueText;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class AppearanceScreen extends LocalEditorScreen<LocalItem> {

	private final ConfigCategory config;
	private ConfigPanel panel;

	public AppearanceScreen(ItemReference ref) {
		super(TextInst.of("Appearance"), ref);
		ItemStack item = localNBT.getEditableItem();

		config = new ConfigCategory(TextInst.of("Appearance"));

		Boolean glintVal = item.get(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
		String glintCur = glintVal == null ? "Default" : (glintVal ? "On" : "Off");
		ConfigValueDropdown<String> glint = ConfigValueDropdown.forList(glintCur, "Default", List.of("Default", "On", "Off"));
		glint.addValueListener(src -> {
			String v = src.getValidValue();
			if ("Default".equals(v))
				localNBT.getEditableItem().remove(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
			else
				localNBT.getEditableItem().set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, "On".equals(v));
			checkSave();
		});
		config.setConfigurable("glint", new ConfigItem<>(TextInst.of("Glint Override"), glint));

		Rarity rarityVal = item.get(DataComponentTypes.RARITY);
		String rarityCur = rarityVal == null ? "Default" : rarityVal.name();
		ConfigValueDropdown<String> rarity = ConfigValueDropdown.forList(rarityCur, "Default",
				List.of("Default", "COMMON", "UNCOMMON", "RARE", "EPIC"));
		rarity.addValueListener(src -> {
			String v = src.getValidValue();
			if ("Default".equals(v))
				localNBT.getEditableItem().remove(DataComponentTypes.RARITY);
			else
				localNBT.getEditableItem().set(DataComponentTypes.RARITY, Rarity.valueOf(v));
			checkSave();
		});
		config.setConfigurable("rarity", new ConfigItem<>(TextInst.of("Rarity"), rarity));

		Identifier modelId = item.get(DataComponentTypes.ITEM_MODEL);
		ConfigValueText model = new ConfigValueText(200, modelId == null ? "" : modelId.toString(), "minecraft:diamond_sword");
		model.addValueListener(src -> {
			String raw = src.getValidValue().trim();
			if (raw.isEmpty()) {
				localNBT.getEditableItem().remove(DataComponentTypes.ITEM_MODEL);
				checkSave();
			} else {
				try {
					localNBT.getEditableItem().set(DataComponentTypes.ITEM_MODEL, IdentifierInst.of(raw));
					checkSave();
				} catch (Exception ignored) {}
			}
		});
		config.setConfigurable("model", new ConfigItem<>(TextInst.of("Item Model ID"), model));

		DyedColorComponent dyed = item.get(DataComponentTypes.DYED_COLOR);
		ConfigValueText dyeHex = new ConfigValueText(120, dyed == null ? "" : String.format("#%06X", dyed.rgb() & 0xFFFFFF), "#FF00AA");
		dyeHex.addValueListener(src -> {
			String raw = src.getValidValue().trim();
			if (raw.isEmpty()) {
				localNBT.getEditableItem().remove(DataComponentTypes.DYED_COLOR);
				checkSave();
			} else {
				String hex = raw.startsWith("#") ? raw.substring(1) : raw;
				try {
					int rgb = Integer.parseInt(hex, 16) & 0xFFFFFF;
					localNBT.getEditableItem().set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(rgb));
					checkSave();
				} catch (NumberFormatException ignored) {}
			}
		});
		config.setConfigurable("dyecolor", new ConfigItem<>(TextInst.of("Dye Color (#RRGGBB)"), dyeHex));

		Identifier tooltipId = item.get(DataComponentTypes.TOOLTIP_STYLE);
		ConfigValueText tooltipStyle = new ConfigValueText(200, tooltipId == null ? "" : tooltipId.toString(), "namespace:style");
		tooltipStyle.addValueListener(src -> {
			String raw = src.getValidValue().trim();
			if (raw.isEmpty()) {
				localNBT.getEditableItem().remove(DataComponentTypes.TOOLTIP_STYLE);
				checkSave();
			} else {
				try {
					localNBT.getEditableItem().set(DataComponentTypes.TOOLTIP_STYLE, IdentifierInst.of(raw));
					checkSave();
				} catch (Exception ignored) {}
			}
		});
		config.setConfigurable("tooltipstyle", new ConfigItem<>(TextInst.of("Tooltip Style ID"), tooltipStyle));
	}

	@Override
	protected FactoryLink<LocalItem> getFactoryLink() {
		return new FactoryLink<>("nbteditor.display", DisplayScreen::new);
	}

	@Override
	protected void initEditor() {
		ConfigPanel newPanel = addDrawableChild(new ConfigPanel(16, 64, width - 32, height - 80, config));
		if (panel != null)
			newPanel.setScroll(panel.getScroll());
		panel = newPanel;
	}

}
