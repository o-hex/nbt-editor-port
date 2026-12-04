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

import net.minecraft.component.ComponentType;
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

	private static <T> void restoreDefault(ItemStack stack, ComponentType<T> type) {
		T def = stack.getDefaultComponents().get(type);
		if (def != null)
			stack.set(type, def);
		else
			stack.remove(type);
	}

	private static String swingLabel(SwingAnimationComponent swing) {
		if (swing == null) return "Default";
		for (Map.Entry<String, SwingAnimationType> e : SWING_MAP.entrySet()) {
			if (e.getValue() == swing.type()) return e.getKey();
		}
		return "Default";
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
		ConfigValueDropdown<String> swingDrop = ConfigValueDropdown.forList(
				swingLabel(swing), "Default", List.of("Default", "Whack", "Stab", "None"));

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
				restoreDefault(localNBT.getEditableItem(), DataComponentTypes.SWING_ANIMATION);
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

		Runnable refreshUI = () -> {
			updating = true;
			ItemStack s = localNBT.getEditableItem();
			WeaponComponent w = s.get(DataComponentTypes.WEAPON);
			BlocksAttacksComponent b = s.get(DataComponentTypes.BLOCKS_ATTACKS);
			AttackRangeComponent r = s.get(DataComponentTypes.ATTACK_RANGE);
			Float mc = s.get(DataComponentTypes.MINIMUM_ATTACK_CHARGE);
			PiercingWeaponComponent p = s.get(DataComponentTypes.PIERCING_WEAPON);
			SwingAnimationComponent sw = s.get(DataComponentTypes.SWING_ANIMATION);
			UseEffectsComponent u = s.get(DataComponentTypes.USE_EFFECTS);

			shieldToggle.setValue(b != null);
			piercing.setValue(p != null);
			pierceKb.setValue(p == null || p.dealsKnockback());
			pierceDismount.setValue(p != null && p.dismounts());
			sprintUse.setValue(u != null && u.canSprint());
			interactVib.setValue(u == null || u.interactVibrations());
			intangible.setValue(s.contains(DataComponentTypes.INTANGIBLE_PROJECTILE));
			swingDrop.setValue(swingLabel(sw));
			dmgPerAttack.setValue(w == null ? 1 : w.itemDamagePerAttack());
			shieldDisable.setValue(w == null ? 0.0 : (double) w.disableBlockingForSeconds());
			blockDelay.setValue(b == null ? 0.25 : (double) b.blockDelaySeconds());
			maxReach.setValue(r == null ? 3.0 : (double) r.maxRange());
			minReach.setValue(r == null ? 0.0 : (double) r.minRange());
			hitboxMargin.setValue(r == null ? 0.3 : (double) r.hitboxMargin());
			minCharge.setValue(mc == null ? 0.0 : (double) mc);
			swingDur.setValue(sw == null ? 6 : sw.duration());
			useSpeed.setValue(u == null ? 0.2 : (double) u.speedMultiplier());
			updating = false;
			checkSave();
		};

		// 1. Action bar
		ConfigBar actions = new ConfigBar();
		actions.setConfigurable("reset_all", new ConfigButton(130, TextInst.of("Reset to Defaults"), btn -> {
			ItemStack stack = localNBT.getEditableItem();
			restoreDefault(stack, DataComponentTypes.WEAPON);
			restoreDefault(stack, DataComponentTypes.BLOCKS_ATTACKS);
			restoreDefault(stack, DataComponentTypes.ATTACK_RANGE);
			restoreDefault(stack, DataComponentTypes.MINIMUM_ATTACK_CHARGE);
			restoreDefault(stack, DataComponentTypes.PIERCING_WEAPON);
			restoreDefault(stack, DataComponentTypes.SWING_ANIMATION);
			restoreDefault(stack, DataComponentTypes.USE_EFFECTS);
			restoreDefault(stack, DataComponentTypes.INTANGIBLE_PROJECTILE);
			refreshUI.run();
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
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.WEAPON);
			refreshUI.run();
		}));
		config.setConfigurable("shield_disable", withDefault("Weapon: Shield Disable (sec)", shieldDisable, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.WEAPON);
			refreshUI.run();
		}));
		config.setConfigurable("block_delay", withDefault("Shield: Block Delay (sec)", blockDelay, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.BLOCKS_ATTACKS);
			refreshUI.run();
		}));
		config.setConfigurable("max_reach", withDefault("Attack: Max Reach", maxReach, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ATTACK_RANGE);
			refreshUI.run();
		}));
		config.setConfigurable("min_reach", withDefault("Attack: Min Reach", minReach, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ATTACK_RANGE);
			refreshUI.run();
		}));
		config.setConfigurable("hitbox_margin", withDefault("Attack: Hitbox Margin", hitboxMargin, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ATTACK_RANGE);
			refreshUI.run();
		}));
		config.setConfigurable("min_charge", withDefault("Min Attack Charge (0..1)", minCharge, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.MINIMUM_ATTACK_CHARGE);
			refreshUI.run();
		}));
		config.setConfigurable("swing_dur", withDefault("Swing Duration (ticks)", swingDur, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.SWING_ANIMATION);
			refreshUI.run();
		}));
		config.setConfigurable("use_speed", withDefault("Use Speed Multiplier (0..1)", useSpeed, () -> {
			restoreDefault(localNBT.getEditableItem(), DataComponentTypes.USE_EFFECTS);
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
