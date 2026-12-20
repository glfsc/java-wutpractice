package cn.edu.whut.sept.zuul;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * 命令注册表改进的单元测试与回归测试。
 *
 * <p>测试分三层：{@link Parser} 的解析与命令词校验、{@link Room} 的出口模型，
 * 以及用脚本化标准输入驱动 {@link Game#play()} 的命令分派回归。为保持工程
 * “无第三方依赖”，本类不使用 JUnit，而是以 {@code main} 方法执行断言，
 * 全部通过时退出码为 0，否则为 1。</p>
 *
 * <p>运行方式（在工程根目录下执行）：</p>
 * <pre>
 * javac -encoding UTF-8 -d out/test src/cn/edu/whut/sept/zuul/*.java \
 *       test/cn/edu/whut/sept/zuul/CommandDispatchTest.java
 * java -cp out/test cn.edu.whut.sept.zuul.CommandDispatchTest
 * </pre>
 *
 * @author glfsc
 * @version 1.0
 */
public final class CommandDispatchTest
{
    /** 通过的用例数。 */
    private static int passed;
    /** 失败的用例描述。 */
    private static final List<String> failures = new ArrayList<>();

    private CommandDispatchTest()
    {
    }

    /**
     * 执行全部测试用例。
     *
     * @param args 未使用
     */
    public static void main(String[] args)
    {
        test("T01 Parser 接受注册表内的命令词", CommandDispatchTest::parserAcceptsRegisteredCommand);
        test("T02 Parser 拒绝未注册的命令词", CommandDispatchTest::parserRejectsUnknownCommand);
        test("T03 Parser 只保留前两个单词", CommandDispatchTest::parserKeepsOnlyTwoWords);
        test("T04 Parser 把空行视为未知命令", CommandDispatchTest::parserTreatsBlankLineAsUnknown);
        test("T05 Parser 共享注册表的活视图", CommandDispatchTest::parserSharesLiveCommandSet);
        test("T06 Room 登记并查询出口", CommandDispatchTest::roomLooksUpExit);
        test("T07 go 命中出口后进入相邻房间", CommandDispatchTest::goMovesToNeighbor);
        test("T08 go 缺少方向时给出提示", CommandDispatchTest::goWithoutDirection);
        test("T09 go 指向不存在的出口时给出提示", CommandDispatchTest::goToMissingExit);
        test("T10 未知命令不进入分派表", CommandDispatchTest::unknownCommandIsRejected);
        test("T11 help 按注册顺序输出命令词", CommandDispatchTest::helpListsCommandsInOrder);
        test("T12 quit 带多余参数时继续游戏", CommandDispatchTest::quitWithArgumentKeepsPlaying);
        test("T13 quit 无参数时结束主循环", CommandDispatchTest::quitEndsGame);

        System.out.println();
        System.out.println("Tests run: " + (passed + failures.size())
                + ", passed: " + passed + ", failed: " + failures.size());
        if (!failures.isEmpty()) {
            for (String failure : failures) {
                System.out.println("  - " + failure);
            }
            System.exit(1);
        }
    }

    // ---------------------------------------------------------------- 解析层

    private static void parserAcceptsRegisteredCommand()
    {
        Command command = parseOnce(words("go", "quit", "help"), "go east\n");
        assertTrue(!command.isUnknown(), "注册词 go 不应被判为未知命令");
        assertEquals("go", command.getCommandWord(), "commandWord 应为 go");
        assertEquals("east", command.getSecondWord(), "secondWord 应为 east");
    }

    private static void parserRejectsUnknownCommand()
    {
        Command command = parseOnce(words("go", "quit", "help"), "dance\n");
        assertTrue(command.isUnknown(), "未注册词 dance 应被判为未知命令");
        assertNull(command.getCommandWord(), "未知命令的 commandWord 应为 null");
    }

    private static void parserKeepsOnlyTwoWords()
    {
        Command command = parseOnce(words("go", "quit", "help"), "go east north\n");
        assertEquals("go", command.getCommandWord(), "commandWord 应为 go");
        assertEquals("east", command.getSecondWord(), "只应保留第二个单词 east");
    }

    private static void parserTreatsBlankLineAsUnknown()
    {
        Command command = parseOnce(words("go", "quit", "help"), "\n");
        assertTrue(command.isUnknown(), "空行应被判为未知命令");
    }

    private static void parserSharesLiveCommandSet()
    {
        Set<String> commandWords = new HashSet<>();
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        try {
            System.setIn(input("look\nlook\n"));
            System.setOut(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
            Parser parser = new Parser(commandWords);

            Command before = parser.getCommand();
            assertTrue(before.isUnknown(), "注册前 look 应被判为未知命令");

            commandWords.add("look");
            Command after = parser.getCommand();
            assertTrue(!after.isUnknown(), "注册后 look 应立即成为合法命令");
            assertEquals("look", after.getCommandWord(), "commandWord 应为 look");
        }
        finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }

    // ---------------------------------------------------------------- 模型层

    private static void roomLooksUpExit()
    {
        Room outside = new Room("outside");
        Room theater = new Room("in a lecture theater");

        outside.setExit("east", theater);

        assertSame(theater, outside.getExit("east"), "east 出口应指向 theater");
        assertNull(outside.getExit("west"), "未登记的方向应返回 null");
        assertEquals("outside", outside.getShortDescription(), "简短描述应与构造参数一致");
        assertContains(outside.getLongDescription(), "Exits: east", "长描述应列出出口方向");
    }

    // ------------------------------------------------------------ 命令分派回归

    private static void goMovesToNeighbor()
    {
        String output = runSession("go east\nquit\n");
        assertContains(output, "in a lecture theater", "go east 后应进入剧场");
        assertContains(output, "Exits: west", "剧场应只有 west 一个出口");
        assertNotContains(output, "There is no door!", "合法出口不应提示没有门");
    }

    private static void goWithoutDirection()
    {
        String output = runSession("go\nquit\n");
        assertContains(output, "Go where?", "缺少方向时应提示 Go where?");
    }

    private static void goToMissingExit()
    {
        String output = runSession("go north\nquit\n");
        assertContains(output, "There is no door!", "不存在的出口应提示 There is no door!");
    }

    private static void unknownCommandIsRejected()
    {
        String output = runSession("dance\nquit\n");
        assertContains(output, "I don't know what you mean...", "未知命令应给出统一提示");
    }

    private static void helpListsCommandsInOrder()
    {
        String output = runSession("help\nquit\n");
        assertContains(output, "Your command words are:", "help 应输出命令列表标题");
        assertContains(output, "go  back  whereami  quit  help", "help 应按注册顺序输出命令词");
    }

    private static void quitWithArgumentKeepsPlaying()
    {
        String output = runSession("quit now\nquit\n");
        assertContains(output, "Quit what?", "quit 带参数时应提示 Quit what?");
        assertEquals(1, countOccurrences(output, "Good bye."),
                "第一次 quit 不应结束游戏，只有第二次 quit 才输出告别语");
    }

    private static void quitEndsGame()
    {
        String output = runSession("quit\n").trim();
        assertTrue(output.endsWith("Good bye."), "quit 后主循环应结束并输出告别语");
        assertNotContains(output, "Quit what?", "无参数 quit 不应输出 Quit what?");
    }

    // ---------------------------------------------------------------- 测试工具

/**
     * 用给定输入执行一场完整游戏会话并捕获全部标准输出.
     *
     * <p>初始房间已改为随机分配，这里注入固定返回 0 的随机数源，
     * 使每场回归会话都从 outside 开始，保持原有断言稳定。</p>
     *
     * @param input 逐行输入的命令脚本
     * @return 游戏输出的文本
     */
    private static String runSession(String input)
    {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setIn(input(input));
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
            new Game(new FixedRoomRandom(0)).play();
        }
        finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    /**
     * 在给定输入上创建一个解析器并读取一条命令。
     *
     * @param commandWords 合法命令词集合
     * @param input        命令行文本
     * @return 解析得到的命令
     */
    private static Command parseOnce(Set<String> commandWords, String input)
    {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        try {
            System.setIn(input(input));
            // 屏蔽解析器打印的 "> " 提示符，保持测试输出整洁。
            System.setOut(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
            return new Parser(commandWords).getCommand();
        }
        finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }

    private static InputStream input(String text)
    {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    private static Set<String> words(String... commandWords)
    {
        return new HashSet<>(Arrays.asList(commandWords));
    }

    private static void test(String name, Runnable body)
    {
        try {
            body.run();
            passed++;
            System.out.println("[PASS] " + name);
        }
        catch (AssertionError error) {
            failures.add(name + " -> " + error.getMessage());
            System.out.println("[FAIL] " + name + " -> " + error.getMessage());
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
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + "（期望：" + expected + "，实际：" + actual + "）");
        }
    }

    private static void assertNull(Object actual, String message)
    {
        if (actual != null) {
            throw new AssertionError(message + "（实际：" + actual + "）");
        }
    }

    private static void assertSame(Object expected, Object actual, String message)
    {
        if (expected != actual) {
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