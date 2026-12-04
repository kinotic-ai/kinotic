/**
 * The styles of the kinotic-experience element's shadow root.
 */
export const EXPERIENCE_STYLES: string = `
:host { font-family: Figtree, Inter, system-ui, sans-serif; display: inline-block; }
* { box-sizing: border-box; }
button { font: inherit; cursor: pointer; }
.mark { display: block; overflow: visible; }
.gaze { animation: kGaze 7s ease-in-out infinite; }
.eye { transform-box: fill-box; transform-origin: center; animation: kBlink 4.2s ease-in-out infinite; }
.open { display: inline-flex; align-items: center; gap: 8px; height: 36px; padding: 0 16px 0 12px; border: 0;
  border-radius: 999px; background: #0a0a0a; color: #fff; font-weight: 600; font-size: 14px; }
.open:focus-visible, .icon:focus-visible, .send:focus-visible, .card button:focus-visible { outline: 2px solid #3B82F6; outline-offset: 2px; }
.drawer { position: fixed; top: 0; bottom: 0; right: 0; width: min(444px, 100vw); z-index: 2147483000; display: flex;
  flex-direction: column; background: #fff; color: #0a0a0a; box-shadow: 0 0 48px rgba(0,0,0,.18);
  transform: translateX(105%); visibility: hidden; transition: transform .28s cubic-bezier(.2,0,0,1), visibility .28s; }
:host([side="left"]) .drawer { right: auto; left: 0; transform: translateX(-105%); }
.drawer.shown, :host([side="left"]) .drawer.shown { transform: none; visibility: visible; }
.drawer.expanded { width: min(880px, 100vw); }
header { display: flex; align-items: center; gap: 10px; padding: 14px 16px; border-bottom: 1px solid #ececec; }
header h2 { flex: 1; margin: 0; font-size: 16px; font-weight: 700; }
.icon, .send { display: inline-flex; align-items: center; justify-content: center; }
.icon { width: 32px; height: 32px; border: 0; border-radius: 8px; background: transparent; color: #525252; font-size: 16px; }
.icon:hover { background: #f4f4f5; }
.messages { flex: 1; overflow-y: auto; padding: 20px 16px; display: flex; flex-direction: column; gap: 14px;
  font-family: Inter, system-ui, sans-serif; font-size: 14px; line-height: 1.55; }
.empty { margin: auto; text-align: center; color: #525252; display: flex; flex-direction: column; align-items: center; gap: 14px; }
.empty strong { font-family: Figtree, Inter, system-ui, sans-serif; font-size: 20px; color: #0a0a0a; }
.message { white-space: pre-wrap; overflow-wrap: anywhere; animation: kFadeUp .2s ease-out; }
.message.user { align-self: flex-end; max-width: 85%; padding: 8px 12px; border-radius: 14px 14px 4px 14px; background: #f4f4f5; }
.progress { color: #737373; font-size: 13px; }
.thinking { display: flex; align-items: center; gap: 8px; color: #737373; font-size: 13px; }
.error { padding: 10px 12px; border-radius: 10px; background: #fef2f2; color: #991b1b; }
.card { border: 1px solid #e5e5e5; border-radius: 12px; padding: 12px; display: flex; flex-direction: column; gap: 8px; }
.card.destructive { border-color: #fca5a5; }
.card pre { margin: 0; padding: 8px; border-radius: 8px; background: #fafafa; font-family: "Fira Code", ui-monospace, monospace;
  font-size: 12px; white-space: pre-wrap; overflow-wrap: anywhere; max-height: 180px; overflow: auto; }
.card .actions { display: flex; gap: 8px; justify-content: flex-end; }
.card button { height: 32px; padding: 0 14px; border-radius: 8px; border: 1px solid #d4d4d4; background: #fff; color: #0a0a0a; font-weight: 600; }
.card button.approve { background: #0a0a0a; border-color: #0a0a0a; color: #fff; }
.card .decided { color: #737373; font-size: 13px; }
form { display: flex; align-items: flex-end; gap: 8px; margin: 0 16px 16px; padding: 8px 8px 8px 14px; border-radius: 16px;
  border: 1px solid transparent; background: linear-gradient(#fff, #fff) padding-box,
  linear-gradient(90deg, #28FEB4, #3B82F6, #EC1F52) border-box; }
textarea { flex: 1; border: 0; outline: 0; resize: none; background: transparent; color: inherit; font: 14px/1.5 Inter, system-ui, sans-serif;
  max-height: 160px; padding: 6px 0; }
.send { width: 32px; height: 32px; border: 0; border-radius: 999px; background: #0a0a0a; color: #28FEB4; font-size: 16px; }
.send:disabled { opacity: .4; cursor: default; }
@keyframes kGaze { 0%,18% { transform: translate(0,0) } 24%,34% { transform: translate(-9px,-2px) } 40%,52% { transform: translate(8px,1px) }
  58%,72% { transform: translate(2px,-5px) } 78%,100% { transform: translate(0,0) } }
@keyframes kBlink { 0%,44%,48%,86%,90%,100% { transform: scaleY(1) } 46%,88% { transform: scaleY(.08) } }
@keyframes kFadeUp { from { opacity: 0; transform: translateY(4px) } to { opacity: 1; transform: none } }
@media (prefers-color-scheme: dark) {
  .drawer { background: #0a0a0a; color: #fafafa; }
  header { border-color: #262626; }
  .icon { color: #a3a3a3; } .icon:hover { background: #171717; }
  .empty strong { color: #fafafa; } .empty { color: #a3a3a3; }
  .message.user { background: #171717; }
  .card { border-color: #262626; } .card pre { background: #171717; }
  .card button { background: #0a0a0a; color: #fafafa; border-color: #404040; }
  .card button.approve { background: #28FEB4; border-color: #28FEB4; color: #0a0a0a; }
  .error { background: #450a0a; color: #fecaca; }
  form { background: linear-gradient(#0a0a0a, #0a0a0a) padding-box, linear-gradient(90deg, #28FEB4, #3B82F6, #EC1F52) border-box; }
}
@media (prefers-reduced-motion: reduce) {
  .gaze, .eye, .message { animation: none; }
  .drawer { transition: none; }
}
`
