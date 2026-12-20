package cn.edu.whut.sept.zuul;

/**
 * back 命令的测试。
 *
 * <p>所有会话都通过 {@link GameSessionRunner} 从 outside 开始，脚本化输入
 * 依次执行 go/back/quit，并检查输出中的房间描述与提示语。测试不使用 JUnit，
 * 全部通过时退出码为 0。</p>
 *
 * <p>运行方式（在工程根目录下执行）：</p>
 * <pre>
 * javac -encoding UTF-8 -d out/test src/cn/edu/whut/sept/zuul/*.java \
 *       test/cn/edu/whut/sept/zuul/*.java
 * java -cp out/test cn.edu.whut.sept.zuul.BackCommandTest
 * </pre>
 *
 * @author glfsc
 * @version 1.0
 */
public final class BackCommandTest
{
    private static final String OUTSIDE = "outside the main entrance of the university";
    private static final String THEATER = "in a lecture theater";
    private static final String LAB = "in a computing lab";

    /** 通过的用例数。 */
    private static int passed;
    /** 失败的用例数。 */
    private static int failed;

    private BackCommandTest()
    {
    }

    /**
     * 执行全部测试用例。
     *
     * @param args 未使用
     */
    public static void main(String[] args)
    {
        test("T19 go 之后 back 回到上一房间", BackCommandTest::backReturnsToPreviousRoom);
        test("T20 起点直接 back 给出提示", BackCommandTest::backAtStartShowsHint);
        test("T21 连续 back 逐层回退直到起点", BackCommandTest::backWalksThroughHistory);

        System.out.println();
        System.out.println("Tests run: " + (passed + failed)
                + ", passed: " + passed + ", failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    /**
     * 从 outside 向东进入 theater，再 back，应重新输出 outside 的描述。
     */
    private static void backReturnsToPreviousRoom()
    {
        String output = GameSessionRunner.run("go east\nback\nquit\n");
        assertContains(output, THEATER, "go east 后应进入剧场");
        assertEquals(2, countOccurrences(output, OUTSIDE),
                "初始欢迎与 back 后应各输出一次 outside 描述");
        assertNotContains(output, "You are at the start of your journey.",
                "有历史时 back 不应提示已到起点");
    }

    /**
     * 尚未移动时 back，应提示已在本局起点。
     */
    private static void backAtStartShowsHint()
    {
        String output = GameSessionRunner.run("back\nquit\n");
        assertContains(output, "You are at the start of your journey.",
                "起点 back 应提示已到起点");
    }

    /**
     * 走三步后连续 back，应按相反顺序逐层回退，最后再 back 给出起点提示。
     *
     * <p>路线：outside → east theater → west outside → south lab；
     * 随后 back 依次回到 outside、theater、outside，历史耗尽。</p>
     */
    private static void backWalksThroughHistory()
    {
        String output = GameSessionRunner.run(
                "go east\ngo west\ngo south\nback\nback\nback\nback\nquit\n");
        assertContains(output, LAB, "路线中应经过实验室");
        assertEquals(4, countOccurrences(output, OUTSIDE),
                "初始欢迎与三次 back 回到 outside 应共输出四次");
        assertContains(output, "You are at the start of your journey.",
                "历史耗尽后 back 应提示已到起点");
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

    private static void assertEquals(Object expected, Object actual, String message)
    {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + "（期望：" + expected + "，实际：" + actual + "）");
        }
    }

    private static int countOccurrences(String text, String part)
    {
        int count = 0;
        int index = text.indexOf(part);
        while (index >= 0) {
            count++;
            index = text.indexOf(part, index + part.length());
        }
        return count;
    }
}