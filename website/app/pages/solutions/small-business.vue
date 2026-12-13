<script setup lang="ts">
// Ported from the "Solutions - Small Business" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Kinotic for Small Business — Software shaped to your team', description: 'Replace duplicate data entry and requests that disappear between tools with software shaped around how your office and field teams actually work.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-solutions-small-business">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteVideoModal />
<SiteNav />

<div style="background: #F9F9F9">
<section id="home" style="padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(20px, 2.6cqi, 32px)) clamp(12px, 1.9cqi, 24px) 0">
<div style="position: relative; overflow: hidden; box-sizing: border-box; display: flex; align-items: center; min-height: clamp(400px, 40cqi, 540px); border-radius: clamp(16px, 2cqi, 28px); background: #CDF8E6">
<svg class="k-sol-art" aria-hidden="true" viewBox="0 0 504 317" fill="none"><path d="M90 261.5L92.4609 260.419M373.5 137L371.039 138.081M99.3516 257.393L104.273 255.232M111.164 252.206L116.086 250.044M122.977 247.018L127.898 244.857M134.789 241.831L139.711 239.669M146.602 236.643L151.523 234.482M158.414 231.456L163.336 229.294M170.227 226.268L175.148 224.107M182.039 221.081L186.961 218.919M193.852 215.893L198.773 213.732M205.664 210.706L210.586 208.544M217.477 205.518L222.398 203.357M229.289 200.331L234.211 198.169M241.102 195.143L246.023 192.982M252.914 189.956L257.836 187.794M264.727 184.768L269.648 182.607M276.539 179.581L281.461 177.419M288.352 174.393L293.273 172.232M300.164 169.206L305.086 167.044M311.977 164.018L316.898 161.857M323.789 158.831L328.711 156.669M335.602 153.643L340.523 151.482M347.414 148.456L352.336 146.294M359.227 143.268L364.148 141.107" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M237 155.15L323 191.837L237 228.524L151 191.837L237 155.15Z" fill="#D9F9EC" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M323 201.222L237 237.909V228.524L323 191.837V201.222Z" fill="#BEF6E0" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M151 201.222V191.837L237 228.524V237.909L151 201.222Z" fill="#A4E2CA" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M258 190.516L237 199V152.484L258 144V190.516Z" fill="#CDF8E6"></path><path d="M216 190.516V144L237 152.484V199L216 190.516Z" fill="#A4E2CA"></path><path d="M216 144.59V190.402L236.972 198.992L257.944 190.402V144.59L236.972 153.18L216 144.59Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M236.973 153.18V198.992" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M236.972 136L257.944 144.59L236.972 153.18L216 144.59L236.972 136Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M373.579 87.1733L473.158 129.653L373.579 172.133L274 129.653L373.579 87.1733Z" fill="#D9F9EC" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M473.157 140.52L373.578 182.999V172.133L473.157 129.653V140.52Z" fill="#BEF6E0" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M274 140.52V129.653L373.579 172.133V182.999L274 140.52Z" fill="#A4E2CA" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M398 128.128L373 138V84.8718L398 75V128.128Z" fill="#CDF8E6"></path><path d="M349 128.128V75L373 84.8718V138L349 128.128Z" fill="#A4E2CA"></path><path d="M349.262 74.9463V127.992L373.545 137.939L397.828 127.992V74.9463L373.545 84.8924L349.262 74.9463Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M373.547 84.8921V137.938" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M373.545 65L397.828 74.9461L373.545 84.8923L349.262 74.9461L373.545 65Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M374.27 58.6124C382.152 58.6124 388.541 52.2073 388.541 44.3062C388.541 36.4051 382.152 30 374.27 30C366.389 30 360 36.4051 360 44.3062C360 52.2073 366.389 58.6124 374.27 58.6124Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M367.848 44.306L372.129 49.3132L380.691 40.0142" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M110.5 213.382L190 247.296L110.5 281.211L31 247.296L110.5 213.382Z" fill="#D9F9EC" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M190 255.972L110.5 289.886V281.21L190 247.296V255.972Z" fill="#BEF6E0" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M31 255.972V247.296L110.5 281.21V289.886L31 255.972Z" fill="#A4E2CA" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M132.239 246.207L111.578 254.812V221.061L132.239 212.457V246.207Z" fill="#CDF8E6"></path><path d="M89.8828 246.207V212.457L110.544 221.061V254.812L89.8828 246.207Z" fill="#A4E2CA"></path><path d="M90.1602 212.508V245.689L110.934 254.197L131.707 245.689V212.508L110.934 221.017L90.1602 212.508Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M111.168 221.743L111.168 253.903" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M110.934 204L131.707 212.509L110.934 221.017L90.1602 212.509L110.934 204Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path></svg>
<div style="position: relative; box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); width: 100%; padding-top: clamp(48px, 6cqi, 84px); padding-bottom: clamp(48px, 6cqi, 84px)">
<div style="max-width: 640px">
<p class="k-sol-eye">Kinotic for small business</p>
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(36px, 4.7cqi, 62px); line-height: 1.05; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Software shaped around <span class="k-serif">how your team works.</span></h1>
<p style="margin: 22px 0 0; max-width: 580px; font-family: var(--font-display); font-weight: 400; font-size: clamp(17px, 1.6cqi, 19px); line-height: 1.45; letter-spacing: -0.01em; color: #2B2A32; text-wrap: pretty">Some business problems do not fit another spreadsheet or a generic app. Work with a builder to turn one clear workflow into useful software, with Kinotic providing the application foundation behind it.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 24px; margin-top: 36px">
<NuxtLink class="k-btn" to="/" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 48px; padding: 0 26px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #171717; color: #ffffff">Discuss your workflow <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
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
<h2 style="margin: 0 auto; max-width: 900px; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.75cqi, 48px); line-height: 1.1; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance"><span style="display: block">Start with the task</span><span class="k-serif" style="display: block; color: #28FEB4">your team repeats.</span></h2>
<p style="margin: 32px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #BDC1C9; text-wrap: pretty">A handoff between the office and the field. Information entered twice. A request that disappears between tools. The right starting point is a specific problem and a clear picture of what a better day would look like.</p>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 180px), 1fr)); max-width: 858px; margin: clamp(32px, 4cqi, 46px) auto 0; border: 1px solid #45444A; border-radius: 12px; overflow: hidden"><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">01</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">A handoff between the office and the field</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">02</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Information entered twice</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">03</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">A request that disappears between tools</div></div></div>
</div>
</div>
</section>

