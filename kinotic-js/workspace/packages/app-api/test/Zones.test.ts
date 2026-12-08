import { describe, expect, it } from 'bun:test'
import { appZone } from '../src'

describe('appZone', () => {

    it('builds the zone of an application', () => {
        expect(appZone('acme', 'orders')).toBe('app.acme.orders')
    })

    it('refuses an id that would shift the zone\'s labels', () => {
        expect(() => appZone('acme.orders', 'web')).toThrow()
        expect(() => appZone('acme', 'orders.web')).toThrow()
    })
})
