# SOLUTIONS — 9 个 bug 的详解

这个分支包含所有 bug 的修复。每一节按格式：**根因 → 修复 diff → 讲解 → 常见变种**。

---

## Bug #1 — JPA 主键未生成

**根因**: `Task.id` 只有 `@Id` 没有 `@GeneratedValue`。JPA 默认要求应用手动赋 id，POST 时 id=null 触发保存失败。

**修复** (`Task.java`):
```diff
 @Id
+@GeneratedValue(strategy = GenerationType.IDENTITY)
 private Long id;
```

**讲解**: 三种主键策略常用：
- `IDENTITY` — 数据库自增列（MySQL/H2/PostgreSQL SERIAL）。最常用。
- `SEQUENCE` — 数据库序列（Oracle/PostgreSQL 原生）。需要 `@SequenceGenerator`。
- `AUTO` — 由 provider 决定，不同数据库表现不一致，不推荐。

**变种**: 有些代码会写 `@GeneratedValue` 而没写 strategy —— 默认 AUTO，在 H2 上可能变成 TABLE 策略，性能差。

---

## Bug #2 — Spring Bean 缺失

**根因**: `TaskService` 类上没有 `@Service` 注解，不在 Spring 组件扫描范围内。`TaskController` 的 `@Autowired TaskService` 找不到 bean，应用启动即失败。

**修复** (`TaskService.java`):
```diff
+@Service
 public class TaskService {
```

**讲解**: `@Component` / `@Service` / `@Repository` / `@Controller` 都是 stereotype，作用相同（元数据不同）。语义上 service 层用 `@Service`。启动错信息很清楚 —— 记住看 `APPLICATION FAILED TO START` 下面的 `Description` 和 `Action`。

**变种**: 类被扫描不到还有一个可能：包结构不对。`TaskManagerApplication` 在 `com.cue.taskmanager` 包，`@SpringBootApplication` 默认从这个包递归扫描，`TaskService` 在 `com.cue.taskmanager.service` 是被覆盖的。如果类挪到 `com.cue.other` 就扫不到。

---

## Bug #3 — REST 注解用错

**根因**: 删除操作用了 `@GetMapping("/delete/{id}")`，路径和 HTTP method 都不对。客户端发 `DELETE /api/tasks/1` 找不到匹配，返回 405。

**修复** (`TaskController.java`):
```diff
-@GetMapping("/delete/{id}")
+@DeleteMapping("/{id}")
 public void deleteTask(@PathVariable Long id) { ... }
```

**讲解**: REST 风格约定：动词由 HTTP method 表达，URL 只写资源。`GET /delete/1` 是 RPC 风格。用 GET 做写操作还有安全问题（浏览器预取、代理缓存、CSRF）。

---

## Bug #4 — CORS 未配置

**根因**: 浏览器同源策略要求跨域请求的响应必须带 `Access-Control-Allow-Origin` 头。Spring Boot 默认不加。

**修复** (新增 `config/WebConfig.java`):
```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:3000", "http://localhost:5173")
                .allowedMethods("GET","POST","PUT","DELETE","OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }
}
```

**讲解**: 三种粒度：
1. **全局**（如上）—— `WebMvcConfigurer.addCorsMappings`
2. **单接口** —— `@CrossOrigin(origins = "...")` 加在 controller / 方法上
3. **Security 集成** —— `HttpSecurity.cors()` + `CorsConfigurationSource` bean（用 Spring Security 时必走这条）

**易踩坑**: `allowedOrigins("*")` 和 `allowCredentials(true)` 不能一起用（W3C 规范）。要带 cookie 就用 `allowedOriginPatterns("*")`。

---

## Bug #5 — 找不到不返回 404

**根因**: `service.getTaskById(id)` 用 `orElse(null)`；controller 直接返回 null；Spring MVC 把 null 序列化成空 body + 200。

**修复** (`TaskService.java`):
```diff
-return taskRepository.findById(id).orElse(null);
+return taskRepository.findById(id)
+        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "task " + id + " not found"));
```

**讲解**: 三种常见姿势：
- `ResponseStatusException` —— 最少代码，够用
- 自定义异常 + `@ControllerAdvice` —— 大型项目推荐，可以统一错误 body 结构
- controller 里直接返回 `ResponseEntity<Task>` —— 简单但每个方法都要写 `.ok()`/`.notFound()`

**变种**: 有些代码"看起来"处理了：`if (task == null) throw ...`，问题是 service 已经暴露了 null 的可能性，任何调用方都要防御。让 service 直接抛更干净。

---

## Bug #6 — 参数校验缺失

**根因**: `Task.title` 没标记为必填；controller 的 `@RequestBody` 前没有 `@Valid`。Bean Validation 不会自动跑。

**修复**:
```diff
 // Task.java
+@NotBlank(message = "title 不能为空")
 private String title;
```
```diff
 // TaskController.java
-public Task createTask(@RequestBody Task task) {
+public Task createTask(@Valid @RequestBody Task task) {
```
另外 `pom.xml` 需要 `spring-boot-starter-validation`（本项目已加）。

**讲解**: Spring Boot 3+ 之后，validation starter 从 web starter 里剥离了，必须显式加。触发 `@Valid` 失败时抛 `MethodArgumentNotValidException`，Spring Boot 默认转成 400 + 错误详情 body（4.x 起遵循 RFC 7807 Problem Details）。

