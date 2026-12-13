<script setup lang="ts">
// Ported from the "Enterprise" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Kinotic for Enterprise — A foundation your team can own', description: 'Give every team the same foundation for data, identity, services, deployment and failure modes, so new applications stop arriving with new operating models.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-enterprise">
<div class="k-page" :class="ui.slideCls" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteNav />

<div style="background: #F9F9F9">
<div style="position: relative; isolation: isolate; overflow: hidden; border-radius: 0 0 clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px); background: radial-gradient(ellipse 44% 58% at 0% 100%, rgba(31,203,148,0.4) 0%, transparent 100%), radial-gradient(ellipse 44% 62% at 100% 0%, rgba(236,31,82,0.46) 0%, transparent 100%), #08090A">
<div aria-hidden="true" style="position: absolute; inset: 0; z-index: -1; background-image: linear-gradient(rgba(255,255,255,0.09) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,0.09) 1px, transparent 1px); background-size: clamp(56px, 5.625cqi, 108px) clamp(56px, 5.625cqi, 108px); background-position: 50% 0"></div>
<div aria-hidden="true" style="position: absolute; inset: 0; z-index: -1; background: radial-gradient(ellipse 70% 60% at 38% 56%, #08090A 0%, rgba(8,9,10,0.84) 55%, transparent 100%)"></div>
<section id="home" style="position: relative; box-sizing: border-box; min-height: clamp(620px, 60cqi, 860px); display: flex; align-items: center; padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(40px, 6cqi, 88px)) 0 clamp(56px, 8cqi, 110px)">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); width: 100%; display: flex; flex-wrap: wrap; align-items: center; gap: 48px clamp(32px, 6cqi, 84px)">
<div style="flex: 1.25 1 420px; min-width: 0">
<div style="margin: 0 0 18px; font-family: var(--font-mono); font-size: 14px; letter-spacing: 0.08em; text-transform: uppercase; color: #28FEB4">Kinotic for enterprise</div>
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(36px, 4.6cqi, 62px); line-height: 1.05; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance">A foundation <span class="k-serif">your team can own.</span></h1>
<p style="margin: 24px 0 0; max-width: 600px; font-family: var(--font-display); font-weight: 400; font-size: clamp(17px, 1.6cqi, 19px); line-height: 1.45; letter-spacing: -0.01em; color: #BDC1C9; text-wrap: pretty">One shared platform and a repeatable operating model for AI-built applications.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 16px; margin-top: 40px">
<NuxtLink class="k-btn" to="/contact" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 48px; padding: 0 26px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: var(--brand-green); color: #08090A">Application Evaluation <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<NuxtLink class="k-btn" to="/platform" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; min-height: 48px; padding: 0 26px; border: 1px solid #ffffff; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: transparent; color: #ffffff">Explore Architecture</NuxtLink>
</div>
</div>
<div style="flex: 1 1 340px; min-width: 0; max-width: 460px; margin: 0 auto">
<div class="k-ent-glass" aria-hidden="true"><div class="k-ent-cap">Applications</div><div style="display: flex; flex-direction: column; gap: 8px; margin-top: 12px"><div class="k-ent-app"><span><i></i>claims-intake</span><span class="k-ent-tag">In evaluation</span></div><div class="k-ent-app"><span><i></i>field-audit</span><span class="k-ent-tag">Proposed</span></div><div class="k-ent-app"><span><i></i>vendor-portal</span><span class="k-ent-tag">Proposed</span></div></div><div style="display: flex; justify-content: center; padding: 10px 0"><svg viewBox="0 0 24 28" width="24" height="28" fill="none" stroke="#28FEB4" stroke-opacity="0.7" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round"><path d="M12 2v22M6 18l6 6 6-6" stroke-dasharray="3 4"></path></svg></div><div class="k-ent-cap">One operating model</div><div class="k-ent-base" style="margin-top: 12px"><span>Data</span><span>Identity</span><span>Services</span><span>Deployment</span><span>Telemetry</span></div></div>
</div>
</div>
</section>
</div>
</div>

