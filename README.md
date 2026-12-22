# KDShop 多商家电商平台

学号：_____202430452045_______　姓名：____张昌业________　班级：_____计算机科学与技术1班_____

- 在线地址：<http://8.134.215.195/>
- 代码仓库：<https://github.com/Serein47/KDShop>

KDShop 是一个可在线访问的多商家电商平台，包含顾客端、商家端和平台端：顾客可以注册登录、浏览和搜索商品、加购、领券下单、模拟支付、确认收货、评价和申请售后；商家可以管理店铺与商品、发货、处理售后和查看结算；平台管理员可以审核商家、治理商品与订单、裁决售后、管理结算、账号权限与审计。

## 界面预览

| 首页 | 商品列表 |
|---|---|
| ![首页](docs/screenshots/home.png) | ![商品列表](docs/screenshots/list.png) |
| **商品详情** | **购物车** |
| ![商品详情](docs/screenshots/detail.png) | ![购物车](docs/screenshots/cart.png) |
| **结算页** | **商家订单管理** |
| ![结算页](docs/screenshots/checkout.png) | ![商家订单管理](docs/screenshots/merchant-orders.png) |
| **平台看板** | **顾客浏览/购买记录** |
| ![平台看板](docs/screenshots/admin-dashboard.png) | ![顾客浏览/购买记录](docs/screenshots/admin-users-activity.png) |

## 技术栈

| 层 | 选型 |
|---|---|
| 后端 | Spring Boot 3.5 · JDK 21 · MyBatis-Plus · Flyway · Spring Security（Session + CSRF）· Maven |
| 前端 | Vue 3 · TypeScript · Vite · Pinia · Vue Router · Element Plus |
| 存储 | MySQL 8.4 · Redis 7（会话、限流、幂等）· MinIO（商品图）· Mailpit（邮件捕获） |
| 部署 | Docker Compose：本地 WSL 环境；线上阿里云 ECS + Nginx（HTTP 演示环境） |

## 目录结构与源代码说明

```
KDShop/
├── backend/                  Spring Boot 后端
│   ├── pom.xml               Maven 依赖与构建配置
│   └── src/
│       ├── main/java/com/kdshop/
│       │   ├── auth/         注册、登录、登出、邮箱验证、密码重置、Session 与权限
│       │   ├── catalog/      类目、商品、SKU、标签、店铺、定制项、浏览日志
│       │   ├── cart/         购物车（服务端/本地合并、库存校验）
│       │   ├── checkout/     结算预览、地址、优惠券分摊、按商家拆单
│       │   ├── order/        下单、订单/子单状态机、取消、确认收货、定时任务
│       │   ├── payment/      模拟支付网关、HMAC-SHA256 验签、回调幂等
│       │   ├── mail/         邮件 outbox、模板渲染、异步投递
│       │   ├── merchant/     商家入驻、店铺、商品/SKU、发货、售后处理
│       │   ├── admin/        平台商家审核、类目与商品治理、订单检索、看板、账号、审计
│       │   ├── aftersales/   售后退款、退货物流、质检、平台裁决
│       │   ├── settlement/   佣金结算单、对账、冻结与赔付抵扣
│       │   ├── coupon/ review/ favorite/ refund/ penalty/ address/  营销与支撑
│       │   └── common/ config/ 统一响应与异常、错误码、安全与业务配置
│       ├── main/resources/
│       │   ├── application*.yml       各环境配置
│       │   ├── db/migration/          Flyway 迁移 V1–V25（表结构与索引）
│       │   ├── db/seed/               种子数据迁移
│       │   └── mail-templates/        邮件 HTML/纯文本模板
│       └── test/java/                 JUnit 5 + Mockito 单元/集成测试（169 个用例）
├── frontend/                 Vue 3 前端
│   ├── src/api/              按域拆分的接口封装
│   ├── src/views/shop/       顾客端页面（首页、列表、详情、购物车、结算、订单、售后等）
│   ├── src/views/merchant/   商家端页面
│   ├── src/views/admin/      平台端页面
│   ├── src/components/ stores/ router/ utils/  通用组件、状态、路由与工具
│   └── e2e/run.mjs           Playwright 端到端测试（6 个主线场景）
├── infra/                    Docker Compose（本地/生产）与 Nginx 配置
├── scripts/                  本地一键启停、检查、部署与冒烟脚本
└── docs/                     接口文档、界面截图、AI 使用说明与实验报告
```

