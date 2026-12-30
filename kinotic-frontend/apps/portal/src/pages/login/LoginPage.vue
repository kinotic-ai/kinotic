<template>
  <AuthPageShell>
    <div class="login-form">
      <!-- Finding an organization takes the place of the ways to sign in, until it is done or dismissed -->
      <template v-if="!finding">
        <div v-if="providers.length > 0" class="login-providers">
          <SocialAuthButton
            v-for="provider in providers"
            :key="provider"
            :provider="provider"
            :action="socialStartUrl(provider)"
            intent="sign-in"
          />
          <div class="login-divider"><span>or</span></div>
        </div>

        <!-- The organizations a social sign-in found the identity signs in to; the person picks one. -->
        <div v-if="organizationChoices.length > 0" class="login-choices">
          <p class="login-choices__hint">You have more than one organization. Pick one.</p>
          <Button
            v-for="choice in organizationChoices"
            :key="choice.id"
            :label="choice.name"
            class="login-submit login-choices__choice"
            severity="secondary"
            @click="continueTo(choice.id)"
          />
          <div class="login-divider"><span>or</span></div>
        </div>

        <!-- A login is addressed to an organization: its page, /login/<organization>, offers the
             methods that organization's login supports. -->
        <div class="login-form__step">
          <IconField class="login-field login-field--last">
            <InputText
              ref="organizationInput"
              v-model="organization"
              class="login-input"
              placeholder="Organization"
              autocapitalize="none"
              autocorrect="off"
              spellcheck="false"
              @keyup.enter="continueToOrganization"
            />
          </IconField>

          <Button
            label="Continue"
            class="login-submit"
            @click="continueToOrganization"
          />
        </div>
      </template>

      <div class="login-find">
        <!-- The organizations a server that shows links in the UI answered with, in place of an email -->
        <div v-if="foundOrganizations !== null" class="login-find__found">
          <p v-if="foundOrganizations.length === 0" class="login-find__hint">We didn't find any organizations for this email.</p>
          <template v-else>
            <p class="login-find__hint">This email can sign in to:</p>
            <a v-for="found in foundOrganizations" :key="found.loginUrl" :href="found.loginUrl" class="login-link">{{ found.name }}</a>
          </template>
        </div>
        <a v-if="!finding" href="#" class="login-link" @click.prevent="finding = true; foundOrganizations = null">Don't know your organization?</a>
        <template v-else>
          <p class="login-find__hint">
            {{ showLinksInUI ? 'Enter your email and we\'ll show your organizations.' : 'Enter your email and we\'ll send you your organizations.' }}
          </p>
          <IconField class="login-field login-field--last">
            <InputText
              ref="emailInput"
              v-model="email"
              class="login-input"
              placeholder="Email"
              type="email"
              @keyup.enter="findOrganizations"
            />
          </IconField>
          <!-- The Cloudflare Turnstile challenge the server requires with the request, when it names a site -->
          <div v-if="turnstile.siteKey.value" ref="turnstileEl" class="login-find__challenge"></div>
          <Button
            :label="showLinksInUI ? 'Find my organizations' : 'Email me my organizations'"
            class="login-submit"
            severity="secondary"
            :loading="sending"
            :disabled="turnstile.siteKey.value !== null && !turnstile.token.value"
            @click="findOrganizations"
          />
          <a href="#" class="login-link login-find__back" @click.prevent="finding = false">Back to sign in</a>
        </template>
      </div>

      <div class="login-signup-link">
        <span>New to Kinotic?</span>
        <router-link to="/signup">Sign up</router-link>
      </div>
    </div>
  </AuthPageShell>
</template>

<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import InputText from 'primevue/inputtext'
import Button from 'primevue/button'
import IconField from 'primevue/iconfield'
import { useToast } from 'primevue/usetoast'

import { createDebug } from '@kinotic-ai/frontend-common'
import { apiUrl, readAuthError } from '@kinotic-ai/frontend-common'
import { AuthPageShell } from '@kinotic-ai/frontend-common'
import { SocialAuthButton } from '@kinotic-ai/frontend-common'
import { useTurnstile } from '@/composables/useTurnstile'
import { loadOrganizationChoices, type OrganizationChoice, findTypedOrganization, organizationLoginPath, rememberedOrganization, UNKNOWN_ORGANIZATION_STATE } from '@/pages/login/organizationLogin'
import { emailNotVerifiedMessage, providerDisplayName } from '@kinotic-ai/frontend-common'

