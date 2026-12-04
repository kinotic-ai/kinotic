const EYES: string[] = [
    'M140.051 161.501H99.9532C98.3692 161.501 97.0851 162.786 97.0851 164.37V184.953C97.0851 186.537 98.3692 187.822 99.9532 187.822H140.051C141.635 187.822 142.919 186.537 142.919 184.953V164.37C142.919 162.786 141.635 161.501 140.051 161.501Z',
    'M200.587 161.501H160.489C158.905 161.501 157.621 162.786 157.621 164.37V184.953C157.621 186.537 158.905 187.822 160.489 187.822H200.587C202.171 187.822 203.455 186.537 203.455 184.953V164.37C203.455 162.786 202.171 161.501 200.587 161.501Z'
]

const BODY: string[] = [
    'M217.544 142.226V204.95C217.544 205.689 217.251 206.397 216.729 206.919C216.207 207.442 215.498 207.735 214.76 207.735H85.6684C84.9298 207.735 84.2216 207.442 83.6994 206.919C83.1772 206.397 82.8838 205.689 82.8838 204.95V149.997C82.8826 149.442 83.0474 148.898 83.3571 148.437L116.159 98.0245C116.471 97.5993 116.656 97.094 116.692 96.5678C116.728 96.0416 116.614 95.5161 116.363 95.0521C116.112 94.5882 115.735 94.2051 115.275 93.9473C114.815 93.6895 114.291 93.5676 113.764 93.5959H89.2048C88.7295 93.5873 88.2599 93.7004 87.8407 93.9247C87.4215 94.149 87.0667 94.4769 86.8101 94.8772L57.0433 140.499C56.7373 140.973 56.5729 141.524 56.5698 142.087V231.215C56.5698 231.953 56.8632 232.662 57.3854 233.184C57.9076 233.707 58.6159 234 59.3544 234H240.99C241.729 234 242.437 233.707 242.959 233.184C243.482 232.662 243.775 231.953 243.775 231.215V150.109C243.774 149.553 243.938 149.01 244.248 148.549L262.069 121.17C262.39 120.745 262.581 120.237 262.622 119.706C262.663 119.175 262.55 118.644 262.298 118.175C262.046 117.706 261.665 117.319 261.2 117.06C260.735 116.801 260.206 116.681 259.675 116.714H235.115C234.635 116.718 234.164 116.84 233.742 117.068C233.319 117.296 232.959 117.624 232.692 118.023L218.018 140.499C217.685 141.012 217.52 141.616 217.544 142.226Z',
    'M196.911 49.5057H172.379C171.897 49.4952 171.42 49.6103 170.995 49.8398C170.57 50.0693 170.213 50.4052 169.957 50.8147L113.18 138.021C112.858 138.448 112.665 138.958 112.625 139.492C112.586 140.026 112.7 140.559 112.956 141.03C113.211 141.5 113.597 141.886 114.066 142.143C114.536 142.399 115.069 142.516 115.602 142.477H140.162C140.64 142.483 141.111 142.365 141.531 142.136C141.95 141.907 142.304 141.573 142.557 141.168L199.334 53.9342C199.647 53.507 199.833 52.9991 199.868 52.4702C199.903 51.9412 199.787 51.4132 199.532 50.9482C199.278 50.4831 198.896 50.1004 198.432 49.8449C197.968 49.5893 197.44 49.4718 196.911 49.5057Z',
    'M233.695 77.4418H209.135C208.657 77.4361 208.186 77.5535 207.767 77.7828C207.347 78.0121 206.994 78.3455 206.74 78.7509L168.147 138.021C167.826 138.446 167.635 138.954 167.594 139.485C167.553 140.016 167.666 140.547 167.918 141.016C168.17 141.485 168.551 141.872 169.016 142.131C169.481 142.39 170.01 142.51 170.541 142.477H195.101C195.579 142.483 196.05 142.365 196.47 142.136C196.889 141.907 197.243 141.574 197.496 141.168L236.229 81.8704C236.551 81.4356 236.74 80.9161 236.772 80.3758C236.804 79.8354 236.678 79.2974 236.409 78.8276C236.14 78.3578 235.74 77.9765 235.258 77.7304C234.776 77.4843 234.233 77.3839 233.695 77.4418Z'
]

const ASTROID: string = 'M12.983 21.186a1 1 0 0 1-1.966 0 10 10 0 0 0-8.203-8.203 1 1 0 0 1 0-1.966 10 10 0 0 0 8.203-8.203 1 1 0 0 1 1.966 0 '
                        + '10 10 0 0 0 8.203 8.203 1 1 0 0 1 0 1.966 10 10 0 0 0-8.203 8.203'

const GRADIENT_STOPS: string = '<stop offset="0" stop-color="#28FEB4"/><stop offset="0.5" stop-color="#3B82F6"/><stop offset="1" stop-color="#EC1F52"/>'

const GRADIENT_COLORS: string[] = ['#28FEB4', '#3B82F6', '#EC1F52']

/**
 * The definitions of the Kinotic gradients the marks, sparks and intro fill and stroke with, as the markup
 * of an svg element that takes no room. Place it once in the tree that shows them.
 */
