# Day 4 验收与发布记录（2026-12-26）

- 验收基线：`d3532f5`（`docs: add day 3 database and GUI acceptance record`）
- 发布版本：`v1.0.0`（将在本验收提交上创建并推送）
- 对应计划：四天计划中的 Day 4——全功能集成、CI、报告、发布

## 1. 最终全量回归

执行时间：2026-12-26 23:46（UTC+8）

```text
.\mvnw.cmd -B -DforkCount=0 clean package
```

实际输出摘要：

```text
Tests run: 71, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
Finished at: 2026-12-26T23:46:29+08:00
```

产物：`target/world-of-zuul-1.0.0.jar`（shaded fat jar，内含 SQLite JDBC），随后已清理，不在仓库中保留构建产物。

## 2. 八项扩展最终状态

| Issue | 扩展 | 验收日 | 状态 |
| ---: | --- | --- | --- |
| #1 | Item、房间物品、`look` | 2026-12-23 | 通过并关闭 |
| #2 | Player、负重、`take`/`drop`/`items`、魔法饼干 | 2026-12-23 | 通过并关闭 |
| #3 | `back` 与多级回退 | 2026-12-23 | 通过并关闭 |
| #4 | 传送房间 | 2026-12-23 | 通过并关闭 |
| #5 | 网络多人、注册/登录、共享世界 | 2026-12-24 | 通过并关闭 |
| #6 | Swing GUI | 2026-12-25 | 通过并关闭 |
| #7 | SQLite 账号/设置/密码哈希 | 2026-12-25 | 通过并关闭 |
| #8 | 单机存档保存/恢复 | 2026-12-25 | 通过并关闭 |

各 Issue 下均有对应的验收评论；Day 1—Day 3 的验收记录分别位于：

- [`day-01.md`](day-01.md)、[`day-01-cli.txt`](day-01-cli.txt)；
- [`day-02.md`](day-02.md)、[`day-02-network.txt`](day-02-network.txt)；
- [`day-03.md`](day-03.md)、[`day-03-database.txt`](day-03-database.txt)、[`day-03-gui.txt`](day-03-gui.txt)。

## 3. 文档与展示材料

- `README.md`：完整功能、运行模式、操作示例、目录结构、任务对应表、CI badge；
- `REPORT.md`：原始工程分析、架构图、类图、网络/数据库/GUI 设计、测试、过程、反思；
- `COMMITS.md`：由 `tools/generate_commit_log.py` 生成的逐次提交快照，包含时间、短 SHA、说明、统计和涉及文件；
- `docs/screenshots/`：GitHub Actions 绿色页面、GitHub Commits 页面截图（Day 3 结束时快照）和 11 张本人手动采集的 GUI 截图；
- `docs/acceptance/`：四天验收记录和可复现的文本证据；
- `docs/template-baseline.txt`：改造前模板运行记录；
- GitHub Issues #1—#8 和 Actions 运行历史：外部过程证据。

截图索引与说明见 [`docs/screenshots/README.md`](../screenshots/README.md)。Day 4 后续（2026-12-27）：本人已手动补充 11 张 GUI 截图。其中 7 张覆盖本地单机的主菜单、传送与 `back`、不可拾取提示、保存成功、读取存档、浅色/深色设置；另外 4 张网络截图覆盖登录对话框、`net_alice26` 登录成功、两个 GUI 玩家同屏（互相能看到对方）以及共享物品状态（`net_bob26` 执行 `take book` 后 `net_alice26` 的 `look` 显示 `Items: none`）。网络 GUI 观察与 Day 2 的原始透明记录和 `GameServerTest` 一致。

截图和索引通过 `v1.0.0` 标签之后的文档提交补充，已发布的版本标签保持不动。

## 4. 仓库卫生检查

- `git status` 应为干净状态；
- `.gitignore` 排除了 `target/`、`data/`、`*.db`、IDE 文件和本地缓存；
- 本机用于推送的临时 GitHub token 为一次性 token，推送后已撤销，不保存在仓库或 Git 配置中；
- `.git/config` 仅保存个人仓库地址、用户名/邮箱和本机代理设置，不包含凭据；
- 最终工作区保留：参考源码（含 `.git`）、`开始阅读.md` 和 `world-of-zuul.zip`。

## 5. 发布动作

1. 提交本日文档：`docs: finalize report and day 4 acceptance record`；
2. 推送 `master`；
3. 在最终提交上创建附注标签并推送 `v1.0.0`：
   ```text
   git tag -a v1.0.0 -m "World of Zuul practice v1.0.0"
   git push origin v1.0.0
   ```
4. 最终 GitHub Actions 结果和标签页面由最终回复及 GitHub 图表确认。

**Day 4 验收结论：本地全量测试、打包、8 项 Issue、文档与展示证据均已就绪，版本可发布。**
