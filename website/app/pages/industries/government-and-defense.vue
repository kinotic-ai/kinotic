<script setup lang="ts">
// Ported from the "Industries - Government and Defense" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Kinotic for Government & Defense', description: 'Modernize government and defense workflows while accounting for access, data location, procurement and security, from working demo to operation.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-industries-government-and-defense">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteNav />

<div style="background: #F9F9F9">
<section id="home" style="padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(20px, 2.6cqi, 32px)) clamp(12px, 1.9cqi, 24px) 0">
<div style="position: relative; overflow: hidden; box-sizing: border-box; display: flex; align-items: center; min-height: clamp(270px, 27cqi, 360px); border-radius: clamp(16px, 2cqi, 28px); background: #FBD5DE">
<svg class="k-ind-art" aria-hidden="true" viewBox="0 0 520 400" style="width: min(44%, 520px); right: 0"><path d="M20 0V400" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M70 0V400" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M120 0V400" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M170 0V400" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M220 0V400" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M270 0V400" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M320 0V400" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M370 0V400" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M420 0V400" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M470 0V400" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M520 0V400" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M0 0H520" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M0 50H520" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M0 100H520" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M0 150H520" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M0 200H520" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M0 250H520" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M0 300H520" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M0 350H520" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><path d="M0 400H520" stroke="#BE123C" stroke-opacity="0.13" stroke-width="1"></path><circle cx="285" cy="200" r="60" stroke="#BE123C" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round" fill="none" stroke-opacity="0.75"></circle><circle cx="285" cy="200" r="120" stroke="#BE123C" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round" fill="none" stroke-opacity="0.55"></circle><circle cx="285" cy="200" r="180" stroke="#BE123C" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round" fill="none" stroke-opacity="0.4" stroke-dasharray="4 7"></circle><circle cx="285" cy="200" r="240" stroke="#BE123C" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round" fill="none" stroke-opacity="0.25" stroke-dasharray="4 7"></circle><path d="M35 200H271M299 200H535M285 -10V186M285 214V410" stroke="#BE123C" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round" fill="none" stroke-opacity="0.35"></path><path d="M285 200L389 140" stroke="#BE123C" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round" fill="none" stroke-opacity="0.9"></path><path d="M405 200A120 120 0 0 0 389 140" stroke="#BE123C" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round" fill="none" stroke-opacity="0.9"></path><path d="M190 96L350 76L424 190L372 318L214 322L150 214Z" stroke="#BE123C" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round" fill="none" stroke-opacity="0.85" stroke-dasharray="8 7"></path><circle cx="285" cy="200" r="5" fill="#BE123C"></circle><path d="M389 131L398 140L389 149L380 140Z" stroke="#BE123C" stroke-width="1.4" stroke-linejoin="round" fill="#FDE8ED"></path><path d="M232 259L241 268L232 277L223 268Z" stroke="#BE123C" stroke-width="1.4" stroke-linejoin="round" fill="#FDE8ED"></path><rect x="334" y="248" width="16" height="16" rx="2" stroke="#BE123C" stroke-width="1.4" fill="#FDE8ED"></rect><rect x="206" y="142" width="16" height="16" rx="2" stroke="#BE123C" stroke-width="1.4" fill="#FDE8ED"></rect><path d="M440 108l10 17h-20z" stroke="#BE123C" stroke-width="1.4" stroke-linejoin="round" fill="#FDE8ED"></path><text x="190" y="88" text-anchor="start" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10" letter-spacing="1.5" fill="#BE123C" fill-opacity="0.75">OPERATING BOUNDARY</text><text x="403" y="134" text-anchor="start" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10" letter-spacing="1.5" fill="#BE123C" fill-opacity="0.75">A-01</text><text x="246" y="286" text-anchor="start" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10" letter-spacing="1.5" fill="#BE123C" fill-opacity="0.75">A-02</text><text x="356" y="274" text-anchor="start" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10" letter-spacing="1.5" fill="#BE123C" fill-opacity="0.75">S-01</text><text x="456" y="122" text-anchor="start" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10" letter-spacing="1.5" fill="#BE123C" fill-opacity="0.6">EXT</text></svg>
<div style="position: relative; box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); width: 100%; padding-top: clamp(30px, 3.4cqi, 44px); padding-bottom: clamp(30px, 3.4cqi, 44px)">
<div style="max-width: 720px">
<p style="margin: 0 0 14px; font-family: var(--font-display); font-size: clamp(16px, 1.5cqi, 19px); letter-spacing: -0.01em; color: #BE123C">Kinotic for Government &amp; Defense</p>
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(32px, 4cqi, 52px); line-height: 1.06; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Accelerate innovation. <span class="k-serif" style="display: block">Maintain infrastructure control.</span></h1>
<p style="margin: 16px 0 0; max-width: 620px; font-family: var(--font-display); font-weight: 400; font-size: clamp(16px, 1.5cqi, 18px); line-height: 1.45; letter-spacing: -0.01em; color: #2B2A32; text-wrap: pretty">Build mission and business applications on a foundation you can evaluate within your own operating environment.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 28px; margin-top: 26px">
<NuxtLink class="k-btn" to="/" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 46px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #171717; color: #ffffff">Discuss your application <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<NuxtLink class="k-ft-more" to="/platform" style="margin-top: 0"><span>Explore the platform</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</div>
</div>
</div>
</section>
</div>

