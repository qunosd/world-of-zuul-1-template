package cn.edu.whut.sept.zuul;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * 面向文本协议的联网客户端，同时供 GUI 客户端和控制台客户端使用。
 */
public class NetworkClient implements Closeable
{
    private static final int CONNECT_TIMEOUT_MILLIS = 5000;
    private static final int READ_TIMEOUT_MILLIS = 10000;

    private final Socket socket;
    private final BufferedReader reader;
    private final PrintWriter writer;

    /**
     * 连接到服务器。
     *
     * @param host 主机名
     * @param port 端口
     * @throws IOException 连接失败
     */
    public NetworkClient(String host, int port) throws IOException
    {
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MILLIS);
        socket.setSoTimeout(READ_TIMEOUT_MILLIS);
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream(),
                StandardCharsets.UTF_8));
        writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(),
                StandardCharsets.UTF_8), true);
    }

    /**
     * 登录。
     *
     * @param username 用户名
     * @param password 密码
     * @return 响应
     * @throws IOException 网络错误
     */
    public synchronized NetworkResponse login(String username, String password) throws IOException
    {
        return request(WireProtocol.loginRequest(username, password));
    }

    /**
     * 注册并登录。
     *
     * @param username 用户名
     * @param password 密码
     * @return 响应
     * @throws IOException 网络错误
     */
    public synchronized NetworkResponse register(String username, String password) throws IOException
    {
        return request(WireProtocol.registerRequest(username, password));
    }

    /**
     * 发送一条游戏命令。
     *
     * @param command 命令文本
     * @return 响应
     * @throws IOException 网络错误
     */
    public synchronized NetworkResponse sendCommand(String command) throws IOException
    {
        return request(command);
    }

    private NetworkResponse request(String text) throws IOException
    {
        String singleLine = text == null ? "" : text.replace('\r', ' ').replace('\n', ' ');
        writer.println(singleLine);
        writer.flush();
        return WireProtocol.readResponse(reader);
    }

    @Override
    public void close() throws IOException
    {
        socket.close();
    }
}