## 快速开始（本地）

前置：WSL2 + Docker（Ubuntu 发行版）、JDK 21、Maven 3.9+、Node 20+。

**一条命令启动**（PowerShell）：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\dev.ps1 start
```

脚本会启动 WSL 内的 MySQL / Redis / MinIO / Mailpit、后端（8080）和前端（5173），并等待可用。打开 <http://localhost:5173>。`stop` 停止，`status` 查看状态。

**手动三步**（与脚本等价）：

```bash
cd infra && cp .env.example .env && docker compose up -d
cd ../backend && mvn -B -DskipTests package
java -jar target/kdshop-backend-0.1.0-SNAPSHOT.jar --spring.profiles.active=local
cd ../frontend && npm ci && npm run dev
```

默认端口：后端 8080、MySQL 3307、Redis 6380、MinIO 9000/9001、Mailpit 8025。

## 演示账号

统一口令：`Demo@123456`

| 账号 | 角色 | 说明 |
|---|---|---|
| customer@kdshop.dev | 顾客 | 浏览、购物车、下单、支付、订单、评价、售后、领券 |
| merchant1@kdshop.dev | 商家 | 山野杂货 |
| merchant2@kdshop.dev | 商家 | 山野茶铺 |
| admin@kdshop.dev | 管理员 | 平台看板、订单、售后裁决、类目、商品、商家审核、结算、账号权限、审计 |
| support@kdshop.dev / operator@kdshop.dev | 客服 / 运营 | 角色账号 |

## 测试

```bash
# 后端测试（169 个用例）
cd backend && mvn -B test

# 前端类型检查 + 构建
cd frontend && npm run build

# 本地一键检查（后端测试 + 前端构建）
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\check.ps1

# 线上冒烟（8 项：首页、类目、CSRF、登录、当前用户、商品列表、优惠券、订单列表）
BASE_URL=http://8.134.215.195 bash scripts/smoke.sh

# 端到端测试（需先起后端 8081、前端 5180 与 Mailpit 8025）
cd frontend && npm run e2e
```

端到端测试默认使用本机 Edge；若 Edge 拦截自动化导航，可设置 `E2E_CHANNEL=none` 改用 Playwright 自带 Chromium（需先 `npx playwright-core install chromium`）。可选环境变量：`E2E_BASE`、`MAILPIT_URL`。

## 线上部署（阿里云 ECS）

线上地址：<http://8.134.215.195/>（HTTP 演示环境，Flyway V25）。

```bash
# 1) 本地构建前端（图片走同域 /media）与后端 jar
cd frontend && VITE_MEDIA_BASE=/media npm run build && cd ..
cd backend && mvn -B -q -DskipTests package && cd ..

# 2) 发布（要求本机 SSH config 有 ecs 别名：g1027@8.134.215.195，密钥登录）
bash scripts/deploy-ecs.sh
```

部署脚本会把前端静态文件、jar、Compose 与 Nginx 配置上传到 ECS 的 `~/kdshop/`，首次生成 `.env` 随机口令，然后重建 backend 并等待健康检查。线上只有 Nginx 的 80 端口对外，MySQL / Redis / MinIO / Mailpit 只在容器网络内。

- 运维：`ssh ecs 'cd ~/kdshop && docker compose ps'`、`docker compose logs -f backend`
- 回滚：ECS `~/backup/` 下有数据库 dump、旧 jar 与前端包；`git revert` 后重新部署
- 已知限制：演示环境无 HTTPS、密码为统一演示口令；邮件不真发，由 Mailpit 捕获（需 SSH 隧道查看）；按演示范围未接入 CI 与自动备份；2 核 1.8G 内存跑 6 个容器，需定期清理日志与镜像

## 文档

- [接口文档](docs/接口文档/README.md)
- [AI 使用情况说明](docs/ai-usage.md)
- [实验报告（Word）](docs/张昌业实验报告.docx)
