import { Kinotic, Pageable } from '@kinotic-ai/core'
import type { Subscription } from 'rxjs'
import type { UseApproval } from '@/api/model/use/UseApproval'
import type { UseConversation } from '@/api/model/use/UseConversation'
import type { UseEvent } from '@/api/model/use/UseEvent'
import { UseEventType } from '@/api/model/use/UseEventType'
import type { UseMessage } from '@/api/model/use/UseMessage'
import { UseMessageRole } from '@/api/model/use/UseMessageRole'
import type { UseViewInfo } from '@/api/model/use/UseViewInfo'
import { UseViewStatusType } from '@/api/model/use/UseViewStatusType'
import type { IUseConversationService } from '@/api/services/IUseConversationService'
import { type IUseService, UseService } from '@/api/services/IUseService'
import { formatReply } from '@/use/formatReply'
import { KINOTIC_GRADIENTS, kinoticIntro, kinoticMark } from '@/use/KinoticMark'
import { USE_STYLES } from '@/use/styles'

// how many of the user's latest chats the new chat state lists
const RECENT_CHATS: number = 4
const ICON_MENU: string = 'M4 6h16M4 12h16M4 18h16'
const ICON_NEW_CHAT: string = 'M12 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7M18.4 2.6a2.1 2.1 0 0 1 3 3L12 15l-4 1 1-4z'
const ICON_COPY: string = 'M9 9h10a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H11a2 2 0 0 1-2-2zM5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1'
const ICON_EXPAND: string = 'M15 3h6v6M9 21H3v-6M21 3l-7 7M3 21l7-7'
const ICON_CLOSE: string = 'M18 6 6 18M6 6l12 12'
const ICON_SEND: string = 'M5 12h14M12 5l7 7-7 7'
const ICON_CHEVRON: string = 'm9 18 6-6-6-6'
const ICON_CHECK: string = 'M20 6 9 17l-5-5'
const ICON_CHAT: string = 'M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z'
const ICON_VIEW: string = 'M3 3h7v9H3zM14 3h7v5h-7zM14 12h7v9h-7zM3 16h7v5H3z'
const ICON_PIN: string = 'M12 17v5M9 10.76a2 2 0 0 1-1.11 1.79l-1.78.9A2 2 0 0 0 5 15.24V16a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-.76a2 2 0 0 0-1.11-1.79l-1.78-.9'
                         + 'A2 2 0 0 1 15 10.76V7a1 1 0 0 1 1-1 2 2 0 0 0 0-4H8a2 2 0 0 0 0 4 1 1 0 0 1 1 1z'
const ICON_UNDO: string = 'M9 14 4 9l5-5M4 9h10.5a5.5 5.5 0 0 1 5.5 5.5 5.5 5.5 0 0 1-5.5 5.5H11'
const ICON_MIC: string = 'M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3zM19 10v2a7 7 0 0 1-14 0v-2M12 19v3'
const ICON_RELOAD: string = 'M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5'
const ICON_EYE: string = 'M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z'
const ICON_DESKTOP: string = 'M3 4h18v12H3zM8 20h8M12 16v4'
const ICON_PHONE: string = 'M8 3h8a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1zM11 18h2'
// What the message box asks for in the builder layout, where the conversation is about one application
const BUILDER_PLACEHOLDER: string = 'Ask Kin to change something'
const ICON_EXTERNAL: string = 'M15 3h6v6M10 14 21 3M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6'
const ICON_DELETE: string = 'M3 6h18M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2'

// the browser's speech recognition, where it has one
interface Dictation {
    lang: string
    interimResults: boolean
    continuous: boolean
    onresult: ((event: { resultIndex: number, results: ArrayLike<ArrayLike<{ transcript: string }> & { isFinal: boolean }> }) => void) | null
    onend: (() => void) | null
    start(): void
    stop(): void
}

function createDictation(): Dictation | null {
    const scope = globalThis as unknown as Record<string, (new () => Dictation) | undefined>
    const Recognition = scope['SpeechRecognition'] ?? scope['webkitSpeechRecognition']
    return Recognition ? new Recognition() : null
}

// a line icon drawn from one path

