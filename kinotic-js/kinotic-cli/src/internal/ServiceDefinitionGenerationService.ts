import {
    AnyC3Type,
    AsyncC3Type,
    AuthzCheckDecorator,
    AuthzResourceDecorator,
    C3Decorator,
    C3Type,
    FunctionDefinition,
    type MetadataType,
    ParameterDefinition,
    ServiceDefinition,
    StreamC3Type,
    VoidC3Type
} from '@kinotic-ai/idl'
import {KinoticProjectConfig} from '@kinotic-ai/app-api'
import fsPromises from 'fs/promises'
import path from 'path'
import {ClassDeclaration, Decorator, MethodDeclaration, ParameterDeclaration, Project, Scope, Type} from 'ts-morph'
import {createConversionContext, IConversionContext} from './converter/IConversionContext'
import {tsDecoratorToC3Decorator} from './converter/typescript/ConverterUtils'
import {TypescriptConversionState} from './converter/typescript/TypescriptConversionState'
import {ServiceValueToC3Type} from './converter/typescript/ServiceValueToC3Type'
import {TypescriptConverterStrategy} from './converter/typescript/TypescriptConverterStrategy'
import {Logger} from './Logger'
import {createTsMorphProject, jsonStringifyReplacer, pathToTsGlobPath} from './Utils'

/**
 * The module the definitions are written to, under the project's generatedPath.
 */
export const SERVICE_DEFINITIONS_MODULE = 'ServiceDefinitions.ts'

const IDENTIFIER = /^[A-Za-z_$][\w$]*$/

// The leading words of a function's name the server derives its permission from; AuthzDecorators.derivedPermission of
// kinotic-idl holds the same list
const PERMISSION_VERBS = new Set(['find', 'get', 'count', 'search', 'list', 'save', 'update', 'set', 'create', 'delete', 'remove'])

// The metadata key of the warnings a parameter's or a function's return type raised, for the directory's readers to show
const WARNINGS_METADATA_KEY = 'warnings'

/** The namespace and name a class is published under. */
type ServiceName = {namespace: string | null, name: string}

/** What a service declares of its authorization: the resource its functions act on, or that none is checked. */
type ServiceAuthz = {resource?: AuthzResourceDecorator, unchecked?: Decorator}

/** A class the project publishes, with the decorator publishing it. */
type PublishedClass = {declaration: ClassDeclaration, publish: Decorator}

/**
 * Generates the definition of every service the project publishes, the classes decorated with @Publish under
 * the project's servicesPaths: one function per instance method of the class and the classes it extends, with
 * the parameters a request carries, typed as an entity's properties are, and the AuthzResource, AuthzCheck and
 * AuthzUnchecked declarations of the class and its methods. A class declaring neither AuthzResource nor
 * AuthzUnchecked is generated with no authorization declaration, as a CLI older than the declarations generated
 * it, with a warning, unless the generation requires every service to declare its authorization. A function of an
 * AuthzResource class that declares no permission and whose name derives none is treated the same. The definitions
 * are written to the ServiceDefinitions module, which declares them to the runtime so each service registers in
 * the system's service directory as it comes online.
 */
export class ServiceDefinitionGenerationService {

    private readonly application: string
    private readonly logger: Logger
    private readonly requireAuthz: boolean

    /**
     * @param application the application the services belong to
     * @param logger where progress and warnings are logged
     * @param requireAuthz whether a service declaring neither @AuthzResource nor @AuthzUnchecked, or a function
     * with no permission declared or derived from its name, fails the generation
     */
    constructor(application: string, logger: Logger, requireAuthz: boolean) {
        this.application = application
        this.logger = logger
        this.requireAuthz = requireAuthz
    }

    /**
     * Fails when the authorization of a service under the project's servicesPaths is not declared as
     * {@link generateAll} requires it, from the decorators and the names of the functions alone, so it can run
     * before the project's other code is generated. Fails too when the project publishes a service and does not
     * set servicesPaths; an empty one says it publishes none. Checks nothing unless authorization is required.
     * @param projectConfig the project
     */
    public checkAuthz(projectConfig: KinoticProjectConfig): void {
        if (this.requireAuthz) {
            const project = createTsMorphProject()
            if (!projectConfig.servicesPaths) {
                this.requireNoServices(project)
            }
            const services = (projectConfig.servicesPaths ?? []).flatMap(servicesPath => this.findServices(project, servicesPath))
            for (const {declaration, publish} of services) {
                const service = qualifiedName(serviceNameOf(declaration, publish))
                const authz = this.serviceAuthzOf(declaration, service)
                for (const method of servedMethods(declaration)) {
                    this.functionAuthzOf(method, `${method.getName()} on ${service}`, authz)
                }
            }
            this.checkTenants(services)
        }
    }

