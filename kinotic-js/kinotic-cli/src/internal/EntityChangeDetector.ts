import fs from 'fs'
import {createHash} from 'node:crypto'
import path from 'path'
import {ts} from 'ts-morph'

/**
 * What an entity source file was generated from, and the repository classes of the entities it declares.
 */
export type SourceFingerprint = {
    value: string
    repositoryFiles: string[]
}

type SourceRecord = SourceFingerprint & {
    /**
     * A hash of what was last handed to the destination for each entity of the source file.
     */
    outputs: string[]
    /**
     * The schema and named query files generated for those entities.
     */
    generatedFiles: string[]
}

type FileInputs = {
    hash: string
    imports: string[]
    packages: string[]
}

/**
 * Detects the entity source files whose entities have to be generated again, by comparing a fingerprint of
 * everything an entity is generated from with the one recorded when it was last processed. The fingerprint
 * covers the content of the source file, of its repository classes and of every project file those import,
 * directly or through other files, together with the versions of the installed packages they import.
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
        this.recordFile = path.resolve('.kinotic/fingerprints', `${encodeURIComponent(destination)}.json`)
        this.recorded = this.readRecord()
        this.settings = JSON.stringify([settings, compilerOptions])
        this.compilerOptions = compilerOptions
        this.resolutionCache = ts.createModuleResolutionCache(process.cwd(), file => file, compilerOptions)
    }

    /**
     * Whether the entities of a source file have to be generated again: something they are generated from differs
     * from when they were last recorded, or a file generated for them is gone.
     */
    public hasChanged(sourceFile: string): boolean {
        const last = this.recorded.get(this.relative(sourceFile))
        return !last
            || !last.generatedFiles.every(file => fs.existsSync(file))
            || last.value !== this.fingerprint(sourceFile, last.repositoryFiles).value
    }

    /**
     * Fingerprints an entity source file as it is now. Files are read once, so take the fingerprints before
     * generation writes to the repository classes.
     * @param sourceFile absolute path of the source file
     * @param repositoryFiles the repository classes of the entities it declares, which need not exist
     */
    public fingerprint(sourceFile: string, repositoryFiles: string[]): SourceFingerprint {
        // A Set visits the files added while it is iterated, each once, so import cycles end
        const files = new Set([sourceFile, ...repositoryFiles.map(file => path.resolve(file))])
        const generatedFolders = repositoryFiles.map(file => path.resolve(path.dirname(file), 'generated'))
        const parts = new Set<string>()
        for (const file of files) {
            if (generatedFolders.includes(path.dirname(file))) {
                // a base repository class is generated from the other files, so all that counts is that it is there
                parts.add(this.relative(file))
            } else {
                const {hash, imports, packages} = this.readInputs(file)
                parts.add(`${this.relative(file)}:${hash}`)
                packages.forEach(name => parts.add(name))
                imports.forEach(imported => files.add(imported))
            }
        }
        return {
            value: hashOf([this.settings, ...[...parts].sort()].join('\n')),
            repositoryFiles: repositoryFiles.map(file => this.relative(file))
        }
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
     * Records that the entities of a source file were processed as of the given fingerprint, with these outputs
     * and generated files.
     */
    public record(sourceFile: string, fingerprint: SourceFingerprint, outputs: string[], generatedFiles: string[]): void {
        this.recorded.set(this.relative(sourceFile), {
            ...fingerprint,
            outputs,
            generatedFiles: generatedFiles.map(file => this.relative(file))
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

    private readInputs(file: string): FileInputs {
        let ret = this.inputs.get(file)
        if (!ret) {
            const source = ts.sys.readFile(file)
            ret = {hash: source === undefined ? 'missing' : hashOf(source), imports: [], packages: []}
            for (const {fileName} of ts.preProcessFile(source ?? '').importedFiles) {
                const {resolvedModule} = ts.resolveModuleName(fileName, file, this.compilerOptions, ts.sys, this.resolutionCache)
                if (resolvedModule) {
                    // A workspace package is a symlink in node_modules, so its real path tells it from an installed one
                    const importedFile = fs.realpathSync(resolvedModule.resolvedFileName)
                    if (!importedFile.split(path.sep).includes('node_modules')) {
                        ret.imports.push(importedFile)
                    } else if (resolvedModule.packageId) {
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
