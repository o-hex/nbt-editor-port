package com.luneruniverse.minecraft.mod.nbteditor.fancytext;

import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;

import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.itemreferences.ItemReference;
import com.luneruniverse.minecraft.mod.nbteditor.util.MainUtil;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.Style;

public record FancyTextStyleOptionNode(StyleOption option, String value, List<FancyTextNode> contents) implements FancyTextNode {
	
	@Override
	public Style modifyStyle(Style style) {
		return switch (option) {
			case OPEN_URL -> style.withClickEvent(new ClickEvent.OpenUrl(java.net.URI.create(value == null ? "" : value)));
			case RUN_COMMAND -> style.withClickEvent(new ClickEvent.RunCommand(value == null ? "" : value));
			case SUGGEST_COMMAND -> style.withClickEvent(new ClickEvent.SuggestCommand(value == null ? "" : value));
			case CHANGE_PAGE -> style.withClickEvent(new ClickEvent.ChangePage(value == null ? 1 : Integer.parseInt(value)));
			case COPY_TO_CLIPBOARD -> style.withClickEvent(new ClickEvent.CopyToClipboard(value == null ? "" : value));
			case SHOW_TEXT -> style.withHoverEvent(
					new HoverEvent.ShowText(value == null ? TextInst.of("") : FancyText.parse(value)));
			case SHOW_ITEM -> {
				ItemStack item;
				try {
					int slot = Integer.parseInt(value);
					if (slot < 0)
						throw new NumberFormatException();
					item = MainUtil.client.player.getInventory().getStack(slot);
				} catch (NumberFormatException e) {
					try {
						item = ItemReference.getHeldItem().getItem();
					} catch (CommandSyntaxException e2) {
						item = ItemStack.EMPTY;
					}
				}
				if (item.isEmpty())
					yield style;
				yield style.withHoverEvent(new HoverEvent.ShowItem(item));
			}
			case SHOW_ENTITY -> {
				Entity entity;
				try {
					if (value == null)
						throw new IllegalArgumentException();
					String uuid = value;
					if (!uuid.contains("-"))
						uuid = uuid.replaceFirst("(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)", "$1-$2-$3-$4-$5");
					UUID uuidObj = UUID.fromString(uuid);
					entity = StreamSupport.stream(MainUtil.client.world.getEntities().spliterator(), false)
							.filter(testEntity -> testEntity.getUuid().equals(uuidObj)).findFirst()
							.orElseThrow(IllegalArgumentException::new);
				} catch (IllegalArgumentException e) {
					if (MainUtil.client.targetedEntity != null)
						entity = MainUtil.client.targetedEntity;
					else
						entity = MainUtil.client.player;
				}
				// 1.21.11: ShowEntity takes EntityContent
				yield style.withHoverEvent(new HoverEvent.ShowEntity(
						new HoverEvent.EntityContent(entity.getType(), entity.getUuid(), entity.getName())));
			}
			case INSERTION -> style.withInsertion(value);
			// 1.21.11: withFont() takes StyleSpriteSource, font disabled
			case FONT -> style;
		};
	}
	
	@Override
	public int getNumberOfTextNodes() {
		return contents.stream().mapToInt(FancyTextNode::getNumberOfTextNodes).sum();
	}
	
}