<main>
<section id="problem" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 72px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div class="k-grain" style="box-sizing: border-box; padding: clamp(48px, 8.2cqi, 94px) clamp(20px, 6cqi, 84px) clamp(44px, 7cqi, 82px); border: 1px solid #EEEEF6; border-radius: clamp(20px, 2.8cqi, 32px); background: radial-gradient(ellipse 46% 44% at 82% 108%, rgba(236,31,82,0.5) 0%, transparent 100%), radial-gradient(ellipse 44% 40% at 16% 110%, rgba(40,254,180,0.22) 0%, transparent 100%), #08090A; text-align: center">
<h2 style="margin: 0 auto; max-width: 900px; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.75cqi, 48px); line-height: 1.1; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance"><span style="display: block">Move useful software toward</span><span class="k-serif" style="display: block; color: #28FEB4">an accountable operating boundary.</span></h2>
<p style="margin: 32px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #BDC1C9; text-wrap: pretty">Government teams and defense contractors need to modernize workflows while accounting for access, data location, procurement and security responsibilities. A working demo is only the beginning.</p>
<p style="margin: 20px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #BDC1C9; text-wrap: pretty">Kinotic connects the application responsibilities that repeat across projects, giving your team a shared foundation for the software it creates.</p>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 180px), 1fr)); max-width: 858px; margin: clamp(32px, 4cqi, 46px) auto 0; border: 1px solid #45444A; border-radius: 12px; overflow: hidden"><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">01</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Access</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">02</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Data location</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">03</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Procurement</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">04</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Security responsibilities</div></div></div>
</div>
</div>
</section>
<section id="use-cases" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div style="display: flex; flex-wrap: wrap; align-items: flex-end; justify-content: space-between; gap: 16px 48px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.9cqi, 50px); line-height: 1.12; letter-spacing: -0.03em; text-wrap: balance; flex: 1 1 420px; max-width: 640px; color: #171717">Build the applications <span class="k-serif">your mission needs.</span></h2>
<p style="flex: 1 1 280px; max-width: 380px; margin: 0; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #45444A">From contractor operations to mission support, start with a workflow that matters.</p>
</div>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 320px), 1fr)); gap: 20px; margin-top: clamp(28px, 4cqi, 48px)">
<article class="k-ind-card">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>contract-ops</span><span>/</span><b>Task orders</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Task orders</span><span class="k-ft-chip is-info">Synthetic data</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Task order</span><span class="is-fit">Period</span><span class="is-fit">Approval</span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">TO-0142</span></span><span class="is-fit"><span class="k-ft-mut">Base year</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Approved</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">TO-0157</span></span><span class="is-fit"><span class="k-ft-mut">Option 1</span></span><span class="is-fit"><span class="k-ft-chip is-warn">In review</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">TO-0163</span></span><span class="is-fit"><span class="k-ft-mut">Proposal</span></span><span class="is-fit"><span class="k-ft-chip">Draft</span></span></div></div><div class="k-ft-field"><span>Resource plan</span><span style="flex: 1 1 0"></span><span style="color: #171717">3 teams, 2 sites</span></div></div></div>
</div>
<div>
<p class="k-ind-num" style="margin: 0 0 12px">01</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">Contractor operations</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Build tools for contract tracking, resource planning and internal approvals.</p>
</div>
</article>
<article class="k-ind-card">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>sustainment-demo</span><span>/</span><b>Readiness</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Asset readiness</span><span class="k-ft-chip is-info">Synthetic data</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Asset</span><span class="is-fit">Location</span><span class="is-fit">Readiness</span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">GEN-014</span></span><span class="is-fit"><span class="k-ft-mut">Depot A</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Mission capable</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">TRK-203</span></span><span class="is-fit"><span class="k-ft-mut">In transit</span></span><span class="is-fit"><span class="k-ft-chip is-info">Moving</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">PMP-031</span></span><span class="is-fit"><span class="k-ft-mut">Depot B</span></span><span class="is-fit"><span class="k-ft-chip is-warn">In maintenance</span></span></div></div><div class="k-ft-field"><span>Next movement</span><span style="flex: 1 1 0"></span><span style="color: #171717">Depot A to Site 2</span></div></div></div>
</div>
<div>
<p class="k-ind-num" style="margin: 0 0 12px">02</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">Mission support</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Prototype asset, logistics and coordination workflows using synthetic data.</p>
</div>
</article>
<article class="k-ind-card">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>evidence-tracker</span><span>/</span><b>Controls</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Evidence requests</span><span class="k-ft-chip">Tracking only</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Control family</span><span class="is-fit">Owner</span><span class="is-fit">Evidence</span></div><div class="k-ft-r"><span class="is-wide">Access control</span><span class="is-fit"><span class="k-ft-mut">IT</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Provided</span></span></div><div class="k-ft-r"><span class="is-wide">Configuration management</span><span class="is-fit"><span class="k-ft-mut">Engineering</span></span><span class="is-fit"><span class="k-ft-chip is-warn">Requested</span></span></div><div class="k-ft-r"><span class="is-wide">Audit and accountability</span><span class="is-fit"><span class="k-ft-mut">Security</span></span><span class="is-fit"><span class="k-ft-chip is-bad">Remediation open</span></span></div></div></div></div>
</div>
<div>
<p class="k-ind-num" style="margin: 0 0 12px">03</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">Compliance workflows</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Organize evidence requests, control ownership and remediation tasks without assuming the platform establishes compliance.</p>
</div>
</article>
</div>
<p style="margin: 18px 0 0; font-family: var(--font-body); font-size: 13px; color: #71717A">Proposed applications. Explanatory illustrations, not product screenshots.</p>
</div>
</section>
<section id="capabilities" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; align-items: flex-start; gap: 36px clamp(32px, 8.6cqi, 110px)">
<div style="flex: 1 1 340px; min-width: 0; max-width: 480px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.9cqi, 50px); line-height: 1.12; letter-spacing: -0.03em; text-wrap: balance; color: #171717">One application model. <span class="k-serif">A connected foundation.</span></h2>
<p style="margin: 20px 0 0; max-width: 440px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #45444A">Focus on the workflow that makes your application valuable. Bring its common technical foundations together with Kinotic.</p>
<NuxtLink class="k-ft-more" to="/platform"><span>Explore the architecture</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
<div style="flex: 1.2 1 420px; min-width: 0; display: flex; flex-direction: column; gap: 24px">
<div style="box-sizing: border-box; display: flex; align-items: center; gap: clamp(16px, 2.6cqi, 32px); padding: clamp(18px, 2.4cqi, 30px) 24px; border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff"><div style="flex: none; display: flex; align-items: center; justify-content: center; width: 64px; height: 64px; border-radius: 8px; background: rgba(251,213,222,0.24)"><svg viewBox="0 0 32 32" width="32" height="32" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="4" y="4" width="10" height="10" rx="2.5"></rect><rect x="18" y="4" width="10" height="10" rx="2.5"></rect><rect x="4" y="18" width="10" height="10" rx="2.5"></rect><rect x="18" y="18" width="10" height="10" rx="2.5"></rect></svg></div><div style="min-width: 0"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; letter-spacing: -0.01em; color: #171717">Data &amp; services</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Define application data and publish services through a connected model.</p></div></div><div style="box-sizing: border-box; display: flex; align-items: center; gap: clamp(16px, 2.6cqi, 32px); padding: clamp(18px, 2.4cqi, 30px) 24px; border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff"><div style="flex: none; display: flex; align-items: center; justify-content: center; width: 64px; height: 64px; border-radius: 8px; background: rgba(251,213,222,0.24)"><svg viewBox="0 0 32 32" width="32" height="32" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M16 3.5l10.5 3.6v8.1c0 6.2-4.3 10.6-10.5 13.3C9.8 25.800 5.5 21.400 5.5 15.200V7.100z"></path></svg></div><div style="min-width: 0"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; letter-spacing: -0.01em; color: #171717">Identity &amp; security</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Connect supported identity providers and establish application and tenant boundaries.</p></div></div><div style="box-sizing: border-box; display: flex; align-items: center; gap: clamp(16px, 2.6cqi, 32px); padding: clamp(18px, 2.4cqi, 30px) 24px; border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff"><div style="flex: none; display: flex; align-items: center; justify-content: center; width: 64px; height: 64px; border-radius: 8px; background: rgba(251,213,222,0.24)"><svg viewBox="0 0 32 32" width="32" height="32" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M16 3.500l11 5.800v13.400l-11 5.800-11-5.800V9.300z"></path><path d="M5 9.300l11 5.900 11-5.900M16 15.200v13.300"></path></svg></div><div style="min-width: 0"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; letter-spacing: -0.01em; color: #171717">Deployment</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Follow qualifying code changes through the build and deployment workflow.</p></div></div><div style="box-sizing: border-box; display: flex; align-items: center; gap: clamp(16px, 2.6cqi, 32px); padding: clamp(18px, 2.4cqi, 30px) 24px; border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff"><div style="flex: none; display: flex; align-items: center; justify-content: center; width: 64px; height: 64px; border-radius: 8px; background: rgba(251,213,222,0.24)"><svg viewBox="0 0 32 32" width="32" height="32" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 4v24h24"></path><path d="M10 22v-6M15 22V10M20 22v-8M25 22V8"></path></svg></div><div style="min-width: 0"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; letter-spacing: -0.01em; color: #171717">Observability</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Inspect supported logs, telemetry and dependency information to understand what is running.</p></div></div>
</div>
</div>
</section>
<section id="deployment" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div class="k-grain" style="box-sizing: border-box; display: flex; flex-wrap: wrap; align-items: center; gap: 40px clamp(32px, 6cqi, 80px); padding: clamp(40px, 6.4cqi, 84px) clamp(24px, 6.25cqi, 80px); border-radius: clamp(20px, 2.8cqi, 32px); background: radial-gradient(ellipse 30% 46% at 0% 104%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 62% 90% at 14% 0%, rgba(20,52,41,0.95) 0%, transparent 100%), radial-gradient(ellipse 44% 80% at 100% 100%, rgba(20,52,41,0.7) 0%, transparent 100%), #08090A">
<div style="flex: 1.5 1 360px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.75cqi, 48px); line-height: 1.1; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Choose the environment</span><span class="k-serif" style="display: block">your application needs.</span></h2>
<p style="margin: 28px 0 0; max-width: 530px; font-family: var(--font-body); font-size: 18px; line-height: 1.4; color: #BDC1C9; text-wrap: pretty">Start with a managed beta or local development workflow. For organizations with infrastructure requirements, discuss a scoped customer-managed Kubernetes deployment and the responsibilities that come with it.</p>
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; margin-top: 30px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Get Started <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
<div style="flex: 1 1 260px; min-width: 0; max-width: 340px; margin: 0 auto"><svg viewBox="797 138 334 262" fill="none" aria-hidden="true" style="display: block; width: 100%; height: auto"><defs><linearGradient id="kenvg" x1="859.403" y1="384.042" x2="1086.31" y2="175.585" gradientUnits="userSpaceOnUse"><stop offset="0.595573" stop-color="#0C0D0F" stop-opacity="0"></stop><stop offset="1" stop-color="#28FEB4" stop-opacity="0.15"></stop></linearGradient></defs><rect x="799.294" y="165.587" width="304.296" height="217.63" rx="26.6878" fill="#0C0D0F"></rect><rect x="799.294" y="165.587" width="304.296" height="217.63" rx="26.6878" fill="url(#kenvg)"></rect><rect x="799.294" y="165.587" width="304.296" height="217.63" rx="26.6878" stroke="#8A8A92" stroke-width="1.65079" stroke-dasharray="9.63 9.63"></rect><path d="M1039.49 204.932H863.402C858.844 204.932 855.148 208.627 855.148 213.186V233.821C855.148 238.379 858.844 242.074 863.402 242.074H1039.49C1044.05 242.074 1047.74 238.379 1047.74 233.821V213.186C1047.74 208.627 1044.05 204.932 1039.49 204.932Z" fill="#0F1011" stroke-width="1.65079" stroke="#28FEB4"></path><path d="M874.408 227.631C876.688 227.631 878.535 225.783 878.535 223.504C878.535 221.225 876.688 219.377 874.408 219.377C872.129 219.377 870.281 221.225 870.281 223.504C870.281 225.783 872.129 227.631 874.408 227.631Z" fill="#28FEB4"></path><path d="M950.755 220.064H894.353C892.454 220.064 890.914 221.604 890.914 223.504C890.914 225.403 892.454 226.943 894.353 226.943H950.755C952.655 226.943 954.194 225.403 954.194 223.504C954.194 221.604 952.655 220.064 950.755 220.064Z" fill="#4B4B51"></path><path d="M989.271 220.064H965.884C963.985 220.064 962.445 221.604 962.445 223.504C962.445 225.403 963.985 226.943 965.884 226.943H989.271C991.17 226.943 992.71 225.403 992.71 223.504C992.71 221.604 991.17 220.064 989.271 220.064Z" fill="#4B4B51"></path><path d="M1014.73 217.314V229.695M1022.98 217.314V229.695M1031.23 217.314V229.695" stroke-width="1.65079" stroke-linecap="round" stroke="#4B4B51"></path><path d="M1039.49 253.082H863.402C858.844 253.082 855.148 256.777 855.148 261.336V281.971C855.148 286.529 858.844 290.225 863.402 290.225H1039.49C1044.05 290.225 1047.74 286.529 1047.74 281.971V261.336C1047.74 256.777 1044.05 253.082 1039.49 253.082Z" fill="#0F1011" stroke-width="1.65079" stroke="#28FEB4"></path><path d="M874.408 275.777C876.688 275.777 878.535 273.93 878.535 271.65C878.535 269.371 876.688 267.523 874.408 267.523C872.129 267.523 870.281 269.371 870.281 271.65C870.281 273.93 872.129 275.777 874.408 275.777Z" fill="#28FEB4"></path><path d="M950.755 268.211H894.353C892.454 268.211 890.914 269.751 890.914 271.65C890.914 273.549 892.454 275.089 894.353 275.089H950.755C952.655 275.089 954.194 273.549 954.194 271.65C954.194 269.751 952.655 268.211 950.755 268.211Z" fill="#4B4B51"></path><path d="M989.271 268.211H965.884C963.985 268.211 962.445 269.751 962.445 271.65C962.445 273.549 963.985 275.089 965.884 275.089H989.271C991.17 275.089 992.71 273.549 992.71 271.65C992.71 269.751 991.17 268.211 989.271 268.211Z" fill="#28FEB4"></path><path d="M1014.73 265.463V277.844M1022.98 265.463V277.844M1031.23 265.463V277.844" stroke-width="1.65079" stroke-linecap="round" stroke="#4B4B51"></path><path d="M1039.49 301.227H863.402C858.844 301.227 855.148 304.922 855.148 309.481V330.115C855.148 334.674 858.844 338.369 863.402 338.369H1039.49C1044.05 338.369 1047.74 334.674 1047.74 330.115V309.481C1047.74 304.922 1044.05 301.227 1039.49 301.227Z" fill="#0F1011" stroke-width="1.65079" stroke="#28FEB4"></path><path d="M874.408 323.924C876.688 323.924 878.535 322.076 878.535 319.797C878.535 317.518 876.688 315.67 874.408 315.67C872.129 315.67 870.281 317.518 870.281 319.797C870.281 322.076 872.129 323.924 874.408 323.924Z" fill="#28FEB4"></path><path d="M950.755 316.359H894.353C892.454 316.359 890.914 317.899 890.914 319.799C890.914 321.698 892.454 323.238 894.353 323.238H950.755C952.655 323.238 954.194 321.698 954.194 319.799C954.194 317.899 952.655 316.359 950.755 316.359Z" fill="#4B4B51"></path><path d="M989.271 316.359H965.884C963.985 316.359 962.445 317.899 962.445 319.799C962.445 321.698 963.985 323.238 965.884 323.238H989.271C991.17 323.238 992.71 321.698 992.71 319.799C992.71 317.899 991.17 316.359 989.271 316.359Z" fill="#EC1F52"></path><path d="M1014.73 313.607V325.988M1022.98 313.607V325.988M1031.23 313.607V325.988" stroke-width="1.65079" stroke-linecap="round" stroke="#4B4B51"></path><path d="M1103.86 189.524C1117.54 189.524 1128.63 178.438 1128.63 164.762C1128.63 151.086 1117.54 140 1103.86 140C1090.19 140 1079.1 151.086 1079.1 164.762C1079.1 178.438 1090.19 189.524 1103.86 189.524Z" fill="#101E19" stroke-width="1.78836" stroke="#28FEB4"></path><path d="M1110.74 162.012H1096.99C1095.09 162.012 1093.55 163.551 1093.55 165.451V173.705C1093.55 175.604 1095.09 177.144 1096.99 177.144H1110.74C1112.64 177.144 1114.18 175.604 1114.18 173.705V165.451C1114.18 163.551 1112.64 162.012 1110.74 162.012Z" fill="#28FEB4" fill-opacity="0.16" stroke-width="1.78836" stroke="#28FEB4"></path><path d="M1097.67 162.013V157.61C1097.67 155.969 1098.32 154.394 1099.49 153.233C1100.65 152.072 1102.22 151.42 1103.86 151.42C1105.5 151.42 1107.08 152.072 1108.24 153.233C1109.4 154.394 1110.05 155.969 1110.05 157.61V162.013" stroke-width="1.78836" stroke-linecap="round" stroke="#28FEB4"></path><rect x="860.571" y="366.639" width="179.825" height="31.0688" rx="7.22222" fill="#171717"></rect><rect x="860.571" y="366.639" width="179.825" height="31.0688" rx="7.22222" stroke="#2B2A32" stroke-width="2.06349"></rect><path d="M878.717 383.521V387.174H877.506V383.535L874.308 377.702H875.628L878.139 382.448L880.677 377.702H881.915L878.717 383.521ZM891.223 382.448C891.223 383.402 891.092 384.248 890.831 384.987C890.574 385.72 890.187 386.296 889.668 386.713C889.15 387.126 888.506 387.332 887.736 387.332C886.97 387.332 886.326 387.13 885.803 386.727C885.285 386.319 884.895 385.75 884.634 385.021C884.377 384.292 884.248 383.439 884.248 382.462C884.248 381.504 884.377 380.655 884.634 379.917C884.895 379.179 885.285 378.601 885.803 378.184C886.326 377.762 886.97 377.551 887.736 377.551C888.506 377.551 889.15 377.755 889.668 378.163C890.187 378.571 890.574 379.142 890.831 379.876C891.092 380.61 891.223 381.467 891.223 382.448ZM889.971 382.448C889.971 381.187 889.797 380.222 889.448 379.553C889.104 378.883 888.534 378.548 887.736 378.548C886.938 378.548 886.365 378.885 886.016 379.56C885.672 380.234 885.5 381.201 885.5 382.462C885.5 383.723 885.679 384.684 886.037 385.344C886.394 386 886.961 386.328 887.736 386.328C888.534 386.328 889.104 385.998 889.448 385.337C889.797 384.672 889.971 383.709 889.971 382.448ZM900.49 377.702V384.106C900.49 384.743 900.359 385.305 900.097 385.791C899.841 386.277 899.476 386.656 899.004 386.926C898.536 387.197 897.984 387.332 897.346 387.332C896.695 387.332 896.136 387.197 895.668 386.926C895.205 386.651 894.849 386.27 894.602 385.784C894.354 385.298 894.23 384.739 894.23 384.106V377.702H895.413V384.147C895.413 384.867 895.581 385.406 895.915 385.764C896.255 386.121 896.732 386.3 897.346 386.3C897.965 386.3 898.442 386.121 898.777 385.764C899.116 385.406 899.286 384.867 899.286 384.147V377.702H900.49ZM910.251 380.357C910.251 380.83 910.148 381.242 909.942 381.596C909.74 381.949 909.465 382.24 909.116 382.469C908.768 382.698 908.376 382.866 907.94 382.971L910.747 387.174H909.316L906.73 383.109H905.45V387.174H904.253V377.702H906.688C907.858 377.702 908.743 377.927 909.343 378.376C909.949 378.821 910.251 379.482 910.251 380.357ZM908.972 380.357C908.972 379.748 908.798 379.312 908.449 379.051C908.101 378.785 907.56 378.652 906.826 378.652H905.45V382.173H906.826C907.505 382.173 908.032 382.036 908.408 381.761C908.784 381.481 908.972 381.013 908.972 380.357ZM925.029 378.679V381.871H928.537V382.854H925.029V386.218H929.335V387.174H923.832V377.702H929.211L929.073 378.679H925.029ZM937.164 387.174L933.828 378.844C933.832 378.95 933.842 379.126 933.855 379.374C933.874 379.617 933.892 379.908 933.91 380.247C933.933 380.582 933.952 380.937 933.965 381.314C933.979 381.69 933.986 382.061 933.986 382.428V387.174H932.879V377.702H934.495L937.886 386.066C937.881 385.933 937.865 385.69 937.838 385.337C937.81 384.98 937.785 384.549 937.762 384.044C937.739 383.54 937.728 383.006 937.728 382.442V377.702H938.835V387.174H937.164ZM945.509 385.819L948.067 377.702H949.271L946.1 387.174H944.862L941.691 377.702H942.977L945.509 385.819ZM957.815 377.702V378.658H955.711V386.218H957.815V387.174H952.395V386.218H954.5V378.658H952.395V377.702H957.815ZM967.997 380.357C967.997 380.83 967.894 381.242 967.687 381.596C967.486 381.949 967.21 382.24 966.862 382.469C966.513 382.698 966.121 382.866 965.686 382.971L968.492 387.174H967.061L964.475 383.109H963.196V387.174H961.999V377.702H964.434C965.603 377.702 966.488 377.927 967.089 378.376C967.694 378.821 967.997 379.482 967.997 380.357ZM966.717 380.357C966.717 379.748 966.543 379.312 966.195 379.051C965.846 378.785 965.305 378.652 964.571 378.652H963.196V382.173H964.571C965.25 382.173 965.777 382.036 966.153 381.761C966.529 381.481 966.717 381.013 966.717 380.357ZM977.841 382.448C977.841 383.402 977.711 384.248 977.449 384.987C977.192 385.72 976.805 386.296 976.287 386.713C975.769 387.126 975.124 387.332 974.354 387.332C973.588 387.332 972.944 387.13 972.421 386.727C971.903 386.319 971.513 385.75 971.252 385.021C970.995 384.292 970.867 383.439 970.867 382.462C970.867 381.504 970.995 380.655 971.252 379.917C971.513 379.179 971.903 378.601 972.421 378.184C972.944 377.762 973.588 377.551 974.354 377.551C975.124 377.551 975.769 377.755 976.287 378.163C976.805 378.571 977.192 379.142 977.449 379.876C977.711 380.61 977.841 381.467 977.841 382.448ZM976.589 382.448C976.589 381.187 976.415 380.222 976.067 379.553C975.723 378.883 975.152 378.548 974.354 378.548C973.556 378.548 972.983 378.885 972.634 379.56C972.29 380.234 972.118 381.201 972.118 382.462C972.118 383.723 972.297 384.684 972.655 385.344C973.013 386 973.579 386.328 974.354 386.328C975.152 386.328 975.723 385.998 976.067 385.337C976.415 384.672 976.589 383.709 976.589 382.448ZM985.285 387.174L981.949 378.844C981.954 378.95 981.963 379.126 981.977 379.374C981.995 379.617 982.013 379.908 982.032 380.247C982.055 380.582 982.073 380.937 982.087 381.314C982.1 381.69 982.107 382.061 982.107 382.428V387.174H981V377.702H982.616L986.007 386.066C986.003 385.933 985.987 385.69 985.959 385.337C985.932 384.98 985.906 384.549 985.883 384.044C985.861 383.54 985.849 383.006 985.849 382.442V377.702H986.956V387.174H985.285ZM996.773 377.702L997.31 387.174H996.161L995.865 382.228C995.852 381.894 995.838 381.554 995.824 381.21C995.81 380.866 995.801 380.536 995.797 380.22C995.792 379.903 995.79 379.621 995.79 379.374C995.79 379.126 995.79 378.934 995.79 378.796L994.194 385.475H992.997L991.284 378.796C991.289 378.929 991.294 379.126 991.298 379.388C991.303 379.644 991.305 379.936 991.305 380.261C991.31 380.587 991.307 380.921 991.298 381.265C991.294 381.605 991.284 381.921 991.271 382.215L991.016 387.174H989.895L990.432 377.702H992.096L993.63 384.189L995.095 377.702H996.773ZM1002.02 378.679V381.871H1005.53V382.854H1002.02V386.218H1006.33V387.174H1000.83V377.702H1006.21L1006.07 378.679H1002.02ZM1014.16 387.174L1010.82 378.844C1010.83 378.95 1010.84 379.126 1010.85 379.374C1010.87 379.617 1010.89 379.908 1010.9 380.247C1010.93 380.582 1010.95 380.937 1010.96 381.314C1010.97 381.69 1010.98 382.061 1010.98 382.428V387.174H1009.87V377.702H1011.49L1014.88 386.066C1014.88 385.933 1014.86 385.69 1014.83 385.337C1014.8 384.98 1014.78 384.549 1014.76 384.044C1014.73 383.54 1014.72 383.006 1014.72 382.442V377.702H1015.83V387.174H1014.16ZM1023.05 378.727V387.174H1021.86V378.727H1018.9V377.702H1026.05L1025.92 378.727H1023.05Z" fill="#BDC1C9"></path></svg></div>
</div>
</div>
</section>

