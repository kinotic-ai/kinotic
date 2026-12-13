<script setup lang="ts">
// Ported from the "Homepage - D" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Kinotic — Your AI builds it. Kinotic runs it.', description: 'The application platform underneath what you build with AI: data, services, sign-in, deployment and observability in one model. Try Kinotic Cloud free.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-home">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteVideoModal />
<SiteNav />

<div style="overflow: hidden; background-color: #08090A; background-image: linear-gradient(rgba(255,255,255,0.04) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,0.04) 1px, transparent 1px), radial-gradient(ellipse 40% 28% at 32% 100%, rgba(40,254,180,0.25) 0%, transparent 100%), radial-gradient(ellipse 44% 28% at 66% 100%, rgba(236,31,82,0.5) 0%, transparent 100%); background-size: 72px 72px, 72px 72px, 100% 100%, 100% 100%; background-position: 28px 24px, 28px 24px, 0 0, 0 0">
<section id="home" style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: calc(clamp(48px, 9cqi, 116px) + clamp(16px, 3.4cqi, 44px) + 44px); padding-bottom: clamp(56px, 7.8cqi, 100px); isolation: isolate">
<div style="text-align: center">

<h1 style="margin: 0 auto; max-width: 900px; font-family: var(--font-display); font-weight: 600; font-size: clamp(40px, 5.6cqi, 76px); line-height: 1.02; letter-spacing: -0.03em; color: #ffffff">Your AI builds it. <span class="k-serif" style="display: block">Kinotic runs it.</span></h1>
<p style="margin: 24px auto 0; max-width: 560px; font-family: var(--font-display); font-weight: 400; font-size: clamp(17px, 1.7cqi, 21px); line-height: 1.4; letter-spacing: -0.01em; color: #BDC1C9; text-wrap: balance">A fully managed application platform for the software you’re building with AI.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: center; gap: 12px 24px; margin-top: 34px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 48px; padding: 0 26px; border-radius: var(--radius-sm); background: var(--brand-green); font-family: var(--font-mono); font-weight: 500; font-size: 14px; color: #171717; text-decoration: none">Start the free beta <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<button type="button" class="k-link" aria-haspopup="dialog" @click="ui.openVid" style="display: inline-flex; align-items: center; gap: 8px; min-height: 48px; font-family: var(--font-body); font-weight: 500; font-size: 15px; color: #ffffff; text-decoration: none; padding: 0; border: 0; background: transparent; cursor: pointer"><svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true"><circle cx="10" cy="10" r="9" fill="#ffffff"></circle><path d="M8.2 6.4v7.2l5.6-3.6z" fill="#08090A"></path></svg>See How It Works</button>
</div>
<div style="box-sizing: border-box; max-width: 900px; margin: clamp(40px, 5cqi, 60px) auto 0; padding: 5px; border: 2px solid transparent; border-radius: 28px; background: linear-gradient(#0B0C0D, #0B0C0D) padding-box, linear-gradient(100deg, #28FEB4 0%, #101E19 10%, #5B5B5B 50%, #2C181D 86%, #EC1F52 100%) border-box; box-shadow: 0 28px 70px rgba(0,0,0,0.5)"><div aria-hidden="true" class="k-br k-brd k-grain" style="position: relative; isolation: isolate; box-sizing: border-box; display: flex; border-radius: 22px; overflow: hidden; text-align: center; background: radial-gradient(ellipse 34% 72% at 100% 100%, rgba(40,254,180,0.3) 0%, transparent 100%), radial-gradient(ellipse 30% 62% at 80% 110%, rgba(236,31,82,0.3) 0%, transparent 100%), #08090A"><div style="flex: 1 1 0; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; min-height: 320px"><div style="flex: 1 1 auto; align-self: stretch; box-sizing: border-box; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 22px; padding: 36px clamp(56px, 8cqi, 88px) 36px clamp(12px, 2cqi, 28px)"><div class="k-br-build" style="display: inline-flex; align-items: center; gap: 8px; padding: 6px 14px 6px 12px; border-radius: 999px; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.1em; text-transform: uppercase; border: 1px solid rgba(40,254,180,0.45); background: rgba(40,254,180,0.12); color: #28FEB4"><span style="width: 6px; height: 6px; border-radius: 50%; background: currentColor"></span>Build</div><div style="position: relative; z-index: 1; display: flex; align-items: center; justify-content: center; gap: 12px"><span class="k-br-tile k-br-t1" style="flex: none; display: flex; align-items: center; justify-content: center; width: 68px; height: 68px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 18px; box-shadow: 0 8px 20px rgba(0,0,0,0.35); overflow: hidden; background: #ffffff"><img src="/images/site/logo-claude.svg" alt="" style="flex: none; width: 36px; height: 36px" decoding="async"></span><span class="k-br-tile k-br-t2" style="flex: none; display: flex; align-items: center; justify-content: center; width: 68px; height: 68px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 18px; box-shadow: 0 8px 20px rgba(0,0,0,0.35); overflow: hidden; background: #ffffff"><img src="/images/site/logo-openai.png" alt="" style="flex: none; width: 46px; height: 46px" decoding="async"></span><span class="k-br-tile k-br-t3" style="flex: none; display: flex; align-items: center; justify-content: center; width: 68px; height: 68px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 18px; box-shadow: 0 8px 20px rgba(0,0,0,0.35); overflow: hidden; background: #ffffff"><img src="/images/site/logo-grok.png" alt="" style="flex: none; width: 36px; height: 36px" decoding="async"></span></div></div><div style="align-self: stretch; box-sizing: border-box; border-top: 1px solid rgba(255,255,255,0.1); padding: 18px clamp(56px, 8cqi, 88px) 18px clamp(12px, 2cqi, 28px); text-align: center; font-family: var(--font-display); font-size: 17px; line-height: 22px; letter-spacing: -0.01em; color: #BDC1C9">Your AI coding tool</div></div><div style="flex: 1 1 0; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; min-height: 320px; border-left: 1px solid rgba(255,255,255,0.1)"><div style="flex: 1 1 auto; align-self: stretch; box-sizing: border-box; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 22px; padding: 36px clamp(12px, 2cqi, 28px) 36px clamp(56px, 8cqi, 88px)"><div class="k-br-run" style="display: inline-flex; align-items: center; gap: 8px; padding: 6px 14px 6px 12px; border-radius: 999px; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.1em; text-transform: uppercase; border: 1px solid rgba(40,254,180,0.45); background: rgba(40,254,180,0.12); color: #28FEB4"><span style="width: 6px; height: 6px; border-radius: 50%; background: currentColor"></span>Run</div><div style="position: relative; z-index: 1; top: -6px; display: flex; align-items: center; justify-content: center; height: 68px"><img class="k-br-logo" src="/images/site/kinotic-logo-white.svg" alt="" style="display: block; width: 251px; max-width: 100%; height: auto; aspect-ratio: 1074 / 188" decoding="async"></div></div><div style="align-self: stretch; box-sizing: border-box; border-top: 1px solid rgba(255,255,255,0.1); padding: 18px clamp(12px, 2cqi, 28px) 18px clamp(56px, 8cqi, 88px); text-align: center; font-family: var(--font-display); font-size: 17px; line-height: 22px; letter-spacing: -0.01em; color: #BDC1C9">The platform underneath</div></div><span style="position: absolute; left: 30%; width: 20%; top: 151px; height: 0; border-top: 1px dashed rgba(255,255,255,0.3)"></span><span style="position: absolute; left: 50%; width: 13%; top: 151px; height: 0; border-top: 1px dashed rgba(255,255,255,0.3)"></span><span class="k-br-dot" style="position: absolute; left: 30%; top: 151.5px; width: 8px; height: 8px; margin: -4px 0 0 -4px; border-radius: 50%; background: #28FEB4; opacity: 0"></span><div class="k-br-app" style="position: absolute; left: 50%; top: 151px; z-index: 2; transform: translate(-50%, -50%); box-sizing: border-box; display: flex; flex-direction: column; width: 140px; border: 1px solid #E3E3EA; border-radius: 16px; overflow: hidden; background: #ffffff; box-shadow: 0 0 0 6px rgba(40,254,180,0.28), 0 18px 40px rgba(0,0,0,0.55)"><span style="position: relative; display: flex; align-items: center; justify-content: center; height: 24px; border-bottom: 1px solid #ECECF1; background: #F9F9F9"><span style="position: absolute; left: 9px; top: 50%; transform: translateY(-50%); display: flex; gap: 3px"><span style="width: 5px; height: 5px; border-radius: 50%; background: #D5D5DD"></span><span style="width: 5px; height: 5px; border-radius: 50%; background: #D5D5DD"></span><span style="width: 5px; height: 5px; border-radius: 50%; background: #D5D5DD"></span></span><span style="font-family: var(--font-display); font-weight: 500; font-size: 11px; line-height: 1; color: #171717">Your app</span></span><span style="display: flex; height: 94px"><span style="flex: none; box-sizing: border-box; display: flex; flex-direction: column; gap: 6px; width: 34px; padding: 9px 7px; border-right: 1px solid #ECECF1; background: #FBFBFB"><span style="display: block; width: 10px; height: 10px; border-radius: 3px; background: #171717"></span><span style="display: block; width: 100%; height: 4px; border-radius: 2px; background: #087A58"></span><span style="display: block; width: 80%; height: 4px; border-radius: 2px; background: #DCDCE3"></span><span style="display: block; width: 100%; height: 4px; border-radius: 2px; background: #DCDCE3"></span><span style="display: block; width: 60%; height: 4px; border-radius: 2px; background: #DCDCE3"></span></span><span style="flex: 1 1 0; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; gap: 6px; padding: 9px 8px"><span style="display: flex; align-items: center; justify-content: space-between"><span style="display: block; width: 34px; height: 5px; border-radius: 2px; background: #171717"></span><span style="display: block; width: 16px; height: 8px; border-radius: 4px; background: #28FEB4"></span></span><span style="flex: none; display: block; height: 4px; border-radius: 2px; background: #ECECF1; overflow: hidden"><span class="k-br-fill" style="display: block; width: 62%; height: 100%; background: #009F68"></span></span><span style="display: flex; align-items: center; gap: 6px; padding: 5px 6px; border: 1px solid #ECECF1; border-radius: 6px; background: #ffffff"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 10px; height: 10px; border-radius: 50%; background: #009F68"><svg viewBox="0 0 24 24" width="7" height="7" fill="none" stroke="#ffffff" stroke-width="4" stroke-linecap="round" stroke-linejoin="round" style="display: block"><path d="M20 6 9 17l-5-5"></path></svg></span><span style="display: block; width: 46px; height: 4px; border-radius: 2px; background: #C9C9D2"></span></span><span style="display: flex; align-items: center; gap: 6px; padding: 5px 6px; border: 1px solid #ECECF1; border-radius: 6px; background: #ffffff"><span style="flex: none; box-sizing: border-box; width: 10px; height: 10px; border-radius: 50%; border: 1.5px solid #C9C9D2"></span><span style="display: block; width: 34px; height: 4px; border-radius: 2px; background: #C9C9D2"></span></span></span></span></div></div></div>
</div>
</section>
</div>

