package org.prelle.rpgframework.shadowrun6.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import de.rpgframework.core.RoleplayingSystem;
import de.rpgframework.genericrpg.data.CustomDataEditing;
import de.rpgframework.genericrpg.data.CustomDataEditing.EntryTexts;
import de.rpgframework.genericrpg.data.CustomDataLoader;
import de.rpgframework.genericrpg.data.CustomDataSetHandle;
import de.rpgframework.genericrpg.data.CustomDataSetInfo;
import de.rpgframework.genericrpg.data.CustomDataSetStatus;
import de.rpgframework.genericrpg.data.CustomDataType;
import de.rpgframework.genericrpg.data.CustomDataTypeRegistry;
import de.rpgframework.genericrpg.data.CustomDataXml;
import de.rpgframework.genericrpg.data.FileCustomDataSetManager;
import de.rpgframework.shadowrun.AdeptPower;
import de.rpgframework.shadowrun.ContactType;
import de.rpgframework.shadowrun.CritterPower;
import de.rpgframework.shadowrun.DisciplineTechnique;
import de.rpgframework.shadowrun.Ritual;
import de.rpgframework.shadowrun.RitualFeature;
import de.rpgframework.shadowrun.SpellFeature;
import de.rpgframework.shadowrun6.QualityPath;
import de.rpgframework.shadowrun6.SR6MetaType;
import de.rpgframework.shadowrun6.SR6NPC;
import de.rpgframework.shadowrun6.SR6Quality;
import de.rpgframework.shadowrun6.SR6Spell;
import de.rpgframework.shadowrun6.Shadowrun6Core;
import de.rpgframework.shadowrun6.data.Shadowrun6DataPlugin;
import de.rpgframework.shadowrun6.items.ItemTemplate;
import de.rpgframework.shadowrun6.items.SR6ItemEnhancement;

/**
 * Custom data in Commlink 6: file names as users wrote them for the former
 * LoadCustomSR6DataStep must keep working.
 */
public class SR6CustomDataTest {

	private static final RoleplayingSystem RULES = RoleplayingSystem.SHADOWRUN6;

	@Rule
	public TemporaryFolder tmp = new TemporaryFolder();

	private List<CustomDataSetStatus> loaded = List.of();

	//-------------------------------------------------------------------
	@BeforeClass
	public static void setupClass() {
		Locale.setDefault(Locale.ENGLISH);
		new Shadowrun6DataPlugin().init();
	}

	//-------------------------------------------------------------------
	@After
	public void tearDown() {
		loaded.forEach(status -> CustomDataLoader.unload(status.getHandle()));
	}

	//-------------------------------------------------------------------
	private void write(Path base, String relPath, String content) throws IOException {
		Path file = base.resolve(relPath);
		Files.createDirectories(file.getParent());
		Files.writeString(file, content, StandardCharsets.UTF_8);
	}

	//-------------------------------------------------------------------
	private Class<?> guess(String fileKey) {
		Optional<CustomDataType<?>> type = CustomDataTypeRegistry.guessFromFileName(RULES, fileKey);
		return type.map(CustomDataType::itemClass).orElse(null);
	}

	//-------------------------------------------------------------------
	@Test
	public void legacyFileNamesAreRecognized() {
		// Expected results of the former LoadCustomSR6DataStep.guessItemType
		Map<String, Class<?>> expected = new LinkedHashMap<>();
		expected.put("hello", ItemTemplate.class);
		expected.put("gear_weapons", ItemTemplate.class);
		expected.put("gear_modifications", ItemTemplate.class);
		expected.put("items_hausregeln", ItemTemplate.class);
		expected.put("weapon_modifications", SR6ItemEnhancement.class);
		expected.put("my_adeptpowers", AdeptPower.class);
		expected.put("critterpower", CritterPower.class);
		expected.put("critters", SR6NPC.class);
		expected.put("contacts", SR6NPC.class);
		expected.put("contact_types", ContactType.class);
		expected.put("ritualfeatures", RitualFeature.class);
		expected.put("rituals", Ritual.class);
		expected.put("spellfeatures", SpellFeature.class);
		expected.put("spells_hausregeln", SR6Spell.class);
		expected.put("metamagics", DisciplineTechnique.class);
		expected.put("metatypes", SR6MetaType.class);
		expected.put("qualities", SR6Quality.class);
		expected.put("quality_paths", QualityPath.class);
		expected.put("priorities", null);
		expected.put("whatever", null);
		expected.forEach( (file, cls) -> assertEquals(file, cls, guess(file)));
	}

	//-------------------------------------------------------------------
	@Test
	public void fileNameOfEveryTypeLeadsBackToIt() {
		List<CustomDataType<?>> types = CustomDataTypeRegistry.getTypes(RULES);
		assertFalse(types.isEmpty());
		for (CustomDataType<?> type : types) {
			assertEquals(type.key(), type, CustomDataTypeRegistry.guessFromFileName(RULES, type.fileName()).orElse(null));
		}
	}

