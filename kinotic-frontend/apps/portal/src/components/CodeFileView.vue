<template>
  <div v-if="file.binary" class="px-5 py-10 text-center text-sm text-muted-color">
    This is a binary file of {{ formatBytes(file.size) }}, which has no text to show.
  </div>
  <div v-else-if="file.content === null" class="px-5 py-10 text-center text-sm text-muted-color">
    This file is {{ formatBytes(file.size) }}, which is too large to show here.
  </div>
  <div v-else-if="file.content === ''" class="px-5 py-10 text-center text-sm text-muted-color">This file is empty.</div>
  <!-- Shiki escapes the file's text, so its markup holds only the spans it colours the code with -->
  <div v-else-if="highlighted" class="code-file-view overflow-auto font-mono text-[13px] leading-6" v-html="highlighted" />
  <pre v-else class="code-file-view m-0 overflow-auto font-mono text-[13px] leading-6"><code><span v-for="(line, index) in lines" :key="index" class="line">{{ line }}{{ '\n' }}</span></code></pre>
</template>

<script lang="ts">
import { createBundledHighlighter, createSingletonShorthands } from 'shiki/core'
import { createJavaScriptRegexEngine } from 'shiki/engine/javascript'
import { bundledLanguages } from 'shiki/langs'

// One highlighter for every file the page shows, so a language loaded for one file is ready for the next.
// Each language and theme is its own chunk, fetched when a file first needs it.
const { codeToHtml } = createSingletonShorthands(createBundledHighlighter({
  langs: bundledLanguages,
  themes: {
    'github-light': () => import('shiki/themes/github-light.mjs'),
    'github-dark': () => import('shiki/themes/github-dark.mjs')
  },
  engine: () => createJavaScriptRegexEngine()
}))
</script>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { RepositoryFile } from '@kinotic-ai/management-api'
import { createDebug } from '@kinotic-ai/frontend-common'

/**
 * The text of one file of a repository, read-only, with line numbers and the syntax colours of the
 * language its name implies. A file whose language is unknown, or which is too long to colour
 * quickly, is shown as plain text.
 */
const props = defineProps<{
  file: RepositoryFile
}>()

const debug = createDebug('code-file-view')

// Colouring runs on the page's thread, and past this many characters it is slow enough to notice
const MAX_HIGHLIGHTED_LENGTH = 200_000

const highlighted = ref<string | null>(null)

// The text without the line break that ends its last line, which would otherwise show as an empty line
const text = computed(() => props.file.content?.replace(/\r?\n$/, '') ?? '')

const lines = computed(() => text.value.split('\n'))

// Shiki names a language by its file extension for most, and by the file's whole name for the rest (Dockerfile, Makefile)
function languageOf(path: string): string | null {
  const name = path.slice(path.lastIndexOf('/') + 1).toLowerCase()
  const extension = name.includes('.') ? name.slice(name.lastIndexOf('.') + 1) : name
  return [extension, name].find(candidate => Object.hasOwn(bundledLanguages, candidate)) ?? null
}

watch(() => props.file, async file => {
  highlighted.value = null
  const language = languageOf(file.path)
  if (language !== null && text.value.length > 0 && text.value.length <= MAX_HIGHLIGHTED_LENGTH) {
    try {
      const html = await codeToHtml(text.value, {
        lang: language,
        themes: { light: 'github-light', dark: 'github-dark' },
        defaultColor: false
      })
      // the view is reused for the next file, so colours that arrive after it moved on are dropped
      if (file === props.file) {
        highlighted.value = html
      }
    } catch (err) {
      // the plain text stays
      debug('Could not colour %s as %s: %O', file.path, language, err)
    }
  }
}, { immediate: true })

function formatBytes(size: number): string {
  return size < 1024 ? `${size} bytes`
      : size < 1024 * 1024 ? `${(size / 1024).toFixed(1)} KB`
      : `${(size / (1024 * 1024)).toFixed(1)} MB`
}
</script>

<style scoped>
.code-file-view :deep(pre) {
  margin: 0;
  background: transparent !important;
}

.code-file-view :deep(code) {
  display: block;
  width: max-content;
  min-width: 100%;
  padding: 0.75rem 0;
  counter-reset: line;
}

.code-file-view :deep(.line) {
  padding-right: 1rem;
}

.code-file-view :deep(.line)::before {
  counter-increment: line;
  content: counter(line);
  display: inline-block;
  width: 3.5rem;
  margin-right: 1rem;
  padding-right: 0.75rem;
  text-align: right;
  user-select: none;
  color: var(--p-surface-400);
  font-variant-numeric: tabular-nums;
}
</style>

<!-- The page's mode is a class of the document's root, outside this component, so these rules are unscoped -->
<style>
/* Shiki gives each token both themes' colours as variables, and the page's mode picks one */
.code-file-view .shiki,
.code-file-view .shiki span {
  color: var(--shiki-light);
}

.dark .code-file-view .shiki,
.dark .code-file-view .shiki span {
  color: var(--shiki-dark);
}
</style>
