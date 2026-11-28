package de.rpgframework.shadowrun6.chargen.jfx.page;

import java.lang.System.Logger;
import java.util.Locale;

import org.prelle.javafx.OptionalNodePane;

import de.rpgframework.jfx.GenericDescriptionVBox;
import de.rpgframework.jfx.section.AppearanceSection;
import de.rpgframework.shadowrun6.Shadowrun6Tools;
import de.rpgframework.shadowrun6.chargen.charctrl.SR6CharacterController;
import de.rpgframework.shadowrun6.chargen.jfx.section.AttributeSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.BasicDataSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.CritterPowerSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.QualityPathsSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.SR6QualitySection;
import javafx.fxml.FXML;
import javafx.scene.layout.VBox;

/**
 * Controller for BasicPage.fxml.
 */
public class BasicPageController {

	private final static Logger logger = System.getLogger(BasicPageController.class.getPackageName());

	@FXML private BasicDataSection secBasicData;
	@FXML private AppearanceSection secAppearance;
	@FXML private AttributeSection secAttrib;
	@FXML private VBox rightOfAttrib;
	@FXML private SR6QualitySection secQualities;
	@FXML private QualityPathsSection secQualPaths;
	@FXML private CritterPowerSection secCritterPower;

	private SR6CharacterController control;

	//-------------------------------------------------------------------
	public void updateController(SR6CharacterController ctrl, OptionalNodePane layout) {
		this.control = ctrl;
		if (secBasicData != null) secBasicData.updateController(ctrl);
		if (secAppearance != null) secAppearance.updateController(ctrl);
		if (secAttrib != null) secAttrib.updateController(ctrl);
		if (secQualities != null) {
			secQualities.updateController(ctrl);
			secQualities.showHelpForProperty().addListener( (_,_,n) -> {
				if (layout != null && n != null) {
					layout.setOptional( new GenericDescriptionVBox( Shadowrun6Tools.requirementResolver(Locale.getDefault()),
							Shadowrun6Tools.modificationResolver(Locale.getDefault()), n.getModifyable()));
					layout.setTitle(n.getModifyable().getName());
				}
			});
		}
		if (secQualPaths != null) {
			secQualPaths.updateController(ctrl);
			secQualPaths.showHelpForProperty().addListener( (_,_,n) -> {
				if (layout != null && n != null) {
					layout.setOptional( new GenericDescriptionVBox( Shadowrun6Tools.requirementResolver(Locale.getDefault()),
							Shadowrun6Tools.modificationResolver(Locale.getDefault()), n.getModifyable()));
					layout.setTitle(n.getModifyable().getName());
				}
			});
		}
		if (secCritterPower != null) {
			secCritterPower.updateController(ctrl);
			secCritterPower.showHelpForProperty().addListener( (_,_,n) -> {
				if (layout != null && n != null) {
					layout.setOptional( new GenericDescriptionVBox( Shadowrun6Tools.requirementResolver(Locale.getDefault()),
							Shadowrun6Tools.modificationResolver(Locale.getDefault()), n.getModifyable()));
					layout.setTitle(n.getModifyable().getName());
				}
			});
		}


		refresh();
	}

	//-------------------------------------------------------------------
	public void refresh() {
		boolean usesExpert = false;
		if (secBasicData != null) secBasicData.refresh();
		if (secAppearance != null) secAppearance.refresh();
		if (secAttrib != null) {
			secAttrib.refresh();
			usesExpert = secAttrib.getTable().isExpertModeAvailable();
			if (usesExpert) {
				
			} else {
				secAttrib.setPrefWidth(450);
				secAttrib.setMinWidth(400);
			}
		}
		if (secQualities != null) secQualities.refresh();
		if (secQualPaths != null) secQualPaths.refresh();
		if (secCritterPower != null) secCritterPower.refresh();

		if (control != null && control.getModel() != null) {
			boolean hasCritterPowers = !control.getModel().getCritterPowers().isEmpty();
			if (secCritterPower != null) {
				secCritterPower.setVisible(hasCritterPowers);
				secCritterPower.setManaged(hasCritterPowers);
			}
			boolean hasQualityPaths = control.getModel().isInCareerMode();
			if (secQualPaths != null) {
				secQualPaths.setVisible(hasQualityPaths);
				secQualPaths.setManaged(hasQualityPaths);
			}
		}
		
		secQualPaths.setPrefWidth(usesExpert?200:350);
		rightOfAttrib.setPrefWidth(usesExpert?220:350);
		rightOfAttrib.setMinWidth(usesExpert?220:350);
		secCritterPower.setMinWidth(usesExpert?200:350);
	}

}