<section id="capabilities" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div :ref="ui.ftRef" style="display: flex; flex-direction: column; gap: 24px">
<article class="k-ft" :class="ui.f0">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>work-orders</span><span>/</span><b>Records</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Work order</span><span class="k-ft-chip is-ok">Record</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Field</span><span class="is-fit">Holds</span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">customer</span></span><span class="is-fit"><span class="k-ft-chip is-info">Customer</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">site</span></span><span class="is-fit"><span class="k-ft-chip is-info">Site</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">assignedTo</span></span><span class="is-fit"><span class="k-ft-chip is-info">Technician</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">scheduledFor</span></span><span class="is-fit"><span class="k-ft-mut">Date</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">status</span></span><span class="is-fit"><span class="k-ft-mut">Requested, scheduled, done</span></span></div></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">01</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Keep the information organized.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Your builder defines the records the workflow needs and the relationships the application must understand. Kinotic supplies the documented data and service foundation under that work.</p>
</div>
</article>
<article class="k-ft" :class="ui.f1">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>work-orders</span><span>/</span><b>New work order</b></div><div class="k-ft-body"><div class="k-ft-h"><span>New work order</span><span class="k-ft-chip">Draft</span></div><div class="k-ft-tbl"><div class="k-ft-r"><span class="is-wide">Customer</span><span class="is-fit"><span class="k-ft-mut">Harbor Café</span></span></div><div class="k-ft-r"><span class="is-wide">Site address</span><span class="is-fit"><span class="k-ft-chip is-warn">Missing</span></span></div><div class="k-ft-r"><span class="is-wide">Scheduled for</span><span class="is-fit"><span class="k-ft-mut">Thu 9:00</span></span></div><div class="k-ft-r"><span class="is-wide">Assigned to</span><span class="is-fit"><span class="k-ft-mut">Dana</span></span></div></div><div class="k-ft-field"><span>Can’t send to the field yet</span><span style="flex: 1 1 0"></span><span style="color: #171717">Add the site address</span></div><div class="k-ft-field"><span>Changed the wrong order?</span><span style="flex: 1 1 0"></span><span style="color: #171717">Undo last change</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">02</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Design for the people who use it.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Shape the screens and actions around the staff involved. Test the real workflow with them, including what happens when information is missing or someone makes a mistake.</p>
</div>
</article>
<article class="k-ft" :class="ui.f2">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>work-orders</span><span>/</span><b>Ownership</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Who keeps it working</span><span class="k-ft-chip is-ok">Agreed</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">Responsibility</span><span class="is-fit">Owner</span></div><div class="k-ft-r"><span class="is-wide">Changes</span><span class="is-fit"><span class="k-ft-chip is-info">Delivery partner</span></span></div><div class="k-ft-r"><span class="is-wide">Support</span><span class="is-fit"><span class="k-ft-chip is-info">Delivery partner</span></span></div><div class="k-ft-r"><span class="is-wide">Operating costs</span><span class="is-fit"><span class="k-ft-chip">Your business</span></span></div><div class="k-ft-r"><span class="is-wide">Recovery</span><span class="is-fit"><span class="k-ft-chip is-info">Delivery partner</span></span></div></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">03</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Know who keeps it working.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Agree with your delivery partner on changes, support, operating costs, and recovery responsibilities. A useful tool needs an owner after the first demonstration.</p>
</div>
</article>
</div>
<p style="margin: 20px 0 0; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.04em; color: #6B6B73">Explanatory illustrations, not product screenshots.</p>
</div>
</section>

