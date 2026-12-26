# 四天冲刺计划：完成全部 8 项扩展

> 适用日期：2026-12-22 晚启动，2026-12-23 至 2026-12-26 为四个开发日，12-27 留作缓冲，12-31 前交报告。
>
> 范围不是“挑 3 项”，而是模板 README 列出的全部方向：物品、玩家/背包、多级 `back`、传送、网络多人、GUI、数据库。四天完成这些内容强度很高，建议每天预留 8—11 小时，按“先核心、再联网、再界面与持久化、最后质量”的顺序推进；不要先做 GUI 再补网络。

## 一、完成范围

| # | 扩展方向 | 必须交付的内容 |
| ---: | --- | --- |
| 1 | 房间/物品/`look` | `Item`、`Room` 物品容器、`look` 输出 |
| 2 | `back` | 返回上一房间 |
| 3 | 多级 `back` | 栈保存历史，连续回退到起点 |
| 4 | 传送房间 | `portal`，进入后自动到 `lab`；`back` 可回到传送前 |
| 5 | `Player`/负重/`take`/`drop`/`items`/`eat` | 玩家、背包、重量上限、魔法饼干 |
| 6 | 网络多人 | TCP 服务器、多客户端、账号注册/登录、共享世界、控制台网络客户端 |
| 7 | 图形界面 | Swing 单机/联网客户端，按钮执行游戏功能，登录/注册/设置/存档 |
| 8 | 数据库 | SQLite 保存账号、单机存档和用户设置；密码哈希存储 |

最终可运行的三个形态：命令行单机、图形界面（本地/联网）、多进程网络服务器 + 客户端。

## 二、今晚（12 月 22 日，约 60—90 分钟）

1. 在 GitHub Fork 模板仓库，确认显示 `forked from wutaise/world-of-zuul-1-template`。
2. 将个人仓库地址登记到腾讯文档：<https://docs.qq.com/form/page/DVlBUZnNmYnhnT0Ns>。
3. 设置 Git 身份并 clone **个人 Fork**：
   ```text
   git config --global user.name "你的 GitHub 显示名"
   git config --global user.email "你的 GitHub 提交邮箱"
   git clone https://github.com/<你的账号>/world-of-zuul-1-template.git
   ```
4. 用 JDK 17+ 运行原模板，确认能执行 `help`、`go north`、`quit`，记录基线截图。
5. 建 8 个 GitHub Issue（见第七节），分别对应上表 8 项。

**今晚验收：** Fork 和表单完成、原项目可运行、Issue 已建立。

## 三、Day 1：12 月 23 日（核心玩法全部跑通）

目标：在今天结束前，不依赖网络、GUI、数据库，也能演示全部单机规则。

### 上午（2—3 小时）：读原工程、写设计记录、搭构建

- 画出原始类图，写 `docs/design-notes.md`：列出 `Game` 职责集中、命令字符串耦合、缺少 `Player`/`Item`、无法测试等问题。
- 建立 Maven 目录结构：`src/main/java`、`src/test/java`，添加 `pom.xml`、`.gitignore`。
- 决定核心层次：`CommandWord` 枚举 → `Parser` → `GameSession` → `World`/`Room`/`Player`/`Item`。

**提交：**
```text
docs: add four-day plan and design notes
build: adopt Maven standard project layout
refactor: replace string command words with CommandWord enum
```

### 下午（4—5 小时）：对象模型与扩展

- `Item`：名称、描述、重量、可拾取；`MagicCookie` 继承 `Item`，增加 `capacityBonus`。
- `Room`：`Map<String,Item>`、物品增删查、总重、物品描述、传送目的地、房间 id。
- `Player`：姓名、当前房间、背包、当前重量、负重上限、`canCarry`、增删物品。
- `World`：默认地图、房间、玩家集合、房间物品共享、同房间其他玩家查询。
- 实现并测试：`look`、`take`、`drop`、`items`、`back`、`eat`、传送。
- 初始配置：负重 5 kg；`book`/`lantern`/`mug`/`key`/`cookie`/`server`；`cookie` 吃后 +5 kg；`portal -> lab`。

**提交：**
```text
feat: add Item and room inventory
feat: add Player inventory and carrying limit
feat: add look, items, take, drop and eat commands
feat: add multi-level back history and teleporter
test: cover core gameplay rules
```
**Day 1 验收：** `mvn test` 通过核心玩法测试；命令行能演示拿书、超重失败、吃饼干、连续 `back`、传送。实际验收记录见 [`docs/acceptance/day-01.md`](acceptance/day-01.md)。

