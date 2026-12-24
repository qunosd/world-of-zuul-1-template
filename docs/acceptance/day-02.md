# Day 2 验收记录（2026-12-24）

- 验收基线：`3d8f2e1`（`docs: correct Day 1 issue mapping`）
- 对应计划：四天计划中的 Day 2——网络多人完整跑通
- 对应 Issue：GitHub Issue #5 `Online multiplayer with login`

## 1. 验收目标

不依赖图形界面，使用真实 TCP 服务器和多个客户端验证：

1. 账号注册、登录，以及重名、错误密码、重复在线检查；
2. 两个玩家进入同一共享世界，能互相看到；
3. 房间物品是共享状态，一个玩家拿走后另一个玩家立即观察到；
4. 玩家移动后，同房间玩家显示随位置变化；
5. `who` 显示在线玩家和所在房间；
6. `drop` 后另一位玩家可以拾取，物品所有权真实转移；
7. `quit` 结束会话；玩家掉线时携带物品会放回当前房间；
8. 服务器在独立进程中监听端口，不使用图形界面。

## 2. 自动化验收

验收命令：

```text
.\mvnw.cmd -B -DforkCount=0 clean package
```

结果（2026-12-24 17:03，UTC+8）：

```text
Tests run: 71, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

其中 `GameServerTest` 的 5 个集成测试（真实 Socket + 临时 SQLite 数据库）覆盖：

- `shouldRegisterLoginAndRejectBadCredentials`：注册、错误密码、重复在线、关闭后重新登录；
- `shouldRejectDuplicateRegistration`：重复注册；
- `shouldShareRoomItemsAndPlayersBetweenOnlinePlayers`：同房玩家、物品共享、`who`、移动可见性、drop/take；
- `shouldReturnCarriedItemsWhenClientDisconnects`：断开后携带物品放回房间；
- `shouldCloseSessionAfterQuit`：`quit` 返回 `BYE` 并清理会话。

## 3. 真实多客户端走查

服务器命令（JDK 24 下使用 native-access 参数消除 SQLite 警告）：

```text
java --enable-native-access=ALL-UNNAMED -jar target/world-of-zuul-1.0.0.jar --server 4462
```

透明记录：服务器标准输出为 `World of Zuul server is listening on port 4462` 和 `Press Ctrl+C to stop.`；标准错误为空。

两个 Python TCP 客户端（只是测试工具，不依赖 Java API）连接 `127.0.0.1:4462`，完整问答记录见 [`day-02-network.txt`](day-02-network.txt)。关键步骤：

| 步骤 | 观察结果 |
| --- | --- |
| `REGISTER alice secret123` | `OK`，欢迎文本显示起始房间和 `book` |
| `REGISTER bob secret123` | `OK`，bob 看到 `Other players here: alice` |
| 再次 `REGISTER alice` | `ERROR / Username already exists.` |
| `LOGIN alice wrong123` | `ERROR / Invalid username or password.` |
| 已在线时再次 `LOGIN alice` | `ERROR / That account is already online.` |
| alice `LOOK` | 看到 `Other players here: bob` |
| alice `TAKE book` | `OK / You take the book.` |
| bob `LOOK` | 房间 `Items: none`，仍看到 alice |
| bob `WHO` | 列出 alice 和 bob（自己标记 `(you)`） |
| bob `GO east` | 到 lecture theatre；alice 的 `LOOK` 不再显示 bob |
| bob `BACK` | 回到 outside，alice 重新看到 bob |
| bob 尝试拿 alice 持有的书 | `There is no book here.` |
| alice `DROP book` | `OK / You drop the book.` |
| bob `TAKE book` | `OK / You take the book.`，物品转移成功 |
| bob `QUIT` | `BYE`；短暂等待后 alice `LOOK` 看到书回到 outside（掉线回收） |
| alice `QUIT` | `BYE` |

服务器进程在测试结束时停止；测试使用的 SQLite 数据只保存在本地 `data/` 目录（已由 `.gitignore` 排除）。

## 4. 协议与实现核对

- `WireProtocol`：请求单行；响应为 `OK/ERROR/BYE` + 多行正文 + `.__ZUUL_END__`；
- `NetworkClient`：登录、注册和游戏命令共用请求/响应读取；
- `GameServer`：一个共享 `World`，每个登录连接一个 `GameSession`，物品操作在 `world` 锁内同步；
- 重名/错误密码/重复在线均由服务器返回 `ERROR`；
- 客户端关闭（包括非正常断线）由 `finally` 清理在线表和 `Player`，携带物品回到当前房间；
- `ConsoleNetworkClient` 在 Day 0/初始化记录中已通过 `--client` 验证，并与 GUI 共用 `NetworkClient`。

## 5. 验收结论

**Issue #5 通过。** 网络多人的注册/登录、共享世界、同房显示、`who`、物品转移、移动可见性、退出和断线回收均已通过自动化集成测试和真实双客户端走查。Issue #5 在验收后关闭；Issue #6—#8 留给后续开发日继续验证。
