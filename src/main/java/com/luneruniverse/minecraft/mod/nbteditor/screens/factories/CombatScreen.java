package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttackRangeComponent;
import net.minecraft.component.type.BlocksAttacksComponent;
import net.minecraft.component.type.PiercingWeaponComponent;
import net.minecraft.component.type.SwingAnimationComponent;
import net.minecraft.component.type.UseEffectsComponent;
import net.minecraft.component.type.WeaponComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SwingAnimationType;
import net.minecraft.util.Unit;

public class CombatScreen extends LocalEditorScreen<LocalItem> {

	private static final Map<String, SwingAnimationType> SWING_MAP = new LinkedHashMap<>();
	static {
		SWING_MAP.put("Whack", SwingAnimationType.WHACK);
		SWING_MAP.put("Stab", SwingAnimationType.STAB);
		SWING_MAP.put("None", SwingAnimationType.NONE);
	}

	private final ConfigCategory config;
	private ConfigPanel panel;
	private boolean updating = false;

	public CombatScreen(ItemReference ref) {
		super(TextInst.of("Combat"), ref);
		ItemStack item = localNBT.getEditableItem();

		config = new ConfigCategory(TextInst.of("Combat"));

		WeaponComponent weapon = item.get(DataComponentTypes.WEAPON);
		BlocksAttacksComponent blocks = item.get(DataComponentTypes.BLOCKS_ATTACKS);
		AttackRangeComponent range = item.get(DataComponentTypes.ATTACK_RANGE);
		Float minChargeVal = item.get(DataComponentTypes.MINIMUM_ATTACK_CHARGE);
		PiercingWeaponComponent pierce = item.get(DataComponentTypes.PIERCING_WEAPON);
		SwingAnimationComponent swing = item.get(DataComponentTypes.SWING_ANIMATION);
		UseEffectsComponent useFx = item.get(DataComponentTypes.USE_EFFECTS);

		// Toggles
		ConfigValueBoolean shieldToggle = new ConfigValueBoolean(blocks != null, false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean piercing = new ConfigValueBoolean(pierce != null, false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean pierceKb = new ConfigValueBoolean(pierce == null || pierce.dealsKnockback(), true, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean pierceDismount = new ConfigValueBoolean(pierce != null && pierce.dismounts(), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean sprintUse = new ConfigValueBoolean(useFx != null && useFx.canSprint(), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean interactVib = new ConfigValueBoolean(useFx == null || useFx.interactVibrations(), true, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean intangible = new ConfigValueBoolean(item.contains(DataComponentTypes.INTANGIBLE_PROJECTILE), false, 100, ScreenTexts.ON, ScreenTexts.OFF);

		// Dropdown
		String curSwing = "Default";
		if (swing != null) {
			for (Map.Entry<String, SwingAnimationType> e : SWING_MAP.entrySet()) {
				if (e.getValue() == swing.type()) {
					curSwing = e.getKey();
					break;
				}
			}
		}
		ConfigValueDropdown<String> swingDrop = ConfigValueDropdown.forList(curSwing, "Default",
				List.of("Default", "Whack", "Stab", "None"));

		// Number fields
		ConfigValueNumber<Integer> dmgPerAttack = ConfigValueNumber.forInt(weapon == null ? 1 : weapon.itemDamagePerAttack(), 1, 0, 1000);
		ConfigValueNumber<Double> shieldDisable = ConfigValueNumber.forDouble(weapon == null ? 0.0 : (double) weapon.disableBlockingForSeconds(), 0.0, 0.0, 60.0);
		ConfigValueNumber<Double> blockDelay = ConfigValueNumber.forDouble(blocks == null ? 0.25 : (double) blocks.blockDelaySeconds(), 0.25, 0.0, 10.0);
		ConfigValueNumber<Double> maxReach = ConfigValueNumber.forDouble(range == null ? 3.0 : (double) range.maxRange(), 3.0, 0.0, 64.0);
		ConfigValueNumber<Double> minReach = ConfigValueNumber.forDouble(range == null ? 0.0 : (double) range.minRange(), 0.0, 0.0, 64.0);
		ConfigValueNumber<Double> hitboxMargin = ConfigValueNumber.forDouble(range == null ? 0.3 : (double) range.hitboxMargin(), 0.3, 0.0, 5.0);
		ConfigValueNumber<Double> minCharge = ConfigValueNumber.forDouble(minChargeVal == null ? 0.0 : (double) minChargeVal, 0.0, 0.0, 1.0);
		ConfigValueNumber<Integer> swingDur = ConfigValueNumber.forInt(swing == null ? 6 : swing.duration(), 6, 1, 200);
		ConfigValueNumber<Double> useSpeed = ConfigValueNumber.forDouble(useFx == null ? 0.2 : (double) useFx.speedMultiplier(), 0.2, 0.0, 1.0);

		// Listeners
		Runnable syncWeapon = () -> {
			if (updating) return;
			localNBT.getEditableItem().set(DataComponentTypes.WEAPON,
					new WeaponComponent(dmgPerAttack.getValidValue(), shieldDisable.getValidValue().floatValue()));
			checkSave();
		};
		dmgPerAttack.addValueListener(src -> syncWeapon.run());
		shieldDisable.addValueListener(src -> syncWeapon.run());

		Runnable syncShield = () -> {
			if (updating) return;
			if (!shieldToggle.getValidValue()) {
				localNBT.getEditableItem().remove(DataComponentTypes.BLOCKS_ATTACKS);
			} else {
				float delay = blockDelay.getValidValue().floatValue();
				localNBT.getEditableItem().set(DataComponentTypes.BLOCKS_ATTACKS,
						new BlocksAttacksComponent(delay, 1.0f,
								List.of(new BlocksAttacksComponent.DamageReduction(90.0f, Optional.empty(), 0.0f, 1.0f)),
								BlocksAttacksComponent.ItemDamage.DEFAULT,
								Optional.empty(), Optional.empty(), Optional.empty()));
			}
			checkSave();
		};
		shieldToggle.addValueListener(src -> syncShield.run());
		blockDelay.addValueListener(src -> {
			if (updating) return;
			if (!shieldToggle.getValidValue()) {
				updating = true;
				shieldToggle.setValue(true);
				updating = false;
			}
			syncShield.run();
		});

		Runnable syncPierce = () -> {
			if (updating) return;
			if (!piercing.getValidValue())
				localNBT.getEditableItem().remove(DataComponentTypes.PIERCING_WEAPON);
			else
				localNBT.getEditableItem().set(DataComponentTypes.PIERCING_WEAPON,
						new PiercingWeaponComponent(pierceKb.getValidValue(), pierceDismount.getValidValue(), Optional.empty(), Optional.empty()));
			checkSave();
		};
		piercing.addValueListener(src -> syncPierce.run());
		pierceKb.addValueListener(src -> syncPierce.run());
		pierceDismount.addValueListener(src -> syncPierce.run());

		Runnable syncRange = () -> {
			if (updating) return;
			float min = Math.max(0.0f, minReach.getValidValue().floatValue());
			float max = Math.max(min, maxReach.getValidValue().floatValue());
			float margin = Math.max(0.0f, hitboxMargin.getValidValue().floatValue());
			localNBT.getEditableItem().set(DataComponentTypes.ATTACK_RANGE, new AttackRangeComponent(min, max, min, max, margin, 1.0f));
			checkSave();
		};
		maxReach.addValueListener(src -> syncRange.run());
		minReach.addValueListener(src -> syncRange.run());
		hitboxMargin.addValueListener(src -> syncRange.run());

		minCharge.addValueListener(src -> {
			if (updating) return;
			localNBT.getEditableItem().set(DataComponentTypes.MINIMUM_ATTACK_CHARGE, src.getValidValue().floatValue());
			checkSave();
		});

		Runnable syncSwing = () -> {
			if (updating) return;
			String v = swingDrop.getValidValue();
			if ("Default".equals(v))
				localNBT.getEditableItem().remove(DataComponentTypes.SWING_ANIMATION);
			else
				localNBT.getEditableItem().set(DataComponentTypes.SWING_ANIMATION,
						new SwingAnimationComponent(SWING_MAP.get(v), Math.max(1, swingDur.getValidValue())));
			checkSave();
		};
		swingDrop.addValueListener(src -> syncSwing.run());
		swingDur.addValueListener(src -> {
			if (updating) return;
			if ("Default".equals(swingDrop.getValidValue())) {
				updating = true;
				swingDrop.setValue("Whack");
				updating = false;
			}
			syncSwing.run();
		});

		Runnable syncUseFx = () -> {
			if (updating) return;
			localNBT.getEditableItem().set(DataComponentTypes.USE_EFFECTS,
					new UseEffectsComponent(sprintUse.getValidValue(), interactVib.getValidValue(), useSpeed.getValidValue().floatValue()));
			checkSave();
		};
		sprintUse.addValueListener(src -> syncUseFx.run());
		interactVib.addValueListener(src -> syncUseFx.run());
		useSpeed.addValueListener(src -> syncUseFx.run());

		intangible.addValueListener(src -> {
			if (updating) return;
			if (src.getValidValue())
				localNBT.getEditableItem().set(DataComponentTypes.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
			else
				localNBT.getEditableItem().remove(DataComponentTypes.INTANGIBLE_PROJECTILE);
			checkSave();
		});

		// 1. Action bar
		ConfigBar actions = new ConfigBar();
		actions.setConfigurable("reset_all", new ConfigButton(130, TextInst.of("Reset to Defaults"), btn -> {
			updating = true;
			ItemStack stack = localNBT.getEditableItem();
			stack.remove(DataComponentTypes.WEAPON);
			stack.remove(DataComponentTypes.BLOCKS_ATTACKS);
			stack.remove(DataComponentTypes.ATTACK_RANGE);
			stack.remove(DataComponentTypes.MINIMUM_ATTACK_CHARGE);
			stack.remove(DataComponentTypes.PIERCING_WEAPON);
			stack.remove(DataComponentTypes.SWING_ANIMATION);
			stack.remove(DataComponentTypes.USE_EFFECTS);
			stack.remove(DataComponentTypes.INTANGIBLE_PROJECTILE);
			shieldToggle.setValue(false);
			piercing.setValue(false);
			pierceKb.setValue(true);
			pierceDismount.setValue(false);
			sprintUse.setValue(false);
			interactVib.setValue(true);
			intangible.setValue(false);
			swingDrop.setValue("Default");
			dmgPerAttack.setValue(1);
			shieldDisable.setValue(0.0);
			blockDelay.setValue(0.25);
			maxReach.setValue(3.0);
			minReach.setValue(0.0);
			hitboxMargin.setValue(0.3);
			minCharge.setValue(0.0);
			swingDur.setValue(6);
			useSpeed.setValue(0.2);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("actions", actions);

		// 2. Toggles
		config.setConfigurable("shield_toggle", new ConfigItem<>(TextInst.of("Blocks Attacks (Shield)"), shieldToggle));
		config.setConfigurable("piercing", new ConfigItem<>(TextInst.of("Piercing Attack"), piercing));
		config.setConfigurable("pierce_kb", new ConfigItem<>(TextInst.of("Piercing: Knockback"), pierceKb));
		config.setConfigurable("pierce_dismount", new ConfigItem<>(TextInst.of("Piercing: Dismounts"), pierceDismount));
		config.setConfigurable("sprint_use", new ConfigItem<>(TextInst.of("Use: Sprint While Using"), sprintUse));
		config.setConfigurable("interact_vib", new ConfigItem<>(TextInst.of("Use: Interact Vibrations"), interactVib));
		config.setConfigurable("intangible", new ConfigItem<>(TextInst.of("Intangible Projectile"), intangible));

		// 3. Dropdowns
		config.setConfigurable("swing", new ConfigItem<>(TextInst.of("Swing Animation"), swingDrop));

		// 4. Number fields with Default buttons
		config.setConfigurable("dmg_per_attack", withDefault("Weapon: Damage Per Attack", dmgPerAttack, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.WEAPON);
			dmgPerAttack.setValue(1);
			shieldDisable.setValue(0.0);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("shield_disable", withDefault("Weapon: Shield Disable (sec)", shieldDisable, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.WEAPON);
			dmgPerAttack.setValue(1);
			shieldDisable.setValue(0.0);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("block_delay", withDefault("Shield: Block Delay (sec)", blockDelay, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.BLOCKS_ATTACKS);
			shieldToggle.setValue(false);
			blockDelay.setValue(0.25);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("max_reach", withDefault("Attack: Max Reach", maxReach, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.ATTACK_RANGE);
			maxReach.setValue(3.0);
			minReach.setValue(0.0);
			hitboxMargin.setValue(0.3);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("min_reach", withDefault("Attack: Min Reach", minReach, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.ATTACK_RANGE);
			maxReach.setValue(3.0);
			minReach.setValue(0.0);
			hitboxMargin.setValue(0.3);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("hitbox_margin", withDefault("Attack: Hitbox Margin", hitboxMargin, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.ATTACK_RANGE);
			maxReach.setValue(3.0);
			minReach.setValue(0.0);
			hitboxMargin.setValue(0.3);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("min_charge", withDefault("Min Attack Charge (0..1)", minCharge, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.MINIMUM_ATTACK_CHARGE);
			minCharge.setValue(0.0);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("swing_dur", withDefault("Swing Duration (ticks)", swingDur, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.SWING_ANIMATION);
			swingDrop.setValue("Default");
			swingDur.setValue(6);
			updating = false;
			checkSave();
		}));
		config.setConfigurable("use_speed", withDefault("Use Speed Multiplier (0..1)", useSpeed, () -> {
			updating = true;
			localNBT.getEditableItem().remove(DataComponentTypes.USE_EFFECTS);
			sprintUse.setValue(false);
			interactVib.setValue(true);
			useSpeed.setValue(0.2);
			updating = false;
			checkSave();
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
