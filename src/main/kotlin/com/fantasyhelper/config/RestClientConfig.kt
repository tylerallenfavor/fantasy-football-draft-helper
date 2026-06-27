package com.fantasyhelper.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient

@Configuration
class RestClientConfig {

    @Bean
    fun sleeperRestClient(
        builder: RestClient.Builder,
        @Value("\${sleeper.api.base-url}") baseUrl: String,
    ): RestClient = builder.baseUrl(baseUrl).build()
}
