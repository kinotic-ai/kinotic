import { applyConsent, persistConsent, readConsent, withSharingOptOut, type ConsentChoice } from '~/utils/consent'

/**
 * The cookie banner's state, shared by the banner and the footer's Cookie settings link.
 *
 * Every rendered page carries the banner open, so a first visit paints it with the page;
 * {@link loadSavedChoice} closes it in the browser when the visitor has already chosen.
 */
export function useCookieConsent() {
  const visible = useState('cookie-consent-visible', () => true)
  const current = useState<ConsentChoice | null>('cookie-consent-current', () => null)

  /** Reads the visitor's saved choice and shows the banner only when there is none. Call once mounted. */
  const loadSavedChoice = () => {
    current.value = readConsent()
    visible.value = current.value === null
  }

  /** Shows the banner, opened to the category toggles when the visitor has already chosen. */
  const open = () => {
    visible.value = true
  }

  /**
   * Saves and applies the visitor's choice, then closes the banner. A sharing opt-out recorded by
   * {@link optOutOfSharing} is kept unless the saved choice allows Marketing.
   */
  const save = (saved: ConsentChoice) => {
    const choice = withSharingOptOut(saved, current.value ?? readConsent())
    current.value = choice
    persistConsent(choice)
    applyConsent(choice)
    visible.value = false
  }

  /**
   * Opts the visitor out of sharing with advertisers: saves Marketing as off, keeping their Analytics choice, and
   * records the opt-out as <code>sharingOptOut</code> in the consent cookie, which the Kinotic Cloud portal reads at
   * sign-up, then shows the banner opened to the saved choice so they can see it.
   */
  const optOutOfSharing = async () => {
    save({ analytics: (current.value ?? readConsent())?.analytics ?? false, marketing: false, sharingOptOut: true })
    // Lets the closed banner leave the DOM, so the reopened one starts from the new choice.
    await nextTick()
    open()
  }

  return { visible: readonly(visible), current: readonly(current), loadSavedChoice, open, save, optOutOfSharing }
}
