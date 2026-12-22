package cn.edu.whut.sept.zuul;

import java.util.Locale;
import java.util.Objects;

/**
 * 用户界面设置，保存在数据库中。
 */
public final class UserSettings
{
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";
    public static final int MIN_FONT_SIZE = 12;
    public static final int MAX_FONT_SIZE = 32;
    public static final int DEFAULT_FONT_SIZE = 15;

    private final int fontSize;
    private final String theme;

    /**
     * 创建设置。
     *
     * @param fontSize 字体大小
     * @param theme 主题，{@code light} 或 {@code dark}
     */
    public UserSettings(int fontSize, String theme)
    {
        if (fontSize < MIN_FONT_SIZE || fontSize > MAX_FONT_SIZE) {
            throw new IllegalArgumentException("Font size must be between "
                    + MIN_FONT_SIZE + " and " + MAX_FONT_SIZE + ".");
        }
        String normalisedTheme = Objects.requireNonNull(theme, "Theme must not be null.")
                .trim().toLowerCase(Locale.ROOT);
        if (!THEME_LIGHT.equals(normalisedTheme) && !THEME_DARK.equals(normalisedTheme)) {
            throw new IllegalArgumentException("Theme must be light or dark.");
        }
        this.fontSize = fontSize;
        this.theme = normalisedTheme;
    }

    /**
     * @return 默认设置
     */
    public static UserSettings defaults()
    {
        return new UserSettings(DEFAULT_FONT_SIZE, THEME_LIGHT);
    }

    /**
     * @return 字体大小
     */
    public int getFontSize()
    {
        return fontSize;
    }

    /**
     * @return 主题名称
     */
    public String getTheme()
    {
        return theme;
    }

    /**
     * @return 是否为深色主题
     */
    public boolean isDarkTheme()
    {
        return THEME_DARK.equals(theme);
    }
}