<section id="who" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(24px, 3.2cqi, 40px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.12; letter-spacing: -0.03em; text-wrap: balance; text-align: center; color: #171717">Built for the way <span class="k-serif">your team works.</span></h2>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 260px), 1fr)); margin-top: clamp(36px, 6cqi, 80px); border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff; overflow: hidden"><div style="min-width: 0; box-sizing: border-box; padding: clamp(28px, 3.6cqi, 44px) clamp(22px, 2.6cqi, 32px); box-shadow: 1px 0 0 #E3E3EA, 0 1px 0 #E3E3EA"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="M4 22V4a1 1 0 0 1 .4-.8A6 6 0 0 1 8 2c3 0 5 2 7.333 2q2 0 3.067-.8A1 1 0 0 1 20 4v10a1 1 0 0 1-.4.8A6 6 0 0 1 16 16c-3 0-5-2-8-2a6 6 0 0 0-4 1.528"></path></svg><h3 style="margin: 20px 0 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(22px, 2.1cqi, 26px); line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">Program leaders</h3><p style="margin: 10px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Evaluate a focused workflow before committing to broader adoption.</p></div><div style="min-width: 0; box-sizing: border-box; padding: clamp(28px, 3.6cqi, 44px) clamp(22px, 2.6cqi, 32px); box-shadow: 1px 0 0 #E3E3EA, 0 1px 0 #E3E3EA"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><rect x="16" y="16" width="6" height="6" rx="1"></rect><rect x="2" y="16" width="6" height="6" rx="1"></rect><rect x="9" y="2" width="6" height="6" rx="1"></rect><path d="M5 16v-3a1 1 0 0 1 1-1h12a1 1 0 0 1 1 1v3"></path><path d="M12 12V8"></path></svg><h3 style="margin: 20px 0 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(22px, 2.1cqi, 26px); line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">IT &amp; architecture</h3><p style="margin: 10px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Assess deployment dependencies and operating responsibilities.</p></div><div style="min-width: 0; box-sizing: border-box; padding: clamp(28px, 3.6cqi, 44px) clamp(22px, 2.6cqi, 32px); box-shadow: 1px 0 0 #E3E3EA, 0 1px 0 #E3E3EA"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z"></path><path d="m9 12 2 2 4-4"></path></svg><h3 style="margin: 20px 0 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(22px, 2.1cqi, 26px); line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">Security &amp; compliance</h3><p style="margin: 10px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Inspect identity boundaries and available operational evidence.</p></div></div>
</div>
</section>
<section id="faq" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; gap: 24px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 260px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance">FAQs</h2>
</div>
<div style="flex: 2.2 1 480px; min-width: 0; border-top: 1px solid #E3E3EA">
<details class="k-faq">
<summary><span>Is Kinotic CMMC certified or FedRAMP authorized?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>No such certification or authorization is claimed. Evaluate the application and environment against applicable requirements with your security and compliance teams.</p>
</details>
<details class="k-faq">
<summary><span>Do we need to replace our existing systems?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Not necessarily. Start with one application or workflow. Assess integration requirements, data ownership and any changes needed to existing software before choosing an approach.</p>
</details>
<details class="k-faq">
<summary><span>Can we use AI coding tools?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Kinotic supports structured development workflows with supported coding agents. Explore the quickstart to understand the current tools and setup requirements.</p>
</details>
<details class="k-faq">
<summary><span>How do we get started?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Bring one application to a fit discussion, or <a href="https://portal.kinotic.ai/signup" style="color: #087A58; text-underline-offset: 3px">start the free beta</a> with non-sensitive test data. Review beta limits and operating requirements before expanding the evaluation.</p>
</details>
</div>
</div>
</section>
</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Build with AI.</span><span class="k-serif" style="display: block">Run with Kinotic.</span></h2>
<p style="margin: 24px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #AFAFB4; text-wrap: balance">Bring one application. Let’s explore what it needs to run.</p>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 16px; margin-top: 36px">
<NuxtLink class="k-btn" to="/" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Discuss your application <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<a class="k-btn" href="https://portal.kinotic.ai/signup" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: transparent; color: #ffffff; border: 1px solid rgba(255,255,255,0.7)">Start the free beta</a>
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
.k-site-industries-government-and-defense .k-ind-art{display:none;position:absolute;top:50%;right:clamp(8px,3cqi,48px);width:min(36%,400px);height:auto;transform:translateY(-50%);pointer-events:none}
.k-site-industries-government-and-defense .k-ind-num{font-family:var(--font-mono);font-size:13px;color:#BE123C}
.k-site-industries-government-and-defense .k-ind-card{display:flex;flex-direction:column;min-width:0;box-sizing:border-box;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-industries-government-and-defense .k-ind-card>.k-ft-stage{flex:none;min-height:280px;padding:18px}
.k-site-industries-government-and-defense .k-ind-card>div:last-child{padding:24px 18px 20px}
.k-site-industries-government-and-defense .k-ind-row{display:flex;flex-wrap:wrap;align-items:baseline;gap:6px 32px;padding:22px 0;border-bottom:1px solid #E3E3EA}
.k-site-industries-government-and-defense .k-ind-row>h3{flex:1 1 220px;margin:0;font-family:var(--font-display);font-weight:500;font-size:22px;line-height:1.2;letter-spacing:-.01em;color:#171717}
.k-site-industries-government-and-defense .k-ind-row>p{flex:1.6 1 320px;margin:0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-industries-government-and-defense .k-ind-step{min-width:0;box-sizing:border-box;padding:24px 22px;background:#ffffff}
@container kpage (min-width: 860px){.k-site-industries-government-and-defense .k-ind-art{display:block}}
.k-site-industries-government-and-defense .k-sol-art{display:none;position:absolute;top:50%;right:clamp(-40px,-1cqi,0px);width:min(46%,560px);height:auto;transform:translateY(-46%);pointer-events:none}
.k-site-industries-government-and-defense .k-sol-eye{margin:0 0 18px;font-family:var(--font-display);font-size:clamp(17px,1.6cqi,20px);letter-spacing:-.01em;color:#087A58}
.k-site-industries-government-and-defense .k-demo{display:flex;flex-direction:column;gap:8px;margin-top:14px;font-family:var(--font-mono);font-size:12px;line-height:1.5}
.k-site-industries-government-and-defense .k-demo>span{display:flex;gap:10px;padding:8px 10px;border-radius:6px;white-space:nowrap;overflow:hidden}
.k-site-industries-government-and-defense .k-demo>span>i{flex:none;font-style:normal;color:#8A8A92}
.k-site-industries-government-and-defense .k-demo>.is-code{background:#0F1011;color:#E3E3EA}
.k-site-industries-government-and-defense .k-demo>.is-run{border:1px solid rgba(0,159,104,.4);background:#F4FFFB;color:#075E45}
@container kpage (min-width: 860px){.k-site-industries-government-and-defense .k-sol-art{display:block}}
.k-site-industries-government-and-defense .k-hero-art{display:none;position:absolute;width:clamp(170px,18cqi,250px);height:auto;pointer-events:none}
@container kpage (min-width: 981px){.k-site-industries-government-and-defense .k-hero-art{display:block}}
.k-site-industries-government-and-defense .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-industries-government-and-defense .k-soc:hover{opacity:1}
.k-site-industries-government-and-defense .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-industries-government-and-defense a{color:#EC1F52}
.k-site-industries-government-and-defense a:hover{color:#D31346}
.k-site-industries-government-and-defense .k-page{container-type:inline-size;container-name:kpage}
.k-site-industries-government-and-defense .k-page a:focus-visible,.k-site-industries-government-and-defense .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-industries-government-and-defense .k-btn{transition:filter .15s ease}
.k-site-industries-government-and-defense .k-btn:hover{filter:brightness(1.12)}
.k-site-industries-government-and-defense .k-link:hover,.k-site-industries-government-and-defense .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-industries-government-and-defense .k-card{transition:box-shadow .15s ease}
.k-site-industries-government-and-defense .k-ai{transition:background-color .15s ease}
.k-site-industries-government-and-defense .k-ai:hover{background:#F3F3F4 !important}
.k-site-industries-government-and-defense .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-industries-government-and-defense .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-industries-government-and-defense .k-ai-tab:hover{background:#F9F9F9}
.k-site-industries-government-and-defense .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-industries-government-and-defense .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-industries-government-and-defense .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-industries-government-and-defense .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-industries-government-and-defense .k-page section[id]{scroll-margin-top:120px}
.k-site-industries-government-and-defense .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-industries-government-and-defense .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-industries-government-and-defense .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-industries-government-and-defense .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-industries-government-and-defense .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-industries-government-and-defense .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-industries-government-and-defense .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-industries-government-and-defense .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-industries-government-and-defense .k-logo{display:block}
.k-site-industries-government-and-defense .k-logo-light{display:none}
.k-site-industries-government-and-defense .k-logo-dark{display:block}
.k-site-industries-government-and-defense .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-industries-government-and-defense .k-nav-link,.k-site-industries-government-and-defense .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-industries-government-and-defense .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-industries-government-and-defense .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-industries-government-and-defense .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-industries-government-and-defense .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-industries-government-and-defense .k-menu.is-open{display:flex}
.k-site-industries-government-and-defense .k-menu-links{display:flex;flex-direction:column}
.k-site-industries-government-and-defense .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-industries-government-and-defense .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-industries-government-and-defense .k-dd-chev{transition:transform .15s ease}
.k-site-industries-government-and-defense .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-industries-government-and-defense .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-industries-government-and-defense .k-dd.is-open .k-dd-panel{display:flex}
.k-site-industries-government-and-defense .k-mega-col{display:flex;flex-direction:column}
.k-site-industries-government-and-defense .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-industries-government-and-defense .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-industries-government-and-defense .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-industries-government-and-defense .k-mega-feat{display:none}
.k-site-industries-government-and-defense .k-mega-img{height:170px;border-radius:14px}
.k-site-industries-government-and-defense .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-industries-government-and-defense .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-industries-government-and-defense .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-industries-government-and-defense .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-industries-government-and-defense .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-industries-government-and-defense .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-industries-government-and-defense .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-industries-government-and-defense .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-industries-government-and-defense .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-industries-government-and-defense .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-industries-government-and-defense .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-industries-government-and-defense .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-industries-government-and-defense .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-industries-government-and-defense .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-industries-government-and-defense .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-industries-government-and-defense .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-industries-government-and-defense .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-industries-government-and-defense .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-industries-government-and-defense .k-acc-ico{flex:none;color:#28FEB4}
.k-site-industries-government-and-defense .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-industries-government-and-defense .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-industries-government-and-defense .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-industries-government-and-defense .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-industries-government-and-defense .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-industries-government-and-defense .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-industries-government-and-defense .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-industries-government-and-defense .k-mint{color:#28FEB4}
.k-site-industries-government-and-defense .k-red{color:#F84C77}
.k-site-industries-government-and-defense .k-dim{color:#8A8A92}
.k-site-industries-government-and-defense .k-white{color:#ffffff}
.k-site-industries-government-and-defense .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-industries-government-and-defense .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-industries-government-and-defense .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-industries-government-and-defense .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-industries-government-and-defense .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-industries-government-and-defense .k-in{padding-left:2ch}
.k-site-industries-government-and-defense .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-industries-government-and-defense .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-industries-government-and-defense .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-industries-government-and-defense .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-industries-government-and-defense .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-industries-government-and-defense .k-row:last-child{border-bottom:0}
.k-site-industries-government-and-defense .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-industries-government-and-defense .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-industries-government-and-defense .k-job{display:flex;align-items:center;gap:12px}
.k-site-industries-government-and-defense .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-industries-government-and-defense .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-industries-government-and-defense .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-industries-government-and-defense .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-industries-government-and-defense .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-industries-government-and-defense .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-industries-government-and-defense .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-industries-government-and-defense .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-industries-government-and-defense .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-industries-government-and-defense .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-industries-government-and-defense .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-industries-government-and-defense .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-industries-government-and-defense .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-industries-government-and-defense .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-industries-government-and-defense .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-industries-government-and-defense .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-industries-government-and-defense .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-industries-government-and-defense .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-industries-government-and-defense .k-trace{position:relative}
.k-site-industries-government-and-defense .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-industries-government-and-defense .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-industries-government-and-defense .k-trace>div{position:relative;z-index:1}
.k-site-industries-government-and-defense .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-industries-government-and-defense .k-trace::before,.k-site-industries-government-and-defense .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-industries-government-and-defense .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-industries-government-and-defense .k-ping.is-red{border-color:#EC1F52}
.k-site-industries-government-and-defense .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-industries-government-and-defense .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-industries-government-and-defense .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-industries-government-and-defense .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-industries-government-and-defense .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-industries-government-and-defense .k-code>div,.k-site-industries-government-and-defense .k-job,.k-site-industries-government-and-defense .k-span,.k-site-industries-government-and-defense .k-stat,.k-site-industries-government-and-defense .k-table,.k-site-industries-government-and-defense .k-ent{animation:k-rise .5s ease both}
.k-site-industries-government-and-defense .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-industries-government-and-defense .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-industries-government-and-defense .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-industries-government-and-defense .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-industries-government-and-defense .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-industries-government-and-defense .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-industries-government-and-defense .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-industries-government-and-defense .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-industries-government-and-defense .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-industries-government-and-defense .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-industries-government-and-defense .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-industries-government-and-defense .k-job:nth-child(1){animation-delay:0ms}
.k-site-industries-government-and-defense .k-job:nth-child(2){animation-delay:90ms}
.k-site-industries-government-and-defense .k-job:nth-child(3){animation-delay:180ms}
.k-site-industries-government-and-defense .k-job:nth-child(4){animation-delay:270ms}
.k-site-industries-government-and-defense .k-job:nth-child(5){animation-delay:360ms}
.k-site-industries-government-and-defense .k-span:nth-child(1){animation-delay:0ms}
.k-site-industries-government-and-defense .k-span:nth-child(2){animation-delay:90ms}
.k-site-industries-government-and-defense .k-span:nth-child(3){animation-delay:180ms}
.k-site-industries-government-and-defense .k-span:nth-child(4){animation-delay:270ms}
.k-site-industries-government-and-defense .k-span:nth-child(5){animation-delay:360ms}
.k-site-industries-government-and-defense .k-stat:nth-child(2){animation-delay:100ms}
.k-site-industries-government-and-defense .k-table{animation-delay:200ms}
.k-site-industries-government-and-defense .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-industries-government-and-defense .k-ent:not(.is-on){animation-delay:250ms}
.k-site-industries-government-and-defense .k-join{animation:k-flow .9s linear infinite}
.k-site-industries-government-and-defense .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-industries-government-and-defense .k-live::before,.k-site-industries-government-and-defense .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-industries-government-and-defense .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-industries-government-and-defense .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-industries-government-and-defense .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-industries-government-and-defense .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-industries-government-and-defense .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-industries-government-and-defense .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-industries-government-and-defense .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-industries-government-and-defense .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-industries-government-and-defense .k-toggle{display:none}
.k-site-industries-government-and-defense .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-industries-government-and-defense .k-menu,.k-site-industries-government-and-defense .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-industries-government-and-defense .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-industries-government-and-defense .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-industries-government-and-defense .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-industries-government-and-defense .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-industries-government-and-defense .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-industries-government-and-defense .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-industries-government-and-defense .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-industries-government-and-defense .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-industries-government-and-defense .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-industries-government-and-defense .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-industries-government-and-defense .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-industries-government-and-defense .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-industries-government-and-defense .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-industries-government-and-defense .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-industries-government-and-defense .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-industries-government-and-defense .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-industries-government-and-defense .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-industries-government-and-defense .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-industries-government-and-defense .k-menu-links .k-mega-over{display:none}}
.k-site-industries-government-and-defense .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-industries-government-and-defense .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-industries-government-and-defense .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-industries-government-and-defense .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-industries-government-and-defense .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-industries-government-and-defense .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-industries-government-and-defense .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-industries-government-and-defense .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-industries-government-and-defense .k-ft-bar b{font-weight:600;color:#171717}
.k-site-industries-government-and-defense .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-industries-government-and-defense .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-industries-government-and-defense .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-industries-government-and-defense .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-industries-government-and-defense .k-ft-r:first-child{border-top:0}
.k-site-industries-government-and-defense .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-industries-government-and-defense .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-industries-government-and-defense .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-industries-government-and-defense .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-industries-government-and-defense .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-industries-government-and-defense .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-industries-government-and-defense .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-industries-government-and-defense .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-industries-government-and-defense .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-industries-government-and-defense .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-industries-government-and-defense .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-industries-government-and-defense .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-industries-government-and-defense .k-ft-mut{color:#71717A}
.k-site-industries-government-and-defense .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-industries-government-and-defense .k-ft-ic.is-ok{background:#009F68}
.k-site-industries-government-and-defense .k-ft-ic.is-bad{background:#EC1F52}
.k-site-industries-government-and-defense .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-industries-government-and-defense .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-industries-government-and-defense .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-industries-government-and-defense .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-industries-government-and-defense .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-industries-government-and-defense .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-industries-government-and-defense .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-industries-government-and-defense .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-industries-government-and-defense .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-industries-government-and-defense .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-industries-government-and-defense .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-industries-government-and-defense .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-industries-government-and-defense .k-ft-pop{display:block}}
.k-site-industries-government-and-defense .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-industries-government-and-defense .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-industries-government-and-defense .k-faq>summary::-webkit-details-marker{display:none}
.k-site-industries-government-and-defense .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-industries-government-and-defense .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-industries-government-and-defense .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-industries-government-and-defense .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-industries-government-and-defense .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-industries-government-and-defense .k-pm-side{display:flex}
.k-site-industries-government-and-defense .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-industries-government-and-defense .k-acc-item{flex:0 0 94px}
.k-site-industries-government-and-defense .k-acc-item.is-open{flex:1 1 0}
.k-site-industries-government-and-defense .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-industries-government-and-defense .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-industries-government-and-defense .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-industries-government-and-defense .k-acc-body{flex:1;padding:32px}
.k-site-industries-government-and-defense .k-acc-media{flex:1;min-height:300px}
.k-site-industries-government-and-defense .k-acc-top{flex-direction:column}
.k-site-industries-government-and-defense .k-side{display:flex}
.k-site-industries-government-and-defense .k-join{display:block}
.k-site-industries-government-and-defense .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-industries-government-and-defense .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-industries-government-and-defense .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-industries-government-and-defense .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-industries-government-and-defense .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-industries-government-and-defense .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-industries-government-and-defense .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-industries-government-and-defense .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-industries-government-and-defense .k-ck-sw.is-on{background:#171717}
.k-site-industries-government-and-defense .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-industries-government-and-defense .k-ck-sw:focus-visible,.k-site-industries-government-and-defense .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-industries-government-and-defense .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-industries-government-and-defense .k-ck-btn:hover{background:#F4F4F6}
.k-site-industries-government-and-defense .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-industries-government-and-defense .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-industries-government-and-defense .k-ck,.k-site-industries-government-and-defense .k-ck-sw,.k-site-industries-government-and-defense .k-ck-sw::after{animation:none;transition:none}}
</style>
