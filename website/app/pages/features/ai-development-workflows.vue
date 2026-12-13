<script setup lang="ts">
// Ported from the "Features - Ai-development-workflows" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'AI Development Workflows for Coding Agents | Kinotic', description: 'Give your coding agent one consistent set of platform concepts and supported operations, not five ways to solve the same infrastructure problem.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-features-ai-development-workflows">
<div class="k-page" :class="ui.slideCls" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<div class="k-tabs" :class="ui.tabsCls">
<button type="button" class="k-tab is-prev" @click="ui.goPrev" aria-label="Previous feature: Observability"><svg viewBox="0 0 16 16" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M13 8H3M7 4L3 8l4 4"></path></svg><span class="k-tab-t">Observability</span></button>
<button type="button" class="k-tab is-next" @click="ui.goNext" aria-label="Next feature: Application Management"><svg viewBox="0 0 16 16" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 8h10M9 4l4 4-4 4"></path></svg><span class="k-tab-t">Application Management</span></button>
<NuxtLink class="k-tab-go" :ref="ui.prevRef" to="/features/observability" tabindex="-1" aria-hidden="true"></NuxtLink>
<NuxtLink class="k-tab-go" :ref="ui.nextRef" to="/features/application-management" tabindex="-1" aria-hidden="true"></NuxtLink>
</div>
<SiteNav />

