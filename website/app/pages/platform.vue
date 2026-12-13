<script setup lang="ts">
// Ported from the "Platform" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'The Kinotic Platform — Run the apps your AI builds', description: 'One application platform for data and search, services and APIs, identity, deployment and observability, so working code becomes software people depend on.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-platform">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteVideoModal />
<SiteNav />

<div style="background: #F9F9F9">
<section id="home" style="padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(20px, 2.6cqi, 32px)) clamp(12px, 1.9cqi, 24px) clamp(12px, 1.9cqi, 24px); isolation: isolate">
<div class="k-grain" style="box-sizing: border-box; border: 1px solid #2B2A32; border-radius: clamp(16px, 2cqi, 28px); background: radial-gradient(ellipse 55% 65% at 0% 100%, rgba(31,203,148,0.5) 0%, transparent 100%), radial-gradient(ellipse 55% 75% at 100% 100%, rgba(236,31,82,0.5) 0%, transparent 100%), radial-gradient(ellipse 70% 60% at 55% 0%, rgba(60,24,33,0.7) 0%, transparent 100%), #0F1011">
<div style="box-sizing: border-box; max-width: 1392px; margin: 0 auto; display: flex; flex-wrap: wrap; align-items: flex-end; gap: 40px clamp(32px, 5cqi, 64px); padding: clamp(36px, 6cqi, 84px) clamp(24px, 5.5cqi, 72px) 0">
<div style="flex: 1 1 380px; min-width: 0; align-self: center; padding-bottom: clamp(36px, 6cqi, 84px)">
<div style="margin: 0 0 16px; font-family: var(--font-display); font-weight: 400; font-size: clamp(16px, 1.5cqi, 19px); letter-spacing: -0.01em; color: #8A8A92">Platform overview</div>
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(40px, 5.2cqi, 68px); line-height: 1.04; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance">The Kinotic <span class="k-serif">Platform</span></h1>
<p style="margin: 22px 0 0; max-width: 440px; font-family: var(--font-display); font-weight: 300; font-size: clamp(18px, 1.9cqi, 22px); line-height: 1.4; letter-spacing: -0.01em; color: #E3E3EA">Data, services, identity and deployment. One foundation for what you build with AI.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 28px; margin-top: 52px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 48px; padding: 0 26px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: var(--brand-green); color: #08090A">Start Building Free <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<button type="button" class="k-link" aria-haspopup="dialog" @click="ui.openVid" style="display: inline-flex; align-items: center; gap: 8px; min-height: 44px; font-family: var(--font-body); font-weight: 500; font-size: 15px; color: #ffffff; text-decoration: none; padding: 0; border: 0; background: transparent; cursor: pointer"><svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true"><circle cx="10" cy="10" r="9" fill="#ffffff"></circle><path d="M8.2 6.4v7.2l5.6-3.6z" fill="#08090A"></path></svg>See How It Works</button>
</div>
<p style="margin: 24px 0 0; font-family: var(--font-body); font-size: 14px; line-height: 1.45; color: #BDC1C9">No credit card required. Nothing to install.</p>
</div>
<div aria-hidden="true" style="flex: 1.7 1 470px; min-width: 0; height: clamp(300px, 34cqi, 440px); box-sizing: border-box; border: 8px solid rgba(40,254,180,0.28); border-bottom: 0; border-radius: 22px 22px 0 0; background: #ffffff; background-clip: padding-box; box-shadow: 0 30px 80px rgba(0,0,0,0.5); overflow: hidden; font-family: var(--font-body); font-size: 11.500px; line-height: 1.4; color: #171717">
<div style="display: flex; align-items: center; gap: 8px; padding: 9px 12px; border-bottom: 1px solid #E5E5E7; white-space: nowrap">
<span style="flex: none; display: flex; align-items: center; justify-content: center; width: 22px; height: 22px; border-radius: 6px; background: #0F1011"><span style="width: 10px; height: 8px; border-radius: 2px; background: #28FEB4"></span></span>
<span style="color: #A1A1AA">/</span><span style="font-weight: 500">acme</span><span style="padding: 1px 6px; border: 1px solid #BBF7D0; border-radius: 999px; background: #F0FDF4; font-size: 9px; font-weight: 600; letter-spacing: 0.06em; color: #15803D">ORGANIZATION</span>
<span style="color: #A1A1AA">/</span><span style="font-weight: 500">booking-tool</span><span style="padding: 1px 6px; border: 1px solid #BFDBFE; border-radius: 999px; background: #EFF6FF; font-size: 9px; font-weight: 600; letter-spacing: 0.06em; color: #1D4ED8">APPLICATION</span>
<span style="flex: 1 1 0"></span>
</div>
<div style="display: flex; min-width: 0">
<div class="k-pm-side" style="flex: 0 0 128px; box-sizing: border-box; flex-direction: column; gap: 2px; padding: 12px 8px; border-right: 1px solid #E5E5E7">
<div style="display: flex; align-items: center; gap: 8px; padding: 6px 8px; border-radius: 6px; color: #171717"><svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="1.5"></rect><rect x="14" y="3" width="7" height="7" rx="1.5"></rect><rect x="3" y="14" width="7" height="7" rx="1.5"></rect><rect x="14" y="14" width="7" height="7" rx="1.5"></rect></svg>Overview</div>
<div style="display: flex; align-items: center; gap: 8px; padding: 6px 8px; border-radius: 6px; color: #171717"><svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M6 4h12M4 8h16M5 12h14v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2z"></path></svg>Projects</div>
<div style="display: flex; align-items: center; gap: 8px; padding: 6px 8px; border-radius: 6px; color: #171717"><svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="16" rx="2"></rect><path d="M3 10h18M3 15h18M9 4v16"></path></svg>Entities</div>
<div style="display: flex; align-items: center; gap: 8px; padding: 6px 8px; border-radius: 6px; background: #F3F3F4; font-weight: 600; color: #171717"><svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M3 3v16a2 2 0 0 0 2 2h16M7 15l4-5 3.5 3L20 6"></path></svg>Observability</div>
<div style="margin: 10px 8px 4px; font-size: 9.500px; font-weight: 600; letter-spacing: 0.08em; color: #71717A">ACCESS</div>
<div style="display: flex; align-items: center; gap: 8px; padding: 6px 8px; border-radius: 6px; color: #171717"><svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="8" r="3.5"></circle><path d="M2.500 20a6.500 6.500 0 0 1 13 0M16 4.800a3.500 3.500 0 0 1 0 6.400M18 14.500a6.500 6.500 0 0 1 3.500 5.500"></path></svg>Users</div>
<div style="display: flex; align-items: center; gap: 8px; padding: 6px 8px; border-radius: 6px; color: #171717"><svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="7" rx="2"></rect><rect x="3" y="13" width="18" height="7" rx="2"></rect><path d="M7 7.500h.01M7 16.500h.01"></path></svg>Machines</div>
</div>
<div style="flex: 1 1 0; min-width: 0; display: flex; flex-direction: column; gap: 12px; padding: 14px 16px; background: #FCFCFC">
<div style="display: flex; align-items: center; justify-content: space-between; gap: 12px">
<div style="font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.2; color: #171717">Observability</div>
<div style="display: flex; gap: 6px; white-space: nowrap"><span style="padding: 4px 9px; border: 1px solid #E5E5E7; border-radius: 6px; background: #ffffff; color: #171717">Last 24 hours</span><span style="padding: 4px 9px; border-radius: 6px; background: #171717; color: #ffffff">Export</span></div>
</div>
<div style="display: flex; gap: 18px; border-bottom: 1px solid #E5E5E7"><span style="padding: 0 2px 7px; border-bottom: 2px solid #171717; margin-bottom: -1px; font-weight: 600; color: #171717">Metrics</span><span style="padding: 0 2px 7px; color: #71717A">Traces</span><span style="padding: 0 2px 7px; color: #71717A">Logs</span></div>
<div style="display: flex; flex-wrap: wrap; gap: 10px">
<div style="flex: 1 1 150px; min-width: 0; box-sizing: border-box; border: 1px solid #E5E5E7; border-radius: 10px; background: #ffffff">
<div style="padding: 9px 12px; border-bottom: 1px solid #E5E5E7; font-size: 10.500px; font-weight: 600; color: #171717">Request errors</div>
<div style="display: flex; align-items: center; gap: 12px; padding: 14px 12px">
<svg viewBox="0 0 64 64" width="62" height="62" style="flex: none"><circle cx="32" cy="32" r="26" fill="none" stroke="#FDE3EA" stroke-width="7"></circle><circle cx="32" cy="32" r="26" fill="none" stroke="#EC1F52" stroke-width="7" stroke-linecap="round" stroke-dasharray="4 160" transform="rotate(-90 32 32)"></circle></svg>
<div style="min-width: 0"><div style="font-family: var(--font-display); font-weight: 600; font-size: 20px; line-height: 1.1; color: #D31346">2.4%</div><div style="margin-top: 3px; font-size: 10.500px; color: #71717A">312 of 13.0k requests</div></div>
</div>
</div>
<div style="flex: 1.8 1 220px; min-width: 0; box-sizing: border-box; border: 1px solid #E5E5E7; border-radius: 10px; background: #ffffff">
<div style="padding: 9px 12px; border-bottom: 1px solid #E5E5E7; font-size: 10.500px; font-weight: 600; color: #171717">p95 latency over time</div>
<div style="padding: 10px 12px 8px">
<svg viewBox="0 0 300 92" fill="none" style="display: block; width: 100%; height: auto"><path d="M0 14h300M0 38h300M0 62h300M0 86h300" stroke="#E5E5E7" stroke-width="1" stroke-dasharray="3 3"></path><path d="M0 18L27 30L55 33L82 44L110 40L137 52L165 55L192 62L220 50L247 66L275 72L300 76L300 86L0 86Z" fill="#009F68" fill-opacity="0.09"></path><path d="M0 18L27 30L55 33L82 44L110 40L137 52L165 55L192 62L220 50L247 66L275 72L300 76" stroke="#009F68" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"></path><circle cx="27" cy="30" r="2.200" fill="#009F68"></circle><circle cx="55" cy="33" r="2.200" fill="#009F68"></circle><circle cx="82" cy="44" r="2.200" fill="#009F68"></circle><circle cx="110" cy="40" r="2.200" fill="#009F68"></circle><circle cx="137" cy="52" r="2.200" fill="#009F68"></circle><circle cx="165" cy="55" r="2.200" fill="#009F68"></circle><circle cx="192" cy="62" r="2.200" fill="#009F68"></circle><circle cx="220" cy="50" r="2.200" fill="#009F68"></circle><circle cx="247" cy="66" r="2.200" fill="#009F68"></circle><circle cx="275" cy="72" r="2.200" fill="#009F68"></circle><circle cx="300" cy="76" r="3.200" fill="#009F68"></circle></svg>
<div style="display: flex; justify-content: space-between; margin-top: 4px; font-size: 9.500px; color: #71717A"><span>00:00</span><span>06:00</span><span>12:00</span><span>18:00</span><span>now</span></div>
</div>
</div>
</div>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 10px 20px; padding: 12px; box-sizing: border-box; border: 1px solid #E5E5E7; border-radius: 10px; background: #ffffff">
<div style="flex: none"><div style="font-size: 10.500px; color: #71717A">Requests</div><div style="font-family: var(--font-display); font-weight: 600; font-size: 22px; line-height: 1.1; color: #171717">13.0k</div></div>
<div style="flex: 1 1 200px; min-width: 0">
<div style="display: flex; flex-wrap: wrap; gap: 4px 14px; font-size: 10.500px; color: #171717"><span style="padding-left: 6px; border-left: 2px solid #009F68">12.4k OK</span><span style="padding-left: 6px; border-left: 2px solid #F59E0B">288 Slow</span><span style="padding-left: 6px; border-left: 2px solid #EC1F52">312 Errors</span></div>
<div style="display: flex; gap: 2px; height: 5px; margin-top: 8px; border-radius: 3px; overflow: hidden"><span style="flex: 12400 1 0; background: #009F68"></span><span style="flex: 288 1 0; min-width: 8px; background: #F59E0B"></span><span style="flex: 312 1 0; min-width: 8px; background: #EC1F52"></span></div>
</div>
</div>
</div>
</div>
</div>
</div>
<div style="padding: 20px clamp(24px, 5.5cqi, 72px); border-top: 1px solid #2B2A32; border-radius: 0 0 clamp(15px, 2cqi, 27px) clamp(15px, 2cqi, 27px); background: rgba(8,9,10,0.78); font-family: var(--font-display); font-size: clamp(16px, 1.6cqi, 20px); color: #ffffff">Kinotic's job begins where code generation ends.</div>
</div>
</section>
</div>

