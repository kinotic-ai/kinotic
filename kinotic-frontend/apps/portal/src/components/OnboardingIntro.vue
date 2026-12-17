<template>
  <div class="absolute inset-0 z-10 flex items-end justify-center bg-[#1F1F1F] transition-opacity duration-700"
       :class="leaving ? 'opacity-0' : 'opacity-100'" aria-hidden="true">
    <canvas ref="stage" class="absolute inset-0 block h-full w-full" />
    <p class="relative mb-[190px] font-mono text-xs tracking-[2px] text-[#28FEB4]">
      <span class="intro-caption block whitespace-nowrap">GETTING YOUR WORKSPACE READY</span>
    </p>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'

/**
 * The intro a person sees the first time they open the onboarding: particles drift, settle into the Kinotic mark
 * drawn in characters, and the screen clears. Emits {@code done} when it is over.
 */
const emit = defineEmits<{ done: [] }>()

// The Kinotic mark as a grid of characters; a space is empty and a dot is a faint edge
const MASK = [
  '                   +#####           ', '                  +#####.           ', '                 .#####.            ',
  '                .#####+   .++++.    ', '                #####+   +#####.    ', '     .....     #####+   .#####.     ',
  '    .#####.   ######   .#####+      ', '   .#####+   +#####    #####+       ', '   #####+   +#####    #####+   .....',
  '  #####+   +#####.   ######   ######', ' ######   .#####.   +#####   +##### ', '+#####    #####+   +#####   +#####  ',
  '#####                       #####.  ', '####+                       #####   ', '####+  ++++++++   +++++++.  #####   ',
  '####+  ########  +########  #####   ', '####+  ########  +########  #####   ', '####+  ########  .#######+  #####   ',
  '####+                       #####   ', '####+                       #####   ', '#####+++++++++++++++++++++++#####   ',
  '#################################   ', '#################################   ', '#################################   '
]
// Brand green twice, so it leads, then red and white
const PALETTE = [[40, 254, 180], [40, 254, 180], [236, 31, 82], [255, 255, 255]]
// What a cell shows while it has not settled on its character
const NOISE = '01/<>+=*:;[]'
// Seconds into the intro at which the particles start to gather, turn into characters and settle
const GATHER_AT = 2.3
const GLYPHS_AT = 3.3
const SETTLED_AT = 3.9
// How long the settled mark is held before the intro fades, and the length of the fade
const FADE_AT_MS = 5000
const FADE_MS = 700
// How many particles are joined by lines while they drift
const LINKED = 110
const LINK_DISTANCE_SQUARED = 3600

interface Particle {
  x: number, y: number, vx: number, vy: number
  /** Where the particle settles. */
  tx: number, ty: number
  char: string, seed: number, radius: number, color: number[]
  /** Seconds this particle trails the others by. */
  lag: number
}

const stage = ref<HTMLCanvasElement | null>(null)
const leaving = ref(false)
let frameId = 0
let fadeTimer: ReturnType<typeof setTimeout> | undefined
let doneTimer: ReturnType<typeof setTimeout> | undefined

function ease(progress: number): number {
  const p = Math.min(1, Math.max(0, progress))
  return p * p * (3 - 2 * p)
}