<main>
<section style="background: #F9F9F9">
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

<section id="platform" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance">One application model. <span class="k-serif">A connected foundation.</span></h2>
<p style="margin: 20px 0 0; max-width: 960px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A">Define data. Publish services. Configure identities. Follow deployments. Inspect supported telemetry and dependencies.</p>
<div style="display: flex; flex-direction: column; gap: 24px; margin-top: clamp(32px, 4.4cqi, 56px)">
<div style="display: flex; flex-wrap: wrap; gap: 24px">
<NuxtLink class="k-card k-grain" to="/getting-started/introduction" style="flex: 1.34 1 460px; min-width: 0; min-height: 320px; box-sizing: border-box; padding: 32px; display: flex; flex-wrap: wrap; align-items: flex-end; justify-content: space-between; gap: 28px 32px; border: 1px solid #EEEEF6; border-radius: var(--radius-xl); background: radial-gradient(ellipse 60% 55% at 12% 0%, #1FCB94 0%, transparent 100%), radial-gradient(ellipse 45% 50% at 100% 100%, #1FCB94 0%, transparent 100%), #0C0D0F; text-decoration: none">
<div style="position: relative; z-index: 1; flex: 1 1 180px; min-width: 0; display: flex; flex-direction: column; gap: 8px">
<span style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.08em; color: #E3E3EA">01</span>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 28px; line-height: 1.15; letter-spacing: -0.01em; color: #ffffff">Data</h3>
<p style="margin: 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #ffffff">Define data</p>
</div>
<div aria-hidden="true" style="position: absolute; top: 50%; transform: translateY(-50%); left: max(150px, calc(100% - 290px)); width: 520px; box-sizing: border-box; border: 8px solid rgba(40,254,180,0.28); border-radius: 20px; background: rgba(8,9,10,0.9); background-clip: padding-box; box-shadow: 0 24px 60px rgba(0,0,0,0.5); overflow: hidden; font-family: var(--font-mono); font-size: 15px; line-height: 1.3">
<div style="display: flex; align-items: center; gap: 10px; padding: 16px 22px; border-bottom: 1px solid #2B2A32; color: #BDC1C9"><span style="width: 8px; height: 8px; border-radius: 50%; background: #28FEB4"></span>app.booking.tool</div>
<div style="display: grid; grid-template-columns: 150px 1fr; padding: 13px 22px; border-bottom: 1px solid rgba(255,255,255,0.06); font-size: 13px; letter-spacing: 0.08em; color: #8A8A92"><span>FIELD</span><span>TYPE</span></div>
<div style="display: grid; grid-template-columns: 150px 1fr; padding: 15px 22px; border-bottom: 1px solid rgba(255,255,255,0.06); color: #E3E3EA"><span>id</span><span style="color: #28FEB4">ID!</span></div>
<div style="display: grid; grid-template-columns: 150px 1fr; padding: 15px 22px; border-bottom: 1px solid rgba(255,255,255,0.06); color: #E3E3EA"><span>name</span><span style="color: #28FEB4">String!</span></div>
<div style="display: grid; grid-template-columns: 150px 1fr; padding: 15px 22px; color: #8A8A92"><span>startsAt</span><span style="color: #8A8A92">Date!</span></div>
</div>
</NuxtLink>
<NuxtLink class="k-card" to="/getting-started/introduction" style="flex: 1 1 340px; min-width: 0; min-height: 320px; box-sizing: border-box; padding: 24px; display: flex; flex-direction: column; justify-content: flex-end; gap: 8px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #F9F9F9; text-decoration: none">
<div aria-hidden="true" style="display: flex; flex-direction: column; gap: 8px; margin-bottom: auto; padding-bottom: 24px; font-family: var(--font-mono); font-size: 12px; line-height: 1.3; color: #171717">
<div style="display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 11px 14px; border: 1px solid #E3E3EA; border-radius: var(--radius-lg); background: #ffffff"><span style="display: flex; align-items: center; gap: 10px"><span style="width: 6px; height: 6px; border-radius: 50%; background: #009F68"></span>GraphQL</span><span style="color: #087A58">published</span></div>
<div style="display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 11px 14px; border: 1px solid #E3E3EA; border-radius: var(--radius-lg); background: #ffffff"><span style="display: flex; align-items: center; gap: 10px"><span style="width: 6px; height: 6px; border-radius: 50%; background: #009F68"></span>OpenAPI</span><span style="color: #087A58">published</span></div>
<div style="display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 11px 14px; border: 1px dashed #BDC1C9; border-radius: var(--radius-lg); background: transparent"><span style="display: flex; align-items: center; gap: 10px"><span style="width: 6px; height: 6px; border-radius: 50%; background: #EC1F52"></span>MCP</span><span style="color: #6B6B73">publishing</span></div>
</div>
<span style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.08em; color: #087A58">02</span>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.2; color: #171717">Services</h3>
<p style="margin: 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A">Publish services</p>
</NuxtLink>
</div>
<div style="display: flex; flex-wrap: wrap; gap: 24px">
<NuxtLink class="k-card" to="/getting-started/introduction" style="flex: 1 1 300px; min-width: 0; min-height: 212px; box-sizing: border-box; padding: 24px; display: flex; flex-direction: column; justify-content: flex-end; gap: 8px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #F9F9F9; text-decoration: none">
<div aria-hidden="true" style="display: flex; align-items: center; margin-top: 16px; margin-bottom: auto; padding-bottom: 24px">
<span style="display: flex; align-items: center; justify-content: center; width: 48px; height: 48px; box-sizing: border-box; border: 1.5px solid #009F68; border-radius: 50%; background: #E4F6EF; color: #087A58"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8.5" r="3.5"></circle><path d="M5 20a7 7 0 0 1 14 0"></path></svg></span>
<span style="display: flex; align-items: center; justify-content: center; width: 48px; height: 48px; margin-left: -12px; box-sizing: border-box; border: 1.5px solid #171717; border-radius: 50%; background: #ffffff; color: #171717"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8.5" r="3.5"></circle><path d="M5 20a7 7 0 0 1 14 0"></path></svg></span>
<span style="display: flex; align-items: center; justify-content: center; width: 48px; height: 48px; margin-left: -12px; box-sizing: border-box; border: 1.5px dashed #8A8A92; border-radius: 50%; background: #F9F9F9; color: #6B6B73"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"><path d="M12 6v12M6 12h12"></path></svg></span>
<span style="flex: 1 1 0; height: 0; margin: 0 12px; border-top: 1.5px dashed #BDC1C9"></span>
<span style="display: flex; align-items: center; justify-content: center; width: 48px; height: 48px; border-radius: var(--radius-xl); background: #0F1011; color: #28FEB4"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="8" cy="15" r="4.5"></circle><path d="M11.2 11.8L20 3M16.5 6.5l3 3M14 9l2 2"></path></svg></span>
</div>
<span style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.08em; color: #087A58">03</span>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.2; color: #171717">Identity</h3>
<p style="margin: 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A">Configure identities</p>
</NuxtLink>
<NuxtLink class="k-card" to="/getting-started/introduction" style="flex: 1 1 300px; min-width: 0; min-height: 212px; box-sizing: border-box; padding: 24px; display: flex; flex-direction: column; justify-content: flex-end; gap: 8px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #F9F9F9; text-decoration: none">
<div aria-hidden="true" style="display: flex; flex-direction: column; gap: 10px; margin-top: 16px; margin-bottom: auto; padding-bottom: 24px">
<div style="display: flex; align-items: center; padding: 0 8px">
<span style="display: flex; align-items: center; justify-content: center; width: 28px; height: 28px; border-radius: 50%; background: #009F68; color: #ffffff"><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M3.5 8.5l3 3 6-6.5"></path></svg></span>
<span style="flex: 1 1 0; height: 2px; background: #009F68"></span>
<span style="display: flex; align-items: center; justify-content: center; width: 28px; height: 28px; border-radius: 50%; background: #009F68; color: #ffffff"><svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="M3.5 8.5l3 3 6-6.5"></path></svg></span>
<span style="flex: 1 1 0; height: 2px; background: linear-gradient(90deg, #009F68, #28FEB4)"></span>
<span style="width: 28px; height: 28px; box-sizing: border-box; border: 8px solid #0F1011; border-radius: 50%; background: #28FEB4; box-shadow: 0 0 0 5px rgba(40,254,180,0.3)"></span>
</div>
<div style="display: flex; justify-content: space-between; font-family: var(--font-mono); font-size: 11px; letter-spacing: 0.08em; text-transform: uppercase; color: #6B6B73"><span>Build</span><span>Deploy</span><span style="color: #087A58">Live</span></div>
</div>
<span style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.08em; color: #087A58">04</span>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.2; color: #171717">Deployment</h3>
<p style="margin: 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A">Follow deployments</p>
</NuxtLink>
<NuxtLink class="k-card" to="/getting-started/introduction" style="flex: 1 1 300px; min-width: 0; min-height: 212px; box-sizing: border-box; padding: 24px; display: flex; flex-direction: column; justify-content: flex-end; gap: 8px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #F9F9F9; text-decoration: none">
<div aria-hidden="true" style="margin-top: 16px; margin-bottom: auto; padding-bottom: 24px">
<svg viewBox="0 0 300 68" fill="none" style="display: block; width: 100%; height: auto"><path d="M0 12h300M0 34h300M0 56h300" stroke="#E3E3EA" stroke-width="1"></path><path d="M0 50L30 46L60 48L90 38L120 42L150 32L180 36L210 14L240 32L270 26L300 20V68H0Z" fill="#009F68" fill-opacity="0.08"></path><path d="M0 50L30 46L60 48L90 38L120 42L150 32L180 36L210 14L240 32L270 26L300 20" stroke="#009F68" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"></path><path d="M210 14V68" stroke="#EC1F52" stroke-width="1" stroke-dasharray="3 3"></path><circle cx="210" cy="14" r="8" fill="#EC1F52" fill-opacity="0.18"></circle><circle cx="210" cy="14" r="4" fill="#EC1F52"></circle></svg>
</div>
<span style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.08em; color: #087A58">05</span>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.2; color: #171717">Observability</h3>
<p style="margin: 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A">Inspect telemetry and dependencies</p>
</NuxtLink>
</div>
</div>
</div>
</section>

