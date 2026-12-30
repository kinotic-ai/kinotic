<script setup lang="ts">
// The marketing site's cookie dialog. It shows until the visitor makes a choice, and again from
// Cookie Preferences in the footer, opened to the choice they saved. A first visit gets a short bar whose
// Customize button opens the category switches.
const consent = useCookieConsent()
const analytics = ref(false)
const marketing = ref(false)
const customizing = ref(false)

watch(consent.visible, (visible) => {
  if (!visible) return
  analytics.value = consent.current.value?.analytics ?? false
  marketing.value = consent.current.value?.marketing ?? false
  customizing.value = consent.current.value !== null
}, { immediate: true })

const ui = reactive({
  ckOpen: computed(() => consent.visible.value),
  ckCustom: computed(() => customizing.value),
  ckCustomize: () => {
    customizing.value = true
  },
  ckACls: computed(() => (analytics.value ? 'is-on' : '')),
  ckAOn: computed(() => String(analytics.value)),
  ckTogA: () => {
    analytics.value = !analytics.value
  },
  ckMCls: computed(() => (marketing.value ? 'is-on' : '')),
  ckMOn: computed(() => String(marketing.value)),
  ckTogM: () => {
    marketing.value = !marketing.value
  },
  ckReject: () => consent.save({ analytics: false, marketing: false }),
  ckSave: () => consent.save({ analytics: analytics.value, marketing: marketing.value }),
  ckAccept: () => consent.save({ analytics: true, marketing: true }),
})
</script>

<template>
<template v-if="ui.ckOpen">
<div class="k-ck-anchor" data-cookie-consent>
<div class="k-ck">
<div class="k-ck-card" role="dialog" aria-label="Cookie settings">
<div v-if="ui.ckCustom" style="margin-bottom: 16px">
<div class="k-ck-row" style="padding: 0 0 14px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 16px; line-height: 1.3; color: #171717">Necessary</h3>
<span style="flex: none; font-family: var(--font-mono); font-size: 13px; color: #6B6B73">Always on</span>
</div>
<div class="k-ck-row" style="padding: 14px 0">
<h3 id="ck-analytics" style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 16px; line-height: 1.3; color: #171717">Analytics</h3>
<button type="button" class="k-ck-sw" :class="ui.ckACls" role="switch" :aria-checked="ui.ckAOn" aria-labelledby="ck-analytics" @click="ui.ckTogA"></button>
</div>
<div class="k-ck-row" style="padding: 14px 0">
<h3 id="ck-marketing" style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 16px; line-height: 1.3; color: #171717">Marketing</h3>
<button type="button" class="k-ck-sw" :class="ui.ckMCls" role="switch" :aria-checked="ui.ckMOn" aria-labelledby="ck-marketing" @click="ui.ckTogM"></button>
</div>
</div>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 14px 24px">
<p style="flex: 1 1 260px; margin: 0; font-family: var(--font-body); font-size: 15px; line-height: 1.5; color: #45444A">We use cookies for analytics and ads. <NuxtLink class="k-link" to="/privacy-policy" style="color: #171717; text-decoration: underline; text-underline-offset: 4px">Privacy Policy</NuxtLink></p>
<div style="flex: 1 1 auto; display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 8px">
<button v-if="ui.ckCustom" type="button" class="k-ck-btn" style="flex: 1 0 auto; padding: 0 clamp(6px, 1.6cqi, 20px)" @click="ui.ckSave">Save choices</button>
<button v-else type="button" class="k-ck-btn" style="flex: 1 0 auto; padding: 0 clamp(6px, 1.6cqi, 20px)" @click="ui.ckCustomize">Customize</button>
<button type="button" class="k-ck-btn" style="flex: 1 0 auto; padding: 0 clamp(6px, 1.6cqi, 20px)" @click="ui.ckReject">Reject all</button>
<button type="button" class="k-ck-btn is-main" style="flex: 1 0 auto; padding: 0 clamp(6px, 1.6cqi, 20px)" @click="ui.ckAccept">Accept all</button>
</div>
</div>
</div>
</div>
</div>
</template>
</template>
