package org.kinotic.domain.api.utils;

import org.kinotic.domain.api.model.security.participant.SystemParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.core.api.exceptions.AuthorizationException;
import com.github.slugify.Slugify;
import io.opentelemetry.api.common.AttributeKey;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.event.ZoneRules;
import org.kinotic.core.api.security.Participant;
import org.kinotic.core.api.security.ParticipantConstants;
import org.kinotic.core.api.utils.ZoneUtil;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.OrganizationScoped;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.model.security.DelegateType;
import org.kinotic.domain.api.model.security.identity.DelegatingParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.MachineParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.ParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.ParticipantIdentityType;
import org.kinotic.domain.api.model.security.identity.ScopedParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.UserParticipantIdentity;
import org.kinotic.domain.api.model.security.participant.ApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultApplicationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultOrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.DefaultSystemParticipant;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.security.participant.ParticipantScope;
import org.kinotic.domain.api.model.security.participant.ScopedParticipant;
import org.kinotic.domain.api.model.security.participant.SystemParticipant;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Created By Navíd Mitchell 🤪on 2/13/26
 */
public class DomainUtil {

    /**
     * The zone for the services organizations use to manage their members, applications and
     * entity definitions
     */
    public static final String MANAGEMENT_API_ZONE = "management-api";

    /**
     * The zone for the application facing data services, such as entity persistence
     * and named query execution
     */
    public static final String APP_API_ZONE = "app-api";

    /**
     * The zone for the system's own services, only reachable by system participants
     */
    public static final String SYSTEM_API_ZONE = "system-api";

    /**
     * The leading label of application zones, which follow the form app.&lt;organizationId&gt;.&lt;applicationId&gt;
     */
    public static final String APP_ZONE_PREFIX = "app";

    /**
     * The zone an application's own services are addressed in, {@code app.<organizationId>.<applicationId>},
     * which the application's runtimes and users reach and nothing outside the application does.
     *
     * @param organizationId the application's organization
     * @param applicationId  the application
     * @return the zone
     */
    public static String applicationZone(String organizationId, String applicationId) {
        return APP_ZONE_PREFIX + "." + organizationId + "." + applicationId;
    }

    /**
     * The application whose services a zone addresses, the inverse of {@link #applicationZone}.
     *
     * @param zone the zone, or null
     * @return the application of an {@code app.<organizationId>.<applicationId>} zone or a zone within it, or null
     *         for any other zone
     */
    public static ApplicationKey applicationOfZone(String zone) {
        String[] labels = zone != null ? zone.split("\\.") : new String[0];
        // a client names the zone, so a label may be empty
        return labels.length >= 3 && APP_ZONE_PREFIX.equals(labels[0]) && !labels[1].isEmpty() && !labels[2].isEmpty()
                ? new ApplicationKey(labels[1], labels[2])
                : null;
    }

