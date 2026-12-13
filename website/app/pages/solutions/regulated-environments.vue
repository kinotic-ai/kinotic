<script setup lang="ts">
// Ported from the "Solutions - Regulated Environments" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Kinotic for Regulated Environments — Control where it runs', description: 'Deliver generated data services, APIs, identity and authorization while keeping control of where applications run, who operates them and what they depend on.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-solutions-regulated-environments">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteVideoModal />
<SiteNav />

<div style="background: #F9F9F9">
<section id="home" style="padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(20px, 2.6cqi, 32px)) clamp(12px, 1.9cqi, 24px) 0">
<div style="position: relative; overflow: hidden; box-sizing: border-box; display: flex; align-items: center; min-height: clamp(400px, 40cqi, 540px); border-radius: clamp(16px, 2cqi, 28px); background: #CDF8E6">
<svg class="k-sol-art" aria-hidden="true" viewBox="0 0 484 400" fill="none"><path d="M241.534 161.084L459.068 253.882L241.534 346.681L24 253.882L241.534 161.084Z" fill="#D9F9EC" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M459.069 277.622L241.535 370.42V346.681L459.069 253.883V277.622Z" fill="#BEF6E0" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M24 277.622V253.883L241.534 346.681V370.42L24 277.622Z" fill="#A4E2CA" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M241.001 195.044V192.452M241.001 33.3125V35.9044M243.432 34.3233L241.001 33.3125L238.571 34.3233M101.004 253.267V250.675M380.998 91.5358L378.568 90.525M241.001 43.1615V48.3452M241.001 55.6024V60.7861M241.001 68.0433V73.227M241.001 80.4842V85.6679M241.001 92.9251V98.1087M241.001 105.366V110.55M241.001 117.807V122.991M241.001 130.248V135.431M241.001 142.689V147.872M241.001 155.129V160.313M241.001 167.57V172.754M241.001 180.011V185.195M101.004 243.418V238.235M101.004 230.977V225.794M101.004 218.536V213.353M101.004 206.096V200.912M101.004 193.655V188.471M101.004 181.214V176.03M101.004 168.773V163.589M101.004 156.332V151.148M101.004 143.891V138.707M101.004 131.45V126.267M101.004 119.009V113.826M101.004 106.569V101.385M101.004 94.1277V91.5358L103.434 90.525M110.24 87.6947L115.101 85.6731M121.906 82.8428L126.767 80.8211M133.573 77.9908L138.434 75.9692M145.239 73.1389L150.1 71.1172M156.906 68.2869L161.767 66.2653M168.572 63.435L173.433 61.4133M180.238 58.583L185.099 56.5614M191.905 53.7311L196.766 51.7095M203.571 48.8792L208.432 46.8575M215.238 44.0272L220.099 42.0056M226.904 39.1753L231.765 37.1536M250.237 37.1536L255.098 39.1753M261.904 42.0056L266.765 44.0272M273.57 46.8575L278.431 48.8792M285.236 51.7095L290.097 53.7311M296.903 56.5614L301.764 58.583M308.569 61.4133L313.43 63.435M320.236 66.2653L325.097 68.2869M331.902 71.1172L336.763 73.1389M343.569 75.9692L348.43 77.9908M355.235 80.8211L360.096 82.8427M366.902 85.6731L371.763 87.6947" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M288 253.48L241 273.186V165.892L288 146.186V253.48Z" fill="#CDF8E6"></path><path d="M194 252.48V146.186L241 165.892V272.186L194 252.48Z" fill="#A4E2CA"></path><path d="M193.617 149.759V253.267L241.001 272.675L288.385 253.267V149.759L241.001 169.167L193.617 149.759Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M241 169.167V272.675" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M241.001 130.352L288.385 149.759L241.001 169.167L193.617 149.759L241.001 130.352Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M243.432 310.48L241.001 311.491L238.571 310.48M241.001 311.491V308.899M241.001 149.759L238.571 148.749M241.001 149.759L243.432 148.749M241.001 149.759V152.351M231.765 145.918L226.904 143.897M220.099 141.066L215.238 139.045M208.432 136.214L203.571 134.193M196.766 131.363L191.905 129.341M185.1 126.511L180.238 124.489M173.433 121.659L168.572 119.637M161.767 116.807L156.906 114.785M150.1 111.955L145.239 109.933M138.434 107.103L133.573 105.081M126.767 102.251L121.906 100.229M115.101 97.3989L110.24 95.3773M103.434 92.547L101.004 91.5361V94.128M101.004 101.385V106.569M101.004 113.826V119.01M101.004 126.267V131.451M101.004 138.708V143.892M101.004 151.149V156.332M101.004 163.59V168.773M101.004 176.03V181.214M101.004 188.471V193.655M101.004 200.912V206.096M101.004 213.353V218.537M101.004 225.794V230.978M101.004 238.235V243.419M101.004 250.676V253.268L103.434 254.278M110.24 257.109L115.101 259.13M121.906 261.961L126.767 263.982M133.573 266.813L138.434 268.834M145.239 271.665L150.1 273.686M156.906 276.516L161.767 278.538M168.572 281.368L173.433 283.39M180.238 286.22L185.099 288.242M191.905 291.072L196.766 293.094M203.571 295.924L208.432 297.946M215.238 300.776L220.099 302.798M226.904 305.628L231.765 307.65M250.237 145.918L255.098 143.897M261.904 141.066L266.765 139.045M273.57 136.214L278.431 134.193M285.236 131.363L290.097 129.341M296.903 126.511L301.764 124.489M308.569 121.659L313.43 119.637M320.236 116.807L325.097 114.785M331.902 111.955L336.763 109.933M343.569 107.103L348.43 105.081M355.235 102.251L360.096 100.229M366.902 97.3989L371.763 95.3773M378.568 92.547L380.998 91.5361V94.128M380.998 101.385V106.569M380.998 113.826V119.01M380.998 126.267V131.451M380.998 138.708V143.892M380.998 151.149V156.332M380.998 163.59V168.773M380.998 176.03V181.214M380.998 188.471V193.655M380.998 200.912V206.096M380.998 213.353V218.537M380.998 225.794V230.978M380.998 238.235V243.419M380.998 250.676V253.268L378.568 254.278M371.763 257.109L366.902 259.13M360.096 261.961L355.235 263.982M348.43 266.813L343.569 268.834M336.763 271.665L331.902 273.686M325.097 276.516L320.236 278.538M313.43 281.368L308.569 283.39M301.764 286.22L296.903 288.242M290.097 291.072L285.236 293.094M278.431 295.924L273.57 297.946M266.765 300.776L261.904 302.798M255.098 305.628L250.237 307.65M241.001 159.608V164.792M241.001 172.049V177.233M241.001 184.49V189.674M241.001 196.931V202.115M241.001 209.372V214.556M241.001 221.813V226.997M241.001 234.254V239.437M241.001 246.695V251.878M241.001 259.136V264.319M241.001 271.576V276.76M241.001 284.017V289.201M241.001 296.458V301.642" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M101.003 95.8488C103.382 95.8488 105.311 93.9179 105.311 91.536C105.311 89.1541 103.382 87.2231 101.003 87.2231C98.6239 87.2231 96.6953 89.1541 96.6953 91.536C96.6953 93.9179 98.6239 95.8488 101.003 95.8488Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M380.999 95.8488C383.378 95.8488 385.307 93.9179 385.307 91.536C385.307 89.1541 383.378 87.2231 380.999 87.2231C378.62 87.2231 376.691 89.1541 376.691 91.536C376.691 93.9179 378.62 95.8488 380.999 95.8488Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M240.999 154.072C243.378 154.072 245.307 152.141 245.307 149.759C245.307 147.377 243.378 145.446 240.999 145.446C238.62 145.446 236.691 147.377 236.691 149.759C236.691 152.141 238.62 154.072 240.999 154.072Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M240.999 37.6257C243.378 37.6257 245.307 35.6948 245.307 33.3128C245.307 30.9309 243.378 29 240.999 29C238.62 29 236.691 30.9309 236.691 33.3128C236.691 35.6948 238.62 37.6257 240.999 37.6257Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path></svg>
<div style="position: relative; box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); width: 100%; padding-top: clamp(48px, 6cqi, 84px); padding-bottom: clamp(48px, 6cqi, 84px)">
<div style="max-width: 640px">
<p class="k-sol-eye">Kinotic Enterprise for prime contractors and DoD programs</p>
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(36px, 4.7cqi, 62px); line-height: 1.05; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Deliver more capability. <span class="k-serif">Control where it runs.</span></h1>
<p style="margin: 22px 0 0; max-width: 580px; font-family: var(--font-display); font-weight: 400; font-size: clamp(17px, 1.6cqi, 19px); line-height: 1.45; letter-spacing: -0.01em; color: #2B2A32; text-wrap: pretty">One platform to build, deploy and operate software. Begin with synthetic, nonsensitive data, then decide what fits your program’s environment before discussing an operational workload.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 24px; margin-top: 36px">
<NuxtLink class="k-btn" to="/" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 48px; padding: 0 26px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #171717; color: #ffffff">Request a technical evaluation <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<button type="button" class="k-link" aria-haspopup="dialog" @click="ui.openVid" style="display: inline-flex; align-items: center; gap: 8px; min-height: 48px; font-family: var(--font-body); font-weight: 500; font-size: 15px; color: #171717; text-decoration: none; padding: 0; border: 0; background: transparent; cursor: pointer"><svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true"><circle cx="10" cy="10" r="9" fill="#171717"></circle><path d="M8.2 6.4v7.2l5.6-3.6z" fill="#ffffff"></path></svg>See How It Works</button>
</div>
</div>
</div>
</div>
</section>
</div>

