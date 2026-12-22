package cn.edu.whut.sept.zuul;

import java.awt.Frame;
import java.awt.GridLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * 网络游戏登录/注册对话框。
 */
public final class NetworkLoginDialog extends JDialog
{
    private static final long serialVersionUID = 1L;

    private final JTextField hostField = new JTextField("localhost");
    private final JTextField portField = new JTextField("4444");
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JCheckBox registerBox = new JCheckBox("注册新账号（注册后直接登录）");
    private LoginRequest request;

    private NetworkLoginDialog(Frame owner)
    {
        super(owner, "网络游戏登录", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.add(new JLabel("服务器地址"));
        form.add(hostField);
        form.add(new JLabel("端口"));
        form.add(portField);
        form.add(new JLabel("用户名（3—20 位字母、数字或下划线）"));
        form.add(usernameField);
        form.add(new JLabel("密码（6—72 位）"));
        form.add(passwordField);
        form.add(registerBox);

        JButton submit = new JButton("登录 / 注册");
        JButton cancel = new JButton("取消");
        submit.addActionListener(event -> submit());
        cancel.addActionListener(event -> dispose());
        JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
        buttons.add(submit);
        buttons.add(cancel);

        JPanel content = new JPanel(new GridLayout(0, 1, 8, 8));
        content.add(form);
        content.add(buttons);
        setContentPane(content);
        getRootPane().setDefaultButton(submit);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    /**
     * 显示对话框。
     *
     * @param owner 父窗口
     * @return 登录请求；取消时返回 {@code null}
     */
    public static LoginRequest show(Frame owner)
    {
        NetworkLoginDialog dialog = new NetworkLoginDialog(owner);
        dialog.setVisible(true);
        return dialog.request;
    }

    private void submit()
    {
        String host = hostField.getText().trim();
        String portText = portField.getText().trim();
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (host.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入服务器地址。", "输入错误",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        int port;
        try {
            port = Integer.parseInt(portText);
            if (port < 1 || port > 65535) {
                throw new NumberFormatException("port range");
            }
        }
        catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "端口必须是 1—65535 的数字。", "输入错误",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!Database.isValidUsername(username)) {
            JOptionPane.showMessageDialog(this,
                    "用户名必须为 3—20 位字母、数字或下划线。", "输入错误",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!Database.isValidPassword(password)) {
            JOptionPane.showMessageDialog(this,
                    "密码必须为 6—72 位，且不能包含换行。", "输入错误",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        request = new LoginRequest(host, port, username, password, registerBox.isSelected());
        dispose();
    }

    /**
     * 登录请求数据。
     */
    public static final class LoginRequest
    {
        private final String host;
        private final int port;
        private final String username;
        private final String password;
        private final boolean register;

        private LoginRequest(String host, int port, String username, String password, boolean register)
        {
            this.host = host;
            this.port = port;
            this.username = username;
            this.password = password;
            this.register = register;
        }

        public String getHost()
        {
            return host;
        }

        public int getPort()
        {
            return port;
        }

        public String getUsername()
        {
            return username;
        }

        public String getPassword()
        {
            return password;
        }

        public boolean isRegister()
        {
            return register;
        }
    }
}
