import { defineContentConfig, defineCollection, z } from '@nuxt/content'

// Redefines Docus's `docs` collection, which otherwise globs every file under content/, so that
// blog posts stay out of the docs navigation, search and surrounding-page links. The schema
// matches Docus's own; check it against docus/content.config.ts when upgrading Docus.
export default defineContentConfig({
  collections: {
    docs: defineCollection({
      type: 'page',
      source: {
        include: '**',
        exclude: ['blog/**'],
      },
      schema: z.object({
        links: z.array(z.object({
          label: z.string(),
          icon: z.string(),
          to: z.string(),
          target: z.string().optional(),
        })).optional(),
      }),
    }),
    blog: defineCollection({
      type: 'page',
      source: 'blog/*.md',
      schema: z.object({
        date: z.date(),
        authors: z.array(z.object({
          name: z.string(),
          to: z.string().optional(),
          avatar: z.object({
            src: z.string(),
          }).optional(),
        })),
        image: z.string().optional(),
      }),
    }),
  },
})
