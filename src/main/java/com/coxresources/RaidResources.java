package com.coxresources;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import net.runelite.client.plugins.raids.RaidRoom;

/**
 * Totals of what a raid layout gives. Guaranteed drops count toward min and max;
 * chance-based drops (the Vanguards overload) only toward max.
 */
@Getter
public class RaidResources
{
	public static class Range
	{
		public int min;
		public int max;
	}

	private final Map<String, Range> totals = new LinkedHashMap<>();

	public static RaidResources of(List<RaidRoom> rooms)
	{
		RaidResources res = new RaidResources();
		for (RaidRoom room : rooms)
		{
			for (RoomDrops.Drop drop : RoomDrops.forRoom(room))
			{
				Range r = res.totals.computeIfAbsent(drop.getItem(), k -> new Range());
				if (drop.getChance() >= 1)
				{
					r.min += drop.getMin();
				}
				r.max += drop.getMax();
			}
		}
		Map<String, Range> sorted = new LinkedHashMap<>();
		for (String item : RoomDrops.ORDER)
		{
			if (res.totals.containsKey(item))
			{
				sorted.put(item, res.totals.get(item));
			}
		}
		res.totals.clear();
		res.totals.putAll(sorted);
		return res;
	}

	/** guaranteed (+) drops of this potion */
	public int dropped(CoxPotion potion)
	{
		Range r = totals.get(potion.getDisplayName() + PotionTier.PLUS.getSuffix());
		return r == null ? 0 : r.min;
	}

	/** most (+) drops of this potion, counting chance drops */
	public int droppedMax(CoxPotion potion)
	{
		Range r = totals.get(potion.getDisplayName() + PotionTier.PLUS.getSuffix());
		return r == null ? 0 : r.max;
	}

	public int min(Ingredient ingredient)
	{
		Range r = totals.get(ingredient.getDisplayName());
		return r == null ? 0 : r.min;
	}
}
