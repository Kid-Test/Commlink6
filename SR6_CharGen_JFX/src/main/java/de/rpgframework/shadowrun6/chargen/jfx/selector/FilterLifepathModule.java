package de.rpgframework.shadowrun6.chargen.jfx.selector;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

import de.rpgframework.ResourceI18N;
import de.rpgframework.genericrpg.data.DataSet;
import de.rpgframework.jfx.ComplexDataItemControllerNode;
import de.rpgframework.jfx.ComplexDataItemListFilter;
import de.rpgframework.shadowrun6.LifepathModule;
import de.rpgframework.shadowrun6.LifepathModule.Type;
import de.rpgframework.shadowrun6.LifepathModuleValue;
import javafx.geometry.Insets;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * @author prelle
 *
 */
public class FilterLifepathModule extends ComplexDataItemListFilter<LifepathModule,LifepathModuleValue> {

	private final static Logger logger = System.getLogger(FilterLifepathModule.class.getPackageName());

	private ResourceBundle RES;
	private List<Type> allowedTypes;

	private ChoiceBox<Type> cbType;
	private ChoiceBox<DataSet> cbSource;
	private TextField tfSearch;

	//-------------------------------------------------------------------
	public FilterLifepathModule(ResourceBundle RES, ComplexDataItemControllerNode<LifepathModule, LifepathModuleValue> parent, Type...types) {
		super(parent);
		this.RES = RES;
		allowedTypes = List.of(types);
		initComponents();
		initLayout();
		initInteractivity();
		refreshAvailable();
	}

	//-------------------------------------------------------------------
	private void initComponents() {
		cbType = new ChoiceBox<Type>();
		cbType.getItems().add(null);
		cbType.getItems().addAll(allowedTypes);
		cbType.setValue(allowedTypes.size()>1?null:allowedTypes.getFirst());
		cbType.setConverter(new StringConverter<Type>() {
			public String toString(Type type) { return (type==null)?"-":type.getName(Locale.getDefault());}
			public Type fromString(String arg0) {return null;}
		});

		cbSource = new ChoiceBox<DataSet>();
		cbSource.getItems().add(null);
		cbSource.setValue(null);
		cbSource.setConverter(new StringConverter<DataSet>() {
			public String toString(DataSet type) { return (type==null)?"-":type.getName(Locale.getDefault());}
			public DataSet fromString(String arg0) {return null;}
		});


		tfSearch = new TextField();
		tfSearch.setPromptText(ResourceI18N.get(RES, "lifemod.search.prompt"));
	}

	//-------------------------------------------------------------------
	private void initLayout() {
		getChildren().addAll(cbType, cbSource, tfSearch);

		VBox.setMargin(tfSearch, new Insets(5,0,5,0));
		checkCategoryVisibility();
	}

	//-------------------------------------------------------------------
	private void initInteractivity() {
		cbType.getSelectionModel().selectedItemProperty().addListener( (ov,o,n) -> {
			logger.log(Level.INFO, "Selection changed "+n);
			refreshAvailable();
		});
		cbSource.getSelectionModel().selectedItemProperty().addListener( (ov,o,n) -> {
			logger.log(Level.INFO, "Selection changed "+n);
			refreshAvailable();
		});

		tfSearch.textProperty().addListener( (ov,o,n) -> refreshAvailable());
	}

	//-------------------------------------------------------------------
	private void refreshAvailable() {
		DataSet source = cbSource.getValue();
		// Refresh list of available
		List<LifepathModule> unfiltered = parent.getController().getAvailable();
		if (cbSource.getItems().size()<2) {
			List<DataSet> allSets = new ArrayList<>();		
			unfiltered.forEach(mod -> {
				mod.getAssignedDataSets().forEach(ds -> {if (!allSets.contains(ds)) allSets.add(ds);});
			});
			cbSource.getItems().addAll(allSets);
		}
		
		Type restrictType = cbType.getValue();
		final String search = tfSearch.getText().toLowerCase();
		List<LifepathModule> filtered = unfiltered.stream()
			.filter(q -> (source==null || q.getAssignedDataSets().contains(source)))
			.filter(q -> (restrictType==null || restrictType==q.getType()))
			.filter(q -> (search==null || search.isBlank() || q.getName().toLowerCase().contains(search)))
			.collect(Collectors.toList());
		logger.log(Level.DEBUG, "{0} items now", filtered.size());

//		Collections.sort(filtered, compareByKarma);
		parent.availableProperty().get().setAll(filtered);
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.jfx.ComplexDataItemListFilter#applyFilter()
	 */
	@Override
	public void applyFilter() {
		refreshAvailable();
	}

	//-------------------------------------------------------------------
	private void checkCategoryVisibility() {
		cbType.setVisible(allowedTypes.size()>1);
		cbType.setManaged(allowedTypes.size()>1);
	}

	//-------------------------------------------------------------------
	public void setAllowedTypes(List<Type> allowed) {
		this.allowedTypes = allowed;
		cbType.getItems().clear();
		cbType.getItems().add(null);
		cbType.getItems().addAll(allowedTypes);
	}

}
