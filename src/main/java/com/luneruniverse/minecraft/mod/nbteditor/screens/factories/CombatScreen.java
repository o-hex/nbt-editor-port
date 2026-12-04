package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.List;
import java.util.Optional;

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
import net.minecraft.component.type.AttackRangeComponent;
import net.minecraft.component.type.PiercingWeaponComponent;
import net.minecraft.component.type.SwingAnimationComponent;
import net.minecraft.component.type.UseEffectsComponent;
import net.minecraft.component.type.WeaponComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SwingAnimationType;

public class CombatScreen extends LocalEditorScreen<LocalItem> {

	private final ConfigCategory config;
	private ConfigPanel panel;

	public CombatScreen(ItemReference ref) {
		super(TextInst.of("Combat"), ref);
		ItemStack item = localNBT.getEditableItem();

		config = new ConfigCategory(TextInst.of("Combat"));

		WeaponComponent weapon = item.get(DataComponentTypes.WEAPON);
		ConfigValueNumber<Double> shieldDisable = ConfigValueNumber.forDouble(
				weapon == null ? 0.0 : (double) weapon.disableBlockingForSeconds(), 0.0, 0.0, 60.0);
		shieldDisable.addValueListener(src -> {
			float sec = src.getValidValue().floatValue();
			WeaponComponent prev = localNBT.getEditableItem().get(DataComponentTypes.WEAPON);
			int dmg = prev == null ? 1 : prev.itemDamagePerAttack();
			localNBT.getEditableItem().set(DataComponentTypes.WEAPON, new WeaponComponent(dmg, sec));
			checkSave();
		});
		config.setConfigurable("shield_disable", new ConfigItem<>(TextInst.of("Shield Disable (sec)"), shieldDisable));

		AttackRangeComponent range = item.get(DataComponentTypes.ATTACK_RANGE);
		ConfigValueNumber<Double> maxReach = ConfigValueNumber.forDouble(
				range == null ? 0.0 : (double) range.maxRange(), 0.0, 0.0, 64.0);
		maxReach.addValueListener(src -> {
			float v = src.getValidValue().floatValue();
			if (v <= 0.0f)
				localNBT.getEditableItem().remove(DataComponentTypes.ATTACK_RANGE);
			else
				localNBT.getEditableItem().set(DataComponentTypes.ATTACK_RANGE, new AttackRangeComponent(0.0f, v, 0.0f, v, 0.3f, 1.0f));
			checkSave();
		});
		config.setConfigurable("attack_range", new ConfigItem<>(TextInst.of("Attack Reach (0=default)"), maxReach));

		Float minChargeVal = item.get(DataComponentTypes.MINIMUM_ATTACK_CHARGE);
		ConfigValueNumber<Double> minCharge = ConfigValueNumber.forDouble(
				minChargeVal == null ? 0.0 : (double) minChargeVal, 0.0, 0.0, 1.0);
		minCharge.addValueListener(src -> {
			float v = src.getValidValue().floatValue();
			if (v <= 0.0f)
				localNBT.getEditableItem().remove(DataComponentTypes.MINIMUM_ATTACK_CHARGE);
			else
				localNBT.getEditableItem().set(DataComponentTypes.MINIMUM_ATTACK_CHARGE, v);
			checkSave();
		});
		config.setConfigurable("min_charge", new ConfigItem<>(TextInst.of("Min Attack Charge (0..1)"), minCharge));

		PiercingWeaponComponent pierce = item.get(DataComponentTypes.PIERCING_WEAPON);
		ConfigValueBoolean piercing = new ConfigValueBoolean(pierce != null, false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		piercing.addValueListener(src -> {
			if (src.getValidValue())
				localNBT.getEditableItem().set(DataComponentTypes.PIERCING_WEAPON,
						new PiercingWeaponComponent(true, false, Optional.empty(), Optional.empty()));
			else
				localNBT.getEditableItem().remove(DataComponentTypes.PIERCING_WEAPON);
			checkSave();
		});
		config.setConfigurable("piercing", new ConfigItem<>(TextInst.of("Piercing Attack"), piercing));

		SwingAnimationComponent swing = item.get(DataComponentTypes.SWING_ANIMATION);
		String curSwing = swing == null ? "Default" : swing.type().name();
		ConfigValueDropdown<String> swingDrop = ConfigValueDropdown.forList(curSwing, "Default",
				List.of("Default", "WHACK", "STAB", "NONE"));
		swingDrop.addValueListener(src -> {
			String v = src.getValidValue();
			if ("Default".equals(v))
				localNBT.getEditableItem().remove(DataComponentTypes.SWING_ANIMATION);
			else {
				SwingAnimationComponent prev = localNBT.getEditableItem().get(DataComponentTypes.SWING_ANIMATION);
				int dur = prev == null ? 6 : prev.duration();
				localNBT.getEditableItem().set(DataComponentTypes.SWING_ANIMATION,
						new SwingAnimationComponent(SwingAnimationType.valueOf(v), dur));
			}
			checkSave();
		});
		config.setConfigurable("swing", new ConfigItem<>(TextInst.of("Swing Animation"), swingDrop));

		UseEffectsComponent useFx = item.get(DataComponentTypes.USE_EFFECTS);
		ConfigValueBoolean sprintUse = new ConfigValueBoolean(useFx != null && useFx.canSprint(), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		sprintUse.addValueListener(src -> {
			boolean sprint = src.getValidValue();
			UseEffectsComponent prev = localNBT.getEditableItem().get(DataComponentTypes.USE_EFFECTS);
			float speed = prev == null ? (sprint ? 1.0f : 0.2f) : prev.speedMultiplier();
			localNBT.getEditableItem().set(DataComponentTypes.USE_EFFECTS, new UseEffectsComponent(sprint, true, speed));
			checkSave();
		});
		config.setConfigurable("sprint_use", new ConfigItem<>(TextInst.of("Sprint While Using"), sprintUse));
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
