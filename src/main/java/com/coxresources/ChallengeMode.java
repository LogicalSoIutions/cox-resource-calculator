package com.coxresources;

import java.util.List;
import net.runelite.client.plugins.raids.RaidRoom;

/**
 * Challenge Mode always has every room, over three floors (from the OSRS wiki).
 * The wiki lists which rooms are on each floor but not their order.
 */
final class ChallengeMode
{
	static final List<List<RaidRoom>> FLOORS = List.of(
		List.of(RaidRoom.TEKTON, RaidRoom.CRABS, RaidRoom.SCAVENGERS, RaidRoom.ICE_DEMON, RaidRoom.SHAMANS, RaidRoom.FARMING),
		List.of(RaidRoom.VANGUARDS, RaidRoom.THIEVING, RaidRoom.SCAVENGERS, RaidRoom.VESPULA, RaidRoom.FARMING, RaidRoom.TIGHTROPE),
		List.of(RaidRoom.GUARDIANS, RaidRoom.VASA, RaidRoom.SCAVENGERS, RaidRoom.MYSTICS, RaidRoom.MUTTADILES, RaidRoom.FARMING));

	private ChallengeMode()
	{
	}
}
