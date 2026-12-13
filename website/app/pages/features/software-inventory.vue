<script setup lang="ts">
// Ported from the "Features -Software-inventory" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Software Inventory & Dependency Tracking | Kinotic', description: 'See which libraries and versions are inside the application you run, what uses each package, and when a security advisory changes the risk of a dependency.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-features-software-inventory">
<div class="k-page" :class="ui.slideCls" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<div class="k-tabs" :class="ui.tabsCls">
<button type="button" class="k-tab is-prev" @click="ui.goPrev" aria-label="Previous feature: Deployment Options"><svg viewBox="0 0 16 16" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M13 8H3M7 4L3 8l4 4"></path></svg><span class="k-tab-t">Deployment Options</span></button>
<button type="button" class="k-tab is-next" @click="ui.goNext" aria-label="Next feature: Data &amp; Search"><svg viewBox="0 0 16 16" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 8h10M9 4l4 4-4 4"></path></svg><span class="k-tab-t">Data &amp; Search</span></button>
<NuxtLink class="k-tab-go" :ref="ui.prevRef" to="/features/deployment-options" tabindex="-1" aria-hidden="true"></NuxtLink>
<NuxtLink class="k-tab-go" :ref="ui.nextRef" to="/features/data-and-search" tabindex="-1" aria-hidden="true"></NuxtLink>
</div>
<SiteNav />

