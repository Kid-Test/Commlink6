package de.rpgframework.shadowrun6.chargen.gen;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import de.rpgframework.MultiLanguageResourceBundle;
import de.rpgframework.genericrpg.Possible;
import de.rpgframework.genericrpg.SetItem;
import de.rpgframework.genericrpg.ToDoElement;
import de.rpgframework.genericrpg.ToDoElement.Severity;
import de.rpgframework.genericrpg.chargen.OperationResult;
import de.rpgframework.genericrpg.data.Choice;
import de.rpgframework.genericrpg.data.ChoiceOption;
import de.rpgframework.genericrpg.data.ComplexDataItem;
import de.rpgframework.genericrpg.data.DataItem;
import de.rpgframework.genericrpg.data.Decision;
import de.rpgframework.genericrpg.modification.Modification;
import de.rpgframework.shadowrun.Quality;
import de.rpgframework.shadowrun.Quality.QualityType;
import de.rpgframework.shadowrun.QualityValue;
import de.rpgframework.shadowrun.chargen.charctrl.IQualityController;
import de.rpgframework.shadowrun.chargen.charctrl.IRejectReasons;
import de.rpgframework.shadowrun.chargen.gen.QualityGenerator;
import de.rpgframework.shadowrun6.SR6Quality;
import de.rpgframework.shadowrun6.Shadowrun6Character;
import de.rpgframework.shadowrun6.Shadowrun6Core;
import de.rpgframework.shadowrun6.Shadowrun6Rules;
import de.rpgframework.shadowrun6.Shadowrun6Tools;
import de.rpgframework.shadowrun6.chargen.charctrl.SR6CharacterGenerator;
import de.rpgframework.shadowrun6.chargen.charctrl.SR6RejectReasons;
import de.rpgframework.shadowrun6.items.SR6ItemEnhancement;
import de.rpgframework.shadowrun6.modifications.ShadowrunReference;
import de.rpgframework.shadowrun6.proc.ApplyModificationsGeneric;

/**
 * @author prelle
 *
 */
public class CommonQualityGenerator extends QualityGenerator<Shadowrun6Character> implements IQualityController {

	protected final static Logger logger = System.getLogger(CommonQualityGenerator.class.getPackageName()+".quality");

	public final static MultiLanguageResourceBundle RES = SR6CharacterGenerator.RES;

	private int numberOfQualities;

	//-------------------------------------------------------------------
	public CommonQualityGenerator(SR6CharacterGenerator parent) {
		super(parent);
	}

	//-------------------------------------------------------------------
	public int getNumberOfQualities() { return numberOfQualities; }


	//-------------------------------------------------------------------
	private int getMaximumQualities() {
		if ("lifepath".equals(parent.getId()))
			return parent.getRuleController().getRuleValueAsInteger(Shadowrun6Rules.CHARGEN_LIFEPATH_MAX_QUALITIES);
		return 6;
	}

