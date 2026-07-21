package com.saas.service;

import com.saas.config.AppProperties;
import com.saas.config.StripeProperties;
import com.saas.domain.Tenant;
import com.saas.domain.enums.PlanTier;
import com.saas.dto.BillingDtos;
import com.saas.exception.ResourceNotFoundException;
import com.saas.repository.SubscriptionRepository;
import com.saas.repository.TenantRepository;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.model.StripeObject;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Stripe subscription billing. Gracefully disabled when no secret key is configured,
 * so the rest of the app still runs in dev.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BillingService {

    private final StripeProperties stripeProperties;
    private final AppProperties appProperties;
    private final SubscriptionRepository subscriptionRepository;
    private final TenantRepository tenantRepository;

    @PostConstruct
    void initStripe() {
        if (isStripeEnabled()) {
            Stripe.apiKey = stripeProperties.getSecretKey();
            log.info("💳 Stripe billing enabled.");
        } else {
            log.info("Stripe billing DISABLED (set STRIPE_SECRET_KEY to enable). Checkout will return a clear error.");
        }
    }

    public boolean isStripeEnabled() {
        String key = stripeProperties.getSecretKey();
        return key != null && !key.isBlank();
    }

    @Transactional
    public BillingDtos.CheckoutResponse checkout(UUID tenantId, String plan) {
        PlanTier tier = PlanTier.valueOf(plan.toUpperCase());

        // Free can be applied locally without Stripe.
        if (tier == PlanTier.FREE) {
            applyPlan(tenantId, PlanTier.FREE, null, null, null, "active");
            return new BillingDtos.CheckoutResponse(null, "Downgraded to the Free tier.");
        }
        if (!isStripeEnabled()) {
            throw new IllegalStateException(
                "Stripe is not configured. Set STRIPE_SECRET_KEY and the price IDs to enable checkout.");
        }
        String priceId = priceIdFor(tier);
        if (priceId == null || priceId.isBlank()) {
            throw new IllegalStateException("No Stripe price configured for plan " + tier);
        }

        try {
            var builder = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.SUBSCRIPTION)
                .setClientReferenceId(tenantId.toString())
                .putMetadata("tenantId", tenantId.toString())
                .putMetadata("tier", tier.name())
                .setSuccessUrl(appProperties.getFrontendUrl() + "/billing?status=success")
                .setCancelUrl(appProperties.getFrontendUrl() + "/billing?status=cancel")
                .addLineItem(SessionCreateParams.LineItem.builder()
                    .setPrice(priceId)
                    .setQuantity(1L)
                    .build());

            subscriptionRepository.findByTenantId(tenantId)
                .stream()
                .filter(s -> s.getStripeCustomerId() != null)
                .findFirst()
                .ifPresent(s -> builder.setCustomer(s.getStripeCustomerId()));

            Session session = Session.create(builder.build());
            return new BillingDtos.CheckoutResponse(session.getUrl(), null);
        } catch (StripeException e) {
            throw new IllegalStateException("Failed to create Stripe checkout session: " + e.getMessage());
        }
    }

    public void handleWebhook(String payload, String signatureHeader) {
        if (!isStripeEnabled() || stripeProperties.getWebhookSecret() == null
            || stripeProperties.getWebhookSecret().isBlank()) {
            throw new IllegalStateException("Stripe webhook secret is not configured.");
        }
        Event event;
        try {
            event = Webhook.constructEvent(payload, signatureHeader, stripeProperties.getWebhookSecret());
        } catch (Exception e) {
            throw new IllegalStateException("Invalid Stripe webhook signature: " + e.getMessage());
        }
        log.info("Stripe webhook received: {}", event.getType());

        switch (event.getType()) {
            case "checkout.session.completed" -> onCheckoutCompleted(event);
            case "customer.subscription.updated", "customer.subscription.deleted" -> onSubscriptionChanged(event);
            default -> log.debug("Unhandled Stripe event: {}", event.getType());
        }
    }

    private void onCheckoutCompleted(Event event) {
        Optional<Session> session = stripeObject(event, Session.class);
        if (session.isEmpty()) {
            return;
        }
        Session s = session.get();
        UUID tenantId = UUID.fromString(s.getClientReferenceId());
        PlanTier tier = s.getMetadata() != null && s.getMetadata().get("tier") != null
            ? PlanTier.valueOf(s.getMetadata().get("tier")) : PlanTier.PRO;
        applyPlan(tenantId, tier, s.getCustomer(), s.getSubscription(), null, "active");
    }

    private void onSubscriptionChanged(Event event) {
        Optional<com.stripe.model.Subscription> stripeSub = stripeObject(event, com.stripe.model.Subscription.class);
        if (stripeSub.isEmpty()) {
            return;
        }
        com.stripe.model.Subscription sub = stripeSub.get();
        String priceId = (sub.getItems() != null && !sub.getItems().getData().isEmpty())
            ? sub.getItems().getData().get(0).getPrice().getId() : null;
        PlanTier tier = priceId == null ? null : tierForPrice(priceId);
        String status = mapStatus(sub.getStatus());
        Instant periodEnd = sub.getCurrentPeriodEnd() == null ? null : Instant.ofEpochSecond(sub.getCurrentPeriodEnd());

        subscriptionRepository.findByStripeSubscriptionId(sub.getId()).ifPresent(local -> {
            if (tier != null) {
                local.setPlanTier(tier);
                tenantRepository.findById(local.getTenantId())
                    .ifPresent(t -> { t.setPlanTier(tier); tenantRepository.save(t); });
            }
            local.setStatus(status);
            if (periodEnd != null) {
                local.setCurrentPeriodEnd(periodEnd);
            }
            subscriptionRepository.save(local);
        });
    }

    @Transactional(readOnly = true)
    public BillingDtos.SubscriptionResponse getCurrent(UUID tenantId) {
        return subscriptionRepository.findByTenantId(tenantId)
            .map(s -> new BillingDtos.SubscriptionResponse(
                s.getPlanTier().name(), s.getStatus(), s.getStripeCustomerId(), s.getCurrentPeriodEnd()))
            .orElseGet(() -> {
                PlanTier tier = tenantRepository.findById(tenantId).map(Tenant::getPlanTier).orElse(PlanTier.FREE);
                return new BillingDtos.SubscriptionResponse(tier.name(), "active", null, null);
            });
    }

    private void applyPlan(UUID tenantId, PlanTier tier, String customerId, String subscriptionId,
                           Instant periodEnd, String status) {
        com.saas.domain.Subscription sub = subscriptionRepository.findByTenantId(tenantId)
            .orElseGet(() -> {
                com.saas.domain.Subscription s = new com.saas.domain.Subscription();
                s.setTenantId(tenantId);
                return s;
            });
        sub.setPlanTier(tier);
        if (status != null) {
            sub.setStatus(status);
        }
        if (customerId != null) {
            sub.setStripeCustomerId(customerId);
        }
        if (subscriptionId != null) {
            sub.setStripeSubscriptionId(subscriptionId);
        }
        if (periodEnd != null) {
            sub.setCurrentPeriodEnd(periodEnd);
        }
        subscriptionRepository.save(sub);
        tenantRepository.findById(tenantId).ifPresent(t -> {
            t.setPlanTier(tier);
            tenantRepository.save(t);
        });
    }

    private String priceIdFor(PlanTier tier) {
        return switch (tier) {
            case PRO -> stripeProperties.getPricePro();
            case ENTERPRISE -> stripeProperties.getPriceEnterprise();
            case FREE -> stripeProperties.getPriceFree();
        };
    }

    private PlanTier tierForPrice(String priceId) {
        if (priceId == null) {
            return PlanTier.FREE;
        }
        if (priceId.equals(stripeProperties.getPricePro())) {
            return PlanTier.PRO;
        }
        if (priceId.equals(stripeProperties.getPriceEnterprise())) {
            return PlanTier.ENTERPRISE;
        }
        return PlanTier.FREE;
    }

    private String mapStatus(String stripeStatus) {
        if (stripeStatus == null) {
            return "active";
        }
        return switch (stripeStatus) {
            case "active", "trialing" -> "active";
            case "past_due" -> "past_due";
            case "canceled", "unpaid", "incomplete", "incomplete_expired" -> "canceled";
            default -> "active";
        };
    }

    @SuppressWarnings("unchecked")
    private <T extends StripeObject> Optional<T> stripeObject(Event event, Class<T> type) {
        return event.getDataObjectDeserializer().getObject()
            .filter(type::isInstance)
            .map(o -> (T) o);
    }
}
