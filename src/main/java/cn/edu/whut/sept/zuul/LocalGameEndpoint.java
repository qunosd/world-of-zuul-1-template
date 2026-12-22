package cn.edu.whut.sept.zuul;

import java.util.Objects;

/**
 * 本地单机游戏后端。
 */
public class LocalGameEndpoint implements GameEndpoint
{
    public static final String LOCAL_PROFILE = "local";

    private final GameSession session;

    /**
     * 创建本地游戏后端。
     *
     * @param session 单机会话
     */
    public LocalGameEndpoint(GameSession session)
    {
        this.session = Objects.requireNonNull(session, "Session must not be null.");
    }

    @Override
    public CommandResult send(String command)
    {
        return session.executeLine(command);
    }

    @Override
    public boolean isLocal()
    {
        return true;
    }

    @Override
    public String getDisplayName()
    {
        return session.getPlayer().getName();
    }

    @Override
    public void close()
    {
        // 本地游戏没有网络资源。
    }

    /**
     * @return 当前单机会话
     */
    public GameSession getSession()
    {
        return session;
    }

    /**
     * @return 可用于数据库保存的游戏状态文本
     */
    public String exportState()
    {
        return GameStateCodec.encode(session);
    }
}
