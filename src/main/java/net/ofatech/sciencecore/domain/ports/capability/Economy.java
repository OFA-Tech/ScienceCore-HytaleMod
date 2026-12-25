package net.ofatech.sciencecore.domain.ports.capability;

import java.math.BigDecimal;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.result.Result;

/** Player balances. Offered by an economy mod (see docs/platforms.md). */
public interface Economy {

    BigDecimal balance(PlayerId player);

    Result<BigDecimal> withdraw(PlayerId player, BigDecimal amount);

    Result<BigDecimal> deposit(PlayerId player, BigDecimal amount);
}
