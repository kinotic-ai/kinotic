<script setup lang="ts">
// Ported from the "Company" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'About Kinotic — Our story and founders', description: 'Meet the founders behind Kinotic: where the idea came from, why now, and how two decades of shipping software led to an application platform for the AI era.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-company">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteVideoModal />
<SiteNav />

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
<section id="story" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(64px, 9.4cqi, 120px); padding-bottom: clamp(64px, 9.4cqi, 120px); display: flex; flex-wrap: wrap; align-items: center; gap: 32px clamp(40px, 9cqi, 120px)">
<div style="flex: 1 1 320px; min-width: 0; max-width: 420px">
<div style="margin-bottom: 16px; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.08em; text-transform: uppercase; color: #087A58">The founder story</div>
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(32px, 3.9cqi, 50px); line-height: 1.14; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Built by people who've shipped the hard way</h2>
</div>
<div style="flex: 1.4 1 380px; min-width: 0; max-width: 560px"><p style="margin: 0; font-family: var(--font-body); font-size: 16px; line-height: 1.6; color: #2B2A32; text-wrap: pretty">We've spent our careers building software the traditional way — cloud platforms, embedded systems, data infrastructure, and the design of products used by millions. We've stood up the pipelines, carried the pagers, and watched great ideas die in the gap between a prototype and a production system.</p><p style="margin: 20px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.6; color: #2B2A32; text-wrap: pretty">Kinotic is our answer to that gap. A software factory where the entire operational stack — data, services, pipelines, security, observability — is the platform's job, so the only thing left between you and a running business is the idea itself.</p><p style="margin: 20px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.6; color: #2B2A32; text-wrap: pretty">We believe the next great software companies won't be built by the biggest teams. They'll be built by the clearest thinkers.</p></div>
</div>
</section>
<section id="founders" style="background: #F9F9F9">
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
<section id="principles" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(32px, 3.9cqi, 50px); line-height: 1.14; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Our driving principles</h2>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 440px), 1fr)); gap: 24px; margin-top: clamp(32px, 4.4cqi, 56px)"><article style="display: flex; align-items: center; gap: 22px; min-width: 0; box-sizing: border-box; padding: 30px 24px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #F9F9F9">
<div aria-hidden="true" style="flex: none; display: flex; align-items: center; justify-content: center; width: 70px; height: 64px; border-radius: 8px; background: #101E19; font-family: var(--font-mono); font-size: 22px; color: #28FEB4">01</div>
<div style="min-width: 0">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Ship the hard way first</h3>
<p style="margin: 6px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">We've stood up the pipelines and carried the pagers. The platform is built from that experience.</p>
</div>
</article><article style="display: flex; align-items: center; gap: 22px; min-width: 0; box-sizing: border-box; padding: 30px 24px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #F9F9F9">
<div aria-hidden="true" style="flex: none; display: flex; align-items: center; justify-content: center; width: 70px; height: 64px; border-radius: 8px; background: #101E19; font-family: var(--font-mono); font-size: 22px; color: #28FEB4">02</div>
<div style="min-width: 0">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Close the gap</h3>
<p style="margin: 6px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Great ideas die in the gap between a prototype and a production system. Kinotic is our answer to that gap.</p>
</div>
</article><article style="display: flex; align-items: center; gap: 22px; min-width: 0; box-sizing: border-box; padding: 30px 24px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #F9F9F9">
<div aria-hidden="true" style="flex: none; display: flex; align-items: center; justify-content: center; width: 70px; height: 64px; border-radius: 8px; background: #101E19; font-family: var(--font-mono); font-size: 22px; color: #28FEB4">03</div>
<div style="min-width: 0">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">The stack is the platform's job</h3>
<p style="margin: 6px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Data, services, pipelines, security and observability belong to the platform, so the only thing left is the idea itself.</p>
</div>
</article><article style="display: flex; align-items: center; gap: 22px; min-width: 0; box-sizing: border-box; padding: 30px 24px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #F9F9F9">
<div aria-hidden="true" style="flex: none; display: flex; align-items: center; justify-content: center; width: 70px; height: 64px; border-radius: 8px; background: #101E19; font-family: var(--font-mono); font-size: 22px; color: #28FEB4">04</div>
<div style="min-width: 0">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Clearest thinkers, not biggest teams</h3>
<p style="margin: 6px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">The next great software companies won't be built by the biggest teams. They'll be built by the clearest thinkers.</p>
</div>
</article></div>
</div>
</section>
</main>

