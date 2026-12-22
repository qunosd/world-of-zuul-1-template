package cn.edu.whut.sept.zuul;

/**
 * 魔法饼干。玩家吃掉它后可以提高携带重量的上限。
 */
public class MagicCookie extends Item
{
    private final int capacityBonus;

    /**
     * 创建魔法饼干。
     *
     * @param name 物品名称
     * @param description 物品描述
     * @param weight 物品重量
     * @param capacityBonus 吃掉后增加的携带重量上限
     */
    public MagicCookie(String name, String description, int weight, int capacityBonus)
    {
        super(name, description, weight);
        if (capacityBonus <= 0) {
            throw new IllegalArgumentException("Capacity bonus must be positive.");
        }
        this.capacityBonus = capacityBonus;
    }

    /**
     * @return 吃掉后增加的携带重量上限
     */
    public int getCapacityBonus()
    {
        return capacityBonus;
    }
}
