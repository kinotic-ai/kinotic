# Docus Default Starter

> A beautiful, minimal starter for creating documentation with Docus

This is the default Docus starter template that provides everything you need to build beautiful documentation sites with Markdown and Vue components.

## Marketing site pages

The home page, platform, enterprise, feature, solution, industry, blog, company, contact and legal pages use the `site` layout (`app/layouts/site.vue`), which supplies the design tokens they are drawn with. Each page carries its own markup and a stylesheet scoped to a `k-site-<page>` class, and shares the navigation bar, footer, cookie dialog and video dialog in `app/components/site/`. Their interactive state (menus, agent tabs, accordions, the slide between feature pages) comes from `useSiteChrome` and `useSitePage` in `app/composables/`.

Each page describes itself to search engines with `usePageSeo`. The A/B test versions of the home page (`/homepage/a`, `/homepage/b`, `/homepage/c`, `/homepage/e`) and of the Builders page (`/solutions/builders/variant*`) name the original as their canonical URL and stay out of the sitemap. A new indexable page goes in `sitePages` in `nuxt.config.ts`, which feeds both the sitemap and prerendering; a page with no link to it goes in `unlinkedPages`.

## Kinotic Cloud beta call to action

Every link to `https://portal.kinotic.ai/signup` records a `cloud_beta_cta_clicked` event in Google Analytics, with a `placement` parameter, and in Microsoft Clarity, with the session tagged `cloud_beta_cta_placement`. On the marketing site pages the placement is `nav`, `hero`, `cta` (the closing section), or the id of the section holding the link. `app/components/home/CloudBetaLink.vue`, the button on the Quick Start's Cloud tab and the `/V2` and `/V3` pages, sends `hero`, `cta` or `docs`. The portal records the rest of the funnel, `cloud_signup_started` and `cloud_signup_completed`, in its own data stream of the same Google Analytics property (see `kinotic-frontend/apps/portal/ENV_SETUP.md`).

Copying the install command on a marketing site page records `install_command_copied`.

When a visitor allows Marketing, the site loads the Meta Pixel (`app/utils/metaPixel.ts`), which records a `PageView` for the first page and for each page the visitor moves to within the site. It loads only once Marketing is allowed, and turning Marketing off stops it sending.

The visitor's cookie choice is saved in the `kinotic-consent` cookie on the site's domain, so the portal on its subdomain applies the same choice. To report on `placement` in Google Analytics, register it as an event-scoped custom dimension.

## Deployment

`.github/workflows/website-deploy.yml` builds the site with `bun run generate` on every push to `develop` that changes `website/`, and deploys `.output/public` to the `kinotic-website` Worker with `wrangler deploy`, as `wrangler.jsonc` configures it. Cloudflare serves the site from Workers static assets at kinotic.ai: each page at its path without a trailing slash, and `404.html` with a 404 status for any other path. `public/_headers` sets response headers, and `public/_redirects` holds the redirects, among them `/test-results` to the Allure reports on GitHub Pages. The zone's records and the redirect from www.kinotic.ai are in `deployment/terraform/azure/global/website.tf`.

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
