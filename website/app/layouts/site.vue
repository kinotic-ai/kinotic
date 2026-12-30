<script setup lang="ts">
// The marketing site's pages render their own navigation bar and footer (SiteNav, SiteFooter); the
// layout supplies the design tokens they are drawn with and claims the dark overscroll area, as the
// home layout does.
useHead({ htmlAttrs: { class: 'k-canvas-dark' } })
</script>

<template>
  <div class="k-site">
    <slot />
  </div>
</template>

<style>
/* The Kinotic design system tokens the site pages are drawn with. */
.k-site {
  --font-body: "Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  --font-display: "Figtree", -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  --font-mono: "Fira Code", ui-monospace, "SF Mono", Menlo, Consolas, monospace;
  --radius-sm: 4px;
  --radius-lg: 8px;
  --radius-xl: 12px;
  --shadow-sm: 0 1px 3px rgba(16, 16, 16, 0.08), 0 1px 2px rgba(16, 16, 16, 0.06);
  --shadow-md: 0 4px 12px rgba(16, 16, 16, 0.1);
  --brand-red: #ec1f52;
  --brand-green: #28feb4;
  --brand-600: #d31346;
  overflow-x: clip;
}

/* Text for screen readers and search engines that completes a link or label drawn without it. */
.k-sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  margin: -1px;
  padding: 0;
  overflow: hidden;
  clip-path: inset(50%);
  white-space: nowrap;
  border: 0;
}
</style>
