package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomTest
{
    private Room room;

    @BeforeEach
    void setUp()
    {
        room = new Room("in a test room");
    }

    @Test
    void shouldStoreAndDescribeExits()
    {
        Room north = new Room("north room");
        Room east = new Room("east room");

        room.setExit("north", north);
        room.setExit("east", east);

        assertEquals(north, room.getExit("north"));
        assertEquals(east, room.getExit("east"));
        assertNull(room.getExit("west"));
        assertTrue(room.getExitString().contains("north"));
        assertTrue(room.getExitString().contains("east"));
        assertTrue(room.getExitDirections().contains("east"));
        assertThrows(UnsupportedOperationException.class,
                () -> room.getExitDirections().clear());
    }

    @Test
    void shouldRemoveExitWhenNeighbourIsNull()
    {
        Room north = new Room("north room");
        room.setExit("north", north);
        room.setExit("north", null);

        assertNull(room.getExit("north"));
        assertEquals("Exits: none", room.getExitString());
    }

    @Test
    void shouldStoreAndRemoveItems()
    {
        Item book = new Item("book", "an old book", 2);
        room.addItem(book);

        assertEquals(book, room.getItem("book"));
        assertTrue(room.hasItem("book"));
        assertEquals(2, room.getTotalItemWeight());
        assertEquals(book, room.removeItem("book"));
        assertNull(room.getItem("book"));
        assertNull(room.removeItem("book"));
    }

    @Test
    void shouldRejectDuplicateItems()
    {
        room.addItem(new Item("book", "first book", 2));

        assertThrows(IllegalArgumentException.class,
                () -> room.addItem(new Item("book", "second book", 3)));
    }

    @Test
    void shouldBuildDetailedRoomDescription()
    {
        room.addItem(new Item("book", "an old book", 2));

        String description = room.getLongDescription();

        assertTrue(description.contains("in a test room"));
        assertTrue(description.contains("Items:"));
        assertTrue(description.contains("book"));
        assertTrue(description.contains("an old book"));
        assertTrue(description.contains("2 kg"));
    }

    @Test
    void shouldReportEmptyItemList()
    {
        assertEquals("Items: none", room.getItemString());
    }

    @Test
    void shouldSupportTransporter()
    {
        Room destination = new Room("destination");

        room.setTransporter(destination);

        assertTrue(room.hasTransporter());
        assertEquals(destination, room.getTransporterDestination());
    }
}
