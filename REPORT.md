# 软件工程实践一个人报告

- 项目：World of Zuul 文本探险游戏
- 基础仓库：`wutaise/world-of-zuul-1-template`
- 个人仓库：<https://github.com/qunosd/world-of-zuul-1-template>
- 提交记录：[COMMITS.md](COMMITS.md)
- 当前版本：`v1.0.0`（2026-12-26）
- 开发方式：个人独立完成
- 技术栈：Java 17、Maven、JUnit Jupiter、Swing、TCP Socket、SQLite、GitHub Actions

> 说明：本报告对应个人仓库的最终版本，内容基于实际代码、测试运行、GitHub Actions 和验收记录编写。运行与验收证据见 [`docs/acceptance/`](docs/acceptance/day-04.md)、[`docs/screenshots/`](docs/screenshots/README.md) 以及 GitHub 实时历史；如课程或学校要求说明外部资料/AI 辅助情况，请如实标注。类图使用 Mermaid 编写，GitHub 会直接渲染。

## 1. 摘要

本次实践在模板工程上完成了 README 列出的全部扩展方向。原工程只具备最基础的文本探险玩法，本次新增了物品、背包、负重、魔法饼干、多级回退和传送房间；通过 `GameServer`、`NetworkClient` 和文本协议实现多人在线、账号注册与登录；用 Swing 实现本地和联网的图形化客户端；用 SQLite 保存账号、用户设置和单机存档。架构上把游戏逻辑从 `Game` 中抽离到 `GameSession`，把共享状态放入 `World`，把命令改为 `CommandWord` 枚举，并为各部分建立 Maven 构建、JUnit 测试和 GitHub Actions。

当前实现包含 14 个测试类、71 个测试方法；支持命令行单机、图形界面、多进程服务器和控制台网络客户端四种运行形态。

## 2. 任务完成情况

| 模板 README 的扩展方向 | 实现方式 | 状态 |
| --- | --- | --- |
| 房间可放任意数量物品，有描述、重量，`look` 查看 | `Item`、`Room` 物品 `Map`、`GameSession.look` | 已完成 |
| `back` 返回上一房间 | `GameSession.roomHistory` 栈 | 已完成 |
| 连续 `back` 逐层回到起点 | 同上 | 已完成 |
| 具有传送功能的房间 | `portal`、`Room.setTransporter`、`GameSession.goRoom` | 已完成 |
| `Player`、负重上限、`take`/`drop`/`items`、魔法饼干与 `eat` | `Player`、`MagicCookie`、`GameSession` | 已完成 |
| 扩展为网络多人游戏，支持玩家登录 | `GameServer`、`NetworkClient`、`WireProtocol`、`Database` | 已完成 |
| 为单机或网络游戏增加图形化用户界面 | `GuiApplication`、`GamePanel`、`GameEndpoint` 及两种实现 | 已完成 |
| 数据库保存游戏状态和用户设置 | SQLite、`Database`、`GameStateCodec`、`UserSettings` | 已完成 |

此外增加了 `who` 命令和同房间玩家显示，便于观察多人状态；这部分属于网络功能的补充，不替代上述八项。

## 3. 原始工程分析

### 3.1 原始类及职责

| 类 | 原始职责 |
| --- | --- |
| `Main` | 创建 `Game` 并调用 `play()` |
| `Game` | 创建房间、保存当前房间、读取命令、执行命令、输出界面 |
| `Room` | 保存描述和出口，提供出口查询和描述 |
| `Parser` | 从 `System.in` 读取一行并拆分单词 |
| `CommandWords` | 保存合法命令并输出命令列表 |
| `Command` | 保存命令字和第二个单词 |

原始类图可以概括为：

```mermaid
classDiagram
    class Game {
        -Parser parser
        -Room currentRoom
        +play()
    }
    class Room {
        -String description
        -Map~String,Room~ exits
    }
    class Parser {
        -CommandWords commands
        -Scanner reader
        +getCommand()
    }
    class CommandWords {
        -String[] validCommands
        +isCommand()
        +showAll()
    }
    class Command {
        -String commandWord
        -String secondWord
    }
    Game --> Room
    Game --> Parser
    Parser --> Command
    Parser --> CommandWords
```