export const KINOTIC_GRADIENTS: string =
    `<svg width="0" height="0" style="position:absolute" aria-hidden="true"><defs>`
    + `<linearGradient id="kinotic-gradient" x1="0" y1="0" x2="1" y2="1">${GRADIENT_STOPS}</linearGradient>`
    + `<linearGradient id="kinotic-gradient-turning" x1="0" y1="0" x2="1" y2="1">${GRADIENT_STOPS}`
    + `<animateTransform attributeName="gradientTransform" type="rotate" from="0 .5 .5" to="360 .5 .5" dur="3s" repeatCount="indefinite"/></linearGradient>`
    + `<linearGradient id="kinotic-mark-gradient" gradientUnits="userSpaceOnUse" x1="56" y1="49" x2="263" y2="234">${GRADIENT_STOPS}`
    + `<animateTransform attributeName="gradientTransform" type="rotate" from="0 159 141" to="360 159 141" dur="3s" repeatCount="indefinite"/></linearGradient>`
    + `</defs></svg>`

/**
 * The Kinotic mark as SVG markup, whose eyes blink and look around.
 * @param width the mark's width in pixels
 * @param gradient true to fill the mark with the turning Kinotic gradient, which needs KINOTIC_GRADIENTS in
 * the same tree, false for the mint fill
 * @return the svg element's markup
 */
export function kinoticMark(width: number, gradient: boolean): string {
    const fill = gradient ? 'url(#kinotic-mark-gradient)' : '#28FEB4'
    const eyes = EYES.map((d, i) => `<g class="eye" style="animation-delay:${i * 0.06}s"><path d="${d}" fill="${fill}"/></g>`).join('')
    const body = BODY.map(d => `<path d="${d}" fill="${fill}"/>`).join('')
    return `<svg class="mark" width="${width}" height="${width * 196 / 218}" viewBox="50 44 218 196" fill="none" aria-hidden="true">`
           + `<g class="gaze">${eyes}</g>${body}</svg>`
}

/**
 * The four-pointed Kinotic spark as SVG markup, filled with the Kinotic gradient, which needs
 * KINOTIC_GRADIENTS in the same tree.
 * @param size the spark's width and height in pixels
 * @return the svg element's markup
 */
export function kinoticSpark(size: number): string {
    return `<svg class="spark" width="${size}" height="${size}" viewBox="0 0 24 24" aria-hidden="true">`
           + `<path d="${ASTROID}" fill="url(#kinotic-gradient)"/></svg>`
}

// one half of the tilted ring that circles the mark: the back half passes behind it, the front half over it
function orbit(front: boolean): string {
    const side = front ? 'front' : 'back'
    return `<svg class="orbit ${side}" width="100" height="84" viewBox="0 0 100 84"><defs><clipPath id="kinotic-orbit-${side}">`
           + `<rect x="-20" y="${front ? 42 : -20}" width="140" height="${front ? 60 : 62}" transform="rotate(-18 50 42)"/></clipPath></defs>`
           + `<g clip-path="url(#kinotic-orbit-${side})"><ellipse cx="50" cy="44" rx="40" ry="12" pathLength="100" transform="rotate(-18 50 42)" `
           + `fill="none" stroke="url(#kinotic-gradient-turning)" stroke-width="${front ? 3.5 : 2.5}" stroke-linecap="round" `
           + `stroke-dasharray="38 62" opacity="${front ? 1 : 0.5}"/></g></svg>`
}

// one stroke of the burst, drawn outward from the mark's centre along an angle
function ray(angle: number, from: number, to: number, color: number, width: number, className: string, dash: string): string {
    const x = Math.cos(angle)
    const y = Math.sin(angle)
    return `<line class="${className}" x1="${40 + x * from}" y1="${42 + y * from}" x2="${40 + x * to}" y2="${42 + y * to}" pathLength="1" `
           + `stroke="${GRADIENT_COLORS[color % 3]}" stroke-width="${width}" stroke-linecap="round" stroke-dasharray="${dash}" stroke-dashoffset=".6"/>`
}

function burst(): string {
    const rays: string[] = []
    for (let i = 0; i < 16; i++) {
        const long = i % 2 === 0
        const angle = (i / 16) * Math.PI * 2 - Math.PI / 2 + (long ? 0 : 0.12)
        rays.push(ray(angle, long ? 20 : 22, long ? 50 : 38, i, long ? 2.5 : 2, long ? 'long' : 'short', '.42 2.5'))
    }
    for (let i = 0; i < 8; i++) {
        rays.push(ray((i / 8) * Math.PI * 2 + Math.PI / 8 - Math.PI / 2, 38, 46, i + 1, 3, 'short', '.01 3'))
    }
    return `<svg class="burst" width="80" height="84" viewBox="0 0 80 84">${rays.join('')}</svg>`
}

/**
 * The Kinotic assistant's entrance as markup: a spark spins up inside a ring and bursts, and the Kinotic
 * mark lands in its place, filled with the turning gradient that settles to mint and returns from time to
 * time. Needs KINOTIC_GRADIENTS in the same tree.
 * @return the markup of the 80 by 84 pixel intro
 */
export function kinoticIntro(): string {
    return `<div class="intro" aria-hidden="true">${orbit(false)}${burst()}`
           + `<svg class="astroid" width="68" height="68" viewBox="0 0 24 24"><path d="${ASTROID}" fill="url(#kinotic-gradient)"/></svg>`
           + `<div class="intro-mark">${kinoticMark(58, false)}<div class="intro-gradient">${kinoticMark(58, true)}</div></div>`
           + `${orbit(true)}</div>`
}
