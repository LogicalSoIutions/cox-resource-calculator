package com.coxresources;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.CollisionDataFlag;
import net.runelite.api.Constants;
import net.runelite.api.InstanceTemplates;
import net.runelite.api.Point;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.gameval.ObjectID;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.plugins.raids.RaidRoom;

/**
 * Finds the rooms of the current raid from the instance's template chunks.
 * Unlike the Raids plugin it doesn't need to match one of a fixed list of known layouts,
 * so it still works when that plugin logs "Could not find layout match".
 */
@Slf4j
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
	 * Then it orders each floor by finding the path from its start room to its end room,
	 * using the walls between rooms when more than one path fits.
	 */
	static List<Floor> scan(Client client)
	{
		Scene scene = client.getScene();
		int[][][] chunks = client.getInstanceTemplateChunks();
		if (scene == null || chunks == null)
		{
			return new ArrayList<>();
		}
		Tile[][][] tiles = scene.getTiles();

		Point base = findLobbyBase(tiles[LOBBY_PLANE]);
		if (base == null)
		{
			return new ArrayList<>();
		}
		Integer lobbyIndex = findLobbyIndex(tiles[LOBBY_PLANE], base);
		if (lobbyIndex == null)
		{
			return new ArrayList<>();
		}

		int baseX = lobbyIndex % PER_ROW;
		int baseY = lobbyIndex % PER_PLANE > PER_ROW - 1 ? 1 : 0;

		InstanceTemplates[] slots = new InstanceTemplates[16];
		int[] slotX = new int[16];
		int[] slotY = new int[16];
		for (int i = 0; i < 16; i++)
		{
			int x = i % PER_ROW - baseX;
			int y = (i % PER_PLANE > PER_ROW - 1 ? 1 : 0) - baseY;
			int plane = planeOf(i);

			// south-west scene tile of the room
			slotX[i] = base.getX() + x * ROOM;
			slotY[i] = base.getY() - y * ROOM;

			int sx = slotX[i];
			int sy = slotY[i];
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
			slots[i] = InstanceTemplates.findMatch(chunks[plane][sx / 8][sy / 8]);
		}

		CollisionData[] collision = client.getCollisionMaps();
		logDebug(slots, collision, slotX, slotY, lobbyIndex);
		List<Floor> out = new ArrayList<>();
		for (int floor = 0; floor < 2; floor++)
		{
			List<Integer> path = solveFloor(slots, floor * PER_PLANE, collision, slotX, slotY);
			boolean ordered = path != null;
			if (path == null)
			{
				path = new ArrayList<>();
				for (int i = floor * PER_PLANE; i < (floor + 1) * PER_PLANE; i++)
				{
					path.add(i);
				}
			}
			List<RaidRoom> rooms = new ArrayList<>();
			for (int i : path)
			{
				RaidRoom room = toRoom(slots[i]);
				if (room != null)
				{
					rooms.add(room);
				}
			}
			if (!rooms.isEmpty())
			{
				out.add(new Floor(rooms, ordered));
			}
		}
		return out;
	}

	private static String lastDebug;

	private static void logDebug(InstanceTemplates[] slots, CollisionData[] collision, int[] slotX, int[] slotY, int lobby)
	{
		StringBuilder sb = new StringBuilder("lobby=" + lobby + " slots=");
		for (int i = 0; i < 16; i++)
		{
			sb.append(i).append(':').append(slots[i] == null ? "-" : slots[i].name().replace("RAIDS_", "")).append(' ');
		}
		sb.append(" edges=");
		for (int i = 0; i < 16; i++)
		{
			int local = i % PER_PLANE;
			if (local % PER_ROW < PER_ROW - 1)
			{
				sb.append(i).append('-').append(i + 1).append('=').append(connection(i, i + 1, collision, slotX, slotY)).append(' ');
			}
			if (local < PER_ROW)
			{
				sb.append(i).append('|').append(i + PER_ROW).append('=').append(connection(i, i + PER_ROW, collision, slotX, slotY)).append(' ');
			}
		}
		String msg = sb.toString();
		if (!msg.equals(lastDebug))
		{
			lastDebug = msg;
			log.info("CoX scan {}", msg);
		}
	}

	private static int planeOf(int slot)
	{
		return slot > PER_PLANE - 1 ? SECOND_FLOOR_PLANE : LOBBY_PLANE;
	}

	private static boolean isStart(InstanceTemplates t)
	{
		return t == InstanceTemplates.RAIDS_LOBBY || t == InstanceTemplates.RAIDS_START;
	}

	/**
	 * @return slots of the floor in path order from start to end, or null if not unique
	 */
	private static List<Integer> solveFloor(InstanceTemplates[] slots, int first, CollisionData[] collision,
		int[] slotX, int[] slotY)
	{
		int start = -1;
		int end = -1;
		int count = 0;
		for (int i = first; i < first + PER_PLANE; i++)
		{
			if (slots[i] == null)
			{
				continue;
			}
			count++;
			if (isStart(slots[i]))
			{
				start = i;
			}
			else if (slots[i] == InstanceTemplates.RAIDS_END)
			{
				end = i;
			}
		}
		if (start < 0 || end < 0)
		{
			return null;
		}

		// connection state between neighbouring slots: 1 open, 0 walled off, -1 not loaded
		List<List<Integer>> paths = new ArrayList<>();
		List<Integer> cur = new ArrayList<>();
		cur.add(start);
		walk(slots, start, end, count, cur, new boolean[16], paths, collision, slotX, slotY, first);

		if (paths.size() == 1)
		{
			return paths.get(0);
		}
		// several fit: keep the ones whose every step goes through a seen opening
		List<Integer> sure = null;
		int sureCount = 0;
		for (List<Integer> path : paths)
		{
			boolean allOpen = true;
			for (int k = 0; k + 1 < path.size(); k++)
			{
				if (connection(path.get(k), path.get(k + 1), collision, slotX, slotY) != 1)
				{
					allOpen = false;
					break;
				}
			}
			if (allOpen)
			{
				sure = path;
				sureCount++;
			}
		}
		return sureCount == 1 ? sure : null;
	}

	private static void walk(InstanceTemplates[] slots, int at, int end, int count, List<Integer> cur,
		boolean[] used, List<List<Integer>> paths, CollisionData[] collision, int[] slotX, int[] slotY, int first)
	{
		if (paths.size() > 50)
		{
			return;
		}
		used[at] = true;
		if (at == end)
		{
			if (cur.size() == count)
			{
				paths.add(new ArrayList<>(cur));
			}
			used[at] = false;
			return;
		}
		int local = at - first;
		int[] next = {
			local % PER_ROW > 0 ? at - 1 : -1,
			local % PER_ROW < PER_ROW - 1 ? at + 1 : -1,
			local >= PER_ROW ? at - PER_ROW : -1,
			local < PER_ROW ? at + PER_ROW : -1,
		};
		for (int n : next)
		{
			if (n < 0 || slots[n] == null || used[n])
			{
				continue;
			}
			if (connection(at, n, collision, slotX, slotY) == 0)
			{
				continue;
			}
			cur.add(n);
			walk(slots, n, end, count, cur, used, paths, collision, slotX, slotY, first);
			cur.remove(cur.size() - 1);
		}
		used[at] = false;
	}

	/**
	 * Looks along the shared edge of two neighbouring rooms for a tile you can walk across.
	 *
	 * @return 1 open, 0 walled off, -1 not enough of the edge is loaded to tell
	 */
	private static int connection(int a, int b, CollisionData[] collision, int[] slotX, int[] slotY)
	{
		int plane = planeOf(a);
		if (collision == null || plane >= collision.length || collision[plane] == null)
		{
			return -1;
		}
		int[][] flags = collision[plane].getFlags();
		int size = Constants.SCENE_SIZE;
		int blocked = CollisionDataFlag.BLOCK_MOVEMENT_FULL;

		// make a the west or south room
		if (slotX[b] < slotX[a] || slotY[b] < slotY[a])
		{
			int t = a;
			a = b;
			b = t;
		}
		boolean horizontal = slotY[a] == slotY[b];
		boolean allLoaded = true;
		for (int k = 0; k < ROOM; k++)
		{
			int x1;
			int y1;
			int x2;
			int y2;
			int wallA;
			int wallB;
			if (horizontal)
			{
				x1 = slotX[a] + ROOM - 1;
				x2 = x1 + 1;
				y1 = y2 = slotY[a] + k;
				wallA = CollisionDataFlag.BLOCK_MOVEMENT_EAST;
				wallB = CollisionDataFlag.BLOCK_MOVEMENT_WEST;
			}
			else
			{
				y1 = slotY[a] + ROOM - 1;
				y2 = y1 + 1;
				x1 = x2 = slotX[a] + k;
				wallA = CollisionDataFlag.BLOCK_MOVEMENT_NORTH;
				wallB = CollisionDataFlag.BLOCK_MOVEMENT_SOUTH;
			}
			if (x1 < 0 || y1 < 0 || x2 >= size || y2 >= size)
			{
				allLoaded = false;
				continue;
			}
			if ((flags[x1][y1] & (blocked | wallA)) == 0 && (flags[x2][y2] & (blocked | wallB)) == 0)
			{
				return 1;
			}
		}
		return allLoaded ? 0 : -1;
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
