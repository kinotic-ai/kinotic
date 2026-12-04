import { Kinotic, Pageable } from '@kinotic-ai/core'
import type { Subscription } from 'rxjs'
import type { ExperienceApproval } from '@/api/model/experience/ExperienceApproval'
import type { ExperienceConversation } from '@/api/model/experience/ExperienceConversation'
import type { ExperienceEvent } from '@/api/model/experience/ExperienceEvent'
import { ExperienceEventType } from '@/api/model/experience/ExperienceEventType'
import { ExperienceMessageRole } from '@/api/model/experience/ExperienceMessageRole'
import { type IUserExperienceService, UserExperienceService } from '@/api/services/IUserExperienceService'
import { kinoticMark } from '@/experience/KinoticMark'
import { EXPERIENCE_STYLES } from '@/experience/styles'

// a 16 pixel line icon drawn from one path
function icon(path: string): string {
    return `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" `
           + `stroke-linejoin="round" aria-hidden="true"><path d="${path}"/></svg>`
}

/**
 * The kinotic-experience element: an "Ask Kinotic" button where the tag is placed, which opens the
 * Kinotic assistant's chat in a drawer that slides out over the page. The drawer opens on the right, or on
 * the left with side="left". The element talks to the application's User Specific Experience through the
 * Kinotic connection the page has already made, as the signed-in user.
 */
export class KinoticExperienceElement extends HTMLElement {

    private readonly root: ShadowRoot
    private readonly service: IUserExperienceService = new UserExperienceService(Kinotic)
    private readonly drawer: HTMLElement
    private readonly messages: HTMLElement
    private readonly input: HTMLTextAreaElement
    private readonly send: HTMLButtonElement
    private conversation: ExperienceConversation | null = null
    private loaded: boolean = false
    private turn: Subscription | null = null
    // the element the reply's chunks are appended to, until something else is shown after it
    private reply: HTMLElement | null = null
    private thinking: HTMLElement | null = null

    constructor() {
        super()
        this.root = this.attachShadow({ mode: 'open' })
        this.root.innerHTML = `<style>${EXPERIENCE_STYLES}</style>
<button class="open" type="button" aria-haspopup="dialog">${kinoticMark(22, false)}Ask Kinotic</button>
<section class="drawer" role="dialog" aria-label="Kinotic assistant" aria-hidden="true">
  <header>${kinoticMark(28, false)}<h2>Kinotic</h2>
    <button class="icon new" type="button" aria-label="New conversation" title="New conversation">${icon('M12 5v14M5 12h14')}</button>
    <button class="icon expand" type="button" aria-label="Expand" title="Expand" aria-pressed="false">${icon('M15 3h6v6M9 21H3v-6M21 3l-7 7M3 21l7-7')}</button>
    <button class="icon close" type="button" aria-label="Close" title="Close">${icon('M18 6 6 18M6 6l12 12')}</button>
  </header>
  <div class="messages" role="log" aria-live="polite"></div>
  <form><textarea rows="1" placeholder="Ask Kinotic" aria-label="Message Kinotic"></textarea>
    <button class="send" type="submit" aria-label="Send">${icon('M12 19V5M5 12l7-7 7 7')}</button></form>
</section>`
        this.drawer = this.root.querySelector('.drawer')!
        this.messages = this.root.querySelector('.messages')!
        this.input = this.root.querySelector('textarea')!
        this.send = this.root.querySelector('.send')!
        this.root.querySelector('.open')!.addEventListener('click', () => this.open())
        this.root.querySelector('.close')!.addEventListener('click', () => this.close())
        this.root.querySelector('.new')!.addEventListener('click', () => this.startNewConversation())
        this.root.querySelector('.expand')!.addEventListener('click', event => {
            const expanded = this.drawer.classList.toggle('expanded');
            (event.currentTarget as HTMLElement).setAttribute('aria-pressed', String(expanded))
        })
        this.root.querySelector('form')!.addEventListener('submit', event => {
            event.preventDefault()
            void this.sendMessage()
        })
        this.input.addEventListener('keydown', event => {
            if (event.key === 'Enter' && !event.shiftKey) {
                event.preventDefault()
                void this.sendMessage()
            }
        })
        this.drawer.addEventListener('keydown', event => {
            if (event.key === 'Escape') {
                this.close()
            }
        })
    }

    disconnectedCallback(): void {
        this.turn?.unsubscribe()
        this.turn = null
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
        this.drawer.classList.remove('shown')
        this.drawer.setAttribute('aria-hidden', 'true');
        (this.root.querySelector('.open') as HTMLElement).focus()
    }

    private async loadLatestConversation(): Promise<void> {
        try {
            const page = await this.service.findConversations(Pageable.create(0, 1))
            this.conversation = page.content?.[0] ?? null
            this.showConversation()
            if (this.conversation) {
                // a turn started before the page was loaded is shown from its first event
                this.follow(this.service.followRunningTurn(this.conversation.id), false)
            }
        } catch (error) {
            this.showConversation()
            this.showError(error)
        }
    }

