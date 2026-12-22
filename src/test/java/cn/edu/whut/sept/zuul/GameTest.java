package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest
{
    private Game game;

    @BeforeEach
    void setUp()
    {
        game = new Game();
    }

    private Command command(CommandWord word, String secondWord)
    {
        return new Command(word, secondWord);
    }

    private String execute(Command... commands)
    {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            for (Command command : commands) {
                game.processCommand(command);
            }
        }
        finally {
            System.setOut(originalOut);
        }
        return output.toString(StandardCharsets.UTF_8);
    }

    @Test
    void shouldStartOutsideWithItemsAndInitialCapacity()
    {
        assertEquals("outside the main entrance of the university",
                game.getPlayer().getCurrentRoom().getShortDescription());
        assertEquals(5, game.getPlayer().getMaxCarryWeight());
        assertTrue(game.getPlayer().getCurrentRoom().hasItem("book"));
    }

    @Test
    void shouldShowNewCommandsInHelp()
    {
        String output = execute(command(CommandWord.HELP, null));

        assertTrue(output.contains("look"));
        assertTrue(output.contains("back"));
        assertTrue(output.contains("take"));
        assertTrue(output.contains("drop"));
        assertTrue(output.contains("items"));
        assertTrue(output.contains("eat"));
    }

    @Test
    void shouldLookAtCurrentRoom()
    {
        String output = execute(command(CommandWord.LOOK, null));

        assertTrue(output.contains("outside the main entrance of the university"));
        assertTrue(output.contains("Items:"));
        assertTrue(output.contains("book"));
    }

    @Test
    void shouldTakeAndDropAnItem()
    {
        String takeOutput = execute(command(CommandWord.TAKE, "book"));

        assertTrue(takeOutput.contains("You take the book."));
        assertTrue(game.getPlayer().hasItem("book"));
        assertEquals(2, game.getPlayer().getCurrentWeight());
        assertFalse(game.getPlayer().getCurrentRoom().hasItem("book"));

        String dropOutput = execute(command(CommandWord.DROP, "book"));

        assertTrue(dropOutput.contains("You drop the book."));
        assertFalse(game.getPlayer().hasItem("book"));
        assertTrue(game.getPlayer().getCurrentRoom().hasItem("book"));
    }

    @Test
    void shouldRejectItemThatExceedsWeightLimit()
    {
        execute(command(CommandWord.TAKE, "book"));
        execute(command(CommandWord.GO, "east"));
        execute(command(CommandWord.TAKE, "lantern"));
        execute(command(CommandWord.GO, "west"));
        execute(command(CommandWord.GO, "west"));

        String output = execute(command(CommandWord.TAKE, "mug"));

        assertTrue(output.contains("You cannot carry the mug"));
        assertTrue(game.getPlayer().getCurrentRoom().hasItem("mug"));
        assertEquals(4, game.getPlayer().getCurrentWeight());
    }

    @Test
    void shouldRejectNonPickableItem()
    {
        execute(command(CommandWord.GO, "south"));
        execute(command(CommandWord.GO, "east"));

        String output = execute(command(CommandWord.TAKE, "server"));

        assertTrue(output.contains("You cannot pick up the server."));
        assertTrue(game.getPlayer().getCurrentRoom().hasItem("server"));
    }

    @Test
    void shouldReportRoomAndPlayerItemsWithTotals()
    {
        execute(command(CommandWord.GO, "south"));

        String output = execute(command(CommandWord.ITEMS, null));

        assertTrue(output.contains("Items in this room:"));
        assertTrue(output.contains("key"));
        assertTrue(output.contains("cookie"));
        assertTrue(output.contains("Total weight in room: 2 kg"));
        assertTrue(output.contains("Total carried weight: 0/5 kg"));
    }

    @Test
    void shouldEatMagicCookieAndIncreaseCapacity()
    {
        execute(command(CommandWord.GO, "south"));
        execute(command(CommandWord.TAKE, "cookie"));

        String output = execute(command(CommandWord.EAT, "cookie"));

        assertTrue(output.contains("Your carrying capacity increases by 5 kg to 10 kg."));
        assertEquals(10, game.getPlayer().getMaxCarryWeight());
        assertFalse(game.getPlayer().hasItem("cookie"));
    }

    @Test
    void shouldRejectEatingNonMagicItem()
    {
        execute(command(CommandWord.GO, "south"));
        execute(command(CommandWord.TAKE, "key"));

        String output = execute(command(CommandWord.EAT, "key"));

        assertTrue(output.contains("You cannot eat the key."));
        assertTrue(game.getPlayer().hasItem("key"));
    }

    @Test
    void shouldBackTrackThroughMultipleRooms()
    {
        String startOutput = execute(command(CommandWord.BACK, null));
        assertTrue(startOutput.contains("already at the start"));

        execute(command(CommandWord.GO, "south"));
        execute(command(CommandWord.GO, "east"));

        String firstBack = execute(command(CommandWord.BACK, null));
        assertTrue(firstBack.contains("in a computing lab"));
        assertEquals("in a computing lab",
                game.getPlayer().getCurrentRoom().getShortDescription());

        String secondBack = execute(command(CommandWord.BACK, null));
        assertTrue(secondBack.contains("outside the main entrance of the university"));
        assertEquals("outside the main entrance of the university",
                game.getPlayer().getCurrentRoom().getShortDescription());
    }

    @Test
    void shouldTeleportWhenEnteringPortal()
    {
        String output = execute(command(CommandWord.GO, "north"));

        assertTrue(output.contains("The portal hums"));
        assertEquals("in a computing lab",
                game.getPlayer().getCurrentRoom().getShortDescription());

        String backOutput = execute(command(CommandWord.BACK, null));
        assertTrue(backOutput.contains("outside the main entrance of the university"));
    }

    @Test
    void shouldExplainMissingCommandArguments()
    {
        assertTrue(execute(command(CommandWord.GO, null)).contains("Go where?"));
        assertTrue(execute(command(CommandWord.TAKE, null)).contains("Take what?"));
        assertTrue(execute(command(CommandWord.DROP, null)).contains("Drop what?"));
        assertTrue(execute(command(CommandWord.EAT, null)).contains("Eat what?"));
        assertTrue(execute(command(CommandWord.LOOK, "around")).contains("Look what?"));
        assertTrue(execute(command(CommandWord.BACK, "again")).contains("Back what?"));
        assertTrue(execute(command(CommandWord.ITEMS, "all"))
                .contains("Items does not take an argument."));
    }

    @Test
    void shouldReportUnknownAndQuitCommands()
    {
        assertTrue(execute(new Command(null, null)).contains("I don't know what you mean"));

        PrintStream originalOut = System.out;
        try {
            System.setOut(new PrintStream(new ByteArrayOutputStream()));
            assertTrue(game.processCommand(command(CommandWord.QUIT, null)));
            assertFalse(game.processCommand(command(CommandWord.QUIT, "now")));
        }
        finally {
            System.setOut(originalOut);
        }
    }
}
