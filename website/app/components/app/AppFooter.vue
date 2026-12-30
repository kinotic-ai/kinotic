<script setup lang="ts">
// The docs footer: Docus's own, plus the opt-out link California law requires on every page that shares
// visit data with an advertiser. It saves Marketing as off, then shows the cookie dialog with that choice.
const { optOutOfSharing } = useCookieConsent()
</script>

<template>
  <UFooter>
    <template #left>
      <AppFooterLeft />
    </template>

    <template #default>
      <button
        type="button"
        class="text-sm text-muted hover:text-default hover:underline underline-offset-4"
        @click="optOutOfSharing"
      >
        Do Not Sell or Share My Personal Information
      </button>
    </template>

    <template #right>
      <AppFooterRight />
    </template>
  </UFooter>
</template>
