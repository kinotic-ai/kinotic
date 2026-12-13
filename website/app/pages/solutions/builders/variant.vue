<script setup lang="ts">
// Ported from the "Solutions - Builders - Variant" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'For AI Builders — What happens when someone else uses it?', description: 'Keep building with the AI coding tool you already use. Kinotic is the platform underneath: data, services, sign-in, deployment and observability in one model.', canonical: '/solutions/builders' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-solutions-builders-variant">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteVideoModal />
<SiteNav />

<div style="background: #F9F9F9">
<section id="home" style="padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(20px, 2.6cqi, 32px)) clamp(12px, 1.9cqi, 24px) 0">
<div style="position: relative; overflow: hidden; box-sizing: border-box; display: flex; align-items: center; min-height: clamp(400px, 40cqi, 540px); border-radius: clamp(16px, 2cqi, 28px); background: #CDF8E6">
<svg class="k-sol-art" aria-hidden="true" viewBox="0 0 480 400" fill="none"><path d="M240.304 201.982L440.608 286.167L240.304 370.353L40 286.167L240.304 201.982Z" fill="#A4E2CA" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M240.304 115.639L440.608 199.824L240.304 284.009L40 199.824L240.304 115.639Z" fill="#BEF6E0" fill-opacity="0.85" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M40 113.48V116.248M40 286.168V283.4M440.608 113.48V116.248M440.608 286.168V283.4M240.304 197.666V200.433M240.304 370.353V367.585M40 123.997V129.532M40 137.28V142.815M40 150.564V156.099M40 163.848V169.382M40 177.131V182.666M40 190.415V195.95M40 203.698V209.233M40 216.982V222.517M40 230.266V235.801M40 243.549V249.084M40 256.833V262.368M40 270.117V275.652M440.608 123.997V129.532M440.608 137.28V142.815M440.608 150.564V156.099M440.608 163.848V169.382M440.608 177.131V182.666M440.608 190.415V195.95M440.608 203.698V209.233M440.608 216.982V222.517M440.608 230.266V235.801M440.608 243.549V249.084M440.608 256.833V262.368M440.608 270.117V275.652M240.304 208.182V213.717M240.304 221.465V227M240.304 234.749V240.284M240.304 248.033V253.567M240.304 261.316V266.851M240.304 274.6V280.135M240.304 287.884V293.418M240.304 301.167V306.702M240.304 314.451V319.986M240.304 327.734V333.269M240.304 341.018V346.553M240.304 354.302V359.837" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M240.305 29L240.305 30.65M240.305 73L240.305 71.35M240.305 36.15L240.305 39.45M240.305 44.95L240.305 48.25M240.305 53.75L240.305 57.05M240.305 62.55L240.305 65.85" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M240.304 29.2949L440.608 113.48L240.304 197.665L40 113.48L240.304 29.2949Z" fill="#D9F9EC" fill-opacity="0.8" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M286 135.089L241 154.186V102.283L286 83.186V135.089Z" fill="#CDF8E6"></path><path d="M195 135.089V83.186L240 102.283V154.186L195 135.089Z" fill="#A4E2CA"></path><path d="M195.305 86.0225L195.305 135.07L240.305 153.858L285.305 135.07V86.0225L240.305 104.81L195.305 86.0225Z" stroke-width="1.625" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M240.844 104.379L240.844 153.5" stroke-width="1.625" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M240.305 67.2354L285.305 86.0228L240.305 104.81L195.305 86.0228L240.305 67.2354Z" fill="white" stroke-width="1.625" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path></svg>
<div style="position: relative; box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); width: 100%; padding-top: clamp(48px, 6cqi, 84px); padding-bottom: clamp(48px, 6cqi, 84px)">
<div style="max-width: 640px">
<p class="k-sol-eye">Built for AI builders</p>
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(36px, 4.7cqi, 62px); line-height: 1.05; letter-spacing: -0.03em; color: #171717; text-wrap: balance">It worked for you. <span class="k-serif" style="display: block">What happened when someone else used it?</span></h1>
<p style="margin: 22px 0 0; max-width: 580px; font-family: var(--font-display); font-weight: 400; font-size: clamp(17px, 1.6cqi, 19px); line-height: 1.45; letter-spacing: -0.01em; color: #2B2A32; text-wrap: pretty">Find the gaps in your AI-built app before your users do.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 24px; margin-top: 36px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 48px; padding: 0 26px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #171717; color: #ffffff">Start the free beta <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
<button type="button" class="k-link" aria-haspopup="dialog" @click="ui.openVid" style="display: inline-flex; align-items: center; gap: 8px; min-height: 48px; font-family: var(--font-body); font-weight: 500; font-size: 15px; color: #171717; text-decoration: none; padding: 0; border: 0; background: transparent; cursor: pointer"><svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true"><circle cx="10" cy="10" r="9" fill="#171717"></circle><path d="M8.2 6.4v7.2l5.6-3.6z" fill="#ffffff"></path></svg>See How It Works</button>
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
<h2 style="margin: 0 auto; max-width: 900px; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.75cqi, 48px); line-height: 1.1; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance">Sound familiar?</h2>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 300px), 1fr)); max-width: 858px; margin: clamp(32px, 4cqi, 46px) auto 0; border: 1px solid #45444A; border-radius: 12px; overflow: hidden"><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#28FEB4" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"></path><path d="M16 3.128a4 4 0 0 1 0 7.744"></path><path d="M22 21v-2a4 4 0 0 0-3-3.87"></path><circle cx="9" cy="7" r="4"></circle></svg><div style="margin-top: 18px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">The second login</div><div style="margin-top: 8px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9">Who can see whose data?</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#28FEB4" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="m17 2 4 4-4 4"></path><path d="M3 11v-1a4 4 0 0 1 4-4h14"></path><path d="m7 22-4-4 4-4"></path><path d="M21 13v1a4 4 0 0 1-4 4H3"></path></svg><div style="margin-top: 18px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">The fix-loop</div><div style="margin-top: 8px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9">Fix one thing. Break another.</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#28FEB4" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><rect width="20" height="14" x="2" y="5" rx="2"></rect><line x1="2" x2="22" y1="10" y2="10"></line><path d="M6 14h2"></path></svg><div style="margin-top: 18px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">The first payment</div><div style="margin-top: 8px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9">Now someone depends on it.</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#28FEB4" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="m11 17 2 2a1 1 0 1 0 3-3"></path><path d="m14 14 2.5 2.5a1 1 0 1 0 3-3l-3.88-3.88a3 3 0 0 0-4.24 0l-.88.88a1 1 0 1 1-3-3l2.81-2.81a5.79 5.79 0 0 1 7.06-.87l.47.28a2 2 0 0 0 1.42.25L21 4"></path><path d="m21 3 1 11h-2"></path><path d="M3 3 2 14l6.5 6.5a1 1 0 1 0 3-3"></path><path d="M3 4h8"></path></svg><div style="margin-top: 18px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">The client handoff</div><div style="margin-top: 8px; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #BDC1C9">Where does the data live?</div></div></div>
</div>
</div>
</section>

