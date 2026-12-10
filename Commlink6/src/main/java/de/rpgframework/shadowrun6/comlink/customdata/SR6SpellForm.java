package de.rpgframework.shadowrun6.comlink.customdata;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.UUID;

import org.prelle.javafx.JavaFXConstants;
import org.w3c.dom.Element;

import de.rpgframework.ResourceI18N;
import de.rpgframework.jfx.customdata.CustomDataForm;
import de.rpgframework.jfx.customdata.FormXml;
import de.rpgframework.jfx.customdata.MultiSelectField;
import de.rpgframework.jfx.customdata.SelectField;
import de.rpgframework.shadowrun.ASpell;
import de.rpgframework.shadowrun.DamageType;
import de.rpgframework.shadowrun.SpellFeature;
import de.rpgframework.shadowrun6.Shadowrun6Core;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Form for SR6 spells, laid out like the spell blocks of the rule books:
 * the features in parentheses below the name, then a table with range, type,
 * duration, drain and damage. Covers the attributes of &lt;spell&gt;, its
 * &lt;spellfeature&gt; references and its &lt;choices&gt;. Official spells only
 * use free text choices, so a single check box asks for one; other choices
 * are kept as they are.
 *
 * @author prelle
 */
public class SR6SpellForm implements CustomDataForm {

	private static final ResourceBundle RES = ResourceBundle.getBundle(SR6SpellForm.class.getPackageName()+".SR6CustomData", SR6SpellForm.class.getModule());

	private SelectField<ASpell.Category> cbCategory;
	private SelectField<ASpell.Type> cbType;
	private SelectField<ASpell.Range> cbRange;
	private SelectField<ASpell.Duration> cbDuration;
	private SelectField<DamageType> cbDamage;
	/**
	 * Drain as an integer; anything else counts as -1. A negative drain depends
	 * on the target (e.g. Glue: half the Structure), its amount is the minimum.
	 */
	private TextField tfDrain;
	private CheckBox chkOpposed, chkEssence, chkMulti, chkWild;
	private MultiSelectField<SpellFeature> features;
	/** Ask for a free text when the spell is learned (a TEXT choice) */
	private CheckBox chkText;
	private VBox layout;
	private Runnable onChange;

	//-------------------------------------------------------------------
	public SR6SpellForm() {
		Locale loc = Locale.getDefault();
		cbCategory = new SelectField<>(List.of(ASpell.Category.values()), c -> c.getName(loc), c -> c.getName(loc));
		// Official spells are physical or mana; other types are only offered when read
		cbType     = new SelectField<>(List.of(ASpell.Type.PHYSICAL, ASpell.Type.MANA), t -> t.getName(loc), t -> t.getShortName(loc));
		cbRange    = new SelectField<>(List.of(ASpell.Range.values()), r -> r.getName(loc), r -> r.getShortName(loc));
		cbDuration = new SelectField<>(List.of(ASpell.Duration.values()), d -> d.getName(loc), d -> d.getShortName(loc));
		List<DamageType> damage = new ArrayList<>();
		damage.add(null);
		damage.addAll(List.of(DamageType.values()));
		cbDamage   = new SelectField<>(damage, d -> d.getName(loc), d -> d.getName(loc));
		tfDrain    = new TextField("1");
		tfDrain.setPrefColumnCount(3);
		tfDrain.setTooltip(new Tooltip(res("spell.drain.variable")));
		chkOpposed = new CheckBox(res("spell.opposed"));
		chkEssence = new CheckBox(res("spell.essence"));
		chkMulti   = new CheckBox(res("spell.multi"));
		chkWild    = new CheckBox(res("spell.wild"));

		features = new MultiSelectField<>(f -> f.getName(loc));
		List<SpellFeature> all = new ArrayList<>(Shadowrun6Core.getItemList(SpellFeature.class));
		all.sort(Comparator.comparing(f -> f.getName(loc), Collator.getInstance(loc)));
		features.getItems().setAll(all);
		features.setFormatter(names -> "("+String.join(", ", names)+")");
		features.setPlaceholder("("+res("spell.features.none")+")");
		features.setTooltip(new Tooltip(res("spell.features")));
		features.getStyleClass().add(JavaFXConstants.STYLE_HEADING4);

		cbCategory.setTooltip(new Tooltip(res("spell.category")));
		chkText = new CheckBox(res("spell.choices.text"));
		chkText.setTooltip(new Tooltip(res("spell.choices.hint")));

		initLayout();
		initInteractivity();
	}

