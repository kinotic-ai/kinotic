import {expect} from 'chai'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {
    AnyC3Type,
    ArrayC3Type,
    C3Type,
    DateC3Type,
    AsyncC3Type,
    AuthzCheckDecorator,
    AuthzResourceDecorator,
    EnumC3Type,
    IntC3Type,
    MapC3Type,
    ObjectC3Type,
    ServiceDefinition,
    StreamC3Type,
    StringC3Type,
    UnionC3Type,
    VoidC3Type
} from '@kinotic-ai/idl'
import {KinoticProjectConfig} from '@kinotic-ai/app-api'
import {ConsoleLogger} from '../../src/internal/Logger.js'
import {SERVICE_DEFINITIONS_MODULE, ServiceDefinitionGenerationService} from '../../src/internal/ServiceDefinitionGenerationService.js'

const SERVICE_SOURCE = `import {AuthzCheck, AuthzResource, AuthzUnchecked, Context, Publish, type ServiceContext} from '@kinotic-ai/core'

export interface Report {
    id: string
    title: string
}

export interface Observable<T> {
    subscribe(next: (value: T) => void): void
}

class BaseReportService {
    async findReports(): Promise<Report[]> {
        return []
    }

    async countReports(): Promise<number> {
        return 0
    }
}

@Publish('com.acme.reports')
@AuthzResource({resourceType: 'report', parent: 'tenant', roles: [{id: 'report.generator', permissions: ['can_generate']}]})
export class ReportService extends BaseReportService {

    override async findReports(): Promise<Report[]> {
        return []
    }

    @AuthzCheck({permission: 'can_generate', consistent: true})
    async generate(reportId: string, options = {draft: false}): Promise<void> {
        void reportId
        void options
    }

    @AuthzUnchecked
    ping(): Promise<string> {
        return Promise.resolve('pong')
    }

    @Context
    @AuthzCheck({permission: 'can_read'})
    async describe(reportId: string, context: ServiceContext): Promise<string> {
        return reportId + String(context)
    }

    @AuthzCheck({permission: 'can_edit'})
    archive({reason}: {reason: string}, ...tags: string[]): Promise<void> {
        return Promise.resolve(void [reason, tags])
    }

    @AuthzCheck({permission: 'can_read'})
    watch(): Observable<Report> {
        return {subscribe: () => undefined}
    }
}

@Publish(null, 'Probe', true)
@AuthzUnchecked
export class ProbeService {
    echo(value: string): string {
        return value
    }

    hang(): Promise<never> {
        return new Promise(() => {})
    }

    inspect(value: unknown, extra?: any): unknown {
        return [value, extra, this.#audit()]
    }

    async #audit(): Promise<void> {
    }
}

export class HelperService {
    help(): string {
        return 'not published'
    }
}
`

const SHAPES_SOURCE = `import {AuthzUnchecked, Publish} from '@kinotic-ai/core'

export interface Report {
    id: string
    title: string
}

export interface Summary {
    count: number
}

export interface Page<T> {
    content: T[]
    total: number
}

export enum Status {
    Open = 'OPEN',
    Closed = 'CLOSED'
}

export class ReportModel {
    id = ''
    describe(): string {
        return this.id
    }
}

@Publish('com.acme.shapes')
@AuthzUnchecked
export class ShapesService {
    async page(page: number): Promise<Page<Report>> {
        return {content: [], total: page}
    }

    async echo<T>(value: T): Promise<T> {
        return value
    }

    async saveAll<T extends Summary>(value: T): Promise<T[]> {
        return [value]
    }

    async partial(): Promise<Partial<Report>> {
        return {}
    }

    async picked(): Promise<Pick<Report, 'id'>> {
        return {id: ''}
    }

    async tagged(): Promise<Report & {tags: string[]}> {
        return {id: '', title: '', tags: []}
    }

    async either(): Promise<Report | Summary> {
        return {count: 0}
    }

    async byStatus(status: Status | null, order: 'asc' | 'desc'): Promise<number> {
        return [status, order].length
    }

    async counts(): Promise<Record<string, number>> {
        return {}
    }

    async since(from: Date): Promise<string> {
        return from.toISOString()
    }

    async saveModel(model: ReportModel): Promise<ReportModel> {
        return model
    }

    then(): PromiseLike<string> {
        return Promise.resolve('')
    }
}
`

