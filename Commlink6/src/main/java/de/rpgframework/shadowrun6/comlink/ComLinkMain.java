package de.rpgframework.shadowrun6.comlink;

import de.rpgframework.genericrpg.data.LoadCustomDataStep;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.System.Logger.Level;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.stream.Collectors;

import org.prelle.javafx.BitmapIcon;
import org.prelle.javafx.FlexibleApplication;
import org.prelle.javafx.FontIcon;
import org.prelle.javafx.NavigationPane;
import org.prelle.javafx.Page;
import org.prelle.javafx.ResponsiveControlManager;
import org.prelle.javafx.SymbolIcon;
import org.prelle.shadowrun6.export.beginner.plugin.SR6BeginnerPDFPlugin;
import org.prelle.shadowrun6.export.compact.plugin.SR6CompactPDFPlugin;
import org.prelle.shadowrun6.export.dndlike.plugin.DnDLikePDFPlugin;
import org.prelle.shadowrun6.export.standard.StandardPDFPlugin;

import de.rpgframework.ResourceI18N;
import de.rpgframework.character.CharacterIOException;
import de.rpgframework.character.CharacterProviderLoader;
import de.rpgframework.core.RoleplayingSystem;
import de.rpgframework.core.StartupStep;
import de.rpgframework.eden.api.EdenFeatures;
import de.rpgframework.eden.client.EntitlementManager;
import de.rpgframework.eden.client.jfx.AccountPage;
import de.rpgframework.eden.client.jfx.EdenClientApplication;
import de.rpgframework.eden.client.jfx.EdenSettings;
import de.rpgframework.eden.client.jfx.PDFPage;
import de.rpgframework.genericrpg.export.ExportPluginRegistry;
import de.rpgframework.jfx.HostServicesProvider;
import de.rpgframework.jfx.customdata.CustomDataPage;
import de.rpgframework.jfx.attach.PDFViewerConfig;
import de.rpgframework.shadowrun.chargen.jfx.theme.ShadowrunTheme;
import de.rpgframework.shadowrun.chargen.jfx.theme.ShadowrunThemes;
import de.rpgframework.shadowrun.chargen.jfx.theme.ThemeSwitcher;
import de.rpgframework.shadowrun6.Shadowrun6Character;
import de.rpgframework.shadowrun6.Shadowrun6Core;
import de.rpgframework.shadowrun6.Shadowrun6Tools;
import de.rpgframework.shadowrun6.chargen.jfx.SR6CharactersOverviewPage;
import de.rpgframework.shadowrun6.comlink.customdata.SR6CustomDataForms;
import de.rpgframework.shadowrun6.comlink.pages.AboutPage;
import de.rpgframework.shadowrun6.comlink.pages.LibraryPage;
import de.rpgframework.shadowrun6.export.fvtt.SR6FoundryExportPlugin;
import de.rpgframework.shadowrun6.export.json.SR6JSONExportPlugin;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HeaderBar;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;


public class ComLinkMain extends EdenClientApplication {

	public final static ResourceBundle RES = ResourceBundle.getBundle(ComLinkMain.class.getName(), ComLinkMain.class.getModule());

	static PrintWriter out;
	private Scene mainScene;
	private ThemeSwitcher themeSwitcher;
	private MenuItem navigCustomData;

