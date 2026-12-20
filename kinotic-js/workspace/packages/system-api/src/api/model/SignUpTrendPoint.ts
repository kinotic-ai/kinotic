/**
 * How many organizations were created on one day.
 */
export interface SignUpTrendPoint {

    /** The start of the day, in the time zone the summary was asked for. */
    day: string

    /** The number of organizations created that day. */
    signUpCount: number

}
