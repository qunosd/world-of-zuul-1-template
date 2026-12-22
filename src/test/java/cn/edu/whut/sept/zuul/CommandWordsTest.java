package cn.edu.whut.sept.zuul;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandWordsTest
{
    @Test
    void shouldRecogniseAllDeclaredCommandWords()
    {
        CommandWords commandWords = new CommandWords();

        assertEquals(CommandWord.GO, commandWords.getCommandWord("go"));
        assertEquals(CommandWord.HELP, commandWords.getCommandWord("help"));
        assertEquals(CommandWord.QUIT, commandWords.getCommandWord("quit"));
        assertEquals(CommandWord.LOOK, commandWords.getCommandWord("look"));
        assertEquals(CommandWord.BACK, commandWords.getCommandWord("back"));
        assertEquals(CommandWord.TAKE, commandWords.getCommandWord("take"));
        assertEquals(CommandWord.DROP, commandWords.getCommandWord("drop"));
        assertEquals(CommandWord.ITEMS, commandWords.getCommandWord("items"));
        assertEquals(CommandWord.EAT, commandWords.getCommandWord("eat"));
        assertEquals(CommandWord.WHO, commandWords.getCommandWord("who"));
    }

    @Test
    void shouldRejectUnknownCommandWord()
    {
        CommandWords commandWords = new CommandWords();

        assertNull(commandWords.getCommandWord("dance"));
        assertTrue(commandWords.isCommand("look"));
    }

    @Test
    void shouldExposeAllCommandNames()
    {
        CommandWords commandWords = new CommandWords();
        List<String> names = commandWords.getCommandNames();

        assertEquals(CommandWord.values().length, names.size());
        assertTrue(names.contains("items"));
        assertTrue(names.contains("back"));
    }
}
