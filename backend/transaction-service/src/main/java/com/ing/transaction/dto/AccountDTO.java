package com.ing.transaction.dto;

import lombok.*;
import java.math.BigDecimal;

/**
 * Account Service'den gelen hesap bilgisi DTO'su.
 * Feign Client'in response'unu map'lemek icin kullanilir.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountDTO {
    private Long id;
    private String accountNumber;
    private String holderName;
    private BigDecimal balance;
    private String accountType;
    private String status;
}
