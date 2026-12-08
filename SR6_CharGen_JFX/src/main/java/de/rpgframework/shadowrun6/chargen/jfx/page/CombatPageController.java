package de.rpgframework.shadowrun6.chargen.jfx.page;

import java.lang.System.Logger;
import java.util.function.Predicate;

import de.rpgframework.ResourceI18N;
import de.rpgframework.genericrpg.items.CarriedItem;
import de.rpgframework.genericrpg.items.CarryMode;
import de.rpgframework.shadowrun6.WorldType;
import de.rpgframework.shadowrun6.chargen.charctrl.SR6CharacterController;
import de.rpgframework.shadowrun6.chargen.jfx.SR6CharacterViewLayout;
import de.rpgframework.shadowrun6.chargen.jfx.section.CombatSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.GearSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.MartialArtsSection;
import de.rpgframework.shadowrun6.filter.CarriedItemItemTypeFilter;
import de.rpgframework.shadowrun6.items.ItemTemplate;
import de.rpgframework.shadowrun6.items.ItemType;
import de.rpgframework.shadowrun6.items.ItemTypeFilter;
import javafx.fxml.FXML;

/**
 * Controller for CombatPage.fxml.
 */
public class CombatPageController {

	private final static Logger logger = System.getLogger(CombatPageController.class.getPackageName());

	@FXML private CombatSection secCombat;
	@FXML private GearSection secRanged;
	@FXML private GearSection secMelee;
	@FXML private GearSection secArmor;
	@FXML private GearSection secAmmo;
	@FXML private MartialArtsSection secMartial;
	@FXML private GearSection secDrugs;

	//-------------------------------------------------------------------
	@FXML
	public void initialize() {
		if (secCombat != null) {
			secCombat.setWorldType(WorldType.PHYSICAL);
		}

		if (secRanged != null) {
			Predicate<ItemTemplate> selectFilter = new ItemTypeFilter(CarryMode.CARRIED, ItemType.WEAPON_FIREARMS, ItemType.WEAPON_RANGED, ItemType.WEAPON_SPECIAL);
			Predicate<CarriedItem<ItemTemplate>> showFilter = new CarriedItemItemTypeFilter(CarryMode.CARRIED, ItemType.WEAPON_FIREARMS, ItemType.WEAPON_RANGED, ItemType.WEAPON_SPECIAL);
			secRanged.setTitle(ResourceI18N.get(SR6CharacterViewLayout.UI, "page.combat.section.ranged"));
			secRanged.setFilter(CarryMode.CARRIED, selectFilter, showFilter);
		}

		if (secMelee != null) {
			Predicate<ItemTemplate> selectFilter = new ItemTypeFilter(CarryMode.CARRIED, ItemType.WEAPON_CLOSE_COMBAT);
			Predicate<CarriedItem<ItemTemplate>> showFilter = new CarriedItemItemTypeFilter(CarryMode.CARRIED, ItemType.WEAPON_CLOSE_COMBAT);
			secMelee.setTitle(ResourceI18N.get(SR6CharacterViewLayout.UI, "page.combat.section.melee"));
			secMelee.setFilter(CarryMode.CARRIED, selectFilter, showFilter);
		}

		if (secArmor != null) {
			Predicate<ItemTemplate> selectFilter = new ItemTypeFilter(CarryMode.CARRIED, ItemType.ARMOR);
			Predicate<CarriedItem<ItemTemplate>> showFilter = new CarriedItemItemTypeFilter(CarryMode.CARRIED, ItemType.ARMOR);
			secArmor.setTitle(ResourceI18N.get(SR6CharacterViewLayout.UI, "page.combat.section.armor"));
			secArmor.setFilter(CarryMode.CARRIED, selectFilter, showFilter);
		}

		if (secAmmo != null) {
			Predicate<ItemTemplate> selectFilter = new ItemTypeFilter(CarryMode.CARRIED, ItemType.AMMUNITION);
			Predicate<CarriedItem<ItemTemplate>> showFilter = new CarriedItemItemTypeFilter(CarryMode.CARRIED, ItemType.AMMUNITION);
			secAmmo.setTitle(ResourceI18N.get(SR6CharacterViewLayout.UI, "page.combat.section.ammo"));
			secAmmo.setFilter(CarryMode.CARRIED, selectFilter, showFilter);
		}
		// Drugs
		if (secDrugs!= null) {
			Predicate<ItemTemplate> accSelect = new ItemTypeFilter(CarryMode.CARRIED, ItemType.BIOLOGY, ItemType.CHEMICALS);
			Predicate<CarriedItem<ItemTemplate>> accShow = new CarriedItemItemTypeFilter(CarryMode.CARRIED, ItemType.BIOLOGY, ItemType.CHEMICALS);
			secDrugs.setTitle(ResourceI18N.get(SR6CharacterViewLayout.UI, "page.combat.section.drugs"));
			secDrugs.setFilter(CarryMode.CARRIED, accSelect, accShow);
		}
	}

