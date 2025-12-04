package com.rishian.aikya.util;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.rishian.aikya.dto.Response;
import com.rishian.aikya.dto.ResponseWithDates;
import com.rishian.aikya.dto.ResponseWithHeaders;
import com.rishian.aikya.dto.ResponseWithMessage;

public class TransformationUtil {

	private TransformationUtil() {
	}

	public static HttpHeaders getTraceIDHeaders(String traceId) {
		HttpHeaders headers = new HttpHeaders();
		headers.set("X-B3-TraceId", traceId);
		return headers;
	}

	public static ResponseEntity getResponseEntityWithHeader(ResponseEntity responseEntity) {

		Response res = new Response();
		if (HttpStatus.OK.equals(responseEntity.getStatusCode())) {
			res.setStatus(true);
			res.setStatusCode(200);
			res.setStatusMessage("ok");
			res.setData(responseEntity.getBody());
		}
		return ResponseEntity.status(responseEntity.getStatusCode()).body(res);
	}

	public static ResponseEntity getResponseEntityWithDate(Object obj, LocalDate startDate, LocalDate endDate) {

		ResponseWithDates response = new ResponseWithDates();
		response.setStatus(true);
		response.setStatusCode(200);
		response.setStatusMessage("ok");
		response.setFromDate(startDate);
		response.setToDate(endDate);
		response.setData(obj);

		return ResponseEntity.status(response.getStatusCode()).body(response);

	}

	public static ResponseEntity getResponseEntityWithMsg(Object obj, String message) {

		ResponseWithMessage response = new ResponseWithMessage();
		response.setStatus(true);
		response.setStatusCode(200);
		response.setStatusMessage("ok");
		response.setMessage(message);
		response.setData(obj);

		return ResponseEntity.status(response.getStatusCode()).body(response);

	}

	public static <T> T getObjectByByteBuffer(byte[] byteBuffer, Class<T> valueType) throws JsonProcessingException {

		String buffer = new String(byteBuffer);
		ObjectMapper objectMapper = new ObjectMapper();
		return objectMapper.readValue(buffer, valueType);
	}

	public static <T> Collection<T> getCollectionFromUrl(Class<T> typeClass, String url, String username,
			String password) {

		WebClient.Builder webClientBuilder = WebClient.builder()
				.codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(50 * 1024 * 1024))
				.defaultHeaders(headers -> headers.setBasicAuth(username, password));

		Object orgResponseMap = webClientBuilder.build().get().uri(url).retrieve().bodyToMono(Map.class).block()
				.get("data");
		ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
		return mapper.convertValue(orgResponseMap,
				mapper.getTypeFactory().constructCollectionType(Collection.class, typeClass));

	}

	public static ResponseEntity getResponseEntityWithError(ResponseEntity responseEntity, String message) {

		Response res = new Response();
		if (!HttpStatus.OK.equals(responseEntity.getStatusCode())) {
			res.setStatus(false);
			res.setStatusCode(responseEntity.getStatusCode().value());
			res.setErrorMessage(message);
			res.setData(responseEntity.getBody());
		}
		return ResponseEntity.status(responseEntity.getStatusCode()).body(res);
	}

	public static <T> T getFromUrl(Class<T> typeClass, String url, String username, String password) {
		WebClient.Builder webClientBuilder = WebClient.builder()
				.codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(50 * 1024 * 1024))
				.defaultHeaders(headers -> headers.setBasicAuth(username, password));

		Object orgResponse = ((webClientBuilder.build().get().uri(url).retrieve().bodyToMono(Map.class).block()))
				.get("data");
		ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
		T response = mapper.convertValue(orgResponse, typeClass);

		return response;

	}

	public static <T> T getFromUrlInt(Class<T> typeClass, String url, String username, String password) {
		WebClient webClient = WebClient.builder().baseUrl(url)
				.defaultHeaders(headers -> headers.setBasicAuth(username, password)).build();

		Object orgResponse = ((Integer) (webClient.get().uri(url).retrieve().bodyToMono(Object.class).block()));
		ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
		T response = mapper.convertValue(orgResponse, typeClass);

		return response;

	}

	public static <T> List<T> getListFromUrl(Class<T> typeClass, String url, String username, String password) {
		try {
			WebClient webClient = WebClient.builder()
					.codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(50 * 1024 * 1024))
					.defaultHeaders(headers -> headers.setBasicAuth(username, password)).build();

			ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

			// Directly fetch the raw JSON array
			String jsonResponse = webClient.get().uri(url).retrieve().bodyToMono(String.class).block();

			if (jsonResponse == null || jsonResponse.isEmpty()) {
				return Collections.emptyList();
			}

			// Deserialize JSON array to List<T>
			return mapper.readValue(jsonResponse,
					mapper.getTypeFactory().constructCollectionType(List.class, typeClass));

		} catch (Exception e) {
			e.printStackTrace();
			return Collections.emptyList();
		}
	}

	public static ResponseEntity getResponseEntityWithErrorStatus(Object obj) {

		ResponseWithMessage response = new ResponseWithMessage();
		response.setStatus(true);
		response.setStatusCode(200);
		response.setStatusMessage("ok");
		response.setErrorMessage("your requested service is down.default object is coming");
//    	response.setMessage(message);
		response.setData(obj);

		return ResponseEntity.status(response.getStatusCode()).body(response);

	}

	public static ResponseEntity<?> getResponseEntityWithHeaders(Object obj, List<String> dates, List<String> days) {

		ResponseWithHeaders response = new ResponseWithHeaders();
		response.setStatus(true);
		response.setStatusCode(200);
		response.setStatusMessage("ok");
		response.setHeaders(dates);
		response.setDays(days);
		response.setData(obj);

		return ResponseEntity.status(response.getStatusCode()).body(response);

	}

}
