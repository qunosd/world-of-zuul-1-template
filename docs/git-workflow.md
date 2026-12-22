# Git 操作清单（个人 Fork）

## 1. 首次配置

```text
git config --global user.name "你的 GitHub 显示名"
git config --global user.email "你的 GitHub 提交邮箱"
git config --global init.defaultBranch master

git clone https://github.com/<你的 GitHub 账号>/world-of-zuul-1-template.git
cd world-of-zuul-1-template
git remote -v
```

确认 `origin` 指向的是**自己的** Fork，而不是 `wutaise/world-of-zuul-1-template`。

## 2. 每天开始前

```text
git pull --rebase origin master
git status
```

如果 `git status` 显示有未提交修改，先决定是提交还是丢弃，不要带着不明修改继续开发。

## 3. 一个小功能一个提交

推荐流程：

```text
git add src/main/java/cn/edu/whut/sept/zuul/Item.java
git add src/main/java/cn/edu/whut/sept/zuul/Room.java
git commit -m "feat: add Item model and room item container"

git add src/test/java/cn/edu/whut/sept/zuul/ItemTest.java
git add src/test/java/cn/edu/whut/sept/zuul/RoomTest.java
git commit -m "test: cover Item and Room item behaviour"

git push origin master
```

一次提交只包含一个主题。不要用 `git add .` 把临时文件、IDE 配置一起提交。

## 4. 功能分支（可选但推荐）

如果已经熟悉 Git，可以每个功能开一个短分支：

```text
git switch -c feature/player-inventory
# 开发、测试、提交
git push -u origin feature/player-inventory
```

然后在 GitHub 上开一个自己合并的 Pull Request。PR 描述里写：

- 改了什么；
- 怎么测试；
- 对应哪个 Issue（例如 `Closes #2`）。

PR 合并后再拉回本地：

```text
git switch master
git pull --rebase origin master
```

如果不熟悉分支，直接用 `master` 上的小提交也符合课程要求。

## 5. GitHub Issue 与提交的关联

创建 Issue 后，提交信息可以写：

```text
feat: add Player inventory and weight limit

- add Player class with room and inventory
- add 5 kg initial carrying limit

Refs #2
```

如果确实完成了该 Issue，可以使用 `Closes #2`，推送后 GitHub 会自动关闭 Issue。

## 6. 发布版本

Day 4 最终检查后：

```text
git tag -a v1.0.0 -m "World of Zuul practice v1.0.0"
git push origin master
git push origin v1.0.0
```

## 7. 回退与查看

```text
git log --oneline --graph --decorate --all
git show <commit-id>
git diff
git restore <file>
```

不要用 `git reset --hard` 处理未确认的内容；它会直接丢弃本地修改。

## 8. 提交前的 10 秒检查

```text
git status
```

确认：

- 没有 `target/`、`out/`、`.idea/`、`*.iml`；
- 没有本机绝对路径；
- 没有账号、密码、Token；
- 当前修改属于本次提交主题；
- 提交信息能说明“为什么改”，不只写“update”。
