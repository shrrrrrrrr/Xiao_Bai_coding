# 交接文档索引

三份文档，一人一份，可直接转发（每人只需看自己那份，不用看别人的）。

| 文档 | 给谁 | 要改几个类 | 预计工作量 |
|---|---|---|---|
| [`B-Word编辑器对接说明.md`](B-Word编辑器对接说明.md) | B · Word 编辑器 | 1 个（`WordEditor`） | 1~2 小时 |
| [`C-资源管理与布局对接说明.md`](C-资源管理与布局对接说明.md) | C · 项目资源与工作空间 | 2 个（`ProjectTree`、`WorkspaceManager`） | 2~3 小时 |
| [`D-编译运行与终端对接说明.md`](D-编译运行与终端对接说明.md) | D · 编译运行与终端 | 2 个（`JavaRunService`、`Terminal`） | 3~4 小时 |

---

## 一句话版本（发群里用）

> 接口已统一在 `com.xiaobai.ide.api` 下，共 8 个。你们只需要给现有类加 `implements` + 几个方法，然后 `ServiceRegistry.get().register(XxxService.class, 你的实例)` 注册一行，IDE 会自动把你的面板换上去。
>
> 注册**必须放在 `MainFrame` 构造之后**。
>
> 详细步骤、可直接抄的代码、自测清单、常见坑，见各自文档。

---

## 共同的三条铁律

1. **只加不改**：接口里所有"可选能力"都是 `default` 方法，先不实现也能编译；你们不要改接口文件本身。
2. **`getComponent()` 必须返回同一实例**，重复调用不能新建。
3. **回调可能来自非 EDT 线程**，改 Swing 组件前请 `SwingUtilities.invokeLater`。

---

## 整合后的公共资料

| 资料 | 位置 |
|---|---|
| 统一接口源码 | `src/main/java/com/xiaobai/ide/api/` |
| 接口契约图 | `docs/uml/integrated/01-interface-contract.puml` |
| 总览组件图 | `docs/uml/integrated/00-overview.puml` |
| 三条跨模块时序 | `docs/uml/integrated/03-integration-sequence.puml` |
| 全组接口说明 | `docs/uml/integrated/README.md` |
| 渲染方式 | `docs/uml/integrated/README.md` 第一节 |

---

## 联调顺序建议

先 B，再 D，最后 C：

1. **B** 最简单（1 个类），先验证"AI 总结 → 写入 Word 编辑器"这条最有演示价值的链路；
2. **D** 居中（编译运行是答辩必演），验证完就能现场跑 `Hello World`；
3. **C** 涉及面板替换与事件方向，放最后避免早期就出现"两套标签页"干扰调试。

每完成一个人的接入，跑一次 `build.bat -Test`，确认 66 项自检仍全绿——这说明没有破坏编辑器核心。