    /**
     * Derives the zone rules of one of Kinotic OS's participants. Application participants send to the
     * {@code app-api} data plane and their own {@code app.<organizationId>.<applicationId>} zone and subscribe in no
     * zone at all. Organization participants send to the {@code management-api} management surface, {@code app-api},
     * and their own {@code app.<organizationId>} zones, and subscribe within the zones they host services in; an
     * application's runtime authenticates as an organization participant to host and call its services. System
     * participants send everywhere and subscribe in the {@code system-api} zone, a system machine only under its own
     * id as the scope: a worker node's vm-manager hosts its service at the address of the machine it authenticates as.
     *
     * @param participant the authenticated participant
     * @param hostedZones the zones an organization participant hosts services in, each within its organization's
     *                    {@code app.<organizationId>} zones; ignored for every other participant
     * @return the participant's zone rules
     * @throws IllegalArgumentException when the participant is of a type with no zone rules, one of its ids cannot
     *                                  form a valid zone label, or a hosted zone lies outside the organization's
     *                                  application zones
     */
    public static ZoneRules zoneRules(Participant participant, Collection<String> hostedZones) {
        Validate.notNull(participant, "participant must not be null");
        Validate.notNull(hostedZones, "hostedZones must not be null");
        if (!(participant instanceof ScopedParticipant scopedParticipant)) {
            throw new IllegalArgumentException("Unknown participant type " + participant.getClass().getName()
                                                       + ", no zone routing rules exist for it");
        }
        return switch (scopedParticipant) {

            // management-api and app-api are hosted in-process only, so no connection may ever
            // subscribe to them; system-api stays subscribable for the vm-manager nodes that host there
            case SystemParticipant system -> {
                ZoneRules rules = ZoneRules.sendingToAnyZone(Set.of(SYSTEM_API_ZONE));
                yield isMachineParticipant(system) ? rules.subscribingUnderScope(system.getId()) : rules;
            }

            // validatedApplicationZone validates the ids, so an id that could shift the zone's label structure
            // fails instead of widening access
            case ApplicationParticipant applicationParticipant ->
                    ZoneRules.of(Set.of(APP_API_ZONE, validatedApplicationZone(applicationParticipant.getOrganizationId(),
                                                                               applicationParticipant.getApplicationId())),
                                 Set.of());

            case OrganizationParticipant organizationParticipant -> {
                // the organization id becomes a zone label, so it is validated the same way
                ZoneUtil.validateLabel(organizationParticipant.getOrganizationId());
                String orgAppsZone = APP_ZONE_PREFIX + "." + organizationParticipant.getOrganizationId();
                for (String hostedZone : hostedZones) {
                    Validate.isTrue(ZoneUtil.zoneMatches(hostedZone, Set.of(orgAppsZone)),
                                    "The zone '%s' is not one of the organization's application zones", hostedZone);
                }
                yield ZoneRules.of(Set.of(MANAGEMENT_API_ZONE, APP_API_ZONE, orgAppsZone), Set.copyOf(hostedZones));
            }
        };
    }

    /**
     * {@link #applicationZone}, with each id validated as a zone label.
     *
     * @param organizationId the application's organization
     * @param applicationId  the application
     * @return the zone
     * @throws IllegalArgumentException when an id is not a single valid zone label
     */
    public static String validatedApplicationZone(String organizationId, String applicationId) {
        // Each id must be a single dot-free label: a dot inside an id would shift the
        // app.<organizationId>.<applicationId> label structure, letting one (org, app) pair
        // produce the same zone as a different pair plus a sub zone
        ZoneUtil.validateLabel(organizationId);
        ZoneUtil.validateLabel(applicationId);
        return applicationZone(organizationId, applicationId);
    }

    /**
     * The participant metadata key naming the owner a delegate acts for, whose authority the delegate holds.
     */
    public static final String ON_BEHALF_OF_METADATA_KEY = "onBehalfOf";

    /**
     * The participant metadata key naming a delegate's {@link DelegateType}, which bounds the owner's permissions it exercises.
     */
    public static final String DELEGATE_TYPE_METADATA_KEY = "delegateType";

    /**
     * The prefix of the Elasticsearch indices the platform creates, including the index that holds
     * the items of each published EntityDefinition
     */
    public static final String INDEX_PREFIX = "kinotic_";

    /** The system's id wherever a scope's id names an owner, such as a secret scope; no organization may take it. */
    public static final String SYSTEM_ID = "system";

    /** The span attribute naming the organization a traced operation was made in. */
    public static final AttributeKey<String> ORGANIZATION_ID_ATTRIBUTE = AttributeKey.stringKey("kinotic.organization.id");

    /** The span attribute naming the application a traced operation was made in. */
    public static final AttributeKey<String> APPLICATION_ID_ATTRIBUTE = AttributeKey.stringKey("kinotic.application.id");

    /**
     * The span attribute naming the layer of the participant a traced operation was made for: {@code system},
     * {@code organization} or {@code application}.
     */
    public static final AttributeKey<String> PARTICIPANT_SCOPE_ATTRIBUTE = AttributeKey.stringKey("kinotic.participant.scope");

