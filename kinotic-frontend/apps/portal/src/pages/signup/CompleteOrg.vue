<template>
  <SignUpModalShell :label="modalLabel" :organization-name="orgName">
    <div v-if="!token" class="login-form">
      <div class="text-center py-8">
        <span class="login-status-icon pi pi-exclamation-triangle"></span>
        <h2 class="signup-title">Missing registration token</h2>
        <p class="my-1 leading-normal">
          Open this page from the link your identity provider sent you, or
          <router-link to="/signup" class="login-link">start a new sign-up</router-link>.
        </p>
      </div>
    </div>

    <div v-else-if="step === 'connect'" class="login-form">
      <div class="text-center pt-4 pb-2">
        <span class="login-icon-badge">
          <span class="pi pi-github"></span>
        </span>
        <h2 class="signup-title">Your organization is ready</h2>
        <p class="mx-auto mb-6 max-w-96 leading-normal">
          Almost there! One quick trip to GitHub to install the Kinotic app — then your projects will have a home.
        </p>
        <h3 class="mx-auto mb-2 max-w-104 text-left text-[0.95rem] font-semibold">Why the extra trip?</h3>
        <ul class="mx-auto mb-6 max-w-104 list-disc pl-5 text-left leading-normal space-y-2">
          <li>Signing in proved who you are — installing the app is what authorizes repository access.</li>
          <li>Kinotic uses that access to create and manage the GitHub repositories that back your projects.</li>
          <li>Heads up: GitHub may ask you to confirm access — a code emailed to you (subject "Sudo email verification code") or your usual two-factor prompt. That's a standard GitHub security check.</li>
        </ul>
        <Message v-if="connectError" severity="error" :closable="false" class="mb-4 text-left">
          {{ connectError }} You can link GitHub later from Organization settings.
        </Message>
        <Button
          label="Continue to GitHub"
          icon="pi pi-arrow-right"
          icon-pos="right"
          class="login-submit"
          :loading="connecting"
          @click="continueToGithub"
        />
        <a v-if="connectError" href="#" class="login-link mt-4 inline-block" @click.prevent="KINOTIC_UI.navigate('/')">Continue without GitHub</a>
      </div>
    </div>

    <div v-else class="login-form">
      <!-- The organizations the identity that just signed up already signs in to, for a person who meant to sign in -->
      <div v-if="organizationChoices.length > 0" class="login-choices">
        <p class="login-choices__hint">
          This account already belongs to {{ organizationChoices.length === 1 ? 'an organization' : 'these organizations' }}.
          Sign in, or create another organization below.
        </p>
        <Button
          v-for="choice in organizationChoices"
          :key="choice.id"
          :label="choice.name"
          class="login-submit login-choices__choice"
          severity="secondary"
          @click="signInTo(choice.id)"
        />
        <div class="login-divider"><span>or</span></div>
      </div>

      <h2 class="signup-title">Choose your organization name</h2>
      <p class="login-form__subtitle">
        Welcome! Name your new organization to finish signing up.
      </p>

      <div class="login-form__step">
        <InputText
          ref="orgName"
          v-model="orgName"
          class="login-input"
          placeholder="Organization name"
          :invalid="orgNameError !== null"
          :aria-describedby="orgNameError ? 'org-name-error' : undefined"
          @keyup.enter="focusNext('orgDescription')"
        />
        <small v-if="orgNameError" id="org-name-error" class="login-field-error">{{ orgNameError }}</small>

        <InputText
          ref="orgDescription"
          v-model="orgDescription"
          class="login-input"
          placeholder="Description (optional)"
          @keyup.enter="handleSubmit"
        />

        <Message v-if="formError" severity="error" :closable="false" class="mb-4">{{ formError }}</Message>
        <Button
          label="Create organization"
          class="login-submit"
          :loading="loading"
          @click="handleSubmit"
        />
      </div>
    </div>
  </SignUpModalShell>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref, useTemplateRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import InputText from 'primevue/inputtext'
import Button from 'primevue/button'
import Message from 'primevue/message'

import { KINOTIC_UI } from '@/IKinoticUI'
import { Kinotic } from '@kinotic-ai/core'
import { KinoticStates } from '@/states/index'
import { type IUserState } from '@/states/IUserState'
import { apiUrl, readAuthError } from '@kinotic-ai/frontend-common'
import SignUpModalShell from '@/components/SignUpModalShell.vue'
import { useSignUpAnalytics } from '@/composables/useSignUpAnalytics'
import { collectAdAttribution } from '@/composables/useAdAttribution'
import { requiresGitHubLink } from '@/util/repositoryHost'
import type { CompleteOrgRequest } from '@kinotic-ai/management-api'
import { loadOrganizationChoices, type OrganizationChoice, organizationLoginPath } from '@/pages/login/organizationLogin'

