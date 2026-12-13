<script setup lang="ts">
// The "See how Kinotic works" dialog, opened from a page's hero.
const ui = useSiteChrome()
const route = useRoute()

watch(() => route.path, ui.closeVid)
</script>

<template>
<div class="k-vid-anchor">
<template v-if="ui.vidOpen">
<div class="k-vid" role="dialog" aria-modal="true" aria-label="See how Kinotic works">
<button type="button" class="k-vid-bg" aria-label="Close video" @click="ui.closeVid"></button>
<div class="k-vid-box">
<button type="button" class="k-vid-x k-btn" aria-label="Close video" @click="ui.closeVid"><svg viewBox="0 0 16 16" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" aria-hidden="true"><path d="M3.5 3.5l9 9M12.5 3.5l-9 9"></path></svg></button>
<div class="k-vid-frame">
<a class="k-vid-play k-btn" href="https://youtu.be/8oOowmOBCzI" target="_blank" rel="noopener" aria-label="Play the video on YouTube"><svg viewBox="0 0 24 24" width="30" height="30" aria-hidden="true"><path d="M8.5 5.5v13l10.5-6.5z" fill="currentColor"></path></svg></a>
<div style="font-family: var(--font-display); font-weight: 500; font-size: clamp(20px, 2.4cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #ffffff">See how Kinotic works</div>
<a class="k-link" href="https://youtu.be/8oOowmOBCzI" target="_blank" rel="noopener" style="display: inline-flex; align-items: center; gap: 8px; min-height: 44px; font-family: var(--font-mono); font-size: 13px; color: #BDC1C9; text-decoration: underline; text-underline-offset: 5px">Watch on YouTube <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></a>
</div>
</div>
</div>
</template>
</div>
</template>
