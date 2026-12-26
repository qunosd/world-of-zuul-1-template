# 验收截图

## 已提供

| 文件 | 内容 |
| --- | --- |
| [`day-3-actions-green.png`](day-3-actions-green.png) | Day 3 结束时的 GitHub Actions 页面：Day 1—Day 3 的 6 次 Maven 运行全部绿色 |
| [`day-3-commit-history.png`](day-3-commit-history.png) | Day 3 结束时的 GitHub Commits 页面：按 12/22—12/25 分日排列的提交记录 |

## 其他运行证据

以下内容以可复现的文本输出和测试形式保存在仓库中，避免再次依赖手工截图：

- 命令行过关与超重场景：`docs/sample-session.txt`、`docs/acceptance/day-01-cli.txt`；
- 单机物品、传送、回退、吃魔法饼干：`docs/sample-session.txt` 和 `GameTest`；
- 两个玩家在线、共享物品：`docs/acceptance/day-02-network.txt`；
- SQLite 跨 JVM 账号/设置/存档：`docs/acceptance/day-03-database.txt`；
- GUI 实际启动进程状态：`docs/acceptance/day-03-gui.txt`；
- 自动化测试与 CI：`src/test/`、`.github/workflows/maven.yml`、README 中的 CI badge。

Swing 图形界面的逐按钮视觉截图未自动采集：本机桌面自动化工具未能获得 Java 窗口的访问授权；GUI 启动已通过实际进程状态记录，交互逻辑由 `GamePanelTest`、`LocalGameEndpoint` 测试和 GUI 后端结构验证。需要像素级界面截图时，可在本机启动 `--gui` 后手动补充到本目录。