    private startNewConversation(): void {
        this.turn?.unsubscribe()
        this.turn = null
        this.conversation = null
        this.showConversation()
        this.setBusy(false)
        this.input.focus()
    }

    private showConversation(): void {
        this.messages.replaceChildren()
        this.reply = null
        const messages = this.conversation?.messages ?? []
        if (messages.length === 0) {
            const empty = document.createElement('div')
            empty.className = 'empty'
            empty.innerHTML = `${kinoticMark(72, true)}<strong>Ask Kinotic</strong>`
            empty.append('Tell me what you are trying to do, and I will help you get there.')
            this.messages.append(empty)
        }
        for (const message of messages) {
            this.addLine('message ' + (message.role === ExperienceMessageRole.USER ? 'user' : 'assistant'), message.text)
        }
    }

    private async sendMessage(): Promise<void> {
        const message = this.input.value.trim()
        if (message.length === 0 || this.send.disabled) {
            return
        }
        this.input.value = ''
        this.root.querySelector('.empty')?.remove()
        this.addLine('message user', message)
        this.setBusy(true)
        try {
            if (!this.conversation) {
                this.conversation = await this.service.createConversation()
            }
            this.follow(this.service.chat(this.conversation.id, message), true)
        } catch (error) {
            this.showError(error)
            this.setBusy(false)
        }
    }

    // shows the turn's events as they arrive; a followed turn that sends none was not running
    private follow(events: ReturnType<IUserExperienceService['chat']>, started: boolean): void {
        this.turn?.unsubscribe()
        this.turn = events.subscribe({
            next: event => {
                this.setBusy(true)
                this.show(event)
            },
            error: error => {
                this.showError(error)
                this.setBusy(false)
            },
            complete: () => this.setBusy(false)
        })
        if (!started && this.turn.closed) {
            this.setBusy(false)
        }
    }

    private show(event: ExperienceEvent): void {
        this.thinking?.remove()
        this.thinking = null
        if (event.type === ExperienceEventType.TEXT) {
            if (!this.reply) {
                this.reply = this.addLine('message assistant', '')
            }
            this.reply.append(event.text ?? '')
        } else {
            this.reply = null
            if (event.type === ExperienceEventType.PROGRESS) {
                this.addLine('progress', event.text ?? '')
            } else if (event.type === ExperienceEventType.APPROVAL_REQUIRED && event.approval) {
                this.showApproval(event.approval)
            } else if (event.type === ExperienceEventType.ERROR) {
                this.addLine('error', event.text ?? '').setAttribute('role', 'alert')
            }
        }
        this.messages.scrollTop = this.messages.scrollHeight
    }

    private showApproval(approval: ExperienceApproval): void {
        const card = this.addLine('card' + (approval.destructive ? ' destructive' : ''), '')
        const title = document.createElement('strong')
        title.textContent = approval.title
        const question = document.createElement('div')
        question.textContent = approval.destructive
            ? 'Kinotic wants to do this for you. It may delete or overwrite data.'
            : 'Kinotic wants to do this for you.'
        const argumentsBlock = document.createElement('pre')
        argumentsBlock.textContent = approval.arguments
        const actions = document.createElement('div')
        actions.className = 'actions'
        const decide = async (approved: boolean): Promise<void> => {
            const decided = document.createElement('div')
            decided.className = 'decided'
            try {
                await this.service.decideApproval(this.conversation!.id, approval.id, approved)
                decided.textContent = approved ? 'Approved' : 'Declined'
            } catch (error) {
                decided.textContent = 'Kinotic is no longer waiting on this decision'
            }
            actions.replaceWith(decided)
        }
        for (const [label, approved] of [['Decline', false], ['Approve', true]] as const) {
            const button = document.createElement('button')
            button.type = 'button'
            button.textContent = label
            button.className = approved ? 'approve' : 'decline'
            button.addEventListener('click', () => void decide(approved))
            actions.append(button)
        }
        card.append(title, question, argumentsBlock, actions)
        card.setAttribute('role', 'group')
        card.setAttribute('aria-label', 'Approve ' + approval.title)
    }

    private showError(error: unknown): void {
        this.addLine('error', error instanceof Error ? error.message : String(error)).setAttribute('role', 'alert')
    }

    private setBusy(busy: boolean): void {
        this.send.disabled = busy
        this.thinking?.remove()
        this.thinking = null
        if (busy) {
            this.thinking = document.createElement('div')
            this.thinking.className = 'thinking'
            this.thinking.innerHTML = kinoticMark(18, false)
            this.thinking.append('Kinotic is working')
            this.messages.append(this.thinking)
            this.messages.scrollTop = this.messages.scrollHeight
        } else {
            this.reply = null
        }
    }

    private addLine(className: string, text: string): HTMLElement {
        const element = document.createElement('div')
        element.className = className
        element.textContent = text
        this.messages.append(element)
        this.messages.scrollTop = this.messages.scrollHeight
        return element
    }
}
