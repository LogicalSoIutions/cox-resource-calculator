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
	public void planSubtractsDropsAndBuildsOverloads()
	{
		Map<CoxPotion, Integer> want = new EnumMap<>(CoxPotion.class);
		want.put(CoxPotion.OVERLOAD, 4);
		want.put(CoxPotion.REVITALISATION, 3);
		want.put(CoxPotion.TWISTED, 1);
		Map<CoxPotion, Integer> dropped = new EnumMap<>(CoxPotion.class);
		dropped.put(CoxPotion.OVERLOAD, 2);
		dropped.put(CoxPotion.REVITALISATION, 5);
		dropped.put(CoxPotion.TWISTED, 2);
		dropped.put(CoxPotion.ELDER, 1);

		PotionCalculator.Plan plan = PotionCalculator.plan(want, dropped);
		assertEquals(2, (int) plan.getBrew().get(CoxPotion.OVERLOAD));
		assertEquals(0, (int) plan.getBrew().get(CoxPotion.REVITALISATION));
		// 2 overloads: 1 spare dropped elder, 1 spare dropped twisted, no kodai
		assertEquals(1, (int) plan.getBrew().get(CoxPotion.ELDER));
		assertEquals(1, (int) plan.getBrew().get(CoxPotion.TWISTED));
		assertEquals(2, (int) plan.getBrew().get(CoxPotion.KODAI));
		assertEquals(4, (int) plan.getIngredients().get(Ingredient.GOLPAR));
		assertEquals(2, (int) plan.getIngredients().get(Ingredient.NOXIFER));
		assertEquals(4, (int) plan.getIngredients().get(Ingredient.GOURD_VIAL));
		assertEquals(2, (int) plan.getIngredients().get(Ingredient.ENDARKENED_JUICE));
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
		assertEquals(0, r.min(Ingredient.STINKHORN));
		assertEquals(0, r.min(Ingredient.ENDARKENED_JUICE));
		assertEquals(2, r.getTotals().get(RoomDrops.OVERLOAD_PLUS).min);
		assertEquals(3, r.getTotals().get(RoomDrops.OVERLOAD_PLUS).max);
	}
}
