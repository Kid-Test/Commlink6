package de.rpgframework.shadowrun6.comlink;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.List;
import java.util.Optional;
import java.util.prefs.Preferences;

import de.rpgframework.shadowrun.chargen.jfx.theme.ShadowrunTheme;
import de.rpgframework.shadowrun.chargen.jfx.theme.ShadowrunThemes;

/**
 * Built-in UI themes for Commlink 6.
 * <p>
 * Configures {@link ShadowrunThemes} so that Classic (dark/light) is always
 * available offline (with {@link #CLASSIC_DARK} as the default theme), while
 * the Neumorphism (light/dark) family can be unlocked dynamically for Patreon
 * supporters ({@code styles.extra}).
 */
public final class Commlink6Themes {

	private static final Logger logger = System.getLogger(Commlink6Themes.class.getPackageName());
	private static final String PREF_KEY = "theme";

	/** The classic dark Commlink 6 look (Seattle_CRB1 background) */
	public static final ShadowrunTheme CLASSIC_DARK = new ShadowrunTheme(
			"classic-dark",
			Commlink6Themes.class.getResource("theme-classic-dark.css").toExternalForm(),
			true);

	/** Light variant of the classic Commlink 6 look (Seattle_CRB2 background) */
	public static final ShadowrunTheme CLASSIC_LIGHT = new ShadowrunTheme(
			"classic-light",
			Commlink6Themes.class.getResource("theme-classic-light.css").toExternalForm(),
			false);

	/** Additional themes unlocked by the Patreon {@code styles.extra} entitlement */
	public static final List<ShadowrunTheme> PATREON_EXTRA_THEMES = List.of(
			ShadowrunTheme.NEU_LIGHT,
			ShadowrunTheme.NEU_DARK);

	// ---
	private Commlink6Themes() {
	}

	// ---
	/**
	 * Registers Commlink 6's free Classic themes in {@link ShadowrunThemes},
	 * removes all other bundled themes, and sets {@link #CLASSIC_DARK} as the
	 * fallback default theme. Call {@link #setExtraThemesEnabled(boolean)} to
	 * register or hide Patreon extra themes.
	 */
	public static void registerDefaults() {
		for (ShadowrunTheme existing : ShadowrunThemes.available()) {
			ShadowrunThemes.unregister(existing.id());
		}
		ShadowrunThemes.registerFirst(CLASSIC_LIGHT);
		ShadowrunThemes.registerFirst(CLASSIC_DARK);
		ShadowrunThemes.setDefaultTheme(CLASSIC_DARK);
	}

	// ---
	/**
	 * Registers or unregisters Commlink 6's Patreon extra themes (Neumorphism
	 * light &amp; dark).
	 */
	public static void setExtraThemesEnabled(boolean enabled) {
		if (enabled) {
			PATREON_EXTRA_THEMES.forEach(ShadowrunThemes::register);
		} else {
			PATREON_EXTRA_THEMES.forEach(theme -> ShadowrunThemes.unregister(theme.id()));
		}
	}

	// ---
	/**
	 * @return The theme the user chose last time in Commlink 6, if still registered
	 */
	public static Optional<ShadowrunTheme> savedChoice() {
		try {
			return Optional.ofNullable(preferences().get(PREF_KEY, null))
					.flatMap(ShadowrunThemes::byId);
		} catch (RuntimeException e) {
			logger.log(Level.WARNING, "Cannot read the theme choice: " + e);
			return Optional.empty();
		}
	}

	// ---
	/**
	 * @return The user's persisted Commlink 6 theme choice, or {@link ShadowrunThemes#defaultTheme()}
	 */
	public static ShadowrunTheme savedOrDefault() {
		return savedChoice().orElse(ShadowrunThemes.defaultTheme());
	}

	// ---
	public static void saveChoice(ShadowrunTheme theme) {
		try {
			preferences().put(PREF_KEY, theme.id());
		} catch (RuntimeException e) {
			logger.log(Level.WARNING, "Cannot store the theme choice: " + e);
		}
	}

	// ---
	private static Preferences preferences() {
		return Preferences.userNodeForPackage(Commlink6Themes.class);
	}

}
