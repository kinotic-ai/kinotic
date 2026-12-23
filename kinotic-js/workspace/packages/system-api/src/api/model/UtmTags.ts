/**
 * The UTM tags of the link that first brought a visitor to the Kinotic website, which name the ad campaign behind a
 * sign-up. Each tag is null when the link did not carry it.
 */
export interface UtmTags {

    /** `utm_source`: the site or platform that sent the visitor, such as `facebook`. */
    source: string | null

    /** `utm_medium`: the kind of traffic, such as `paid_social`. */
    medium: string | null

    /** `utm_campaign`: the campaign. */
    campaign: string | null

    /** `utm_content`: the ad within the campaign. */
    content: string | null

    /** `utm_term`: the keyword or audience the ad targeted. */
    term: string | null

}