describe('ServiceDefinitionGenerationService', () => {

    const projectConfig = new KinoticProjectConfig()
    let projectDir: string
    let originalCwd: string

    // The service resolves the services paths and the tsconfig against the working directory, so each test
    // runs from inside a throwaway project rather than the repo.
    beforeEach(() => {
        originalCwd = process.cwd()
        projectDir = fs.mkdtempSync(path.join(os.tmpdir(), 'kinotic-services-'))
        fs.mkdirSync(path.join(projectDir, 'src/services'), {recursive: true})
        fs.writeFileSync(path.join(projectDir, 'src/services/ReportService.ts'), SERVICE_SOURCE)
        // The decorators are recognized through the installed @kinotic-ai/core
        fs.symlinkSync(fileURLToPath(new URL('../../node_modules', import.meta.url)), path.join(projectDir, 'node_modules'))
        fs.writeFileSync(path.join(projectDir, 'tsconfig.json'), JSON.stringify({
            compilerOptions: {
                target: 'esnext',
                module: 'ES2020',
                moduleResolution: 'bundler',
                skipLibCheck: true,
                strict: true
            },
            files: []
        }))
        projectConfig.applicationId = 'my.app'
        projectConfig.organizationId = 'acme'
        projectConfig.entitiesPaths = []
        projectConfig.servicesPaths = ['src/services']
        projectConfig.generatedPath = 'src/generated'
        process.chdir(projectDir)
    })

    afterEach(() => {
        process.chdir(originalCwd)
        fs.rmSync(projectDir, {recursive: true, force: true})
    })

    function checkAuthz(requireAuthz: boolean): void {
        new ServiceDefinitionGenerationService(projectConfig.applicationId, new ConsoleLogger(), requireAuthz).checkAuthz(projectConfig)
    }

    function generate(warned: string[] = [], requireAuthz = false): Promise<ServiceDefinition[]> {
        const logger = new ConsoleLogger()
        logger.warn = (input: string | Error) => {
            warned.push(input instanceof Error ? input.message : input)
            return input
        }
        return new ServiceDefinitionGenerationService(projectConfig.applicationId, logger, requireAuthz).generateAll(projectConfig, false)
    }

    async function generateError(requireAuthz = false): Promise<string> {
        let ret = ''
        try {
            await generate([], requireAuthz)
        } catch (e) {
            ret = (e as Error).message
        }
        return ret
    }

    function writeService(source: string, file = 'ShapesService.ts'): void {
        fs.writeFileSync(path.join(projectDir, 'src/services', file), source)
    }

    // A resource service with one function, whose name derives no permission
    function archiveSource(resource: string, methodPrefix = ''): string {
        return `import {AuthzCheck, AuthzResource, AuthzUnchecked, Publish} from '@kinotic-ai/core'

@Publish('com.acme.greetings')
@AuthzResource(${resource})
export class GreetingService {
    ${methodPrefix} archive(id: string): Promise<string> {
        return Promise.resolve(id)
    }
}
`
    }

    function valueOf(definition: ServiceDefinition, name: string): C3Type {
        return (fn(definition, name).returnType as AsyncC3Type).valueType
    }

    function fn(definition: ServiceDefinition, name: string) {
        const ret = definition.functions.find(f => f.name === name)
        expect(ret, name).to.not.be.undefined
        return ret!
    }

    it('generates the definition of every published service with its functions and declarations', async () => {
        const definitions = await generate()

        expect(definitions.map(d => d.name)).to.deep.equal(['ReportService', 'Probe'])
        const reports = definitions[0]
        expect(reports.namespace).to.equal('com.acme.reports')
        expect(reports.decorators).to.have.length(1)
        const resource = reports.decorators![0] as AuthzResourceDecorator
        expect(resource.type).to.equal('AuthzResource')
        expect(resource.resourceType).to.equal('report')
        expect(resource.parent).to.equal('tenant')
        expect(resource.resourceId).to.be.null
        expect(resource.permission).to.be.null
        expect(resource.roles).to.deep.equal([{id: 'report.generator', permissions: ['can_generate']}])
        // the class's own methods first, then the ones it inherits and does not override
        expect(reports.functions.map(f => f.name)).to.deep.equal(['findReports', 'generate', 'ping', 'describe', 'archive', 'watch', 'countReports'])

        const generateFn = fn(reports, 'generate')
        expect(generateFn.parameters.map(p => p.name)).to.deep.equal(['reportId', 'options'])
        expect(generateFn.parameters[0].type).to.be.instanceOf(StringC3Type)
        expect(generateFn.parameters[1].type).to.be.instanceOf(ObjectC3Type)
        expect((generateFn.parameters[1].type as ObjectC3Type).properties.map(p => p.name)).to.deep.equal(['draft'])
        expect(generateFn.returnType).to.be.instanceOf(AsyncC3Type)
        expect((generateFn.returnType as AsyncC3Type).valueType).to.be.instanceOf(VoidC3Type)
        expect(generateFn.decorators).to.have.length(1)
        const check = generateFn.decorators![0] as AuthzCheckDecorator
        expect(check.type).to.equal('AuthzCheck')
        expect(check.permission).to.equal('can_generate')
        expect(check.resourceType).to.be.null
        expect(check.resourceId).to.be.null
        expect(check.implies).to.deep.equal([])
        expect(check.consistent).to.equal(true)
        expect(check.unchecked).to.equal(false)

        expect((fn(reports, 'ping').decorators![0] as AuthzCheckDecorator).unchecked).to.equal(true)
        // a function declaring nothing carries no check, which the system derives when the service registers
        expect(fn(reports, 'findReports').decorators).to.not.exist
        expect(fn(reports, 'countReports').decorators).to.not.exist

        // the context a @Context method takes last is the platform's, not the caller's
        expect(fn(reports, 'describe').parameters.map(p => p.name)).to.deep.equal(['reportId'])
        // a destructured parameter has no name of its own, a rest parameter keeps its name
        const archive = fn(reports, 'archive')
        expect(archive.parameters.map(p => p.name)).to.deep.equal(['arg0', 'tags'])
        expect(archive.parameters[1].type).to.be.instanceOf(ArrayC3Type)
        const watch = fn(reports, 'watch')
        expect(watch.returnType).to.be.instanceOf(StreamC3Type)
        expect((watch.returnType as StreamC3Type).valueType).to.be.instanceOf(ObjectC3Type)
        expect((fn(reports, 'findReports').returnType as AsyncC3Type).valueType).to.be.instanceOf(ArrayC3Type)

        const probe = definitions[1]
        expect(probe.namespace).to.be.null
        // an ES private method is not served, so it is not a function of the service
        expect(probe.functions.map(f => f.name)).to.deep.equal(['echo', 'hang', 'inspect'])
        expect(fn(probe, 'inspect').parameters.map(p => p.type)).to.satisfy((types: unknown[]) => types.every(t => t instanceof AnyC3Type))
        expect(fn(probe, 'inspect').returnType).to.be.instanceOf(AnyC3Type)
        expect(fn(probe, 'echo').returnType).to.be.instanceOf(StringC3Type)
        expect((fn(probe, 'hang').returnType as AsyncC3Type).valueType).to.be.instanceOf(AnyC3Type)
    })

    it('writes the module that declares the definitions to the runtime', async () => {
        await generate()

        const module = fs.readFileSync(path.join(projectDir, 'src/generated', SERVICE_DEFINITIONS_MODULE), 'utf8')
        expect(module).to.contain("import {declareServiceDefinitions} from '@kinotic-ai/core'")
        expect(module).to.contain('declareServiceDefinitions(JSON.parse(`')
        expect(module).to.contain('"name": "ReportService"')
        expect(module).to.contain('"type": "AuthzResource"')
        expect(module).to.contain('"type": "AuthzCheck"')
        expect(module).to.not.contain('HelperService')
    })

    it('generates nothing for a project configuring no services paths', async () => {
        projectConfig.servicesPaths = undefined

        expect(await generate()).to.deep.equal([])
        expect(fs.existsSync(path.join(projectDir, 'src/generated'))).to.equal(false)
    })

    it('refuses a project publishing a service without setting services paths when authorization is required', () => {
        projectConfig.servicesPaths = undefined

        expect(() => checkAuthz(true)).to.throw('servicesPaths is not set')
                                      .with.property('message').that.contains(path.join('src', 'services', 'ReportService.ts'))
        expect(() => checkAuthz(false)).to.not.throw()
    })

    it('takes empty services paths as a project serving none when authorization is required', async () => {
        projectConfig.servicesPaths = []

        expect(() => checkAuthz(true)).to.not.throw()
        await generate([], true)
        expect(fs.existsSync(path.join(projectDir, 'src/generated'))).to.equal(false)
    })

    it('accepts a project publishing no service and configuring no services paths when authorization is required', () => {
        fs.rmSync(path.join(projectDir, 'src/services'), {recursive: true})
        projectConfig.servicesPaths = undefined

        // the packages under node_modules publish services of their own, which are not the project's
        expect(() => checkAuthz(true)).to.not.throw()
    })

    it('converts the generic, mapped, intersected and union types a service carries', async () => {
        writeService(SHAPES_SOURCE)
        const warned: string[] = []

        const shapes = (await generate(warned)).find(d => d.name === 'ShapesService')!

        const page = valueOf(shapes, 'page') as ObjectC3Type
        expect(page).to.be.instanceOf(ObjectC3Type)
        expect(page.name).to.equal('Page_Report')
        const content = page.properties.find(p => p.name === 'content')!.type as ArrayC3Type
        expect((content.contains as ObjectC3Type).name).to.equal('Report')
        // a type parameter is what its constraint allows, anything when it has none
        expect(fn(shapes, 'echo').parameters[0].type).to.be.instanceOf(AnyC3Type)
        expect(valueOf(shapes, 'echo')).to.be.instanceOf(AnyC3Type)
        expect((fn(shapes, 'saveAll').parameters[0].type as ObjectC3Type).name).to.equal('Summary')
        expect(((valueOf(shapes, 'saveAll') as ArrayC3Type).contains as ObjectC3Type).name).to.equal('Summary')

        expect((valueOf(shapes, 'partial') as ObjectC3Type).name).to.equal('Partial_Report')
        const picked = valueOf(shapes, 'picked') as ObjectC3Type
        expect(picked.properties.map(p => p.name)).to.deep.equal(['id'])
        const tagged = valueOf(shapes, 'tagged') as ObjectC3Type
        expect(tagged.properties.map(p => p.name)).to.deep.equal(['id', 'title', 'tags'])
        const either = valueOf(shapes, 'either') as UnionC3Type
        expect(either).to.be.instanceOf(UnionC3Type)
        expect(either.types.map(t => t.name)).to.deep.equal(['Report', 'Summary'])

        const byStatus = fn(shapes, 'byStatus')
        expect(byStatus.parameters[0].type).to.be.instanceOf(EnumC3Type)
        // a union of string literals is a string, as it is on an entity
        expect(byStatus.parameters[1].type).to.be.instanceOf(StringC3Type)
        const counts = valueOf(shapes, 'counts') as MapC3Type
        expect(counts).to.be.instanceOf(MapC3Type)
        expect(counts.key).to.be.instanceOf(StringC3Type)
        expect(counts.value).to.be.instanceOf(IntC3Type)

        // a class instance travels as its fields
        expect((valueOf(shapes, 'saveModel') as ObjectC3Type).properties.map(p => p.name)).to.deep.equal(['id'])
        expect(fn(shapes, 'then').returnType).to.be.instanceOf(AsyncC3Type)
        expect(valueOf(shapes, 'then')).to.be.instanceOf(StringC3Type)
    })

    it('publishes a Date as a date with a warning in the log and the directory that it arrives as a string', async () => {
        writeService(SHAPES_SOURCE)
        const warned: string[] = []

        const shapes = (await generate(warned)).find(d => d.name === 'ShapesService')!

        const since = fn(shapes, 'since')
        expect(since.parameters[0].type).to.be.instanceOf(DateC3Type)
        expect(warned).to.have.length(1)
        expect(warned[0]).to.contain('A Date in ShapesService.sinceFrom arrives as a string')
                         .and.to.contain('ISO-8601')
        expect(since.parameters[0].metadata).to.deep.equal({warnings: warned})
        expect(since.metadata).to.be.null
        expect(fn(shapes, 'page').parameters[0].metadata).to.be.null
    })

    for (const [declared, reason] of [
        ['Map<string, number>', 'declare a Record or an array'],
        ['Set<string>', 'declare an array'],
        ['Uint8Array', 'declare a base64 string'],
        ['bigint', 'declare a number or a string'],
        ['[string, number]', 'declare an array or an object'],
        ['(value: string) => void', 'a caller cannot send or receive one']
    ]) {
        it(`refuses a parameter typed ${declared}`, async () => {
            writeService(`import {AuthzUnchecked, Publish} from '@kinotic-ai/core'

@Publish('com.acme.shapes')
@AuthzUnchecked
export class RefusedService {
    async take(value: ${declared}): Promise<void> {
        void value
    }
}
`)

            const message = await generateError()

            expect(message).to.contain('Could not convert parameter value of take on com.acme.shapes.RefusedService')
                           .and.to.contain(reason)
        })
    }

    const UNDECLARED_SOURCE = `import {Publish} from '@kinotic-ai/core'

class BaseGreetingService {
    hello(): Promise<string> {
        return Promise.resolve('hello')
    }
}

@Publish('com.acme.greetings')
export class GreetingService extends BaseGreetingService {
    greet(name: string): Promise<string> {
        return Promise.resolve(name)
    }
}
`

    it('generates a service declaring no resource and not marked unchecked with no authorization declaration, with a warning', async () => {
        writeService(UNDECLARED_SOURCE)
        const warned: string[] = []

        const greetings = (await generate(warned)).find(d => d.name === 'GreetingService')!

        // as a CLI older than the declarations generates it, so a server without authorization reads it
        expect(greetings.decorators).to.not.exist
        for (const name of ['greet', 'hello']) {
            expect(fn(greetings, name).decorators).to.not.exist
        }
        expect(warned.filter(warning => warning.includes('com.acme.greetings.GreetingService'))).to.have.length(1)
        expect(warned.join()).to.contain('refuses to register it')
    })

    it('refuses a service declaring no resource and not marked unchecked when authorization is required', async () => {
        writeService(UNDECLARED_SOURCE)

        expect(await generateError(true)).to.contain('com.acme.greetings.GreetingService')
                                         .and.to.contain('declares no @AuthzResource and is not marked @AuthzUnchecked')
    })

    it('refuses a function whose name derives no permission and that declares none when authorization is required', async () => {
        writeService(archiveSource("'greeting'"))

        expect(await generateError(true)).to.contain('archive on com.acme.greetings.GreetingService')
    })

    it('refuses a function whose check names no permission and whose name derives none when authorization is required', async () => {
        writeService(archiveSource("'greeting'", '@AuthzCheck({consistent: true})'))

        expect(await generateError(true)).to.contain('archive on com.acme.greetings.GreetingService')
    })

    for (const modifier of ['private', 'protected']) {
        it(`tells a ${modifier} helper to become an ES private method, never to go unchecked`, async () => {
            writeService(archiveSource("'greeting'", modifier))

            expect(await generateError(true)).to.contain('archive on com.acme.greetings.GreetingService')
                                             .and.to.contain('#archive')
                                             .and.to.not.contain('@AuthzUnchecked')
        })
    }

    it('warns of a function whose name derives no permission and that declares none', async () => {
        writeService(archiveSource("'greeting'"))
        const warned: string[] = []

        await generate(warned)

        expect(warned).to.have.length(1)
        expect(warned[0]).to.contain('archive on com.acme.greetings.GreetingService').and.to.contain('refuses to register')
    })

    for (const [declared, resource, method] of [
        ['its service', "{resourceType: 'greeting', permission: 'can_manage'}", ''],
        ['its check', "'greeting'", "@AuthzCheck({permission: 'can_archive'})"],
        ['an unchecked mark', "'greeting'", '@AuthzUnchecked']
    ]) {
        it(`accepts a function whose name derives no permission with one from ${declared} when authorization is required`, async () => {
            writeService(archiveSource(resource, method))
            const warned: string[] = []

            await generate(warned, true)

            expect(warned).to.deep.equal([])
        })
    }

    it('marks every function of a service marked @AuthzUnchecked as a whole, inherited ones included', async () => {
        writeService(`import {AuthzUnchecked, Publish} from '@kinotic-ai/core'

class BaseGreetingService {
    hello(): Promise<string> {
        return Promise.resolve('hello')
    }
}

@Publish('com.acme.greetings')
@AuthzUnchecked
export class GreetingService extends BaseGreetingService {
    greet(name: string): Promise<string> {
        return Promise.resolve(name)
    }
}
`)

        const greetings = (await generate()).find(d => d.name === 'GreetingService')!

        expect(greetings.decorators).to.not.exist
        for (const name of ['greet', 'hello']) {
            const decorators = fn(greetings, name).decorators!
            expect(decorators).to.have.length(1)
            expect((decorators[0] as AuthzCheckDecorator).type).to.equal('AuthzCheck')
            expect((decorators[0] as AuthzCheckDecorator).unchecked).to.equal(true)
        }
    })

    it('reads a part of a declaration given as null as one left out', async () => {
        writeService(`import {AuthzCheck, AuthzResource, Publish} from '@kinotic-ai/core'

@Publish('com.acme.greetings')
@AuthzResource({resourceType: 'greeting', parent: null})
export class GreetingService {
    @AuthzCheck({permission: 'can_greet', resourceId: null})
    greet(name: string): Promise<string> {
        return Promise.resolve(name)
    }
}
`)

        const greetings = (await generate()).find(d => d.name === 'GreetingService')!

        expect((greetings.decorators![0] as AuthzResourceDecorator).parent).to.equal(null)
        const check = fn(greetings, 'greet').decorators![0] as AuthzCheckDecorator
        expect(check.permission).to.equal('can_greet')
        expect(check.resourceId).to.equal(null)
    })

    it('reads the resource a published service inherits from the class it extends', async () => {
        writeService(`import {AuthzResource, Publish} from '@kinotic-ai/core'

@AuthzResource({resourceType: 'greeting', parent: 'tenant'})
class BaseGreetingService {
    findGreetings(): Promise<string[]> {
        return Promise.resolve([])
    }
}

@Publish('com.acme.greetings')
export class GreetingService extends BaseGreetingService {
}
`)

        const greetings = (await generate()).find(d => d.name === 'GreetingService')!

        const resource = greetings.decorators![0] as AuthzResourceDecorator
        expect(resource.type).to.equal('AuthzResource')
        expect(resource.resourceType).to.equal('greeting')
        expect(resource.parent).to.equal('tenant')
        expect(fn(greetings, 'findGreetings').decorators).to.not.exist
    })

    for (const [refused, declarations, reason] of [
        ['a service marked @AuthzUnchecked beside @AuthzResource', ["@AuthzUnchecked\n@AuthzResource('greeting')", ''], 'mark the functions instead'],
        ['a check on a function of a service marked @AuthzUnchecked', ['@AuthzUnchecked', "@AuthzCheck({permission: 'can_greet'})"], 'marked @AuthzUnchecked as a whole'],
        ['a check on a function of a service declaring no resource', ['', "@AuthzCheck({permission: 'can_greet'})"], 'declares no @AuthzResource for it to be made on'],
        ['a function marked @AuthzUnchecked beside its @AuthzCheck', ["@AuthzResource('greeting')", "@AuthzUnchecked\n    @AuthzCheck({permission: 'can_greet'})"], 'an unchecked function has no check'],
        ['an @AuthzResource naming its type in an array', ["@AuthzResource(['greeting'] as any)", ''], 'takes the resource type or an object literal'],
        ['an @AuthzResource role declaring no id', ["@AuthzResource({resourceType: 'greeting', roles: [{permissions: ['can_greet']}] as any})", ''], 'must declare its id'],
        ['an @AuthzCheck declaring a string', ["@AuthzResource('greeting')", "@AuthzCheck('can_greet' as any)"], 'takes an object literal'],
        ['an @AuthzCheck declaring a shorthand property', ["@AuthzResource('greeting')", '@AuthzCheck({permission})'], 'Unsupported object member: permission'],
        ['an @AuthzResource spreading another declaration', ["@AuthzResource({...declared, resourceType: 'greeting'})", ''], 'Unsupported object member: ...declared']
    ] as const) {
        it(`refuses ${refused}`, async () => {
            writeService(`import {AuthzCheck, AuthzResource, AuthzUnchecked, Publish} from '@kinotic-ai/core'

@Publish('com.acme.greetings')
${declarations[0]}
export class GreetingService {
    ${declarations[1]}
    greet(name: string): Promise<string> {
        return Promise.resolve(name)
    }
}
`)

            expect(await generateError()).to.contain('com.acme.greetings.GreetingService').and.to.contain(reason)
        })
    }

    // A service of a type under the given parent, whose one function takes the given parameters
    function memoSource(parent: string, parameters: string, decorator = ''): string {
        return `import {AuthzCheck, AuthzResource, AuthzUnchecked, Context, Publish, type ServiceContext} from '@kinotic-ai/core'

export class Memo {
    id: string = ''
    tenantId: string = ''
}

@Publish('com.acme.memos')
@AuthzResource({resourceType: 'memo', parent: ${parent}})
export class MemoService {
    ${decorator}
    save(${parameters}): Promise<void> {
        return Promise.resolve()
    }
}
`
    }

    it('refuses a function given the tenant to act in when it is checked in the caller\'s own', async () => {
        for (const [parameters, decorator] of [['id: string, tenantId: string', ''],
                                               ['tenantId: string[]', ''],
                                               ['tenantId?: string', ''],
                                               ['customerId: string', `@AuthzCheck({resourceType: 'tenant', resourceId: '{customerId}'})`],
                                               ['filter: {customer: string}', `@AuthzCheck({resourceType: 'tenant', resourceId: '{filter.customer}'})`]]) {
            writeService(memoSource(`'tenant'`, parameters, decorator))
            expect(await generateError(true), parameters).to.contain(`save on com.acme.memos.MemoService takes a tenant, but 'memo'`)
            // sync asks before it writes the project's entities to the server
            expect(() => new ServiceDefinitionGenerationService(projectConfig.applicationId, new ConsoleLogger(), true).checkAuthz(projectConfig))
                .to.throw('takes a tenant')
            const warned: string[] = []
            await generate(warned)
            expect(warned.some(warning => warning.includes('takes a tenant')), 'a warning').to.equal(true)
        }
        writeService(memoSource(`'application'`, 'entityDefinitionId: string, tenantId: string', `@AuthzCheck({resourceType: 'entity_definition'})`))
        expect(await generateError(true)).to.contain(`takes a tenant, but 'entity_definition'`)
    })

    it('takes a tenant for a type of the application, for an unchecked function and in an object', async () => {
        for (const source of [memoSource(`'application'`, 'id: string, tenantId: string'),
                              memoSource(`'application'`, 'tenantId: string[]'),
                              memoSource(`'tenant'`, 'memo: Memo'),
                              memoSource(`'tenant'`, 'id: string, tenantId: string', '@AuthzUnchecked'),
                              memoSource(`'tenant'`, 'id: string, tenantId: ServiceContext', '@Context()'),
                              memoSource(`'tenant'`, 'id: string', `@AuthzCheck({resourceType: 'tenant', resourceId: '{@tenantId}'})`),
                              // another project may declare what these are inside, which the server knows
                              memoSource(`'store'`, 'id: string, tenantId: string'),
                              memoSource('null', 'id: string, tenantId: string')]) {
            writeService(source)
            expect(await generateError(true), source).to.equal('')
        }
    })

    it('follows a type through the types containing it to the tenant', async () => {
        const store = (parent: string) => `import {AuthzResource, Publish} from '@kinotic-ai/core'

@Publish('com.acme.memos')
@AuthzResource({resourceType: 'store', parent: '${parent}'})
export class StoreService {
    findById(id: string): Promise<string> {
        return Promise.resolve(id)
    }
}
`
        writeService(memoSource(`'store'`, 'id: string, tenantId: string'))
        writeService(store('application'), 'StoreService.ts')
        expect(await generateError(true)).to.equal('')
        writeService(store('tenant'), 'StoreService.ts')
        expect(await generateError(true)).to.contain(`takes a tenant, but 'memo'`)
    })

    it('refuses services paths without a generated path', async () => {
        projectConfig.generatedPath = undefined

        let message = ''
        try {
            await generate()
        } catch (e) {
            message = (e as Error).message
        }
        expect(message).to.contain('generatedPath')
    })
})
