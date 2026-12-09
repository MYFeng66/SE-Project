# 项目规范（STANDARD）

> 校园二手交易平台 · 开发规范与约定
> 版本：v1.0（2026-12-08）
> 适用范围：`ResalePlatform` 后端与 `static/` 前端

## 0. 总原则

**同一件事，全项目只允许一种做法；做法写在这里；例外必须在 commit 说明。**

- 本规范是**渐进式**的：新代码必须遵守，旧代码在修改时顺手收敛。
- 禁止为了"符合规范"做全量重写，稳定优先。
- 规范不是教条：如果某条规则长期不适用，改这份文档，而不是默默绕过。

---

## 1. 分层与包结构

```
com.se.project.resaleplatform
├── controller            # HTTP 边界：参数绑定、调用 Service、返回 Result
│   └── admin             # 管理端接口
├── service / service.impl# 业务规则、状态流转、事务
├── mapper                # SQL / MyBatis-Plus Mapper
├── entity                # DO：与数据库表一一对应
├── dto                   # 入参根包：Result 放这里
│   ├── form              # 写入参：XxxForm
│   └── query             # 查询入参：XxxQuery
├── vo                    # 出参：视图对象
├── config                # 配置、全局异常处理
├── interceptor           # 登录/角色拦截
└── utils                 # 工具类
```

职责铁律：

| 层 | 只做 | 不做 |
| --- | --- | --- |
| Controller | 参数绑定、`@Valid`、调用 Service、`Result` 包装 | 写业务规则、直接调 Mapper、拼装复杂展示字段 |
| Service | 业务校验、状态流转、事务、组装 VO | 返回 `ResponseEntity`、处理 HTTP 细节 |
| Mapper | SQL 与单表/多表查询 | 写业务判断、返回 VO |

- Controller 不允许直接调用 Mapper。
- Mapper 不允许返回 VO。
- 状态机的"允许/禁止"只在 Service 里判断，前端只根据 `status` 渲染，不自行发明流转。

---

## 2. 领域模型（最重要）

| 对象 | 用途 | 规则 |
| --- | --- | --- |
| Entity（DO） | 表映射 | 只映射表字段；展示字段用 `@TableField(exist=false)` 最多 3 个，超出必须抽 VO |
| Form / DTO | 写操作入参 | 禁止用 Entity 接请求；只暴露允许前端设置的字段 |
| Query | 查询入参 | 参数超过 4 个或含可选筛选条件时建 Query 类 |
| VO | 接口出参 | 按页面裁剪、聚合、嵌套；**永远是出参** |
| Map | 动态结构 | 只用于统计报表、第三方透传；**有前端契约的接口禁止返回 Map** |

**必须建 VO 的三类场景**（满足其一）：

1. 含敏感字段（密码、手机号、内部备注等）；
2. 需要聚合多表信息（如商品 + 卖家昵称/头像、订单 + 商品/退款）；
3. 页面需要裁剪字段、格式化或嵌套列表。

**不需要 VO 的场景**：字段全部公开、平铺、无聚合、页面需求稳定（例：商品详情可直返实体）。

其他规则：

- 敏感字段永不出现于响应：`User.passwordHash` 必须加 `@JsonIgnore` 兜底；公开资料接口用 VO 白名单（已有空 `vo/UserVO.java`，从 `UserProfileVO` 开始启用）。
- 转换方式统一**手写静态方法** `toVO()` / `Assembler`，放在 `vo` 包或 Service 内；不引入 MapStruct。
- 状态文案（如"待发货"）：前端映射或后端 `statusText` **二选一**，不许两边各维护一份。

---

## 3. 接口规范

- 路径：资源用复数 + 动作子路径，如 `/orders/{orderNo}/pay`、`/reservations/{id}/confirm`。**已上线的路径不改**，避免破坏前端。
- 统一响应：一律 `Result`（`success / errMessage / data / total`）；成功 `Result.success(data[, total])`；失败 `Result.fail("人话")`。
- 分页：列表统一 `page` / `size` 参数，返回 `data=list` + `total`；聊天消息继续用游标（`afterId/beforeId`），不混用页码。
- 时间：后端返回 `LocalDateTime`（ISO 格式），由前端格式化显示。
- 鉴权：需要登录的 Service 必须调用 `UserHolder.requireUserId()`；`/admin/**`、`/cs/**` 的角色由拦截器校验。新增匿名接口需在契约中注明。
- **契约先行**：新增或修改接口，先在 `docs/api-contract.md` 按四段式写契约（路径 / 请求格式 / 返回格式 / 后端接收位置），再写实现，前端按契约开发。

---

## 4. 参数校验

