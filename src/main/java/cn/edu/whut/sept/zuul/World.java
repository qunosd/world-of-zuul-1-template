package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 游戏世界，拥有全部房间和当前在线的玩家。
 *
 * <p>单机模式创建一个世界和一个玩家；网络服务器创建一个共享世界，
 * 每个登录玩家拥有独立的 {@link Player} 和 {@link GameSession}，
 * 但房间与物品状态共享。</p>
 */
public class World
{
    /**
     * 玩家初始负重上限。
     */
    public static final int INITIAL_CARRY_WEIGHT = 5;

    private final Map<String, Room> rooms;
    private final List<Player> players = new CopyOnWriteArrayList<Player>();

    private World(Map<String, Room> rooms)
    {
        this.rooms = Collections.unmodifiableMap(rooms);
    }

    /**
     * 创建默认地图、物品和传送关系。
     *
     * @return 新的游戏世界
     */
    public static World createDefault()
    {
        Map<String, Room> rooms = new LinkedHashMap<String, Room>();

        Room outside = new Room("outside", "outside the main entrance of the university");
        Room theatre = new Room("theatre", "in a lecture theatre");
        Room pub = new Room("pub", "in the campus pub");
        Room lab = new Room("lab", "in a computing lab");
        Room office = new Room("office", "in the computing admin office");
        Room portal = new Room("portal", "in a humming stone portal");

        rooms.put(outside.getId(), outside);
        rooms.put(theatre.getId(), theatre);
        rooms.put(pub.getId(), pub);
        rooms.put(lab.getId(), lab);
        rooms.put(office.getId(), office);
        rooms.put(portal.getId(), portal);

        outside.setExit("east", theatre);
        outside.setExit("south", lab);
        outside.setExit("west", pub);
        outside.setExit("north", portal);

        theatre.setExit("west", outside);
        pub.setExit("east", outside);
        lab.setExit("north", outside);
        lab.setExit("east", office);
        office.setExit("west", lab);

        portal.setTransporter(lab);

        outside.addItem(new Item("book",
                "an old, dusty book bound in grey leather", 2));
        theatre.addItem(new Item("lantern",
                "a brass lantern with a warm glow", 2));
        pub.addItem(new Item("mug",
                "a heavy ceramic beer mug", 3));
        lab.addItem(new Item("key",
                "a small brass key", 1));
        lab.addItem(new MagicCookie("cookie",
                "a magic cookie that smells of cinnamon", 1, 5));
        office.addItem(new Item("server",
                "a humming server rack, far too heavy to carry", 25, false));

        return new World(rooms);
    }

    /**
     * @return 游戏起点房间
     */
    public Room getStartRoom()
    {
        return rooms.get("outside");
    }

    /**
     * @param roomId 房间标识
     * @return 对应房间；不存在时返回 {@code null}
     */
    public Room getRoom(String roomId)
    {
        return rooms.get(roomId);
    }

    /**
     * @return 全部房间
     */
    public Collection<Room> getRooms()
    {
        return Collections.unmodifiableCollection(rooms.values());
    }

    /**
     * 在起点创建一个玩家并加入世界。
     *
     * @param name 玩家名称
     * @param maxWeight 初始负重上限
     * @return 新玩家
     */
    public synchronized Player createPlayer(String name, int maxWeight)
    {
        Player player = new Player(name, getStartRoom(), maxWeight);
        addPlayer(player);
        return player;
    }

    /**
     * 将已经存在的玩家加入世界，用于恢复存档。
     *
     * @param player 玩家
     * @throws IllegalArgumentException 玩家所在房间不属于当前世界时抛出
     */
    public synchronized void addPlayer(Player player)
    {
        Objects.requireNonNull(player, "Player must not be null.");
        if (!rooms.containsValue(player.getCurrentRoom())) {
            throw new IllegalArgumentException("Player's room does not belong to this world.");
        }
        if (!players.contains(player)) {
            players.add(player);
        }
    }

    /**
     * @return 当前玩家快照
     */
    public List<Player> getPlayers()
    {
        return Collections.unmodifiableList(new ArrayList<Player>(players));
    }

    /**
     * 从世界移除玩家，并把其携带的物品放回当前房间，避免物品凭空消失。
     *
     * @param player 要移除的玩家
     */
    public synchronized void removePlayer(Player player)
    {
        if (player == null || !players.remove(player)) {
            return;
        }
        Room room = player.getCurrentRoom();
        for (Item item : new ArrayList<Item>(player.getItems())) {
            if (!room.hasItem(item.getName())) {
                player.removeItem(item.getName());
                room.addItem(item);
            }
        }
    }

    /**
     * @param player 当前玩家
     * @return 与当前玩家在同一房间的其他玩家名称
     */
    public List<String> getOtherPlayerNames(Player player)
    {
        List<String> names = new ArrayList<String>();
        for (Player candidate : players) {
            if (candidate != player
                    && candidate.getCurrentRoom() == player.getCurrentRoom()) {
                names.add(candidate.getName());
            }
        }
        return names;
    }

    /**
     * @param player 当前玩家
     * @return 同房间其他玩家的说明；没有其他玩家时返回空字符串
     */
    public String getOtherPlayersDescription(Player player)
    {
        List<String> names = getOtherPlayerNames(player);
        if (names.isEmpty()) {
            return "";
        }
        return "Other players here: " + String.join(", ", names);
    }

    /**
     * @return 所有在线玩家及其所在房间
     */
    public List<String> getPlayerLocationLines()
    {
        List<String> lines = new ArrayList<String>();
        for (Player player : players) {
            lines.add(player.getName() + " - " + player.getCurrentRoom().getShortDescription());
        }
        return lines;
    }

    /**
     * @param player 玩家
     * @return 玩家是否仍在线
     */
    public boolean containsPlayer(Player player)
    {
        return Objects.nonNull(player) && players.contains(player);
    }
}
