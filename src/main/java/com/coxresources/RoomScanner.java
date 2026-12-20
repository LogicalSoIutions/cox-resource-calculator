package com.coxresources;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.InstanceTemplates;
import net.runelite.client.plugins.raids.RaidRoom;

/**
 * Finds the CoX rooms in the loaded instance straight from its template chunks.
 * Unlike the Raids plugin it doesn't need to match a known layout, so it still works
 * when that plugin logs "Could not find layout match". Room order is not known.
 */
final class RoomScanner
{
	private RoomScanner()
	{
	}

	/**
	 * @return the rooms found, top floor first, or an empty list if none are loaded
	 */
	static List<RaidRoom> scan(Client client)
	{
		int[][][] chunks = client.getInstanceTemplateChunks();
		List<RaidRoom> out = new ArrayList<>();
		if (chunks == null)
		{
			return out;
		}

		for (int plane = chunks.length - 1; plane >= 0; plane--)
		{
			// a room is 4x4 chunks, so keep one entry per room kind per floor
			Set<RaidRoom> floor = new LinkedHashSet<>();
			for (int[] column : chunks[plane])
			{
				for (int chunk : column)
				{
					RaidRoom room = toRoom(InstanceTemplates.findMatch(chunk));
					if (room != null)
					{
						floor.add(room);
					}
				}
			}
			out.addAll(floor);
		}
		return out;
	}

	private static RaidRoom toRoom(InstanceTemplates t)
	{
		if (t == null)
		{
			return null;
		}
		switch (t)
		{
			case RAIDS_SCAVENGERS:
			case RAIDS_SCAVENGERS2:
				return RaidRoom.SCAVENGERS;
			case RAIDS_FARMING:
			case RAIDS_FARMING2:
				return RaidRoom.FARMING;
			case RAIDS_SHAMANS:
				return RaidRoom.SHAMANS;
			case RAIDS_VASA:
				return RaidRoom.VASA;
			case RAIDS_VANGUARDS:
				return RaidRoom.VANGUARDS;
			case RAIDS_ICE_DEMON:
				return RaidRoom.ICE_DEMON;
			case RAIDS_THIEVING:
				return RaidRoom.THIEVING;
			case RAIDS_MUTTADILES:
				return RaidRoom.MUTTADILES;
			case RAIDS_MYSTICS:
				return RaidRoom.MYSTICS;
			case RAIDS_TEKTON:
				return RaidRoom.TEKTON;
			case RAIDS_TIGHTROPE:
				return RaidRoom.TIGHTROPE;
			case RAIDS_GUARDIANS:
				return RaidRoom.GUARDIANS;
			case RAIDS_VESPULA:
				return RaidRoom.VESPULA;
			case RAIDS_CRABS:
				return RaidRoom.CRABS;
			default:
				// lobby, start and end rooms give nothing
				return null;
		}
	}
}
