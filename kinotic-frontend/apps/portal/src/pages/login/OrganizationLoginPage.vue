<template>
  <AuthPageShell>
    <div class="login-form">
      <div class="login-organization">
        <span class="login-organization__label">Signing in to</span>
        <span class="login-organization__name">{{ organizationName }}</span>
        <a href="#" class="login-link login-organization__switch" @click.prevent="switchOrganization">
          Not your organization?
        </a>
      </div>

      <template v-if="unknown">
        <p class="login-unknown">We can't find an organization called <strong>{{ organizationName }}</strong>.</p>
      </template>
      <template v-else>
        <div v-if="oidcProviders.length > 0" class="login-providers">
          <SocialAuthButton
            v-for="provider in oidcProviders"
            :key="provider.id"
            :provider="provider.provider!"
            :action="startUrl(provider.id)"
            intent="sign-in"
          />
          <div v-if="passwordSignIn" class="login-divider"><span>or</span></div>
        </div>

        <!-- Single-step email + password; the login answers a generic 401, so this form
             exposes no user-existence oracle. -->
        <div v-if="passwordSignIn" class="login-form__step">
          <IconField class="login-field">
            <InputText
              ref="emailInput"
              v-model="email"
              class="login-input"
              placeholder="Email"
              type="email"
              @keyup.enter="focusPasswordInput"
            />
          </IconField>

          <IconField class="login-field login-field--last">
            <Password
              ref="passwordInput"
              v-model="password"
              input-class="login-password-input"
              class="login-password"
              placeholder="Password"
              toggleMask
              :feedback="false"
              @keyup.enter="handleSubmit"
            />
          </IconField>

          <Button
            label="Sign in"
            class="login-submit"
            :loading="loading"
            @click="handleSubmit"
          />
        </div>
      </template>

      <div class="login-signup-link">
        <span>New to Kinotic?</span>
        <router-link to="/signup">Sign up</router-link>
      </div>
    </div>
  </AuthPageShell>
</template>

