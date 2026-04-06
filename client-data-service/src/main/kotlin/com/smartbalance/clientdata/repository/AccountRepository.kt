package com.smartbalance.clientdata.repository

import com.smartbalance.clientdata.model.Account
import com.smartbalance.clientdata.model.AccountType
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Repository
import java.sql.ResultSet

@Repository
class AccountRepository(private val jdbc: NamedParameterJdbcTemplate) {

    private val rowMapper = RowMapper { rs: ResultSet, _: Int ->
        Account(
            id = rs.getLong("id"),
            clientId = rs.getLong("client_id"),
            type = AccountType.valueOf(rs.getString("type")),
            balance = rs.getBigDecimal("balance"),
            currency = rs.getString("currency"),
            createdAt = rs.getTimestamp("created_at").toLocalDateTime()
        )
    }

    fun create(clientId: Long, type: AccountType, currency: String): Account {
        val sql = """
            INSERT INTO accounts (client_id, type, balance, currency)
            VALUES (:clientId, :type, 0, :currency)
        """.trimIndent()

        val params = MapSqlParameterSource()
            .addValue("clientId", clientId)
            .addValue("type", type.name)
            .addValue("currency", currency)

        val keyHolder = GeneratedKeyHolder()
        jdbc.update(sql, params, keyHolder, arrayOf("id"))
        val id = keyHolder.key!!.toLong()
        return findById(id)!!
    }

    fun findById(id: Long): Account? {
        val sql = "SELECT * FROM accounts WHERE id = :id"
        return jdbc.query(sql, MapSqlParameterSource("id", id), rowMapper).firstOrNull()
    }

    fun findByClientId(clientId: Long): List<Account> {
        val sql = "SELECT * FROM accounts WHERE client_id = :clientId ORDER BY id"
        return jdbc.query(sql, MapSqlParameterSource("clientId", clientId), rowMapper)
    }
}