<main>
<section id="problem" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; align-items: flex-start; gap: 40px clamp(32px, 8.6cqi, 110px)">
<div style="flex: 1 1 340px; min-width: 0; max-width: 500px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.9cqi, 50px); line-height: 1.12; letter-spacing: -0.03em; text-wrap: balance; color: #171717">The application outlives <span class="k-serif">the prototype.</span></h2>
<p style="margin: 22px 0 0; max-width: 500px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #45444A; text-wrap: pretty">Someone must understand its data, identity, services, deployment, and failure modes. When those decisions are different for every app, each useful idea arrives with a new operating model. Give teams a clearer starting point.</p>
</div>
<div style="flex: 1.1 1 400px; min-width: 0; display: flex; flex-direction: column; gap: 24px">
<div style="box-sizing: border-box; display: flex; align-items: center; gap: clamp(16px, 2.6cqi, 32px); padding: clamp(18px, 2.2cqi, 26px) 24px; border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff"><div style="flex: none; display: flex; align-items: center; justify-content: center; width: 64px; height: 64px; border-radius: 8px; background: rgba(251,213,222,0.24)"><svg viewBox="0 0 32 32" width="32" height="32" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M16 3.5l10.5 3.6v8.1c0 6.2-4.3 10.6-10.5 13.3C9.8 25.8 5.5 21.4 5.5 15.2V7.1z"></path></svg></div><div style="min-width: 0"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; letter-spacing: -0.01em; color: #171717">Enterprise security</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Know who can sign in, what each person can reach, and that each customer's data stays separate.</p></div></div><div style="box-sizing: border-box; display: flex; align-items: center; gap: clamp(16px, 2.6cqi, 32px); padding: clamp(18px, 2.2cqi, 26px) 24px; border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff"><div style="flex: none; display: flex; align-items: center; justify-content: center; width: 64px; height: 64px; border-radius: 8px; background: rgba(251,213,222,0.24)"><svg viewBox="0 0 32 32" width="32" height="32" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M16 3.5l11 5.8v13.4l-11 5.8-11-5.8V9.3z"></path><path d="M5 9.3l11 5.900 11-5.900M16 15.2v13.300"></path></svg></div><div style="min-width: 0"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; letter-spacing: -0.01em; color: #171717">Deployment</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Know how a change moves from code to a running environment.</p></div></div><div style="box-sizing: border-box; display: flex; align-items: center; gap: clamp(16px, 2.6cqi, 32px); padding: clamp(18px, 2.2cqi, 26px) 24px; border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff"><div style="flex: none; display: flex; align-items: center; justify-content: center; width: 64px; height: 64px; border-radius: 8px; background: rgba(251,213,222,0.24)"><svg viewBox="0 0 32 32" width="32" height="32" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="4" y="4" width="10" height="10" rx="2.5"></rect><rect x="18" y="4" width="10" height="10" rx="2.5"></rect><rect x="4" y="18" width="10" height="10" rx="2.5"></rect><rect x="18" y="18" width="10" height="10" rx="2.5"></rect></svg></div><div style="min-width: 0"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; letter-spacing: -0.01em; color: #171717">Services</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Know which services the application exposes and depends on.</p></div></div><div style="box-sizing: border-box; display: flex; align-items: center; gap: clamp(16px, 2.6cqi, 32px); padding: clamp(18px, 2.2cqi, 26px) 24px; border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff"><div style="flex: none; display: flex; align-items: center; justify-content: center; width: 64px; height: 64px; border-radius: 8px; background: rgba(251,213,222,0.24)"><svg viewBox="0 0 32 32" width="32" height="32" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 4v24h24"></path><path d="M10 22v-6M15 22V10M20 22v-8M25 22V8"></path></svg></div><div style="min-width: 0"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; letter-spacing: -0.01em; color: #171717">Failure modes</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Know what can break, how you find out and who responds.</p></div></div><div style="box-sizing: border-box; display: flex; align-items: center; gap: clamp(16px, 2.6cqi, 32px); padding: clamp(18px, 2.2cqi, 26px) 24px; border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff"><div style="flex: none; display: flex; align-items: center; justify-content: center; width: 64px; height: 64px; border-radius: 8px; background: rgba(251,213,222,0.24)"><svg viewBox="0 0 32 32" width="32" height="32" fill="none" stroke="#EC1F52" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><ellipse cx="16" cy="8" rx="10" ry="4"></ellipse><path d="M6 8v16c0 2.2 4.5 4 10 4s10-1.8 10-4V8M6 16c0 2.2 4.5 4 10 4s10-1.8 10-4"></path></svg></div><div style="min-width: 0"><h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; letter-spacing: -0.01em; color: #171717">Data</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Know where application data lives and who is responsible for it.</p></div></div>
</div>
</div>
</section>
<section id="prove" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0 auto; max-width: 900px; text-align: center; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.9cqi, 50px); line-height: 1.12; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Prove the value <span class="k-serif">before introducing operational data.</span></h2>
<p style="margin: 20px auto 0; max-width: 700px; text-align: center; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #45444A; text-wrap: pretty">A synthetic-data demonstration can help your team understand the platform. Any use with operational or regulated data requires the appropriate review and authorization for that deployment.</p>
<div style="display: flex; flex-wrap: wrap; gap: 20px; margin-top: clamp(32px, 5cqi, 60px)">
<article style="flex: 1 1 380px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; padding: clamp(26px, 3.4cqi, 40px); border: 1px solid #2B2A32; border-radius: var(--radius-xl); background: #0F1011; overflow: hidden">
<div style="display: flex; align-items: flex-start; justify-content: space-between; gap: 12px">
<div style="flex: 1 1 0; min-width: 0">
<div style="font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.12em; text-transform: uppercase; color: #8A8A92"><span style="color: #28FEB4">01</span> · Kinotic Cloud</div>
<h3 style="margin: 16px 0 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(24px, 2.7cqi, 30px); line-height: 1.2; letter-spacing: -0.01em; color: #ffffff; text-wrap: balance">Evaluate with synthetic data</h3>
</div>
<div class="k-illo" aria-hidden="true" style="position: relative; flex: none; width: clamp(130px, 42%, 230px); aspect-ratio: 364.667 / 280; margin: -22px -22px -10px 0">
<img src="/images/site/kinotic-cloud-illustration.svg" alt="" style="display: block; width: 100%; height: 100%" loading="lazy" decoding="async">
<span class="k-ping is-red" style="left: 39.7%; top: 35.4%; animation-delay: 0s"></span><span class="k-ping" style="left: 62.3%; top: 47.5%; animation-delay: 0.9s"></span><span class="k-ping" style="left: 50.8%; top: 67.9%; animation-delay: 1.8s"></span>
</div>
</div>
<p style="margin: 28px 0 0; font-family: var(--font-body); font-size: 17px; line-height: 1.5; color: #BDC1C9; text-wrap: pretty">Build one representative, non-sensitive workflow in a standalone evaluation. Agree on success criteria upfront.</p>
<p style="margin: auto 0 0; padding-top: 28px; font-family: var(--font-body); font-weight: 600; font-size: 16px; line-height: 1.45; color: #ffffff"><span style="display: block; padding-top: 24px; border-top: 1px solid #2B2A32">No FCI, CUI, classified information or proprietary program material. No connections to live systems.</span></p>
</article>
<article style="flex: 1 1 380px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; padding: clamp(26px, 3.4cqi, 40px); border: 1px solid #2B2A32; border-radius: var(--radius-xl); background: #0F1011; overflow: hidden">
<div style="display: flex; align-items: flex-start; justify-content: space-between; gap: 12px">
<div style="flex: 1 1 0; min-width: 0">
<div style="font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.12em; text-transform: uppercase; color: #8A8A92"><span style="color: #28FEB4">02</span> · Kinotic Enterprise</div>
<h3 style="margin: 16px 0 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(24px, 2.7cqi, 30px); line-height: 1.2; letter-spacing: -0.01em; color: #ffffff; text-wrap: balance">Deploy in your environment</h3>
</div>
<div class="k-illo" aria-hidden="true" style="position: relative; flex: none; width: clamp(130px, 42%, 230px); aspect-ratio: 364.667 / 280; margin: -22px -22px -10px 0">
<svg viewBox="0 0 364.667 280" width="100%" height="100%" fill="none" style="display: block"><defs><radialGradient id="k-reg-g" cx="0" cy="0" r="1" gradientUnits="userSpaceOnUse" gradientTransform="translate(182.333 140) scale(182.333 140)"><stop stop-color="#28FEB4" stop-opacity="0.2"></stop><stop offset="0.7" stop-color="#28FEB4" stop-opacity="0"></stop></radialGradient></defs><rect width="364.667" height="280" fill="url(#k-reg-g)"></rect><polygon points="182,152 282,192 182,232 82,192" stroke="#28FEB4" stroke-opacity="0.45" stroke-width="1.4" stroke-linejoin="round" fill="#28FEB4" fill-opacity="0.04"></polygon><polygon points="182,102 282,142 182,182 82,142" stroke="#28FEB4" stroke-opacity="0.7" stroke-width="1.4" stroke-linejoin="round" fill="#28FEB4" fill-opacity="0.07"></polygon><polygon points="182,52 282,92 182,132 82,92" stroke="#28FEB4" stroke-opacity="1" stroke-width="1.4" stroke-linejoin="round" fill="#28FEB4" fill-opacity="0.1"></polygon></svg>
</div>
</div>
<p style="margin: 28px 0 0; font-family: var(--font-body); font-size: 17px; line-height: 1.5; color: #BDC1C9; text-wrap: pretty">Install in your organization’s Kubernetes environment. Your teams review it before operational data is introduced.</p>
<p style="margin: auto 0 0; padding-top: 28px; font-family: var(--font-body); font-weight: 600; font-size: 16px; line-height: 1.45; color: #ffffff"><span style="display: block; padding-top: 24px; border-top: 1px solid #2B2A32">You choose the environment. You govern access. You approve production use.</span></p>
</article>
</div>
</div>
</section>
<section id="capabilities" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div style="display: flex; flex-wrap: wrap; align-items: baseline; justify-content: space-between; gap: 8px 24px; padding-bottom: 18px; border-bottom: 1px solid #E3E3EA">
<span style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.1em; text-transform: uppercase; color: #087A58">Capabilities</span>
</div>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 320px), 1fr)); gap: 20px; margin-top: clamp(24px, 3.2cqi, 40px)">
<article class="k-ent-card">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>Platform</span><span>/</span><b>Applications</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Applications</span><span class="k-ft-chip is-ok">One model</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Application</span><span class="is-fit">Projects</span><span class="is-fit">Entities</span><span class="is-fit">Services</span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">claims-intake</span></span><span class="is-fit"><span class="k-ft-mono">2</span></span><span class="is-fit"><span class="k-ft-mono">8</span></span><span class="is-fit"><span class="k-ft-mono">4</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">field-audit</span></span><span class="is-fit"><span class="k-ft-mono">1</span></span><span class="is-fit"><span class="k-ft-mono">5</span></span><span class="is-fit"><span class="k-ft-mono">2</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">vendor-portal</span></span><span class="is-fit"><span class="k-ft-mono">2</span></span><span class="is-fit"><span class="k-ft-mono">6</span></span><span class="is-fit"><span class="k-ft-mono">3</span></span></div></div></div></div>
</div>
<div>
<p class="k-ft-eye">01</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">Define a common application model.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Organize applications, projects, entities, and services within one platform. Evaluate a shared set of patterns against the work your teams actually need to deliver.</p>
</div>
</article>
<article class="k-ent-card">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>claims-intake</span><span>/</span><b>Operations</b></div><div class="k-ft-body"><div class="k-ft-h"><span>claims-intake</span><span class="k-ft-chip is-ok">Running</span></div><div class="k-ft-field"><span>Deployed from</span><span style="flex: 1 1 0"></span><span style="color: #171717"><span class="k-ft-mono">5d1e8a3</span> on main</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Operators can inspect</span><span class="is-fit">Source</span></div><div class="k-ft-r"><span class="is-wide">Deployment history</span><span class="is-fit"><span class="k-ft-chip is-ok">Platform</span></span></div><div class="k-ft-r"><span class="is-wide">Logs, traces, metrics</span><span class="is-fit"><span class="k-ft-chip is-ok">Platform</span></span></div><div class="k-ft-r"><span class="is-wide">Paging and on-call</span><span class="is-fit"><span class="k-ft-chip is-warn">Your systems</span></span></div><div class="k-ft-r"><span class="is-wide">Long-term retention</span><span class="is-fit"><span class="k-ft-chip is-warn">Your systems</span></span></div></div></div></div>
</div>
<div>
<p class="k-ft-eye">02</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">Make operations inspectable.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Review the platform’s deployment information and available telemetry in the context of one workload. Establish what your operators can diagnose and what additional systems they need.</p>
</div>
</article>
<article class="k-ent-card">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>claims-intake</span><span>/</span><b>Deployment review</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Proposed deployment</span><span class="k-ft-chip is-info">In review</span></div><div class="k-ft-field"><span>Environment</span><span style="flex: 1 1 0"></span><span style="color: #171717">Customer-controlled Kubernetes</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">To confirm</span><span class="is-fit">Status</span></div><div class="k-ft-r"><span class="is-wide">Dependencies</span><span class="is-fit"><span class="k-ft-chip is-ok">Confirmed</span></span></div><div class="k-ft-r"><span class="is-wide">Identity configuration</span><span class="is-fit"><span class="k-ft-chip is-warn">Open</span></span></div><div class="k-ft-r"><span class="is-wide">License</span><span class="is-fit"><span class="k-ft-chip is-warn">Open</span></span></div><div class="k-ft-r"><span class="is-wide">Responsibilities</span><span class="is-fit"><span class="k-ft-chip is-warn">Open</span></span></div></div></div></div>
</div>
<div>
<p class="k-ft-eye">03</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">Make the deployment boundary explicit.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Assess a managed or customer-controlled environment with your infrastructure and security teams. Confirm the dependencies, identity configuration, license, and responsibilities that apply to your proposed deployment.</p>
</div>
</article>
</div>
</div>
</section>
<section id="evaluate" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div class="k-grain" style="box-sizing: border-box; display: flex; flex-wrap: wrap; align-items: center; gap: 40px clamp(32px, 6cqi, 80px); padding: clamp(40px, 6.4cqi, 84px) clamp(24px, 6.25cqi, 80px); border-radius: clamp(20px, 2.8cqi, 32px); background: radial-gradient(ellipse 30% 46% at 0% 104%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 62% 90% at 14% 0%, rgba(20,52,41,0.95) 0%, transparent 100%), radial-gradient(ellipse 44% 80% at 100% 100%, rgba(20,52,41,0.7) 0%, transparent 100%), #08090A">
<div style="flex: 1.5 1 360px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.75cqi, 48px); line-height: 1.1; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Make the next application</span><span class="k-serif" style="display: block">easier to operate.</span></h2>
<p style="margin: 28px 0 0; max-width: 500px; font-family: var(--font-body); font-size: 18px; line-height: 1.4; color: #BDC1C9; text-wrap: pretty">Bring a workload and a review team. Leave with a concrete fit assessment.</p>
<NuxtLink class="k-btn" to="/contact" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; margin-top: 30px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Get Started <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
<div style="flex: 1 1 260px; min-width: 0; max-width: 300px; margin: 0 auto"><svg viewBox="797 138 334 262" fill="none" aria-hidden="true" style="display: block; width: 100%; height: auto"><defs><linearGradient id="kenvg" x1="859.403" y1="384.042" x2="1086.31" y2="175.585" gradientUnits="userSpaceOnUse"><stop offset="0.595573" stop-color="#0C0D0F" stop-opacity="0"></stop><stop offset="1" stop-color="#28FEB4" stop-opacity="0.15"></stop></linearGradient></defs><rect x="799.294" y="165.587" width="304.296" height="217.63" rx="26.6878" fill="#0C0D0F"></rect><rect x="799.294" y="165.587" width="304.296" height="217.63" rx="26.6878" fill="url(#kenvg)"></rect><rect x="799.294" y="165.587" width="304.296" height="217.63" rx="26.6878" stroke="#8A8A92" stroke-width="1.65079" stroke-dasharray="9.63 9.63"></rect><path d="M1039.49 204.932H863.402C858.844 204.932 855.148 208.627 855.148 213.186V233.821C855.148 238.379 858.844 242.074 863.402 242.074H1039.49C1044.05 242.074 1047.74 238.379 1047.74 233.821V213.186C1047.74 208.627 1044.05 204.932 1039.49 204.932Z" fill="#0F1011" stroke-width="1.65079" stroke="#28FEB4"></path><path d="M874.408 227.631C876.688 227.631 878.535 225.783 878.535 223.504C878.535 221.225 876.688 219.377 874.408 219.377C872.129 219.377 870.281 221.225 870.281 223.504C870.281 225.783 872.129 227.631 874.408 227.631Z" fill="#28FEB4"></path><path d="M950.755 220.064H894.353C892.454 220.064 890.914 221.604 890.914 223.504C890.914 225.403 892.454 226.943 894.353 226.943H950.755C952.655 226.943 954.194 225.403 954.194 223.504C954.194 221.604 952.655 220.064 950.755 220.064Z" fill="#4B4B51"></path><path d="M989.271 220.064H965.884C963.985 220.064 962.445 221.604 962.445 223.504C962.445 225.403 963.985 226.943 965.884 226.943H989.271C991.17 226.943 992.71 225.403 992.71 223.504C992.71 221.604 991.17 220.064 989.271 220.064Z" fill="#4B4B51"></path><path d="M1014.73 217.314V229.695M1022.98 217.314V229.695M1031.23 217.314V229.695" stroke-width="1.65079" stroke-linecap="round" stroke="#4B4B51"></path><path d="M1039.49 253.082H863.402C858.844 253.082 855.148 256.777 855.148 261.336V281.971C855.148 286.529 858.844 290.225 863.402 290.225H1039.49C1044.05 290.225 1047.74 286.529 1047.74 281.971V261.336C1047.74 256.777 1044.05 253.082 1039.49 253.082Z" fill="#0F1011" stroke-width="1.65079" stroke="#28FEB4"></path><path d="M874.408 275.777C876.688 275.777 878.535 273.93 878.535 271.65C878.535 269.371 876.688 267.523 874.408 267.523C872.129 267.523 870.281 269.371 870.281 271.65C870.281 273.93 872.129 275.777 874.408 275.777Z" fill="#28FEB4"></path><path d="M950.755 268.211H894.353C892.454 268.211 890.914 269.751 890.914 271.65C890.914 273.549 892.454 275.089 894.353 275.089H950.755C952.655 275.089 954.194 273.549 954.194 271.65C954.194 269.751 952.655 268.211 950.755 268.211Z" fill="#4B4B51"></path><path d="M989.271 268.211H965.884C963.985 268.211 962.445 269.751 962.445 271.65C962.445 273.549 963.985 275.089 965.884 275.089H989.271C991.17 275.089 992.71 273.549 992.71 271.65C992.71 269.751 991.17 268.211 989.271 268.211Z" fill="#28FEB4"></path><path d="M1014.73 265.463V277.844M1022.98 265.463V277.844M1031.23 265.463V277.844" stroke-width="1.65079" stroke-linecap="round" stroke="#4B4B51"></path><path d="M1039.49 301.227H863.402C858.844 301.227 855.148 304.922 855.148 309.481V330.115C855.148 334.674 858.844 338.369 863.402 338.369H1039.49C1044.05 338.369 1047.74 334.674 1047.74 330.115V309.481C1047.74 304.922 1044.05 301.227 1039.49 301.227Z" fill="#0F1011" stroke-width="1.65079" stroke="#28FEB4"></path><path d="M874.408 323.924C876.688 323.924 878.535 322.076 878.535 319.797C878.535 317.518 876.688 315.67 874.408 315.67C872.129 315.67 870.281 317.518 870.281 319.797C870.281 322.076 872.129 323.924 874.408 323.924Z" fill="#28FEB4"></path><path d="M950.755 316.359H894.353C892.454 316.359 890.914 317.899 890.914 319.799C890.914 321.698 892.454 323.238 894.353 323.238H950.755C952.655 323.238 954.194 321.698 954.194 319.799C954.194 317.899 952.655 316.359 950.755 316.359Z" fill="#4B4B51"></path><path d="M989.271 316.359H965.884C963.985 316.359 962.445 317.899 962.445 319.799C962.445 321.698 963.985 323.238 965.884 323.238H989.271C991.17 323.238 992.71 321.698 992.71 319.799C992.71 317.899 991.17 316.359 989.271 316.359Z" fill="#EC1F52"></path><path d="M1014.73 313.607V325.988M1022.98 313.607V325.988M1031.23 313.607V325.988" stroke-width="1.65079" stroke-linecap="round" stroke="#4B4B51"></path><path d="M1103.86 189.524C1117.54 189.524 1128.63 178.438 1128.63 164.762C1128.63 151.086 1117.54 140 1103.86 140C1090.19 140 1079.1 151.086 1079.1 164.762C1079.1 178.438 1090.19 189.524 1103.86 189.524Z" fill="#101E19" stroke-width="1.78836" stroke="#28FEB4"></path><path d="M1110.74 162.012H1096.99C1095.09 162.012 1093.55 163.551 1093.55 165.451V173.705C1093.55 175.604 1095.09 177.144 1096.99 177.144H1110.74C1112.64 177.144 1114.18 175.604 1114.18 173.705V165.451C1114.18 163.551 1112.64 162.012 1110.74 162.012Z" fill="#28FEB4" fill-opacity="0.16" stroke-width="1.78836" stroke="#28FEB4"></path><path d="M1097.67 162.013V157.61C1097.67 155.969 1098.32 154.394 1099.49 153.233C1100.65 152.072 1102.22 151.42 1103.86 151.42C1105.5 151.42 1107.08 152.072 1108.24 153.233C1109.4 154.394 1110.05 155.969 1110.05 157.61V162.013" stroke-width="1.78836" stroke-linecap="round" stroke="#28FEB4"></path><rect x="860.571" y="366.639" width="179.825" height="31.0688" rx="7.22222" fill="#171717"></rect><rect x="860.571" y="366.639" width="179.825" height="31.0688" rx="7.22222" stroke="#2B2A32" stroke-width="2.06349"></rect><path d="M878.717 383.521V387.174H877.506V383.535L874.308 377.702H875.628L878.139 382.448L880.677 377.702H881.915L878.717 383.521ZM891.223 382.448C891.223 383.402 891.092 384.248 890.831 384.987C890.574 385.72 890.187 386.296 889.668 386.713C889.15 387.126 888.506 387.332 887.736 387.332C886.97 387.332 886.326 387.13 885.803 386.727C885.285 386.319 884.895 385.75 884.634 385.021C884.377 384.292 884.248 383.439 884.248 382.462C884.248 381.504 884.377 380.655 884.634 379.917C884.895 379.179 885.285 378.601 885.803 378.184C886.326 377.762 886.97 377.551 887.736 377.551C888.506 377.551 889.15 377.755 889.668 378.163C890.187 378.571 890.574 379.142 890.831 379.876C891.092 380.61 891.223 381.467 891.223 382.448ZM889.971 382.448C889.971 381.187 889.797 380.222 889.448 379.553C889.104 378.883 888.534 378.548 887.736 378.548C886.938 378.548 886.365 378.885 886.016 379.56C885.672 380.234 885.5 381.201 885.5 382.462C885.5 383.723 885.679 384.684 886.037 385.344C886.394 386 886.961 386.328 887.736 386.328C888.534 386.328 889.104 385.998 889.448 385.337C889.797 384.672 889.971 383.709 889.971 382.448ZM900.49 377.702V384.106C900.49 384.743 900.359 385.305 900.097 385.791C899.841 386.277 899.476 386.656 899.004 386.926C898.536 387.197 897.984 387.332 897.346 387.332C896.695 387.332 896.136 387.197 895.668 386.926C895.205 386.651 894.849 386.27 894.602 385.784C894.354 385.298 894.23 384.739 894.23 384.106V377.702H895.413V384.147C895.413 384.867 895.581 385.406 895.915 385.764C896.255 386.121 896.732 386.3 897.346 386.3C897.965 386.3 898.442 386.121 898.777 385.764C899.116 385.406 899.286 384.867 899.286 384.147V377.702H900.49ZM910.251 380.357C910.251 380.83 910.148 381.242 909.942 381.596C909.74 381.949 909.465 382.24 909.116 382.469C908.768 382.698 908.376 382.866 907.94 382.971L910.747 387.174H909.316L906.73 383.109H905.45V387.174H904.253V377.702H906.688C907.858 377.702 908.743 377.927 909.343 378.376C909.949 378.821 910.251 379.482 910.251 380.357ZM908.972 380.357C908.972 379.748 908.798 379.312 908.449 379.051C908.101 378.785 907.56 378.652 906.826 378.652H905.45V382.173H906.826C907.505 382.173 908.032 382.036 908.408 381.761C908.784 381.481 908.972 381.013 908.972 380.357ZM925.029 378.679V381.871H928.537V382.854H925.029V386.218H929.335V387.174H923.832V377.702H929.211L929.073 378.679H925.029ZM937.164 387.174L933.828 378.844C933.832 378.95 933.842 379.126 933.855 379.374C933.874 379.617 933.892 379.908 933.91 380.247C933.933 380.582 933.952 380.937 933.965 381.314C933.979 381.69 933.986 382.061 933.986 382.428V387.174H932.879V377.702H934.495L937.886 386.066C937.881 385.933 937.865 385.69 937.838 385.337C937.81 384.98 937.785 384.549 937.762 384.044C937.739 383.54 937.728 383.006 937.728 382.442V377.702H938.835V387.174H937.164ZM945.509 385.819L948.067 377.702H949.271L946.1 387.174H944.862L941.691 377.702H942.977L945.509 385.819ZM957.815 377.702V378.658H955.711V386.218H957.815V387.174H952.395V386.218H954.5V378.658H952.395V377.702H957.815ZM967.997 380.357C967.997 380.83 967.894 381.242 967.687 381.596C967.486 381.949 967.21 382.24 966.862 382.469C966.513 382.698 966.121 382.866 965.686 382.971L968.492 387.174H967.061L964.475 383.109H963.196V387.174H961.999V377.702H964.434C965.603 377.702 966.488 377.927 967.089 378.376C967.694 378.821 967.997 379.482 967.997 380.357ZM966.717 380.357C966.717 379.748 966.543 379.312 966.195 379.051C965.846 378.785 965.305 378.652 964.571 378.652H963.196V382.173H964.571C965.25 382.173 965.777 382.036 966.153 381.761C966.529 381.481 966.717 381.013 966.717 380.357ZM977.841 382.448C977.841 383.402 977.711 384.248 977.449 384.987C977.192 385.72 976.805 386.296 976.287 386.713C975.769 387.126 975.124 387.332 974.354 387.332C973.588 387.332 972.944 387.13 972.421 386.727C971.903 386.319 971.513 385.75 971.252 385.021C970.995 384.292 970.867 383.439 970.867 382.462C970.867 381.504 970.995 380.655 971.252 379.917C971.513 379.179 971.903 378.601 972.421 378.184C972.944 377.762 973.588 377.551 974.354 377.551C975.124 377.551 975.769 377.755 976.287 378.163C976.805 378.571 977.192 379.142 977.449 379.876C977.711 380.61 977.841 381.467 977.841 382.448ZM976.589 382.448C976.589 381.187 976.415 380.222 976.067 379.553C975.723 378.883 975.152 378.548 974.354 378.548C973.556 378.548 972.983 378.885 972.634 379.56C972.29 380.234 972.118 381.201 972.118 382.462C972.118 383.723 972.297 384.684 972.655 385.344C973.013 386 973.579 386.328 974.354 386.328C975.152 386.328 975.723 385.998 976.067 385.337C976.415 384.672 976.589 383.709 976.589 382.448ZM985.285 387.174L981.949 378.844C981.954 378.95 981.963 379.126 981.977 379.374C981.995 379.617 982.013 379.908 982.032 380.247C982.055 380.582 982.073 380.937 982.087 381.314C982.1 381.69 982.107 382.061 982.107 382.428V387.174H981V377.702H982.616L986.007 386.066C986.003 385.933 985.987 385.69 985.959 385.337C985.932 384.98 985.906 384.549 985.883 384.044C985.861 383.54 985.849 383.006 985.849 382.442V377.702H986.956V387.174H985.285ZM996.773 377.702L997.31 387.174H996.161L995.865 382.228C995.852 381.894 995.838 381.554 995.824 381.21C995.81 380.866 995.801 380.536 995.797 380.22C995.792 379.903 995.79 379.621 995.79 379.374C995.79 379.126 995.79 378.934 995.79 378.796L994.194 385.475H992.997L991.284 378.796C991.289 378.929 991.294 379.126 991.298 379.388C991.303 379.644 991.305 379.936 991.305 380.261C991.31 380.587 991.307 380.921 991.298 381.265C991.294 381.605 991.284 381.921 991.271 382.215L991.016 387.174H989.895L990.432 377.702H992.096L993.63 384.189L995.095 377.702H996.773ZM1002.02 378.679V381.871H1005.53V382.854H1002.02V386.218H1006.33V387.174H1000.83V377.702H1006.21L1006.07 378.679H1002.02ZM1014.16 387.174L1010.82 378.844C1010.83 378.95 1010.84 379.126 1010.85 379.374C1010.87 379.617 1010.89 379.908 1010.9 380.247C1010.93 380.582 1010.95 380.937 1010.96 381.314C1010.97 381.69 1010.98 382.061 1010.98 382.428V387.174H1009.87V377.702H1011.49L1014.88 386.066C1014.88 385.933 1014.86 385.69 1014.83 385.337C1014.8 384.98 1014.78 384.549 1014.76 384.044C1014.73 383.54 1014.72 383.006 1014.72 382.442V377.702H1015.83V387.174H1014.16ZM1023.05 378.727V387.174H1021.86V378.727H1018.9V377.702H1026.05L1025.92 378.727H1023.05Z" fill="#BDC1C9"></path></svg></div>
</div>
</div>
</section>

