package cn.edu.whut.sept.zuul;

import java.awt.Frame;
import java.awt.GridLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/**
 * 图形界面的设置对话框。
 */
public final class SettingsDialog
{
    private SettingsDialog()
    {
    }

    /**
     * 显示设置对话框。
     *
     * @param owner 父窗口
     * @param current 当前设置
     * @return 新设置；取消时返回 {@code null}
     */
    public static UserSettings show(Frame owner, UserSettings current)
    {
        JSpinner fontSize = new JSpinner(new SpinnerNumberModel(current.getFontSize(),
                UserSettings.MIN_FONT_SIZE, UserSettings.MAX_FONT_SIZE, 1));
        JComboBox<String> theme = new JComboBox<String>(
                new String[] {UserSettings.THEME_LIGHT, UserSettings.THEME_DARK});
        theme.setSelectedItem(current.getTheme());

        JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
        panel.add(new JLabel("字体大小（" + UserSettings.MIN_FONT_SIZE + "—"
                + UserSettings.MAX_FONT_SIZE + "）"));
        panel.add(fontSize);
        panel.add(new JLabel("主题"));
        panel.add(theme);

        int answer = JOptionPane.showConfirmDialog(owner, panel, "界面设置",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return null;
        }
        return new UserSettings((Integer) fontSize.getValue(), (String) theme.getSelectedItem());
    }
}
