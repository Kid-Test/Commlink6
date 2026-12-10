package de.rpgframework.shadowrun6.data;

import java.util.List;
import java.util.function.Predicate;

import de.rpgframework.core.RoleplayingSystem;
import de.rpgframework.genericrpg.SetItem;
import de.rpgframework.genericrpg.SetItemList;
import de.rpgframework.genericrpg.chargen.RuleInterpretation;
import de.rpgframework.genericrpg.chargen.RuleInterpretationList;
import de.rpgframework.genericrpg.data.CustomDataType;
import de.rpgframework.genericrpg.data.CustomDataTypeRegistry;
import de.rpgframework.shadowrun.AdeptPower;
import de.rpgframework.shadowrun.AdeptPowerList;
import de.rpgframework.shadowrun.ComplexForm;
import de.rpgframework.shadowrun.ComplexFormList;
import de.rpgframework.shadowrun.ContactType;
import de.rpgframework.shadowrun.ContactTypeList;
import de.rpgframework.shadowrun.CritterPower;
import de.rpgframework.shadowrun.CritterPowerList;
import de.rpgframework.shadowrun.DisciplineTechnique;
import de.rpgframework.shadowrun.Focus;
import de.rpgframework.shadowrun.FocusList;
import de.rpgframework.shadowrun.LifestyleQuality;
import de.rpgframework.shadowrun.LifestyleQualityList;
import de.rpgframework.shadowrun.MagicOrResonanceType;
import de.rpgframework.shadowrun.MagicOrResonanceTypeList;
import de.rpgframework.shadowrun.MentorSpirit;
import de.rpgframework.shadowrun.MentorSpiritList;
import de.rpgframework.shadowrun.MetamagicOrEchoList;
import de.rpgframework.shadowrun.Ritual;
import de.rpgframework.shadowrun.RitualFeature;
import de.rpgframework.shadowrun.RitualFeatureList;
import de.rpgframework.shadowrun.RitualList;
import de.rpgframework.shadowrun.SpellFeature;
import de.rpgframework.shadowrun.SpellFeatureList;
import de.rpgframework.shadowrun.Tradition;
import de.rpgframework.shadowrun.TraditionList;
import de.rpgframework.shadowrun6.ActionList;
import de.rpgframework.shadowrun6.DataStructure;
import de.rpgframework.shadowrun6.DataStructureList;
import de.rpgframework.shadowrun6.DrakeType;
import de.rpgframework.shadowrun6.DrakeTypeList;
import de.rpgframework.shadowrun6.LifepathModule;
import de.rpgframework.shadowrun6.LifepathModuleList;
import de.rpgframework.shadowrun6.MartialArts;
import de.rpgframework.shadowrun6.MartialArtsList;
import de.rpgframework.shadowrun6.MetaTypeList;
import de.rpgframework.shadowrun6.NPCList;
import de.rpgframework.shadowrun6.QualityList;
import de.rpgframework.shadowrun6.QualityPath;
import de.rpgframework.shadowrun6.QualityPathList;
import de.rpgframework.shadowrun6.SR6MetaType;
import de.rpgframework.shadowrun6.SR6NPC;
import de.rpgframework.shadowrun6.SR6Quality;
import de.rpgframework.shadowrun6.SR6Skill;
import de.rpgframework.shadowrun6.SR6Spell;
import de.rpgframework.shadowrun6.SR6SpellList;
import de.rpgframework.shadowrun6.Sense;
import de.rpgframework.shadowrun6.SenseList;
import de.rpgframework.shadowrun6.Shadowrun6Action;
import de.rpgframework.shadowrun6.SkillList;
import de.rpgframework.shadowrun6.Technique;
import de.rpgframework.shadowrun6.TechniqueList;
import de.rpgframework.shadowrun6.items.AmmunitionType;
import de.rpgframework.shadowrun6.items.AmmunitionTypeList;
import de.rpgframework.shadowrun6.items.ItemEnhancementList;
import de.rpgframework.shadowrun6.items.ItemTemplate;
import de.rpgframework.shadowrun6.items.ItemTemplateList;
import de.rpgframework.shadowrun6.items.SR6ItemEnhancement;
import de.rpgframework.shadowrun6.vehicle.ChassisType;
import de.rpgframework.shadowrun6.vehicle.ChassisTypeList;
import de.rpgframework.shadowrun6.vehicle.ConsoleType;
import de.rpgframework.shadowrun6.vehicle.ConsoleTypeList;
import de.rpgframework.shadowrun6.vehicle.DesignMod;
import de.rpgframework.shadowrun6.vehicle.DesignModList;
import de.rpgframework.shadowrun6.vehicle.DesignOption;
import de.rpgframework.shadowrun6.vehicle.DesignOptionList;
import de.rpgframework.shadowrun6.vehicle.Powertrain;
import de.rpgframework.shadowrun6.vehicle.PowertrainList;
import de.rpgframework.shadowrun6.vehicle.QualityFactor;
import de.rpgframework.shadowrun6.vehicle.QualityFactorList;

