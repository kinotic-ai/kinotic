import { defineWorkspace } from 'bunup'

// https://bunup.dev/docs/guide/workspaces

// Library (".") plus the kinotic-experience element ("./experience"), which only a browser can load.
const APP_API_ENTRIES = ['src/index.ts', 'src/experience/index.ts']

export default defineWorkspace(
	[
		{
			// CommonJS has no import.meta, which the build's variables are read from for Vite, so the
			// CommonJS output reads them from the process environment. Its package.json exports are
			// kept by hand, since bunup writes them from one config at a time.
			name: 'app-api',
			root: 'packages/app-api',
			config: [
				{ entry: APP_API_ENTRIES, format: 'esm', exports: false },
				{ entry: APP_API_ENTRIES, format: 'cjs', exports: false, clean: false, define: { 'import.meta.env': 'process.env' } }
			]
		},
		{
			// Library (".") plus the Node adapter ("./node") that installs a header-capable WebSocket.
			name: 'core',
			root: 'packages/core',
			config: { entry: ['src/index.ts', 'src/node/index.ts'] }
		},
		{
			name: 'idl',
			root: 'packages/idl'
		},
		{
			name: 'management-api',
			root: 'packages/management-api'
		},
		{
			// Library (".") plus the Vite plugin ("./vite") a UI adds to compile entity decorators.
			name: 'persistence',
			root: 'packages/persistence',
			config: { entry: ['src/index.ts', 'src/vite/index.ts'] }
		},
		{
			name: 'system-api',
			root: 'packages/system-api'
		},
		{
			// Library only: core engine (".") + node fs adapter ("./node"), deps external.
			// The GraalJS iife (spawnGraalRendererMain) is built by the package's
			// build:graal-renderer script — bunup mis-tree-shakes zod v4 into a broken bundle.
			name: 'spawn',
			root: 'packages/spawn',
			config: { entry: ['src/index.ts', 'src/node/index.ts'] }
		},
		{
			name: 'vm-manager',
			root: 'packages/vm-manager'
		},
	],
	{
		format: ["esm", "cjs"],
		exports: true,
	}
)