### 3.2 观察到的问题

1. **职责集中**：`Game` 同时保存房间状态、处理命令和输出界面；继续添加玩家、物品、网络和 GUI 后会变成“上帝类”。
2. **命令字符串耦合**：`CommandWords`、`Parser` 和 `Game` 之间靠字符串比较协作，新增命令需要同时修改多个位置，拼写错误只能在运行时发现。
3. **缺少领域对象**：没有 `Player`、`Item`，也没有共享世界；无法支持多玩家和物品共享。
4. **房间描述由外部拼接**：房间掌握出口数据，却由 `Game` 拼接描述，不符合信息专家原则。
5. **无法复用**：`Parser` 绑定 `System.in`，`Game` 直接打印 `System.out`；网络协议和 GUI 无法复用同一套逻辑。
6. **缺少工程化**：没有构建文件、测试、CI、数据库和运行模式划分。

## 4. 架构设计

### 4.1 分层与依赖方向

```mermaid
flowchart LR
    subgraph cliLayer[命令行]
        Game
    end
    subgraph gameLayer[游戏应用层]
        Session[GameSession]
        Result[CommandResult]
        Parser
    end
    subgraph domain[领域模型]
        World
        Room
        Player
        Item
        Cookie[MagicCookie]
    end
    subgraph guiLayer[图形界面]
        Gui[GuiApplication]
        Panel[GamePanel]
        Endpoint[GameEndpoint]
        Local[LocalGameEndpoint]
        Remote[NetworkGameEndpoint]
    end
    subgraph netLayer[网络]
        Server[GameServer]
        Client[NetworkClient]
        Wire[WireProtocol]
    end
    subgraph persist[持久化]
        DB[Database]
        Codec[GameStateCodec]
        Hash[PasswordHasher]
        Settings[UserSettings]
    end

    Game --> Session
    Gui --> Panel
    Panel --> Endpoint
    Endpoint --> Local
    Endpoint --> Remote
    Local --> Session
    Remote --> Client
    Client --> Server
    Server --> Session
    Session --> World
    Session --> Result
    Parser --> Session
    World --> Room
    Room --> Item
    Cookie --> Item
    Player --> Item
    Player --> Room
    Server --> DB
    Gui --> DB
    Gui --> Codec
    Server --> Hash
    DB --> Settings
```

设计原则：`GameSession` 和 `World` 不依赖 Swing、Socket 或 JDBC；界面与传输层只调用上层接口，因此命令行、GUI 和服务器可以复用同一套游戏规则。

### 4.2 核心类图

```mermaid
classDiagram
    direction LR
    class Main {
        +main(String[] args)
    }
    class Game {
        -Parser parser
        -GameSession session
        +play()
        ~processCommand(Command) boolean
    }
    class GameSession {
        -World world
        -Player player
        -Deque~Room~ roomHistory
        +execute(Command) CommandResult
        +executeLine(String) CommandResult
        +getWelcomeMessage() String
        +describeLocation() String
        +getHistory() List
    }
    class World {
        -Map~String,Room~ rooms
        -List~Player~ players
        +createDefault() World
        +createPlayer(String, int) Player
        +removePlayer(Player)
        +getOtherPlayersDescription(Player) String
        +getPlayerLocationLines() List
    }
    class Player {
        -String name
        -Room currentRoom
        -Map~String,Item~ inventory
        -int maxCarryWeight
        +canCarry(Item) boolean
        +addItem(Item)
        +removeItem(String) Item
        +increaseMaxWeight(int)
    }
    class Room {
        -String id
        -String description
        -Map~String,Room~ exits
        -Map~String,Item~ items
        -Room transporterDestination
        +getLongDescription() String
        +addItem(Item)
        +removeItem(String) Item
        +setTransporter(Room)
    }
    class Item {
        -String name
        -String description
        -int weight
        -boolean pickable
        +describe() String
    }
    class MagicCookie {
        -int capacityBonus
        +getCapacityBonus() int
    }
    class Command {
        -CommandWord commandWord
        -String secondWord
        +isUnknown() boolean
        +hasSecondWord() boolean
    }
    class CommandWord {
        <<enumeration>>
        GO
        HELP
        QUIT
        LOOK
        BACK
        TAKE
        DROP
        ITEMS
        EAT
        WHO
    }
    class CommandWords {
        -Map~String,CommandWord~ validCommands
        +getCommandWord(String) CommandWord
        +getCommandNames() List
    }
    class Parser {
        -CommandWords commands
        -Scanner reader
        +getCommand() Command
        +parseCommand(String) Command
        +parseLine(String) Command
    }
    class CommandResult {
        -String output
        -boolean finished
        +getOutput() String
        +isFinished() boolean
    }

    Main --> Game
    Game --> Parser
    Game --> GameSession
    Parser --> CommandWords
    Parser ..> Command
    Command --> CommandWord
    CommandWords --> CommandWord
    GameSession --> World
    GameSession --> Player
    GameSession o-- Room : roomHistory
    GameSession ..> CommandResult
    World o-- Room
    World o-- Player
    Player --> Room
    Player o-- "0..*" Item
    Room o-- "0..*" Item
    MagicCookie --|> Item
```

