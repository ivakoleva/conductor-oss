/*
 * Copyright 2021 Conductor Authors.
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

import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;

import javax.net.ssl.SSLContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

import com.netflix.conductor.core.config.ConductorProperties;
import com.netflix.dyno.connectionpool.HostSupplier;
import com.netflix.dyno.connectionpool.TokenMapSupplier;
import com.netflix.dyno.connectionpool.impl.ConnectionPoolConfigurationImpl;
import com.netflix.dyno.jedis.DynoJedisClient;

import redis.clients.jedis.commands.JedisCommands;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "conductor.db.type", havingValue = "dynomite")
public class DynomiteClusterConfiguration extends JedisCommandsConfigurer {

    private static Logger logger = LoggerFactory.getLogger(DynomiteClusterConfiguration.class);

    protected JedisCommands createJedisCommands(
            RedisProperties properties,
            ConductorProperties conductorProperties,
            HostSupplier hostSupplier,
            TokenMapSupplier tokenMapSupplier) {
        ConnectionPoolConfigurationImpl connectionPoolConfiguration =
                new ConnectionPoolConfigurationImpl(properties.getClusterName())
                        .withTokenSupplier(tokenMapSupplier)
                        .setLocalRack(properties.getAvailabilityZone())
                        .setLocalDataCenter(properties.getDataCenterRegion())
                        .setSocketTimeout(0)
                        .setConnectTimeout(0)
                        .setMaxConnsPerHost(properties.getMaxConnectionsPerHost())
                        .setMaxTimeoutWhenExhausted(
                                (int) properties.getMaxTimeoutWhenExhausted().toMillis())
                        .setRetryPolicyFactory(properties.getConnectionRetryPolicy());

        final DynoJedisClient.Builder builder =
                new DynoJedisClient.Builder()
                        .withHostSupplier(hostSupplier)
                        .withApplicationName(conductorProperties.getAppId())
                        .withDynomiteClusterName(properties.getClusterName())
                        .withCPConfig(connectionPoolConfiguration);

        if (properties.isSsl()) {
            try {
                final SSLContext sslContext = createAndInitSSLContext();
                builder.withSSLSocketFactory(sslContext.getSocketFactory());
                logger.info("Functioning in SSL mode.");
            } catch (NoSuchAlgorithmException | KeyManagementException exc) {
                logger.warn("Could not initialise SSLContext, falling back to non-ssl connection.");
            }
        }

        return builder.build();
    }

    private SSLContext createAndInitSSLContext()
            throws NoSuchAlgorithmException, KeyManagementException {
        final SSLContext sslContext = SSLContext.getInstance("TLSv1.2");
        sslContext.init(null, null, null);

        return sslContext;
    }
}
