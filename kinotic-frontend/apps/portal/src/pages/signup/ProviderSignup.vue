<template>
  <AuthPageShell>
    <div class="login-form">
      <h2 class="signup-title">Create your organization</h2>

      <p class="mb-4 max-w-88 text-center leading-normal text-muted-color text-[0.9375rem]">
        Sign up with GitHub to keep your projects' repositories in your own GitHub account.
        With Google or Microsoft, Kinotic hosts them for you, and you can move them to GitHub later.
      </p>

      <div class="w-full max-w-80 flex flex-col gap-3 mt-2 mb-6">
        <SocialAuthButton
          v-for="provider in providers"
          :key="provider"
          :provider="provider"
          :action="apiUrl('/api/auth/org/signup/social/start/' + provider)"
          intent="sign-up"
          @submit="trackSignUp('cloud_signup_started', 'social')"
        />
      </div>

      <div class="text-center mt-4 text-sm">
        Already signed up? <router-link to="/login" class="login-link">Sign in</router-link>
      </div>
    </div>
  </AuthPageShell>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { apiUrl } from '@kinotic-ai/frontend-common'
import { AuthPageShell } from '@kinotic-ai/frontend-common'
import { SocialAuthButton } from '@kinotic-ai/frontend-common'
import { useSignUpAnalytics } from '@/composables/useSignUpAnalytics'

const { trackSignUp } = useSignUpAnalytics()

// GitHub until the server answers, since every deployment that offers this page registers it
const providers = ref<string[]>(['github'])

onMounted(async () => {
  try {
    const res = await fetch(apiUrl('/api/auth/org/login/providers'), { credentials: 'same-origin' })
    if (res.ok) {
      const data = await res.json()
      if (Array.isArray(data) && data.length > 0) providers.value = data
    }
  } catch {
    // unreachable: the GitHub button stays
  }
})
</script>
