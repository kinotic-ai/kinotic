<template>
  <div v-if="file.binary" class="px-5 py-10 text-center text-sm text-muted-color">
    This is a binary file of {{ formatBytes(file.size) }}, which has no text to show.
  </div>
  <div v-else-if="file.content === null" class="px-5 py-10 text-center text-sm text-muted-color">
    This file is {{ formatBytes(file.size) }}, which is too large to show here.
  </div>
  <div v-else-if="file.content === ''" class="px-5 py-10 text-center text-sm text-muted-color">This file is empty.</div>
  <!-- DOMPurify strips the rendered Markdown of scripts, handlers and every element and attribute it does not allow -->
  <div v-else-if="preview" class="markdown-body px-8 py-6" v-html="rendered" />
  <!-- Shiki escapes the file's text, so its markup holds only the spans it colours the code with -->
  <div v-else-if="highlighted" class="code-file-view overflow-auto font-mono text-[13px] leading-6" v-html="highlighted" />
  <pre v-else class="code-file-view m-0 overflow-auto font-mono text-[13px] leading-6"><code><span v-for="(line, index) in lines" :key="index" class="line">{{ line }}{{ '\n' }}</span></code></pre>
</template>

<script lang="ts">
import { createBundledHighlighter, createSingletonShorthands } from 'shiki/core'
import { createJavaScriptRegexEngine } from 'shiki/engine/javascript'
import { bundledLanguages } from 'shiki/langs'
import DOMPurify from 'dompurify'
import { marked } from 'marked'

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

// A link in a README leaves the portal, so it opens in a tab of its own
DOMPurify.addHook('afterSanitizeAttributes', node => {
  if (node.tagName === 'A' && node.hasAttribute('href')) {
    node.setAttribute('target', '_blank')
    node.setAttribute('rel', 'noopener noreferrer')
  }
})

/** Whether the file at the given path is Markdown, which the view can show rendered. */
export function isMarkdown(path: string): boolean {
  return /\.(md|markdown)$/i.test(path)
}

/** The given number of bytes in the largest unit that keeps it above one: "512 bytes", "3.2 KB", "1.4 MB". */
export function formatBytes(size: number): string {
  let ret: string
  if (size < 1024) {
    ret = `${size} ${size === 1 ? 'byte' : 'bytes'}`
  } else if (size < 1024 * 1024) {
    ret = `${(size / 1024).toFixed(1)} KB`
  } else {
    ret = `${(size / (1024 * 1024)).toFixed(1)} MB`
  }
  return ret
}
</script>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { RepositoryFile } from '@kinotic-ai/management-api'
import { createDebug } from '@kinotic-ai/frontend-common'

/**
 * The text of one file of a repository, read-only, with line numbers and the syntax colours of the
 * language its name implies. A file whose language is unknown, or which is too long to colour
 * quickly, is shown as plain text. With {@code preview}, a Markdown file is shown rendered instead.
 */
const props = defineProps<{
  file: RepositoryFile
  preview?: boolean
}>()

const debug = createDebug('code-file-view')

// Colouring runs on the page's thread, and past this many characters it is slow enough to notice
const MAX_HIGHLIGHTED_LENGTH = 200_000

const highlighted = ref<string | null>(null)

// The text without the line break that ends its last line, which would otherwise show as an empty line
const text = computed(() => props.file.content?.replace(/\r?\n$/, '') ?? '')

const lines = computed(() => text.value.split('\n'))

const rendered = computed(() => props.preview ? DOMPurify.sanitize(marked.parse(text.value, { async: false, gfm: true })) : '')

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

.code-file-view :deep(.line) {
  display: inline-block;
  min-width: 100%;
}

.code-file-view :deep(.line:hover) {
  background: color-mix(in srgb, var(--p-surface-400) 10%, transparent);
}

.code-file-view :deep(.line)::before {
  counter-increment: line;
  content: counter(line);
  display: inline-block;
  width: 3.5rem;
  margin-right: 1.25rem;
  padding-right: 1rem;
  text-align: right;
  user-select: none;
  color: var(--p-surface-400);
  font-variant-numeric: tabular-nums;
}

.code-file-view :deep(.line:hover)::before {
  color: var(--p-surface-700);
}
</style>

<!-- Rendered Markdown, in the proportions of a README on a code host -->
<style scoped>
.markdown-body {
  font-size: 0.9375rem;
  line-height: 1.65;
  color: var(--p-surface-800);
  overflow-wrap: break-word;
}

.markdown-body :deep(> :first-child) { margin-top: 0; }
.markdown-body :deep(> :last-child) { margin-bottom: 0; }

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3),
.markdown-body :deep(h4) {
  margin: 1.5em 0 0.75em;
  font-weight: 600;
  line-height: 1.25;
  color: var(--p-surface-950);
}

.markdown-body :deep(h1) { font-size: 1.75em; padding-bottom: 0.3em; border-bottom: 1px solid var(--p-surface-200); }
.markdown-body :deep(h2) { font-size: 1.375em; padding-bottom: 0.3em; border-bottom: 1px solid var(--p-surface-200); }
.markdown-body :deep(h3) { font-size: 1.125em; }

.markdown-body :deep(p),
.markdown-body :deep(ul),
.markdown-body :deep(ol),
.markdown-body :deep(blockquote),
.markdown-body :deep(pre),
.markdown-body :deep(table) {
  margin: 0 0 1em;
}

.markdown-body :deep(ul) { list-style: disc; padding-left: 1.75em; }
.markdown-body :deep(ol) { list-style: decimal; padding-left: 1.75em; }
.markdown-body :deep(li + li) { margin-top: 0.25em; }

.markdown-body :deep(a) { color: var(--p-primary-color); }
.markdown-body :deep(a:hover) { text-decoration: underline; }

.markdown-body :deep(code) {
  border-radius: 6px;
  padding: 0.15em 0.4em;
  background: var(--p-surface-100);
  font-family: var(--font-mono, ui-monospace, monospace);
  font-size: 0.85em;
}

.markdown-body :deep(pre) {
  overflow: auto;
  border-radius: 8px;
  padding: 1em;
  background: var(--p-surface-50);
  border: 1px solid var(--p-surface-200);
  line-height: 1.5;
}

.markdown-body :deep(pre code) {
  padding: 0;
  background: transparent;
  font-size: 0.8125rem;
}

.markdown-body :deep(blockquote) {
  border-left: 0.25em solid var(--p-surface-300);
  padding: 0 1em;
  color: var(--p-surface-600);
}

.markdown-body :deep(table) { border-collapse: collapse; display: block; overflow: auto; }
.markdown-body :deep(th),
.markdown-body :deep(td) { border: 1px solid var(--p-surface-200); padding: 0.375em 0.75em; }
.markdown-body :deep(th) { font-weight: 600; background: var(--p-surface-50); }

.markdown-body :deep(hr) { margin: 1.5em 0; border: 0; border-top: 1px solid var(--p-surface-200); }
.markdown-body :deep(img) { max-width: 100%; }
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

.dark .markdown-body { color: var(--p-surface-200); }
.dark .markdown-body :is(h1, h2, h3, h4) { color: var(--p-surface-0); }
.dark .markdown-body :is(h1, h2, th, td, hr, pre) { border-color: var(--p-surface-700); }
.dark .markdown-body code { background: var(--p-surface-800); }
.dark .markdown-body :is(pre, th) { background: color-mix(in srgb, var(--p-surface-800) 60%, transparent); }
.dark .markdown-body pre code { background: transparent; }
.dark .markdown-body blockquote { border-color: var(--p-surface-600); color: var(--p-surface-400); }
</style>
