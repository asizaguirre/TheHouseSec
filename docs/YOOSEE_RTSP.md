# Ativando o RTSP nas câmeras YooSee

Guia passo a passo. Os nomes dos menus variam um pouco por modelo/firmware —
se o seu app estiver em inglês, os termos equivalentes estão entre parênteses.

## 1. Deixe a câmera funcionando no app YooSee

Configure a câmera normalmente no aplicativo YooSee (Wi-Fi 2.4 GHz) e confirme
que você vê a imagem ao vivo. Sem isso, o RTSP também não vai funcionar.

## 2. Fixe o IP da câmera

No roteador, crie uma **reserva de DHCP** (DHCP reservation / static lease)
amarrando o MAC da câmera a um IP fixo, ex.: `192.168.1.50`. Sem isso, o IP
muda após uma queda de energia e o The House Sec perde a câmera.
O IP atual aparece no app em **Configurações → Informações do dispositivo**
(Device Info).

## 3. Ative o RTSP / conexão NVR e defina a senha

1. Abra o app **YooSee** e toque na câmera.
2. Toque na **engrenagem** (Configurações / Settings).
3. Procure **RTSP**, **Conexão NVR** (NVR connection) ou, em versões mais
   novas, **Segurança** (Security) → **Senha do dispositivo/visitante**
   (device/visitor password). Em alguns firmwares há um interruptor
   **ONVIF** separado — ligue-o também.
4. **Ative** o RTSP/NVR e defina uma senha só para isso.
   - Use letras e números; evite `@`, `:` e `#`, que quebram URLs RTSP.
   - Essa senha é **da câmera**, não da sua conta YooSee.
5. Salve e, se o app pedir, reinicie a câmera.

> Se não existir nenhuma opção de RTSP/NVR/ONVIF, o firmware do seu modelo
> provavelmente não expõe stream local. Atualize o firmware pelo app e
> procure de novo; se continuar ausente, essa câmera não é compatível.

## 4. Monte a URL RTSP

| Stream | URL |
|---|---|
| Principal (alta resolução) | `rtsp://admin:SUA_SENHA@192.168.1.50:554/onvif1` |
| Secundário (baixa resolução) | `rtsp://admin:SUA_SENHA@192.168.1.50:554/onvif2` |

- Usuário: `admin` · Porta RTSP: `554` · Porta ONVIF: `5000`.
- Outros paths testados automaticamente pelo discovery: `/11`, `/live.sdp`,
  `/stream1`, `/h264`.
- Para detecção de movimento, o stream secundário (`/onvif2`) costuma ser
  mais leve; para gravar com qualidade, prefira o principal (`/onvif1`).

## 5. Teste antes de cadastrar

No VLC: **Mídia → Abrir fluxo de rede** e cole a URL. Ou no terminal:

```bash
ffprobe -rtsp_transport tcp "rtsp://admin:SUA_SENHA@192.168.1.50:554/onvif1"
```

Se abrir no VLC/ffprobe, vai funcionar no The House Sec. Se não abrir,
resolva aqui primeiro: IP errado, senha errada ou RTSP desativado são as
causas em 99% dos casos.

## 6. Cadastre no The House Sec

- **Automático:** aba **Câmeras → Descobrir câmeras na rede**, informe a
  senha RTSP e escaneie. O discovery testa portas e paths, valida o stream
  com ffprobe e salva o achado no banco.
- **Manual:** aba **Câmeras → Adicionar câmera** e cole a URL do passo 4.

## Problemas comuns

| Sintoma | Causa provável |
|---|---|
| Porta 554 fechada | RTSP/NVR desativado no app, ou firmware sem RTSP |
| `401 Unauthorized` | Senha RTSP errada (não é a senha da conta YooSee) |
| Funciona no app, não no VLC | IP mudou (fixe no DHCP) ou você está em outra rede/VLAN |
| Imagem trava | Wi-Fi fraco; use `/onvif2` ou aproxime o roteador |
| Discovery não acha nada | `DISCOVERY_SUBNET` errada ou serviço fora da LAN (ver README) |
