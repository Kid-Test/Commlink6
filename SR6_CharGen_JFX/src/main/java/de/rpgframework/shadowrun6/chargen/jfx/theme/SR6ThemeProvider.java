package de.rpgframework.shadowrun6.chargen.jfx.theme;

import java.util.List;

import de.rpgframework.shadowrun.chargen.jfx.theme.ShadowrunTheme;

/**
 * Service provider interface for Shadowrun 6-specific UI themes supplied by
 * optional or closed plugin modules (for example Patreon-exclusive themes).
 */
public interface SR6ThemeProvider {

	/**
	 * @return Themes that should be unlocked when the Patreon
	 *         {@code styles.extra} entitlement is active
	 */
	List<ShadowrunTheme> getPatreonThemes();

}
