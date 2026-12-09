package ch.njol.skript.effects;

import ch.njol.skript.Skript;
import ch.njol.skript.aliases.ItemData;
import ch.njol.skript.aliases.ItemType;
import ch.njol.skript.bukkitutil.PlayerUtils;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Example;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Effect;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.util.Kleenean;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import org.bukkit.Material;
import org.bukkit.entity.ChestedHorse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;

@Name("Equip")
@Description({
	"Equips or unequips an entity with the given itemtypes (usually armor).",
	"This effect will replace any armor that the entity is already wearing."
})
@Example("equip player with diamond helmet")
@Example("equip player with diamond leggings, diamond chestplate, and diamond boots")
@Example("unequip diamond chestplate from player")
@Example("unequip player's armor")
@Since({"1.0", "2.7 (multiple entities, unequip)"})
public class EffEquip extends Effect {
	private static final EquipmentSlot WEARABLE_SLOTS[] = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.BODY, EquipmentSlot.SADDLE};
	private static final ItemType CHEST = new ItemType(Material.CHEST);

	static {
		Skript.registerEffect(EffEquip.class,
				"equip [%livingentities%] with %itemtypes%",
				"make %livingentities% wear %itemtypes%",
				"unequip %itemtypes% [from %livingentities%]",
				"unequip %livingentities%'[s] (armo[u]r|equipment)");
	}

	private Expression<LivingEntity> entities;
	private @UnknownNullability Expression<ItemType> itemTypes;

	private boolean equip = true;

	@Override
	@SuppressWarnings("unchecked")
	public boolean init(Expression<?>[] exprs, int matchedPattern, Kleenean isDelayed, ParseResult parser) {
		if (matchedPattern == 0 || matchedPattern == 1) {
			entities = (Expression<LivingEntity>) exprs[0];
			itemTypes = (Expression<ItemType>) exprs[1];
		} else if (matchedPattern == 2) {
			itemTypes = (Expression<ItemType>) exprs[0];
			entities = (Expression<LivingEntity>) exprs[1];
			equip = false;
		} else if (matchedPattern == 3) {
			entities = (Expression<LivingEntity>) exprs[0];
			equip = false;
		}
		return true;
	}

	@Override
	protected void execute(Event event) {
		ItemType[] itemTypes;
		boolean unequipHelmet = false;
		if (this.itemTypes == null) {
			for (LivingEntity entity : entities.getArray(event)) {
				EntityEquipment equipment = entity.getEquipment();
				for (EquipmentSlot slot : WEARABLE_SLOTS) {
					if (entity.canUseEquipmentSlot(slot)) {
						equipment.setItem(slot, null);
					}
				}
			}
			return;
		}

		itemTypes = this.itemTypes.getArray(event);
		for (LivingEntity entity : entities.getArray(event)) {
			if (entity instanceof ChestedHorse chestedHorse) { // a Donkey, Mule, Llama or TraderLlama. NOT a Horse
				for (ItemType itemType : itemTypes) {
					for (ItemData item : itemType) {
						if (CHEST.isOfType(item)) {
							chestedHorse.setCarryingChest(equip);
						}
					}
				}
				continue;
			}

			EntityEquipment equipment = entity.getEquipment();
			if (equipment == null)
				continue;
			for (ItemType itemType : itemTypes) {
				for (ItemData item : itemType) {
					ItemStack stack = item.getStack();
					if (stack != null && stack.getData(DataComponentTypes.EQUIPPABLE) instanceof Equippable equippableComponent) {
						EquipmentSlot slot = equippableComponent.slot();
						equipment.setItem(slot, (equip && entity.canUseEquipmentSlot(slot)) ? stack : null);
					} else {
						// Apply all other items to head, as all items will appear on a player's head
						equipment.setHelmet(equip ? stack : null);
					}
				}
				if (unequipHelmet) { // Since players can wear any helmet, itemTypes won't have the item in the array every time
					equipment.setHelmet(null);
				}
			}
			if (entity instanceof Player player) {
				PlayerUtils.updateInventory(player);
			}
		}
	}

	@Override
	public String toString(@Nullable Event event, boolean debug) {
		if (equip) {
			assert itemTypes != null;
			return "equip " + entities.toString(event, debug) + " with " + itemTypes.toString(event, debug);
		} else if (itemTypes != null) {
			return "unequip " + itemTypes.toString(event, debug) + " from " + entities.toString(event, debug);
		} else {
			return "unequip " + entities.toString(event, debug) + "'s equipment";
		}
	}

}