// the arguments an approval's card lists; arguments the model did not write as a JSON object are listed as they came
function argumentsOf(approval: UseApproval): Record<string, unknown> {
    let ret: Record<string, unknown> = { arguments: approval.arguments }
    try {
        const parsed: unknown = JSON.parse(approval.arguments)
        if (parsed !== null && typeof parsed === 'object' && !Array.isArray(parsed)) {
            ret = parsed as Record<string, unknown>
        }
    } catch {
        // listed as they came
    }
    return ret
}

function icon(path: string, size: number = 16): string {
    return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" `
           + `stroke-linejoin="round" aria-hidden="true"><path d="${path}"/></svg>`
}

function element(tag: string, className: string, text: string = ''): HTMLElement {
    const ret = document.createElement(tag)
    ret.className = className
    ret.textContent = text
    return ret
}

function button(className: string, label: string, onClick: () => void): HTMLButtonElement {
    const ret = element('button', className, label) as HTMLButtonElement
    ret.type = 'button'
    ret.addEventListener('click', onClick)
    return ret
}

function iconButton(path: string, label: string, onClick: () => void): HTMLButtonElement {
    const ret = button('icon', '', onClick)
    ret.innerHTML = icon(path, 15)
    ret.title = label
    ret.setAttribute('aria-label', label)
    return ret
}

/**
 * The kinotic-use element: a "Kin" button where the tag is placed, which opens the chat with Kin, the
 * assistant of the User Specific Experience, in a drawer that slides out over the page. The drawer opens on
 * the right, or on the left with side="left". The element talks to the application's User Specific
 * Experience through the Kinotic connection the page has already made, as the signed-in user, and shows the
 * views Kin builds for the user inside the chat. With layout="builder" the element is the chat itself, filling
 * the place it is put in, beside the page Kin last asked to show: the application it deployed.
 *
 * The element fires a cancelable "expand" event, whose detail is the conversation shown, when the user asks for
 * the whole window; a page that shows that conversation its own way cancels it.
 */
export class KinoticUseElement extends HTMLElement {

    private readonly root: ShadowRoot
    private chatService: IUseConversationService = new UseService(Kinotic)
    private readonly drawer: HTMLElement
    private readonly menu: HTMLElement
    private readonly menuToggle: HTMLElement
    private readonly messages: HTMLElement
    private readonly input: HTMLTextAreaElement
    private readonly send: HTMLButtonElement
    private readonly preview: HTMLElement
    private readonly dictation: Dictation | null = createDictation()
    private dictating: boolean = false
    private conversation: UseConversation | null = null
    private loaded: boolean = false
    // counts the conversations shown and messages sent, so a load that returns after one of them is told apart
    private selections: number = 0
    private busy: boolean = false
    private turn: Subscription | null = null
    // the element the reply's chunks are shown in, until something else is shown after it
    private reply: HTMLElement | null = null
    private replyText: string = ''
    private working: HTMLElement | null = null
    // the collapsed list the turn's steps are added to, until something else is shown after it
    private work: HTMLDetailsElement | null = null
    // what each shown view's mount returned to take it down again
    private viewDisposers: (() => void)[] = []

