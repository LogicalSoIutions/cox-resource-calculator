package com.coxresources;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(CoxResourceConfig.GROUP)
public interface CoxResourceConfig extends Config
{
	String GROUP = "coxresources";

	@ConfigItem(
		keyName = "colorRooms",
		name = "Color rooms by drops",
		description = "Green for potions, purple for seeds, blue for neither and gray for unknown rooms"
	)
	default boolean colorRooms()
	{
		return true;
	}
}
