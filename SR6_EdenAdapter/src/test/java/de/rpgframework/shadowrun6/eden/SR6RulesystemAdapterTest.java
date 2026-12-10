package de.rpgframework.shadowrun6.eden;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.BeforeClass;
import org.junit.Test;

import de.rpgframework.eden.rules.spi.CharacterInput;
import de.rpgframework.eden.rules.spi.ExportResult;
import de.rpgframework.eden.rules.spi.ParsedCharacterSummary;
import de.rpgframework.eden.rules.spi.RenderContext;

public class SR6RulesystemAdapterTest {

	private static SR6RulesystemAdapter adapter;

	@BeforeClass
	public static void init() {
		adapter = new SR6RulesystemAdapter();
		adapter.initialize();
	}

	@Test
	public void parsesAndExportsFoundryAndJson() throws Exception {
		Path sampleXml = Path.of("../SR6_Export_JSON/src/test/resources/testdata/StreetSam.xml");
		byte[] xml = Files.readAllBytes(sampleXml);
		CharacterInput input = new CharacterInput(
				UUID.randomUUID(), "SHADOWRUN6", "StreetSam", xml, null, null, Map.of());
		RenderContext ctx = new RenderContext(Locale.GERMAN, Set.of("SHADOWRUN6/CORE/de"), Set.of(), Map.of());

		ParsedCharacterSummary summary = adapter.parseSummary(input, ctx);
		assertEquals("SHADOWRUN6", summary.rulesystem());
		assertNotNull(summary.name());
		assertFalse(summary.keyStats().isEmpty());
		assertFalse(summary.sections().isEmpty());

		ExportResult pdf = adapter.renderExport(input, "standard", ctx);
		assertEquals("application/pdf", pdf.contentType());
		assertEquals("%PDF-", new String(pdf.data(), 0, 5, StandardCharsets.US_ASCII));
		assertTrue(pdf.data().length > 2000);

		ExportResult foundry = adapter.renderExport(input, "foundry", ctx);
		String foundryJson = new String(foundry.data(), StandardCharsets.UTF_8);
		assertTrue(foundryJson.startsWith("{"));
		assertTrue(foundryJson.length() > 100);

		ExportResult json = adapter.renderExport(input, "json", ctx);
		String genericJson = new String(json.data(), StandardCharsets.UTF_8);
		assertTrue(genericJson.startsWith("{"));
		assertTrue(genericJson.length() > 100);
	}

}
