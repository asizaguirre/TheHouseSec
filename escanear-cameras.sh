#!/usr/bin/env bash
# Varre um range de IPs procurando câmeras (portas 554/5000/80/8080/8554).
# Uso: bash escanear-cameras.sh [192.168.0.1-254]
set -u
RANGE="${1:-192.168.0.1-254}"
BASE="${RANGE%-*}"; BASE="${BASE%.*}"; START="${RANGE##*.}"; START="${START%-*}"; END="${RANGE##*-}"
echo "Varrendo $BASE.$START até $BASE.$END ..."
for i in $(seq "$START" "$END"); do
  ip="$BASE.$i"
  for port in 554 8554 5000 80 8080; do
    if timeout 1 bash -c "echo > /dev/tcp/$ip/$port" 2>/dev/null; then
      echo "$ip porta $port aberta"
    fi
  done &
  [ $((i % 32)) -eq 0 ] && wait
done
wait
echo "Fim. IPs com 554/8554 provavelmente são câmeras/NVR RTSP."