    /**
     * Generates the definitions of the services under the project's servicesPaths and writes the module to the
     * project's generatedPath; a project configuring no servicesPaths generates nothing.
     * @param projectConfig the project
     * @param verbose whether to log each service generated
     * @return the definitions generated, in the order the services were found
     */
    public async generateAll(projectConfig: KinoticProjectConfig, verbose: boolean): Promise<ServiceDefinition[]> {
        const ret: ServiceDefinition[] = []
        if (projectConfig.servicesPaths && projectConfig.servicesPaths.length > 0) {
            if (!projectConfig.generatedPath) {
                throw new Error('servicesPaths is configured but no generatedPath is, which the ServiceDefinitions module is written to')
            }
            const project = createTsMorphProject()
            const services = projectConfig.servicesPaths.flatMap(servicesPath => this.findServices(project, servicesPath))
            for (const {declaration, publish} of services) {
                const definition = this.convertService(declaration, publish)
                this.logger.logVerbose(`Generated the definition of ${definition.namespace}.${definition.name}`, verbose)
                ret.push(definition)
            }
            this.checkTenants(services)
            const modulePath = path.resolve(projectConfig.generatedPath, SERVICE_DEFINITIONS_MODULE)
            await fsPromises.mkdir(path.dirname(modulePath), {recursive: true})
            await fsPromises.writeFile(modulePath, renderModule(ret))
            this.logger.logVerbose(`Wrote ${ret.length} service definitions to ${modulePath}`, verbose)
        }
        return ret
    }

    // Fails when a class anywhere in the project's sources is decorated with @Publish
    private requireNoServices(project: Project): void {
        const sourceFiles = project.addSourceFilesAtPaths(['**/*.ts', '!**/*.d.ts', '!**/node_modules/**', '!**/dist/**'])
        const services = sourceFiles.flatMap(sourceFile => sourceFile.getClasses())
                                    .filter(declaration => declaration.getDecorator('Publish'))
                                    .map(declaration => `${declaration.getName() ?? 'A class'} in ${path.relative(process.cwd(), declaration.getSourceFile().getFilePath())}`)
        if (services.length > 0) {
            throw new Error(`The project publishes services, but servicesPaths is not set in kinotic.config.ts, so their authorization cannot be checked: ${services.join(', ')}. `
                            + 'Set it to the directories holding your services, or to [] if none of these is a service the project serves, such as one only tests use.')
        }
    }

    // Every class decorated with @Publish in the files under the path, in source order
    private findServices(project: Project, servicesPath: string): PublishedClass[] {
        const ret: PublishedClass[] = []
        let absServicesPath = path.resolve(servicesPath)
        if (!absServicesPath.endsWith('.ts') && !absServicesPath.endsWith(path.sep)) {
            absServicesPath = absServicesPath + path.sep
        }
        for (const sourceFile of project.addSourceFilesAtPaths(pathToTsGlobPath(servicesPath))) {
            // the files the program pulled in through imports are not the project's services
            if (path.resolve(sourceFile.getFilePath()).startsWith(absServicesPath)) {
                for (const declaration of sourceFile.getClasses()) {
                    const publish = declaration.getDecorator('Publish')
                    if (publish) {
                        ret.push({declaration, publish})
                    }
                }
            }
        }
        return ret
    }

    // Refuses, or warns of when authorization is not required, a function that takes the tenant to act in and is checked
    // in the caller's own. A type is known to be inside the tenant only where the project declares the types from it up
    // to the tenant; the server, which knows every project's types, decides the rest
    private checkTenants(services: PublishedClass[]): void {
        const resources = new Map<PublishedClass, AuthzResourceDecorator>()
        const parents = new Map<string, string>()
        for (const service of services) {
            const decorator = nearestClassDecorator(service.declaration, 'AuthzResource')
            if (decorator) {
                const resource = authzDecorator(decorator, qualifiedName(serviceNameOf(service.declaration, service.publish))) as AuthzResourceDecorator
                resources.set(service, resource)
                if (resource.parent) {
                    parents.set(resource.resourceType, resource.parent)
                }
            }
        }
        for (const [{declaration, publish}, resource] of resources) {
            for (const method of servedMethods(declaration)) {
                const check = checkOf(method)
                // a check declared on the type's parent stands for the type itself
                const type = check?.resourceType && check.resourceType !== resource.parent ? check.resourceType : resource.resourceType
                if ((type === 'entity_definition' || isInsideTenant(type, parents)) && takesTenant(method, check)) {
                    const problem = `${method.getName()} on ${qualifiedName(serviceNameOf(declaration, publish))} takes a tenant, but '${type}' is `
                        + `checked in the caller's own tenant, where the function has to stay. Remove the parameter, or move the function to a `
                        + `service of a type with parent: 'application', which needs a role on the whole application`
                    if (this.requireAuthz) {
                        throw new Error(problem)
                    }
                    this.logger.warn(`${problem}. A server that checks requests refuses to register the service as it is.`)
                }
            }
        }
    }

