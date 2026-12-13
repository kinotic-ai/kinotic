<template>
  <AuthPageShell>
    <div v-if="!submitted" class="login-form">
      <h2 class="signup-title">Create your organization</h2>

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
          We've sent a verification link to
        </p>
        <p class="mt-1 mb-4 font-semibold break-all">{{ request.email }}</p>
        <p class="my-1 leading-normal">
          Click the link to enter your name, name your organization and finish setting up.
        </p>
        <p class="mt-4 leading-normal text-muted-color text-sm">
          The link expires in 24 hours.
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

import { apiUrl } from '@kinotic-ai/frontend-common'
import { AuthPageShell } from '@kinotic-ai/frontend-common'
import { SocialAuthButton } from '@kinotic-ai/frontend-common'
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
  void presentChallenge()
})

// The sign-up route is open to anyone and sends mail, so the server may require a Turnstile token with the request:
// GET names the site whose challenge the page presents, or nothing when the deployment requires none
async function presentChallenge() {
  let siteKey: string | null = null
  try {
    const res = await fetch(apiUrl('/api/auth/org/signup'), { credentials: 'same-origin' })
    const data = res.ok ? await res.json() : {}
    siteKey = typeof data?.turnstileSiteKey === 'string' ? data.turnstileSiteKey : null
  } catch (err) {
    debug('Failed to load the sign-up challenge: %O', err)
  }
  try {
    await turnstile.present(siteKey)
  } catch (err) {
    debug('Failed to present the challenge: %O', err)
    displayAlert('Could not load the verification. Please try again later.')
  }
}

async function handleSubmit() {
  request.value.email = request.value.email.trim()

  if (!request.value.email || !request.value.email.includes('@')) {
    displayAlert('Please enter a valid email address')
    return
  }

  loading.value = true
  try {
    const response = await fetch(apiUrl('/api/auth/org/signup'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ ...request.value, turnstileToken: turnstile.token.value || undefined }),
    })

    const data = await response.json()

    if (!response.ok) {
      displayAlert(data.error || 'Sign-up failed')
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
    displayAlert(error instanceof Error ? error.message : 'Sign-up failed')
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
.signup-challenge {
  display: flex;
  justify-content: center;
  min-height: 65px;
  margin: 0 0 1rem;
}
</style>
