<script setup lang="ts">
// The marketing site's navigation bar, with its Platform, Solutions and Resources dropdowns and mobile menu.
const ui = useSiteChrome()
const route = useRoute()

watch(() => route.path, ui.closeNav)
</script>

<template>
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
<div class="k-dd" :class="ui.platCls">
<button type="button" class="k-dd-btn" :aria-expanded="ui.platExp" @click="ui.platToggle">Platform <svg class="k-dd-chev" viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 6l4 4 4-4"></path></svg></button>
<div class="k-dd-panel is-lead">
<div class="k-mega-cols">
<div class="k-mega-col k-mega-split">
<div class="k-mega-h">Features</div>
<NuxtLink class="k-mega-link" to="/features/enterprise-security" @click="ui.closeNav">Enterprise Security &amp; Multi-Tenancy</NuxtLink>
<NuxtLink class="k-mega-link" to="/features/software-inventory" @click="ui.closeNav">Software Inventory</NuxtLink>
<NuxtLink class="k-mega-link" to="/features/push-to-deploy" @click="ui.closeNav">Push-to-Deploy</NuxtLink>
<NuxtLink class="k-mega-link" to="/features/services-and-apis" @click="ui.closeNav">Services &amp; APIs</NuxtLink>
<NuxtLink class="k-mega-link" to="/features/ai-development-workflows" @click="ui.closeNav">AI Development Workflows</NuxtLink>
<NuxtLink class="k-mega-link" to="/features/observability" @click="ui.closeNav">Observability</NuxtLink>
<NuxtLink class="k-mega-link" to="/features/application-management" @click="ui.closeNav">Application Management</NuxtLink>
<NuxtLink class="k-mega-link" to="/features/deployment-options" @click="ui.closeNav">Deployment Options</NuxtLink>
<NuxtLink class="k-mega-link" to="/features/data-and-search" @click="ui.closeNav">Data &amp; Search</NuxtLink>
<NuxtLink class="k-mega-link k-mega-over" to="/platform" @click="ui.closeNav">Platform overview</NuxtLink>
</div>
</div>
<div class="k-mega-feat">
<div class="k-mega-img k-grain is-mint"><div aria-hidden="true" style="position: absolute; left: 28px; top: 26px; width: 640px; height: 420px; transform: scale(0.5); transform-origin: 0 0; box-sizing: border-box; border: 8px solid rgba(40,254,180,0.28); border-bottom: 0; border-radius: 22px 22px 0 0; background: #ffffff; background-clip: padding-box; box-shadow: 0 30px 80px rgba(0,0,0,0.5); overflow: hidden; font-family: var(--font-body); font-size: 11.5px; line-height: 1.4; color: #171717; text-align: left; pointer-events: none">
<div style="display: flex; align-items: center; gap: 8px; padding: 9px 12px; border-bottom: 1px solid #E5E5E7; white-space: nowrap">
<span style="flex: none; display: flex; align-items: center; justify-content: center; width: 22px; height: 22px; border-radius: 6px; background: #0F1011"><span style="width: 10px; height: 8px; border-radius: 2px; background: #28FEB4"></span></span>
<span style="color: #A1A1AA">/</span><span style="font-weight: 500">acme</span><span style="padding: 1px 6px; border: 1px solid #BBF7D0; border-radius: 999px; background: #F0FDF4; font-size: 9px; font-weight: 600; letter-spacing: 0.06em; color: #15803D">ORGANIZATION</span>
<span style="color: #A1A1AA">/</span><span style="font-weight: 500">booking-tool</span><span style="padding: 1px 6px; border: 1px solid #BFDBFE; border-radius: 999px; background: #EFF6FF; font-size: 9px; font-weight: 600; letter-spacing: 0.06em; color: #1D4ED8">APPLICATION</span>
<span style="flex: 1 1 0"></span>
</div>
<div style="display: flex; min-width: 0">
<div style="display: flex; flex: 0 0 128px; box-sizing: border-box; flex-direction: column; gap: 2px; padding: 12px 8px; border-right: 1px solid #E5E5E7">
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
</div><div aria-hidden="true" style="position: absolute; inset: 0; border-radius: inherit; box-shadow: inset 0 0 0 1px rgba(15,16,17,0.18), inset -16px -16px 26px -14px rgba(8,9,10,0.24); pointer-events: none"></div></div>
<div class="k-mega-ft">The Kinotic Platform</div>
<p class="k-mega-fp">Enterprise security, deployment, services and data. One foundation for what you build with AI.</p>
<NuxtLink class="k-mega-more" to="/platform" @click="ui.closeNav"><span>Platform overview</span> <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</div>
</div>
<div class="k-dd" :class="ui.solCls">
<button type="button" class="k-dd-btn" :aria-expanded="ui.solExp" @click="ui.solToggle">Solutions <svg class="k-dd-chev" viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 6l4 4 4-4"></path></svg></button>
<div class="k-dd-panel">
<div class="k-mega-cols">
<div class="k-mega-col">
<div class="k-mega-h">Solutions</div>
<NuxtLink class="k-mega-link" to="/solutions/builders" @click="ui.closeNav">Builders</NuxtLink>
<NuxtLink class="k-mega-link" to="/solutions/startups" @click="ui.closeNav">Startups</NuxtLink>
<NuxtLink class="k-mega-link" to="/solutions/agencies" @click="ui.closeNav">Agencies</NuxtLink>
<NuxtLink class="k-mega-link" to="/solutions/small-business" @click="ui.closeNav">Small Business</NuxtLink>
<NuxtLink class="k-mega-link" to="/solutions/regulated-environments" @click="ui.closeNav">Regulated Environments</NuxtLink>
</div>
<div class="k-mega-col">
<div class="k-mega-h">Industries</div>
<NuxtLink class="k-mega-link" to="/industries/technology-and-software" @click="ui.closeNav">Technology &amp; Software</NuxtLink>
<NuxtLink class="k-mega-link" to="/industries/government-and-defense" @click="ui.closeNav">Government &amp; Defense</NuxtLink>
<NuxtLink class="k-mega-link" to="/industries/financial-services" @click="ui.closeNav">Financial Services</NuxtLink>
<NuxtLink class="k-mega-link" to="/industries/manufacturing" @click="ui.closeNav">Manufacturing</NuxtLink>
<NuxtLink class="k-mega-link" to="/industries/healthcare" @click="ui.closeNav">Healthcare</NuxtLink>
<NuxtLink class="k-mega-link" to="/industries/retail" @click="ui.closeNav">Retail &amp; E-Commerce</NuxtLink>
</div>
</div>
<div class="k-mega-feat">
<div class="k-mega-img" style="background: #CDF8E6; overflow: hidden"><svg viewBox="0 0 480 400" fill="none" aria-hidden="true" style="display: block; box-sizing: border-box; width: 100%; height: 100%; padding: 8px 20px"><path d="M240.304 201.982L440.608 286.167L240.304 370.353L40 286.167L240.304 201.982Z" fill="#A4E2CA" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M240.304 115.639L440.608 199.824L240.304 284.009L40 199.824L240.304 115.639Z" fill="#BEF6E0" fill-opacity="0.85" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M40 113.48V116.248M40 286.168V283.4M440.608 113.48V116.248M440.608 286.168V283.4M240.304 197.666V200.433M240.304 370.353V367.585M40 123.997V129.532M40 137.28V142.815M40 150.564V156.099M40 163.848V169.382M40 177.131V182.666M40 190.415V195.95M40 203.698V209.233M40 216.982V222.517M40 230.266V235.801M40 243.549V249.084M40 256.833V262.368M40 270.117V275.652M440.608 123.997V129.532M440.608 137.28V142.815M440.608 150.564V156.099M440.608 163.848V169.382M440.608 177.131V182.666M440.608 190.415V195.95M440.608 203.698V209.233M440.608 216.982V222.517M440.608 230.266V235.801M440.608 243.549V249.084M440.608 256.833V262.368M440.608 270.117V275.652M240.304 208.182V213.717M240.304 221.465V227M240.304 234.749V240.284M240.304 248.033V253.567M240.304 261.316V266.851M240.304 274.6V280.135M240.304 287.884V293.418M240.304 301.167V306.702M240.304 314.451V319.986M240.304 327.734V333.269M240.304 341.018V346.553M240.304 354.302V359.837" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M240.305 29L240.305 30.65M240.305 73L240.305 71.35M240.305 36.15L240.305 39.45M240.305 44.95L240.305 48.25M240.305 53.75L240.305 57.05M240.305 62.55L240.305 65.85" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M240.304 29.2949L440.608 113.48L240.304 197.665L40 113.48L240.304 29.2949Z" fill="#D9F9EC" fill-opacity="0.8" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M286 135.089L241 154.186V102.283L286 83.186V135.089Z" fill="#CDF8E6"></path><path d="M195 135.089V83.186L240 102.283V154.186L195 135.089Z" fill="#A4E2CA"></path><path d="M195.305 86.0225L195.305 135.07L240.305 153.858L285.305 135.07V86.0225L240.305 104.81L195.305 86.0225Z" stroke-width="1.625" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M240.844 104.379L240.844 153.5" stroke-width="1.625" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M240.305 67.2354L285.305 86.0228L240.305 104.81L195.305 86.0228L240.305 67.2354Z" fill="white" stroke-width="1.625" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path></svg></div>
<div class="k-mega-ft">Build the idea. Give it a foundation.</div>
<p class="k-mega-fp">Your first demo is just the start. Keep building toward a live app.</p>
<NuxtLink class="k-mega-more" to="/solutions/builders" @click="ui.closeNav"><span>Kinotic for builders</span> <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</div>
</div>
<NuxtLink class="k-nav-link" to="/enterprise" @click="ui.closeNav">Enterprise</NuxtLink>
<div class="k-dd" :class="ui.resCls">
<button type="button" class="k-dd-btn" :aria-expanded="ui.resExp" @click="ui.resToggle">Resources <svg class="k-dd-chev" viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 6l4 4 4-4"></path></svg></button>
<div class="k-dd-panel is-narrow">
<div class="k-mega-cols">
<div class="k-mega-col">
<div class="k-mega-h">Resources</div>
<NuxtLink class="k-mega-link" to="/getting-started/introduction" @click="ui.closeNav">Docs</NuxtLink>
<a class="k-mega-link" href="https://kinotic-ai.github.io/kinotic/test-results/" @click="ui.closeNav">Test Reports</a>
<a class="k-mega-link" href="https://github.com/kinotic-ai/kinotic" @click="ui.closeNav">GitHub</a>
<NuxtLink class="k-mega-link" to="/blog" @click="ui.closeNav">Blog</NuxtLink>
</div>
</div>
<div class="k-mega-feat">
<div class="k-mega-img" style="background: #FBD5DE; overflow: hidden"><svg viewBox="0 46 480 284" fill="none" aria-hidden="true" style="display: block; width: 100%; height: 100%; overflow: visible"><defs><pattern id="k-res-dots" x="10" y="10" width="40" height="40" patternUnits="userSpaceOnUse"><circle cx="20" cy="20" r="2" fill="#BE123C" fill-opacity="0.22"></circle></pattern></defs><rect x="-590" y="-190" width="1680" height="760" fill="url(#k-res-dots)"></rect><polygon points="240,212 392,264 240,316 88,264" stroke="#BE123C" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.55" fill="rgba(255,255,255,0.4)"></polygon><polygon points="240,180 392,232 240,284 88,232" stroke="#BE123C" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.8" fill="rgba(255,255,255,0.4)"></polygon><path d="M88 232V264M392 232V264M240 284V316" stroke="#BE123C" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.5" fill="none"></path><rect x="170" y="62" width="140" height="104" rx="12" stroke="#BE123C" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" fill="#ffffff"></rect><path d="M170 88H310" stroke="#BE123C" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.8" fill="none"></path><circle cx="186" cy="75" r="3.500" fill="#BE123C"></circle><circle cx="198" cy="75" r="3.500" stroke="#BE123C" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" fill="none"></circle><path d="M188 108h60M188 124h92M188 140h44" stroke="#BE123C" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.6" fill="none"></path><path d="M240 166V200" stroke="#BE123C" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-dasharray="5 6" fill="none"></path><path d="M233 192l7 9 7-9" stroke="#BE123C" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" fill="none"></path><text x="324" y="80" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="11" letter-spacing="1.6" fill="#BE123C">BUILD</text><text x="324" y="96" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="11" letter-spacing="1.6" fill="#BE123C" fill-opacity="0.7">LOVABLE</text><text x="404" y="252" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="11" letter-spacing="1.6" fill="#BE123C">RUN</text><text x="404" y="268" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="11" letter-spacing="1.6" fill="#BE123C" fill-opacity="0.7">KINOTIC</text></svg></div>
<div class="k-mega-ft">Keep building in Lovable. Give the app a place to run.</div>
<p class="k-mega-fp">Lovable gets you from an idea to a working app. Kinotic is the platform underneath.</p>
<NuxtLink class="k-mega-more" to="/blog/comparisons/lovable" @click="ui.closeNav"><span>Read the comparison</span> <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</div>
</div>
<NuxtLink class="k-nav-link" to="/company" @click="ui.closeNav">Company</NuxtLink>
</div>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 8px 12px">
<a class="k-btn" href="https://portal.kinotic.ai/login" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; min-height: 44px; padding: 0 20px; border: 1px solid color-mix(in srgb, currentColor 35%, transparent); border-radius: 4px; font-family: var(--font-mono); font-size: 14px; color: var(--k-ink); text-decoration: none">Login</a>
<a class="k-btn k-nav-cta" href="https://portal.kinotic.ai/signup">Sign up</a>
</div>
</div>
</nav>
</header>
</div>
</div>
<button type="button" class="k-scrim" :class="ui.scrimCls" aria-label="Close menu" tabindex="-1" @click="ui.closeNav"></button>
</template>
