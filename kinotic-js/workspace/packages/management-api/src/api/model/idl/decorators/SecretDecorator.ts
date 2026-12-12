import { C3Decorator } from '@kinotic-ai/idl'

/**
 * Signifies that a string field of a configuration holds a secret, whose value is kept in the secret storage and
 * given only to the application's microservices.
 */
export class SecretDecorator extends C3Decorator {

    constructor() {
        super()
        this.type = 'Secret'
    }
}
