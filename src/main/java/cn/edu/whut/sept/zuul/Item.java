package cn.edu.whut.sept.zuul;

import java.util.Objects;

/**
 * 游戏中的物品，具有简短名称、描述、重量以及是否可拾取的属性。
 */
public class Item
{
    private final String name;
    private final String description;
    private final int weight;
    private final boolean pickable;

    /**
     * 创建可拾取的物品。
     *
     * @param name 用于命令的物品名称，不能为空且不能包含空白字符
     * @param description 物品描述
     * @param weight 物品重量，不能为负数
     */
    public Item(String name, String description, int weight)
    {
        this(name, description, weight, true);
    }

    /**
     * 创建物品。
     *
     * @param name 用于命令的物品名称，不能为空且不能包含空白字符
     * @param description 物品描述
     * @param weight 物品重量，不能为负数
     * @param pickable 是否允许玩家拾取
     */
    public Item(String name, String description, int weight, boolean pickable)
    {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Item name must not be blank.");
        }
        if (name.trim().split("\\s+").length > 1) {
            throw new IllegalArgumentException("Item name must be a single word.");
        }
        if (weight < 0) {
            throw new IllegalArgumentException("Item weight must not be negative.");
        }

        this.name = name.trim();
        this.description = Objects.requireNonNull(description, "Item description must not be null.");
        this.weight = weight;
        this.pickable = pickable;
    }

    /**
     * @return 物品名称
     */
    public String getName()
    {
        return name;
    }

    /**
     * @return 物品描述
     */
    public String getDescription()
    {
        return description;
    }

    /**
     * @return 物品重量
     */
    public int getWeight()
    {
        return weight;
    }

    /**
     * @return 是否允许玩家拾取
     */
    public boolean isPickable()
    {
        return pickable;
    }

    /**
     * 返回适合在列表中显示的一行描述，包含名称、重量和描述。
     *
     * @return 物品的完整描述
     */
    public String describe()
    {
        return name + " (" + weight + " kg): " + description;
    }

    @Override
    public String toString()
    {
        return name + " (" + weight + " kg)";
    }
}
