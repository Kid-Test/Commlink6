package de.rpgframework.shadowrun6.comlink.customdata;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import de.rpgframework.genericrpg.data.Choice;
import de.rpgframework.genericrpg.data.CustomDataXml;
import de.rpgframework.genericrpg.data.GenericCore;
import de.rpgframework.shadowrun.SpellFeatureReference;
import de.rpgframework.shadowrun6.SR6Spell;
import de.rpgframework.shadowrun6.data.Shadowrun6DataPlugin;
import de.rpgframework.shadowrun6.SR6SpellList;
import javafx.application.Platform;

/**
 * No org.w3c.dom types are named here: Eclipse reports that package as
 * accessible from two modules in test code.
 * <p>
 * The spell form must cover everything official spells use: each official
 * spell is read into the form and written back, and must mean the same
 * afterwards (compared as the app loads it, not as text).
 *
 * @author prelle
 */
public class SR6SpellFormTest {

	private final static Path DATA = Path.of("../SR6_Data/src/main/resources/de/rpgframework/shadowrun6/data");

	//-------------------------------------------------------------------
	@BeforeClass
	public static void setup() {
		Locale.setDefault(Locale.ENGLISH);
		try {
			Platform.startup(() -> {});
		} catch (IllegalStateException e) {
			// Already running
		} catch (UnsupportedOperationException | Error e) {
			Assume.assumeNoException("No JavaFX toolkit (no display?)", e);
		}
		new Shadowrun6DataPlugin().init();
		SR6CustomDataForms.register();
	}

	//-------------------------------------------------------------------
	private static <T> T onFX(java.util.concurrent.Callable<T> call) throws Exception {
		CompletableFuture<T> ret = new CompletableFuture<>();
		Platform.runLater(() -> {
			try {
				ret.complete(call.call());
			} catch (Throwable e) {
				ret.completeExceptionally(e);
			}
		});
		return ret.get(30, TimeUnit.SECONDS);
	}

	//-------------------------------------------------------------------
	/** What the app sees of a spell */
	private static String meaning(String entryXml) throws Exception {
		List<SR6Spell> list = GenericCore.getPersister().read(SR6SpellList.class, "<spells>"+entryXml+"</spells>");
		SR6Spell s = list.get(0);
		String features = s.getFeatures().stream().map(SpellFeatureReference::getKey).sorted().collect(Collectors.joining(","));
		List<String> choices = new ArrayList<>();
		for (Choice c : s.getChoices())
			choices.add(c.getChooseFrom()+"/"+c.getUUID()+"/"+c.getTypeReference()+"/"+c.getRawChoiceOptions());
		return String.join("|", s.getId(), String.valueOf(s.getCategory()), String.valueOf(s.getType()), String.valueOf(s.getRange()),
				String.valueOf(s.getDuration()), String.valueOf(s.getDamage()), String.valueOf(s.getDrain()),
				"opposed="+s.isOpposed(), "essence="+s.isEssence(), "multi="+s.isMultiple(), "wild="+s.isWild(),
				features, String.valueOf(choices));
	}

	//-------------------------------------------------------------------
	@Test
	public void officialSpellsSurviveTheForm() throws Exception {
		List<Path> files;
		try (var walk = Files.walk(DATA)) {
			files = walk.filter(f -> f.getFileName().toString().equals("spells.xml")).toList();
		}
		assertTrue("No spell files found below "+DATA.toAbsolutePath(), !files.isEmpty());
		int checked = 0;
		int withChoices = 0;
		List<String> problems = new ArrayList<>();
		for (Path file : files) {
			var doc = CustomDataXml.parse(Files.readString(file, StandardCharsets.UTF_8));
			for (var entry : CustomDataXml.getEntries(doc)) {
				String before = CustomDataXml.toString(entry);
				String after = onFX(() -> {
					SR6SpellForm form = new SR6SpellForm();
					var copy = CustomDataXml.parseElement(before);
					form.read(copy);
					form.write(copy);
					return CustomDataXml.toString(copy);
				});
				checked++;
				if (before.contains("<choice"))
					withChoices++;
				String expected = meaning(before);
				String actual = meaning(after);
				if (!expected.equals(actual))
					problems.add(file.getParent().getParent().getFileName()+" "+entry.getAttribute("id")+"\n  before: "+expected+"\n  after:  "+actual+"\n  xml: "+after);
			}
		}
		assertTrue("Only "+checked+" spells checked", checked>200);
		assertTrue("Expected spells with choices", withChoices>0);
		assertEquals(problems.size()+" spells changed meaning, e.g.\n"+String.join("\n", problems.subList(0, Math.min(10, problems.size()))),
				0, problems.size());
	}

