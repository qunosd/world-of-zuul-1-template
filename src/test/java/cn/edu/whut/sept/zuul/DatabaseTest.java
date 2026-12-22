package cn.edu.whut.sept.zuul;

import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseTest
{
    @TempDir
    Path tempDir;

    private Database database;

    @BeforeEach
    void setUp()
    {
        database = new Database("jdbc:sqlite:" + tempDir.resolve("zuul.db"));
    }

    @AfterEach
    void tearDown()
    {
        database.close();
    }

    @Test
    void shouldRegisterAndAuthenticateAccount()
    {
        assertTrue(database.register("alice", "secret123"));
        assertTrue(database.accountExists("alice"));
        assertTrue(database.authenticate("alice", "secret123"));
        assertFalse(database.authenticate("alice", "wrong-password"));
        assertFalse(database.authenticate("nobody", "secret123"));
    }

    @Test
    void shouldRejectDuplicateAndInvalidCredentials()
    {
        assertTrue(database.register("alice", "secret123"));
        assertFalse(database.register("alice", "another123"));

        assertThrows(IllegalArgumentException.class,
                () -> database.register("ab", "secret123"));
        assertThrows(IllegalArgumentException.class,
                () -> database.register("bad name", "secret123"));
        assertThrows(IllegalArgumentException.class,
                () -> database.register("bobby", "123"));
        assertFalse(database.authenticate("ab", "secret123"));
    }

    @Test
    void shouldPersistAndLoadUserSettings()
    {
        assertEquals(UserSettings.DEFAULT_FONT_SIZE,
                database.loadSettings("local").getFontSize());
        assertEquals(UserSettings.THEME_LIGHT,
                database.loadSettings("local").getTheme());

        UserSettings updated = new UserSettings(22, UserSettings.THEME_DARK);
        database.saveSettings("local", updated);
        UserSettings loaded = database.loadSettings("local");

        assertEquals(22, loaded.getFontSize());
        assertEquals(UserSettings.THEME_DARK, loaded.getTheme());
        assertTrue(loaded.isDarkTheme());
    }

    @Test
    void shouldSaveLoadAndDeleteGameState()
    {
        assertTrue(database.loadGame("local").isEmpty());

        String state = "version=1\nplayerName=Player\n";
        database.saveGame("local", state);
        Optional<String> loaded = database.loadGame("local");

        assertTrue(loaded.isPresent());
        assertEquals(state, loaded.get());

        database.deleteGame("local");
        assertTrue(database.loadGame("local").isEmpty());
    }
}