    /** The span attribute naming the {@code DelegateType} of a traced operation's delegate caller, such as {@code MCP_CLIENT}. */
    public static final AttributeKey<String> DELEGATE_TYPE_ATTRIBUTE = AttributeKey.stringKey("kinotic.delegate.type");

    // no organization carries the platform's name: an id beginning with it would put that name on a customer's
    // hosts, <org>--<app> under the apps-api domain and *.<org> under the sites domain
    private static final String RESERVED_ID_PREFIX = "kinotic";
    /** The participant metadata key of the name a participant is shown by. */
    public static final String DISPLAY_NAME_METADATA_KEY = "displayName";
    private static final String ENTITY_DOCUMENT_ID_SEPARATOR = ":";
    // the labels the platform itself holds under its domains, which an organization's subdomain must never shadow;
    // the path segments the organization login's own routes claim under /api/auth/org/login/, which an
    // organization's id would be mistaken for; and the system's own id
    private static final Set<String> RESERVED_ORGANIZATION_IDS = Set.of("www", "api", "apps-api", "system-api", "portal",
                                                                         "console", "mail", "admin", "login", "status", "docs",
                                                                         "stage", "find", "social", "sso", "providers",
                                                                         "choices", SYSTEM_ID);

    // Project ids may start with a digit because they embed application ids, which may
    // themselves start with a digit
    private static final Pattern ProjectIdPattern = Pattern.compile("^[a-z0-9][a-z0-9.-]*$");
    private static final Pattern EntityDefinitionNamePattern = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    // Dash separator, not underscore: slugified ids become zone labels, and underscores are
    // illegal in a URI host (CRIs are valid URIs by convention)
    private static final Slugify SLUGIFY = Slugify.builder().build();

    /**
     * Validates that the given application id contains only lowercase letters, digits, and
     * interior dashes, never {@code --}, and is not a zone label the platform reserves for itself.
     *
     * @param applicationId to validate
     * @throws IllegalArgumentException if the application id is null, invalid, or reserved
     */
    public static void validateApplicationId(String applicationId) {
        if (applicationId == null) {
            throw new IllegalArgumentException("Application Id must not be null");
        }
        validateZoneLabelId(applicationId);
    }

    /**
     * Validates that the given organization id contains only lowercase letters, digits, and
     * interior dashes, never {@code --}, is not a zone label or host label the platform reserves,
     * and does not begin with the prefix reserved for the platform's own organizations.
     *
     * @param organizationId to validate
     * @throws IllegalArgumentException if the organization id is null, invalid, or reserved
     */
    public static void validateOrganizationId(String organizationId) {
        if (organizationId == null) {
            throw new IllegalArgumentException("Organization Id must not be null");
        }
        validateZoneLabelId(organizationId);
        // an organization id of "xn" would start its applications' host labels with "xn--", which
        // DNS reserves for internationalized labels
        Validate.isTrue(!"xn".equals(organizationId), "Organization Id '%s' is reserved", organizationId);
        Validate.isTrue(!organizationId.startsWith(RESERVED_ID_PREFIX),
                        "Organization Id '%s' is reserved by the platform", organizationId);
        Validate.isTrue(!RESERVED_ORGANIZATION_IDS.contains(organizationId),
                        "Organization Id '%s' is reserved by the platform", organizationId);
    }

    /**
     * Validates that the given UI name, the name of a project's UI package, contains only lowercase
     * letters, digits, and interior dashes, never {@code --}.
     *
     * @param uiName to validate
     * @throws IllegalArgumentException if the UI name is null or invalid
     */
    public static void validateUiName(String uiName) {
        if (uiName == null) {
            throw new IllegalArgumentException("UI name must not be null");
        }
        validateHostLabelPart(uiName);
    }

    /**
     * Validates that the given tenant id contains only lowercase letters, digits, and interior dashes,
     * never {@code --}, and is at most {@link HostLabelUtil#MAX_TENANT_ID_LENGTH} characters, since it is the
     * first name of the tenant's site labels.
     *
     * @param tenantId to validate
     * @throws IllegalArgumentException if the tenant id is null, invalid, or too long
     */
    public static void validateTenantId(String tenantId) {
        if (tenantId == null) {
            throw new IllegalArgumentException("Tenant Id must not be null");
        }
        validateHostLabelPart(tenantId);
        Validate.isTrue(tenantId.length() <= HostLabelUtil.MAX_TENANT_ID_LENGTH,
                        "Tenant Id '%s' is longer than %d characters; shorten the tenant name", tenantId, HostLabelUtil.MAX_TENANT_ID_LENGTH);
    }

