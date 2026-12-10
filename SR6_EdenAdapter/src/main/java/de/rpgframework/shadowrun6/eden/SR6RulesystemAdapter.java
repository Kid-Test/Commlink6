package de.rpgframework.shadowrun6.eden;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.prelle.shadowrun6.export.beginner.ShadowrunBeginnerCharacterSheet;
import org.prelle.shadowrun6.export.compact.ShadowrunCompactCharacterSheet;
import org.prelle.shadowrun6.export.dndlike.ShadowrunDnDlikeCharacterSheet;
import org.prelle.shadowrun6.export.standard.PrintScheme;
import org.prelle.shadowrun6.export.standard.Shadowrun6CharacterPrintSheet;
import org.prelle.shadowrun6.export.standard.StandardPDFConfiguration;

import de.rpgframework.eden.rules.spi.CharacterInput;
import de.rpgframework.eden.rules.spi.ExportFormat;
import de.rpgframework.eden.rules.spi.ExportOptionDescriptor;
import de.rpgframework.eden.rules.spi.ExportOptionDescriptor.OptionType;
import de.rpgframework.eden.rules.spi.ExportResult;
import de.rpgframework.eden.rules.spi.ExportTemplateDescriptor;
import de.rpgframework.eden.rules.spi.ParsedCharacterSummary;
import de.rpgframework.eden.rules.spi.ParsedCharacterSummary.CharacterEntry;
import de.rpgframework.eden.rules.spi.ParsedCharacterSummary.CharacterSection;
import de.rpgframework.eden.rules.spi.RenderContext;
import de.rpgframework.eden.rules.spi.RulesAdapterException;
import de.rpgframework.eden.rules.spi.RulesystemAdapter;
import de.rpgframework.genericrpg.LicenseManager;
import de.rpgframework.genericrpg.data.AttributeValue;
import de.rpgframework.shadowrun.ShadowrunAttribute;
import de.rpgframework.shadowrun6.SR6SkillValue;
import de.rpgframework.shadowrun6.Shadowrun6Character;
import de.rpgframework.shadowrun6.Shadowrun6Core;
import de.rpgframework.shadowrun6.Shadowrun6Tools;
import de.rpgframework.shadowrun6.data.Shadowrun6DataPlugin;
import de.rpgframework.shadowrun6.export.fvtt.SR6FoundryExportPlugin;
import de.rpgframework.shadowrun6.export.json.SR6JSONExportPlugin;

/**
 * EdenServer v2 {@link RulesystemAdapter} plugin for Shadowrun 6th Edition.
 * Provides headless PDF (Standard, Compact, Beginner, D&amp;D-like), Foundry VTT,
 * and JSON exports.
 */
public final class SR6RulesystemAdapter implements RulesystemAdapter {

	private static final Logger LOGGER = System.getLogger(SR6RulesystemAdapter.class.getPackageName());

	private final AtomicBoolean initialized = new AtomicBoolean(false);

	// ---
	@Override
	public String getSystem() {
		return "SHADOWRUN6";
	}

	// ---
	@Override
	public void initialize() {
		if (initialized.compareAndSet(false, true)) {
			LOGGER.log(Level.INFO, "Initializing Shadowrun 6 rule data for EdenServer...");
			new Shadowrun6DataPlugin().init();
			StandardPDFConfiguration.OPTION_EMPTY_DOCUMENT.set(false);
		}
	}

