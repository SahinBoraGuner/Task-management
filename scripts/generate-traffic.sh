#!/usr/bin/env sh
# Generates normal traffic and some errors so metrics and logs appear in Grafana.
# Usage: ./scripts/generate-traffic.sh [base_url] [rounds]
BASE_URL="${1:-http://localhost:8080}"
ROUNDS="${2:-30}"

req() {  # req METHOD PATH [JSON_BODY]
  if [ -n "$3" ]; then
    curl -s -o /dev/null -w "$1 $2 -> %{http_code}\n" -X "$1" -H "Content-Type: application/json" -d "$3" "$BASE_URL$2"
  else
    curl -s -o /dev/null -w "$1 $2 -> %{http_code}\n" -X "$1" "$BASE_URL$2"
  fi
}

USER_ID=$(curl -s -X POST -H "Content-Type: application/json" \
  -d '{"name":"Traffic User","email":"traffic@example.com","userType":"USER"}' \
  "$BASE_URL/users/add" | sed -n 's/.*"id":\([0-9]*\).*/\1/p')

i=1
while [ "$i" -le "$ROUNDS" ]; do
  req POST /tasks/add "{\"userId\":$USER_ID,\"title\":\"Task $i\",\"description\":\"demo $i\",\"dueDate\":\"2026-12-31\",\"status\":\"PENDING\"}"
  req GET /tasks/all
  req GET "/tasks/searched?title=Task"
  req GET "/users/search?name=Traffic"
  if [ $((i % 3)) -eq 0 ]; then
    req GET /tasks/999999        # not found      -> 500 (ERROR log)
    req GET /tasks/abc           # invalid id     -> 400 (WARN log)
    req GET /tasks/search        # missing param  -> 400 (WARN log)
    req GET /does-not-exist      # unknown URL    -> 404 (WARN log)
  fi
  sleep 0.3
  i=$((i + 1))
done
echo "Done. Open Grafana at http://localhost:3000"
