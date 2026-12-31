/** What kind of thing needs a system user; the attention list groups its items by it. */
export enum AttentionType {
    FAILED_RUN = 'failed-run',
    FAILED_WORKLOAD = 'failed-workload',
    PLACEMENT_REFUSED = 'placement-refused',
    RUN_WITH_WARNING = 'run-with-warning',
    WORKLOAD_ON_SILENT_NODE = 'workload-on-silent-node',
    UNREACHABLE_NODE = 'unreachable-node',
    DRAINING_NODE = 'draining-node',
    VERSION_SKEW = 'version-skew'
}
