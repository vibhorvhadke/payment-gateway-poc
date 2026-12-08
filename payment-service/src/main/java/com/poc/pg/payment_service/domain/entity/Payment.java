package com.poc.pg.payment_service.domain.entity;

import com.poc.pg.payment_service.domain.enums.PaymentMethod;
import com.poc.pg.payment_service.domain.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "payment")
public class Payment extends AuditableEntity {

    @Id
    @Column(name = "id", length = 40)
    private String id;

    @Column(name = "order_id", nullable = false, length = 40)
    private String orderId;

    @Column(name = "merchant_id", nullable = false, length = 40)
    private String merchantId;

    /** Amount in smallest currency unit (paise for INR). */
    @Column(name = "amount", nullable = false)
    private Long amount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, length = 20)
    private PaymentMethod method;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "card_last4", length = 4)
    private String cardLast4;

    @Column(name = "card_network", length = 20)
    private String cardNetwork;

    @Column(name = "bank_reference", length = 100)
    private String bankReference;

    @Column(name = "error_code", length = 50)
    private String errorCode;

    @Column(name = "error_description", length = 255)
    private String errorDescription;

    @Column(name = "captured_amount", nullable = false)
    private Long capturedAmount = 0L;

    /** Optimistic locking: Hibernate increments this on every update. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "authorized_at")
    private Instant authorizedAt;

    @Column(name = "captured_at")
    private Instant capturedAt;
}