/**
 * The kinds of SR6 data users may provide as custom data.
 * <p>
 * The file name rules are those of the former <code>LoadCustomSR6DataStep</code> (Commlink 6),
 * in the same order, so hand-written custom data files keep being recognized:
 * the first type whose rule accepts a file name wins. Priority tables
 * (<code>priorities*.xml</code>) were never loadable as custom data and are not registered.
 * <p>
 * Load order: types that converters resolve while parsing (skills, magic/resonance types,
 * lifestyle qualities) come first; then roughly by the references found in the official data.
 * Within a custom dataset references are only resolved after all files have been loaded
 * (see CustomDataLoader), so the order matters less than for the official data.
 *
 * @author prelle
 */
public final class SR6CustomDataTypes {

	private static final RoleplayingSystem RULES = RoleplayingSystem.SHADOWRUN6;

	//-------------------------------------------------------------------
	private SR6CustomDataTypes() {
	}

	//-------------------------------------------------------------------
	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static void reg(String key, Class item, Class list, String fileName, int order, Predicate<String> matcher) {
		CustomDataTypeRegistry.register(RULES, new CustomDataType(key, item, list, fileName, order, matcher));
	}

	//-------------------------------------------------------------------
	private static Predicate<String> startsWith(String... prefixes) {
		List<String> list = List.of(prefixes);
		return name -> list.stream().anyMatch(name::startsWith);
	}

	//-------------------------------------------------------------------
	private static Predicate<String> contains(String... parts) {
		List<String> list = List.of(parts);
		return name -> list.stream().anyMatch(name::contains);
	}

