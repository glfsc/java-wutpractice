package cn.edu.whut.sept.zuul;

/**
 * 一条已解析的用户命令，由命令词和可选的参数组成。
 *
 * <p>由 {@link Parser} 解析输入后生成，本类不包含执行逻辑。约定：
 * {@code commandWord} 为 {@code null} 表示命令无法识别；
 * {@code secondWord} 为 {@code null} 表示没有第二个单词。</p>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Command
{
    private String commandWord;
    private String secondWord;

    /**
     * 创建一个命令对象。
     *
     * @param firstWord  命令词；传入 {@code null} 表示命令无法识别
     * @param secondWord 命令参数；没有参数时传入 {@code null}
     */
    public Command(String firstWord, String secondWord)
    {
        commandWord = firstWord;
        this.secondWord = secondWord;
    }

    /**
     * @return commandWord 返回命令词
     */
    public String getCommandWord()
    {
        return commandWord;
    }

    /**
     * @return secondWord 返回命令参数
     */
    public String getSecondWord()
    {
        return secondWord;
    }

    /**
     * 判断该命令是否无法被识别
     * @return 命令无法识别时返回{@code true}, 否则返回{@code false}
     */
    public boolean isUnknown()
    {
        return (commandWord == null);
    }
    /**
     * 判断命令是否带有第二个单词（命令参数）
     * @return 带有第二个单词时返回{@code true},否则返回{@code false}
     */
    public boolean hasSecondWord()
    {
        return (secondWord != null);
    }
}
