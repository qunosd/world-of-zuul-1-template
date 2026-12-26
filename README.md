# World of Zuul

[![Java CI with Maven](https://github.com/qunosd/world-of-zuul-1-template/actions/workflows/maven.yml/badge.svg)](https://github.com/qunosd/world-of-zuul-1-template/actions/workflows/maven.yml)

基于模板仓库 [wutaise/world-of-zuul-1-template](https://github.com/wutaise/world-of-zuul-1-template) 的个人改进版。
本项目是《软件工程实践一》的个人软件过程作业，在保留原游戏基本玩法的前提下，完成了模板 README 中列出的全部扩展方向：物品系统、玩家与背包、多级回退、传送房间、网络多人、图形界面和数据库。

个人 GitHub 仓库：<https://github.com/qunosd/world-of-zuul-1-template>
当前发布版本：`v1.0.0`（2026-12-26）

## 提交记录

- [逐次提交的 Markdown 快照](COMMITS.md)：时间、短 SHA、提交信息、增删统计、每次提交涉及的文件；
- [GitHub 实时 Commits 页面](https://github.com/qunosd/world-of-zuul-1-template/commits/master)：点击短 SHA 可看逐行 diff；
- 快照可通过 `python tools/generate_commit_log.py` 重新生成。静态快照不包含生成它的最后一次提交，完整实时列表以 GitHub 为准。

## 功能总览

### 1. 游戏内容

- 文本探险：`go <方向>` 在房间之间移动。
- 房间物品：每个房间可保存任意数量物品，物品有名称、描述、重量和是否可拾取。
- 玩家与背包：`Player` 保存姓名、当前位置、背包和负重上限。
- 负重限制：初始上限 5 kg，超重时禁止拾取并给出原因。
- 魔法饼干：`cookie` 吃掉后负重上限增加 5 kg。
- 多级回退：`back` 返回上一房间，可连续回退到起点。
- 传送房间：从起点向北进入 `portal` 后自动传送到计算实验室。
- `who`：查看当前所有在线玩家和所在房间；同房间的玩家也会显示在 `look` 中。
- 完整命令：`help`、`look`、`go`、`back`、`take`、`drop`、`items`、`eat`、`who`、`quit`。

### 2. 网络多人

- `GameServer` 基于 TCP Socket 和文本协议，一台服务器拥有一个共享 `World`。
- 每个连接在登录后拥有独立的 `GameSession` 和 `Player`；房间、物品和在线玩家是共享状态。
- 支持账号注册、登录、重复登录检查和断开清理；玩家掉线时携带物品会放回当前房间。
- 一个服务器连接多个客户端；两个玩家可以同处一室、看到对方，并共同竞争/传递房间物品。
- `NetworkClient` 客户端库同时服务于控制台网络客户端和 Swing 图形客户端。
- 密码使用随机盐 + PBKDF2-HMAC-SHA256 哈希后存入数据库，不保存明文。

### 3. 图形界面

- Swing 图形界面支持本地新游戏、读取本地存档、保存游戏、设置和网络登录/注册。
- 控制栏提供方向、查看、物品、返回、帮助、玩家、拿取、放下、吃掉等按钮，也可以直接输入命令。
- 图形界面内可以启动端口 4444 的本机服务器，便于单机演示多人模式。
- 网络客户端使用 SwingWorker 在后台读写 Socket，不阻塞事件线程。
- 设置支持字体大小和浅色/深色主题，保存到数据库。

### 4. 数据库

- 使用 SQLite（`org.xerial:sqlite-jdbc`），默认文件为 `data/zuul.db`。
- `accounts`：账号、随机盐和密码哈希。
- `settings`：每个玩家/本地配置的字体大小和主题。
- `saves`：单机游戏状态文本（玩家、当前位置、背包、负重、历史和每个房间的物品）。
- 单机游戏可保存并继续；关闭程序后数据仍然存在。
- 网络服务器使用同一 SQLite 文件保存账号和用户设置；SQLite 支持多进程访问。

### 5. 工程化

- Java 17、Maven、JUnit Jupiter、JaCoCo。
- 14 个测试类、71 个测试方法，覆盖领域对象、命令解析、游戏流程、存档、数据库、网络服务器和 Swing 面板。
- GitHub Actions 在 push / pull request 时编译、测试、生成 JaCoCo 报告并上传 artifact。
- 生成的 fat jar 已包含 SQLite JDBC，可直接用 `java -jar` 运行。

## 快速开始

环境要求：JDK 17 或更高版本。

Windows：

```text
.\mvnw.cmd test
.\mvnw.cmd package
```

Linux / macOS：

```text
./mvnw test
./mvnw package
```

Maven Wrapper 首次运行可能下载 Maven；如果本机已安装 Maven，也可以直接使用 `mvn test`。

### 运行方式

```text
# 1. 原有命令行单机模式
java -jar target/world-of-zuul-1.0.0.jar

# 2. 图形界面（本地游戏 + 设置 + 存档 + 网络客户端 + 内置服务器）
java -jar target/world-of-zuul-1.0.0.jar --gui

# 3. 多人在线服务器（默认端口 4444）
java -jar target/world-of-zuul-1.0.0.jar --server 4444

# 4. 控制台联网客户端（先启动服务器）
java -jar target/world-of-zuul-1.0.0.jar --client localhost 4444

# 查看命令行帮助
java -jar target/world-of-zuul-1.0.0.jar --help
```

JDK 24 下 SQLite 原生库可能提示 restricted method 警告，程序仍可运行；可加
`--enable-native-access=ALL-UNNAMED` 消除提示。
例如：`java --enable-native-access=ALL-UNNAMED -jar target/world-of-zuul-1.0.0.jar --gui`。

### 网络多人演示

1. 启动服务器：`java -jar target/world-of-zuul-1.0.0.jar --server 4444`；
2. 启动第一个客户端：`--gui`，选择“网络游戏”，注册 `alice`；
3. 启动第二个客户端：再打开一个 `--gui`，注册 `bob`（或使用 `--client`）；
4. 两边都在起点，`look` 可以看到对方；`alice` 执行 `take book`，`bob` 的 `look` 中书本消失；`who` 可以看到所有在线玩家。

控制台客户端登录时会依次询问用户名、密码以及是否注册。服务器输出在终端；按 Ctrl+C 停止。
也可以直接运行脚本化演示记录：

- [`docs/network-demo.txt`](docs/network-demo.txt)：两个在线玩家共享房间物品；
- [`docs/network-persistence-demo.txt`](docs/network-persistence-demo.txt)：重启服务器后原账号仍可登录的 SQLite 持久化记录；
- [`docs/console-client-demo.txt`](docs/console-client-demo.txt)：控制台联网客户端与服务器交互；
- [`docs/sample-session.txt`](docs/sample-session.txt)：单机脚本运行记录；
- [`docs/main-usage.txt`](docs/main-usage.txt)：命令行模式帮助。
- [`docs/acceptance/day-01.md`](docs/acceptance/day-01.md)：Day 1 核心玩法验收记录。
- [`docs/acceptance/day-02.md`](docs/acceptance/day-02.md)：Day 2 多人在线验收记录。
- [`docs/acceptance/day-03.md`](docs/acceptance/day-03.md)：Day 3 数据库与图形界面验收记录。
- [`docs/acceptance/day-04.md`](docs/acceptance/day-04.md)：Day 4 最终回归与发布记录。
- [`docs/screenshots/README.md`](docs/screenshots/README.md)：GUI 与 GitHub 验收截图索引。

### 图形界面使用

启动后主菜单：

- **本地游戏（新开始）**：新建单机游戏；
- **继续本地存档**：从 SQLite 读取上次保存的状态；
- **网络游戏（登录 / 注册）**：输入服务器地址、端口、用户名、密码，可勾选注册新账号；
- **启动本机服务器（端口 4444）**：在界面进程内启动服务器，然后用网络游戏连接 `localhost:4444`；
- **界面设置**：调整字体大小和主题；
- **退出**：关闭程序并停止内置服务器。

游戏窗口的“保存游戏”仅在本地模式可用；网络模式通过服务器共享状态，不读取单机存档。
主菜单的“本地存档”与界面设置都写入 `data/zuul.db`。数据库目录已加入 `.gitignore`，不要提交个人数据。需要重置演示数据时，停止程序后删除 `data/` 目录即可。

## 目录结构

```text
.
├── .github/workflows/maven.yml      # 编译、测试、覆盖率报告
├── .mvn/wrapper/                    # Maven Wrapper
├── docs/
│   ├── 4-day-plan.md                # 四天完整开发计划
│   ├── design-notes.md              # 设计分析与关键决策
│   ├── git-workflow.md              # Git 操作清单
│   ├── sample-session.txt           # 单机运行记录
│   ├── network-demo.txt             # 两个网络玩家共享状态的记录
│   ├── network-persistence-demo.txt # SQLite 账号跨进程持久化记录
│   ├── console-client-demo.txt      # 控制台网络客户端记录
│   ├── main-usage.txt               # 命令行用法输出
│   ├── template-baseline.txt        # 改造前模板的运行记录
│   ├── acceptance/day-01.md         # Day 1 验收记录
│   ├── acceptance/day-01-cli.txt    # Day 1 命令行验收输出
│   ├── acceptance/day-02.md         # Day 2 网络多人验收记录
│   ├── acceptance/day-02-network.txt # Day 2 双客户端透明记录
│   ├── acceptance/day-03.md         # Day 3 数据库/GUI 验收记录
│   ├── acceptance/day-03-database.txt # SQLite 跨 JVM 读写记录
│   ├── acceptance/day-03-gui.txt    # GUI 启动进程记录
│   └── screenshots/                 # 验收截图和证据说明
├── src/main/java/cn/edu/whut/sept/zuul/
│   ├── Main.java                    # 命令行/GUI/服务器/客户端入口
│   ├── Game.java, GameSession.java  # 单机适配器、共享世界中的玩家会话
│   ├── World.java, Room.java        # 世界、房间、传送与物品容器
│   ├── Player.java, Item.java, MagicCookie.java
│   ├── Command.java, CommandWord.java, CommandWords.java, Parser.java
│   ├── GameServer.java, NetworkClient.java, WireProtocol.java, NetworkResponse.java
│   ├── GameEndpoint.java, LocalGameEndpoint.java, NetworkGameEndpoint.java
│   ├── GuiApplication.java, GamePanel.java, NetworkLoginDialog.java, SettingsDialog.java
│   ├── Database.java, PasswordHasher.java, UserSettings.java, GameStateCodec.java
│   └── CommandResult.java
├── src/test/java/cn/edu/whut/sept/zuul/ # JUnit Jupiter 单元测试
├── pom.xml
├── REPORT.md
├── COMMITS.md                        # 逐次提交的可读快照
├── tools/generate_commit_log.py       # 从 git log 重新生成 COMMITS.md
└── README.md
```

## 任务对应

| 模板 README 中的扩展方向 | 本项目实现 |
| --- | --- |
| 房间存放任意数量物品，物品有描述和重量，`look` 查看 | `Item`、`Room`、`GameSession.look` |
| `back` 返回上一个房间 | `GameSession.roomHistory`、`back` |
| 连续 `back` 逐层回到起点 | 同上 |
| 具有传送功能的房间 | `portal`、`Room.setTransporter`、`GameSession.goRoom` |
| `Player`、负重上限、`take`/`drop`/`items`、魔法饼干和 `eat` | `Player`、`MagicCookie`、`GameSession` |
| 扩展为网络多人游戏并支持玩家登录 | `GameServer`、`NetworkClient`、`Database` |
| 为单机或网络游戏增加图形化用户界面 | `GuiApplication`、`GamePanel`、`NetworkLoginDialog`、`SettingsDialog` |
| 数据库保存游戏状态和用户设置 | `Database`、`UserSettings`、`GameStateCodec` |

## 设计与报告

架构、类图、时序图、数据库设计、测试说明、Git 过程和问题反思见 [`REPORT.md`](REPORT.md)。
