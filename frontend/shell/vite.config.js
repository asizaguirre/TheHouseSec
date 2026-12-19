import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import federation from '@originjs/vite-plugin-federation';
export default defineConfig({
  plugins: [react(), federation({ name: 'shell', remotes: {
        cameras: process.env.VITE_CAMERAS_REMOTE || 'http://localhost:3001/assets/remoteEntry.js',
        recordings: process.env.VITE_RECORDINGS_REMOTE || 'http://localhost:3002/assets/remoteEntry.js',
        config: process.env.VITE_CONFIG_REMOTE || 'http://localhost:3003/assets/remoteEntry.js',
      }, shared: ['react','react-dom'] })],
  build: { target: 'esnext', modulePreload: false, minify: false, cssCodeSplit: false },
  server: { port: 3000, host: true, cors: true },
  preview: { port: 3000, host: true, cors: true },
});
