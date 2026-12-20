#!/usr/bin/env bash
# The House Sec — sobe a stack buildando UM servico por vez, com retry.
# Motivo: o build paralelo de 7 servicos Java baixa as mesmas dependencias
# do Maven ao mesmo tempo e a rede corta no meio (Premature end of
# Content-Length). Sequencial + cache reaproveitado resolve.
# Uso: bash subir-thehousesec.sh [pasta-do-projeto]
set -uo pipefail

PROJ="${1:-/home/bugs/Downloads/TheHouseSec}"
cd "$PROJ" || { echo "Pasta nao encontrada: $PROJ"; exit 1; }
[ -f docker-compose.yml ] || { echo "docker-compose.yml nao esta em $PROJ"; exit 1; }
[ -f .env ] || { echo "Falta o .env em $PROJ — rode o rodar-thehousesec.sh primeiro."; exit 1; }

export COMPOSE_PARALLEL_LIMIT=1
export DOCKER_BUILDKIT=1

build_com_retry() {
  local svc="$1" tent
  for tent in 1 2 3; do
    echo ">> build $svc (tentativa $tent/3)"
    if docker compose build "$svc"; then return 0; fi
    echo "   falhou, tentando de novo em 10s (cache e reaproveitado)..."
    sleep 10
  done
  echo "ERRO: build de $svc falhou 3 vezes. Cole a saida no chat."
  return 1
}

echo ">> Baixando imagens base (postgres/rabbitmq)..."
docker compose pull postgres rabbitmq || true

for svc in api-gateway auth-service camera-management-service \
           camera-discovery-service motion-detection-service \
           recording-service notification-service; do
  build_com_retry "$svc" || exit 1
done

for svc in shell cameras-mf recordings-mf config-mf; do
  build_com_retry "$svc" || exit 1
done

echo ">> Subindo tudo..."
docker compose up -d || exit 1
docker compose ps

echo ">> Esperando http://localhost:3000 ..."
for i in $(seq 1 36); do
  if curl -fsS -o /dev/null http://localhost:3000 2>/dev/null; then
    echo "No ar: http://localhost:3000"
    echo "Proximo passo: bash configurar-cameras.sh"
    exit 0
  fi
  sleep 5
done
echo "Frontend ainda nao respondeu. Veja: docker compose logs -f --tail=50"
