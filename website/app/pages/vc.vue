<script setup lang="ts">
// The page for investors, ported from the "VC" board of the Kinotic website design and shared by URL.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Kinotic — Our story', description: 'Kinotic is the convergence of more than two decades of building software, infrastructure and products together.', robots: 'noindex, nofollow' })

useHead({ htmlAttrs: { class: 'k-smooth-scroll' } })

const ui = useSiteChrome()
</script>

<template>
  <div class="k-site-vc">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteVideoModal />
<div class="k-nav" :class="ui.navCls">
<div class="k-nav-pad">
<header class="k-nav-bar">
<nav class="k-nav-row" aria-label="Main navigation">
<NuxtLink to="/" aria-label="Kinotic home" @click="ui.closeNav" style="display: inline-flex; align-items: center; min-height: 44px; text-decoration: none">
<img class="k-logo k-logo-light" src="/images/site/kinotic-logo-white.svg" alt="Kinotic" style="width: 137px; height: 24px" decoding="async">
<img class="k-logo k-logo-dark" src="/images/site/kinotic-logo-dark.svg" alt="Kinotic" style="width: 137px; height: 24px" decoding="async">
</NuxtLink>
<button type="button" class="k-toggle" aria-label="Menu" :aria-expanded="ui.menuExpanded" @click="ui.toggleMenu">
<svg viewBox="0 0 20 20" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" aria-hidden="true"><path d="M3 5.5h14M3 10h14M3 14.5h14"></path></svg>
</button>
<div class="k-menu" :class="ui.menuCls">
<div class="k-menu-links">
<a class="k-nav-link" href="#home" @click="ui.closeNav">About us</a>
<a class="k-nav-link" href="#partners" @click="ui.closeNav">Partners</a>
<a class="k-nav-link" href="#demo" @click="ui.closeNav">Product demo</a>
<a class="k-nav-link" href="#deck" @click="ui.closeNav">Investor deck</a>
<a class="k-nav-link" href="#roadmap" @click="ui.closeNav">Roadmap</a>
</div>
<a class="k-btn k-nav-cta" href="#cta" @click="ui.closeNav">Contact us</a>
</div>
</nav>
</header>
</div>
</div>
<button type="button" class="k-scrim" :class="ui.scrimCls" aria-label="Close menu" tabindex="-1" @click="ui.closeNav"></button>

<div style="background-color: #08090A; background-image: linear-gradient(rgba(255,255,255,0.04) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,0.04) 1px, transparent 1px); background-size: 72px 72px, 72px 72px; background-position: 28px 24px, 28px 24px; overflow: hidden">
<section id="home" style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: calc(clamp(48px, 7cqi, 90px) + clamp(16px, 3.4cqi, 44px) + 44px); padding-bottom: clamp(72px, 14cqi, 180px); text-align: center; isolation: isolate">
<div style="margin-bottom: 16px; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.08em; text-transform: uppercase; color: #28FEB4; text-align: center">About us</div>
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(44px, 5.4cqi, 68px); line-height: 1.04; letter-spacing: -0.03em; color: #ffffff">Our Story</h1>
<p style="margin: 28px auto 0; max-width: 820px; font-family: var(--font-body); font-size: clamp(16px, 1.5cqi, 18px); line-height: 1.55; color: #8A8A92; text-wrap: balance">Kinotic did not begin with the AI boom. It is the convergence of more than two decades of building software, infrastructure and products together.</p>
<div style="position: relative; max-width: 900px; margin: clamp(48px, 7cqi, 90px) auto 0">
<div aria-hidden="true" style="position: absolute; z-index: -1; inset: -11% -8%; background: radial-gradient(ellipse 50% 50% at 50% 50%, rgba(236,31,82,0.55) 0%, rgba(236,31,82,0.22) 45%, transparent 72%); filter: blur(28px); pointer-events: none"></div>
<div aria-hidden="true" style="position: absolute; z-index: -1; left: -26%; top: 4%; width: 34%; height: 70%; background: radial-gradient(ellipse 50% 50% at 50% 50%, rgba(20,150,104,0.5) 0%, transparent 70%); filter: blur(30px); pointer-events: none"></div>
<button type="button" @click="ui.playVideo('K3du2BlRYPI')" class="k-ab-video" aria-label="Play the founders video" style="position: relative; display: flex; align-items: center; justify-content: center; width: 100%; aspect-ratio: 16 / 9; padding: 0; border: 1px solid rgba(255,255,255,0.09); border-radius: clamp(12px, 1.5cqi, 18px); background: #0E0E10; overflow: hidden; cursor: pointer">
<img src="/images/site/founders-conversation.jpg" alt="The three Kinotic founders seated in conversation" style="position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover" decoding="async">
<span aria-hidden="true" style="position: absolute; inset: 0; background: rgba(0,0,0,0.12)"></span>
<span class="k-ab-play" aria-hidden="true" style="position: relative"><svg viewBox="0 0 44 44" width="40%" height="40%" fill="none" stroke="#ffffff" stroke-width="2" stroke-linejoin="round"><path d="M35.5 18.6c2.9 1.7 2.9 5.1 0 6.8L15.9 36.7c-2.9 1.7-6.5-.4-6.5-3.4V10.7c0-3 3.6-5.1 6.500-3.400L35.5 18.6Z"></path></svg></span>
</button>
</div>
</section>
</div>

