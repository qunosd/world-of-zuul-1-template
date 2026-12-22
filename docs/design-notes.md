# 设计分析记录

## 1. 原始工程的问题

模板工程的核心类：

| 类 | 原始职责 | 观察到的问题 |
| --- | --- | --- |
| `Game` | 创建房间、保存当前房间、读取并执行命令、输出界面 | 状态、业务逻辑、界面输出集中；没有玩家抽象 |
| `Room` | 保存描述和出口 | 没有物品容器，也不能表达传送等房间能力 |
| `Parser` | 从标准输入读取命令 | 直接绑定 `System.in`，图形/网络环境难以复用 |
| `CommandWords` | 保存合法命令并打印 | 命令是字符串数组，界面输出与命令表耦合 |
| `Command` | 保存命令字和第二个单词 | 命令字是字符串，拼写错误只能运行时发现 |
| `Main` | 启动游戏 | 可以保留，但需要支持更多运行模式 |

结论：原工程能运行，但增加物品、玩家、网络、GUI 和数据库时会不断修改同一个 `Game`，职责越来越重。

## 2. 目标架构

系统分为六层，每层只依赖必要的下层：

```text
Main（入口）
  ├── 命令行：Game → GameSession → World/Room/Player/Item
  ├── 网络：GameServer → GameSession；NetworkClient ↔ 服务器
  └── 图形：GuiApplication → GamePanel → GameEndpoint
                                      ├── LocalGameEndpoint → GameSession
                                      └── NetworkGameEndpoint → NetworkClient
持久化：Database + GameStateCodec + PasswordHasher + UserSettings
```

### 2.1 核心职责

- `World`：拥有房间和当前在线的玩家；多玩家共享物品状态。
- `Room`：知道出口、物品、描述，以及可选的传送目的地。
- `Player`：姓名、当前房间、背包、负重上限；负责判断能否携带和增删物品。
- `Item` / `MagicCookie`：物品属性和可食用能力。
- `GameSession`：**一个玩家**的游戏状态与命令执行，包括自己的历史栈。
- `GameServer`：接受多个连接，每个连接登录后绑定一个 `GameSession`，所有会话共享一个 `World`。
- `GameEndpoint`：GUI 看到的抽象后端；本地和联网只是不同实现。
- `Database`：账号、设置和单机存档的 SQLite 访问层。

## 3. 关键设计决策

### 3.1 命令枚举，而不是字符串

`CommandWord` 集中定义 10 个命令，`CommandWords` 自动生成文本到枚举的映射。`Parser` 只做解析，`GameSession` 用 `switch` 分派。新增命令时编译器会帮助发现遗漏的分支。

### 3.2 共享世界 + 每玩家会话

如果把 `currentRoom` 和背包放进唯一的 `Game`，无法支持两个玩家。因此：

- `World` 保存房间和在线 `Player` 列表，物品存在 `Room` 中，是全服共享的；
- 每个连接创建自己的 `Player` 和 `GameSession`；
- 移动历史属于个人，保存在 `GameSession.roomHistory`；
- `GameServer` 对 `GameSession.execute(...)` 加共享世界锁，保证“两个玩家同时拿同一物品”时只有一个成功。

### 3.3 直接用 `Deque` 实现多级回退

`back` 采用后进先出的历史栈；进入传送房间时只把传送前的房间压栈，传送目的地不压栈，因此 `back` 返回传送前房间。存档需要按栈顶到栈底保存、恢复。

### 3.4 命令结果与界面分离

`GameSession.execute` 不再直接打印，而是返回 `CommandResult(output, finished)`。于是同一套游戏逻辑可以：

- 被 `Game` 打印到控制台；
- 被 `GameServer` 写入 Socket；
- 被 `GamePanel` 追加到 `JTextArea`。

### 3.5 文本协议分帧

Socket 是字节流，房间描述、物品列表和玩家列表都是多行。协议规定：

