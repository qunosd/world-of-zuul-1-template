package cn.edu.whut.sept.zuul;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * 服务器与客户端共用的文本协议。
 *
 * <p>请求占一行；响应以状态行开始，以 {@link #END_MARKER} 结束。
 * 这样多行房间描述和物品列表可以作为一帧完整传输。</p>
 */
public final class WireProtocol
{
    public static final String LOGIN = "LOGIN";
    public static final String REGISTER = "REGISTER";
    public static final String END_MARKER = ".__ZUUL_END__";

    private WireProtocol()
    {
    }

    /**
     * 构造登录请求。
     *
     * @param username 用户名
     * @param password 密码
     * @return 请求行
     */
    public static String loginRequest(String username, String password)
    {
        return LOGIN + " " + username + " " + password;
    }

    /**
     * 构造注册请求。
     *
     * @param username 用户名
     * @param password 密码
     * @return 请求行
     */
    public static String registerRequest(String username, String password)
    {
        return REGISTER + " " + username + " " + password;
    }

    /**
     * 写入一帧响应并刷新输出。
     *
     * @param writer 输出
     * @param status 状态
     * @param message 正文
     */
    public static void writeResponse(PrintWriter writer, NetworkResponse.Status status, String message)
    {
        writer.println(status.name());
        String normalised = message == null ? "" : message.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = normalised.split("\n", -1);
        for (String line : lines) {
            writer.println(line);
        }
        writer.println(END_MARKER);
        writer.flush();
    }

    /**
     * 读取一帧响应。
     *
     * @param reader 输入
     * @return 响应
     * @throws IOException 连接中断或帧格式错误
     */
    public static NetworkResponse readResponse(BufferedReader reader) throws IOException
    {
        String statusLine = reader.readLine();
        if (statusLine == null) {
            throw new IOException("Server closed the connection.");
        }

        NetworkResponse.Status status;
        try {
            status = NetworkResponse.Status.valueOf(statusLine.trim());
        }
        catch (IllegalArgumentException ex) {
            throw new IOException("Unrecognised server status: " + statusLine, ex);
        }

        StringBuilder message = new StringBuilder();
        String line;
        boolean first = true;
        while ((line = reader.readLine()) != null) {
            if (END_MARKER.equals(line)) {
                return new NetworkResponse(status, message.toString());
            }
            if (!first) {
                message.append('\n');
            }
            message.append(line);
            first = false;
        }
        throw new IOException("Server closed the connection before the response ended.");
    }
}
