import { describe, expect, it } from 'bun:test'
import { ConfigurationRepository } from '../src/api/ConfigurationRepository'
import type { IApplicationConfigurationService } from '../src/api/IApplicationConfigurationService'

class PaymentsConfig {
    public endpoint: string = 'https://pay.example.com'
    public retries: number = 3
    public apiKey: string | null = null

    public describe(): string {
        return `${this.endpoint} x${this.retries}`
    }
}

/** Answers every read with the given values, recording the id it was asked for. */
function holding(held: Partial<PaymentsConfig> | null, asked: string[]): IApplicationConfigurationService {
    return {
        findConfiguration<T>(configurationDefinitionId: string): Promise<T | null> {
            asked.push(configurationDefinitionId)
            return Promise.resolve(held as T | null)
        }
    }
}

describe('ConfigurationRepository', () => {

    it('loads an instance of the declaring class, held values over the defaults', async () => {
        const asked: string[] = []
        const repository = new ConfigurationRepository('Acme', 'orders', 'PaymentsConfig', () => new PaymentsConfig(),
                                                       holding({retries: 5, apiKey: 'sk-live-1'}, asked))

        const config = await repository.load()

        expect(config).toBeInstanceOf(PaymentsConfig)
        expect(config.describe()).toBe('https://pay.example.com x5')
        expect(config.apiKey).toBe('sk-live-1')
        expect(asked).toEqual(['acme.orders.paymentsconfig'])
        expect(repository.configurationId).toBe('acme.orders.paymentsconfig')
    })

    it('loads the defaults when no values are held', async () => {
        const repository = new ConfigurationRepository('acme', 'orders', 'PaymentsConfig', () => new PaymentsConfig(),
                                                       holding(null, []))

        expect(await repository.load()).toEqual(new PaymentsConfig())
    })
})
