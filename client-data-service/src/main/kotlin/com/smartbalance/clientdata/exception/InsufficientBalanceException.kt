package com.smartbalance.clientdata.exception

import java.math.BigDecimal

class InsufficientBalanceException(accountId: Long, balance: BigDecimal, amount: BigDecimal)
    : RuntimeException("Insufficient balance on account $accountId: balance=$balance, requested=$amount")
