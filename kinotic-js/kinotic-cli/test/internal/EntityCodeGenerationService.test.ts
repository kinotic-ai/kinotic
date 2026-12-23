import {expect} from 'chai'
import {execFileSync} from 'node:child_process'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {KinoticProjectConfig} from '@kinotic-ai/app-api'
import {EntityCodeGenerationService} from '../../src/internal/EntityCodeGenerationService.js'
import {ConsoleLogger} from '../../src/internal/Logger.js'

const ENTITY_SOURCE = `import {Entity, Id} from '@kinotic-ai/persistence'

@Entity()
export class Todo {
    @Id()
    public id!: string
    public title!: string
}
`

const REPOSITORY_WITH_QUERY = `import {type IEntitiesRepository, Query} from '@kinotic-ai/persistence'
import {Todo} from '../model/Todo.js'
import {BaseTodoRepository} from './generated/BaseTodoRepository.js'

export class TodoRepository extends BaseTodoRepository {

  constructor(entitiesRepository?: IEntitiesRepository) {
    super(false, entitiesRepository)
  }

  @Query('SELECT * FROM todo WHERE title = :title')
  public async findByTitle(title: string): Promise<Todo[]> {
    throw new Error('not implemented')
  }

}
`

const TENANT_ENTITY_SOURCE = `import {Entity, Id, MultiTenancyType, TenantId} from '@kinotic-ai/persistence'

@Entity(MultiTenancyType.SHARED)
export class Todo {
    @Id()
    public id!: string
    public title!: string
    @TenantId
    public tenantId!: string
}
`

const ADMIN_REPOSITORY_WITH_TENANT_SELECTION = `import {type IAdminEntitiesRepository, Query, type TenantSelection} from '@kinotic-ai/persistence'
import {BaseTodoAdminRepository} from './generated/BaseTodoAdminRepository.js'

export class TodoAdminRepository extends BaseTodoAdminRepository {

  constructor(adminEntitiesRepository?: IAdminEntitiesRepository) {
    super(adminEntitiesRepository)
  }

  @Query('SELECT COUNT(title) AS count FROM todo WHERE title = :title')
  public async countByTitle(title: string, tenantSelection: TenantSelection): Promise<number> {
    throw new Error('not implemented')
  }

}
`

const ADMIN_REPOSITORY_WITHOUT_TENANT_SELECTION = ADMIN_REPOSITORY_WITH_TENANT_SELECTION
    .replace('title: string, tenantSelection: TenantSelection', 'title: string')

const REPOSITORY_WITH_TENANT_SELECTION = `import {type IEntitiesRepository, Query, type TenantSelection} from '@kinotic-ai/persistence'
import {BaseTodoRepository} from './generated/BaseTodoRepository.js'

export class TodoRepository extends BaseTodoRepository {

  constructor(entitiesRepository?: IEntitiesRepository) {
    super(false, entitiesRepository)
  }

  @Query('SELECT COUNT(title) AS count FROM todo WHERE title = :title')
  public async countByTitle(title: string, tenantSelection: TenantSelection): Promise<number> {
    throw new Error('not implemented')
  }

}
`

const REPOSITORY_WITHOUT_QUERY = `import {type IEntitiesRepository} from '@kinotic-ai/persistence'
import {BaseTodoRepository} from './generated/BaseTodoRepository.js'

export class TodoRepository extends BaseTodoRepository {

  constructor(entitiesRepository?: IEntitiesRepository) {
    super(false, entitiesRepository)
  }

}
`

const DATE_TIME_ENTITY_SOURCE = `import {DateTime, Entity, Id} from '@kinotic-ai/persistence'

export class Step {
    @DateTime
    public at!: string
}

@Entity()
export class Todo {
    @Id()
    public id!: string
    @DateTime
    public due!: string
    @DateTime
    public completed: string | null = null
    @DateTime
    public reminded?: string
    @DateTime
    public reminders: string[] = []
    @DateTime
    public holidays: readonly string[] = []
    public steps: Step[] = []
}
`

const DATE_TIME_ON_NUMBER_ENTITY_SOURCE = DATE_TIME_ENTITY_SOURCE.replace('public due!: string', 'public due!: number')

const DATE_TYPED_ENTITY_SOURCE = ENTITY_SOURCE.replace('public title!: string', 'public due: Date | null = null')

