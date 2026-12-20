package com.e2ee.winkk.common.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

import java.net.URI;

@Configuration
@RequiredArgsConstructor
public class S3Config {

    private final Environment environment;

    @Bean
    public S3Client s3Client() {

        String region = environment.getProperty("aws.s3.region");
        String endpoint = environment.getProperty("aws.s3.endpoint");
        String accessKey = environment.getProperty("aws.s3.access-key");
        String secretKey = environment.getProperty("aws.s3.secret-key");

        var builder =  S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(
                        StaticCredentialsProvider.create(
                                AwsBasicCredentials.create(
                                        accessKey, secretKey
                                )
                        )
                );
        // if local aws not worked then uncomment this
//                .serviceConfiguration(
//                        S3Configuration.builder()
//                                .pathStyleAccessEnabled(true)
//                                .build()
//                );

        if(endpoint != null && !endpoint.isBlank()){
            builder.endpointOverride(URI.create(endpoint));
        }

        return builder.build();
    }
}