	//-------------------------------------------------------------------
	private void initLayout() {
		// Below the name: category and features, e.g. "Combat (Indirect Combat, Area)"
		HBox head = new HBox(10, cbCategory, features);
		head.setAlignment(Pos.CENTER_LEFT);

		// The table of the rule books
		GridPane table = new GridPane(0, 4);
		String[] heads = {"spell.range", "spell.type", "spell.duration", "spell.drain", "spell.damage"};
		javafx.scene.Node[] cells = {cbRange, cbType, cbDuration, tfDrain, cbDamage};
		for (int i=0; i<heads.length; i++) {
			Label hd = new Label(res(heads[i]).toUpperCase(Locale.getDefault()));
			hd.getStyleClass().add(JavaFXConstants.STYLE_TABLE_HEAD);
			hd.setMaxWidth(Double.MAX_VALUE);
			hd.setAlignment(Pos.CENTER);
			hd.setPadding(new Insets(2, 10, 2, 10));
			table.add(hd, i, 0);
			table.add(cells[i], i, 1);
			GridPane.setHalignment(cells[i], HPos.CENTER);
			GridPane.setMargin(cells[i], new Insets(0, 5, 0, 5));
			ColumnConstraints col = new ColumnConstraints();
			col.setMinWidth(90);
			col.setFillWidth(true);
			col.setHalignment(HPos.CENTER);
			table.getColumnConstraints().add(col);
		}

		FlowPane flags = new FlowPane(15, 5, chkOpposed, chkEssence, chkMulti, chkWild, chkText);

		layout = new VBox(10, head, table, flags);
	}

	//-------------------------------------------------------------------
	private void initInteractivity() {
		cbCategory.valueProperty().addListener( (ov,o,n) -> changed());
		cbType.valueProperty().addListener( (ov,o,n) -> changed());
		cbRange.valueProperty().addListener( (ov,o,n) -> changed());
		cbDuration.valueProperty().addListener( (ov,o,n) -> changed());
		cbDamage.valueProperty().addListener( (ov,o,n) -> changed());
		tfDrain.textProperty().addListener( (ov,o,n) -> changed());
		List.of(chkOpposed, chkEssence, chkMulti, chkWild, chkText).forEach(cb -> cb.selectedProperty().addListener( (ov,o,n) -> changed()));
		features.getSelected().addListener((javafx.collections.ListChangeListener<SpellFeature>) c -> changed());
	}

	//-------------------------------------------------------------------
	private static String res(String key) {
		return ResourceI18N.get(RES, key);
	}

	//-------------------------------------------------------------------
	private void changed() {
		if (onChange!=null)
			onChange.run();
	}

	//-------------------------------------------------------------------
	@Override
	public javafx.scene.Node getNode() {
		return layout;
	}

	//-------------------------------------------------------------------
	@Override
	public void setOnChange(Runnable onChange) {
		this.onChange = onChange;
	}

	//-------------------------------------------------------------------
	private static <E extends Enum<E>> E enumValue(Element el, String attr, Class<E> cls, E defaultValue) {
		String value = el.getAttribute(attr);
		if (value.isBlank())
			return defaultValue;
		try {
			return Enum.valueOf(cls, value.strip());
		} catch (IllegalArgumentException e) {
			return defaultValue;
		}
	}

