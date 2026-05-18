# Java 直播弹幕+房间系统 — 代码生成计划

## 一、整体分析

原始文档是为 C++17 设计的，现需将其转化为 **Java 17+** 实现。保持相同的架构设计、协议格式、数据库设计和模块划分。

### 语言与框架映射

| C++ 原方案           | Java 替代方案                                 |
| ----------------- | ----------------------------------------- |
| C++17 + GCC/MSVC  | Java 17 LTS                               |
| CMake             | Maven (pom.xml)                           |
| epoll + Reactor   | Java NIO (Selector + SocketChannel)       |
| std::thread + 线程池 | ExecutorService / ThreadPoolExecutor      |
| protobuf          | protobuf-java (com.google.protobuf)       |
| spdlog            | SLF4J + Logback                           |
| hiredis (Redis)   | Jedis / Lettuce                           |
| mysqlclient       | JDBC + HikariCP                           |
| yaml-cpp          | SnakeYAML                                 |
| nlohmann/json     | Jackson                                   |
| gtest             | JUnit 5 + Mockito                         |
| 互斥锁 + 条件变量        | ReentrantLock + Condition / BlockingQueue |
| 时间轮               | 自定义 Netty HashedWheelTimer 或自研            |
| Result<T> 模板      | 泛型 Result<T> 类                            |
| Trie / AC 自动机     | Java 原生实现                                 |

### 项目结构

```
chatroom-server/
├── pom.xml
├── config/
│   ├── app.json
│   └── logback.xml
├── proto/
│   ├── common.proto
│   ├── auth.proto
│   ├── room.proto
│   ├── danmaku.proto
│   └── gift.proto
├── src/main/java/com/chatroom/
│   ├── ChatRoomServer.java          (主启动类)
│   ├── common/
│   │   ├── Result.java              (统一返回封装)
│   │   ├── ErrorCode.java           (错误码枚举)
│   │   └── Constants.java           (全局常量)
│   ├── config/
│   │   ├── AppConfig.java           (JSON配置加载)
│   │   └── ConfigLoader.java        (配置加载器)
│   ├── net/
│   │   ├── NioServer.java           (NIO主Reactor)
│   │   ├── Connection.java          (连接对象)
│   │   ├── ConnectionManager.java   (连接管理器)
│   │   └── TimerWheel.java          (时间轮)
│   ├── protocol/
│   │   ├── MessageHeader.java       (消息头)
│   │   ├── MessageType.java         (消息类型枚举)
│   │   ├── MessageCodec.java        (编解码器)
│   │   └── ConnState.java           (连接状态)
│   ├── service/
│   │   ├── DanmakuService.java      (弹幕服务)
│   │   ├── RoomService.java         (房间服务)
│   │   ├── AuthService.java         (鉴权服务)
│   │   ├── FilterService.java       (敏感词过滤服务)
│   │   └── broadcast/
│   │       ├── BroadcastService.java (广播服务)
│   ├── data/
│   │   ├── repository/
│   │   │   ├── UserRepository.java
│   │   │   ├── RoomRepository.java
│   │   │   ├── DanmakuRepository.java
│   │   │   ├── GiftRepository.java
│   │   │   └── SensitiveWordRepository.java
│   │   ├── redis/
│   │   │   └── RedisClient.java     (Redis统一客户端)
│   │   └── mysql/
│   │       └── DataSourceManager.java (HikariCP连接池管理)
│   ├── model/
│   │   ├── User.java
│   │   ├── Room.java
│   │   ├── RoomMember.java
│   │   ├── DanmakuMessage.java
│   │   ├── Gift.java
│   │   └── SensitiveWord.java
│   ├── filter/
│   │   ├── TrieNode.java
│   │   ├── Trie.java
│   │   ├── AcAutomaton.java         (AC自动机)
│   │   └── SensitiveFilter.java     (过滤器门面)
│   ├── thread/
│   │   ├── WorkerPool.java          (工作线程池)
│   │   └── Task.java                (任务对象)
│   └── util/
│       ├── HashUtil.java            (SHA-256等)
│       └── TokenUtil.java           (Token生成)
├── src/main/resources/
│   └── sensitive_words.txt
└── src/test/java/com/chatroom/
    ├── protocol/MessageCodecTest.java
    ├── filter/SensitiveFilterTest.java
    ├── service/RoomServiceTest.java
    ├── service/DanmakuServiceTest.java
    └── service/AuthServiceTest.java
```

***

## 二、分步骤实现计划

### 第 1 步：项目基础搭建

**任务清单：**

