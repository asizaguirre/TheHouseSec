#!/usr/bin/env bash
# Configura as câmeras no TheHouseSec: testa RTSP e cadastra via API local.
# Uso: bash configurar-cameras.sh   (rode DEPOIS que o sistema estiver no ar)
set -u

API="http://localhost:8082/api/cameras"
[ -f .env ] && set -a && . ./.env && set +a
USER_CAM="${CAM_USER:-admin}"

# Câmeras na ordem: nome|ip
CAMS=(
  "Camera 1 NVR|192.168.0.90"
  "Cozinha|192.168.0.21"
  "Cozinha P|192.168.0.22"
)

# --- Pré-requisitos ---------------------------------------------------------
if ! command -v ffprobe >/dev/null 2>&1; then
  echo "ERRO: ffprobe não encontrado. Instale com:"
  echo "  sudo apt-get update && sudo apt-get install -y ffmpeg"
  echo "Depois rode este script de novo."
  exit 1
fi

if ! curl -fsS -o /dev/null --max-time 5 "$API" 2>/dev/null; then
  echo "ERRO: o TheHouseSec não respondeu em $API"
  echo "Suba o sistema primeiro (bash rodar-thehousesec.sh ou bash subir-thehousesec.sh)"
  echo "e só então rode este script."
  exit 1
fi

# IPs já cadastrados (evita duplicar ao rodar de novo)
EXISTENTES="$(curl -fsS --max-time 5 "$API" 2>/dev/null || echo '[]')"


# URL-encode da senha para o trecho de autenticação da URL RTSP
urlenc() {
  if command -v python3 >/dev/null 2>&1; then
    python3 -c 'import sys,urllib.parse; print(urllib.parse.quote(sys.argv[1], safe=""))' "$1"
  else
    printf '%s' "$1"
  fi
}
USER_ENC="$(urlenc "$USER_CAM")"

# Caminhos RTSP comuns (YooSee/XM, ONVIF genérico, Dahua, Hikvision...)
# {U} e {P} são substituídos por usuário/senha (formato XM embute na rota).
PATHS=(
  "/onvif1"
  "/onvif2"
  "/user={U}_password={P}_channel=1_stream=0.sdp"
  "/user={U}_password={P}_channel=1_stream=1.sdp"
  "/11"
  "/live.sdp"
  "/stream1"
  "/h264/ch1/main/av_stream"
  "/cam/realmonitor?channel=1&subtype=0"
  "/ch1/0"
)

ok=0; puladas=0; falhas=0
for entrada in "${CAMS[@]}"; do
  name="${entrada%%|*}"; ip="${entrada##*|}"
  echo "== $name ($ip) =="

  if printf '%s' "$EXISTENTES" | grep -q "\"ip\":\"$ip\""; then
    echo "Já cadastrada (IP $ip já existe) — pulando para não duplicar."
    puladas=$((puladas+1)); continue
  fi

  var="CAMERA_$(echo "$ip" | tr . _)_PASSWORD"; PASS="${!var:-${CAMERA_PASSWORD:-}}"
  [ -z "$PASS" ] && { read -rsp "Senha de $name ($ip) (não aparece): " PASS; echo; }
  PASS_ENC="$(urlenc "$PASS")"
  ping -c1 -W2 "$ip" >/dev/null 2>&1 && echo "ping OK" || echo "sem ping (pode ser firewall)"

  found=""
  for p in "${PATHS[@]}"; do
    rota="${p//\{U\}/$USER_CAM}"; rota="${rota//\{P\}/$PASS}"
    url="rtsp://${USER_ENC}:${PASS_ENC}@${ip}:554${rota}"
    if timeout 8 ffprobe -v error -rtsp_transport tcp \
         -show_entries stream=codec_name -of csv=p=0 "$url" 2>/dev/null | grep -q .; then
      found="$url"
      echo "RTSP OK: rtsp://${USER_CAM}:***@${ip}:554${p}"
      break
    fi
  done

  if [ -z "$found" ]; then
    echo "Nenhum caminho RTSP respondeu em $ip — confira senha/usuário e se RTSP está ativado."
    falhas=$((falhas+1)); continue
  fi

  # Monta o JSON com escape correto (senha pode ter aspas/barras)
  if command -v python3 >/dev/null 2>&1; then
    payload="$(python3 -c '
import json,sys
print(json.dumps({"name":sys.argv[1],"ip":sys.argv[2],"rtspUrl":sys.argv[3],
  "username":sys.argv[4],"password":sys.argv[5],"enabled":True,"sensitivity":0.5}))
' "$name" "$ip" "$found" "$USER_CAM" "$PASS")"
  else
    payload="{\"name\":\"$name\",\"ip\":\"$ip\",\"rtspUrl\":\"$found\",\"username\":\"$USER_CAM\",\"password\":\"$PASS\",\"enabled\":true,\"sensitivity\":0.5}"
  fi

  resp="$(curl -sS -w '\n%{http_code}' -X POST "$API" \
            -H 'Content-Type: application/json' -d "$payload" 2>&1)"
  code="$(printf '%s' "$resp" | tail -n1)"
  if [ "$code" = "201" ] || [ "$code" = "200" ]; then
    echo "$name cadastrada ✅"
    ok=$((ok+1))
  else
    echo "Falha ao cadastrar $name (HTTP $code):"
    printf '%s\n' "$resp" | sed '$d'
    falhas=$((falhas+1))
  fi
done

echo
echo "Resumo: $ok cadastrada(s), $puladas já existia(m), $falhas falha(s)."
echo "Abra http://localhost:3000"
