<template>
  <SignUpModalShell label="Choose your organization name" :organization-name="request.orgName" :person-name="request.displayName">
    <div class="login-form">
      <!-- Password form -->
      <div class="login-form__step">
        <h2 class="signup-title">Choose your organization name</h2>
        <p class="login-form__subtitle">Enter your name, name your organization and set a password to finish.</p>

        <div class="login-field">
          <InputText
            v-model="request.displayName"
            class="login-input"
            placeholder="Your name"
            @keyup.enter="focusOrgName"
          />
        </div>

        <div class="login-field">
          <InputText
            ref="orgNameInput"
            v-model="request.orgName"
            class="login-input"
            placeholder="Organization name"
            @keyup.enter="focusPassword"
          />
        </div>

        <SetPasswordFields
          ref="passwordFields"
          v-model:password="request.password"
          v-model:confirm="confirmPassword"
          @submit="handleSubmit"
        />

        <Button
          label="Create organization"
          class="login-submit"
          :loading="loading"
          :disabled="!canSubmit"
          @click="handleSubmit"
        />
      </div>
    </div>
  </SignUpModalShell>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import { useToast } from 'primevue/usetoast'
import type { SignUpCompleteRequest } from '@kinotic-ai/management-api'

import SignUpModalShell from '@/components/SignUpModalShell.vue'
import { useSignUpAnalytics } from '@/composables/useSignUpAnalytics'
import SetPasswordFields from '@/components/SetPasswordFields.vue'
import { apiUrl, readAuthError } from '@kinotic-ai/frontend-common'
import { KINOTIC_UI } from '@/IKinoticUI'
import { KinoticStates } from '@/states/index'
import { type IUserState } from '@/states/IUserState'

const toast = useToast()
const { trackSignUp } = useSignUpAnalytics()
const userState: IUserState = KinoticStates.getUserState()
const route = useRoute()

const request = ref<SignUpCompleteRequest>({
  token: '',
  displayName: '',
  orgName: '',
  password: '',
})
const confirmPassword = ref('')
const loading = ref(false)

const orgNameInput = ref<InstanceType<typeof InputText>>()
const passwordFields = ref<InstanceType<typeof SetPasswordFields>>()

const canSubmit = computed<boolean>(() => {
  return !!request.value.displayName
      && !!request.value.orgName
      && !!request.value.password
      && !!confirmPassword.value
      && request.value.password === confirmPassword.value
})

onMounted(() => {
  request.value.token = (route.query.token as string) || ''
  if (!request.value.token) {
    displayAlert('No verification token provided.')
  }
})

function focusOrgName() {
  (orgNameInput.value as any)?.$el?.focus()
}

function focusPassword() {
  passwordFields.value?.focus()
}

async function handleSubmit() {
  if (!request.value.token) {
    displayAlert('No verification token provided.')
    return
  }
  request.value.displayName = request.value.displayName.trim()
  if (!request.value.displayName) {
    displayAlert('Your name is required')
    return
  }
  request.value.orgName = request.value.orgName.trim()
  if (!request.value.orgName) {
    displayAlert('Organization name is required')
    return
  }
  if (!request.value.password) {
    displayAlert('Password is required')
    return
  }
  if (request.value.password !== confirmPassword.value) {
    displayAlert('Passwords do not match')
    return
  }

  loading.value = true
  try {
    const response = await fetch(apiUrl('/api/auth/org/signup/complete'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify(request.value),
    })

    if (!response.ok) {
      displayAlert(await readAuthError(response, 'Sign-up failed'))
      return
    }

    trackSignUp('cloud_signup_completed', 'email')
    // The org, admin user, and browser session are created; connect with it and go to the app.
    await userState.login()
    await KINOTIC_UI.navigate('/')
  } catch (error: unknown) {
    displayAlert(error instanceof Error ? error.message : 'Sign-up failed')
  } finally {
    loading.value = false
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
