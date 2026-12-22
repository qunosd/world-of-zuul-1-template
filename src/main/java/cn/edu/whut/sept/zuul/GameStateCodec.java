package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * 将单机会话保存为可存入数据库的文本，并能从文本恢复会话。
 *
 * <p>存档记录玩家、当前房间、移动历史、负重上限、背包物品以及每个房间中的物品。
 * 物品的静态属性由程序中的默认世界提供，存档只保存物品位置。</p>
 */
public final class GameStateCodec
{
    private static final String VERSION = "1";

    private GameStateCodec()
    {
    }

    /**
     * 将会话编码为文本。
     *
     * @param session 单机会话
     * @return 可持久化的文本
     */
    public static String encode(GameSession session)
    {
        if (session == null) {
            throw new IllegalArgumentException("Session must not be null.");
        }
        Player player = session.getPlayer();
        Properties properties = new Properties();
        properties.setProperty("version", VERSION);
        properties.setProperty("playerName", player.getName());
        properties.setProperty("currentRoomId", player.getCurrentRoom().getId());
        properties.setProperty("maxWeight", Integer.toString(player.getMaxCarryWeight()));
        properties.setProperty("inventory", joinItemNames(player.getItems()));
        properties.setProperty("history", joinRoomIds(session.getHistory()));

        for (Room room : session.getWorld().getRooms()) {
            properties.setProperty("room." + room.getId(), joinItemNames(room.getItems()));
        }

        StringWriter writer = new StringWriter();
        try {
            properties.store(writer, null);
        }
        catch (IOException ex) {
            throw new IllegalStateException("Cannot encode game state.", ex);
        }

        StringBuilder result = new StringBuilder();
        for (String line : writer.toString().split("\\R")) {
            if (!line.startsWith("#")) {
                result.append(line).append('\n');
            }
        }
        return result.toString();
    }

    /**
     * 从文本恢复单机会话。
     *
     * @param state 由 {@link #encode(GameSession)} 生成的文本
     * @return 恢复后的会话
     * @throws IllegalArgumentException 存档格式错误或引用未知房间、物品时抛出
     */
    public static GameSession decode(String state)
    {
        if (state == null || state.trim().isEmpty()) {
            throw new IllegalArgumentException("Saved state is empty.");
        }
        Properties properties = new Properties();
        try {
            properties.load(new StringReader(state));
        }
        catch (IOException | IllegalArgumentException ex) {
            throw new IllegalArgumentException("Saved state is malformed.", ex);
        }
        if (!VERSION.equals(properties.getProperty("version"))) {
            throw new IllegalArgumentException("Unsupported saved game version.");
        }

        World world = World.createDefault();
        Map<String, Item> catalog = removeAllItems(world);
        String playerName = requireProperty(properties, "playerName");
        String currentRoomId = requireProperty(properties, "currentRoomId");
        Room currentRoom = requireRoom(world, currentRoomId);
        int maxWeight = parseMaxWeight(requireProperty(properties, "maxWeight"));
        Player player = new Player(playerName, currentRoom, maxWeight);

        for (String itemName : parseList(properties.getProperty("inventory", ""))) {
            Item item = takeItem(catalog, itemName);
            try {
                player.addItem(item);
            }
            catch (IllegalStateException ex) {
                throw new IllegalArgumentException("Saved inventory exceeds carrying capacity.", ex);
            }
        }

        for (Room room : world.getRooms()) {
            String value = properties.getProperty("room." + room.getId(), "");
            for (String itemName : parseList(value)) {
                room.addItem(takeItem(catalog, itemName));
            }
        }

        for (Item remaining : catalog.values()) {
            if (!(remaining instanceof MagicCookie)) {
                throw new IllegalArgumentException("Saved state lost item " + remaining.getName() + ".");
            }
        }

        Deque<Room> history = new ArrayDeque<Room>();
        for (String roomId : parseList(properties.getProperty("history", ""))) {
            history.addLast(requireRoom(world, roomId));
        }
        world.addPlayer(player);
        return new GameSession(world, player, history);
    }

    private static Map<String, Item> removeAllItems(World world)
    {
        Map<String, Item> catalog = new LinkedHashMap<String, Item>();
        for (Room room : world.getRooms()) {
            for (Item item : new ArrayList<Item>(room.getItems())) {
                room.removeItem(item.getName());
                catalog.put(item.getName(), item);
            }
        }
        return catalog;
    }

    private static Item takeItem(Map<String, Item> catalog, String itemName)
    {
        Item item = catalog.remove(itemName);
        if (item == null) {
            throw new IllegalArgumentException("Unknown or duplicate item in saved state: " + itemName);
        }
        return item;
    }

    private static Room requireRoom(World world, String roomId)
    {
        Room room = world.getRoom(roomId);
        if (room == null) {
            throw new IllegalArgumentException("Unknown room in saved state: " + roomId);
        }
        return room;
    }

    private static String requireProperty(Properties properties, String key)
    {
        String value = properties.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Missing saved property: " + key);
        }
        return value;
    }

    private static int parseMaxWeight(String value)
    {
        try {
            int result = Integer.parseInt(value);
            if (result <= 0) {
                throw new IllegalArgumentException("Carrying capacity must be positive.");
            }
            return result;
        }
        catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid carrying capacity in saved state.", ex);
        }
    }

    private static String joinItemNames(Iterable<Item> items)
    {
        List<String> names = new ArrayList<String>();
        for (Item item : items) {
            names.add(item.getName());
        }
        return String.join(",", names);
    }

    private static String joinRoomIds(List<Room> rooms)
    {
        List<String> ids = new ArrayList<String>();
        for (Room room : rooms) {
            ids.add(room.getId());
        }
        return String.join(",", ids);
    }

    private static List<String> parseList(String value)
    {
        List<String> result = new ArrayList<String>();
        if (value == null || value.trim().isEmpty()) {
            return result;
        }
        for (String part : value.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }
}
