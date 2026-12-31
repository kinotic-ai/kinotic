import { C3Decorator } from '@kinotic-ai/idl'

/**
 * Signifies that a string field of an entity holds a secret. The secret storage keeps the value, and the entity holds
 * an opaque reference to it, which is what every read of the entity returns.
 */
export class SecretDecorator extends C3Decorator {

    constructor() {
        super()
        this.type = 'Secret'
    }
}