<script setup lang="ts">
import { computed, nextTick, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import InputText from 'primevue/inputtext'
import Password from 'primevue/password'
import Button from 'primevue/button'
import IconField from 'primevue/iconfield'
import { useToast } from 'primevue/usetoast'

import { KINOTIC_UI } from '@/IKinoticUI'
import { KinoticStates } from '@/states'
import { type IUserState } from '@/states/IUserState'
import { createDebug } from '@kinotic-ai/frontend-common'
import { apiUrl, postCredentials } from '@kinotic-ai/frontend-common'
import { AuthPageShell } from '@kinotic-ai/frontend-common'
import { SocialAuthButton } from '@kinotic-ai/frontend-common'
import { findOrganization, forgetOrganization, type LoginProvider, organizationLoginPath, rememberedOrganization, UNKNOWN_ORGANIZATION_STATE } from '@/pages/login/organizationLogin'

const debug = createDebug('login')

const PROVIDERS_UNAVAILABLE = 'Something went wrong. Refresh the page and try again.'

const props = defineProps<{ organizationId: string }>()

const email = ref<string>('')
const password = ref<string>('')
const loading = ref<boolean>(false)
const unknown = ref<boolean>(false)
const organizationName = ref<string>(props.organizationId)
const providers = ref<LoginProvider[]>([])
const passwordSignIn = computed(() => providers.value.some(provider => provider.type === 'PASSWORD'))
const oidcProviders = computed(() => providers.value.filter(provider => provider.type === 'OIDC'))

const emailInput = ref<any>()
const passwordInput = ref<any>()

const toast = useToast()
const userState: IUserState = KinoticStates.getUserState()

const route = useRoute()
const router = useRouter()

// the router reuses this page when a name in its path is replaced by the organization's id
watch(() => props.organizationId, () => void loadProviders(), { immediate: true })

// each load takes the next number, so a load that a newer one or leaving the page replaced changes nothing
let currentLoad = 0
onUnmounted(() => { currentLoad++ })

/**
 * The gateway endpoint that starts a sign-in through one of the organization's configurations,
 * carrying the router guard's `referer` so the gateway can send the browser back there. The
 * password path navigates client side, but a provider sign-in leaves the SPA entirely and returns
 * through a gateway redirect.
 */
function startUrl(configurationId: string): string {
  const url = apiUrl(`/api/auth/org/login/${encodeURIComponent(props.organizationId)}/start/${encodeURIComponent(configurationId)}`)
  const referer = route.query.referer as string | undefined
  return referer ? `${url}?referer=${encodeURIComponent(referer)}` : url
}

async function loadProviders() {
  const load = ++currentLoad
  organizationName.value = props.organizationId
  unknown.value = false
  providers.value = []
  try {
    // the path names the organization by its id, or by its name as a person typed it
    const organization = await findOrganization(props.organizationId)
    if (load !== currentLoad) {
      return
    }
    if (organization === null) {
      await unknownOrganization()
      return
    }
    organizationName.value = organization.name
    if (organization.id !== props.organizationId) {
      await router.replace({ path: organizationLoginPath(organization.id), query: route.query })
      return
    }
    const res = await fetch(apiUrl(`/api/auth/org/login/${encodeURIComponent(props.organizationId)}/providers`),
                            { credentials: 'same-origin' })
    if (load !== currentLoad) {
      return
    }
    if (res.status === 404) {
      await unknownOrganization()
    } else if (!res.ok) {
      debug('Provider list returned %d', res.status)
      displayError(PROVIDERS_UNAVAILABLE)
    } else {
      const data = await res.json()
      if (Array.isArray(data)) providers.value = data
      if (passwordSignIn.value) {
        // the form renders once the list says it is offered
        await nextTick()
        focusEmailInput()
      }
    }
  } catch (err) {
    debug('Failed to load providers: %O', err)
    if (load === currentLoad) {
      displayError(PROVIDERS_UNAVAILABLE)
    }
  }
}

async function unknownOrganization() {
  if (props.organizationId === rememberedOrganization()) {
    // a remembered organization that no longer exists would pull every visit to /login back
    // here, so it is forgotten and the landing page told, through the history state, what was
    // remembered; the page stays put for a typed organization, which answers a typo in place
    forgetOrganization()
    await router.replace({ path: '/login', query: route.query, state: { [UNKNOWN_ORGANIZATION_STATE]: props.organizationId } })
  } else {
    unknown.value = true
  }
}

async function handleSubmit() {
  if (!email.value) {
    displayError('Enter your email address.')
    return
  }
  if (!password.value) {
    displayError('Enter your password.')
    return
  }
  loading.value = true
  try {
    await postCredentials(`/api/auth/org/login/${encodeURIComponent(props.organizationId)}`, email.value, password.value)
    // Open the realtime connection, authenticated by the freshly set session cookie.
    await userState.login()
    const referer = (route.query.referer as string | undefined) || '/'
    await KINOTIC_UI.navigate(referer)
  } catch (err) {
    const message = err instanceof Error ? err.message : 'Wrong email or password.'
    displayError(message)
    password.value = ''
  } finally {
    loading.value = false
  }
}

// forgotten first, so the landing page stays put instead of returning the browser here
function switchOrganization() {
  forgetOrganization()
  router.push({ path: '/login', query: route.query })
}

function focusEmailInput() {
  const input = emailInput.value
  input?.$el?.focus?.() ?? input?.focus?.()
}

function focusPasswordInput() {
  const input = passwordInput.value
  const inner = input?.$el?.querySelector('input[type="password"]') ?? input?.$el?.querySelector('input')
  inner?.focus?.()
}

function displayError(text: string) {
  toast.add({ severity: 'error', summary: 'Error', detail: text, life: 10000 })
}
</script>

<style scoped>
.login-form {
  margin-top: 1rem;
}

.login-organization {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.25rem;
  margin-bottom: 2rem;
  color: var(--lp-text);
}

.login-organization__label {
  font-size: 0.8125rem;
  text-transform: uppercase;
  letter-spacing: 0.08em;
}

.login-organization__name {
  font-size: 1.25rem;
  font-weight: 600;
}

.login-organization__switch {
  font-size: 0.875rem;
}

.login-unknown {
  margin: 0 0 1.5rem;
  text-align: center;
  color: var(--lp-text);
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

.login-signup-link {
  flex-direction: row;
  justify-content: center;
  gap: 0.375rem;
  margin-top: 1rem;
  font-size: 1rem;
  color: var(--lp-text);
}
</style>
