import ts from 'typescript'
import type {Plugin} from 'vite'

/**
 * A Vite plugin for a UI that bundles entity or repository classes. It compiles the TC39 decorators of
 * every {@code .ts} module outside {@code node_modules} that imports from {@code @kinotic-ai/persistence},
 * which Vite 8 copies into the bundle as syntax no browser parses. A module with a syntax error fails the
 * build with the error's location. It goes first in {@code plugins}, ahead of a framework plugin such as
 * {@code vue()}.
 */
export function kinoticDecorators(): Plugin {
    return {
        name: 'kinotic-decorators',
        enforce: 'pre',
        transform(code: string, id: string): {code: string, map: string | undefined} | undefined {
            const file = id.split('?', 1)[0]!
            let ret: {code: string, map: string | undefined} | undefined
            if (file.endsWith('.ts') && !file.includes('/node_modules/') && importsPersistence(code)) {
                const result = ts.transpileModule(code, {
                    fileName: file,
                    // transpileModule emits what it could recover from a syntax error, which Vite then accepts
                    reportDiagnostics: true,
                    compilerOptions: {
                        target: ts.ScriptTarget.ES2022,
                        module: ts.ModuleKind.ESNext,
                        useDefineForClassFields: true,
                        sourceMap: true
                    }
                })
                const error = result.diagnostics?.find(diagnostic => diagnostic.category === ts.DiagnosticCategory.Error)
                if (error) {
                    const position = error.file && error.start !== undefined
                        ? error.file.getLineAndCharacterOfPosition(error.start)
                        : undefined
                    this.error({
                        id: file,
                        message: ts.flattenDiagnosticMessageText(error.messageText, '\n'),
                        loc: position && {file, line: position.line + 1, column: position.character}
                    })
                }
                ret = {code: result.outputText, map: result.sourceMapText}
            }
            return ret
        }
    }
}

const PERSISTENCE = '@kinotic-ai/persistence'

function importsPersistence(code: string): boolean {
    // the scan for imports is skipped for the modules that never name the package, which is most of a UI
    return code.includes(PERSISTENCE)
        && ts.preProcessFile(code, true).importedFiles.some(imported => imported.fileName === PERSISTENCE)
}