### 4.3 关键设计决策

#### （1）把 `Game` 拆成 `GameSession`、`World` 和命令行适配器

`World` 拥有房间和在线玩家；`GameSession` 表示一个玩家自己的状态与命令执行；`Game` 只负责读取标准输入和输出。这样单机、网络和 GUI 复用同一套逻辑，也自然支持多玩家。

#### （2）多玩家共享世界，个人状态隔离

- 共享：`World`、`Room`、`Room.items`、在线玩家列表。
- 隔离：每个玩家的 `Player`、背包、当前房间和历史栈。
- 服务器对所有 `GameSession.execute` 加共享世界锁，避免两个玩家同时拿同一件物品时出现竞态。
- 同一房间的其他玩家会出现在 `look` 和房间描述中；`who` 显示所有在线玩家。

#### （3）命令枚举与结果对象

`CommandWord` 枚举集中定义 10 个命令，`CommandWords` 自动建立文本到枚举的映射，`Parser` 只做解析，`GameSession` 用 `switch` 分派。`GameSession` 返回 `CommandResult(output, finished)` 而不是直接打印，界面层可以决定显示方式。

#### （4）进入传送房间时的回退语义

`goRoom` 先把进入传送前的位置压栈，再设置到传送目的地。传送房间本身不进入历史，所以 `back` 返回传送前房间。只保存一个 `previousRoom` 无法实现多级历史，因此使用 `Deque<Room>`。

#### （5）物品模型

每个物品有 `name`、`description`、`weight`、`pickable`。`MagicCookie` 继承 `Item` 并增加 `capacityBonus`，避免用物品名称字符串判断是否可食用。房间物品和背包均使用 `LinkedHashMap`，显示顺序稳定。

#### （6）文本协议分帧

Socket 是字节流，房间描述和物品列表可能包含多行。`WireProtocol` 规定：

- 请求一行；
- 响应以 `OK`、`ERROR` 或 `BYE` 开头；
- 多行正文后固定输出 `.__ZUUL_END__`。

这样客户端可以按帧读取完整结果，不会把一条多行输出误当作多条消息。客户端和服务器统一使用 UTF-8。

#### （7）账号与密码

用户名要求 3—20 位字母、数字或下划线，密码 6—72 位。注册时生成 16 字节随机盐，用 PBKDF2WithHmacSHA256（120000 次迭代、256 位输出）计算哈希；数据库只保存盐和哈希，校验用 `MessageDigest.isEqual`。

#### （8）数据库选择 SQLite

SQLite 是嵌入式关系数据库，不需要单独的数据库服务，文件数据库可以被服务器、GUI 和命令行进程同时访问。`Database` 每个操作使用短连接，避免长期占用事务；`data/` 已加入 `.gitignore`，避免把个人数据提交到 Git。

#### （9）GUI 后端抽象与线程模型

