<script setup lang="ts">
// Ported from the "Solutions - Builders - Variant copy 3" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'For AI Builders — Your AI builds it, Kinotic runs it', description: 'Keep building with the AI coding tool you already use. Kinotic is the platform underneath: data, services, sign-in, deployment and observability in one model.', canonical: '/solutions/builders' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-solutions-builders-variant-copy-3">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteVideoModal />
<SiteNav />

<div style="background: #F9F9F9">
<section id="home" style="padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(20px, 2.6cqi, 32px)) clamp(12px, 1.9cqi, 24px) 0">
<div style="box-sizing: border-box; padding: clamp(48px, 6.4cqi, 88px) clamp(16px, 4cqi, 52px) clamp(28px, 4cqi, 52px); border-radius: clamp(16px, 2cqi, 28px); background: #CDF8E6; text-align: center">
<p class="k-sol-eye">Kinotic for builders</p>
<h1 style="margin: 0 auto; max-width: 900px; font-family: var(--font-display); font-weight: 600; font-size: clamp(40px, 5.6cqi, 76px); line-height: 1.02; letter-spacing: -0.03em; color: #171717">Your AI builds it. <span class="k-serif" style="display: block">Kinotic runs it.</span></h1>
<p style="margin: 24px auto 0; max-width: 560px; font-family: var(--font-display); font-weight: 400; font-size: clamp(17px, 1.7cqi, 21px); line-height: 1.4; letter-spacing: -0.01em; color: #2B2A32; text-wrap: balance">A fully managed application platform for the software you’re building with AI.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: center; gap: 12px 24px; margin-top: 34px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 48px; padding: 0 26px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #171717; color: #ffffff">Start the free beta <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<button type="button" class="k-link" aria-haspopup="dialog" @click="ui.openVid" style="display: inline-flex; align-items: center; gap: 8px; min-height: 48px; font-family: var(--font-body); font-weight: 500; font-size: 15px; color: #171717; text-decoration: none; padding: 0; border: 0; background: transparent; cursor: pointer"><svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true"><circle cx="10" cy="10" r="9" fill="#171717"></circle><path d="M8.2 6.4v7.2l5.6-3.6z" fill="#ffffff"></path></svg>See How It Works</button>
</div>
<div aria-hidden="true" class="k-br" style="position: relative; box-sizing: border-box; max-width: 900px; margin: clamp(40px, 5cqi, 60px) auto 0; display: flex; border-radius: 28px; overflow: hidden; box-shadow: 0 0 0 1px rgba(8,122,88,0.14), 0 28px 70px rgba(8,122,88,0.2); text-align: center"><div style="flex: 1 1 0; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; min-height: 320px; background: #ffffff"><div style="flex: 1 1 auto; align-self: stretch; box-sizing: border-box; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 22px; padding: 36px clamp(56px, 8cqi, 88px) 36px clamp(12px, 2cqi, 28px)"><div class="k-br-build" style="display: inline-flex; align-items: center; gap: 8px; padding: 6px 14px 6px 12px; border-radius: 999px; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.1em; text-transform: uppercase; border: 1px solid #A4E2CA; background: #E4FBF1; color: #087A58"><span style="width: 6px; height: 6px; border-radius: 50%; background: currentColor"></span>Build</div><div style="position: relative; z-index: 1; display: flex; align-items: center; justify-content: center; gap: 12px"><span class="k-br-tile k-br-t1" style="flex: none; display: flex; align-items: center; justify-content: center; width: 68px; height: 68px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 18px; box-shadow: var(--shadow-sm); overflow: hidden; background: #FBFBFB"><img src="/images/site/logo-claude.svg" alt="" style="flex: none; width: 36px; height: 36px" decoding="async"></span><span class="k-br-tile k-br-t2" style="flex: none; display: flex; align-items: center; justify-content: center; width: 68px; height: 68px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 18px; box-shadow: var(--shadow-sm); overflow: hidden; background: #FBFBFB"><img src="/images/site/logo-openai.png" alt="" style="flex: none; width: 46px; height: 46px" decoding="async"></span><span class="k-br-tile k-br-t3" style="flex: none; display: flex; align-items: center; justify-content: center; width: 68px; height: 68px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 18px; box-shadow: var(--shadow-sm); overflow: hidden; background: #ffffff"><img src="/images/site/logo-grok.png" alt="" style="flex: none; width: 36px; height: 36px" decoding="async"></span></div></div><div style="align-self: stretch; box-sizing: border-box; border-top: 1px solid #E3E3EA; padding: 18px clamp(56px, 8cqi, 88px) 18px clamp(12px, 2cqi, 28px); text-align: center; font-family: var(--font-display); font-size: 17px; line-height: 22px; letter-spacing: -0.01em; color: #45444A">Your AI coding tool</div></div><div class="k-grain" style="flex: 1 1 0; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; min-height: 320px; background: radial-gradient(ellipse 60% 70% at 100% 100%, rgba(40,254,180,0.3) 0%, transparent 100%), radial-gradient(ellipse 50% 60% at 60% 110%, rgba(236,31,82,0.3) 0%, transparent 100%), #0C0D0F"><div style="flex: 1 1 auto; align-self: stretch; box-sizing: border-box; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 22px; padding: 36px clamp(12px, 2cqi, 28px) 36px clamp(56px, 8cqi, 88px)"><div class="k-br-run" style="display: inline-flex; align-items: center; gap: 8px; padding: 6px 14px 6px 12px; border-radius: 999px; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.1em; text-transform: uppercase; border: 1px solid rgba(40,254,180,0.45); background: rgba(40,254,180,0.12); color: #28FEB4"><span style="width: 6px; height: 6px; border-radius: 50%; background: currentColor"></span>Run</div><div style="position: relative; z-index: 1; top: -6px; display: flex; align-items: center; justify-content: center; height: 68px"><img class="k-br-logo" src="/images/site/kinotic-logo-white.svg" alt="" style="display: block; width: 251px; max-width: 100%; height: auto; aspect-ratio: 1074 / 188" decoding="async"></div></div><div style="align-self: stretch; box-sizing: border-box; border-top: 1px solid rgba(255,255,255,0.14); padding: 18px clamp(12px, 2cqi, 28px) 18px clamp(56px, 8cqi, 88px); text-align: center; font-family: var(--font-display); font-size: 17px; line-height: 22px; letter-spacing: -0.01em; color: #BDC1C9">The platform underneath</div></div><span style="position: absolute; left: 30%; width: 20%; top: 151px; height: 0; border-top: 1px dashed #C9C9D2"></span><span style="position: absolute; left: 50%; width: 13%; top: 151px; height: 0; border-top: 1px dashed rgba(255,255,255,0.3)"></span><span class="k-br-dot" style="position: absolute; left: 30%; top: 151.5px; width: 8px; height: 8px; margin: -4px 0 0 -4px; border-radius: 50%; background: #009F68; opacity: 0"></span><div class="k-br-app" style="position: absolute; left: 450px; top: 151px; z-index: 2; transform: translate(-50%, -50%); box-sizing: border-box; display: flex; flex-direction: column; width: 140px; border: 1px solid #E3E3EA; border-radius: 16px; overflow: hidden; background: #ffffff; box-shadow: 0 0 0 6px #CDF8E6, 0 18px 40px rgba(8,9,10,0.3)"><span style="position: relative; display: flex; align-items: center; justify-content: center; height: 24px; border-bottom: 1px solid #ECECF1; background: #F9F9F9"><span style="position: absolute; left: 9px; top: 50%; transform: translateY(-50%); display: flex; gap: 3px"><span style="width: 5px; height: 5px; border-radius: 50%; background: #D5D5DD"></span><span style="width: 5px; height: 5px; border-radius: 50%; background: #D5D5DD"></span><span style="width: 5px; height: 5px; border-radius: 50%; background: #D5D5DD"></span></span><span style="font-family: var(--font-display); font-weight: 500; font-size: 11px; line-height: 1; color: #171717">Your app</span></span><span style="display: flex; height: 94px"><span style="flex: none; box-sizing: border-box; display: flex; flex-direction: column; gap: 6px; width: 34px; padding: 9px 7px; border-right: 1px solid #ECECF1; background: #FBFBFB"><span style="display: block; width: 10px; height: 10px; border-radius: 3px; background: #171717"></span><span style="display: block; width: 100%; height: 4px; border-radius: 2px; background: #087A58"></span><span style="display: block; width: 80%; height: 4px; border-radius: 2px; background: #DCDCE3"></span><span style="display: block; width: 100%; height: 4px; border-radius: 2px; background: #DCDCE3"></span><span style="display: block; width: 60%; height: 4px; border-radius: 2px; background: #DCDCE3"></span></span><span style="flex: 1 1 0; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; gap: 6px; padding: 9px 8px"><span style="display: flex; align-items: center; justify-content: space-between"><span style="display: block; width: 34px; height: 5px; border-radius: 2px; background: #171717"></span><span style="display: block; width: 16px; height: 8px; border-radius: 4px; background: #28FEB4"></span></span><span style="flex: none; display: block; height: 4px; border-radius: 2px; background: #ECECF1; overflow: hidden"><span class="k-br-fill" style="display: block; width: 62%; height: 100%; background: #009F68"></span></span><span style="display: flex; align-items: center; gap: 6px; padding: 5px 6px; border: 1px solid #ECECF1; border-radius: 6px; background: #ffffff"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 10px; height: 10px; border-radius: 50%; background: #009F68"><svg viewBox="0 0 24 24" width="7" height="7" fill="none" stroke="#ffffff" stroke-width="4" stroke-linecap="round" stroke-linejoin="round" style="display: block"><path d="M20 6 9 17l-5-5"></path></svg></span><span style="display: block; width: 46px; height: 4px; border-radius: 2px; background: #C9C9D2"></span></span><span style="display: flex; align-items: center; gap: 6px; padding: 5px 6px; border: 1px solid #ECECF1; border-radius: 6px; background: #ffffff"><span style="flex: none; box-sizing: border-box; width: 10px; height: 10px; border-radius: 50%; border: 1.5px solid #C9C9D2"></span><span style="display: block; width: 34px; height: 4px; border-radius: 2px; background: #C9C9D2"></span></span></span></span></div></div>
</div>
</section>
</div>

