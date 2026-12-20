package cn.edu.whut.sept.zuul;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 随机初始房间功能的测试。
 *
 * <p>通过向 {@link Game} 注入 {@link FixedRoomRandom}，让“随机”结果在测试中
 * 可预测：固定下标 0 表示 outside，固定下标 4 表示 office。另用默认构造器
 * 验证真实随机开局一定落在五个已知房间之一。测试不使用 JUnit，全部通过时
 * 退出码为 0。</p>
 *
 * <p>运行方式（在工程根目录下执行）：</p>
 * <pre>
 * javac -encoding UTF-8 -d out/test src/cn/edu/whut/sept/zuul/*.java \
 *       test/cn/edu/whut/sept/zuul/*.java
 * java -cp out/test cn.edu.whut.sept.zuul.RandomStartTest
 * </pre>
 *
 * @author glfsc
 * @version 1.0
 */
public final class RandomStartTest
{
    private static final String OUTSIDE = "outside the main entrance of the university";
    private static final String THEATER = "in a lecture theater";
    private static final String PUB = "in the campus pub";
    private static final String LAB = "in a computing lab";
    private static final String OFFICE = "in the computing admin office";

    /** 通过的用例数。 */
    private static int passed;
    /** 失败的用例数。 */
    private static int failed;

    private RandomStartTest()
    {
    }

    /**
     * 执行全部测试用例。
     *
     * @param args 未使用
     */
    public static void main(String[] args)
    {
        test("T16 固定索引 0 时从 outside 开始", RandomStartTest::startsAtFirstRoom);
        test("T17 固定索引 4 时从 office 开始", RandomStartTest::startsAtLastRoom);
        test("T18 默认随机开局落在五个已知房间之一", RandomStartTest::defaultStartIsKnownRoom);

        System.out.println();
        System.out.println("Tests run: " + (passed + failed)
                + ", passed: " + passed + ", failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    /**
     * 注入返回 0 的随机数源，初始房间应为房间列表第一项 outside。
     */
    private static void startsAtFirstRoom()
    {
        Game game = new Game(new FixedRoomRandom(0));
        assertEquals(OUTSIDE, game.getCurrentRoom().getShortDescription(),
                "固定索引 0 应从 outside 开始");
    }

    /**
     * 注入返回 4 的随机数源，初始房间应为房间列表最后一项 office。
     */
    private static void startsAtLastRoom()
    {
        Game game = new Game(new FixedRoomRandom(4));
        assertEquals(OFFICE, game.getCurrentRoom().getShortDescription(),
                "固定索引 4 应从 office 开始");
    }

    /**
     * 默认构造器使用真实随机数，但结果必须落在已知房间集合内。
     */
    private static void defaultStartIsKnownRoom()
    {
        Set<String> knownRooms = new HashSet<>(Arrays.asList(OUTSIDE, THEATER, PUB, LAB, OFFICE));
        Game game = new Game();
        String description = game.getCurrentRoom().getShortDescription();
        assertTrue(knownRooms.contains(description),
                "随机初始房间应属于五个已知房间，实际为：" + description);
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

    private static void assertEquals(Object expected, Object actual, String message)
    {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + "（期望：" + expected + "，实际：" + actual + "）");
        }
    }
}