<main>
<section id="longform" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div class="k-grain" style="box-sizing: border-box; display: flex; flex-wrap: wrap; align-items: center; gap: 36px clamp(40px, 7.9cqi, 100px); padding: clamp(32px, 7.9cqi, 100px) clamp(24px, 6.3cqi, 80px); border-radius: clamp(20px, 2.8cqi, 32px); background: radial-gradient(ellipse 46% 44% at 82% 108%, rgba(236,31,82,0.5) 0%, transparent 100%), radial-gradient(ellipse 44% 40% at 16% 110%, rgba(40,254,180,0.22) 0%, transparent 100%), #08090A">
<button type="button" @click="ui.playVideo('9b5afQQb0o0')" aria-label="Play the full founders story" style="flex: 1 1 320px; min-width: 0; max-width: 460px; aspect-ratio: 16 / 9; padding: 0; border: 1px solid #2B2A32; border-radius: 14px; background: #0E0E10; overflow: hidden; cursor: pointer"><img src="/images/site/founders-story-poster.jpg" alt="Prototype to production: the story behind Kinotic" style="display: block; width: 100%; height: 100%; object-fit: cover" loading="lazy" decoding="async"></button>
<div style="flex: 1 1 320px; min-width: 0">
<span style="display: inline-flex; padding: 6px 10px; border-radius: 3px; background: rgba(40,254,180,0.1); font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.14em; text-transform: uppercase; color: #28FEB4">Long-form · 1 hr 13 min</span>
<h2 style="margin: 22px 0 0; max-width: 440px; font-family: var(--font-display); font-weight: 500; font-size: clamp(28px, 3.1cqi, 40px); line-height: 1.18; letter-spacing: -0.02em; color: #ffffff; text-wrap: balance">Really want to know our story?</h2>
<p style="margin: 20px 0 0; max-width: 420px; font-family: var(--font-body); font-size: clamp(16px, 1.5cqi, 18px); line-height: 1.4; color: #BDC1C9; text-wrap: pretty">The full founders conversation — where the idea came from, why now, and how two decades of shipping led to Kinotic.</p>
<button type="button" @click="ui.playVideo('9b5afQQb0o0')" class="k-btn" style="display: inline-flex; align-items: center; gap: 10px; min-height: 44px; margin-top: 28px; padding: 0 24px; border: 0; border-radius: var(--radius-sm); background: #ffffff; font-family: var(--font-mono); font-size: 13px; color: #171717; cursor: pointer"><svg viewBox="0 0 44 44" width="12" height="12" aria-hidden="true"><path d="M35.5 18.6c2.9 1.7 2.9 5.1 0 6.8L15.9 36.7c-2.9 1.7-6.5-.4-6.5-3.4V10.7c0-3 3.6-5.1 6.500-3.400L35.5 18.6Z" fill="#171717"></path></svg>Watch the full story</button>
</div>
</div>
</div>
</section>
<section id="founders" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(32px, 3.9cqi, 50px); line-height: 1.14; letter-spacing: -0.03em; color: #171717; text-wrap: balance; text-align: center">Meet the founders</h2>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 290px), 1fr)); gap: 24px; margin-top: clamp(32px, 4.4cqi, 56px)">
<article style="display: flex; flex-direction: column; min-width: 0; border: 1px solid #2B2A32; border-radius: var(--radius-xl); background: #08090A; overflow: hidden">
<div style="position: relative; aspect-ratio: 362 / 360; background: #0C0D0F">
<img src="/images/site/founder-navid-mitchell.jpg" alt="Navid Mitchell" style="display: block; width: 100%; height: 100%; object-fit: cover" loading="lazy" decoding="async">
<a class="k-ab-li" href="https://www.linkedin.com/in/navidmitchell/" target="_blank" rel="noreferrer" aria-label="Navid Mitchell on LinkedIn" style="position: absolute; top: 16px; right: 16px; display: inline-flex; align-items: center; justify-content: center; width: 36px; height: 36px; border: 1px solid rgba(255,255,255,0.14); border-radius: 4px; background: rgba(8,9,10,0.7)"><img src="/images/site/icon-linkedin-small.png" alt="" style="width: 16px; height: 16px" loading="lazy" decoding="async"></a>
</div>
<div style="flex: 1 1 auto; padding: 32px 32px 40px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.2; letter-spacing: -0.01em; color: #ffffff">Navid Mitchell</h3>
<div style="margin-top: 12px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.14em; text-transform: uppercase; color: #28FEB4">Co-founder / <abbr title="Chief Executive Officer" style="text-decoration: none">CEO</abbr></div>
<p style="margin: 18px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.55; color: #BDC1C9; text-wrap: pretty">Two decades architecting cloud, embedded and data-infrastructure systems — with a conviction that quality software comes from building the platform right, not patching it later.</p>
</div>
</article>
<article style="display: flex; flex-direction: column; min-width: 0; border: 1px solid #2B2A32; border-radius: var(--radius-xl); background: #08090A; overflow: hidden">
<div style="position: relative; aspect-ratio: 362 / 360; background: #0C0D0F">
<img src="/images/site/founder-nicholas-padilla.jpg" alt="Nicholas Padilla" style="display: block; width: 100%; height: 100%; object-fit: cover" loading="lazy" decoding="async">
<a class="k-ab-li" href="https://www.linkedin.com/in/nicholaspadilla/" target="_blank" rel="noreferrer" aria-label="Nicholas Padilla on LinkedIn" style="position: absolute; top: 16px; right: 16px; display: inline-flex; align-items: center; justify-content: center; width: 36px; height: 36px; border: 1px solid rgba(255,255,255,0.14); border-radius: 4px; background: rgba(8,9,10,0.7)"><img src="/images/site/icon-linkedin-small.png" alt="" style="width: 16px; height: 16px" loading="lazy" decoding="async"></a>
</div>
<div style="flex: 1 1 auto; padding: 32px 32px 40px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.2; letter-spacing: -0.01em; color: #ffffff">Nicholas Padilla</h3>
<div style="margin-top: 12px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.14em; text-transform: uppercase; color: #28FEB4">Co-founder / <abbr title="Chief Technology Officer" style="text-decoration: none">CTO</abbr></div>
<p style="margin: 18px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.55; color: #BDC1C9; text-wrap: pretty">Engineer's engineer — cloud, embedded and big-data systems across two decades, and a long-time collaborator with Navid on the platforms Kinotic grew out of.</p>
</div>
</article>
<article style="display: flex; flex-direction: column; min-width: 0; border: 1px solid #2B2A32; border-radius: var(--radius-xl); background: #08090A; overflow: hidden">
<div style="position: relative; aspect-ratio: 362 / 360; background: #0C0D0F">
<img src="/images/site/founder-jimmy-gramblin.jpg" alt="Jimmy Gramblin" style="display: block; width: 100%; height: 100%; object-fit: cover" loading="lazy" decoding="async">
<a class="k-ab-li" href="https://www.linkedin.com/in/jimmygramblin/" target="_blank" rel="noreferrer" aria-label="Jimmy Gramblin on LinkedIn" style="position: absolute; top: 16px; right: 16px; display: inline-flex; align-items: center; justify-content: center; width: 36px; height: 36px; border: 1px solid rgba(255,255,255,0.14); border-radius: 4px; background: rgba(8,9,10,0.7)"><img src="/images/site/icon-linkedin-small.png" alt="" style="width: 16px; height: 16px" loading="lazy" decoding="async"></a>
</div>
<div style="flex: 1 1 auto; padding: 32px 32px 40px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.2; letter-spacing: -0.01em; color: #ffffff">Jimmy Gramblin</h3>
<div style="margin-top: 12px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.14em; text-transform: uppercase; color: #28FEB4">Co-founder / <abbr title="Chief Creative Officer" style="text-decoration: none">CCO</abbr></div>
<p style="margin: 18px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.55; color: #BDC1C9; text-wrap: pretty">Design leader with 20+ years shaping products and brands for the world's leading companies. Believes good design is artful restraint — and that platforms should feel that way too.</p>
</div>
</article>
</div>
</div>
</section>
<section id="story" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(64px, 9.4cqi, 120px); padding-bottom: clamp(64px, 9.4cqi, 120px); display: flex; flex-wrap: wrap; align-items: center; gap: 32px clamp(40px, 9cqi, 120px)">
<div style="flex: 1 1 320px; min-width: 0; max-width: 420px">
<div style="margin-bottom: 16px; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.08em; text-transform: uppercase; color: #087A58">The founder story</div>
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(32px, 3.9cqi, 50px); line-height: 1.14; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Built by people who've shipped the hard way</h2>
</div>
<div style="flex: 1.4 1 380px; min-width: 0; max-width: 560px"><p style="margin: 0; font-family: var(--font-body); font-size: 16px; line-height: 1.6; color: #2B2A32; text-wrap: pretty">We've spent our careers building software the traditional way — cloud platforms, embedded systems, data infrastructure, and the design of products used by millions. We've stood up the pipelines, carried the pagers, and watched great ideas die in the gap between a prototype and a production system.</p><p style="margin: 20px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.6; color: #2B2A32; text-wrap: pretty">Kinotic is our answer to that gap. A software factory where the entire operational stack — data, services, pipelines, security, observability — is the platform's job, so the only thing left between you and a running business is the idea itself.</p><p style="margin: 20px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.6; color: #2B2A32; text-wrap: pretty">We believe the next great software companies won't be built by the biggest teams. They'll be built by the clearest thinkers.</p></div>
</div>
</section>
<section id="partners" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; align-items: center; gap: 40px clamp(40px, 7.9cqi, 100px)">
<div style="position: relative; flex: 0.95 1 340px; min-width: 0; max-width: 520px; aspect-ratio: 520 / 504; border-radius: clamp(16px, 2.1cqi, 24px); background: radial-gradient(ellipse 50% 50% at 50% 50%, rgba(40,254,180,0.14) 0%, rgba(40,254,180,0) 70%), #0F1011; overflow: hidden">
<svg viewBox="0 0 480 480" width="100%" height="100%" fill="none" style="position: relative; display: block; overflow: visible" role="img" aria-label="Our experience and your guidance join into a shared path toward market traction"><defs><linearGradient id="partners-out" x1="0" y1="262" x2="0" y2="396" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#28FEB4" stop-opacity=".55"></stop><stop offset="1" stop-color="#28FEB4"></stop></linearGradient></defs><g font-family="Inter, system-ui, sans-serif" text-anchor="middle"><text x="104" y="62" font-size="13" letter-spacing=".2" fill="#28FEB4">OUR EXPERIENCE</text><text x="104" y="86" font-size="11" letter-spacing=".2" fill="#7C7C85">Building &amp; delivering</text><text x="376" y="62" font-size="13" letter-spacing=".2" fill="#FF3D6E">YOUR GUIDANCE</text><text x="376" y="86" font-size="11" letter-spacing=".2" fill="#7C7C85">Strategy &amp; mentorship</text></g><path d="M104 116 V150 C104 214 240 192 240 250" stroke="#28FEB4" stroke-opacity=".18" stroke-width="8" stroke-linecap="round"></path><path d="M376 116 V150 C376 214 240 192 240 250" stroke="#EC1F52" stroke-opacity=".18" stroke-width="8" stroke-linecap="round"></path><path d="M104 116 V150 C104 214 240 192 240 250" stroke="#28FEB4" stroke-width="2" stroke-linecap="round"></path><path d="M376 116 V150 C376 214 240 192 240 250" stroke="#EC1F52" stroke-width="2" stroke-linecap="round"></path><path class="k-vc-flow" d="M104 116 V150 C104 214 240 192 240 250" stroke="#E6FFF5" stroke-width="2" stroke-linecap="round"></path><path class="k-vc-flow" d="M376 116 V150 C376 214 240 192 240 250" stroke="#FFE3EA" stroke-width="2" stroke-linecap="round"></path><circle cx="104" cy="116" r="4.5" fill="#28FEB4"></circle><circle cx="376" cy="116" r="4.5" fill="#EC1F52"></circle><path d="M240 280 V390" stroke="#28FEB4" stroke-opacity=".16" stroke-width="10" stroke-linecap="round"></path><path d="M240 280 V392" stroke="url(#partners-out)" stroke-width="2.5" stroke-linecap="round"></path><path class="k-vc-flow is-out" d="M240 280 V392" stroke="#E6FFF5" stroke-width="2.5" stroke-linecap="round"></path><path d="M231 384 L240 394 L249 384" stroke="#28FEB4" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"></path><circle cx="240" cy="265" r="15" fill="#0F1011" stroke="#28FEB4" stroke-width="1.6"></circle><circle cx="240" cy="265" r="24" stroke="#28FEB4" stroke-opacity=".18" stroke-width="1"></circle><circle cx="240" cy="265" r="5" fill="#28FEB4"></circle><line x1="268" y1="265" x2="296" y2="265" stroke="#3A3A42" stroke-width="1"></line><text x="306" y="269" font-family="Inter, system-ui, sans-serif" font-size="11.5" letter-spacing=".3" fill="#C9C9CE">TOGETHER</text><text x="240" y="436" text-anchor="middle" font-family="Inter, system-ui, sans-serif" font-size="14" letter-spacing=".5" fill="#28FEB4">MARKET TRACTION</text></svg>
</div>
<div style="flex: 1.05 1 400px; min-width: 0">
<div style="margin-bottom: 16px; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.08em; text-transform: uppercase; color: #087A58">Building together</div>
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(32px, 3.9cqi, 50px); line-height: 1.1; letter-spacing: -0.03em; color: #171717"><span style="display: block">The partners</span><span class="k-serif" style="display: block">we’re looking for.</span></h2>
<div style="max-width: 560px; margin-top: clamp(24px, 3.4cqi, 40px)"><p style="margin: 0; font-family: var(--font-body); font-size: 16px; line-height: 1.6; color: #2B2A32; text-wrap: pretty">Between us, we’ve built successful software services businesses. Kinotic is our first software product business, and we recognize that building a great platform and building a repeatable path to market require different experience.</p><p style="margin: 20px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.6; color: #2B2A32; text-wrap: pretty">We’re looking for investors who want to be actively involved: challenging our assumptions, helping us sharpen our business strategy, and mentoring us as we find our first customers and build market traction. Our commercial plan is still taking shape, and we want partners who bring experience, judgment, and relationships to help us develop and test it.</p><p style="margin: 20px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.6; color: #2B2A32; text-wrap: pretty">We bring deep technical and design experience, a history of working together, and the commitment to execute. We’re seeking investors whose involvement goes beyond capital.</p></div>
</div>
</div>
</section>
<section id="demo" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div style="margin-bottom: 16px; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.08em; text-transform: uppercase; color: #087A58">Product demo</div>
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(32px, 3.9cqi, 50px); line-height: 1.14; letter-spacing: -0.03em; color: #171717; text-wrap: balance">See the <span class="k-serif">product in motion</span></h2>
<article style="display: flex; flex-wrap: wrap; align-items: center; gap: 20px 40px; box-sizing: border-box; margin-top: clamp(32px, 4.4cqi, 56px); padding: 16px; border: 1px solid #E3E3EA; border-radius: 20px; background: #ffffff">
<button type="button" @click="ui.playVideo('rApdW9iKt3g')" aria-label="Play Why Kinotic?" style="position: relative; display: block; flex: 3 1 420px; min-width: 0; aspect-ratio: 16 / 9; padding: 0; border: 1px solid #E3E3EA; border-radius: clamp(10px, 1.5cqi, 18px); background: #0E0E10; overflow: hidden; cursor: pointer"><img src="/images/site/video-why-kinotic.jpg" alt="Why Kinotic?" style="position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover" loading="lazy" decoding="async"></button>
<div style="flex: 1 1 240px; min-width: 0; box-sizing: border-box; padding: 8px 24px 16px 8px">
<div style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.12em; color: #087A58">01 · 2:46</div>
<h3 style="margin: 14px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Why Kinotic?</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">AI can write code. But can it ship? The gap between a prototype and a production system, and why Kinotic exists to close it.</p>
</div>
</article>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 380px), 1fr)); gap: 24px; margin-top: 24px">
<article style="min-width: 0; box-sizing: border-box; padding: 16px 16px 40px; border: 1px solid #E3E3EA; border-radius: 20px; background: #ffffff">
<button type="button" @click="ui.playVideo('wHOcN2r82t4')" aria-label="Play Core Capabilities" style="position: relative; display: block; width: 100%; aspect-ratio: 16 / 9; padding: 0; border: 1px solid #E3E3EA; border-radius: 10px; background: #0E0E10; overflow: hidden; cursor: pointer"><img src="/images/site/video-core-capabilities.jpg" alt="Core Capabilities" style="position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover" loading="lazy" decoding="async"></button>
<div style="padding: 28px 24px 0">
<div style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.12em; color: #087A58">02 · 3:02</div>
<h3 style="margin: 14px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Core Capabilities</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">AI app development, CI/CD and cloud deployment in one platform — what Kinotic takes off your plate.</p>
</div>
</article>
<article style="min-width: 0; box-sizing: border-box; padding: 16px 16px 40px; border: 1px solid #E3E3EA; border-radius: 20px; background: #ffffff">
<button type="button" @click="ui.playVideo('8oOowmOBCzI')" aria-label="Play Getting Started" style="position: relative; display: block; width: 100%; aspect-ratio: 16 / 9; padding: 0; border: 1px solid #E3E3EA; border-radius: 10px; background: #0E0E10; overflow: hidden; cursor: pointer"><img src="/images/site/video-getting-started.jpg" alt="Getting Started" style="position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover" loading="lazy" decoding="async"></button>
<div style="padding: 28px 24px 0">
<div style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.12em; color: #087A58">03 · 4:50</div>
<h3 style="margin: 14px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Getting Started</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Build and deploy an AI application with Claude Code, from a blank workspace to a live environment.</p>
</div>
</article>
</div>
</div>
</section>
<section id="deck" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div style="margin-bottom: 16px; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.08em; text-transform: uppercase; color: #087A58">Investor deck</div>
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(32px, 3.9cqi, 50px); line-height: 1.14; letter-spacing: -0.03em; color: #171717; text-wrap: balance">The deck</h2>
<p style="margin: 16px 0 0; max-width: 600px; font-family: var(--font-body); font-size: 17px; line-height: 1.5; color: #45444A; text-wrap: pretty">The full investor presentation — market, product, traction and the raise. Flip through it here or open it in a new tab.</p>
<div style="margin-top: clamp(32px, 4.4cqi, 52px); border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #ffffff; overflow: hidden">
<div style="position: relative; aspect-ratio: 16 / 9; background: #08090A; overflow: hidden"><iframe src="https://embed.figma.com/deck/cd4CJyhT2hIRJ4mk7IOEpr/Investor-Deck---Website?node-id=4042-211&embed-host=kinotic&scaling=contain&theme=dark&hide-ui=1&hotspot-hints=0&footer=false" title="Kinotic investor deck" loading="lazy" allowfullscreen style="display: block; width: 100%; height: 100%; border: 0"></iframe></div>
<div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 16px; padding: 20px clamp(20px, 2.6cqi, 32px); border-top: 1px solid #E3E3EA">
<span style="font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.04em; color: #6B6B73">Use ← → to move between slides</span>
<a class="k-btn" href="https://www.figma.com/deck/cd4CJyhT2hIRJ4mk7IOEpr/Investor-Deck---Website?node-id=4042-211" target="_blank" rel="noreferrer" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); background: #171717; font-family: var(--font-mono); font-size: 14px; color: #ffffff; text-decoration: none">Open full deck <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></a>
</div>
</div>
</div>
</section>
<section id="roadmap" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div style="margin-bottom: 16px; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.08em; text-transform: uppercase; color: #087A58">Roadmap</div>
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(32px, 3.9cqi, 50px); line-height: 1.14; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Where <span class="k-serif">we’re headed</span></h2>
<p style="margin: 16px 0 0; max-width: 600px; font-family: var(--font-body); font-size: 17px; line-height: 1.5; color: #45444A; text-wrap: pretty">This quarter Kinotic becomes production ready. After that, the customers we land decide what we build next, so 2027 is planned in business milestones rather than features.</p>
<div class="k-vc-panel" style="position: relative; margin: clamp(40px, 5cqi, 60px) 0 clamp(32px, 4.7cqi, 60px); border-radius: clamp(16px, 2.1cqi, 24px); background: #0F1011">
<div class="k-vc-track" aria-hidden="true" style="position: absolute; top: 56px; left: 22px; right: 22px; height: 1px; background: #2B2A32"></div>
<div class="k-vc-track" aria-hidden="true" style="position: absolute; top: 55px; left: 22px; width: calc((100% - 44px) * 0.239); height: 3px; background: #28FEB4"></div>
<ol class="k-vc-items" style="position: relative; margin: 0; padding: 0; list-style: none"><li class="k-vc-ms" style="position: relative; min-width: 0"><span class="k-vc-dot" aria-hidden="true" style="position: absolute; box-sizing: border-box; width: 15px; height: 15px; border: 2px solid #4A4A52; border-radius: 50%; background: #0F1011; border-color: #28FEB4; background: #28FEB4"></span><div style="margin-bottom: 10px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.14em; text-transform: uppercase; color: #28FEB4">Q3 2026 · Shipped</div><div style="margin-bottom: 8px; font-family: var(--font-display); font-weight: 500; font-size: 18px; line-height: 1.2; color: #ffffff">Core platform</div><p style="margin: 0; font-family: var(--font-body); font-size: 14px; line-height: 1.5; color: #BDC1C9">Data, services and frontends from one description, built and deployed by Claude over MCP.</p></li><li class="k-vc-ms" style="position: relative; min-width: 0"><span class="k-vc-dot" aria-hidden="true" style="position: absolute; box-sizing: border-box; width: 15px; height: 15px; border: 2px solid #4A4A52; border-radius: 50%; background: #0F1011; border-color: #EC1F52; background: #EC1F52; box-shadow: 0 0 0 5px rgba(236,31,82,0.18)"></span><div style="margin-bottom: 10px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.14em; text-transform: uppercase; color: #FF5C84">Q4 2026 · Now</div><div style="margin-bottom: 8px; font-family: var(--font-display); font-weight: 500; font-size: 18px; line-height: 1.2; color: #ffffff">Production ready</div><p style="margin: 0; font-family: var(--font-body); font-size: 14px; line-height: 1.5; color: #BDC1C9">Access control, enterprise SSO and gated releases ready for real workloads, alongside our seed round.</p></li><li class="k-vc-ms" style="position: relative; min-width: 0"><span class="k-vc-dot" aria-hidden="true" style="position: absolute; box-sizing: border-box; width: 15px; height: 15px; border: 2px solid #4A4A52; border-radius: 50%; background: #0F1011; "></span><div style="margin-bottom: 10px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.14em; text-transform: uppercase; color: #8A8A92">Q1 2027</div><div style="margin-bottom: 8px; font-family: var(--font-display); font-weight: 500; font-size: 18px; line-height: 1.2; color: #ffffff">First customers</div><p style="margin: 0; font-family: var(--font-body); font-size: 14px; line-height: 1.5; color: #BDC1C9">Kinotic OS Cloud launches, pipeline customers go live in our cloud or theirs, and the engineering team grows.</p></li><li class="k-vc-ms" style="position: relative; min-width: 0"><span class="k-vc-dot" aria-hidden="true" style="position: absolute; box-sizing: border-box; width: 15px; height: 15px; border: 2px solid #4A4A52; border-radius: 50%; background: #0F1011; "></span><div style="margin-bottom: 10px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.14em; text-transform: uppercase; color: #8A8A92">Q2 2027</div><div style="margin-bottom: 8px; font-family: var(--font-display); font-weight: 500; font-size: 18px; line-height: 1.2; color: #ffffff">Repeatable sales</div><p style="margin: 0; font-family: var(--font-body); font-size: 14px; line-height: 1.5; color: #BDC1C9">More customers live, proven pricing, published case studies, and partner channels through the MCP ecosystem.</p></li><li class="k-vc-ms" style="position: relative; min-width: 0"><span class="k-vc-dot" aria-hidden="true" style="position: absolute; box-sizing: border-box; width: 15px; height: 15px; border: 2px solid #4A4A52; border-radius: 50%; background: #0F1011; "></span><div style="margin-bottom: 10px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.14em; text-transform: uppercase; color: #8A8A92">Q3 2027</div><div style="margin-bottom: 8px; font-family: var(--font-display); font-weight: 500; font-size: 18px; line-height: 1.2; color: #ffffff">Series A ready</div><p style="margin: 0; font-family: var(--font-body); font-size: 14px; line-height: 1.5; color: #BDC1C9">Revenue, retention and pipeline that support a Series A, with customers setting the roadmap.</p></li><li class="k-vc-ms" style="position: relative; min-width: 0"><span class="k-vc-dot" aria-hidden="true" style="position: absolute; box-sizing: border-box; width: 15px; height: 15px; border: 2px solid #4A4A52; border-radius: 50%; background: #0F1011; "></span><div style="margin-bottom: 10px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.14em; text-transform: uppercase; color: #8A8A92">Q4 2027</div><div style="margin-bottom: 8px; font-family: var(--font-display); font-weight: 500; font-size: 18px; line-height: 1.2; color: #ffffff">Scale</div><p style="margin: 0; font-family: var(--font-body); font-size: 14px; line-height: 1.5; color: #BDC1C9">Nationwide advertising, a sales team and cloud marketplace listings to grow the customer base, backed by SOC 2 Type II.</p></li></ol>
</div>
<ul style="margin: 0; padding: 0; list-style: none; border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff; overflow: hidden"><li style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 28px; padding: 22px clamp(20px, 2.7cqi, 32px); "><span style="flex: none; box-sizing: border-box; min-width: 112px; padding: 6px 10px; border-radius: 3px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.12em; text-align: center; text-transform: uppercase; color: #087A58; background: #CDF8E6">Shipped</span><span style="flex: 1 1 300px; min-width: 0"><span style="display: block; margin-bottom: 4px; font-family: var(--font-display); font-weight: 500; font-size: 17px; color: #171717">Core platform</span><span style="display: block; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Applications, typed services, tenant-isolated persistence and hosted frontends, deployed from GitHub on every push.</span></span><span style="flex: none; font-family: var(--font-mono); font-size: 12px; color: #6B6B73">Q3 2026</span></li><li style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 28px; padding: 22px clamp(20px, 2.7cqi, 32px); border-top: 1px solid #E3E3EA"><span style="flex: none; box-sizing: border-box; min-width: 112px; padding: 6px 10px; border-radius: 3px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.12em; text-align: center; text-transform: uppercase; color: #087A58; background: #CDF8E6">Shipped</span><span style="flex: 1 1 300px; min-width: 0"><span style="display: block; margin-bottom: 4px; font-family: var(--font-display); font-weight: 500; font-size: 17px; color: #171717">MCP server &amp; Claude plugin</span><span style="display: block; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Claude creates, builds and deploys applications through OAuth-secured MCP tools.</span></span><span style="flex: none; font-family: var(--font-mono); font-size: 12px; color: #6B6B73">Q3 2026</span></li><li style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 28px; padding: 22px clamp(20px, 2.7cqi, 32px); border-top: 1px solid #E3E3EA"><span style="flex: none; box-sizing: border-box; min-width: 112px; padding: 6px 10px; border-radius: 3px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.12em; text-align: center; text-transform: uppercase; color: #087A58; background: #CDF8E6">Shipped</span><span style="flex: 1 1 300px; min-width: 0"><span style="display: block; margin-bottom: 4px; font-family: var(--font-display); font-weight: 500; font-size: 17px; color: #171717">Isolation, observability &amp; SBOMs</span><span style="display: block; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Every build and service in its own microVM, OpenTelemetry on every call, an SBOM for every project.</span></span><span style="flex: none; font-family: var(--font-mono); font-size: 12px; color: #6B6B73">Q3 2026</span></li><li style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 28px; padding: 22px clamp(20px, 2.7cqi, 32px); border-top: 1px solid #E3E3EA"><span style="flex: none; box-sizing: border-box; min-width: 112px; padding: 6px 10px; border-radius: 3px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.12em; text-align: center; text-transform: uppercase; color: #C2183F; background: #FBD5DE">In progress</span><span style="flex: 1 1 300px; min-width: 0"><span style="display: block; margin-bottom: 4px; font-family: var(--font-display); font-weight: 500; font-size: 17px; color: #171717">Relationship-based access control</span><span style="display: block; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Who can act: roles, groups and per-tenant permissions, enforced on every service call and MCP tool.</span></span><span style="flex: none; font-family: var(--font-mono); font-size: 12px; color: #6B6B73">Q4 2026</span></li><li style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 28px; padding: 22px clamp(20px, 2.7cqi, 32px); border-top: 1px solid #E3E3EA"><span style="flex: none; box-sizing: border-box; min-width: 112px; padding: 6px 10px; border-radius: 3px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.12em; text-align: center; text-transform: uppercase; color: #C2183F; background: #FBD5DE">In progress</span><span style="flex: 1 1 300px; min-width: 0"><span style="display: block; margin-bottom: 4px; font-family: var(--font-display); font-weight: 500; font-size: 17px; color: #171717">Gated dev, stage &amp; prod</span><span style="display: block; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">What ships: a live preview for every branch, vulnerability and migration checks before stage, human sign-off for prod.</span></span><span style="flex: none; font-family: var(--font-mono); font-size: 12px; color: #6B6B73">Q4 2026</span></li><li style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 28px; padding: 22px clamp(20px, 2.7cqi, 32px); border-top: 1px solid #E3E3EA"><span style="flex: none; box-sizing: border-box; min-width: 112px; padding: 6px 10px; border-radius: 3px; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.12em; text-align: center; text-transform: uppercase; color: #C2183F; background: #FBD5DE">In progress</span><span style="flex: 1 1 300px; min-width: 0"><span style="display: block; margin-bottom: 4px; font-family: var(--font-display); font-weight: 500; font-size: 17px; color: #171717">Enterprise SSO</span><span style="display: block; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Okta, Microsoft Entra ID and Google sign-in for organizations and for the apps they build.</span></span><span style="flex: none; font-family: var(--font-mono); font-size: 12px; color: #6B6B73">Q4 2026</span></li></ul>
</div>
</section>
</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section id="cta" class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<div style="margin-bottom: 16px; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.08em; text-transform: uppercase; color: #28FEB4; text-align: center">Fastest path from imagination to production</div>
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Let's build the next decade</span><span class="k-serif" style="display: block">of software together</span></h2>
<a class="k-btn" href="mailto:founders@kinotic.ai" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; margin-top: 40px; padding: 0 24px; border-radius: var(--radius-sm); background: #ffffff; font-family: var(--font-mono); font-size: 14px; color: #171717; text-decoration: none">Talk to the founders <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></a>
</section>
<SiteFooter style="padding-top: clamp(48px, 6.25cqi, 80px)" />
</div>
</div>
</div>

