/**
 * The type of device a browser request came from, as its User-Agent header tells it.
 */
export enum DeviceType {
    /** A phone. */
    MOBILE = 'MOBILE',
    /** A tablet. */
    TABLET = 'TABLET',
    /** A desktop or laptop browser. */
    DESKTOP = 'DESKTOP',
    /** A request with no User-Agent. */
    UNKNOWN = 'UNKNOWN'
}
