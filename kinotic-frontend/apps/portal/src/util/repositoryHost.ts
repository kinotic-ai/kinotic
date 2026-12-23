import { Kinotic } from '@kinotic-ai/core'
import { RepoHostType, type Project, type RepositoryHost } from '@kinotic-ai/management-api'

// Asked of the server once per page load: the hosts are the deployment's, the same for every organization
let hosts: Promise<RepositoryHost[]> | null = null

/** Where the repository of a project the current organization creates next is hosted, which linking GitHub changes. */
export function repositoryHost(): Promise<RepositoryHost> {
  return Kinotic.projects.getRepositoryHost()
}

/** Every host projects' repositories are kept on. */
export function repositoryHosts(): Promise<RepositoryHost[]> {
  let ret = hosts
  if (ret === null) {
    ret = Kinotic.projects.findRepositoryHosts().catch((err: unknown) => {
      hosts = null
      throw err
    })
    hosts = ret
  }
  return ret
}

/** The host the given project's repository is on, or null when this server is not configured for it. */
export async function projectRepositoryHost(project: Project): Promise<RepositoryHost | null> {
  return (await repositoryHosts()).find(host => host.type === project.repoHost) ?? null
}

/** Whether an organization links GitHub before it creates a project, which a host other than GitHub needs no linking for. */
export async function requiresGitHubLink(): Promise<boolean> {
  return (await repositoryHost()).type === RepoHostType.GITHUB
}

/** The web page of the repository with the given full name. */
export function repositoryUrl(repositoryHost: RepositoryHost, repoFullName: string): string {
  return `${repositoryHost.webBaseUrl}/${repoFullName}`
}
