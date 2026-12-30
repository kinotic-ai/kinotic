import { Alert } from '@/api/model/alert/Alert'
import { AlertType } from '@/api/model/alert/AlertType'

/**
 * A microservice's deployment failed, or its VM exited. Raised for the project's organization, with the
 * microservice deployment as its subject.
 */
export class MicroserviceFailingAlert extends Alert {

    public override type: AlertType.MICROSERVICE_FAILING = AlertType.MICROSERVICE_FAILING

}
