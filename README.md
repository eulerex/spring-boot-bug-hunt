# spring-boot-bug-hunt

一个"故意坏掉"的 Spring Boot + JPA 任务管理器。里面埋了 **9 个** 常见 bug，覆盖启动/持久化/REST/校验/事务/性能/CORS 等主题。适合练习：

- 看错误堆栈定位问题
- 熟悉 Spring Boot 常见坑
- 建立"这现象一定是 XX 引起的"的直觉

## 快速开始

```bash
# JDK 17+
./mvnw spring-boot:run          # 你会立刻看到 Bug #2 —— 应用起不来
./scripts/test_api.sh 3          # 修完 #2 后可以按编号复现某个 bug
./mvnw test                      # 跑测试（context 加载失败 = #2 还没修）
```

H2 控制台: <http://localhost:8080/h2-console>  (JDBC URL: `jdbc:h2:mem:taskdb`, user `sa`, 空密码)

## Bug 清单

| #  | 类别            | 难度  | 一句话现象                                            |
| -- | --------------- | ----- | ----------------------------------------------------- |
| 1  | JPA 主键         | ★★    | POST 建 task 时 500                                    |
| 2  | Spring Bean 扫描 | ★     | 应用启动直接崩                                         |
| 3  | REST 注解        | ★     | `DELETE /api/tasks/1` 返回 405                         |
| 4  | CORS            | ★★★   | 浏览器跨域调用被拦                                     |
| 5  | 异常处理         | ★★    | 查不存在的 id 返回 200 + 空 body 而非 404              |
| 6  | 参数校验         | ★★    | 空 title 也能创建 task                                 |
| 7  | JPA N+1          | ★★★   | GET 列表时对每个 task 都发一条 SubTask 查询            |
| 8  | @Transactional  | ★★★★  | 事务自调用导致失败时不回滚                             |
| 9  | 分页             | ★★    | `findAll()` 一次拉全表，无 `Pageable`                  |

每个 bug 的详细现象和复现步骤在对应源文件的 `// Bug #N` 注释里。

## 推荐通关顺序

**Bug #2 是硬阻塞**——不修它其它 bug 全都无法复现。修完 #2 之后按难度顺序即可：

```
#2 → #3 → #1 → #5 → #6 → #9 → #4 → #7 → #8
```

## 玩法建议

1. Fork 本仓库到你自己 GitHub
2. 从 `main` 分支开始，每修好一个 bug 就单独提交（消息里带 `fix: Bug #N`）
3. 修完全部再 `git diff origin/solutions main` 对比参考答案
4. 想加大挑战：先只看 `README.md`，不看代码里的 `// Bug #N` 注释

## 参考答案

**别急着切！** 卡住时再看：

```bash
git checkout solutions   # 修好版 + SOLUTIONS.md 详解
```

`solutions` 分支包含：
- 所有 bug 的最小修复 diff
- 每个 bug 的原理讲解（为什么会出现、根因、常见变种）
- `./mvnw verify` 通过

## 前置知识

假设你会：Spring Boot 基础、`@RestController`/`@Service`/`@Repository`、JPA 常见注解、Maven。不假设你会：Spring 事务传播、JPA fetch 策略、CORS 细节——这些正是要通过练习掌握的。

## 项目结构

代码里业务实体叫 `Task`，所以 Java 包保留 `com.cue.taskmanager`——仓库名和业务实体是两回事。

```
src/main/java/com/cue/taskmanager/
├── TaskManagerApplication.java
├── controller/TaskController.java
├── model/Task.java, SubTask.java
├── repository/TaskRepository.java
└── service/TaskService.java
src/main/resources/application.properties
src/test/java/...              # 测试模板
scripts/test_api.sh            # 复现 bug 的 curl 集合
```

## 贡献

欢迎提 issue / PR 加 bug。加 bug 时请：
1. main 分支加 `// Bug #N` 注释（只写现象+复现，不写答案）
2. solutions 分支加最小修复 + SOLUTIONS.md 章节

## License

MIT
