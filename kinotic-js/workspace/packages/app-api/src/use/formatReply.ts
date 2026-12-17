const HEADING: RegExp = /^(#{1,4})\s+(.*)$/
const BULLET: RegExp = /^(\s*)[-*•]\s+(.*)$/
const NUMBERED: RegExp = /^(\s*)(\d+)[.)]\s+(.*)$/
const TABLE_RULE: RegExp = /^\s*\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)*\|?\s*$/
const FENCE: RegExp = /^\s*```/

function escape(text: string): string {
    return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;')
}

// the markup of one line's `code`, **bold**, *italic* and [link](https://...) spans
function inline(text: string): string {
    return escape(text)
        .replace(/`([^`\n]+)`/g, '<code>$1</code>')
        .replace(/\*\*([^*\n]+)\*\*/g, '<strong>$1</strong>')
        .replace(/(^|[\s(])\*([^*\s][^*\n]*)\*(?=$|[\s.,;:!?)])/g, '$1<em>$2</em>')
        .replace(/\[([^\]\n]+)\]\((https?:\/\/[^\s)]+)\)/g, '<a href="$2" target="_blank" rel="noopener noreferrer">$1</a>')
}

function cells(row: string): string[] {
    return row.trim().replace(/^\|/, '').replace(/\|$/, '').split('|').map(cell => cell.trim())
}

function isTable(lines: string[], at: number): boolean {
    return lines[at]!.includes('|') && at + 1 < lines.length && TABLE_RULE.test(lines[at + 1]!)
}

function isBlockStart(lines: string[], at: number): boolean {
    const line = lines[at]!
    return FENCE.test(line) || HEADING.test(line) || BULLET.test(line) || NUMBERED.test(line) || isTable(lines, at)
}

// the list that starts at the line, whose items are indented by two spaces for each level they are nested
function list(lines: string[], start: number): { markup: string, next: number } {
    let at = start
    let markup = ''
    while (at < lines.length && (BULLET.test(lines[at]!) || NUMBERED.test(lines[at]!))) {
        const numbered = NUMBERED.exec(lines[at]!)
        const bullet = BULLET.exec(lines[at]!)
        const level = Math.min(3, Math.floor((numbered ?? bullet)![1]!.length / 2))
        const marker = numbered ? numbered[2] + '.' : '•'
        const text = numbered ? numbered[3]! : bullet![2]!
        markup += `<li class="level${level}"><span class="marker">${marker}</span><span>${inline(text)}</span></li>`
        at++
    }
    return { markup: `<ul>${markup}</ul>`, next: at }
}

function table(lines: string[], start: number): { markup: string, next: number } {
    let markup = '<thead><tr>' + cells(lines[start]!).map(cell => `<th>${inline(cell)}</th>`).join('') + '</tr></thead><tbody>'
    let at = start + 2
    while (at < lines.length && lines[at]!.includes('|') && lines[at]!.trim().length > 0) {
        markup += '<tr>' + cells(lines[at]!).map(cell => `<td>${inline(cell)}</td>`).join('') + '</tr>'
        at++
    }
    return { markup: `<div class="table"><table>${markup}</tbody></table></div>`, next: at }
}

/**
 * Turns the Markdown the assistant answers in into markup: headings, bulleted and numbered lists, tables, fenced
 * code, and within a line bold, italic, code and links to http and https addresses. Everything else in the text
 * is escaped, and text that stops part way through a block, as a reply does while it streams, shows what there
 * is of it.
 * @param text the assistant's reply
 * @return the reply's markup
 */
export function formatReply(text: string): string {
    const lines = text.split('\n')
    let ret = ''
    let at = 0
    while (at < lines.length) {
        const line = lines[at]!
        const heading = HEADING.exec(line)
        if (line.trim().length === 0) {
            at++
        } else if (FENCE.test(line)) {
            let end = at + 1
            while (end < lines.length && !FENCE.test(lines[end]!)) {
                end++
            }
            ret += `<pre><code>${escape(lines.slice(at + 1, end).join('\n'))}</code></pre>`
            at = end + 1
        } else if (heading) {
            // a reply sits under the drawer's own headings, so its headings start two levels down
            const level = Math.min(6, heading[1]!.length + 2)
            ret += `<h${level}>${inline(heading[2]!)}</h${level}>`
            at++
        } else if (isTable(lines, at)) {
            const block = table(lines, at)
            ret += block.markup
            at = block.next
        } else if (BULLET.test(line) || NUMBERED.test(line)) {
            const block = list(lines, at)
            ret += block.markup
            at = block.next
        } else {
            const paragraph: string[] = []
            while (at < lines.length && lines[at]!.trim().length > 0 && (paragraph.length === 0 || !isBlockStart(lines, at))) {
                paragraph.push(inline(lines[at]!))
                at++
            }
            ret += `<p>${paragraph.join('<br>')}</p>`
        }
    }
    return ret
}
