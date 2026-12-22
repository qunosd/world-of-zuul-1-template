package cn.edu.whut.sept.zuul;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 多人在线 World of Zuul 服务器。
 *
 * <p>服务器拥有一个共享的 {@link World} 和一个 {@link Database}。
 * 每个 TCP 连接在注册或登录后获得独立的 {@link GameSession}，
 * 玩家之间可以看到彼此，并共享房间内的物品。</p>
 */
public class GameServer implements AutoCloseable
{
    private final int requestedPort;
    private final Database database;
    private final World world;
    private final ExecutorService clientPool = Executors.newCachedThreadPool();
    private final Map<String, ClientHandler> onlinePlayers = new ConcurrentHashMap<String, ClientHandler>();
    private final Set<ClientHandler> handlers = Collections.newSetFromMap(
            new ConcurrentHashMap<ClientHandler, Boolean>());

    private ServerSocket serverSocket;
    private Thread acceptThread;
    private int boundPort;
    private volatile boolean running;

    /**
     * 创建服务器，使用默认世界。
     *
     * @param port 监听端口，0 表示由系统选择空闲端口
     * @param database 账号与设置数据库
     */
    public GameServer(int port, Database database)
    {
        this(port, database, World.createDefault());
    }

    /**
     * 创建服务器。
     *
     * @param port 监听端口，0 表示由系统选择空闲端口
     * @param database 账号与设置数据库
     * @param world 共享世界
     */
    public GameServer(int port, Database database, World world)
    {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 0 and 65535.");
        }
        this.requestedPort = port;
        this.database = Objects.requireNonNull(database, "Database must not be null.");
        this.world = Objects.requireNonNull(world, "World must not be null.");
    }

    /**
     * 启动服务器并开始接受连接。
     *
     * @throws IOException 端口绑定失败
     */
    public synchronized void start() throws IOException
    {
        if (running) {
            return;
        }
        serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress(requestedPort));
        boundPort = serverSocket.getLocalPort();
        running = true;
        acceptThread = new Thread(this::acceptLoop, "zuul-accept-" + boundPort);
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptLoop()
    {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(socket);
                handlers.add(handler);
                try {
                    clientPool.execute(handler);
                }
                catch (RuntimeException ex) {
                    handlers.remove(handler);
                    handler.closeSocket();
                }
            }
            catch (SocketException ex) {
                if (running) {
                    running = false;
                }
                break;
            }
            catch (IOException ex) {
                if (!running) {
                    break;
                }
            }
        }
    }

    /**
     * @return 实际监听端口
     */
    public int getPort()
    {
        return boundPort;
    }

    /**
     * @return 当前已登录玩家数量
     */
    public int getOnlineCount()
    {
        return onlinePlayers.size();
    }

    /**
     * @return 共享世界
     */
    public World getWorld()
    {
        return world;
    }

    /**
     * 等待接受线程结束，通常用于命令行服务器进程。
     *
     * @throws InterruptedException 等待被中断
     */
    public void awaitTermination() throws InterruptedException
    {
        if (acceptThread != null) {
            acceptThread.join();
        }
    }

    @Override
    public void close()
    {
        running = false;
        if (serverSocket != null) {
            try {
                serverSocket.close();
            }
            catch (IOException ignored) {
                // 关闭阶段的异常无需覆盖正常退出。
            }
        }
        for (ClientHandler handler : new ArrayList<ClientHandler>(handlers)) {
            handler.closeSocket();
        }
        clientPool.shutdownNow();
        if (acceptThread != null && acceptThread != Thread.currentThread()) {
            try {
                acceptThread.join(1000);
            }
            catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * 单个客户端连接的处理器。
     */
    private final class ClientHandler implements Runnable
    {
        private final Socket socket;
        private BufferedReader reader;
        private PrintWriter writer;
        private GameSession session;
        private String username;

        private ClientHandler(Socket socket)
        {
            this.socket = socket;
        }

        @Override
        public void run()
        {
            try {
                reader = new BufferedReader(new InputStreamReader(socket.getInputStream(),
                        StandardCharsets.UTF_8));
                writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(),
                        StandardCharsets.UTF_8), true);

                String line;
                while ((line = reader.readLine()) != null) {
                    if (session == null) {
                        handleAuthentication(line);
                    }
                    else if (!handleGameCommand(line)) {
                        break;
                    }
                }
            }
            catch (IOException ignored) {
                // 客户端断开或服务器关闭。
            }
            finally {
                disconnect();
            }
        }

        private void handleAuthentication(String line)
        {
            String[] parts = line.trim().split("\\s+", 3);
            if (parts.length < 3) {
                sendError(WireProtocol.LOGIN + " <username> <password> 或 "
                        + WireProtocol.REGISTER + " <username> <password>");
                return;
            }

            String action = parts[0].toUpperCase(Locale.ROOT);
            String requestedUsername = parts[1];
            String requestedPassword = parts[2];

            if (WireProtocol.REGISTER.equals(action)) {
                try {
                    if (!database.register(requestedUsername, requestedPassword)) {
                        sendError("Username already exists.");
                        return;
                    }
                }
                catch (IllegalArgumentException ex) {
                    sendError(ex.getMessage());
                    return;
                }
                catch (IllegalStateException ex) {
                    sendError("Database error. Please try again.");
                    return;
                }
                login(requestedUsername, requestedPassword);
            }
            else if (WireProtocol.LOGIN.equals(action)) {
                login(requestedUsername, requestedPassword);
            }
            else {
                sendError("Please log in first.");
            }
        }

        private void login(String requestedUsername, String requestedPassword)
        {
            boolean authenticated;
            try {
                authenticated = database.authenticate(requestedUsername, requestedPassword);
            }
            catch (IllegalStateException ex) {
                sendError("Database error. Please try again.");
                return;
            }
            if (!authenticated) {
                sendError("Invalid username or password.");
                return;
            }
            synchronized (onlinePlayers) {
                if (onlinePlayers.containsKey(requestedUsername)) {
                    sendError("That account is already online.");
                    return;
                }
                Player player = world.createPlayer(requestedUsername, World.INITIAL_CARRY_WEIGHT);
                GameSession newSession = new GameSession(world, player);
                session = newSession;
                username = requestedUsername;
                onlinePlayers.put(requestedUsername, this);
            }
            try {
                WireProtocol.writeResponse(writer, NetworkResponse.Status.OK,
                        session.getWelcomeMessage());
            }
            catch (RuntimeException ex) {
                disconnect();
            }
        }

        private boolean handleGameCommand(String line)
        {
            CommandResult result;
            synchronized (world) {
                result = session.execute(Parser.parseLine(line));
            }
            NetworkResponse.Status status = result.isFinished()
                    ? NetworkResponse.Status.BYE : NetworkResponse.Status.OK;
            try {
                WireProtocol.writeResponse(writer, status, result.getOutput());
            }
            catch (RuntimeException ex) {
                return false;
            }
            return !result.isFinished();
        }

        private void sendError(String message)
        {
            WireProtocol.writeResponse(writer, NetworkResponse.Status.ERROR, message);
        }

        private void disconnect()
        {
            if (username != null) {
                onlinePlayers.remove(username, this);
            }
            if (session != null) {
                synchronized (world) {
                    world.removePlayer(session.getPlayer());
                }
            }
            handlers.remove(this);
            closeSocket();
        }

        private void closeSocket()
        {
            try {
                socket.close();
            }
            catch (IOException ignored) {
                // 已关闭。
            }
        }
    }
}
