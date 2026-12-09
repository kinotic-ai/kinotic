<script setup lang="ts">
const route = useRoute()

const { data: post } = await useAsyncData(route.path, () => queryCollection('blog').path(route.path).first())

if (!post.value) {
  throw createError({ statusCode: 404, statusMessage: 'Post not found', fatal: true })
}

// Matches the date format UBlogPost shows on the blog index.
const publishedOn = new Intl.DateTimeFormat('en', { dateStyle: 'medium', timeZone: 'UTC' })
  .format(new Date(post.value.date))

useSeo({
  title: post.value.title,
  description: post.value.description,
  type: 'article',
  publishedAt: post.value.date,
})

defineOgImage('Docs', {
  headline: 'Blog',
  title: formatOgTitle(post.value.title),
  description: formatOgDescription(post.value.title, post.value.description),
})
</script>

<template>
  <UContainer v-if="post">
    <UPage>
      <UPageHeader :title="post.title" :description="post.description">
        <template #headline>
          <ULink to="/blog">Blog</ULink>
          <span class="text-muted">·</span>
          <time :datetime="post.date" class="text-muted">{{ publishedOn }}</time>
        </template>

        <div class="mt-4 flex flex-wrap gap-4">
          <UUser
            v-for="author in post.authors"
            :key="author.name"
            v-bind="author"
          />
        </div>
      </UPageHeader>

      <UPageBody>
        <img
          v-if="post.image"
          :src="post.image"
          :alt="post.title"
          class="w-full rounded-lg"
        >
        <ContentRenderer :value="post" />
      </UPageBody>

      <template v-if="post.body?.toc?.links?.length" #right>
        <UContentToc :links="post.body.toc.links" />
      </template>
    </UPage>
  </UContainer>
</template>