<div style="position: relative; isolation: isolate; overflow: hidden; background: radial-gradient(ellipse 46% 36% at 50% 27%, rgba(255,255,255,0.7) 0%, transparent 100%), linear-gradient(180deg, #7FE3C0 0%, #A9EBD6 16%, #D2F2E6 34%, #EAF6F1 50%, #F5F8F7 66%, #F9F9F9 82%)">
<div aria-hidden="true" style="position: absolute; inset: 0; z-index: -1; background: repeating-radial-gradient(circle at 50% 27%, transparent 0, transparent 63px, rgba(8,90,64,0.2) 63px, rgba(8,90,64,0.2) 64px); -webkit-mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%); mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%)"></div>
<div aria-hidden="true" style="position: absolute; inset: 0; z-index: -1; background: repeating-conic-gradient(from 0deg at 50% 27%, rgba(8,90,64,0.14) 0deg, rgba(8,90,64,0.14) 0.25deg, transparent 0.25deg, transparent 30deg); -webkit-mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%); mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%)"></div>
<section id="home" style="position: relative; box-sizing: border-box; min-height: clamp(640px, 68cqi, 920px); display: flex; flex-direction: column; align-items: center; justify-content: center; text-align: center; padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(28px, 4cqi, 56px)) clamp(20px, 5.5cqi, 70px) clamp(56px, 8cqi, 110px)">
<div aria-hidden="true" style="position: relative; display: flex; align-items: center; justify-content: center; width: min(720px, 94%); margin: 0 auto clamp(28px, 4cqi, 48px)"><div style="position: absolute; left: 34%; right: 6%; top: 60%; height: clamp(120px, 16cqi, 210px); background: linear-gradient(180deg, rgba(40,254,180,0.42), rgba(40,254,180,0)); filter: blur(18px); border-radius: 40%"></div><div class="k-hero-wire" style="position: relative; flex: none; flex-direction: column; align-items: flex-end; gap: 12px"><span style="box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap">Chosen packages</span><span style="box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap">Their dependencies</span><span style="box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap">Known advisories</span></div><svg class="k-hero-wire" viewBox="0 0 48 120" width="48" height="120" style="position: relative; flex: none"><path d="M0 18C28 18 20 60 48 60M0 60h48M0 102C28 102 20 60 48 60" stroke="#087A58" stroke-opacity="0.6" stroke-width="1.2" stroke-dasharray="3 4" fill="none" stroke-linecap="round"></path></svg><span class="k-hero-wire" style="position: relative; flex: none; align-items: center; gap: 6px; box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap; border-color: rgba(8,90,64,0.4); font-family: var(--font-mono); font-size: 11px; color: #087A58"><svg viewBox="0 0 16 16" width="11" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round"><path d="M2.500 5L8 2l5.500 3v6L8 14l-5.500-3zM2.500 5L8 8l5.500-3M8 8v6"></path></svg>Project inventory</span><svg class="k-hero-wire" viewBox="0 0 36 12" width="36" height="12" style="position: relative; flex: none"><path d="M0 6h30M26 2l5 4-5 4" stroke="#087A58" stroke-opacity="0.6" stroke-width="1.2" fill="none" stroke-linecap="round" stroke-linejoin="round"></path></svg><div style="position: relative; flex: 0 1 250px; min-width: 0; box-sizing: border-box; border: 8px solid rgba(40,254,180,0.3); border-radius: 20px; background: #ffffff; background-clip: padding-box; box-shadow: 0 24px 60px rgba(8,90,64,0.22); overflow: hidden; text-align: left; font-family: var(--font-body); font-size: 11.5px; line-height: 1.4; color: #171717"><div style="display: flex; align-items: center; justify-content: space-between; gap: 8px; padding: 10px 12px; border-bottom: 1px solid #E5E5E7"><span style="display: flex; align-items: center; gap: 8px; font-family: var(--font-display); font-weight: 600; font-size: 14px"><span style="width: 8px; height: 8px; border-radius: 50%; background: #009F68"></span>booking-api</span><span class="k-ft-chip is-warn">2 to review</span></div><div style="display: flex; justify-content: space-between; gap: 12px; padding: 7px 12px; border-top: 1px solid #F1F1F3; font-family: var(--font-mono); font-size: 11px"><span>packages</span><span style="color: #087A58">142</span></div><div style="display: flex; justify-content: space-between; gap: 12px; padding: 7px 12px; border-top: 1px solid #F1F1F3; font-family: var(--font-mono); font-size: 11px"><span>versions</span><span style="color: #087A58">recorded</span></div><div style="display: flex; justify-content: space-between; gap: 12px; padding: 7px 12px; border-top: 1px solid #F1F1F3; font-family: var(--font-mono); font-size: 11px"><span>advisories</span><span style="color: #B45309">2 known</span></div><div style="display: flex; align-items: center; justify-content: space-between; gap: 6px; padding: 8px 12px; border-top: 1px solid #E5E5E7; background: #FAFAFA; color: #71717A"><span>A starting point for review</span><span></span></div></div></div>
<div style="margin: 0 0 16px; font-family: var(--font-mono); font-size: 14px; letter-spacing: 0.08em; text-transform: uppercase; color: #087A58">Software Inventory &amp; Vulnerability Visibility</div>
<h1 style="margin: 0; max-width: 980px; font-family: var(--font-display); font-weight: 600; font-size: clamp(36px, 4.8cqi, 64px); line-height: 1.04; letter-spacing: -0.03em; color: #171717"><span style="display: block">Know what is inside</span><span class="k-serif" style="display: block">the application you are running.</span></h1>
<p style="margin: 24px 0 0; max-width: 660px; font-family: var(--font-display); font-weight: 400; font-size: clamp(17px, 1.7cqi, 20px); line-height: 1.45; letter-spacing: -0.01em; color: #45444A; text-wrap: pretty">Bring dependency inventory and known vulnerability visibility into the project. Give engineering and security teams a concrete starting point for review.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: center; gap: 12px 16px; margin-top: 40px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 48px; padding: 0 26px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #171717; color: #ffffff">Start the free beta <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<NuxtLink class="k-btn" to="/platform/supply-chain-security" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; min-height: 48px; padding: 0 26px; border: 1px solid #171717; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Explore the documentation</NuxtLink>
</div>
</section>
</div>

