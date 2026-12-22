package cn.edu.whut.sept.zuul;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * 单个玩家的一次游戏会话。
 *
 * <p>会话保存玩家自己的移动历史，但通过共享的 {@link World}
 * 访问房间、物品和其他玩家。这样同一个世界可以同时服务多个玩家。</p>
 */
public class GameSession
{
    private final World world;
    private final Player player;
    private final Deque<Room> roomHistory;

    /**
     * 创建没有移动历史的新会话。
     *
     * @param world 游戏世界
     * @param player 当前玩家
     */
    public GameSession(World world, Player player)
    {
        this(world, player, new ArrayDeque<Room>());
    }

    /**
     * 创建会话并恢复移动历史。
     *
     * @param world 游戏世界
     * @param player 当前玩家
     * @param history 移动历史，栈顶为第一个元素
     */
    public GameSession(World world, Player player, Deque<Room> history)
    {
        this.world = Objects.requireNonNull(world, "World must not be null.");
        this.player = Objects.requireNonNull(player, "Player must not be null.");
        this.roomHistory = new ArrayDeque<Room>(Objects.requireNonNull(history,
                "History must not be null."));
    }

    /**
     * 创建默认的单机会话。
     *
     * @param playerName 玩家名称
     * @return 新的单机会话
     */
    public static GameSession newLocalGame(String playerName)
    {
        World world = World.createDefault();
        Player player = world.createPlayer(playerName, World.INITIAL_CARRY_WEIGHT);
        return new GameSession(world, player);
    }

    /**
     * @return 共享世界
     */
    public World getWorld()
    {
        return world;
    }

    /**
     * @return 当前玩家
     */
    public Player getPlayer()
    {
        return player;
    }

    /**
     * @return 移动历史副本，顺序为栈顶到栈底
     */
    public List<Room> getHistory()
    {
        return new ArrayList<Room>(roomHistory);
    }

    /**
     * @return 欢迎文本，包含玩家信息和当前房间
     */
    public String getWelcomeMessage()
    {
        return "Welcome to the World of Zuul!\n"
                + "World of Zuul is a new, incredibly boring adventure game.\n"
                + "Type 'help' if you need help.\n"
                + "You can carry at most " + player.getMaxCarryWeight() + " kg.\n\n"
                + describeLocation();
    }

    /**
     * 解析并执行一行用户输入。
     *
     * @param line 用户输入
     * @return 命令结果
     */
    public CommandResult executeLine(String line)
    {
        return execute(Parser.parseLine(line));
    }

    /**
     * 执行一条已经解析的命令。
     *
     * @param command 命令
     * @return 命令结果
     */
    public CommandResult execute(Command command)
    {
        if (command == null || command.isUnknown()) {
            return CommandResult.continueGame("I don't know what you mean...");
        }

        switch (command.getCommandWord()) {
            case HELP:
                return CommandResult.continueGame(help());
            case GO:
                return CommandResult.continueGame(goRoom(command));
            case QUIT:
                return quit(command);
            case LOOK:
                return CommandResult.continueGame(look(command));
            case BACK:
                return CommandResult.continueGame(goBack(command));
            case TAKE:
                return CommandResult.continueGame(takeItem(command));
            case DROP:
                return CommandResult.continueGame(dropItem(command));
            case ITEMS:
                return CommandResult.continueGame(showItems(command));
            case EAT:
                return CommandResult.continueGame(eatItem(command));
            case WHO:
                return CommandResult.continueGame(showPlayers(command));
            default:
                return CommandResult.continueGame("This command is not implemented.");
        }
    }

    private String help()
    {
        return "You are lost. You are alone. You wander\n"
                + "around at the university.\n\n"
                + "Your command words are:\n"
                + String.join(" ", new CommandWords().getCommandNames()) + "\n\n"
                + "Use 'go <direction>' to move, 'look' to inspect the room,\n"
                + "'take <item>' / 'drop <item>' to handle items,\n"
                + "'back' to retreat and 'who' to list online players.";
    }

    private String goRoom(Command command)
    {
        if (!command.hasSecondWord()) {
            return "Go where?";
        }

        Room currentRoom = player.getCurrentRoom();
        Room nextRoom = currentRoom.getExit(command.getSecondWord());
        if (nextRoom == null) {
            return "There is no door!";
        }

        roomHistory.push(currentRoom);
        player.setCurrentRoom(nextRoom);

        StringBuilder output = new StringBuilder();
        if (nextRoom.hasTransporter()) {
            Room destination = nextRoom.getTransporterDestination();
            player.setCurrentRoom(destination);
            output.append("The portal hums, and you are whisked away.\n");
        }
        output.append(describeLocation());
        return output.toString();
    }

