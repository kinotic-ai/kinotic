/**
 * Describes a page outside the docs to search engines and to the sites its link is shared on:
 * the title, description and canonical URL, and a preview image drawn from the title and description.
 *
 * `canonical` names the page this one is a variant of, such as an A/B test version of the home page,
 * so search engines credit that page instead of listing both. `robots` overrides the indexing directive.
 */
export function usePageSeo({ title, description, canonical, robots }: {
  title: string
  description: string
  canonical?: string
  robots?: string
}) {
  const route = useRoute()
  const { url } = useSiteConfig()
  const pageUrl = new URL(canonical ?? route.path, url).href

  useHead({ titleTemplate: '%s' })
  useSeoMeta({
    title,
    description,
    ogTitle: title,
    ogDescription: description,
    ogType: 'website',
    ogUrl: pageUrl,
    ogSiteName: 'Kinotic',
    twitterTitle: title,
    twitterDescription: description,
    twitterSite: '@kinoticai',
    ...(robots ? { robots } : {}),
  })
  if (canonical) useHead({ link: [{ rel: 'canonical', href: pageUrl }] })
  else useCanonical()
  defineOgImage('Landing', { title, description })
}
