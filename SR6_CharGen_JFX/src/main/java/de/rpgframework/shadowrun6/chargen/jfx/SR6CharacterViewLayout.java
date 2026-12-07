package de.rpgframework.shadowrun6.chargen.jfx;

import java.io.IOException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.Locale;
import java.util.ResourceBundle;

import org.prelle.javafx.ExtendedComponentBuilderFactory;
import org.prelle.javafx.FlexibleApplication;
import org.prelle.javafx.JavaFXConstants;
import org.prelle.javafx.OptionalNodePane;
import org.prelle.javafx.Page;
import org.prelle.javafx.PagePile.TabPolicy;
import org.prelle.javafx.ResponsiveControlManager;
import org.prelle.javafx.SymbolIcon;
import org.prelle.javafx.WindowMode;

import de.rpgframework.ResourceI18N;
import de.rpgframework.character.CharacterHandle;
import de.rpgframework.character.CharacterIOException;
import de.rpgframework.core.RoleplayingSystem;
import de.rpgframework.genericrpg.ToDoElement;
import de.rpgframework.genericrpg.ToDoElement.Severity;
import de.rpgframework.genericrpg.chargen.BasicControllerEvents;
import de.rpgframework.genericrpg.chargen.CharacterGenerator;
import de.rpgframework.genericrpg.chargen.ControllerEvent;
import de.rpgframework.genericrpg.chargen.ControllerListener;
import de.rpgframework.jfx.pages.CharacterViewLayout;
import de.rpgframework.shadowrun.ShadowrunAttribute;
import de.rpgframework.shadowrun6.Shadowrun6Character;
import de.rpgframework.shadowrun6.Shadowrun6Core;
import de.rpgframework.shadowrun6.Shadowrun6Tools;
import de.rpgframework.shadowrun6.chargen.charctrl.SR6CharacterController;
import de.rpgframework.shadowrun6.chargen.charctrl.SR6CharacterGenerator;
import de.rpgframework.shadowrun6.chargen.gen.GeneratorWrapper;
import de.rpgframework.shadowrun6.chargen.jfx.wizard.GenerationWizard;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * @author prelle
 *
 */
public class SR6CharacterViewLayout extends CharacterViewLayout<ShadowrunAttribute, Shadowrun6Character, SR6CharacterController> implements ControllerListener {

	public final static ResourceBundle UI = ResourceBundle.getBundle(SR6CharacterViewLayout.class.getName());
	private final static String FXML_FILE = "CharacterView.fxml";

	private final static Logger logger = System.getLogger(SR6CharacterViewLayout.class.getPackageName());

	private CharacterOverviewController uiController;

	private Label lbMode;
	private Label lbKarma, lbNuyen;
	/* For conversions */
	private Button btnInc, btnDec;
	private Label lbConvert;
	private VBox bxConvert;
	private Button btnWizard;

	private VBox bxHoverToDo;
	private Node graphic;
	private Page onePage;
	private OptionalNodePane optional;

	private boolean refreshScheduled = false;
	private boolean refreshing = false;

	//-------------------------------------------------------------------
	/**
	 * @param ctrl Either a GeneratorWrapper or a CharacterLeveller
	 */
	public SR6CharacterViewLayout() {
		super(RoleplayingSystem.SHADOWRUN6);
		initComponents();
		initPages();

		onePage = new Page("", graphic);
		pages.setTabPolicy(TabPolicy.AS_NEEDED);
		pages.getPages().add(onePage);
//		setContent(onePage);

		setOnBackAction(_ -> closeRequested());
	}

