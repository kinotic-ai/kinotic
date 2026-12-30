# Docus Default Starter

> A beautiful, minimal starter for creating documentation with Docus

This is the default Docus starter template that provides everything you need to build beautiful documentation sites with Markdown and Vue components.

## Marketing site pages

The home page, platform, enterprise, feature, solution, industry, blog, company, contact and legal pages use the `site` layout (`app/layouts/site.vue`), which supplies the design tokens they are drawn with. Each page carries its own markup and a stylesheet scoped to a `k-site-<page>` class, and shares the navigation bar, footer, cookie dialog and video dialog in `app/components/site/`. Their interactive state (menus, agent tabs, accordions, the slide between feature pages) comes from `useSiteChrome` and `useSitePage` in `app/composables/`.

Each page describes itself to search engines with `usePageSeo`. The A/B test versions of the home page (`/homepage/a`, `/homepage/b`, `/homepage/c`, `/homepage/e`) and of the Builders page (`/solutions/builders/variant*`) name the original as their canonical URL and stay out of the sitemap. A new indexable page goes in `sitePages` in `nuxt.config.ts`, which feeds both the sitemap and prerendering; a page with no link to it goes in `unlinkedPages`.

## Kinotic Cloud beta call to action

Every link to `https://portal.kinotic.ai/signup` records a `cloud_beta_cta_clicked` event in Google Analytics, with a `placement` parameter, in Microsoft Clarity, with the session tagged `cloud_beta_cta_placement`, and, when the Meta Pixel is running (see below), as a `StartFreeBeta` custom event with the same `placement` (`trackMetaPixelCustomEvent` in `app/utils/metaPixel.ts`, which sends nothing while the pixel is not loaded or is held back). Clarity is not loaded, and records nothing, until the visitor allows Analytics (see below). On the marketing site pages the placement is `nav`, `hero`, `cta` (the closing section), or the id of the section holding the link. `app/components/home/CloudBetaLink.vue`, the button on the Quick Start's Cloud tab and the `/V2` and `/V3` pages, sends `hero`, `cta` or `docs`. The portal records the rest of the funnel, `cloud_signup_started` and `cloud_signup_completed`, in its own data stream of the same Google Analytics property (see `kinotic-frontend/apps/portal/ENV_SETUP.md`).

Copying the install command on a marketing site page records `install_command_copied`.

The site loads the Meta Pixel (`app/utils/metaPixel.ts`) to measure ad conversions; Kinotic's ads run only in the United States. It records a `PageView` for the first page and for each page the visitor moves to within the site, with automatic configuration turned off and no user data passed to it. Whether it loads depends on the visitor's choice and location:

- **United States outside California and Pennsylvania, Marketing not allowed:** it loads for everyone, in Meta's Limited Data Use mode (`fbq('dataProcessingOptions', ['LDU'], 0, 0)`). A Global Privacy Control signal also keeps that mode on when Marketing is allowed.
- **California, Pennsylvania, anywhere outside the United States, or an unknown location, Marketing not allowed:** it does not load until the visitor allows Marketing. In California and Pennsylvania a Global Privacy Control signal counts as an opt-out, so it does not load even with Marketing on. The states treated this way are listed in `OPT_IN_REGIONS` in `app/utils/metaPixel.ts`; adding a state's code there gives it the same treatment. If Marketing is turned off after it has loaded, it is held back with `fbq('consent', 'revoke')` for the rest of the visit.
- **Marketing allowed, no Global Privacy Control signal:** it loads with Limited Data Use off, wherever the visitor is.

The location comes from `/api/geo`, which returns `{ country, region }` from Cloudflare's `request.cf.country` and `regionCode`, and a failed lookup counts as unknown. The site is static assets, so `wrangler.jsonc` adds a small Worker script (`worker/index.ts`) that `assets.run_worker_first` runs for that one path only; every page is still served straight from the assets. `nuxt dev` has no Cloudflare properties, so `server/api/geo.get.ts` answers with an unknown location there and the pixel stays off until Marketing is allowed.

The portal asks `https://kinotic.ai/api/geo` too, while a visitor signs up, so the Worker answers `https://portal.kinotic.ai` and `https://stage-portal.kinotic.ai` with CORS (no cookies) and adds `clientIp`, the visitor's address from `CF-Connecting-IP`. The portal sends that answer, Meta's `_fbc` and `_fbp` cookies, the Marketing choice, whether the visitor opted out of sharing with the footer's link (`sharingOptOut` in the `kinotic-consent` cookie) and the Global Privacy Control signal with the request that creates the organization, and, while the system's `kinotic.cloud` feature flag is on, the management server reports the sign-up to Meta's Conversions API as a `CompleteRegistration` event under its own rules (`MetaConversionPolicy` in `kinotic-server-management`): every completed sign-up is reported, because signing up agrees to the Terms of Service and Privacy Policy, in Limited Data Use mode unless Marketing is allowed and the browser sends no Global Privacy Control signal. The exceptions are visitors in California or Pennsylvania whose browser sends Global Privacy Control, or who opted out of sharing with the footer's link, who are not reported. The pixel's own rules on the website are unchanged.

The footers (`app/components/site/Footer.vue`, `app/components/Footer.vue` and the docs footer `app/components/app/AppFooter.vue`) carry a "Do Not Sell or Share My Personal Information" link, which saves Marketing as off, records `sharingOptOut: true` in the `kinotic-consent` cookie and shows the cookie dialog. The flag stays while Marketing is off; a later choice that allows Marketing, such as Accept all, clears it.