	//-------------------------------------------------------------------
	/** Parts of the building block that spells do not use (yet) */
	@Test
	public void choicesEditorKeepsWhatItDoesNotShow() throws Exception {
		String xml = "<quality id=\"q\">\n"
				+ "      <choices>\n"
				+ "         <choice type=\"ATTRIBUTE\" options=\"BODY,AGILITY\" uuid=\"11111111-1111-1111-1111-111111111111\"/>\n"
				+ "         <choice type=\"ITEM_ATTRIBUTE\" max=\"6\" options=\"1,2,3\" ref=\"RATING\" uuid=\"22222222-2222-2222-2222-222222222222\"/>\n"
				+ "      </choices>\n"
				+ "   </quality>";
		var entry = CustomDataXml.parseElement(xml);
		String after = onFX(() -> {
			de.rpgframework.jfx.customdata.ChoicesEditor editor = new de.rpgframework.jfx.customdata.ChoicesEditor(
					de.rpgframework.core.RoleplayingSystem.SHADOWRUN6, List.of("ATTRIBUTE", "SKILL"));
			editor.read(entry);
			// The attribute choice offers the attributes, with BODY and AGILITY ticked
			var menus = editor.lookupAll(".multi-select-field").stream().map(n -> (de.rpgframework.jfx.customdata.MultiSelectField<?>)n).toList();
			assertTrue("Option menu not visible", menus.get(0).isVisible());
			assertTrue("Option menu shown for a choice with ref", !menus.get(1).isVisible());
			assertTrue(menus.get(0).getItems().size()>=8);
			editor.write(entry);
			return CustomDataXml.toString(entry);
		});
		// Same content; attribute order as the DOM writes it
		assertEquals(CustomDataXml.toString(CustomDataXml.parseElement(xml)), after);
	}

	//-------------------------------------------------------------------
	/** Drain is entered as text: integers as they are, anything else is -1 */
	@Test
	public void drainFromText() throws Exception {
		var entry = CustomDataXml.parseElement("<spell id=\"x\" cat=\"COMBAT\" range=\"TOUCH\" type=\"MANA\" dur=\"INSTANTANEOUS\" drain=\"-2\"/>");
		List<String> drains = onFX(() -> {
			SR6SpellForm form = new SR6SpellForm();
			form.read(entry);
			var tf = (javafx.scene.control.TextField) ((javafx.scene.Parent)form.getNode()).lookup(".text-field");
			List<String> ret = new ArrayList<>();
			ret.add(tf.getText());
			for (String text : List.of(" 4 ", "-3", "zwei", "2+", "")) {
				tf.setText(text);
				form.write(entry);
				ret.add(entry.getAttribute("drain"));
			}
			return ret;
		});
		assertEquals(List.of("-2", "4", "-3", "-1", "-1", "-1"), drains);
	}

	//-------------------------------------------------------------------
	@Test
	public void writeIndentsNewChildren() throws Exception {
		var doc = CustomDataXml.parse("<spells>\n   <spell id=\"x\" cat=\"COMBAT\" range=\"TOUCH\" type=\"MANA\" dur=\"INSTANTANEOUS\" drain=\"2\"/>\n</spells>");
		var entry = CustomDataXml.getEntries(doc).get(0);
		String xml = onFX(() -> {
			SR6SpellForm form = new SR6SpellForm();
			form.read(entry);
			// Simulate the user: tick "direct" and ask for a free text
			var node = (javafx.scene.Parent) form.getNode();
			@SuppressWarnings("unchecked")
			var features = (de.rpgframework.jfx.customdata.MultiSelectField<de.rpgframework.shadowrun.SpellFeature>) node.lookup(".multi-select-field");
			features.setSelected(features.getItems().stream().filter(f -> f.getId().equals("direct")).toList());
			textCheckBox(node).setSelected(true);
			form.write(entry);
			return CustomDataXml.toString(entry);
		});
		String uuid = xml.replaceAll("(?s).*uuid=\"([^\"]+)\".*", "$1");
		assertEquals("<spell id=\"x\" cat=\"COMBAT\" drain=\"2\" dur=\"INSTANTANEOUS\" range=\"TOUCH\" type=\"MANA\">\n"
				+ "      <spellfeature ref=\"direct\"/>\n"
				+ "      <choices>\n"
				+ "         <choice type=\"TEXT\" uuid=\""+uuid+"\"/>\n"
				+ "      </choices>\n"
				+ "   </spell>", xml);
	}

	//-------------------------------------------------------------------
	private static javafx.scene.control.CheckBox textCheckBox(javafx.scene.Parent node) {
		return node.lookupAll(".check-box").stream()
				.map(n -> (javafx.scene.control.CheckBox) n)
				.filter(b -> b.getText().equals("Ask for a text"))
				.findFirst().orElseThrow();
	}

	//-------------------------------------------------------------------
	/** The free text check box keeps the UUID of an existing choice and other choices */
	@Test
	public void freeTextCheckBox() throws Exception {
		String xml = "<spell id=\"x\" cat=\"COMBAT\" drain=\"2\" dur=\"INSTANTANEOUS\" range=\"TOUCH\" type=\"MANA\">\n"
				+ "      <choices>\n"
				+ "         <choice type=\"TEXT\" uuid=\"11111111-1111-1111-1111-111111111111\"/>\n"
				+ "      </choices>\n"
				+ "   </spell>";
		var entry = CustomDataXml.parseElement(xml);
		String normalized = CustomDataXml.toString(CustomDataXml.parseElement(xml));
		List<String> results = onFX(() -> {
			SR6SpellForm form = new SR6SpellForm();
			form.read(entry);
			var box = textCheckBox((javafx.scene.Parent) form.getNode());
			List<String> ret = new ArrayList<>();
			ret.add(String.valueOf(box.isSelected()));
			form.write(entry);
			ret.add(CustomDataXml.toString(entry));
			box.setSelected(false);
			form.write(entry);
			ret.add(CustomDataXml.toString(entry));
			return ret;
		});
		assertEquals("true", results.get(0));
		assertEquals(normalized, results.get(1));
		assertFalse("choices left: "+results.get(2), results.get(2).contains("choice"));
	}

}
