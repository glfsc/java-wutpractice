package cn.edu.whut.sept.zuul;

/**
 * whereami 命令与已探索地图的测试。
 *
 * <p>会话均从 outside 开始。用例分别检查：初始只有当前房间；进入剧场后地图
 * 同时显示两间已探索房间与连接线；返回后当前标记随移动更新，已探索结构不会
 * 丢失。测试不使用 JUnit，全部通过时退出码为 0。</p>
 *
 * <p>运行方式（在工程根目录下执行）：</p>
 * <pre>
 * javac -encoding UTF-8 -d out/test src/cn/edu/whut/sept/zuul/*.java \
 *       test/cn/edu/whut/sept/zuul/*.java
 * java -cp out/test cn.edu.whut.sept.zuul.WhereAmITest
 * </pre>
 *
 * @author glfsc
 * @version 1.0
 */
public final class WhereAmITest
{
    /** 通过的用例数。 */
    private static int passed;
    /** 失败的用例数。 */
    private static int failed;

    private WhereAmITest()
    {
    }

    /**
     * 执行全部测试用例。
     *
     * @param args 未使用
     */
    public static void main(String[] args)
    {
        test("T22 初始 whereami 只显示当前房间", WhereAmITest::initialMapShowsOnlyCurrentRoom);
        test("T23 进入剧场后显示两间已探索房间与连接", WhereAmITest::mapGrowsAfterMoving);
        test("T24 back 后当前标记更新且结构保留", WhereAmITest::mapKeepsExploredRoomsAfterBack);

        System.out.println();
        System.out.println("Tests run: " + (passed + failed)
                + ", passed: " + passed + ", failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    /**
     * 开局只探索 outside，地图应只包含一个带 * 的房间框。
     */
    private static void initialMapShowsOnlyCurrentRoom()
    {
        String output = GameSessionRunner.run("whereami\nquit\n");
        assertContains(output, "Explored 1/5 rooms", "初始地图应显示 1/5 探索进度");
        assertRoomMarked(output, "Outside", true, "初始当前房间应为 Outside");
        assertNotContains(output, "Theater", "未探索的 Theater 不应出现");
        assertNotContains(output, "Pub", "未探索的 Pub 不应出现");
        assertNotContains(output, "Lab", "未探索的 Lab 不应出现");
        assertNotContains(output, "Office", "未探索的 Office 不应出现");
    }

    /**
     * 从 outside 进入 theater 后，地图应出现两个房间、横向连接线和移到剧场
     * 的当前标记；其余三个房间仍未探索。
     */
    private static void mapGrowsAfterMoving()
    {
        String output = GameSessionRunner.run("go east\nwhereami\nquit\n");
        assertContains(output, "Explored 2/5 rooms", "进入剧场后探索进度应为 2/5");
        assertRoomMarked(output, "Outside", false, "Outside 应保留但不再是当前房间");
        assertRoomMarked(output, "Theater", true, "当前房间应为 Theater");
        assertTrue(hasConnectorLine(output), "Outside 与 Theater 之间应绘制连接线");
        assertNotContains(output, "Pub", "未探索的 Pub 不应出现");
        assertNotContains(output, "Lab", "未探索的 Lab 不应出现");
        assertNotContains(output, "Office", "未探索的 Office 不应出现");
    }

    /**
     * 返回 outside 后，两间房仍在图上，当前标记从 Theater 移到 Outside。
     */
    private static void mapKeepsExploredRoomsAfterBack()
    {
        String output = GameSessionRunner.run("go east\nback\nwhereami\nquit\n");
        assertContains(output, "Explored 2/5 rooms", "回退不应减少已探索房间数");
        assertRoomMarked(output, "Outside", true, "返回后当前房间应为 Outside");
        assertRoomMarked(output, "Theater", false, "Theater 应保留但不再是当前房间");
        assertTrue(hasConnectorLine(output), "返回后连接线应保留");
    }

    /**
     * 断言指定房间所在的房间框是否带有当前房间标记.
     *
     * <p>横向连接时两个房间位于同一行，因此先按竖线切分出各房间框的内文，
     * 再检查内文中是否出现 {@code *}；纵向连接时同样适用。</p>
     */
    private static void assertRoomMarked(String output, String room, boolean current, String message)
    {
        for (String line : output.split("\\r?\\n")) {
            for (String segment : line.split("\\|")) {
                if (segment.contains(room)) {
                    if (segment.contains("*") == current) {
                        return;
                    }
                    throw new AssertionError(message + "（实际行：" + line + "）");
                }
            }
        }
        throw new AssertionError(message + "（输出中未找到房间：" + room + "）");
    }

    /**
     * 判断地图中是否存在横向或纵向连接行.
     */
    private static boolean hasConnectorLine(String output)
    {
        for (String line : output.split("\\r?\\n")) {
            if (line.trim().equals("|") || line.matches(".*\\|\\-{2,}\\|.*")) {
                return true;
            }
        }
        return false;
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

    private static void assertContains(String text, String part, String message)
    {
        if (!text.contains(part)) {
            throw new AssertionError(message + "（输出中未找到：" + part + "）");
        }
    }

    private static void assertNotContains(String text, String part, String message)
    {
        if (text.contains(part)) {
            throw new AssertionError(message + "（输出中不应出现：" + part + "）");
        }
    }
}