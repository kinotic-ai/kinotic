<script setup lang="ts">
const title = 'Blog'
const description = 'News, releases and engineering notes from the Kinotic team.'

const { data: posts } = await useAsyncData('blog-posts', () => queryCollection('blog').order('date', 'DESC').all())

useSeoMeta({
  title,
  description,
  ogTitle: title,
  ogDescription: description,
})

defineOgImage('Docs', { title, description })
</script>

<template>
  <UContainer>
    <UPageHeader :title="title" :description="description" />

    <UPageBody>
      <UBlogPosts v-if="posts?.length">
        <UBlogPost
          v-for="(post, index) in posts"
          :key="post.path"
          :to="post.path"
          :title="post.title"
          :description="post.description"
          :date="post.date"
          :authors="post.authors"
          :image="post.image"
          :orientation="index === 0 ? 'horizontal' : 'vertical'"
          :class="{ 'col-span-full': index === 0 }"
        />
      </UBlogPosts>

      <p v-else class="text-muted">
        No posts yet.
      </p>
    </UPageBody>
  </UContainer>
</template>
