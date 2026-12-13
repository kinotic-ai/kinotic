<script setup lang="ts">
// Ported from the "Features - Identity-and-tenant-boundaries" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Identity & Tenant Boundaries | Kinotic', description: 'Keep the caller—customer, staff, integration or administrator—attached to every record and service call, so access decisions hold across every layer of the app.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-features-identity-and-tenant-boundaries">
<div class="k-page" :class="ui.slideCls" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<div class="k-tabs" :class="ui.tabsCls">
<button type="button" class="k-tab is-prev" @click="ui.goPrev" aria-label="Previous feature: Services &amp; APIs"><svg viewBox="0 0 16 16" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M13 8H3M7 4L3 8l4 4"></path></svg><span class="k-tab-t">Services &amp; APIs</span></button>
<button type="button" class="k-tab is-next" @click="ui.goNext" aria-label="Next feature: Push-to-Deploy"><svg viewBox="0 0 16 16" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 8h10M9 4l4 4-4 4"></path></svg><span class="k-tab-t">Push-to-Deploy</span></button>
<NuxtLink class="k-tab-go" :ref="ui.prevRef" to="/features/services-and-apis" tabindex="-1" aria-hidden="true"></NuxtLink>
<NuxtLink class="k-tab-go" :ref="ui.nextRef" to="/features/push-to-deploy" tabindex="-1" aria-hidden="true"></NuxtLink>
</div>
<SiteNav />

<div style="position: relative; isolation: isolate; overflow: hidden; background: radial-gradient(ellipse 46% 36% at 50% 27%, rgba(255,255,255,0.7) 0%, transparent 100%), linear-gradient(180deg, #7FE3C0 0%, #A9EBD6 16%, #D2F2E6 34%, #EAF6F1 50%, #F5F8F7 66%, #F9F9F9 82%)">
<div aria-hidden="true" style="position: absolute; inset: 0; z-index: -1; background: repeating-radial-gradient(circle at 50% 27%, transparent 0, transparent 63px, rgba(8,90,64,0.2) 63px, rgba(8,90,64,0.2) 64px); -webkit-mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%); mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%)"></div>
<div aria-hidden="true" style="position: absolute; inset: 0; z-index: -1; background: repeating-conic-gradient(from 0deg at 50% 27%, rgba(8,90,64,0.14) 0deg, rgba(8,90,64,0.14) 0.25deg, transparent 0.25deg, transparent 30deg); -webkit-mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%); mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%)"></div>
<section id="home" style="position: relative; box-sizing: border-box; min-height: clamp(640px, 68cqi, 920px); display: flex; flex-direction: column; align-items: center; justify-content: center; text-align: center; padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(28px, 4cqi, 56px)) clamp(20px, 5.5cqi, 70px) clamp(56px, 8cqi, 110px)">
<div aria-hidden="true" style="position: relative; display: flex; align-items: center; justify-content: center; width: min(720px, 94%); margin: 0 auto clamp(28px, 4cqi, 48px)"><div style="position: absolute; left: 34%; right: 6%; top: 60%; height: clamp(120px, 16cqi, 210px); background: linear-gradient(180deg, rgba(40,254,180,0.42), rgba(40,254,180,0)); filter: blur(18px); border-radius: 40%"></div><div class="k-hero-wire" style="position: relative; flex: none; flex-direction: column; align-items: flex-end; gap: 12px"><span style="box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap">Person</span><span style="box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap">Machine</span><span style="box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap">Delegated client</span></div><svg class="k-hero-wire" viewBox="0 0 48 120" width="48" height="120" style="position: relative; flex: none"><path d="M0 18C28 18 20 60 48 60M0 60h48M0 102C28 102 20 60 48 60" stroke="#087A58" stroke-opacity="0.6" stroke-width="1.2" stroke-dasharray="3 4" fill="none" stroke-linecap="round"></path></svg><span class="k-hero-wire" style="position: relative; flex: none; align-items: center; gap: 6px; box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap; border-color: rgba(8,90,64,0.4); font-family: var(--font-mono); font-size: 11px; color: #087A58"><svg viewBox="0 0 16 16" width="11" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="5.500" cy="10.500" r="3"></circle><path d="M7.700 8.300L13.500 2.500M11 5l2 2"></path></svg>Sign-in</span><svg class="k-hero-wire" viewBox="0 0 36 12" width="36" height="12" style="position: relative; flex: none"><path d="M0 6h30M26 2l5 4-5 4" stroke="#087A58" stroke-opacity="0.6" stroke-width="1.2" fill="none" stroke-linecap="round" stroke-linejoin="round"></path></svg><div style="position: relative; flex: 0 1 290px; min-width: 0; box-sizing: border-box; border: 8px solid rgba(40,254,180,0.3); border-radius: 20px; background: #ffffff; background-clip: padding-box; box-shadow: 0 24px 60px rgba(8,90,64,0.22); overflow: hidden; text-align: left; font-family: var(--font-body); font-size: 11.5px; line-height: 1.4; color: #171717"><div style="display: flex; align-items: center; justify-content: space-between; gap: 8px; padding: 10px 12px; border-bottom: 1px solid #E5E5E7"><span style="display: flex; align-items: center; gap: 8px; font-family: var(--font-display); font-weight: 600; font-size: 14px"><span style="width: 8px; height: 8px; border-radius: 50%; background: #009F68"></span>Participant</span><span class="k-ft-chip is-ok">Signed in</span></div><div style="display: flex; justify-content: space-between; gap: 12px; padding: 7px 12px; border-top: 1px solid #F1F1F3; font-family: var(--font-mono); font-size: 11px"><span>who</span><span style="color: #087A58">dana@northwind</span></div><div style="display: flex; justify-content: space-between; gap: 12px; padding: 7px 12px; border-top: 1px solid #F1F1F3; font-family: var(--font-mono); font-size: 11px"><span>application</span><span style="color: #087A58">booking-tool</span></div><div style="display: flex; justify-content: space-between; gap: 12px; padding: 7px 12px; border-top: 1px solid #F1F1F3; font-family: var(--font-mono); font-size: 11px"><span>tenant</span><span style="color: #087A58">Northwind</span></div><div style="display: flex; align-items: center; justify-content: space-between; gap: 6px; padding: 8px 12px; border-top: 1px solid #E5E5E7; background: #FAFAFA; color: #71717A"><span>Access checked in this context</span><span></span></div></div></div>
<div style="margin: 0 0 16px; font-family: var(--font-mono); font-size: 14px; letter-spacing: 0.08em; text-transform: uppercase; color: #087A58">Identity &amp; Tenant Boundaries</div>
<h1 style="margin: 0; max-width: 980px; font-family: var(--font-display); font-weight: 600; font-size: clamp(36px, 4.8cqi, 64px); line-height: 1.04; letter-spacing: -0.03em; color: #171717"><span style="display: block">Keep identity connected</span><span class="k-serif" style="display: block">to the application it belongs to.</span></h1>
<p style="margin: 24px 0 0; max-width: 660px; font-family: var(--font-display); font-weight: 400; font-size: clamp(17px, 1.7cqi, 20px); line-height: 1.45; letter-spacing: -0.01em; color: #45444A; text-wrap: pretty">Know who is connecting and which application and tenant context they act within. Kinotic brings sign-in and documented access boundaries into the platform foundation.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: center; gap: 12px 16px; margin-top: 40px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 48px; padding: 0 26px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #171717; color: #ffffff">Start the free beta <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<NuxtLink class="k-btn" to="/platform/architecture" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; min-height: 48px; padding: 0 26px; border: 1px solid #171717; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Explore the architecture</NuxtLink>
</div>
</section>
</div>