<section id="walkthrough" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; align-items: center; gap: 40px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 320px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(32px, 4.1cqi, 52px); line-height: 1.12; letter-spacing: -0.03em; color: #171717; text-wrap: balance">One workflow. <span class="k-serif" style="display: block">A visible result.</span></h2>
<p style="margin: 20px 0 0; max-width: 440px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #45444A">Bring a sample of the work, explain where time or information gets lost, and identify who will use the application. Begin with synthetic examples while the data and access requirements are being assessed.</p>
</div>
<div style="flex: 1.6 1 480px; min-width: 0; display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 250px), 1fr)); gap: 1px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #E3E3EA; overflow: hidden">
<div style="min-width: 0; box-sizing: border-box; padding: 26px 24px; background: #ffffff">
<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="M6 22a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h8a2.4 2.4 0 0 1 1.704.706l3.588 3.588A2.4 2.4 0 0 1 20 8v12a2 2 0 0 1-2 2z"></path><path d="M14 2v5a1 1 0 0 0 1 1h5"></path><path d="M10 9H8"></path><path d="M16 13H8"></path><path d="M16 17H8"></path></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">A sample of the work</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Bring a real example of the task.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 26px 24px; background: #ffffff">
<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="M5 22h14"></path><path d="M5 2h14"></path><path d="M17 22v-4.172a2 2 0 0 0-.586-1.414L12 12l-4.414 4.414A2 2 0 0 0 7 17.828V22"></path><path d="M7 2v4.172a2 2 0 0 0 .586 1.414L12 12l4.414-4.414A2 2 0 0 0 17 6.172V2"></path></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Where it gets lost</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Explain where time or information goes missing.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 26px 24px; background: #ffffff">
<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"></path><path d="M16 3.128a4 4 0 0 1 0 7.744"></path><path d="M22 21v-2a4 4 0 0 0-3-3.87"></path><circle cx="9" cy="7" r="4"></circle></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Who will use it</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Identify the people who will use the application.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 26px 24px; background: #ffffff">
<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="M14 2v6a2 2 0 0 0 .245.96l5.51 10.08A2 2 0 0 1 18 22H6a2 2 0 0 1-1.755-2.96l5.51-10.08A2 2 0 0 0 10 8V2"></path><path d="M6.453 15h11.094"></path><path d="M8.5 2h7"></path></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Synthetic examples first</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Begin with them while the data and access requirements are being assessed.</p>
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
<summary><span>Is Kinotic a ready-made business app?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Kinotic is the foundation used to build and run an application. The application itself needs to be designed for your workflow.</p>
</details>
<details class="k-faq">
<summary><span>Do we need a builder?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>For this offering, yes: a developer, agency, or other qualified delivery partner should own the implementation and support. Kinotic should not be presented as a fully managed software department.</p>
</details>
<details class="k-faq">
<summary><span>Can the app work with our existing tools?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Your builder should assess the systems, APIs, permissions, and data involved. Confirm each required integration rather than assuming it is included.</p>
</details>
</div>
</div>
</section>

