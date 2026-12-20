/**
 * How many organizations were created on one day.
 */
export interface DailySignUpCount {

    /** The start of the day, in the time zone the summary was asked for. */
    day: string

    /** The number of organizations created that day. */
    count: number

}
