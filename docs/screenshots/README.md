# 验收截图

## GUI 截图：本地单机

以下 7 张截图由本人在本机启动 `--gui` 后，用 Windows 截图工具采集，均为 1542×1161 的 PNG：

| 文件 | 内容 |
| --- | --- |
| [`gui-main-menu.png`](gui-main-menu.png) | 主菜单：本地游戏、继续本地存档、网络游戏、启动本机服务器、界面设置、退出 |
| [`gui-local-game.png`](gui-local-game.png) | 本地单机窗口：欢迎文本、`look`、`take book`、`items`，显示 `2/5 kg` |
| [`gui-portal-back.png`](gui-portal-back.png) | 本地单机：`go north` 进入传送后的计算实验室，`back` 返回起点 |
| [`gui-unpickable-server.png`](gui-unpickable-server.png) | 不可拾取物品提示：`take server` → `You cannot pick up the server.`；同时显示重复拿书提示 |
| [`gui-save-game.png`](gui-save-game.png) | 保存游戏成功：`Game saved to database.` |
| [`gui-load-settings-light.png`](gui-load-settings-light.png) | 读取存档成功：`Loaded saved game.`；浅色主题下打开界面设置，字体大小 25 |
| [`gui-settings-dark.png`](gui-settings-dark.png) | 深色主题已应用，界面设置对话框显示 `dark`、字体大小 25；读取存档后 `back` 等按钮仍可用 |

## GUI 截图：网络多人

以下 4 张为 2026-12-27 由本人用 Windows 截图工具手工采集的网络多人验收截图：

| 文件 | 尺寸 | 内容 |
| --- | --- | --- |
| [`gui-network-login.png`](gui-network-login.png) | 1481×1161 | “网络游戏登录”对话框：`localhost`、端口 `4444`、用户名 `net_alice26`、密码已掩码、勾选“注册新账号（注册后直接登录）” |
| [`gui-network-alice-online.png`](gui-network-alice-online.png) | 1481×1161 | `net_alice26` 注册并登录成功，窗口标题为 `World of Zuul — net_alice26（在线多人）` |
| [`gui-network-two-players.png`](gui-network-two-players.png) | 2558×1529 | 两个在线玩家同屏：左侧 `net_bob26` 的 `look` 显示 `Other players here: net_alice26`；右侧 `net_alice26` 的 `look` 显示 `Other players here: net_bob26` |
| [`gui-network-shared-item.png`](gui-network-shared-item.png) | 2559×1526 | 共享物品状态：左侧 `net_bob26` 执行 `take book` 显示 `You take the book.`；右侧 `net_alice26` 再执行 `look` 显示 `Items: none`，并仍能看到 `Other players here: net_bob26` |

至此，网络登录对话框、单玩家在线、两个 GUI 玩家同屏以及共享物品状态均已补齐截图；原始透明记录 [`docs/acceptance/day-02-network.txt`](../acceptance/day-02-network.txt) 和 `GameServerTest` 仍在。

## GitHub 页面截图

以下 2 张为 2026-12-26 通过桌面浏览器采集：

| 文件 | 内容 |
| --- | --- |
| [`day-3-actions-green.png`](day-3-actions-green.png) | Day 3 结束时的 GitHub Actions 页面：Day 1—Day 3 的 6 次 Maven 运行全部绿色 |
| [`day-3-commit-history.png`](day-3-commit-history.png) | Day 3 结束时的 GitHub Commits 页面：按 12/22—12/25 分日排列的提交记录 |

## 其他运行证据

以下内容以可复现的文本输出和测试形式保存在仓库中：

- 命令行过关与超重场景：`docs/sample-session.txt`、`docs/acceptance/day-01-cli.txt`；
- 单机物品、传送、回退、吃魔法饼干：`docs/sample-session.txt` 和 `GameTest`；
- 两个玩家在线、共享物品：`docs/acceptance/day-02-network.txt`；
- SQLite 跨 JVM 账号/设置/存档：`docs/acceptance/day-03-database.txt`；
- GUI 实际启动进程状态：`docs/acceptance/day-03-gui.txt`；
- 自动化测试与 CI：`src/test/`、`.github/workflows/maven.yml`、README 中的 CI badge。

GUI 启动与交互逻辑还由 `docs/acceptance/day-03-gui.txt`、`GamePanelTest`、`LocalGameEndpoint` 后端结构测试及上述手工截图共同佐证。
