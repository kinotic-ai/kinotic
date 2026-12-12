export default defineAppConfig({
  header: {
    title: 'Kinotic',
    logo: {
      light: '/images/kinotic-logo-light.svg',
      dark: '/images/kinotic-logo-dark.svg',
      alt: 'Kinotic',
    },
  },
  // Full-text search downloads its database when a visitor opens search; the default engine
  // downloads it on every page.
  search: {
    fts: true,
  },
})