`GameEndpoint` 把本地游戏和网络游戏统一起来：`LocalGameEndpoint` 直接执行 `GameSession`，`NetworkGameEndpoint` 把命令发送给 `NetworkClient`。`GamePanel` 用 `SwingWorker` 在后台线程等待网络/命令结果，在 `done()` 中回到事件线程更新文本区和按钮，避免界面冻结。

#### （10）单机存档编码

`GameStateCodec` 用 `Properties` 文本记录玩家名、当前房间 id、负重上限、背包、历史栈和每个房间的物品。读取时先构造默认世界，把所有物品收集到“物品目录”，再按存档放回背包和房间；被吃掉的魔法饼干不在任何位置是合法的，其他物品缺失会报错。

## 5. 功能实现

### 5.1 地图、物品和规则

| 房间 id | 描述 | 出口 | 初始物品 |
| --- | --- | --- | --- |
| `outside` | 大学正门外 | east、south、west、north | `book`（2 kg） |
| `theatre` | 报告厅 | west | `lantern`（2 kg） |
| `pub` | 校园酒吧 | east | `mug`（3 kg） |
| `lab` | 计算实验室 | north、east | `key`（1 kg）、`cookie`（1 kg，+5 kg） |
| `office` | 计算管理员办公室 | west | `server`（25 kg，不可拾取） |
| `portal` | 嗡嗡作响的石头传送门 | 自动到 `lab` | 无 |

初始负重上限 5 kg；`cookie` 吃掉后变成 10 kg。`items` 同时显示房间物品、房间总重、背包物品、背包总重和上限；`take` 对不存在、不可拾取、超重分别给出提示。

### 5.2 网络服务器

`GameServer` 的主要字段：

- `World world`：所有在线玩家共享；
- `Database database`：账号数据；
- `ServerSocket serverSocket`：监听端口；
- `ExecutorService clientPool`：处理客户端；
- `Map<String, ClientHandler> onlinePlayers`：用户名到连接的映射；
- `Set<ClientHandler> handlers`：包含尚未登录的连接，用于关闭清理。

连接流程：

```mermaid
sequenceDiagram
    actor A as alice
    participant C as NetworkClient
    participant S as GameServer
    participant D as Database
    participant W as World
    A->>C: REGISTER alice secret123
    C->>S: REGISTER alice secret123
    S->>D: register(alice, password)
    D-->>S: true
    S->>S: authenticate(alice, password)
    S->>W: createPlayer("alice", 5)
    S->>S: onlinePlayers.put("alice", handler)
    S-->>C: OK + 多行欢迎/房间描述 + END
    C-->>A: 显示欢迎
    A->>C: TAKE book
    C->>S: TAKE book
    S->>W: synchronized(world) 执行 GameSession
    S-->>C: OK / You take the book. / END
```

服务器还处理：

- 重复用户名注册：`ERROR`；
- 密码错误或账号不存在：`ERROR`；
- 同一账号重复登录：`ERROR`；
- `quit`：返回 `BYE` 并关闭连接；
- 客户端断开：移除在线玩家，把携带的物品放回当前房间；
- 服务器关闭：关闭监听及所有客户端 socket、停止线程池。

### 5.3 控制台网络客户端

`ConsoleNetworkClient` 依次询问用户名、密码和是否注册，最多重试三次；登录成功后进入 `> ` 命令循环。它和 GUI 使用同一个 `NetworkClient`，证明协议层与界面层独立。

示例见 `docs/network-demo.txt`。两个玩家 `alice`、`bob` 注册后都在起点；`alice` 执行 `take book`，`bob` 的 `look` 显示物品被拿走，`who` 显示两人在线。重启服务器再次运行同一脚本时，`docs/network-persistence-demo.txt` 显示原账号直接登录成功，说明 SQLite 账号数据已跨进程保留。一次实际记录：

```text
$ alice: TAKE book
[OK]
You take the book.

$ bob: LOOK (book is now shared state)
[OK]
You are outside the main entrance of the university.
Exits: east south west north
Items: none
Other players here: alice
```

### 5.4 图形界面

主窗口是 `GuiApplication`，使用 `CardLayout` 切换主菜单和游戏面板：