	// ---
	@Override
	public List<ExportTemplateDescriptor> getExportTemplates(Locale locale) {
		boolean de = locale != null && "de".equalsIgnoreCase(locale.getLanguage());
		return List.of(
				new ExportTemplateDescriptor(
						"standard",
						ExportFormat.PDF,
						de ? "Standard-Bogen" : "Standard Sheet",
						de ? "Standard-PDF-Charakterbogen für Shadowrun 6" : "Standard Shadowrun 6 PDF character sheet",
						ExportFormat.PDF.contentType(),
						".pdf",
						null,
						true,
						List.of(new ExportOptionDescriptor(
								"color",
								de ? "Farbschema" : "Color Scheme",
								OptionType.CHOICE,
								"pink",
								List.of("pink", "dark_pink", "blue", "green", "grey")))),
				new ExportTemplateDescriptor(
						"compact",
						ExportFormat.PDF,
						de ? "Kompakt-Bogen" : "Compact Sheet",
						de ? "Kompakter PDF-Charakterbogen" : "Compact PDF character sheet",
						ExportFormat.PDF.contentType(),
						".pdf",
						null,
						true,
						List.of()),
				new ExportTemplateDescriptor(
						"beginner",
						ExportFormat.PDF,
						de ? "Einsteiger-Bogen" : "Beginner Sheet",
						de ? "Übersichtlicher Einsteiger-PDF-Bogen" : "Beginner-friendly PDF sheet",
						ExportFormat.PDF.contentType(),
						".pdf",
						null,
						true,
						List.of()),
				new ExportTemplateDescriptor(
						"dndlike",
						ExportFormat.PDF,
						de ? "D&D-Stil-Bogen" : "D&D-Style Sheet",
						de ? "PDF-Bogen im D&D-Layout" : "D&D-style PDF layout",
						ExportFormat.PDF.contentType(),
						".pdf",
						null,
						true,
						List.of()),
				new ExportTemplateDescriptor(
						"foundry",
						ExportFormat.FOUNDRY,
						"Foundry VTT",
						de ? "Foundry VTT Actor-Export (JSON)" : "Foundry VTT Actor Export (JSON)",
						ExportFormat.FOUNDRY.contentType(),
						".json",
						null,
						true,
						List.of()),
				new ExportTemplateDescriptor(
						"json",
						ExportFormat.JSON,
						de ? "JSON / Roll20" : "Generic JSON / Roll20",
						de ? "Strukturierter JSON-Export (z. B. für Roll20 & Tools)" : "Structured JSON export (Roll20 & tools)",
						ExportFormat.JSON.contentType(),
						".json",
						null,
						true,
						List.of()));
	}

	// ---
	@Override
	public ParsedCharacterSummary parseSummary(CharacterInput input, RenderContext context) {
		return LicenseManager.callWithUserLicenses(context.licensedDatasets(), () -> {
			Shadowrun6Character model = decodeAndRecalculate(input, context.locale());
			Locale loc = context.locale();
			boolean de = "de".equalsIgnoreCase(loc.getLanguage());

			String metatype = model.getMetatype() != null ? model.getMetatype().getName(loc) : null;
			String archetype = model.getMagicOrResonanceType() != null
					? model.getMagicOrResonanceType().getName(loc)
					: null;

			NumberFormat nf = NumberFormat.getIntegerInstance(loc);
			Map<String, String> keyStats = new LinkedHashMap<>();
			if (metatype != null && !metatype.isBlank()) {
				keyStats.put(de ? "Metatyp" : "Metatype", metatype);
			}
			if (archetype != null && !archetype.isBlank()) {
				keyStats.put(de ? "Erwacht/Emergent" : "Awakened/Emerged", archetype);
			}
			keyStats.put("Karma", model.getKarmaFree() + " / " + (model.getKarmaFree() + model.getKarmaInvested()));
			keyStats.put("Nuyen", nf.format(model.getNuyen()) + " ¥");

			AttributeValue<ShadowrunAttribute> ess = model.getAttribute(ShadowrunAttribute.ESSENCE);
			if (ess != null) {
				double essVal = ess.getModifiedValue() / 1000.0;
				keyStats.put(de ? "Essenz" : "Essence", String.format(loc, "%.2f", essVal));
			}

			List<CharacterEntry> attrEntries = new ArrayList<>();
			for (ShadowrunAttribute attr : ShadowrunAttribute.primaryAndSpecialValues()) {
				AttributeValue<ShadowrunAttribute> val = model.getAttribute(attr);
				if (val == null) {
					continue;
				}
				if ((attr == ShadowrunAttribute.MAGIC || attr == ShadowrunAttribute.RESONANCE)
						&& val.getModifiedValue() <= 0) {
					continue;
				}
				String detail = val.getModifiedValue() != val.getDistributed()
						? (de ? "Basis " : "Base ") + val.getDistributed()
						: null;
				attrEntries.add(new CharacterEntry(
						attr.getName(loc) + " (" + attr.getShortName(loc) + ")",
						String.valueOf(val.getModifiedValue()),
						detail));
			}

			List<CharacterEntry> skillEntries = model.getSkillValues().stream()
					.filter(sv -> sv.getSkill() != null && sv.getModifiedValue() > 0)
					.sorted(Comparator.comparingInt((SR6SkillValue sv) -> sv.getModifiedValue()).reversed()
							.thenComparing(sv -> sv.getSkill().getName(loc)))
					.limit(15)
					.map(sv -> new CharacterEntry(
							sv.getSkill().getName(loc),
							String.valueOf(sv.getModifiedValue()),
							null))
					.toList();

			List<CharacterSection> sections = new ArrayList<>();
			if (!attrEntries.isEmpty()) {
				sections.add(new CharacterSection(de ? "Attribute" : "Attributes", attrEntries));
			}
			if (!skillEntries.isEmpty()) {
				sections.add(new CharacterSection(de ? "Top-Fertigkeiten" : "Top Skills", skillEntries));
			}

			return new ParsedCharacterSummary(
					getSystem(),
					model.getName() != null && !model.getName().isBlank() ? model.getName() : input.name(),
					model.getShortDescription(),
					metatype,
					archetype,
					keyStats,
					sections);
		});
	}

