package cn.edu.whut.sept.zuul;

import java.io.IOException;

/**
 * 图形界面使用的游戏后端抽象，本地游戏和联网游戏都实现该接口。
 */
public interface GameEndpoint extends AutoCloseable
{
    /**
     * 发送一行游戏命令并取得结果。
     *
     * @param command 命令文本
     * @return 命令结果
     * @throws IOException 网络或连接错误
     */
    CommandResult send(String command) throws IOException;

    /**
     * @return 是否为本地单机游戏
     */
    boolean isLocal();

    /**
     * @return 当前玩家名称或登录名
     */
    String getDisplayName();

    @Override
    void close() throws IOException;
}
