package org.kinotic.system.internal.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.kinotic.core.api.crud.Identifiable;

import java.util.Date;

/**
 * How far billing has settled usage: every hour before {@link #nextToSettle} is settled, and that hour is the next to
 * settle. The cluster has one, under {@code BillingSettlementRepository.ID}.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class BillingSettlement implements Identifiable<String> {

    private String id;

    /** The start of the oldest hour not yet settled. */
    private Date nextToSettle;

    private Date updated;
}
