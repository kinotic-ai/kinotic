import {describe, expect, it} from 'vitest'
import {FunctionalIterablePage, Pageable, type Page} from '../src'

/**
 * Iterates the given pages, the first of which was already read, as a cursor paged service gives them:
 * each page names the cursor of the one after it.
 */
function page(content: string[], cursor: string | null): Page<string> {
    return {content, cursor, totalElements: null}
}

async function iterate(pages: Page<string>[]): Promise<{ items: string[], reads: (string | null)[] }> {
    const reads: (string | null)[] = []
    const pageable = Pageable.createWithCursor(null, 2)
    const first = new FunctionalIterablePage<string>(pageable, pages[0]!, async next => {
        const cursor = (next as { cursor: string | null }).cursor
        reads.push(cursor)
        return pages[Number(cursor)]!
    })
    const items: string[] = []
    for await (const page of first) {
        items.push(...(page.content ?? []))
    }
    return {items, reads}
}

describe('A cursor paged IterablePage', () => {

    it('gives a last page that holds items and no cursor', async () => {
        const {items, reads} = await iterate([page(['a', 'b'], '1'),
                                              page(['c', 'd'], '2'),
                                              page(['e'], null)])

        expect(items).toEqual(['a', 'b', 'c', 'd', 'e'])
        expect(reads).toEqual(['1', '2'])
    })

    it('ends at a page that holds no items and no cursor', async () => {
        const {items, reads} = await iterate([page(['a', 'b'], '1'),
                                              page([], null)])

        expect(items).toEqual(['a', 'b'])
        expect(reads).toEqual(['1'])
    })

    it('reads on past a page that holds no items and a cursor', async () => {
        const {items} = await iterate([page(['a'], '1'),
                                       page([], '2'),
                                       page(['b'], null)])

        expect(items).toEqual(['a', 'b'])
    })

    it('reads a single page once', async () => {
        const {items, reads} = await iterate([page(['a'], null)])

        expect(items).toEqual(['a'])
        expect(reads).toEqual([])
    })

    it('gives nothing for a first page that holds no items', async () => {
        const {items, reads} = await iterate([page([], null)])

        expect(items).toEqual([])
        expect(reads).toEqual([])
    })
})