	//-------------------------------------------------------------------
	public void updateController(SR6CharacterController ctrl) {
		updateController(ctrl, null);
	}

	//-------------------------------------------------------------------
	public void updateController(SR6CharacterController ctrl, org.prelle.javafx.OptionalNodePane layout) {
		if (secCombat != null) secCombat.updateController(ctrl);
		if (secRanged != null) {
			secRanged.updateController(ctrl);
			secRanged.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, ctrl, n));
		}
		if (secMelee != null) {
			secMelee.updateController(ctrl);
			secMelee.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, ctrl, n));
		}
		if (secArmor != null) {
			secArmor.updateController(ctrl);
			secArmor.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, ctrl, n));
		}
		if (secAmmo != null) {
			secAmmo.updateController(ctrl);
			secAmmo.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, ctrl, n));
		}
		if (secMartial != null) {
			secMartial.updateController(ctrl);
			secMartial.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, n));
		}
		if (secDrugs != null) {
			secDrugs.updateController(ctrl);
			secDrugs.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, ctrl, n));
		}
		refresh();
	}

	//-------------------------------------------------------------------
	private void showDescription(org.prelle.javafx.OptionalNodePane layout, SR6CharacterController ctrl, CarriedItem<ItemTemplate> n) {
		if (layout == null) return;
		if (n == null) {
			layout.setOptional(null);
		} else {
			layout.setOptional(new de.rpgframework.shadowrun6.chargen.jfx.pane.CarriedItemDescriptionPane(
					r -> de.rpgframework.shadowrun6.Shadowrun6Tools.getRequirementString(r, java.util.Locale.getDefault()), ctrl, n));
			layout.setTitle(n.getModifyable().getName());
		}
	}

	//-------------------------------------------------------------------
	private void showDescription(org.prelle.javafx.OptionalNodePane layout, de.rpgframework.genericrpg.data.ComplexDataItemValue<?> n) {
		if (layout == null) return;
		if (n == null) {
			layout.setOptional(null);
		} else {
			layout.setOptional(new de.rpgframework.jfx.GenericDescriptionVBox(
					de.rpgframework.shadowrun6.Shadowrun6Tools.requirementResolver(java.util.Locale.getDefault()),
					de.rpgframework.shadowrun6.Shadowrun6Tools.modificationResolver(java.util.Locale.getDefault()),
					n.getResolved()));
			layout.setTitle(n.getModifyable().getName());
		}
	}

	//-------------------------------------------------------------------
	public void refresh() {
		if (secCombat != null) secCombat.refresh();
		if (secRanged != null) secRanged.refresh();
		if (secMelee != null) secMelee.refresh();
		if (secArmor != null) secArmor.refresh();
		if (secAmmo != null) secAmmo.refresh();
		if (secMartial != null) secMartial.refresh();
		if (secDrugs!= null) secDrugs.refresh();
	}

}
