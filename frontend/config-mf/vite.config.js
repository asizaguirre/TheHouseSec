import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import federation from '@originjs/vite-plugin-federation';
export default defineConfig({
  plugins: [react(), federation({ name: 'config_mf', filename: 'remoteEntry.js',
      exposes: { './App': './src/App.jsx' }, shared: ['react','react-dom'] })],
  build: { target: 'esnext', modulePreload: false, minify: false, cssCodeSplit: false },
  server: { port: 3003, host: true, cors: true },
  preview: { port: 3003, host: true, cors: true },
});
