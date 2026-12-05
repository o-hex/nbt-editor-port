package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.luneruniverse.minecraft.mod.nbteditor.containers.ContainerIO;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalEntity;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalNBT;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.IdentifierInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVMisc;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.ScreenTexts;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.NBTReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigBar;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigButton;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigCategory;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigHiddenDataNamed;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigList;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPath;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValue;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueDropdown;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueNumber;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueText;
import com.luneruniverse.minecraft.mod.nbteditor.screens.containers.ContainerScreen;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.TagNames;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;

import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class EntityScreen<L extends LocalNBT> extends LocalEditorScreen<L> {

	public static boolean isSupported(NBTReference<?> ref) {
		LocalNBT nbt = ref.getLocalNBT();
		if (nbt instanceof LocalEntity)
			return true;
		if (nbt instanceof LocalItem li) {
			return li.getEditableItem().getItem() instanceof SpawnEggItem || li.getEditableItem().getItem() == Items.ARMOR_STAND;
		}
		return false;
	}

	private static final Map<String, String> GENERAL_FLAGS = new LinkedHashMap<>();
	private static final Map<String, String> ARMOR_STAND_FLAGS = new LinkedHashMap<>();
	static {
		GENERAL_FLAGS.put("No AI", "NoAI");
		GENERAL_FLAGS.put("Invulnerable", "Invulnerable");
		GENERAL_FLAGS.put("Silent", "Silent");
		GENERAL_FLAGS.put("No Gravity", "NoGravity");
		GENERAL_FLAGS.put("Glowing", "Glowing");
		GENERAL_FLAGS.put("Persistent", "PersistenceRequired");
		GENERAL_FLAGS.put("Custom Name Visible", "CustomNameVisible");

		ARMOR_STAND_FLAGS.put("Armor Stand: Show Arms", "ShowArms");
		ARMOR_STAND_FLAGS.put("Armor Stand: No Base Plate", "NoBasePlate");
		ARMOR_STAND_FLAGS.put("Armor Stand: Small", "Small");
		ARMOR_STAND_FLAGS.put("Armor Stand: Marker", "Marker");
	}

	private static String formatShortId(Identifier id) {
		return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
	}

	private static String toFullId(String raw) {
		return raw.contains(":") ? raw : "minecraft:" + raw;
	}

	@SuppressWarnings("unchecked")
	private static ConfigValueDropdown<String> getBarDropdown(ConfigCategory cat, String bar, String key) {
		return ((ConfigItem<ConfigValueDropdown<String>>) ((ConfigBar) cat.getConfigurable(bar)).getConfigurable(key)).getValue();
	}

	@SuppressWarnings("unchecked")
	private static ConfigValueNumber<Integer> getBarInt(ConfigCategory cat, String bar, String key) {
		return ((ConfigItem<ConfigValueNumber<Integer>>) ((ConfigBar) cat.getConfigurable(bar)).getConfigurable(key)).getValue();
	}

	@SuppressWarnings("unchecked")
	private static ConfigValueBoolean getBarBool(ConfigCategory cat, String bar, String key) {
		return ((ConfigItem<ConfigValueBoolean>) ((ConfigBar) cat.getConfigurable(bar)).getConfigurable(key)).getValue();
	}

	@SuppressWarnings("unchecked")
	private static ConfigValueText getBarText(ConfigCategory cat, String bar, String key) {
		return ((ConfigItem<ConfigValueText>) ((ConfigBar) cat.getConfigurable(bar)).getConfigurable(key)).getValue();
	}

	private final ConfigCategory config;
	private ConfigPanel panel;
	private final Map<String, ConfigValueBoolean> toggles = new LinkedHashMap<>();
	private boolean updating = false;

	public EntityScreen(NBTReference<L> ref) {
		super(TextInst.of("Entity & Spawn Egg"), ref);

		config = new ConfigCategory(TextInst.of("Entity & Spawn Egg"));

		boolean isSpawnEgg = localNBT instanceof LocalItem li && li.getEditableItem().getItem() instanceof SpawnEggItem;
		boolean isArmorStand = isArmorStand();
		NbtCompound tag = readEntityTag();

		String defaultEntityId = getDefaultEntityId();
		ConfigValueText entityIdField = new ConfigValueText(200, tag.getString("id").orElse(""), defaultEntityId);
		if (isSpawnEgg) {
			entityIdField.addValueListener(src -> {
				if (updating) return;
				String raw = src.getValidValue().trim();
				if (raw.isEmpty()) return;
				try {
					Identifier id = IdentifierInst.of(raw);
					if (Registries.ENTITY_TYPE.containsId(id)) {
						NbtCompound cur = readEntityTag();
						cur.putString("id", id.toString());
						writeEntityTagRaw(cur);
						checkSave();
					}
				} catch (Exception ignored) {}
			});
		}

		// Blank-when-unset numeric fields with dim placeholder hints
		ConfigValueNumber<Double> healthField = ConfigValueNumber.forDouble(20.0, 20.0, 0.0, 1000000.0);
		healthField.setText(tag.contains("Health") ? String.valueOf(tag.getFloat("Health").orElse(20.0f)) : "");
		healthField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putFloat("Health", src.getValidValue().floatValue());
			writeEntityTag(cur);
			checkSave();
		});

		ConfigValueNumber<Double> absorptionField = ConfigValueNumber.forDouble(0.0, 0.0, 0.0, 1000000.0);
		absorptionField.setText(tag.contains("AbsorptionAmount") ? String.valueOf(tag.getFloat("AbsorptionAmount").orElse(0.0f)) : "");
		absorptionField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putFloat("AbsorptionAmount", src.getValidValue().floatValue());
			writeEntityTag(cur);
			checkSave();
		});

		ConfigValueNumber<Integer> ageField = ConfigValueNumber.forInt(0, 0, Integer.MIN_VALUE, Integer.MAX_VALUE);
		ageField.setText(tag.contains("Age") ? String.valueOf(tag.getInt("Age").orElse(0)) : "");
		ageField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putInt("Age", src.getValidValue());
			writeEntityTag(cur);
			checkSave();
		});

		ConfigValueNumber<Integer> fireField = ConfigValueNumber.forInt(0, 0, Short.MIN_VALUE, Short.MAX_VALUE);
		fireField.setText(tag.contains("Fire") ? String.valueOf(tag.getShort("Fire").orElse((short) 0)) : "");
		fireField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putShort("Fire", src.getValidValue().shortValue());
			writeEntityTag(cur);
			checkSave();
		});

		String initFuseKey = getFuseKey(tag);
		ConfigValueNumber<Integer> fuseField = ConfigValueNumber.forInt(80, 80, 0, Short.MAX_VALUE);
		fuseField.setText(tag.contains(initFuseKey) ? String.valueOf(tag.getShort(initFuseKey).orElse((short) 80)) : "");
		fuseField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			String fk = getFuseKey(cur);
			cur.remove("Fuse");
			cur.remove("fuse");
			cur.putShort(fk, src.getValidValue().shortValue());
			writeEntityTag(cur);
			checkSave();
		});

		String initExplKey = getExplosionKey(tag);
		ConfigValueNumber<Integer> explosionPowerField = ConfigValueNumber.forInt(1, 1, 0, 127);
		explosionPowerField.setText(tag.contains(initExplKey) ? String.valueOf(tag.getByte(initExplKey).orElse((byte) 1)) : "");
		explosionPowerField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			String ek = getExplosionKey(cur);
			cur.remove("ExplosionPower");
			cur.remove("ExplosionRadius");
			cur.putByte(ek, src.getValidValue().byteValue());
			writeEntityTag(cur);
			checkSave();
		});

		// Build sorted status effect & entity type lists
		List<String> effectNames = new ArrayList<>();
		Registries.STATUS_EFFECT.streamEntries().forEach(e -> effectNames.add(formatShortId(e.registryKey().getValue())));
		effectNames.sort(String::compareToIgnoreCase);
		String firstEffect = effectNames.isEmpty() ? "speed" : effectNames.get(0);

		List<String> entityNames = new ArrayList<>();
		Registries.ENTITY_TYPE.streamEntries().forEach(e -> entityNames.add(formatShortId(e.registryKey().getValue())));
		entityNames.sort(String::compareToIgnoreCase);
		String firstEntity = entityNames.contains("skeleton") ? "skeleton" : (entityNames.isEmpty() ? "zombie" : entityNames.get(0));

		// Active Potion Effects (active_effects)
		ConfigCategory effectTemplate = new ConfigCategory();
		ConfigBar effRow1 = new ConfigBar();
		effRow1.setConfigurable("effect", new ConfigItem<>(TextInst.of("Effect"),
				ConfigValueDropdown.forList(firstEffect, firstEffect, effectNames)));
		effRow1.setConfigurable("amp", new ConfigItem<>(TextInst.of("Amp"),
				ConfigValueNumber.forInt(0, 0, 0, 255)));
		effRow1.setConfigurable("dur", new ConfigItem<>(TextInst.of("Ticks (-1=Inf)"),
				ConfigValueNumber.forInt(-1, -1, -1, Integer.MAX_VALUE)));
		effectTemplate.setConfigurable("row1", effRow1);
		ConfigBar effRow2 = new ConfigBar();
		effRow2.setConfigurable("ambient", new ConfigItem<>(TextInst.of("Ambient"),
				new ConfigValueBoolean(false, false, 55, TextInst.of("Yes"), TextInst.of("No"))));
		effRow2.setConfigurable("particles", new ConfigItem<>(TextInst.of("Particles"),
				new ConfigValueBoolean(true, true, 55, TextInst.of("Yes"), TextInst.of("No"))));
		effRow2.setConfigurable("icon", new ConfigItem<>(TextInst.of("Icon"),
				new ConfigValueBoolean(true, true, 55, TextInst.of("Yes"), TextInst.of("No"))));
		effectTemplate.setConfigurable("row2", effRow2);

		ConfigList activeEffectsList = new ConfigList(TextInst.of("Active Potion Effects"), false, effectTemplate);
		Runnable loadEffects = () -> {
			activeEffectsList.clearConfigurables();
			NbtList list = readEntityTag().getListOrEmpty("active_effects");
			for (NbtElement el : list) {
				if (!(el instanceof NbtCompound eff)) continue;
				ConfigCategory entry = effectTemplate.clone(true);
				String rawId = eff.getString("id").orElse(firstEffect);
				String shortId = rawId.startsWith("minecraft:") ? rawId.substring("minecraft:".length()) : rawId;
				if (effectNames.contains(shortId))
					getBarDropdown(entry, "row1", "effect").setValue(shortId);
				getBarInt(entry, "row1", "amp").setValue(eff.getByte("amplifier").orElse((byte) 0) & 0xFF);
				getBarInt(entry, "row1", "dur").setValue(eff.getInt("duration").orElse(-1));
				getBarBool(entry, "row2", "ambient").setValue(eff.getBoolean("ambient").orElse(false));
				getBarBool(entry, "row2", "particles").setValue(eff.getBoolean("show_particles").orElse(true));
				getBarBool(entry, "row2", "icon").setValue(eff.getBoolean("show_icon").orElse(true));
				activeEffectsList.addConfigurable(entry);
			}
		};
		loadEffects.run();
		activeEffectsList.addValueListener(src -> {
			if (updating) return;
			NbtList newList = new NbtList();
			for (ConfigPath path : activeEffectsList.getConfigurables().values()) {
				ConfigCategory entry = (ConfigCategory) path;
				NbtCompound eff = new NbtCompound();
				eff.putString("id", toFullId(getBarDropdown(entry, "row1", "effect").getValidValue()));
				int amp = getBarInt(entry, "row1", "amp").isValueValid() ? getBarInt(entry, "row1", "amp").getValidValue() : 0;
				int dur = getBarInt(entry, "row1", "dur").isValueValid() ? getBarInt(entry, "row1", "dur").getValidValue() : -1;
				eff.putByte("amplifier", (byte) Math.max(0, Math.min(255, amp)));
				eff.putInt("duration", dur);
				eff.putBoolean("ambient", getBarBool(entry, "row2", "ambient").getValidValue());
				eff.putBoolean("show_particles", getBarBool(entry, "row2", "particles").getValidValue());
				eff.putBoolean("show_icon", getBarBool(entry, "row2", "icon").getValidValue());
				newList.add(eff);
			}
			NbtCompound cur = readEntityTag();
			if (newList.isEmpty())
				cur.remove("active_effects");
			else
				cur.put("active_effects", newList);
			writeEntityTag(cur);
			checkSave();
		});

		// Passengers (Passengers list)
		ConfigCategory passVisible = new ConfigCategory();
		ConfigBar passRow1 = new ConfigBar();
		passRow1.setConfigurable("type", new ConfigItem<>(TextInst.of("Entity"),
				ConfigValueDropdown.forList(firstEntity, firstEntity, entityNames)));
		passRow1.setConfigurable("name", new ConfigItem<>(TextInst.of("Name"),
				new ConfigValueText(120, "", "Optional name")));
		passVisible.setConfigurable("row1", passRow1);
		ConfigBar passRow2 = new ConfigBar();
		passRow2.setConfigurable("no_ai", new ConfigItem<>(TextInst.of("NoAI"),
				new ConfigValueBoolean(false, false, 50, TextInst.of("Yes"), TextInst.of("No"))));
		passRow2.setConfigurable("silent", new ConfigItem<>(TextInst.of("Silent"),
				new ConfigValueBoolean(false, false, 50, TextInst.of("Yes"), TextInst.of("No"))));
		passRow2.setConfigurable("invuln", new ConfigItem<>(TextInst.of("Invuln"),
				new ConfigValueBoolean(false, false, 50, TextInst.of("Yes"), TextInst.of("No"))));
		passVisible.setConfigurable("row2", passRow2);

		ConfigHiddenDataNamed<ConfigCategory, NbtCompound> passTemplate = new ConfigHiddenDataNamed<>(
				passVisible, new NbtCompound(), (d, defs) -> defs ? new NbtCompound() : d.copy());
		ConfigList passengersList = new ConfigList(TextInst.of("Passengers"), false, passTemplate);
		Runnable loadPassengers = () -> {
			passengersList.clearConfigurables();
			NbtList list = readEntityTag().getListOrEmpty("Passengers");
			for (NbtElement el : list) {
				if (!(el instanceof NbtCompound pNbt)) continue;
				ConfigHiddenDataNamed<ConfigCategory, NbtCompound> hidden = passTemplate.clone(true);
				hidden.setData(pNbt.copy());
				ConfigCategory entry = hidden.getVisible();
				String rawId = pNbt.getString("id").orElse(firstEntity);
				String shortId = rawId.startsWith("minecraft:") ? rawId.substring("minecraft:".length()) : rawId;
				if (entityNames.contains(shortId))
					getBarDropdown(entry, "row1", "type").setValue(shortId);
				String pName = "";
				if (pNbt.contains("CustomName")) {
					try {
						Text parsed = TextInst.fromNbtElement(pNbt.get("CustomName"));
						if (parsed != null) pName = parsed.getString();
					} catch (Exception ignored) {}
				}
				getBarText(entry, "row1", "name").setValue(pName);
				getBarBool(entry, "row2", "no_ai").setValue(pNbt.getBoolean("NoAI").orElse(false));
				getBarBool(entry, "row2", "silent").setValue(pNbt.getBoolean("Silent").orElse(false));
				getBarBool(entry, "row2", "invuln").setValue(pNbt.getBoolean("Invulnerable").orElse(false));
				passengersList.addConfigurable(hidden);
			}
		};
		loadPassengers.run();
		passengersList.addValueListener(src -> {
			if (updating) return;
			NbtList newList = new NbtList();
			for (ConfigPath path : passengersList.getConfigurables().values()) {
				@SuppressWarnings("unchecked")
				ConfigHiddenDataNamed<ConfigCategory, NbtCompound> hidden =
						(ConfigHiddenDataNamed<ConfigCategory, NbtCompound>) path;
				ConfigCategory entry = hidden.getVisible();
				NbtCompound pNbt = hidden.getData() != null ? hidden.getData().copy() : new NbtCompound();
				pNbt.putString("id", toFullId(getBarDropdown(entry, "row1", "type").getValidValue()));
				String pName = getBarText(entry, "row1", "name").getValidValue().trim();
				if (pName.isEmpty())
					pNbt.remove("CustomName");
				else
					pNbt.put("CustomName", TextInst.toNbtElement(TextInst.of(pName)));
				if (getBarBool(entry, "row2", "no_ai").getValidValue()) pNbt.putBoolean("NoAI", true); else pNbt.remove("NoAI");
				if (getBarBool(entry, "row2", "silent").getValidValue()) pNbt.putBoolean("Silent", true); else pNbt.remove("Silent");
				if (getBarBool(entry, "row2", "invuln").getValidValue()) pNbt.putBoolean("Invulnerable", true); else pNbt.remove("Invulnerable");
				hidden.setData(pNbt.copy());
				newList.add(pNbt);
			}
			NbtCompound cur = readEntityTag();
			if (newList.isEmpty())
				cur.remove("Passengers");
			else
				cur.put("Passengers", newList);
			writeEntityTag(cur);
			checkSave();
		});

		Runnable refreshUI = () -> {
			updating = true;
			NbtCompound cur = readEntityTag();
			for (Map.Entry<String, ConfigValueBoolean> e : toggles.entrySet())
				e.getValue().setValue(cur.getBoolean(e.getKey()).orElse(false));
			entityIdField.setValue(cur.getString("id").orElse(""));
			healthField.setText(cur.contains("Health") ? String.valueOf(cur.getFloat("Health").orElse(20.0f)) : "");
			absorptionField.setText(cur.contains("AbsorptionAmount") ? String.valueOf(cur.getFloat("AbsorptionAmount").orElse(0.0f)) : "");
			ageField.setText(cur.contains("Age") ? String.valueOf(cur.getInt("Age").orElse(0)) : "");
			fireField.setText(cur.contains("Fire") ? String.valueOf(cur.getShort("Fire").orElse((short) 0)) : "");
			String fk = getFuseKey(cur);
			fuseField.setText(cur.contains(fk) ? String.valueOf(cur.getShort(fk).orElse((short) 80)) : "");
			String ek = getExplosionKey(cur);
			explosionPowerField.setText(cur.contains(ek) ? String.valueOf(cur.getByte(ek).orElse((byte) 1)) : "");
			loadEffects.run();
			loadPassengers.run();
			updating = false;
			checkSave();
		};

		// 1. Action bar
		ConfigBar actionBar = new ConfigBar();
		actionBar.setConfigurable("reset", new ConfigButton(130, TextInst.of("Reset to Defaults"), btn -> {
			NbtCompound cur = readEntityTag();
			for (String key : GENERAL_FLAGS.values())
				cur.remove(key);
			for (String key : ARMOR_STAND_FLAGS.values())
				cur.remove(key);
			cur.remove("CustomName");
			cur.remove("Health");
			cur.remove("AbsorptionAmount");
			cur.remove("Age");
			cur.remove("Fire");
			cur.remove("Fuse");
			cur.remove("fuse");
			cur.remove("ExplosionPower");
			cur.remove("ExplosionRadius");
			cur.remove("active_effects");
			cur.remove("Passengers");
			if (isSpawnEgg)
				cur.putString("id", defaultEntityId);
			writeEntityTag(cur);
			refreshUI.run();
		}));
		actionBar.setConfigurable("edit_name", new ConfigButton(130, TextInst.of("Edit Entity Name"), btn ->
				closeSafely(() -> client.setScreen(new EntityNameScreen<>(ref)))));
		if (ContainerIO.isContainer(localNBT)) {
			actionBar.setConfigurable("equip", new ConfigButton(130, TextInst.of("Equipment Slots"), btn ->
					closeSafely(() -> ContainerScreen.show(ref))));
		}
		config.setConfigurable("actions", actionBar);

		// 2. Toggles
		addFlagToggles(GENERAL_FLAGS, tag);
		if (isArmorStand)
			addFlagToggles(ARMOR_STAND_FLAGS, tag);

		// 3. Text & Number fields with Default buttons
		if (isSpawnEgg) {
			config.setConfigurable("entity_id", withDefault("Entity Type ID", entityIdField, () -> {
				NbtCompound cur = readEntityTag();
				cur.putString("id", defaultEntityId);
				writeEntityTagRaw(cur);
				refreshUI.run();
			}));
		}
		config.setConfigurable("health", withDefault("Health", healthField, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("Health");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("absorption", withDefault("Absorption", absorptionField, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("AbsorptionAmount");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("age", withDefault("Age (ticks, <0 = baby)", ageField, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("Age");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("fire", withDefault("Fire Ticks", fireField, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("Fire");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("fuse", withDefault("Fuse (TNT/Creeper ticks)", fuseField, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("Fuse");
			cur.remove("fuse");
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("explosion_power", withDefault("Explosion Power / Radius", explosionPowerField, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("ExplosionPower");
			cur.remove("ExplosionRadius");
			writeEntityTag(cur);
			refreshUI.run();
		}));

		// 4. Active Potion Effects & Passengers
		config.setConfigurable("active_effects", activeEffectsList);
		config.setConfigurable("passengers", passengersList);
	}

	private <T, V extends ConfigValue<T, V>> ConfigBar withDefault(String label, V field, Runnable onReset) {
		ConfigBar row = new ConfigBar();
		row.setConfigurable("val", new ConfigItem<>(TextInst.of(label), field));
		row.setConfigurable("def", new ConfigButton(60, TextInst.of("Default"), btn -> onReset.run()));
		return row;
	}

	private void addFlagToggles(Map<String, String> flags, NbtCompound tag) {
		for (Map.Entry<String, String> entry : flags.entrySet()) {
			String label = entry.getKey();
			String nbtKey = entry.getValue();
			boolean val = tag.getBoolean(nbtKey).orElse(false);
			ConfigValueBoolean toggle = new ConfigValueBoolean(val, false, 100, ScreenTexts.ON, ScreenTexts.OFF);
			toggle.addValueListener(src -> {
				if (updating) return;
				NbtCompound cur = readEntityTag();
				if (src.getValidValue())
					cur.putBoolean(nbtKey, true);
				else
					cur.remove(nbtKey);
				writeEntityTag(cur);
				checkSave();
			});
			toggles.put(nbtKey, toggle);
			config.setConfigurable(nbtKey, new ConfigItem<>(TextInst.of(label), toggle));
		}
	}

	private String getFuseKey(NbtCompound tag) {
		String id = tag.getString("id").orElse(getDefaultEntityId());
		return "minecraft:creeper".equals(id) ? "Fuse" : "fuse";
	}

	private String getExplosionKey(NbtCompound tag) {
		String id = tag.getString("id").orElse(getDefaultEntityId());
		return "minecraft:creeper".equals(id) ? "ExplosionRadius" : "ExplosionPower";
	}

	private boolean isArmorStand() {
		if (localNBT instanceof LocalEntity le)
			return le.getEntityType() == EntityType.ARMOR_STAND;
		if (localNBT instanceof LocalItem li)
			return li.getEditableItem().getItem() == Items.ARMOR_STAND;
		return false;
	}

	private String getDefaultEntityId() {
		if (localNBT instanceof LocalEntity le)
			return EntityType.getId(le.getEntityType()).toString();
		if (localNBT instanceof LocalItem li) {
			ItemStack item = li.getEditableItem();
			if (item.getItem() == Items.ARMOR_STAND)
				return EntityType.getId(EntityType.ARMOR_STAND).toString();
			if (item.getItem() instanceof SpawnEggItem) {
				ItemStack clean = new ItemStack(item.getItem());
				return EntityType.getId(MVMisc.getEntityType(clean)).toString();
			}
		}
		return "minecraft:pig";
	}

	private NbtCompound readEntityTag() {
		if (localNBT instanceof LocalEntity)
			return localNBT.getOrCreateNBT();
		if (localNBT instanceof LocalItem li) {
			NbtCompound nbt = li.getEditableItem().manager$getNbt();
			if (nbt != null)
				return nbt.getCompound(TagNames.ENTITY_TAG).orElse(new NbtCompound()).copy();
		}
		return new NbtCompound();
	}

	private void writeEntityTagRaw(NbtCompound entityTag) {
		if (localNBT instanceof LocalEntity) {
			localNBT.setNBT(entityTag);
			return;
		}
		if (localNBT instanceof LocalItem li) {
			li.getEditableItem().manager$modifyNbt(nbt -> nbt.put(TagNames.ENTITY_TAG, entityTag));
		}
	}

	private void writeEntityTag(NbtCompound entityTag) {
		if (localNBT instanceof LocalEntity) {
			localNBT.setNBT(entityTag);
			return;
		}
		if (localNBT instanceof LocalItem li) {
			ItemStack item = li.getEditableItem();
			String fallbackId = entityTag.contains("id") ? entityTag.getString("id").orElse(getDefaultEntityId()) : getDefaultEntityId();
			item.manager$modifyNbt(nbt -> nbt.put(TagNames.ENTITY_TAG, MainUtil.fillId(entityTag, fallbackId)));
		}
	}

	@Override
	protected FactoryLink<L> getFactoryLink() {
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
