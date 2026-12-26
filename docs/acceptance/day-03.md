# Day 3 验收记录（2026-12-25）

- 验收基线：`6ca0c2b`（`docs: add day 2 network acceptance record`）
- 对应计划：四天计划中的 Day 3——SQLite 持久化与 Swing 图形界面
- 对应 Issue：GitHub Issue #6（Swing GUI）、#7（SQLite accounts/settings）、#8（Save/load game state）

## 1. 验收目标

1. SQLite 保存账号、密码哈希、用户设置和单机游戏状态；
2. 重启进程后账号、设置和存档仍然存在；
3. 存档能够恢复玩家、当前位置、背包、负重上限、历史栈和房间物品；
4. Swing 图形界面能够实际启动，主菜单和游戏面板的组件测试通过；
5. GUI 本地保存/读取和设置逻辑与数据库后端接通；
6. 注册、设置、存档的自动化测试与新的跨进程手工走查均通过。

## 2. 自动化验收

验收命令：

```text
.\mvnw.cmd -B -DforkCount=0 clean package
```

结果（2026-12-25 12:09，UTC+8）：

```text
Tests run: 71, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

与本日范围直接相关的测试：

| 测试类 | 测试数 | 验证内容 |
| --- | ---: | --- |
| `DatabaseTest` | 4 | 注册、正确/错误密码、重名、非法凭据、设置读写、存档增删查 |
| `PasswordHasherTest` | 2 | PBKDF2 哈希、随机盐、校验、非法输入 |
| `UserSettingsTest` | 3 | 默认设置、深色主题、字体范围和非法值 |
| `GameStateCodecTest` | 4 | 玩家/房间/背包/历史/房间物品的往返、损坏存档拒绝 |
| `GamePanelTest` | 2 | Swing 面板创建、欢迎内容、设置应用、本地端点读写 |
| `GameServerTest` | 5 | 真实 Socket + 临时 SQLite 的注册登录、断开清理和会话 |
| 全部其他回归测试 | 51 | 不在本日新增范围，但全量回归通过 |

`src/test/java/cn/edu/whut/sept/zuul/DatabaseTest.java` 使用临时 SQLite 文件；每个测试的数据库互相隔离。

## 3. SQLite 跨进程手工走查

为了验证“数据库不是只在同一个 Java 对象里有效”，使用独立编译的临时验收程序，先在一个 JVM 中写入，再启动第二个 JVM 重新打开同一个 `data/zuul.db` 读取。完整输出见 [`day-03-database.txt`](day-03-database.txt)。

写入进程：

```text
== write process ==
register=true
authenticate=true
saved settings: fontSize=22, theme=dark
saved game: room=office, history=lab>outside, inventory=book,key, maxWeight=10
accountExists=true
WRITE_OK
```

在保存前，`day3_user` 已通过命令序列 `take book` → `go south` → `take cookie` → `eat cookie` → `take key` → `go east` 进入 `office`，历史为 `lab > outside`，容量从 5 kg 提升到 10 kg。

读取进程（全新的 JVM、同一个数据库文件）：

```text
== read process (fresh JVM, same SQLite file) ==
authenticate=true
loaded settings: fontSize=22, theme=dark
save found=true
player=Day3Player
currentRoom=office
maxCarryWeight=10
inventory=book,key
history=lab>outside
READ_OK
```

这说明账号、设置和完整游戏状态都真正落盘，且不依赖单个 JVM 的内存。

## 4. Swing 图形界面验收

实际启动：

```text
C:\Program Files\Java\jdk-24\bin\javaw.exe --enable-native-access=ALL-UNNAMED -jar target\world-of-zuul-1.0.0.jar --gui
```

5 秒后的进程状态记录在 [`day-03-gui.txt`](day-03-gui.txt)：

```text
launched=True
windowTitle=World of Zuul
responding=True
```

这确认 `GuiApplication` 成功构造并显示窗口，事件线程仍在响应。自动化窗口关闭后进程已被清理。

### 界面与后端结构

- `GuiApplication` 主菜单：本地游戏（新开始）、继续本地存档、网络游戏（登录/注册）、启动本机服务器、界面设置、退出；
- `GamePanel`：方向按钮、`look`、`items`、`back`、`help`、`who`、拿取/放下/吃掉弹窗、保存游戏、设置、主菜单、自由命令输入；
- `NetworkLoginDialog`：服务器地址、端口、用户名、密码、注册复选框，带输入校验；
- `SettingsDialog`：字体大小 12—32、light/dark 主题；
- `LocalGameEndpoint.exportState()` 调用 `GameStateCodec.encode`，GUI 保存按钮把文本写入 SQLite 的 `saves` 表；
- 主菜单“继续本地存档”读取 `saves.state` 并交给 `GameStateCodec.decode` 恢复；
- 网络请求使用 `SwingWorker`，在后台线程执行 command，再在事件线程更新文本区。

图形界面操作逻辑的自动化测试由 `GamePanelTest` 覆盖：构造面板、显示欢迎文本、切换到 20 号字体和深色主题、追加输出、验证本地端点可用。完整的按钮点击/对话框视觉回归没有自动化截图工具权限，本记录以进程启动、组件测试和后端调用测试作为验收证据。后续（2026-12-27）本人已手动补充 11 张 GUI 截图（7 张本地单机、4 张网络多人），索引见 [`docs/screenshots/README.md`](../screenshots/README.md)。

## 5. 验收结论

| Issue | 验收项 | 结论 | 证据 |
| --- | --- | --- | --- |
| #6 | Swing GUI | 通过 | GUI 实际启动，窗口标题 `World of Zuul`，`responding=True`；`GamePanelTest` 通过 |
| #7 | SQLite accounts/settings | 通过 | `DatabaseTest`、`PasswordHasherTest`、`UserSettingsTest`；跨 JVM 注册/登录/设置读取 |
| #8 | Save/load game state | 通过 | `GameStateCodecTest`；跨 JVM 存档恢复房间、背包、容量、历史 |

**Issue #6、#7、#8 在验收后关闭。** 至此模板 README 的 8 项扩展全部完成验收；Day 4 继续做整体回归、截图、报告定稿和发布准备。
