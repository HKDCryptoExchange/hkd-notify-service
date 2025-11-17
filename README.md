# HKD Notification Service

HKD加密货币交易所的多渠道通知服务，提供邮件、短信、Push推送、WebSocket实时消息和站内消息功能。

## 功能特性

### 核心功能
- ✅ **多渠道通知** - Email、SMS、Push、WebSocket、In-App
- ✅ **消息模板管理** - 支持多语言模板（zh-CN、en-US等）
- ✅ **消息去重** - 防止重复发送（基于Redis）
- ✅ **智能限流** - 令牌桶算法，防止频繁发送
- ✅ **异步处理** - RocketMQ消息队列
- ✅ **自动重试** - 发送失败自动重试（最多3次）
- ✅ **发送记录** - 完整的审计日志
- ✅ **WebSocket推送** - 实时消息推送
- ✅ **高可用** - 服务故障时优雅降级

### 通知渠道

| 渠道 | 服务提供商 | 用途 | 去重窗口 | 限流（每小时） |
|------|-----------|------|---------|-------------|
| EMAIL | SendGrid / AWS SES | 注册欢迎、提现成功等 | 1小时 | 10封 |
| SMS | Twilio / 阿里云短信 | 登录OTP、安全验证 | 10分钟 | 5条 |
| PUSH | Firebase FCM / APNs | App推送通知 | 5分钟 | 20条 |
| WEBSOCKET | 自建WebSocket Server | 实时消息（交易成功、充值到账） | 1分钟 | 360条 |
| INAPP | 站内消息 | 系统公告、活动通知 | 5分钟 | 50条 |

## 技术栈

- **Java 21** - LTS版本
- **Spring Boot 3.2.0** - 核心框架
- **Spring Cloud Alibaba 2023.0.0** - 微服务治理
- **RocketMQ 2.3.0** - 消息队列
- **PostgreSQL 16** - 数据存储（模板、日志）
- **Redis 7** - 缓存、去重、限流
- **MyBatis Plus 3.5.5** - ORM框架
- **SendGrid 4.10.1** - 邮件服务
- **Twilio 9.14.1** - 短信服务
- **Firebase Admin 9.2.0** - Push推送
- **Caffeine 3.1.8** - 本地缓存

## 项目结构

```
hkd-notify-service/
├── src/main/
│   ├── java/com/hkd/notify/
│   │   ├── NotifyServiceApplication.java        # 启动类
│   │   ├── config/
│   │   │   └── WebSocketConfig.java             # WebSocket配置
│   │   ├── controller/
│   │   │   └── NotificationController.java      # REST API
│   │   ├── entity/
│   │   │   ├── MessageTemplate.java             # 消息模板实体
│   │   │   └── NotificationLog.java             # 通知日志实体
│   │   ├── mapper/
│   │   │   ├── MessageTemplateMapper.java       # MyBatis Mapper
│   │   │   └── NotificationLogMapper.java
│   │   ├── model/
│   │   │   ├── NotificationRequest.java         # 通知请求DTO
│   │   │   ├── NotificationMessage.java         # MQ消息
│   │   │   ├── NotificationChannel.java         # 渠道枚举
│   │   │   ├── NotificationPriority.java        # 优先级枚举
│   │   │   └── MessageContent.java              # 渲染后的内容
│   │   ├── service/
│   │   │   ├── NotificationService.java         # 🔥 核心通知服务
│   │   │   ├── MessageTemplateService.java      # 模板服务（多语言渲染）
│   │   │   ├── NotificationLogService.java      # 日志服务
│   │   │   ├── DuplicateChecker.java            # 去重检查
│   │   │   └── RateLimiterService.java          # 限流服务
│   │   ├── sender/
│   │   │   ├── EmailSender.java                 # 📧 邮件发送器（MQ消费者）
│   │   │   ├── SmsSender.java                   # 📱 短信发送器（MQ消费者）
│   │   │   ├── PushSender.java                  # 🔔 Push发送器（MQ消费者）
│   │   │   └── WebSocketSender.java             # 💬 WebSocket发送器（MQ消费者）
│   │   └── websocket/
│   │       └── NotificationWebSocketHandler.java # WebSocket处理器
│   └── resources/
│       ├── application.yml                      # 主配置文件
│       ├── application-dev.yml                  # 开发环境配置
│       ├── application-prod.yml                 # 生产环境配置
│       └── schema.sql                           # 数据库表结构和初始数据
└── pom.xml                                      # Maven配置
```

## 架构设计

### 通知流程

