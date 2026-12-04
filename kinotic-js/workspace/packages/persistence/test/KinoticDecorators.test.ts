import { describe, expect, it } from 'bun:test'
import ts from 'typescript'
import { kinoticDecorators } from '../src/vite'

const ENTITY = `
import { Entity, Id, Text } from '@kinotic-ai/persistence'

@Entity()
export class Todo {
    @Id
    public id!: string
    @Text
    public title: string = ''
}
`

/**
 * Runs a module through the plugin as Vite does, returning what the plugin answers for it. An error the
 * plugin reports to Vite, which fails the build, is thrown with its location.
 */
function transform(code: string, id: string): { code: string, map: string | undefined } | undefined {
    const hook = kinoticDecorators().transform as (this: unknown, code: string, id: string) => { code: string, map: string | undefined } | undefined
    const vite = {
        error(reported: { message: string, loc?: { line: number, column: number } }): never {
            throw new Error(`${reported.message} at ${reported.loc?.line}:${reported.loc?.column}`)
        }
    }
    return hook.call(vite, code, id)
}

/** The decorators left in JavaScript source, which no browser parses. */
function decoratorsIn(javascript: string): number {
    const source = ts.createSourceFile('out.js', javascript, ts.ScriptTarget.ESNext, true, ts.ScriptKind.JS)
    let count = 0
    const visit = (node: ts.Node): void => {
        if (ts.isDecorator(node)) {
            count++
        }
        ts.forEachChild(node, visit)
    }
    visit(source)
    return count
}

describe('kinoticDecorators', () => {

    it('compiles the decorators of a module that imports from persistence', () => {
        expect(decoratorsIn(ENTITY)).toBe(3)

        const result = transform(ENTITY, '/app/packages/domain/model/Todo.ts')

        expect(decoratorsIn(result!.code)).toBe(0)
        // the decorators still run, as calls
        expect(result!.code).toContain('Entity()')
        expect(result!.code).toContain("from '@kinotic-ai/persistence'")
        expect(JSON.parse(result!.map!).sources).toEqual(['Todo.ts'])
    })

    it('compiles a module Vite asks for with a query', () => {
        expect(decoratorsIn(transform(ENTITY, '/app/packages/domain/model/Todo.ts?v=4f1c')!.code)).toBe(0)
    })

    it('fails the build on a syntax error instead of emitting what TypeScript recovered', () => {
        const broken = ENTITY.replace('public title: string = \'\'\n}', 'public title: string = \'\'')

        expect(() => transform(broken, '/app/packages/domain/model/Todo.ts')).toThrow("'}' expected. at 10:0")
    })

    it('compiles a module whose import carries a comment', () => {
        const commented = ENTITY.replace("from '@kinotic-ai/persistence'", "from /* the decorators */ '@kinotic-ai/persistence'")

        expect(decoratorsIn(transform(commented, '/app/packages/domain/model/Todo.ts')!.code)).toBe(0)
    })

    it('leaves a module that only mentions persistence to Vite', () => {
        const mentions = `// see @kinotic-ai/persistence\nexport const from = "from '@kinotic-ai/persistence'"`

        expect(transform(mentions, '/app/packages/ui/web/src/notes.ts')).toBeUndefined()
    })

    it('leaves a module that does not import from persistence to Vite', () => {
        expect(transform(`export const title: string = 'todo'`, '/app/packages/ui/web/src/main.ts')).toBeUndefined()
    })

    it('leaves installed packages and other file types to Vite', () => {
        expect(transform(ENTITY, '/app/node_modules/some-package/Todo.ts')).toBeUndefined()
        expect(transform(ENTITY, '/app/packages/ui/web/src/App.vue')).toBeUndefined()
    })
})
