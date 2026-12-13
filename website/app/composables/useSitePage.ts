import type { ComponentPublicInstance } from 'vue'
import { trackClarityEvent } from '~/utils/clarity'
import { trackGoogleAnalyticsEvent } from '~/utils/googleAnalytics'

const INSTALL_COMMAND = 'curl -fsSL https://kinotic.ai/install | sh'
const SIGNUP_URL = 'https://portal.kinotic.ai/signup'

/** The coding agents the "one prompt" tabs offer, with the commands that install the Kinotic plugin in each. */
const AGENTS = [
  {
    name: 'Claude Code',
    commands: ['   claude plugin marketplace add kinotic-ai/agent-plugin', '   claude plugin install kinotic@kinotic'],
  },
  {
    name: 'Codex',
    commands: ['   codex plugin marketplace add kinotic-ai/agent-plugin', '   codex plugin add kinotic@kinotic'],
  },
  {
    name: 'Grok Build',
    commands: ['   grok plugin install kinotic-ai/agent-plugin --trust'],
  },
]

// Accordion steps and scroll-tracked feature cards on the page with the most of each.
const STEP_COUNT = 5
const FEATURE_CARD_COUNT = 9

// The direction of a feature-to-feature slide survives the navigation in session storage, so the next
// page can slide in from the matching side; a marker older than this belongs to some earlier visit.
const SLIDE_KEY = 'k-slide'
const SLIDE_MAX_AGE_MS = 4000

type SlideDirection = 'next' | 'prev'
type RefTarget = Element | ComponentPublicInstance | null

function elementOf(target: RefTarget): HTMLElement | null {
  const el = target instanceof Element ? target : (target?.$el as Element | undefined)
  return el instanceof HTMLElement ? el : null
}

function track(name: string, params?: Record<string, string>) {
  trackGoogleAnalyticsEvent(name, params)
  trackClarityEvent(name, params)
}

async function copyText(text: string): Promise<boolean> {
  let copied = false
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text)
      copied = true
    }
  } catch {
    // A refused clipboard leaves the text on screen for the visitor to select.
  }
  return copied
}

function readSlideIn(): SlideDirection | null {
  let marker: string | null = null
  try {
    marker = sessionStorage.getItem(SLIDE_KEY)
    sessionStorage.removeItem(SLIDE_KEY)
  } catch {
    // Storage can be unavailable in private modes; the page then appears without a slide.
  }
  const [direction, at] = marker?.split(':') ?? []
  const fresh = Date.now() - Number(at) < SLIDE_MAX_AGE_MS
  return (direction === 'next' || direction === 'prev') && fresh ? direction : null
}

function markSlide(direction: SlideDirection) {
  try {
    sessionStorage.setItem(SLIDE_KEY, `${direction}:${Date.now()}`)
  } catch {
    // Without storage the next page appears without a slide.
  }
}

/** Where on the page a sign-up link sits, sent with its click so each placement's clicks can be compared. */
function signupPlacement(link: Element): string {
  let placement: string
  if (link.closest('.k-nav')) placement = 'nav'
  else if (link.closest('#home')) placement = 'hero'
  else if (link.closest('.k-grain')) placement = 'cta'
  else placement = link.closest('section[id]')?.id ?? 'page'
  return placement
}

/**
 * The interactive state of a marketing site page: the navigation bar, the "one prompt" agent tabs and
 * install command, the walkthrough accordion, the scroll-tracked feature cards, and the slide between
 * feature pages. Records Kinotic Cloud sign-up clicks, prompt copies and install command copies as
 * analytics events.
 */
