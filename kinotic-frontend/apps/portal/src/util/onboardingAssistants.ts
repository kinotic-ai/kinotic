import { apiUrl } from '@kinotic-ai/frontend-common'

// This deployment's MCP server
const MCP_URL = new URL(apiUrl('/mcp'), window.location.origin).toString()
// The MCP server the Kinotic plugin connects to by itself
const PLUGIN_MCP_URL = 'https://api.kinotic.ai/mcp'
const MCP_HOST = new URL(MCP_URL).hostname
const LOCAL_KINOTIC = ['localhost', '127.0.0.1'].includes(MCP_HOST)
// A Kinotic the plugin does not connect to by itself is added to the agent as an MCP server of its own
export const OWN_SERVER = MCP_URL !== PLUGIN_MCP_URL
export const OWN_SERVER_NAME = LOCAL_KINOTIC ? 'kinotic-local' : `kinotic-${MCP_HOST.replaceAll('.', '-')}`
// How the page refers to this Kinotic where the plugin's own server is another one
export const OWN_KINOTIC = LOCAL_KINOTIC ? 'local Kinotic' : `Kinotic at ${MCP_HOST}`

export type AssistantId = 'claude' | 'chatgpt' | 'grok'

/** An AI the person may already build with, and how its coding agent is connected to Kinotic. */
export interface Assistant {
  id: AssistantId
  /** The AI, as the person knows it. */
  name: string
  /** Its coding agent, which the Kinotic plugin installs into. */
  agent: string
  /** Shell commands that install the Kinotic plugin into the agent. */
  installCommands: string[]
  /** How this Kinotic's MCP server is added to the agent beside the plugin's own. */
  ownServer: { how: string, lines: string[] }
  /** The plugin's MCP server as the agent lists it. */
  pluginServer: string
  /** What the person does to sign the agent in to the given MCP server. */
  signIn: (server: string) => string
}

export const ASSISTANTS: Assistant[] = [
  {
    id: 'claude',
    name: 'Claude',
    agent: 'Claude Code',
    installCommands: ['claude plugin marketplace add kinotic-ai/agent-plugin', 'claude plugin install kinotic@kinotic'],
    ownServer: { how: 'by running', lines: [`claude mcp add -s user --transport http ${OWN_SERVER_NAME} ${MCP_URL}`] },
    pluginServer: 'plugin:kinotic:kinotic-os',
    signIn: server => `Run /mcp in Claude Code, select ${server} and authenticate, then approve the consent screen that opens in your browser. If ${server} isn't listed, run /reload-plugins first.`
  },
  {
    id: 'chatgpt',
    name: 'ChatGPT',
    agent: 'Codex',
    installCommands: ['codex plugin marketplace add kinotic-ai/agent-plugin', 'codex plugin add kinotic@kinotic'],
    ownServer: { how: 'by running', lines: [`codex mcp add ${OWN_SERVER_NAME} --url ${MCP_URL}`] },
    pluginServer: 'kinotic-os',
    signIn: server => `Run codex mcp login ${server} in a terminal, then approve the consent screen that opens in your browser.`
  },
  {
    id: 'grok',
    name: 'Grok',
    agent: 'Grok Build',
    installCommands: ['grok plugin install kinotic-ai/agent-plugin --trust'],
    ownServer: {
      how: 'by adding this to ~/.grok/config.toml',
      // Grok Build has no client metadata document of its own, so it signs in as the one Kinotic publishes
      lines: [`[mcp_servers.${OWN_SERVER_NAME}]`, `url = "${MCP_URL}"`, 'oauth_client_id = "https://kinotic.ai/oauth/grok-build-client.json"']
    },
    pluginServer: 'kinotic-os',
    signIn: server => `Run /mcps in Grok Build, select ${server} and press i, then approve the consent screen that opens in your browser.`
  }
]
