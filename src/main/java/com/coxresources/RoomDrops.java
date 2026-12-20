package com.coxresources;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.Value;
import net.runelite.client.plugins.raids.RaidRoom;

/**
 * Fixed drops of each Chambers of Xeric room, from the OSRS wiki item source tables.
 */
public final class RoomDrops
{
	@Value
	public static class Drop
	{
		String item;
		int min;
		int max;
		/** chance the drop happens at all, 1.0 = always */
		double chance;
	}

	public static final String OVERLOAD_PLUS = "Overload (+)";

	private static final Map<RaidRoom, List<Drop>> DROPS = new EnumMap<>(RaidRoom.class);

	static
	{
		DROPS.put(RaidRoom.TEKTON, List.of(
			new Drop(Ingredient.STINKHORN.getDisplayName(), 5, 5, 1),
			new Drop(OVERLOAD_PLUS, 2, 2, 1)));
		DROPS.put(RaidRoom.MUTTADILES, List.of(
			new Drop(Ingredient.STINKHORN.getDisplayName(), 1, 3, 1),
			new Drop(OVERLOAD_PLUS, 1, 1, 1)));
		DROPS.put(RaidRoom.VASA, List.of(
			new Drop(Ingredient.ENDARKENED_JUICE.getDisplayName(), 5, 5, 1),
			new Drop(OVERLOAD_PLUS, 1, 1, 1)));
		DROPS.put(RaidRoom.VESPULA, List.of(
			new Drop(OVERLOAD_PLUS, 1, 1, 1)));
		DROPS.put(RaidRoom.VANGUARDS, List.of(
			new Drop(OVERLOAD_PLUS, 1, 1, 1 / 3d)));
		DROPS.put(RaidRoom.ICE_DEMON, List.of(
			new Drop(Ingredient.STINKHORN.getDisplayName(), 7, 7, 1),
			new Drop(Ingredient.ENDARKENED_JUICE.getDisplayName(), 7, 7, 1),
			new Drop(Ingredient.CICELY.getDisplayName(), 5, 5, 1)));
		// Each scavenger room has two beasts, each with a 2/18 roll per secondary
		DROPS.put(RaidRoom.SCAVENGERS, List.of(
			new Drop(Ingredient.STINKHORN.getDisplayName(), 0, 22, 1 - Math.pow(16 / 18d, 2)),
			new Drop(Ingredient.ENDARKENED_JUICE.getDisplayName(), 0, 28, 1 - Math.pow(16 / 18d, 2)),
			new Drop(Ingredient.CICELY.getDisplayName(), 0, 12, 1 - Math.pow(16 / 18d, 2))));
	}

	private RoomDrops()
	{
	}

	public static List<Drop> forRoom(RaidRoom room)
	{
		return DROPS.getOrDefault(room, Collections.emptyList());
	}
}
