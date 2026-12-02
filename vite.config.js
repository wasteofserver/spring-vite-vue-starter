import {fileURLToPath} from 'node:url';
import {extname, normalize, relative, resolve, sep} from 'node:path';
import {defineConfig} from 'vite';

const projectRoot = fileURLToPath(new URL('.', import.meta.url));
const modulesRoot = resolve(projectRoot, 'src/main/java/com/castro/castro_modulith');
const staticRoot = resolve(projectRoot, 'src/main/resources/static');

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

// function springStaticResourcesPlugin() {
//     return {
//         name: 'spring-static-resources',
//         configureServer(server) {
//             server.middlewares.use('/resources', async (request, response, next) => {
//                 try {
//                     const requestUrl = request.url?.split('?')[0] ?? '';
//                     const resourcePath = decodeURIComponent(requestUrl.replace(/^\/+/, ''));
//                     const filePath = normalize(resolve(staticRoot, resourcePath));
//
//                     if (!filePath.startsWith(staticRoot)) {
//                         response.statusCode = 403;
//                         response.end('Forbidden');
//                         return;
//                     }
//
//                     const transformed = await server.transformRequest(filePath);
//
//                     if (!transformed) {
//                         next();
//                         return;
//                     }
//
//                     response.setHeader('Access-Control-Allow-Origin', '*');
//                     response.setHeader('Access-Control-Allow-Methods', 'GET, HEAD, OPTIONS');
//                     response.setHeader('Access-Control-Allow-Headers', '*');
//
//                     if (extname(filePath) === '.css') {
//                         response.setHeader('Content-Type', 'text/css');
//                     } else {
//                         response.setHeader('Content-Type', 'application/javascript');
//                     }
//
//                     response.end(transformed.code);
//                 } catch (error) {
//                     next(error);
//                 }
//             });
//         },
//     };
// }

export default defineConfig({
    root: modulesRoot,
    plugins: [
        // springStaticResourcesPlugin(),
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
