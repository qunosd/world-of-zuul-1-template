package cn.edu.whut.sept.zuul;

import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * 将用户输入的一行文本解析成 {@link Command}。
 */
public class Parser
{
    private static final CommandWords DEFAULT_COMMANDS = new CommandWords();

    private final CommandWords commands;
    private final Scanner reader;

    /**
     * 从标准输入读取命令。
     */
    public Parser()
    {
        this(System.in);
    }

    /**
     * 从指定输入流读取命令。该构造方法便于单元测试。
     *
     * @param inputStream 输入流
     */
    public Parser(InputStream inputStream)
    {
        commands = new CommandWords();
        reader = new Scanner(inputStream);
    }

    /**
     * 读取并解析下一条命令。
     *
     * @return 解析后的命令；输入流结束时返回退出命令
     */
    public Command getCommand()
    {
        System.out.print("> ");

        if (!reader.hasNextLine()) {
            return new Command(CommandWord.QUIT, null);
        }
        return parseCommand(reader.nextLine());
    }

    /**
     * 解析一行文本。空行和未知命令都会得到未知命令。
     *
     * @param inputLine 用户输入的一行文本
     * @return 解析后的命令
     */
    public Command parseCommand(String inputLine)
    {
        return parse(inputLine, commands);
    }

    /**
     * 使用默认命令字表解析一行文本，供图形界面和网络服务器共用。
     *
     * @param inputLine 用户输入的一行文本
     * @return 解析后的命令
     */
    public static Command parseLine(String inputLine)
    {
        return parse(inputLine, DEFAULT_COMMANDS);
    }

    private static Command parse(String inputLine, CommandWords commands)
    {
        String word1 = null;
        String word2 = null;
        String line = inputLine == null ? "" : inputLine;

        Scanner tokenizer = new Scanner(line);
        try {
            if (tokenizer.hasNext()) {
                word1 = tokenizer.next().toLowerCase(Locale.ROOT);
                if (tokenizer.hasNext()) {
                    word2 = tokenizer.next().toLowerCase(Locale.ROOT);
                }
            }
        }
        finally {
            tokenizer.close();
        }

        return new Command(commands.getCommandWord(word1), word2);
    }

    /**
     * @return 全部合法命令字的文本
     */
    public List<String> getCommandNames()
    {
        return commands.getCommandNames();
    }
}
