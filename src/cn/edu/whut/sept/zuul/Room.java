package cn.edu.whut.sept.zuul;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;

/**
 * 游戏中的一个房间，由一段描述和若干出口组成。
 *
 * <p>房间同时保存一个简短名称，用于 {@code whereami} 地图等需要紧凑标识
 * 的场景；完整描述仍通过 {@link #getShortDescription()} 和
 * {@link #getLongDescription()} 提供。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Room
{
    /** 房间短名，用于地图标签。 */
    private final String name;
    /** 房间描述。 */
    private String description;
    /** 出口表：方向 -> 相邻房间。 */
    private HashMap<String, Room> exits;

    /**
     * 创建一个房间，房间短名与描述相同。
     *
     * <p>保留该构造器以兼容只需要描述的场景；游戏内建图时使用
     * {@link #Room(String, String)} 指定更短的地图标签。</p>
     *
     * @param description 房间描述
     */
    public Room(String description)
    {
        this(description, description);
    }

    /**
     * 创建一个带短名的房间。
     *
     * @param name        房间短名，用于地图标签
     * @param description 房间描述
     */
    public Room(String name, String description)
    {
        this.name = name;
        this.description = description;
        exits = new HashMap<>();
    }

    /**
     * 登记一个出口（单向）。
     *
     * <p>只登记当前房间到 {@code neighbor} 的连接；双向通行需在 {@code neighbor}
     * 上再登记反向出口。</p>
     *
     * @param direction 出口方向
     * @param neighbor  该方向上的相邻房间
     */
    public void setExit(String direction, Room neighbor)
    {
        exits.put(direction, neighbor);
    }

    /**
     * 返回房间短名。
     *
     * @return 用于地图标签的短名
     */
    public String getName()
    {
        return name;
    }

    /**
     * 返回房间的简短描述。
     *
     * @return 创建房间时传入的描述
     */
    public String getShortDescription()
    {
        return description;
    }

    /**
     * 返回只读的出口表。
     *
     * <p>地图渲染与图形界面需要遍历房间出口；返回不可修改视图，避免调用方
     * 绕过 {@link #setExit(String, Room)} 直接改动连接关系。</p>
     *
     * @return 方向到相邻房间的只读映射
     */
    public Map<String, Room> getExits()
    {
        return Collections.unmodifiableMap(exits);
    }

    /**
     * 返回房间的完整描述，包含出口列表。
     *
     * @return 房间描述与出口列表拼接成的文本
     */
    public String getLongDescription()
    {
        return "You are " + description + ".\n" + getExitString();
    }

    /**
     * 拼接全部出口方向；遍历顺序由 {@link HashMap} 决定，不保证稳定。
     *
     * @return 以 {@code Exits:} 开头、各方向以空格分隔的文本
     */
    private String getExitString()
    {
        String returnString = "Exits:";
        Set<String> keys = exits.keySet();
        for(String exit : keys) {
            returnString += " " + exit;
        }
        return returnString;
    }

    /**
     * 返回指定方向的相邻房间。
     *
     * @param direction 出口方向
     * @return 该方向上的相邻房间；没有出口时返回 {@code null}
     */
    public Room getExit(String direction)
    {
        return exits.get(direction);
    }
}