* 创建 Maven `pom.xml`，锁定所有依赖版本

  * Java 17

  * protobuf-java 3.25+

  * HikariCP 5.x + MySQL Connector/J 8.x

  * Jedis 5.x / Lettuce 6.x

  * SLF4J 2.x + Logback 1.4+

  * Jackson 2.16+

  * SnakeYAML 2.x

  * JUnit 5 + Mockito

* 创建完整目录结构

* 创建 `config/app.json` 配置文件

* 创建 `config/logback.xml` 日志配置

### 第 2 步：公共模块 (common)

**任务清单：**

* `ErrorCode.java`：枚举类，定义 Success、InvalidArgument、ProtocolError、NetworkError、DatabaseError、NotFound、PermissionDenied、RateLimited、InternalError

* `Result.java`：泛型类 Result<T>，包含 ok()、fail() 静态工厂方法，isOk()、value()、code()、message() 方法

* `Constants.java`：全局常量（魔数、默认值、关键限制）

### 第 3 步：配置模块 (config)

**任务清单：**

* `AppConfig.java`：映射 app.json 的 POJO 类，包含 ServerConfig、ThreadPoolConfig、MysqlConfig、RedisConfig、HeartbeatConfig、RateLimitConfig、RoomConfig、FilterConfig、LogConfig 内部类

* `ConfigLoader.java`：读取并解析 JSON 配置，返回 AppConfig 实例

### 第 4 步：模型层 (model)

**任务清单：**

* `User.java`：用户实体（id, userName, passwordHash, avatarUrl, role, status, createdAt, updatedAt）

* `Room.java`：房间实体（id, roomName, hostUserId, coverUrl, roomState, onlineCount, danmakuCount, createdAt, updatedAt）

* `RoomMember.java`：房间成员实体（id, roomId, userId, memberRole, joinTime, leaveTime）

* `DanmakuMessage.java`：弹幕消息实体（id, roomId, userId, content, contentStatus, sentAt）

* `Gift.java`：礼物实体（id, roomId, userId, giftName, giftCount, giftValue, sentAt）

* `SensitiveWord.java`：敏感词实体（id, word, level, status, createdAt, updatedAt）

### 第 5 步：协议层 (protocol)

**任务清单：**

* **定义** **`.proto`** **文件：**

  * `proto/common.proto`：公共类型（错误结构等）

  * `proto/auth.proto`：LoginBody、LoginRespBody、LogoutBody、KickBody

  * `proto/room.proto`：RoomStateBody、JoinRoomBody、LeaveRoomBody 等

  * `proto/danmaku.proto`：DanmakuBody

  * `proto/gift.proto`：GiftBody、HeartbeatBody

* `MessageHeader.java`：48 字节固定头部（magic, version, headerLen, msgType, flags, seq, roomId, userId, timestamp, bodyLen）。提供 encode/decode 静态方法，网络字节序转换

* `MessageType.java`：enum，包含所有消息类型（MSG\_LOGIN, MSG\_LOGIN\_RESP, MSG\_LOGOUT, MSG\_KICK, MSG\_DANMAKU, MSG\_GIFT, MSG\_JOIN\_ROOM, MSG\_LEAVE\_ROOM, MSG\_HEARTBEAT, MSG\_ROOM\_CREATE, MSG\_ROOM\_CLOSE, MSG\_ROOM\_STATE\_SYNC, MSG\_ERROR, MSG\_ACK）

* `MessageCodec.java`：编解码器

  * 粘包/拆包处理：ByteBuffer 读缓冲区，逐包解析

  * `encode(MessageHeader header, byte[] body)` → ByteBuffer

  * `decode(ByteBuffer buffer)` → 解析 Length → Header → Body

  * 魔术校验、版本校验、长度校验

* `ConnState.java`：枚举（UNAUTHED, AUTHED, KICKED）

### 第 6 步：数据层 (data)

**任务清单：**

* `DataSourceManager.java`：HikariCP 连接池初始化，提供 getConnection()

* `RedisClient.java`：Jedis/Lettuce 封装，提供 SET/GET/SADD/SREM/HINCRBY/ZADD 等常用操作

* **Repository层（JDBC实现）：**

  * `UserRepository.java`：用户 CRUD、登录验证

  * `RoomRepository.java`：房间 CRUD、状态更新、列表分页查询

  * `DanmakuRepository.java`：弹幕批量写入、按房间/用户查询

  * `RoomMemberRepository.java`：成员插入（ON DUPLICATE KEY UPDATE）、离开更新、查询

  * `GiftRepository.java`：礼物记录写入

  * `SensitiveWordRepository.java`：敏感词全量加载、增量更新

