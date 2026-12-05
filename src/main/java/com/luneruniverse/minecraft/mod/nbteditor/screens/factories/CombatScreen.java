package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.ScreenTexts;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigBar;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigButton;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValue;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueNumber;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueText;

import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttackRangeComponent;
import net.minecraft.component.type.BlocksAttacksComponent;
import net.minecraft.component.type.KineticWeaponComponent;
import net.minecraft.component.type.PiercingWeaponComponent;
import net.minecraft.component.type.SwingAnimationComponent;
import net.minecraft.component.type.UseEffectsComponent;
import net.minecraft.component.type.WeaponComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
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

	private static Optional<RegistryEntry<SoundEvent>> parseSound(String raw) {
		String s = raw == null ? "" : raw.trim();
		if (s.isEmpty()) return Optional.empty();
		try {
			return Registries.SOUND_EVENT.getEntry(IdentifierInst.of(s)).map(e -> e);
		} catch (Exception ignored) {
			return Optional.empty();
		}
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
		KineticWeaponComponent kinetic = item.get(DataComponentTypes.KINETIC_WEAPON);
		SwingAnimationComponent swing = item.get(DataComponentTypes.SWING_ANIMATION);
		UseEffectsComponent useFx = item.get(DataComponentTypes.USE_EFFECTS);

		// Toggles
		ConfigValueBoolean shieldToggle = new ConfigValueBoolean(blocks != null, false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean piercing = new ConfigValueBoolean(pierce != null, false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean pierceKb = new ConfigValueBoolean(pierce == null || pierce.dealsKnockback(), true, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean pierceDismount = new ConfigValueBoolean(pierce != null && pierce.dismounts(), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean kineticToggle = new ConfigValueBoolean(kinetic != null, false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean sprintUse = new ConfigValueBoolean(useFx != null && useFx.canSprint(), false, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean interactVib = new ConfigValueBoolean(useFx == null || useFx.interactVibrations(), true, 100, ScreenTexts.ON, ScreenTexts.OFF);
		ConfigValueBoolean intangible = new ConfigValueBoolean(item.contains(DataComponentTypes.INTANGIBLE_PROJECTILE), false, 100, ScreenTexts.ON, ScreenTexts.OFF);

		// Dropdown
		ConfigValueDropdown<String> swingDrop = ConfigValueDropdown.forList(
				swingLabel(swing), "Default", List.of("Default", "Whack", "Stab", "None"));

		// Blank-when-unset Number & Text fields
		ConfigValueNumber<Integer> dmgPerAttack = ConfigValueNumber.forInt(1, 1, 0, 1000);
		dmgPerAttack.setText(weapon != null ? String.valueOf(weapon.itemDamagePerAttack()) : "");
		ConfigValueNumber<Double> shieldDisable = ConfigValueNumber.forDouble(0.0, 0.0, 0.0, 60.0);
		shieldDisable.setText(weapon != null ? String.valueOf(weapon.disableBlockingForSeconds()) : "");

		BlocksAttacksComponent.DamageReduction initDr = (blocks != null && !blocks.damageReductions().isEmpty())
				? blocks.damageReductions().get(0) : null;
		ConfigValueNumber<Double> blockDelay = ConfigValueNumber.forDouble(0.25, 0.25, 0.0, 10.0);
		blockDelay.setText(blocks != null ? String.valueOf(blocks.blockDelaySeconds()) : "");
		ConfigValueNumber<Double> disableCdScale = ConfigValueNumber.forDouble(1.0, 1.0, 0.0, 10.0);
		disableCdScale.setText(blocks != null ? String.valueOf(blocks.disableCooldownScale()) : "");
		ConfigValueNumber<Double> blockAngle = ConfigValueNumber.forDouble(90.0, 90.0, 1.0, 360.0);
		blockAngle.setText(initDr != null ? String.valueOf(initDr.horizontalBlockingAngle()) : "");
		ConfigValueNumber<Double> blockBase = ConfigValueNumber.forDouble(0.0, 0.0, 0.0, 1000.0);
		blockBase.setText(initDr != null ? String.valueOf(initDr.base()) : "");
		ConfigValueNumber<Double> blockFactor = ConfigValueNumber.forDouble(1.0, 1.0, 0.0, 1.0);
		blockFactor.setText(initDr != null ? String.valueOf(initDr.factor()) : "");

		ConfigValueNumber<Double> maxReach = ConfigValueNumber.forDouble(3.0, 3.0, 0.0, 64.0);
		maxReach.setText(range != null ? String.valueOf(range.maxRange()) : "");
		ConfigValueNumber<Double> minReach = ConfigValueNumber.forDouble(0.0, 0.0, 0.0, 64.0);
		minReach.setText(range != null ? String.valueOf(range.minRange()) : "");
		ConfigValueNumber<Double> maxCreativeReach = ConfigValueNumber.forDouble(5.0, 5.0, 0.0, 64.0);
		maxCreativeReach.setText(range != null ? String.valueOf(range.maxCreativeRange()) : "");
		ConfigValueNumber<Double> minCreativeReach = ConfigValueNumber.forDouble(0.0, 0.0, 0.0, 64.0);
		minCreativeReach.setText(range != null ? String.valueOf(range.minCreativeRange()) : "");
		ConfigValueNumber<Double> hitboxMargin = ConfigValueNumber.forDouble(0.3, 0.3, 0.0, 5.0);
		hitboxMargin.setText(range != null ? String.valueOf(range.hitboxMargin()) : "");
		ConfigValueNumber<Double> mobFactor = ConfigValueNumber.forDouble(1.0, 1.0, 0.0, 2.0);
		mobFactor.setText(range != null ? String.valueOf(range.mobFactor()) : "");

		ConfigValueNumber<Double> minCharge = ConfigValueNumber.forDouble(0.0, 0.0, 0.0, 1.0);
		minCharge.setText(minChargeVal != null ? String.valueOf(minChargeVal) : "");

		ConfigValueText pierceSound = new ConfigValueText(200,
				(pierce != null && pierce.sound().isPresent()) ? pierce.sound().get().getIdAsString() : "", "minecraft:item.spear.use");
		ConfigValueText pierceHitSound = new ConfigValueText(200,
				(pierce != null && pierce.hitSound().isPresent()) ? pierce.hitSound().get().getIdAsString() : "", "minecraft:item.spear.hit");

		ConfigValueNumber<Integer> kinDelay = ConfigValueNumber.forInt(10, 10, 0, 200);
		kinDelay.setText(kinetic != null ? String.valueOf(kinetic.delayTicks()) : "");
		ConfigValueNumber<Integer> kinCooldown = ConfigValueNumber.forInt(10, 10, 0, 200);
		kinCooldown.setText(kinetic != null ? String.valueOf(kinetic.contactCooldownTicks()) : "");
		ConfigValueNumber<Double> kinDmgMult = ConfigValueNumber.forDouble(1.0, 1.0, 0.0, 100.0);
		kinDmgMult.setText(kinetic != null ? String.valueOf(kinetic.damageMultiplier()) : "");
		ConfigValueNumber<Double> kinForward = ConfigValueNumber.forDouble(0.0, 0.0, 0.0, 10.0);
		kinForward.setText(kinetic != null ? String.valueOf(kinetic.forwardMovement()) : "");
		ConfigValueNumber<Double> kinMinSpeed = ConfigValueNumber.forDouble(4.0, 4.0, 0.0, 100.0);
		kinMinSpeed.setText((kinetic != null && kinetic.damageConditions().isPresent())
				? String.valueOf(kinetic.damageConditions().get().minRelativeSpeed()) : "");

		ConfigValueNumber<Integer> swingDur = ConfigValueNumber.forInt(6, 6, 1, 200);
		swingDur.setText(swing != null ? String.valueOf(swing.duration()) : "");
		ConfigValueNumber<Double> useSpeed = ConfigValueNumber.forDouble(0.2, 0.2, 0.0, 1.0);
		useSpeed.setText(useFx != null ? String.valueOf(useFx.speedMultiplier()) : "");

		// Listeners
		Runnable syncWeapon = () -> {
			if (updating) return;
			int dmg = dmgPerAttack.isValueValid() ? dmgPerAttack.getValidValue() : 1;
			float dis = shieldDisable.isValueValid() ? shieldDisable.getValidValue().floatValue() : 0.0f;
			localNBT.getEditableItem().set(DataComponentTypes.WEAPON, new WeaponComponent(dmg, dis));
			checkSave();
		};
		dmgPerAttack.addValueListener(src -> syncWeapon.run());
		shieldDisable.addValueListener(src -> syncWeapon.run());

		Runnable syncShield = () -> {
			if (updating) return;
			if (!shieldToggle.getValidValue()) {
				localNBT.getEditableItem().remove(DataComponentTypes.BLOCKS_ATTACKS);
			} else {
				float delay = blockDelay.isValueValid() ? blockDelay.getValidValue().floatValue() : 0.25f;
				float cdScale = disableCdScale.isValueValid() ? disableCdScale.getValidValue().floatValue() : 1.0f;
				float angle = blockAngle.isValueValid() ? Math.max(1.0f, blockAngle.getValidValue().floatValue()) : 90.0f;
				float base = blockBase.isValueValid() ? blockBase.getValidValue().floatValue() : 0.0f;
				float factor = blockFactor.isValueValid() ? blockFactor.getValidValue().floatValue() : 1.0f;
				localNBT.getEditableItem().set(DataComponentTypes.BLOCKS_ATTACKS,
						new BlocksAttacksComponent(delay, cdScale,
								List.of(new BlocksAttacksComponent.DamageReduction(angle, Optional.empty(), base, factor)),
								BlocksAttacksComponent.ItemDamage.DEFAULT,
								Optional.empty(), Optional.empty(), Optional.empty()));
			}
			checkSave();
		};
		shieldToggle.addValueListener(src -> syncShield.run());
		Runnable enableAndSyncShield = () -> {
			if (updating) return;
			if (!shieldToggle.getValidValue()) { updating = true; shieldToggle.setValue(true); updating = false; }
			syncShield.run();
		};
		blockDelay.addValueListener(src -> enableAndSyncShield.run());
		disableCdScale.addValueListener(src -> enableAndSyncShield.run());
		blockAngle.addValueListener(src -> enableAndSyncShield.run());
		blockBase.addValueListener(src -> enableAndSyncShield.run());
		blockFactor.addValueListener(src -> enableAndSyncShield.run());

		Runnable syncPierce = () -> {
			if (updating) return;
			if (!piercing.getValidValue())
				localNBT.getEditableItem().remove(DataComponentTypes.PIERCING_WEAPON);
			else
				localNBT.getEditableItem().set(DataComponentTypes.PIERCING_WEAPON,
						new PiercingWeaponComponent(pierceKb.getValidValue(), pierceDismount.getValidValue(),
								parseSound(pierceSound.getValidValue()), parseSound(pierceHitSound.getValidValue())));
			checkSave();
		};
		piercing.addValueListener(src -> syncPierce.run());
		pierceKb.addValueListener(src -> syncPierce.run());
		pierceDismount.addValueListener(src -> syncPierce.run());
		pierceSound.addValueListener(src -> { if (piercing.getValidValue()) syncPierce.run(); });
		pierceHitSound.addValueListener(src -> { if (piercing.getValidValue()) syncPierce.run(); });

		Runnable syncKinetic = () -> {
			if (updating) return;
			if (!kineticToggle.getValidValue()) {
				localNBT.getEditableItem().remove(DataComponentTypes.KINETIC_WEAPON);
			} else {
				int cd = kinCooldown.isValueValid() ? kinCooldown.getValidValue() : 10;
				int del = kinDelay.isValueValid() ? kinDelay.getValidValue() : 10;
				float mult = kinDmgMult.isValueValid() ? kinDmgMult.getValidValue().floatValue() : 1.0f;
				float fwd = kinForward.isValueValid() ? kinForward.getValidValue().floatValue() : 0.0f;
				float minSpd = kinMinSpeed.isValueValid() ? kinMinSpeed.getValidValue().floatValue() : 4.0f;
				Optional<KineticWeaponComponent.Condition> dmgCond = KineticWeaponComponent.Condition.ofMinRelativeSpeed(100, minSpd);
				localNBT.getEditableItem().set(DataComponentTypes.KINETIC_WEAPON,
						new KineticWeaponComponent(cd, del, Optional.empty(), Optional.empty(), dmgCond,
								fwd, mult, Optional.empty(), Optional.empty()));
			}
			checkSave();
		};
		kineticToggle.addValueListener(src -> syncKinetic.run());
		Runnable enableAndSyncKinetic = () -> {
			if (updating) return;
			if (!kineticToggle.getValidValue()) { updating = true; kineticToggle.setValue(true); updating = false; }
			syncKinetic.run();
		};
		kinDelay.addValueListener(src -> enableAndSyncKinetic.run());
		kinCooldown.addValueListener(src -> enableAndSyncKinetic.run());
		kinDmgMult.addValueListener(src -> enableAndSyncKinetic.run());
		kinForward.addValueListener(src -> enableAndSyncKinetic.run());
		kinMinSpeed.addValueListener(src -> enableAndSyncKinetic.run());

		Runnable syncRange = () -> {
			if (updating) return;
			float min = minReach.isValueValid() ? Math.max(0.0f, minReach.getValidValue().floatValue()) : 0.0f;
			float max = maxReach.isValueValid() ? Math.max(min, maxReach.getValidValue().floatValue()) : Math.max(min, 3.0f);
			float minC = minCreativeReach.isValueValid() ? Math.max(0.0f, minCreativeReach.getValidValue().floatValue()) : min;
			float maxC = maxCreativeReach.isValueValid() ? Math.max(minC, maxCreativeReach.getValidValue().floatValue()) : Math.max(minC, max);
			float margin = hitboxMargin.isValueValid() ? Math.max(0.0f, hitboxMargin.getValidValue().floatValue()) : 0.3f;
			float mob = mobFactor.isValueValid() ? Math.max(0.0f, mobFactor.getValidValue().floatValue()) : 1.0f;
			localNBT.getEditableItem().set(DataComponentTypes.ATTACK_RANGE, new AttackRangeComponent(min, max, minC, maxC, margin, mob));
			checkSave();
		};
		maxReach.addValueListener(src -> syncRange.run());
		minReach.addValueListener(src -> syncRange.run());
		maxCreativeReach.addValueListener(src -> syncRange.run());
		minCreativeReach.addValueListener(src -> syncRange.run());
		hitboxMargin.addValueListener(src -> syncRange.run());
		mobFactor.addValueListener(src -> syncRange.run());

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
			else {
				int dur = swingDur.isValueValid() ? Math.max(1, swingDur.getValidValue()) : 6;
				localNBT.getEditableItem().set(DataComponentTypes.SWING_ANIMATION,
						new SwingAnimationComponent(SWING_MAP.get(v), dur));
			}
			checkSave();
		};
		swingDrop.addValueListener(src -> syncSwing.run());
		swingDur.addValueListener(src -> {
			if (updating) return;
			if ("Default".equals(swingDrop.getValidValue())) { updating = true; swingDrop.setValue("Whack"); updating = false; }
			syncSwing.run();
		});

		Runnable syncUseFx = () -> {
			if (updating) return;
			float spd = useSpeed.isValueValid() ? useSpeed.getValidValue().floatValue() : 0.2f;
			localNBT.getEditableItem().set(DataComponentTypes.USE_EFFECTS,
					new UseEffectsComponent(sprintUse.getValidValue(), interactVib.getValidValue(), spd));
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
			BlocksAttacksComponent.DamageReduction dr = (b != null && !b.damageReductions().isEmpty()) ? b.damageReductions().get(0) : null;
			AttackRangeComponent r = s.get(DataComponentTypes.ATTACK_RANGE);
			Float mc = s.get(DataComponentTypes.MINIMUM_ATTACK_CHARGE);
			PiercingWeaponComponent p = s.get(DataComponentTypes.PIERCING_WEAPON);
			KineticWeaponComponent k = s.get(DataComponentTypes.KINETIC_WEAPON);
			SwingAnimationComponent sw = s.get(DataComponentTypes.SWING_ANIMATION);
			UseEffectsComponent u = s.get(DataComponentTypes.USE_EFFECTS);

			shieldToggle.setValue(b != null);
			piercing.setValue(p != null);
			pierceKb.setValue(p == null || p.dealsKnockback());
			pierceDismount.setValue(p != null && p.dismounts());
			kineticToggle.setValue(k != null);
			sprintUse.setValue(u != null && u.canSprint());
			interactVib.setValue(u == null || u.interactVibrations());
			intangible.setValue(s.contains(DataComponentTypes.INTANGIBLE_PROJECTILE));
			swingDrop.setValue(swingLabel(sw));

			dmgPerAttack.setText(w != null ? String.valueOf(w.itemDamagePerAttack()) : "");
			shieldDisable.setText(w != null ? String.valueOf(w.disableBlockingForSeconds()) : "");
			blockDelay.setText(b != null ? String.valueOf(b.blockDelaySeconds()) : "");
			disableCdScale.setText(b != null ? String.valueOf(b.disableCooldownScale()) : "");
			blockAngle.setText(dr != null ? String.valueOf(dr.horizontalBlockingAngle()) : "");
			blockBase.setText(dr != null ? String.valueOf(dr.base()) : "");
			blockFactor.setText(dr != null ? String.valueOf(dr.factor()) : "");
			maxReach.setText(r != null ? String.valueOf(r.maxRange()) : "");
			minReach.setText(r != null ? String.valueOf(r.minRange()) : "");
			maxCreativeReach.setText(r != null ? String.valueOf(r.maxCreativeRange()) : "");
			minCreativeReach.setText(r != null ? String.valueOf(r.minCreativeRange()) : "");
			hitboxMargin.setText(r != null ? String.valueOf(r.hitboxMargin()) : "");
			mobFactor.setText(r != null ? String.valueOf(r.mobFactor()) : "");
			minCharge.setText(mc != null ? String.valueOf(mc) : "");
			pierceSound.setValue((p != null && p.sound().isPresent()) ? p.sound().get().getIdAsString() : "");
			pierceHitSound.setValue((p != null && p.hitSound().isPresent()) ? p.hitSound().get().getIdAsString() : "");
			kinDelay.setText(k != null ? String.valueOf(k.delayTicks()) : "");
			kinCooldown.setText(k != null ? String.valueOf(k.contactCooldownTicks()) : "");
			kinDmgMult.setText(k != null ? String.valueOf(k.damageMultiplier()) : "");
			kinForward.setText(k != null ? String.valueOf(k.forwardMovement()) : "");
			kinMinSpeed.setText((k != null && k.damageConditions().isPresent()) ? String.valueOf(k.damageConditions().get().minRelativeSpeed()) : "");
			swingDur.setText(sw != null ? String.valueOf(sw.duration()) : "");
			useSpeed.setText(u != null ? String.valueOf(u.speedMultiplier()) : "");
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
			restoreDefault(stack, DataComponentTypes.KINETIC_WEAPON);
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
		config.setConfigurable("kinetic_toggle", new ConfigItem<>(TextInst.of("Kinetic Weapon (Charge)"), kineticToggle));
		config.setConfigurable("sprint_use", new ConfigItem<>(TextInst.of("Use: Sprint While Using"), sprintUse));
		config.setConfigurable("interact_vib", new ConfigItem<>(TextInst.of("Use: Interact Vibrations"), interactVib));
		config.setConfigurable("intangible", new ConfigItem<>(TextInst.of("Intangible Projectile"), intangible));

		// 3. Dropdown
		config.setConfigurable("swing", new ConfigItem<>(TextInst.of("Swing Animation"), swingDrop));

		// 4. Number & Text fields with Default buttons
		config.setConfigurable("dmg_per_attack", withDefault("Weapon: Damage Per Attack", dmgPerAttack, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.WEAPON); refreshUI.run(); }));
		config.setConfigurable("shield_disable", withDefault("Weapon: Shield Disable (sec)", shieldDisable, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.WEAPON); refreshUI.run(); }));
		config.setConfigurable("block_delay", withDefault("Shield: Block Delay (sec)", blockDelay, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.BLOCKS_ATTACKS); refreshUI.run(); }));
		config.setConfigurable("disable_cd_scale", withDefault("Shield: Disable Cooldown Scale", disableCdScale, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.BLOCKS_ATTACKS); refreshUI.run(); }));
		config.setConfigurable("block_angle", withDefault("Shield: Blocking Angle (°)", blockAngle, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.BLOCKS_ATTACKS); refreshUI.run(); }));
		config.setConfigurable("block_base", withDefault("Shield: Reduction Base", blockBase, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.BLOCKS_ATTACKS); refreshUI.run(); }));
		config.setConfigurable("block_factor", withDefault("Shield: Reduction Factor", blockFactor, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.BLOCKS_ATTACKS); refreshUI.run(); }));
		config.setConfigurable("max_reach", withDefault("Attack: Max Reach", maxReach, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ATTACK_RANGE); refreshUI.run(); }));
		config.setConfigurable("min_reach", withDefault("Attack: Min Reach", minReach, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ATTACK_RANGE); refreshUI.run(); }));
		config.setConfigurable("max_c_reach", withDefault("Attack: Max Creative Reach", maxCreativeReach, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ATTACK_RANGE); refreshUI.run(); }));
		config.setConfigurable("min_c_reach", withDefault("Attack: Min Creative Reach", minCreativeReach, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ATTACK_RANGE); refreshUI.run(); }));
		config.setConfigurable("hitbox_margin", withDefault("Attack: Hitbox Margin", hitboxMargin, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ATTACK_RANGE); refreshUI.run(); }));
		config.setConfigurable("mob_factor", withDefault("Attack: Mob Reach Factor", mobFactor, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.ATTACK_RANGE); refreshUI.run(); }));
		config.setConfigurable("min_charge", withDefault("Min Attack Charge (0..1)", minCharge, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.MINIMUM_ATTACK_CHARGE); refreshUI.run(); }));
		config.setConfigurable("pierce_sound", withDefault("Piercing: Sound ID", pierceSound, () -> { updating = true; pierceSound.setValue(""); updating = false; syncPierce.run(); }));
		config.setConfigurable("pierce_hit_sound", withDefault("Piercing: Hit Sound ID", pierceHitSound, () -> { updating = true; pierceHitSound.setValue(""); updating = false; syncPierce.run(); }));
		config.setConfigurable("kin_delay", withDefault("Kinetic: Delay (ticks)", kinDelay, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.KINETIC_WEAPON); refreshUI.run(); }));
		config.setConfigurable("kin_cd", withDefault("Kinetic: Contact Cooldown", kinCooldown, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.KINETIC_WEAPON); refreshUI.run(); }));
		config.setConfigurable("kin_dmg", withDefault("Kinetic: Damage Multiplier", kinDmgMult, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.KINETIC_WEAPON); refreshUI.run(); }));
		config.setConfigurable("kin_fwd", withDefault("Kinetic: Forward Movement", kinForward, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.KINETIC_WEAPON); refreshUI.run(); }));
		config.setConfigurable("kin_spd", withDefault("Kinetic: Min Relative Speed", kinMinSpeed, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.KINETIC_WEAPON); refreshUI.run(); }));
		config.setConfigurable("swing_dur", withDefault("Swing Duration (ticks)", swingDur, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.SWING_ANIMATION); refreshUI.run(); }));
		config.setConfigurable("use_speed", withDefault("Use Speed Multiplier (0..1)", useSpeed, () -> { restoreDefault(localNBT.getEditableItem(), DataComponentTypes.USE_EFFECTS); refreshUI.run(); }));
	}

	private <T, V extends ConfigValue<T, V>> ConfigBar withDefault(String label, V field, Runnable onReset) {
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
