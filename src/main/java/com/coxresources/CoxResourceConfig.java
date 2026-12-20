package com.coxresources;

import java.awt.Color;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(CoxResourceConfig.GROUP)
public interface CoxResourceConfig extends Config
{
	String GROUP = "coxresources";

	@ConfigItem(
		position = 0,
		keyName = "potionRoomColor",
		name = "Potion drops",
		description = "Room background color for potion drops"
	)
	default Color potionRoomColor()
	{
		return new Color(0x3d4a2c);
	}

	@ConfigItem(
		position = 1,
		keyName = "seedRoomColor",
		name = "Seed drops",
		description = "Room background color for seed drops"
	)
	default Color seedRoomColor()
	{
		return new Color(0x503762);
	}

	@ConfigItem(
		position = 2,
		keyName = "otherRoomColor",
		name = "Neither potions nor seeds",
		description = "Room background color for neither potions nor seeds"
	)
	default Color otherRoomColor()
	{
		return new Color(0x2d455d);
	}

	@ConfigItem(
		position = 3,
		keyName = "unknownRoomColor",
		name = "Unknown rooms",
		description = "Room background color for unknown rooms"
	)
	default Color unknownRoomColor()
	{
		return ColorScheme.DARK_GRAY_COLOR;
	}
}
