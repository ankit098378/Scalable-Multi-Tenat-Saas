package com.saas.security;

/** Fine-grained permission strings used in the RBAC matrix and {@code @PreAuthorize}. */
public final class Permission {

    public static final String TENANT_DELETE   = "tenant:delete";
    public static final String TENANT_UPDATE   = "tenant:update";
    public static final String TENANT_READ     = "tenant:read";

    public static final String MEMBER_INVITE   = "member:invite";
    public static final String MEMBER_REMOVE   = "member:remove";

    public static final String API_KEY_CREATE  = "api_key:create";
    public static final String API_KEY_REVOKE  = "api_key:revoke";

    public static final String BILLING_MANAGE  = "billing:manage";

    public static final String RESOURCE_CREATE = "resource:create";
    public static final String RESOURCE_READ   = "resource:read";
    public static final String RESOURCE_UPDATE = "resource:update";
    public static final String RESOURCE_DELETE = "resource:delete";

    public static final String AUDIT_READ      = "audit:read";

    private Permission() {
    }
}
