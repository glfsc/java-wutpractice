package cn.edu.whut.sept.zuul;

/**
 * 程序入口类。
 *
 * <p>本类只负责创建 {@link Game} 实例并启动游戏，不包含任何游戏逻辑，
 * 从而把“进程启动”与“游戏运行”两类职责分离开。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Main {

    /**
     * 应用程序入口方法。
     *
     * <p>创建一个 {@link Game} 对象，并调用其 {@link Game#play()} 方法；
     * 游戏主循环将在该方法内一直运行，直到玩家输入退出命令为止。</p>
     *
     * @param args 命令行参数；本程序不使用任何命令行参数
     */
    public static void main(String[] args) {
        Game game = new Game();
        game.play();
    }
}