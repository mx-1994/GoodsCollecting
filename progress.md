# GoodsCollecting — 当前迭代工作台（Active Scratchpad）

> **边界说明**：本文件仅记录**当前在途任务、阻塞点与本轮待办**（控制在轻量看板规模）。
> 需求基线、架构契约与正式发版历史分别由 [docs/PRD.md](docs/PRD.md)、[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)、[docs/CHANGELOG.md](docs/CHANGELOG.md) 唯一维护；每完成一个版本/里程碑，将变更归档至 `docs/` 并清空本文件已办条目。

## 当前基线
- **已归档版本**：`v1.0.0`（Android 17 / Room Schema v4 / 33 项单测通过 / Release APK `3.01 MB`）
- **当前状态**：1.0 功能与文档归档完成，等待真机终轮验收或开启下一轮需求迭代。

## 在途任务（In Progress）
- （当前无进行中开发任务）

## 本轮待办（Immediate Next）
- [ ] **真机覆盖升级走查**：在 Android 17 真机安装 `app-release.apk`，验证 Room `v2/v3 → v4` 无损迁移、删卡蓄能自动入奖池、自律行为打卡、1:1 兑换奖金与奖池调拨全链路。
- [ ] **SAF 备份恢复真机闭环**：导出含自定义圆形图标 + 奖池流水 + 自律行为/流水的 `.json` → 卸载重装 → 分别验证覆盖恢复与合并导入。

## 阻塞点与备忘（Blockers / Notes）
- 本地 Windows 挂代理执行 Gradle 会触发 TLS 断链，构建前须清空 `HTTP_PROXY` / `HTTPS_PROXY`（详见 [README.md](README.md)）。
- 长期技术债与低优先级优化项统一维护在 [docs/CHANGELOG.md](docs/CHANGELOG.md#遗留技术债与待优化项technical-debt--backlog)，不再在此重复罗列。
