package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import java.util.LinkedHashMap;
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
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigItem;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigPanel;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValue;
import com.luneruniverse.minecraft.mod.nbteditor.screens.configurable.ConfigValueBoolean;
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
import net.minecraft.registry.Registries;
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

		// Text & number fields (declared before actionBar so reset can refresh them)
		String defaultEntityId = getDefaultEntityId();
		String curEntityId = tag.getString("id").orElse(defaultEntityId);
		ConfigValueText entityIdField = new ConfigValueText(200, curEntityId, defaultEntityId);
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

		ConfigValueText customNameField = new ConfigValueText(200, tag.getString("CustomName").orElse(""), "Entity Name");
		customNameField.addValueListener(src -> {
			if (updating) return;
			String raw = src.getValidValue();
			NbtCompound cur = readEntityTag();
			if (raw.isEmpty())
				cur.remove("CustomName");
			else
				cur.putString("CustomName", raw);
			writeEntityTag(cur);
			checkSave();
		});

		ConfigValueNumber<Double> healthField = ConfigValueNumber.forDouble(
				(double) tag.getFloat("Health").orElse(20.0f), 20.0, 0.0, 1000000.0);
		healthField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putFloat("Health", src.getValidValue().floatValue());
			writeEntityTag(cur);
			checkSave();
		});

		ConfigValueNumber<Double> absorptionField = ConfigValueNumber.forDouble(
				(double) tag.getFloat("AbsorptionAmount").orElse(0.0f), 0.0, 0.0, 1000000.0);
		absorptionField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putFloat("AbsorptionAmount", src.getValidValue().floatValue());
			writeEntityTag(cur);
			checkSave();
		});

		ConfigValueNumber<Integer> ageField = ConfigValueNumber.forInt(
				tag.getInt("Age").orElse(0), 0, Integer.MIN_VALUE, Integer.MAX_VALUE);
		ageField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putInt("Age", src.getValidValue());
			writeEntityTag(cur);
			checkSave();
		});

		ConfigValueNumber<Integer> fireField = ConfigValueNumber.forInt(
				(int) tag.getShort("Fire").orElse((short) 0), 0, Short.MIN_VALUE, Short.MAX_VALUE);
		fireField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putShort("Fire", src.getValidValue().shortValue());
			writeEntityTag(cur);
			checkSave();
		});

		ConfigValueNumber<Integer> fuseField = ConfigValueNumber.forInt(
				(int) tag.getShort("Fuse").orElse((short) 80), 80, 0, Short.MAX_VALUE);
		fuseField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putShort("Fuse", src.getValidValue().shortValue());
			writeEntityTag(cur);
			checkSave();
		});

		ConfigValueNumber<Integer> explosionPowerField = ConfigValueNumber.forInt(
				(int) tag.getByte("ExplosionPower").orElse((byte) 1), 1, 0, 127);
		explosionPowerField.addValueListener(src -> {
			if (updating) return;
			NbtCompound cur = readEntityTag();
			cur.putByte("ExplosionPower", src.getValidValue().byteValue());
			writeEntityTag(cur);
			checkSave();
		});

		Runnable refreshUI = () -> {
			updating = true;
			NbtCompound cur = readEntityTag();
			for (Map.Entry<String, ConfigValueBoolean> e : toggles.entrySet())
				e.getValue().setValue(cur.getBoolean(e.getKey()).orElse(false));
			entityIdField.setValue(cur.getString("id").orElse(defaultEntityId));
			customNameField.setValue(cur.getString("CustomName").orElse(""));
			healthField.setValue((double) cur.getFloat("Health").orElse(20.0f));
			absorptionField.setValue((double) cur.getFloat("AbsorptionAmount").orElse(0.0f));
			ageField.setValue(cur.getInt("Age").orElse(0));
			fireField.setValue((int) cur.getShort("Fire").orElse((short) 0));
			fuseField.setValue((int) cur.getShort("Fuse").orElse((short) 80));
			explosionPowerField.setValue((int) cur.getByte("ExplosionPower").orElse((byte) 1));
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
			cur.remove("ExplosionPower");
			if (isSpawnEgg)
				cur.putString("id", defaultEntityId);
			writeEntityTag(cur);
			refreshUI.run();
		}));
		if (ContainerIO.isContainer(localNBT)) {
			actionBar.setConfigurable("equip", new ConfigButton(140, TextInst.of("Equipment Slots"), btn ->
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
		config.setConfigurable("custom_name", withDefault("Entity Custom Name", customNameField, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("CustomName");
			writeEntityTag(cur);
			refreshUI.run();
		}));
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
			writeEntityTag(cur);
			refreshUI.run();
		}));
		config.setConfigurable("explosion_power", withDefault("Explosion Power", explosionPowerField, () -> {
			NbtCompound cur = readEntityTag();
			cur.remove("ExplosionPower");
			writeEntityTag(cur);
			refreshUI.run();
		}));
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