<section id="foundation" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px); text-align: center">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Keep building with AI.</h2>
<p style="margin: 14px 0 0; font-family: var(--font-display); font-size: clamp(17px, 1.6cqi, 19px); line-height: 1.45; letter-spacing: -0.01em; color: #45444A">Put a real foundation underneath it.</p>
<div style="display: flex; flex-direction: column; align-items: center; margin-top: clamp(32px, 4cqi, 46px)">
<div style="box-sizing: border-box; width: 100%; max-width: 560px; padding: 20px 6px 6px; border: 1px solid #E3E3EA; border-radius: 16px; background: #ffffff; text-align: center"><div style="font-family: var(--font-display); font-weight: 500; font-size: clamp(18px, 2cqi, 22px); color: #171717">Your AI coding tool</div><div style="display: flex; gap: 6px; margin-top: 6px"><div style="flex: 1 1 0; min-width: 0; display: flex; flex-direction: column; align-items: center; padding: 18px 12px 16px"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 56px; height: 56px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 14px; box-shadow: var(--shadow-sm); overflow: hidden; background: #FBFBFB"><img src="/images/site/logo-claude.svg" alt="" style="flex: none; width: 30px; height: 30px" loading="lazy" decoding="async"></span><span style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 17px; line-height: 1.2; color: #171717">Claude Code</span></div><div style="flex: 1 1 0; min-width: 0; display: flex; flex-direction: column; align-items: center; padding: 18px 12px 16px"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 56px; height: 56px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 14px; box-shadow: var(--shadow-sm); overflow: hidden; background: #FBFBFB"><img src="/images/site/logo-openai.png" alt="" style="flex: none; width: 38px; height: 38px" loading="lazy" decoding="async"></span><span style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 17px; line-height: 1.2; color: #171717">Codex</span></div><div style="flex: 1 1 0; min-width: 0; display: flex; flex-direction: column; align-items: center; padding: 18px 12px 16px"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 56px; height: 56px; box-sizing: border-box; border: 1px solid #E3E3EA; border-radius: 14px; box-shadow: var(--shadow-sm); overflow: hidden; background: #ffffff"><img src="/images/site/logo-grok.png" alt="" style="flex: none; width: 30px; height: 30px" loading="lazy" decoding="async"></span><span style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 17px; line-height: 1.2; color: #171717">Grok Build</span></div></div></div>
<div aria-hidden="true" style="width: 2px; height: 28px; background: #087A58"></div>
<div style="box-sizing: border-box; width: 100%; max-width: 560px; padding: 20px 20px 24px; border: 1px solid #E3E3EA; border-radius: 16px; background: #ffffff; text-align: center"><div style="font-family: var(--font-display); font-weight: 500; font-size: clamp(18px, 2cqi, 22px); color: #171717">Your application</div><div aria-hidden="true"><div style="position: relative; max-width: 440px; margin: 16px auto 0; border: 1px solid #E3E3EA; border-radius: 12px; overflow: hidden; background: #ffffff; box-shadow: 0 10px 28px rgba(23,23,23,.08); text-align: left; font-family: var(--font-body); line-height: 1.35"><div style="display: flex; align-items: center; gap: 10px; padding: 8px 12px; border-bottom: 1px solid #E5E5E7; background: #FAFAFA"><span style="flex: none; display: inline-flex; gap: 4px"><i style="width: 8px; height: 8px; border-radius: 50%; background: #E3E3EA"></i><i style="width: 8px; height: 8px; border-radius: 50%; background: #E3E3EA"></i><i style="width: 8px; height: 8px; border-radius: 50%; background: #E3E3EA"></i></span><span style="flex: 1 1 0; min-width: 0; padding: 3px 10px; border-radius: 999px; background: #EFEFF1; font-family: var(--font-mono); font-size: 10.5px; color: #6B6B73; text-align: center">my-first-app</span><span style="flex: none; width: 32px"></span></div><div style="display: flex"><div style="flex: none; width: 108px; box-sizing: border-box; display: flex; flex-direction: column; gap: 4px; padding: 14px 10px; border-right: 1px solid #EFEFF1; background: #FAFAFA"><div style="display: flex; align-items: center; gap: 7px; margin-bottom: 10px; font-family: var(--font-display); font-weight: 600; font-size: 13px; color: #171717"><span style="flex: none; width: 18px; height: 18px; border-radius: 6px; background: #171717"></span>Tasks</div><div style="padding: 6px 8px; border-radius: 7px; font-size: 12px; background: #ffffff; box-shadow: inset 0 0 0 1px #E3E3EA; font-weight: 600; color: #171717">Today</div><div style="padding: 6px 8px; border-radius: 7px; font-size: 12px; color: #6B6B73">Upcoming</div><div style="padding: 6px 8px; border-radius: 7px; font-size: 12px; color: #6B6B73">Done</div></div><div style="flex: 1 1 0; min-width: 0; display: flex; flex-direction: column; gap: 8px; padding: 16px"><div style="display: flex; align-items: center; justify-content: space-between; gap: 8px"><span style="font-family: var(--font-display); font-weight: 600; font-size: 19px; letter-spacing: -0.02em; color: #171717">Today</span><span style="flex: none; width: 24px; height: 24px; border-radius: 50%; background: #CDF8E6; box-shadow: inset 0 0 0 1px #A4E2CA"></span></div><div style="display: flex; align-items: center; gap: 10px; margin-bottom: 4px"><span style="flex: 1 1 0; height: 6px; border-radius: 999px; background: #EFEFF1; overflow: hidden"><span style="display: block; width: 34%; height: 100%; border-radius: 999px; background: #087A58"></span></span><span style="flex: none; font-size: 11px; color: #6B6B73">1 of 3 done</span></div><div style="display: flex; align-items: center; gap: 10px; padding: 10px 12px; border: 1px solid #E3E3EA; border-radius: 10px; background: #ffffff"><span style="flex: none; display: inline-flex; align-items: center; justify-content: center; width: 18px; height: 18px; border-radius: 50%; background: #087A58; color: #ffffff"><svg viewBox="0 0 12 12" width="10" height="10" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M2.5 6.2l2.4 2.4 4.6-5"></path></svg></span><span style="flex: 1 1 0; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 13px; color: #8A8A92; text-decoration: line-through">Send the invoice</span><span style="flex: none; padding: 2px 8px; border-radius: 999px; font-size: 10.5px; font-weight: 600; background: #F0FDF4; color: #15803D">Done</span></div><div style="display: flex; align-items: center; gap: 10px; padding: 10px 12px; border: 1px solid #E3E3EA; border-radius: 10px; background: #ffffff"><span style="flex: none; width: 18px; height: 18px; box-sizing: border-box; border: 1.5px solid #C9C9D1; border-radius: 50%"></span><span style="flex: 1 1 0; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 13px; color: #171717">Call the supplier</span><span style="flex: none; padding: 2px 8px; border-radius: 999px; font-size: 10.5px; font-weight: 600; background: #FFFBEB; color: #B45309">Today</span></div><div style="display: flex; align-items: center; gap: 10px; padding: 10px 12px; border: 1px solid #E3E3EA; border-radius: 10px; background: #ffffff"><span style="flex: none; width: 18px; height: 18px; box-sizing: border-box; border: 1.5px solid #C9C9D1; border-radius: 50%"></span><span style="flex: 1 1 0; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 13px; color: #171717">Book the venue</span><span style="flex: none; padding: 2px 8px; border-radius: 999px; font-size: 10.5px; font-weight: 600; background: #F3F3F4; color: #45444A">Fri</span></div><div style="display: flex; align-items: center; justify-content: center; gap: 6px; margin-top: 4px; padding: 9px 12px; border-radius: 8px; background: #171717; font-size: 12.5px; font-weight: 500; color: #ffffff"><svg viewBox="0 0 12 12" width="11" height="11" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"><path d="M6 2v8M2 6h8"></path></svg>New task</div></div></div></div></div></div>
<div aria-hidden="true" style="width: 2px; height: 28px; background: #087A58"></div>
<div style="box-sizing: border-box; width: 100%; max-width: 720px; padding: clamp(40px, 4.4cqi, 56px) clamp(16px, 3cqi, 36px) clamp(40px, 4.4cqi, 56px); border-radius: 16px; background: #CDF8E6; text-align: center"><img src="/images/site/kinotic-logo-dark.svg" alt="Kinotic" style="display: block; width: 160px; height: 28px; margin: 0 auto; filter: brightness(0)" loading="lazy" decoding="async"><svg viewBox="0 0 640 290" fill="none" aria-hidden="true" style="display: block; width: 100%; max-width: 600px; height: auto; margin: 14px auto 0"><path d="M320 146L490 208L320 270L150 208Z" fill="#A4E2CA" fill-opacity="1" stroke="#009F68" stroke-opacity="0.6" stroke-width="1.4" stroke-linejoin="round" stroke-linecap="round"></path><path d="M150 208V162M490 208V162M320 270V224" stroke="#009F68" stroke-opacity="0.6" stroke-width="1.4" stroke-linecap="round" stroke-dasharray="4 6"></path><path d="M320 100L490 162L320 224L150 162Z" fill="#BEF6E0" fill-opacity="0.9" stroke="#009F68" stroke-opacity="0.6" stroke-width="1.4" stroke-linejoin="round" stroke-linecap="round"></path><path d="M150 162V116M490 162V116M320 224V178" stroke="#009F68" stroke-opacity="0.6" stroke-width="1.4" stroke-linecap="round" stroke-dasharray="4 6"></path><path d="M320 54L490 116L320 178L150 116Z" fill="#DDFBEF" fill-opacity="0.9" stroke="#009F68" stroke-opacity="0.6" stroke-width="1.4" stroke-linejoin="round" stroke-linecap="round"></path><path d="M150 116V70M490 116V70M320 178V132" stroke="#009F68" stroke-opacity="0.6" stroke-width="1.4" stroke-linecap="round" stroke-dasharray="4 6"></path><path d="M320 8L490 70L320 132L150 70Z" fill="#ffffff" fill-opacity="0.9" stroke="#009F68" stroke-opacity="0.6" stroke-width="1.4" stroke-linejoin="round" stroke-linecap="round"></path><circle cx="490" cy="70" r="3" fill="#087A58"></circle><path d="M490 70H528" stroke="#087A58" stroke-width="1.2" stroke-linecap="round"></path><text x="538" y="74" text-anchor="start" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="12" letter-spacing="1.4" fill="#087A58">DEPLOYMENT</text><circle cx="490" cy="116" r="3" fill="#087A58"></circle><path d="M490 116H528" stroke="#087A58" stroke-width="1.2" stroke-linecap="round"></path><text x="538" y="120" text-anchor="start" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="12" letter-spacing="1.4" fill="#087A58">IDENTITY</text><circle cx="150" cy="162" r="3" fill="#087A58"></circle><path d="M150 162H112" stroke="#087A58" stroke-width="1.2" stroke-linecap="round"></path><text x="102" y="166" text-anchor="end" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="12" letter-spacing="1.4" fill="#087A58">SERVICES</text><circle cx="150" cy="208" r="3" fill="#087A58"></circle><path d="M150 208H112" stroke="#087A58" stroke-width="1.2" stroke-linecap="round"></path><text x="102" y="212" text-anchor="end" font-family="ui-monospace, SFMono-Regular, Menlo, Consolas, monospace" font-size="12" letter-spacing="1.4" fill="#087A58">DATA</text></svg></div>
</div>
</div>
</section>

