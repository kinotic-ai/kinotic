import { nextTick, onBeforeUnmount, ref, type Ref } from 'vue'
import { apiUrl, createDebug } from '@kinotic-ai/frontend-common'

const debug = createDebug('turnstile')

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
  // advanced by dismiss(), so a present() still waiting on the server or the script stops once the challenge is dismissed
  let presentation = 0

  /**
   * Presents the challenge that `GET path` names in `turnstileSiteKey`, or none when the server names no site, in
   * place of any challenge presented before. The container must be rendered while `siteKey` is set. Resolves with the
   * body the server answered, empty when it could not be loaded; fails when the challenge script cannot be loaded.
   */
  async function present(path: string): Promise<Record<string, unknown>> {
    dismiss()
    const current = presentation
    let challenge: Record<string, unknown> = {}
    try {
      const res = await fetch(apiUrl(path), { credentials: 'same-origin' })
      challenge = res.ok ? await res.json() : {}
    } catch (err) {
      debug('Failed to load the challenge of %s: %O', path, err)
    }
    const key = typeof challenge.turnstileSiteKey === 'string' ? challenge.turnstileSiteKey : null
    if (key && current === presentation) {
      siteKey.value = key
      const turnstile = await loadTurnstile()
      await nextTick()
      if (container.value && current === presentation) {
        widget = turnstile.render(container.value, {
          sitekey: key,
          callback: earned => { token.value = earned },
          'expired-callback': () => { token.value = '' },
          'error-callback': () => { token.value = '' },
        })
      }
    }
    return challenge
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
    presentation++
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
