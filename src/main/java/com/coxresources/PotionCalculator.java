package com.coxresources;

import java.util.EnumMap;
import java.util.Map;
import lombok.Value;

/**
 * Works out how many of each CoX potion a set of ingredients can make.
 */
public final class PotionCalculator
{
	@Value
	public static class Result
	{
		/** most of each potion you could make if you spent everything on it alone */
		Map<CoxPotion, Integer> maxAlone;
		/** overloads made first; the rest is what is left after them */
		int overloads;
		Map<Ingredient, Integer> leftover;
		/** most of each potion from the leftovers after the overloads */
		Map<CoxPotion, Integer> maxFromLeftover;
	}

	private PotionCalculator()
	{
	}

	public static Result calculate(Map<Ingredient, Integer> stock)
	{
		Map<CoxPotion, Integer> alone = maxEach(stock);

		int overloads = maxOverloads(stock);
		Map<Ingredient, Integer> left = new EnumMap<>(stock);
		if (overloads > 0)
		{
			left.merge(Ingredient.GOLPAR, -3 * overloads, Integer::sum);
			left.merge(Ingredient.STINKHORN, -overloads, Integer::sum);
			left.merge(Ingredient.CICELY, -overloads, Integer::sum);
			left.merge(Ingredient.ENDARKENED_JUICE, -overloads, Integer::sum);
			left.merge(Ingredient.NOXIFER, -overloads, Integer::sum);
			left.merge(Ingredient.GOURD_VIAL, -3 * overloads, Integer::sum);
		}

		return new Result(alone, overloads, left, maxEach(left));
	}

	static int maxOverloads(Map<Ingredient, Integer> s)
	{
		return Math.max(0, min(
			get(s, Ingredient.GOLPAR) / 3,
			get(s, Ingredient.GOURD_VIAL) / 3,
			get(s, Ingredient.STINKHORN),
			get(s, Ingredient.CICELY),
			get(s, Ingredient.ENDARKENED_JUICE),
			get(s, Ingredient.NOXIFER)));
	}

	private static Map<CoxPotion, Integer> maxEach(Map<Ingredient, Integer> s)
	{
		Map<CoxPotion, Integer> out = new EnumMap<>(CoxPotion.class);
		for (CoxPotion p : CoxPotion.values())
		{
			if (p == CoxPotion.OVERLOAD)
			{
				out.put(p, maxOverloads(s));
			}
			else
			{
				out.put(p, Math.max(0, min(get(s, p.getHerb()), get(s, p.getSecondary()), get(s, Ingredient.GOURD_VIAL))));
			}
		}
		return out;
	}

	private static int get(Map<Ingredient, Integer> s, Ingredient i)
	{
		return s.getOrDefault(i, 0);
	}

	private static int min(int... v)
	{
		int m = Integer.MAX_VALUE;
		for (int x : v)
		{
			m = Math.min(m, x);
		}
		return m;
	}
}