```
┌──────────────────────────────────────────────────────────────┐
│                      业务服务                                  │
│  (user-service, wallet-service, order-service, etc.)        │
└─────────────────────┬────────────────────────────────────────┘
                      │
                      ↓
┌─────────────────────────────────────────────────────────────┐
│            POST /api/v1/notifications/send                  │
│                  NotificationController                     │
└─────────────────────┬───────────────────────────────────────┘
                      │
                      ↓
┌─────────────────────────────────────────────────────────────┐
│                  NotificationService                        │
│  1. 参数验证                                                 │
│  2. 去重检查（Redis）                                        │
│  3. 限流检查（令牌桶）                                       │
│  4. 渲染模板（多语言）                                       │
│  5. 发送到RocketMQ                                          │
└─────────────────────┬───────────────────────────────────────┘
                      │
                      ↓
┌─────────────────────────────────────────────────────────────┐
│                      RocketMQ                               │
│  Topics:                                                    │
│  - notification.email                                       │
│  - notification.sms                                         │
│  - notification.push                                        │
│  - notification.websocket                                   │
└─────┬───────┬───────┬───────┬────────────────────────────────┘
      │       │       │       │
      ↓       ↓       ↓       ↓
   Email    SMS    Push   WebSocket
  Sender  Sender  Sender   Sender
      │       │       │       │
      ↓       ↓       ↓       ↓
  SendGrid Twilio Firebase  WebSocket
                              Clients
```

### 消息去重机制

```
Key格式: notify:dup:{userId}:{channel}:{contentHash}
去重窗口:
- EMAIL: 1小时
- SMS: 10分钟
- PUSH: 5分钟
- WEBSOCKET: 1分钟
- INAPP: 5分钟

原理: Redis SETNX + 过期时间
```

### 限流机制

```
令牌桶算法（Token Bucket）

Key格式: notify:rate:{userId}:{channel}
存储结构: Hash { tokens: 剩余令牌数, last_time: 上次补充时间 }

容量配置:
- EMAIL: 容量10，速率0.0028/s（约10封/小时）
- SMS: 容量5，速率0.0014/s（约5条/小时）
- PUSH: 容量20，速率0.0056/s（约20条/小时）
- WEBSOCKET: 容量100，速率0.1/s（约360条/小时）
- INAPP: 容量50，速率0.0139/s（约50条/小时）

实现: Redis + Lua脚本（原子操作）
```

### 消息模板系统

支持多语言模板，使用 `${variable}` 占位符进行变量替换。

```sql
-- 示例模板
INSERT INTO message_templates (
    template_id, language, channel,
    subject, content
) VALUES (
    'WELCOME_EMAIL', 'zh-CN', 'EMAIL',
    '欢迎加入HKD交易所',
    '<h1>欢迎，${username}！</h1><p>您的用户ID: ${userId}</p>'
);
```

模板渲染示例:
```json
{
  "templateId": "WELCOME_EMAIL",
  "language": "zh-CN",
  "params": {
    "username": "张三",
    "userId": "123456"
  }
}
```

渲染结果:
```html
<h1>欢迎，张三！</h1><p>您的用户ID: 123456</p>
```

## 配置说明

### 环境变量

| 环境变量 | 说明 | 默认值 |
|---------|------|--------|
| `SERVER_PORT` | 服务端口 | 8009 |
| `NACOS_SERVER` | Nacos服务地址 | localhost:8848 |
| `DB_HOST` | PostgreSQL主机 | localhost |
| `DB_PORT` | PostgreSQL端口 | 5432 |
| `DB_NAME` | 数据库名 | hkd_notify |
| `DB_USERNAME` | 数据库用户名 | hkd_user |
| `DB_PASSWORD` | 数据库密码 | hkd_password |
| `REDIS_HOST` | Redis主机 | localhost |
| `REDIS_PORT` | Redis端口 | 6379 |
| `REDIS_PASSWORD` | Redis密码 | hkd_redis_2024 |
| `ROCKETMQ_NAME_SERVER` | RocketMQ NameServer | localhost:9876 |
| `SENDGRID_API_KEY` | SendGrid API Key | - |
| `TWILIO_ACCOUNT_SID` | Twilio Account SID | - |
| `TWILIO_AUTH_TOKEN` | Twilio Auth Token | - |
| `FIREBASE_CREDENTIALS_PATH` | Firebase凭证文件路径 | - |

## 本地开发

### 前置要求

- JDK 21+
- Maven 3.8+
- Docker (用于Redis、PostgreSQL、RocketMQ)

### 启动依赖服务

```bash
# 启动PostgreSQL
docker run -d --name hkd-postgres \
  -e POSTGRES_DB=hkd_notify \
  -e POSTGRES_USER=hkd_user \
  -e POSTGRES_PASSWORD=hkd_password \
  -p 5432:5432 \
  postgres:16-alpine

# 创建数据库表
psql -h localhost -U hkd_user -d hkd_notify -f src/main/resources/schema.sql

# 启动Redis
docker run -d --name hkd-redis \
  -p 6379:6379 \
  redis:7-alpine \
  redis-server --requirepass hkd_redis_2024

# 启动RocketMQ
docker run -d --name rocketmq-namesrv \
  -p 9876:9876 \
  apache/rocketmq:5.1.0 \
  sh mqnamesrv

docker run -d --name rocketmq-broker \
  -p 10911:10911 -p 10909:10909 \
  -e "NAMESRV_ADDR=host.docker.internal:9876" \
  apache/rocketmq:5.1.0 \
  sh mqbroker

# 启动Nacos (可选)
docker run -d --name hkd-nacos \
  -e MODE=standalone \
  -p 8848:8848 \
  nacos/nacos-server:v2.3.0
```

