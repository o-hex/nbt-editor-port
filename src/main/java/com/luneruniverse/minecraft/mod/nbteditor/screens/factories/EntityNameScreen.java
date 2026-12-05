package com.luneruniverse.minecraft.mod.nbteditor.screens.factories;

import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalEntity;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalItem;
import com.luneruniverse.minecraft.mod.nbteditor.localnbt.LocalNBT;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.MVMisc;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.NBTReference;
import com.luneruniverse.minecraft.mod.nbteditor.screens.LocalEditorScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.widgets.FormattedTextFieldWidget;
import com.luneruniverse.minecraft.mod.nbteditor.tagreferences.TagNames;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

public class EntityNameScreen<L extends LocalNBT> extends LocalEditorScreen<L> {

	private FormattedTextFieldWidget nameField;

	public EntityNameScreen(NBTReference<L> ref) {
		super(TextInst.of("Entity Custom Name"), ref);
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

	private void writeEntityTag(NbtCompound entityTag) {
		if (localNBT instanceof LocalEntity) {
			localNBT.setNBT(entityTag);
			return;
		}
		if (localNBT instanceof LocalItem li) {
			ItemStack item = li.getEditableItem();
			String fallbackId = entityTag.getString("id").orElse(getDefaultEntityId(item));
			item.manager$modifyNbt(nbt -> nbt.put(TagNames.ENTITY_TAG, MainUtil.fillId(entityTag, fallbackId)));
		}
	}

	private String getDefaultEntityId(ItemStack item) {
		if (item.getItem() == Items.ARMOR_STAND)
			return EntityType.getId(EntityType.ARMOR_STAND).toString();
		if (item.getItem() instanceof SpawnEggItem)
			return EntityType.getId(MVMisc.getEntityType(new ItemStack(item.getItem()))).toString();
		return "minecraft:pig";
	}

	private Text readCustomName() {
		NbtCompound tag = readEntityTag();
		NbtElement elem = tag.get("CustomName");
		return elem == null ? TextInst.of("") : TextInst.fromNbtElement(elem);
	}

	@Override
	protected void initEditor() {
		MVMisc.setKeyboardRepeatEvents(true);

		nameField = FormattedTextFieldWidget.create(nameField, 16, 64, width - 32, 24 + textRenderer.fontHeight * 4,
				readCustomName(), false, Style.EMPTY, text -> {
					NbtCompound tag = readEntityTag();
					if (text.getString().isEmpty())
						tag.remove("CustomName");
					else
						tag.put("CustomName", TextInst.toNbtElement(text));
					writeEntityTag(tag);
					checkSave();
				}).setOverscroll(false).setShadow(true);

		addSelectableChild(nameField);

		int btnY = 64 + 24 + textRenderer.fontHeight * 4 + 8;
		addDrawableChild(MVMisc.newButton(16, btnY, 120, 20, TextInst.of("Clear Name"), btn -> {
			NbtCompound tag = readEntityTag();
			tag.remove("CustomName");
			writeEntityTag(tag);
			nameField.setText(TextInst.of(""));
			checkSave();
		}));
	}

	@Override
	protected void renderEditor(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		matrices.push();
		matrices.translate(0.0, 0.0, 1.0);
		nameField.render(matrices, mouseX, mouseY, delta);
		matrices.pop();
	}

	@Override
	protected FactoryLink<L> getFactoryLink() {
		return new FactoryLink<>("nbteditor.entity", EntityScreen::new);
	}

	@Override
	public void removed() {
		MVMisc.setKeyboardRepeatEvents(false);
	}

}