<section id="capabilities" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance; margin-bottom: clamp(28px, 3.6cqi, 44px)">From prototype to product.</h2>
<div :ref="ui.ftRef" style="display: flex; flex-direction: column; gap: 24px">
<article class="k-ft" :class="ui.f0">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>my-first-app</span><span>/</span><span>entities</span><span>/</span><b>task.ts</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Task</span><span class="k-ft-chip is-ok">Entity</span></div><div class="k-ft-mono" style="padding: 12px 14px; border-radius: 8px; background: #0F1011; color: #E3E3EA; line-height: 1.7; white-space: pre; overflow: hidden"><span style="color: #8A8A92">export class</span> Task {
  id: <span style="color: #28FEB4">string</span>
  title: <span style="color: #28FEB4">string</span>
  done: <span style="color: #28FEB4">boolean</span>
  dueAt: <span style="color: #28FEB4">Date</span>
}</div><div class="k-ft-field"><span>Connected to</span><span style="flex: 1 1 0"></span><span style="color: #171717">Application data service</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">01</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Define your model.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Give your application a defined data structure.</p>
</div>
</article>
<article class="k-ft" :class="ui.f1">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>my-first-app</span><span>/</span><b>Project</b></div><div class="k-ft-body"><div class="k-ft-h"><span>my-first-app</span><span class="k-ft-chip is-info">Application</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">In the project</span><span class="is-fit">What it is</span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 0px"><span class="k-ft-mono">entities/</span></span><span class="is-fit"><span class="k-ft-chip">Data</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 14px"><span class="k-ft-mono">task.ts</span></span><span class="is-fit"><span class="k-ft-mut">Task</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 0px"><span class="k-ft-mono">services/</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Behavior</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 14px"><span class="k-ft-mono">task-service.ts</span></span><span class="is-fit"><span class="k-ft-mut">complete, reschedule</span></span></div><div class="k-ft-r"><span class="is-wide" style="padding-left: 0px"><span class="k-ft-mono">web/</span></span><span class="is-fit"><span class="k-ft-chip">Interface</span></span></div></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">02</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Build your services.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Put your application’s behavior into services.</p>
</div>
</article>
<article class="k-ft" :class="ui.f2">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>my-first-app</span><span>/</span><b>Running</b></div><div class="k-ft-body"><div class="k-ft-h"><span>my-first-app</span><span class="k-ft-chip is-ok">Running</span></div><div class="k-ft-field"><span>Deployed from</span><span style="flex: 1 1 0"></span><span style="color: #171717"><span class="k-ft-mono">3f9a1c2</span> on main</span></div><div class="k-ft-tbl"><div class="k-ft-r"><span class="k-ft-mono">request</span><span class="is-wide"><span class="k-ft-track" style="display: block"><i style="left: 0%; width: 100%; background: #009F68"></i></span></span><span class="is-fit"><span class="k-ft-mono">380ms</span></span></div><div class="k-ft-r"><span class="k-ft-mono">TaskService.complete</span><span class="is-wide"><span class="k-ft-track" style="display: block"><i style="left: 10%; width: 70%; background: #009F68"></i></span></span><span class="is-fit"><span class="k-ft-mono">290ms</span></span></div><div class="k-ft-r"><span class="k-ft-mono" style="color: #BE123C">save Task</span><span class="is-wide"><span class="k-ft-track" style="display: block"><i style="left: 34%; width: 44%; background: #EC1F52"></i></span></span><span class="is-fit"><span class="k-ft-mono" style="color: #BE123C">failed</span></span></div></div><div class="k-ft-mono" style="padding: 12px 14px; border-radius: 8px; background: #0F1011; color: #E3E3EA; line-height: 1.7; white-space: pre; overflow: hidden"><span style="color: #8A8A92">12:04:44</span> <span style="color: #EC1F52">ERROR</span> Task.dueAt is required</div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">03</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Deploy and observe.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Run your software on Kinotic.</p>
</div>
</article>
</div>
<p style="margin: 20px 0 0; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.04em; color: #6B6B73">Explanatory illustrations, not product screenshots.</p>
</div>
</section>

