package com.coxresources;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.Value;
import net.runelite.client.plugins.raids.RaidRoom;

/**
 * Fixed drops of each Chambers of Xeric boss room, from the OSRS wiki item source tables.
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

	static final String STINK = Ingredient.STINKHORN.getDisplayName();
	static final String JUICE = Ingredient.ENDARKENED_JUICE.getDisplayName();
	static final String CICELY = Ingredient.CICELY.getDisplayName();
	public static final String OVERLOAD_PLUS = "Overload (+)";
	static final String ELDER_PLUS = "Elder (+)";
	static final String TWISTED_PLUS = "Twisted (+)";
	static final String KODAI_PLUS = "Kodai (+)";
	static final String REVIT_PLUS = "Revitalisation (+)";
	static final String ENHANCE_PLUS = "Prayer enhance (+)";
	static final String AID_PLUS = "Xeric's aid (+)";

	/** display order in the panel */
	static final List<String> ORDER = List.of(STINK, JUICE, CICELY,
		OVERLOAD_PLUS, ELDER_PLUS, TWISTED_PLUS, KODAI_PLUS, REVIT_PLUS, ENHANCE_PLUS, AID_PLUS);

	/**
	 * Scavenger beasts respawn, so their drops are per kill. Each kill rolls twice at 2/18
	 * for a secondary, and a hit gives all three secondaries together.
	 */
	public static final double SCAV_SECONDARY_CHANCE = 1 - Math.pow(16 / 18d, 2);

	private static Drop d(String item, int n)
	{
		return new Drop(item, n, n, 1);
	}

	private static final Map<RaidRoom, List<Drop>> DROPS = new EnumMap<>(RaidRoom.class);

	static
	{
		DROPS.put(RaidRoom.TEKTON, List.of(
			d(STINK, 5), d(OVERLOAD_PLUS, 2), d(REVIT_PLUS, 1), d(ENHANCE_PLUS, 1)));
		DROPS.put(RaidRoom.MUTTADILES, List.of(
			new Drop(STINK, 1, 3, 1), d(OVERLOAD_PLUS, 1), d(REVIT_PLUS, 1), d(ENHANCE_PLUS, 1), d(AID_PLUS, 1)));
		DROPS.put(RaidRoom.VASA, List.of(
			d(JUICE, 5), d(OVERLOAD_PLUS, 1), d(TWISTED_PLUS, 2), d(AID_PLUS, 2)));
		DROPS.put(RaidRoom.VESPULA, List.of(
			d(OVERLOAD_PLUS, 1), d(REVIT_PLUS, 1), d(ENHANCE_PLUS, 1), d(AID_PLUS, 2)));
		DROPS.put(RaidRoom.VANGUARDS, List.of(
			new Drop(OVERLOAD_PLUS, 1, 1, 1 / 3d), d(ELDER_PLUS, 1), d(TWISTED_PLUS, 1), d(KODAI_PLUS, 1),
			d(REVIT_PLUS, 2), d(ENHANCE_PLUS, 1), new Drop(AID_PLUS, 1, 2, 1)));
		DROPS.put(RaidRoom.ICE_DEMON, List.of(
			d(STINK, 7), d(JUICE, 7), d(CICELY, 5)));
	}

	private RoomDrops()
	{
	}

	public static List<Drop> forRoom(RaidRoom room)
	{
		return DROPS.getOrDefault(room, Collections.emptyList());
	}
}
