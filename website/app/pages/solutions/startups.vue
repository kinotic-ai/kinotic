<script setup lang="ts">
// Ported from the "Solutions - Startups" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Kinotic for Startups — Build on a foundation you can explain', description: 'Answer the questions real users bring—who can use it, where information lives, who responds when something breaks—while your product is still taking shape.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-solutions-startups">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteVideoModal />
<SiteNav />

<div style="background: #F9F9F9">
<section id="home" style="padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(20px, 2.6cqi, 32px)) clamp(12px, 1.9cqi, 24px) 0">
<div style="position: relative; overflow: hidden; box-sizing: border-box; display: flex; align-items: center; min-height: clamp(400px, 40cqi, 540px); border-radius: clamp(16px, 2cqi, 28px); background: #CDF8E6">
<svg class="k-sol-art" aria-hidden="true" viewBox="0 0 496 410" fill="none"><path d="M247.534 178L465.068 270.798L247.534 363.597L30 270.798L247.534 178Z" fill="#D9F9EC" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M465.069 294.538L247.535 387.336V363.597L465.069 270.799V294.538Z" fill="#BEF6E0" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M30 294.538V270.799L247.534 363.597V387.336L30 294.538Z" fill="#A4E2CA" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M245.139 211.012L247.535 209.979L249.931 211.012M238.431 213.905L233.639 215.971M226.931 218.863L222.139 220.929M215.431 223.822L210.639 225.887M203.931 228.78L199.139 230.846M192.431 233.738L187.639 235.804M180.931 238.697L176.139 240.762M169.431 243.655L164.639 245.721M157.931 248.613L153.139 250.679M146.431 253.572L141.639 255.637M134.931 258.53L130.139 260.596M123.431 263.488L118.639 265.554M111.931 268.447L109.535 269.479L111.931 270.512M118.639 273.405L123.431 275.471M130.139 278.363L134.931 280.429M141.639 283.322L146.431 285.387M153.139 288.28L157.931 290.346M164.639 293.238L169.431 295.304M176.139 298.197L180.931 300.262M187.639 303.155L192.431 305.221M199.139 308.113L203.931 310.179M210.639 313.072L215.431 315.137M222.139 318.03L226.931 320.096M233.639 322.988L238.431 325.054M245.139 327.947L247.535 328.979L249.931 327.947M256.639 325.054L261.431 322.988M268.139 320.096L272.931 318.03M279.639 315.137L284.431 313.072M291.139 310.179L295.931 308.113M302.639 305.221L307.431 303.155M314.139 300.262L318.931 298.197M325.639 295.304L330.431 293.238M337.139 290.346L341.931 288.28M348.639 285.387L353.431 283.321M360.139 280.429L364.931 278.363M371.639 275.471L376.431 273.405M383.139 270.512L385.535 269.479L383.139 268.447M376.431 265.554L371.639 263.488M364.931 260.596L360.139 258.53M353.431 255.637L348.639 253.572M341.931 250.679L337.139 248.613M330.431 245.721L325.639 243.655M318.931 240.762L314.139 238.697M307.431 235.804L302.639 233.738M295.931 230.846L291.139 228.78M284.431 225.887L279.639 223.821M272.931 220.929L268.139 218.863M261.431 215.971L256.639 213.905" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M144.695 230.219V286.273" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.6"></path><path d="M286 269.738L247 286.186V159.633L286 143.186V269.738Z" fill="#CDF8E6"></path><path d="M208 269.764V143.186L247 159.607V286.186L208 269.764Z" fill="#A4E2CA"></path><path d="M208.23 142.904V270.104L246.999 286.273L285.767 270.104V142.904L246.999 159.074L208.23 142.904Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.75"></path><path d="M247 159.074V286.273" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.75"></path><path d="M246.999 126.735L285.767 142.904L246.999 159.074L208.23 142.904L246.999 126.735Z" fill="#E9FDF5" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.75"></path><path d="M389 269.738L350 286.186V81.6331L389 65.1855V269.738Z" fill="#CDF8E6"></path><path d="M311 269.764V65.1855L350 81.6073V286.186L311 269.764Z" fill="#A4E2CA"></path><path d="M310.539 65.291V270.104L349.308 286.273L388.076 270.104V65.291L349.308 81.4604L310.539 65.291Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M349.309 81.4604V286.273" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M349.308 49.1216L388.076 65.291L349.308 81.4604L310.539 65.291L349.308 49.1216Z" fill="#E9FDF5" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M183 270.048L144 286.186V229.323L183 213.186V270.048Z" fill="#CDF8E6"></path><path d="M106 270.077V213.186L144 229.294V286.186L106 270.077Z" fill="#A4E2CA"></path><path d="M106 213.121L106 270.223L144.5 285.992L183 270.223V213.121L144.5 228.89L106 213.121Z" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M144.5 228.89V285.5" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M144.5 197.352L183 213.121L144.5 228.89L106 213.121L144.5 197.352Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.85"></path><path d="M142 213.5C142 213.5 142.007 212.937 142.038 211.889M346.5 62C346.5 62 346.402 61.4348 346.155 60.4372M142.345 205.199C142.406 204.177 142.477 203.073 142.561 201.896M143.108 195.259C143.208 194.187 143.318 193.079 143.437 191.94M144.204 185.313C144.341 184.235 144.487 183.139 144.642 182.025M145.637 175.437C145.814 174.35 146.001 173.252 146.196 172.146M147.441 165.615C147.663 164.532 147.894 163.444 148.134 162.353M149.666 155.876C149.939 154.802 150.222 153.728 150.514 152.654M152.384 146.264C152.717 145.204 153.061 144.148 153.416 143.098M155.692 136.84C156.099 135.802 156.517 134.774 156.948 133.756M159.724 127.705C160.222 126.705 160.733 125.719 161.26 124.749M164.657 119.034C165.27 118.095 165.899 117.178 166.546 116.284M170.725 111.11C171.474 110.283 172.244 109.486 173.033 108.72M178.132 104.44C178.582 104.117 179.038 103.804 179.5 103.5C179.973 103.189 180.444 102.893 180.915 102.611M186.789 99.7899C187.838 99.4085 188.88 99.0936 189.916 98.8415M196.397 98.0474C197.497 98.0436 198.586 98.1053 199.664 98.2277M206.038 99.6614C207.068 100.007 208.085 100.402 209.089 100.843M214.854 103.932C215.772 104.512 216.676 105.125 217.565 105.768M222.659 109.878C223.473 110.604 224.272 111.35 225.054 112.11M229.573 116.848C230.304 117.671 231.016 118.5 231.708 119.331M235.753 124.483C236.418 125.381 237.058 126.269 237.671 127.141M241.304 132.585C241.925 133.564 242.499 134.497 243.025 135.371M246.256 141.06C246.746 141.983 247 142.5 247 142.5C247 142.5 247.068 141.948 247.207 140.92M248.127 134.669C248.28 133.694 248.449 132.64 248.635 131.515M249.731 125.176C249.913 124.168 250.105 123.127 250.307 122.056M251.542 115.762C251.749 114.748 251.963 113.715 252.186 112.665M253.561 106.417C253.796 105.392 254.037 104.355 254.285 103.309M255.814 97.1059C256.077 96.0779 256.347 95.0438 256.623 94.005M258.325 87.8484C258.617 86.8302 258.916 85.81 259.222 84.789M261.123 78.6882C261.452 77.6759 261.787 76.6653 262.129 75.6573M264.264 69.6391C264.636 68.6361 265.015 67.6382 265.401 66.6467M267.822 60.7335C268.243 59.7555 268.672 58.7866 269.108 57.8281M271.885 52.075C272.378 51.1139 272.879 50.1673 273.388 49.2366M276.626 43.7346C277.203 42.8245 277.79 41.9357 278.386 41.0701M282.246 35.9768C282.936 35.1535 283.638 34.3616 284.352 33.6032M289.047 29.2594C289.89 28.5917 290.748 27.9705 291.62 27.3988M297.295 24.4884C298.292 24.1143 299.306 23.8034 300.338 23.5592M306.664 22.9224C307.701 22.9544 308.754 23.0517 309.823 23.2175M315.97 24.8757C316.477 25.0689 316.987 25.2769 317.5 25.5001C318 25.7175 318.492 25.9412 318.975 26.1709M324.596 29.3251C325.51 29.9238 326.388 30.5442 327.23 31.1826M332.09 35.4178C332.865 36.1912 333.6 36.9773 334.298 37.7711M338.24 42.8722C338.86 43.7861 339.436 44.6963 339.971 45.5956M342.95 51.3167C343.419 52.3568 343.831 53.3528 344.193 54.2895" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.55"></path><path d="M144.385 215.78C147.358 215.78 149.769 213.367 149.769 210.39C149.769 207.413 147.358 205 144.385 205C141.411 205 139 207.413 139 210.39C139 213.367 141.411 215.78 144.385 215.78Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M247.385 145.78C250.358 145.78 252.769 143.367 252.769 140.39C252.769 137.413 250.358 135 247.385 135C244.411 135 242 137.413 242 140.39C242 143.367 244.411 145.78 247.385 145.78Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path><path d="M347.385 67.7796C350.358 67.7796 352.769 65.3665 352.769 62.3898C352.769 59.4131 350.358 57 347.385 57C344.411 57 342 59.4131 342 62.3898C342 65.3665 344.411 67.7796 347.385 67.7796Z" fill="white" stroke-width="1.39997" stroke-linecap="round" stroke-linejoin="round" stroke="#009F68" stroke-opacity="0.9"></path></svg>
<div style="position: relative; box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); width: 100%; padding-top: clamp(48px, 6cqi, 84px); padding-bottom: clamp(48px, 6cqi, 84px)">
<div style="max-width: 640px">
<p class="k-sol-eye">Kinotic for startups</p>
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(36px, 4.7cqi, 62px); line-height: 1.05; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Build your product on a foundation <span class="k-serif">you can explain.</span></h1>
<p style="margin: 22px 0 0; max-width: 580px; font-family: var(--font-display); font-weight: 400; font-size: clamp(17px, 1.6cqi, 19px); line-height: 1.45; letter-spacing: -0.01em; color: #2B2A32; text-wrap: pretty">The product earns the customer. The foundation helps you operate it. Kinotic brings core application capabilities together so your team can focus on the workflow that makes your business different.</p>
<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 12px 24px; margin-top: 36px">
<NuxtLink class="k-btn" to="/" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 48px; padding: 0 26px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #171717; color: #ffffff">Evaluate your first application <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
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
<h2 style="margin: 0 auto; max-width: 900px; font-family: var(--font-display); font-weight: 600; font-size: clamp(28px, 3.75cqi, 48px); line-height: 1.1; letter-spacing: -0.03em; color: #ffffff; text-wrap: balance"><span style="display: block">Your first users</span><span class="k-serif" style="display: block; color: #28FEB4">change the questions.</span></h2>
<p style="margin: 32px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.4; color: #BDC1C9; text-wrap: pretty">The demo answers what the product could do. Real users ask who can use it, where information lives, and who responds when something goes wrong. Answer those questions while the product is still taking shape.</p>
<div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 180px), 1fr)); max-width: 858px; margin: clamp(32px, 4cqi, 46px) auto 0; border: 1px solid #45444A; border-radius: 12px; overflow: hidden"><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">01</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Who can use it?</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">02</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Where does information live?</div></div><div style="min-width: 0; box-sizing: border-box; padding: 28px 28px 30px; text-align: left; background: rgba(0,0,0,0.25); box-shadow: 1px 0 0 #45444A, 0 1px 0 #45444A"><div style="font-family: var(--font-mono); font-size: 12px; color: #28FEB4">03</div><div style="margin-top: 14px; font-family: var(--font-display); font-weight: 500; font-size: 20px; line-height: 1.25; color: #ffffff">Who responds when something goes wrong?</div></div></div>
</div>
</div>
</section>

