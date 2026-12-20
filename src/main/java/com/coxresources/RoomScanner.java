package com.coxresources;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.InstanceTemplates;
import net.runelite.api.Point;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.gameval.ObjectID;
import net.runelite.client.plugins.raids.RaidRoom;

/**
 * Finds the rooms of the current raid from the instance's template chunks.
 * Unlike the Raids plugin it doesn't need to match a known layout, so it still works
 * when that plugin logs "Could not find layout match". Room order is not known.
 */
final class RoomScanner
{
	private RoomScanner()
	{
	}

	private static final int LOBBY_PLANE = 3;
	private static final int SECOND_FLOOR_PLANE = 2;
	private static final int ROOM = 32;
	private static final int PER_ROW = 4;
	private static final int PER_PLANE = 8;

	/**
	 * Reads the 16 room slots of the raid grid (2 floors x 2 rows x 4), the same way the
	 * Raids plugin does: find the lobby by its black wall, then check one tile per slot.
	 *
	 * @return the rooms found in grid order, or an empty list if the lobby isn't loaded
	 */
	static List<RaidRoom> scan(Client client)
	{
		List<RaidRoom> out = new ArrayList<>();
		Scene scene = client.getScene();
		int[][][] chunks = client.getInstanceTemplateChunks();
		if (scene == null || chunks == null)
		{
			return out;
		}
		Tile[][][] tiles = scene.getTiles();

		Point base = findLobbyBase(tiles[LOBBY_PLANE]);
		if (base == null)
		{
			return out;
		}
		Integer lobbyIndex = findLobbyIndex(tiles[LOBBY_PLANE], base);
		if (lobbyIndex == null)
		{
			return out;
		}

		int baseX = lobbyIndex % PER_ROW;
		int baseY = lobbyIndex % PER_PLANE > PER_ROW - 1 ? 1 : 0;

		for (int i = 0; i < 16; i++)
		{
			int x = i % PER_ROW - baseX;
			int y = (i % PER_PLANE > PER_ROW - 1 ? 1 : 0) - baseY;
			int plane = i > PER_PLANE - 1 ? SECOND_FLOOR_PLANE : LOBBY_PLANE;

			int sx = base.getX() + x * ROOM;
			int sy = base.getY() - y * ROOM;
			if (sx < 1 - ROOM || sx >= Constants.SCENE_SIZE)
			{
				continue;
			}
			sx = Math.max(sx, 1);
			sy = Math.max(sy, 1);
			if (sy >= Constants.SCENE_SIZE)
			{
				continue;
			}

			Tile tile = tiles[plane][sx][sy];
			if (tile == null)
			{
				continue;
			}
			RaidRoom room = toRoom(InstanceTemplates.findMatch(chunks[plane][sx / 8][sy / 8]));
			if (room != null)
			{
				out.add(room);
			}
		}
		return out;
	}

	private static Point findLobbyBase(Tile[][] tiles)
	{
		for (int x = 0; x < Constants.SCENE_SIZE; x++)
		{
			for (int y = 0; y < Constants.SCENE_SIZE; y++)
			{
				Tile t = tiles[x][y];
				if (t != null && t.getWallObject() != null && t.getWallObject().getId() == ObjectID.BLACK_WALL)
				{
					return t.getSceneLocation();
				}
			}
		}
		return null;
	}

	private static Integer findLobbyIndex(Tile[][] tiles, Point base)
	{
		if (Constants.SCENE_SIZE <= base.getX() + ROOM || Constants.SCENE_SIZE <= base.getY() + ROOM)
		{
			return null;
		}
		int y = tiles[base.getX()][base.getY() + ROOM] == null ? 0 : 1;
		int x;
		if (tiles[base.getX() + ROOM][base.getY()] == null)
		{
			x = 3;
		}
		else
		{
			for (x = 0; x < 3; x++)
			{
				int sceneX = base.getX() - 1 - ROOM * x;
				if (sceneX < 0 || tiles[sceneX][base.getY()] == null)
				{
					break;
				}
			}
		}
		return x + y * PER_ROW;
	}

	private static RaidRoom toRoom(InstanceTemplates t)
	{
		if (t == null)
		{
			return null;
		}
		switch (t)
		{
			case RAIDS_SCAVENGERS:
			case RAIDS_SCAVENGERS2:
				return RaidRoom.SCAVENGERS;
			case RAIDS_FARMING:
			case RAIDS_FARMING2:
				return RaidRoom.FARMING;
			case RAIDS_SHAMANS:
				return RaidRoom.SHAMANS;
			case RAIDS_VASA:
				return RaidRoom.VASA;
			case RAIDS_VANGUARDS:
				return RaidRoom.VANGUARDS;
			case RAIDS_ICE_DEMON:
				return RaidRoom.ICE_DEMON;
			case RAIDS_THIEVING:
				return RaidRoom.THIEVING;
			case RAIDS_MUTTADILES:
				return RaidRoom.MUTTADILES;
			case RAIDS_MYSTICS:
				return RaidRoom.MYSTICS;
			case RAIDS_TEKTON:
				return RaidRoom.TEKTON;
			case RAIDS_TIGHTROPE:
				return RaidRoom.TIGHTROPE;
			case RAIDS_GUARDIANS:
				return RaidRoom.GUARDIANS;
			case RAIDS_VESPULA:
				return RaidRoom.VESPULA;
			case RAIDS_CRABS:
				return RaidRoom.CRABS;
			default:
				// lobby, start and end rooms give nothing
				return null;
		}
	}
}
