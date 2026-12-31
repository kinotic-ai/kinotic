package org.kinotic.system.api.services.deployment;

import io.vertx.core.Future;

import java.time.Duration;

/**
 * Issues the credentials workloads act on one site's files with. A site's files live in the
 * platform's sites storage account, in a directory named by the site's hostname; the server
 * itself never reads, writes or deletes them.
 */
public interface SiteStorageService {

    /**
     * Issues the URL a publish workload publishes one site through: the site's directory in
     * the sites account, with a query carrying a SAS that allows creating, writing, listing
     * and deleting blobs within that directory alone until {@code ttl} has passed. The
     * workload appends each file's path before the query.
     *
     * @param hostname the site's hostname, which names its directory
     * @param ttl      how long the SAS stays valid
     * @return a future emitting the upload URL
     */
    Future<String> issueUploadUrl(String hostname, Duration ttl);

    /**
     * Issues the URL a workload stores files through in one folder of a site's directory, with a query
     * carrying a SAS that allows creating and writing blobs within that folder alone until {@code ttl} has
     * passed. The workload appends each file's path before the query.
     *
     * @param hostname the site's hostname, which names its directory
     * @param folder   the folder's path within the site's directory, without a leading or trailing slash
     * @param ttl      how long the SAS stays valid
     * @return a future emitting the upload URL
     */
    Future<String> issueFolderUploadUrl(String hostname, String folder, Duration ttl);

    /**
     * Issues the URL a removal workload deletes one site through: the site's directory in
     * the sites account, with a query carrying a SAS that allows listing and deleting within
     * that directory alone until {@code ttl} has passed.
     *
     * @param hostname the site's hostname, which names its directory
     * @param ttl      how long the SAS stays valid
     * @return a future emitting the removal URL
     */
    Future<String> issueRemovalUrl(String hostname, Duration ttl);

    /**
     * Issues the URL a removal workload deletes one folder of a site's directory through, with a query
     * carrying a SAS that allows listing and deleting within that folder alone until {@code ttl} has passed.
     *
     * @param hostname the site's hostname, which names its directory
     * @param folder   the folder's path within the site's directory, without a leading or trailing slash
     * @param ttl      how long the SAS stays valid
     * @return a future emitting the removal URL
     */
    Future<String> issueFolderRemovalUrl(String hostname, String folder, Duration ttl);

}
