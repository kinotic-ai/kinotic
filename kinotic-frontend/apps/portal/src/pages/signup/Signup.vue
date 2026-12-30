<template>
  <AuthPageShell>
    <div v-if="!submitted" class="login-form">
      <h2 class="signup-title">Sign Up</h2>

      <!-- Social signup — IdP returns identity, then user picks an org name on /register -->
      <div v-if="providers.length > 0" class="w-full max-w-80 flex flex-col gap-3 mt-2 mb-6">
        <SocialAuthButton
          v-for="provider in providers"
          :key="provider"
          :provider="provider"
          :action="apiUrl('/api/auth/org/signup/social/start/' + provider)"
          intent="sign-up"
          @submit="trackSignUp('cloud_signup_started', 'social')"
        />
        <div class="login-divider"><span>or with email</span></div>
      </div>

      <div class="login-form__step">
        <div class="login-field">
          <InputText
            v-model="request.email"
            class="login-input"
            placeholder="Your email"
            type="email"
            @keyup.enter="handleSubmit"
          />
        </div>

        <!-- The Cloudflare Turnstile challenge the server requires with the request, when it names a site -->
        <div v-if="turnstile.siteKey.value" ref="turnstileEl" class="signup-challenge"></div>

        <Button
          label="Sign Up"
          class="login-submit"
          :loading="loading"
          :disabled="turnstile.siteKey.value !== null && !turnstile.token.value"
          @click="handleSubmit"
        />
      </div>

      <!-- Covers every way to sign up on this page: the social buttons above and the email form -->
      <p class="signup-terms">
        By signing up, you agree to our
        <a :href="TERMS_OF_SERVICE_URL" target="_blank" rel="noopener">Terms of Service</a>
        and
        <a :href="PRIVACY_POLICY_URL" target="_blank" rel="noopener">Privacy Policy</a>.
      </p>

      <div class="text-center mt-4 text-sm">
        Already signed up? <router-link to="/login" class="login-link">Sign in</router-link>
      </div>
    </div>

    <div v-else class="login-form">
      <div class="text-center pt-4 pb-2">
        <span class="login-icon-badge">
          <span class="pi pi-envelope"></span>
        </span>
        <h2 class="text-2xl font-semibold mb-3 text-center">Check your email</h2>
        <p class="my-1 leading-normal">
          We sent a link to
        </p>
        <p class="mt-1 mb-4 font-semibold break-all">{{ request.email }}</p>
        <p class="my-1 leading-normal">
          Click the link in that email to finish signing up.
        </p>
        <p class="mt-4 leading-normal text-muted-color text-sm">
          The link works for 24 hours.
        </p>
      </div>
    </div>
  </AuthPageShell>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import InputText from 'primevue/inputtext'
import Button from 'primevue/button'
import { useToast } from 'primevue/usetoast'
import type { SignUpRequest } from '@kinotic-ai/management-api'

import { apiUrl, PRIVACY_POLICY_URL, TERMS_OF_SERVICE_URL } from '@kinotic-ai/frontend-common'
import { AuthPageShell } from '@kinotic-ai/frontend-common'
import { SocialAuthButton } from '@kinotic-ai/frontend-common'
import { keepSignUpLinkTags, readCampaign } from '@/composables/useAdAttribution'
import { useSignUpAnalytics } from '@/composables/useSignUpAnalytics'
import { useSignUpProviders } from '@/composables/useSignUpProviders'
import { useTurnstile } from '@/composables/useTurnstile'
import { createDebug } from '@kinotic-ai/frontend-common'

const debug = createDebug('signup')

const toast = useToast()
const { trackSignUp } = useSignUpAnalytics()

const request = ref<SignUpRequest>({
  email: '',
})
const loading = ref(false)
const submitted = ref(false)
// none until the server answers: the email form works without them
const providers = useSignUpProviders([])
const turnstileEl = ref<HTMLElement | null>(null)
const turnstile = useTurnstile(turnstileEl)

onMounted(() => {
  keepSignUpLinkTags()
  void presentChallenge()
})

// The sign-up route is open to anyone and sends mail, so the server may require a Turnstile token with the request
async function presentChallenge() {
  try {
    await turnstile.present('/api/auth/org/signup')
  } catch (err) {
    debug('Failed to present the challenge: %O', err)
    displayAlert('Something went wrong. Refresh the page and try again.')
  }
}

async function handleSubmit() {
  request.value.email = request.value.email.trim()

  if (!request.value.email || !request.value.email.includes('@')) {
    displayAlert('Enter your email address.')
    return
  }

  loading.value = true
  try {
    const response = await fetch(apiUrl('/api/auth/org/signup'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      // the emailed link may open in another browser, so the server keeps the campaign until then
      body: JSON.stringify({ ...request.value, turnstileToken: turnstile.token.value || undefined, adAttribution: readCampaign() }),
    })

    const data = await response.json()

    if (!response.ok) {
      displayAlert(data.error || 'Something went wrong. Try again.')
      return
    }

    trackSignUp('cloud_signup_started', 'email')

    // a server that shows links in the UI in place of email returns the verification link, and the sign-up continues there
    if (data.verificationUrl) {
      window.location.assign(data.verificationUrl)
      return
    }

    submitted.value = true
  } catch (error: unknown) {
    displayAlert(error instanceof Error ? error.message : 'Something went wrong. Try again.')
  } finally {
    loading.value = false
    turnstile.reset()
  }
}

function displayAlert(text: string) {
  toast.add({
    severity: 'error',
    summary: 'Error',
    detail: text,
    life: 10000
  })
}
</script>

<style scoped>
.signup-terms {
  max-width: 20rem;
  margin: 1rem auto 0;
  text-align: center;
  font-size: 0.75rem;
  line-height: 1.5;
  color: var(--lp-text-muted);
}

.signup-terms a {
  color: inherit;
  text-decoration: underline;
}

.signup-terms a:hover {
  color: var(--lp-text);
}

.signup-challenge {
  display: flex;
  justify-content: center;
  min-height: 65px;
  margin: 0 0 1rem;
}
</style>
