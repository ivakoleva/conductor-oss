/*
 * Copyright 2024 Conductor Authors.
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
package com.netflix.conductor;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Paths;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.servlet.server.ServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.aw.dpa.common.boot.container.ContainerConfig;
import com.aw.dpa.common.tomcat.TomcatBuilder;

@Configuration
public class HttpsListenerConfiguration {

    private static final Logger log = LoggerFactory.getLogger(HttpsListenerConfiguration.class);

    @Bean
    public ServletWebServerFactory servletContainer() {
        TomcatServletWebServerFactory tomcat = new TomcatServletWebServerFactory();

        if (Files.notExists(
                Paths.get(ContainerConfig.getKeyStoreFile(Conductor.APP_NAME)),
                LinkOption.NOFOLLOW_LINKS)) {
            log.info("SKIPPING creation of HTTPS Connector... no key store config file found");
            return tomcat;
        }

        tomcat.addAdditionalTomcatConnectors(
                TomcatBuilder.buildHTTPSConnectorIfKeyStoreExists(Conductor.APP_NAME));
        log.info("DONE configuring HttpsListener for Conductor App");

        return tomcat;
    }
}