<div style="position: relative; isolation: isolate; overflow: hidden; background: radial-gradient(ellipse 46% 36% at 50% 27%, rgba(255,255,255,0.7) 0%, transparent 100%), linear-gradient(180deg, #7FE3C0 0%, #A9EBD6 16%, #D2F2E6 34%, #EAF6F1 50%, #F5F8F7 66%, #F9F9F9 82%)">
<div aria-hidden="true" style="position: absolute; inset: 0; z-index: -1; background: repeating-radial-gradient(circle at 50% 27%, transparent 0, transparent 63px, rgba(8,90,64,0.2) 63px, rgba(8,90,64,0.2) 64px); -webkit-mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%); mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%)"></div>
<div aria-hidden="true" style="position: absolute; inset: 0; z-index: -1; background: repeating-conic-gradient(from 0deg at 50% 27%, rgba(8,90,64,0.14) 0deg, rgba(8,90,64,0.14) 0.25deg, transparent 0.25deg, transparent 30deg); -webkit-mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%); mask-image: radial-gradient(ellipse 50% 34% at 50% 27%, #000 0%, rgba(0,0,0,0.85) 45%, transparent 100%)"></div>
<section id="home" style="position: relative; box-sizing: border-box; min-height: clamp(640px, 68cqi, 920px); display: flex; flex-direction: column; align-items: center; justify-content: center; text-align: center; padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(28px, 4cqi, 56px)) clamp(20px, 5.5cqi, 70px) clamp(56px, 8cqi, 110px)">
<div aria-hidden="true" style="position: relative; display: flex; align-items: center; justify-content: center; width: min(720px, 94%); margin: 0 auto clamp(28px, 4cqi, 48px)"><div style="position: absolute; left: 34%; right: 6%; top: 60%; height: clamp(120px, 16cqi, 210px); background: linear-gradient(180deg, rgba(40,254,180,0.42), rgba(40,254,180,0)); filter: blur(18px); border-radius: 40%"></div><div class="k-hero-wire" style="position: relative; flex: none; flex-direction: column; align-items: flex-end; gap: 12px"><span style="box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap"><span style="display: inline-flex; align-items: center; gap: 7px; vertical-align: middle"><img src="/images/site/logo-claude.svg" alt="" style="display: block; width: 16px; height: 16px; border-radius: 4px; background: #ffffff" decoding="async">Claude Code</span></span><span style="box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap"><span style="display: inline-flex; align-items: center; gap: 7px; vertical-align: middle"><img src="/images/site/logo-openai.png" alt="" style="display: block; width: 16px; height: 16px; border-radius: 4px; background: #ffffff" decoding="async">Codex</span></span><span style="box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap"><span style="display: inline-flex; align-items: center; gap: 7px; vertical-align: middle"><img src="/images/site/logo-grok.png" alt="" style="display: block; box-sizing: border-box; width: 16px; height: 16px; padding: 2px; border-radius: 4px; background: #ffffff" decoding="async">Grok Build</span></span></div><svg class="k-hero-wire" viewBox="0 0 48 120" width="48" height="120" style="position: relative; flex: none"><path d="M0 18C28 18 20 60 48 60M0 60h48M0 102C28 102 20 60 48 60" stroke="#087A58" stroke-opacity="0.6" stroke-width="1.2" stroke-dasharray="3 4" fill="none" stroke-linecap="round"></path></svg><span class="k-hero-wire" style="position: relative; flex: none; align-items: center; gap: 6px; box-sizing: border-box; padding: 7px 13px; border: 1px solid rgba(8,90,64,0.22); border-radius: 999px; background: #ffffff; box-shadow: 0 6px 16px rgba(8,90,64,0.1); font-family: var(--font-body); font-size: 11.5px; line-height: 1.3; color: #171717; white-space: nowrap; border-color: rgba(8,90,64,0.4); font-family: var(--font-mono); font-size: 11px; color: #087A58"><svg viewBox="0 0 16 16" width="11" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M6 2v3M10 2v3M4 5h8v3a4 4 0 0 1-8 0zM8 12v2.500"></path></svg>Plugin + MCP</span><svg class="k-hero-wire" viewBox="0 0 36 12" width="36" height="12" style="position: relative; flex: none"><path d="M0 6h30M26 2l5 4-5 4" stroke="#087A58" stroke-opacity="0.6" stroke-width="1.2" fill="none" stroke-linecap="round" stroke-linejoin="round"></path></svg><div style="position: relative; flex: 0 1 270px; min-width: 0; box-sizing: border-box; border: 8px solid rgba(40,254,180,0.3); border-radius: 20px; background: #ffffff; background-clip: padding-box; box-shadow: 0 24px 60px rgba(8,90,64,0.22); overflow: hidden; text-align: left; font-family: var(--font-body); font-size: 11.5px; line-height: 1.4; color: #171717"><div style="display: flex; align-items: center; justify-content: space-between; gap: 8px; padding: 10px 12px; border-bottom: 1px solid #E5E5E7"><span style="display: flex; align-items: center; gap: 8px; font-family: var(--font-display); font-weight: 600; font-size: 14px"><span style="width: 8px; height: 8px; border-radius: 50%; background: #009F68"></span>booking-tool</span><span class="k-ft-chip is-info">Application</span></div><div style="display: flex; justify-content: space-between; gap: 12px; padding: 7px 12px; border-top: 1px solid #F1F1F3; font-family: var(--font-mono); font-size: 11px"><span>projects</span><span style="color: #087A58">booking-api</span></div><div style="display: flex; justify-content: space-between; gap: 12px; padding: 7px 12px; border-top: 1px solid #F1F1F3; font-family: var(--font-mono); font-size: 11px"><span>data</span><span style="color: #087A58">Booking, Customer</span></div><div style="display: flex; justify-content: space-between; gap: 12px; padding: 7px 12px; border-top: 1px solid #F1F1F3; font-family: var(--font-mono); font-size: 11px"><span>deployment</span><span style="color: #087A58">a41c9e2</span></div><div style="display: flex; align-items: center; justify-content: space-between; gap: 6px; padding: 8px 12px; border-top: 1px solid #E5E5E7; background: #FAFAFA; color: #71717A"><span>Its work stays connected</span><span></span></div></div></div>
<div style="margin: 0 0 16px; font-family: var(--font-mono); font-size: 14px; letter-spacing: 0.08em; text-transform: uppercase; color: #087A58">AI Development Workflows</div>
<h1 style="margin: 0; max-width: 980px; font-family: var(--font-display); font-weight: 600; font-size: clamp(36px, 4.8cqi, 64px); line-height: 1.04; letter-spacing: -0.03em; color: #171717"><span style="display: block">Give your coding agent</span><span class="k-serif" style="display: block">a platform to build on.</span></h1>
<p style="margin: 24px 0 0; max-width: 660px; font-family: var(--font-display); font-weight: 400; font-size: clamp(17px, 1.7cqi, 20px); line-height: 1.45; letter-spacing: -0.01em; color: #45444A; text-wrap: pretty">Connect a supported coding agent to Kinotic, define the application you need and keep its work connected to projects, data and deployment.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: center; gap: 12px 16px; margin-top: 40px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 48px; padding: 0 26px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #171717; color: #ffffff">Start the free beta <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; min-height: 48px; padding: 0 26px; border: 1px solid #171717; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Follow the quickstart</NuxtLink>
</div>
</section>
</div>

