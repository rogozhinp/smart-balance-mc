package com.smartbalance.clientdata.repository

import com.smartbalance.clientdata.model.Transaction
import com.smartbalance.clientdata.model.TransactionType
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.LocalDate

@Repository
class TransactionRepository(private val jdbc: NamedParameterJdbcTemplate) {

    private val rowMapper = RowMapper { rs: ResultSet, _: Int ->
        Transaction(
            id = rs.getLong("id"),
            clientId = rs.getLong("client_id"),
            accountId = rs.getLong("account_id"),
            amount = rs.getBigDecimal("amount"),
            type = TransactionType.valueOf(rs.getString("type")),
            category = rs.getString("category"),
            description = rs.getString("description"),
            timestamp = rs.getTimestamp("timestamp").toLocalDateTime()
        )
    }

    fun create(
        clientId: Long, accountId: Long, amount: BigDecimal,
        type: TransactionType, category: String?, description: String?
    ): Transaction {
        val sql = """
            INSERT INTO transactions (client_id, account_id, amount, type, category, description)
            VALUES (:clientId, :accountId, :amount, :type, :category, :description)
        """.trimIndent()

        val params = MapSqlParameterSource()
            .addValue("clientId", clientId)
            .addValue("accountId", accountId)
            .addValue("amount", amount)
            .addValue("type", type.name)
            .addValue("category", category)
            .addValue("description", description)

        val keyHolder = GeneratedKeyHolder()
        jdbc.update(sql, params, keyHolder, arrayOf("id"))
        return findById(keyHolder.key!!.toLong())!!
    }

    fun findById(id: Long): Transaction? {
        val sql = "SELECT * FROM transactions WHERE id = :id"
        return jdbc.query(sql, MapSqlParameterSource("id", id), rowMapper).firstOrNull()
    }

    fun findByClientId(clientId: Long, from: LocalDate?, to: LocalDate?, page: Int, size: Int): List<Transaction> {
        val conditions = mutableListOf("client_id = :clientId")
        val params = MapSqlParameterSource("clientId", clientId)
            .addValue("limit", size)
            .addValue("offset", page * size)

        if (from != null) {
            conditions.add("timestamp >= :from")
            params.addValue("from", Timestamp.valueOf(from.atStartOfDay()))
        }
        if (to != null) {
            conditions.add("timestamp < :to")
            params.addValue("to", Timestamp.valueOf(to.plusDays(1).atStartOfDay()))
        }

        val where = conditions.joinToString(" AND ")
        val sql = "SELECT * FROM transactions WHERE $where ORDER BY timestamp DESC LIMIT :limit OFFSET :offset"
        return jdbc.query(sql, params, rowMapper)
    }

    fun countByClientId(clientId: Long, from: LocalDate?, to: LocalDate?): Long {
        val conditions = mutableListOf("client_id = :clientId")
        val params = MapSqlParameterSource("clientId", clientId)

        if (from != null) {
            conditions.add("timestamp >= :from")
            params.addValue("from", Timestamp.valueOf(from.atStartOfDay()))
        }
        if (to != null) {
            conditions.add("timestamp < :to")
            params.addValue("to", Timestamp.valueOf(to.plusDays(1).atStartOfDay()))
        }

        val where = conditions.joinToString(" AND ")
        val sql = "SELECT COUNT(*) FROM transactions WHERE $where"
        return jdbc.queryForObject(sql, params, Long::class.java)!!
    }

    fun updateAccountBalance(accountId: Long, delta: BigDecimal) {
        val sql = "UPDATE accounts SET balance = balance + :delta WHERE id = :accountId"
        jdbc.update(sql, MapSqlParameterSource()
            .addValue("accountId", accountId)
            .addValue("delta", delta))
    }
}
