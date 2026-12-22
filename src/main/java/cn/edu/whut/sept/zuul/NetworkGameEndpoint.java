package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.util.Objects;

/**
 * 通过 {@link NetworkClient} 访问远程服务器的图形界面后端。
 */
public class NetworkGameEndpoint implements GameEndpoint
{
    private final NetworkClient client;
    private final String displayName;

    /**
     * 创建网络后端。客户端应已登录成功。
     *
     * @param client 已连接的客户端
     * @param displayName 当前登录名
     */
    public NetworkGameEndpoint(NetworkClient client, String displayName)
    {
        this.client = Objects.requireNonNull(client, "Client must not be null.");
        this.displayName = Objects.requireNonNull(displayName, "Display name must not be null.");
    }

    @Override
    public CommandResult send(String command) throws IOException
    {
        NetworkResponse response = client.sendCommand(command);
        if (response.isError()) {
            return CommandResult.continueGame("ERROR: " + response.getMessage());
        }
        return new CommandResult(response.getMessage(), response.isBye());
    }

    @Override
    public boolean isLocal()
    {
        return false;
    }

    @Override
    public String getDisplayName()
    {
        return displayName;
    }

    @Override
    public void close() throws IOException
    {
        client.close();
    }
}
