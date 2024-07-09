/*
 * Copyright 2020 Conductor Authors.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
 * an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations under the License.
 */
package com.netflix.conductor.redis.config;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.CollectionUtils;

import com.netflix.conductor.core.config.ConductorProperties;
import com.netflix.conductor.redis.jedis.JedisCluster;
import com.netflix.dyno.connectionpool.Host;
import com.netflix.dyno.connectionpool.HostSupplier;
import com.netflix.dyno.connectionpool.TokenMapSupplier;

import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.Protocol;
import redis.clients.jedis.commands.JedisCommands;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "conductor.db.type", havingValue = "redis_cluster")
public class RedisClusterConfiguration extends JedisCommandsConfigurer {

    private static final Logger log = LoggerFactory.getLogger(JedisCommandsConfigurer.class);

    // Same as redis.clients.jedis.BinaryJedisCluster
    protected static final int DEFAULT_MAX_ATTEMPTS = 5;

    @Override
    protected JedisCommands createJedisCommands(
            RedisProperties properties,
            ConductorProperties conductorProperties,
            HostSupplier hostSupplier,
            TokenMapSupplier tokenMapSupplier) {
        GenericObjectPoolConfig<Jedis> genericObjectPoolConfig = new GenericObjectPoolConfig<>();
        genericObjectPoolConfig.setMaxTotal(properties.getMaxConnectionsPerHost());
        Set<HostAndPort> hosts =
                hostSupplier.getHosts().stream()
                        .map(h -> new HostAndPort(h.getHostName(), h.getPort()))
                        .collect(Collectors.toSet());

        final String password = getPassword(hostSupplier.getHosts()).orElse(null);

        log.info(
                "Hosts: [{}]. UseSSL: {}. Password available: {}",
                hosts,
                properties.isSsl(),
                password != null);

        if (properties.getUsername() != null && password != null) {
            log.info("Connecting to Redis Cluster with user AUTH");
            return new JedisCluster(
                    new redis.clients.jedis.JedisCluster(
                            hosts,
                            Protocol.DEFAULT_TIMEOUT,
                            Protocol.DEFAULT_TIMEOUT,
                            DEFAULT_MAX_ATTEMPTS,
                            properties.getUsername(),
                            password,
                            genericObjectPoolConfig));
        } else if (password != null) {
            log.info("Connecting to Redis Cluster with AUTH");
        }

        final DefaultJedisClientConfig jedisClientConfig =
                DefaultJedisClientConfig.builder()
                        .ssl(properties.isSsl())
                        .password(password)
                        .connectionTimeoutMillis(Protocol.DEFAULT_TIMEOUT)
                        .socketTimeoutMillis(Protocol.DEFAULT_TIMEOUT)
                        .build();

        return new JedisCluster(
                new redis.clients.jedis.JedisCluster(
                        hosts, jedisClientConfig, DEFAULT_MAX_ATTEMPTS, genericObjectPoolConfig));
    }

    private Optional<String> getPassword(final List<Host> hosts) {
        return CollectionUtils.isEmpty(hosts)
                ? Optional.empty()
                : Optional.ofNullable(StringUtils.defaultIfBlank(hosts.get(0).getPassword(), null));
    }
}
