import { onMounted, ref, type Ref } from 'vue'
import { apiUrl } from '@kinotic-ai/frontend-common'

/**
 * The providers an organization can sign up with, as the keys the sign-up start route takes.
 *
 * @param initial the providers shown until the server answers, and kept when it cannot be reached
 */
export function useSignUpProviders(initial: string[]): Ref<string[]> {
  const providers = ref<string[]>(initial)

  onMounted(async () => {
    try {
      const res = await fetch(apiUrl('/api/auth/org/login/providers'), { credentials: 'same-origin' })
      if (res.ok) {
        const data = await res.json()
        if (Array.isArray(data) && data.length > 0) providers.value = data
      }
    } catch {
      // unreachable: the initial providers stay
    }
  })

  return providers
}