	//-------------------------------------------------------------------
    public static void main(String[] args) {
    	//LicenseManager.storeGlobalLicenses(List.of("SHADOWRUN6/CORE","SHADOWRUN6/COMPANION","SHADOWRUN6/FIRING_SQUAD","SHADOWRUN6/STREET_WYRD","SHADOWRUN6/DOUBLE_CLUTCH","SHADOWRUN6/HACK_SLASH"));
    	System.out.println("ComLinkMain.main");

    	Package pack = ComLinkMain.class.getPackage();
    	String full = pack.getImplementationTitle()+" / "+pack.getImplementationVersion();
    	System.err.println("Version: "+full);
//     	System.getProperties().forEach( (k,v) -> System.out.println(k+"\t= "+v));
//    	System.setProperty("commlink.version", full);
    	checkInit();
    	//    	System.out.println("Default locale = "+Locale.getDefault());
////    	System.setProperty("prism.forceGPU", "true");
//    	System.setProperty("prism.verbose", "false");
//    	List<String> keys = new ArrayList<String>();
//    	System.getProperties().keySet().forEach(k -> keys.add( (String)k));
//    	Collections.sort(keys);
//		for (String key : keys) {
//			if (key.startsWith("com.sun") || key.startsWith("java."))
//				continue;
//			System.getLogger(EdenClientApplication.class.getPackageName()).log(Level.INFO,"PROP "+key+" \t= "+System.getProperties().getProperty(key));
//		}
//		for (String key : args) {
//			System.getLogger(EdenClientApplication.class.getPackageName()).log(Level.INFO,"argument "+key);
//		}

    	//System.setProperty("javafx.preloader", CommlinkPreloader.class.getName());
       launch(args);

    }

    //-------------------------------------------------------------------
	public ComLinkMain() {
		super(RoleplayingSystem.SHADOWRUN6, "CommLink6");
    	checkInit();

		ExportPluginRegistry.register(new StandardPDFPlugin());
		ExportPluginRegistry.register(new SR6BeginnerPDFPlugin());
		ExportPluginRegistry.register(new DnDLikePDFPlugin());
		ExportPluginRegistry.register(new SR6CompactPDFPlugin());
		ExportPluginRegistry.register(new SR6FoundryExportPlugin());
		ExportPluginRegistry.register(new SR6JSONExportPlugin());
	}

    //-------------------------------------------------------------------
	private static void checkInit() {
		System.out.println("ComLinkMain: ENTER checkInit");
		logger.log(Level.INFO, "ENTER checkInit");
		try {
			if (out != null) {
				System.out.println("Already initialized");
				return;
			}
			if (EdenSettings.logDir == null) {
				EdenSettings.setupDirectories("CommLink6");
			}
			Path logDir = EdenSettings.logDir; //home.resolve("commlink-logs");
			System.setProperty("logdir", logDir.toAbsolutePath().toString());
			System.out.println("ComLinkMain: Log directory = " + logDir.toAbsolutePath().toString());
			if (!Files.exists(logDir)) {
				System.out.println("ComLinkMain: Log dir does not exist");
				Files.createDirectories(logDir);
			}
			// Delete all files
			Files.newDirectoryStream(logDir).forEach(file -> {
				if (Files.isWritable(file)) {
					try {
						Files.delete(file);
					} catch (IOException e) {
						e.printStackTrace();
					}
				}
			});

			Path logFile = logDir.resolve("logfile.txt");
			out = new PrintWriter(new FileWriter(logFile.toFile()));
		} catch (IOException e) {
			e.printStackTrace();
		} finally {
			System.out.println("ComLinkMain: LEAVE checkInit");
			logger.log(Level.INFO, "LEAVE checkInit");
		}
	}

	// ---
	@Override
	public Set<String> getSupportedEdenFeatures() {
		return Set.of(EdenFeatures.STYLES_EXTRA);
	}

	//-------------------------------------------------------------------
	@Override
	protected List<StartupStep> getPreGUISteps() {
		List<StartupStep> merged = new ArrayList<>(super.getPreGUISteps());
		merged.add(new LoadSR6DataStep());
		return merged;
	}