<section id="solutions" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance; text-align: center">Built for the way <span class="k-serif">your team works</span></h2>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 230px), 1fr)); gap: 26px; margin-top: clamp(32px, 5cqi, 64px)">
<article style="display: flex; flex-direction: column; min-width: 0; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #ffffff; overflow: hidden">
<div style="display: flex; align-items: center; justify-content: center; height: 190px; background: #CDF8E6">
<svg viewBox="0 0 480 400" fill="none" aria-hidden="true" style="display: block; box-sizing: border-box; width: 100%; height: 100%; padding: 14px 20px"><path d="M240.304 201.982L440.608 286.167L240.304 370.353L40 286.167L240.304 201.982Z" fill="#A4E2CA" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M240.304 115.639L440.608 199.824L240.304 284.009L40 199.824L240.304 115.639Z" fill="#BEF6E0" fill-opacity="0.85" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M40 113.48V116.248M40 286.168V283.4M440.608 113.48V116.248M440.608 286.168V283.4M240.304 197.666V200.433M240.304 370.353V367.585M40 123.997V129.532M40 137.28V142.815M40 150.564V156.099M40 163.848V169.382M40 177.131V182.666M40 190.415V195.95M40 203.698V209.233M40 216.982V222.517M40 230.266V235.801M40 243.549V249.084M40 256.833V262.368M40 270.117V275.652M440.608 123.997V129.532M440.608 137.28V142.815M440.608 150.564V156.099M440.608 163.848V169.382M440.608 177.131V182.666M440.608 190.415V195.95M440.608 203.698V209.233M440.608 216.982V222.517M440.608 230.266V235.801M440.608 243.549V249.084M440.608 256.833V262.368M440.608 270.117V275.652M240.304 208.182V213.717M240.304 221.465V227M240.304 234.749V240.284M240.304 248.033V253.567M240.304 261.316V266.851M240.304 274.6V280.135M240.304 287.884V293.418M240.304 301.167V306.702M240.304 314.451V319.986M240.304 327.734V333.269M240.304 341.018V346.553M240.304 354.302V359.837" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M240.305 29L240.305 30.65M240.305 73L240.305 71.35M240.305 36.15L240.305 39.45M240.305 44.95L240.305 48.25M240.305 53.75L240.305 57.05M240.305 62.55L240.305 65.85" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M240.304 29.2949L440.608 113.48L240.304 197.665L40 113.48L240.304 29.2949Z" fill="#D9F9EC" fill-opacity="0.8" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M286 135.089L241 154.186V102.283L286 83.186V135.089Z" fill="#CDF8E6"></path><path d="M195 135.089V83.186L240 102.283V154.186L195 135.089Z" fill="#A4E2CA"></path><path d="M195.305 86.0225L195.305 135.07L240.305 153.858L285.305 135.07V86.0225L240.305 104.81L195.305 86.0225Z" stroke-width="1.625" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M240.844 104.379L240.844 153.5" stroke-width="1.625" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M240.305 67.2354L285.305 86.0228L240.305 104.81L195.305 86.0228L240.305 67.2354Z" fill="white" stroke-width="1.625" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path></svg>
</div>
<div style="display: flex; flex-direction: column; flex-grow: 1; padding: 32px 24px 20px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Builders</h3>
<p style="margin: 12px 0 8px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A">Start with a useful idea and a supported application workflow.</p>
<NuxtLink class="k-link" to="/solutions/builders" style="margin-top: auto; display: inline-flex; align-items: center; gap: 8px; min-height: 44px; font-family: var(--font-mono); font-size: 13px; color: var(--brand-red); text-decoration: none">Learn more<span class="k-sr-only"> about Builders</span> <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
<article style="display: flex; flex-direction: column; min-width: 0; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #ffffff; overflow: hidden">
<div style="display: flex; align-items: center; justify-content: center; height: 190px; background: #CDF8E6">
<svg viewBox="0 0 484 303" fill="none" aria-hidden="true" style="display: block; box-sizing: border-box; width: 100%; height: 100%; padding: 14px 20px"><path d="M241.534 72.8735L459.068 165.672L241.534 258.47L24 165.672L241.534 72.8735Z" fill="#D9F9EC" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M459.069 189.411L241.535 282.209V258.47L459.069 165.672V189.411Z" fill="#BEF6E0" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M24 189.411V165.672L241.534 258.47V282.209L24 189.411Z" fill="#A4E2CA" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M239.139 105.887L241.535 104.854L243.931 105.886M232.431 108.779L227.639 110.845M220.931 113.737L216.139 115.803M209.431 118.696L204.639 120.762M197.931 123.654L193.139 125.72M186.431 128.612L181.639 130.678M174.931 133.571L170.139 135.637M163.431 138.529L158.639 140.595M151.931 143.487L147.139 145.553M140.431 148.446L135.639 150.512M128.931 153.404L124.139 155.47M117.431 158.362L112.639 160.428M105.931 163.321L103.535 164.354L105.931 165.387M112.639 168.279L117.431 170.345M124.139 173.237L128.931 175.303M135.639 178.196L140.431 180.262M147.139 183.154L151.931 185.22M158.639 188.112L163.431 190.178M170.139 193.071L174.931 195.137M181.639 198.029L186.431 200.095M193.139 202.987L197.931 205.053M204.639 207.946L209.431 210.012M216.139 212.904L220.931 214.97M227.639 217.862L232.431 219.928M239.139 222.821L241.535 223.854L243.931 222.821M250.639 219.928L255.431 217.862M262.139 214.97L266.931 212.904M273.639 210.012L278.431 207.946M285.139 205.053L289.931 202.987M296.639 200.095L301.431 198.029M308.139 195.137L312.931 193.071M319.639 190.178L324.431 188.112M331.139 185.22L335.931 183.154M342.639 180.261L347.431 178.196M354.139 175.303L358.931 173.237M365.639 170.345L370.431 168.279M377.139 165.386L379.535 164.354L377.139 163.321M370.431 160.428L365.639 158.362M358.931 155.47L354.139 153.404M347.431 150.512L342.639 148.446M335.931 145.553L331.139 143.487M324.431 140.595L319.639 138.529M312.931 135.637L308.139 133.571M301.431 130.678L296.639 128.612M289.931 125.72L285.139 123.654M278.431 120.761L273.639 118.696M266.931 115.803L262.139 113.737M255.431 110.845L250.639 108.779" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M280.538 166.672L241.77 182.858V52.3713L280.538 36.1855V166.672Z" fill="#CDF8E6"></path><path d="M203 166.672V36.1855L241.768 52.3713V182.858L203 166.672Z" fill="#A4E2CA"></path><path d="M202.766 36.1855V165.672L241.534 181.858L280.303 165.672V36.1855L241.534 52.3713L202.766 36.1855Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M241.535 52.3716V181.858" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M241.534 20L280.303 36.1858L241.534 52.3716L202.766 36.1858L241.534 20Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M382.538 165.672L343.77 181.858V92.3713L382.538 76.1855V165.672Z" fill="#CDF8E6"></path><path d="M305 165.672V76.1855L343.768 92.3713V181.858L305 165.672Z" fill="#A4E2CA"></path><path d="M305 76.1855V165.672L343.768 181.858L382.537 165.672V76.1855L343.768 92.3713L305 76.1855Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M344 92L344 182" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M343.768 60L382.537 76.1858L343.768 92.3716L305 76.1858L343.768 60Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M139.227 181.569V182.962M139.227 203.853V202.461M241.532 181.858V183.381M241.532 246.853V245.33M343.838 182.937V184.369M343.838 205.853V204.421M139.227 187.605V190.39M139.227 195.033V197.818M241.532 188.459V191.506M241.532 196.583V199.63M241.532 204.708V207.754M241.532 212.832V215.879M241.532 220.957V224.003M241.532 229.081V232.128M241.532 237.206V240.252M343.838 189.143V192.008M343.838 196.782V199.647" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M177.538 165.672L138.77 181.858V118.371L177.538 102.186V165.672Z" fill="#CDF8E6"></path><path d="M100 165.672V102.186L138.768 118.371V181.858L100 165.672Z" fill="#A4E2CA"></path><path d="M100 102.186V165.672L138.768 181.858L177.537 165.672V102.186L138.768 118.371L100 102.186Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M139 118L139 181.5" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M138.768 86L177.537 102.186L138.768 118.372L100 102.186L138.768 86Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path></svg>
</div>
<div style="display: flex; flex-direction: column; flex-grow: 1; padding: 32px 24px 20px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Agencies</h3>
<p style="margin: 12px 0 8px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A">Build client applications on a delivery model your team understands.</p>
<NuxtLink class="k-link" to="/solutions/agencies" style="margin-top: auto; display: inline-flex; align-items: center; gap: 8px; min-height: 44px; font-family: var(--font-mono); font-size: 13px; color: var(--brand-red); text-decoration: none">Learn more<span class="k-sr-only"> about Agencies</span> <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
<article style="display: flex; flex-direction: column; min-width: 0; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #ffffff; overflow: hidden">
<div style="display: flex; align-items: center; justify-content: center; height: 190px; background: #CDF8E6">
<svg viewBox="0 0 496 410" fill="none" aria-hidden="true" style="display: block; box-sizing: border-box; width: 100%; height: 100%; padding: 14px 20px"><path d="M247.534 178L465.068 270.798L247.534 363.597L30 270.798L247.534 178Z" fill="#D9F9EC" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M465.069 294.538L247.535 387.336V363.597L465.069 270.799V294.538Z" fill="#BEF6E0" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M30 294.538V270.799L247.534 363.597V387.336L30 294.538Z" fill="#A4E2CA" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M245.139 211.012L247.535 209.979L249.931 211.012M238.431 213.905L233.639 215.971M226.931 218.863L222.139 220.929M215.431 223.822L210.639 225.887M203.931 228.78L199.139 230.846M192.431 233.738L187.639 235.804M180.931 238.697L176.139 240.762M169.431 243.655L164.639 245.721M157.931 248.613L153.139 250.679M146.431 253.572L141.639 255.637M134.931 258.53L130.139 260.596M123.431 263.488L118.639 265.554M111.931 268.447L109.535 269.479L111.931 270.512M118.639 273.405L123.431 275.471M130.139 278.363L134.931 280.429M141.639 283.322L146.431 285.387M153.139 288.28L157.931 290.346M164.639 293.238L169.431 295.304M176.139 298.197L180.931 300.262M187.639 303.155L192.431 305.221M199.139 308.113L203.931 310.179M210.639 313.072L215.431 315.137M222.139 318.03L226.931 320.096M233.639 322.988L238.431 325.054M245.139 327.947L247.535 328.979L249.931 327.947M256.639 325.054L261.431 322.988M268.139 320.096L272.931 318.03M279.639 315.137L284.431 313.072M291.139 310.179L295.931 308.113M302.639 305.221L307.431 303.155M314.139 300.262L318.931 298.197M325.639 295.304L330.431 293.238M337.139 290.346L341.931 288.28M348.639 285.387L353.431 283.321M360.139 280.429L364.931 278.363M371.639 275.471L376.431 273.405M383.139 270.512L385.535 269.479L383.139 268.447M376.431 265.554L371.639 263.488M364.931 260.596L360.139 258.53M353.431 255.637L348.639 253.572M341.931 250.679L337.139 248.613M330.431 245.721L325.639 243.655M318.931 240.762L314.139 238.697M307.431 235.804L302.639 233.738M295.931 230.846L291.139 228.78M284.431 225.887L279.639 223.821M272.931 220.929L268.139 218.863M261.431 215.971L256.639 213.905" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M144.695 230.219V286.273" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M286 269.738L247 286.186V159.633L286 143.186V269.738Z" fill="#CDF8E6"></path><path d="M208 269.764V143.186L247 159.607V286.186L208 269.764Z" fill="#A4E2CA"></path><path d="M208.23 142.904V270.104L246.999 286.273L285.767 270.104V142.904L246.999 159.074L208.23 142.904Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.75"></path><path d="M247 159.074V286.273" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.75"></path><path d="M246.999 126.735L285.767 142.904L246.999 159.074L208.23 142.904L246.999 126.735Z" fill="#E9FDF5" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.75"></path><path d="M389 269.738L350 286.186V81.6331L389 65.1855V269.738Z" fill="#CDF8E6"></path><path d="M311 269.764V65.1855L350 81.6073V286.186L311 269.764Z" fill="#A4E2CA"></path><path d="M310.539 65.291V270.104L349.308 286.273L388.076 270.104V65.291L349.308 81.4604L310.539 65.291Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M349.309 81.4604V286.273" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M349.308 49.1216L388.076 65.291L349.308 81.4604L310.539 65.291L349.308 49.1216Z" fill="#E9FDF5" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M183 270.048L144 286.186V229.323L183 213.186V270.048Z" fill="#CDF8E6"></path><path d="M106 270.077V213.186L144 229.294V286.186L106 270.077Z" fill="#A4E2CA"></path><path d="M106 213.121L106 270.223L144.5 285.992L183 270.223V213.121L144.5 228.89L106 213.121Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M144.5 228.89V285.5" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M144.5 197.352L183 213.121L144.5 228.89L106 213.121L144.5 197.352Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M142 213.5C142 213.5 142.007 212.937 142.038 211.889M346.5 62C346.5 62 346.402 61.4348 346.155 60.4372M142.345 205.199C142.406 204.177 142.477 203.073 142.561 201.896M143.108 195.259C143.208 194.187 143.318 193.079 143.437 191.94M144.204 185.313C144.341 184.235 144.487 183.139 144.642 182.025M145.637 175.437C145.814 174.35 146.001 173.252 146.196 172.146M147.441 165.615C147.663 164.532 147.894 163.444 148.134 162.353M149.666 155.876C149.939 154.802 150.222 153.728 150.514 152.654M152.384 146.264C152.717 145.204 153.061 144.148 153.416 143.098M155.692 136.84C156.099 135.802 156.517 134.774 156.948 133.756M159.724 127.705C160.222 126.705 160.733 125.719 161.26 124.749M164.657 119.034C165.27 118.095 165.899 117.178 166.546 116.284M170.725 111.11C171.474 110.283 172.244 109.486 173.033 108.72M178.132 104.44C178.582 104.117 179.038 103.804 179.5 103.5C179.973 103.189 180.444 102.893 180.915 102.611M186.789 99.7899C187.838 99.4085 188.88 99.0936 189.916 98.8415M196.397 98.0474C197.497 98.0436 198.586 98.1053 199.664 98.2277M206.038 99.6614C207.068 100.007 208.085 100.402 209.089 100.843M214.854 103.932C215.772 104.512 216.676 105.125 217.565 105.768M222.659 109.878C223.473 110.604 224.272 111.35 225.054 112.11M229.573 116.848C230.304 117.671 231.016 118.5 231.708 119.331M235.753 124.483C236.418 125.381 237.058 126.269 237.671 127.141M241.304 132.585C241.925 133.564 242.499 134.497 243.025 135.371M246.256 141.06C246.746 141.983 247 142.5 247 142.5C247 142.5 247.068 141.948 247.207 140.92M248.127 134.669C248.28 133.694 248.449 132.64 248.635 131.515M249.731 125.176C249.913 124.168 250.105 123.127 250.307 122.056M251.542 115.762C251.749 114.748 251.963 113.715 252.186 112.665M253.561 106.417C253.796 105.392 254.037 104.355 254.285 103.309M255.814 97.1059C256.077 96.0779 256.347 95.0438 256.623 94.005M258.325 87.8484C258.617 86.8302 258.916 85.81 259.222 84.789M261.123 78.6882C261.452 77.6759 261.787 76.6653 262.129 75.6573M264.264 69.6391C264.636 68.6361 265.015 67.6382 265.401 66.6467M267.822 60.7335C268.243 59.7555 268.672 58.7866 269.108 57.8281M271.885 52.075C272.378 51.1139 272.879 50.1673 273.388 49.2366M276.626 43.7346C277.203 42.8245 277.79 41.9357 278.386 41.0701M282.246 35.9768C282.936 35.1535 283.638 34.3616 284.352 33.6032M289.047 29.2594C289.89 28.5917 290.748 27.9705 291.62 27.3988M297.295 24.4884C298.292 24.1143 299.306 23.8034 300.338 23.5592M306.664 22.9224C307.701 22.9544 308.754 23.0517 309.823 23.2175M315.97 24.8757C316.477 25.0689 316.987 25.2769 317.5 25.5001C318 25.7175 318.492 25.9412 318.975 26.1709M324.596 29.3251C325.51 29.9238 326.388 30.5442 327.23 31.1826M332.09 35.4178C332.865 36.1912 333.6 36.9773 334.298 37.7711M338.24 42.8722C338.86 43.7861 339.436 44.6963 339.971 45.5956M342.95 51.3167C343.419 52.3568 343.831 53.3528 344.193 54.2895" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.55"></path><path d="M144.385 215.78C147.358 215.78 149.769 213.367 149.769 210.39C149.769 207.413 147.358 205 144.385 205C141.411 205 139 207.413 139 210.39C139 213.367 141.411 215.78 144.385 215.78Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M247.385 145.78C250.358 145.78 252.769 143.367 252.769 140.39C252.769 137.413 250.358 135 247.385 135C244.411 135 242 137.413 242 140.39C242 143.367 244.411 145.78 247.385 145.78Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M347.385 67.7796C350.358 67.7796 352.769 65.3665 352.769 62.3898C352.769 59.4131 350.358 57 347.385 57C344.411 57 342 59.4131 342 62.3898C342 65.3665 344.411 67.7796 347.385 67.7796Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path></svg>
</div>
<div style="display: flex; flex-direction: column; flex-grow: 1; padding: 32px 24px 20px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Startups</h3>
<p style="margin: 12px 0 8px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A">Develop the product while learning how it runs.</p>
<NuxtLink class="k-link" to="/solutions/startups" style="margin-top: auto; display: inline-flex; align-items: center; gap: 8px; min-height: 44px; font-family: var(--font-mono); font-size: 13px; color: var(--brand-red); text-decoration: none">Learn more<span class="k-sr-only"> about Startups</span> <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
<article style="display: flex; flex-direction: column; min-width: 0; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #ffffff; overflow: hidden">
<div style="display: flex; align-items: center; justify-content: center; height: 190px; background: #CDF8E6">
<svg viewBox="0 0 484 303" fill="none" aria-hidden="true" style="display: block; box-sizing: border-box; width: 100%; height: 100%; padding: 14px 20px"><path d="M24.5 170.8L242.0 263.6L242.0 279.6L24.5 186.8Z" fill="#A4E2CA" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M242.0 263.6L459.5 170.8L459.5 186.8L242.0 279.6Z" fill="#BEF6E0" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M242.0 78.0L459.5 170.8L242.0 263.6L24.5 170.8Z" fill="#D9F9EC" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M242.0 100.3L407.3 170.8L242.0 241.3L76.7 170.8Z" fill="none" stroke="#009F68" stroke-width="1.2" stroke-dasharray="5 5" stroke-linecap="round" stroke-linejoin="round" stroke-opacity="0.7"></path><path d="M176.8 120.5L242.0 148.4L242.0 176.4L176.8 148.5Z" fill="#A4E2CA" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M242.0 148.4L307.2 120.5L307.2 148.5L242.0 176.4Z" fill="#CDF8E6" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M242.0 92.7L307.2 120.5L242.0 148.4L176.8 120.5Z" fill="#D9F9EC" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M176.8 92.5L242.0 120.4L242.0 148.4L176.8 120.5Z" fill="#A4E2CA" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M242.0 120.4L307.2 92.5L307.2 120.5L242.0 148.4Z" fill="#CDF8E6" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M242.0 64.7L307.2 92.5L242.0 120.4L176.8 92.5Z" fill="#D9F9EC" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M176.8 64.5L242.0 92.4L242.0 120.4L176.8 92.5Z" fill="#A4E2CA" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M242.0 92.4L307.2 64.5L307.2 92.5L242.0 120.4Z" fill="#CDF8E6" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M242.0 36.7L307.2 64.5L242.0 92.4L176.8 64.5Z" fill="#ffffff" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M215.9 166.2L263.8 186.6L263.8 224.6L215.9 204.2Z" fill="#A4E2CA" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M263.8 186.6L311.6 166.2L311.6 204.2L263.8 224.6Z" fill="#CDF8E6" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path><path d="M263.8 145.8L311.6 166.2L263.8 186.6L215.9 166.2Z" fill="#ffffff" stroke="#009F68" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round"></path></svg>
</div>
<div style="display: flex; flex-direction: column; flex-grow: 1; padding: 32px 24px 20px">
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.2; letter-spacing: -0.01em; color: #171717">Enterprise</h3>
<p style="margin: 12px 0 8px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A">Evaluate a repeatable foundation for AI-built applications.</p>
<NuxtLink class="k-link" to="/enterprise" style="margin-top: auto; display: inline-flex; align-items: center; gap: 8px; min-height: 44px; font-family: var(--font-mono); font-size: 13px; color: var(--brand-red); text-decoration: none">Learn more<span class="k-sr-only"> about Enterprise</span> <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
</article>
</div>
</div>
</section>

