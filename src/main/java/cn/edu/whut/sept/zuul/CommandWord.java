package cn.edu.whut.sept.zuul;

/**
 * 游戏支持的命令字。
 *
 * <p>把命令从普通字符串提升为枚举类型，可以避免拼写错误，
 * 也让 {@code switch} 分派命令时获得编译期检查。</p>
 */
public enum CommandWord
{
    GO("go"),
    HELP("help"),
    QUIT("quit"),
    LOOK("look"),
    BACK("back"),
    TAKE("take"),
    DROP("drop"),
    ITEMS("items"),
    EAT("eat"),
    WHO("who");

    private final String commandString;

    CommandWord(String commandString)
    {
        this.commandString = commandString;
    }

    @Override
    public String toString()
    {
        return commandString;
    }
}