<main>
<section id="problem" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; max-width: 760px">The code is working. <span class="k-serif">The application still needs a way to run.</span></h2>
<p style="margin: 20px 0 0; max-width: 760px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Your team has the screens and business logic. Now come the questions that determine whether people can depend on it:</p>
<div style="display: flex; flex-wrap: wrap; gap: 1px; margin-top: clamp(28px, 3.8cqi, 48px); border: 1px solid #E3E3EA; border-radius: 12px; background: #E3E3EA; overflow: hidden">
<div style="flex: 1 1 220px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; gap: 22px; padding: 40px; background: #ffffff">
<svg viewBox="0 0 24 24" width="44" height="44" fill="none" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><ellipse cx="12" cy="6" rx="7" ry="3"></ellipse><path d="M5 6v6c0 1.66 3.13 3 7 3s7-1.34 7-3V6M5 12v6c0 1.66 3.13 3 7 3s7-1.34 7-3v-6"></path></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 20px; letter-spacing: -0.01em; text-wrap: balance">Where does the data live?</h3>
</div>
<div style="flex: 1 1 220px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; gap: 22px; padding: 40px; background: #ffffff">
<svg viewBox="0 0 24 24" width="44" height="44" fill="none" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="8" cy="15" r="4.5"></circle><path d="M11.2 11.8L20 3M16.5 6.5l3 3M14 9l2 2"></path></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 20px; letter-spacing: -0.01em; text-wrap: balance">Who can access it?</h3>
</div>
<div style="flex: 1 1 220px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; gap: 22px; padding: 40px; background: #ffffff">
<svg viewBox="0 0 24 24" width="44" height="44" fill="none" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 15V4M7.5 8.5L12 4l4.5 4.5M4 15v3a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3"></path></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 20px; letter-spacing: -0.01em; text-wrap: balance">How do changes reach users?</h3>
</div>
<div style="flex: 1 1 220px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; gap: 22px; padding: 40px; background: #ffffff">
<svg viewBox="0 0 24 24" width="44" height="44" fill="none" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 12h4l3-7 4 14 3-7h4"></path></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 20px; letter-spacing: -0.01em; text-wrap: balance">What happens when a service fails?</h3>
</div>
</div>
<p style="margin: clamp(24px, 3.2cqi, 40px) 0 0; max-width: 760px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Every disconnected answer becomes another integration to build, understand and maintain. Kinotic brings those operating responsibilities into the application's foundation.</p>
</div>
</section>