<section id="capabilities" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px)">
<div :ref="ui.ftRef" style="display: flex; flex-direction: column; gap: 24px">
<article class="k-ft" :class="ui.f0">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>acme</span><span>/</span><span>invoicing</span><span>/</span><b>Application</b></div><div class="k-ft-body"><div class="k-ft-h"><span>invoicing</span><span class="k-ft-chip is-info">Application</span></div><div class="k-ft-tbl"><div class="k-ft-r is-head"><span class="is-wide">In the application</span><span class="is-fit">Kind</span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">Customer</span></span><span class="is-fit"><span class="k-ft-chip">Entity</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">Invoice</span></span><span class="is-fit"><span class="k-ft-chip">Entity</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">Payment</span></span><span class="is-fit"><span class="k-ft-chip">Entity</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">BillingService</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Service</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">ReminderService</span></span><span class="is-fit"><span class="k-ft-chip is-ok">Service</span></span></div><div class="k-ft-r"><span class="is-wide"><span class="k-ft-mono">web</span></span><span class="is-fit"><span class="k-ft-chip is-info">Project</span></span></div></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">01</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Keep the application model visible.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Give the team a shared view of its entities, services, and projects. A clear foundation makes the next engineering decision easier to discuss and review.</p>
</div>
</article>
<article class="k-ft" :class="ui.f1">
<div class="k-ft-stage is-mint" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>invoicing</span><span>/</span><span>Deployments</span><span>/</span><b>Job</b></div><div class="k-ft-body"><div class="k-ft-h"><span>acme/invoicing</span><span class="k-ft-chip is-info">Default branch: main</span></div><div class="k-ft-field"><span><span class="k-ft-mono" style="color: #171717">7c2e4b1</span>&nbsp; Add late-fee rule</span><span style="flex: 1 1 0"></span><span style="color: #171717">main</span></div><div class="k-ft-tbl"><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Push received</span><span class="is-fit"><span class="k-ft-mono">main</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Synchronize entities</span><span class="is-fit"><span class="k-ft-mono">9s</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-ok"><svg viewBox="0 0 10 10" width="8" height="8" fill="none" stroke="#ffffff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 5.2l2 2 4-4.4"></path></svg></span></span><span class="is-wide">Build service</span><span class="is-fit"><span class="k-ft-mono">41s</span></span></div><div class="k-ft-r"><span class="is-fit"><span class="k-ft-ic is-run"></span></span><span class="is-wide"><b style="font-weight: 600">Update runtime</b></span><span class="is-fit"><span class="k-ft-mono">…</span></span></div></div><div class="k-ft-field"><span>Application</span><span style="flex: 1 1 0"></span><span style="color: #171717">invoicing</span></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">02</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Make deployment part of the workflow.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Use Kinotic’s documented repository and deployment path so a release has a known route from source to application. Understand the supported workflow before fitting it to your team’s release process.</p>
</div>
</article>
<article class="k-ft" :class="ui.f2">
<div class="k-ft-stage" aria-hidden="true">
<div class="k-ft-win"><div class="k-ft-bar"><span>invoicing</span><span>/</span><b>Summary</b></div><div class="k-ft-body"><div class="k-ft-h"><span>Application summary</span><span class="k-ft-chip is-ok">Running</span></div><div class="k-ft-field"><span>Runs on</span><span style="flex: 1 1 0"></span><span style="color: #171717">Managed setup</span></div><div class="k-ft-field"><span>Deployed from</span><span style="flex: 1 1 0"></span><span style="color: #171717"><span class="k-ft-mono">7c2e4b1</span> on main</span></div><div class="k-ft-field"><span>Identity path</span><span style="flex: 1 1 0"></span><span style="color: #171717">OpenID Connect sign-in</span></div><div class="k-ft-pop-h" style="margin: 2px 0 -2px">Operational records</div><div class="k-ft-tbl"><div class="k-ft-r"><span class="is-wide">Logs</span><span class="is-fit"><span class="k-ft-chip is-ok">Available</span></span></div><div class="k-ft-r"><span class="is-wide">Traces</span><span class="is-fit"><span class="k-ft-chip is-ok">Available</span></span></div><div class="k-ft-r"><span class="is-wide">Metrics</span><span class="is-fit"><span class="k-ft-chip is-ok">Available</span></span></div></div></div></div>
</div>
<div class="k-ft-copy">
<p class="k-ft-eye">03</p>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; font-size: 24px; letter-spacing: -0.01em; text-wrap: balance">Bring evidence to the next conversation.</h3>
<p style="margin: 12px 0 0; font-family: var(--font-body); font-size: 16px; line-height: 1.45; color: #45444A">Show how the application runs, which identity path it uses, and what operational records are available. Match those facts against customer requirements instead of relying on a generic security claim.</p>
</div>
</article>
</div>
<p style="margin: 20px 0 0; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.04em; color: #6B6B73">Explanatory illustrations, not product screenshots.</p>
</div>
</section>

