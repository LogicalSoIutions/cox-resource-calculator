package com.coxresources;

import java.util.List;
import net.runelite.client.plugins.raids.RaidRoom;
import org.junit.Test;
import static org.junit.Assert.*;

public class ChallengeModeTest
{
	@Test
	public void fullLayoutFromLobbyScan()
	{
		Floor first = ChallengeMode.FLOORS.get(0);
		Floor second = new Floor(List.of(RaidRoom.VESPULA, RaidRoom.FARMING, RaidRoom.TIGHTROPE,
			RaidRoom.SCAVENGERS, RaidRoom.THIEVING, RaidRoom.VANGUARDS), false);
		assertTrue(ChallengeMode.matchesFullRaid(List.of(first, second)));
		assertFalse(ChallengeMode.matchesFullRaid(List.of(first)));
		assertFalse(ChallengeMode.matchesFullRaid(List.of(first, first)));
		assertEquals(3, ChallengeMode.FLOORS.size());
		assertTrue(ChallengeMode.FLOORS.stream().allMatch(Floor::isOrdered));
		assertEquals(RaidRoom.VANGUARDS, ChallengeMode.FLOORS.get(1).getRooms().get(0));
		assertEquals(RaidRoom.GUARDIANS, ChallengeMode.FLOORS.get(2).getRooms().get(0));
	}
}
