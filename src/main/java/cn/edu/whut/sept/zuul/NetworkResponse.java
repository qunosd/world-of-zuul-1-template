package cn.edu.whut.sept.zuul;

/**
 * 网络服务器返回的一帧响应。
 */
public final class NetworkResponse
{
    /**
     * 响应状态。
     */
    public enum Status
    {
        OK,
        ERROR,
        BYE
    }

    private final Status status;
    private final String message;

    /**
     * 创建响应。
     *
     * @param status 状态
     * @param message 响应正文
     */
    public NetworkResponse(Status status, String message)
    {
        this.status = status;
        this.message = message == null ? "" : message;
    }

    /**
     * @return 响应的第一行，即去掉状态行后的正文
     */
    public String getFirstLine()
    {
        int newline = message.indexOf('\n');
        return newline < 0 ? message : message.substring(0, newline);
    }

    /**
     * @return 响应状态
     */
    public Status getStatus()
    {
        return status;
    }

    /**
     * @return 响应正文
     */
    public String getMessage()
    {
        return message;
    }

    /**
     * @return 是否成功
     */
    public boolean isOk()
    {
        return status == Status.OK;
    }

    /**
     * @return 是否要求关闭会话
     */
    public boolean isBye()
    {
        return status == Status.BYE;
    }

    /**
     * @return 是否失败
     */
    public boolean isError()
    {
        return status == Status.ERROR;
    }
}
