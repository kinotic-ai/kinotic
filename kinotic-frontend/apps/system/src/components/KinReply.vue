<template>
  <!-- formatReply escapes everything in the text but the markup it writes itself -->
  <div class="kin-reply" v-html="formatReply(text)" />
</template>

<script setup lang="ts">
import { formatReply } from '@kinotic-ai/app-api'

/** What Kin said, with its Markdown laid out as the chat shows it. */
defineProps<{
  text: string
}>()
</script>

<style scoped>
.kin-reply {
  overflow-wrap: anywhere;
}

.kin-reply :deep(> * + *) {
  margin-top: 0.625rem;
}

.kin-reply :deep(:is(p, ul, pre, h3, h4, h5, h6)) {
  margin-bottom: 0;
}

.kin-reply :deep(> :first-child) {
  margin-top: 0;
}

.kin-reply :deep(:is(h3, h4, h5, h6)) {
  font-weight: 600;
}

.kin-reply :deep(ul) {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  padding: 0;
  list-style: none;
}

.kin-reply :deep(li) {
  display: flex;
  gap: 0.5rem;
}

.kin-reply :deep(.level1) {
  margin-left: 1.125rem;
}

.kin-reply :deep(.level2) {
  margin-left: 2.25rem;
}

.kin-reply :deep(.level3) {
  margin-left: 3.375rem;
}

.kin-reply :deep(.marker) {
  flex: none;
  min-width: 0.75rem;
  color: var(--p-text-muted-color);
  font-variant-numeric: tabular-nums;
}

.kin-reply :deep(a) {
  color: var(--p-primary-color);
  text-decoration: underline;
}

.kin-reply :deep(code) {
  font-family: var(--font-mono, ui-monospace, monospace);
  font-size: 0.9em;
}

.kin-reply :deep(:is(pre, .table)) {
  overflow-x: auto;
}

.kin-reply :deep(table) {
  border-collapse: collapse;
}

.kin-reply :deep(:is(th, td)) {
  padding: 0.25rem 0.625rem;
  border: 1px solid var(--p-content-border-color);
  text-align: left;
  vertical-align: top;
}
</style>
