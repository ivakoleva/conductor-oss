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
package com.netflix.conductor;

import java.io.File;
import java.io.IOException;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.FileSystemResource;

import com.aw.dpa.common.boot.container.ContainerConfig;
import com.aw.dpa.common.errors.config.EnableErrorReporting;

// Prevents from the datasource beans to be loaded, AS they are needed only for specific databases.
// In case that SQL database is selected this class will be imported back in the appropriate
// database persistence module.
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
@Import(HttpsListenerConfiguration.class)
@ComponentScan(basePackages = {"com.netflix.conductor", "io.orkes.conductor"})
@EnableErrorReporting
public class Conductor {

    public static final String APP_NAME = "conductor";
    private static final Logger log = LoggerFactory.getLogger(Conductor.class);

    public static void main(String[] args) throws IOException {
        loadExternalConfig();

        SpringApplication.run(Conductor.class, args);
    }

    /**
     * Reads properties file from an external source which is present in the docker files in
     * deployments to AWS.
     *
     * <p>Spring Boot property hierarchy is documented here,
     * https://docs.spring.io/spring-boot/docs/current/reference/html/spring-boot-features.html#boot-features-external-config
     *
     * @throws IOException if file can't be read.
     */
    private static void loadExternalConfig() throws IOException {
        String configFile =
                ContainerConfig.getDataDirectory(APP_NAME)
                        + File.separator
                        + APP_NAME
                        + ".properties";
        FileSystemResource resource = new FileSystemResource(configFile);
        if (resource.exists()) {
            Properties properties = new Properties();
            properties.load(resource.getInputStream());
            properties.forEach((key, value) -> System.setProperty((String) key, (String) value));
            log.info("Loaded {} properties from {}", properties.size(), configFile);
        } else {
            log.warn("Ignoring {} since it does not exist", configFile);
        }
    }
}
