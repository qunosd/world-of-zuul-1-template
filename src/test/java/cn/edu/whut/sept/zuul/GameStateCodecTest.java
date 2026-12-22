package cn.edu.whut.sept.zuul;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameStateCodecTest
{
    @Test
    void shouldRoundTripPlayerInventoryHistoryAndRoomItems()
    {
        GameSession session = GameSession.newLocalGame("Alice");
        session.executeLine("take book");
        session.executeLine("go south");
        session.executeLine("take cookie");
        session.executeLine("eat cookie");
        session.executeLine("take key");
        session.executeLine("go east");

        String encoded = GameStateCodec.encode(session);
        GameSession restored = GameStateCodec.decode(encoded);

        assertEquals("Alice", restored.getPlayer().getName());
        assertEquals("office", restored.getPlayer().getCurrentRoom().getId());
        assertEquals(10, restored.getPlayer().getMaxCarryWeight());
        assertTrue(restored.getPlayer().hasItem("book"));
        assertTrue(restored.getPlayer().hasItem("key"));
        assertFalse(restored.getPlayer().hasItem("cookie"));
        assertEquals(3, restored.getPlayer().getCurrentWeight());
        assertEquals(List.of("lab", "outside"),
                restored.getHistory().stream().map(Room::getId).toList());
        assertFalse(restored.getWorld().getStartRoom().hasItem("book"));
        assertFalse(restored.getWorld().getRoom("lab").hasItem("key"));
        assertFalse(restored.getWorld().getRoom("lab").hasItem("cookie"));
        assertTrue(restored.getWorld().getRoom("theatre").hasItem("lantern"));
        assertTrue(restored.getWorld().getRoom("office").hasItem("server"));
    }

    @Test
    void shouldRestoreNavigationHistory()
    {
        GameSession session = GameSession.newLocalGame("Alice");
        session.executeLine("go south");
        session.executeLine("go east");

        GameSession restored = GameStateCodec.decode(GameStateCodec.encode(session));

        restored.executeLine("back");
        assertEquals("lab", restored.getPlayer().getCurrentRoom().getId());
        restored.executeLine("back");
        assertEquals("outside", restored.getPlayer().getCurrentRoom().getId());
    }

    @Test
    void shouldRoundTripFreshGame()
    {
        GameSession original = GameSession.newLocalGame("Player");
        GameSession restored = GameStateCodec.decode(GameStateCodec.encode(original));

        assertEquals("outside", restored.getPlayer().getCurrentRoom().getId());
        assertEquals(5, restored.getPlayer().getMaxCarryWeight());
        assertTrue(restored.getPlayer().getItems().isEmpty());
        assertTrue(restored.getWorld().getRoom("lab").hasItem("cookie"));
    }

    @Test
    void shouldRejectMalformedState()
    {
        assertThrows(IllegalArgumentException.class, () -> GameStateCodec.decode(null));
        assertThrows(IllegalArgumentException.class, () -> GameStateCodec.decode(""));
        assertThrows(IllegalArgumentException.class, () -> GameStateCodec.decode("version=99"));

        String encoded = GameStateCodec.encode(GameSession.newLocalGame("Player"));
        assertThrows(IllegalArgumentException.class, () -> GameStateCodec.decode(
                encoded.replace("currentRoomId=outside", "currentRoomId=somewhere")));
        assertThrows(IllegalArgumentException.class, () -> GameStateCodec.decode(
                encoded.replace("room.outside=book", "room.outside=unicorn")));
    }
}