<main>
<section id="problem" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(24px, 3cqi, 40px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div class="k-grain" style="box-sizing: border-box; padding: clamp(48px, 8.2cqi, 94px) clamp(20px, 6cqi, 84px) clamp(44px, 7cqi, 82px); border: 1px solid #EEEEF6; border-radius: clamp(20px, 2.8cqi, 32px); background: radial-gradient(ellipse 46% 44% at 82% 108%, rgba(236,31,82,0.5) 0%, transparent 100%), radial-gradient(ellipse 44% 40% at 16% 110%, rgba(40,254,180,0.22) 0%, transparent 100%), #08090A; text-align: center">
<h2 style="margin: 0 auto; max-width: 900px; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.75cqi, 48px); line-height: 1.1; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance"><span style="display: block">A successful login is only</span><span class="k-serif" style="display: block; color: #28FEB4">the start of the access decision.</span></h2>
<p style="margin: 32px auto 0; max-width: 650px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #BDC1C9; text-wrap: pretty">Applications must distinguish customers, staff, integrations and administrators. That context matters when someone opens a record or calls a service. If it disappears between layers, the team has to reconstruct it—and test it—again.</p>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 180px), 1fr)); max-width: 858px; margin: clamp(32px, 4cqi, 46px) auto 0; border: 1px solid #45444A; border-radius: 12px; overflow: hidden"><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">01</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Customers</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">02</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Staff</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">03</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Integrations</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">04</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Administrators</div></div></div>
</div>
</div>
</section>

