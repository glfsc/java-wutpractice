package cn.edu.whut.sept.zuul;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Random;

/**
 * 会话级测试工具：用脚本化标准输入驱动一场完整游戏并捕获标准输出。
 *
 * <p>默认注入 {@link FixedRoomRandom}(0)，使会话从 outside 开始；需要其他
 * 起点时可通过重载方法传入自定义随机数源。</p>
 *
 * @author glfsc
 * @version 1.0
 */
final class GameSessionRunner
{
    private GameSessionRunner()
    {
    }

    /**
     * 从 outside 开始执行一场游戏会话。
     *
     * @param input 逐行输入的命令脚本
     * @return 游戏输出的文本
     */
    static String run(String input)
    {
        return run(input, new FixedRoomRandom(0));
    }

    /**
     * 使用指定随机数源执行一场游戏会话。
     *
     * @param input  逐行输入的命令脚本
     * @param random 用于选择初始房间的随机数源
     * @return 游戏输出的文本
     */
    static String run(String input, Random random)
    {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
            new Game(random).play();
        }
        finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }
}