<section id="faq" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; gap: 24px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 260px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance">FAQs</h2>
</div>
<div style="flex: 2.2 1 480px; min-width: 0; border-top: 1px solid #E3E3EA">
<details class="k-faq">
<summary><span>Is Kinotic an AI app builder?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Kinotic is the application platform underneath the software. You can use supported coding workflows to create the application; Kinotic provides the documented application and operating capabilities it runs on.</p>
</details>
<details class="k-faq">
<summary><span>Can I move an existing app onto Kinotic?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Evaluate the application’s data model, services, dependencies, and deployment requirements first. Existing code may need adaptation. The quickstart is the clearest way to learn the current model before planning a migration.</p>
</details>
<details class="k-faq">
<summary><span>What does the beta include?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Kinotic Cloud is currently offered as a free beta. Check the current resource limits, supported capabilities, and terms during signup. Free beta does not mean unlimited resources or permanent free production use.</p>
</details>
</div>
</div>
</section>

</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">User #2 is coming.</span><span class="k-serif" style="display: block">Be ready before they log in.</span></h2>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 16px; margin-top: 36px">
<NuxtLink class="k-btn" to="/getting-started/quick-start" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Start the free beta <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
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
.k-site-solutions-builders-variant .k-sol-art{display:none;position:absolute;top:50%;right:max(clamp(-40px,-1cqi,0px),calc(50% - 629px));width:min(46%,560px);height:auto;transform:translateY(-46%);pointer-events:none}
.k-site-solutions-builders-variant .k-sol-eye{margin:0 0 18px;font-family:var(--font-display);font-size:clamp(17px,1.6cqi,20px);letter-spacing:-.01em;color:#087A58}
.k-site-solutions-builders-variant .k-demo{display:flex;flex-direction:column;gap:8px;margin-top:14px;font-family:var(--font-mono);font-size:12px;line-height:1.5}
.k-site-solutions-builders-variant .k-demo>span{display:flex;gap:10px;padding:8px 10px;border-radius:6px;white-space:nowrap;overflow:hidden}
.k-site-solutions-builders-variant .k-demo>span>i{flex:none;font-style:normal;color:#8A8A92}
.k-site-solutions-builders-variant .k-demo>.is-code{background:#0F1011;color:#E3E3EA}
.k-site-solutions-builders-variant .k-demo>.is-run{border:1px solid rgba(0,159,104,.4);background:#F4FFFB;color:#075E45}
@container kpage (min-width: 860px){.k-site-solutions-builders-variant .k-sol-art{display:block}}
.k-site-solutions-builders-variant .k-hero-art{display:none;position:absolute;width:clamp(170px,18cqi,250px);height:auto;pointer-events:none}
@container kpage (min-width: 981px){.k-site-solutions-builders-variant .k-hero-art{display:block}}
.k-site-solutions-builders-variant .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-solutions-builders-variant .k-soc:hover{opacity:1}
.k-site-solutions-builders-variant .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-solutions-builders-variant a{color:#EC1F52}
.k-site-solutions-builders-variant a:hover{color:#D31346}
.k-site-solutions-builders-variant .k-page{container-type:inline-size;container-name:kpage}
.k-site-solutions-builders-variant .k-page a:focus-visible,.k-site-solutions-builders-variant .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-solutions-builders-variant .k-btn{transition:filter .15s ease}
.k-site-solutions-builders-variant .k-btn:hover{filter:brightness(1.12)}
.k-site-solutions-builders-variant .k-link:hover,.k-site-solutions-builders-variant .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-solutions-builders-variant .k-card{transition:box-shadow .15s ease}
.k-site-solutions-builders-variant .k-ai{transition:background-color .15s ease}
.k-site-solutions-builders-variant .k-ai:hover{background:#F3F3F4 !important}
.k-site-solutions-builders-variant .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-solutions-builders-variant .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-solutions-builders-variant .k-ai-tab:hover{background:#F9F9F9}
.k-site-solutions-builders-variant .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-solutions-builders-variant .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-solutions-builders-variant .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-solutions-builders-variant .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-solutions-builders-variant .k-page section[id]{scroll-margin-top:120px}
.k-site-solutions-builders-variant .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-solutions-builders-variant .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-solutions-builders-variant .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-solutions-builders-variant .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-solutions-builders-variant .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-solutions-builders-variant .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-solutions-builders-variant .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-solutions-builders-variant .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-solutions-builders-variant .k-logo{display:block}
.k-site-solutions-builders-variant .k-logo-light{display:none}
.k-site-solutions-builders-variant .k-logo-dark{display:block}
.k-site-solutions-builders-variant .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-solutions-builders-variant .k-nav-link,.k-site-solutions-builders-variant .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-solutions-builders-variant .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-solutions-builders-variant .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-solutions-builders-variant .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-solutions-builders-variant .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-solutions-builders-variant .k-menu.is-open{display:flex}
.k-site-solutions-builders-variant .k-menu-links{display:flex;flex-direction:column}
.k-site-solutions-builders-variant .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-solutions-builders-variant .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-solutions-builders-variant .k-dd-chev{transition:transform .15s ease}
.k-site-solutions-builders-variant .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-solutions-builders-variant .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-solutions-builders-variant .k-dd.is-open .k-dd-panel{display:flex}
.k-site-solutions-builders-variant .k-mega-col{display:flex;flex-direction:column}
.k-site-solutions-builders-variant .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-solutions-builders-variant .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-solutions-builders-variant .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-solutions-builders-variant .k-mega-feat{display:none}
.k-site-solutions-builders-variant .k-mega-img{height:170px;border-radius:14px}
.k-site-solutions-builders-variant .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-solutions-builders-variant .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-solutions-builders-variant .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-solutions-builders-variant .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-solutions-builders-variant .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-solutions-builders-variant .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-solutions-builders-variant .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-solutions-builders-variant .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-builders-variant .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-solutions-builders-variant .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-solutions-builders-variant .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-solutions-builders-variant .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-solutions-builders-variant .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-solutions-builders-variant .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-solutions-builders-variant .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-solutions-builders-variant .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-solutions-builders-variant .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-solutions-builders-variant .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-solutions-builders-variant .k-acc-ico{flex:none;color:#28FEB4}
.k-site-solutions-builders-variant .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-solutions-builders-variant .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-solutions-builders-variant .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-solutions-builders-variant .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-solutions-builders-variant .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-solutions-builders-variant .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-solutions-builders-variant .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-solutions-builders-variant .k-mint{color:#28FEB4}
.k-site-solutions-builders-variant .k-red{color:#F84C77}
.k-site-solutions-builders-variant .k-dim{color:#8A8A92}
.k-site-solutions-builders-variant .k-white{color:#ffffff}
.k-site-solutions-builders-variant .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-solutions-builders-variant .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-solutions-builders-variant .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-solutions-builders-variant .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-solutions-builders-variant .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-solutions-builders-variant .k-in{padding-left:2ch}
.k-site-solutions-builders-variant .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-solutions-builders-variant .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-solutions-builders-variant .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-solutions-builders-variant .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-solutions-builders-variant .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-solutions-builders-variant .k-row:last-child{border-bottom:0}
.k-site-solutions-builders-variant .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-solutions-builders-variant .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-solutions-builders-variant .k-job{display:flex;align-items:center;gap:12px}
.k-site-solutions-builders-variant .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-solutions-builders-variant .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-solutions-builders-variant .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-solutions-builders-variant .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-solutions-builders-variant .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-solutions-builders-variant .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-solutions-builders-variant .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-solutions-builders-variant .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-solutions-builders-variant .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-solutions-builders-variant .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-solutions-builders-variant .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-solutions-builders-variant .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-solutions-builders-variant .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-solutions-builders-variant .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-solutions-builders-variant .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-solutions-builders-variant .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-solutions-builders-variant .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-solutions-builders-variant .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-solutions-builders-variant .k-trace{position:relative}
.k-site-solutions-builders-variant .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-solutions-builders-variant .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-solutions-builders-variant .k-trace>div{position:relative;z-index:1}
.k-site-solutions-builders-variant .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-builders-variant .k-trace::before,.k-site-solutions-builders-variant .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-solutions-builders-variant .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-solutions-builders-variant .k-ping.is-red{border-color:#EC1F52}
.k-site-solutions-builders-variant .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-solutions-builders-variant .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-builders-variant .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-solutions-builders-variant .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-solutions-builders-variant .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-builders-variant .k-code>div,.k-site-solutions-builders-variant .k-job,.k-site-solutions-builders-variant .k-span,.k-site-solutions-builders-variant .k-stat,.k-site-solutions-builders-variant .k-table,.k-site-solutions-builders-variant .k-ent{animation:k-rise .5s ease both}
.k-site-solutions-builders-variant .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-solutions-builders-variant .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-solutions-builders-variant .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-solutions-builders-variant .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-solutions-builders-variant .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-solutions-builders-variant .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-solutions-builders-variant .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-solutions-builders-variant .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-solutions-builders-variant .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-solutions-builders-variant .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-solutions-builders-variant .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-solutions-builders-variant .k-job:nth-child(1){animation-delay:0ms}
.k-site-solutions-builders-variant .k-job:nth-child(2){animation-delay:90ms}
.k-site-solutions-builders-variant .k-job:nth-child(3){animation-delay:180ms}
.k-site-solutions-builders-variant .k-job:nth-child(4){animation-delay:270ms}
.k-site-solutions-builders-variant .k-job:nth-child(5){animation-delay:360ms}
.k-site-solutions-builders-variant .k-span:nth-child(1){animation-delay:0ms}
.k-site-solutions-builders-variant .k-span:nth-child(2){animation-delay:90ms}
.k-site-solutions-builders-variant .k-span:nth-child(3){animation-delay:180ms}
.k-site-solutions-builders-variant .k-span:nth-child(4){animation-delay:270ms}
.k-site-solutions-builders-variant .k-span:nth-child(5){animation-delay:360ms}
.k-site-solutions-builders-variant .k-stat:nth-child(2){animation-delay:100ms}
.k-site-solutions-builders-variant .k-table{animation-delay:200ms}
.k-site-solutions-builders-variant .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-solutions-builders-variant .k-ent:not(.is-on){animation-delay:250ms}
.k-site-solutions-builders-variant .k-join{animation:k-flow .9s linear infinite}
.k-site-solutions-builders-variant .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-solutions-builders-variant .k-live::before,.k-site-solutions-builders-variant .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-solutions-builders-variant .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-solutions-builders-variant .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-solutions-builders-variant .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-solutions-builders-variant .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-solutions-builders-variant .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-solutions-builders-variant .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-solutions-builders-variant .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-solutions-builders-variant .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-solutions-builders-variant .k-toggle{display:none}
.k-site-solutions-builders-variant .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-solutions-builders-variant .k-menu,.k-site-solutions-builders-variant .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-solutions-builders-variant .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-solutions-builders-variant .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-solutions-builders-variant .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-solutions-builders-variant .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-solutions-builders-variant .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-solutions-builders-variant .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-solutions-builders-variant .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-solutions-builders-variant .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-solutions-builders-variant .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-solutions-builders-variant .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-solutions-builders-variant .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-solutions-builders-variant .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-solutions-builders-variant .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-solutions-builders-variant .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-solutions-builders-variant .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-solutions-builders-variant .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-solutions-builders-variant .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-solutions-builders-variant .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-solutions-builders-variant .k-menu-links .k-mega-over{display:none}}
.k-site-solutions-builders-variant .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-solutions-builders-variant .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-solutions-builders-variant .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-solutions-builders-variant .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-solutions-builders-variant .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-solutions-builders-variant .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-solutions-builders-variant .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-solutions-builders-variant .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-solutions-builders-variant .k-ft-bar b{font-weight:600;color:#171717}
.k-site-solutions-builders-variant .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-solutions-builders-variant .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-solutions-builders-variant .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-solutions-builders-variant .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-solutions-builders-variant .k-ft-r:first-child{border-top:0}
.k-site-solutions-builders-variant .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-solutions-builders-variant .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-solutions-builders-variant .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-solutions-builders-variant .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-solutions-builders-variant .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-solutions-builders-variant .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-solutions-builders-variant .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-solutions-builders-variant .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-solutions-builders-variant .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-solutions-builders-variant .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-solutions-builders-variant .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-solutions-builders-variant .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-solutions-builders-variant .k-ft-mut{color:#71717A}
.k-site-solutions-builders-variant .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-solutions-builders-variant .k-ft-ic.is-ok{background:#009F68}
.k-site-solutions-builders-variant .k-ft-ic.is-bad{background:#EC1F52}
.k-site-solutions-builders-variant .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-solutions-builders-variant .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-solutions-builders-variant .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-solutions-builders-variant .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-solutions-builders-variant .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-solutions-builders-variant .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-solutions-builders-variant .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-solutions-builders-variant .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-solutions-builders-variant .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-solutions-builders-variant .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-solutions-builders-variant .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-solutions-builders-variant .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-solutions-builders-variant .k-ft-pop{display:block}}
.k-site-solutions-builders-variant .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-solutions-builders-variant .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-solutions-builders-variant .k-faq>summary::-webkit-details-marker{display:none}
.k-site-solutions-builders-variant .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-solutions-builders-variant .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-solutions-builders-variant .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-solutions-builders-variant .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-solutions-builders-variant .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-solutions-builders-variant .k-pm-side{display:flex}
.k-site-solutions-builders-variant .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-solutions-builders-variant .k-acc-item{flex:0 0 94px}
.k-site-solutions-builders-variant .k-acc-item.is-open{flex:1 1 0}
.k-site-solutions-builders-variant .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-solutions-builders-variant .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-solutions-builders-variant .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-solutions-builders-variant .k-acc-body{flex:1;padding:32px}
.k-site-solutions-builders-variant .k-acc-media{flex:1;min-height:300px}
.k-site-solutions-builders-variant .k-acc-top{flex-direction:column}
.k-site-solutions-builders-variant .k-side{display:flex}
.k-site-solutions-builders-variant .k-join{display:block}
.k-site-solutions-builders-variant .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-solutions-builders-variant .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-solutions-builders-variant .k-vid-anchor{position:sticky;top:0;z-index:100;height:0}
.k-site-solutions-builders-variant .k-vid{position:absolute;top:0;left:0;right:0;height:100vh;height:100dvh;box-sizing:border-box;display:flex;align-items:center;justify-content:center;padding:72px 24px 24px;animation:k-fade .2s ease}
.k-site-solutions-builders-variant .k-vid-bg{position:absolute;inset:0;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.8);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:pointer}
.k-site-solutions-builders-variant .k-vid-box{position:relative;width:100%;max-width:960px}
.k-site-solutions-builders-variant .k-vid-x{position:absolute;top:-52px;right:0;display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid #2B2A32;border-radius:4px;background:#0F1011;color:#ffffff;cursor:pointer}
.k-site-solutions-builders-variant .k-vid-frame{position:relative;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:18px;aspect-ratio:16/9;box-sizing:border-box;padding:24px;border:1px solid #2B2A32;border-radius:12px;background:radial-gradient(ellipse 60% 55% at 50% 110%,rgba(236,31,82,.28) 0%,transparent 100%),#0F1011;box-shadow:0 30px 80px rgba(0,0,0,.5);text-align:center}
.k-site-solutions-builders-variant .k-vid-play{display:inline-flex;align-items:center;justify-content:center;width:84px;height:84px;border-radius:50%;background:#28FEB4;color:#08090A;text-decoration:none}
.k-site-solutions-builders-variant .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-solutions-builders-variant .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-solutions-builders-variant .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-solutions-builders-variant .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-solutions-builders-variant .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-solutions-builders-variant .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-solutions-builders-variant .k-ck-sw.is-on{background:#171717}
.k-site-solutions-builders-variant .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-solutions-builders-variant .k-ck-sw:focus-visible,.k-site-solutions-builders-variant .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-solutions-builders-variant .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-solutions-builders-variant .k-ck-btn:hover{background:#F4F4F6}
.k-site-solutions-builders-variant .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-solutions-builders-variant .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-solutions-builders-variant .k-ck,.k-site-solutions-builders-variant .k-ck-sw,.k-site-solutions-builders-variant .k-ck-sw::after{animation:none;transition:none}}
</style>
