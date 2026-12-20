#!/usr/bin/env bash
# Diagnóstico RTSP verboso de uma câmera. Uso: bash testar-rtsp.sh 192.168.0.21
set -u
IP="${1:?uso: bash testar-rtsp.sh 192.168.0.21}"
read -rp "Usuário [$IP] (enter=admin): " U; U="${U:-admin}"
read -rsp "Senha de $IP (não aparece): " PASS; echo
PASS_ENC=$(python3 -c "import urllib.parse,sys;print(urllib.parse.quote(sys.argv[1],safe=''))" "$PASS")
for p in /onvif1 /onvif2 /11 /live.sdp /stream1; do
  echo "--- rtsp://$U:***@$IP:554$p"
  timeout 8 ffprobe -v error -rtsp_transport tcp -show_entries stream=codec_name,width,height -of default=nw=1 "rtsp://${U}:${PASS_ENC}@${IP}:554${p}" 2>&1 | head -5
done
