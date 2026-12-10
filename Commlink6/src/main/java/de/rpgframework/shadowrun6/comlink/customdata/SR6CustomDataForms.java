package de.rpgframework.shadowrun6.comlink.customdata;

import java.util.MissingResourceException;
import java.util.ResourceBundle;

import de.rpgframework.core.RoleplayingSystem;
import de.rpgframework.jfx.customdata.CustomDataForms;

/**
 * Forms and type names for the "own data" page of Commlink 6.
 *
 * @author prelle
 */
public final class SR6CustomDataForms {

	private static boolean registered;

	//-------------------------------------------------------------------
	private SR6CustomDataForms() {
	}

	//-------------------------------------------------------------------
	public static synchronized void register() {
		if (registered)
			return;
		registered = true;
		RoleplayingSystem rules = RoleplayingSystem.SHADOWRUN6;
		CustomDataForms.register(rules, "spell", SR6SpellForm::new);
		CustomDataForms.setReferenceTypeSupport(rules, new SR6ReferenceTypeSupport());
		CustomDataForms.setTypeNameProvider(rules, (type, locale) -> {
			try {
				return ResourceBundle.getBundle(SR6CustomDataForms.class.getPackageName()+".SR6CustomData", locale,
						SR6CustomDataForms.class.getModule()).getString("type."+type.key());
			} catch (MissingResourceException e) {
				return null;
			}
		});
	}

}
