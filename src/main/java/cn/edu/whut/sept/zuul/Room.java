package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 游戏房间。房间拥有描述、出口、物品，以及可选的传送目的地。
 */
public class Room
{
    private final String id;
    private final String description;
    private final Map<String, Room> exits;
    private final Map<String, Item> items;
    private Room transporterDestination;

    /**
     * 创建房间，并以描述作为房间标识。该构造方法主要用于简单测试。
     *
     * @param description 房间描述
     */
    public Room(String description)
    {
        this(description, description);
    }

    /**
     * 创建房间。
     *
     * @param id 房间唯一标识
     * @param description 房间描述
     */
    public Room(String id, String description)
    {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Room id must not be blank.");
        }
        this.id = id.trim();
        this.description = Objects.requireNonNull(description, "Room description must not be null.");
        this.exits = new LinkedHashMap<String, Room>();
        this.items = new LinkedHashMap<String, Item>();
    }

    /**
     * @return 房间标识
     */
    public String getId()
    {
        return id;
    }

    /**
     * 设置一个方向的出口。邻居为 {@code null} 时移除该出口。
     *
     * @param direction 方向
     * @param neighbor 相邻房间
     */
    public void setExit(String direction, Room neighbor)
    {
        if (direction == null || direction.trim().isEmpty()) {
            throw new IllegalArgumentException("Exit direction must not be blank.");
        }
        if (neighbor == null) {
            exits.remove(direction);
        }
        else {
            exits.put(direction, neighbor);
        }
    }

    /**
     * @param direction 方向
     * @return 对应方向的房间；没有出口时返回 {@code null}
     */
    public Room getExit(String direction)
    {
        return exits.get(direction);
    }

    /**
     * @return 当前房间的出口文本
     */
    public String getExitString()
    {
        if (exits.isEmpty()) {
            return "Exits: none";
        }
        return "Exits: " + String.join(" ", exits.keySet());
    }

    /**
     * @return 房间的简短描述
     */
    public String getShortDescription()
    {
        return description;
    }

    /**
     * @return 房间的完整描述，包含出口和物品
     */
    public String getLongDescription()
    {
        return "You are " + description + ".\n" + getExitString() + "\n" + getItemString();
    }

    /**
     * 向房间添加物品。
     *
     * @param item 物品
     * @throws IllegalArgumentException 物品为空或房间中已有同名物品时抛出
     */
    public void addItem(Item item)
    {
        if (item == null) {
            throw new IllegalArgumentException("Item must not be null.");
        }
        if (items.containsKey(item.getName())) {
            throw new IllegalArgumentException("Room already contains " + item.getName() + ".");
        }
        items.put(item.getName(), item);
    }

    /**
     * 从房间移除物品。
     *
     * @param itemName 物品名称
     * @return 被移除的物品；不存在时返回 {@code null}
     */
    public Item removeItem(String itemName)
    {
        return items.remove(itemName);
    }

    /**
     * @param itemName 物品名称
     * @return 对应物品；不存在时返回 {@code null}
     */
    public Item getItem(String itemName)
    {
        return items.get(itemName);
    }

    /**
     * @param itemName 物品名称
     * @return 房间中是否有该物品
     */
    public boolean hasItem(String itemName)
    {
        return items.containsKey(itemName);
    }

    /**
     * @return 房间中的全部物品
     */
    public Collection<Item> getItems()
    {
        return Collections.unmodifiableList(new ArrayList<Item>(items.values()));
    }

    /**
     * @return 房间中全部物品的总重量
     */
    public int getTotalItemWeight()
    {
        int total = 0;
        for (Item item : items.values()) {
            total += item.getWeight();
        }
        return total;
    }

    /**
     * @return 房间物品列表的可读描述
     */
    public String getItemString()
    {
        if (items.isEmpty()) {
            return "Items: none";
        }
        StringBuilder result = new StringBuilder("Items:");
        for (Item item : items.values()) {
            result.append("\n  ").append(item.describe());
        }
        return result.toString();
    }

    /**
     * 把当前房间设置为传送房间。
     *
     * @param destination 进入后自动传送到的房间
     */
    public void setTransporter(Room destination)
    {
        this.transporterDestination = Objects.requireNonNull(destination,
                "Transporter destination must not be null.");
    }

    /**
     * @return 当前房间是否具有传送功能
     */
    public boolean hasTransporter()
    {
        return transporterDestination != null;
    }

    /**
     * @return 传送目的地；没有传送功能时返回 {@code null}
     */
    public Room getTransporterDestination()
    {
        return transporterDestination;
    }

    /**
     * @return 出口方向集合
     */
    public Set<String> getExitDirections()
    {
        return Collections.unmodifiableSet(exits.keySet());
    }
}