<section id="platform" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance; text-align: center">Define the application. <span class="k-serif">Connect the work around it.</span></h2>
<p style="margin: 20px auto 0; max-width: 760px; text-align: center; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Start with the data your application uses and the services it performs. Organize that work into projects inside one application. Kinotic supplies the supported data access, service communication, identity and deployment surfaces that connect those parts.</p>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 240px), 1fr)); gap: 24px; margin-top: clamp(32px, 5cqi, 64px)">
<article style="display: flex; flex-direction: column; min-width: 0; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #ffffff; overflow: hidden">
<div aria-hidden="true" style="display: flex; align-items: center; justify-content: center; height: 200px; background: linear-gradient(149deg, rgba(12,13,15,0) 60%, rgba(40,254,180,0.3) 100%), #0C0D0F">
<img src="/images/site/platform-data.svg" alt="" style="display: block; width: 100%; height: 100%; object-fit: contain" loading="lazy" decoding="async">
</div>
<div style="padding: 28px 24px 30px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 22px; letter-spacing: -0.01em">Data &amp; Search</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Define the records that matter to the business and work with them through typed repositories and queries.</p>
</div>
</article>
<article style="display: flex; flex-direction: column; min-width: 0; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #ffffff; overflow: hidden">
<div aria-hidden="true" style="display: flex; align-items: center; justify-content: center; height: 200px; background: linear-gradient(149deg, rgba(12,13,15,0) 60%, rgba(40,254,180,0.3) 100%), #0C0D0F">
<img src="/images/site/platform-services.svg" alt="" style="display: block; width: 100%; height: 100%; object-fit: contain" loading="lazy" decoding="async">
</div>
<div style="padding: 28px 24px 30px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 22px; letter-spacing: -0.01em">Services &amp; APIs</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Publish application behavior and connect the parts that need to call it.</p>
</div>
</article>
<article style="display: flex; flex-direction: column; min-width: 0; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #ffffff; overflow: hidden">
<div aria-hidden="true" style="display: flex; align-items: center; justify-content: center; height: 200px; background: linear-gradient(149deg, rgba(12,13,15,0) 60%, rgba(40,254,180,0.3) 100%), #0C0D0F">
<img src="/images/site/platform-deployment.svg" alt="" style="display: block; width: 100%; height: 100%; object-fit: contain" loading="lazy" decoding="async">
</div>
<div style="padding: 28px 24px 30px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 22px; letter-spacing: -0.01em">Deployment &amp; Visibility</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Put qualifying changes into use through tracked deployments, then inspect the logs, traces and metrics of the running system.</p>
</div>
</article>
<article style="display: flex; flex-direction: column; min-width: 0; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #ffffff; overflow: hidden">
<div aria-hidden="true" style="display: flex; align-items: center; justify-content: center; height: 200px; background: linear-gradient(149deg, rgba(12,13,15,0) 60%, rgba(40,254,180,0.3) 100%), #0C0D0F">
<img src="/images/site/platform-identity.svg" alt="" style="display: block; width: 100%; height: 100%; object-fit: contain" loading="lazy" decoding="async">
</div>
<div style="padding: 28px 24px 30px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 22px; letter-spacing: -0.01em">Identity &amp; Tenant Boundaries</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Tie access to authenticated participants, application scope and configured tenant context.</p>
</div>
</article>
</div>
</div>
</section>

