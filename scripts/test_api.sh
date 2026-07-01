#!/usr/bin/env bash
# 用于复现各个 bug 的 API 调用集合。
# 用法: ./scripts/test_api.sh [bug 编号]
# 例如: ./scripts/test_api.sh 3   只跑 Bug #3 的复现
#       ./scripts/test_api.sh     跑全部
#
# 前提: 应用已启动 (./mvnw spring-boot:run)。
# 提示: Bug #2 未修时应用起不来，先修 #2 再跑本脚本。

set -u
BASE="${BASE:-http://localhost:8080}"
BUG="${1:-all}"

hr() { printf '\n\033[1;36m===== %s =====\033[0m\n' "$1"; }
run() { echo "\$ $*"; eval "$@"; echo; }

bug1() {
  hr "Bug #1  POST 空 body id -> 期望 500 (未修) / 期望 201 (已修)"
  run "curl -i -s -X POST $BASE/api/tasks \
    -H 'Content-Type: application/json' \
    -d '{\"title\":\"buy milk\",\"description\":\"2L\"}'"
}

bug3() {
  hr "Bug #3  DELETE 应工作 -> 未修返回 405"
  run "curl -i -s -X DELETE $BASE/api/tasks/1"
}

bug4() {
  hr "Bug #4  CORS 预检 -> 未修响应头无 Access-Control-Allow-Origin"
  run "curl -i -s -H 'Origin: http://localhost:3000' \
    -H 'Access-Control-Request-Method: GET' \
    -X OPTIONS $BASE/api/tasks"
}

bug5() {
  hr "Bug #5  GET 不存在的 id -> 未修返回 200+空 / 期望 404"
  run "curl -i -s $BASE/api/tasks/99999"
}

bug6() {
  hr "Bug #6  POST 空 title -> 未修返回 200 创建成功 / 期望 400"
  run "curl -i -s -X POST $BASE/api/tasks \
    -H 'Content-Type: application/json' \
    -d '{\"title\":\"\",\"description\":\"empty title\"}'"
}

bug7() {
  hr "Bug #7  N+1 查询 -> 观察 mvnw 控制台的 SQL 日志"
  echo "先造几个带 subtask 的 task (需要已修 Bug #1)，再 GET /api/tasks"
  echo "然后到 mvn 控制台数 SubTask 的 SELECT 次数。"
  run "curl -s $BASE/api/tasks"
}

bug8() {
  hr "Bug #8  事务自调用 -> 期望回滚，实际持久化"
  echo "调用 with-notify 触发失败:"
  run "curl -i -s -X POST $BASE/api/tasks/with-notify \
    -H 'Content-Type: application/json' \
    -d '{\"title\":\"buy milk notify-fail\",\"description\":\"\"}'"
  echo "查询是否被持久化 (未修的话能看到):"
  run "curl -s $BASE/api/tasks | grep -o 'notify-fail' || echo '(未找到，事务已回滚)'"
}

bug9() {
  hr "Bug #9  分页缺失 -> 未修忽略 page/size 参数返回全部"
  run "curl -i -s '$BASE/api/tasks?page=0&size=2'"
}

case "$BUG" in
  1) bug1 ;;
  3) bug3 ;;
  4) bug4 ;;
  5) bug5 ;;
  6) bug6 ;;
  7) bug7 ;;
  8) bug8 ;;
  9) bug9 ;;
  all) bug1; bug3; bug4; bug5; bug6; bug7; bug8; bug9 ;;
  *) echo "未知 bug 编号: $BUG  (支持: 1 3 4 5 6 7 8 9 all)"; exit 1 ;;
esac