### 第 7 步：网络层 (net)

**任务清单：**

* `Connection.java`：连接对象

  * 属性：fd (SocketChannel)、userId、token、state (ConnState)、roomId、lastHeartbeat、readBuffer

  * 方法：getChannel()、getUserId()、setAuth()、isAuthed()、updateHeartbeat()

* `ConnectionManager.java`：连接管理器

  * fd → Connection 映射（ConcurrentHashMap）

  * userId → fd 映射

  * addConnection()、removeConnection()、getByFd()、getByUserId()

  * getOnlineUsers(roomId) → 通过 Redis SET 获取

  * broadcast(roomId, byte\[] message)：遍历在线用户发送

* `TimerWheel.java`：时间轮实现

  * 槽位数组，固定 tick 间隔

  * 用于心跳超时检测、空闲连接清理

  * addTask(connectionId, task)、tick()

* `NioServer.java`：NIO 主 Reactor

  * ServerSocketChannel 监听端口

  * Selector 管理就绪事件

  * accept 事件：注册新连接

  * read 事件：读取数据 → 投递 MessageCodec 解析 → 投递 WorkerPool

  * write 事件：待发送队列消费

  * 未登录连接限流：30秒未登录断开

  * 心跳定时检测：30秒无心跳断开

### 第 8 步：线程模块 (thread)

**任务清单：**

* `Task.java`：任务对象（callback: Runnable, taskId, roomId, userId）

* `WorkerPool.java`：工作线程池

  * 基于 ThreadPoolExecutor，核心线程数 = CPU 核心数 \* 2

  * 无界 LinkedBlockingQueue 或自定义阻塞队列

  * submit(Task)、shutdown()

  * 单独的定时调度线程池 ScheduledExecutorService 用于定时任务

### 第 9 步：过滤器模块 (filter)

**任务清单：**

* `TrieNode.java`：Trie 节点（children: Map\<Character, TrieNode>, isEnd, wordId, level）

* `Trie.java`：Trie 树存储结构（insert(word, level)、search(text)）

* `AcAutomaton.java`：AC 自动机

  * 基于 Trie 构建 fail 指针（BFS）

  * match(text)：一次扫描返回所有命中结果（位置、长度、词等级）

* `SensitiveFilter.java`：过滤器门面

  * loadSensitiveWords(List<SensitiveWord>)：加载词库并构建 AC 自动机

  * filterText(text)：执行过滤，按等级决定替换或拦截

  * reload()：热更新（原子引用替换，不阻塞读）

  * replacePolicy(level)：低级替换为 '\*', 高级返回拦截

  * 通过 AtomicReference 保证无锁读

### 第 10 步：业务服务层 (service)

**任务清单：**

**AuthService.java（鉴权服务）：**

* `handleLogin(int fd, LoginBody body)`：

  1. 校验 userName + SHA-256(passwordHash) 与数据库比对
  2. 生成 token（UUID）
  3. 更新 Connection 状态为 AUTHED
  4. 写入 Redis session
  5. 更新 fd→userId、userId→fd 映射
  6. 返回 LoginRespBody（userId, success, token, message, role）

* `handleLogout(int fd)`：清理连接状态、Redis session、映射

* `handleKick(int fd, uint64_t operatorId, uint64_t targetId, uint64_t roomId, String reason)`：踢人逻辑

**RoomService.java（房间服务）：**

* `createRoom(hostUserId, roomName)`：创建房间（CREATED状态）→ 写MySQL + Redis缓存

* `startLive(roomId, userId)`：校验主播权限 → CREATED/READY → LIVE

* `stopLive(roomId, userId)`：LIVE → OFFLINE

* `closeRoom(roomId, userId)`：OFFLINE → CLOSED → 清理缓存 → 强制同步MySQL

* `joinRoom(fd, roomId, userId)`：校验房间状态 + 权限 → 写入Connection.roomId → SADD Redis在线集合 → 写入room\_members → 广播进入消息

* `leaveRoom(fd, roomId, userId)`：清理Connection.roomId → SREM Redis在线集合 → 更新room\_members.leave\_time → 广播离开消息

* `queryRoomList(state, hostId, keyword, page, pageSize)`：支持条件筛选 + 分页（优先Redis，回退MySQL）

* 房间状态机校验（CREATED→READY→LIVE→OFFLINE→CLOSED）

**DanmakuService.java（弹幕服务）：**

