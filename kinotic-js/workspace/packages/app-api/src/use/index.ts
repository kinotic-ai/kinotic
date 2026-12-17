import { KinoticUseElement } from '@/use/KinoticUseElement'

export * from '@/use/KinoticUseElement'

if (!customElements.get('kinotic-use')) {
    customElements.define('kinotic-use', KinoticUseElement)
}