<SiteCookieDialog />
</div>
  </div>
</template>

<style>
.k-site-vc .k-vc-flow{stroke-dasharray:1 63;stroke-opacity:.9;animation:k-vc-flow 2.4s linear infinite}
.k-site-vc .k-vc-flow.is-out{animation-delay:-.8s}
@keyframes k-vc-flow{to{stroke-dashoffset:-64px}}
@media (prefers-reduced-motion: reduce){.k-site-vc .k-vc-flow{animation:none}}
.k-site-vc .k-vc-track{display:none}
.k-site-vc .k-vc-items{display:grid;grid-template-columns:minmax(0,1fr)}
.k-site-vc .k-vc-ms{padding:0 0 28px 28px;border-left:1px solid #2B2A32}
.k-site-vc .k-vc-dot{top:4px;left:-8px}
.k-site-vc .k-vc-panel{padding:30px 22px 6px 30px}
@container kpage (min-width: 1080px){.k-site-vc .k-vc-track{display:block}
.k-site-vc .k-vc-items{grid-auto-flow:column;grid-auto-columns:minmax(0,1fr);grid-template-columns:none;gap:16px}
.k-site-vc .k-vc-ms{padding:50px 0 0;border-left:0}
.k-site-vc .k-vc-panel{padding:25px 22px 40px}
.k-site-vc .k-vc-dot{top:0;left:0}}
.k-site-vc .k-ab-play{display:flex;align-items:center;justify-content:center;width:clamp(64px,13%,120px);aspect-ratio:1;border-radius:50%;background:rgba(255,255,255,.2);-webkit-backdrop-filter:blur(4px);backdrop-filter:blur(4px);transition:background .2s ease,transform .2s ease}
.k-site-vc .k-ab-video:hover .k-ab-play{background:rgba(255,255,255,.32);transform:scale(1.05)}
.k-site-vc .k-ab-li{transition:background .18s ease,transform .18s ease}
.k-site-vc .k-ab-li:hover{background:#28FEB4 !important;transform:scale(1.08)}
.k-site-vc .k-ab-li:hover img{filter:brightness(0)}
.k-site-vc .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-vc .k-soc:hover{opacity:1}
.k-site-vc .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-vc a{color:#EC1F52}
.k-site-vc a:hover{color:#D31346}
.k-site-vc .k-page{container-type:inline-size;container-name:kpage}
.k-site-vc .k-page a:focus-visible,.k-site-vc .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-vc .k-btn{transition:filter .15s ease}
.k-site-vc .k-btn:hover{filter:brightness(1.12)}
.k-site-vc .k-link:hover,.k-site-vc .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-vc .k-card{transition:box-shadow .15s ease}
.k-site-vc .k-ai{transition:background-color .15s ease}
.k-site-vc .k-ai:hover{background:#F3F3F4 !important}
.k-site-vc .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-vc .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-vc .k-ai-tab:hover{background:#F9F9F9}
.k-site-vc .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-vc .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-vc .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-vc .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-vc .k-page section[id]{scroll-margin-top:120px}
.k-site-vc .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-vc .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#ffffff;--k-line:#2B2A32}
.k-site-vc .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-vc .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-vc .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-vc .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-vc .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#0B0C0D}
.k-site-vc .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-vc .k-logo{display:block}
.k-site-vc .k-logo-dark,.k-site-vc .k-nav.is-scrolled .k-logo-light{display:none}
.k-site-vc .k-nav.is-scrolled .k-logo-dark{display:block}
.k-site-vc .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-vc .k-nav-link,.k-site-vc .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-vc .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-vc .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-vc .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-vc .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-vc .k-menu.is-open{display:flex}
.k-site-vc .k-menu-links{display:flex;flex-direction:column}
.k-site-vc .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-vc .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-vc .k-dd-chev{transition:transform .15s ease}
.k-site-vc .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-vc .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-vc .k-dd.is-open .k-dd-panel{display:flex}
.k-site-vc .k-mega-col{display:flex;flex-direction:column}
.k-site-vc .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-vc .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-vc .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-vc .k-mega-feat{display:none}
.k-site-vc .k-mega-img{height:170px;border-radius:14px}
.k-site-vc .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-vc .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-vc .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-vc .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-vc .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-vc .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-vc .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-vc .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-vc .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-vc .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-vc .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-vc .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-vc .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-vc .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-vc .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-vc .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-vc .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-vc .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-vc .k-acc-ico{flex:none;color:#28FEB4}
.k-site-vc .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-vc .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-vc .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-vc .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-vc .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-vc .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-vc .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-vc .k-mint{color:#28FEB4}
.k-site-vc .k-red{color:#F84C77}
.k-site-vc .k-dim{color:#8A8A92}
.k-site-vc .k-white{color:#ffffff}
.k-site-vc .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-vc .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-vc .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-vc .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-vc .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-vc .k-in{padding-left:2ch}
.k-site-vc .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-vc .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-vc .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-vc .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-vc .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-vc .k-row:last-child{border-bottom:0}
.k-site-vc .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-vc .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-vc .k-job{display:flex;align-items:center;gap:12px}
.k-site-vc .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-vc .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-vc .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-vc .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-vc .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-vc .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-vc .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-vc .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-vc .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-vc .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-vc .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-vc .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-vc .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-vc .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-vc .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-vc .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-vc .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-vc .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-vc .k-trace{position:relative}
.k-site-vc .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-vc .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-vc .k-trace>div{position:relative;z-index:1}
.k-site-vc .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-vc .k-trace::before,.k-site-vc .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-vc .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-vc .k-ping.is-red{border-color:#EC1F52}
.k-site-vc .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-vc .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-vc .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-vc .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-vc .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-vc .k-code>div,.k-site-vc .k-job,.k-site-vc .k-span,.k-site-vc .k-stat,.k-site-vc .k-table,.k-site-vc .k-ent{animation:k-rise .5s ease both}
.k-site-vc .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-vc .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-vc .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-vc .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-vc .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-vc .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-vc .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-vc .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-vc .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-vc .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-vc .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-vc .k-job:nth-child(1){animation-delay:0ms}
.k-site-vc .k-job:nth-child(2){animation-delay:90ms}
.k-site-vc .k-job:nth-child(3){animation-delay:180ms}
.k-site-vc .k-job:nth-child(4){animation-delay:270ms}
.k-site-vc .k-job:nth-child(5){animation-delay:360ms}
.k-site-vc .k-span:nth-child(1){animation-delay:0ms}
.k-site-vc .k-span:nth-child(2){animation-delay:90ms}
.k-site-vc .k-span:nth-child(3){animation-delay:180ms}
.k-site-vc .k-span:nth-child(4){animation-delay:270ms}
.k-site-vc .k-span:nth-child(5){animation-delay:360ms}
.k-site-vc .k-stat:nth-child(2){animation-delay:100ms}
.k-site-vc .k-table{animation-delay:200ms}
.k-site-vc .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-vc .k-ent:not(.is-on){animation-delay:250ms}
.k-site-vc .k-join{animation:k-flow .9s linear infinite}
.k-site-vc .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-vc .k-live::before,.k-site-vc .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-vc .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-vc .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-vc .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-vc .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-vc .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-vc .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-vc .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-vc .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-vc .k-toggle{display:none}
.k-site-vc .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-vc .k-menu,.k-site-vc .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-vc .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-vc .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-vc .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-vc .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-vc .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-vc .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-vc .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-vc .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-vc .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-vc .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-vc .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-vc .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-vc .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-vc .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-vc .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-vc .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-vc .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-vc .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-vc .k-menu-links .k-mega-over{display:none}}
@container kpage (min-width: 981px){.k-site-vc .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-vc .k-acc-item{flex:0 0 94px}
.k-site-vc .k-acc-item.is-open{flex:1 1 0}
.k-site-vc .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-vc .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-vc .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-vc .k-acc-body{flex:1;padding:32px}
.k-site-vc .k-acc-media{flex:1;min-height:300px}
.k-site-vc .k-acc-top{flex-direction:column}
.k-site-vc .k-side{display:flex}
.k-site-vc .k-join{display:block}
.k-site-vc .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-vc .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-vc .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-vc .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-vc .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-vc .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-vc .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-vc .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-vc .k-ck-sw.is-on{background:#171717}
.k-site-vc .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-vc .k-ck-sw:focus-visible,.k-site-vc .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-vc .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-vc .k-ck-btn:hover{background:#F4F4F6}
.k-site-vc .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-vc .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-vc .k-ck,.k-site-vc .k-ck-sw,.k-site-vc .k-ck-sw::after{animation:none;transition:none}}
</style>
