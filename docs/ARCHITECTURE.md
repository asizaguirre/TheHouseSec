# Arquitetura — The House Sec

## Princípios

1. **Local-first:** vídeo nunca precisa sair da sua rede; sem nuvem, sem assinatura.
2. **Só grava com movimento:** ring buffer temporário em disco; arquivo
   permanente só nasce de um evento de movimento.
3. **Event-driven:** serviços conversam por eventos RabbitMQ; REST só para
   consulta/comando e para o catálogo de câmeras.
4. **Resiliência:** todo acesso de rede tem timeout; stream que cai reconecta
   com backoff exponencial; um serviço fora do ar não derruba os outros.

## Serviços

| Serviço | Porta | Responsabilidade |
|---|---:|---|
| `api-gateway` | 8080 | Spring Cloud Gateway, valida JWT, ADMIN p/ escrita |
| `auth-service` | 8086 | Google OAuth2 (Spring Security), provisiona usuário, emite JWT |
| `camera-discovery-service` | 8081 | Varre a LAN, testa RTSP YooSee, salva achados no PostgreSQL/Neon |
| `camera-management-service` | 8082 | CRUD de câmeras, senha cifrada (AES-GCM), health check |
| `motion-detection-service` | 8083 | OpenCV/JavaCV, diferença de frames, publica `MotionDetectedEvent` |
| `recording-service` | 8084 | Pré/pós-buffer, MP4 por câmera/data, retenção |
| `notification-service` | 8085 | Telegram/Discord/Email em movimento |
| `common` | — | Eventos, DTOs e utilitários compartilhados |

Frontend micro-frontend (React + Module Federation): `shell` (3000, layout,
login Google, dashboard), `cameras-mf` (3001), `recordings-mf` (3002),
`config-mf` (3003). Tudo fala apenas com o gateway.

## Fluxo de movimento → gravação

```mermaid
sequenceDiagram
    participant Cam as Câmera YooSee
    participant Motion as motion-detection
    participant MQ as RabbitMQ
    participant Rec as recording
    participant Disk as /recordings
    Rec->>Cam: ffmpeg segment ring buffer (2s, sobrescreve)
    Motion->>Cam: RTSP (JavaCV/FFmpeg)
    Motion->>Motion: OpenCV absdiff + threshold + score
    Motion->>MQ: MotionDetectedEvent (cameraId, timestamp, score)
    MQ->>Rec: evento
    Rec->>Rec: sessão [movimento-5s, último movimento+30s]
    Note over Rec: novo movimento estende a sessão
    Rec->>Disk: concat segmentos → {cameraId}/{data}/{hora}.mp4
    Rec->>MQ: RecordingCompletedEvent
```

## Pré-buffer de verdade, com um único pull RTSP

O `recording-service` mantém, por câmera, um processo ffmpeg escrevendo
segmentos MPEG-TS de 2s com `-segment_wrap` (anel que sobrescreve o mais
antigo). Quando o movimento chega, a sessão cobre
`[movimento − pré-buffer, último movimento + pós-buffer]`; ao expirar, os
segmentos da janela são copiados e concatenados em MP4 (stream-copy, com
fallback para re-encode). Sem movimento, nada é retido — o anel é só um
cache temporário local.

## Autenticação

Login **exclusivamente com Google** no `auth-service` (Spring Security
OAuth2/OIDC). No primeiro login o usuário é criado no banco; o e-mail de
`ADMIN_EMAIL` (padrão `arquitetossti@gmail.com`) vira **ADMIN**
automaticamente, os demais **USER**. O serviço emite um JWT HS256 que o
gateway valida em todas as rotas: leitura para qualquer autenticado, escrita
e discovery só para ADMIN. Health e o fluxo OAuth são as únicas rotas públicas.

## Onde cada parte deve rodar

Descoberta, detecção e gravação precisam **enxergar as câmeras na LAN**.
Rodando tudo em casa (Docker), é o desenho ideal. Publicando na nuvem
(Neon + Render + Cloudflare), os serviços de nuvem cuidam de auth, API,
metadados e interface — mas discovery/motion/recording continuam precisando
de um caminho até as câmeras (máquina em casa, VPN ou túnel). Veja a seção
“Como publicar o The House Sec (Contas Novas)” no README.