    private String goBack(Command command)
    {
        if (command.hasSecondWord()) {
            return "Back what?";
        }
        if (roomHistory.isEmpty()) {
            return "You are already at the start of your journey.";
        }

        Room previousRoom = roomHistory.pop();
        player.setCurrentRoom(previousRoom);
        return "You go back.\n" + describeLocation();
    }

    private String look(Command command)
    {
        if (command.hasSecondWord()) {
            return "Look what?";
        }
        return describeLocation();
    }

    private String takeItem(Command command)
    {
        if (!command.hasSecondWord()) {
            return "Take what?";
        }

        String itemName = command.getSecondWord();
        Room currentRoom = player.getCurrentRoom();
        Item item = currentRoom.getItem(itemName);
        if (item == null) {
            return "There is no " + itemName + " here.";
        }
        if (!item.isPickable()) {
            return "You cannot pick up the " + item.getName() + ".";
        }
        if (!player.canCarry(item)) {
            return "You cannot carry the " + item.getName()
                    + ". You would exceed your weight limit of "
                    + player.getMaxCarryWeight() + " kg.";
        }

        currentRoom.removeItem(itemName);
        player.addItem(item);
        return "You take the " + item.getName() + ".";
    }

    private String dropItem(Command command)
    {
        if (!command.hasSecondWord()) {
            return "Drop what?";
        }

        String itemName = command.getSecondWord();
        Item item = player.getItem(itemName);
        if (item == null) {
            return "You are not carrying the " + itemName + ".";
        }
        if (player.getCurrentRoom().hasItem(itemName)) {
            return "There is already a " + itemName + " here.";
        }

        player.removeItem(itemName);
        player.getCurrentRoom().addItem(item);
        return "You drop the " + item.getName() + ".";
    }

    private String showItems(Command command)
    {
        if (command.hasSecondWord()) {
            return "Items does not take an argument.";
        }

        Room currentRoom = player.getCurrentRoom();
        StringBuilder output = new StringBuilder("Items in this room:");
        if (currentRoom.getItems().isEmpty()) {
            output.append("\n  none");
        }
        else {
            for (Item item : currentRoom.getItems()) {
                output.append("\n  ").append(item.describe());
            }
        }
        output.append("\nTotal weight in room: ")
                .append(currentRoom.getTotalItemWeight()).append(" kg\n\n")
                .append(player.getInventoryDescription())
                .append("\nTotal carried weight: ").append(player.getCurrentWeight())
                .append("/").append(player.getMaxCarryWeight()).append(" kg");
        return output.toString();
    }

    private String eatItem(Command command)
    {
        if (!command.hasSecondWord()) {
            return "Eat what?";
        }

        String itemName = command.getSecondWord();
        Item item = player.getItem(itemName);
        if (item == null) {
            return "You are not carrying the " + itemName + ".";
        }
        if (!(item instanceof MagicCookie)) {
            return "You cannot eat the " + item.getName() + ".";
        }

        MagicCookie cookie = (MagicCookie) item;
        player.removeItem(itemName);
        player.increaseMaxWeight(cookie.getCapacityBonus());
        return "You eat the " + cookie.getName()
                + ". Your carrying capacity increases by "
                + cookie.getCapacityBonus() + " kg to "
                + player.getMaxCarryWeight() + " kg.";
    }

    private String showPlayers(Command command)
    {
        if (command.hasSecondWord()) {
            return "Who does not take an argument.";
        }

        StringBuilder output = new StringBuilder("Players online:");
        for (Player online : world.getPlayers()) {
            output.append("\n  ").append(online.getName());
            if (online == player) {
                output.append(" (you)");
            }
            output.append(" - ").append(online.getCurrentRoom().getShortDescription());
        }
        return output.toString();
    }

    private CommandResult quit(Command command)
    {
        if (command.hasSecondWord()) {
            return CommandResult.continueGame("Quit what?");
        }
        return new CommandResult("Thank you for playing.  Good bye.", true);
    }

    /**
     * @return 当前房间的完整描述，网络模式下附上同房间的其他玩家
     */
    public String describeLocation()
    {
        String description = player.getCurrentRoom().getLongDescription();
        String others = world.getOtherPlayersDescription(player);
        if (others.isEmpty()) {
            return description;
        }
        return description + "\n" + others;
    }
}