    private convertService(declaration: ClassDeclaration, publish: Decorator): ServiceDefinition {
        const serviceName = serviceNameOf(declaration, publish)
        const service = qualifiedName(serviceName)
        const ret = new ServiceDefinition(serviceName.name, serviceName.namespace as string)
        const authz = this.serviceAuthzOf(declaration, service)
        if (authz.resource) {
            ret.addDecorator(authz.resource)
        }

        const state = new TypescriptConversionState(this.application)
        state.shouldAddSourcePathToMetadata = false
        // a union with no name of its own is named for the service and the function or parameter carrying it
        state.objectNameStack.push(serviceName.name)
        const conversion = createConversionContext(new TypescriptConverterStrategy(state, this.logger, [new ServiceValueToC3Type(this.logger)]))
        for (const method of servedMethods(declaration)) {
            ret.addFunction(this.convertMethod(method, service, authz, conversion))
        }
        return ret
    }

    // What the class declares of its authorization, which the runtime reads through the classes the service extends, the
    // nearest first
    private serviceAuthzOf(declaration: ClassDeclaration, service: string): ServiceAuthz {
        const resource = nearestClassDecorator(declaration, 'AuthzResource')
        // the mark on the class is carried by each function, so the definition reads as one marked per function
        const unchecked = nearestClassDecorator(declaration, 'AuthzUnchecked')
        if (unchecked && resource) {
            throw new Error(`${service} is marked @AuthzUnchecked beside the @AuthzResource its functions are checked on; mark the functions instead`)
        }
        // a class declaring neither is generated with no declaration, as a CLI older than the declarations generated
        // it: a server that checks no request reads it as it always did, and one that checks them refuses to register it
        const undeclared = !unchecked && !resource
        if (undeclared && this.requireAuthz) {
            throw new Error(`${service} declares no @AuthzResource and is not marked @AuthzUnchecked; declare the resource its functions act on, or mark the class @AuthzUnchecked`)
        }
        if (undeclared) {
            this.logger.warn(`${service} declares no @AuthzResource and is not marked @AuthzUnchecked, so a server that checks requests refuses to register it. `
                             + 'Declare the resource its functions act on, or mark the class @AuthzUnchecked.')
        }
        return {
            resource: resource ? authzDecorator(resource, service) as AuthzResourceDecorator : undefined,
            unchecked
        }
    }

    private convertMethod(method: MethodDeclaration,
                          service: string,
                          serviceAuthz: ServiceAuthz,
                          conversion: IConversionContext<Type, C3Type, TypescriptConversionState>): FunctionDefinition {
        const ret = new FunctionDefinition(method.getName())
        const where = `${method.getName()} on ${service}`
        const authz = this.functionAuthzOf(method, where, serviceAuthz)
        if (authz) {
            ret.addDecorator(authz)
        }
        carriedParameters(method).forEach((parameter, index) => {
            // a destructured parameter has no name of its own, so it is named for its position
            const parameterName = IDENTIFIER.test(parameter.getName()) ? parameter.getName() : `arg${index}`
            const type = this.convertType(parameter.getType(),
                                          conversion,
                                          `${method.getName()}${capitalize(parameterName)}`,
                                          `parameter ${parameterName} of ${where}`)
            ret.parameters.push(new ParameterDefinition(parameterName, type, undefined, takeWarnings(conversion.state())))
        })
        ret.returnType = this.convertReturnType(method.getReturnType(), conversion, method.getName(), where)
        ret.metadata = takeWarnings(conversion.state())
        return ret
    }

