import {AuthzCheck, AuthzResource, Publish} from '@kinotic-ai/core'

/**
 * The application's own service: the runtime hosting it registers it in the system's directory with the
 * definition `kinotic sync` generated for it, so the system checks every request to it against the
 * application's store.
 */
@Publish('com.acme.reports')
@AuthzResource({resourceType: 'report', parent: 'tenant', roles: [{id: 'report.generator', permissions: ['can_generate']}]})
export class ReportService {

    async findReports(): Promise<string[]> {
        return ['quarterly']
    }

    @AuthzCheck({permission: 'can_generate', resourceType: 'tenant'})
    async generate(name: string): Promise<string> {
        return `generated ${name}`
    }
}
