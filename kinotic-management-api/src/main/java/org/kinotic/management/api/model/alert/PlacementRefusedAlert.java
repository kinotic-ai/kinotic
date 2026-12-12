package org.kinotic.management.api.model.alert;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * A workload was refused a place on a worker node for lack of capacity. Raised for the system, about the
 * node that refused it or about no node when none had the room.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public final class PlacementRefusedAlert extends Alert {

    /**
     * The room the last refused workload asked for; the alert lasts until that room is there.
     */
    private PlacementRequest placementRequest;

    @Override
    public AlertType getType() {
        return AlertType.PLACEMENT_REFUSED;
    }

}
