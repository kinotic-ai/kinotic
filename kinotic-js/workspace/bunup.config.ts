import { defineWorkspace } from 'bunup'

// https://bunup.dev/docs/guide/workspaces

export default defineWorkspace(
	[
		{
			name: 'app-api',
			root: 'packages/app-api'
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