<main>
<section id="platform" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.12; letter-spacing: -0.03em; color: #171717; text-wrap: balance; max-width: 720px">One foundation for what you build with AI.</h2>
<p style="margin: 16px 0 0; max-width: 560px; font-family: var(--font-display); font-size: clamp(17px, 1.6cqi, 19px); line-height: 1.45; letter-spacing: -0.01em; color: #45444A; text-wrap: pretty">Keep building with the coding tool you already use. Kinotic is the platform underneath your application.</p>
<div style="display: flex; flex-wrap: wrap; gap: 20px; margin-top: clamp(32px, 4.4cqi, 56px)">
<div style="flex: 1 1 380px; min-width: 0; box-sizing: border-box; padding: clamp(28px, 3.6cqi, 44px); border-radius: var(--radius-xl); background: #F3F3F4"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(24px, 2.4cqi, 30px); line-height: 1.15; letter-spacing: -0.02em; color: #171717">You build</h3><p style="margin: 8px 0 22px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">With your AI coding tool.</p><div style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><path d="M15 14c.2-1 .7-1.7 1.5-2.5 1-.9 1.5-2.2 1.5-3.5A6 6 0 0 0 6 8c0 1 .2 2.2 1.5 3.5.7.7 1.3 1.5 1.5 2.5"></path><path d="M9 18h6"></path><path d="M10 22h4"></path></svg></span>Your idea</div><div style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><path d="M22 17a2 2 0 0 1-2 2H6.828a2 2 0 0 0-1.414.586l-2.202 2.202A.71.71 0 0 1 2 21.286V5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2z"></path></svg></span>Your prompts</div><div style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><rect width="7" height="9" x="3" y="3" rx="1"></rect><rect width="7" height="5" x="14" y="3" rx="1"></rect><rect width="7" height="9" x="14" y="12" rx="1"></rect><rect width="7" height="5" x="3" y="16" rx="1"></rect></svg></span>Your screens</div><div style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><path d="M11.017 2.814a1 1 0 0 1 1.966 0l1.051 5.558a2 2 0 0 0 1.594 1.594l5.558 1.051a1 1 0 0 1 0 1.966l-5.558 1.051a2 2 0 0 0-1.594 1.594l-1.051 5.558a1 1 0 0 1-1.966 0l-1.051-5.558a2 2 0 0 0-1.594-1.594l-5.558-1.051a1 1 0 0 1 0-1.966l5.558-1.051a2 2 0 0 0 1.594-1.594z"></path><path d="M20 2v4"></path><path d="M22 4h-4"></path><circle cx="4" cy="20" r="2"></circle></svg></span>Your features</div><div style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><rect width="8" height="8" x="3" y="3" rx="2"></rect><path d="M7 11v4a2 2 0 0 0 2 2h4"></path><rect width="8" height="8" x="13" y="13" rx="2"></rect></svg></span>Your workflows</div><div style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><path d="m18 16 4-4-4-4"></path><path d="m6 8-4 4 4 4"></path><path d="m14.5 4-5 16"></path></svg></span>Your code</div></div>
<div style="flex: 1 1 380px; min-width: 0; box-sizing: border-box; padding: clamp(28px, 3.6cqi, 44px); border-radius: var(--radius-xl); background: #F3F3F4"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(24px, 2.4cqi, 30px); line-height: 1.15; letter-spacing: -0.02em; color: #171717">Kinotic runs</h3><p style="margin: 8px 0 22px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">The platform underneath your application.</p><NuxtLink class="k-link" to="/features/data-and-search" style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><ellipse cx="12" cy="5" rx="9" ry="3"></ellipse><path d="M3 5v14a9 3 0 0 0 18 0V5"></path><path d="M3 12a9 3 0 0 0 18 0"></path></svg></span>Data &amp; Search</NuxtLink><NuxtLink class="k-link" to="/features/services-and-apis" style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><path d="M12 22v-5"></path><path d="M15 8V2"></path><path d="M17 8a1 1 0 0 1 1 1v4a4 4 0 0 1-4 4h-4a4 4 0 0 1-4-4V9a1 1 0 0 1 1-1z"></path><path d="M9 8V2"></path></svg></span>Services &amp; APIs</NuxtLink><NuxtLink class="k-link" to="/features/identity-and-tenant-boundaries" style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><circle cx="12" cy="16" r="1"></circle><rect x="3" y="10" width="18" height="12" rx="2"></rect><path d="M7 10V7a5 5 0 0 1 10 0v3"></path></svg></span>Identity &amp; Tenant Boundaries</NuxtLink><NuxtLink class="k-link" to="/features/push-to-deploy" style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><path d="M12 15v5s3.03-.55 4-2c1.08-1.62 0-5 0-5"></path><path d="M4.5 16.5c-1.5 1.26-2 5-2 5s3.74-.5 5-2c.71-.84.7-2.13-.09-2.91a2.18 2.18 0 0 0-2.91-.09"></path><path d="M9 12a22 22 0 0 1 2-3.95A12.88 12.88 0 0 1 22 2c0 2.72-.78 7.5-6 11a22.4 22.4 0 0 1-4 2z"></path><path d="M9 12H4s.55-3.03 2-4c1.62-1.08 5 .05 5 .05"></path></svg></span>Push-to-Deploy</NuxtLink><NuxtLink class="k-link" to="/features/observability" style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><path d="M22 12h-2.48a2 2 0 0 0-1.93 1.46l-2.35 8.36a.25.25 0 0 1-.48 0L9.24 2.18a.25.25 0 0 0-.48 0l-2.35 8.36A2 2 0 0 1 4.49 12H2"></path></svg></span>Observability</NuxtLink><NuxtLink class="k-link" to="/features/application-management" style="display: flex; align-items: center; gap: 16px; min-height: 52px; font-family: var(--font-display); font-size: 17px; letter-spacing: -0.01em; color: #171717; text-decoration: none"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 10px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="#171717" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><path d="M14 17H5"></path><path d="M19 7h-9"></path><circle cx="17" cy="17" r="3"></circle><circle cx="7" cy="7" r="3"></circle></svg></span>Application Management</NuxtLink></div>
</div>
</div>
</section>