- 引入 `spring-boot-starter-validation`；Form/DTO 字段用 `@NotBlank`、`@NotNull`、`@Size`、`@Pattern` 等注解。
- Controller 入参加 `@Valid`。
- `WebExceptionAdvice` 增加 `MethodArgumentNotValidException` 处理，返回第一条校验失败信息（默认它会落到"系统繁忙"分支）。
- Service 只保留**业务校验**（状态机、归属、库存），格式校验交给注解。

---

## 5. 异常与日志

- 业务拒绝：`throw new RuntimeException("人话")` 或 `Result.fail("人话")`，由 `WebExceptionAdvice` 统一转换；对外绝不返回堆栈。
- 系统异常：捕获兜底文案"系统繁忙，请稍后重试"，细节记日志。
- 关键流转必须打日志（`log.info`）：下单、支付、发货、收货、退款、审核、封禁。
- 禁止打印密码、token、完整手机号、`passwordHash`。

---

## 6. 前端规范

- **接口唯一出口是 `js/api.js`**：页面脚本禁止直接 `fetch` / `XMLHttpRequest`。
- 页面脚本统一 IIFE + `'use strict'`；公共工具（toast、格式化、弹窗）复用，不重复造。
- 重复超过 3 处的 HTML 片段（如 tabbar）抽成 JS 渲染函数或统一片段；当前不引入前端框架。
- 展示约定：金额 `¥` + 两位小数；时间 `YYYY-MM-DD HH:mm`；空态必须有文案和下一步按钮。
- 主 tab 页（home / me / my / order）必须引入 `unread.js`；未登录跳转统一由 `api.js` 处理。
- 新页面完成前必须在浏览器中实际点通主流程，并检查控制台无报错。

---

## 7. 数据库与配置

- 表结构变更：SQL 放 `resources/db/`，统一命名 `upgrade_YYYYMMDD_主题.sql`，并在 `db/README.md` 记录执行顺序（后续可迁 Flyway）。
- `schema.sql` / `data.sql` 保持与最新结构一致。
- `application.yaml` 只放公共配置；环境差异拆 `application-dev.yaml` / `application-prod.yaml`。
- 数据库、Redis 密码走环境变量；**仓库中不提交真实密码**。
- 注释掉的配置、临时调试配置在合并前删除。

---

## 8. Git 与协作

- 分支：`feat/xxx`、`fix/xxx` → PR → `main`；不直接向 `main` 提交功能。
- commit：中文，动词开头，说明"改了什么、为什么"；一次提交只做一件事。
- 接口契约、规范文档与代码在同一个 commit 中更新。
- 禁止提交：`target/`、IDE 本地配置、密钥、本地数据库文件。

---

## 9. 新接口 Definition of Done

- [ ] 契约已写入 `docs/api-contract.md`（四段式）
- [ ] 入参为 Form/DTO，校验注解齐全，Controller 加了 `@Valid`
- [ ] 出参为 VO（敏感/聚合/裁剪场景），无 `passwordHash` 等敏感字段
- [ ] 统一 `Result`，失败文案是人话
- [ ] 关键流转有日志
- [ ] 前端通过 `api.js` 接入并实际点通
- [ ] 回归三条主流程：登录 → 发布商品 → 下单/发货/收货
- [ ] 契约与代码同一个 commit

---

## 10. 渐进改造清单（按优先级）

**P0（安全与地基）**

1. `User.passwordHash` 加 `@JsonIgnore`；`GET /users/{id}` 改用 `UserProfileVO`（管理端用户查询同步处理）。
2. 引入 validation，Form 补注解，`WebExceptionAdvice` 补校验异常处理。
3. 配置拆 profile，密码外置。
4. 契约文档迁入 `docs/api-contract.md`。

**P1（结构收敛）**

5. 订单 `list/detail` 的 Map 换 `OrderListVO` / `OrderDetailVO`，补 `buyerId/sellerId`，顺手修 `orderView` 的 N+1。
6. 商品列表 `card()` Map 视情况换 `ProductCardVO`（可选）。
7. 前端重复 HTML 片段收敛。

**P2（工程化）**

8. 订单状态机 Service 单元测试（支付/发货/收货/退款）。
9. GitHub Actions：`mvn test` + JS 语法检查。
10. 数据库迁移工具（Flyway）与 CI 发布流程。

---

## 附：现有资产（不必重建）

- 统一响应 `Result`、全局异常 `WebExceptionAdvice`（待补校验分支）
- 四段式契约习惯（待迁移入库）
- 分页规范与消息游标方案
- `vo/` 包已就绪（`UserVO` 为空占位）
- 前端统一 `api.js`、登录失效统一跳转