/**
 * Lands here after a sign-up registration's callback, `/api/auth/org/login/social/callback/:configId`, redirects with `?token=<verificationToken>&provider=<key>`
 * (a {@code PendingRegistration}). The organizations the identity already signs in to, if any, are offered first, so a
 * person who meant to sign in goes to one of their logins instead. The user supplies an org name; we POST to
 * `/api/auth/org/signup/social/complete`, the backend creates the Organization + admin ParticipantIdentity and
 * establishes the browser session, which we then use to open the realtime connection. For a founder who
 * signed up with GitHub, a "Connect GitHub" step then explains the repository-access authorization before
 * sending the tab into the GitHub App install, so the new org's projects go to their GitHub account. Any
 * other founder sees that step only on a deployment that keeps repositories on GitHub alone, and otherwise
 * goes to the landing page, where Kinotic hosts their projects' repositories.
 */
const orgName = ref('')
const orgDescription = ref('')
const loading = ref(false)
const step = ref<'form' | 'connect'>('form')
const connecting = ref(false)
const organizationChoices = ref<OrganizationChoice[]>([])
const orgNameError = ref<string | null>(null)
// what the server or the network answered the last submit with
const formError = ref<string | null>(null)
const connectError = ref<string | null>(null)

const { trackSignUp } = useSignUpAnalytics()

// Looked up while the visitor fills in the form, and sent with the request that creates the organization so the
// management server can report the sign-up to Meta; never rejects.
const adAttribution = collectAdAttribution()
const userState: IUserState = KinoticStates.getUserState()
const route = useRoute()
const router = useRouter()

const orgNameInput = useTemplateRef<any>('orgName')
const orgDescriptionInput = useTemplateRef<any>('orgDescription')
const inputRefs: Record<string, { readonly value: any }> = {
  orgName: orgNameInput,
  orgDescription: orgDescriptionInput,
}

const token = computed<string | null>(() => {
  const t = route.query.token ?? new URLSearchParams(window.location.search).get('token')
  return typeof t === 'string' && t.length > 0 ? t : null
})

const modalLabel = computed(() => !token.value ? 'Missing registration token'
                                : step.value === 'connect' ? 'Your organization is ready' : 'Choose your organization name')

watch(orgName, () => {
  orgNameError.value = null
  formError.value = null
})

onMounted(async () => {
  if (token.value) {
    nextTick(() => focusNext('orgName'))
    // the sign-up proceeds without the offer when it cannot be loaded
    organizationChoices.value = (await loadOrganizationChoices()) ?? []
  }
})

function signInTo(organizationId: string) {
  router.push(organizationLoginPath(organizationId))
}

function focusNext(refName: string) {
  const el = inputRefs[refName]?.value as any
  el?.$el?.querySelector?.('input')?.focus?.() ?? el?.focus?.()
}

async function handleSubmit() {
  const tokenValue = token.value
  if (!tokenValue) return
  const orgNameValue = orgName.value.trim()
  if (!orgNameValue) {
    orgNameError.value = 'Enter a name for your organization'
    focusNext('orgName')
    return
  }

  formError.value = null
  loading.value = true
  try {
    const req: CompleteOrgRequest = {
      token: tokenValue,
      orgName: orgNameValue,
      orgDescription: orgDescription.value.trim() || null,
    }
    const res = await fetch(apiUrl('/api/auth/org/signup/social/complete'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify({ ...req, adAttribution: await adAttribution })
    })
    if (!res.ok) {
      formError.value = await readAuthError(res, 'Could not create organization')
      return
    }
    trackSignUp('cloud_signup_completed', 'social')
    // The org and admin user are created and the session established; connect with it.
    await userState.login()
    // any other founder links GitHub here only where it is the one host this deployment keeps repositories on
    if (route.query.provider === 'github' || await requiresGitHubLink().catch(() => false)) {
      // Explain the second GitHub round-trip (repository access) before redirecting —
      // landing on GitHub again unannounced right after authorizing reads as an error.
      step.value = 'connect'
    } else {
      await KINOTIC_UI.navigate('/')
    }
  } catch (err) {
    formError.value = err instanceof Error ? err.message : 'Sign-up failed'
  } finally {
    loading.value = false
  }
}

/**
 * Sends the tab to the GitHub App install page with the landing page as the
 * return destination, so the new org can create projects immediately.
 */
async function continueToGithub(): Promise<void> {
  connecting.value = true
  try {
    // Full-tab redirect — a popup can't work here: after the round-trip through
    // github.com, COOP severs window.opener (see NewProjectSidebar.linkGitHub).
    // startInstall requires the org-scoped session userState.login() just opened.
    const url = await Kinotic.githubAppInstallations.startInstall('/')
    window.location.href = url
  } catch (err) {
    // Signup must never dead-end here: the step offers retrying and continuing without GitHub
    connectError.value = err instanceof Error ? err.message : 'Could not start the GitHub install.'
    connecting.value = false
  }
}
</script>
