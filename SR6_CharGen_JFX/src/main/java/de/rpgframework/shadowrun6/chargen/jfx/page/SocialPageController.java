package de.rpgframework.shadowrun6.chargen.jfx.page;

import java.lang.System.Logger;

import de.rpgframework.shadowrun6.chargen.charctrl.SR6CharacterController;
import de.rpgframework.shadowrun6.chargen.jfx.section.SR6ContactSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.SR6LifestyleSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.SR6SINSection;
import javafx.fxml.FXML;

/**
 * Controller for SocialPage.fxml (formerly LifePage): contacts, SINs, and lifestyles.
 */
public class SocialPageController {

	private final static Logger logger = System.getLogger(SocialPageController.class.getPackageName());

	@FXML private SR6ContactSection secContacts;
	@FXML private SR6SINSection secSINs;
	@FXML private SR6LifestyleSection secLifestyles;

	//-------------------------------------------------------------------
	public void updateController(SR6CharacterController ctrl) {
		updateController(ctrl, null);
	}

	//-------------------------------------------------------------------
	public void updateController(SR6CharacterController ctrl, org.prelle.javafx.OptionalNodePane layout) {
		if (secContacts != null) {
			secContacts.updateController(ctrl);
			secContacts.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, n));
		}
		if (secSINs != null) {
			secSINs.updateController(ctrl);
			secSINs.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, n));
		}
		if (secLifestyles != null) {
			secLifestyles.updateController(ctrl);
			secLifestyles.showHelpForProperty().addListener((_, _, n) -> showDescription(layout, (de.rpgframework.genericrpg.data.ComplexDataItemValue<?>) n));
		}
		refresh();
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
	private void showDescription(org.prelle.javafx.OptionalNodePane layout, de.rpgframework.shadowrun.Contact n) {
		if (layout == null) return;
		if (n == null || n.getType() == null) {
			layout.setOptional(null);
		} else {
			de.rpgframework.shadowrun.ContactType t = n.getType();
			de.rpgframework.jfx.GenericDescriptionVBox desc = new de.rpgframework.jfx.GenericDescriptionVBox(
					de.rpgframework.shadowrun6.Shadowrun6Tools.requirementResolver(java.util.Locale.getDefault()),
					de.rpgframework.shadowrun6.Shadowrun6Tools.modificationResolver(java.util.Locale.getDefault()));
			desc.setData(t.getName(java.util.Locale.getDefault()), null, t.getDescription(java.util.Locale.getDefault()));
			layout.setOptional(desc);
			layout.setTitle(t.getName(java.util.Locale.getDefault()));
		}
	}

	//-------------------------------------------------------------------
	private void showDescription(org.prelle.javafx.OptionalNodePane layout, de.rpgframework.shadowrun.SIN n) {
		if (layout == null) return;
		if (n == null) {
			layout.setOptional(null);
		} else {
			de.rpgframework.shadowrun.SIN.FakeRating rating = n.getQuality();
			de.rpgframework.jfx.GenericDescriptionVBox desc = new de.rpgframework.jfx.GenericDescriptionVBox(
					de.rpgframework.shadowrun6.Shadowrun6Tools.requirementResolver(java.util.Locale.getDefault()),
					de.rpgframework.shadowrun6.Shadowrun6Tools.modificationResolver(java.util.Locale.getDefault()));
			desc.setData(rating.name(), null, n.getDescription());
			layout.setOptional(desc);
			layout.setTitle(rating.name());
		}
	}

	//-------------------------------------------------------------------
	public void refresh() {
		if (secContacts != null) secContacts.refresh();
		if (secSINs != null) secSINs.refresh();
		if (secLifestyles != null) secLifestyles.refresh();
	}

}
