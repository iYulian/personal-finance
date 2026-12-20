#!/usr/bin/env bash
set -euo pipefail

image=${1:?Usage: bash scripts/e2e.sh IMAGE}
tmp=$(mktemp -d)
volume=''
container="finance-e2e-${tmp##*/}"
phase='Подготовка'
cleanup() {
  result=$?
  trap - EXIT
  set +e
  if [[ -n "$volume" ]]; then
    docker rm -f "$container" >/dev/null 2>&1
    docker volume rm "$volume" >/dev/null || { echo "Не удалось удалить тестовый том"; result=1; }
  fi
  rm -rf "$tmp"
  if (( result == 0 )); then
    echo "PASS: данные восстановлены после пересоздания контейнера"
  else
    echo "FAIL: $phase"
  fi
  exit "$result"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

# Используем только новый анонимный том и одноразовые данные.
volume=$(docker volume create)
password=$(openssl rand -hex 12)
run_cli() {
  timeout 60s docker run --rm -i --name "$container" \
    --mount "type=volume,source=$volume,target=/app/data" "$image"
}

phase='Регистрация, категории и операции'
# Пустые строки принимают текущую дату для каждой операции.
printf '%s\n' 2 e2euser "$password" 2 1 2 Зарплата 3 Еда 0 \
  2 0 20000 '' 3 0 300 '' 0 0 | run_cli > /dev/null
echo 'Первый контейнер завершился без ошибки'

phase='Вход и формирование отчёта во втором контейнере'
printf '%s\n' 1 e2euser "$password" 2 5 1 1 0 0 0 | run_cli > "$tmp/output"
for expected in \
  'Для пользователя e2euser доступны действия:' \
  'Общий доход: 20000,00 ₽' \
  'Общие расходы: 300,00 ₽' \
  'Баланс за всё время: 19700,00 ₽'
do
  phase="Не найдена строка «$expected»"
  grep -Fxq -- "$expected" "$tmp/output"
  echo "OK: $expected"
done
phase='Удаление тестовых ресурсов'
