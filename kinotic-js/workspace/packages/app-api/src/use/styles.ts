const INTRO: string = '30s cubic-bezier(.3,.7,.2,1) 1 both'

/**
 * The styles of the kinotic-use element's shadow root.
 */
export const USE_STYLES: string = `
:host { font-family: Inter, system-ui, sans-serif; display: inline-block; }
* { box-sizing: border-box; }
button { font: inherit; cursor: pointer; }
.mark { display: block; overflow: visible; }
.gaze { animation: kGaze 7s ease-in-out infinite; }
.eye { transform-box: fill-box; transform-origin: center; animation: kBlink 4.2s ease-in-out infinite; }
.open { display: inline-flex; align-items: center; gap: 8px; height: 36px; padding: 0 16px 0 12px; border: 0;
  border-radius: 999px; background: #101010; color: #fff; font: 600 14px Figtree, Inter, system-ui, sans-serif; }
button:focus-visible { outline: 2px solid #3B82F6; outline-offset: 2px; }

.drawer { --s0: #fff; --s50: rgb(245,247,250); --s100: rgb(240,241,245); --s200: rgb(230,231,235); --s300: #d4d4d8; --s500: rgb(121,123,128);
  --s600: rgb(79,81,89); --s700: rgb(58,59,64); --s950: rgb(16,16,16); --red50: rgb(254,242,242); --red200: rgb(254,202,202);
  --red600: rgb(220,38,38); --red700: rgb(185,28,28); --green700: rgb(21,128,61);
  --headline: linear-gradient(100deg, #1F1F1F 30%, #0FB98A 80%, #28FEB4 100%);
  position: fixed; top: 8px; bottom: 8px; right: 8px; width: min(444px, calc(100vw - 16px)); z-index: 2147483000; display: flex;
  background: var(--s0); color: var(--s950); border: 1px solid var(--s200); border-radius: 12px;
  box-shadow: 0 12px 48px rgba(0,0,0,.16); transform: translateX(calc(100% + 16px)); visibility: hidden;
  transition: transform .5s cubic-bezier(.32,.72,0,1), visibility .5s, width .3s; }
:host([side="left"]) .drawer { right: auto; left: 8px; transform: translateX(calc(-100% - 16px)); }
.drawer.shown, :host([side="left"]) .drawer.shown { transform: none; visibility: visible; }
.drawer.expanded { width: calc(100vw - 16px); }
.drawer.expanded .messages, .drawer.expanded .composer { padding-inline: clamp(24px, 7%, 140px); }
.chat { position: relative; flex: 1; min-width: 0; display: flex; flex-direction: column; }

.preview { display: none; flex: 1.6; min-width: 0; flex-direction: column; border-left: 1px solid var(--s200); background: var(--s50);
  border-radius: 0 12px 12px 0; overflow: hidden; }
.drawer.expanded.previewing .preview, :host([layout="builder"]) .preview { display: flex; }
.drawer.expanded.previewing .chat, :host([layout="builder"]) .chat { flex: 0 0 min(444px, 42%); }
.drawer.expanded.previewing .messages, .drawer.expanded.previewing .composer { padding-inline: 24px; }
.preview header { gap: 8px; padding: 0 16px; border-bottom: 1px solid var(--s200); background: var(--s0); }
.preview .tab { display: flex; align-items: center; gap: 8px; min-height: 44px; margin: 0 auto -1px 0; padding: 0 12px;
  border-bottom: 2px solid var(--s950); font-size: 13px; font-weight: 500; }
.preview .address { min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; padding: 6px 12px;
  border: 1px solid var(--s200); border-radius: 999px; font: 12px 'JetBrains Mono', 'Fira Code', ui-monospace, monospace; color: var(--s500); }
.preview .address[hidden] { display: none; }
.preview .icon { flex-shrink: 0; width: 44px; height: 44px; color: var(--s500); }
.preview .icon:hover, .preview .icon[aria-pressed="true"] { background: none; color: var(--s950); }
.preview .stage { flex: 1; min-height: 0; display: flex; justify-content: center; padding: 24px; }
.preview iframe { flex: 1; min-width: 0; max-width: 100%; border: 1px solid var(--s200); border-radius: 12px; background: #fff;
  box-shadow: 0 1px 3px rgba(16,16,16,.06); }
.preview.phone-size iframe { flex: 0 1 390px; }
.preview iframe[hidden], .preview .waiting[hidden] { display: none; }
.preview .waiting { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 12px;
  color: var(--s500); font-size: 13px; text-align: center; }
.preview .waiting p { margin: 0; max-width: 260px; }

:host([layout="builder"]) { display: block; height: 100%; }
:host([layout="builder"]) .open, :host([layout="builder"]) .expand, :host([layout="builder"]) .close { display: none; }
:host([layout="builder"]) .drawer { position: static; width: 100%; height: 100%; transform: none; visibility: visible; border: 0;
  border-radius: 0; box-shadow: none; transition: none; }
:host([layout="builder"]) .preview { flex: 1; border-radius: 0; }
:host([layout="builder"]) .chat { flex: 0 1 480px; }
:host([layout="builder"]) .chat > header { display: none; }
:host([layout="builder"]) .messages { padding-top: 24px; }
.card.served { display: flex; align-items: center; gap: 8px; padding: 10px 12px; color: inherit; text-decoration: none; font-size: 13px; }
.card.served span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tools { display: flex; align-items: center; justify-content: flex-end; gap: 6px; }
.hint { margin-right: auto; font-size: 12px; color: var(--s500); }
.tools .mic { width: 44px; height: 44px; border-radius: 999px; }
.mic[hidden] { display: none; }
.mic[aria-pressed="true"] { background: var(--red50); color: var(--red600); }

header { display: flex; align-items: center; gap: 4px; padding: 14px 14px 10px 16px; }
header h2 { flex: 1; display: flex; align-items: center; gap: 6px; margin: 0 0 0 4px; font: 600 15px Figtree, Inter, system-ui, sans-serif; }
.icon { display: inline-flex; align-items: center; justify-content: center; width: 30px; height: 30px; border: 0; border-radius: 8px;
  background: transparent; color: var(--s600); }
.icon:hover, .icon[aria-pressed="true"], .icon[aria-expanded="true"] { background: var(--s100); }

.menu { position: absolute; top: 52px; left: 12px; right: 12px; max-width: 420px; max-height: 70%; overflow-y: auto; z-index: 4; padding: 6px;
  background: var(--s0); border: 1px solid var(--s200); border-radius: 12px; box-shadow: 0 12px 32px rgba(0,0,0,.14); font-size: 13px; }
.menu[hidden] { display: none; }
.menu h3 { margin: 10px 8px 4px; font-size: 11px; font-weight: 600; letter-spacing: .04em; text-transform: uppercase; color: var(--s500); }
.menu .row { display: flex; align-items: center; gap: 2px; }
.menu .item { flex: 1; min-width: 0; display: flex; align-items: center; gap: 8px; padding: 8px; border: 0; border-radius: 8px; background: transparent;
  color: inherit; text-align: left; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.menu .item:hover { background: var(--s50); }
.menu .text { flex: 1; padding: 8px; overflow-wrap: anywhere; }
.menu .none { padding: 6px 8px; color: var(--s500); }
.icon.on { color: var(--s950); }
.icon.on svg { fill: currentColor; }

.messages { flex: 1; overflow-y: auto; padding: 4px 24px 12px; display: flex; flex-direction: column; gap: 20px; font-size: 15px; line-height: 23px; }
/* a card clips its overflow, which lets a flex column shrink it to nothing once the chat is taller than the drawer */
.messages > * { flex-shrink: 0; }
.empty { flex: 1; display: flex; flex-direction: column; justify-content: center; gap: 14px; }
.empty h3 { margin: 0; font: 700 30px/1.15 Figtree, Inter, system-ui, sans-serif; letter-spacing: -.02em; background: var(--headline);
  -webkit-background-clip: text; background-clip: text; color: transparent; }
.empty p { margin: 0; color: var(--s600); }
.recent { display: flex; flex-direction: column; gap: 2px; margin: 10px -8px 0; }
.recent h4 { margin: 0 8px 4px; font-size: 11px; font-weight: 600; letter-spacing: .04em; text-transform: uppercase; color: var(--s500); }
.recent button { display: flex; align-items: center; gap: 8px; padding: 8px; border: 0; border-radius: 8px; background: transparent;
  color: var(--s700); font-size: 13px; text-align: left; }
.recent button:hover { background: var(--s50); }
.recent svg { flex: none; color: var(--s500); }
.recent span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.intro { position: relative; width: 80px; height: 84px; cursor: pointer; }
.intro svg { overflow: visible; }
.orbit { position: absolute; left: -10px; top: 0; pointer-events: none; animation: kOrbitFade ${INTRO}; }
.orbit.back { z-index: 1; } .orbit.front { z-index: 3; }
.orbit ellipse { animation: kDash 30s linear 1 both; }
.burst { position: absolute; left: 0; top: 0; z-index: 1; pointer-events: none; }
.burst .long { animation: kSpark 30s linear 1 both; } .burst .short { animation: kSpark2 30s linear 1 both; }
.seed { position: absolute; left: 6px; top: 8px; z-index: 2; animation: kSeedOut ${INTRO}; }
.intro-mark { position: absolute; left: 8px; top: 16px; z-index: 2; opacity: 0; transform-origin: 50% 100%; animation: kMarkIn ${INTRO}; }
.intro-gradient { position: absolute; inset: 0; animation: kKinGradIntro 30s linear 1 both, kKinGradCycle 5s ease-in-out 30s infinite; }

.message { overflow-wrap: anywhere; white-space: pre-wrap; animation: kFadeUp .2s ease-out; }
.message.assistant { white-space: normal; display: flex; flex-direction: column; gap: 10px; }
.message.assistant > * { margin: 0; }
.message h3 { font: 600 17px/1.3 Figtree, Inter, system-ui, sans-serif; }
.message h4 { font: 600 15px/1.35 Figtree, Inter, system-ui, sans-serif; }
.message h5, .message h6 { font-size: 14px; font-weight: 600; }
.message h3:not(:first-child), .message h4:not(:first-child) { margin-top: 6px; }
.message ul { padding: 0; list-style: none; display: flex; flex-direction: column; gap: 4px; }
.message li { display: flex; gap: 8px; }
.message li.level1 { margin-left: 18px; } .message li.level2 { margin-left: 36px; } .message li.level3 { margin-left: 54px; }
.message .marker { flex: none; min-width: 12px; color: var(--s500); font-variant-numeric: tabular-nums; }
.message a { color: #2563EB; text-underline-offset: 2px; }
.message pre { padding: 10px 12px; border-radius: 8px; background: var(--s50); border: 1px solid var(--s200); overflow-x: auto; }
.message pre code { padding: 0; background: transparent; white-space: pre; }
.message .table { overflow-x: auto; border: 1px solid var(--s200); border-radius: 8px; }
.message table { width: 100%; border-collapse: collapse; font-size: 13px; }
.message th, .message td { padding: 7px 10px; text-align: left; vertical-align: top; border-bottom: 1px solid var(--s200); }
.message th { background: var(--s50); font-weight: 600; white-space: nowrap; }
.message tr:last-child td { border-bottom: 0; }
/* sits in the gap under its reply, and shows while the reply or the button itself is pointed at or focused */
.copy { align-self: flex-start; margin: -14px 0 -12px -6px; width: 26px; height: 26px; opacity: 0; transition: opacity .15s; }
.message.assistant:hover + .copy, .copy:hover, .copy:focus-visible { opacity: 1; }
.slot { display: none; }
.message.user { align-self: flex-end; max-width: 85%; padding: 10px 16px; border-radius: 20px; background: #DBFBEF; color: #0B3B2C; line-height: 22px; }
code { font: 13px "Fira Code", ui-monospace, monospace; background: var(--s100); padding: 1px 5px; border-radius: 4px; }
.caret { display: inline-block; width: 7px; height: 15px; margin-left: 2px; vertical-align: -2px; border-radius: 2px;
  background: linear-gradient(180deg, #28FEB4, #3B82F6); animation: kCaret 1s steps(1) infinite; }
.progress { display: flex; align-items: center; gap: 8px; color: var(--s500); font-size: 12px; }
.progress .mark { flex: none; }
.work summary { list-style: none; cursor: pointer; width: fit-content; max-width: 100%; }
.work summary::-webkit-details-marker { display: none; }
.work summary svg:last-child { flex: none; transition: transform .15s; }
.work[open] summary svg:last-child { transform: rotate(90deg); }
.work .label { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.work ol { margin: 8px 0 0 7px; padding: 0 0 0 16px; border-left: 1px solid var(--s200); list-style: none;
  display: flex; flex-direction: column; gap: 6px; color: var(--s500); font-size: 12px; }
/* the line that names the step being taken stands in for the line that says the assistant is working */
.work.live + .progress { display: none; }
.result { display: flex; align-items: center; gap: 6px; font-size: 13px; color: var(--s500); }
.result.approved { color: var(--green700); font-weight: 500; }

.card { border: 1px solid var(--s200); border-radius: 12px; overflow: hidden; font-size: 13px; animation: kFadeUp .2s ease-out; }
.card .title { font-size: 14px; font-weight: 600; }
.card .actions { display: flex; align-items: center; gap: 4px; }
.card button { height: 30px; padding: 0 12px; border-radius: 8px; border: 1px solid transparent; background: transparent; color: var(--s700);
  font-size: 13px; font-weight: 500; }
.card button:hover { background: var(--s50); }
.card .icon { width: 30px; padding: 0; color: var(--s600); }
.card button.primary { background: var(--s950); color: var(--s0); }
.card button.outlined { border-color: var(--s200); }
.card button.danger { background: var(--red600); color: #fff; }
.approval .head { display: flex; flex-wrap: wrap; align-items: baseline; gap: 8px; padding: 12px 14px; background: var(--s50); }
.approval .details { display: grid; grid-template-columns: auto 1fr; gap: 6px 12px; padding: 12px 14px; color: var(--s700); }
.approval .details .name { color: var(--s500); }
.approval .details .value { font-family: "Fira Code", ui-monospace, monospace; overflow-wrap: anywhere; }
.approval .actions, .approval .result { padding: 0 14px 14px; }
.approval.destructive { border-color: var(--red200); }
.approval.destructive .head { background: var(--red50); }
.approval.destructive .title { color: var(--red700); }
.error { display: flex; flex-direction: column; gap: 8px; padding: 14px; }
.error .title { display: flex; align-items: center; gap: 8px; color: var(--red700); }
.error .title::before { content: ""; width: 8px; height: 8px; border-radius: 999px; background: var(--red600); }
.error .body { color: var(--s700); overflow-wrap: anywhere; }
.view .head { display: flex; align-items: center; gap: 8px; padding: 6px 6px 6px 14px; border-bottom: 1px solid var(--s200); }
.view .title { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.view .body { min-height: 48px; }
.view .status { padding: 14px; color: var(--s600); overflow-wrap: anywhere; }

.composer { padding: 0 24px 20px; }
form { display: flex; flex-direction: column; gap: 12px; margin: 0; padding: 14px 14px 12px 16px; border: 1px solid var(--s300); border-radius: 16px;
  box-shadow: 0 1px 2px rgba(16,16,16,.05); }
form:focus-within { border-color: var(--s500); }
textarea { border: 0; outline: 0; resize: none; background: transparent; color: inherit; font: 16px/24px Inter, system-ui, sans-serif;
  min-height: 48px; max-height: 144px; padding: 0; field-sizing: content; }
textarea::placeholder { color: var(--s500); }
.send { align-self: flex-end; display: inline-flex; align-items: center; justify-content: center; width: 44px; height: 44px; border: 0;
  border-radius: 999px; background: var(--s950); color: var(--s0); }
.send:disabled { background: var(--s200); color: var(--s500); cursor: default; }
.note { margin: 10px 0 0; text-align: center; font-size: 12px; color: var(--s500); }

@keyframes kGaze { 0%,18% { transform: translate(0,0) } 24%,34% { transform: translate(-9px,-2px) } 40%,52% { transform: translate(8px,1px) }
  58%,72% { transform: translate(2px,-5px) } 78%,100% { transform: translate(0,0) } }
@keyframes kBlink { 0%,44%,48%,86%,90%,100% { transform: scaleY(1) } 46%,88% { transform: scaleY(.08) } }
@keyframes kFadeUp { from { opacity: 0; transform: translateY(4px) } to { opacity: 1; transform: none } }
@keyframes kCaret { 0%,100% { opacity: 1 } 50% { opacity: 0 } }
@keyframes kSeedOut { 0% { opacity: 0; transform: scale(.3) rotate(-120deg); animation-timing-function: cubic-bezier(.34,1.56,.64,1) }
  1.4% { opacity: 1; transform: scale(1) rotate(0); animation-timing-function: cubic-bezier(.2,0,0,1) }
  2.4% { opacity: 1; transform: scale(1.06) rotate(25deg); animation-timing-function: cubic-bezier(.3,0,.8,.15) }
  3.5% { opacity: 1; transform: scale(0) rotate(120deg) } 3.6%,100% { opacity: 0; transform: scale(0) rotate(120deg) } }
@keyframes kMarkIn { 0%,3.49% { opacity: 0; transform: translateY(-12px) scale(0) }
  3.5% { opacity: 1; transform: translateY(-12px) scale(0); animation-timing-function: cubic-bezier(.05,.7,.1,1) }
  4.1% { opacity: 1; transform: translateY(-12px) scale(1.06); animation-timing-function: cubic-bezier(.3,0,.8,.15) }
  4.6% { transform: translateY(0) scale(1.1,.88); animation-timing-function: cubic-bezier(.05,.7,.1,1) }
  5.05% { transform: translateY(-4px) scale(.97,1.04); animation-timing-function: cubic-bezier(.3,0,.8,.15) }
  5.45% { transform: translateY(0) scale(1.03,.97); animation-timing-function: cubic-bezier(.05,.7,.1,1) }
  5.9%,100% { opacity: 1; transform: translateY(0) scale(1) } }
@keyframes kOrbitFade { 0%,1.6% { opacity: 0 } 2.1%,4.9% { opacity: 1 } 5.8%,100% { opacity: 0 } }
@keyframes kDash { 0%,1.6% { stroke-dashoffset: 0; animation-timing-function: cubic-bezier(.83,0,.17,1) } 5.4%,100% { stroke-dashoffset: -100 } }
@keyframes kSpark { 0%,3.4% { stroke-dashoffset: .6 } 5.3%,100% { stroke-dashoffset: -1.5 } }
@keyframes kSpark2 { 0%,3.55% { stroke-dashoffset: .6 } 5.2%,100% { stroke-dashoffset: -1.5 } }
@keyframes kKinGradIntro { 0%,4.4% { opacity: 1 } 5.6%,100% { opacity: 0 } }
@keyframes kKinGradCycle { 0% { opacity: 0 } 30%,65% { opacity: 1 } 100% { opacity: 0 } }

@media (prefers-color-scheme: dark) {
  .drawer { --s0: #101010; --s50: #18181b; --s100: #212124; --s200: #2e2e33; --s300: #3f3f46; --s500: #8b8d93; --s600: #a9abb1; --s700: #c7c8cc; --s950: #fafafa;
    --red50: rgba(220,38,38,.14); --red200: rgba(220,38,38,.45); --red700: #fca5a5; --green700: #4ade80;
    --headline: linear-gradient(100deg, #fafafa 30%, #0FB98A 80%, #28FEB4 100%); }
}
@media (prefers-reduced-motion: reduce) {
  .gaze, .eye, .message, .card, .caret, .intro-mark { animation: none; }
  .intro-mark { opacity: 1; }
  .orbit, .burst, .seed, .intro-gradient { display: none; }
  .drawer { transition: none; }
}
`
