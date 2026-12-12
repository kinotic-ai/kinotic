package org.kinotic.management.api.model.alert;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * The room a workload asked a worker node for.
 */
@Getter
@Setter
@EqualsAndHashCode
@Accessors(chain = true)
@NoArgsConstructor
public class PlacementRequest {

    private double cpus;

    private int memoryMb;

    private int diskMb;

}
