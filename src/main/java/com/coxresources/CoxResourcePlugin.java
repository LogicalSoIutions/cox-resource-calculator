package com.coxresources;

import com.google.inject.Provides;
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
import net.runelite.client.plugins.raids.solver.Room;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;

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

	@Inject
	private CoxResourceConfig config;

	@Provides
	CoxResourceConfig provideConfig(ConfigManager manager)
	{
		return manager.getConfig(CoxResourceConfig.class);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (CoxResourceConfig.GROUP.equals(event.getGroup()))
		{
			SwingUtilities.invokeLater(() ->
			{
				if (panel != null)
				{
					panel.setColorRooms(config.colorRooms());
				}
			});
		}
	}

	private CoxResourcePanel panel;
	private List<Floor> shownFloors;
	private boolean shownCm;
	private String lastScout;
	private Raid loggedRaid;
	private boolean wasInRaid;
	private NavigationButton navButton;

	@Override
	protected void startUp()
	{
		panel = new CoxResourcePanel();
		panel.setColorRooms(config.colorRooms());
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
				showFloors(null, false);
			}
			wasInRaid = false;
			return;
		}
		wasInRaid = true;

		boolean cm = client.getVarbitValue(VarbitID.RAIDS_CHALLENGE_MODE) != 0;
		if (cm)
		{
			if (!shownCm)
			{
				showFloors(ChallengeMode.FLOORS, true);
			}
			return;
		}

		Raid raid = currentRaid();
		boolean solved = raid != null && raid.getLayout() != null;
		List<Floor> floors = solved ? splitFloors(orderedRooms(raid)) : null;
		if (solved && raid == loggedRaid && floors.equals(shownFloors))
		{
			return;
		}

		StringBuilder trace = new StringBuilder();
		List<Floor> scan = RoomScanner.scan(client, trace);
		if (solved)
		{
			trace.append(" RuneLite=").append(raid.getLayout().toCode()).append(" positions=");
			for (Room room : raid.getLayout().getRooms())
			{
				trace.append(room.getPosition()).append(' ');
			}
		}
		else
		{
			floors = scan;
			trace.append(" RuneLite=unavailable");
		}
		if (ChallengeMode.matchesFullRaid(floors))
		{
			floors = ChallengeMode.FLOORS;
		}
		String snapshot = trace.append(" scan=").append(scan).append(" candidate=").append(floors).toString();
		if (!snapshot.equals(lastScout) || raid != loggedRaid)
		{
			log.info("CoX scout {}", snapshot);
			lastScout = snapshot;
			loggedRaid = raid;
		}

		if (floors.isEmpty() || worseThanShown(floors))
		{
			return;
		}
		if (!floors.equals(shownFloors) || cm != shownCm)
		{
			showFloors(floors, cm);
		}
	}

	/** same rooms as shown, but fewer floors with a known order (e.g. part of the map unloaded) */
	private boolean worseThanShown(List<Floor> floors)
	{
		if (shownFloors == null || shownFloors.size() != floors.size())
		{
			return false;
		}
		int knownNow = 0;
		int knownShown = 0;
		for (int i = 0; i < floors.size(); i++)
		{
			List<RaidRoom> a = floors.get(i).getRooms();
			List<RaidRoom> b = shownFloors.get(i).getRooms();
			if (a.size() != b.size() || !a.containsAll(b))
			{
				return false;
			}
			knownNow += floors.get(i).isOrdered() ? 1 : 0;
			knownShown += shownFloors.get(i).isOrdered() ? 1 : 0;
		}
		return knownNow < knownShown;
	}

	/** splits the Raids plugin's ordered rooms into floors at each end room */
	static List<Floor> splitFloors(List<RaidRoom> rooms)
	{
		List<Floor> floors = new ArrayList<>();
		List<RaidRoom> cur = new ArrayList<>();
		for (RaidRoom r : rooms)
		{
			if (r == RaidRoom.END)
			{
				if (!cur.isEmpty())
				{
					floors.add(new Floor(cur, true));
				}
				cur = new ArrayList<>();
			}
			else if (r != RaidRoom.START && r != RaidRoom.EMPTY)
			{
				cur.add(r);
			}
		}
		if (!cur.isEmpty())
		{
			floors.add(new Floor(cur, true));
		}
		return floors;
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

	private void showFloors(List<Floor> floors, boolean cm)
	{
		if (floors == null || cm)
		{
			lastScout = null;
			loggedRaid = null;
		}
		else
		{
			log.info("CoX scout displayed {}", floors);
		}
		shownFloors = floors;
		shownCm = cm;
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				panel.setRaid(floors, cm);
			}
		});
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		panel = null;
		navButton = null;
		lastScout = null;
		loggedRaid = null;
		shownFloors = null;
		shownCm = false;
		wasInRaid = false;
	}

	@Subscribe
	public void onRaidReset(RaidReset event)
	{
		showFloors(null, false);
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
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		java.awt.Graphics2D g = img.createGraphics();
		g.setColor(new java.awt.Color(0x8fbc5a));
		g.fillOval(3, 5, 10, 10);
		g.fillRect(6, 1, 4, 5);
		g.dispose();
		return img;
	}
}
