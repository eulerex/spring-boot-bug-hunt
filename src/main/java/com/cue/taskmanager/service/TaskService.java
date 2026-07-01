package com.cue.taskmanager.service;

import com.cue.taskmanager.model.Task;
import com.cue.taskmanager.repository.TaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Bug #2 [难度: ★☆☆☆☆]
// 现象: 应用启动直接崩溃 —— APPLICATION FAILED TO START
//        Field taskService in ... required a bean of type '...TaskService' that could not be found
// 复现: ./mvnw spring-boot:run
// 备注: 这个 bug 会阻塞所有其它 bug 的复现，必须先修
public class TaskService {

    @Autowired
    private TaskRepository taskRepository;

    public List<Task> getAllTasks() {
        return taskRepository.findAll();
    }

    public Task getTaskById(Long id) {
        return taskRepository.findById(id).orElse(null);
    }

    public Task createTask(Task task) {
        return taskRepository.save(task);
    }

    public Task updateTask(Long id, Task task) {
        task.setId(id);
        return taskRepository.save(task);
    }

    public void deleteTask(Long id) {
        taskRepository.deleteById(id);
    }

    // Bug #8 [难度: ★★★★☆]
    // 场景: 先保存 task，再通知外部系统。任何一步失败应该整体回滚。
    // 现象: POST /api/tasks/with-notify body 里 title 含 "notify-fail" 时：
    //        - 接口返回 500
    //        - 但 GET /api/tasks 能看到这条 task 已被持久化 (没回滚)
    // 复现: curl -X POST http://localhost:8080/api/tasks/with-notify \
    //         -H "Content-Type: application/json" \
    //         -d '{"title":"buy milk notify-fail","description":""}'
    //        curl http://localhost:8080/api/tasks
    // 期望: 抛异常时 task 不应留在库里
    public Task createTaskAndNotify(Task task) {
        Task saved = saveTaskTransactional(task);
        notifyExternalSystem(saved);
        return saved;
    }

    @Transactional
    public Task saveTaskTransactional(Task task) {
        return taskRepository.save(task);
    }

    private void notifyExternalSystem(Task task) {
        if (task.getTitle() != null && task.getTitle().contains("notify-fail")) {
            throw new RuntimeException("notify service down");
        }
    }
}
