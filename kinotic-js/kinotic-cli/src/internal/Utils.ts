import {C3Type, FunctionDefinition, ObjectC3Type} from '@kinotic-ai/idl'
import fs from 'fs'
import fsPromises from 'fs/promises'
import path from 'path'
import {IndentationText, Node, Project} from 'ts-morph'
import {createConversionContext} from './converter/IConversionContext'
import {TypescriptConversionState} from './converter/typescript/TypescriptConversionState'
import {TypescriptConverterStrategy} from './converter/typescript/TypescriptConverterStrategy'
import {Logger} from './Logger'
import {resolveKinoticConfigDir} from './state/KinoticProjectConfigUtil'

export type GeneratedServiceInfo = {
    entityServiceName: string
    namedQueries: FunctionDefinition[]
}

function isEmpty(value: any): boolean {
    if (value === null || value === undefined) {
        return true;
    }

    if (Array.isArray(value)) {
        return value.every(isEmpty);
    }
    else if (typeof (value) === 'object') {
        return Object.values(value).every(isEmpty);
    }

    return false;
}

export function jsonStringifyReplacer(key: any, value: any) {
    return isEmpty(value)
           ? undefined
           : value;
}

export type EntityInfo = {
    exportedFromFile: string,
    defaultExport: boolean,
    entity: ObjectC3Type
    multiTenantSelectionEnabled: boolean
}

export type ConversionConfiguration = {
    application: string,
    entitiesPath: string,
    verbose: boolean,
    logger: Logger,
}

function getEntityDecoratorIfExists(node: Node){
    if(Node.isClassDeclaration(node)){
        return node.getDecorator('Entity')
    }
}

export function pathToTsGlobPath(path: string): string{
    // Recursive so nested entity folders (mirrorFolderStructure) are found without
    // relying on the tsconfig include globs.
    return path.endsWith('.ts') ? path : (path.endsWith('/') ? path + '**/*.ts' : path + '/**/*.ts')
}

export function createTsMorphProject(): Project {
    const tsConfigFilePath = path.resolve('tsconfig.json')
    if(!fs.existsSync(tsConfigFilePath)){
        throw new Error(`No tsconfig.json found in working directory: ${process.cwd()}`)
    }
    // The tsconfig supplies compilerOptions only. Source files are added explicitly
    // from the configured entitiesPaths, and the TypeScript program pulls in their
    // transitive imports on its own — so generation cost scales with the number of
    // entities, not with how much other code the tsconfig includes.
    return new Project({
       tsConfigFilePath: tsConfigFilePath,
       skipAddingFilesFromTsConfig: true,
       manipulationSettings: {
           indentationText: IndentationText.TwoSpaces
       }
    })
}

/**
 * Converts the entities the given source files export. An entity a file re-exports from another file of the
 * configured path belongs to that other file.
 * @param config the conversion configuration
 * @param sourceFiles absolute paths of the source files, within the configured path
 * @return the entities of each source file, in an entry of its own even when it exports none
 */
export function convertAllEntities(config: ConversionConfiguration,
                                   sourceFiles: string[]): Map<string, EntityInfo[]>{
    const ret = new Map<string, EntityInfo[]>(sourceFiles.map(file => [file, []]))

    const project = createTsMorphProject()

    if(config.verbose) {
        project.enableLogging(true)
    }
    // ts-morph names files with forward slashes on every platform, so its paths are resolved before they are compared
    let absEntitiesPath = path.resolve(config.entitiesPath)
    if(!absEntitiesPath.endsWith('.ts') && !absEntitiesPath.endsWith(path.sep)){
        absEntitiesPath = absEntitiesPath + path.sep
    }

    sourceFiles.forEach(file => project.addSourceFileAtPath(file))

    for (const sourceFile of project.getSourceFiles()) {

        const absSourcePath = path.resolve(sourceFile.getFilePath())

        // the project also holds the files the given ones import
        const entities = ret.get(absSourcePath)
        if(entities) {

            const conversionContext =
                      createConversionContext(new TypescriptConverterStrategy(new TypescriptConversionState(config.application),
                                                                              config.logger))

            const exportedDeclarations = sourceFile.getExportedDeclarations()
            exportedDeclarations.forEach((exportedDeclarationEntries, name) => {
                exportedDeclarationEntries.forEach((exportedDeclaration) => {
                    if (Node.isClassDeclaration(exportedDeclaration) || Node.isInterfaceDeclaration(exportedDeclaration)) {
                        const declaration = exportedDeclaration

                        // If the Entity is decorated with @Entity or has an EntityConfiguration we convert it
                        const decorator = getEntityDecoratorIfExists(exportedDeclaration)
                        const declaredIn = path.resolve(declaration.getSourceFile().getFilePath())
                        if (decorator && (declaredIn === absSourcePath || !declaredIn.startsWith(absEntitiesPath))) {

                            let c3Type: C3Type | null = null
                            try {
                                conversionContext.state().multiTenantSelectionEnabled = false
                                c3Type = conversionContext.convert(declaration.getType())
                            } catch (e) {
                            } // We ignore this error since the converter will print any errors

                            if (c3Type != null) {

                                if (c3Type instanceof ObjectC3Type) {

                                    entities.push({
                                                      exportedFromFile: declaration.getSourceFile().getFilePath(),
                                                      defaultExport: declaration.isDefaultExport(),
                                                      entity: c3Type,
                                                      multiTenantSelectionEnabled: conversionContext.state().multiTenantSelectionEnabled
                                                  })
                                } else {
                                    throw new Error(`Could not convert ${name} to a C3Type`)
                                }
                            } else {
                                throw new Error(`Could not convert ${name} to a C3Type`)
                            }
                        }
                    }
                })
            })
        }
    }
    return ret
}