### 编译运行

```bash
# 编译
mvn clean package

# 运行（开发环境）
java -jar target/hkd-notify-service-1.0.0-SNAPSHOT.jar --spring.profiles.active=dev

# 或使用Maven直接运行
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### 访问端点

- 服务地址: `http://localhost:8009`
- 健康检查: `http://localhost:8009/actuator/health`
- Prometheus指标: `http://localhost:8009/actuator/prometheus`
- WebSocket连接: `ws://localhost:8009/ws/notifications?userId=YOUR_USER_ID`

## API文档

### 发送通知

**请求:**
```http
POST /api/v1/notifications/send
Content-Type: application/json

{
  "userId": "user123",
  "channel": "EMAIL",
  "receiver": "user@example.com",
  "templateId": "WELCOME_EMAIL",
  "language": "zh-CN",
  "params": {
    "username": "张三",
    "userId": "user123"
  },
  "priority": "MEDIUM",
  "immediate": false
}
```

**响应:**
```json
{
  "success": true,
  "message": "通知已提交发送",
  "timestamp": 1700000000000
}
```

### WebSocket连接

```javascript
// 连接WebSocket
const ws = new WebSocket('ws://localhost:8009/ws/notifications?userId=user123');

ws.onopen = () => {
  console.log('WebSocket connected');
};

ws.onmessage = (event) => {
  const notification = JSON.parse(event.data);
  console.log('Received notification:', notification);
  // {
  //   "type": "notification",
  //   "messageId": "abc123",
  //   "subject": "充值成功",
  //   "content": "您的充值已成功到账。金额: 1000 USDT",
  //   "timestamp": 1700000000000
  // }
};

// 心跳
setInterval(() => {
  ws.send(JSON.stringify({ type: 'ping' }));
}, 30000);
```

## 测试

### 单元测试

```bash
mvn test
```

### 集成测试

```bash
# 测试发送邮件通知
curl -X POST http://localhost:8009/api/v1/notifications/send \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user123",
    "channel": "EMAIL",
    "receiver": "test@example.com",
    "templateId": "WELCOME_EMAIL",
    "language": "zh-CN",
    "params": {
      "username": "测试用户",
      "userId": "user123"
    }
  }'

# 测试WebSocket连接
wscat -c "ws://localhost:8009/ws/notifications?userId=user123"
```

## 部署

### Docker部署

```bash
# 构建镜像
docker build -t hkd/notify-service:1.0.0 .

# 运行容器
docker run -d \
  --name hkd-notify \
  -p 8009:8009 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_HOST=postgres \
  -e REDIS_HOST=redis \
  -e ROCKETMQ_NAME_SERVER=rocketmq-namesrv:9876 \
  -e SENDGRID_API_KEY=your_sendgrid_api_key \
  -e TWILIO_ACCOUNT_SID=your_twilio_account_sid \
  -e TWILIO_AUTH_TOKEN=your_twilio_auth_token \
  hkd/notify-service:1.0.0
```

### Kubernetes部署

参考 `k8s/notify-deployment.yaml`

## 监控

### Prometheus指标

```yaml
# prometheus.yml
scrape_configs:
  - job_name: 'hkd-notify'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['localhost:8009']
```

### 关键指标

- `notification_sent_total` - 总发送数（按渠道）
- `notification_failed_total` - 失败数（按渠道）
- `notification_duration_seconds` - 发送耗时
- `notification_rate_limited_total` - 限流次数
- `notification_duplicate_total` - 去重次数
- `websocket_connections_active` - WebSocket活跃连接数

## 性能指标

- **吞吐量**: 1,000+ QPS
- **延迟**: P99 < 100ms（发送到MQ）
- **邮件发送成功率**: 99%+
- **短信发送成功率**: 98%+
- **WebSocket并发连接**: 10万+

## 常见问题

### Q: 如何添加新的消息模板？

A: 直接在数据库中插入模板记录：

```sql
INSERT INTO message_templates (
    template_id, template_name, language, channel,
    subject, content, description, status
) VALUES (
    'NEW_TEMPLATE', '新模板', 'zh-CN', 'EMAIL',
    '邮件主题',
    '邮件内容：${variable1}, ${variable2}',
    '模板描述',
    'ACTIVE'
);
```

### Q: 如何调整限流配置？

A: 修改 `RateLimiterService.java` 中的 `getCapacity()` 和 `getRate()` 方法。

### Q: SendGrid/Twilio未配置会怎样？

A: 服务会进入Mock模式，只记录日志，不实际发送。适合开发测试环境。

### Q: 如何查看发送记录？

A: 查询 `notification_logs` 表：

```sql
SELECT * FROM notification_logs
WHERE user_id = 'user123'
ORDER BY create_time DESC
LIMIT 10;
```

### Q: WebSocket连接频繁断开？

A: 确保客户端定期发送心跳（ping），服务端会回复pong。

## 贡献指南

请参考：[CONTRIBUTING.md](../CONTRIBUTING.md)

## 许可证

[MIT License](LICENSE)

---

**HKD Exchange** - Built with ❤️ by HKD Team
