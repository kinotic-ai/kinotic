// The docs moved: the introduction and quick start now live under Getting Started, and the local
// setup is a tab of the quick start. These keep the old URLs working (each is prerendered below so
// the static site emits a redirect page for it).
const docsRedirects: Record<string, string> = {
  '/apps/introduction': '/getting-started/introduction',
  '/apps/quick-start': '/getting-started/quick-start',
  '/getting-started/local-only-setup': '/getting-started/quick-start',
}

// Permanent path moves for marketing pages. Cloudflare also lists these in public/_redirects.
const permanentRedirects: Record<string, string> = {
  '/features/identity-and-tenant-boundaries': '/features/security-multi-tenancy',
  '/features/enterprise-security': '/features/security-multi-tenancy',
}

// The marketing site's pages that search engines list. The A/B test versions of the home page and the
// Builders page (/homepage/*, /solutions/builders/variant*) name their original as canonical instead, and
// /cookie-settings is noindex.
const sitePages = [
  '/',
  '/platform',
  '/enterprise',
  '/features/data-and-search',
  '/features/services-and-apis',
  '/features/security-multi-tenancy',
  '/features/push-to-deploy',
  '/features/observability',
  '/features/ai-development-workflows',
  '/features/application-management',
  '/features/deployment-options',
  '/features/software-inventory',
  '/solutions/builders',
  '/solutions/startups',
  '/solutions/agencies',
  '/solutions/small-business',
  '/solutions/regulated-environments',
  '/industries/technology-and-software',
  '/industries/government-and-defense',
  '/industries/financial-services',
  '/industries/manufacturing',
  '/industries/healthcare',
  '/industries/retail',
  '/blog',
  '/blog/comparisons/lovable',
  '/blog/comparisons/replit',
  '/blog/comparisons/supabase',
  '/blog/comparisons/encore',
  '/blog/comparisons/retool',
  '/blog/comparisons/convex',
  '/blog/comparisons/firebase',
  '/company',
  '/contact',
  '/site-terms',
  '/privacy-policy',
]

// Pages shared by URL with no link to them, which prerendering would never discover by crawling.
const unlinkedPages = [
  '/V2', '/V3', '/vc', '/pricing',
  '/homepage/a', '/homepage/b', '/homepage/c', '/homepage/e',
  '/solutions/builders/variant', '/solutions/builders/variant-copy',
  '/solutions/builders/variant-copy-2', '/solutions/builders/variant-copy-3',
  '/cookie-settings',
]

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
  routeRules: {
    ...Object.fromEntries(
      Object.entries(docsRedirects).map(([from, to]) => [from, { redirect: to }]),
    ),
    ...Object.fromEntries(
      Object.entries(permanentRedirects).map(([from, to]) => [
        from,
        { redirect: { to, statusCode: 301 } },
      ]),
    ),
  },
  // Without an entry here `nuxt generate` emits no page for an unlinked URL, and the deployed URL 404s.
  // Every site page is listed too, so a page stays published if the last link to it is removed.
  nitro: {
    prerender: {
      routes: [...sitePages, ...unlinkedPages, ...Object.keys(docsRedirects), ...Object.keys(permanentRedirects)],
    },
  },
  // Fails `nuxt generate` on a link to a page that does not exist, or to a heading that does not
  // exist on the link's own page.
  linkChecker: {
    failOnError: true,
  },
  // The docus sitemap lists content pages only; these are the indexable pages in app/pages.
  sitemap: {
    urls: sitePages,
  },
  // The organization behind every page, linked from each page's WebPage and WebSite nodes.
  schemaOrg: {
    identity: {
      type: 'Organization',
      name: 'Kinotic',
      url: 'https://kinotic.ai',
      logo: 'https://kinotic.ai/images/site/kinotic-logo-dark.svg',
      sameAs: [
        'https://github.com/kinotic-ai/kinotic',
        'https://www.youtube.com/@Kinoticsoftware',
        'https://x.com/kinoticai',
        'https://www.linkedin.com/company/kinotic/',
      ],
    },
  },
  // Images are served as-is, already sized for the pages that use them. Prerendering an /_ipx/ route
  // never completes with @nuxt/image 2.2 (ipx 4) on Nitro 2, which ends `nuxt generate` early without
  // writing /sitemap.xml.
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
