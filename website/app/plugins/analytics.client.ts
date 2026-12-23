import { initClarity } from '~/utils/clarity'
import { applyConsent, NO_CONSENT, readConsent } from '~/utils/consent'
import { initGoogleAnalytics } from '~/utils/googleAnalytics'
import { saveLandingTags } from '~/utils/landingTags'

export default defineNuxtPlugin(() => {
  const config = useRuntimeConfig()
  const projectId = (config.public.clarityProjectId as string | undefined) || ''

  saveLandingTags()

  // Google Analytics starts in denied/cookieless mode and upgrades once applyConsent grants storage.
  // Clarity does not load at all until the visitor allows Analytics, which applyConsent passes on.
  initClarity(projectId)
  initGoogleAnalytics()

  applyConsent(readConsent() ?? NO_CONSENT)
})