<section id="walkthrough" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 20px 32px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance">See the work, <span class="k-serif">step by step</span></h2>
<NuxtLink class="k-btn" to="/getting-started/introduction" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); background: #171717; font-family: var(--font-mono); font-size: 14px; color: #ffffff; text-decoration: none">Explore Docs <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
</div>
<div class="k-acc" style="margin-top: clamp(32px, 4.7cqi, 60px)">
<div class="k-acc-item" :class="ui.c0">
<button type="button" class="k-acc-tab" :aria-expanded="ui.e0" @click="ui.o0"><span class="k-acc-top"><svg class="k-acc-ico" viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M8 7l-5 5 5 5M16 7l5 5-5 5"></path></svg></span><span class="k-acc-label">Source</span></button>
<div class="k-acc-body">
<div class="k-acc-frame" aria-hidden="true">
<div class="k-acc-media">
<div class="k-win-bar"><span class="k-dot"></span><span class="k-dot"></span><span class="k-dot"></span><span class="k-win-title">src/booking.ts</span></div>
<div class="k-win-body">
<div class="k-side"><div class="k-file">src</div><div class="k-file is-on">booking.ts</div><div class="k-file">customer.ts</div><div class="k-file">services.ts</div></div>
<div class="k-code">
<div><span class="k-ln">1</span><span class="k-red">export class</span> <span class="k-white">Booking</span> {</div>
<div><span class="k-ln">2</span><span class="k-in">id: <span class="k-mint">string</span></span></div>
<div><span class="k-ln">3</span><span class="k-in">name: <span class="k-mint">string</span></span></div>
<div><span class="k-ln">4</span><span class="k-in">startsAt: <span class="k-mint">Date</span></span></div>
<div><span class="k-ln">5</span><span class="k-in">customer: <span class="k-mint">Customer</span><span class="k-caret"></span></span></div>
<div><span class="k-ln">6</span>}</div>
<div><span class="k-ln">7</span></div>
<div><span class="k-ln">8</span><span class="k-red">export class</span> <span class="k-white">Customer</span> {</div>
<div><span class="k-ln">9</span><span class="k-in">id: <span class="k-mint">string</span></span></div>
<div><span class="k-ln">10</span><span class="k-in">email: <span class="k-mint">string</span></span></div>
<div><span class="k-ln">11</span>}</div>
</div>
</div>
</div>
</div>
<div class="k-acc-foot"><span class="k-acc-tile" aria-hidden="true"><svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M8 7l-5 5 5 5M16 7l5 5-5 5"></path></svg></span>
<div>
<h3 class="k-acc-title">Source</h3>
<p class="k-acc-desc">Inspect the application source.</p>
</div>
</div>
</div>
</div>
<div class="k-acc-item" :class="ui.c1">
<button type="button" class="k-acc-tab" :aria-expanded="ui.e1" @click="ui.o1"><span class="k-acc-top"><svg class="k-acc-ico" viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><ellipse cx="12" cy="6" rx="7" ry="3"></ellipse><path d="M5 6v6c0 1.66 3.13 3 7 3s7-1.34 7-3V6M5 12v6c0 1.66 3.13 3 7 3s7-1.34 7-3v-6"></path></svg></span><span class="k-acc-label">Modeled data</span></button>
<div class="k-acc-body">
<div class="k-acc-frame" aria-hidden="true">
<div class="k-acc-media">
<div class="k-win-bar"><span class="k-dot"></span><span class="k-dot"></span><span class="k-dot"></span><span class="k-win-title">data model</span></div>
<div class="k-win-body">
<div class="k-ents">
<div class="k-ent is-on"><div class="k-ent-h"><span class="k-dot" style="background: #28FEB4"></span>Booking</div><div class="k-row"><span>id</span><span class="k-mint">ID!</span></div><div class="k-row"><span>name</span><span class="k-mint">String!</span></div><div class="k-row"><span>startsAt</span><span class="k-mint">Date!</span></div><div class="k-row"><span>customer</span><span class="k-red">Customer</span></div></div>
<span class="k-join"></span>
<div class="k-ent"><div class="k-ent-h"><span class="k-dot"></span>Customer</div><div class="k-row"><span>id</span><span class="k-mint">ID!</span></div><div class="k-row"><span>email</span><span class="k-mint">String!</span></div></div>
</div>
</div>
</div>
</div>
<div class="k-acc-foot"><span class="k-acc-tile" aria-hidden="true"><svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><ellipse cx="12" cy="6" rx="7" ry="3"></ellipse><path d="M5 6v6c0 1.66 3.13 3 7 3s7-1.34 7-3V6M5 12v6c0 1.66 3.13 3 7 3s7-1.34 7-3v-6"></path></svg></span>
<div>
<h3 class="k-acc-title">Modeled data</h3>
<p class="k-acc-desc">Review the application data model.</p>
</div>
</div>
</div>
</div>
<div class="k-acc-item" :class="ui.c2">
<button type="button" class="k-acc-tab" :aria-expanded="ui.e2" @click="ui.o2"><span class="k-acc-top"><svg class="k-acc-ico" viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 15V4M7.5 8.5L12 4l4.5 4.5M4 15v3a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3"></path></svg></span><span class="k-acc-label">Deployment job</span></button>
<div class="k-acc-body">
<div class="k-acc-frame" aria-hidden="true">
<div class="k-acc-media">
<div class="k-win-bar"><span class="k-dot"></span><span class="k-dot"></span><span class="k-dot"></span><span class="k-win-title">deployment job</span></div>
<div class="k-win-body">
<div class="k-pad">
<div class="k-job"><span class="k-st is-done"><svg viewBox="0 0 16 16" width="10" height="10" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M3.5 8.5l3 3 6-6.5"></path></svg></span><span>Check out source</span></div>
<div class="k-job"><span class="k-st is-done"><svg viewBox="0 0 16 16" width="10" height="10" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M3.5 8.5l3 3 6-6.5"></path></svg></span><span>Build application</span></div>
<div class="k-job"><span class="k-st is-done"><svg viewBox="0 0 16 16" width="10" height="10" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M3.5 8.5l3 3 6-6.5"></path></svg></span><span>Apply data model</span></div>
<div class="k-job"><span class="k-st is-run"></span><span class="k-white">Roll out</span><span class="k-tag">RUNNING</span></div>
<div class="k-job"><span class="k-st"></span><span class="k-dim">Verify</span></div>
<div class="k-track"><span class="k-fill"></span></div>
</div>
</div>
</div>
</div>
<div class="k-acc-foot"><span class="k-acc-tile" aria-hidden="true"><svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M12 15V4M7.5 8.5L12 4l4.5 4.5M4 15v3a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-3"></path></svg></span>
<div>
<h3 class="k-acc-title">Deployment job</h3>
<p class="k-acc-desc">Follow the deployment job.</p>
</div>
</div>
</div>
</div>
<div class="k-acc-item" :class="ui.c3">
<button type="button" class="k-acc-tab" :aria-expanded="ui.e3" @click="ui.o3"><span class="k-acc-top"><svg class="k-acc-ico" viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="16" rx="2"></rect><path d="M3 9h18"></path></svg></span><span class="k-acc-label">Running application</span></button>
<div class="k-acc-body">
<div class="k-acc-frame" aria-hidden="true">
<div class="k-acc-media">
<div class="k-win-bar"><span class="k-dot"></span><span class="k-dot"></span><span class="k-dot"></span><span class="k-win-title">booking-tool.kinotic.app</span><span class="k-live">live</span></div>
<div class="k-win-body">
<div class="k-pad">
<div class="k-stats"><div class="k-stat"><div class="k-stat-l">RECORDS</div><div class="k-stat-v">1,284</div></div><div class="k-stat"><div class="k-stat-l">API CALLS</div><div class="k-stat-v">48.2k</div></div></div>
<div class="k-table"><div class="k-row"><span class="k-dim">FIELD</span><span class="k-dim">TYPE</span></div><div class="k-row"><span>id</span><span class="k-mint">ID!</span></div><div class="k-row"><span>name</span><span class="k-mint">String!</span></div></div>
</div>
</div>
</div>
</div>
<div class="k-acc-foot"><span class="k-acc-tile" aria-hidden="true"><svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="16" rx="2"></rect><path d="M3 9h18"></path></svg></span>
<div>
<h3 class="k-acc-title">Running application</h3>
<p class="k-acc-desc">Inspect the running application.</p>
</div>
</div>
</div>
</div>
<div class="k-acc-item" :class="ui.c4">
<button type="button" class="k-acc-tab" :aria-expanded="ui.e4" @click="ui.o4"><span class="k-acc-top"><svg class="k-acc-ico" viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 12h4l3-7 4 14 3-7h4"></path></svg></span><span class="k-acc-label">Diagnostic path</span></button>
<div class="k-acc-body">
<div class="k-acc-frame" aria-hidden="true">
<div class="k-acc-media">
<div class="k-win-bar"><span class="k-dot"></span><span class="k-dot"></span><span class="k-dot"></span><span class="k-win-title">trace</span></div>
<div class="k-win-body">
<div class="k-pad">
<div class="k-span"><span>request</span><span class="k-lane"><span class="k-bar" style="margin-left: 0%; width: 100%"></span></span></div>
<div class="k-span"><span>identity</span><span class="k-lane"><span class="k-bar" style="margin-left: 2%; width: 10%"></span></span></div>
<div class="k-span"><span>service</span><span class="k-lane"><span class="k-bar" style="margin-left: 14%; width: 78%"></span></span></div>
<div class="k-span"><span class="k-red">data query</span><span class="k-lane"><span class="k-bar is-slow" style="margin-left: 30%; width: 56%"></span></span></div>
<div class="k-span"><span>response</span><span class="k-lane"><span class="k-bar" style="margin-left: 92%; width: 8%"></span></span></div>
<div class="k-dim" style="margin-top: 6px">One slow span flagged: <span class="k-red">data query</span></div>
</div>
</div>
</div>
</div>
<div class="k-acc-foot"><span class="k-acc-tile" aria-hidden="true"><svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M3 12h4l3-7 4 14 3-7h4"></path></svg></span>
<div>
<h3 class="k-acc-title">Diagnostic path</h3>
<p class="k-acc-desc">Review supported diagnostic signals.</p>
</div>
</div>
</div>
</div>
</div>
</div>
</section>

