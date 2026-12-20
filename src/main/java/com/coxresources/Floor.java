package com.coxresources;

import java.util.List;
import lombok.Value;
import net.runelite.client.plugins.raids.RaidRoom;

/**
 * The rooms of one raid floor. If ordered is false the rooms are in grid order, not path order.
 */
@Value
class Floor
{
	List<RaidRoom> rooms;
	boolean ordered;
}
