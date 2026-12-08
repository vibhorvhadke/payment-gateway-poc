package com.poc.pg.payment_service.domain.entity;

import com.poc.pg.payment_service.domain.enums.MerchantStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "merchant")
public class Merchant extends AuditableEntity {

    @Id
    @Column(name = "id", length = 40)
    private String id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "api_key_id", nullable = false, unique = true, length = 60)
    private String apiKeyId;

    @Column(name = "api_key_secret_hash", nullable = false, length = 200)
    private String apiKeySecretHash;

    @Column(name = "webhook_url", length = 500)
    private String webhookUrl;

    @Column(name = "webhook_secret", length = 200)
    private String webhookSecret;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MerchantStatus status;
}