    private static void validateZoneLabelId(String id) {
        validateHostLabelPart(id);
        Validate.isTrue(!SYSTEM_API_ZONE.equals(id), "Id '%s' is reserved by the platform", id);
    }

    // ids and UI names are joined with the separator into one host label, so a name holding it would let
    // two applications form the same label: org "a" with app "b--c" and org "a--b" with app "c"
    private static void validateHostLabelPart(String name) {
        ZoneUtil.validateLabel(name);
        Validate.isTrue(!name.contains(HostLabelUtil.HOST_LABEL_SEPARATOR), "'%s' must not contain '%s'", name, HostLabelUtil.HOST_LABEL_SEPARATOR);
    }

    public static void validateProjectId(String projectId){
        if(projectId == null){
            throw new IllegalArgumentException("Project Id must not be null");
        }
        if (!ProjectIdPattern.matcher(projectId).matches()){
            throw new IllegalArgumentException("Kinotic Project Id Invalid, first character must be a " +
                                                       "letter or number. And contain only letters, numbers, periods or dashes. Got "+ projectId);
        }
    }

    /**
     * Creates the id of an {@link EntityDefinition}, {@code <organizationId>.<applicationId>.<name>} lowercased.
     *
     * @param applicationKey       the application the definition belongs to
     * @param entityDefinitionName the definition's name
     * @return the {@link EntityDefinition} id
     */
    public static String createEntityDefinitionId(ApplicationKey applicationKey, String entityDefinitionName){
        return (applicationKey.organizationId() + "." + applicationKey.applicationId() + "." + entityDefinitionName).toLowerCase();
    }

    /**
     * The Elasticsearch {@code _id} an entity's item is stored under. A {@link MultiTenancyType#SHARED} entity
     * prefixes the item's id with its tenant, so two tenants may each hold an item of the same id. The separator is
     * a character a tenant id never holds, so no two tenant and item id pairs share a document id.
     *
     * @param multiTenancyType how the entity separates its tenants
     * @param tenantId         the item's tenant, required for a {@link MultiTenancyType#SHARED} entity
     * @param id               the item's id
     * @return the document id
     * @throws IllegalArgumentException if the entity is {@link MultiTenancyType#SHARED} and the tenant id holds the separator
     */
    public static String createEntityDocumentId(MultiTenancyType multiTenancyType, String tenantId, String id){
        String ret;
        if(multiTenancyType == MultiTenancyType.SHARED){
            // the id after the first separator may hold the separator itself, so only the tenant id must be free of it
            Validate.isTrue(!tenantId.contains(ENTITY_DOCUMENT_ID_SEPARATOR),
                            "Tenant Id '%s' must not contain '%s'", tenantId, ENTITY_DOCUMENT_ID_SEPARATOR);
            ret = tenantId + ENTITY_DOCUMENT_ID_SEPARATOR + id;
        }else{
            ret = id;
        }
        return ret;
    }

    /**
     * Function will validate a {@link EntityDefinition}
     *
     * @param entityDefinition to validate
     * @throws IllegalArgumentException will be thrown if the {@link EntityDefinition} is invalid
     */
    public static void validateEntityDefinition(EntityDefinition entityDefinition){

        validateEntityDefinitionName(entityDefinition.getName());

        validateApplicationId(entityDefinition.getApplicationId());

        validateProjectId(entityDefinition.getProjectId());

        if (entityDefinition.getSchema() == null) {
            throw new IllegalArgumentException("EntityDefinition schema must not be null");
        }
    }

