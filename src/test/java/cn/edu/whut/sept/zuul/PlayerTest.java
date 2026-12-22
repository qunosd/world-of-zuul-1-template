package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerTest
{
    private Room room;
    private Player player;

    @BeforeEach
    void setUp()
    {
        room = new Room("in a test room");
        player = new Player("Tester", room, 5);
    }

    @Test
    void shouldStoreBasicPlayerInformation()
    {
        assertEquals("Tester", player.getName());
        assertEquals(room, player.getCurrentRoom());
        assertEquals(5, player.getMaxCarryWeight());
        assertEquals(0, player.getCurrentWeight());
    }

    @Test
    void shouldCalculateCarryingCapacity()
    {
        assertTrue(player.canCarry(new Item("book", "a book", 5)));
        assertFalse(player.canCarry(new Item("server", "a server", 6)));
        assertFalse(player.canCarry(null));
    }

    @Test
    void shouldAddAndRemoveCarriedItems()
    {
        Item book = new Item("book", "a book", 2);

        player.addItem(book);

        assertTrue(player.hasItem("book"));
        assertEquals(book, player.getItem("book"));
        assertEquals(2, player.getCurrentWeight());
        assertTrue(player.getInventoryDescription().contains("book"));
        assertEquals(book, player.removeItem("book"));
        assertFalse(player.hasItem("book"));
        assertNull(player.removeItem("book"));
    }

    @Test
    void shouldRejectTooHeavyOrDuplicateItems()
    {
        player.addItem(new Item("book", "a book", 4));

        assertThrows(IllegalStateException.class,
                () -> player.addItem(new Item("lantern", "a lantern", 2)));
        assertThrows(IllegalArgumentException.class,
                () -> player.addItem(new Item("book", "another book", 1)));
    }

    @Test
    void shouldIncreaseCarryingCapacity()
    {
        player.increaseMaxWeight(5);

        assertEquals(10, player.getMaxCarryWeight());
        assertThrows(IllegalArgumentException.class, () -> player.increaseMaxWeight(0));
    }

    @Test
    void shouldUpdateCurrentRoom()
    {
        Room nextRoom = new Room("next room");

        player.setCurrentRoom(nextRoom);

        assertEquals(nextRoom, player.getCurrentRoom());
        assertThrows(NullPointerException.class, () -> player.setCurrentRoom(null));
    }

    @Test
    void shouldReportEmptyInventory()
    {
        assertTrue(player.getInventoryDescription().contains("none"));
    }

    @Test
    void shouldProtectInternalCollection()
    {
        assertThrows(UnsupportedOperationException.class,
                () -> player.getItems().clear());
    }
}
