package cn.edu.whut.sept.zuul;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParserTest
{
    private Parser createParser()
    {
        return new Parser(new ByteArrayInputStream(new byte[0]));
    }

    @Test
    void shouldParseTwoWordCommand()
    {
        Command command = createParser().parseCommand("go north");

        assertEquals(CommandWord.GO, command.getCommandWord());
        assertEquals("north", command.getSecondWord());
        assertTrue(command.hasSecondWord());
        assertFalse(command.isUnknown());
    }

    @Test
    void shouldParseSingleWordCommand()
    {
        Command command = createParser().parseCommand("  LOOK  ");

        assertEquals(CommandWord.LOOK, command.getCommandWord());
        assertNull(command.getSecondWord());
        assertFalse(command.hasSecondWord());
    }

    @Test
    void shouldIgnoreWordsAfterTheSecond()
    {
        Command command = createParser().parseCommand("take book now");

        assertEquals(CommandWord.TAKE, command.getCommandWord());
        assertEquals("book", command.getSecondWord());
    }

    @Test
    void shouldTreatEmptyAndUnknownInputAsUnknown()
    {
        Parser parser = createParser();

        assertTrue(parser.parseCommand("").isUnknown());
        assertTrue(parser.parseCommand("dance").isUnknown());
    }

    @Test
    void shouldReadCommandFromInputStreamAndNormaliseCase()
    {
        byte[] input = "take BOOK\n".getBytes(StandardCharsets.UTF_8);
        Parser parser = new Parser(new ByteArrayInputStream(input));

        Command command = parser.getCommand();

        assertEquals(CommandWord.TAKE, command.getCommandWord());
        assertEquals("book", command.getSecondWord());
    }

    @Test
    void shouldQuitWhenInputStreamEnds()
    {
        Parser parser = createParser();

        Command command = parser.getCommand();

        assertEquals(CommandWord.QUIT, command.getCommandWord());
        assertNull(command.getSecondWord());
    }

    @Test
    void shouldExposeCommandNamesForHelp()
    {
        Parser parser = createParser();

        assertTrue(parser.getCommandNames().contains("eat"));
        assertTrue(parser.getCommandNames().contains("items"));
    }
}