    // The check or the unchecked mark the function carries, its own or its class's
    private functionAuthzOf(method: MethodDeclaration, where: string, serviceAuthz: ServiceAuthz): C3Decorator | undefined {
        const check = method.getDecorator('AuthzCheck')
        const unchecked = method.getDecorator('AuthzUnchecked')
        if (serviceAuthz.unchecked && (check || unchecked)) {
            throw new Error(`${where} declares a check, but the service is marked @AuthzUnchecked as a whole`)
        }
        if (check && unchecked) {
            throw new Error(`${where} is marked @AuthzUnchecked beside the @AuthzCheck it declares; an unchecked function has no check`)
        }
        if (check && !serviceAuthz.resource) {
            throw new Error(`${where} declares a check, but the service declares no @AuthzResource for it to be made on`)
        }
        const authz = check ?? unchecked ?? serviceAuthz.unchecked
        const ret = authz ? authzDecorator(authz, where) as AuthzCheckDecorator : undefined
        if (serviceAuthz.resource && !unchecked && !ret?.permission && !serviceAuthz.resource.permission && !derivesPermission(method.getName())) {
            // TypeScript's private and protected are gone at runtime, which serves such a helper like any other method
            const remedy = method.getScope() === Scope.Public
                ? 'declare one with @AuthzCheck({permission: ...}), or mark the function @AuthzUnchecked'
                : `it is ${method.getScope()} in TypeScript alone and callers can reach it, so make it an ES private method, #${method.getName()}, or move it out of the class`
            const problem = `${where} derives no permission from its name and declares none; ${remedy}`
            if (this.requireAuthz) {
                throw new Error(problem)
            }
            this.logger.warn(`${problem}. A server that checks requests refuses to register the service as it is.`)
        }
        return ret
    }

    // A Promise or PromiseLike resolves to its value asynchronously and an Observable streams its values; any
    // other type is returned as it is
    private convertReturnType(returnType: Type,
                              conversion: IConversionContext<Type, C3Type, TypescriptConversionState>,
                              functionName: string,
                              where: string): C3Type {
        let ret: C3Type
        const symbolName = returnType.getSymbol()?.getName()
        const label = `${functionName}Result`
        if (symbolName === 'Promise' || symbolName === 'PromiseLike' || symbolName === 'Observable') {
            const typeArguments = returnType.getTypeArguments()
            if (typeArguments.length !== 1) {
                throw new Error(`The return type of ${where} must have exactly one type argument`)
            }
            const valueType = this.convertType(typeArguments[0], conversion, label, `the return type of ${where}`)
            ret = symbolName === 'Observable' ? new StreamC3Type(valueType) : new AsyncC3Type(valueType)
        } else {
            ret = this.convertType(returnType, conversion, label, `the return type of ${where}`)
        }
        return ret
    }

    // A type the schema places no constraint on converts to anything; void to void; the rest as an entity's
    // properties do, without the null or undefined an optional parameter or a nullable value carries
    private convertType(type: Type,
                        conversion: IConversionContext<Type, C3Type, TypescriptConversionState>,
                        label: string,
                        where: string): C3Type {
        let ret: C3Type
        if (type.isAny() || type.isUnknown() || type.isNever()) {
            ret = new AnyC3Type()
        } else if (type.isVoid() || type.isUndefined()) {
            ret = new VoidC3Type()
        } else {
            const state = conversion.state()
            state.unionPropertyNameStack.push(label)
            try {
                // NonNullable<T> of a type parameter is T & {}, which hides the parameter's constraint
                ret = conversion.convert(type.isTypeParameter() ? type : type.getNonNullableType())
            } catch (e: any) {
                throw new Error(`Could not convert ${where}: ${e?.message ?? e}`)
            } finally {
                state.unionPropertyNameStack.pop()
            }
        }
        return ret
    }
}

// The warnings a conversion raised, as the metadata of the parameter or function whose type raised them
function takeWarnings(state: TypescriptConversionState): MetadataType | null {
    const warnings = state.warnings.splice(0)
    return warnings.length > 0 ? {[WARNINGS_METADATA_KEY]: warnings} : null
}

function derivesPermission(functionName: string): boolean {
    return PERMISSION_VERBS.has(/^[a-z]+/.exec(functionName)?.[0] ?? '')
}

// The C3 decorator an authorization decorator declares, a declaration that cannot be read failing with the service
// or function carrying it
function authzDecorator(decorator: Decorator, where: string): C3Decorator {
    let ret: C3Decorator
    try {
        ret = tsDecoratorToC3Decorator(decorator)!
    } catch (e: any) {
        throw new Error(`Could not read the @${decorator.getName()} of ${where}: ${e?.message ?? e}`)
    }
    return ret
}

