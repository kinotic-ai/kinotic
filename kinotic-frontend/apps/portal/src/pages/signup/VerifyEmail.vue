<template>
  <SignUpModalShell :label="request.token ? 'Choose your organization name' : 'Missing verification token'"
                    :organization-name="request.orgName" :person-name="request.displayName">
    <div v-if="!request.token" class="login-form">
      <div class="text-center py-8">
        <span class="login-status-icon pi pi-exclamation-triangle"></span>
        <h2 class="signup-title">Missing verification token</h2>
        <p class="my-1 leading-normal">
          Open this page from the link in your verification email, or
          <router-link to="/signup" class="login-link">start a new sign-up</router-link>.
        </p>
      </div>
    </div>

    <div v-else class="login-form">
      <div class="login-form__step">
        <h2 class="signup-title">Choose your organization name</h2>
        <p class="login-form__subtitle">Enter your name, name your organization and set a password to finish.</p>

        <div class="login-field">
          <InputText
            ref="displayNameInput"
            v-model="request.displayName"
            class="login-input"
            placeholder="Your name"
            :invalid="errors.displayName !== null"
            :aria-describedby="errors.displayName ? 'display-name-error' : undefined"
            @keyup.enter="focusOrgName"
          />
        </div>
        <small v-if="errors.displayName" id="display-name-error" class="login-field-error">{{ errors.displayName }}</small>

        <div class="login-field">
          <InputText
            ref="orgNameInput"
            v-model="request.orgName"
            class="login-input"
            placeholder="Organization name"
            :invalid="errors.orgName !== null"
            :aria-describedby="errors.orgName ? 'org-name-error' : undefined"
            @keyup.enter="focusPassword"
          />
        </div>
        <small v-if="errors.orgName" id="org-name-error" class="login-field-error">{{ errors.orgName }}</small>

        <SetPasswordFields
          ref="passwordFields"
          v-model:password="request.password"
          v-model:confirm="confirmPassword"
          @submit="handleSubmit"
        />
        <small v-if="errors.password" class="login-field-error" role="alert">{{ errors.password }}</small>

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
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import type { SignUpCompleteRequest } from '@kinotic-ai/management-api'

import SignUpModalShell from '@/components/SignUpModalShell.vue'
import { useSignUpAnalytics } from '@/composables/useSignUpAnalytics'
import { collectAdAttribution } from '@/composables/useAdAttribution'
import SetPasswordFields from '@/components/SetPasswordFields.vue'
import { apiUrl, readAuthError } from '@kinotic-ai/frontend-common'
import { KINOTIC_UI } from '@/IKinoticUI'
import { KinoticStates } from '@/states/index'
import { type IUserState } from '@/states/IUserState'

const { trackSignUp } = useSignUpAnalytics()

// Looked up while the visitor fills in the form, and sent with the request that creates the organization so the
// management server can report the sign-up to Meta; never rejects.
const adAttribution = collectAdAttribution()
const userState: IUserState = KinoticStates.getUserState()
const route = useRoute()

const request = ref<SignUpCompleteRequest>({
  token: (route.query.token as string) || '',
  displayName: '',
  orgName: '',
  password: '',
})
const confirmPassword = ref('')
const loading = ref(false)
// what is wrong with each field, found when the form is submitted
const errors = reactive<{ displayName: string | null, orgName: string | null, password: string | null }>({
  displayName: null,
  orgName: null,
  password: null,
})
// what the server or the network answered the last submit with
const formError = ref<string | null>(null)

const displayNameInput = ref<InstanceType<typeof InputText>>()
const orgNameInput = ref<InstanceType<typeof InputText>>()
const passwordFields = ref<InstanceType<typeof SetPasswordFields>>()

watch(() => request.value.displayName, () => { errors.displayName = null; formError.value = null })
watch(() => request.value.orgName, () => { errors.orgName = null; formError.value = null })
watch([() => request.value.password, confirmPassword], () => { errors.password = null; formError.value = null })

onMounted(() => {
  if (request.value.token) {
    focusDisplayName()
  }
})

function focusDisplayName() {
  (displayNameInput.value as any)?.$el?.focus()
}

function focusOrgName() {
  (orgNameInput.value as any)?.$el?.focus()
}

function focusPassword() {
  passwordFields.value?.focus()
}

async function handleSubmit() {
  request.value.displayName = request.value.displayName.trim()
  request.value.orgName = request.value.orgName.trim()
  errors.displayName = request.value.displayName ? null : 'Enter your name'
  errors.orgName = request.value.orgName ? null : 'Enter a name for your organization'
  errors.password = !request.value.password ? 'Enter a password'
                  : request.value.password !== confirmPassword.value ? 'Passwords do not match' : null
  if (errors.displayName || errors.orgName || errors.password) {
    if (errors.displayName) focusDisplayName()
    else if (errors.orgName) focusOrgName()
    else focusPassword()
    return
  }

  formError.value = null
  loading.value = true
  try {
    const response = await fetch(apiUrl('/api/auth/org/signup/complete'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify({ ...request.value, adAttribution: await adAttribution }),
    })

    if (!response.ok) {
      formError.value = await readAuthError(response, 'Sign-up failed')
      return
    }

    trackSignUp('cloud_signup_completed', 'email')
    // The org, admin user, and browser session are created; connect with it and go to the app.
    await userState.login()
    await KINOTIC_UI.navigate('/')
  } catch (error: unknown) {
    formError.value = error instanceof Error ? error.message : 'Sign-up failed'
  } finally {
    loading.value = false
  }
}
</script>
