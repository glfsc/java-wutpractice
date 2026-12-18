package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/**
 * 命令解析器：读取一行输入，切分为至多两个单词并封装为 {@link Command}。
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Parser
{
    /** 合法命令词表，用于校验第一个单词。 */
    private CommandWords commands;
    /** 标准输入读取器。 */
    private Scanner reader;

    /**
     * 创建解析器，初始化命令词表并打开标准输入。
     */
    public Parser()
    {
        commands = new CommandWords();
        reader = new Scanner(System.in);
    }

    /**
     * 读取并解析一行命令。
     *
     * <p>打印提示符后读取一行，只取前两个单词；第一个单词不是合法命令词时，
     * 返回 {@code commandWord} 为 {@code null} 的命令。</p>
     *
     * @return 解析得到的命令；输入为空或命令词非法时，
     *         {@link Command#isUnknown()} 返回 {@code true}
     * @throws java.util.NoSuchElementException 标准输入在读取前已结束时
     */
    public Command getCommand()
    {
        String inputLine;
        String word1 = null;
        String word2 = null;

        System.out.print("> ");

        inputLine = reader.nextLine();

        // 按空白切分，只取前两个单词，多余的忽略。
        Scanner tokenizer = new Scanner(inputLine);
        if(tokenizer.hasNext()) {
            word1 = tokenizer.next();   
            if(tokenizer.hasNext()) {
                word2 = tokenizer.next();
            }
        }

        if(commands.isCommand(word1)) {
            return new Command(word1, word2);
        }
        else {
            // 第一个单词非法：用 null 表示无法识别的命令。
            return new Command(null, word2);
        }
    }

    /**
     * 输出全部合法命令词。
     */
    public void showCommands()
    {
        commands.showAll();
    }
}