<section id="walkthrough" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(24px, 3.2cqi, 40px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; align-items: flex-start; gap: 40px clamp(32px, 8.6cqi, 110px)">
<div style="flex: 1 1 340px; min-width: 0; max-width: 480px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.9cqi, 50px); line-height: 1.12; letter-spacing: -0.03em; text-wrap: balance; color: #171717">Prove the operating model <span class="k-serif">on one application.</span></h2>
<p style="margin: 22px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Choose a noncritical workload. Define users, data classification, access cases, release expectations, observable events, and ownership.</p>
<p style="margin: 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A; text-wrap: pretty">Demonstrate the application against those criteria before expanding the scope.</p>
</div>
<div style="flex: 1.3 1 400px; min-width: 0; align-self: center; display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 230px), 1fr)); border: 1px solid #E3E3EA; border-radius: 12px; background: #ffffff; overflow: hidden"><div style="display: flex; align-items: center; gap: 16px; min-width: 0; box-sizing: border-box; padding: clamp(22px, 2.8cqi, 32px) 24px; box-shadow: 1px 0 0 #E3E3EA, 0 1px 0 #E3E3EA; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #171717"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"></path><path d="M16 3.128a4 4 0 0 1 0 7.744"></path><path d="M22 21v-2a4 4 0 0 0-3-3.87"></path><circle cx="9" cy="7" r="4"></circle></svg>Users</div><div style="display: flex; align-items: center; gap: 16px; min-width: 0; box-sizing: border-box; padding: clamp(22px, 2.8cqi, 32px) 24px; box-shadow: 1px 0 0 #E3E3EA, 0 1px 0 #E3E3EA; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #171717"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none"><path d="M12.586 2.586A2 2 0 0 0 11.172 2H4a2 2 0 0 0-2 2v7.172a2 2 0 0 0 .586 1.414l8.704 8.704a2.426 2.426 0 0 0 3.42 0l6.58-6.58a2.426 2.426 0 0 0 0-3.42z"></path><circle cx="7.5" cy="7.5" r=".5" fill="#087A58"></circle></svg>Data classification</div><div style="display: flex; align-items: center; gap: 16px; min-width: 0; box-sizing: border-box; padding: clamp(22px, 2.8cqi, 32px) 24px; box-shadow: 1px 0 0 #E3E3EA, 0 1px 0 #E3E3EA; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #171717"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none"><circle cx="12" cy="16" r="1"></circle><rect x="3" y="10" width="18" height="12" rx="2"></rect><path d="M7 10V7a5 5 0 0 1 10 0v3"></path></svg>Access cases</div><div style="display: flex; align-items: center; gap: 16px; min-width: 0; box-sizing: border-box; padding: clamp(22px, 2.8cqi, 32px) 24px; box-shadow: 1px 0 0 #E3E3EA, 0 1px 0 #E3E3EA; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #171717"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none"><path d="M8 2v3"></path><path d="M16 2v3"></path><rect x="3" y="3" width="18" height="18" rx="2"></rect><path d="M3 9h18"></path><path d="m9 15 2 2 4-4"></path></svg>Release expectations</div><div style="display: flex; align-items: center; gap: 16px; min-width: 0; box-sizing: border-box; padding: clamp(22px, 2.8cqi, 32px) 24px; box-shadow: 1px 0 0 #E3E3EA, 0 1px 0 #E3E3EA; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #171717"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none"><path d="M22 12h-2.48a2 2 0 0 0-1.93 1.46l-2.35 8.36a.25.25 0 0 1-.48 0L9.24 2.18a.25.25 0 0 0-.48 0l-2.35 8.36A2 2 0 0 1 4.49 12H2"></path></svg>Observable events</div><div style="display: flex; align-items: center; gap: 16px; min-width: 0; box-sizing: border-box; padding: clamp(22px, 2.8cqi, 32px) 24px; box-shadow: 1px 0 0 #E3E3EA, 0 1px 0 #E3E3EA; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #171717"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none"><path d="m16 11 2 2 4-4"></path><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"></path><circle cx="9" cy="7" r="4"></circle></svg>Ownership</div></div>
</div>
</section>
<section id="faq" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; gap: 24px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 260px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance">FAQs</h2>
</div>
<div style="flex: 2.2 1 480px; min-width: 0; border-top: 1px solid #E3E3EA">
<details class="k-faq">
<summary><span>Does Kinotic replace our existing developer platform?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Not necessarily. The evaluation should establish where it complements existing tools and where its application model fits. It is not a promise to replace an entire platform estate.</p>
</details>
<details class="k-faq">
<summary><span>Can we run it in our own environment?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Kinotic documents customer-controlled Kubernetes deployment. Review the current deployment requirements and commercial support model with the team before committing to a specific environment.</p>
</details>
<details class="k-faq">
<summary><span>What should security review?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Start with the exact application, data flow, identity path, configurations, infrastructure dependencies, available evidence, and shared responsibilities. Review current capabilities rather than category labels.</p>
</details>
</div>
</div>
</section>
</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<SiteFooter style="padding-top: 0" />
</div>
</div>
</div>

<SiteCookieDialog />
</div>
  </div>
</template>

<style>
.k-site-enterprise .k-ent-glass{box-sizing:border-box;border:6px solid rgba(255,255,255,.16);border-radius:18px;background:rgba(255,255,255,.06);-webkit-backdrop-filter:blur(14px);backdrop-filter:blur(14px);box-shadow:0 30px 80px rgba(0,0,0,.45);padding:24px;font-family:var(--font-body);font-size:13px;line-height:1.35;color:#E3E3EA;text-align:left}
.k-site-enterprise .k-ent-cap{font-family:var(--font-mono);font-size:11px;letter-spacing:.1em;text-transform:uppercase;text-align:center;color:#BDC1C9}
.k-site-enterprise .k-ent-app{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:11px 13px;border:1px solid rgba(255,255,255,.12);border-radius:10px;background:rgba(8,9,10,.55)}
.k-site-enterprise .k-ent-app>span:first-child{display:flex;align-items:center;gap:9px;min-width:0;font-family:var(--font-mono);font-size:12.5px;color:#ffffff;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.k-site-enterprise .k-ent-app i{flex:none;width:7px;height:7px;border-radius:50%;background:#28FEB4}
.k-site-enterprise .k-ent-tag{flex:none;padding:3px 8px;border-radius:999px;border:1px solid #28FEB4;font-family:var(--font-mono);font-size:10.5px;color:#28FEB4;white-space:nowrap}
.k-site-enterprise .k-ent-base{display:grid;grid-template-columns:repeat(auto-fit,minmax(70px,1fr));gap:1px;border:1px solid #28FEB4;border-radius:6px;overflow:hidden;background:#28FEB4}
.k-site-enterprise .k-ent-base>span{padding:16px 4px;background:#101E19;font-family:var(--font-mono);font-size:10.5px;text-align:center;color:#7DFBCF;white-space:nowrap}
.k-site-enterprise .k-ent-row{display:flex;align-items:baseline;gap:20px;padding:22px 0;border-bottom:1px solid #E3E3EA}
.k-site-enterprise .k-ent-row>span:first-child{flex:none;width:28px;font-family:var(--font-mono);font-size:13px;color:#087A58}
.k-site-enterprise .k-ent-row>span:last-child{font-family:var(--font-display);font-weight:500;font-size:clamp(20px,2.2cqi,26px);line-height:1.2;letter-spacing:-.01em;color:#171717}
.k-site-enterprise .k-ent-card{display:flex;flex-direction:column;min-width:0;box-sizing:border-box;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-enterprise .k-ent-card>.k-ft-stage{flex:none;min-height:300px;padding:18px}
.k-site-enterprise .k-ent-card>div:last-child{padding:26px 18px 22px}
.k-site-enterprise .k-ent-step{min-width:0;padding-top:18px;border-top:1px solid rgba(255,255,255,.2)}
.k-site-enterprise .k-ent-crit{display:flex;align-items:center;gap:12px;min-width:0;box-sizing:border-box;padding:18px 18px;background:#131416;font-family:var(--font-display);font-weight:500;font-size:17px;line-height:1.25;color:#ffffff}
.k-site-enterprise .k-ent-crit>i{flex:none;width:16px;height:16px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:4px}
.k-site-enterprise .k-tabs{display:none}
.k-site-enterprise .k-tab{position:absolute;top:0;transform:translateY(-50%);display:flex;flex-direction:column;align-items:center;gap:14px;box-sizing:border-box;width:44px;padding:18px 0;border:1px solid #E3E3EA;background:#ffffff;color:#171717;cursor:pointer;box-shadow:0 10px 28px rgba(8,9,10,.14);transition:width .18s ease,box-shadow .18s ease}
.k-site-enterprise .k-tab:hover{width:54px;box-shadow:0 12px 34px rgba(8,9,10,.22)}
.k-site-enterprise .k-tab.is-prev{left:0;border-left:0;border-radius:0 12px 12px 0}
.k-site-enterprise .k-tab.is-next{right:0;border-right:0;border-radius:12px 0 0 12px;border-color:#2B2A32;background:#0F1011;color:#ffffff}
.k-site-enterprise .k-tab.is-next svg{color:#28FEB4}
.k-site-enterprise .k-tab-t{writing-mode:vertical-rl;max-height:210px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-family:var(--font-mono);font-size:11px;letter-spacing:.08em;text-transform:uppercase}
.k-site-enterprise .k-tab.is-prev .k-tab-t{transform:rotate(180deg)}
.k-site-enterprise .k-tab-go{position:absolute;width:0;height:0;overflow:hidden}
@container kpage (min-width: 981px){.k-site-enterprise .k-tabs{display:block;position:sticky;top:50vh;z-index:50;height:0;transition:opacity .25s ease,visibility .25s ease}
.k-site-enterprise .k-tabs.is-off{opacity:0;visibility:hidden;pointer-events:none}}
.k-site-enterprise .k-page.is-out-next,.k-site-enterprise .k-page.is-out-prev{transition:transform .34s cubic-bezier(.5,0,.8,.2),opacity .34s ease}
.k-site-enterprise .k-page.is-out-next{transform:translateX(-100%);opacity:.3}
.k-site-enterprise .k-page.is-out-prev{transform:translateX(100%);opacity:.3}
.k-site-enterprise .k-page.is-in-next{animation:k-in-next .46s cubic-bezier(.16,.84,.3,1) both}
.k-site-enterprise .k-page.is-in-prev{animation:k-in-prev .46s cubic-bezier(.16,.84,.3,1) both}
@keyframes k-in-next{from{transform:translateX(100%)}to{transform:none}}
@keyframes k-in-prev{from{transform:translateX(-100%)}to{transform:none}}
@media (prefers-reduced-motion: reduce){.k-site-enterprise .k-page.is-out-next,.k-site-enterprise .k-page.is-out-prev{transition:none;transform:none;opacity:1}
.k-site-enterprise .k-page.is-in-next,.k-site-enterprise .k-page.is-in-prev{animation:none}}
.k-site-enterprise .k-nx{display:flex;flex-direction:column;gap:12px;box-sizing:border-box;min-width:0;padding:clamp(22px,3cqi,34px);border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff;color:#171717;text-decoration:none;transition:border-color .15s ease,box-shadow .15s ease,transform .15s ease}
.k-site-enterprise .k-nx:hover{border-color:#009F68;box-shadow:var(--shadow-md);color:#171717}
.k-site-enterprise .k-nx.is-next{align-items:flex-end;text-align:right;border-color:#2B2A32;background:#0F1011;color:#ffffff}
.k-site-enterprise .k-nx.is-next:hover{border-color:#28FEB4;color:#ffffff}
.k-site-enterprise .k-nx-k{display:inline-flex;align-items:center;gap:8px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#6B6B73}
.k-site-enterprise .k-nx.is-next .k-nx-k{color:#28FEB4}
.k-site-enterprise .k-nx-t{font-family:var(--font-display);font-weight:600;font-size:clamp(22px,2.7cqi,34px);line-height:1.12;letter-spacing:-.025em;text-wrap:balance}
.k-site-enterprise .k-ft-more.is-light{color:#ffffff}
.k-site-enterprise .k-ft-more.is-light>span{border-bottom-color:#ffffff}
.k-site-enterprise .k-hero-art{display:none;position:absolute;width:clamp(170px,18cqi,250px);height:auto;pointer-events:none}
@container kpage (min-width: 981px){.k-site-enterprise .k-hero-art{display:block}}
.k-site-enterprise .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-enterprise .k-soc:hover{opacity:1}
.k-site-enterprise .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-enterprise a{color:#EC1F52}
.k-site-enterprise a:hover{color:#D31346}
.k-site-enterprise .k-page{container-type:inline-size;container-name:kpage}
.k-site-enterprise .k-page a:focus-visible,.k-site-enterprise .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-enterprise .k-btn{transition:filter .15s ease}
.k-site-enterprise .k-btn:hover{filter:brightness(1.12)}
.k-site-enterprise .k-link:hover,.k-site-enterprise .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-enterprise .k-card{transition:box-shadow .15s ease}
.k-site-enterprise .k-ai{transition:background-color .15s ease}
.k-site-enterprise .k-ai:hover{background:#F3F3F4 !important}
.k-site-enterprise .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-enterprise .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-enterprise .k-ai-tab:hover{background:#F9F9F9}
.k-site-enterprise .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-enterprise .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-enterprise .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-enterprise .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-enterprise .k-page section[id]{scroll-margin-top:120px}
.k-site-enterprise .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-enterprise .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#ffffff;--k-line:#2B2A32}
.k-site-enterprise .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-enterprise .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-enterprise .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-enterprise .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-enterprise .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#0B0C0D}
.k-site-enterprise .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-enterprise .k-logo{display:block}
.k-site-enterprise .k-logo-dark,.k-site-enterprise .k-nav.is-scrolled .k-logo-light{display:none}
.k-site-enterprise .k-nav.is-scrolled .k-logo-dark{display:block}
.k-site-enterprise .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-enterprise .k-nav-link,.k-site-enterprise .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-enterprise .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-enterprise .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-enterprise .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-enterprise .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-enterprise .k-menu.is-open{display:flex}
.k-site-enterprise .k-menu-links{display:flex;flex-direction:column}
.k-site-enterprise .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-enterprise .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-enterprise .k-dd-chev{transition:transform .15s ease}
.k-site-enterprise .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-enterprise .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-enterprise .k-dd.is-open .k-dd-panel{display:flex}
.k-site-enterprise .k-mega-col{display:flex;flex-direction:column}
.k-site-enterprise .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-enterprise .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-enterprise .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-enterprise .k-mega-feat{display:none}
.k-site-enterprise .k-mega-img{height:170px;border-radius:14px}
.k-site-enterprise .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-enterprise .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-enterprise .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-enterprise .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-enterprise .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-enterprise .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-enterprise .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-enterprise .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-enterprise .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-enterprise .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-enterprise .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-enterprise .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-enterprise .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-enterprise .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-enterprise .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-enterprise .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-enterprise .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-enterprise .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-enterprise .k-acc-ico{flex:none;color:#28FEB4}
.k-site-enterprise .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-enterprise .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-enterprise .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-enterprise .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-enterprise .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-enterprise .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-enterprise .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-enterprise .k-mint{color:#28FEB4}
.k-site-enterprise .k-red{color:#F84C77}
.k-site-enterprise .k-dim{color:#8A8A92}
.k-site-enterprise .k-white{color:#ffffff}
.k-site-enterprise .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-enterprise .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-enterprise .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-enterprise .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-enterprise .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-enterprise .k-in{padding-left:2ch}
.k-site-enterprise .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-enterprise .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-enterprise .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-enterprise .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-enterprise .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-enterprise .k-row:last-child{border-bottom:0}
.k-site-enterprise .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-enterprise .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-enterprise .k-job{display:flex;align-items:center;gap:12px}
.k-site-enterprise .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-enterprise .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-enterprise .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-enterprise .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-enterprise .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-enterprise .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-enterprise .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-enterprise .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-enterprise .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-enterprise .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-enterprise .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-enterprise .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-enterprise .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-enterprise .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-enterprise .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-enterprise .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-enterprise .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-enterprise .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-enterprise .k-trace{position:relative}
.k-site-enterprise .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-enterprise .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-enterprise .k-trace>div{position:relative;z-index:1}
.k-site-enterprise .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-enterprise .k-trace::before,.k-site-enterprise .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-enterprise .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-enterprise .k-ping.is-red{border-color:#EC1F52}
.k-site-enterprise .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-enterprise .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-enterprise .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-enterprise .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-enterprise .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-enterprise .k-code>div,.k-site-enterprise .k-job,.k-site-enterprise .k-span,.k-site-enterprise .k-stat,.k-site-enterprise .k-table,.k-site-enterprise .k-ent{animation:k-rise .5s ease both}
.k-site-enterprise .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-enterprise .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-enterprise .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-enterprise .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-enterprise .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-enterprise .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-enterprise .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-enterprise .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-enterprise .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-enterprise .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-enterprise .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-enterprise .k-job:nth-child(1){animation-delay:0ms}
.k-site-enterprise .k-job:nth-child(2){animation-delay:90ms}
.k-site-enterprise .k-job:nth-child(3){animation-delay:180ms}
.k-site-enterprise .k-job:nth-child(4){animation-delay:270ms}
.k-site-enterprise .k-job:nth-child(5){animation-delay:360ms}
.k-site-enterprise .k-span:nth-child(1){animation-delay:0ms}
.k-site-enterprise .k-span:nth-child(2){animation-delay:90ms}
.k-site-enterprise .k-span:nth-child(3){animation-delay:180ms}
.k-site-enterprise .k-span:nth-child(4){animation-delay:270ms}
.k-site-enterprise .k-span:nth-child(5){animation-delay:360ms}
.k-site-enterprise .k-stat:nth-child(2){animation-delay:100ms}
.k-site-enterprise .k-table{animation-delay:200ms}
.k-site-enterprise .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-enterprise .k-ent:not(.is-on){animation-delay:250ms}
.k-site-enterprise .k-join{animation:k-flow .9s linear infinite}
.k-site-enterprise .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-enterprise .k-live::before,.k-site-enterprise .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-enterprise .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-enterprise .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-enterprise .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-enterprise .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-enterprise .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-enterprise .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-enterprise .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-enterprise .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-enterprise .k-toggle{display:none}
.k-site-enterprise .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-enterprise .k-menu,.k-site-enterprise .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-enterprise .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-enterprise .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-enterprise .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-enterprise .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-enterprise .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-enterprise .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-enterprise .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-enterprise .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-enterprise .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-enterprise .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-enterprise .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-enterprise .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-enterprise .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-enterprise .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-enterprise .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-enterprise .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-enterprise .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-enterprise .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-enterprise .k-menu-links .k-mega-over{display:none}}
.k-site-enterprise .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-enterprise .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-enterprise .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-enterprise .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-enterprise .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-enterprise .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-enterprise .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-enterprise .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-enterprise .k-ft-bar b{font-weight:600;color:#171717}
.k-site-enterprise .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-enterprise .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-enterprise .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-enterprise .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-enterprise .k-ft-r:first-child{border-top:0}
.k-site-enterprise .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-enterprise .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-enterprise .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-enterprise .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-enterprise .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-enterprise .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-enterprise .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-enterprise .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-enterprise .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-enterprise .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-enterprise .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-enterprise .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-enterprise .k-ft-mut{color:#71717A}
.k-site-enterprise .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-enterprise .k-ft-ic.is-ok{background:#009F68}
.k-site-enterprise .k-ft-ic.is-bad{background:#EC1F52}
.k-site-enterprise .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-enterprise .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-enterprise .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-enterprise .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-enterprise .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-enterprise .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-enterprise .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-enterprise .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-enterprise .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-enterprise .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-enterprise .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-enterprise .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-enterprise .k-ft-pop{display:block}}
.k-site-enterprise .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-enterprise .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-enterprise .k-faq>summary::-webkit-details-marker{display:none}
.k-site-enterprise .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-enterprise .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-enterprise .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-enterprise .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-enterprise .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-enterprise .k-pm-side{display:flex}
.k-site-enterprise .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-enterprise .k-acc-item{flex:0 0 94px}
.k-site-enterprise .k-acc-item.is-open{flex:1 1 0}
.k-site-enterprise .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-enterprise .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-enterprise .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-enterprise .k-acc-body{flex:1;padding:32px}
.k-site-enterprise .k-acc-media{flex:1;min-height:300px}
.k-site-enterprise .k-acc-top{flex-direction:column}
.k-site-enterprise .k-side{display:flex}
.k-site-enterprise .k-join{display:block}
.k-site-enterprise .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-enterprise .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-enterprise .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-enterprise .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-enterprise .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-enterprise .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-enterprise .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-enterprise .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-enterprise .k-ck-sw.is-on{background:#171717}
.k-site-enterprise .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-enterprise .k-ck-sw:focus-visible,.k-site-enterprise .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-enterprise .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-enterprise .k-ck-btn:hover{background:#F4F4F6}
.k-site-enterprise .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-enterprise .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-enterprise .k-ck,.k-site-enterprise .k-ck-sw,.k-site-enterprise .k-ck-sw::after{animation:none;transition:none}}
</style>