    constructor() {
        super()
        this.root = this.attachShadow({ mode: 'open' })
        this.root.innerHTML = `<style>${USE_STYLES}</style>
<button class="open" type="button" aria-haspopup="dialog">${kinoticMark(22, false)}Kin</button>
<section class="drawer" role="dialog" aria-label="Kin" aria-hidden="true">${KINOTIC_GRADIENTS}
 <div class="chat">
  <header>
    <button class="icon menu-toggle" type="button" aria-label="Chats, views and preferences" title="Chats, views and preferences" aria-expanded="false">${icon(ICON_MENU)}</button>
    <h2>${kinoticMark(20, true)}Kin</h2>
    <button class="icon new-chat" type="button" aria-label="New chat" title="New chat">${icon(ICON_NEW_CHAT, 15)}</button>
    <button class="icon expand" type="button" aria-label="Expand" title="Expand" aria-pressed="false">${icon(ICON_EXPAND, 15)}</button>
    <button class="icon close" type="button" aria-label="Close" title="Close">${icon(ICON_CLOSE, 14)}</button>
  </header>
  <nav class="menu" aria-label="Chats, views and preferences" hidden></nav>
  <div class="messages" role="log" aria-live="polite"></div>
  <div class="composer">
    <form><textarea rows="1" placeholder="Ask Kin" aria-label="Message Kin"></textarea>
      <div class="tools"><span class="hint">Enter to send</span><button class="icon mic" type="button" aria-label="Dictate" title="Dictate" aria-pressed="false" hidden>${icon(ICON_MIC, 15)}</button>
        <button class="send" type="submit" aria-label="Send" disabled>${icon(ICON_SEND, 18)}</button></div></form>
    <p class="note">Kin can make mistakes. Review changes it applies.</p>
  </div>
 </div>
 <aside class="preview" aria-label="Preview">
  <header><span class="tab">${icon(ICON_EYE)}Preview</span><span class="address" hidden></span>
    <button class="icon desktop" type="button" aria-label="Desktop size" title="Desktop size" aria-pressed="true">${icon(ICON_DESKTOP, 18)}</button>
    <button class="icon phone" type="button" aria-label="Phone size" title="Phone size" aria-pressed="false">${icon(ICON_PHONE, 18)}</button>
    <button class="icon reload" type="button" aria-label="Reload" title="Reload">${icon(ICON_RELOAD, 17)}</button>
    <a class="icon external" target="_blank" rel="noopener" aria-label="Open in a new tab" title="Open in a new tab">${icon(ICON_EXTERNAL, 18)}</a>
  </header>
  <div class="stage">
    <iframe title="Preview" hidden></iframe>
    <div class="waiting">${kinoticMark(28, true)}<p>Your application shows here once Kin has deployed it.</p></div>
  </div>
 </aside>
</section>`
        this.drawer = this.root.querySelector('.drawer')!
        this.menu = this.root.querySelector('.menu')!
        this.menuToggle = this.root.querySelector('.menu-toggle')!
        this.messages = this.root.querySelector('.messages')!
        this.input = this.root.querySelector('textarea')!
        this.send = this.root.querySelector('.send')!
        this.preview = this.root.querySelector('.preview')!
        this.preview.querySelector('.reload')!.addEventListener('click', () => {
            const frame = this.preview.querySelector('iframe')!
            frame.src = frame.src
        })
        const desktop = this.preview.querySelector('.desktop')!
        const phone = this.preview.querySelector('.phone')!
        const showPhoneSize = (shown: boolean): void => {
            this.preview.classList.toggle('phone-size', shown)
            desktop.setAttribute('aria-pressed', String(!shown))
            phone.setAttribute('aria-pressed', String(shown))
        }
        desktop.addEventListener('click', () => showPhoneSize(false))
        phone.addEventListener('click', () => showPhoneSize(true))
        this.setUpDictation()
        this.root.querySelector('.open')!.addEventListener('click', () => this.open())
        this.root.querySelector('.close')!.addEventListener('click', () => this.close())
        this.menuToggle.addEventListener('click', () => this.showMenu(this.menu.hidden))
        this.root.querySelector('.new-chat')!.addEventListener('click', () => {
            this.showMenu(false)
            this.showConversation(null)
            this.input.focus()
        })
        this.root.querySelector('.expand')!.addEventListener('click', event => {
            const button = event.currentTarget as HTMLElement
            if (this.dispatchEvent(new CustomEvent('expand', { cancelable: true, detail: this.conversation }))) {
                const expanded = this.drawer.classList.toggle('expanded')
                button.setAttribute('aria-pressed', String(expanded))
            }
        })
        this.root.querySelector('form')!.addEventListener('submit', event => {
            event.preventDefault()
            this.sendInput()
        })
        this.input.addEventListener('input', () => this.updateSend())
        this.input.addEventListener('keydown', event => {
            if (event.key === 'Enter' && !event.shiftKey) {
                event.preventDefault()
                this.sendInput()
            }
        })
        this.drawer.addEventListener('keydown', event => {
            if (event.key === 'Escape') {
                if (this.menu.hidden) {
                    this.close()
                } else {
                    this.showMenu(false)
                }
            }
        })
    }

    /**
     * The service the chat talks to: the application's User Specific Experience, unless the page sets the
     * service of another scope. The chat lists and shows views when the service keeps them.
     */
    public get service(): IUseConversationService {
        return this.chatService
    }

