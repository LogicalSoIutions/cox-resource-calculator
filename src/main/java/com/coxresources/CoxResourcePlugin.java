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
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.events.StatChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.raids.RaidsPlugin;
import net.runelite.client.plugins.raids.Raid;
import net.runelite.client.plugins.raids.RaidRoom;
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
public class CoxResourcePlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private PluginManager pluginManager;

	private CoxResourcePanel panel;
	private Raid shownRaid;
	private List<RaidRoom> shownRooms;
	private boolean shownOrdered;
	private boolean wasInRaid;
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

	/**
	 * The Raids plugin only posts RaidScouted when it scouts, so a plugin started mid-raid
	 * would miss it. Poll its current raid instead, and clear when we leave the chambers.
	 */
	@Subscribe
	public void onGameTick(GameTick tick)
	{
		boolean inRaid = client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON) == 1;
		if (!inRaid)
		{
			if (wasInRaid)
			{
				show(null);
			}
			wasInRaid = false;
			return;
		}
		wasInRaid = true;

		Raid raid = currentRaid();
		if (raid != null && raid.getLayout() != null)
		{
			if (raid != shownRaid)
			{
				show(raid);
			}
			return;
		}

		// Raids plugin couldn't solve this layout; find the rooms ourselves
		RoomScanner.Result scan = RoomScanner.scan(client);
		List<RaidRoom> rooms = scan.getRooms();
		if (rooms.isEmpty() || (shownOrdered && !scan.isOrdered() && shownRooms != null
			&& shownRooms.size() == rooms.size() && shownRooms.containsAll(rooms)))
		{
			// nothing loaded, or same rooms with less known: keep what we showed
			return;
		}
		if (!rooms.equals(shownRooms) || scan.isOrdered() != shownOrdered)
		{
			shownRaid = null;
			showRooms(rooms, scan.isOrdered());
		}
	}

	private Raid currentRaid()
	{
		for (Plugin p : pluginManager.getPlugins())
		{
			if (p instanceof RaidsPlugin && pluginManager.isPluginActive(p))
			{
				return ((RaidsPlugin) p).getRaid();
			}
		}
		return null;
	}

	private void show(Raid raid)
	{
		shownRaid = raid;
		showRooms(raid == null ? null : orderedRooms(raid), true);
	}

	private void showRooms(List<RaidRoom> rooms, boolean ordered)
	{
		shownRooms = rooms;
		shownOrdered = ordered;
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				panel.setRaid(rooms, ordered);
			}
		});
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		panel = null;
		navButton = null;
		shownRaid = null;
		shownRooms = null;
		wasInRaid = false;
	}

	@Subscribe
	public void onRaidScouted(RaidScouted event)
	{
		show(event.getRaid());
	}

	@Subscribe
	public void onRaidReset(RaidReset event)
	{
		show(null);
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
