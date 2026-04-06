package com.smartbalance.clientdata.repository

import com.smartbalance.clientdata.model.Client
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Repository
import java.sql.ResultSet

@Repository
class ClientRepository(private val jdbc: NamedParameterJdbcTemplate) {

    private val rowMapper = RowMapper { rs: ResultSet, _: Int ->
        Client(
            id = rs.getLong("id"),
            username = rs.getString("username"),
            email = rs.getString("email"),
            phone = rs.getString("phone"),
            branchId = rs.getLong("branch_id").takeIf { !rs.wasNull() },
            createdAt = rs.getTimestamp("created_at").toLocalDateTime()
        )
    }

    fun create(username: String, email: String, phone: String?, branchId: Long?): Client {
        val sql = """
            INSERT INTO clients (username, email, phone, branch_id)
            VALUES (:username, :email, :phone, :branchId)
        """.trimIndent()

        val params = MapSqlParameterSource()
            .addValue("username", username)
            .addValue("email", email)
            .addValue("phone", phone)
            .addValue("branchId", branchId)

        val keyHolder = GeneratedKeyHolder()
        jdbc.update(sql, params, keyHolder, arrayOf("id"))
        val id = keyHolder.key!!.toLong()
        return findById(id)!!
    }

    fun findById(id: Long): Client? {
        val sql = "SELECT * FROM clients WHERE id = :id"
        val params = MapSqlParameterSource("id", id)
        return jdbc.query(sql, params, rowMapper).firstOrNull()
    }

    fun findAll(page: Int, size: Int, branchId: Long?): List<Client> {
        val where = if (branchId != null) "WHERE branch_id = :branchId" else ""
        val sql = "SELECT * FROM clients $where ORDER BY id LIMIT :limit OFFSET :offset"
        val params = MapSqlParameterSource()
            .addValue("limit", size)
            .addValue("offset", page * size)
            .addValue("branchId", branchId)
        return jdbc.query(sql, params, rowMapper)
    }

    fun count(branchId: Long?): Long {
        val where = if (branchId != null) "WHERE branch_id = :branchId" else ""
        val sql = "SELECT COUNT(*) FROM clients $where"
        val params = MapSqlParameterSource().addValue("branchId", branchId)
        return jdbc.queryForObject(sql, params, Long::class.java)!!
    }

    fun update(id: Long, username: String, email: String, phone: String?, branchId: Long?): Client? {
        val sql = """
            UPDATE clients SET username = :username, email = :email, phone = :phone, branch_id = :branchId
            WHERE id = :id
        """.trimIndent()

        val params = MapSqlParameterSource()
            .addValue("id", id)
            .addValue("username", username)
            .addValue("email", email)
            .addValue("phone", phone)
            .addValue("branchId", branchId)

        val updated = jdbc.update(sql, params)
        return if (updated > 0) findById(id) else null
    }
}
