package com.saas.tenancy;

import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.TransactionDefinition;

import java.sql.Statement;
import java.util.UUID;

public class TenantAwareTransactionManager extends JpaTransactionManager {

    @Override
    protected void doBegin(Object transaction, TransactionDefinition definition) {
        super.doBegin(transaction, definition);
        applyTenantContext(transaction);
    }

    private void applyTenantContext(Object transaction) {
        UUID tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            return;
        }
        EntityManager em = ((JpaTransactionObject) transaction)
            .getEntityManagerHolder().getEntityManager();
        em.unwrap(Session.class).doWork(connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.execute("SET LOCAL app.current_tenant_id = '" + tenantId + "'");
            }
        });
    }
}