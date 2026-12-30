import { Kinotic, Publish } from '@kinotic-ai/core'
import { ensureNodeWebSocket } from '@kinotic-ai/core/node'
import { appZone } from '@kinotic-ai/app-api'

/**
 * Stands in for a customer project's microservice entry point. The runtime workload runs this
 * file the way it runs any project's — `bun packages/microservices/main/src/main.ts` from the
 * checkout mounted at /app — so what it exercises is the real deployment path, not a harness.
 */
@Publish('e2e.lab')
class EchoService {
    echo(value: string): string {
        return `echo:${value}`
    }
}

ensureNodeWebSocket()
// A project's services live in its application's zone, which the deployment names in the environment
Kinotic.zonePrefix = appZone(process.env.KINOTIC_ORGANIZATION_ID!,
                             process.env.KINOTIC_APPLICATION_ID!)
await Kinotic.connect()
new EchoService()
console.log(`[echo-project] EchoService published in ${Kinotic.zonePrefix}`)

// The runtime workload is long-lived: supervise.ts restarts the process if it exits
await new Promise(() => {})