- **主菜单**：本地新游戏、继续本地存档、网络游戏登录/注册、启动本机服务器（默认 4444）、界面设置、退出。
- **游戏面板**：方向按钮、`look`、`items`、`back`、`help`、`who`、拿取/放下/吃掉弹窗、保存游戏、设置、主菜单，以及自由命令输入框。
- **网络登录对话框**：服务器地址、端口、用户名、密码、注册复选框，输入校验后连接。
- **设置对话框**：字体大小 12—32，主题 `light` / `dark`，保存到 SQLite。
- **本地存档**：保存按钮调用 `LocalGameEndpoint.exportState()` 写入 SQLite；主菜单“继续本地存档”读取并恢复，恢复后 `back` 仍可用。

实际启动验证：`javaw -jar target/world-of-zuul-1.0.0.jar --gui` 成功创建标题为 `World of Zuul`、处于响应状态的窗口；`GamePanelTest` 在测试中构造 Swing 面板并验证欢迎输出、主题应用和本地命令。随后已由本人手动补充 11 张 GUI 截图：7 张本地单机截图（主菜单、本地游戏、传送/回退、不可拾取提示、保存成功、读取存档与浅色/深色设置）和 4 张网络多人截图（登录对话框、`net_alice26` 登录成功、两个 GUI 玩家同屏、共享物品状态），见 [`docs/screenshots/README.md`](docs/screenshots/README.md)。

### 5.5 数据库表

```mermaid
erDiagram
    ACCOUNTS {
        VARCHAR username PK
        VARCHAR salt
        VARCHAR password_hash
        TIMESTAMP created_at
    }
    SETTINGS {
        VARCHAR profile PK
        INT font_size
        VARCHAR theme
    }
    Saves {
        VARCHAR profile PK
        TEXT state
        TIMESTAMP updated_at
    }
```

- `accounts`：注册时插入；`authenticate` 查询盐和哈希。
- `settings`：`profile` 为 `local` 或网络用户名；保存时使用 SQLite UPSERT。
- `saves`：`profile` 为 `local`；`state` 是 `GameStateCodec` 生成的文本。

SQLite 驱动随 fat jar 一起打包；默认数据库位置是运行目录下的 `data/zuul.db`。多次运行、重启服务器和重启 GUI 后账号和设置仍然存在。

## 6. 测试

### 6.1 测试清单

| 测试类 | 测试数 | 覆盖内容 |
| --- | ---: | --- |
| `CommandTest` | 2 | 命令对象、未知命令、第二单词 |
| `CommandWordsTest` | 3 | 命令表映射（含 `who`）、非法命令、命令名 |
| `DatabaseTest` | 4 | 注册、登录、重复/非法参数、设置、存档增删改查 |
| `GamePanelTest` | 2 | Swing 面板创建、欢迎输出、设置应用、本地端点 |
| `GameServerTest` | 5 | 注册/登录、坏密码、重复登录、共享物品、断开回收、退出 |
| `GameStateCodecTest` | 4 | 存档往返、历史恢复、新游戏、损坏存档 |
| `GameTest` | 13 | 全部单机命令、超重、不可拾取、物品总重、吃饼干、连续回退、传送 |
| `ItemTest` | 5 | 物品属性、校验、可拾取标志、魔法饼干 |
| `ParserTest` | 7 | 两个词、单词、空输入、大小写、输入结束 |
| `PasswordHasherTest` | 2 | 哈希、校验、随机盐、格式错误 |
| `PlayerTest` | 8 | 背包、负重、容量增加、房间切换、只读集合 |
| `RoomTest` | 7 | 出口、物品、描述、总重、传送、只读集合 |
| `UserSettingsTest` | 3 | 默认值、主题、非法值 |
| `WorldTest` | 6 | 默认地图、玩家同房、掉线物品回收、不同世界拒绝、`who` 描述 |
| **合计** | **71** | |

### 6.2 关键测试示例

