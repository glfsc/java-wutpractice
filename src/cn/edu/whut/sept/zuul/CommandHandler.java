package cn.edu.whut.sept.zuul;

/**
 * 命令处理器：将命令词与具体的执行逻辑关联起来。
 *
 * <p>每个处理器负责执行一种命令。游戏在启动时把处理器注册到命令词到处理器的
 * 映射表中，处理用户输入时按命令词查表并调用 {@link #execute(Command, Game)}。</p>
 *
 * @author  Michael Kölling and David J. Barnes
 * @version 1.0
 */
@FunctionalInterface
public interface CommandHandler
{
    /**
     * 执行一条命令。
     *
     * @param command 待执行的命令
     * @param game 当前游戏实例
     * @return 如果命令要求结束游戏则返回 {@code true}，否则返回 {@code false}
     */
    boolean execute(Command command, Game game);
}