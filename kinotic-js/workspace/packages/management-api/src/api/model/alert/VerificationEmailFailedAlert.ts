import { Alert } from '@/api/model/alert/Alert'
import { AlertType } from '@/api/model/alert/AlertType'

/**
 * The verification email of a person signing up with an email and a password could not be sent. Raised for the
 * system about the pending sign-up; a system user resends the email with
 * ISystemAlertService.resendVerificationEmail.
 */
export class VerificationEmailFailedAlert extends Alert {

    public override type: AlertType.VERIFICATION_EMAIL_FAILED = AlertType.VERIFICATION_EMAIL_FAILED

    /**
     * The address the verification email could not be sent to.
     */
    public email!: string

}