- `GameTest.shouldRejectItemThatExceedsWeightLimit`：拿书和灯笼后总重 4 kg，再拿 3 kg 杯子失败，杯子留在房间。
- `GameTest.shouldTeleportWhenEnteringPortal`：起点向北进入传送门后到实验室，`back` 回起点。
- `GameTest.shouldBackTrackThroughMultipleRooms`：两次 `back` 回到起点。
- `GameTest.shouldEatMagicCookieAndIncreaseCapacity`：上限 5 → 10。
- `GameServerTest.shouldShareRoomItemsAndPlayersBetweenOnlinePlayers`：两个真实客户端连接同一服务器，验证对方可见、物品拿走/放下后双方状态一致。
- `GameServerTest.shouldReturnCarriedItemsWhenClientDisconnects`：客户端掉线后书回到起点。
- `DatabaseTest.shouldPersistAndLoadUserSettings` / `shouldSaveLoadAndDeleteGameState`：SQLite 读写。
- `GameStateCodecTest.shouldRoundTripPlayerInventoryHistoryAndRoomItems`：背包、历史、房间物品、已吃饼干的容量全部恢复。
- `GamePanelTest.shouldCreateSwingPanelAndRenderLocalEndpoint`：在 Swing 事件线程创建面板、渲染欢迎文本、应用深色主题和字体。

### 6.3 运行结果

构建命令：

```text
.\mvnw.cmd test
```

本机开发环境在受限沙箱中运行 Forked JVM 受限，因此验证时使用了：

```text
.\mvnw.cmd -DforkCount=0 test
```

测试输出摘要：