<main>
<section id="value" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(32px, 4.4cqi, 56px); padding-bottom: 0; display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 240px), 1fr)); gap: 28px clamp(24px, 4cqi, 56px)">
<div style="min-width: 0; padding-top: 18px; border-top: 1px solid #171717"><div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">01</div><h3 style="margin: 10px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Less repeated work</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Generated data services, APIs, identity and authorization.</p></div>
<div style="min-width: 0; padding-top: 18px; border-top: 1px solid #171717"><div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">02</div><h3 style="margin: 10px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Repeatable delivery</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Builds, deployment and operations on one platform.</p></div>
<div style="min-width: 0; padding-top: 18px; border-top: 1px solid #171717"><div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">03</div><h3 style="margin: 10px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Full visibility</h3><p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">SBOMs, audit activity, logs, metrics and traces.</p></div>
</div>
</section>
<section id="problem" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 72px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div class="k-grain" style="box-sizing: border-box; padding: clamp(48px, 8.2cqi, 94px) clamp(20px, 6cqi, 84px) clamp(44px, 7cqi, 82px); border: 1px solid #EEEEF6; border-radius: clamp(20px, 2.8cqi, 32px); background: radial-gradient(ellipse 46% 44% at 82% 108%, rgba(236,31,82,0.5) 0%, transparent 100%), radial-gradient(ellipse 44% 40% at 16% 110%, rgba(40,254,180,0.22) 0%, transparent 100%), #08090A; text-align: center">
<h2 style="margin: 0 auto; max-width: 900px; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.75cqi, 48px); line-height: 1.1; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance"><span style="display: block">A useful application still needs</span><span class="k-serif" style="display: block; color: #28FEB4">an acceptable operating model.</span></h2>
<p style="margin: 32px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #BDC1C9; text-wrap: pretty">The requirements belong to the specific environment, data, and contract. A platform description cannot answer them on its own. Bring the technical and security owners into the evaluation early.</p>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 180px), 1fr)); max-width: 858px; margin: clamp(32px, 4cqi, 46px) auto 0; border: 1px solid #45444A; border-radius: 12px; overflow: hidden"><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">01</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">The specific environment</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">02</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">The data</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">03</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">The contract</div></div></div>
</div>
</div>
</section>

