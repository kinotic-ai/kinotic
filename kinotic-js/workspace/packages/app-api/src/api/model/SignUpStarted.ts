import type { SignUpStartedType } from '@/api/model/SignUpStartedType'

/**
 * What the sign-up page shows once the server accepted the email.
 */
export type SignUpStarted =
    | { type: SignUpStartedType.EMAILED }
    | { type: SignUpStartedType.LINK, verificationUrl: string }
