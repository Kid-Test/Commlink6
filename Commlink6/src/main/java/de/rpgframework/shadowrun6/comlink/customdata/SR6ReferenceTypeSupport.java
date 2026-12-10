package de.rpgframework.shadowrun6.comlink.customdata;

import java.lang.reflect.Method;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import de.rpgframework.genericrpg.data.DataItem;
import de.rpgframework.genericrpg.data.GenericCore;
import de.rpgframework.jfx.customdata.ReferenceTypeSupport;
import de.rpgframework.shadowrun.ShadowrunAttribute;
import de.rpgframework.shadowrun6.modifications.ShadowrunReference;

/**
 * Names and selectable values of the SR6 reference types
 * ({@link ShadowrunReference}) for the custom data building blocks.
 *
 * @author prelle
 */
public class SR6ReferenceTypeSupport implements ReferenceTypeSupport {

	//-------------------------------------------------------------------
	@Override
	public String getName(String type, Locale locale) {
		try {
			return ResourceBundle.getBundle(getClass().getPackageName()+".SR6CustomData", locale, getClass().getModule())
					.getString("reftype."+type);
		} catch (MissingResourceException e) {
			return type;
		}
	}

	//-------------------------------------------------------------------
	@Override
	public List<Option> getValues(String type, Locale locale) {
		ShadowrunReference ref;
		try {
			ref = ShadowrunReference.valueOf(type);
		} catch (IllegalArgumentException e) {
			return List.of();
		}
		List<Option> ret = new ArrayList<>();
		if (ref==ShadowrunReference.ATTRIBUTE) {
			for (ShadowrunAttribute attr : ShadowrunAttribute.primaryValues())
				ret.add(new Option(attr.name(), attr.getName(locale)));
			return ret;
		}
		if (ref.getTypeClass()!=null) {
			for (DataItem item : GenericCore.getItemList(ref.getTypeClass()))
				ret.add(new Option(item.getId(), item.getName(locale)));
		} else if (ref.getEnumType()!=null) {
			for (Enum<?> value : ref.getEnumType().getEnumConstants())
				ret.add(new Option(value.name(), enumName(value, locale)));
		}
		Collator coll = Collator.getInstance(locale);
		ret.sort(Comparator.comparing(Option::name, coll));
		return ret;
	}

	//-------------------------------------------------------------------
	/** Most SR6 enums have getName(Locale) or getName() */
	private static String enumName(Enum<?> value, Locale locale) {
		try {
			Method m = value.getClass().getMethod("getName", Locale.class);
			Object name = m.invoke(value, locale);
			if (name!=null) return name.toString();
		} catch (ReflectiveOperationException | RuntimeException e) {
			// Try the next
		}
		try {
			Method m = value.getClass().getMethod("getName");
			Object name = m.invoke(value);
			if (name!=null) return name.toString();
		} catch (ReflectiveOperationException | RuntimeException e) {
			// Use the constant
		}
		return value.name();
	}

}