<main>
<section id="problem" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(24px, 3cqi, 40px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div class="k-grain" style="box-sizing: border-box; padding: clamp(48px, 8.2cqi, 94px) clamp(20px, 6cqi, 84px) clamp(44px, 7cqi, 82px); border: 1px solid #EEEEF6; border-radius: clamp(20px, 2.8cqi, 32px); background: radial-gradient(ellipse 46% 44% at 82% 108%, rgba(236,31,82,0.5) 0%, transparent 100%), radial-gradient(ellipse 44% 40% at 16% 110%, rgba(40,254,180,0.22) 0%, transparent 100%), #08090A; text-align: center">
<h2 style="margin: 0 auto; max-width: 900px; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.75cqi, 48px); line-height: 1.1; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance"><span style="display: block">A dependency decision outlives</span><span class="k-serif" style="display: block; color: #28FEB4">the day the code was written.</span></h2>
<p style="margin: 32px auto 0; max-width: 650px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #BDC1C9; text-wrap: pretty">An application inherits libraries from the packages a developer chooses and from their dependencies. Questions arrive later: What uses this package? Which version is present? Has an advisory changed the risk? An accessible inventory makes those questions easier to investigate.</p>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 180px), 1fr)); max-width: 858px; margin: clamp(32px, 4cqi, 46px) auto 0; border: 1px solid #45444A; border-radius: 12px; overflow: hidden"><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">01</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">What uses this package?</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">02</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Which version is present?</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">03</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Has an advisory changed the risk?</div></div></div>
</div>
</div>
</section>

<section id="capabilities" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div :ref="ui.ftRef" style="display: flex; flex-direction: column; gap: 24px">
<article class="k-ft" :class="ui.f0">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>booking-tool</span><span>/</span><span>booking-api</span><span>/</span><b>Inventory</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Dependency tree</span><span class="k-ft-chip">142 packages</span></div><div class="k-ft-field"><svg viewBox="0 0 16 16" width="11" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"><circle cx="7" cy="7" r="4.5"></circle><path d="M10.500 10.500L14 14"></path></svg><span>http-router</span><span style="flex: 1 1 0"></span><span>What uses this package?</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Package</span><span class="is-fit">Version</span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 0px"><span class="k-ft-mono">booking-api</span></span><span class="is-fit"><span class="k-ft-mut">project</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 14px"><span class="k-ft-mono">web-framework</span></span><span class="is-fit"><span class="k-ft-mono">3.8.0</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 28px"><span class="k-ft-mono" style="font-weight: 600">http-router</span></span><span class="is-fit"><span class="k-ft-mono">4.2.1</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 42px"><span class="k-ft-mono">path-match</span></span><span class="is-fit"><span class="k-ft-mono">1.0.3</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 14px"><span class="k-ft-mono">date-utils</span></span><span class="is-fit"><span class="k-ft-mono">2.9.0</span></span></div></div><div style="display: flex; flex-wrap: wrap; align-items: center; gap: 6px"><span class="k-ft-chip is-warn">Investigate further</span><span class="k-ft-mut">http-router is inherited, not chosen directly</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">01</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Make the dependency tree inspectable.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Review the project's recorded inventory in application context. Use it to understand what needs further investigation.</p>
</div>
</article>
<article class="k-ft" :class="ui.f1">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>booking-tool</span><span>/</span><span>booking-api</span><span>/</span><b>Advisories</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Known advisories</span><span class="k-ft-chip is-warn">2 to review</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Package</span><span>Present</span><span class="is-fit">Advisory</span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">http-router</span></span><span class="k-ft-mono">4.2.1</span><span class="is-fit"><span class="k-ft-chip is-bad">High</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">date-utils</span></span><span class="k-ft-mono">2.9.0</span><span class="is-fit"><span class="k-ft-chip is-warn">Moderate</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">schema-check</span></span><span class="k-ft-mono">1.14.3</span><span class="is-fit"><span class="k-ft-chip">None known</span></span></div></div></div></div><div class="k-ft-pop"><div class="k-ft-pop-h">Review work</div><div class="k-ft-pop-r"><span class="k-ft-mut">http-router</span><span>Assigned · Luis</span></div><div class="k-ft-pop-r"><span class="k-ft-mut">date-utils</span><span>Unassigned</span></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">02</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Bring advisory information to the project.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Use the documented vulnerability views to identify relevant known issues and direct review work.</p>
</div>
</article>
<article class="k-ft" :class="ui.f2">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>booking-tool</span><span>/</span><span>booking-api</span><span>/</span><span>Inventory</span><span>/</span><b>Export</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Security review pack</span><span class="is-fit"><span class="k-ft-btn">Download SBOM</span></span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Evidence</span><span class="is-fit">Source</span><span class="is-fit">State</span></div><div class="k-ft-r"><span class="is-wide">SBOM</span><span class="is-fit"><span class="k-ft-mut">Kinotic</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Ready</span></span></div><div class="k-ft-r"><span class="is-wide">Architecture</span><span class="is-fit"><span class="k-ft-mut">Your team</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Attached</span></span></div><div class="k-ft-r"><span class="is-wide">Configuration</span><span class="is-fit"><span class="k-ft-mut">Your team</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Attached</span></span></div><div class="k-ft-r"><span class="is-wide">Application testing</span><span class="is-fit"><span class="k-ft-mut">Your team</span></span><span class="is-fit"><span class="k-ft-chip is-warn">Pending</span></span></div></div><div class="k-ft-field"><span>Shared with</span><span style="flex: 1 1 0"></span><span style="color: #171717">Security assessors</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">03</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Support a concrete security conversation.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Share the supported SBOM output with the people assessing the application. Pair it with architecture, configuration and application-testing evidence.</p>
</div>
</article>
<article class="k-ft" :class="ui.f3">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>booking-tool</span><span>/</span><span>booking-api</span><span>/</span><b>Changes</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Dependency change</span><span class="k-ft-chip is-info">Owner: Luis</span></div><div class="k-ft-field"><span><span class="k-ft-mono" style="color: #171717">http-router</span></span><span style="flex: 1 1 0"></span><span style="color: #171717"><span class="k-ft-mono">4.2.1 → 4.2.3</span></span></div><div class="k-ft-tbl"><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Examine affected behavior</span><span class="is-fit"><span class="k-ft-mut">Booking routes</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Make the change</span><span class="is-fit"><span class="k-ft-mono">c91d2ab</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-run"></span></span><span class="is-wide"><b style="font-weight: 600">Verify the result</b></span><span class="is-fit"><span class="k-ft-chip is-info">In progress</span></span></div></div><div style="display: flex; flex-wrap: wrap; align-items: center; gap: 6px"><span class="k-ft-mut">Decided and verified by the team, not applied automatically</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">04</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Keep responsibility with the change.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">When a dependency needs attention, examine the affected application behavior, make the appropriate change and verify the result.</p>
</div>
</article>
</div>
<p style="margin: 20px 0 0; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.04em; color: #6B6B73">Explanatory illustrations, not product screenshots.</p>
</div>
</section>

