package com.smartbalance.clientdata.cache

import com.smartbalance.clientdata.model.Client
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.stereotype.Repository
import java.time.Duration

@Repository
class ClientCacheRepository(private val clientRedisTemplate: RedisTemplate<String, Client>) {

    companion object {
        private const val KEY_PREFIX = "client:"
        private val TTL = Duration.ofSeconds(300)
    }

    fun get(id: Long): Client? {
        return clientRedisTemplate.opsForValue().get("$KEY_PREFIX$id")
    }

    fun put(client: Client) {
        clientRedisTemplate.opsForValue().set("$KEY_PREFIX${client.id}", client, TTL)
    }

    fun evict(id: Long) {
        clientRedisTemplate.delete("$KEY_PREFIX$id")
    }
}
