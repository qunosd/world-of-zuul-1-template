package cn.edu.whut.sept.zuul;

/**
 * 解析后的用户命令，由命令字和可选的第二个单词组成。
 */
public class Command
{
    private final CommandWord commandWord;
    private final String secondWord;

    /**
     * 创建一条命令。
     *
     * @param commandWord 命令字；无法识别时为 {@code null}
     * @param secondWord 第二个单词；没有时为 {@code null}
     */
    public Command(CommandWord commandWord, String secondWord)
    {
        this.commandWord = commandWord;
        this.secondWord = secondWord;
    }

    /**
     * @return 命令字；无法识别时为 {@code null}
     */
    public CommandWord getCommandWord()
    {
        return commandWord;
    }

    /**
     * @return 命令的第二个单词；没有时为 {@code null}
     */
    public String getSecondWord()
    {
        return secondWord;
    }

    /**
     * @return 命令字是否无法识别
     */
    public boolean isUnknown()
    {
        return commandWord == null;
    }

    /**
     * @return 是否提供了第二个单词
     */
    public boolean hasSecondWord()
    {
        return secondWord != null;
    }
}
