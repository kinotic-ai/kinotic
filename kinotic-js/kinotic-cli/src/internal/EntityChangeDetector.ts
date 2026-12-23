import fs from 'fs'
import {createHash} from 'node:crypto'
import path from 'path'
import {ts} from 'ts-morph'

type SourceRecord = {
    fingerprint: string
    /**
     * The files generated for the entities of the source file.
     */
    generatedFiles: string[]
    /**
     * A hash of what was last handed to the destination for each entity of the source file.
     */
    outputs: string[]
}

type FileInputs = {
    /**
     * The path and content hash of a project file, null for a file of an installed package.
     */
    content: string | null
    imports: string[]
    packages: string[]
}

/**
 * Detects the entity source files whose entities have to be generated again, by comparing a fingerprint with the
 * one recorded when they were last processed. The fingerprint covers the content of the source file, of the files
 * generated for its entities, the repository classes among them, and of every project file those import, directly
 * or through other files, together with the versions of the installed packages they reach.
 */
export class EntityChangeDetector {

    private readonly recordFile: string
    private readonly recorded: Map<string, SourceRecord>
    private readonly settings: string
    private readonly compilerOptions: ts.CompilerOptions
    private readonly resolutionCache: ts.ModuleResolutionCache
    // By absolute path, since entities share most of what they import
    private readonly inputs = new Map<string, FileInputs>()

    /**
     * @param destination where the processed entities go; each destination has its own record
     * @param settings everything besides the project's files that decides what is generated
     * @param compilerOptions the options imports are resolved with
     */
    constructor(destination: string, settings: object, compilerOptions: ts.CompilerOptions) {
        this.recordFile = path.resolve('.kinotic/fingerprints', `${hashOf(destination)}.json`)
        this.recorded = this.readRecord()
        this.settings = JSON.stringify([settings, compilerOptions])
        this.compilerOptions = compilerOptions
        this.resolutionCache = ts.createModuleResolutionCache(process.cwd(), file => file, compilerOptions)
    }

    /**
     * Whether the entities of a source file have to be generated again: something they are generated from, or a file
     * generated for them, differs from when they were last recorded.
     * @param sourceFile absolute path of the source file
     */
    public hasChanged(sourceFile: string): boolean {
        const last = this.recorded.get(this.relative(sourceFile))
        // Computed without a record too: it reads the sources, so an edit made while they are processed is left to the next run
        const fingerprint = this.fingerprint(sourceFile, last?.generatedFiles ?? [])
        return last?.fingerprint !== fingerprint
    }

    /**
     * Drops the record of a source file, so its entities are processed again unless they are recorded anew.
     * @return the outputs that were recorded
     */
    public forget(sourceFile: string): string[] {
        const key = this.relative(sourceFile)
        const ret = this.recorded.get(key)?.outputs ?? []
        this.recorded.delete(key)
        return ret
    }

    /**
     * Drops the record of every source file.
     */
    public forgetAll(): void {
        this.recorded.clear()
    }

    /**
     * Records that the entities of a source file were processed.
     * @param sourceFile absolute path of the source file
     * @param generatedFiles the files generated for its entities, as they are now
     * @param outputs a hash of each entity handed to the destination
     */
    public record(sourceFile: string, generatedFiles: string[], outputs: string[]): void {
        generatedFiles.forEach(file => this.inputs.delete(path.resolve(file)))
        this.recorded.set(this.relative(sourceFile), {
            fingerprint: this.fingerprint(sourceFile, generatedFiles),
            generatedFiles: generatedFiles.map(file => this.relative(file)),
            outputs
        })
    }

    /**
     * Writes the record for the next run to compare with.
     */
    public save(): void {
        const existing = [...this.recorded].filter(([sourceFile]) => fs.existsSync(sourceFile))
        fs.mkdirSync(path.dirname(this.recordFile), {recursive: true})
        fs.writeFileSync(this.recordFile, JSON.stringify(Object.fromEntries(existing), null, 2))
    }

    private readRecord(): Map<string, SourceRecord> {
        let ret = new Map<string, SourceRecord>()
        if (fs.existsSync(this.recordFile)) {
            try {
                ret = new Map(Object.entries(JSON.parse(fs.readFileSync(this.recordFile, 'utf8'))))
            } catch {
                // a run killed while writing leaves a truncated record, and without one everything is processed
            }
        }
        return ret
    }

    private fingerprint(sourceFile: string, generatedFiles: string[]): string {
        // A Set visits the files added while it is iterated, each once, so import cycles end
        const files = new Set([sourceFile, ...generatedFiles.map(file => path.resolve(file))])
        const parts = new Set<string>()
        for (const file of files) {
            const {content, imports, packages} = this.readInputs(file)
            if (content) {
                parts.add(content)
            }
            packages.forEach(name => parts.add(name))
            imports.forEach(imported => files.add(imported))
        }
        return hashOf([this.settings, ...[...parts].sort()].join('\n'))
    }

    private readInputs(file: string): FileInputs {
        let ret = this.inputs.get(file)
        if (!ret) {
            const source = ts.sys.readFile(file)
            // the version of an installed package stands for the content of its files
            const installed = file.split(path.sep).includes('node_modules')
            ret = {
                content: installed ? null : `${this.relative(file)}:${source === undefined ? 'missing' : hashOf(source)}`,
                imports: [],
                packages: []
            }
            for (const {fileName} of ts.preProcessFile(source ?? '').importedFiles) {
                const {resolvedModule} = ts.resolveModuleName(fileName, file, this.compilerOptions, ts.sys, this.resolutionCache)
                if (resolvedModule) {
                    // A workspace package is a symlink in node_modules, so its real path tells it from an installed one
                    ret.imports.push(fs.realpathSync(resolvedModule.resolvedFileName))
                    if (resolvedModule.packageId) {
                        ret.packages.push(`${resolvedModule.packageId.name}@${resolvedModule.packageId.version}`)
                    }
                }
            }
            this.inputs.set(file, ret)
        }
        return ret
    }

    private relative(file: string): string {
        return path.relative(process.cwd(), file)
    }
}

export function hashOf(content: string): string {
    return createHash('sha256').update(content).digest('hex')
}
