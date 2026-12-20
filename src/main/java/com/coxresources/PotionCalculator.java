package com.coxresources;

import java.util.EnumMap;
import java.util.Map;
import lombok.Value;

/**
 * Works out what you still have to brew, and the ingredients for it, to end up with
 * the potions you want after counting what the raid drops.
 */
public final class PotionCalculator
{
	@Value
	public static class Plan
	{
		/** potions to brew yourself, including elder/twisted/kodai that go into overloads */
		Map<CoxPotion, Integer> brew;
		Map<Ingredient, Integer> ingredients;
	}

	private PotionCalculator()
	{
	}

	public static Plan plan(Map<CoxPotion, Integer> want, Map<CoxPotion, Integer> dropped)
	{
		Map<CoxPotion, Integer> brew = new EnumMap<>(CoxPotion.class);
		for (CoxPotion p : CoxPotion.values())
		{
			brew.put(p, Math.max(0, get(want, p) - get(dropped, p)));
		}

		// each overload brewed eats one elder, twisted and kodai; use spare dropped ones first
		int overloads = brew.get(CoxPotion.OVERLOAD);
		for (CoxPotion part : new CoxPotion[]{CoxPotion.ELDER, CoxPotion.TWISTED, CoxPotion.KODAI})
		{
			int spare = Math.max(0, get(dropped, part) - get(want, part));
			brew.merge(part, Math.max(0, overloads - spare), Integer::sum);
		}

		Map<Ingredient, Integer> ing = new EnumMap<>(Ingredient.class);
		for (CoxPotion p : CoxPotion.values())
		{
			int n = brew.get(p);
			if (n == 0)
			{
				continue;
			}
			ing.merge(p.getHerb(), n, Integer::sum);
			if (p.getSecondary() != null)
			{
				ing.merge(p.getSecondary(), n, Integer::sum);
				ing.merge(Ingredient.GOURD_VIAL, n, Integer::sum);
			}
		}
		return new Plan(brew, ing);
	}

	private static int get(Map<CoxPotion, Integer> m, CoxPotion p)
	{
		return m.getOrDefault(p, 0);
	}
}