<main>
<section id="problem" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(24px, 3cqi, 40px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div class="k-grain" style="box-sizing: border-box; padding: clamp(48px, 8.2cqi, 94px) clamp(20px, 6cqi, 84px) clamp(44px, 7cqi, 82px); border: 1px solid #EEEEF6; border-radius: clamp(20px, 2.8cqi, 32px); background: radial-gradient(ellipse 46% 44% at 82% 108%, rgba(236,31,82,0.5) 0%, transparent 100%), radial-gradient(ellipse 44% 40% at 16% 110%, rgba(40,254,180,0.22) 0%, transparent 100%), #08090A; text-align: center">
<h2 style="margin: 0 auto; max-width: 900px; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.75cqi, 48px); line-height: 1.1; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance"><span style="display: block">Faster code generation makes</span><span class="k-serif" style="display: block; color: #28FEB4">the operating model more important.</span></h2>
<p style="margin: 32px auto 0; max-width: 650px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #BDC1C9; text-wrap: pretty">An agent can write another integration. It can also write five different ways to solve the same infrastructure problem. A shared application platform gives the development workflow a consistent set of concepts and supported operations.</p>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 180px), 1fr)); max-width: 520px; margin: clamp(32px, 4cqi, 46px) auto 0; border: 1px solid #45444A; border-radius: 12px; overflow: hidden"><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">01</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">A consistent set of concepts</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">02</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Supported operations</div></div></div>
</div>
</div>
</section>