- 请求一行；
- 响应第一行是 `OK` / `ERROR` / `BYE`；
- 正文支持多行；
- 最后一行固定是 `.__ZUUL_END__`。

`NetworkClient` 和服务器共用 `WireProtocol` 读写帧，避免“一次读取只取一行”导致多行响应错位。UTF-8 显式指定，避免平台编码差异。

### 3.6 登录与密码

- 账号用户名 3—20 位字母、数字、下划线；密码 6—72 位。
- 注册时生成 16 字节随机盐，使用 PBKDF2WithHmacSHA256（120000 次迭代、256 位输出）计算哈希。
- 数据库只保存盐和哈希；校验使用 `MessageDigest.isEqual`。
- 同一账号不能在服务器同时在线两次。
- 登录失败的连接可重试；注册成功直接登录。

### 3.7 持久化选 SQLite

SQLite 是嵌入式关系数据库，不需要另外启动数据库服务；文件数据库可被服务器、GUI 和命令行进程同时打开。`Database` 每个操作使用短连接，避免长期事务和资源泄漏。

三张表：

- `accounts(username, salt, password_hash, created_at)`
- `settings(profile, font_size, theme)`
- `saves(profile, state, updated_at)`

SQLite 的 UPSERT 语法 `ON CONFLICT ... DO UPDATE` 用于保存设置和存档。`data/` 已加入 `.gitignore`。

### 3.8 单机存档编码

`GameStateCodec` 使用 Java `Properties` 文本保存：

- 玩家名、当前房间 id、负重上限；
- 背包物品名列表；
- 历史房间 id 列表（栈顶在前）；
- 每个房间当前物品名列表。

加载流程：先创建默认世界，把所有物品从房间中取出作为“物品目录”，再按存档把物品放回房间/背包。被吃掉的魔法饼干不在任何位置，属于合法缺失；其他物品缺失则抛出异常。这样能保存“饼干已经吃掉、上限已经增加”的状态。

### 3.9 掉线物品处理

`World.removePlayer` 会把离线玩家携带的物品放回其当前房间（如果同名物品不存在）。这是防止网络玩家长时间占用或意外丢失公共物品的折中设计。

### 3.10 GUI 的线程模型

Swing 更新只能在事件分派线程（EDT）。`GamePanel.sendCommand` 用 `SwingWorker` 在后台线程调用 `GameEndpoint.send`，在 `done()` 回到 EDT 更新 `JTextArea` 和按钮状态；网络 I/O 不会冻结窗口。系统设置对话框和登录对话框使用模态 `JDialog`/`JOptionPane`，提交前进行输入校验。

## 4. 测试策略

- 领域测试：`ItemTest`、`RoomTest`、`PlayerTest`、`WorldTest`。
- 命令/解析测试：`ParserTest`、`CommandWordsTest`、`CommandTest`、`GameTest`。
- 持久化测试：`DatabaseTest`、`PasswordHasherTest`、`UserSettingsTest`、`GameStateCodecTest`。
- 协议/服务器测试：`GameServerTest` 用临时 SQLite 文件启动真实服务器端口，再建立 `NetworkClient` 连接，覆盖注册、登录、共享世界、掉线和退出。
- GUI 结构测试：`GamePanelTest` 创建 Swing 面板、验证输出和主题切换。
- 测试共 71 个方法；测试不依赖公网，服务器测试使用系统分配的临时端口。

## 5. 局限与后续工作

- 网络协议没有 TLS，适合课程局域网演示；生产环境应加 TLS、限流和更细的权限控制。
- 网络模式共享世界，但每个账号的在线游戏状态尚未自动持久化；数据库目前保存账号、设置和单机存档。
- 没有聊天系统、好友、房间管理或断线重连。
- 无数据库连接池；SQLite 单文件足以支撑课程规模，高并发服务器应改用服务端数据库。
- GUI 仅提供命令按钮和文本输出，没有动画、地图绘制或资源图片。
- 未来可以增加 `use`/`open`/`lock` 等物品交互、任务、战斗和地图编辑。
