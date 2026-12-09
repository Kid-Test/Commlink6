package de.rpgframework.shadowrun6.comlink;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.prefs.Preferences;

import de.rpgframework.shadowrun.chargen.jfx.theme.ShadowrunTheme;
import de.rpgframework.shadowrun.chargen.jfx.theme.ShadowrunThemes;
import de.rpgframework.shadowrun6.chargen.jfx.theme.SR6ThemeProvider;

/**
 * Built-in UI themes for Commlink 6.
 * <p>
 * Configures {@link ShadowrunThemes} so that Classic (dark/light) is always
 * available offline (with {@link #CLASSIC_DARK} as the default theme), while
 * the Neumorphism (light/dark) family and any Shadowrun 6 Patreon plugin themes
 * discovered via {@link SR6ThemeProvider} can be unlocked dynamically for
 * Patreon supporters ({@code styles.extra}).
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

	/** Built-in additional themes unlocked by the Patreon {@code styles.extra} entitlement */
	public static final List<ShadowrunTheme> PATREON_EXTRA_THEMES = List.of(
			ShadowrunTheme.NEU_LIGHT,
			ShadowrunTheme.NEU_DARK);

	private static volatile List<ShadowrunTheme> discoveredPatreonThemes;

	// ---
	private Commlink6Themes() {
	}

	// ---
	/**
	 * @return All Patreon extra themes: built-in Neumorphism plus any themes
	 *         contributed by optional {@link SR6ThemeProvider} plugins
	 */
	public static List<ShadowrunTheme> patreonExtraThemes() {
		List<ShadowrunTheme> cached = discoveredPatreonThemes;
		if (cached != null) {
			return cached;
		}
		List<ShadowrunTheme> all = new ArrayList<>(PATREON_EXTRA_THEMES);
		for (SR6ThemeProvider provider : ServiceLoader.load(SR6ThemeProvider.class)) {
			try {
				List<ShadowrunTheme> supplied = provider.getPatreonThemes();
				if (supplied != null) {
					for (ShadowrunTheme theme : supplied) {
						if (theme != null && all.stream().noneMatch(t -> t.id().equals(theme.id()))) {
							all.add(theme);
							logger.log(Level.INFO, "Discovered SR6 Patreon theme plugin: {0} ({1})",
									theme.id(), provider.getClass().getName());
						}
					}
				}
			} catch (RuntimeException e) {
				logger.log(Level.WARNING, "Failed loading SR6 themes from " + provider.getClass().getName(), e);
			}
		}
		cached = List.copyOf(all);
		discoveredPatreonThemes = cached;
		return cached;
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
	 * light &amp; dark, plus any themes supplied by {@link SR6ThemeProvider}).
	 */
	public static void setExtraThemesEnabled(boolean enabled) {
		List<ShadowrunTheme> extras = patreonExtraThemes();
		if (enabled) {
			extras.forEach(ShadowrunThemes::register);
		} else {
			extras.forEach(theme -> ShadowrunThemes.unregister(theme.id()));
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