<section id="capabilities" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div :ref="ui.ftRef" style="display: flex; flex-direction: column; gap: 24px">
<article class="k-ft" :class="ui.f0">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>acme</span><span>/</span><span>Agents</span><span>/</span><b>Setup</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Agent setup</span><span class="k-ft-chip is-info">Claude Code</span></div><div class="k-ft-mono" style="padding: 12px 14px; border-radius: 8px; background: #0F1011; color: #E3E3EA; line-height: 1.7; white-space: pre; overflow: hidden"><span style="color: #8A8A92">$</span> claude plugin install kinotic@kinotic</div><div class="k-ft-tbl"><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Install the Kinotic plugin</span><span class="is-fit"><span class="k-ft-mut">Quickstart</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Connect to an environment</span><span class="is-fit"><span class="k-ft-chip">Kinotic Cloud</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Establish its identity</span><span class="is-fit"><span class="k-ft-chip is-ok">dana@acme</span></span></div></div><div style="display: flex; flex-wrap: wrap; align-items: center; gap: 6px"><span class="k-ft-mut">Documented agents</span><span class="k-ft-chip">Claude Code</span><span class="k-ft-chip">Codex</span><span class="k-ft-chip">Grok Build</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">01</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Begin with a documented setup.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Use the quickstart for Claude Code, Codex or Grok Build. Connect the agent to the appropriate Kinotic environment and establish its identity.</p>
</div>
</article>
<article class="k-ft" :class="ui.f1">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>acme</span><span>/</span><span>booking-tool</span><span>/</span><b>Repository</b></div><div class="k-ft-body"><div class="k-ft-h"><span>booking-tool</span><span class="k-ft-chip is-info">Application</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">In the repository</span><span class="is-fit">Concept</span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 0px"><span class="k-ft-mono">booking-model/</span></span><span class="is-fit"><span class="k-ft-chip">Project</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 14px"><span class="k-ft-mono">booking.ts, customer.ts</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Entities</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 0px"><span class="k-ft-mono">booking-api/</span></span><span class="is-fit"><span class="k-ft-chip">Project</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 14px"><span class="k-ft-mono">booking-service.ts</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Service</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 0px"><span class="k-ft-mono">booking-web/</span></span><span class="is-fit"><span class="k-ft-chip">Project</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 14px"><span class="k-ft-mono">src/</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Interface</span></span></div></div><div class="k-ft-field"><span>Agent change</span><span style="flex: 1 1 0"></span><span style="color: #171717">Open for review · 3 files</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">02</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Build around application concepts.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Work in applications and projects, with explicit entities, services and interfaces. Keep the output reviewable in the repository.</p>
</div>
</article>
<article class="k-ft" :class="ui.f2">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>acme</span><span>/</span><span>Agents</span><span>/</span><b>Platform operations</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Platform operations</span><span class="k-ft-chip is-ok">Signed in as dana@acme</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Operation requested</span><span>Scope</span><span class="is-fit">Result</span></div><div class="k-ft-r"><span class="is-wide">Create project</span><span class="k-ft-mono">booking-tool</span><span class="is-fit"><span class="k-ft-chip is-ok">Permitted</span></span></div><div class="k-ft-r"><span class="is-wide">Synchronize entities</span><span class="k-ft-mono">booking-tool</span><span class="is-fit"><span class="k-ft-chip is-ok">Permitted</span></span></div><div class="k-ft-r"><span class="is-wide">Read deployment status</span><span class="k-ft-mono">booking-tool</span><span class="is-fit"><span class="k-ft-chip is-ok">Permitted</span></span></div><div class="k-ft-r"><span class="is-wide">Read deployment status</span><span class="k-ft-mono">inventory-tool</span><span class="is-fit"><span class="k-ft-chip is-bad">Not permitted</span></span></div></div><div class="k-ft-field"><span>Through</span><span style="flex: 1 1 0"></span><span style="color: #171717">Supported MCP tools</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">03</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Use platform operations in context.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Supported MCP tools let an authenticated agent work with the platform surface it is permitted to reach.</p>
</div>
</article>
<article class="k-ft" :class="ui.f3">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>booking-tool</span><span>/</span><span>Agents</span><span>/</span><b>Session</b></div><div class="k-ft-body"><div class="k-ft-h"><span>“Add a cancellation window”</span><span class="k-ft-chip is-warn">Awaiting review</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Produced</span><span class="is-fit">Evidence</span></div><div class="k-ft-r"><span class="is-wide">Conversation</span><span class="is-fit"><span class="k-ft-mut">14 messages</span></span></div><div class="k-ft-r"><span class="is-wide">Code</span><span class="is-fit"><span class="k-ft-mono">a41c9e2</span> · 3 files</span></div><div class="k-ft-r"><span class="is-wide">Deployment status</span><span class="is-fit"><span class="k-ft-chip is-ok">Succeeded</span></span></div><div class="k-ft-r"><span class="is-wide">Operational evidence</span><span class="is-fit"><span class="k-ft-chip is-info">Trace recorded</span></span></div></div></div></div><div class="k-ft-pop"><div class="k-ft-pop-h">For the reviewer</div><div class="k-ft-pop-r"><span class="k-ft-mut">Diff</span><span>3 files</span></div><div class="k-ft-pop-r"><span class="k-ft-mut">Behavior</span><span>Cancel inside window</span></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">04</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Inspect what the workflow produced.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Move from a development conversation to code, deployment status and operational evidence. Give a reviewer something concrete to evaluate.</p>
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
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Connect</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">The quickstart connects supported coding agents through Kinotic's plugin and MCP setup.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">02</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Build</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">The agent uses the documented platform model.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">03</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Review</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Your team reviews its code and application behavior.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 30px 28px; background: #ffffff">
<div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">04</div>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Stay in control</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Connecting an agent does not make generated logic correct or authorize every action it could request.</p>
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
<summary><span>Which coding agents are documented?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>The current quickstart names Claude Code, Codex and Grok Build. Verify other hosts against the current integration documentation.</p>
</details>
<details class="k-faq">
<summary><span>Does Kinotic replace code review?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>No. Review business logic, data handling, dependencies and the actual behavior people will use.</p>
</details>
<details class="k-faq">
<summary><span>Can an outside assistant call every service in my app?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Do not infer that from the coding-agent integration. Application-level external MCP exposure is a separate capability whose documentation needs clarification.</p>
</details>
</div>
</div>
</section>

<section id="next-feature" :ref="ui.nxRef" style="background: #F9F9F9">
<nav aria-label="More platform features" style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div style="display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 28px 10px 0; border-top: 1px solid #E3E3EA; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.08em; text-transform: uppercase; color: #6B6B73"><span>Keep exploring the platform</span><span>Feature 06 of 09</span></div>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 300px), 1fr)); gap: 16px; margin-top: 20px">
<NuxtLink class="k-nx" @click="ui.markPrev" to="/features/observability"><span class="k-nx-k"><svg viewBox="0 0 24 12" width="22" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M23 6H3M7 2L2 6l5 4"></path></svg>Previous feature</span><span class="k-nx-t">Observability</span></NuxtLink>
<NuxtLink class="k-nx is-next" @click="ui.markNext" to="/features/application-management"><span class="k-nx-k">Next feature<svg viewBox="0 0 24 12" width="22" height="11" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M1 6h20M17 2l5 4-5 4"></path></svg></span><span class="k-nx-t">Application Management</span></NuxtLink>
</div>
</nav>
</section>

