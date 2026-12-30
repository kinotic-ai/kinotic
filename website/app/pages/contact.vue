<script setup lang="ts">
// Ported from the "Contact" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Contact Kinotic', description: 'Get in touch with the Kinotic team to request a demo, discuss your application or explore Kinotic Enterprise, or find us on GitHub, YouTube, X and LinkedIn.' })

const ui = useSitePage()

const form = reactive({ firstName: '', lastName: '', email: '', company: '', message: '' })

// Submissions go to the "Kinotic Website Contact" form in HubSpot (portal 248135517).
const HUBSPOT_PORTAL_ID = '248135517'
const HUBSPOT_FORM_ID = '429642ed-24f2-423b-8f77-a71681eb1ada'

const status = ref<'idle' | 'sending' | 'sent' | 'error'>('idle')

const sendMessage = async () => {
  if (status.value === 'sending') return
  status.value = 'sending'
  const hutk = document.cookie.match(/(?:^|; )hubspotutk=([^;]+)/)?.[1]
  try {
    const res = await fetch(`https://api.hsforms.com/submissions/v3/integration/submit/${HUBSPOT_PORTAL_ID}/${HUBSPOT_FORM_ID}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        fields: [
          { objectTypeId: '0-1', name: 'firstname', value: form.firstName },
          { objectTypeId: '0-1', name: 'lastname', value: form.lastName },
          { objectTypeId: '0-1', name: 'email', value: form.email },
          { objectTypeId: '0-1', name: 'company', value: form.company },
          { objectTypeId: '0-1', name: 'message', value: form.message },
        ],
        context: { pageUri: window.location.href, pageName: document.title, ...(hutk ? { hutk } : {}) },
      }),
    })
    if (!res.ok) throw new Error(`HubSpot returned ${res.status}`)
    status.value = 'sent'
  } catch (err) {
    console.error(err)
    status.value = 'error'
  }
}
</script>

<template>
  <div class="k-site-contact">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteVideoModal />
<SiteNav />

<div style="background: #F9F9F9">
<section id="home" style="padding: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(20px, 2.6cqi, 32px)) clamp(12px, 1.9cqi, 24px) 0; isolation: isolate">
<div class="k-grain" style="box-sizing: border-box; padding: clamp(40px, 5.6cqi, 76px) clamp(16px, 4cqi, 52px); border: 1px solid #2B2A32; border-radius: clamp(16px, 2cqi, 28px); background: radial-gradient(ellipse 55% 65% at 0% 100%, rgba(31,203,148,0.5) 0%, transparent 100%), radial-gradient(ellipse 55% 75% at 100% 100%, rgba(236,31,82,0.5) 0%, transparent 100%), radial-gradient(ellipse 70% 60% at 55% 0%, rgba(60,24,33,0.7) 0%, transparent 100%), #0F1011">
<div style="box-sizing: border-box; max-width: 1036px; margin: 0 auto; display: flex; flex-wrap: wrap; align-items: flex-start; gap: 40px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 320px; min-width: 0; padding-top: clamp(8px, 4cqi, 56px)">
<p class="k-ct-eyebrow">Contact us</p>
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(38px, 4.4cqi, 60px); line-height: 1.02; letter-spacing: -0.03em; color: #ffffff">Get in touch <span class="k-serif" style="display: block">with our team</span></h1>
<ul class="k-ct-points">
<li><span class="k-ct-tick" aria-hidden="true"><svg viewBox="0 0 16 16" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3.5 8.5l3 3 6-7"></path></svg></span><span><strong>Request a demo</strong> with a personalized walkthrough of Kinotic in action.</span></li>
<li><span class="k-ct-tick" aria-hidden="true"><svg viewBox="0 0 16 16" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3.5 8.5l3 3 6-7"></path></svg></span><span><strong>Discuss your application</strong> and how it would run on Kinotic.</span></li>
<li><span class="k-ct-tick" aria-hidden="true"><svg viewBox="0 0 16 16" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3.5 8.5l3 3 6-7"></path></svg></span><span><strong>Explore Kinotic Enterprise</strong> for deployment in your own environment and commercial support.</span></li>
</ul>
</div>
<div style="flex: 1 1 380px; min-width: 0; max-width: 520px"><form class="k-ct-card" aria-label="Contact form" @submit.prevent="sendMessage">
<div v-if="status === 'sent'" class="k-ct-sent" role="status" style="padding: 24px 0"><span class="k-ct-sent-mark" aria-hidden="true"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12.5l4.5 4.5L19 7.5"></path></svg></span><p class="k-ct-label" style="margin: 0; font-size: 22px; color: #171717">Thanks, we got your message.</p><p class="k-ct-note" style="margin-top: 12px; font-size: 15px">We'll get back to you soon at {{ form.email }}.</p></div>
<template v-else>
<div class="k-ct-pair">
<label class="k-ct-field"><span class="k-ct-label">First name<span aria-hidden="true">*</span></span><input v-model.trim="form.firstName" class="k-ct-in" type="text" name="firstName" autocomplete="given-name" required></label>
<label class="k-ct-field"><span class="k-ct-label">Last name<span aria-hidden="true">*</span></span><input v-model.trim="form.lastName" class="k-ct-in" type="text" name="lastName" autocomplete="family-name" required></label>
</div>
<label class="k-ct-field"><span class="k-ct-label">Email<span aria-hidden="true">*</span></span><input v-model.trim="form.email" class="k-ct-in" type="email" name="email" autocomplete="email" required></label>
<label class="k-ct-field"><span class="k-ct-label">Company name<span aria-hidden="true">*</span></span><input v-model.trim="form.company" class="k-ct-in" type="text" name="company" autocomplete="organization" required></label>
<label class="k-ct-field"><span class="k-ct-label">Please share anything else we should know<span aria-hidden="true">*</span></span><textarea v-model.trim="form.message" class="k-ct-in k-ct-area" name="message" rows="4" required></textarea></label>
<p v-if="status === 'error'" class="k-ct-note" role="alert" style="color: #B42318">Something went wrong sending your message. Please try again, or email us at <a href="mailto:founders@kinotic.ai">founders@kinotic.ai</a>.</p>
<p class="k-ct-note">By submitting, you agree to our <NuxtLink to="/privacy-policy">privacy policy</NuxtLink>.</p>
<div class="k-ct-actions"><button type="submit" class="k-btn k-ct-sub" :disabled="status === 'sending'">{{ status === 'sending' ? 'Sending…' : 'Submit' }}</button></div>
</template>
</form></div>
</div>
</div>
</section>
</div>

<main>

<section id="find-us" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(40px, 5cqi, 64px); display: flex; flex-wrap: wrap; gap: 24px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 260px; min-width: 0"><h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.12; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Find us <span class="k-serif" style="display: block">online</span></h2></div>
<div style="flex: 2.2 1 480px; min-width: 0; border-top: 1px solid #E3E3EA"><a class="k-ct-row" href="https://github.com/kinotic-ai/kinotic"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 52px; height: 52px; border-radius: 14px; background: #0F1011"><img src="/images/site/icon-github.png" alt="" style="display: block; width: 22px; height: 22px" loading="lazy" decoding="async"></span><span style="flex: 1 1 160px; min-width: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(22px, 2.2cqi, 28px); letter-spacing: -0.02em; color: #171717">GitHub</span><span style="flex: 1.4 1 220px; min-width: 0; display: inline-flex; align-items: center; gap: 8px; font-family: var(--font-body); font-size: 15px; line-height: 1.4; color: #45444A">github.com/kinotic-ai/kinotic <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></span></a><a class="k-ct-row" href="https://www.youtube.com/@Kinoticsoftware"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 52px; height: 52px; border-radius: 14px; background: #0F1011"><img src="/images/site/icon-youtube.png" alt="" style="display: block; width: 22px; height: 22px" loading="lazy" decoding="async"></span><span style="flex: 1 1 160px; min-width: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(22px, 2.2cqi, 28px); letter-spacing: -0.02em; color: #171717">YouTube</span><span style="flex: 1.4 1 220px; min-width: 0; display: inline-flex; align-items: center; gap: 8px; font-family: var(--font-body); font-size: 15px; line-height: 1.4; color: #45444A">youtube.com/@Kinoticsoftware <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></span></a><a class="k-ct-row" href="https://x.com/kinoticai"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 52px; height: 52px; border-radius: 14px; background: #0F1011"><img src="/images/site/icon-x.png" alt="" style="display: block; width: 22px; height: 22px" loading="lazy" decoding="async"></span><span style="flex: 1 1 160px; min-width: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(22px, 2.2cqi, 28px); letter-spacing: -0.02em; color: #171717">X</span><span style="flex: 1.4 1 220px; min-width: 0; display: inline-flex; align-items: center; gap: 8px; font-family: var(--font-body); font-size: 15px; line-height: 1.4; color: #45444A">x.com/kinoticai <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></span></a><a class="k-ct-row" href="https://www.linkedin.com/company/kinotic/"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 52px; height: 52px; border-radius: 14px; background: #0F1011"><img src="/images/site/icon-linkedin.png" alt="" style="display: block; width: 22px; height: 22px" loading="lazy" decoding="async"></span><span style="flex: 1 1 160px; min-width: 0; font-family: var(--font-display); font-weight: 500; font-size: clamp(22px, 2.2cqi, 28px); letter-spacing: -0.02em; color: #171717">LinkedIn</span><span style="flex: 1.4 1 220px; min-width: 0; display: inline-flex; align-items: center; gap: 8px; font-family: var(--font-body); font-size: 15px; line-height: 1.4; color: #45444A">linkedin.com/company/kinotic <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></span></a></div>
</div>
</section>
<section id="help" style="background: #F9F9F9">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: 0; padding-bottom: clamp(56px, 7.8cqi, 100px); display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 320px), 1fr)); gap: 24px">
<a class="k-ct-help" href="https://github.com/kinotic-ai/kinotic/issues"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 72px; height: 72px; border-radius: 50%; border: 1px dashed rgba(40,254,180,0.55)"><svg viewBox="0 0 24 24" width="30" height="30" fill="none" stroke="#28FEB4" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><circle cx="12" cy="12" r="10"></circle><path d="m4.93 4.93 4.24 4.24"></path><path d="m14.83 9.17 4.24-4.24"></path><path d="m14.83 14.83 4.24 4.24"></path><path d="m9.17 14.83-4.24 4.24"></path><circle cx="12" cy="12" r="4"></circle></svg></span><span style="min-width: 0"><span style="display: block; font-family: var(--font-display); font-weight: 500; font-size: clamp(22px, 2.3cqi, 28px); letter-spacing: -0.02em; color: #ffffff">Product support</span><span style="display: inline-flex; align-items: center; gap: 8px; margin-top: 8px; font-family: var(--font-mono); font-size: 13px; color: #28FEB4">Open an issue on GitHub <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></span></span></a><NuxtLink class="k-ct-help" to="/getting-started/introduction"><span style="flex: none; display: flex; align-items: center; justify-content: center; width: 72px; height: 72px; border-radius: 50%; border: 1px dashed rgba(40,254,180,0.55)"><svg viewBox="0 0 24 24" width="30" height="30" fill="none" stroke="#28FEB4" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none; display: block"><path d="M12 5v16"></path><path d="M20.001 19A2 2 0 0 0 22 17V5a2 2 0 0 0-1.999-2L16 3.002A5 5 0 0 0 12 5a5 5 0 0 0-4-2H4a2 2 0 0 0-2 2v12a2 2 0 0 0 1.999 2H8a5 5 0 0 1 4 2 5 5 0 0 1 4-2z"></path></svg></span><span style="min-width: 0"><span style="display: block; font-family: var(--font-display); font-weight: 500; font-size: clamp(22px, 2.3cqi, 28px); letter-spacing: -0.02em; color: #ffffff">Documentation</span><span style="display: inline-flex; align-items: center; gap: 8px; margin-top: 8px; font-family: var(--font-mono); font-size: 13px; color: #28FEB4">Read the docs <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></span></span></NuxtLink>
</div>
</section>
<section id="faq" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(56px, 7.8cqi, 100px); padding-bottom: clamp(56px, 7.8cqi, 100px); display: flex; flex-wrap: wrap; gap: 24px clamp(32px, 6cqi, 80px)">
<div style="flex: 1 1 260px; min-width: 0">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(30px, 3.75cqi, 48px); line-height: 1.2; letter-spacing: -0.03em; color: #171717; text-wrap: balance">Frequently asked <span class="k-serif" style="display: block">questions</span></h2>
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
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff"><span style="display: block">Your next idea</span><span class="k-serif" style="display: block">deserves a running start.</span></h2>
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
.k-site-contact .k-sol-art{display:none;position:absolute;top:50%;right:max(clamp(-40px,-1cqi,0px),calc(50% - 629px));width:min(46%,560px);height:auto;transform:translateY(-46%);pointer-events:none}
.k-site-contact .k-sol-eye{margin:0 0 18px;font-family:var(--font-display);font-size:clamp(17px,1.6cqi,20px);letter-spacing:-.01em;color:#087A58}
.k-site-contact .k-demo{display:flex;flex-direction:column;gap:8px;margin-top:14px;font-family:var(--font-mono);font-size:12px;line-height:1.5}
.k-site-contact .k-demo>span{display:flex;gap:10px;padding:8px 10px;border-radius:6px;white-space:nowrap;overflow:hidden}
.k-site-contact .k-demo>span>i{flex:none;font-style:normal;color:#8A8A92}
.k-site-contact .k-demo>.is-code{background:#0F1011;color:#E3E3EA}
.k-site-contact .k-demo>.is-run{border:1px solid rgba(0,159,104,.4);background:#F4FFFB;color:#075E45}
@container kpage (min-width: 860px){.k-site-contact .k-sol-art{display:block}}
.k-site-contact .k-hero-art{display:none;position:absolute;width:clamp(170px,18cqi,250px);height:auto;pointer-events:none}
@container kpage (min-width: 981px){.k-site-contact .k-hero-art{display:block}}
.k-site-contact .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-contact .k-soc:hover{opacity:1}
.k-site-contact .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-contact a{color:#EC1F52}
.k-site-contact a:hover{color:#D31346}
.k-site-contact .k-page{container-type:inline-size;container-name:kpage}
.k-site-contact .k-page a:focus-visible,.k-site-contact .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-contact .k-btn{transition:filter .15s ease}
.k-site-contact .k-btn:hover{filter:brightness(1.12)}
.k-site-contact .k-link:hover,.k-site-contact .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-contact .k-card{transition:box-shadow .15s ease}
.k-site-contact .k-ai{transition:background-color .15s ease}
.k-site-contact .k-ai:hover{background:#F3F3F4 !important}
.k-site-contact .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-contact .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-contact .k-ai-tab:hover{background:#F9F9F9}
.k-site-contact .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-contact .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-contact .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-contact .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-contact .k-page section[id]{scroll-margin-top:120px}
.k-site-contact .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-contact .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-contact .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-contact .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-contact .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-contact .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-contact .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-contact .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-contact .k-logo{display:block}
.k-site-contact .k-logo-light{display:none}
.k-site-contact .k-logo-dark{display:block}
.k-site-contact .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-contact .k-nav-link,.k-site-contact .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-contact .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-contact .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-contact .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-contact .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-contact .k-menu.is-open{display:flex}
.k-site-contact .k-menu-links{display:flex;flex-direction:column}
.k-site-contact .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-contact .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-contact .k-dd-chev{transition:transform .15s ease}
.k-site-contact .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-contact .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-contact .k-dd.is-open .k-dd-panel{display:flex}
.k-site-contact .k-mega-col{display:flex;flex-direction:column}
.k-site-contact .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-contact .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-contact .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-contact .k-mega-feat{display:none}
.k-site-contact .k-mega-img{height:170px;border-radius:14px}
.k-site-contact .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-contact .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-contact .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-contact .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-contact .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-contact .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-contact .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-contact .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-contact .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-contact .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-contact .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-contact .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-contact .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-contact .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-contact .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-contact .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-contact .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-contact .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-contact .k-acc-ico{flex:none;color:#28FEB4}
.k-site-contact .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-contact .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-contact .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-contact .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-contact .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-contact .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-contact .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-contact .k-mint{color:#28FEB4}
.k-site-contact .k-red{color:#F84C77}
.k-site-contact .k-dim{color:#8A8A92}
.k-site-contact .k-white{color:#ffffff}
.k-site-contact .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-contact .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-contact .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-contact .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-contact .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-contact .k-in{padding-left:2ch}
.k-site-contact .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-contact .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-contact .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-contact .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-contact .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-contact .k-row:last-child{border-bottom:0}
.k-site-contact .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-contact .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-contact .k-job{display:flex;align-items:center;gap:12px}
.k-site-contact .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-contact .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-contact .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-contact .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-contact .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-contact .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-contact .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-contact .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-contact .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-contact .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-contact .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-contact .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-contact .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-contact .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-contact .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-contact .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-contact .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-contact .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-contact .k-trace{position:relative}
.k-site-contact .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-contact .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-contact .k-trace>div{position:relative;z-index:1}
.k-site-contact .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-contact .k-trace::before,.k-site-contact .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-contact .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-contact .k-ping.is-red{border-color:#EC1F52}
.k-site-contact .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-contact .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-contact .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-contact .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-contact .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-contact .k-code>div,.k-site-contact .k-job,.k-site-contact .k-span,.k-site-contact .k-stat,.k-site-contact .k-table,.k-site-contact .k-ent{animation:k-rise .5s ease both}
.k-site-contact .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-contact .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-contact .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-contact .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-contact .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-contact .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-contact .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-contact .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-contact .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-contact .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-contact .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-contact .k-job:nth-child(1){animation-delay:0ms}
.k-site-contact .k-job:nth-child(2){animation-delay:90ms}
.k-site-contact .k-job:nth-child(3){animation-delay:180ms}
.k-site-contact .k-job:nth-child(4){animation-delay:270ms}
.k-site-contact .k-job:nth-child(5){animation-delay:360ms}
.k-site-contact .k-span:nth-child(1){animation-delay:0ms}
.k-site-contact .k-span:nth-child(2){animation-delay:90ms}
.k-site-contact .k-span:nth-child(3){animation-delay:180ms}
.k-site-contact .k-span:nth-child(4){animation-delay:270ms}
.k-site-contact .k-span:nth-child(5){animation-delay:360ms}
.k-site-contact .k-stat:nth-child(2){animation-delay:100ms}
.k-site-contact .k-table{animation-delay:200ms}
.k-site-contact .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-contact .k-ent:not(.is-on){animation-delay:250ms}
.k-site-contact .k-join{animation:k-flow .9s linear infinite}
.k-site-contact .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-contact .k-live::before,.k-site-contact .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-contact .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-contact .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-contact .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-contact .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-contact .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-contact .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-contact .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-contact .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-contact .k-toggle{display:none}
.k-site-contact .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-contact .k-menu,.k-site-contact .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-contact .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-contact .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-contact .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-contact .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-contact .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-contact .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-contact .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-contact .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-contact .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-contact .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-contact .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-contact .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-contact .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-contact .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-contact .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-contact .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-contact .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-contact .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-contact .k-menu-links .k-mega-over{display:none}}
.k-site-contact .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-contact .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-contact .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-contact .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-contact .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-contact .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-contact .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-contact .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-contact .k-ft-bar b{font-weight:600;color:#171717}
.k-site-contact .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-contact .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-contact .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-contact .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-contact .k-ft-r:first-child{border-top:0}
.k-site-contact .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-contact .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-contact .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-contact .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-contact .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-contact .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-contact .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-contact .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-contact .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-contact .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-contact .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-contact .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-contact .k-ft-mut{color:#71717A}
.k-site-contact .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-contact .k-ft-ic.is-ok{background:#009F68}
.k-site-contact .k-ft-ic.is-bad{background:#EC1F52}
.k-site-contact .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-contact .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-contact .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-contact .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-contact .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-contact .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-contact .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-contact .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-contact .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-contact .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-contact .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-contact .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-contact .k-ft-pop{display:block}}
.k-site-contact .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-contact .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-contact .k-faq>summary::-webkit-details-marker{display:none}
.k-site-contact .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-contact .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-contact .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-contact .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-contact .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-contact .k-pm-side{display:flex}
.k-site-contact .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-contact .k-acc-item{flex:0 0 94px}
.k-site-contact .k-acc-item.is-open{flex:1 1 0}
.k-site-contact .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-contact .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-contact .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-contact .k-acc-body{flex:1;padding:32px}
.k-site-contact .k-acc-media{flex:1;min-height:300px}
.k-site-contact .k-acc-top{flex-direction:column}
.k-site-contact .k-side{display:flex}
.k-site-contact .k-join{display:block}
.k-site-contact .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-contact .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-contact .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-contact .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-contact .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-contact .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-contact .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-contact .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-contact .k-ck-sw.is-on{background:#171717}
.k-site-contact .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-contact .k-ck-sw:focus-visible,.k-site-contact .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-contact .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-contact .k-ck-btn:hover{background:#F4F4F6}
.k-site-contact .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-contact .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-contact .k-ck,.k-site-contact .k-ck-sw,.k-site-contact .k-ck-sw::after{animation:none;transition:none}}
@keyframes k-br-tile--contact{ 0%, 20%, 100% { transform: none; border-color: #E3E3EA; box-shadow: var(--shadow-sm); } 6%, 13% { transform: translateY(-4px); border-color: #28FEB4; box-shadow: 0 10px 20px rgba(8,122,88,0.18); } }
@keyframes k-br-build--contact{ 0%, 28%, 100% { box-shadow: 0 0 0 0 rgba(8,122,88,0); } 8%, 18% { box-shadow: 0 0 0 5px rgba(8,122,88,0.12); } }
@keyframes k-br-dot--contact{ 0%, 24% { left: 30%; opacity: 0; background: #009F68; box-shadow: none; } 28% { left: 31%; opacity: 1; } 43% { left: 44%; opacity: 1; background: #009F68; box-shadow: none; } 45% { left: 45%; opacity: 0; } 59% { left: 56%; opacity: 0; background: #28FEB4; box-shadow: 0 0 10px rgba(40,254,180,0.9); } 61% { left: 57%; opacity: 1; } 76% { left: 63%; opacity: 1; background: #28FEB4; box-shadow: 0 0 10px rgba(40,254,180,0.9); } 80%, 100% { left: 63%; opacity: 0; } }
@keyframes k-br-app--contact{ 0%, 43%, 62%, 100% { box-shadow: 0 0 0 6px #CDF8E6, 0 18px 40px rgba(8,9,10,0.3); } 52% { box-shadow: 0 0 0 10px rgba(40,254,180,0.6), 0 18px 40px rgba(8,9,10,0.3); } }
@keyframes k-br-fill{ 0%, 43% { width: 18%; } 60%, 94% { width: 100%; } 100% { width: 18%; } }
@keyframes k-br-logo{ 0%, 74%, 100% { filter: drop-shadow(0 0 0 rgba(40,254,180,0)); } 85% { filter: drop-shadow(0 0 14px rgba(40,254,180,0.75)); } }
@keyframes k-br-run{ 0%, 74%, 100% { background: rgba(40,254,180,0.12); box-shadow: 0 0 0 0 rgba(40,254,180,0); } 85% { background: rgba(40,254,180,0.26); box-shadow: 0 0 0 5px rgba(40,254,180,0.16); } }
.k-site-contact .k-br .k-br-tile{ animation: k-br-tile--contact 6s ease-in-out infinite; }
.k-site-contact .k-br .k-br-t2{ animation-delay: 0.3s; }
.k-site-contact .k-br .k-br-t3{ animation-delay: 0.6s; }
.k-site-contact .k-br .k-br-build{ animation: k-br-build--contact 6s ease-in-out infinite; }
.k-site-contact .k-br .k-br-dot{ animation: k-br-dot--contact 6s linear infinite; }
.k-site-contact .k-br .k-br-app{ animation: k-br-app--contact 6s ease-in-out infinite; }
.k-site-contact .k-br .k-br-fill{ animation: k-br-fill 6s ease-in-out infinite; }
.k-site-contact .k-br .k-br-logo{ animation: k-br-logo 6s ease-in-out infinite; }
.k-site-contact .k-br .k-br-run{ animation: k-br-run 6s ease-in-out infinite; }
@media (prefers-reduced-motion: reduce){.k-site-contact .k-br .k-br-tile,.k-site-contact .k-br .k-br-build,.k-site-contact .k-br .k-br-dot,.k-site-contact .k-br .k-br-app,.k-site-contact .k-br .k-br-fill,.k-site-contact .k-br .k-br-logo,.k-site-contact .k-br .k-br-run{ animation: none; }}
.k-site-contact .k-ct-card{box-sizing:border-box;display:flex;flex-direction:column;gap:20px;margin:0;padding:clamp(20px,3cqi,36px);border:8px solid rgba(40,254,180,0.28);border-radius:22px;background:#ffffff;background-clip:padding-box;box-shadow:0 30px 80px rgba(0,0,0,0.5)}
.k-site-contact .k-ct-eyebrow{margin:0 0 18px;font-family:var(--font-display);font-weight:500;font-size:clamp(16px,1.6cqi,20px);color:#28FEB4}
.k-site-contact .k-ct-points{margin:clamp(28px,3.4cqi,44px) 0 0;padding:0;list-style:none;display:flex;flex-direction:column;gap:22px;max-width:440px}
.k-site-contact .k-ct-points li{display:flex;align-items:flex-start;gap:14px;font-family:var(--font-display);font-weight:300;font-size:clamp(16px,1.5cqi,18px);line-height:1.5;color:#BDC1C9}
.k-site-contact .k-ct-points strong{font-weight:500;color:#ffffff}
.k-site-contact .k-ct-tick{flex:none;display:inline-flex;align-items:center;justify-content:center;width:22px;height:22px;margin-top:2px;border-radius:6px;background:rgba(40,254,180,0.16);color:#28FEB4}
.k-site-contact .k-ct-pair{display:flex;flex-wrap:wrap;gap:20px 16px}
.k-site-contact .k-ct-pair .k-ct-field{flex:1 1 160px}
.k-site-contact .k-ct-field{display:flex;flex-direction:column;gap:8px;min-width:0}
.k-site-contact .k-ct-label{font-family:var(--font-body);font-size:14px;color:#45444A}
.k-site-contact .k-ct-area{height:auto;min-height:112px;padding:12px 14px;line-height:1.45;resize:vertical}
.k-site-contact .k-ct-note{margin:0;font-family:var(--font-body);font-size:13px;line-height:1.45;color:#45444A}
.k-site-contact .k-ct-note a{color:#171717}
.k-site-contact .k-ct-actions{display:flex;justify-content:flex-end}
.k-site-contact .k-ct-in{box-sizing:border-box;width:100%;height:48px;padding:0 14px;border:1px solid #E3E3EA;border-radius:8px;background:#ffffff;font-family:var(--font-body);font-size:15px;color:#171717;outline:none}
.k-site-contact .k-ct-in:focus{border-color:#087A58;box-shadow:0 0 0 3px rgba(40,254,180,0.35)}
.k-site-contact .k-ct-sub{box-sizing:border-box;min-height:48px;padding:0 32px;border:0;border-radius:var(--radius-sm);background:#171717;font-family:var(--font-mono);font-size:14px;color:#ffffff;cursor:pointer}
.k-site-contact .k-ct-row{display:flex;flex-wrap:wrap;align-items:center;gap:12px 24px;padding:22px 0;border-bottom:1px solid #E3E3EA;text-decoration:none}
.k-site-contact .k-ct-row:hover span:nth-child(3){color:#171717}
.k-site-contact .k-ct-help{box-sizing:border-box;display:flex;align-items:center;gap:clamp(20px,3cqi,36px);padding:clamp(28px,4cqi,48px);border-radius:20px;background:#0F1011;text-decoration:none}
.k-site-contact .k-ct-sent-mark{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;margin-bottom:20px;border-radius:50%;background:rgba(40,254,180,0.18);color:#087A58}
.k-site-contact .k-ct-sent-mark path{stroke-dasharray:21;stroke-dashoffset:0}
@media (prefers-reduced-motion: no-preference){.k-site-contact .k-ct-sent-mark{animation:k-ct-pop .45s cubic-bezier(.2,.9,.3,1.3) both}
.k-site-contact .k-ct-sent-mark path{animation:k-ct-draw .4s ease-out .25s both}
.k-site-contact .k-ct-sent p{animation:k-ct-up .45s ease-out .35s both}
.k-site-contact .k-ct-sent p + p{animation-delay:.45s}}
@keyframes k-ct-pop{from{opacity:0;transform:scale(.6)}}
@keyframes k-ct-draw{from{stroke-dashoffset:21}}
@keyframes k-ct-up{from{opacity:0;transform:translateY(6px)}}
</style>
