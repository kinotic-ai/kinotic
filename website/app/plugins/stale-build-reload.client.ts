// A page's stylesheet that fails to load, as an earlier build's files do once a deploy has replaced
// them, makes the next navigation a full page load, so the page arrives with its styles.
export default defineNuxtPlugin((nuxtApp) => {
  let stylesheetMissing = false

  // Nuxt cancels the import's failure for a missing stylesheet, so the page would render without it,
  // and Vite never requests a stylesheet a second time, even one that failed while prefetching a link.
  nuxtApp.hook('app:chunkError', ({ error }) => {
    if (error instanceof Error && error.message.startsWith('Unable to preload CSS')) stylesheetMissing = true
  })

  useRouter().beforeResolve((to, from) => {
    // A move within the page (a hash or query change) loads no stylesheet, and the page on screen
    // has its styles, since a page whose stylesheet failed is reloaded before it renders.
    if (!stylesheetMissing || to.path === from.path) return
    reloadNuxtApp({ path: to.fullPath, force: true })
    return false
  })
})
