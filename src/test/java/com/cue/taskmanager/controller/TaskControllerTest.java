package com.cue.taskmanager.controller;

// 这是一个测试模板，用于验证你修好的 bug。
// 取消注释、按需扩展，用 ./mvnw test 跑。
//
// import com.cue.taskmanager.service.TaskService;
// import com.fasterxml.jackson.databind.ObjectMapper;
// import org.junit.jupiter.api.Test;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
// import org.springframework.boot.test.mock.mockito.MockBean;
// import org.springframework.http.MediaType;
// import org.springframework.test.web.servlet.MockMvc;
//
// import static org.mockito.ArgumentMatchers.any;
// import static org.mockito.Mockito.when;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
//
// @WebMvcTest(TaskController.class)
// class TaskControllerTest {
//
//     @Autowired MockMvc mvc;
//     @Autowired ObjectMapper json;
//     @MockBean TaskService taskService;
//
//     // 验证 Bug #3 已修：DELETE 应返回 2xx
//     @Test
//     void delete_shouldSucceed() throws Exception {
//         mvc.perform(delete("/api/tasks/1"))
//            .andExpect(status().is2xxSuccessful());
//     }
//
//     // 验证 Bug #5 已修：不存在的 id 应返回 404
//     @Test
//     void getById_notFound_shouldReturn404() throws Exception {
//         when(taskService.getTaskById(99999L)).thenReturn(null);
//         mvc.perform(get("/api/tasks/99999"))
//            .andExpect(status().isNotFound());
//     }
//
//     // 验证 Bug #6 已修：空 title 应返回 400
//     @Test
//     void createTask_emptyTitle_shouldReturn400() throws Exception {
//         mvc.perform(post("/api/tasks")
//                 .contentType(MediaType.APPLICATION_JSON)
//                 .content("{\"title\":\"\"}"))
//            .andExpect(status().isBadRequest());
//     }
// }
class TaskControllerTest {
}
