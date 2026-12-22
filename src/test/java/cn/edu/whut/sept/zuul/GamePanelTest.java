package cn.edu.whut.sept.zuul;

import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GamePanelTest
{
    @Test
    void shouldCreateSwingPanelAndRenderLocalEndpoint() throws Exception
    {
        GameSession session = GameSession.newLocalGame("Tester");
        LocalGameEndpoint endpoint = new LocalGameEndpoint(session);
        AtomicReference<GamePanel> reference = new AtomicReference<GamePanel>();

        SwingUtilities.invokeAndWait(() -> reference.set(new GamePanel(endpoint,
                UserSettings.defaults(), session.getWelcomeMessage(),
                null, () -> { }, () -> { })));

        GamePanel panel = reference.get();
        assertTrue(panel.getOutputText().contains("Welcome to the World of Zuul!"));
        assertTrue(panel.getOutputText().contains("book"));

        SwingUtilities.invokeAndWait(() -> {
            panel.applySettings(new UserSettings(20, UserSettings.THEME_DARK));
            panel.appendOutput("extra line");
        });
        assertTrue(panel.getOutputText().contains("extra line"));
    }

    @Test
    void shouldExposeLocalEndpointState()
    {
        LocalGameEndpoint endpoint = new LocalGameEndpoint(GameSession.newLocalGame("Tester"));

        assertTrue(endpoint.isLocal());
        assertTrue(endpoint.send("look").getOutput().contains("book"));
        assertFalse(endpoint.exportState().isEmpty());
    }
}