<section id="walkthrough" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; align-items: center; gap: 40px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 340px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(32px, 4.1cqi, 52px); line-height: 1.12; letter-spacing: -0.03em; color: #171717; text-wrap: balance">How <span class="k-serif">it works</span></h2>
</div>
<div style="flex: 1.5 1 460px; min-width: 0; display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 168px), 1fr)); gap: 1px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #E3E3EA; overflow: hidden">
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">01</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Build the inventory</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">The current project workflow builds its inventory from the Bun lockfile and maintains it as dependencies change.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">02</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Provide the views</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">The project provides an SBOM download and known-advisory views.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">03</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Keep scopes apart</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">The platform's own image-scanning controls are documented separately; those controls should not be represented as identical customer-application release gates.</p>
</div>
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
<summary><span>Does an SBOM mean the application is secure?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>No. It provides an inventory. Security assessment also examines design, configuration, code, access and behavior.</p>
</details>
<details class="k-faq">
<summary><span>Does every vulnerability automatically block a customer-app deployment?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Do not assume that. The documented project inventory step occurs after runtime/interface deployment, and the platform image release gate has a different scope.</p>
</details>
<details class="k-faq">
<summary><span>Will this find every security issue?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>No. Known dependency advisories are one evidence source. Business-logic flaws, misconfiguration and other issues require different reviews and tests.</p>
</details>
</div>
</div>
</section>

