package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * 图形界面的游戏面板。控制按钮和命令输入框都会把英文命令发送给后端。
 */
public class GamePanel extends JPanel
{
    private final GameEndpoint endpoint;
    private final Runnable onHome;
    private final JTextArea outputArea = new JTextArea();
    private final JTextField inputField = new JTextField();
    private final JButton sendButton = new JButton("发送");
    private final JButton saveButton = new JButton("保存游戏");
    private final JLabel headerLabel = new JLabel();
    private final List<JButton> commandButtons = new ArrayList<JButton>();
    private final Runnable onSettings;
    private boolean busy;

    /**
     * 创建游戏面板。
     *
     * @param endpoint 游戏后端
     * @param settings 用户界面设置
     * @param initialOutput 初始输出
     * @param onSave 保存回调；网络游戏传 {@code null}
     * @param onSettings 设置回调
     * @param onHome 返回主菜单回调
     */
    public GamePanel(GameEndpoint endpoint, UserSettings settings, String initialOutput,
            Runnable onSave, Runnable onSettings, Runnable onHome)
    {
        this.endpoint = endpoint;
        this.onSettings = onSettings;
        this.onHome = onHome;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        headerLabel.setText("World of Zuul — " + endpoint.getDisplayName()
                + (endpoint.isLocal() ? "（本地单机）" : "（在线多人）"));
        add(headerLabel, BorderLayout.NORTH);

        outputArea.setEditable(false);
        outputArea.setLineWrap(true);
        outputArea.setWrapStyleWord(true);
        outputArea.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(new JScrollPane(outputArea), BorderLayout.CENTER);

        JPanel south = new JPanel();
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.add(buildNavigationRow());
        south.add(buildActionRow(onSave));
        south.add(buildInputRow());
        add(south, BorderLayout.SOUTH);

        applySettings(settings);
        appendOutput(initialOutput);
    }

    private JPanel buildNavigationRow()
    {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 4));
        row.add(commandButton("北 ↑", "go north"));
        row.add(commandButton("东 →", "go east"));
        row.add(commandButton("南 ↓", "go south"));
        row.add(commandButton("西 ←", "go west"));
        row.add(commandButton("查看 look", "look"));
        row.add(commandButton("物品 items", "items"));
        row.add(commandButton("返回 back", "back"));
        row.add(commandButton("帮助 help", "help"));
        row.add(commandButton("玩家 who", "who"));
        return row;
    }

    private JPanel buildActionRow(Runnable onSave)
    {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 4));
        row.add(actionButton("拿取…", () -> promptItem("拿取物品", "take ")));
        row.add(actionButton("放下…", () -> promptItem("放下物品", "drop ")));
        row.add(actionButton("吃掉…", () -> promptItem("吃掉物品", "eat ")));

        saveButton.addActionListener(event -> {
            if (onSave != null) {
                onSave.run();
            }
        });
        saveButton.setEnabled(onSave != null);
        row.add(saveButton);

        JButton settingsButton = new JButton("设置");
        settingsButton.addActionListener(event -> onSettings.run());
        row.add(settingsButton);

        JButton homeButton = new JButton("主菜单");
        homeButton.addActionListener(event -> leaveWithConfirmation());
        row.add(homeButton);
        return row;
    }

    private JPanel buildInputRow()
    {
        inputField.addActionListener(event -> sendFromInput());
        sendButton.addActionListener(event -> sendFromInput());

        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.add(new JLabel("命令： "), BorderLayout.WEST);
        row.add(inputField, BorderLayout.CENTER);
        row.add(sendButton, BorderLayout.EAST);
        return row;
    }

    private JButton commandButton(String label, String command)
    {
        JButton button = new JButton(label);
        button.addActionListener(event -> sendCommand(command));
        commandButtons.add(button);
        return button;
    }

    private JButton actionButton(String label, Runnable action)
    {
        JButton button = new JButton(label);
        button.addActionListener(event -> action.run());
        commandButtons.add(button);
        return button;
    }

    private void promptItem(String title, String commandPrefix)
    {
        String item = (String) JOptionPane.showInputDialog(this,
                "请输入物品名称（例如 book）：", title,
                JOptionPane.QUESTION_MESSAGE, null, null, "");
        if (item != null && !item.trim().isEmpty()) {
            sendCommand(commandPrefix + item.trim());
        }
    }

    private void sendFromInput()
    {
        String command = inputField.getText();
        inputField.setText("");
        sendCommand(command);
    }

    /**
     * 发送一条命令。网络请求在后台线程执行，避免阻塞 Swing 事件线程。
     *
     * @param command 命令文本
     */
    public void sendCommand(String command)
    {
        if (command == null || command.trim().isEmpty() || busy) {
            return;
        }
        String trimmed = command.trim();
        appendOutput("> " + trimmed);
        setBusy(true);

        new SwingWorker<CommandResult, Void>()
        {
            @Override
            protected CommandResult doInBackground() throws Exception
            {
                return endpoint.send(trimmed);
            }

            @Override
            protected void done()
            {
                CommandResult result = null;
                try {
                    result = get();
                    appendOutput(result.getOutput());
                }
                catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    appendOutput("Interrupted while waiting for the server.");
                }
                catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    appendOutput("ERROR: " + cause.getMessage());
                }
                finally {
                    setBusy(false);
                }

                if (result != null && result.isFinished()) {
                    onHome.run();
                }
                else {
                    inputField.requestFocusInWindow();
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy)
    {
        this.busy = busy;
        inputField.setEnabled(!busy);
        sendButton.setEnabled(!busy);
        for (JButton button : commandButtons) {
            button.setEnabled(!busy);
        }
    }

    private void leaveWithConfirmation()
    {
        int answer = JOptionPane.showConfirmDialog(this,
                "返回主菜单？未保存的本地进度会丢失。", "返回主菜单",
                JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            onHome.run();
        }
    }

    /**
     * 在输出区域追加一段文本。
     *
     * @param text 文本
     */
    public void appendOutput(String text)
    {
        if (text == null || text.isEmpty()) {
            return;
        }
        outputArea.append(text);
        if (!text.endsWith("\n")) {
            outputArea.append("\n");
        }
        outputArea.setCaretPosition(outputArea.getDocument().getLength());
    }

    /**
     * 应用字体和配色设置。
     *
     * @param settings 设置
     */
    public void applySettings(UserSettings settings)
    {
        Font font = new Font(Font.MONOSPACED, Font.PLAIN, settings.getFontSize());
        outputArea.setFont(font);
        inputField.setFont(font);

        Color background = settings.isDarkTheme()
                ? new Color(30, 32, 36) : new Color(248, 249, 250);
        Color foreground = settings.isDarkTheme()
                ? new Color(230, 230, 230) : new Color(20, 20, 20);
        outputArea.setBackground(background);
        outputArea.setForeground(foreground);
        outputArea.setCaretColor(foreground);
        inputField.setBackground(background);
        inputField.setForeground(foreground);
        inputField.setCaretColor(foreground);
        setBackground(background);
        headerLabel.setForeground(foreground);
        SwingUtilities.invokeLater(inputField::requestFocusInWindow);
    }

    /**
     * @return 当前输出文本，便于测试
     */
    public String getOutputText()
    {
        return outputArea.getText();
    }
}
