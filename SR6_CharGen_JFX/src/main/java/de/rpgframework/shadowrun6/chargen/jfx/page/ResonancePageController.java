package de.rpgframework.shadowrun6.chargen.jfx.page;

import java.lang.System.Logger;

import de.rpgframework.shadowrun6.chargen.charctrl.SR6CharacterController;
import de.rpgframework.shadowrun6.chargen.jfx.section.EmulatedProgramsSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.SR6ComplexFormSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.SR6DataStructuresSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.SR6EchoSection;
import javafx.fxml.FXML;

/**
 * Controller for ResonancePage.fxml.
 */
public class ResonancePageController {

	private final static Logger logger = System.getLogger(ResonancePageController.class.getPackageName());

	@FXML private SR6EchoSection secMeta;
	@FXML private SR6DataStructuresSection secDataStruct;
	@FXML private SR6ComplexFormSection secCplx;
	@FXML private EmulatedProgramsSection secPrograms;

	//-------------------------------------------------------------------
	public void updateController(SR6CharacterController ctrl) {
		updateController(ctrl, null);
	}

	//-------------------------------------------------------------------
	public void updateController(SR6CharacterController ctrl, org.prelle.javafx.OptionalNodePane layout) {
		if (secMeta != null) {
			secMeta.updateController(ctrl);
			secMeta.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, (de.rpgframework.genericrpg.data.ComplexDataItemValue<?>) n));
		}
		if (secDataStruct != null) {
			secDataStruct.updateController(ctrl);
			secDataStruct.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, (de.rpgframework.genericrpg.data.ComplexDataItemValue<?>) n));
		}
		if (secCplx != null) {
			secCplx.updateController(ctrl);
			secCplx.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, (de.rpgframework.genericrpg.data.ComplexDataItemValue<?>) n));
		}
		if (secPrograms != null) {
			secPrograms.updateController(ctrl);
			secPrograms.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, ctrl, n));
		}
		refresh();
	}

	//-------------------------------------------------------------------
	private void showDescription(org.prelle.javafx.OptionalNodePane layout, SR6CharacterController ctrl, de.rpgframework.genericrpg.items.CarriedItem<de.rpgframework.shadowrun6.items.ItemTemplate> n) {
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
					de.rpgframework.shadowrun6.Shadowrun6Tools.modificationResolver(java.util.Locale.getDefault()), n.getModifyable()));
			layout.setTitle(n.getModifyable().getName());
		}
	}

	//-------------------------------------------------------------------
	public void refresh() {
		if (secMeta != null) secMeta.refresh();
		if (secDataStruct != null) secDataStruct.refresh();
		if (secCplx != null) secCplx.refresh();
		if (secPrograms != null) secPrograms.refresh();
	}

}