<section id="walkthrough" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; align-items: center; gap: 40px clamp(32px, 8cqi, 120px)">
<div style="flex: 1 1 400px; min-width: 0">
<div style="margin-bottom: 16px; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.08em; text-transform: uppercase; color: #087A58; padding-left: 3px">It's really that easy.</div>
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(32px, 4.1cqi, 52px); line-height: 1.08; letter-spacing: -0.03em; color: #171717">Build a Kinotic app <span class="k-serif" style="display: block">with one prompt</span></h2>
<p style="margin: 24px 0 0; max-width: 480px; font-family: var(--font-display); font-size: clamp(16px, 1.5cqi, 18px); line-height: 1.45; letter-spacing: -0.01em; color: #45444A; text-wrap: pretty">Use Claude, ChatGPT or Grok. Copy the prompt, paste it into your AI, and it installs the Kinotic plugin, helps you sign in, and asks what you want to build.</p>
<div class="k-ai-bar" role="tablist" aria-label="Choose your AI" style="margin-top: 36px">
<button type="button" role="tab" class="k-ai-tab" :class="ui.a0" :aria-selected="ui.s0" @click="ui.p0">
<span style="flex: none; display: flex; align-items: center; justify-content: center; width: 56px; height: 56px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 14px; box-shadow: var(--shadow-sm); overflow: hidden; background: #FBFBFB"><img src="/images/site/logo-claude.svg" alt="" style="width: 30px; height: 30px" loading="lazy" decoding="async"></span>
<span style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 17px; line-height: 1.2; color: #171717">Claude Code</span>
</button>
<button type="button" role="tab" class="k-ai-tab" :class="ui.a1" :aria-selected="ui.s1" @click="ui.p1">
<span style="flex: none; display: flex; align-items: center; justify-content: center; width: 56px; height: 56px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 14px; box-shadow: var(--shadow-sm); overflow: hidden; background: #FBFBFB"><img src="/images/site/logo-openai.png" alt="" style="width: 38px; height: 38px" loading="lazy" decoding="async"></span>
<span style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 17px; line-height: 1.2; color: #171717">Codex</span>
</button>
<button type="button" role="tab" class="k-ai-tab" :class="ui.a2" :aria-selected="ui.s2" @click="ui.p2">
<span style="flex: none; display: flex; align-items: center; justify-content: center; width: 56px; height: 56px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 14px; box-shadow: var(--shadow-sm); overflow: hidden; background: #ffffff"><img src="/images/site/logo-grok.png" alt="" style="flex: none; width: 30px; height: 30px" loading="lazy" decoding="async"></span>
<span style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 17px; line-height: 1.2; color: #171717">Grok Build</span>
</button>
</div>
</div>
<div style="flex: 1 1 440px; min-width: 0; align-self: flex-end">
<div style="border: 1px solid #2B2A32; border-radius: 16px; background: #0F1011; box-shadow: 0 24px 48px -12px rgba(16,16,16,0.28); overflow: hidden">
<div style="display: flex; align-items: center; gap: 8px; padding: 14px 18px; border-bottom: 1px solid #2B2A32">
<span class="k-dot" style="background: #D4D4DA"></span><span class="k-dot"></span><span class="k-dot" style="background: #2B2A32"></span>
<span style="margin-left: auto; padding: 4px 9px; border: 1px solid #45444A; border-radius: 3px; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.06em; color: #E3E3EA">{{ ui.aiTool }}</span>
</div>
<div style="padding: 26px 26px 28px; font-family: var(--font-display); font-size: 16px; line-height: 1.5; letter-spacing: -0.01em; color: #F4F4F5">
<div>I want to build and deploy an app on Kinotic. Set yourself up first:</div>
<div style="margin-top: 12px">1. Install the Kinotic plugin by running:</div>
<div style="box-sizing: border-box; min-height: 82px; margin: 14px 0; padding: 14px 18px; border: 1px solid #28FEB4; border-radius: 8px; background: #0F1F19; font-family: var(--font-mono); font-size: 13.500px; line-height: 2; overflow-x: auto">
<template v-if="ui.isClaude">
<div style="color: #28FEB4; white-space: nowrap">claude plugin marketplace add kinotic-ai/agent-plugin</div>
<div style="color: #28FEB4; white-space: nowrap">claude plugin install kinotic@kinotic</div>
</template>
<template v-if="ui.isCodex">
<div style="color: #28FEB4; white-space: nowrap">codex plugin marketplace add kinotic-ai/agent-plugin</div>
<div style="color: #28FEB4; white-space: nowrap">codex plugin add kinotic@kinotic</div>
</template>
<template v-if="ui.isGrok">
<div style="color: #28FEB4; white-space: nowrap">grok plugin install kinotic-ai/agent-plugin --trust</div>
</template>
</div>
<div>2. Tell me what I need to do to sign in to Kinotic.</div>
<div style="margin-top: 12px">3. Then ask me what I want to build.</div>
</div>
<div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px 20px; padding: 16px 18px 16px 26px; border-top: 1px solid #2B2A32">
<span style="font-family: var(--font-display); font-size: 15px; color: #8A8A92">Paste it into a new {{ ui.aiTool }} session.</span>
<span style="display: flex; align-items: center; gap: 12px">
<span role="status" style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">{{ ui.promptStatus }}</span>
<button type="button" class="k-btn" @click="ui.copyPrompt" style="display: inline-flex; align-items: center; gap: 10px; min-height: 44px; padding: 0 18px; border: 0; border-radius: var(--radius-sm); background: #ffffff; font-family: var(--font-mono); font-size: 14px; color: #171717; cursor: pointer"><svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="8" y="8" width="12" height="13" rx="2"></rect><path d="M5 16a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2"></path></svg>Copy prompt</button>
</span>
</div>
</div>
</div>
</div>
</section>

