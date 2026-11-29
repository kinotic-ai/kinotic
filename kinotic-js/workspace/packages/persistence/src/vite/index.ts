import ts from 'typescript'
import type {Plugin} from 'vite'

/**
 * A Vite plugin for a UI that bundles entity or repository classes. It compiles the TC39 decorators of
 * every TypeScript module outside {@code node_modules} that imports from {@code @kinotic-ai/persistence},
 * which Vite otherwise copies into the bundle as syntax no browser parses. It goes first in
 * {@code plugins}, ahead of a framework plugin such as {@code vue()}.
 */
export function kinoticDecorators(): Plugin {
    return {
        name: 'kinotic-decorators',
        enforce: 'pre',
        transform(code: string, id: string): {code: string, map: string | undefined} | undefined {
            const file = id.split('?', 1)[0]!
            let ret: {code: string, map: string | undefined} | undefined
            if (file.endsWith('.ts') && !file.includes('/node_modules/')
                && /from\s*['"]@kinotic-ai\/persistence['"]/.test(code)) {
                const result = ts.transpileModule(code, {
                    fileName: file,
                    compilerOptions: {
                        target: ts.ScriptTarget.ES2022,
                        module: ts.ModuleKind.ESNext,
                        useDefineForClassFields: true,
                        sourceMap: true
                    }
                })
                ret = {code: result.outputText, map: result.sourceMapText}
            }
            return ret
        }
    }
}
