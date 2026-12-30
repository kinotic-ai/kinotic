<script setup lang="ts">
// The marketing site's video dialog: plays a YouTube video, the "See how Kinotic works" video from a
// page's hero or one a page picks, and closes from its close button, a click outside the player or Escape.
const ui = useSiteChrome()
const route = useRoute()
const closeButton = ref<HTMLButtonElement>()

const src = computed(() => `https://www.youtube-nocookie.com/embed/${ui.videoId}`
  + '?autoplay=1&rel=0&playsinline=1&modestbranding=1&iv_load_policy=3&color=white')

const onKeydown = (event: KeyboardEvent) => {
  if (event.key === 'Escape' && ui.vidOpen) ui.closeVid()
}

watch(() => route.path, ui.closeVid)

// The page behind the dialog stays put while it is open, and focus lands on the close button so
// keyboard users can leave the way they came.
watch(() => ui.vidOpen, async (open) => {
  document.body.style.overflow = open ? 'hidden' : ''
  if (open) {
    await nextTick()
    closeButton.value?.focus()
  }
})

onMounted(() => window.addEventListener('keydown', onKeydown))

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
  document.body.style.overflow = ''
})
</script>

<template>
  <div class="k-vid-anchor">
    <div v-if="ui.vidOpen" class="k-vid" role="dialog" aria-modal="true" aria-label="Kinotic video">
      <button type="button" class="k-vid-bg" aria-label="Close video" tabindex="-1" @click="ui.closeVid"></button>
      <div class="k-vid-box">
        <button ref="closeButton" type="button" class="k-vid-x" aria-label="Close video" @click="ui.closeVid">
          <svg viewBox="0 0 16 16" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" aria-hidden="true"><path d="M3.5 3.5l9 9M12.5 3.5l-9 9"></path></svg>
        </button>
        <div class="k-vid-frame">
          <iframe
            :src="src"
            title="Kinotic video"
            referrerpolicy="strict-origin-when-cross-origin"
            allow="autoplay; encrypted-media; fullscreen; picture-in-picture"
            allowfullscreen
          ></iframe>
        </div>
      </div>
    </div>
  </div>
</template>

<style>
.k-vid-anchor {
  position: sticky;
  top: 0;
  z-index: 100;
  height: 0;
}

.k-vid {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 100vh;
  height: 100dvh;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 72px 24px 24px;
  animation: k-vid-fade 0.2s ease;
}

.k-vid-bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  padding: 0;
  border: 0;
  background: rgba(8, 9, 10, 0.8);
  -webkit-backdrop-filter: blur(10px);
  backdrop-filter: blur(10px);
  cursor: pointer;
}

.k-vid-box {
  position: relative;
  width: 100%;
  max-width: 960px;
}

.k-vid-x {
  position: absolute;
  top: -52px;
  right: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  padding: 0;
  border: 1px solid #2b2a32;
  border-radius: 4px;
  background: #0f1011;
  color: #ffffff;
  cursor: pointer;
}

.k-vid-x:focus-visible {
  outline: 2px solid #28feb4;
  outline-offset: 2px;
}

.k-vid-frame {
  position: relative;
  aspect-ratio: 16 / 9;
  border: 1px solid #2b2a32;
  border-radius: 12px;
  background: #0f1011;
  box-shadow: 0 30px 80px rgba(0, 0, 0, 0.5);
  overflow: hidden;
}

.k-vid-frame iframe {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  border: 0;
}

@keyframes k-vid-fade {
  from {
    opacity: 0;
  }
}
</style>
