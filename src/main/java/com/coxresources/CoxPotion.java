package com.coxresources;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Potions brewed inside the Chambers of Xeric. Every brew uses one gourd vial of water
 * and makes a 4-dose potion. The overload takes one elder, twisted and kodai potion
 * plus a noxifer instead.
 */
@Getter
@RequiredArgsConstructor
public enum CoxPotion
{
	ELDER("Elder", "Melee", Ingredient.GOLPAR, Ingredient.STINKHORN, 47, 59, 70),
	TWISTED("Twisted", "Ranged", Ingredient.GOLPAR, Ingredient.CICELY, 47, 59, 70),
	KODAI("Kodai", "Magic", Ingredient.GOLPAR, Ingredient.ENDARKENED_JUICE, 47, 59, 70),
	REVITALISATION("Revitalisation", "Restore", Ingredient.BUCHU, Ingredient.STINKHORN, 52, 65, 78),
	PRAYER_ENHANCE("Prayer enhance", "Prayer", Ingredient.BUCHU, Ingredient.CICELY, 52, 65, 78),
	XERICS_AID("Xeric's aid", "Healing", Ingredient.BUCHU, Ingredient.ENDARKENED_JUICE, 52, 65, 78),
	ANTIPOISON("Antipoison", "Antipoison", Ingredient.NOXIFER, Ingredient.CICELY, 60, 75, 90),
	OVERLOAD("Overload", "All combat", Ingredient.NOXIFER, null, 60, 75, 90);

	private final String displayName;
	private final String effect;
	private final Ingredient herb;
	/** null for the overload, which uses elder, twisted and kodai potions instead */
	private final Ingredient secondary;
	private final int levelMinus;
	private final int levelNormal;
	private final int levelPlus;

	/**
	 * @return the best tier the given Herblore level can brew, or null if none
	 */
	public PotionTier bestTier(int herbloreLevel)
	{
		if (herbloreLevel >= levelPlus)
		{
			return PotionTier.PLUS;
		}
		if (herbloreLevel >= levelNormal)
		{
			return PotionTier.NORMAL;
		}
		if (herbloreLevel >= levelMinus)
		{
			return PotionTier.MINUS;
		}
		return null;
	}

	public int levelFor(PotionTier tier)
	{
		switch (tier)
		{
			case PLUS:
				return levelPlus;
			case NORMAL:
				return levelNormal;
			default:
				return levelMinus;
		}
	}

	public String nameWithTier(PotionTier tier)
	{
		return tier == null ? displayName : displayName + tier.getSuffix();
	}
}
