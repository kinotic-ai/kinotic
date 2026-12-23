<script setup lang="ts">
// The marketing site's cookie dialog. It shows until the visitor makes a choice, and again from
// Cookie Preferences in the footer, opened to the choice they saved.
const consent = useCookieConsent()
const analytics = ref(false)
const marketing = ref(false)

watch(consent.visible, (visible) => {
  if (!visible) return
  analytics.value = consent.current.value?.analytics ?? false
  marketing.value = consent.current.value?.marketing ?? false
}, { immediate: true })

const ui = reactive({
  ckOpen: computed(() => consent.visible.value),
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
<p style="margin: 0; padding-bottom: 20px; border-bottom: 1px solid #E3E3EA; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #45444A; text-wrap: pretty">We use Microsoft Clarity, Google Analytics and HubSpot to understand how visitors use our site, and Google and Microsoft may use this data for advertising. We also use the Meta Pixel to see whether our ads lead to visits and sign-ups. In the US outside California and Pennsylvania, it runs in Meta&#39;s Limited Data Use mode until you turn on Marketing. In California and Pennsylvania, it loads only if you turn on Marketing. Until you turn on Analytics, Microsoft Clarity and HubSpot do not load, and Google Analytics collects only anonymous, cookieless data. Accept all, reject all, or choose by category. <NuxtLink class="k-link" to="/privacy-policy" style="color: #171717; text-decoration: underline; text-underline-offset: 4px">Learn more<span class="k-sr-only"> about cookies in our Privacy Policy</span></NuxtLink>.</p>
<div class="k-ck-row">
<div style="min-width: 0"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 17px; line-height: 1.3; color: #171717">Necessary</h3><p style="margin: 6px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #45444A; text-wrap: pretty">Keeps the site working and remembers this choice.</p></div>
<span style="flex: none; font-family: var(--font-mono); font-size: 13px; color: #8A8A92">Always on</span>
</div>
<div class="k-ck-row">
<div style="min-width: 0"><h3 id="ck-analytics" style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 17px; line-height: 1.3; color: #171717">Analytics</h3><p style="margin: 6px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #45444A; text-wrap: pretty">Google Analytics cookies that measure visits, plus Microsoft Clarity, which records anonymized sessions, and HubSpot, which records the pages you visit. Clarity and HubSpot load only when this is on.</p></div>
<button type="button" class="k-ck-sw" :class="ui.ckACls" role="switch" :aria-checked="ui.ckAOn" aria-labelledby="ck-analytics" @click="ui.ckTogA"></button>
</div>
<div class="k-ck-row">
<div style="min-width: 0"><h3 id="ck-marketing" style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 17px; line-height: 1.3; color: #171717">Marketing</h3><p style="margin: 6px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #45444A; text-wrap: pretty">Advertising cookies, the Meta Pixel without Limited Data Use (in California and Pennsylvania it loads only when this is on), and use of visit data by Google and Microsoft for ad measurement and personalization.</p></div>
<button type="button" class="k-ck-sw" :class="ui.ckMCls" role="switch" :aria-checked="ui.ckMOn" aria-labelledby="ck-marketing" @click="ui.ckTogM"></button>
</div>
<div style="display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 12px 16px; padding-top: 16px">
<button type="button" class="k-ck-btn" @click="ui.ckReject">Reject all</button>
<button type="button" class="k-ck-btn" @click="ui.ckSave">Save choices</button>
<button type="button" class="k-ck-btn is-main" @click="ui.ckAccept">Accept all</button>
</div>
</div>
</div>
</div>
</template>
</template>
