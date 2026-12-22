package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemTest
{
    @Test
    void shouldStoreItemAttributes()
    {
        Item item = new Item("book", "an old book", 2);

        assertEquals("book", item.getName());
        assertEquals("an old book", item.getDescription());
        assertEquals(2, item.getWeight());
        assertTrue(item.isPickable());
        assertTrue(item.describe().contains("book"));
        assertTrue(item.describe().contains("2 kg"));
    }

    @Test
    void shouldSupportNonPickableItems()
    {
        Item item = new Item("server", "a heavy server", 25, false);

        assertFalse(item.isPickable());
    }

    @Test
    void shouldTrimItemName()
    {
        Item item = new Item("  book  ", "an old book", 2);

        assertEquals("book", item.getName());
    }

    @Test
    void shouldRejectInvalidAttributes()
    {
        assertThrows(IllegalArgumentException.class,
                () -> new Item(" ", "description", 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Item("magic cookie", "description", 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Item("book", "description", -1));
        assertThrows(NullPointerException.class,
                () -> new Item("book", null, 1));
    }

    @Test
    void shouldCreateMagicCookieWithCapacityBonus()
    {
        MagicCookie cookie = new MagicCookie("cookie", "a magic cookie", 1, 5);

        assertTrue(cookie instanceof Item);
        assertEquals(5, cookie.getCapacityBonus());
        assertEquals(1, cookie.getWeight());
        assertThrows(IllegalArgumentException.class,
                () -> new MagicCookie("cookie", "a magic cookie", 1, 0));
    }
}
