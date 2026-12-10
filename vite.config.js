import {fileURLToPath} from 'node:url';
import {extname, relative, resolve, sep} from 'node:path';
import {defineConfig} from 'vite';
import vue from '@vitejs/plugin-vue';

const projectRoot = fileURLToPath(new URL('.', import.meta.url));
const modulesRoot = resolve(projectRoot, 'src/main/java/com/castro/castro_modulith');

function thymeleafTemplateReloadPlugin() {
    return {
        name: 'thymeleaf-template-reload',
        handleHotUpdate({file, server}) {
            const path = relative(modulesRoot, file);
            if (!path.startsWith('..') && path.split(sep).includes('templates') && extname(path) === '.html') {
                server.ws.send({type: 'full-reload'});
                return [];
            }
        },
    };
}

export default defineConfig({
    root: modulesRoot,
    plugins: [
        vue(),
        thymeleafTemplateReloadPlugin(),
    ],
    server: {
        host: '127.0.0.1',
        port: 5173,
        strictPort: true,
        cors: true,
    },
    build: {
        manifest: true, // generate a manifest so spring can link cached names to actual names
        outDir: resolve(projectRoot, 'target/generated-resources/vite'),
        emptyOutDir: true,
        rollupOptions: {
            input: {
                // global: resolve(staticRoot, 'js/global.js'),
                global: resolve(modulesRoot, 'common/js/global.js'),
                login: resolve(modulesRoot, 'auth/js/login.js'),
                system_preferences: resolve(modulesRoot, 'auth/js/system_preferences.js'),
                hello: resolve(modulesRoot, 'hello/frontend/hello.js'),
                monitor: resolve(modulesRoot, 'monitor/frontend/monitor.js')
            },
            output: {
                entryFileNames: 'assets/[name]-[hash].js',
                assetFileNames: 'assets/[name]-[hash][extname]',
            },
        },
    },
});