<section id="value" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance; max-width: 880px">Spend the next engineering cycle <span class="k-serif">on the application.</span></h2>
<div :ref="ui.ftRef" style="display: flex; flex-direction: column; gap: 24px; margin-top: clamp(32px, 4.4cqi, 56px)">
<article class="k-ft" :class="ui.f0">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>booking-tool</span><span>/</span><span>Entities</span><span>/</span><b>Booking</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Booking</span><span class="k-ft-chip is-ok">Synchronized</span></div><div class="k-ft-field"><svg viewBox="0 0 16 16" width="11" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"><circle cx="7" cy="7" r="4.5"></circle><path d="M10.500 10.500L14 14"></path></svg><span>startsAt this week</span><span style="flex: 1 1 0"></span><span class="k-ft-chip is-info">Named query: upcoming</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span>Name</span><span>Starts at</span><span>Customer</span></div><div class="k-ft-r"><span>Site visit</span><span class="k-ft-mono">Dec 09 09:30</span><span>Northwind</span></div><div class="k-ft-r"><span>Kickoff call</span><span class="k-ft-mono">Dec 10 14:00</span><span>Globex</span></div><div class="k-ft-r"><span>Install review</span><span class="k-ft-mono">Dec 11 10:15</span><span>Northwind</span></div><div class="k-ft-r"><span>Handover</span><span class="k-ft-mono">Dec 12 16:00</span><span>Initech</span></div></div></div></div><div class="k-ft-pop"><div class="k-ft-pop-h">Entity fields</div><div class="k-ft-pop-r"><span class="k-ft-mut">id</span><span>ID</span></div><div class="k-ft-pop-r"><span class="k-ft-mut">name</span><span>String</span></div><div class="k-ft-pop-r"><span class="k-ft-mut">startsAt</span><span>Date</span></div><div class="k-ft-pop-r"><span class="k-ft-mut">customer</span><span>Customer</span></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">Data &amp; Search</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Define your data. Build the work around it.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Kinotic turns supported entity definitions into a typed data-access layer, with search and named queries around the ways people find and act on information.</p>
<NuxtLink class="k-ft-more" to="/features/data-and-search"><span>Learn more</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
<article class="k-ft" :class="ui.f1">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>booking-tool</span><span>/</span><b>Services</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Service directory</span><span class="k-ft-chip is-ok">3 published</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span>Service</span><span>Operations</span><span class="is-fit">Client</span></div><div class="k-ft-r"><span class="k-ft-mono">BookingService</span><span class="k-ft-mut">create, cancel, reschedule</span><span class="is-fit"><span class="k-ft-chip is-info">Typed</span></span></div><div class="k-ft-r"><span class="k-ft-mono">AvailabilityService</span><span class="k-ft-mut">findOpenSlots</span><span class="is-fit"><span class="k-ft-chip is-info">Typed</span></span></div><div class="k-ft-r"><span class="k-ft-mono">NotificationService</span><span class="k-ft-mut">sendConfirmation</span><span class="is-fit"><span class="k-ft-chip is-info">Typed</span></span></div></div><div class="k-ft-mono" style="padding: 9px 11px; border-radius: 8px; background: #0F1011; color: #E3E3EA; white-space: nowrap; overflow: hidden"><span style="color: #8A8A92">const</span> booking = <span style="color: #8A8A92">await</span> bookingService.<span style="color: #28FEB4">create</span>(request)</div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">Services &amp; APIs</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Connect application behavior without rebuilding the connections.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Write the service that performs the work. Kinotic provides a shared way for the rest of the application to find and call it.</p>
<NuxtLink class="k-ft-more" to="/features/services-and-apis"><span>Learn more</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
<article class="k-ft" :class="ui.f2">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>acme</span><span>/</span><span>Access</span><span>/</span><b>Participants</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Participants</span><span class="is-fit"><span class="k-ft-btn">Add provider</span></span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span>Participant</span><span class="is-fit">Type</span><span>Tenant</span></div><div class="k-ft-r"><span>Dana Whitfield</span><span class="is-fit"><span class="k-ft-chip">Human</span></span><span>Northwind</span></div><div class="k-ft-r"><span>Luis Ortega</span><span class="is-fit"><span class="k-ft-chip">Human</span></span><span>Globex</span></div><div class="k-ft-r"><span class="k-ft-mono">billing-sync</span><span class="is-fit"><span class="k-ft-chip is-info">Machine</span></span><span>Northwind</span></div><div class="k-ft-r"><span class="k-ft-mono">support-console</span><span class="is-fit"><span class="k-ft-chip is-warn">Delegated</span></span><span>All tenants</span></div></div></div></div><div class="k-ft-pop"><div class="k-ft-pop-h">Access check</div><div class="k-ft-pop-r"><span class="k-ft-mut">Northwind → own record</span><span><span class="k-ft-chip is-ok">Permitted</span></span></div><div class="k-ft-pop-r"><span class="k-ft-mut">Northwind → Globex</span><span><span class="k-ft-chip is-bad">Denied</span></span></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">Identity &amp; Tenant Boundaries</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Keep identity connected to the application it belongs to.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Know who is connecting and which application and tenant context they act within, with sign-in and documented access boundaries in the platform foundation.</p>
<NuxtLink class="k-ft-more" to="/features/identity-and-tenant-boundaries"><span>Learn more</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
<article class="k-ft" :class="ui.f3">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>booking-tool</span><span>/</span><span>booking-api</span><span>/</span><b>Deployments</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Deployment job</span><span class="k-ft-chip is-info">Running</span></div><div class="k-ft-field"><span class="k-ft-mono" style="color: #171717">a41c9e2</span><span>Add cancellation window</span><span style="flex: 1 1 0"></span><span>main</span></div><div class="k-ft-tbl"><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Synchronize entities</span><span class="is-fit"><span class="k-ft-mono">12s</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Build service</span><span class="is-fit"><span class="k-ft-mono">48s</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-run"></span></span><span class="is-wide"><b style="font-weight: 600">Update runtime</b></span><span class="is-fit"><span class="k-ft-mono">…</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-wait"></span></span><span class="is-wide"><span class="k-ft-mut">Publish interface</span></span><span class="is-fit"></span></div></div><div style="display: flex; align-items: center; gap: 8px; white-space: nowrap; overflow: hidden" class="k-ft-mut"><span class="k-ft-ic is-bad"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round"><path d="M2.5 2.5l5 5M7.5 2.5l-5 5"></path></svg></span><span class="k-ft-mono">7be02d1</span><span>Failed at Build service</span><span style="flex: 1 1 0"></span><span>View logs</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">Push-to-Deploy</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Give every application change a path you can follow.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Push a supported project change to its default branch. Follow the resulting deployment from the project to the application people use.</p>
<NuxtLink class="k-ft-more" to="/features/push-to-deploy"><span>Learn more</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
<article class="k-ft" :class="ui.f4">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>booking-tool</span><span>/</span><span>Observability</span><span>/</span><b>Traces</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Trace</span><span class="k-ft-chip is-bad">1 error</span></div><div class="k-ft-tbl"><div class="k-ft-r"><span class="k-ft-mono">request</span><span class="is-wide"><span class="k-ft-track" style="display: block"><i style="left: 0%; width: 100%; background: #009F68"></i></span></span><span class="is-fit"><span class="k-ft-mono">412ms</span></span></div><div class="k-ft-r"><span class="k-ft-mono">identity</span><span class="is-wide"><span class="k-ft-track" style="display: block"><i style="left: 2%; width: 9%; background: #009F68"></i></span></span><span class="is-fit"><span class="k-ft-mono">31ms</span></span></div><div class="k-ft-r"><span class="k-ft-mono">BookingService.create</span><span class="is-wide"><span class="k-ft-track" style="display: block"><i style="left: 12%; width: 74%; background: #009F68"></i></span></span><span class="is-fit"><span class="k-ft-mono">305ms</span></span></div><div class="k-ft-r"><span class="k-ft-mono" style="color: #BE123C">data query</span><span class="is-wide"><span class="k-ft-track" style="display: block"><i style="left: 30%; width: 50%; background: #EC1F52"></i></span></span><span class="is-fit"><span class="k-ft-mono" style="color: #BE123C">208ms</span></span></div><div class="k-ft-r"><span class="k-ft-mono">response</span><span class="is-wide"><span class="k-ft-track" style="display: block"><i style="left: 92%; width: 8%; background: #009F68"></i></span></span><span class="is-fit"><span class="k-ft-mono">18ms</span></span></div></div><div class="k-ft-mono" style="padding: 8px 11px; border-radius: 8px; background: #0F1011; color: #BDC1C9; white-space: nowrap; overflow: hidden"><span style="color: #EC1F52">ERROR</span> booking-api query timeout on Booking</div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">Observability</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Know what your application is doing after it ships.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Bring supported logs, traces and metrics into the application's operating context, so the people responsible have a better place to start when behavior changes.</p>
<NuxtLink class="k-ft-more" to="/features/observability"><span>Learn more</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
<article class="k-ft" :class="ui.f5">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>acme</span><span>/</span><b>Agents</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Connected agents</span><span class="k-ft-chip is-info">MCP</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span>Agent</span><span>Identity</span><span class="is-fit">Status</span></div><div class="k-ft-r"><span>Claude Code</span><span class="k-ft-mut">dana@acme</span><span class="is-fit"><span class="k-ft-chip is-ok">Connected</span></span></div><div class="k-ft-r"><span>Codex</span><span class="k-ft-mut">luis@acme</span><span class="is-fit"><span class="k-ft-chip is-ok">Connected</span></span></div><div class="k-ft-r"><span>Grok Build</span><span class="k-ft-mut">—</span><span class="is-fit"><span class="k-ft-chip">Not set up</span></span></div></div><div class="k-ft-pop-h" style="margin: 2px 0 -2px">Recent platform operations</div><div class="k-ft-tbl"><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Create project <span class="k-ft-mono">booking-api</span></span><span class="is-fit"><span class="k-ft-mut">2m ago</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Synchronize entities</span><span class="is-fit"><span class="k-ft-mut">1m ago</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-run"></span></span><span class="is-wide">Read deployment status</span><span class="is-fit"><span class="k-ft-mut">now</span></span></div></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">AI Development Workflows</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Give your coding agent a platform to build on.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Connect a supported coding agent to Kinotic, define the application you need and keep its work connected to projects, data and deployment.</p>
<NuxtLink class="k-ft-more" to="/features/ai-development-workflows"><span>Learn more</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
<article class="k-ft" :class="ui.f6">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>acme</span><span>/</span><span>booking-tool</span><span>/</span><b>Overview</b></div><div class="k-ft-body"><div class="k-ft-h"><span>booking-tool</span><span class="k-ft-chip is-info">Application</span></div><div style="display: flex; gap: 8px"><div style="flex: 1 1 0; min-width: 0; padding: 8px 10px; border: 1px solid #E5E5E7; border-radius: 8px"><div class="k-ft-mut" style="font-size: 9.5px">Projects</div><div style="font-family: var(--font-display); font-weight: 600; font-size: 17px; line-height: 1.2">3</div></div><div style="flex: 1 1 0; min-width: 0; padding: 8px 10px; border: 1px solid #E5E5E7; border-radius: 8px"><div class="k-ft-mut" style="font-size: 9.5px">Entities</div><div style="font-family: var(--font-display); font-weight: 600; font-size: 17px; line-height: 1.2">6</div></div><div style="flex: 1 1 0; min-width: 0; padding: 8px 10px; border: 1px solid #E5E5E7; border-radius: 8px"><div class="k-ft-mut" style="font-size: 9.5px">Services</div><div style="font-family: var(--font-display); font-weight: 600; font-size: 17px; line-height: 1.2">3</div></div><div style="flex: 1 1 0; min-width: 0; padding: 8px 10px; border: 1px solid #E5E5E7; border-radius: 8px"><div class="k-ft-mut" style="font-size: 9.5px">Interfaces</div><div style="font-family: var(--font-display); font-weight: 600; font-size: 17px; line-height: 1.2">1</div></div></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Project</span><span class="is-fit">Artifact</span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 0px"><span class="k-ft-mono">booking-model</span></span><span class="is-fit"><span class="k-ft-chip">Entities</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 0px"><span class="k-ft-mono">booking-api</span></span><span class="is-fit"><span class="k-ft-chip">Microservice</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 0px"><span class="k-ft-mono">booking-web</span></span><span class="is-fit"><span class="k-ft-chip">Static interface</span></span></div></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">Application Management</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Keep the application visible as it grows.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Bring projects, data models, services and published interfaces into one application context, so a team can understand the system behind the next change.</p>
<NuxtLink class="k-ft-more" to="/features/application-management"><span>Learn more</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
<article class="k-ft" :class="ui.f7">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>acme</span><span>/</span><b>Environments</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Environments</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span>Environment</span><span>Runs on</span><span class="is-fit">Operated by</span></div><div class="k-ft-r"><span>Kinotic Cloud</span><span class="k-ft-mut">Managed beta</span><span class="is-fit"><span class="k-ft-chip is-ok">Kinotic</span></span></div><div class="k-ft-r"><span>Local</span><span class="k-ft-mut">Docker Compose</span><span class="is-fit"><span class="k-ft-chip">You</span></span></div><div class="k-ft-r"><span>Customer-managed</span><span class="k-ft-mut">Kubernetes</span><span class="is-fit"><span class="k-ft-chip is-info">Your team</span></span></div></div><div class="k-ft-pop-h" style="margin: 2px 0 -2px">Responsibilities to agree</div><div style="display: flex; flex-wrap: wrap; gap: 6px"><span class="k-ft-chip">Upgrades</span><span class="k-ft-chip">Backups</span><span class="k-ft-chip">Restore tests</span><span class="k-ft-chip">Incident response</span><span class="k-ft-chip">Capacity</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">Deployment Options</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Choose how your application platform is operated.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Start with Kinotic Cloud, work locally or review a customer-managed deployment. Make infrastructure ownership an explicit part of the application decision.</p>
<NuxtLink class="k-ft-more" to="/features/deployment-options"><span>Learn more</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
<article class="k-ft" :class="ui.f8">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>booking-tool</span><span>/</span><span>booking-api</span><span>/</span><b>Inventory</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Dependencies</span><span class="is-fit"><span class="k-ft-btn">Download SBOM</span></span></div><div class="k-ft-field"><svg viewBox="0 0 16 16" width="11" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"><circle cx="7" cy="7" r="4.5"></circle><path d="M10.500 10.500L14 14"></path></svg><span>Filter packages</span><span style="flex: 1 1 0"></span><span>142 packages · bun.lock</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Package</span><span>Version</span><span class="is-fit">Advisories</span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">http-router</span></span><span class="k-ft-mono">4.2.1</span><span class="is-fit"><span class="k-ft-chip is-bad">1 high</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">date-utils</span></span><span class="k-ft-mono">2.9.0</span><span class="is-fit"><span class="k-ft-chip is-warn">1 moderate</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">schema-check</span></span><span class="k-ft-mono">1.14.3</span><span class="is-fit"><span class="k-ft-chip">None known</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">ws-client</span></span><span class="k-ft-mono">8.0.2</span><span class="is-fit"><span class="k-ft-chip">None known</span></span></div></div></div></div><div class="k-ft-pop"><div class="k-ft-pop-h">Advisory</div><div class="k-ft-pop-r"><span class="k-ft-mut">Package</span><span>http-router</span></div><div class="k-ft-pop-r"><span class="k-ft-mut">Used by</span><span>booking-api</span></div><div class="k-ft-pop-r"><span class="k-ft-mut">Status</span><span><span class="k-ft-chip is-warn">To review</span></span></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">Software Inventory</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Know what is inside the application you are running.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Bring dependency inventory and known vulnerability visibility into the project, giving engineering and security teams a concrete starting point for review.</p>
<NuxtLink class="k-ft-more" to="/features/software-inventory"><span>Learn more</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
</div>
<p style="margin: 20px 0 0; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.04em; color: #6B6B73">Explanatory illustrations, not product screenshots.</p>
</div>
</section>

