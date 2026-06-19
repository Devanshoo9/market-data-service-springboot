package com.devansh.marketdata.config;

import com.devansh.marketdata.session.SessionInvalidationSubscriber;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;

@Configuration
@Profile("!test")
public class RedisPubSubConfig {

    @Bean
    public ChannelTopic sessionInvalidationTopic(MarketDataProperties properties) {
        return new ChannelTopic(properties.getSession().getInvalidationChannel());
    }

    @Bean
    public MessageListenerAdapter sessionInvalidationListener(SessionInvalidationSubscriber subscriber) {
        return new MessageListenerAdapter(subscriber, "handleMessage");
    }

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(RedisConnectionFactory connectionFactory,
                                                                       MessageListenerAdapter listenerAdapter,
                                                                       ChannelTopic sessionInvalidationTopic) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(listenerAdapter, sessionInvalidationTopic);
        return container;
    }
}