	// ---
	@Override
	public ExportResult renderExport(CharacterInput input, String templateId, RenderContext context) {
		String normId = templateId == null ? "" : templateId.trim().toLowerCase(Locale.ROOT);
		return LicenseManager.callWithUserLicenses(context.licensedDatasets(), () -> {
			Shadowrun6Character model = decodeAndRecalculate(input, context.locale());
			String baseName = safeFileBase(model.getName() != null ? model.getName() : input.name());
			try {
				return switch (normId) {
					case "standard", "pdf" -> {
						Shadowrun6CharacterPrintSheet.ColorScheme scheme = parseColorScheme(context.option("color", "pink"));
						byte[] pdf = new Shadowrun6CharacterPrintSheet().createPdf(model, scheme, new PrintScheme(true));
						yield new ExportResult(pdf, ExportFormat.PDF.contentType(), baseName + ".pdf");
					}
					case "compact" -> new ExportResult(
							new ShadowrunCompactCharacterSheet().createPdf(model),
							ExportFormat.PDF.contentType(),
							baseName + "_compact.pdf");
					case "beginner" -> new ExportResult(
							new ShadowrunBeginnerCharacterSheet().createPdf(model),
							ExportFormat.PDF.contentType(),
							baseName + "_beginner.pdf");
					case "dndlike" -> new ExportResult(
							new ShadowrunDnDlikeCharacterSheet().createPdf(model),
							ExportFormat.PDF.contentType(),
							baseName + "_dndlike.pdf");
					case "foundry" -> new ExportResult(
							new SR6FoundryExportPlugin().createExport(model),
							ExportFormat.FOUNDRY.contentType(),
							baseName + "_foundry.json");
					case "json" -> new ExportResult(
							new SR6JSONExportPlugin().createExport(model),
							ExportFormat.JSON.contentType(),
							baseName + ".json");
					default -> throw new RulesAdapterException(404, "EXPORT_TEMPLATE_NOT_FOUND",
							"Unknown Shadowrun 6 export template: " + templateId);
				};
			} catch (RulesAdapterException e) {
				throw e;
			} catch (Exception e) {
				throw new RulesAdapterException(500, "EXPORT_FAILED",
						"Shadowrun 6 Export \"" + templateId + "\" fehlgeschlagen: " + e.getMessage(), e);
			}
		});
	}

	// ---
	private static Shadowrun6CharacterPrintSheet.ColorScheme parseColorScheme(String raw) {
		if (raw == null || raw.isBlank()) {
			return Shadowrun6CharacterPrintSheet.ColorScheme.PINK;
		}
		return switch (raw.trim().toLowerCase(Locale.ROOT)) {
			case "blue" -> Shadowrun6CharacterPrintSheet.ColorScheme.BLUE;
			case "dark_pink", "darkpink" -> Shadowrun6CharacterPrintSheet.ColorScheme.DARK_PINK;
			case "green" -> Shadowrun6CharacterPrintSheet.ColorScheme.GREEN;
			case "grey", "gray" -> Shadowrun6CharacterPrintSheet.ColorScheme.GREY;
			default -> Shadowrun6CharacterPrintSheet.ColorScheme.PINK;
		};
	}

	// ---
	private Shadowrun6Character decodeAndRecalculate(CharacterInput input, Locale locale) {
		try {
			Shadowrun6Character model = Shadowrun6Core.decode(input.ruleSpecificXmlCopy());
			if (input.portraitImage() != null && input.portraitImage().length > 0) {
				model.setImage(input.portraitImageCopy());
			}
			Shadowrun6Tools.resolveChar(model);
			Shadowrun6Tools.runProcessors(model, locale);
			return model;
		} catch (Exception e) {
			throw new RulesAdapterException(422, "CHARACTER_PARSE_ERROR",
					"Shadowrun 6 Charakter konnte nicht geladen werden: " + e.getMessage(), e);
		}
	}

	// ---
	private static String safeFileBase(String raw) {
		if (raw == null || raw.isBlank()) {
			return "character";
		}
		String clean = raw.replaceAll("[^A-Za-z0-9._-]", "_").trim();
		return clean.isEmpty() ? "character" : clean;
	}

}
