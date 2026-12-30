
// The website Worker's script (wrangler.jsonc). Cloudflare serves every page and file from the
// generated site's static assets without running this script; only the paths in the config's
// assets.run_worker_first reach it. Today that is /api/geo, which tells the browser where the visitor is.

/** The part of the request's Cloudflare properties this Worker reads. */
interface CloudflareProperties {
  country?: string
  regionCode?: string
}

interface Env {
  /** The generated site, bound by assets.binding in wrangler.jsonc. */
  ASSETS: { fetch(request: Request): Promise<Response> }
}

// The portal asks /api/geo too, while a visitor signs up, and passes the answer with the request that creates
// their organization so the management server can report the sign-up to Meta under the website's rules.
const PORTAL_ORIGINS = ['https://portal.kinotic.ai', 'https://stage-portal.kinotic.ai']

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    if (new URL(request.url).pathname === '/api/geo') {
      const origin = request.headers.get('Origin')
      const headers: Record<string, string> = {
        // A visitor's location must never be stored by a browser or shared by a cache.
        'Cache-Control': 'no-store',
        'Vary': 'Origin',
      }
      if (origin && PORTAL_ORIGINS.includes(origin)) {
        // no Allow-Credentials: the portal asks without cookies
        headers['Access-Control-Allow-Origin'] = origin
      }
      if (request.method === 'OPTIONS') {
        return new Response(null, { status: 204, headers: { ...headers, 'Access-Control-Allow-Methods': 'GET' } })
      }
      // country is an ISO 3166-1 code such as "US"; regionCode is the ISO 3166-2 subdivision, such as "CA"
      // for California. Cloudflare leaves either out when it cannot place the visitor's IP address.
      // clientIp is the address Cloudflare saw, which the management server cannot see behind the proxy.
      const cf = (request as Request & { cf?: CloudflareProperties }).cf
      return Response.json(
        {
          country: cf?.country ?? null,
          region: cf?.regionCode ?? null,
          clientIp: request.headers.get('CF-Connecting-IP'),
        },
        { headers },
      )
    }
    return env.ASSETS.fetch(request)
  },
}
