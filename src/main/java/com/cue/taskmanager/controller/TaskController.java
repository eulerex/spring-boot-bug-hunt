package com.cue.taskmanager.controller;

import com.cue.taskmanager.model.Task;
import com.cue.taskmanager.service.TaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    @Autowired
    private TaskService taskService;

    // Bug #9 [难度: ★★☆☆☆]
    // 现象: /api/tasks 无分页，数据量大时一次拉全表
    // 复现: 想象库里有 100 万条 task，GET /api/tasks 会 OOM 或响应极慢
    // 期望: 支持 ?page=0&size=20，返回 Page<Task> 结构
    @GetMapping
    public List<Task> getAllTasks() {
        return taskService.getAllTasks();
    }

    // Bug #6 [难度: ★★☆☆☆]
    // 现象: POST 一个空 title 甚至完全空的 body {} 都能成功创建 task
    // 复现: curl -i -X POST http://localhost:8080/api/tasks \
    //         -H "Content-Type: application/json" -d '{"title":"","description":""}'
    // 期望: 返回 400 Bad Request，并说明 title 不能为空
    // 提示: 项目已经引入了 spring-boot-starter-validation
    @PostMapping
    public Task createTask(@RequestBody Task task) {
        return taskService.createTask(task);
    }

    // Bug #8 见 TaskService.createTaskAndNotify 上的注释
    @PostMapping("/with-notify")
    public Task createTaskAndNotify(@RequestBody Task task) {
        return taskService.createTaskAndNotify(task);
    }

    // Bug #5 [难度: ★★☆☆☆]
    // 现象: GET 一个不存在的 id 返回 200 + 空 body，而不是 404
    // 复现: curl -i http://localhost:8080/api/tasks/99999
    // 期望: 找不到时返回 404 Not Found，body 里带错误信息
    @GetMapping("/{id}")
    public Task getTaskById(@PathVariable Long id) {
        return taskService.getTaskById(id);
    }

    @PutMapping("/{id}")
    public Task updateTask(@PathVariable Long id, @RequestBody Task task) {
        return taskService.updateTask(id, task);
    }

    // Bug #3 [难度: ★☆☆☆☆]
    // 现象: DELETE /api/tasks/1 返回 405 Method Not Allowed
    // 复现: curl -i -X DELETE http://localhost:8080/api/tasks/1
    @GetMapping("/delete/{id}")
    public void deleteTask(@PathVariable Long id) {
        taskService.deleteTask(id);
    }
}
