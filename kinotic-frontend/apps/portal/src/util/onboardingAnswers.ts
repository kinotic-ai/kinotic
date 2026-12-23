import type { AssistantId } from '@/util/onboardingAssistants'

/** The answer of a person who builds with Kin rather than with an AI of their own. */
export const KIN = 'kin'

const NO = /\b(no|nope|nah|not|never|none|neither|nothing|don'?t|can'?t)\b/i
const SKIP = /\b(skip|kin|start)\b/i
const HERE = /\b(here|kin|later|skip)\b/i
const CONNECT = /\b(connect|show me|set (it )?up)\b/i
const UNSURE = /\?\s*$|^(not sure|no idea|idk|help|i('m| am) not sure|i (don'?t|do not) know)\b/i
const ASSISTANT_NAMES: [AssistantId, RegExp][] = [
  ['claude', /\b(claude|anthropic)\b/i],
  ['chatgpt', /\b(chat\s?gpt|gpt|open\s?ai|codex)\b/i],
  ['grok', /\b(grok|xai)\b/i]
]

// How a person tends to begin a description of what they want, which says nothing about the application itself
const LEAD_IN = /^(please\s+)?((i|we)(\s+would|\s+really|'d)?\s+(want|need|like)\s+(to\s+(have|build|make|create)\s+)?|(build|make|create)\s+(me\s+|us\s+)?)?((an?|the)\s+)?((simple|new)\s+)?((app|application|website|site|tool)\s+(that|which|for|to|where)\s+)?/i
// The most characters of what the person described that name the application
const MAX_NAME_LENGTH = 40
const MAX_NAME_WORDS = 4
const CONNECTING_WORDS = new Set(['a', 'an', 'and', 'for', 'in', 'my', 'of', 'on', 'our', 'that', 'the', 'to', 'with'])

/** Whether what the person typed asks Kin something, or says they do not know, rather than answering. */
export function asksKin(text: string): boolean {
  return UNSURE.test(text)
}

/** Which AI the person typed that they use, {@link KIN} for none of them, or null when it does not say. */
export function readAssistant(text: string): AssistantId | typeof KIN | null {
  const named = ASSISTANT_NAMES.find(([, name]) => name.test(text))?.[0]
  let ret: AssistantId | typeof KIN | null = null
  if (named && NO.test(text)) {
    // "I use Claude, but not every day" and "not Claude" read alike, so Kin sorts it out with the person
    ret = null
  } else if (named) {
    ret = named
  } else if (NO.test(text) || SKIP.test(text)) {
    ret = KIN
  }
  return ret
}

/** Whether what the person typed says to connect their AI, false to build here, or null when it does not say. */
export function readConnect(text: string): boolean | null {
  let ret: boolean | null = null
  // "connect it later" and "don't connect it" both put connecting off
  if (HERE.test(text) || NO.test(text)) {
    ret = false
  } else if (CONNECT.test(text)) {
    ret = true
  }
  return ret
}

/** The application's name: the first words of what the person described. */
export function applicationName(text: string): string {
  const words = text.replace(LEAD_IN, '').replace(/[^\p{L}\p{N}\s-]/gu, ' ').split(/\s+/).filter(word => word.length > 0)
  const kept = words.slice(0, MAX_NAME_WORDS)
  // a name cut after a connecting word reads as half a sentence
  while (kept.length > 1 && CONNECTING_WORDS.has(kept[kept.length - 1]!.toLowerCase())) {
    kept.pop()
  }
  const name = kept.join(' ').slice(0, MAX_NAME_LENGTH).trim()
  return name.length > 0 ? name.charAt(0).toUpperCase() + name.slice(1) : 'My application'
}