## 四、Day 2：12 月 24 日（网络多人完整跑通）

目标：不依赖 GUI，先用两个控制台客户端验证真正的多人共享世界。

### 上午（3—4 小时）：协议与服务器骨架

- `WireProtocol`：一行请求；响应为 `OK/ERROR/BYE` + 多行正文 + 结束标记 `.__ZUUL_END__`，解决多行房间描述的分帧。
- `NetworkClient`：连接、登录、注册、发送游戏命令，统一 UTF-8。
- `GameServer`：
  - `ServerSocket` 监听，线程池处理客户端；
  - `ClientHandler` 处理未登录/已登录两种状态；
  - 一个共享 `World` + 每个连接一个 `GameSession`；
  - 命令执行时同步共享世界，避免两个玩家同时抢同一件物品。

### 下午（3—4 小时）：登录与共享状态

- 服务器接入 `Database` 的注册/登录：用户名 3—20 位字母数字下划线，密码 6—72 位；密码 PBKDF2-HMAC-SHA256 + 随机盐。
- 重名注册、错误密码、同一账号重复在线、断开后清理、`quit` 返回 `BYE`。
- 玩家掉线时把背包物品放回当前房间，避免物品丢失。
- 同房间玩家在 `look`/欢迎文本中显示；`who` 列出所有在线玩家。
- 编写 `GameServerTest`：注册/登录、非法凭据、共享物品、在线/离线、退出。

**提交：**
```text
feat: add TCP game protocol and NetworkClient
feat: add multiplayer GameServer with login
feat: share rooms, items and online players across sessions
test: cover multiplayer registration and shared world
```

**Day 2 验收：** 打开服务器，两个客户端分别注册 `alice`、`bob`；两边都看到对方，`alice` 拿走 book 后 `bob` 的 `look` 不再显示 book。实际验收记录见 [`docs/acceptance/day-02.md`](acceptance/day-02.md)。

## 五、Day 3：12 月 25 日（数据库 + 图形界面）

目标：完成第 7、8 项，并打通 GUI 的单机、联网、设置和存档。

### 上午（3—4 小时）：SQLite 持久化

- 添加 SQLite JDBC 依赖和可执行 fat jar 的 shade 配置。
- `Database` 建三张表：`accounts`、`settings`、`saves`。
- 实现 `register`、`authenticate`、`saveSettings/loadSettings`、`saveGame/loadGame/deleteGame`。
- `UserSettings`：字体大小 12—32、light/dark 主题。
- `PasswordHasher`：PBKDF2WithHmacSHA256、随机盐、`MessageDigest.isEqual` 比较。
- `GameStateCodec`：保存玩家、当前位置、上限、历史、背包、房间物品；恢复后继续 `back` 可用。
- 写 `DatabaseTest`、`PasswordHasherTest`、`UserSettingsTest`、`GameStateCodecTest`。

**提交：**
```text
feat: add SQLite Database, password hashing and user settings
feat: persist and restore single-player game state
test: cover database, settings and save codec
```

### 下午（4—5 小时）：Swing 图形界面

- `GameEndpoint` 抽象本地和远程后端；`LocalGameEndpoint`、`NetworkGameEndpoint`。
- `GamePanel`：输出区、命令输入框、方向/查看/物品/返回/帮助/玩家按钮、拿取/放下/吃掉弹窗、“保存游戏”（仅本地）、“设置”、“主菜单”。
- `GuiApplication`：主菜单卡片、本地新游戏、读取存档、网络登录对话框、设置对话框、内置服务器按钮。
- `NetworkLoginDialog`：服务器地址、端口、用户名、密码、注册复选框，输入校验。
- 设置保存到 SQLite；字体/主题应用到游戏输出区。
- 网络请求使用 `SwingWorker`，避免冻结事件线程。
- 写 `GamePanelTest`（可在 headless 下创建 JPanel 并渲染本地会话）。

**提交：**
```text
feat: add local and remote GameEndpoint implementations
feat: add Swing GUI with game commands, login and settings
feat: support saving and loading local games from the GUI
test: add Swing panel smoke test
```

