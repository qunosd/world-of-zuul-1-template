package cn.edu.whut.sept.zuul;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;

/**
 * World of Zuul 的 Swing 图形界面应用。
 *
 * <p>支持本地新游戏、读取数据库存档、界面设置、连接远程服务器、
 * 以及在图形界面内启动一个本机服务器。</p>
 */
public final class GuiApplication extends JFrame
{
    private static final long serialVersionUID = 1L;
    private static final int EMBEDDED_SERVER_PORT = 4444;

    private final Database database;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final JLabel serverStatus = new JLabel("本机服务器：未启动");
    private GameServer embeddedServer;
    private GameEndpoint endpoint;
    private GamePanel gamePanel;
    private UserSettings currentSettings;
    private String currentProfile = LocalGameEndpoint.LOCAL_PROFILE;

    private GuiApplication(Database database)
    {
        super("World of Zuul");
        this.database = Objects.requireNonNull(database, "Database must not be null.");
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter()
        {
            @Override
            public void windowClosing(WindowEvent event)
            {
                shutdown();
            }
        });
        setMinimumSize(new Dimension(820, 620));
        setSize(1040, 780);
        cards.add(createHomePanel(), "home");
        setContentPane(cards);
        cardLayout.show(cards, "home");
        setLocationRelativeTo(null);
    }

    /**
     * 在 Swing 事件线程中启动图形界面。
     *
     * @param database 已打开的数据库
     */
    public static void launch(Database database)
    {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("图形界面需要桌面环境；可使用 --help 查看命令行模式。");
            database.close();
            return;
        }
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        }
        catch (Exception ignored) {
            // 使用默认 Swing 外观。
        }
        SwingUtilities.invokeLater(() -> new GuiApplication(database).setVisible(true));
    }

    private JPanel createHomePanel()
    {
        JPanel panel = new JPanel(new GridBagLayout());
        Box content = Box.createVerticalBox();

        JLabel title = new JLabel("World of Zuul");
        title.setFont(new Font("Serif", Font.BOLD, 40));
        title.setAlignmentX(CENTER_ALIGNMENT);
        JLabel subtitle = new JLabel("物品 · 玩家 · 传送 · 在线多人 · 图形界面 · 数据库");
        subtitle.setAlignmentX(CENTER_ALIGNMENT);

        content.add(Box.createVerticalStrut(32));
        content.add(title);
        content.add(Box.createVerticalStrut(8));
        content.add(subtitle);
        content.add(Box.createVerticalStrut(28));

        JButton local = menuButton("本地游戏（新开始）", () -> startLocal(false));
        JButton load = menuButton("继续本地存档", () -> startLocal(true));
        JButton network = menuButton("网络游戏（登录 / 注册）", this::startNetwork);
        JButton server = menuButton("启动本机服务器（端口 " + EMBEDDED_SERVER_PORT + "）",
                this::startEmbeddedServer);
        JButton settings = menuButton("界面设置", this::changeHomeSettings);
        JButton exit = menuButton("退出", this::shutdown);
        content.add(local);
        content.add(Box.createVerticalStrut(8));
        content.add(load);
        content.add(Box.createVerticalStrut(8));
        content.add(network);
        content.add(Box.createVerticalStrut(8));
        content.add(server);
        content.add(Box.createVerticalStrut(8));
        content.add(settings);
        content.add(Box.createVerticalStrut(8));
        content.add(exit);
        content.add(Box.createVerticalStrut(16));
        serverStatus.setAlignmentX(CENTER_ALIGNMENT);
        content.add(serverStatus);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(10, 10, 10, 10);
        panel.add(content, constraints);
        return panel;
    }

    private JButton menuButton(String text, Runnable action)
    {
        JButton button = new JButton(text);
        button.setAlignmentX(CENTER_ALIGNMENT);
        button.setMaximumSize(new Dimension(360, 40));
        button.setPreferredSize(new Dimension(360, 40));
        button.addActionListener(event -> action.run());
        return button;
    }

    private void startLocal(boolean load)
    {
        UserSettings settings = database.loadSettings(LocalGameEndpoint.LOCAL_PROFILE);
        GameSession session;
        String initialOutput;
        if (load) {
            Optional<String> saved = database.loadGame(LocalGameEndpoint.LOCAL_PROFILE);
            if (saved.isEmpty()) {
                showInformation("没有找到本地存档。请先开始游戏并点击“保存游戏”。");
                return;
            }
            try {
                session = GameStateCodec.decode(saved.get());
                initialOutput = "Loaded saved game.\n\n" + session.getWelcomeMessage();
            }
            catch (IllegalArgumentException ex) {
                showError("读取存档失败：" + ex.getMessage());
                return;
            }
        }
        else {
            session = GameSession.newLocalGame("Player");
            initialOutput = session.getWelcomeMessage();
        }
        showGame(new LocalGameEndpoint(session), settings, initialOutput);
    }

    private void startNetwork()
    {
        NetworkLoginDialog.LoginRequest request = NetworkLoginDialog.show(this);
        if (request == null) {
            return;
        }

        NetworkClient client = null;
        boolean transferred = false;
        try {
            client = new NetworkClient(request.getHost(), request.getPort());
            NetworkResponse response = request.isRegister()
                    ? client.register(request.getUsername(), request.getPassword())
                    : client.login(request.getUsername(), request.getPassword());
            if (!response.isOk()) {
                showError("登录失败：" + response.getMessage());
                return;
            }
            UserSettings settings = database.loadSettings(request.getUsername());
            showGame(new NetworkGameEndpoint(client, request.getUsername()),
                    settings, response.getMessage());
            transferred = true;
        }
        catch (IOException ex) {
            showError("无法连接服务器：" + ex.getMessage());
        }
        finally {
            if (client != null && !transferred) {
                try {
                    client.close();
                }
                catch (IOException ignored) {
                    // 忽略关闭失败。
                }
            }
        }
    }

    private void showGame(GameEndpoint backend, UserSettings settings, String initialOutput)
    {
        closeCurrentGame();
        endpoint = backend;
        currentSettings = settings;
        currentProfile = backend.isLocal()
                ? LocalGameEndpoint.LOCAL_PROFILE : backend.getDisplayName();
        Runnable saveAction = backend.isLocal() ? this::saveLocalGame : null;
        gamePanel = new GamePanel(backend, settings, initialOutput,
                saveAction, this::changeGameSettings, this::returnHome);
        cards.add(gamePanel, "game");
        cardLayout.show(cards, "game");
    }

    private void saveLocalGame()
    {
        if (!(endpoint instanceof LocalGameEndpoint)) {
            return;
        }
        try {
            database.saveGame(LocalGameEndpoint.LOCAL_PROFILE,
                    ((LocalGameEndpoint) endpoint).exportState());
            gamePanel.appendOutput("Game saved to database.");
        }
        catch (RuntimeException ex) {
            showError("保存失败：" + ex.getMessage());
        }
    }

    private void changeGameSettings()
    {
        UserSettings updated = SettingsDialog.show(this, currentSettings);
        if (updated == null) {
            return;
        }
        currentSettings = updated;
        currentProfile = endpoint != null && !endpoint.isLocal()
                ? endpoint.getDisplayName() : LocalGameEndpoint.LOCAL_PROFILE;
        database.saveSettings(currentProfile, updated);
        if (gamePanel != null) {
            gamePanel.applySettings(updated);
        }
    }

    private void changeHomeSettings()
    {
        UserSettings current = database.loadSettings(LocalGameEndpoint.LOCAL_PROFILE);
        UserSettings updated = SettingsDialog.show(this, current);
        if (updated != null) {
            database.saveSettings(LocalGameEndpoint.LOCAL_PROFILE, updated);
            currentSettings = updated;
            showInformation("设置已保存，将在本地游戏窗口中生效。");
        }
    }

    private void returnHome()
    {
        closeCurrentGame();
        currentProfile = LocalGameEndpoint.LOCAL_PROFILE;
        cardLayout.show(cards, "home");
    }

    private void closeCurrentGame()
    {
        if (endpoint != null) {
            try {
                endpoint.close();
            }
            catch (IOException ignored) {
                // 客户端已断开。
            }
            endpoint = null;
        }
        if (gamePanel != null) {
            cards.remove(gamePanel);
            gamePanel = null;
        }
    }

    private void startEmbeddedServer()
    {
        if (embeddedServer != null) {
            showInformation("本机服务器已经运行，端口为 " + embeddedServer.getPort()
                    + "。请使用“网络游戏”连接 localhost:" + embeddedServer.getPort() + "。");
            return;
        }
        try {
            GameServer server = new GameServer(EMBEDDED_SERVER_PORT, database);
            server.start();
            embeddedServer = server;
            serverStatus.setText("本机服务器：运行中，端口 " + server.getPort());
        }
        catch (IOException ex) {
            showError("无法启动本机服务器：" + ex.getMessage());
        }
    }

    private void showInformation(String message)
    {
        JOptionPane.showMessageDialog(this, message, "World of Zuul",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message)
    {
        JOptionPane.showMessageDialog(this, message, "错误", JOptionPane.ERROR_MESSAGE);
    }

    private void shutdown()
    {
        closeCurrentGame();
        if (embeddedServer != null) {
            embeddedServer.close();
            embeddedServer = null;
        }
        database.close();
        dispose();
    }

    /**
     * 供内部测试或扩展使用的数据库访问。
     *
     * @return 数据库
     */
    Database getDatabase()
    {
        return database;
    }

    /**
     * @return 主窗口
     */
    Frame getFrame()
    {
        return this;
    }
}
