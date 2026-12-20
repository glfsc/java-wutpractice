package cn.edu.whut.sept.zuul;

import java.util.Random;

/**
 * 测试专用随机数源：{@link #nextInt(int)} 始终返回构造时指定的房间索引。
 *
 * <p>游戏的初始房间由随机数决定。测试向 {@link Game} 注入本类实例后，
 * 每场会话都能从可预测的房间开始，从而稳定地断言移动、回退和地图输出。</p>
 *
 * @author glfsc
 * @version 1.0
 */
public final class FixedRoomRandom extends Random
{
    private static final long serialVersionUID = 1L;

    /** 要返回的房间在房间列表中的下标。 */
    private final int index;

    /**
     * 创建固定返回指定下标的随机数源。
     *
     * @param index 房间列表下标
     */
    public FixedRoomRandom(int index)
    {
        this.index = index;
    }

    /**
     * 返回构造时指定的下标。
     *
     * @param bound 可选值的上界（不含）
     * @return 构造时指定的下标
     * @throws IllegalArgumentException 下标不在 {@code [0, bound)} 范围内
     */
    @Override
    public int nextInt(int bound)
    {
        if (index < 0 || index >= bound) {
            throw new IllegalArgumentException("固定下标 " + index + " 超出范围 [0, " + bound + ")");
        }
        return index;
    }
}