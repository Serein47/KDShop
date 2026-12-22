# AI 使用情况说明（实验报告用草稿）

> 对应课程要求：实验报告须设「AI 使用情况说明」一节，写明用了什么工具、用在哪些模块、自己改了什么；直接采纳的 AI 生成代码段须在注释中标注；本人须能逐行讲清核心代码。
> 本文件是可直接粘进实验报告的素材。**标「作者补充」的部分必须由本人如实填写，不要照抄**。

## 1. 使用的工具

| 工具 | 用途 |
|---|---|
| DeepSeek Harness（AI 编码代理，模型 DeepSeek） | 需求整理与文档起草、后端/前端代码编写与修改、测试编写、部署脚本与线上排障辅助 |
| （作者补充）其它工具 | 如 ChatGPT / GitHub Copilot 等，用过就写，没用过写「无」 |

## 2. 用在哪些模块

| 模块 | AI 参与了什么 | 关键文件（示例） |
|---|---|---|
| 需求、架构与文档 | 需求验收线、数据模型、ADR、接口文档、测试与部署文档的起草与整理 | `docs/requirements.md`、`docs/architecture.md`、`docs/data-model.md`、`docs/deployment.md` |
| 认证与会话 | 注册/登录/登出、邮箱验证、密码重置、会话与 CSRF、账号禁用踢下线 | `backend/src/main/java/com/kdshop/auth/**`、`config/SecurityConfig.java` |
| 商品与购物车 | 类目/商品/详情、标签筛选、购物车合并与库存校验、浏览日志上报 | `backend/src/main/java/com/kdshop/catalog/**`、`frontend/src/views/shop/ProductDetailView.vue` |
| 结算与订单 | 拆单、优惠券分摊、下单、取消、确认收货、订单状态维护、定时任务 | `backend/src/main/java/com/kdshop/order/**`（含 `OrderMaintenanceService.java`、`OrderActionService.java`） |
| 支付与邮件 | 模拟支付、回调验签幂等、outbox 写库与投递、邮件模板 | `backend/src/main/java/com/kdshop/payment/**`、`mail/**`、`resources/mail-templates/**` |
| 商家端与平台端 | 商品管理、发货、售后、结算、退款、账号权限、审计、顾客浏览/购买记录 | `backend/src/main/java/com/kdshop/merchant/**`、`admin/**`、`aftersales/**`、`settlement/**`；`frontend/src/views/merchant/**`、`admin/**` |
| 测试与脚本 | 单测/集成测试、E2E 脚本、一键检查、部署与冒烟脚本 | `backend/src/test/**`、`frontend/e2e/run.mjs`、`scripts/**` |
| 部署 | ECS Docker Compose 发布脚本、线上验证与排障 | `scripts/deploy-ecs.sh`、`infra/**` |

## 3. 自己改了什么（作者补充）

按课程要求，填写你本人对 AI 产物做过的修改、取舍和验证，例如（都是示例，按实际删改）：

- 数据库表结构与关联：`____`
- 核心业务（下单扣库存、事务边界）：`____`
- 登录认证与 Session 逻辑：`____`
- RESTful 接口设计与权限矩阵：`____`
- 部署配置与测试账户安全：`____`
- 你亲自跑过的验证（命令/结果）：`____`
- 你让 AI 返工或自己重写的部分：`____`

## 4. 代码注释标注约定

- Java / TypeScript / Vue / 脚本源文件头部统一标注 `AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md`；`.vue` 用 HTML 注释，Java/TS 用 `//`，脚本用 `#`。
- SQL 迁移文件不加头部标注：Flyway 按文件内容算 checksum，已应用的迁移一旦改动会导致校验失败、后端起不来。
- 新增 / 修改代码时沿用该约定；若整段重写为本人手写，可去掉标注并在本节说明。

## 5. 自查清单（作者逐项确认）

- [ ] 能逐行讲清核心代码：下单与库存扣减、支付回调幂等、会话与 CSRF、拆单与退款、邮件 outbox
- [ ] 报告「AI 使用情况说明」一节已按本文补好「自己改了什么」
- [ ] 报告已注明网站地址、代码仓库地址、测试账号与口令
- [ ] README 已注明学号与姓名（作者提供）
