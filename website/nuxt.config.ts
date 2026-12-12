// The docs moved: the introduction and quick start now live under Getting Started, and the local
// setup is a tab of the quick start. These keep the old URLs working (each is prerendered below so
// the static site emits a redirect page for it).
const docsRedirects: Record<string, string> = {
  '/apps/introduction': '/getting-started/introduction',
  '/apps/quick-start': '/getting-started/quick-start',
  '/getting-started/local-only-setup': '/getting-started/quick-start',
}

export default defineNuxtConfig({
  extends: ['docus'],
  modules: ['nuxt-link-checker'],
  // Canonical site URL for nuxt-site-config consumers (robots, sitemap, OG images, canonical
  // links). Without it they fall back to http://localhost, which leaks into the deployed
  // robots.txt Sitemap line and OG/canonical URLs.
  site: {
    url: 'https://kinotic.ai',
  },
  // The agent-discovery AI policy declares `ai-train=yes` in robots.txt.
  agentDiscovery: {
    robots: { aiPolicy: false },
  },
  routeRules: Object.fromEntries(
    Object.entries(docsRedirects).map(([from, to]) => [from, { redirect: to }]),
  ),
  // /V2, /V3, /vc and /pricing are unlinked pages shared by URL, so prerendering never discovers
  // them by crawling — without this, `nuxt generate` emits no page for them and the deployed URLs 404.
  // Their own `noindex` meta tag keeps them out of search results and out of /sitemap.xml.
  nitro: {
    prerender: {
      routes: ['/V2', '/V3', '/vc', '/pricing', ...Object.keys(docsRedirects)],
    },
  },
  // Fails `nuxt generate` on a link to a page that does not exist, or to a heading that does not
  // exist on the link's own page.
  linkChecker: {
    failOnError: true,
  },
  // The docus sitemap lists content pages only; these are the indexable pages in app/pages.
  sitemap: {
    urls: ['/', '/privacy', '/terms'],
  },
  // The only images are the SVG header logos, which IPX has nothing to optimize. Prerendering an
  // /_ipx/ route never completes with @nuxt/image 2.2 (ipx 4) on Nitro 2, which ends `nuxt generate`
  // early without writing /sitemap.xml, so images are served as-is.
  image: {
    provider: 'none',
  },
  hooks: {
    // Every page would otherwise prefetch the chunks of all pages and lazy components.
    // NuxtLink still prefetches the pages whose links are on screen.
    'build:manifest': (manifest) => {
      for (const resource of Object.values(manifest)) resource.prefetch = false
    },
  },
  runtimeConfig: {
    public: {
      clarityProjectId: 'waw4oqkd0y',
    },
  },
  app: {
    head: {
      link: [
        { rel: 'icon', type: 'image/png', href: '/favicon-96x96.png', sizes: '96x96' },
        { rel: 'icon', type: 'image/svg+xml', href: '/favicon.svg' },
        { rel: 'shortcut icon', href: '/favicon.ico' },
        { rel: 'apple-touch-icon', sizes: '180x180', href: '/apple-touch-icon.png' },
        { rel: 'manifest', href: '/site.webmanifest' },
      ],
      meta: [
        { name: 'apple-mobile-web-app-title', content: 'Kinotic' },
      ],
    },
  },
})