	//-------------------------------------------------------------------
	/**
	 * Qualities load before adept powers, but a quality may still refer to an adept
	 * power of the same dataset - references are resolved after all files are loaded.
	 * An item with a broken reference is removed and reported, the others stay.
	 */
	@Test
	public void referencesWithinDatasetInAnyDirection() throws IOException {
		Path base = tmp.getRoot().toPath();
		write(base, "default/data/qualities.xml", "<qualities>\n"
				+ "  <quality id=\"ford_blessing\" karma=\"5\" pos=\"true\" type=\"NORMAL\">\n"
				+ "    <modifications><itemmod type=\"ADEPT_POWER\" ref=\"ford_power\"/></modifications>\n"
				+ "  </quality>\n"
				+ "  <quality id=\"ford_broken\" karma=\"5\" pos=\"true\" type=\"NORMAL\">\n"
				+ "    <modifications><itemmod type=\"ADEPT_POWER\" ref=\"does_not_exist\"/></modifications>\n"
				+ "  </quality>\n"
				+ "</qualities>");
		write(base, "default/data/adeptpowers.xml", "<powers><power id=\"ford_power\" cost=\"0.5\" act=\"MINOR_ACTION\"/></powers>");
		write(base, "default/i18n/default.properties",
				"quality.ford_blessing=Ford's Blessing\nquality.ford_broken=Broken\nadeptpower.ford_power=Ford Power\n");

		loaded = CustomDataLoader.loadAll(new FileCustomDataSetManager(base, RULES));
		CustomDataSetStatus status = loaded.get(0);

		assertNotNull(Shadowrun6Core.getItem(SR6Quality.class, "ford_blessing"));
		assertNotNull(Shadowrun6Core.getItem(AdeptPower.class, "ford_power"));
		assertNull(Shadowrun6Core.getItem(SR6Quality.class, "ford_broken"));
		assertEquals(status.toString(), 1, status.getErrors().size());
		assertTrue(status.getErrors().get(0), status.getErrors().get(0).contains("ford_broken"));
		assertEquals(2, status.getItemCount());
	}

	//-------------------------------------------------------------------
	/**
	 * The way the "own data" page creates a spell: check, write entry and texts, reload.
	 */
	@Test
	public void createSpellLikeTheEditor() throws IOException {
		FileCustomDataSetManager manager = new FileCustomDataSetManager(tmp.getRoot().toPath(), RULES);
		CustomDataSetInfo info = new CustomDataSetInfo(java.util.UUID.randomUUID(), "ford", RULES);
		info.setLanguages(List.of(Locale.ENGLISH, Locale.GERMAN));
		info.setName(Locale.ENGLISH, "Ford's spells");
		CustomDataSetHandle handle = manager.createSet(info);
		CustomDataType<?> spell = CustomDataTypeRegistry.getType(RULES, "spell").orElseThrow();
		String xml = "<spell id=\"ford_fiasko\" cat=\"COMBAT\" range=\"LINE_OF_SIGHT\" type=\"PHYSICAL\" dur=\"INSTANTANEOUS\" "
				+ "drain=\"4\" dmg=\"STUN\" opposed=\"true\">\n      <spellfeature ref=\"indirect\"/>\n   </spell>";

		assertNull(CustomDataEditing.validate(spell, xml, handle.getDataSet(), null, null, List.of()));
		assertNotNull("official spell", CustomDataEditing.validate(spell, xml.replace("ford_fiasko", "acid_stream"), handle.getDataSet(), null, null, List.of()));
		assertNotNull("unknown enum", CustomDataEditing.validate(spell, xml.replace("COMBAT", "COMBATT"), handle.getDataSet(), null, null, List.of()));

		CustomDataEditing.saveEntry(manager, "ford", spell, null, null, null, xml);
		CustomDataEditing.writeTexts(manager, "ford", spell, "ford_fiasko", info.getLanguages(), Map.of(
				Locale.ENGLISH, new EntryTexts("Ford Fiasko", "Everything goes wrong.", "1"),
				Locale.GERMAN,  new EntryTexts("Ford-Fiasko", "Alles geht schief.", "1")));
		CustomDataSetStatus status = CustomDataLoader.reload(manager, "ford");
		loaded = List.of(status);

		assertFalse(status.getProblemDescription(), status.hasProblems());
		SR6Spell loadedSpell = Shadowrun6Core.getItem(SR6Spell.class, "ford_fiasko");
		assertNotNull(loadedSpell);
		assertEquals("Ford Fiasko", loadedSpell.getName(Locale.ENGLISH));
		assertEquals("Ford-Fiasko", loadedSpell.getName(Locale.GERMAN));
		assertEquals(1, loadedSpell.getFeatures().size());
		assertEquals("spell.ford_fiasko", CustomDataEditing.listEntries(manager, status.getHandle()).get(0).textKey());
		assertTrue(manager.readDataFileText("ford", "spells").startsWith("<?xml"));
	}

