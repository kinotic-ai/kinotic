<script setup lang="ts">
import logo from '~~/public/images/kinotic-logo-dark.svg?raw'

/**
 * The preview image of a page outside the docs, in place of the Docus image of the same name.
 */
defineProps<{ title?: string, description?: string }>()

const scaledLogo = logo.replace('width="158" height="28"', 'width="316" height="56"')
</script>

<template>
  <div class="w-full h-full flex flex-col justify-center items-center bg-[#08090A] px-[100px]">
    <div class="absolute top-0 right-0 w-[700px] h-[700px] bg-[radial-gradient(circle_at_top_right,rgba(236,31,82,0.28)_0%,rgba(236,31,82,0.08)_40%,transparent_70%)]" />
    <div class="absolute bottom-0 left-0 w-[700px] h-[700px] bg-[radial-gradient(circle_at_bottom_left,rgba(40,254,180,0.16)_0%,rgba(40,254,180,0.05)_40%,transparent_70%)]" />

    <!-- eslint-disable-next-line vue/no-v-html -->
    <div class="w-[316px] h-[56px] mb-[52px]" v-html="scaledLogo" />
    <h1 class="m-0 text-[56px] font-bold text-white leading-[1.15] text-center">
      {{ title }}
    </h1>
    <p class="m-0 mt-[24px] text-[28px] text-[#B4B4BB] leading-[1.45] text-center">
      {{ description }}
    </p>
  </div>
</template>