	//-------------------------------------------------------------------
	@Override
	public void read(Element el) {
		Runnable keep = onChange;
		onChange = null;
		try {
			cbCategory.setValue(enumValue(el, "cat", ASpell.Category.class, ASpell.Category.COMBAT));
			ASpell.Type type = enumValue(el, "type", ASpell.Type.class, ASpell.Type.MANA);
			cbType.addIfMissing(type);
			cbType.setValue(type);
			cbRange.setValue(enumValue(el, "range", ASpell.Range.class, ASpell.Range.LINE_OF_SIGHT));
			cbDuration.setValue(enumValue(el, "dur", ASpell.Duration.class, ASpell.Duration.INSTANTANEOUS));
			cbDamage.setValue(enumValue(el, "dmg", DamageType.class, null));
			String drain = el.getAttribute("drain").strip();
			tfDrain.setText(drain.isEmpty() ? "1" : drain);
			chkOpposed.setSelected(FormXml.getBoolean(el, "opposed"));
			chkEssence.setSelected(FormXml.getBoolean(el, "essence"));
			chkMulti.setSelected(FormXml.getBoolean(el, "multi"));
			chkWild.setSelected(FormXml.getBoolean(el, "wild"));
			List<String> refs = featureRefs(el);
			features.setSelected(features.getItems().stream().filter(f -> refs.contains(f.getId())).toList());
			chkText.setSelected(!textChoices(el).isEmpty());
		} finally {
			onChange = keep;
		}
	}

	//-------------------------------------------------------------------
	private static List<Element> textChoices(Element el) {
		Element choices = FormXml.child(el, "choices");
		if (choices==null)
			return List.of();
		return FormXml.children(choices, "choice").stream().filter(c -> "TEXT".equals(c.getAttribute("type"))).toList();
	}

	//-------------------------------------------------------------------
	private static List<String> featureRefs(Element el) {
		return FormXml.children(el, "spellfeature").stream().map(e -> e.getAttribute("ref")).toList();
	}

	//-------------------------------------------------------------------
	@Override
	public void write(Element el) {
		el.setAttribute("cat", cbCategory.getValue().name());
		el.setAttribute("range", cbRange.getValue().name());
		el.setAttribute("type", cbType.getValue().name());
		el.setAttribute("dur", cbDuration.getValue().name());
		el.setAttribute("drain", String.valueOf(getDrain()));
		FormXml.setOptional(el, "dmg", (cbDamage.getValue()!=null) ? cbDamage.getValue().name() : null);
		FormXml.setBoolean(el, "opposed", chkOpposed.isSelected());
		FormXml.setBoolean(el, "essence", chkEssence.isSelected());
		FormXml.setBoolean(el, "multi", chkMulti.isSelected());
		FormXml.setBoolean(el, "wild", chkWild.isSelected());

		// Spell features: keep unknown references, change only the known ones.
		// They stay in front of the other children.
		List<String> known = features.getItems().stream().map(SpellFeature::getId).toList();
		List<String> wanted = new ArrayList<>();
		for (Element feat : FormXml.children(el, "spellfeature")) {
			String ref = feat.getAttribute("ref");
			if (!known.contains(ref))
				wanted.add(ref);
			FormXml.remove(feat);
		}
		features.getSelected().forEach(f -> wanted.add(f.getId()));
		Element firstOther = firstElementChild(el);
		for (String ref : wanted) {
			Element feat = el.getOwnerDocument().createElement("spellfeature");
			feat.setAttribute("ref", ref);
			FormXml.insert(el, feat, firstOther);
		}

		// Free text choice: keep an existing one (decisions refer to its UUID)
		List<Element> texts = textChoices(el);
		if (chkText.isSelected() && texts.isEmpty()) {
			Element choices = FormXml.child(el, "choices");
			if (choices==null) {
				choices = el.getOwnerDocument().createElement("choices");
				FormXml.insert(el, choices, null);
			}
			Element choice = el.getOwnerDocument().createElement("choice");
			choice.setAttribute("type", "TEXT");
			choice.setAttribute("uuid", UUID.randomUUID().toString());
			FormXml.insert(choices, choice, null);
		} else if (!chkText.isSelected() && !texts.isEmpty()) {
			Element choices = FormXml.child(el, "choices");
			texts.forEach(FormXml::remove);
			if (!FormXml.hasElementChildren(choices))
				FormXml.remove(choices);
		}
	}

	//-------------------------------------------------------------------
	/** The drain as entered; anything that is not an integer counts as -1 */
	private int getDrain() {
		try {
			return Integer.parseInt(tfDrain.getText().strip());
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	//-------------------------------------------------------------------
	private static Element firstElementChild(Element el) {
		for (org.w3c.dom.Node n = el.getFirstChild(); n!=null; n = n.getNextSibling()) {
			if (n instanceof Element child)
				return child;
		}
		return null;
	}

}