	//-------------------------------------------------------------------
	/**
	 * The editor checks attribute values itself, because the persister ignores
	 * values it cannot convert. That check must accept all official data.
	 */
	@Test
	public void officialDataPassesAttributeCheck() throws IOException {
		Path dataRoot = Path.of("src/main/resources/de/rpgframework/shadowrun6/data");
		List<String> problems = new java.util.ArrayList<>();
		int checked = 0;
		try (var files = Files.walk(dataRoot)) {
			for (Path file : files.filter(f -> f.toString().endsWith(".xml") && f.getParent().getFileName().toString().equals("data")).toList()) {
				String key = file.getFileName().toString().replace(".xml", "");
				Optional<CustomDataType<?>> type = CustomDataTypeRegistry.guessFromFileName(RULES, key);
				if (type.isEmpty())
					continue;
				// No explicit org.w3c.dom types: in Eclipse the test classpath also
				// carries that package in the unnamed module ("accessible from more than one module")
				String text = Files.readString(file, StandardCharsets.UTF_8);
				var doc = CustomDataXml.parse(text);
				for (var el : CustomDataXml.getEntries(doc)) {
					checked++;
					String problem = CustomDataEditing.checkAttributeValues(type.get().itemClass(), el);
					if (problem!=null)
						problems.add(dataRoot.relativize(file)+" "+el.getAttribute("id")+": "+problem);
				}
			}
		}
		assertTrue("Nothing checked", checked>1000);
		assertTrue(problems.size()+" problems, e.g.\n"+String.join("\n", problems.subList(0, Math.min(20, problems.size()))), problems.isEmpty());
	}

	//-------------------------------------------------------------------
	@Test
	public void qualitiesLoadBeforeAdeptPowers() {
		int quality = CustomDataTypeRegistry.getType(RULES, "quality").orElseThrow().loadOrder();
		int power   = CustomDataTypeRegistry.getType(RULES, "adeptpower").orElseThrow().loadOrder();
		int skill   = CustomDataTypeRegistry.getType(RULES, "skill").orElseThrow().loadOrder();
		assertTrue(quality < power);
		assertTrue("Skills are resolved while parsing", skill < quality);
	}

	//-------------------------------------------------------------------
	@Test
	public void legacyCustomDirectory() throws IOException {
		Path base = tmp.getRoot().toPath();
		write(base, "default/data/spells.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<spells>\n"
				+ "  <spell id=\"ford_fiasko\" cat=\"COMBAT\" range=\"LINE_OF_SIGHT\" type=\"PHYSICAL\" dur=\"INSTANTANEOUS\" drain=\"3\" dmg=\"STUN\" opposed=\"true\"/>\n"
				+ "  <spell id=\"acid_stream\" cat=\"COMBAT\" range=\"TOUCH\" type=\"MANA\" dur=\"INSTANTANEOUS\" drain=\"1\" dmg=\"STUN\" opposed=\"true\"/>\n"
				+ "</spells>");
		write(base, "default/i18n/default.properties", "spell.ford_fiasko=Ford Fiasko\nspell.ford_fiasko.page=1\nspell.ford_fiasko.desc=Test\n");

		SR6Spell official = Shadowrun6Core.getItem(SR6Spell.class, "acid_stream");
		assertNotNull(official);

		loaded = CustomDataLoader.loadAll(new FileCustomDataSetManager(base, RULES));
		assertEquals(1, loaded.size());
		CustomDataSetStatus status = loaded.get(0);
		assertTrue(status.toString(), status.getErrors().isEmpty());
		assertEquals(1, status.getItemCount());
		assertEquals(1, status.getConflicts().size());
		assertEquals("acid_stream", status.getConflicts().get(0).id());

		SR6Spell spell = Shadowrun6Core.getItem(SR6Spell.class, "ford_fiasko");
		assertNotNull(spell);
		assertEquals("Ford Fiasko", spell.getName(Locale.ENGLISH));
		assertTrue(spell.hasLicense(Locale.ENGLISH));
		assertSame(official, Shadowrun6Core.getItem(SR6Spell.class, "acid_stream"));
		assertFalse(official.getAssignedDataSets().stream().anyMatch(set -> set.isCustom()));
		assertTrue(Files.exists(base.resolve("default/dataset.properties")));

		CustomDataLoader.unload(status.getHandle());
		assertNull(Shadowrun6Core.getItem(SR6Spell.class, "ford_fiasko"));
		assertSame(official, Shadowrun6Core.getItem(SR6Spell.class, "acid_stream"));
		loaded = List.of();
	}

}
