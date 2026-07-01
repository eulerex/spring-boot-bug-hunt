package com.cue.taskmanager;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// 未修 Bug #2 时，contextLoads 会失败 (bean 缺失)。
// 可以把它当成第一个 "自动化通关标志"。
@SpringBootTest
class TaskManagerApplicationTests {

	@Test
	void contextLoads() {
	}

}
