package cn.edu.whut.sept.zuul;

/**
 * 合法命令词表：判断单词是否为命令词，并列出全部命令词。
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class CommandWords
{
    /** 全部合法命令词。 */
    private static final String[] validCommands = {
            "go", "quit", "help"
    };

    /**
     * 创建一个命令词表。
     */
    public CommandWords()
    {
        // 命令词由静态数组共享，无需初始化实例状态。
    }

    /**
     * 判断给定单词是否为合法命令词。
     *
     * @param aString 待检查的单词，可为 {@code null}
     * @return 是合法命令词时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isCommand(String aString)
    {
        for(int i = 0; i < validCommands.length; i++) {
            if(validCommands[i].equals(aString))
                return true;
        }
        return false;
    }

    /**
     * 输出全部合法命令词，以两个空格分隔。
     */
    public void showAll()
    {
        for(String command: validCommands) {
            System.out.print(command + "  ");
        }
        System.out.println();
    }
}