<section id="evaluation" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance; text-align: center">Choose an <span class="k-serif">evaluation path</span></h2>
<p style="margin: 20px auto 0; max-width: 730px; text-align: center; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #45444A">Start in the managed beta, explore the local workflow, or discuss an intended customer-managed deployment. Review each path's requirements, limits, and operating responsibilities.</p>
<div style="display: flex; flex-wrap: wrap; gap: 20px; margin-top: clamp(32px, 5cqi, 64px)">
<article style="flex: 1 1 300px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; padding: 36px; border: 1px solid #2B2A32; border-radius: var(--radius-xl); background: #0F1011; overflow: hidden">
<div style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; color: #8A8A92">01 / Managed</div>
<h3 style="margin: 14px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.25; color: #ffffff">Kinotic Cloud</h3>
<div class="k-illo" aria-hidden="true" style="position: relative; width: calc(100% + 72px); margin: 20px -36px; aspect-ratio: 364.667 / 280">
<img src="/images/site/kinotic-cloud-illustration.svg" alt="" style="display: block; width: 100%; height: 100%" loading="lazy" decoding="async">
<span class="k-ping is-red" style="left: 39.7%; top: 35.4%; animation-delay: 0s"></span><span class="k-ping" style="left: 62.3%; top: 47.5%; animation-delay: 0.9s"></span><span class="k-ping" style="left: 50.8%; top: 67.9%; animation-delay: 1.8s"></span>
</div>
<p style="margin: auto 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #BDC1C9">Start in the managed beta.</p>
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="margin-top: 24px; box-sizing: border-box; display: flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 20px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: var(--brand-green); color: #08090A; border: 1px solid var(--brand-green)">Start the free beta</NuxtLink>
</article>
<article style="flex: 1 1 300px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; padding: 36px; border: 1px solid #2B2A32; border-radius: var(--radius-xl); background: #0F1011; overflow: hidden">
<div style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; color: #8A8A92">02 / Local</div>
<h3 style="margin: 14px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.25; color: #ffffff">Local workflow</h3>
<div class="k-illo k-d1" aria-hidden="true" style="position: relative; width: calc(100% + 72px); margin: 20px -36px; aspect-ratio: 364.667 / 280">
<img src="/images/site/local-workflow-illustration.svg" alt="" style="display: block; width: 100%; height: 100%" loading="lazy" decoding="async">
<span class="k-ping" style="left: 28.52%; top: 54.64%; animation-delay: 0s"></span><span class="k-cursor" style="left: 48.6%; top: 52.7%; width: 2%; height: 4.2%"></span>
</div>
<p style="margin: auto 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #BDC1C9">Explore the developer workflow.</p>
<NuxtLink class="k-btn" to="/getting-started/introduction" style="margin-top: 24px; box-sizing: border-box; display: flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 20px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: transparent; color: #ffffff; border: 1px solid #6B6B73">Explore the docs</NuxtLink>
</article>
<article style="flex: 1 1 300px; min-width: 0; box-sizing: border-box; display: flex; flex-direction: column; padding: 36px; border: 1px solid #2B2A32; border-radius: var(--radius-xl); background: #0F1011; overflow: hidden">
<div style="font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; color: #8A8A92">03 / Enterprise</div>
<h3 style="margin: 14px 0 0; font-family: var(--font-display); font-weight: 500; font-size: 24px; line-height: 1.25; color: #ffffff">Customer-managed</h3>
<div class="k-illo k-d2" aria-hidden="true" style="position: relative; width: calc(100% + 72px); margin: 20px -36px; aspect-ratio: 364.667 / 280">
<img src="/images/site/customer-managed-illustration.svg" alt="" style="display: block; width: 100%; height: 100%" loading="lazy" decoding="async">
<span class="k-ping is-lg" style="left: 80.62%; top: 16.43%; animation-delay: 0.4s"></span>
</div>
<p style="margin: auto 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #BDC1C9">Discuss an intended deployment in your own environment.</p>
<NuxtLink class="k-btn" to="/" style="margin-top: 24px; box-sizing: border-box; display: flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 20px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: transparent; color: #ffffff; border: 1px solid #6B6B73">Discuss your application</NuxtLink>
</article>
</div>
</div>
</section>
</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Kinotic's job begins</span><span class="k-serif" style="display: block">where code generation ends.</span></h2>
<p style="margin: 24px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #AFAFB4; text-wrap: balance">Bring one application. Let's explore what it needs to run.</p>
<NuxtLink class="k-btn" to="/" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; margin-top: 52px; padding: 0 24px; border-radius: var(--radius-sm); background: #ffffff; font-family: var(--font-mono); font-size: 14px; color: #171717; text-decoration: none">Discuss your application <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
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
.k-site-home .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-home .k-soc:hover{opacity:1}
.k-site-home .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-home a{color:#EC1F52}
.k-site-home a:hover{color:#D31346}
.k-site-home .k-page{container-type:inline-size;container-name:kpage}
.k-site-home .k-page a:focus-visible,.k-site-home .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-home .k-btn{transition:filter .15s ease}
.k-site-home .k-btn:hover{filter:brightness(1.12)}
.k-site-home .k-link:hover,.k-site-home .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-home .k-card{transition:box-shadow .15s ease}
.k-site-home .k-ai{transition:background-color .15s ease}
.k-site-home .k-ai:hover{background:#F3F3F4 !important}
.k-site-home .k-ai-bar{display:flex;gap:6px;padding:10px;max-width:520px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-home .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:22px 12px 22px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-home .k-ai-tab:hover{background:#F9F9F9}
.k-site-home .k-ai-tab.is-on{background:#F9F9F9;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-home .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-home .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-home .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-home .k-page section[id]{scroll-margin-top:120px}
.k-site-home .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-home .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#ffffff;--k-line:#2B2A32}
.k-site-home .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-home .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-home .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-home .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-home .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#0B0C0D}
.k-site-home .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-home .k-logo{display:block}
.k-site-home .k-logo-dark,.k-site-home .k-nav.is-scrolled .k-logo-light{display:none}
.k-site-home .k-nav.is-scrolled .k-logo-dark{display:block}
.k-site-home .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-home .k-nav-link,.k-site-home .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-home .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-home .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-home .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-home .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-home .k-menu.is-open{display:flex}
.k-site-home .k-menu-links{display:flex;flex-direction:column}
.k-site-home .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-home .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-home .k-dd-chev{transition:transform .15s ease}
.k-site-home .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-home .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-home .k-dd.is-open .k-dd-panel{display:flex}
.k-site-home .k-mega-col{display:flex;flex-direction:column}
.k-site-home .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-home .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-home .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-home .k-mega-feat{display:none}
.k-site-home .k-mega-img{height:170px;border-radius:14px}
.k-site-home .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-home .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-home .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-home .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-home .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-home .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-home .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-home .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-home .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-home .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-home .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-home .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-home .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-home .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-home .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-home .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-home .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-home .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-home .k-acc-ico{flex:none;color:#28FEB4}
.k-site-home .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-home .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-home .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-home .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-home .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-home .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-home .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-home .k-mint{color:#28FEB4}
.k-site-home .k-red{color:#F84C77}
.k-site-home .k-dim{color:#8A8A92}
.k-site-home .k-white{color:#ffffff}
.k-site-home .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-home .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-home .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-home .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-home .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-home .k-in{padding-left:2ch}
.k-site-home .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-home .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-home .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-home .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-home .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-home .k-row:last-child{border-bottom:0}
.k-site-home .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-home .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-home .k-job{display:flex;align-items:center;gap:12px}
.k-site-home .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-home .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-home .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-home .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-home .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-home .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-home .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-home .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-home .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-home .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-home .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-home .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-home .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-home .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-home .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-home .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-home .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-home .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
.k-site-home .k-acc-frame{display:flex;flex-direction:column;box-sizing:border-box;padding:9px;border-radius:18px;background:rgba(80,96,108,.35);box-shadow:0 30px 80px rgba(0,0,0,.5)}
.k-site-home .k-acc-frame .k-acc-media{border-radius:12px}
.k-site-home .k-acc-tile{display:none;flex:none;align-items:center;justify-content:center;width:44px;height:44px;border-radius:8px;background:#101E19;color:#28FEB4}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-home .k-trace{position:relative}
.k-site-home .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-home .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-home .k-trace>div{position:relative;z-index:1}
.k-site-home .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-home .k-trace::before,.k-site-home .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-home .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-home .k-ping.is-red{border-color:#EC1F52}
.k-site-home .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-home .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-home .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-home .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-home .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-home .k-code>div,.k-site-home .k-job,.k-site-home .k-span,.k-site-home .k-stat,.k-site-home .k-table,.k-site-home .k-ent{animation:k-rise .5s ease both}
.k-site-home .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-home .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-home .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-home .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-home .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-home .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-home .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-home .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-home .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-home .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-home .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-home .k-job:nth-child(1){animation-delay:0ms}
.k-site-home .k-job:nth-child(2){animation-delay:90ms}
.k-site-home .k-job:nth-child(3){animation-delay:180ms}
.k-site-home .k-job:nth-child(4){animation-delay:270ms}
.k-site-home .k-job:nth-child(5){animation-delay:360ms}
.k-site-home .k-span:nth-child(1){animation-delay:0ms}
.k-site-home .k-span:nth-child(2){animation-delay:90ms}
.k-site-home .k-span:nth-child(3){animation-delay:180ms}
.k-site-home .k-span:nth-child(4){animation-delay:270ms}
.k-site-home .k-span:nth-child(5){animation-delay:360ms}
.k-site-home .k-stat:nth-child(2){animation-delay:100ms}
.k-site-home .k-table{animation-delay:200ms}
.k-site-home .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-home .k-ent:not(.is-on){animation-delay:250ms}
.k-site-home .k-join{animation:k-flow .9s linear infinite}
.k-site-home .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-home .k-live::before,.k-site-home .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-home .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-home .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-home .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-home .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-home .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-home .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-home .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-home .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-home .k-toggle{display:none}
.k-site-home .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-home .k-menu,.k-site-home .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-home .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-home .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-home .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-home .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-home .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-home .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-home .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-home .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-home .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-home .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-home .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-home .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-home .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-home .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-home .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-home .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-home .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-home .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-home .k-menu-links .k-mega-over{display:none}}
@container kpage (min-width: 981px){.k-site-home .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-home .k-acc-item{flex:0 0 94px}
.k-site-home .k-acc-item.is-open{flex:1 1 0}
.k-site-home .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-home .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-home .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-home .k-acc-body{flex:1;padding:32px}
.k-site-home .k-acc-media{flex:1;min-height:300px}
.k-site-home .k-acc-top{flex-direction:column}
.k-site-home .k-side{display:flex}
.k-site-home .k-join{display:block}
.k-site-home .k-acc-title{display:block;margin-top:0;font-size:24px;line-height:1.15}
.k-site-home .k-acc-desc{margin-top:6px;max-width:640px}
.k-site-home .k-acc{min-height:500px}
.k-site-home .k-acc-item.is-open{border-radius:24px;background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 61%),#08090A}
.k-site-home .k-acc-frame{flex:1;min-height:300px}
.k-site-home .k-acc-media{min-height:0}
.k-site-home .k-acc-foot{display:flex;align-items:center;gap:16px;margin-top:40px}
.k-site-home .k-acc-tile{display:flex}
.k-site-home .k-acc-tab{padding:24px 0 26px}}
.k-site-home .k-hb{display:flex;flex-direction:column;gap:40px;text-align:left}
.k-site-home .k-hb-copy,.k-site-home .k-hb-mock{min-width:0}
.k-site-home .k-trace.k-trace-lg::before{border-radius:23px}
.k-site-home .k-trace.k-trace-lg::after{border-radius:18px}
@container kpage (min-width: 981px){.k-site-home .k-hb{flex-direction:row;align-items:center;gap:clamp(32px,4cqi,56px)}
.k-site-home .k-hb-copy{flex:1 1 0;padding-left:clamp(0px,2.4cqi,30px)}
.k-site-home .k-hb-mock{flex:0 0 44.5cqi;max-width:570px;margin-right:calc(-1 * clamp(0px,11.3cqi,145px))}}
.k-site-home .k-vid-anchor{position:sticky;top:0;z-index:100;height:0}
.k-site-home .k-vid{position:absolute;top:0;left:0;right:0;height:100vh;height:100dvh;box-sizing:border-box;display:flex;align-items:center;justify-content:center;padding:72px 24px 24px;animation:k-fade .2s ease}
.k-site-home .k-vid-bg{position:absolute;inset:0;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.8);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:pointer}
.k-site-home .k-vid-box{position:relative;width:100%;max-width:960px}
.k-site-home .k-vid-x{position:absolute;top:-52px;right:0;display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid #2B2A32;border-radius:4px;background:#0F1011;color:#ffffff;cursor:pointer}
.k-site-home .k-vid-frame{position:relative;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:18px;aspect-ratio:16/9;box-sizing:border-box;padding:24px;border:1px solid #2B2A32;border-radius:12px;background:radial-gradient(ellipse 60% 55% at 50% 110%,rgba(236,31,82,.28) 0%,transparent 100%),#0F1011;box-shadow:0 30px 80px rgba(0,0,0,.5);text-align:center}
.k-site-home .k-vid-play{display:inline-flex;align-items:center;justify-content:center;width:84px;height:84px;border-radius:50%;background:#28FEB4;color:#08090A;text-decoration:none}
.k-site-home .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-home .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-home .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-home .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-home .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-home .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-home .k-ck-sw.is-on{background:#171717}
.k-site-home .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-home .k-ck-sw:focus-visible,.k-site-home .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-home .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-home .k-ck-btn:hover{background:#F4F4F6}
.k-site-home .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-home .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-home .k-ck,.k-site-home .k-ck-sw,.k-site-home .k-ck-sw::after{animation:none;transition:none}}
@keyframes k-br-tile--home{ 0%, 20%, 100% { transform: none; border-color: #E3E3EA; } 6%, 13% { transform: translateY(-4px); border-color: #28FEB4; } }
@keyframes k-br-build--home{ 0%, 28%, 100% { background: rgba(40,254,180,0.12); box-shadow: 0 0 0 0 rgba(40,254,180,0); } 8%, 18% { background: rgba(40,254,180,0.26); box-shadow: 0 0 0 5px rgba(40,254,180,0.16); } }
@keyframes k-br-dot--home{ 0%, 24% { left: 30%; opacity: 0; } 28% { left: 31%; opacity: 1; } 43% { left: 43%; opacity: 1; } 45% { left: 44%; opacity: 0; } 59% { left: 56%; opacity: 0; } 61% { left: 57%; opacity: 1; } 76% { left: 63%; opacity: 1; } 80%, 100% { left: 63%; opacity: 0; } }
@keyframes k-br-app--home{ 0%, 43%, 62%, 100% { box-shadow: 0 0 0 6px rgba(40,254,180,0.28), 0 18px 40px rgba(0,0,0,0.55); } 52% { box-shadow: 0 0 0 10px rgba(40,254,180,0.7), 0 18px 40px rgba(0,0,0,0.55); } }
@keyframes k-br-fill{ 0%, 43% { width: 18%; } 60%, 94% { width: 100%; } 100% { width: 18%; } }
@keyframes k-br-logo{ 0%, 74%, 100% { filter: drop-shadow(0 0 0 rgba(40,254,180,0)); } 85% { filter: drop-shadow(0 0 14px rgba(40,254,180,0.75)); } }
@keyframes k-br-run{ 0%, 74%, 100% { background: rgba(40,254,180,0.12); box-shadow: 0 0 0 0 rgba(40,254,180,0); } 85% { background: rgba(40,254,180,0.26); box-shadow: 0 0 0 5px rgba(40,254,180,0.16); } }
.k-site-home .k-br .k-br-tile{ animation: k-br-tile--home 6s ease-in-out infinite; }
.k-site-home .k-br .k-br-t2{ animation-delay: 0.3s; }
.k-site-home .k-br .k-br-t3{ animation-delay: 0.6s; }
.k-site-home .k-br .k-br-build{ animation: k-br-build--home 6s ease-in-out infinite; }
.k-site-home .k-br .k-br-dot{ animation: k-br-dot--home 6s linear infinite; box-shadow: 0 0 10px rgba(40,254,180,0.9); }
.k-site-home .k-br .k-br-app{ animation: k-br-app--home 6s ease-in-out infinite; }
.k-site-home .k-br .k-br-fill{ animation: k-br-fill 6s ease-in-out infinite; }
.k-site-home .k-br .k-br-logo{ animation: k-br-logo 6s ease-in-out infinite; }
.k-site-home .k-br .k-br-run{ animation: k-br-run 6s ease-in-out infinite; }
@media (prefers-reduced-motion: reduce){.k-site-home .k-br .k-br-tile,.k-site-home .k-br .k-br-build,.k-site-home .k-br .k-br-dot,.k-site-home .k-br .k-br-app,.k-site-home .k-br .k-br-fill,.k-site-home .k-br .k-br-logo,.k-site-home .k-br .k-br-run{ animation: none; }}
</style>