```text
Tests run: 71, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

GitHub Actions 的 `.github/workflows/maven.yml` 使用服务器环境的标准 `mvn -B verify`，并上传 `target/site/jacoco` 报告。
Day 1 的命令行走查和 Issue #1—#4 验收记录见 [`docs/acceptance/day-01.md`](docs/acceptance/day-01.md)。
Day 2 的网络多人验收记录见 [`docs/acceptance/day-02.md`](docs/acceptance/day-02.md)。
Day 3 的 SQLite 与 GUI 验收记录见 [`docs/acceptance/day-03.md`](docs/acceptance/day-03.md)。
Day 4 的最终回归与发布记录见 [`docs/acceptance/day-04.md`](docs/acceptance/day-04.md)。

## 7. 代码规范与工程过程

- 包名统一为 `cn.edu.whut.sept.zuul`；主代码位于 `src/main/java`，测试位于 `src/test/java`。
- 类、方法、字段使用有意义的英文名；公共 API 配有 Javadoc，说明参数、返回值和异常。
- 不可变字段使用 `final`；集合对外返回不可修改视图；参数在领域对象构造方法中校验。
- 源码、资源、编译统一 UTF-8；`.editorconfig` 和 `.gitattributes` 统一缩进、换行和行尾字符。
- `.gitignore` 排除 `target/`、`out/`、IDE 文件、`data/` 和临时文件。
- 提交使用 `feat:`、`fix:`、`test:`、`docs:`、`refactor:`、`ci:`、`chore:` 前缀；详见 `docs/4-day-plan.md` 与 `docs/git-workflow.md`。

本仓库的实现阶段实际新增 10 个个人提交，按模块拆分；之后的四天验收记录与最终发布文档也分别提交并推送。每次提交的精确时间、完整哈希、GitHub 链接、增删行数和涉及文件见 [`COMMITS.md`](COMMITS.md) 与 GitHub Commits 页面。实现阶段提交顺序如下：

```text
docs: add four-day plan and design notes
build: adopt Maven standard project layout
feat: add game domain model, player and commands
feat: add SQLite persistence, accounts and save codec
feat: add multiplayer server, protocol and network client
feat: add Swing GUI and multi-mode entry point
test: add 71 unit and integration tests
ci: add Maven workflow and remove obsolete linter
docs: add README, report and run records
feat: add console network client
```

GitHub 仓库中已按 8 项扩展建立 Issue #1—#8，并完成一次成功的 `Java CI with Maven` 运行。后续提交（包括提交记录文档、截图和可能的修正）会继续追加在 `master` 上；完整列表以 [GitHub Commits](https://github.com/qunosd/world-of-zuul-1-template/commits/master) 为准。全部验收后可创建 `v1.0.0` 标签。

## 8. 遇到的问题与解决

1. **多行响应无法用“一行一条命令”读取**  
   服务器一次响应包含房间描述和物品列表，直接 `readLine()` 会把多行拆成多条消息。引入 `END_MARKER` 分帧，`NetworkClient` 读到结束标记才返回；测试用真实 Socket 验证。

2. **多玩家状态怎么共享**  
   如果每个客户端各有一个 `World`，就只是四个单机游戏。最终把 `World` 放在 `GameServer` 级别，`GameSession` 只保存个人位置、背包和历史；共享物品操作在同一把 `world` 锁内执行。测试中 alice 拿走书后 bob 的 `look` 立即看不到书。

3. **玩家掉线导致物品消失**  
   `World.removePlayer` 把玩家背包里的物品放回当前房间；`GameServerTest` 验证掉线后书回到起点。

4. **存档恢复后历史和已吃东西的状态**  
   只存玩家和房间不足以恢复多级 `back`，只存物品初始布局又无法表示饼干已被吃。实现物品目录 + 房间/背包位置编码，并允许已吃掉的魔法饼干不在任何位置；其余物品丢失则报错。

5. **JDK 24 对 SQLite 原生库的提示**  
   运行日志出现 restricted method 警告但不影响程序；README 说明了 `--enable-native-access=ALL-UNNAMED` 的消除方式。测试用临时 SQLite 文件，不依赖公网或固定端口。

6. **沙箱里 Surefire 无法 fork JVM**  
   本地 DSH 环境中 forked JVM 受限；使用 `-DforkCount=0` 在 Maven 进程内运行，71 个测试全部通过。普通本机/GitHub Actions 环境应使用标准 `mvn test`。

## 9. 不足与后续方向

- 网络协议没有 TLS，也没有登录限速；适合课程局域网演示，生产环境需要安全加固。
- 网络模式的在线进度没有按账号自动持久化；数据库已保存账号、设置和单机存档，若要网络存档可进一步存每个会话状态。
- GUI 以文本输出和按钮为主，没有地图绘制、动画和音效。
- 网络聊天、好友、断线重连、房间管理尚未实现。
- 可以继续扩展 `use`/`open`/`lock`、物品组合、任务和战斗系统。

## 10. 结论

通过这次实践，我完成了从“能运行的基础框架”到“可扩展、可联网、有界面、有持久化和自动化验证的完整小系统”的改进。最重要的收获是：

- 把共享状态和个人状态分开，才能自然地支持多玩家；
- 让领域对象承担自己的规则，`GameSession` 才能复用；
- 在网络和 GUI 之前先稳定文本协议与命令结果，能减少大量重复代码；
- 测试、CI、存档和日志记录让软件过程可验证、可回溯；
- 在有限时间内按“核心 → 网络 → 持久化/GUI → 测试和文档”的顺序推进，能持续得到可运行的中间版本。

## 附录 A：运行命令

```text
# 编译 + 全部测试
.\mvnw.cmd test
# 打包 fat jar（包含 SQLite JDBC）
.\mvnw.cmd package
# 命令行单机
java -jar target/world-of-zuul-1.0.0.jar
# 图形界面
java -jar target/world-of-zuul-1.0.0.jar --gui
# 多人服务器
java -jar target/world-of-zuul-1.0.0.jar --server 4444
# 控制台网络客户端
java -jar target/world-of-zuul-1.0.0.jar --client localhost 4444
```

## 附录 B：相关文件

- `README.md`
- `docs/4-day-plan.md`
- `docs/design-notes.md`
- `docs/git-workflow.md`
- `docs/sample-session.txt`
- `docs/network-demo.txt`
- `docs/network-persistence-demo.txt`
- `docs/console-client-demo.txt`
- `docs/main-usage.txt`
- `docs/acceptance/day-01.md`、`docs/acceptance/day-02.md`、`docs/acceptance/day-03.md`、`docs/acceptance/day-04.md`
- `docs/screenshots/README.md`
- `docs/screenshots/day-3-actions-green.png`
- `docs/screenshots/day-3-commit-history.png`
- `docs/screenshots/gui-*.png`（11 张 GUI 验收截图）