**变种**: 用直接注解字段值时可以用 `@Validated`（Spring 提供，支持 group）；嵌套对象（如 List<SubTask>）要级联校验需要在字段上加 `@Valid`。

---

## Bug #7 — N+1 查询

**根因**: `Task.subTasks` 用默认 LAZY fetch。Spring Boot `spring.jpa.open-in-view=true` 默认开启，视图渲染（Jackson 序列化）时仍在事务里，访问每个 `task.getSubTasks()` 触发一次 SELECT。N 个 task = 1 + N 次查询。

**修复** (`TaskRepository.java`):
```diff
+@Override
+@EntityGraph(attributePaths = "subTasks")
+Page<Task> findAll(Pageable pageable);
```

**讲解**: 三种解法，各有场景：
- **`@EntityGraph`** —— 声明式指定要一起 fetch 的关联，最优雅
- **JOIN FETCH** —— `@Query("SELECT DISTINCT t FROM Task t LEFT JOIN FETCH t.subTasks")` ，灵活但 JPQL 写多了容易 bug
- **DTO 投影** —— 只查需要的字段，性能最好，但要写映射

**易踩坑**:
- EAGER 关联更坏 —— 无论要不要都 fetch，且组合多个 EAGER 会 `MultipleBagFetchException`。
- 关掉 open-in-view (`spring.jpa.open-in-view=false`) 后，LAZY 属性在 view 渲染时会 `LazyInitializationException`，这时你被迫在 service 层处理 fetch，反而是好事。

---

## Bug #8 — `@Transactional` 自调用失效

**根因**: `createTaskAndNotify` 自身不是 `@Transactional`。它内部 `this.saveTaskTransactional(task)` 是**直接方法调用**，绕过了 Spring 生成的 AOP 代理 —— 内部方法的 `@Transactional` **不生效**。`taskRepository.save` 有它自己的短事务，save 完就 commit；然后 `notifyExternalSystem` 抛异常时，task 已经在库里。

**修复** (`TaskService.java`):
```diff
-public Task createTaskAndNotify(Task task) {
-    Task saved = saveTaskTransactional(task);
-    notifyExternalSystem(saved);
-    return saved;
-}
-
-@Transactional
-public Task saveTaskTransactional(Task task) {
-    return taskRepository.save(task);
-}
+@Transactional
+public Task createTaskAndNotify(Task task) {
+    Task saved = taskRepository.save(task);
+    notifyExternalSystem(saved);
+    return saved;
+}
```

**讲解**: Spring 事务的 AOP 代理只在**从外部**通过 bean 引用调用时才拦得住。自调用 (`this.method()`) 绕过代理是最经典的 Spring 陷阱。规避思路：
- 事务边界写在**顶层入口**方法（controller 直接调用的那个）
- 需要不同传播的多方法组合时，抽到不同的 bean 里，注入使用
- 或者注入自身 (`@Autowired private TaskService self;`) —— 能用但不优雅，且会在 Spring 6 起产生循环依赖警告

**其它相关坑**:
- `@Transactional` 方法必须是 `public` 才能被代理拦截
- 抛 checked exception 默认**不回滚**，要 `@Transactional(rollbackFor = Exception.class)`
- 类是 final、方法是 final 都会让 CGLIB 代理失败

---

## Bug #9 — 分页缺失

**根因**: `getAllTasks` 直接返回 `findAll()` 全表结果。数据量大时占内存 + 响应慢 + 客户端渲染卡。

**修复**:
```diff
 // TaskController.java
-public List<Task> getAllTasks() {
-    return taskService.getAllTasks();
+public Page<Task> getAllTasks(Pageable pageable) {
+    return taskService.getAllTasks(pageable);
 }
```
```diff
 // TaskService.java
-public List<Task> getAllTasks() {
-    return taskRepository.findAll();
+public Page<Task> getAllTasks(Pageable pageable) {
+    return taskRepository.findAll(pageable);
 }
```

**讲解**: Spring Data 自动把 `Pageable pageable` 从 query string 里绑定：`?page=0&size=20&sort=title,desc`。返回 `Page<T>` 会 JSON 化成含 `content / totalElements / totalPages / number / size` 的对象，前端友好。

**默认页大小**：可以在 properties 里配 `spring.data.web.pageable.default-page-size=20`；单个接口用 `@PageableDefault(size = 20)` 覆盖。

**变种**: 对外 API 不建议直接暴露 `Page` 全部字段 —— 有些字段（如 `pageable.sort.empty`）意义不大。生产项目通常包一层 `PageResponse` DTO。

---

## Bug 依赖关系

修复顺序有隐藏的依赖：

```
#2  必须最先修（否则应用起不来，其它 bug 都没法验证）
#1  修完之后才能通过 API 造数据
#7  依赖 #1 + #2（要先能建 task 才能观察 N+1）
#8  依赖 #1 + #2 + #6（如果 title 校验太严会先 400，测不到事务问题）
#4  与其它无关，可最后修（需要真正的前端才能感知）
```

## 附：跑一遍验证

```bash
./mvnw spring-boot:run &      # 启动
./scripts/test_api.sh         # 所有 bug 逐个复现（本分支应全部符合"期望"行为）
./mvnw test                   # ContextLoads 应通过
```
