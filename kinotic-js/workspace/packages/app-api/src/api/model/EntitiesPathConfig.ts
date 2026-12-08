/**
 * Configuration for a single entities path and its corresponding repository output.
 */
export type EntitiesPathConfig = {
    /**
     * The path to search for classes decorated with @Entity.
     */
    path: string

    /**
     * The path where generated Repository classes will be placed.
     */
    repositoryPath: string

    /**
     * If true, the subfolder structure under the entities path will be mirrored under the repository path.
     * For example, if entitiesPath is "src/model" and contains "payments/Payment.ts",
     * the generated repository will be placed in "repositoryPath/payments/".
     * If false, all generated repositories are placed directly in the repositoryPath.
     * Defaults to true.
     */
    mirrorFolderStructure?: boolean
}