<section id="walkthrough" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; align-items: center; gap: 40px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 320px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(32px, 4.1cqi, 52px); line-height: 1.12; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Start with <span class="k-serif">one product workflow.</span></h2>
<p style="margin: 20px 0 0; max-width: 440px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #45444A">Choose a representative capability. Define its users, data, access cases, operating requirements, and owner. Evaluate it against the current platform, then decide whether to extend.</p>
</div>
<div style="flex: 1.6 1 480px; min-width: 0; display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 250px), 1fr)); gap: 1px; border: 1px solid #E3E3EA; border-radius: var(--radius-xl); background: #E3E3EA; overflow: hidden">
<div style="min-width: 0; box-sizing: border-box; padding: 26px 24px; background: #ffffff">
<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"></path><path d="M16 3.128a4 4 0 0 1 0 7.744"></path><path d="M22 21v-2a4 4 0 0 0-3-3.87"></path><circle cx="9" cy="7" r="4"></circle></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Users</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Who the capability is for.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 26px 24px; background: #ffffff">
<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><ellipse cx="12" cy="5" rx="9" ry="3"></ellipse><path d="M3 5v14a9 3 0 0 0 18 0V5"></path><path d="M3 12a9 3 0 0 0 18 0"></path></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Data</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">What information it holds and where that lives.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 26px 24px; background: #ffffff">
<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><circle cx="12" cy="16" r="1"></circle><rect x="3" y="10" width="18" height="12" rx="2"></rect><path d="M7 10V7a5 5 0 0 1 10 0v3"></path></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Access cases</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Who can see or change what.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 26px 24px; background: #ffffff">
<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="m12 14 4-4"></path><path d="M3.34 19a10 10 0 1 1 17.32 0"></path></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Operating requirements</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">What has to hold while it runs.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 26px 24px; background: #ffffff">
<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="m16 11 2 2 4-4"></path><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"></path><circle cx="9" cy="7" r="4"></circle></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Owner</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Who is accountable for it.</p>
</div>
<div style="min-width: 0; box-sizing: border-box; padding: 26px 24px; background: #ffffff">
<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#087A58" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="display: block"><path d="M12 3v18"></path><path d="m19 8 3 8a5 5 0 0 1-6 0zV7"></path><path d="M3 7h1a17 17 0 0 0 8-2 17 17 0 0 0 8 2h1"></path><path d="m5 8 3 8a5 5 0 0 1-6 0zV7"></path><path d="M7 21h10"></path></svg>
<h3 style="margin: 0; font-family: var(--font-display); font-weight: 500; line-height: 1.2; color: #171717; margin-top: 14px; font-size: 20px">Decide</h3>
<p style="margin: 8px 0 0; font-family: var(--font-body); font-size: 15px; line-height: 1.45; color: #45444A">Evaluate it against the current platform, then decide whether to extend.</p>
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
<summary><span>Will Kinotic make our company compliant?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>No platform alone establishes compliance. Kinotic’s capabilities must be assessed alongside your configuration, application, infrastructure, policies, and contractual obligations.</p>
</details>
<details class="k-faq">
<summary><span>Should we migrate the whole product?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>Begin with a bounded workload and a realistic migration assessment. A new workflow or new product can be a better first evaluation than a critical system with a fixed deadline.</p>
</details>
<details class="k-faq">
<summary><span>Can we start without a platform team?</span><svg class="k-faq-ch" viewBox="0 0 16 16" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3.500 6l4.500 4.500L12.500 6"></path></svg></summary>
<p>You can explore the documented managed or local setup without building a platform yourself. You still need someone accountable for the application, its configuration, and its operation.</p>
</details>
</div>
</div>
</section>

