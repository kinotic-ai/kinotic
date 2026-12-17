import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { PrimeVueResolver } from '@primevue/auto-import-resolver'
import path from "path"
import { bundleGuards } from "../../packages/common/vite/bundleGuards"

// https://vite.dev/config/
export default defineConfig(
    {
        plugins: [
            vue({
                // the chat element of @kinotic-ai/app-api/use is a custom element, not a Vue component
                template: { compilerOptions: { isCustomElement: tag => tag === 'kinotic-use' } }
            }),
            Components({
                resolvers: [
                    PrimeVueResolver()
                ]
            }),
            bundleGuards()
        ],
        resolve: {
            alias: {
                "@": path.resolve(__dirname, "./src"),
                "node:module": path.resolve(__dirname, "../../packages/common/src/shims/node-module.ts"),
            }
        },
        server: {
            port: 5173,
            host: true,
            open: false,
            headers: {
                'Cache-Control': 'no-store'
            },
        },
        build: {
            sourcemap: true,
            rollupOptions: {
                // Pre-bundled deps (e.g. @vueuse/core) ship /* #__PURE__ */ annotations in
                // positions Rolldown cannot attach to an expression; we never author these
                // annotations ourselves, so silencing the check only quiets third-party noise.
                checks: { invalidAnnotation: false },
                output: {
                    sourcemapExcludeSources: false
                }
            }
        },
        define: {
            __VUE_OPTIONS_API__: true,
            __VUE_PROD_DEVTOOLS__: false
        }
    }
)