    /**
     * Function will validate the {@link EntityDefinition} name
     *
     * @param entityDefinitionName to validate
     * @throws IllegalArgumentException will be thrown if the {@link EntityDefinition} name is invalid
     */
    public static void validateEntityDefinitionName(String entityDefinitionName){
        if(entityDefinitionName == null){
            throw new IllegalArgumentException("EntityDefinition name must not be null");
        }
        if (!EntityDefinitionNamePattern.matcher(entityDefinitionName).matches()){
            throw new IllegalArgumentException("EntityDefinition Name Invalid, first character must be a " +
                                               "letter, number or underscore. And contain only letters, numbers or underscores. Got "+ entityDefinitionName);
        }
    }

    /**
     * Function will validate the property name
     *
     * @param propertyName to validate
     * @throws IllegalArgumentException will be thrown if the property name is invalid
     */
    public static void validatePropertyName(String propertyName){
        if(propertyName == null){
            throw new IllegalArgumentException("Property Name must not be null");
        }
        if(propertyName.length() > 255){
            throw new IllegalArgumentException("Property Name cannot have more than 255 characters");
        }
        if(!EntityDefinitionNamePattern.matcher(propertyName).matches()){
            throw new IllegalArgumentException("Property Name Invalid, first character must be a " +
                                               "letter, number or underscore. And contain only letters, numbers or underscores. Got "+ propertyName);
        }
    }

    /**
     * Derives an id from the given text, slugified to lowercase letters, digits, and interior
     * dashes.
     *
     * @param text to derive the id from
     * @return the derived id
     * @throws IllegalArgumentException if the text is blank or has no usable characters
     */
    public static String slugifyId(String text) {
        Validate.notBlank(text, "Cannot derive an id from a blank value");
        // Slugify keeps separators it produced at the edges ("Acme Inc." -> "acme-inc-"), but
        // the id must start and end alphanumeric
        String id = StringUtils.strip(SLUGIFY.slugify(text), "-");
        Validate.notEmpty(id, "Cannot derive an id from '%s', it has no usable characters", text);
        // Guards against a Slugify behavior change; the version in use only emits lowercase
        // letters, digits, and dashes
        ZoneUtil.validateLabel(id);
        return id;
    }