<section id="capabilities" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div :ref="ui.ftRef" style="display: flex; flex-direction: column; gap: 24px">
<article class="k-ft" :class="ui.f0">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>acme</span><span>/</span><span>Access</span><span>/</span><b>Authentication providers</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Sign-in providers</span><span class="is-fit"><span class="k-ft-btn">Add provider</span></span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Provider</span><span>Used by</span><span class="is-fit">Status</span></div><div class="k-ft-r"><span class="is-wide">Google</span><span class="k-ft-mut">Applications</span><span class="is-fit"><span class="k-ft-chip is-ok">Included</span></span></div><div class="k-ft-r"><span class="is-wide">Okta <span class="k-ft-mut">· your registration</span></span><span class="k-ft-mut">Organization</span><span class="is-fit"><span class="k-ft-chip is-warn">Enterprise</span></span></div><div class="k-ft-r"><span class="is-wide">Microsoft Entra ID <span class="k-ft-mut">· your registration</span></span><span class="k-ft-mut">Organization</span><span class="is-fit"><span class="k-ft-chip is-warn">Enterprise</span></span></div></div><div class="k-ft-field"><span>Enterprise requirements</span><span style="flex: 1 1 0"></span><span style="color: #171717">Review before enabling</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">01</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Connect supported identity providers.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Use the sign-in options appropriate to your organization and applications. Review Enterprise requirements when using your organization's own Okta or Microsoft Entra ID registration.</p>
</div>
</article>
<article class="k-ft" :class="ui.f1">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>acme</span><span>/</span><span>booking-tool</span><span>/</span><b>Access</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Service access by zone</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Participant</span><span>Zone</span><span class="is-fit">BookingService</span></div><div class="k-ft-r"><span class="is-wide">dana@northwind</span><span class="k-ft-mono">booking-tool</span><span class="is-fit"><span class="k-ft-chip is-ok">In scope</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">billing-sync</span></span><span class="k-ft-mono">booking-tool</span><span class="is-fit"><span class="k-ft-chip is-ok">In scope</span></span></div><div class="k-ft-r"><span class="is-wide">lee@acme</span><span class="k-ft-mono">inventory-tool</span><span class="is-fit"><span class="k-ft-chip is-bad">Out of scope</span></span></div></div><div class="k-ft-field"><span>Scope</span><span style="flex: 1 1 0"></span><span style="color: #171717">Participant + zone</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">02</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Preserve application context.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Kinotic's participant and zone model ties service access to a defined scope. Use that structure as a foundation for application design.</p>
</div>
</article>
<article class="k-ft" :class="ui.f2">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>booking-tool</span><span>/</span><span>Entities</span><span>/</span><b>Tenancy</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Tenancy by entity</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Entity</span><span class="is-fit">Configuration</span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">Booking</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Shared tenancy</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">Customer</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Shared tenancy</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">HolidayCalendar</span></span><span class="is-fit"><span class="k-ft-chip">No tenancy · shared dataset</span></span></div></div><div class="k-ft-pop-h" style="margin: 2px 0 -2px">Tenant-scoped read of Booking</div><div class="k-ft-tbl"><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Northwind → Northwind records</span><span class="is-fit"><span class="k-ft-chip is-ok">Permitted</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-bad"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round"><path d="M2.5 2.5l5 5M7.5 2.5l-5 5"></path></svg></span></span><span class="is-wide">Northwind → Globex records</span><span class="is-fit"><span class="k-ft-chip is-bad">Denied</span></span></div></div></div></div><div class="k-ft-pop"><div class="k-ft-pop-h">Cross-tenant export</div><div class="k-ft-pop-r"><span class="k-ft-mut">Path</span><span>Privileged workflow</span></div><div class="k-ft-pop-r"><span class="k-ft-mut">Run by</span><span>Administrator</span></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">03</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Separate tenant data deliberately.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Configure shared tenant entities and use the tenant-scoped repository path. Build administrative cross-tenant operations as explicit privileged workflows.</p>
</div>
</article>
<article class="k-ft" :class="ui.f3">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>acme</span><span>/</span><span>Access</span><span>/</span><b>Participants</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Participants</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Participant</span><span class="is-fit">Identity path</span><span>Tenant</span></div><div class="k-ft-r"><span class="is-wide">Dana Whitfield</span><span class="is-fit"><span class="k-ft-chip">Human</span></span><span>Northwind</span></div><div class="k-ft-r"><span class="is-wide">Luis Ortega</span><span class="is-fit"><span class="k-ft-chip">Human</span></span><span>Globex</span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">billing-sync</span></span><span class="is-fit"><span class="k-ft-chip is-info">Machine</span></span><span>Northwind</span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">support-console</span></span><span class="is-fit"><span class="k-ft-chip is-warn">Delegated client</span></span><span>Acting for Dana</span></div></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">04</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Distinguish people from automated processes.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Use the documented human, machine and delegated-client identity paths instead of treating every actor as the same kind of login.</p>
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
<div style="flex: 1.5 1 460px; min-width: 0; display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 220px), 1fr)); gap: 1px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #E3E3EA; overflow: hidden">
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">01</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Authenticate</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Authentication establishes a participant.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">02</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Constrain</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Gateway and zone checks constrain the service surface.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">03</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Scope data</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Appropriately configured persistence uses tenant context for ordinary data access.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">04</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Verify the rules</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Business-specific authorization rules remain a design and verification responsibility.</p>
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
<summary><span>Does Kinotic support SSO?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>The docs cover supported OIDC providers. Your organization's own Okta and Entra ID integrations are Enterprise capabilities; verify the intended scope and terms.</p>
</details>
<details class="k-faq">
<summary><span>Is every entity tenant-isolated automatically?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>No. The entity must use the supported shared-tenancy configuration. An entity configured without tenancy is a shared dataset.</p>
</details>
<details class="k-faq">
<summary><span>Does the platform replace our access review?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>No. Define and test the actual actions each participant should be able to perform, including administrative paths.</p>
</details>
</div>
</div>
</section>

