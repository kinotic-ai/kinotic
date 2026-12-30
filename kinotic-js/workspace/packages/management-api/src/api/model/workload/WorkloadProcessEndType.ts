/**
 * What ended the process a workload's VM exists to run, as well as the software in the guest can tell.
 */
export enum WorkloadProcessEndType {
    /** The process ended by itself, with an error nobody caught or by exiting. */
    EXITED = 'EXITED',
    /** The process's code could not be loaded: its entry file or a module is missing, or one does not parse. */
    NOT_LOADED = 'NOT_LOADED',
    /** The process needed more memory than its VM has. */
    OUT_OF_MEMORY = 'OUT_OF_MEMORY',
    /** A signal ended the process. */
    KILLED = 'KILLED'
}
