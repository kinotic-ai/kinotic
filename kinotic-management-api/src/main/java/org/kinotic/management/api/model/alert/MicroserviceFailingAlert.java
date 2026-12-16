package org.kinotic.management.api.model.alert;

import lombok.NoArgsConstructor;

/**
 * A microservice's deployment failed, or its VM exited. Raised for the project's organization, with the
 * microservice deployment as its subject.
 */
@NoArgsConstructor
public final class MicroserviceFailingAlert extends Alert {

    @Override
    public AlertType getType() {
        return AlertType.MICROSERVICE_FAILING;
    }

}