Microsoft Clarity (`app/utils/clarity.ts`) loads only once the visitor allows Analytics, for everyone, everywhere; before that its script is not on the page and it records nothing. If Analytics is turned off after it has loaded, it is held back with Clarity's consent API, since it cannot be unloaded. Google Analytics loads for every visitor and starts in cookieless mode until Analytics is allowed.

The HubSpot tracking code (`app/utils/hubspot.ts`, account 248135517, the same account that receives the contact form) also loads only once the visitor allows Analytics. HubSpot's own cookie banner is turned off with `window.disableHubSpotCookieBanner`, and the site passes its choice to HubSpot with `setHubSpotConsent`: Analytics as `analytics` and Marketing as `advertisement`. If Analytics is turned off after it has loaded, `revokeCookieConsent` deletes its tracking cookies. The contact form sends the `hubspotutk` cookie with each submission, so HubSpot links a message to the visitor's page views when the tracking code is running.

The campaign tags of the link a visitor lands by are read once (`app/utils/landingTags.ts`). Those naming the ad (`utm_*`, `fb_campaign_id`, `fb_adset_id`, `fb_ad_id`) are added to every link to the portal's sign-up as it is followed, whatever the cookie choice. While the visitor allows Marketing, the first tagged link's tags, with its `fbclid`, are also kept in the `kinotic-utm` cookie for 90 days. The portal sends them with the sign-up, which **Customer insights** groups by campaign.

The visitor's cookie choice is saved in the `kinotic-consent` cookie on the site's domain, so the portal on its subdomain applies the same choice. To report on `placement` in Google Analytics, register it as an event-scoped custom dimension.

## Deployment

`.github/workflows/website-deploy.yml` builds the site with `bun run generate` on every push to `develop` that changes `website/`, and deploys `.output/public` to the `kinotic-website` Worker with `wrangler deploy`, as `wrangler.jsonc` configures it. Cloudflare serves the site from Workers static assets at kinotic.ai: each page at its path without a trailing slash, and `404.html` with a 404 status for any other path. `public/_headers` sets response headers, and `public/_redirects` holds the redirects, among them `/test-results` to the Allure reports on GitHub Pages. A deploy removes the previous build's files, so a page opened before it can no longer load another page's stylesheet; once a stylesheet fails to load, `app/plugins/stale-build-reload.client.ts` makes the next navigation a full page load, which brings the page from the new build with its styles. The zone's records and the redirect from www.kinotic.ai are in `deployment/terraform/azure/global/website.tf`.

The workflow reads two repository secrets: `CLOUDFLARE_API_TOKEN`, a token from the Edit Cloudflare Workers template limited to the Cloudflare account and the kinotic.ai zone, and `CLOUDFLARE_ACCOUNT_ID`.

To check the built site the way Cloudflare serves it, run `bunx wrangler dev` after `bun run generate`.

> [!TIP]
> If you're looking for i18n support, check out the [i18n starter](https://github.com/nuxt-themes/docus/tree/main/.starters/i18n).

## ✨ Features

- 🎨 **Beautiful Design** - Clean, modern documentation theme
- 📱 **Responsive** - Mobile-first responsive design  
- 🌙 **Dark Mode** - Built-in dark/light mode support
- 🔍 **Search** - Full-text search functionality
- 📝 **Markdown Enhanced** - Extended markdown with custom components
- 🎨 **Customizable** - Easy theming and brand customization
- ⚡ **Fast** - Optimized for performance with Nuxt 4
- 🔧 **TypeScript** - Full TypeScript support

## 🚀 Quick Start

```bash
# Install dependencies
npm install

# Start development server
npm run dev
```

Your documentation site will be running at `http://localhost:3000`

## 📁 Project Structure

```
my-docs/
├── content/              # Your markdown content
│   ├── index.md         # Homepage
│   ├── 1.getting-started/  # Getting started section
│   └── 2.essentials/    # Essential documentation
├── public/              # Static assets
└── package.json         # Dependencies and scripts
```

## ⚡ Built with

This starter comes pre-configured with:

- [Nuxt 4](https://nuxt.com) - The web framework
- [Nuxt Content](https://content.nuxt.com/) - File-based CMS
- [Nuxt UI](https://ui.nuxt.com) - UI components
- [Nuxt Image](https://image.nuxt.com/) - Optimized images
- [Tailwind CSS 4](https://tailwindcss.com/) - Utility-first CSS
- [Docus Layer](https://www.npmjs.com/package/docus) - Documentation theme

## 📖 Documentation

For detailed documentation on customizing your Docus project, visit the [Docus Documentation](https://docus.dev)

### 🤖 AI Assistant Skill

Get started quickly with Docus by adding specialized knowledge to your AI assistant (Cursor, Claude, etc.):

```bash
npx skills add nuxt-content/docus
```

This skill helps you create documentation faster by providing your AI assistant with best practices, MDC component usage, ready-to-use templates, writing guidelines, and configuration tips for Docus. Perfect for quickly scaffolding new documentation projects.

## 🚀 Deployment

Build for production:

```bash
npm run build
```

The built files will be in the `.output` directory, ready for deployment to any hosting provider that supports Node.js.

## 📄 License

[MIT License](https://opensource.org/licenses/MIT)
