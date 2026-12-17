/**
 * Thrown by a start whose image could not be pulled or resolved, with the error the registry or
 * the runtime gave as its message.
 */
export class ImagePullError extends Error {

    constructor(cause: unknown) {
        super(cause instanceof Error ? cause.message : String(cause), { cause })
        this.name = 'ImagePullError'
    }
}