<section id="evidence" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(20px, 3.1cqi, 40px)">
<div class="k-grain" style="padding: clamp(36px, 6.25cqi, 80px); border-radius: clamp(20px, 2.5cqi, 32px); background: radial-gradient(ellipse 70% 80% at 78% -12%, rgba(236,31,82,0.78) 0%, transparent 100%), radial-gradient(ellipse 46% 58% at 4% 116%, rgba(236,31,82,0.72) 0%, transparent 100%), radial-gradient(ellipse 60% 70% at 70% 80%, rgba(72,11,26,0.45) 0%, transparent 100%), #08090A">
<svg aria-hidden="true" viewBox="895 86 557 498" fill="#ffffff" fill-opacity="0.1" style="position: absolute; z-index: 0; top: -3%; left: 72.4%; height: 106%; width: auto; pointer-events: none"><path d="M1120.66 388.3H1012.27C1007.99 388.3 1004.52 391.767 1004.52 396.044V451.601C1004.52 455.878 1007.99 459.345 1012.27 459.345H1120.66C1124.94 459.345 1128.41 455.878 1128.41 451.601V396.044C1128.41 391.767 1124.94 388.3 1120.66 388.3Z"></path><path d="M1284.29 388.3H1175.9C1171.62 388.3 1168.15 391.767 1168.15 396.044V451.601C1168.15 455.878 1171.62 459.345 1175.9 459.345H1284.29C1288.57 459.345 1292.04 455.878 1292.04 451.601V396.044C1292.04 391.767 1288.57 388.3 1284.29 388.3Z"></path><path d="M1330.13 336.274V505.577C1330.13 507.571 1329.34 509.483 1327.92 510.893C1326.51 512.302 1324.6 513.095 1322.6 513.095H973.656C971.66 513.095 969.745 512.302 968.334 510.893C966.922 509.483 966.129 507.571 966.129 505.577V357.249C966.126 355.749 966.571 354.283 967.409 353.039L1056.08 216.965C1056.92 215.817 1057.42 214.453 1057.52 213.033C1057.61 211.613 1057.3 210.194 1056.63 208.942C1055.95 207.69 1054.93 206.656 1053.68 205.96C1052.44 205.264 1051.03 204.935 1049.6 205.011H983.215C981.93 204.988 980.661 205.294 979.528 205.899C978.395 206.504 977.436 207.389 976.742 208.47L896.28 331.613C895.453 332.89 895.008 334.377 895 335.898V576.47C895 578.464 895.793 580.376 897.205 581.786C898.616 583.196 900.531 583.988 902.527 583.988H1393.51C1395.5 583.988 1397.42 583.196 1398.83 581.786C1400.24 580.376 1401.03 578.464 1401.03 576.47V357.55C1401.03 356.05 1401.47 354.584 1402.31 353.34L1450.48 279.439C1451.35 278.291 1451.87 276.92 1451.98 275.487C1452.09 274.054 1451.78 272.62 1451.1 271.355C1450.42 270.089 1449.39 269.044 1448.13 268.345C1446.88 267.646 1445.45 267.322 1444.01 267.41H1377.62C1376.33 267.423 1375.05 267.752 1373.91 268.367C1372.77 268.983 1371.8 269.867 1371.08 270.943L1331.41 331.613C1330.51 332.997 1330.06 334.625 1330.13 336.274Z"></path><path d="M1274.36 86.0038H1208.04C1206.74 85.9753 1205.45 86.286 1204.3 86.9054C1203.15 87.5249 1202.19 88.4316 1201.5 89.5369L1048.02 324.922C1047.15 326.074 1046.63 327.453 1046.52 328.894C1046.42 330.334 1046.73 331.775 1047.42 333.044C1048.11 334.312 1049.15 335.355 1050.42 336.048C1051.69 336.741 1053.13 337.055 1054.57 336.951H1120.96C1122.25 336.966 1123.52 336.649 1124.66 336.03C1125.79 335.411 1126.75 334.511 1127.43 333.417L1280.9 97.9569C1281.75 96.8038 1282.25 95.4329 1282.35 94.0053C1282.44 92.5776 1282.13 91.1524 1281.44 89.8971C1280.75 88.6419 1279.72 87.6089 1278.47 86.9192C1277.21 86.2294 1275.79 85.912 1274.36 86.0038Z"></path><path d="M1373.79 161.408H1307.4C1306.11 161.393 1304.83 161.71 1303.7 162.329C1302.57 162.948 1301.61 163.848 1300.92 164.942L1196.6 324.922C1195.74 326.07 1195.22 327.441 1195.11 328.874C1195 330.307 1195.3 331.741 1195.98 333.006C1196.66 334.272 1197.69 335.317 1198.95 336.016C1200.21 336.715 1201.64 337.039 1203.08 336.951H1269.46C1270.75 336.967 1272.03 336.65 1273.16 336.031C1274.3 335.412 1275.25 334.512 1275.94 333.418L1380.63 173.362C1381.51 172.188 1382.02 170.786 1382.1 169.328C1382.19 167.869 1381.85 166.417 1381.12 165.149C1380.4 163.881 1379.31 162.852 1378.01 162.187C1376.71 161.523 1375.24 161.252 1373.79 161.408Z"></path></svg>
<div style="position: relative; z-index: 1; max-width: 660px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.3cqi, 42px); line-height: 1.24; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance">Make the platform prove itself <span class="k-serif">on your application</span></h2>
<p style="margin: 28px 0 0; max-width: 620px; font-family: var(--font-body); font-size: 16px; line-height: 1.55; color: #F9F9F9">Choose one representative workflow. Build its data model, connect its users, deploy a change and investigate the resulting behavior. Use the evaluation to answer the questions your engineering and security teams actually need resolved.</p>
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; margin-top: 36px; background: #ffffff; color: #171717">Follow Quickstart <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</div>
</div>
</section>
<section id="walkthrough" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; align-items: center; gap: 40px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 340px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(32px, 4.1cqi, 52px); line-height: 1.12; letter-spacing: -0.03em; color: #171717; text-wrap: balance"><span style="display: block">From an application idea</span><span class="k-serif" style="display: block">to an inspectable system.</span></h2>
</div>
<div style="flex: 1.5 1 460px; min-width: 0; display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 220px), 1fr)); gap: 1px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #E3E3EA; overflow: hidden">
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">01</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Create the application.</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Start with supported coding-agent setup or the developer workflow.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">02</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Define its data and behavior.</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Build your model, services and interface in project repositories.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">03</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Put changes into use.</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Push to the configured default branch and follow the deployment job.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">04</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">See what is running.</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Inspect the published interface, service status and supported telemetry.</p>
</div>
</div>
</div>
</section>

