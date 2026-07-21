package com.saas.domain.enums;

/** Role a user holds *within a tenant*. A single user may have different roles across tenants. */
public enum Role {
    OWNER,
    ADMIN,
    MEMBER,
    BILLING_ADMIN,
    GUEST
}
