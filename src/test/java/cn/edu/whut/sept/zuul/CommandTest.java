package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandTest
{
    @Test
    void shouldHoldCommandWordAndSecondWord()
    {
        Command command = new Command(CommandWord.GO, "east");

        assertEquals(CommandWord.GO, command.getCommandWord());
        assertEquals("east", command.getSecondWord());
        assertFalse(command.isUnknown());
        assertTrue(command.hasSecondWord());
    }

    @Test
    void shouldRepresentUnknownCommand()
    {
        Command command = new Command(null, null);

        assertNull(command.getCommandWord());
        assertNull(command.getSecondWord());
        assertTrue(command.isUnknown());
        assertFalse(command.hasSecondWord());
    }
}