function play(canvas: HTMLCanvasElement): void {
  const width = canvas.clientWidth
  const height = canvas.clientHeight
  const ratio = Math.min(window.devicePixelRatio || 1, 2)
  canvas.width = Math.round(width * ratio)
  canvas.height = Math.round(height * ratio)
  const g = canvas.getContext('2d')!
  g.setTransform(ratio, 0, 0, ratio, 0, 0)
  const scale = Math.min(1, (height * 0.44) / 384, (width * 0.8) / 432)
  const cellWidth = 12 * scale
  const cellHeight = 16 * scale
  const centerX = width / 2
  const centerY = height / 2 - 16
  const originX = centerX - (MASK[0].length * cellWidth) / 2
  const originY = centerY - (MASK.length * cellHeight) / 2
  const spread = Math.min(width, height) * 0.27
  const particles: Particle[] = []
  MASK.forEach((row, r) => {
    [...row].forEach((char, c) => {
      if (char !== ' ') {
        const angle = Math.random() * Math.PI * 2
        const distance = Math.sqrt(Math.random()) * spread
        particles.push({
          x: centerX + Math.cos(angle) * distance, y: centerY + Math.sin(angle) * distance, vx: 0, vy: 0,
          tx: originX + c * cellWidth + cellWidth / 2, ty: originY + r * cellHeight + cellHeight / 2,
          char: char === '.' ? ':' : char, seed: Math.random() * 100, radius: 1.4 + Math.random() * 2.8,
          color: PALETTE[Math.floor(Math.random() * PALETTE.length)],
          lag: Math.random() * 0.5 + (c / row.length) * 0.35
        })
      }
    })
  })
  const startedAt = performance.now()

  function frame(now: number): void {
    const t = (now - startedAt) / 1000
    // the trails the drifting particles leave are wiped as the mark turns crisp
    const crisp = ease((t - 3.4) / 0.8)
    g.globalCompositeOperation = 'source-over'
    g.fillStyle = `rgba(31,31,31,${0.22 + 0.78 * crisp})`
    g.fillRect(0, 0, width, height)
    g.globalCompositeOperation = 'lighter'
    const free = 1 - ease((t - GATHER_AT) / 1.4)
    for (const p of particles) {
      const flow = Math.sin(p.x * 0.006 + t * 0.9 + p.seed) + Math.cos(p.y * 0.006 - t * 0.7 + p.seed * 1.7)
      p.vx = (p.vx + Math.cos(flow * 3.1) * 0.16 * free + (centerX - p.x) * 0.0006) * 0.94
      p.vy = (p.vy + Math.sin(flow * 3.1) * 0.16 * free + (centerY - p.y) * 0.0006) * 0.94
      p.x += p.vx
      p.y += p.vy
      const gathered = ease((t - GATHER_AT - p.lag) / 1.1)
      const x = p.x + (p.tx - p.x) * gathered
      const y = p.y + (p.ty - p.y) * gathered
      const glyph = ease((t - GLYPHS_AT - p.lag) / 0.45)
      if (glyph < 1) {
        const alpha = (1 - glyph) * Math.min(1, t / 0.6) * 0.85
        const radius = p.radius * (1 + 0.35 * Math.sin(t * 2.4 + p.seed))
        g.fillStyle = `rgba(${p.color.join(',')},${alpha})`
        g.beginPath()
        g.arc(x, y, radius, 0, Math.PI * 2)
        g.fill()
        g.fillStyle = `rgba(${p.color.join(',')},${alpha * 0.12})`
        g.beginPath()
        g.arc(x, y, radius * 3.4, 0, Math.PI * 2)
        g.fill()
      }
      if (glyph > 0) {
        const settled = t > SETTLED_AT + p.lag * 1.4
        const char = settled ? p.char : NOISE.charAt(Math.floor(t * 16 + p.seed) % NOISE.length)
        g.fillStyle = settled
            ? `rgba(40,254,180,${glyph * (0.92 + 0.08 * Math.sin(t * 5 + p.seed))})`
            : `rgba(255,255,255,${glyph * 0.7})`
        g.font = `600 ${Math.round(15 * scale)}px 'JetBrains Mono Variable', ui-monospace, monospace`
        g.textAlign = 'center'
        g.textBaseline = 'middle'
        g.fillText(char, p.tx, p.ty)
      }
    }
    if (free > 0.02) {
      g.lineWidth = 0.6
      const linked = particles.slice(0, LINKED)
      linked.forEach((a, index) => {
        for (const b of linked.slice(index + 1)) {
          const distanceSquared = (a.x - b.x) ** 2 + (a.y - b.y) ** 2
          if (distanceSquared < LINK_DISTANCE_SQUARED) {
            g.strokeStyle = `rgba(40,254,180,${(1 - distanceSquared / LINK_DISTANCE_SQUARED) * 0.22 * free})`
            g.beginPath()
            g.moveTo(a.x, a.y)
            g.lineTo(b.x, b.y)
            g.stroke()
          }
        }
      })
    }
    frameId = requestAnimationFrame(frame)
  }

  g.fillStyle = '#1F1F1F'
  g.fillRect(0, 0, width, height)
  frameId = requestAnimationFrame(frame)
}

onMounted(() => {
  if (stage.value) {
    play(stage.value)
  }
  fadeTimer = setTimeout(() => { leaving.value = true }, FADE_AT_MS)
  doneTimer = setTimeout(() => emit('done'), FADE_AT_MS + FADE_MS)
})

onUnmounted(() => {
  cancelAnimationFrame(frameId)
  clearTimeout(fadeTimer)
  clearTimeout(doneTimer)
})
</script>

<style scoped>
.intro-caption {
  animation: intro-caption-reveal 5s linear both;
}

@keyframes intro-caption-reveal {
  0%, 9% { clip-path: inset(0 100% 0 0); }
  17%, 86% { clip-path: inset(0 0 0 0); }
  94%, 100% { clip-path: inset(0 100% 0 0); }
}
</style>
