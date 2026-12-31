<script setup lang="ts">
// Ported from the "Privacy Policy" board of the Kinotic website design.
definePageMeta({ layout: 'site', header: false, footer: false })

usePageSeo({ title: 'Privacy Policy | Kinotic', description: 'How Kinotic handles information on kinotic.ai: what we collect and what we don\'t, analytics and cookies, third-party services, and your GDPR and CCPA rights.' })

const ui = useSitePage()
</script>

<template>
  <div class="k-site-privacy-policy">
<div class="k-page" style="background: #F9F9F9; font-family: var(--font-body); color: #171717; position: relative">
<span class="k-sentinel" :ref="ui.sentRef" aria-hidden="true"></span>
<SiteNav />

<main>
<section id="home" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-top: calc(clamp(16px, 3.4cqi, 44px) + 44px + clamp(56px, 7.8cqi, 100px)); padding-bottom: clamp(40px, 5cqi, 64px)">
<h1 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(36px, 4.7cqi, 60px); line-height: 1.06; letter-spacing: -0.03em; color: #171717">Privacy Policy</h1>
<p style="margin: 20px 0 0; font-family: var(--font-mono); font-size: 13px; letter-spacing: 0.04em; color: #6B6B73">Last updated: December 29, 2026</p>
<div aria-hidden="true" style="height: 1px; margin-top: clamp(40px, 5cqi, 64px); background: #E3E3EA"></div>
</div>
</section>
<section id="policy" style="background: #ffffff">
<div style="box-sizing: content-box; max-width: 1140px; margin: 0 auto; padding-left: clamp(20px, 5.5cqi, 70px); padding-right: clamp(20px, 5.5cqi, 70px); padding-bottom: clamp(64px, 9.4cqi, 120px); display: flex; flex-wrap: wrap; align-items: flex-start; gap: 40px clamp(40px, 7cqi, 90px)">
<nav class="k-terms-side" aria-label="Table of contents" style="flex: 1 1 240px; min-width: 0; max-width: 320px">
<div style="padding-bottom: 14px; border-bottom: 1px solid #E3E3EA; font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; color: #6B6B73">Table of contents</div>
<ol style="margin: 12px 0 0; padding: 0; list-style: none"><li><a class="k-terms-toc" href="#our-commitment" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Our Commitment</a></li><li><a class="k-terms-toc" href="#information-we-do-not-collect" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Information We Do Not Collect</a></li><li><a class="k-terms-toc" href="#information-you-provide" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Information You Provide</a></li><li><a class="k-terms-toc" href="#log-and-server-data" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Log and Server Data</a></li><li><a class="k-terms-toc" href="#analytics" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Analytics</a></li><li><a class="k-terms-toc" href="#kinotic-cloud" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Kinotic Cloud and AI Assistants</a></li><li><a class="k-terms-toc" href="#how-long-we-keep-information" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">How Long We Keep Information</a></li><li><a class="k-terms-toc" href="#your-rights-gdpr-ccpa" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Your Rights (GDPR &amp; CCPA)</a></li><li><a class="k-terms-toc" href="#your-california-privacy-choices" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Your California Privacy Choices</a></li><li><a class="k-terms-toc" href="#cookies" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Cookies</a></li><li><a class="k-terms-toc" href="#third-party-services" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Third-Party Services</a></li><li><a class="k-terms-toc" href="#children-s-privacy" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Children’s Privacy</a></li><li><a class="k-terms-toc" href="#changes-to-this-policy" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Changes to This Policy</a></li><li><a class="k-terms-toc" href="#contact" style="display: block; padding: 9px 0; font-family: var(--font-body); font-size: 15px; line-height: 1.35; color: #45444A; text-decoration: none">Contact</a></li></ol>
</nav>
<div style="flex: 2.4 1 420px; min-width: 0; max-width: 760px">
<section id="our-commitment" style="margin: 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Our Commitment</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">At Kinotic, we respect your privacy. We do not sell your data. This policy describes the information we handle when you visit our website or the Kinotic Cloud portal, or use Kinotic Cloud or our open source software, including the analytics we use to improve them.</p>
</section>
<section id="information-we-do-not-collect" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Information We Do Not Collect</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We do not sell, rent, or trade your personal information. We do not build user profiles for resale. Apart from the analytics and advertising services and HubSpot, which receive data only as described below, we do not share your personal information with third parties for marketing or advertising purposes.</p>
</section>
<section id="information-you-provide" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Information You Provide</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">If you voluntarily contact us, open an issue on GitHub, or contribute to the project, any information you provide (such as your name, email, or GitHub handle) is used solely to respond to your communication or manage contributions. Messages sent through the contact form on our website are stored in HubSpot, the customer relationship management service we use to reply to them, and if you have allowed Analytics cookies, HubSpot links your message to the pages you visited on our website. Apart from that, this information is not shared with any third party.</p>
</section>
<section id="log-and-server-data" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Log and Server Data</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">Like most websites, our hosting provider may automatically record basic technical information such as IP addresses and browser types in server logs for security and reliability purposes. This data is not used to identify individual visitors and is not shared.</p>
</section>
<section id="analytics" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Analytics</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We use three analytics services to understand how visitors interact with our website so we can improve it:</p>
<ul style="margin: 14px 0 0; padding: 0 0 0 22px">
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Microsoft Clarity</strong>, a behavioral analytics service provided by Microsoft. Clarity may collect information such as pages viewed, clicks, scrolling, mouse movement, approximate geographic region, browser and device type, referring URL, and session recordings. Clarity loads on our website only after you allow Analytics cookies. Clarity automatically masks sensitive content (such as text in input fields) before it is transmitted, and Microsoft states that Clarity is GDPR and CCPA ready.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Google Analytics</strong>, a web analytics service provided by Google. Google Analytics may collect information such as pages viewed, time on page, scrolling, outbound link clicks, approximate geographic region, browser and device type, and referring URL.</li><li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">HubSpot</strong>, a marketing and customer relationship management service provided by HubSpot, Inc. HubSpot records the pages you view, along with your IP address, approximate geographic region, browser and device type, and referring URL, and sets cookies that recognize your browser on later visits. If you send us a message through our contact form, HubSpot links it to those visits. HubSpot loads on our website only after you allow Analytics cookies. Its handling of this data is governed by <a class="k-link" target="_blank" rel="noreferrer" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="https://legal.hubspot.com/privacy-policy">HubSpot’s Privacy Policy</a>.</li>
</ul>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We also record a few interactions on the website as events: when you copy the installation command, open the quickstart from the homepage’s getting-started panel, or click a button to try Kinotic Cloud.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">On the Kinotic Cloud portal at portal.kinotic.ai, we use Google Analytics only on the sign-up pages, to record when you start signing up and when your organization is created, along with the visit and engagement time Google Analytics measures automatically. Registration tokens are removed from page addresses before anything is sent. We do not use Google Analytics in the rest of the portal, and we do not use Clarity there. These events tell us how many visitors go on to sign up; they do not include your email address, your name, or your organization’s name.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We use this information in aggregate to measure site performance and usage trends, and we do not use it to identify individual visitors. If you allow Marketing cookies, Google may also use the data Google Analytics collects for advertising, including measuring ad performance and personalizing the ads you see on Google and its partners, and Microsoft may connect Clarity data to Microsoft Advertising. Their handling of this data is governed by the <a class="k-link" target="_blank" rel="noreferrer" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="https://privacy.microsoft.com/privacystatement">Microsoft Privacy Statement</a> and <a class="k-link" target="_blank" rel="noreferrer" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="https://policies.google.com/privacy">Google’s Privacy Policy</a>. You can learn more at <a class="k-link" target="_blank" rel="noreferrer" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="https://clarity.microsoft.com/">clarity.microsoft.com</a> and <a class="k-link" target="_blank" rel="noreferrer" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="https://marketingplatform.google.com/about/analytics/">Google Analytics</a>.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We use the <strong style="font-weight: 600; color: #171717">Meta Pixel</strong>, an advertising measurement service provided by Meta Platforms, to measure whether our ads on Facebook and Instagram lead to visits and sign-ups on our website. We run these ads only in the United States. When the Meta Pixel runs, it sends Meta the pages you view, along with your IP address and browser and device information. We do not send Meta your name, email address, or phone number. Whether and how it runs depends on where you are, which we learn from your IP address when a page opens.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">If you are in the United States outside California and Pennsylvania, the Meta Pixel loads for every visitor. Until you allow Marketing cookies, and whenever your browser sends a Global Privacy Control signal, it runs in Meta’s Limited Data Use mode, which limits how Meta can use this data. If you are in California or Pennsylvania, outside the United States, or we cannot tell where you are, the Meta Pixel loads only after you allow Marketing cookies. Outside California and Pennsylvania, a Global Privacy Control signal keeps Limited Data Use on even when Marketing is allowed. In California and Pennsylvania, the signal counts as an opt-out, so the Meta Pixel does not load even when Marketing is allowed; California’s choices are described under Your California Privacy Choices below. Meta’s handling of this data is governed by Meta’s Privacy Policy.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">When you create a Kinotic Cloud account and organization, and as you go on to use Kinotic Cloud, we may also tell Meta about certain events, such as signing up or reaching steps in building on Kinotic, so we can measure whether our ads lead people to sign up and build. We do this from our servers through <strong style="font-weight: 600; color: #171717">Meta’s Conversions API</strong>, separately from the Meta Pixel on our website. Each report contains the event, the time it happened, the IP address and browser user agent you signed up from, and, if they are present, the identifiers that Meta’s advertising cookies set on our website for ad clicks and browsers (known as fbc and fbp). We keep these values with your organization so that later reports can be matched to your sign-up. We do not send your name, email address, or phone number. By creating a Kinotic Cloud account, you agree to this Privacy Policy and to our <a class="k-link" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="/site-terms">Terms of Service</a>. As part of agreeing to them when you sign up, we may send these reports to Meta for every new account, wherever you are. We send them with Meta’s Limited Data Use mode turned on unless, when you signed up, you had allowed Marketing cookies and your browser did not send a Global Privacy Control signal. There are two exceptions, both for California and Pennsylvania. If you are there and your browser sent a Global Privacy Control signal when you signed up, we do not send any of these reports. If you are there and you selected “Do Not Sell or Share My Personal Information” in our footer before signing up, we do not send any either. Meta’s handling of this data is governed by Meta’s Privacy Policy.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">By default, Google Analytics runs in cookieless mode on our website and on the portal’s sign-up pages: no first- or third-party cookies are set, and visits are not linked across pageviews. Microsoft Clarity and HubSpot do not load on our website until you allow Analytics cookies. The consent banner lets you choose two categories separately: Analytics loads Microsoft Clarity and turns on its session recordings and analytics cookies, loads HubSpot and its tracking cookies, and turns on Google Analytics’ analytics cookies, and Marketing turns on advertising cookies and Google’s and Microsoft’s use of the data for advertising, and turns off the Meta Pixel’s Limited Data Use mode unless your browser sends a Global Privacy Control signal. Analytics and Marketing stay off until you turn them on, except that the Meta Pixel runs in Limited Data Use mode for visitors in the United States outside California and Pennsylvania, as described above. You can change your choice at any time with Cookie settings in the site footer. The portal’s sign-up pages apply the choice you make on the website. You can control how Google personalizes ads in <a class="k-link" target="_blank" rel="noreferrer" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="https://myadcenter.google.com/">Google’s My Ad Center</a>.</p>
</section>
<section id="kinotic-cloud" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Kinotic Cloud and AI Assistants</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">This section covers Kinotic Cloud, the service we host, whether you use it in the portal, from the command line, or through an AI assistant such as Claude or ChatGPT that you connect to it. It does not cover Kinotic software you run on your own servers.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">When you use Kinotic Cloud, we collect and store:</p>
<ul style="margin: 14px 0 0; padding: 0 0 0 22px">
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Account information</strong>, such as your name, email address, organization, how you sign in, and when you last signed in. If you sign in with a password, we store only a hash of it. We also record the country and region you signed up from and the kind of device you used.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">What you create</strong>, such as your applications, projects, code, settings, sign-in configuration, and the secrets you give us to run your applications.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Your applications’ data</strong>, which is whatever your applications store, including the accounts of the people who use them.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Logs and usage information</strong>, such as build and application logs, performance measurements, error reports, and how much you use the service.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Conversations with Kin</strong>, our built-in assistant, including your messages, its replies, and the actions it took.</li>
</ul>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">When you connect an AI assistant, we receive the requests it makes for you, such as creating an application or reading a log, and send back the results. We do not receive the rest of your conversation with it. The company that provides the assistant handles what you share with it, including the results we return, under its own privacy policy.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We use this information to provide, secure, support, and improve Kinotic Cloud, and to contact you about it. Our staff may review conversations in which Kin builds an application to find and fix problems. For the data your applications collect about their own users, you decide what is collected and why, and we handle it on your behalf to run your applications.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We share this information with service providers only as needed for these purposes:</p>
<ul style="margin: 14px 0 0; padding: 0 0 0 22px">
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Microsoft Azure</strong> stores backups, secrets, and the files of published websites, and sends our account emails.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Cloudflare</strong> delivers published websites and carries traffic to applications.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">GitHub</strong> holds your project’s code if you connect a GitHub account. Otherwise we host the code ourselves.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">AI model providers</strong>, such as Anthropic or OpenAI, receive your messages to Kin and the information it needs to answer them.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">HubSpot</strong> receives the name, email address, and organization name of each organization member who has signed in, so we can manage our relationship with our customers. It does not receive the accounts of the people who use your applications.</li>
</ul>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We may also report sign-up and usage milestones to Meta, as described under Analytics above.</p>
</section>
<section id="how-long-we-keep-information" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">How Long We Keep Information</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We keep Kinotic Cloud information for as long as we need it to provide the service:</p>
<ul style="margin: 14px 0 0; padding: 0 0 0 22px">
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Accounts, applications, projects, code, and application data</strong> are kept until you delete them or ask us to.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Logs, performance measurements, and deployment history</strong> are kept for up to 30 days. The log of a build or other run that has ended is normally deleted after 7 days.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Conversations with Kin</strong> are kept until you delete them, or until the application they are about is deleted. The detailed record of each step Kin took is deleted after about 30 days.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Daily activity counts for each organization</strong>, such as its number of applications and requests, are kept for about two years.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Sign-up information</strong>, including the advertising details described under Analytics, is kept with your organization.</li>
<li style="margin: 0 0 10px; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty"><strong style="font-weight: 600; color: #171717">Backups</strong> are kept for 30 days, so deleted information can remain in them for up to 30 days before it is gone.</li>
</ul>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">Deleting an application deletes its projects, its data, its users’ accounts, and any code we host for it. Code in your own GitHub account stays there. To delete your account or your whole organization, contact us as described under Your Rights below. We may keep information longer where the law requires it.</p>
</section>
<section id="your-rights-gdpr-ccpa" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Your Rights (GDPR &amp; CCPA)</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">Depending on where you live, you may have rights under privacy laws such as the EU General Data Protection Regulation (GDPR) or the California Consumer Privacy Act (CCPA), including the right to access, correct, or delete personal information we hold about you, and the right to opt out of the sale or sharing of personal information. We do not sell personal information. California residents can find how to opt out of sharing under Your California Privacy Choices below.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">To exercise any of these rights, please contact us through our <a class="k-link" target="_blank" rel="noreferrer" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="https://github.com/kinotic-ai/kinotic">GitHub repository</a>.</p>
</section>
<section id="your-california-privacy-choices" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Your California Privacy Choices</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">California residents can opt out of the “sharing” of their personal information for advertising. Under California law, sending visit data to an advertising service such as the Meta Pixel can count as sharing, even though we do not sell personal information.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">To opt out, select “Do Not Sell or Share My Personal Information” in the footer of any page on our website. It turns Marketing off for you and leaves your Analytics choice as it was. You can also turn Marketing off at any time in Cookie settings.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">In California, the Meta Pixel does not load until you turn on Marketing. If your browser sends a Global Privacy Control signal, we treat it as a request to opt out of sharing, and the Meta Pixel does not load even when Marketing is on. If you turn Marketing off after the Meta Pixel has loaded, it stops sending data right away. If we cannot tell where you are, the Meta Pixel loads only after you allow Marketing.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">The sign-up reports we send to Meta from our servers, described under Analytics above, work differently. We send one for every new account as part of agreeing to our Terms of Service and this Privacy Policy at sign-up. If you are in California or Pennsylvania and you select “Do Not Sell or Share My Personal Information”, we do not send a sign-up report for your account. We also do not send one if you are in California or Pennsylvania and your browser sends a Global Privacy Control signal. If you turn on Marketing cookies again later, the opt-out from that link ends. If you live somewhere else, selecting that link, or turning Marketing off, does not stop the report; it is sent with Meta’s Limited Data Use mode turned on instead.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">To exercise your California privacy rights in another way, please contact us through our GitHub repository.</p>
</section>
<section id="cookies" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Cookies</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We may use cookies or similar browser storage for essential site functionality, and for analytics and advertising when you allow those categories in the consent banner. The Meta Pixel, described under Analytics above, may also set cookies or use similar browser storage when it runs. If you turn Analytics off after HubSpot has loaded, its tracking cookies are deleted. If you arrive from one of our ads or another campaign link, our sign-up links carry which ad or campaign it was (such as its name and number, which are the same for everyone who sees it), so that if you sign up for Kinotic Cloud we know which one you came from. If you allow marketing cookies, we also keep that link’s details, including the ad’s click ID, in a cookie of our own for 90 days.</p>
</section>
<section id="third-party-services" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Third-Party Services</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">Our website may link to third-party services such as GitHub. Those services have their own privacy policies, and we encourage you to review them. Kinotic does not control and is not responsible for the privacy practices of third-party sites.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">Some pages include videos hosted on YouTube. The player loads from YouTube’s privacy-enhanced domain (youtube-nocookie.com) only after you click play, at which point YouTube receives your request and handles it under <a class="k-link" target="_blank" rel="noreferrer" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="https://policies.google.com/privacy">Google’s Privacy Policy</a>.</p>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">Our investor page embeds a presentation hosted on Figma. The embed loads when the page opens, at which point Figma receives your request and handles it under <a class="k-link" target="_blank" rel="noreferrer" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="https://www.figma.com/legal/privacy/">Figma’s Privacy Policy</a>.</p>
</section>
<section id="children-s-privacy" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Children’s Privacy</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">Our Services are not directed to children under 13, and we do not knowingly collect personal information from children.</p>
</section>
<section id="changes-to-this-policy" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Changes to This Policy</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">We may update this Privacy Policy from time to time. We will post any changes on this page with an updated “Last updated” date.</p>
</section>
<section id="contact" style="margin: clamp(40px, 4.4cqi, 56px) 0 0; scroll-margin-top: 120px">
<h2 style="margin: 0; font-family: var(--font-display); font-weight: 600; font-size: clamp(22px, 2.2cqi, 28px); line-height: 1.2; letter-spacing: -0.02em; color: #171717">Contact</h2>
<p style="margin: 14px 0 0; font-family: var(--font-body); font-size: clamp(16px, 1.4cqi, 17px); line-height: 1.6; color: #45444A; text-wrap: pretty">If you have questions about this Privacy Policy, please reach out through our <a class="k-link" target="_blank" rel="noreferrer" style="color: #171717; text-decoration: underline; text-underline-offset: 4px" href="https://github.com/kinotic-ai/kinotic">GitHub repository</a>.</p>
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
.k-site-privacy-policy .k-pr-seg{display:inline-flex;align-items:center;gap:8px;padding:9px 20px;border:0;border-radius:999px;background:transparent;font-family:var(--font-mono);font-size:13px;color:#6B6B73;cursor:pointer;transition:background .2s ease,color .2s ease}
.k-site-privacy-policy .k-pr-seg.is-on{background:#171717;color:#ffffff}
.k-site-privacy-policy .k-pr-save{padding:2px 8px;border-radius:999px;background:#CDF8E6;font-size:11px;color:#087A58}
.k-site-privacy-policy .k-pr-chip{padding:9px 16px;border:1px solid #E3E3EA;border-radius:999px;background:#ffffff;font-family:var(--font-mono);font-size:13px;color:#171717;cursor:pointer;transition:border-color .2s ease,color .2s ease,background .2s ease}
.k-site-privacy-policy .k-pr-chip:hover{border-color:#A1A1AA}
.k-site-privacy-policy .k-pr-chip.is-on{border-color:#087A58;background:#E9FDF5;color:#087A58}
.k-site-privacy-policy .k-pr-plan{position:relative;display:flex;flex-direction:column;min-width:0;box-sizing:border-box;padding:30px 26px 28px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff;transition:border-color .2s ease,box-shadow .2s ease}
.k-site-privacy-policy .k-pr-plan.is-sel{border-color:#087A58;background:linear-gradient(180deg,#F4FFFB,#ffffff 45%);box-shadow:var(--shadow-sm)}
.k-site-privacy-policy .k-pr-flag{display:none;position:absolute;top:-12px;left:26px;padding:4px 10px;border-radius:999px;background:#087A58;font-family:var(--font-mono);font-size:11px;letter-spacing:.06em;text-transform:uppercase;color:#ffffff}
.k-site-privacy-policy .k-pr-plan.is-sel .k-pr-flag{display:block}
.k-site-privacy-policy .k-pr-cta{box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:46px;margin-top:22px;padding:0 18px;border:1px solid #171717;border-radius:var(--radius-sm);background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-privacy-policy .k-pr-plan.is-sel .k-pr-cta{background:#171717;color:#ffffff}
.k-site-privacy-policy .k-pr-t{border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff;overflow:hidden}
.k-site-privacy-policy .k-pr-r{display:grid;grid-template-columns:minmax(0,1fr) 84px 84px;align-items:center;border-top:1px solid #E3E3EA}
.k-site-privacy-policy .k-pr-r>div{min-width:0;box-sizing:border-box;padding:14px 10px;font-family:var(--font-body);font-size:15px;line-height:1.5;color:#2B2A32;text-align:center}
.k-site-privacy-policy .k-pr-r>div:first-child{padding-left:18px;text-align:left}
.k-site-privacy-policy .k-pr-r>div:last-child{align-self:stretch;display:flex;flex-direction:column;align-items:center;justify-content:center;background:#F4FFFB}
.k-site-privacy-policy .k-pr-r.is-head{border-top:0}
.k-site-privacy-policy .k-pr-r.is-head>div{font-family:var(--font-display);font-weight:600;font-size:14px;color:#171717}
.k-site-privacy-policy .k-pr-r.is-head small{display:block;margin-top:4px;font-family:var(--font-mono);font-weight:400;font-size:11px;color:#6B6B73}
.k-site-privacy-policy .k-pr-g{padding:22px 18px 10px;border-top:1px solid #E3E3EA;font-family:var(--font-mono);font-size:12px;letter-spacing:.12em;text-transform:uppercase;color:#6B6B73}
.k-site-privacy-policy .k-pr-txt{font-family:var(--font-mono);font-size:12.5px;color:#45444A}
@container kpage (min-width: 760px){.k-site-privacy-policy .k-pr-r{grid-template-columns:minmax(0,1fr) 200px 200px}
.k-site-privacy-policy .k-pr-r>div{padding:16px 16px}
.k-site-privacy-policy .k-pr-r>div:first-child{padding-left:24px}
.k-site-privacy-policy .k-pr-r.is-head>div{font-size:17px}
.k-site-privacy-policy .k-pr-g{padding:28px 24px 10px}}
.k-site-privacy-policy .k-vs{border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff;overflow:hidden}
.k-site-privacy-policy .k-vs-r{display:grid;grid-template-columns:minmax(0,1fr);border-top:1px solid #E3E3EA}
.k-site-privacy-policy .k-vs-r:first-child{border-top:0}
.k-site-privacy-policy .k-vs-r>div{min-width:0;box-sizing:border-box;padding:14px 22px;font-family:var(--font-body);font-size:16px;line-height:1.5;color:#2B2A32}
.k-site-privacy-policy .k-vs-r>div:first-child{padding-top:20px;font-family:var(--font-display);font-weight:500;font-size:18px;color:#171717}
.k-site-privacy-policy .k-vs-r>div:last-child{padding-bottom:20px}
.k-site-privacy-policy .k-vs-r>div::before{display:block;margin-bottom:4px;font-family:var(--font-mono);font-size:11px;letter-spacing:.12em;text-transform:uppercase;color:#71717A}
.k-site-privacy-policy .k-vs-r>div:nth-child(2)::before{content:"Lovable"}
.k-site-privacy-policy .k-vs-r>div:nth-child(3)::before{content:"Kinotic";color:#087A58}
.k-site-privacy-policy .k-vs-r.is-head{display:none}
.k-site-privacy-policy .k-vs-r>div:nth-child(3){background:#F4FFFB}
@container kpage (min-width: 820px){.k-site-privacy-policy .k-vs-r{grid-template-columns:minmax(0,0.6fr) minmax(0,1fr) minmax(0,1fr)}
.k-site-privacy-policy .k-vs-r>div{padding:22px 24px}
.k-site-privacy-policy .k-vs-r>div+div{border-left:1px solid #E3E3EA}
.k-site-privacy-policy .k-vs-r>div::before{display:none}
.k-site-privacy-policy .k-vs-r.is-head{display:grid}
.k-site-privacy-policy .k-vs-r.is-head>div{padding:16px 24px;font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.12em;text-transform:uppercase;color:#71717A}
.k-site-privacy-policy .k-vs-r.is-head>div:nth-child(3){color:#087A58}}
.k-site-privacy-policy .k-ar{display:grid;grid-template-columns:minmax(0,1fr);gap:36px}
.k-site-privacy-policy .k-ar-rail{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,200px),1fr));gap:24px 32px;align-content:start}
.k-site-privacy-policy .k-ar-cap{margin:0 0 12px;padding-bottom:10px;border-bottom:1px solid #E3E3EA;font-family:var(--font-mono);font-size:11px;letter-spacing:.14em;text-transform:uppercase;color:#71717A}
.k-site-privacy-policy .k-ar-body{min-width:0;max-width:700px;font-family:var(--font-body);font-size:17px;line-height:1.6;color:#2B2A32}
.k-site-privacy-policy .k-ar-body>p{margin:0 0 20px;text-wrap:pretty}
.k-site-privacy-policy .k-ar-body>h2{margin:44px 0 16px;font-family:var(--font-display);font-weight:500;font-size:clamp(24px,2.5cqi,30px);line-height:1.2;letter-spacing:-.02em;color:#171717;text-wrap:balance}
.k-site-privacy-policy .k-ar-body a{color:#171717;font-weight:500;text-underline-offset:3px}
.k-site-privacy-policy .k-ar-code{margin:28px 0;padding:clamp(20px,3cqi,36px);border-radius:10px;background:#EFEEEA;overflow-x:auto;font-family:var(--font-mono);font-size:13.500px;line-height:1.9;color:#171717;white-space:pre}
.k-site-privacy-policy .k-ar-note{font-style:italic;color:#45444A}
.k-site-privacy-policy .k-ar-share{display:inline-flex;align-items:center;justify-content:center;width:36px;height:36px;border:1px solid #E3E3EA;border-radius:8px;background:#ffffff;color:#171717;cursor:pointer;text-decoration:none}
.k-site-privacy-policy .k-ar-share:hover{border-color:#171717}
.k-site-privacy-policy .k-ar-share>img{width:15px;height:15px;filter:brightness(0)}
.k-site-privacy-policy .k-ar-pn{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,280px),1fr));gap:1px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#E3E3EA;overflow:hidden}
.k-site-privacy-policy .k-ar-pn>a{display:flex;flex-direction:column;gap:10px;min-width:0;box-sizing:border-box;padding:26px 28px;background:#ffffff;text-decoration:none;color:#171717;transition:background .2s ease}
.k-site-privacy-policy .k-ar-pn>a:hover{background:#F4FFFB}
.k-site-privacy-policy .k-ar-pn>a.is-next{align-items:flex-end;text-align:right}
.k-site-privacy-policy .k-ar-pn span{display:inline-flex;align-items:center;gap:8px;font-family:var(--font-mono);font-size:12px;letter-spacing:.1em;text-transform:uppercase;color:#087A58}
.k-site-privacy-policy .k-ar-pn b{font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.25;letter-spacing:-.01em;text-wrap:balance}
@container kpage (min-width: 900px){.k-site-privacy-policy .k-ar{grid-template-columns:232px minmax(0,1fr);gap:clamp(40px,6cqi,84px)}
.k-site-privacy-policy .k-ar-rail{grid-template-columns:minmax(0,1fr);position:sticky;top:120px}}
.k-site-privacy-policy .k-bl{display:grid;grid-template-columns:minmax(0,1fr);gap:32px}
.k-site-privacy-policy .k-bl-cap{margin:0 0 14px;font-family:var(--font-body);font-size:14px;color:#71717A}
.k-site-privacy-policy .k-bl-g{border-top:1px solid #E3E3EA}
.k-site-privacy-policy .k-bl-g:last-child{border-bottom:1px solid #E3E3EA}
.k-site-privacy-policy .k-bl-btn{display:flex;align-items:center;gap:12px;width:100%;box-sizing:border-box;min-height:52px;margin:4px 0;padding:0 12px;border:0;border-radius:8px;background:transparent;font-family:var(--font-display);font-weight:500;font-size:18px;letter-spacing:-.01em;color:#171717;text-align:left;cursor:pointer}
.k-site-privacy-policy .k-bl-btn:hover{background:#F1F1EE}
.k-site-privacy-policy .k-bl-btn.is-on{background:#E9E7E2}
.k-site-privacy-policy .k-bl-btn:focus-visible{outline:2px solid var(--brand-600);outline-offset:2px}
.k-site-privacy-policy .k-bl-btn>svg{flex:none;transition:transform .2s ease}
.k-site-privacy-policy .k-bl-g.is-open>.k-bl-btn>svg{transform:rotate(90deg)}
.k-site-privacy-policy .k-bl-sub{display:none;padding:0 0 8px}
.k-site-privacy-policy .k-bl-g.is-open>.k-bl-sub{display:block}
.k-site-privacy-policy .k-bl-btn.is-sub{min-height:42px;margin:0;font-family:var(--font-body);font-weight:400;font-size:16px;letter-spacing:0}
.k-site-privacy-policy .k-bl-btn.is-sub::before{content:"";flex:none;width:5px;height:5px;margin:0 4px 0 5px;background:#BDBDC4}
.k-site-privacy-policy .k-bl-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(min(100%,250px),1fr));gap:20px}
.k-site-privacy-policy .k-bl-card{display:flex;flex-direction:column;min-width:0;box-sizing:border-box;padding:10px 10px 22px;border:1px solid #E3E3EA;border-radius:22px;background:#ffffff;transition:box-shadow .2s ease,transform .2s ease}
.k-site-privacy-policy .k-bl-card:hover{box-shadow:0 14px 36px rgba(23,23,23,.08);transform:translateY(-2px)}
.k-site-privacy-policy .k-bl-card.is-hide{display:none}
.k-site-privacy-policy .k-bl-tile{position:relative;display:flex;aspect-ratio:16 / 9;border-radius:14px;overflow:hidden;background:#EFEEEA}
.k-site-privacy-policy .k-bl-tile>div{flex:1 1 50%;min-width:0;box-sizing:border-box;display:flex;flex-direction:column;justify-content:space-between;padding:12px 12px 14px}
.k-site-privacy-policy .k-bl-tile>div>span{font-family:var(--font-mono);font-size:10px;letter-spacing:.08em;text-transform:uppercase;color:#71717A}
.k-site-privacy-policy .k-bl-tile>div>b{font-family:var(--font-display);font-weight:500;font-size:clamp(14px,1.45cqi,17px);line-height:1.15;letter-spacing:-.02em;color:#171717;text-wrap:balance}
.k-site-privacy-policy .k-bl-tile>svg{flex:1 1 50%;min-width:0;height:100%}
.k-site-privacy-policy .k-bl-meta{display:flex;flex-wrap:wrap;gap:4px 18px;margin:16px 10px 0;font-family:var(--font-body);font-size:13px;color:#71717A}
.k-site-privacy-policy .k-bl-meta>span:first-child{text-transform:uppercase;letter-spacing:.02em}
.k-site-privacy-policy .k-bl-t{margin:12px 10px 0;font-family:var(--font-display);font-weight:400;font-size:17px;line-height:1.35;letter-spacing:-.01em;color:#171717;text-wrap:pretty}
.k-site-privacy-policy .k-bl-empty{display:none;margin:0;padding:40px 0;font-family:var(--font-body);font-size:16px;color:#45444A}
.k-site-privacy-policy .k-bl-empty.is-on{display:block}
@container kpage (min-width: 900px){.k-site-privacy-policy .k-bl{grid-template-columns:232px minmax(0,1fr);gap:clamp(32px,4cqi,56px)}
.k-site-privacy-policy .k-bl-side{position:sticky;top:120px;align-self:start}}
.k-site-privacy-policy .k-sol-art{display:none;position:absolute;top:50%;right:clamp(-40px,-1cqi,0px);width:min(46%,560px);height:auto;transform:translateY(-46%);pointer-events:none}
.k-site-privacy-policy .k-sol-eye{margin:0 0 18px;font-family:var(--font-display);font-size:clamp(17px,1.6cqi,20px);letter-spacing:-.01em;color:#087A58}
.k-site-privacy-policy .k-demo{display:flex;flex-direction:column;gap:8px;margin-top:14px;font-family:var(--font-mono);font-size:12px;line-height:1.5}
.k-site-privacy-policy .k-demo>span{display:flex;gap:10px;padding:8px 10px;border-radius:6px;white-space:nowrap;overflow:hidden}
.k-site-privacy-policy .k-demo>span>i{flex:none;font-style:normal;color:#8A8A92}
.k-site-privacy-policy .k-demo>.is-code{background:#0F1011;color:#E3E3EA}
.k-site-privacy-policy .k-demo>.is-run{border:1px solid rgba(0,159,104,.4);background:#F4FFFB;color:#075E45}
@container kpage (min-width: 860px){.k-site-privacy-policy .k-sol-art{display:block}}
.k-site-privacy-policy .k-hero-art{display:none;position:absolute;width:clamp(170px,18cqi,250px);height:auto;pointer-events:none}
@container kpage (min-width: 981px){.k-site-privacy-policy .k-hero-art{display:block}}
.k-site-privacy-policy .k-soc{opacity:.6;transition:opacity .2s ease}
.k-site-privacy-policy .k-soc:hover{opacity:1}
.k-site-privacy-policy .k-serif{font-family:'Newsreader',Georgia,serif;font-weight:300;font-size:1.08em;letter-spacing:0;font-optical-sizing:none;font-variation-settings:'opsz' 20;font-variant-ligatures:none}
.k-site-privacy-policy a{color:#EC1F52}
.k-site-privacy-policy a:hover{color:#D31346}
.k-site-privacy-policy .k-page{container-type:inline-size;container-name:kpage}
.k-site-privacy-policy .k-page a:focus-visible,.k-site-privacy-policy .k-page button:focus-visible{outline:2px solid #EC1F52;outline-offset:3px}
.k-site-privacy-policy .k-btn{transition:filter .15s ease}
.k-site-privacy-policy .k-btn:hover{filter:brightness(1.12)}
.k-site-privacy-policy .k-link:hover,.k-site-privacy-policy .k-nav-link:hover{text-decoration:underline !important;text-underline-offset:4px}
.k-site-privacy-policy .k-card{transition:box-shadow .15s ease}
.k-site-privacy-policy .k-ai{transition:background-color .15s ease}
.k-site-privacy-policy .k-ai:hover{background:#F3F3F4 !important}
.k-site-privacy-policy .k-ai-bar{display:flex;gap:6px;padding:6px;border:1px solid #E3E3EA;border-radius:16px;background:#ffffff}
.k-site-privacy-policy .k-ai-tab{flex:1 1 0;min-width:0;display:flex;flex-direction:column;align-items:center;gap:3px;padding:20px 12px 18px;border:0;border-radius:11px;background:transparent;cursor:pointer;text-align:center;transition:background-color .15s ease}
.k-site-privacy-policy .k-ai-tab:hover{background:#F9F9F9}
.k-site-privacy-policy .k-ai-tab.is-on{background:#F3F3F4;box-shadow:inset 0 0 0 1.5px #171717}
.k-site-privacy-policy .k-card:hover{box-shadow:0 0 0 1px #009F68,var(--shadow-md)}
.k-site-privacy-policy .k-grain{position:relative;isolation:isolate;overflow:hidden}
.k-site-privacy-policy .k-grain::before{content:"";position:absolute;inset:0;z-index:-1;background-image:url(/images/site/grain.png);background-size:240px 240px;opacity:.14;pointer-events:none}
.k-site-privacy-policy .k-page section[id]{scroll-margin-top:120px}
.k-site-privacy-policy .k-sentinel{position:absolute;top:0;left:0;width:1px;height:25px;pointer-events:none}
.k-site-privacy-policy .k-nav{position:sticky;top:0;z-index:60;height:0;--k-ink:#171717;--k-line:#E3E3EA}
.k-site-privacy-policy .k-nav.is-scrolled{--k-ink:#171717;--k-line:#E3E3EA}
.k-site-privacy-policy .k-nav-pad{box-sizing:border-box;padding:0;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-privacy-policy .k-nav.is-scrolled .k-nav-pad{padding:clamp(12px,1.9cqi,24px) clamp(12px,1.9cqi,24px) 0}
.k-site-privacy-policy .k-nav-bar{box-sizing:border-box;padding:clamp(16px,2.4cqi,32px) clamp(16px,2.2cqi,28px) 0;border-radius:12px;transition:padding .35s cubic-bezier(.4,0,.2,1)}
.k-site-privacy-policy .k-nav.is-menu .k-nav-bar{padding-bottom:20px;background:#ffffff}
.k-site-privacy-policy .k-nav.is-scrolled .k-nav-bar{padding:20px 20px 20px 23px;background:#ffffff;box-shadow:0 10px 34px rgba(8,9,10,.16)}
.k-site-privacy-policy .k-logo{display:block}
.k-site-privacy-policy .k-logo-light{display:none}
.k-site-privacy-policy .k-logo-dark{display:block}
.k-site-privacy-policy .k-nav-row{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px 24px}
.k-site-privacy-policy .k-nav-link,.k-site-privacy-policy .k-dd-btn{font-family:var(--font-display);font-size:16px;color:var(--k-ink);text-decoration:none}
.k-site-privacy-policy .k-nav-cta{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border-radius:4px;background:linear-gradient(90deg,#FF2D7A,#EC1F52);font-family:var(--font-mono);font-size:14px;color:#ffffff;text-decoration:none}
.k-site-privacy-policy .k-nav.is-scrolled .k-nav-cta{background:#28FEB4;color:#08090A}
.k-site-privacy-policy .k-toggle{display:inline-flex;align-items:center;justify-content:center;width:44px;height:44px;padding:0;border:1px solid var(--k-line);border-radius:4px;background:transparent;color:var(--k-ink);cursor:pointer}
.k-site-privacy-policy .k-menu{display:none;flex-basis:100%;flex-direction:column;align-items:stretch;gap:16px;padding:8px 0 4px}
.k-site-privacy-policy .k-menu.is-open{display:flex}
.k-site-privacy-policy .k-menu-links{display:flex;flex-direction:column}
.k-site-privacy-policy .k-menu-links a{display:flex;align-items:center;min-height:48px;border-bottom:1px solid var(--k-line)}
.k-site-privacy-policy .k-dd-btn{display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;min-height:48px;padding:0;border:0;border-bottom:1px solid var(--k-line);background:transparent;cursor:pointer}
.k-site-privacy-policy .k-dd-chev{transition:transform .15s ease}
.k-site-privacy-policy .k-dd.is-open .k-dd-chev{transform:rotate(180deg)}
.k-site-privacy-policy .k-dd-panel{display:none;flex-direction:column;padding-left:16px}
.k-site-privacy-policy .k-dd.is-open .k-dd-panel{display:flex}
.k-site-privacy-policy .k-mega-col{display:flex;flex-direction:column}
.k-site-privacy-policy .k-mega-h{margin:18px 0 4px;font-family:var(--font-mono);font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8A8A92}
.k-site-privacy-policy .k-mega-link{font-family:var(--font-display);font-size:15px;color:var(--k-ink);text-decoration:none}
.k-site-privacy-policy .k-mega-link:hover{text-decoration:underline;text-underline-offset:4px}
.k-site-privacy-policy .k-mega-feat{display:none}
.k-site-privacy-policy .k-mega-img{height:170px;border-radius:14px}
.k-site-privacy-policy .k-mega-img.is-red{background:radial-gradient(ellipse 75% 85% at 18% 0%,#C4204C 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#A81B42 0%,transparent 100%),#1A0B10}
.k-site-privacy-policy .k-mega-img.is-mint{background:radial-gradient(ellipse 75% 85% at 18% 0%,#1FCB94 0%,transparent 100%),radial-gradient(ellipse 60% 70% at 100% 100%,#17A377 0%,transparent 100%),#0C0D0F}
.k-site-privacy-policy .k-mega-ft{margin-top:26px;font-family:var(--font-display);font-weight:600;font-size:17px;line-height:1.2;color:#171717}
.k-site-privacy-policy .k-mega-fp{margin:8px 0 0;font-family:var(--font-body);font-size:14px;line-height:1.45;color:#45444A}
.k-site-privacy-policy .k-menu-links .k-mega-more{align-self:flex-start;gap:10px;min-height:44px;margin-top:14px;border-bottom:0;font-family:var(--font-mono);font-size:13px;color:#171717;text-decoration:none}
.k-site-privacy-policy .k-mega-more span{text-decoration:underline;text-underline-offset:5px}
.k-site-privacy-policy .k-scrim{display:none;position:absolute;inset:0;z-index:40;width:100%;height:100%;padding:0;border:0;background:rgba(8,9,10,.4);-webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);cursor:default}
.k-site-privacy-policy .k-scrim.is-on{display:block}
@keyframes k-pop{from{opacity:0;transform:translate(-50%,-10px)}to{opacity:1;transform:translate(-50%,0)}}
@keyframes k-fade{from{opacity:0}to{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-privacy-policy .k-scrim.is-on{animation:k-fade .2s ease}}
.k-site-privacy-policy .k-acc{display:flex;flex-direction:column;gap:12px}
.k-site-privacy-policy .k-acc-item{display:flex;flex-direction:column;min-width:0;border-radius:12px;overflow:hidden;color:#ffffff;background:linear-gradient(100deg,rgba(12,13,15,0) 60%,rgba(236,31,82,.3) 100%),#0C0D0F}
.k-site-privacy-policy .k-acc-item.is-open{background:linear-gradient(196deg,rgba(236,31,82,.25) 0%,rgba(8,9,10,0) 22%),#08090A}
.k-site-privacy-policy .k-acc-tab{display:flex;align-items:center;gap:16px;width:100%;min-height:64px;padding:0 24px;border:0;background:transparent;color:#ffffff;cursor:pointer;text-align:left;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2}
.k-site-privacy-policy .k-acc-num{font-family:var(--font-mono);font-weight:400;font-size:12px;letter-spacing:.08em;color:#8A8A92}
.k-site-privacy-policy .k-acc-body{display:none;flex-direction:column;padding:0 24px 24px}
.k-site-privacy-policy .k-acc-item.is-open .k-acc-body{display:flex}
.k-site-privacy-policy .k-acc-media{display:flex;flex-direction:column;min-height:240px;box-sizing:border-box;border:1px solid #2B2A32;border-radius:8px;background:#0F1011;overflow:hidden;font-family:var(--font-mono);font-size:13px;line-height:1.5;color:#BDC1C9}
.k-site-privacy-policy .k-acc-top{display:flex;align-items:center;gap:14px}
.k-site-privacy-policy .k-acc-ico{flex:none;color:#28FEB4}
.k-site-privacy-policy .k-win-bar{display:flex;align-items:center;gap:7px;padding:10px 14px;border-bottom:1px solid #2B2A32;background:#171717;font-size:12px;color:#8A8A92}
.k-site-privacy-policy .k-dot{flex:none;width:8px;height:8px;border-radius:50%;background:#45444A}
.k-site-privacy-policy .k-win-title{flex:1;min-width:0;margin-left:8px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.k-site-privacy-policy .k-live{display:flex;align-items:center;gap:6px;color:#28FEB4;white-space:nowrap}
.k-site-privacy-policy .k-live::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4;box-shadow:0 0 0 3px rgba(40,254,180,.25)}
.k-site-privacy-policy .k-win-body{flex:1;display:flex;min-width:0;min-height:0}
.k-site-privacy-policy .k-pad{flex:1;min-width:0;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:18px 20px}
.k-site-privacy-policy .k-mint{color:#28FEB4}
.k-site-privacy-policy .k-red{color:#F84C77}
.k-site-privacy-policy .k-dim{color:#8A8A92}
.k-site-privacy-policy .k-white{color:#ffffff}
.k-site-privacy-policy .k-side{display:none;flex:0 0 150px;flex-direction:column;gap:2px;padding:14px 10px;border-right:1px solid #2B2A32;font-size:12px}
.k-site-privacy-policy .k-file{padding:5px 8px;border-radius:4px;color:#8A8A92}
.k-site-privacy-policy .k-file.is-on{background:#101E19;color:#28FEB4}
.k-site-privacy-policy .k-code{flex:1;min-width:0;padding:16px 18px;overflow:hidden;white-space:nowrap}
.k-site-privacy-policy .k-ln{display:inline-block;width:30px;color:#6B6B73}
.k-site-privacy-policy .k-in{padding-left:2ch}
.k-site-privacy-policy .k-ents{flex:1;min-width:0;display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:14px 0;padding:20px}
.k-site-privacy-policy .k-ent{flex:1 1 170px;max-width:240px;min-width:0;border:1px solid #2B2A32;border-radius:8px;background:#171717;overflow:hidden}
.k-site-privacy-policy .k-ent.is-on{border-color:#28FEB4;box-shadow:0 0 28px rgba(40,254,180,.12)}
.k-site-privacy-policy .k-ent-h{display:flex;align-items:center;gap:8px;padding:9px 12px;border-bottom:1px solid #2B2A32;color:#ffffff}
.k-site-privacy-policy .k-row{display:flex;justify-content:space-between;gap:12px;padding:7px 12px;border-bottom:1px solid rgba(255,255,255,.05)}
.k-site-privacy-policy .k-row:last-child{border-bottom:0}
.k-site-privacy-policy .k-join{display:none;flex:0 0 52px;height:1.5px;background:repeating-linear-gradient(90deg,#28FEB4 0 5px,transparent 5px 8px)}
.k-site-privacy-policy .k-caret{display:inline-block;width:7px;height:14px;margin-left:3px;vertical-align:-2px;background:#28FEB4}
.k-site-privacy-policy .k-job{display:flex;align-items:center;gap:12px}
.k-site-privacy-policy .k-st{flex:none;display:flex;align-items:center;justify-content:center;width:18px;height:18px;box-sizing:border-box;border-radius:50%;border:1.5px solid #45444A;color:#08090A}
.k-site-privacy-policy .k-st.is-done{border-color:#28FEB4;background:#28FEB4}
.k-site-privacy-policy .k-st.is-run{border-color:#28FEB4;box-shadow:0 0 0 4px rgba(40,254,180,.2)}
.k-site-privacy-policy .k-st.is-run::before{content:"";width:6px;height:6px;border-radius:50%;background:#28FEB4}
.k-site-privacy-policy .k-tag{margin-left:auto;padding:2px 7px;border:1px solid rgba(40,254,180,.6);border-radius:3px;background:#101E19;font-size:11px;letter-spacing:.08em;color:#28FEB4}
.k-site-privacy-policy .k-track{height:4px;margin-top:6px;border-radius:2px;background:#2B2A32;overflow:hidden}
.k-site-privacy-policy .k-fill{display:block;width:72%;height:100%;background:linear-gradient(90deg,#009F68,#28FEB4)}
.k-site-privacy-policy .k-stats{display:flex;flex-wrap:wrap;gap:12px}
.k-site-privacy-policy .k-stat{flex:1 1 120px;min-width:0;padding:12px 14px;border:1px solid #2B2A32;border-radius:8px;background:#171717}
.k-site-privacy-policy .k-stat-l{font-size:11px;letter-spacing:.1em;color:#8A8A92}
.k-site-privacy-policy .k-stat-v{font-family:var(--font-display);font-weight:600;font-size:24px;line-height:1.2;color:#ffffff}
.k-site-privacy-policy .k-table{border:1px solid #2B2A32;border-radius:8px;overflow:hidden}
.k-site-privacy-policy .k-span{display:grid;grid-template-columns:minmax(84px,150px) 1fr;align-items:center;gap:12px}
.k-site-privacy-policy .k-lane{display:block;height:10px;border-radius:5px;background:rgba(255,255,255,.04)}
.k-site-privacy-policy .k-bar{display:block;height:100%;border-radius:5px;background:#28FEB4}
.k-site-privacy-policy .k-bar.is-slow{background:#EC1F52;box-shadow:0 0 0 4px rgba(236,31,82,.2)}
.k-site-privacy-policy .k-acc-title{display:none;margin:0;font-family:var(--font-display);font-weight:500;letter-spacing:-.02em}
.k-site-privacy-policy .k-acc-desc{margin:16px 0 0;font-family:var(--font-body);font-size:16px;line-height:1.4;color:#BDC1C9}
@property --k-a{syntax:"<angle>";inherits:false;initial-value:0deg}
@keyframes k-trace{to{--k-a:360deg}}
.k-site-privacy-policy .k-trace{position:relative}
.k-site-privacy-policy .k-trace::before{content:"";position:absolute;inset:-3px;z-index:0;border-radius:13px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);mask-image:conic-gradient(from var(--k-a,0deg),transparent 0%,transparent 72%,rgba(0,0,0,.35) 85%,#000 93%,transparent 96%);pointer-events:none}
.k-site-privacy-policy .k-trace::after{content:"";position:absolute;inset:0;z-index:0;border-radius:10px;background:#0B0C0D;pointer-events:none}
.k-site-privacy-policy .k-trace>div{position:relative;z-index:1}
.k-site-privacy-policy .k-trace-glow{position:absolute;inset:-26px;z-index:-1;border-radius:38px;background:linear-gradient(90deg,#28FEB4 0%,#28FEB4 42%,#EC1F52 58%,#EC1F52 100%);-webkit-mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);mask-image:conic-gradient(from calc(var(--k-a,0deg) - 18deg),transparent 0%,transparent 56%,#000 86%,transparent 100%);filter:blur(46px);opacity:.22;pointer-events:none}
@media (prefers-reduced-motion: no-preference){.k-site-privacy-policy .k-trace::before,.k-site-privacy-policy .k-trace-glow{animation:k-trace 9s linear infinite}}
.k-site-privacy-policy .k-ping{position:absolute;width:12px;height:12px;margin:-6px 0 0 -6px;box-sizing:border-box;border:1.5px solid #28FEB4;border-radius:50%;opacity:0;pointer-events:none}
.k-site-privacy-policy .k-ping.is-red{border-color:#EC1F52}
.k-site-privacy-policy .k-ping.is-lg{width:36px;height:36px;margin:-18px 0 0 -18px}
.k-site-privacy-policy .k-cursor{position:absolute;background:#0C0D0F;opacity:0;pointer-events:none}
@keyframes k-ping{0%{opacity:.75;transform:scale(.7)}80%,100%{opacity:0;transform:scale(2.6)}}
@keyframes k-ping-lg{0%{opacity:.6;transform:scale(1)}80%,100%{opacity:0;transform:scale(1.6)}}
@keyframes k-cursor{0%,49%{opacity:0}50%,100%{opacity:1}}
@media (prefers-reduced-motion: no-preference){.k-site-privacy-policy .k-ping{animation:k-ping 2.8s ease-out infinite}
.k-site-privacy-policy .k-ping.is-lg{animation-name:k-ping-lg}
.k-site-privacy-policy .k-cursor{animation:k-cursor 1.1s steps(1) infinite}}
@keyframes k-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes k-grow{from{transform:scaleX(0)}to{transform:scaleX(1)}}
@keyframes k-pulse{0%,100%{box-shadow:0 0 0 3px rgba(40,254,180,.28)}50%{box-shadow:0 0 0 8px rgba(40,254,180,0)}}
@keyframes k-pulse-red{0%,100%{box-shadow:0 0 0 4px rgba(236,31,82,.22)}50%{box-shadow:0 0 0 9px rgba(236,31,82,0)}}
@keyframes k-blink{0%,49%{opacity:1}50%,100%{opacity:0}}
@keyframes k-fillin{from{width:34%}to{width:72%}}
@keyframes k-flow{to{background-position:8px 0}}
@keyframes k-glow{0%,100%{box-shadow:0 0 28px rgba(40,254,180,.12)}50%{box-shadow:0 0 38px rgba(40,254,180,.26)}}
@media (prefers-reduced-motion: no-preference){.k-site-privacy-policy .k-code>div,.k-site-privacy-policy .k-job,.k-site-privacy-policy .k-span,.k-site-privacy-policy .k-stat,.k-site-privacy-policy .k-table,.k-site-privacy-policy .k-ent{animation:k-rise .5s ease both}
.k-site-privacy-policy .k-code>div:nth-child(1){animation-delay:0ms}
.k-site-privacy-policy .k-code>div:nth-child(2){animation-delay:45ms}
.k-site-privacy-policy .k-code>div:nth-child(3){animation-delay:90ms}
.k-site-privacy-policy .k-code>div:nth-child(4){animation-delay:135ms}
.k-site-privacy-policy .k-code>div:nth-child(5){animation-delay:180ms}
.k-site-privacy-policy .k-code>div:nth-child(6){animation-delay:225ms}
.k-site-privacy-policy .k-code>div:nth-child(7){animation-delay:270ms}
.k-site-privacy-policy .k-code>div:nth-child(8){animation-delay:315ms}
.k-site-privacy-policy .k-code>div:nth-child(9){animation-delay:360ms}
.k-site-privacy-policy .k-code>div:nth-child(10){animation-delay:405ms}
.k-site-privacy-policy .k-code>div:nth-child(11){animation-delay:450ms}
.k-site-privacy-policy .k-job:nth-child(1){animation-delay:0ms}
.k-site-privacy-policy .k-job:nth-child(2){animation-delay:90ms}
.k-site-privacy-policy .k-job:nth-child(3){animation-delay:180ms}
.k-site-privacy-policy .k-job:nth-child(4){animation-delay:270ms}
.k-site-privacy-policy .k-job:nth-child(5){animation-delay:360ms}
.k-site-privacy-policy .k-span:nth-child(1){animation-delay:0ms}
.k-site-privacy-policy .k-span:nth-child(2){animation-delay:90ms}
.k-site-privacy-policy .k-span:nth-child(3){animation-delay:180ms}
.k-site-privacy-policy .k-span:nth-child(4){animation-delay:270ms}
.k-site-privacy-policy .k-span:nth-child(5){animation-delay:360ms}
.k-site-privacy-policy .k-stat:nth-child(2){animation-delay:100ms}
.k-site-privacy-policy .k-table{animation-delay:200ms}
.k-site-privacy-policy .k-ent.is-on{animation:k-rise .5s ease both,k-glow 3.2s ease-in-out .6s infinite}
.k-site-privacy-policy .k-ent:not(.is-on){animation-delay:250ms}
.k-site-privacy-policy .k-join{animation:k-flow .9s linear infinite}
.k-site-privacy-policy .k-caret{animation:k-blink 1.1s steps(1) infinite}
.k-site-privacy-policy .k-live::before,.k-site-privacy-policy .k-st.is-run{animation:k-pulse 2.2s ease-in-out infinite}
.k-site-privacy-policy .k-fill{animation:k-fillin 1.6s cubic-bezier(.2,.7,.2,1) .45s both}
.k-site-privacy-policy .k-bar{transform-origin:left center;animation:k-grow .7s cubic-bezier(.2,.7,.2,1) both}
.k-site-privacy-policy .k-span:nth-child(1) .k-bar{animation-delay:150ms}
.k-site-privacy-policy .k-span:nth-child(2) .k-bar{animation-delay:240ms}
.k-site-privacy-policy .k-span:nth-child(3) .k-bar{animation-delay:330ms}
.k-site-privacy-policy .k-span:nth-child(4) .k-bar{animation-delay:420ms}
.k-site-privacy-policy .k-span:nth-child(5) .k-bar{animation-delay:510ms}
.k-site-privacy-policy .k-span .k-bar.is-slow{animation:k-grow .7s cubic-bezier(.2,.7,.2,1) 420ms both,k-pulse-red 2.4s ease-in-out 1.2s infinite}}
@container kpage (min-width: 1100px){.k-site-privacy-policy .k-toggle{display:none}
.k-site-privacy-policy .k-nav.is-menu:not(.is-scrolled) .k-nav-bar{padding-bottom:0;background:transparent}
.k-site-privacy-policy .k-menu,.k-site-privacy-policy .k-menu.is-open{display:flex;flex:1 1 auto;flex-direction:row;align-items:center;justify-content:flex-end;gap:44px;padding:0}
.k-site-privacy-policy .k-menu-links{flex-direction:row;align-items:center;gap:44px;margin:0 auto}
.k-site-privacy-policy .k-menu-links a{min-height:44px;border-bottom:0}
.k-site-privacy-policy .k-dd-btn{width:auto;min-height:44px;border-bottom:0}
.k-site-privacy-policy .k-dd-panel{position:absolute;top:calc(clamp(16px,2.4cqi,32px) + 64px);left:50%;transform:translateX(-50%);z-index:20;box-sizing:border-box;width:min(860px,calc(100% - 48px));padding:0;flex-direction:row;border-radius:18px;background:#ffffff;box-shadow:0 30px 80px rgba(8,9,10,.4);overflow:hidden}
.k-site-privacy-policy .k-nav.is-scrolled .k-dd-panel{top:calc(clamp(12px,1.9cqi,24px) + 96px)}
.k-site-privacy-policy .k-dd-panel.is-narrow{width:min(640px,calc(100% - 48px))}
.k-site-privacy-policy .k-dd.is-open .k-dd-panel{animation:k-pop .22s ease}
.k-site-privacy-policy .k-mega-cols{flex:1 1 0;min-width:0;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px;padding:50px}
.k-site-privacy-policy .k-dd-panel.is-narrow .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-privacy-policy .k-mega-h{margin:0 0 22px;font-family:var(--font-display);font-weight:600;font-size:16px;letter-spacing:0;text-transform:none;color:#171717}
.k-site-privacy-policy .k-menu-links .k-mega-link{min-height:36px;font-size:14.5px;color:#45444A}
.k-site-privacy-policy .k-menu-links .k-mega-link:hover{color:#171717}
.k-site-privacy-policy .k-mega-feat{display:flex;flex-direction:column;flex:0 0 390px;box-sizing:border-box;padding:50px;border-left:1px solid #E3E3EA}
.k-site-privacy-policy .k-dd-panel.is-lead{width:min(980px,calc(100% - 48px))}
.k-site-privacy-policy .k-dd-panel.is-lead .k-mega-feat{order:-1;border-left:0;border-right:1px solid #E3E3EA}
.k-site-privacy-policy .k-dd-panel.is-lead .k-mega-cols{grid-template-columns:minmax(0,1fr)}
.k-site-privacy-policy .k-mega-split{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:24px;align-content:start}
.k-site-privacy-policy .k-mega-split .k-mega-h{grid-column:1 / -1}
.k-site-privacy-policy .k-menu-links .k-mega-over{display:none}}
.k-site-privacy-policy .k-ft{display:flex;flex-wrap:wrap;gap:0 8px;padding:10px;border:1px solid #E3E3EA;border-radius:var(--radius-xl);background:#ffffff}
.k-site-privacy-policy .k-ft-stage{position:relative;flex:1 1 400px;min-width:0;box-sizing:border-box;display:flex;align-items:center;justify-content:center;min-height:clamp(290px,31cqi,380px);padding:clamp(18px,3cqi,40px);border-radius:var(--radius-lg);overflow:hidden;background:#F4F4F6}
.k-site-privacy-policy .k-ft-stage::before{content:"";position:absolute;inset:0;opacity:0;transition:opacity .45s ease;background:radial-gradient(120% 90% at 100% 100%,rgba(236,31,82,.34),transparent 60%),#0C0D0F}
.k-site-privacy-policy .k-ft-stage.is-mint::before{background:radial-gradient(120% 90% at 0% 100%,rgba(40,254,180,.2),transparent 60%),#0C0D0F}
.k-site-privacy-policy .k-ft.is-on .k-ft-stage::before{opacity:1}
.k-site-privacy-policy .k-ft-win{position:relative;width:100%;max-width:460px;box-sizing:border-box;border:1px solid #E3E3EA;border-radius:10px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1);transition:box-shadow .45s ease,border-color .45s ease;overflow:hidden;font-family:var(--font-body);font-size:11px;line-height:1.4;color:#171717}
.k-site-privacy-policy .k-ft.is-on .k-ft-win{border-color:transparent;box-shadow:0 18px 50px rgba(0,0,0,.35)}
.k-site-privacy-policy .k-ft-bar{display:flex;align-items:center;gap:6px;padding:8px 12px;border-bottom:1px solid #E5E5E7;white-space:nowrap;overflow:hidden;font-size:10.5px;color:#71717A}
.k-site-privacy-policy .k-ft-bar b{font-weight:600;color:#171717}
.k-site-privacy-policy .k-ft-body{display:flex;flex-direction:column;gap:9px;padding:12px}
.k-site-privacy-policy .k-ft-h{display:flex;align-items:center;justify-content:space-between;gap:8px;font-family:var(--font-display);font-weight:500;font-size:15px;line-height:1.2;white-space:nowrap}
.k-site-privacy-policy .k-ft-tbl{border:1px solid #E5E5E7;border-radius:8px;overflow:hidden}
.k-site-privacy-policy .k-ft-r{display:flex;align-items:center;gap:10px;padding:7px 10px;border-top:1px solid #EFEFF1;white-space:nowrap}
.k-site-privacy-policy .k-ft-r:first-child{border-top:0}
.k-site-privacy-policy .k-ft-r.is-head{padding:6px 10px;background:#FAFAFA;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-privacy-policy .k-ft-r>span{flex:1 1 0;min-width:0;overflow:hidden;text-overflow:ellipsis}
.k-site-privacy-policy .k-ft-r>.is-fit{flex:none;overflow:visible}
.k-site-privacy-policy .k-ft-r>.is-wide{flex:1.7 1 0}
.k-site-privacy-policy .k-ft-chip{display:inline-block;padding:1px 7px;border:1px solid #E5E5E7;border-radius:999px;background:#FAFAFA;font-family:var(--font-body);font-size:9.5px;font-weight:600;color:#45444A}
.k-site-privacy-policy .k-ft-chip.is-ok{border-color:#BBF7D0;background:#F0FDF4;color:#15803D}
.k-site-privacy-policy .k-ft-chip.is-bad{border-color:#FECDD3;background:#FFF1F2;color:#BE123C}
.k-site-privacy-policy .k-ft-chip.is-warn{border-color:#FDE68A;background:#FFFBEB;color:#B45309}
.k-site-privacy-policy .k-ft-chip.is-info{border-color:#BFDBFE;background:#EFF6FF;color:#1D4ED8}
.k-site-privacy-policy .k-ft-btn{flex:none;padding:4px 9px;border-radius:6px;background:#171717;font-family:var(--font-body);font-weight:400;font-size:10.5px;color:#ffffff}
.k-site-privacy-policy .k-ft-field{display:flex;align-items:center;gap:6px;padding:5px 9px;border:1px solid #E5E5E7;border-radius:6px;color:#71717A;white-space:nowrap;overflow:hidden}
.k-site-privacy-policy .k-ft-mono{font-family:var(--font-mono);font-size:10.5px}
.k-site-privacy-policy .k-ft-mut{color:#71717A}
.k-site-privacy-policy .k-ft-ic{flex:none;display:inline-flex;align-items:center;justify-content:center;width:14px;height:14px;border-radius:50%;box-sizing:border-box}
.k-site-privacy-policy .k-ft-ic.is-ok{background:#009F68}
.k-site-privacy-policy .k-ft-ic.is-bad{background:#EC1F52}
.k-site-privacy-policy .k-ft-ic.is-run{border:2px solid #009F68}
.k-site-privacy-policy .k-ft-ic.is-wait{border:1.5px solid #D4D4D8}
.k-site-privacy-policy .k-ft-track{position:relative;height:6px;border-radius:3px;background:#F1F1F3}
.k-site-privacy-policy .k-ft-track>i{position:absolute;top:0;bottom:0;border-radius:3px;background:#009F68}
.k-site-privacy-policy .k-ft-pop{display:none;position:absolute;right:clamp(10px,2cqi,24px);bottom:clamp(10px,2cqi,22px);width:176px;box-sizing:border-box;padding:11px;border:1px solid #E5E5E7;border-radius:10px;background:#ffffff;box-shadow:0 16px 40px rgba(0,0,0,.28);font-family:var(--font-body);font-size:10.5px;line-height:1.45;color:#171717}
.k-site-privacy-policy .k-ft-pop-h{margin-bottom:7px;font-size:9.5px;font-weight:600;letter-spacing:.06em;text-transform:uppercase;color:#71717A}
.k-site-privacy-policy .k-ft-pop-r{display:flex;justify-content:space-between;gap:8px;padding:3px 0;white-space:nowrap}
.k-site-privacy-policy .k-ft-copy{flex:1.1 1 320px;min-width:0;box-sizing:border-box;display:grid;grid-template-columns:minmax(0,1fr);align-content:center;justify-items:start;padding:clamp(24px,3.6cqi,46px)}
.k-site-privacy-policy .k-ft-eye{align-self:start;margin:0 0 24px;font-family:var(--font-mono);font-weight:400;font-size:16px;letter-spacing:.06em;text-transform:uppercase;color:#087A58}
.k-site-privacy-policy .k-ft-more{display:inline-flex;align-items:center;gap:8px;margin-top:22px;font-family:var(--font-mono);font-size:14px;color:#171717;text-decoration:none}
.k-site-privacy-policy .k-ft-more>span{padding-bottom:3px;border-bottom:1px solid #171717}
.k-site-privacy-policy .k-ft-more:hover>span{border-bottom-color:var(--brand-600)}
@container kpage (min-width: 620px){.k-site-privacy-policy .k-ft-pop{display:block}}
.k-site-privacy-policy .k-faq{border-bottom:1px solid #E3E3EA}
.k-site-privacy-policy .k-faq>summary{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:28px 0;list-style:none;cursor:pointer;font-family:var(--font-display);font-weight:500;font-size:20px;line-height:1.2;color:#171717}
.k-site-privacy-policy .k-faq>summary::-webkit-details-marker{display:none}
.k-site-privacy-policy .k-faq>summary:focus-visible{outline:2px solid var(--brand-600);outline-offset:4px;border-radius:4px}
.k-site-privacy-policy .k-faq-ch{flex:none;transition:transform .25s ease}
.k-site-privacy-policy .k-faq[open] .k-faq-ch{transform:rotate(180deg)}
.k-site-privacy-policy .k-faq>p{margin:-8px 0 0;padding:0 42px 28px 0;font-family:var(--font-body);font-size:16px;line-height:1.45;color:#45444A}
.k-site-privacy-policy .k-pm-side{display:none}
@container kpage (min-width: 981px){.k-site-privacy-policy .k-pm-side{display:flex}
.k-site-privacy-policy .k-acc{flex-direction:row;gap:20px;min-height:555px}
.k-site-privacy-policy .k-acc-item{flex:0 0 94px}
.k-site-privacy-policy .k-acc-item.is-open{flex:1 1 0}
.k-site-privacy-policy .k-acc-tab{flex:1;flex-direction:column;justify-content:space-between;padding:24px 0;min-height:0}
.k-site-privacy-policy .k-acc-label{writing-mode:vertical-rl;transform:rotate(180deg);white-space:nowrap}
.k-site-privacy-policy .k-acc-item.is-open .k-acc-tab{display:none}
.k-site-privacy-policy .k-acc-body{flex:1;padding:32px}
.k-site-privacy-policy .k-acc-media{flex:1;min-height:300px}
.k-site-privacy-policy .k-acc-top{flex-direction:column}
.k-site-privacy-policy .k-side{display:flex}
.k-site-privacy-policy .k-join{display:block}
.k-site-privacy-policy .k-acc-title{display:block;margin-top:36px;font-size:32px;line-height:1.15}
.k-site-privacy-policy .k-acc-desc{margin-top:12px;max-width:640px}}
.k-site-privacy-policy .k-terms-toc:hover{color:#171717 !important;text-decoration:underline !important;text-underline-offset:4px}
@container kpage (min-width: 900px){.k-site-privacy-policy .k-terms-side{position:sticky;top:120px}}
.k-site-privacy-policy .k-ck-anchor{position:sticky;bottom:0;z-index:90;height:0}
.k-site-privacy-policy .k-ck{position:absolute;left:0;right:0;bottom:clamp(12px,2.4cqi,28px);display:flex;justify-content:center;padding:0 clamp(12px,3cqi,24px);pointer-events:none;animation:k-fade .2s ease}
.k-site-privacy-policy .k-ck-card{pointer-events:auto;box-sizing:border-box;width:100%;max-width:731px;max-height:calc(100vh - 24px);overflow:auto;padding:clamp(18px,2.4cqi,25px);border:1px solid #E3E3EA;border-radius:20px;background:#ffffff;box-shadow:0 14px 36px rgba(23,23,23,.1)}
.k-site-privacy-policy .k-ck-row{display:flex;align-items:center;justify-content:space-between;gap:16px 24px;padding:24px 0;border-bottom:1px solid #E3E3EA}
.k-site-privacy-policy .k-ck-sw{flex:none;position:relative;width:44px;height:24px;padding:0;border:0;border-radius:999px;background:#C9C9D0;cursor:pointer;transition:background .18s ease}
.k-site-privacy-policy .k-ck-sw::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#ffffff;transition:transform .18s ease}
.k-site-privacy-policy .k-ck-sw.is-on{background:#171717}
.k-site-privacy-policy .k-ck-sw.is-on::after{transform:translateX(20px)}
.k-site-privacy-policy .k-ck-sw:focus-visible,.k-site-privacy-policy .k-ck-btn:focus-visible{outline:2px solid #EC1F52;outline-offset:2px}
.k-site-privacy-policy .k-ck-btn{box-sizing:border-box;display:inline-flex;align-items:center;justify-content:center;min-height:44px;padding:0 24px;border:1px solid #171717;border-radius:4px;background:#ffffff;font-family:var(--font-mono);font-size:14px;color:#171717;cursor:pointer;transition:background .18s ease,color .18s ease}
.k-site-privacy-policy .k-ck-btn:hover{background:#F4F4F6}
.k-site-privacy-policy .k-ck-btn.is-main{background:#171717;color:#ffffff}
.k-site-privacy-policy .k-ck-btn.is-main:hover{background:#2B2A32}
@media (prefers-reduced-motion: reduce){.k-site-privacy-policy .k-ck,.k-site-privacy-policy .k-ck-sw,.k-site-privacy-policy .k-ck-sw::after{animation:none;transition:none}}
</style>
