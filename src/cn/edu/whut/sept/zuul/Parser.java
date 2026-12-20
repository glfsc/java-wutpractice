package cn.edu.whut.sept.zuul;

import java.util.Scanner;
import java.util.Set;

/**
 * 命令解析器：读取一行输入，切分为至多两个单词并封装为 {@link Command}。
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Parser
{
    /** 合法命令词集合，由 Game 的命令注册表提供。 */
    private Set<String> commandWords;
    /** 标准输入读取器。 */
    private Scanner reader;

    /**
     * 创建解析器，保存合法命令词集合并打开标准输入。
     *
     * @param commandWords 合法命令词集合，由游戏命令注册表提供
     */
    public Parser(Set<String> commandWords)
    {
        this.commandWords = commandWords;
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
     * @throws java.util.NoSuchElementException 标准输入在读取前已结束；
     *         调用方（如 {@link Game#play()}）应捕获该异常并按退出处理
     */
    public Command getCommand()
    {
        System.out.print("> ");

        String inputLine = reader.nextLine();
        return parseLine(inputLine);
    }

    /**
     * 把一行文本解析为命令，不读取标准输入、不打印提示符.
     *
     * <p>控制台入口先读取一行再调用本方法；图形界面则直接把请求体传入，
     * 因此两种输入来源共享同一套切词与命令词校验规则。</p>
     *
     * @param inputLine 待解析的一行文本，可为 {@code null}
     * @return 解析得到的命令；输入为空或命令词非法时，
     *         {@link Command#isUnknown()} 返回 {@code true}
     */
    public Command parseLine(String inputLine)
    {
        String word1 = null;
        String word2 = null;

        if (inputLine != null) {
            // 按空白切分，只取前两个单词，多余的忽略。
            Scanner tokenizer = new Scanner(inputLine);
            if(tokenizer.hasNext()) {
                word1 = tokenizer.next();
                if(tokenizer.hasNext()) {
                    word2 = tokenizer.next();
                }
            }
        }

        if(isCommand(word1)) {
            return new Command(word1, word2);
        }
        else {
            // 第一个单词非法：用 null 表示无法识别的命令。
            return new Command(null, word2);
        }
    }

    /**
     * 判断给定单词是否为合法命令词。
     *
     * @param word 待检查的单词，可为 {@code null}
     * @return 是合法命令词时返回 {@code true}，否则返回 {@code false}
     */
    private boolean isCommand(String word)
    {
        return word != null && commandWords.contains(word);
    }

    /**
     * 返回全部合法命令词，按注册顺序以两个空格分隔.
     *
     * @return 命令词文本
     */
    public String getCommandWordsText()
    {
        StringBuilder text = new StringBuilder();
        for(String command : commandWords) {
            text.append(command).append("  ");
        }
        return text.toString();
    }

    /**
     * 输出全部合法命令词.
     */
    public void showCommands()
    {
        System.out.println(getCommandWordsText());
    }
}
