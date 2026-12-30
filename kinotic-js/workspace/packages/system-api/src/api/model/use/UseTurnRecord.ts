import type { UseTurnOutcome } from '@kinotic-ai/app-api'
import type { UseModelCall } from '@/api/model/use/UseModelCall'
import type { UseToolFailure } from '@/api/model/use/UseToolFailure'
import type { UseTurnFlagType } from '@/api/model/use/UseTurnFlagType'
import type { UseTurnIssue } from '@/api/model/use/UseTurnIssue'

/**
 * What one chat turn did, apart from what was said in it: when it ran, how it ended, each answer the model gave
 * and what it used, and the versions of the model, the prompt and the skills that answered. The words of the turn
 * are the messages of its conversation, which messageIndex and replyIndex point at.
 */
export interface UseTurnRecord {

    /**
     * When the turn started.
     */
    started: string

    /**
     * When the turn ended.
     */
    ended: string

    /**
     * The position in the conversation's messages of the user's message the turn answered.
     */
    messageIndex: number

    /**
     * The position in the conversation's messages of the turn's reply, or null for a turn that recorded none.
     */
    replyIndex: number | null

    outcome: UseTurnOutcome

    /**
     * What the turn is marked with for a reviewer; empty for a turn that answered with nothing unusual.
     */
    flags: UseTurnFlagType[]

    /**
     * The issues the assistant reported in the turn: each thing the user asked for that Kinotic cannot do, and each
     * thing the user said is wrong with what the assistant built; empty for a turn in which it reported none.
     */
    issues: UseTurnIssue[]

    /**
     * The id of the turn's OpenTelemetry trace, or null when the server records no traces.
     */
    traceId: string | null

    /**
     * The model that gave the turn's last answer, as the provider names it; null for a turn the model never answered.
     */
    model: string | null

    /**
     * The name of the LLM configuration the turn was answered through.
     */
    llmConfiguration: string

    /**
     * Identifies the system prompt the turn was answered with: turns with the same value were told the same.
     */
    promptHash: string

    /**
     * The version of Kinotic's agent plugin whose skills the turn was offered.
     */
    skillsVersion: string

    /**
     * How many tool calls the assistant made.
     */
    toolCalls: number

    /**
     * How many commits the assistant made; null for a turn recorded before commits were counted.
     */
    commits: number | null

    /**
     * The tool calls that failed, in the order the assistant made them; empty for a turn recorded before failed
     * calls were kept.
     */
    failures: UseToolFailure[]

    /**
     * The tokens of the turn's prompts that were neither read from the provider's cache nor written to it.
     */
    inputTokens: number

    /**
     * The tokens of the turn's prompts read from the provider's cache.
     */
    cacheReadTokens: number

    /**
     * The tokens of the turn's prompts written to the provider's cache.
     */
    cacheWriteTokens: number

    /**
     * The tokens the model generated in the turn.
     */
    outputTokens: number

    /**
     * What the turn's tokens cost at the installation's prices for the model that builds, in millionths of a
     * dollar; null for a turn answered through another LLM configuration.
     */
    costMicroDollars: number | null

    /**
     * The answers the model gave in the turn, in the order it was asked for them; empty in a list of reviews.
     */
    modelCalls: UseModelCall[]
}
