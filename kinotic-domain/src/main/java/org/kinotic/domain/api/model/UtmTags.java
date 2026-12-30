package org.kinotic.domain.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * The UTM tags of the link that first brought a visitor to the Kinotic website, which name the ad campaign behind a
 * sign-up. Each tag is {@code null} when the link did not carry it.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UtmTags {

    /** {@code utm_source}: the site or platform that sent the visitor, such as {@code facebook}. */
    private String source;

    /** {@code utm_medium}: the kind of traffic, such as {@code paid_social}. */
    private String medium;

    /** {@code utm_campaign}: the campaign. */
    private String campaign;

    /** {@code utm_content}: the ad within the campaign. */
    private String content;

    /** {@code utm_term}: the keyword or audience the ad targeted. */
    private String term;
}