</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Start with the work.</span><span class="k-serif" style="display: block">Build around it.</span></h2>
<p style="margin: 24px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #AFAFB4; text-wrap: balance">Tell us what the team needs to do and where the current process gets in the way.</p>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 16px; margin-top: 36px">
<NuxtLink class="k-btn" to="/" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Discuss your workflow <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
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
.k-site-solutions-small-business .k-sol-art{display:none;position:absolute;top:50%;right:max(clamp(-40px,-1cqi,0px),calc(50% - 629px));width:min(46%,560px);height:auto;transform:translateY(-46%);pointer-events:none}
.k-site-solutions-small-business .k-sol-eye{margin:0 0 18px;font-family:var(--font-display);font-size:clamp(17px,1.6cqi,20px);letter-spacing:-.01em;color:#087A58}
.k-site-solutions-small-business .k-demo{display:flex;flex-direction:column;gap:8px;margin-top:14px;font-family:var(--font-mono);font-size:12px;line-height:1.5}
.k-site-solutions-small-business .k-demo>span{display:flex;gap:10px;padding:8px 10px;border-radius:6px;white-space:nowrap;overflow:hidden}
.k-site-solutions-small-business .k-demo>span>i{flex:none;font-style:normal;color:#8A8A92}
.k-site-solutions-small-business .k-demo>.is-code{background:#0F1011;color:#E3E3EA}
.k-site-solutions-small-business .k-demo>.is-run{border:1px solid rgba(0,159,104,.4);background:#F4FFFB;color:#075E45}
@container kpage (min-width: 860px){.k-site-solutions-small-business .k-sol-art{display:block}}
.k-site-solutions-small-business .k-hero-art{display:none;position:absolute;width:clamp(170px,18cqi,250px);height:auto;pointer-events:none}
@container kpage (min-width: 981px){.k-site-solutions-small-business .k-hero-art{display:block}}
.k-site-solutions-small-business .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-solutions-small-business .k-soc:hover{opacity:1}
.k-site-solutions-small-business .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-solutions-small-business a{color:#EC1F52}
.k-site-solutions-small-business a:hover{color:#D31346}
.k-site-solutions-small-business .k-page{container-type:inline-size;container-name:kpage}
.k-site-solutions-small-business .k-page a:focus-visible,.k-site-solutions-small-business .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-solutions-small-business .k-btn{transition:filter .15s ease}
.k-site-solutions-small-business .k-btn:hover{filter:brightness(1.12)}
.k-site-solutions-small-business .k-link:hover,.k-site-solutions-small-business .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-solutions-small-business .k-card{transition:box-shadow .15s ease}
.k-site-solutions-small-business .k-ai{transition:background-color .15s ease}
.k-site-solutions-small-business .k-ai:hover{background:#F3F3F4 !important}
.k-site-solutions-small-business .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-solutions-small-business .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-solutions-small-business .k-ai-tab:hover{background:#F9F9F9}
.k-site-solutions-small-business .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-solutions-small-business .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-solutions-small-business .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-solutions-small-business .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-solutions-small-business .k-page section[id]{scroll-margin-top:120px}
.k-site-solutions-small-business .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-solutions-small-business .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-solutions-small-business .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-solutions-small-business .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-solutions-small-business .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-solutions-small-business .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-solutions-small-business .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-solutions-small-business .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-solutions-small-business .k-logo{display:block}
.k-site-solutions-small-business .k-logo-light{display:none}
.k-site-solutions-small-business .k-logo-dark{display:block}
.k-site-solutions-small-business .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-solutions-small-business .k-nav-link,.k-site-solutions-small-business .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-solutions-small-business .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-solutions-small-business .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-solutions-small-business .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-solutions-small-business .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-solutions-small-business .k-menu.is-open{display:flex}
.k-site-solutions-small-business .k-menu-links{display:flex;flex-direction:column}
.k-site-solutions-small-business .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-solutions-small-business .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-solutions-small-business .k-dd-chev{transition:transform .15s ease}
.k-site-solutions-small-business .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-solutions-small-business .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-solutions-small-business .k-dd.is-open .k-dd-panel{display:flex}
.k-site-solutions-small-business .k-mega-col{display:flex;flex-direction:column}
.k-site-solutions-small-business .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-solutions-small-business .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-solutions-small-business .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-solutions-small-business .k-mega-feat{display:none}
.k-site-solutions-small-business .k-mega-img{height:170px;border-radius:14px}
.k-site-solutions-small-business .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-solutions-small-business .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-solutions-small-business .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-solutions-small-business .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-solutions-small-business .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-solutions-small-business .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-solutions-small-business .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-solutions-small-business .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-small-business .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-solutions-small-business .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-solutions-small-business .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-solutions-small-business .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-solutions-small-business .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-solutions-small-business .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-solutions-small-business .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-solutions-small-business .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-solutions-small-business .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-solutions-small-business .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-solutions-small-business .k-acc-ico{flex:none;color:#28FEB4}
.k-site-solutions-small-business .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-solutions-small-business .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-solutions-small-business .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-solutions-small-business .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-solutions-small-business .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-solutions-small-business .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-solutions-small-business .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-solutions-small-business .k-mint{color:#28FEB4}
.k-site-solutions-small-business .k-red{color:#F84C77}
.k-site-solutions-small-business .k-dim{color:#8A8A92}
.k-site-solutions-small-business .k-white{color:#ffffff}
.k-site-solutions-small-business .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-solutions-small-business .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-solutions-small-business .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-solutions-small-business .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-solutions-small-business .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-solutions-small-business .k-in{padding-left:2ch}
.k-site-solutions-small-business .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-solutions-small-business .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-solutions-small-business .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-solutions-small-business .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-solutions-small-business .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-solutions-small-business .k-row:last-child{border-bottom:0}
.k-site-solutions-small-business .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-solutions-small-business .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-solutions-small-business .k-job{display:flex;align-items:center;gap:12px}
.k-site-solutions-small-business .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-solutions-small-business .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-solutions-small-business .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-solutions-small-business .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-solutions-small-business .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-solutions-small-business .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-solutions-small-business .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-solutions-small-business .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-solutions-small-business .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-solutions-small-business .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-solutions-small-business .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-solutions-small-business .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-solutions-small-business .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-solutions-small-business .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-solutions-small-business .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-solutions-small-business .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-solutions-small-business .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-solutions-small-business .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-solutions-small-business .k-trace{position:relative}
.k-site-solutions-small-business .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-solutions-small-business .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-solutions-small-business .k-trace>div{position:relative;z-index:1}
.k-site-solutions-small-business .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-small-business .k-trace::before,.k-site-solutions-small-business .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-solutions-small-business .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-solutions-small-business .k-ping.is-red{border-color:#EC1F52}
.k-site-solutions-small-business .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-solutions-small-business .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-small-business .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-solutions-small-business .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-solutions-small-business .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-small-business .k-code>div,.k-site-solutions-small-business .k-job,.k-site-solutions-small-business .k-span,.k-site-solutions-small-business .k-stat,.k-site-solutions-small-business .k-table,.k-site-solutions-small-business .k-ent{animation:k-rise .5s ease both}
.k-site-solutions-small-business .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-solutions-small-business .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-solutions-small-business .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-solutions-small-business .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-solutions-small-business .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-solutions-small-business .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-solutions-small-business .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-solutions-small-business .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-solutions-small-business .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-solutions-small-business .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-solutions-small-business .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-solutions-small-business .k-job:nth-child(1){animation-delay:0ms}
.k-site-solutions-small-business .k-job:nth-child(2){animation-delay:90ms}
.k-site-solutions-small-business .k-job:nth-child(3){animation-delay:180ms}
.k-site-solutions-small-business .k-job:nth-child(4){animation-delay:270ms}
.k-site-solutions-small-business .k-job:nth-child(5){animation-delay:360ms}
.k-site-solutions-small-business .k-span:nth-child(1){animation-delay:0ms}
.k-site-solutions-small-business .k-span:nth-child(2){animation-delay:90ms}
.k-site-solutions-small-business .k-span:nth-child(3){animation-delay:180ms}
.k-site-solutions-small-business .k-span:nth-child(4){animation-delay:270ms}
.k-site-solutions-small-business .k-span:nth-child(5){animation-delay:360ms}
.k-site-solutions-small-business .k-stat:nth-child(2){animation-delay:100ms}
.k-site-solutions-small-business .k-table{animation-delay:200ms}
.k-site-solutions-small-business .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-solutions-small-business .k-ent:not(.is-on){animation-delay:250ms}
.k-site-solutions-small-business .k-join{animation:k-flow .9s linear infinite}
.k-site-solutions-small-business .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-solutions-small-business .k-live::before,.k-site-solutions-small-business .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-solutions-small-business .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-solutions-small-business .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-solutions-small-business .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-solutions-small-business .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-solutions-small-business .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-solutions-small-business .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-solutions-small-business .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-solutions-small-business .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-solutions-small-business .k-toggle{display:none}
.k-site-solutions-small-business .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-solutions-small-business .k-menu,.k-site-solutions-small-business .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-solutions-small-business .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-solutions-small-business .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-solutions-small-business .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-solutions-small-business .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-solutions-small-business .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-solutions-small-business .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-solutions-small-business .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-solutions-small-business .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-solutions-small-business .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-solutions-small-business .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-solutions-small-business .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-solutions-small-business .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-solutions-small-business .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-solutions-small-business .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-solutions-small-business .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-solutions-small-business .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-solutions-small-business .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-solutions-small-business .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-solutions-small-business .k-menu-links .k-mega-over{display:none}}
.k-site-solutions-small-business .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-solutions-small-business .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-solutions-small-business .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-solutions-small-business .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-solutions-small-business .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-solutions-small-business .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-solutions-small-business .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-solutions-small-business .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-solutions-small-business .k-ft-bar b{font-weight:600;color:#171717}
.k-site-solutions-small-business .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-solutions-small-business .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-solutions-small-business .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-solutions-small-business .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-solutions-small-business .k-ft-r:first-child{border-top:0}
.k-site-solutions-small-business .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-solutions-small-business .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-solutions-small-business .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-solutions-small-business .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-solutions-small-business .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-solutions-small-business .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-solutions-small-business .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-solutions-small-business .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-solutions-small-business .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-solutions-small-business .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-solutions-small-business .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-solutions-small-business .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-solutions-small-business .k-ft-mut{color:#71717A}
.k-site-solutions-small-business .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-solutions-small-business .k-ft-ic.is-ok{background:#009F68}
.k-site-solutions-small-business .k-ft-ic.is-bad{background:#EC1F52}
.k-site-solutions-small-business .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-solutions-small-business .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-solutions-small-business .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-solutions-small-business .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-solutions-small-business .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-solutions-small-business .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-solutions-small-business .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-solutions-small-business .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-solutions-small-business .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-solutions-small-business .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-solutions-small-business .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-solutions-small-business .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-solutions-small-business .k-ft-pop{display:block}}
.k-site-solutions-small-business .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-solutions-small-business .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-solutions-small-business .k-faq>summary::-webkit-details-marker{display:none}
.k-site-solutions-small-business .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-solutions-small-business .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-solutions-small-business .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-solutions-small-business .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-solutions-small-business .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-solutions-small-business .k-pm-side{display:flex}
.k-site-solutions-small-business .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-solutions-small-business .k-acc-item{flex:0 0 94px}
.k-site-solutions-small-business .k-acc-item.is-open{flex:1 1 0}
.k-site-solutions-small-business .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-solutions-small-business .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-solutions-small-business .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-solutions-small-business .k-acc-body{flex:1;padding:32px}
.k-site-solutions-small-business .k-acc-media{flex:1;min-height:300px}
.k-site-solutions-small-business .k-acc-top{flex-direction:column}
.k-site-solutions-small-business .k-side{display:flex}
.k-site-solutions-small-business .k-join{display:block}
.k-site-solutions-small-business .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-solutions-small-business .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-solutions-small-business .k-vid-anchor{position:sticky;top:0;z-index:100;height:0}
.k-site-solutions-small-business .k-vid{position:absolute;top:0;left:0;right:0;height:100vh;height:100dvh;box-sizing:border-box;display:flex;align-items:center;justify-content:center;padding:72px 24px 24px;animation:k-fade .2s ease}
.k-site-solutions-small-business .k-vid-bg{position:absolute;inset:0;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.8);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:pointer}
.k-site-solutions-small-business .k-vid-box{position:relative;width:100%;max-width:960px}
.k-site-solutions-small-business .k-vid-x{position:absolute;top:-52px;right:0;display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid #2B2A32;border-radius:4px;background:#0F1011;color:#ffffff;cursor:pointer}
.k-site-solutions-small-business .k-vid-frame{position:relative;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:18px;aspect-ratio:16/9;box-sizing:border-box;padding:24px;border:1px solid #2B2A32;border-radius:12px;background:radial-gradient(ellipse 60% 55% at 50% 110%,rgba(236,31,82,.28) 0%,transparent 100%),#0F1011;box-shadow:0 30px 80px rgba(0,0,0,.5);text-align:center}
.k-site-solutions-small-business .k-vid-play{display:inline-flex;align-items:center;justify-content:center;width:84px;height:84px;border-radius:50%;background:#28FEB4;color:#08090A;text-decoration:none}
.k-site-solutions-small-business .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-solutions-small-business .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-solutions-small-business .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-solutions-small-business .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-solutions-small-business .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-solutions-small-business .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-solutions-small-business .k-ck-sw.is-on{background:#171717}
.k-site-solutions-small-business .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-solutions-small-business .k-ck-sw:focus-visible,.k-site-solutions-small-business .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-solutions-small-business .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-solutions-small-business .k-ck-btn:hover{background:#F4F4F6}
.k-site-solutions-small-business .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-solutions-small-business .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-solutions-small-business .k-ck,.k-site-solutions-small-business .k-ck-sw,.k-site-solutions-small-business .k-ck-sw::after{animation:none;transition:none}}
</style>
