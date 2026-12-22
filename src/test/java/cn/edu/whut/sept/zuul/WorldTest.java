package cn.edu.whut.sept.zuul;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldTest
{
    @Test
    void shouldCreateDefaultRoomsExitsAndItems()
    {
        World world = World.createDefault();

        assertEquals(6, world.getRooms().size());
        assertEquals("outside", world.getStartRoom().getId());
        assertEquals("theatre", world.getStartRoom().getExit("east").getId());
        assertEquals("lab", world.getStartRoom().getExit("south").getId());
        assertNull(world.getStartRoom().getExit("up"));
        assertTrue(world.getStartRoom().hasItem("book"));
        assertEquals("lab", world.getRoom("portal").getTransporterDestination().getId());
    }

    @Test
    void shouldTrackPlayersInTheSameRoom()
    {
        World world = World.createDefault();
        Player alice = world.createPlayer("alice", World.INITIAL_CARRY_WEIGHT);
        Player bob = world.createPlayer("bob", World.INITIAL_CARRY_WEIGHT);

        assertEquals(List.of("bob"), world.getOtherPlayerNames(alice));
        assertTrue(world.getOtherPlayersDescription(alice).contains("bob"));
        assertEquals(2, world.getPlayers().size());

        bob.setCurrentRoom(world.getRoom("theatre"));
        assertTrue(world.getOtherPlayerNames(alice).isEmpty());
        assertEquals("", world.getOtherPlayersDescription(alice));
        assertEquals(2, world.getPlayerLocationLines().size());
    }

    @Test
    void shouldReturnCarriedItemsWhenPlayerIsRemoved()
    {
        World world = World.createDefault();
        Player player = world.createPlayer("alice", World.INITIAL_CARRY_WEIGHT);
        Room outside = world.getStartRoom();
        Item book = outside.getItem("book");
        outside.removeItem("book");
        player.addItem(book);

        world.removePlayer(player);

        assertFalse(world.containsPlayer(player));
        assertTrue(outside.hasItem("book"));
    }

    @Test
    void shouldRejectPlayerFromAnotherWorld()
    {
        World first = World.createDefault();
        World second = World.createDefault();
        Player player = first.createPlayer("alice", World.INITIAL_CARRY_WEIGHT);

        assertThrows(IllegalArgumentException.class, () -> second.addPlayer(player));
    }

    @Test
    void shouldDescribeOtherPlayersInSession()
    {
        World world = World.createDefault();
        Player alice = world.createPlayer("alice", World.INITIAL_CARRY_WEIGHT);
        world.createPlayer("bob", World.INITIAL_CARRY_WEIGHT);
        GameSession session = new GameSession(world, alice);

        String location = session.describeLocation();

        assertTrue(location.contains("Other players here: bob"));
    }

    @Test
    void shouldExposeRoomIdentifier()
    {
        Room room = new Room("outside", "outside the university");
        Room simpleRoom = new Room("simple");

        assertEquals("outside", room.getId());
        assertEquals("simple", simpleRoom.getId());
        assertNull(room.getExit("north"));
    }
}
