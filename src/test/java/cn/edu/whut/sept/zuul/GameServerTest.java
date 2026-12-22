package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(30)
class GameServerTest
{
    private static final String PASSWORD = "secret123";

    @TempDir
    Path tempDir;

    private Database database;
    private GameServer server;
    private final List<NetworkClient> clients = new ArrayList<NetworkClient>();

    @BeforeEach
    void setUp() throws IOException
    {
        database = new Database("jdbc:sqlite:" + tempDir.resolve("server.db"));
        server = new GameServer(0, database);
        server.start();
    }

    @AfterEach
    void tearDown() throws IOException
    {
        for (NetworkClient client : clients) {
            try {
                client.close();
            }
            catch (IOException ignored) {
                // 测试清理。
            }
        }
        server.close();
        database.close();
    }

    private NetworkClient connect()
    {
        try {
            NetworkClient client = new NetworkClient("127.0.0.1", server.getPort());
            clients.add(client);
            return client;
        }
        catch (IOException ex) {
            throw new AssertionError("Cannot connect to test server.", ex);
        }
    }

    private NetworkClient register(String username)
    {
        NetworkClient client = connect();
        NetworkResponse response = send(client, NetworkClient::register, username, PASSWORD);
        assertEquals(NetworkResponse.Status.OK, response.getStatus(), response.getMessage());
        return client;
    }

    private NetworkResponse send(NetworkClient client, Request request, String username, String password)
    {
        try {
            return request.send(client, username, password);
        }
        catch (IOException ex) {
            throw new AssertionError(ex);
        }
    }

    private interface Request
    {
        NetworkResponse send(NetworkClient client, String username, String password) throws IOException;
    }

    private NetworkResponse command(NetworkClient client, String command)
    {
        try {
            return client.sendCommand(command);
        }
        catch (IOException ex) {
            throw new AssertionError(ex);
        }
    }

    private void waitUntil(BooleanSupplier condition)
    {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) {
            try {
                Thread.sleep(20);
            }
            catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new AssertionError(ex);
            }
        }
        assertTrue(condition.getAsBoolean(), "Condition was not reached in time.");
    }

    @Test
    void shouldRegisterLoginAndRejectBadCredentials() throws IOException
    {
        NetworkClient alice = register("alice");
        assertTrue(command(alice, "look").getMessage().contains("outside the main entrance"));
        assertEquals(1, server.getOnlineCount());

        NetworkClient wrongPassword = connect();
        NetworkResponse wrong = send(wrongPassword, NetworkClient::login, "alice", "wrong123");
        assertEquals(NetworkResponse.Status.ERROR, wrong.getStatus());

        NetworkClient duplicateSession = connect();
        NetworkResponse alreadyOnline = send(duplicateSession, NetworkClient::login,
                "alice", PASSWORD);
        assertEquals(NetworkResponse.Status.ERROR, alreadyOnline.getStatus());
        assertTrue(alreadyOnline.getMessage().contains("already online"));

        alice.close();
        waitUntil(() -> server.getOnlineCount() == 0
                && server.getWorld().getPlayers().isEmpty());

        NetworkClient secondLogin = connect();
        NetworkResponse login = send(secondLogin, NetworkClient::login, "alice", PASSWORD);
        assertEquals(NetworkResponse.Status.OK, login.getStatus(), login.getMessage());
        assertTrue(login.getMessage().contains("Welcome to the World of Zuul!"));
    }

    @Test
    void shouldRejectDuplicateRegistration()
    {
        register("alice");
        NetworkClient second = connect();
        NetworkResponse response = send(second, NetworkClient::register, "alice", PASSWORD);

        assertEquals(NetworkResponse.Status.ERROR, response.getStatus());
        assertTrue(response.getMessage().contains("already exists"));
    }

    @Test
    void shouldShareRoomItemsAndPlayersBetweenOnlinePlayers()
    {
        NetworkClient alice = register("alice");
        NetworkClient bob = register("bob");

        assertTrue(command(alice, "look").getMessage().contains("Other players here: bob"));
        assertTrue(command(bob, "look").getMessage().contains("Other players here: alice"));

        NetworkResponse take = command(alice, "take book");
        assertEquals(NetworkResponse.Status.OK, take.getStatus());
        assertTrue(take.getMessage().contains("You take the book."));
        assertFalse(command(bob, "look").getMessage().contains("book (2 kg)"));

        String who = command(bob, "who").getMessage();
        assertTrue(who.contains("alice"));
        assertTrue(who.contains("bob (you)"));
        assertTrue(command(alice, "drop book").getMessage().contains("You drop the book."));
        assertTrue(command(bob, "look").getMessage().contains("book (2 kg)"));
        assertTrue(command(bob, "take book").getMessage().contains("You take the book."));

        command(bob, "go east");
        assertFalse(command(alice, "look").getMessage().contains("Other players here: bob"));
        command(bob, "back");
        assertTrue(command(alice, "look").getMessage().contains("Other players here: bob"));
    }

    @Test
    void shouldReturnCarriedItemsWhenClientDisconnects() throws IOException
    {
        NetworkClient alice = register("alice");
        assertTrue(command(alice, "take book").getMessage().contains("You take the book."));
        assertFalse(server.getWorld().getStartRoom().hasItem("book"));

        alice.close();
        waitUntil(() -> server.getOnlineCount() == 0
                && server.getWorld().getPlayers().isEmpty());

        assertTrue(server.getWorld().getStartRoom().hasItem("book"));
        assertFalse(server.getWorld().getPlayerLocationLines().toString().contains("alice"));
    }

    @Test
    void shouldCloseSessionAfterQuit()
    {
        NetworkClient alice = register("alice");
        NetworkResponse response = command(alice, "quit");

        assertEquals(NetworkResponse.Status.BYE, response.getStatus());
        assertTrue(response.getMessage().contains("Good bye."));
        waitUntil(() -> server.getOnlineCount() == 0
                && server.getWorld().getPlayers().isEmpty());
        assertTrue(server.getWorld().getPlayers().isEmpty());
    }
}
