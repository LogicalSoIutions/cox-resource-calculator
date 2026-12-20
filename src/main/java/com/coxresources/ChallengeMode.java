package com.coxresources;

import java.util.List;
import net.runelite.client.plugins.raids.RaidRoom;

/** Fixed route shared by Challenge Mode and full raids. */
final class ChallengeMode
{
	static final List<Floor> FLOORS = List.of(
		new Floor(List.of(RaidRoom.TEKTON, RaidRoom.CRABS, RaidRoom.SCAVENGERS, RaidRoom.ICE_DEMON, RaidRoom.SHAMANS, RaidRoom.FARMING), true),
		new Floor(List.of(RaidRoom.VANGUARDS, RaidRoom.THIEVING, RaidRoom.SCAVENGERS, RaidRoom.VESPULA, RaidRoom.FARMING, RaidRoom.TIGHTROPE), true),
		new Floor(List.of(RaidRoom.GUARDIANS, RaidRoom.VASA, RaidRoom.SCAVENGERS, RaidRoom.MYSTICS, RaidRoom.MUTTADILES, RaidRoom.FARMING), true));

	// Only the first two floors are visible from the lobby. Grid order can vary.
	static boolean matchesFullRaid(List<Floor> scan)
	{
		if (scan.size() != 2)
		{
			return false;
		}
		for (int i = 0; i < 2; i++)
		{
			List<RaidRoom> rooms = scan.get(i).getRooms();
			List<RaidRoom> expected = FLOORS.get(i).getRooms();
			if (rooms.size() != expected.size() || !rooms.containsAll(expected))
			{
				return false;
			}
		}
		return true;
	}

	private ChallengeMode()
	{
	}
}
