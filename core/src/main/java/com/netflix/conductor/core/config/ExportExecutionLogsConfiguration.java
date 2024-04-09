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
package com.netflix.conductor.core.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.amazon.sqs.javamessaging.AmazonSQSExtendedClient;
import com.amazon.sqs.javamessaging.ExtendedClientConfiguration;
import com.aw.dpa.common.aws.v2.sqs.service.SimpleQueueService;
import com.aw.dpa.common.aws.v2.sqs.service.SqsFactory;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.sqs.SqsClient;

@EnableConfigurationProperties(ConductorProperties.class)
public class ExportExecutionLogsConfiguration {

    /**
     * Default AWS Credentials Provider.
     *
     * @return {@link AwsCredentialsProvider}.
     */
    @Bean
    public AwsCredentialsProvider defaultCredentialsProvider() {
        return DefaultCredentialsProvider.create();
    }

    /**
     * S3 Client bean.
     *
     * @param credentialsProvider The AWS credentials provider.
     * @return The S3 client.
     */
    @Bean
    public S3Client s3Client(final AwsCredentialsProvider credentialsProvider) {
        return S3Client.builder().credentialsProvider(credentialsProvider).build();
    }

    /**
     * SQS Client.
     *
     * @param credentialsProvider An {@link AwsCredentialsProvider}.
     * @return The SQS Client.
     */
    @Bean(name = "sqsClientV2")
    public SqsClient sqsClient(
            final AwsCredentialsProvider credentialsProvider,
            final S3Client s3Client,
            final ConductorProperties properties) {
        final SqsClient sqsClient =
                SqsClient.builder().credentialsProvider(credentialsProvider).build();

        final ExtendedClientConfiguration extendedClientConfig =
                new ExtendedClientConfiguration()
                        .withPayloadSupportEnabled(
                                s3Client, properties.getIndexS3BucketName(), true);

        return new AmazonSQSExtendedClient(sqsClient, extendedClientConfig);
    }

    /**
     * Workflow Execution Simple Queue Service.
     *
     * @param sqsClient The extended SQS client for workflow executions.
     * @return {@link SimpleQueueService}.
     */
    @Bean(name = "sqsService")
    public SimpleQueueService workflowExecutionQueueService(
            @Qualifier("sqsClientV2") final SqsClient sqsClient) {
        return SqsFactory.allocateSimpleQueueService(sqsClient);
    }
}
