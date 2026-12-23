import type { UseTranscriptEntryType } from '@/api/model/use/UseTranscriptEntryType'

/**
 * One thing the assistant said or did in a chat turn, in full: the words of one answer of the model, or one tool
 * call with all of its arguments and all of its answer.
 */
export interface UseTranscriptEntry {

    type: UseTranscriptEntryType

    /**
     * When the model was asked for the answer, or when the tool call started.
     */
    started: string

    /**
     * What the assistant said in the answer; null for a tool call.
     */
    text: string | null

    /**
     * The name of the tool that was called; null for an answer.
     */
    tool: string | null

    /**
     * What the tool call is called for a person to read, or null when the tool has no such title.
     */
    title: string | null

    /**
     * The arguments the tool was called with, as JSON; null for an answer.
     */
    input: string | null

    /**
     * What the tool answered, which says what went wrong when the call failed or was declined; null for an answer.
     */
    result: string | null

    /**
     * How long the tool call took to answer, in milliseconds; null for an answer.
     */
    durationMs: number | null

    /**
     * Whether the tool call failed, timed out or named a tool the assistant was not offered.
     */
    failed: boolean
}
