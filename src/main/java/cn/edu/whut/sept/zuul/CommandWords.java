package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 维护“玩家输入文本”到 {@link CommandWord} 的映射。
 *
 * <p>该类只负责命令字的登记与查询，不负责打印帮助信息，
 * 从而把界面表现留给 {@link Game} 决定。</p>
 */
public class CommandWords
{
    private final Map<String, CommandWord> validCommands;

    /**
     * 创建命令字表，按枚举声明顺序登记全部命令。
     */
    public CommandWords()
    {
        validCommands = new LinkedHashMap<String, CommandWord>();
        for (CommandWord command : CommandWord.values()) {
            validCommands.put(command.toString(), command);
        }
    }

    /**
     * 查询命令字。
     *
     * @param commandString 玩家输入的单词
     * @return 对应的命令字；无法识别时返回 {@code null}
     */
    public CommandWord getCommandWord(String commandString)
    {
        return validCommands.get(commandString);
    }

    /**
     * 判断输入是否为合法命令字。
     *
     * @param commandString 待检查的单词
     * @return 合法时返回 {@code true}
     */
    public boolean isCommand(String commandString)
    {
        return validCommands.containsKey(commandString);
    }

    /**
     * 返回全部合法命令字的文本。
     *
     * @return 不可修改的命令字列表
     */
    public List<String> getCommandNames()
    {
        return Collections.unmodifiableList(new ArrayList<String>(validCommands.keySet()));
    }
}
