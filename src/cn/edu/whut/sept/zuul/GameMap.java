package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 已探索房间的地图视图：固定网格布局、文本渲染与结构化节点/边数据。
 *
 * <p>地图布局在 {@link Game#createRooms()} 中通过 {@link #place(Room, int, int)}
 * 登记。文本渲染只包含已探索房间，以及两端都已探索的连接；当前房间用
 * {@code *} 标记。{@link #visibleNodes(Set)} 与 {@link #visibleEdges(Set)}
 * 提供同样的数据，供后续图形界面直接绘制。</p>
 *
 * @author glfsc
 * @version 1.0
 */
public final class GameMap
{
    /** 每个房间框的宽度（含左右边框）。 */
    private static final int CELL_WIDTH = 17;
    /** 每个房间框的高度（含上下边框）。 */
    private static final int CELL_HEIGHT = 3;
    /** 左右相邻房间之间的空白列数。 */
    private static final int COLUMN_GAP = 4;
    /** 上下相邻房间之间的空白行数。 */
    private static final int ROW_GAP = 2;

    /** 房间到布局节点的映射，按登记顺序保存. */
    private final Map<Room, Node> nodes = new LinkedHashMap<>();

    /**
     * 清空布局，供重新建图时使用.
     */
    public void clear()
    {
        nodes.clear();
    }

    /**
     * 登记一个房间在网格中的位置.
     *
     * @param room 房间
     * @param x    列坐标，向右递增
     * @param y    行坐标，向下递增
     */
    public void place(Room room, int x, int y)
    {
        nodes.put(room, new Node(room, x, y));
    }

    /**
     * 返回地图中的房间总数.
     *
     * @return 已登记的房间数
     */
    public int size()
    {
        return nodes.size();
    }

    /**
     * 返回已探索房间对应的布局节点，按登记顺序排列.
     *
     * @param visited 已探索房间集合
     * @return 可见节点列表
     */
    public List<Node> visibleNodes(Set<Room> visited)
    {
        List<Node> visible = new ArrayList<>();
        for (Node node : nodes.values()) {
            if (visited.contains(node.getRoom())) {
                visible.add(node);
            }
        }
        return visible;
    }

    /**
     * 返回两端都已探索的房间连接.
     *
     * <p>每条无向连接只返回一次，方向字段取首次遍历到的出口方向。</p>
     *
     * @param visited 已探索房间集合
     * @return 可见连接列表
     */
    public List<Edge> visibleEdges(Set<Room> visited)
    {
        List<Edge> edges = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Node from : visibleNodes(visited)) {
            for (Map.Entry<String, Room> exit : from.getRoom().getExits().entrySet()) {
                Room targetRoom = exit.getValue();
                Node to = nodes.get(targetRoom);
                if (to == null || !visited.contains(targetRoom)) {
                    continue;
                }
                String key = from.getName().compareTo(to.getName()) <= 0
                        ? from.getName() + "->" + to.getName()
                        : to.getName() + "->" + from.getName();
                if (seen.add(key)) {
                    edges.add(new Edge(from, to, exit.getKey()));
                }
            }
        }
        return edges;
    }

    /**
     * 渲染已探索房间的文本地图.
     *
     * @param visited 已探索房间集合
     * @param current 当前房间
     * @return 包含探索计数与地图的文本
     */
    public String render(Set<Room> visited, Room current)
    {
        List<Node> visible = visibleNodes(visited);
        String header = "Explored " + visible.size() + "/" + nodes.size()
                + " rooms.  (* = you are here)";
        if (visible.isEmpty()) {
            return header;
        }

        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (Node node : visible) {
            minX = Math.min(minX, node.getX());
            maxX = Math.max(maxX, node.getX());
            minY = Math.min(minY, node.getY());
            maxY = Math.max(maxY, node.getY());
        }

        int columns = maxX - minX + 1;
        int rows = maxY - minY + 1;
        int width = columns * CELL_WIDTH + (columns - 1) * COLUMN_GAP;
        int height = rows * CELL_HEIGHT + (rows - 1) * ROW_GAP;

        char[][] grid = new char[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                grid[y][x] = ' ';
            }
        }

        for (Node node : visible) {
            drawBox(grid, node, node.getRoom() == current, minX, minY);
        }
        for (Edge edge : visibleEdges(visited)) {
            drawEdge(grid, edge, minX, minY);
        }

        List<String> lines = new ArrayList<>();
        for (char[] row : grid) {
            lines.add(trimTrailing(new String(row)));
        }
        while (!lines.isEmpty() && lines.get(0).isEmpty()) {
            lines.remove(0);
        }
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) {
            lines.remove(lines.size() - 1);
        }

        return header + "\n\n" + String.join("\n", lines);
    }

    /**
     * 在网格中绘制一个房间框.
     */
    private static void drawBox(char[][] grid, Node node, boolean current, int minX, int minY)
    {
        int x0 = (node.getX() - minX) * (CELL_WIDTH + COLUMN_GAP);
        int y0 = (node.getY() - minY) * (CELL_HEIGHT + ROW_GAP);

        for (int x = 1; x < CELL_WIDTH - 1; x++) {
            grid[y0][x0 + x] = '-';
            grid[y0 + CELL_HEIGHT - 1][x0 + x] = '-';
        }
        for (int y = 1; y < CELL_HEIGHT - 1; y++) {
            grid[y0 + y][x0] = '|';
            grid[y0 + y][x0 + CELL_WIDTH - 1] = '|';
        }
        grid[y0][x0] = '+';
        grid[y0][x0 + CELL_WIDTH - 1] = '+';
        grid[y0 + CELL_HEIGHT - 1][x0] = '+';
        grid[y0 + CELL_HEIGHT - 1][x0 + CELL_WIDTH - 1] = '+';

        String label = center(node.getName(), CELL_WIDTH - 5) + (current ? " * " : "   ");
        for (int i = 0; i < label.length(); i++) {
            grid[y0 + 1][x0 + 1 + i] = label.charAt(i);
        }
    }

    /**
     * 在网格中绘制两个相邻房间之间的连接线.
     *
     * <p>当前布局只包含同一行或同一列的连接；对角连接不绘制，但仍会出现在
     * {@link #visibleEdges(Set)} 的结构化数据中。</p>
     */
    private static void drawEdge(char[][] grid, Edge edge, int minX, int minY)
    {
        Node from = edge.getFrom();
        Node to = edge.getTo();
        int xa = (from.getX() - minX) * (CELL_WIDTH + COLUMN_GAP);
        int ya = (from.getY() - minY) * (CELL_HEIGHT + ROW_GAP);
        int xb = (to.getX() - minX) * (CELL_WIDTH + COLUMN_GAP);
        int yb = (to.getY() - minY) * (CELL_HEIGHT + ROW_GAP);

        if (from.getY() == to.getY()) {
            int row = ya + 1;
            int start = Math.min(xa, xb) + CELL_WIDTH;
            int end = Math.max(xa, xb);
            for (int x = start; x < end; x++) {
                grid[row][x] = '-';
            }
        }
        else if (from.getX() == to.getX()) {
            int column = xa + CELL_WIDTH / 2;
            int start = Math.min(ya, yb) + CELL_HEIGHT;
            int end = Math.max(ya, yb);
            for (int y = start; y < end; y++) {
                grid[y][column] = '|';
            }
        }
    }

    /**
     * 把文本居中填充到指定宽度；超长时截断.
     */
    private static String center(String text, int width)
    {
        if (text.length() >= width) {
            return text.substring(0, width);
        }
        int left = (width - text.length()) / 2;
        int right = width - text.length() - left;
        StringBuilder result = new StringBuilder(width);
        for (int i = 0; i < left; i++) {
            result.append(' ');
        }
        result.append(text);
        for (int i = 0; i < right; i++) {
            result.append(' ');
        }
        return result.toString();
    }

    /**
     * 去掉一行末尾的空格，保留行首缩进以维持地图对齐.
     */
    private static String trimTrailing(String line)
    {
        int end = line.length();
        while (end > 0 && line.charAt(end - 1) == ' ') {
            end--;
        }
        return line.substring(0, end);
    }

    /**
     * 地图中的一个房间节点.
     */
    public static final class Node
    {
        private final Room room;
        private final int x;
        private final int y;

        private Node(Room room, int x, int y)
        {
            this.room = room;
            this.x = x;
            this.y = y;
        }

        /**
         * @return 节点对应的房间
         */
        public Room getRoom()
        {
            return room;
        }

        /**
         * @return 房间短名，同时作为节点标识
         */
        public String getName()
        {
            return room.getName();
        }

        /**
         * @return 列坐标
         */
        public int getX()
        {
            return x;
        }

        /**
         * @return 行坐标
         */
        public int getY()
        {
            return y;
        }
    }

    /**
     * 地图中的一条房间连接.
     */
    public static final class Edge
    {
        private final Node from;
        private final Node to;
        private final String direction;

        private Edge(Node from, Node to, String direction)
        {
            this.from = from;
            this.to = to;
            this.direction = direction;
        }

        /**
         * @return 连接起点
         */
        public Node getFrom()
        {
            return from;
        }

        /**
         * @return 连接终点
         */
        public Node getTo()
        {
            return to;
        }

        /**
         * @return 起点房间的出口方向
         */
        public String getDirection()
        {
            return direction;
        }
    }
}