<section id="evaluation" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance; text-align: center">Pick the right place to evaluate. <span class="k-serif">Plan the right place to operate.</span></h2>
<div style="display: flex; flex-wrap: wrap; gap: 20px; margin-top: clamp(32px, 5cqi, 64px)">
<article style="flex: 1 1 300px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; align-items: stretch; padding: 36px; border: 1px solid #2B2A32; border-radius: var(--radius-lg); background: #0F1011; overflow: hidden; text-align: center">
<div style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; color: #28FEB4">Managed</div>
<h3 style="margin: 10px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 26px; letter-spacing: -0.02em; line-height: 1.25; color: #ffffff">Kinotic Cloud</h3>
<div class="k-illo" aria-hidden="true" style="position: relative; width: calc(100% + 72px); margin: 20px -36px; aspect-ratio: 364.667 / 280">
<img src="/images/site/kinotic-cloud-illustration.svg" alt="" style="display: block; width: 100%; height: 100%" loading="lazy" decoding="async">
<span class="k-ping is-red" style="left: 39.7%; top: 35.4%; animation-delay: 0s"></span><span class="k-ping" style="left: 62.3%; top: 47.5%; animation-delay: 0.9s"></span><span class="k-ping" style="left: 50.8%; top: 67.9%; animation-delay: 1.8s"></span>
</div>
<p style="margin: auto auto 0; max-width: 280px; font-family: var(--font-body); font-size: 14px; line-height: 1.45; color: #BDC1C9">Start with the managed beta and explore the application model.</p>
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="margin-top: 24px; box-sizing: border-box; display: flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 20px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: var(--brand-green); color: #08090A; border: 1px solid var(--brand-green)">Try Kinotic <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</article>
<article style="flex: 1 1 300px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; align-items: stretch; padding: 36px; border: 1px solid #2B2A32; border-radius: var(--radius-lg); background: #0F1011; overflow: hidden; text-align: center">
<div style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; color: #28FEB4">Local</div>
<h3 style="margin: 10px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 26px; letter-spacing: -0.02em; line-height: 1.25; color: #ffffff">Local Workflow</h3>
<div class="k-illo k-d1" aria-hidden="true" style="position: relative; width: calc(100% + 72px); margin: 20px -36px; aspect-ratio: 364.667 / 280">
<img src="/images/site/local-workflow-illustration.svg" alt="" style="display: block; width: 100%; height: 100%" loading="lazy" decoding="async">
<span class="k-ping" style="left: 28.52%; top: 54.64%; animation-delay: 0s"></span><span class="k-cursor" style="left: 48.6%; top: 52.7%; width: 2%; height: 4.2%"></span>
</div>
<p style="margin: auto auto 0; max-width: 280px; font-family: var(--font-body); font-size: 14px; line-height: 1.45; color: #BDC1C9">Run the platform on a supported machine and work through the quickstart.</p>
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="margin-top: 24px; box-sizing: border-box; display: flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 20px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: transparent; color: #ffffff; border: 1px solid #6B6B73">Explore Documentation</NuxtLink>
</article>
<article style="flex: 1 1 300px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; align-items: stretch; padding: 36px; border: 1px solid #2B2A32; border-radius: var(--radius-lg); background: #0F1011; overflow: hidden; text-align: center">
<div style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; color: #28FEB4">Enterprise</div>
<h3 style="margin: 10px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 26px; letter-spacing: -0.02em; line-height: 1.25; color: #ffffff">Customer-Managed</h3>
<div class="k-illo k-d2" aria-hidden="true" style="position: relative; width: calc(100% + 72px); margin: 20px -36px; aspect-ratio: 364.667 / 280">
<img src="/images/site/customer-managed-illustration.svg" alt="" style="display: block; width: 100%; height: 100%" loading="lazy" decoding="async">
<span class="k-ping is-lg" style="left: 80.62%; top: 16.43%; animation-delay: 0.4s"></span>
</div>
<p style="margin: auto auto 0; max-width: 280px; font-family: var(--font-body); font-size: 14px; line-height: 1.45; color: #BDC1C9">Discuss an intended deployment in your own environment.</p>
<NuxtLink class="k-btn" to="/" style="margin-top: 24px; box-sizing: border-box; display: flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 20px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: transparent; color: #ffffff; border: 1px solid #6B6B73">Discuss Application</NuxtLink>
</article>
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
<summary><span>Is Kinotic an AI coding assistant?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Kinotic works with supported coding agents and provides the application platform they build against. Your code still expresses the business behavior.</p>
</details>
<details class="k-faq">
<summary><span>Can we run Kinotic in our own environment?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Kinotic documents customer-managed Kubernetes and local deployment options. Review prerequisites, supported configurations and any Enterprise licensing requirements for your use case.</p>
</details>
<details class="k-faq">
<summary><span>Will Kinotic make our application production-ready automatically?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Kinotic provides a common operating foundation. Readiness also depends on your application logic, configuration, tests, data handling and operating requirements.</p>
</details>
</div>
</div>
</section>
</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Put the next application</span><span class="k-serif" style="display: block">on a stronger foundation.</span></h2>
<p style="margin: 24px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #AFAFB4; text-wrap: balance">Start with one workflow. See how it builds, deploys and runs on Kinotic.</p>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 16px; margin-top: 36px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Get Started <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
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
.k-site-platform .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-platform .k-soc:hover{opacity:1}
.k-site-platform .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-platform a{color:#EC1F52}
.k-site-platform a:hover{color:#D31346}
.k-site-platform .k-page{container-type:inline-size;container-name:kpage}
.k-site-platform .k-page a:focus-visible,.k-site-platform .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-platform .k-btn{transition:filter .15s ease}
.k-site-platform .k-btn:hover{filter:brightness(1.12)}
.k-site-platform .k-link:hover,.k-site-platform .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-platform .k-card{transition:box-shadow .15s ease}
.k-site-platform .k-ai{transition:background-color .15s ease}
.k-site-platform .k-ai:hover{background:#F3F3F4 !important}
.k-site-platform .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-platform .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-platform .k-ai-tab:hover{background:#F9F9F9}
.k-site-platform .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-platform .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-platform .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-platform .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-platform .k-page section[id]{scroll-margin-top:120px}
.k-site-platform .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-platform .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-platform .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-platform .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-platform .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-platform .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-platform .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-platform .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-platform .k-logo{display:block}
.k-site-platform .k-logo-light{display:none}
.k-site-platform .k-logo-dark{display:block}
.k-site-platform .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-platform .k-nav-link,.k-site-platform .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-platform .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-platform .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-platform .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-platform .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-platform .k-menu.is-open{display:flex}
.k-site-platform .k-menu-links{display:flex;flex-direction:column}
.k-site-platform .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-platform .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-platform .k-dd-chev{transition:transform .15s ease}
.k-site-platform .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-platform .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-platform .k-dd.is-open .k-dd-panel{display:flex}
.k-site-platform .k-mega-col{display:flex;flex-direction:column}
.k-site-platform .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-platform .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-platform .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-platform .k-mega-feat{display:none}
.k-site-platform .k-mega-img{height:170px;border-radius:14px}
.k-site-platform .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-platform .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-platform .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-platform .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-platform .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-platform .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-platform .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-platform .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-platform .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-platform .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-platform .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-platform .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-platform .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-platform .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-platform .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-platform .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-platform .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-platform .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-platform .k-acc-ico{flex:none;color:#28FEB4}
.k-site-platform .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-platform .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-platform .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-platform .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-platform .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-platform .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-platform .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-platform .k-mint{color:#28FEB4}
.k-site-platform .k-red{color:#F84C77}
.k-site-platform .k-dim{color:#8A8A92}
.k-site-platform .k-white{color:#ffffff}
.k-site-platform .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-platform .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-platform .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-platform .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-platform .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-platform .k-in{padding-left:2ch}
.k-site-platform .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-platform .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-platform .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-platform .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-platform .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-platform .k-row:last-child{border-bottom:0}
.k-site-platform .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-platform .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-platform .k-job{display:flex;align-items:center;gap:12px}
.k-site-platform .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-platform .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-platform .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-platform .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-platform .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-platform .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-platform .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-platform .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-platform .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-platform .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-platform .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-platform .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-platform .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-platform .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-platform .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-platform .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-platform .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-platform .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-platform .k-trace{position:relative}
.k-site-platform .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-platform .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-platform .k-trace>div{position:relative;z-index:1}
.k-site-platform .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-platform .k-trace::before,.k-site-platform .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-platform .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-platform .k-ping.is-red{border-color:#EC1F52}
.k-site-platform .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-platform .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-platform .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-platform .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-platform .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-platform .k-code>div,.k-site-platform .k-job,.k-site-platform .k-span,.k-site-platform .k-stat,.k-site-platform .k-table,.k-site-platform .k-ent{animation:k-rise .5s ease both}
.k-site-platform .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-platform .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-platform .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-platform .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-platform .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-platform .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-platform .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-platform .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-platform .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-platform .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-platform .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-platform .k-job:nth-child(1){animation-delay:0ms}
.k-site-platform .k-job:nth-child(2){animation-delay:90ms}
.k-site-platform .k-job:nth-child(3){animation-delay:180ms}
.k-site-platform .k-job:nth-child(4){animation-delay:270ms}
.k-site-platform .k-job:nth-child(5){animation-delay:360ms}
.k-site-platform .k-span:nth-child(1){animation-delay:0ms}
.k-site-platform .k-span:nth-child(2){animation-delay:90ms}
.k-site-platform .k-span:nth-child(3){animation-delay:180ms}
.k-site-platform .k-span:nth-child(4){animation-delay:270ms}
.k-site-platform .k-span:nth-child(5){animation-delay:360ms}
.k-site-platform .k-stat:nth-child(2){animation-delay:100ms}
.k-site-platform .k-table{animation-delay:200ms}
.k-site-platform .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-platform .k-ent:not(.is-on){animation-delay:250ms}
.k-site-platform .k-join{animation:k-flow .9s linear infinite}
.k-site-platform .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-platform .k-live::before,.k-site-platform .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-platform .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-platform .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-platform .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-platform .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-platform .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-platform .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-platform .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-platform .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-platform .k-toggle{display:none}
.k-site-platform .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-platform .k-menu,.k-site-platform .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-platform .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-platform .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-platform .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-platform .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-platform .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-platform .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-platform .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-platform .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-platform .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-platform .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-platform .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-platform .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-platform .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-platform .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-platform .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-platform .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-platform .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-platform .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-platform .k-menu-links .k-mega-over{display:none}}
.k-site-platform .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-platform .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-platform .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-platform .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-platform .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-platform .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-platform .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-platform .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-platform .k-ft-bar b{font-weight:600;color:#171717}
.k-site-platform .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-platform .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-platform .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-platform .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-platform .k-ft-r:first-child{border-top:0}
.k-site-platform .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-platform .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-platform .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-platform .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-platform .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-platform .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-platform .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-platform .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-platform .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-platform .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-platform .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-platform .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-platform .k-ft-mut{color:#71717A}
.k-site-platform .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-platform .k-ft-ic.is-ok{background:#009F68}
.k-site-platform .k-ft-ic.is-bad{background:#EC1F52}
.k-site-platform .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-platform .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-platform .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-platform .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-platform .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-platform .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-platform .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-platform .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-platform .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-platform .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-platform .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-platform .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-platform .k-ft-pop{display:block}}
.k-site-platform .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-platform .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-platform .k-faq>summary::-webkit-details-marker{display:none}
.k-site-platform .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-platform .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-platform .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-platform .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-platform .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-platform .k-pm-side{display:flex}
.k-site-platform .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-platform .k-acc-item{flex:0 0 94px}
.k-site-platform .k-acc-item.is-open{flex:1 1 0}
.k-site-platform .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-platform .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-platform .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-platform .k-acc-body{flex:1;padding:32px}
.k-site-platform .k-acc-media{flex:1;min-height:300px}
.k-site-platform .k-acc-top{flex-direction:column}
.k-site-platform .k-side{display:flex}
.k-site-platform .k-join{display:block}
.k-site-platform .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-platform .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-platform .k-vid-anchor{position:sticky;top:0;z-index:100;height:0}
.k-site-platform .k-vid{position:absolute;top:0;left:0;right:0;height:100vh;height:100dvh;box-sizing:border-box;display:flex;align-items:center;justify-content:center;padding:72px 24px 24px;animation:k-fade .2s ease}
.k-site-platform .k-vid-bg{position:absolute;inset:0;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.8);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:pointer}
.k-site-platform .k-vid-box{position:relative;width:100%;max-width:960px}
.k-site-platform .k-vid-x{position:absolute;top:-52px;right:0;display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid #2B2A32;border-radius:4px;background:#0F1011;color:#ffffff;cursor:pointer}
.k-site-platform .k-vid-frame{position:relative;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:18px;aspect-ratio:16/9;box-sizing:border-box;padding:24px;border:1px solid #2B2A32;border-radius:12px;background:radial-gradient(ellipse 60% 55% at 50% 110%,rgba(236,31,82,.28) 0%,transparent 100%),#0F1011;box-shadow:0 30px 80px rgba(0,0,0,.5);text-align:center}
.k-site-platform .k-vid-play{display:inline-flex;align-items:center;justify-content:center;width:84px;height:84px;border-radius:50%;background:#28FEB4;color:#08090A;text-decoration:none}
.k-site-platform .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-platform .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-platform .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-platform .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-platform .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-platform .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-platform .k-ck-sw.is-on{background:#171717}
.k-site-platform .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-platform .k-ck-sw:focus-visible,.k-site-platform .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-platform .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-platform .k-ck-btn:hover{background:#F4F4F6}
.k-site-platform .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-platform .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-platform .k-ck,.k-site-platform .k-ck-sw,.k-site-platform .k-ck-sw::after{animation:none;transition:none}}
</style>
