import { nextTick, onBeforeUnmount, ref, type Ref } from 'vue'

/** The Cloudflare Turnstile API its challenge script defines on the page. */
interface Turnstile {
  render(container: HTMLElement, options: {
    sitekey: string
    callback: (token: string) => void
    'expired-callback'?: () => void
    'error-callback'?: () => void
  }): string
  reset(widgetId: string): void
  remove(widgetId: string): void
}

declare global {
  interface Window { turnstile?: Turnstile }
}

const TURNSTILE_SCRIPT = 'https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit'
let turnstileLoading: Promise<Turnstile> | null = null

// Loaded once, the first time a challenge is presented; the script defines window.turnstile
function loadTurnstile(): Promise<Turnstile> {
  if (!turnstileLoading) {
    turnstileLoading = new Promise((resolve, reject) => {
      if (window.turnstile) {
        resolve(window.turnstile)
        return
      }
      const script = document.createElement('script')
      script.src = TURNSTILE_SCRIPT
      script.async = true
      script.onload = () => window.turnstile ? resolve(window.turnstile) : reject(new Error('Turnstile did not load'))
      script.onerror = () => reject(new Error('Turnstile did not load'))
      document.head.appendChild(script)
    })
  }
  return turnstileLoading
}

/**
 * The Cloudflare Turnstile challenge a form open to anyone presents, rendered into `container`. The server names the
 * site, or none when the deployment requires no challenge; `token` holds the token the challenge earned until it
 * expires or is spent. The challenge is removed when the component unmounts.
 */
export function useTurnstile(container: Ref<HTMLElement | null>) {
  /** The site whose challenge is presented, null while none is. */
  const siteKey = ref<string | null>(null)
  const token = ref<string>('')
  let widget: string | null = null

  /**
   * Presents the challenge of site `key`, or nothing for null. The container must be rendered while `siteKey` is set.
   * Fails when the challenge script cannot be loaded.
   */
  async function present(key: string | null): Promise<void> {
    siteKey.value = key
    if (!key) return
    const turnstile = await loadTurnstile()
    await nextTick()
    if (container.value && siteKey.value === key && widget === null) {
      widget = turnstile.render(container.value, {
        sitekey: key,
        callback: earned => { token.value = earned },
        'expired-callback': () => { token.value = '' },
        'error-callback': () => { token.value = '' },
      })
    }
  }

  /** Asks for a new token, since a token verifies once. */
  function reset(): void {
    if (widget) {
      window.turnstile?.reset(widget)
      token.value = ''
    }
  }

  /** Removes the challenge. */
  function dismiss(): void {
    if (widget) {
      window.turnstile?.remove(widget)
      widget = null
    }
    token.value = ''
    siteKey.value = null
  }

  onBeforeUnmount(dismiss)

  return { siteKey, token, present, reset, dismiss }
}
