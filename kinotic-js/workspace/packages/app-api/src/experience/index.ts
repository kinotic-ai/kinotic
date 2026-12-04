import { KinoticExperienceElement } from '@/experience/KinoticExperienceElement'

export * from '@/experience/KinoticExperienceElement'

if (!customElements.get('kinotic-experience')) {
    customElements.define('kinotic-experience', KinoticExperienceElement)
}
