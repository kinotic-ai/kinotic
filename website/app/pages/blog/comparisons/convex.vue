<script setup lang="ts">
// Ported from the "Blog - Comparisons / Convex" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Kinotic vs Convex: Compare the whole operating experience', description: 'Convex and Kinotic share a belief: AI-written code needs a sound backend. Compare the different choices each makes about how an application is built and run.' })

useSchemaOrg([
  defineArticle({ headline: 'Compare the whole operating experience.', description: 'Convex and Kinotic share a belief: AI-written code needs a sound backend. Compare the different choices each makes about how an application is built and run.' }),
  defineBreadcrumb({ itemListElement: [{ name: 'Home', item: '/' }, { name: 'Blog', item: '/blog' }, { name: 'Kinotic vs Convex' }] }),
])

const ui = useSitePage()
</script>

<template>
  <div class="k-site-blog-comparisons-convex">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteNav />

<main>
<article id="home" style="background: radial-gradient(ellipse 46% 420px at 100% 0%, rgba(40,254,180,0.24) 0%, transparent 100%), radial-gradient(ellipse 30% 300px at 0% 0%, rgba(236,31,82,0.08) 0%, transparent 100%), #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(36px, 5cqi, 64px)); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<header style="padding-bottom: clamp(32px, 4.4cqi, 56px); border-bottom: 1px solid #D4D4DA">
<nav aria-label="Breadcrumb" style="display: flex; flex-wrap: wrap; align-items: center; gap: 8px; font-family: var(--font-body); font-size: 15px; color: #45444A">
<NuxtLink class="k-link" to="/blog" style="color: #171717; text-decoration: none">Blog</NuxtLink><span aria-hidden="true">›</span><span>Comparisons</span><span aria-hidden="true">›</span><span>Kinotic and Convex</span>
</nav>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 32px clamp(32px, 5cqi, 64px); margin-top: 22px">
<div style="flex: 1.15 1 400px; min-width: 0">
<div style="margin: 0 0 16px; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.14em; text-transform: uppercase; color: #087A58">Kinotic and Convex</div>
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 4.4cqi, 56px); line-height: 1.06; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Compare the whole <span class="k-serif">operating experience.</span></h1>
<p style="margin: 18px 0 0; max-width: 600px; font-family: var(--font-display); font-size: clamp(16px, 1.6cqi, 19px); line-height: 1.45; letter-spacing: -0.01em; color: #45444A; text-wrap: pretty">Convex and Kinotic share a belief: AI-written code needs a sound backend. They make different choices about how an application is built and run.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 28px; margin-top: 30px">
<a class="k-btn" href="https://portal.kinotic.ai/signup" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 46px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #171717; color: #ffffff">Start the free beta <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></a>
<NuxtLink class="k-ft-more" to="/contact" style="margin-top: 0"><span>Discuss your application</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
<div style="margin-top: 34px; font-family: var(--font-body); font-weight: 500; font-size: 13px; letter-spacing: 0.16em; text-transform: uppercase; color: #45444A">Last reviewed: date to add at publish</div>
</div>
<div style="flex: 1 1 320px; min-width: 0; max-width: 520px; aspect-ratio: 4 / 3; border-radius: clamp(16px, 2cqi, 24px); overflow: hidden"><svg viewBox="0 0 480 360" preserveAspectRatio="xMidYMid slice" aria-hidden="true" style="display: block; width: 100%; height: 100%"><rect width="480" height="360" fill="#B8F5DC"></rect><circle cx="30" cy="30" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="70" cy="30" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="110" cy="30" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="150" cy="30" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="190" cy="30" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="230" cy="30" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="270" cy="30" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="310" cy="30" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="350" cy="30" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="390" cy="30" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="430" cy="30" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="30" cy="70" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="70" cy="70" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="110" cy="70" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="150" cy="70" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="190" cy="70" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="230" cy="70" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="270" cy="70" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="310" cy="70" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="350" cy="70" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="390" cy="70" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="430" cy="70" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="30" cy="110" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="70" cy="110" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="110" cy="110" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="150" cy="110" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="190" cy="110" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="230" cy="110" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="270" cy="110" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="310" cy="110" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="350" cy="110" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="390" cy="110" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="430" cy="110" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="30" cy="150" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="70" cy="150" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="110" cy="150" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="150" cy="150" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="190" cy="150" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="230" cy="150" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="270" cy="150" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="310" cy="150" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="350" cy="150" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="390" cy="150" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="430" cy="150" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="30" cy="190" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="70" cy="190" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="110" cy="190" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="150" cy="190" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="190" cy="190" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="230" cy="190" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="270" cy="190" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="310" cy="190" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="350" cy="190" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="390" cy="190" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="430" cy="190" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="30" cy="230" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="70" cy="230" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="110" cy="230" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="150" cy="230" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="190" cy="230" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="230" cy="230" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="270" cy="230" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="310" cy="230" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="350" cy="230" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="390" cy="230" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="430" cy="230" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="30" cy="270" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="70" cy="270" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="110" cy="270" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="150" cy="270" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="190" cy="270" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="230" cy="270" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="270" cy="270" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="310" cy="270" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="350" cy="270" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="390" cy="270" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="430" cy="270" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="30" cy="310" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="70" cy="310" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="110" cy="310" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="150" cy="310" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="190" cy="310" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="230" cy="310" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="270" cy="310" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="310" cy="310" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="350" cy="310" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="390" cy="310" r="2" fill="#087A58" fill-opacity="0.22"></circle><circle cx="430" cy="310" r="2" fill="#087A58" fill-opacity="0.22"></circle><rect x="30" y="92" width="196" height="196" rx="14" stroke="#087A58" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" fill="#ffffff"></rect><rect x="44" y="108" width="168" height="30" rx="8" stroke="#087A58" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.7" fill="#E9FDF5"></rect><circle cx="58" cy="123" r="3" fill="#087A58"></circle><text x="70" y="127" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10.500" letter-spacing="1.4" fill="#087A58">FUNCTIONS</text><rect x="44" y="244" width="168" height="30" rx="8" stroke="#087A58" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.7" fill="#E9FDF5"></rect><circle cx="58" cy="259" r="3" fill="#087A58"></circle><text x="70" y="263" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10.500" letter-spacing="1.4" fill="#087A58">REACTIVE DATA</text><path d="M112 146V236M104 228l8 8 8-8" stroke="#087A58" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-dasharray="4 5" fill="none"></path><path d="M144 236V146M136 154l8-8 8 8" stroke="#087A58" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-dasharray="4 5" fill="none"></path><circle cx="128" cy="191" r="5" fill="#087A58"></circle><rect x="254" y="92" width="196" height="196" rx="14" stroke="#087A58" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" fill="#ffffff"></rect><rect x="266" y="102" width="172" height="30" rx="8" stroke="#087A58" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.7" fill="#E9FDF5"></rect><circle cx="280" cy="117" r="3" fill="#087A58"></circle><text x="292" y="121" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10.500" letter-spacing="1.4" fill="#087A58">DATA</text><rect x="266" y="138" width="172" height="30" rx="8" stroke="#087A58" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.7" fill="#E9FDF5"></rect><circle cx="280" cy="153" r="3" fill="#087A58"></circle><text x="292" y="157" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10.500" letter-spacing="1.4" fill="#087A58">SERVICES</text><rect x="266" y="174" width="172" height="30" rx="8" stroke="#087A58" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.7" fill="#E9FDF5"></rect><circle cx="280" cy="189" r="3" fill="#087A58"></circle><text x="292" y="193" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10.500" letter-spacing="1.4" fill="#087A58">SIGN-IN</text><rect x="266" y="210" width="172" height="30" rx="8" stroke="#087A58" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.7" fill="#E9FDF5"></rect><circle cx="280" cy="225" r="3" fill="#087A58"></circle><text x="292" y="229" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10.500" letter-spacing="1.4" fill="#087A58">DEPLOYMENT</text><rect x="266" y="246" width="172" height="30" rx="8" stroke="#087A58" stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.7" fill="#E9FDF5"></rect><circle cx="280" cy="261" r="3" fill="#087A58"></circle><text x="292" y="265" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10.500" letter-spacing="1.4" fill="#087A58">OBSERVABILITY</text><text x="30" y="80" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10.500" letter-spacing="1.4" fill="#087A58">TYPESCRIPT BACKEND</text><text x="254" y="80" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10.500" letter-spacing="1.4" fill="#087A58">APPLICATION PLATFORM</text><text x="30" y="312" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10.500" letter-spacing="1.4" fill="#087A58" fill-opacity="0.75">CONVEX</text><text x="254" y="312" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="10.500" letter-spacing="1.4" fill="#087A58" fill-opacity="0.75">KINOTIC</text></svg></div>
</div>
</header>
<section id="summary" style="padding-top: clamp(48px, 6.6cqi, 84px); display: flex; flex-wrap: wrap; align-items: baseline; gap: 16px clamp(32px, 6cqi, 84px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.9cqi, 50px); line-height: 1.12; letter-spacing: -0.03em; text-wrap: balance; flex: 1 1 300px; color: #171717">Where <span class="k-serif">Convex fits</span></h2>
<p style="flex: 1.5 1 380px; margin: 0; max-width: 640px; font-family: var(--font-body); font-size: 18px; line-height: 1.55; color: #2B2A32; text-wrap: pretty">Convex offers a TypeScript programming model with reactive data, and it documents self-hosting. Teams that like that model have good reason to.</p>
</section>
<section id="compare" style="padding-top: clamp(48px, 6.6cqi, 84px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.9cqi, 50px); line-height: 1.12; letter-spacing: -0.03em; text-wrap: balance; color: #171717; margin-bottom: clamp(20px, 2.8cqi, 32px)">Four <span class="k-serif">questions</span></h2>
<div class="k-vs"><div class="k-vs-r is-head"><div></div><div>Convex</div><div>Kinotic</div></div><div class="k-vs-r"><div>Core job</div><div>A TypeScript backend with reactive data</div><div>An application platform: data, services, sign-in, deployment and observability in one model</div></div><div class="k-vs-r"><div>Application model</div><div>Functions and data in the Convex programming model</div><div>TypeScript entities with generated data services; persistence is backed by Elasticsearch</div></div><div class="k-vs-r"><div>Where it runs</div><div>Managed, with documented self-hosting</div><div>Kinotic Cloud (beta, free to try) or your own Kubernetes</div></div><div class="k-vs-r"><div>Test first</div><div>Consistency, latency and which behaviour must stay identical after a move</div><div>Your hardest query, one denied-access case, one deployment</div></div></div>
</section>
<section id="why" style="padding-top: clamp(48px, 6.6cqi, 84px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.9cqi, 50px); line-height: 1.12; letter-spacing: -0.03em; text-wrap: balance; color: #171717">When to consider <span class="k-serif">Kinotic</span></h2>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 250px), 1fr)); gap: 28px clamp(24px, 4cqi, 56px); margin-top: clamp(24px, 3.4cqi, 40px)"><div style="min-width: 0; padding-top: 18px; border-top: 1px solid #171717"><div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">01</div><h3 style="margin: 10px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">You want sign-in and deployment in the same model.</h3><p style="margin: 10px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Kinotic treats identity, deployment and observability as part of the application, alongside data and services.</p></div><div style="min-width: 0; padding-top: 18px; border-top: 1px solid #171717"><div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">02</div><h3 style="margin: 10px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">You have a customer-controlled environment in mind.</h3><p style="margin: 10px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Start on Kinotic Cloud. Run the same platform in your own Kubernetes.</p></div><div style="min-width: 0; padding-top: 18px; border-top: 1px solid #171717"><div style="font-family: var(--font-mono); font-size: 13px; color: #087A58">03</div><h3 style="margin: 10px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 22px; line-height: 1.2; letter-spacing: -0.01em; color: #171717; text-wrap: balance">Your directory is Entra or Okta.</h3><p style="margin: 10px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Sign-in through your own directory is an Enterprise feature of the own-cloud plans.</p></div></div>
</section>
<section id="stay" style="padding-top: clamp(48px, 6.6cqi, 84px)">
<div style="box-sizing: border-box; display: flex; flex-wrap: wrap; align-items: baseline; gap: 12px clamp(32px, 6cqi, 84px); padding: clamp(28px, 4cqi, 48px); border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #ffffff">
<h2 style="margin: 0; flex: 1 1 280px; font-family: var(--font-display); font-weight: 600; font-size: clamp(26px, 3cqi, 38px); line-height: 1.14; letter-spacing: -0.03em; color: #171717">Stay with <span class="k-serif">Convex if</span></h2>
<p style="flex: 1.5 1 360px; margin: 0; font-family: var(--font-body); font-size: 18px; line-height: 1.55; color: #2B2A32; text-wrap: pretty">Your team prefers the Convex programming model and it already meets your needs.</p>
</div>
</section>
<section id="path" style="padding-top: clamp(48px, 6.6cqi, 84px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.9cqi, 50px); line-height: 1.12; letter-spacing: -0.03em; text-wrap: balance; max-width: 900px; color: #171717">Start on Kinotic Cloud. <span class="k-serif">Run it in your own cloud when you are ready.</span></h2>
<div style="display: flex; flex-wrap: wrap; gap: 20px; margin-top: clamp(24px, 3.4cqi, 40px)">
<article style="flex: 1 1 380px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; padding: clamp(26px, 3.4cqi, 40px); border: 1px solid #2B2A32; border-radius: var(--radius-xl); background: #0F1011; overflow: hidden">
<div style="display: flex; align-items: flex-start; justify-content: space-between; gap: 12px">
<div style="flex: 1 1 0; min-width: 0">
<div style="font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.12em; text-transform: uppercase; color: #8A8A92"><span style="color: #28FEB4">01</span> · Kinotic Cloud</div>
<h3 style="margin: 16px 0 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(24px, 2.7cqi, 30px); line-height: 1.2; letter-spacing: -0.01em; color: #ffffff; text-wrap: balance">Start in the free beta</h3>
</div>
<div class="k-illo" aria-hidden="true" style="position: relative; flex: none; width: clamp(130px, 42%, 230px); aspect-ratio: 364.667 / 280; margin: -22px -22px -10px 0"><img src="/images/site/kinotic-cloud-illustration.svg" alt="" style="display: block; width: 100%; height: 100%" loading="lazy" decoding="async"><span class="k-ping is-red" style="left: 39.7%; top: 35.4%; animation-delay: 0s"></span><span class="k-ping" style="left: 62.3%; top: 47.5%; animation-delay: 0.9s"></span><span class="k-ping" style="left: 50.8%; top: 67.9%; animation-delay: 1.8s"></span></div>
</div>
<p style="margin: 28px 0 0; font-family: var(--font-body); font-size: 17px; line-height: 1.5; color: #BDC1C9; text-wrap: pretty">Kinotic Cloud is free to try while it is in beta, with nothing to install.</p>
<p style="margin: auto 0 0; padding-top: 28px; font-family: var(--font-body); font-weight: 600; font-size: 16px; line-height: 1.45; color: #ffffff"><span style="display: block; padding-top: 24px; border-top: 1px solid #2B2A32">Free to try. Nothing to install.</span></p>
</article>
<article style="flex: 1 1 380px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; padding: clamp(26px, 3.4cqi, 40px); border: 1px solid #2B2A32; border-radius: var(--radius-xl); background: #0F1011; overflow: hidden">
<div style="display: flex; align-items: flex-start; justify-content: space-between; gap: 12px">
<div style="flex: 1 1 0; min-width: 0">
<div style="font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.12em; text-transform: uppercase; color: #8A8A92"><span style="color: #28FEB4">02</span> · Your own Kubernetes</div>
<h3 style="margin: 16px 0 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(24px, 2.7cqi, 30px); line-height: 1.2; letter-spacing: -0.01em; color: #ffffff; text-wrap: balance">Run it in your own cloud</h3>
</div>
<div class="k-illo" aria-hidden="true" style="position: relative; flex: none; width: clamp(130px, 42%, 230px); aspect-ratio: 364.667 / 280; margin: -22px -22px -10px 0"><svg viewBox="0 0 364.667 280" width="100%" height="100%" fill="none" style="display: block"><defs><radialGradient id="k-vt-g" cx="0" cy="0" r="1" gradientUnits="userSpaceOnUse" gradientTransform="translate(182.333 140) scale(182.333 140)"><stop stop-color="#28FEB4" stop-opacity="0.2"></stop><stop offset="0.7" stop-color="#28FEB4" stop-opacity="0"></stop></radialGradient></defs><rect width="364.667" height="280" fill="url(#k-vt-g)"></rect><polygon points="182,152 282,192 182,232 82,192" stroke="#28FEB4" stroke-opacity="0.45" stroke-width="1.4" stroke-linejoin="round" fill="#28FEB4" fill-opacity="0.04"></polygon><polygon points="182,102 282,142 182,182 82,142" stroke="#28FEB4" stroke-opacity="0.7" stroke-width="1.4" stroke-linejoin="round" fill="#28FEB4" fill-opacity="0.07"></polygon><polygon points="182,52 282,92 182,132 82,92" stroke="#28FEB4" stroke-opacity="1" stroke-width="1.4" stroke-linejoin="round" fill="#28FEB4" fill-opacity="0.1"></polygon></svg></div>
</div>
<p style="margin: 28px 0 0; font-family: var(--font-body); font-size: 17px; line-height: 1.5; color: #BDC1C9; text-wrap: pretty">When your organization needs its own environment, deploy the same platform to your own Kubernetes.</p>
<p style="margin: auto 0 0; padding-top: 28px; font-family: var(--font-body); font-weight: 600; font-size: 16px; line-height: 1.45; color: #ffffff"><span style="display: block; padding-top: 24px; border-top: 1px solid #2B2A32"><NuxtLink class="k-link" to="/contact" style="color: #ffffff; text-decoration: none">Contact us for pricing →</NuxtLink></span></p>
</article>
</div>
</section>
<section id="faq" style="padding-top: clamp(48px, 6.6cqi, 84px); display: flex; flex-wrap: wrap; align-items: flex-start; gap: 24px clamp(32px, 6cqi, 84px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.9cqi, 50px); line-height: 1.12; letter-spacing: -0.03em; text-wrap: balance; flex: 1 1 240px; color: #171717">FAQs</h2>
<div style="flex: 2 1 420px; min-width: 0">
<details class="k-faq">
<summary><span>Which is better for real-time apps?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Test it. Implement the same workflow on both with clear consistency and latency requirements.</p>
</details>
<details class="k-faq">
<summary><span>Is Kinotic TypeScript too?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Entities and application services are written in TypeScript. The platform itself is built on the JVM.</p>
</details>
</div>
</section>
<nav class="k-ar-pn" aria-label="More comparisons" style="margin-top: clamp(48px, 6.6cqi, 84px)">
<NuxtLink to="/blog/comparisons/retool"><span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M13 8H3M7 4L3 8l4 4"></path></svg> Previous comparison</span><b>Kinotic and Retool</b></NuxtLink>
<NuxtLink class="is-next" to="/blog/comparisons/firebase"><span>Next comparison <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 8h10M9 4l4 4-4 4"></path></svg></span><b>Kinotic and Firebase Studio</b></NuxtLink>
</nav>
<section aria-label="Suggested articles" style="margin-top: clamp(48px, 6.6cqi, 84px)">
<div style="display: flex; flex-wrap: wrap; align-items: baseline; justify-content: space-between; gap: 8px 24px; margin-bottom: clamp(20px, 2.8cqi, 32px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.4cqi, 42px); line-height: 1.12; letter-spacing: -0.03em; color: #171717">Suggested <span class="k-serif">articles</span></h2>
<NuxtLink class="k-ft-more" to="/blog" style="margin-top: 0"><span>All articles</span><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
<div class="k-bl-grid" style="grid-template-columns: repeat(auto-fill, minmax(min(100%, 290px), 1fr))">
<article class="k-bl-card">
<div class="k-bl-tile"><div><span>Guides</span><b>Push-to-deploy, step by step</b></div><svg viewBox="0 0 200 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="200" height="200" fill="#0B3B2E"></rect><rect x="34" y="120" width="20" height="40" rx="3" stroke="#7DFBCF" stroke-width="1.2" stroke-opacity="0.6" fill="rgba(125,251,207,0.08)"></rect><rect x="66" y="96" width="20" height="64" rx="3" stroke="#7DFBCF" stroke-width="1.2" stroke-opacity="0.6" fill="rgba(125,251,207,0.08)"></rect><rect x="98" y="108" width="20" height="52" rx="3" stroke="#7DFBCF" stroke-width="1.2" stroke-opacity="0.6" fill="rgba(125,251,207,0.08)"></rect><rect x="130" y="72" width="20" height="88" rx="3" stroke="#7DFBCF" stroke-width="1.2" stroke-opacity="0.6" fill="rgba(125,251,207,0.08)"></rect><rect x="162" y="50" width="20" height="110" rx="3" stroke="#7DFBCF" stroke-width="1.2" stroke-opacity="0.6" fill="rgba(125,251,207,0.08)"></rect><path d="M28 160H192" stroke="#7DFBCF" stroke-width="1.3" fill="none" stroke-linecap="round" stroke-linejoin="round" stroke-opacity="0.7"></path><path d="M44 112L76 88L108 98L140 62L172 44" stroke="#7DFBCF" stroke-width="1.3" fill="none" stroke-linecap="round" stroke-linejoin="round"></path><circle cx="44" cy="112" r="4" fill="#0B3B2E" stroke="#7DFBCF" stroke-width="1.4"></circle><circle cx="76" cy="88" r="4" fill="#0B3B2E" stroke="#7DFBCF" stroke-width="1.4"></circle><circle cx="108" cy="98" r="4" fill="#0B3B2E" stroke="#7DFBCF" stroke-width="1.4"></circle><circle cx="140" cy="62" r="4" fill="#0B3B2E" stroke="#7DFBCF" stroke-width="1.4"></circle><circle cx="172" cy="44" r="4" fill="#0B3B2E" stroke="#7DFBCF" stroke-width="1.4"></circle></svg></div>
<div class="k-bl-meta"><span>Dec 2026</span><span>Kinotic Team</span></div>
<h3 class="k-bl-t">Push-to-deploy, step by step: from a commit to a running app</h3>
</article>
<article class="k-bl-card">
<div class="k-bl-tile"><div><span>Guides</span><b>Trace a failed request to its cause</b></div><svg viewBox="0 0 200 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="200" height="200" fill="#B8F5DC"></rect><polygon points="100,102 172,136 100,170 28,136" stroke="#087A58" stroke-width="1.4" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.5" fill="rgba(255,255,255,0.35)"></polygon><polygon points="100,70 172,104 100,138 28,104" stroke="#087A58" stroke-width="1.4" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.7" fill="rgba(255,255,255,0.35)"></polygon><polygon points="100,38 172,72 100,106 28,72" stroke="#087A58" stroke-width="1.4" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="1" fill="rgba(255,255,255,0.35)"></polygon><path d="M28 72V136M172 72V136" stroke="#087A58" stroke-width="1.4" stroke-linejoin="round" stroke-linecap="round" stroke-opacity="0.5" stroke-dasharray="4 6" fill="none"></path></svg></div>
<div class="k-bl-meta"><span>Dec 2026</span><span>Kinotic Team</span></div>
<h3 class="k-bl-t">Trace a failed request to its cause with logs, metrics and traces</h3>
</article>
<article class="k-bl-card">
<div class="k-bl-tile"><div><span>Editorial</span><b>Identity and tenant boundaries</b></div><svg viewBox="0 0 200 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><rect width="200" height="200" fill="#FBD5DE"></rect><circle cx="25" cy="25" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="55" cy="25" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="85" cy="25" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="115" cy="25" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="145" cy="25" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="175" cy="25" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="25" cy="55" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="55" cy="55" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="85" cy="55" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="115" cy="55" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="145" cy="55" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="175" cy="55" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="25" cy="85" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="55" cy="85" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="85" cy="85" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="115" cy="85" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="145" cy="85" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="175" cy="85" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="25" cy="115" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="55" cy="115" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="85" cy="115" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="115" cy="115" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="145" cy="115" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="175" cy="115" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="25" cy="145" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="55" cy="145" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="85" cy="145" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="115" cy="145" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="145" cy="145" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="175" cy="145" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="25" cy="175" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="55" cy="175" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="85" cy="175" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="115" cy="175" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="145" cy="175" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><circle cx="175" cy="175" r="1.800" fill="#BE123C" fill-opacity="0.35"></circle><path d="M25 145H85V85H145V55H175" stroke="#BE123C" stroke-width="1.5" fill="none" stroke-linecap="round" stroke-linejoin="round"></path><circle cx="85" cy="145" r="5" stroke="#BE123C" stroke-width="1.5" fill="#ffffff"></circle><circle cx="85" cy="85" r="5" stroke="#BE123C" stroke-width="1.5" fill="#ffffff"></circle><circle cx="145" cy="85" r="5" stroke="#BE123C" stroke-width="1.5" fill="#ffffff"></circle><circle cx="145" cy="55" r="5" stroke="#BE123C" stroke-width="1.5" fill="#ffffff"></circle></svg></div>
<div class="k-bl-meta"><span>Dec 2026</span><span>Kinotic Team</span></div>
<h3 class="k-bl-t">Identity and tenant boundaries, explained</h3>
</article>
</div>
</section>
</div>
</article>
</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff">Test it on one workflow.</h2>
<p style="margin: 24px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #AFAFB4; text-wrap: balance">Bring one real workflow. Build it, deploy it, and see what it takes to run.</p>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 16px; margin-top: 36px">
<a class="k-btn" href="https://portal.kinotic.ai/signup" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Start the free beta <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></a>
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
.k-site-blog-comparisons-convex .k-vs{border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff;overflow:hidden}
.k-site-blog-comparisons-convex .k-vs-r{display:grid;grid-template-columns:minmax(0,1fr);border-top:1px solid #E3E3EA}
.k-site-blog-comparisons-convex .k-vs-r:first-child{border-top:0}
.k-site-blog-comparisons-convex .k-vs-r>div{min-width:0;box-sizing:border-box;padding:14px 22px;font-family:var(--font-body);font-size:16px;line-height:1.5;color:#2B2A32}
.k-site-blog-comparisons-convex .k-vs-r>div:first-child{padding-top:20px;font-family:var(--font-display);font-weight:500;font-size:18px;color:#171717}
.k-site-blog-comparisons-convex .k-vs-r>div:last-child{padding-bottom:20px}
.k-site-blog-comparisons-convex .k-vs-r>div::before{display:block;margin-bottom:4px;font-family:var(--font-mono);font-size:11px;letter-spacing:.12em;text-transform:uppercase;color:#71717A}
.k-site-blog-comparisons-convex .k-vs-r>div:nth-child(2)::before{content:"Convex"}
.k-site-blog-comparisons-convex .k-vs-r>div:nth-child(3)::before{content:"Kinotic";color:#087A58}
.k-site-blog-comparisons-convex .k-vs-r.is-head{display:none}
.k-site-blog-comparisons-convex .k-vs-r>div:nth-child(3){background:#F4FFFB}
@container kpage (min-width: 820px){.k-site-blog-comparisons-convex .k-vs-r{grid-template-columns:minmax(0,0.6fr) minmax(0,1fr) minmax(0,1fr)}
.k-site-blog-comparisons-convex .k-vs-r>div{padding:22px 24px}
.k-site-blog-comparisons-convex .k-vs-r>div+div{border-left:1px solid #E3E3EA}
.k-site-blog-comparisons-convex .k-vs-r>div::before{display:none}
.k-site-blog-comparisons-convex .k-vs-r.is-head{display:grid}
.k-site-blog-comparisons-convex .k-vs-r.is-head>div{padding:16px 24px;font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.12em;text-transform:uppercase;color:#71717A}
.k-site-blog-comparisons-convex .k-vs-r.is-head>div:nth-child(3){color:#087A58}}
.k-site-blog-comparisons-convex .k-ar{display:grid;grid-template-columns:minmax(0,1fr);gap:36px}
.k-site-blog-comparisons-convex .k-ar-rail{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,200px),1fr));gap:24px 32px;align-content:start}
.k-site-blog-comparisons-convex .k-ar-cap{margin:0 0 12px;padding-bottom:10px;border-bottom:1px solid #E3E3EA;font-family:var(--font-mono);font-size:11px;letter-spacing:.14em;text-transform:uppercase;color:#71717A}
.k-site-blog-comparisons-convex .k-ar-body{min-width:0;max-width:700px;font-family:var(--font-body);font-size:17px;line-height:1.6;color:#2B2A32}
.k-site-blog-comparisons-convex .k-ar-body>p{margin:0 0 20px;text-wrap:pretty}
.k-site-blog-comparisons-convex .k-ar-body>h2{margin:44px 0 16px;font-family:var(--font-display);font-weight:500;font-size:clamp(24px,2.5cqi,30px);line-height:1.2;letter-spacing:-.02em;color:#171717;text-wrap:balance}
.k-site-blog-comparisons-convex .k-ar-body a{color:#171717;font-weight:500;text-underline-offset:3px}
.k-site-blog-comparisons-convex .k-ar-code{margin:28px 0;padding:clamp(20px,3cqi,36px);border-radius:10px;background:#EFEEEA;overflow-x:auto;font-family:var(--font-mono);font-size:13.500px;line-height:1.9;color:#171717;white-space:pre}
.k-site-blog-comparisons-convex .k-ar-note{font-style:italic;color:#45444A}
.k-site-blog-comparisons-convex .k-ar-share{display:inline-flex;align-items:center;justify-content:center;width:36px;height:36px;border:1px solid #E3E3EA;border-radius:8px;background:#ffffff;color:#171717;cursor:pointer;text-decoration:none}
.k-site-blog-comparisons-convex .k-ar-share:hover{border-color:#171717}
.k-site-blog-comparisons-convex .k-ar-share>img{width:15px;height:15px;filter:brightness(0)}
.k-site-blog-comparisons-convex .k-ar-pn{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,280px),1fr));gap:1px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#E3E3EA;overflow:hidden}
.k-site-blog-comparisons-convex .k-ar-pn>a{display:flex;flex-direction:column;gap:10px;min-width:0;box-sizing:border-box;padding:26px 28px;background:#ffffff;text-decoration:none;color:#171717;transition:background .2s ease}
.k-site-blog-comparisons-convex .k-ar-pn>a:hover{background:#F4FFFB}
.k-site-blog-comparisons-convex .k-ar-pn>a.is-next{align-items:flex-end;text-align:right}
.k-site-blog-comparisons-convex .k-ar-pn span{display:inline-flex;align-items:center;gap:8px;font-family:var(--font-mono);font-size:12px;letter-spacing:.1em;text-transform:uppercase;color:#087A58}
.k-site-blog-comparisons-convex .k-ar-pn b{font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.25;letter-spacing:-.01em;text-wrap:balance}
@container kpage (min-width: 900px){.k-site-blog-comparisons-convex .k-ar{grid-template-columns:232px minmax(0,1fr);gap:clamp(40px,6cqi,84px)}
.k-site-blog-comparisons-convex .k-ar-rail{grid-template-columns:minmax(0,1fr);position:sticky;top:120px}}
.k-site-blog-comparisons-convex .k-bl{display:grid;grid-template-columns:minmax(0,1fr);gap:32px}
.k-site-blog-comparisons-convex .k-bl-cap{margin:0 0 14px;font-family:var(--font-body);font-size:14px;color:#71717A}
.k-site-blog-comparisons-convex .k-bl-g{border-top:1px solid #E3E3EA}
.k-site-blog-comparisons-convex .k-bl-g:last-child{border-bottom:1px solid #E3E3EA}
.k-site-blog-comparisons-convex .k-bl-btn{display:flex;align-items:center;gap:12px;width:100%;box-sizing:border-box;min-height:52px;margin:4px 0;padding:0 12px;border:0;border-radius:8px;background:transparent;font-family:var(--font-display);font-weight:500;font-size:18px;letter-spacing:-.01em;color:#171717;text-align:left;cursor:pointer}
.k-site-blog-comparisons-convex .k-bl-btn:hover{background:#F1F1EE}
.k-site-blog-comparisons-convex .k-bl-btn.is-on{background:#E9E7E2}
.k-site-blog-comparisons-convex .k-bl-btn:focus-visible{outline:2px solid var(--brand-600);outline-offset:2px}
.k-site-blog-comparisons-convex .k-bl-btn>svg{flex:none;transition:transform .2s ease}
.k-site-blog-comparisons-convex .k-bl-g.is-open>.k-bl-btn>svg{transform:rotate(90deg)}
.k-site-blog-comparisons-convex .k-bl-sub{display:none;padding:0 0 8px}
.k-site-blog-comparisons-convex .k-bl-g.is-open>.k-bl-sub{display:block}
.k-site-blog-comparisons-convex .k-bl-btn.is-sub{min-height:42px;margin:0;font-family:var(--font-body);font-weight:400;font-size:16px;letter-spacing:0}
.k-site-blog-comparisons-convex .k-bl-btn.is-sub::before{content:"";flex:none;width:5px;height:5px;margin:0 4px 0 5px;background:#BDBDC4}
.k-site-blog-comparisons-convex .k-bl-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(min(100%,250px),1fr));gap:20px}
.k-site-blog-comparisons-convex .k-bl-card{display:flex;flex-direction:column;min-width:0;box-sizing:border-box;padding:10px 10px 22px;border:1px solid #E3E3EA;border-radius:22px;background:#ffffff;transition:box-shadow .2s ease,transform .2s ease}
.k-site-blog-comparisons-convex .k-bl-card:hover{box-shadow:0 14px 36px rgba(23,23,23,.08);transform:translateY(-2px)}
.k-site-blog-comparisons-convex .k-bl-card.is-hide{display:none}
.k-site-blog-comparisons-convex .k-bl-tile{position:relative;display:flex;aspect-ratio:16 / 9;border-radius:14px;overflow:hidden;background:#EFEEEA}
.k-site-blog-comparisons-convex .k-bl-tile>div{flex:1 1 50%;min-width:0;box-sizing:border-box;display:flex;flex-direction:column;justify-content:space-between;padding:12px 12px 14px}
.k-site-blog-comparisons-convex .k-bl-tile>div>span{font-family:var(--font-mono);font-size:10px;letter-spacing:.08em;text-transform:uppercase;color:#71717A}
.k-site-blog-comparisons-convex .k-bl-tile>div>b{font-family:var(--font-display);font-weight:500;font-size:clamp(14px,1.45cqi,17px);line-height:1.15;letter-spacing:-.02em;color:#171717;text-wrap:balance}
.k-site-blog-comparisons-convex .k-bl-tile>svg{flex:1 1 50%;min-width:0;height:100%}
.k-site-blog-comparisons-convex .k-bl-meta{display:flex;flex-wrap:wrap;gap:4px 18px;margin:16px 10px 0;font-family:var(--font-body);font-size:13px;color:#71717A}
.k-site-blog-comparisons-convex .k-bl-meta>span:first-child{text-transform:uppercase;letter-spacing:.02em}
.k-site-blog-comparisons-convex .k-bl-t{margin:12px 10px 0;font-family:var(--font-display);font-weight:400;font-size:17px;line-height:1.35;letter-spacing:-.01em;color:#171717;text-wrap:pretty}
.k-site-blog-comparisons-convex .k-bl-empty{display:none;margin:0;padding:40px 0;font-family:var(--font-body);font-size:16px;color:#45444A}
.k-site-blog-comparisons-convex .k-bl-empty.is-on{display:block}
@container kpage (min-width: 900px){.k-site-blog-comparisons-convex .k-bl{grid-template-columns:232px minmax(0,1fr);gap:clamp(32px,4cqi,56px)}
.k-site-blog-comparisons-convex .k-bl-side{position:sticky;top:120px;align-self:start}}
.k-site-blog-comparisons-convex .k-sol-art{display:none;position:absolute;top:50%;right:clamp(-40px,-1cqi,0px);width:min(46%,560px);height:auto;transform:translateY(-46%);pointer-events:none}
.k-site-blog-comparisons-convex .k-sol-eye{margin:0 0 18px;font-family:var(--font-display);font-size:clamp(17px,1.6cqi,20px);letter-spacing:-.01em;color:#087A58}
.k-site-blog-comparisons-convex .k-demo{display:flex;flex-direction:column;gap:8px;margin-top:14px;font-family:var(--font-mono);font-size:12px;line-height:1.5}
.k-site-blog-comparisons-convex .k-demo>span{display:flex;gap:10px;padding:8px 10px;border-radius:6px;white-space:nowrap;overflow:hidden}
.k-site-blog-comparisons-convex .k-demo>span>i{flex:none;font-style:normal;color:#8A8A92}
.k-site-blog-comparisons-convex .k-demo>.is-code{background:#0F1011;color:#E3E3EA}
.k-site-blog-comparisons-convex .k-demo>.is-run{border:1px solid rgba(0,159,104,.4);background:#F4FFFB;color:#075E45}
@container kpage (min-width: 860px){.k-site-blog-comparisons-convex .k-sol-art{display:block}}
.k-site-blog-comparisons-convex .k-hero-art{display:none;position:absolute;width:clamp(170px,18cqi,250px);height:auto;pointer-events:none}
@container kpage (min-width: 981px){.k-site-blog-comparisons-convex .k-hero-art{display:block}}
.k-site-blog-comparisons-convex .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-blog-comparisons-convex .k-soc:hover{opacity:1}
.k-site-blog-comparisons-convex .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-blog-comparisons-convex a{color:#EC1F52}
.k-site-blog-comparisons-convex a:hover{color:#D31346}
.k-site-blog-comparisons-convex .k-page{container-type:inline-size;container-name:kpage}
.k-site-blog-comparisons-convex .k-page a:focus-visible,.k-site-blog-comparisons-convex .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-blog-comparisons-convex .k-btn{transition:filter .15s ease}
.k-site-blog-comparisons-convex .k-btn:hover{filter:brightness(1.12)}
.k-site-blog-comparisons-convex .k-link:hover,.k-site-blog-comparisons-convex .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-blog-comparisons-convex .k-card{transition:box-shadow .15s ease}
.k-site-blog-comparisons-convex .k-ai{transition:background-color .15s ease}
.k-site-blog-comparisons-convex .k-ai:hover{background:#F3F3F4 !important}
.k-site-blog-comparisons-convex .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-blog-comparisons-convex .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-blog-comparisons-convex .k-ai-tab:hover{background:#F9F9F9}
.k-site-blog-comparisons-convex .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-blog-comparisons-convex .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-blog-comparisons-convex .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-blog-comparisons-convex .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-blog-comparisons-convex .k-page section[id]{scroll-margin-top:120px}
.k-site-blog-comparisons-convex .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-blog-comparisons-convex .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-blog-comparisons-convex .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-blog-comparisons-convex .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-blog-comparisons-convex .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-blog-comparisons-convex .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-blog-comparisons-convex .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-blog-comparisons-convex .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-blog-comparisons-convex .k-logo{display:block}
.k-site-blog-comparisons-convex .k-logo-light{display:none}
.k-site-blog-comparisons-convex .k-logo-dark{display:block}
.k-site-blog-comparisons-convex .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-blog-comparisons-convex .k-nav-link,.k-site-blog-comparisons-convex .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-blog-comparisons-convex .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-blog-comparisons-convex .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-blog-comparisons-convex .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-blog-comparisons-convex .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-blog-comparisons-convex .k-menu.is-open{display:flex}
.k-site-blog-comparisons-convex .k-menu-links{display:flex;flex-direction:column}
.k-site-blog-comparisons-convex .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-blog-comparisons-convex .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-blog-comparisons-convex .k-dd-chev{transition:transform .15s ease}
.k-site-blog-comparisons-convex .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-blog-comparisons-convex .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-blog-comparisons-convex .k-dd.is-open .k-dd-panel{display:flex}
.k-site-blog-comparisons-convex .k-mega-col{display:flex;flex-direction:column}
.k-site-blog-comparisons-convex .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-blog-comparisons-convex .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-blog-comparisons-convex .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-blog-comparisons-convex .k-mega-feat{display:none}
.k-site-blog-comparisons-convex .k-mega-img{height:170px;border-radius:14px}
.k-site-blog-comparisons-convex .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-blog-comparisons-convex .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-blog-comparisons-convex .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-blog-comparisons-convex .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-blog-comparisons-convex .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-blog-comparisons-convex .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-blog-comparisons-convex .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-blog-comparisons-convex .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-blog-comparisons-convex .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-blog-comparisons-convex .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-blog-comparisons-convex .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-blog-comparisons-convex .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-blog-comparisons-convex .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-blog-comparisons-convex .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-blog-comparisons-convex .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-blog-comparisons-convex .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-blog-comparisons-convex .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-blog-comparisons-convex .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-blog-comparisons-convex .k-acc-ico{flex:none;color:#28FEB4}
.k-site-blog-comparisons-convex .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-blog-comparisons-convex .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-blog-comparisons-convex .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-blog-comparisons-convex .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-blog-comparisons-convex .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-blog-comparisons-convex .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-blog-comparisons-convex .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-blog-comparisons-convex .k-mint{color:#28FEB4}
.k-site-blog-comparisons-convex .k-red{color:#F84C77}
.k-site-blog-comparisons-convex .k-dim{color:#8A8A92}
.k-site-blog-comparisons-convex .k-white{color:#ffffff}
.k-site-blog-comparisons-convex .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-blog-comparisons-convex .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-blog-comparisons-convex .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-blog-comparisons-convex .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-blog-comparisons-convex .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-blog-comparisons-convex .k-in{padding-left:2ch}
.k-site-blog-comparisons-convex .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-blog-comparisons-convex .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-blog-comparisons-convex .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-blog-comparisons-convex .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-blog-comparisons-convex .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-blog-comparisons-convex .k-row:last-child{border-bottom:0}
.k-site-blog-comparisons-convex .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-blog-comparisons-convex .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-blog-comparisons-convex .k-job{display:flex;align-items:center;gap:12px}
.k-site-blog-comparisons-convex .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-blog-comparisons-convex .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-blog-comparisons-convex .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-blog-comparisons-convex .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-blog-comparisons-convex .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-blog-comparisons-convex .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-blog-comparisons-convex .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-blog-comparisons-convex .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-blog-comparisons-convex .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-blog-comparisons-convex .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-blog-comparisons-convex .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-blog-comparisons-convex .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-blog-comparisons-convex .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-blog-comparisons-convex .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-blog-comparisons-convex .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-blog-comparisons-convex .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-blog-comparisons-convex .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-blog-comparisons-convex .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-blog-comparisons-convex .k-trace{position:relative}
.k-site-blog-comparisons-convex .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-blog-comparisons-convex .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-blog-comparisons-convex .k-trace>div{position:relative;z-index:1}
.k-site-blog-comparisons-convex .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-blog-comparisons-convex .k-trace::before,.k-site-blog-comparisons-convex .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-blog-comparisons-convex .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-blog-comparisons-convex .k-ping.is-red{border-color:#EC1F52}
.k-site-blog-comparisons-convex .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-blog-comparisons-convex .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-blog-comparisons-convex .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-blog-comparisons-convex .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-blog-comparisons-convex .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-blog-comparisons-convex .k-code>div,.k-site-blog-comparisons-convex .k-job,.k-site-blog-comparisons-convex .k-span,.k-site-blog-comparisons-convex .k-stat,.k-site-blog-comparisons-convex .k-table,.k-site-blog-comparisons-convex .k-ent{animation:k-rise .5s ease both}
.k-site-blog-comparisons-convex .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-blog-comparisons-convex .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-blog-comparisons-convex .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-blog-comparisons-convex .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-blog-comparisons-convex .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-blog-comparisons-convex .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-blog-comparisons-convex .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-blog-comparisons-convex .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-blog-comparisons-convex .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-blog-comparisons-convex .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-blog-comparisons-convex .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-blog-comparisons-convex .k-job:nth-child(1){animation-delay:0ms}
.k-site-blog-comparisons-convex .k-job:nth-child(2){animation-delay:90ms}
.k-site-blog-comparisons-convex .k-job:nth-child(3){animation-delay:180ms}
.k-site-blog-comparisons-convex .k-job:nth-child(4){animation-delay:270ms}
.k-site-blog-comparisons-convex .k-job:nth-child(5){animation-delay:360ms}
.k-site-blog-comparisons-convex .k-span:nth-child(1){animation-delay:0ms}
.k-site-blog-comparisons-convex .k-span:nth-child(2){animation-delay:90ms}
.k-site-blog-comparisons-convex .k-span:nth-child(3){animation-delay:180ms}
.k-site-blog-comparisons-convex .k-span:nth-child(4){animation-delay:270ms}
.k-site-blog-comparisons-convex .k-span:nth-child(5){animation-delay:360ms}
.k-site-blog-comparisons-convex .k-stat:nth-child(2){animation-delay:100ms}
.k-site-blog-comparisons-convex .k-table{animation-delay:200ms}
.k-site-blog-comparisons-convex .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-blog-comparisons-convex .k-ent:not(.is-on){animation-delay:250ms}
.k-site-blog-comparisons-convex .k-join{animation:k-flow .9s linear infinite}
.k-site-blog-comparisons-convex .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-blog-comparisons-convex .k-live::before,.k-site-blog-comparisons-convex .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-blog-comparisons-convex .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-blog-comparisons-convex .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-blog-comparisons-convex .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-blog-comparisons-convex .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-blog-comparisons-convex .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-blog-comparisons-convex .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-blog-comparisons-convex .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-blog-comparisons-convex .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-blog-comparisons-convex .k-toggle{display:none}
.k-site-blog-comparisons-convex .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-blog-comparisons-convex .k-menu,.k-site-blog-comparisons-convex .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-blog-comparisons-convex .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-blog-comparisons-convex .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-blog-comparisons-convex .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-blog-comparisons-convex .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-blog-comparisons-convex .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-blog-comparisons-convex .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-blog-comparisons-convex .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-blog-comparisons-convex .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-blog-comparisons-convex .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-blog-comparisons-convex .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-blog-comparisons-convex .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-blog-comparisons-convex .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-blog-comparisons-convex .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-blog-comparisons-convex .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-blog-comparisons-convex .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-blog-comparisons-convex .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-blog-comparisons-convex .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-blog-comparisons-convex .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-blog-comparisons-convex .k-menu-links .k-mega-over{display:none}}
.k-site-blog-comparisons-convex .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-blog-comparisons-convex .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-blog-comparisons-convex .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-blog-comparisons-convex .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-blog-comparisons-convex .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-blog-comparisons-convex .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-blog-comparisons-convex .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-blog-comparisons-convex .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-blog-comparisons-convex .k-ft-bar b{font-weight:600;color:#171717}
.k-site-blog-comparisons-convex .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-blog-comparisons-convex .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-blog-comparisons-convex .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-blog-comparisons-convex .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-blog-comparisons-convex .k-ft-r:first-child{border-top:0}
.k-site-blog-comparisons-convex .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-blog-comparisons-convex .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-blog-comparisons-convex .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-blog-comparisons-convex .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-blog-comparisons-convex .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-blog-comparisons-convex .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-blog-comparisons-convex .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-blog-comparisons-convex .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-blog-comparisons-convex .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-blog-comparisons-convex .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-blog-comparisons-convex .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-blog-comparisons-convex .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-blog-comparisons-convex .k-ft-mut{color:#71717A}
.k-site-blog-comparisons-convex .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-blog-comparisons-convex .k-ft-ic.is-ok{background:#009F68}
.k-site-blog-comparisons-convex .k-ft-ic.is-bad{background:#EC1F52}
.k-site-blog-comparisons-convex .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-blog-comparisons-convex .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-blog-comparisons-convex .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-blog-comparisons-convex .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-blog-comparisons-convex .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-blog-comparisons-convex .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-blog-comparisons-convex .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-blog-comparisons-convex .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-blog-comparisons-convex .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-blog-comparisons-convex .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-blog-comparisons-convex .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-blog-comparisons-convex .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-blog-comparisons-convex .k-ft-pop{display:block}}
.k-site-blog-comparisons-convex .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-blog-comparisons-convex .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-blog-comparisons-convex .k-faq>summary::-webkit-details-marker{display:none}
.k-site-blog-comparisons-convex .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-blog-comparisons-convex .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-blog-comparisons-convex .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-blog-comparisons-convex .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-blog-comparisons-convex .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-blog-comparisons-convex .k-pm-side{display:flex}
.k-site-blog-comparisons-convex .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-blog-comparisons-convex .k-acc-item{flex:0 0 94px}
.k-site-blog-comparisons-convex .k-acc-item.is-open{flex:1 1 0}
.k-site-blog-comparisons-convex .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-blog-comparisons-convex .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-blog-comparisons-convex .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-blog-comparisons-convex .k-acc-body{flex:1;padding:32px}
.k-site-blog-comparisons-convex .k-acc-media{flex:1;min-height:300px}
.k-site-blog-comparisons-convex .k-acc-top{flex-direction:column}
.k-site-blog-comparisons-convex .k-side{display:flex}
.k-site-blog-comparisons-convex .k-join{display:block}
.k-site-blog-comparisons-convex .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-blog-comparisons-convex .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-blog-comparisons-convex .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-blog-comparisons-convex .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-blog-comparisons-convex .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-blog-comparisons-convex .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-blog-comparisons-convex .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-blog-comparisons-convex .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-blog-comparisons-convex .k-ck-sw.is-on{background:#171717}
.k-site-blog-comparisons-convex .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-blog-comparisons-convex .k-ck-sw:focus-visible,.k-site-blog-comparisons-convex .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-blog-comparisons-convex .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-blog-comparisons-convex .k-ck-btn:hover{background:#F4F4F6}
.k-site-blog-comparisons-convex .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-blog-comparisons-convex .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-blog-comparisons-convex .k-ck,.k-site-blog-comparisons-convex .k-ck-sw,.k-site-blog-comparisons-convex .k-ck-sw::after{animation:none;transition:none}}
</style>
