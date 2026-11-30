# Qimo 后端工程

模块化单体，Maven 三模块，单进程部署。设计文档见仓库根目录 `项目设计/`。

## 模块

| 模块 | 职责 | 内容 |
|---|---|---|
| `qimo-common` | 通用设施，不含业务概念 | `Result` / `PageResult`、错误码与提示语、`BaseException` / `BusinessException`、`UserContext`、`JwtUtil`、`@AutoFill` |
| `qimo-pojo` | 数据对象与契约 | `entity`（九张表映射）、`dto`（入参）、`vo`（出参）、`enums` |
| `qimo-server` | 启动类 + 六个业务模块 + 基础设施 | `controller` / `service` / `mapper` 三层，另有 `worker` / `infra` / `job` / `config` / `web` / `util` |

## 目录约定（qimo-server）

```
com.qimo
├─ QimoApplication            启动类
├─ controller/{auth,library,upload,quiz,wrong,statistics}
├─ service/{auth,library,upload,quiz,wrong,statistics}  + impl/
├─ service/upload/parser      DocxParser（纯算法，非接口）
├─ mapper/{auth,library,upload,quiz,wrong}   单表 CRUD 用 MP，聚合写 XML
├─ util                       ScoreUtil（判分工具类）
├─ worker                     ImportDispatcher / ImportWorker
├─ infra/{storage,mail}       FileStorage / MailSender 及其实现
├─ config                     WebMvc / MybatisPlus / Redis / Executor / AppProperties / StartupRecovery
├─ web                        TraceIdFilter / AuthInterceptor / GlobalExceptionHandler
└─ job                        DailyReportJob / TaskCleanupJob
```

Service 接口只声明方法，`impl` 目录留空待实现；Controller 已按《04-接口设计》把路由与出入参接好。

> **启动前提**：七个 Service 接口目前都没有实现类，Spring 启动时会因找不到 Bean 而失败，
> 这是空壳工程的预期状态。补上 `service/*/impl/*ServiceImpl` 并加上 `@Service` 后即可启动。

## 分层约定

- controller：接参、`@Validated`、调 service、包 `Result`；不写业务分支、不开事务、不碰 mapper
- service：事务、业务规则、模块间编排；不出现 `HttpServletRequest` 等 Web 对象
- mapper：一条 SQL 一件事
- 事务只加在 `impl` 的 public 方法上；同类自调用会让事务失效

## 配置

- `application.yaml` 主配置，`application-dev.yaml` / `application-prod.yaml` 分环境
- 密钥全部走环境变量（`MYSQL_*`、`REDIS_*`、`JWT_SECRET`、`OSS_*`、`WECHAT_*`），不入库、不进 Git
- 接口前缀由 `server.servlet.context-path=/api` 统一提供，Controller 内不重复写

## 构建

```bash
mvn -DskipTests package        # 产出 qimo-server/target/qimo-server.jar
mvn -pl qimo-server -am spring-boot:run
```

> 版本基线：JDK 17 / Spring Boot 4.0.0 / MyBatis-Plus 3.5.7 / MySQL 8 / Redis 7。
> 风险 R-1（MyBatis-Plus 与 Boot 4 的 starter 兼容性）回退方案写在根 `pom.xml` 注释里：
> 把 parent 版本改为 3.3.0 即可，模块代码无需改动。
