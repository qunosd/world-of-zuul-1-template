package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 玩家对象，保存玩家名称、当前位置、携带装备和负重上限。
 */
public class Player
{
    private final String name;
    private final Map<String, Item> inventory;
    private Room currentRoom;
    private int maxCarryWeight;

    /**
     * 创建玩家。
     *
     * @param name 玩家名称
     * @param currentRoom 初始房间
     * @param maxCarryWeight 初始负重上限
     */
    public Player(String name, Room currentRoom, int maxCarryWeight)
    {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Player name must not be blank.");
        }
        if (maxCarryWeight <= 0) {
            throw new IllegalArgumentException("Maximum carry weight must be positive.");
        }
        this.name = name.trim();
        this.currentRoom = Objects.requireNonNull(currentRoom, "Current room must not be null.");
        this.maxCarryWeight = maxCarryWeight;
        this.inventory = new LinkedHashMap<String, Item>();
    }

    /**
     * @return 玩家名称
     */
    public String getName()
    {
        return name;
    }

    /**
     * @return 玩家当前所在房间
     */
    public Room getCurrentRoom()
    {
        return currentRoom;
    }

    /**
     * 切换玩家所在房间。
     *
     * @param currentRoom 新房间
     */
    public void setCurrentRoom(Room currentRoom)
    {
        this.currentRoom = Objects.requireNonNull(currentRoom, "Current room must not be null.");
    }

    /**
     * @return 玩家当前携带物品的总重量
     */
    public int getCurrentWeight()
    {
        int total = 0;
        for (Item item : inventory.values()) {
            total += item.getWeight();
        }
        return total;
    }

    /**
     * @return 玩家负重上限
     */
    public int getMaxCarryWeight()
    {
        return maxCarryWeight;
    }

    /**
     * 判断玩家是否还能携带指定物品。
     *
     * @param item 待携带物品
     * @return 不超过负重上限时返回 {@code true}
     */
    public boolean canCarry(Item item)
    {
        return item != null && getCurrentWeight() + item.getWeight() <= maxCarryWeight;
    }

    /**
     * 将物品放入玩家背包。调用方应先使用 {@link #canCarry(Item)} 检查。
     *
     * @param item 要携带的物品
     * @throws IllegalArgumentException 物品为空或名称重复时抛出
     * @throws IllegalStateException 超过负重上限时抛出
     */
    public void addItem(Item item)
    {
        if (item == null) {
            throw new IllegalArgumentException("Item must not be null.");
        }
        if (inventory.containsKey(item.getName())) {
            throw new IllegalArgumentException("Player already carries " + item.getName() + ".");
        }
        if (!canCarry(item)) {
            throw new IllegalStateException("Player cannot carry " + item.getName() + ".");
        }
        inventory.put(item.getName(), item);
    }

    /**
     * 从玩家背包中移除物品。
     *
     * @param itemName 物品名称
     * @return 被移除的物品；不存在时返回 {@code null}
     */
    public Item removeItem(String itemName)
    {
        return inventory.remove(itemName);
    }

    /**
     * 查找玩家携带的物品。
     *
     * @param itemName 物品名称
     * @return 对应物品；不存在时返回 {@code null}
     */
    public Item getItem(String itemName)
    {
        return inventory.get(itemName);
    }

    /**
     * @param itemName 物品名称
     * @return 玩家是否携带该物品
     */
    public boolean hasItem(String itemName)
    {
        return inventory.containsKey(itemName);
    }

    /**
     * @return 玩家携带的全部物品
     */
    public Collection<Item> getItems()
    {
        return Collections.unmodifiableList(new ArrayList<Item>(inventory.values()));
    }

    /**
     * 增加玩家的负重上限。
     *
     * @param increment 增量，必须为正数
     */
    public void increaseMaxWeight(int increment)
    {
        if (increment <= 0) {
            throw new IllegalArgumentException("Weight increment must be positive.");
        }
        maxCarryWeight += increment;
    }

    /**
     * @return 玩家背包内容的可读描述
     */
    public String getInventoryDescription()
    {
        if (inventory.isEmpty()) {
            return "Items you are carrying: none";
        }
        StringBuilder result = new StringBuilder("Items you are carrying:");
        for (Item item : inventory.values()) {
            result.append("\n  ").append(item.describe());
        }
        return result.toString();
    }
}