**Day 3 验收：** `java -jar target/world-of-zuul-1.0.0.jar --gui` 能打开主菜单；本地新游戏、保存、读取、设置、联网登录均能演示；`data/zuul.db` 有数据。实际验收记录见 [`docs/acceptance/day-03.md`](acceptance/day-03.md)。

## 六、Day 4：12 月 26 日（全功能集成、CI、报告、发布）

### 上午：全量测试与修复

- 运行 `.\mvnw.cmd clean package`，确认 `Tests run: 71`、0 失败（至少不少于 70 个有效测试）。
- 如果本机 JDK 24 的 Surefire fork 有问题：
  ```text
  .\mvnw.cmd -DforkCount=0 test
  ```
- 手工回归四条路径：
  1. 命令行单机；
  2. GUI 本地新游戏 → 拿/放/吃 → 保存 → 主菜单 → 继续本地存档；
  3. GUI 本地启动服务器 → 另一个 GUI/控制台注册登录；
  4. 重启服务器后原账号可登录（SQLite 持久化）。
- 记录 `docs/sample-session.txt`、`docs/network-demo.txt`、`docs/console-client-demo.txt`。

### 下午：报告、截图、推送

- 更新 `README.md`：功能、模式、命令、运行方法、数据库位置、任务对应。
- 完成 `REPORT.md`：原始工程分析、设计改进、网络协议、数据库表、GUI、测试、Git 过程、问题反思，全部使用 Mermaid 图。
- 截图放入 `docs/screenshots/`：主菜单、单机游戏、网络登录、两个玩家共享物品、设置、存档、Actions 绿色页面、提交历史。
- 在 GitHub Actions 确认 `Java CI with Maven` 成功，JaCoCo artifact 可下载。
- 创建标签并推送：
  ```text
  git tag -a v1.0.0 -m "World of Zuul practice v1.0.0"
  git push origin master
  git push origin v1.0.0
  ```
- 最终检查 `.gitignore`：不要提交 `target/`、`data/`、`.idea/`、本地数据库文件。

**提交：**
```text
test: complete end-to-end and GUI coverage
docs: update README with all game modes
docs: complete report with architecture and process
chore: release v1.0.0
```

**Day 4 验收：** 最终全量回归、文档定稿、CI 截图和发布标签的实际记录见 [`docs/acceptance/day-04.md`](acceptance/day-04.md)。

## 七、建议的 8 个 GitHub Issue

1. **Item, room inventory and look** — 任意数量物品、属性、描述、总重。
2. **Player, carrying limit and item commands** — `take`/`drop`/`items`/`eat`/负重。
3. **Multi-level back** — 连续返回起点。
4. **Teleporter room** — 自动传送、回退语义。
5. **Online multiplayer with login** — 注册、登录、共享世界、同房玩家、`who`。
6. **Swing GUI** — 本地/联网游戏、按钮、弹窗、设置。
7. **SQLite settings and accounts** — 账号、密码哈希、主题/字体。
8. **Save/load game state** — 存档编码、恢复历史与物品、继续游戏。

每个 Issue 的验收标准直接使用上表“必须交付内容”；提交信息用 `Refs #n` 或 `Closes #n` 关联。

## 八、提交节奏与红线

- **提交频率：** 每完成一个类/一个功能/一个测试就提交；每天至少 push 2—3 次。
- **提交信息：** `feat:`、`fix:`、`test:`、`docs:`、`refactor:`、`ci:`、`chore:`。
- **不提交：** `target/`、`out/`、`.idea/`、`*.iml`、`data/`、含密码/Token 文件。
- **不在模板仓库开发：** 仅在个人 Fork 中工作。
- **不一次性推送：** 四天的 commit 历史就是过程材料。
- **个人独立性：** 代码、测试、报告须能由你解释；使用外部资料/AI 辅助时按课程要求如实说明。

## 九、如果某一天进度落后

全部功能不能通过“删功能”解决，优先保住**可运行闭环**，再补体验：

1. GUI 先保证本地/联网基本操作，减少装饰和按钮数量，不删登录、按钮执行游戏、设置/存档；
2. 网络先保证两客户端共享世界和登录，聊天、好友、房间管理本来就不在本范围；
3. 数据库先保证账号、设置、单机存档三张表，不增加无关统计；
4. 文档可以后补，但 `REPORT.md`、README、测试、CI 不可缺。

如果四天内确实无法从零完成，应优先保证一个可演示的完整版本并如实记录进度，不要把未完成功能标记为已完成。
