package com.e2ee.winkk.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ua_parser.Parser;

import java.io.IOException;

@Configuration
public class UaParserConfig {

    @Bean
    public Parser uaParser() throws IOException {
        return new Parser();
    }
}
