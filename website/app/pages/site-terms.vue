<script setup lang="ts">
// Ported from the "Site Terms" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Terms of Service | Kinotic', description: 'The terms that govern your use of the Kinotic website, the Kinotic open source software, Kinotic Cloud and the applications you build with it.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-site-terms">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteNav />

<main>
<section id="home" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(56px, 7.8cqi, 100px)); padding-bottom: clamp(40px, 5cqi, 64px)">
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(36px, 4.7cqi, 60px); line-height: 1.06; letter-spacing: -0.03em; color: #171717">Terms of Service</h1>
<p style="margin: 20px 0 0; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.04em; color: #6B6B73">Last updated: December 13, 2026</p>
<div aria-hidden="true" style="height: 1px; margin-top: clamp(40px, 5cqi, 64px); background: #E3E3EA"></div>
</div>
</section>
<section id="terms" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-bottom: clamp(64px, 9.4cqi, 120px); display: flex; flex-wrap: wrap; align-items: flex-start; gap: 40px clamp(40px, 7cqi, 90px)">
<nav class="k-terms-side" aria-label="Table of contents" style="flex: 1 1 240px; min-width: 0; max-width: 320px">
<div style="padding-bottom: 14px; border-bottom: 1px solid #E3E3EA; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; color: #6B6B73">Table of contents</div>
<ol style="margin: 12px 0 0; padding: 0; list-style: none"><li><a class="k-terms-toc" href="#acceptance" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">1. Acceptance of Terms</a></li><li><a class="k-terms-toc" href="#use" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">2. Use of the Services</a></li><li><a class="k-terms-toc" href="#cloud" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">3. Kinotic Cloud and Your Applications</a></li><li><a class="k-terms-toc" href="#acceptable-use" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">4. Acceptable Use</a></li><li><a class="k-terms-toc" href="#responsibility" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">5. Your Responsibility for Your Applications</a></li><li><a class="k-terms-toc" href="#suspension" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">6. Suspension and Removal</a></li><li><a class="k-terms-toc" href="#indemnification" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">7. Indemnification</a></li><li><a class="k-terms-toc" href="#law-enforcement" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">8. Legal Requests and Cooperation</a></li><li><a class="k-terms-toc" href="#open-source" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">9. Open Source Software</a></li><li><a class="k-terms-toc" href="#ip" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">10. Intellectual Property</a></li><li><a class="k-terms-toc" href="#warranties" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">11. Disclaimer of Warranties</a></li><li><a class="k-terms-toc" href="#liability" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">12. Limitation of Liability</a></li><li><a class="k-terms-toc" href="#changes" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">13. Changes to These Terms</a></li><li><a class="k-terms-toc" href="#contact" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">14. Contact</a></li></ol>
</nav>
<div style="flex: 2.4 1 420px; min-width: 0; max-width: 760px">
<section id="acceptance" style="margin: 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">1. Acceptance of Terms</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">By accessing or using the Kinotic website, software, documentation, or any related services (collectively, the “Services”), you agree to be bound by these Terms of Service. If you do not agree to these terms, please do not use the Services.</p>
</section>
<section id="use" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">2. Use of the Services</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">Kinotic grants you a non-exclusive, non-transferable, revocable license to use the Services in accordance with these terms and any applicable open source licenses. You agree not to misuse the Services, attempt to disrupt them, or use them for any unlawful purpose.</p>
</section>
<section id="cloud" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">3. Kinotic Cloud and Your Applications</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">Kinotic Cloud, the hosted service that Kinotic operates at portal.kinotic.ai, is one of the Services. These Terms of Service also govern your Kinotic Cloud account and organization, every member you invite to it, and every application, service, and set of data that you or your organization build, deploy, store, or run on or with Kinotic Cloud (together, “Your Applications”).</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">By creating a Kinotic Cloud account or organization, you agree to these Terms of Service and to our <a class="k-link" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="/privacy-policy">Privacy Policy</a>. If you create an account or organization on behalf of a company or other entity, you confirm that you have the authority to bind it to these terms.</p>
</section>
<section id="acceptable-use" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">4. Acceptable Use</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">The rules in this section add to the Use of the Services section above. They apply to your use of the Services and to Your Applications. You may not use the Services, and may not build, deploy, host, or distribute any application, service, or content with or on the Services, to:</p>
<ul style="margin: 14px 0 0; padding: 0 0 0 22px">
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">violate any applicable law or regulation, or help anyone else do so;</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">infringe, misappropriate, or violate anyone’s intellectual property, privacy, or other rights;</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">collect, store, or process personal data without a lawful basis, or without the notices and consents that the law requires;</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">commit or facilitate fraud, scams, phishing, or other deception, distribute malware, or send spam;</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">gain or attempt to gain unauthorized access to any system, account, network, or data;</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">create, store, or distribute child sexual abuse material or any other illegal content;</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">harass or threaten any person or group, or incite or promote violence;</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">violate export control or economic sanctions laws, including by using or providing the Services in violation of those laws; or</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">circumvent, disable, or interfere with the security, usage limits, or other protective features of the Services, or abuse the platform, including through cryptocurrency mining, denial-of-service attacks, or any use of resources that degrades the Services for others.</li>
</ul>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">These rules apply to Kinotic Cloud and the other Services that Kinotic operates. They do not change the rights that an open source license gives you in the source code, but you remain responsible for complying with applicable law wherever you run the software.</p>
</section>
<section id="responsibility" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">5. Your Responsibility for Your Applications</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">You are solely responsible for Your Applications, including their content, the data they collect or process, and their compliance with applicable law. You are responsible for the acts and omissions of the members of your organization, and for the compliance of your applications’ end users with the law and with these terms. That includes providing your own terms of use and privacy notices to your end users and obtaining any consents the law requires from them. Kinotic does not endorse Your Applications and is not responsible for them.</p>
</section>
<section id="suspension" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">6. Suspension and Removal</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">If we believe that you, your organization, or Your Applications have violated these terms, including the Acceptable Use section, we may, at our discretion and without notice, investigate the violation; remove or disable Your Applications or content; restrict access to the Services; and suspend or terminate your account or organization. We may also take these steps when we believe they are needed to protect the Services, other customers, or any person, or to comply with the law.</p>
</section>
<section id="indemnification" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">7. Indemnification</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">You agree to defend, indemnify, and hold harmless Kinotic, its contributors, and its affiliates, officers, and employees from and against any claims, damages, losses, liabilities, costs, and expenses, including reasonable attorneys’ fees, arising out of or relating to Your Applications, your or your organization’s use of the Services, or your breach of these terms or of applicable law, including claims brought by your end users or other third parties.</p>
</section>
<section id="law-enforcement" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">8. Legal Requests and Cooperation</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We may preserve, disclose, and report information about your account, Your Applications, and your use of the Services to law enforcement, regulators, and other authorities when we are required to by law or legal process, or when we believe in good faith that it is necessary to prevent harm or to investigate a violation of these terms, and we will cooperate with their investigations. You agree to cooperate with us and with those authorities in any such investigation.</p>
</section>
<section id="open-source" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">9. Open Source Software</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">Kinotic is distributed under open source licenses published in our source repositories. Your use, modification, and distribution of the source code is governed by the applicable license terms included with the software.</p>
</section>
<section id="ip" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">10. Intellectual Property</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">All content on this website that is not covered by an open source license, including trademarks, logos, and branding, remains the property of Kinotic and its contributors. You may not use our trademarks without prior written permission.</p>
</section>
<section id="warranties" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">11. Disclaimer of Warranties</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">The Services are provided “as is” and “as available” without warranties of any kind, either express or implied. Kinotic disclaims all warranties, including but not limited to merchantability, fitness for a particular purpose, and non-infringement.</p>
</section>
<section id="liability" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">12. Limitation of Liability</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">To the maximum extent permitted by law, Kinotic and its contributors shall not be liable for any indirect, incidental, special, consequential, or punitive damages arising out of or relating to your use of the Services.</p>
</section>
<section id="changes" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">13. Changes to These Terms</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We may update these Terms of Service from time to time. Continued use of the Services after any changes constitutes acceptance of the updated terms.</p>
</section>
<section id="contact" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">14. Contact</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">For questions about these Terms of Service, please reach out through our <a class="k-link" href="https://github.com/kinotic-ai/kinotic" target="_blank" rel="noreferrer" style="color: #171717; text-decoration: underline; text-underline-offset: 4px">GitHub repository</a>.</p>
</section>
</div>
</div>
</section>
</main>

