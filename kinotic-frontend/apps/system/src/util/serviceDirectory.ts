import { Kinotic, Pageable, Sort, Order, Direction } from '@kinotic-ai/core'
import type { McpToolAnnotations, RegisteredService } from '@kinotic-ai/system-api'

import { applicationPath, organizationPath } from '@/util/scope'

/** A function of a registered service, as its definition declares it. */
export type ServiceFunction = RegisteredService['serviceDefinition']['functions'][number]

const PAGE_SIZE = 100

/** Every service in the directory, the system's first and then by qualified name. */
export async function loadRegisteredServices(): Promise<RegisteredService[]> {
    const sort = new Sort()
    sort.orders = [new Order('id', Direction.ASC)]
    const ret: RegisteredService[] = []
    for (let pageNumber = 0; ; pageNumber++) {
        const page = await Kinotic.serviceDirectory.findAll(Pageable.create(pageNumber, PAGE_SIZE, sort))
        const content = page.content ?? []
        ret.push(...content)
        if (content.length < PAGE_SIZE) {
            break
        }
    }
    return ret.sort((a, b) => Number(isSystemService(b)) - Number(isSystemService(a)))
}

export function isSystemService(service: RegisteredService): boolean {
    return !service.organizationId
}

/** The scope a service belongs to, as a row names it: the system, an organization, or one of its applications. */
export function scopeLabel(service: RegisteredService): string {
    let ret: string
    if (service.organizationId && service.applicationId) {
        ret = `${service.organizationId} / ${service.applicationId}`
    } else if (service.organizationId) {
        ret = service.organizationId
    } else {
        ret = 'System'
    }
    return ret
}

/** The console page of the scope a service belongs to, or undefined for a system service. */
export function scopeLink(service: RegisteredService): string | undefined {
    let ret: string | undefined
    if (service.organizationId && service.applicationId) {
        ret = applicationPath(service.organizationId, service.applicationId)
    } else if (service.organizationId) {
        ret = organizationPath(service.organizationId)
    }
    return ret
}

/** The service's name with its namespace, as a qualified name reads. */
export function qualifiedServiceName(service: RegisteredService): string {
    return service.namespace ? `${service.namespace}.${service.name}` : service.name
}

/** The hints an MCP tool declares, as the words a tag shows. */
export function hintLabels(annotations: McpToolAnnotations | null | undefined): string[] {
    const ret: string[] = []
    if (annotations?.readOnlyHint) ret.push('read-only')
    if (annotations?.destructiveHint) ret.push('destructive')
    if (annotations?.idempotentHint) ret.push('idempotent')
    if (annotations?.openWorldHint) ret.push('open world')
    return ret
}

/** A C3 type as a signature reads, such as string, Page<Project> or Order[]. */
export function typeLabel(type: unknown): string {
    const t = (type ?? {}) as Record<string, any>
    let ret: string
    switch (t.type) {
        case 'array':
            ret = `${typeLabel(t.contains)}[]`
            break
        case 'async':
        case 'stream':
            ret = `${t.type === 'async' ? 'Future' : 'Stream'}<${typeLabel(t.valueType)}>`
            break
        case 'map':
            ret = `Map<${typeLabel(t.key)}, ${typeLabel(t.value)}>`
            break
        case 'ref':
            ret = String(t.qualifiedName ?? 'ref').split('.').pop() ?? 'ref'
            break
        case 'object':
        case 'enum':
        case 'union':
            ret = t.name ?? t.type
            break
        default:
            ret = t.type ?? 'unknown'
    }
    return ret
}

/** A function's signature: its name, its parameters with their types, and what it returns. */
export function signatureOf(fn: ServiceFunction): string {
    const parameters = (fn.parameters ?? []).map(parameter => `${parameter.name}: ${typeLabel(parameter.type)}`).join(', ')
    return `${fn.name}(${parameters}): ${typeLabel(fn.returnType)}`
}