<section id="capabilities" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div :ref="ui.ftRef" style="display: flex; flex-direction: column; gap: 24px">
<article class="k-ft" :class="ui.f0">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>sustainment-demo</span><span>/</span><b>Data flows</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Proposed boundary</span><span class="k-ft-chip is-info">Synthetic data</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Touches the workload</span><span class="is-fit">Kind</span><span class="is-fit">Boundary</span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">parts-web</span></span><span class="is-fit"><span class="k-ft-mut">Application</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Inside</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">PartsService</span></span><span class="is-fit"><span class="k-ft-mut">Application</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Inside</span></span></div><div class="k-ft-r"><span class="is-wide">Data service</span><span class="is-fit"><span class="k-ft-mut">Platform</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Inside</span></span></div><div class="k-ft-r"><span class="is-wide">Object storage</span><span class="is-fit"><span class="k-ft-mut">Infrastructure</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Inside</span></span></div><div class="k-ft-r"><span class="is-wide">Identity provider</span><span class="is-fit"><span class="k-ft-mut">Infrastructure</span></span><span class="is-fit"><span class="k-ft-chip is-warn">Outside</span></span></div></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">01</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Make data flows visible.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Map which application components, platform services, and infrastructure dependencies touch the workload. Record the boundary you are actually proposing.</p>
</div>
</article>
<article class="k-ft" :class="ui.f1">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>sustainment-demo</span><span>/</span><b>Evaluation cases</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Cases to demonstrate</span><span class="k-ft-chip is-info">3 of 4 observed</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Case</span><span class="is-fit">Kind</span><span class="is-fit">Result</span></div><div class="k-ft-r"><span class="is-wide">Sign-in with an assigned role</span><span class="is-fit"><span class="k-ft-chip">Identity</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Observed</span></span></div><div class="k-ft-r"><span class="is-wide">Request outside the tenant is denied</span><span class="is-fit"><span class="k-ft-chip">Access</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Observed</span></span></div><div class="k-ft-r"><span class="is-wide">Access event is recorded</span><span class="is-fit"><span class="k-ft-chip">Logging</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Observed</span></span></div><div class="k-ft-r"><span class="is-wide">Record export is recorded</span><span class="is-fit"><span class="k-ft-chip">Logging</span></span><span class="is-fit"><span class="k-ft-chip is-warn">Open</span></span></div></div><div class="k-ft-field"><span>Compared with</span><span style="flex: 1 1 0"></span><span style="color: #171717">Requirements your team provides</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">02</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Test the required behavior.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Agree on the identity, access, and logging cases the evaluation must demonstrate. Compare observed behavior and evidence with the requirements your team provides.</p>
</div>
</article>
<article class="k-ft" :class="ui.f2">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>sustainment-demo</span><span>/</span><b>Responsibilities</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Deployment in your environment</span><span class="k-ft-chip is-info">In review</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Responsibility</span><span class="is-fit">Owner</span></div><div class="k-ft-r"><span class="is-wide">Configures</span><span class="is-fit"><span class="k-ft-chip is-ok">Prime team</span></span></div><div class="k-ft-r"><span class="is-wide">Patches</span><span class="is-fit"><span class="k-ft-chip is-ok">Prime team</span></span></div><div class="k-ft-r"><span class="is-wide">Operates</span><span class="is-fit"><span class="k-ft-chip is-ok">Prime team</span></span></div><div class="k-ft-r"><span class="is-wide">Monitors</span><span class="is-fit"><span class="k-ft-chip is-warn">To assign</span></span></div><div class="k-ft-r"><span class="is-wide">Supports</span><span class="is-fit"><span class="k-ft-chip is-warn">To assign</span></span></div></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">03</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Allocate responsibilities explicitly.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Identify who configures, patches, operates, monitors, and supports each part of the environment. Customer-controlled deployment does not remove those responsibilities.</p>
</div>
</article>
</div>
<p style="margin: 20px 0 0; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.04em; color: #6B6B73">Explanatory illustrations, not product screenshots.</p>
</div>
</section>