<section id="next-feature" :ref="ui.nxRef" style="background: #F9F9F9">
<nav aria-label="More platform features" style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div style="display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 28px 10px 0; border-top: 1px solid #E3E3EA; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.08em; text-transform: uppercase; color: #6B6B73"><span>Keep exploring the platform</span><span>Feature 03 of 09</span></div>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 300px), 1fr)); gap: 16px; margin-top: 20px">
<NuxtLink class="k-nx" @click="ui.markPrev" to="/features/services-and-apis"><span class="k-nx-k"><svg viewBox="0 0 24 12" width="22" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M23 6H3M7 2L2 6l5 4"></path></svg>Previous feature</span><span class="k-nx-t">Services &amp; APIs</span></NuxtLink>
<NuxtLink class="k-nx is-next" @click="ui.markNext" to="/features/push-to-deploy"><span class="k-nx-k">Next feature<svg viewBox="0 0 24 12" width="22" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M1 6h20M17 2l5 4-5 4"></path></svg></span><span class="k-nx-t">Push-to-Deploy</span></NuxtLink>
</div>
</nav>
</section>

</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Test the boundary</span><span class="k-serif" style="display: block">before you trust the workflow.</span></h2>
<p style="margin: 24px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #AFAFB4; text-wrap: balance">Use a representative application to verify the permitted path and the denied path.</p>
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
.k-site-features-identity-and-tenant-boundaries .k-tabs{display:none}
.k-site-features-identity-and-tenant-boundaries .k-tab{position:absolute;top:0;transform:translateY(-50%);display:flex;flex-direction:column;align-items:center;gap:14px;box-sizing:border-box;width:44px;padding:18px 0;border:1px solid #E3E3EA;background:#ffffff;color:#171717;cursor:pointer;box-shadow:0 10px 28px rgba(8,9,10,.14);transition:width .18s ease,box-shadow .18s ease}
.k-site-features-identity-and-tenant-boundaries .k-tab:hover{width:54px;box-shadow:0 12px 34px rgba(8,9,10,.22)}
.k-site-features-identity-and-tenant-boundaries .k-tab.is-prev{left:0;border-left:0;border-radius:0 12px 12px 0}
.k-site-features-identity-and-tenant-boundaries .k-tab.is-next{right:0;border-right:0;border-radius:12px 0 0 12px;border-color:#2B2A32;background:#0F1011;color:#ffffff}
.k-site-features-identity-and-tenant-boundaries .k-tab.is-next svg{color:#28FEB4}
.k-site-features-identity-and-tenant-boundaries .k-tab-t{writing-mode:vertical-rl;max-height:210px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-family:var(--font-mono);font-size:11px;letter-spacing:.08em;text-transform:uppercase}
.k-site-features-identity-and-tenant-boundaries .k-tab.is-prev .k-tab-t{transform:rotate(180deg)}
.k-site-features-identity-and-tenant-boundaries .k-tab-go{position:absolute;width:0;height:0;overflow:hidden}
@container kpage (min-width: 981px){.k-site-features-identity-and-tenant-boundaries .k-tabs{display:block;position:sticky;top:50vh;z-index:50;height:0;transition:opacity .25s ease,visibility .25s ease}
.k-site-features-identity-and-tenant-boundaries .k-tabs.is-off{opacity:0;visibility:hidden;pointer-events:none}}
.k-site-features-identity-and-tenant-boundaries .k-page.is-out-next,.k-site-features-identity-and-tenant-boundaries .k-page.is-out-prev{transition:transform .34s cubic-bezier(.5,0,.8,.2),opacity .34s ease}
.k-site-features-identity-and-tenant-boundaries .k-page.is-out-next{transform:translateX(-100%);opacity:.3}
.k-site-features-identity-and-tenant-boundaries .k-page.is-out-prev{transform:translateX(100%);opacity:.3}
.k-site-features-identity-and-tenant-boundaries .k-page.is-in-next{animation:k-in-next .46s cubic-bezier(.16,.84,.3,1) both}
.k-site-features-identity-and-tenant-boundaries .k-page.is-in-prev{animation:k-in-prev .46s cubic-bezier(.16,.84,.3,1) both}
@keyframes k-in-next{from{transform:translateX(100%)}to{transform:none}}
@keyframes k-in-prev{from{transform:translateX(-100%)}to{transform:none}}
@media (prefers-reduced-motion: reduce){.k-site-features-identity-and-tenant-boundaries .k-page.is-out-next,.k-site-features-identity-and-tenant-boundaries .k-page.is-out-prev{transition:none;transform:none;opacity:1}
.k-site-features-identity-and-tenant-boundaries .k-page.is-in-next,.k-site-features-identity-and-tenant-boundaries .k-page.is-in-prev{animation:none}}
.k-site-features-identity-and-tenant-boundaries .k-nx{display:flex;flex-direction:column;gap:12px;box-sizing:border-box;min-width:0;padding:clamp(22px,3cqi,34px);border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff;color:#171717;text-decoration:none;transition:border-color .15s ease,box-shadow .15s ease,transform .15s ease}
.k-site-features-identity-and-tenant-boundaries .k-nx:hover{border-color:#009F68;box-shadow:var(--shadow-md);color:#171717}
.k-site-features-identity-and-tenant-boundaries .k-nx.is-next{align-items:flex-end;text-align:right;border-color:#2B2A32;background:#0F1011;color:#ffffff}
.k-site-features-identity-and-tenant-boundaries .k-nx.is-next:hover{border-color:#28FEB4;color:#ffffff}
.k-site-features-identity-and-tenant-boundaries .k-nx-k{display:inline-flex;align-items:center;gap:8px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#6B6B73}
.k-site-features-identity-and-tenant-boundaries .k-nx.is-next .k-nx-k{color:#28FEB4}
.k-site-features-identity-and-tenant-boundaries .k-nx-t{font-family:var(--font-display);font-weight:600;font-size:clamp(22px,2.7cqi,34px);line-height:1.12;letter-spacing:-.025em;text-wrap:balance}
.k-site-features-identity-and-tenant-boundaries .k-hero-wire{display:none}
@container kpage (min-width: 760px){.k-site-features-identity-and-tenant-boundaries .k-hero-wire{display:flex}}
.k-site-features-identity-and-tenant-boundaries .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-features-identity-and-tenant-boundaries .k-soc:hover{opacity:1}
.k-site-features-identity-and-tenant-boundaries .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-features-identity-and-tenant-boundaries a{color:#EC1F52}
.k-site-features-identity-and-tenant-boundaries a:hover{color:#D31346}
.k-site-features-identity-and-tenant-boundaries .k-page{container-type:inline-size;container-name:kpage}
.k-site-features-identity-and-tenant-boundaries .k-page a:focus-visible,.k-site-features-identity-and-tenant-boundaries .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-features-identity-and-tenant-boundaries .k-btn{transition:filter .15s ease}
.k-site-features-identity-and-tenant-boundaries .k-btn:hover{filter:brightness(1.12)}
.k-site-features-identity-and-tenant-boundaries .k-link:hover,.k-site-features-identity-and-tenant-boundaries .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-features-identity-and-tenant-boundaries .k-card{transition:box-shadow .15s ease}
.k-site-features-identity-and-tenant-boundaries .k-ai{transition:background-color .15s ease}
.k-site-features-identity-and-tenant-boundaries .k-ai:hover{background:#F3F3F4 !important}
.k-site-features-identity-and-tenant-boundaries .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-features-identity-and-tenant-boundaries .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-features-identity-and-tenant-boundaries .k-ai-tab:hover{background:#F9F9F9}
.k-site-features-identity-and-tenant-boundaries .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-features-identity-and-tenant-boundaries .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-features-identity-and-tenant-boundaries .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-features-identity-and-tenant-boundaries .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-features-identity-and-tenant-boundaries .k-page section[id]{scroll-margin-top:120px}
.k-site-features-identity-and-tenant-boundaries .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-features-identity-and-tenant-boundaries .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-features-identity-and-tenant-boundaries .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-features-identity-and-tenant-boundaries .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-features-identity-and-tenant-boundaries .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-features-identity-and-tenant-boundaries .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-features-identity-and-tenant-boundaries .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-features-identity-and-tenant-boundaries .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-features-identity-and-tenant-boundaries .k-logo{display:block}
.k-site-features-identity-and-tenant-boundaries .k-logo-light{display:none}
.k-site-features-identity-and-tenant-boundaries .k-logo-dark{display:block}
.k-site-features-identity-and-tenant-boundaries .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-features-identity-and-tenant-boundaries .k-nav-link,.k-site-features-identity-and-tenant-boundaries .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-features-identity-and-tenant-boundaries .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-features-identity-and-tenant-boundaries .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-features-identity-and-tenant-boundaries .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-features-identity-and-tenant-boundaries .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-features-identity-and-tenant-boundaries .k-menu.is-open{display:flex}
.k-site-features-identity-and-tenant-boundaries .k-menu-links{display:flex;flex-direction:column}
.k-site-features-identity-and-tenant-boundaries .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-features-identity-and-tenant-boundaries .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-features-identity-and-tenant-boundaries .k-dd-chev{transition:transform .15s ease}
.k-site-features-identity-and-tenant-boundaries .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-features-identity-and-tenant-boundaries .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-features-identity-and-tenant-boundaries .k-dd.is-open .k-dd-panel{display:flex}
.k-site-features-identity-and-tenant-boundaries .k-mega-col{display:flex;flex-direction:column}
.k-site-features-identity-and-tenant-boundaries .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-features-identity-and-tenant-boundaries .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-features-identity-and-tenant-boundaries .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-features-identity-and-tenant-boundaries .k-mega-feat{display:none}
.k-site-features-identity-and-tenant-boundaries .k-mega-img{height:170px;border-radius:14px}
.k-site-features-identity-and-tenant-boundaries .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-features-identity-and-tenant-boundaries .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-features-identity-and-tenant-boundaries .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-features-identity-and-tenant-boundaries .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-features-identity-and-tenant-boundaries .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-features-identity-and-tenant-boundaries .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-features-identity-and-tenant-boundaries .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-features-identity-and-tenant-boundaries .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-features-identity-and-tenant-boundaries .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-features-identity-and-tenant-boundaries .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-features-identity-and-tenant-boundaries .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-features-identity-and-tenant-boundaries .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-features-identity-and-tenant-boundaries .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-features-identity-and-tenant-boundaries .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-features-identity-and-tenant-boundaries .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-features-identity-and-tenant-boundaries .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-features-identity-and-tenant-boundaries .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-features-identity-and-tenant-boundaries .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-features-identity-and-tenant-boundaries .k-acc-ico{flex:none;color:#28FEB4}
.k-site-features-identity-and-tenant-boundaries .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-features-identity-and-tenant-boundaries .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-features-identity-and-tenant-boundaries .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-features-identity-and-tenant-boundaries .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-features-identity-and-tenant-boundaries .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-features-identity-and-tenant-boundaries .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-features-identity-and-tenant-boundaries .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-features-identity-and-tenant-boundaries .k-mint{color:#28FEB4}
.k-site-features-identity-and-tenant-boundaries .k-red{color:#F84C77}
.k-site-features-identity-and-tenant-boundaries .k-dim{color:#8A8A92}
.k-site-features-identity-and-tenant-boundaries .k-white{color:#ffffff}
.k-site-features-identity-and-tenant-boundaries .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-features-identity-and-tenant-boundaries .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-features-identity-and-tenant-boundaries .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-features-identity-and-tenant-boundaries .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-features-identity-and-tenant-boundaries .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-features-identity-and-tenant-boundaries .k-in{padding-left:2ch}
.k-site-features-identity-and-tenant-boundaries .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-features-identity-and-tenant-boundaries .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-features-identity-and-tenant-boundaries .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-features-identity-and-tenant-boundaries .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-features-identity-and-tenant-boundaries .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-features-identity-and-tenant-boundaries .k-row:last-child{border-bottom:0}
.k-site-features-identity-and-tenant-boundaries .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-features-identity-and-tenant-boundaries .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-features-identity-and-tenant-boundaries .k-job{display:flex;align-items:center;gap:12px}
.k-site-features-identity-and-tenant-boundaries .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-features-identity-and-tenant-boundaries .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-features-identity-and-tenant-boundaries .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-features-identity-and-tenant-boundaries .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-features-identity-and-tenant-boundaries .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-features-identity-and-tenant-boundaries .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-features-identity-and-tenant-boundaries .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-features-identity-and-tenant-boundaries .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-features-identity-and-tenant-boundaries .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-features-identity-and-tenant-boundaries .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-features-identity-and-tenant-boundaries .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-features-identity-and-tenant-boundaries .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-features-identity-and-tenant-boundaries .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-features-identity-and-tenant-boundaries .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-features-identity-and-tenant-boundaries .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-features-identity-and-tenant-boundaries .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-features-identity-and-tenant-boundaries .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-features-identity-and-tenant-boundaries .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-features-identity-and-tenant-boundaries .k-trace{position:relative}
.k-site-features-identity-and-tenant-boundaries .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-features-identity-and-tenant-boundaries .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-features-identity-and-tenant-boundaries .k-trace>div{position:relative;z-index:1}
.k-site-features-identity-and-tenant-boundaries .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-features-identity-and-tenant-boundaries .k-trace::before,.k-site-features-identity-and-tenant-boundaries .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-features-identity-and-tenant-boundaries .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-features-identity-and-tenant-boundaries .k-ping.is-red{border-color:#EC1F52}
.k-site-features-identity-and-tenant-boundaries .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-features-identity-and-tenant-boundaries .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-features-identity-and-tenant-boundaries .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-features-identity-and-tenant-boundaries .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-features-identity-and-tenant-boundaries .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-features-identity-and-tenant-boundaries .k-code>div,.k-site-features-identity-and-tenant-boundaries .k-job,.k-site-features-identity-and-tenant-boundaries .k-span,.k-site-features-identity-and-tenant-boundaries .k-stat,.k-site-features-identity-and-tenant-boundaries .k-table,.k-site-features-identity-and-tenant-boundaries .k-ent{animation:k-rise .5s ease both}
.k-site-features-identity-and-tenant-boundaries .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-features-identity-and-tenant-boundaries .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-features-identity-and-tenant-boundaries .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-features-identity-and-tenant-boundaries .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-features-identity-and-tenant-boundaries .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-features-identity-and-tenant-boundaries .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-features-identity-and-tenant-boundaries .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-features-identity-and-tenant-boundaries .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-features-identity-and-tenant-boundaries .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-features-identity-and-tenant-boundaries .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-features-identity-and-tenant-boundaries .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-features-identity-and-tenant-boundaries .k-job:nth-child(1){animation-delay:0ms}
.k-site-features-identity-and-tenant-boundaries .k-job:nth-child(2){animation-delay:90ms}
.k-site-features-identity-and-tenant-boundaries .k-job:nth-child(3){animation-delay:180ms}
.k-site-features-identity-and-tenant-boundaries .k-job:nth-child(4){animation-delay:270ms}
.k-site-features-identity-and-tenant-boundaries .k-job:nth-child(5){animation-delay:360ms}
.k-site-features-identity-and-tenant-boundaries .k-span:nth-child(1){animation-delay:0ms}
.k-site-features-identity-and-tenant-boundaries .k-span:nth-child(2){animation-delay:90ms}
.k-site-features-identity-and-tenant-boundaries .k-span:nth-child(3){animation-delay:180ms}
.k-site-features-identity-and-tenant-boundaries .k-span:nth-child(4){animation-delay:270ms}
.k-site-features-identity-and-tenant-boundaries .k-span:nth-child(5){animation-delay:360ms}
.k-site-features-identity-and-tenant-boundaries .k-stat:nth-child(2){animation-delay:100ms}
.k-site-features-identity-and-tenant-boundaries .k-table{animation-delay:200ms}
.k-site-features-identity-and-tenant-boundaries .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-features-identity-and-tenant-boundaries .k-ent:not(.is-on){animation-delay:250ms}
.k-site-features-identity-and-tenant-boundaries .k-join{animation:k-flow .9s linear infinite}
.k-site-features-identity-and-tenant-boundaries .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-features-identity-and-tenant-boundaries .k-live::before,.k-site-features-identity-and-tenant-boundaries .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-features-identity-and-tenant-boundaries .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-features-identity-and-tenant-boundaries .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-features-identity-and-tenant-boundaries .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-features-identity-and-tenant-boundaries .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-features-identity-and-tenant-boundaries .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-features-identity-and-tenant-boundaries .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-features-identity-and-tenant-boundaries .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-features-identity-and-tenant-boundaries .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-features-identity-and-tenant-boundaries .k-toggle{display:none}
.k-site-features-identity-and-tenant-boundaries .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-features-identity-and-tenant-boundaries .k-menu,.k-site-features-identity-and-tenant-boundaries .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-features-identity-and-tenant-boundaries .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-features-identity-and-tenant-boundaries .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-features-identity-and-tenant-boundaries .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-features-identity-and-tenant-boundaries .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-features-identity-and-tenant-boundaries .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-features-identity-and-tenant-boundaries .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-features-identity-and-tenant-boundaries .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-features-identity-and-tenant-boundaries .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-features-identity-and-tenant-boundaries .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-features-identity-and-tenant-boundaries .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-features-identity-and-tenant-boundaries .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-features-identity-and-tenant-boundaries .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-features-identity-and-tenant-boundaries .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-features-identity-and-tenant-boundaries .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-features-identity-and-tenant-boundaries .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-features-identity-and-tenant-boundaries .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-features-identity-and-tenant-boundaries .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-features-identity-and-tenant-boundaries .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-features-identity-and-tenant-boundaries .k-menu-links .k-mega-over{display:none}}
.k-site-features-identity-and-tenant-boundaries .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-features-identity-and-tenant-boundaries .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-features-identity-and-tenant-boundaries .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-features-identity-and-tenant-boundaries .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-features-identity-and-tenant-boundaries .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-features-identity-and-tenant-boundaries .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-features-identity-and-tenant-boundaries .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-features-identity-and-tenant-boundaries .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-features-identity-and-tenant-boundaries .k-ft-bar b{font-weight:600;color:#171717}
.k-site-features-identity-and-tenant-boundaries .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-features-identity-and-tenant-boundaries .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-features-identity-and-tenant-boundaries .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-features-identity-and-tenant-boundaries .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-features-identity-and-tenant-boundaries .k-ft-r:first-child{border-top:0}
.k-site-features-identity-and-tenant-boundaries .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-features-identity-and-tenant-boundaries .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-features-identity-and-tenant-boundaries .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-features-identity-and-tenant-boundaries .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-features-identity-and-tenant-boundaries .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-features-identity-and-tenant-boundaries .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-features-identity-and-tenant-boundaries .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-features-identity-and-tenant-boundaries .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-features-identity-and-tenant-boundaries .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-features-identity-and-tenant-boundaries .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-features-identity-and-tenant-boundaries .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-features-identity-and-tenant-boundaries .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-features-identity-and-tenant-boundaries .k-ft-mut{color:#71717A}
.k-site-features-identity-and-tenant-boundaries .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-features-identity-and-tenant-boundaries .k-ft-ic.is-ok{background:#009F68}
.k-site-features-identity-and-tenant-boundaries .k-ft-ic.is-bad{background:#EC1F52}
.k-site-features-identity-and-tenant-boundaries .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-features-identity-and-tenant-boundaries .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-features-identity-and-tenant-boundaries .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-features-identity-and-tenant-boundaries .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-features-identity-and-tenant-boundaries .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-features-identity-and-tenant-boundaries .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-features-identity-and-tenant-boundaries .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-features-identity-and-tenant-boundaries .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-features-identity-and-tenant-boundaries .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-features-identity-and-tenant-boundaries .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-features-identity-and-tenant-boundaries .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-features-identity-and-tenant-boundaries .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-features-identity-and-tenant-boundaries .k-ft-pop{display:block}}
.k-site-features-identity-and-tenant-boundaries .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-features-identity-and-tenant-boundaries .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-features-identity-and-tenant-boundaries .k-faq>summary::-webkit-details-marker{display:none}
.k-site-features-identity-and-tenant-boundaries .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-features-identity-and-tenant-boundaries .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-features-identity-and-tenant-boundaries .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-features-identity-and-tenant-boundaries .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-features-identity-and-tenant-boundaries .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-features-identity-and-tenant-boundaries .k-pm-side{display:flex}
.k-site-features-identity-and-tenant-boundaries .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-features-identity-and-tenant-boundaries .k-acc-item{flex:0 0 94px}
.k-site-features-identity-and-tenant-boundaries .k-acc-item.is-open{flex:1 1 0}
.k-site-features-identity-and-tenant-boundaries .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-features-identity-and-tenant-boundaries .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-features-identity-and-tenant-boundaries .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-features-identity-and-tenant-boundaries .k-acc-body{flex:1;padding:32px}
.k-site-features-identity-and-tenant-boundaries .k-acc-media{flex:1;min-height:300px}
.k-site-features-identity-and-tenant-boundaries .k-acc-top{flex-direction:column}
.k-site-features-identity-and-tenant-boundaries .k-side{display:flex}
.k-site-features-identity-and-tenant-boundaries .k-join{display:block}
.k-site-features-identity-and-tenant-boundaries .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-features-identity-and-tenant-boundaries .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-features-identity-and-tenant-boundaries .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-features-identity-and-tenant-boundaries .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-features-identity-and-tenant-boundaries .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-features-identity-and-tenant-boundaries .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-features-identity-and-tenant-boundaries .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-features-identity-and-tenant-boundaries .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-features-identity-and-tenant-boundaries .k-ck-sw.is-on{background:#171717}
.k-site-features-identity-and-tenant-boundaries .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-features-identity-and-tenant-boundaries .k-ck-sw:focus-visible,.k-site-features-identity-and-tenant-boundaries .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-features-identity-and-tenant-boundaries .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-features-identity-and-tenant-boundaries .k-ck-btn:hover{background:#F4F4F6}
.k-site-features-identity-and-tenant-boundaries .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-features-identity-and-tenant-boundaries .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-features-identity-and-tenant-boundaries .k-ck,.k-site-features-identity-and-tenant-boundaries .k-ck-sw,.k-site-features-identity-and-tenant-boundaries .k-ck-sw::after{animation:none;transition:none}}
</style>
