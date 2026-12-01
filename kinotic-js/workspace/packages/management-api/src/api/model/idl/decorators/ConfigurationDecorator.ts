import { ConfigurationScopeType } from '@kinotic-ai/persistence'
import { C3Decorator } from '@kinotic-ai/idl'

/**
 * Signifies that a class is a configuration: settings an application's microservices read, held once for the scope.
 */
export class ConfigurationDecorator extends C3Decorator {
    public scope: ConfigurationScopeType = ConfigurationScopeType.APPLICATION

    constructor() {
        super()
        this.type = 'Configuration'
    }

    public withScope(scope: ConfigurationScopeType): ConfigurationDecorator {
        this.scope = scope
        return this
    }
}