</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Build one application</span><span class="k-serif" style="display: block">all the way through.</span></h2>
<p style="margin: 24px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #AFAFB4; text-wrap: balance">Connect your agent, create the project, inspect the code and follow its first deployment.</p>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 16px; margin-top: 36px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Follow the quickstart <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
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
.k-site-features-ai-development-workflows .k-tabs{display:none}
.k-site-features-ai-development-workflows .k-tab{position:absolute;top:0;transform:translateY(-50%);display:flex;flex-direction:column;align-items:center;gap:14px;box-sizing:border-box;width:44px;padding:18px 0;border:1px solid #E3E3EA;background:#ffffff;color:#171717;cursor:pointer;box-shadow:0 10px 28px rgba(8,9,10,.14);transition:width .18s ease,box-shadow .18s ease}
.k-site-features-ai-development-workflows .k-tab:hover{width:54px;box-shadow:0 12px 34px rgba(8,9,10,.22)}
.k-site-features-ai-development-workflows .k-tab.is-prev{left:0;border-left:0;border-radius:0 12px 12px 0}
.k-site-features-ai-development-workflows .k-tab.is-next{right:0;border-right:0;border-radius:12px 0 0 12px;border-color:#2B2A32;background:#0F1011;color:#ffffff}
.k-site-features-ai-development-workflows .k-tab.is-next svg{color:#28FEB4}
.k-site-features-ai-development-workflows .k-tab-t{writing-mode:vertical-rl;max-height:210px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-family:var(--font-mono);font-size:11px;letter-spacing:.08em;text-transform:uppercase}
.k-site-features-ai-development-workflows .k-tab.is-prev .k-tab-t{transform:rotate(180deg)}
.k-site-features-ai-development-workflows .k-tab-go{position:absolute;width:0;height:0;overflow:hidden}
@container kpage (min-width: 981px){.k-site-features-ai-development-workflows .k-tabs{display:block;position:sticky;top:50vh;z-index:50;height:0;transition:opacity .25s ease,visibility .25s ease}
.k-site-features-ai-development-workflows .k-tabs.is-off{opacity:0;visibility:hidden;pointer-events:none}}
.k-site-features-ai-development-workflows .k-page.is-out-next,.k-site-features-ai-development-workflows .k-page.is-out-prev{transition:transform .34s cubic-bezier(.5,0,.8,.2),opacity .34s ease}
.k-site-features-ai-development-workflows .k-page.is-out-next{transform:translateX(-100%);opacity:.3}
.k-site-features-ai-development-workflows .k-page.is-out-prev{transform:translateX(100%);opacity:.3}
.k-site-features-ai-development-workflows .k-page.is-in-next{animation:k-in-next .46s cubic-bezier(.16,.84,.3,1) both}
.k-site-features-ai-development-workflows .k-page.is-in-prev{animation:k-in-prev .46s cubic-bezier(.16,.84,.3,1) both}
@keyframes k-in-next{from{transform:translateX(100%)}to{transform:none}}
@keyframes k-in-prev{from{transform:translateX(-100%)}to{transform:none}}
@media (prefers-reduced-motion: reduce){.k-site-features-ai-development-workflows .k-page.is-out-next,.k-site-features-ai-development-workflows .k-page.is-out-prev{transition:none;transform:none;opacity:1}
.k-site-features-ai-development-workflows .k-page.is-in-next,.k-site-features-ai-development-workflows .k-page.is-in-prev{animation:none}}
.k-site-features-ai-development-workflows .k-nx{display:flex;flex-direction:column;gap:12px;box-sizing:border-box;min-width:0;padding:clamp(22px,3cqi,34px);border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff;color:#171717;text-decoration:none;transition:border-color .15s ease,box-shadow .15s ease,transform .15s ease}
.k-site-features-ai-development-workflows .k-nx:hover{border-color:#009F68;box-shadow:var(--shadow-md);color:#171717}
.k-site-features-ai-development-workflows .k-nx.is-next{align-items:flex-end;text-align:right;border-color:#2B2A32;background:#0F1011;color:#ffffff}
.k-site-features-ai-development-workflows .k-nx.is-next:hover{border-color:#28FEB4;color:#ffffff}
.k-site-features-ai-development-workflows .k-nx-k{display:inline-flex;align-items:center;gap:8px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#6B6B73}
.k-site-features-ai-development-workflows .k-nx.is-next .k-nx-k{color:#28FEB4}
.k-site-features-ai-development-workflows .k-nx-t{font-family:var(--font-display);font-weight:600;font-size:clamp(22px,2.7cqi,34px);line-height:1.12;letter-spacing:-.025em;text-wrap:balance}
.k-site-features-ai-development-workflows .k-hero-wire{display:none}
@container kpage (min-width: 760px){.k-site-features-ai-development-workflows .k-hero-wire{display:flex}}
.k-site-features-ai-development-workflows .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-features-ai-development-workflows .k-soc:hover{opacity:1}
.k-site-features-ai-development-workflows .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-features-ai-development-workflows a{color:#EC1F52}
.k-site-features-ai-development-workflows a:hover{color:#D31346}
.k-site-features-ai-development-workflows .k-page{container-type:inline-size;container-name:kpage}
.k-site-features-ai-development-workflows .k-page a:focus-visible,.k-site-features-ai-development-workflows .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-features-ai-development-workflows .k-btn{transition:filter .15s ease}
.k-site-features-ai-development-workflows .k-btn:hover{filter:brightness(1.12)}
.k-site-features-ai-development-workflows .k-link:hover,.k-site-features-ai-development-workflows .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-features-ai-development-workflows .k-card{transition:box-shadow .15s ease}
.k-site-features-ai-development-workflows .k-ai{transition:background-color .15s ease}
.k-site-features-ai-development-workflows .k-ai:hover{background:#F3F3F4 !important}
.k-site-features-ai-development-workflows .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-features-ai-development-workflows .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-features-ai-development-workflows .k-ai-tab:hover{background:#F9F9F9}
.k-site-features-ai-development-workflows .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-features-ai-development-workflows .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-features-ai-development-workflows .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-features-ai-development-workflows .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-features-ai-development-workflows .k-page section[id]{scroll-margin-top:120px}
.k-site-features-ai-development-workflows .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-features-ai-development-workflows .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-features-ai-development-workflows .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-features-ai-development-workflows .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-features-ai-development-workflows .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-features-ai-development-workflows .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-features-ai-development-workflows .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-features-ai-development-workflows .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-features-ai-development-workflows .k-logo{display:block}
.k-site-features-ai-development-workflows .k-logo-light{display:none}
.k-site-features-ai-development-workflows .k-logo-dark{display:block}
.k-site-features-ai-development-workflows .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-features-ai-development-workflows .k-nav-link,.k-site-features-ai-development-workflows .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-features-ai-development-workflows .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-features-ai-development-workflows .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-features-ai-development-workflows .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-features-ai-development-workflows .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-features-ai-development-workflows .k-menu.is-open{display:flex}
.k-site-features-ai-development-workflows .k-menu-links{display:flex;flex-direction:column}
.k-site-features-ai-development-workflows .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-features-ai-development-workflows .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-features-ai-development-workflows .k-dd-chev{transition:transform .15s ease}
.k-site-features-ai-development-workflows .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-features-ai-development-workflows .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-features-ai-development-workflows .k-dd.is-open .k-dd-panel{display:flex}
.k-site-features-ai-development-workflows .k-mega-col{display:flex;flex-direction:column}
.k-site-features-ai-development-workflows .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-features-ai-development-workflows .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-features-ai-development-workflows .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-features-ai-development-workflows .k-mega-feat{display:none}
.k-site-features-ai-development-workflows .k-mega-img{height:170px;border-radius:14px}
.k-site-features-ai-development-workflows .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-features-ai-development-workflows .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-features-ai-development-workflows .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-features-ai-development-workflows .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-features-ai-development-workflows .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-features-ai-development-workflows .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-features-ai-development-workflows .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-features-ai-development-workflows .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-features-ai-development-workflows .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-features-ai-development-workflows .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-features-ai-development-workflows .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-features-ai-development-workflows .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-features-ai-development-workflows .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-features-ai-development-workflows .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-features-ai-development-workflows .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-features-ai-development-workflows .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-features-ai-development-workflows .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-features-ai-development-workflows .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-features-ai-development-workflows .k-acc-ico{flex:none;color:#28FEB4}
.k-site-features-ai-development-workflows .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-features-ai-development-workflows .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-features-ai-development-workflows .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-features-ai-development-workflows .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-features-ai-development-workflows .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-features-ai-development-workflows .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-features-ai-development-workflows .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-features-ai-development-workflows .k-mint{color:#28FEB4}
.k-site-features-ai-development-workflows .k-red{color:#F84C77}
.k-site-features-ai-development-workflows .k-dim{color:#8A8A92}
.k-site-features-ai-development-workflows .k-white{color:#ffffff}
.k-site-features-ai-development-workflows .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-features-ai-development-workflows .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-features-ai-development-workflows .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-features-ai-development-workflows .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-features-ai-development-workflows .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-features-ai-development-workflows .k-in{padding-left:2ch}
.k-site-features-ai-development-workflows .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-features-ai-development-workflows .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-features-ai-development-workflows .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-features-ai-development-workflows .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-features-ai-development-workflows .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-features-ai-development-workflows .k-row:last-child{border-bottom:0}
.k-site-features-ai-development-workflows .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-features-ai-development-workflows .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-features-ai-development-workflows .k-job{display:flex;align-items:center;gap:12px}
.k-site-features-ai-development-workflows .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-features-ai-development-workflows .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-features-ai-development-workflows .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-features-ai-development-workflows .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-features-ai-development-workflows .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-features-ai-development-workflows .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-features-ai-development-workflows .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-features-ai-development-workflows .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-features-ai-development-workflows .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-features-ai-development-workflows .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-features-ai-development-workflows .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-features-ai-development-workflows .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-features-ai-development-workflows .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-features-ai-development-workflows .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-features-ai-development-workflows .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-features-ai-development-workflows .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-features-ai-development-workflows .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-features-ai-development-workflows .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-features-ai-development-workflows .k-trace{position:relative}
.k-site-features-ai-development-workflows .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-features-ai-development-workflows .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-features-ai-development-workflows .k-trace>div{position:relative;z-index:1}
.k-site-features-ai-development-workflows .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-features-ai-development-workflows .k-trace::before,.k-site-features-ai-development-workflows .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-features-ai-development-workflows .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-features-ai-development-workflows .k-ping.is-red{border-color:#EC1F52}
.k-site-features-ai-development-workflows .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-features-ai-development-workflows .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-features-ai-development-workflows .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-features-ai-development-workflows .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-features-ai-development-workflows .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-features-ai-development-workflows .k-code>div,.k-site-features-ai-development-workflows .k-job,.k-site-features-ai-development-workflows .k-span,.k-site-features-ai-development-workflows .k-stat,.k-site-features-ai-development-workflows .k-table,.k-site-features-ai-development-workflows .k-ent{animation:k-rise .5s ease both}
.k-site-features-ai-development-workflows .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-features-ai-development-workflows .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-features-ai-development-workflows .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-features-ai-development-workflows .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-features-ai-development-workflows .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-features-ai-development-workflows .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-features-ai-development-workflows .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-features-ai-development-workflows .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-features-ai-development-workflows .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-features-ai-development-workflows .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-features-ai-development-workflows .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-features-ai-development-workflows .k-job:nth-child(1){animation-delay:0ms}
.k-site-features-ai-development-workflows .k-job:nth-child(2){animation-delay:90ms}
.k-site-features-ai-development-workflows .k-job:nth-child(3){animation-delay:180ms}
.k-site-features-ai-development-workflows .k-job:nth-child(4){animation-delay:270ms}
.k-site-features-ai-development-workflows .k-job:nth-child(5){animation-delay:360ms}
.k-site-features-ai-development-workflows .k-span:nth-child(1){animation-delay:0ms}
.k-site-features-ai-development-workflows .k-span:nth-child(2){animation-delay:90ms}
.k-site-features-ai-development-workflows .k-span:nth-child(3){animation-delay:180ms}
.k-site-features-ai-development-workflows .k-span:nth-child(4){animation-delay:270ms}
.k-site-features-ai-development-workflows .k-span:nth-child(5){animation-delay:360ms}
.k-site-features-ai-development-workflows .k-stat:nth-child(2){animation-delay:100ms}
.k-site-features-ai-development-workflows .k-table{animation-delay:200ms}
.k-site-features-ai-development-workflows .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-features-ai-development-workflows .k-ent:not(.is-on){animation-delay:250ms}
.k-site-features-ai-development-workflows .k-join{animation:k-flow .9s linear infinite}
.k-site-features-ai-development-workflows .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-features-ai-development-workflows .k-live::before,.k-site-features-ai-development-workflows .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-features-ai-development-workflows .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-features-ai-development-workflows .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-features-ai-development-workflows .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-features-ai-development-workflows .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-features-ai-development-workflows .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-features-ai-development-workflows .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-features-ai-development-workflows .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-features-ai-development-workflows .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-features-ai-development-workflows .k-toggle{display:none}
.k-site-features-ai-development-workflows .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-features-ai-development-workflows .k-menu,.k-site-features-ai-development-workflows .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-features-ai-development-workflows .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-features-ai-development-workflows .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-features-ai-development-workflows .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-features-ai-development-workflows .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-features-ai-development-workflows .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-features-ai-development-workflows .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-features-ai-development-workflows .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-features-ai-development-workflows .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-features-ai-development-workflows .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-features-ai-development-workflows .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-features-ai-development-workflows .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-features-ai-development-workflows .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-features-ai-development-workflows .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-features-ai-development-workflows .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-features-ai-development-workflows .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-features-ai-development-workflows .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-features-ai-development-workflows .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-features-ai-development-workflows .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-features-ai-development-workflows .k-menu-links .k-mega-over{display:none}}
.k-site-features-ai-development-workflows .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-features-ai-development-workflows .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-features-ai-development-workflows .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-features-ai-development-workflows .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-features-ai-development-workflows .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-features-ai-development-workflows .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-features-ai-development-workflows .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-features-ai-development-workflows .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-features-ai-development-workflows .k-ft-bar b{font-weight:600;color:#171717}
.k-site-features-ai-development-workflows .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-features-ai-development-workflows .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-features-ai-development-workflows .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-features-ai-development-workflows .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-features-ai-development-workflows .k-ft-r:first-child{border-top:0}
.k-site-features-ai-development-workflows .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-features-ai-development-workflows .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-features-ai-development-workflows .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-features-ai-development-workflows .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-features-ai-development-workflows .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-features-ai-development-workflows .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-features-ai-development-workflows .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-features-ai-development-workflows .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-features-ai-development-workflows .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-features-ai-development-workflows .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-features-ai-development-workflows .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-features-ai-development-workflows .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-features-ai-development-workflows .k-ft-mut{color:#71717A}
.k-site-features-ai-development-workflows .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-features-ai-development-workflows .k-ft-ic.is-ok{background:#009F68}
.k-site-features-ai-development-workflows .k-ft-ic.is-bad{background:#EC1F52}
.k-site-features-ai-development-workflows .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-features-ai-development-workflows .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-features-ai-development-workflows .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-features-ai-development-workflows .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-features-ai-development-workflows .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-features-ai-development-workflows .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-features-ai-development-workflows .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-features-ai-development-workflows .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-features-ai-development-workflows .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-features-ai-development-workflows .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-features-ai-development-workflows .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-features-ai-development-workflows .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-features-ai-development-workflows .k-ft-pop{display:block}}
.k-site-features-ai-development-workflows .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-features-ai-development-workflows .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-features-ai-development-workflows .k-faq>summary::-webkit-details-marker{display:none}
.k-site-features-ai-development-workflows .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-features-ai-development-workflows .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-features-ai-development-workflows .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-features-ai-development-workflows .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-features-ai-development-workflows .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-features-ai-development-workflows .k-pm-side{display:flex}
.k-site-features-ai-development-workflows .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-features-ai-development-workflows .k-acc-item{flex:0 0 94px}
.k-site-features-ai-development-workflows .k-acc-item.is-open{flex:1 1 0}
.k-site-features-ai-development-workflows .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-features-ai-development-workflows .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-features-ai-development-workflows .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-features-ai-development-workflows .k-acc-body{flex:1;padding:32px}
.k-site-features-ai-development-workflows .k-acc-media{flex:1;min-height:300px}
.k-site-features-ai-development-workflows .k-acc-top{flex-direction:column}
.k-site-features-ai-development-workflows .k-side{display:flex}
.k-site-features-ai-development-workflows .k-join{display:block}
.k-site-features-ai-development-workflows .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-features-ai-development-workflows .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-features-ai-development-workflows .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-features-ai-development-workflows .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-features-ai-development-workflows .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-features-ai-development-workflows .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-features-ai-development-workflows .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-features-ai-development-workflows .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-features-ai-development-workflows .k-ck-sw.is-on{background:#171717}
.k-site-features-ai-development-workflows .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-features-ai-development-workflows .k-ck-sw:focus-visible,.k-site-features-ai-development-workflows .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-features-ai-development-workflows .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-features-ai-development-workflows .k-ck-btn:hover{background:#F4F4F6}
.k-site-features-ai-development-workflows .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-features-ai-development-workflows .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-features-ai-development-workflows .k-ck,.k-site-features-ai-development-workflows .k-ck-sw,.k-site-features-ai-development-workflows .k-ck-sw::after{animation:none;transition:none}}
</style>
