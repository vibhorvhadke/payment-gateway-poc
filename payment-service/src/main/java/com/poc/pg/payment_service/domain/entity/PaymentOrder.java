package com.poc.pg.payment_service.domain.entity;

import com.poc.pg.payment_service.domain.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "payment_order")
public class PaymentOrder extends AuditableEntity {

    @Id
    @Column(name = "id", length = 40)
    private String id;

    @Column(name = "merchant_id", nullable = false, length = 40)
    private String merchantId;

    /** Amount in smallest currency unit (paise for INR). */
    @Column(name = "amount", nullable = false)
    private Long amount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "receipt", length = 100)
    private String receipt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OrderStatus status;
}