    public set service(service: IUseConversationService) {
        this.chatService = service
        // takes down what the earlier service showed, and has its loads that return later ignored
        this.showMenu(false)
        this.showConversation(null)
        this.loaded = false
        if (this.drawer.classList.contains('shown')) {
            this.open()
        }
    }

    private get views(): IUseService | null {
        return 'findViews' in this.chatService ? this.chatService as IUseService : null
    }

    /**
     * The address of the page shown beside the conversation, or null while there is none. Kin sets it when it
     * deploys an application; a page sets it to show one from the start.
     */
    public get previewUrl(): string | null {
        return this.preview.querySelector('iframe')!.getAttribute('src')
    }

    public set previewUrl(value: string | null) {
        // a page is framed and linked only at a web address, never at one that runs script in this page
        const url = value && /^https?:\/\//i.test(value) ? value : null
        const frame = this.preview.querySelector('iframe')!
        const external = this.preview.querySelector('.external') as HTMLAnchorElement
        frame.hidden = !url;
        (this.preview.querySelector('.waiting') as HTMLElement).hidden = !!url
        const address = this.preview.querySelector('.address') as HTMLElement
        address.hidden = !url
        // the address without its scheme, as a browser's address bar shows it
        address.textContent = (url ?? '').replace(/^https?:\/\//, '').replace(/\/$/, '')
        this.drawer.classList.toggle('previewing', !!url)
        if (url) {
            frame.src = url
            external.href = url
        } else {
            frame.removeAttribute('src')
            external.removeAttribute('href')
        }
    }

    /**
     * Shows the conversation in the chat, opening the drawer when it is closed, and sends the message in it
     * when one is given.
     */
    public openConversation(conversation: UseConversation, message?: string): void {
        this.loaded = true
        this.open()
        this.showMenu(false)
        this.showConversation(conversation)
        if (message) {
            this.input.value = message
            this.sendInput()
        }
    }

    connectedCallback(): void {
        if (this.getAttribute('layout') === 'builder' && !this.loaded) {
            this.input.placeholder = BUILDER_PLACEHOLDER
            this.open()
        }
    }

    // the microphone button writes what the user says into the message, where the browser recognizes speech
    private setUpDictation(): void {
        const mic = this.root.querySelector('.mic') as HTMLButtonElement
        const dictation = this.dictation
        if (dictation) {
            mic.hidden = false
            dictation.lang = navigator.language
            dictation.interimResults = false
            dictation.continuous = true
            dictation.onresult = event => {
                for (let i = event.resultIndex; i < event.results.length; i++) {
                    const result = event.results[i]!
                    if (result.isFinal) {
                        this.input.value = (this.input.value + ' ' + result[0]!.transcript.trim()).trim()
                    }
                }
                this.updateSend()
            }
            dictation.onend = () => {
                this.dictating = false
                mic.setAttribute('aria-pressed', 'false')
            }
            mic.addEventListener('click', () => {
                if (this.dictating) {
                    dictation.stop()
                } else {
                    this.dictating = true
                    mic.setAttribute('aria-pressed', 'true')
                    dictation.start()
                }
            })
        }
    }

    disconnectedCallback(): void {
        this.dictation?.stop()
        this.turn?.unsubscribe()
        this.turn = null
        this.disposeViews()
    }

    /**
     * Slides the drawer out over the page and, the first time, shows the user's most recent conversation.
     */
    public open(): void {
        this.drawer.classList.add('shown')
        this.drawer.setAttribute('aria-hidden', 'false')
        this.input.focus()
        if (!this.loaded) {
            this.loaded = true
            void this.loadLatestConversation()
        }
    }

    /**
     * Slides the drawer away. A running turn carries on, and shows where it is when the drawer opens again.
     */
    public close(): void {
        this.showMenu(false)
        this.drawer.classList.remove('shown')
        this.drawer.setAttribute('aria-hidden', 'true');
        (this.root.querySelector('.open') as HTMLElement).focus()
    }

    private async loadLatestConversation(): Promise<void> {
        const requested = this.selections
        try {
            const page = await this.service.findConversations(Pageable.create(0, 1))
            // what the user sent or selected while the load ran stays shown
            if (requested === this.selections) {
                this.showConversation(page.content?.[0] ?? null)
            }
        } catch (error) {
            if (requested === this.selections) {
                this.showConversation(null)
                this.showError(error, () => {
                    this.loaded = false
                    this.open()
                })
            }
        }
    }

    // shows the conversation from its first message, or the new chat state for null, then a turn of it that is running
    private showConversation(conversation: UseConversation | null): void {
        this.selections++
        this.turn?.unsubscribe()
        this.turn = null
        this.disposeViews()
        this.conversation = conversation
        this.messages.replaceChildren()
        this.setBusy(false)
        const messages = conversation?.messages ?? []
        if (messages.length === 0) {
            this.showNewChat()
        }
        // a view the conversation changed in several replies is shown once, under the last of them
        const lastShownIn = new Map<string, UseMessage>()
        for (const message of messages) {
            message.viewIds?.forEach(viewId => lastShownIn.set(viewId, message))
        }
        for (const message of messages) {
            if (message.role === UseMessageRole.USER) {
                this.add(element('div', 'message user', message.text))
            } else {
                const reply = this.add(element('div', 'message assistant'))
                reply.innerHTML = formatReply(message.text)
                this.addCopy(reply)
                for (const viewId of message.viewIds ?? []) {
                    if (lastShownIn.get(viewId) === message) {
                        void this.showSavedView(viewId, this.add(element('div', 'slot')))
                    }
                }
            }
        }
        const waitingOn = messages[messages.length - 1]?.approval
        if (waitingOn) {
            this.showApproval(waitingOn)
        }
        if (conversation) {
            this.follow(this.service.followRunningTurn(conversation.id), false)
        }
    }

    // puts the view in the place the conversation kept for it, or leaves the place out when the view is gone
    private async showSavedView(viewId: string, slot: HTMLElement): Promise<void> {
        const view = await this.views?.findView(viewId).catch(() => null)
        // a conversation selected since has taken the place out of the chat
        if (view && slot.isConnected) {
            this.showView(view, slot)
        } else {
            slot.remove()
        }
    }

    // a button under the reply that copies what it says
    private addCopy(reply: HTMLElement): void {
        const copy = iconButton(ICON_COPY, 'Copy', () => {
            void navigator.clipboard.writeText(reply.innerText.trim()).then(() => {
                copy.innerHTML = icon(ICON_CHECK, 15)
                setTimeout(() => copy.innerHTML = icon(ICON_COPY, 15), 1500)
            })
        })
        copy.classList.add('copy')
        reply.after(copy)
    }

    private showNewChat(): void {
        const empty = element('div', 'empty')
        empty.innerHTML = `${kinoticIntro()}<h3>What can I help you with?</h3>`
                          + `<p>${this.views ? 'Kin can read your data, make changes for you and build views that are yours alone.'
                                              : 'Kin can look things up for you and make changes you approve.'}</p>`
        // a click plays the entrance again, which a new copy of its markup starts
        empty.addEventListener('click', event => {
            const intro = (event.target as Element).closest('.intro')
            if (intro) {
                intro.outerHTML = kinoticIntro()
            }
        })
        this.messages.append(empty)
        void this.showRecentChats(empty)
    }

    // lists the user's latest chats under the greeting, each a way back into it
    private async showRecentChats(empty: HTMLElement): Promise<void> {
        const page = await this.service.findConversations(Pageable.create(0, RECENT_CHATS)).catch(() => null)
        const recent = (page?.content ?? []).filter(conversation => conversation.messages.length > 0)
        if (recent.length > 0 && empty.isConnected) {
            const list = element('div', 'recent')
            list.append(element('h4', '', 'Recent chats'))
            for (const conversation of recent) {
                const item = button('', '', () => this.showConversation(conversation))
                item.innerHTML = icon(ICON_CHAT, 14)
                item.append(element('span', '', conversation.title ?? 'New chat'))
                list.append(item)
            }
            empty.append(list)
        }
    }

    private sendInput(): void {
        const message = this.input.value.trim()
        if (message.length > 0 && !this.busy) {
            this.selections++
            this.input.value = ''
            this.root.querySelector('.empty')?.remove()
            this.add(element('div', 'message user', message))
            void this.sendMessage(message)
        }
    }

    private async sendMessage(message: string): Promise<void> {
        this.setBusy(true)
        try {
            if (!this.conversation) {
                const service = this.service
                const created = await service.createConversation()
                // a conversation the service replaced meanwhile started is left out of the chat of the new one
                if (service !== this.service) {
                    return
                }
                this.conversation = created
            }
            this.follow(this.service.chat(this.conversation.id, message), true, () => void this.sendMessage(message))
        } catch (error) {
            this.setBusy(false)
            this.showError(error, () => void this.sendMessage(message))
        }
    }

    // shows the turn's events as they arrive; a followed turn that sends none was not running
    private follow(events: ReturnType<IUseService['chat']>, started: boolean, retry?: () => void): void {
        this.turn?.unsubscribe()
        // busy until the stream ends, so nothing is sent while a running turn's events are still on their way
        this.setBusy(true)
        this.turn = events.subscribe({
            next: event => this.show(event, retry),
            error: error => {
                this.setBusy(false)
                this.showError(error, retry)
            },
            complete: () => this.setBusy(false)
        })
        if (!started && this.turn.closed) {
            this.setBusy(false)
        }
    }

    private show(event: UseEvent, retry?: () => void): void {
        if (event.type === UseEventType.TEXT) {
            this.endWork()
            if (!this.reply) {
                this.reply = this.add(element('div', 'message assistant'))
                this.replyText = ''
            }
            this.replyText += event.text ?? ''
            this.reply.innerHTML = formatReply(this.replyText)
            // the caret follows the last of the reply's text, inside the block that holds it
            const blocks = this.reply.querySelectorAll('p, li > span:last-child, h3, h4, h5, h6')
            const caret = element('span', 'caret');
            (blocks[blocks.length - 1] ?? this.reply).append(caret)
        } else {
            this.endReply()
            if (event.type === UseEventType.PROGRESS) {
                this.showStep(event.text ?? '')
            } else {
                this.endWork()
                if (event.type === UseEventType.APPROVAL_REQUIRED && event.approval) {
                    this.showApproval(event.approval)
                } else if (event.type === UseEventType.VIEW && event.view) {
                    this.showView(event.view)
                } else if (event.type === UseEventType.PREVIEW && event.text) {
                    this.showPreview(event.text)
                } else if (event.type === UseEventType.ERROR) {
                    this.showError(event.text ?? '', retry)
                }
            }
        }
    }

    // shows the page beside the conversation where the chat has the room, and links to it in the chat
    private showPreview(url: string): void {
        this.previewUrl = url
        const shown = this.previewUrl
        if (shown) {
            const card = element('a', 'card served') as HTMLAnchorElement
            card.href = shown
            card.target = '_blank'
            card.rel = 'noopener'
            card.innerHTML = icon(ICON_EXTERNAL, 14)
            card.append(element('span', '', shown))
            this.add(card)
        }
    }

    // adds a step to the collapsed list of the work under way, whose one line names the step being taken
    private showStep(text: string): void {
        if (!this.work) {
            this.work = this.add(element('details', 'work live') as HTMLDetailsElement)
            this.work.innerHTML = `<summary class="progress">${kinoticMark(15, true)}<span class="label"></span>`
                                  + `${icon(ICON_CHEVRON, 12)}</summary><ol></ol>`
        }
        this.work.querySelector('.label')!.textContent = text
        this.work.querySelector('ol')!.append(element('li', '', text))
        this.messages.scrollTop = this.messages.scrollHeight
    }

    // leaves the list of steps collapsed under a line that counts them
    private endWork(): void {
        if (this.work) {
            const steps = this.work.querySelectorAll('li').length
            this.work.classList.remove('live')
            this.work.querySelector('.label')!.textContent = steps === 1 ? '1 step' : steps + ' steps'
            this.work = null
        }
    }

    private showApproval(approval: UseApproval): void {
        const card = element('div', 'card approval' + (approval.destructive ? ' destructive' : ''))
        card.setAttribute('role', 'group')
        card.setAttribute('aria-label', 'Approve ' + approval.title)
        const head = element('div', 'head')
        head.append(element('span', 'title', approval.title))
        const details = element('div', 'details')
        for (const [name, value] of Object.entries(argumentsOf(approval))) {
            details.append(element('span', 'name', name),
                           element('span', 'value', typeof value === 'string' ? value : JSON.stringify(value)))
        }
        const actions = element('div', 'actions')
        // the reply carries on in the turn the decision starts, which says so when Kin no longer waits on it
        const decide = (approved: boolean): void => {
            if (!this.busy) {
                const result = element('div', 'result' + (approved ? ' approved' : ''))
                if (approved) {
                    result.innerHTML = icon(ICON_CHECK, 14)
                    result.append('Approved')
                } else {
                    result.textContent = 'Declined. Nothing was changed.'
                }
                actions.replaceWith(result)
                this.follow(this.service.decideApproval(this.conversation!.id, approval.id, approved), true)
            }
        }
        actions.append(button(approval.destructive ? 'danger' : 'primary', 'Approve', () => decide(true)),
                       button('', 'Cancel', () => decide(false)))
        card.append(head, details, actions)
        this.add(card)
    }

    // shows the view the assistant built: its bundle is loaded into the page and mounted in a shadow root of its own
    // in the place given, or at the end of the chat
    private showView(view: UseViewInfo, slot?: HTMLElement): void {
        const card = element('div', 'card view')
        const head = element('div', 'head')
        head.append(element('span', 'title', view.name))
        const body = element('div', 'body')
        if (view.version > 1) {
            // the earlier version becomes the view's next version, which is shown in place of this one once it is built
            const undo = iconButton(ICON_UNDO, 'Undo the last change to this view', () => {
                undo.disabled = true
                const status = element('div', 'status', 'Putting the earlier version back.')
                card.replaceChild(status, card.lastElementChild!)
                this.views!.restoreViewVersion(view.id, view.version - 1)
                    .then(restored => {
                        const place = element('div', 'slot')
                        card.replaceWith(place)
                        this.showView(restored, place)
                    })
                    .catch(error => status.textContent = 'The earlier version could not be put back: ' + this.describe(error))
            })
            head.append(undo)
        }
        head.append(this.pinButton(view))
        card.append(head, body)
        if (slot) {
            slot.replaceWith(card)
        } else {
            this.add(card)
        }
        if (view.status !== UseViewStatusType.BUILT) {
            card.append(element('div', 'status', view.status === UseViewStatusType.FAILED
                ? 'This view could not be built: ' + (view.failure ?? '')
                : 'This view is still being built.'))
        }
        // the url is of the last version that built, which stays the one shown while a later version has not
        if (view.url) {
            const target = document.createElement('div')
            body.attachShadow({ mode: 'open' }).append(target)
            import(new URL(view.url, document.baseURI).href)
                .then(module => {
                    const dispose: unknown = module.mount(target, { kinotic: Kinotic })
                    if (typeof dispose === 'function') {
                        this.viewDisposers.push(dispose as () => void)
                    }
                })
                .catch(error => body.replaceWith(element('div', 'status', 'This view could not be shown: ' + this.describe(error))))
        } else {
            body.remove()
        }
    }

    // a toggle that records whether the user keeps the view
    private pinButton(view: UseViewInfo): HTMLElement {
        const show = (pinned: boolean): void => {
            ret.classList.toggle('on', pinned)
            ret.setAttribute('aria-pressed', String(pinned))
        }
        const ret = iconButton(ICON_PIN, 'Keep this view', () => {
            const pinned = ret.getAttribute('aria-pressed') !== 'true'
            void this.views!.pinView(view.id, pinned).then(() => show(pinned))
        })
        show(view.pinned)
        return ret
    }

    private disposeViews(): void {
        for (const dispose of this.viewDisposers) {
            dispose()
        }
        this.viewDisposers = []
    }

    private showError(error: unknown, retry?: () => void): void {
        const card = element('div', 'card error')
        card.setAttribute('role', 'alert')
        card.append(element('div', 'title', "Kin couldn't finish that"), element('div', 'body', this.describe(error)))
        if (retry) {
            const actions = element('div', 'actions')
            actions.append(button('outlined', 'Retry', () => {
                card.remove()
                retry()
            }))
            card.append(actions)
        }
        this.add(card)
    }

    private describe(error: unknown): string {
        return error instanceof Error ? error.message : String(error)
    }

    // opens or closes the list of the user's chats, views and preferences, which is read each time it opens
    private showMenu(shown: boolean): void {
        this.menu.hidden = !shown
        this.menuToggle.setAttribute('aria-expanded', String(shown))
        if (shown) {
            this.menu.replaceChildren()
            void this.loadMenu()
        }
    }

    private async loadMenu(): Promise<void> {
        const service = this.service
        try {
            const [conversations, views, preferences] = await Promise.all([service.findConversations(Pageable.create(0, 20)),
                                                                           this.views?.findViews(Pageable.create(0, 20)),
                                                                           service.findPreferences()])
            // what a service replaced meanwhile listed stays out of the menu of the new one
            if (service !== this.service) {
                return
            }
            this.menu.append(element('h3', '', 'Chats'))
            for (const conversation of conversations.content ?? []) {
                this.menu.append(this.chatRow(conversation))
            }
            if (views) {
                this.menu.append(element('h3', '', 'Views'))
                for (const view of views.content ?? []) {
                    this.menu.append(this.viewRow(view))
                }
                if ((views.content ?? []).length === 0) {
                    this.menu.append(element('div', 'none', 'Ask Kin to build a view, and it shows up here.'))
                }
            }
            this.menu.append(element('h3', '', 'Preferences'))
            for (const preference of preferences) {
                const row = element('div', 'row')
                row.append(element('span', 'text', preference.text),
                           iconButton(ICON_DELETE, 'Forget this preference',
                                      () => void this.service.deletePreference(preference.id).then(() => row.remove())))
                this.menu.append(row)
            }
            if (preferences.length === 0) {
                this.menu.append(element('div', 'none', 'Ask Kin to remember how you like things, and it shows up here.'))
            }
        } catch (error) {
            this.menu.append(element('div', 'none', this.describe(error)))
        }
    }

    private menuItem(path: string, label: string, onClick: () => void): HTMLElement {
        const ret = button('item', label, () => {
            this.showMenu(false)
            onClick()
            this.input.focus()
        })
        ret.insertAdjacentHTML('afterbegin', icon(path, 14))
        return ret
    }

    private chatRow(conversation: UseConversation): HTMLElement {
        const row = element('div', 'row')
        row.append(this.menuItem(ICON_CHAT, conversation.title ?? 'New chat', () => this.showConversation(conversation)),
                   iconButton(ICON_DELETE, 'Delete this chat', () => void this.deleteChat(conversation, row)))
        return row
    }

    // deletes the chat and takes it off the menu, and when it is the one shown, shows the new chat state in its place
    private async deleteChat(conversation: UseConversation, row: HTMLElement): Promise<void> {
        try {
            await this.service.deleteConversation(conversation.id)
            row.remove()
            if (this.conversation?.id === conversation.id) {
                this.showConversation(null)
            }
        } catch (error) {
            this.showMenu(false)
            this.showError(error)
        }
    }

    private viewRow(view: UseViewInfo): HTMLElement {
        const row = element('div', 'row')
        row.append(this.menuItem(ICON_VIEW, view.name, () => {
                       this.root.querySelector('.empty')?.remove()
                       this.showView(view)
                   }),
                   this.pinButton(view),
                   iconButton(ICON_DELETE, 'Delete this view', () => void this.views!.deleteView(view.id).then(() => row.remove())))
        return row
    }

    private setBusy(busy: boolean): void {
        this.busy = busy
        this.updateSend()
        this.working?.remove()
        this.working = null
        if (busy) {
            this.working = element('div', 'progress', 'Kin is working')
            this.working.insertAdjacentHTML('afterbegin', kinoticMark(15, true))
            this.messages.append(this.working)
            this.messages.scrollTop = this.messages.scrollHeight
        } else {
            this.endReply()
            this.endWork()
        }
    }

    private endReply(): void {
        if (this.reply) {
            this.reply.querySelector('.caret')?.remove()
            this.addCopy(this.reply)
            this.reply = null
        }
    }

    private updateSend(): void {
        this.send.disabled = this.busy || this.input.value.trim().length === 0
    }

    // adds to the end of the chat, above the line that says the assistant is working
    private add<T extends HTMLElement>(added: T): T {
        this.messages.insertBefore(added, this.working)
        this.messages.scrollTop = this.messages.scrollHeight
        return added
    }
}
