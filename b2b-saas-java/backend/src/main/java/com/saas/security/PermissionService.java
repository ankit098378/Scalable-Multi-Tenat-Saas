package com.saas.security;

import com.saas.domain.enums.Role;
import com.saas.tenancy.TenantContext;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

import static com.saas.security.Permission.*;

/**
 * Role-Based Access Control. Usage from controllers:
 * <pre>
 *   &#64;PreAuthorize("@perm.can('api_key:create')")
 * </pre>
 * Reads the current {@link TenantContext} to resolve the caller's role within the tenant.
 */
@Component("perm")
public class PermissionService {

    private static final Set<String> OWNER = Set.of(
        TENANT_DELETE, TENANT_UPDATE, TENANT_READ,
        MEMBER_INVITE, MEMBER_REMOVE,
        API_KEY_CREATE, API_KEY_REVOKE,
        BILLING_MANAGE,
        RESOURCE_CREATE, RESOURCE_READ, RESOURCE_UPDATE, RESOURCE_DELETE,
        AUDIT_READ);

    private static final Set<String> ADMIN = Set.of(
        TENANT_UPDATE, TENANT_READ,
        MEMBER_INVITE, MEMBER_REMOVE,
        API_KEY_CREATE, API_KEY_REVOKE,
        RESOURCE_CREATE, RESOURCE_READ, RESOURCE_UPDATE, RESOURCE_DELETE,
        AUDIT_READ);

    private static final Set<String> MEMBER = Set.of(
        RESOURCE_CREATE, RESOURCE_READ, RESOURCE_UPDATE, RESOURCE_DELETE);

    private static final Set<String> BILLING_ADMIN = Set.of(
        TENANT_READ, BILLING_MANAGE, RESOURCE_READ, AUDIT_READ);

    private static final Set<String> GUEST = Set.of(RESOURCE_READ);

    private static final Map<Role, Set<String>> MATRIX = Map.of(
        Role.OWNER, OWNER,
        Role.ADMIN, ADMIN,
        Role.MEMBER, MEMBER,
        Role.BILLING_ADMIN, BILLING_ADMIN,
        Role.GUEST, GUEST);

    public boolean can(String permission) {
        TenantContext.Ctx ctx = TenantContext.get();
        if (ctx == null) {
            return false;
        }
        return MATRIX.getOrDefault(ctx.role(), Set.of()).contains(permission);
    }
}
