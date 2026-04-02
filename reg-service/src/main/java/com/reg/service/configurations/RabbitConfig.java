package com.reg.service.configurations;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitConfig {

    @Value("${rabbit.mq.exchange}")
    private String rabbitExchange;
    @Value("${rabbit.mq.routing-key}")
    private String rabbitRoutingKey;
    @Value("${rabbit.mq.main-queue}")
    private String mainQueue;

    @Value("${rabbit.mq.dlx-exchange}")
    private String dlxRabbitExchange;
    @Value("${rabbit.mq.dlx-routing-key}")
    private String dlxRabbitRoutingKey;
    @Value("${rabbit.mq.dlx-queue}")
    private String dlxQueue;

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return new TopicExchange(dlxRabbitExchange);
    }

    @Bean
    public Queue deadLetterQueue() {
        return new Queue(dlxQueue);
    }

    @Bean
    public Binding dlqBinding() {
        return BindingBuilder.bind(deadLetterQueue())
                .to(deadLetterExchange())
                .with(dlxRabbitRoutingKey);
    }

    @Bean
    public Queue registrationQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", dlxRabbitExchange);
        args.put("x-dead-letter-routing-key", dlxRabbitRoutingKey);

        return new Queue(mainQueue, true, false, false, args);
    }

    @Bean
    public TopicExchange userExchange() {
        return new TopicExchange(rabbitExchange);
    }

    @Bean
    public Binding binding(Queue registrationQueue, TopicExchange userExchange) {
        return BindingBuilder.bind(registrationQueue).to(userExchange).with(rabbitRoutingKey);
    }
}
