# 邮件模板与触发点（G0）

邮件不投递到外部邮箱：本地 profile 通过 SMTP 投到 Mailpit，生产默认只写 `email_outbox`。这一份定义「什么时候发、发给谁、内容长什么样」。

## 通用约定

- 幂等键 = `template + businessKey`，同一业务事件只入队一次（唯一索引兜底）
- 入队失败只记日志，不回滚业务事务；业务接口照常成功
- 模板变量缺字段 → 该封邮件标 `FAILED` 并记录原因，不阻塞队列
- 投递失败最多尝试 3 次（间隔递增），仍失败标 `FAILED`，不影响业务
- 所有邮件带退订说明与「本邮件由系统自动发送」

> 首版实现 5 类模板：`EMAIL_VERIFY`、`PASSWORD_RESET`、`ORDER_CREATED`、`PAYMENT_SUCCESS`、`ORDER_SHIPPED`；其余模板随对应业务 Issue 接入。

## 模板

### 1. `EMAIL_VERIFY` 邮箱验证

| 项 | 内容 |
|---|---|
| 触发 | 注册成功、用户点「重新发送」 |
| 收件人 | 注册邮箱 |
| 业务键 | `verify:{userId}:{tokenId}` |
| 主题 | 请验证你的 KDShop 邮箱 |
| 变量 | `nickname`、`verifyUrl`、`expireMinutes`(30) |
| 正文要点 | 一句说明 + 按钮 + 「链接 30 分钟内有效」+ 「非本人操作请忽略」 |

### 1.1 `PASSWORD_RESET` 重置密码

| 项 | 内容 |
|---|---|
| 触发 | 用户点「忘记密码」 |
| 收件人 | 账号邮箱 |
| 业务键 | `reset:{userId}:{tokenId}` |
| 主题 | 重置你的 KDShop 密码 |
| 变量 | `nickname`、`resetUrl`、`expireMinutes`(30) |
| 正文要点 | 重置入口 + 有效期 + 「非本人操作请忽略」 |

### 2. `ORDER_CREATED` 下单成功

| 项 | 内容 |
|---|---|
| 触发 | 订单创建成功（待付款） |
| 收件人 | 下单账号邮箱 |
| 业务键 | `order_created:{orderNo}` |
| 主题 | 订单 {orderNo} 已创建，请在 {payDeadline} 前完成支付 |
| 变量 | `orderNo`、`items`(名称×数量)、`payAmount`、`payUrl`、`payDeadline` |
| 正文要点 | 商品清单、应付金额、支付入口、超时自动取消提示 |

### 3. `PAYMENT_SUCCESS` 支付成功

| 项 | 内容 |
|---|---|
| 触发 | 支付回调验签通过、订单转「已付款」或「制作中」（定金/尾款） |
| 收件人 | 下单账号邮箱 |
| 业务键 | `payment_success:{paymentNo}` |
| 主题 | 支付成功，订单 {orderNo} 正在备货 |
| 变量 | `orderNo`、`paidAmount`、`paymentLabel`（空 / （定金） / （尾款））、`paidAt`、`orderUrl` |
| 正文要点 | 本次支付金额与性质、支付时间、订单进度说明 |

### 3.1 `ORDER_BALANCE_DUE` 尾款待支付

| 项 | 内容 |
|---|---|
| 触发 | 承诺发货前 3 天（定时任务扫 `PRODUCING` 且未通知过的订单） |
| 收件人 | 下单账号邮箱 |
| 业务键 | `order_balance_due:{orderNo}` |
| 主题 | 订单 {orderNo} 尾款待支付，请在 {dueAt} 前付清 |
| 变量 | `orderNo`、`balance`、`dueAt`、`payUrl` |
| 正文要点 | 尾款金额、截止时间、逾期关闭且定金不退的提示 |

### 4. `ORDER_SHIPPED` 发货通知

