package com.ing.transaction.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;

/**
 * Para transferi istegi DTO'su.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransferRequest {

    @NotNull(message = "Kaynak hesap ID'si zorunludur")
    private Long fromAccountId;

    @NotNull(message = "Hedef hesap ID'si zorunludur")
    private Long toAccountId;

    @NotNull(message = "Transfer miktari zorunludur")
    @DecimalMin(value = "0.01", message = "Transfer miktari en az 0.01 olmalidir")
    private BigDecimal amount;

    private String description;
}