<section id="walkthrough" style="background: #F9F9F9">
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

<section id="faq" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; gap: 24px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 260px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance">FAQs</h2>
</div>
<div style="flex: 2.2 1 480px; min-width: 0; border-top: 1px solid #E3E3EA">
<details class="k-faq">
<summary><span>Is Kinotic CMMC certified or FedRAMP authorized?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Do not infer either from the platform’s capabilities or deployment options. No such certification or authorization is claimed here.</p>
</details>
<details class="k-faq">
<summary><span>Can we put CUI or other regulated data into the beta?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>This evaluation path is designed for synthetic, nonsensitive data. Do not use a beta demonstration as authorization to upload regulated information.</p>
</details>
<details class="k-faq">
<summary><span>Does running in our environment establish compliance?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>No. Compliance depends on the applicable requirements, configuration, operational practices, contracts, and evidence. Your authorized reviewers must assess the complete environment.</p>
</details>
</div>
</div>
</section>

</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff">Start with one workflow.</h2>
<p style="margin: 24px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #AFAFB4; text-wrap: balance">Request a technical evaluation and enterprise deployment review.</p>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 16px; margin-top: 36px">
<NuxtLink class="k-btn" to="/" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Request a technical evaluation <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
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
.k-site-solutions-regulated-environments .k-sol-art{display:none;position:absolute;top:50%;right:max(clamp(-40px,-1cqi,0px),calc(50% - 629px));width:min(46%,560px);height:auto;transform:translateY(-46%);pointer-events:none}
.k-site-solutions-regulated-environments .k-sol-eye{margin:0 0 18px;font-family:var(--font-display);font-size:clamp(17px,1.6cqi,20px);letter-spacing:-.01em;color:#087A58}
.k-site-solutions-regulated-environments .k-demo{display:flex;flex-direction:column;gap:8px;margin-top:14px;font-family:var(--font-mono);font-size:12px;line-height:1.5}
.k-site-solutions-regulated-environments .k-demo>span{display:flex;gap:10px;padding:8px 10px;border-radius:6px;white-space:nowrap;overflow:hidden}
.k-site-solutions-regulated-environments .k-demo>span>i{flex:none;font-style:normal;color:#8A8A92}
.k-site-solutions-regulated-environments .k-demo>.is-code{background:#0F1011;color:#E3E3EA}
.k-site-solutions-regulated-environments .k-demo>.is-run{border:1px solid rgba(0,159,104,.4);background:#F4FFFB;color:#075E45}
@container kpage (min-width: 860px){.k-site-solutions-regulated-environments .k-sol-art{display:block}}
.k-site-solutions-regulated-environments .k-hero-art{display:none;position:absolute;width:clamp(170px,18cqi,250px);height:auto;pointer-events:none}
@container kpage (min-width: 981px){.k-site-solutions-regulated-environments .k-hero-art{display:block}}
.k-site-solutions-regulated-environments .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-solutions-regulated-environments .k-soc:hover{opacity:1}
.k-site-solutions-regulated-environments .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-solutions-regulated-environments a{color:#EC1F52}
.k-site-solutions-regulated-environments a:hover{color:#D31346}
.k-site-solutions-regulated-environments .k-page{container-type:inline-size;container-name:kpage}
.k-site-solutions-regulated-environments .k-page a:focus-visible,.k-site-solutions-regulated-environments .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-solutions-regulated-environments .k-btn{transition:filter .15s ease}
.k-site-solutions-regulated-environments .k-btn:hover{filter:brightness(1.12)}
.k-site-solutions-regulated-environments .k-link:hover,.k-site-solutions-regulated-environments .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-solutions-regulated-environments .k-card{transition:box-shadow .15s ease}
.k-site-solutions-regulated-environments .k-ai{transition:background-color .15s ease}
.k-site-solutions-regulated-environments .k-ai:hover{background:#F3F3F4 !important}
.k-site-solutions-regulated-environments .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-solutions-regulated-environments .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-solutions-regulated-environments .k-ai-tab:hover{background:#F9F9F9}
.k-site-solutions-regulated-environments .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-solutions-regulated-environments .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-solutions-regulated-environments .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-solutions-regulated-environments .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-solutions-regulated-environments .k-page section[id]{scroll-margin-top:120px}
.k-site-solutions-regulated-environments .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-solutions-regulated-environments .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-solutions-regulated-environments .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-solutions-regulated-environments .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-solutions-regulated-environments .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-solutions-regulated-environments .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-solutions-regulated-environments .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-solutions-regulated-environments .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-solutions-regulated-environments .k-logo{display:block}
.k-site-solutions-regulated-environments .k-logo-light{display:none}
.k-site-solutions-regulated-environments .k-logo-dark{display:block}
.k-site-solutions-regulated-environments .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-solutions-regulated-environments .k-nav-link,.k-site-solutions-regulated-environments .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-solutions-regulated-environments .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-solutions-regulated-environments .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-solutions-regulated-environments .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-solutions-regulated-environments .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-solutions-regulated-environments .k-menu.is-open{display:flex}
.k-site-solutions-regulated-environments .k-menu-links{display:flex;flex-direction:column}
.k-site-solutions-regulated-environments .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-solutions-regulated-environments .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-solutions-regulated-environments .k-dd-chev{transition:transform .15s ease}
.k-site-solutions-regulated-environments .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-solutions-regulated-environments .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-solutions-regulated-environments .k-dd.is-open .k-dd-panel{display:flex}
.k-site-solutions-regulated-environments .k-mega-col{display:flex;flex-direction:column}
.k-site-solutions-regulated-environments .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-solutions-regulated-environments .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-solutions-regulated-environments .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-solutions-regulated-environments .k-mega-feat{display:none}
.k-site-solutions-regulated-environments .k-mega-img{height:170px;border-radius:14px}
.k-site-solutions-regulated-environments .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-solutions-regulated-environments .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-solutions-regulated-environments .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-solutions-regulated-environments .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-solutions-regulated-environments .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-solutions-regulated-environments .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-solutions-regulated-environments .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-solutions-regulated-environments .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-regulated-environments .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-solutions-regulated-environments .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-solutions-regulated-environments .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-solutions-regulated-environments .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-solutions-regulated-environments .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-solutions-regulated-environments .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-solutions-regulated-environments .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-solutions-regulated-environments .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-solutions-regulated-environments .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-solutions-regulated-environments .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-solutions-regulated-environments .k-acc-ico{flex:none;color:#28FEB4}
.k-site-solutions-regulated-environments .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-solutions-regulated-environments .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-solutions-regulated-environments .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-solutions-regulated-environments .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-solutions-regulated-environments .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-solutions-regulated-environments .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-solutions-regulated-environments .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-solutions-regulated-environments .k-mint{color:#28FEB4}
.k-site-solutions-regulated-environments .k-red{color:#F84C77}
.k-site-solutions-regulated-environments .k-dim{color:#8A8A92}
.k-site-solutions-regulated-environments .k-white{color:#ffffff}
.k-site-solutions-regulated-environments .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-solutions-regulated-environments .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-solutions-regulated-environments .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-solutions-regulated-environments .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-solutions-regulated-environments .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-solutions-regulated-environments .k-in{padding-left:2ch}
.k-site-solutions-regulated-environments .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-solutions-regulated-environments .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-solutions-regulated-environments .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-solutions-regulated-environments .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-solutions-regulated-environments .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-solutions-regulated-environments .k-row:last-child{border-bottom:0}
.k-site-solutions-regulated-environments .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-solutions-regulated-environments .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-solutions-regulated-environments .k-job{display:flex;align-items:center;gap:12px}
.k-site-solutions-regulated-environments .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-solutions-regulated-environments .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-solutions-regulated-environments .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-solutions-regulated-environments .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-solutions-regulated-environments .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-solutions-regulated-environments .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-solutions-regulated-environments .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-solutions-regulated-environments .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-solutions-regulated-environments .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-solutions-regulated-environments .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-solutions-regulated-environments .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-solutions-regulated-environments .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-solutions-regulated-environments .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-solutions-regulated-environments .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-solutions-regulated-environments .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-solutions-regulated-environments .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-solutions-regulated-environments .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-solutions-regulated-environments .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-solutions-regulated-environments .k-trace{position:relative}
.k-site-solutions-regulated-environments .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-solutions-regulated-environments .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-solutions-regulated-environments .k-trace>div{position:relative;z-index:1}
.k-site-solutions-regulated-environments .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-regulated-environments .k-trace::before,.k-site-solutions-regulated-environments .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-solutions-regulated-environments .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-solutions-regulated-environments .k-ping.is-red{border-color:#EC1F52}
.k-site-solutions-regulated-environments .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-solutions-regulated-environments .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-regulated-environments .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-solutions-regulated-environments .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-solutions-regulated-environments .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-regulated-environments .k-code>div,.k-site-solutions-regulated-environments .k-job,.k-site-solutions-regulated-environments .k-span,.k-site-solutions-regulated-environments .k-stat,.k-site-solutions-regulated-environments .k-table,.k-site-solutions-regulated-environments .k-ent{animation:k-rise .5s ease both}
.k-site-solutions-regulated-environments .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-solutions-regulated-environments .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-solutions-regulated-environments .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-solutions-regulated-environments .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-solutions-regulated-environments .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-solutions-regulated-environments .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-solutions-regulated-environments .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-solutions-regulated-environments .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-solutions-regulated-environments .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-solutions-regulated-environments .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-solutions-regulated-environments .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-solutions-regulated-environments .k-job:nth-child(1){animation-delay:0ms}
.k-site-solutions-regulated-environments .k-job:nth-child(2){animation-delay:90ms}
.k-site-solutions-regulated-environments .k-job:nth-child(3){animation-delay:180ms}
.k-site-solutions-regulated-environments .k-job:nth-child(4){animation-delay:270ms}
.k-site-solutions-regulated-environments .k-job:nth-child(5){animation-delay:360ms}
.k-site-solutions-regulated-environments .k-span:nth-child(1){animation-delay:0ms}
.k-site-solutions-regulated-environments .k-span:nth-child(2){animation-delay:90ms}
.k-site-solutions-regulated-environments .k-span:nth-child(3){animation-delay:180ms}
.k-site-solutions-regulated-environments .k-span:nth-child(4){animation-delay:270ms}
.k-site-solutions-regulated-environments .k-span:nth-child(5){animation-delay:360ms}
.k-site-solutions-regulated-environments .k-stat:nth-child(2){animation-delay:100ms}
.k-site-solutions-regulated-environments .k-table{animation-delay:200ms}
.k-site-solutions-regulated-environments .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-solutions-regulated-environments .k-ent:not(.is-on){animation-delay:250ms}
.k-site-solutions-regulated-environments .k-join{animation:k-flow .9s linear infinite}
.k-site-solutions-regulated-environments .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-solutions-regulated-environments .k-live::before,.k-site-solutions-regulated-environments .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-solutions-regulated-environments .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-solutions-regulated-environments .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-solutions-regulated-environments .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-solutions-regulated-environments .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-solutions-regulated-environments .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-solutions-regulated-environments .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-solutions-regulated-environments .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-solutions-regulated-environments .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-solutions-regulated-environments .k-toggle{display:none}
.k-site-solutions-regulated-environments .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-solutions-regulated-environments .k-menu,.k-site-solutions-regulated-environments .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-solutions-regulated-environments .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-solutions-regulated-environments .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-solutions-regulated-environments .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-solutions-regulated-environments .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-solutions-regulated-environments .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-solutions-regulated-environments .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-solutions-regulated-environments .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-solutions-regulated-environments .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-solutions-regulated-environments .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-solutions-regulated-environments .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-solutions-regulated-environments .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-solutions-regulated-environments .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-solutions-regulated-environments .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-solutions-regulated-environments .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-solutions-regulated-environments .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-solutions-regulated-environments .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-solutions-regulated-environments .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-solutions-regulated-environments .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-solutions-regulated-environments .k-menu-links .k-mega-over{display:none}}
.k-site-solutions-regulated-environments .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-solutions-regulated-environments .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-solutions-regulated-environments .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-solutions-regulated-environments .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-solutions-regulated-environments .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-solutions-regulated-environments .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-solutions-regulated-environments .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-solutions-regulated-environments .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-solutions-regulated-environments .k-ft-bar b{font-weight:600;color:#171717}
.k-site-solutions-regulated-environments .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-solutions-regulated-environments .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-solutions-regulated-environments .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-solutions-regulated-environments .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-solutions-regulated-environments .k-ft-r:first-child{border-top:0}
.k-site-solutions-regulated-environments .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-solutions-regulated-environments .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-solutions-regulated-environments .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-solutions-regulated-environments .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-solutions-regulated-environments .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-solutions-regulated-environments .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-solutions-regulated-environments .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-solutions-regulated-environments .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-solutions-regulated-environments .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-solutions-regulated-environments .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-solutions-regulated-environments .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-solutions-regulated-environments .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-solutions-regulated-environments .k-ft-mut{color:#71717A}
.k-site-solutions-regulated-environments .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-solutions-regulated-environments .k-ft-ic.is-ok{background:#009F68}
.k-site-solutions-regulated-environments .k-ft-ic.is-bad{background:#EC1F52}
.k-site-solutions-regulated-environments .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-solutions-regulated-environments .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-solutions-regulated-environments .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-solutions-regulated-environments .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-solutions-regulated-environments .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-solutions-regulated-environments .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-solutions-regulated-environments .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-solutions-regulated-environments .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-solutions-regulated-environments .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-solutions-regulated-environments .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-solutions-regulated-environments .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-solutions-regulated-environments .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-solutions-regulated-environments .k-ft-pop{display:block}}
.k-site-solutions-regulated-environments .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-solutions-regulated-environments .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-solutions-regulated-environments .k-faq>summary::-webkit-details-marker{display:none}
.k-site-solutions-regulated-environments .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-solutions-regulated-environments .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-solutions-regulated-environments .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-solutions-regulated-environments .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-solutions-regulated-environments .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-solutions-regulated-environments .k-pm-side{display:flex}
.k-site-solutions-regulated-environments .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-solutions-regulated-environments .k-acc-item{flex:0 0 94px}
.k-site-solutions-regulated-environments .k-acc-item.is-open{flex:1 1 0}
.k-site-solutions-regulated-environments .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-solutions-regulated-environments .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-solutions-regulated-environments .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-solutions-regulated-environments .k-acc-body{flex:1;padding:32px}
.k-site-solutions-regulated-environments .k-acc-media{flex:1;min-height:300px}
.k-site-solutions-regulated-environments .k-acc-top{flex-direction:column}
.k-site-solutions-regulated-environments .k-side{display:flex}
.k-site-solutions-regulated-environments .k-join{display:block}
.k-site-solutions-regulated-environments .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-solutions-regulated-environments .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-solutions-regulated-environments .k-vid-anchor{position:sticky;top:0;z-index:100;height:0}
.k-site-solutions-regulated-environments .k-vid{position:absolute;top:0;left:0;right:0;height:100vh;height:100dvh;box-sizing:border-box;display:flex;align-items:center;justify-content:center;padding:72px 24px 24px;animation:k-fade .2s ease}
.k-site-solutions-regulated-environments .k-vid-bg{position:absolute;inset:0;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.8);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:pointer}
.k-site-solutions-regulated-environments .k-vid-box{position:relative;width:100%;max-width:960px}
.k-site-solutions-regulated-environments .k-vid-x{position:absolute;top:-52px;right:0;display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid #2B2A32;border-radius:4px;background:#0F1011;color:#ffffff;cursor:pointer}
.k-site-solutions-regulated-environments .k-vid-frame{position:relative;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:18px;aspect-ratio:16/9;box-sizing:border-box;padding:24px;border:1px solid #2B2A32;border-radius:12px;background:radial-gradient(ellipse 60% 55% at 50% 110%,rgba(236,31,82,.28) 0%,transparent 100%),#0F1011;box-shadow:0 30px 80px rgba(0,0,0,.5);text-align:center}
.k-site-solutions-regulated-environments .k-vid-play{display:inline-flex;align-items:center;justify-content:center;width:84px;height:84px;border-radius:50%;background:#28FEB4;color:#08090A;text-decoration:none}
.k-site-solutions-regulated-environments .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-solutions-regulated-environments .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-solutions-regulated-environments .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-solutions-regulated-environments .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-solutions-regulated-environments .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-solutions-regulated-environments .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-solutions-regulated-environments .k-ck-sw.is-on{background:#171717}
.k-site-solutions-regulated-environments .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-solutions-regulated-environments .k-ck-sw:focus-visible,.k-site-solutions-regulated-environments .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-solutions-regulated-environments .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-solutions-regulated-environments .k-ck-btn:hover{background:#F4F4F6}
.k-site-solutions-regulated-environments .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-solutions-regulated-environments .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-solutions-regulated-environments .k-ck,.k-site-solutions-regulated-environments .k-ck-sw,.k-site-solutions-regulated-environments .k-ck-sw::after{animation:none;transition:none}}
</style>
