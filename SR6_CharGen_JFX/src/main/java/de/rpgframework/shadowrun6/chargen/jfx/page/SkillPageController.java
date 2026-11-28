package de.rpgframework.shadowrun6.chargen.jfx.page;

import java.lang.System.Logger;
import java.util.Locale;

import org.prelle.javafx.OptionalNodePane;

import de.rpgframework.ResourceI18N;
import de.rpgframework.jfx.GenericDescriptionVBox;
import de.rpgframework.shadowrun.SkillType;
import de.rpgframework.shadowrun6.SR6SkillValue;
import de.rpgframework.shadowrun6.Shadowrun6Tools;
import de.rpgframework.shadowrun6.chargen.charctrl.SR6CharacterController;
import de.rpgframework.shadowrun6.chargen.jfx.SR6CharacterViewLayout;
import de.rpgframework.shadowrun6.chargen.jfx.section.KnowledgeSkillSection;
import de.rpgframework.shadowrun6.chargen.jfx.section.SkillSection;
import javafx.fxml.FXML;

/**
 * Controller for SkillPage.fxml.
 */
public class SkillPageController {

	private final static Logger logger = System.getLogger(SkillPageController.class.getPackageName());

	@FXML private SkillSection secNormal;
	@FXML private KnowledgeSkillSection secKnowl;
	@FXML private SkillSection secLang;

	//-------------------------------------------------------------------
	@FXML
	public void initialize() {
		if (secLang != null) {
			secLang.setTitle(ResourceI18N.get(SR6CharacterViewLayout.UI, "page.skills.section.language"));
			secLang.setSkillTypes(SkillType.LANGUAGE);
		}
	}

	//-------------------------------------------------------------------
	public void updateController(SR6CharacterController ctrl) {
		updateController(ctrl, null);
	}

	//-------------------------------------------------------------------
	public void updateController(SR6CharacterController ctrl, OptionalNodePane layout) {
		if (secNormal != null) {
			secNormal.updateController(ctrl);
			secNormal.selectedSkillProperty().addListener((_, _, n) -> showDescription(layout, n));
		}
		if (secKnowl != null) {
			secKnowl.updateController(ctrl);
			secKnowl.selectedSkillProperty().addListener((_, _, n) -> showDescription(layout, n));
		}
		if (secLang != null) {
			secLang.updateController(ctrl);
			secLang.selectedSkillProperty().addListener((_, _, n) -> showDescription(layout, n));
		}
		refresh();
	}

	//-------------------------------------------------------------------
	private void showDescription(OptionalNodePane layout, SR6SkillValue n) {
		if (layout == null) return;
		if (n == null || n.getModifyable() == null) {
			layout.setOptional(null);
		} else {
			GenericDescriptionVBox descBox = new GenericDescriptionVBox(
					Shadowrun6Tools.requirementResolver(Locale.getDefault()),
					Shadowrun6Tools.modificationResolver(Locale.getDefault()),
					n.getModifyable());
			layout.setOptional(descBox);
			layout.setTitle(n.getModifyable().getName());
		}
	}

	//-------------------------------------------------------------------
	public void refresh() {
		if (secNormal != null) secNormal.refresh();
		if (secKnowl != null) secKnowl.refresh();
		if (secLang != null) secLang.refresh();
	}

}