/**
 * Will return the relative path from the 'from' path to the 'to' path
 * @param from path to start from
 * @param to path to end at
 * @param fileExtensionForImports this is the file extension to append to the end of the relative path
 */
export function getRelativeImportPath(from: string, to: string, fileExtensionForImports: string = '') {
    if(!from){
        throw new Error('from path is required')
    }
    if(!to){
        throw new Error('to path is required')
    }
    const fromDir = path.dirname(from);
    let relativePath = path.relative(fromDir, to)

    // Normalize path separators to forward slashes for import statements
    // This is required because import statements always use forward slashes,
    // even on Windows, but path.relative() returns platform-specific separators
    relativePath = relativePath.replace(/\\/g, '/')

    // Make sure path starts with './' or '../'
    if (!relativePath.startsWith('../') && !relativePath.startsWith('./')) {
        relativePath = `./${relativePath}`
    }

    // Remove '.ts' extension
    relativePath = relativePath.replace(/\.ts$/, '')
    return relativePath + fileExtensionForImports;
}

/**
 * Will return the name of the node module if the path is within a node module or null if not
 * @param nodeModulePath to check
 */
export function tryGetNodeModuleName(nodeModulePath: string): string | null {
    let ret: string | null = null
    if(nodeModulePath.includes('node_modules')) {
        const nodeModuleIdx = nodeModulePath.indexOf('node_modules/')
        const partBeforeNodeModules = nodeModulePath.slice(0, nodeModuleIdx+13)
        const partAfterNodeModules = nodeModulePath.slice(nodeModuleIdx+13)
        const parts = partAfterNodeModules.split('/')
        let previousPartPath = ''
        for (let part of parts) {
            const packagePath = path.resolve(partBeforeNodeModules, previousPartPath, part, 'package.json')
            if(fs.existsSync(packagePath)){
                const packageJson = JSON.parse(fs.readFileSync(packagePath, 'utf8'))
                ret = packageJson.name
                break
            }else{
                previousPartPath = part + '/'
            }
        }
    }
    return ret
}

/**
 * Resolves a subdirectory of the project's .config/c3 directory, creating it if it does not
 * yet exist.
 * @param subdirectory the c3 subdirectory to resolve, such as entities or queries
 * @return the absolute path to the subdirectory
 */
async function ensureC3Directory(subdirectory: string): Promise<string> {
    const ret = path.resolve(resolveKinoticConfigDir(), 'c3', subdirectory)
    await fsPromises.mkdir(ret, {recursive: true})
    return ret
}

/**
 * Saves an entity's schema and the named queries of its Repositories to the project's .config/c3 directory.
 * @param config the conversion configuration in effect
 * @param entity the entity to save the schema of
 * @param services the generated Repositories to save the named queries of
 * @return the files written
 */
export async function writeC3Files(config: ConversionConfiguration,
                                   entity: ObjectC3Type,
                                   services: GeneratedServiceInfo[]): Promise<string[]> {
    const ret: (string | null)[] = [await writeEntityJsonToFilesystem(config, entity)]
    for (const service of services) {
        ret.push(await writeGeneratedServiceInfoToFilesystem(config, service))
    }
    return ret.filter(file => file !== null)
}

/**
 * Saves the C3Type for an entity to the project's .config/c3/entities directory
 * @param config the conversion configuration in effect
 * @param entity to save
 * @return the file written
 */
async function writeEntityJsonToFilesystem(config: ConversionConfiguration, entity: ObjectC3Type): Promise<string> {
    const outputPath = path.resolve(await ensureC3Directory('entities'), `${entity.namespace}.${entity.name}.json`)
    await fsPromises.writeFile(outputPath, JSON.stringify(entity, jsonStringifyReplacer, 2))
    config.logger.logVerbose(`Wrote ${entity.namespace}.${entity.name} to ${outputPath}`, config.verbose)
    return outputPath
}

/**
 * Saves the named queries for a generated Repository to the project's .config/c3/queries directory,
 * removing the file left by a previous run when the Repository declares no named queries.
 * @param config the conversion configuration in effect
 * @param info the generated Repository to save the named queries of
 * @return the file written, or null when the Repository declares no named queries
 */
async function writeGeneratedServiceInfoToFilesystem(config: ConversionConfiguration, info: GeneratedServiceInfo): Promise<string | null> {
    let ret: string | null = null
    const outputPath = path.resolve(await ensureC3Directory('queries'), `${info.entityServiceName}.json`)
    if (info.namedQueries.length > 0) {
        await fsPromises.writeFile(outputPath, JSON.stringify(info, jsonStringifyReplacer, 2))
        config.logger.logVerbose(`Wrote ${info.entityServiceName} named queries to ${outputPath}`, config.verbose)
        ret = outputPath
    } else if (fs.existsSync(outputPath)) {
        await fsPromises.rm(outputPath)
        config.logger.logVerbose(`Removed stale named queries for ${info.entityServiceName} at ${outputPath}`, config.verbose)
    }
    return ret
}
