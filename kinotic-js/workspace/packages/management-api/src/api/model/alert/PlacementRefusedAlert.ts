import { Alert } from '@/api/model/alert/Alert'
import { AlertType } from '@/api/model/alert/AlertType'
import type { PlacementRequest } from '@/api/model/alert/PlacementRequest'

/**
 * A workload was refused a place on a worker node for lack of capacity. Raised for the system, about the
 * node that refused it or about no node when none had the room.
 */
export class PlacementRefusedAlert extends Alert {

    public override type: AlertType.PLACEMENT_REFUSED = AlertType.PLACEMENT_REFUSED

    /**
     * The room the last refused workload asked for; the alert lasts until that room is there.
     */
    public placementRequest!: PlacementRequest

}