<section id="security" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div class="k-grain" style="box-sizing: border-box; padding: clamp(48px, 8.2cqi, 94px) clamp(20px, 6cqi, 84px) clamp(44px, 7cqi, 82px); border: 1px solid #EEEEF6; border-radius: clamp(20px, 2.8cqi, 32px); background: radial-gradient(ellipse 46% 44% at 82% 108%, rgba(236,31,82,0.5) 0%, transparent 100%), radial-gradient(ellipse 44% 40% at 16% 110%, rgba(40,254,180,0.22) 0%, transparent 100%), #08090A; text-align: center">
<h2 style="margin: 0 auto; max-width: 900px; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.75cqi, 48px); line-height: 1.1; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance">Know who can see what.</h2>
<p style="margin: 20px auto 0; max-width: 640px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9; text-wrap: pretty">Kinotic brings sign-in, access boundaries and visibility into the platform foundation.</p>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 250px), 1fr)); max-width: 1000px; margin: clamp(32px, 4cqi, 46px) auto 0; border: 1px solid #45444A; border-radius: 12px; overflow: hidden"><div style="min-width: 0; box-sizing: border-box; padding: 30px 28px 32px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#28FEB4" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><circle cx="12" cy="16" r="1"></circle><rect x="3" y="10" width="18" height="12" rx="2"></rect><path d="M7 10V7a5 5 0 0 1 10 0v3"></path></svg><h3 style="margin: 18px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Identity and access</h3><ul style="display: flex; flex-direction: column; gap: 12px; margin: 22px 0 0; padding: 0; list-style: none"><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>Sign-in with supported identity providers</span></li><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>Application and tenant context for access</span></li><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>Tenant-scoped data access</span></li><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>Separate identities for people and machines</span></li></ul></div><div style="min-width: 0; box-sizing: border-box; padding: 30px 28px 32px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#28FEB4" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="M22 12h-2.48a2 2 0 0 0-1.93 1.46l-2.35 8.36a.25.25 0 0 1-.48 0L9.24 2.18a.25.25 0 0 0-.48 0l-2.35 8.36A2 2 0 0 1 4.49 12H2"></path></svg><h3 style="margin: 18px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Visibility</h3><ul style="display: flex; flex-direction: column; gap: 12px; margin: 22px 0 0; padding: 0; list-style: none"><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>Logs, traces and metrics in one place</span></li><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>Request tracing across services</span></li><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>Deployments you can follow</span></li><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>AI interaction visibility where supported</span></li></ul></div><div style="min-width: 0; box-sizing: border-box; padding: 30px 28px 32px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#28FEB4" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="M12 22V12"></path><path d="M20.27 18.27 22 20"></path><path d="M21 10.498V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.729l7 4a2 2 0 0 0 2 .001l.98-.559"></path><path d="M3.29 7 12 12l8.71-5"></path><path d="m7.5 4.27 8.997 5.148"></path><circle cx="18.5" cy="16.5" r="2.5"></circle></svg><h3 style="margin: 18px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Software inventory</h3><ul style="display: flex; flex-direction: column; gap: 12px; margin: 22px 0 0; padding: 0; list-style: none"><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>Dependency inventory for each project</span></li><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>Known-advisory views</span></li><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>SBOM download</span></li><li style="display: flex; align-items: flex-start; gap: 12px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#28FEB4" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block; margin-top: 3px"><path d="M20 6 9 17l-5-5"></path></svg><span>Kept current as dependencies change</span></li></ul></div></div>
<p style="margin: 24px auto 0; max-width: 640px; font-family: var(--font-body); font-size: 14px; line-height: 1.45; color: #8A8A92">Your application’s own authorization rules remain yours to design and verify.</p>
</div>
</div>
</section>

