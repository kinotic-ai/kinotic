// The visitor's location for `nuxt dev`, which has no Cloudflare request properties, so it reports an
// unknown location and no IP address. In production the website Worker (worker/index.ts) answers /api/geo
// before the static site is consulted; this file is not part of the generated site.
export default defineEventHandler((event) => {
  setResponseHeader(event, 'Cache-Control', 'no-store')
  const cf = (event.context.cloudflare as { request?: { cf?: { country?: string, regionCode?: string } } } | undefined)?.request?.cf
  return { country: cf?.country ?? null, region: cf?.regionCode ?? null, clientIp: null }
})