    /**
     * Normalizes an email address to its canonical stored form: trimmed and lowercased
     * with {@link Locale#ROOT} (locale-sensitive lowercasing corrupts emails under e.g.
     * a Turkish default locale). Emails are matched with exact-match term filters, so
     * every write and every lookup must agree on this one form.
     *
     * @param email to normalize, must not be blank
     * @return the normalized email
     * @throws IllegalArgumentException if {@code email} is blank
     * @throws NullPointerException if {@code email} is null
     */
    public static String normalizeEmail(String email) {
        Validate.notBlank(email, "email cannot be blank");
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Hashes the given raw password using BCrypt.
     *
     * @param rawPassword to hash
     * @return the BCrypt hash of the given password
     */
    public static String hashPassword(String rawPassword) {
        return PASSWORD_ENCODER.encode(rawPassword);
    }

    /**
     * Verifies that the given raw password matches the given BCrypt hash.
     *
     * @param rawPassword to verify
     * @param hash        the BCrypt hash to verify against
     * @return true if the password matches the hash
     */
    public static boolean verifyPassword(String rawPassword, String hash) {
        return PASSWORD_ENCODER.matches(rawPassword, hash);
    }

    /**
     * Generates a high-entropy, URL-safe token from {@code numBytes} of secure random data.
     * Used for bearer secrets (device codes, refresh tokens) whose plaintext is shown to a
     * client once and only ever stored as a hash.
     *
     * @param numBytes number of random bytes to draw before base64url encoding
     * @return a base64url-encoded random token without padding
     */
    public static String generateUrlSafeToken(int numBytes) {
        byte[] bytes = new byte[numBytes];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Returns the SHA-256 hash of {@code value} as a lowercase hex string. Suitable for
     * at-rest storage of high-entropy bearer tokens — the entropy makes a fast unsalted
     * digest safe, and the deterministic output allows lookup by hash.
     *
     * @param value the value to hash
     * @return the SHA-256 digest as lowercase hex
     */
    public static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    /**
     * Builds the {@link Participant} security identity for an authenticated {@link ParticipantIdentity}: a
     * {@link DefaultSystemParticipant} for a system user, and for a {@link ScopedParticipantIdentity} the participant
     * of the layer its scope is:
     * <ul>
     *   <li>SYSTEM → {@link DefaultSystemParticipant}</li>
     *   <li>ORGANIZATION → {@link DefaultOrganizationParticipant}</li>
     *   <li>APPLICATION → {@link DefaultApplicationParticipant}, carrying the {@code tenantId} too</li>
     * </ul>
     *
     * @param identity the authenticated identity
     * @return the typed participant for the given identity
     */
    public static Participant createParticipant(ParticipantIdentity identity) {
        ParticipantScope scope = scopeOf(identity);
        Map<String, String> metadata = participantMetadata(identity);
        Participant ret;
        if (scope.organizationId() == null) {
            ret = DefaultSystemParticipant.builder()
                                          .id(identity.getId())
                                          .metadata(metadata)
                                          .roles(List.of())
                                          .build();
        } else if (scope.applicationId() == null) {
            ret = DefaultOrganizationParticipant.builder()
                                                .id(identity.getId())
                                                .organizationId(scope.organizationId())
                                                .metadata(metadata)
                                                .roles(List.of())
                                                .build();
        } else {
            ret = DefaultApplicationParticipant.builder()
                                               .id(identity.getId())
                                               .organizationId(scope.organizationId())
                                               .applicationId(scope.applicationId())
                                               .tenantId(scope.tenantId())
                                               .metadata(metadata)
                                               .roles(List.of())
                                               .build();
        }
        return ret;
    }

    /**
     * Requires the participant to be a person (participant type {@code user}), rejecting
     * delegates and every other kind. Guards operations that grant or revoke authority —
     * consent, delegate management — which only the human owner may perform.
     *
     * @param participant the calling participant
     * @throws IllegalArgumentException if the participant is not a user
     */
    public static void requireUserParticipant(Participant participant) {
        String type = participant.getMetadata().get(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY);
        if (!ParticipantConstants.PARTICIPANT_TYPE_USER.equals(type)) {
            throw new IllegalArgumentException("Only a signed-in user may perform this action");
        }
    }

    /** The name the participant is shown by, or {@code null} when its identity carries none. */
    public static String displayNameOf(Participant participant) {
        return participant.getMetadata().get(DISPLAY_NAME_METADATA_KEY);
    }

    /** The name an invitation names the participant by as its sender: its display name, else its email, else its id. */
    public static String senderNameOf(Participant participant) {
        String ret = participant.getId();
        String name = displayNameOf(participant);
        String email = participant.getMetadata().get("email");
        if (name != null && !name.isBlank()) {
            ret = name;
        } else if (email != null && !email.isBlank()) {
            ret = email;
        }
        return ret;
    }

    /** Whether the participant is a machine, as opposed to a person or a delegate acting for one. */
    public static boolean isMachineParticipant(Participant participant) {
        return ParticipantConstants.PARTICIPANT_TYPE_MACHINE.equals(participant.getMetadata().get(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY));
    }

    /**
     * Narrows a loaded identity to the expected subtype and confirms the caller owns it.
     * Unknown ids, other subtypes, and identities of other owners all fail with the same
     * message — no existence oracle.
     *
     * @param identity        the identity a lookup returned, possibly null
     * @param type            the subtype the operation manages
     * @param ownedByCaller   whether the identity belongs to the caller
     * @param notFoundMessage the single failure message for every miss
     * @return the identity narrowed to {@code type}
     * @throws IllegalArgumentException with {@code notFoundMessage} on any miss
     */
    public static <T extends ParticipantIdentity> T requireOwned(ParticipantIdentity identity,
                                                                 Class<T> type,
                                                                 Predicate<T> ownedByCaller,
                                                                 String notFoundMessage) {
        if (!type.isInstance(identity) || !ownedByCaller.test(type.cast(identity))) {
            throw new IllegalArgumentException(notFoundMessage);
        }
        return type.cast(identity);
    }

    /**
     * Confirms an organization-scoped entity a lookup returned belongs to the caller's
     * organization. A missing entity and another organization's fail with the same message —
     * no existence oracle.
     *
     * @param entity          the entity a lookup returned, possibly null
     * @param organizationId  the caller's organization
     * @param notFoundMessage the single failure message for every miss
     * @return the entity
     * @throws IllegalArgumentException with {@code notFoundMessage} on any miss
     */
    public static <T extends OrganizationScoped<?>> T requireOwned(T entity, String organizationId, String notFoundMessage) {
        if (entity == null || !organizationId.equals(entity.getOrganizationId())) {
            throw new IllegalArgumentException(notFoundMessage);
        }
        return entity;
    }

    /**
     * Renders a structural scope for logs and error messages: {@code SYSTEM},
     * {@code ORGANIZATION/<orgId>}, or {@code APPLICATION/<orgId>/<appId>}.
     */
    public static String describeScope(String organizationId, String applicationId) {
        if (organizationId == null && applicationId == null) return "SYSTEM";
        if (applicationId == null) return "ORGANIZATION/" + organizationId;
        return "APPLICATION/" + organizationId + "/" + applicationId;
    }

    /**
     * The id {@code participant}'s scope keeps its own sign-in configuration and its users' sign-in methods under:
     * its organization's for an organization's participant, {@link #SYSTEM_ID} for a system participant.
     *
     * @throws AuthorizationException if the participant is of neither scope
     */
    public static String signInOwnerIdOf(Participant participant) {
        return switch (participant) {
            case OrganizationParticipant member -> member.getOrganizationId();
            case SystemParticipant _ -> SYSTEM_ID;
            default -> throw new AuthorizationException("Access denied");
        };
    }

    /** The scope a participant acts in: its own for a scoped participant, the system's (all null) otherwise. */
    public static ParticipantScope scopeOf(Participant participant) {
        return participant instanceof ScopedParticipant scoped ? scoped.getScope() : new ParticipantScope(null, null, null);
    }

    /**
     * The scope ids an identity carries: a {@link ScopedParticipantIdentity}'s scope, and none (all {@code null}) for
     * a system user.
     */
    public static ParticipantScope scopeOf(ParticipantIdentity identity) {
        return identity instanceof ScopedParticipantIdentity scoped ? scoped.scope() : new ParticipantScope(null, null, null);
    }

    private static Map<String, String> participantMetadata(ParticipantIdentity identity) {
        Map<String, String> metadata = new HashMap<>();
        metadata.put(ParticipantConstants.PARTICIPANT_TYPE_METADATA_KEY, participantTypeFor(identity.getType()));
        switch (identity) {
            case UserParticipantIdentity user -> {
                metadata.put("email", user.getEmail());
                metadata.put(DISPLAY_NAME_METADATA_KEY,
                             user.getDisplayName() != null ? user.getDisplayName() : user.getEmail());
            }
            case DelegatingParticipantIdentity delegate -> {
                metadata.put(ON_BEHALF_OF_METADATA_KEY, delegate.getOwnerId());
                metadata.put(DELEGATE_TYPE_METADATA_KEY, delegate.getDelegateType().name());
                metadata.put(DISPLAY_NAME_METADATA_KEY,
                             delegate.getDisplayName() != null ? delegate.getDisplayName() : delegate.getId());
            }
            case MachineParticipantIdentity machine ->
                    metadata.put(DISPLAY_NAME_METADATA_KEY, machine.getDisplayName());
        }
        return Map.copyOf(metadata);
    }

    private static String participantTypeFor(ParticipantIdentityType type) {
        return switch (type) {
            case SYSTEM_USER, ORGANIZATION_USER, APPLICATION_USER -> ParticipantConstants.PARTICIPANT_TYPE_USER;
            case DELEGATE -> ParticipantConstants.PARTICIPANT_TYPE_DELEGATE;
            case MACHINE -> ParticipantConstants.PARTICIPANT_TYPE_MACHINE;
        };
    }

}
