/**
 * Describes a page outside the docs to search engines and to the sites its link is shared on:
 * the title, description and canonical URL, and a preview image drawn from the title and description.
 */
export function usePageSeo({ title, description }: { title: string, description: string }) {
  const route = useRoute()
  const { url } = useSiteConfig()

  useSeoMeta({
    title,
    description,
    ogTitle: title,
    ogDescription: description,
    ogType: 'website',
    ogUrl: new URL(route.path, url).href,
  })
  useCanonical()
  defineOgImage('Landing', { title, description })
}