const debug = createDebug('login')

const organization = ref<string>('')
const email = ref<string>('')
const finding = ref<boolean>(false)
const sending = ref<boolean>(false)
// whether the find route answers with the organizations in place of an email
const showLinksInUI = ref<boolean>(false)
const foundOrganizations = ref<{ name: string, loginUrl: string }[] | null>(null)
const turnstileEl = ref<HTMLElement | null>(null)
const turnstile = useTurnstile(turnstileEl)
const providers = ref<string[]>([])
const organizationChoices = ref<OrganizationChoice[]>([])

const organizationInput = ref<any>()
const emailInput = ref<any>()

const toast = useToast()

const route = useRoute()
const router = useRouter()

onMounted(() => {
  const remembered = rememberedOrganization()
  // a returning browser goes straight to the organization it last signed in to, unless a failed
  // sign-in or a choice of organizations must be shown here
  if (remembered !== null && urlParam('error') === null) {
    router.replace({ path: organizationLoginPath(remembered), query: route.query })
  } else {
    void consumeUrlError()
    const unknown = unknownOrganization()
    if (unknown !== null) {
      displayError(`We can't find an organization called ${unknown}.`)
    }
    organization.value = remembered ?? unknown ?? ''
    nextTick(() => focus(organizationInput))
    // the buttons appear when the list arrives, so a server slow to answer does not hold up the form
    void loadProviders()
  }
})

watch(finding, open => {
  if (open) {
    nextTick(() => focus(emailInput))
    void presentChallenge()
  } else {
    turnstile.dismiss()
  }
})

// The find route is open to anyone, so the server may require a Turnstile token with the request
async function presentChallenge() {
  try {
    const challenge = await turnstile.present('/api/auth/org/login/find')
    showLinksInUI.value = challenge.showLinksInUI === true
  } catch (err) {
    debug('Failed to present the challenge: %O', err)
    displayError('Something went wrong. Refresh the page and try again.')
  }
}

/**
 * The gateway endpoint that starts a social login, carrying the router guard's `referer` so the
 * gateway can send the browser back there. The password path navigates client side, but a social
 * login leaves the SPA entirely and returns through a gateway redirect.
 */
function socialStartUrl(provider: string): string {
  const url = apiUrl('/api/auth/org/login/social/start/' + provider)
  const referer = route.query.referer as string | undefined
  return referer ? `${url}?referer=${encodeURIComponent(referer)}` : url
}

/**
 * Every auth flow (login, signup, invite) redirects here with ?error=<code> on failure. A social sign-in
 * that found the identity signs in to several organizations left their ids in the session, and the page
 * offers them instead of an error.
 */
async function consumeUrlError() {
  const error = urlParam('error')
  if (!error) return
  const provider = urlParam('provider')

  // Clean the query string so a refresh doesn't replay the error; the referer stays, for the login
  // the person starts next from here.
  const newQuery = { ...route.query }
  delete newQuery.error
  delete newQuery.provider
  router.replace({ query: newQuery })

  if (error !== 'multiple_organizations') {
    displayError(errorCodeToMessage(error, provider))
  } else {
    const choices = await loadOrganizationChoices()
    if (choices === null) {
      displayError('Something went wrong. Sign in again.')
    } else if (choices.length === 0) {
      displayError(errorCodeToMessage(error, provider))
    } else {
      organizationChoices.value = choices
    }
  }
}

/**
 * The remembered organization the organization page sent the browser back from because it no longer
 * exists, or null when the page was reached any other way.
 */
function unknownOrganization(): string | null {
  const name = window.history.state?.[UNKNOWN_ORGANIZATION_STATE]
  return typeof name === 'string' && name ? name : null
}

function urlParam(name: string): string | null {
  return (route.query[name] as string | undefined) ?? new URLSearchParams(window.location.search).get(name)
}

