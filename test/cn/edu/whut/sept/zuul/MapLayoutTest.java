package cn.edu.whut.sept.zuul;

import java.util.HashMap;
import java.util.Map;

/**
 * 地图布局与出口方向一致性测试。
 *
 * <p>遍历全部已探索房间的每个出口，检查目标房间在地图上的相对位置是否与
 * 出口方向一致：north 必须在上方、south 在下方、east 在右侧、west 在左侧。
 * 该用例可以防止“地图把 Theater 画在 Outside 北侧，但实际出口是 east”一类
 * 视觉方向与实际方向不一致的问题再次出现。测试不使用 JUnit，全部通过时
 * 退出码为 0。</p>
 *
 * <p>运行方式（在工程根目录下执行）：</p>
 * <pre>
 * javac -encoding UTF-8 -d out/test src/cn/edu/whut/sept/zuul/*.java \
 *       test/cn/edu/whut/sept/zuul/*.java
 * java -cp out/test cn.edu.whut.sept.zuul.MapLayoutTest
 * </pre>
 *
 * @author glfsc
 * @version 1.0
 */
public final class MapLayoutTest
{
    /** 通过的用例数。 */
    private static int passed;
    /** 失败的用例数。 */
    private static int failed;

    private MapLayoutTest()
    {
    }

    /**
     * 执行全部测试用例。
     *
     * @param args 未使用
     */
    public static void main(String[] args)
    {
        test("T30 每个出口方向与地图相对位置一致", MapLayoutTest::layoutMatchesExits);

        System.out.println();
        System.out.println("Tests run: " + (passed + failed)
                + ", passed: " + passed + ", failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    /**
     * 从 outside 出发走遍五个房间，然后逐条检查出口方向与坐标关系。
     */
    private static void layoutMatchesExits()
    {
        Game game = new Game(new FixedRoomRandom(0));

        // outside → theater → outside → pub → outside → lab → office
        game.execute("go east");
        game.execute("back");
        game.execute("go west");
        game.execute("back");
        game.execute("go south");
        game.execute("go east");

        Map<String, GameMap.Node> nodes = new HashMap<>();
        for (GameMap.Node node : game.getMap().visibleNodes(game.getVisitedRooms())) {
            nodes.put(node.getName(), node);
        }
        assertEquals(5, nodes.size(), "应已探索全部五个房间");

        for (GameMap.Node from : nodes.values()) {
            for (Map.Entry<String, Room> exit : from.getRoom().getExits().entrySet()) {
                GameMap.Node to = nodes.get(exit.getValue().getName());
                assertNotNull(to, "出口目标应出现在地图上：" + from.getName() + " -> " + exit.getValue().getName());
                assertDirection(from, to, exit.getKey());
            }
        }
    }

    /**
     * 检查目标节点是否位于出口方向对应的一侧，且另一轴坐标保持一致.
     */
    private static void assertDirection(GameMap.Node from, GameMap.Node to, String direction)
    {
        String pair = from.getName() + " -" + direction + "-> " + to.getName();
        if ("north".equals(direction)) {
            assertTrue(to.getY() < from.getY(), pair + " 应画在上方");
            assertEquals(from.getX(), to.getX(), pair + " 应保持同一列");
        }
        else if ("south".equals(direction)) {
            assertTrue(to.getY() > from.getY(), pair + " 应画在下方");
            assertEquals(from.getX(), to.getX(), pair + " 应保持同一列");
        }
        else if ("east".equals(direction)) {
            assertTrue(to.getX() > from.getX(), pair + " 应画在右侧");
            assertEquals(from.getY(), to.getY(), pair + " 应保持同一行");
        }
        else if ("west".equals(direction)) {
            assertTrue(to.getX() < from.getX(), pair + " 应画在左侧");
            assertEquals(from.getY(), to.getY(), pair + " 应保持同一行");
        }
        else {
            throw new AssertionError("未知出口方向：" + direction);
        }
    }

    private static void test(String name, Runnable body)
    {
        try {
            body.run();
            passed++;
            System.out.println("[PASS] " + name);
        }
        catch (Throwable error) {
            failed++;
            System.out.println("[FAIL] " + name + " -> " + error);
        }
    }

    private static void assertTrue(boolean condition, String message)
    {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertNotNull(Object actual, String message)
    {
        if (actual == null) {
            throw new AssertionError(message);
        }
    }

    private static void assertEquals(Object expected, Object actual, String message)
    {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + "（期望：" + expected + "，实际：" + actual + "）");
        }
    }
}