	//-------------------------------------------------------------------
	/**
	 * Register all types. Calling it again does no harm.
	 */
	public static void register() {
		reg("gear"             , ItemTemplate.class        , ItemTemplateList.class        , "gear"            , 130,
				startsWith("gear", "packs", "item", "equipment").or(name -> name.equals("hello")));
		reg("action"           , Shadowrun6Action.class    , ActionList.class              , "actions"         ,  30, startsWith("actions"));
		reg("adeptpower"       , AdeptPower.class          , AdeptPowerList.class          , "adeptpowers"     ,  85, contains("adeptpower"));
		reg("ammunition_type"  , AmmunitionType.class      , AmmunitionTypeList.class      , "ammunition_types", 125, startsWith("ammunition_types"));
		reg("complexform"      , ComplexForm.class         , ComplexFormList.class         , "complexforms"    ,  60, startsWith("complex"));
		reg("npc"              , SR6NPC.class              , NPCList.class                 , "npcs"            , 150,
				startsWith("contacts", "critters", "npcs", "spirits", "sprites"));
		reg("critterpower"     , CritterPower.class        , CritterPowerList.class        , "critterpowers"   ,  65, startsWith("critterpower", "spritepower"));
		reg("metamagic"        , DisciplineTechnique.class , MetamagicOrEchoList.class     , "metamagics"      , 100,
				startsWith("echoes", "metamagic", "neuromorphism", "transhumanism", "dracogenesis"));
		reg("focus"            , Focus.class               , FocusList.class               , "foci"            , 110, startsWith("foci"));
		reg("enhancement"      , SR6ItemEnhancement.class  , ItemEnhancementList.class     , "enhancements"    , 120, contains("enhancement", "modification"));
		reg("lifestyle_quality", LifestyleQuality.class    , LifestyleQualityList.class    , "lifestyles"      ,  70, startsWith("lifestyles"));
		reg("magic_or_resonance", MagicOrResonanceType.class, MagicOrResonanceTypeList.class, "magicOrResonance",  20, startsWith("magicOrResonance"));
		reg("mentor_spirit"    , MentorSpirit.class        , MentorSpiritList.class        , "mentorspirits"   , 105, startsWith("mentor"));
		reg("metatype"         , SR6MetaType.class         , MetaTypeList.class            , "metatypes"       ,  90, startsWith("metatype"));
		reg("quality"          , SR6Quality.class          , QualityList.class             , "qualities"       ,  80, startsWith("qualities"));
		reg("ritualfeature"    , RitualFeature.class       , RitualFeatureList.class       , "ritualfeatures"  ,  50, startsWith("ritualfeatures"));
		reg("ritual"           , Ritual.class              , RitualList.class              , "rituals"         ,  55, startsWith("ritual"));
		reg("rule"             , RuleInterpretation.class  , RuleInterpretationList.class  , "rules"           ,   5, startsWith("rules"));
		reg("sense"            , Sense.class               , SenseList.class               , "senses"          ,  10, startsWith("senses"));
		reg("skill"            , SR6Skill.class            , SkillList.class               , "skills"          ,  15, startsWith("skills"));
		reg("spellfeature"     , SpellFeature.class        , SpellFeatureList.class        , "spellfeatures"   ,  40, startsWith("spellfeature"));
		reg("spell"            , SR6Spell.class            , SR6SpellList.class            , "spells"          ,  45, startsWith("spells"));
		reg("tradition"        , Tradition.class           , TraditionList.class           , "traditions"      ,  25, startsWith("tradition"));
		reg("technique"        , Technique.class           , TechniqueList.class           , "techniques"      , 140, startsWith("techniques"));
		reg("martialarts"      , MartialArts.class         , MartialArtsList.class         , "martialarts"     , 145, startsWith("martialarts"));
		reg("chassis_type"     , ChassisType.class         , ChassisTypeList.class         , "chassisTypes"    , 200, startsWith("chassisTypes"));
		reg("powertrain"       , Powertrain.class          , PowertrainList.class          , "powertrains"     , 201, startsWith("powertrains"));
		reg("console_type"     , ConsoleType.class         , ConsoleTypeList.class         , "consoleTypes"    , 202, startsWith("consoleTypes"));
		reg("design_option"    , DesignOption.class        , DesignOptionList.class        , "designOptions"   , 203, startsWith("designOptions"));
		reg("design_mod"       , DesignMod.class           , DesignModList.class           , "designMods"      , 204, startsWith("designMods"));
		reg("quality_factor"   , QualityFactor.class       , QualityFactorList.class       , "qualityFactors"  , 205, startsWith("qualityFactors"));
		reg("datastructure"    , DataStructure.class       , DataStructureList.class       , "datastructures"  ,  75, startsWith("datastructures"));
		reg("quality_path"     , QualityPath.class         , QualityPathList.class         , "quality_paths"   , 160, startsWith("quality_paths"));
		reg("contact_type"     , ContactType.class         , ContactTypeList.class         , "contact_types"   ,  35, startsWith("contact_types"));
		reg("collective"       , SetItem.class             , SetItemList.class             , "collectives"     , 170, startsWith("collectives"));
		reg("draketype"        , DrakeType.class           , DrakeTypeList.class           , "draketypes"      ,  95, startsWith("draketypes"));
		reg("lifepath"         , LifepathModule.class      , LifepathModuleList.class      , "lifepath"        , 180, startsWith("lifepath"));
	}

}
