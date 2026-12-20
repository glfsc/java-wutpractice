package cn.edu.whut.sept.zuul;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.NoSuchElementException;

/**
 * 标准输入结束（EOF）处理的单元测试。
 *
 * <p>验证两点：{@link Parser} 在输入结束时仍按契约抛出
 * {@link NoSuchElementException}；{@link Game#play()} 捕获该异常后按正常
 * 退出处理，输出告别语且不向调用者抛异常。测试不使用 JUnit，全部通过时
 * 退出码为 0。</p>
 *
 * <p>运行方式（在工程根目录下执行）：</p>
 * <pre>
 * javac -encoding UTF-8 -d out/test src/cn/edu/whut/sept/zuul/*.java \
 *       test/cn/edu/whut/sept/zuul/InputEofTest.java
 * java -cp out/test cn.edu.whut.sept.zuul.InputEofTest
 * </pre>
 *
 * @author glfsc
 * @version 1.0
 */
public final class InputEofTest
{
    /** 通过的用例数。 */
    private static int passed;
    /** 失败的用例数。 */
    private static int failed;

    private InputEofTest()
    {
    }

    /**
     * 执行全部测试用例。
     *
     * @param args 未使用
     */
    public static void main(String[] args)
    {
        test("T14 输入结束时 Game.play() 正常退出", InputEofTest::gameExitsGracefullyOnEof);
        test("T15 Parser 在输入结束时仍抛出 NoSuchElementException", InputEofTest::parserReportsEof);

        System.out.println();
        System.out.println("Tests run: " + (passed + failed)
                + ", passed: " + passed + ", failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    /**
     * 空标准输入驱动一场游戏：应正常返回并输出告别语，而不是抛出异常。
     */
    private static void gameExitsGracefullyOnEof()
    {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(new byte[0]));
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
            new Game().play();
        }
        finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }

        String output = buffer.toString(StandardCharsets.UTF_8);
        assertContains(output, "Thank you for playing.  Good bye.",
                "输入结束时应输出告别语");
        assertNotContains(output, "Exception",
                "输入结束不应输出异常栈信息");
    }

    /**
     * 空标准输入下 Parser 仍应报告 EOF，由调用方决定如何处理。
     */
    private static void parserReportsEof()
    {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        boolean thrown = false;
        try {
            System.setIn(new ByteArrayInputStream(new byte[0]));
            // 屏蔽解析器打印的 "> " 提示符。
            System.setOut(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
            Parser parser = new Parser(new HashSet<>(Arrays.asList("go", "quit", "help")));
            try {
                parser.getCommand();
            }
            catch (NoSuchElementException expected) {
                thrown = true;
            }
        }
        finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        assertTrue(thrown, "Parser 在输入结束时应抛出 NoSuchElementException");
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