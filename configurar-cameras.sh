#!/usr/bin/env bash
# Configura as câmeras no TheHouseSec: testa RTSP e cadastra via API local.
set -u
cd /home/bugs/Downloads/TheHouseSec || exit 1
USER_CAM="${CAM_USER:-admin}"
declare -A CAMS=( ["Camera 1 NVR"]="192.168.0.90" ["Cozinha"]="192.168.0.21" ["Cozinha P"]="192.168.0.22" )
PATHS=("/onvif1" "/onvif2" "/11" "/live.sdp" "/stream1" "/h264/ch1/main/av_stream" "/cam/realmonitor?channel=1&subtype=0")
for name in "${!CAMS[@]}"; do
  ip="${CAMS[$name]}"; found=""
  read -rsp "Senha de $name ($ip) (não aparece): " PASS; echo
  echo "== $name ($ip) =="
  ping -c1 -W2 "$ip" >/dev/null && echo "ping OK" || echo "sem ping (pode ser firewall)"
  for p in "${PATHS[@]}"; do
    url="rtsp://${USER_CAM}:${PASS}@${ip}:554${p}"
    if command -v ffprobe >/dev/null && timeout 8 ffprobe -v error -rtsp_transport tcp -show_entries stream=codec_name -of csv=p=0 "$url" 2>/dev/null | grep -q .; then
      found="$url"; echo "RTSP OK: rtsp://${USER_CAM}:***@${ip}:554${p}"; break
    fi
  done
  [ -z "$found" ] && { echo "Nenhum caminho RTSP respondeu em $ip — confira senha/usuário e se RTSP está ativado."; continue; }
  # cadastra direto no serviço local (8082), sem passar pelo gateway
  curl -s -X POST http://localhost:8082/api/cameras -H 'Content-Type: application/json' \
    -d "{\"name\":\"$name\",\"ip\":\"$ip\",\"rtspUrl\":\"$found\",\"username\":\"$USER_CAM\",\"password\":\"$PASS\",\"enabled\":true,\"motionSensitivity\":0.5}" \
    && echo && echo "$name cadastrada."
done
echo "Pronto. Abra http://localhost:3000"
