package cn.edu.whut.sept.zuul;

import java.io.IOException;

/**
 * 应用程序入口。
 *
 * <p>不带参数时启动原始命令行单机模式；其他模式通过参数选择：
 * {@code --gui}、{@code --server [port]}、{@code --client [host] [port]}。</p>
 */
public class Main
{
    private static final int DEFAULT_PORT = 4444;

    /**
     * 启动 World of Zuul。
     *
     * @param args 命令行参数
     */
    public static void main(String[] args)
    {
        try {
            if (args.length == 0 || "--cli".equals(args[0])) {
                new Game().play();
            }
            else if ("--gui".equals(args[0])) {
                GuiApplication.launch(Database.openDefault());
            }
            else if ("--server".equals(args[0])) {
                runServer(parsePort(args, 1));
            }
            else if ("--client".equals(args[0])) {
                runClient(args);
            }
            else if ("--help".equals(args[0]) || "-h".equals(args[0])) {
                printUsage();
            }
            else {
                System.err.println("Unknown option: " + args[0]);
                printUsage();
            }
        }
        catch (IllegalArgumentException ex) {
            System.err.println("Error: " + ex.getMessage());
            printUsage();
        }
    }

    private static int parsePort(String[] args, int index)
    {
        if (args.length <= index) {
            return DEFAULT_PORT;
        }
        try {
            int port = Integer.parseInt(args[index]);
            if (port < 0 || port > 65535) {
                throw new NumberFormatException("port range");
            }
            return port;
        }
        catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Port must be a number between 0 and 65535.");
        }
    }

    private static void runServer(int port)
    {
        try (Database database = Database.openDefault();
                GameServer server = new GameServer(port, database)) {
            server.start();
            System.out.println("World of Zuul server is listening on port " + server.getPort());
            System.out.println("Press Ctrl+C to stop.");
            Runtime.getRuntime().addShutdownHook(new Thread(server::close));
            server.awaitTermination();
        }
        catch (IOException ex) {
            System.err.println("Cannot start server: " + ex.getMessage());
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private static void runClient(String[] args)
    {
        String host = args.length > 1 ? args[1] : "localhost";
        int port = parsePort(args, 2);
        ConsoleNetworkClient.run(host, port);
    }

    private static void printUsage()
    {
        System.out.println("Usage:");
        System.out.println("  java -jar world-of-zuul-1.0.0.jar");
        System.out.println("      Original single-player console mode");
        System.out.println("  java -jar world-of-zuul-1.0.0.jar --cli");
        System.out.println("      Same as no arguments");
        System.out.println("  java -jar world-of-zuul-1.0.0.jar --gui");
        System.out.println("      Swing GUI: local/online game, embedded server, settings and saves");
        System.out.println("  java -jar world-of-zuul-1.0.0.jar --server [port]");
        System.out.println("      Start the online multiplayer server (default port " + DEFAULT_PORT + ")");
        System.out.println("  java -jar world-of-zuul-1.0.0.jar --client [host] [port]");
        System.out.println("      Start the console network client (default localhost:" + DEFAULT_PORT + ")");
    }
}
