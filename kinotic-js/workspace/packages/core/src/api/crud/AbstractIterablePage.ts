import type {IterablePage} from '@/api/crud/IterablePage'
import type {Page} from '@/api/crud/Page'
import {CursorPageable, OffsetPageable, Pageable} from '@/api/crud/Pageable'

export abstract class AbstractIterablePage<T> implements IterablePage<T> {

    private readonly pageable: Pageable
    private currentPage: Page<T>
    private firstPage: boolean = true

    protected constructor(pageable: Pageable,
                          page: Page<T>) {
        this.pageable = pageable
        this.currentPage = page
    }

    /**
     * Finds the next page of results based on the given pageable
     * @param pageable to use to find the next page
     * @return the next page of results
     */
    protected abstract findNext(pageable: Pageable): Promise<Page<T>>;

    async next(): Promise<IteratorResult<IterablePage<T>>> {
        let ret: IteratorResult<IterablePage<T>>

        if(this.firstPage) {
            this.firstPage = false
            // Check has content in case this is an empty page
            // Such as when querying entities with no results
            ret = {done: !this.hasContent(), value: this}
        } else {
            if(this.isOffsetPageable()){

                const offsetPageable = this.pageable as OffsetPageable
                offsetPageable.pageNumber++

                // ignoring undefined should be fine since OffsetPageable should always have totalElements
                const numPages = Math.ceil(this.totalElements as number / this.pageable.pageSize)

                // Check if we are still less than the number of pages
                if(offsetPageable.pageNumber < numPages){
                    this.currentPage = await this.findNext(this.pageable)
                    ret = {done: false, value: this}
                }else{
                    ret = {done: true, value: this}
                }
            }else{

                const cursor = this.currentPage.cursor
                if(cursor === null || cursor === undefined){
                    // no page follows one without a cursor
                    ret = {done: true, value: this}
                }else{
                    const cursorPageable = this.pageable as CursorPageable
                    cursorPageable.cursor = cursor

                    this.currentPage = await this.findNext(this.pageable)

                    // A source ends with its last items and no cursor, or with a cursor that leads to a page
                    // holding neither; the first is a page to give, the second is the end
                    const following = this.currentPage.cursor
                    ret = {done: !this.hasContent() && (following === null || following === undefined), value: this}
                }
            }
        }
        return ret
    }

    [Symbol.asyncIterator](): AsyncIterableIterator<IterablePage<T>> {
        return this
    }

    hasContent(): boolean {
        return this.currentPage.content !== null && this.currentPage.content !== undefined && this.currentPage.content.length > 0
    }

    isLastPage(): boolean {
        let ret: boolean
        if (this.isOffsetPageable()) {
            // ignoring undefined should be fine since OffsetPageable should always have totalElements
            const numPages = Math.ceil(this.totalElements as number / this.pageable.pageSize)
            ret = numPages === (this.pageable as OffsetPageable).pageNumber + 1
        }else{
            ret = !this.firstPage && this.currentPage.cursor === null
        }
        return ret
    }

    private isOffsetPageable(): boolean {
        return (this.pageable as OffsetPageable).pageNumber !== undefined
    }

    get totalElements(): number | null | undefined {
        return this.currentPage.totalElements
    }

    get cursor(): string | null | undefined {
        return this.currentPage.cursor
    }

    get content(): T[] | null | undefined {
        return this.currentPage.content
    }

}