| 项 | 内容 |
|---|---|
| 触发 | 后台发货成功、订单转「已发货」 |
| 收件人 | 下单账号邮箱 |
| 业务键 | `order_shipped:{orderNo}` |
| 主题 | 你的订单 {orderNo} 已发货 |
| 变量 | `orderNo`、`carrier`、`trackingNo`、`shippedAt`、`giftNote`（礼物包装/贺卡提示，非礼物为空串）、`orderUrl` |
| 正文要点 | 承运商、单号、礼物提示、查看订单入口 |

### 5. `REFUND_SUCCESS` 退款成功（P1）

| 项 | 内容 |
|---|---|
| 触发 | 退款单转为「已退款」 |
| 业务键 | `refund_success:{refundNo}` |
| 主题 | 订单 {orderNo} 的退款已处理 |
| 变量 | `orderNo`、`refundAmount`、`refundedAt` |

### 6. `MERCHANT_APPROVED` 入驻通过

| 项 | 内容 |
|---|---|
| 触发 | 管理员审核通过 |
| 收件人 | 申请人邮箱 |
| 业务键 | `merchant_approved:{merchantId}` |
| 主题 | 你的店铺「{shopName}」已开通 |
| 变量 | `shopName`、`merchantUrl`、`commissionRate` |
| 正文要点 | 开店成功、佣金比例、进入商家后台的入口 |

### 7. `MERCHANT_REJECTED` 入驻驳回

| 项 | 内容 |
|---|---|
| 触发 | 管理员驳回 |
| 业务键 | `merchant_rejected:{merchantId}:{reviewedAt}` |
| 主题 | 店铺申请未通过，可修改后重新提交 |
| 变量 | `shopName`、`reason`、`reapplyUrl` |
| 正文要点 | 驳回原因（原文）、重提入口 |

### 8. `SETTLEMENT_CREATED` 结算单生成（P1）

| 项 | 内容 |
|---|---|
| 触发 | 定时任务生成结算单 |
| 收件人 | 商家账号邮箱 |
| 业务键 | `settlement_created:{settlementNo}` |
| 主题 | {periodStart} ~ {periodEnd} 结算单已生成，应结 {netAmount} 元 |
| 变量 | `settlementNo`、`periodStart`、`periodEnd`、`grossAmount`、`commission`、`netAmount` |

> 发货邮件按**子单**发，一个订单跨三个商家就发三封，各自带自己的商品与运单号。

### 9. `ORDER_CONFIRMED` 确认收货成功

| 项 | 内容 |
|---|---|
| 触发 | 顾客手动确认收货，或系统自动确认收货（子单 `SHIPPED → COMPLETED`） |
| 收件人 | 订单所属顾客 |
| 业务键 | `order_confirmed:{subOrderNo}` |
| 主题 | 确认收货成功，订单 `{orderNo}` |
| 变量 | `orderNo`、`subOrderNo`、`completedAt`、`orderUrl` |
| 正文要点 | 确认的子单号、确认时间、查看订单入口 |

## 验收线

1. 注册后 Mailpit 收到验证邮件，点链接能完成验证
2. 下单 → 收到下单邮件；支付成功 → 收到支付邮件；后台发货 → 收到发货邮件
3. 同一订单重复触发发货 → 邮件只有一封（幂等键生效）
4. 把 outbox 表设为不可写 → 下单仍成功，日志有错误记录

## 实现提示

- 模板放 `backend/src/main/resources/mail-templates/`，由 `MailTemplateService` 用 `{{key}}` 占位符渲染 HTML + 纯文本；变量缺失直接标 `FAILED`
- 发信抽象成 `MailSender` 接口：`SmtpMailSender`（本地 Mailpit）与 `OutboxOnlySender`（生产演示，只入库）
- 生产环境默认 `OutboxOnlySender`，避免误发真实邮件
- `MailOutboxDispatcher` 定时扫描 `PENDING`，最多尝试 3 次；失败只影响该封邮件
