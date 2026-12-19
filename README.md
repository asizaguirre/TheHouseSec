<div align="center">

# 🏠 The House Sec

### Segurança residencial **100% local** — grava **somente quando há movimento**

Descubra suas câmeras YooSee na rede, detecte movimento com OpenCV e grave
apenas os trechos que importam, com pré e pós-buffer. Sem nuvem, sem
assinatura, sem enviar o vídeo da sua casa para ninguém.

[![CI](https://github.com/asizaguirre/TheHouseSec/actions/workflows/ci.yml/badge.svg)](https://github.com/asizaguirre/TheHouseSec/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-teal.svg)](LICENSE)
[![Java 21](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot 3.3](https://img.shields.io/badge/Spring%20Boot-3.3-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![React + Module Federation](https://img.shields.io/badge/React-Module%20Federation-61dafb.svg)](https://module-federation.io/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ed.svg)](docker-compose.yml)
[![Local-first](https://img.shields.io/badge/local--first-100%25-success.svg)](#-privacidade-e-segurança)

**Criado por [Alam Izaguirre (A.I.)](https://github.com/asizaguirre)**

</div>

---

## ✨ Por que o The House Sec?

| | |
|---|---|
| 🎯 **Só grava com movimento** | Nada de horas de vídeo vazio enchendo o disco. Um ring buffer local guarda os últimos segundos; arquivo permanente só nasce quando algo se move — já incluindo **5s antes** e **30s depois** do movimento. |
| 🔒 **Controle 100% local** | Vídeo, banco e interface rodam na sua rede. Nenhuma conta em nuvem é necessária para o uso em casa. |
| 📷 **Feito para YooSee** | Discovery que varre a LAN, testa as portas `554/5000/80/8080/8554` e os paths `/onvif1 /onvif2 /11 /live.sdp /stream1 /h264`, validando o stream de verdade com ffprobe. |
| 🧠 **Detecção com OpenCV** | Diferença de frames via JavaCV (FFmpeg + OpenCV), com sensibilidade, área mínima e cooldown por câmera. |
| 🔐 **Login só com Google** | Spring Security OAuth2. O e-mail administrador vira **ADMIN** automaticamente; demais usuários entram como **USER** (leitura). JWT protege toda a API. |
| 🧩 **Microservices + micro-frontend** | Java 21 / Spring Boot 3.3, RabbitMQ, PostgreSQL, React + Module Federation, dark theme responsivo. |
| 🔔 **Alertas** | Telegram, Discord ou e-mail quando houver movimento (opcional). |

## 🏗️ Arquitetura

```mermaid
flowchart LR
    subgraph LAN["🏠 Sua rede local"]
        CAM["📷 Câmeras YooSee<br/>RTSP :554"]
    end
    subgraph FE["Micro-frontend · React + Module Federation"]
        SHELL["Shell :3000<br/>login Google · dashboard"]
        CAMMF["Câmeras :3001"]
        RECMF["Gravações :3002"]
        CFGMF["Config :3003"]
        SHELL --- CAMMF & RECMF & CFGMF
    end
    GW["🚪 api-gateway :8080<br/>Spring Cloud Gateway · JWT"]
    AUTH["🔐 auth-service :8086<br/>Google OAuth2 · ADMIN/USER"]
    DISC["🔍 camera-discovery :8081<br/>scan LAN · ffprobe"]
    MGMT["🗂️ camera-management :8082<br/>CRUD · health check"]
    MOTION["🎯 motion-detection :8083<br/>OpenCV / JavaCV"]
    REC["🎬 recording :8084<br/>pré/pós-buffer · retenção"]
    NOTIF["🔔 notification :8085<br/>Telegram · Discord · Email"]
    MQ[("🐇 RabbitMQ<br/>eventos")]
    DB[("🐘 PostgreSQL / Neon<br/>metadados")]
    DISK[("💾 /recordings<br/>MP4 só com movimento")]

    SHELL --> GW
    GW --> AUTH & DISC & MGMT & MOTION & REC & NOTIF
    DISC -. "testa RTSP" .-> CAM
    MOTION -. "consome RTSP" .-> CAM
    REC -. "ring buffer ffmpeg" .-> CAM
    DISC -->|CameraDiscoveredEvent| MQ
    MOTION -->|MotionDetectedEvent| MQ
    MQ --> REC & NOTIF
    REC -->|RecordingCompletedEvent| MQ
    AUTH & DISC & MGMT & REC --> DB
    REC --> DISK
```

Detalhes em [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) ·
API em [docs/API.md](docs/API.md) ·
YooSee em [docs/YOOSEE_RTSP.md](docs/YOOSEE_RTSP.md).

### Serviços

| Serviço | Porta | O que faz |
|---|---:|---|
| `api-gateway` | 8080 | Roteamento, validação JWT, ADMIN para escrita |
| `auth-service` | 8086 | Login Google, provisiona usuário, emite JWT |
| `camera-discovery-service` | 8081 | Varre a rede, valida RTSP, **salva achados no banco** |
| `camera-management-service` | 8082 | CRUD de câmeras (senha cifrada AES-GCM), health check |
| `motion-detection-service` | 8083 | OpenCV: diferença de frames → evento de movimento |
| `recording-service` | 8084 | Grava só com movimento, retenção por dias/GB |
| `notification-service` | 8085 | Alertas Telegram/Discord/Email |
| Shell + 3 micro-frontends | 3000–3003 | Dashboard em tempo real, câmeras, gravações, config |

## 🚀 Começando (Docker, recomendado)

Pré-requisitos: Docker + Docker Compose e uma conta Google para o login
(credenciais OAuth — passo a passo na seção de publicação, serve igual para
uso local com `localhost`).

```bash
git clone https://github.com/asizaguirre/TheHouseSec.git
cd TheHouseSec
cp .env.example .env
# Edite o .env: GOOGLE_CLIENT_ID/SECRET, JWT_SECRET, CAMERA_SECRET_KEY,
# DISCOVERY_SUBNET (ex.: 192.168.1.0/24) e CAMERA_PASSWORD (senha RTSP YooSee)
docker compose up --build
```

Abra **http://localhost:3000**, entre com Google e pronto:

1. Aba **Câmeras → Descobrir câmeras na rede** para achar suas YooSee.
2. Clique em **Usar esta câmera**, ajuste nome/sensibilidade e salve.
3. Passe na frente da câmera. 🎬 A gravação aparece na aba **Gravações**,
   já com os segundos anteriores ao movimento.

> **Linux, descoberta automática de subnet:** por padrão o discovery roda na
> rede bridge do Docker e usa `DISCOVERY_SUBNET`. Para ele enxergar a LAN
> como um processo nativo (auto-detectar a subnet), use o override:
> `docker compose -f docker-compose.yml -f docker-compose.host.yml up --build`

### Rodando sem Docker (desenvolvimento)

Requer Java 21, Maven 3.9+, Node 20+, PostgreSQL, RabbitMQ e ffmpeg/ffprobe.

```bash
cd backend && mvn test                      # build + testes de todos os serviços
mvn -pl auth-service -am spring-boot:run    # um serviço por vez (idem os demais)
cd ../frontend/shell && npm install && npm run dev   # idem cameras-mf etc.
```

## 📷 Ativando o RTSP nas câmeras YooSee (resumo)

1. Câmera funcionando no app YooSee; fixe o IP dela no roteador (reserva DHCP).
2. No app: câmera → **engrenagem** → **RTSP / Conexão NVR** (ou
   **Segurança → senha do dispositivo**) → **ative** e defina uma senha
   (letras e números; evite `@` e `:`). Se houver interruptor **ONVIF**, ligue.
3. URL principal: `rtsp://admin:SUA_SENHA@IP_DA_CAMERA:554/onvif1`
   (secundária, mais leve: `/onvif2`).
4. Teste no VLC (**Mídia → Abrir fluxo de rede**) antes de cadastrar.

Guia completo, com troubleshooting: [docs/YOOSEE_RTSP.md](docs/YOOSEE_RTSP.md).

## 🔐 Autenticação (Google OAuth2 + JWT)

- **Login exclusivamente com conta Google** — não existe usuário/senha local.
- No primeiro login o usuário é criado no banco automaticamente.
- **`arquitetossti@gmail.com`** (configurável em `ADMIN_EMAIL`) é promovido a
  **ADMIN** automaticamente; qualquer outro e-mail entra como **USER**.
- Após o Google, o `auth-service` emite um **JWT**; o gateway valida em
  **todas** as rotas (exceto health e o próprio fluxo OAuth).
  USER lê; ADMIN também escreve, descobre câmeras e apaga gravações.
- Sem login, o frontend mostra apenas o botão **Entrar com Google**.

Fluxo completo:

```mermaid
sequenceDiagram
    participant U as Usuário
    participant FE as Shell (React)
    participant GW as Gateway :8080
    participant Auth as auth-service
    participant G as Google
    participant DB as PostgreSQL/Neon
    U->>FE: abre o app sem token
    FE->>GW: redirect /oauth2/authorization/google
    GW->>Auth: proxy
    Auth->>G: consentimento OAuth2/OIDC
    G-->>Auth: code → tokens + perfil (email verificado)
    Auth->>DB: cria/atualiza usuário (admin email → ADMIN, senão USER)
    Auth-->>FE: redirect FRONTEND_URL/#token=<JWT>
    FE->>GW: chamadas com Authorization: Bearer <JWT>
    GW->>GW: valida assinatura, expiração e role
```

`application.yml` do auth-service (variáveis de ambiente):

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          google:
            client-id: ${GOOGLE_CLIENT_ID}
            client-secret: ${GOOGLE_CLIENT_SECRET}
            scope: [openid, profile, email]
            redirect-uri: ${GOOGLE_REDIRECT_URI:http://localhost:8080/login/oauth2/code/google}
thehousesec:
  admin-email: ${ADMIN_EMAIL:arquitetossti@gmail.com}
  frontend-url: ${FRONTEND_URL:http://localhost:3000}
  jwt: { secret: ${JWT_SECRET}, ttl-seconds: 43200 }
```

## ⚙️ Configuração principal (.env)

| Variável | Para quê |
|---|---|
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | Credenciais OAuth do Google |
| `GOOGLE_REDIRECT_URI` | Deve ser idêntica à cadastrada no Google |
| `ADMIN_EMAIL` | E-mail promovido a ADMIN (padrão `arquitetossti@gmail.com`) |
| `JWT_SECRET` | Assinatura do JWT (mesmo valor em auth e gateway) |
| `CAMERA_SECRET_KEY` | Cifra as senhas das câmeras no banco |
| `DISCOVERY_SUBNET` | Ex.: `192.168.1.0/24` (vazio = auto-detectar) |
| `CAMERA_USERNAME` / `CAMERA_PASSWORD` | Credencial RTSP padrão (`admin` + senha YooSee) |
| `MOTION_SENSITIVITY` / `MOTION_MIN_AREA` / `MOTION_COOLDOWN` | Detecção de movimento |
| `RECORDING_PRE_BUFFER` / `RECORDING_POST_BUFFER` | Segundos antes/depois (5 / 30) |
| `RECORDING_RETENTION_DAYS` / `RECORDING_MAX_GB` | Retenção automática |
| `SPRING_DATASOURCE_URL` etc. | Banco externo (Neon) — ver publicação |
| `TELEGRAM_*` / `DISCORD_WEBHOOK_URL` / `SMTP_*` | Notificações (opcional) |

Gravações ficam em `./recordings/{cameraId}/{yyyy-MM-dd}/{HH-mm-ss}.mp4`.

## 🌐 Como publicar o The House Sec (Contas Novas)

Este guia cria tudo **do zero**, em contas novas e separadas de outros
projetos: **Neon** (banco), **Render** (serviços), **Cloudflare** (domínio) e
**Google Cloud** (login). Leia primeiro o aviso abaixo — ele evita a
frustração mais comum.

> ⚠️ **A verdade sobre nuvem × câmera em casa:** discovery, detecção de
> movimento e gravação precisam **alcançar as câmeras na sua rede local**.
> Um serviço no Render **não enxerga** `192.168.1.50` da sua casa. Os
> desenhos que funcionam são:
>
> 1. **Tudo em casa (recomendado):** Docker num mini-PC/Raspberry/NAS.
>    Neon/Render/Cloudflare nem são necessários; use o Cloudflare Tunnel
>    apenas se quiser acessar de fora com segurança.
> 2. **Híbrido:** auth, gateway, management, frontend e banco (Neon) na
>    nuvem; discovery/motion/recording rodando **em casa**, apontando para
>    o management/RabbitMQ públicos (ou via VPN WireGuard/Tailscale entre
>    casa e nuvem).
> 3. **Tudo no Render:** só funciona se as câmeras forem alcançáveis pela
>    internet (IP público/VPN) — **não exponha RTSP direto na internet**,
>    é um convite para invasão.
>
> O `render.yaml` da raiz já traz o Blueprint completo; ajuste ao desenho
> que você escolher. RabbitMQ na nuvem: crie uma instância gratuita no
> [CloudAMQP](https://www.cloudamqp.com/) (conta nova também) e use
> host/usuário/senha dela nas variáveis `RABBITMQ_*`.

### 1) Neon.tech — projeto + banco PostgreSQL

1. Crie a conta em [neon.tech](https://neon.tech) (pode ser com o Google
   `arquitetossti@gmail.com`, assim fica tudo sob a mesma identidade).
2. **New Project** → nome `the-house-sec`, região mais perto de você
   (ex.: AWS `sa-east-1` São Paulo), PostgreSQL 16.
3. No dashboard, copie a **connection string**. Ela vem assim:
   `postgresql://usuario:senha@ep-xxxx.sa-east-1.aws.neon.tech/neondb?sslmode=require`
4. Converta para JDBC (é só trocar o prefixo e o nome do banco, se quiser):

   ```
   SPRING_DATASOURCE_URL=jdbc:postgresql://ep-xxxx.sa-east-1.aws.neon.tech/thehousesec?sslmode=require
   SPRING_DATASOURCE_USERNAME=usuario
   SPRING_DATASOURCE_PASSWORD=senha
   ```

   > Se o banco `thehousesec` não existir, crie em **Databases → New
   > database**, ou use o banco padrão do projeto no lugar do nome.
   > O Spring Boot cria as tabelas sozinho (`ddl-auto: update`):
   > `app_users`, `cameras`, `discovered_cameras`, `recordings`.
5. Guarde essas três variáveis — elas vão em **auth, discovery, management
   e recording** no Render. **Nunca** commite a connection string.

### 2) Render.com — Web Services dos microservices

1. Crie a conta em [render.com](https://render.com) e conecte o GitHub
   (autorize só o repositório do The House Sec, se preferir).
2. **New → Blueprint**, selecione o repositório: o Render lê o
   `render.yaml` e cria os serviços `thehousesec-*` já com Docker,
   health check e as variáveis pedidas (`sync: false` = você digita o valor
   na criação, ele não fica no Git).
3. Preencha os segredos quando pedido. Resumo por serviço:

   | Serviço | Variáveis essenciais |
   |---|---|
   | `thehousesec-auth` | `SPRING_DATASOURCE_*` (Neon), `GOOGLE_CLIENT_ID/SECRET`, `GOOGLE_REDIRECT_URI=https://SEU-DOMINIO/login/oauth2/code/google`, `ADMIN_EMAIL=arquitetossti@gmail.com`, `FRONTEND_URL=https://SEU-DOMINIO`, `JWT_SECRET` (gerado) |
   | `thehousesec-gateway` | `JWT_SECRET` (**mesmo valor** do auth), `AUTH_URI`, `DISCOVERY_URI`, `MANAGEMENT_URI`, `MOTION_URI`, `RECORDING_URI`, `NOTIFICATION_URI` (URLs públicas `https://thehousesec-*.onrender.com` de cada serviço) |
   | `thehousesec-management` | `SPRING_DATASOURCE_*`, `CAMERA_SECRET_KEY` (gerado), `RABBITMQ_*` |
   | `thehousesec-discovery` | `SPRING_DATASOURCE_*`, `DISCOVERY_SUBNET`, `CAMERA_USERNAME=admin`, `CAMERA_PASSWORD`, `RABBITMQ_*` |
   | `thehousesec-motion` | `MANAGEMENT_URL=https://thehousesec-management.onrender.com`, `MOTION_*`, `RABBITMQ_*` |
   | `thehousesec-recording` | `SPRING_DATASOURCE_*`, `MANAGEMENT_URL`, `RECORDINGS_PATH=/recordings` (+ disco persistente já no Blueprint), `RABBITMQ_*` |
   | `thehousesec-notification` | `RABBITMQ_*`, `TELEGRAM_*` / `DISCORD_WEBHOOK_URL` (opcional) |

4. Frontend: crie 4 Web Services Docker (ou Static Sites a partir do build)
   para `frontend/shell`, `cameras-mf`, `recordings-mf`, `config-mf`, com
   build args apontando para os endereços públicos:
   `VITE_API_URL=https://SEU-DOMINIO` (gateway) e
   `VITE_CAMERAS_REMOTE=https://cameras.SEU-DOMINIO/assets/remoteEntry.js` etc.
5. Plano gratuito do Render **dorme** sem uso e o primeiro acesso demora —
   para câmera de segurança, prefira instância paga pequena ou o desenho
   “tudo em casa”.

### 3) Cloudflare — domínio e proteção

1. Crie a conta em [cloudflare.com](https://cloudflare.com), **Add a site**
   com o seu domínio e troque os nameservers no registrador pelos que o
   Cloudflare indicar.
2. Em **DNS**, crie os registros apontando para o Render (o Render mostra o
   alvo exato em **Settings → Custom Domains** de cada serviço):
   - `app` (ou a raiz) → shell/frontend
   - `api` → gateway — ou sirva tudo num domínio só com rotas, se preferir
   - `cameras`, `recordings`, `config` → micro-frontends
   Deixe o **proxy (nuvem laranja) ligado** para ter HTTPS e proteção.
3. **SSL/TLS → Overview:** modo **Full (Strict)**.
4. **Security → WAF / Rate limiting:** crie uma regra limitando
   `/oauth2/*` e `/api/*` por IP (ex.: 100 req/min) contra abuso.
5. Opcional e recomendado para acesso de fora sem abrir portas em casa:
   **Cloudflare Tunnel** (`cloudflared`) na máquina que roda o The House Sec
   em casa, publicando `app.seudominio.com` → `localhost:3000` e
   `api.seudominio.com` → `localhost:8080`. Nesse desenho, dispense o Render.

### 4) Google Cloud Console — credenciais OAuth 2.0

1. Acesse [console.cloud.google.com](https://console.cloud.google.com) com
   `arquitetossti@gmail.com` e crie um projeto novo: **The House Sec**.
2. **APIs & Services → OAuth consent screen:** tipo **External**, nome do app
   `The House Sec`, e-mail de suporte o seu; escopos `openid`, `profile`,
   `email`. Enquanto estiver em *Testing*, adicione seu e-mail em
   **Test users**; para liberar geral, **Publish app**.
3. **APIs & Services → Credentials → Create credentials → OAuth client ID:**
   - Tipo: **Web application**, nome `the-house-sec-web`.
   - **Authorized JavaScript origins:**
     `http://localhost:3000` e `https://SEU-DOMINIO`
   - **Authorized redirect URIs** (precisam ser **idênticas** ao
     `GOOGLE_REDIRECT_URI` de cada ambiente):
     - `http://localhost:8080/login/oauth2/code/google` (local)
     - `https://SEU-DOMINIO/login/oauth2/code/google` (produção, via gateway)
4. Copie **Client ID** e **Client secret** para `GOOGLE_CLIENT_ID` /
   `GOOGLE_CLIENT_SECRET` (`.env` local e/ou variáveis do Render).
5. **Administrador:** garanta `ADMIN_EMAIL=arquitetossti@gmail.com` no
   auth-service. No primeiro login com esse e-mail, a conta é criada já como
   **ADMIN**; qualquer outro e-mail Google entra como **USER**.

### 🔒 Dicas de segurança (não pule)

- **Nunca commite secrets:** `.env` já está no `.gitignore`; no Render use
  variáveis `sync: false`/geradas; no GitHub, confira com
  `git log -p | grep -i secret` antes do primeiro push público.
- Troque **todos** os padrões: `JWT_SECRET`, `CAMERA_SECRET_KEY`, senhas do
  banco/RabbitMQ e a senha RTSP das câmeras.
- **Não exponha RTSP (554) nem os serviços internos na internet.** Público,
  só o gateway/frontend atrás do Cloudflare — ou nem isso, com Tunnel/VPN.
- Mantenha o repositório sem gravações: `recordings/` está no `.gitignore`.
- Ative 2FA nas contas novas (Google, GitHub, Render, Cloudflare, Neon).

## 🗂️ Estrutura do monorepo

```
TheHouseSec/
├── backend/                        # Java 21 · Spring Boot 3.3 · Maven multi-módulo
│   ├── api-gateway/                # Spring Cloud Gateway + JWT
│   ├── auth-service/               # Google OAuth2 + Spring Security
│   ├── camera-discovery-service/   # scan LAN + RTSP YooSee + ffprobe
│   ├── camera-management-service/  # CRUD + health check
│   ├── motion-detection-service/   # OpenCV via JavaCV
│   ├── recording-service/          # pré/pós-buffer + retenção
│   ├── notification-service/       # Telegram/Discord/Email
│   └── common/                     # eventos, DTOs, utilitários
├── frontend/                       # React + Vite + Module Federation
│   ├── shell/                      # layout, login Google, dashboard
│   ├── cameras-mf/  recordings-mf/  config-mf/
├── docs/                           # arquitetura, API, guia YooSee
├── docker-compose.yml              # stack completa local
├── docker-compose.host.yml         # override Linux (rede do host)
├── render.yaml                     # Blueprint de publicação no Render
├── .env.example
└── README.md
```

## 🔒 Privacidade e segurança

- **Grava somente quando há movimento** e o controle é **100% local** no uso
  em casa: nenhum vídeo sai da sua rede, nenhuma conta em nuvem é exigida.
- Senhas de câmera são cifradas no banco (AES-GCM) e nunca aparecem em logs
  ou respostas da API (URLs RTSP sempre mascaradas).
- Login só com Google; escrita na API só para ADMIN.
- Ainda assim: trate a sua LAN como fronteira de segurança — Wi-Fi com senha
  forte, câmeras em VLAN separada se possível, e nada de port-forward de RTSP.

## 🛣️ Roadmap

- [ ] Live view no navegador (WebRTC/HLS a partir do RTSP)
- [ ] Zonas de detecção desenháveis por câmera
- [ ] ONVIF PTZ (mover câmeras motorizadas)
- [ ] Snapshot no alerta de movimento
- [ ] App mobile / PWA com push

## 🤝 Como contribuir

Contribuições são muito bem-vindas — especialmente relatos de compatibilidade
de câmeras (modelo, firmware, path RTSP que funcionou). Veja
[CONTRIBUTING.md](CONTRIBUTING.md): fork, branch, testes verdes
(`cd backend && mvn test`), PR pequeno e focado. Regra de ouro do projeto:
**local-first sempre** — nenhuma feature pode exigir nuvem ou gravar sem
movimento por padrão.

## 📄 Licença

[MIT](LICENSE) © 2026 **Alam Izaguirre (A.I.)** — use, modifique e
compartilhe, mantendo o aviso de copyright.

---

<div align="center">

Feito com ☕ e Java por **Alam Izaguirre (A.I.)** ·
Se o The House Sec protege a sua casa, deixe uma ⭐ no repositório.

</div>