function serviceNameOf(declaration: ClassDeclaration, publish: Decorator): ServiceName {
    const className = declaration.getName()
    if (!className) {
        throw new Error(`A class decorated with @Publish in ${declaration.getSourceFile().getFilePath()} has no name`)
    }
    // @Publish(namespace?, name?, advertise?): the name defaults to the class name, as the runtime defaults it
    const args = publish.getArguments()
    return {
        namespace: args.length > 0 ? literalString(args[0], `the namespace of @Publish on ${className}`) : null,
        name: (args.length > 1 ? literalString(args[1], `the name of @Publish on ${className}`) : null) || className
    }
}

function qualifiedName(service: ServiceName): string {
    return `${service.namespace ? service.namespace + '.' : ''}${service.name}`
}

// The methods the runtime serves, those on the prototype chain, which holds no ES private (#) method. The most
// specific declaration of a method wins, as the instance's prototype chain resolves it
function servedMethods(declaration: ClassDeclaration): MethodDeclaration[] {
    const ret = new Map<string, MethodDeclaration>()
    let current: ClassDeclaration | undefined = declaration
    while (current) {
        for (const method of current.getInstanceMethods()) {
            if (!method.isOverload() && !method.getName().startsWith('#') && !ret.has(method.getName())) {
                ret.set(method.getName(), method)
            }
        }
        current = current.getBaseClass()
    }
    return [...ret.values()]
}

// The decorator of the given name on the class, else on the nearest class it extends that carries one
function nearestClassDecorator(declaration: ClassDeclaration, name: string): Decorator | undefined {
    let ret: Decorator | undefined
    let current: ClassDeclaration | undefined = declaration
    while (current && !ret) {
        ret = current.getDecorator(name)
        current = current.getBaseClass()
    }
    return ret
}

function capitalize(value: string): string {
    return value.charAt(0).toUpperCase() + value.slice(1)
}

// A string literal argument's value, null for a null or undefined argument
function literalString(argument: {getText(): string, getType(): Type}, what: string): string | null {
    let ret: string | null
    const text = argument.getText()
    if (text === 'null' || text === 'undefined') {
        ret = null
    } else {
        const value = argument.getType().getLiteralValue()
        if (typeof value !== 'string') {
            throw new Error(`${what} must be a string literal but was ${text}`)
        }
        ret = value
    }
    return ret
}

// The module's source: the definitions as JSON, declared to the runtime as the module loads
function renderModule(definitions: ServiceDefinition[]): string {
    const json = JSON.stringify(definitions, jsonStringifyReplacer, 2) || '[]'
    const escaped = json.replace(/\\/g, '\\\\').replace(/`/g, '\\`').replace(/\$\{/g, '\\${')
    return `/** Autogenerated by kinotic sync, changes will be overwritten. **/
import {declareServiceDefinitions} from '@kinotic-ai/core'

declareServiceDefinitions(JSON.parse(\`${escaped}\`))
`
}

// The parameters a caller sends: the context a @Context method takes last is the platform's
function carriedParameters(method: MethodDeclaration): ParameterDeclaration[] {
    const parameters = method.getParameters()
    return method.getDecorator('Context') ? parameters.slice(0, -1) : parameters
}

function isInsideTenant(resourceType: string, parents: Map<string, string>): boolean {
    const passed = new Set<string>()
    let type = parents.get(resourceType)
    while (type !== undefined && type !== 'tenant' && !passed.has(type)) {
        passed.add(type)
        type = parents.get(type)
    }
    return type === 'tenant'
}

function checkOf(method: MethodDeclaration): AuthzCheckDecorator | null {
    const check = method.getDecorator('AuthzCheck')
    return check ? authzDecorator(check, method.getName()) as AuthzCheckDecorator : null
}

// Whether a checked function is given the tenant to act in, as AuthzUtil.takesTenant of kinotic-idl decides for the
// server: in a parameter named tenantId, or in one its check declares the tenant's id
function takesTenant(method: MethodDeclaration, check: AuthzCheckDecorator | null): boolean {
    const declared = check?.resourceType === 'tenant' ? check.resourceId ?? '' : ''
    return !method.getDecorator('AuthzUnchecked')
        && (carriedParameters(method).some(parameter => parameter.getName() === 'tenantId')
            || [...declared.matchAll(/\{([^{}@][^{}]*)}/g)].some(reference => !reference[1].endsWith('.tenantId')))
}