	//-------------------------------------------------------------------
	private void initComponents() {
		lbMode = new Label("Unknown Mode");
		lbMode.getStyleClass().add(JavaFXConstants.STYLE_HEADING3);
		lbMode.setStyle("-fx-text-fill: accent; -fx-font-style: italic");
		lbMode.setMaxWidth(Double.MAX_VALUE);
		lbMode.setAlignment(Pos.CENTER_RIGHT);
		HBox.setMargin(lbMode, new Insets(0, 100, 0, 0));

		pages.setAdditionalHeader(lbMode);
		lbMode.setManaged(ResponsiveControlManager.getCurrentMode()!=WindowMode.MINIMAL);
		lbMode.setVisible(ResponsiveControlManager.getCurrentMode()!=WindowMode.MINIMAL);

		lbKarma = new Label("?");
		lbKarma.setStyle("-fx-text-fill: accent; -fx-font-weight: bold");
		lbNuyen = new Label("?");
		lbNuyen.setStyle("-fx-text-fill: accent; -fx-font-weight: bold");
		Label hdKarma = new Label("Karma");
		hdKarma.setLabelFor(lbKarma);
		Label hdNuyen = new Label("Nuyen");
		lbConvert = new Label("?");
		lbConvert.setStyle("-fx-text-fill: accent; -fx-font-weight: bold");
		btnInc = new Button(null, new SymbolIcon("chevronup"));
		btnInc.setStyle("-fx-font-size: 90%");
		btnInc.setTooltip(new Tooltip(ResourceI18N.get(UI, "action.conversionIncrease")));
		btnInc.setOnAction(_ -> control.getEquipmentController().increaseConversion());
		btnDec = new Button(null, new SymbolIcon("chevrondown"));
		btnDec.setStyle("-fx-font-size: 90%");
		btnDec.setTooltip(new Tooltip(ResourceI18N.get(UI, "action.conversionDecrease")));
		btnDec.setOnAction(_ -> control.getEquipmentController().decreaseConversion());
		bxConvert = new VBox(0, btnInc, lbConvert, btnDec);
		bxConvert.setAlignment(Pos.CENTER);
		VBox bxCenter = new VBox(5, lbNuyen, hdNuyen, bxConvert, lbKarma, hdKarma);
		VBox.setMargin(lbNuyen, new Insets(10, 0, 0, 0));
		bxCenter.setAlignment(Pos.CENTER);
		extraNodesCenterProperty().add(bxCenter);

		bxHoverToDo = new VBox(0);
		bxHoverToDo.setId("todos");
		bxHoverToDo.setStyle("-fx-max-width: 20em");
		bxHoverToDo.getStyleClass().addAll("hover","todos");

		btnWizard = new Button(null, new SymbolIcon("undo"));
		btnWizard.setTooltip(new Tooltip(ResourceI18N.get(UI, "action.openWizard")));
		btnWizard.setOnAction(_ -> openWizard());
		extraButtonsTopProperty().add(btnWizard);
	}

