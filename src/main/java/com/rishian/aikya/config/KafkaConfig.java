package com.rishian.aikya.config;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

import com.fasterxml.jackson.core.JsonProcessingException;

@Configuration
@EnableKafka
public class KafkaConfig {

	@Value("${spring.kafka.bootstrap-servers}")
	private String bootstrapServers;

	@Value("${spring.kafka.consumer.group-id}")
	private String groupId;

	@Bean
	public ProducerFactory<String, Object> producerFactory() {
		Map<String, Object> configProps = new HashMap<>();
		configProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
		configProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
		configProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
		configProps.put(ProducerConfig.MAX_REQUEST_SIZE_CONFIG, 31457280);
		configProps.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, "gzip");
		configProps.put(ProducerConfig.LINGER_MS_CONFIG, 10);
		configProps.put(ProducerConfig.BATCH_SIZE_CONFIG, 16384);
		// Add connection management
		configProps.put(ProducerConfig.CONNECTIONS_MAX_IDLE_MS_CONFIG, 300000);
		configProps.put(ProducerConfig.RECONNECT_BACKOFF_MS_CONFIG, 1000);
		configProps.put(ProducerConfig.RETRY_BACKOFF_MS_CONFIG, 1000);

		return new DefaultKafkaProducerFactory<>(configProps);
	}

	@Bean
	public KafkaTemplate<String, Object> kafkaTemplate() {
		return new KafkaTemplate<>(producerFactory());
	}

	@Bean
	public ConsumerFactory<String, String> consumerFactory() {
		Map<String, Object> configProps = new HashMap<>();
		configProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
		configProps.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
		configProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
		configProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
		configProps.put("spring.json.trusted.packages", "com.infyshine.*");
		// CRITICAL: Add these missing consumer configs that are in your properties
		configProps.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 500); // Reduced from 500
		configProps.put(ConsumerConfig.HEARTBEAT_INTERVAL_MS_CONFIG, 10000); // Increased from 3000
		configProps.put(ConsumerConfig.SESSION_TIMEOUT_MS_CONFIG, 30000); // Increased from 10000
		configProps.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false); // Disable auto commit for better control
		configProps.put(ConsumerConfig.AUTO_COMMIT_INTERVAL_MS_CONFIG, 1000);
		configProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

		// Add connection and polling timeout settings
		configProps.put(ConsumerConfig.MAX_POLL_INTERVAL_MS_CONFIG, 600000); // 5 minutes
		configProps.put(ConsumerConfig.CONNECTIONS_MAX_IDLE_MS_CONFIG, 300000);
		configProps.put(ConsumerConfig.RECONNECT_BACKOFF_MS_CONFIG, 1000);
		configProps.put(ConsumerConfig.RETRY_BACKOFF_MS_CONFIG, 1000);

		// Buffer settings (keep your existing values but add fetch settings)
		configProps.put(ConsumerConfig.FETCH_MAX_BYTES_CONFIG, 31457280); // 30 MB
		configProps.put(ConsumerConfig.RECEIVE_BUFFER_CONFIG, 31457280);
		configProps.put(ConsumerConfig.FETCH_MIN_BYTES_CONFIG, 5242880); // 5 MB
		configProps.put(ConsumerConfig.FETCH_MAX_WAIT_MS_CONFIG, 1000);
		configProps.put(ConsumerConfig.MAX_PARTITION_FETCH_BYTES_CONFIG, 31457280);

		return new DefaultKafkaConsumerFactory<>(configProps, new StringDeserializer(), new StringDeserializer());
	}

	@Bean
	public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
			KafkaTemplate<String, Object> kafkaTemplate) {
		ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
		factory.setConsumerFactory(consumerFactory());
		factory.setMissingTopicsFatal(false);
		factory.setConcurrency(3); // Instead of default which could be high
		// Add container properties to prevent thread buildup
		factory.getContainerProperties().setPollTimeout(3000);
		factory.getContainerProperties().setIdleEventInterval(30000L);
		factory.getContainerProperties().setLogContainerConfig(true);
		factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL);
		// Use the proper error handler with DLQ
		DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
				(record, ex) -> new TopicPartition(record.topic() + ".dlq", record.partition()));
		DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(5000L, 3L));
		errorHandler.addNotRetryableExceptions(JsonProcessingException.class, IllegalArgumentException.class);
		errorHandler.setAckAfterHandle(false); // Ensure we don't ack before processing
		factory.setCommonErrorHandler(errorHandler);

		// Configure which exceptions should be retried vs not retried
		errorHandler.addNotRetryableExceptions(JsonProcessingException.class, IllegalArgumentException.class,
				NullPointerException.class);
		// Error handling to prevent thread accumulation
		factory.setCommonErrorHandler(errorHandler);
		return factory;
	}

}
