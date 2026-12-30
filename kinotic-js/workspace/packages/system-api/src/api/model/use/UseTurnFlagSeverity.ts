/**
 * How much a {@link UseTurnFlagType} says went wrong in the turn that carries it.
 */
export enum UseTurnFlagSeverity {
    /** Nothing went wrong: the flag describes how the turn went. */
    NOTE = 'NOTE',
    /** Something went wrong, and the turn got past it. */
    RECOVERED = 'RECOVERED',
    /** Something went wrong, and the turn ended without getting past it. */
    UNRECOVERED = 'UNRECOVERED'
}
