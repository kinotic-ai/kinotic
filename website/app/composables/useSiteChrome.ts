import type { ComponentPublicInstance } from 'vue'

/** The "See how Kinotic works" video, played from a page's hero. */
const HOW_IT_WORKS_VIDEO = '8oOowmOBCzI'

/** A dropdown of the marketing site's navigation bar. */
type SiteNavMenu = 'platform' | 'solutions' | 'resources'

/**
 * The state of the marketing site's navigation bar and video dialog, shared by a site page and the
 * SiteNav, SiteFooter and SiteVideoModal components it renders.
 */
export function useSiteChrome() {
  const mobileMenuOpen = useState('site-mobile-menu-open', () => false)
  const openMenu = useState<SiteNavMenu | null>('site-open-menu', () => null)
  const scrolled = useState('site-scrolled', () => false)
  // The YouTube video playing in SiteVideoModal, or null while it is closed.
  const video = useState<string | null>('site-video', () => null)
  const consent = useCookieConsent()

  let sentinelObserver: IntersectionObserver | null = null

  const toggleMenu = (menu: SiteNavMenu) => {
    openMenu.value = openMenu.value === menu ? null : menu
  }

  return reactive({
    navCls: computed(() => `${scrolled.value ? 'is-scrolled' : ''}${mobileMenuOpen.value ? ' is-menu' : ''}`),
    menuCls: computed(() => (mobileMenuOpen.value ? 'is-open' : '')),
    menuExpanded: computed(() => String(mobileMenuOpen.value)),
    scrimCls: computed(() => (openMenu.value ? 'is-on' : '')),
    platCls: computed(() => (openMenu.value === 'platform' ? 'is-open' : '')),
    platExp: computed(() => String(openMenu.value === 'platform')),
    solCls: computed(() => (openMenu.value === 'solutions' ? 'is-open' : '')),
    solExp: computed(() => String(openMenu.value === 'solutions')),
    resCls: computed(() => (openMenu.value === 'resources' ? 'is-open' : '')),
    resExp: computed(() => String(openMenu.value === 'resources')),
    toggleMenu: () => {
      mobileMenuOpen.value = !mobileMenuOpen.value
    },
    platToggle: () => toggleMenu('platform'),
    solToggle: () => toggleMenu('solutions'),
    resToggle: () => toggleMenu('resources'),
    closeNav: () => {
      openMenu.value = null
      mobileMenuOpen.value = false
    },
    /** Plays the "See how Kinotic works" video. */
    openVid: () => {
      video.value = HOW_IT_WORKS_VIDEO
    },
    /** Plays the YouTube video with this id. */
    playVideo: (videoId: string) => {
      video.value = videoId
    },
    closeVid: () => {
      video.value = null
    },
    vidOpen: computed(() => video.value !== null),
    videoId: computed(() => video.value),
    openCk: () => consent.open(),
    /** The footer's Do Not Sell or Share My Personal Information link. */
    optOutCk: () => consent.optOutOfSharing(),
    /** Function ref for the element at the top of the page: the bar turns solid once it scrolls out of view. */
    sentRef: (el: Element | ComponentPublicInstance | null) => {
      sentinelObserver?.disconnect()
      sentinelObserver = null
      if (!(el instanceof Element) || typeof IntersectionObserver === 'undefined') return
      sentinelObserver = new IntersectionObserver((entries) => {
        scrolled.value = !entries[0]!.isIntersecting
      })
      sentinelObserver.observe(el)
    },
  })
}
