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
import io.papermc.paper.registry.set.RegistryKeySet;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.*;
import org.bukkit.event.Event;
import org.bukkit.inventory.*;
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

	private static final ItemType LEGGINGS = new ItemType(Tag.ITEMS_LEG_ARMOR);
	private static final ItemType BOOTS = new ItemType(Tag.ITEMS_FOOT_ARMOR);
	private static final ItemType CARPET = new ItemType(Tag.WOOL_CARPETS);
	private static final ItemType WOLF_ARMOR = new ItemType(Material.WOLF_ARMOR);
	private static final ItemType HORSE_ARMOR = new ItemType(Material.LEATHER_HORSE_ARMOR, Material.IRON_HORSE_ARMOR, Material.GOLDEN_HORSE_ARMOR, Material.DIAMOND_HORSE_ARMOR);
	private static final ItemType SADDLE = new ItemType(Material.SADDLE);
	private static final ItemType CHEST = new ItemType(Material.CHEST);
	private static final ItemType HAPPY_GHAST_HARNESS;

	private static final ItemType CHESTPLATE;
	static {
		CHESTPLATE = new ItemType(Tag.ITEMS_CHEST_ARMOR);
		CHESTPLATE.add(new ItemData(Material.ELYTRA));
	}

	private static final Class<?> HAPPY_GHAST_CLASS;

	static {
		// added in 1.21.6
		if (Skript.fieldExists(Tag.class, "ITEMS_HARNESSES")) {
			HAPPY_GHAST_HARNESS = new ItemType(Tag.ITEMS_HARNESSES);
			try {
				HAPPY_GHAST_CLASS = Class.forName("org.bukkit.entity.HappyGhast");
			} catch (ClassNotFoundException e) {
				throw new RuntimeException(e);
			}
		} else {
			HAPPY_GHAST_HARNESS = new ItemType();
			HAPPY_GHAST_CLASS = null;
		}
	}

	private static final ItemType[] ALL_EQUIPMENT = new ItemType[] {CHESTPLATE, LEGGINGS, BOOTS, HORSE_ARMOR, SADDLE, CHEST, CARPET, WOLF_ARMOR, HAPPY_GHAST_HARNESS};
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
		if (this.itemTypes != null) {
			itemTypes = this.itemTypes.getArray(event);
		} else {
			itemTypes = ALL_EQUIPMENT;
			unequipHelmet = true;
		}
		for (ItemType itemType : itemTypes) {
			for (ItemStack item : itemType.getAll()) {
				if (item != null && item.getData(DataComponentTypes.EQUIPPABLE) instanceof Equippable equippableComponent) {
					EquipmentSlot slot = equippableComponent.slot();
					RegistryKeySet<EntityType> allowedEntities = equippableComponent.allowedEntities();
					for (LivingEntity entity : entities.getArray(event)) {
						EntityEquipment equipment = entity.getEquipment();
						if (equipment == null)
							continue;
						if (allowedEntities != null && allowedEntities.contains(entity.getType())) {

						} else if () {
							equipment.setItem(slot, equip ? item : null);
						} else {
							// Apply all other items to head, as all items will appear on a player's head
							equipment.setHelmet(equip ? item : null);
						}
					}
				}
					if (unequipHelmet) { // Since players can wear any helmet, itemTypes won't have the item in the array every time
						equipment.setHelmet(null);
					}
				}
				if (entity instanceof Player player)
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
