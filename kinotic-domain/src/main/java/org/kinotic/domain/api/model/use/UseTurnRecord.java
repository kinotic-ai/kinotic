package org.kinotic.domain.api.model.use;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * What one chat turn did, apart from what was said in it: when it ran, how it ended, each answer the model gave
 * and what it used, and the versions of the model, the prompt and the skills that answered. The words of the turn
 * are the messages of its {@link UseConversation}, which {@link #messageIndex} and {@link #replyIndex} point at.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
public class UseTurnRecord {

    private Date started;

    private Date ended;

    /**
     * The position in the conversation's messages of the user's message the turn answered.
     */
    private int messageIndex;

    /**
     * The position in the conversation's messages of the turn's reply, or null for a turn that recorded none.
     */
    private Integer replyIndex;

    private UseTurnOutcome outcome;

    /**
     * What the turn is marked with for a reviewer; empty for a turn that answered with nothing unusual.
     */
    private List<UseTurnFlagType> flags = new ArrayList<>();

    /**
     * The issues the assistant reported in the turn: each thing the user asked for that Kinotic cannot do, and each
     * thing the user said is wrong with what the assistant built; empty for a turn in which it reported none.
     */
    private List<UseTurnIssue> issues = new ArrayList<>();

    /**
     * The id of the turn's OpenTelemetry trace, or null when the server records no traces.
     */
    private String traceId;

    /**
     * The model that gave the turn's last answer, as the provider names it; null for a turn the model never answered.
     */
    private String model;

    /**
     * The name of the LLM configuration the turn was answered through.
     */
    private String llmConfiguration;

    /**
     * Identifies the system prompt the turn was answered with: turns with the same value were told the same.
     */
    private String promptHash;

    /**
     * The version of Kinotic's agent plugin whose skills the turn was offered.
     */
    private String skillsVersion;

    /**
     * How many tool calls the assistant made.
     */
    private int toolCalls;

    /**
     * How many commits the assistant made; null for a turn recorded before commits were counted.
     */
    private Integer commits;

    /**
     * The tool calls that failed, in the order the assistant made them; empty for a turn recorded before failed
     * calls were kept.
     */
    private List<UseToolFailure> failures = new ArrayList<>();

    /**
     * The tokens of the turn's prompts that were neither read from the provider's cache nor written to it.
     */
    private long inputTokens;

    /**
     * The tokens of the turn's prompts read from the provider's cache.
     */
    private long cacheReadTokens;

    /**
     * The tokens of the turn's prompts written to the provider's cache.
     */
    private long cacheWriteTokens;

    /**
     * The tokens the model generated in the turn.
     */
    private long outputTokens;

    /**
     * What the turn's tokens cost at the installation's prices for the model that builds, in millionths of a
     * dollar; null for a turn answered through another LLM configuration.
     */
    private Long costMicroDollars;

    /**
     * The answers the model gave in the turn, in the order it was asked for them.
     */
    private List<UseModelCall> modelCalls = new ArrayList<>();
}