<div style="background: #F9F9F9">
<div style="border-radius: clamp(24px, 3.2cqi, 40px) clamp(24px, 3.2cqi, 40px) 0 0; background: #0F1011">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: clamp(40px, 5.5cqi, 70px); padding-bottom: 40px">
<section class="k-grain" style="padding: clamp(56px, 8.2cqi, 104px) clamp(20px, 5cqi, 64px) clamp(56px, 7.8cqi, 100px); border-radius: 20px; background: radial-gradient(ellipse 34% 64% at 100% 0%, rgba(40,254,180,0.62) 0%, transparent 100%), radial-gradient(ellipse 30% 64% at 0% 92%, rgba(40,254,180,0.6) 0%, transparent 100%), radial-gradient(ellipse 46% 62% at 42% -6%, rgba(236,31,82,0.38) 0%, transparent 100%), radial-gradient(ellipse 50% 62% at 62% 108%, rgba(236,31,82,0.4) 0%, transparent 100%), #171012; text-align: center">
<h2 style="margin: 0 auto; max-width: 1000px; font-family: var(--font-display); font-weight: 600; font-size: clamp(34px, 5cqi, 64px); line-height: 1.06; letter-spacing: -0.03em; color: #ffffff">Start the free beta.</h2>
<p style="margin: 24px auto 0; max-width: 700px; font-family: var(--font-body); font-size: 16px; line-height: 1.5; color: #AFAFB4; text-wrap: balance">Kinotic Cloud is free to try while it is in beta, with nothing to install.</p>
<div style="display: flex; flex-wrap: wrap; justify-content: center; gap: 12px 16px; margin-top: 36px">
<a class="k-btn" href="https://portal.kinotic.ai/signup" style="box-sizing: border-box; display: inline-flex; align-items: center; justify-content: center; gap: 10px; min-height: 44px; margin-top: 52px; padding: 0 24px; border-radius: var(--radius-sm); background: #ffffff; font-family: var(--font-mono); font-size: 14px; color: #171717; text-decoration: none">Start the free beta <svg viewBox="0 0 16 16" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4.5 11.5l7-7M5.5 4.5h6v6"></path></svg></a>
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
.k-site-site-terms .k-pr-seg{display:inline-flex;align-items:center;gap:8px;padding:9px 20px;border:0;border-radius:999px;background:transparent;font-family:var(--font-mono);font-size:13px;color:#6B6B73;cursor:pointer;transition:background .2s ease,color .2s ease}
.k-site-site-terms .k-pr-seg.is-on{background:#171717;color:#ffffff}
.k-site-site-terms .k-pr-save{padding:2px 8px;border-radius:999px;background:#CDF8E6;font-size:11px;color:#087A58}
.k-site-site-terms .k-pr-chip{padding:9px 16px;border:1px solid #E3E3EA;border-radius:999px;background:#ffffff;font-family:var(--font-mono);font-size:13px;color:#171717;cursor:pointer;transition:border-color .2s ease,color .2s ease,background .2s ease}
.k-site-site-terms .k-pr-chip:hover{border-color:#A1A1AA}
.k-site-site-terms .k-pr-chip.is-on{border-color:#087A58;background:#E9FDF5;color:#087A58}
.k-site-site-terms .k-pr-plan{position:relative;display:flex;flex-direction:column;min-width:0;box-sizing:border-box;padding:30px 26px 28px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff;transition:border-color .2s ease,box-shadow .2s ease}
.k-site-site-terms .k-pr-plan.is-sel{border-color:#087A58;background:linear-gradient(180deg,#F4FFFB,#ffffff 45%);box-shadow:var(--shadow-sm)}
.k-site-site-terms .k-pr-flag{display:none;position:absolute;top:-12px;left:26px;padding:4px 10px;border-radius:999px;background:#087A58;font-family:var(--font-mono);font-size:11px;letter-spacing:.06em;text-transform:uppercase;color:#ffffff}
.k-site-site-terms .k-pr-plan.is-sel .k-pr-flag{display:block}
.k-site-site-terms .k-pr-cta{box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:46px;margin-top:22px;padding:0 18px;border:1px solid #171717;border-radius:var(--radius-sm);background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-site-terms .k-pr-plan.is-sel .k-pr-cta{background:#171717;color:#ffffff}
.k-site-site-terms .k-pr-t{border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff;overflow:hidden}
.k-site-site-terms .k-pr-r{display:grid;grid-template-columns:minmax(0,1fr) 84px 84px;align-items:center;border-top:1px solid #E3E3EA}
.k-site-site-terms .k-pr-r>div{min-width:0;box-sizing:border-box;padding:14px 10px;font-family:var(--font-body);font-size:15px;line-height:1.5;color:#2B2A32;text-align:center}
.k-site-site-terms .k-pr-r>div:first-child{padding-left:18px;text-align:left}
.k-site-site-terms .k-pr-r>div:last-child{align-self:stretch;display:flex;flex-direction:column;align-items:center;justify-content:center;background:#F4FFFB}
.k-site-site-terms .k-pr-r.is-head{border-top:0}
.k-site-site-terms .k-pr-r.is-head>div{font-family:var(--font-display);font-weight:600;font-size:14px;color:#171717}
.k-site-site-terms .k-pr-r.is-head small{display:block;margin-top:4px;font-family:var(--font-mono);font-weight:400;font-size:11px;color:#6B6B73}
.k-site-site-terms .k-pr-g{padding:22px 18px 10px;border-top:1px solid #E3E3EA;font-family:var(--font-mono);font-size:12px;letter-spacing:.12em;text-transform:uppercase;color:#6B6B73}
.k-site-site-terms .k-pr-txt{font-family:var(--font-mono);font-size:12.5px;color:#45444A}
@container kpage (min-width: 760px){.k-site-site-terms .k-pr-r{grid-template-columns:minmax(0,1fr) 200px 200px}
.k-site-site-terms .k-pr-r>div{padding:16px 16px}
.k-site-site-terms .k-pr-r>div:first-child{padding-left:24px}
.k-site-site-terms .k-pr-r.is-head>div{font-size:17px}
.k-site-site-terms .k-pr-g{padding:28px 24px 10px}}
.k-site-site-terms .k-vs{border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff;overflow:hidden}
.k-site-site-terms .k-vs-r{display:grid;grid-template-columns:minmax(0,1fr);border-top:1px solid #E3E3EA}
.k-site-site-terms .k-vs-r:first-child{border-top:0}
.k-site-site-terms .k-vs-r>div{min-width:0;box-sizing:border-box;padding:14px 22px;font-family:var(--font-body);font-size:16px;line-height:1.5;color:#2B2A32}
.k-site-site-terms .k-vs-r>div:first-child{padding-top:20px;font-family:var(--font-display);font-weight:500;font-size:18px;color:#171717}
.k-site-site-terms .k-vs-r>div:last-child{padding-bottom:20px}
.k-site-site-terms .k-vs-r>div::before{display:block;margin-bottom:4px;font-family:var(--font-mono);font-size:11px;letter-spacing:.12em;text-transform:uppercase;color:#71717A}
.k-site-site-terms .k-vs-r>div:nth-child(2)::before{content:"Lovable"}
.k-site-site-terms .k-vs-r>div:nth-child(3)::before{content:"Kinotic";color:#087A58}
.k-site-site-terms .k-vs-r.is-head{display:none}
.k-site-site-terms .k-vs-r>div:nth-child(3){background:#F4FFFB}
@container kpage (min-width: 820px){.k-site-site-terms .k-vs-r{grid-template-columns:minmax(0,0.6fr) minmax(0,1fr) minmax(0,1fr)}
.k-site-site-terms .k-vs-r>div{padding:22px 24px}
.k-site-site-terms .k-vs-r>div+div{border-left:1px solid #E3E3EA}
.k-site-site-terms .k-vs-r>div::before{display:none}
.k-site-site-terms .k-vs-r.is-head{display:grid}
.k-site-site-terms .k-vs-r.is-head>div{padding:16px 24px;font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.12em;text-transform:uppercase;color:#71717A}
.k-site-site-terms .k-vs-r.is-head>div:nth-child(3){color:#087A58}}
.k-site-site-terms .k-ar{display:grid;grid-template-columns:minmax(0,1fr);gap:36px}
.k-site-site-terms .k-ar-rail{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,200px),1fr));gap:24px 32px;align-content:start}
.k-site-site-terms .k-ar-cap{margin:0 0 12px;padding-bottom:10px;border-bottom:1px solid #E3E3EA;font-family:var(--font-mono);font-size:11px;letter-spacing:.14em;text-transform:uppercase;color:#71717A}
.k-site-site-terms .k-ar-body{min-width:0;max-width:700px;font-family:var(--font-body);font-size:17px;line-height:1.6;color:#2B2A32}
.k-site-site-terms .k-ar-body>p{margin:0 0 20px;text-wrap:pretty}
.k-site-site-terms .k-ar-body>h2{margin:44px 0 16px;font-family:var(--font-display);font-weight:500;font-size:clamp(24px,2.5cqi,30px);line-height:1.2;letter-spacing:-.02em;color:#171717;text-wrap:balance}
.k-site-site-terms .k-ar-body a{color:#171717;font-weight:500;text-underline-offset:3px}
.k-site-site-terms .k-ar-code{margin:28px 0;padding:clamp(20px,3cqi,36px);border-radius:10px;background:#EFEEEA;overflow-x:auto;font-family:var(--font-mono);font-size:13.500px;line-height:1.9;color:#171717;white-space:pre}
.k-site-site-terms .k-ar-note{font-style:italic;color:#45444A}
.k-site-site-terms .k-ar-share{display:inline-flex;align-items:center;justify-content:center;width:36px;height:36px;border:1px solid #E3E3EA;border-radius:8px;background:#ffffff;color:#171717;cursor:pointer;text-decoration:none}
.k-site-site-terms .k-ar-share:hover{border-color:#171717}
.k-site-site-terms .k-ar-share>img{width:15px;height:15px;filter:brightness(0)}
.k-site-site-terms .k-ar-pn{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,280px),1fr));gap:1px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#E3E3EA;overflow:hidden}
.k-site-site-terms .k-ar-pn>a{display:flex;flex-direction:column;gap:10px;min-width:0;box-sizing:border-box;padding:26px 28px;background:#ffffff;text-decoration:none;color:#171717;transition:background .2s ease}
.k-site-site-terms .k-ar-pn>a:hover{background:#F4FFFB}
.k-site-site-terms .k-ar-pn>a.is-next{align-items:flex-end;text-align:right}
.k-site-site-terms .k-ar-pn span{display:inline-flex;align-items:center;gap:8px;font-family:var(--font-mono);font-size:12px;letter-spacing:.1em;text-transform:uppercase;color:#087A58}
.k-site-site-terms .k-ar-pn b{font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.25;letter-spacing:-.01em;text-wrap:balance}
@container kpage (min-width: 900px){.k-site-site-terms .k-ar{grid-template-columns:232px minmax(0,1fr);gap:clamp(40px,6cqi,84px)}
.k-site-site-terms .k-ar-rail{grid-template-columns:minmax(0,1fr);position:sticky;top:120px}}
.k-site-site-terms .k-bl{display:grid;grid-template-columns:minmax(0,1fr);gap:32px}
.k-site-site-terms .k-bl-cap{margin:0 0 14px;font-family:var(--font-body);font-size:14px;color:#71717A}
.k-site-site-terms .k-bl-g{border-top:1px solid #E3E3EA}
.k-site-site-terms .k-bl-g:last-child{border-bottom:1px solid #E3E3EA}
.k-site-site-terms .k-bl-btn{display:flex;align-items:center;gap:12px;width:100%;box-sizing:border-box;min-height:52px;margin:4px 0;padding:0 12px;border:0;border-radius:8px;background:transparent;font-family:var(--font-display);font-weight:500;font-size:18px;letter-spacing:-.01em;color:#171717;text-align:left;cursor:pointer}
.k-site-site-terms .k-bl-btn:hover{background:#F1F1EE}
.k-site-site-terms .k-bl-btn.is-on{background:#E9E7E2}
.k-site-site-terms .k-bl-btn:focus-visible{outline:2px solid var(--brand-600);outline-offset:2px}
.k-site-site-terms .k-bl-btn>svg{flex:none;transition:transform .2s ease}
.k-site-site-terms .k-bl-g.is-open>.k-bl-btn>svg{transform:rotate(90deg)}
.k-site-site-terms .k-bl-sub{display:none;padding:0 0 8px}
.k-site-site-terms .k-bl-g.is-open>.k-bl-sub{display:block}
.k-site-site-terms .k-bl-btn.is-sub{min-height:42px;margin:0;font-family:var(--font-body);font-weight:400;font-size:16px;letter-spacing:0}
.k-site-site-terms .k-bl-btn.is-sub::before{content:"";flex:none;width:5px;height:5px;margin:0 4px 0 5px;background:#BDBDC4}
.k-site-site-terms .k-bl-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(min(100%,250px),1fr));gap:20px}
.k-site-site-terms .k-bl-card{display:flex;flex-direction:column;min-width:0;box-sizing:border-box;padding:10px 10px 22px;border:1px solid #E3E3EA;border-radius:22px;background:#ffffff;transition:box-shadow .2s ease,transform .2s ease}
.k-site-site-terms .k-bl-card:hover{box-shadow:0 14px 36px rgba(23,23,23,.08);transform:translateY(-2px)}
.k-site-site-terms .k-bl-card.is-hide{display:none}
.k-site-site-terms .k-bl-tile{position:relative;display:flex;aspect-ratio:16 / 9;border-radius:14px;overflow:hidden;background:#EFEEEA}
.k-site-site-terms .k-bl-tile>div{flex:1 1 50%;min-width:0;box-sizing:border-box;display:flex;flex-direction:column;justify-content:space-between;padding:12px 12px 14px}
.k-site-site-terms .k-bl-tile>div>span{font-family:var(--font-mono);font-size:10px;letter-spacing:.08em;text-transform:uppercase;color:#71717A}
.k-site-site-terms .k-bl-tile>div>b{font-family:var(--font-display);font-weight:500;font-size:clamp(14px,1.45cqi,17px);line-height:1.15;letter-spacing:-.02em;color:#171717;text-wrap:balance}
.k-site-site-terms .k-bl-tile>svg{flex:1 1 50%;min-width:0;height:100%}
.k-site-site-terms .k-bl-meta{display:flex;flex-wrap:wrap;gap:4px 18px;margin:16px 10px 0;font-family:var(--font-body);font-size:13px;color:#71717A}
.k-site-site-terms .k-bl-meta>span:first-child{text-transform:uppercase;letter-spacing:.02em}
.k-site-site-terms .k-bl-t{margin:12px 10px 0;font-family:var(--font-display);font-weight:400;font-size:17px;line-height:1.35;letter-spacing:-.01em;color:#171717;text-wrap:pretty}
.k-site-site-terms .k-bl-empty{display:none;margin:0;padding:40px 0;font-family:var(--font-body);font-size:16px;color:#45444A}
.k-site-site-terms .k-bl-empty.is-on{display:block}
@container kpage (min-width: 900px){.k-site-site-terms .k-bl{grid-template-columns:232px minmax(0,1fr);gap:clamp(32px,4cqi,56px)}
.k-site-site-terms .k-bl-side{position:sticky;top:120px;align-self:start}}
.k-site-site-terms .k-sol-art{display:none;position:absolute;top:50%;right:clamp(-40px,-1cqi,0px);width:min(46%,560px);height:auto;transform:translateY(-46%);pointer-events:none}
.k-site-site-terms .k-sol-eye{margin:0 0 18px;font-family:var(--font-display);font-size:clamp(17px,1.6cqi,20px);letter-spacing:-.01em;color:#087A58}
.k-site-site-terms .k-demo{display:flex;flex-direction:column;gap:8px;margin-top:14px;font-family:var(--font-mono);font-size:12px;line-height:1.5}
.k-site-site-terms .k-demo>span{display:flex;gap:10px;padding:8px 10px;border-radius:6px;white-space:nowrap;overflow:hidden}
.k-site-site-terms .k-demo>span>i{flex:none;font-style:normal;color:#8A8A92}
.k-site-site-terms .k-demo>.is-code{background:#0F1011;color:#E3E3EA}
.k-site-site-terms .k-demo>.is-run{border:1px solid rgba(0,159,104,.4);background:#F4FFFB;color:#075E45}
@container kpage (min-width: 860px){.k-site-site-terms .k-sol-art{display:block}}
.k-site-site-terms .k-hero-art{display:none;position:absolute;width:clamp(170px,18cqi,250px);height:auto;pointer-events:none}
@container kpage (min-width: 981px){.k-site-site-terms .k-hero-art{display:block}}
.k-site-site-terms .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-site-terms .k-soc:hover{opacity:1}
.k-site-site-terms .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-site-terms a{color:#EC1F52}
.k-site-site-terms a:hover{color:#D31346}
.k-site-site-terms .k-page{container-type:inline-size;container-name:kpage}
.k-site-site-terms .k-page a:focus-visible,.k-site-site-terms .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-site-terms .k-btn{transition:filter .15s ease}
.k-site-site-terms .k-btn:hover{filter:brightness(1.12)}
.k-site-site-terms .k-link:hover,.k-site-site-terms .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-site-terms .k-card{transition:box-shadow .15s ease}
.k-site-site-terms .k-ai{transition:background-color .15s ease}
.k-site-site-terms .k-ai:hover{background:#F3F3F4 !important}
.k-site-site-terms .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-site-terms .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-site-terms .k-ai-tab:hover{background:#F9F9F9}
.k-site-site-terms .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-site-terms .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-site-terms .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-site-terms .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-site-terms .k-page section[id]{scroll-margin-top:120px}
.k-site-site-terms .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-site-terms .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-site-terms .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-site-terms .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-site-terms .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-site-terms .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-site-terms .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-site-terms .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-site-terms .k-logo{display:block}
.k-site-site-terms .k-logo-light{display:none}
.k-site-site-terms .k-logo-dark{display:block}
.k-site-site-terms .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-site-terms .k-nav-link,.k-site-site-terms .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-site-terms .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-site-terms .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-site-terms .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-site-terms .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-site-terms .k-menu.is-open{display:flex}
.k-site-site-terms .k-menu-links{display:flex;flex-direction:column}
.k-site-site-terms .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-site-terms .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-site-terms .k-dd-chev{transition:transform .15s ease}
.k-site-site-terms .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-site-terms .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-site-terms .k-dd.is-open .k-dd-panel{display:flex}
.k-site-site-terms .k-mega-col{display:flex;flex-direction:column}
.k-site-site-terms .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-site-terms .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-site-terms .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-site-terms .k-mega-feat{display:none}
.k-site-site-terms .k-mega-img{height:170px;border-radius:14px}
.k-site-site-terms .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-site-terms .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-site-terms .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-site-terms .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-site-terms .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-site-terms .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-site-terms .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-site-terms .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-site-terms .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-site-terms .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-site-terms .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-site-terms .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-site-terms .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-site-terms .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-site-terms .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-site-terms .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-site-terms .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-site-terms .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-site-terms .k-acc-ico{flex:none;color:#28FEB4}
.k-site-site-terms .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-site-terms .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-site-terms .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-site-terms .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-site-terms .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-site-terms .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-site-terms .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-site-terms .k-mint{color:#28FEB4}
.k-site-site-terms .k-red{color:#F84C77}
.k-site-site-terms .k-dim{color:#8A8A92}
.k-site-site-terms .k-white{color:#ffffff}
.k-site-site-terms .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-site-terms .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-site-terms .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-site-terms .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-site-terms .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-site-terms .k-in{padding-left:2ch}
.k-site-site-terms .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-site-terms .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-site-terms .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-site-terms .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-site-terms .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-site-terms .k-row:last-child{border-bottom:0}
.k-site-site-terms .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-site-terms .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-site-terms .k-job{display:flex;align-items:center;gap:12px}
.k-site-site-terms .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-site-terms .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-site-terms .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-site-terms .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-site-terms .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-site-terms .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-site-terms .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-site-terms .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-site-terms .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-site-terms .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-site-terms .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-site-terms .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-site-terms .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-site-terms .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-site-terms .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-site-terms .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-site-terms .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-site-terms .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-site-terms .k-trace{position:relative}
.k-site-site-terms .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-site-terms .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-site-terms .k-trace>div{position:relative;z-index:1}
.k-site-site-terms .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-site-terms .k-trace::before,.k-site-site-terms .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-site-terms .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-site-terms .k-ping.is-red{border-color:#EC1F52}
.k-site-site-terms .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-site-terms .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-site-terms .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-site-terms .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-site-terms .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-site-terms .k-code>div,.k-site-site-terms .k-job,.k-site-site-terms .k-span,.k-site-site-terms .k-stat,.k-site-site-terms .k-table,.k-site-site-terms .k-ent{animation:k-rise .5s ease both}
.k-site-site-terms .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-site-terms .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-site-terms .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-site-terms .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-site-terms .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-site-terms .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-site-terms .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-site-terms .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-site-terms .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-site-terms .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-site-terms .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-site-terms .k-job:nth-child(1){animation-delay:0ms}
.k-site-site-terms .k-job:nth-child(2){animation-delay:90ms}
.k-site-site-terms .k-job:nth-child(3){animation-delay:180ms}
.k-site-site-terms .k-job:nth-child(4){animation-delay:270ms}
.k-site-site-terms .k-job:nth-child(5){animation-delay:360ms}
.k-site-site-terms .k-span:nth-child(1){animation-delay:0ms}
.k-site-site-terms .k-span:nth-child(2){animation-delay:90ms}
.k-site-site-terms .k-span:nth-child(3){animation-delay:180ms}
.k-site-site-terms .k-span:nth-child(4){animation-delay:270ms}
.k-site-site-terms .k-span:nth-child(5){animation-delay:360ms}
.k-site-site-terms .k-stat:nth-child(2){animation-delay:100ms}
.k-site-site-terms .k-table{animation-delay:200ms}
.k-site-site-terms .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-site-terms .k-ent:not(.is-on){animation-delay:250ms}
.k-site-site-terms .k-join{animation:k-flow .9s linear infinite}
.k-site-site-terms .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-site-terms .k-live::before,.k-site-site-terms .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-site-terms .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-site-terms .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-site-terms .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-site-terms .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-site-terms .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-site-terms .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-site-terms .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-site-terms .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-site-terms .k-toggle{display:none}
.k-site-site-terms .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-site-terms .k-menu,.k-site-site-terms .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-site-terms .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-site-terms .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-site-terms .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-site-terms .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-site-terms .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-site-terms .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-site-terms .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-site-terms .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-site-terms .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-site-terms .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-site-terms .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-site-terms .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-site-terms .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-site-terms .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-site-terms .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-site-terms .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-site-terms .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-site-terms .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-site-terms .k-menu-links .k-mega-over{display:none}}
.k-site-site-terms .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-site-terms .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-site-terms .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-site-terms .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-site-terms .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-site-terms .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-site-terms .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-site-terms .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-site-terms .k-ft-bar b{font-weight:600;color:#171717}
.k-site-site-terms .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-site-terms .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-site-terms .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-site-terms .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-site-terms .k-ft-r:first-child{border-top:0}
.k-site-site-terms .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-site-terms .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-site-terms .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-site-terms .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-site-terms .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-site-terms .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-site-terms .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-site-terms .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-site-terms .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-site-terms .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-site-terms .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-site-terms .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-site-terms .k-ft-mut{color:#71717A}
.k-site-site-terms .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-site-terms .k-ft-ic.is-ok{background:#009F68}
.k-site-site-terms .k-ft-ic.is-bad{background:#EC1F52}
.k-site-site-terms .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-site-terms .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-site-terms .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-site-terms .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-site-terms .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-site-terms .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-site-terms .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-site-terms .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-site-terms .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-site-terms .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-site-terms .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-site-terms .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-site-terms .k-ft-pop{display:block}}
.k-site-site-terms .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-site-terms .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-site-terms .k-faq>summary::-webkit-details-marker{display:none}
.k-site-site-terms .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-site-terms .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-site-terms .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-site-terms .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-site-terms .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-site-terms .k-pm-side{display:flex}
.k-site-site-terms .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-site-terms .k-acc-item{flex:0 0 94px}
.k-site-site-terms .k-acc-item.is-open{flex:1 1 0}
.k-site-site-terms .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-site-terms .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-site-terms .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-site-terms .k-acc-body{flex:1;padding:32px}
.k-site-site-terms .k-acc-media{flex:1;min-height:300px}
.k-site-site-terms .k-acc-top{flex-direction:column}
.k-site-site-terms .k-side{display:flex}
.k-site-site-terms .k-join{display:block}
.k-site-site-terms .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-site-terms .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-site-terms .k-terms-toc:hover{color:#171717 !important;text-decoration:underline !important;text-underline-offset:4px}
@container kpage (min-width: 900px){.k-site-site-terms .k-terms-side{position:sticky;top:120px}}
.k-site-site-terms .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-site-terms .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-site-terms .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-site-terms .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-site-terms .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-site-terms .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-site-terms .k-ck-sw.is-on{background:#171717}
.k-site-site-terms .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-site-terms .k-ck-sw:focus-visible,.k-site-site-terms .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-site-terms .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-site-terms .k-ck-btn:hover{background:#F4F4F6}
.k-site-site-terms .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-site-terms .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-site-terms .k-ck,.k-site-site-terms .k-ck-sw,.k-site-site-terms .k-ck-sw::after{animation:none;transition:none}}
</style>