* `processDanmaku(fd, roomId, userId, DanmakuBody body)`：

  1. 校验连接状态（必须AUTHED + 已加入房间）
  2. 校验房间状态（必须LIVE）
  3. 限流检查：用户级（Redis counter）→ 房间级
  4. 敏感词过滤：SensitiveFilter.filterText()
  5. 构造广播消息 Header + Body
  6. ConnectionManager.broadcast(roomId, message)
  7. 异步写 Redis 热缓存（LPUSH + LTRIM 保留最近N条）
  8. 异步写 MySQL（批量写入优先）

* `broadcastDanmaku(roomId, message)`：委托给 ConnectionManager

* `saveDanmaku(roomId, userId, content)`：异步持久化

* `checkDanmakuRateLimit(userId, roomId)`：Redis key TTL计数器

**BroadcastService.java（广播服务）：**

* 统一广播入口，封装 ConnectionManager.broadcast()

* 支持按房间广播、按用户列表广播

* 序列化消息体为字节数组

### 第 11 步：主启动类

**ChatRoomServer.java：**
启动顺序（严格按照文档要求）：

1. 加载配置（AppConfig）
2. 初始化日志（Logback）
3. 初始化数据库连接池（DataSourceManager）
4. 初始化 Redis 连接池（RedisClient）
5. 初始化协议（MessageCodec）
6. 初始化工作线程池（WorkerPool + ScheduledExecutorService）
7. 初始化敏感词过滤器（SensitiveFilter.loadSensitiveWords()）
8. 初始化服务模块（AuthService、RoomService、DanmakuService）
9. 初始化定时器（TimerWheel）
10. 初始化 NIO Server（NioServer）
11. 启动工作线程和定时线程
12. 开始监听客户端连接

### 第 12 步：工具类 (util)

* `HashUtil.java`：SHA-256 哈希（十六进制字符串输出）

* `TokenUtil.java`：UUID 生成（36字符UUID）

### 第 13 步：单元测试

* `MessageCodecTest.java`：协议编解码测试（正常包、粘包、半包、非法magic、长度不匹配）

* `SensitiveFilterTest.java`：敏感词过滤测试（Trie构建、AC自动机匹配、替换策略、热更新）

* `RoomServiceTest.java`：房间状态机测试（合法转移、非法转移拒绝、权限校验）

* `DanmakuServiceTest.java`：弹幕流程测试（发送、限流、过滤、广播）

* `AuthServiceTest.java`：登录/登出/踢人测试（密码校验、token生成、状态切换、未登录拦截）

***

## 三、关键技术决策

1. **NIO 代替 epoll**：Java NIO Selector 是跨平台的 Reactor 实现，功能等价
2. **BlockingQueue 代替互斥锁队列**：Java 的 ArrayBlockingQueue/LinkedBlockingQueue 天然线程安全
3. **AtomicReference 实现无锁热更新**：敏感词过滤器热更新使用原子引用替换
4. **HikariCP 作为数据库连接池**：业界最快 JDBC 连接池
5. **Jedis 作为 Redis 客户端**：轻量、稳定，满足项目需求
6. **ScheduledExecutorService 代替时间轮**：V1 使用 JDK 内置定时任务，后续可替换为 Netty HashedWheelTimer
7. **ConcurrentHashMap 代替 shared\_mutex**：Java 并发容器天然支持高并发读

***

## 四、与原始文档的一致性检查清单

* [x] 命名规范：PascalCase（类）、camelCase（方法/变量）、m\_前缀转为无前缀（Java惯例）

* [x] Result<T> 统一返回封装

* [x] 网络包格式：Length(4B) + Header(48B) + Body(Protobuf)

* [x] 网络字节序（big-endian）：ByteBuffer 默认大端

* [x] 消息类型枚举完全一致

* [x] Protobuf body 设计完全一致

* [x] 数据库表结构完全一致

* [x] Redis key 设计完全一致

* [x] 房间状态机：CREATED→READY→LIVE→OFFLINE→CLOSED

* [x] 分层架构：网络层→协议层→业务层→数据层

* [x] 线程模型：主Reactor + 工作线程池 + 定时线程

* [x] 心跳机制：10秒客户端心跳 / 30秒服务端超时

* [x] 连接状态：UNAUTHED → AUTHED → KICKED

* [x] 登录鉴权流程：TCP连接 → MSG\_LOGIN → 校验 → 生成token → MSG\_LOGIN\_RESP

* [x] 单向依赖：禁止下层依赖上层

* [x] 配置文件外置（app.json）

* [x] 日志统一格式：\[时间]\[级别]\[模块]\[线程ID]\[fd/roomId]\[消息]