describe('EntityCodeGenerationService', () => {

    const projectConfig = new KinoticProjectConfig()
    let projectDir: string
    let originalCwd: string
    let logged: string[]

    // The service resolves the entities path, the tsconfig and .config against the working
    // directory, so each test runs from inside a throwaway project rather than the repo.
    beforeEach(() => {
        originalCwd = process.cwd()
        projectDir = fs.mkdtempSync(path.join(os.tmpdir(), 'kinotic-gen-'))

        fs.mkdirSync(path.join(projectDir, 'src/model'), {recursive: true})
        fs.mkdirSync(path.join(projectDir, 'src/repository'), {recursive: true})
        fs.writeFileSync(path.join(projectDir, 'src/model/Todo.ts'), ENTITY_SOURCE)
        // Parameter types such as TenantSelection are recognized through the installed @kinotic-ai/persistence
        fs.symlinkSync(fileURLToPath(new URL('../../node_modules', import.meta.url)), path.join(projectDir, 'node_modules'))
        // No "files"/"include" on purpose: generation reads compilerOptions from the
        // tsconfig but must discover entities from entitiesPaths alone.
        // strict keeps nullable property types as unions, as they are in a real project.
        fs.writeFileSync(path.join(projectDir, 'tsconfig.json'), JSON.stringify({
            compilerOptions: {
                target: 'esnext',
                module: 'ES2020',
                moduleResolution: 'bundler',
                experimentalDecorators: true,
                skipLibCheck: true,
                strict: true
            },
            files: []
        }))
        logged = []

        projectConfig.applicationId = 'my.app'
        projectConfig.organizationId = 'acme'
        projectConfig.validate = false
        projectConfig.fileExtensionForImports = '.js'
        projectConfig.entitiesPaths = [{
            path: 'src/model',
            repositoryPath: 'src/repository',
            mirrorFolderStructure: false
        }]

        process.chdir(projectDir)
    })

    afterEach(() => {
        process.chdir(originalCwd)
        fs.rmSync(projectDir, {recursive: true, force: true})
    })

    // A fresh service per call, matching the one-generation-per-process lifecycle of `kinotic gen`.
    async function generate(force: boolean = true, onEntity?: (name: string, queries: string[]) => void): Promise<void> {
        // Conversion errors are reported through the logger, so the tests read them from there
        const logger = new ConsoleLogger()
        logger.log = (message?: string) => {
            logged.push(message ?? '')
        }
        const service = new EntityCodeGenerationService(projectConfig.applicationId,
                                                        projectConfig.fileExtensionForImports,
                                                        logger)
        await service.generateAllEntities(projectConfig,
                                          false,
                                          onEntity && (async (entityInfo, services) => {
                                              onEntity(entityInfo.entity.name,
                                                       services.flatMap(s => s.namedQueries.map(q => JSON.stringify(q))))
                                          }),
                                          force)
    }

    // Generates the way a deployment's sync does, and returns the named queries of each entity it handed over
    async function generateIncrementally(): Promise<Record<string, string>> {
        const ret: Record<string, string> = {}
        await generate(false, (name, queries) => {
            ret[name] = queries.join('\n')
        })
        return ret
    }

    function git(...args: string[]): void {
        execFileSync('git', ['-c', 'user.name=test', '-c', 'user.email=test@example.com', '-c', 'commit.gpgsign=false', ...args],
                     {cwd: projectDir, stdio: 'pipe'})
    }

    function initGit(): void {
        fs.writeFileSync(path.join(projectDir, '.gitignore'), 'node_modules\n.kinotic\n')
        git('init', '-q')
    }

    function commitAll(): void {
        git('add', '-A')
        git('commit', '-q', '-m', 'change')
    }

    async function generateError(): Promise<string | null> {
        let ret: string | null = null
        try {
            await generate()
        } catch (e) {
            ret = (e as Error).message
        }
        return ret
    }

    function readIfExists(...segments: string[]): string | null {
        const file = path.join(projectDir, ...segments)
        return fs.existsSync(file) ? fs.readFileSync(file, 'utf8') : null
    }

    it('writes the entity C3Type json and the Repository classes without verbose', async () => {
        await generate()

        // The schemas are consumed server-side from the committed repository, so
        // generate must never leave a gitignore that hides them.
        expect(readIfExists('.config/c3/.gitignore'), 'c3 self-ignore').to.be.null

        const entityJson = readIfExists('.config/c3/entities/my.app.Todo.json')
        expect(entityJson, 'entity C3Type json').to.not.be.null

        const entity = JSON.parse(entityJson as string)
        expect(entity.name).to.equal('Todo')
        expect(entity.namespace).to.equal('my.app')
        expect(entity.properties.map((p: {name: string}) => p.name)).to.have.members(['id', 'title'])

        expect(readIfExists('src/repository/TodoRepository.ts'), 'Repository').to.not.be.null
        expect(readIfExists('src/repository/generated/BaseTodoRepository.ts'), 'Base Repository').to.not.be.null
    })

    it('discovers entities in nested folders and mirrors the folder structure', async () => {
        fs.mkdirSync(path.join(projectDir, 'src/model/billing'), {recursive: true})
        fs.writeFileSync(path.join(projectDir, 'src/model/billing/Invoice.ts'), ENTITY_SOURCE.replace(/Todo/g, 'Invoice'))
        projectConfig.entitiesPaths = [{
            path: 'src/model',
            repositoryPath: 'src/repository',
            mirrorFolderStructure: true
        }]

        await generate()

        expect(readIfExists('.config/c3/entities/my.app.Invoice.json'), 'nested entity C3Type json').to.not.be.null
        expect(readIfExists('src/repository/billing/InvoiceRepository.ts'), 'nested Repository').to.not.be.null
        expect(readIfExists('src/repository/billing/generated/BaseInvoiceRepository.ts'), 'nested Base Repository').to.not.be.null
    })

    it('writes the named queries json and removes it once the last query is deleted', async () => {
        // The first run generates the Repository the developer then declares queries on.
        await generate()

        fs.writeFileSync(path.join(projectDir, 'src/repository/TodoRepository.ts'), REPOSITORY_WITH_QUERY)
        await generate()

        const queriesJson = readIfExists('.config/c3/queries/TodoRepository.json')
        expect(queriesJson, 'named queries json').to.not.be.null

        const queries = JSON.parse(queriesJson as string)
        expect(queries.entityServiceName).to.equal('TodoRepository')
        expect(queries.namedQueries.map((q: {name: string}) => q.name)).to.deep.equal(['findByTitle'])

        fs.writeFileSync(path.join(projectDir, 'src/repository/TodoRepository.ts'), REPOSITORY_WITHOUT_QUERY)
        await generate()

        expect(readIfExists('.config/c3/queries/TodoRepository.json'), 'named queries json').to.be.null
    })

    for (const mirrorFolderStructure of [false, true]) {
        it(`generates only the entity whose named query changed, with mirrorFolderStructure ${mirrorFolderStructure}`, async () => {
            const folder = mirrorFolderStructure ? 'tasks/' : ''
            const model = path.join(projectDir, 'src/model')
            const repositorySource = mirrorFolderStructure
                ? REPOSITORY_WITH_QUERY.replace('../model/Todo.js', '../../model/tasks/Todo.js')
                : REPOSITORY_WITH_QUERY
            const repositoryFile = path.join(projectDir, `src/repository/${folder}TodoRepository.ts`)
            const adminRepositoryFile = path.join(projectDir, `src/repository/${folder}TodoAdminRepository.ts`)
            fs.rmSync(path.join(model, 'Todo.ts'))
            fs.mkdirSync(path.join(model, folder), {recursive: true})
            fs.writeFileSync(path.join(model, folder, 'Todo.ts'), TENANT_ENTITY_SOURCE)
            fs.writeFileSync(path.join(model, 'Invoice.ts'), ENTITY_SOURCE.replace(/Todo/g, 'Invoice'))
            projectConfig.entitiesPaths = [{path: 'src/model', repositoryPath: 'src/repository', mirrorFolderStructure}]
            initGit()
            await generate()
            fs.writeFileSync(repositoryFile, repositorySource)
            fs.writeFileSync(adminRepositoryFile, ADMIN_REPOSITORY_WITH_TENANT_SELECTION)
            await generate()
            commitAll()

            // nothing was handed over yet, so every entity is, and the commit is recorded
            expect(await generateIncrementally()).to.have.all.keys('Todo', 'Invoice')
            expect(await generateIncrementally(), 'nothing changed').to.deep.equal({})

            fs.writeFileSync(repositoryFile, repositorySource.replace('title = :title', 'title = :title LIMIT 5'))
            commitAll()
            const afterQuery = await generateIncrementally()
            expect(afterQuery).to.have.all.keys('Todo')
            expect(afterQuery.Todo).to.contain('LIMIT 5')
            expect(fs.readFileSync(repositoryFile, 'utf8')).to.contain(`return this.namedQuery('findByTitle', parameters)`)

            // the body generation wrote is part of the commit, and the next generation settles
            commitAll()
            await generateIncrementally()
            expect(await generateIncrementally(), 'nothing changed since').to.deep.equal({})

            fs.writeFileSync(adminRepositoryFile, ADMIN_REPOSITORY_WITH_TENANT_SELECTION.replace('title = :title', 'title <> :title'))
            commitAll()
            const afterAdminQuery = await generateIncrementally()
            expect(afterAdminQuery).to.have.all.keys('Todo')
            expect(afterAdminQuery.Todo).to.contain('title <> :title').and.to.contain('LIMIT 5')
        })
    }

    it('generates only the entities that import a changed file, directly or through other files', async () => {
        function write(file: string, source: string): void {
            fs.mkdirSync(path.dirname(path.join(projectDir, file)), {recursive: true})
            fs.writeFileSync(path.join(projectDir, file), source)
        }

        // Todo -> Step -> Actor <-> Team, with Actor and Team outside the entities path; its query returns TodoCount
        write('src/model/Todo.ts', `import {Step} from './Step.js'\n`
            + ENTITY_SOURCE.replace('public title!: string', 'public title!: string\n    public step!: Step'))
        write('src/model/Step.ts', `import type {Actor} from '../shared/Actor.js'\nexport class Step { public by!: Actor }\n`)
        write('src/shared/Actor.ts', `import {LEAD} from './Team.js'\nexport class Actor { public name: string = LEAD }\n`)
        write('src/shared/Team.ts', `import type {Actor} from './Actor.js'\nexport const LEAD = 'lead'\nexport type Team = Actor[]\n`)
        write('src/shared/TodoCount.ts', 'export interface TodoCount { count: number }\n')
        write('src/shared/Unused.ts', 'export const UNUSED = 1\n')
        write('src/model/Invoice.ts', ENTITY_SOURCE.replace(/Todo/g, 'Invoice'))
        write('src/repository/TodoRepository.ts', `import type {TodoCount} from '../shared/TodoCount.js'\n`
            + REPOSITORY_WITH_QUERY.replace('Promise<Todo[]>', 'Promise<TodoCount[]>'))
        initGit()
        await generate()
        commitAll()
        await generateIncrementally()
        expect(await generateIncrementally(), 'nothing changed').to.deep.equal({})

        write('src/shared/Actor.ts', `import {LEAD} from './Team.js'\nexport class Actor { public name: string = LEAD; public email!: string }\n`)
        commitAll()
        expect(await generateIncrementally(), 'nested type changed').to.have.all.keys('Todo')
        expect(readIfExists('.config/c3/entities/my.app.Todo.json')).to.contain('"email"')
        commitAll()
        await generateIncrementally()

        write('src/shared/TodoCount.ts', 'export interface TodoCount { count: number, title: string }\n')
        commitAll()
        const afterRowType = await generateIncrementally()
        expect(afterRowType, 'row type of a query changed').to.have.all.keys('Todo')
        expect(afterRowType.Todo).to.match(/"returnType".*"count".*"title"/)
        commitAll()
        await generateIncrementally()

        write('src/shared/Unused.ts', 'export const UNUSED = 2\n')
        commitAll()
        expect(await generateIncrementally(), 'a file no entity imports changed').to.deep.equal({})
    })

    it('hands over a change that a run without a processor generated first', async () => {
        initGit()
        commitAll()
        await generateIncrementally()

        fs.writeFileSync(path.join(projectDir, 'src/model/Todo.ts'), ENTITY_SOURCE.replace('title', 'subject'))
        commitAll()
        await generate(false)
        commitAll()

        expect(await generateIncrementally()).to.have.all.keys('Todo')
    })

    for (const preserveSymlinks of [false, true]) {
        it(`follows a workspace package of a project below the repository root, with preserveSymlinks ${preserveSymlinks}`, async () => {
            const appDir = path.join(projectDir, 'packages/app')
            const sharedDir = path.join(projectDir, 'packages/shared')
            fs.mkdirSync(path.join(appDir, 'src/model'), {recursive: true})
            fs.mkdirSync(path.join(appDir, 'node_modules/@acme'), {recursive: true})
            fs.mkdirSync(sharedDir)
            const tsconfig = JSON.parse(fs.readFileSync(path.join(projectDir, 'tsconfig.json'), 'utf8'))
            tsconfig.compilerOptions.preserveSymlinks = preserveSymlinks
            fs.writeFileSync(path.join(appDir, 'tsconfig.json'), JSON.stringify(tsconfig))
            fs.writeFileSync(path.join(sharedDir, 'package.json'), JSON.stringify({name: '@acme/shared', exports: {'.': './index.ts'}}))
            fs.writeFileSync(path.join(sharedDir, 'index.ts'), `export * from './Step.js'\n`)
            fs.writeFileSync(path.join(sharedDir, 'Step.ts'), 'export class Step { public at!: string }\n')
            fs.symlinkSync(sharedDir, path.join(appDir, 'node_modules/@acme/shared'))
            fs.writeFileSync(path.join(appDir, 'src/model/Todo.ts'), `import {Step} from '@acme/shared'\n`
                + ENTITY_SOURCE.replace('public title!: string', 'public step!: Step'))
            fs.writeFileSync(path.join(appDir, 'src/model/Invoice.ts'), ENTITY_SOURCE.replace(/Todo/g, 'Invoice'))
            initGit()
            process.chdir(appDir)
            await generateIncrementally()
            commitAll()
            await generateIncrementally()
            expect(await generateIncrementally(), 'nothing changed').to.deep.equal({})

            fs.writeFileSync(path.join(sharedDir, 'Step.ts'), 'export class Step { public at!: string; public by!: string }\n')
            commitAll()

            expect(await generateIncrementally()).to.have.all.keys('Todo')
        })
    }

    it('passes an AdminRepository query tenant selection as the namedQuery argument', async () => {
        fs.writeFileSync(path.join(projectDir, 'src/model/Todo.ts'), TENANT_ENTITY_SOURCE)
        await generate()

        fs.writeFileSync(path.join(projectDir, 'src/repository/TodoAdminRepository.ts'), ADMIN_REPOSITORY_WITH_TENANT_SELECTION)
        await generate()

        const repository = readIfExists('src/repository/TodoAdminRepository.ts') as string
        expect(repository).to.contain(`{key: 'title', value: title}`)
        expect(repository).to.not.contain(`{key: 'tenantSelection'`)
        expect(repository).to.contain(`return this.namedQuery('countByTitle', parameters, tenantSelection)`)

        const queries = JSON.parse(readIfExists('.config/c3/queries/TodoAdminRepository.json') as string)
        expect(queries.namedQueries[0].parameters.map((p: {name: string}) => p.name)).to.deep.equal(['title', 'tenantSelection'])
    })

    it('fails an AdminRepository query without a tenant selection', async () => {
        fs.writeFileSync(path.join(projectDir, 'src/model/Todo.ts'), TENANT_ENTITY_SOURCE)
        await generate()

        fs.writeFileSync(path.join(projectDir, 'src/repository/TodoAdminRepository.ts'), ADMIN_REPOSITORY_WITHOUT_TENANT_SELECTION)

        expect(await generateError()).to.equal('TodoAdminRepository.countByTitle must declare a TenantSelection parameter')
    })

    it('fails a Repository query with a tenant selection', async () => {
        fs.writeFileSync(path.join(projectDir, 'src/model/Todo.ts'), TENANT_ENTITY_SOURCE)
        await generate()

        fs.writeFileSync(path.join(projectDir, 'src/repository/TodoRepository.ts'), REPOSITORY_WITH_TENANT_SELECTION)

        expect(await generateError())
            .to.equal('TodoRepository.countByTitle cannot declare a TenantSelection parameter, declare the query on the AdminRepository')
    })

    it('maps @DateTime string properties to date, in arrays and nested objects too', async () => {
        fs.writeFileSync(path.join(projectDir, 'src/model/Todo.ts'), DATE_TIME_ENTITY_SOURCE)
        await generate()

        const entity = JSON.parse(readIfExists('.config/c3/entities/my.app.Todo.json') as string)
        const types = Object.fromEntries(entity.properties.map((p: {name: string, type: unknown}) => [p.name, p.type]))
        expect(types.due).to.deep.equal({type: 'date'})
        expect(types.completed).to.deep.equal({type: 'date'})
        expect(types.reminded).to.deep.equal({type: 'date'})
        expect(types.reminders).to.deep.equal({type: 'array', contains: {type: 'date'}})
        expect(types.holidays).to.deep.equal({type: 'array', contains: {type: 'date'}})
        expect(types.steps.contains.properties).to.deep.equal([{name: 'at', type: {type: 'date'}}])
    })

    it('fails a property typed Date and logs how to declare it', async () => {
        fs.writeFileSync(path.join(projectDir, 'src/model/Todo.ts'), DATE_TYPED_ENTITY_SOURCE)

        expect(await generateError()).to.equal('Could not convert Todo to a C3Type')
        expect(logged.join('\n')).to.contain('The Date type is not supported')
                                 .and.to.contain('decorated with @DateTime')
                                 .and.to.contain('JsonPath: due')
    })

    it('fails @DateTime on a property that is not a string', async () => {
        fs.writeFileSync(path.join(projectDir, 'src/model/Todo.ts'), DATE_TIME_ON_NUMBER_ENTITY_SOURCE)

        expect(await generateError()).to.equal('Could not convert Todo to a C3Type')
        expect(logged.join('\n')).to.contain('@DateTime requires a string or string array property, but due is number')
    })

})
