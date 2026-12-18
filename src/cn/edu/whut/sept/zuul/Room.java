package cn.edu.whut.sept.zuul;

import java.util.Set;
import java.util.HashMap;

/**
 * 游戏中的一个房间，由一段描述和若干出口组成。
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Room
{
    /** 房间描述。 */
    private String description;
    /** 出口表：方向 -> 相邻房间。 */
    private HashMap<String, Room> exits;

    /**
     * 创建一个房间。
     *
     * @param description 房间描述
     */
    public Room(String description)
    {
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
     * 返回房间的简短描述。
     *
     * @return 创建房间时传入的描述
     */
    public String getShortDescription()
    {
        return description;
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


