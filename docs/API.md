# API — The House Sec

Base: gateway em `http://localhost:8080`. Todas as rotas exigem
`Authorization: Bearer <JWT>` (obtido no login com Google), exceto
`/actuator/health` e o fluxo `/oauth2/**` + `/login/**`.
Escrita (POST/PUT/DELETE) exige role **ADMIN**; leitura aceita **USER**.

## Autenticação

| Método | Rota | Descrição |
|---|---|---|
| GET | `/oauth2/authorization/google` | Inicia o login com Google (redirect) |
| GET | `/login/oauth2/code/google` | Callback do Google (redirect URI cadastrada) |
| GET | `/api/auth/me` | Usuário atual: email, nome, foto, role |

Após o login, o navegador é redirecionado para
`FRONTEND_URL/#token=<JWT>`; o frontend guarda o token e o envia no header.

## Câmeras

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/cameras` | Lista câmeras (URL mascarada, sem senha) |
| POST | `/api/cameras` | Cadastra câmera |
| GET/PUT/DELETE | `/api/cameras/{id}` | Detalhe / atualiza / remove |
| GET | `/api/discovery/discover` | Varre a rede (credenciais configuradas) |
| POST | `/api/discovery/discover` | Varre com `{subnet, username, password}` |
| GET | `/api/discovery/cameras/found` | Câmeras encontradas (banco + última varredura) |

## Movimento e gravações

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/motion/status` | Por câmera: conectado, último movimento, score |
| GET | `/api/motion/config` | Sensibilidade/área/cooldown padrão |
| GET | `/api/recordings?cameraId=` | Lista gravações (timeline) |
| GET | `/api/recordings/{id}/download` | Baixa/assiste o MP4 |
| DELETE | `/api/recordings/{id}` | Apaga a gravação |
| GET | `/api/recordings/status` | Gravando agora, uso de disco, retenção |
| GET | `/api/notifications/status` | Canais de notificação ativos |

## Eventos (RabbitMQ, exchange `thehousesec.events`)

| Routing key | Publicado por | Conteúdo |
|---|---|---|
| `camera.discovered` | discovery | IP, porta, path, URL mascarada, validado |
| `motion.detected` | motion | cameraId, timestamp, score, pixels alterados |
| `recording.completed` | recording | recordingId, arquivo, início/fim, tamanho |
