#!/usr/bin/env python3
"""Generate a readable Markdown summary of the current Git history.

Run from the repository root:  python tools/generate_commit_log.py
The generated snapshot cannot contain the commit that adds the snapshot
itself; the GitHub Commits page remains the complete live source of truth.
"""

from __future__ import annotations

import subprocess
from datetime import datetime
from pathlib import Path

REPO_URL = "https://github.com/qunosd/world-of-zuul-1-template"
OWNER = "qunosd"
FIELD = "\x1f"
RECORD = "\x1e"


def git_output(*args: str) -> str:
    return subprocess.check_output(["git", *args], text=True, encoding="utf-8")


def read_commits():
    output = git_output(
        "log",
        "--reverse",
        "--date=iso-strict",
        "--pretty=format:" + RECORD + "%H" + FIELD + "%ad" + FIELD + "%an" + FIELD + "%s",
        "--numstat",
    )
    commits = []
    for raw in output.split(RECORD):
        raw = raw.strip("\n")
        if not raw:
            continue
        lines = raw.splitlines()
        sha, date_text, author, subject = lines[0].split(FIELD)
        files = []
        for line in lines[1:]:
            if not line.strip():
                continue
            parts = line.split("\t")
            if len(parts) < 3:
                continue
            additions = 0 if parts[0] == "-" else int(parts[0])
            deletions = 0 if parts[1] == "-" else int(parts[1])
            path = parts[2]
            files.append((additions, deletions, path))
        commits.append({
            "sha": sha,
            "short": sha[:7],
            "time": datetime.fromisoformat(date_text).strftime("%Y-%m-%d %H:%M:%S"),
            "author": author,
            "subject": subject,
            "files": files,
            "additions": sum(item[0] for item in files),
            "deletions": sum(item[1] for item in files),
            "changed": len(files),
        })
    return commits


def render(commits):
    upstream = [item for item in commits if item["author"] != OWNER]
    personal = [item for item in commits if item["author"] == OWNER]
    head = commits[-1]["short"] if commits else "unknown"
    lines = [
        "# GitHub 提交记录",
        "",
        "> 本文件由 `tools/generate_commit_log.py` 根据 Git 历史自动生成，便于在仓库中直接查看每次提交。",
        "> 这是生成时的快照（基准提交 `" + head + "`）；Git 无法把生成本文件的提交自身哈希写进文件，",
        "> 因此最新提交请以 GitHub 的 [Commits 页面](" + REPO_URL + "/commits/master) 为准。",
        "",
        "- 个人仓库：" + REPO_URL,
        "- 默认分支：`master`",
        "- 上游模板原有提交：" + str(len(upstream)) + " 个（作者 Zukai Tang，2021 年）",
        "- 本次个人实践提交：" + str(len(personal)) + " 个（作者 qunosd，2026-12-22）",
        "- 提交关系：线性历史，没有合并提交",
        "- 完整历史与 diff：[GitHub Commits](" + REPO_URL + "/commits/master)",
        "- 自动检查：[GitHub Actions](" + REPO_URL + "/actions)",
        "",
        "## 一、个人提交（按时间顺序）",
        "",
        "| # | 时间（UTC+8） | Commit | 提交信息 | 改动统计 |",
        "| ---: | --- | --- | --- | --- |",
    ]
    for index, commit in enumerate(personal, 1):
        file_word = "file" if commit["changed"] == 1 else "files"
        lines.append(
            "| " + str(index) + " | " + commit["time"] + " | [" + commit["short"] + "]("
            + REPO_URL + "/commit/" + commit["sha"] + ") | " + commit["subject"] + " | "
            + str(commit["changed"]) + " " + file_word + ", +" + str(commit["additions"]) + "/-"
            + str(commit["deletions"]) + " |"
        )
    lines += ["", "### 每次提交涉及的文件", ""]
    for index, commit in enumerate(personal, 1):
        lines += [
            "<details>",
            "<summary><code>" + commit["short"] + "</code> · " + commit["subject"]
            + "（" + str(commit["changed"]) + " 个文件，+" + str(commit["additions"])
            + "/-" + str(commit["deletions"]) + "）</summary>",
            "",
        ]
        for additions, deletions, path in commit["files"]:
            lines.append("- `" + path + "` (+" + str(additions) + "/-" + str(deletions) + ")")
        lines += ["", "</details>", ""]
    lines += [
        "## 二、上游模板历史（Fork 保留，非本人提交）",
        "",
        "| # | 时间（UTC+8） | Commit | 提交信息 | 作者 | 改动统计 |",
        "| ---: | --- | --- | --- | --- | --- |",
    ]
    for index, commit in enumerate(upstream, 1):
        file_word = "file" if commit["changed"] == 1 else "files"
        lines.append(
            "| U" + str(index) + " | " + commit["time"] + " | [" + commit["short"] + "]("
            + REPO_URL + "/commit/" + commit["sha"] + ") | " + commit["subject"] + " | "
            + commit["author"] + " | " + str(commit["changed"]) + " " + file_word + ", +"
            + str(commit["additions"]) + "/-" + str(commit["deletions"]) + " |"
        )
    lines += [
        "",
        "## 三、如何查看完整记录",
        "",
        "1. 打开 [" + REPO_URL + "/commits/master](" + REPO_URL + "/commits/master)；",
        "2. 每条记录左侧是作者和提交信息，右侧是提交时间、短 SHA 和提交状态；",
        "3. 点击短 SHA 或提交信息，可以看到该次提交修改了哪些文件，以及逐行 diff；",
        "4. 点击某次提交的 **Browse files** 可以查看当时的完整仓库快照。",
        "",
        "更新本文件：在仓库根目录运行 `python tools/generate_commit_log.py`。",
        "",
    ]
    return "\n".join(lines)


if __name__ == "__main__":
    output_path = Path(__file__).resolve().parent.parent / "COMMITS.md"
    output_path.write_text(render(read_commits()), encoding="utf-8", newline="\n")
    print("wrote", output_path)
