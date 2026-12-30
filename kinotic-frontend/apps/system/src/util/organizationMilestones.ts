import type { Component } from 'vue'
import { BrainCircuit, CloudUpload, FolderGit2, Hammer, LayoutGrid, UserPlus } from '@lucide/vue'
import type { OrganizationActivity } from '@kinotic-ai/system-api'

/** A step an organization takes after it signs up, with when it took it, or null while it has yet to. */
export interface OrganizationMilestone {
    label: string
    icon: Component
    date: string | null
}

/** The milestones an organization can reach after it signs up, in the order the builder path expects them. */
export function milestonesOf(activity: OrganizationActivity): OrganizationMilestone[] {
    return [
        { label: 'First app', icon: LayoutGrid, date: activity.firstApplicationCreated },
        { label: 'First project with code', icon: FolderGit2, date: activity.firstProjectCreated },
        { label: 'First build with Kin', icon: Hammer, date: activity.firstBuiltWithKin },
        { label: 'First deploy', icon: CloudUpload, date: activity.firstDeployed },
        { label: 'First app user', icon: UserPlus, date: activity.firstApplicationUserCreated },
        { label: 'Own LLM connected', icon: BrainCircuit, date: activity.llmFirstConnected }
    ]
}

/** How many of its milestones the organization has reached, as {@code reached / all}. */
export function milestonesReached(activity: OrganizationActivity): string {
    const steps = milestonesOf(activity)
    return `${steps.filter(step => step.date).length} / ${steps.length}`
}
