package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserSettingsTest
{
    @Test
    void shouldProvideDefaults()
    {
        UserSettings settings = UserSettings.defaults();

        assertEquals(UserSettings.DEFAULT_FONT_SIZE, settings.getFontSize());
        assertEquals(UserSettings.THEME_LIGHT, settings.getTheme());
        assertFalse(settings.isDarkTheme());
    }

    @Test
    void shouldStoreDarkThemeAndFontSize()
    {
        UserSettings settings = new UserSettings(20, "DARK");

        assertEquals(20, settings.getFontSize());
        assertEquals(UserSettings.THEME_DARK, settings.getTheme());
        assertTrue(settings.isDarkTheme());
    }

    @Test
    void shouldRejectInvalidValues()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new UserSettings(UserSettings.MIN_FONT_SIZE - 1, UserSettings.THEME_LIGHT));
        assertThrows(IllegalArgumentException.class,
                () -> new UserSettings(UserSettings.MAX_FONT_SIZE + 1, UserSettings.THEME_LIGHT));
        assertThrows(IllegalArgumentException.class, () -> new UserSettings(15, "neon"));
        assertThrows(NullPointerException.class, () -> new UserSettings(15, null));
    }
}