<section id="faq" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; gap: 24px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 260px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance">FAQs</h2>
</div>
<div style="flex: 2.2 1 480px; min-width: 0; border-top: 1px solid #E3E3EA">
<details class="k-faq">
<summary><span>Is Kinotic an AI app builder?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Kinotic is the application platform underneath the software. You can use supported coding workflows to create the application; Kinotic provides the documented application and operating capabilities it runs on.</p>
</details>
<details class="k-faq">
<summary><span>Can I move an existing app onto Kinotic?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Evaluate the application’s data model, services, dependencies, and deployment requirements first. Existing code may need adaptation. The quickstart is the clearest way to learn the current model before planning a migration.</p>
</details>
<details class="k-faq">
<summary><span>What does the beta include?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Kinotic Cloud is currently offered as a free beta. Check the current resource limits, supported capabilities, and terms during signup. Free beta does not mean unlimited resources or permanent free production use.</p>
</details>
</div>
</div>
</section>

</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Your next idea</span><span class="k-serif" style="display: block">deserves a running start.</span></h2>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 16px; margin-top: 36px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Start the free beta <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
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
.k-site-solutions-builders-variant-copy-3 .k-sol-art{display:none;position:absolute;top:50%;right:max(clamp(-40px,-1cqi,0px),calc(50% - 629px));width:min(46%,560px);height:auto;transform:translateY(-46%);pointer-events:none}
.k-site-solutions-builders-variant-copy-3 .k-sol-eye{margin:0 0 18px;font-family:var(--font-display);font-size:clamp(17px,1.6cqi,20px);letter-spacing:-.01em;color:#087A58}
.k-site-solutions-builders-variant-copy-3 .k-demo{display:flex;flex-direction:column;gap:8px;margin-top:14px;font-family:var(--font-mono);font-size:12px;line-height:1.5}
.k-site-solutions-builders-variant-copy-3 .k-demo>span{display:flex;gap:10px;padding:8px 10px;border-radius:6px;white-space:nowrap;overflow:hidden}
.k-site-solutions-builders-variant-copy-3 .k-demo>span>i{flex:none;font-style:normal;color:#8A8A92}
.k-site-solutions-builders-variant-copy-3 .k-demo>.is-code{background:#0F1011;color:#E3E3EA}
.k-site-solutions-builders-variant-copy-3 .k-demo>.is-run{border:1px solid rgba(0,159,104,.4);background:#F4FFFB;color:#075E45}
@container kpage (min-width: 860px){.k-site-solutions-builders-variant-copy-3 .k-sol-art{display:block}}
.k-site-solutions-builders-variant-copy-3 .k-hero-art{display:none;position:absolute;width:clamp(170px,18cqi,250px);height:auto;pointer-events:none}
@container kpage (min-width: 981px){.k-site-solutions-builders-variant-copy-3 .k-hero-art{display:block}}
.k-site-solutions-builders-variant-copy-3 .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-solutions-builders-variant-copy-3 .k-soc:hover{opacity:1}
.k-site-solutions-builders-variant-copy-3 .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-solutions-builders-variant-copy-3 a{color:#EC1F52}
.k-site-solutions-builders-variant-copy-3 a:hover{color:#D31346}
.k-site-solutions-builders-variant-copy-3 .k-page{container-type:inline-size;container-name:kpage}
.k-site-solutions-builders-variant-copy-3 .k-page a:focus-visible,.k-site-solutions-builders-variant-copy-3 .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-solutions-builders-variant-copy-3 .k-btn{transition:filter .15s ease}
.k-site-solutions-builders-variant-copy-3 .k-btn:hover{filter:brightness(1.12)}
.k-site-solutions-builders-variant-copy-3 .k-link:hover,.k-site-solutions-builders-variant-copy-3 .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-solutions-builders-variant-copy-3 .k-card{transition:box-shadow .15s ease}
.k-site-solutions-builders-variant-copy-3 .k-ai{transition:background-color .15s ease}
.k-site-solutions-builders-variant-copy-3 .k-ai:hover{background:#F3F3F4 !important}
.k-site-solutions-builders-variant-copy-3 .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-solutions-builders-variant-copy-3 .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-solutions-builders-variant-copy-3 .k-ai-tab:hover{background:#F9F9F9}
.k-site-solutions-builders-variant-copy-3 .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-solutions-builders-variant-copy-3 .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-solutions-builders-variant-copy-3 .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-solutions-builders-variant-copy-3 .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-solutions-builders-variant-copy-3 .k-page section[id]{scroll-margin-top:120px}
.k-site-solutions-builders-variant-copy-3 .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-solutions-builders-variant-copy-3 .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-solutions-builders-variant-copy-3 .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-solutions-builders-variant-copy-3 .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-solutions-builders-variant-copy-3 .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-solutions-builders-variant-copy-3 .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-solutions-builders-variant-copy-3 .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-solutions-builders-variant-copy-3 .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-solutions-builders-variant-copy-3 .k-logo{display:block}
.k-site-solutions-builders-variant-copy-3 .k-logo-light{display:none}
.k-site-solutions-builders-variant-copy-3 .k-logo-dark{display:block}
.k-site-solutions-builders-variant-copy-3 .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-solutions-builders-variant-copy-3 .k-nav-link,.k-site-solutions-builders-variant-copy-3 .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-solutions-builders-variant-copy-3 .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-solutions-builders-variant-copy-3 .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-solutions-builders-variant-copy-3 .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-solutions-builders-variant-copy-3 .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-solutions-builders-variant-copy-3 .k-menu.is-open{display:flex}
.k-site-solutions-builders-variant-copy-3 .k-menu-links{display:flex;flex-direction:column}
.k-site-solutions-builders-variant-copy-3 .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-solutions-builders-variant-copy-3 .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-solutions-builders-variant-copy-3 .k-dd-chev{transition:transform .15s ease}
.k-site-solutions-builders-variant-copy-3 .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-solutions-builders-variant-copy-3 .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-solutions-builders-variant-copy-3 .k-dd.is-open .k-dd-panel{display:flex}
.k-site-solutions-builders-variant-copy-3 .k-mega-col{display:flex;flex-direction:column}
.k-site-solutions-builders-variant-copy-3 .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-solutions-builders-variant-copy-3 .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-solutions-builders-variant-copy-3 .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-solutions-builders-variant-copy-3 .k-mega-feat{display:none}
.k-site-solutions-builders-variant-copy-3 .k-mega-img{height:170px;border-radius:14px}
.k-site-solutions-builders-variant-copy-3 .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-solutions-builders-variant-copy-3 .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-solutions-builders-variant-copy-3 .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-solutions-builders-variant-copy-3 .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-solutions-builders-variant-copy-3 .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-solutions-builders-variant-copy-3 .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-solutions-builders-variant-copy-3 .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-solutions-builders-variant-copy-3 .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-builders-variant-copy-3 .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-solutions-builders-variant-copy-3 .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-solutions-builders-variant-copy-3 .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-solutions-builders-variant-copy-3 .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-solutions-builders-variant-copy-3 .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-solutions-builders-variant-copy-3 .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-solutions-builders-variant-copy-3 .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-solutions-builders-variant-copy-3 .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-solutions-builders-variant-copy-3 .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-solutions-builders-variant-copy-3 .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-solutions-builders-variant-copy-3 .k-acc-ico{flex:none;color:#28FEB4}
.k-site-solutions-builders-variant-copy-3 .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-solutions-builders-variant-copy-3 .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-solutions-builders-variant-copy-3 .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-solutions-builders-variant-copy-3 .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-solutions-builders-variant-copy-3 .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-solutions-builders-variant-copy-3 .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-solutions-builders-variant-copy-3 .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-solutions-builders-variant-copy-3 .k-mint{color:#28FEB4}
.k-site-solutions-builders-variant-copy-3 .k-red{color:#F84C77}
.k-site-solutions-builders-variant-copy-3 .k-dim{color:#8A8A92}
.k-site-solutions-builders-variant-copy-3 .k-white{color:#ffffff}
.k-site-solutions-builders-variant-copy-3 .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-solutions-builders-variant-copy-3 .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-solutions-builders-variant-copy-3 .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-solutions-builders-variant-copy-3 .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-solutions-builders-variant-copy-3 .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-solutions-builders-variant-copy-3 .k-in{padding-left:2ch}
.k-site-solutions-builders-variant-copy-3 .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-solutions-builders-variant-copy-3 .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-solutions-builders-variant-copy-3 .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-solutions-builders-variant-copy-3 .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-solutions-builders-variant-copy-3 .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-solutions-builders-variant-copy-3 .k-row:last-child{border-bottom:0}
.k-site-solutions-builders-variant-copy-3 .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-solutions-builders-variant-copy-3 .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-solutions-builders-variant-copy-3 .k-job{display:flex;align-items:center;gap:12px}
.k-site-solutions-builders-variant-copy-3 .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-solutions-builders-variant-copy-3 .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-solutions-builders-variant-copy-3 .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-solutions-builders-variant-copy-3 .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-solutions-builders-variant-copy-3 .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-solutions-builders-variant-copy-3 .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-solutions-builders-variant-copy-3 .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-solutions-builders-variant-copy-3 .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-solutions-builders-variant-copy-3 .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-solutions-builders-variant-copy-3 .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-solutions-builders-variant-copy-3 .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-solutions-builders-variant-copy-3 .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-solutions-builders-variant-copy-3 .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-solutions-builders-variant-copy-3 .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-solutions-builders-variant-copy-3 .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-solutions-builders-variant-copy-3 .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-solutions-builders-variant-copy-3 .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-solutions-builders-variant-copy-3 .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-solutions-builders-variant-copy-3 .k-trace{position:relative}
.k-site-solutions-builders-variant-copy-3 .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-solutions-builders-variant-copy-3 .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-solutions-builders-variant-copy-3 .k-trace>div{position:relative;z-index:1}
.k-site-solutions-builders-variant-copy-3 .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-builders-variant-copy-3 .k-trace::before,.k-site-solutions-builders-variant-copy-3 .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-solutions-builders-variant-copy-3 .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-solutions-builders-variant-copy-3 .k-ping.is-red{border-color:#EC1F52}
.k-site-solutions-builders-variant-copy-3 .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-solutions-builders-variant-copy-3 .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-builders-variant-copy-3 .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-solutions-builders-variant-copy-3 .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-solutions-builders-variant-copy-3 .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-builders-variant-copy-3 .k-code>div,.k-site-solutions-builders-variant-copy-3 .k-job,.k-site-solutions-builders-variant-copy-3 .k-span,.k-site-solutions-builders-variant-copy-3 .k-stat,.k-site-solutions-builders-variant-copy-3 .k-table,.k-site-solutions-builders-variant-copy-3 .k-ent{animation:k-rise .5s ease both}
.k-site-solutions-builders-variant-copy-3 .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-solutions-builders-variant-copy-3 .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-solutions-builders-variant-copy-3 .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-solutions-builders-variant-copy-3 .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-solutions-builders-variant-copy-3 .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-solutions-builders-variant-copy-3 .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-solutions-builders-variant-copy-3 .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-solutions-builders-variant-copy-3 .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-solutions-builders-variant-copy-3 .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-solutions-builders-variant-copy-3 .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-solutions-builders-variant-copy-3 .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-solutions-builders-variant-copy-3 .k-job:nth-child(1){animation-delay:0ms}
.k-site-solutions-builders-variant-copy-3 .k-job:nth-child(2){animation-delay:90ms}
.k-site-solutions-builders-variant-copy-3 .k-job:nth-child(3){animation-delay:180ms}
.k-site-solutions-builders-variant-copy-3 .k-job:nth-child(4){animation-delay:270ms}
.k-site-solutions-builders-variant-copy-3 .k-job:nth-child(5){animation-delay:360ms}
.k-site-solutions-builders-variant-copy-3 .k-span:nth-child(1){animation-delay:0ms}
.k-site-solutions-builders-variant-copy-3 .k-span:nth-child(2){animation-delay:90ms}
.k-site-solutions-builders-variant-copy-3 .k-span:nth-child(3){animation-delay:180ms}
.k-site-solutions-builders-variant-copy-3 .k-span:nth-child(4){animation-delay:270ms}
.k-site-solutions-builders-variant-copy-3 .k-span:nth-child(5){animation-delay:360ms}
.k-site-solutions-builders-variant-copy-3 .k-stat:nth-child(2){animation-delay:100ms}
.k-site-solutions-builders-variant-copy-3 .k-table{animation-delay:200ms}
.k-site-solutions-builders-variant-copy-3 .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-solutions-builders-variant-copy-3 .k-ent:not(.is-on){animation-delay:250ms}
.k-site-solutions-builders-variant-copy-3 .k-join{animation:k-flow .9s linear infinite}
.k-site-solutions-builders-variant-copy-3 .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-solutions-builders-variant-copy-3 .k-live::before,.k-site-solutions-builders-variant-copy-3 .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-solutions-builders-variant-copy-3 .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-solutions-builders-variant-copy-3 .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-solutions-builders-variant-copy-3 .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-solutions-builders-variant-copy-3 .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-solutions-builders-variant-copy-3 .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-solutions-builders-variant-copy-3 .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-solutions-builders-variant-copy-3 .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-solutions-builders-variant-copy-3 .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-solutions-builders-variant-copy-3 .k-toggle{display:none}
.k-site-solutions-builders-variant-copy-3 .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-solutions-builders-variant-copy-3 .k-menu,.k-site-solutions-builders-variant-copy-3 .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-solutions-builders-variant-copy-3 .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-solutions-builders-variant-copy-3 .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-solutions-builders-variant-copy-3 .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-solutions-builders-variant-copy-3 .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-solutions-builders-variant-copy-3 .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-solutions-builders-variant-copy-3 .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-solutions-builders-variant-copy-3 .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-solutions-builders-variant-copy-3 .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-solutions-builders-variant-copy-3 .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-solutions-builders-variant-copy-3 .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-solutions-builders-variant-copy-3 .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-solutions-builders-variant-copy-3 .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-solutions-builders-variant-copy-3 .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-solutions-builders-variant-copy-3 .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-solutions-builders-variant-copy-3 .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-solutions-builders-variant-copy-3 .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-solutions-builders-variant-copy-3 .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-solutions-builders-variant-copy-3 .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-solutions-builders-variant-copy-3 .k-menu-links .k-mega-over{display:none}}
.k-site-solutions-builders-variant-copy-3 .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-solutions-builders-variant-copy-3 .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-solutions-builders-variant-copy-3 .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-solutions-builders-variant-copy-3 .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-solutions-builders-variant-copy-3 .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-solutions-builders-variant-copy-3 .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-solutions-builders-variant-copy-3 .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-solutions-builders-variant-copy-3 .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-solutions-builders-variant-copy-3 .k-ft-bar b{font-weight:600;color:#171717}
.k-site-solutions-builders-variant-copy-3 .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-solutions-builders-variant-copy-3 .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-solutions-builders-variant-copy-3 .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-solutions-builders-variant-copy-3 .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-solutions-builders-variant-copy-3 .k-ft-r:first-child{border-top:0}
.k-site-solutions-builders-variant-copy-3 .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-solutions-builders-variant-copy-3 .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-solutions-builders-variant-copy-3 .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-solutions-builders-variant-copy-3 .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-solutions-builders-variant-copy-3 .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-solutions-builders-variant-copy-3 .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-solutions-builders-variant-copy-3 .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-solutions-builders-variant-copy-3 .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-solutions-builders-variant-copy-3 .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-solutions-builders-variant-copy-3 .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-solutions-builders-variant-copy-3 .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-solutions-builders-variant-copy-3 .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-solutions-builders-variant-copy-3 .k-ft-mut{color:#71717A}
.k-site-solutions-builders-variant-copy-3 .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-solutions-builders-variant-copy-3 .k-ft-ic.is-ok{background:#009F68}
.k-site-solutions-builders-variant-copy-3 .k-ft-ic.is-bad{background:#EC1F52}
.k-site-solutions-builders-variant-copy-3 .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-solutions-builders-variant-copy-3 .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-solutions-builders-variant-copy-3 .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-solutions-builders-variant-copy-3 .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-solutions-builders-variant-copy-3 .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-solutions-builders-variant-copy-3 .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-solutions-builders-variant-copy-3 .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-solutions-builders-variant-copy-3 .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-solutions-builders-variant-copy-3 .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-solutions-builders-variant-copy-3 .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-solutions-builders-variant-copy-3 .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-solutions-builders-variant-copy-3 .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-solutions-builders-variant-copy-3 .k-ft-pop{display:block}}
.k-site-solutions-builders-variant-copy-3 .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-solutions-builders-variant-copy-3 .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-solutions-builders-variant-copy-3 .k-faq>summary::-webkit-details-marker{display:none}
.k-site-solutions-builders-variant-copy-3 .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-solutions-builders-variant-copy-3 .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-solutions-builders-variant-copy-3 .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-solutions-builders-variant-copy-3 .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-solutions-builders-variant-copy-3 .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-solutions-builders-variant-copy-3 .k-pm-side{display:flex}
.k-site-solutions-builders-variant-copy-3 .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-solutions-builders-variant-copy-3 .k-acc-item{flex:0 0 94px}
.k-site-solutions-builders-variant-copy-3 .k-acc-item.is-open{flex:1 1 0}
.k-site-solutions-builders-variant-copy-3 .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-solutions-builders-variant-copy-3 .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-solutions-builders-variant-copy-3 .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-solutions-builders-variant-copy-3 .k-acc-body{flex:1;padding:32px}
.k-site-solutions-builders-variant-copy-3 .k-acc-media{flex:1;min-height:300px}
.k-site-solutions-builders-variant-copy-3 .k-acc-top{flex-direction:column}
.k-site-solutions-builders-variant-copy-3 .k-side{display:flex}
.k-site-solutions-builders-variant-copy-3 .k-join{display:block}
.k-site-solutions-builders-variant-copy-3 .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-solutions-builders-variant-copy-3 .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-solutions-builders-variant-copy-3 .k-vid-anchor{position:sticky;top:0;z-index:100;height:0}
.k-site-solutions-builders-variant-copy-3 .k-vid{position:absolute;top:0;left:0;right:0;height:100vh;height:100dvh;box-sizing:border-box;display:flex;align-items:center;justify-content:center;padding:72px 24px 24px;animation:k-fade .2s ease}
.k-site-solutions-builders-variant-copy-3 .k-vid-bg{position:absolute;inset:0;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.8);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:pointer}
.k-site-solutions-builders-variant-copy-3 .k-vid-box{position:relative;width:100%;max-width:960px}
.k-site-solutions-builders-variant-copy-3 .k-vid-x{position:absolute;top:-52px;right:0;display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid #2B2A32;border-radius:4px;background:#0F1011;color:#ffffff;cursor:pointer}
.k-site-solutions-builders-variant-copy-3 .k-vid-frame{position:relative;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:18px;aspect-ratio:16/9;box-sizing:border-box;padding:24px;border:1px solid #2B2A32;border-radius:12px;background:radial-gradient(ellipse 60% 55% at 50% 110%,rgba(236,31,82,.28) 0%,transparent 100%),#0F1011;box-shadow:0 30px 80px rgba(0,0,0,.5);text-align:center}
.k-site-solutions-builders-variant-copy-3 .k-vid-play{display:inline-flex;align-items:center;justify-content:center;width:84px;height:84px;border-radius:50%;background:#28FEB4;color:#08090A;text-decoration:none}
.k-site-solutions-builders-variant-copy-3 .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-solutions-builders-variant-copy-3 .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-solutions-builders-variant-copy-3 .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-solutions-builders-variant-copy-3 .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-solutions-builders-variant-copy-3 .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-solutions-builders-variant-copy-3 .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-solutions-builders-variant-copy-3 .k-ck-sw.is-on{background:#171717}
.k-site-solutions-builders-variant-copy-3 .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-solutions-builders-variant-copy-3 .k-ck-sw:focus-visible,.k-site-solutions-builders-variant-copy-3 .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-solutions-builders-variant-copy-3 .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-solutions-builders-variant-copy-3 .k-ck-btn:hover{background:#F4F4F6}
.k-site-solutions-builders-variant-copy-3 .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-solutions-builders-variant-copy-3 .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-solutions-builders-variant-copy-3 .k-ck,.k-site-solutions-builders-variant-copy-3 .k-ck-sw,.k-site-solutions-builders-variant-copy-3 .k-ck-sw::after{animation:none;transition:none}}
@keyframes k-br-tile--solutions-builders-variant-copy-3{ 0%, 20%, 100% { transform: none; border-color: #E3E3EA; box-shadow: var(--shadow-sm); } 6%, 13% { transform: translateY(-4px); border-color: #28FEB4; box-shadow: 0 10px 20px rgba(8,122,88,0.18); } }
@keyframes k-br-build--solutions-builders-variant-copy-3{ 0%, 28%, 100% { box-shadow: 0 0 0 0 rgba(8,122,88,0); } 8%, 18% { box-shadow: 0 0 0 5px rgba(8,122,88,0.12); } }
@keyframes k-br-dot--solutions-builders-variant-copy-3{ 0%, 24% { left: 30%; opacity: 0; background: #009F68; box-shadow: none; } 28% { left: 31%; opacity: 1; } 43% { left: 44%; opacity: 1; background: #009F68; box-shadow: none; } 45% { left: 45%; opacity: 0; } 59% { left: 56%; opacity: 0; background: #28FEB4; box-shadow: 0 0 10px rgba(40,254,180,0.9); } 61% { left: 57%; opacity: 1; } 76% { left: 63%; opacity: 1; background: #28FEB4; box-shadow: 0 0 10px rgba(40,254,180,0.9); } 80%, 100% { left: 63%; opacity: 0; } }
@keyframes k-br-app--solutions-builders-variant-copy-3{ 0%, 43%, 62%, 100% { box-shadow: 0 0 0 6px #CDF8E6, 0 18px 40px rgba(8,9,10,0.3); } 52% { box-shadow: 0 0 0 10px rgba(40,254,180,0.6), 0 18px 40px rgba(8,9,10,0.3); } }
@keyframes k-br-fill{ 0%, 43% { width: 18%; } 60%, 94% { width: 100%; } 100% { width: 18%; } }
@keyframes k-br-logo{ 0%, 74%, 100% { filter: drop-shadow(0 0 0 rgba(40,254,180,0)); } 85% { filter: drop-shadow(0 0 14px rgba(40,254,180,0.75)); } }
@keyframes k-br-run{ 0%, 74%, 100% { background: rgba(40,254,180,0.12); box-shadow: 0 0 0 0 rgba(40,254,180,0); } 85% { background: rgba(40,254,180,0.26); box-shadow: 0 0 0 5px rgba(40,254,180,0.16); } }
.k-site-solutions-builders-variant-copy-3 .k-br .k-br-tile{ animation: k-br-tile--solutions-builders-variant-copy-3 6s ease-in-out infinite; }
.k-site-solutions-builders-variant-copy-3 .k-br .k-br-t2{ animation-delay: 0.3s; }
.k-site-solutions-builders-variant-copy-3 .k-br .k-br-t3{ animation-delay: 0.6s; }
.k-site-solutions-builders-variant-copy-3 .k-br .k-br-build{ animation: k-br-build--solutions-builders-variant-copy-3 6s ease-in-out infinite; }
.k-site-solutions-builders-variant-copy-3 .k-br .k-br-dot{ animation: k-br-dot--solutions-builders-variant-copy-3 6s linear infinite; }
.k-site-solutions-builders-variant-copy-3 .k-br .k-br-app{ animation: k-br-app--solutions-builders-variant-copy-3 6s ease-in-out infinite; }
.k-site-solutions-builders-variant-copy-3 .k-br .k-br-fill{ animation: k-br-fill 6s ease-in-out infinite; }
.k-site-solutions-builders-variant-copy-3 .k-br .k-br-logo{ animation: k-br-logo 6s ease-in-out infinite; }
.k-site-solutions-builders-variant-copy-3 .k-br .k-br-run{ animation: k-br-run 6s ease-in-out infinite; }
@media (prefers-reduced-motion: reduce){.k-site-solutions-builders-variant-copy-3 .k-br .k-br-tile,.k-site-solutions-builders-variant-copy-3 .k-br .k-br-build,.k-site-solutions-builders-variant-copy-3 .k-br .k-br-dot,.k-site-solutions-builders-variant-copy-3 .k-br .k-br-app,.k-site-solutions-builders-variant-copy-3 .k-br .k-br-fill,.k-site-solutions-builders-variant-copy-3 .k-br .k-br-logo,.k-site-solutions-builders-variant-copy-3 .k-br .k-br-run{ animation: none; }}
</style>