<div style="background: #ffffff">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">A new way to create</span><span class="k-serif" style="display: block">software at scale</span></h2>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 24px; margin-top: 40px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); background: #ffffff; font-family: var(--font-mono); font-size: 14px; color: #171717; text-decoration: none">Get Started <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<NuxtLink class="k-btn" to="/contact" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; min-height: 44px; padding: 0 24px; border: 1px solid #757575; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; color: #ffffff; text-decoration: none">Request demo</NuxtLink>
</div>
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
.k-site-company .k-ab-play{display:flex;align-items:center;justify-content:center;width:clamp(64px,13%,120px);aspect-ratio:1;border-radius:50%;background:rgba(255,255,255,.2);-webkit-backdrop-filter:blur(4px);backdrop-filter:blur(4px);transition:background .2s ease,transform .2s ease}
.k-site-company .k-ab-video:hover .k-ab-play{background:rgba(255,255,255,.32);transform:scale(1.05)}
.k-site-company .k-ab-li{transition:background .18s ease,transform .18s ease}
.k-site-company .k-ab-li:hover{background:#28FEB4 !important;transform:scale(1.08)}
.k-site-company .k-ab-li:hover img{filter:brightness(0)}
.k-site-company .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-company .k-soc:hover{opacity:1}
.k-site-company .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-company a{color:#EC1F52}
.k-site-company a:hover{color:#D31346}
.k-site-company .k-page{container-type:inline-size;container-name:kpage}
.k-site-company .k-page a:focus-visible,.k-site-company .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-company .k-btn{transition:filter .15s ease}
.k-site-company .k-btn:hover{filter:brightness(1.12)}
.k-site-company .k-link:hover,.k-site-company .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-company .k-card{transition:box-shadow .15s ease}
.k-site-company .k-ai{transition:background-color .15s ease}
.k-site-company .k-ai:hover{background:#F3F3F4 !important}
.k-site-company .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-company .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-company .k-ai-tab:hover{background:#F9F9F9}
.k-site-company .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-company .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-company .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-company .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-company .k-page section[id]{scroll-margin-top:120px}
.k-site-company .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-company .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#ffffff;--k-line:#2B2A32}
.k-site-company .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-company .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-company .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-company .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-company .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#0B0C0D}
.k-site-company .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-company .k-logo{display:block}
.k-site-company .k-logo-dark,.k-site-company .k-nav.is-scrolled .k-logo-light{display:none}
.k-site-company .k-nav.is-scrolled .k-logo-dark{display:block}
.k-site-company .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-company .k-nav-link,.k-site-company .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-company .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-company .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-company .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-company .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-company .k-menu.is-open{display:flex}
.k-site-company .k-menu-links{display:flex;flex-direction:column}
.k-site-company .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-company .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-company .k-dd-chev{transition:transform .15s ease}
.k-site-company .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-company .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-company .k-dd.is-open .k-dd-panel{display:flex}
.k-site-company .k-mega-col{display:flex;flex-direction:column}
.k-site-company .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-company .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-company .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-company .k-mega-feat{display:none}
.k-site-company .k-mega-img{height:170px;border-radius:14px}
.k-site-company .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-company .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-company .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-company .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-company .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-company .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-company .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-company .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-company .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-company .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-company .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-company .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-company .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-company .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-company .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-company .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-company .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-company .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-company .k-acc-ico{flex:none;color:#28FEB4}
.k-site-company .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-company .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-company .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-company .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-company .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-company .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-company .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-company .k-mint{color:#28FEB4}
.k-site-company .k-red{color:#F84C77}
.k-site-company .k-dim{color:#8A8A92}
.k-site-company .k-white{color:#ffffff}
.k-site-company .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-company .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-company .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-company .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-company .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-company .k-in{padding-left:2ch}
.k-site-company .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-company .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-company .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-company .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-company .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-company .k-row:last-child{border-bottom:0}
.k-site-company .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-company .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-company .k-job{display:flex;align-items:center;gap:12px}
.k-site-company .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-company .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-company .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-company .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-company .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-company .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-company .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-company .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-company .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-company .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-company .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-company .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-company .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-company .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-company .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-company .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-company .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-company .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-company .k-trace{position:relative}
.k-site-company .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-company .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-company .k-trace>div{position:relative;z-index:1}
.k-site-company .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-company .k-trace::before,.k-site-company .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-company .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-company .k-ping.is-red{border-color:#EC1F52}
.k-site-company .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-company .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-company .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-company .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-company .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-company .k-code>div,.k-site-company .k-job,.k-site-company .k-span,.k-site-company .k-stat,.k-site-company .k-table,.k-site-company .k-ent{animation:k-rise .5s ease both}
.k-site-company .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-company .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-company .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-company .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-company .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-company .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-company .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-company .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-company .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-company .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-company .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-company .k-job:nth-child(1){animation-delay:0ms}
.k-site-company .k-job:nth-child(2){animation-delay:90ms}
.k-site-company .k-job:nth-child(3){animation-delay:180ms}
.k-site-company .k-job:nth-child(4){animation-delay:270ms}
.k-site-company .k-job:nth-child(5){animation-delay:360ms}
.k-site-company .k-span:nth-child(1){animation-delay:0ms}
.k-site-company .k-span:nth-child(2){animation-delay:90ms}
.k-site-company .k-span:nth-child(3){animation-delay:180ms}
.k-site-company .k-span:nth-child(4){animation-delay:270ms}
.k-site-company .k-span:nth-child(5){animation-delay:360ms}
.k-site-company .k-stat:nth-child(2){animation-delay:100ms}
.k-site-company .k-table{animation-delay:200ms}
.k-site-company .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-company .k-ent:not(.is-on){animation-delay:250ms}
.k-site-company .k-join{animation:k-flow .9s linear infinite}
.k-site-company .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-company .k-live::before,.k-site-company .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-company .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-company .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-company .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-company .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-company .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-company .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-company .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-company .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-company .k-toggle{display:none}
.k-site-company .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-company .k-menu,.k-site-company .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-company .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-company .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-company .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-company .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-company .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-company .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-company .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-company .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-company .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-company .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-company .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-company .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-company .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-company .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-company .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-company .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-company .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-company .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-company .k-menu-links .k-mega-over{display:none}}
@container kpage (min-width: 981px){.k-site-company .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-company .k-acc-item{flex:0 0 94px}
.k-site-company .k-acc-item.is-open{flex:1 1 0}
.k-site-company .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-company .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-company .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-company .k-acc-body{flex:1;padding:32px}
.k-site-company .k-acc-media{flex:1;min-height:300px}
.k-site-company .k-acc-top{flex-direction:column}
.k-site-company .k-side{display:flex}
.k-site-company .k-join{display:block}
.k-site-company .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-company .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-company .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-company .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-company .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-company .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-company .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-company .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-company .k-ck-sw.is-on{background:#171717}
.k-site-company .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-company .k-ck-sw:focus-visible,.k-site-company .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-company .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-company .k-ck-btn:hover{background:#F4F4F6}
.k-site-company .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-company .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-company .k-ck,.k-site-company .k-ck-sw,.k-site-company .k-ck-sw::after{animation:none;transition:none}}
</style>
