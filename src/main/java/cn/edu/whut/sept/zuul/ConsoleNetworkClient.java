package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.util.Scanner;

/**
 * 控制台联网客户端，用于在不启动图形界面时测试多人服务器。
 */
public final class ConsoleNetworkClient
{
    private ConsoleNetworkClient()
    {
    }

    /**
     * 使用标准输入输出运行客户端。
     *
     * @param host 主机
     * @param port 端口
     */
    public static void run(String host, int port)
    {
        run(host, port, System.in, System.out);
    }

    /**
     * 使用指定输入输出流运行客户端，便于测试。
     *
     * @param host 主机
     * @param port 端口
     * @param input 输入流
     * @param output 输出流
     */
    public static void run(String host, int port, InputStream input, PrintStream output)
    {
        Scanner scanner = new Scanner(input);
        output.println("Connecting to " + host + ":" + port + " ...");
        try (NetworkClient client = new NetworkClient(host, port)) {
            NetworkResponse response = authenticate(client, scanner, output);
            if (response == null || !response.isOk()) {
                output.println("Login failed. Bye.");
                return;
            }
            output.println(response.getMessage());
            while (true) {
                output.print("> ");
                output.flush();
                if (!scanner.hasNextLine()) {
                    break;
                }
                String line = scanner.nextLine().trim();
                if (line.isEmpty()) {
                    continue;
                }
                response = client.sendCommand(line);
                if (!response.getMessage().isEmpty()) {
                    output.println(response.getMessage());
                }
                if (response.isBye()) {
                    break;
                }
            }
        }
        catch (IOException ex) {
            output.println("Network error: " + ex.getMessage());
        }
    }

    private static NetworkResponse authenticate(NetworkClient client, Scanner scanner,
            PrintStream output) throws IOException
    {
        for (int attempt = 0; attempt < 3; attempt++) {
            output.print("Username: ");
            output.flush();
            if (!scanner.hasNextLine()) {
                return null;
            }
            String username = scanner.nextLine().trim();
            output.print("Password: ");
            output.flush();
            if (!scanner.hasNextLine()) {
                return null;
            }
            String password = scanner.nextLine();
            output.print("Create new account? (y/N): ");
            output.flush();
            if (!scanner.hasNextLine()) {
                return null;
            }
            boolean register = scanner.nextLine().trim().equalsIgnoreCase("y");
            NetworkResponse response = register
                    ? client.register(username, password) : client.login(username, password);
            if (response.isOk()) {
                return response;
            }
            output.println(response.getMessage());
        }
        return null;
    }
}
