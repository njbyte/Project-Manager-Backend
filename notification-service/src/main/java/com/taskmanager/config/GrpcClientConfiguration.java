package com.taskmanager.config;

import net.devh.boot.grpc.client.channelfactory.GrpcChannelConfigurer;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

@Configuration
public class GrpcClientConfiguration {

    /**
     * Force all gRPC channels to use plaintext (disable SSL/TLS).
     * This configuration takes precedence over application.yml settings.
     */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public GrpcChannelConfigurer plainTextChannelConfigurer() {
        return (channelBuilder, name) -> {
            if (channelBuilder instanceof NettyChannelBuilder) {
                ((NettyChannelBuilder) channelBuilder).usePlaintext();
            }
        };
    }
}
