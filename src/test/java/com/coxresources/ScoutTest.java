package com.coxresources;

import java.util.List;
import net.runelite.client.plugins.raids.RaidRoom;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class ScoutTest
{
	@Test
	public void unknownRoomsKeepTheirPositions()
	{
		List<Floor> floors = CoxResourcePlugin.splitFloors(List.of(
			RaidRoom.START, RaidRoom.UNKNOWN_COMBAT, RaidRoom.CRABS, RaidRoom.END,
			RaidRoom.START, RaidRoom.VASA, RaidRoom.UNKNOWN_PUZZLE, RaidRoom.END));
		assertEquals(List.of(
			new Floor(List.of(RaidRoom.UNKNOWN_COMBAT, RaidRoom.CRABS), true),
			new Floor(List.of(RaidRoom.VASA, RaidRoom.UNKNOWN_PUZZLE), true)), floors);
	}
}
