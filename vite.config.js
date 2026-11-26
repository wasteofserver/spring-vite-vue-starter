import { fileURLToPath } from 'node:url';
import { resolve } from 'node:path';
import { defineConfig } from 'vite';

const projectRoot = fileURLToPath(new URL('.', import.meta.url));
const modulesRoot = resolve(projectRoot, 'src/main/java/com/castro/castro_modulith');

export default defineConfig({
    root: modulesRoot,
    server: {
        host: '127.0.0.1',
        port: 5173,
        strictPort: true,
        cors: true,
    },
    build: {
        outDir: resolve(projectRoot, 'target/generated-resources/vite'),
        emptyOutDir: true,
        rollupOptions: {
            input: {
                hello: resolve(modulesRoot, 'hello/frontend/hello.js'),
                monitor: resolve(modulesRoot, 'monitor/frontend/monitor.js')
            },
            output: {
                entryFileNames: 'assets/[name].js',
                assetFileNames: 'assets/[name][extname]',
            },
        },
    },
});
