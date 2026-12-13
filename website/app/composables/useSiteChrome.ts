import type { ComponentPublicInstance } from 'vue'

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
  const videoOpen = useState('site-video-open', () => false)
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
    openVid: () => {
      videoOpen.value = true
    },
    closeVid: () => {
      videoOpen.value = false
    },
    vidOpen: computed(() => videoOpen.value),
    openCk: () => consent.open(),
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