export function useSitePage() {
  const chrome = useSiteChrome()

  const agent = ref(0)
  const step = ref(0)
  const featureCard = ref(0)
  const copyStatus = ref('')
  const promptStatus = ref('')
  const slideIn = ref<SlideDirection | null>(null)
  const slideOut = ref<SlideDirection | null>(null)
  const nextSectionVisible = ref(false)

  let featureCardList: HTMLElement | null = null
  let prevLink: HTMLElement | null = null
  let nextLink: HTMLElement | null = null
  let nextSectionObserver: IntersectionObserver | null = null
  let sliding = false
  let unmounted = false

  const slideTo = (direction: SlideDirection) => () => {
    if (sliding) return
    sliding = true
    markSlide(direction)
    slideOut.value = direction
    // The page slides out before the hidden link navigates, so the next page can slide in after it.
    setTimeout(() => {
      ;(direction === 'next' ? nextLink : prevLink)?.click()
      setTimeout(() => {
        sliding = false
        if (!unmounted) slideOut.value = null
      }, 700)
    }, 340)
  }

  const onScroll = () => {
    if (!featureCardList) return
    const middle = window.innerHeight / 2
    let closest = 0
    let closestDistance = Infinity
    Array.from(featureCardList.children).forEach((card, index) => {
      const box = (card.firstElementChild ?? card).getBoundingClientRect()
      const distance = Math.abs(box.top + box.height / 2 - middle)
      if (distance < closestDistance) {
        closestDistance = distance
        closest = index
      }
    })
    featureCard.value = closest
  }

  const onClick = (event: MouseEvent) => {
    const link = (event.target as Element | null)?.closest?.(`.k-page a[href^="${SIGNUP_URL}"]`)
    if (!link) return
    const placement = signupPlacement(link)
    // Tagged as CloudBetaLink tags it, so Clarity reports one placement dimension across the site.
    trackGoogleAnalyticsEvent('cloud_beta_cta_clicked', { placement })
    trackClarityEvent('cloud_beta_cta_clicked', { cloud_beta_cta_placement: placement })
  }

  onMounted(() => {
    slideIn.value = readSlideIn()
    window.addEventListener('scroll', onScroll, { passive: true })
    document.addEventListener('click', onClick)
  })

  onBeforeUnmount(() => {
    unmounted = true
    window.removeEventListener('scroll', onScroll)
    document.removeEventListener('click', onClick)
    nextSectionObserver?.disconnect()
  })

  const indexed = <T>(count: number, value: (index: number) => T, prefix: string) =>
    Object.fromEntries(Array.from({ length: count }, (_, index) => [`${prefix}${index}`, value(index)]))

  return reactive({
    sentRef: chrome.sentRef,
    closeNav: chrome.closeNav,
    openVid: chrome.openVid,
    playVideo: chrome.playVideo,

    aiTool: computed(() => AGENTS[agent.value]!.name),
    isClaude: computed(() => agent.value === 0),
    isCodex: computed(() => agent.value === 1),
    isGrok: computed(() => agent.value === 2),
    ...indexed(AGENTS.length, index => computed(() => (agent.value === index ? 'is-on' : '')), 'a'),
    ...indexed(AGENTS.length, index => computed(() => String(agent.value === index)), 's'),
    ...indexed(AGENTS.length, index => () => {
      agent.value = index
      promptStatus.value = ''
    }, 'p'),
    promptStatus,
    copyPrompt: async () => {
      const text = [
        'I want to build and deploy an app on Kinotic. Set yourself up first:',
        '',
        '1. Install the Kinotic plugin by running:',
        ...AGENTS[agent.value]!.commands,
        '2. Tell me what I need to do to sign in to Kinotic.',
        '3. Then ask me what I want to build.',
      ].join('\n')
      const copied = await copyText(text)
      promptStatus.value = copied ? 'Copied' : 'Select the text to copy'
      if (copied) track('agent_prompt_copied', { agent: AGENTS[agent.value]!.name })
    },
    copyStatus,
    copy: async () => {
      const copied = await copyText(INSTALL_COMMAND)
      copyStatus.value = copied ? 'Copied' : 'Select to copy'
      if (copied) track('install_command_copied')
    },

    ...indexed(STEP_COUNT, index => computed(() => (step.value === index ? 'is-open' : '')), 'c'),
    ...indexed(STEP_COUNT, index => computed(() => String(step.value === index)), 'e'),
    ...indexed(STEP_COUNT, index => () => {
      step.value = index
    }, 'o'),

    ftRef: (target: RefTarget) => {
      featureCardList = elementOf(target)
    },
    ...indexed(FEATURE_CARD_COUNT, index => computed(() => (featureCard.value === index ? 'is-on' : '')), 'f'),

    slideCls: computed(() => {
      let cls = ''
      if (slideOut.value) cls = `is-out-${slideOut.value}`
      else if (slideIn.value) cls = `is-in-${slideIn.value}`
      return cls
    }),
    tabsCls: computed(() => (nextSectionVisible.value ? 'is-off' : '')),
    goPrev: slideTo('prev'),
    goNext: slideTo('next'),
    markPrev: () => markSlide('prev'),
    markNext: () => markSlide('next'),
    prevRef: (target: RefTarget) => {
      prevLink = elementOf(target)
    },
    nextRef: (target: RefTarget) => {
      nextLink = elementOf(target)
    },
    /** Function ref for the closing "next feature" section: the floating feature tabs hide while it is on screen. */
    nxRef: (target: RefTarget) => {
      nextSectionObserver?.disconnect()
      nextSectionObserver = null
      const el = elementOf(target)
      if (!el || typeof IntersectionObserver === 'undefined') return
      nextSectionObserver = new IntersectionObserver((entries) => {
        nextSectionVisible.value = entries[0]!.isIntersecting
      })
      nextSectionObserver.observe(el)
    },
  })
}