function errorCodeToMessage(code: string, provider: string | null): string {
  switch (code) {
    case 'no_user':                return noUserMessage(provider)
    case 'multiple_organizations': return 'You took too long to pick. Sign in again.'
    case 'user_disabled':          return 'Your account is turned off. Ask an admin to turn it back on.'
    case 'email_not_verified':     return emailNotVerifiedMessage(provider)
    case 'state_mismatch':         return 'Something went wrong. Try again.'
    case 'access_denied':          return 'You said no to Kinotic. Try again if you want to sign in.'
    case 'signup_failed':          return 'Something went wrong. Try again.'
    case 'exchange_failed':
    case 'provisioning_failed':
    case 'lookup_failed':
    case 'invalid_callback':
    case 'invalid_token':          return 'Something went wrong. Try again.'
    default:                       return `Something went wrong (${code}). Try again.`
  }
}

function noUserMessage(provider: string | null): string {
  const account = provider ? `your ${providerDisplayName(provider)} account` : 'that account'
  return `We don't know ${account}. Sign in the way you signed up, or make a new organization.`
}

async function loadProviders() {
  try {
    const res = await fetch(apiUrl('/api/auth/org/login/providers'), { credentials: 'same-origin' })
    if (!res.ok) {
      debug('Provider list returned %d', res.status)
      return
    }
    const data = await res.json()
    if (Array.isArray(data)) providers.value = data
  } catch (err) {
    debug('Failed to load providers: %O', err)
  }
}

// each submission takes the next number, so a lookup that a newer submission or leaving the page replaced changes nothing
let currentSubmission = 0
onUnmounted(() => { currentSubmission++ })

async function continueToOrganization() {
  const typed = organization.value.trim()
  if (!typed) {
    displayError('Enter your organization.')
    return
  }
  const submission = ++currentSubmission
  try {
    const found = await findTypedOrganization(typed)
    if (submission === currentSubmission) {
      // the organization's page answers what names no organization
      continueTo(found?.id ?? typed)
    }
  } catch (err) {
    debug('Failed to find the organization %s: %O', typed, err)
    if (submission === currentSubmission) {
      displayError('Something went wrong. Refresh the page and try again.')
    }
  }
}

function continueTo(organization: string) {
  router.push({ path: organizationLoginPath(organization), query: route.query })
}

async function findOrganizations() {
  if (!email.value) {
    displayError('Enter your email address.')
    return
  }
  sending.value = true
  try {
    const res = await fetch(apiUrl('/api/auth/org/login/find'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: email.value, turnstileToken: turnstile.token.value || undefined })
    })
    if (!res.ok) {
      throw new Error(await readAuthError(res, 'We couldn\'t send the email. Try again.'))
    }
    if (res.status === 200) {
      foundOrganizations.value = (await res.json()).organizations ?? []
    } else {
      toast.add({ severity: 'success', summary: 'Email sent', detail: `Check ${email.value} for a list of your organizations.`, life: 10000 })
    }
    finding.value = false
  } catch (err) {
    displayError(err instanceof Error ? err.message : 'We couldn\'t send the email. Try again.')
  } finally {
    sending.value = false
    turnstile.reset()
  }
}

function focus(input: { value?: any }) {
  const el = input.value
  el?.$el?.focus?.() ?? el?.focus?.()
}

function displayError(text: string) {
  toast.add({ severity: 'error', summary: 'Error', detail: text, life: 10000 })
}
</script>

<style scoped>
.login-form {
  margin-top: 1rem;
}

.login-providers {
  margin: 0 0 3.25rem;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.login-divider {
  margin: 1.5rem 0 0;
  font-size: 0.75rem;
  text-transform: uppercase;
}

.login-field--last {
  margin-bottom: 1.5rem;
}

/* Chrome paints autofilled fields yellow; keep them on the input surface. */
.login-form :deep(input:-webkit-autofill) {
  box-shadow: 0 0 0 1000px var(--lp-input-bg) inset;
  -webkit-text-fill-color: var(--lp-input-color);
}

.login-find {
  margin-top: 1.5rem;
  font-size: 0.9375rem;
  text-align: center;
}

.login-find__hint {
  margin: 0 0 1rem;
  color: var(--lp-text);
}

.login-find__back {
  display: block;
  margin-top: 1.25rem;
}

.login-find__found {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  margin-bottom: 1rem;
}

.login-find__challenge {
  display: flex;
  justify-content: center;
  min-height: 65px;
  margin: 0 0 1rem;
}

.login-signup-link {
  flex-direction: row;
  justify-content: center;
  gap: 0.375rem;
  margin-top: 1.5rem;
  font-size: 1rem;
  color: var(--lp-text);
}
</style>
