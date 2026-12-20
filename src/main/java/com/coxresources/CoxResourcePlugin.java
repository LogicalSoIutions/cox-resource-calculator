package com.coxresources;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.raids.Raid;
import net.runelite.client.plugins.raids.RaidRoom;
import net.runelite.client.plugins.raids.RaidsPlugin;
import net.runelite.client.plugins.raids.events.RaidReset;
import net.runelite.client.plugins.raids.events.RaidScouted;
import net.runelite.client.plugins.raids.solver.Room;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;

@Slf4j
@PluginDescriptor(
	name = "CoX Resource Calculator",
	description = "Reads your Chambers of Xeric layout, shows the potion ingredients it gives and works out what you can brew",
	tags = {"cox", "raids", "chambers", "xeric", "herblore", "potions", "overload"}
)
@PluginDependency(RaidsPlugin.class)
public class CoxResourcePlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	private CoxResourcePanel panel;
	private NavigationButton navButton;

	@Override
	protected void startUp()
	{
		panel = new CoxResourcePanel();
		navButton = NavigationButton.builder()
			.tooltip("CoX Resource Calculator")
			.icon(icon())
			.priority(8)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		clientThread.invokeLater(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				pushHerbloreLevel();
			}
		});
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		panel = null;
		navButton = null;
	}

	@Subscribe
	public void onRaidScouted(RaidScouted event)
	{
		List<RaidRoom> rooms = orderedRooms(event.getRaid());
		SwingUtilities.invokeLater(() -> panel.setRaid(rooms));
	}

	@Subscribe
	public void onRaidReset(RaidReset event)
	{
		SwingUtilities.invokeLater(() -> panel.setRaid(null));
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (event.getSkill() == Skill.HERBLORE)
		{
			pushHerbloreLevel();
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			pushHerbloreLevel();
		}
	}

	private void pushHerbloreLevel()
	{
		int level = client.getBoostedSkillLevel(Skill.HERBLORE);
		if (level > 0)
		{
			SwingUtilities.invokeLater(() ->
			{
				if (panel != null)
				{
					panel.setDetectedHerbloreLevel(level);
				}
			});
		}
	}

	static List<RaidRoom> orderedRooms(Raid raid)
	{
		List<RaidRoom> rooms = new ArrayList<>();
		if (raid == null || raid.getLayout() == null)
		{
			return rooms;
		}
		for (Room r : raid.getLayout().getRooms())
		{
			RaidRoom room = raid.getRoom(r.getPosition());
			if (room != null)
			{
				rooms.add(room);
			}
		}
		return rooms;
	}

	private static BufferedImage icon()
	{
		try
		{
			return ImageUtil.loadImageResource(CoxResourcePlugin.class, "icon.png");
		}
		catch (Exception e)
		{
			BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
			java.awt.Graphics2D g = img.createGraphics();
			g.setColor(new java.awt.Color(0x8fbc5a));
			g.fillOval(3, 5, 10, 10);
			g.fillRect(6, 1, 4, 5);
			g.dispose();
			return img;
		}
	}
}
