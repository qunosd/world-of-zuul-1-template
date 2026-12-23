# Day 1 验收记录（2026-12-23）

- 验收基线：`ac0c548`（`docs: add readable commit history`）
- 对应计划：四天计划中的 Day 1——核心玩法全部跑通
- 对应 Issue：GitHub Issue #1—#5

## 1. 验收目标

不依赖网络服务器、Swing 图形界面和数据库，仅通过命令行验证以下核心规则：

1. 房间可容纳任意数量物品，物品具有名称、描述、重量和可拾取属性，`look` 显示当前房间物品；
2. 玩家有背包和负重上限，`take`/`drop`/`items` 正确；
3. 超重时 `take` 失败并提示；
4. 魔法饼干 `cookie` 可以通过 `eat cookie` 吃掉，负重上限从 5 kg 增加到 10 kg；
5. `back` 能返回上一个房间，连续回退有效；
6. 起点向北进入 `portal` 自动传送到 `lab`，之后 `back` 回到起点。

## 2. 自动化验收

验收命令（本机受限沙箱内使用 in-process 方式）：

```text
.\mvnw.cmd -B -DforkCount=0 test
```

结果：

```text
Tests run: 71, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

其中与 Day 1 核心范围直接相关的测试类：

| 测试类 | 测试数 | 验证内容 |
| --- | ---: | --- |
| `GameTest` | 13 | 物品、背包、超重、不可拾取、吃饼干、传送、连续 `back`、参数校验 |
| `ItemTest` | 5 | 物品属性、非法值、可拾取标志、魔法饼干 |
| `RoomTest` | 7 | 出口、物品增删、描述、总重、传送 |
| `PlayerTest` | 8 | 背包、负重边界、容量增加、房间切换、只读集合 |
| `ParserTest` | 7 | 输入解析、大小写、第二单词、非法输入 |
| `CommandWordsTest` / `CommandTest` | 5 | 命令字表、未知命令、命令对象 |
| `WorldTest` | 6 | 默认地图、玩家同房、掉线物品回收、不同世界拒绝 |

执行时间为 2026-12-23 13:24（UTC+8）；以上结果为本地重新运行结果。GitHub Actions 在 `ac0c548` 上同样通过，运行号 #2：<https://github.com/qunosd/world-of-zuul-1-template/actions/runs/51104612349>。

## 3. 命令行走查

完整记录见 [`day-01-cli.txt`](day-01-cli.txt)。执行顺序：

```text
look
take book
go north
back
go south
take cookie
eat cookie
take key
items
quit
```

关键观察：

- 起始房间显示 `book`、出口和描述；
- 进入 `portal` 后自动到计算实验室；
- `back` 回到起点；
- 吃 `cookie` 后输出 `Your carrying capacity increases by 5 kg to 10 kg.`；
- `items` 显示房间物品、房间总重、背包物品和 `Total carried weight: 3/10 kg`。

`docs/sample-session.txt` 还覆盖了拿书、拿灯笼后拿 3 kg 杯子失败的完整超重路径。

## 4. 验收结论

| Issue | 验收项 | 结论 | 代码 / 测试证据 |
| --- | --- | --- | --- |
| #1 | Item、房间物品、`look` | 通过 | `Item`、`Room.getLongDescription`、`GameSession.look`；`ItemTest`、`RoomTest`、`GameTest` |
| #2 | `back` 返回上一房间 | 通过 | `GameSession.goBack`、`roomHistory` |
| #3 | 连续 `back` 回到起点 | 通过 | `GameTest.shouldBackTrackThroughMultipleRooms` |
| #4 | 传送房间 | 通过 | `World.createDefault` 中 `portal -> lab`、`GameSession.goRoom`、`GameTest.shouldTeleportWhenEnteringPortal` |
| #5 | Player、负重、`take`/`drop`/`items`、魔法饼干 | 通过 | `Player`、`MagicCookie`、`GameSession` 各命令；`GameTest`、`PlayerTest` |

Day 1 核心验收通过。Issue #1—#5 在验收后关闭，Issue #6—#8 留给后续开发日继续验证。
