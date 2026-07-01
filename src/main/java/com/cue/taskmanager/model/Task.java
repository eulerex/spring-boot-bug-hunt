package com.cue.taskmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tasks")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Task {

    // Bug #1 [难度: ★★☆☆☆]
    // 现象: POST /api/tasks 时报 500，日志里能看到 ids for this class must be manually assigned 之类信息
    // 复现: curl -X POST http://localhost:8080/api/tasks \
    //         -H "Content-Type: application/json" \
    //         -d '{"title":"buy milk","description":"2L"}'
    @Id
    private Long id;

    private String title;

    private String description;

    private boolean completed;

    private LocalDate dueDate;

    // Bug #7 [难度: ★★★☆☆]
    // 现象: GET /api/tasks 在有多个 task 时会执行大量 SELECT sub_tasks 查询
    //        (打开 spring.jpa.show-sql=true 可以观察到)
    // 复现: 1) 先修好 Bug #1 和 #2；2) 通过 API 或直接 SQL 插入几个 task + subtask；
    //        3) GET /api/tasks 观察日志里 SubTask 的 SELECT 数 = task 数
    // 期望: 一次 SELECT 拉全部
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "task_id")
    private List<SubTask> subTasks = new ArrayList<>();
}
