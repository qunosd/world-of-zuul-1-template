package cn.edu.whut.sept.zuul;

/**
 * 一条命令执行后的结果，包含要显示给用户的文本以及是否结束会话。
 */
public final class CommandResult
{
    private final String output;
    private final boolean finished;

    /**
     * 创建命令结果。
     *
     * @param output 输出文本
     * @param finished 是否要求结束当前游戏会话
     */
    public CommandResult(String output, boolean finished)
    {
        this.output = output == null ? "" : output;
        this.finished = finished;
    }

    /**
     * 创建一条普通的、不会结束会话的结果。
     *
     * @param output 输出文本
     * @return 命令结果
     */
    public static CommandResult continueGame(String output)
    {
        return new CommandResult(output, false);
    }

    /**
     * @return 要显示给用户的文本
     */
    public String getOutput()
    {
        return output;
    }

    /**
     * @return 是否要求结束当前游戏会话
     */
    public boolean isFinished()
    {
        return finished;
    }
}
