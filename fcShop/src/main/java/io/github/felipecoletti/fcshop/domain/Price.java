package io.github.felipecoletti.fcshop.domain;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * The price of one item.
 *
 * @param buy what a player pays. Empty when it isn't for sale
 * @param sell what a player receives. Empty when nobody buys it
 */
public record Price(Optional<BigDecimal> buy, Optional<BigDecimal> sell) {
}
