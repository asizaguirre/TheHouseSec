FROM node:20-alpine AS build
WORKDIR /app
COPY frontend/recordings-mf/package*.json ./
RUN npm install --no-audit --no-fund
COPY frontend/recordings-mf/ ./
ARG VITE_API_URL=http://localhost:8080
ARG VITE_CAMERAS_REMOTE=http://localhost:3001/assets/remoteEntry.js
ARG VITE_RECORDINGS_REMOTE=http://localhost:3002/assets/remoteEntry.js
ARG VITE_CONFIG_REMOTE=http://localhost:3003/assets/remoteEntry.js
ENV VITE_API_URL=$VITE_API_URL VITE_CAMERAS_REMOTE=$VITE_CAMERAS_REMOTE \
    VITE_RECORDINGS_REMOTE=$VITE_RECORDINGS_REMOTE VITE_CONFIG_REMOTE=$VITE_CONFIG_REMOTE
RUN npm run build
FROM nginx:alpine
COPY frontend/recordings-mf/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