<section id="next-feature" :ref="ui.nxRef" style="background: #F9F9F9">
<nav aria-label="More platform features" style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div style="display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 28px 10px 0; border-top: 1px solid #E3E3EA; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.08em; text-transform: uppercase; color: #6B6B73"><span>Keep exploring the platform</span><span>Feature 09 of 09</span></div>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 300px), 1fr)); gap: 16px; margin-top: 20px">
<NuxtLink class="k-nx" @click="ui.markPrev" to="/features/deployment-options"><span class="k-nx-k"><svg viewBox="0 0 24 12" width="22" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M23 6H3M7 2L2 6l5 4"></path></svg>Previous feature</span><span class="k-nx-t">Deployment Options</span></NuxtLink>
<NuxtLink class="k-nx is-next" @click="ui.markNext" to="/features/data-and-search"><span class="k-nx-k">Next feature<svg viewBox="0 0 24 12" width="22" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M1 6h20M17 2l5 4-5 4"></path></svg></span><span class="k-nx-t">Data &amp; Search</span></NuxtLink>
</div>
</nav>
</section>

</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Bring evidence</span><span class="k-serif" style="display: block">to the next security review.</span></h2>
<p style="margin: 24px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #AFAFB4; text-wrap: balance">Inspect a representative project's inventory and trace one dependency question through to a decision.</p>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 16px; margin-top: 36px">
<NuxtLink class="k-btn" to="/" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Talk to Kinotic <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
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
.k-site-features-software-inventory .k-tabs{display:none}
.k-site-features-software-inventory .k-tab{position:absolute;top:0;transform:translateY(-50%);display:flex;flex-direction:column;align-items:center;gap:14px;box-sizing:border-box;width:44px;padding:18px 0;border:1px solid #E3E3EA;background:#ffffff;color:#171717;cursor:pointer;box-shadow:0 10px 28px rgba(8,9,10,.14);transition:width .18s ease,box-shadow .18s ease}
.k-site-features-software-inventory .k-tab:hover{width:54px;box-shadow:0 12px 34px rgba(8,9,10,.22)}
.k-site-features-software-inventory .k-tab.is-prev{left:0;border-left:0;border-radius:0 12px 12px 0}
.k-site-features-software-inventory .k-tab.is-next{right:0;border-right:0;border-radius:12px 0 0 12px;border-color:#2B2A32;background:#0F1011;color:#ffffff}
.k-site-features-software-inventory .k-tab.is-next svg{color:#28FEB4}
.k-site-features-software-inventory .k-tab-t{writing-mode:vertical-rl;max-height:210px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-family:var(--font-mono);font-size:11px;letter-spacing:.08em;text-transform:uppercase}
.k-site-features-software-inventory .k-tab.is-prev .k-tab-t{transform:rotate(180deg)}
.k-site-features-software-inventory .k-tab-go{position:absolute;width:0;height:0;overflow:hidden}
@container kpage (min-width: 981px){.k-site-features-software-inventory .k-tabs{display:block;position:sticky;top:50vh;z-index:50;height:0;transition:opacity .25s ease,visibility .25s ease}
.k-site-features-software-inventory .k-tabs.is-off{opacity:0;visibility:hidden;pointer-events:none}}
.k-site-features-software-inventory .k-page.is-out-next,.k-site-features-software-inventory .k-page.is-out-prev{transition:transform .34s cubic-bezier(.5,0,.8,.2),opacity .34s ease}
.k-site-features-software-inventory .k-page.is-out-next{transform:translateX(-100%);opacity:.3}
.k-site-features-software-inventory .k-page.is-out-prev{transform:translateX(100%);opacity:.3}
.k-site-features-software-inventory .k-page.is-in-next{animation:k-in-next .46s cubic-bezier(.16,.84,.3,1) both}
.k-site-features-software-inventory .k-page.is-in-prev{animation:k-in-prev .46s cubic-bezier(.16,.84,.3,1) both}
@keyframes k-in-next{from{transform:translateX(100%)}to{transform:none}}
@keyframes k-in-prev{from{transform:translateX(-100%)}to{transform:none}}
@media (prefers-reduced-motion: reduce){.k-site-features-software-inventory .k-page.is-out-next,.k-site-features-software-inventory .k-page.is-out-prev{transition:none;transform:none;opacity:1}
.k-site-features-software-inventory .k-page.is-in-next,.k-site-features-software-inventory .k-page.is-in-prev{animation:none}}
.k-site-features-software-inventory .k-nx{display:flex;flex-direction:column;gap:12px;box-sizing:border-box;min-width:0;padding:clamp(22px,3cqi,34px);border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff;color:#171717;text-decoration:none;transition:border-color .15s ease,box-shadow .15s ease,transform .15s ease}
.k-site-features-software-inventory .k-nx:hover{border-color:#009F68;box-shadow:var(--shadow-md);color:#171717}
.k-site-features-software-inventory .k-nx.is-next{align-items:flex-end;text-align:right;border-color:#2B2A32;background:#0F1011;color:#ffffff}
.k-site-features-software-inventory .k-nx.is-next:hover{border-color:#28FEB4;color:#ffffff}
.k-site-features-software-inventory .k-nx-k{display:inline-flex;align-items:center;gap:8px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#6B6B73}
.k-site-features-software-inventory .k-nx.is-next .k-nx-k{color:#28FEB4}
.k-site-features-software-inventory .k-nx-t{font-family:var(--font-display);font-weight:600;font-size:clamp(22px,2.7cqi,34px);line-height:1.12;letter-spacing:-.025em;text-wrap:balance}
.k-site-features-software-inventory .k-hero-wire{display:none}
@container kpage (min-width: 760px){.k-site-features-software-inventory .k-hero-wire{display:flex}}
.k-site-features-software-inventory .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-features-software-inventory .k-soc:hover{opacity:1}
.k-site-features-software-inventory .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-features-software-inventory a{color:#EC1F52}
.k-site-features-software-inventory a:hover{color:#D31346}
.k-site-features-software-inventory .k-page{container-type:inline-size;container-name:kpage}
.k-site-features-software-inventory .k-page a:focus-visible,.k-site-features-software-inventory .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-features-software-inventory .k-btn{transition:filter .15s ease}
.k-site-features-software-inventory .k-btn:hover{filter:brightness(1.12)}
.k-site-features-software-inventory .k-link:hover,.k-site-features-software-inventory .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-features-software-inventory .k-card{transition:box-shadow .15s ease}
.k-site-features-software-inventory .k-ai{transition:background-color .15s ease}
.k-site-features-software-inventory .k-ai:hover{background:#F3F3F4 !important}
.k-site-features-software-inventory .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-features-software-inventory .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-features-software-inventory .k-ai-tab:hover{background:#F9F9F9}
.k-site-features-software-inventory .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-features-software-inventory .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-features-software-inventory .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-features-software-inventory .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-features-software-inventory .k-page section[id]{scroll-margin-top:120px}
.k-site-features-software-inventory .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-features-software-inventory .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-features-software-inventory .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-features-software-inventory .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-features-software-inventory .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-features-software-inventory .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-features-software-inventory .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-features-software-inventory .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-features-software-inventory .k-logo{display:block}
.k-site-features-software-inventory .k-logo-light{display:none}
.k-site-features-software-inventory .k-logo-dark{display:block}
.k-site-features-software-inventory .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-features-software-inventory .k-nav-link,.k-site-features-software-inventory .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-features-software-inventory .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-features-software-inventory .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-features-software-inventory .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-features-software-inventory .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-features-software-inventory .k-menu.is-open{display:flex}
.k-site-features-software-inventory .k-menu-links{display:flex;flex-direction:column}
.k-site-features-software-inventory .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-features-software-inventory .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-features-software-inventory .k-dd-chev{transition:transform .15s ease}
.k-site-features-software-inventory .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-features-software-inventory .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-features-software-inventory .k-dd.is-open .k-dd-panel{display:flex}
.k-site-features-software-inventory .k-mega-col{display:flex;flex-direction:column}
.k-site-features-software-inventory .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-features-software-inventory .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-features-software-inventory .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-features-software-inventory .k-mega-feat{display:none}
.k-site-features-software-inventory .k-mega-img{height:170px;border-radius:14px}
.k-site-features-software-inventory .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-features-software-inventory .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-features-software-inventory .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-features-software-inventory .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-features-software-inventory .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-features-software-inventory .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-features-software-inventory .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-features-software-inventory .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-features-software-inventory .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-features-software-inventory .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-features-software-inventory .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-features-software-inventory .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-features-software-inventory .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-features-software-inventory .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-features-software-inventory .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-features-software-inventory .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-features-software-inventory .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-features-software-inventory .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-features-software-inventory .k-acc-ico{flex:none;color:#28FEB4}
.k-site-features-software-inventory .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-features-software-inventory .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-features-software-inventory .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-features-software-inventory .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-features-software-inventory .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-features-software-inventory .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-features-software-inventory .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-features-software-inventory .k-mint{color:#28FEB4}
.k-site-features-software-inventory .k-red{color:#F84C77}
.k-site-features-software-inventory .k-dim{color:#8A8A92}
.k-site-features-software-inventory .k-white{color:#ffffff}
.k-site-features-software-inventory .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-features-software-inventory .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-features-software-inventory .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-features-software-inventory .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-features-software-inventory .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-features-software-inventory .k-in{padding-left:2ch}
.k-site-features-software-inventory .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-features-software-inventory .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-features-software-inventory .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-features-software-inventory .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-features-software-inventory .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-features-software-inventory .k-row:last-child{border-bottom:0}
.k-site-features-software-inventory .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-features-software-inventory .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-features-software-inventory .k-job{display:flex;align-items:center;gap:12px}
.k-site-features-software-inventory .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-features-software-inventory .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-features-software-inventory .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-features-software-inventory .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-features-software-inventory .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-features-software-inventory .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-features-software-inventory .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-features-software-inventory .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-features-software-inventory .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-features-software-inventory .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-features-software-inventory .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-features-software-inventory .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-features-software-inventory .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-features-software-inventory .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-features-software-inventory .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-features-software-inventory .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-features-software-inventory .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-features-software-inventory .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-features-software-inventory .k-trace{position:relative}
.k-site-features-software-inventory .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-features-software-inventory .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-features-software-inventory .k-trace>div{position:relative;z-index:1}
.k-site-features-software-inventory .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-features-software-inventory .k-trace::before,.k-site-features-software-inventory .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-features-software-inventory .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-features-software-inventory .k-ping.is-red{border-color:#EC1F52}
.k-site-features-software-inventory .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-features-software-inventory .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-features-software-inventory .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-features-software-inventory .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-features-software-inventory .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-features-software-inventory .k-code>div,.k-site-features-software-inventory .k-job,.k-site-features-software-inventory .k-span,.k-site-features-software-inventory .k-stat,.k-site-features-software-inventory .k-table,.k-site-features-software-inventory .k-ent{animation:k-rise .5s ease both}
.k-site-features-software-inventory .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-features-software-inventory .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-features-software-inventory .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-features-software-inventory .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-features-software-inventory .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-features-software-inventory .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-features-software-inventory .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-features-software-inventory .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-features-software-inventory .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-features-software-inventory .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-features-software-inventory .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-features-software-inventory .k-job:nth-child(1){animation-delay:0ms}
.k-site-features-software-inventory .k-job:nth-child(2){animation-delay:90ms}
.k-site-features-software-inventory .k-job:nth-child(3){animation-delay:180ms}
.k-site-features-software-inventory .k-job:nth-child(4){animation-delay:270ms}
.k-site-features-software-inventory .k-job:nth-child(5){animation-delay:360ms}
.k-site-features-software-inventory .k-span:nth-child(1){animation-delay:0ms}
.k-site-features-software-inventory .k-span:nth-child(2){animation-delay:90ms}
.k-site-features-software-inventory .k-span:nth-child(3){animation-delay:180ms}
.k-site-features-software-inventory .k-span:nth-child(4){animation-delay:270ms}
.k-site-features-software-inventory .k-span:nth-child(5){animation-delay:360ms}
.k-site-features-software-inventory .k-stat:nth-child(2){animation-delay:100ms}
.k-site-features-software-inventory .k-table{animation-delay:200ms}
.k-site-features-software-inventory .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-features-software-inventory .k-ent:not(.is-on){animation-delay:250ms}
.k-site-features-software-inventory .k-join{animation:k-flow .9s linear infinite}
.k-site-features-software-inventory .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-features-software-inventory .k-live::before,.k-site-features-software-inventory .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-features-software-inventory .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-features-software-inventory .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-features-software-inventory .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-features-software-inventory .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-features-software-inventory .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-features-software-inventory .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-features-software-inventory .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-features-software-inventory .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-features-software-inventory .k-toggle{display:none}
.k-site-features-software-inventory .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-features-software-inventory .k-menu,.k-site-features-software-inventory .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-features-software-inventory .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-features-software-inventory .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-features-software-inventory .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-features-software-inventory .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-features-software-inventory .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-features-software-inventory .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-features-software-inventory .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-features-software-inventory .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-features-software-inventory .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-features-software-inventory .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-features-software-inventory .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-features-software-inventory .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-features-software-inventory .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-features-software-inventory .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-features-software-inventory .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-features-software-inventory .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-features-software-inventory .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-features-software-inventory .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-features-software-inventory .k-menu-links .k-mega-over{display:none}}
.k-site-features-software-inventory .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-features-software-inventory .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-features-software-inventory .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-features-software-inventory .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-features-software-inventory .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-features-software-inventory .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-features-software-inventory .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-features-software-inventory .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-features-software-inventory .k-ft-bar b{font-weight:600;color:#171717}
.k-site-features-software-inventory .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-features-software-inventory .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-features-software-inventory .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-features-software-inventory .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-features-software-inventory .k-ft-r:first-child{border-top:0}
.k-site-features-software-inventory .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-features-software-inventory .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-features-software-inventory .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-features-software-inventory .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-features-software-inventory .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-features-software-inventory .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-features-software-inventory .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-features-software-inventory .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-features-software-inventory .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-features-software-inventory .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-features-software-inventory .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-features-software-inventory .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-features-software-inventory .k-ft-mut{color:#71717A}
.k-site-features-software-inventory .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-features-software-inventory .k-ft-ic.is-ok{background:#009F68}
.k-site-features-software-inventory .k-ft-ic.is-bad{background:#EC1F52}
.k-site-features-software-inventory .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-features-software-inventory .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-features-software-inventory .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-features-software-inventory .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-features-software-inventory .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-features-software-inventory .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-features-software-inventory .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-features-software-inventory .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-features-software-inventory .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-features-software-inventory .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-features-software-inventory .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-features-software-inventory .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-features-software-inventory .k-ft-pop{display:block}}
.k-site-features-software-inventory .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-features-software-inventory .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-features-software-inventory .k-faq>summary::-webkit-details-marker{display:none}
.k-site-features-software-inventory .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-features-software-inventory .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-features-software-inventory .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-features-software-inventory .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-features-software-inventory .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-features-software-inventory .k-pm-side{display:flex}
.k-site-features-software-inventory .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-features-software-inventory .k-acc-item{flex:0 0 94px}
.k-site-features-software-inventory .k-acc-item.is-open{flex:1 1 0}
.k-site-features-software-inventory .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-features-software-inventory .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-features-software-inventory .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-features-software-inventory .k-acc-body{flex:1;padding:32px}
.k-site-features-software-inventory .k-acc-media{flex:1;min-height:300px}
.k-site-features-software-inventory .k-acc-top{flex-direction:column}
.k-site-features-software-inventory .k-side{display:flex}
.k-site-features-software-inventory .k-join{display:block}
.k-site-features-software-inventory .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-features-software-inventory .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-features-software-inventory .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-features-software-inventory .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-features-software-inventory .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-features-software-inventory .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-features-software-inventory .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-features-software-inventory .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-features-software-inventory .k-ck-sw.is-on{background:#171717}
.k-site-features-software-inventory .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-features-software-inventory .k-ck-sw:focus-visible,.k-site-features-software-inventory .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-features-software-inventory .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-features-software-inventory .k-ck-btn:hover{background:#F4F4F6}
.k-site-features-software-inventory .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-features-software-inventory .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-features-software-inventory .k-ck,.k-site-features-software-inventory .k-ck-sw,.k-site-features-software-inventory .k-ck-sw::after{animation:none;transition:none}}
</style>