	//-------------------------------------------------------------------
	@Override
	public List<StartupStep> getPostGUISteps() {
		List<StartupStep> merged = new ArrayList<>(super.getPostGUISteps());
		merged.add(new LoadCustomDataStep());
		merged.add(new LoadSR6CharactersStep(this));
		return merged;
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.eden.client.jfx.EdenClientApplication#init()
	 */
	@Override
	public void init() {
		super.init();
	    //   loadData();
		for (String key : super.getParameters().getRaw()) {
			System.getLogger(EdenClientApplication.class.getPackageName()).log(Level.INFO,"parameter "+key);
		}
	}

    //-------------------------------------------------------------------
    /**
     * @throws IOException
     * @see javafx.application.Application#start(javafx.stage.Stage)
     */
	@Override
    public void start(Stage stage) throws Exception {
		HostServicesProvider.INSTANCE.init(getHostServices());
		// Set icons
		List<String> sizes = List.of("032", "064", "128", "192", "512");
		List<Image> images = sizes.stream()
						.map(s -> ("icons/CL6_" + s + ".png"))
						.map(s -> getClass().getResource(s).toExternalForm())
						.map(Image::new)
						.collect(Collectors.toList());
		stage.getIcons().addAll(images);

		int prefWidth = Math.min( (int)Screen.getPrimary().getVisualBounds().getWidth(), 1800);
    	int prefHeight = Math.min( (int)Screen.getPrimary().getVisualBounds().getHeight(),1400);
    	System.out.println("Start with "+prefWidth+"x"+prefHeight);
		stage.setWidth(prefWidth);
		stage.setHeight(prefHeight);
    	int minWidth = Math.min( (int)Screen.getPrimary().getVisualBounds().getWidth(), 360);
    	int minHeight = Math.min( (int)Screen.getPrimary().getVisualBounds().getHeight(), 650);
		stage.setMinWidth(minWidth);
		stage.setMinHeight(minHeight);
		// Own title bar with the theme switcher, see installHeaderBar()
		stage.initStyle(StageStyle.EXTENDED);
		try {
			super.start(stage);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		ResponsiveControlManager.setBreakpoints(1400, 1800);
		mainScene = stage.getScene();
		mainScene.getStylesheets().add(de.rpgframework.jfx.Constants.class.getResource("css/rpgframework.css").toExternalForm());
		mainScene.getStylesheets().add(getClass().getResource("styles.css").toExternalForm());
		Commlink6Themes.registerDefaults();
		applyThemeEntitlements(hasFeature(EdenFeatures.STYLES_EXTRA));
		// Last, so that the theme stylesheet comes after everything added above
		ShadowrunThemes.apply(mainScene, Commlink6Themes.savedOrDefault());
		installHeaderBar(mainScene);

		PDFViewerConfig.setPDFPathResolver( (id,lang) -> getPDFPathFor(RoleplayingSystem.SHADOWRUN6,id,lang));
		PDFViewerConfig.setEnabled( super.isPDFEnabled());

		getAppLayout().visibleProperty().addListener( (ov,o,n) -> {
			logger.log(Level.INFO, "Visibility changed to "+n+"-------------------");
			ResponsiveControlManager.initialize(getAppLayout());
		});
		logger.log(Level.INFO, "LEAVE start (thread {0})", Thread.currentThread());
		
	}

	// ---
	@Override
	protected void onEntitlementsChanged(EntitlementManager entitlements) {
		boolean extraThemes = entitlements != null && entitlements.hasFeature(EdenFeatures.STYLES_EXTRA);
		logger.log(Level.INFO, "Eden entitlements updated: styles.extra={0}", extraThemes);
		applyThemeEntitlements(extraThemes);
	}

	// ---
	private void applyThemeEntitlements(boolean extraThemesUnlocked) {
		Commlink6Themes.setExtraThemesEnabled(extraThemesUnlocked);
		if (mainScene != null) {
			if (extraThemesUnlocked) {
				Commlink6Themes.savedChoice().ifPresent(saved -> {
					ShadowrunTheme active = ShadowrunThemes.current(mainScene).orElse(null);
					if (!saved.equals(active)) {
						ShadowrunThemes.apply(mainScene, saved);
					}
				});
			} else {
				ShadowrunThemes.current(mainScene)
						.filter(active -> ShadowrunThemes.byId(active.id()).isEmpty())
						.ifPresent(unentitled -> {
							logger.log(Level.INFO,
									"Theme {0} requires Patreon supporter entitlement - falling back to {1}",
									unentitled.id(), ShadowrunThemes.defaultTheme().id());
							ShadowrunThemes.apply(mainScene, ShadowrunThemes.defaultTheme());
						});
			}
		}
		if (themeSwitcher != null) {
			themeSwitcher.refresh();
		}
	}

	// ---
	/**
	 * Puts a header bar above the existing scene content. With
	 * StageStyle.EXTENDED it replaces the title bar of the window and hosts
	 * the window buttons; the theme switcher sits next to them.
	 */
	private void installHeaderBar(Scene scene) {
		Label title = new Label("CommLink 6");
		title.getStyleClass().add("app-header-title");
		HeaderBar.setAlignment(title, Pos.CENTER_LEFT);
		HeaderBar.setMargin(title, new Insets(0, 0, 0, 12));

		themeSwitcher = new ThemeSwitcher();
		themeSwitcher.setOnThemeChanged(Commlink6Themes::saveChoice);
		HeaderBar.setAlignment(themeSwitcher, Pos.CENTER_RIGHT);
		HeaderBar.setMargin(themeSwitcher, new Insets(0, 8, 0, 8));

		HeaderBar headerBar = new HeaderBar();
		headerBar.getStyleClass().add("app-header-bar");
		headerBar.setLeft(title);
		headerBar.setRight(themeSwitcher);

		Parent content = scene.getRoot();
		BorderPane root = new BorderPane();
		scene.setRoot(root);
		root.setTop(headerBar);
		root.setCenter(content);
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.eden.client.jfx.EdenClientApplication#loadData()
	 */
    @Override
	protected void loadData() {
    	logger.log(Level.INFO, "Loading data-------------------------------------");
	}

    //-------------------------------------------------------------------
    /**
     * @see de.rpgframework.eden.client.jfx.EdenClientApplication#getErrorDialogResourceBundle()
     */
    @Override
	protected ResourceBundle getErrorDialogResourceBundle() {
		return RES;
	}

    //-------------------------------------------------------------------
    /**
     * @see de.rpgframework.eden.client.jfx.EdenClientApplication#getErrorDialogImage()
     */
    @Override
	protected Image getErrorDialogImage() {
		return new Image(ComLinkMain.class.getResourceAsStream("ErrorDialog.png"));
	}

    //-------------------------------------------------------------------
    /**
     * @see de.rpgframework.eden.client.jfx.EdenClientApplication#getWarningDialogImage()
     */
    @Override
	protected Image getWarningDialogImage() {
		return new Image(ComLinkMain.class.getResourceAsStream("WarningDialog.png"));
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.eden.client.jfx.EdenClientApplication#getInfoDialogImage()
	 */
    @Override
	protected Image getInfoDialogImage() {
		return new Image(ComLinkMain.class.getResourceAsStream("InfoDialog.png"));
	}

    //-------------------------------------------------------------------
    /**
     * @see de.rpgframework.eden.client.jfx.EdenClientApplication#getUpdateDialogImage()
     */
    @Override
	protected Image getUpdateDialogImage() {
		return new Image(ComLinkMain.class.getResourceAsStream("UpdateDialog.png"));
	}

    //-------------------------------------------------------------------
    /**
     * @see de.rpgframework.eden.client.jfx.EdenClientApplication#getSecurityDialogImage()
     */
    @Override
	public Image getSecurityDialogImage() {
		return new Image(ComLinkMain.class.getResourceAsStream("LoginImage.png"));
	}

	//-------------------------------------------------------------------
	/**
	 * @see org.prelle.javafx.FlexibleApplication#populateNavigationPane(org.prelle.javafx.NavigationPane)
	 */
	@Override
	public void populateNavigationPane(NavigationPane drawer) {
		// Header
		Label header = new Label("CommLink6");
		BitmapIcon icoCommLink = new BitmapIcon(ComLinkMain.class.getResource("AppLogo.png").toString());
		icoCommLink.setStyle("-fx-pref-width: 3em");
		header.setGraphic(icoCommLink);
		drawer.setHeader(header);

		// Items
		SymbolIcon icoLookup = new SymbolIcon("library");
		//FontIcon icoAbout   = new FontIcon("\uD83D\uDEC8");
		SymbolIcon icoAbout = new SymbolIcon("setting");
		FontIcon icoAccount = new FontIcon("\uE2AF");
		navigChars  = new MenuItem(ResourceI18N.get(RES, "navig.chars"), new SymbolIcon("people"));
		navigLookup = new MenuItem(ResourceI18N.get(RES, "navig.lookup"), icoLookup);
		navigAccount= new MenuItem(ResourceI18N.get(RES, "navig.account"), icoAccount);
		navigAbout  = new MenuItem(ResourceI18N.get(RES, "navig.about"), icoAbout);
		navigCustomData = new MenuItem(ResourceI18N.get(RES, "navig.customdata"), new SymbolIcon("edit"));
		navigCustomData.setId("navig-customdata");
		SR6CustomDataForms.register();
		navigChars  .setId("navig-chars");
		navigLookup .setId("navig-lookup");
		navigAbout  .setId("navig-about");
		navigAccount.setId("navig-account");

		drawer.getItems().addAll(navigChars, navigLookup, navigCustomData, navigAccount, navigAbout);
//		if (!Platform.isDesktop() || !PDFViewerServiceFactory.create().isPresent()) {
//			drawer.getItems().remove(navigPDF);
//		}

		// Footer
		Image img = new Image(ComLinkMain.class.getResourceAsStream("SR6Logo2.png"));
		if (img!=null) {
			ImageView ivShadowrun = new ImageView(img);
			ivShadowrun.setId("footer-logo");
			ivShadowrun.setPreserveRatio(true);
			ivShadowrun.fitWidthProperty().bind(drawer.prefWidthProperty());
			bxFooter.getChildren().add(ivShadowrun);
		}
		drawer.setFooter(bxFooter);
	}

	//-------------------------------------------------------------------
	/**
	 * @see org.prelle.javafx.FlexibleApplication#createPage(org.prelle.javafx.NavigationItem)
	 */
	@Override
	public Page createPage(MenuItem menuItem) {
		logger.log(Level.INFO, "createPage(" + menuItem + ")");
		try {
			if (menuItem == navigAbout) {
				return new AboutPage(super.getDirectories(), this, RoleplayingSystem.SHADOWRUN6);
			} else if (menuItem == navigLookup) {
				return new LibraryPage();
			} else if (menuItem == navigChars) {
				SR6CharactersOverviewPage pg = new SR6CharactersOverviewPage();
				CharacterProviderLoader.getCharacterProvider().setListener(pg);
				return pg;
			} else if (menuItem == navigCustomData) {
				return new CustomDataPage(RoleplayingSystem.SHADOWRUN6);
			} else if (menuItem == navigAccount) {
				return new AccountPage(this, RoleplayingSystem.SHADOWRUN6);

			} else if (menuItem == navigPDF) {
				return new PDFPage(this, RoleplayingSystem.SHADOWRUN6);
			} else {
				logger.log(Level.WARNING, "No page for " + menuItem.getText());
			}
		} catch (Exception e) {
			logger.log(Level.ERROR, "Failed creating page: "+menuItem,e);
		}
		logger.log(Level.WARNING, "No page for " + menuItem.getText());
		return null;
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.eden.client.jfx.EdenClientApplication#importXML(byte[])
	 */
	@SuppressWarnings("unchecked")
	@Override
	protected Shadowrun6Character importXML(byte[] xml) {
		try {
			Shadowrun6Character model = Shadowrun6Core.decode(xml);
			Shadowrun6Tools.resolveChar(model);
			Shadowrun6Tools.runProcessors(model, Locale.getDefault());
			return model;
		} catch (CharacterIOException e) {
			logger.log(Level.ERROR, "Failed decoding imported XML",e);
			return null;
		}
	}

}