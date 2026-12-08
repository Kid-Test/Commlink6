package de.rpgframework.shadowrun6.comlink;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.Optional;
import java.util.prefs.Preferences;

import de.rpgframework.shadowrun.chargen.jfx.theme.ShadowrunTheme;
import de.rpgframework.shadowrun.chargen.jfx.theme.ShadowrunThemes;

/**
 * Built-in UI themes for Commlink 6.
 * <p>
 * Configures {@link ShadowrunThemes} so that only the Classic (dark/light) and
 * Neumorphism (light/dark) theme families are offered in the theme switcher,
 * with {@link #CLASSIC_DARK} as the default theme.
 */
public final class Commlink6Themes {

	private final static Logger logger = System.getLogger(Commlink6Themes.class.getPackageName());
	private final static String PREF_KEY = "theme";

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

	//-------------------------------------------------------------------
	private Commlink6Themes() {
	}

	//-------------------------------------------------------------------
	/**
	 * Registers Commlink 6's Classic themes in {@link ShadowrunThemes}, removes
	 * all bundled themes other than Neumorphism, and sets {@link #CLASSIC_DARK}
	 * as the fallback default theme.
	 */
	public static void registerDefaults() {
		for (ShadowrunTheme existing : ShadowrunThemes.available()) {
			if (!"neu".equals(existing.family())) {
				ShadowrunThemes.unregister(existing.id());
			}
		}
		ShadowrunThemes.registerFirst(CLASSIC_LIGHT);
		ShadowrunThemes.registerFirst(CLASSIC_DARK);
		ShadowrunThemes.setDefaultTheme(CLASSIC_DARK);
	}

	//-------------------------------------------------------------------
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

	//-------------------------------------------------------------------
	/**
	 * @return The user's persisted Commlink 6 theme choice, or {@link ShadowrunThemes#defaultTheme()}
	 */
	public static ShadowrunTheme savedOrDefault() {
		return savedChoice().orElse(ShadowrunThemes.defaultTheme());
	}

	//-------------------------------------------------------------------
	public static void saveChoice(ShadowrunTheme theme) {
		try {
			preferences().put(PREF_KEY, theme.id());
		} catch (RuntimeException e) {
			logger.log(Level.WARNING, "Cannot store the theme choice: " + e);
		}
	}

	//-------------------------------------------------------------------
	private static Preferences preferences() {
		return Preferences.userNodeForPackage(Commlink6Themes.class);
	}

}