	//-------------------------------------------------------------------
	public void initPages() {
		FXMLLoader.setDefaultClassLoader(FlexibleApplication.class.getClassLoader());
		FXMLLoader loader = new FXMLLoader(
				SR6CharacterViewLayout.class.getResource(FXML_FILE),
				UI
				);
		loader.setBuilderFactory(new ExtendedComponentBuilderFactory());
		try {
			//graphic = loader.load();
			optional = new OptionalNodePane(loader.load(), null, false);
			graphic = optional;
			uiController = loader.getController();
		} catch (IOException e) {
			logger.log(Level.ERROR, "Failed loading CharacterView.fxml", e);
		}
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.jfx.pages.CharacterViewLayout#startCreation()
	 */
	@Override
	public void startCreation(CharacterGenerator<?,?> charGen) {
		logger.log(Level.WARNING, "ENTER: Start creation");
		onePage.getHeader().setText(charGen.getModel().getName());
		pages.getHeader().setText(charGen.getModel().getName());
		GeneratorWrapper wrapper = (GeneratorWrapper) charGen;

		logger.log(Level.ERROR, "Inform "+wrapper.getWrapped());
		handleControllerEvent(BasicControllerEvents.GENERATOR_CHANGED, wrapper);

		logger.log(Level.ERROR, "Create wizard for "+wrapper.getWrapped());
		GenerationWizard wizard = new GenerationWizard(wrapper);
		while (true) {
			ButtonType close = FlexibleApplication.getInstance().showAndWait(wizard);
			logger.log(Level.WARNING, "Wizard closed via "+close);
			if (close==ButtonType.FINISH) {
				refreshPages();
				return;
			}
			if (close==ButtonType.CANCEL) {
				logger.log(Level.INFO, "call historyBack()");
				dontShowConfirmationDialog = true;
				getApplication().closeScreen(this);
				return;
			}
		}
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.jfx.pages.CharacterViewLayout#continueCreation(de.rpgframework.character.RuleSpecificCharacterObject)
	 */
	@Override
	public void continueCreation(Shadowrun6Character model, CharacterHandle handle) {
		logger.log(Level.INFO, "ENTER: Continue creation");
		this.handle = handle;

		if (this.control==null)
			throw new IllegalStateException("No controller set");

		try {
			onePage.getHeader().setText(model.getName());
			pages.getHeader().setText(model.getName());

			control.addListener(this);
			refreshController(true);
			refreshPages();

			logger.log(Level.WARNING, "ToDo: open wizard");
		} finally {
			logger.log(Level.INFO, "LEAVE: Continue creation");
		}
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.jfx.pages.CharacterViewLayout#continueCreation(de.rpgframework.character.RuleSpecificCharacterObject)
	 */
	@Override
	public void resetCharacter(Shadowrun6Character model, CharacterHandle handle) {
		logger.log(Level.WARNING, "resetCharacter with "+model.getKarmaFree());
		Shadowrun6Tools.runProcessors(model, Locale.getDefault());
		try {
			handle.setCharacter(model);
		} catch (IOException e) {
			logger.log(Level.ERROR, "Failed setting character", e);
		}
		handle.setShortDescription(model.getShortDescription());
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.jfx.pages.CharacterViewLayout#edit(de.rpgframework.character.RuleSpecificCharacterObject)
	 */
	@Override
	public void edit(Shadowrun6Character model, CharacterHandle handle) {
		logger.log(Level.WARNING, "ENTER: Edit "+model);
		this.handle = handle;
		control.addListener(this);
		extraButtonsTopProperty().remove(btnFinish);
		onePage.getHeader().setText(control.getModel().getName());

		try {
			refreshController(false);
			refreshSidebar();
			refreshPages();
			refreshToDos();
			control.runProcessors();
		} finally {
			logger.log(Level.WARNING, "LEAVE: Edit " + model);
		}
	}

	//-------------------------------------------------------------------
	private void refreshController(boolean runProcessors) {
		control.setAllowRunProcessor(false);
		refreshing = true;
		try {
			if (uiController != null) {
				uiController.updateController(control, optional);
			}
			refreshPages();
			refreshSidebar();
		} catch (Exception e) {
			logger.log(Level.WARNING, "Failed setting controller", e);
		} finally {
			refreshing = false;
			control.setAllowRunProcessor(true);
		}

		if (runProcessors)
			control.runProcessors();
	}

	//-------------------------------------------------------------------
	private void refreshToDos() {
		logger.log(Level.INFO, "refreshToDos");
		bxHoverToDo.getChildren().clear();
		if (control.getToDos().isEmpty()) {
			setHoverNode(null);
		} else {
			ToDoElement.Severity worst = Severity.INFO;
			for (ToDoElement todo : control.getToDos()) {
				if (todo.getSeverity().ordinal()<worst.ordinal())
					worst = todo.getSeverity();
				Label hover = new Label(todo+"");
				hover.setWrapText(true);
				hover.setStyle("-fx-text-fill: textcolor-"+todo.getSeverity().name().toLowerCase());
				bxHoverToDo.getChildren().add(hover);
			}
			bxHoverToDo.getStyleClass().setAll("todos", "todos-"+worst.name().toLowerCase());
			setHoverNode(new Group(bxHoverToDo));
		}
	}

	//-------------------------------------------------------------------
	private void refreshPages() {
		logger.log(Level.INFO, "refreshPages");
		if (control.getModel().isInCareerMode()) {
			lbMode.setText(ResourceI18N.get(UI, "label.mode.career"));
		} else {
			lbMode.setText(ResourceI18N.get(UI, "label.mode.chargen"));
		}
		onePage.getHeader().setText(control.getModel().getName());
		pages.getHeader().setText(control.getModel().getName());

		if (uiController != null) {
			uiController.refresh();
		}
	}

	//-------------------------------------------------------------------
	public void requestRefresh() {
		if (refreshScheduled || refreshing) return;
		refreshScheduled = true;
		Platform.runLater(() -> {
			refreshScheduled = false;
			if (refreshing) return;
			refreshing = true;
			try {
				if (control != null) control.setAllowRunProcessor(false);
				refreshPages();
				refreshSidebar();
				refreshToDos();
			} finally {
				if (control != null) control.setAllowRunProcessor(true);
				refreshing = false;
			}
		});
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.chargen.ControllerListener#handleControllerEvent(de.rpgframework.genericrpg.chargen.ControllerEvent, java.lang.Object[])
	 */
	@Override
	public void handleControllerEvent(ControllerEvent type, Object... param) {
		logger.log(Level.WARNING, "RCV "+type);
		if (type==BasicControllerEvents.GENERATOR_CHANGED) {
			control = (SR6CharacterController) param[0];
			control.addListener(this);
			refreshController(false);
			refreshToDos();
		} else if (type==BasicControllerEvents.CHARACTER_CHANGED) {
			if (refreshing) return;
			requestRefresh();
		} else {
			if (refreshing) return;
			refreshSidebar();
			refreshToDos();
		}
	}

	//-------------------------------------------------------------------
	private void refreshSidebar() {
		if (control==null || control.getModel()==null) return;
		lbKarma.setText( String.valueOf( control.getModel().getKarmaFree() ));
		int nuyen = control.getModel().getNuyen();
		if (nuyen>=10000) {
			lbNuyen.setText( (nuyen/1000)+"k");
		} else {
			lbNuyen.setText( String.valueOf(nuyen) );
		}

		bxConvert.setVisible(control.getEquipmentController().getConversionRateKarma()>0);
		bxConvert.setManaged(control.getEquipmentController().getConversionRateKarma()>0);
		lbConvert.setText(String.valueOf(control.getEquipmentController().getConvertedKarma()));
		btnInc.setDisable(!control.getEquipmentController().canIncreaseConversion());
		btnDec.setDisable(!control.getEquipmentController().canDecreaseConversion());

		if (control instanceof SR6CharacterGenerator) {
			// Don't allow finishing, when there is a stopper
			btnFinish.setDisable(control.getToDos().stream().anyMatch(td -> td.getSeverity()==Severity.STOPPER));
			btnWizard.setVisible(true);
		} else {
			btnWizard.setVisible(false);
		}
	}

	//-------------------------------------------------------------------
	/**
	 * @see org.prelle.javafx.ResponsiveControl#setResponsiveMode(org.prelle.javafx.WindowMode)
	 */
	@Override
	public void setResponsiveMode(WindowMode value) {
		lbMode.setManaged(value!=WindowMode.MINIMAL);
		lbMode.setVisible(value!=WindowMode.MINIMAL);
	}

	//-------------------------------------------------------------------
	/**
	 * This method is called, after closing the page has been confirmed -
	 * AND the character has already been saved, if requested.
	 * To enable reverting the character to the state from the disk, reload it here
	 */
	private void closeRequested() {
		logger.log(Level.DEBUG, "ENTER closeRequested");
	}

	//-------------------------------------------------------------------
	private void openWizard() {
		logger.log(Level.DEBUG, "reopen wizard");
		GenerationWizard wizard = new GenerationWizard((GeneratorWrapper) control);
		ButtonType close = FlexibleApplication.getInstance().showAndWait(wizard);
		logger.log(Level.WARNING, "Wizard closed via {0}",close);
		refreshPages();
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.jfx.pages.CharacterViewLayout#encodeCharacter(de.rpgframework.character.RuleSpecificCharacterObject)
	 */
	@Override
	protected byte[] encodeCharacter(Shadowrun6Character model) throws CharacterIOException {
		logger.log(Level.DEBUG, "START: encodeCharacter");
		return Shadowrun6Core.encode(model);
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.jfx.pages.CharacterViewLayout#decodeCharacter(byte[])
	 */
	@Override
	protected Shadowrun6Character decodeCharacter(byte[] encoded) throws CharacterIOException {
		logger.log(Level.DEBUG, "START: decodeCharacter");
		Shadowrun6Character model = Shadowrun6Core.decode(encoded);
		Shadowrun6Tools.resolveChar(model);
		return model;
	}

}
