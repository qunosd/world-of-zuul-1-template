package cn.edu.whut.sept.zuul;

/**
 * 单机命令行游戏的适配器。
 *
 * <p>游戏逻辑位于 {@link GameSession}，房间与玩家由 {@link World} 管理。
 * 该类只负责从标准输入读取命令并把结果输出到标准输出。</p>
 */
public class Game
{
    private final Parser parser;
    private final GameSession session;

    /**
     * 创建单机游戏。
     */
    public Game()
    {
        parser = new Parser();
        session = GameSession.newLocalGame("Player");
    }

    /**
     * 进入主命令循环，直到玩家退出或输入流结束。
     */
    public void play()
    {
        System.out.println();
        System.out.println(session.getWelcomeMessage());

        boolean finished = false;
        while (!finished) {
            Command command = parser.getCommand();
            finished = processCommand(command);
        }
    }

    /**
     * 执行一条命令并把结果打印到标准输出。包级可见，便于测试。
     *
     * @param command 待执行的命令
     * @return 如果命令要求退出游戏则返回 {@code true}
     */
    boolean processCommand(Command command)
    {
        CommandResult result = session.execute(command);
        if (!result.getOutput().isEmpty()) {
            System.out.println(result.getOutput());
        }
        return result.isFinished();
    }

    /**
     * @return 当前玩家对象，供测试和扩展使用
     */
    Player getPlayer()
    {
        return session.getPlayer();
    }

    /**
     * @return 当前单机会话
     */
    GameSession getSession()
    {
        return session;
    }
}