</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Make the foundation</span><span class="k-serif" style="display: block">part of the product decision.</span></h2>
<p style="margin: 24px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #AFAFB4; text-wrap: balance">Bring one application and its requirements. We will help you assess the fit.</p>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 16px; margin-top: 36px">
<NuxtLink class="k-btn" to="/" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; padding: 0 24px; border-radius: var(--radius-sm); font-family: var(--font-mono); font-size: 14px; text-decoration: none; background: #ffffff; color: #171717">Discuss an evaluation <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></NuxtLink>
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
.k-site-solutions-startups .k-sol-art{display:none;position:absolute;top:50%;right:max(clamp(-40px,-1cqi,0px),calc(50% - 629px));width:min(46%,560px);height:auto;transform:translateY(-46%);pointer-events:none}
.k-site-solutions-startups .k-sol-eye{margin:0 0 18px;font-family:var(--font-display);font-size:clamp(17px,1.6cqi,20px);letter-spacing:-.01em;color:#087A58}
.k-site-solutions-startups .k-demo{display:flex;flex-direction:column;gap:8px;margin-top:14px;font-family:var(--font-mono);font-size:12px;line-height:1.5}
.k-site-solutions-startups .k-demo>span{display:flex;gap:10px;padding:8px 10px;border-radius:6px;white-space:nowrap;overflow:hidden}
.k-site-solutions-startups .k-demo>span>i{flex:none;font-style:normal;color:#8A8A92}
.k-site-solutions-startups .k-demo>.is-code{background:#0F1011;color:#E3E3EA}
.k-site-solutions-startups .k-demo>.is-run{border:1px solid rgba(0,159,104,.4);background:#F4FFFB;color:#075E45}
@container kpage (min-width: 860px){.k-site-solutions-startups .k-sol-art{display:block}}
.k-site-solutions-startups .k-hero-art{display:none;position:absolute;width:clamp(170px,18cqi,250px);height:auto;pointer-events:none}
@container kpage (min-width: 981px){.k-site-solutions-startups .k-hero-art{display:block}}
.k-site-solutions-startups .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-solutions-startups .k-soc:hover{opacity:1}
.k-site-solutions-startups .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-solutions-startups a{color:#EC1F52}
.k-site-solutions-startups a:hover{color:#D31346}
.k-site-solutions-startups .k-page{container-type:inline-size;container-name:kpage}
.k-site-solutions-startups .k-page a:focus-visible,.k-site-solutions-startups .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-solutions-startups .k-btn{transition:filter .15s ease}
.k-site-solutions-startups .k-btn:hover{filter:brightness(1.12)}
.k-site-solutions-startups .k-link:hover,.k-site-solutions-startups .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-solutions-startups .k-card{transition:box-shadow .15s ease}
.k-site-solutions-startups .k-ai{transition:background-color .15s ease}
.k-site-solutions-startups .k-ai:hover{background:#F3F3F4 !important}
.k-site-solutions-startups .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-solutions-startups .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-solutions-startups .k-ai-tab:hover{background:#F9F9F9}
.k-site-solutions-startups .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-solutions-startups .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-solutions-startups .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-solutions-startups .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-solutions-startups .k-page section[id]{scroll-margin-top:120px}
.k-site-solutions-startups .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-solutions-startups .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-solutions-startups .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-solutions-startups .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-solutions-startups .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-solutions-startups .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-solutions-startups .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-solutions-startups .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-solutions-startups .k-logo{display:block}
.k-site-solutions-startups .k-logo-light{display:none}
.k-site-solutions-startups .k-logo-dark{display:block}
.k-site-solutions-startups .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-solutions-startups .k-nav-link,.k-site-solutions-startups .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-solutions-startups .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-solutions-startups .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-solutions-startups .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-solutions-startups .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-solutions-startups .k-menu.is-open{display:flex}
.k-site-solutions-startups .k-menu-links{display:flex;flex-direction:column}
.k-site-solutions-startups .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-solutions-startups .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-solutions-startups .k-dd-chev{transition:transform .15s ease}
.k-site-solutions-startups .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-solutions-startups .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-solutions-startups .k-dd.is-open .k-dd-panel{display:flex}
.k-site-solutions-startups .k-mega-col{display:flex;flex-direction:column}
.k-site-solutions-startups .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-solutions-startups .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-solutions-startups .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-solutions-startups .k-mega-feat{display:none}
.k-site-solutions-startups .k-mega-img{height:170px;border-radius:14px}
.k-site-solutions-startups .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-solutions-startups .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-solutions-startups .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-solutions-startups .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-solutions-startups .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-solutions-startups .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-solutions-startups .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-solutions-startups .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-startups .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-solutions-startups .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-solutions-startups .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-solutions-startups .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-solutions-startups .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-solutions-startups .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-solutions-startups .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-solutions-startups .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-solutions-startups .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-solutions-startups .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-solutions-startups .k-acc-ico{flex:none;color:#28FEB4}
.k-site-solutions-startups .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-solutions-startups .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-solutions-startups .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-solutions-startups .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-solutions-startups .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-solutions-startups .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-solutions-startups .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-solutions-startups .k-mint{color:#28FEB4}
.k-site-solutions-startups .k-red{color:#F84C77}
.k-site-solutions-startups .k-dim{color:#8A8A92}
.k-site-solutions-startups .k-white{color:#ffffff}
.k-site-solutions-startups .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-solutions-startups .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-solutions-startups .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-solutions-startups .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-solutions-startups .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-solutions-startups .k-in{padding-left:2ch}
.k-site-solutions-startups .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-solutions-startups .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-solutions-startups .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-solutions-startups .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-solutions-startups .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-solutions-startups .k-row:last-child{border-bottom:0}
.k-site-solutions-startups .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-solutions-startups .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-solutions-startups .k-job{display:flex;align-items:center;gap:12px}
.k-site-solutions-startups .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-solutions-startups .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-solutions-startups .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-solutions-startups .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-solutions-startups .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-solutions-startups .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-solutions-startups .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-solutions-startups .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-solutions-startups .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-solutions-startups .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-solutions-startups .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-solutions-startups .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-solutions-startups .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-solutions-startups .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-solutions-startups .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-solutions-startups .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-solutions-startups .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-solutions-startups .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-solutions-startups .k-trace{position:relative}
.k-site-solutions-startups .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-solutions-startups .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-solutions-startups .k-trace>div{position:relative;z-index:1}
.k-site-solutions-startups .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-startups .k-trace::before,.k-site-solutions-startups .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-solutions-startups .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-solutions-startups .k-ping.is-red{border-color:#EC1F52}
.k-site-solutions-startups .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-solutions-startups .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-startups .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-solutions-startups .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-solutions-startups .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-solutions-startups .k-code>div,.k-site-solutions-startups .k-job,.k-site-solutions-startups .k-span,.k-site-solutions-startups .k-stat,.k-site-solutions-startups .k-table,.k-site-solutions-startups .k-ent{animation:k-rise .5s ease both}
.k-site-solutions-startups .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-solutions-startups .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-solutions-startups .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-solutions-startups .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-solutions-startups .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-solutions-startups .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-solutions-startups .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-solutions-startups .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-solutions-startups .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-solutions-startups .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-solutions-startups .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-solutions-startups .k-job:nth-child(1){animation-delay:0ms}
.k-site-solutions-startups .k-job:nth-child(2){animation-delay:90ms}
.k-site-solutions-startups .k-job:nth-child(3){animation-delay:180ms}
.k-site-solutions-startups .k-job:nth-child(4){animation-delay:270ms}
.k-site-solutions-startups .k-job:nth-child(5){animation-delay:360ms}
.k-site-solutions-startups .k-span:nth-child(1){animation-delay:0ms}
.k-site-solutions-startups .k-span:nth-child(2){animation-delay:90ms}
.k-site-solutions-startups .k-span:nth-child(3){animation-delay:180ms}
.k-site-solutions-startups .k-span:nth-child(4){animation-delay:270ms}
.k-site-solutions-startups .k-span:nth-child(5){animation-delay:360ms}
.k-site-solutions-startups .k-stat:nth-child(2){animation-delay:100ms}
.k-site-solutions-startups .k-table{animation-delay:200ms}
.k-site-solutions-startups .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-solutions-startups .k-ent:not(.is-on){animation-delay:250ms}
.k-site-solutions-startups .k-join{animation:k-flow .9s linear infinite}
.k-site-solutions-startups .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-solutions-startups .k-live::before,.k-site-solutions-startups .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-solutions-startups .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-solutions-startups .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-solutions-startups .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-solutions-startups .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-solutions-startups .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-solutions-startups .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-solutions-startups .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-solutions-startups .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-solutions-startups .k-toggle{display:none}
.k-site-solutions-startups .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-solutions-startups .k-menu,.k-site-solutions-startups .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-solutions-startups .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-solutions-startups .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-solutions-startups .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-solutions-startups .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-solutions-startups .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-solutions-startups .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-solutions-startups .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-solutions-startups .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-solutions-startups .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-solutions-startups .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-solutions-startups .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-solutions-startups .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-solutions-startups .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-solutions-startups .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-solutions-startups .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-solutions-startups .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-solutions-startups .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-solutions-startups .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-solutions-startups .k-menu-links .k-mega-over{display:none}}
.k-site-solutions-startups .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-solutions-startups .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-solutions-startups .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-solutions-startups .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-solutions-startups .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-solutions-startups .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-solutions-startups .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-solutions-startups .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-solutions-startups .k-ft-bar b{font-weight:600;color:#171717}
.k-site-solutions-startups .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-solutions-startups .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-solutions-startups .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-solutions-startups .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-solutions-startups .k-ft-r:first-child{border-top:0}
.k-site-solutions-startups .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-solutions-startups .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-solutions-startups .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-solutions-startups .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-solutions-startups .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-solutions-startups .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-solutions-startups .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-solutions-startups .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-solutions-startups .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-solutions-startups .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-solutions-startups .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-solutions-startups .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-solutions-startups .k-ft-mut{color:#71717A}
.k-site-solutions-startups .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-solutions-startups .k-ft-ic.is-ok{background:#009F68}
.k-site-solutions-startups .k-ft-ic.is-bad{background:#EC1F52}
.k-site-solutions-startups .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-solutions-startups .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-solutions-startups .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-solutions-startups .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-solutions-startups .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-solutions-startups .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-solutions-startups .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-solutions-startups .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-solutions-startups .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-solutions-startups .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-solutions-startups .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-solutions-startups .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-solutions-startups .k-ft-pop{display:block}}
.k-site-solutions-startups .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-solutions-startups .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-solutions-startups .k-faq>summary::-webkit-details-marker{display:none}
.k-site-solutions-startups .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-solutions-startups .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-solutions-startups .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-solutions-startups .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-solutions-startups .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-solutions-startups .k-pm-side{display:flex}
.k-site-solutions-startups .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-solutions-startups .k-acc-item{flex:0 0 94px}
.k-site-solutions-startups .k-acc-item.is-open{flex:1 1 0}
.k-site-solutions-startups .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-solutions-startups .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-solutions-startups .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-solutions-startups .k-acc-body{flex:1;padding:32px}
.k-site-solutions-startups .k-acc-media{flex:1;min-height:300px}
.k-site-solutions-startups .k-acc-top{flex-direction:column}
.k-site-solutions-startups .k-side{display:flex}
.k-site-solutions-startups .k-join{display:block}
.k-site-solutions-startups .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-solutions-startups .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-solutions-startups .k-vid-anchor{position:sticky;top:0;z-index:100;height:0}
.k-site-solutions-startups .k-vid{position:absolute;top:0;left:0;right:0;height:100vh;height:100dvh;box-sizing:border-box;display:flex;align-items:center;justify-content:center;padding:72px 24px 24px;animation:k-fade .2s ease}
.k-site-solutions-startups .k-vid-bg{position:absolute;inset:0;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.8);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:pointer}
.k-site-solutions-startups .k-vid-box{position:relative;width:100%;max-width:960px}
.k-site-solutions-startups .k-vid-x{position:absolute;top:-52px;right:0;display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid #2B2A32;border-radius:4px;background:#0F1011;color:#ffffff;cursor:pointer}
.k-site-solutions-startups .k-vid-frame{position:relative;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:18px;aspect-ratio:16/9;box-sizing:border-box;padding:24px;border:1px solid #2B2A32;border-radius:12px;background:radial-gradient(ellipse 60% 55% at 50% 110%,rgba(236,31,82,.28) 0%,transparent 100%),#0F1011;box-shadow:0 30px 80px rgba(0,0,0,.5);text-align:center}
.k-site-solutions-startups .k-vid-play{display:inline-flex;align-items:center;justify-content:center;width:84px;height:84px;border-radius:50%;background:#28FEB4;color:#08090A;text-decoration:none}
.k-site-solutions-startups .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-solutions-startups .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-solutions-startups .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-solutions-startups .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-solutions-startups .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-solutions-startups .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-solutions-startups .k-ck-sw.is-on{background:#171717}
.k-site-solutions-startups .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-solutions-startups .k-ck-sw:focus-visible,.k-site-solutions-startups .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-solutions-startups .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-solutions-startups .k-ck-btn:hover{background:#F4F4F6}
.k-site-solutions-startups .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-solutions-startups .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-solutions-startups .k-ck,.k-site-solutions-startups .k-ck-sw,.k-site-solutions-startups .k-ck-sw::after{animation:none;transition:none}}
</style>