	//-------------------------------------------------------------------
	private int getNegativeQualityKarmaCap() {
		if ("lifepath".equals(parent.getId()))
			return parent.getRuleController().getRuleValueAsInteger(Shadowrun6Rules.CHARGEN_LIFEPATH_NEGATIVE_KARMA_CAP);
		return 20;
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.chargen.NumericalDataItemController#canBeIncreased(de.rpgframework.genericrpg.data.ComplexDataItemValue)
	 */
	@Override
	public Possible canBeIncreased(QualityValue value) {
		Possible poss = super.canBeIncreased(value);
		if (!poss.get())
			return poss;

		// For previously not user-selected qualities, ensure limit is not reached yet
		int maxQualities = getMaximumQualities();
		if (value.getDistributed()==0 && numberOfQualities>=maxQualities) {
			// Already 6 qualities
			return new Possible(Severity.STOPPER, SR6RejectReasons.RES, SR6RejectReasons.IMPOSS_QUALITY_ALREADY_6, maxQualities);
		}

		return Possible.TRUE;
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.chargen.ComplexDataItemController#getChoicesToDecide(de.rpgframework.genericrpg.data.ComplexDataItem)
	 */
	@Override
	public List<Choice> getChoicesToDecide(Quality value) {
		return new ArrayList<Choice>( value.getChoices() );
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.chargen.ComplexDataItemController#canBeSelected(de.rpgframework.genericrpg.data.ComplexDataItem, de.rpgframework.genericrpg.data.Decision[])
	 */
	@Override
	public Possible canBeSelected(Quality value, Decision... decisions) {
		Possible poss = super.canBeSelected(value, decisions);
		if (!poss.get())
			return poss;
		poss = Shadowrun6Tools.checkDecisionsAndRequirements(parent.getModel(), value, decisions);
//		// Check if all requirements are met
//		List<Requirement> notMet = new ArrayList<>();
//		for (Requirement req : value.getRequirements()) {
//			try {
//				if (!Shadowrun6Tools.isRequirementMet(model, value, req, decisions)) {
//					notMet.add(req);
//				}
//			} catch (Exception e) {
//				logger.log(Level.ERROR, "Error in quality "+value.getId(),e);
//				e.printStackTrace();
//				System.exit(1);
//			}
//		}
//		if (notMet.size()>0) {
//			return new Possible(notMet, (r) -> Shadowrun6Tools.getRequirementString(r, Locale.getDefault()));
//		}
		if (!poss.get())
			return poss;


		int karma = value.getKarmaCost();
		List<Choice> requiredChoices = new ArrayList<>(value.getChoices());
		for (Decision dec : decisions) {
			logger.log(Level.INFO, "Decision "+dec);
			if (dec==null) continue;
			Choice choice = value.getChoice( dec.getChoiceUUID() );
			// If we found
			if (choice!=null) requiredChoices.remove(choice);
			if (choice!=null && choice.getChooseFrom()==ShadowrunReference.SUBSELECT) {
				ChoiceOption subOpt = choice.getSubOption(dec.getValue());
				if (subOpt!=null) {
					karma += subOpt.getCost();
				} else {
					logger.log(Level.ERROR, "Unknown choice ''{0}'' for choice {1}", dec.getValue(), dec.getChoiceUUID());
				}
			}
		}

		if (value.isPositive() && karma>model.getKarmaFree()) {
			return new Possible(Severity.WARNING, IRejectReasons.RES, IRejectReasons.IMPOSS_NOT_ENOUGH_KARMA, karma);
		}
		int negativeKarmaCap = getNegativeQualityKarmaCap();
		if (!value.isPositive() && (karmaGain+karma)>negativeKarmaCap) {
			return new Possible(Severity.WARNING, IRejectReasons.RES, IRejectReasons.IMPOSS_QUALITY_KARMAGAIN, karma);
		}
		if (value.getType()==QualityType.METAGENIC && (karmaSURGE+Math.abs(karma))>30) {
			return new Possible(Severity.WARNING, IRejectReasons.RES, IRejectReasons.IMPOSS_QUALITY_KARMASURGE, karmaSURGE);
		}

		/* If a quality resolves to a ComplexDataItem, check for choices there too */
		for (Decision dec : decisions) {
			if (dec==null) continue;
			Choice choice = value.getChoice( dec.getChoiceUUID() );
			if (choice==null) continue;
			switch ( (ShadowrunReference)choice.getChooseFrom()) {
			case CONTACT:
			case SUBSELECT:
			case TEXT:
				continue;
			}
			Object item = choice.getChooseFrom().resolve(dec.getValue());
			if (item instanceof ComplexDataItem) {
				outer:
				for (Choice tmpC : ((ComplexDataItem)item).getChoices()) {
					for (Decision dec2 : decisions) {
						if (dec2.getChoiceUUID().equals(tmpC.getUUID())) {
							continue outer;
						}
					}
					requiredChoices.add(tmpC);
				}
			}
		}

		// If there are decisions open, don't allow selection
		if (!requiredChoices.isEmpty()) {
			// Convert open decisions into names or at least identifiers
			List<String> names = new ArrayList<>();
			requiredChoices.forEach(c -> names.add(
					(c.getChooseFrom()==ShadowrunReference.SUBSELECT)?value.getChoiceName(c, Locale.getDefault()):String.valueOf(c.getChooseFrom())));
			return new Possible(Severity.WARNING, IRejectReasons.RES, IRejectReasons.IMPOSS_MISSING_DECISIONS,names);
		}

		// Is Karma gain >20 and there is no chance to prevent gaining to much Karma
		int cost = value.getKarmaCost();
		if (!value.isPositive() && ((karmaGain+cost)>negativeKarmaCap) && numberOfQualities>4)
			return new Possible(Severity.STOPPER, SR6RejectReasons.RES, SR6RejectReasons.IMPOSS_QUALITY_KARMAGAIN);

		// No more than 6 user-selected qualities
		int maxQualities = getMaximumQualities();
		if (numberOfQualities>=maxQualities) {
			// Already 6 qualities
			return new Possible(Severity.STOPPER, SR6RejectReasons.RES, SR6RejectReasons.IMPOSS_QUALITY_ALREADY_6, maxQualities);
		}

		return Possible.TRUE;
	}

//	//-------------------------------------------------------------------
//	/**
//	 * @see de.rpgframework.genericrpg.chargen.ComplexDataItemController#select(de.rpgframework.genericrpg.data.ComplexDataItem, de.rpgframework.genericrpg.data.Decision[])
//	 */
//	@Override
//	public OperationResult<QualityValue> select(Quality value, Decision... decisions) {
//		if (logger.isLoggable(Level.TRACE)) logger.log(Level.TRACE, "ENTER select");
//
//		try {
//			Possible possible = canBeSelected(value, decisions);
//			if (!possible.get()) {
//				logger.log(Level.WARNING, "User tries to select {0} but that is not possible because of {1}", value, possible.getI18NKey());
//				return new OperationResult<>(possible);
//			}
//			if (possible.getMostSevere()!=null && possible.getMostSevere().getSeverity()!=Severity.INFO) {
//				possible.setState(State.IMPOSSIBLE);
//				logger.log(Level.WARNING, "User tries to select {0} but that is not possible because of {1}", value, possible.getI18NKey());
//				return new OperationResult<>(possible);
//			}
//
//			return super.select(value, decisions);
//		} finally {
//			if (logger.isLoggable(Level.TRACE)) logger.log(Level.TRACE, "LEAVE select");
//		}
//	}

	//-------------------------------------------------------------------
	protected void calculateKarmaSURGE() {
		karmaSURGE = 0;
		for (QualityValue val : model.getQualities()) {
			if (val==null) continue;
			if (val.isAutoAdded())
				continue;
			Quality item = val.getResolved();
			if (item.getType()!=QualityType.METAGENIC)
				continue;
			karmaSURGE += val.getKarmaCost();
		}
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.chargen.ComplexDataItemController#select(de.rpgframework.genericrpg.data.ComplexDataItem,
	 *      de.rpgframework.genericrpg.data.Decision[])
	 */
	@Override
	public OperationResult<QualityValue> select(Quality value, Decision... decisions) {
		OperationResult<QualityValue> result = super.select(value, decisions);
		if (result.wasSuccessful()) {
			Shadowrun6Tools.recordEssenceChange(model, value);
			parent.runProcessors();
		}
		return result;
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.chargen.ComplexDataItemController#deselect(de.rpgframework.genericrpg.data.DataItemValue)
	 */
	@Override
	public boolean deselect(QualityValue value) {
		boolean success = super.deselect(value);
		if (success) {
			Shadowrun6Tools.removeEssenceChange(model, value.getResolved(), RemoveMode.UNDO);
			parent.runProcessors();
		}
		return success;
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.character.ProcessingStep#process(java.util.List)
	 */
	@Override
	public List<Modification> process(List<Modification> previous) {
		if (logger.isLoggable(Level.TRACE)) logger.log(Level.TRACE, "ENTER process");
		List<Modification> unprocessed = new ArrayList<>();

		try {
			karmaGain = 0;
			karmaSURGE = 0;
			// Reset
			todos.clear();
			numberOfQualities=0;
			CommonSR6GeneratorSettings settings = parent.getModel().getCharGenSettings(CommonSR6GeneratorSettings.class);
			settings.setKarmaForNegativeQualities(0);
//			reset();

			// Walk modifications for creation points
			for (Modification tmp : previous) {
				if (tmp.getReferenceType()==ShadowrunReference.QUALITY) {
					logger.log(Level.INFO, "Consume "+tmp);
					ApplyModificationsGeneric.applyModification(model, tmp);
				} else {
					unprocessed.add(tmp);
				}
			}

			// Pay Karma for SURGE collective
			if (model.getSurgeCollective()!=null) {
				SetItem collective = model.getSurgeCollective().getResolved();
				int cost = collective.getCost();
				logger.log(Level.INFO, "Pay {0} Karma for SURGE collective ''{1}''", cost, collective.getId());
				model.setKarmaFree(model.getKarmaFree() - cost);
			}

			// Pay or grant Karma for qualities
			for (QualityValue val : model.getQualities()) {
				Quality item = val.getModifyable();
				int cost = getKarmaCost(val);
				// Don't pay auto-added qualities or quality levels
				logger.log(Level.DEBUG, "Quality {0} level={1}  auto={2}  distr={3}", item.getId(), item.hasLevel(),  val.isAutoAdded(), val.getDistributed());
				if (cost != 0) {
					if (item.isPositive()) {
						if (item.hasLevel()) {
							logger.log(Level.INFO, "Pay {0} Karma for ''{1}'' on level {2}", cost, item.getId(), val.getDistributed());
						} else {
							logger.log(Level.INFO, "Pay {0} Karma for ''{1}''", cost, item.getId());
						}
						model.setKarmaFree(model.getKarmaFree() - cost);
						karmaGain -= cost;
					} else {
						logger.log(Level.INFO, "Get {0} Karma for ''{1}''  (previous {2})", cost, item.getId(), model.getKarmaFree());
						model.setKarmaFree(model.getKarmaFree() + cost);
						karmaGain += cost;
						settings.setKarmaForNegativeQualities( settings.getKarmaForNegativeQualities() + cost );
					}
				}

				if (val.isAutoAdded()) {
					if (val.getDistributed()>0) {
						numberOfQualities++;
					}
				} else
					numberOfQualities++;

				calculateKarmaSURGE();
				// Done in GetModificationsFromQualities
			}

			// Error conditions
			int negativeKarmaCap = getNegativeQualityKarmaCap();
			int maxQualities = getMaximumQualities();
			if (karmaGain>negativeKarmaCap) {
				todos.add(new ToDoElement(Severity.STOPPER, SR6RejectReasons.RES, SR6RejectReasons.TODO_QUALITY_KARMAGAIN, negativeKarmaCap));
				logger.log(Level.WARNING, "Gained more than {0} Karma ({1})", negativeKarmaCap, karmaGain);
			}
			if (karmaSURGE>30) {
				todos.add(new ToDoElement(Severity.STOPPER, SR6RejectReasons.RES, SR6RejectReasons.TODO_QUALITY_KARMASURGE));
				logger.log(Level.WARNING, "Spent more than 30 Karma ({0}) on SURGE", karmaSURGE);
			}
			if (numberOfQualities>maxQualities) {
				todos.add(new ToDoElement(Severity.STOPPER, SR6RejectReasons.RES, SR6RejectReasons.TODO_QUALITY_TOO_MANY, maxQualities));
				logger.log(Level.WARNING, "Added more than {0} qualities ({1})", maxQualities, numberOfQualities);
			}


			return unprocessed;
		} finally {
			if (logger.isLoggable(Level.TRACE)) logger.log(Level.TRACE, "LEAVE process");
		}
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.chargen.ComplexDataItemController#getAvailable()
	 */
	@Override
	public List<Quality> getAvailable() {
		return Shadowrun6Core.getItemList(SR6Quality.class).stream()
				.filter(p -> parent.showDataItem(p))
				.filter(p -> p.isFreeSelectable())
				.filter(p -> !model.hasQuality(p.getId()) || p.isMulti())
				.collect(DataItem.toListPreferringLocale());
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.chargen.ComplexDataItemController#getSelected()
	 */
	@Override
	public List<QualityValue> getSelected() {
		return model.getQualities();
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.chargen.ComplexDataItemController#getSelectionCost(de.rpgframework.genericrpg.data.DataItem)
	 */
	@Override
	public float getSelectionCost(Quality data, Decision... decisions) {
		if (data.getId().equals("ambidextrous") && ((Shadowrun6Character)getModel()).hasQuality("shiva_arms")) {
			QualityValue qVal = ((Shadowrun6Character)getModel()).getQuality("shiva_arms");
			return data.getKarmaCost() * (qVal.getModifiedValue()+1);
		}
		return data.getKarmaCost();
	}
	public int getKarmaCost(QualityValue val) {
		Quality data = val.getResolved();
		if (data.getId().equals("ambidextrous") && ((Shadowrun6Character)getModel()).hasQuality("shiva_arms")) {
			QualityValue qVal = ((Shadowrun6Character)getModel()).getQuality("shiva_arms");
			return data.getKarmaCost() * (qVal.getModifiedValue()+1);
		}
		return val.getKarmaCost();
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.chargen.ComplexDataItemController#getSelectionCostString(de.rpgframework.genericrpg.data.DataItem)
	 */
	@Override
	public String getSelectionCostString(Quality data) {
		return String.valueOf((int)getSelectionCost(data));
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.NumericalValueController#increase(de.rpgframework.genericrpg.NumericalValue)
	 */
	@Override
	public OperationResult<QualityValue> increase(QualityValue value) {
		logger.log(Level.TRACE, "ENTER increase({0})", value);
		try {
			Possible poss = canBeIncreased(value);
			if (!poss.get()) {
				logger.log(Level.ERROR, "Tried to increase {0} which is not allowed: {1}", value, poss.toString());
				return new OperationResult<QualityValue>(poss);
			}

			value.setDistributed(value.getDistributed()+1);
			logger.log(Level.INFO, "increased quality ''{0}'' to {1}", value.getModifyable().getId(), value.getDistributed());

			// TODO: Record essence change for difference
			Shadowrun6Tools.recordEssenceChange(model, value.getResolved());
			
			parent.runProcessors();

			return new OperationResult<QualityValue>(value);
		} finally {
			logger.log(Level.TRACE, "LEAVE increase({0})", value);
		}
	}

	//-------------------------------------------------------------------
	/**
	 * @see de.rpgframework.genericrpg.NumericalValueController#decrease(de.rpgframework.genericrpg.NumericalValue)
	 */
	@Override
	public OperationResult<QualityValue> decrease(QualityValue value) {
		logger.log(Level.TRACE, "ENTER decrease({0})", value);
		try {
			Possible poss = canBeDecreased(value);
			if (!poss.get()) {
				logger.log(Level.ERROR, "Tried to decrease {0} which is not allowed: {1}", value, poss.toString());
				return new OperationResult<QualityValue>(poss);
			}

			value.setDistributed(value.getDistributed()-1);
			logger.log(Level.INFO, "decreased quality '{0}' to {1}", value.getModifyable().getId(), value.getDistributed());

			// TODO: Undo essence change for difference
			Shadowrun6Tools.removeEssenceChange(model, value.getResolved(), RemoveMode.UNDO);

			parent.runProcessors();

			return new OperationResult<QualityValue>(value);
		} finally {
			logger.log(Level.TRACE, "LEAVE decrease({0})", value);
		}
	}

	//-------------------------------------------------------------------
	@Override
	public Possible areRequirementsMet(Quality value, Decision... decisions) {
		return Shadowrun6Tools.areRequirementsMet( (Shadowrun6Character)getModel(), value, decisions);
	}

}
