package com.coxresources;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import net.runelite.client.plugins.raids.RaidRoom;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class PotionCalculatorTest
{
	@Test
	public void overloadsThenLeftovers()
	{
		Map<Ingredient, Integer> s = new EnumMap<>(Ingredient.class);
		s.put(Ingredient.GOLPAR, 10);
		s.put(Ingredient.NOXIFER, 5);
		s.put(Ingredient.BUCHU, 4);
		s.put(Ingredient.STINKHORN, 12);
		s.put(Ingredient.CICELY, 5);
		s.put(Ingredient.ENDARKENED_JUICE, 7);
		s.put(Ingredient.GOURD_VIAL, 20);

		PotionCalculator.Result r = PotionCalculator.calculate(s);
		assertEquals(3, r.getOverloads());
		assertEquals(1, (int) r.getLeftover().get(Ingredient.GOLPAR));
		assertEquals(10, (int) r.getMaxAlone().get(CoxPotion.ELDER));
		assertEquals(4, (int) r.getMaxFromLeftover().get(CoxPotion.REVITALISATION));
		assertEquals(2, (int) r.getMaxFromLeftover().get(CoxPotion.PRAYER_ENHANCE));
	}

	@Test
	public void tiers()
	{
		assertNull(CoxPotion.OVERLOAD.bestTier(59));
		assertEquals(PotionTier.MINUS, CoxPotion.OVERLOAD.bestTier(60));
		assertEquals(PotionTier.PLUS, CoxPotion.ELDER.bestTier(70));
		assertEquals(PotionTier.NORMAL, CoxPotion.XERICS_AID.bestTier(77));
	}

	@Test
	public void raidTotals()
	{
		RaidResources r = RaidResources.of(Arrays.asList(
			RaidRoom.START, RaidRoom.TEKTON, RaidRoom.ICE_DEMON, RaidRoom.VANGUARDS, RaidRoom.END));
		assertEquals(12, r.min(Ingredient.STINKHORN));
		assertEquals(7, r.min(Ingredient.ENDARKENED_JUICE));
		assertEquals(2, r.getTotals().get(RoomDrops.OVERLOAD_PLUS).min);
		assertEquals(3, r.getTotals().get(RoomDrops.OVERLOAD_PLUS).max);
	}
}
